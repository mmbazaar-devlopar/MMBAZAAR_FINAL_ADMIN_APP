-- Parent-admin-only immutable security action audit ledger.
create table if not exists private.admin_security_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  event_type text not null check (event_type in ('other_sessions_revoked')),
  session_id text not null check (length(btrim(session_id)) between 1 and 128),
  detail text not null check (length(btrim(detail)) between 1 and 500),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists admin_security_events_created_idx
  on private.admin_security_events(created_at desc,id desc);
create index if not exists admin_security_events_actor_idx
  on private.admin_security_events(actor_id,created_at desc);

alter table private.admin_security_events enable row level security;
revoke all on private.admin_security_events from public,anon,authenticated;

create or replace function private.prevent_admin_security_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Security audit events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_admin_security_event_mutation() from public,anon,authenticated;

drop trigger if exists admin_security_events_immutable on private.admin_security_events;
create trigger admin_security_events_immutable before update or delete
on private.admin_security_events for each row
execute function private.prevent_admin_security_event_mutation();

create or replace function private.admin_record_security_event(
  p_request_id uuid,p_event_type text,p_session_id text,p_detail text
)
returns jsonb
language plpgsql
security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_session text:=btrim(coalesce(p_session_id,''));
  v_detail text:=btrim(coalesce(p_detail,''));
  v_fingerprint text;
  v_existing private.admin_security_events%rowtype;
  v_id uuid;
begin
  if not private.can_manage_staff() then
    raise exception 'Parent admin permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_event_type not in ('other_sessions_revoked')
     or length(v_session) not between 1 and 128
     or length(v_detail) not between 1 and 500 then
    raise exception 'Security event details are invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_event_type,v_session,v_detail,auth.uid()::text));
  select * into v_existing from private.admin_security_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Security event request ID reused with different details' using errcode='23505';
    end if;
    return jsonb_build_object('event_id',v_existing.id,'created_at',v_existing.created_at);
  end if;
  insert into private.admin_security_events(
    request_id,request_fingerprint,event_type,session_id,detail,actor_id
  ) values(
    p_request_id,v_fingerprint,p_event_type,v_session,v_detail,auth.uid()
  ) returning id into v_id;
  return jsonb_build_object('event_id',v_id,'created_at',now());
end;
$$;

create or replace function private.admin_get_security_events(p_limit integer default 50)
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_events jsonb;
begin
  if not private.can_manage_staff() then
    raise exception 'Parent admin permission required' using errcode='42501';
  end if;
  if p_limit not between 1 and 100 then
    raise exception 'Security event page size is invalid' using errcode='22023';
  end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'event_id',e.id,'event_type',e.event_type,'session_id',e.session_id,
    'detail',e.detail,'actor_id',e.actor_id,'created_at',e.created_at
  ) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_events
  from (
    select * from private.admin_security_events
    order by created_at desc,id desc limit p_limit
  ) e;
  return jsonb_build_object('events',v_events);
end;
$$;

revoke all on function private.admin_record_security_event(uuid,text,text,text),
  private.admin_get_security_events(integer) from public,anon,authenticated;
grant execute on function private.admin_record_security_event(uuid,text,text,text),
  private.admin_get_security_events(integer) to authenticated;

create or replace function public.admin_record_security_event(
  p_request_id uuid,p_event_type text,p_session_id text,p_detail text
)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_security_event($1,$2,$3,$4) $$;

create or replace function public.admin_get_security_events(p_limit integer default 50)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_security_events($1) $$;

revoke all on function public.admin_record_security_event(uuid,text,text,text),
  public.admin_get_security_events(integer) from public,anon;
grant execute on function public.admin_record_security_event(uuid,text,text,text),
  public.admin_get_security_events(integer) to authenticated;
