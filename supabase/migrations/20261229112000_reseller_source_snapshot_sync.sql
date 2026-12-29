-- Controlled source snapshot upsert. Reseller-owned publication and policy overrides survive source refresh.
create or replace function private.admin_sync_reseller_source_snapshot(p_snapshot jsonb)
returns jsonb language plpgsql security definer set search_path=''
as $$
declare
 v_sector text:=p_snapshot->>'source_sector';
 v_source_id text:=nullif(btrim(p_snapshot->>'source_product_id'),'');
 v_revision text:=nullif(btrim(p_snapshot->>'source_revision'),'');
 v_price numeric:=nullif(p_snapshot->>'source_base_price','')::numeric;
 v_id uuid; v_markup numeric; v_customer numeric; v_published boolean;
begin
 if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
 if v_sector is null or v_sector not in ('own_business','supplier_business') or v_source_id is null
    or v_revision is null or v_price is null or v_price<0 or nullif(btrim(p_snapshot->>'title'),'') is null then
   raise exception 'invalid source snapshot';
 end if;
 select id,markup_percent,published into v_id,v_markup,v_published
 from reseller_business.catalogue_products
 where source_sector=v_sector and source_product_id=v_source_id;
 v_customer:=case when v_markup is null then null else round(v_price*(1+v_markup/100),2) end;
 if v_id is null then
  insert into reseller_business.catalogue_products(source_sector,source_product_id,source_supplier_id,source_revision,source_updated_at,title,brand,category,description,image_url,source_base_price,source_snapshot,published)
  values(v_sector,v_source_id,nullif(p_snapshot->>'source_supplier_id',''),v_revision,nullif(p_snapshot->>'source_updated_at','')::timestamptz,btrim(p_snapshot->>'title'),coalesce(p_snapshot->>'brand',''),coalesce(p_snapshot->>'category',''),coalesce(p_snapshot->>'description',''),nullif(p_snapshot->>'image_url',''),v_price,coalesce(p_snapshot->'source_snapshot','{}'::jsonb),false)
  returning id into v_id;
 else
  update reseller_business.catalogue_products set source_supplier_id=nullif(p_snapshot->>'source_supplier_id',''),
   source_revision=v_revision,source_updated_at=nullif(p_snapshot->>'source_updated_at','')::timestamptz,
   title=btrim(p_snapshot->>'title'),brand=coalesce(p_snapshot->>'brand',''),category=coalesce(p_snapshot->>'category',''),
   description=coalesce(p_snapshot->>'description',''),image_url=nullif(p_snapshot->>'image_url',''),
   source_base_price=v_price,customer_price=v_customer,source_snapshot=coalesce(p_snapshot->'source_snapshot','{}'::jsonb),updated_at=now()
  where id=v_id;
 end if;
 return jsonb_build_object('id',v_id,'source_sector',v_sector,'source_product_id',v_source_id,'published',coalesce(v_published,false));
end $$;
create or replace function public.admin_sync_reseller_source_snapshot(p_snapshot jsonb)
returns jsonb language sql security definer set search_path='' as $$ select private.admin_sync_reseller_source_snapshot(p_snapshot) $$;
revoke all on function private.admin_sync_reseller_source_snapshot(jsonb) from public,anon,authenticated;
revoke all on function public.admin_sync_reseller_source_snapshot(jsonb) from public,anon;
grant execute on function public.admin_sync_reseller_source_snapshot(jsonb) to authenticated;