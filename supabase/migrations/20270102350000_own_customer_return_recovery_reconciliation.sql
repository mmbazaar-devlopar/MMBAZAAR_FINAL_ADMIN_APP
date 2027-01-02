-- Read-only Own customer-return QC-to-recovery-to-bin reconciliation.
create or replace function private.admin_get_own_return_stock_recovery_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb; v_products integer; v_accepted bigint; v_recovered bigint;
 v_pending bigint; v_unassigned bigint; v_over_recovered bigint; v_assignment_overage bigint;
begin
 if not private.can_manage_products() or not private.can_manage_orders() then
  raise exception 'Order and product management permissions required' using errcode='42501';
 end if;
 if p_limit is null or p_limit not between 1 and 500 or p_offset is null or p_offset<0 then
  raise exception 'Invalid return recovery reconciliation page' using errcode='22023';
 end if;
 with accepted as (
  select l.product_id,sum(qc.accepted_quantity)::bigint accepted_quantity,
   count(distinct qc.id)::integer accepted_qc_lines
  from own_business.customer_returns r
  join own_business.customer_return_items ri on ri.return_id=r.id
  join own_business.customer_return_qc qc on qc.return_item_id=ri.id
  join own_business.order_stock_consumption_links l
   on l.order_item_id=ri.order_item_id and l.order_id=r.order_id
  where qc.accepted_quantity>0
  group by l.product_id
 ), recovered as (
  select l.product_id,sum(ri.accepted_quantity)::bigint recovered_quantity,
   sum(greatest(ri.accepted_quantity-coalesce(a.assigned_quantity,0),0))::bigint unassigned_quantity,
   sum(greatest(coalesce(a.assigned_quantity,0)-ri.accepted_quantity,0))::bigint assignment_overage
  from own_business.order_stock_recovery_receipts rr
  join own_business.order_stock_recovery_items ri on ri.receipt_id=rr.id
  join own_business.order_stock_consumption_links l on l.id=ri.consumption_link_id
  left join lateral (
   select coalesce(sum(x.quantity),0)::integer assigned_quantity
   from own_business.order_stock_recovery_bin_assignments x where x.recovery_item_id=ri.id
  ) a on true
  where rr.source='customer_return' and ri.accepted_quantity>0
  group by l.product_id
 ), classified as (
  select p.id product_id,p.title product_title,
   coalesce(a.accepted_quantity,0)::bigint accepted_quantity,
   coalesce(r.recovered_quantity,0)::bigint recovered_quantity,
   greatest(coalesce(a.accepted_quantity,0)-coalesce(r.recovered_quantity,0),0)::bigint pending_quantity,
   coalesce(r.unassigned_quantity,0)::bigint unassigned_quantity,
   greatest(coalesce(r.recovered_quantity,0)-coalesce(a.accepted_quantity,0),0)::bigint over_recovered_quantity,
   coalesce(r.assignment_overage,0)::bigint assignment_overage
  from own_business.products p
  join (select product_id from accepted union select product_id from recovered) touched
   on touched.product_id=p.id
  left join accepted a on a.product_id=p.id
  left join recovered r on r.product_id=p.id
 )
 select count(*)::integer,coalesce(sum(accepted_quantity),0),coalesce(sum(recovered_quantity),0),
  coalesce(sum(pending_quantity),0),coalesce(sum(unassigned_quantity),0),
  coalesce(sum(over_recovered_quantity),0),coalesce(sum(assignment_overage),0)
 into v_products,v_accepted,v_recovered,v_pending,v_unassigned,v_over_recovered,v_assignment_overage
 from classified;

 with accepted as (
  select l.product_id,sum(qc.accepted_quantity)::bigint accepted_quantity
  from own_business.customer_returns r
  join own_business.customer_return_items ri on ri.return_id=r.id
  join own_business.customer_return_qc qc on qc.return_item_id=ri.id
  join own_business.order_stock_consumption_links l on l.order_item_id=ri.order_item_id and l.order_id=r.order_id
  where qc.accepted_quantity>0 group by l.product_id
 ), recovered as (
  select l.product_id,sum(ri.accepted_quantity)::bigint recovered_quantity,
   sum(greatest(ri.accepted_quantity-coalesce(a.assigned_quantity,0),0))::bigint unassigned_quantity,
   sum(greatest(coalesce(a.assigned_quantity,0)-ri.accepted_quantity,0))::bigint assignment_overage
  from own_business.order_stock_recovery_receipts rr
  join own_business.order_stock_recovery_items ri on ri.receipt_id=rr.id
  join own_business.order_stock_consumption_links l on l.id=ri.consumption_link_id
  left join lateral (select coalesce(sum(x.quantity),0)::integer assigned_quantity
   from own_business.order_stock_recovery_bin_assignments x where x.recovery_item_id=ri.id) a on true
  where rr.source='customer_return' and ri.accepted_quantity>0 group by l.product_id
 ), classified as (
  select p.id product_id,p.title product_title,coalesce(a.accepted_quantity,0)::bigint accepted_quantity,
   coalesce(r.recovered_quantity,0)::bigint recovered_quantity,
   greatest(coalesce(a.accepted_quantity,0)-coalesce(r.recovered_quantity,0),0)::bigint pending_quantity,
   coalesce(r.unassigned_quantity,0)::bigint unassigned_quantity,
   greatest(coalesce(r.recovered_quantity,0)-coalesce(a.accepted_quantity,0),0)::bigint over_recovered_quantity,
   coalesce(r.assignment_overage,0)::bigint assignment_overage
  from own_business.products p
  join (select product_id from accepted union select product_id from recovered) touched on touched.product_id=p.id
  left join accepted a on a.product_id=p.id left join recovered r on r.product_id=p.id
 )
 select coalesce(jsonb_agg(jsonb_build_object(
  'product_id',q.product_id,'product_title',q.product_title,'accepted_quantity',q.accepted_quantity,
  'recovered_quantity',q.recovered_quantity,'pending_quantity',q.pending_quantity,
  'unassigned_quantity',q.unassigned_quantity,'over_recovered_quantity',q.over_recovered_quantity,
  'assignment_overage',q.assignment_overage
 ) order by case when q.over_recovered_quantity>0 or q.assignment_overage>0 then 0
  when q.unassigned_quantity>0 then 1 when q.pending_quantity>0 then 2 else 3 end,
  lower(q.product_title),q.product_id),'[]'::jsonb) into v_rows
 from (select * from classified order by case when over_recovered_quantity>0 or assignment_overage>0 then 0
  when unassigned_quantity>0 then 1 when pending_quantity>0 then 2 else 3 end,
  lower(product_title),product_id limit p_limit offset p_offset) q;
 return jsonb_build_object('product_count',v_products,'accepted_quantity',v_accepted,
  'recovered_quantity',v_recovered,'pending_quantity',v_pending,'unassigned_quantity',v_unassigned,
  'over_recovered_quantity',v_over_recovered,'assignment_overage',v_assignment_overage,
  'rows',v_rows,'limit',p_limit,'offset',p_offset,'has_more',p_offset+p_limit<v_products);
end $$;
revoke all on function private.admin_get_own_return_stock_recovery_reconciliation(integer,integer) from public,anon,authenticated;
grant execute on function private.admin_get_own_return_stock_recovery_reconciliation(integer,integer) to authenticated;
create or replace function public.admin_get_own_return_stock_recovery_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_return_stock_recovery_reconciliation($1,$2) $$;
revoke all on function public.admin_get_own_return_stock_recovery_reconciliation(integer,integer) from public,anon;
grant execute on function public.admin_get_own_return_stock_recovery_reconciliation(integer,integer) to authenticated;
