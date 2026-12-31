-- Add date-window and cleanup-run status filters to Own Reports cleanup alert history.
create or replace function private.admin_list_own_reports_cleanup_alert_events_filtered_v2(
  p_limit integer default 50,
  p_ack_filter text default 'all',
  p_severity_filter text default 'all',
  p_from_date date default null,
  p_to_date date default null,
  p_run_status text default 'all'
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_alerts jsonb;
        v_start timestamptz;
        v_end timestamptz;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup alert history requires staff-management permission' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>100 or
     p_ack_filter is null or p_ack_filter not in ('all','open','acknowledged') or
     p_severity_filter is null or p_severity_filter not in ('all','critical','warning') or
     p_run_status is null or p_run_status not in ('all','completed','failed') or
     ((p_from_date is null)<>(p_to_date is null)) or
     (p_from_date is not null and (p_from_date>p_to_date or p_to_date-p_from_date>366)) then
    raise exception 'Own Reports cleanup alert filters are invalid' using errcode='22023';
  end if;
  if p_from_date is not null then
    v_start:=p_from_date::timestamp at time zone 'Asia/Dhaka';
    v_end:=(p_to_date+1)::timestamp at time zone 'Asia/Dhaka';
  end if;

  select coalesce(jsonb_agg(jsonb_build_object(
    'alert_id',a.id,'alert_type',a.alert_type,'severity',a.severity,
    'run_id',a.run_id,'details',a.details,'created_at',a.created_at,
    'acknowledgement_count',coalesce(ack.acknowledgement_count,0),
    'latest_acknowledgement',ack.latest_acknowledgement,
    'run_status',run.status
  ) order by a.created_at desc,a.id desc),'[]'::jsonb)
  into v_alerts
  from (
    select a.* from private.own_reports_export_cleanup_alert_events a
    where (
      p_ack_filter='all'
      or (p_ack_filter='open' and not exists(
        select 1 from private.own_reports_export_cleanup_alert_ack_events ack
        where ack.alert_id=a.id
      ))
      or (p_ack_filter='acknowledged' and exists(
        select 1 from private.own_reports_export_cleanup_alert_ack_events ack
        where ack.alert_id=a.id
      ))
    )
    and (p_severity_filter='all' or a.severity=p_severity_filter)
    and (p_from_date is null or (a.created_at>=v_start and a.created_at<v_end))
    and (p_run_status='all' or exists(
      select 1 from private.own_reports_export_cleanup_runs r
      where r.id=a.run_id and r.status=p_run_status
    ))
    order by a.created_at desc,a.id desc
    limit p_limit
  ) a
  left join private.own_reports_export_cleanup_runs run on run.id=a.run_id
  left join lateral (
    select count(*)::integer as acknowledgement_count,
      (select jsonb_build_object(
        'acknowledgement_id',latest.id,'actor_id',latest.actor_id,
        'reason',latest.reason,'created_at',latest.created_at
      ) from private.own_reports_export_cleanup_alert_ack_events latest
       where latest.alert_id=a.id order by latest.created_at desc limit 1) as latest_acknowledgement
    from private.own_reports_export_cleanup_alert_ack_events ack_rows
    where ack_rows.alert_id=a.id
  ) ack on true;
  return jsonb_build_object(
    'scope','own','ack_filter',p_ack_filter,
    'severity_filter',p_severity_filter,'run_status_filter',p_run_status,
    'from_date',p_from_date,'to_date',p_to_date,'alerts',v_alerts
  );
end $$;

revoke all on function private.admin_list_own_reports_cleanup_alert_events_filtered_v2(integer,text,text,date,date,text)
from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_cleanup_alert_events_filtered_v2(integer,text,text,date,date,text)
to authenticated;

create or replace function public.admin_list_own_reports_cleanup_alert_events_filtered_v2(
  p_limit integer default 50,p_ack_filter text default 'all',p_severity_filter text default 'all',
  p_from_date date default null,p_to_date date default null,p_run_status text default 'all'
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_cleanup_alert_events_filtered_v2($1,$2,$3,$4,$5,$6) $$;

revoke all on function public.admin_list_own_reports_cleanup_alert_events_filtered_v2(integer,text,text,date,date,text)
from public,anon;
grant execute on function public.admin_list_own_reports_cleanup_alert_events_filtered_v2(integer,text,text,date,date,text)
to authenticated;
