-- Explicit Finance reconciliation: an accepted buyer debit note is settled only when
-- a matching supplier-issued credit note is recorded against the same supplier payable.

alter table own_business.supplier_payable_events
  add column if not exists supplier_debit_note_id uuid
  references own_business.supplier_debit_notes(id) on delete restrict;

create unique index if not exists own_supplier_payable_event_debit_note_uidx
  on own_business.supplier_payable_events(supplier_debit_note_id)
  where supplier_debit_note_id is not null;

create table if not exists own_business.supplier_debit_note_payable_reconciliations (
  id uuid primary key default gen_random_uuid(),
  debit_note_id uuid not null unique references own_business.supplier_debit_notes(id) on delete restrict,
  payable_id uuid not null references own_business.supplier_payables(id) on delete restrict,
  payable_event_id uuid not null unique references own_business.supplier_payable_events(id) on delete restrict,
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  amount numeric(16,2) not null check (amount>0),
  currency_code text not null default 'BDT' check (currency_code='BDT'),
  supplier_credit_note_reference text not null check (length(btrim(supplier_credit_note_reference)) between 1 and 200),
  reason text not null check (length(btrim(reason)) between 3 and 2000),
  evidence_snapshot jsonb not null,
  reconciled_by uuid not null references auth.users(id),
  reconciled_at timestamptz not null default now()
);
create index if not exists own_supplier_debit_note_reconciliation_payable_idx
  on own_business.supplier_debit_note_payable_reconciliations(payable_id,reconciled_at desc);

alter table own_business.supplier_debit_note_payable_reconciliations enable row level security;
revoke all on own_business.supplier_debit_note_payable_reconciliations
from public,anon,authenticated;

create or replace function private.prevent_own_supplier_debit_note_reconciliation_mutation()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Supplier debit-note payable reconciliations are immutable' using errcode='55000';
end;
$$;
revoke all on function private.prevent_own_supplier_debit_note_reconciliation_mutation()
from public,anon,authenticated;
drop trigger if exists own_supplier_debit_note_reconciliation_immutable
  on own_business.supplier_debit_note_payable_reconciliations;
create trigger own_supplier_debit_note_reconciliation_immutable
before update or delete on own_business.supplier_debit_note_payable_reconciliations
for each row execute function private.prevent_own_supplier_debit_note_reconciliation_mutation();

create or replace function private.admin_reconcile_own_supplier_debit_note_to_payable(
  p_debit_note_id uuid,
  p_payable_id uuid,
  p_supplier_credit_note_reference text,
  p_expected_payable_credit_note_amount numeric,
  p_expected_payable_updated_at timestamptz,
  p_expected_debit_note_updated_at timestamptz,
  p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_note own_business.supplier_debit_notes%rowtype;
  v_payable own_business.supplier_payables%rowtype;
  v_existing own_business.supplier_debit_note_payable_reconciliations%rowtype;
  v_event_id uuid;
  v_reference text:=btrim(coalesce(p_supplier_credit_note_reference,''));
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_debit_note_id is null or p_payable_id is null
     or p_expected_payable_credit_note_amount is null
     or p_expected_payable_credit_note_amount<0
     or p_expected_payable_updated_at is null or p_expected_debit_note_updated_at is null
     or length(v_reference) not between 1 and 200
     or length(v_reason) not between 3 and 2000 then
    raise exception 'Debit note, payable, supplier credit-note reference, reason and current snapshots are required'
      using errcode='22023';
  end if;

  select * into v_note from own_business.supplier_debit_notes
  where id=p_debit_note_id for update;
  if not found then raise exception 'Supplier debit note not found' using errcode='P0002'; end if;

  select * into v_existing
  from own_business.supplier_debit_note_payable_reconciliations
  where debit_note_id=p_debit_note_id;
  if found then
    if v_existing.payable_id<>p_payable_id
       or v_existing.amount<>v_note.amount
       or v_existing.supplier_credit_note_reference<>v_reference
       or v_existing.reason<>v_reason then
      raise exception 'Supplier debit note is already reconciled with different accounting evidence'
        using errcode='23505';
    end if;
    return v_existing.payable_event_id;
  end if;

  select * into v_payable from own_business.supplier_payables
  where id=p_payable_id for update;
  if not found then raise exception 'Supplier payable not found' using errcode='P0002'; end if;
  if v_note.status<>'accepted' then
    raise exception 'Supplier debit note must be accepted by the supplier before payable reconciliation'
      using errcode='55000';
  end if;
  if v_note.updated_at is distinct from p_expected_debit_note_updated_at
     or v_payable.updated_at is distinct from p_expected_payable_updated_at
     or v_payable.credit_note_amount is distinct from p_expected_payable_credit_note_amount then
    raise exception 'Debit note or payable changed since it was loaded. Refresh and retry.'
      using errcode='40001';
  end if;
  if v_note.vendor_id<>v_payable.vendor_id then
    raise exception 'Supplier debit note and payable must belong to the same supplier'
      using errcode='22023';
  end if;
  if v_payable.status not in ('open','partially_paid') then
    raise exception 'Only open or partially paid supplier payables can receive a debit-note reconciliation'
      using errcode='55000';
  end if;
  if v_note.currency_code<>'BDT' or v_note.amount>v_payable.outstanding_amount then
    raise exception 'Debit-note amount exceeds payable outstanding or uses an unsupported currency'
      using errcode='22023';
  end if;
  if exists (
    select 1 from own_business.supplier_payable_events
    where supplier_debit_note_id=p_debit_note_id
  ) then
    raise exception 'This debit note already has a payable credit-note event'
      using errcode='23505';
  end if;

  insert into own_business.supplier_payable_events(
    request_id,payable_id,event_type,amount,reference,external_reference,
    reason,actor_id,supplier_debit_note_id
  ) values (
    gen_random_uuid(),p_payable_id,'credit_note',v_note.amount,v_reference,v_reference,
    v_reason,auth.uid(),p_debit_note_id
  ) returning id into v_event_id;

  update own_business.supplier_payables set
    credit_note_amount=credit_note_amount+v_note.amount,
    status=case
      when paid_amount+credit_note_amount+v_note.amount=amount then 'credited'
      when paid_amount>0 then 'partially_paid'
      else 'open'
    end,
    updated_at=now()
  where id=p_payable_id;

  insert into own_business.supplier_debit_note_payable_reconciliations(
    debit_note_id,payable_id,payable_event_id,vendor_id,amount,currency_code,
    supplier_credit_note_reference,reason,evidence_snapshot,reconciled_by
  ) values (
    p_debit_note_id,p_payable_id,v_event_id,v_note.vendor_id,v_note.amount,'BDT',
    v_reference,v_reason,
    v_note.evidence_snapshot||jsonb_build_object(
      'debit_note_id',v_note.id,'debit_note_number',v_note.debit_note_no,
      'supplier_payable_id',v_payable.id,'supplier_invoice_number',v_payable.invoice_number_snapshot,
      'supplier_credit_note_reference',v_reference,'reconciled_amount',v_note.amount
    ),
    auth.uid()
  );

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_debit_note',p_debit_note_id,'debit_note_reconciled_to_payable',auth.uid(),
    jsonb_build_object('payable_id',p_payable_id,'payable_event_id',v_event_id,
      'supplier_credit_note_reference',v_reference,'amount',v_note.amount,'reason',v_reason));
  return v_event_id;
end;
$$;

create or replace function private.admin_get_own_supplier_debit_notes(
  p_offset integer default 0,p_limit integer default 50
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb; v_total integer; v_returned integer;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance access required' using errcode='42501';
  end if;
  if coalesce(p_offset,0)<0 or coalesce(p_offset,0)>1000000
     or p_limit is null or p_limit not between 1 and 100 then
    raise exception 'Invalid supplier debit-note page request' using errcode='22023';
  end if;
  with page as materialized (
    select d.*,
      (select jsonb_build_object(
        'event_type',e.event_type,'reason',e.reason,
        'supplier_reference',e.supplier_reference,'supplier_response',e.supplier_response,
        'created_at',e.created_at
      ) from own_business.supplier_debit_note_events e
        where e.debit_note_id=d.id order by e.created_at desc,e.id desc limit 1) as latest_event,
      (select jsonb_build_object(
        'payable_id',r.payable_id,'invoice_number',p.invoice_number_snapshot,
        'supplier_credit_note_reference',r.supplier_credit_note_reference,
        'amount',r.amount,'reconciled_at',r.reconciled_at
      ) from own_business.supplier_debit_note_payable_reconciliations r
        join own_business.supplier_payables p on p.id=r.payable_id
        where r.debit_note_id=d.id) as payable_reconciliation
    from own_business.supplier_debit_notes d
    order by d.issued_at desc,d.id desc
    offset p_offset limit p_limit
  )
  select coalesce(jsonb_agg(to_jsonb(page) order by page.issued_at desc,page.id desc),'[]'::jsonb),
    (select count(*)::integer from own_business.supplier_debit_notes),
    (select count(*)::integer from page)
  into v_items,v_total,v_returned from page;
  return jsonb_build_object('items',coalesce(v_items,'[]'::jsonb),
    'total_count',coalesce(v_total,0),'has_more',coalesce(p_offset,0)+coalesce(v_returned,0)<coalesce(v_total,0),
    'next_offset',coalesce(p_offset,0)+coalesce(v_returned,0));
end;
$$;

create or replace function private.admin_get_own_supplier_debit_note_detail(p_debit_note_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance access required' using errcode='42501';
  end if;
  select to_jsonb(d)||jsonb_build_object(
    'payable_reconciliation',(
      select jsonb_build_object(
        'payable_id',r.payable_id,'invoice_number',p.invoice_number_snapshot,
        'supplier_credit_note_reference',r.supplier_credit_note_reference,
        'amount',r.amount,'reconciled_at',r.reconciled_at
      ) from own_business.supplier_debit_note_payable_reconciliations r
      join own_business.supplier_payables p on p.id=r.payable_id
      where r.debit_note_id=d.id
    ),
    'events',coalesce((
      select jsonb_agg(to_jsonb(e) order by e.created_at asc,e.id asc)
      from (
        select * from own_business.supplier_debit_note_events
        where debit_note_id=d.id order by created_at desc,id desc limit 50
      ) e
    ),'[]'::jsonb),
    'events_has_more',(select count(*)>50 from own_business.supplier_debit_note_events e where e.debit_note_id=d.id)
  ) into v_result
  from own_business.supplier_debit_notes d where d.id=p_debit_note_id;
  if v_result is null then raise exception 'Supplier debit note not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_reconcile_own_supplier_debit_note_to_payable(uuid,uuid,text,numeric,timestamptz,timestamptz,text)
from public,anon,authenticated;
grant execute on function private.admin_reconcile_own_supplier_debit_note_to_payable(uuid,uuid,text,numeric,timestamptz,timestamptz,text)
to authenticated;
create or replace function public.admin_reconcile_own_supplier_debit_note_to_payable(
  p_debit_note_id uuid,p_payable_id uuid,p_supplier_credit_note_reference text,
  p_expected_payable_credit_note_amount numeric,p_expected_payable_updated_at timestamptz,
  p_expected_debit_note_updated_at timestamptz,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_reconcile_own_supplier_debit_note_to_payable($1,$2,$3,$4,$5,$6,$7) $$;
revoke all on function public.admin_reconcile_own_supplier_debit_note_to_payable(uuid,uuid,text,numeric,timestamptz,timestamptz,text)
from public,anon;
grant execute on function public.admin_reconcile_own_supplier_debit_note_to_payable(uuid,uuid,text,numeric,timestamptz,timestamptz,text)
to authenticated;

comment on function private.admin_reconcile_own_supplier_debit_note_to_payable(uuid,uuid,text,numeric,timestamptz,timestamptz,text) is
'Finance-only one-time reconciliation of an accepted buyer-issued supplier debit note to a same-vendor supplier payable using an explicit supplier-issued credit-note reference and exact amount. Creates a linked immutable payable credit-note event; never creates a payment or stock movement.';
