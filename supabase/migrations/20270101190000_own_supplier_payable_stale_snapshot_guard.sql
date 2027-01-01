-- Require a Finance payment command to match the payable snapshot currently displayed.
-- Exact idempotent retries are resolved before snapshot comparison so a lost-response
-- retry returns its original event even though the first attempt advanced the balance.

drop function if exists private.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,text,text);

create function private.admin_record_own_supplier_payable_payment(
  p_request_id uuid,
  p_payable_id uuid,
  p_amount numeric,
  p_payment_channel text,
  p_expected_paid_amount numeric,
  p_expected_updated_at timestamptz,
  p_external_reference text default '',
  p_reason text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_payable own_business.supplier_payables%rowtype;
  v_existing own_business.supplier_payable_events%rowtype;
  v_event_id uuid;
  v_channel text:=lower(btrim(coalesce(p_payment_channel,'')));
  v_reference text:=btrim(coalesce(p_external_reference,''));
  v_reason text:=left(coalesce(p_reason,''),2000);
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_payable_id is null or p_amount is null
     or p_amount<=0 or p_amount<>round(p_amount,2)
     or p_expected_paid_amount is null or p_expected_paid_amount<0
     or p_expected_updated_at is null then
    raise exception 'Invalid supplier payable payment amount, snapshot or request' using errcode='22023';
  end if;
  if v_channel not in ('cash','bank','mobile_wallet','card','other') then
    raise exception 'Unsupported supplier payment channel' using errcode='22023';
  end if;
  if v_channel in ('bank','mobile_wallet','card') and v_reference='' then
    raise exception 'External transaction reference is required for this payment channel' using errcode='22023';
  end if;
  if length(v_reference)>200 or length(coalesce(p_reason,''))>2000 then
    raise exception 'Payment reference or reason is too long' using errcode='22023';
  end if;

  select * into v_payable
  from own_business.supplier_payables
  where id=p_payable_id
  for update;
  if not found then
    raise exception 'Supplier payable not found' using errcode='P0002';
  end if;

  insert into own_business.supplier_payable_events(
    request_id,payable_id,event_type,amount,payment_channel,
    external_reference,reference,reason,actor_id
  ) values (
    p_request_id,p_payable_id,'payment_recorded',p_amount,v_channel,
    v_reference,v_reference,v_reason,auth.uid()
  )
  on conflict(request_id) where request_id is not null do nothing
  returning id into v_event_id;

  if v_event_id is null then
    select * into v_existing
    from own_business.supplier_payable_events
    where request_id=p_request_id;
    if not found
       or v_existing.payable_id<>p_payable_id
       or v_existing.amount<>p_amount
       or v_existing.payment_channel<>v_channel
       or v_existing.external_reference<>v_reference
       or v_existing.reason<>v_reason
       or v_existing.actor_id is distinct from auth.uid() then
      raise exception 'Payment request ID was already used with different payment or audit data'
        using errcode='23505';
    end if;
    return v_existing.id;
  end if;

  -- The row lock serializes competing payment requests. This comparison additionally
  -- rejects a command submitted from a detail screen that has since become stale.
  if v_payable.paid_amount is distinct from p_expected_paid_amount
     or v_payable.updated_at is distinct from p_expected_updated_at then
    raise exception 'Supplier payable changed since it was loaded. Refresh the payable detail and submit a new payment request.'
      using errcode='40001';
  end if;

  if v_payable.status not in ('open','partially_paid')
     or v_payable.outstanding_amount<p_amount then
    raise exception 'Payment exceeds the current outstanding payable balance' using errcode='22023';
  end if;

  update own_business.supplier_payables set
    paid_amount=paid_amount+p_amount,
    status=case when paid_amount+p_amount=amount then 'paid' else 'partially_paid' end,
    updated_at=now()
  where id=p_payable_id;

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_payable',p_payable_id,'payment_recorded',auth.uid(),
    jsonb_build_object('event_id',v_event_id,'request_id',p_request_id,'amount',p_amount,
      'channel',v_channel,'external_reference',v_reference,
      'expected_paid_amount',p_expected_paid_amount,
      'expected_updated_at',p_expected_updated_at));
  return v_event_id;
end;
$$;

revoke all on function private.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,numeric,timestamptz,text,text)
from public,anon,authenticated;
grant execute on function private.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,numeric,timestamptz,text,text)
to authenticated;

comment on function private.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,numeric,timestamptz,text,text) is
'Finance-only Own supplier payable payment record. Serializes writes with a payable row lock, binds first-time payment submissions to the displayed paid_amount and updated_at snapshot, and resolves exact idempotent retries before stale-snapshot validation. It records an already-completed payment only; it does not initiate a transfer.';
