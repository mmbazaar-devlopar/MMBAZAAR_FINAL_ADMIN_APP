-- Paginated Own Business purchase history with strict product ownership.
create or replace function private.admin_get_own_purchase_history(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid,
  product_id text,
  product_title text,
  quantity integer,
  unit_cost numeric,
  total_cost numeric,
  vendor_name text,
  invoice_ref text,
  note text,
  created_at timestamptz
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid purchase history page request' using errcode = '22023';
  end if;

  return query
  select ip.id, ip.product_id, p.title, ip.quantity, ip.unit_cost, ip.total_cost,
         ip.vendor_name, ip.invoice_ref, ip.note, ip.created_at
  from public.own_inventory_purchases ip
  join public.products p on p.id = ip.product_id
  where p.supplier_id = 'own'
  order by ip.created_at desc, ip.id desc
  offset p_offset
  limit p_limit;
end;
$$;

revoke all on function private.admin_get_own_purchase_history(integer,integer)
from public, anon, authenticated;
grant execute on function private.admin_get_own_purchase_history(integer,integer)
to authenticated;

create or replace function public.admin_get_own_purchase_history(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid,
  product_id text,
  product_title text,
  quantity integer,
  unit_cost numeric,
  total_cost numeric,
  vendor_name text,
  invoice_ref text,
  note text,
  created_at timestamptz
)
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select * from private.admin_get_own_purchase_history($1,$2) $$;

revoke all on function public.admin_get_own_purchase_history(integer,integer)
from public, anon;
grant execute on function public.admin_get_own_purchase_history(integer,integer)
to authenticated;

comment on function private.admin_get_own_purchase_history(integer,integer) is
'Paginated Own Business purchase history. Supplier and unclassified products are excluded by explicit supplier_id=own ownership.';
