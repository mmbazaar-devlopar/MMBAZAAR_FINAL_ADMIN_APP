-- Own Business order stock reservation lifecycle.
-- Reservations are isolated from Supplier and Reseller stock and ledger records.
create table if not exists own_business.order_stock_reservations (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  order_item_id uuid not null references own_business.order_items(id) on delete restrict,
  product_id text not null references own_business.products(id) on delete restrict,
  quantity integer not null check (quantity > 0),
  status text not null default 'active'
    check (status in ('active', 'released', 'consumed', 'expired')),
  expires_at timestamptz not null,
  created_by uuid references auth.users(id) on delete set null,
  released_by uuid references auth.users(id) on delete set null,
  release_reason text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create unique index if not exists own_order_stock_reservation_active_item_uidx
  on own_business.order_stock_reservations(order_item_id)
  where status = 'active';

create index if not exists own_order_stock_reservations_product_active_idx
  on own_business.order_stock_reservations(product_id, expires_at)
  where status = 'active';

create index if not exists own_order_stock_reservations_order_idx
  on own_business.order_stock_reservations(order_id, created_at desc);

create table if not exists own_business.order_stock_reservation_events (
  id uuid primary key default gen_random_uuid(),
  reservation_id uuid not null references own_business.order_stock_reservations(id) on delete restrict,
  order_id text not null references own_business.orders(id) on delete restrict,
  event_type text not null check (event_type in ('reserved', 'released', 'expired', 'consumed')),
  quantity integer not null check (quantity > 0),
  actor_id uuid references auth.users(id) on delete set null,
  reason text not null default '',
  created_at timestamptz not null default now()
);

create index if not exists own_order_stock_reservation_events_order_idx
  on own_business.order_stock_reservation_events(order_id, created_at desc, id);

alter table own_business.order_stock_reservations enable row level security;
alter table own_business.order_stock_reservation_events enable row level security;
revoke all on own_business.order_stock_reservations,
  own_business.order_stock_reservation_events from public, anon, authenticated;

create or replace function private.admin_reserve_own_order_stock(
  p_order_id text,
  p_ttl_minutes integer default 30
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_item record;
  v_order_exists boolean;
  v_reserved_count integer := 0;
  v_expires_at timestamptz;
  v_reservation_id uuid;
  v_available integer;
  v_active jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null
     or p_ttl_minutes is null or p_ttl_minutes not between 5 and 1440 then
    raise exception 'Invalid order reservation request' using errcode = '22023';
  end if;

  perform 1 from own_business.orders where id = p_order_id for update;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  update own_business.order_stock_reservations
     set status = 'expired', updated_at = now()
   where order_id = p_order_id and status = 'active' and expires_at <= now();

  insert into own_business.order_stock_reservation_events(
    reservation_id, order_id, event_type, quantity, actor_id, reason
  )
  select r.id, r.order_id, 'expired', r.quantity, auth.uid(), 'Reservation TTL elapsed'
    from own_business.order_stock_reservations r
   where r.order_id = p_order_id and r.status = 'expired'
     and not exists (
       select 1 from own_business.order_stock_reservation_events e
        where e.reservation_id = r.id and e.event_type = 'expired'
     );

  select coalesce(jsonb_agg(jsonb_build_object(
    'reservation_id', r.id, 'order_item_id', r.order_item_id,
    'product_id', r.product_id, 'quantity', r.quantity,
    'expires_at', r.expires_at
  ) order by r.order_item_id), '[]'::jsonb)
    into v_active
    from own_business.order_stock_reservations r
   where r.order_id = p_order_id and r.status = 'active' and r.expires_at > now();

  if jsonb_array_length(v_active) > 0 then
    return jsonb_build_object(
      'order_id', p_order_id, 'status', 'already_reserved',
      'reservations', v_active
    );
  end if;

  if not exists (
    select 1 from own_business.order_items oi
     where oi.order_id = p_order_id
  ) or exists (
    select 1 from own_business.order_items oi
     where oi.order_id = p_order_id
       and (oi.source_owner <> 'own' or oi.quantity_snapshot is null or oi.quantity_snapshot <= 0)
  ) then
    raise exception 'Only complete Own orders with positive item quantities can reserve stock'
      using errcode = '22023';
  end if;

  -- Lock product rows in stable ID order so concurrent orders cannot oversell.
  for v_item in
    select oi.product_id, sum(oi.quantity_snapshot)::integer as quantity
      from own_business.order_items oi
     where oi.order_id = p_order_id
     group by oi.product_id
     order by oi.product_id
  loop
    select coalesce(p.stock, 0) - coalesce((
      select sum(r.quantity)
        from own_business.order_stock_reservations r
       where r.product_id = v_item.product_id
         and r.status = 'active' and r.expires_at > now()
    ), 0)::integer
      into v_available
      from own_business.products p
     where p.id = v_item.product_id
     for update;

    if not found then
      raise exception 'Own Business product not found for order item'
        using errcode = 'P0002';
    end if;
    if v_available < v_item.quantity then
      raise exception 'Insufficient available stock for product %', v_item.product_id
        using errcode = '22023';
    end if;
  end loop;

  v_expires_at := now() + make_interval(mins => p_ttl_minutes);
  for v_item in
    select oi.id as order_item_id, oi.product_id, oi.quantity_snapshot as quantity
      from own_business.order_items oi
     where oi.order_id = p_order_id
     order by oi.product_id, oi.item_index
  loop
    insert into own_business.order_stock_reservations(
      order_id, order_item_id, product_id, quantity, expires_at, created_by
    ) values (
      p_order_id, v_item.order_item_id, v_item.product_id,
      v_item.quantity, v_expires_at, auth.uid()
    ) returning id into v_reservation_id;

    insert into own_business.order_stock_reservation_events(
      reservation_id, order_id, event_type, quantity, actor_id, reason
    ) values (
      v_reservation_id, p_order_id, 'reserved', v_item.quantity,
      auth.uid(), 'Own Business order stock reservation'
    );
    v_reserved_count := v_reserved_count + 1;
  end loop;

  select coalesce(jsonb_agg(jsonb_build_object(
    'reservation_id', r.id, 'order_item_id', r.order_item_id,
    'product_id', r.product_id, 'quantity', r.quantity,
    'expires_at', r.expires_at
  ) order by r.order_item_id), '[]'::jsonb)
    into v_active
    from own_business.order_stock_reservations r
   where r.order_id = p_order_id and r.status = 'active';

  return jsonb_build_object(
    'order_id', p_order_id, 'status', 'reserved',
    'reservation_count', v_reserved_count, 'reservations', v_active
  );
end;
$$;

create or replace function private.admin_release_own_order_stock(
  p_order_id text,
  p_reason text default 'Order reservation released'
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_count integer;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null
     or nullif(btrim(coalesce(p_reason, '')), '') is null
     or char_length(p_reason) > 2000 then
    raise exception 'Invalid reservation release request' using errcode = '22023';
  end if;

  perform 1 from own_business.orders where id = p_order_id for update;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  with changed as (
    update own_business.order_stock_reservations
       set status = 'released', released_by = auth.uid(),
           release_reason = btrim(p_reason), updated_at = now()
     where order_id = p_order_id and status = 'active'
       and expires_at > now()
     returning id, quantity
  )
  insert into own_business.order_stock_reservation_events(
    reservation_id, order_id, event_type, quantity, actor_id, reason
  )
  select id, p_order_id, 'released', quantity, auth.uid(), btrim(p_reason)
    from changed;

  get diagnostics v_count = row_count;
  return jsonb_build_object('order_id', p_order_id, 'released_count', v_count);
end;
$$;

create or replace function private.admin_consume_own_order_stock(
  p_order_id text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_item record;
  v_adjustment_id uuid;
  v_consumed integer := 0;
  v_stock integer;
  v_unit_cost numeric(12,2);
begin
  if not private.can_manage_orders() or not private.can_manage_products() then
    raise exception 'Order and product management permissions required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;

  perform 1 from own_business.orders where id = p_order_id for update;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  if not exists (
    select 1 from own_business.order_stock_reservations r
     where r.order_id = p_order_id and r.status = 'active'
       and r.expires_at > now()
  ) or exists (
    select 1 from own_business.order_stock_reservations r
     where r.order_id = p_order_id and r.status = 'active'
       and r.expires_at <= now()
  ) then
    raise exception 'A complete, unexpired stock reservation is required'
      using errcode = '22023';
  end if;

  for v_item in
    select r.product_id, sum(r.quantity)::integer as quantity
      from own_business.order_stock_reservations r
     where r.order_id = p_order_id and r.status = 'active'
       and r.expires_at > now()
     group by r.product_id
     order by r.product_id
  loop
    select coalesce(p.stock, 0), coalesce(p.purchase_price, 0)
      into v_stock, v_unit_cost
      from own_business.products p
     where p.id = v_item.product_id
     for update;

    if not found or v_stock < v_item.quantity then
      raise exception 'Reserved Own Business stock is no longer available'
        using errcode = '22023';
    end if;

    update own_business.products
       set stock = v_stock - v_item.quantity, updated_at = now()
     where id = v_item.product_id;

    insert into own_business.inventory_adjustments(
      product_id, quantity_delta, unit_cost_snapshot, stock_before,
      stock_after, reason, created_by
    ) values (
      v_item.product_id, -v_item.quantity, v_unit_cost,
      v_stock, v_stock - v_item.quantity,
      'Own order stock consumed: ' || p_order_id, auth.uid()
    ) returning id into v_adjustment_id;

    update own_business.order_stock_reservations
       set status = 'consumed', updated_at = now()
     where order_id = p_order_id and product_id = v_item.product_id
       and status = 'active' and expires_at > now();

    insert into own_business.order_stock_reservation_events(
      reservation_id, order_id, event_type, quantity, actor_id, reason
    )
    select r.id, p_order_id, 'consumed', r.quantity, auth.uid(),
           'Own Business stock deducted; adjustment ' || v_adjustment_id
      from own_business.order_stock_reservations r
     where r.order_id = p_order_id and r.product_id = v_item.product_id
       and r.status = 'consumed'
       and not exists (
         select 1 from own_business.order_stock_reservation_events e
          where e.reservation_id = r.id and e.event_type = 'consumed'
       );
    v_consumed := v_consumed + 1;
  end loop;

  return jsonb_build_object(
    'order_id', p_order_id, 'status', 'consumed',
    'product_count', v_consumed
  );
end;
$$;

revoke all on function private.admin_reserve_own_order_stock(text,integer),
  private.admin_release_own_order_stock(text,text),
  private.admin_consume_own_order_stock(text)
from public, anon, authenticated;
grant execute on function private.admin_reserve_own_order_stock(text,integer),
  private.admin_release_own_order_stock(text,text),
  private.admin_consume_own_order_stock(text)
to authenticated;

create or replace function public.admin_reserve_own_order_stock(
  p_order_id text,
  p_ttl_minutes integer default 30
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_reserve_own_order_stock(p_order_id, p_ttl_minutes) $$;

create or replace function public.admin_release_own_order_stock(
  p_order_id text,
  p_reason text default 'Order reservation released'
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_release_own_order_stock(p_order_id, p_reason) $$;

create or replace function public.admin_consume_own_order_stock(
  p_order_id text
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_consume_own_order_stock(p_order_id) $$;

revoke all on function public.admin_reserve_own_order_stock(text,integer),
  public.admin_release_own_order_stock(text,text),
  public.admin_consume_own_order_stock(text)
from public, anon;
grant execute on function public.admin_reserve_own_order_stock(text,integer),
  public.admin_release_own_order_stock(text,text),
  public.admin_consume_own_order_stock(text)
to authenticated;

comment on table own_business.order_stock_reservations is
'Own Business only order stock reservations. Active unexpired quantities reduce available stock without mutating on-hand stock.';
comment on table own_business.order_stock_reservation_events is
'Append-only Own Business reservation lifecycle events for traceability.';
