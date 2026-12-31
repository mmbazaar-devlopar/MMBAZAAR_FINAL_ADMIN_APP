-- Own Business procurement lifecycle foundation.
-- All procurement records and stock ownership transitions are isolated to own_business.
create table if not exists own_business.procurement_vendors (
  id uuid primary key default gen_random_uuid(),
  vendor_code text not null unique,
  legal_name text not null,
  display_name text not null default '',
  contact_name text not null default '',
  phone text not null default '',
  email text not null default '',
  address text not null default '',
  tax_reference text not null default '',
  payment_terms_days integer not null default 0 check (payment_terms_days between 0 and 365),
  minimum_order_value numeric(14,2) not null default 0 check (minimum_order_value >= 0),
  lead_time_days integer not null default 0 check (lead_time_days between 0 and 365),
  status text not null default 'active' check (status in ('active','on_hold','archived')),
  notes text not null default '',
  created_by uuid references auth.users(id),
  updated_by uuid references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists own_procurement_vendors_status_name_idx
  on own_business.procurement_vendors(status, lower(legal_name));

create table if not exists own_business.purchase_requisitions (
  id uuid primary key default gen_random_uuid(),
  requisition_no text not null unique,
  vendor_id uuid references own_business.procurement_vendors(id) on delete restrict,
  status text not null default 'submitted'
    check (status in ('draft','submitted','approved','rejected','converted','cancelled')),
  priority text not null default 'normal' check (priority in ('low','normal','high','urgent')),
  requested_by uuid not null references auth.users(id),
  approved_by uuid references auth.users(id),
  approved_at timestamptz,
  required_by date,
  reason text not null,
  decision_note text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists own_purchase_requisitions_status_created_idx
  on own_business.purchase_requisitions(status, created_at desc);

create table if not exists own_business.purchase_requisition_items (
  id uuid primary key default gen_random_uuid(),
  requisition_id uuid not null references own_business.purchase_requisitions(id) on delete cascade,
  product_id text not null references own_business.products(id) on delete restrict,
  requested_quantity integer not null check (requested_quantity > 0),
  approved_quantity integer check (approved_quantity is null or approved_quantity > 0),
  note text not null default '',
  created_at timestamptz not null default now(),
  unique(requisition_id, product_id)
);

create table if not exists own_business.purchase_orders (
  id uuid primary key default gen_random_uuid(),
  po_no text not null unique,
  requisition_id uuid references own_business.purchase_requisitions(id) on delete restrict,
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  status text not null default 'issued'
    check (status in ('issued','partially_received','received','cancelled','closed')),
  currency_code text not null default 'BDT' check (currency_code ~ '^[A-Z]{3}$'),
  subtotal numeric(14,2) not null default 0 check (subtotal >= 0),
  freight_cost numeric(14,2) not null default 0 check (freight_cost >= 0),
  handling_cost numeric(14,2) not null default 0 check (handling_cost >= 0),
  other_cost numeric(14,2) not null default 0 check (other_cost >= 0),
  expected_at date,
  payment_terms_snapshot text not null default '',
  vendor_name_snapshot text not null,
  notes text not null default '',
  issued_by uuid not null references auth.users(id),
  issued_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists own_purchase_orders_vendor_created_idx
  on own_business.purchase_orders(vendor_id, issued_at desc);
create index if not exists own_purchase_orders_status_created_idx
  on own_business.purchase_orders(status, issued_at desc);

create table if not exists own_business.purchase_order_items (
  id uuid primary key default gen_random_uuid(),
  purchase_order_id uuid not null references own_business.purchase_orders(id) on delete restrict,
  product_id text not null references own_business.products(id) on delete restrict,
  ordered_quantity integer not null check (ordered_quantity > 0),
  received_quantity integer not null default 0 check (received_quantity >= 0 and received_quantity <= ordered_quantity),
  unit_cost numeric(14,2) not null check (unit_cost >= 0),
  line_total numeric(16,2) generated always as (ordered_quantity * unit_cost) stored,
  product_title_snapshot text not null,
  sku_snapshot text not null default '',
  created_at timestamptz not null default now(),
  unique(purchase_order_id, product_id)
);

create table if not exists own_business.goods_receipts (
  id uuid primary key default gen_random_uuid(),
  grn_no text not null unique,
  purchase_order_id uuid not null references own_business.purchase_orders(id) on delete restrict,
  status text not null default 'received' check (status in ('received','inspection_pending','accepted','partially_accepted','rejected')),
  supplier_delivery_ref text not null default '',
  received_by uuid not null references auth.users(id),
  received_at timestamptz not null default now(),
  note text not null default ''
);
create index if not exists own_goods_receipts_po_created_idx
  on own_business.goods_receipts(purchase_order_id, received_at desc);

create table if not exists own_business.goods_receipt_items (
  id uuid primary key default gen_random_uuid(),
  goods_receipt_id uuid not null references own_business.goods_receipts(id) on delete restrict,
  purchase_order_item_id uuid not null references own_business.purchase_order_items(id) on delete restrict,
  received_quantity integer not null check (received_quantity > 0),
  accepted_quantity integer not null default 0 check (accepted_quantity >= 0 and accepted_quantity <= received_quantity),
  rejected_quantity integer not null default 0 check (rejected_quantity >= 0 and rejected_quantity <= received_quantity),
  inspection_status text not null default 'pending'
    check (inspection_status in ('pending','accepted','partially_accepted','rejected')),
  inspection_note text not null default '',
  inspected_by uuid references auth.users(id),
  inspected_at timestamptz,
  unique(goods_receipt_id, purchase_order_item_id),
  check (accepted_quantity + rejected_quantity <= received_quantity)
);

create table if not exists own_business.supplier_invoices (
  id uuid primary key default gen_random_uuid(),
  invoice_no text not null,
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  purchase_order_id uuid references own_business.purchase_orders(id) on delete restrict,
  invoice_date date not null,
  due_date date,
  subtotal numeric(14,2) not null check (subtotal >= 0),
  freight_cost numeric(14,2) not null default 0 check (freight_cost >= 0),
  tax_amount numeric(14,2) not null default 0 check (tax_amount >= 0),
  total_amount numeric(14,2) not null check (total_amount >= 0),
  status text not null default 'pending_match'
    check (status in ('pending_match','matched','variance','approved','disputed','paid','cancelled')),
  vendor_reference text not null default '',
  note text not null default '',
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  unique(vendor_id, invoice_no)
);

create table if not exists own_business.supplier_invoice_items (
  id uuid primary key default gen_random_uuid(),
  invoice_id uuid not null references own_business.supplier_invoices(id) on delete cascade,
  purchase_order_item_id uuid references own_business.purchase_order_items(id) on delete restrict,
  product_id text not null references own_business.products(id) on delete restrict,
  invoiced_quantity integer not null check (invoiced_quantity > 0),
  unit_cost numeric(14,2) not null check (unit_cost >= 0),
  line_total numeric(16,2) generated always as (invoiced_quantity * unit_cost) stored,
  created_at timestamptz not null default now()
);

create table if not exists own_business.procurement_audit (
  id bigint generated always as identity primary key,
  entity_type text not null,
  entity_id uuid not null,
  action text not null,
  actor_id uuid references auth.users(id),
  details jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create index if not exists own_procurement_audit_entity_idx
  on own_business.procurement_audit(entity_type, entity_id, created_at desc);

alter table own_business.procurement_vendors enable row level security;
alter table own_business.purchase_requisitions enable row level security;
alter table own_business.purchase_requisition_items enable row level security;
alter table own_business.purchase_orders enable row level security;
alter table own_business.purchase_order_items enable row level security;
alter table own_business.goods_receipts enable row level security;
alter table own_business.goods_receipt_items enable row level security;
alter table own_business.supplier_invoices enable row level security;
alter table own_business.supplier_invoice_items enable row level security;
alter table own_business.procurement_audit enable row level security;
revoke all on own_business.procurement_vendors, own_business.purchase_requisitions,
  own_business.purchase_requisition_items, own_business.purchase_orders,
  own_business.purchase_order_items, own_business.goods_receipts,
  own_business.goods_receipt_items, own_business.supplier_invoices,
  own_business.supplier_invoice_items, own_business.procurement_audit
from public, anon, authenticated;

create or replace function private.admin_create_own_purchase_requisition(
  p_items jsonb,
  p_reason text,
  p_priority text default 'normal',
  p_required_by date default null
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_id uuid := gen_random_uuid();
  v_no text := 'PR-' || to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD') || '-' || upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_item jsonb;
  v_product own_business.products%rowtype;
  v_seen text[] := '{}';
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  if jsonb_typeof(p_items) <> 'array' or jsonb_array_length(p_items) not between 1 and 100 then
    raise exception 'Requisition must contain between 1 and 100 items' using errcode='22023';
  end if;
  if nullif(btrim(p_reason),'') is null or length(p_reason) > 2000 then
    raise exception 'A requisition reason is required' using errcode='22023';
  end if;
  if p_priority not in ('low','normal','high','urgent') then raise exception 'Invalid priority' using errcode='22023'; end if;
  insert into own_business.purchase_requisitions(id,requisition_no,status,priority,requested_by,required_by,reason)
  values(v_id,v_no,'submitted',p_priority,auth.uid(),p_required_by,btrim(p_reason));
  for v_item in select value from jsonb_array_elements(p_items) loop
    if coalesce(v_item->>'product_id','') = any(v_seen) then raise exception 'Duplicate product in requisition' using errcode='23505'; end if;
    v_seen := array_append(v_seen, v_item->>'product_id');
    select * into v_product from own_business.products
      where id = v_item->>'product_id' and supplier_id='own';
    if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;
    if coalesce((v_item->>'quantity')::integer,0) <= 0 then raise exception 'Invalid requisition quantity' using errcode='22023'; end if;
    insert into own_business.purchase_requisition_items(requisition_id,product_id,requested_quantity,note)
    values(v_id,v_product.id,(v_item->>'quantity')::integer,left(coalesce(v_item->>'note',''),1000));
  end loop;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('requisition',v_id,'submitted',auth.uid(),jsonb_build_object('requisition_no',v_no,'item_count',jsonb_array_length(p_items)));
  return v_id;
end;
$$;

create or replace function private.admin_review_own_purchase_requisition(
  p_requisition_id uuid,
  p_decision text,
  p_items jsonb default '[]'::jsonb,
  p_note text default ''
) returns void
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_req own_business.purchase_requisitions%rowtype; v_item jsonb; v_qty integer;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  if p_decision not in ('approved','rejected') then raise exception 'Invalid requisition decision' using errcode='22023'; end if;
  select * into v_req from own_business.purchase_requisitions where id=p_requisition_id for update;
  if not found or v_req.status <> 'submitted' then raise exception 'Requisition is not awaiting review' using errcode='55000'; end if;
  if p_decision='approved' then
    if jsonb_typeof(p_items) <> 'array' then raise exception 'Approved quantities are required' using errcode='22023'; end if;
    for v_item in select value from jsonb_array_elements(p_items) loop
      v_qty := coalesce((v_item->>'quantity')::integer,0);
      if v_qty <= 0 then raise exception 'Approved quantity must be positive' using errcode='22023'; end if;
      update own_business.purchase_requisition_items
        set approved_quantity=v_qty
        where requisition_id=p_requisition_id and product_id=v_item->>'product_id';
      if not found then raise exception 'Requisition item not found' using errcode='P0002'; end if;
    end loop;
    if exists(select 1 from own_business.purchase_requisition_items where requisition_id=p_requisition_id and approved_quantity is null) then
      raise exception 'Every requisition item needs an approved quantity' using errcode='22023';
    end if;
  end if;
  update own_business.purchase_requisitions set status=p_decision,approved_by=auth.uid(),approved_at=now(),
    decision_note=left(coalesce(p_note,''),2000),updated_at=now() where id=p_requisition_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('requisition',p_requisition_id,p_decision,auth.uid(),jsonb_build_object('note',left(coalesce(p_note,''),2000)));
end;
$$;

create or replace function private.admin_issue_own_purchase_order(
  p_requisition_id uuid,
  p_vendor_id uuid,
  p_items jsonb,
  p_expected_at date default null,
  p_freight_cost numeric default 0,
  p_handling_cost numeric default 0,
  p_other_cost numeric default 0,
  p_notes text default ''
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_id uuid := gen_random_uuid();
  v_no text := 'PO-' || to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD') || '-' || upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_req own_business.purchase_requisitions%rowtype;
  v_vendor own_business.procurement_vendors%rowtype;
  v_item jsonb;
  v_product own_business.products%rowtype;
  v_qty integer;
  v_cost numeric(14,2);
  v_subtotal numeric(14,2):=0;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select * into v_req from own_business.purchase_requisitions where id=p_requisition_id for update;
  if not found or v_req.status <> 'approved' then raise exception 'Only approved requisitions can become purchase orders' using errcode='55000'; end if;
  select * into v_vendor from own_business.procurement_vendors where id=p_vendor_id and status='active';
  if not found then raise exception 'Active procurement vendor not found' using errcode='P0002'; end if;
  if coalesce(p_freight_cost,0)<0 or coalesce(p_handling_cost,0)<0 or coalesce(p_other_cost,0)<0 then raise exception 'Purchase order costs cannot be negative' using errcode='22023'; end if;
  if jsonb_typeof(p_items)<>'array' or jsonb_array_length(p_items)=0 then raise exception 'Purchase order items are required' using errcode='22023'; end if;
  insert into own_business.purchase_orders(id,po_no,requisition_id,vendor_id,status,subtotal,freight_cost,handling_cost,other_cost,expected_at,payment_terms_snapshot,vendor_name_snapshot,notes,issued_by)
  values(v_id,v_no,p_requisition_id,p_vendor_id,'issued',0,p_freight_cost,p_handling_cost,p_other_cost,p_expected_at,
    v_vendor.payment_terms_days::text || ' days',v_vendor.legal_name,left(coalesce(p_notes,''),2000),auth.uid());
  for v_item in select value from jsonb_array_elements(p_items) loop
    v_qty:=coalesce((v_item->>'quantity')::integer,0);
    v_cost:=round(coalesce((v_item->>'unit_cost')::numeric,-1),2);
    if v_qty<=0 or v_cost<0 then raise exception 'Invalid purchase order line' using errcode='22023'; end if;
    select * into v_product from own_business.products where id=v_item->>'product_id' and supplier_id='own';
    if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;
    if not exists(select 1 from own_business.purchase_requisition_items where requisition_id=p_requisition_id and product_id=v_product.id and approved_quantity>=v_qty) then
      raise exception 'Purchase order quantity exceeds approved requisition' using errcode='22023';
    end if;
    insert into own_business.purchase_order_items(purchase_order_id,product_id,ordered_quantity,unit_cost,product_title_snapshot,sku_snapshot)
    values(v_id,v_product.id,v_qty,v_cost,v_product.title,coalesce(v_product.supplier_product_id,''));
    v_subtotal:=v_subtotal+(v_qty*v_cost);
  end loop;
  update own_business.purchase_orders set subtotal=v_subtotal where id=v_id;
  update own_business.purchase_requisitions set status='converted',updated_at=now() where id=p_requisition_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('purchase_order',v_id,'issued',auth.uid(),jsonb_build_object('po_no',v_no,'subtotal',v_subtotal,'vendor_id',p_vendor_id));
  return v_id;
end;
$$;

create or replace function private.admin_receive_own_purchase_order(
  p_purchase_order_id uuid,
  p_items jsonb,
  p_supplier_delivery_ref text default '',
  p_note text default ''
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_grn uuid:=gen_random_uuid();
  v_grn_no text:='GRN-' || to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD') || '-' || upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_po own_business.purchase_orders%rowtype;
  v_line own_business.purchase_order_items%rowtype;
  v_item jsonb;
  v_qty integer;
  v_stock integer;
  v_old_cost numeric(12,2);
  v_unit_cost numeric(14,2);
  v_purchase_id uuid;
  v_vendor_name text;
  v_all_received boolean;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select * into v_po from own_business.purchase_orders where id=p_purchase_order_id for update;
  if not found or v_po.status not in ('issued','partially_received') then raise exception 'Purchase order cannot receive more goods' using errcode='55000'; end if;
  if jsonb_typeof(p_items)<>'array' or jsonb_array_length(p_items)=0 then raise exception 'Receipt lines are required' using errcode='22023'; end if;
  insert into own_business.goods_receipts(id,grn_no,purchase_order_id,status,supplier_delivery_ref,received_by,note)
  values(v_grn,v_grn_no,p_purchase_order_id,'inspection_pending',left(coalesce(p_supplier_delivery_ref,''),200),auth.uid(),left(coalesce(p_note,''),2000));
  for v_item in select value from jsonb_array_elements(p_items) loop
    select * into v_line from own_business.purchase_order_items
      where id=(v_item->>'purchase_order_item_id')::uuid and purchase_order_id=p_purchase_order_id for update;
    if not found then raise exception 'Purchase order line not found' using errcode='P0002'; end if;
    v_qty:=coalesce((v_item->>'received_quantity')::integer,0);
    if v_qty<=0 or v_line.received_quantity+v_qty>v_line.ordered_quantity then raise exception 'Receipt quantity exceeds outstanding order quantity' using errcode='22023'; end if;
    update own_business.purchase_order_items set received_quantity=received_quantity+v_qty where id=v_line.id;
    insert into own_business.goods_receipt_items(goods_receipt_id,purchase_order_item_id,received_quantity)
    values(v_grn,v_line.id,v_qty);
  end loop;
  select bool_and(received_quantity=ordered_quantity) into v_all_received
    from own_business.purchase_order_items where purchase_order_id=p_purchase_order_id;
  update own_business.purchase_orders set status=case when v_all_received then 'received' else 'partially_received' end,updated_at=now()
    where id=p_purchase_order_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('goods_receipt',v_grn,'received_pending_inspection',auth.uid(),jsonb_build_object('grn_no',v_grn_no,'purchase_order_id',p_purchase_order_id));
  return v_grn;
end;
$$;

create or replace function private.admin_inspect_own_goods_receipt(
  p_goods_receipt_id uuid,
  p_items jsonb,
  p_note text default ''
) returns void
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_receipt own_business.goods_receipts%rowtype;
  v_item jsonb;
  v_line own_business.goods_receipt_items%rowtype;
  v_po_item own_business.purchase_order_items%rowtype;
  v_product own_business.products%rowtype;
  v_accepted integer;
  v_rejected integer;
  v_stock integer;
  v_cost numeric(12,2);
  v_purchase_id uuid;
  v_vendor text;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select * into v_receipt from own_business.goods_receipts where id=p_goods_receipt_id for update;
  if not found or v_receipt.status<>'inspection_pending' then raise exception 'Goods receipt is not awaiting inspection' using errcode='55000'; end if;
  for v_item in select value from jsonb_array_elements(p_items) loop
    select * into v_line from own_business.goods_receipt_items
      where id=(v_item->>'receipt_item_id')::uuid and goods_receipt_id=p_goods_receipt_id for update;
    if not found then raise exception 'Receipt line not found' using errcode='P0002'; end if;
    v_accepted:=coalesce((v_item->>'accepted_quantity')::integer,0);
    v_rejected:=coalesce((v_item->>'rejected_quantity')::integer,0);
    if v_accepted<0 or v_rejected<0 or v_accepted+v_rejected>v_line.received_quantity then raise exception 'Invalid inspection quantities' using errcode='22023'; end if;
    if v_accepted+v_rejected<>v_line.received_quantity then raise exception 'Every received unit must be accepted or rejected' using errcode='22023'; end if;
    select * into v_po_item from own_business.purchase_order_items where id=v_line.purchase_order_item_id;
    select * into v_product from own_business.products where id=v_po_item.product_id for update;
    if v_accepted>0 then
      v_stock:=coalesce(v_product.stock,0);
      v_cost:=coalesce(v_product.purchase_price,0);
      update own_business.products set stock=v_stock+v_accepted,
        purchase_price=case when v_stock=0 then v_po_item.unit_cost else round(((v_stock*v_cost)+(v_accepted*v_po_item.unit_cost))/(v_stock+v_accepted),2) end,
        updated_at=now() where id=v_product.id;
      insert into own_business.inventory_purchases(product_id,quantity,unit_cost,vendor_name,invoice_ref,note,created_by)
      select v_product.id,v_accepted,v_po_item.unit_cost,po.vendor_name_snapshot,'',
        'GRN ' || v_receipt.grn_no || ' • ' || left(coalesce(p_note,''),1000),auth.uid()
      from own_business.purchase_orders po where po.id=v_receipt.purchase_order_id
      returning id into v_purchase_id;
    end if;
    update own_business.goods_receipt_items set accepted_quantity=v_accepted,rejected_quantity=v_rejected,
      inspection_status=case when v_accepted=0 then 'rejected' when v_rejected=0 then 'accepted' else 'partially_accepted' end,
      inspection_note=left(coalesce(v_item->>'note',''),1000),inspected_by=auth.uid(),inspected_at=now()
      where id=v_line.id;
  end loop;
  if exists(select 1 from own_business.goods_receipt_items where goods_receipt_id=p_goods_receipt_id and inspection_status='pending') then
    raise exception 'Every receipt line must be inspected' using errcode='22023';
  end if;
  update own_business.goods_receipts set status=case
    when not exists(select 1 from own_business.goods_receipt_items where goods_receipt_id=p_goods_receipt_id and accepted_quantity>0) then 'rejected'
    when exists(select 1 from own_business.goods_receipt_items where goods_receipt_id=p_goods_receipt_id and rejected_quantity>0) then 'partially_accepted'
    else 'accepted' end where id=p_goods_receipt_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('goods_receipt',p_goods_receipt_id,'inspection_completed',auth.uid(),jsonb_build_object('note',left(coalesce(p_note,''),2000)));
end;
$$;

create or replace function private.admin_get_own_procurement_overview()
returns jsonb language plpgsql stable security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  return jsonb_build_object(
    'vendor_count',(select count(*) from own_business.procurement_vendors where status='active'),
    'pending_requisitions',(select count(*) from own_business.purchase_requisitions where status='submitted'),
    'open_purchase_orders',(select count(*) from own_business.purchase_orders where status in ('issued','partially_received')),
    'pending_inspections',(select count(*) from own_business.goods_receipts where status='inspection_pending'),
    'recent_requisitions',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (
      select id,requisition_no,status,priority,reason,required_by,created_at from own_business.purchase_requisitions order by created_at desc limit 20
    ) x),'[]'::jsonb),
    'recent_purchase_orders',coalesce((select jsonb_agg(to_jsonb(x) order by x.issued_at desc) from (
      select id,po_no,vendor_name_snapshot,status,subtotal,issued_at,expected_at from own_business.purchase_orders order by issued_at desc limit 20
    ) x),'[]'::jsonb),
    'recent_receipts',coalesce((select jsonb_agg(to_jsonb(x) order by x.received_at desc) from (
      select id,grn_no,purchase_order_id,status,received_at from own_business.goods_receipts order by received_at desc limit 20
    ) x),'[]'::jsonb)
  );
end;
$$;

revoke all on function private.admin_create_own_purchase_requisition(jsonb,text,text,date),
  private.admin_review_own_purchase_requisition(uuid,text,jsonb,text),
  private.admin_issue_own_purchase_order(uuid,uuid,jsonb,date,numeric,numeric,numeric,text),
  private.admin_receive_own_purchase_order(uuid,jsonb,text,text),
  private.admin_inspect_own_goods_receipt(uuid,jsonb,text),
  private.admin_get_own_procurement_overview()
from public, anon, authenticated;
grant execute on function private.admin_create_own_purchase_requisition(jsonb,text,text,date),
  private.admin_review_own_purchase_requisition(uuid,text,jsonb,text),
  private.admin_issue_own_purchase_order(uuid,uuid,jsonb,date,numeric,numeric,numeric,text),
  private.admin_receive_own_purchase_order(uuid,jsonb,text,text),
  private.admin_inspect_own_goods_receipt(uuid,jsonb,text),
  private.admin_get_own_procurement_overview()
to authenticated;

create or replace function public.admin_create_own_purchase_requisition(p_items jsonb,p_reason text,p_priority text default 'normal',p_required_by date default null)
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_purchase_requisition($1,$2,$3,$4) $$;
create or replace function public.admin_review_own_purchase_requisition(p_requisition_id uuid,p_decision text,p_items jsonb default '[]'::jsonb,p_note text default '')
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_purchase_requisition($1,$2,$3,$4) $$;
create or replace function public.admin_issue_own_purchase_order(p_requisition_id uuid,p_vendor_id uuid,p_items jsonb,p_expected_at date default null,p_freight_cost numeric default 0,p_handling_cost numeric default 0,p_other_cost numeric default 0,p_notes text default '')
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_issue_own_purchase_order($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_receive_own_purchase_order(p_purchase_order_id uuid,p_items jsonb,p_supplier_delivery_ref text default '',p_note text default '')
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_receive_own_purchase_order($1,$2,$3,$4) $$;
create or replace function public.admin_inspect_own_goods_receipt(p_goods_receipt_id uuid,p_items jsonb,p_note text default '')
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_inspect_own_goods_receipt($1,$2,$3) $$;
create or replace function public.admin_get_own_procurement_overview()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_procurement_overview() $$;

revoke all on function public.admin_create_own_purchase_requisition(jsonb,text,text,date),
  public.admin_review_own_purchase_requisition(uuid,text,jsonb,text),
  public.admin_issue_own_purchase_order(uuid,uuid,jsonb,date,numeric,numeric,numeric,text),
  public.admin_receive_own_purchase_order(uuid,jsonb,text,text),
  public.admin_inspect_own_goods_receipt(uuid,jsonb,text),
  public.admin_get_own_procurement_overview()
from public, anon;
grant execute on function public.admin_create_own_purchase_requisition(jsonb,text,text,date),
  public.admin_review_own_purchase_requisition(uuid,text,jsonb,text),
  public.admin_issue_own_purchase_order(uuid,uuid,jsonb,date,numeric,numeric,numeric,text),
  public.admin_receive_own_purchase_order(uuid,jsonb,text,text),
  public.admin_inspect_own_goods_receipt(uuid,jsonb,text),
  public.admin_get_own_procurement_overview()
to authenticated;

comment on table own_business.procurement_vendors is 'Own Business only vendor directory; independent from Supplier Business records.';
comment on table own_business.purchase_requisitions is 'Own Business procurement requests with approval lifecycle.';
comment on table own_business.purchase_orders is 'Own Business purchase orders; quantities are received only through GRN inspection.';
comment on table own_business.goods_receipts is 'Own Business GRN records; accepted quantities alone update Own stock.';
