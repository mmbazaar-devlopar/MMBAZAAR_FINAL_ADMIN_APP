-- Own-only bulk fill for missing PIM attribute values with per-product conflict results.
create or replace function private.admin_bulk_fill_own_pim_attribute(
 p_category_id text,p_attribute_id text,p_product_ids jsonb,p_value jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare item text; product_row public.products%rowtype;
        definition public.own_product_attribute_definitions%rowtype;
        old_value jsonb; old_version integer; new_version integer;
        results jsonb:='[]'::jsonb; saved_count integer:=0; conflict_count integer:=0; failed_count integer:=0;
        scalar text; outcome text; detail text;
begin
  if not private.can_manage_products() then raise exception 'Own PIM permission denied' using errcode='42501'; end if;
  if nullif(btrim(p_category_id),'') is null or jsonb_typeof(p_product_ids)<>'array' or
     jsonb_array_length(p_product_ids)<1 or jsonb_array_length(p_product_ids)>100 or
     p_value is null or p_value='null'::jsonb or p_value='""'::jsonb then
    raise exception 'Bulk PIM input invalid' using errcode='22023';
  end if;
  select * into definition from public.own_product_attribute_definitions d
    where d.id=p_attribute_id and d.is_active
      and (d.category_id is null or d.category_id=p_category_id);
  if not found then raise exception 'Attribute is not available for this category' using errcode='22023'; end if;
  scalar:=case when jsonb_typeof(p_value)='string' then p_value#>>'{}' else p_value::text end;
  if (definition.data_type='number' and (jsonb_typeof(p_value)<>'number' or (p_value#>>'{}')::numeric<0))
     or (definition.data_type='boolean' and jsonb_typeof(p_value)<>'boolean')
     or (definition.data_type='text' and (jsonb_typeof(p_value)<>'string' or length(p_value#>>'{}')>5000))
     or (definition.data_type='choice' and not (definition.allowed_values ? scalar))
     or (definition.data_type='multi_choice' and (
       case when jsonb_typeof(p_value)<>'array' then true
       else exists(select 1 from jsonb_array_elements_text(p_value) choice where not (definition.allowed_values ? choice))
       end
     )) then
    raise exception 'Bulk value does not match attribute type or allowed options' using errcode='22023';
  end if;

  for item in select distinct jsonb_array_elements_text(p_product_ids) loop
    outcome:='saved'; detail:=null;
    begin
      select * into product_row from public.products p
        where p.id=item and p.supplier_id='own' and p.category_id=p_category_id and p.is_active;
      if not found then
        outcome:='failed'; detail:='Own active product/category mismatch';
      else
        select value,version into old_value,old_version
          from public.own_product_attribute_values
          where product_id=item and attribute_id=p_attribute_id for update;
        if found and old_value<>'null'::jsonb and old_value<>'""'::jsonb and
           case when jsonb_typeof(old_value)='array' then jsonb_array_length(old_value)>0 else true end then
          outcome:='conflict'; detail:='Value is no longer missing; reload before bulk fill';
        else
          new_version:=coalesce(old_version,0)+1;
          insert into public.own_product_attribute_history(product_id,attribute_id,before_value,after_value,version)
          values(item,p_attribute_id,old_value,p_value,new_version);
          insert into public.own_product_attribute_values(product_id,attribute_id,value,version)
          values(item,p_attribute_id,p_value,new_version)
          on conflict(product_id,attribute_id) do update set value=excluded.value,
            version=excluded.version,updated_by=auth.uid(),updated_at=now();
        end if;
      end if;
    exception when others then
      outcome:='failed'; detail:=left(sqlerrm,180);
    end;
    if outcome='saved' then saved_count:=saved_count+1;
    elsif outcome='conflict' then conflict_count:=conflict_count+1;
    else failed_count:=failed_count+1;
    end if;
    results:=results||jsonb_build_array(jsonb_build_object(
      'product_id',item,'status',outcome,'message',detail
    ));
  end loop;
  return jsonb_build_object(
    'saved_count',saved_count,'conflict_count',conflict_count,
    'failed_count',failed_count,'results',results
  );
end $$;

create or replace function public.admin_bulk_fill_own_pim_attribute(
 p_category_id text,p_attribute_id text,p_product_ids jsonb,p_value jsonb
) returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_bulk_fill_own_pim_attribute($1,$2,$3,$4) $$;

revoke all on function private.admin_bulk_fill_own_pim_attribute(text,text,jsonb,jsonb),
 public.admin_bulk_fill_own_pim_attribute(text,text,jsonb,jsonb) from public,anon;
grant execute on function private.admin_bulk_fill_own_pim_attribute(text,text,jsonb,jsonb),
 public.admin_bulk_fill_own_pim_attribute(text,text,jsonb,jsonb) to authenticated;
