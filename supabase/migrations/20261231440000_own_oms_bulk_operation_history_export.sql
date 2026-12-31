-- Creator-scoped bulk operation history and immutable per-row outcome export audit.
create table if not exists own_business.order_bulk_operation_export_events (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null references own_business.order_bulk_operation_jobs(id) on delete restrict,
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  row_count integer not null check(row_count between 0 and 100),
  occurred_at timestamptz not null default now()
);
alter table own_business.order_bulk_operation_export_events enable row level security;
revoke all on own_business.order_bulk_operation_export_events from public,anon,authenticated;
drop policy if exists own_order_bulk_export_events_read on own_business.order_bulk_operation_export_events;
create policy own_order_bulk_export_events_read on own_business.order_bulk_operation_export_events
for select to authenticated using(actor_id=auth.uid() and private.can_manage_orders());

create or replace function private.reject_own_order_bulk_export_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Bulk export audit is append-only' using errcode='55000'; end $$;
drop trigger if exists own_order_bulk_export_events_immutable on own_business.order_bulk_operation_export_events;
create trigger own_order_bulk_export_events_immutable before update or delete on own_business.order_bulk_operation_export_events
for each row execute function private.reject_own_order_bulk_export_event_mutation();

create or replace function private.admin_list_own_order_bulk_operations(p_limit integer default 50)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_orders() or p_limit<1 or p_limit>100 then
   raise exception 'Bulk operation history access denied' using errcode='42501';
 end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'job_id',j.id,'action',j.action,'status',j.status,'total_rows',j.total_rows,
   'eligible_rows',j.eligible_rows,'applied_rows',j.applied_rows,'blocked_rows',j.blocked_rows,
   'failed_rows',j.failed_rows,'created_at',j.created_at,'completed_at',j.completed_at
 ) order by j.created_at desc),'[]'::jsonb) into v_rows
 from (
   select * from own_business.order_bulk_operation_jobs
   where created_by=auth.uid()
   order by created_at desc limit p_limit
 ) j;
 return v_rows;
end $$;

create or replace function private.admin_export_own_order_bulk_operation(p_job_id uuid)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_job own_business.order_bulk_operation_jobs%rowtype;v_rows jsonb;v_count integer;
begin
 select * into v_job from own_business.order_bulk_operation_jobs
 where id=p_job_id and created_by=auth.uid();
 if not found or not private.can_manage_orders() then
   raise exception 'Bulk operation export access denied' using errcode='42501';
 end if;
 select count(*)::integer,coalesce(jsonb_agg(jsonb_build_object(
   'row_number',r.row_number,'order_id',r.order_id,'status',r.status,
   'reason',r.reason,'error',r.error,'before_state',r.before_state,'after_state',r.after_state
 ) order by r.row_number),'[]'::jsonb) into v_count,v_rows
 from own_business.order_bulk_operation_job_rows r where r.job_id=p_job_id;
 insert into own_business.order_bulk_operation_export_events(job_id,row_count)
 values(p_job_id,v_count);
 return jsonb_build_object(
   'job_id',v_job.id,'action',v_job.action,'status',v_job.status,
   'created_at',v_job.created_at,'completed_at',v_job.completed_at,
   'total_rows',v_job.total_rows,'eligible_rows',v_job.eligible_rows,
   'applied_rows',v_job.applied_rows,'blocked_rows',v_job.blocked_rows,
   'failed_rows',v_job.failed_rows,'rows',v_rows
 );
end $$;

create or replace function public.admin_list_own_order_bulk_operations(p_limit integer default 50)
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_list_own_order_bulk_operations($1) $$;
create or replace function public.admin_export_own_order_bulk_operation(p_job_id uuid)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_export_own_order_bulk_operation($1) $$;

revoke all on function private.admin_list_own_order_bulk_operations(integer),
 private.admin_export_own_order_bulk_operation(uuid),
 public.admin_list_own_order_bulk_operations(integer),
 public.admin_export_own_order_bulk_operation(uuid) from public,anon;
grant execute on function private.admin_list_own_order_bulk_operations(integer),
 private.admin_export_own_order_bulk_operation(uuid),
 public.admin_list_own_order_bulk_operations(integer),
 public.admin_export_own_order_bulk_operation(uuid) to authenticated;

comment on table own_business.order_bulk_operation_export_events is
'Append-only audit for creator-scoped bulk operation row outcome exports.';
