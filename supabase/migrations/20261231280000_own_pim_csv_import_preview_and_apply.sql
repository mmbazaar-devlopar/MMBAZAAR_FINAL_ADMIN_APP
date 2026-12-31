-- Own PIM CSV import preview and explicit atomic/partial apply semantics.
create or replace function private.admin_preview_own_pim_import(p_rows jsonb)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare item record; product_row public.products%rowtype; attr record;
        row_errors jsonb; result_rows jsonb:='[]'::jsonb; seen_ids text[]:='{}'; product_id_value text;
begin
  if not private.can_manage_products() then raise exception 'Own PIM import permission denied' using errcode='42501'; end if;
  if jsonb_typeof(p_rows)<>'array' or jsonb_array_length(p_rows)<1 or jsonb_array_length(p_rows)>100 then
    raise exception 'CSV import accepts 1–100 rows per batch' using errcode='22023';
  end if;
  for item in select value,ordinality from jsonb_array_elements(p_rows) with ordinality as x(value,ordinality) loop
    product_id_value:=nullif(btrim(item.value->>'product_id'),'');
    row_errors:='[]'::jsonb;
    if product_id_value is null then
      row_errors:=row_errors||jsonb_build_array('product_id is required');
    elsif product_id_value=any(seen_ids) then
      row_errors:=row_errors||jsonb_build_array('duplicate product_id in CSV');
    else
      seen_ids:=array_append(seen_ids,product_id_value);
      select * into product_row from public.products p
        where p.id=product_id_value and p.supplier_id='own' and p.is_active;
      if not found then
        row_errors:=row_errors||jsonb_build_array('Own active product not found');
      elsif item.value->'values' is null or jsonb_typeof(item.value->'values')<>'object' then
        row_errors:=row_errors||jsonb_build_array('values object is required');
      else
        for attr in select key,value from jsonb_each(item.value->'values') loop
          declare definition public.own_product_attribute_definitions%rowtype;
                  scalar text;
          begin
            select * into definition from public.own_product_attribute_definitions d
              where d.id=attr.key and d.is_active
                and (d.category_id is null or d.category_id=product_row.category_id);
            if not found then
              row_errors:=row_errors||jsonb_build_array('unknown or category-incompatible attribute: '||attr.key);
            else
              scalar:=case when jsonb_typeof(attr.value)='string' then attr.value#>>'{}' else attr.value::text end;
              if (definition.data_type='number' and case when jsonb_typeof(attr.value)='number'
                    then (attr.value#>>'{}')::numeric<0 else true end)
                or (definition.data_type='boolean' and jsonb_typeof(attr.value)<>'boolean')
                or (definition.data_type='text' and (jsonb_typeof(attr.value)<>'string' or length(attr.value#>>'{}')>5000))
                or (definition.data_type='choice' and not (definition.allowed_values ? scalar))
                or (definition.data_type='multi_choice' and case
                  when jsonb_typeof(attr.value)<>'array' then true
                  else exists(select 1 from jsonb_array_elements_text(attr.value) choice
                    where not (definition.allowed_values ? choice))
                end) then
                row_errors:=row_errors||jsonb_build_array('invalid value for attribute: '||attr.key);
              end if;
            end if;
          end;
        end loop;
        if exists(select 1 from public.own_product_attribute_templates t
            where t.category_id=product_row.category_id and t.is_active) then
          for attr in
            select jsonb_array_elements_text(t.required_attribute_ids) as id
            from public.own_product_attribute_templates t
            where t.category_id=product_row.category_id and t.is_active
          loop
            if not exists(select 1 from public.own_product_attribute_values val
                where val.product_id=product_id_value and val.attribute_id=attr.id
                  and val.value<>'null'::jsonb and val.value<>'""'::jsonb
                  and case when jsonb_typeof(val.value)='array' then jsonb_array_length(val.value)>0 else true end)
              and not (
                item.value->'values' ? attr.id and
                item.value->'values'->attr.id<>'null'::jsonb and
                item.value->'values'->attr.id<>'""'::jsonb
              ) then
              row_errors:=row_errors||jsonb_build_array('required template attribute missing: '||attr.id);
            end if;
          end loop;
        else
          for attr in
            select d.id from public.own_product_attribute_definitions d
            where d.is_active and d.is_required
              and (d.category_id is null or d.category_id=product_row.category_id)
          loop
            if not exists(select 1 from public.own_product_attribute_values val
                where val.product_id=product_id_value and val.attribute_id=attr.id
                  and val.value<>'null'::jsonb and val.value<>'""'::jsonb
                  and case when jsonb_typeof(val.value)='array' then jsonb_array_length(val.value)>0 else true end)
              and not (
                item.value->'values' ? attr.id and
                item.value->'values'->attr.id<>'null'::jsonb and
                item.value->'values'->attr.id<>'""'::jsonb
              ) then
              row_errors:=row_errors||jsonb_build_array('required attribute missing: '||attr.id);
            end if;
          end loop;
        end if;
      end if;
    end if;
    result_rows:=result_rows||jsonb_build_array(jsonb_build_object(
      'row_number',item.ordinality,'product_id',product_id_value,
      'valid',jsonb_array_length(row_errors)=0,'errors',row_errors
    ));
  end loop;
  return jsonb_build_object(
    'total_rows',jsonb_array_length(p_rows),
    'valid_rows',(select count(*) from jsonb_array_elements(result_rows) r where (r->>'valid')::boolean),
    'invalid_rows',(select count(*) from jsonb_array_elements(result_rows) r where not (r->>'valid')::boolean),
    'rows',result_rows
  );
end $$;

create or replace function private.admin_apply_own_pim_import(p_rows jsonb,p_mode text)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare item record; product_id_value text; result_rows jsonb:='[]'::jsonb;
        saved_count integer:=0; failed_count integer:=0; response jsonb;
begin
  if not private.can_manage_products() then raise exception 'Own PIM import permission denied' using errcode='42501'; end if;
  if p_mode not in ('atomic','partial') or jsonb_typeof(p_rows)<>'array' or
     jsonb_array_length(p_rows)<1 or jsonb_array_length(p_rows)>100 then
    raise exception 'Import mode or row count invalid' using errcode='22023';
  end if;
  response:=private.admin_preview_own_pim_import(p_rows);
  if (response->>'invalid_rows')::integer>0 and p_mode='atomic' then
    raise exception 'Atomic import rejected: preview contains invalid rows' using errcode='22023',
      detail=response::text;
  end if;
  for item in select value,ordinality from jsonb_array_elements(p_rows) with ordinality as x(value,ordinality) loop
    product_id_value:=nullif(btrim(item.value->>'product_id'),'');
    if p_mode='partial' then
      begin
        perform private.admin_save_own_pim_values(product_id_value,item.value->'values');
        saved_count:=saved_count+1;
        result_rows:=result_rows||jsonb_build_array(jsonb_build_object(
          'row_number',item.ordinality,'product_id',product_id_value,'status','saved','message',null
        ));
      exception when others then
        failed_count:=failed_count+1;
        result_rows:=result_rows||jsonb_build_array(jsonb_build_object(
          'row_number',item.ordinality,'product_id',product_id_value,'status','failed','message',left(sqlerrm,200)
        ));
      end;
    else
      perform private.admin_save_own_pim_values(product_id_value,item.value->'values');
      saved_count:=saved_count+1;
      result_rows:=result_rows||jsonb_build_array(jsonb_build_object(
        'row_number',item.ordinality,'product_id',product_id_value,'status','saved','message',null
      ));
    end if;
  end loop;
  return jsonb_build_object(
    'mode',p_mode,'saved_count',saved_count,'failed_count',failed_count,'rows',result_rows
  );
end $$;

create or replace function public.admin_preview_own_pim_import(p_rows jsonb)
returns jsonb language sql stable security invoker set search_path=public,private,pg_temp
as $$ select private.admin_preview_own_pim_import($1) $$;
create or replace function public.admin_apply_own_pim_import(p_rows jsonb,p_mode text)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_apply_own_pim_import($1,$2) $$;

revoke all on function private.admin_preview_own_pim_import(jsonb),
 private.admin_apply_own_pim_import(jsonb,text),
 public.admin_preview_own_pim_import(jsonb),
 public.admin_apply_own_pim_import(jsonb,text) from public,anon;
grant execute on function private.admin_preview_own_pim_import(jsonb),
 private.admin_apply_own_pim_import(jsonb,text),
 public.admin_preview_own_pim_import(jsonb),
 public.admin_apply_own_pim_import(jsonb,text) to authenticated;
