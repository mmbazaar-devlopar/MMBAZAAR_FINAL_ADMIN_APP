-- Own Business-owned business identity/contact settings with optimistic versioning and immutable audit history.
-- Locale/timezone/theme remain owned by the existing scoped settings contract.
create table if not exists private.own_business_profile_settings (
  profile_key text primary key default 'own' check(profile_key='own'),
  display_name text not null check(length(btrim(display_name)) between 2 and 120),
  legal_name text not null default '' check(length(legal_name)<=160),
  support_email text not null default '' check(
    support_email='' or (length(support_email)<=254 and support_email ~* '^[A-Z0-9.!#$%&''*+/=?^_`{|}~-]+@[A-Z0-9.-]+\.[A-Z]{2,}$')
  ),
  support_phone text not null default '' check(
    support_phone='' or (length(support_phone) between 7 and 24 and support_phone ~ '^[0-9+() .-]+$')
  ),
  business_address text not null default '' check(length(business_address)<=500),
  website_url text not null default '' check(
    website_url='' or (length(website_url)<=500 and website_url ~* '^https://[A-Z0-9.-]+(:[0-9]{1,5})?(/[^[:space:]]*)?$')
  ),
  version bigint not null default 1 check(version>0),
  created_by uuid not null references auth.users(id) on delete restrict,
  updated_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table private.own_business_profile_settings enable row level security;
revoke all on private.own_business_profile_settings from public,anon,authenticated;

create table if not exists private.own_business_profile_setting_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  previous_version bigint not null check(previous_version>=0),
  next_version bigint not null check(next_version>previous_version),
  previous_value jsonb,
  next_value jsonb not null check(jsonb_typeof(next_value)='object'),
  reason text not null check(length(btrim(reason)) between 3 and 500),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists own_business_profile_setting_events_created_idx
  on private.own_business_profile_setting_events(created_at desc,id desc);
alter table private.own_business_profile_setting_events enable row level security;
revoke all on private.own_business_profile_setting_events from public,anon,authenticated;

create or replace function private.prevent_own_business_profile_setting_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Own Business profile setting events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_business_profile_setting_event_mutation() from public,anon,authenticated;
drop trigger if exists own_business_profile_setting_events_immutable on private.own_business_profile_setting_events;
create trigger own_business_profile_setting_events_immutable before update or delete
on private.own_business_profile_setting_events for each row
execute function private.prevent_own_business_profile_setting_event_mutation();

create or replace function private.admin_get_own_business_profile_settings()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_profile jsonb; v_history jsonb;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Business settings permission required' using errcode='42501';
  end if;
  select jsonb_build_object(
    'display_name',display_name,'legal_name',legal_name,
    'support_email',support_email,'support_phone',support_phone,
    'business_address',business_address,'website_url',website_url,
    'version',version,'created_at',created_at,'updated_at',updated_at,
    'created_by',created_by,'updated_by',updated_by
  ) into v_profile
  from private.own_business_profile_settings where profile_key='own';
  select coalesce(jsonb_agg(jsonb_build_object(
    'event_id',e.id,'previous_version',e.previous_version,'next_version',e.next_version,
    'previous_value',e.previous_value,'next_value',e.next_value,
    'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at
  ) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_history
  from (select * from private.own_business_profile_setting_events
    order by created_at desc,id desc limit 50) e;
  return jsonb_build_object('scope','own','profile',v_profile,'history',v_history);
end $$;

create or replace function private.admin_upsert_own_business_profile_settings(
  p_request_id uuid,
  p_expected_version bigint,
  p_display_name text,
  p_legal_name text,
  p_support_email text,
  p_support_phone text,
  p_business_address text,
  p_website_url text,
  p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_current private.own_business_profile_settings%rowtype;
  v_existing private.own_business_profile_setting_events%rowtype;
  v_next jsonb;
  v_previous jsonb;
  v_fingerprint text;
  v_next_version bigint;
  v_event_id uuid;
  v_saved_profile jsonb;
  v_display text:=btrim(coalesce(p_display_name,''));
  v_legal text:=btrim(coalesce(p_legal_name,''));
  v_email text:=lower(btrim(coalesce(p_support_email,'')));
  v_phone text:=btrim(coalesce(p_support_phone,''));
  v_address text:=btrim(coalesce(p_business_address,''));
  v_website text:=btrim(coalesce(p_website_url,''));
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_staff() then
    raise exception 'Own Business settings permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_expected_version is null or p_expected_version<0 then
    raise exception 'Own Business profile request is invalid' using errcode='22023';
  end if;
  if length(v_display) not between 2 and 120 or length(v_legal)>160 or length(v_address)>500 or
     length(v_website)>500 or length(v_reason) not between 3 and 500 then
    raise exception 'Own Business profile fields are outside allowed limits' using errcode='22023';
  end if;
  if v_email<>'' and (length(v_email)>254 or v_email !~* '^[A-Z0-9.!#$%&''*+/=?^_`{|}~-]+@[A-Z0-9.-]+\.[A-Z]{2,}$') then
    raise exception 'Support email is invalid' using errcode='22023';
  end if;
  if v_phone<>'' and (length(v_phone) not between 7 and 24 or v_phone !~ '^[0-9+() .-]+$') then
    raise exception 'Support phone is invalid' using errcode='22023';
  end if;
  if v_website<>'' and (length(v_website)>500 or v_website !~* '^https://[A-Z0-9.-]+(:[0-9]{1,5})?(/[^[:space:]]*)?$') then
    raise exception 'Website must be a valid HTTPS URL' using errcode='22023';
  end if;

  v_next:=jsonb_build_object(
    'display_name',v_display,'legal_name',v_legal,
    'support_email',v_email,'support_phone',v_phone,
    'business_address',v_address,'website_url',v_website
  );
  v_fingerprint:=md5(concat_ws('|','own',p_expected_version::text,v_display,v_legal,
    v_email,v_phone,v_address,v_website,v_reason,auth.uid()::text));
  perform pg_advisory_xact_lock(hashtextextended('own:business_profile',0));
  select * into v_existing from private.own_business_profile_setting_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Own Business profile request ID reused' using errcode='23505';
    end if;
    return jsonb_build_object('profile',v_existing.next_value,'version',v_existing.next_version,'idempotent_replay',true);
  end if;

  select * into v_current from private.own_business_profile_settings where profile_key='own' for update;
  if found then
    if v_current.version<>p_expected_version then
      raise exception 'Own Business profile changed elsewhere; reload before saving' using errcode='40001';
    end if;
    v_previous:=jsonb_build_object(
      'display_name',v_current.display_name,'legal_name',v_current.legal_name,
      'support_email',v_current.support_email,'support_phone',v_current.support_phone,
      'business_address',v_current.business_address,'website_url',v_current.website_url
    );
    v_next_version:=v_current.version+1;
    update private.own_business_profile_settings set
      display_name=v_display,legal_name=v_legal,support_email=v_email,
      support_phone=v_phone,business_address=v_address,website_url=v_website,
      version=v_next_version,updated_by=auth.uid(),updated_at=now()
    where profile_key='own';
  else
    if p_expected_version<>0 then
      raise exception 'Own Business profile version is stale; reload before saving' using errcode='40001';
    end if;
    v_next_version:=1;
    insert into private.own_business_profile_settings(
      profile_key,display_name,legal_name,support_email,support_phone,
      business_address,website_url,version,created_by,updated_by
    ) values('own',v_display,v_legal,v_email,v_phone,v_address,v_website,v_next_version,auth.uid(),auth.uid());
  end if;
  v_next:=v_next||jsonb_build_object('version',v_next_version);
  insert into private.own_business_profile_setting_events(
    request_id,request_fingerprint,previous_version,next_version,
    previous_value,next_value,reason,actor_id
  ) values(p_request_id,v_fingerprint,coalesce(v_current.version,0),v_next_version,
    v_previous,v_next,v_reason,auth.uid()) returning id into v_event_id;
  select jsonb_build_object(
    'display_name',display_name,'legal_name',legal_name,
    'support_email',support_email,'support_phone',support_phone,
    'business_address',business_address,'website_url',website_url,
    'version',version,'created_at',created_at,'updated_at',updated_at,
    'created_by',created_by,'updated_by',updated_by
  ) into v_saved_profile from private.own_business_profile_settings where profile_key='own';
  return jsonb_build_object('profile',v_saved_profile,'version',v_next_version,
    'event_id',v_event_id,'idempotent_replay',false);
end $$;

revoke all on function private.admin_get_own_business_profile_settings(),
 private.admin_upsert_own_business_profile_settings(uuid,bigint,text,text,text,text,text,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_get_own_business_profile_settings(),
 private.admin_upsert_own_business_profile_settings(uuid,bigint,text,text,text,text,text,text,text)
 to authenticated;

create or replace function public.admin_get_own_business_profile_settings()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_business_profile_settings() $$;
create or replace function public.admin_upsert_own_business_profile_settings(
 p_request_id uuid,p_expected_version bigint,p_display_name text,p_legal_name text,
 p_support_email text,p_support_phone text,p_business_address text,p_website_url text,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_upsert_own_business_profile_settings($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;
revoke all on function public.admin_get_own_business_profile_settings(),
 public.admin_upsert_own_business_profile_settings(uuid,bigint,text,text,text,text,text,text,text)
 from public,anon;
grant execute on function public.admin_get_own_business_profile_settings(),
 public.admin_upsert_own_business_profile_settings(uuid,bigint,text,text,text,text,text,text,text)
 to authenticated;

comment on table private.own_business_profile_settings is
'Own Business-only identity and support contact settings. Locale/timezone/theme are owned by scoped settings.';
comment on table private.own_business_profile_setting_events is
'Immutable Own Business profile setting change audit with optimistic version and idempotent request identity.';
