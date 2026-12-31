-- Scope-isolated Settings persistence for non-operational display preferences.
-- This contract intentionally excludes pricing, finance, stock and workflow policy.
create table if not exists private.admin_scoped_settings (
  scope_key text not null check (scope_key in ('parent','own','supplier','reseller')),
  setting_id text not null,
  setting_value text not null,
  version bigint not null default 1 check (version > 0),
  updated_by uuid not null references auth.users(id) on delete restrict,
  updated_at timestamptz not null default now(),
  primary key(scope_key,setting_id),
  check (
    (setting_id = scope_key || '.locale.language' and setting_value in ('bn','en'))
    or (setting_id = scope_key || '.locale.timezone' and setting_value in ('Asia/Dhaka','UTC'))
    or (setting_id = scope_key || '.locale.theme' and setting_value in ('system','light','dark'))
  )
);
create table if not exists private.admin_scoped_setting_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  scope_key text not null check(scope_key in ('parent','own','supplier','reseller')),
  setting_id text not null,
  previous_value text,
  next_value text not null,
  previous_version bigint not null check(previous_version >= 0),
  next_version bigint not null check(next_version > previous_version),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists admin_scoped_setting_events_scope_created_idx
 on private.admin_scoped_setting_events(scope_key,created_at desc,id desc);
alter table private.admin_scoped_settings enable row level security;
alter table private.admin_scoped_setting_events enable row level security;
revoke all on private.admin_scoped_settings,private.admin_scoped_setting_events from public,anon,authenticated;

create or replace function private.prevent_admin_scoped_setting_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Settings audit events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_admin_scoped_setting_event_mutation() from public,anon,authenticated;
drop trigger if exists admin_scoped_setting_events_immutable on private.admin_scoped_setting_events;
create trigger admin_scoped_setting_events_immutable before update or delete
on private.admin_scoped_setting_events for each row execute function private.prevent_admin_scoped_setting_event_mutation();

create or replace function private.admin_get_scoped_settings(p_scope_key text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$ declare v_settings jsonb; v_events jsonb; begin
 if not private.can_manage_staff() then raise exception 'Settings permission required' using errcode='42501'; end if;
 if p_scope_key not in ('parent','own','supplier','reseller') then
  raise exception 'Unknown settings scope' using errcode='22023'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
  'setting_id',s.setting_id,'value',s.setting_value,'version',s.version,
  'updated_at',s.updated_at,'updated_by',s.updated_by) order by s.setting_id),'[]'::jsonb)
 into v_settings from private.admin_scoped_settings s where s.scope_key=p_scope_key;
 select coalesce(jsonb_agg(jsonb_build_object(
  'event_id',e.id,'setting_id',e.setting_id,'previous_value',e.previous_value,
  'next_value',e.next_value,'previous_version',e.previous_version,
  'next_version',e.next_version,'actor_id',e.actor_id,'created_at',e.created_at)
  order by e.created_at desc,e.id desc),'[]'::jsonb)
 into v_events from (select * from private.admin_scoped_setting_events
  where scope_key=p_scope_key order by created_at desc,id desc limit 30) e;
 return jsonb_build_object('scope',p_scope_key,'settings',v_settings,'history',v_events);
end $$;

create or replace function private.admin_upsert_scoped_setting(
 p_request_id uuid,p_scope_key text,p_setting_id text,p_value text,p_expected_version bigint
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $ declare v_current private.admin_scoped_settings%rowtype;
 v_existing_event private.admin_scoped_setting_events%rowtype;
 v_next_version bigint; v_fingerprint text; v_event_id uuid;
begin
 if not private.can_manage_staff() then raise exception 'Settings permission required' using errcode='42501'; end if;
 if p_request_id is null or p_scope_key is null or p_scope_key not in ('parent','own','supplier','reseller')
  or p_setting_id is null or p_expected_version is null or p_expected_version<0
  or p_setting_id not in (
   p_scope_key||'.locale.language',p_scope_key||'.locale.timezone',p_scope_key||'.locale.theme')
  then
  raise exception 'Settings request is invalid' using errcode='22023'; end if;
 if p_value is null or not (
  (p_setting_id=p_scope_key||'.locale.language' and p_value in ('bn','en'))
  or (p_setting_id=p_scope_key||'.locale.timezone' and p_value in ('Asia/Dhaka','UTC'))
  or (p_setting_id=p_scope_key||'.locale.theme' and p_value in ('system','light','dark'))
 ) then raise exception 'Preference value is not allowed' using errcode='22023'; end if;
 v_fingerprint:=md5(concat_ws('|',p_scope_key,p_setting_id,p_value,p_expected_version::text,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended(p_scope_key||':'||p_setting_id,0));
 select * into v_existing_event from private.admin_scoped_setting_events where request_id=p_request_id;
 if found then
  if v_existing_event.request_fingerprint<>v_fingerprint then
   raise exception 'Settings request ID reused' using errcode='23505'; end if;
  return jsonb_build_object('setting_id',v_existing_event.setting_id,
   'value',v_existing_event.next_value,'version',v_existing_event.next_version,
   'idempotent_replay',true);
 end if;
 select * into v_current from private.admin_scoped_settings
  where scope_key=p_scope_key and setting_id=p_setting_id for update;
 if found then
  if v_current.version<>p_expected_version then
   raise exception 'Setting changed elsewhere; reload before saving' using errcode='40001'; end if;
  v_next_version:=v_current.version+1;
  update private.admin_scoped_settings set setting_value=p_value,version=v_next_version,
   updated_by=auth.uid(),updated_at=now()
   where scope_key=p_scope_key and setting_id=p_setting_id;
 else
  if p_expected_version<>0 then raise exception 'Setting version is stale; reload before saving' using errcode='40001'; end if;
  v_next_version:=1;
  insert into private.admin_scoped_settings(scope_key,setting_id,setting_value,version,updated_by)
   values(p_scope_key,p_setting_id,p_value,v_next_version,auth.uid());
 end if;
 insert into private.admin_scoped_setting_events(
  request_id,request_fingerprint,scope_key,setting_id,previous_value,next_value,
  previous_version,next_version,actor_id)
 values(p_request_id,v_fingerprint,p_scope_key,p_setting_id,
  case when v_current.version is null then null else v_current.setting_value end,
  p_value,coalesce(v_current.version,0),v_next_version,auth.uid())
 returning id into v_event_id;
 return jsonb_build_object('setting_id',p_setting_id,'value',p_value,
  'version',v_next_version,'event_id',v_event_id,'idempotent_replay',false);
end $$;

revoke all on function private.admin_get_scoped_settings(text),
 private.admin_upsert_scoped_setting(uuid,text,text,text,bigint) from public,anon,authenticated;
grant execute on function private.admin_get_scoped_settings(text),
 private.admin_upsert_scoped_setting(uuid,text,text,text,bigint) to authenticated;
create or replace function public.admin_get_scoped_settings(p_scope_key text)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_scoped_settings($1) $$;
create or replace function public.admin_upsert_scoped_setting(
 p_request_id uuid,p_scope_key text,p_setting_id text,p_value text,p_expected_version bigint)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_upsert_scoped_setting($1,$2,$3,$4,$5) $$;
revoke all on function public.admin_get_scoped_settings(text),
 public.admin_upsert_scoped_setting(uuid,text,text,text,bigint) from public,anon;
grant execute on function public.admin_get_scoped_settings(text),
 public.admin_upsert_scoped_setting(uuid,text,text,text,bigint) to authenticated;
