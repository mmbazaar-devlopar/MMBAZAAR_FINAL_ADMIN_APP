-- Own OMS assignment, priority, tags and internal-only note timeline.
create table if not exists own_business.order_operations (
  order_id text primary key references own_business.orders(id) on delete restrict,
  assignee_id uuid references auth.users(id) on delete set null,
  priority text not null default 'normal' check(priority in ('low','normal','high','urgent')),
  tags text[] not null default '{}'::text[],
  version bigint not null default 1 check(version>0),
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now(),
  check(cardinality(tags)<=12)
);
create table if not exists own_business.order_internal_notes (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  note text not null check(length(btrim(note)) between 1 and 2000),
  created_by uuid not null default auth.uid() references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create table if not exists own_business.order_operation_events (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  event_type text not null check(event_type in ('assigned','unassigned','priority_changed','tags_updated','internal_note_added')),
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  reason text not null default '',
  before_state jsonb not null default '{}'::jsonb check(jsonb_typeof(before_state)='object'),
  after_state jsonb not null default '{}'::jsonb check(jsonb_typeof(after_state)='object'),
  created_at timestamptz not null default now()
);
create index if not exists own_order_operations_assignee_priority_idx
  on own_business.order_operations(assignee_id,priority,updated_at desc);
create index if not exists own_order_internal_notes_order_idx
  on own_business.order_internal_notes(order_id,created_at desc,id);
create index if not exists own_order_operation_events_order_idx
  on own_business.order_operation_events(order_id,created_at desc,id);

alter table own_business.order_operations enable row level security;
alter table own_business.order_internal_notes enable row level security;
alter table own_business.order_operation_events enable row level security;
revoke all on own_business.order_operations,own_business.order_internal_notes,own_business.order_operation_events
from public,anon,authenticated;
drop policy if exists own_order_operations_read on own_business.order_operations;
create policy own_order_operations_read on own_business.order_operations
for select to authenticated using(private.can_manage_orders());
drop policy if exists own_order_internal_notes_read on own_business.order_internal_notes;
create policy own_order_internal_notes_read on own_business.order_internal_notes
for select to authenticated using(private.can_manage_orders());
drop policy if exists own_order_operation_events_read on own_business.order_operation_events;
create policy own_order_operation_events_read on own_business.order_operation_events
for select to authenticated using(private.can_manage_orders());

create or replace function private.reject_own_order_operations_history_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own order operation history is append-only' using errcode='55000'; end $$;
drop trigger if exists own_order_internal_notes_immutable on own_business.order_internal_notes;
create trigger own_order_internal_notes_immutable before update or delete on own_business.order_internal_notes
for each row execute function private.reject_own_order_operations_history_mutation();
drop trigger if exists own_order_operation_events_immutable on own_business.order_operation_events;
create trigger own_order_operation_events_immutable before update or delete on own_business.order_operation_events
for each row execute function private.reject_own_order_operations_history_mutation();

create or replace function private.admin_get_own_order_operations(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_operation own_business.order_operations%rowtype;
        v_notes jsonb;v_events jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 select * into v_operation from own_business.order_operations where order_id=p_order_id;
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',n.id,'note',n.note,'created_by',n.created_by,'created_at',n.created_at
 ) order by n.created_at desc,n.id desc),'[]'::jsonb) into v_notes
 from own_business.order_internal_notes n where n.order_id=p_order_id;
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,'reason',e.reason,
   'before_state',e.before_state,'after_state',e.after_state,'created_at',e.created_at
 ) order by e.created_at desc,e.id desc),'[]'::jsonb) into v_events
 from own_business.order_operation_events e where e.order_id=p_order_id;
 return jsonb_build_object(
   'order_id',p_order_id,'assignee_id',v_operation.assignee_id,
   'priority',coalesce(v_operation.priority,'normal'),'tags',to_jsonb(coalesce(v_operation.tags,'{}'::text[])),
   'version',coalesce(v_operation.version,0),'notes',v_notes,'events',v_events
 );
end $$;

create or replace function private.admin_update_own_order_operations(
 p_order_id text,p_assignee_id uuid,p_priority text,p_tags text[],
 p_expected_version bigint,p_reason text,p_assign_to_me boolean default false
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_existing own_business.order_operations%rowtype;
        v_before jsonb;v_after jsonb;v_tags text[];
        v_event_type text;v_assignee_id uuid;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 v_assignee_id:=case when coalesce(p_assign_to_me,false) then auth.uid() else p_assignee_id end;
 if v_assignee_id is not null and v_assignee_id<>auth.uid() then
   raise exception 'Assignment is limited to the current operator until staff eligibility lookup is available' using errcode='42501';
 end if;
 if coalesce(p_priority,'') not in ('low','normal','high','urgent') then
   raise exception 'Invalid order priority' using errcode='22023';
 end if;
 if length(btrim(coalesce(p_reason,'')))<3 or length(btrim(p_reason))>500 then
   raise exception 'A 3–500 character reason is required' using errcode='22023';
 end if;
 select coalesce(array_agg(distinct lower(btrim(tag))),'{}'::text[]) into v_tags
 from unnest(coalesce(p_tags,'{}'::text[])) tag
 where nullif(btrim(tag),'') is not null;
 if cardinality(v_tags)>12 or exists(select 1 from unnest(v_tags) tag where length(tag)>32) then
   raise exception 'At most 12 tags of 32 characters each are allowed' using errcode='22023';
 end if;
 select * into v_existing from own_business.order_operations
 where order_id=p_order_id for update;
 if found then
   if v_existing.version<>p_expected_version then
     raise exception 'Order operation record changed; refresh before saving' using errcode='40001';
   end if;
   v_before:=jsonb_build_object('assignee_id',v_existing.assignee_id,'priority',v_existing.priority,'tags',v_existing.tags,'version',v_existing.version);
   update own_business.order_operations set assignee_id=v_assignee_id,priority=p_priority,tags=v_tags,
     version=version+1,updated_by=auth.uid(),updated_at=now()
   where order_id=p_order_id returning * into v_existing;
 else
   if coalesce(p_expected_version,0)<>0 then
     raise exception 'Order operation record changed; refresh before saving' using errcode='40001';
   end if;
   v_before:=jsonb_build_object('assignee_id',null,'priority','normal','tags','[]'::jsonb,'version',0);
   insert into own_business.order_operations(order_id,assignee_id,priority,tags,updated_by)
   values(p_order_id,v_assignee_id,p_priority,v_tags,auth.uid()) returning * into v_existing;
 end if;
 v_after:=jsonb_build_object('assignee_id',v_existing.assignee_id,'priority',v_existing.priority,'tags',v_existing.tags,'version',v_existing.version);
 v_event_type:=case
   when (v_before->>'assignee_id') is distinct from (v_after->>'assignee_id') then
     case when v_existing.assignee_id is null then 'unassigned' else 'assigned' end
   when v_before->>'priority' is distinct from v_after->>'priority' then 'priority_changed'
   else 'tags_updated' end;
 insert into own_business.order_operation_events(order_id,event_type,reason,before_state,after_state)
 values(p_order_id,v_event_type,btrim(p_reason),v_before,v_after);
 return jsonb_build_object('order_id',p_order_id,'assignee_id',v_existing.assignee_id,
   'priority',v_existing.priority,'tags',to_jsonb(v_existing.tags),'version',v_existing.version);
end $$;

create or replace function private.admin_add_own_order_internal_note(p_order_id text,p_note text)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_note own_business.order_internal_notes%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 if length(btrim(coalesce(p_note,''))) not between 1 and 2000 then
   raise exception 'Internal note must contain 1–2000 characters' using errcode='22023';
 end if;
 insert into own_business.order_internal_notes(order_id,note,created_by)
 values(p_order_id,btrim(p_note),auth.uid()) returning * into v_note;
 insert into own_business.order_operation_events(order_id,event_type,reason,before_state,after_state)
 values(p_order_id,'internal_note_added','Internal-only note added','{}'::jsonb,
   jsonb_build_object('note_id',v_note.id,'created_at',v_note.created_at));
 return jsonb_build_object('id',v_note.id,'order_id',p_order_id,'created_at',v_note.created_at);
end $$;

create or replace function public.admin_get_own_order_operations(p_order_id text)
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_get_own_order_operations($1) $$;
create or replace function public.admin_update_own_order_operations(
 p_order_id text,p_assignee_id uuid,p_priority text,p_tags text[],p_expected_version bigint,p_reason text,p_assign_to_me boolean default false
) returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_update_own_order_operations($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_add_own_order_internal_note(p_order_id text,p_note text)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_add_own_order_internal_note($1,$2) $$;

revoke all on function private.admin_get_own_order_operations(text),
 private.admin_update_own_order_operations(text,uuid,text,text[],bigint,text,boolean),
 private.admin_add_own_order_internal_note(text,text),
 public.admin_get_own_order_operations(text),
 public.admin_update_own_order_operations(text,uuid,text,text[],bigint,text,boolean),
 public.admin_add_own_order_internal_note(text,text) from public,anon;
grant execute on function private.admin_get_own_order_operations(text),
 private.admin_update_own_order_operations(text,uuid,text,text[],bigint,text),
 private.admin_add_own_order_internal_note(text,text),
 public.admin_get_own_order_operations(text),
 public.admin_update_own_order_operations(text,uuid,text,text[],bigint,text),
 public.admin_add_own_order_internal_note(text,text) to authenticated;

comment on table own_business.order_internal_notes is
'Internal-only Own OMS notes. Notes are immutable and never exposed through customer order projections.';
comment on table own_business.order_operation_events is
'Append-only Own OMS assignment, priority, tags and internal-note audit timeline.';
