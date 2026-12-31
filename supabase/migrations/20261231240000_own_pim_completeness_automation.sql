-- Automatically refresh immutable Own PIM completeness snapshots after rule/value changes.
create or replace function private.own_pim_completeness_refresh_trigger()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_product_id text; v_category_id text;
begin
  if tg_table_name='own_product_attribute_values' then
    v_product_id:=case when tg_op='DELETE' then old.product_id else new.product_id end;
    perform private.admin_get_own_product_pim_overview(v_product_id);
    if tg_op='DELETE' then return old; else return new; end if;
  end if;

  v_category_id:=case when tg_op='DELETE' then old.category_id else new.category_id end;
  for v_product_id in
    select p.id from public.products p
    where p.supplier_id='own' and p.category_id=v_category_id and p.is_active
  loop
    perform private.admin_get_own_product_pim_overview(v_product_id);
  end loop;
  if tg_op='DELETE' then return old; else return new; end if;
end $$;

drop trigger if exists own_pim_values_completeness_refresh on public.own_product_attribute_values;
create trigger own_pim_values_completeness_refresh
after insert or update or delete on public.own_product_attribute_values
for each row execute function private.own_pim_completeness_refresh_trigger();

drop trigger if exists own_pim_template_completeness_refresh on public.own_product_attribute_templates;
create trigger own_pim_template_completeness_refresh
after insert or update of category_id,required_attribute_ids,is_active,version
on public.own_product_attribute_templates
for each row execute function private.own_pim_completeness_refresh_trigger();

revoke all on function private.own_pim_completeness_refresh_trigger() from public,anon,authenticated;
comment on function private.own_pim_completeness_refresh_trigger() is
'Refreshes Own product completeness snapshots whenever Own attribute values or category template rules change.';
