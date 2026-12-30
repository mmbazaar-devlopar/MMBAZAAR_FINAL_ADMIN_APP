-- Dedicated Own Business order detail projection.
-- Reads canonical order headers, immutable line snapshots and the existing
-- Own-only lifecycle/reservation projections through one permission-gated RPC.

create or replace function private.admin_get_own_order_detail(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_order own_business.orders%rowtype;
  v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;

  select o.* into v_order
  from own_business.orders o
  where o.id = p_order_id;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select jsonb_build_object(
    'order_id', v_order.id,
    'customer_name', v_order.customer_name,
    'phone', v_order.phone,
    'address', v_order.address,
    'notes', v_order.notes,
    'status', v_order.status,
    'payment_method', v_order.payment_method,
    'source', v_order.source,
    'order_source', v_order.order_source,
    'created_at', v_order.created_at,
    'updated_at', v_order.updated_at,
    'subtotal', v_order.subtotal,
    'discount', v_order.discount,
    'tax', v_order.tax,
    'delivery_charge', v_order.delivery_charge,
    'payable_amount', v_order.payable_amount,
    'total_amount', v_order.total_amount,
    'items', coalesce((
      select jsonb_agg(jsonb_build_object(
        'order_item_id', oi.id,
        'item_index', oi.item_index,
        'product_id', oi.product_id,
        'product_title', oi.product_title_snapshot,
        'quantity', oi.quantity_snapshot,
        'unit_price', oi.unit_price_snapshot,
        'line_total', round(oi.unit_price_snapshot * oi.quantity_snapshot, 2),
        'snapshot', oi.item_snapshot
      ) order by oi.item_index)
      from own_business.order_items oi
      where oi.order_id = v_order.id
    ), '[]'::jsonb),
    'lifecycle', private.admin_get_own_order_lifecycle(v_order.id),
    'stock', private.admin_get_own_order_stock_reservations(v_order.id)
  ) into v_result;

  return v_result;
end;
$$;

revoke all on function private.admin_get_own_order_detail(text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_order_detail(text)
to authenticated;

create or replace function public.admin_get_own_order_detail(p_order_id text)
returns jsonb
language sql
stable
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_order_detail(p_order_id) $$;

revoke all on function public.admin_get_own_order_detail(text)
from public, anon;
grant execute on function public.admin_get_own_order_detail(text)
to authenticated;

comment on function public.admin_get_own_order_detail(text) is
'Permission-gated full Own Business order detail with immutable item, lifecycle and reservation snapshots.';
