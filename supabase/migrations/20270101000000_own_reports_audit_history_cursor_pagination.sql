-- Cursor pagination for immutable Own Reports audit history.
-- Cursors use the last visible row's (timestamp, UUID) tuple in descending order.
-- The extra row determines has_more without exposing or skipping audit events.

create or replace function private.admin_list_own_reports_export_events_page(
  p_limit integer default 50,
  p_before_created_at timestamptz default null,
  p_before_id uuid default null
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_events jsonb; v_next jsonb; v_has_more boolean;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports export audit history requires staff-management permission' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>100 or ((p_before_created_at is null) <> (p_before_id is null)) then
    raise exception 'Own Reports export history cursor is invalid' using errcode='22023';
  end if;
  with candidates as materialized (
    select e.* from private.own_reports_export_events e
    where p_before_created_at is null or (e.created_at,e.id)<(p_before_created_at,p_before_id)
    order by e.created_at desc,e.id desc limit p_limit+1
  ), visible as materialized (
    select * from candidates order by created_at desc,id desc limit p_limit
  )
  select
    coalesce((select jsonb_agg(jsonb_build_object(
      'export_id',v.id,'report_type',v.report_type,'from_date',v.from_date,'to_date',v.to_date,
      'reason',v.reason,'content_sha256',v.content_sha256,'csv_row_count',v.csv_row_count,
      'actor_id',v.actor_id,'created_at',v.created_at
    ) order by v.created_at desc,v.id desc) from visible v),'[]'::jsonb),
    (select count(*)>p_limit from candidates),
    (select jsonb_build_object('created_at',last_row.created_at,'id',last_row.id)
       from (select created_at,id from visible order by created_at asc,id asc limit 1) last_row)
  into v_events,v_has_more,v_next;
  return jsonb_build_object('scope','own','events',v_events,
    'has_more',v_has_more,'next_cursor',case when v_has_more then v_next else null end);
end $$;

revoke all on function private.admin_list_own_reports_export_events_page(integer,timestamptz,uuid)
from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_export_events_page(integer,timestamptz,uuid)
to authenticated;

create or replace function public.admin_list_own_reports_export_events_page(
  p_limit integer default 50,p_before_created_at timestamptz default null,p_before_id uuid default null
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_export_events_page($1,$2,$3) $$;
revoke all on function public.admin_list_own_reports_export_events_page(integer,timestamptz,uuid) from public,anon;
grant execute on function public.admin_list_own_reports_export_events_page(integer,timestamptz,uuid) to authenticated;


create or replace function private.admin_list_own_reports_export_deliveries_page(
  p_export_id uuid,p_limit integer default 50,
  p_before_created_at timestamptz default null,p_before_id uuid default null
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_deliveries jsonb; v_next jsonb; v_has_more boolean;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports delivery history requires staff-management permission' using errcode='42501';
  end if;
  if p_export_id is null or p_limit is null or p_limit<1 or p_limit>100
    or ((p_before_created_at is null) <> (p_before_id is null)) then
    raise exception 'Own Reports delivery history cursor is invalid' using errcode='22023';
  end if;
  if not exists(select 1 from private.own_reports_export_events where id=p_export_id) then
    raise exception 'Own Reports export audit event not found' using errcode='P0002';
  end if;
  with candidates as materialized (
    select d.* from private.own_reports_export_deliveries d
    where d.export_id=p_export_id
      and (p_before_created_at is null or (d.created_at,d.id)<(p_before_created_at,p_before_id))
    order by d.created_at desc,d.id desc limit p_limit+1
  ), visible as materialized (
    select * from candidates order by created_at desc,id desc limit p_limit
  )
  select
    coalesce((select jsonb_agg(jsonb_build_object(
      'delivery_id',v.id,'export_id',v.export_id,'object_path',v.object_path,
      'content_sha256',v.content_sha256,'actor_id',v.actor_id,'created_at',v.created_at,
      'expires_at',v.expires_at,'delivery_source','signed_url',
      'delivery_status',case when v.expires_at>now() then 'active' else 'expired' end
    ) order by v.created_at desc,v.id desc) from visible v),'[]'::jsonb),
    (select count(*)>p_limit from candidates),
    (select jsonb_build_object('created_at',last_row.created_at,'id',last_row.id)
       from (select created_at,id from visible order by created_at asc,id asc limit 1) last_row)
  into v_deliveries,v_has_more,v_next;
  return jsonb_build_object('scope','own','export_id',p_export_id,'deliveries',v_deliveries,
    'has_more',v_has_more,'next_cursor',case when v_has_more then v_next else null end);
end $$;

revoke all on function private.admin_list_own_reports_export_deliveries_page(uuid,integer,timestamptz,uuid)
from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_export_deliveries_page(uuid,integer,timestamptz,uuid)
to authenticated;

create or replace function public.admin_list_own_reports_export_deliveries_page(
  p_export_id uuid,p_limit integer default 50,
  p_before_created_at timestamptz default null,p_before_id uuid default null
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_export_deliveries_page($1,$2,$3,$4) $$;
revoke all on function public.admin_list_own_reports_export_deliveries_page(uuid,integer,timestamptz,uuid)
from public,anon;
grant execute on function public.admin_list_own_reports_export_deliveries_page(uuid,integer,timestamptz,uuid)
to authenticated;


create or replace function private.admin_list_own_reports_export_cleanup_events_page(
  p_limit integer default 50,
  p_before_created_at timestamptz default null,
  p_before_id uuid default null
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_events jsonb; v_next jsonb; v_has_more boolean;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup history requires staff-management permission' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>100 or ((p_before_created_at is null) <> (p_before_id is null)) then
    raise exception 'Own Reports cleanup history cursor is invalid' using errcode='22023';
  end if;
  with candidates as materialized (
    select e.* from private.own_reports_export_cleanup_events e
    where p_before_created_at is null or (e.cleaned_at,e.id)<(p_before_created_at,p_before_id)
    order by e.cleaned_at desc,e.id desc limit p_limit+1
  ), visible as materialized (
    select * from candidates order by cleaned_at desc,id desc limit p_limit
  )
  select
    coalesce((select jsonb_agg(jsonb_build_object(
      'cleanup_id',v.id,'export_id',v.export_id,'object_path',v.object_path,
      'content_sha256',v.content_sha256,'latest_delivery_expiry',v.latest_delivery_expiry,
      'cleanup_reason',v.cleanup_reason,'outcome',v.outcome,'cleaned_at',v.cleaned_at
    ) order by v.cleaned_at desc,v.id desc) from visible v),'[]'::jsonb),
    (select count(*)>p_limit from candidates),
    (select jsonb_build_object('created_at',last_row.cleaned_at,'id',last_row.id)
       from (select cleaned_at,id from visible order by cleaned_at asc,id asc limit 1) last_row)
  into v_events,v_has_more,v_next;
  return jsonb_build_object('scope','own','events',v_events,
    'has_more',v_has_more,'next_cursor',case when v_has_more then v_next else null end);
end $$;

revoke all on function private.admin_list_own_reports_export_cleanup_events_page(integer,timestamptz,uuid)
from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_export_cleanup_events_page(integer,timestamptz,uuid)
to authenticated;

create or replace function public.admin_list_own_reports_export_cleanup_events_page(
  p_limit integer default 50,p_before_created_at timestamptz default null,p_before_id uuid default null
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_export_cleanup_events_page($1,$2,$3) $$;
revoke all on function public.admin_list_own_reports_export_cleanup_events_page(integer,timestamptz,uuid)
from public,anon;
grant execute on function public.admin_list_own_reports_export_cleanup_events_page(integer,timestamptz,uuid)
to authenticated;
