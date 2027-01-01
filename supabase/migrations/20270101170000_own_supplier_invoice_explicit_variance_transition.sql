-- Revalidate Own supplier invoice PO/GRN evidence under row locks at Finance approval time.
-- Existing variance approval remains an explicit, reason-bearing Finance override.
create or replace function private.admin_review_own_supplier_invoice(
  p_invoice_id uuid,
  p_decision text,
  p_reason text default ''
) returns void
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_invoice own_business.supplier_invoices%rowtype;
  v_po own_business.purchase_orders%rowtype;
  v_line record;
  v_accepted integer;
  v_line_count integer:=0;
  v_evidence_matches boolean:=true;
  v_mismatch_lines jsonb:='[]'::jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance approval permission required' using errcode='42501';
  end if;
  if p_decision not in ('approve','dispute','variance') then
    raise exception 'Invalid invoice decision' using errcode='22023';
  end if;
  if p_decision in ('dispute','variance') and nullif(btrim(p_reason),'') is null then
    raise exception 'Dispute or variance reason is required' using errcode='22023';
  end if;

  select * into v_invoice
  from own_business.supplier_invoices
  where id=p_invoice_id
  for update;

  if not found or v_invoice.status not in ('matched','variance','disputed') then
    raise exception 'Invoice is not reviewable' using errcode='55000';
  end if;

  if p_decision in ('approve','variance') then
    if p_decision='variance' and v_invoice.status<>'matched' then
      raise exception 'Only a matched invoice with newly changed evidence can be moved to variance review'
        using errcode='55000';
    end if;
    -- Serialize against PO changes and GRN inspection/acceptance while evidence is read.
    select * into v_po
    from own_business.purchase_orders
    where id=v_invoice.purchase_order_id
      and vendor_id=v_invoice.vendor_id
    for update;

    if not found then
      raise exception 'Linked purchase order is missing or vendor ownership changed; approval blocked'
        using errcode='55000';
    end if;

    perform 1
    from own_business.goods_receipts gr
    where gr.purchase_order_id=v_po.id
    for share;

    for v_line in
      select ii.id as invoice_line_id,
             ii.purchase_order_item_id,
             ii.product_id,
             ii.invoiced_quantity,
             ii.unit_cost,
             poi.id as matched_po_item_id,
             poi.product_id as po_product_id,
             poi.ordered_quantity,
             poi.unit_cost as po_unit_cost
      from own_business.supplier_invoice_items ii
      left join own_business.purchase_order_items poi
        on poi.id=ii.purchase_order_item_id
       and poi.purchase_order_id=v_po.id
      where ii.invoice_id=p_invoice_id
      order by ii.id
      for share of ii
    loop
      v_line_count:=v_line_count+1;

      if v_line.matched_po_item_id is null
         or v_line.product_id is distinct from v_line.po_product_id then
        v_evidence_matches:=false;
        v_mismatch_lines:=v_mismatch_lines||jsonb_build_array(jsonb_build_object(
          'invoice_line_id',v_line.invoice_line_id,
          'reason','missing_or_inconsistent_po_link'
        ));
        continue;
      end if;

      select coalesce(sum(gri.accepted_quantity),0)::integer
      into v_accepted
      from own_business.goods_receipt_items gri
      join own_business.goods_receipts gr
        on gr.id=gri.goods_receipt_id
      where gri.purchase_order_item_id=v_line.purchase_order_item_id
        and gr.purchase_order_id=v_po.id
        and gr.status in ('accepted','partially_accepted');

      if v_line.invoiced_quantity is distinct from v_line.ordered_quantity
         or v_line.invoiced_quantity is distinct from v_accepted
         or v_line.unit_cost is distinct from v_line.po_unit_cost then
        v_evidence_matches:=false;
        v_mismatch_lines:=v_mismatch_lines||jsonb_build_array(jsonb_build_object(
          'invoice_line_id',v_line.invoice_line_id,
          'purchase_order_item_id',v_line.purchase_order_item_id,
          'invoice_quantity',v_line.invoiced_quantity,
          'po_ordered_quantity',v_line.ordered_quantity,
          'accepted_grn_quantity',v_accepted,
          'invoice_unit_cost',v_line.unit_cost,
          'po_unit_cost',v_line.po_unit_cost
        ));
      end if;
    end loop;

    if v_line_count=0 then
      raise exception 'Invoice has no persisted line evidence; approval blocked'
        using errcode='55000';
    end if;

    -- A previously matched invoice cannot be approved against changed evidence.
    -- A variance invoice keeps the established explicit-reason override workflow.
    if p_decision='approve' and not v_evidence_matches and v_invoice.status='matched' then
      raise exception 'Supplier invoice evidence is stale or mismatched. Refresh reconciliation and record a variance decision before approval. Evidence: %',
        v_mismatch_lines::text
        using errcode='55000';
    end if;

    if p_decision='variance' and v_evidence_matches then
      raise exception 'Current PO/GRN evidence is matched; a variance transition is not applicable'
        using errcode='55000';
    end if;

    if p_decision='approve' and v_invoice.status='variance'
       and nullif(btrim(p_reason),'') is null then
      raise exception 'Variance override requires an explicit reason' using errcode='22023';
    end if;
  end if;

  update own_business.supplier_invoices
  set status=case
    when p_decision='approve' then 'approved'
    when p_decision='variance' then 'variance'
    else 'disputed'
  end
  where id=p_invoice_id;

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values(
    'supplier_invoice',
    p_invoice_id,
    case
      when p_decision='approve' then 'approved'
      when p_decision='variance' then 'variance_recorded'
      else 'disputed'
    end,
    auth.uid(),
    jsonb_build_object(
      'reason',left(coalesce(p_reason,''),2000),
      'previous_status',v_invoice.status,
      'approval_evidence_rechecked',p_decision in ('approve','variance'),
      'approval_evidence_state',case
        when p_decision='dispute' then 'not_applicable'
        when v_evidence_matches then 'matched'
        when p_decision='variance' then 'variance_recorded'
        else 'variance_override'
      end,
      'mismatch_line_count',jsonb_array_length(v_mismatch_lines)
    )
  );
end;
$$;

revoke all on function private.admin_review_own_supplier_invoice(uuid,text,text)
from public,anon,authenticated;
grant execute on function private.admin_review_own_supplier_invoice(uuid,text,text)
to authenticated;

create or replace function public.admin_review_own_supplier_invoice(
  p_invoice_id uuid,
  p_decision text,
  p_reason text default ''
) returns void
language sql
security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_supplier_invoice($1,$2,$3) $$;

revoke all on function public.admin_review_own_supplier_invoice(uuid,text,text)
from public,anon;
grant execute on function public.admin_review_own_supplier_invoice(uuid,text,text)
to authenticated;

comment on function private.admin_review_own_supplier_invoice(uuid,text,text) is
'Finance-only Own supplier invoice review. Approval and explicit variance transition re-lock the linked PO and GRNs and recheck persisted invoice-to-PO and invoice-to-accepted-GRN quantities plus unit cost. Changed matched evidence can enter variance only with a Finance reason; approval of variance requires a separate explicit reason. Dispute workflow is preserved.';
