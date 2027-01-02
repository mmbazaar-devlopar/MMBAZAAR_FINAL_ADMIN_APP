-- Finance-authorized supplier credit-note recording against the immutable invoice payable snapshot.
-- The invoice amount remains immutable; credit notes are cumulative settlement facts.

alter table own_business.supplier_payables
  add column if not exists credit_note_amount numeric(16,2) not null default 0;

alter table own_business.supplier_payables
  drop column if exists outstanding_amount;

alter table own_business.supplier_payables
  add column outstanding_amount numeric(16,2)
  generated always as (amount-paid_amount-credit_note_amount) stored;

alter table own_business.supplier_payables
  drop constraint if exists supplier_payables_status_check;
alter table own_business.supplier_payables
  add constraint own_supplier_payables_status_check
  check (status in ('open','partially_paid','paid','credited','void'));

alter table own_business.supplier_payables
  add constraint own_supplier_payables_credit_note_balance_check
  check (credit_note_amount >= 0 and paid_amount + credit_note_amount <= amount);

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
  if new.credit_note_amount < old.credit_note_amount then
    raise exception 'Supplier payable credit-note amount cannot decrease'
      using errcode='55000';
  end if;
  if new.paid_amount + new.credit_note_amount > new.amount then
    raise exception 'Payments and credit notes cannot exceed the approved invoice amount'
      using errcode='23514';
  end if;
  return new;
end;
$$;

create unique index if not exists own_supplier_payable_credit_note_reference_uidx
  on own_business.supplier_payable_events(payable_id,reference)
  where event_type='credit_note' and reference<>'';

create or replace function private.admin_record_own_supplier_payable_credit_note(
  p_request_id uuid,
  p_payable_id uuid,
  p_amount numeric,
  p_credit_note_reference text,
  p_expected_credit_note_amount numeric,
  p_expected_updated_at timestamptz,
  p_reason text
) returns uuid
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_payable own_business.supplier_payables%rowtype;
  v_existing own_business.supplier_payable_events%rowtype;
  v_event_id uuid;
  v_reference text:=btrim(coalesce(p_credit_note_reference,''));
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_payable_id is null or p_amount is null
     or p_amount<=0 or p_amount<>round(p_amount,2)
     or p_expected_credit_note_amount is null or p_expected_credit_note_amount<0
     or p_expected_updated_at is null then
    raise exception 'Invalid supplier credit-note amount, snapshot or request' using errcode='22023';
  end if;
  if length(v_reference) not between 1 and 200 or length(v_reason) not between 3 and 2000 then
    raise exception 'Credit-note reference and reason are required and must be within the allowed length' using errcode='22023';
  end if;

  select * into v_payable
  from own_business.supplier_payables
  where id=p_payable_id
  for update;
  if not found then
    raise exception 'Supplier payable not found' using errcode='P0002';
  end if;

  -- Resolve exact retries before stale snapshot validation.
  select * into v_existing
  from own_business.supplier_payable_events
  where request_id=p_request_id;
  if found then
    if v_existing.payable_id<>p_payable_id
       or v_existing.event_type<>'credit_note'
       or v_existing.amount<>p_amount
       or v_existing.reference<>v_reference
       or v_existing.reason<>v_reason
       or v_existing.actor_id is distinct from auth.uid() then
      raise exception 'Credit-note request ID was already used with different note or audit data'
        using errcode='23505';
    end if;
    return v_existing.id;
  end if;

  if v_payable.credit_note_amount is distinct from p_expected_credit_note_amount
     or v_payable.updated_at is distinct from p_expected_updated_at then
    raise exception 'Supplier payable changed since it was loaded. Refresh the payable detail and submit a new credit-note request.'
      using errcode='40001';
  end if;
  if v_payable.status not in ('open','partially_paid')
     or p_amount>v_payable.outstanding_amount then
    raise exception 'Credit note exceeds the current outstanding payable balance'
      using errcode='22023';
  end if;

  insert into own_business.supplier_payable_events(
    request_id,payable_id,event_type,amount,reference,reason,actor_id,external_reference
  ) values (
    p_request_id,p_payable_id,'credit_note',p_amount,v_reference,v_reason,auth.uid(),v_reference
  ) on conflict(request_id) where request_id is not null do nothing
  returning id into v_event_id;

  if v_event_id is null then
    select * into v_existing
    from own_business.supplier_payable_events
    where request_id=p_request_id;
    if not found
       or v_existing.payable_id<>p_payable_id
       or v_existing.event_type<>'credit_note'
       or v_existing.amount<>p_amount
       or v_existing.reference<>v_reference
       or v_existing.reason<>v_reason
       or v_existing.actor_id is distinct from auth.uid() then
      raise exception 'Credit-note request ID was already used with different note or audit data'
        using errcode='23505';
    end if;
    return v_existing.id;
  end if;

  update own_business.supplier_payables set
    credit_note_amount=credit_note_amount+p_amount,
    status=case
      when paid_amount+credit_note_amount+p_amount=amount then 'credited'
      when paid_amount>0 then 'partially_paid'
      else 'open'
    end,
    updated_at=now()
  where id=p_payable_id;

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_payable',p_payable_id,'credit_note_recorded',auth.uid(),
    jsonb_build_object('event_id',v_event_id,'request_id',p_request_id,
      'amount',p_amount,'credit_note_reference',v_reference,
      'expected_credit_note_amount',p_expected_credit_note_amount,
      'expected_updated_at',p_expected_updated_at));
  return v_event_id;
end;
$$;

revoke all on function private.admin_record_own_supplier_payable_credit_note(uuid,uuid,numeric,text,numeric,timestamptz,text)
from public,anon,authenticated;
grant execute on function private.admin_record_own_supplier_payable_credit_note(uuid,uuid,numeric,text,numeric,timestamptz,text)
to authenticated;

create or replace function public.admin_record_own_supplier_payable_credit_note(
  p_request_id uuid,p_payable_id uuid,p_amount numeric,p_credit_note_reference text,
  p_expected_credit_note_amount numeric,p_expected_updated_at timestamptz,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_own_supplier_payable_credit_note($1,$2,$3,$4,$5,$6,$7) $$;
revoke all on function public.admin_record_own_supplier_payable_credit_note(uuid,uuid,numeric,text,numeric,timestamptz,text)
from public,anon;
grant execute on function public.admin_record_own_supplier_payable_credit_note(uuid,uuid,numeric,text,numeric,timestamptz,text)
to authenticated;

create or replace function private.admin_get_own_supplier_payables(
  p_status text default 'all',p_offset integer default 0,p_limit integer default 50
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance access required' using errcode='42501';
  end if;
  if p_status not in ('all','open','partially_paid','paid','credited','void')
     or p_offset<0 or p_limit not between 1 and 100 then
    raise exception 'Invalid payable page request' using errcode='22023';
  end if;
  select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc,x.id desc),'[]'::jsonb)
  into v_rows
  from (
    select p.id,p.invoice_id,p.vendor_id,p.vendor_name_snapshot,p.invoice_number_snapshot,
      p.amount,p.paid_amount,p.credit_note_amount,p.outstanding_amount,p.due_date,p.status,p.created_at,
      case when p.due_date is null or p.outstanding_amount=0 then 0
        else greatest(current_date-p.due_date,0) end as overdue_days
    from own_business.supplier_payables p
    where p_status='all' or p.status=p_status
    order by p.created_at desc,p.id desc offset p_offset limit p_limit
  ) x;
  return jsonb_build_object('items',v_rows,'total_count',(
    select count(*) from own_business.supplier_payables p where p_status='all' or p.status=p_status
  ));
end;
$$;

revoke all on function private.admin_get_own_supplier_payables(text,integer,integer)
from public,anon,authenticated;
grant execute on function private.admin_get_own_supplier_payables(text,integer,integer)
to authenticated;
create or replace function public.admin_get_own_supplier_payables(
  p_status text default 'all',p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_payables($1,$2,$3) $$;
revoke all on function public.admin_get_own_supplier_payables(text,integer,integer)
from public,anon;
grant execute on function public.admin_get_own_supplier_payables(text,integer,integer)
to authenticated;

-- Preserve the existing payment flow while deriving settlement status with credit notes.
create or replace function private.admin_record_own_supplier_payable_payment(
  p_request_id uuid,p_payable_id uuid,p_amount numeric,p_payment_channel text,
  p_expected_paid_amount numeric,p_expected_updated_at timestamptz,
  p_external_reference text default '',p_reason text default ''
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
  select * into v_payable from own_business.supplier_payables
  where id=p_payable_id for update;
  if not found then raise exception 'Supplier payable not found' using errcode='P0002'; end if;
  insert into own_business.supplier_payable_events(
    request_id,payable_id,event_type,amount,payment_channel,external_reference,reference,reason,actor_id
  ) values (
    p_request_id,p_payable_id,'payment_recorded',p_amount,v_channel,v_reference,v_reference,v_reason,auth.uid()
  ) on conflict(request_id) where request_id is not null do nothing returning id into v_event_id;
  if v_event_id is null then
    select * into v_existing from own_business.supplier_payable_events where request_id=p_request_id;
    if not found or v_existing.payable_id<>p_payable_id or v_existing.amount<>p_amount
       or v_existing.payment_channel<>v_channel or v_existing.external_reference<>v_reference
       or v_existing.reason<>v_reason or v_existing.actor_id is distinct from auth.uid() then
      raise exception 'Payment request ID was already used with different payment or audit data' using errcode='23505';
    end if;
    return v_existing.id;
  end if;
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
    status=case
      when paid_amount+p_amount+credit_note_amount=amount and credit_note_amount>0 then 'credited'
      when paid_amount+p_amount+credit_note_amount=amount then 'paid'
      when paid_amount+p_amount>0 then 'partially_paid'
      else 'open'
    end,
    updated_at=now()
  where id=p_payable_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_payable',p_payable_id,'payment_recorded',auth.uid(),
    jsonb_build_object('event_id',v_event_id,'request_id',p_request_id,'amount',p_amount,
      'channel',v_channel,'external_reference',v_reference,
      'expected_paid_amount',p_expected_paid_amount,'expected_updated_at',p_expected_updated_at));
  return v_event_id;
end;
$$;
revoke all on function private.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,numeric,timestamptz,text,text)
from public,anon,authenticated;
grant execute on function private.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,numeric,timestamptz,text,text)
to authenticated;

-- Extend the existing detail read model without changing its public signature.
create or replace function private.admin_get_own_supplier_payable_detail(p_payable_id uuid)
returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance access required' using errcode='42501';
  end if;
  select to_jsonb(p)||jsonb_build_object(
    'payment_reconciliation',(
      select jsonb_build_object(
        'payment_event_total',coalesce(sum(e.amount) filter(where e.event_type='payment_recorded'),0),
        'payment_event_count',count(*) filter(where e.event_type='payment_recorded'),
        'payment_event_delta',p.paid_amount-coalesce(sum(e.amount) filter(where e.event_type='payment_recorded'),0),
        'is_reconciled',p.paid_amount=coalesce(sum(e.amount) filter(where e.event_type='payment_recorded'),0)
      )
      from own_business.supplier_payable_events e where e.payable_id=p.id
    ),
    'credit_note_reconciliation',(
      select jsonb_build_object(
        'credit_note_event_total',coalesce(sum(e.amount) filter(where e.event_type='credit_note'),0),
        'credit_note_event_count',count(*) filter(where e.event_type='credit_note'),
        'credit_note_event_delta',p.credit_note_amount-coalesce(sum(e.amount) filter(where e.event_type='credit_note'),0),
        'is_reconciled',p.credit_note_amount=coalesce(sum(e.amount) filter(where e.event_type='credit_note'),0)
      )
      from own_business.supplier_payable_events e where e.payable_id=p.id
    ),
    'invoice_snapshot_reconciliation',(
      select jsonb_build_object(
        'state',case when i.vendor_id=p.vendor_id and i.invoice_no=p.invoice_number_snapshot
          and i.total_amount=p.amount and i.due_date is not distinct from p.due_date
          and v.legal_name=p.vendor_name_snapshot then 'reconciled' else 'mismatch' end,
        'invoice_id',i.id,'invoice_number',i.invoice_no,'vendor_name',v.legal_name,
        'amount',i.total_amount,'due_date',i.due_date,'invoice_date',i.invoice_date,'invoice_status',i.status,
        'invoice_number_matches',i.invoice_no=p.invoice_number_snapshot,
        'vendor_matches',i.vendor_id=p.vendor_id and v.legal_name=p.vendor_name_snapshot,
        'amount_matches',i.total_amount=p.amount,'due_date_matches',i.due_date is not distinct from p.due_date
      )
      from own_business.supplier_invoices i
      left join own_business.procurement_vendors v on v.id=i.vendor_id
      where i.id=p.invoice_id
    )
  ) into v_result
  from own_business.supplier_payables p where p.id=p_payable_id;
  if v_result is null then raise exception 'Supplier payable not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;
revoke all on function private.admin_get_own_supplier_payable_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_get_own_supplier_payable_detail(uuid)
to authenticated;

create or replace function public.admin_get_own_supplier_payable_detail(p_payable_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_payable_detail($1) $$;
revoke all on function public.admin_get_own_supplier_payable_detail(uuid) from public,anon;
grant execute on function public.admin_get_own_supplier_payable_detail(uuid) to authenticated;

comment on function private.admin_record_own_supplier_payable_credit_note(uuid,uuid,numeric,text,numeric,timestamptz,text) is
'Finance-only, idempotent and stale-snapshot-bound record of an already-issued supplier credit note. It reduces payable outstanding through a cumulative credit-note balance and immutable event, never changes the approved invoice amount or transfers money.';
comment on function private.admin_get_own_supplier_payable_detail(uuid) is
'Finance-authorized Own payable detail with separate full-history reconciliation for payment and supplier credit-note events plus immutable source invoice snapshot reconciliation.';
