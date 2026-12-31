-- Durable Own PIM CSV import jobs with persisted preview, checkpoint, history and cancellation.
create table if not exists public.own_product_pim_import_jobs (
  id text primary key default gen_random_uuid()::text,
  category_id text not null,
  file_name text not null,
  payload_rows jsonb not null check(jsonb_typeof(payload_rows)='array'),
  mode text check(mode in ('atomic','partial')),
  status text not null default 'previewed'
    check(status in ('previewed','applying','completed','cancelled','failed')),
  total_rows integer not null check(total_rows between 1 and 1000),
  valid_rows integer not null default 0,
  invalid_rows integer not null default 0,
  next_offset integer not null default 0,
  saved_count integer not null default 0,
  failed_count integer not null default 0,
  last_error text,
  created_by uuid not null default auth.uid(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  completed_at timestamptz,
  cancelled_at timestamptz
);
create index if not exists own_pim_import_jobs_category_idx
  on public.own_product_pim_import_jobs(category_id,created_at desc);
create index if not exists own_pim_import_jobs_owner_idx
  on public.own_product_pim_import_jobs(created_by,created_at desc);

create table if not exists public.own_product_pim_import_job_rows (
  job_id text not null references public.own_product_pim_import_jobs(id) on delete restrict,
  row_number integer not null,
  product_id text,
  status text not null check(status in ('valid','invalid','saved','failed','conflict')),
  errors jsonb not null default '[]'::jsonb check(jsonb_typeof(errors)='array'),
  updated_at timestamptz not null default now(),
  primary key(job_id,row_number)
);
create table if not exists public.own_product_pim_import_job_events (
  id bigint generated always as identity primary key,
  job_id text not null references public.own_product_pim_import_jobs(id) on delete restrict,
  event_type text not null check(event_type in ('created','previewed','apply_started','batch_applied','cancelled','completed','failed')),
  details jsonb not null default '{}'::jsonb,
  actor_id uuid default auth.uid(),
  occurred_at timestamptz not null default now()
);
create index if not exists own_pim_import_job_events_idx
  on public.own_product_pim_import_job_events(job_id,occurred_at desc);

alter table public.own_product_pim_import_jobs enable row level security;
alter table public.own_product_pim_import_job_rows enable row level security;
alter table public.own_product_pim_import_job_events enable row level security;
revoke all on public.own_product_pim_import_jobs,public.own_product_pim_import_job_rows,
 public.own_product_pim_import_job_events from public,anon,authenticated;
grant select on public.own_product_pim_import_jobs,public.own_product_pim_import_job_rows,
 public.own_product_pim_import_job_events to authenticated;
drop policy if exists own_pim_import_jobs_read on public.own_product_pim_import_jobs;
create policy own_pim_import_jobs_read on public.own_product_pim_import_jobs
for select to authenticated using(created_by=auth.uid() and private.can_manage_products());
drop policy if exists own_pim_import_job_rows_read on public.own_product_pim_import_job_rows;
create policy own_pim_import_job_rows_read on public.own_product_pim_import_job_rows
for select to authenticated using(exists(
  select 1 from public.own_product_pim_import_jobs j
  where j.id=job_id and j.created_by=auth.uid() and private.can_manage_products()
));
drop policy if exists own_pim_import_job_events_read on public.own_product_pim_import_job_events;
create policy own_pim_import_job_events_read on public.own_product_pim_import_job_events
for select to authenticated using(exists(
  select 1 from public.own_product_pim_import_jobs j
  where j.id=job_id and j.created_by=auth.uid() and private.can_manage_products()
));

create or replace function private.admin_create_own_pim_import_job(
 p_category_id text,p_file_name text,p_rows jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_job public.own_product_pim_import_jobs%rowtype;
        v_batch jsonb; v_preview jsonb; v_row jsonb; v_offset integer:=0;
        v_valid integer:=0; v_invalid integer:=0; v_total integer;
        v_seen_ids text[]:='{}'; v_product_id text; v_errors jsonb; v_row_status text;
begin
  if not private.can_manage_products() then raise exception 'Own PIM import permission denied' using errcode='42501'; end if;
  if nullif(btrim(p_category_id),'') is null or nullif(btrim(p_file_name),'') is null or
     jsonb_typeof(p_rows)<>'array' then raise exception 'Import job payload invalid' using errcode='22023'; end if;
  v_total:=jsonb_array_length(p_rows);
  if v_total<1 or v_total>1000 then raise exception 'Import job accepts 1–1000 rows' using errcode='22023'; end if;
  insert into public.own_product_pim_import_jobs(category_id,file_name,payload_rows,total_rows)
  values(p_category_id,left(btrim(p_file_name),240),p_rows,v_total) returning * into v_job;
  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
    values(v_job.id,'created',jsonb_build_object('total_rows',v_total,'category_id',p_category_id));
  while v_offset<v_total loop
    select coalesce(jsonb_agg(value order by ordinality),'[]'::jsonb) into v_batch
    from jsonb_array_elements(p_rows) with ordinality x(value,ordinality)
    where ordinality>v_offset and ordinality<=v_offset+100;
    v_preview:=private.admin_preview_own_pim_import(v_batch);
    for v_row in select value from jsonb_array_elements(v_preview->'rows') loop
      v_product_id:=nullif(v_row->>'product_id','');
      v_errors:=coalesce(v_row->'errors','[]'::jsonb);
      v_row_status:=case when (v_row->>'valid')::boolean then 'valid' else 'invalid' end;
      if v_product_id is not null and v_product_id=any(v_seen_ids) then
        v_errors:=v_errors||jsonb_build_array('duplicate product_id across CSV batches');
        v_row_status:='invalid';
      elsif v_product_id is not null then
        v_seen_ids:=array_append(v_seen_ids,v_product_id);
      end if;
      if v_row_status='valid' then v_valid:=v_valid+1; else v_invalid:=v_invalid+1; end if;
      insert into public.own_product_pim_import_job_rows(job_id,row_number,product_id,status,errors)
      values(v_job.id,(v_row->>'row_number')::integer+v_offset,
        v_product_id,v_row_status,v_errors);
    end loop;
    v_offset:=v_offset+100;
  end loop;
  update public.own_product_pim_import_jobs set valid_rows=v_valid,invalid_rows=v_invalid where id=v_job.id returning * into v_job;
  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
    values(v_job.id,'previewed',jsonb_build_object('valid_rows',v_valid,'invalid_rows',v_invalid));
  return jsonb_build_object('job_id',v_job.id,'status',v_job.status,'total_rows',v_total,
    'valid_rows',v_valid,'invalid_rows',v_invalid,'next_offset',0);
end $$;

create or replace function private.admin_apply_own_pim_import_job_batch(
 p_job_id text,p_mode text,p_batch_size integer default 100
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_job public.own_product_pim_import_jobs%rowtype; v_batch jsonb;
        v_result jsonb; v_row jsonb; v_batch_count integer; v_next integer; v_invalid_count integer:=0;
        v_saved integer:=0; v_failed integer:=0; v_status text;
begin
  select * into v_job from public.own_product_pim_import_jobs where id=p_job_id for update;
  if not found or v_job.created_by<>auth.uid() or not private.can_manage_products() then
    raise exception 'Own PIM import job not found or access denied' using errcode='42501';
  end if;
  if v_job.status in ('completed','cancelled','failed') then
    raise exception 'Import job is not resumable' using errcode='22023';
  end if;
  if p_mode is null or p_mode not in ('atomic','partial') or p_batch_size<1 or p_batch_size>100 then
    raise exception 'Import batch mode/size invalid' using errcode='22023';
  end if;
  if p_mode='atomic' and (v_job.total_rows>100 or v_job.invalid_rows>0 or v_job.next_offset>0 or p_batch_size<v_job.total_rows) then
    raise exception 'Atomic mode requires <=100 valid rows and no previous partial batch' using errcode='22023';
  end if;
  v_batch_count:=case when p_mode='atomic' then v_job.total_rows else least(p_batch_size,v_job.total_rows-v_job.next_offset) end;
  if v_batch_count<=0 then raise exception 'No import rows remain' using errcode='22023'; end if;
  select count(*) filter(where status='invalid')::integer into v_invalid_count
  from public.own_product_pim_import_job_rows
  where job_id=v_job.id and row_number>v_job.next_offset and row_number<=v_job.next_offset+v_batch_count;
  select coalesce(jsonb_agg(payload.value order by payload.ordinality),'[]'::jsonb) into v_batch
  from jsonb_array_elements(v_job.payload_rows) with ordinality payload(value,ordinality)
  join public.own_product_pim_import_job_rows job_row
    on job_row.job_id=v_job.id and job_row.row_number=payload.ordinality
  where payload.ordinality>v_job.next_offset and payload.ordinality<=v_job.next_offset+v_batch_count
    and job_row.status='valid';

  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
    values(v_job.id,'apply_started',jsonb_build_object('mode',p_mode,'offset',v_job.next_offset,'batch_size',v_batch_count));
  if jsonb_array_length(v_batch)>0 then
    v_result:=private.admin_apply_own_pim_import(v_batch,p_mode);
    v_saved:=(v_result->>'saved_count')::integer;
    v_failed:=(v_result->>'failed_count')::integer;
    for v_row in select value from jsonb_array_elements(v_result->'rows') loop
      update public.own_product_pim_import_job_rows set
        status=case when v_row->>'status'='saved' then 'saved' else 'failed' end,
        errors=case when v_row->>'message' is null then '[]'::jsonb
          else jsonb_build_array(v_row->>'message') end,updated_at=now()
      where job_id=v_job.id and product_id=v_row->>'product_id' and status='valid';
    end loop;
  end if;
  v_failed:=v_failed+coalesce(v_invalid_count,0);
  v_next:=v_job.next_offset+v_batch_count;
  v_status:=case when v_next>=v_job.total_rows then 'completed' else 'applying' end;
  update public.own_product_pim_import_jobs set
    mode=p_mode,status=v_status,next_offset=v_next,
    saved_count=saved_count+v_saved,failed_count=failed_count+v_failed,
    updated_at=now(),completed_at=case when v_status='completed' then now() else null end,
    last_error=null
  where id=v_job.id returning * into v_job;
  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
    values(v_job.id,case when v_status='completed' then 'completed' else 'batch_applied' end,
      jsonb_build_object('next_offset',v_next,'saved_count',v_saved,'failed_count',v_failed,'status',v_status));
  return jsonb_build_object(
    'job_id',v_job.id,'status',v_job.status,'next_offset',v_job.next_offset,
    'total_rows',v_job.total_rows,'saved_count',v_job.saved_count,'failed_count',v_job.failed_count
  );
end $$;

create or replace function private.admin_cancel_own_pim_import_job(p_job_id text)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_pim_import_jobs%rowtype;
begin
  select * into v from public.own_product_pim_import_jobs where id=p_job_id for update;
  if not found or v.created_by<>auth.uid() or not private.can_manage_products() then
    raise exception 'Own PIM import job not found or access denied' using errcode='42501';
  end if;
  if v.status in ('completed','cancelled') then raise exception 'Import job is already closed' using errcode='22023'; end if;
  update public.own_product_pim_import_jobs set status='cancelled',cancelled_at=now(),updated_at=now()
    where id=p_job_id returning * into v;
  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
    values(v.id,'cancelled',jsonb_build_object('next_offset',v.next_offset,'saved_count',v.saved_count));
  return jsonb_build_object('job_id',v.id,'status',v.status,'next_offset',v.next_offset,'saved_count',v.saved_count);
end $$;

create or replace function private.admin_list_own_pim_import_jobs(p_category_id text,p_limit integer default 50)
returns setof public.own_product_pim_import_jobs
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.can_manage_products() or p_limit<1 or p_limit>100 then
    raise exception 'Own PIM import history access denied' using errcode='42501';
  end if;
  return query select * from public.own_product_pim_import_jobs
    where category_id=p_category_id and created_by=auth.uid()
    order by created_at desc limit p_limit;
end $$;

create or replace function public.admin_create_own_pim_import_job(p_category_id text,p_file_name text,p_rows jsonb)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_create_own_pim_import_job($1,$2,$3) $$;
create or replace function public.admin_apply_own_pim_import_job_batch(p_job_id text,p_mode text,p_batch_size integer default 100)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_apply_own_pim_import_job_batch($1,$2,$3) $$;
create or replace function public.admin_cancel_own_pim_import_job(p_job_id text)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_cancel_own_pim_import_job($1) $$;
create or replace function public.admin_list_own_pim_import_jobs(p_category_id text,p_limit integer default 50)
returns setof public.own_product_pim_import_jobs
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_pim_import_jobs($1,$2) $$;

revoke all on function private.admin_create_own_pim_import_job(text,text,jsonb),
 private.admin_apply_own_pim_import_job_batch(text,text,integer),
 private.admin_cancel_own_pim_import_job(text),
 private.admin_list_own_pim_import_jobs(text,integer),
 public.admin_create_own_pim_import_job(text,text,jsonb),
 public.admin_apply_own_pim_import_job_batch(text,text,integer),
 public.admin_cancel_own_pim_import_job(text),
 public.admin_list_own_pim_import_jobs(text,integer) from public,anon;
grant execute on function private.admin_create_own_pim_import_job(text,text,jsonb),
 private.admin_apply_own_pim_import_job_batch(text,text,integer),
 private.admin_cancel_own_pim_import_job(text),
 private.admin_list_own_pim_import_jobs(text,integer),
 public.admin_create_own_pim_import_job(text,text,jsonb),
 public.admin_apply_own_pim_import_job_batch(text,text,integer),
 public.admin_cancel_own_pim_import_job(text),
 public.admin_list_own_pim_import_jobs(text,integer) to authenticated;

comment on table public.own_product_pim_import_jobs is
'Durable Own PIM CSV import jobs with persisted normalized rows, preview outcomes, apply checkpoint and cancellation state.';

create or replace function private.admin_list_own_pim_import_job_rows(p_job_id text)
returns setof public.own_product_pim_import_job_rows
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not exists(select 1 from public.own_product_pim_import_jobs j
      where j.id=p_job_id and j.created_by=auth.uid() and private.can_manage_products()) then
    raise exception 'Own PIM import job access denied' using errcode='42501';
  end if;
  return query select * from public.own_product_pim_import_job_rows
    where job_id=p_job_id order by row_number limit 1000;
end $$;

create or replace function public.admin_list_own_pim_import_job_rows(p_job_id text)
returns setof public.own_product_pim_import_job_rows
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_pim_import_job_rows($1) $$;

revoke all on function private.admin_list_own_pim_import_job_rows(text),
 public.admin_list_own_pim_import_job_rows(text) from public,anon;
grant execute on function private.admin_list_own_pim_import_job_rows(text),
 public.admin_list_own_pim_import_job_rows(text) to authenticated;
