-- Own Business admin/manual order intake.
-- Server captures canonical Own product title/price snapshots atomically.
-- No discount, tax, delivery formula, stock deduction or payment collection is inferred.

create table if not exists own_business.order_intake_requests (
  id uuid primary key default gen_random_uuid(),
  created_by uuid not null references auth.users(id) on delete restrict,
  idempotency_key uuid not null,
  request_fingerprint text not null check (length(request_fingerprint) = 32),
  order_id text unique references own_business.orders(id) on delete restrict,
  created_at timestamptz not null default now(),
  unique(created_by, idempotency_key)
);

alter table own_business.order_intake_requests enable row level security;
revoke all on own_business.order_intake_requests from public, anon, authenticated;

alter table own_business.order_lifecycle_events
  drop constraint if exists order_lifecycle_events_event_type_check;
alter table own_business.order_lifecycle_events
  add constraint order_lifecycle_events_event_type_check
  check (event_type in ('legacy_initialized', 'status_transition', 'manual_intake'));

create or replace function private.admin_create_own_manual_order(
  p_idempotency_key uuid,
  p_customer_name text,
  p_phone text,
  p_address text,
  p_notes text,
  p_payment_method text,
  p_items jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_actor uuid := auth.uid();
  v_name text := btrim(coalesce(p_customer_name, ''));
  v_phone text := btrim(coalesce(p_phone, ''));
  v_address text := btrim(coalesce(p_address, ''));
  v_notes text := btrim(coalesce(p_notes, ''));
  v_payment_method text := lower(btrim(coalesce(p_payment_method, '')));
  v_normalized_items jsonb;
  v_fingerprint text;
  v_existing_fingerprint text;
  v_existing_order_id text;
  v_order_id text;
  v_subtotal numeric(14,2) := 0;
  v_items_snapshot jsonb;
  v_item record;
  v_item_index integer := 0;
  v_line_total numeric(14,2);
  v_product record;
begin
  if v_actor is null
     or not private.can_manage_orders()
     or not private.can_manage_products() then
    raise exception 'Own order and product management permissions required'
      using errcode = '42501';
  end if;
  if p_idempotency_key is null then
    raise exception 'Idempotency key is required' using errcode = '22023';
  end if;
  if char_length(v_name) not between 1 and 150
     or char_length(v_phone) not between 5 and 32
     or char_length(v_address) not between 5 and 1000
     or char_length(v_notes) > 2000
     or char_length(v_payment_method) not between 1 and 40 then
    raise exception 'Customer and order details are invalid' using errcode = '22023';
  end if;
  if p_items is null or jsonb_typeof(p_items) <> 'array'
     or jsonb_array_length(p_items) not between 1 and 100 then
    raise exception 'Order must contain between 1 and 100 product lines'
      using errcode = '22023';
  end if;
  if exists (
    select 1
    from jsonb_array_elements(p_items) item
    where jsonb_typeof(item) <> 'object'
       or nullif(btrim(item->>'product_id'), '') is null
       or coalesce(item->>'quantity', '') !~ '^[1-9][0-9]{0,3}$'
  ) then
    raise exception 'Each line requires a product ID and quantity from 1 to 9999'
      using errcode = '22023';
  end if;
  if (
    select count(*) from jsonb_array_elements(p_items)
  ) <> (
    select count(distinct btrim(item->>'product_id'))
    from jsonb_array_elements(p_items) item
  ) then
    raise exception 'Duplicate product lines are not allowed; combine their quantities'
      using errcode = '22023';
  end if;

  select jsonb_agg(
    jsonb_build_object(
      'product_id', btrim(item->>'product_id'),
      'quantity', (item->>'quantity')::integer
    ) order by ordinality
  )
  into v_normalized_items
  from jsonb_array_elements(p_items) with ordinality as input(item, ordinality);

  v_fingerprint := md5(jsonb_build_object(
    'customer_name', v_name,
    'phone', v_phone,
    'address', v_address,
    'notes', v_notes,
    'payment_method', v_payment_method,
    'items', v_normalized_items
  )::text);

  insert into own_business.order_intake_requests(
    created_by, idempotency_key, request_fingerprint
  ) values (v_actor, p_idempotency_key, v_fingerprint)
  on conflict (created_by, idempotency_key) do nothing;

  select request_fingerprint, order_id
    into v_existing_fingerprint, v_existing_order_id
    from own_business.order_intake_requests
   where created_by = v_actor and idempotency_key = p_idempotency_key
   for update;

  if v_existing_fingerprint <> v_fingerprint then
    raise exception 'Idempotency key was already used with different order details'
      using errcode = '23505';
  end if;
  if v_existing_order_id is not null then
    return (
      select jsonb_build_object(
        'order_id', o.id,
        'status', o.status,
        'item_count', jsonb_array_length(o.items),
        'subtotal', o.subtotal,
        'total_amount', o.total_amount,
        'idempotent_replay', true
      )
      from own_business.orders o where o.id = v_existing_order_id
    );
  end if;

  -- Lock all selected canonical Own products in stable order and read their
  -- current authoritative selling price. Client-supplied prices are ignored.
  for v_item in
    select btrim(item->>'product_id') as product_id,
           (item->>'quantity')::integer as quantity
    from jsonb_array_elements(v_normalized_items) item
    order by btrim(item->>'product_id')
  loop
    select p.id, p.title, p.price, p.is_active
      into v_product
      from own_business.products p
     where p.id = v_item.product_id
       and p.supplier_id = 'own'
       and p.supplier_product_id is null
     for update;
    if not found then
      raise exception 'Selected product is not owned by Own Business'
        using errcode = 'P0002';
    end if;
    if not coalesce(v_product.is_active, false) then
      raise exception 'Inactive Own Business products cannot be added to a new order'
        using errcode = '22023';
    end if;
    if v_product.price is null or v_product.price < 0 then
      raise exception 'Selected Own Business product has no valid selling price'
        using errcode = '22023';
    end if;
    v_line_total := round(v_product.price * v_item.quantity, 2);
    v_subtotal := v_subtotal + v_line_total;
  end loop;

  if v_subtotal > 999999999999.99 then
    raise exception 'Order total exceeds the supported amount'
      using errcode = '22003';
  end if;

  v_order_id := gen_random_uuid()::text;
  v_item_index := 0;
  v_items_snapshot := '[]'::jsonb;

  insert into own_business.orders(
    id, user_id, source, order_source, customer_name, phone, address, notes,
    delivery_zone, delivery_charge, subtotal, discount, tax, payable_amount,
    total_amount, payment_method, items, status, stock_deducted,
    supplier_billed, status_history, admin_note, created_at, updated_at
  ) values (
    v_order_id, 'guest', 'admin_manual', 'admin_manual',
    v_name, v_phone, v_address, v_notes,
    'in', 0, v_subtotal, 0, 0, v_subtotal,
    v_subtotal, v_payment_method, '[]'::jsonb, 'pending', false,
    false, jsonb_build_array(jsonb_build_object(
      'status', 'pending', 'at', now(), 'actor_id', v_actor
    )), v_notes, now(), now()
  );

  for v_item in
    select btrim(item->>'product_id') as product_id,
           (item->>'quantity')::integer as quantity
    from jsonb_array_elements(v_normalized_items) item
    order by ordinality
  loop
    select p.id, p.title, p.price
      into v_product
      from own_business.products p
     where p.id = v_item.product_id;

    v_line_total := round(v_product.price * v_item.quantity, 2);
    insert into own_business.order_items(
      order_id, item_index, product_id, product_title_snapshot,
      quantity_snapshot, unit_price_snapshot, source_owner, item_snapshot
    ) values (
      v_order_id, v_item_index, v_product.id, v_product.title,
      v_item.quantity, v_product.price, 'own',
      jsonb_build_object(
        'id', v_product.id,
        'title', v_product.title,
        'qty', v_item.quantity,
        'price', v_product.price,
        'line_total', v_line_total
      )
    );

    v_items_snapshot := v_items_snapshot || jsonb_build_array(
      jsonb_build_object(
        'id', v_product.id,
        'title', v_product.title,
        'qty', v_item.quantity,
        'price', v_product.price,
        'line_total', v_line_total
      )
    );
    v_item_index := v_item_index + 1;
  end loop;

  update own_business.orders
     set items = v_items_snapshot
   where id = v_order_id;

  insert into own_business.order_lifecycle(
    order_id, current_status, version, updated_by
  ) values (v_order_id, 'pending', 1, v_actor);

  insert into own_business.order_lifecycle_events(
    order_id, from_status, to_status, event_type, version, reason, actor_id
  ) values (
    v_order_id, null, 'pending', 'manual_intake', 1,
    'Own Business admin/manual order intake', v_actor
  );

  update own_business.order_intake_requests
     set order_id = v_order_id
   where created_by = v_actor and idempotency_key = p_idempotency_key;

  return jsonb_build_object(
    'order_id', v_order_id,
    'status', 'pending',
    'item_count', v_item_index,
    'subtotal', v_subtotal,
    'total_amount', v_subtotal,
    'idempotent_replay', false
  );
end;
$$;

revoke all on function private.admin_create_own_manual_order(
  uuid,text,text,text,text,text,jsonb
) from public, anon, authenticated;
grant execute on function private.admin_create_own_manual_order(
  uuid,text,text,text,text,text,jsonb
) to authenticated;

create or replace function public.admin_create_own_manual_order(
  p_idempotency_key uuid,
  p_customer_name text,
  p_phone text,
  p_address text,
  p_notes text,
  p_payment_method text,
  p_items jsonb
)
returns jsonb
language sql
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
  select private.admin_create_own_manual_order(
    p_idempotency_key, p_customer_name, p_phone, p_address,
    p_notes, p_payment_method, p_items
  )
$$;

revoke all on function public.admin_create_own_manual_order(
  uuid,text,text,text,text,text,jsonb
) from public, anon;
grant execute on function public.admin_create_own_manual_order(
  uuid,text,text,text,text,text,jsonb
) to authenticated;

create or replace function private.admin_get_own_order_intake_products()
returns table(
  id text,
  title text,
  price numeric,
  is_active boolean
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_orders() or not private.can_manage_products() then
    raise exception 'Own order and product management permissions required'
      using errcode = '42501';
  end if;
  return query
  select p.id, p.title, p.price, p.is_active
  from own_business.products p
  where p.supplier_id = 'own'
    and p.supplier_product_id is null
    and p.is_active
  order by p.title, p.id;
end;
$$;

revoke all on function private.admin_get_own_order_intake_products()
from public, anon, authenticated;
grant execute on function private.admin_get_own_order_intake_products()
to authenticated;

create or replace function public.admin_get_own_order_intake_products()
returns table(id text, title text, price numeric, is_active boolean)
language sql
stable
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select * from private.admin_get_own_order_intake_products() $$;

revoke all on function public.admin_get_own_order_intake_products()
from public, anon;
grant execute on function public.admin_get_own_order_intake_products()
to authenticated;

-- Order item snapshots are immutable. Corrections use explicit future
-- order-amendment events rather than rewriting the original commercial snapshot.
create or replace function private.prevent_own_order_item_snapshot_mutation()
returns trigger
language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  raise exception 'Own order item snapshots are immutable; use a versioned amendment workflow'
    using errcode = '55000';
end;
$$;

revoke all on function private.prevent_own_order_item_snapshot_mutation()
from public, anon, authenticated;

drop trigger if exists own_order_items_immutable_snapshot
  on own_business.order_items;
create trigger own_order_items_immutable_snapshot
before update or delete on own_business.order_items
for each row execute function private.prevent_own_order_item_snapshot_mutation();

comment on table own_business.order_intake_requests is
'Actor-scoped idempotency registry for Own Business admin/manual order intake.';
comment on function public.admin_create_own_manual_order(uuid,text,text,text,text,text,jsonb) is
'Creates an Own-only admin/manual order with immutable canonical product and price snapshots; does not reserve stock or collect payment.';
