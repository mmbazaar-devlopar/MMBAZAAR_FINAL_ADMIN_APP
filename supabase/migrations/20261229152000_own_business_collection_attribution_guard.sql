-- Own Business collection reads must not expose Supplier/Reseller or mixed-order receipts.
-- A collection is shown as Own only when every order item resolves to an explicitly
-- Own-owned product (products.supplier_id = 'own'). Empty/malformed/mixed orders fail closed.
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
  from public.own_customer_collections c
  join public.orders o on o.id = c.order_id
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
  order by c.received_at desc, c.id desc
  offset p_offset
  limit p_limit;
end;
$$;

revoke all on function private.admin_get_own_customer_collections(integer,integer)
from public, anon, authenticated;
grant execute on function private.admin_get_own_customer_collections(integer,integer)
to authenticated;

create or replace function public.admin_get_own_customer_collections(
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
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select * from private.admin_get_own_customer_collections($1,$2) $$;

revoke all on function public.admin_get_own_customer_collections(integer,integer)
from public, anon;
grant execute on function public.admin_get_own_customer_collections(integer,integer)
to authenticated;

comment on function private.admin_get_own_customer_collections(integer,integer) is
'Finance-only Own collection projection. Excludes Supplier, Reseller, unclassified, malformed and mixed-sector orders; does not allocate mixed-order receipts.';
