-- Supplier Business commercial terms: trusted percentage pricing and per-product delivery charge.
-- This migration is prepared for review/application; it is not applied to the live project here.

alter table public.products
  add column if not exists supplier_delivery_charge numeric(12,2) not null default 0;

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'public.products'::regclass
      and conname = 'products_supplier_delivery_charge_nonnegative'
  ) then
    alter table public.products
      add constraint products_supplier_delivery_charge_nonnegative
      check (supplier_delivery_charge >= 0);
  end if;
end;
$$;

create or replace function private.apply_supplier_markup_to_product()
returns trigger
language plpgsql
security definer
set search_path = public, private, pg_temp
as $$
declare
  v_profit_percent numeric(8,4);
  v_pricing_mode text;
begin
  if new.supplier_id <> 'own' then
    select s.profit_percent, s.pricing_mode
      into v_profit_percent, v_pricing_mode
    from public.suppliers s
    where s.id = new.supplier_id;

    if found and v_pricing_mode = 'purchase_plus_percentage' then
      new.price := round(new.purchase_price * (1 + coalesce(v_profit_percent, 0) / 100), 2);
    end if;
  end if;
  return new;
end;
$$;

revoke all on function private.apply_supplier_markup_to_product() from public, anon, authenticated;

drop trigger if exists trg_apply_supplier_markup_to_product on public.products;
create trigger trg_apply_supplier_markup_to_product
before insert or update of supplier_id, purchase_price
on public.products
for each row execute function private.apply_supplier_markup_to_product();

create or replace function private.refresh_supplier_prices_after_markup_change()
returns trigger
language plpgsql
security definer
set search_path = public, private, pg_temp
as $$
begin
  if new.pricing_mode = 'purchase_plus_percentage'
     and (old.pricing_mode is distinct from new.pricing_mode
          or old.profit_percent is distinct from new.profit_percent) then
    update public.products p
       set price = round(p.purchase_price * (1 + new.profit_percent / 100), 2)
     where p.supplier_id = new.id;
  end if;
  return new;
end;
$$;

revoke all on function private.refresh_supplier_prices_after_markup_change() from public, anon, authenticated;

drop trigger if exists trg_refresh_supplier_prices_after_markup_change on public.suppliers;
create trigger trg_refresh_supplier_prices_after_markup_change
after update of pricing_mode, profit_percent
on public.suppliers
for each row execute function private.refresh_supplier_prices_after_markup_change();

create or replace function private.admin_set_supplier_product_delivery_charge_impl(
  p_product_id text,
  p_delivery_charge numeric
)
returns void
language plpgsql
security definer
set search_path = public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'সাপ্লায়ার পণ্যের মূল্য/ডেলিভারি সেটিং পরিবর্তনের অনুমতি নেই'
      using errcode = '42501';
  end if;

  if nullif(trim(coalesce(p_product_id, '')), '') is null
     or p_delivery_charge is null
     or p_delivery_charge < 0
     or p_delivery_charge > 9999999999.99 then
    raise exception 'সঠিক পণ্য ID এবং শূন্য বা তার বেশি ডেলিভারি চার্জ দিন'
      using errcode = '22023';
  end if;

  update public.products
     set supplier_delivery_charge = round(p_delivery_charge, 2)
   where id = p_product_id
     and supplier_id <> 'own';

  if not found then
    raise exception 'সাপ্লায়ার পণ্য পাওয়া যায়নি'
      using errcode = 'P0002';
  end if;
end;
$$;

revoke all on function private.admin_set_supplier_product_delivery_charge_impl(text, numeric)
  from public, anon;
grant execute on function private.admin_set_supplier_product_delivery_charge_impl(text, numeric)
  to authenticated;

create or replace function public.admin_set_supplier_product_delivery_charge(
  p_product_id text,
  p_delivery_charge numeric
)
returns void
language sql
security invoker
set search_path = public, private, pg_temp
as $$
  select private.admin_set_supplier_product_delivery_charge_impl($1, $2);
$$;

revoke all on function public.admin_set_supplier_product_delivery_charge(text, numeric)
  from public, anon;
grant execute on function public.admin_set_supplier_product_delivery_charge(text, numeric)
  to authenticated;

comment on column public.products.supplier_delivery_charge is
  'Supplier Business delivery cost configured per supplier product. Keep separate from supplier purchase cost and percentage uplift; order-time snapshot is required by checkout integrations.';
