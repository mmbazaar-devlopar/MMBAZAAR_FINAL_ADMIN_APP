-- Own Business referral attribution and read-only referral/loyalty qualification.
-- This migration records explicit attribution evidence and calculates previews only.
-- It does not create rewards, points balances, payouts, notifications or journals.

create or replace function private.own_customer_key_exists(p_customer_key text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
  select exists(
    select 1
    from own_business.orders o
    where private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
      and case when jsonb_typeof(o.items)='array' then jsonb_array_length(o.items)>0
        and (select count(*) from own_business.order_items oi where oi.order_id=o.id)=jsonb_array_length(o.items)
        else false end
      and not exists(
        select 1
        from own_business.order_items oi
        left join own_business.products p on p.id=oi.product_id
        where oi.order_id=o.id
          and (oi.source_owner is distinct from 'own' or oi.quantity_snapshot is null or oi.quantity_snapshot<=0
            or p.id is null or p.supplier_id is distinct from 'own' or p.supplier_product_id is not null)
      )
  ) or exists(
    select 1 from public.orders o
    where private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
      and case when jsonb_typeof(o.items)='array' then jsonb_array_length(o.items)>0 else false end
      and not exists(
        select 1 from jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
        where jsonb_typeof(item)<>'object'
          or nullif(btrim(item->>'id'),'') is null
          or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own')
      )
  )
$$;
revoke all on function private.own_customer_key_exists(text) from public,anon,authenticated;

alter table own_business.marketing_offer_policies
  drop constraint if exists own_marketing_offer_loyalty_points_cap_check;
alter table own_business.marketing_offer_policies
  add constraint own_marketing_offer_loyalty_points_cap_check
  check (kind<>'loyalty' or not (policy ? 'max_points_per_order')
    or ((policy->>'max_points_per_order') ~ '^[0-9]+
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(length(request_fingerprint)=32),
  policy_id uuid not null references own_business.marketing_offer_policies(id) on delete restrict,
  policy_version bigint not null check(policy_version>0),
  referrer_customer_key text not null,
  referee_customer_key text not null,
  qualifying_order_id text not null references own_business.orders(id) on delete restrict,
  attribution_method text not null default 'manual_evidence' check(attribution_method='manual_evidence'),
  evidence_reference text not null check(length(btrim(evidence_reference)) between 1 and 500),
  reason text not null check(length(btrim(reason)) between 4 and 500),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  constraint own_referral_not_self check(referrer_customer_key<>referee_customer_key),
  constraint own_referral_one_referrer_per_referee unique(referee_customer_key)
);
create index if not exists own_referral_referrer_idx
  on own_business.customer_referral_attributions(policy_id,referrer_customer_key,created_at desc);
create index if not exists own_referral_policy_idx
  on own_business.customer_referral_attributions(policy_id,created_at desc);
alter table own_business.customer_referral_attributions enable row level security;
revoke all on own_business.customer_referral_attributions from public,anon,authenticated;
drop trigger if exists own_customer_referral_attributions_immutable on own_business.customer_referral_attributions;
create trigger own_customer_referral_attributions_immutable before update or delete
on own_business.customer_referral_attributions for each row
execute function private.prevent_own_customer_event_mutation();

create or replace function private.own_reward_order_qualification(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_order own_business.orders%rowtype;
  v_item_count integer;
  v_is_own boolean:=false;
  v_delivered boolean:=false;
  v_has_pod boolean:=false;
  v_has_return boolean:=false;
  v_has_refund boolean:=false;
  v_has_unclassified boolean:=false;
  v_has_unsettled_non_cash boolean:=false;
  v_collected numeric(14,2):=0;
  v_refunded numeric(14,2):=0;
  v_payable numeric(14,2):=0;
  v_reason text:='eligible';
  v_eligible boolean:=false;
begin
  select * into v_order from own_business.orders o where o.id=p_order_id;
  if not found then
    return jsonb_build_object('eligible',false,'status','order_missing','reason','Own order not found');
  end if;
  v_payable:=coalesce(v_order.payable_amount,v_order.total_amount,0);
  select count(*)::integer into v_item_count from own_business.order_items oi where oi.order_id=v_order.id;
  v_is_own:=case when jsonb_typeof(v_order.items)='array'
    then jsonb_array_length(v_order.items)>0 and v_item_count=jsonb_array_length(v_order.items)
    else false end
    and not exists(
      select 1 from own_business.order_items oi
      left join own_business.products p on p.id=oi.product_id
      where oi.order_id=v_order.id
        and (oi.source_owner<>'own' or oi.quantity_snapshot is null or oi.quantity_snapshot<=0
          or p.id is null or p.supplier_id<>'own' or p.supplier_product_id is not null)
    );
  select exists(select 1 from own_business.order_lifecycle l
    where l.order_id=v_order.id and l.current_status='delivered') into v_delivered;
  select exists(select 1 from own_business.order_shipments s
    where s.order_id=v_order.id and s.status='delivered'
      and nullif(btrim(s.delivery_proof_reference),'') is not null) into v_has_pod;
  select coalesce(sum(c.amount),0)::numeric(14,2) into v_collected
    from own_business.customer_collections c where c.order_id=v_order.id;
  select coalesce(sum(rf.amount),0)::numeric(14,2) into v_refunded
    from own_business.customer_refunds rf where rf.order_id=v_order.id;
  select exists(select 1 from own_business.customer_returns r where r.order_id=v_order.id)
    into v_has_return;
  v_has_refund:=v_refunded>0;
  select exists(select 1 from own_business.customer_collections c
    where c.order_id=v_order.id and c.payment_channel is null) into v_has_unclassified;
  select exists(
    select 1 from own_business.customer_collections c
    where c.order_id=v_order.id and c.payment_channel in ('cod_courier','bank','mobile_wallet')
      and c.amount>coalesce((select sum(si.allocated_amount)
        from own_business.customer_collection_settlement_items si
        where si.collection_id=c.id),0)
  ) into v_has_unsettled_non_cash;

  if not v_is_own then v_reason:='mixed_or_incomplete_own_order';
  elsif not v_delivered then v_reason:='order_not_delivered';
  elsif not v_has_pod then v_reason:='delivery_proof_missing';
  elsif v_has_return then v_reason:='order_has_return_record';
  elsif v_has_refund then v_reason:='order_has_refund';
  elsif v_has_unclassified then v_reason:='collection_channel_unclassified';
  elsif v_has_unsettled_non_cash then v_reason:='collection_not_fully_settled';
  elsif v_collected-v_refunded<v_payable then v_reason:='actual_collection_below_payable';
  else v_eligible:=true;
  end if;

  return jsonb_build_object(
    'eligible',v_eligible,'status',case when v_eligible then 'eligible' else v_reason end,
    'reason',case when v_eligible then 'Delivered Own order with POD and fully reconciled actual collection' else v_reason end,
    'order_id',v_order.id,'order_status',coalesce((select l.current_status from own_business.order_lifecycle l where l.order_id=v_order.id),''),
    'created_at',v_order.created_at,'subtotal',coalesce(v_order.subtotal,0),
    'discount',coalesce(v_order.discount,0),'payable_amount',v_payable,
    'collected_amount',v_collected,'refunded_amount',v_refunded,
    'net_collected_amount',v_collected-v_refunded,'own_scope_verified',v_is_own,
    'delivery_proof_verified',v_has_pod,'settlement_reconciled',not v_has_unsettled_non_cash and not v_has_unclassified
  );
end;
$$;
revoke all on function private.own_reward_order_qualification(text) from public,anon,authenticated;

create or replace function private.admin_record_own_referral_attribution(
  p_request_id uuid,p_policy_id uuid,p_referrer_customer_key text,p_referee_customer_key text,
  p_qualifying_order_id text,p_evidence_reference text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_policy own_business.marketing_offer_policies%rowtype;
  v_order own_business.orders%rowtype;
  v_referrer own_business.customer_profiles%rowtype;
  v_referee own_business.customer_profiles%rowtype;
  v_count integer;
  v_id uuid:=gen_random_uuid();
  v_fingerprint text;
  v_existing own_business.customer_referral_attributions%rowtype;
  v_item_count integer;
begin
  if not private.can_manage_orders() then raise exception 'Own referral attribution permission required' using errcode='42501'; end if;
  if p_request_id is null or p_policy_id is null
    or nullif(btrim(coalesce(p_referrer_customer_key,'')),'') is null
    or nullif(btrim(coalesce(p_referee_customer_key,'')),'') is null
    or nullif(btrim(coalesce(p_qualifying_order_id,'')),'') is null
    or length(btrim(coalesce(p_evidence_reference,''))) not between 1 and 500
    or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
    raise exception 'Referral attribution fields are invalid' using errcode='22023';
  end if;
  if p_referrer_customer_key=p_referee_customer_key then
    raise exception 'Self-referral is not allowed' using errcode='23514';
  end if;
  select * into v_policy from own_business.marketing_offer_policies
    where id=p_policy_id and kind='referral' and status='approved' for share;
  if not found then raise exception 'An approved Own referral policy is required' using errcode='23514'; end if;
  if coalesce((v_policy.policy->>'block_self_referral')::boolean,false) is not true
    or coalesce((v_policy.policy->>'require_verified_contacts')::boolean,false) is not true
    or coalesce((v_policy.policy->>'qualifying_order_required')::boolean,false) is not true then
    raise exception 'Referral policy is missing mandatory anti-abuse controls' using errcode='23514';
  end if;
  if not private.own_customer_key_exists(p_referrer_customer_key)
    or not private.own_customer_key_exists(p_referee_customer_key) then
    raise exception 'Both referral parties must be established Own Business customers' using errcode='P0002';
  end if;
  select * into v_referrer from own_business.customer_profiles where customer_key=p_referrer_customer_key;
  select * into v_referee from own_business.customer_profiles where customer_key=p_referee_customer_key;
  if v_referrer.customer_key is null or v_referee.customer_key is null
    or not exists(
      select 1 from own_business.customer_contact_verification_events e
      where e.customer_key=p_referrer_customer_key
        and e.contact_hash=private.own_customer_contact_hash(p_referrer_customer_key,e.channel)
        and e.action='verified'
        and not exists(select 1 from own_business.customer_contact_verification_events newer
          where newer.customer_key=e.customer_key and newer.channel=e.channel
            and newer.contact_hash=e.contact_hash
            and (newer.created_at,newer.id)>(e.created_at,e.id))
    )
    or not exists(
      select 1 from own_business.customer_contact_verification_events e
      where e.customer_key=p_referee_customer_key
        and e.contact_hash=private.own_customer_contact_hash(p_referee_customer_key,e.channel)
        and e.action='verified'
        and not exists(select 1 from own_business.customer_contact_verification_events newer
          where newer.customer_key=e.customer_key and newer.channel=e.channel
            and newer.contact_hash=e.contact_hash
            and (newer.created_at,newer.id)>(e.created_at,e.id))
    ) then
    raise exception 'Both referral parties need current, evidence-backed verified phone or email contacts' using errcode='23514';
  end if;
  if exists(
    select 1 from own_business.customer_contact_verification_events r
    join own_business.customer_contact_verification_events e
      on e.channel=r.channel and e.contact_hash=r.contact_hash
    where r.customer_key=p_referrer_customer_key and e.customer_key=p_referee_customer_key
      and r.action='verified' and e.action='verified'
      and r.contact_hash=private.own_customer_contact_hash(p_referrer_customer_key,r.channel)
      and e.contact_hash=private.own_customer_contact_hash(p_referee_customer_key,e.channel)
      and not exists(select 1 from own_business.customer_contact_verification_events rn
        where rn.customer_key=r.customer_key and rn.channel=r.channel and rn.contact_hash=r.contact_hash
          and (rn.created_at,rn.id)>(r.created_at,r.id))
      and not exists(select 1 from own_business.customer_contact_verification_events en
        where en.customer_key=e.customer_key and en.channel=e.channel and en.contact_hash=e.contact_hash
          and (en.created_at,en.id)>(e.created_at,e.id))
  ) then
    raise exception 'Shared verified contact details are not eligible for referral attribution' using errcode='23514';
  end if;

  select * into v_order from own_business.orders where id=p_qualifying_order_id for share;
  if not found or private.own_customer_identity_key(v_order.user_id::text,v_order.phone::text,v_order.id::text)<>p_referee_customer_key then
    raise exception 'Qualifying order must belong to the referee Own customer identity' using errcode='23514';
  end if;
  select count(*)::integer into v_item_count from own_business.order_items oi where oi.order_id=v_order.id;
  if case when jsonb_typeof(v_order.items)='array'
      then jsonb_array_length(v_order.items)=0 or v_item_count<>jsonb_array_length(v_order.items)
      else true end
    or exists(
      select 1 from own_business.order_items oi
      left join own_business.products p on p.id=oi.product_id
      where oi.order_id=v_order.id
        and (oi.source_owner<>'own' or oi.quantity_snapshot is null or oi.quantity_snapshot<=0
          or p.id is null or p.supplier_id<>'own' or p.supplier_product_id is not null)
    ) then
    raise exception 'Referral qualifying order must contain only complete Own Business items' using errcode='23514';
  end if;

  perform pg_advisory_xact_lock(hashtextextended(
    'own:referral:'||p_policy_id::text||':'||p_referrer_customer_key,0));
  v_fingerprint:=md5(jsonb_build_object(
    'policy_id',p_policy_id,'policy_version',v_policy.version,
    'referrer',p_referrer_customer_key,'referee',p_referee_customer_key,
    'order_id',p_qualifying_order_id,'evidence',btrim(p_evidence_reference),
    'reason',btrim(p_reason),'actor',auth.uid())::text);
  perform pg_advisory_xact_lock(hashtextextended('own:referral-request:'||p_request_id::text,0));
  select * into v_existing from own_business.customer_referral_attributions where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Referral request ID reused with different attribution data' using errcode='23505';
    end if;
    return jsonb_build_object('id',v_existing.id,'referrer_customer_key',v_existing.referrer_customer_key,
      'referee_customer_key',v_existing.referee_customer_key,'qualifying_order_id',v_existing.qualifying_order_id,
      'policy_version',v_existing.policy_version,'status','recorded');
  end if;
  select count(*)::integer into v_count from own_business.customer_referral_attributions
    where policy_id=p_policy_id and referrer_customer_key=p_referrer_customer_key;
  if v_count>=coalesce((v_policy.policy->>'max_referrals_per_referrer')::integer,0) then
    raise exception 'Referrer has reached the approved policy referral limit' using errcode='23514';
  end if;

  insert into own_business.customer_referral_attributions(
    id,request_id,request_fingerprint,policy_id,policy_version,referrer_customer_key,
    referee_customer_key,qualifying_order_id,evidence_reference,reason,actor_id
  ) values(
    v_id,p_request_id,v_fingerprint,p_policy_id,v_policy.version,p_referrer_customer_key,
    p_referee_customer_key,p_qualifying_order_id,btrim(p_evidence_reference),btrim(p_reason),auth.uid()
  );
  return jsonb_build_object('id',v_id,'referrer_customer_key',p_referrer_customer_key,
    'referee_customer_key',p_referee_customer_key,'qualifying_order_id',p_qualifying_order_id,
    'policy_version',v_policy.version,'status','recorded');
end;
$$;

create or replace function private.admin_preview_own_referral_loyalty(
  p_policy_id uuid,p_customer_key text
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_policy own_business.marketing_offer_policies%rowtype;
  v_result jsonb;
  v_rate numeric;
  v_cap integer;
  v_eligible_count integer:=0;
  v_total_points bigint:=0;
begin
  if not private.can_manage_orders() then raise exception 'Own marketing preview permission required' using errcode='42501'; end if;
  if p_policy_id is null or nullif(btrim(coalesce(p_customer_key,'')),'') is null then
    raise exception 'Approved policy and Own customer key are required' using errcode='22023';
  end if;
  select * into v_policy from own_business.marketing_offer_policies
    where id=p_policy_id and status='approved' and kind in ('referral','loyalty');
  if not found then raise exception 'Select an approved Own referral or loyalty policy' using errcode='23514'; end if;
  if not private.own_customer_key_exists(p_customer_key) then
    raise exception 'Own customer identity not found' using errcode='P0002';
  end if;

  if v_policy.kind='referral' then
    select jsonb_build_object(
      'kind','referral','policy_id',v_policy.id,'policy_name',v_policy.name,'policy_version',v_policy.version,
      'customer_key',p_customer_key,
      'attribution',case when a.id is null then null else jsonb_build_object(
        'attribution_id',a.id,'referrer_customer_key',a.referrer_customer_key,
        'referee_customer_key',a.referee_customer_key,'qualifying_order_id',a.qualifying_order_id,
        'evidence_reference',a.evidence_reference,'reason',a.reason,'captured_at',a.created_at) end,
      'qualifying_order',case when a.id is null then null else private.own_reward_order_qualification(a.qualifying_order_id) end,
      'referrer_reward_amount',case when a.id is null then 0
        when coalesce((private.own_reward_order_qualification(a.qualifying_order_id)->>'eligible')::boolean,false)
          then coalesce((v_policy.policy->>'referrer_reward_amount')::numeric,0) else 0 end,
      'referee_reward_amount',case when a.id is null then 0
        when coalesce((private.own_reward_order_qualification(a.qualifying_order_id)->>'eligible')::boolean,false)
          then coalesce((v_policy.policy->>'referee_reward_amount')::numeric,0) else 0 end,
      'status',case when a.id is null then 'no_referral_attribution'
        when coalesce((private.own_reward_order_qualification(a.qualifying_order_id)->>'eligible')::boolean,false)
          then 'qualified_preview_only' else 'pending_or_ineligible' end,
      'execution_status','not_issued_preview_only'
    ) into v_result
    from (select 1) seed
    left join own_business.customer_referral_attributions a
      on a.policy_id=v_policy.id and a.referee_customer_key=p_customer_key;
    return v_result;
  end if;

  v_rate:=coalesce((v_policy.policy->>'points_per_currency_unit')::numeric,0);
  v_cap:=coalesce((v_policy.policy->>'max_points_per_order')::integer,100000);
  if v_rate<=0 or v_cap not between 1 and 1000000 then
    raise exception 'Approved loyalty policy has invalid points rate or cap' using errcode='23514';
  end if;

  with customer_orders as (
    select o.id,o.created_at,o.subtotal,o.discount,
      private.own_reward_order_qualification(o.id) as qualification
    from own_business.orders o
    where private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
      and case when jsonb_typeof(o.items)='array' then jsonb_array_length(o.items)>0
        and (select count(*) from own_business.order_items oi where oi.order_id=o.id)=jsonb_array_length(o.items)
        else false end
      and not exists(
        select 1 from own_business.order_items oi
        left join own_business.products p on p.id=oi.product_id
        where oi.order_id=o.id
          and (oi.source_owner<>'own' or oi.quantity_snapshot is null or oi.quantity_snapshot<=0
            or p.id is null or p.supplier_id<>'own' or p.supplier_product_id is not null)
      )
  ), valued as (
    select id,created_at,qualification,
      case v_policy.policy->>'earn_basis'
        when 'net_merchandise_amount' then greatest(coalesce(subtotal,0)-coalesce(discount,0),0)
        when 'settled_order' then greatest(coalesce((qualification->>'net_collected_amount')::numeric,0),0)
        else 0 end as basis_amount,
      coalesce((qualification->>'eligible')::boolean,false) as eligible
    from customer_orders
  ), points as (
    select id,created_at,qualification,basis_amount,eligible,
      case when eligible then least(floor(basis_amount*v_rate),v_cap::numeric)::bigint else 0::bigint end as points
    from valued
  )
  select count(*) filter(where eligible)::integer,
    coalesce(sum(points),0)::bigint,
    jsonb_build_object(
      'kind','loyalty','policy_id',v_policy.id,'policy_name',v_policy.name,
      'policy_version',v_policy.version,'customer_key',p_customer_key,
      'earn_basis',v_policy.policy->>'earn_basis','points_per_currency_unit',v_rate,
      'max_points_per_order',v_cap,'minimum_redemption_points',v_policy.policy->>'minimum_redemption_points',
      'points_expiry_days',v_policy.policy->>'points_expiry_days',
      'eligible_order_count',count(*) filter(where eligible),
      'excluded_order_count',count(*) filter(where not eligible),
      'estimated_points',coalesce(sum(points),0),
      'execution_status','not_posted_preview_only',
      'redemption_status','not_calculated_no_points_ledger',
      'history_total_count',count(*),
      'history_truncated',count(*)>100,
      'orders',coalesce((select jsonb_agg(jsonb_build_object(
        'order_id',recent.id,'created_at',recent.created_at,
        'eligible',recent.eligible,'status',recent.qualification->>'status',
        'reason',recent.qualification->>'reason','basis_amount',recent.basis_amount,
        'net_collected_amount',recent.qualification->>'net_collected_amount',
        'estimated_points',recent.points
      ) order by recent.created_at desc) from (select * from points order by created_at desc limit 100) recent),'[]'::jsonb)
    )
  into v_eligible_count,v_total_points,v_result
  from points;
  return v_result;
end;
$$;

revoke all on function private.admin_record_own_customer_contact_verification(uuid,text,text,text,text,text),
  private.admin_record_own_referral_attribution(uuid,uuid,text,text,text,text,text),
  private.admin_preview_own_referral_loyalty(uuid,text) from public,anon,authenticated;
grant execute on function private.admin_record_own_customer_contact_verification(uuid,text,text,text,text,text),
  private.admin_record_own_referral_attribution(uuid,uuid,text,text,text,text,text),
  private.admin_preview_own_referral_loyalty(uuid,text) to authenticated;

create or replace function public.admin_record_own_customer_contact_verification(
  p_request_id uuid,p_customer_key text,p_channel text,p_action text,p_evidence_reference text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $ select private.admin_record_own_customer_contact_verification($1,$2,$3,$4,$5,$6) $;

create or replace function public.admin_record_own_referral_attribution(
  p_request_id uuid,p_policy_id uuid,p_referrer_customer_key text,p_referee_customer_key text,
  p_qualifying_order_id text,p_evidence_reference text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_referral_attribution($1,$2,$3,$4,$5,$6,$7) $$;

create or replace function public.admin_preview_own_referral_loyalty(p_policy_id uuid,p_customer_key text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_preview_own_referral_loyalty($1,$2) $$;

revoke all on function public.admin_record_own_customer_contact_verification(uuid,text,text,text,text,text),
  public.admin_record_own_referral_attribution(uuid,uuid,text,text,text,text,text),
  public.admin_preview_own_referral_loyalty(uuid,text) from public,anon;
grant execute on function public.admin_record_own_customer_contact_verification(uuid,text,text,text,text,text),
  public.admin_record_own_referral_attribution(uuid,uuid,text,text,text,text,text),
  public.admin_preview_own_referral_loyalty(uuid,text) to authenticated;

comment on table own_business.customer_contact_verification_events is
'Append-only manual evidence attestations for the current Own CRM contact value; not an OTP/provider verification integration.';
comment on table own_business.customer_referral_attributions is
'Immutable, manually evidenced referral attribution for Own Business customers and Own-only orders; not a reward ledger.';
comment on function public.admin_preview_own_referral_loyalty(uuid,text) is
'Read-only Own referral reward and loyalty points qualification preview; never credits rewards or points.';

      and (policy->>'max_points_per_order')::integer between 1 and 1000000));

create table if not exists own_business.customer_contact_verification_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(length(request_fingerprint)=32),
  customer_key text not null,
  channel text not null check(channel in ('phone','email')),
  action text not null check(action in ('verified','revoked')),
  contact_hash text not null check(length(contact_hash)=32),
  verification_method text not null default 'manual_evidence' check(verification_method='manual_evidence'),
  evidence_reference text not null check(length(btrim(evidence_reference)) between 1 and 500),
  reason text not null check(length(btrim(reason)) between 4 and 500),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists own_customer_contact_verification_latest_idx
  on own_business.customer_contact_verification_events(customer_key,channel,contact_hash,created_at desc,id desc);
alter table own_business.customer_contact_verification_events enable row level security;
revoke all on own_business.customer_contact_verification_events from public,anon,authenticated;
drop trigger if exists own_customer_contact_verification_events_immutable on own_business.customer_contact_verification_events;
create trigger own_customer_contact_verification_events_immutable before update or delete
on own_business.customer_contact_verification_events for each row
execute function private.prevent_own_customer_event_mutation();

create or replace function private.own_customer_contact_hash(p_customer_key text,p_channel text)
returns text language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
declare v_value text;
begin
  if p_channel='email' then
    select lower(btrim(coalesce(cp.email,''))) into v_value
      from own_business.customer_profiles cp where cp.customer_key=p_customer_key;
  elsif p_channel='phone' then
    select regexp_replace(coalesce(a.phone,''),'[^0-9]','','g') into v_value
      from own_business.customer_addresses a
      where a.customer_key=p_customer_key and a.status='active'
        and regexp_replace(a.phone,'[^0-9]','','g')<>''
      order by a.is_default desc,a.updated_at desc,a.id desc limit 1;
    if nullif(v_value,'') is null then
      select regexp_replace(coalesce(o.phone,''),'[^0-9]','','g') into v_value
        from own_business.orders o
        where private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
          and regexp_replace(coalesce(o.phone,''),'[^0-9]','','g')<>''
        order by o.created_at desc,o.id desc limit 1;
    end if;
  else
    return null;
  end if;
  if nullif(v_value,'') is null then return null; end if;
  return md5(v_value);
end;
$;
revoke all on function private.own_customer_contact_hash(text,text) from public,anon,authenticated;

create or replace function private.admin_record_own_customer_contact_verification(
  p_request_id uuid,p_customer_key text,p_channel text,p_action text,p_evidence_reference text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
declare
  v_hash text;
  v_id uuid:=gen_random_uuid();
  v_fingerprint text;
  v_existing own_business.customer_contact_verification_events%rowtype;
begin
  if not private.can_manage_orders() then raise exception 'Own customer verification permission required' using errcode='42501'; end if;
  if p_request_id is null or p_channel not in ('phone','email')
    or p_action not in ('verified','revoked')
    or length(btrim(coalesce(p_evidence_reference,''))) not between 1 and 500
    or length(btrim(coalesce(p_reason,''))) not between 4 and 500
    or not private.own_customer_key_exists(p_customer_key) then
    raise exception 'Customer verification evidence fields are invalid' using errcode='22023';
  end if;
  if not exists(select 1 from own_business.customer_profiles cp where cp.customer_key=p_customer_key) then
    raise exception 'Create the Own CRM customer profile before recording contact verification' using errcode='P0002';
  end if;
  v_hash:=private.own_customer_contact_hash(p_customer_key,p_channel);
  if v_hash is null then raise exception 'The selected verified contact is not available in the current Own CRM profile/address' using errcode='23514'; end if;
  v_fingerprint:=md5(jsonb_build_object('customer_key',p_customer_key,'channel',p_channel,'action',p_action,
    'contact_hash',v_hash,'evidence',btrim(p_evidence_reference),'reason',btrim(p_reason),'actor',auth.uid())::text);
  perform pg_advisory_xact_lock(hashtextextended('own:contact-verification:'||p_request_id::text,0));
  select * into v_existing from own_business.customer_contact_verification_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Contact verification request ID reused with different evidence' using errcode='23505';
    end if;
    return jsonb_build_object('id',v_existing.id,'customer_key',v_existing.customer_key,
      'channel',v_existing.channel,'action',v_existing.action,'status','recorded');
  end if;
  insert into own_business.customer_contact_verification_events(
    id,request_id,request_fingerprint,customer_key,channel,action,contact_hash,
    evidence_reference,reason,actor_id
  ) values(
    v_id,p_request_id,v_fingerprint,p_customer_key,p_channel,p_action,v_hash,
    btrim(p_evidence_reference),btrim(p_reason),auth.uid()
  );
  return jsonb_build_object('id',v_id,'customer_key',p_customer_key,
    'channel',p_channel,'action',p_action,'status','recorded');
end;
$;

create table if not exists own_business.customer_referral_attributions (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(length(request_fingerprint)=32),
  policy_id uuid not null references own_business.marketing_offer_policies(id) on delete restrict,
  policy_version bigint not null check(policy_version>0),
  referrer_customer_key text not null,
  referee_customer_key text not null,
  qualifying_order_id text not null references own_business.orders(id) on delete restrict,
  attribution_method text not null default 'manual_evidence' check(attribution_method='manual_evidence'),
  evidence_reference text not null check(length(btrim(evidence_reference)) between 1 and 500),
  reason text not null check(length(btrim(reason)) between 4 and 500),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  constraint own_referral_not_self check(referrer_customer_key<>referee_customer_key),
  constraint own_referral_one_referrer_per_referee unique(referee_customer_key)
);
create index if not exists own_referral_referrer_idx
  on own_business.customer_referral_attributions(policy_id,referrer_customer_key,created_at desc);
create index if not exists own_referral_policy_idx
  on own_business.customer_referral_attributions(policy_id,created_at desc);
alter table own_business.customer_referral_attributions enable row level security;
revoke all on own_business.customer_referral_attributions from public,anon,authenticated;
drop trigger if exists own_customer_referral_attributions_immutable on own_business.customer_referral_attributions;
create trigger own_customer_referral_attributions_immutable before update or delete
on own_business.customer_referral_attributions for each row
execute function private.prevent_own_customer_event_mutation();

create or replace function private.own_reward_order_qualification(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_order own_business.orders%rowtype;
  v_item_count integer;
  v_is_own boolean:=false;
  v_delivered boolean:=false;
  v_has_pod boolean:=false;
  v_has_return boolean:=false;
  v_has_refund boolean:=false;
  v_has_unclassified boolean:=false;
  v_has_unsettled_non_cash boolean:=false;
  v_collected numeric(14,2):=0;
  v_refunded numeric(14,2):=0;
  v_payable numeric(14,2):=0;
  v_reason text:='eligible';
  v_eligible boolean:=false;
begin
  select * into v_order from own_business.orders o where o.id=p_order_id;
  if not found then
    return jsonb_build_object('eligible',false,'status','order_missing','reason','Own order not found');
  end if;
  v_payable:=coalesce(v_order.payable_amount,v_order.total_amount,0);
  select count(*)::integer into v_item_count from own_business.order_items oi where oi.order_id=v_order.id;
  v_is_own:=case when jsonb_typeof(v_order.items)='array'
    then jsonb_array_length(v_order.items)>0 and v_item_count=jsonb_array_length(v_order.items)
    else false end
    and not exists(
      select 1 from own_business.order_items oi
      left join own_business.products p on p.id=oi.product_id
      where oi.order_id=v_order.id
        and (oi.source_owner<>'own' or oi.quantity_snapshot is null or oi.quantity_snapshot<=0
          or p.id is null or p.supplier_id<>'own' or p.supplier_product_id is not null)
    );
  select exists(select 1 from own_business.order_lifecycle l
    where l.order_id=v_order.id and l.current_status='delivered') into v_delivered;
  select exists(select 1 from own_business.order_shipments s
    where s.order_id=v_order.id and s.status='delivered'
      and nullif(btrim(s.delivery_proof_reference),'') is not null) into v_has_pod;
  select coalesce(sum(c.amount),0)::numeric(14,2) into v_collected
    from own_business.customer_collections c where c.order_id=v_order.id;
  select coalesce(sum(rf.amount),0)::numeric(14,2) into v_refunded
    from own_business.customer_refunds rf where rf.order_id=v_order.id;
  select exists(select 1 from own_business.customer_returns r where r.order_id=v_order.id)
    into v_has_return;
  v_has_refund:=v_refunded>0;
  select exists(select 1 from own_business.customer_collections c
    where c.order_id=v_order.id and c.payment_channel is null) into v_has_unclassified;
  select exists(
    select 1 from own_business.customer_collections c
    where c.order_id=v_order.id and c.payment_channel in ('cod_courier','bank','mobile_wallet')
      and c.amount>coalesce((select sum(si.allocated_amount)
        from own_business.customer_collection_settlement_items si
        where si.collection_id=c.id),0)
  ) into v_has_unsettled_non_cash;

  if not v_is_own then v_reason:='mixed_or_incomplete_own_order';
  elsif not v_delivered then v_reason:='order_not_delivered';
  elsif not v_has_pod then v_reason:='delivery_proof_missing';
  elsif v_has_return then v_reason:='order_has_return_record';
  elsif v_has_refund then v_reason:='order_has_refund';
  elsif v_has_unclassified then v_reason:='collection_channel_unclassified';
  elsif v_has_unsettled_non_cash then v_reason:='collection_not_fully_settled';
  elsif v_collected-v_refunded<v_payable then v_reason:='actual_collection_below_payable';
  else v_eligible:=true;
  end if;

  return jsonb_build_object(
    'eligible',v_eligible,'status',case when v_eligible then 'eligible' else v_reason end,
    'reason',case when v_eligible then 'Delivered Own order with POD and fully reconciled actual collection' else v_reason end,
    'order_id',v_order.id,'order_status',coalesce((select l.current_status from own_business.order_lifecycle l where l.order_id=v_order.id),''),
    'created_at',v_order.created_at,'subtotal',coalesce(v_order.subtotal,0),
    'discount',coalesce(v_order.discount,0),'payable_amount',v_payable,
    'collected_amount',v_collected,'refunded_amount',v_refunded,
    'net_collected_amount',v_collected-v_refunded,'own_scope_verified',v_is_own,
    'delivery_proof_verified',v_has_pod,'settlement_reconciled',not v_has_unsettled_non_cash and not v_has_unclassified
  );
end;
$$;
revoke all on function private.own_reward_order_qualification(text) from public,anon,authenticated;

create or replace function private.admin_record_own_referral_attribution(
  p_request_id uuid,p_policy_id uuid,p_referrer_customer_key text,p_referee_customer_key text,
  p_qualifying_order_id text,p_evidence_reference text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_policy own_business.marketing_offer_policies%rowtype;
  v_order own_business.orders%rowtype;
  v_referrer own_business.customer_profiles%rowtype;
  v_referee own_business.customer_profiles%rowtype;
  v_count integer;
  v_id uuid:=gen_random_uuid();
  v_fingerprint text;
  v_existing own_business.customer_referral_attributions%rowtype;
  v_item_count integer;
begin
  if not private.can_manage_orders() then raise exception 'Own referral attribution permission required' using errcode='42501'; end if;
  if p_request_id is null or p_policy_id is null
    or nullif(btrim(coalesce(p_referrer_customer_key,'')),'') is null
    or nullif(btrim(coalesce(p_referee_customer_key,'')),'') is null
    or nullif(btrim(coalesce(p_qualifying_order_id,'')),'') is null
    or length(btrim(coalesce(p_evidence_reference,''))) not between 1 and 500
    or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
    raise exception 'Referral attribution fields are invalid' using errcode='22023';
  end if;
  if p_referrer_customer_key=p_referee_customer_key then
    raise exception 'Self-referral is not allowed' using errcode='23514';
  end if;
  select * into v_policy from own_business.marketing_offer_policies
    where id=p_policy_id and kind='referral' and status='approved' for share;
  if not found then raise exception 'An approved Own referral policy is required' using errcode='23514'; end if;
  if coalesce((v_policy.policy->>'block_self_referral')::boolean,false) is not true
    or coalesce((v_policy.policy->>'require_verified_contacts')::boolean,false) is not true
    or coalesce((v_policy.policy->>'qualifying_order_required')::boolean,false) is not true then
    raise exception 'Referral policy is missing mandatory anti-abuse controls' using errcode='23514';
  end if;
  if not private.own_customer_key_exists(p_referrer_customer_key)
    or not private.own_customer_key_exists(p_referee_customer_key) then
    raise exception 'Both referral parties must be established Own Business customers' using errcode='P0002';
  end if;
  select * into v_referrer from own_business.customer_profiles where customer_key=p_referrer_customer_key;
  select * into v_referee from own_business.customer_profiles where customer_key=p_referee_customer_key;
  if not found or v_referrer.customer_key is null or v_referee.customer_key is null
    or (v_referrer.phone_verification_status<>'verified' and v_referrer.email_verification_status<>'verified')
    or (v_referee.phone_verification_status<>'verified' and v_referee.email_verification_status<>'verified') then
    raise exception 'Both referrer and referee need a verified phone or email in Own CRM' using errcode='23514';
  end if;
  if lower(btrim(v_referrer.email))<>'' and lower(btrim(v_referrer.email))=lower(btrim(v_referee.email))
    or exists(
      select 1 from own_business.customer_addresses ra
      join own_business.customer_addresses ea
        on regexp_replace(ra.phone,'[^0-9]','','g')=regexp_replace(ea.phone,'[^0-9]','','g')
      where ra.customer_key=p_referrer_customer_key and ea.customer_key=p_referee_customer_key
        and ra.status='active' and ea.status='active'
        and regexp_replace(ra.phone,'[^0-9]','','g')<>''
        and v_referrer.phone_verification_status='verified'
        and v_referee.phone_verification_status='verified'
    ) then
    raise exception 'Shared verified contact details are not eligible for referral attribution' using errcode='23514';
  end if;

  select * into v_order from own_business.orders where id=p_qualifying_order_id for share;
  if not found or private.own_customer_identity_key(v_order.user_id::text,v_order.phone::text,v_order.id::text)<>p_referee_customer_key then
    raise exception 'Qualifying order must belong to the referee Own customer identity' using errcode='23514';
  end if;
  select count(*)::integer into v_item_count from own_business.order_items oi where oi.order_id=v_order.id;
  if coalesce(jsonb_typeof(v_order.items)<>'array',true) or coalesce(jsonb_array_length(v_order.items),0)=0
    or v_item_count<>coalesce(jsonb_array_length(v_order.items),0)
    or exists(
      select 1 from own_business.order_items oi
      left join own_business.products p on p.id=oi.product_id
      where oi.order_id=v_order.id
        and (oi.source_owner<>'own' or oi.quantity_snapshot is null or oi.quantity_snapshot<=0
          or p.id is null or p.supplier_id<>'own' or p.supplier_product_id is not null)
    ) then
    raise exception 'Referral qualifying order must contain only complete Own Business items' using errcode='23514';
  end if;

  perform pg_advisory_xact_lock(hashtextextended(
    'own:referral:'||p_policy_id::text||':'||p_referrer_customer_key,0));
  v_fingerprint:=md5(jsonb_build_object(
    'policy_id',p_policy_id,'policy_version',v_policy.version,
    'referrer',p_referrer_customer_key,'referee',p_referee_customer_key,
    'order_id',p_qualifying_order_id,'evidence',btrim(p_evidence_reference),
    'reason',btrim(p_reason),'actor',auth.uid())::text);
  perform pg_advisory_xact_lock(hashtextextended('own:referral-request:'||p_request_id::text,0));
  select * into v_existing from own_business.customer_referral_attributions where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Referral request ID reused with different attribution data' using errcode='23505';
    end if;
    return jsonb_build_object('id',v_existing.id,'referrer_customer_key',v_existing.referrer_customer_key,
      'referee_customer_key',v_existing.referee_customer_key,'qualifying_order_id',v_existing.qualifying_order_id,
      'policy_version',v_existing.policy_version,'status','recorded');
  end if;
  select count(*)::integer into v_count from own_business.customer_referral_attributions
    where policy_id=p_policy_id and referrer_customer_key=p_referrer_customer_key;
  if v_count>=coalesce((v_policy.policy->>'max_referrals_per_referrer')::integer,0) then
    raise exception 'Referrer has reached the approved policy referral limit' using errcode='23514';
  end if;

  insert into own_business.customer_referral_attributions(
    id,request_id,request_fingerprint,policy_id,policy_version,referrer_customer_key,
    referee_customer_key,qualifying_order_id,evidence_reference,reason,actor_id
  ) values(
    v_id,p_request_id,v_fingerprint,p_policy_id,v_policy.version,p_referrer_customer_key,
    p_referee_customer_key,p_qualifying_order_id,btrim(p_evidence_reference),btrim(p_reason),auth.uid()
  );
  return jsonb_build_object('id',v_id,'referrer_customer_key',p_referrer_customer_key,
    'referee_customer_key',p_referee_customer_key,'qualifying_order_id',p_qualifying_order_id,
    'policy_version',v_policy.version,'status','recorded');
end;
$$;

create or replace function private.admin_preview_own_referral_loyalty(
  p_policy_id uuid,p_customer_key text
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_policy own_business.marketing_offer_policies%rowtype;
  v_result jsonb;
  v_rate numeric;
  v_cap integer;
  v_eligible_count integer:=0;
  v_total_points bigint:=0;
begin
  if not private.can_manage_orders() then raise exception 'Own marketing preview permission required' using errcode='42501'; end if;
  if p_policy_id is null or nullif(btrim(coalesce(p_customer_key,'')),'') is null then
    raise exception 'Approved policy and Own customer key are required' using errcode='22023';
  end if;
  select * into v_policy from own_business.marketing_offer_policies
    where id=p_policy_id and status='approved' and kind in ('referral','loyalty');
  if not found then raise exception 'Select an approved Own referral or loyalty policy' using errcode='23514'; end if;
  if not private.own_customer_key_exists(p_customer_key) then
    raise exception 'Own customer identity not found' using errcode='P0002';
  end if;

  if v_policy.kind='referral' then
    select jsonb_build_object(
      'kind','referral','policy_id',v_policy.id,'policy_name',v_policy.name,'policy_version',v_policy.version,
      'customer_key',p_customer_key,
      'attribution',case when a.id is null then null else jsonb_build_object(
        'attribution_id',a.id,'referrer_customer_key',a.referrer_customer_key,
        'referee_customer_key',a.referee_customer_key,'qualifying_order_id',a.qualifying_order_id,
        'evidence_reference',a.evidence_reference,'reason',a.reason,'captured_at',a.created_at) end,
      'qualifying_order',case when a.id is null then null else private.own_reward_order_qualification(a.qualifying_order_id) end,
      'referrer_reward_amount',case when a.id is null then 0
        when coalesce((private.own_reward_order_qualification(a.qualifying_order_id)->>'eligible')::boolean,false)
          then coalesce((v_policy.policy->>'referrer_reward_amount')::numeric,0) else 0 end,
      'referee_reward_amount',case when a.id is null then 0
        when coalesce((private.own_reward_order_qualification(a.qualifying_order_id)->>'eligible')::boolean,false)
          then coalesce((v_policy.policy->>'referee_reward_amount')::numeric,0) else 0 end,
      'status',case when a.id is null then 'no_referral_attribution'
        when coalesce((private.own_reward_order_qualification(a.qualifying_order_id)->>'eligible')::boolean,false)
          then 'qualified_preview_only' else 'pending_or_ineligible' end,
      'execution_status','not_issued_preview_only'
    ) into v_result
    from (select 1) seed
    left join own_business.customer_referral_attributions a
      on a.policy_id=v_policy.id and a.referee_customer_key=p_customer_key;
    return v_result;
  end if;

  v_rate:=coalesce((v_policy.policy->>'points_per_currency_unit')::numeric,0);
  v_cap:=coalesce((v_policy.policy->>'max_points_per_order')::integer,100000);
  if v_rate<=0 or v_cap not between 1 and 1000000 then
    raise exception 'Approved loyalty policy has invalid points rate or cap' using errcode='23514';
  end if;

  with customer_orders as (
    select o.id,o.created_at,o.subtotal,o.discount,
      private.own_reward_order_qualification(o.id) as qualification
    from own_business.orders o
    where private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
      and jsonb_typeof(o.items)='array' and jsonb_array_length(o.items)>0
      and (select count(*) from own_business.order_items oi where oi.order_id=o.id)=jsonb_array_length(o.items)
      and not exists(
        select 1 from own_business.order_items oi
        left join own_business.products p on p.id=oi.product_id
        where oi.order_id=o.id
          and (oi.source_owner<>'own' or oi.quantity_snapshot is null or oi.quantity_snapshot<=0
            or p.id is null or p.supplier_id<>'own' or p.supplier_product_id is not null)
      )
  ), valued as (
    select id,created_at,qualification,
      case v_policy.policy->>'earn_basis'
        when 'net_merchandise_amount' then greatest(coalesce(subtotal,0)-coalesce(discount,0),0)
        when 'settled_order' then greatest(coalesce((qualification->>'net_collected_amount')::numeric,0),0)
        else 0 end as basis_amount,
      coalesce((qualification->>'eligible')::boolean,false) as eligible
    from customer_orders
  ), points as (
    select id,created_at,qualification,basis_amount,eligible,
      case when eligible then least(floor(basis_amount*v_rate)::bigint,v_cap::bigint) else 0::bigint end as points
    from valued
  )
  select count(*) filter(where eligible)::integer,
    coalesce(sum(points),0)::bigint,
    jsonb_build_object(
      'kind','loyalty','policy_id',v_policy.id,'policy_name',v_policy.name,
      'policy_version',v_policy.version,'customer_key',p_customer_key,
      'earn_basis',v_policy.policy->>'earn_basis','points_per_currency_unit',v_rate,
      'max_points_per_order',v_cap,'minimum_redemption_points',v_policy.policy->>'minimum_redemption_points',
      'points_expiry_days',v_policy.policy->>'points_expiry_days',
      'eligible_order_count',count(*) filter(where eligible),
      'excluded_order_count',count(*) filter(where not eligible),
      'estimated_points',coalesce(sum(points),0),
      'execution_status','not_posted_preview_only',
      'redemption_status','not_calculated_no_points_ledger',
      'history_total_count',count(*),
      'history_truncated',count(*)>100,
      'orders',coalesce((select jsonb_agg(jsonb_build_object(
        'order_id',recent.id,'created_at',recent.created_at,
        'eligible',recent.eligible,'status',recent.qualification->>'status',
        'reason',recent.qualification->>'reason','basis_amount',recent.basis_amount,
        'net_collected_amount',recent.qualification->>'net_collected_amount',
        'estimated_points',recent.points
      ) order by recent.created_at desc) from (select * from points order by created_at desc limit 100) recent),'[]'::jsonb)
    )
  into v_eligible_count,v_total_points,v_result
  from points;
  return v_result;
end;
$$;

revoke all on function private.admin_record_own_referral_attribution(uuid,uuid,text,text,text,text,text),
  private.admin_preview_own_referral_loyalty(uuid,text) from public,anon,authenticated;
grant execute on function private.admin_record_own_referral_attribution(uuid,uuid,text,text,text,text,text),
  private.admin_preview_own_referral_loyalty(uuid,text) to authenticated;

create or replace function public.admin_record_own_referral_attribution(
  p_request_id uuid,p_policy_id uuid,p_referrer_customer_key text,p_referee_customer_key text,
  p_qualifying_order_id text,p_evidence_reference text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_referral_attribution($1,$2,$3,$4,$5,$6,$7) $$;

create or replace function public.admin_preview_own_referral_loyalty(p_policy_id uuid,p_customer_key text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_preview_own_referral_loyalty($1,$2) $$;

revoke all on function public.admin_record_own_referral_attribution(uuid,uuid,text,text,text,text,text),
  public.admin_preview_own_referral_loyalty(uuid,text) from public,anon;
grant execute on function public.admin_record_own_referral_attribution(uuid,uuid,text,text,text,text,text),
  public.admin_preview_own_referral_loyalty(uuid,text) to authenticated;

comment on table own_business.customer_referral_attributions is
'Immutable, manually evidenced referral attribution for Own Business customers and Own-only orders; not a reward ledger.';
comment on function public.admin_preview_own_referral_loyalty(uuid,text) is
'Read-only Own referral reward and loyalty points qualification preview; never credits rewards or points.';
