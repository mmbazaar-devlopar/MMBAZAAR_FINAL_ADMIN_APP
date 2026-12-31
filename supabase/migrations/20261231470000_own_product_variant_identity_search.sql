-- Search Own product variant identity by SKU/barcode for duplicate investigation.
create or replace function private.admin_search_own_product_variant_identity_candidates(
 p_category_id text,p_query text,p_limit integer default 50
) returns table(
 product_id text,product_title text,brand text,variant_id text,
 sku text,barcode text,match_type text,matched_value text
)
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_query text:=lower(btrim(coalesce(p_query,'')));
begin
 if not private.can_manage_products() then raise exception 'Own product identity search permission denied' using errcode='42501'; end if;
 if length(v_query)<2 or length(v_query)>80 or p_limit<1 or p_limit>100 then
   raise exception 'Enter a 2–80 character SKU/barcode search and a valid limit' using errcode='22023';
 end if;
 return query
 select distinct p.id,p.title,coalesce(p.brand,''),v.id,v.sku,v.barcode,
   identity.kind,identity.value
 from own_business.products p
 join public.own_product_variants v on v.product_id=p.id and v.is_active
 cross join lateral (values ('sku'::text,v.sku),('barcode'::text,v.barcode)) identity(kind,value)
 where p.supplier_id='own' and p.is_active and p.category_id=p_category_id
   and identity.value is not null and btrim(identity.value)<>''
   and lower(identity.value) like '%'||v_query||'%'
 order by p.title,p.id,v.sku,identity.kind
 limit p_limit;
end $$;

create or replace function public.admin_search_own_product_variant_identity_candidates(
 p_category_id text,p_query text,p_limit integer default 50
) returns table(
 product_id text,product_title text,brand text,variant_id text,
 sku text,barcode text,match_type text,matched_value text
)
language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select * from private.admin_search_own_product_variant_identity_candidates($1,$2,$3) $$;

revoke all on function private.admin_search_own_product_variant_identity_candidates(text,text,integer),
 public.admin_search_own_product_variant_identity_candidates(text,text,integer) from public,anon;
grant execute on function private.admin_search_own_product_variant_identity_candidates(text,text,integer),
 public.admin_search_own_product_variant_identity_candidates(text,text,integer) to authenticated;

comment on function public.admin_search_own_product_variant_identity_candidates(text,text,integer) is
'Category-scoped, read-only Own variant SKU/barcode search to support duplicate investigation without weakening unique indexes.';
