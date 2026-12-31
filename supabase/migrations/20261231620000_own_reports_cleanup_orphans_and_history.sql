-- Include abandoned uploads in the scheduled cleanup and expose immutable cleanup history to administrators.
alter table private.own_reports_export_cleanup_events
  add column if not exists cleanup_reason text not null default 'expired_delivery'
  check(cleanup_reason in ('expired_delivery','orphaned_upload'));

create or replace function private.admin_cleanup_expired_own_reports_export_objects(p_limit integer default 100)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,storage,pg_temp
as $$
declare v_deleted_count integer:=0;
        v_orphaned_count integer:=0;
        v_deleted_paths jsonb:='[]'::jsonb;
begin
  if coalesce(auth.role(),'postgres') not in ('postgres','service_role') then
    raise exception 'Own Reports export cleanup requires trusted worker context' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>500 then
    raise exception 'Own Reports cleanup limit must be between 1 and 500' using errcode='22023';
  end if;

  with candidates as (
    select e.id as export_id,o.name as object_path,e.content_sha256,
      coalesce(max(d.expires_at),o.created_at) as latest_expiry,
      case when count(d.id)=0 then 'orphaned_upload' else 'expired_delivery' end as cleanup_reason
    from storage.objects o
    join private.own_reports_export_events e
      on e.id::text=split_part(o.name,'/',1)
    left join private.own_reports_export_deliveries d
      on d.export_id=e.id and d.object_path=o.name
    where o.bucket_id='own-report-exports'
      and o.name ~ '^[0-9a-fA-F-]{36}/report\.csv$'
      and o.created_at<=now()-interval '15 minutes'
      and not exists(
        select 1 from private.own_reports_export_deliveries active
        where active.export_id=e.id and active.object_path=o.name and active.expires_at>now()
      )
    group by e.id,o.name,e.content_sha256,o.created_at
    having coalesce(max(d.expires_at),o.created_at)<=now()
    order by coalesce(max(d.expires_at),o.created_at),e.id
    limit p_limit
  ), deleted as (
    delete from storage.objects o
    using candidates c
    where o.bucket_id='own-report-exports' and o.name=c.object_path
    returning c.export_id,c.object_path,c.content_sha256,c.latest_expiry,c.cleanup_reason
  ), logged as (
    insert into private.own_reports_export_cleanup_events(
      export_id,object_path,content_sha256,latest_delivery_expiry,outcome,cleanup_reason
    )
    select export_id,object_path,content_sha256,latest_expiry,'deleted',cleanup_reason from deleted
    returning object_path,cleanup_reason
  )
  select count(*)::integer,
    count(*) filter(where cleanup_reason='orphaned_upload')::integer,
    coalesce(jsonb_agg(object_path),'[]'::jsonb)
  into v_deleted_count,v_orphaned_count,v_deleted_paths
  from logged;

  return jsonb_build_object(
    'deleted_count',v_deleted_count,
    'orphaned_upload_count',v_orphaned_count,
    'deleted_objects',v_deleted_paths,
    'audit_records_retained',true
  );
end $$;

create or replace function private.admin_list_own_reports_export_cleanup_events(p_limit integer default 50)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_events jsonb;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup history requires staff-management permission' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>100 then
    raise exception 'Own Reports cleanup history limit must be between 1 and 100' using errcode='22023';
  end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'cleanup_id',event.id,
    'export_id',event.export_id,
    'object_path',event.object_path,
    'content_sha256',event.content_sha256,
    'latest_delivery_expiry',event.latest_delivery_expiry,
    'cleanup_reason',event.cleanup_reason,
    'outcome',event.outcome,
    'cleaned_at',event.cleaned_at
  ) order by event.cleaned_at desc,event.id desc),'[]'::jsonb)
  into v_events
  from (
    select * from private.own_reports_export_cleanup_events
    order by cleaned_at desc,id desc limit p_limit
  ) event;
  return jsonb_build_object('scope','own','events',v_events);
end $$;

revoke all on function private.admin_list_own_reports_export_cleanup_events(integer)
from public,anon,authenticated;
grant execute on function private.admin_list_own_reports_export_cleanup_events(integer)
to authenticated;

create or replace function public.admin_list_own_reports_export_cleanup_events(p_limit integer default 50)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_reports_export_cleanup_events($1) $$;

revoke all on function public.admin_list_own_reports_export_cleanup_events(integer)
from public,anon;
grant execute on function public.admin_list_own_reports_export_cleanup_events(integer)
to authenticated;
