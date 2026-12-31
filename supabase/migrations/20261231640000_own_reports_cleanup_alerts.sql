-- Deduplicated immutable admin alerts for failed or stale Own Reports cleanup worker runs.
create table if not exists private.own_reports_export_cleanup_alert_events (
  id uuid primary key default gen_random_uuid(),
  fingerprint text not null unique check(fingerprint ~ '^[0-9a-f]{32}$'),
  alert_type text not null check(alert_type in ('cleanup_failed','cleanup_stale')),
  severity text not null check(severity in ('warning','critical')),
  run_id uuid references private.own_reports_export_cleanup_runs(id) on delete restrict,
  details jsonb not null default '{}'::jsonb check(jsonb_typeof(details)='object'),
  created_at timestamptz not null default now()
);
create index if not exists own_reports_export_cleanup_alert_events_idx
  on private.own_reports_export_cleanup_alert_events(created_at desc,id desc);
alter table private.own_reports_export_cleanup_alert_events enable row level security;
revoke all on private.own_reports_export_cleanup_alert_events from public,anon,authenticated;

create or replace function private.prevent_own_reports_cleanup_alert_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Own Reports cleanup alerts are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_reports_cleanup_alert_mutation() from public,anon,authenticated;
drop trigger if exists own_reports_cleanup_alert_events_immutable on private.own_reports_export_cleanup_alert_events;
create trigger own_reports_cleanup_alert_events_immutable before update or delete
on private.own_reports_export_cleanup_alert_events for each row
execute function private.prevent_own_reports_cleanup_alert_mutation();

create or replace function private.admin_emit_own_reports_cleanup_health_alerts()
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_last private.own_reports_export_cleanup_runs%rowtype;
  v_pending integer:=0;
  v_alert_type text;
  v_severity text;
  v_fingerprint text;
  v_details jsonb;
  v_inserted integer:=0;
begin
  if coalesce(auth.role(),'postgres') not in ('postgres','service_role') then
    raise exception 'Own Reports cleanup alert worker requires trusted worker context' using errcode='42501';
  end if;
  select * into v_last from private.own_reports_export_cleanup_runs
    order by completed_at desc,id desc limit 1;
  select coalesce(v_last.pending_expired_object_count,0) into v_pending;

  if v_last.id is null then
    v_alert_type:='cleanup_stale';
    v_severity:='warning';
    v_fingerprint:=md5('own-reports-cleanup-stale:never-run');
    v_details:=jsonb_build_object('reason','worker has no recorded run','pending_expired_objects',v_pending);
  elsif v_last.status='failed' then
    v_alert_type:='cleanup_failed';
    v_severity:='critical';
    v_fingerprint:=md5('own-reports-cleanup-failed:'||v_last.id::text);
    v_details:=jsonb_build_object(
      'run_id',v_last.id,'error_code',v_last.error_code,
      'error_message',v_last.error_message,'pending_expired_objects',v_pending
    );
  elsif v_last.completed_at<now()-interval '30 minutes' then
    v_alert_type:='cleanup_stale';
    v_severity:='warning';
    v_fingerprint:=md5('own-reports-cleanup-stale:'||v_last.id::text);
    v_details:=jsonb_build_object(
      'run_id',v_last.id,'last_completed_at',v_last.completed_at,
      'pending_expired_objects',v_pending
    );
  else
    return jsonb_build_object('created_count',0,'status','healthy');
  end if;

  insert into private.own_reports_export_cleanup_alert_events(
    fingerprint,alert_type,severity,run_id,details
  ) values(
    v_fingerprint,v_alert_type,v_severity,v_last.id,v_details
  ) on conflict(fingerprint) do nothing;
  get diagnostics v_inserted = row_count;
  return jsonb_build_object('created_count',v_inserted,'alert_type',v_alert_type,'severity',v_severity);
end $$;

revoke all on function private.admin_emit_own_reports_cleanup_health_alerts()
from public,anon,authenticated;
grant execute on function private.admin_emit_own_reports_cleanup_health_alerts()
to service_role;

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
    'run_id',a.run_id,'details',a.details,'created_at',a.created_at
  ) order by a.created_at desc,a.id desc),'[]'::jsonb)
  into v_alerts
  from (
    select * from private.own_reports_export_cleanup_alert_events
    order by created_at desc,id desc limit p_limit
  ) a;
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

do $$
declare v_job_id bigint;
begin
  for v_job_id in select jobid from cron.job where jobname='own-reports-export-cleanup-alerts'
  loop
    perform cron.unschedule(v_job_id);
  end loop;
  perform cron.schedule(
    'own-reports-export-cleanup-alerts',
    '*/15 * * * *',
    'select private.admin_emit_own_reports_cleanup_health_alerts();'
  );
end $$;
