-- Own Business promotion policy registry. This is configuration and approval only:
-- no coupon issuance, order pricing mutation, referral credit or loyalty posting is exposed.
create table if not exists own_business.marketing_offer_policies (
 id uuid primary key default gen_random_uuid(),
 kind text not null check (kind in ('coupon','referral','loyalty')),
 name text not null check (length(btrim(name)) between 3 and 120),
 code text,
 policy jsonb not null check (jsonb_typeof(policy)='object'),
 status text not null default 'draft' check (status in ('draft','in_review','approved','rejected','archived')),
 version bigint not null default 1 check (version > 0),
 created_by uuid not null references auth.users(id),
 updated_by uuid not null references auth.users(id),
 submitted_by uuid references auth.users(id),
 approved_by uuid references auth.users(id),
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 submitted_at timestamptz,
 approved_at timestamptz,
 constraint own_marketing_offer_code_shape check (
   (kind='coupon' and code is not null and code ~ '^[A-Z0-9][A-Z0-9_-]{2,39}$')
   or (kind<>'coupon' and code is null)
 )
);
create unique index if not exists own_marketing_offer_code_unique
 on own_business.marketing_offer_policies (upper(code)) where code is not null;
create index if not exists own_marketing_offer_status_idx
 on own_business.marketing_offer_policies(kind,status,updated_at desc);
alter table own_business.marketing_offer_policies enable row level security;
revoke all on own_business.marketing_offer_policies from public,anon,authenticated;

create table if not exists own_business.marketing_offer_policy_events (
 id bigint generated always as identity primary key,
 policy_id uuid not null references own_business.marketing_offer_policies(id) on delete restrict,
 event_type text not null,
 actor_id uuid not null references auth.users(id),
 from_status text,
 to_status text not null,
 version bigint not null,
 reason text not null,
 before_state jsonb not null default '{}'::jsonb check(jsonb_typeof(before_state)='object'),
 after_state jsonb not null default '{}'::jsonb check(jsonb_typeof(after_state)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.marketing_offer_policy_events enable row level security;
revoke all on own_business.marketing_offer_policy_events from public,anon,authenticated;
drop trigger if exists own_marketing_offer_events_immutable on own_business.marketing_offer_policy_events;
create trigger own_marketing_offer_events_immutable before update or delete
 on own_business.marketing_offer_policy_events for each row
 execute function private.prevent_own_customer_event_mutation();

create table if not exists own_business.marketing_offer_policy_requests (
 request_id uuid primary key,
 request_fingerprint text not null check(length(request_fingerprint)=32),
 policy_id uuid not null references own_business.marketing_offer_policies(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table own_business.marketing_offer_policy_requests enable row level security;
revoke all on own_business.marketing_offer_policy_requests from public,anon,authenticated;
drop trigger if exists own_marketing_offer_requests_immutable on own_business.marketing_offer_policy_requests;
create trigger own_marketing_offer_requests_immutable before update or delete
 on own_business.marketing_offer_policy_requests for each row
 execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_save_own_marketing_offer_policy(
 p_request_id uuid,p_policy_id uuid,p_expected_version bigint,p_kind text,p_name text,p_code text,
 p_policy jsonb,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_row own_business.marketing_offer_policies%rowtype;
 v_id uuid:=coalesce(p_policy_id,gen_random_uuid());
 v_code text:=nullif(upper(btrim(coalesce(p_code,''))),'');
 v_kind text:=lower(btrim(coalesce(p_kind,'')));
 v_fingerprint text;
 v_request own_business.marketing_offer_policy_requests%rowtype;
 v_before jsonb:='{}'::jsonb;
 v_after jsonb;
 v_next_version bigint;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing policy permission required' using errcode='42501'; end if;
 if p_request_id is null or (p_policy_id is not null and p_expected_version is null)
   or v_kind not in ('coupon','referral','loyalty')
   or length(btrim(coalesce(p_name,''))) not between 3 and 120
   or jsonb_typeof(p_policy)<>'object' or octet_length(p_policy::text)>12000
   or length(btrim(coalesce(p_reason,''))) not between 4 and 500
   or (v_kind='coupon' and (v_code is null or v_code !~ '^[A-Z0-9][A-Z0-9_-]{2,39}$'))
   or (v_kind<>'coupon' and v_code is not null) then
   raise exception 'Promotion policy fields are invalid' using errcode='22023';
 end if;
 -- Explicit, bounded configuration prevents unbounded or ambiguous discount rules.
 if v_kind='coupon' and (
   coalesce(p_policy->>'discount_type','') not in ('fixed_amount','percentage','free_shipping')
   or coalesce((p_policy->>'max_uses_per_customer')::integer,0) not between 1 and 100
   or coalesce((p_policy->>'max_uses_total')::integer,0) not between 1 and 1000000
   or coalesce((p_policy->>'budget_amount')::numeric,0)<=0
   or coalesce(p_policy->>'discount_value','') !~ '^[0-9]+(\\.[0-9]{1,2})? ) then raise exception 'Coupon caps, budget, channel or stacking rules are invalid' using errcode='22023'; end if;
 if v_kind='referral' and (
   coalesce((p_policy->>'max_referrals_per_referrer')::integer,0) not between 1 and 100
   or coalesce((p_policy->>'referrer_reward_amount')::numeric,0)<0
   or coalesce((p_policy->>'referee_reward_amount')::numeric,0)<0
   or coalesce((p_policy->>'block_self_referral')::boolean,false) is not true
   or coalesce((p_policy->>'require_verified_contacts')::boolean,false) is not true
   or coalesce((p_policy->>'qualifying_order_required')::boolean,false) is not true
 ) then raise exception 'Referral anti-abuse constraints are required' using errcode='22023'; end if;
 if v_kind='loyalty' and (
   coalesce(p_policy->>'earn_basis','') not in ('net_merchandise_amount','settled_order')
   or coalesce((p_policy->>'points_per_currency_unit')::numeric,0)<=0
   or coalesce((p_policy->>'max_redemption_percent')::numeric,0) not between 1 and 100
   or coalesce((p_policy->>'minimum_redemption_points')::integer,0)<1
   or coalesce((p_policy->>'points_expiry_days')::integer,0) not between 1 and 3650
 ) then raise exception 'Loyalty earning and redemption limits are invalid' using errcode='22023'; end if;

 v_fingerprint:=md5(jsonb_build_object('policy_id',p_policy_id,'expected_version',p_expected_version,
   'kind',v_kind,'name',btrim(p_name),'code',v_code,'policy',p_policy,'reason',btrim(p_reason),
   'actor',auth.uid())::text);
 perform pg_advisory_xact_lock(hashtextextended('own:offer-policy:'||p_request_id::text,0));
 select * into v_request from own_business.marketing_offer_policy_requests where request_id=p_request_id;
 if found then
   if v_request.request_fingerprint<>v_fingerprint then
     raise exception 'Policy request ID reused with different content' using errcode='23505';
   end if;
   select * into v_row from own_business.marketing_offer_policies where id=v_request.policy_id;
   return jsonb_build_object('id',v_row.id,'version',v_row.version,'status',v_row.status);
 end if;
 if p_policy_id is null then
   if p_expected_version is not null then raise exception 'New policy cannot have an expected version' using errcode='22023'; end if;
   insert into own_business.marketing_offer_policies(id,kind,name,code,policy,status,version,created_by,updated_by)
   values(v_id,v_kind,btrim(p_name),v_code,p_policy,'draft',1,auth.uid(),auth.uid());
   v_next_version:=1;
 else
   select * into v_row from own_business.marketing_offer_policies where id=p_policy_id for update;
   if not found or v_row.version<>p_expected_version or v_row.status not in ('draft','rejected') then
     raise exception 'Policy version is stale or policy is locked' using errcode='40001';
   end if;
   v_before:=to_jsonb(v_row);
   v_next_version:=v_row.version+1;
   update own_business.marketing_offer_policies set kind=v_kind,name=btrim(p_name),code=v_code,
     policy=p_policy,status='draft',version=v_next_version,submitted_by=null,submitted_at=null,
     updated_by=auth.uid(),updated_at=now() where id=p_policy_id;
 end if;
 select to_jsonb(p) into v_after from own_business.marketing_offer_policies p where p.id=v_id;
 insert into own_business.marketing_offer_policy_events(policy_id,event_type,actor_id,from_status,to_status,
   version,reason,before_state,after_state)
 values(v_id,case when p_policy_id is null then 'created' else 'updated' end,auth.uid(),
   case when p_policy_id is null then null else v_row.status end,'draft',v_next_version,btrim(p_reason),v_before,v_after);
 insert into own_business.marketing_offer_policy_requests(request_id,request_fingerprint,policy_id)
 values(p_request_id,v_fingerprint,v_id);
 return jsonb_build_object('id',v_id,'version',v_next_version,'status','draft');
end $$;

create or replace function private.admin_transition_own_marketing_offer_policy(
 p_policy_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.marketing_offer_policies%rowtype; v_action text:=lower(btrim(coalesce(p_action,'')));
 v_next text; v_before jsonb; v_after jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing policy permission required' using errcode='42501'; end if;
 if p_policy_id is null or p_expected_version is null or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
   raise exception 'Policy transition details are invalid' using errcode='22023';
 end if;
 select * into v_row from own_business.marketing_offer_policies where id=p_policy_id for update;
 if not found or v_row.version<>p_expected_version then raise exception 'Policy version is stale' using errcode='40001'; end if;
 v_before:=to_jsonb(v_row);
 case v_action
  when 'submit' then
   if v_row.status not in ('draft','rejected') then raise exception 'Only draft or rejected policies can be submitted' using errcode='23514'; end if;
   v_next:='in_review';
  when 'approve' then
   if not private.can_manage_finance() or v_row.status<>'in_review'
     or v_row.created_by=auth.uid() or v_row.updated_by=auth.uid() or v_row.submitted_by=auth.uid() then
     raise exception 'Independent finance-authorized approval is required' using errcode='42501';
   end if;
   v_next:='approved';
  when 'reject' then
   if not private.can_manage_finance() or v_row.status<>'in_review'
     or v_row.created_by=auth.uid() or v_row.updated_by=auth.uid() or v_row.submitted_by=auth.uid() then
     raise exception 'Independent finance-authorized review is required' using errcode='42501';
   end if;
   v_next:='rejected';
  when 'archive' then
   if v_row.status not in ('draft','rejected','approved') then raise exception 'Policy cannot be archived in this state' using errcode='23514'; end if;
   v_next:='archived';
  else raise exception 'Unknown policy action' using errcode='22023';
 end case;
 update own_business.marketing_offer_policies set status=v_next,version=version+1,updated_by=auth.uid(),
   updated_at=now(),submitted_by=case when v_action='submit' then auth.uid() else submitted_by end,
   submitted_at=case when v_action='submit' then now() else submitted_at end,
   approved_by=case when v_action='approve' then auth.uid() else approved_by end,
   approved_at=case when v_action='approve' then now() else approved_at end
 where id=p_policy_id;
 select to_jsonb(p) into v_after from own_business.marketing_offer_policies p where p.id=p_policy_id;
 insert into own_business.marketing_offer_policy_events(policy_id,event_type,actor_id,from_status,to_status,
   version,reason,before_state,after_state)
 values(p_policy_id,v_action,auth.uid(),v_row.status,v_next,v_row.version+1,btrim(p_reason),v_before,v_after);
 return jsonb_build_object('id',p_policy_id,'status',v_next,'version',v_row.version+1);
end $$;

create or replace function private.admin_list_own_marketing_offer_policies(
 p_kind text default 'all',p_query text default '',p_offset integer default 0,p_limit integer default 40
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb;v_total integer;v_kind text:=lower(btrim(coalesce(p_kind,'all')));
begin
 if not private.can_manage_orders() then raise exception 'Own marketing policy permission required' using errcode='42501'; end if;
 if v_kind not in ('all','coupon','referral','loyalty') or length(coalesce(p_query,''))>120
   or p_offset<0 or p_offset>10000 or p_limit not between 1 and 100 then
   raise exception 'Policy list filters are invalid' using errcode='22023';
 end if;
 select count(*)::integer into v_total from own_business.marketing_offer_policies p
 where (v_kind='all' or p.kind=v_kind) and (coalesce(p_query,'')='' or concat_ws(' ',p.name,p.code,p.kind,p.status) ilike '%'||btrim(p_query)||'%');
 select coalesce(jsonb_agg(to_jsonb(q) order by q.updated_at desc,q.id),'[]'::jsonb) into v_items
 from (select p.* from own_business.marketing_offer_policies p
   where (v_kind='all' or p.kind=v_kind) and (coalesce(p_query,'')='' or concat_ws(' ',p.name,p.code,p.kind,p.status) ilike '%'||btrim(p_query)||'%')
   order by p.updated_at desc,p.id offset p_offset limit p_limit) q;
 return jsonb_build_object('items',v_items,'total_count',v_total,'has_more',v_total>p_offset+p_limit);
end $$;

create or replace function private.admin_get_own_marketing_offer_policy(p_policy_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing policy permission required' using errcode='42501'; end if;
 select to_jsonb(p)||jsonb_build_object('events',coalesce((select jsonb_agg(jsonb_build_object(
   'event_type',e.event_type,'from_status',e.from_status,'to_status',e.to_status,'version',e.version,
   'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at,'before_state',e.before_state,'after_state',e.after_state)
   order by e.created_at desc,e.id desc) from (select e.* from own_business.marketing_offer_policy_events e
   where e.policy_id=p.id order by e.created_at desc,e.id desc limit 30) e),'[]'::jsonb),
   'event_total_count',(select count(*)::integer from own_business.marketing_offer_policy_events e where e.policy_id=p.id))
 into v_result from own_business.marketing_offer_policies p where p.id=p_policy_id;
 if v_result is null then raise exception 'Policy not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_save_own_marketing_offer_policy(uuid,uuid,bigint,text,text,text,jsonb,text),
 private.admin_transition_own_marketing_offer_policy(uuid,bigint,text,text),
 private.admin_list_own_marketing_offer_policies(text,text,integer,integer),
 private.admin_get_own_marketing_offer_policy(uuid) from public,anon,authenticated;
grant execute on function private.admin_save_own_marketing_offer_policy(uuid,uuid,bigint,text,text,text,jsonb,text),
 private.admin_transition_own_marketing_offer_policy(uuid,bigint,text,text),
 private.admin_list_own_marketing_offer_policies(text,text,integer,integer),
 private.admin_get_own_marketing_offer_policy(uuid) to authenticated;

create or replace function public.admin_save_own_marketing_offer_policy(
 p_request_id uuid,p_policy_id uuid,p_expected_version bigint,p_kind text,p_name text,p_code text,p_policy jsonb,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_marketing_offer_policy($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_transition_own_marketing_offer_policy(
 p_policy_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_marketing_offer_policy($1,$2,$3,$4) $$;
create or replace function public.admin_list_own_marketing_offer_policies(
 p_kind text default 'all',p_query text default '',p_offset integer default 0,p_limit integer default 40
) returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_marketing_offer_policies($1,$2,$3,$4) $$;
create or replace function public.admin_get_own_marketing_offer_policy(p_policy_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_marketing_offer_policy($1) $$;
revoke all on function public.admin_save_own_marketing_offer_policy(uuid,uuid,bigint,text,text,text,jsonb,text),
 public.admin_transition_own_marketing_offer_policy(uuid,bigint,text,text),
 public.admin_list_own_marketing_offer_policies(text,text,integer,integer),
 public.admin_get_own_marketing_offer_policy(uuid) from public,anon;
grant execute on function public.admin_save_own_marketing_offer_policy(uuid,uuid,bigint,text,text,text,jsonb,text),
 public.admin_transition_own_marketing_offer_policy(uuid,bigint,text,text),
 public.admin_list_own_marketing_offer_policies(text,text,integer,integer),
 public.admin_get_own_marketing_offer_policy(uuid) to authenticated;

comment on table own_business.marketing_offer_policies is
'Own Business coupon, referral and loyalty policy configuration with maker-checker approval. This registry does not issue codes, apply discounts, credit referral rewards or post loyalty points.';

   or (p_policy->>'discount_value')::numeric<=0
   or (p_policy->>'discount_type'='percentage' and (p_policy->>'discount_value')::numeric>100)
   or coalesce((p_policy->>'max_discount_amount')::numeric,0)<=0
   or coalesce((p_policy->>'budget_amount')::numeric,0)<(p_policy->>'max_discount_amount')::numeric
   or coalesce((p_policy->>'minimum_order_amount')::numeric,0)<0
   or coalesce(p_policy->>'stacking_policy','') not in ('none','non_coupon')
   or coalesce(jsonb_typeof(p_policy->'allowed_channels')<>'array',true)
   or case when jsonb_typeof(p_policy->'allowed_channels')='array'
      then jsonb_array_length(p_policy->'allowed_channels') not between 1 and 5 else true end
   or case when jsonb_typeof(p_policy->'allowed_channels')='array'
      then exists(select 1 from jsonb_array_elements_text(p_policy->'allowed_channels') channel
        where channel not in ('website','app','social','messaging','offline')) else true end
 ) then raise exception 'Coupon caps, budget, channel or stacking rules are invalid' using errcode='22023'; end if;
 if v_kind='referral' and (
   coalesce((p_policy->>'max_referrals_per_referrer')::integer,0) not between 1 and 100
   or coalesce((p_policy->>'referrer_reward_amount')::numeric,0)<0
   or coalesce((p_policy->>'referee_reward_amount')::numeric,0)<0
   or coalesce((p_policy->>'block_self_referral')::boolean,false) is not true
   or coalesce((p_policy->>'require_verified_contacts')::boolean,false) is not true
   or coalesce((p_policy->>'qualifying_order_required')::boolean,false) is not true
 ) then raise exception 'Referral anti-abuse constraints are required' using errcode='22023'; end if;
 if v_kind='loyalty' and (
   coalesce(p_policy->>'earn_basis','') not in ('net_merchandise_amount','settled_order')
   or coalesce((p_policy->>'points_per_currency_unit')::numeric,0)<=0
   or coalesce((p_policy->>'max_redemption_percent')::numeric,0) not between 1 and 100
   or coalesce((p_policy->>'minimum_redemption_points')::integer,0)<1
   or coalesce((p_policy->>'points_expiry_days')::integer,0) not between 1 and 3650
 ) then raise exception 'Loyalty earning and redemption limits are invalid' using errcode='22023'; end if;

 v_fingerprint:=md5(jsonb_build_object('policy_id',p_policy_id,'expected_version',p_expected_version,
   'kind',v_kind,'name',btrim(p_name),'code',v_code,'policy',p_policy,'reason',btrim(p_reason),
   'actor',auth.uid())::text);
 perform pg_advisory_xact_lock(hashtextextended('own:offer-policy:'||p_request_id::text,0));
 select * into v_request from own_business.marketing_offer_policy_requests where request_id=p_request_id;
 if found then
   if v_request.request_fingerprint<>v_fingerprint then
     raise exception 'Policy request ID reused with different content' using errcode='23505';
   end if;
   select * into v_row from own_business.marketing_offer_policies where id=v_request.policy_id;
   return jsonb_build_object('id',v_row.id,'version',v_row.version,'status',v_row.status);
 end if;
 if p_policy_id is null then
   if p_expected_version is not null then raise exception 'New policy cannot have an expected version' using errcode='22023'; end if;
   insert into own_business.marketing_offer_policies(id,kind,name,code,policy,status,version,created_by,updated_by)
   values(v_id,v_kind,btrim(p_name),v_code,p_policy,'draft',1,auth.uid(),auth.uid());
   v_next_version:=1;
 else
   select * into v_row from own_business.marketing_offer_policies where id=p_policy_id for update;
   if not found or v_row.version<>p_expected_version or v_row.status not in ('draft','rejected') then
     raise exception 'Policy version is stale or policy is locked' using errcode='40001';
   end if;
   v_before:=to_jsonb(v_row);
   v_next_version:=v_row.version+1;
   update own_business.marketing_offer_policies set kind=v_kind,name=btrim(p_name),code=v_code,
     policy=p_policy,status='draft',version=v_next_version,submitted_by=null,submitted_at=null,
     updated_by=auth.uid(),updated_at=now() where id=p_policy_id;
 end if;
 select to_jsonb(p) into v_after from own_business.marketing_offer_policies p where p.id=v_id;
 insert into own_business.marketing_offer_policy_events(policy_id,event_type,actor_id,from_status,to_status,
   version,reason,before_state,after_state)
 values(v_id,case when p_policy_id is null then 'created' else 'updated' end,auth.uid(),
   case when p_policy_id is null then null else v_row.status end,'draft',v_next_version,btrim(p_reason),v_before,v_after);
 insert into own_business.marketing_offer_policy_requests(request_id,request_fingerprint,policy_id)
 values(p_request_id,v_fingerprint,v_id);
 return jsonb_build_object('id',v_id,'version',v_next_version,'status','draft');
end $$;

create or replace function private.admin_transition_own_marketing_offer_policy(
 p_policy_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.marketing_offer_policies%rowtype; v_action text:=lower(btrim(coalesce(p_action,'')));
 v_next text; v_before jsonb; v_after jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing policy permission required' using errcode='42501'; end if;
 if p_policy_id is null or p_expected_version is null or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
   raise exception 'Policy transition details are invalid' using errcode='22023';
 end if;
 select * into v_row from own_business.marketing_offer_policies where id=p_policy_id for update;
 if not found or v_row.version<>p_expected_version then raise exception 'Policy version is stale' using errcode='40001'; end if;
 v_before:=to_jsonb(v_row);
 case v_action
  when 'submit' then
   if v_row.status not in ('draft','rejected') then raise exception 'Only draft or rejected policies can be submitted' using errcode='23514'; end if;
   v_next:='in_review';
  when 'approve' then
   if not private.can_manage_finance() or v_row.status<>'in_review'
     or v_row.created_by=auth.uid() or v_row.updated_by=auth.uid() or v_row.submitted_by=auth.uid() then
     raise exception 'Independent finance-authorized approval is required' using errcode='42501';
   end if;
   v_next:='approved';
  when 'reject' then
   if not private.can_manage_finance() or v_row.status<>'in_review'
     or v_row.created_by=auth.uid() or v_row.updated_by=auth.uid() or v_row.submitted_by=auth.uid() then
     raise exception 'Independent finance-authorized review is required' using errcode='42501';
   end if;
   v_next:='rejected';
  when 'archive' then
   if v_row.status not in ('draft','rejected','approved') then raise exception 'Policy cannot be archived in this state' using errcode='23514'; end if;
   v_next:='archived';
  else raise exception 'Unknown policy action' using errcode='22023';
 end case;
 update own_business.marketing_offer_policies set status=v_next,version=version+1,updated_by=auth.uid(),
   updated_at=now(),submitted_by=case when v_action='submit' then auth.uid() else submitted_by end,
   submitted_at=case when v_action='submit' then now() else submitted_at end,
   approved_by=case when v_action='approve' then auth.uid() else approved_by end,
   approved_at=case when v_action='approve' then now() else approved_at end
 where id=p_policy_id;
 select to_jsonb(p) into v_after from own_business.marketing_offer_policies p where p.id=p_policy_id;
 insert into own_business.marketing_offer_policy_events(policy_id,event_type,actor_id,from_status,to_status,
   version,reason,before_state,after_state)
 values(p_policy_id,v_action,auth.uid(),v_row.status,v_next,v_row.version+1,btrim(p_reason),v_before,v_after);
 return jsonb_build_object('id',p_policy_id,'status',v_next,'version',v_row.version+1);
end $$;

create or replace function private.admin_list_own_marketing_offer_policies(
 p_kind text default 'all',p_query text default '',p_offset integer default 0,p_limit integer default 40
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb;v_total integer;v_kind text:=lower(btrim(coalesce(p_kind,'all')));
begin
 if not private.can_manage_orders() then raise exception 'Own marketing policy permission required' using errcode='42501'; end if;
 if v_kind not in ('all','coupon','referral','loyalty') or length(coalesce(p_query,''))>120
   or p_offset<0 or p_offset>10000 or p_limit not between 1 and 100 then
   raise exception 'Policy list filters are invalid' using errcode='22023';
 end if;
 select count(*)::integer into v_total from own_business.marketing_offer_policies p
 where (v_kind='all' or p.kind=v_kind) and (coalesce(p_query,'')='' or concat_ws(' ',p.name,p.code,p.kind,p.status) ilike '%'||btrim(p_query)||'%');
 select coalesce(jsonb_agg(to_jsonb(q) order by q.updated_at desc,q.id),'[]'::jsonb) into v_items
 from (select p.* from own_business.marketing_offer_policies p
   where (v_kind='all' or p.kind=v_kind) and (coalesce(p_query,'')='' or concat_ws(' ',p.name,p.code,p.kind,p.status) ilike '%'||btrim(p_query)||'%')
   order by p.updated_at desc,p.id offset p_offset limit p_limit) q;
 return jsonb_build_object('items',v_items,'total_count',v_total,'has_more',v_total>p_offset+p_limit);
end $$;

create or replace function private.admin_get_own_marketing_offer_policy(p_policy_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing policy permission required' using errcode='42501'; end if;
 select to_jsonb(p)||jsonb_build_object('events',coalesce((select jsonb_agg(jsonb_build_object(
   'event_type',e.event_type,'from_status',e.from_status,'to_status',e.to_status,'version',e.version,
   'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at,'before_state',e.before_state,'after_state',e.after_state)
   order by e.created_at desc,e.id desc) from (select e.* from own_business.marketing_offer_policy_events e
   where e.policy_id=p.id order by e.created_at desc,e.id desc limit 30) e),'[]'::jsonb),
   'event_total_count',(select count(*)::integer from own_business.marketing_offer_policy_events e where e.policy_id=p.id))
 into v_result from own_business.marketing_offer_policies p where p.id=p_policy_id;
 if v_result is null then raise exception 'Policy not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_save_own_marketing_offer_policy(uuid,uuid,bigint,text,text,text,jsonb,text),
 private.admin_transition_own_marketing_offer_policy(uuid,bigint,text,text),
 private.admin_list_own_marketing_offer_policies(text,text,integer,integer),
 private.admin_get_own_marketing_offer_policy(uuid) from public,anon,authenticated;
grant execute on function private.admin_save_own_marketing_offer_policy(uuid,uuid,bigint,text,text,text,jsonb,text),
 private.admin_transition_own_marketing_offer_policy(uuid,bigint,text,text),
 private.admin_list_own_marketing_offer_policies(text,text,integer,integer),
 private.admin_get_own_marketing_offer_policy(uuid) to authenticated;

create or replace function public.admin_save_own_marketing_offer_policy(
 p_request_id uuid,p_policy_id uuid,p_expected_version bigint,p_kind text,p_name text,p_code text,p_policy jsonb,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_marketing_offer_policy($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_transition_own_marketing_offer_policy(
 p_policy_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_marketing_offer_policy($1,$2,$3,$4) $$;
create or replace function public.admin_list_own_marketing_offer_policies(
 p_kind text default 'all',p_query text default '',p_offset integer default 0,p_limit integer default 40
) returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_marketing_offer_policies($1,$2,$3,$4) $$;
create or replace function public.admin_get_own_marketing_offer_policy(p_policy_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_marketing_offer_policy($1) $$;
revoke all on function public.admin_save_own_marketing_offer_policy(uuid,uuid,bigint,text,text,text,jsonb,text),
 public.admin_transition_own_marketing_offer_policy(uuid,bigint,text,text),
 public.admin_list_own_marketing_offer_policies(text,text,integer,integer),
 public.admin_get_own_marketing_offer_policy(uuid) from public,anon;
grant execute on function public.admin_save_own_marketing_offer_policy(uuid,uuid,bigint,text,text,text,jsonb,text),
 public.admin_transition_own_marketing_offer_policy(uuid,bigint,text,text),
 public.admin_list_own_marketing_offer_policies(text,text,integer,integer),
 public.admin_get_own_marketing_offer_policy(uuid) to authenticated;

comment on table own_business.marketing_offer_policies is
'Own Business coupon, referral and loyalty policy configuration with maker-checker approval. This registry does not issue codes, apply discounts, credit referral rewards or post loyalty points.';
