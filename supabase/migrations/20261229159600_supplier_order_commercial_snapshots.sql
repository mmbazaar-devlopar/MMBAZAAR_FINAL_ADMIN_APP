-- Supplier Business order-time commercial snapshots.
-- This is a source migration only. It is not applied to the live Supabase project.
-- The neutral storefront order intake remains the integration boundary; supplier
-- terms are resolved from trusted product/supplier rows, never from client prices.

alter table public.orders
  add column if not exists supplier_delivery_charge_total numeric(12,2) not null default 0;

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'public.orders'::regclass
      and conname = 'orders_supplier_delivery_charge_total_nonnegative'
  ) then
    alter table public.orders
      add constraint orders_supplier_delivery_charge_total_nonnegative
      check (supplier_delivery_charge_total >= 0);
  end if;
end;
$$;

create or replace function private.snapshot_supplier_order_commercial_terms()
returns trigger
language plpgsql
security definer
set search_path = public, private, pg_temp
as $$
declare
  v_item jsonb;
  v_items jsonb := '[]'::jsonb;
  v_product_id text;
  v_supplier_id text;
  v_purchase_price numeric(12,2);
  v_customer_price numeric(12,2);
  v_supplier_delivery numeric(12,2);
  v_profit_percent numeric(8,4);
  v_pricing_mode text;
  v_quantity numeric(12,3);
  v_delivery_total numeric(12,2) := 0;
  v_base_total numeric(12,2) := 0;
  v_base_payable numeric(12,2) := 0;
begin
  if jsonb_typeof(coalesce(new.items, '[]'::jsonb)) <> 'array' then
    raise exception 'Order items must be a JSON array' using errcode = '22023';
  end if;

  v_base_total := coalesce(new.total_amount, 0);
  v_base_payable := coalesce(new.payable_amount, v_base_total);

  for v_item in
    select value from jsonb_array_elements(coalesce(new.items, '[]'::jsonb))
  loop
    v_product_id := coalesce(
      nullif(trim(v_item->>'id'), ''),
      nullif(trim(v_item->>'productId'), ''),
      nullif(trim(v_item->>'product_id'), '')
    );

    if v_product_id is null then
      v_items := v_items || jsonb_build_array(v_item);
      continue;
    end if;

    v_supplier_id := null;
    v_purchase_price := null;
    v_customer_price := null;
    v_supplier_delivery := 0;
    v_profit_percent := null;
    v_pricing_mode := null;

    select
      p.supplier_id,
      p.purchase_price,
      p.price,
      coalesce(p.supplier_delivery_charge, 0)
    into
      v_supplier_id,
      v_purchase_price,
      v_customer_price,
      v_supplier_delivery
    from public.products p
    where p.id::text = v_product_id;

    if not found or v_supplier_id is null or lower(v_supplier_id) = 'own' then
      v_items := v_items || jsonb_build_array(v_item);
      continue;
    end if;

    select coalesce(s.profit_percent, 0), s.pricing_mode
      into v_profit_percent, v_pricing_mode
    from public.suppliers s
    where s.id::text = v_supplier_id;

    if not found or v_pricing_mode is distinct from 'purchase_plus_percentage'
       or v_purchase_price is null then
      raise exception 'Supplier markup and purchase-cost configuration is required for product %', v_product_id
        using errcode = '23503';
    end if;

    v_quantity := greatest(
      coalesce(
        nullif(v_item->>'qty', '')::numeric,
        nullif(v_item->>'quantity', '')::numeric,
        1
      ),
      0
    );

    v_delivery_total := v_delivery_total + (v_supplier_delivery * v_quantity);

    -- Preserve the established camelCase supplierId/purchasePrice keys consumed
    -- by the Supplier finance adapter, and persist the full immutable terms.
    v_item := v_item || jsonb_build_object(
      'supplierId', v_supplier_id,
      'purchasePrice', v_purchase_price,
      'profitPercent', v_profit_percent,
      'customerPrice', v_customer_price,
      'supplierDeliveryCharge', v_supplier_delivery
    );

    v_items := v_items || jsonb_build_array(v_item);
  end loop;

  new.items := v_items;
  new.supplier_delivery_charge_total := round(v_delivery_total, 2);

  if v_delivery_total > 0 then
    new.delivery_charge := coalesce(new.delivery_charge, 0) + v_delivery_total;
    new.total_amount := v_base_total + v_delivery_total;
    new.payable_amount := v_base_payable + v_delivery_total;
  end if;

  return new;
end;
$$;

revoke all on function private.snapshot_supplier_order_commercial_terms()
  from public, anon, authenticated;

drop trigger if exists trg_snapshot_supplier_order_commercial_terms on public.orders;
create trigger trg_snapshot_supplier_order_commercial_terms
before insert on public.orders
for each row execute function private.snapshot_supplier_order_commercial_terms();

comment on column public.orders.supplier_delivery_charge_total is
  'Order-time sum of supplier product delivery charges, separately preserved from the general delivery fee.';

