-- Read-only Own order reservation -> consumption -> adjustment -> bin-release reconciliation.
create or replace function private.admin_get_own_order_stock_consumption_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb; v_total integer; v_reservation bigint; v_linked bigint;
 v_adjusted bigint; v_bin_released bigint; v_reservation_gap bigint; v_adjustment_gap bigint; v_bin_gap bigint;
begin
 if not private.can_manage_products() or not private.can_manage_orders() then
  raise exception 'Order and product management permissions required' using errcode='42501';
 end if;
 if p_limit is null or p_limit not between 1 and 500 or p_offset is null or p_offset<0 then
  raise exception 'Invalid order stock reconciliation page' using errcode='22023';
 end if;
 with keys as (
  select r.order_id,r.product_id from own_business.order_stock_reservations r where r.status='consumed'
  union select l.order_id,l.product_id from own_business.order_stock_consumption_links l
  union select e.source_order_id,e.product_id from private.own_warehouse_bin_stock_events e
   where e.event_type='release' and e.source_order_id is not null
 ), reservations as (
  select order_id,product_id,sum(quantity)::bigint consumed_quantity
  from own_business.order_stock_reservations where status='consumed' group by order_id,product_id
 ), links as (
  select order_id,product_id,sum(consumed_quantity)::bigint linked_quantity,
   count(*)::integer consumption_link_count,
   array_agg(distinct inventory_adjustment_id) adjustment_ids
  from own_business.order_stock_consumption_links group by order_id,product_id
 ), adjustment_refs as (
  select distinct l.order_id,l.product_id,l.inventory_adjustment_id
  from own_business.order_stock_consumption_links l
 ), adjustments as (
  select ar.order_id,ar.product_id,sum(greatest(-ia.quantity_delta,0))::bigint adjustment_quantity,
   count(*)::integer adjustment_count
  from adjustment_refs ar join own_business.inventory_adjustments ia on ia.id=ar.inventory_adjustment_id
  group by ar.order_id,ar.product_id
 ), bin_releases as (
  select source_order_id order_id,product_id,sum(quantity)::bigint bin_release_quantity,
   count(*)::integer bin_release_event_count
  from private.own_warehouse_bin_stock_events
  where event_type='release' and source_order_id is not null group by source_order_id,product_id
 ), classified as (
  select k.order_id,k.product_id,p.title product_title,
   coalesce(r.consumed_quantity,0)::bigint consumed_quantity,
   coalesce(l.linked_quantity,0)::bigint linked_quantity,
   coalesce(a.adjustment_quantity,0)::bigint adjustment_quantity,
   coalesce(b.bin_release_quantity,0)::bigint bin_release_quantity,
   coalesce(l.consumption_link_count,0)::integer consumption_link_count,
   coalesce(a.adjustment_count,0)::integer adjustment_count,
   coalesce(b.bin_release_event_count,0)::integer bin_release_event_count,
   (coalesce(r.consumed_quantity,0)<>coalesce(l.linked_quantity,0)) reservation_link_mismatch,
   (coalesce(l.linked_quantity,0)<>coalesce(a.adjustment_quantity,0)) adjustment_link_mismatch,
   (coalesce(r.consumed_quantity,0)<>coalesce(b.bin_release_quantity,0)) bin_release_mismatch
  from keys k join own_business.products p on p.id=k.product_id
  left join reservations r on r.order_id=k.order_id and r.product_id=k.product_id
  left join links l on l.order_id=k.order_id and l.product_id=k.product_id
  left join adjustments a on a.order_id=k.order_id and a.product_id=k.product_id
  left join bin_releases b on b.order_id=k.order_id and b.product_id=k.product_id
  where p.supplier_id='own'
 )
 select count(*) filter(where reservation_link_mismatch or adjustment_link_mismatch or bin_release_mismatch)::integer,
  coalesce(sum(consumed_quantity),0),coalesce(sum(linked_quantity),0),
  coalesce(sum(adjustment_quantity),0),coalesce(sum(bin_release_quantity),0),
  coalesce(sum(abs(consumed_quantity-linked_quantity)),0),
  coalesce(sum(abs(linked_quantity-adjustment_quantity)),0),
  coalesce(sum(abs(consumed_quantity-bin_release_quantity)),0)
 into v_total,v_reservation,v_linked,v_adjusted,v_bin_released,v_reservation_gap,v_adjustment_gap,v_bin_gap
 from classified;
 with keys as (
  select r.order_id,r.product_id from own_business.order_stock_reservations r where r.status='consumed'
  union select l.order_id,l.product_id from own_business.order_stock_consumption_links l
  union select e.source_order_id,e.product_id from private.own_warehouse_bin_stock_events e
   where e.event_type='release' and e.source_order_id is not null
 ), reservations as (
  select order_id,product_id,sum(quantity)::bigint consumed_quantity
  from own_business.order_stock_reservations where status='consumed' group by order_id,product_id
 ), links as (
  select order_id,product_id,sum(consumed_quantity)::bigint linked_quantity,count(*)::integer consumption_link_count
  from own_business.order_stock_consumption_links group by order_id,product_id
 ), adjustment_refs as (
  select distinct l.order_id,l.product_id,l.inventory_adjustment_id from own_business.order_stock_consumption_links l
 ), adjustments as (
  select ar.order_id,ar.product_id,sum(greatest(-ia.quantity_delta,0))::bigint adjustment_quantity,
   count(*)::integer adjustment_count from adjustment_refs ar
  join own_business.inventory_adjustments ia on ia.id=ar.inventory_adjustment_id group by ar.order_id,ar.product_id
 ), bin_releases as (
  select source_order_id order_id,product_id,sum(quantity)::bigint bin_release_quantity,count(*)::integer bin_release_event_count
  from private.own_warehouse_bin_stock_events where event_type='release' and source_order_id is not null
  group by source_order_id,product_id
 ), classified as (
  select k.order_id,k.product_id,p.title product_title,
   coalesce(r.consumed_quantity,0)::bigint consumed_quantity,coalesce(l.linked_quantity,0)::bigint linked_quantity,
   coalesce(a.adjustment_quantity,0)::bigint adjustment_quantity,coalesce(b.bin_release_quantity,0)::bigint bin_release_quantity,
   coalesce(l.consumption_link_count,0)::integer consumption_link_count,
   coalesce(a.adjustment_count,0)::integer adjustment_count,coalesce(b.bin_release_event_count,0)::integer bin_release_event_count,
   (coalesce(r.consumed_quantity,0)<>coalesce(l.linked_quantity,0)) reservation_link_mismatch,
   (coalesce(l.linked_quantity,0)<>coalesce(a.adjustment_quantity,0)) adjustment_link_mismatch,
   (coalesce(r.consumed_quantity,0)<>coalesce(b.bin_release_quantity,0)) bin_release_mismatch
  from keys k join own_business.products p on p.id=k.product_id
  left join reservations r on r.order_id=k.order_id and r.product_id=k.product_id
  left join links l on l.order_id=k.order_id and l.product_id=k.product_id
  left join adjustments a on a.order_id=k.order_id and a.product_id=k.product_id
  left join bin_releases b on b.order_id=k.order_id and b.product_id=k.product_id
  where p.supplier_id='own'
 )
 select coalesce(jsonb_agg(jsonb_build_object(
  'order_id',q.order_id,'product_id',q.product_id,'product_title',q.product_title,
  'consumed_quantity',q.consumed_quantity,'linked_quantity',q.linked_quantity,
  'adjustment_quantity',q.adjustment_quantity,'bin_release_quantity',q.bin_release_quantity,
  'consumption_link_count',q.consumption_link_count,'adjustment_count',q.adjustment_count,
  'bin_release_event_count',q.bin_release_event_count,
  'reservation_link_mismatch',q.reservation_link_mismatch,
  'adjustment_link_mismatch',q.adjustment_link_mismatch,'bin_release_mismatch',q.bin_release_mismatch
 ) order by case when q.reservation_link_mismatch or q.adjustment_link_mismatch or q.bin_release_mismatch then 0 else 1 end,
 q.order_id,q.product_title),'[]'::jsonb) into v_rows
 from (select * from classified where reservation_link_mismatch or adjustment_link_mismatch or bin_release_mismatch
  order by order_id,product_title limit p_limit offset p_offset) q;
 return jsonb_build_object('mismatch_count',v_total,'consumed_quantity',v_reservation,
  'linked_quantity',v_linked,'adjustment_quantity',v_adjusted,'bin_release_quantity',v_bin_released,
  'reservation_link_gap_units',v_reservation_gap,'adjustment_link_gap_units',v_adjustment_gap,
  'bin_release_gap_units',v_bin_gap,'rows',v_rows,'limit',p_limit,'offset',p_offset,
  'has_more',p_offset+p_limit<v_total);
end $$;
revoke all on function private.admin_get_own_order_stock_consumption_reconciliation(integer,integer) from public,anon,authenticated;
grant execute on function private.admin_get_own_order_stock_consumption_reconciliation(integer,integer) to authenticated;
create or replace function public.admin_get_own_order_stock_consumption_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_order_stock_consumption_reconciliation($1,$2) $$;
revoke all on function public.admin_get_own_order_stock_consumption_reconciliation(integer,integer) from public,anon;
grant execute on function public.admin_get_own_order_stock_consumption_reconciliation(integer,integer) to authenticated;
