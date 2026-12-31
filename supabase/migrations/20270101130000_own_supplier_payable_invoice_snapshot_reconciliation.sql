-- Read-only reconciliation between the approved payable snapshot and its source supplier invoice.
-- The payable remains the immutable approved obligation; this projection only discloses later drift.

create or replace function private.admin_get_own_supplier_payable_detail(p_payable_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance access required' using errcode='42501';
  end if;

  select to_jsonb(p) || jsonb_build_object(
    'events',coalesce((
      select jsonb_agg(to_jsonb(e) order by e.created_at desc,e.id desc)
      from own_business.supplier_payable_events e
      where e.payable_id=p.id
    ),'[]'::jsonb),
    'payment_reconciliation',(
      select jsonb_build_object(
        'payment_event_total',coalesce(sum(e.amount) filter(where e.event_type='payment_recorded'),0),
        'payment_event_count',count(*) filter(where e.event_type='payment_recorded'),
        'payment_event_delta',p.paid_amount-coalesce(sum(e.amount) filter(where e.event_type='payment_recorded'),0),
        'is_reconciled',p.paid_amount=coalesce(sum(e.amount) filter(where e.event_type='payment_recorded'),0)
      )
      from own_business.supplier_payable_events e
      where e.payable_id=p.id
    ),
    'invoice_snapshot_reconciliation',(
      select jsonb_build_object(
        'state',case when
          i.vendor_id=p.vendor_id
          and i.invoice_no=p.invoice_number_snapshot
          and i.total_amount=p.amount
          and i.due_date is not distinct from p.due_date
          and v.legal_name=p.vendor_name_snapshot
          then 'reconciled' else 'mismatch' end,
        'invoice_id',i.id,
        'invoice_number',i.invoice_no,
        'vendor_name',v.legal_name,
        'amount',i.total_amount,
        'due_date',i.due_date,
        'invoice_date',i.invoice_date,
        'invoice_status',i.status,
        'invoice_number_matches',i.invoice_no=p.invoice_number_snapshot,
        'vendor_matches',i.vendor_id=p.vendor_id and v.legal_name=p.vendor_name_snapshot,
        'amount_matches',i.total_amount=p.amount,
        'due_date_matches',i.due_date is not distinct from p.due_date
      )
      from own_business.supplier_invoices i
      left join own_business.procurement_vendors v on v.id=i.vendor_id
      where i.id=p.invoice_id
    )
  )
  into v_result
  from own_business.supplier_payables p
  where p.id=p_payable_id;

  if v_result is null then
    raise exception 'Supplier payable not found' using errcode='P0002';
  end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_supplier_payable_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_get_own_supplier_payable_detail(uuid)
to authenticated;

comment on function private.admin_get_own_supplier_payable_detail(uuid) is
'Finance-authorized read-only Own supplier payable detail, immutable event history, payment-event reconciliation and source invoice versus approved payable snapshot reconciliation. No payable, invoice, payment or ledger mutation.';
