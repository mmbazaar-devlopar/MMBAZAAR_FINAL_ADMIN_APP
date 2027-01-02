-- Own supplier return request and physical custody register.
-- Rejected GRN quantity was not posted to inventory; this workflow records custody only.

create table if not exists own_business.supplier_return_cases (
  id uuid primary key default gen_random_uuid(),
  return_no text not null unique default (
    'SR-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,12))
  ),
  claim_id uuid not null unique references own_business.supplier_claims(id) on delete restrict,
  goods_receipt_id uuid not null references own_business.goods_receipts(id) on delete restrict,
  goods_receipt_item_id uuid not null references own_business.goods_receipt_items(id) on delete restrict,
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  vendor_name_snapshot text not null,
  purchase_order_id uuid not null references own_business.purchase_orders(id) on delete restrict,
  product_id text not null references own_business.products(id) on delete restrict,
  product_title_snapshot text not null,
  return_quantity integer not null check (return_quantity>0),
  warehouse_id uuid not null references own_business.warehouses(id) on delete restrict,
  custody_bin_id uuid not null references own_business.warehouse_locations(id) on delete restrict,
  custody_note text not null check (length(btrim(custody_note)) between 3 and 2000),
  reason text not null check (length(btrim(reason)) between 3 and 2000),
  evidence_snapshot jsonb not null,
  status text not null default 'requested'
    check (status in ('requested','approved','rejected','packed','dispatched','supplier_received','disputed','closed','cancelled')),
  supplier_reference text not null default '',
  supplier_response text not null default '',
  requested_by uuid not null references auth.users(id),
  requested_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists own_supplier_return_cases_status_requested_idx
  on own_business.supplier_return_cases(status,requested_at desc,id desc);
create index if not exists own_supplier_return_cases_vendor_idx
  on own_business.supplier_return_cases(vendor_id,requested_at desc,id desc);

create table if not exists own_business.supplier_return_case_events (
  id uuid primary key default gen_random_uuid(),
  return_case_id uuid not null references own_business.supplier_return_cases(id) on delete restrict,
  event_type text not null check (event_type in (
    'return_requested','return_approved','return_rejected','return_packed',
    'return_dispatched','supplier_received_return','return_disputed',
    'return_closed','return_cancelled'
  )),
  previous_status text,
  next_status text not null,
  reason text not null,
  supplier_reference text not null default '',
  supplier_response text not null default '',
  actor_id uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_supplier_return_case_events_case_idx
  on own_business.supplier_return_case_events(return_case_id,created_at desc,id desc);

alter table own_business.supplier_return_cases enable row level security;
alter table own_business.supplier_return_case_events enable row level security;
revoke all on own_business.supplier_return_cases,own_business.supplier_return_case_events
from public,anon,authenticated;

create or replace function private.guard_own_supplier_return_case_snapshot()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op='DELETE' then
    raise exception 'Supplier return cases cannot be deleted' using errcode='55000';
  end if;
  if new.id is distinct from old.id
     or new.return_no is distinct from old.return_no
     or new.claim_id is distinct from old.claim_id
     or new.goods_receipt_id is distinct from old.goods_receipt_id
     or new.goods_receipt_item_id is distinct from old.goods_receipt_item_id
     or new.vendor_id is distinct from old.vendor_id
     or new.vendor_name_snapshot is distinct from old.vendor_name_snapshot
     or new.purchase_order_id is distinct from old.purchase_order_id
     or new.product_id is distinct from old.product_id
     or new.product_title_snapshot is distinct from old.product_title_snapshot
     or new.return_quantity is distinct from old.return_quantity
     or new.warehouse_id is distinct from old.warehouse_id
     or new.custody_bin_id is distinct from old.custody_bin_id
     or new.custody_note is distinct from old.custody_note
     or new.reason is distinct from old.reason
     or new.evidence_snapshot is distinct from old.evidence_snapshot
     or new.requested_by is distinct from old.requested_by
     or new.requested_at is distinct from old.requested_at then
    raise exception 'Supplier return request and custody evidence are immutable'
      using errcode='55000';
  end if;
  return new;
end;
$$;
revoke all on function private.guard_own_supplier_return_case_snapshot()
from public,anon,authenticated;
drop trigger if exists own_supplier_return_case_snapshot_guard
  on own_business.supplier_return_cases;
create trigger own_supplier_return_case_snapshot_guard
before update or delete on own_business.supplier_return_cases
for each row execute function private.guard_own_supplier_return_case_snapshot();

create or replace function private.prevent_own_supplier_return_event_mutation()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Supplier return case events are append-only' using errcode='55000';
end;
$$;
revoke all on function private.prevent_own_supplier_return_event_mutation()
from public,anon,authenticated;
drop trigger if exists own_supplier_return_case_events_immutable
  on own_business.supplier_return_case_events;
create trigger own_supplier_return_case_events_immutable
before update or delete on own_business.supplier_return_case_events
for each row execute function private.prevent_own_supplier_return_event_mutation();

create or replace function private.admin_create_own_supplier_return_case(
  p_claim_id uuid,p_return_quantity integer,p_custody_bin_id uuid,
  p_custody_note text,p_reason text,p_expected_claim_updated_at timestamptz
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_claim own_business.supplier_claims%rowtype;
  v_receipt_item own_business.goods_receipt_items%rowtype;
  v_receipt own_business.goods_receipts%rowtype;
  v_po_item own_business.purchase_order_items%rowtype;
  v_po own_business.purchase_orders%rowtype;
  v_vendor own_business.procurement_vendors%rowtype;
  v_bin own_business.warehouse_locations%rowtype;
  v_existing own_business.supplier_return_cases%rowtype;
  v_return_id uuid;
  v_custody_note text:=btrim(coalesce(p_custody_note,''));
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  if p_claim_id is null or p_return_quantity is null or p_return_quantity<=0
     or p_custody_bin_id is null or p_expected_claim_updated_at is null
     or length(v_custody_note) not between 3 and 2000
     or length(v_reason) not between 3 and 2000 then
    raise exception 'Return quantity, active custody bin, custody note, reason and current claim snapshot are required'
      using errcode='22023';
  end if;

  select * into v_claim from own_business.supplier_claims
  where id=p_claim_id for update;
  if not found then raise exception 'Supplier claim not found' using errcode='P0002'; end if;
  select * into v_existing from own_business.supplier_return_cases where claim_id=p_claim_id;
  if found then
    if v_existing.return_quantity<>p_return_quantity
       or v_existing.custody_bin_id<>p_custody_bin_id
       or v_existing.custody_note<>v_custody_note
       or v_existing.reason<>v_reason then
      raise exception 'A supplier return case already exists for this claim with different request data'
        using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  if v_claim.status<>'accepted' or v_claim.claim_type<>'quality_rejection'
     or v_claim.source_type<>'goods_receipt_item' then
    raise exception 'A return case requires an accepted quality-rejection claim from a GRN line'
      using errcode='55000';
  end if;
  if v_claim.updated_at is distinct from p_expected_claim_updated_at then
    raise exception 'Supplier claim changed since it was loaded. Refresh and retry.'
      using errcode='40001';
  end if;

  select * into v_receipt_item from own_business.goods_receipt_items
  where id=v_claim.source_line_id for share;
  if not found or p_return_quantity>coalesce(v_receipt_item.rejected_quantity,0) then
    raise exception 'Return quantity exceeds current rejected GRN quantity' using errcode='22023';
  end if;
  select * into v_receipt from own_business.goods_receipts
  where id=v_receipt_item.goods_receipt_id for share;
  if not found then raise exception 'Source GRN not found' using errcode='P0002'; end if;
  select * into v_po_item from own_business.purchase_order_items
  where id=v_receipt_item.purchase_order_item_id and purchase_order_id=v_receipt.purchase_order_id for share;
  if not found then raise exception 'Source PO item not found' using errcode='P0002'; end if;
  select * into v_po from own_business.purchase_orders
  where id=v_receipt.purchase_order_id and vendor_id=v_claim.vendor_id for share;
  if not found or v_po.warehouse_id is null then
    raise exception 'Source PO has no valid vendor or warehouse destination snapshot' using errcode='55000';
  end if;
  select * into v_vendor from own_business.procurement_vendors
  where id=v_claim.vendor_id for share;
  if not found then raise exception 'Supplier not found' using errcode='P0002'; end if;
  select * into v_bin from own_business.warehouse_locations
  where id=p_custody_bin_id and warehouse_id=v_po.warehouse_id
    and location_type='bin' and status='active' for share;
  if not found then
    raise exception 'Select an active bin in the source PO warehouse for physical return custody'
      using errcode='22023';
  end if;
  perform 1 from own_business.warehouses
  where id=v_po.warehouse_id and status='active' for share;
  if not found then raise exception 'Source PO warehouse is not active' using errcode='55000'; end if;

  insert into own_business.supplier_return_cases(
    claim_id,goods_receipt_id,goods_receipt_item_id,vendor_id,vendor_name_snapshot,
    purchase_order_id,product_id,product_title_snapshot,return_quantity,
    warehouse_id,custody_bin_id,custody_note,reason,evidence_snapshot,status,requested_by
  ) values (
    v_claim.id,v_receipt.id,v_receipt_item.id,v_claim.vendor_id,v_vendor.legal_name,
    v_po.id,v_po_item.product_id,v_claim.product_title_snapshot,p_return_quantity,
    v_po.warehouse_id,v_bin.id,v_custody_note,v_reason,
    v_claim.evidence_snapshot||jsonb_build_object(
      'return_quantity',p_return_quantity,'custody_warehouse_id',v_po.warehouse_id,
      'custody_bin_id',v_bin.id,'custody_bin_code',v_bin.location_code,
      'custody_bin_name',v_bin.name,'custody_note',v_custody_note
    ),
    'requested',auth.uid()
  ) returning id into v_return_id;

  insert into own_business.supplier_return_case_events(
    return_case_id,event_type,previous_status,next_status,reason,actor_id
  ) values (v_return_id,'return_requested',null,'requested',v_reason,auth.uid());
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_return_case',v_return_id,'return_requested',auth.uid(),
    jsonb_build_object('claim_id',v_claim.id,'return_quantity',p_return_quantity,
      'warehouse_id',v_po.warehouse_id,'custody_bin_id',v_bin.id));
  return v_return_id;
end;
$$;

create or replace function private.admin_transition_own_supplier_return_case(
  p_return_case_id uuid,p_target_status text,p_supplier_reference text,
  p_supplier_response text,p_reason text,p_expected_updated_at timestamptz
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_case own_business.supplier_return_cases%rowtype;
  v_target text:=lower(btrim(coalesce(p_target_status,'')));
  v_reference text:=btrim(coalesce(p_supplier_reference,''));
  v_response text:=btrim(coalesce(p_supplier_response,''));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_event_id uuid;
  v_event_type text;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  if p_return_case_id is null or p_expected_updated_at is null
     or length(v_reason) not between 3 and 2000 or length(v_reference)>200
     or length(v_response)>2000 then
    raise exception 'Invalid supplier return transition payload' using errcode='22023';
  end if;
  if v_target not in ('approved','rejected','packed','dispatched','supplier_received','disputed','closed','cancelled') then
    raise exception 'Unsupported supplier return target status' using errcode='22023';
  end if;
  select * into v_case from own_business.supplier_return_cases
  where id=p_return_case_id for update;
  if not found then raise exception 'Supplier return case not found' using errcode='P0002'; end if;
  if v_case.updated_at is distinct from p_expected_updated_at then
    raise exception 'Supplier return case changed since it was loaded. Refresh and retry.'
      using errcode='40001';
  end if;
  if not (
    (v_case.status='requested' and v_target in ('approved','rejected','cancelled'))
    or (v_case.status='approved' and v_target in ('packed','cancelled'))
    or (v_case.status='packed' and v_target in ('dispatched','cancelled'))
    or (v_case.status='dispatched' and v_target in ('supplier_received','disputed'))
    or (v_case.status='disputed' and v_target in ('supplier_received','closed'))
    or (v_case.status='supplier_received' and v_target='closed')
  ) then
    raise exception 'Supplier return status transition is not allowed' using errcode='55000';
  end if;
  if v_target in ('supplier_received','disputed') and length(v_response) not between 3 and 2000 then
    raise exception 'Supplier response evidence is required for receipt or dispute' using errcode='22023';
  end if;
  v_event_type:=case v_target
    when 'approved' then 'return_approved'
    when 'rejected' then 'return_rejected'
    when 'packed' then 'return_packed'
    when 'dispatched' then 'return_dispatched'
    when 'supplier_received' then 'supplier_received_return'
    when 'disputed' then 'return_disputed'
    when 'closed' then 'return_closed'
    else 'return_cancelled'
  end;
  insert into own_business.supplier_return_case_events(
    return_case_id,event_type,previous_status,next_status,reason,
    supplier_reference,supplier_response,actor_id
  ) values (p_return_case_id,v_event_type,v_case.status,v_target,v_reason,
    v_reference,v_response,auth.uid()) returning id into v_event_id;
  update own_business.supplier_return_cases set
    status=v_target,
    supplier_reference=case when v_target in ('supplier_received','disputed') then v_reference else supplier_reference end,
    supplier_response=case when v_target in ('supplier_received','disputed') then v_response else supplier_response end,
    updated_at=now()
  where id=p_return_case_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_return_case',p_return_case_id,v_event_type,auth.uid(),
    jsonb_build_object('event_id',v_event_id,'previous_status',v_case.status,
      'next_status',v_target,'supplier_reference',v_reference,'reason',v_reason));
  return v_event_id;
end;
$$;

create or replace function private.admin_get_own_supplier_return_cases(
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
    raise exception 'Invalid supplier return page request' using errcode='22023';
  end if;
  with page as materialized (
    select r.*,
      (select jsonb_build_object('event_type',e.event_type,'reason',e.reason,
        'supplier_reference',e.supplier_reference,'supplier_response',e.supplier_response,
        'created_at',e.created_at)
       from own_business.supplier_return_case_events e
       where e.return_case_id=r.id order by e.created_at desc,e.id desc limit 1) as latest_event
    from own_business.supplier_return_cases r
    order by r.requested_at desc,r.id desc offset p_offset limit p_limit
  )
  select coalesce(jsonb_agg(to_jsonb(page) order by page.requested_at desc,page.id desc),'[]'::jsonb),
    (select count(*)::integer from own_business.supplier_return_cases),
    (select count(*)::integer from page)
  into v_items,v_total,v_returned from page;
  return jsonb_build_object('items',coalesce(v_items,'[]'::jsonb),
    'total_count',coalesce(v_total,0),'has_more',coalesce(p_offset,0)+coalesce(v_returned,0)<coalesce(v_total,0),
    'next_offset',coalesce(p_offset,0)+coalesce(v_returned,0));
end;
$$;

create or replace function private.admin_get_own_supplier_return_case_detail(p_return_case_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  select to_jsonb(r)||jsonb_build_object(
    'events',coalesce((
      select jsonb_agg(to_jsonb(e) order by e.created_at asc,e.id asc)
      from (
        select * from own_business.supplier_return_case_events
        where return_case_id=r.id order by created_at desc,id desc limit 50
      ) e
    ),'[]'::jsonb),
    'events_has_more',(select count(*)>50 from own_business.supplier_return_case_events e where e.return_case_id=r.id)
  ) into v_result
  from own_business.supplier_return_cases r where r.id=p_return_case_id;
  if v_result is null then raise exception 'Supplier return case not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_create_own_supplier_return_case(uuid,integer,uuid,text,text,timestamptz),
  private.admin_transition_own_supplier_return_case(uuid,text,text,text,text,timestamptz),
  private.admin_get_own_supplier_return_cases(integer,integer),
  private.admin_get_own_supplier_return_case_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_create_own_supplier_return_case(uuid,integer,uuid,text,text,timestamptz),
  private.admin_transition_own_supplier_return_case(uuid,text,text,text,text,timestamptz),
  private.admin_get_own_supplier_return_cases(integer,integer),
  private.admin_get_own_supplier_return_case_detail(uuid)
to authenticated;

create or replace function public.admin_create_own_supplier_return_case(
  p_claim_id uuid,p_return_quantity integer,p_custody_bin_id uuid,
  p_custody_note text,p_reason text,p_expected_claim_updated_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_supplier_return_case($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_transition_own_supplier_return_case(
  p_return_case_id uuid,p_target_status text,p_supplier_reference text,
  p_supplier_response text,p_reason text,p_expected_updated_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_transition_own_supplier_return_case($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_get_own_supplier_return_cases(
  p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_return_cases($1,$2) $$;
create or replace function public.admin_get_own_supplier_return_case_detail(p_return_case_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_return_case_detail($1) $$;

revoke all on function public.admin_create_own_supplier_return_case(uuid,integer,uuid,text,text,timestamptz),
  public.admin_transition_own_supplier_return_case(uuid,text,text,text,text,timestamptz),
  public.admin_get_own_supplier_return_cases(integer,integer),
  public.admin_get_own_supplier_return_case_detail(uuid)
from public,anon;
grant execute on function public.admin_create_own_supplier_return_case(uuid,integer,uuid,text,text,timestamptz),
  public.admin_transition_own_supplier_return_case(uuid,text,text,text,text,timestamptz),
  public.admin_get_own_supplier_return_cases(integer,integer),
  public.admin_get_own_supplier_return_case_detail(uuid)
to authenticated;

comment on table own_business.supplier_return_cases is
'Own supplier return authorization and physical custody register. A return case is created from an accepted quality claim and records rejected GRN quantity in an explicit active PO warehouse bin; it does not move or decrement inventory.';
comment on table own_business.supplier_return_case_events is
'Append-only supplier return authorization, packing, dispatch, supplier receipt and dispute history.';
