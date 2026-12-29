-- Read-only Own Business customer contact projection derived from all-Own orders.
-- Customer identity is scoped to Own order history only; generic customer directory
-- rows and contacts from mixed/unclassified baskets are never included.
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
             select 1 from public.products p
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

revoke all on function private.admin_get_own_customer_contacts(integer,integer,text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_customer_contacts(integer,integer,text)
to authenticated;

create or replace function public.admin_get_own_customer_contacts(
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
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select * from private.admin_get_own_customer_contacts($1,$2,$3) $$;

revoke all on function public.admin_get_own_customer_contacts(integer,integer,text)
from public, anon;
grant execute on function public.admin_get_own_customer_contacts(integer,integer,text)
to authenticated;

comment on function private.admin_get_own_customer_contacts(integer,integer,text) is
'Own Business-only customer contact projection from fully Own-owned orders. It is a read model, not an independent customer master or a customer identity verification mechanism.';
