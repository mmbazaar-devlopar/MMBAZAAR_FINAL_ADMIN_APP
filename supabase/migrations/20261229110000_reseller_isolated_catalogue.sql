-- Reseller-owned catalogue projection. Source-sector data is supplied through a versioned snapshot contract;
-- this schema never reads or mutates Own Business or Supplier Business tables.
create table if not exists reseller_business.catalogue_products (
  id uuid primary key default gen_random_uuid(),
  source_sector text not null check (source_sector in ('own_business','supplier_business')),
  source_product_id text not null,
  source_supplier_id text,
  source_revision text not null,
  source_updated_at timestamptz,
  title text not null,
  brand text not null default '',
  category text not null default '',
  description text not null default '',
  image_url text,
  source_base_price numeric(14,2) not null check (source_base_price >= 0),
  markup_percent numeric(7,3),
  customer_price numeric(14,2),
  delivery_charge_override numeric(14,2) check (delivery_charge_override is null or delivery_charge_override >= 0),
  published boolean not null default false,
  source_snapshot jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(source_sector, source_product_id)
);
create index if not exists reseller_catalogue_published_idx
  on reseller_business.catalogue_products(published, updated_at desc);
alter table reseller_business.catalogue_products enable row level security;
revoke all on reseller_business.catalogue_products from anon, authenticated;

create or replace function private.admin_get_reseller_catalogue()
returns jsonb language plpgsql security definer set search_path = ''
as $$
begin
  if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
  return jsonb_build_object(
    'pricing_configured', coalesce((select pricing_configured from reseller_business.policy_settings limit 1),false),
    'delivery_configured', coalesce((select delivery_configured from reseller_business.policy_settings limit 1),false),
    'items', coalesce((select jsonb_agg(to_jsonb(p) order by p.updated_at desc)
      from reseller_business.catalogue_products p), '[]'::jsonb)
  );
end $$;

create or replace function private.admin_save_reseller_catalogue_product(p_product jsonb)
returns jsonb language plpgsql security definer set search_path = ''
as $$
declare
  v_sector text := p_product->>'source_sector';
  v_source_id text := nullif(btrim(p_product->>'source_product_id'),'');
  v_revision text := nullif(btrim(p_product->>'source_revision'),'');
  v_price numeric := nullif(p_product->>'source_base_price','')::numeric;
  v_markup numeric;
  v_customer numeric;
  v_delivery numeric;
  v_pricing_scope text;
  v_min numeric;
  v_max numeric;
  v_default numeric;
  v_delivery_configured boolean;
  v_pricing_configured boolean;
  v_id uuid;
  v_publish boolean := coalesce((p_product->>'published')::boolean,false);
begin
  if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
  if v_sector not in ('own_business','supplier_business') or v_source_id is null or v_revision is null
     or v_price is null or v_price < 0 or nullif(btrim(p_product->>'title'),'') is null then
    raise exception 'invalid source product snapshot';
  end if;
  select pricing_configured, delivery_configured, pricing_min_percent, pricing_max_percent,
         default_markup_percent, pricing_scope
    into v_pricing_configured, v_delivery_configured, v_min, v_max, v_default, v_pricing_scope
    from reseller_business.policy_settings limit 1;
  if v_publish and (not coalesce(v_pricing_configured,false) or not coalesce(v_delivery_configured,false)) then
    raise exception 'reseller pricing and delivery policies must be configured before publishing';
  end if;
  v_markup := coalesce(nullif(p_product->>'markup_percent','')::numeric, v_default);
  if v_markup is not null and (v_markup < v_min or v_markup > v_max) then
    raise exception 'markup outside configured policy';
  end if;
  if v_publish and v_markup is null then raise exception 'markup is required'; end if;
  v_customer := case when v_markup is null then null else round(v_price * (1 + v_markup / 100),2) end;
  v_delivery := nullif(p_product->>'delivery_charge_override','')::numeric;
  if v_delivery is not null and v_delivery < 0 then raise exception 'invalid delivery override'; end if;
  insert into reseller_business.catalogue_products(
    source_sector,source_product_id,source_supplier_id,source_revision,source_updated_at,
    title,brand,category,description,image_url,source_base_price,markup_percent,customer_price,
    delivery_charge_override,published,source_snapshot,updated_at
  ) values (
    v_sector,v_source_id,nullif(p_product->>'source_supplier_id',''),v_revision,
    nullif(p_product->>'source_updated_at','')::timestamptz,
    btrim(p_product->>'title'),coalesce(p_product->>'brand',''),coalesce(p_product->>'category',''),
    coalesce(p_product->>'description',''),nullif(p_product->>'image_url',''),v_price,v_markup,v_customer,
    v_delivery,v_publish,coalesce(p_product->'source_snapshot','{}'::jsonb),now()
  )
  on conflict(source_sector,source_product_id) do update set
    source_supplier_id=excluded.source_supplier_id,source_revision=excluded.source_revision,
    source_updated_at=excluded.source_updated_at,title=excluded.title,brand=excluded.brand,
    category=excluded.category,description=excluded.description,image_url=excluded.image_url,
    source_base_price=excluded.source_base_price,markup_percent=excluded.markup_percent,
    customer_price=excluded.customer_price,delivery_charge_override=excluded.delivery_charge_override,
    published=excluded.published,source_snapshot=excluded.source_snapshot,updated_at=now()
  returning id into v_id;
  return jsonb_build_object('id',v_id,'source_sector',v_sector,'source_product_id',v_source_id,
    'source_base_price',v_price,'markup_percent',v_markup,'customer_price',v_customer,'published',v_publish);
end $$;

create or replace function public.admin_get_reseller_catalogue()
returns jsonb language sql security definer set search_path = ''
as $$ select private.admin_get_reseller_catalogue() $$;
create or replace function public.admin_save_reseller_catalogue_product(p_product jsonb)
returns jsonb language sql security definer set search_path = ''
as $$ select private.admin_save_reseller_catalogue_product(p_product) $$;
revoke all on function private.admin_get_reseller_catalogue() from public, anon, authenticated;
revoke all on function private.admin_save_reseller_catalogue_product(jsonb) from public, anon, authenticated;
revoke all on function public.admin_get_reseller_catalogue() from public, anon;
revoke all on function public.admin_save_reseller_catalogue_product(jsonb) from public, anon;
grant execute on function public.admin_get_reseller_catalogue() to authenticated;
grant execute on function public.admin_save_reseller_catalogue_product(jsonb) to authenticated;
