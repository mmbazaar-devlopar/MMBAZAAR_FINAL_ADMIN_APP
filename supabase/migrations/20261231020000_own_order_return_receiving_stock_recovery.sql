-- Own Business return-to-origin receiving and consumed-stock recovery.
-- Only QC-accepted quantities are added back to Own on-hand stock.

create table if not exists own_business.order_stock_consumption_links (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  reservation_id uuid not null unique references own_business.order_stock_reservations(id) on delete restrict,
  order_item_id uuid not null references own_business.order_items(id) on delete restrict,
  product_id text not null references own_business.products(id) on delete restrict,
  inventory_adjustment_id uuid not null references own_business.inventory_adjustments(id) on delete restrict,
  consumed_quantity integer not null check (consumed_quantity > 0),
  recovered_quantity integer not null default 0 check (
    recovered_quantity >= 0 and recovered_quantity <= consumed_quantity
  ),
  unit_cost_snapshot numeric(12,2) not null default 0 check (unit_cost_snapshot >= 0),
  created_at timestamptz not null default now()
);

create index if not exists own_order_stock_consumption_links_order_idx
  on own_business.order_stock_consumption_links(order_id, product_id);

create table if not exists own_business.order_stock_recovery_receipts (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  source text not null check (source in ('pre_dispatch_recovery', 'return_to_origin')),
  idempotency_key uuid not null,
  request_fingerprint text not null check (length(request_fingerprint) = 32),
  reason text not null check (length(btrim(reason)) between 1 and 2000),
  evidence_reference text not null default '',
  created_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  unique(created_by, idempotency_key)
);

create table if not exists own_business.order_stock_recovery_items (
  id uuid primary key default gen_random_uuid(),
  receipt_id uuid not null references own_business.order_stock_recovery_receipts(id) on delete restrict,
  consumption_link_id uuid not null references own_business.order_stock_consumption_links(id) on delete restrict,
  product_id text not null references own_business.products(id) on delete restrict,
  outstanding_before integer not null check (outstanding_before >= 0),
  received_quantity integer not null check (received_quantity >= 0),
  accepted_quantity integer not null check (accepted_quantity >= 0),
  rejected_quantity integer not null check (rejected_quantity >= 0),
  condition text not null check (condition in ('good', 'damaged', 'missing', 'incomplete', 'other')),
  note text not null default '',
  inventory_adjustment_id uuid references own_business.inventory_adjustments(id) on delete restrict,
  qc_by uuid references auth.users(id) on delete set null,
  qc_at timestamptz not null default now(),
  check (accepted_quantity + rejected_quantity = received_quantity),
  check (received_quantity <= outstanding_before),
  check (accepted_quantity = 0 or condition = 'good'),
  unique(receipt_id, consumption_link_id)
);

create table if not exists own_business.order_stock_recovery_events (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  receipt_id uuid not null references own_business.order_stock_recovery_receipts(id) on delete restrict,
  event_type text not null check (event_type = 'stock_recovery_received'),
  actor_id uuid references auth.users(id) on delete set null,
  reason text not null,
  payload jsonb not null default '{}'::jsonb check (jsonb_typeof(payload) = 'object'),
  created_at timestamptz not null default now()
);

create index if not exists own_order_stock_recovery_events_order_idx
  on own_business.order_stock_recovery_events(order_id, created_at desc);

alter table own_business.order_stock_consumption_links enable row level security;
alter table own_business.order_stock_recovery_receipts enable row level security;
alter table own_business.order_stock_recovery_items enable row level security;
alter table own_business.order_stock_recovery_events enable row level security;
revoke all on own_business.order_stock_consumption_links,
  own_business.order_stock_recovery_receipts,
  own_business.order_stock_recovery_items,
  own_business.order_stock_recovery_events
from public, anon, authenticated;

create or replace function private.capture_own_order_stock_consumption_link()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_order_id text;
  v_reservation record;
begin
  if new.quantity_delta >= 0
     or new.reason not like 'Own order stock consumed: %' then
    return new;
  end if;
  v_order_id := substring(new.reason from length('Own order stock consumed: ') + 1);
  if nullif(btrim(v_order_id), '') is null then
    return new;
  end if;

  for v_reservation in
    select r.id, r.order_id, r.product_id, r.order_item_id, r.quantity
    from own_business.order_stock_reservations r
    where r.order_id = v_order_id
      and r.product_id = new.product_id
      and r.status = 'active'
    order by r.id
  loop
    insert into own_business.order_stock_consumption_links(
      order_id, reservation_id, order_item_id, product_id,
      inventory_adjustment_id, consumed_quantity, unit_cost_snapshot
    ) values (
      v_reservation.order_id, v_reservation.id, v_reservation.order_item_id,
      v_reservation.product_id, new.id, v_reservation.quantity,
      new.unit_cost_snapshot
    )
    on conflict (reservation_id) do nothing;
  end loop;
  return new;
end;
$$;

revoke all on function private.capture_own_order_stock_consumption_link()
from public, anon, authenticated;
drop trigger if exists own_order_stock_consumption_link_capture
  on own_business.inventory_adjustments;
create trigger own_order_stock_consumption_link_capture
after insert on own_business.inventory_adjustments
for each row execute function private.capture_own_order_stock_consumption_link();

-- Backfill traceability for existing consumption adjustments created before this migration.
insert into own_business.order_stock_consumption_links(
  order_id, reservation_id, order_item_id, product_id,
  inventory_adjustment_id, consumed_quantity, unit_cost_snapshot
)
select
  r.order_id, r.id, r.order_item_id, r.product_id,
  a.id, r.quantity, a.unit_cost_snapshot
from own_business.order_stock_reservations r
join own_business.inventory_adjustments a
  on a.product_id = r.product_id
 and a.quantity_delta < 0
 and a.reason = 'Own order stock consumed: ' || r.order_id
where r.status = 'consumed'
on conflict (reservation_id) do nothing;

create or replace function private.prevent_own_stock_recovery_mutation()
returns trigger
language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  raise exception 'Own stock recovery receipts and QC decisions are immutable'
    using errcode = '55000';
end;
$$;

revoke all on function private.prevent_own_stock_recovery_mutation()
from public, anon, authenticated;
drop trigger if exists own_stock_recovery_receipts_immutable
  on own_business.order_stock_recovery_receipts;
create trigger own_stock_recovery_receipts_immutable
before update or delete on own_business.order_stock_recovery_receipts
for each row execute function private.prevent_own_stock_recovery_mutation();
drop trigger if exists own_stock_recovery_items_immutable
  on own_business.order_stock_recovery_items;
create trigger own_stock_recovery_items_immutable
before update or delete on own_business.order_stock_recovery_items
for each row execute function private.prevent_own_stock_recovery_mutation();
drop trigger if exists own_stock_recovery_events_immutable
  on own_business.order_stock_recovery_events;
create trigger own_stock_recovery_events_immutable
before update or delete on own_business.order_stock_recovery_events
for each row execute function private.prevent_own_stock_recovery_mutation();

create or replace function private.admin_get_own_order_stock_recovery(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() or not private.can_manage_products() then
    raise exception 'Order and product management permissions required'
      using errcode = '42501';
  end if;
  if not exists (select 1 from own_business.orders where id = p_order_id) then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select jsonb_build_object(
    'order_id', p_order_id,
    'consumptions', coalesce((
      select jsonb_agg(jsonb_build_object(
        'consumption_link_id', l.id,
        'reservation_id', l.reservation_id,
        'order_item_id', l.order_item_id,
        'product_id', l.product_id,
        'product_title', oi.product_title_snapshot,
        'consumed_quantity', l.consumed_quantity,
        'recovered_quantity', l.recovered_quantity,
        'outstanding_quantity', l.consumed_quantity - l.recovered_quantity,
        'unit_cost_snapshot', l.unit_cost_snapshot
      ) order by oi.item_index)
      from own_business.order_stock_consumption_links l
      join own_business.order_items oi on oi.id = l.order_item_id
      where l.order_id = p_order_id
    ), '[]'::jsonb),
    'receipts', coalesce((
      select jsonb_agg(jsonb_build_object(
        'receipt_id', r.id,
        'source', r.source,
        'reason', r.reason,
        'evidence_reference', r.evidence_reference,
        'created_by', r.created_by,
        'created_at', r.created_at,
        'items', coalesce((
          select jsonb_agg(jsonb_build_object(
            'product_id', ri.product_id,
            'consumption_link_id', ri.consumption_link_id,
            'outstanding_before', ri.outstanding_before,
            'received_quantity', ri.received_quantity,
            'accepted_quantity', ri.accepted_quantity,
            'rejected_quantity', ri.rejected_quantity,
            'condition', ri.condition,
            'note', ri.note,
            'inventory_adjustment_id', ri.inventory_adjustment_id,
            'qc_at', ri.qc_at
          ) order by ri.product_id)
          from own_business.order_stock_recovery_items ri
          where ri.receipt_id = r.id
        ), '[]'::jsonb)
      ) order by r.created_at desc)
      from own_business.order_stock_recovery_receipts r
      where r.order_id = p_order_id
    ), '[]'::jsonb)
  ) into v_result;
  return v_result;
end;
$$;

create or replace function private.admin_receive_own_order_stock_recovery(
  p_order_id text,
  p_idempotency_key uuid,
  p_source text,
  p_reason text,
  p_evidence_reference text,
  p_items jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_actor uuid := auth.uid();
  v_reason text := btrim(coalesce(p_reason, ''));
  v_source text := lower(btrim(coalesce(p_source, '')));
  v_evidence text := btrim(coalesce(p_evidence_reference, ''));
  v_items jsonb;
  v_fingerprint text;
  v_existing own_business.order_stock_recovery_receipts%rowtype;
  v_receipt_id uuid;
  v_item record;
  v_link own_business.order_stock_consumption_links%rowtype;
  v_stock integer;
  v_after integer;
  v_adjustment_id uuid;
  v_received integer := 0;
  v_accepted integer := 0;
  v_rejected integer := 0;
begin
  if v_actor is null or not private.can_manage_orders() or not private.can_manage_products() then
    raise exception 'Order and product management permissions required'
      using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null
     or p_idempotency_key is null
     or v_source not in ('pre_dispatch_recovery', 'return_to_origin')
     or v_reason = '' or char_length(v_reason) > 2000
     or char_length(v_evidence) > 500
     or p_items is null or jsonb_typeof(p_items) <> 'array'
     or jsonb_array_length(p_items) not between 1 and 100 then
    raise exception 'Invalid Own stock recovery request' using errcode = '22023';
  end if;
  if v_source = 'return_to_origin' and v_evidence = '' then
    raise exception 'Return-to-origin receiving requires an evidence reference'
      using errcode = '22023';
  end if;
  if exists (
    select 1 from jsonb_array_elements(p_items) item
    where jsonb_typeof(item) <> 'object'
       or nullif(btrim(item->>'consumption_link_id'), '') is null
       or coalesce(item->>'received_quantity', '') !~ '^[0-9]{1,9}$'
       or coalesce(item->>'accepted_quantity', '') !~ '^[0-9]{1,9}$'
       or coalesce(item->>'condition', '') not in ('good', 'damaged', 'missing', 'incomplete', 'other')
       or char_length(coalesce(item->>'note', '')) > 1000
  ) then
    raise exception 'Recovery line quantities or condition are invalid'
      using errcode = '22023';
  end if;
  if (select count(*) from jsonb_array_elements(p_items))
     <> (select count(distinct item->>'consumption_link_id') from jsonb_array_elements(p_items) item) then
    raise exception 'Duplicate recovery line is not allowed' using errcode = '22023';
  end if;

  select jsonb_agg(jsonb_build_object(
    'consumption_link_id', btrim(item->>'consumption_link_id'),
    'received_quantity', (item->>'received_quantity')::integer,
    'accepted_quantity', (item->>'accepted_quantity')::integer,
    'condition', item->>'condition',
    'note', btrim(coalesce(item->>'note', ''))
  ) order by item->>'consumption_link_id')
  into v_items
  from jsonb_array_elements(p_items) item;

  v_fingerprint := md5(jsonb_build_object(
    'order_id', p_order_id,
    'source', v_source,
    'reason', v_reason,
    'evidence_reference', v_evidence,
    'items', v_items
  )::text);

  perform 1 from own_business.orders o where o.id = p_order_id for update;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select * into v_existing
  from own_business.order_stock_recovery_receipts
  where created_by = v_actor and idempotency_key = p_idempotency_key;
  if found then
    if v_existing.request_fingerprint <> v_fingerprint then
      raise exception 'Recovery idempotency key was reused with different details'
        using errcode = '23505';
    end if;
    return private.admin_get_own_order_stock_recovery(p_order_id);
  end if;

  if v_source = 'return_to_origin' then
    if not exists (
      select 1 from own_business.order_shipments s
      where s.order_id = p_order_id and s.status = 'returned_to_origin'
    ) then
      raise exception 'Return-to-origin receiving requires a shipment marked returned_to_origin'
        using errcode = '22023';
    end if;
  else
    if exists (
      select 1 from own_business.order_shipments s
      where s.order_id = p_order_id and s.status in ('dispatched', 'delivered', 'returned_to_origin')
    ) then
      raise exception 'Pre-dispatch recovery is not available after shipment dispatch'
        using errcode = '22023';
    end if;
  end if;

  insert into own_business.order_stock_recovery_receipts(
    order_id, source, idempotency_key, request_fingerprint,
    reason, evidence_reference, created_by
  ) values (
    p_order_id, v_source, p_idempotency_key, v_fingerprint,
    v_reason, v_evidence, v_actor
  ) returning id into v_receipt_id;

  for v_item in
    select (item->>'consumption_link_id')::uuid as consumption_link_id,
           (item->>'received_quantity')::integer as received_quantity,
           (item->>'accepted_quantity')::integer as accepted_quantity,
           item->>'condition' as condition,
           btrim(coalesce(item->>'note', '')) as note
    from jsonb_array_elements(v_items) item
    order by item->>'consumption_link_id'
  loop
    select * into v_link
    from own_business.order_stock_consumption_links l
    where l.id = v_item.consumption_link_id and l.order_id = p_order_id
    for update;
    if not found then
      raise exception 'Consumed stock reference does not belong to this Own order'
        using errcode = 'P0002';
    end if;
    if v_item.received_quantity > (v_link.consumed_quantity - v_link.recovered_quantity)
       or v_item.accepted_quantity > v_item.received_quantity
       or (v_item.accepted_quantity > 0 and v_item.condition <> 'good')
       or (v_item.accepted_quantity = 0 and v_item.condition = 'good') then
      raise exception 'Received/accepted quantities or QC condition are inconsistent'
        using errcode = '22023';
    end if;

    insert into own_business.order_stock_recovery_items(
      receipt_id, consumption_link_id, product_id, outstanding_before,
      received_quantity, accepted_quantity, rejected_quantity,
      condition, note, qc_by
    ) values (
      v_receipt_id, v_link.id, v_link.product_id,
      v_link.consumed_quantity - v_link.recovered_quantity,
      v_item.received_quantity, v_item.accepted_quantity,
      v_item.received_quantity - v_item.accepted_quantity,
      v_item.condition, v_item.note, v_actor
    );

    if v_item.accepted_quantity > 0 then
      select coalesce(p.stock, 0) into v_stock
      from own_business.products p where p.id = v_link.product_id for update;
      if not found then
        raise exception 'Own Business product for recovery was not found'
          using errcode = 'P0002';
      end if;
      v_after := v_stock + v_item.accepted_quantity;
      update own_business.products
      set stock = v_after, updated_at = now()
      where id = v_link.product_id;

      insert into own_business.inventory_adjustments(
        product_id, quantity_delta, unit_cost_snapshot,
        stock_before, stock_after, reason, created_by
      ) values (
        v_link.product_id, v_item.accepted_quantity,
        v_link.unit_cost_snapshot, v_stock, v_after,
        'Own order stock recovery receipt: ' || v_receipt_id, v_actor
      ) returning id into v_adjustment_id;

      update own_business.order_stock_recovery_items
      set inventory_adjustment_id = v_adjustment_id
      where receipt_id = v_receipt_id and consumption_link_id = v_link.id;

      update own_business.order_stock_consumption_links
      set recovered_quantity = recovered_quantity + v_item.accepted_quantity
      where id = v_link.id;
    end if;

    v_received := v_received + v_item.received_quantity;
    v_accepted := v_accepted + v_item.accepted_quantity;
    v_rejected := v_rejected + (v_item.received_quantity - v_item.accepted_quantity);
  end loop;

  insert into own_business.order_stock_recovery_events(
    order_id, receipt_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, v_receipt_id, 'stock_recovery_received', v_actor, v_reason,
    jsonb_build_object(
      'source', v_source, 'received_quantity', v_received,
      'accepted_quantity', v_accepted, 'rejected_quantity', v_rejected,
      'line_count', jsonb_array_length(v_items)
    )
  );

  return private.admin_get_own_order_stock_recovery(p_order_id);
end;
$$;

revoke all on function private.admin_get_own_order_stock_recovery(text),
  private.admin_receive_own_order_stock_recovery(text,uuid,text,text,text,jsonb)
from public, anon, authenticated;
grant execute on function private.admin_get_own_order_stock_recovery(text),
  private.admin_receive_own_order_stock_recovery(text,uuid,text,text,text,jsonb)
to authenticated;

create or replace function public.admin_get_own_order_stock_recovery(p_order_id text)
returns jsonb language sql stable security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_order_stock_recovery(p_order_id) $$;

create or replace function public.admin_receive_own_order_stock_recovery(
  p_order_id text, p_idempotency_key uuid, p_source text,
  p_reason text, p_evidence_reference text, p_items jsonb
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_receive_own_order_stock_recovery(
  p_order_id, p_idempotency_key, p_source, p_reason, p_evidence_reference, p_items
) $$;

revoke all on function public.admin_get_own_order_stock_recovery(text),
  public.admin_receive_own_order_stock_recovery(text,uuid,text,text,text,jsonb)
from public, anon;
grant execute on function public.admin_get_own_order_stock_recovery(text),
  public.admin_receive_own_order_stock_recovery(text,uuid,text,text,text,jsonb)
to authenticated;

-- Cancellation is allowed after consumed quantities have been physically received
-- and QC-accepted back into Own stock. Any outstanding consumed quantity still blocks it.
create or replace function private.admin_cancel_own_order(
  p_order_id text,
  p_expected_status text,
  p_expected_version bigint,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_reason text := btrim(coalesce(p_reason, ''));
  v_expected_status text := lower(btrim(coalesce(p_expected_status, '')));
  v_existing own_business.order_cancellation_events%rowtype;
  v_released integer := 0;
  v_expired integer := 0;
  v_cancellation_id uuid;
  v_transition jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null
     or p_expected_version is null or p_expected_version < 0
     or v_reason = '' or char_length(v_reason) > 2000 then
    raise exception 'Invalid Own order cancellation request' using errcode = '22023';
  end if;
  if v_expected_status not in ('pending', 'confirmed', 'processing', 'packed') then
    raise exception 'Only pre-dispatch Own orders can be cancelled'
      using errcode = '22023';
  end if;

  perform 1 from own_business.orders o where o.id = p_order_id for update;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select * into v_existing
  from own_business.order_cancellation_events
  where order_id = p_order_id;
  if found then
    return jsonb_build_object(
      'order_id', p_order_id,
      'status', 'cancelled',
      'idempotent_replay', true,
      'cancellation', private.admin_get_own_order_cancellation(p_order_id),
      'lifecycle', private.admin_get_own_order_lifecycle(p_order_id)
    );
  end if;

  if exists (
    select 1 from own_business.order_shipments s
    where s.order_id = p_order_id and s.status in ('dispatched', 'delivered', 'returned_to_origin')
  ) then
    raise exception 'Shipment has left the pre-dispatch cancellation boundary'
      using errcode = '22023';
  end if;

  if exists (
    select 1
    from own_business.order_stock_reservations r
    left join own_business.order_stock_consumption_links l on l.reservation_id = r.id
    where r.order_id = p_order_id and r.status = 'consumed'
      and (l.id is null or l.recovered_quantity < l.consumed_quantity)
  ) then
    raise exception 'Consumed stock must be received and QC-accepted before cancellation'
      using errcode = '23514';
  end if;

  with changed as (
    update own_business.order_stock_reservations
    set status = 'expired', updated_at = now()
    where order_id = p_order_id and status = 'active' and expires_at <= now()
    returning id, quantity
  )
  insert into own_business.order_stock_reservation_events(
    reservation_id, order_id, event_type, quantity, actor_id, reason
  )
  select id, p_order_id, 'expired', quantity, auth.uid(),
         'Expired during Own order cancellation'
  from changed;
  get diagnostics v_expired = row_count;

  with changed as (
    update own_business.order_stock_reservations
    set status = 'released',
        released_by = auth.uid(),
        release_reason = v_reason,
        updated_at = now()
    where order_id = p_order_id and status = 'active' and expires_at > now()
    returning id, quantity
  )
  insert into own_business.order_stock_reservation_events(
    reservation_id, order_id, event_type, quantity, actor_id, reason
  )
  select id, p_order_id, 'released', quantity, auth.uid(), v_reason
  from changed;
  get diagnostics v_released = row_count;

  insert into own_business.order_cancellation_events(
    order_id, from_status, reason, released_reservation_count,
    expired_reservation_count, actor_id
  ) values (
    p_order_id, v_expected_status, v_reason, v_released, v_expired, auth.uid()
  ) returning id into v_cancellation_id;

  update own_business.order_fulfilment_sessions
  set phase = 'cancelled', version = version + 1,
      updated_by = auth.uid(), updated_at = now()
  where order_id = p_order_id and phase <> 'cancelled';

  insert into own_business.order_fulfilment_events(
    order_id, event_type, actor_id, reason, payload
  )
  select p_order_id, 'order_cancelled', auth.uid(), v_reason,
         jsonb_build_object('cancellation_event_id', v_cancellation_id)
  where exists (
    select 1 from own_business.order_fulfilment_sessions s
    where s.order_id = p_order_id
  );

  v_transition := private.admin_transition_own_order_status(
    p_order_id, v_expected_status, p_expected_version, 'cancelled', v_reason
  );

  return jsonb_build_object(
    'order_id', p_order_id,
    'status', 'cancelled',
    'idempotent_replay', false,
    'released_reservation_count', v_released,
    'expired_reservation_count', v_expired,
    'cancellation', private.admin_get_own_order_cancellation(p_order_id),
    'lifecycle', v_transition
  );
end;
$$;

revoke all on function private.admin_cancel_own_order(text,text,bigint,text)
from public, anon, authenticated;
grant execute on function private.admin_cancel_own_order(text,text,bigint,text)
to authenticated;

comment on table own_business.order_stock_consumption_links is
'Links Own consumed reservations to their negative inventory adjustments for controlled recovery.';
comment on table own_business.order_stock_recovery_receipts is
'Immutable Own stock receiving/QC receipts; only accepted quantities create positive stock adjustments.';
