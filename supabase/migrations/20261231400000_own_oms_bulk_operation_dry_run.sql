-- Durable dry-run and per-row outcomes for safe Own OMS metadata bulk operations.
create table if not exists own_business.order_bulk_operation_jobs (
  id uuid primary key default gen_random_uuid(),
  created_by uuid not null default auth.uid() references auth.users(id) on delete restrict,
  action text not null check(action in ('assign_to_me','set_priority','replace_tags','add_tags')),
  payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
  status text not null default 'previewed' check(status in ('previewed','completed','failed','cancelled')),
  total_rows integer not null check(total_rows between 1 and 100),
  eligible_rows integer not null default 0,
  applied_rows integer not null default 0,
  blocked_rows integer not null default 0,
  failed_rows integer not null default 0,
  created_at timestamptz not null default now(),
  completed_at timestamptz
);
create table if not exists own_business.order_bulk_operation_job_rows (
  job_id uuid not null references own_business.order_bulk_operation_jobs(id) on delete restrict,
  row_number integer not null,
  order_id text not null,
  status text not null check(status in ('eligible','blocked','applied','failed')),
  reason text not null default '',
  expected_version bigint not null default 0,
  before_state jsonb not null default '{}'::jsonb check(jsonb_typeof(before_state)='object'),
  after_state jsonb not null default '{}'::jsonb check(jsonb_typeof(after_state)='object'),
  error text not null default '',
  updated_at timestamptz not null default now(),
  primary key(job_id,row_number)
);
create index if not exists own_order_bulk_jobs_creator_idx
  on own_business.order_bulk_operation_jobs(created_by,created_at desc);
create index if not exists own_order_bulk_rows_job_status_idx
  on own_business.order_bulk_operation_job_rows(job_id,status,row_number);

alter table own_business.order_bulk_operation_jobs enable row level security;
alter table own_business.order_bulk_operation_job_rows enable row level security;
revoke all on own_business.order_bulk_operation_jobs,own_business.order_bulk_operation_job_rows
from public,anon,authenticated;
drop policy if exists own_order_bulk_jobs_read on own_business.order_bulk_operation_jobs;
create policy own_order_bulk_jobs_read on own_business.order_bulk_operation_jobs
for select to authenticated using(created_by=auth.uid() and private.can_manage_orders());
drop policy if exists own_order_bulk_rows_read on own_business.order_bulk_operation_job_rows;
create policy own_order_bulk_rows_read on own_business.order_bulk_operation_job_rows
for select to authenticated using(exists(
 select 1 from own_business.order_bulk_operation_jobs j
 where j.id=job_id and j.created_by=auth.uid() and private.can_manage_orders()
));

alter table own_business.order_operation_events
  drop constraint if exists order_operation_events_event_type_check;
alter table own_business.order_operation_events
  add constraint order_operation_events_event_type_check
  check(event_type in ('assigned','unassigned','priority_changed','tags_updated','internal_note_added','bulk_updated'));

create or replace function private.admin_preview_own_order_bulk_operation(
 p_order_ids text[],p_action text,p_payload jsonb default '{}'::jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_job uuid;v_order_id text;v_index integer:=0;
        v_operation own_business.order_operations%rowtype;
        v_expected bigint;v_before jsonb;v_after jsonb;v_reason text;
        v_eligible integer:=0;v_blocked integer:=0;v_tags text[];v_action_reason text;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_order_ids is null or coalesce(array_length(p_order_ids,1),0) not between 1 and 100
   or cardinality(p_order_ids)<>(select count(distinct x) from unnest(p_order_ids) x) then
   raise exception 'Select 1–100 unique Own orders' using errcode='22023';
 end if;
 v_action_reason:=btrim(coalesce(p_payload->>'reason',''));
 if length(v_action_reason) not between 3 and 500 then raise exception 'Bulk operation reason is required' using errcode='22023'; end if;
 if p_action is null or p_action not in ('assign_to_me','set_priority','replace_tags','add_tags') then
   raise exception 'Unsupported bulk action' using errcode='22023';
 end if;
 if p_action='set_priority' and coalesce(p_payload->>'priority','') not in ('low','normal','high','urgent') then
   raise exception 'Bulk priority value is invalid' using errcode='22023';
 end if;
 if p_action in ('replace_tags','add_tags') then
   if jsonb_typeof(p_payload->'tags')<>'array' then raise exception 'Bulk tags must be an array' using errcode='22023'; end if;
   select coalesce(array_agg(distinct lower(btrim(tag))),'{}'::text[]) into v_tags
   from jsonb_array_elements_text(coalesce(p_payload->'tags','[]'::jsonb)) tag
   where nullif(btrim(tag),'') is not null;
   if cardinality(v_tags)>12 or exists(select 1 from unnest(v_tags) tag where length(tag)>32) then
     raise exception 'Bulk tags allow at most 12 tags of 32 characters' using errcode='22023';
   end if;
 end if;

 insert into own_business.order_bulk_operation_jobs(action,payload,total_rows)
 values(p_action,coalesce(p_payload,'{}'::jsonb),cardinality(p_order_ids)) returning id into v_job;
 foreach v_order_id in array p_order_ids loop
   v_index:=v_index+1;
   v_reason:='';
   if not exists(select 1 from own_business.orders where id=v_order_id) then
     v_reason:='Order not found in Own Business scope';
     insert into own_business.order_bulk_operation_job_rows(job_id,row_number,order_id,status,reason)
     values(v_job,v_index,v_order_id,'blocked',v_reason);
     v_blocked:=v_blocked+1;
     continue;
   end if;
   select * into v_operation from own_business.order_operations where order_id=v_order_id;
   v_expected:=coalesce(v_operation.version,0);
   v_before:=jsonb_build_object('assignee_id',v_operation.assignee_id,'priority',coalesce(v_operation.priority,'normal'),
     'tags',coalesce(to_jsonb(v_operation.tags),'[]'::jsonb),'version',v_expected);
   v_after:=case p_action
     when 'assign_to_me' then jsonb_build_object('assignee_id',auth.uid(),'priority',coalesce(v_operation.priority,'normal'),
       'tags',coalesce(to_jsonb(v_operation.tags),'[]'::jsonb),'version',v_expected+1)
     when 'set_priority' then jsonb_build_object('assignee_id',v_operation.assignee_id,'priority',p_payload->>'priority',
       'tags',coalesce(to_jsonb(v_operation.tags),'[]'::jsonb),'version',v_expected+1)
     when 'replace_tags' then jsonb_build_object('assignee_id',v_operation.assignee_id,'priority',coalesce(v_operation.priority,'normal'),
       'tags',to_jsonb(v_tags),'version',v_expected+1)
     else jsonb_build_object('assignee_id',v_operation.assignee_id,'priority',coalesce(v_operation.priority,'normal'),
       'tags',to_jsonb(array(select distinct x from unnest(coalesce(v_operation.tags,'{}'::text[])||v_tags) x)),
       'version',v_expected+1)
   end;
   insert into own_business.order_bulk_operation_job_rows(
     job_id,row_number,order_id,status,reason,expected_version,before_state,after_state
   ) values(v_job,v_index,v_order_id,'eligible','Ready for explicit apply',v_expected,v_before,v_after);
   v_eligible:=v_eligible+1;
 end loop;
 update own_business.order_bulk_operation_jobs set eligible_rows=v_eligible,blocked_rows=v_blocked where id=v_job;
 return jsonb_build_object('job_id',v_job,'action',p_action,'status','previewed',
   'total_rows',cardinality(p_order_ids),'eligible_rows',v_eligible,'blocked_rows',v_blocked);
end $$;

create or replace function private.admin_apply_own_order_bulk_operation(p_job_id uuid)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_job own_business.order_bulk_operation_jobs%rowtype;
        v_row own_business.order_bulk_operation_job_rows%rowtype;
        v_current own_business.order_operations%rowtype;
        v_assignee uuid;v_priority text;v_tags text[];
        v_applied integer:=0;v_failed integer:=0;v_error text;
begin
 select * into v_job from own_business.order_bulk_operation_jobs where id=p_job_id for update;
 if not found or v_job.created_by<>auth.uid() or not private.can_manage_orders() then
   raise exception 'Own order bulk job not found or access denied' using errcode='42501';
 end if;
 if v_job.status<>'previewed' then raise exception 'Bulk job is not in preview state' using errcode='22023'; end if;
 for v_row in select * from own_business.order_bulk_operation_job_rows
   where job_id=p_job_id and status='eligible' order by row_number for update
 loop
   begin
     select * into v_current from own_business.order_operations where order_id=v_row.order_id for update;
     if found and v_current.version<>v_row.expected_version then
       raise exception 'Order queue state changed after preview; refresh dry-run';
     elsif not found and v_row.expected_version<>0 then
       raise exception 'Order queue state changed after preview; refresh dry-run';
     end if;
     v_assignee:=coalesce(v_current.assignee_id,null);
     v_priority:=coalesce(v_current.priority,'normal');
     v_tags:=coalesce(v_current.tags,'{}'::text[]);
     if v_job.action='assign_to_me' then v_assignee:=auth.uid(); end if;
     if v_job.action='set_priority' then v_priority:=v_job.payload->>'priority'; end if;
     if v_job.action='replace_tags' then
       select coalesce(array_agg(distinct lower(btrim(tag))),'{}'::text[]) into v_tags
       from jsonb_array_elements_text(coalesce(v_job.payload->'tags','[]'::jsonb)) tag
       where nullif(btrim(tag),'') is not null;
     elsif v_job.action='add_tags' then
       select coalesce(array_agg(distinct lower(btrim(tag))),'{}'::text[]) into v_tags
       from unnest(v_tags||array(select jsonb_array_elements_text(coalesce(v_job.payload->'tags','[]'::jsonb)))) tag;
     end if;
     if v_current.order_id is null then
       insert into own_business.order_operations(order_id,assignee_id,priority,tags,updated_by)
       values(v_row.order_id,v_assignee,v_priority,v_tags,auth.uid());
     else
       update own_business.order_operations set assignee_id=v_assignee,priority=v_priority,tags=v_tags,
         version=version+1,updated_by=auth.uid(),updated_at=now()
       where order_id=v_row.order_id;
     end if;
     insert into own_business.order_operation_events(order_id,event_type,reason,before_state,after_state)
     values(v_row.order_id,'bulk_updated',coalesce(v_job.payload->>'reason','Bulk operation')||' • bulk job '||p_job_id::text||' • action '||v_job.action,
       v_row.before_state,v_row.after_state);
     update own_business.order_bulk_operation_job_rows set status='applied',updated_at=now()
       where job_id=p_job_id and row_number=v_row.row_number;
     v_applied:=v_applied+1;
   exception when others then
     v_error:=left(sqlerrm,300);
     update own_business.order_bulk_operation_job_rows set status='failed',error=v_error,updated_at=now()
       where job_id=p_job_id and row_number=v_row.row_number;
     v_failed:=v_failed+1;
   end;
 end loop;
 update own_business.order_bulk_operation_jobs set status=case when v_failed>0 then 'failed' else 'completed' end,
   applied_rows=v_applied,failed_rows=v_failed,completed_at=now()
 where id=p_job_id returning * into v_job;
 return jsonb_build_object('job_id',p_job_id,'status',v_job.status,'applied_rows',v_applied,
   'blocked_rows',v_job.blocked_rows,'failed_rows',v_failed);
end $$;

create or replace function private.admin_get_own_order_bulk_operation(p_job_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_job own_business.order_bulk_operation_jobs%rowtype;v_rows jsonb;
begin
 select * into v_job from own_business.order_bulk_operation_jobs
 where id=p_job_id and created_by=auth.uid();
 if not found or not private.can_manage_orders() then raise exception 'Own order bulk job access denied' using errcode='42501'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'row_number',r.row_number,'order_id',r.order_id,'status',r.status,'reason',r.reason,
   'expected_version',r.expected_version,'before_state',r.before_state,'after_state',r.after_state,'error',r.error
 ) order by r.row_number),'[]'::jsonb) into v_rows
 from own_business.order_bulk_operation_job_rows r where r.job_id=p_job_id;
 return jsonb_build_object('job_id',v_job.id,'action',v_job.action,'payload',v_job.payload,
   'status',v_job.status,'total_rows',v_job.total_rows,'eligible_rows',v_job.eligible_rows,
   'applied_rows',v_job.applied_rows,'blocked_rows',v_job.blocked_rows,'failed_rows',v_job.failed_rows,
   'created_at',v_job.created_at,'completed_at',v_job.completed_at,'rows',v_rows);
end $$;

create or replace function public.admin_preview_own_order_bulk_operation(p_order_ids text[],p_action text,p_payload jsonb default '{}'::jsonb)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_preview_own_order_bulk_operation($1,$2,$3) $$;
create or replace function public.admin_apply_own_order_bulk_operation(p_job_id uuid)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_apply_own_order_bulk_operation($1) $$;
create or replace function public.admin_get_own_order_bulk_operation(p_job_id uuid)
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_get_own_order_bulk_operation($1) $$;

revoke all on function private.admin_preview_own_order_bulk_operation(text[],text,jsonb),
 private.admin_apply_own_order_bulk_operation(uuid),
 private.admin_get_own_order_bulk_operation(uuid),
 public.admin_preview_own_order_bulk_operation(text[],text,jsonb),
 public.admin_apply_own_order_bulk_operation(uuid),
 public.admin_get_own_order_bulk_operation(uuid) from public,anon;
grant execute on function private.admin_preview_own_order_bulk_operation(text[],text,jsonb),
 private.admin_apply_own_order_bulk_operation(uuid),
 private.admin_get_own_order_bulk_operation(uuid),
 public.admin_preview_own_order_bulk_operation(text[],text,jsonb),
 public.admin_apply_own_order_bulk_operation(uuid),
 public.admin_get_own_order_bulk_operation(uuid) to authenticated;

comment on table own_business.order_bulk_operation_jobs is
'Creator-scoped durable dry-run and explicit apply records for safe Own OMS metadata bulk operations only.';
