-- Own Finance settlement corrections are append-only reversals of exact allocation lines.
create table if not exists own_business.customer_collection_settlement_reversals (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (length(request_fingerprint)=32),
  settlement_id uuid not null references own_business.customer_collection_settlements(id) on delete restrict,
  reversal_reference text not null check (length(btrim(reversal_reference)) between 1 and 200),
  total_reversed_amount numeric(14,2) not null check (total_reversed_amount>0),
  reason text not null check (length(btrim(reason)) between 3 and 2000),
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  unique(settlement_id,reversal_reference)
);
create table if not exists own_business.customer_collection_settlement_reversal_items (
  id uuid primary key default gen_random_uuid(),
  reversal_id uuid not null references own_business.customer_collection_settlement_reversals(id) on delete restrict,
  settlement_item_id uuid not null references own_business.customer_collection_settlement_items(id) on delete restrict,
  collection_id uuid not null references own_business.customer_collections(id) on delete restrict,
  reversed_amount numeric(14,2) not null check (reversed_amount>0),
  created_at timestamptz not null default now(),
  unique(reversal_id,settlement_item_id)
);
alter table own_business.customer_collection_settlement_reversals enable row level security;
alter table own_business.customer_collection_settlement_reversal_items enable row level security;
revoke all on own_business.customer_collection_settlement_reversals,
  own_business.customer_collection_settlement_reversal_items from public,anon,authenticated;
drop trigger if exists own_settlement_reversals_immutable on own_business.customer_collection_settlement_reversals;
create trigger own_settlement_reversals_immutable before update or delete
on own_business.customer_collection_settlement_reversals for each row
execute function private.prevent_own_settlement_mutation();
drop trigger if exists own_settlement_reversal_items_immutable on own_business.customer_collection_settlement_reversal_items;
create trigger own_settlement_reversal_items_immutable before update or delete
on own_business.customer_collection_settlement_reversal_items for each row
execute function private.prevent_own_settlement_mutation();

create or replace function private.own_effective_collection_settled_amount(p_collection_id uuid)
returns numeric language sql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
  select coalesce(sum(greatest(0,si.allocated_amount-coalesce(reversed.amount,0))),0)::numeric(14,2)
  from own_business.customer_collection_settlement_items si
  left join lateral (
    select sum(ri.reversed_amount) amount
    from own_business.customer_collection_settlement_reversal_items ri
    where ri.settlement_item_id=si.id
  ) reversed on true
  where si.collection_id=p_collection_id
$$;
revoke all on function private.own_effective_collection_settled_amount(uuid) from public,anon,authenticated;

create or replace function private.admin_reverse_own_collection_settlement(
  p_request_id uuid,p_settlement_id uuid,p_reversal_reference text,p_reason text,p_items jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_reference text:=btrim(coalesce(p_reversal_reference,''));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_fingerprint text;
  v_existing own_business.customer_collection_settlement_reversals%rowtype;
  v_settlement own_business.customer_collection_settlements%rowtype;
  v_item record;
  v_original own_business.customer_collection_settlement_items%rowtype;
  v_collection_id uuid;
  v_reversed numeric(14,2);
  v_total numeric(14,2):=0;
  v_reversal_id uuid;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or p_settlement_id is null or
     v_reference='' or length(v_reference)>200 or
     v_reason='' or length(v_reason) not between 3 and 2000 or
     p_items is null or jsonb_typeof(p_items)<>'array' or jsonb_array_length(p_items) not between 1 and 100 then
    raise exception 'Settlement reversal details are invalid' using errcode='22023';
  end if;
  if exists(select 1 from jsonb_array_elements(p_items) x
    where nullif(btrim(x->>'settlement_item_id'),'') is null
       or coalesce(x->>'reversed_amount','') !~ '^[0-9]+(\.[0-9]{1,2})?$')
     or (select count(*) from jsonb_array_elements(p_items))<>
        (select count(distinct x->>'settlement_item_id') from jsonb_array_elements(p_items) x) then
    raise exception 'Settlement reversal allocation lines are invalid or duplicated' using errcode='22023';
  end if;
  select md5(jsonb_build_object(
    'settlement_id',p_settlement_id,'reversal_reference',v_reference,'reason',v_reason,
    'items',(select jsonb_agg(jsonb_build_object(
      'settlement_item_id',btrim(x->>'settlement_item_id'),
      'reversed_amount',(x->>'reversed_amount')::numeric(14,2)
    ) order by x->>'settlement_item_id') from jsonb_array_elements(p_items) x)
  )::text) into v_fingerprint;
  perform pg_advisory_xact_lock(hashtextextended('own:settlement_reversal:'||p_request_id::text,0));
  select * into v_existing from own_business.customer_collection_settlement_reversals where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Settlement reversal request ID was reused with different details' using errcode='23505';
    end if;
    return private.admin_get_own_collection_settlements();
  end if;
  select * into v_settlement from own_business.customer_collection_settlements
  where id=p_settlement_id for update;
  if not found then raise exception 'Settlement batch was not found' using errcode='P0002'; end if;
  perform pg_advisory_xact_lock(hashtextextended('own:settlement:'||p_settlement_id::text,0));
  perform 1
  from own_business.customer_collections c
  join own_business.customer_collection_settlement_items si on si.collection_id=c.id
  where si.settlement_id=p_settlement_id
    and si.id in (
      select (x->>'settlement_item_id')::uuid
      from jsonb_array_elements(p_items) x
    )
  order by c.id
  for update of c;
  for v_item in
    select (x->>'settlement_item_id')::uuid settlement_item_id,
           (x->>'reversed_amount')::numeric(14,2) reversed_amount
    from jsonb_array_elements(p_items) x order by x->>'settlement_item_id'
  loop
    select * into v_original from own_business.customer_collection_settlement_items si
    where si.id=v_item.settlement_item_id and si.settlement_id=p_settlement_id for update;
    if not found then raise exception 'Reversal line does not belong to the selected settlement' using errcode='23514'; end if;
    perform 1 from own_business.customer_collections c where c.id=v_original.collection_id for update;
    select coalesce(sum(ri.reversed_amount),0) into v_reversed
    from own_business.customer_collection_settlement_reversal_items ri
    where ri.settlement_item_id=v_original.id;
    if v_item.reversed_amount<=0 or v_item.reversed_amount>v_original.allocated_amount-v_reversed then
      raise exception 'Reversal exceeds the remaining allocation amount' using errcode='23514';
    end if;
    v_total:=v_total+v_item.reversed_amount;
  end loop;
  insert into own_business.customer_collection_settlement_reversals(
    request_id,request_fingerprint,settlement_id,reversal_reference,total_reversed_amount,reason,actor_id
  ) values(p_request_id,v_fingerprint,p_settlement_id,v_reference,v_total,v_reason,auth.uid())
  returning id into v_reversal_id;
  for v_item in
    select (x->>'settlement_item_id')::uuid settlement_item_id,
           (x->>'reversed_amount')::numeric(14,2) reversed_amount
    from jsonb_array_elements(p_items) x order by x->>'settlement_item_id'
  loop
    select collection_id into v_collection_id from own_business.customer_collection_settlement_items
    where id=v_item.settlement_item_id;
    insert into own_business.customer_collection_settlement_reversal_items(
      reversal_id,settlement_item_id,collection_id,reversed_amount
    ) values(v_reversal_id,v_item.settlement_item_id,v_collection_id,v_item.reversed_amount);
  end loop;
  return private.admin_get_own_collection_settlements();
end $$;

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
   select private.own_effective_collection_settled_amount(v_collection.id) into v_allocated;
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
    'settled_amount',private.own_effective_collection_settled_amount(c.id),
    'remaining_amount',c.amount-private.own_effective_collection_settled_amount(c.id)
   ) order by c.received_at desc) from own_business.customer_collections c
   where c.payment_channel in ('cod_courier','bank','mobile_wallet')
   and c.amount>private.own_effective_collection_settled_amount(c.id)),'[]'::jsonb),
  'batches',coalesce((select jsonb_agg(jsonb_build_object(
    'settlement_id',s.id,'settlement_type',s.settlement_type,'provider',s.provider,
    'batch_reference',s.batch_reference,'gross_allocated_amount',s.gross_allocated_amount,
    'fee_amount',s.fee_amount,'expected_fee_amount',s.expected_fee_amount,
    'fee_variance',s.fee_variance,'expected_net_amount',s.expected_net_amount,
    'actual_received_amount',s.actual_received_amount,'variance',s.variance,
    'courier_id',s.courier_id,'reason',s.reason,'actor_id',s.actor_id,'created_at',s.created_at,
    'reversals',coalesce((
      select jsonb_agg(jsonb_build_object(
        'reversal_id',r.id,'reversal_reference',r.reversal_reference,
        'total_reversed_amount',r.total_reversed_amount,'reason',r.reason,
        'actor_id',r.actor_id,'created_at',r.created_at,
        'items',coalesce((
          select jsonb_agg(jsonb_build_object(
            'settlement_item_id',ri.settlement_item_id,
            'collection_id',ri.collection_id,'reversed_amount',ri.reversed_amount
          ) order by ri.settlement_item_id)
          from own_business.customer_collection_settlement_reversal_items ri
          where ri.reversal_id=r.id
        ),'[]'::jsonb)
      ) order by r.created_at desc)
      from own_business.customer_collection_settlement_reversals r
      where r.settlement_id=s.id
    ),'[]'::jsonb),
    'items',coalesce((select jsonb_agg(jsonb_build_object(
      'settlement_item_id',si.id,'collection_id',si.collection_id,'order_id',c.order_id,'allocated_amount',si.allocated_amount,
      'reversed_amount',coalesce(reversed.amount,0),
      'effective_allocated_amount',greatest(0,si.allocated_amount-coalesce(reversed.amount,0)),
      'shipment_id',si.shipment_id,'courier_id',si.courier_id,
      'expected_cod_fee',si.expected_cod_fee,'courier_coverage_snapshot',si.courier_coverage_snapshot
    ) order by c.order_id) from own_business.customer_collection_settlement_items si
      join own_business.customer_collections c on c.id=si.collection_id
      left join lateral (
        select sum(ri.reversed_amount) amount
        from own_business.customer_collection_settlement_reversal_items ri
        where ri.settlement_item_id=si.id
      ) reversed on true
      where si.settlement_id=s.id),'[]'::jsonb)
   ) order by s.created_at desc) from own_business.customer_collection_settlements s),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

revoke all on function private.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
  private.admin_get_own_collection_settlements(),
  private.admin_reverse_own_collection_settlement(uuid,uuid,text,text,jsonb)
from public,anon,authenticated;
grant execute on function private.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
  private.admin_get_own_collection_settlements(),
  private.admin_reverse_own_collection_settlement(uuid,uuid,text,text,jsonb)
to authenticated;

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
create or replace function public.admin_reverse_own_collection_settlement(
 p_request_id uuid,p_settlement_id uuid,p_reversal_reference text,p_reason text,p_items jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_reverse_own_collection_settlement($1,$2,$3,$4,$5) $$;
revoke all on function public.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
  public.admin_get_own_collection_settlements(),
  public.admin_reverse_own_collection_settlement(uuid,uuid,text,text,jsonb)
from public,anon;
grant execute on function public.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
  public.admin_get_own_collection_settlements(),
  public.admin_reverse_own_collection_settlement(uuid,uuid,text,text,jsonb)
to authenticated;

create or replace function private.admin_import_own_collection_statement(
  p_request_id uuid,
  p_settlement_channel text,
  p_provider text,
  p_account_reference text,
  p_source_file_name text,
  p_source_mime_type text,
  p_source_sha256 text,
  p_rows jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_provider text := btrim(coalesce(p_provider,''));
  v_account text := btrim(coalesce(p_account_reference,''));
  v_file text := btrim(coalesce(p_source_file_name,''));
  v_mime text := btrim(coalesce(p_source_mime_type,''));
  v_fingerprint text;
  v_import_id uuid;
  v_existing own_business.collection_statement_imports%rowtype;
  v_row record;
  v_collection own_business.customer_collections%rowtype;
  v_match_count integer;
  v_remaining numeric(14,2);
  v_inserted integer := 0;
  v_matched integer := 0;
  v_ambiguous integer := 0;
  v_variance integer := 0;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null
     or p_settlement_channel not in ('bank','mobile_wallet','cod_courier')
     or v_provider = '' or char_length(v_provider) > 120
     or char_length(v_account) > 200
     or v_file = '' or char_length(v_file) > 240
     or v_mime = '' or char_length(v_mime) > 120
     or coalesce(p_source_sha256,'') !~ '^[0-9a-f]{64}$'
     or p_rows is null or jsonb_typeof(p_rows) <> 'array'
     or jsonb_array_length(p_rows) not between 1 and 5000 then
    raise exception 'Statement import metadata or rows are invalid' using errcode = '22023';
  end if;
  if exists (
    select 1 from jsonb_array_elements(p_rows) r
    where coalesce(r->>'row_number','') !~ '^[1-9][0-9]{0,8}$'
       or nullif(btrim(r->>'row_fingerprint'),'') is null
       or coalesce(r->>'row_fingerprint','') !~ '^[0-9a-f]{32}$'
       or nullif(btrim(r->>'external_reference'),'') is null
       or char_length(btrim(r->>'external_reference')) > 200
       or coalesce(r->>'amount','') !~ '^[0-9]+(\.[0-9]{1,2})?$'
       or (r->>'amount')::numeric <= 0
       or char_length(coalesce(r->>'description','')) > 2000
       or (nullif(r->>'posted_at','') is not null and
           (r->>'posted_at') !~ '^\\d{4}-\\d{2}-\\d{2}T') 
  ) then
    raise exception 'Statement row contains invalid fields' using errcode = '22023';
  end if;
  if (select count(*) from jsonb_array_elements(p_rows))
     <> (select count(distinct r->>'row_number') from jsonb_array_elements(p_rows) r)
     or (select count(*) from jsonb_array_elements(p_rows))
     <> (select count(distinct r->>'row_fingerprint') from jsonb_array_elements(p_rows) r) then
    raise exception 'Duplicate statement row number or fingerprint' using errcode = '23505';
  end if;

  select md5(jsonb_build_object(
    'channel',p_settlement_channel,'provider',v_provider,'account',v_account,
    'file',v_file,'mime',v_mime,'sha256',p_source_sha256,'rows',p_rows
  )::text) into v_fingerprint;

  select * into v_existing from own_business.collection_statement_imports
  where request_id = p_request_id;
  if found then
    if v_existing.request_fingerprint <> v_fingerprint then
      raise exception 'Statement import request ID reused with different payload' using errcode = '23505';
    end if;
    return private.admin_get_own_collection_statement_import(v_existing.id);
  end if;

  insert into own_business.collection_statement_imports(
    request_id,request_fingerprint,settlement_channel,provider,account_reference,
    source_file_name,source_mime_type,source_sha256,imported_row_count,actor_id
  ) values (
    p_request_id,v_fingerprint,p_settlement_channel,v_provider,v_account,
    v_file,v_mime,p_source_sha256,jsonb_array_length(p_rows),auth.uid()
  ) returning id into v_import_id;

  for v_row in
    select (r->>'row_number')::integer row_number,
           r->>'row_fingerprint' row_fingerprint,
           btrim(r->>'external_reference') external_reference,
           nullif(r->>'posted_at','')::timestamptz posted_at,
           coalesce(r->>'description','') description,
           (r->>'amount')::numeric(14,2) amount
    from jsonb_array_elements(p_rows) r
    order by (r->>'row_number')::integer
  loop
    v_match_count := 0;
    v_remaining := null;
    v_collection := null;
    select count(*) into v_match_count
    from own_business.customer_collections c
    where c.payment_channel = p_settlement_channel
      and nullif(btrim(c.transaction_ref),'') = v_row.external_reference;
    if v_match_count = 1 then
      select c.* into v_collection
      from own_business.customer_collections c
      where c.payment_channel = p_settlement_channel
        and nullif(btrim(c.transaction_ref),'') = v_row.external_reference;
      select c.amount - private.own_effective_collection_settled_amount(c.id) into v_remaining
      from own_business.customer_collections c
      where c.id = v_collection.id;
    end if;

    insert into own_business.collection_statement_rows(
      import_id,source_row_number,row_fingerprint,external_reference,posted_at,
      description,statement_amount,match_status,candidate_collection_id,
      candidate_remaining_amount,match_note
    ) values (
      v_import_id,v_row.row_number,v_row.row_fingerprint,v_row.external_reference,
      v_row.posted_at,v_row.description,v_row.amount,
      case
        when v_match_count = 0 then 'unmatched'
        when v_match_count > 1 then 'ambiguous'
        when v_remaining is null or v_remaining <= 0 then 'amount_variance'
        when v_row.amount > v_remaining then 'amount_variance'
        else 'matched_candidate'
      end,
      case when v_match_count = 1 then v_collection.id else null end,
      v_remaining,
      case
        when v_match_count = 0 then 'No exact collection transaction reference found'
        when v_match_count > 1 then 'More than one collection uses this transaction reference'
        when v_remaining is null or v_remaining <= 0 then 'Collection has no remaining unsettled balance'
        when v_row.amount > v_remaining then 'Statement amount exceeds remaining collection balance'
        else 'Exact reference candidate; finance confirmation is required'
      end
    );
    v_inserted := v_inserted + 1;
    if v_match_count > 1 then v_ambiguous := v_ambiguous + 1; end if;
    if v_match_count = 1 and (v_remaining is null or v_remaining <= 0 or v_row.amount > v_remaining) then v_variance := v_variance + 1; end if;
    if v_match_count = 1 and v_remaining > 0 and v_row.amount <= v_remaining then v_matched := v_matched + 1; end if;
  end loop;

  return jsonb_build_object(
    'import_id',v_import_id,'imported_row_count',v_inserted,
    'matched_candidate_count',v_matched,'ambiguous_count',v_ambiguous,
    'amount_variance_count',v_variance,'unmatched_count',v_inserted-v_matched-v_ambiguous-v_variance
  );
end;
$$;
create or replace function private.admin_get_own_collection_statement_import(p_import_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  select jsonb_build_object(
    'import_id',i.id,
    'settlement_channel',i.settlement_channel,
    'provider',i.provider,
    'account_reference',i.account_reference,
    'source_file_name',i.source_file_name,
    'source_mime_type',i.source_mime_type,
    'source_sha256',i.source_sha256,
    'imported_row_count',i.imported_row_count,
    'actor_id',i.actor_id,
    'imported_at',i.imported_at,
    'rows',coalesce((
      select jsonb_agg(jsonb_build_object(
        'row_id',r.id,
        'row_number',r.source_row_number,
        'external_reference',r.external_reference,
        'posted_at',r.posted_at,
        'description',r.description,
        'amount',r.statement_amount,
        'match_status',case
          when not exists (
            select 1 from own_business.collection_statement_reference_collisions c
            where c.statement_row_id=r.id
          ) then r.match_status
          when exists (
            select 1
            from own_business.collection_statement_reference_collisions c
            join lateral (
              select e.event_type,e.canonical_statement_row_id
              from own_business.collection_statement_collision_resolution_events e
              where e.collision_group_fingerprint=c.collision_group_fingerprint
              order by e.created_at desc,e.id desc
              limit 1
            ) latest on true
            where c.statement_row_id=r.id
              and latest.event_type='resolve'
              and latest.canonical_statement_row_id=r.id
          ) then r.match_status
          else 'duplicate_reference_collision'
        end,
        'candidate_collection_id',r.candidate_collection_id,
        'candidate_remaining_amount',case when r.candidate_collection_id is null then r.candidate_remaining_amount else greatest(0,coalesce(c.amount,r.candidate_remaining_amount,0)-coalesce(settlement.allocated_amount,0)) end,
        'settlement_allocated_amount',coalesce(settlement.allocated_amount,0),
        'settlement_remaining_amount',case when r.candidate_collection_id is null then null else greatest(0,coalesce(c.amount,r.candidate_remaining_amount,0)-coalesce(settlement.allocated_amount,0)) end,
        'settlement_status',case when r.candidate_collection_id is null then 'not_applicable' when coalesce(settlement.allocated_amount,0)<=0 then 'unsettled' when greatest(0,coalesce(c.amount,r.candidate_remaining_amount,0)-coalesce(settlement.allocated_amount,0))=0 then 'settled' else 'partially_settled' end,
        'settlement_batch_ids',coalesce(settlement.batch_ids,'[]'::jsonb),
        'collision_count',(
          select count(*)
          from own_business.collection_statement_reference_collisions c
          where c.collision_group_fingerprint in (
            select cx.collision_group_fingerprint
            from own_business.collection_statement_reference_collisions cx
            where cx.statement_row_id=r.id
          )
        ),
        'match_note',case
          when exists (
            select 1
            from own_business.collection_statement_reference_collisions c
            join lateral (
              select e.event_type,e.canonical_statement_row_id
              from own_business.collection_statement_collision_resolution_events e
              where e.collision_group_fingerprint=c.collision_group_fingerprint
              order by e.created_at desc,e.id desc
              limit 1
            ) latest on true
            where c.statement_row_id=r.id
              and latest.event_type='resolve'
              and latest.canonical_statement_row_id=r.id
          ) then 'This row was explicitly selected as the canonical statement row by finance review'
          when exists (
            select 1 from own_business.collection_statement_reference_collisions c
            where c.statement_row_id=r.id
          ) then 'Duplicate transaction reference remains unresolved or this row was superseded'
          else r.match_note
        end
      ) order by r.source_row_number)
      from own_business.collection_statement_rows r
      left join own_business.customer_collections c on c.id=r.candidate_collection_id
      left join lateral (
        select private.own_effective_collection_settled_amount(r.candidate_collection_id) allocated_amount,
          coalesce(jsonb_agg(distinct si.settlement_id),'[]'::jsonb) batch_ids
        from own_business.customer_collection_settlement_items si
        where si.collection_id=r.candidate_collection_id
      ) settlement on true
      where r.import_id=i.id
    ),'[]'::jsonb)
  ) into v_result
  from own_business.collection_statement_imports i
  where i.id=p_import_id;
  return coalesce(v_result,'{}'::jsonb);
end;
$$;
create or replace function private.own_reward_order_qualification(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_order own_business.orders%rowtype;
  v_item_count integer;
  v_is_own boolean:=false;
  v_delivered boolean:=false;
  v_has_pod boolean:=false;
  v_has_return boolean:=false;
  v_has_refund boolean:=false;
  v_has_unclassified boolean:=false;
  v_has_unsettled_non_cash boolean:=false;
  v_collected numeric(14,2):=0;
  v_refunded numeric(14,2):=0;
  v_payable numeric(14,2):=0;
  v_reason text:='eligible';
  v_eligible boolean:=false;
begin
  select * into v_order from own_business.orders o where o.id=p_order_id;
  if not found then
    return jsonb_build_object('eligible',false,'status','order_missing','reason','Own order not found');
  end if;
  v_payable:=coalesce(v_order.payable_amount,v_order.total_amount,0);
  select count(*)::integer into v_item_count from own_business.order_items oi where oi.order_id=v_order.id;
  v_is_own:=case when jsonb_typeof(v_order.items)='array'
    then jsonb_array_length(v_order.items)>0 and v_item_count=jsonb_array_length(v_order.items)
    else false end
    and not exists(
      select 1 from own_business.order_items oi
      left join own_business.products p on p.id=oi.product_id
      where oi.order_id=v_order.id
        and (oi.source_owner is distinct from 'own' or oi.quantity_snapshot is null or oi.quantity_snapshot<=0
          or p.id is null or p.supplier_id is distinct from 'own' or p.supplier_product_id is not null)
    );
  select exists(select 1 from own_business.order_lifecycle l
    where l.order_id=v_order.id and l.current_status='delivered') into v_delivered;
  select exists(select 1 from own_business.order_shipments s
    where s.order_id=v_order.id and s.status='delivered'
      and nullif(btrim(s.delivery_proof_reference),'') is not null) into v_has_pod;
  select coalesce(sum(c.amount),0)::numeric(14,2) into v_collected
    from own_business.customer_collections c where c.order_id=v_order.id;
  select coalesce(sum(rf.amount),0)::numeric(14,2) into v_refunded
    from own_business.customer_refunds rf where rf.order_id=v_order.id;
  select exists(select 1 from own_business.customer_returns r where r.order_id=v_order.id)
    into v_has_return;
  v_has_refund:=v_refunded>0;
  select exists(select 1 from own_business.customer_collections c
    where c.order_id=v_order.id and c.payment_channel is null) into v_has_unclassified;
  select exists(
    select 1 from own_business.customer_collections c
    where c.order_id=v_order.id and c.payment_channel in ('cod_courier','bank','mobile_wallet')
      and (
        c.amount>private.own_effective_collection_settled_amount(c.id)
        or exists(
          select 1 from own_business.customer_collection_settlement_items si
          join own_business.customer_collection_settlements settlement on settlement.id=si.settlement_id
          where si.collection_id=c.id and settlement.variance<>0
        )
      )
  ) into v_has_unsettled_non_cash;

  if not v_is_own then v_reason:='mixed_or_incomplete_own_order';
  elsif not v_delivered then v_reason:='order_not_delivered';
  elsif not v_has_pod then v_reason:='delivery_proof_missing';
  elsif v_has_return then v_reason:='order_has_return_record';
  elsif v_has_refund then v_reason:='order_has_refund';
  elsif v_has_unclassified then v_reason:='collection_channel_unclassified';
  elsif v_has_unsettled_non_cash then v_reason:='collection_not_fully_settled';
  elsif v_collected-v_refunded<v_payable then v_reason:='actual_collection_below_payable';
  else v_eligible:=true;
  end if;

  return jsonb_build_object(
    'eligible',v_eligible,'status',case when v_eligible then 'eligible' else v_reason end,
    'reason',case when v_eligible then 'Delivered Own order with POD and fully reconciled actual collection' else v_reason end,
    'order_id',v_order.id,'order_status',coalesce((select l.current_status from own_business.order_lifecycle l where l.order_id=v_order.id),''),
    'created_at',v_order.created_at,'subtotal',coalesce(v_order.subtotal,0),
    'discount',coalesce(v_order.discount,0),'payable_amount',v_payable,
    'collected_amount',v_collected,'refunded_amount',v_refunded,
    'net_collected_amount',v_collected-v_refunded,'own_scope_verified',v_is_own,
    'delivery_proof_verified',v_has_pod,'settlement_reconciled',not v_has_unsettled_non_cash and not v_has_unclassified
  );
end;
$$;

comment on table own_business.customer_collection_settlement_reversals is
'Immutable Finance-authorized corrections to previously recorded Own collection settlement allocations. Each reversal requires an external reversal reference, reason and exact allocation-line amounts; original settlement rows remain unchanged.';
