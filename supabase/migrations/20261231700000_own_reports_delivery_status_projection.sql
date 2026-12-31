-- Add server-derived delivery source and expiry status to the immutable delivery history projection.
create or replace function private.admin_list_own_reports_export_deliveries(
  p_export_id uuid,p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_deliveries jsonb;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports delivery history requires staff-management permission' using errcode='42501';
  end if;
  if p_export_id is null or p_limit is null or p_limit<1 or p_limit>100 then
    raise exception 'Own Reports delivery history request is invalid' using errcode='22023';
  end if;
  if not exists(select 1 from private.own_reports_export_events where id=p_export_id) then
    raise exception 'Own Reports export audit event not found' using errcode='P0002';
  end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'delivery_id',d.id,
    'export_id',d.export_id,
    'object_path',d.object_path,
    'content_sha256',d.content_sha256,
    'actor_id',d.actor_id,
    'created_at',d.created_at,
    'expires_at',d.expires_at,
    'delivery_source','signed_url',
    'delivery_status',case when d.expires_at>now() then 'active' else 'expired' end
  ) order by d.created_at desc,d.id desc),'[]'::jsonb)
  into v_deliveries
  from (
    select * from private.own_reports_export_deliveries
    where export_id=p_export_id
    order by created_at desc,id desc limit p_limit
  ) d;
  return jsonb_build_object('scope','own','export_id',p_export_id,'deliveries',v_deliveries);
end $$;

revoke all on function private.admin_list_own_reports_export_deliveries(uuid,integer)
from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_export_deliveries(uuid,integer)
to authenticated;

create or replace function public.admin_list_own_reports_export_deliveries(
  p_export_id uuid,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_export_deliveries($1,$2) $$;

revoke all on function public.admin_list_own_reports_export_deliveries(uuid,integer)
from public,anon;
grant execute on function public.admin_list_own_reports_export_deliveries(uuid,integer)
to authenticated;
