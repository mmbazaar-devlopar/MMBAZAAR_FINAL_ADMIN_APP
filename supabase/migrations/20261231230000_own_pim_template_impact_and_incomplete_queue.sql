-- Own PIM template lifecycle, impact preview and incomplete-product queue.
create or replace function private.admin_upsert_own_product_attribute_template_v2(
 p_template_id text,p_category_id text,p_name text,p_description text,
 p_required_attribute_ids jsonb,p_is_active boolean,p_expected_version integer
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_attribute_templates%rowtype; item text;
begin
  if not private.can_manage_products() then raise exception 'অনুমতি নেই' using errcode='42501'; end if;
  if nullif(btrim(p_category_id),'') is null or nullif(btrim(p_name),'') is null or
     p_required_attribute_ids is null or jsonb_typeof(p_required_attribute_ids)<>'array' or
     p_expected_version is null or p_expected_version<0 then
    raise exception 'Template fields সঠিক নয়' using errcode='22023';
  end if;
  for item in select jsonb_array_elements_text(p_required_attribute_ids) loop
    if not exists(select 1 from public.own_product_attribute_definitions d
      where d.id=item and d.is_active and (d.category_id is null or d.category_id=p_category_id)) then
      raise exception 'Template-এ অজানা বা category-বহির্ভূত attribute আছে' using errcode='22023';
    end if;
  end loop;
  if jsonb_array_length(p_required_attribute_ids) <>
     (select count(distinct jsonb_array_elements_text) from jsonb_array_elements_text(p_required_attribute_ids)) then
    raise exception 'একই attribute একাধিকবার দেওয়া যাবে না' using errcode='22023';
  end if;
  if nullif(btrim(coalesce(p_template_id,'')),'') is null then
    if p_expected_version<>0 then raise exception 'নতুন template version শূন্য হতে হবে' using errcode='22023'; end if;
    insert into public.own_product_attribute_templates(category_id,name,description,required_attribute_ids,is_active)
    values(btrim(p_category_id),btrim(p_name),btrim(coalesce(p_description,'')),
      p_required_attribute_ids,coalesce(p_is_active,true)) returning * into v;
  else
    update public.own_product_attribute_templates set
      category_id=btrim(p_category_id),name=btrim(p_name),description=btrim(coalesce(p_description,'')),
      required_attribute_ids=p_required_attribute_ids,is_active=coalesce(p_is_active,true),
      version=version+1,updated_at=now()
    where id=p_template_id and version=p_expected_version returning * into v;
    if not found then raise exception 'Template পরিবর্তিত হয়েছে; reload করে আবার চেষ্টা করুন' using errcode='40001'; end if;
  end if;
  return to_jsonb(v);
end $$;

create or replace function public.admin_upsert_own_product_attribute_template_v2(
 p_template_id text,p_category_id text,p_name text,p_description text,
 p_required_attribute_ids jsonb,p_is_active boolean,p_expected_version integer
) returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_upsert_own_product_attribute_template_v2($1,$2,$3,$4,$5,$6,$7) $$;

create or replace function private.admin_preview_own_pim_template_impact(
 p_category_id text,p_required_attribute_ids jsonb
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_products integer; v_incomplete integer;
begin
  if not private.can_manage_products() or nullif(btrim(p_category_id),'') is null or
     jsonb_typeof(p_required_attribute_ids)<>'array' then
    raise exception 'Own PIM permission বা template input সঠিক নয়' using errcode='42501';
  end if;
  select count(*)::integer,
         count(*) filter(where x.missing_count>0)::integer
    into v_products,v_incomplete
  from public.products p
  cross join lateral (
    select count(*) filter(where not exists(
      select 1 from public.own_product_attribute_values val
      where val.product_id=p.id and val.attribute_id=required.id
        and val.value<>'null'::jsonb and val.value<>'""'::jsonb
        and case when jsonb_typeof(val.value)='array' then jsonb_array_length(val.value)>0 else true end
    ))::integer as missing_count
    from jsonb_array_elements_text(p_required_attribute_ids) required(id)
  ) x
  where p.supplier_id='own' and p.category_id=p_category_id and p.is_active;
  return jsonb_build_object('category_id',p_category_id,'active_product_count',coalesce(v_products,0),
    'incomplete_product_count',coalesce(v_incomplete,0),
    'complete_product_count',greatest(coalesce(v_products,0)-coalesce(v_incomplete,0),0));
end $$;

create or replace function private.admin_list_own_pim_incomplete_products(
 p_category_id text,p_search text default null,p_limit integer default 50,p_offset integer default 0
) returns table(
 product_id text,product_title text,required_count integer,completed_count integer,
 missing_attribute_ids jsonb,completeness_percent numeric
) language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_required jsonb;
begin
  if not private.can_manage_products() or nullif(btrim(p_category_id),'') is null then
    raise exception 'Own PIM permission denied' using errcode='42501';
  end if;
  if p_limit<1 or p_limit>100 or p_offset<0 then
    raise exception 'Pagination range invalid' using errcode='22023';
  end if;
  select t.required_attribute_ids into v_required
  from public.own_product_attribute_templates t where t.category_id=p_category_id and t.is_active limit 1;
  if v_required is null then
    select coalesce(jsonb_agg(d.id order by d.sort_order,d.display_name),'[]'::jsonb) into v_required
    from public.own_product_attribute_definitions d
    where d.is_active and d.is_required and (d.category_id is null or d.category_id=p_category_id);
  end if;
  return query
  select p.id,p.title,stats.required_count,stats.completed_count,stats.missing_ids,
    case when stats.required_count=0 then 100::numeric
      else round(stats.completed_count*100.0/stats.required_count,2) end
  from public.products p
  cross join lateral (
    select count(*)::integer as required_count,
      count(*) filter(where exists(
        select 1 from public.own_product_attribute_values val
        where val.product_id=p.id and val.attribute_id=required.id
          and val.value<>'null'::jsonb and val.value<>'""'::jsonb
          and case when jsonb_typeof(val.value)='array' then jsonb_array_length(val.value)>0 else true end
      ))::integer as completed_count,
      coalesce(jsonb_agg(required.id) filter(where not exists(
        select 1 from public.own_product_attribute_values val
        where val.product_id=p.id and val.attribute_id=required.id
          and val.value<>'null'::jsonb and val.value<>'""'::jsonb
          and case when jsonb_typeof(val.value)='array' then jsonb_array_length(val.value)>0 else true end
      )),'[]'::jsonb) as missing_ids
    from jsonb_array_elements_text(v_required) required(id)
  ) stats
  where p.supplier_id='own' and p.category_id=p_category_id and p.is_active
    and stats.completed_count<stats.required_count
    and (nullif(btrim(coalesce(p_search,'')),'') is null or p.title ilike '%'||btrim(p_search)||'%')
  order by p.title,p.id limit p_limit offset p_offset;
end $$;

create or replace function public.admin_preview_own_pim_template_impact(p_category_id text,p_required_attribute_ids jsonb)
returns jsonb language sql stable security invoker set search_path=public,private,pg_temp
as $$ select private.admin_preview_own_pim_template_impact($1,$2) $$;
create or replace function public.admin_list_own_pim_incomplete_products(
 p_category_id text,p_search text default null,p_limit integer default 50,p_offset integer default 0
) returns table(product_id text,product_title text,required_count integer,completed_count integer,
 missing_attribute_ids jsonb,completeness_percent numeric)
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_pim_incomplete_products($1,$2,$3,$4) $$;

revoke all on function private.admin_upsert_own_product_attribute_template_v2(text,text,text,text,jsonb,boolean,integer),
 public.admin_upsert_own_product_attribute_template_v2(text,text,text,text,jsonb,boolean,integer),
 private.admin_preview_own_pim_template_impact(text,jsonb),public.admin_preview_own_pim_template_impact(text,jsonb),
 private.admin_list_own_pim_incomplete_products(text,text,integer,integer),
 public.admin_list_own_pim_incomplete_products(text,text,integer,integer) from public,anon;
grant execute on function private.admin_upsert_own_product_attribute_template_v2(text,text,text,text,jsonb,boolean,integer),
 public.admin_upsert_own_product_attribute_template_v2(text,text,text,text,jsonb,boolean,integer),
 private.admin_preview_own_pim_template_impact(text,jsonb),public.admin_preview_own_pim_template_impact(text,jsonb),
 private.admin_list_own_pim_incomplete_products(text,text,integer,integer),
 public.admin_list_own_pim_incomplete_products(text,text,integer,integer) to authenticated;

create or replace function private.admin_list_own_pim_attribute_definitions(p_category_id text)
returns setof public.own_product_attribute_definitions
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.can_manage_products() or not exists(
    select 1 from public.products p where p.supplier_id='own' and p.category_id=p_category_id
  ) then
    raise exception 'Own category attribute permission denied' using errcode='42501';
  end if;
  return query select * from public.own_product_attribute_definitions d
    where d.is_active and (d.category_id is null or d.category_id=p_category_id)
    order by d.sort_order,d.display_name;
end $$;

create or replace function public.admin_list_own_pim_attribute_definitions(p_category_id text)
returns setof public.own_product_attribute_definitions
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_pim_attribute_definitions($1) $$;

revoke all on function private.admin_list_own_pim_attribute_definitions(text),
 public.admin_list_own_pim_attribute_definitions(text) from public,anon;
grant execute on function private.admin_list_own_pim_attribute_definitions(text),
 public.admin_list_own_pim_attribute_definitions(text) to authenticated;

create or replace function private.admin_list_own_pim_attribute_templates(p_category_id text)
returns setof public.own_product_attribute_templates
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.can_manage_products() or not exists(
    select 1 from public.products p where p.supplier_id='own' and p.category_id=p_category_id
  ) then raise exception 'Own category template permission denied' using errcode='42501'; end if;
  return query select * from public.own_product_attribute_templates
    where category_id=p_category_id order by is_active desc,updated_at desc,id;
end $$;

create or replace function public.admin_list_own_pim_attribute_templates(p_category_id text)
returns setof public.own_product_attribute_templates
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_pim_attribute_templates($1) $$;

revoke all on function private.admin_list_own_pim_attribute_templates(text),
 public.admin_list_own_pim_attribute_templates(text) from public,anon;
grant execute on function private.admin_list_own_pim_attribute_templates(text),
 public.admin_list_own_pim_attribute_templates(text) to authenticated;
