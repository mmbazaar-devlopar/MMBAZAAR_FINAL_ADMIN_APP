-- Procurement operational read models for requisition, RFQ and supplier invoice workflows.
create or replace function private.admin_get_own_purchase_requisition_detail(p_requisition_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select to_jsonb(r)||jsonb_build_object('items',coalesce((
    select jsonb_agg(jsonb_build_object('id',i.id,'product_id',i.product_id,'product_title',p.title,
      'requested_quantity',i.requested_quantity,'approved_quantity',i.approved_quantity,'note',i.note)
      order by p.title)
    from own_business.purchase_requisition_items i
    join own_business.products p on p.id=i.product_id
    where i.requisition_id=r.id
  ),'[]'::jsonb)) into v_result
  from own_business.purchase_requisitions r where r.id=p_requisition_id;
  if v_result is null then raise exception 'Purchase requisition not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

create or replace function private.admin_get_own_supplier_invoice_detail(p_invoice_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select to_jsonb(i)||jsonb_build_object('vendor_name',v.legal_name,'items',coalesce((
    select jsonb_agg(jsonb_build_object('id',li.id,'product_id',li.product_id,'product_title',p.title,
      'purchase_order_item_id',li.purchase_order_item_id,'invoiced_quantity',li.invoiced_quantity,
      'unit_cost',li.unit_cost,'line_total',li.line_total) order by p.title)
    from own_business.supplier_invoice_items li join own_business.products p on p.id=li.product_id
    where li.invoice_id=i.id
  ),'[]'::jsonb)) into v_result
  from own_business.supplier_invoices i join own_business.procurement_vendors v on v.id=i.vendor_id
  where i.id=p_invoice_id;
  if v_result is null then raise exception 'Supplier invoice not found' using errcode='P0002'; end if;
  return v_result;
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
      select id,requisition_no,status,priority,reason,required_by,created_at from own_business.purchase_requisitions order by created_at desc limit 30
    ) x),'[]'::jsonb),
    'recent_purchase_orders',coalesce((select jsonb_agg(to_jsonb(x) order by x.issued_at desc) from (
      select id,po_no,vendor_name_snapshot,status,subtotal,issued_at,expected_at from own_business.purchase_orders order by issued_at desc limit 30
    ) x),'[]'::jsonb),
    'recent_receipts',coalesce((select jsonb_agg(to_jsonb(x) order by x.received_at desc) from (
      select id,grn_no,purchase_order_id,status,received_at from own_business.goods_receipts order by received_at desc limit 30
    ) x),'[]'::jsonb),
    'recent_rfqs',coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (
      select id,rfq_no,requisition_id,status,response_due_at,created_at from own_business.purchase_rfqs order by created_at desc limit 30
    ) x),'[]'::jsonb),
    'recent_invoices',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'invoice_no',i.invoice_no,
      'vendor_name',v.legal_name,'status',i.status,'total_amount',i.total_amount,'invoice_date',i.invoice_date,'created_at',i.created_at)
      order by i.created_at desc) from own_business.supplier_invoices i
      join own_business.procurement_vendors v on v.id=i.vendor_id),'[]'::jsonb)
  );
end;
$$;

revoke all on function private.admin_get_own_purchase_requisition_detail(uuid),
  private.admin_get_own_supplier_invoice_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_get_own_purchase_requisition_detail(uuid),
  private.admin_get_own_supplier_invoice_detail(uuid)
to authenticated;

create or replace function public.admin_get_own_purchase_requisition_detail(p_requisition_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_purchase_requisition_detail($1) $$;
create or replace function public.admin_get_own_supplier_invoice_detail(p_invoice_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_invoice_detail($1) $$;
revoke all on function public.admin_get_own_purchase_requisition_detail(uuid),
  public.admin_get_own_supplier_invoice_detail(uuid)
from public,anon;
grant execute on function public.admin_get_own_purchase_requisition_detail(uuid),
  public.admin_get_own_supplier_invoice_detail(uuid)
to authenticated;
