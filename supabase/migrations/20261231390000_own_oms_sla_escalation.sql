-- Own OMS explicit per-order SLA targets and manually authorized escalation history.
create table if not exists own_business.order_sla_targets (
  order_id text primary key references own_business.orders(id) on delete restrict,
  due_at timestamptz not null,
  status text not null default 'open' check(status in ('open','resolved')),
  escalation_level smallint not null default 0 check(escalation_level between 0 and 5),
  version bigint not null default 1 check(version>0),
  reason text not null check(length(btrim(reason)) between 3 and 500),
  set_by uuid not null default auth.uid() references auth.users(id) on delete restrict,
  updated_by uuid not null default auth.uid() references auth.users(id) on delete restrict,
  resolved_at timestamptz,
  updated_at timestamptz not null default now()
);
create table if not exists own_business.order_sla_events (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  event_type text not null check(event_type in ('target_set','escalated','resolved','reopened')),
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  reason text not null,
  before_state jsonb not null default '{}'::jsonb check(jsonb_typeof(before_state)='object'),
  after_state jsonb not null default '{}'::jsonb check(jsonb_typeof(after_state)='object'),
  created_at timestamptz not null default now()
);
create index if not exists own_order_sla_due_idx
  on own_business.order_sla_targets(status,due_at,escalation_level);
create index if not exists own_order_sla_events_order_idx
  on own_business.order_sla_events(order_id,created_at desc,id);

alter table own_business.order_sla_targets enable row level security;
alter table own_business.order_sla_events enable row level security;
revoke all on own_business.order_sla_targets,own_business.order_sla_events from public,anon,authenticated;
drop policy if exists own_order_sla_read on own_business.order_sla_targets;
create policy own_order_sla_read on own_business.order_sla_targets
for select to authenticated using(private.can_manage_orders());
drop policy if exists own_order_sla_events_read on own_business.order_sla_events;
create policy own_order_sla_events_read on own_business.order_sla_events
for select to authenticated using(private.can_manage_orders());

create or replace function private.reject_own_order_sla_history_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own order SLA history is append-only' using errcode='55000'; end $$;
drop trigger if exists own_order_sla_events_immutable on own_business.order_sla_events;
create trigger own_order_sla_events_immutable before update or delete on own_business.order_sla_events
for each row execute function private.reject_own_order_sla_history_mutation();

create or replace function private.admin_get_own_order_sla(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_sla own_business.order_sla_targets%rowtype;v_events jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then raise exception 'Own order not found' using errcode='P0002'; end if;
 select * into v_sla from own_business.order_sla_targets where order_id=p_order_id;
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,'reason',e.reason,
   'before_state',e.before_state,'after_state',e.after_state,'created_at',e.created_at
 ) order by e.created_at desc,e.id desc),'[]'::jsonb) into v_events
 from own_business.order_sla_events e where e.order_id=p_order_id;
 return jsonb_build_object(
   'order_id',p_order_id,'due_at',v_sla.due_at,'status',coalesce(v_sla.status,'unset'),
   'escalation_level',coalesce(v_sla.escalation_level,0),'version',coalesce(v_sla.version,0),
   'reason',coalesce(v_sla.reason,''),'resolved_at',v_sla.resolved_at,'events',v_events,
   'is_overdue',v_sla.status='open' and v_sla.due_at<now()
 );
end $$;

create or replace function private.admin_set_own_order_sla(
 p_order_id text,p_due_at timestamptz,p_expected_version bigint,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_sla own_business.order_sla_targets%rowtype;v_before jsonb;v_after jsonb;v_event text;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then raise exception 'Own order not found' using errcode='P0002'; end if;
 if p_due_at is null or length(btrim(coalesce(p_reason,''))) not between 3 and 500 then
   raise exception 'SLA due timestamp and a 3–500 character reason are required' using errcode='22023';
 end if;
 select * into v_sla from own_business.order_sla_targets where order_id=p_order_id for update;
 if found then
   if v_sla.version<>p_expected_version then raise exception 'SLA target changed; refresh before saving' using errcode='40001'; end if;
   v_before:=jsonb_build_object('due_at',v_sla.due_at,'status',v_sla.status,'escalation_level',v_sla.escalation_level,'version',v_sla.version);
   update own_business.order_sla_targets set due_at=p_due_at,status='open',resolved_at=null,
     reason=btrim(p_reason),version=version+1,updated_by=auth.uid(),updated_at=now()
   where order_id=p_order_id returning * into v_sla;
 else
   if coalesce(p_expected_version,0)<>0 then raise exception 'SLA target changed; refresh before saving' using errcode='40001'; end if;
   v_before:=jsonb_build_object('status','unset','version',0);
   insert into own_business.order_sla_targets(order_id,due_at,reason)
   values(p_order_id,p_due_at,btrim(p_reason)) returning * into v_sla;
 end if;
 v_after:=jsonb_build_object('due_at',v_sla.due_at,'status',v_sla.status,'escalation_level',v_sla.escalation_level,'version',v_sla.version);
 v_event:=case when v_before->>'status'='resolved' then 'reopened' else 'target_set' end;
 insert into own_business.order_sla_events(order_id,event_type,reason,before_state,after_state)
 values(p_order_id,v_event,btrim(p_reason),v_before,v_after);
 return jsonb_build_object('order_id',p_order_id,'due_at',v_sla.due_at,'status',v_sla.status,
   'escalation_level',v_sla.escalation_level,'version',v_sla.version,'reason',v_sla.reason);
end $$;

create or replace function private.admin_escalate_own_order_sla(
 p_order_id text,p_expected_version bigint,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_sla own_business.order_sla_targets%rowtype;v_before jsonb;v_after jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select * into v_sla from own_business.order_sla_targets where order_id=p_order_id for update;
 if not found then raise exception 'Set an SLA target before escalation' using errcode='P0002'; end if;
 if v_sla.version<>p_expected_version then raise exception 'SLA target changed; refresh before escalation' using errcode='40001'; end if;
 if v_sla.status<>'open' then raise exception 'Resolved SLA cannot be escalated' using errcode='22023'; end if;
 if v_sla.escalation_level>=5 then raise exception 'Maximum manual escalation level reached' using errcode='22023'; end if;
 if length(btrim(coalesce(p_reason,''))) not between 3 and 500 then raise exception 'Escalation reason is required' using errcode='22023'; end if;
 v_before:=jsonb_build_object('due_at',v_sla.due_at,'status',v_sla.status,'escalation_level',v_sla.escalation_level,'version',v_sla.version);
 update own_business.order_sla_targets set escalation_level=escalation_level+1,
   version=version+1,reason=btrim(p_reason),updated_by=auth.uid(),updated_at=now()
 where order_id=p_order_id returning * into v_sla;
 v_after:=jsonb_build_object('due_at',v_sla.due_at,'status',v_sla.status,'escalation_level',v_sla.escalation_level,'version',v_sla.version);
 insert into own_business.order_sla_events(order_id,event_type,reason,before_state,after_state)
 values(p_order_id,'escalated',btrim(p_reason),v_before,v_after);
 return jsonb_build_object('order_id',p_order_id,'due_at',v_sla.due_at,'status',v_sla.status,
   'escalation_level',v_sla.escalation_level,'version',v_sla.version);
end $$;

create or replace function private.admin_resolve_own_order_sla(
 p_order_id text,p_resolved boolean,p_expected_version bigint,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_sla own_business.order_sla_targets%rowtype;v_before jsonb;v_after jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select * into v_sla from own_business.order_sla_targets where order_id=p_order_id for update;
 if not found then raise exception 'Order SLA target not found' using errcode='P0002'; end if;
 if v_sla.version<>p_expected_version then raise exception 'SLA target changed; refresh before resolving' using errcode='40001'; end if;
 if length(btrim(coalesce(p_reason,''))) not between 3 and 500 then raise exception 'Resolution reason is required' using errcode='22023'; end if;
 v_before:=jsonb_build_object('due_at',v_sla.due_at,'status',v_sla.status,'escalation_level',v_sla.escalation_level,'version',v_sla.version);
 update own_business.order_sla_targets set status=case when p_resolved then 'resolved' else 'open' end,
   resolved_at=case when p_resolved then now() else null end,
   reason=btrim(p_reason),version=version+1,updated_by=auth.uid(),updated_at=now()
 where order_id=p_order_id returning * into v_sla;
 v_after:=jsonb_build_object('due_at',v_sla.due_at,'status',v_sla.status,'escalation_level',v_sla.escalation_level,'version',v_sla.version);
 insert into own_business.order_sla_events(order_id,event_type,reason,before_state,after_state)
 values(p_order_id,case when p_resolved then 'resolved' else 'reopened' end,btrim(p_reason),v_before,v_after);
 return jsonb_build_object('order_id',p_order_id,'due_at',v_sla.due_at,'status',v_sla.status,
   'escalation_level',v_sla.escalation_level,'version',v_sla.version,'resolved_at',v_sla.resolved_at);
end $$;

create or replace function private.admin_get_own_order_sla_queue(
 p_filter text default 'all',p_offset integer default 0,p_limit integer default 50
) returns table(
 order_id text,due_at timestamptz,sla_status text,is_overdue boolean,
 escalation_level smallint,assignee_id uuid,priority text,customer_name text,phone text
)
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_filter not in ('all','due','overdue','resolved') or p_offset<0 or p_limit<1 or p_limit>100 then
   raise exception 'Invalid SLA queue request' using errcode='22023';
 end if;
 return query
 select s.order_id,s.due_at,s.status,(s.status='open' and s.due_at<now()),
   s.escalation_level,o.assignee_id,o.priority,ord.customer_name,ord.phone
 from own_business.order_sla_targets s
 join own_business.orders ord on ord.id=s.order_id
 left join own_business.order_operations o on o.order_id=s.order_id
 where (p_filter='all' or (p_filter='due' and s.status='open' and s.due_at>=now()) or
   (p_filter='overdue' and s.status='open' and s.due_at<now()) or
   (p_filter='resolved' and s.status='resolved'))
 order by case when s.status='open' and s.due_at<now() then 0 else 1 end,
   s.due_at asc,s.order_id
 offset p_offset limit p_limit;
end $$;

create or replace function public.admin_get_own_order_sla(p_order_id text)
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_get_own_order_sla($1) $$;
create or replace function public.admin_set_own_order_sla(p_order_id text,p_due_at timestamptz,p_expected_version bigint,p_reason text)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_set_own_order_sla($1,$2,$3,$4) $$;
create or replace function public.admin_escalate_own_order_sla(p_order_id text,p_expected_version bigint,p_reason text)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_escalate_own_order_sla($1,$2,$3) $$;
create or replace function public.admin_resolve_own_order_sla(p_order_id text,p_resolved boolean,p_expected_version bigint,p_reason text)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_resolve_own_order_sla($1,$2,$3,$4) $$;
create or replace function public.admin_get_own_order_sla_queue(p_filter text default 'all',p_offset integer default 0,p_limit integer default 50)
returns table(order_id text,due_at timestamptz,sla_status text,is_overdue boolean,
 escalation_level smallint,assignee_id uuid,priority text,customer_name text,phone text)
language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select * from private.admin_get_own_order_sla_queue($1,$2,$3) $$;

revoke all on function private.admin_get_own_order_sla(text),
 private.admin_set_own_order_sla(text,timestamptz,bigint,text),
 private.admin_escalate_own_order_sla(text,bigint,text),
 private.admin_resolve_own_order_sla(text,boolean,bigint,text),
 private.admin_get_own_order_sla_queue(text,integer,integer),
 public.admin_get_own_order_sla(text),
 public.admin_set_own_order_sla(text,timestamptz,bigint,text),
 public.admin_escalate_own_order_sla(text,bigint,text),
 public.admin_resolve_own_order_sla(text,boolean,bigint,text),
 public.admin_get_own_order_sla_queue(text,integer,integer) from public,anon;
grant execute on function private.admin_get_own_order_sla(text),
 private.admin_set_own_order_sla(text,timestamptz,bigint,text),
 private.admin_escalate_own_order_sla(text,bigint,text),
 private.admin_resolve_own_order_sla(text,boolean,bigint,text),
 private.admin_get_own_order_sla_queue(text,integer,integer),
 public.admin_get_own_order_sla(text),
 public.admin_set_own_order_sla(text,timestamptz,bigint,text),
 public.admin_escalate_own_order_sla(text,bigint,text),
 public.admin_resolve_own_order_sla(text,boolean,bigint,text),
 public.admin_get_own_order_sla_queue(text,integer,integer) to authenticated;

comment on table own_business.order_sla_targets is
'Operator-supplied per-order SLA target and manual escalation state; no default duration or automatic escalation is assumed.';
comment on table own_business.order_sla_events is
'Append-only Own OMS SLA target, escalation and resolution history.';
