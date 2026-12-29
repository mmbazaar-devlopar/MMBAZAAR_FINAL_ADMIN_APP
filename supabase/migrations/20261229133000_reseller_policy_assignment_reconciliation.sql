-- Reconcile existing reseller assignments whenever Admin changes pricing or delivery policy.
-- Explicit per-reseller delivery overrides are preserved; invalid pricing assignments fail closed.
create or replace function private.admin_save_reseller_policy_settings(p_section text,p_settings jsonb)
returns void language plpgsql security definer
set search_path=pg_catalog,reseller_business,private,pg_temp as $$
declare
 v_min numeric(8,3); v_max numeric(8,3); v_markup numeric(8,3); v_scope text;
 v_charge numeric(14,2); v_delivery_scope text; v_event text; v_days integer;
begin
 if not private.is_admin() then raise exception 'শুধু Admin Reseller policy পরিবর্তন করতে পারবেন'; end if;
 if p_settings is null or jsonb_typeof(p_settings)<>'object' then raise exception 'নীতিমালার তথ্য সঠিক নয়'; end if;
 if p_section='pricing' then
  v_min=(p_settings->>'pricing_min_percent')::numeric;
  v_max=(p_settings->>'pricing_max_percent')::numeric;
  v_markup=(p_settings->>'default_markup_percent')::numeric;
  v_scope=p_settings->>'pricing_scope';
  if v_min is null or v_max is null or v_markup is null or v_scope is null
     or v_min<0 or v_max<v_min or v_markup<v_min or v_markup>v_max then
    raise exception 'মার্কআপের হার অনুমোদিত সীমার মধ্যে হতে হবে';
  end if;
  if v_scope not in('global','per_reseller','per_product','per_reseller_product') then
    raise exception 'মার্কআপ প্রয়োগক্ষেত্র সঠিক নয়';
  end if;
  insert into reseller_business.policy_settings(
   id,pricing_min_percent,pricing_max_percent,pricing_scope,default_markup_percent,
   pricing_configured,updated_at,updated_by
  ) values(true,v_min,v_max,v_scope,v_markup,true,now(),auth.uid())
  on conflict(id) do update set
   pricing_min_percent=excluded.pricing_min_percent,pricing_max_percent=excluded.pricing_max_percent,
   pricing_scope=excluded.pricing_scope,default_markup_percent=excluded.default_markup_percent,
   pricing_configured=true,updated_at=now(),updated_by=auth.uid();
  update reseller_business.reseller_catalogue_access a set
   markup_percent=case v_scope
     when 'global' then v_markup
     when 'per_reseller' then r.markup_percent
     when 'per_product' then p.markup_percent
     when 'per_reseller_product' then a.markup_percent end,
   customer_price=case
     when (case v_scope when 'global' then v_markup when 'per_reseller' then r.markup_percent
       when 'per_product' then p.markup_percent when 'per_reseller_product' then a.markup_percent end)
       between v_min and v_max
     then round(p.source_base_price*(1+(case v_scope when 'global' then v_markup
       when 'per_reseller' then r.markup_percent when 'per_product' then p.markup_percent
       when 'per_reseller_product' then a.markup_percent end)/100),2)
     else null end,
   eligible=case when (case v_scope when 'global' then v_markup when 'per_reseller' then r.markup_percent
       when 'per_product' then p.markup_percent when 'per_reseller_product' then a.markup_percent end)
       between v_min and v_max then a.eligible else false end,
   updated_at=now()
  from reseller_business.catalogue_products p,reseller_business.resellers r
  where p.id=a.catalogue_product_id and r.id=a.reseller_id and a.eligible=true;
 elsif p_section='delivery' then
  v_delivery_scope=p_settings->>'delivery_charge_scope';
  v_charge=(p_settings->>'default_delivery_charge')::numeric;
  if v_charge is null or v_delivery_scope is null or v_charge<0
     or v_delivery_scope not in('per_product','per_order') then
    raise exception 'ডেলিভারি চার্জের নীতিমালা সঠিক নয়';
  end if;
  insert into reseller_business.policy_settings(
   id,delivery_charge_scope,default_delivery_charge,delivery_configured,updated_at,updated_by
  ) values(true,v_delivery_scope,v_charge,true,now(),auth.uid())
  on conflict(id) do update set
   delivery_charge_scope=excluded.delivery_charge_scope,
   default_delivery_charge=excluded.default_delivery_charge,
   delivery_configured=true,updated_at=now(),updated_by=auth.uid();
  update reseller_business.reseller_catalogue_access a set
   delivery_charge=case when v_delivery_scope='per_product'
     then coalesce(p.delivery_charge_override,v_charge) else v_charge end,
   updated_at=now()
  from reseller_business.catalogue_products p
  where p.id=a.catalogue_product_id and a.eligible=true
    and a.delivery_charge_override is null;
 elsif p_section='payout' then
  v_event=p_settings->>'payout_eligibility_event';
  v_days=(p_settings->>'payout_waiting_days')::integer;
  if v_event is null or v_days is null
     or v_event not in('order_confirmed','delivered','customer_payment_collected')
     or v_days<0 or v_days>365 then
    raise exception 'পেআউট যোগ্যতার নীতিমালা সঠিক নয়';
  end if;
  insert into reseller_business.policy_settings(
   id,payout_eligibility_event,payout_waiting_days,payout_configured,updated_at,updated_by
  ) values(true,v_event,v_days,true,now(),auth.uid())
  on conflict(id) do update set
   payout_eligibility_event=excluded.payout_eligibility_event,
   payout_waiting_days=excluded.payout_waiting_days,
   payout_configured=true,updated_at=now(),updated_by=auth.uid();
 else
  raise exception 'অজানা Reseller policy section';
 end if;
end;$$;
revoke all on function private.admin_save_reseller_policy_settings(text,jsonb) from public,anon,authenticated;
grant execute on function private.admin_save_reseller_policy_settings(text,jsonb) to authenticated;
