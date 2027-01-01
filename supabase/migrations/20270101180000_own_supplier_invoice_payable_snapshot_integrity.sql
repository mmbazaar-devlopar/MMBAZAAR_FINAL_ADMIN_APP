-- Restore the invoice-approval -> payable transaction after the approval-time
-- PO/GRN guard was introduced. Keep the approved invoice snapshot immutable.
create or replace function private.guard_own_supplier_payable_snapshot()
returns trigger
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op='DELETE' then
    raise exception 'Supplier payable snapshots cannot be deleted'
      using errcode='55000';
  end if;

  if new.invoice_id is distinct from old.invoice_id
     or new.vendor_id is distinct from old.vendor_id
     or new.vendor_name_snapshot is distinct from old.vendor_name_snapshot
     or new.invoice_number_snapshot is distinct from old.invoice_number_snapshot
     or new.amount is distinct from old.amount
     or new.due_date is distinct from old.due_date
     or new.created_by is distinct from old.created_by
     or new.created_at is distinct from old.created_at then
    raise exception 'Supplier payable invoice snapshot fields are immutable'
      using errcode='55000';
  end if;

  if new.paid_amount < old.paid_amount then
    raise exception 'Supplier payable paid amount cannot decrease without an approved reversal workflow'
      using errcode='55000';
  end if;

  return new;
end;
$$;

revoke all on function private.guard_own_supplier_payable_snapshot()
from public,anon,authenticated;

drop trigger if exists own_supplier_payables_snapshot_guard
  on own_business.supplier_payables;
create trigger own_supplier_payables_snapshot_guard
before update or delete on own_business.supplier_payables
for each row execute function private.guard_own_supplier_payable_snapshot();

-- Preserve the current approval-time PO/GRN revalidation and explicit variance
-- transition, while ensuring an approved invoice atomically creates exactly one
-- immutable payable snapshot and one initial invoice_approved event.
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
  v_vendor own_business.procurement_vendors%rowtype;
  v_existing own_business.supplier_payables%rowtype;
  v_payable_id uuid;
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

    -- Serialize approval against PO changes and GRN inspection/acceptance.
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

  if p_decision='approve' then
    -- Hold the vendor row while capturing its legal-name snapshot.
    select * into v_vendor
    from own_business.procurement_vendors
    where id=v_invoice.vendor_id
    for share;

    if not found then
      raise exception 'Invoice vendor not found' using errcode='P0002';
    end if;

    insert into own_business.supplier_payables(
      invoice_id,vendor_id,vendor_name_snapshot,invoice_number_snapshot,
      amount,due_date,created_by
    ) values (
      v_invoice.id,v_invoice.vendor_id,v_vendor.legal_name,v_invoice.invoice_no,
      v_invoice.total_amount,v_invoice.due_date,auth.uid()
    )
    on conflict(invoice_id) do nothing
    returning id into v_payable_id;

    if v_payable_id is not null then
      insert into own_business.supplier_payable_events(
        payable_id,event_type,amount,reference,reason,actor_id
      ) values (
        v_payable_id,'invoice_approved',v_invoice.total_amount,
        v_invoice.invoice_no,left(coalesce(p_reason,''),2000),auth.uid()
      );
    else
      select * into v_existing
      from own_business.supplier_payables
      where invoice_id=v_invoice.id
      for update;

      if not found
         or v_existing.vendor_id is distinct from v_invoice.vendor_id
         or v_existing.vendor_name_snapshot is distinct from v_vendor.legal_name
         or v_existing.invoice_number_snapshot is distinct from v_invoice.invoice_no
         or v_existing.amount is distinct from v_invoice.total_amount
         or v_existing.due_date is distinct from v_invoice.due_date then
        raise exception 'Existing payable does not match the complete approved invoice snapshot'
          using errcode='23514';
      end if;
      v_payable_id := v_existing.id;
    end if;
  end if;

  insert into own_business.procurement_audit(
    entity_type,entity_id,action,actor_id,details
  ) values (
    'supplier_invoice',
    p_invoice_id,
    case
      when p_decision='approve' then 'approved_payable_posted'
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
      'mismatch_line_count',jsonb_array_length(v_mismatch_lines),
      'payable_id',v_payable_id,
      'payable_snapshot_state',case
        when p_decision<>'approve' then 'not_applicable'
        when v_payable_id is null then 'existing_snapshot_reconciled'
        else 'created'
      end
    )
  );
end;
$$;

revoke all on function private.admin_review_own_supplier_invoice(uuid,text,text)
from public,anon,authenticated;
grant execute on function private.admin_review_own_supplier_invoice(uuid,text,text)
to authenticated;

comment on function private.admin_review_own_supplier_invoice(uuid,text,text) is
'Finance-only Own supplier invoice review. Approval and explicit variance transition re-lock the linked PO and GRNs and recheck persisted invoice-to-PO and invoice-to-accepted-GRN quantities plus unit cost. Approval atomically creates exactly one immutable invoice-linked payable snapshot and invoice_approved event; existing snapshots are compared across vendor, vendor name, invoice number, amount and due date. Variance requires a Finance reason; approval of variance requires a separate explicit reason.';
