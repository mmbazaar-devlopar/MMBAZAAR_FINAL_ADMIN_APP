-- Read-only Own inventory cost-baseline coverage; deliberately excludes valuation and COGS totals.
create or replace function private.admin_get_own_inventory_cost_baseline_coverage(
 p_limit integer default 200,p_offset integer default 0
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb; v_total integer; v_covered integer; v_missing integer; v_mismatch integer;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_limit is null or p_limit not between 1 and 500 or p_offset is null or p_offset<0 then
  raise exception 'Invalid cost baseline coverage page' using errcode='22023';
 end if;
 with coverage as (
  select p.id as product_id,p.title as product_title,coalesce(p.stock,0)::bigint as current_stock,
   b.id as baseline_id,b.quantity_snapshot,b.valuation_date,
   case when b.id is null then 'missing_approved_baseline'
        when b.quantity_snapshot<>coalesce(p.stock,0)::bigint then 'quantity_mismatch'
        else 'covered' end as coverage_status
  from own_business.products p
  left join own_business.inventory_cost_baselines b on b.product_id=p.id and b.status='approved'
  where p.supplier_id='own'
 )
 select count(*)::integer,
  count(*) filter(where coverage_status='covered')::integer,
  count(*) filter(where coverage_status='missing_approved_baseline')::integer,
  count(*) filter(where coverage_status='quantity_mismatch')::integer
 into v_total,v_covered,v_missing,v_mismatch from coverage;
 with coverage as (
  select p.id as product_id,p.title as product_title,coalesce(p.stock,0)::bigint as current_stock,
   b.id as baseline_id,b.quantity_snapshot,b.valuation_date,
   case when b.id is null then 'missing_approved_baseline'
        when b.quantity_snapshot<>coalesce(p.stock,0)::bigint then 'quantity_mismatch'
        else 'covered' end as coverage_status
  from own_business.products p
  left join own_business.inventory_cost_baselines b on b.product_id=p.id and b.status='approved'
  where p.supplier_id='own'
 )
 select coalesce(jsonb_agg(jsonb_build_object(
  'product_id',q.product_id,'product_title',q.product_title,'current_stock',q.current_stock,
  'baseline_id',q.baseline_id,'baseline_quantity',q.quantity_snapshot,
  'valuation_date',q.valuation_date,'coverage_status',q.coverage_status
 ) order by case q.coverage_status when 'missing_approved_baseline' then 0 when 'quantity_mismatch' then 1 else 2 end,
 lower(q.product_title),q.product_id),'[]'::jsonb)
 into v_rows
 from (select * from coverage order by case coverage_status when 'missing_approved_baseline' then 0
  when 'quantity_mismatch' then 1 else 2 end,lower(product_title),product_id limit p_limit offset p_offset) q;
 return jsonb_build_object('product_count',v_total,'covered_count',v_covered,
  'missing_baseline_count',v_missing,'quantity_mismatch_count',v_mismatch,
  'rows',v_rows,'limit',p_limit,'offset',p_offset,'has_more',p_offset+p_limit<v_total);
end $$;
revoke all on function private.admin_get_own_inventory_cost_baseline_coverage(integer,integer) from public,anon,authenticated;
grant execute on function private.admin_get_own_inventory_cost_baseline_coverage(integer,integer) to authenticated;
create or replace function public.admin_get_own_inventory_cost_baseline_coverage(p_limit integer default 200,p_offset integer default 0)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_inventory_cost_baseline_coverage($1,$2) $$;
revoke all on function public.admin_get_own_inventory_cost_baseline_coverage(integer,integer) from public,anon;
grant execute on function public.admin_get_own_inventory_cost_baseline_coverage(integer,integer) to authenticated;
