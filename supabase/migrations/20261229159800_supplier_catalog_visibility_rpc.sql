-- Admin-controlled Supplier catalogue visibility; never affects Own products.

create or replace function private.admin_set_supplier_product_active_impl(
  p_product_id text,
  p_is_active boolean
)
returns void
language plpgsql
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'সাপ্লায়ার catalogue visibility পরিবর্তনের অনুমতি নেই'
      using errcode = '42501';
  end if;
  if nullif(trim(coalesce(p_product_id, '')), '') is null or p_is_active is null then
    raise exception 'পণ্য এবং সক্রিয়/নিষ্ক্রিয় অবস্থা নির্বাচন করুন'
      using errcode = '22023';
  end if;

  update public.products
     set is_active = p_is_active
   where id::text = p_product_id
     and supplier_id is not null
     and lower(supplier_id) <> 'own';

  if not found then
    raise exception 'সাপ্লায়ার পণ্য পাওয়া যায়নি'
      using errcode = 'P0002';
  end if;
end;
$$;

revoke all on function private.admin_set_supplier_product_active_impl(text, boolean)
  from public, anon;
grant execute on function private.admin_set_supplier_product_active_impl(text, boolean)
  to authenticated;

create or replace function public.admin_set_supplier_product_active(
  p_product_id text,
  p_is_active boolean
)
returns void
language sql
security invoker
set search_path = public, private, pg_temp
as $$
  select private.admin_set_supplier_product_active_impl($1, $2);
$$;

revoke all on function public.admin_set_supplier_product_active(text, boolean)
  from public, anon;
grant execute on function public.admin_set_supplier_product_active(text, boolean)
  to authenticated;

comment on function public.admin_set_supplier_product_active(text, boolean) is
  'Admin-only Supplier product visibility toggle. Rejects Own products.';
