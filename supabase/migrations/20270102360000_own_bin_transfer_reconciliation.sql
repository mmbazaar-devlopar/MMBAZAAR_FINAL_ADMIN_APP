-- Read-only Own bin transfer ledger and allocation-total reconciliation.
create or replace function private.admin_get_own_bin_transfer_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb; v_products integer; v_events bigint; v_units bigint;
 v_bad_events bigint; v_balance_mismatch integer; v_difference bigint;
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
 if p_limit is null or p_limit not between 1 and 500 or p_offset is null or p_offset<0 then
  raise exception 'Invalid bin transfer reconciliation page' using errcode='22023';
 end if;
 with transfer_audit as (
  select e.product_id,count(*)::bigint transfer_count,sum(e.quantity)::bigint transferred_units,
   count(*) filter(where e.allocated_total_before<>e.allocated_total_after
    or e.from_bin_balance_after<>e.from_bin_balance_before-e.quantity
    or e.to_bin_balance_after<>e.to_bin_balance_before+e.quantity)::bigint inconsistent_event_count
  from private.own_warehouse_bin_stock_events e where e.event_type='transfer'
  group by e.product_id
 ), balances as (
  select p.id product_id,p.title product_title,
   coalesce(a.allocated_total,0)::bigint allocation_ledger_total,
   coalesce(b.bin_balance_total,0)::bigint bin_balance_total,
   coalesce(t.transfer_count,0)::bigint transfer_count,
   coalesce(t.transferred_units,0)::bigint transferred_units,
   coalesce(t.inconsistent_event_count,0)::bigint inconsistent_event_count
  from own_business.products p
  left join lateral (select private.own_bin_stock_allocated_total(p.id)::bigint allocated_total) a on true
  left join lateral (
   select coalesce(sum(private.own_bin_stock_balance(l.id,p.id)),0)::bigint bin_balance_total
   from own_business.warehouse_locations l where l.location_type='bin'
  ) b on true
  left join transfer_audit t on t.product_id=p.id
  where p.supplier_id='own'
 ), classified as (
  select *,bin_balance_total-allocation_ledger_total as balance_difference
  from balances
 )
 select count(*)::integer,coalesce(sum(transfer_count),0),coalesce(sum(transferred_units),0),
  coalesce(sum(inconsistent_event_count),0),
  count(*) filter(where balance_difference<>0)::integer,
  coalesce(sum(abs(balance_difference)),0)
 into v_products,v_events,v_units,v_bad_events,v_balance_mismatch,v_difference
 from classified;
 with transfer_audit as (
  select e.product_id,count(*)::bigint transfer_count,sum(e.quantity)::bigint transferred_units,
   count(*) filter(where e.allocated_total_before<>e.allocated_total_after
    or e.from_bin_balance_after<>e.from_bin_balance_before-e.quantity
    or e.to_bin_balance_after<>e.to_bin_balance_before+e.quantity)::bigint inconsistent_event_count
  from private.own_warehouse_bin_stock_events e where e.event_type='transfer' group by e.product_id
 ), balances as (
  select p.id product_id,p.title product_title,
   coalesce(a.allocated_total,0)::bigint allocation_ledger_total,
   coalesce(b.bin_balance_total,0)::bigint bin_balance_total,
   coalesce(t.transfer_count,0)::bigint transfer_count,
   coalesce(t.transferred_units,0)::bigint transferred_units,
   coalesce(t.inconsistent_event_count,0)::bigint inconsistent_event_count
  from own_business.products p
  left join lateral (select private.own_bin_stock_allocated_total(p.id)::bigint allocated_total) a on true
  left join lateral (select coalesce(sum(private.own_bin_stock_balance(l.id,p.id)),0)::bigint bin_balance_total
   from own_business.warehouse_locations l where l.location_type='bin') b on true
  left join transfer_audit t on t.product_id=p.id where p.supplier_id='own'
 ), classified as (
  select *,bin_balance_total-allocation_ledger_total as balance_difference from balances
 )
 select coalesce(jsonb_agg(jsonb_build_object(
  'product_id',q.product_id,'product_title',q.product_title,'transfer_count',q.transfer_count,
  'transferred_units',q.transferred_units,'inconsistent_event_count',q.inconsistent_event_count,
  'allocation_ledger_total',q.allocation_ledger_total,'bin_balance_total',q.bin_balance_total,
  'balance_difference',q.balance_difference
 ) order by case when q.inconsistent_event_count>0 or q.balance_difference<>0 then 0 else 1 end,
  q.product_title,q.product_id),'[]'::jsonb) into v_rows
 from (select * from classified order by case when inconsistent_event_count>0 or balance_difference<>0 then 0 else 1 end,
  product_title,product_id limit p_limit offset p_offset) q;
 return jsonb_build_object('product_count',v_products,'transfer_event_count',v_events,
  'transferred_units',v_units,'inconsistent_transfer_event_count',v_bad_events,
  'bin_balance_mismatch_count',v_balance_mismatch,'bin_balance_difference_units',v_difference,
  'rows',v_rows,'limit',p_limit,'offset',p_offset,'has_more',p_offset+p_limit<v_products);
end $$;
revoke all on function private.admin_get_own_bin_transfer_reconciliation(integer,integer) from public,anon,authenticated;
grant execute on function private.admin_get_own_bin_transfer_reconciliation(integer,integer) to authenticated;
create or replace function public.admin_get_own_bin_transfer_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_bin_transfer_reconciliation($1,$2) $$;
revoke all on function public.admin_get_own_bin_transfer_reconciliation(integer,integer) from public,anon;
grant execute on function public.admin_get_own_bin_transfer_reconciliation(integer,integer) to authenticated;
