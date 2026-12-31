-- Include the immutable acknowledgement event ID in cleanup alert history.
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
        'acknowledgement_id',latest.id,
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
