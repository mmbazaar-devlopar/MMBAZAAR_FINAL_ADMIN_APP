-- Cursor pagination for filtered Own Reports cleanup alert history.
-- Every page carries the exact same filters and advances by (created_at, alert UUID).

create or replace function private.admin_list_own_reports_cleanup_alert_events_filtered_v3_page(
  p_limit integer default 50,
  p_ack_filter text default 'all',
  p_severity_filter text default 'all',
  p_from_date date default null,
  p_to_date date default null,
  p_run_status text default 'all',
  p_before_created_at timestamptz default null,
  p_before_id uuid default null
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_alerts jsonb; v_next jsonb; v_has_more boolean;
        v_start timestamptz; v_end timestamptz;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup alert history requires staff-management permission' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>100 or
     p_ack_filter is null or p_ack_filter not in ('all','open','acknowledged') or
     p_severity_filter is null or p_severity_filter not in ('all','critical','warning') or
     p_run_status is null or p_run_status not in ('all','completed','failed') or
     ((p_from_date is null)<>(p_to_date is null)) or
     (p_from_date is not null and (p_from_date>p_to_date or p_to_date-p_from_date>366)) or
     ((p_before_created_at is null)<>(p_before_id is null)) then
    raise exception 'Own Reports cleanup alert filters or cursor are invalid' using errcode='22023';
  end if;
  if p_from_date is not null then
    v_start:=p_from_date::timestamp at time zone 'Asia/Dhaka';
    v_end:=(p_to_date+1)::timestamp at time zone 'Asia/Dhaka';
  end if;

  with filtered as materialized (
    select a.*,r.status as run_status
    from private.own_reports_export_cleanup_alert_events a
    left join private.own_reports_export_cleanup_runs r on r.id=a.run_id
    where (
      p_ack_filter='all'
      or (p_ack_filter='open' and not exists(
        select 1 from private.own_reports_export_cleanup_alert_ack_events ack where ack.alert_id=a.id
      ))
      or (p_ack_filter='acknowledged' and exists(
        select 1 from private.own_reports_export_cleanup_alert_ack_events ack where ack.alert_id=a.id
      ))
    )
    and (p_severity_filter='all' or a.severity=p_severity_filter)
    and (p_from_date is null or (a.created_at>=v_start and a.created_at<v_end))
    and (p_run_status='all' or r.status=p_run_status)
    and (p_before_created_at is null or (a.created_at,a.id)<(p_before_created_at,p_before_id))
    order by a.created_at desc,a.id desc
    limit p_limit+1
  ), visible as materialized (
    select * from filtered order by created_at desc,id desc limit p_limit
  )
  select
    coalesce((select jsonb_agg(jsonb_build_object(
      'alert_id',v.id,'alert_type',v.alert_type,'severity',v.severity,
      'run_id',v.run_id,'details',v.details,'created_at',v.created_at,
      'acknowledgement_count',coalesce(ack.acknowledgement_count,0),
      'latest_acknowledgement',ack.latest_acknowledgement,
      'run_status',v.run_status
    ) order by v.created_at desc,v.id desc)
      from visible v
      left join lateral (
        select count(*)::integer as acknowledgement_count,
          (select jsonb_build_object(
            'acknowledgement_id',latest.id,'actor_id',latest.actor_id,
            'reason',latest.reason,'created_at',latest.created_at
          ) from private.own_reports_export_cleanup_alert_ack_events latest
            where latest.alert_id=v.id order by latest.created_at desc,latest.id desc limit 1
          ) as latest_acknowledgement
        from private.own_reports_export_cleanup_alert_ack_events ack_rows
        where ack_rows.alert_id=v.id
      ) ack on true
    ),'[]'::jsonb),
    (select count(*)>p_limit from filtered),
    (select jsonb_build_object('created_at',last_row.created_at,'id',last_row.id)
      from (select created_at,id from visible order by created_at asc,id asc limit 1) last_row)
  into v_alerts,v_has_more,v_next;

  return jsonb_build_object(
    'scope','own','ack_filter',p_ack_filter,'severity_filter',p_severity_filter,
    'run_status_filter',p_run_status,'from_date',p_from_date,'to_date',p_to_date,
    'alerts',v_alerts,'has_more',v_has_more,
    'next_cursor',case when v_has_more then v_next else null end
  );
end $$;

revoke all on function private.admin_list_own_reports_cleanup_alert_events_filtered_v3_page(
  integer,text,text,date,date,text,timestamptz,uuid
) from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_cleanup_alert_events_filtered_v3_page(
  integer,text,text,date,date,text,timestamptz,uuid
) to authenticated;

create or replace function public.admin_list_own_reports_cleanup_alert_events_filtered_v3_page(
  p_limit integer default 50,p_ack_filter text default 'all',p_severity_filter text default 'all',
  p_from_date date default null,p_to_date date default null,p_run_status text default 'all',
  p_before_created_at timestamptz default null,p_before_id uuid default null
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_cleanup_alert_events_filtered_v3_page($1,$2,$3,$4,$5,$6,$7,$8) $$;

revoke all on function public.admin_list_own_reports_cleanup_alert_events_filtered_v3_page(
  integer,text,text,date,date,text,timestamptz,uuid
) from public,anon;
grant execute on function public.admin_list_own_reports_cleanup_alert_events_filtered_v3_page(
  integer,text,text,date,date,text,timestamptz,uuid
) to authenticated;
