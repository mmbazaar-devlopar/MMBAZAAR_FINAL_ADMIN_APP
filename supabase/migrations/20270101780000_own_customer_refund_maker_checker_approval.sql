-- Maker-checker approval for every Own customer refund.
-- This records approvals only; external money movement is never initiated by this RPC.

create table if not exists own_business.customer_refund_approval_requests (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 order_id text not null references own_business.orders(id) on delete restrict,
 return_id uuid not null references own_business.customer_returns(id) on delete restrict,
 collection_id uuid not null references own_business.customer_collections(id) on delete restrict,
 amount numeric(14,2) not null check(amount>0),
 method text not null check(length(btrim(method)) between 1 and 50),
 payment_channel text not null check(payment_channel in ('cash','cod_cash','cod_courier','bank','mobile_wallet','card','other')),
 reason text not null check(length(btrim(reason)) between 1 and 2000),
 requested_by uuid not null default auth.uid() references auth.users(id) on delete restrict,
 status text not null default 'pending' check(status in ('pending','approved','rejected','cancelled','executed')),
 approved_by uuid references auth.users(id) on delete restrict,
 decision_reason text not null default '',
 decided_at timestamptz,
 executed_refund_id uuid,
 version bigint not null default 1 check(version>0),
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 check(status not in ('approved','executed') or (approved_by is not null and decided_at is not null)),
 check(status<>'executed' or executed_refund_id is not null)
);

create table if not exists own_business.customer_refund_approval_events (
 id uuid primary key default gen_random_uuid(),
 action_request_id uuid not null unique,
 approval_request_id uuid not null references own_business.customer_refund_approval_requests(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 event_type text not null check(event_type in ('request_created','approved','rejected','cancelled','executed')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 reason text not null,
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);

alter table own_business.customer_refunds
 add column if not exists approval_request_id uuid
 references own_business.customer_refund_approval_requests(id) on delete restrict;
create unique index if not exists own_customer_refund_approval_unique
 on own_business.customer_refunds(approval_request_id)
 where approval_request_id is not null;
create index if not exists own_customer_refund_approvals_order_idx
 on own_business.customer_refund_approval_requests(order_id,created_at desc,id);
create index if not exists own_customer_refund_approvals_collection_idx
 on own_business.customer_refund_approval_requests(collection_id,status,created_at desc);
create index if not exists own_customer_refund_approval_events_idx
 on own_business.customer_refund_approval_events(approval_request_id,created_at desc,id);

alter table own_business.customer_refund_approval_requests enable row level security;
alter table own_business.customer_refund_approval_events enable row level security;
revoke all on own_business.customer_refund_approval_requests,
 own_business.customer_refund_approval_events from public,anon,authenticated;

create or replace function private.prevent_own_customer_refund_approval_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_allowed boolean:=false;
begin
 if tg_op='DELETE' then
   raise exception 'Own refund approval history is immutable' using errcode='55000';
 end if;
 if new.id is distinct from old.id or new.request_id is distinct from old.request_id
   or new.request_fingerprint is distinct from old.request_fingerprint
   or new.order_id is distinct from old.order_id or new.return_id is distinct from old.return_id
   or new.collection_id is distinct from old.collection_id or new.amount is distinct from old.amount
   or new.method is distinct from old.method or new.payment_channel is distinct from old.payment_channel
   or new.reason is distinct from old.reason or new.requested_by is distinct from old.requested_by
   or new.created_at is distinct from old.created_at then
   raise exception 'Own refund approval request details are immutable' using errcode='55000';
 end if;
 if old.status='pending' and new.status in ('approved','rejected','cancelled') then
   v_allowed:=new.version=old.version+1;
   if new.status in ('approved','rejected') then
     v_allowed:=v_allowed and new.approved_by is not null and new.approved_by<>old.requested_by
       and new.decided_at is not null and length(btrim(new.decision_reason)) between 3 and 2000;
   end if;
 elsif old.status='approved' and new.status='executed' then
   v_allowed:=new.version=old.version+1 and new.approved_by=old.approved_by
     and new.executed_refund_id is not null and new.decided_at is not distinct from old.decided_at;
 end if;
 if not v_allowed then
   raise exception 'Invalid Own refund approval transition' using errcode='55000';
 end if;
 return new;
end $$;

drop trigger if exists own_customer_refund_approvals_transition_guard
 on own_business.customer_refund_approval_requests;
create trigger own_customer_refund_approvals_transition_guard
 before update or delete on own_business.customer_refund_approval_requests
 for each row execute function private.prevent_own_customer_refund_approval_mutation();

drop trigger if exists own_customer_refund_approval_events_immutable
 on own_business.customer_refund_approval_events;
create trigger own_customer_refund_approval_events_immutable
 before update or delete on own_business.customer_refund_approval_events
 for each row execute function private.prevent_own_customer_return_mutation();

create or replace function private.admin_request_own_customer_refund_approval(
 p_request_id uuid,p_order_id text,p_return_id uuid,p_collection_id uuid,
 p_amount numeric,p_method text,p_payment_channel text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_existing own_business.customer_refund_approval_requests%rowtype;
 v_collection own_business.customer_collections%rowtype;
 v_approval own_business.customer_refund_approval_requests%rowtype;
 v_amount numeric(14,2):=round(coalesce(p_amount,0),2);
 v_method text:=btrim(coalesce(p_method,''));
 v_channel text:=lower(btrim(coalesce(p_payment_channel,'')));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_refunded numeric(14,2);
 v_reserved numeric(14,2);
 v_fingerprint text;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null
   or p_return_id is null or p_collection_id is null or p_amount is null or p_amount<=0
   or p_amount<>round(p_amount,2) or length(v_method) not between 1 and 50
   or v_channel not in ('cash','cod_cash','cod_courier','bank','mobile_wallet','card','other')
   or length(v_reason) not between 1 and 2000 then
   raise exception 'Refund approval request details are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(jsonb_build_object(
   'order_id',p_order_id,'return_id',p_return_id,'collection_id',p_collection_id,
   'amount',v_amount,'method',v_method,'payment_channel',v_channel,'reason',v_reason
 )::text);
 perform pg_advisory_xact_lock(hashtextextended('own:refund-approval:'||p_request_id::text,0));
 select * into v_existing from own_business.customer_refund_approval_requests where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Refund approval request ID reused with different details' using errcode='23505';
   end if;
   return jsonb_build_object('approval_request_id',v_existing.id,'status',v_existing.status,
     'version',v_existing.version,'idempotent_replay',true);
 end if;

 perform 1 from own_business.orders o
 join own_business.order_lifecycle l on l.order_id=o.id
 join own_business.order_shipments s on s.order_id=o.id
 where o.id=p_order_id and l.current_status='delivered'
   and s.status='delivered' and s.delivery_proof_reference<>''
 for update of o,l,s;
 if not found then raise exception 'Refund approval requires a delivered Own order with POD' using errcode='22023'; end if;

 if not exists(
   select 1 from own_business.customer_returns r
   join own_business.customer_return_items ri on ri.return_id=r.id
   join own_business.customer_return_qc qc on qc.return_item_id=ri.id
   where r.id=p_return_id and r.order_id=p_order_id and qc.accepted_quantity>0
 ) or exists(
   select 1 from own_business.customer_return_items ri
   left join own_business.customer_return_qc qc on qc.return_item_id=ri.id
   where ri.return_id=p_return_id and qc.id is null
 ) then
   raise exception 'Refund approval requires completed return QC with accepted quantity' using errcode='23514';
 end if;

 select * into v_collection from own_business.customer_collections
 where id=p_collection_id and order_id=p_order_id for update;
 if not found then raise exception 'Actual Own customer collection not found' using errcode='P0002'; end if;
 select coalesce(sum(rf.amount),0) into v_refunded
 from own_business.customer_refunds rf where rf.collection_id=p_collection_id;
 select coalesce(sum(ar.amount),0) into v_reserved
 from own_business.customer_refund_approval_requests ar
 where ar.collection_id=p_collection_id and ar.status in ('pending','approved');
 if v_amount>v_collection.amount-v_refunded-v_reserved then
   raise exception 'Refund approval exceeds the unrefunded and unreserved collection balance' using errcode='23514';
 end if;

 insert into own_business.customer_refund_approval_requests(
   request_id,request_fingerprint,order_id,return_id,collection_id,amount,
   method,payment_channel,reason,requested_by
 ) values(
   p_request_id,v_fingerprint,p_order_id,p_return_id,p_collection_id,v_amount,
   v_method,v_channel,v_reason,auth.uid()
 ) returning * into v_approval;

 insert into own_business.customer_refund_approval_events(
   action_request_id,approval_request_id,order_id,event_type,actor_id,reason,payload
 ) values(
   p_request_id,v_approval.id,p_order_id,'request_created',auth.uid(),v_reason,
   jsonb_build_object('amount',v_amount,'collection_id',p_collection_id,
     'return_id',p_return_id,'method',v_method,'payment_channel',v_channel)
 );
 return jsonb_build_object('approval_request_id',v_approval.id,'status',v_approval.status,
   'version',v_approval.version,'idempotent_replay',false);
end $$;

create or replace function private.admin_decide_own_customer_refund_approval(
 p_action_request_id uuid,p_order_id text,p_approval_request_id uuid,
 p_expected_version bigint,p_decision text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_approval own_business.customer_refund_approval_requests%rowtype;
 v_existing own_business.customer_refund_approval_events%rowtype;
 v_decision text:=lower(btrim(coalesce(p_decision,'')));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_fingerprint text;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_action_request_id is null or p_approval_request_id is null or p_expected_version is null
   or p_expected_version<1 or v_decision not in ('approved','rejected')
   or length(v_reason) not between 3 and 2000 then
   raise exception 'Refund approval decision is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_approval_request_id::text,p_expected_version::text,
   v_decision,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:refund-approval-decision:'||p_action_request_id::text,0));
 select * into v_existing from own_business.customer_refund_approval_events
 where action_request_id=p_action_request_id;
 if found then
   if v_existing.payload->>'request_fingerprint'<>v_fingerprint then
     raise exception 'Refund approval decision request ID reused with different details' using errcode='23505';
   end if;
   return private.admin_list_own_customer_refund_approvals(p_order_id);
 end if;
 select * into v_approval from own_business.customer_refund_approval_requests
 where id=p_approval_request_id and order_id=p_order_id for update;
 if not found or v_approval.version<>p_expected_version or v_approval.status<>'pending' then
   raise exception 'Refund approval is stale or no longer pending' using errcode='40001';
 end if;
 if v_approval.requested_by=auth.uid() then
   raise exception 'Refund requester cannot approve or reject their own request' using errcode='42501';
 end if;
 update own_business.customer_refund_approval_requests
 set status=v_decision,approved_by=auth.uid(),decision_reason=v_reason,
   decided_at=now(),version=version+1,updated_at=now()
 where id=v_approval.id;
 insert into own_business.customer_refund_approval_events(
   action_request_id,approval_request_id,order_id,event_type,actor_id,reason,payload
 ) values(
   p_action_request_id,v_approval.id,p_order_id,v_decision,auth.uid(),v_reason,
   jsonb_build_object('request_fingerprint',v_fingerprint,'previous_version',v_approval.version,
     'next_version',v_approval.version+1,'requester_id',v_approval.requested_by)
 );
 return private.admin_list_own_customer_refund_approvals(p_order_id);
end $$;

create or replace function private.admin_list_own_customer_refund_approvals(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_rows jsonb;
 v_total integer;
 v_limit constant integer:=100;
 v_event_limit constant integer:=30;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then raise exception 'Own order not found' using errcode='P0002'; end if;
 select count(*)::integer into v_total
 from own_business.customer_refund_approval_requests a where a.order_id=p_order_id;

 select coalesce(jsonb_agg(page.row_json order by page.created_at desc,page.approval_id desc),'[]'::jsonb)
 into v_rows
 from (
   select a.id as approval_id,a.created_at,
     jsonb_build_object(
       'approval_request_id',a.id,'request_id',a.request_id,'return_id',a.return_id,
       'collection_id',a.collection_id,'amount',a.amount,'method',a.method,
       'payment_channel',a.payment_channel,'reason',a.reason,'requested_by',a.requested_by,
       'status',a.status,'approved_by',a.approved_by,'decision_reason',a.decision_reason,
       'decided_at',a.decided_at,'executed_refund_id',a.executed_refund_id,
       'version',a.version,'created_at',a.created_at,
       'events',coalesce((
         select jsonb_agg(jsonb_build_object(
           'event_id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,
           'reason',e.reason,'created_at',e.created_at)
           order by e.created_at desc,e.id desc)
         from (
           select e.* from own_business.customer_refund_approval_events e
           where e.approval_request_id=a.id
           order by e.created_at desc,e.id desc
           limit v_event_limit
         ) e
       ),'[]'::jsonb),
       'event_total_count',(
         select count(*)::integer from own_business.customer_refund_approval_events e
         where e.approval_request_id=a.id
       ),
       'event_history_truncated',(
         select count(*)>v_event_limit from own_business.customer_refund_approval_events e
         where e.approval_request_id=a.id
       )
     ) as row_json
   from own_business.customer_refund_approval_requests a
   where a.order_id=p_order_id
   order by a.created_at desc,a.id desc
   limit v_limit
 ) page;

 return jsonb_build_object('approvals',v_rows,'total_count',v_total,
   'page_limit',v_limit,'has_more',v_total>v_limit);
end $$;

create or replace function private.admin_record_own_customer_refund_v3(
 p_approval_request_id uuid,p_request_id uuid,p_order_id text,p_return_id uuid,
 p_collection_id uuid,p_amount numeric,p_method text,p_payment_channel text,
 p_transaction_ref text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_existing own_business.customer_refunds%rowtype;
 v_approval own_business.customer_refund_approval_requests%rowtype;
 v_collection own_business.customer_collections%rowtype;
 v_refunded numeric(14,2);
 v_reserved numeric(14,2);
 v_method text:=btrim(coalesce(p_method,''));
 v_channel text:=lower(btrim(coalesce(p_payment_channel,'')));
 v_reference text:=btrim(coalesce(p_transaction_ref,''));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_refund_id uuid;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_approval_request_id is null or p_request_id is null or p_return_id is null
   or p_collection_id is null or p_amount is null or p_amount<=0 or p_amount<>round(p_amount,2)
   or length(v_method) not between 1 and 50 or
   v_channel not in ('cash','cod_cash','cod_courier','bank','mobile_wallet','card','other')
   or length(v_reference) not between 1 and 200 or length(v_reason) not between 1 and 2000 then
   raise exception 'Actual refund execution details are invalid' using errcode='22023';
 end if;
 perform pg_advisory_xact_lock(hashtextextended('own:refund-execution:'||p_request_id::text,0));
 select * into v_existing from own_business.customer_refunds where request_id=p_request_id;
 if found then
   if v_existing.approval_request_id is distinct from p_approval_request_id or v_existing.order_id<>p_order_id
     or v_existing.return_id<>p_return_id or v_existing.collection_id<>p_collection_id
     or v_existing.amount<>p_amount or v_existing.method<>v_method
     or v_existing.payment_channel<>v_channel or v_existing.transaction_ref<>v_reference
     or v_existing.reason<>v_reason then
     raise exception 'Refund execution request ID reused with different details' using errcode='23505';
   end if;
   return private.admin_get_own_order_refund_eligibility(p_order_id);
 end if;

 select * into v_approval from own_business.customer_refund_approval_requests
 where id=p_approval_request_id and order_id=p_order_id for update;
 if not found or v_approval.status<>'approved' or v_approval.version<1 then
   raise exception 'An approved refund request is required before recording actual execution' using errcode='42501';
 end if;
 if v_approval.approved_by=auth.uid() then
   raise exception 'Refund approver cannot execute the same refund' using errcode='42501';
 end if;
 if v_approval.return_id<>p_return_id or v_approval.collection_id<>p_collection_id
   or v_approval.amount<>p_amount or v_approval.method<>v_method
   or v_approval.payment_channel<>v_channel or v_approval.reason<>v_reason then
   raise exception 'Actual refund details must match the approved request' using errcode='23514';
 end if;

 perform 1 from own_business.orders o
 join own_business.order_lifecycle l on l.order_id=o.id
 join own_business.order_shipments s on s.order_id=o.id
 where o.id=p_order_id and l.current_status='delivered'
   and s.status='delivered' and s.delivery_proof_reference<>''
 for update of o,l,s;
 if not found then raise exception 'Refund execution requires delivered Own order with POD' using errcode='22023'; end if;

 select * into v_collection from own_business.customer_collections
 where id=p_collection_id and order_id=p_order_id for update;
 if not found then raise exception 'Actual Own collection not found' using errcode='P0002'; end if;
 select coalesce(sum(rf.amount),0) into v_refunded
 from own_business.customer_refunds rf where rf.collection_id=p_collection_id;
 select coalesce(sum(ar.amount),0) into v_reserved
 from own_business.customer_refund_approval_requests ar
 where ar.collection_id=p_collection_id and ar.status in ('pending','approved') and ar.id<>v_approval.id;
 if p_amount>v_collection.amount-v_refunded-v_reserved then
   raise exception 'Actual refund exceeds the remaining approved collection balance' using errcode='23514';
 end if;

 insert into own_business.customer_refunds(
   request_id,order_id,return_id,collection_id,amount,method,transaction_ref,
   reason,recorded_by,approval_request_id,payment_channel
 ) values(
   p_request_id,p_order_id,p_return_id,p_collection_id,p_amount,v_method,v_reference,
   v_reason,auth.uid(),v_approval.id,v_channel
 ) returning id into v_refund_id;

 update own_business.customer_refund_approval_requests
 set status='executed',executed_refund_id=v_refund_id,version=version+1,updated_at=now()
 where id=v_approval.id;

 insert into own_business.customer_refund_approval_events(
   action_request_id,approval_request_id,order_id,event_type,actor_id,reason,payload
 ) values(
   p_request_id,v_approval.id,p_order_id,'executed',auth.uid(),v_reason,
   jsonb_build_object('refund_id',v_refund_id,'transaction_reference',v_reference,
     'amount',p_amount,'approved_by',v_approval.approved_by)
 );
 insert into own_business.customer_return_events(
   order_id,return_id,event_type,actor_id,reason,payload
 ) values(
   p_order_id,p_return_id,'refund_recorded',auth.uid(),v_reason,
   jsonb_build_object('refund_id',v_refund_id,'approval_request_id',v_approval.id,
     'collection_id',p_collection_id,'amount',p_amount,'method',v_method,
     'payment_channel',v_channel,'transaction_ref',v_reference)
 );
 return private.admin_get_own_order_refund_eligibility(p_order_id);
end $$;

-- Disable legacy direct-record RPCs so every new refund must pass the maker-checker gate.
revoke all on function private.admin_record_own_customer_refund(uuid,text,uuid,uuid,numeric,text,text,text)
 from public,anon,authenticated;
revoke all on function public.admin_record_own_customer_refund(uuid,text,uuid,uuid,numeric,text,text,text)
 from public,anon,authenticated;
revoke all on function private.admin_record_own_customer_refund_v2(uuid,text,uuid,uuid,numeric,text,text,text,text)
 from public,anon,authenticated;
revoke all on function public.admin_record_own_customer_refund_v2(uuid,text,uuid,uuid,numeric,text,text,text,text)
 from public,anon,authenticated;

revoke all on function private.admin_request_own_customer_refund_approval(uuid,text,uuid,uuid,numeric,text,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_request_own_customer_refund_approval(uuid,text,uuid,uuid,numeric,text,text,text)
 to authenticated;
create or replace function public.admin_request_own_customer_refund_approval(
 p_request_id uuid,p_order_id text,p_return_id uuid,p_collection_id uuid,
 p_amount numeric,p_method text,p_payment_channel text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_request_own_customer_refund_approval($1,$2,$3,$4,$5,$6,$7,$8) $$;
revoke all on function public.admin_request_own_customer_refund_approval(uuid,text,uuid,uuid,numeric,text,text,text)
 from public,anon;
grant execute on function public.admin_request_own_customer_refund_approval(uuid,text,uuid,uuid,numeric,text,text,text)
 to authenticated;

revoke all on function private.admin_decide_own_customer_refund_approval(uuid,text,uuid,bigint,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_decide_own_customer_refund_approval(uuid,text,uuid,bigint,text,text)
 to authenticated;
create or replace function public.admin_decide_own_customer_refund_approval(
 p_action_request_id uuid,p_order_id text,p_approval_request_id uuid,
 p_expected_version bigint,p_decision text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_decide_own_customer_refund_approval($1,$2,$3,$4,$5,$6) $$;
revoke all on function public.admin_decide_own_customer_refund_approval(uuid,text,uuid,bigint,text,text)
 from public,anon;
grant execute on function public.admin_decide_own_customer_refund_approval(uuid,text,uuid,bigint,text,text)
 to authenticated;

revoke all on function private.admin_list_own_customer_refund_approvals(text)
 from public,anon,authenticated;
grant execute on function private.admin_list_own_customer_refund_approvals(text) to authenticated;
create or replace function public.admin_list_own_customer_refund_approvals(p_order_id text)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_customer_refund_approvals($1) $$;
revoke all on function public.admin_list_own_customer_refund_approvals(text) from public,anon;
grant execute on function public.admin_list_own_customer_refund_approvals(text) to authenticated;

revoke all on function private.admin_record_own_customer_refund_v3(uuid,uuid,text,uuid,uuid,numeric,text,text,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_record_own_customer_refund_v3(uuid,uuid,text,uuid,uuid,numeric,text,text,text,text)
 to authenticated;
create or replace function public.admin_record_own_customer_refund_v3(
 p_approval_request_id uuid,p_request_id uuid,p_order_id text,p_return_id uuid,
 p_collection_id uuid,p_amount numeric,p_method text,p_payment_channel text,
 p_transaction_ref text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_customer_refund_v3($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) $$;
revoke all on function public.admin_record_own_customer_refund_v3(uuid,uuid,text,uuid,uuid,numeric,text,text,text,text)
 from public,anon;
grant execute on function public.admin_record_own_customer_refund_v3(uuid,uuid,text,uuid,uuid,numeric,text,text,text,text)
 to authenticated;

comment on table own_business.customer_refund_approval_requests is
'Every new Own customer refund requires a finance-approved maker-checker request before the actual externally executed refund can be recorded.';
