-- Own Business RFQ, quotation comparison, invoice approval and procurement read models.
create table if not exists own_business.purchase_rfqs (
  id uuid primary key default gen_random_uuid(),
  rfq_no text not null unique,
  requisition_id uuid not null unique references own_business.purchase_requisitions(id) on delete restrict,
  status text not null default 'open' check (status in ('open','awarded','cancelled')),
  response_due_at date,
  notes text not null default '',
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create table if not exists own_business.purchase_rfq_vendors (
  rfq_id uuid not null references own_business.purchase_rfqs(id) on delete cascade,
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  response_status text not null default 'invited' check (response_status in ('invited','responded','declined')),
  responded_at timestamptz,
  primary key(rfq_id,vendor_id)
);
create table if not exists own_business.vendor_quotations (
  id uuid primary key default gen_random_uuid(),
  quotation_no text not null,
  rfq_id uuid not null references own_business.purchase_rfqs(id) on delete restrict,
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  valid_until date,
  delivery_days integer not null default 0 check (delivery_days between 0 and 365),
  payment_terms text not null default '',
  freight_cost numeric(14,2) not null default 0 check (freight_cost >= 0),
  other_cost numeric(14,2) not null default 0 check (other_cost >= 0),
  total_amount numeric(16,2) not null default 0 check (total_amount >= 0),
  status text not null default 'submitted' check (status in ('submitted','accepted','rejected','expired')),
  note text not null default '',
  recorded_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  unique(rfq_id,vendor_id,quotation_no)
);
create table if not exists own_business.vendor_quotation_items (
  id uuid primary key default gen_random_uuid(),
  quotation_id uuid not null references own_business.vendor_quotations(id) on delete cascade,
  requisition_item_id uuid not null references own_business.purchase_requisition_items(id) on delete restrict,
  product_id text not null references own_business.products(id) on delete restrict,
  offered_quantity integer not null check (offered_quantity > 0),
  unit_cost numeric(14,2) not null check (unit_cost >= 0),
  line_total numeric(16,2) generated always as (offered_quantity * unit_cost) stored,
  unique(quotation_id,requisition_item_id)
);
create index if not exists own_vendor_quotations_rfq_idx
  on own_business.vendor_quotations(rfq_id,status,total_amount);

alter table own_business.purchase_rfqs enable row level security;
alter table own_business.purchase_rfq_vendors enable row level security;
alter table own_business.vendor_quotations enable row level security;
alter table own_business.vendor_quotation_items enable row level security;
revoke all on own_business.purchase_rfqs, own_business.purchase_rfq_vendors,
  own_business.vendor_quotations, own_business.vendor_quotation_items
from public, anon, authenticated;

create or replace function private.admin_create_own_purchase_rfq(
  p_requisition_id uuid,p_vendor_ids uuid[],p_response_due_at date default null,p_notes text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_no text:='RFQ-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8)); v_req own_business.purchase_requisitions%rowtype; v_vendor uuid;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select * into v_req from own_business.purchase_requisitions where id=p_requisition_id and status='approved' for update;
  if not found then raise exception 'Only approved requisitions can create an RFQ' using errcode='55000'; end if;
  if coalesce(array_length(p_vendor_ids,1),0)<1 or array_length(p_vendor_ids,1)>30 then raise exception 'Select between 1 and 30 vendors' using errcode='22023'; end if;
  if exists(select 1 from unnest(p_vendor_ids) x group by x having count(*)>1) then raise exception 'Duplicate vendor invitation' using errcode='23505'; end if;
  insert into own_business.purchase_rfqs(id,rfq_no,requisition_id,response_due_at,notes,created_by)
  values(v_id,v_no,p_requisition_id,p_response_due_at,left(coalesce(p_notes,''),2000),auth.uid());
  foreach v_vendor in array p_vendor_ids loop
    if not exists(select 1 from own_business.procurement_vendors where id=v_vendor and status='active') then raise exception 'Active vendor not found' using errcode='P0002'; end if;
    insert into own_business.purchase_rfq_vendors(rfq_id,vendor_id) values(v_id,v_vendor);
  end loop;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('rfq',v_id,'created',auth.uid(),jsonb_build_object('requisition_id',p_requisition_id,'vendor_count',array_length(p_vendor_ids,1)));
  return v_id;
end;
$$;

create or replace function private.admin_record_own_vendor_quotation(
  p_rfq_id uuid,p_vendor_id uuid,p_quotation_no text,p_items jsonb,
  p_valid_until date default null,p_delivery_days integer default 0,
  p_payment_terms text default '',p_freight_cost numeric default 0,
  p_other_cost numeric default 0,p_note text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_rfq own_business.purchase_rfqs%rowtype; v_item jsonb; v_req_item own_business.purchase_requisition_items%rowtype; v_cost numeric(14,2); v_qty integer; v_total numeric(16,2):=0;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select * into v_rfq from own_business.purchase_rfqs where id=p_rfq_id and status='open';
  if not found then raise exception 'RFQ is not open' using errcode='55000'; end if;
  if not exists(select 1 from own_business.purchase_rfq_vendors where rfq_id=p_rfq_id and vendor_id=p_vendor_id) then raise exception 'Vendor was not invited to this RFQ' using errcode='42501'; end if;
  if nullif(btrim(p_quotation_no),'') is null or jsonb_typeof(p_items)<>'array' or jsonb_array_length(p_items)=0 then raise exception 'Quotation number and line items are required' using errcode='22023'; end if;
  if p_delivery_days not between 0 and 365 or coalesce(p_freight_cost,0)<0 or coalesce(p_other_cost,0)<0 then raise exception 'Invalid quotation terms' using errcode='22023'; end if;
  insert into own_business.vendor_quotations(id,quotation_no,rfq_id,vendor_id,valid_until,delivery_days,payment_terms,freight_cost,other_cost,note,recorded_by)
  values(v_id,btrim(p_quotation_no),p_rfq_id,p_vendor_id,p_valid_until,p_delivery_days,left(coalesce(p_payment_terms,''),500),p_freight_cost,p_other_cost,left(coalesce(p_note,''),2000),auth.uid());
  for v_item in select value from jsonb_array_elements(p_items) loop
    select * into v_req_item from own_business.purchase_requisition_items
      where id=(v_item->>'requisition_item_id')::uuid and requisition_id=v_rfq.requisition_id;
    if not found then raise exception 'Quotation line does not belong to RFQ requisition' using errcode='22023'; end if;
    v_qty:=coalesce((v_item->>'quantity')::integer,0); v_cost:=round(coalesce((v_item->>'unit_cost')::numeric,-1),2);
    if v_qty<=0 or v_qty>coalesce(v_req_item.approved_quantity,0) or v_cost<0 then raise exception 'Invalid quoted quantity or cost' using errcode='22023'; end if;
    insert into own_business.vendor_quotation_items(quotation_id,requisition_item_id,product_id,offered_quantity,unit_cost)
    values(v_id,v_req_item.id,v_req_item.product_id,v_qty,v_cost);
    v_total:=v_total+(v_qty*v_cost);
  end loop;
  v_total:=v_total+coalesce(p_freight_cost,0)+coalesce(p_other_cost,0);
  update own_business.vendor_quotations set total_amount=v_total where id=v_id;
  update own_business.purchase_rfq_vendors set response_status='responded',responded_at=now()
    where rfq_id=p_rfq_id and vendor_id=p_vendor_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('quotation',v_id,'recorded',auth.uid(),jsonb_build_object('rfq_id',p_rfq_id,'vendor_id',p_vendor_id,'total_amount',v_total));
  return v_id;
end;
$$;

create or replace function private.admin_compare_own_vendor_quotations(p_rfq_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  if not exists(select 1 from own_business.purchase_rfqs where id=p_rfq_id) then raise exception 'RFQ not found' using errcode='P0002'; end if;
  return coalesce((select jsonb_agg(jsonb_build_object(
    'id',q.id,'quotation_no',q.quotation_no,'vendor_id',q.vendor_id,'vendor_name',v.legal_name,
    'valid_until',q.valid_until,'delivery_days',q.delivery_days,'payment_terms',q.payment_terms,
    'freight_cost',q.freight_cost,'other_cost',q.other_cost,'total_amount',q.total_amount,
    'status',q.status,'lines',(select jsonb_agg(jsonb_build_object(
      'requisition_item_id',qi.requisition_item_id,'product_id',qi.product_id,
      'product_title',p.title,'quantity',qi.offered_quantity,'unit_cost',qi.unit_cost,'line_total',qi.line_total
    )) from own_business.vendor_quotation_items qi join own_business.products p on p.id=qi.product_id where qi.quotation_id=q.id)
  ) order by q.total_amount,q.delivery_days,q.created_at)
  from own_business.vendor_quotations q join own_business.procurement_vendors v on v.id=q.vendor_id
  where q.rfq_id=p_rfq_id and q.status='submitted'),'[]'::jsonb);
end;
$$;

create or replace function private.admin_award_own_vendor_quotation(
  p_quotation_id uuid,p_notes text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_quote own_business.vendor_quotations%rowtype; v_rfq own_business.purchase_rfqs%rowtype; v_po uuid; v_items jsonb;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select * into v_quote from own_business.vendor_quotations where id=p_quotation_id and status='submitted' for update;
  if not found then raise exception 'Submitted quotation not found' using errcode='P0002'; end if;
  select * into v_rfq from own_business.purchase_rfqs where id=v_quote.rfq_id and status='open' for update;
  if not found then raise exception 'RFQ is no longer open' using errcode='55000'; end if;
  select jsonb_agg(jsonb_build_object('product_id',qi.product_id,'quantity',qi.offered_quantity,'unit_cost',qi.unit_cost))
    into v_items from own_business.vendor_quotation_items qi where qi.quotation_id=p_quotation_id;
  v_po:=private.admin_issue_own_purchase_order(
    v_rfq.requisition_id,v_quote.vendor_id,v_items,
    current_date+v_quote.delivery_days,v_quote.freight_cost,0,v_quote.other_cost,p_notes
  );
  update own_business.vendor_quotations set status='accepted' where id=p_quotation_id;
  update own_business.vendor_quotations set status='rejected'
    where rfq_id=v_quote.rfq_id and id<>p_quotation_id and status='submitted';
  update own_business.purchase_rfqs set status='awarded',updated_at=now() where id=v_quote.rfq_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('quotation',p_quotation_id,'awarded',auth.uid(),jsonb_build_object('purchase_order_id',v_po));
  return v_po;
end;
$$;

create or replace function private.admin_review_own_supplier_invoice(
  p_invoice_id uuid,p_decision text,p_reason text default ''
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_invoice own_business.supplier_invoices%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance approval permission required' using errcode='42501'; end if;
  if p_decision not in ('approve','dispute') then raise exception 'Invalid invoice decision' using errcode='22023'; end if;
  if p_decision='dispute' and nullif(btrim(p_reason),'') is null then raise exception 'Dispute reason is required' using errcode='22023'; end if;
  select * into v_invoice from own_business.supplier_invoices where id=p_invoice_id for update;
  if not found or v_invoice.status not in ('matched','variance','disputed') then raise exception 'Invoice is not reviewable' using errcode='55000'; end if;
  if p_decision='approve' and v_invoice.status='variance' and nullif(btrim(p_reason),'') is null then
    raise exception 'Variance override requires an explicit reason' using errcode='22023';
  end if;
  update own_business.supplier_invoices set status=case when p_decision='approve' then 'approved' else 'disputed' end
    where id=p_invoice_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_invoice',p_invoice_id,case when p_decision='approve' then 'approved' else 'disputed' end,
    auth.uid(),jsonb_build_object('reason',left(coalesce(p_reason,''),2000),'previous_status',v_invoice.status));
end;
$$;

create or replace function private.admin_get_own_purchase_order_detail(p_purchase_order_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select to_jsonb(po)||jsonb_build_object('items',coalesce((
    select jsonb_agg(to_jsonb(x) order by x.product_title_snapshot)
    from (select i.id,i.product_id,i.product_title_snapshot,i.sku_snapshot,i.ordered_quantity,
      i.received_quantity,i.ordered_quantity-i.received_quantity as outstanding_quantity,i.unit_cost,i.line_total
      from own_business.purchase_order_items i where i.purchase_order_id=po.id) x
  ),'[]'::jsonb)) into v_result from own_business.purchase_orders po where po.id=p_purchase_order_id;
  if v_result is null then raise exception 'Purchase order not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

create or replace function private.admin_get_own_goods_receipt_detail(p_goods_receipt_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select to_jsonb(gr)||jsonb_build_object('items',coalesce((
    select jsonb_agg(jsonb_build_object('id',gri.id,'purchase_order_item_id',gri.purchase_order_item_id,
      'product_id',poi.product_id,'product_title',poi.product_title_snapshot,
      'received_quantity',gri.received_quantity,'accepted_quantity',gri.accepted_quantity,
      'rejected_quantity',gri.rejected_quantity,'inspection_status',gri.inspection_status,
      'inspection_note',gri.inspection_note)
    order by poi.product_title_snapshot)
    from own_business.goods_receipt_items gri
    join own_business.purchase_order_items poi on poi.id=gri.purchase_order_item_id
    where gri.goods_receipt_id=gr.id
  ),'[]'::jsonb)) into v_result from own_business.goods_receipts gr where gr.id=p_goods_receipt_id;
  if v_result is null then raise exception 'Goods receipt not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_create_own_purchase_rfq(uuid,uuid[],date,text),
  private.admin_record_own_vendor_quotation(uuid,uuid,text,jsonb,date,integer,text,numeric,numeric,text),
  private.admin_compare_own_vendor_quotations(uuid),
  private.admin_award_own_vendor_quotation(uuid,text),
  private.admin_review_own_supplier_invoice(uuid,text,text),
  private.admin_get_own_purchase_order_detail(uuid),
  private.admin_get_own_goods_receipt_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_create_own_purchase_rfq(uuid,uuid[],date,text),
  private.admin_record_own_vendor_quotation(uuid,uuid,text,jsonb,date,integer,text,numeric,numeric,text),
  private.admin_compare_own_vendor_quotations(uuid),
  private.admin_award_own_vendor_quotation(uuid,text),
  private.admin_review_own_supplier_invoice(uuid,text,text),
  private.admin_get_own_purchase_order_detail(uuid),
  private.admin_get_own_goods_receipt_detail(uuid)
to authenticated;

create or replace function public.admin_create_own_purchase_rfq(p_requisition_id uuid,p_vendor_ids uuid[],p_response_due_at date default null,p_notes text default '')
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_purchase_rfq($1,$2,$3,$4) $$;
create or replace function public.admin_record_own_vendor_quotation(
  p_rfq_id uuid,p_vendor_id uuid,p_quotation_no text,p_items jsonb,p_valid_until date default null,
  p_delivery_days integer default 0,p_payment_terms text default '',p_freight_cost numeric default 0,
  p_other_cost numeric default 0,p_note text default ''
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_own_vendor_quotation($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) $$;
create or replace function public.admin_compare_own_vendor_quotations(p_rfq_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_compare_own_vendor_quotations($1) $$;
create or replace function public.admin_award_own_vendor_quotation(p_quotation_id uuid,p_notes text default '')
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_award_own_vendor_quotation($1,$2) $$;
create or replace function public.admin_review_own_supplier_invoice(p_invoice_id uuid,p_decision text,p_reason text default '')
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_supplier_invoice($1,$2,$3) $$;
create or replace function public.admin_get_own_purchase_order_detail(p_purchase_order_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_purchase_order_detail($1) $$;
create or replace function public.admin_get_own_goods_receipt_detail(p_goods_receipt_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_goods_receipt_detail($1) $$;

revoke all on function public.admin_create_own_purchase_rfq(uuid,uuid[],date,text),
  public.admin_record_own_vendor_quotation(uuid,uuid,text,jsonb,date,integer,text,numeric,numeric,text),
  public.admin_compare_own_vendor_quotations(uuid),
  public.admin_award_own_vendor_quotation(uuid,text),
  public.admin_review_own_supplier_invoice(uuid,text,text),
  public.admin_get_own_purchase_order_detail(uuid),
  public.admin_get_own_goods_receipt_detail(uuid)
from public,anon;
grant execute on function public.admin_create_own_purchase_rfq(uuid,uuid[],date,text),
  public.admin_record_own_vendor_quotation(uuid,uuid,text,jsonb,date,integer,text,numeric,numeric,text),
  public.admin_compare_own_vendor_quotations(uuid),
  public.admin_award_own_vendor_quotation(uuid,text),
  public.admin_review_own_supplier_invoice(uuid,text,text),
  public.admin_get_own_purchase_order_detail(uuid),
  public.admin_get_own_goods_receipt_detail(uuid)
to authenticated;
