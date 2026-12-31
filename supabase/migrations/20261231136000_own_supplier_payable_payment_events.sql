-- Own supplier payable payment facts are recorded only after an external payment has actually occurred.
alter table own_business.supplier_payable_events
  add column if not exists request_id uuid,
  add column if not exists payment_channel text not null default '',
  add column if not exists external_reference text not null default '';
create unique index if not exists own_supplier_payable_events_request_uidx
  on own_business.supplier_payable_events(request_id) where request_id is not null;

create or replace function private.prevent_own_supplier_payable_event_mutation()
returns trigger language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Supplier payable events are append-only' using errcode='55000';
end;
$$;
revoke all on function private.prevent_own_supplier_payable_event_mutation() from public,anon,authenticated;
drop trigger if exists own_supplier_payable_events_immutable on own_business.supplier_payable_events;
create trigger own_supplier_payable_events_immutable
before update or delete on own_business.supplier_payable_events
for each row execute function private.prevent_own_supplier_payable_event_mutation();

create or replace function private.admin_record_own_supplier_payable_payment(
  p_request_id uuid,
  p_payable_id uuid,
  p_amount numeric,
  p_payment_channel text,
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
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or p_payable_id is null or p_amount is null
     or p_amount<=0 or p_amount<>round(p_amount,2) then
    raise exception 'Invalid supplier payable payment amount or request' using errcode='22023';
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
    p_request_id,p_payable_id,'payment_recorded',p_amount,v_channel,v_reference,v_reference,
    left(coalesce(p_reason,''),2000),auth.uid()
  ) on conflict(request_id) where request_id is not null do nothing
  returning id into v_event_id;

  if v_event_id is null then
    select * into v_existing from own_business.supplier_payable_events where request_id=p_request_id;
    if not found or v_existing.payable_id<>p_payable_id or v_existing.amount<>p_amount
       or v_existing.payment_channel<>v_channel or v_existing.external_reference<>v_reference then
      raise exception 'Payment request ID was already used with different payment data' using errcode='23505';
    end if;
    return v_existing.id;
  end if;

  if v_payable.status not in ('open','partially_paid') or v_payable.outstanding_amount<p_amount then
    raise exception 'Payment exceeds the current outstanding payable balance' using errcode='22023';
  end if;
  update own_business.supplier_payables set
    paid_amount=paid_amount+p_amount,
    status=case when paid_amount+p_amount=amount then 'paid' else 'partially_paid' end,
    updated_at=now()
  where id=p_payable_id;

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_payable',p_payable_id,'payment_recorded',auth.uid(),
    jsonb_build_object('event_id',v_event_id,'request_id',p_request_id,'amount',p_amount,'channel',v_channel,'external_reference',v_reference));
  return v_event_id;
end;
$$;

revoke all on function private.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,text,text)
from public,anon,authenticated;
grant execute on function private.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,text,text)
to authenticated;

create or replace function public.admin_record_own_supplier_payable_payment(
  p_request_id uuid,p_payable_id uuid,p_amount numeric,p_payment_channel text,
  p_external_reference text default '',p_reason text default ''
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_own_supplier_payable_payment($1,$2,$3,$4,$5,$6) $$;
revoke all on function public.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,text,text)
from public,anon;
grant execute on function public.admin_record_own_supplier_payable_payment(uuid,uuid,numeric,text,text,text)
to authenticated;
