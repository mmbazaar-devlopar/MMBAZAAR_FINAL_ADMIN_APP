-- Own Business PO delivery destination: explicit warehouse selection and immutable address snapshot.
alter table own_business.purchase_orders
  add column if not exists warehouse_id uuid references own_business.warehouses(id) on delete restrict,
  add column if not exists delivery_address_snapshot jsonb,
  add column if not exists delivery_warehouse_version bigint,
  add column if not exists delivery_address_captured_at timestamptz;

alter table own_business.purchase_orders
  drop constraint if exists own_purchase_orders_delivery_snapshot_shape;
alter table own_business.purchase_orders
  add constraint own_purchase_orders_delivery_snapshot_shape check (
    (warehouse_id is null and delivery_address_snapshot is null
      and delivery_warehouse_version is null and delivery_address_captured_at is null)
    or
    (warehouse_id is not null and jsonb_typeof(delivery_address_snapshot)='object'
      and delivery_warehouse_version > 0 and delivery_address_captured_at is not null)
  );

create index if not exists own_purchase_orders_warehouse_issued_idx
  on own_business.purchase_orders(warehouse_id,issued_at desc)
  where warehouse_id is not null;

create or replace function private.prevent_own_purchase_order_delivery_snapshot_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if old.warehouse_id is distinct from new.warehouse_id
    or old.delivery_address_snapshot is distinct from new.delivery_address_snapshot
    or old.delivery_warehouse_version is distinct from new.delivery_warehouse_version
    or old.delivery_address_captured_at is distinct from new.delivery_address_captured_at then
    raise exception 'Purchase Order delivery destination snapshot is immutable' using errcode='55000';
  end if;
  return new;
end $$;
revoke all on function private.prevent_own_purchase_order_delivery_snapshot_mutation() from public,anon,authenticated;
drop trigger if exists own_purchase_orders_delivery_snapshot_immutable on own_business.purchase_orders;
create trigger own_purchase_orders_delivery_snapshot_immutable
before update of warehouse_id,delivery_address_snapshot,delivery_warehouse_version,delivery_address_captured_at
on own_business.purchase_orders for each row
execute function private.prevent_own_purchase_order_delivery_snapshot_mutation();

create or replace function private.admin_issue_own_purchase_order_with_warehouse(
  p_requisition_id uuid,
  p_vendor_id uuid,
  p_items jsonb,
  p_warehouse_id uuid,
  p_expected_at date default null,
  p_freight_cost numeric default 0,
  p_handling_cost numeric default 0,
  p_other_cost numeric default 0,
  p_notes text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_id uuid:=gen_random_uuid();
  v_no text:='PO-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_req own_business.purchase_requisitions%rowtype;
  v_vendor own_business.procurement_vendors%rowtype;
  v_warehouse own_business.warehouses%rowtype;
  v_item jsonb;
  v_product own_business.products%rowtype;
  v_qty integer;
  v_cost numeric(14,2);
  v_subtotal numeric(14,2):=0;
  v_snapshot jsonb;
  v_captured_at timestamptz:=clock_timestamp();
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  select * into v_req from own_business.purchase_requisitions
    where id=p_requisition_id for update;
  if not found or v_req.status<>'approved' then
    raise exception 'Only approved requisitions can become purchase orders' using errcode='55000';
  end if;
  select * into v_vendor from own_business.procurement_vendors
    where id=p_vendor_id and status='active' for update;
  if not found then raise exception 'Active procurement vendor not found' using errcode='P0002'; end if;

  -- Serialize PO issuance against warehouse archive/reactivation and address edits.
  select * into v_warehouse from own_business.warehouses
    where id=p_warehouse_id for update;
  if not found then raise exception 'Own warehouse not found' using errcode='P0002'; end if;
  if v_warehouse.status<>'active' then
    raise exception 'Selected Own warehouse is not active; refresh and select an active destination'
      using errcode='55000';
  end if;

  if coalesce(p_freight_cost,0)<0 or coalesce(p_handling_cost,0)<0 or coalesce(p_other_cost,0)<0 then
    raise exception 'Purchase order costs cannot be negative' using errcode='22023';
  end if;
  if jsonb_typeof(p_items)<>'array' or jsonb_array_length(p_items)=0 then
    raise exception 'Purchase order items are required' using errcode='22023';
  end if;

  v_snapshot:=jsonb_build_object(
    'warehouse_id',v_warehouse.id,
    'warehouse_code',v_warehouse.warehouse_code,
    'warehouse_name',v_warehouse.name,
    'address_line1',v_warehouse.address_line1,
    'address_line2',v_warehouse.address_line2,
    'area',v_warehouse.area,
    'city',v_warehouse.city,
    'district',v_warehouse.district,
    'postal_code',v_warehouse.postal_code,
    'country_code',v_warehouse.country_code,
    'receiving_contact_name',v_warehouse.contact_name,
    'receiving_contact_phone',v_warehouse.contact_phone,
    'warehouse_version',v_warehouse.version,
    'captured_at',v_captured_at
  );

  insert into own_business.purchase_orders(
    id,po_no,requisition_id,vendor_id,status,subtotal,freight_cost,handling_cost,other_cost,
    expected_at,payment_terms_snapshot,vendor_name_snapshot,notes,issued_by,
    warehouse_id,delivery_address_snapshot,delivery_warehouse_version,delivery_address_captured_at
  ) values(
    v_id,v_no,p_requisition_id,p_vendor_id,'issued',0,p_freight_cost,p_handling_cost,p_other_cost,
    p_expected_at,v_vendor.payment_terms_days::text||' days',v_vendor.legal_name,
    left(coalesce(p_notes,''),2000),auth.uid(),
    v_warehouse.id,v_snapshot,v_warehouse.version,v_captured_at
  );

  for v_item in select value from jsonb_array_elements(p_items) loop
    v_qty:=coalesce((v_item->>'quantity')::integer,0);
    v_cost:=round(coalesce((v_item->>'unit_cost')::numeric,-1),2);
    if v_qty<=0 or v_cost<0 then raise exception 'Invalid purchase order line' using errcode='22023'; end if;
    select * into v_product from own_business.products
      where id=v_item->>'product_id' and supplier_id='own';
    if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;
    if not exists(
      select 1 from own_business.purchase_requisition_items
      where requisition_id=p_requisition_id and product_id=v_product.id and approved_quantity>=v_qty
    ) then raise exception 'Purchase order quantity exceeds approved requisition' using errcode='22023'; end if;
    insert into own_business.purchase_order_items(
      purchase_order_id,product_id,ordered_quantity,unit_cost,product_title_snapshot,sku_snapshot
    ) values(v_id,v_product.id,v_qty,v_cost,v_product.title,coalesce(v_product.supplier_product_id,''));
    v_subtotal:=v_subtotal+(v_qty*v_cost);
  end loop;

  update own_business.purchase_orders set subtotal=v_subtotal where id=v_id;
  update own_business.purchase_requisitions set status='converted',updated_at=now() where id=p_requisition_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('purchase_order',v_id,'issued',auth.uid(),jsonb_build_object(
    'po_no',v_no,'subtotal',v_subtotal,'vendor_id',p_vendor_id,
    'warehouse_id',v_warehouse.id,'warehouse_code_snapshot',v_warehouse.warehouse_code,
    'delivery_address_snapshot_version',v_warehouse.version
  ));
  return v_id;
end $$;

revoke all on function private.admin_issue_own_purchase_order_with_warehouse(
  uuid,uuid,jsonb,uuid,date,numeric,numeric,numeric,text
) from public,anon,authenticated;

-- The old private issuer has no destination input and must no longer be callable by an authenticated client.
revoke all on function private.admin_issue_own_purchase_order(
  uuid,uuid,jsonb,date,numeric,numeric,numeric,text
) from public,anon,authenticated;

create or replace function private.admin_award_own_vendor_quotation(
  p_quotation_id uuid,
  p_warehouse_id uuid,
  p_notes text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_quote own_business.vendor_quotations%rowtype;
  v_rfq own_business.purchase_rfqs%rowtype;
  v_vendor_status text;
  v_competitor record;
  v_competitor_vendor_status text;
  v_po uuid;
  v_items jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;

  select * into v_rfq from own_business.purchase_rfqs
  where id=(select rfq_id from own_business.vendor_quotations where id=p_quotation_id)
  for update;
  if not found or v_rfq.status<>'open' then
    raise exception 'RFQ is no longer open' using errcode='55000';
  end if;

  select * into v_quote from own_business.vendor_quotations
  where id=p_quotation_id and rfq_id=v_rfq.id and status='submitted'
  for update;
  if not found then raise exception 'Submitted quotation not found' using errcode='P0002'; end if;

  select status into v_vendor_status from own_business.procurement_vendors
  where id=v_quote.vendor_id for update;
  if not found then raise exception 'Procurement vendor not found' using errcode='P0002'; end if;
  if v_vendor_status<>'active' then
    raise exception 'Vendor is not eligible for a new purchase order (current status: %)',v_vendor_status
      using errcode='55000';
  end if;

  select coalesce(jsonb_agg(jsonb_build_object(
    'product_id',qi.product_id,'quantity',qi.offered_quantity,'unit_cost',qi.unit_cost
  ) order by qi.id),'[]'::jsonb)
  into v_items
  from own_business.vendor_quotation_items qi where qi.quotation_id=p_quotation_id;
  if jsonb_array_length(v_items)=0 then
    raise exception 'Quotation has no awardable line items' using errcode='22023';
  end if;

  v_po:=private.admin_issue_own_purchase_order_with_warehouse(
    v_rfq.requisition_id,v_quote.vendor_id,v_items,p_warehouse_id,
    current_date+v_quote.delivery_days,v_quote.freight_cost,0,v_quote.other_cost,p_notes
  );

  update own_business.vendor_quotations set status='accepted' where id=p_quotation_id;
  for v_competitor in
    select q.id,q.vendor_id from own_business.vendor_quotations q
    where q.rfq_id=v_quote.rfq_id and q.id<>p_quotation_id and q.status='submitted'
    order by q.id for update
  loop
    select status into v_competitor_vendor_status
    from own_business.procurement_vendors where id=v_competitor.vendor_id for update;
    update own_business.vendor_quotations set status='rejected' where id=v_competitor.id;
    insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
    values('quotation',v_competitor.id,'rejected_after_award',auth.uid(),jsonb_build_object(
      'rfq_id',v_quote.rfq_id,'awarded_quotation_id',p_quotation_id,
      'vendor_id',v_competitor.vendor_id,'vendor_status_at_award',v_competitor_vendor_status,
      'rejection_reason',case when v_competitor_vendor_status is distinct from 'active'
        then 'vendor_ineligible_at_award' else 'commercially_not_selected' end,
      'commercial_terms_preserved',true
    ));
  end loop;
  update own_business.purchase_rfqs set status='awarded',updated_at=now() where id=v_quote.rfq_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('quotation',p_quotation_id,'awarded',auth.uid(),jsonb_build_object(
    'purchase_order_id',v_po,'vendor_id',v_quote.vendor_id,
    'vendor_status_at_award',v_vendor_status,'warehouse_id',p_warehouse_id
  ));
  return v_po;
end $$;

-- Retire the destination-less award path; callers must use the explicit warehouse signature.
create or replace function private.admin_award_own_vendor_quotation(
  p_quotation_id uuid,p_notes text default ''
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Explicit Own warehouse selection is required to issue a Purchase Order'
    using errcode='22023';
end $$;

revoke all on function private.admin_award_own_vendor_quotation(uuid,uuid,text)
  from public,anon,authenticated;
grant execute on function private.admin_award_own_vendor_quotation(uuid,uuid,text) to authenticated;
revoke all on function private.admin_award_own_vendor_quotation(uuid,text)
  from public,anon,authenticated;

create or replace function public.admin_award_own_vendor_quotation(
  p_quotation_id uuid,p_warehouse_id uuid,p_notes text default ''
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_award_own_vendor_quotation($1,$2,$3) $$;
revoke all on function public.admin_award_own_vendor_quotation(uuid,text) from public,anon,authenticated;
revoke all on function public.admin_award_own_vendor_quotation(uuid,uuid,text) from public,anon;
grant execute on function public.admin_award_own_vendor_quotation(uuid,uuid,text) to authenticated;

create or replace function public.admin_issue_own_purchase_order(
  p_requisition_id uuid,p_vendor_id uuid,p_items jsonb,p_warehouse_id uuid,
  p_expected_at date default null,p_freight_cost numeric default 0,
  p_handling_cost numeric default 0,p_other_cost numeric default 0,p_notes text default ''
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_issue_own_purchase_order_with_warehouse($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;
revoke all on function public.admin_issue_own_purchase_order(
  uuid,uuid,jsonb,date,numeric,numeric,numeric,text
) from public,anon,authenticated;
revoke all on function public.admin_issue_own_purchase_order(
  uuid,uuid,jsonb,uuid,date,numeric,numeric,numeric,text
) from public,anon;
grant execute on function public.admin_issue_own_purchase_order(
  uuid,uuid,jsonb,uuid,date,numeric,numeric,numeric,text
) to authenticated;

comment on column own_business.purchase_orders.delivery_address_snapshot is
'Immutable Own warehouse address snapshot captured under a warehouse row lock at PO issuance. Historical rows issued before this contract remain null and are never backfilled from profile or vendor addresses.';
comment on function public.admin_award_own_vendor_quotation(uuid,uuid,text) is
'Awards an Own Business quotation only with an explicitly selected active Own warehouse; the warehouse is locked and its full address is snapshotted atomically into the new Purchase Order.';
