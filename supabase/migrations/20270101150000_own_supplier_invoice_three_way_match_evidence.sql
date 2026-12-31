-- Read-only Own supplier invoice three-way-match evidence.
-- Only persisted PO-item and accepted GRN-item links are considered; no inferred receipt links.
create or replace function private.admin_get_own_supplier_invoice_match_evidence(p_invoice_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;

  select jsonb_build_object(
    'invoice_id',i.id,
    'purchase_order_id',i.purchase_order_id,
    'lines',coalesce((
      select jsonb_agg(jsonb_build_object(
        'invoice_line_id',ii.id,
        'purchase_order_item_id',ii.purchase_order_item_id,
        'product_id',ii.product_id,
        'product_title',poi.product_title_snapshot,
        'invoice_quantity',ii.invoiced_quantity,
        'po_quantity',poi.ordered_quantity,
        'accepted_quantity',coalesce(receipts.accepted_quantity,0),
        'invoice_unit_cost',ii.unit_cost,
        'po_unit_cost',poi.unit_cost,
        'po_linked',poi.id is not null,
        'quantity_matches_po',ii.invoiced_quantity=poi.ordered_quantity,
        'quantity_matches_accepted',ii.invoiced_quantity=coalesce(receipts.accepted_quantity,0),
        'unit_cost_matches_po',ii.unit_cost=poi.unit_cost,
        'state',case
          when poi.id is null then 'missing_po_link'
          when ii.invoiced_quantity>coalesce(receipts.accepted_quantity,0) then 'invoice_exceeds_accepted'
          when ii.invoiced_quantity<>poi.ordered_quantity then 'po_quantity_variance'
          when ii.unit_cost<>poi.unit_cost then 'unit_cost_variance'
          else 'matched'
        end,
        'receipts',coalesce(receipts.receipt_evidence,'[]'::jsonb)
      ) order by ii.id)
      from own_business.supplier_invoice_items ii
      left join own_business.purchase_order_items poi on poi.id=ii.purchase_order_item_id
        and poi.purchase_order_id=i.purchase_order_id
      left join lateral (
        select coalesce(sum(gri.accepted_quantity),0)::integer as accepted_quantity,
          jsonb_agg(jsonb_build_object(
            'goods_receipt_id',gr.id,
            'goods_receipt_item_id',gri.id,
            'grn_no',gr.grn_no,
            'received_quantity',gri.received_quantity,
            'accepted_quantity',gri.accepted_quantity,
            'inspection_status',gri.inspection_status
          ) order by gr.created_at,gri.id) as receipt_evidence
        from own_business.goods_receipt_items gri
        join own_business.goods_receipts gr on gr.id=gri.goods_receipt_id
        where gri.purchase_order_item_id=ii.purchase_order_item_id
          and gr.purchase_order_id=i.purchase_order_id
          and gr.status in ('accepted','partially_accepted')
      ) receipts on true
      where ii.invoice_id=i.id
    ),'[]'::jsonb)
  ) into v_result
  from own_business.supplier_invoices i
  where i.id=p_invoice_id;

  if v_result is null then
    raise exception 'Supplier invoice not found' using errcode='P0002';
  end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_supplier_invoice_match_evidence(uuid)
from public,anon,authenticated;
grant execute on function private.admin_get_own_supplier_invoice_match_evidence(uuid)
to authenticated;

create or replace function public.admin_get_own_supplier_invoice_match_evidence(p_invoice_id uuid)
returns jsonb
language sql
stable
security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_invoice_match_evidence($1) $$;

revoke all on function public.admin_get_own_supplier_invoice_match_evidence(uuid)
from public,anon;
grant execute on function public.admin_get_own_supplier_invoice_match_evidence(uuid)
to authenticated;

comment on function private.admin_get_own_supplier_invoice_match_evidence(uuid) is
'Finance/Product-authorized read-only three-way match evidence using persisted invoice-to-PO-item and PO-item-to-GRN-item links. It reports invoice quantity against PO ordered and accepted GRN quantities and unit cost against PO unit cost; no inferred links or mutations.';
