-- Bounded pagination for the Supplier catalogue.
-- Existing no-argument RPC remains available for backwards compatibility.

create or replace function private.admin_get_supplier_products_page_impl(p_offset integer, p_limit integer)
returns setof public.products
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'সাপ্লায়ার পণ্য দেখার অনুমতি নেই' using errcode = '42501';
  end if;
  if p_offset is null or p_offset < 0 or p_limit is null or p_limit < 1 or p_limit > 100 then
    raise exception 'অবৈধ পৃষ্ঠা সীমা' using errcode = '22023';
  end if;
  return query
    select p.* from public.products p
    where p.supplier_id is not null and p.supplier_id <> 'own'
    order by p.created_at desc, p.id desc
    offset p_offset limit p_limit;
end;
$$;

revoke all on function private.admin_get_supplier_products_page_impl(integer, integer) from public, anon;
grant execute on function private.admin_get_supplier_products_page_impl(integer, integer) to authenticated;

create or replace function public.admin_get_supplier_products(p_offset integer, p_limit integer)
returns setof public.products
language sql
stable
security invoker
set search_path = public, private, pg_temp
as $$ select * from private.admin_get_supplier_products_page_impl($1, $2) $$;

revoke all on function public.admin_get_supplier_products(integer, integer) from public, anon;
grant execute on function public.admin_get_supplier_products(integer, integer) to authenticated;

comment on function public.admin_get_supplier_products(integer, integer) is
'Admin-only bounded pagination for Supplier catalogue; returns at most 100 products per call.';
