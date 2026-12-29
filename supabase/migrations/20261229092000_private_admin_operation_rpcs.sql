-- Move privileged implementation bodies out of the exposed API schema.
-- Public RPCs remain SECURITY INVOKER wrappers; private helpers retain explicit role checks.
alter function public.admin_record_own_product_purchase(text,integer,numeric,text,text,text) set schema private;
alter function public.admin_adjust_own_product_stock(text,integer,text) set schema private;
alter function public.admin_get_own_inventory_summary() set schema private;
alter function public.admin_get_supplier_fulfillment(text) set schema private;
alter function public.admin_save_supplier_fulfillment(text,text,text,text,text,text) set schema private;
alter function public.admin_get_supplier_fulfillments(text) set schema private;
alter function public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text) set schema private;

revoke all on function private.admin_record_own_product_purchase(text,integer,numeric,text,text,text),
  private.admin_adjust_own_product_stock(text,integer,text),
  private.admin_get_own_inventory_summary(),
  private.admin_get_supplier_fulfillment(text),
  private.admin_save_supplier_fulfillment(text,text,text,text,text,text),
  private.admin_get_supplier_fulfillments(text),
  private.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text)
from public,anon;
grant execute on function private.admin_record_own_product_purchase(text,integer,numeric,text,text,text),
  private.admin_adjust_own_product_stock(text,integer,text),
  private.admin_get_own_inventory_summary(),
  private.admin_get_supplier_fulfillment(text),
  private.admin_save_supplier_fulfillment(text,text,text,text,text,text),
  private.admin_get_supplier_fulfillments(text),
  private.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text)
to authenticated;

create or replace function public.admin_record_own_product_purchase(
  p_product_id text,p_quantity integer,p_unit_cost numeric,
  p_vendor_name text default '',p_invoice_ref text default '',p_note text default ''
) returns uuid language sql security invoker
set search_path = public,private,pg_temp
as $$ select private.admin_record_own_product_purchase($1,$2,$3,$4,$5,$6) $$;

create or replace function public.admin_adjust_own_product_stock(
  p_product_id text,p_quantity_delta integer,p_reason text
) returns uuid language sql security invoker
set search_path = public,private,pg_temp
as $$ select private.admin_adjust_own_product_stock($1,$2,$3) $$;

create or replace function public.admin_get_own_inventory_summary()
returns jsonb language sql stable security invoker
set search_path = public,private,pg_temp
as $$ select private.admin_get_own_inventory_summary() $$;

create or replace function public.admin_get_supplier_fulfillment(p_order_id text)
returns jsonb language sql stable security invoker
set search_path = public,private,pg_temp
as $$ select private.admin_get_supplier_fulfillment($1) $$;

create or replace function public.admin_save_supplier_fulfillment(
  p_order_id text,p_supplier_order_id text,p_supplier_order_status text,
  p_supplier_courier text default '',p_supplier_tracking_id text default '',
  p_supplier_order_note text default ''
) returns void language plpgsql security invoker
set search_path = public,private,pg_temp
as $$ begin perform private.admin_save_supplier_fulfillment($1,$2,$3,$4,$5,$6); end $$;

create or replace function public.admin_get_supplier_fulfillments(p_order_id text)
returns jsonb language sql stable security invoker
set search_path = public,private,pg_temp
as $$ select private.admin_get_supplier_fulfillments($1) $$;

create or replace function public.admin_save_supplier_fulfillment_for_supplier(
  p_order_id text,p_supplier_id text,p_supplier_order_id text,p_supplier_order_status text,
  p_supplier_courier text default '',p_supplier_tracking_id text default '',
  p_supplier_order_note text default ''
) returns void language plpgsql security invoker
set search_path = public,private,pg_temp
as $$ begin perform private.admin_save_supplier_fulfillment_for_supplier($1,$2,$3,$4,$5,$6,$7); end $$;

revoke all on function public.admin_record_own_product_purchase(text,integer,numeric,text,text,text),
  public.admin_adjust_own_product_stock(text,integer,text),
  public.admin_get_own_inventory_summary(),
  public.admin_get_supplier_fulfillment(text),
  public.admin_save_supplier_fulfillment(text,text,text,text,text,text),
  public.admin_get_supplier_fulfillments(text),
  public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text)
from public,anon;
grant execute on function public.admin_record_own_product_purchase(text,integer,numeric,text,text,text),
  public.admin_adjust_own_product_stock(text,integer,text),
  public.admin_get_own_inventory_summary(),
  public.admin_get_supplier_fulfillment(text),
  public.admin_save_supplier_fulfillment(text,text,text,text,text,text),
  public.admin_get_supplier_fulfillments(text),
  public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text)
to authenticated;
