-- Append-only legacy payment-channel classification. Original collection/refund rows are never rewritten.
create table if not exists own_business.legacy_payment_channel_classification_events (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 record_type text not null check(record_type in ('collection','refund')),
 record_id uuid not null,
 event_type text not null check(event_type in ('classified','reversed')),
 payment_channel text check(payment_channel in ('cash','cod_cash','cod_courier','bank','mobile_wallet','card','other')),
 reason text not null check(length(btrim(reason)) between 3 and 1000),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 check((event_type='classified' and payment_channel is not null) or
       (event_type='reversed' and payment_channel is null))
);
create index if not exists own_legacy_payment_channel_record_idx
 on own_business.legacy_payment_channel_classification_events(record_type,record_id,created_at desc,id desc);
alter table own_business.legacy_payment_channel_classification_events enable row level security;
revoke all on own_business.legacy_payment_channel_classification_events from public,anon,authenticated;
drop trigger if exists own_legacy_payment_channel_events_immutable
 on own_business.legacy_payment_channel_classification_events;
create trigger own_legacy_payment_channel_events_immutable
 before update or delete on own_business.legacy_payment_channel_classification_events
 for each row execute function private.prevent_own_customer_return_mutation();

create or replace function private.own_effective_payment_channel(
 p_record_type text,p_record_id uuid,p_original_channel text
) returns text language sql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
 select coalesce(
   nullif(p_original_channel,''),
   (select case when e.event_type='classified' then e.payment_channel else null end
    from own_business.legacy_payment_channel_classification_events e
    where e.record_type=p_record_type and e.record_id=p_record_id
    order by e.created_at desc,e.id desc limit 1)
 )
$$;

create or replace function private.admin_list_own_legacy_payment_channel_records(p_limit integer default 200)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_limit<1 or p_limit>500 then raise exception 'Legacy channel page limit is invalid' using errcode='22023'; end if;
 with records as (
   select 'collection'::text as record_type,c.id as record_id,c.order_id,c.amount,
     c.transaction_ref as reference,c.received_at as recorded_at,
     private.own_effective_payment_channel('collection',c.id,c.payment_channel) as effective_channel,
     exists(select 1 from own_business.customer_collection_settlement_items si where si.collection_id=c.id) as settled,
     exists(select 1 from own_business.cash_drawer_sessions s
       where s.status='closed' and c.received_at>s.opened_at and c.received_at<=s.closed_at) as drawer_closed
   from own_business.customer_collections c where c.payment_channel is null
   union all
   select 'refund'::text,r.id as record_id,r.order_id,r.amount,
     r.transaction_ref as reference,r.processed_at as recorded_at,
     private.own_effective_payment_channel('refund',r.id,r.payment_channel) as effective_channel,
     false as settled,
     exists(select 1 from own_business.cash_drawer_sessions s
       where s.status='closed' and r.processed_at>s.opened_at and r.processed_at<=s.closed_at) as drawer_closed
   from own_business.customer_refunds r where r.payment_channel is null
 )
 select coalesce(jsonb_agg(jsonb_build_object(
   'record_type',page.record_type,'record_id',page.record_id,'order_id',page.order_id,
   'amount',page.amount,'reference',page.reference,'recorded_at',page.recorded_at,
   'effective_channel',page.effective_channel,'settled',page.settled,
   'drawer_closed',page.drawer_closed,
   'can_change',not page.settled and not page.drawer_closed and not exists(
     select 1 from own_business.cash_drawer_sessions s where s.status='open' and s.close_status='pending'
   ),
   'events',coalesce((
     select jsonb_agg(jsonb_build_object(
       'event_id',e.id,'event_type',e.event_type,'payment_channel',e.payment_channel,
       'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at)
       order by e.created_at desc,e.id desc)
     from (select e.* from own_business.legacy_payment_channel_classification_events e
       where e.record_type=page.record_type and e.record_id=page.record_id
       order by e.created_at desc,e.id desc limit 30) e
   ),'[]'::jsonb)
 ) order by page.recorded_at desc,page.record_id desc),'[]'::jsonb)
 into v_rows
 from (select * from records order by recorded_at desc,record_id desc limit p_limit) page;
 return jsonb_build_object('records',v_rows,'page_limit',p_limit);
end $$;

create or replace function private.admin_classify_own_legacy_payment_channel(
 p_request_id uuid,p_record_type text,p_record_id uuid,p_payment_channel text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_original text;
 v_order_id text;
 v_recorded_at timestamptz;
 v_current text;
 v_reason text:=btrim(coalesce(p_reason,''));
 v_channel text:=lower(btrim(coalesce(p_payment_channel,'')));
 v_fingerprint text;
 v_existing own_business.legacy_payment_channel_classification_events%rowtype;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_request_id is null or p_record_id is null or p_record_type not in ('collection','refund')
   or v_channel not in ('cash','cod_cash','cod_courier','bank','mobile_wallet','card','other')
   or length(v_reason) not between 3 and 1000 then
   raise exception 'Legacy payment channel classification is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_record_type,p_record_id::text,v_channel,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:legacy-channel:'||p_request_id::text,0));
 perform pg_advisory_xact_lock(hashtextextended('own:legacy-channel-record:'||p_record_type||':'||p_record_id::text,0));
 select * into v_existing from own_business.legacy_payment_channel_classification_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint or v_existing.event_type<>'classified' then
     raise exception 'Legacy channel request ID reused with different details' using errcode='23505';
   end if;
   return private.admin_list_own_legacy_payment_channel_records(200);
 end if;

 if p_record_type='collection' then
   select c.payment_channel,c.order_id,c.received_at into v_original,v_order_id,v_recorded_at
   from own_business.customer_collections c where c.id=p_record_id for update;
   if not found then raise exception 'Own collection not found' using errcode='P0002'; end if;
   if exists(select 1 from own_business.customer_collection_settlement_items si where si.collection_id=p_record_id) then
     raise exception 'Settled collections cannot be reclassified without a controlled settlement reversal' using errcode='23514';
   end if;
 else
   select r.payment_channel,r.order_id,r.processed_at into v_original,v_order_id,v_recorded_at
   from own_business.customer_refunds r where r.id=p_record_id for update;
   if not found then raise exception 'Own refund not found' using errcode='P0002'; end if;
 end if;
 if v_original is not null then raise exception 'Only legacy rows with no original payment channel can be classified' using errcode='23514'; end if;
 if private.own_effective_payment_channel(p_record_type,p_record_id,v_original) is not null then
   raise exception 'Reverse the existing classification before assigning a different channel' using errcode='23514';
 end if;
 if exists(select 1 from own_business.cash_drawer_sessions s
   where s.status='closed' and v_recorded_at>s.opened_at and v_recorded_at<=s.closed_at)
   or exists(select 1 from own_business.cash_drawer_sessions s
     where s.status='open' and s.close_status='pending') then
   raise exception 'Legacy records inside a closed or pending cash drawer window cannot be reclassified' using errcode='23514';
 end if;

 insert into own_business.legacy_payment_channel_classification_events(
   request_id,request_fingerprint,record_type,record_id,event_type,payment_channel,reason,actor_id
 ) values(p_request_id,v_fingerprint,p_record_type,p_record_id,'classified',v_channel,v_reason,auth.uid());
 return private.admin_list_own_legacy_payment_channel_records(200);
end $$;

create or replace function private.admin_reverse_own_legacy_payment_channel_classification(
 p_request_id uuid,p_record_type text,p_record_id uuid,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_original text;
 v_order_id text;
 v_recorded_at timestamptz;
 v_current text;
 v_reason text:=btrim(coalesce(p_reason,''));
 v_fingerprint text;
 v_existing own_business.legacy_payment_channel_classification_events%rowtype;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_request_id is null or p_record_id is null or p_record_type not in ('collection','refund')
   or length(v_reason) not between 3 and 1000 then
   raise exception 'Legacy payment channel reversal is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_record_type,p_record_id::text,'reverse',v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:legacy-channel:'||p_request_id::text,0));
 perform pg_advisory_xact_lock(hashtextextended('own:legacy-channel-record:'||p_record_type||':'||p_record_id::text,0));
 select * into v_existing from own_business.legacy_payment_channel_classification_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint or v_existing.event_type<>'reversed' then
     raise exception 'Legacy channel reversal request ID reused with different details' using errcode='23505';
   end if;
   return private.admin_list_own_legacy_payment_channel_records(200);
 end if;
 if p_record_type='collection' then
   select c.payment_channel,c.order_id,c.received_at into v_original,v_order_id,v_recorded_at
   from own_business.customer_collections c where c.id=p_record_id for update;
   if not found or exists(select 1 from own_business.customer_collection_settlement_items si where si.collection_id=p_record_id) then
     raise exception 'Collection is missing or already settled' using errcode='23514';
   end if;
 else
   select r.payment_channel,r.order_id,r.processed_at into v_original,v_order_id,v_recorded_at
   from own_business.customer_refunds r where r.id=p_record_id for update;
   if not found then raise exception 'Own refund not found' using errcode='P0002'; end if;
 end if;
 if v_original is not null or private.own_effective_payment_channel(p_record_type,p_record_id,v_original) is null then
   raise exception 'No active legacy channel classification exists to reverse' using errcode='23514';
 end if;
 if exists(select 1 from own_business.cash_drawer_sessions s
   where s.status='closed' and v_recorded_at>s.opened_at and v_recorded_at<=s.closed_at)
   or exists(select 1 from own_business.cash_drawer_sessions s
     where s.status='open' and s.close_status='pending') then
   raise exception 'Legacy records inside a closed or pending cash drawer window cannot be reclassified' using errcode='23514';
 end if;
 insert into own_business.legacy_payment_channel_classification_events(
   request_id,request_fingerprint,record_type,record_id,event_type,payment_channel,reason,actor_id
 ) values(p_request_id,v_fingerprint,p_record_type,p_record_id,'reversed',null,v_reason,auth.uid());
 return private.admin_list_own_legacy_payment_channel_records(200);
end $$;

-- Cash drawer projection now uses effective classification, while original ledger rows remain unchanged.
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
 and private.own_effective_payment_channel('collection',c.id,c.payment_channel) in ('cash','cod_cash');
 select coalesce(sum(r.amount),0) into v_refunded from own_business.customer_refunds r
 where r.processed_at>v_session.opened_at and r.processed_at<=v_until
 and private.own_effective_payment_channel('refund',r.id,r.payment_channel) in ('cash','cod_cash');
 select coalesce(sum(case when e.event_type='cash_in' then e.amount
   when e.event_type='cash_out' then -e.amount else 0 end),0) into v_movements
 from own_business.cash_drawer_events e where e.session_id=p_session_id and e.created_at<=v_until;
 select coalesce(sum(c.amount),0),count(*)::integer into v_unclassified,v_unclassified_count
 from own_business.customer_collections c where c.received_at>v_session.opened_at
 and c.received_at<=v_until and private.own_effective_payment_channel('collection',c.id,c.payment_channel) is null;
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
   'unclassified_refund_amount',(
     select coalesce(sum(r.amount),0) from own_business.customer_refunds r
     where r.processed_at>v_session.opened_at and r.processed_at<=v_until
       and private.own_effective_payment_channel('refund',r.id,r.payment_channel) is null
   ),
   'unclassified_refund_count',(
     select count(*)::integer from own_business.customer_refunds r
     where r.processed_at>v_session.opened_at and r.processed_at<=v_until
       and private.own_effective_payment_channel('refund',r.id,r.payment_channel) is null
   ),
   'note',v_session.note,'opened_at',v_session.opened_at,'closed_at',v_session.closed_at,
   'events',coalesce((
     select jsonb_agg(event_row.payload order by event_row.created_at desc,event_row.id desc)
     from (
       select e.id,e.created_at,jsonb_build_object('event_id',e.id,'event_type',e.event_type,
         'amount',e.amount,'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at) payload
       from own_business.cash_drawer_events e where e.session_id=p_session_id
       union all
       select ce.id,ce.created_at,jsonb_build_object('event_id',ce.id,'event_type',ce.event_type,
         'amount',coalesce((ce.payload->>'counted_cash')::numeric,0),'reason',ce.reason,
         'actor_id',ce.actor_id,'created_at',ce.created_at) payload
       from own_business.cash_drawer_close_approval_events ce where ce.session_id=p_session_id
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
 v_expected numeric(14,2); v_collected numeric(14,2); v_refunded numeric(14,2);
 v_movements numeric(14,2); v_unclassified numeric(14,2); v_unclassified_count integer;
 v_variance numeric(14,2); v_reason text:=btrim(coalesce(p_variance_reason,''));
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_request_id is null or p_session_id is null or p_counted_cash is null
   or p_counted_cash<0 or p_counted_cash<>round(p_counted_cash,2) or length(v_reason)>1000 then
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
 and private.own_effective_payment_channel('collection',c.id,c.payment_channel) in ('cash','cod_cash');
 select coalesce(sum(r.amount),0) into v_refunded from own_business.customer_refunds r
 where r.processed_at>v_session.opened_at and r.processed_at<=now()
 and private.own_effective_payment_channel('refund',r.id,r.payment_channel) in ('cash','cod_cash');
 select coalesce(sum(case when e.event_type='cash_in' then e.amount
   when e.event_type='cash_out' then -e.amount else 0 end),0) into v_movements
 from own_business.cash_drawer_events e where e.session_id=p_session_id;
 select coalesce(sum(c.amount),0),count(*)::integer into v_unclassified,v_unclassified_count
 from own_business.customer_collections c where c.received_at>v_session.opened_at
 and c.received_at<=now() and private.own_effective_payment_channel('collection',c.id,c.payment_channel) is null;
 v_expected:=v_session.opening_float+v_collected-v_refunded+v_movements;
 v_variance:=p_counted_cash-v_expected;
 if v_variance<>0 and v_reason='' then raise exception 'Cash variance reason is required' using errcode='22023'; end if;
 if v_variance=0 then
   update own_business.cash_drawer_sessions set status='closed',close_status='zero_variance',
     expected_cash=v_expected,counted_cash=p_counted_cash,variance=0,variance_reason='',
     unclassified_amount=v_unclassified,unclassified_count=v_unclassified_count,
     closed_by=auth.uid(),closed_at=now(),close_request_id=p_request_id,
     close_requested_by=auth.uid(),close_requested_at=now(),
     close_decision_reason='Zero variance; no second approval required',version=version+1
   where id=p_session_id;
   insert into own_business.cash_drawer_events(session_id,event_type,amount,reason,actor_id)
   values(p_session_id,'drawer_closed',p_counted_cash,'Cash drawer closed with zero variance',auth.uid());
 else
   update own_business.cash_drawer_sessions set status='open',close_status='pending',
     expected_cash=v_expected,counted_cash=p_counted_cash,variance=v_variance,variance_reason=v_reason,
     unclassified_amount=v_unclassified,unclassified_count=v_unclassified_count,
     closed_by=null,closed_at=null,close_request_id=p_request_id,
     close_requested_by=auth.uid(),close_requested_at=now(),close_approved_by=null,
     close_decision_reason='',version=version+1 where id=p_session_id;
   insert into own_business.cash_drawer_close_approval_events(
     action_request_id,session_id,event_type,actor_id,reason,payload
   ) values(p_request_id,p_session_id,'close_requested',auth.uid(),v_reason,
     jsonb_build_object('expected_cash',v_expected,'counted_cash',p_counted_cash,
       'variance',v_variance,'variance_reason',v_reason,'version',v_session.version+1));
 end if;
 return private.admin_get_own_cash_drawer(p_session_id);
end $$;

-- Settlement eligibility uses effective channels but settlement records remain separate.
create or replace function private.admin_record_own_collection_settlement(
 p_request_id uuid,p_settlement_type text,p_provider text,p_batch_reference text,
 p_fee_amount numeric,p_actual_received_amount numeric,p_reason text,p_items jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_provider text:=btrim(coalesce(p_provider,'')); v_reference text:=btrim(coalesce(p_batch_reference,''));
 v_reason text:=btrim(coalesce(p_reason,'')); v_channel text;
 v_gross numeric(14,2):=0; v_expected numeric(14,2); v_variance numeric(14,2);
 v_fingerprint text; v_settlement_id uuid; v_existing own_business.customer_collection_settlements%rowtype;
 v_item record; v_collection own_business.customer_collections%rowtype; v_allocated numeric(14,2);
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_request_id is null or p_settlement_type not in ('cod_courier','bank','mobile_wallet')
   or v_provider='' or length(v_provider)>120 or v_reference='' or length(v_reference)>200
   or p_fee_amount is null or p_fee_amount<0 or p_fee_amount<>round(p_fee_amount,2)
   or p_actual_received_amount is null or p_actual_received_amount<=0 or p_actual_received_amount<>round(p_actual_received_amount,2)
   or v_reason='' or length(v_reason)>2000 or p_items is null or jsonb_typeof(p_items)<>'array'
   or jsonb_array_length(p_items) not between 1 and 100 then
   raise exception 'Settlement batch details are invalid' using errcode='22023';
 end if;
 v_channel:=p_settlement_type;
 if exists(select 1 from jsonb_array_elements(p_items) item
   where nullif(btrim(item->>'collection_id'),'') is null
     or coalesce(item->>'allocated_amount','') !~ '^[0-9]+(\.[0-9]{1,2})?$')
   or (select count(*) from jsonb_array_elements(p_items))<>
      (select count(distinct item->>'collection_id') from jsonb_array_elements(p_items) item) then
   raise exception 'Settlement allocation lines are invalid or duplicated' using errcode='22023';
 end if;
 select md5(jsonb_build_object('settlement_type',p_settlement_type,'provider',v_provider,
   'batch_reference',v_reference,'fee_amount',p_fee_amount,'actual_received_amount',p_actual_received_amount,
   'reason',v_reason,'items',(select jsonb_agg(jsonb_build_object(
     'collection_id',btrim(item->>'collection_id'),'allocated_amount',(item->>'allocated_amount')::numeric(14,2))
     order by item->>'collection_id') from jsonb_array_elements(p_items) item))::text)
 into v_fingerprint;
 select * into v_existing from own_business.customer_collection_settlements where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint or v_existing.settlement_type<>p_settlement_type
     or v_existing.provider<>v_provider or v_existing.batch_reference<>v_reference
     or v_existing.fee_amount<>p_fee_amount or v_existing.actual_received_amount<>p_actual_received_amount
     or v_existing.reason<>v_reason then
     raise exception 'Settlement request ID reused with different details' using errcode='23505';
   end if;
   return private.admin_get_own_collection_settlements();
 end if;
 for v_item in select (item->>'collection_id')::uuid collection_id,
   (item->>'allocated_amount')::numeric(14,2) allocated_amount
   from jsonb_array_elements(p_items) item order by item->>'collection_id'
 loop
   select * into v_collection from own_business.customer_collections where id=v_item.collection_id for update;
   if not found or private.own_effective_payment_channel('collection',v_collection.id,v_collection.payment_channel)<>v_channel then
     raise exception 'Collection does not match effective settlement channel' using errcode='23514';
   end if;
   select coalesce(sum(si.allocated_amount),0) into v_allocated
   from own_business.customer_collection_settlement_items si
   join own_business.customer_collection_settlements s on s.id=si.settlement_id
   where si.collection_id=v_collection.id;
   if v_item.allocated_amount<=0 or v_item.allocated_amount>v_collection.amount-v_allocated then
     raise exception 'Settlement allocation exceeds unsettled collection balance' using errcode='23514';
   end if;
   v_gross:=v_gross+v_item.allocated_amount;
 end loop;
 if p_fee_amount>v_gross then raise exception 'Recorded fee cannot exceed allocated gross amount' using errcode='22023'; end if;
 v_expected:=v_gross-p_fee_amount; v_variance:=p_actual_received_amount-v_expected;
 insert into own_business.customer_collection_settlements(
   request_id,request_fingerprint,settlement_type,provider,batch_reference,gross_allocated_amount,
   fee_amount,expected_net_amount,actual_received_amount,variance,reason,actor_id
 ) values(p_request_id,v_fingerprint,p_settlement_type,v_provider,v_reference,v_gross,
   p_fee_amount,v_expected,p_actual_received_amount,v_variance,v_reason,auth.uid())
 returning id into v_settlement_id;
 for v_item in select (item->>'collection_id')::uuid collection_id,
   (item->>'allocated_amount')::numeric(14,2) allocated_amount
   from jsonb_array_elements(p_items) item order by item->>'collection_id'
 loop
   insert into own_business.customer_collection_settlement_items(settlement_id,collection_id,allocated_amount)
   values(v_settlement_id,v_item.collection_id,v_item.allocated_amount);
 end loop;
 insert into own_business.customer_collection_settlement_events(settlement_id,event_type,actor_id,reason,payload)
 values(v_settlement_id,'settlement_recorded',auth.uid(),v_reason,
   jsonb_build_object('gross_allocated_amount',v_gross,'fee_amount',p_fee_amount,
     'expected_net_amount',v_expected,'actual_received_amount',p_actual_received_amount,
     'variance',v_variance,'line_count',jsonb_array_length(p_items)));
 return private.admin_get_own_collection_settlements();
end $$;

create or replace function private.admin_get_own_collection_settlements()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 select jsonb_build_object(
  'unsettled_collections',coalesce((
   select jsonb_agg(jsonb_build_object(
     'collection_id',c.id,'order_id',c.order_id,'amount',c.amount,'method',c.method,
     'payment_channel',private.own_effective_payment_channel('collection',c.id,c.payment_channel),
     'transaction_ref',c.transaction_ref,'received_at',c.received_at,
     'settled_amount',coalesce((select sum(si.allocated_amount)
       from own_business.customer_collection_settlement_items si where si.collection_id=c.id),0),
     'remaining_amount',c.amount-coalesce((select sum(si.allocated_amount)
       from own_business.customer_collection_settlement_items si where si.collection_id=c.id),0)
   ) order by c.received_at desc)
   from own_business.customer_collections c
   where private.own_effective_payment_channel('collection',c.id,c.payment_channel) in ('cod_courier','bank','mobile_wallet')
     and c.amount>coalesce((select sum(si.allocated_amount)
       from own_business.customer_collection_settlement_items si where si.collection_id=c.id),0)
  ),'[]'::jsonb),
  'batches',coalesce((
   select jsonb_agg(jsonb_build_object(
     'settlement_id',s.id,'settlement_type',s.settlement_type,'provider',s.provider,
     'batch_reference',s.batch_reference,'gross_allocated_amount',s.gross_allocated_amount,
     'fee_amount',s.fee_amount,'expected_net_amount',s.expected_net_amount,
     'actual_received_amount',s.actual_received_amount,'variance',s.variance,
     'reason',s.reason,'actor_id',s.actor_id,'created_at',s.created_at,
     'items',coalesce((select jsonb_agg(jsonb_build_object(
       'collection_id',si.collection_id,'order_id',c.order_id,'allocated_amount',si.allocated_amount)
       order by c.order_id)
       from own_business.customer_collection_settlement_items si
       join own_business.customer_collections c on c.id=si.collection_id
       where si.settlement_id=s.id),'[]'::jsonb)
   ) order by s.created_at desc)
   from own_business.customer_collection_settlements s
  ),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

revoke all on function private.admin_classify_own_legacy_payment_channel(uuid,text,uuid,text,text),
 private.admin_reverse_own_legacy_payment_channel_classification(uuid,text,uuid,text),
 private.admin_list_own_legacy_payment_channel_records(integer)
 from public,anon,authenticated;
grant execute on function private.admin_classify_own_legacy_payment_channel(uuid,text,uuid,text,text),
 private.admin_reverse_own_legacy_payment_channel_classification(uuid,text,uuid,text),
 private.admin_list_own_legacy_payment_channel_records(integer) to authenticated;
create or replace function public.admin_classify_own_legacy_payment_channel(
 p_request_id uuid,p_record_type text,p_record_id uuid,p_payment_channel text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_classify_own_legacy_payment_channel($1,$2,$3,$4,$5) $$;
create or replace function public.admin_reverse_own_legacy_payment_channel_classification(
 p_request_id uuid,p_record_type text,p_record_id uuid,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_reverse_own_legacy_payment_channel_classification($1,$2,$3,$4) $$;
create or replace function public.admin_list_own_legacy_payment_channel_records(p_limit integer default 200)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_legacy_payment_channel_records($1) $$;
revoke all on function public.admin_classify_own_legacy_payment_channel(uuid,text,uuid,text,text),
 public.admin_reverse_own_legacy_payment_channel_classification(uuid,text,uuid,text),
 public.admin_list_own_legacy_payment_channel_records(integer) from public,anon;
grant execute on function public.admin_classify_own_legacy_payment_channel(uuid,text,uuid,text,text),
 public.admin_reverse_own_legacy_payment_channel_classification(uuid,text,uuid,text),
 public.admin_list_own_legacy_payment_channel_records(integer) to authenticated;

revoke all on function private.admin_get_own_cash_drawer(uuid),
 private.admin_close_own_cash_drawer_v2(uuid,uuid,numeric,text),
 private.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
 private.admin_get_own_collection_settlements()
 from public,anon,authenticated;
grant execute on function private.admin_get_own_cash_drawer(uuid),
 private.admin_close_own_cash_drawer_v2(uuid,uuid,numeric,text),
 private.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
 private.admin_get_own_collection_settlements() to authenticated;

create or replace function public.admin_record_own_collection_settlement(
 p_request_id uuid,p_settlement_type text,p_provider text,p_batch_reference text,
 p_fee_amount numeric,p_actual_received_amount numeric,p_reason text,p_items jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_collection_settlement($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_get_own_collection_settlements()
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_collection_settlements() $$;
revoke all on function public.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
 public.admin_get_own_collection_settlements() from public,anon;
grant execute on function public.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
 public.admin_get_own_collection_settlements() to authenticated;

comment on table own_business.legacy_payment_channel_classification_events is
'Append-only reason-bearing effective payment-channel classifications for legacy Own collections/refunds with null original channel; original ledger rows remain unchanged.';
