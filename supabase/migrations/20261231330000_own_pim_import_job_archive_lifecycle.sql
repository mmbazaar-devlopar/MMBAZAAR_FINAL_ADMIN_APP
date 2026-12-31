-- Non-destructive archive lifecycle for Own PIM durable import jobs.
alter table public.own_product_pim_import_jobs
  add column if not exists archived_at timestamptz,
  add column if not exists archived_by uuid,
  add column if not exists archive_reason text;

alter table public.own_product_pim_import_job_events
  drop constraint if exists own_product_pim_import_job_events_event_type_check;
alter table public.own_product_pim_import_job_events
  add constraint own_product_pim_import_job_events_event_type_check
  check(event_type in ('created','previewed','apply_started','batch_applied','cancelled','completed','failed',
    'mapping_reviewed','row_corrected','archived','restored'));

create or replace function private.admin_archive_own_pim_import_job(
  p_job_id text,p_reason text
) returns jsonb
language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_pim_import_jobs%rowtype;
begin
  select * into v from public.own_product_pim_import_jobs where id=p_job_id for update;
  if not found or v.created_by<>auth.uid() or not private.can_manage_products() then
    raise exception 'Own PIM import job not found or access denied' using errcode='42501';
  end if;
  if v.status not in ('completed','cancelled','failed') then
    raise exception 'Only terminal import jobs can be archived' using errcode='22023';
  end if;
  if v.archived_at is not null then raise exception 'Import job is already archived' using errcode='22023'; end if;
  if length(btrim(coalesce(p_reason,'')))<3 or length(btrim(p_reason))>300 then
    raise exception 'Archive reason must contain 3–300 characters' using errcode='22023';
  end if;
  update public.own_product_pim_import_jobs
  set archived_at=now(),archived_by=auth.uid(),archive_reason=btrim(p_reason),updated_at=now()
  where id=p_job_id returning * into v;
  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
  values(p_job_id,'archived',jsonb_build_object('reason',v.archive_reason,'archived_at',v.archived_at));
  return jsonb_build_object('job_id',v.id,'archived_at',v.archived_at,'archive_reason',v.archive_reason);
end $$;

create or replace function private.admin_restore_own_pim_import_job(p_job_id text)
returns jsonb
language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_pim_import_jobs%rowtype;
begin
  select * into v from public.own_product_pim_import_jobs where id=p_job_id for update;
  if not found or v.created_by<>auth.uid() or not private.can_manage_products() then
    raise exception 'Own PIM import job not found or access denied' using errcode='42501';
  end if;
  if v.archived_at is null then raise exception 'Import job is not archived' using errcode='22023'; end if;
  update public.own_product_pim_import_jobs
  set archived_at=null,archived_by=null,archive_reason=null,updated_at=now()
  where id=p_job_id returning * into v;
  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
  values(p_job_id,'restored',jsonb_build_object('restored_at',now()));
  return jsonb_build_object('job_id',v.id,'archived_at',null);
end $$;

create or replace function public.admin_archive_own_pim_import_job(p_job_id text,p_reason text)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_archive_own_pim_import_job($1,$2) $$;
create or replace function public.admin_restore_own_pim_import_job(p_job_id text)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_restore_own_pim_import_job($1) $$;

revoke all on function private.admin_archive_own_pim_import_job(text,text),
 private.admin_restore_own_pim_import_job(text),
 public.admin_archive_own_pim_import_job(text,text),
 public.admin_restore_own_pim_import_job(text) from public,anon;
grant execute on function private.admin_archive_own_pim_import_job(text,text),
 private.admin_restore_own_pim_import_job(text),
 public.admin_archive_own_pim_import_job(text,text),
 public.admin_restore_own_pim_import_job(text) to authenticated;

comment on column public.own_product_pim_import_jobs.archived_at is
'Non-destructive operator archive marker. Import payload, row results and event history are retained.';
