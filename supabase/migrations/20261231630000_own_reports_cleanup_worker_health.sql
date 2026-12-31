-- Immutable cleanup run health metrics for the scheduled Own Reports export worker.
create table if not exists private.own_reports_export_cleanup_runs (
  id uuid primary key default gen_random_uuid(),
  status text not null check(status in ('completed','failed')),
  run_source text not null check(run_source in ('scheduled','service_role')),
  started_at timestamptz not null,
  completed_at timestamptz not null,
  deleted_count integer not null default 0,
  orphaned_count integer not null default 0,
  pending_expired_object_count integer not null default 0,
  error_code text,
  error_message text,
  actor_id uuid references auth.users(id) on delete restrict,
  check(completed_at>=started_at)
);
create index if not exists own_reports_export_cleanup_runs_idx
  on private.own_reports_export_cleanup_runs(completed_at desc,id desc);
alter table private.own_reports_export_cleanup_runs enable row level security;
revoke all on private.own_reports_export_cleanup_runs from public,anon,authenticated;

create or replace function private.prevent_own_reports_export_cleanup_run_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Own Reports cleanup run events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_reports_export_cleanup_run_mutation() from public,anon,authenticated;
drop trigger if exists own_reports_export_cleanup_runs_immutable on private.own_reports_export_cleanup_runs;
create trigger own_reports_export_cleanup_runs_immutable before update or delete
on private.own_reports_export_cleanup_runs for each row
execute function private.prevent_own_reports_export_cleanup_run_mutation();

create or replace function private.admin_cleanup_expired_own_reports_export_objects(p_limit integer default 100)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,storage,pg_temp
as $$
declare
  v_deleted_count integer:=0;
  v_orphaned_count integer:=0;
  v_pending_count integer:=0;
  v_deleted_paths jsonb:='[]'::jsonb;
  v_run_id uuid:=gen_random_uuid();
  v_started_at timestamptz:=clock_timestamp();
begin
  if coalesce(auth.role(),'postgres') not in ('postgres','service_role') then
    raise exception 'Own Reports export cleanup requires trusted worker context' using errcode='42501';
  end if;
  if p_limit is null or p_limit<1 or p_limit>500 then
    raise exception 'Own Reports cleanup limit must be between 1 and 500' using errcode='22023';
  end if;

  begin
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

    select count(*)::integer into v_pending_count
    from (
      select o.name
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
      group by o.name,o.created_at
      having coalesce(max(d.expires_at),o.created_at)<=now()
    ) pending;

    insert into private.own_reports_export_cleanup_runs(
      id,status,run_source,started_at,completed_at,deleted_count,orphaned_count,pending_expired_object_count,actor_id
    ) values(
      v_run_id,'completed',
      case when auth.role() is null then 'scheduled' else 'service_role' end,
      v_started_at,clock_timestamp(),v_deleted_count,v_orphaned_count,v_pending_count,auth.uid()
    );
  exception when others then
    insert into private.own_reports_export_cleanup_runs(
      id,status,run_source,started_at,completed_at,error_code,error_message,actor_id
    ) values(
      v_run_id,'failed',
      case when auth.role() is null then 'scheduled' else 'service_role' end,
      v_started_at,clock_timestamp(),SQLSTATE,left(SQLERRM,500),auth.uid()
    );
    raise;
  end;

  return jsonb_build_object(
    'run_id',v_run_id,
    'status','completed',
    'deleted_count',v_deleted_count,
    'orphaned_upload_count',v_orphaned_count,
    'pending_expired_object_count',v_pending_count,
    'deleted_objects',v_deleted_paths,
    'audit_records_retained',true
  );
end $$;

create or replace function private.admin_get_own_reports_cleanup_worker_health()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,storage,cron,pg_temp
as $$
declare
  v_last private.own_reports_export_cleanup_runs%rowtype;
  v_last_success timestamptz;
  v_last_failure timestamptz;
  v_pending integer:=0;
  v_schedule text;
  v_active boolean:=false;
  v_health text;
begin
  if not private.can_manage_staff() then
    raise exception 'Own Reports cleanup worker health requires staff-management permission' using errcode='42501';
  end if;

  select * into v_last from private.own_reports_export_cleanup_runs
    order by completed_at desc,id desc limit 1;
  select max(completed_at) into v_last_success
    from private.own_reports_export_cleanup_runs where status='completed';
  select max(completed_at) into v_last_failure
    from private.own_reports_export_cleanup_runs where status='failed';

  select count(*)::integer into v_pending
  from (
    select o.name
    from storage.objects o
    join private.own_reports_export_events e on e.id::text=split_part(o.name,'/',1)
    left join private.own_reports_export_deliveries d
      on d.export_id=e.id and d.object_path=o.name
    where o.bucket_id='own-report-exports'
      and o.name ~ '^[0-9a-fA-F-]{36}/report\.csv$'
      and o.created_at<=now()-interval '15 minutes'
      and not exists(
        select 1 from private.own_reports_export_deliveries active
        where active.export_id=e.id and active.object_path=o.name and active.expires_at>now()
      )
    group by o.name,o.created_at
    having coalesce(max(d.expires_at),o.created_at)<=now()
  ) pending;

  select job.schedule,job.active into v_schedule,v_active
  from cron.job job where job.jobname='own-reports-export-cleanup' limit 1;

  v_health:=case
    when v_last.id is null then 'never_run'
    when v_last.status='failed' then 'failed'
    when v_last.completed_at<now()-interval '30 minutes' then 'stale'
    else 'healthy'
  end;

  return jsonb_build_object(
    'scope','own',
    'health_status',v_health,
    'schedule',v_schedule,
    'schedule_active',coalesce(v_active,false),
    'last_run_id',v_last.id,
    'last_run_status',v_last.status,
    'last_run_started_at',v_last.started_at,
    'last_run_completed_at',v_last.completed_at,
    'last_deleted_count',v_last.deleted_count,
    'last_orphaned_count',v_last.orphaned_count,
    'last_pending_expired_object_count',v_last.pending_expired_object_count,
    'last_error_code',v_last.error_code,
    'last_error_message',v_last.error_message,
    'last_success_at',v_last_success,
    'last_failure_at',v_last_failure,
    'current_pending_expired_object_count',v_pending
  );
end $$;

revoke all on function private.admin_get_own_reports_cleanup_worker_health()
from public,anon,authenticated;
grant execute on function private.admin_get_own_reports_cleanup_worker_health()
to authenticated;

create or replace function public.admin_get_own_reports_cleanup_worker_health()
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_reports_cleanup_worker_health() $$;

revoke all on function public.admin_get_own_reports_cleanup_worker_health()
from public,anon;
grant execute on function public.admin_get_own_reports_cleanup_worker_health()
to authenticated;
