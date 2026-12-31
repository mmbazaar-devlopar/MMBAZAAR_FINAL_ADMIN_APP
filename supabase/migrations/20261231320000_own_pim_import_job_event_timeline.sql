-- Read-only, creator-scoped Own PIM import event timeline.
create or replace function private.admin_list_own_pim_import_job_events(p_job_id text)
returns setof public.own_product_pim_import_job_events
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not exists(select 1 from public.own_product_pim_import_jobs j
      where j.id=p_job_id and j.created_by=auth.uid() and private.can_manage_products()) then
    raise exception 'Own PIM import job access denied' using errcode='42501';
  end if;
  return query select * from public.own_product_pim_import_job_events
    where job_id=p_job_id order by occurred_at,id limit 200;
end $$;

create or replace function public.admin_list_own_pim_import_job_events(p_job_id text)
returns setof public.own_product_pim_import_job_events
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_pim_import_job_events($1) $$;

revoke all on function private.admin_list_own_pim_import_job_events(text),
 public.admin_list_own_pim_import_job_events(text) from public,anon;
grant execute on function private.admin_list_own_pim_import_job_events(text),
 public.admin_list_own_pim_import_job_events(text) to authenticated;

comment on function public.admin_list_own_pim_import_job_events(text) is
'Creator-scoped immutable event timeline for Own PIM durable CSV import jobs.';
