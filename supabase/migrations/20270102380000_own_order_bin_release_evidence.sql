-- Expose Own order bin-release evidence only to principals who also manage Own products.
-- The existing order reservation RPC remains order-permission gated; bin evidence is separately
-- scoped by the product permission and the exact source order ID.
create or replace function private.admin_get_own_order_stock_reservations(p_order_id text)
returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode='42501';
  end if;
  if nullif(btrim(coalesce(p_order_id,'')),'') is null then
    raise exception 'Order ID is required' using errcode='22023';
  end if;
  if not exists(select 1 from own_business.orders o where o.id=p_order_id) then
    raise exception 'Own Business order not found' using errcode='P0002';
  end if;

  select jsonb_build_object(
    'order_id',p_order_id,
    'reservations',coalesce((
      select jsonb_agg(jsonb_build_object(
        'reservation_id',r.id,'order_item_id',r.order_item_id,'product_id',r.product_id,
        'product_title',p.title,'quantity',r.quantity,
        'status',case when r.status='active' and r.expires_at<=now() then 'expired' else r.status end,
        'expires_at',r.expires_at,'created_at',r.created_at
      ) order by r.created_at desc,r.id)
      from own_business.order_stock_reservations r
      join own_business.products p on p.id=r.product_id
      where r.order_id=p_order_id
    ),'[]'::jsonb),
    'events',coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id',e.id,'reservation_id',e.reservation_id,'event_type',e.event_type,
        'quantity',e.quantity,'actor_id',e.actor_id,'reason',e.reason,'created_at',e.created_at
      ) order by e.created_at desc,e.id desc)
      from own_business.order_stock_reservation_events e where e.order_id=p_order_id
    ),'[]'::jsonb),
    'stock_projection',coalesce((
      select jsonb_agg(jsonb_build_object(
        'product_id',s.product_id,'product_title',s.product_title,'on_hand',s.on_hand,
        'reserved',s.reserved,'available',greatest(s.on_hand-s.reserved,0)
      ) order by s.product_title,s.product_id)
      from (
        select p.id product_id,p.title product_title,coalesce(p.stock,0)::integer on_hand,
          coalesce((select sum(r.quantity)::integer from own_business.order_stock_reservations r
            where r.product_id=p.id and r.status='active' and r.expires_at>now()),0) reserved
        from own_business.order_items oi
        join own_business.products p on p.id=oi.product_id
        where oi.order_id=p_order_id group by p.id,p.title,p.stock
      ) s
    ),'[]'::jsonb),
    'bin_release_events',case when private.can_manage_products() then coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id',e.id,'product_id',e.product_id,'bin_id',e.from_bin_id,
        'quantity',e.quantity,'balance_before',e.from_bin_balance_before,
        'balance_after',e.from_bin_balance_after,'reason',e.reason,'created_at',e.created_at
      ) order by e.created_at desc,e.id desc)
      from private.own_warehouse_bin_stock_events e
      where e.source_order_id=p_order_id and e.event_type='release'
        and exists(select 1 from own_business.products p
          where p.id=e.product_id and p.supplier_id='own')
    ),'[]'::jsonb) else '[]'::jsonb end
  ) into v_result;
  return v_result;
end $$;

revoke all on function private.admin_get_own_order_stock_reservations(text) from public,anon,authenticated;
grant execute on function private.admin_get_own_order_stock_reservations(text) to authenticated;
