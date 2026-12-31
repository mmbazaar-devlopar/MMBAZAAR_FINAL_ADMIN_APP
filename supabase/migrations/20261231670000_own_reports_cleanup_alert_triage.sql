-- Admin-only triage summary and cleanup-run drill-down for immutable Own Reports alerts.
create or replace function private.admin_get_own_reports_cleanup_alert_triage()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_total integer:=0;
  v_unacknowledged integer:=0;
  v_acknowledged integer:=0;
  v_critical_open integer:=0;
  v_warning_open integer:=0;
  v_by_type jsonb:='{}'::jsonb;
  v_latest jsonb;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup alert triage requires staff-management permission' using errcode='42501';
  end if;

  select count(*)::integer,
    count(*) filter(where not exists(
      select 1 from private.own_reports_export_cleanup_alert_ack_events ack
      where ack.alert_id=a.id
    ))::integer,
    count(*) filter(where exists(
      select 1 from private.own_reports_export_cleanup_alert_ack_events ack
      where ack.alert_id=a.id
    ))::integer,
    count(*) filter(where a.severity='critical' and not exists(
      select 1 from private.own_reports_export_cleanup_alert_ack_events ack
      where ack.alert_id=a.id
    ))::integer,
    count(*) filter(where a.severity='warning' and not exists(
      select 1 from private.own_reports_export_cleanup_alert_ack_events ack
      where ack.alert_id=a.id
    ))::integer
  into v_total,v_unacknowledged,v_acknowledged,v_critical_open,v_warning_open
  from private.own_reports_export_cleanup_alert_events a;

  select coalesce(jsonb_object_agg(alert_type,alert_count),'{}'::jsonb)
  into v_by_type
  from (
    select a.alert_type,count(*)::integer alert_count
    from private.own_reports_export_cleanup_alert_events a
    where not exists(
      select 1 from private.own_reports_export_cleanup_alert_ack_events ack
      where ack.alert_id=a.id
    )
    group by a.alert_type
  ) counts;

  select jsonb_build_object(
    'alert_id',a.id,'alert_type',a.alert_type,'severity',a.severity,
    'run_id',a.run_id,'created_at',a.created_at,
    'acknowledgement_count',(select count(*)::integer
      from private.own_reports_export_cleanup_alert_ack_events ack where ack.alert_id=a.id)
  ) into v_latest
  from private.own_reports_export_cleanup_alert_events a
  where not exists(
    select 1 from private.own_reports_export_cleanup_alert_ack_events ack where ack.alert_id=a.id
  )
  order by a.created_at desc,a.id desc limit 1;

  return jsonb_build_object(
    'scope','own','total_alerts',v_total,
    'unacknowledged_alerts',v_unacknowledged,
    'acknowledged_alerts',v_acknowledged,
    'critical_unacknowledged',v_critical_open,
    'warning_unacknowledged',v_warning_open,
    'unacknowledged_by_type',v_by_type,
    'latest_unacknowledged_alert',v_latest
  );
end $$;

create or replace function private.admin_get_own_reports_cleanup_run(p_run_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v private.own_reports_export_cleanup_runs%rowtype;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup run details require staff-management permission' using errcode='42501';
  end if;
  select * into v from private.own_reports_export_cleanup_runs where id=p_run_id;
  if not found then raise exception 'Own Reports cleanup run not found' using errcode='P0002'; end if;
  return jsonb_build_object(
    'scope','own','run_id',v.id,'status',v.status,'run_source',v.run_source,
    'started_at',v.started_at,'completed_at',v.completed_at,
    'deleted_count',v.deleted_count,'orphaned_count',v.orphaned_count,
    'pending_expired_object_count',v.pending_expired_object_count,
    'error_code',v.error_code,'error_message',v.error_message,'actor_id',v.actor_id
  );
end $$;

revoke all on function private.admin_get_own_reports_cleanup_alert_triage(),
 private.admin_get_own_reports_cleanup_run(uuid)
from public,anon,authenticated;
grant execute on function private.admin_get_own_reports_cleanup_alert_triage(),
 private.admin_get_own_reports_cleanup_run(uuid)
to authenticated;

create or replace function public.admin_get_own_reports_cleanup_alert_triage()
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_reports_cleanup_alert_triage() $$;

create or replace function public.admin_get_own_reports_cleanup_run(p_run_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_reports_cleanup_run($1) $$;

revoke all on function public.admin_get_own_reports_cleanup_alert_triage(),
 public.admin_get_own_reports_cleanup_run(uuid)
from public,anon;
grant execute on function public.admin_get_own_reports_cleanup_alert_triage(),
 public.admin_get_own_reports_cleanup_run(uuid)
to authenticated;
