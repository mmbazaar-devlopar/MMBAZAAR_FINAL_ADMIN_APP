-- Append-only acknowledgement events for immutable Own Reports cleanup alerts.
create table if not exists private.own_reports_export_cleanup_alert_ack_events (
  id uuid primary key default gen_random_uuid(),
  alert_id uuid not null references private.own_reports_export_cleanup_alert_events(id) on delete restrict,
  request_id uuid not null unique,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  actor_id uuid not null references auth.users(id) on delete restrict,
  reason text not null check(length(btrim(reason)) between 3 and 500),
  created_at timestamptz not null default now(),
  unique(alert_id,actor_id)
);
create index if not exists own_reports_cleanup_alert_ack_events_idx
  on private.own_reports_export_cleanup_alert_ack_events(alert_id,created_at desc);
alter table private.own_reports_export_cleanup_alert_ack_events enable row level security;
revoke all on private.own_reports_export_cleanup_alert_ack_events from public,anon,authenticated;

create or replace function private.prevent_own_reports_cleanup_alert_ack_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Own Reports cleanup alert acknowledgements are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_reports_cleanup_alert_ack_mutation() from public,anon,authenticated;
drop trigger if exists own_reports_cleanup_alert_ack_events_immutable on private.own_reports_export_cleanup_alert_ack_events;
create trigger own_reports_cleanup_alert_ack_events_immutable before update or delete
on private.own_reports_export_cleanup_alert_ack_events for each row
execute function private.prevent_own_reports_cleanup_alert_ack_mutation();

create or replace function private.admin_acknowledge_own_reports_cleanup_alert(
  p_alert_id uuid,p_request_id uuid,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_existing private.own_reports_export_cleanup_alert_ack_events%rowtype;
        v_fingerprint text;
        v_ack_id uuid;
        v_created_at timestamptz;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup alert acknowledgement requires staff-management permission' using errcode='42501';
  end if;
  if p_alert_id is null or p_request_id is null or
     length(btrim(coalesce(p_reason,''))) not between 3 and 500 then
    raise exception 'Own Reports cleanup alert acknowledgement is invalid' using errcode='22023';
  end if;
  if not exists(select 1 from private.own_reports_export_cleanup_alert_events where id=p_alert_id) then
    raise exception 'Own Reports cleanup alert not found' using errcode='P0002';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_alert_id::text,auth.uid()::text,btrim(p_reason)));
  perform pg_advisory_xact_lock(hashtextextended(p_request_id::text,0));

  select * into v_existing from private.own_reports_export_cleanup_alert_ack_events
    where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Own Reports alert acknowledgement request ID reused' using errcode='23505';
    end if;
    return jsonb_build_object('acknowledgement_id',v_existing.id,'created_at',v_existing.created_at,'idempotent_replay',true);
  end if;

  select * into v_existing from private.own_reports_export_cleanup_alert_ack_events
    where alert_id=p_alert_id and actor_id=auth.uid();
  if found then
    if v_existing.reason<>btrim(p_reason) then
      raise exception 'This administrator already acknowledged the alert with a different reason' using errcode='23505';
    end if;
    return jsonb_build_object('acknowledgement_id',v_existing.id,'created_at',v_existing.created_at,'idempotent_replay',true);
  end if;

  insert into private.own_reports_export_cleanup_alert_ack_events(
    alert_id,request_id,request_fingerprint,actor_id,reason
  ) values(
    p_alert_id,p_request_id,v_fingerprint,auth.uid(),btrim(p_reason)
  ) returning id,created_at into v_ack_id,v_created_at;

  return jsonb_build_object('acknowledgement_id',v_ack_id,'created_at',v_created_at,'idempotent_replay',false);
end $$;

create or replace function public.admin_acknowledge_own_reports_cleanup_alert(
  p_alert_id uuid,p_request_id uuid,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_acknowledge_own_reports_cleanup_alert($1,$2,$3) $$;

revoke all on function private.admin_acknowledge_own_reports_cleanup_alert(uuid,uuid,text),
 public.admin_acknowledge_own_reports_cleanup_alert(uuid,uuid,text)
from public,anon,authenticated;
grant execute on function private.admin_acknowledge_own_reports_cleanup_alert(uuid,uuid,text),
 public.admin_acknowledge_own_reports_cleanup_alert(uuid,uuid,text)
to authenticated;

create or replace function private.admin_list_own_reports_cleanup_alert_events(p_limit integer default 50)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_alerts jsonb;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup alert history requires staff-management permission' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>100 then
    raise exception 'Own Reports cleanup alert history limit must be between 1 and 100' using errcode='22023';
  end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'alert_id',a.id,'alert_type',a.alert_type,'severity',a.severity,
    'run_id',a.run_id,'details',a.details,'created_at',a.created_at,
    'acknowledgement_count',coalesce(ack.acknowledgement_count,0),
    'latest_acknowledgement',ack.latest_acknowledgement
  ) order by a.created_at desc,a.id desc),'[]'::jsonb)
  into v_alerts
  from (
    select * from private.own_reports_export_cleanup_alert_events
    order by created_at desc,id desc limit p_limit
  ) a
  left join lateral (
    select count(*)::integer as acknowledgement_count,
      (select jsonb_build_object(
        'actor_id',latest.actor_id,'reason',latest.reason,'created_at',latest.created_at
      ) from private.own_reports_export_cleanup_alert_ack_events latest
       where latest.alert_id=a.id order by latest.created_at desc limit 1) as latest_acknowledgement
    from private.own_reports_export_cleanup_alert_ack_events ack_rows
    where ack_rows.alert_id=a.id
  ) ack on true;
  return jsonb_build_object('scope','own','alerts',v_alerts);
end $$;

revoke all on function private.admin_list_own_reports_cleanup_alert_events(integer)
from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_cleanup_alert_events(integer)
to authenticated;

create or replace function public.admin_list_own_reports_cleanup_alert_events(p_limit integer default 50)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_cleanup_alert_events($1) $$;

revoke all on function public.admin_list_own_reports_cleanup_alert_events(integer)
from public,anon;
grant execute on function public.admin_list_own_reports_cleanup_alert_events(integer)
to authenticated;
