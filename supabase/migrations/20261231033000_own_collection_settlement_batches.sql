-- Own Business COD courier, bank and mobile-wallet settlement reconciliation.
alter table own_business.customer_collections
  drop constraint if exists own_customer_collections_payment_channel_check;
alter table own_business.customer_collections
  add constraint own_customer_collections_payment_channel_check
  check (payment_channel is null or payment_channel in (
    'cash', 'cod_cash', 'cod_courier', 'bank', 'mobile_wallet', 'card', 'other'
  ));
alter table own_business.customer_collection_requests
  drop constraint if exists own_customer_collection_requests_payment_channel_check;
alter table own_business.customer_collection_requests
  add constraint own_customer_collection_requests_payment_channel_check
  check (payment_channel is null or payment_channel in (
    'cash', 'cod_cash', 'cod_courier', 'bank', 'mobile_wallet', 'card', 'other'
  ));
alter table own_business.customer_refunds
  drop constraint if exists own_customer_refunds_payment_channel_check;
alter table own_business.customer_refunds
  add constraint own_customer_refunds_payment_channel_check
  check (payment_channel is null or payment_channel in (
    'cash', 'cod_cash', 'cod_courier', 'bank', 'mobile_wallet', 'card', 'other'
  ));

create table if not exists own_business.customer_collection_settlements (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (length(request_fingerprint) = 32),
  settlement_type text not null check (settlement_type in ('cod_courier', 'bank', 'mobile_wallet')),
  provider text not null check (length(btrim(provider)) between 1 and 120),
  batch_reference text not null check (length(btrim(batch_reference)) between 1 and 200),
  gross_allocated_amount numeric(14,2) not null check (gross_allocated_amount > 0),
  fee_amount numeric(14,2) not null check (fee_amount >= 0),
  expected_net_amount numeric(14,2) not null check (expected_net_amount >= 0),
  actual_received_amount numeric(14,2) not null check (actual_received_amount > 0),
  variance numeric(14,2) not null,
  reason text not null check (length(btrim(reason)) between 1 and 2000),
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  check (fee_amount <= gross_allocated_amount),
  unique(settlement_type, provider, batch_reference)
);

create table if not exists own_business.customer_collection_settlement_items (
  id uuid primary key default gen_random_uuid(),
  settlement_id uuid not null references own_business.customer_collection_settlements(id) on delete restrict,
  collection_id uuid not null references own_business.customer_collections(id) on delete restrict,
  allocated_amount numeric(14,2) not null check (allocated_amount > 0),
  created_at timestamptz not null default now(),
  unique(settlement_id, collection_id)
);

create table if not exists own_business.customer_collection_settlement_events (
  id uuid primary key default gen_random_uuid(),
  settlement_id uuid not null references own_business.customer_collection_settlements(id) on delete restrict,
  event_type text not null check (event_type = 'settlement_recorded'),
  actor_id uuid references auth.users(id) on delete set null,
  reason text not null,
  payload jsonb not null default '{}'::jsonb check (jsonb_typeof(payload) = 'object'),
  created_at timestamptz not null default now()
);

alter table own_business.customer_collection_settlements enable row level security;
alter table own_business.customer_collection_settlement_items enable row level security;
alter table own_business.customer_collection_settlement_events enable row level security;
revoke all on own_business.customer_collection_settlements,
  own_business.customer_collection_settlement_items,
  own_business.customer_collection_settlement_events
from public, anon, authenticated;

create or replace function private.prevent_own_settlement_mutation()
returns trigger language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ begin
  raise exception 'Own settlement records are immutable' using errcode = '55000';
end $$;
revoke all on function private.prevent_own_settlement_mutation() from public, anon, authenticated;

drop trigger if exists own_settlements_immutable on own_business.customer_collection_settlements;
create trigger own_settlements_immutable before update or delete
on own_business.customer_collection_settlements for each row
execute function private.prevent_own_settlement_mutation();
drop trigger if exists own_settlement_items_immutable on own_business.customer_collection_settlement_items;
create trigger own_settlement_items_immutable before update or delete
on own_business.customer_collection_settlement_items for each row
execute function private.prevent_own_settlement_mutation();
drop trigger if exists own_settlement_events_immutable on own_business.customer_collection_settlement_events;
create trigger own_settlement_events_immutable before update or delete
on own_business.customer_collection_settlement_events for each row
execute function private.prevent_own_settlement_mutation();

create or replace function private.admin_record_own_collection_settlement(
  p_request_id uuid,
  p_settlement_type text,
  p_provider text,
  p_batch_reference text,
  p_fee_amount numeric,
  p_actual_received_amount numeric,
  p_reason text,
  p_items jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_provider text := btrim(coalesce(p_provider, ''));
  v_reference text := btrim(coalesce(p_batch_reference, ''));
  v_reason text := btrim(coalesce(p_reason, ''));
  v_channel text;
  v_gross numeric(14,2) := 0;
  v_expected numeric(14,2);
  v_variance numeric(14,2);
  v_fingerprint text;
  v_settlement_id uuid;
  v_existing own_business.customer_collection_settlements%rowtype;
  v_item record;
  v_collection own_business.customer_collections%rowtype;
  v_allocated numeric(14,2);
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null
     or p_settlement_type not in ('cod_courier', 'bank', 'mobile_wallet')
     or v_provider = '' or char_length(v_provider) > 120
     or v_reference = '' or char_length(v_reference) > 200
     or p_fee_amount is null or p_fee_amount < 0 or p_fee_amount <> round(p_fee_amount,2)
     or p_actual_received_amount is null or p_actual_received_amount <= 0
       or p_actual_received_amount <> round(p_actual_received_amount,2)
     or v_reason = '' or char_length(v_reason) > 2000
     or p_items is null or jsonb_typeof(p_items) <> 'array'
     or jsonb_array_length(p_items) not between 1 and 100 then
    raise exception 'Settlement batch details are invalid' using errcode = '22023';
  end if;
  v_channel := p_settlement_type;
  if exists (
    select 1 from jsonb_array_elements(p_items) item
    where nullif(btrim(item->>'collection_id'), '') is null
       or coalesce(item->>'allocated_amount','') !~ '^[0-9]+(\\.[0-9]{1,2})?$'
  ) or (select count(*) from jsonb_array_elements(p_items))
       <> (select count(distinct item->>'collection_id') from jsonb_array_elements(p_items) item) then
    raise exception 'Settlement allocation lines are invalid or duplicated'
      using errcode = '22023';
  end if;

  select md5(jsonb_build_object(
    'settlement_type', p_settlement_type,
    'provider', v_provider,
    'batch_reference', v_reference,
    'fee_amount', p_fee_amount,
    'actual_received_amount', p_actual_received_amount,
    'reason', v_reason,
    'items', (
      select jsonb_agg(jsonb_build_object(
        'collection_id', btrim(item->>'collection_id'),
        'allocated_amount', (item->>'allocated_amount')::numeric(14,2)
      ) order by item->>'collection_id')
      from jsonb_array_elements(p_items) item
    )
  )::text) into v_fingerprint;

  select * into v_existing from own_business.customer_collection_settlements
  where request_id = p_request_id;
  if found then
    if v_existing.request_fingerprint <> v_fingerprint
       or v_existing.settlement_type <> p_settlement_type
       or v_existing.provider <> v_provider
       or v_existing.batch_reference <> v_reference
       or v_existing.fee_amount <> p_fee_amount
       or v_existing.actual_received_amount <> p_actual_received_amount
       or v_existing.reason <> v_reason then
      raise exception 'Settlement request ID was reused with different details'
        using errcode = '23505';
    end if;
    return private.admin_get_own_collection_settlements();
  end if;

  for v_item in
    select (item->>'collection_id')::uuid as collection_id,
           (item->>'allocated_amount')::numeric(14,2) as allocated_amount
    from jsonb_array_elements(p_items) item
    order by item->>'collection_id'
  loop
    select * into v_collection from own_business.customer_collections
    where id = v_item.collection_id for update;
    if not found or v_collection.payment_channel <> v_channel then
      raise exception 'Collection does not match settlement channel'
        using errcode = '23514';
    end if;
    select coalesce(sum(si.allocated_amount),0) into v_allocated
    from own_business.customer_collection_settlement_items si
    join own_business.customer_collection_settlements s on s.id = si.settlement_id
    where si.collection_id = v_collection.id;
    if v_item.allocated_amount <= 0 or v_item.allocated_amount > (v_collection.amount - v_allocated) then
      raise exception 'Settlement allocation exceeds the unsettled collection balance'
        using errcode = '23514';
    end if;
    v_gross := v_gross + v_item.allocated_amount;
  end loop;

  if p_fee_amount > v_gross then
    raise exception 'Recorded fee cannot exceed allocated gross amount'
      using errcode = '22023';
  end if;
  v_expected := v_gross - p_fee_amount;
  v_variance := p_actual_received_amount - v_expected;

  insert into own_business.customer_collection_settlements(
    request_id, request_fingerprint, settlement_type, provider, batch_reference,
    gross_allocated_amount, fee_amount, expected_net_amount,
    actual_received_amount, variance, reason, actor_id
  ) values (
    p_request_id, v_fingerprint, p_settlement_type, v_provider, v_reference,
    v_gross, p_fee_amount, v_expected, p_actual_received_amount,
    v_variance, v_reason, auth.uid()
  ) returning id into v_settlement_id;

  for v_item in
    select (item->>'collection_id')::uuid as collection_id,
           (item->>'allocated_amount')::numeric(14,2) as allocated_amount
    from jsonb_array_elements(p_items) item
    order by item->>'collection_id'
  loop
    insert into own_business.customer_collection_settlement_items(
      settlement_id, collection_id, allocated_amount
    ) values (v_settlement_id, v_item.collection_id, v_item.allocated_amount);
  end loop;

  insert into own_business.customer_collection_settlement_events(
    settlement_id, event_type, actor_id, reason, payload
  ) values (
    v_settlement_id, 'settlement_recorded', auth.uid(), v_reason,
    jsonb_build_object(
      'gross_allocated_amount', v_gross, 'fee_amount', p_fee_amount,
      'expected_net_amount', v_expected, 'actual_received_amount', p_actual_received_amount,
      'variance', v_variance, 'line_count', jsonb_array_length(p_items)
    )
  );
  return private.admin_get_own_collection_settlements();
end;
$$;

create or replace function private.admin_get_own_collection_settlements()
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
    'unsettled_collections', coalesce((
      select jsonb_agg(jsonb_build_object(
        'collection_id', c.id, 'order_id', c.order_id,
        'amount', c.amount, 'method', c.method,
        'payment_channel', c.payment_channel,
        'transaction_ref', c.transaction_ref, 'received_at', c.received_at,
        'settled_amount', coalesce((
          select sum(si.allocated_amount)
          from own_business.customer_collection_settlement_items si
          where si.collection_id = c.id
        ),0),
        'remaining_amount', c.amount - coalesce((
          select sum(si.allocated_amount)
          from own_business.customer_collection_settlement_items si
          where si.collection_id = c.id
        ),0)
      ) order by c.received_at desc)
      from own_business.customer_collections c
      where c.payment_channel in ('cod_courier','bank','mobile_wallet')
        and c.amount > coalesce((
          select sum(si.allocated_amount)
          from own_business.customer_collection_settlement_items si
          where si.collection_id = c.id
        ),0)
    ), '[]'::jsonb),
    'batches', coalesce((
      select jsonb_agg(jsonb_build_object(
        'settlement_id', s.id, 'settlement_type', s.settlement_type,
        'provider', s.provider, 'batch_reference', s.batch_reference,
        'gross_allocated_amount', s.gross_allocated_amount,
        'fee_amount', s.fee_amount, 'expected_net_amount', s.expected_net_amount,
        'actual_received_amount', s.actual_received_amount,
        'variance', s.variance, 'reason', s.reason,
        'actor_id', s.actor_id, 'created_at', s.created_at,
        'items', coalesce((
          select jsonb_agg(jsonb_build_object(
            'collection_id', si.collection_id,
            'order_id', c.order_id,
            'allocated_amount', si.allocated_amount
          ) order by c.order_id)
          from own_business.customer_collection_settlement_items si
          join own_business.customer_collections c on c.id = si.collection_id
          where si.settlement_id = s.id
        ), '[]'::jsonb)
      ) order by s.created_at desc)
      from own_business.customer_collection_settlements s
    ), '[]'::jsonb)
  ) into v_result;
  return v_result;
end;
$$;

revoke all on function private.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
  private.admin_get_own_collection_settlements()
from public, anon, authenticated;
grant execute on function private.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
  private.admin_get_own_collection_settlements()
to authenticated;

create or replace function public.admin_record_own_collection_settlement(
  p_request_id uuid, p_settlement_type text, p_provider text,
  p_batch_reference text, p_fee_amount numeric, p_actual_received_amount numeric,
  p_reason text, p_items jsonb
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_record_own_collection_settlement(
  p_request_id, p_settlement_type, p_provider, p_batch_reference,
  p_fee_amount, p_actual_received_amount, p_reason, p_items
) $$;

create or replace function public.admin_get_own_collection_settlements()
returns jsonb language sql stable security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_collection_settlements() $$;

revoke all on function public.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
  public.admin_get_own_collection_settlements()
from public, anon;
grant execute on function public.admin_record_own_collection_settlement(uuid,text,text,text,numeric,numeric,text,jsonb),
  public.admin_get_own_collection_settlements()
to authenticated;
