-- Variant SKU/barcode duplicate diagnostics and searchable Own merge history.
create or replace function private.admin_get_own_product_variant_identity_conflicts(p_category_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_skus jsonb; v_barcodes jsonb;
begin
 if not private.can_manage_products() or nullif(btrim(p_category_id),'') is null then
   raise exception 'Own variant identity diagnostics access denied' using errcode='42501';
 end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'normalized_sku',duplicate.normalized_sku,'product_ids',duplicate.product_ids,'variant_count',duplicate.variant_count
 )),'[]'::jsonb) into v_skus
 from (
   select lower(btrim(v.sku)) normalized_sku,
          array_agg(distinct v.product_id order by v.product_id) product_ids,
          count(*)::integer variant_count
   from public.own_product_variants v
   join public.products p on p.id=v.product_id
   where p.supplier_id='own' and p.category_id=p_category_id and v.is_active
   group by lower(btrim(v.sku))
   having count(*)>1
 ) duplicate;
 select coalesce(jsonb_agg(jsonb_build_object(
   'barcode',duplicate.barcode,'product_ids',duplicate.product_ids,'variant_count',duplicate.variant_count
 )),'[]'::jsonb) into v_barcodes
 from (
   select btrim(v.barcode) barcode,
          array_agg(distinct v.product_id order by v.product_id) product_ids,
          count(*)::integer variant_count
   from public.own_product_variants v
   join public.products p on p.id=v.product_id
   where p.supplier_id='own' and p.category_id=p_category_id and v.is_active
     and nullif(btrim(v.barcode),'') is not null
   group by btrim(v.barcode)
   having count(*)>1
 ) duplicate;
 return jsonb_build_object(
   'sku_conflict_count',jsonb_array_length(v_skus),'barcode_conflict_count',jsonb_array_length(v_barcodes),
   'sku_conflicts',v_skus,'barcode_conflicts',v_barcodes
 );
end $$;

create or replace function private.admin_list_own_product_merge_history(
 p_category_id text,p_limit integer default 50
) returns table(
 merge_id bigint,source_product_id text,source_title text,
 target_product_id text,target_title text,reason text,
 before_state jsonb,after_state jsonb,actor_id uuid,occurred_at timestamptz
)
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if not private.can_manage_products() or p_limit<1 or p_limit>100 then
   raise exception 'Own product merge history access denied' using errcode='42501';
 end if;
 return query
 select h.id,h.source_product_id,source.title,h.target_product_id,target.title,
        h.reason,h.before_state,h.after_state,h.actor_id,h.occurred_at
 from own_business.product_merge_history h
 join own_business.products source on source.id=h.source_product_id
 join own_business.products target on target.id=h.target_product_id
 where source.category_id=p_category_id and target.category_id=p_category_id
 order by h.occurred_at desc,h.id desc limit p_limit;
end $$;

create or replace function public.admin_get_own_product_variant_identity_conflicts(p_category_id text)
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_get_own_product_variant_identity_conflicts($1) $$;
create or replace function public.admin_list_own_product_merge_history(p_category_id text,p_limit integer default 50)
returns table(
 merge_id bigint,source_product_id text,source_title text,
 target_product_id text,target_title text,reason text,
 before_state jsonb,after_state jsonb,actor_id uuid,occurred_at timestamptz
)
language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select * from private.admin_list_own_product_merge_history($1,$2) $$;

revoke all on function private.admin_get_own_product_variant_identity_conflicts(text),
 private.admin_list_own_product_merge_history(text,integer),
 public.admin_get_own_product_variant_identity_conflicts(text),
 public.admin_list_own_product_merge_history(text,integer) from public,anon;
grant execute on function private.admin_get_own_product_variant_identity_conflicts(text),
 private.admin_list_own_product_merge_history(text,integer),
 public.admin_get_own_product_variant_identity_conflicts(text),
 public.admin_list_own_product_merge_history(text,integer) to authenticated;

comment on function public.admin_get_own_product_variant_identity_conflicts(text) is
'Read-only category-scoped diagnostic for duplicate active variant SKU/barcode identifiers; uniqueness indexes remain authoritative.';
