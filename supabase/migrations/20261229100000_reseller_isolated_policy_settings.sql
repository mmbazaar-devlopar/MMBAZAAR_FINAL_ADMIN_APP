-- Reseller policy settings use an isolated schema and private RPC implementation.
create schema if not exists reseller_business;
revoke all on schema reseller_business from public,anon,authenticated;

create table if not exists reseller_business.policy_settings(
 id boolean primary key default true check(id),
 pricing_min_percent numeric(8,3),
 pricing_max_percent numeric(8,3),
 pricing_scope text check(pricing_scope is null or pricing_scope in('global','per_reseller','per_product','per_reseller_product')),
 default_markup_percent numeric(8,3),
 delivery_charge_scope text check(delivery_charge_scope is null or delivery_charge_scope in('per_product','per_order')),
 default_delivery_charge numeric(14,2),
 payout_eligibility_event text check(payout_eligibility_event is null or payout_eligibility_event in('order_confirmed','delivered','customer_payment_collected')),
 payout_waiting_days integer check(payout_waiting_days is null or payout_waiting_days between 0 and 365),
 pricing_configured boolean not null default false,
 delivery_configured boolean not null default false,
 payout_configured boolean not null default false,
 updated_at timestamptz not null default now(),
 updated_by uuid references auth.users(id),
 check(pricing_min_percent is null or pricing_max_percent is null or pricing_max_percent>=pricing_min_percent),
 check(default_markup_percent is null or pricing_min_percent is null or pricing_max_percent is null or default_markup_percent between pricing_min_percent and pricing_max_percent),
 check(default_delivery_charge is null or default_delivery_charge>=0)
);
alter table reseller_business.policy_settings enable row level security;
revoke all on reseller_business.policy_settings from public,anon,authenticated;
comment on schema reseller_business is 'Independent Reseller Business data boundary.';
comment on table reseller_business.policy_settings is 'Admin-configured Reseller pricing, delivery and payout policy. Unconfigured sections fail closed.';

create or replace function private.admin_get_reseller_policy_settings()
returns jsonb language sql stable security definer
set search_path=pg_catalog,reseller_business,private,pg_temp as $$
 select coalesce((select jsonb_build_object(
  'pricing_min_percent',pricing_min_percent,'pricing_max_percent',pricing_max_percent,
  'pricing_scope',pricing_scope,'default_markup_percent',default_markup_percent,
  'delivery_charge_scope',delivery_charge_scope,'default_delivery_charge',default_delivery_charge,
  'payout_eligibility_event',payout_eligibility_event,'payout_waiting_days',payout_waiting_days,
  'pricing_configured',pricing_configured,'delivery_configured',delivery_configured,
  'payout_configured',payout_configured,'updated_at',updated_at)
 from reseller_business.policy_settings where id=true),
 jsonb_build_object('pricing_configured',false,'delivery_configured',false,'payout_configured',false))
$$;

create or replace function private.admin_save_reseller_policy_settings(p_section text,p_settings jsonb)
returns void language plpgsql security definer
set search_path=pg_catalog,reseller_business,private,pg_temp as $$
declare v_min numeric(8,3);v_max numeric(8,3);v_markup numeric(8,3);
 v_scope text;v_charge numeric(14,2);v_delivery_scope text;v_event text;v_days integer;
begin
 if not private.is_admin() then raise exception 'শুধু Admin Reseller policy পরিবর্তন করতে পারবেন';end if;
 if p_settings is null or jsonb_typeof(p_settings)<>'object' then raise exception 'নীতিমালার তথ্য সঠিক নয়';end if;
 if p_section='pricing' then
  v_min=(p_settings->>'pricing_min_percent')::numeric;v_max=(p_settings->>'pricing_max_percent')::numeric;
  v_markup=(p_settings->>'default_markup_percent')::numeric;v_scope=p_settings->>'pricing_scope';
  if v_min is null or v_max is null or v_markup is null or v_scope is null or v_min<0 or v_max<v_min or v_markup<v_min or v_markup>v_max then raise exception 'মার্কআপের হার অনুমোদিত সীমার মধ্যে হতে হবে';end if;
  if v_scope not in('global','per_reseller','per_product','per_reseller_product') then raise exception 'মার্কআপ প্রয়োগক্ষেত্র সঠিক নয়';end if;
  insert into reseller_business.policy_settings(id,pricing_min_percent,pricing_max_percent,pricing_scope,default_markup_percent,pricing_configured,updated_at,updated_by)
  values(true,v_min,v_max,v_scope,v_markup,true,now(),auth.uid()) on conflict(id) do update set
   pricing_min_percent=excluded.pricing_min_percent,pricing_max_percent=excluded.pricing_max_percent,
   pricing_scope=excluded.pricing_scope,default_markup_percent=excluded.default_markup_percent,
   pricing_configured=true,updated_at=now(),updated_by=auth.uid();
 elsif p_section='delivery' then
  v_delivery_scope=p_settings->>'delivery_charge_scope';v_charge=(p_settings->>'default_delivery_charge')::numeric;
  if v_charge is null or v_delivery_scope is null or v_charge<0 or v_delivery_scope not in('per_product','per_order') then raise exception 'ডেলিভারি চার্জের নীতিমালা সঠিক নয়';end if;
  insert into reseller_business.policy_settings(id,delivery_charge_scope,default_delivery_charge,delivery_configured,updated_at,updated_by)
  values(true,v_delivery_scope,v_charge,true,now(),auth.uid()) on conflict(id) do update set
   delivery_charge_scope=excluded.delivery_charge_scope,default_delivery_charge=excluded.default_delivery_charge,
   delivery_configured=true,updated_at=now(),updated_by=auth.uid();
 elsif p_section='payout' then
  v_event=p_settings->>'payout_eligibility_event';v_days=(p_settings->>'payout_waiting_days')::integer;
  if v_event is null or v_days is null or v_event not in('order_confirmed','delivered','customer_payment_collected') or v_days<0 or v_days>365 then raise exception 'পেআউট যোগ্যতার নীতিমালা সঠিক নয়';end if;
  insert into reseller_business.policy_settings(id,payout_eligibility_event,payout_waiting_days,payout_configured,updated_at,updated_by)
  values(true,v_event,v_days,true,now(),auth.uid()) on conflict(id) do update set
   payout_eligibility_event=excluded.payout_eligibility_event,payout_waiting_days=excluded.payout_waiting_days,
   payout_configured=true,updated_at=now(),updated_by=auth.uid();
 else raise exception 'অজানা Reseller policy section';end if;
end;$$;

revoke all on function private.admin_get_reseller_policy_settings() from public,anon,authenticated;
revoke all on function private.admin_save_reseller_policy_settings(text,jsonb) from public,anon,authenticated;
grant execute on function private.admin_get_reseller_policy_settings() to authenticated;
grant execute on function private.admin_save_reseller_policy_settings(text,jsonb) to authenticated;

create or replace function public.admin_get_reseller_policy_settings()
returns jsonb language sql stable security invoker set search_path=public,private,pg_temp
as $$ select private.admin_get_reseller_policy_settings() $$;
create or replace function public.admin_save_reseller_policy_settings(p_section text,p_settings jsonb)
returns void language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_save_reseller_policy_settings($1,$2) $$;
revoke all on function public.admin_get_reseller_policy_settings() from public,anon;
revoke all on function public.admin_save_reseller_policy_settings(text,jsonb) from public,anon;
grant execute on function public.admin_get_reseller_policy_settings() to authenticated;
grant execute on function public.admin_save_reseller_policy_settings(text,jsonb) to authenticated;
