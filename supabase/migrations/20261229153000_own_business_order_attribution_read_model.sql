-- Read-only Own Business order projection.
-- Include only complete orders whose every line item resolves by product ID to
-- a product explicitly owned by Own Business (supplier_id='own').
-- Mixed, malformed, empty and unclassified baskets remain excluded until a
-- sector-split fulfilment and financial allocation contract is approved.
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
           select 1 from public.products p
           where p.id = item->>'id' and p.supplier_id = 'own'
         )
    )
  order by o.created_at desc, o.id desc;
end;
$$;

revoke all on function private.admin_get_own_orders()
from public, anon, authenticated;
grant execute on function private.admin_get_own_orders()
to authenticated;

create or replace function public.admin_get_own_orders()
returns setof public.orders
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select * from private.admin_get_own_orders() $$;

revoke all on function public.admin_get_own_orders()
from public, anon;
grant execute on function public.admin_get_own_orders()
to authenticated;

comment on function private.admin_get_own_orders() is
'Read-only Own Business order queue. Product ID ownership must match explicit products.supplier_id=own for every line. Mixed/unclassified baskets are excluded.';
