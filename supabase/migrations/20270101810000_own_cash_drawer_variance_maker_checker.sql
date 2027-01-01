-- Non-zero Own cash drawer variance requires independent finance approval.
alter table own_business.cash_drawer_sessions
 add column if not exists close_status text not null default 'not_requested',
 add column if not exists close_request_id uuid,
 add column if not exists close_requested_by uuid references auth.users(id) on delete restrict,
 add column if not exists close_requested_at timestamptz,
 add column if not exists close_approved_by uuid references auth.users(id) on delete restrict,
 add column if not exists close_decision_reason text not null default '',
 add column if not exists version bigint not null default 1;

update own_business.cash_drawer_sessions
set close_status=case when status='closed' then 'legacy_closed' else 'not_requested' end
where close_status='not_requested' and status='closed';

alter table own_business.cash_drawer_sessions
 drop constraint if exists cash_drawer_sessions_check;
alter table own_business.cash_drawer_sessions
 drop constraint if exists own_cash_drawer_close_state_check;
alter table own_business.cash_drawer_sessions
 add constraint own_cash_drawer_close_state_check check(
   close_status in ('not_requested','pending','approved','rejected','zero_variance','legacy_closed')
   and version>0
   and (
     (status='open' and closed_at is null and closed_by is null and (
       (close_status='pending' and counted_cash is not null and expected_cash is not null
         and variance is not null and close_request_id is not null
         and close_requested_by is not null and close_requested_at is not null
         and length(btrim(variance_reason))>0)
       or
       (close_status in ('not_requested','rejected') and counted_cash is null
         and expected_cash is null and variance is null)
     ))
     or
     (status='closed' and closed_at is not null and closed_by is not null
       and counted_cash is not null and expected_cash is not null and variance is not null
       and close_status in ('approved','zero_variance','legacy_closed'))
   )
 );

create table if not exists own_business.cash_drawer_close_approval_events (
 id uuid primary key default gen_random_uuid(),
 action_request_id uuid not null unique,
 session_id uuid not null references own_business.cash_drawer_sessions(id) on delete restrict,
 event_type text not null check(event_type in ('close_requested','close_approved','close_rejected')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 reason text not null,
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.cash_drawer_close_approval_events enable row level security;
revoke all on own_business.cash_drawer_close_approval_events from public,anon,authenticated;
drop trigger if exists own_cash_drawer_close_approval_events_immutable
 on own_business.cash_drawer_close_approval_events;
create trigger own_cash_drawer_close_approval_events_immutable
 before update or delete on own_business.cash_drawer_close_approval_events
 for each row execute function private.prevent_own_cash_drawer_event_mutation();

create or replace function private.guard_own_cash_drawer_pending_close()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_pending boolean;
begin
 if tg_table_name='customer_collections' then
   if new.payment_channel not in ('cash','cod_cash') then return new; end if;
 elsif tg_table_name='customer_refunds' then
   if new.payment_channel not in ('cash','cod_cash') then return new; end if;
 elsif tg_table_name='cash_drawer_events' then
   if new.event_type not in ('cash_in','cash_out') then return new; end if;
 else
   return new;
 end if;
 if tg_table_name='cash_drawer_events' then
   select exists(select 1 from own_business.cash_drawer_sessions s
     where s.id=new.session_id and s.status='open' and s.close_status='pending')
   into v_pending;
 else
   select exists(select 1 from own_business.cash_drawer_sessions s
     where s.status='open' and s.close_status='pending')
   into v_pending;
 end if;
 if v_pending then
   raise exception 'Cash drawer close is pending independent variance approval; physical cash movements are paused'
     using errcode='55000';
 end if;
 return new;
end $$;

drop trigger if exists own_cash_drawer_pending_collection_guard on own_business.customer_collections;
create trigger own_cash_drawer_pending_collection_guard
 before insert on own_business.customer_collections
 for each row execute function private.guard_own_cash_drawer_pending_close();
drop trigger if exists own_cash_drawer_pending_refund_guard on own_business.customer_refunds;
create trigger own_cash_drawer_pending_refund_guard
 before insert on own_business.customer_refunds
 for each row execute function private.guard_own_cash_drawer_pending_close();
drop trigger if exists own_cash_drawer_pending_movement_guard on own_business.cash_drawer_events;
create trigger own_cash_drawer_pending_movement_guard
 before insert on own_business.cash_drawer_events
 for each row execute function private.guard_own_cash_drawer_pending_close();

create or replace function private.admin_get_own_cash_drawer(p_session_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_session own_business.cash_drawer_sessions%rowtype;
 v_until timestamptz;
 v_collected numeric(14,2):=0;
 v_refunded numeric(14,2):=0;
 v_movements numeric(14,2):=0;
 v_unclassified numeric(14,2):=0;
 v_unclassified_count integer:=0;
 v_expected numeric(14,2);
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 select * into v_session from own_business.cash_drawer_sessions where id=p_session_id;
 if not found then raise exception 'Cash drawer session not found' using errcode='P0002'; end if;
 v_until:=coalesce(v_session.closed_at,now());
 select coalesce(sum(c.amount),0) into v_collected from own_business.customer_collections c
 where c.received_at>v_session.opened_at and c.received_at<=v_until
 and c.payment_channel in ('cash','cod_cash');
 select coalesce(sum(r.amount),0) into v_refunded from own_business.customer_refunds r
 where r.processed_at>v_session.opened_at and r.processed_at<=v_until
 and r.payment_channel in ('cash','cod_cash');
 select coalesce(sum(case when e.event_type='cash_in' then e.amount
   when e.event_type='cash_out' then -e.amount else 0 end),0) into v_movements
 from own_business.cash_drawer_events e where e.session_id=p_session_id and e.created_at<=v_until;
 select coalesce(sum(c.amount),0),count(*)::integer into v_unclassified,v_unclassified_count
 from own_business.customer_collections c where c.received_at>v_session.opened_at
 and c.received_at<=v_until and c.payment_channel is null;
 v_expected:=coalesce(v_session.opening_float,0)+v_collected-v_refunded+v_movements;
 if v_session.status='closed' or v_session.close_status='pending' then
   v_expected:=v_session.expected_cash;
   v_unclassified:=v_session.unclassified_amount;
   v_unclassified_count:=v_session.unclassified_count;
 end if;
 return jsonb_build_object(
   'session_id',v_session.id,'drawer_key',v_session.drawer_key,'business_date',v_session.business_date,
   'status',v_session.status,'close_status',v_session.close_status,'version',v_session.version,
   'close_request_id',v_session.close_request_id,'close_requested_by',v_session.close_requested_by,
   'close_requested_at',v_session.close_requested_at,'close_approved_by',v_session.close_approved_by,
   'close_decision_reason',v_session.close_decision_reason,
   'opening_float',v_session.opening_float,'cash_collections',v_collected,'cash_refunds',v_refunded,
   'manual_net_movements',v_movements,'expected_cash',v_expected,
   'counted_cash',v_session.counted_cash,'variance',v_session.variance,
   'variance_reason',v_session.variance_reason,
   'unclassified_collection_amount',v_unclassified,'unclassified_collection_count',v_unclassified_count,
   'note',v_session.note,'opened_at',v_session.opened_at,'closed_at',v_session.closed_at,
   'events',coalesce((
     select jsonb_agg(event_row.payload order by event_row.created_at desc,event_row.id desc)
     from (
       select e.id,e.created_at,jsonb_build_object(
         'event_id',e.id,'event_type',e.event_type,'amount',e.amount,
         'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at
       ) as payload from own_business.cash_drawer_events e where e.session_id=p_session_id
       union all
       select ce.id,ce.created_at,jsonb_build_object(
         'event_id',ce.id,'event_type',ce.event_type,'amount',coalesce((ce.payload->>'counted_cash')::numeric,0),
         'reason',ce.reason,'actor_id',ce.actor_id,'created_at',ce.created_at
       ) as payload from own_business.cash_drawer_close_approval_events ce where ce.session_id=p_session_id
     ) event_row
   ),'[]'::jsonb)
 );
end $$;

create or replace function private.admin_close_own_cash_drawer_v2(
 p_request_id uuid,p_session_id uuid,p_counted_cash numeric,p_variance_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_session own_business.cash_drawer_sessions%rowtype;
 v_expected numeric(14,2);
 v_collected numeric(14,2);
 v_refunded numeric(14,2);
 v_movements numeric(14,2);
 v_unclassified numeric(14,2);
 v_unclassified_count integer;
 v_variance numeric(14,2);
 v_reason text:=btrim(coalesce(p_variance_reason,''));
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_request_id is null or p_session_id is null or p_counted_cash is null
   or p_counted_cash<0 or p_counted_cash<>round(p_counted_cash,2)
   or length(v_reason)>1000 then
   raise exception 'Cash close count is invalid' using errcode='22023';
 end if;
 select * into v_session from own_business.cash_drawer_sessions where id=p_session_id for update;
 if not found then raise exception 'Cash drawer session not found' using errcode='P0002'; end if;
 if v_session.status='closed' then
   if v_session.counted_cash=p_counted_cash and v_session.variance_reason=v_reason then
     return private.admin_get_own_cash_drawer(p_session_id);
   end if;
   raise exception 'Cash drawer is already closed with a different count' using errcode='23505';
 end if;
 if v_session.close_status='pending' then
   if v_session.counted_cash=p_counted_cash and v_session.variance_reason=v_reason then
     return private.admin_get_own_cash_drawer(p_session_id);
   end if;
   raise exception 'A cash variance approval is already pending for this drawer' using errcode='23505';
 end if;
 select coalesce(sum(c.amount),0) into v_collected from own_business.customer_collections c
 where c.received_at>v_session.opened_at and c.received_at<=now()
 and c.payment_channel in ('cash','cod_cash');
 select coalesce(sum(r.amount),0) into v_refunded from own_business.customer_refunds r
 where r.processed_at>v_session.opened_at and r.processed_at<=now()
 and r.payment_channel in ('cash','cod_cash');
 select coalesce(sum(case when e.event_type='cash_in' then e.amount
   when e.event_type='cash_out' then -e.amount else 0 end),0) into v_movements
 from own_business.cash_drawer_events e where e.session_id=p_session_id;
 select coalesce(sum(c.amount),0),count(*)::integer into v_unclassified,v_unclassified_count
 from own_business.customer_collections c where c.received_at>v_session.opened_at
 and c.received_at<=now() and c.payment_channel is null;
 v_expected:=v_session.opening_float+v_collected-v_refunded+v_movements;
 v_variance:=p_counted_cash-v_expected;
 if v_variance<>0 and v_reason='' then
   raise exception 'Cash variance reason is required' using errcode='22023';
 end if;

 if v_variance=0 then
   update own_business.cash_drawer_sessions
   set status='closed',close_status='zero_variance',expected_cash=v_expected,
     counted_cash=p_counted_cash,variance=0,variance_reason='',
     unclassified_amount=v_unclassified,unclassified_count=v_unclassified_count,
     closed_by=auth.uid(),closed_at=now(),close_request_id=p_request_id,
     close_requested_by=auth.uid(),close_requested_at=now(),close_decision_reason='Zero variance; no second approval required',
     version=version+1
   where id=p_session_id;
   insert into own_business.cash_drawer_events(session_id,event_type,amount,reason,actor_id)
   values(p_session_id,'drawer_closed',p_counted_cash,'Cash drawer closed with zero variance',auth.uid());
 else
   update own_business.cash_drawer_sessions
   set status='open',close_status='pending',expected_cash=v_expected,
     counted_cash=p_counted_cash,variance=v_variance,variance_reason=v_reason,
     unclassified_amount=v_unclassified,unclassified_count=v_unclassified_count,
     closed_by=null,closed_at=null,close_request_id=p_request_id,
     close_requested_by=auth.uid(),close_requested_at=now(),close_approved_by=null,
     close_decision_reason='',version=version+1
   where id=p_session_id;
   insert into own_business.cash_drawer_close_approval_events(
     action_request_id,session_id,event_type,actor_id,reason,payload
   ) values(
     p_request_id,p_session_id,'close_requested',auth.uid(),v_reason,
     jsonb_build_object('expected_cash',v_expected,'counted_cash',p_counted_cash,
       'variance',v_variance,'variance_reason',v_reason,'version',v_session.version+1)
   );
 end if;
 return private.admin_get_own_cash_drawer(p_session_id);
end $$;

create or replace function private.admin_decide_own_cash_drawer_close(
 p_action_request_id uuid,p_session_id uuid,p_expected_version bigint,
 p_decision text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_session own_business.cash_drawer_sessions%rowtype;
 v_existing own_business.cash_drawer_close_approval_events%rowtype;
 v_decision text:=lower(btrim(coalesce(p_decision,'')));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_fingerprint text;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_action_request_id is null or p_session_id is null or p_expected_version is null
   or p_expected_version<1 or v_decision not in ('approved','rejected')
   or length(v_reason) not between 3 and 1000 then
   raise exception 'Cash variance decision is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_session_id::text,p_expected_version::text,v_decision,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:cash-close-decision:'||p_action_request_id::text,0));
 select * into v_existing from own_business.cash_drawer_close_approval_events
 where action_request_id=p_action_request_id;
 if found then
   if v_existing.payload->>'request_fingerprint'<>v_fingerprint then
     raise exception 'Cash variance decision request ID reused with different details' using errcode='23505';
   end if;
   return private.admin_get_own_cash_drawer(p_session_id);
 end if;
 select * into v_session from own_business.cash_drawer_sessions where id=p_session_id for update;
 if not found or v_session.status<>'open' or v_session.close_status<>'pending'
   or v_session.version<>p_expected_version then
   raise exception 'Cash variance request is stale or no longer pending' using errcode='40001';
 end if;
 if v_session.close_requested_by=auth.uid() then
   raise exception 'Cash drawer closer cannot approve or reject their own variance' using errcode='42501';
 end if;
 if v_decision='approved' then
   update own_business.cash_drawer_sessions
   set status='closed',close_status='approved',closed_by=auth.uid(),closed_at=now(),
     close_approved_by=auth.uid(),close_decision_reason=v_reason,version=version+1
   where id=p_session_id;
   insert into own_business.cash_drawer_events(session_id,event_type,amount,reason,actor_id)
   values(p_session_id,'drawer_closed',v_session.counted_cash,
     'Variance approved: '||v_reason,auth.uid());
 else
   update own_business.cash_drawer_sessions
   set status='open',close_status='rejected',expected_cash=null,counted_cash=null,
     variance=null,variance_reason='',unclassified_amount=0,unclassified_count=0,
     closed_by=null,closed_at=null,close_approved_by=auth.uid(),
     close_decision_reason=v_reason,version=version+1
   where id=p_session_id;
 end if;
 insert into own_business.cash_drawer_close_approval_events(
   action_request_id,session_id,event_type,actor_id,reason,payload
 ) values(
   p_action_request_id,p_session_id,
   case when v_decision='approved' then 'close_approved' else 'close_rejected' end,
   auth.uid(),v_reason,jsonb_build_object('request_fingerprint',v_fingerprint,
     'close_request_id',v_session.close_request_id,'expected_cash',v_session.expected_cash,
     'counted_cash',v_session.counted_cash,'variance',v_session.variance,
     'requester_id',v_session.close_requested_by,'decision',v_decision)
 );
 return private.admin_get_own_cash_drawer(p_session_id);
end $$;

-- Legacy close RPCs are disabled; all closes now use the variance-aware v2 path.
revoke all on function private.admin_close_own_cash_drawer(uuid,numeric,text)
 from public,anon,authenticated;
revoke all on function public.admin_close_own_cash_drawer(uuid,numeric,text)
 from public,anon,authenticated;
revoke all on function private.admin_close_own_cash_drawer_v2(uuid,uuid,numeric,text)
 from public,anon,authenticated;
grant execute on function private.admin_close_own_cash_drawer_v2(uuid,uuid,numeric,text)
 to authenticated;
create or replace function public.admin_close_own_cash_drawer_v2(
 p_request_id uuid,p_session_id uuid,p_counted_cash numeric,p_variance_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_close_own_cash_drawer_v2($1,$2,$3,$4) $$;
revoke all on function public.admin_close_own_cash_drawer_v2(uuid,uuid,numeric,text)
 from public,anon;
grant execute on function public.admin_close_own_cash_drawer_v2(uuid,uuid,numeric,text)
 to authenticated;

revoke all on function private.admin_decide_own_cash_drawer_close(uuid,uuid,bigint,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_decide_own_cash_drawer_close(uuid,uuid,bigint,text,text)
 to authenticated;
create or replace function public.admin_decide_own_cash_drawer_close(
 p_action_request_id uuid,p_session_id uuid,p_expected_version bigint,
 p_decision text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_decide_own_cash_drawer_close($1,$2,$3,$4,$5) $$;
revoke all on function public.admin_decide_own_cash_drawer_close(uuid,uuid,bigint,text,text)
 from public,anon;
grant execute on function public.admin_decide_own_cash_drawer_close(uuid,uuid,bigint,text,text)
 to authenticated;

comment on table own_business.cash_drawer_close_approval_events is
'Append-only independent finance decisions for non-zero Own physical cash drawer variance.';
