-- Scheduled cleanup of expired private CSV objects. Immutable audit rows are retained forever.
create extension if not exists pg_cron;

create table if not exists private.own_reports_export_cleanup_events (
  id bigint generated always as identity primary key,
  export_id uuid not null references private.own_reports_export_events(id) on delete restrict,
  object_path text not null,
  content_sha256 text not null check(content_sha256 ~ '^[0-9a-f]{64}$'),
  latest_delivery_expiry timestamptz not null,
  outcome text not null check(outcome in ('deleted')),
  cleaned_at timestamptz not null default now()
);
create index if not exists own_reports_export_cleanup_events_idx
  on private.own_reports_export_cleanup_events(cleaned_at desc,export_id);
alter table private.own_reports_export_cleanup_events enable row level security;
revoke all on private.own_reports_export_cleanup_events from public,anon,authenticated;

create or replace function private.prevent_own_reports_export_cleanup_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Own Reports cleanup audit events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_reports_export_cleanup_mutation() from public,anon,authenticated;
drop trigger if exists own_reports_export_cleanup_events_immutable on private.own_reports_export_cleanup_events;
create trigger own_reports_export_cleanup_events_immutable before update or delete
on private.own_reports_export_cleanup_events for each row
execute function private.prevent_own_reports_export_cleanup_mutation();

create or replace function private.admin_cleanup_expired_own_reports_export_objects(p_limit integer default 100)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,storage,pg_temp
as $$
declare v_deleted_count integer:=0;
        v_deleted_paths jsonb:='[]'::jsonb;
begin
  -- Cron executes without a user JWT; authenticated app users cannot invoke cleanup.
  if coalesce(auth.role(),'postgres') not in ('postgres','service_role') then
    raise exception 'Own Reports export cleanup requires trusted worker context' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>500 then
    raise exception 'Own Reports cleanup limit must be between 1 and 500' using errcode='22023';
  end if;

  with candidates as (
    select d.export_id,d.object_path,max(d.expires_at) as latest_expiry,
      max(e.content_sha256) as content_sha256
    from private.own_reports_export_deliveries d
    join private.own_reports_export_events e on e.id=d.export_id
    where d.expires_at<=now()
      and not exists(
        select 1 from private.own_reports_export_deliveries active
        where active.export_id=d.export_id and active.expires_at>now()
      )
      and exists(
        select 1 from storage.objects o
        where o.bucket_id='own-report-exports' and o.name=d.object_path
      )
    group by d.export_id,d.object_path
    order by max(d.expires_at),d.export_id
    limit p_limit
  ), deleted as (
    delete from storage.objects o
    using candidates c
    where o.bucket_id='own-report-exports' and o.name=c.object_path
    returning c.export_id,c.object_path,c.content_sha256,c.latest_expiry
  ), logged as (
    insert into private.own_reports_export_cleanup_events(
      export_id,object_path,content_sha256,latest_delivery_expiry,outcome
    )
    select export_id,object_path,content_sha256,latest_expiry,'deleted' from deleted
    returning object_path
  )
  select count(*)::integer,coalesce(jsonb_agg(object_path),'[]'::jsonb)
  into v_deleted_count,v_deleted_paths
  from logged;

  return jsonb_build_object(
    'deleted_count',v_deleted_count,
    'deleted_objects',v_deleted_paths,
    'audit_records_retained',true
  );
end $$;

revoke all on function private.admin_cleanup_expired_own_reports_export_objects(integer)
from public,anon,authenticated;
grant execute on function private.admin_cleanup_expired_own_reports_export_objects(integer)
to service_role;

do $$
declare v_job_id bigint;
begin
  for v_job_id in select jobid from cron.job where jobname='own-reports-export-cleanup'
  loop
    perform cron.unschedule(v_job_id);
  end loop;
  perform cron.schedule(
    'own-reports-export-cleanup',
    '*/15 * * * *',
    'select private.admin_cleanup_expired_own_reports_export_objects(100);'
  );
end $$;

comment on table private.own_reports_export_cleanup_events is
'Immutable record of expired Own Reports CSV object cleanup; export and delivery audit events are never deleted.';
