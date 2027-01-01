-- Read-only Own coupon quote preview. It never writes order, usage, budget or reward ledgers.
create or replace function private.admin_preview_own_coupon_policy(
 p_code text,p_channel text,p_items jsonb
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_policy own_business.marketing_offer_policies%rowtype;
 v_subtotal numeric(14,2):=0;
 v_discount numeric(14,2):=0;
 v_value numeric;
 v_cap numeric;
 v_minimum numeric;
 v_discount_type text;
 v_reasons jsonb:='[]'::jsonb;
 v_channel text:=lower(btrim(coalesce(p_channel,'')));
 v_code text:=upper(btrim(coalesce(p_code,'')));
 v_item_count integer;
 v_unknown_products integer;
 v_group text;
begin
 if not private.can_manage_orders() or not private.can_manage_products() then
   raise exception 'Own order and product permissions required' using errcode='42501';
 end if;
 if v_code !~ '^[A-Z0-9][A-Z0-9_-]{2,39}$'
   or v_channel not in ('website','app','social','messaging','offline')
   or p_items is null or jsonb_typeof(p_items)<>'array'
   or jsonb_array_length(p_items) not between 1 and 100 then
   raise exception 'Coupon preview inputs are invalid' using errcode='22023';
 end if;
 if exists(select 1 from jsonb_array_elements(p_items) item
   where jsonb_typeof(item)<>'object'
    or coalesce(item->>'product_id','')=''
    or coalesce(item->>'quantity','') !~ '^[1-9][0-9]{0,3}$') then
   raise exception 'Each preview line requires an Own product ID and quantity from 1 to 9999' using errcode='22023';
 end if;
 if (select count(*) from jsonb_array_elements(p_items))
   <> (select count(distinct item->>'product_id') from jsonb_array_elements(p_items) item) then
   raise exception 'Duplicate preview product lines are not allowed' using errcode='22023';
 end if;
 select count(*) into v_item_count from jsonb_array_elements(p_items);
 select count(*) into v_unknown_products
 from jsonb_array_elements(p_items) item
 left join own_business.products p on p.id=item->>'product_id' and p.supplier_id='own' and p.is_active
 where p.id is null;
 if v_unknown_products>0 then
   raise exception 'Preview contains inactive, missing or non-Own products' using errcode='22023';
 end if;
 select coalesce(sum(round(p.price*(item->>'quantity')::integer,2)),0)::numeric(14,2)
 into v_subtotal
 from jsonb_array_elements(p_items) item
 join own_business.products p on p.id=item->>'product_id' and p.supplier_id='own' and p.is_active;
 select * into v_policy from own_business.marketing_offer_policies
 where upper(code)=v_code and kind='coupon' and status='approved';
 if not found then
   return jsonb_build_object('eligible',false,'preview_only',true,'execution_supported',false,
     'code',v_code,'subtotal',v_subtotal,'discount_amount',0,'payable_before_delivery',v_subtotal,
     'blocked_reasons',jsonb_build_array('Coupon policy was not found or is not independently approved.'));
 end if;
 v_discount_type:=v_policy.policy->>'discount_type';
 v_value:=coalesce((v_policy.policy->>'discount_value')::numeric,0);
 v_cap:=coalesce((v_policy.policy->>'max_discount_amount')::numeric,0);
 v_minimum:=coalesce((v_policy.policy->>'minimum_order_amount')::numeric,0);
 v_group:=coalesce(v_policy.policy->>'eligible_customer_group','all');
 if jsonb_typeof(v_policy.policy->'allowed_channels')<>'array'
   or not (v_policy.policy->'allowed_channels' ? v_channel) then
   v_reasons:=v_reasons||jsonb_build_array('Selected channel is not allowed by this policy.');
 end if;
 if v_subtotal<v_minimum then
   v_reasons:=v_reasons||jsonb_build_array('Cart subtotal is below the configured minimum order amount.');
 end if;
 if v_group not in ('all','all_customers') then
   v_reasons:=v_reasons||jsonb_build_array('Customer-group eligibility cannot be established in this preview.');
 end if;
 if v_discount_type='percentage' and v_value between 0.01 and 100 then
   v_discount:=round(v_subtotal*v_value/100,2);
 elsif v_discount_type='fixed_amount' and v_value>0 then
   v_discount:=least(v_value,v_subtotal);
 elsif v_discount_type='free_shipping' then
   v_reasons:=v_reasons||jsonb_build_array('Shipping charge is not included in this cart quote; free-shipping value is not calculated.');
 else
   v_reasons:=v_reasons||jsonb_build_array('Discount value or discount type is not supported by the quote preview.');
 end if;
 if v_cap<=0 then
   v_reasons:=v_reasons||jsonb_build_array('A positive per-order discount cap is required.');
 else
   v_discount:=least(v_discount,v_cap);
 end if;
 if coalesce((v_policy.policy->>'budget_amount')::numeric,0)<=0 then
   v_reasons:=v_reasons||jsonb_build_array('A positive campaign budget cap is required.');
 end if;
 return jsonb_build_object(
   'policy_id',v_policy.id,'policy_version',v_policy.version,'policy_name',v_policy.name,
   'code',v_code,'channel',v_channel,'item_count',v_item_count,'subtotal',v_subtotal,
   'discount_type',v_discount_type,'discount_amount',v_discount,
   'payable_before_delivery',greatest(v_subtotal-v_discount,0),
   'eligible',jsonb_array_length(v_reasons)=0,'preview_only',true,'execution_supported',false,
   'blocked_reasons',v_reasons,
   'usage_cap_status','not_evaluated_no_redemption_ledger',
   'budget_consumption_status','not_evaluated_no_budget_ledger',
   'margin_status','unavailable_no_verified_order_cost_snapshot',
   'margin_note','Order item snapshots currently preserve selling price and quantity only; landed cost is not part of this preview contract.'
 );
end $$;

revoke all on function private.admin_preview_own_coupon_policy(text,text,jsonb) from public,anon,authenticated;
grant execute on function private.admin_preview_own_coupon_policy(text,text,jsonb) to authenticated;

create or replace function public.admin_preview_own_coupon_policy(
 p_code text,p_channel text,p_items jsonb
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_preview_own_coupon_policy($1,$2,$3) $$;
revoke all on function public.admin_preview_own_coupon_policy(text,text,jsonb) from public,anon;
grant execute on function public.admin_preview_own_coupon_policy(text,text,jsonb) to authenticated;

comment on function public.admin_preview_own_coupon_policy(text,text,jsonb) is
'Read-only quote estimate for an approved Own coupon policy. Does not reserve usage, consume budget, alter order totals or calculate margin without a verified cost snapshot.';
