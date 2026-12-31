-- Own statement dispute queue filters, per-case workflow assignment and manual escalation.
create table if not exists own_business.collection_statement_dispute_workflow (
  dispute_id uuid primary key references own_business.collection_statement_disputes(id) on delete restrict,
  assignee_id uuid references auth.users(id) on delete set null,
  priority text not null default 'normal' check(priority in ('low','normal','high','urgent')),
  sla_due_at timestamptz,
  escalation_level smallint not null default 0 check(escalation_level between 0 and 5),
  version bigint not null default 1 check(version>0),
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);
create table if not exists own_business.collection_statement_dispute_workflow_events (
  id uuid primary key default gen_random_uuid(),
  dispute_id uuid not null references own_business.collection_statement_disputes(id) on delete restrict,
  event_type text not null check(event_type in ('assigned','unassigned','priority_changed','sla_target_set','escalated','workflow_updated')),
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  reason text not null check(length(btrim(reason)) between 3 and 500),
  before_state jsonb not null default '{}'::jsonb check(jsonb_typeof(before_state)='object'),
  after_state jsonb not null default '{}'::jsonb check(jsonb_typeof(after_state)='object'),
  created_at timestamptz not null default now()
);
create index if not exists own_statement_dispute_workflow_due_idx
 on own_business.collection_statement_dispute_workflow(sla_due_at,priority,updated_at desc);
create index if not exists own_statement_dispute_workflow_events_idx
 on own_business.collection_statement_dispute_workflow_events(dispute_id,created_at desc,id);
alter table own_business.collection_statement_dispute_workflow enable row level security;
alter table own_business.collection_statement_dispute_workflow_events enable row level security;
revoke all on own_business.collection_statement_dispute_workflow,
 own_business.collection_statement_dispute_workflow_events from public,anon,authenticated;
drop policy if exists own_statement_dispute_workflow_read on own_business.collection_statement_dispute_workflow;
create policy own_statement_dispute_workflow_read on own_business.collection_statement_dispute_workflow
for select to authenticated using(private.can_manage_finance());
drop policy if exists own_statement_dispute_workflow_events_read on own_business.collection_statement_dispute_workflow_events;
create policy own_statement_dispute_workflow_events_read on own_business.collection_statement_dispute_workflow_events
for select to authenticated using(private.can_manage_finance());

create or replace function private.reject_own_statement_dispute_workflow_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Dispute workflow history is append-only' using errcode='55000'; end $$;
drop trigger if exists own_statement_dispute_workflow_events_immutable on own_business.collection_statement_dispute_workflow_events;
create trigger own_statement_dispute_workflow_events_immutable before update or delete
on own_business.collection_statement_dispute_workflow_events for each row
execute function private.reject_own_statement_dispute_workflow_event_mutation();

create or replace function private.admin_get_own_statement_dispute_queue(
 p_query text default '',p_status text default 'all',p_dispute_type text default 'all',
 p_priority text default 'all',p_sla_filter text default 'all',
 p_offset integer default 0,p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_query text:=lower(btrim(coalesce(p_query,'')));
        v_total integer;v_rows jsonb;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if length(v_query)>120 or p_offset<0 or p_limit<1 or p_limit>100
   or p_status not in ('all','open','under_review','resolved','rejected')
   or p_dispute_type not in ('all','duplicate_reference','amount_mismatch','missing_collection','unrecognized_transaction','fee_variance','chargeback','other')
   or p_priority not in ('all','low','normal','high','urgent')
   or p_sla_filter not in ('all','due','overdue','no_target') then
   raise exception 'Invalid statement dispute queue filter' using errcode='22023';
 end if;
 with latest as (
   select distinct on(e.dispute_id) e.dispute_id,e.new_status
   from own_business.collection_statement_dispute_events e
   order by e.dispute_id,e.created_at desc,e.id desc
 ), filtered as (
   select d.id,d.import_id,d.statement_row_id,d.collection_id,d.dispute_type,d.subject,d.description,
     d.opened_at,coalesce(l.new_status,'open') status,
     w.assignee_id,coalesce(w.priority,'normal') priority,w.sla_due_at,
     coalesce(w.escalation_level,0) escalation_level,coalesce(w.version,0) version
   from own_business.collection_statement_disputes d
   left join latest l on l.dispute_id=d.id
   left join own_business.collection_statement_dispute_workflow w on w.dispute_id=d.id
   where (p_status='all' or coalesce(l.new_status,'open')=p_status)
     and (p_dispute_type='all' or d.dispute_type=p_dispute_type)
     and (p_priority='all' or coalesce(w.priority,'normal')=p_priority)
     and (
       p_sla_filter='all'
       or (p_sla_filter='due' and w.sla_due_at is not null and w.sla_due_at>=now() and coalesce(l.new_status,'open') in ('open','under_review'))
       or (p_sla_filter='overdue' and w.sla_due_at is not null and w.sla_due_at<now() and coalesce(l.new_status,'open') in ('open','under_review'))
       or (p_sla_filter='no_target' and w.sla_due_at is null and coalesce(l.new_status,'open') in ('open','under_review'))
     )
     and (
       v_query='' or strpos(lower(d.subject),v_query)>0 or strpos(lower(d.description),v_query)>0
       or strpos(lower(d.dispute_type),v_query)>0 or strpos(lower(d.id::text),v_query)>0
       or strpos(lower(d.import_id::text),v_query)>0 or strpos(lower(d.statement_row_id::text),v_query)>0
       or strpos(lower(coalesce(d.collection_id::text,'')),v_query)>0
     )
 )
 select count(*)::integer into v_total from filtered;
 select coalesce(jsonb_agg(jsonb_build_object(
   'dispute_id',q.id,'import_id',q.import_id,'statement_row_id',q.statement_row_id,
   'collection_id',q.collection_id,'dispute_type',q.dispute_type,'subject',q.subject,
   'description',q.description,'opened_at',q.opened_at,'status',q.status,
   'assignee_id',q.assignee_id,'priority',q.priority,'sla_due_at',q.sla_due_at,
   'escalation_level',q.escalation_level,'version',q.version
 ) order by q.opened_at desc,q.id desc),'[]'::jsonb) into v_rows
 from (
   select * from filtered order by opened_at desc,id desc offset p_offset limit p_limit
 ) q;
 return jsonb_build_object('total_count',v_total,'offset',p_offset,'limit',p_limit,'rows',v_rows);
end $$;

create or replace function private.admin_update_own_statement_dispute_workflow(
 p_dispute_id uuid,p_assignee_id uuid,p_assign_to_me boolean,
 p_priority text,p_sla_due_at timestamptz,p_set_sla boolean,p_escalate boolean,
 p_expected_version bigint,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_current own_business.collection_statement_dispute_workflow%rowtype;
        v_assignee uuid;v_status text;v_before jsonb;v_after jsonb;v_event text;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.collection_statement_disputes where id=p_dispute_id) then
   raise exception 'Statement dispute not found' using errcode='P0002';
 end if;
 select e.new_status into v_status from own_business.collection_statement_dispute_events e
 where e.dispute_id=p_dispute_id order by e.created_at desc,e.id desc limit 1;
 if coalesce(v_status,'open') not in ('open','under_review') then
   raise exception 'Resolved/rejected dispute cannot be assigned or escalated' using errcode='22023';
 end if;
 if length(btrim(coalesce(p_reason,''))) not between 3 and 500 then
   raise exception 'Workflow reason must contain 3–500 characters' using errcode='22023';
 end if;
 if p_priority is not null and p_priority not in ('low','normal','high','urgent') then
   raise exception 'Invalid dispute priority' using errcode='22023';
 end if;
 if coalesce(p_set_sla,false) and p_sla_due_at is null then
   raise exception 'SLA due timestamp is required' using errcode='22023';
 end if;
 v_assignee:=case when coalesce(p_assign_to_me,false) then auth.uid() else p_assignee_id end;
 if v_assignee is not null and v_assignee<>auth.uid() then
   raise exception 'Dispute assignment is limited to the current operator until staff eligibility lookup is available' using errcode='42501';
 end if;
 select * into v_current from own_business.collection_statement_dispute_workflow
 where dispute_id=p_dispute_id for update;
 if found then
   if v_current.version<>p_expected_version then raise exception 'Dispute workflow changed; refresh before saving' using errcode='40001'; end if;
   if coalesce(p_escalate,false) and v_current.sla_due_at is null then
     raise exception 'Set a dispute SLA target before escalation' using errcode='22023';
   end if;
   v_before:=jsonb_build_object('assignee_id',v_current.assignee_id,'priority',v_current.priority,
     'sla_due_at',v_current.sla_due_at,'escalation_level',v_current.escalation_level,'version',v_current.version);
   update own_business.collection_statement_dispute_workflow set
     assignee_id=case when p_assign_to_me or p_assignee_id is not null then v_assignee else assignee_id end,
     priority=coalesce(p_priority,priority),
     sla_due_at=case when coalesce(p_set_sla,false) then p_sla_due_at else sla_due_at end,
     escalation_level=case when coalesce(p_escalate,false) then escalation_level+1 else escalation_level end,
     version=version+1,updated_by=auth.uid(),updated_at=now()
   where dispute_id=p_dispute_id returning * into v_current;
 else
   if coalesce(p_expected_version,0)<>0 then raise exception 'Dispute workflow changed; refresh before saving' using errcode='40001'; end if;
   if coalesce(p_escalate,false) then raise exception 'Set a dispute SLA target before escalation' using errcode='22023'; end if;
   v_before:=jsonb_build_object('assignee_id',null,'priority','normal','sla_due_at',null,'escalation_level',0,'version',0);
   insert into own_business.collection_statement_dispute_workflow(
     dispute_id,assignee_id,priority,sla_due_at,updated_by
   ) values(p_dispute_id,v_assignee,coalesce(p_priority,'normal'),
     case when coalesce(p_set_sla,false) then p_sla_due_at else null end,auth.uid())
   returning * into v_current;
 end if;
 if v_current.escalation_level>5 then raise exception 'Maximum dispute escalation level reached' using errcode='22023'; end if;
 v_after:=jsonb_build_object('assignee_id',v_current.assignee_id,'priority',v_current.priority,
   'sla_due_at',v_current.sla_due_at,'escalation_level',v_current.escalation_level,'version',v_current.version);
 v_event:=case
   when coalesce(p_escalate,false) then 'escalated'
   when coalesce(p_set_sla,false) then 'sla_target_set'
   when (v_before->>'assignee_id') is distinct from (v_after->>'assignee_id') then
     case when v_current.assignee_id is null then 'unassigned' else 'assigned' end
   when p_priority is not null then 'priority_changed'
   else 'workflow_updated'
 end;
 insert into own_business.collection_statement_dispute_workflow_events(
   dispute_id,event_type,reason,before_state,after_state
 ) values(p_dispute_id,v_event,btrim(p_reason),v_before,v_after);
 return jsonb_build_object('dispute_id',p_dispute_id,'assignee_id',v_current.assignee_id,
   'priority',v_current.priority,'sla_due_at',v_current.sla_due_at,
   'escalation_level',v_current.escalation_level,'version',v_current.version);
end $$;

create or replace function private.admin_get_own_statement_dispute_workflow(p_dispute_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
declare v own_business.collection_statement_dispute_workflow%rowtype;v_events jsonb;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.collection_statement_disputes where id=p_dispute_id) then
   raise exception 'Statement dispute not found' using errcode='P0002';
 end if;
 select * into v from own_business.collection_statement_dispute_workflow where dispute_id=p_dispute_id;
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,'reason',e.reason,
   'before_state',e.before_state,'after_state',e.after_state,'created_at',e.created_at
 ) order by e.created_at desc,e.id desc),'[]'::jsonb) into v_events
 from own_business.collection_statement_dispute_workflow_events e where e.dispute_id=p_dispute_id;
 return jsonb_build_object('dispute_id',p_dispute_id,'assignee_id',v.assignee_id,
   'priority',coalesce(v.priority,'normal'),'sla_due_at',v.sla_due_at,
   'escalation_level',coalesce(v.escalation_level,0),'version',coalesce(v.version,0),'events',v_events);
end $;

create or replace function public.admin_get_own_statement_dispute_workflow(p_dispute_id uuid)
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $ select private.admin_get_own_statement_dispute_workflow($1) $;
create or replace function public.admin_get_own_statement_dispute_queue(
 p_query text default '',p_status text default 'all',p_dispute_type text default 'all',
 p_priority text default 'all',p_sla_filter text default 'all',
 p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_get_own_statement_dispute_queue($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_update_own_statement_dispute_workflow(
 p_dispute_id uuid,p_assignee_id uuid,p_assign_to_me boolean,p_priority text,
 p_sla_due_at timestamptz,p_set_sla boolean,p_escalate boolean,p_expected_version bigint,p_reason text
) returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_update_own_statement_dispute_workflow($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;

revoke all on function
 private.admin_get_own_statement_dispute_workflow(uuid),
 private.admin_get_own_statement_dispute_queue(text,text,text,text,text,integer,integer),
 private.admin_update_own_statement_dispute_workflow(uuid,uuid,boolean,text,timestamptz,boolean,boolean,bigint,text),
 public.admin_get_own_statement_dispute_workflow(uuid),
 public.admin_get_own_statement_dispute_queue(text,text,text,text,text,integer,integer),
 public.admin_update_own_statement_dispute_workflow(uuid,uuid,boolean,text,timestamptz,boolean,boolean,bigint,text)
from public,anon;
grant execute on function
 private.admin_get_own_statement_dispute_workflow(uuid),
 private.admin_get_own_statement_dispute_queue(text,text,text,text,text,integer,integer),
 private.admin_update_own_statement_dispute_workflow(uuid,uuid,boolean,text,timestamptz,boolean,boolean,bigint,text),
 public.admin_get_own_statement_dispute_workflow(uuid),
 public.admin_get_own_statement_dispute_queue(text,text,text,text,text,integer,integer),
 public.admin_update_own_statement_dispute_workflow(uuid,uuid,boolean,text,timestamptz,boolean,boolean,bigint,text)
to authenticated;

comment on table own_business.collection_statement_dispute_workflow is
'Own statement dispute assignment, priority and operator-defined SLA metadata; status remains in the immutable dispute event ledger.';
