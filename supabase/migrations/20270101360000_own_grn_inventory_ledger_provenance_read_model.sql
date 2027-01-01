-- Read-only provenance from each Own GRN receipt line to its canonical inventory purchase ledger row.
-- A stock posting is shown only when the unique source_receipt_item_id link exists.
create or replace function private.admin_get_own_goods_receipt_detail(p_goods_receipt_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;

  select to_jsonb(gr)||jsonb_build_object(
    'items',coalesce((
      select jsonb_agg(jsonb_build_object(
        'id',gri.id,
        'purchase_order_item_id',gri.purchase_order_item_id,
        'product_id',poi.product_id,
        'product_title',poi.product_title_snapshot,
        'received_quantity',gri.received_quantity,
        'accepted_quantity',gri.accepted_quantity,
        'rejected_quantity',gri.rejected_quantity,
        'inspection_status',gri.inspection_status,
        'inspection_note',gri.inspection_note,
        'inspected_by',gri.inspected_by,
        'inspected_at',gri.inspected_at,
        'inventory_posting',case when ip.id is null then null else jsonb_build_object(
          'id',ip.id,
          'quantity',ip.quantity,
          'unit_cost',ip.unit_cost,
          'total_cost',ip.total_cost,
          'vendor_name',ip.vendor_name,
          'invoice_ref',ip.invoice_ref,
          'note',ip.note,
          'created_by',ip.created_by,
          'created_at',ip.created_at
        ) end
      ) order by poi.product_title_snapshot,gri.id)
      from own_business.goods_receipt_items gri
      join own_business.purchase_order_items poi
        on poi.id=gri.purchase_order_item_id
      left join own_business.inventory_purchases ip
        on ip.source_receipt_item_id=gri.id
      where gri.goods_receipt_id=gr.id
    ),'[]'::jsonb)
  ) into v_result
  from own_business.goods_receipts gr
  where gr.id=p_goods_receipt_id;

  if v_result is null then
    raise exception 'Goods receipt not found' using errcode='P0002';
  end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_goods_receipt_detail(uuid)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_goods_receipt_detail(uuid)
  to authenticated;

create or replace function public.admin_get_own_goods_receipt_detail(p_goods_receipt_id uuid)
returns jsonb
language sql
stable
security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_goods_receipt_detail($1) $$;

revoke all on function public.admin_get_own_goods_receipt_detail(uuid)
  from public,anon;
grant execute on function public.admin_get_own_goods_receipt_detail(uuid)
  to authenticated;

comment on function public.admin_get_own_goods_receipt_detail(uuid) is
'Returns Own GRN detail and exact read-only inventory purchase ledger provenance for each receipt line, joined only by the unique source_receipt_item_id reference. Missing ledger links remain explicitly unposted.';
