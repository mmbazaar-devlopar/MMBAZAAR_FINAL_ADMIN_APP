-- Admin-only, read-only history for immutable Own Reports export audit events.
create or replace function private.admin_list_own_reports_export_events(p_limit integer default 50)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_events jsonb;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports export audit history requires staff-management permission' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>100 then
    raise exception 'Own Reports export history limit must be between 1 and 100' using errcode='22023';
  end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'export_id',event.id,
    'report_type',event.report_type,
    'from_date',event.from_date,
    'to_date',event.to_date,
    'reason',event.reason,
    'content_sha256',event.content_sha256,
    'csv_row_count',event.csv_row_count,
    'actor_id',event.actor_id,
    'created_at',event.created_at
  ) order by event.created_at desc,event.id desc),'[]'::jsonb)
  into v_events
  from (
    select * from private.own_reports_export_events
    order by created_at desc,id desc limit p_limit
  ) event;
  return jsonb_build_object('scope','own','events',v_events);
end $$;

revoke all on function private.admin_list_own_reports_export_events(integer)
from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_export_events(integer)
to authenticated;

create or replace function public.admin_list_own_reports_export_events(p_limit integer default 50)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_export_events($1) $$;

revoke all on function public.admin_list_own_reports_export_events(integer)
from public,anon;
grant execute on function public.admin_list_own_reports_export_events(integer)
to authenticated;
