-- Switch Own order/customer/collection attribution to the canonical Own product table.

create or replace function private.admin_get_own_customer_collections(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid,
  order_id text,
  amount numeric,
  method text,
  transaction_ref text,
  received_at timestamptz,
  note text
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, pg_temp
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
  join public.orders o on o.id = c.order_id
  where jsonb_typeof(o.items) = 'array'
    and jsonb_array_length(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) > 0
    and not exists (
      select 1
      from jsonb_array_elements(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) item
      where jsonb_typeof(item) <> 'object'
         or nullif(btrim(item->>'id'), '') is null
         or not exists (
           select 1 from own_business.products p
           where p.id = item->>'id' and p.supplier_id = 'own'
         )
    )
  order by c.received_at desc, c.id desc
  offset p_offset
  limit p_limit;
end;
$$;

create or replace function private.admin_get_own_orders()
returns setof public.orders
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;

  return query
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
           where p.id = item->>'id' and p.supplier_id = 'own'
         )
    )
  order by o.created_at desc, o.id desc;
end;
$$;

create or replace function private.admin_get_own_customer_contacts(
  p_offset integer default 0,
  p_limit integer default 50,
  p_query text default ''
)
returns table(
  customer_key text,
  customer_name text,
  phone text,
  address text,
  order_count bigint,
  last_order_at timestamptz
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid customer page request' using errcode = '22023';
  end if;
  if length(coalesce(p_query, '')) > 100 then
    raise exception 'Customer search is too long' using errcode = '22023';
  end if;

  return query
  with own_orders as (
    select
      o.id,
      o.user_id,
      o.customer_name,
      o.phone,
      o.address,
      o.created_at,
      case
        when nullif(btrim(o.user_id), '') is not null then 'user:' || btrim(o.user_id)
        when nullif(regexp_replace(coalesce(o.phone, ''), '[^0-9]', '', 'g'), '') is not null
          then 'phone:' || regexp_replace(o.phone, '[^0-9]', '', 'g')
        else 'order:' || o.id
      end as identity_key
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
             where p.id = item->>'id' and p.supplier_id = 'own'
           )
      )
  ),
  grouped as (
    select
      o.identity_key,
      max(coalesce(o.customer_name, '')) as customer_name,
      max(coalesce(o.phone, '')) as phone,
      max(coalesce(o.address, '')) as address,
      count(*)::bigint as order_count,
      max(o.created_at) as last_order_at
    from own_orders o
    where coalesce(p_query, '') = ''
       or coalesce(o.customer_name, '') ilike '%' || p_query || '%'
       or coalesce(o.phone, '') ilike '%' || p_query || '%'
       or coalesce(o.address, '') ilike '%' || p_query || '%'
    group by o.identity_key
  )
  select g.identity_key, g.customer_name, g.phone, g.address, g.order_count, g.last_order_at
  from grouped g
  order by g.last_order_at desc, g.identity_key
  offset p_offset
  limit p_limit;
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
set search_path = pg_catalog, public, private, pg_temp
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
    select 1
    from public.orders o
    where o.id = p_order_id
      and jsonb_typeof(o.items) = 'array'
      and jsonb_array_length(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) > 0
      and not exists (
        select 1
        from jsonb_array_elements(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) item
        where jsonb_typeof(item) <> 'object'
           or nullif(btrim(item->>'id'), '') is null
           or not exists (
             select 1 from own_business.products p
             where p.id = item->>'id' and p.supplier_id = 'own'
           )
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

create or replace function private.admin_get_own_order_summary()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;

  select jsonb_build_object(
    'order_count', count(*),
    'stored_order_total', coalesce(sum(o.total_amount), 0)
  )
  into v_result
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
           where p.id = item->>'id' and p.supplier_id = 'own'
         )
    );

  return v_result;
end;
$$;

revoke all on function private.admin_get_own_customer_collections(integer,integer),
  private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_record_own_customer_collection(text,numeric,text,text,text),
  private.admin_get_own_order_summary()
from public, anon, authenticated;
grant execute on function private.admin_get_own_customer_collections(integer,integer),
  private.admin_get_own_orders(),
  private.admin_get_own_customer_contacts(integer,integer,text),
  private.admin_record_own_customer_collection(text,numeric,text,text,text),
  private.admin_get_own_order_summary()
to authenticated;
