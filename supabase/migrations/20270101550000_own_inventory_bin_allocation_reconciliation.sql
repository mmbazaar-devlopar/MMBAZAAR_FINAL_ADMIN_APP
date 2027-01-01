-- Extend canonical inventory reconciliation with aggregate-vs-bin allocation overage.
create or replace function private.admin_get_own_inventory_reconciliation()
returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;

  with product_ledger as (
    select p.id product_id,p.title product_title,coalesce(p.stock,0)::integer current_stock,
      coalesce(a.adjustment_count,0)::bigint adjustment_count,
      a.latest_stock_after::integer latest_adjustment_stock_after,
      a.latest_adjustment_at,
      coalesce(ip.purchase_count,0)::bigint purchase_count,
      ip.latest_purchase_at,
      coalesce(grn.accepted_receipt_line_count,0)::bigint accepted_receipt_line_count,
      coalesce(grn.unlinked_accepted_receipt_line_count,0)::bigint unlinked_accepted_receipt_line_count,
      coalesce(bin.allocated_bin_quantity,0)::integer allocated_bin_quantity,
      greatest(coalesce(bin.allocated_bin_quantity,0)-coalesce(p.stock,0),0)::integer bin_allocation_overage
    from own_business.products p
    left join lateral (
      select count(*) adjustment_count,
        (array_agg(x.stock_after order by x.created_at desc,x.id desc))[1] latest_stock_after,
        max(x.created_at) latest_adjustment_at
      from own_business.inventory_adjustments x where x.product_id=p.id
    ) a on true
    left join lateral (
      select count(*) purchase_count,max(x.created_at) latest_purchase_at
      from own_business.inventory_purchases x where x.product_id=p.id
    ) ip on true
    left join lateral (
      select count(*) filter(where gri.accepted_quantity>0) accepted_receipt_line_count,
        count(*) filter(where gri.accepted_quantity>0 and not exists(
          select 1 from own_business.inventory_purchases ledger
          where ledger.source_receipt_item_id=gri.id
        )) unlinked_accepted_receipt_line_count
      from own_business.goods_receipt_items gri
      join own_business.purchase_order_items poi on poi.id=gri.purchase_order_item_id
      where poi.product_id=p.id
    ) grn on true
    left join lateral (
      select private.own_bin_stock_allocated_total(p.id)::integer allocated_bin_quantity
    ) bin on true
  ), classified as (
    select *,
      case
        when unlinked_accepted_receipt_line_count>0 then 'unlinked_grn_ledger'
        when adjustment_count=0 then 'no_adjustment_anchor'
        when latest_purchase_at is not null and latest_purchase_at>latest_adjustment_at then 'purchase_after_anchor'
        when latest_adjustment_stock_after is distinct from current_stock then 'stock_mismatch'
        else 'anchored_match'
      end reconciliation_status
    from product_ledger
  )
  select jsonb_build_object(
    'product_count',count(*),
    'anchored_match_count',count(*) filter(where reconciliation_status='anchored_match'),
    'stock_mismatch_count',count(*) filter(where reconciliation_status='stock_mismatch'),
    'no_adjustment_anchor_count',count(*) filter(where reconciliation_status='no_adjustment_anchor'),
    'purchase_after_anchor_count',count(*) filter(where reconciliation_status='purchase_after_anchor'),
    'unlinked_grn_ledger_count',count(*) filter(where reconciliation_status='unlinked_grn_ledger'),
    'unlinked_accepted_receipt_line_count',coalesce(sum(unlinked_accepted_receipt_line_count),0),
    'opening_balance_unverified_count',count(*),
    'bin_allocation_overage_count',count(*) filter(where bin_allocation_overage>0),
    'bin_allocation_overage_units',coalesce(sum(bin_allocation_overage),0),
    'products',coalesce(jsonb_agg(jsonb_build_object(
      'product_id',product_id,'product_title',product_title,'current_stock',current_stock,
      'adjustment_count',adjustment_count,'latest_adjustment_stock_after',latest_adjustment_stock_after,
      'latest_adjustment_at',latest_adjustment_at,'purchase_count',purchase_count,
      'latest_purchase_at',latest_purchase_at,
      'accepted_receipt_line_count',accepted_receipt_line_count,
      'unlinked_accepted_receipt_line_count',unlinked_accepted_receipt_line_count,
      'allocated_bin_quantity',allocated_bin_quantity,
      'bin_allocation_overage',bin_allocation_overage,
      'reconciliation_status',reconciliation_status,'opening_balance_verified',false
    ) order by case reconciliation_status
      when 'stock_mismatch' then 1 when 'unlinked_grn_ledger' then 2
      when 'purchase_after_anchor' then 3 when 'no_adjustment_anchor' then 4 else 5 end,
      case when bin_allocation_overage>0 then 0 else 1 end,
      product_title),'[]'::jsonb)
  ) into v_result
  from classified;
  return coalesce(v_result,jsonb_build_object(
    'product_count',0,'bin_allocation_overage_count',0,
    'bin_allocation_overage_units',0,'products','[]'::jsonb
  ));
end;
$$;

revoke all on function private.admin_get_own_inventory_reconciliation()
from public,anon,authenticated;
grant execute on function private.admin_get_own_inventory_reconciliation()
to authenticated;

comment on function private.admin_get_own_inventory_reconciliation() is
'Read-only Own inventory reconciliation across aggregate stock, purchase/adjustment anchors, GRN provenance and total Bin allocation overage.';
