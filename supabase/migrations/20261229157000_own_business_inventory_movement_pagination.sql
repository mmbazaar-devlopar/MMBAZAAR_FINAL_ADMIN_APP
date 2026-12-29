-- Paginated Own Business inventory movement read model.
-- Every purchase/adjustment row must join an explicitly Own-owned product.
create or replace function private.admin_get_own_inventory_movements(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid,
  product_id text,
  product_title text,
  movement_type text,
  quantity integer,
  unit_cost numeric,
  total_cost numeric,
  stock_before integer,
  stock_after integer,
  vendor_name text,
  invoice_ref text,
  reason text,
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
    raise exception 'Invalid inventory movement page request' using errcode = '22023';
  end if;

  return query
  select m.id, m.product_id, m.product_title, m.movement_type, m.quantity,
         m.unit_cost, m.total_cost, m.stock_before, m.stock_after,
         m.vendor_name, m.invoice_ref, m.reason, m.created_at
  from (
    select ip.id, ip.product_id, p.title as product_title, 'purchase'::text as movement_type,
           ip.quantity, ip.unit_cost, ip.total_cost, null::integer as stock_before,
           null::integer as stock_after, ip.vendor_name, ip.invoice_ref,
           ip.note as reason, ip.created_at
    from public.own_inventory_purchases ip
    join public.products p on p.id = ip.product_id
    where p.supplier_id = 'own'
    union all
    select a.id, a.product_id, p.title as product_title, 'adjustment'::text as movement_type,
           a.quantity_delta as quantity, a.unit_cost_snapshot as unit_cost,
           null::numeric as total_cost, a.stock_before, a.stock_after,
           ''::text as vendor_name, ''::text as invoice_ref, a.reason, a.created_at
    from public.own_inventory_adjustments a
    join public.products p on p.id = a.product_id
    where p.supplier_id = 'own'
  ) m
  order by m.created_at desc, m.id desc
  offset p_offset
  limit p_limit;
end;
$$;

revoke all on function private.admin_get_own_inventory_movements(integer,integer)
from public, anon, authenticated;
grant execute on function private.admin_get_own_inventory_movements(integer,integer)
to authenticated;

create or replace function public.admin_get_own_inventory_movements(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid,
  product_id text,
  product_title text,
  movement_type text,
  quantity integer,
  unit_cost numeric,
  total_cost numeric,
  stock_before integer,
  stock_after integer,
  vendor_name text,
  invoice_ref text,
  reason text,
  created_at timestamptz
)
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select * from private.admin_get_own_inventory_movements($1,$2) $$;

revoke all on function public.admin_get_own_inventory_movements(integer,integer)
from public, anon;
grant execute on function public.admin_get_own_inventory_movements(integer,integer)
to authenticated;

comment on function private.admin_get_own_inventory_movements(integer,integer) is
'Paginated Own Business inventory movement ledger, combining purchase and adjustment events only for explicit Own-owned products.';
