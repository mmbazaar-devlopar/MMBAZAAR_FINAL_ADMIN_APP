-- Parent-owned MM BAZAAR public brand destinations.
-- This stores public URLs only; it does not create OAuth tokens or provider API access.
create table if not exists private.admin_brand_presence (
  profile_key text primary key check (profile_key = 'mmbazaar'),
  website_url text not null,
  tiktok_url text not null,
  facebook_url text not null,
  youtube_url text not null,
  version bigint not null default 1 check (version > 0),
  updated_by uuid references auth.users(id) on delete restrict,
  updated_at timestamptz not null default now(),
  constraint admin_brand_presence_website_https check (website_url ~ '^https://mm-bazaar-online\.web\.app/?$'),
  constraint admin_brand_presence_tiktok_https check (tiktok_url ~ '^https://(www\.)?tiktok\.com/@[A-Za-z0-9._]+/?$'),
  constraint admin_brand_presence_facebook_https check (facebook_url ~ '^https://(www\.)?facebook\.com/[A-Za-z0-9.]+/?$'),
  constraint admin_brand_presence_youtube_https check (youtube_url ~ '^https://(www\.)?youtube\.com/@[A-Za-z0-9._-]+/?$')
);
insert into private.admin_brand_presence(
 profile_key,website_url,tiktok_url,facebook_url,youtube_url,version
) values (
 'mmbazaar',
 'https://mm-bazaar-online.web.app/',
 'https://www.tiktok.com/@mmbazaar.online',
 'https://www.facebook.com/mmbazaaronline',
 'https://www.youtube.com/@mmbazaaronline',
 1
) on conflict(profile_key) do nothing;

create table if not exists private.admin_brand_presence_events (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 previous_profile jsonb not null,
 next_profile jsonb not null,
 previous_version bigint not null check(previous_version > 0),
 next_version bigint not null check(next_version > previous_version),
 actor_id uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now()
);
create index if not exists admin_brand_presence_events_created_idx
 on private.admin_brand_presence_events(created_at desc,id desc);
alter table private.admin_brand_presence enable row level security;
alter table private.admin_brand_presence_events enable row level security;
revoke all on private.admin_brand_presence,private.admin_brand_presence_events from public,anon,authenticated;

create or replace function private.prevent_admin_brand_presence_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Brand presence audit events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_admin_brand_presence_event_mutation() from public,anon,authenticated;
drop trigger if exists admin_brand_presence_events_immutable on private.admin_brand_presence_events;
create trigger admin_brand_presence_events_immutable before update or delete
on private.admin_brand_presence_events for each row execute function private.prevent_admin_brand_presence_event_mutation();

create or replace function private.admin_get_brand_presence()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
 declare v_profile private.admin_brand_presence%rowtype;
begin
 if not private.can_manage_staff() then raise exception 'Settings permission required' using errcode='42501'; end if;
 select * into v_profile from private.admin_brand_presence where profile_key='mmbazaar';
 if not found then raise exception 'Brand profile is not initialized' using errcode='P0002'; end if;
 return jsonb_build_object(
  'website_url',v_profile.website_url,'tiktok_url',v_profile.tiktok_url,
  'facebook_url',v_profile.facebook_url,'youtube_url',v_profile.youtube_url,
  'version',v_profile.version,'updated_at',v_profile.updated_at,'updated_by',v_profile.updated_by
 );
end $$;

create or replace function private.admin_upsert_brand_presence(
 p_request_id uuid,p_expected_version bigint,p_website_url text,
 p_tiktok_url text,p_facebook_url text,p_youtube_url text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
 declare v_current private.admin_brand_presence%rowtype;
 v_event private.admin_brand_presence_events%rowtype;
 v_next_version bigint; v_fingerprint text; v_previous jsonb; v_next jsonb;
begin
 if not private.can_manage_staff() then raise exception 'Settings permission required' using errcode='42501'; end if;
 if p_request_id is null or p_expected_version is null or p_expected_version <= 0
  or p_website_url is null or p_tiktok_url is null or p_facebook_url is null or p_youtube_url is null
  or p_website_url !~ '^https://mm-bazaar-online\.web\.app/?$'
  or p_tiktok_url !~ '^https://(www\.)?tiktok\.com/@[A-Za-z0-9._]+/?$'
  or p_facebook_url !~ '^https://(www\.)?facebook\.com/[A-Za-z0-9.]+/?$'
  or p_youtube_url !~ '^https://(www\.)?youtube\.com/@[A-Za-z0-9._-]+/?$'
 then raise exception 'Brand link URL is not allowed' using errcode='22023'; end if;
 v_fingerprint:=md5(concat_ws('|',p_expected_version::text,p_website_url,p_tiktok_url,p_facebook_url,p_youtube_url,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('mmbazaar:brand-presence',0));
 select * into v_event from private.admin_brand_presence_events where request_id=p_request_id;
 if found then
  if v_event.request_fingerprint<>v_fingerprint then
   raise exception 'Brand presence request ID reused' using errcode='23505'; end if;
  return v_event.next_profile;
 end if;
 select * into v_current from private.admin_brand_presence where profile_key='mmbazaar' for update;
 if not found or v_current.version<>p_expected_version then
  raise exception 'Brand profile changed elsewhere; reload before saving' using errcode='40001';
 end if;
 v_next_version:=v_current.version+1;
 v_previous:=jsonb_build_object(
  'website_url',v_current.website_url,'tiktok_url',v_current.tiktok_url,
  'facebook_url',v_current.facebook_url,'youtube_url',v_current.youtube_url,
  'version',v_current.version
 );
 update private.admin_brand_presence set website_url=p_website_url,tiktok_url=p_tiktok_url,
  facebook_url=p_facebook_url,youtube_url=p_youtube_url,version=v_next_version,
  updated_by=auth.uid(),updated_at=now() where profile_key='mmbazaar'
 returning * into v_current;
 v_next:=jsonb_build_object(
  'website_url',v_current.website_url,'tiktok_url',v_current.tiktok_url,
  'facebook_url',v_current.facebook_url,'youtube_url',v_current.youtube_url,
  'version',v_current.version,'updated_at',v_current.updated_at,'updated_by',v_current.updated_by
 );
 insert into private.admin_brand_presence_events(
  request_id,request_fingerprint,previous_profile,next_profile,
  previous_version,next_version,actor_id
 ) values(p_request_id,v_fingerprint,v_previous,v_next,p_expected_version,v_next_version,auth.uid());
 return v_next;
end $$;

revoke all on function private.admin_get_brand_presence(),
 private.admin_upsert_brand_presence(uuid,bigint,text,text,text,text) from public,anon,authenticated;
grant execute on function private.admin_get_brand_presence(),
 private.admin_upsert_brand_presence(uuid,bigint,text,text,text,text) to authenticated;
create or replace function public.admin_get_brand_presence()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_brand_presence() $$;
create or replace function public.admin_upsert_brand_presence(
 p_request_id uuid,p_expected_version bigint,p_website_url text,
 p_tiktok_url text,p_facebook_url text,p_youtube_url text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_upsert_brand_presence($1,$2,$3,$4,$5,$6) $$;
revoke all on function public.admin_get_brand_presence(),
 public.admin_upsert_brand_presence(uuid,bigint,text,text,text,text) from public,anon;
grant execute on function public.admin_get_brand_presence(),
 public.admin_upsert_brand_presence(uuid,bigint,text,text,text,text) to authenticated;
