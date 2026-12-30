-- Canonical Own Business order store and read models.
-- Existing all-Own orders are copied idempotently; legacy public.orders is preserved.
create table if not exists own_business.orders (like public.orders including all);

create table if not exists own_business.order_items (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  item_index integer not null check (item_index >= 0),
  product_id text not null references own_business.products(id) on delete restrict,
  product_title_snapshot text not null default '',
  quantity_snapshot integer,
  unit_price_snapshot numeric(14,2),
  source_owner text not null default 'own' check (source_owner = 'own'),
  item_snapshot jsonb not null check (jsonb_typeof(item_snapshot) = 'object'),
  created_at timestamptz not null default now(),
  unique(order_id, item_index),
  check (quantity_snapshot is null or quantity_snapshot > 0),
  check (unit_price_snapshot is null or unit_price_snapshot >= 0)
);

-- Copy only complete orders where every item resolves to canonical Own products.
insert into own_business.orders
select o.*
from public.orders o
where jsonb_typeof(o.items) = 'array'
  and jsonb_array_length(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) > 0
  and not exists (
    select 1
    from jsonb_array_elements(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) item
    where jsonb_typeof(item) <> 'object'
       or nullif(btrim(item->>'id'), '') is null
       or not exists (
         select 1 from own_business.products p
         where p.id = item->>'id'
       )
  )
on conflict (id) do nothing;

insert into own_business.order_items(
  order_id, item_index, product_id, product_title_snapshot,
  quantity_snapshot, unit_price_snapshot, source_owner, item_snapshot, created_at
)
select
  o.id,
  (entry.ordinality - 1)::integer,
  p.id,
  coalesce(nullif(btrim(entry.item->>'title'), ''), p.title),
  case
    when coalesce(entry.item->>'qty', entry.item->>'quantity') ~ '^[0-9]{1,9}$'
      then (coalesce(entry.item->>'qty', entry.item->>'quantity'))::integer
    else null
  end,
  case
    when coalesce(entry.item->>'price', entry.item->>'unit_price') ~ '^[0-9]+(\.[0-9]{1,2})?$'
      then (coalesce(entry.item->>'price', entry.item->>'unit_price'))::numeric(14,2)
    else null
  end,
  'own',
  entry.item,
  o.created_at
from public.orders o
cross join lateral jsonb_array_elements(
  case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end
) with ordinality as entry(item, ordinality)
join own_business.products p on p.id = entry.item->>'id'
where jsonb_typeof(o.items) = 'array'
  and jsonb_array_length(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) > 0
  and not exists (
    select 1
    from jsonb_array_elements(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) check_item
    where jsonb_typeof(check_item) <> 'object'
       or nullif(btrim(check_item->>'id'), '') is null
       or not exists (
         select 1 from own_business.products own_product
         where own_product.id = check_item->>'id'
       )
  )
on conflict (order_id, item_index) do nothing;

alter table own_business.orders enable row level security;
alter table own_business.order_items enable row level security;
revoke all on own_business.orders, own_business.order_items
from public, anon, authenticated;

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'own_business.customer_collections'::regclass
      and conname = 'own_business_customer_collections_order_fk'
  ) then
    alter table own_business.customer_collections
      add constraint own_business_customer_collections_order_fk
      foreign key (order_id) references own_business.orders(id) on delete restrict;
  end if;
end;
$$;

-- Admin order queue reads only the canonical Own order store.
create or replace function private.admin_get_own_orders()
returns setof public.orders
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  return query
    select o.* from own_business.orders o
    order by o.created_at desc, o.id desc;
end;
$$;

create or replace function private.admin_get_own_customer_contacts(
  p_offset integer default 0,
  p_limit integer default 50,
  p_query text default ''
)
returns table(
  customer_key text, customer_name text, phone text, address text,
  order_count bigint, last_order_at timestamptz
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 or length(coalesce(p_query, '')) > 100 then
    raise exception 'Invalid customer page request' using errcode = '22023';
  end if;
  return query
  with grouped as (
    select
      case
        when nullif(btrim(o.user_id), '') is not null then 'user:' || btrim(o.user_id)
        when nullif(regexp_replace(coalesce(o.phone, ''), '[^0-9]', '', 'g'), '') is not null
          then 'phone:' || regexp_replace(o.phone, '[^0-9]', '', 'g')
        else 'order:' || o.id
      end as identity_key,
      max(coalesce(o.customer_name, '')) as customer_name,
      max(coalesce(o.phone, '')) as phone,
      max(coalesce(o.address, '')) as address,
      count(*)::bigint as order_count,
      max(o.created_at) as last_order_at
    from own_business.orders o
    where coalesce(p_query, '') = ''
       or coalesce(o.customer_name, '') ilike '%' || p_query || '%'
       or coalesce(o.phone, '') ilike '%' || p_query || '%'
       or coalesce(o.address, '') ilike '%' || p_query || '%'
    group by 1
  )
  select g.identity_key, g.customer_name, g.phone, g.address, g.order_count, g.last_order_at
  from grouped g
  order by g.last_order_at desc, g.identity_key
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_get_own_order_summary()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  select jsonb_build_object(
    'order_count', count(*),
    'stored_order_total', coalesce(sum(o.total_amount), 0)
  ) into v_result
  from own_business.orders o;
  return v_result;
end;
$$;

create or replace function private.admin_get_own_customer_collections(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid, order_id text, amount numeric, method text,
  transaction_ref text, received_at timestamptz, note text
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid collection page request' using errcode = '22023';
  end if;
  return query
  select c.id, c.order_id, c.amount, c.method, c.transaction_ref, c.received_at, c.note
  from own_business.customer_collections c
  join own_business.orders o on o.id = c.order_id
  order by c.received_at desc, c.id desc
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_record_own_customer_collection(
  p_order_id text,
  p_amount numeric,
  p_method text,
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
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
    raise exception 'Collection amount must be positive with at most two decimals' using errcode = '22023';
  end if;
  if char_length(v_method) not between 1 and 50 then
    raise exception 'Payment method is required (maximum 50 characters)' using errcode = '22023';
  end if;
  if char_length(coalesce(p_transaction_ref, '')) > 200
     or char_length(coalesce(p_note, '')) > 2000 then
    raise exception 'Collection reference or note is too long' using errcode = '22023';
  end if;
  if not exists (
    select 1 from own_business.orders o
    where o.id = p_order_id
      and exists (select 1 from own_business.order_items oi where oi.order_id = o.id)
      and not exists (
        select 1 from own_business.order_items oi
        where oi.order_id = o.id and oi.source_owner <> 'own'
      )
  ) then
    raise exception 'Only a complete Own Business order can receive an Own collection' using errcode = 'P0002';
  end if;

  insert into own_business.customer_collections(
    order_id, amount, method, transaction_ref, note, recorded_by
  ) values (
    p_order_id, p_amount, v_method, btrim(coalesce(p_transaction_ref, '')),
    btrim(coalesce(p_note, '')), auth.uid()
  ) returning id into v_id;
  return v_id;
end;
$$;

revoke all on function private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_get_own_order_summary(),
  private.admin_get_own_customer_collections(integer,integer),
  private.admin_record_own_customer_collection(text,numeric,text,text,text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_get_own_order_summary(),
  private.admin_get_own_customer_collections(integer,integer),
  private.admin_record_own_customer_collection(text,numeric,text,text,text)
to authenticated;

comment on table own_business.orders is
'Canonical Own Business orders. Legacy all-Own orders are copied idempotently; new intake requires a separate approved contract.';
comment on table own_business.order_items is
'Normalized Own order-item identity and order-time raw item snapshot; no price/fulfilment calculation is inferred.';

      then (coalesce(entry.item->>'qty', entry.item->>'quantity'))::integer
    else null
  end,
  case
    when coalesce(entry.item->>'price', entry.item->>'unit_price') ~ '^[0-9]+(\.[0-9]{1,2})?$'
      then (coalesce(entry.item->>'price', entry.item->>'unit_price'))::numeric(14,2)
    else null
  end,
  'own',
  entry.item,
  o.created_at
from public.orders o
cross join lateral jsonb_array_elements(
  case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end
) with ordinality as entry(item, ordinality)
join own_business.products p on p.id = entry.item->>'id'
where jsonb_typeof(o.items) = 'array'
  and jsonb_array_length(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) > 0
  and not exists (
    select 1
    from jsonb_array_elements(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) check_item
    where jsonb_typeof(check_item) <> 'object'
       or nullif(btrim(check_item->>'id'), '') is null
       or not exists (
         select 1 from own_business.products own_product
         where own_product.id = check_item->>'id'
       )
  )
on conflict (order_id, item_index) do nothing;

alter table own_business.orders enable row level security;
alter table own_business.order_items enable row level security;
revoke all on own_business.orders, own_business.order_items
from public, anon, authenticated;

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'own_business.customer_collections'::regclass
      and conname = 'own_business_customer_collections_order_fk'
  ) then
    alter table own_business.customer_collections
      add constraint own_business_customer_collections_order_fk
      foreign key (order_id) references own_business.orders(id) on delete restrict;
  end if;
end;
$$;

-- Admin order queue reads only the canonical Own order store.
create or replace function private.admin_get_own_orders()
returns setof public.orders
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  return query
    select o.* from own_business.orders o
    order by o.created_at desc, o.id desc;
end;
$$;

create or replace function private.admin_get_own_customer_contacts(
  p_offset integer default 0,
  p_limit integer default 50,
  p_query text default ''
)
returns table(
  customer_key text, customer_name text, phone text, address text,
  order_count bigint, last_order_at timestamptz
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 or length(coalesce(p_query, '')) > 100 then
    raise exception 'Invalid customer page request' using errcode = '22023';
  end if;
  return query
  with grouped as (
    select
      case
        when nullif(btrim(o.user_id), '') is not null then 'user:' || btrim(o.user_id)
        when nullif(regexp_replace(coalesce(o.phone, ''), '[^0-9]', '', 'g'), '') is not null
          then 'phone:' || regexp_replace(o.phone, '[^0-9]', '', 'g')
        else 'order:' || o.id
      end as identity_key,
      max(coalesce(o.customer_name, '')) as customer_name,
      max(coalesce(o.phone, '')) as phone,
      max(coalesce(o.address, '')) as address,
      count(*)::bigint as order_count,
      max(o.created_at) as last_order_at
    from own_business.orders o
    where coalesce(p_query, '') = ''
       or coalesce(o.customer_name, '') ilike '%' || p_query || '%'
       or coalesce(o.phone, '') ilike '%' || p_query || '%'
       or coalesce(o.address, '') ilike '%' || p_query || '%'
    group by 1
  )
  select g.identity_key, g.customer_name, g.phone, g.address, g.order_count, g.last_order_at
  from grouped g
  order by g.last_order_at desc, g.identity_key
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_get_own_order_summary()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  select jsonb_build_object(
    'order_count', count(*),
    'stored_order_total', coalesce(sum(o.total_amount), 0)
  ) into v_result
  from own_business.orders o;
  return v_result;
end;
$$;

create or replace function private.admin_get_own_customer_collections(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid, order_id text, amount numeric, method text,
  transaction_ref text, received_at timestamptz, note text
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid collection page request' using errcode = '22023';
  end if;
  return query
  select c.id, c.order_id, c.amount, c.method, c.transaction_ref, c.received_at, c.note
  from own_business.customer_collections c
  join own_business.orders o on o.id = c.order_id
  order by c.received_at desc, c.id desc
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_record_own_customer_collection(
  p_order_id text,
  p_amount numeric,
  p_method text,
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
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
    raise exception 'Collection amount must be positive with at most two decimals' using errcode = '22023';
  end if;
  if char_length(v_method) not between 1 and 50 then
    raise exception 'Payment method is required (maximum 50 characters)' using errcode = '22023';
  end if;
  if char_length(coalesce(p_transaction_ref, '')) > 200
     or char_length(coalesce(p_note, '')) > 2000 then
    raise exception 'Collection reference or note is too long' using errcode = '22023';
  end if;
  if not exists (
    select 1 from own_business.orders o
    where o.id = p_order_id
      and exists (select 1 from own_business.order_items oi where oi.order_id = o.id)
      and not exists (
        select 1 from own_business.order_items oi
        where oi.order_id = o.id and oi.source_owner <> 'own'
      )
  ) then
    raise exception 'Only a complete Own Business order can receive an Own collection' using errcode = 'P0002';
  end if;

  insert into own_business.customer_collections(
    order_id, amount, method, transaction_ref, note, recorded_by
  ) values (
    p_order_id, p_amount, v_method, btrim(coalesce(p_transaction_ref, '')),
    btrim(coalesce(p_note, '')), auth.uid()
  ) returning id into v_id;
  return v_id;
end;
$$;

revoke all on function private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_get_own_order_summary(),
  private.admin_get_own_customer_collections(integer,integer),
  private.admin_record_own_customer_collection(text,numeric,text,text,text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_get_own_order_summary(),
  private.admin_get_own_customer_collections(integer,integer),
  private.admin_record_own_customer_collection(text,numeric,text,text,text)
to authenticated;

comment on table own_business.orders is
'Canonical Own Business orders. Legacy all-Own orders are copied idempotently; new intake requires a separate approved contract.';
comment on table own_business.order_items is
'Normalized Own order-item identity and order-time raw item snapshot; no price/fulfilment calculation is inferred.';

      then (coalesce(entry.item->>'qty', entry.item->>'quantity'))::integer
    else null
  end,
  case
    when coalesce(entry.item->>'price', entry.item->>'unit_price') ~ '^[0-9]+(\.[0-9]{1,2})?$'
      then (coalesce(entry.item->>'price', entry.item->>'unit_price'))::numeric(14,2)
    else null
  end,
  'own',
  entry.item,
  o.created_at
from public.orders o
cross join lateral jsonb_array_elements(
  case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end
) with ordinality as entry(item, ordinality)
join own_business.products p on p.id = entry.item->>'id'
where jsonb_typeof(o.items) = 'array'
  and jsonb_array_length(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) > 0
  and not exists (
    select 1
    from jsonb_array_elements(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) check_item
    where jsonb_typeof(check_item) <> 'object'
       or nullif(btrim(check_item->>'id'), '') is null
       or not exists (
         select 1 from own_business.products own_product
         where own_product.id = check_item->>'id'
       )
  )
on conflict (order_id, item_index) do nothing;

alter table own_business.orders enable row level security;
alter table own_business.order_items enable row level security;
revoke all on own_business.orders, own_business.order_items
from public, anon, authenticated;

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'own_business.customer_collections'::regclass
      and conname = 'own_business_customer_collections_order_fk'
  ) then
    alter table own_business.customer_collections
      add constraint own_business_customer_collections_order_fk
      foreign key (order_id) references own_business.orders(id) on delete restrict;
  end if;
end;
$$;

-- Admin order queue reads only the canonical Own order store.
create or replace function private.admin_get_own_orders()
returns setof public.orders
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  return query
    select o.* from own_business.orders o
    order by o.created_at desc, o.id desc;
end;
$$;

create or replace function private.admin_get_own_customer_contacts(
  p_offset integer default 0,
  p_limit integer default 50,
  p_query text default ''
)
returns table(
  customer_key text, customer_name text, phone text, address text,
  order_count bigint, last_order_at timestamptz
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 or length(coalesce(p_query, '')) > 100 then
    raise exception 'Invalid customer page request' using errcode = '22023';
  end if;
  return query
  with grouped as (
    select
      case
        when nullif(btrim(o.user_id), '') is not null then 'user:' || btrim(o.user_id)
        when nullif(regexp_replace(coalesce(o.phone, ''), '[^0-9]', '', 'g'), '') is not null
          then 'phone:' || regexp_replace(o.phone, '[^0-9]', '', 'g')
        else 'order:' || o.id
      end as identity_key,
      max(coalesce(o.customer_name, '')) as customer_name,
      max(coalesce(o.phone, '')) as phone,
      max(coalesce(o.address, '')) as address,
      count(*)::bigint as order_count,
      max(o.created_at) as last_order_at
    from own_business.orders o
    where coalesce(p_query, '') = ''
       or coalesce(o.customer_name, '') ilike '%' || p_query || '%'
       or coalesce(o.phone, '') ilike '%' || p_query || '%'
       or coalesce(o.address, '') ilike '%' || p_query || '%'
    group by 1
  )
  select g.identity_key, g.customer_name, g.phone, g.address, g.order_count, g.last_order_at
  from grouped g
  order by g.last_order_at desc, g.identity_key
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_get_own_order_summary()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  select jsonb_build_object(
    'order_count', count(*),
    'stored_order_total', coalesce(sum(o.total_amount), 0)
  ) into v_result
  from own_business.orders o;
  return v_result;
end;
$$;

create or replace function private.admin_get_own_customer_collections(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid, order_id text, amount numeric, method text,
  transaction_ref text, received_at timestamptz, note text
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid collection page request' using errcode = '22023';
  end if;
  return query
  select c.id, c.order_id, c.amount, c.method, c.transaction_ref, c.received_at, c.note
  from own_business.customer_collections c
  join own_business.orders o on o.id = c.order_id
  order by c.received_at desc, c.id desc
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_record_own_customer_collection(
  p_order_id text,
  p_amount numeric,
  p_method text,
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
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
    raise exception 'Collection amount must be positive with at most two decimals' using errcode = '22023';
  end if;
  if char_length(v_method) not between 1 and 50 then
    raise exception 'Payment method is required (maximum 50 characters)' using errcode = '22023';
  end if;
  if char_length(coalesce(p_transaction_ref, '')) > 200
     or char_length(coalesce(p_note, '')) > 2000 then
    raise exception 'Collection reference or note is too long' using errcode = '22023';
  end if;
  if not exists (
    select 1 from own_business.orders o
    where o.id = p_order_id
      and exists (select 1 from own_business.order_items oi where oi.order_id = o.id)
      and not exists (
        select 1 from own_business.order_items oi
        where oi.order_id = o.id and oi.source_owner <> 'own'
      )
  ) then
    raise exception 'Only a complete Own Business order can receive an Own collection' using errcode = 'P0002';
  end if;

  insert into own_business.customer_collections(
    order_id, amount, method, transaction_ref, note, recorded_by
  ) values (
    p_order_id, p_amount, v_method, btrim(coalesce(p_transaction_ref, '')),
    btrim(coalesce(p_note, '')), auth.uid()
  ) returning id into v_id;
  return v_id;
end;
$$;

revoke all on function private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_get_own_order_summary(),
  private.admin_get_own_customer_collections(integer,integer),
  private.admin_record_own_customer_collection(text,numeric,text,text,text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_get_own_order_summary(),
  private.admin_get_own_customer_collections(integer,integer),
  private.admin_record_own_customer_collection(text,numeric,text,text,text)
to authenticated;

comment on table own_business.orders is
'Canonical Own Business orders. Legacy all-Own orders are copied idempotently; new intake requires a separate approved contract.';
comment on table own_business.order_items is
'Normalized Own order-item identity and order-time raw item snapshot; no price/fulfilment calculation is inferred.';

      then (coalesce(entry.item->>'qty', entry.item->>'quantity'))::integer
    else null
  end,
  case
    when coalesce(entry.item->>'price', entry.item->>'unit_price') ~ '^[0-9]+(\.[0-9]{1,2})?$'
      then (coalesce(entry.item->>'price', entry.item->>'unit_price'))::numeric(14,2)
    else null
  end,
  'own',
  entry.item,
  o.created_at
from public.orders o
cross join lateral jsonb_array_elements(
  case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end
) with ordinality as entry(item, ordinality)
join own_business.products p on p.id = entry.item->>'id'
where jsonb_typeof(o.items) = 'array'
  and jsonb_array_length(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) > 0
  and not exists (
    select 1
    from jsonb_array_elements(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) check_item
    where jsonb_typeof(check_item) <> 'object'
       or nullif(btrim(check_item->>'id'), '') is null
       or not exists (
         select 1 from own_business.products own_product
         where own_product.id = check_item->>'id'
       )
  )
on conflict (order_id, item_index) do nothing;

alter table own_business.orders enable row level security;
alter table own_business.order_items enable row level security;
revoke all on own_business.orders, own_business.order_items
from public, anon, authenticated;

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'own_business.customer_collections'::regclass
      and conname = 'own_business_customer_collections_order_fk'
  ) then
    alter table own_business.customer_collections
      add constraint own_business_customer_collections_order_fk
      foreign key (order_id) references own_business.orders(id) on delete restrict;
  end if;
end;
$$;

-- Admin order queue reads only the canonical Own order store.
create or replace function private.admin_get_own_orders()
returns setof public.orders
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  return query
    select o.* from own_business.orders o
    order by o.created_at desc, o.id desc;
end;
$$;

create or replace function private.admin_get_own_customer_contacts(
  p_offset integer default 0,
  p_limit integer default 50,
  p_query text default ''
)
returns table(
  customer_key text, customer_name text, phone text, address text,
  order_count bigint, last_order_at timestamptz
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 or length(coalesce(p_query, '')) > 100 then
    raise exception 'Invalid customer page request' using errcode = '22023';
  end if;
  return query
  with grouped as (
    select
      case
        when nullif(btrim(o.user_id), '') is not null then 'user:' || btrim(o.user_id)
        when nullif(regexp_replace(coalesce(o.phone, ''), '[^0-9]', '', 'g'), '') is not null
          then 'phone:' || regexp_replace(o.phone, '[^0-9]', '', 'g')
        else 'order:' || o.id
      end as identity_key,
      max(coalesce(o.customer_name, '')) as customer_name,
      max(coalesce(o.phone, '')) as phone,
      max(coalesce(o.address, '')) as address,
      count(*)::bigint as order_count,
      max(o.created_at) as last_order_at
    from own_business.orders o
    where coalesce(p_query, '') = ''
       or coalesce(o.customer_name, '') ilike '%' || p_query || '%'
       or coalesce(o.phone, '') ilike '%' || p_query || '%'
       or coalesce(o.address, '') ilike '%' || p_query || '%'
    group by 1
  )
  select g.identity_key, g.customer_name, g.phone, g.address, g.order_count, g.last_order_at
  from grouped g
  order by g.last_order_at desc, g.identity_key
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_get_own_order_summary()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  select jsonb_build_object(
    'order_count', count(*),
    'stored_order_total', coalesce(sum(o.total_amount), 0)
  ) into v_result
  from own_business.orders o;
  return v_result;
end;
$$;

create or replace function private.admin_get_own_customer_collections(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid, order_id text, amount numeric, method text,
  transaction_ref text, received_at timestamptz, note text
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid collection page request' using errcode = '22023';
  end if;
  return query
  select c.id, c.order_id, c.amount, c.method, c.transaction_ref, c.received_at, c.note
  from own_business.customer_collections c
  join own_business.orders o on o.id = c.order_id
  order by c.received_at desc, c.id desc
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_record_own_customer_collection(
  p_order_id text,
  p_amount numeric,
  p_method text,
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
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
    raise exception 'Collection amount must be positive with at most two decimals' using errcode = '22023';
  end if;
  if char_length(v_method) not between 1 and 50 then
    raise exception 'Payment method is required (maximum 50 characters)' using errcode = '22023';
  end if;
  if char_length(coalesce(p_transaction_ref, '')) > 200
     or char_length(coalesce(p_note, '')) > 2000 then
    raise exception 'Collection reference or note is too long' using errcode = '22023';
  end if;
  if not exists (
    select 1 from own_business.orders o
    where o.id = p_order_id
      and exists (select 1 from own_business.order_items oi where oi.order_id = o.id)
      and not exists (
        select 1 from own_business.order_items oi
        where oi.order_id = o.id and oi.source_owner <> 'own'
      )
  ) then
    raise exception 'Only a complete Own Business order can receive an Own collection' using errcode = 'P0002';
  end if;

  insert into own_business.customer_collections(
    order_id, amount, method, transaction_ref, note, recorded_by
  ) values (
    p_order_id, p_amount, v_method, btrim(coalesce(p_transaction_ref, '')),
    btrim(coalesce(p_note, '')), auth.uid()
  ) returning id into v_id;
  return v_id;
end;
$$;

revoke all on function private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_get_own_order_summary(),
  private.admin_get_own_customer_collections(integer,integer),
  private.admin_record_own_customer_collection(text,numeric,text,text,text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_get_own_order_summary(),
  private.admin_get_own_customer_collections(integer,integer),
  private.admin_record_own_customer_collection(text,numeric,text,text,text)
to authenticated;

comment on table own_business.orders is
'Canonical Own Business orders. Legacy all-Own orders are copied idempotently; new intake requires a separate approved contract.';
comment on table own_business.order_items is
'Normalized Own order-item identity and order-time raw item snapshot; no price/fulfilment calculation is inferred.';
