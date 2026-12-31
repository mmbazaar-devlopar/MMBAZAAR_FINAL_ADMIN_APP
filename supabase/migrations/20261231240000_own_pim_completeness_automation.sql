-- Automatically refresh immutable Own PIM completeness snapshots after rule/value changes.
create or replace function private.own_pim_completeness_refresh_trigger()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_product_id text; v_category_id text; v_old_category_id text;
begin
  if tg_table_name='own_product_attribute_values' then
    v_product_id:=case when tg_op='DELETE' then old.product_id else new.product_id end;
    perform private.admin_get_own_product_pim_overview(v_product_id);
    if tg_op='DELETE' then return old; else return new; end if;
  elsif tg_table_name='products' then
    v_product_id:=new.id;
    if new.supplier_id='own' then perform private.admin_get_own_product_pim_overview(v_product_id); end if;
    return new;
  end if;

  if tg_op<>'INSERT' then
    v_old_category_id:=old.category_id;
  end if;
  if tg_op<>'DELETE' then
    v_category_id:=new.category_id;
  end if;

  for v_product_id in
    select p.id from public.products p
    where p.supplier_id='own' and p.is_active
      and (
        (v_category_id is null and tg_table_name='own_product_attribute_definitions')
        or p.category_id=v_category_id
        or (v_old_category_id is not null and p.category_id=v_old_category_id)
      )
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

drop trigger if exists own_pim_product_category_completeness_refresh on public.products;
create trigger own_pim_product_category_completeness_refresh
after insert or update of category_id,is_active on public.products
for each row execute function private.own_pim_completeness_refresh_trigger();

drop trigger if exists own_pim_definition_completeness_refresh on public.own_product_attribute_definitions;
create trigger own_pim_definition_completeness_refresh
after insert or update of category_id,is_required,is_active on public.own_product_attribute_definitions
for each row execute function private.own_pim_completeness_refresh_trigger();

revoke all on function private.own_pim_completeness_refresh_trigger() from public,anon,authenticated;
comment on function private.own_pim_completeness_refresh_trigger() is
'Refreshes Own product completeness snapshots whenever Own attribute values or category template rules change.';

create or replace function private.admin_list_own_product_pim_completeness_history(p_product_id text)
returns setof public.own_product_pim_completeness_snapshots
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.own_pim_product_allowed(p_product_id) then
    raise exception 'Own PIM completeness history permission denied' using errcode='42501';
  end if;
  return query select * from public.own_product_pim_completeness_snapshots
    where product_id=p_product_id order by evaluated_at desc,id desc limit 100;
end $$;

create or replace function public.admin_list_own_product_pim_completeness_history(p_product_id text)
returns setof public.own_product_pim_completeness_snapshots
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_product_pim_completeness_history($1) $$;

revoke all on function private.admin_list_own_product_pim_completeness_history(text),
 public.admin_list_own_product_pim_completeness_history(text) from public,anon;
grant execute on function private.admin_list_own_product_pim_completeness_history(text),
 public.admin_list_own_product_pim_completeness_history(text) to authenticated;
