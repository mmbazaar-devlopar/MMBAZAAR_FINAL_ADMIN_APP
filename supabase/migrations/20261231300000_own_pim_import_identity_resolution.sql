-- Own Business-only CSV identity resolution. Read-only matching across canonical product IDs and variant registry identifiers.
create or replace function private.admin_resolve_own_pim_import_identifiers(
  p_category_id text,
  p_rows jsonb
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_row jsonb;
  v_identifiers jsonb;
  v_identifier record;
  v_matches text[];
  v_intersection text[];
  v_union text[];
  v_candidates text[];
  v_first boolean;
  v_row_number integer;
  v_status text;
  v_match_type text;
  v_product_id text;
  v_title text;
  v_results jsonb:='[]'::jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Own PIM import permission denied' using errcode='42501';
  end if;
  if nullif(btrim(p_category_id),'') is null or jsonb_typeof(p_rows)<>'array' then
    raise exception 'Import identity request invalid' using errcode='22023';
  end if;
  if jsonb_array_length(p_rows)<1 or jsonb_array_length(p_rows)>100 then
    raise exception 'Identity resolution accepts 1–100 rows' using errcode='22023';
  end if;

  for v_row in select value from jsonb_array_elements(p_rows) loop
    v_row_number:=coalesce((v_row->>'row_number')::integer,0);
    v_identifiers:=coalesce(v_row->'identifiers','{}'::jsonb);
    if jsonb_typeof(v_identifiers)<>'object' then
      raise exception 'Row % identifiers must be an object',v_row_number using errcode='22023';
    end if;
    v_intersection:=null;
    v_union:='{}';
    v_first:=true;
    v_match_type:=null;

    for v_identifier in
      select key,value #>> '{}' as identifier_value
      from jsonb_each(v_identifiers)
      where nullif(btrim(value #>> '{}'),'') is not null
    loop
      if v_identifier.key not in ('product_id','sku','barcode','variant_id','variant_sku','variant_barcode') then
        raise exception 'Unsupported Own product identifier type: %',v_identifier.key using errcode='22023';
      end if;
      v_matches:='{}';
      if v_identifier.key='product_id' then
        select coalesce(array_agg(p.id),'{}') into v_matches
        from public.products p
        where p.id=v_identifier.identifier_value and p.supplier_id='own' and p.category_id=p_category_id;
      elsif v_identifier.key in ('sku','variant_sku') then
        select coalesce(array_agg(distinct p.id),'{}') into v_matches
        from public.own_product_variants v join public.products p on p.id=v.product_id
        where lower(v.sku)=lower(btrim(v_identifier.identifier_value))
          and v.is_active and p.supplier_id='own' and p.category_id=p_category_id;
      elsif v_identifier.key in ('barcode','variant_barcode') then
        select coalesce(array_agg(distinct p.id),'{}') into v_matches
        from public.own_product_variants v join public.products p on p.id=v.product_id
        where v.barcode=btrim(v_identifier.identifier_value)
          and v.is_active and p.supplier_id='own' and p.category_id=p_category_id;
      elsif v_identifier.key='variant_id' then
        select coalesce(array_agg(distinct p.id),'{}') into v_matches
        from public.own_product_variants v join public.products p on p.id=v.product_id
        where v.id=btrim(v_identifier.identifier_value)
          and v.is_active and p.supplier_id='own' and p.category_id=p_category_id;
      end if;
      v_union:=array(select distinct unnest(v_union||v_matches));
      if v_first then
        v_intersection:=v_matches;
        v_first:=false;
        v_match_type:=v_identifier.key;
      else
        v_intersection:=array(select unnest(v_intersection) intersect select unnest(v_matches));
      end if;
    end loop;

    v_candidates:=coalesce(v_intersection,'{}');
    if v_first then
      v_status:='missing_identifier';
    elsif cardinality(v_candidates)=1 then
      v_status:='matched';
      v_product_id:=v_candidates[1];
    elsif cardinality(v_candidates)>1 then
      v_status:='ambiguous';
      v_product_id:=null;
    elsif cardinality(v_union)>0 then
      v_status:='conflict';
      v_product_id:=null;
      v_candidates:=v_union;
    else
      v_status:='not_found';
      v_product_id:=null;
    end if;
    v_title:=null;
    if v_product_id is not null then
      select p.title into v_title from public.products p where p.id=v_product_id;
    end if;
    v_results:=v_results||jsonb_build_array(jsonb_build_object(
      'row_number',v_row_number,'status',v_status,'product_id',v_product_id,
      'product_title',v_title,'match_type',v_match_type,'candidate_product_ids',to_jsonb(v_candidates)
    ));
  end loop;
  return jsonb_build_object('rows',v_results);
end $$;

create or replace function public.admin_resolve_own_pim_import_identifiers(
  p_category_id text,p_rows jsonb
) returns jsonb
language sql stable security invoker
set search_path=public,private,pg_temp
as $$ select private.admin_resolve_own_pim_import_identifiers($1,$2) $$;

revoke all on function private.admin_resolve_own_pim_import_identifiers(text,jsonb),
 public.admin_resolve_own_pim_import_identifiers(text,jsonb) from public,anon;
grant execute on function private.admin_resolve_own_pim_import_identifiers(text,jsonb),
 public.admin_resolve_own_pim_import_identifiers(text,jsonb) to authenticated;

comment on function public.admin_resolve_own_pim_import_identifiers(text,jsonb) is
'Read-only Own PIM CSV identity resolver. Intersects supplied product/variant identifiers and returns matched, ambiguous, conflict, not_found or missing_identifier without mutating catalogue records.';
