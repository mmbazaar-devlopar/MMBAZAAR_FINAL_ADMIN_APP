-- Source-linked supplier replacement shipment and physical receipt/inspection evidence.
-- No GRN, stock allocation or inventory movement is created by this register.

create table if not exists own_business.supplier_replacement_shipments (
  id uuid primary key default gen_random_uuid(),
  shipment_no text not null unique default (
    'RS-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,12))
  ),
  return_case_id uuid not null references own_business.supplier_return_cases(id) on delete restrict,
  claim_id uuid not null references own_business.supplier_claims(id) on delete restrict,
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  vendor_name_snapshot text not null,
  purchase_order_id uuid not null references own_business.purchase_orders(id) on delete restrict,
  product_id text not null references own_business.products(id) on delete restrict,
  product_title_snapshot text not null,
  warehouse_id uuid not null references own_business.warehouses(id) on delete restrict,
  expected_quantity integer not null check (expected_quantity>0),
  supplier_shipment_reference text not null check (length(btrim(supplier_shipment_reference)) between 1 and 200),
  expected_arrival_date date,
  status text not null default 'planned'
    check (status in ('planned','in_transit','received','accepted','partially_accepted','rejected','closed','cancelled')),
  received_quantity integer not null default 0 check (received_quantity>=0 and received_quantity<=expected_quantity),
  accepted_quantity integer not null default 0 check (accepted_quantity>=0),
  rejected_quantity integer not null default 0 check (rejected_quantity>=0),
  receipt_bin_id uuid references own_business.warehouse_locations(id) on delete restrict,
  receipt_note text not null default '',
  received_by uuid references auth.users(id),
  received_at timestamptz,
  inspection_note text not null default '',
  inspected_by uuid references auth.users(id),
  inspected_at timestamptz,
  evidence_snapshot jsonb not null,
  reason text not null check (length(btrim(reason)) between 3 and 2000),
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (accepted_quantity+rejected_quantity<=received_quantity),
  unique(vendor_id,supplier_shipment_reference)
);
create index if not exists own_supplier_replacement_shipments_status_idx
  on own_business.supplier_replacement_shipments(status,created_at desc,id desc);
create index if not exists own_supplier_replacement_shipments_return_idx
  on own_business.supplier_replacement_shipments(return_case_id,created_at desc,id desc);

create table if not exists own_business.supplier_replacement_shipment_events (
  id uuid primary key default gen_random_uuid(),
  shipment_id uuid not null references own_business.supplier_replacement_shipments(id) on delete restrict,
  event_type text not null check (event_type in (
    'replacement_planned','replacement_in_transit','replacement_received',
    'replacement_inspected','replacement_closed','replacement_cancelled'
  )),
  previous_status text,
  next_status text not null,
  reason text not null,
  evidence jsonb not null default '{}'::jsonb,
  actor_id uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_supplier_replacement_shipment_events_idx
  on own_business.supplier_replacement_shipment_events(shipment_id,created_at desc,id desc);

alter table own_business.supplier_replacement_shipments enable row level security;
alter table own_business.supplier_replacement_shipment_events enable row level security;
revoke all on own_business.supplier_replacement_shipments,own_business.supplier_replacement_shipment_events
from public,anon,authenticated;

create or replace function private.guard_own_supplier_replacement_shipment()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op='DELETE' then
    raise exception 'Supplier replacement shipment records cannot be deleted' using errcode='55000';
  end if;
  if new.id is distinct from old.id
     or new.shipment_no is distinct from old.shipment_no
     or new.return_case_id is distinct from old.return_case_id
     or new.claim_id is distinct from old.claim_id
     or new.vendor_id is distinct from old.vendor_id
     or new.vendor_name_snapshot is distinct from old.vendor_name_snapshot
     or new.purchase_order_id is distinct from old.purchase_order_id
     or new.product_id is distinct from old.product_id
     or new.product_title_snapshot is distinct from old.product_title_snapshot
     or new.warehouse_id is distinct from old.warehouse_id
     or new.expected_quantity is distinct from old.expected_quantity
     or new.supplier_shipment_reference is distinct from old.supplier_shipment_reference
     or new.expected_arrival_date is distinct from old.expected_arrival_date
     or new.evidence_snapshot is distinct from old.evidence_snapshot
     or new.reason is distinct from old.reason
     or new.created_by is distinct from old.created_by
     or new.created_at is distinct from old.created_at then
    raise exception 'Supplier replacement shipment identity and expected evidence are immutable'
      using errcode='55000';
  end if;
  if old.received_at is not null and (
       new.received_quantity is distinct from old.received_quantity
       or new.receipt_bin_id is distinct from old.receipt_bin_id
       or new.receipt_note is distinct from old.receipt_note
       or new.received_by is distinct from old.received_by
       or new.received_at is distinct from old.received_at
     ) then
    raise exception 'Replacement receipt evidence is immutable once recorded' using errcode='55000';
  end if;
  if old.inspected_at is not null and (
       new.accepted_quantity is distinct from old.accepted_quantity
       or new.rejected_quantity is distinct from old.rejected_quantity
       or new.inspection_note is distinct from old.inspection_note
       or new.inspected_by is distinct from old.inspected_by
       or new.inspected_at is distinct from old.inspected_at
     ) then
    raise exception 'Replacement inspection evidence is immutable once recorded' using errcode='55000';
  end if;
  if new.accepted_quantity+new.rejected_quantity>new.received_quantity then
    raise exception 'Replacement accepted and rejected quantities exceed received quantity'
      using errcode='23514';
  end if;
  return new;
end;
$$;
revoke all on function private.guard_own_supplier_replacement_shipment()
from public,anon,authenticated;
drop trigger if exists own_supplier_replacement_shipment_guard
  on own_business.supplier_replacement_shipments;
create trigger own_supplier_replacement_shipment_guard
before update or delete on own_business.supplier_replacement_shipments
for each row execute function private.guard_own_supplier_replacement_shipment();

create or replace function private.prevent_own_supplier_replacement_event_mutation()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Supplier replacement shipment events are append-only' using errcode='55000';
end;
$$;
revoke all on function private.prevent_own_supplier_replacement_event_mutation()
from public,anon,authenticated;
drop trigger if exists own_supplier_replacement_shipment_events_immutable
  on own_business.supplier_replacement_shipment_events;
create trigger own_supplier_replacement_shipment_events_immutable
before update or delete on own_business.supplier_replacement_shipment_events
for each row execute function private.prevent_own_supplier_replacement_event_mutation();

create or replace function private.admin_create_own_supplier_replacement_shipment(
  p_return_case_id uuid,p_expected_quantity integer,p_supplier_shipment_reference text,
  p_expected_arrival_date date,p_reason text,p_expected_return_updated_at timestamptz
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_return own_business.supplier_return_cases%rowtype;
  v_existing own_business.supplier_replacement_shipments%rowtype;
  v_expected_total integer;
  v_shipment_id uuid;
  v_reference text:=btrim(coalesce(p_supplier_shipment_reference,''));
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  if p_return_case_id is null or p_expected_quantity is null or p_expected_quantity<=0
     or p_expected_return_updated_at is null
     or length(v_reference) not between 1 and 200
     or length(v_reason) not between 3 and 2000 then
    raise exception 'Replacement quantity, supplier shipment reference, reason and current return snapshot are required'
      using errcode='22023';
  end if;
  select * into v_return from own_business.supplier_return_cases
  where id=p_return_case_id for update;
  if not found then raise exception 'Supplier return case not found' using errcode='P0002'; end if;
  select * into v_existing from own_business.supplier_replacement_shipments
  where vendor_id=v_return.vendor_id and supplier_shipment_reference=v_reference;
  if found then
    if v_existing.return_case_id<>p_return_case_id or v_existing.expected_quantity<>p_expected_quantity
       or v_existing.expected_arrival_date is distinct from p_expected_arrival_date
       or v_existing.reason<>v_reason then
      raise exception 'Supplier shipment reference already exists with different return or shipment data'
        using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  if v_return.status not in ('approved','packed','dispatched','supplier_received') then
    raise exception 'Replacement shipment requires an approved supplier return case'
      using errcode='55000';
  end if;
  if v_return.updated_at is distinct from p_expected_return_updated_at then
    raise exception 'Supplier return case changed since it was loaded. Refresh and retry.'
      using errcode='40001';
  end if;
  select coalesce(sum(expected_quantity),0)::integer into v_expected_total
  from own_business.supplier_replacement_shipments
  where return_case_id=p_return_case_id and status<>'cancelled';
  if v_expected_total+p_expected_quantity>v_return.return_quantity then
    raise exception 'Total replacement quantity cannot exceed the approved return quantity'
      using errcode='22023';
  end if;

  insert into own_business.supplier_replacement_shipments(
    return_case_id,claim_id,vendor_id,vendor_name_snapshot,purchase_order_id,
    product_id,product_title_snapshot,warehouse_id,expected_quantity,
    supplier_shipment_reference,expected_arrival_date,evidence_snapshot,
    reason,status,created_by
  ) values (
    v_return.id,v_return.claim_id,v_return.vendor_id,v_return.vendor_name_snapshot,
    v_return.purchase_order_id,v_return.product_id,v_return.product_title_snapshot,
    v_return.warehouse_id,p_expected_quantity,v_reference,p_expected_arrival_date,
    v_return.evidence_snapshot||jsonb_build_object(
      'return_case_id',v_return.id,'return_number',v_return.return_no,
      'replacement_expected_quantity',p_expected_quantity,
      'supplier_shipment_reference',v_reference,'expected_arrival_date',p_expected_arrival_date
    ),
    v_reason,'planned',auth.uid()
  ) returning id into v_shipment_id;

  insert into own_business.supplier_replacement_shipment_events(
    shipment_id,event_type,previous_status,next_status,reason,evidence,actor_id
  ) values (v_shipment_id,'replacement_planned',null,'planned',v_reason,
    jsonb_build_object('expected_quantity',p_expected_quantity,
      'supplier_shipment_reference',v_reference,'expected_arrival_date',p_expected_arrival_date),auth.uid());
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_replacement_shipment',v_shipment_id,'replacement_planned',auth.uid(),
    jsonb_build_object('return_case_id',v_return.id,'expected_quantity',p_expected_quantity,
      'supplier_shipment_reference',v_reference));
  return v_shipment_id;
end;
$$;

create or replace function private.admin_transition_own_supplier_replacement_shipment(
  p_shipment_id uuid,p_target_status text,p_reason text,p_expected_updated_at timestamptz
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_shipment own_business.supplier_replacement_shipments%rowtype;
  v_target text:=lower(btrim(coalesce(p_target_status,'')));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_event_id uuid;
  v_event_type text;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  if p_shipment_id is null or p_expected_updated_at is null
     or length(v_reason) not between 3 and 2000 then
    raise exception 'Replacement shipment status and reason are required' using errcode='22023';
  end if;
  if v_target not in ('in_transit','cancelled','closed') then
    raise exception 'Unsupported replacement shipment target status' using errcode='22023';
  end if;
  select * into v_shipment from own_business.supplier_replacement_shipments
  where id=p_shipment_id for update;
  if not found then raise exception 'Supplier replacement shipment not found' using errcode='P0002'; end if;
  if v_shipment.updated_at is distinct from p_expected_updated_at then
    raise exception 'Replacement shipment changed since it was loaded. Refresh and retry.'
      using errcode='40001';
  end if;
  if not (
    (v_shipment.status='planned' and v_target in ('in_transit','cancelled'))
    or (v_shipment.status in ('accepted','partially_accepted','rejected') and v_target='closed')
  ) then
    raise exception 'Replacement shipment status transition is not allowed' using errcode='55000';
  end if;
  v_event_type:=case v_target
    when 'in_transit' then 'replacement_in_transit'
    when 'cancelled' then 'replacement_cancelled'
    else 'replacement_closed'
  end;
  insert into own_business.supplier_replacement_shipment_events(
    shipment_id,event_type,previous_status,next_status,reason,actor_id
  ) values (p_shipment_id,v_event_type,v_shipment.status,v_target,v_reason,auth.uid())
  returning id into v_event_id;
  update own_business.supplier_replacement_shipments set status=v_target,updated_at=now()
  where id=p_shipment_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_replacement_shipment',p_shipment_id,v_event_type,auth.uid(),
    jsonb_build_object('event_id',v_event_id,'previous_status',v_shipment.status,
      'next_status',v_target,'reason',v_reason));
  return v_event_id;
end;
$$;

create or replace function private.admin_record_own_supplier_replacement_receipt(
  p_shipment_id uuid,p_received_quantity integer,p_receipt_bin_id uuid,
  p_receipt_note text,p_expected_updated_at timestamptz
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_shipment own_business.supplier_replacement_shipments%rowtype;
  v_bin own_business.warehouse_locations%rowtype;
  v_event_id uuid;
  v_note text:=btrim(coalesce(p_receipt_note,''));
begin
  if not private.can_manage_products() then
    raise exception 'Warehouse/Product permission required to record replacement receipt' using errcode='42501';
  end if;
  if p_shipment_id is null or p_received_quantity is null or p_received_quantity<=0
     or p_receipt_bin_id is null or p_expected_updated_at is null
     or length(v_note) not between 3 and 2000 then
    raise exception 'Replacement received quantity, active receipt bin and receipt note are required'
      using errcode='22023';
  end if;
  select * into v_shipment from own_business.supplier_replacement_shipments
  where id=p_shipment_id for update;
  if not found then raise exception 'Replacement shipment not found' using errcode='P0002'; end if;
  if v_shipment.status<>'in_transit' or v_shipment.updated_at is distinct from p_expected_updated_at then
    raise exception 'Replacement shipment is not in transit or has changed; refresh and retry'
      using errcode='40001';
  end if;
  if p_received_quantity>v_shipment.expected_quantity then
    raise exception 'Received quantity cannot exceed the expected replacement quantity' using errcode='22023';
  end if;
  select * into v_bin from own_business.warehouse_locations
  where id=p_receipt_bin_id and warehouse_id=v_shipment.warehouse_id
    and location_type='bin' and status='active' for share;
  if not found then
    raise exception 'Select an active receipt bin in the source PO warehouse' using errcode='22023';
  end if;
  update own_business.supplier_replacement_shipments set
    status='received',received_quantity=p_received_quantity,receipt_bin_id=v_bin.id,
    receipt_note=v_note,received_by=auth.uid(),received_at=now(),updated_at=now()
  where id=p_shipment_id;
  insert into own_business.supplier_replacement_shipment_events(
    shipment_id,event_type,previous_status,next_status,reason,evidence,actor_id
  ) values (p_shipment_id,'replacement_received','in_transit','received',v_note,
    jsonb_build_object('received_quantity',p_received_quantity,
      'receipt_bin_id',v_bin.id,'receipt_bin_code',v_bin.location_code,'receipt_bin_name',v_bin.name),auth.uid())
  returning id into v_event_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_replacement_shipment',p_shipment_id,'replacement_received',auth.uid(),
    jsonb_build_object('event_id',v_event_id,'received_quantity',p_received_quantity,
      'receipt_bin_id',v_bin.id));
  return v_event_id;
end;
$$;

create or replace function private.admin_inspect_own_supplier_replacement_shipment(
  p_shipment_id uuid,p_accepted_quantity integer,p_rejected_quantity integer,
  p_inspection_note text,p_expected_updated_at timestamptz
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_shipment own_business.supplier_replacement_shipments%rowtype;
  v_target text;
  v_event_id uuid;
  v_note text:=btrim(coalesce(p_inspection_note,''));
begin
  if not private.can_manage_products() then
    raise exception 'Warehouse/Product permission required to inspect replacement shipment' using errcode='42501';
  end if;
  if p_shipment_id is null or p_accepted_quantity is null or p_rejected_quantity is null
     or p_accepted_quantity<0 or p_rejected_quantity<0
     or p_expected_updated_at is null or length(v_note) not between 3 and 2000 then
    raise exception 'Replacement accepted/rejected quantities and inspection note are required'
      using errcode='22023';
  end if;
  select * into v_shipment from own_business.supplier_replacement_shipments
  where id=p_shipment_id for update;
  if not found then raise exception 'Replacement shipment not found' using errcode='P0002'; end if;
  if v_shipment.status<>'received' or v_shipment.updated_at is distinct from p_expected_updated_at then
    raise exception 'Replacement shipment is not awaiting inspection or has changed; refresh and retry'
      using errcode='40001';
  end if;
  if p_accepted_quantity+p_rejected_quantity<>v_shipment.received_quantity then
    raise exception 'Accepted and rejected quantities must exactly equal the received replacement quantity'
      using errcode='22023';
  end if;
  v_target:=case
    when p_accepted_quantity=v_shipment.received_quantity then 'accepted'
    when p_rejected_quantity=v_shipment.received_quantity then 'rejected'
    else 'partially_accepted'
  end;
  update own_business.supplier_replacement_shipments set
    status=v_target,accepted_quantity=p_accepted_quantity,rejected_quantity=p_rejected_quantity,
    inspection_note=v_note,inspected_by=auth.uid(),inspected_at=now(),updated_at=now()
  where id=p_shipment_id;
  insert into own_business.supplier_replacement_shipment_events(
    shipment_id,event_type,previous_status,next_status,reason,evidence,actor_id
  ) values (p_shipment_id,'replacement_inspected','received',v_target,v_note,
    jsonb_build_object('received_quantity',v_shipment.received_quantity,
      'accepted_quantity',p_accepted_quantity,'rejected_quantity',p_rejected_quantity,
      'inspection_note',v_note),auth.uid())
  returning id into v_event_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_replacement_shipment',p_shipment_id,'replacement_inspected',auth.uid(),
    jsonb_build_object('event_id',v_event_id,'status',v_target,
      'accepted_quantity',p_accepted_quantity,'rejected_quantity',p_rejected_quantity));
  return v_event_id;
end;
$$;

create or replace function private.admin_get_own_supplier_replacement_shipments(
  p_offset integer default 0,p_limit integer default 50
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb; v_total integer; v_returned integer;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  if coalesce(p_offset,0)<0 or coalesce(p_offset,0)>1000000
     or p_limit is null or p_limit not between 1 and 100 then
    raise exception 'Invalid replacement shipment page request' using errcode='22023';
  end if;
  with page as materialized (
    select s.*,
      (select jsonb_build_object('event_type',e.event_type,'reason',e.reason,
        'created_at',e.created_at,'evidence',e.evidence)
       from own_business.supplier_replacement_shipment_events e
       where e.shipment_id=s.id order by e.created_at desc,e.id desc limit 1) as latest_event
    from own_business.supplier_replacement_shipments s
    order by s.created_at desc,s.id desc offset p_offset limit p_limit
  )
  select coalesce(jsonb_agg(to_jsonb(page) order by page.created_at desc,page.id desc),'[]'::jsonb),
    (select count(*)::integer from own_business.supplier_replacement_shipments),
    (select count(*)::integer from page)
  into v_items,v_total,v_returned from page;
  return jsonb_build_object('items',coalesce(v_items,'[]'::jsonb),
    'total_count',coalesce(v_total,0),'has_more',coalesce(p_offset,0)+coalesce(v_returned,0)<coalesce(v_total,0),
    'next_offset',coalesce(p_offset,0)+coalesce(v_returned,0));
end;
$$;

create or replace function private.admin_get_own_supplier_replacement_shipment_detail(p_shipment_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  select to_jsonb(s)||jsonb_build_object(
    'events',coalesce((
      select jsonb_agg(to_jsonb(e) order by e.created_at asc,e.id asc)
      from (
        select * from own_business.supplier_replacement_shipment_events
        where shipment_id=s.id order by created_at desc,id desc limit 50
      ) e
    ),'[]'::jsonb),
    'events_has_more',(select count(*)>50 from own_business.supplier_replacement_shipment_events e where e.shipment_id=s.id)
  ) into v_result
  from own_business.supplier_replacement_shipments s where s.id=p_shipment_id;
  if v_result is null then raise exception 'Supplier replacement shipment not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_create_own_supplier_replacement_shipment(uuid,integer,text,date,text,timestamptz),
  private.admin_transition_own_supplier_replacement_shipment(uuid,text,text,timestamptz),
  private.admin_record_own_supplier_replacement_receipt(uuid,integer,uuid,text,timestamptz),
  private.admin_inspect_own_supplier_replacement_shipment(uuid,integer,integer,text,timestamptz),
  private.admin_get_own_supplier_replacement_shipments(integer,integer),
  private.admin_get_own_supplier_replacement_shipment_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_create_own_supplier_replacement_shipment(uuid,integer,text,date,text,timestamptz),
  private.admin_transition_own_supplier_replacement_shipment(uuid,text,text,timestamptz),
  private.admin_record_own_supplier_replacement_receipt(uuid,integer,uuid,text,timestamptz),
  private.admin_inspect_own_supplier_replacement_shipment(uuid,integer,integer,text,timestamptz),
  private.admin_get_own_supplier_replacement_shipments(integer,integer),
  private.admin_get_own_supplier_replacement_shipment_detail(uuid)
to authenticated;

create or replace function public.admin_create_own_supplier_replacement_shipment(
  p_return_case_id uuid,p_expected_quantity integer,p_supplier_shipment_reference text,
  p_expected_arrival_date date,p_reason text,p_expected_return_updated_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_supplier_replacement_shipment($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_transition_own_supplier_replacement_shipment(
  p_shipment_id uuid,p_target_status text,p_reason text,p_expected_updated_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_transition_own_supplier_replacement_shipment($1,$2,$3,$4) $$;
create or replace function public.admin_record_own_supplier_replacement_receipt(
  p_shipment_id uuid,p_received_quantity integer,p_receipt_bin_id uuid,
  p_receipt_note text,p_expected_updated_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_own_supplier_replacement_receipt($1,$2,$3,$4,$5) $$;
create or replace function public.admin_inspect_own_supplier_replacement_shipment(
  p_shipment_id uuid,p_accepted_quantity integer,p_rejected_quantity integer,
  p_inspection_note text,p_expected_updated_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_inspect_own_supplier_replacement_shipment($1,$2,$3,$4,$5) $$;
create or replace function public.admin_get_own_supplier_replacement_shipments(
  p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_replacement_shipments($1,$2) $$;
create or replace function public.admin_get_own_supplier_replacement_shipment_detail(p_shipment_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_replacement_shipment_detail($1) $$;

revoke all on function public.admin_create_own_supplier_replacement_shipment(uuid,integer,text,date,text,timestamptz),
  public.admin_transition_own_supplier_replacement_shipment(uuid,text,text,timestamptz),
  public.admin_record_own_supplier_replacement_receipt(uuid,integer,uuid,text,timestamptz),
  public.admin_inspect_own_supplier_replacement_shipment(uuid,integer,integer,text,timestamptz),
  public.admin_get_own_supplier_replacement_shipments(integer,integer),
  public.admin_get_own_supplier_replacement_shipment_detail(uuid)
from public,anon;
grant execute on function public.admin_create_own_supplier_replacement_shipment(uuid,integer,text,date,text,timestamptz),
  public.admin_transition_own_supplier_replacement_shipment(uuid,text,text,timestamptz),
  public.admin_record_own_supplier_replacement_receipt(uuid,integer,uuid,text,timestamptz),
  public.admin_inspect_own_supplier_replacement_shipment(uuid,integer,integer,text,timestamptz),
  public.admin_get_own_supplier_replacement_shipments(integer,integer),
  public.admin_get_own_supplier_replacement_shipment_detail(uuid)
to authenticated;

comment on table own_business.supplier_replacement_shipments is
'Replacement shipment and receiving/inspection evidence linked to an approved supplier return case. Received and accepted quantities are evidence only; no GRN, bin stock or inventory movement is created.';
comment on table own_business.supplier_replacement_shipment_events is
'Append-only replacement shipment planning, transit, receipt, inspection and closure history.';
