-- Public Reseller projections expose customer price and reseller margin only.
-- Source base/supplier cost and source-owner identifiers remain Admin-only.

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
    'markup_percent',a.markup_percent,
    'customer_price',a.customer_price,
    'reseller_margin_amount',round(a.customer_price-p.source_base_price,2),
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

create or replace function private.reseller_get_my_orders_impl(p_limit integer default 50,p_offset integer default 0)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_reseller_id uuid;
  v_limit integer := greatest(1,least(coalesce(p_limit,50),100));
  v_offset integer := greatest(coalesce(p_offset,0),0);
  v_items jsonb;
  v_total bigint;
begin
  if auth.uid() is null then raise exception 'authentication required' using errcode='42501'; end if;
  v_reseller_id := private.current_final_reseller_id();
  if v_reseller_id is null then raise exception 'active reseller account is not linked' using errcode='42501'; end if;
  select count(*) into v_total from reseller_business.orders o where o.reseller_id=v_reseller_id;
  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc),'[]'::jsonb) into v_items
  from (
    select o.id,o.submitted_via,o.customer_name,o.customer_phone,o.delivery_address,
      o.customer_note,o.product_subtotal,o.delivery_charge_scope_snapshot,o.status,
      o.submitted_at,o.created_at,
      coalesce((select jsonb_agg(jsonb_build_object(
        'id',i.id,'catalogue_product_id',i.catalogue_product_id,
        'product_title',i.product_title_snapshot,'quantity',i.quantity,
        'reseller_margin_amount_snapshot',round(i.customer_price_snapshot-i.source_base_price_snapshot,2),
        'customer_price_snapshot',i.customer_price_snapshot,
        'delivery_charge_snapshot',i.delivery_charge_snapshot,
        'product_subtotal_snapshot',i.product_subtotal_snapshot
      ) order by i.created_at,i.id) from reseller_business.order_items i where i.order_id=o.id),'[]'::jsonb) as items
    from reseller_business.orders o
    where o.reseller_id=v_reseller_id
    order by o.created_at desc,o.id desc
    limit v_limit offset v_offset
  ) q;
  return jsonb_build_object('items',v_items,'total_count',v_total,'limit',v_limit,'offset',v_offset);
end
$$;

revoke all on function private.reseller_get_my_catalogue_impl() from public,anon,authenticated;
revoke all on function private.reseller_get_my_orders_impl(integer,integer) from public,anon,authenticated;
revoke all on function public.reseller_get_my_catalogue() from public,anon;
revoke all on function public.reseller_get_my_orders(integer,integer) from public,anon;
grant execute on function public.reseller_get_my_catalogue() to authenticated;
grant execute on function public.reseller_get_my_orders(integer,integer) to authenticated;
