-- Read-only Own supplier discrepancy queue for rejected GRN quantities and invoice three-way-match variances.
-- All links are sourced from persisted PO-item / GRN-item / invoice-item foreign keys.

create or replace function private.admin_get_own_supplier_discrepancy_page(
  p_offset integer default 0,
  p_limit integer default 50
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_limit integer:=least(greatest(coalesce(p_limit,50),1),100);
  v_offset integer:=greatest(coalesce(p_offset,0),0);
  v_items jsonb;
  v_total integer;
  v_returned integer;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  if v_offset>1000000 then
    raise exception 'Supplier discrepancy page offset is out of range' using errcode='22023';
  end if;

  with discrepancy_rows as materialized (
    select
      jsonb_build_object(
        'kind','grn_rejected',
        'source_id',gr.id,
        'line_id',gri.id,
        'source_reference',gr.grn_no,
        'vendor_name',v.legal_name,
        'purchase_order_id',po.id,
        'purchase_order_number',po.po_no,
        'goods_receipt_id',gr.id,
        'goods_receipt_number',gr.grn_no,
        'supplier_invoice_id',null,
        'supplier_invoice_number',null,
        'invoice_status',null,
        'product_id',poi.product_id,
        'product_title',poi.product_title_snapshot,
        'received_quantity',gri.received_quantity,
        'accepted_quantity',gri.accepted_quantity,
        'rejected_quantity',gri.rejected_quantity,
        'invoice_quantity',null,
        'ordered_quantity',poi.ordered_quantity,
        'invoice_unit_cost',null,
        'purchase_order_unit_cost',poi.unit_cost,
        'discrepancy_code','grn_rejected_quantity',
        'inspection_status',gri.inspection_status,
        'inspection_note',coalesce(gri.inspection_note,''),
        'inspection_sample_size',gri.inspection_sample_size,
        'inspection_sample_basis',gri.inspection_sample_basis,
        'inspection_checklist',coalesce(gri.inspection_checklist,'[]'::jsonb),
        'receipt_evidence',jsonb_build_array(jsonb_build_object(
          'goods_receipt_id',gr.id,'goods_receipt_number',gr.grn_no,
          'goods_receipt_item_id',gri.id,'received_quantity',gri.received_quantity,
          'accepted_quantity',gri.accepted_quantity,'rejected_quantity',gri.rejected_quantity,
          'inspection_status',gri.inspection_status
        ))
      ) as item,
      coalesce(gri.inspected_at,gr.created_at) as occurred_at,
      gr.id as source_sort_id,
      gri.id as line_sort_id
    from own_business.goods_receipt_items gri
    join own_business.goods_receipts gr on gr.id=gri.goods_receipt_id
    join own_business.purchase_orders po on po.id=gr.purchase_order_id
    join own_business.procurement_vendors v on v.id=po.vendor_id
    join own_business.purchase_order_items poi on poi.id=gri.purchase_order_item_id
      and poi.purchase_order_id=po.id
    where coalesce(gri.rejected_quantity,0)>0

    union all

    select
      jsonb_build_object(
        'kind','invoice_variance',
        'source_id',i.id,
        'line_id',ii.id,
        'source_reference',i.invoice_no,
        'vendor_name',v.legal_name,
        'purchase_order_id',po.id,
        'purchase_order_number',po.po_no,
        'goods_receipt_id',null,
        'goods_receipt_number',null,
        'supplier_invoice_id',i.id,
        'supplier_invoice_number',i.invoice_no,
        'invoice_status',i.status,
        'product_id',coalesce(poi.product_id,ii.product_id),
        'product_title',coalesce(poi.product_title_snapshot,ii.product_id::text),
        'received_quantity',coalesce(receipts.received_quantity,0),
        'accepted_quantity',coalesce(receipts.accepted_quantity,0),
        'rejected_quantity',coalesce(receipts.rejected_quantity,0),
        'invoice_quantity',ii.invoiced_quantity,
        'ordered_quantity',poi.ordered_quantity,
        'invoice_unit_cost',ii.unit_cost,
        'purchase_order_unit_cost',poi.unit_cost,
        'discrepancy_code',case
          when poi.id is null then 'missing_po_link'
          when ii.product_id is distinct from poi.product_id then 'product_link_mismatch'
          when ii.invoiced_quantity>coalesce(receipts.accepted_quantity,0) then 'invoice_exceeds_accepted'
          when ii.invoiced_quantity<>poi.ordered_quantity then 'po_quantity_variance'
          when ii.unit_cost<>poi.unit_cost then 'unit_cost_variance'
          else 'matched'
        end,
        'inspection_status',null,
        'inspection_note','',
        'inspection_sample_size',null,
        'inspection_sample_basis',null,
        'inspection_checklist','[]'::jsonb,
        'receipt_evidence',coalesce(receipts.receipt_evidence,'[]'::jsonb)
      ) as item,
      i.created_at as occurred_at,
      i.id as source_sort_id,
      ii.id as line_sort_id
    from own_business.supplier_invoice_items ii
    join own_business.supplier_invoices i on i.id=ii.invoice_id
    join own_business.purchase_orders po on po.id=i.purchase_order_id and po.vendor_id=i.vendor_id
    join own_business.procurement_vendors v on v.id=i.vendor_id
    left join own_business.purchase_order_items poi
      on poi.id=ii.purchase_order_item_id and poi.purchase_order_id=po.id
    left join lateral (
      select
        coalesce(sum(gri.received_quantity),0)::integer as received_quantity,
        coalesce(sum(gri.accepted_quantity),0)::integer as accepted_quantity,
        coalesce(sum(gri.rejected_quantity),0)::integer as rejected_quantity,
        coalesce(jsonb_agg(jsonb_build_object(
          'goods_receipt_id',gr.id,'goods_receipt_number',gr.grn_no,
          'goods_receipt_item_id',gri.id,'received_quantity',gri.received_quantity,
          'accepted_quantity',gri.accepted_quantity,'rejected_quantity',gri.rejected_quantity,
          'inspection_status',gri.inspection_status
        ) order by gr.created_at,gri.id),'[]'::jsonb) as receipt_evidence
      from own_business.goods_receipt_items gri
      join own_business.goods_receipts gr on gr.id=gri.goods_receipt_id
      where gri.purchase_order_item_id=ii.purchase_order_item_id
        and gr.purchase_order_id=po.id
        and gr.status in ('accepted','partially_accepted','rejected')
    ) receipts on true
    where poi.id is null
       or ii.product_id is distinct from poi.product_id
       or ii.invoiced_quantity is distinct from poi.ordered_quantity
       or ii.invoiced_quantity is distinct from coalesce(receipts.accepted_quantity,0)
       or ii.unit_cost is distinct from poi.unit_cost
  ), page as materialized (
    select * from discrepancy_rows
    order by occurred_at desc,source_sort_id desc,line_sort_id desc
    offset v_offset limit v_limit
  )
  select
    coalesce(jsonb_agg(page.item order by page.occurred_at desc,page.source_sort_id desc,page.line_sort_id desc),'[]'::jsonb),
    (select count(*)::integer from discrepancy_rows),
    (select count(*)::integer from page)
  into v_items,v_total,v_returned
  from page;

  return jsonb_build_object(
    'items',coalesce(v_items,'[]'::jsonb),
    'total_count',coalesce(v_total,0),
    'has_more',v_offset+coalesce(v_returned,0)<coalesce(v_total,0),
    'next_offset',v_offset+coalesce(v_returned,0)
  );
end;
$$;

revoke all on function private.admin_get_own_supplier_discrepancy_page(integer,integer)
from public,anon,authenticated;
grant execute on function private.admin_get_own_supplier_discrepancy_page(integer,integer)
to authenticated;

create or replace function public.admin_get_own_supplier_discrepancy_page(
  p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_discrepancy_page($1,$2) $$;
revoke all on function public.admin_get_own_supplier_discrepancy_page(integer,integer)
from public,anon;
grant execute on function public.admin_get_own_supplier_discrepancy_page(integer,integer)
to authenticated;

comment on function private.admin_get_own_supplier_discrepancy_page(integer,integer) is
'Finance/Product-authorized read-only Own supplier discrepancy queue. It joins rejected GRN lines and invoice three-way-match variances through persisted PO/GRN/invoice item identities, returns bounded pages and evidence, and never creates claims, debit notes, payable changes or stock movements.';
