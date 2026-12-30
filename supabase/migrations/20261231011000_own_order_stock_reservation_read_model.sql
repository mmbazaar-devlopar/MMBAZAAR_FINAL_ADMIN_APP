-- Read-only Own Business order reservation timeline and stock availability projection.
create or replace function private.admin_get_own_order_stock_reservations(
  p_order_id text
)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;
  if not exists (select 1 from own_business.orders o where o.id = p_order_id) then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select jsonb_build_object(
    'order_id', p_order_id,
    'reservations', coalesce((
      select jsonb_agg(jsonb_build_object(
        'reservation_id', r.id,
        'order_item_id', r.order_item_id,
        'product_id', r.product_id,
        'product_title', p.title,
        'quantity', r.quantity,
        'status', case
          when r.status = 'active' and r.expires_at <= now() then 'expired'
          else r.status
        end,
        'expires_at', r.expires_at,
        'created_at', r.created_at
      ) order by r.created_at desc, r.id)
      from own_business.order_stock_reservations r
      join own_business.products p on p.id = r.product_id
      where r.order_id = p_order_id
    ), '[]'::jsonb),
    'events', coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id', e.id,
        'reservation_id', e.reservation_id,
        'event_type', e.event_type,
        'quantity', e.quantity,
        'actor_id', e.actor_id,
        'reason', e.reason,
        'created_at', e.created_at
      ) order by e.created_at desc, e.id desc)
      from own_business.order_stock_reservation_events e
      where e.order_id = p_order_id
    ), '[]'::jsonb),
    'stock_projection', coalesce((
      select jsonb_agg(jsonb_build_object(
        'product_id', stock_rows.product_id,
        'product_title', stock_rows.product_title,
        'on_hand', stock_rows.on_hand,
        'reserved', stock_rows.reserved,
        'available', greatest(stock_rows.on_hand - stock_rows.reserved, 0)
      ) order by stock_rows.product_title, stock_rows.product_id)
      from (
        select p.id as product_id, p.title as product_title,
               coalesce(p.stock, 0)::integer as on_hand,
               coalesce((
                 select sum(r.quantity)::integer
                 from own_business.order_stock_reservations r
                 where r.product_id = p.id and r.status = 'active'
                   and r.expires_at > now()
               ), 0) as reserved
        from own_business.order_items oi
        join own_business.products p on p.id = oi.product_id
        where oi.order_id = p_order_id
        group by p.id, p.title, p.stock
      ) stock_rows
    ), '[]'::jsonb)
  ) into v_result;

  return v_result;
end;
$$;

revoke all on function private.admin_get_own_order_stock_reservations(text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_order_stock_reservations(text)
to authenticated;

create or replace function public.admin_get_own_order_stock_reservations(
  p_order_id text
)
returns jsonb
language sql
stable
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_order_stock_reservations(p_order_id) $$;

revoke all on function public.admin_get_own_order_stock_reservations(text)
from public, anon;
grant execute on function public.admin_get_own_order_stock_reservations(text)
to authenticated;

comment on function public.admin_get_own_order_stock_reservations(text) is
'Permission-gated Own Business order reservation timeline and available-stock projection.';
