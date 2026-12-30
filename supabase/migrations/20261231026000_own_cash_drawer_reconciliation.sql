-- Own Business cash drawer, channel-aware actual collection/refund records and daily close.

alter table own_business.customer_collections
  add column if not exists payment_channel text;
alter table own_business.customer_collections
  drop constraint if exists own_customer_collections_payment_channel_check;
alter table own_business.customer_collections
  add constraint own_customer_collections_payment_channel_check
  check (payment_channel is null or payment_channel in (
    'cash', 'cod_cash', 'bank', 'mobile_wallet', 'card', 'other'
  ));

alter table own_business.customer_collection_requests
  add column if not exists payment_channel text;
alter table own_business.customer_collection_requests
  drop constraint if exists own_customer_collection_requests_payment_channel_check;
alter table own_business.customer_collection_requests
  add constraint own_customer_collection_requests_payment_channel_check
  check (payment_channel is null or payment_channel in (
    'cash', 'cod_cash', 'bank', 'mobile_wallet', 'card', 'other'
  ));

alter table own_business.customer_refunds
  add column if not exists payment_channel text;
alter table own_business.customer_refunds
  drop constraint if exists own_customer_refunds_payment_channel_check;
alter table own_business.customer_refunds
  add constraint own_customer_refunds_payment_channel_check
  check (payment_channel is null or payment_channel in (
    'cash', 'cod_cash', 'bank', 'mobile_wallet', 'card', 'other'
  ));

create table if not exists own_business.cash_drawer_sessions (
  id uuid primary key default gen_random_uuid(),
  drawer_key text not null check (length(btrim(drawer_key)) between 1 and 60),
  business_date date not null,
  status text not null default 'open' check (status in ('open', 'closed')),
  opening_float numeric(14,2) not null check (opening_float >= 0),
  expected_cash numeric(14,2),
  counted_cash numeric(14,2),
  variance numeric(14,2),
  variance_reason text not null default '',
  unclassified_amount numeric(14,2) not null default 0,
  unclassified_count integer not null default 0,
  note text not null default '',
  opened_by uuid references auth.users(id) on delete set null,
  closed_by uuid references auth.users(id) on delete set null,
  opened_at timestamptz not null default now(),
  closed_at timestamptz,
  created_at timestamptz not null default now(),
  check (
    (status = 'open' and closed_at is null and closed_by is null
      and counted_cash is null and expected_cash is null and variance is null)
    or
    (status = 'closed' and closed_at is not null and closed_by is not null
      and counted_cash is not null and expected_cash is not null and variance is not null)
  )
);

create unique index if not exists own_cash_drawer_one_open_per_key_idx
  on own_business.cash_drawer_sessions(drawer_key) where status = 'open';
create index if not exists own_cash_drawer_sessions_date_idx
  on own_business.cash_drawer_sessions(business_date desc, opened_at desc);

create table if not exists own_business.cash_drawer_events (
  id uuid primary key default gen_random_uuid(),
  session_id uuid not null references own_business.cash_drawer_sessions(id) on delete restrict,
  event_type text not null check (event_type in ('drawer_opened', 'cash_in', 'cash_out', 'drawer_closed')),
  amount numeric(14,2) not null default 0 check (amount >= 0),
  source_collection_id uuid references own_business.customer_collections(id) on delete restrict,
  source_refund_id uuid references own_business.customer_refunds(id) on delete restrict,
  reason text not null default '',
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now()
);

alter table own_business.cash_drawer_sessions enable row level security;
alter table own_business.cash_drawer_events enable row level security;
revoke all on own_business.cash_drawer_sessions, own_business.cash_drawer_events
from public, anon, authenticated;

create or replace function private.prevent_own_cash_drawer_event_mutation()
returns trigger
language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  raise exception 'Own cash drawer events are immutable'
    using errcode = '55000';
end;
$$;

revoke all on function private.prevent_own_cash_drawer_event_mutation()
from public, anon, authenticated;
drop trigger if exists own_cash_drawer_events_immutable on own_business.cash_drawer_events;
create trigger own_cash_drawer_events_immutable
before update or delete on own_business.cash_drawer_events
for each row execute function private.prevent_own_cash_drawer_event_mutation();

create or replace function private.admin_record_own_customer_collection_v2(
  p_request_id uuid,
  p_order_id text,
  p_amount numeric,
  p_method text,
  p_payment_channel text,
  p_transaction_ref text default '',
  p_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_id uuid;
  v_method text := btrim(coalesce(p_method, ''));
  v_order_id text := btrim(coalesce(p_order_id, ''));
  v_channel text := lower(btrim(coalesce(p_payment_channel, '')));
  v_reference text := btrim(coalesce(p_transaction_ref, ''));
  v_note text := btrim(coalesce(p_note, ''));
  v_inserted integer;
  v_existing own_business.customer_collection_requests%rowtype;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null or v_order_id = '' then
    raise exception 'Collection request ID and Own order ID are required' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2)
     or char_length(v_method) not between 1 and 50
     or v_channel not in ('cash', 'cod_cash', 'bank', 'mobile_wallet', 'card', 'other')
     or char_length(v_reference) > 200 or char_length(v_note) > 2000 then
    raise exception 'Collection amount, method or channel is invalid' using errcode = '22023';
  end if;

  insert into own_business.customer_collection_requests(
    request_id, actor_id, order_id, amount, method, transaction_ref, note, payment_channel
  ) values (
    p_request_id, auth.uid(), v_order_id, p_amount, v_method, v_reference, v_note, v_channel
  ) on conflict (request_id) do nothing;
  get diagnostics v_inserted = row_count;

  if v_inserted = 0 then
    select * into v_existing from own_business.customer_collection_requests
    where request_id = p_request_id for update;
    if v_existing.actor_id <> auth.uid()
       or v_existing.order_id <> v_order_id
       or v_existing.amount <> p_amount
       or v_existing.method <> v_method
       or v_existing.transaction_ref <> v_reference
       or v_existing.note <> v_note
       or v_existing.payment_channel <> v_channel then
      raise exception 'Collection request ID was already used for a different receipt'
        using errcode = '22023';
    end if;
    if v_existing.collection_id is null then
      raise exception 'Collection request is incomplete; reconcile the Own ledger before retrying'
        using errcode = '40001';
    end if;
    return v_existing.collection_id;
  end if;

  perform 1 from own_business.orders o where o.id = v_order_id for update;
  if not found then
    raise exception 'Own Business order was not found' using errcode = 'P0002';
  end if;
  if not exists (
    select 1 from own_business.order_items oi
    join own_business.products p on p.id = oi.product_id
    where oi.order_id = v_order_id and oi.source_owner = 'own'
      and p.supplier_id = 'own' and p.supplier_product_id is null
      and oi.quantity_snapshot > 0
  ) or exists (
    select 1 from own_business.order_items oi
    left join own_business.products p on p.id = oi.product_id
    where oi.order_id = v_order_id
      and (oi.source_owner <> 'own' or oi.quantity_snapshot is null
        or oi.quantity_snapshot <= 0 or p.id is null
        or p.supplier_id <> 'own' or p.supplier_product_id is not null)
  ) then
    raise exception 'Only a complete canonical Own Business order can receive an Own collection'
      using errcode = 'P0002';
  end if;

  insert into own_business.customer_collections(
    order_id, amount, method, transaction_ref, note, recorded_by, payment_channel
  ) values (
    v_order_id, p_amount, v_method, v_reference, v_note, auth.uid(), v_channel
  ) returning id into v_id;

  update own_business.customer_collection_requests
  set collection_id = v_id
  where request_id = p_request_id;
  return v_id;
end;
$$;

create or replace function private.admin_record_own_customer_refund_v2(
  p_request_id uuid,
  p_order_id text,
  p_return_id uuid,
  p_collection_id uuid,
  p_amount numeric,
  p_method text,
  p_payment_channel text,
  p_transaction_ref text,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_existing own_business.customer_refunds%rowtype;
  v_collection own_business.customer_collections%rowtype;
  v_refunded numeric(14,2);
  v_method text := btrim(coalesce(p_method, ''));
  v_channel text := lower(btrim(coalesce(p_payment_channel, '')));
  v_reference text := btrim(coalesce(p_transaction_ref, ''));
  v_reason text := btrim(coalesce(p_reason, ''));
  v_refund_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null or p_return_id is null or p_collection_id is null
     or p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2)
     or char_length(v_method) not between 1 and 50
     or v_channel not in ('cash', 'cod_cash', 'bank', 'mobile_wallet', 'card', 'other')
     or char_length(v_reference) not between 1 and 200
     or char_length(v_reason) not between 1 and 2000 then
    raise exception 'Actual refund details are invalid' using errcode = '22023';
  end if;

  select * into v_existing from own_business.customer_refunds
  where request_id = p_request_id;
  if found then
    if v_existing.order_id <> p_order_id
       or v_existing.return_id <> p_return_id
       or v_existing.collection_id <> p_collection_id
       or v_existing.amount <> p_amount
       or v_existing.method <> v_method
       or v_existing.payment_channel <> v_channel
       or v_existing.transaction_ref <> v_reference
       or v_existing.reason <> v_reason then
      raise exception 'Refund request ID was reused with different details'
        using errcode = '23505';
    end if;
    return private.admin_get_own_order_refund_eligibility(p_order_id);
  end if;

  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  join own_business.order_shipments s on s.order_id = o.id
  where o.id = p_order_id and l.current_status = 'delivered'
    and s.status = 'delivered' and s.delivery_proof_reference <> ''
  for update of o, l, s;
  if not found then
    raise exception 'Refund can only be recorded for delivered Own orders with POD'
      using errcode = '22023';
  end if;

  if not exists (
    select 1 from own_business.customer_returns r
    join own_business.customer_return_items ri on ri.return_id = r.id
    join own_business.customer_return_qc qc on qc.return_item_id = ri.id
    where r.id = p_return_id and r.order_id = p_order_id and qc.accepted_quantity > 0
  ) or exists (
    select 1 from own_business.customer_return_items ri
    left join own_business.customer_return_qc qc on qc.return_item_id = ri.id
    where ri.return_id = p_return_id and qc.id is null
  ) then
    raise exception 'Refund requires a completed return QC with accepted quantity'
      using errcode = '23514';
  end if;

  select * into v_collection from own_business.customer_collections
  where id = p_collection_id and order_id = p_order_id for update;
  if not found then
    raise exception 'Actual Own customer collection was not found for this order'
      using errcode = 'P0002';
  end if;
  select coalesce(sum(rf.amount), 0) into v_refunded
  from own_business.customer_refunds rf where rf.collection_id = p_collection_id;
  if p_amount > (v_collection.amount - v_refunded) then
    raise exception 'Refund exceeds the unrefunded amount of this actual collection'
      using errcode = '23514';
  end if;

  insert into own_business.customer_refunds(
    request_id, order_id, return_id, collection_id, amount,
    method, transaction_ref, reason, recorded_by, payment_channel
  ) values (
    p_request_id, p_order_id, p_return_id, p_collection_id, p_amount,
    v_method, v_reference, v_reason, auth.uid(), v_channel
  ) returning id into v_refund_id;

  insert into own_business.customer_return_events(
    order_id, return_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, p_return_id, 'refund_recorded', auth.uid(), v_reason,
    jsonb_build_object(
      'refund_id', v_refund_id, 'collection_id', p_collection_id,
      'amount', p_amount, 'method', v_method, 'payment_channel', v_channel,
      'transaction_ref', v_reference
    )
  );
  return private.admin_get_own_order_refund_eligibility(p_order_id);
end;
$$;

create or replace function private.admin_get_own_cash_drawer(p_session_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_session own_business.cash_drawer_sessions%rowtype;
  v_until timestamptz;
  v_collected numeric(14,2) := 0;
  v_refunded numeric(14,2) := 0;
  v_movements numeric(14,2) := 0;
  v_unclassified numeric(14,2) := 0;
  v_unclassified_count integer := 0;
  v_expected numeric(14,2);
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  select * into v_session from own_business.cash_drawer_sessions
  where id = p_session_id;
  if not found then
    raise exception 'Cash drawer session not found' using errcode = 'P0002';
  end if;
  v_until := coalesce(v_session.closed_at, now());

  select coalesce(sum(c.amount), 0) into v_collected
  from own_business.customer_collections c
  where c.received_at > v_session.opened_at and c.received_at <= v_until
    and c.payment_channel in ('cash', 'cod_cash');

  select coalesce(sum(r.amount), 0) into v_refunded
  from own_business.customer_refunds r
  where r.processed_at > v_session.opened_at and r.processed_at <= v_until
    and r.payment_channel in ('cash', 'cod_cash');

  select coalesce(sum(case when e.event_type = 'cash_in' then e.amount
                           when e.event_type = 'cash_out' then -e.amount else 0 end), 0)
    into v_movements
  from own_business.cash_drawer_events e
  where e.session_id = p_session_id and e.created_at <= v_until;

  select coalesce(sum(c.amount), 0), count(*)::integer
    into v_unclassified, v_unclassified_count
  from own_business.customer_collections c
  where c.received_at > v_session.opened_at and c.received_at <= v_until
    and c.payment_channel is null;

  v_expected := coalesce(v_session.opening_float, 0) + v_collected - v_refunded + v_movements;
  if v_session.status = 'closed' then
    v_expected := v_session.expected_cash;
    v_unclassified := v_session.unclassified_amount;
    v_unclassified_count := v_session.unclassified_count;
  end if;

  return jsonb_build_object(
    'session_id', v_session.id,
    'drawer_key', v_session.drawer_key,
    'business_date', v_session.business_date,
    'status', v_session.status,
    'opening_float', v_session.opening_float,
    'cash_collections', v_collected,
    'cash_refunds', v_refunded,
    'manual_net_movements', v_movements,
    'expected_cash', v_expected,
    'counted_cash', v_session.counted_cash,
    'variance', v_session.variance,
    'variance_reason', v_session.variance_reason,
    'unclassified_collection_amount', v_unclassified,
    'unclassified_collection_count', v_unclassified_count,
    'note', v_session.note,
    'opened_at', v_session.opened_at,
    'closed_at', v_session.closed_at,
    'events', coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id', e.id, 'event_type', e.event_type,
        'amount', e.amount, 'reason', e.reason,
        'actor_id', e.actor_id, 'created_at', e.created_at
      ) order by e.created_at desc)
      from own_business.cash_drawer_events e where e.session_id = p_session_id
    ), '[]'::jsonb)
  );
end;
$$;

create or replace function private.admin_open_own_cash_drawer(
  p_drawer_key text,
  p_business_date date,
  p_opening_float numeric,
  p_note text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_session_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_drawer_key, '')), '') is null
     or char_length(p_drawer_key) > 60 or p_business_date is null
     or p_opening_float is null or p_opening_float < 0
     or p_opening_float <> round(p_opening_float, 2)
     or char_length(coalesce(p_note, '')) > 1000 then
    raise exception 'Cash drawer opening details are invalid' using errcode = '22023';
  end if;
  insert into own_business.cash_drawer_sessions(
    drawer_key, business_date, opening_float, note, opened_by
  ) values (
    btrim(p_drawer_key), p_business_date, p_opening_float,
    btrim(coalesce(p_note, '')), auth.uid()
  ) returning id into v_session_id;

  insert into own_business.cash_drawer_events(
    session_id, event_type, amount, reason, actor_id
  ) values (
    v_session_id, 'drawer_opened', p_opening_float,
    btrim(coalesce(p_note, '')), auth.uid()
  );
  return private.admin_get_own_cash_drawer(v_session_id);
end;
$$;

create or replace function private.admin_record_own_cash_movement(
  p_session_id uuid,
  p_event_type text,
  p_amount numeric,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_session own_business.cash_drawer_sessions%rowtype;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_session_id is null or p_event_type not in ('cash_in', 'cash_out')
     or p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2)
     or nullif(btrim(coalesce(p_reason, '')), '') is null
     or char_length(p_reason) > 1000 then
    raise exception 'Cash movement details are invalid' using errcode = '22023';
  end if;
  select * into v_session from own_business.cash_drawer_sessions
  where id = p_session_id for update;
  if not found or v_session.status <> 'open' then
    raise exception 'Cash movement requires an open drawer session'
      using errcode = '22023';
  end if;
  insert into own_business.cash_drawer_events(
    session_id, event_type, amount, reason, actor_id
  ) values (
    p_session_id, p_event_type, p_amount, btrim(p_reason), auth.uid()
  );
  return private.admin_get_own_cash_drawer(p_session_id);
end;
$$;

create or replace function private.admin_close_own_cash_drawer(
  p_session_id uuid,
  p_counted_cash numeric,
  p_variance_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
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
  v_reason text := btrim(coalesce(p_variance_reason, ''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_session_id is null or p_counted_cash is null or p_counted_cash < 0
     or p_counted_cash <> round(p_counted_cash, 2)
     or char_length(v_reason) > 1000 then
    raise exception 'Cash close count is invalid' using errcode = '22023';
  end if;
  select * into v_session from own_business.cash_drawer_sessions
  where id = p_session_id for update;
  if not found or v_session.status <> 'open' then
    raise exception 'Cash drawer session is not open'
      using errcode = '22023';
  end if;

  select coalesce(sum(c.amount), 0) into v_collected
  from own_business.customer_collections c
  where c.received_at > v_session.opened_at and c.received_at <= now()
    and c.payment_channel in ('cash', 'cod_cash');
  select coalesce(sum(r.amount), 0) into v_refunded
  from own_business.customer_refunds r
  where r.processed_at > v_session.opened_at and r.processed_at <= now()
    and r.payment_channel in ('cash', 'cod_cash');
  select coalesce(sum(case when e.event_type = 'cash_in' then e.amount
                           when e.event_type = 'cash_out' then -e.amount else 0 end), 0)
    into v_movements
  from own_business.cash_drawer_events e
  where e.session_id = p_session_id;
  select coalesce(sum(c.amount), 0), count(*)::integer
    into v_unclassified, v_unclassified_count
  from own_business.customer_collections c
  where c.received_at > v_session.opened_at and c.received_at <= now()
    and c.payment_channel is null;

  v_expected := v_session.opening_float + v_collected - v_refunded + v_movements;
  v_variance := p_counted_cash - v_expected;
  if v_variance <> 0 and v_reason = '' then
    raise exception 'Cash variance reason is required'
      using errcode = '22023';
  end if;

  update own_business.cash_drawer_sessions
  set status = 'closed',
      expected_cash = v_expected,
      counted_cash = p_counted_cash,
      variance = v_variance,
      variance_reason = v_reason,
      unclassified_amount = v_unclassified,
      unclassified_count = v_unclassified_count,
      closed_by = auth.uid(),
      closed_at = now()
  where id = p_session_id;

  insert into own_business.cash_drawer_events(
    session_id, event_type, amount, reason, actor_id
  ) values (
    p_session_id, 'drawer_closed', p_counted_cash,
    case when v_reason = '' then 'Cash drawer closed with zero variance'
         else v_reason end,
    auth.uid()
  );
  return private.admin_get_own_cash_drawer(p_session_id);
end;
$$;

revoke all on function private.admin_record_own_customer_collection_v2(
  uuid,text,numeric,text,text,text,text
), private.admin_record_own_customer_refund_v2(
  uuid,text,uuid,uuid,numeric,text,text,text,text
), private.admin_get_own_cash_drawer(uuid),
  private.admin_open_own_cash_drawer(text,date,numeric,text),
  private.admin_record_own_cash_movement(uuid,text,numeric,text),
  private.admin_close_own_cash_drawer(uuid,numeric,text)
from public, anon, authenticated;
grant execute on function private.admin_record_own_customer_collection_v2(
  uuid,text,numeric,text,text,text,text
), private.admin_record_own_customer_refund_v2(
  uuid,text,uuid,uuid,numeric,text,text,text,text
), private.admin_get_own_cash_drawer(uuid),
  private.admin_open_own_cash_drawer(text,date,numeric,text),
  private.admin_record_own_cash_movement(uuid,text,numeric,text),
  private.admin_close_own_cash_drawer(uuid,numeric,text)
to authenticated;

create or replace function public.admin_record_own_customer_collection_v2(
  p_request_id uuid, p_order_id text, p_amount numeric, p_method text,
  p_payment_channel text, p_transaction_ref text default '', p_note text default ''
)
returns uuid language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_record_own_customer_collection_v2(
  p_request_id, p_order_id, p_amount, p_method, p_payment_channel, p_transaction_ref, p_note
) $$;

create or replace function public.admin_record_own_customer_refund_v2(
  p_request_id uuid, p_order_id text, p_return_id uuid, p_collection_id uuid,
  p_amount numeric, p_method text, p_payment_channel text,
  p_transaction_ref text, p_reason text
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_record_own_customer_refund_v2(
  p_request_id, p_order_id, p_return_id, p_collection_id, p_amount,
  p_method, p_payment_channel, p_transaction_ref, p_reason
) $$;

create or replace function public.admin_get_own_cash_drawer(p_session_id uuid)
returns jsonb language sql stable security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_cash_drawer(p_session_id) $$;

create or replace function public.admin_open_own_cash_drawer(
  p_drawer_key text, p_business_date date, p_opening_float numeric, p_note text default ''
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_open_own_cash_drawer(
  p_drawer_key, p_business_date, p_opening_float, p_note
) $$;

create or replace function public.admin_record_own_cash_movement(
  p_session_id uuid, p_event_type text, p_amount numeric, p_reason text
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_record_own_cash_movement(
  p_session_id, p_event_type, p_amount, p_reason
) $$;

create or replace function public.admin_close_own_cash_drawer(
  p_session_id uuid, p_counted_cash numeric, p_variance_reason text default ''
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_close_own_cash_drawer(
  p_session_id, p_counted_cash, p_variance_reason
) $$;

revoke all on function public.admin_record_own_customer_collection_v2(
  uuid,text,numeric,text,text,text,text
), public.admin_record_own_customer_refund_v2(
  uuid,text,uuid,uuid,numeric,text,text,text,text
), public.admin_get_own_cash_drawer(uuid),
  public.admin_open_own_cash_drawer(text,date,numeric,text),
  public.admin_record_own_cash_movement(uuid,text,numeric,text),
  public.admin_close_own_cash_drawer(uuid,numeric,text)
from public, anon;
grant execute on function public.admin_record_own_customer_collection_v2(
  uuid,text,numeric,text,text,text,text
), public.admin_record_own_customer_refund_v2(
  uuid,text,uuid,uuid,numeric,text,text,text,text
), public.admin_get_own_cash_drawer(uuid),
  public.admin_open_own_cash_drawer(text,date,numeric,text),
  public.admin_record_own_cash_movement(uuid,text,numeric,text),
  public.admin_close_own_cash_drawer(uuid,numeric,text)
to authenticated;

comment on table own_business.cash_drawer_sessions is
'Own Business physical cash drawer opening/closing snapshots. Bank/mobile/card receipts are excluded.';
comment on table own_business.cash_drawer_events is
'Append-only Own cash drawer open, manual cash movement and close events.';
