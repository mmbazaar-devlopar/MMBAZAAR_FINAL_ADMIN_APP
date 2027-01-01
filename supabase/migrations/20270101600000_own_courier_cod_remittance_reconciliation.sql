-- Reconcile COD courier batches against immutable per-shipment COD fee snapshots.
alter table own_business.customer_collection_settlements
  add column if not exists courier_id uuid references own_business.couriers(id) on delete restrict,
  add column if not exists expected_fee_amount numeric(14,2),
  add column if not exists fee_variance numeric(14,2);

alter table own_business.customer_collection_settlement_items
  add column if not exists shipment_id uuid references own_business.order_shipments(id) on delete restrict,
  add column if not exists courier_id uuid references own_business.couriers(id) on delete restrict,
  add column if not exists courier_coverage_snapshot jsonb,
  add column if not exists expected_cod_fee numeric(14,2);

create index if not exists own_collection_settlement_courier_idx
  on own_business.customer_collection_settlements(courier_id,created_at desc)
  where courier_id is not null;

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
 v_expected_fee numeric(14,2):=0; v_fee_variance numeric(14,2);
 v_fingerprint text; v_settlement_id uuid; v_existing own_business.customer_collection_settlements%rowtype;
 v_item record; v_collection own_business.customer_collections%rowtype;
 v_shipment own_business.order_shipments%rowtype; v_courier own_business.couriers%rowtype;
 v_allocated numeric(14,2); v_courier_id uuid; v_seen_shipments uuid[]:=array[]::uuid[];
 v_cod_rate numeric; v_cod_fixed numeric; v_line_expected_fee numeric(14,2);
begin
 if not private.can_manage_finance() then
   raise exception 'Finance permission required' using errcode='42501';
 end if;
 if p_request_id is null or p_settlement_type not in ('cod_courier','bank','mobile_wallet') or
   v_provider='' or length(v_provider)>120 or v_reference='' or length(v_reference)>200 or
   p_fee_amount is null or p_fee_amount<0 or p_fee_amount<>round(p_fee_amount,2) or
   p_actual_received_amount is null or p_actual_received_amount<=0 or
   p_actual_received_amount<>round(p_actual_received_amount,2) or
   v_reason='' or length(v_reason)>2000 or p_items is null or jsonb_typeof(p_items)<>'array' or
   jsonb_array_length(p_items) not between 1 and 100 then
   raise exception 'Settlement batch details are invalid' using errcode='22023';
 end if;
 v_channel:=p_settlement_type;
 if exists(select 1 from jsonb_array_elements(p_items) item
   where nullif(btrim(item->>'collection_id'),'') is null or
     coalesce(item->>'allocated_amount','') !~ '^[0-9]+(\.[0-9]{1,2})?$')
   or (select count(*) from jsonb_array_elements(p_items))<>
      (select count(distinct item->>'collection_id') from jsonb_array_elements(p_items) item) then
   raise exception 'Settlement allocation lines are invalid or duplicated' using errcode='22023';
 end if;

 select md5(jsonb_build_object(
   'settlement_type',p_settlement_type,'provider',v_provider,'batch_reference',v_reference,
   'fee_amount',p_fee_amount,'actual_received_amount',p_actual_received_amount,'reason',v_reason,
   'items',(select jsonb_agg(jsonb_build_object('collection_id',btrim(item->>'collection_id'),
     'allocated_amount',(item->>'allocated_amount')::numeric(14,2)) order by item->>'collection_id'
     from jsonb_array_elements(p_items) item)
 )::text) into v_fingerprint;

 perform pg_advisory_xact_lock(hashtextextended('own:collection_settlement:'||p_request_id::text,0));
 select * into v_existing from own_business.customer_collection_settlements where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint or v_existing.settlement_type<>p_settlement_type or
      v_existing.provider<>v_provider or v_existing.batch_reference<>v_reference or
      v_existing.fee_amount<>p_fee_amount or v_existing.actual_received_amount<>p_actual_received_amount or
      v_existing.reason<>v_reason then
     raise exception 'Settlement request ID was reused with different details' using errcode='23505';
   end if;
   return private.admin_get_own_collection_settlements();
 end if;

 for v_item in
   select (item->>'collection_id')::uuid collection_id,
          (item->>'allocated_amount')::numeric(14,2) allocated_amount
   from jsonb_array_elements(p_items) item order by item->>'collection_id'
 loop
   select * into v_collection from own_business.customer_collections
   where id=v_item.collection_id for update;
   if not found or v_collection.payment_channel<>v_channel then
     raise exception 'Collection does not match settlement channel' using errcode='23514';
   end if;
   select coalesce(sum(si.allocated_amount),0) into v_allocated
   from own_business.customer_collection_settlement_items si
   where si.collection_id=v_collection.id;
   if v_item.allocated_amount<=0 or v_item.allocated_amount>(v_collection.amount-v_allocated) then
     raise exception 'Settlement allocation exceeds the unsettled collection balance' using errcode='23514';
   end if;
   v_gross:=v_gross+v_item.allocated_amount;

   if p_settlement_type='cod_courier' then
     select * into v_shipment from own_business.order_shipments s
     where s.order_id=v_collection.order_id and s.carrier_type='courier'
       and s.status='delivered' and s.delivery_proof_reference<>''
       and s.courier_id is not null and s.courier_coverage_snapshot is not null
     for share;
     if not found then
       raise exception 'COD collection requires a delivered courier shipment with proof and saved courier terms' using errcode='23514';
     end if;
     select * into v_courier from own_business.couriers where id=v_shipment.courier_id;
     if not found or (upper(v_provider)<>v_courier.courier_code and lower(v_provider)<>lower(v_courier.name)) then
       raise exception 'COD settlement provider does not match the courier on every allocated shipment' using errcode='23514';
     end if;
     if v_courier_id is null then v_courier_id:=v_courier.id;
     elsif v_courier_id<>v_courier.id then
       raise exception 'A COD settlement batch cannot mix multiple courier providers' using errcode='23514';
     end if;
     v_cod_rate:=coalesce((v_shipment.courier_coverage_snapshot->>'cod_percentage')::numeric,0);
     v_cod_fixed:=coalesce((v_shipment.courier_coverage_snapshot->>'cod_fixed_fee')::numeric,0);
     v_expected_fee:=v_expected_fee+round(v_item.allocated_amount*v_cod_rate/100,2);
     if not (v_shipment.id=any(v_seen_shipments)) then
       v_expected_fee:=v_expected_fee+v_cod_fixed;
       v_seen_shipments:=array_append(v_seen_shipments,v_shipment.id);
     end if;
   end if;
 end loop;

 if p_fee_amount>v_gross then
   raise exception 'Recorded courier fee cannot exceed allocated gross amount' using errcode='22023';
 end if;
 if p_settlement_type<>'cod_courier' then v_expected_fee:=p_fee_amount; end if;
 v_expected:=v_gross-v_expected_fee;
 v_variance:=p_actual_received_amount-v_expected;
 v_fee_variance:=p_fee_amount-v_expected_fee;

 insert into own_business.customer_collection_settlements(
   request_id,request_fingerprint,settlement_type,provider,batch_reference,
   gross_allocated_amount,fee_amount,expected_fee_amount,fee_variance,expected_net_amount,
   actual_received_amount,variance,reason,actor_id,courier_id
 ) values(
   p_request_id,v_fingerprint,p_settlement_type,v_provider,v_reference,
   v_gross,p_fee_amount,
   case when p_settlement_type='cod_courier' then v_expected_fee else null end,
   case when p_settlement_type='cod_courier' then v_fee_variance else null end,v_expected,
   p_actual_received_amount,v_variance,v_reason,auth.uid(),v_courier_id
 ) returning id into v_settlement_id;

 for v_item in
   select (item->>'collection_id')::uuid collection_id,
          (item->>'allocated_amount')::numeric(14,2) allocated_amount
   from jsonb_array_elements(p_items) item order by item->>'collection_id'
 loop
   if p_settlement_type='cod_courier' then
     select * into v_collection from own_business.customer_collections where id=v_item.collection_id;
     select * into v_shipment from own_business.order_shipments
       where order_id=v_collection.order_id and courier_id=v_courier_id and status='delivered'
       and carrier_type='courier' and delivery_proof_reference<>'' for share;
     v_cod_rate:=coalesce((v_shipment.courier_coverage_snapshot->>'cod_percentage')::numeric,0);
     v_line_expected_fee:=round(v_item.allocated_amount*v_cod_rate/100,2);
   else
     v_shipment:=null;
     v_line_expected_fee:=null;
   end if;
   insert into own_business.customer_collection_settlement_items(
     settlement_id,collection_id,allocated_amount,shipment_id,courier_id,
     courier_coverage_snapshot,expected_cod_fee
   ) values(
     v_settlement_id,v_item.collection_id,v_item.allocated_amount,
     case when p_settlement_type='cod_courier' then v_shipment.id else null end,
     case when p_settlement_type='cod_courier' then v_courier_id else null end,
     case when p_settlement_type='cod_courier' then v_shipment.courier_coverage_snapshot else null end,
     v_line_expected_fee
   );
 end loop;

 insert into own_business.customer_collection_settlement_events(
   settlement_id,event_type,actor_id,reason,payload
 ) values(
   v_settlement_id,'settlement_recorded',auth.uid(),v_reason,
   jsonb_build_object('gross_allocated_amount',v_gross,'actual_fee_amount',p_fee_amount,
     'expected_fee_amount',case when p_settlement_type='cod_courier' then v_expected_fee else null end,
     'fee_variance',case when p_settlement_type='cod_courier' then v_fee_variance else null end,
     'expected_net_amount',v_expected,'actual_received_amount',p_actual_received_amount,
     'remittance_variance',v_variance,'line_count',jsonb_array_length(p_items),
     'courier_id',v_courier_id)
 );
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
  'unsettled_collections',coalesce((select jsonb_agg(jsonb_build_object(
    'collection_id',c.id,'order_id',c.order_id,'amount',c.amount,'method',c.method,
    'payment_channel',c.payment_channel,'transaction_ref',c.transaction_ref,'received_at',c.received_at,
    'settled_amount',coalesce((select sum(si.allocated_amount) from own_business.customer_collection_settlement_items si
      where si.collection_id=c.id),0),
    'remaining_amount',c.amount-coalesce((select sum(si.allocated_amount) from own_business.customer_collection_settlement_items si
      where si.collection_id=c.id),0)
   ) order by c.received_at desc) from own_business.customer_collections c
   where c.payment_channel in ('cod_courier','bank','mobile_wallet')
   and c.amount>coalesce((select sum(si.allocated_amount) from own_business.customer_collection_settlement_items si
     where si.collection_id=c.id),0)),'[]'::jsonb),
  'batches',coalesce((select jsonb_agg(jsonb_build_object(
    'settlement_id',s.id,'settlement_type',s.settlement_type,'provider',s.provider,
    'batch_reference',s.batch_reference,'gross_allocated_amount',s.gross_allocated_amount,
    'fee_amount',s.fee_amount,'expected_fee_amount',s.expected_fee_amount,
    'fee_variance',s.fee_variance,'expected_net_amount',s.expected_net_amount,
    'actual_received_amount',s.actual_received_amount,'variance',s.variance,
    'courier_id',s.courier_id,'reason',s.reason,'actor_id',s.actor_id,'created_at',s.created_at,
    'items',coalesce((select jsonb_agg(jsonb_build_object(
      'collection_id',si.collection_id,'order_id',c.order_id,'allocated_amount',si.allocated_amount,
      'shipment_id',si.shipment_id,'courier_id',si.courier_id,
      'expected_cod_fee',si.expected_cod_fee,'courier_coverage_snapshot',si.courier_coverage_snapshot
    ) order by c.order_id) from own_business.customer_collection_settlement_items si
      join own_business.customer_collections c on c.id=si.collection_id where si.settlement_id=s.id),'[]'::jsonb)
   ) order by s.created_at desc) from own_business.customer_collection_settlements s),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

revoke all on function private.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
 private.admin_get_own_collection_settlements() from public,anon,authenticated;
grant execute on function private.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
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

comment on column own_business.customer_collection_settlements.expected_fee_amount is
'Contractual COD fee calculated from immutable courier coverage snapshots for new courier remittance batches; null on legacy/non-recomputed historical rows.';
comment on column own_business.customer_collection_settlements.fee_variance is
'Actual courier fee reported in the batch minus the expected fee derived from saved shipment coverage snapshots.';
