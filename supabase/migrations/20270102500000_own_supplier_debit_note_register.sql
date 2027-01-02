-- Finance-controlled buyer-issued supplier debit-note register.
-- A debit note can be issued only from an accepted supplier claim; no payable or stock posting occurs here.

create table if not exists own_business.supplier_debit_notes (
  id uuid primary key default gen_random_uuid(),
  debit_note_no text not null unique default (
    'DN-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,12))
  ),
  claim_id uuid not null unique references own_business.supplier_claims(id) on delete restrict,
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  vendor_name_snapshot text not null,
  source_reference text not null,
  document_reference text not null,
  amount numeric(16,2) not null check (amount>0),
  currency_code text not null default 'BDT' check (currency_code='BDT'),
  reason text not null check (length(btrim(reason)) between 3 and 2000),
  evidence_snapshot jsonb not null,
  status text not null default 'issued'
    check (status in ('issued','acknowledged','disputed','accepted','rejected','closed')),
  supplier_reference text not null default '',
  supplier_response text not null default '',
  issued_by uuid not null references auth.users(id),
  issued_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists own_supplier_debit_notes_status_issued_idx
  on own_business.supplier_debit_notes(status,issued_at desc,id desc);
create unique index if not exists own_supplier_debit_notes_vendor_reference_uidx
  on own_business.supplier_debit_notes(vendor_id,document_reference);

create table if not exists own_business.supplier_debit_note_events (
  id uuid primary key default gen_random_uuid(),
  debit_note_id uuid not null references own_business.supplier_debit_notes(id) on delete restrict,
  event_type text not null check (event_type in (
    'debit_note_issued','supplier_acknowledged','supplier_disputed',
    'supplier_accepted','supplier_rejected','debit_note_closed'
  )),
  previous_status text,
  next_status text not null,
  reason text not null,
  supplier_reference text not null default '',
  supplier_response text not null default '',
  actor_id uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_supplier_debit_note_events_note_idx
  on own_business.supplier_debit_note_events(debit_note_id,created_at desc,id desc);

alter table own_business.supplier_debit_notes enable row level security;
alter table own_business.supplier_debit_note_events enable row level security;
revoke all on own_business.supplier_debit_notes,own_business.supplier_debit_note_events
from public,anon,authenticated;

create or replace function private.guard_own_supplier_debit_note_snapshot()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op='DELETE' then
    raise exception 'Supplier debit notes cannot be deleted' using errcode='55000';
  end if;
  if new.id is distinct from old.id
     or new.debit_note_no is distinct from old.debit_note_no
     or new.claim_id is distinct from old.claim_id
     or new.vendor_id is distinct from old.vendor_id
     or new.vendor_name_snapshot is distinct from old.vendor_name_snapshot
     or new.source_reference is distinct from old.source_reference
     or new.document_reference is distinct from old.document_reference
     or new.amount is distinct from old.amount
     or new.currency_code is distinct from old.currency_code
     or new.reason is distinct from old.reason
     or new.evidence_snapshot is distinct from old.evidence_snapshot
     or new.issued_by is distinct from old.issued_by
     or new.issued_at is distinct from old.issued_at then
    raise exception 'Supplier debit note issuance and evidence fields are immutable'
      using errcode='55000';
  end if;
  return new;
end;
$$;
revoke all on function private.guard_own_supplier_debit_note_snapshot()
from public,anon,authenticated;
drop trigger if exists own_supplier_debit_note_snapshot_guard
  on own_business.supplier_debit_notes;
create trigger own_supplier_debit_note_snapshot_guard
before update or delete on own_business.supplier_debit_notes
for each row execute function private.guard_own_supplier_debit_note_snapshot();

create or replace function private.prevent_own_supplier_debit_note_event_mutation()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Supplier debit-note events are append-only' using errcode='55000';
end;
$$;
revoke all on function private.prevent_own_supplier_debit_note_event_mutation()
from public,anon,authenticated;
drop trigger if exists own_supplier_debit_note_events_immutable
  on own_business.supplier_debit_note_events;
create trigger own_supplier_debit_note_events_immutable
before update or delete on own_business.supplier_debit_note_events
for each row execute function private.prevent_own_supplier_debit_note_event_mutation();

create or replace function private.admin_create_own_supplier_debit_note(
  p_claim_id uuid,p_amount numeric,p_document_reference text,
  p_reason text,p_expected_claim_updated_at timestamptz
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_claim own_business.supplier_claims%rowtype;
  v_existing own_business.supplier_debit_notes%rowtype;
  v_note_id uuid;
  v_reference text:=btrim(coalesce(p_document_reference,''));
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required to issue a supplier debit note' using errcode='42501';
  end if;
  if p_claim_id is null or p_amount is null or p_amount<=0 or p_amount<>round(p_amount,2)
     or p_expected_claim_updated_at is null
     or length(v_reference) not between 1 and 200
     or length(v_reason) not between 3 and 2000 then
    raise exception 'A positive BDT amount, document reference, reason and current claim snapshot are required'
      using errcode='22023';
  end if;
  select * into v_claim from own_business.supplier_claims
  where id=p_claim_id for update;
  if not found then raise exception 'Supplier claim not found' using errcode='P0002'; end if;

  select * into v_existing from own_business.supplier_debit_notes
  where claim_id=p_claim_id;
  if found then
    if v_existing.amount<>p_amount or v_existing.document_reference<>v_reference
       or v_existing.reason<>v_reason then
      raise exception 'An issued debit note already exists for this claim with different issuance data'
        using errcode='23505';
    end if;
    return v_existing.id;
  end if;

  if v_claim.status<>'accepted' then
    raise exception 'A supplier debit note can be issued only from an accepted supplier claim'
      using errcode='55000';
  end if;
  if v_claim.updated_at is distinct from p_expected_claim_updated_at then
    raise exception 'Supplier claim changed since it was loaded. Refresh and retry.'
      using errcode='40001';
  end if;

  insert into own_business.supplier_debit_notes(
    claim_id,vendor_id,vendor_name_snapshot,source_reference,document_reference,
    amount,currency_code,reason,evidence_snapshot,status,issued_by
  ) values (
    v_claim.id,v_claim.vendor_id,v_claim.vendor_name_snapshot,v_claim.source_reference,
    v_reference,p_amount,'BDT',v_reason,
    v_claim.evidence_snapshot||jsonb_build_object(
      'supplier_claim_id',v_claim.id,'supplier_claim_number',v_claim.claim_no,
      'supplier_claim_reason',v_claim.reason,'supplier_claim_status',v_claim.status
    ),
    'issued',auth.uid()
  ) returning id into v_note_id;

  insert into own_business.supplier_debit_note_events(
    debit_note_id,event_type,previous_status,next_status,reason,actor_id
  ) values (v_note_id,'debit_note_issued',null,'issued',v_reason,auth.uid());

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_debit_note',v_note_id,'debit_note_issued',auth.uid(),
    jsonb_build_object('claim_id',v_claim.id,'amount',p_amount,
      'currency_code','BDT','document_reference',v_reference));
  return v_note_id;
end;
$$;

create or replace function private.admin_transition_own_supplier_debit_note(
  p_debit_note_id uuid,p_target_status text,p_supplier_reference text,
  p_supplier_response text,p_reason text,p_expected_updated_at timestamptz
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_note own_business.supplier_debit_notes%rowtype;
  v_target text:=lower(btrim(coalesce(p_target_status,'')));
  v_reference text:=btrim(coalesce(p_supplier_reference,''));
  v_response text:=btrim(coalesce(p_supplier_response,''));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_event_id uuid;
  v_event_type text;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_debit_note_id is null or p_expected_updated_at is null
     or length(v_reason) not between 3 and 2000 or length(v_reference)>200
     or length(v_response)>2000 then
    raise exception 'Invalid supplier debit-note transition payload' using errcode='22023';
  end if;
  if v_target not in ('acknowledged','disputed','accepted','rejected','closed') then
    raise exception 'Unsupported supplier debit-note target status' using errcode='22023';
  end if;
  select * into v_note from own_business.supplier_debit_notes
  where id=p_debit_note_id for update;
  if not found then raise exception 'Supplier debit note not found' using errcode='P0002'; end if;
  if v_note.updated_at is distinct from p_expected_updated_at then
    raise exception 'Supplier debit note changed since it was loaded. Refresh and retry.'
      using errcode='40001';
  end if;
  if not (
    (v_note.status='issued' and v_target in ('acknowledged','disputed','accepted','rejected'))
    or (v_note.status='acknowledged' and v_target in ('disputed','accepted','rejected'))
    or (v_note.status='disputed' and v_target in ('accepted','rejected'))
    or (v_note.status in ('accepted','rejected') and v_target='closed')
  ) then
    raise exception 'Supplier debit-note status transition is not allowed' using errcode='55000';
  end if;
  if v_target<>'closed' and length(v_response) not between 3 and 2000 then
    raise exception 'Supplier response evidence of 3–2000 characters is required' using errcode='22023';
  end if;
  v_event_type:=case v_target
    when 'acknowledged' then 'supplier_acknowledged'
    when 'disputed' then 'supplier_disputed'
    when 'accepted' then 'supplier_accepted'
    when 'rejected' then 'supplier_rejected'
    else 'debit_note_closed'
  end;
  insert into own_business.supplier_debit_note_events(
    debit_note_id,event_type,previous_status,next_status,reason,
    supplier_reference,supplier_response,actor_id
  ) values (
    p_debit_note_id,v_event_type,v_note.status,v_target,v_reason,
    v_reference,v_response,auth.uid()
  ) returning id into v_event_id;
  update own_business.supplier_debit_notes set
    status=v_target,
    supplier_reference=case when v_target='closed' then supplier_reference else v_reference end,
    supplier_response=case when v_target='closed' then supplier_response else v_response end,
    updated_at=now()
  where id=p_debit_note_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_debit_note',p_debit_note_id,v_event_type,auth.uid(),
    jsonb_build_object('event_id',v_event_id,'previous_status',v_note.status,
      'next_status',v_target,'supplier_reference',v_reference,'reason',v_reason));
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
        where e.debit_note_id=d.id order by e.created_at desc,e.id desc limit 1) as latest_event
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

revoke all on function private.admin_create_own_supplier_debit_note(uuid,numeric,text,text,timestamptz),
  private.admin_transition_own_supplier_debit_note(uuid,text,text,text,text,timestamptz),
  private.admin_get_own_supplier_debit_notes(integer,integer),
  private.admin_get_own_supplier_debit_note_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_create_own_supplier_debit_note(uuid,numeric,text,text,timestamptz),
  private.admin_transition_own_supplier_debit_note(uuid,text,text,text,text,timestamptz),
  private.admin_get_own_supplier_debit_notes(integer,integer),
  private.admin_get_own_supplier_debit_note_detail(uuid)
to authenticated;

create or replace function public.admin_create_own_supplier_debit_note(
  p_claim_id uuid,p_amount numeric,p_document_reference text,p_reason text,p_expected_claim_updated_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_supplier_debit_note($1,$2,$3,$4,$5) $$;
create or replace function public.admin_transition_own_supplier_debit_note(
  p_debit_note_id uuid,p_target_status text,p_supplier_reference text,
  p_supplier_response text,p_reason text,p_expected_updated_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_transition_own_supplier_debit_note($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_get_own_supplier_debit_notes(
  p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_debit_notes($1,$2) $$;
create or replace function public.admin_get_own_supplier_debit_note_detail(p_debit_note_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_debit_note_detail($1) $$;

revoke all on function public.admin_create_own_supplier_debit_note(uuid,numeric,text,text,timestamptz),
  public.admin_transition_own_supplier_debit_note(uuid,text,text,text,text,timestamptz),
  public.admin_get_own_supplier_debit_notes(integer,integer),
  public.admin_get_own_supplier_debit_note_detail(uuid)
from public,anon;
grant execute on function public.admin_create_own_supplier_debit_note(uuid,numeric,text,text,timestamptz),
  public.admin_transition_own_supplier_debit_note(uuid,text,text,text,text,timestamptz),
  public.admin_get_own_supplier_debit_notes(integer,integer),
  public.admin_get_own_supplier_debit_note_detail(uuid)
to authenticated;

comment on table own_business.supplier_debit_notes is
'Finance-issued Own supplier debit note, created only from an accepted supplier claim. Amount is manually entered in BDT and the immutable note does not automatically adjust payable or inventory balances.';
comment on table own_business.supplier_debit_note_events is
'Append-only supplier debit-note issuance, manually captured supplier response and closure history.';
