-- Own Business vendor administration and supplier invoice three-way match.
create or replace function private.admin_save_own_procurement_vendor(
  p_vendor_id uuid default null,
  p_legal_name text default '',
  p_display_name text default '',
  p_contact_name text default '',
  p_phone text default '',
  p_email text default '',
  p_address text default '',
  p_payment_terms_days integer default 0,
  p_minimum_order_value numeric default 0,
  p_lead_time_days integer default 0,
  p_notes text default ''
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_id uuid:=coalesce(p_vendor_id,gen_random_uuid()); v_code text;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  if nullif(btrim(p_legal_name),'') is null or length(p_legal_name)>200 then raise exception 'Vendor legal name is required' using errcode='22023'; end if;
  if coalesce(p_payment_terms_days,0) not between 0 and 365
     or coalesce(p_lead_time_days,0) not between 0 and 365
     or coalesce(p_minimum_order_value,0)<0 then raise exception 'Invalid vendor commercial terms' using errcode='22023'; end if;
  if p_vendor_id is null then
    v_code:='VND-' || upper(substr(replace(gen_random_uuid()::text,'-',''),1,10));
    insert into own_business.procurement_vendors(id,vendor_code,legal_name,display_name,contact_name,phone,email,address,
      payment_terms_days,minimum_order_value,lead_time_days,notes,created_by,updated_by)
    values(v_id,v_code,btrim(p_legal_name),left(btrim(coalesce(p_display_name,'')),200),
      left(btrim(coalesce(p_contact_name,'')),200),left(btrim(coalesce(p_phone,'')),40),
      left(btrim(coalesce(p_email,'')),254),left(btrim(coalesce(p_address,'')),1000),
      p_payment_terms_days,p_minimum_order_value,p_lead_time_days,left(coalesce(p_notes,''),2000),auth.uid(),auth.uid());
  else
    update own_business.procurement_vendors set legal_name=btrim(p_legal_name),
      display_name=left(btrim(coalesce(p_display_name,'')),200),contact_name=left(btrim(coalesce(p_contact_name,'')),200),
      phone=left(btrim(coalesce(p_phone,'')),40),email=left(btrim(coalesce(p_email,'')),254),
      address=left(btrim(coalesce(p_address,'')),1000),payment_terms_days=p_payment_terms_days,
      minimum_order_value=p_minimum_order_value,lead_time_days=p_lead_time_days,
      notes=left(coalesce(p_notes,''),2000),updated_by=auth.uid(),updated_at=now()
    where id=p_vendor_id and status<>'archived';
    if not found then raise exception 'Editable vendor not found' using errcode='P0002'; end if;
  end if;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id)
  values('vendor',v_id,case when p_vendor_id is null then 'created' else 'updated' end,auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_get_own_procurement_vendors()
returns jsonb
language plpgsql stable security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  return coalesce((select jsonb_agg(to_jsonb(v) order by v.legal_name)
    from (select id,vendor_code,legal_name,display_name,contact_name,phone,email,address,
      payment_terms_days,minimum_order_value,lead_time_days,status
      from own_business.procurement_vendors where status<>'archived') v),'[]'::jsonb);
end;
$$;

create or replace function private.admin_register_own_supplier_invoice(
  p_vendor_id uuid,
  p_purchase_order_id uuid,
  p_invoice_no text,
  p_invoice_date date,
  p_due_date date default null,
  p_freight_cost numeric default 0,
  p_tax_amount numeric default 0,
  p_items jsonb default '[]'::jsonb,
  p_vendor_reference text default '',
  p_note text default ''
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_id uuid:=gen_random_uuid();
  v_po own_business.purchase_orders%rowtype;
  v_item jsonb;
  v_po_item own_business.purchase_order_items%rowtype;
  v_product own_business.products%rowtype;
  v_qty integer;
  v_cost numeric(14,2);
  v_subtotal numeric(14,2):=0;
  v_matched boolean:=true;
  v_accepted integer;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  if nullif(btrim(p_invoice_no),'') is null or length(p_invoice_no)>200 then raise exception 'Invoice number is required' using errcode='22023'; end if;
  if coalesce(p_freight_cost,0)<0 or coalesce(p_tax_amount,0)<0 then raise exception 'Invoice charges cannot be negative' using errcode='22023'; end if;
  if jsonb_typeof(p_items)<>'array' or jsonb_array_length(p_items)=0 then raise exception 'Invoice lines are required' using errcode='22023'; end if;
  select * into v_po from own_business.purchase_orders where id=p_purchase_order_id and vendor_id=p_vendor_id;
  if not found then raise exception 'Vendor purchase order not found' using errcode='P0002'; end if;
  for v_item in select value from jsonb_array_elements(p_items) loop
    v_qty:=coalesce((v_item->>'quantity')::integer,0);
    v_cost:=round(coalesce((v_item->>'unit_cost')::numeric,-1),2);
    if v_qty<=0 or v_cost<0 then raise exception 'Invalid invoice line' using errcode='22023'; end if;
    select * into v_po_item from own_business.purchase_order_items
      where id=(v_item->>'purchase_order_item_id')::uuid and purchase_order_id=p_purchase_order_id;
    if not found or v_po_item.product_id<>v_item->>'product_id' then raise exception 'Invoice line does not match purchase order' using errcode='22023'; end if;
    select * into v_product from own_business.products where id=v_po_item.product_id and supplier_id='own';
    if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;
    select coalesce(sum(gri.accepted_quantity),0) into v_accepted
      from own_business.goods_receipt_items gri
      join own_business.goods_receipts gr on gr.id=gri.goods_receipt_id
      where gri.purchase_order_item_id=v_po_item.id and gr.status in ('accepted','partially_accepted');
    if v_qty>v_accepted or v_cost<>v_po_item.unit_cost then v_matched:=false; end if;
    insert into own_business.supplier_invoice_items(invoice_id,purchase_order_item_id,product_id,invoiced_quantity,unit_cost)
      values(v_id,v_po_item.id,v_po_item.product_id,v_qty,v_cost);
    v_subtotal:=v_subtotal+(v_qty*v_cost);
  end loop;
  insert into own_business.supplier_invoices(id,invoice_no,vendor_id,purchase_order_id,invoice_date,due_date,
    subtotal,freight_cost,tax_amount,total_amount,status,vendor_reference,note,created_by)
  values(v_id,btrim(p_invoice_no),p_vendor_id,p_purchase_order_id,p_invoice_date,p_due_date,
    v_subtotal,p_freight_cost,p_tax_amount,v_subtotal+p_freight_cost+p_tax_amount,
    case when v_matched then 'matched' else 'variance' end,
    left(coalesce(p_vendor_reference,''),200),left(coalesce(p_note,''),2000),auth.uid());
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_invoice',v_id,case when v_matched then 'three_way_matched' else 'variance_detected' end,
    auth.uid(),jsonb_build_object('purchase_order_id',p_purchase_order_id,'subtotal',v_subtotal));
  return v_id;
end;
$$;

revoke all on function private.admin_save_own_procurement_vendor(uuid,text,text,text,text,text,text,integer,numeric,integer,text),
  private.admin_get_own_procurement_vendors(),
  private.admin_register_own_supplier_invoice(uuid,uuid,text,date,date,numeric,numeric,jsonb,text,text)
from public, anon, authenticated;
grant execute on function private.admin_save_own_procurement_vendor(uuid,text,text,text,text,text,text,integer,numeric,integer,text),
  private.admin_get_own_procurement_vendors(),
  private.admin_register_own_supplier_invoice(uuid,uuid,text,date,date,numeric,numeric,jsonb,text,text)
to authenticated;

create or replace function public.admin_save_own_procurement_vendor(
  p_vendor_id uuid default null,p_legal_name text default '',p_display_name text default '',
  p_contact_name text default '',p_phone text default '',p_email text default '',p_address text default '',
  p_payment_terms_days integer default 0,p_minimum_order_value numeric default 0,
  p_lead_time_days integer default 0,p_notes text default ''
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_save_own_procurement_vendor($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11) $$;
create or replace function public.admin_get_own_procurement_vendors()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_procurement_vendors() $$;
create or replace function public.admin_register_own_supplier_invoice(
  p_vendor_id uuid,p_purchase_order_id uuid,p_invoice_no text,p_invoice_date date,
  p_due_date date default null,p_freight_cost numeric default 0,p_tax_amount numeric default 0,
  p_items jsonb default '[]'::jsonb,p_vendor_reference text default '',p_note text default ''
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_register_own_supplier_invoice($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) $$;

revoke all on function public.admin_save_own_procurement_vendor(uuid,text,text,text,text,text,text,integer,numeric,integer,text),
  public.admin_get_own_procurement_vendors(),
  public.admin_register_own_supplier_invoice(uuid,uuid,text,date,date,numeric,numeric,jsonb,text,text)
from public, anon;
grant execute on function public.admin_save_own_procurement_vendor(uuid,text,text,text,text,text,text,integer,numeric,integer,text),
  public.admin_get_own_procurement_vendors(),
  public.admin_register_own_supplier_invoice(uuid,uuid,text,date,date,numeric,numeric,jsonb,text,text)
to authenticated;
