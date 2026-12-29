-- Keep privileged product projections behind private, role-checked helpers.
-- Public RPC wrappers are SECURITY INVOKER; internal helpers are not exposed by PostgREST.
create or replace function private.admin_get_products_impl()
returns setof public.products
language plpgsql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then raise exception 'অনুমতি নেই'; end if;
  return query select p.* from public.products p order by p.created_at desc;
end;
$$;

create or replace function private.admin_get_own_products_impl()
returns setof public.products
language plpgsql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then raise exception 'অনুমতি নেই'; end if;
  return query select p.* from public.products p where p.supplier_id = 'own' order by p.created_at desc;
end;
$$;

create or replace function private.admin_get_supplier_products_impl()
returns setof public.products
language plpgsql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then raise exception 'অনুমতি নেই'; end if;
  return query select p.* from public.products p where p.supplier_id <> 'own' order by p.created_at desc;
end;
$$;

revoke all on function private.admin_get_products_impl(),
  private.admin_get_own_products_impl(), private.admin_get_supplier_products_impl()
from public, anon;
grant execute on function private.admin_get_products_impl(),
  private.admin_get_own_products_impl(), private.admin_get_supplier_products_impl()
to authenticated;

create or replace function public.admin_get_products()
returns setof public.products
language sql stable security invoker
set search_path = public, private, pg_temp
as $$ select * from private.admin_get_products_impl() $$;

create or replace function public.admin_get_own_products()
returns setof public.products
language sql stable security invoker
set search_path = public, private, pg_temp
as $$ select * from private.admin_get_own_products_impl() $$;

create or replace function public.admin_get_supplier_products()
returns setof public.products
language sql stable security invoker
set search_path = public, private, pg_temp
as $$ select * from private.admin_get_supplier_products_impl() $$;

revoke all on function public.admin_get_products(), public.admin_get_own_products(),
  public.admin_get_supplier_products() from public, anon;
grant execute on function public.admin_get_products(), public.admin_get_own_products(),
  public.admin_get_supplier_products() to authenticated;

drop policy if exists supplier_product_image_sources_service_role_all
  on public.supplier_product_image_sources;
create policy supplier_product_image_sources_service_role_all
on public.supplier_product_image_sources
for all to service_role using (true) with check (true);

comment on table public.products is
'Single canonical catalogue table. Own/supplier product reads are exposed through role-checked RPCs; public reads are column-limited.';
