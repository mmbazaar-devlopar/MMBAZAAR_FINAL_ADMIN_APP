-- Remove SECURITY DEFINER product views. Admin product reads use guarded RPCs;
-- public catalogue access remains column-limited on public.products.
drop view if exists public.own_products;
drop view if exists public.supplier_products;

-- One SELECT policy per public catalogue table avoids permissive-policy overlap.
drop policy if exists products_public_active on public.products;
drop policy if exists products_admin_all on public.products;
create policy products_select_active_or_admin on public.products
for select to anon, authenticated
using (is_active = true or private.can_manage_products());
create policy products_admin_insert on public.products
for insert to authenticated with check (private.can_manage_products());
create policy products_admin_update on public.products
for update to authenticated using (private.can_manage_products())
with check (private.can_manage_products());
create policy products_admin_delete on public.products
for delete to authenticated using (private.can_manage_products());

drop policy if exists categories_public_active on public.categories;
drop policy if exists categories_admin_all on public.categories;
create policy categories_select_active_or_admin on public.categories
for select to anon, authenticated
using (is_active = true or private.can_manage_products());
create policy categories_admin_insert on public.categories
for insert to authenticated with check (private.can_manage_products());
create policy categories_admin_update on public.categories
for update to authenticated using (private.can_manage_products())
with check (private.can_manage_products());
create policy categories_admin_delete on public.categories
for delete to authenticated using (private.can_manage_products());

drop policy if exists banners_public_active on public.banners;
drop policy if exists banners_admin_all on public.banners;
create policy banners_select_active_or_admin on public.banners
for select to anon, authenticated
using (is_active = true or private.can_manage_products());
create policy banners_admin_insert on public.banners
for insert to authenticated with check (private.can_manage_products());
create policy banners_admin_update on public.banners
for update to authenticated using (private.can_manage_products())
with check (private.can_manage_products());
create policy banners_admin_delete on public.banners
for delete to authenticated using (private.can_manage_products());

drop policy if exists ads_public_active on public.ads;
drop policy if exists ads_admin_all on public.ads;
create policy ads_select_active_or_admin on public.ads
for select to anon, authenticated
using (is_active = true or private.can_manage_products());
create policy ads_admin_insert on public.ads
for insert to authenticated with check (private.can_manage_products());
create policy ads_admin_update on public.ads
for update to authenticated using (private.can_manage_products())
with check (private.can_manage_products());
create policy ads_admin_delete on public.ads
for delete to authenticated using (private.can_manage_products());

drop policy if exists coupons_public_active on public.coupons;
drop policy if exists coupons_admin_all on public.coupons;
create policy coupons_select_active_or_admin on public.coupons
for select to anon, authenticated
using (is_active = true or private.can_manage_orders());
create policy coupons_admin_insert on public.coupons
for insert to authenticated with check (private.can_manage_orders());
create policy coupons_admin_update on public.coupons
for update to authenticated using (private.can_manage_orders())
with check (private.can_manage_orders());
create policy coupons_admin_delete on public.coupons
for delete to authenticated using (private.can_manage_orders());

drop policy if exists settings_public_store_rows on public.settings;
drop policy if exists settings_admin_all on public.settings;
create policy settings_select_public_or_admin on public.settings
for select to anon, authenticated
using (id in ('global_config','feature_toggles') or private.can_manage_staff());
create policy settings_admin_insert on public.settings
for insert to authenticated with check (private.can_manage_staff());
create policy settings_admin_update on public.settings
for update to authenticated using (private.can_manage_staff())
with check (private.can_manage_staff());
create policy settings_admin_delete on public.settings
for delete to authenticated using (private.can_manage_staff());

-- Keep the read-only orders/settings RPCs under invoker RLS enforcement.
create or replace function public.admin_get_orders()
returns setof public.orders
language sql stable security invoker
set search_path = public, private, pg_temp
as $$ select o.* from public.orders o where private.can_manage_orders() order by o.created_at desc $$;

create or replace function public.admin_get_settings()
returns setof public.settings
language sql stable security invoker
set search_path = public, private, pg_temp
as $$ select s.* from public.settings s where private.can_manage_staff() order by s.id $$;

create index if not exists activity_logs_actor_idx on public.activity_logs(actor_id);
create index if not exists categories_parent_idx on public.categories(parent_id);
create index if not exists expenses_created_by_idx on public.expenses(created_by);
create index if not exists resellhat_sync_runs_supplier_idx on public.resellhat_sync_runs(supplier_id);
create index if not exists settings_updated_by_idx on public.settings(updated_by);

comment on function public.admin_get_own_products() is
'Admin-only product projection. SECURITY DEFINER is required for internal purchase-cost fields; role and blocked-user checks run before returning rows.';
comment on function public.admin_get_supplier_products() is
'Admin-only supplier product projection. SECURITY DEFINER is required for internal purchase-cost fields; role and blocked-user checks run before returning rows.';
comment on function public.admin_get_products() is
'Admin-only product projection. SECURITY DEFINER is required for internal purchase-cost fields; role and blocked-user checks run before returning rows.';
