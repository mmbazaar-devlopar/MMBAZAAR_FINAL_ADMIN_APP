-- Own stale-order follow-up policy and read-only eligibility preview.
-- No cart source exists in this repository, so this covers canonical Own orders only.
-- This migration never queues or sends a customer notification.

create table if not exists own_business.stale_order_followup_policies (
  id uuid primary key default gen_random_uuid(),
  name text not null check(length(btrim(name)) between 3 and 120),
  minimum_days_without_progress integer not null check(minimum_days_without_progress between 1 and 3650),
  frequency_window_days integer not null check(frequency_window_days between 1 and 90),
  max_customer_messages_per_window integer not null check(max_customer_messages_per_window between 1 and 20),
  allowed_channels text[] not null check(
    cardinality(allowed_channels) between 1 and 4
    and allowed_channels <@ array['email','sms','whatsapp','push']::text[]
  ),
  status text not null default 'draft' check(status in ('draft','in_review','approved','rejected','archived')),
  version bigint not null default 1 check(version>0),
  created_by uuid not null references auth.users(id),
  updated_by uuid not null references auth.users(id),
  submitted_by uuid references auth.users(id),
  approved_by uuid references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  submitted_at timestamptz,
  approved_at timestamptz
);
create index if not exists own_stale_order_followup_policy_status_idx
  on own_business.stale_order_followup_policies(status,updated_at desc);
alter table own_business.stale_order_followup_policies enable row level security;
revoke all on own_business.stale_order_followup_policies from public,anon,authenticated;

create table if not exists own_business.stale_order_followup_policy_events (
  id bigint generated always as identity primary key,
  policy_id uuid not null references own_business.stale_order_followup_policies(id) on delete restrict,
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
alter table own_business.stale_order_followup_policy_events enable row level security;
revoke all on own_business.stale_order_followup_policy_events from public,anon,authenticated;
drop trigger if exists own_stale_order_followup_policy_events_immutable on own_business.stale_order_followup_policy_events;
create trigger own_stale_order_followup_policy_events_immutable before update or delete
on own_business.stale_order_followup_policy_events for each row
execute function private.prevent_own_customer_event_mutation();

create table if not exists own_business.stale_order_followup_policy_requests (
  request_id uuid primary key,
  request_fingerprint text not null check(length(request_fingerprint)=32),
  policy_id uuid not null references own_business.stale_order_followup_policies(id) on delete restrict,
  created_at timestamptz not null default now()
);
alter table own_business.stale_order_followup_policy_requests enable row level security;
revoke all on own_business.stale_order_followup_policy_requests from public,anon,authenticated;
drop trigger if exists own_stale_order_followup_policy_requests_immutable on own_business.stale_order_followup_policy_requests;
create trigger own_stale_order_followup_policy_requests_immutable before update or delete
on own_business.stale_order_followup_policy_requests for each row
execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_save_own_stale_order_followup_policy(
  p_request_id uuid,p_policy_id uuid,p_expected_version bigint,p_name text,
  p_minimum_days_without_progress integer,p_frequency_window_days integer,
  p_max_customer_messages_per_window integer,p_allowed_channels jsonb,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_id uuid:=coalesce(p_policy_id,gen_random_uuid());
  v_channels text[];
  v_fingerprint text;
  v_request own_business.stale_order_followup_policy_requests%rowtype;
  v_row own_business.stale_order_followup_policies%rowtype;
  v_before jsonb:='{}'::jsonb;
  v_after jsonb;
  v_version bigint;
begin
  if not private.can_manage_orders() then raise exception 'Own order follow-up policy permission required' using errcode='42501'; end if;
  if p_request_id is null or (p_policy_id is not null and p_expected_version is null)
    or length(btrim(coalesce(p_name,''))) not between 3 and 120
    or p_minimum_days_without_progress not between 1 and 3650
    or p_frequency_window_days not between 1 and 90
    or p_max_customer_messages_per_window not between 1 and 20
    or coalesce(jsonb_typeof(p_allowed_channels)<>'array',true)
    or case when jsonb_typeof(p_allowed_channels)='array'
      then jsonb_array_length(p_allowed_channels) not between 1 and 4 else true end
    or case when jsonb_typeof(p_allowed_channels)='array'
      then exists(select 1 from jsonb_array_elements_text(p_allowed_channels) c
        where c not in ('email','sms','whatsapp','push')) else true end
    or case when jsonb_typeof(p_allowed_channels)='array'
      then (select count(*) from jsonb_array_elements_text(p_allowed_channels))
        <> (select count(distinct c) from jsonb_array_elements_text(p_allowed_channels) c)
      else true end
    or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
    raise exception 'Stale-order follow-up policy fields are invalid' using errcode='22023';
  end if;
  select array_agg(c order by c) into v_channels from jsonb_array_elements_text(p_allowed_channels) c;
  v_fingerprint:=md5(jsonb_build_object(
    'policy_id',p_policy_id,'expected_version',p_expected_version,'name',btrim(p_name),
    'minimum_days_without_progress',p_minimum_days_without_progress,
    'frequency_window_days',p_frequency_window_days,
    'max_customer_messages_per_window',p_max_customer_messages_per_window,
    'allowed_channels',v_channels,'reason',btrim(p_reason),'actor',auth.uid())::text);
  perform pg_advisory_xact_lock(hashtextextended('own:stale-order-followup-request:'||p_request_id::text,0));
  select * into v_request from own_business.stale_order_followup_policy_requests where request_id=p_request_id;
  if found then
    if v_request.request_fingerprint<>v_fingerprint then
      raise exception 'Stale-order follow-up request ID reused with different content' using errcode='23505';
    end if;
    select * into v_row from own_business.stale_order_followup_policies where id=v_request.policy_id;
    return jsonb_build_object('id',v_row.id,'version',v_row.version,'status',v_row.status);
  end if;

  if p_policy_id is null then
    if p_expected_version is not null then raise exception 'New follow-up policy cannot have an expected version' using errcode='22023'; end if;
    insert into own_business.stale_order_followup_policies(
      id,name,minimum_days_without_progress,frequency_window_days,max_customer_messages_per_window,
      allowed_channels,status,version,created_by,updated_by
    ) values(
      v_id,btrim(p_name),p_minimum_days_without_progress,p_frequency_window_days,
      p_max_customer_messages_per_window,v_channels,'draft',1,auth.uid(),auth.uid()
    );
    v_version:=1;
  else
    select * into v_row from own_business.stale_order_followup_policies where id=p_policy_id for update;
    if not found or v_row.version<>p_expected_version or v_row.status not in ('draft','rejected') then
      raise exception 'Follow-up policy version is stale or policy is locked' using errcode='40001';
    end if;
    v_before:=to_jsonb(v_row);
    v_version:=v_row.version+1;
    update own_business.stale_order_followup_policies set
      name=btrim(p_name),minimum_days_without_progress=p_minimum_days_without_progress,
      frequency_window_days=p_frequency_window_days,
      max_customer_messages_per_window=p_max_customer_messages_per_window,
      allowed_channels=v_channels,status='draft',version=v_version,
      submitted_by=null,submitted_at=null,updated_by=auth.uid(),updated_at=now()
    where id=p_policy_id;
  end if;
  select to_jsonb(p) into v_after from own_business.stale_order_followup_policies p where p.id=v_id;
  insert into own_business.stale_order_followup_policy_events(
    policy_id,event_type,actor_id,from_status,to_status,version,reason,before_state,after_state
  ) values(v_id,case when p_policy_id is null then 'created' else 'updated' end,
    auth.uid(),case when p_policy_id is null then null else v_row.status end,
    'draft',v_version,btrim(p_reason),v_before,v_after);
  insert into own_business.stale_order_followup_policy_requests(request_id,request_fingerprint,policy_id)
  values(p_request_id,v_fingerprint,v_id);
  return jsonb_build_object('id',v_id,'version',v_version,'status','draft');
end;
$$;

create or replace function private.admin_transition_own_stale_order_followup_policy(
  p_policy_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_row own_business.stale_order_followup_policies%rowtype;
  v_action text:=lower(btrim(coalesce(p_action,'')));
  v_next text;
  v_before jsonb;
  v_after jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Own order follow-up policy permission required' using errcode='42501'; end if;
  if p_policy_id is null or p_expected_version is null
    or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
    raise exception 'Follow-up policy transition details are invalid' using errcode='22023';
  end if;
  select * into v_row from own_business.stale_order_followup_policies where id=p_policy_id for update;
  if not found or v_row.version<>p_expected_version then raise exception 'Follow-up policy version is stale' using errcode='40001'; end if;
  v_before:=to_jsonb(v_row);
  case v_action
    when 'submit' then
      if v_row.status not in ('draft','rejected') then raise exception 'Only draft or rejected follow-up policies can be submitted' using errcode='23514'; end if;
      v_next:='in_review';
    when 'approve' then
      if not private.can_manage_finance() or v_row.status<>'in_review'
        or v_row.created_by=auth.uid() or v_row.updated_by=auth.uid() or v_row.submitted_by=auth.uid() then
        raise exception 'Independent finance-authorized follow-up policy approval is required' using errcode='42501';
      end if;
      v_next:='approved';
    when 'reject' then
      if not private.can_manage_finance() or v_row.status<>'in_review'
        or v_row.created_by=auth.uid() or v_row.updated_by=auth.uid() or v_row.submitted_by=auth.uid() then
        raise exception 'Independent finance-authorized follow-up policy review is required' using errcode='42501';
      end if;
      v_next:='rejected';
    when 'archive' then
      if v_row.status not in ('draft','rejected','approved') then raise exception 'Follow-up policy cannot be archived in this state' using errcode='23514'; end if;
      v_next:='archived';
    else raise exception 'Unknown follow-up policy action' using errcode='22023';
  end case;
  update own_business.stale_order_followup_policies set
    status=v_next,version=version+1,updated_by=auth.uid(),updated_at=now(),
    submitted_by=case when v_action='submit' then auth.uid() else submitted_by end,
    submitted_at=case when v_action='submit' then now() else submitted_at end,
    approved_by=case when v_action='approve' then auth.uid() else approved_by end,
    approved_at=case when v_action='approve' then now() else approved_at end
  where id=p_policy_id;
  select to_jsonb(p) into v_after from own_business.stale_order_followup_policies p where p.id=p_policy_id;
  insert into own_business.stale_order_followup_policy_events(
    policy_id,event_type,actor_id,from_status,to_status,version,reason,before_state,after_state
  ) values(p_policy_id,v_action,auth.uid(),v_row.status,v_next,v_row.version+1,btrim(p_reason),v_before,v_after);
  return jsonb_build_object('id',p_policy_id,'status',v_next,'version',v_row.version+1);
end;
$$;

create or replace function private.admin_list_own_stale_order_followup_policies(
  p_status text default 'all',p_offset integer default 0,p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb;v_total integer;
begin
  if not private.can_manage_orders() then raise exception 'Own order follow-up policy permission required' using errcode='42501'; end if;
  if p_status not in ('all','draft','in_review','approved','rejected','archived')
    or p_offset<0 or p_limit not between 1 and 100 then
    raise exception 'Follow-up policy list filter is invalid' using errcode='22023';
  end if;
  select count(*)::integer into v_total from own_business.stale_order_followup_policies p
    where p_status='all' or p.status=p_status;
  select coalesce(jsonb_agg(to_jsonb(q)||jsonb_build_object(
    'events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc)
      from (select e.* from own_business.stale_order_followup_policy_events e
        where e.policy_id=q.id order by e.created_at desc,e.id desc limit 20) e),'[]'::jsonb)
  ) order by q.updated_at desc,q.id desc),'[]'::jsonb) into v_items
  from (select p.* from own_business.stale_order_followup_policies p
    where p_status='all' or p.status=p_status
    order by p.updated_at desc,p.id desc offset p_offset limit p_limit) q;
  return jsonb_build_object('items',v_items,'total_count',v_total,'has_more',v_total>p_offset+p_limit);
end;
$$;

create or replace function private.admin_preview_own_stale_order_followup(
  p_policy_id uuid,p_customer_key text,p_channel text
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_policy own_business.stale_order_followup_policies%rowtype;
  v_order own_business.orders%rowtype;
  v_order_status text;
  v_lifecycle_created_at timestamptz;
  v_lifecycle_updated_at timestamptz;
  v_last_event_at timestamptz;
  v_last_activity_at timestamptz;
  v_is_own boolean:=false;
  v_consent own_business.customer_consent_events%rowtype;
  v_message_count integer:=0;
  v_last_message_at timestamptz;
  v_days_since_activity integer;
  v_eligible boolean:=false;
  v_reason text:='eligible';
begin
  if not private.can_manage_orders() then raise exception 'Own order follow-up preview permission required' using errcode='42501'; end if;
  if p_policy_id is null or nullif(btrim(coalesce(p_customer_key,'')),'') is null
    or p_channel is null or p_channel not in ('email','sms','whatsapp','push') then
    raise exception 'Follow-up policy, customer identity and channel are required' using errcode='22023';
  end if;
  select * into v_policy from own_business.stale_order_followup_policies
    where id=p_policy_id and status='approved';
  if not found then raise exception 'Only an approved Own follow-up policy can be previewed' using errcode='23514'; end if;
  if not p_channel=any(v_policy.allowed_channels) then
    return jsonb_build_object('eligible',false,'status','channel_not_allowed',
      'reason','Selected channel is not allowed by the approved follow-up policy.');
  end if;
  if not private.own_customer_key_exists(p_customer_key) then
    raise exception 'Own customer identity not found' using errcode='P0002';
  end if;

  select * into v_order from own_business.orders o
    where private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
    order by o.created_at desc,o.id desc limit 1;
  if not found then
    return jsonb_build_object('eligible',false,'status','no_own_order','reason','No canonical Own order was found.');
  end if;

  v_is_own:=case when jsonb_typeof(v_order.items)='array'
    then jsonb_array_length(v_order.items)>0
      and (select count(*) from own_business.order_items oi where oi.order_id=v_order.id)=jsonb_array_length(v_order.items)
    else false end
    and not exists(
      select 1 from own_business.order_items oi
      left join own_business.products p on p.id=oi.product_id
      where oi.order_id=v_order.id
        and (oi.source_owner is distinct from 'own' or oi.quantity_snapshot is null or oi.quantity_snapshot<=0
          or p.id is null or p.supplier_id is distinct from 'own' or p.supplier_product_id is not null)
    );

  select l.current_status,l.created_at,l.updated_at
    into v_order_status,v_lifecycle_created_at,v_lifecycle_updated_at
  from own_business.order_lifecycle l where l.order_id=v_order.id;
  if not found then
    v_reason:='order_lifecycle_missing';
  elsif not v_is_own then
    v_reason:='mixed_or_incomplete_own_order';
  elsif v_order_status not in ('pending','confirmed') then
    v_reason:='order_not_open_for_followup';
  else
    select max(e.created_at) into v_last_event_at
      from own_business.order_lifecycle_events e where e.order_id=v_order.id;
    v_last_activity_at:=greatest(
      coalesce(v_lifecycle_updated_at,v_lifecycle_created_at,v_order.created_at),
      coalesce(v_last_event_at,v_order.created_at)
    );
    if v_last_activity_at>now() then
      v_reason:='activity_timestamp_invalid';
    else
      v_days_since_activity:=floor(extract(epoch from (now()-v_last_activity_at))/86400)::integer;
    end if;
  end if;

  select * into v_consent from own_business.customer_consent_events ce
    where private.resolve_own_customer_key(ce.customer_key)=private.resolve_own_customer_key(p_customer_key)
      and ce.channel=p_channel
    order by ce.created_at desc,ce.id desc limit 1;
  select count(*)::integer,max(o.created_at) into v_message_count,v_last_message_at
    from own_business.support_notification_outbox o
    where private.resolve_own_customer_key(o.customer_key)=private.resolve_own_customer_key(p_customer_key)
      and o.channel=p_channel
      and o.created_at>=now()-make_interval(days=>v_policy.frequency_window_days);

  if v_reason<>'eligible' then null;
  elsif v_days_since_activity<v_policy.minimum_days_without_progress then v_reason:='minimum_days_not_elapsed';
  elsif v_consent.id is null or not v_consent.granted then v_reason:='channel_consent_missing_or_revoked';
  elsif v_message_count>=v_policy.max_customer_messages_per_window then v_reason:='customer_message_frequency_cap_reached';
  else v_eligible:=true;
  end if;

  return jsonb_build_object(
    'eligible',v_eligible,'status',case when v_eligible then 'eligible_preview_only' else v_reason end,
    'reason',v_reason,'policy_id',v_policy.id,'policy_name',v_policy.name,'policy_version',v_policy.version,
    'customer_key',p_customer_key,'channel',p_channel,
    'minimum_days_without_progress',v_policy.minimum_days_without_progress,
    'frequency_window_days',v_policy.frequency_window_days,
    'max_customer_messages_per_window',v_policy.max_customer_messages_per_window,
    'customer_messages_in_window',v_message_count,'last_customer_message_at',v_last_message_at,
    'last_order_id',v_order.id,'last_order_status',v_order_status,
    'last_activity_at',v_last_activity_at,'days_since_last_activity',v_days_since_activity,
    'latest_channel_consent',case when v_consent.id is null then null else jsonb_build_object(
      'consent_event_id',v_consent.id,'granted',v_consent.granted,'created_at',v_consent.created_at) end,
    'execution_status','not_enqueued_preview_only'
  );
end;
$$;

revoke all on function private.admin_save_own_stale_order_followup_policy(uuid,uuid,bigint,text,integer,integer,integer,jsonb,text),
  private.admin_transition_own_stale_order_followup_policy(uuid,bigint,text,text),
  private.admin_list_own_stale_order_followup_policies(text,integer,integer),
  private.admin_preview_own_stale_order_followup(uuid,text,text)
from public,anon,authenticated;
grant execute on function private.admin_save_own_stale_order_followup_policy(uuid,uuid,bigint,text,integer,integer,integer,jsonb,text),
  private.admin_transition_own_stale_order_followup_policy(uuid,bigint,text,text),
  private.admin_list_own_stale_order_followup_policies(text,integer,integer),
  private.admin_preview_own_stale_order_followup(uuid,text,text)
to authenticated;

create or replace function public.admin_save_own_stale_order_followup_policy(
 p_request_id uuid,p_policy_id uuid,p_expected_version bigint,p_name text,
 p_minimum_days_without_progress integer,p_frequency_window_days integer,
 p_max_customer_messages_per_window integer,p_allowed_channels jsonb,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_stale_order_followup_policy($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;

create or replace function public.admin_transition_own_stale_order_followup_policy(
 p_policy_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_stale_order_followup_policy($1,$2,$3,$4) $$;

create or replace function public.admin_list_own_stale_order_followup_policies(
 p_status text default 'all',p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_stale_order_followup_policies($1,$2,$3) $$;

create or replace function public.admin_preview_own_stale_order_followup(
 p_policy_id uuid,p_customer_key text,p_channel text
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_preview_own_stale_order_followup($1,$2,$3) $$;

revoke all on function public.admin_save_own_stale_order_followup_policy(uuid,uuid,bigint,text,integer,integer,integer,jsonb,text),
  public.admin_transition_own_stale_order_followup_policy(uuid,bigint,text,text),
  public.admin_list_own_stale_order_followup_policies(text,integer,integer),
  public.admin_preview_own_stale_order_followup(uuid,text,text)
from public,anon;
grant execute on function public.admin_save_own_stale_order_followup_policy(uuid,uuid,bigint,text,integer,integer,integer,jsonb,text),
  public.admin_transition_own_stale_order_followup_policy(uuid,bigint,text,text),
  public.admin_list_own_stale_order_followup_policies(text,integer,integer),
  public.admin_preview_own_stale_order_followup(uuid,text,text)
to authenticated;

comment on table own_business.stale_order_followup_policies is
'Approved Own-only stale-order follow-up thresholds and contact frequency caps. This covers canonical orders only, not abandoned carts; configuration does not deliver messages.';
comment on function public.admin_preview_own_stale_order_followup(uuid,text,text) is
'Read-only Own stale-order follow-up eligibility preview using latest canonical order progress, latest channel consent and customer notification frequency; never enqueues or sends.';
