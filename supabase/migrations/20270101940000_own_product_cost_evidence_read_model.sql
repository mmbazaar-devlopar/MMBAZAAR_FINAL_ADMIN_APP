-- Own Business product cost evidence read contract.
-- Purchase averages are evidence only; incomplete opening balances and unallocated landed costs stay unverified.
create or replace function private.admin_get_own_product_cost_evidence(p_product_ids text[])
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_products() then
   raise exception 'Own product cost evidence permission required' using errcode='42501';
 end if;
 if p_product_ids is null or cardinality(p_product_ids) not between 1 and 100
   or cardinality(p_product_ids)<>(select count(distinct ids.product_id) from unnest(p_product_ids) as ids(product_id))
   or exists(select 1 from unnest(p_product_ids) as ids(product_id) where nullif(btrim(ids.product_id),'') is null) then
   raise exception 'One to one hundred unique Own product IDs are required' using errcode='22023';
 end if;

 select jsonb_build_object(
   'items',coalesce(jsonb_agg(jsonb_build_object(
     'product_id',p.id,
     'product_title',p.title,
     'is_active',p.is_active,
     'current_stock',coalesce(p.stock,0),
     'selling_price',p.price,
     'legacy_purchase_price_reference',coalesce(p.purchase_price,0),
     'purchase_count',coalesce(pe.purchase_count,0),
     'purchased_quantity',coalesce(pe.purchased_quantity,0),
     'purchase_cost_total',coalesce(pe.purchase_cost_total,0),
     'ledger_weighted_purchase_unit_cost',pe.ledger_weighted_purchase_unit_cost,
     'grn_linked_purchase_count',coalesce(pe.grn_linked_purchase_count,0),
     'unlinked_purchase_count',coalesce(pe.unlinked_purchase_count,0),
     'adjustment_count',coalesce(a.adjustment_count,0),
     'latest_adjustment_at',a.latest_adjustment_at,
     'opening_balance_verified',false,
     'cost_status','unverified_opening_balance',
     'landed_cost_status','not_available_no_allocated_landed_cost',
     'verified_unit_cost',null,
     'margin_eligible',false
   ) order by p.title,p.id),'[]'::jsonb),
   'source','own_business.inventory_purchases + own_business.inventory_adjustments + own_business.products',
   'policy','Ledger-weighted purchase average is evidence only; no opening-balance or landed-cost completeness is assumed.'
 ) into v_result
 from own_business.products p
 left join lateral (
   select count(*)::integer purchase_count,
     coalesce(sum(ip.quantity),0)::bigint purchased_quantity,
     coalesce(sum(ip.total_cost),0)::numeric(16,2) purchase_cost_total,
     case when coalesce(sum(ip.quantity),0)>0
       then round(sum(ip.total_cost)/sum(ip.quantity),2) else null end ledger_weighted_purchase_unit_cost,
     count(*) filter(where ip.source_receipt_item_id is not null)::integer grn_linked_purchase_count,
     count(*) filter(where ip.source_receipt_item_id is null)::integer unlinked_purchase_count
   from own_business.inventory_purchases ip where ip.product_id=p.id
 ) pe on true
 left join lateral (
   select count(*)::integer adjustment_count,max(ia.created_at) latest_adjustment_at
   from own_business.inventory_adjustments ia where ia.product_id=p.id
 ) a on true
 where p.id=any(p_product_ids);
 if jsonb_array_length(v_result->'items')<>cardinality(p_product_ids) then
   raise exception 'One or more product IDs are not in Own Business' using errcode='P0002';
 end if;
 return v_result;
end $$;

revoke all on function private.admin_get_own_product_cost_evidence(text[]) from public,anon,authenticated;
grant execute on function private.admin_get_own_product_cost_evidence(text[]) to authenticated;
create or replace function public.admin_get_own_product_cost_evidence(p_product_ids text[])
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_product_cost_evidence($1) $$;
revoke all on function public.admin_get_own_product_cost_evidence(text[]) from public,anon;
grant execute on function public.admin_get_own_product_cost_evidence(text[]) to authenticated;

comment on function public.admin_get_own_product_cost_evidence(text[]) is
'Returns Own-only purchase and inventory cost evidence. It never certifies a unit cost or landed cost while opening balance and cost-component completeness are unverified.';
