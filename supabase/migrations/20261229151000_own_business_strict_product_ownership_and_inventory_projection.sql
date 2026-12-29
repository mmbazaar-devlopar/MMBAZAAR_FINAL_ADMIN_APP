-- Strict Own Business product ownership and isolated inventory projection.
-- A product belongs to Own Business only when supplier_id is explicitly 'own'.
-- Null/unclassified and supplier-owned products are never silently included.
create or replace function private.admin_record_own_product_purchase_strict(
  p_product_id text,
  p_quantity integer,
  p_unit_cost numeric,
  p_vendor_name text default '',
  p_invoice_ref text default '',
  p_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare
  v_stock integer;
  v_cost numeric(12,2);
  v_id uuid;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;
  if p_product_id is null or btrim(p_product_id) = ''
     or p_quantity is null or p_quantity <= 0
     or p_unit_cost is null or p_unit_cost < 0
     or p_unit_cost <> round(p_unit_cost, 2) then
    raise exception 'Invalid Own Business purchase values' using errcode = '22023';
  end if;

  select p.stock, p.purchase_price
    into v_stock, v_cost
  from public.products p
  where p.id = p_product_id and p.supplier_id = 'own'
  for update;

  if not found then
    raise exception 'Own Business product not found' using errcode = 'P0002';
  end if;

  update public.products
  set stock = coalesce(v_stock, 0) + p_quantity,
      purchase_price = case
        when coalesce(v_stock, 0) <= 0 then p_unit_cost
        else round(
          ((coalesce(v_stock, 0) * coalesce(v_cost, 0)) + (p_quantity * p_unit_cost))
          / (coalesce(v_stock, 0) + p_quantity), 2
        )
      end
  where id = p_product_id;

  insert into public.own_inventory_purchases(
    product_id, quantity, unit_cost, vendor_name, invoice_ref, note, created_by
  ) values (
    p_product_id, p_quantity, p_unit_cost,
    left(coalesce(p_vendor_name, ''), 200),
    left(coalesce(p_invoice_ref, ''), 200),
    left(coalesce(p_note, ''), 2000),
    auth.uid()
  ) returning id into v_id;

  return v_id;
end;
$$;

create or replace function private.admin_adjust_own_product_stock_strict(
  p_product_id text,
  p_quantity_delta integer,
  p_reason text
)
returns uuid
language plpgsql
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare
  v_stock integer;
  v_cost numeric(12,2);
  v_after integer;
  v_id uuid;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;
  if p_product_id is null or btrim(p_product_id) = ''
     or p_quantity_delta is null or p_quantity_delta = 0
     or nullif(btrim(coalesce(p_reason, '')), '') is null then
    raise exception 'Invalid Own Business stock adjustment' using errcode = '22023';
  end if;

  select coalesce(p.stock, 0), coalesce(p.purchase_price, 0)
    into v_stock, v_cost
  from public.products p
  where p.id = p_product_id and p.supplier_id = 'own'
  for update;

  if not found then
    raise exception 'Own Business product not found' using errcode = 'P0002';
  end if;

  v_after := v_stock + p_quantity_delta;
  if v_after < 0 then
    raise exception 'Stock cannot be negative' using errcode = '22023';
  end if;

  update public.products set stock = v_after where id = p_product_id;

  insert into public.own_inventory_adjustments(
    product_id, quantity_delta, unit_cost_snapshot, stock_before, stock_after, reason, created_by
  ) values (
    p_product_id, p_quantity_delta, v_cost, v_stock, v_after,
    left(btrim(p_reason), 2000), auth.uid()
  ) returning id into v_id;

  return v_id;
end;
$$;

create or replace function public.admin_record_own_product_purchase(
  p_product_id text,
  p_quantity integer,
  p_unit_cost numeric,
  p_vendor_name text default '',
  p_invoice_ref text default '',
  p_note text default ''
)
returns uuid
language sql
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select private.admin_record_own_product_purchase_strict($1,$2,$3,$4,$5,$6) $$;

create or replace function public.admin_adjust_own_product_stock(
  p_product_id text,
  p_quantity_delta integer,
  p_reason text
)
returns uuid
language sql
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select private.admin_adjust_own_product_stock_strict($1,$2,$3) $$;

create or replace function private.admin_get_own_inventory_snapshot()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;

  select jsonb_build_object(
    'product_count', count(*),
    'stock_units', coalesce(sum(coalesce(p.stock, 0)), 0),
    'stock_value', coalesce(sum(coalesce(p.stock, 0) * coalesce(p.purchase_price, 0)), 0),
    'products', coalesce(jsonb_agg(jsonb_build_object(
      'id', p.id,
      'title', p.title,
      'stock', coalesce(p.stock, 0),
      'purchase_price', coalesce(p.purchase_price, 0)
    ) order by p.created_at desc), '[]'::jsonb)
  ) into v_result
  from public.products p
  where p.supplier_id = 'own';

  v_result := v_result || jsonb_build_object(
    'purchases', coalesce((
      select jsonb_agg(to_jsonb(x) order by x.created_at desc, x.id desc)
      from (
        select ip.id, ip.product_id, p.title as product_title, ip.quantity,
               ip.unit_cost, ip.total_cost, ip.vendor_name, ip.invoice_ref,
               ip.note, ip.created_at
        from public.own_inventory_purchases ip
        join public.products p on p.id = ip.product_id
        where p.supplier_id = 'own'
        order by ip.created_at desc, ip.id desc
        limit 100
      ) x
    ), '[]'::jsonb),
    'adjustments', coalesce((
      select jsonb_agg(to_jsonb(x) order by x.created_at desc, x.id desc)
      from (
        select a.id, a.product_id, p.title as product_title, a.quantity_delta,
               a.unit_cost_snapshot, a.stock_before, a.stock_after, a.reason, a.created_at
        from public.own_inventory_adjustments a
        join public.products p on p.id = a.product_id
        where p.supplier_id = 'own'
        order by a.created_at desc, a.id desc
        limit 100
      ) x
    ), '[]'::jsonb)
  );

  return v_result;
end;
$$;

revoke all on function private.admin_record_own_product_purchase_strict(text,integer,numeric,text,text,text),
  private.admin_adjust_own_product_stock_strict(text,integer,text),
  private.admin_get_own_inventory_snapshot()
from public, anon, authenticated;
grant execute on function private.admin_record_own_product_purchase_strict(text,integer,numeric,text,text,text),
  private.admin_adjust_own_product_stock_strict(text,integer,text),
  private.admin_get_own_inventory_snapshot()
to authenticated;

create or replace function public.admin_get_own_inventory_snapshot()
returns jsonb
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select private.admin_get_own_inventory_snapshot() $$;

revoke all on function public.admin_record_own_product_purchase(text,integer,numeric,text,text,text),
  public.admin_adjust_own_product_stock(text,integer,text),
  public.admin_get_own_inventory_snapshot()
from public, anon;
grant execute on function public.admin_record_own_product_purchase(text,integer,numeric,text,text,text),
  public.admin_adjust_own_product_stock(text,integer,text),
  public.admin_get_own_inventory_snapshot()
to authenticated;

comment on function private.admin_get_own_inventory_snapshot() is
'Own Business only. Includes only products explicitly marked supplier_id=own; null and supplier-owned records are excluded.';
