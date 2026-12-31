-- Read-only reconciliation between payable balances and immutable recorded-payment events.
-- This adds disclosure to the existing Finance-authorized payable detail RPC only.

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
'Finance-authorized read-only Own supplier payable detail, append-only event history and paid-balance versus recorded-payment-event reconciliation. No payable or ledger mutation.';
