-- Preserve Admin-selected reseller delivery overrides and reconcile current prices
-- when the authoritative source catalogue price changes.
alter table reseller_business.reseller_catalogue_access
  add column if not exists delivery_charge_override numeric(14,2)
  check (delivery_charge_override is null or delivery_charge_override >= 0);

create or replace function private.admin_get_reseller_product_access(p_reseller_id uuid)
returns jsonb language plpgsql security definer set search_path = ''
as $$
declare v_reseller jsonb;
begin
  if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
  select jsonb_build_object(
    'id',r.id,'display_name',r.display_name,'status',r.status,'markup_percent',r.markup_percent
  ) into v_reseller from reseller_business.resellers r where r.id=p_reseller_id;
  if v_reseller is null then raise exception 'reseller not found'; end if;
  return jsonb_build_object(
    'reseller',v_reseller,
    'pricing_configured',coalesce((select pricing_configured from reseller_business.policy_settings limit 1),false),
    'delivery_configured',coalesce((select delivery_configured from reseller_business.policy_settings limit 1),false),
    'items',coalesce((
      select jsonb_agg(jsonb_build_object(
        'catalogue_product_id',p.id,'source_sector',p.source_sector,
        'source_product_id',p.source_product_id,'title',p.title,
        'source_base_price',p.source_base_price,'product_markup_percent',p.markup_percent,
        'published',p.published,'eligible',coalesce(a.eligible,false),
        'markup_percent',a.markup_percent,'customer_price',a.customer_price,
        'delivery_charge',a.delivery_charge,'delivery_charge_override',a.delivery_charge_override
      ) order by p.title)
      from reseller_business.catalogue_products p
      left join reseller_business.reseller_catalogue_access a
        on a.catalogue_product_id=p.id and a.reseller_id=p_reseller_id
      where p.published=true
    ),'[]'::jsonb)
  );
end $$;

create or replace function private.admin_save_reseller_product_access(
  p_reseller_id uuid,p_catalogue_product_id uuid,p_eligible boolean,
  p_markup_percent_override numeric default null,p_delivery_charge_override numeric default null
)
returns jsonb language plpgsql security definer set search_path = ''
as $$
declare
  v_status text; v_reseller_markup numeric; v_product record;
  v_scope text; v_min numeric; v_max numeric; v_default numeric;
  v_pricing_configured boolean; v_delivery_configured boolean;
  v_delivery_scope text; v_default_delivery numeric;
  v_markup numeric; v_customer_price numeric; v_delivery numeric;
begin
  if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
  if p_delivery_charge_override is not null and p_delivery_charge_override<0 then
    raise exception 'invalid delivery override';
  end if;
  select status,markup_percent into v_status,v_reseller_markup
    from reseller_business.resellers where id=p_reseller_id;
  if not found then raise exception 'reseller not found'; end if;
  select id,source_base_price,markup_percent,delivery_charge_override,published
    into v_product from reseller_business.catalogue_products where id=p_catalogue_product_id;
  if not found then raise exception 'catalogue product not found'; end if;

  if not p_eligible then
    insert into reseller_business.reseller_catalogue_access(
      reseller_id,catalogue_product_id,eligible,updated_at,updated_by
    ) values(p_reseller_id,p_catalogue_product_id,false,now(),auth.uid())
    on conflict(reseller_id,catalogue_product_id) do update
      set eligible=false,updated_at=now(),updated_by=auth.uid();
    return jsonb_build_object('eligible',false);
  end if;

  if v_status <> 'active' then raise exception 'only active resellers can receive products'; end if;
  if not v_product.published then raise exception 'product is not published in Reseller catalogue'; end if;
  select pricing_scope,pricing_min_percent,pricing_max_percent,default_markup_percent,
         pricing_configured,delivery_configured,delivery_charge_scope,default_delivery_charge
    into v_scope,v_min,v_max,v_default,v_pricing_configured,v_delivery_configured,
         v_delivery_scope,v_default_delivery
    from reseller_business.policy_settings limit 1;
  if not coalesce(v_pricing_configured,false) or not coalesce(v_delivery_configured,false) then
    raise exception 'pricing and delivery policies must be configured first';
  end if;

  v_markup := case v_scope
    when 'global' then v_default
    when 'per_reseller' then v_reseller_markup
    when 'per_product' then v_product.markup_percent
    when 'per_reseller_product' then p_markup_percent_override
    else null
  end;
  if v_markup is null then raise exception 'markup is required for the selected pricing scope'; end if;
  if v_min is null or v_max is null or v_markup<v_min or v_markup>v_max then
    raise exception 'markup outside configured policy';
  end if;
  if p_delivery_charge_override is not null then
    v_delivery := p_delivery_charge_override;
  elsif v_delivery_scope='per_product' then
    v_delivery := coalesce(v_product.delivery_charge_override,v_default_delivery);
  else
    v_delivery := v_default_delivery;
  end if;
  if v_delivery is null or v_delivery<0 then raise exception 'delivery charge is not configured'; end if;
  v_customer_price := round(v_product.source_base_price*(1+v_markup/100),2);

  insert into reseller_business.reseller_catalogue_access(
    reseller_id,catalogue_product_id,eligible,markup_percent,customer_price,
    delivery_charge,delivery_charge_override,updated_at,updated_by
  ) values(
    p_reseller_id,p_catalogue_product_id,true,v_markup,v_customer_price,
    v_delivery,p_delivery_charge_override,now(),auth.uid()
  )
  on conflict(reseller_id,catalogue_product_id) do update set
    eligible=true,markup_percent=excluded.markup_percent,customer_price=excluded.customer_price,
    delivery_charge=excluded.delivery_charge,
    delivery_charge_override=excluded.delivery_charge_override,
    updated_at=now(),updated_by=auth.uid();

  return jsonb_build_object(
    'eligible',true,'markup_percent',v_markup,'customer_price',v_customer_price,
    'delivery_charge',v_delivery,'delivery_charge_override',p_delivery_charge_override
  );
end $$;

create or replace function private.admin_sync_reseller_source_snapshot(p_snapshot jsonb)
returns jsonb language plpgsql security definer set search_path = ''
as $$
declare
 v_sector text:=p_snapshot->>'source_sector';
 v_source_id text:=nullif(btrim(p_snapshot->>'source_product_id'),'');
 v_revision text:=nullif(btrim(p_snapshot->>'source_revision'),'');
 v_price numeric:=nullif(p_snapshot->>'source_base_price','')::numeric;
 v_id uuid; v_markup numeric; v_published boolean;
 v_source_active boolean:=coalesce((p_snapshot->>'source_active')::boolean,false);
 v_customer numeric; v_delivery_scope text; v_default_delivery numeric;
 v_product_delivery numeric;
begin
 if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
 if v_sector is null or v_sector not in ('own_business','supplier_business') or v_source_id is null
    or v_revision is null or v_price is null or v_price<0 or nullif(btrim(p_snapshot->>'title'),'') is null then
   raise exception 'invalid source snapshot';
 end if;
 select id,markup_percent,published into v_id,v_markup,v_published
 from reseller_business.catalogue_products where source_sector=v_sector and source_product_id=v_source_id;
 v_customer:=case when v_markup is null then null else round(v_price*(1+v_markup/100),2) end;
 if v_id is null then
  insert into reseller_business.catalogue_products(
   source_sector,source_product_id,source_supplier_id,source_revision,source_updated_at,
   title,brand,category,description,image_url,source_base_price,source_snapshot,published
  ) values(
   v_sector,v_source_id,nullif(p_snapshot->>'source_supplier_id',''),v_revision,
   nullif(p_snapshot->>'source_updated_at','')::timestamptz,btrim(p_snapshot->>'title'),
   coalesce(p_snapshot->>'brand',''),coalesce(p_snapshot->>'category',''),
   coalesce(p_snapshot->>'description',''),nullif(p_snapshot->>'image_url',''),
   v_price,coalesce(p_snapshot->'source_snapshot','{}'::jsonb),false
  ) returning id into v_id;
 else
  update reseller_business.catalogue_products set
   source_supplier_id=nullif(p_snapshot->>'source_supplier_id',''),
   source_revision=v_revision,source_updated_at=nullif(p_snapshot->>'source_updated_at','')::timestamptz,
   title=btrim(p_snapshot->>'title'),brand=coalesce(p_snapshot->>'brand',''),
   category=coalesce(p_snapshot->>'category',''),description=coalesce(p_snapshot->>'description',''),
   image_url=nullif(p_snapshot->>'image_url',''),source_base_price=v_price,customer_price=v_customer,
   published=case when v_source_active then published else false end,
   source_snapshot=coalesce(p_snapshot->'source_snapshot','{}'::jsonb),updated_at=now()
  where id=v_id;
 end if;

 select delivery_charge_scope,default_delivery_charge
   into v_delivery_scope,v_default_delivery from reseller_business.policy_settings limit 1;
 select delivery_charge_override into v_product_delivery
   from reseller_business.catalogue_products where id=v_id;
 update reseller_business.reseller_catalogue_access a set
   eligible=case when v_source_active then a.eligible else false end,
   customer_price=case
     when v_source_active and a.eligible and a.markup_percent is not null
       then round(v_price*(1+a.markup_percent/100),2)
     else a.customer_price end,
   delivery_charge=case
     when v_source_active and a.eligible and a.delivery_charge_override is null
       then case when v_delivery_scope='per_product'
         then coalesce(v_product_delivery,v_default_delivery) else v_default_delivery end
     else a.delivery_charge end,
   updated_at=now()
 where a.catalogue_product_id=v_id;

 return jsonb_build_object(
  'id',v_id,'source_sector',v_sector,'source_product_id',v_source_id,
  'source_active',v_source_active,
  'published',case when v_source_active then coalesce(v_published,false) else false end
 );
end $$;
revoke all on function private.admin_get_reseller_product_access(uuid) from public,anon,authenticated;
revoke all on function private.admin_save_reseller_product_access(uuid,uuid,boolean,numeric,numeric) from public,anon,authenticated;
revoke all on function private.admin_sync_reseller_source_snapshot(jsonb) from public,anon,authenticated;
