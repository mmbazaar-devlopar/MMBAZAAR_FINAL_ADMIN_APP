-- Return the exact Reseller-facing price and provenance fields needed by the website.
-- No source-sector tables are exposed and no source ownership is changed.
create or replace function private.reseller_get_my_catalogue_impl()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_reseller_id uuid;
  v_reseller jsonb;
  v_pricing_configured boolean;
  v_delivery_configured boolean;
  v_delivery_scope text;
  v_items jsonb;
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode='42501';
  end if;
  v_reseller_id := private.current_final_reseller_id();
  if v_reseller_id is null then
    raise exception 'active reseller account is not linked' using errcode='42501';
  end if;
  select jsonb_build_object('id',r.id,'display_name',r.display_name)
    into v_reseller from reseller_business.resellers r where r.id=v_reseller_id;
  select coalesce(p.pricing_configured,false),coalesce(p.delivery_configured,false),p.delivery_charge_scope
    into v_pricing_configured,v_delivery_configured,v_delivery_scope
  from reseller_business.policy_settings p where p.id=true;
  if not coalesce(v_pricing_configured,false) or not coalesce(v_delivery_configured,false) then
    raise exception 'reseller catalogue pricing or delivery policy is not configured';
  end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'id',p.id,
    'title',p.title,
    'brand',p.brand,
    'category',p.category,
    'description',p.description,
    'image_url',p.image_url,
    'source_sector',p.source_sector,
    'source_product_id',p.source_product_id,
    'source_supplier_id',p.source_supplier_id,
    'source_base_price',p.source_base_price,
    'markup_percent',a.markup_percent,
    'customer_price',a.customer_price,
    'delivery_charge',a.delivery_charge,
    'updated_at',p.updated_at
  ) order by p.title),'[]'::jsonb)
  into v_items
  from reseller_business.reseller_catalogue_access a
  join reseller_business.catalogue_products p on p.id=a.catalogue_product_id
  where a.reseller_id=v_reseller_id and a.eligible=true and p.published=true
    and a.customer_price is not null and a.delivery_charge is not null;
  return jsonb_build_object('reseller',v_reseller,'delivery_charge_scope',v_delivery_scope,'items',v_items);
end
$$;
revoke all on function private.reseller_get_my_catalogue_impl() from public,anon,authenticated;
revoke all on function public.reseller_get_my_catalogue() from public,anon;
grant execute on function public.reseller_get_my_catalogue() to authenticated;
