-- Read-only Own GRN accepted quantity -> purchase ledger -> destination Bin allocation reconciliation.
create or replace function private.admin_get_own_grn_purchase_bin_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb; v_accepted integer; v_mismatch integer; v_missing_purchase integer; v_purchase_mismatch integer;
 v_missing_bin integer; v_bin_mismatch integer; v_accepted_qty bigint; v_purchase_qty bigint; v_bin_qty bigint;
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
 if p_limit is null or p_limit not between 1 and 500 or p_offset is null or p_offset<0 then
  raise exception 'Invalid GRN reconciliation page' using errcode='22023';
 end if;
 with lines as (
  select gri.id receipt_item_id,gr.id receipt_id,gr.receipt_number,po.id purchase_order_id,po.po_number,
   poi.product_id,p.title product_title,gri.received_quantity,gri.accepted_quantity,
   ip.id purchase_id,ip.quantity purchase_quantity,be.id bin_event_id,be.quantity bin_quantity,
   be.to_bin_id destination_bin_id,bin.location_code destination_bin_code,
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
  left join own_business.warehouse_locations bin on bin.id=be.to_bin_id
 )
 select count(*) filter(where coalesce(accepted_quantity,0)>0)::integer,
  count(*) filter(where missing_purchase or purchase_mismatch or missing_bin or bin_mismatch)::integer,
  count(*) filter(where missing_purchase)::integer,count(*) filter(where purchase_mismatch)::integer,
  count(*) filter(where missing_bin)::integer,count(*) filter(where bin_mismatch)::integer,
  coalesce(sum(coalesce(accepted_quantity,0)),0)::bigint,
  coalesce(sum(coalesce(purchase_quantity,0)),0)::bigint,
  coalesce(sum(coalesce(bin_quantity,0)),0)::bigint
 into v_accepted,v_mismatch,v_missing_purchase,v_purchase_mismatch,v_missing_bin,v_bin_mismatch,
  v_accepted_qty,v_purchase_qty,v_bin_qty from lines;
 with lines as (
  select gri.id receipt_item_id,gr.id receipt_id,gr.receipt_number,po.id purchase_order_id,po.po_number,
   poi.product_id,p.title product_title,gri.received_quantity,gri.accepted_quantity,
   ip.quantity purchase_quantity,be.quantity bin_quantity,be.to_bin_id destination_bin_id,
   bin.location_code destination_bin_code,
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
  left join own_business.warehouse_locations bin on bin.id=be.to_bin_id
 )
 select coalesce(jsonb_agg(jsonb_build_object(
  'receipt_item_id',q.receipt_item_id,'receipt_id',q.receipt_id,'receipt_number',q.receipt_number,
  'purchase_order_id',q.purchase_order_id,'po_number',q.po_number,'product_id',q.product_id,
  'product_title',q.product_title,'received_quantity',q.received_quantity,'accepted_quantity',q.accepted_quantity,
  'purchase_quantity',q.purchase_quantity,'bin_quantity',q.bin_quantity,
  'destination_bin_id',q.destination_bin_id,'destination_bin_code',q.destination_bin_code,
  'missing_purchase',q.missing_purchase,'purchase_mismatch',q.purchase_mismatch,
  'missing_bin',q.missing_bin,'bin_mismatch',q.bin_mismatch
 ) order by case when q.missing_purchase or q.purchase_mismatch or q.missing_bin or q.bin_mismatch then 0 else 1 end,
 q.receipt_number,q.product_title,q.receipt_item_id),'[]'::jsonb)
 into v_rows from (
  select * from lines where missing_purchase or purchase_mismatch or missing_bin or bin_mismatch
  order by case when missing_purchase or purchase_mismatch or missing_bin or bin_mismatch then 0 else 1 end,
   receipt_number,product_title,receipt_item_id limit p_limit offset p_offset
 ) q;
 return jsonb_build_object('accepted_line_count',v_accepted,'missing_purchase_line_count',v_missing_purchase,
  'purchase_quantity_mismatch_line_count',v_purchase_mismatch,'missing_bin_allocation_line_count',v_missing_bin,
  'bin_allocation_quantity_mismatch_line_count',v_bin_mismatch,'accepted_quantity_total',v_accepted_qty,
  'purchase_quantity_total',v_purchase_qty,'bin_allocation_quantity_total',v_bin_qty,
  'mismatch_line_count',v_mismatch,'has_more',p_offset+p_limit<v_mismatch,
  'rows',v_rows,'limit',p_limit,'offset',p_offset);
end $$;
revoke all on function private.admin_get_own_grn_purchase_bin_reconciliation(integer,integer) from public,anon,authenticated;
grant execute on function private.admin_get_own_grn_purchase_bin_reconciliation(integer,integer) to authenticated;
create or replace function public.admin_get_own_grn_purchase_bin_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_grn_purchase_bin_reconciliation($1,$2) $$;
revoke all on function public.admin_get_own_grn_purchase_bin_reconciliation(integer,integer) from public,anon;
grant execute on function public.admin_get_own_grn_purchase_bin_reconciliation(integer,integer) to authenticated;
