-- Server-filtered Own Reports cleanup alert history.
create or replace function private.admin_list_own_reports_cleanup_alert_events_filtered(
  p_limit integer default 50,p_ack_filter text default 'all',p_severity_filter text default 'all'
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_alerts jsonb;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup alert history requires staff-management permission' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>100 or
     p_ack_filter is null or p_ack_filter not in ('all','open','acknowledged') or
     p_severity_filter is null or p_severity_filter not in ('all','critical','warning') then
    raise exception 'Own Reports cleanup alert filters are invalid' using errcode='22023';
  end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'alert_id',a.id,'alert_type',a.alert_type,'severity',a.severity,
    'run_id',a.run_id,'details',a.details,'created_at',a.created_at,
    'acknowledgement_count',coalesce(ack.acknowledgement_count,0),
    'latest_acknowledgement',ack.latest_acknowledgement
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
    order by a.created_at desc,a.id desc
    limit p_limit
  ) a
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
    'severity_filter',p_severity_filter,'alerts',v_alerts
  );
end $$;

revoke all on function private.admin_list_own_reports_cleanup_alert_events_filtered(integer,text,text)
from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_cleanup_alert_events_filtered(integer,text,text)
to authenticated;

create or replace function public.admin_list_own_reports_cleanup_alert_events_filtered(
  p_limit integer default 50,p_ack_filter text default 'all',p_severity_filter text default 'all'
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_cleanup_alert_events_filtered($1,$2,$3) $$;

revoke all on function public.admin_list_own_reports_cleanup_alert_events_filtered(integer,text,text)
from public,anon;
grant execute on function public.admin_list_own_reports_cleanup_alert_events_filtered(integer,text,text)
to authenticated;
