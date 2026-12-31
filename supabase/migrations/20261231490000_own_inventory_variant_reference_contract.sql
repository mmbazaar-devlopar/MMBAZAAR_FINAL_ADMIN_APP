-- Typed read-only bridge from Own Inventory products to Own PIM variant identities.
create or replace function private.admin_get_own_inventory_product_variant_refs(p_product_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_products() then raise exception 'Inventory variant reference read permission denied' using errcode='42501'; end if;
 if not exists(select 1 from public.products p where p.id=p_product_id and p.supplier_id='own') then
   raise exception 'Own inventory product not found' using errcode='P0002';
 end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'variant_id',v.id,'product_id',v.product_id,'sku',v.sku,'barcode',v.barcode,
   'option_values',v.option_values,'unit',v.unit,'is_active',v.is_active,
   'version',v.version,'updated_at',v.updated_at
 ) order by v.is_active desc,v.sku),'[]'::jsonb) into v_rows
 from public.own_product_variants v where v.product_id=p_product_id;
 return jsonb_build_object('product_id',p_product_id,'variants',v_rows,
   'stock_is_product_level',true,'variant_stock_quantities_exposed',false);
end $$;

create or replace function public.admin_get_own_inventory_product_variant_refs(p_product_id text)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_inventory_product_variant_refs($1) $$;

revoke all on function private.admin_get_own_inventory_product_variant_refs(text),
 public.admin_get_own_inventory_product_variant_refs(text) from public,anon;
grant execute on function private.admin_get_own_inventory_product_variant_refs(text),
 public.admin_get_own_inventory_product_variant_refs(text) to authenticated;

comment on function public.admin_get_own_inventory_product_variant_refs(text) is
'Read-only typed Own Inventory to Own PIM variant reference. Stock quantities remain product-level and are not inferred or mutated per variant.';
