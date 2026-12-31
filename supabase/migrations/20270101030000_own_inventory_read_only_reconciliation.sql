-- Read-only product-level Own inventory reconciliation projection.
-- It deliberately does not infer an opening balance from incomplete movement history.
create or replace function private.admin_get_own_inventory_reconciliation()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;

  with product_ledger as (
    select
      p.id as product_id,
      p.title as product_title,
      coalesce(p.stock, 0)::integer as current_stock,
      coalesce(a.adjustment_count, 0)::bigint as adjustment_count,
      coalesce(a.latest_stock_after, null)::integer as latest_adjustment_stock_after,
      a.latest_adjustment_at,
      coalesce(ip.purchase_count, 0)::bigint as purchase_count,
      ip.latest_purchase_at
    from own_business.products p
    left join lateral (
      select count(*) as adjustment_count,
             (array_agg(x.stock_after order by x.created_at desc, x.id desc))[1] as latest_stock_after,
             max(x.created_at) as latest_adjustment_at
      from own_business.inventory_adjustments x
      where x.product_id = p.id
    ) a on true
    left join lateral (
      select count(*) as purchase_count, max(x.created_at) as latest_purchase_at
      from own_business.inventory_purchases x
      where x.product_id = p.id
    ) ip on true
  ),
  classified as (
    select *,
      case
        when adjustment_count = 0 then 'no_adjustment_anchor'
        when latest_purchase_at is not null
             and latest_purchase_at > latest_adjustment_at then 'purchase_after_anchor'
        when latest_adjustment_stock_after is distinct from current_stock then 'stock_mismatch'
        else 'anchored_match'
      end as reconciliation_status
    from product_ledger
  )
  select jsonb_build_object(
    'product_count', count(*),
    'anchored_match_count', count(*) filter (where reconciliation_status = 'anchored_match'),
    'stock_mismatch_count', count(*) filter (where reconciliation_status = 'stock_mismatch'),
    'no_adjustment_anchor_count', count(*) filter (where reconciliation_status = 'no_adjustment_anchor'),
    'purchase_after_anchor_count', count(*) filter (where reconciliation_status = 'purchase_after_anchor'),
    'opening_balance_unverified_count', count(*),
    'products', coalesce(jsonb_agg(jsonb_build_object(
      'product_id', product_id,
      'product_title', product_title,
      'current_stock', current_stock,
      'adjustment_count', adjustment_count,
      'latest_adjustment_stock_after', latest_adjustment_stock_after,
      'latest_adjustment_at', latest_adjustment_at,
      'purchase_count', purchase_count,
      'latest_purchase_at', latest_purchase_at,
      'reconciliation_status', reconciliation_status,
      'opening_balance_verified', false
    ) order by
      case reconciliation_status
        when 'stock_mismatch' then 1
        when 'purchase_after_anchor' then 2
        when 'no_adjustment_anchor' then 3
        else 4
      end,
      product_title
    ), '[]'::jsonb)
  ) into v_result
  from classified;

  return coalesce(v_result, jsonb_build_object('product_count', 0, 'products', '[]'::jsonb));
end;
$$;

revoke all on function private.admin_get_own_inventory_reconciliation()
from public, anon, authenticated;
grant execute on function private.admin_get_own_inventory_reconciliation()
to authenticated;

create or replace function public.admin_get_own_inventory_reconciliation()
returns jsonb
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select private.admin_get_own_inventory_reconciliation() $$;

revoke all on function public.admin_get_own_inventory_reconciliation()
from public, anon;
grant execute on function public.admin_get_own_inventory_reconciliation()
to authenticated;

comment on function private.admin_get_own_inventory_reconciliation() is
'Read-only Own product stock reconciliation. Adjustment snapshots anchor comparisons; opening balance is always disclosed as unverified.';
