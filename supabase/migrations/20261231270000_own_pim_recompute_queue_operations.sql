-- Own PIM queue monitoring and explicit failed-job retry controls.
create or replace function private.admin_list_own_pim_recompute_jobs(
 p_category_id text,p_status text default null,p_limit integer default 50,p_offset integer default 0
) returns table(
 job_id bigint,product_id text,product_title text,reason text,status text,
 attempts integer,available_at timestamptz,lease_expires_at timestamptz,
 last_error text,requested_at timestamptz,completed_at timestamptz
) language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.can_manage_products() or not exists(
    select 1 from public.categories c where c.id=p_category_id
  ) then raise exception 'Own PIM queue permission denied' using errcode='42501'; end if;
  if p_status is not null and p_status not in ('pending','processing','completed','failed') then
    raise exception 'Invalid queue status' using errcode='22023';
  end if;
  if p_limit<1 or p_limit>100 or p_offset<0 then raise exception 'Invalid pagination' using errcode='22023'; end if;
  return query
  select j.id,j.product_id,p.title,j.reason,j.status,j.attempts,j.available_at,
    j.lease_expires_at,j.last_error,j.requested_at,j.completed_at
  from public.own_product_pim_recompute_jobs j
  join public.products p on p.id=j.product_id and p.supplier_id='own'
  where p.category_id=p_category_id and (p_status is null or j.status=p_status)
  order by j.requested_at desc,j.id desc limit p_limit offset p_offset;
end $$;

create or replace function private.admin_retry_own_pim_recompute_job(p_job_id bigint)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_pim_recompute_jobs%rowtype;
begin
  select * into v from public.own_product_pim_recompute_jobs where id=p_job_id for update;
  if not found or not private.own_pim_product_allowed(v.product_id) then
    raise exception 'Own PIM queue job not found or access denied' using errcode='42501';
  end if;
  if v.status<>'failed' then raise exception 'Only failed jobs can be manually retried' using errcode='22023'; end if;
  update public.own_product_pim_recompute_jobs set
    status='pending',attempts=0,available_at=now(),lease_token=null,
    lease_expires_at=null,last_error=null,completed_at=null,requested_at=now()
  where id=p_job_id returning * into v;
  return jsonb_build_object('job_id',v.id,'status',v.status,'product_id',v.product_id);
end $$;

create or replace function public.admin_list_own_pim_recompute_jobs(
 p_category_id text,p_status text default null,p_limit integer default 50,p_offset integer default 0
) returns table(job_id bigint,product_id text,product_title text,reason text,status text,
 attempts integer,available_at timestamptz,lease_expires_at timestamptz,last_error text,
 requested_at timestamptz,completed_at timestamptz)
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_pim_recompute_jobs($1,$2,$3,$4) $$;
create or replace function public.admin_retry_own_pim_recompute_job(p_job_id bigint)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_retry_own_pim_recompute_job($1) $$;

revoke all on function private.admin_list_own_pim_recompute_jobs(text,text,integer,integer),
 public.admin_list_own_pim_recompute_jobs(text,text,integer,integer),
 private.admin_retry_own_pim_recompute_job(bigint),
 public.admin_retry_own_pim_recompute_job(bigint) from public,anon;
grant execute on function private.admin_list_own_pim_recompute_jobs(text,text,integer,integer),
 public.admin_list_own_pim_recompute_jobs(text,text,integer,integer),
 private.admin_retry_own_pim_recompute_job(bigint),
 public.admin_retry_own_pim_recompute_job(bigint) to authenticated;
