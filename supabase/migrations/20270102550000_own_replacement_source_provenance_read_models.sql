-- Read-only replacement source lineage on GRN accepted purchase/bin reconciliation.
create or replace function private.admin_get_own_grn_purchase_bin_reconciliation(
  p_limit integer default 200,p_offset integer default 0
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_rows jsonb;
  v_accepted integer;
  v_missing_purchase integer;
  v_purchase_mismatch integer;
  v_missing_bin integer;
  v_bin_mismatch integer;
  v_accepted_qty bigint;
  v_purchase_qty bigint;
  v_bin_qty bigint;
  v_filtered_count integer;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  if p_limit is null or p_limit not between 1 and 500 or p_offset is null or p_offset<0 then
    raise exception 'Invalid GRN reconciliation page' using errcode='22023';
  end if;

  with lines as materialized (
    select
      gri.id receipt_item_id,gr.id receipt_id,gr.receipt_number,
      gr.source_replacement_shipment_id,
      rs.shipment_no replacement_shipment_number,
      rs.supplier_shipment_reference,
      rs.status replacement_shipment_status,
      rs.posted_at replacement_posted_at,
      po.id purchase_order_id,po.po_number,poi.product_id,p.title product_title,
      gri.received_quantity,gri.accepted_quantity,
      ip.id purchase_id,ip.quantity purchase_quantity,
      be.id bin_event_id,be.quantity bin_quantity,
      be.to_bin_id destination_bin_id,bin.location_code destination_bin_code,
      (coalesce(gri.accepted_quantity,0)>0 and ip.id is null) missing_purchase,
      (coalesce(gri.accepted_quantity,0)>0 and ip.id is not null
        and ip.quantity is distinct from gri.accepted_quantity) purchase_mismatch,
      (coalesce(gri.accepted_quantity,0)>0 and be.id is null) missing_bin,
      (coalesce(gri.accepted_quantity,0)>0 and be.id is not null
        and (be.quantity is distinct from gri.accepted_quantity
          or be.product_id is distinct from poi.product_id)) bin_mismatch
    from own_business.goods_receipt_items gri
    join own_business.goods_receipts gr on gr.id=gri.goods_receipt_id
    join own_business.purchase_order_items poi on poi.id=gri.purchase_order_item_id
    join own_business.purchase_orders po on po.id=gr.purchase_order_id
    join own_business.products p on p.id=poi.product_id and p.supplier_id='own'
    left join own_business.supplier_replacement_shipments rs
      on rs.id=gr.source_replacement_shipment_id
    left join own_business.inventory_purchases ip on ip.source_receipt_item_id=gri.id
    left join private.own_warehouse_bin_stock_events be
      on be.request_id=gri.id and be.event_type='allocation' and be.source_order_id is null
    left join own_business.warehouse_locations bin on bin.id=be.to_bin_id
  ),
  totals as (
    select
      count(*) filter(where coalesce(accepted_quantity,0)>0)::integer accepted_line_count,
      count(*) filter(where missing_purchase)::integer missing_purchase_count,
      count(*) filter(where purchase_mismatch)::integer purchase_mismatch_count,
      count(*) filter(where missing_bin)::integer missing_bin_count,
      count(*) filter(where bin_mismatch)::integer bin_mismatch_count,
      count(*) filter(where missing_purchase or purchase_mismatch or missing_bin or bin_mismatch)::integer mismatch_count,
      coalesce(sum(coalesce(accepted_quantity,0)),0)::bigint accepted_quantity_total,
      coalesce(sum(coalesce(purchase_quantity,0)),0)::bigint purchase_quantity_total,
      coalesce(sum(coalesce(bin_quantity,0)),0)::bigint bin_allocation_quantity_total,
      count(*) filter(where missing_purchase or purchase_mismatch or missing_bin or bin_mismatch
        or source_replacement_shipment_id is not null)::integer filtered_count
    from lines
  ),
  page as (
    select * from lines
    where missing_purchase or purchase_mismatch or missing_bin or bin_mismatch
      or source_replacement_shipment_id is not null
    order by case when missing_purchase or purchase_mismatch or missing_bin or bin_mismatch then 0 else 1 end,
      receipt_number,product_title,receipt_item_id
    limit p_limit offset p_offset
  )
  select
    coalesce(jsonb_agg(jsonb_build_object(
      'receipt_item_id',q.receipt_item_id,'receipt_id',q.receipt_id,
      'receipt_number',q.receipt_number,'purchase_order_id',q.purchase_order_id,
      'po_number',q.po_number,'product_id',q.product_id,'product_title',q.product_title,
      'received_quantity',q.received_quantity,'accepted_quantity',q.accepted_quantity,
      'purchase_quantity',q.purchase_quantity,'bin_quantity',q.bin_quantity,
      'destination_bin_id',q.destination_bin_id,'destination_bin_code',q.destination_bin_code,
      'missing_purchase',q.missing_purchase,'purchase_mismatch',q.purchase_mismatch,
      'missing_bin',q.missing_bin,'bin_mismatch',q.bin_mismatch,
      'source_replacement_shipment_id',q.source_replacement_shipment_id,
      'replacement_shipment_number',q.replacement_shipment_number,
      'supplier_shipment_reference',q.supplier_shipment_reference,
      'replacement_shipment_status',q.replacement_shipment_status,
      'replacement_posted_at',q.replacement_posted_at
    ) order by case when q.missing_purchase or q.purchase_mismatch or q.missing_bin or q.bin_mismatch then 0 else 1 end,
      q.receipt_number,q.product_title,q.receipt_item_id)
      filter(where q.receipt_item_id is not null),'[]'::jsonb),
    max(t.filtered_count)
  into v_rows,v_filtered_count
  from totals t left join page q on true
  group by t.filtered_count;

  with totals as (
    select
      count(*) filter(where coalesce(accepted_quantity,0)>0)::integer accepted_line_count,
      count(*) filter(where missing_purchase)::integer missing_purchase_count,
      count(*) filter(where purchase_mismatch)::integer purchase_mismatch_count,
      count(*) filter(where missing_bin)::integer missing_bin_count,
      count(*) filter(where bin_mismatch)::integer bin_mismatch_count,
      count(*) filter(where missing_purchase or purchase_mismatch or missing_bin or bin_mismatch)::integer mismatch_count,
      coalesce(sum(coalesce(accepted_quantity,0)),0)::bigint accepted_quantity_total,
      coalesce(sum(coalesce(purchase_quantity,0)),0)::bigint purchase_quantity_total,
      coalesce(sum(coalesce(bin_quantity,0)),0)::bigint bin_allocation_quantity_total
    from (
      select gri.accepted_quantity,ip.id purchase_id,ip.quantity purchase_quantity,
        be.id bin_event_id,be.quantity bin_quantity,
        (coalesce(gri.accepted_quantity,0)>0 and ip.id is null) missing_purchase,
        (coalesce(gri.accepted_quantity,0)>0 and ip.id is not null and ip.quantity is distinct from gri.accepted_quantity) purchase_mismatch,
        (coalesce(gri.accepted_quantity,0)>0 and be.id is null) missing_bin,
        (coalesce(gri.accepted_quantity,0)>0 and be.id is not null and
          (be.quantity is distinct from gri.accepted_quantity or be.product_id is distinct from poi.product_id)) bin_mismatch
      from own_business.goods_receipt_items gri
      join own_business.goods_receipts gr on gr.id=gri.goods_receipt_id
      join own_business.purchase_order_items poi on poi.id=gri.purchase_order_item_id
      join own_business.purchase_orders po on po.id=gr.purchase_order_id
      join own_business.products p on p.id=poi.product_id and p.supplier_id='own'
      left join own_business.inventory_purchases ip on ip.source_receipt_item_id=gri.id
      left join private.own_warehouse_bin_stock_events be
        on be.request_id=gri.id and be.event_type='allocation' and be.source_order_id is null
    ) q
  )
  select
    jsonb_build_object(
      'accepted_line_count',t.accepted_line_count,
      'mismatch_line_count',t.mismatch_count,
      'missing_purchase_line_count',t.missing_purchase_count,
      'purchase_quantity_mismatch_line_count',t.purchase_mismatch_count,
      'missing_bin_allocation_line_count',t.missing_bin_count,
      'bin_allocation_quantity_mismatch_line_count',t.bin_mismatch_count,
      'accepted_quantity_total',t.accepted_quantity_total,
      'purchase_quantity_total',t.purchase_quantity_total,
      'bin_allocation_quantity_total',t.bin_allocation_quantity_total,
      'rows',coalesce(v_rows,'[]'::jsonb),
      'has_more',coalesce(p_offset,0)+jsonb_array_length(coalesce(v_rows,'[]'::jsonb))<coalesce(v_filtered_count,0),
      'limit',p_limit,'offset',p_offset
    )
  into v_rows
  from totals t;
  return v_rows;
end;
$$;

revoke all on function private.admin_get_own_grn_purchase_bin_reconciliation(integer,integer)
from public,anon,authenticated;
grant execute on function private.admin_get_own_grn_purchase_bin_reconciliation(integer,integer)
to authenticated;

create or replace function public.admin_get_own_grn_purchase_bin_reconciliation(
  p_limit integer default 200,p_offset integer default 0
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_grn_purchase_bin_reconciliation($1,$2) $$;
revoke all on function public.admin_get_own_grn_purchase_bin_reconciliation(integer,integer)
from public,anon;
grant execute on function public.admin_get_own_grn_purchase_bin_reconciliation(integer,integer)
to authenticated;

comment on function public.admin_get_own_grn_purchase_bin_reconciliation(integer,integer) is
'Read-only GRN accepted quantity, purchase ledger and destination bin reconciliation with optional source replacement shipment lineage. Replacement rows remain visible even when all stock ledgers reconcile.';
