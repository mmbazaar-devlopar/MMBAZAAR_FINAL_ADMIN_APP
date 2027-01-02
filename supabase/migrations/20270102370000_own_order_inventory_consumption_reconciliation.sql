-- Own-only read model across order reservations, immutable reservation events,
-- aggregate inventory adjustments and immutable bin-release evidence.
create or replace function private.admin_get_own_order_inventory_consumption_reconciliation(
  p_limit integer default 200, p_offset integer default 0
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_pairs integer; v_affected integer; v_reserved bigint; v_events bigint;
  v_adjustments bigint; v_bin_releases bigint; v_unmatched bigint; v_over bigint;
  v_adjustment_mismatches integer; v_bin_mismatches integer; v_rows jsonb;
begin
  if not private.can_manage_orders() or not private.can_manage_products() then
    raise exception 'Order and product management permissions required' using errcode='42501';
  end if;
  if p_limit is null or p_limit not between 1 and 500 or p_offset is null or p_offset<0 then
    raise exception 'Invalid order inventory reconciliation page' using errcode='22023';
  end if;
  with reservations as (
    select r.order_id,r.product_id,count(distinct r.order_item_id)::integer order_item_count,
      sum(r.quantity)::bigint reservation_quantity
    from own_business.order_stock_reservations r where r.status='consumed'
    group by r.order_id,r.product_id
  ), reservation_events as (
    select e.order_id,r.product_id,sum(e.quantity)::bigint reservation_event_quantity
    from own_business.order_stock_reservation_events e
    join own_business.order_stock_reservations r on r.id=e.reservation_id
    where e.event_type='consumed' and r.status='consumed' group by e.order_id,r.product_id
  ), adjustments as (
    select o.id order_id,a.product_id,sum((-a.quantity_delta)::bigint)::bigint adjustment_quantity
    from own_business.inventory_adjustments a
    join own_business.orders o on a.reason='Own order stock consumed: '||o.id
    where a.quantity_delta<0 group by o.id,a.product_id
  ), bin_releases as (
    select e.source_order_id order_id,e.product_id,sum(e.quantity)::bigint bin_release_quantity
    from private.own_warehouse_bin_stock_events e
    where e.source_order_id is not null and e.event_type='release'
    group by e.source_order_id,e.product_id
  ), keys as (
    select order_id,product_id from reservations union
    select order_id,product_id from reservation_events union
    select order_id,product_id from adjustments union
    select order_id,product_id from bin_releases
  ), joined as (
    select k.order_id,k.product_id,p.title product_title,
      coalesce(r.order_item_count,0)::integer order_item_count,
      coalesce(r.reservation_quantity,0)::bigint reservation_quantity,
      coalesce(e.reservation_event_quantity,0)::bigint reservation_event_quantity,
      coalesce(a.adjustment_quantity,0)::bigint adjustment_quantity,
      coalesce(b.bin_release_quantity,0)::bigint bin_release_quantity
    from keys k left join reservations r using(order_id,product_id)
    left join reservation_events e using(order_id,product_id)
    left join adjustments a using(order_id,product_id)
    left join bin_releases b using(order_id,product_id)
    left join own_business.products p on p.id=k.product_id and p.supplier_id='own'
  ), classified as (
    select *,greatest(reservation_quantity-bin_release_quantity,0)::bigint unmatched_reservation_quantity,
      greatest(bin_release_quantity-reservation_quantity,0)::bigint over_consumed_quantity,
      reservation_event_quantity-reservation_quantity reservation_event_difference,
      adjustment_quantity-reservation_quantity adjustment_difference,
      bin_release_quantity-reservation_quantity bin_difference
    from joined
  )
  select count(*)::integer,
    count(*) filter(where unmatched_reservation_quantity<>0 or over_consumed_quantity<>0
      or reservation_event_difference<>0 or adjustment_difference<>0 or bin_difference<>0)::integer,
    coalesce(sum(reservation_quantity),0)::bigint,coalesce(sum(reservation_event_quantity),0)::bigint,
    coalesce(sum(adjustment_quantity),0)::bigint,coalesce(sum(bin_release_quantity),0)::bigint,
    coalesce(sum(unmatched_reservation_quantity),0)::bigint,coalesce(sum(over_consumed_quantity),0)::bigint,
    count(*) filter(where adjustment_difference<>0)::integer,
    count(*) filter(where bin_difference<>0)::integer
  into v_pairs,v_affected,v_reserved,v_events,v_adjustments,v_bin_releases,v_unmatched,v_over,
    v_adjustment_mismatches,v_bin_mismatches from classified;

  with reservations as (
    select r.order_id,r.product_id,count(distinct r.order_item_id)::integer order_item_count,
      sum(r.quantity)::bigint reservation_quantity
    from own_business.order_stock_reservations r where r.status='consumed'
    group by r.order_id,r.product_id
  ), reservation_events as (
    select e.order_id,r.product_id,sum(e.quantity)::bigint reservation_event_quantity
    from own_business.order_stock_reservation_events e
    join own_business.order_stock_reservations r on r.id=e.reservation_id
    where e.event_type='consumed' and r.status='consumed' group by e.order_id,r.product_id
  ), adjustments as (
    select o.id order_id,a.product_id,sum((-a.quantity_delta)::bigint)::bigint adjustment_quantity
    from own_business.inventory_adjustments a
    join own_business.orders o on a.reason='Own order stock consumed: '||o.id
    where a.quantity_delta<0 group by o.id,a.product_id
  ), bin_releases as (
    select e.source_order_id order_id,e.product_id,sum(e.quantity)::bigint bin_release_quantity
    from private.own_warehouse_bin_stock_events e
    where e.source_order_id is not null and e.event_type='release'
    group by e.source_order_id,e.product_id
  ), keys as (
    select order_id,product_id from reservations union
    select order_id,product_id from reservation_events union
    select order_id,product_id from adjustments union
    select order_id,product_id from bin_releases
  ), joined as (
    select k.order_id,k.product_id,p.title product_title,
      coalesce(r.order_item_count,0)::integer order_item_count,
      coalesce(r.reservation_quantity,0)::bigint reservation_quantity,
      coalesce(e.reservation_event_quantity,0)::bigint reservation_event_quantity,
      coalesce(a.adjustment_quantity,0)::bigint adjustment_quantity,
      coalesce(b.bin_release_quantity,0)::bigint bin_release_quantity
    from keys k left join reservations r using(order_id,product_id)
    left join reservation_events e using(order_id,product_id)
    left join adjustments a using(order_id,product_id)
    left join bin_releases b using(order_id,product_id)
    left join own_business.products p on p.id=k.product_id and p.supplier_id='own'
  ), classified as (
    select *,greatest(reservation_quantity-bin_release_quantity,0)::bigint unmatched_reservation_quantity,
      greatest(bin_release_quantity-reservation_quantity,0)::bigint over_consumed_quantity,
      reservation_event_quantity-reservation_quantity reservation_event_difference,
      adjustment_quantity-reservation_quantity adjustment_difference,
      bin_release_quantity-reservation_quantity bin_difference
    from joined
  )
  select coalesce(jsonb_agg(jsonb_build_object(
    'order_id',q.order_id,'product_id',q.product_id,
    'product_title',coalesce(q.product_title,'Unknown Own product'),'order_item_count',q.order_item_count,
    'reservation_quantity',q.reservation_quantity,'reservation_event_quantity',q.reservation_event_quantity,
    'adjustment_quantity',q.adjustment_quantity,'bin_release_quantity',q.bin_release_quantity,
    'unmatched_reservation_quantity',q.unmatched_reservation_quantity,
    'over_consumed_quantity',q.over_consumed_quantity,'reservation_event_difference',q.reservation_event_difference,
    'adjustment_difference',q.adjustment_difference,'bin_difference',q.bin_difference
  ) order by case when q.unmatched_reservation_quantity<>0 or q.over_consumed_quantity<>0
      or q.reservation_event_difference<>0 or q.adjustment_difference<>0 or q.bin_difference<>0 then 0 else 1 end,
      q.order_id,q.product_title,q.product_id),'[]'::jsonb)
  into v_rows from (
    select * from classified
    order by case when unmatched_reservation_quantity<>0 or over_consumed_quantity<>0
      or reservation_event_difference<>0 or adjustment_difference<>0 or bin_difference<>0 then 0 else 1 end,
      order_id,product_title,product_id limit p_limit offset p_offset
  ) q;
  return jsonb_build_object(
    'order_product_pair_count',v_pairs,'affected_pair_count',v_affected,
    'reservation_quantity',v_reserved,'reservation_event_quantity',v_events,
    'adjustment_quantity',v_adjustments,'bin_release_quantity',v_bin_releases,
    'unmatched_reservation_quantity',v_unmatched,'over_consumed_quantity',v_over,
    'adjustment_mismatch_count',v_adjustment_mismatches,'bin_mismatch_count',v_bin_mismatches,
    'rows',v_rows,'limit',p_limit,'offset',p_offset,'has_more',p_offset+p_limit<v_pairs
  );
end $$;
revoke all on function private.admin_get_own_order_inventory_consumption_reconciliation(integer,integer)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_order_inventory_consumption_reconciliation(integer,integer)
  to authenticated;
create or replace function public.admin_get_own_order_inventory_consumption_reconciliation(
  p_limit integer default 200,p_offset integer default 0
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_order_inventory_consumption_reconciliation($1,$2) $$;
revoke all on function public.admin_get_own_order_inventory_consumption_reconciliation(integer,integer)
  from public,anon;
grant execute on function public.admin_get_own_order_inventory_consumption_reconciliation(integer,integer)
  to authenticated;
comment on function public.admin_get_own_order_inventory_consumption_reconciliation(integer,integer) is
'Read-only Own Business reconciliation of consumed order reservations, reservation events, aggregate stock adjustments and bin release events. Preserves order/product identity and never mutates stock or ledger records.';
