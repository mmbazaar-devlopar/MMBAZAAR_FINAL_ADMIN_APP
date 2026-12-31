-- Queue-driven Own PIM completeness recomputation for large category/product volumes.
create table if not exists public.own_product_pim_recompute_jobs (
  id bigint generated always as identity primary key,
  product_id text not null references public.products(id) on delete restrict,
  reason text not null check(reason in ('product_created','product_category_changed','attribute_value_changed','attribute_rule_changed','template_changed','manual')),
  status text not null default 'pending' check(status in ('pending','processing','completed','failed')),
  attempts integer not null default 0 check(attempts>=0),
  available_at timestamptz not null default now(),
  lease_token text,
  lease_expires_at timestamptz,
  last_error text,
  requested_at timestamptz not null default now(),
  completed_at timestamptz
);
create index if not exists own_pim_recompute_jobs_ready_idx
  on public.own_product_pim_recompute_jobs(status,available_at,requested_at);
create unique index if not exists own_pim_recompute_one_open_job_per_product
  on public.own_product_pim_recompute_jobs(product_id) where status in ('pending','processing');

alter table public.own_product_pim_recompute_jobs enable row level security;
revoke all on public.own_product_pim_recompute_jobs from public,anon,authenticated;
grant select on public.own_product_pim_recompute_jobs to authenticated;
drop policy if exists own_pim_recompute_jobs_read on public.own_product_pim_recompute_jobs;
create policy own_pim_recompute_jobs_read on public.own_product_pim_recompute_jobs
for select to authenticated using(private.own_pim_product_allowed(product_id));

create or replace function private.own_pim_enqueue_recompute(p_product_id text,p_reason text)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if p_reason not in ('product_created','product_category_changed','attribute_value_changed','attribute_rule_changed','template_changed','manual') then
    raise exception 'Invalid Own PIM recompute reason' using errcode='22023';
  end if;
  if exists(select 1 from public.products p where p.id=p_product_id and p.supplier_id='own') then
    insert into public.own_product_pim_recompute_jobs(product_id,reason)
    values(p_product_id,p_reason)
    on conflict(product_id) where status in ('pending','processing') do nothing;
  end if;
end $$;

create or replace function private.own_pim_completeness_refresh_trigger()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_product_id text; v_category_id text; v_old_category_id text; v_reason text;
begin
  if tg_table_name='own_product_attribute_values' then
    v_product_id:=case when tg_op='DELETE' then old.product_id else new.product_id end;
    perform private.own_pim_enqueue_recompute(v_product_id,'attribute_value_changed');
    if tg_op='DELETE' then return old; else return new; end if;
  elsif tg_table_name='products' then
    if new.supplier_id='own' then
      perform private.own_pim_enqueue_recompute(new.id,
        case when tg_op='INSERT' then 'product_created' else 'product_category_changed' end);
    end if;
    return new;
  end if;

  if tg_op<>'INSERT' then v_old_category_id:=old.category_id; end if;
  if tg_op<>'DELETE' then v_category_id:=new.category_id; end if;
  v_reason:=case when tg_table_name='own_product_attribute_templates' then 'template_changed' else 'attribute_rule_changed' end;
  insert into public.own_product_pim_recompute_jobs(product_id,reason)
  select p.id,v_reason from public.products p
  where p.supplier_id='own' and
    ((v_category_id is null and tg_table_name='own_product_attribute_definitions')
     or p.category_id=v_category_id
     or (v_old_category_id is not null and p.category_id=v_old_category_id))
  on conflict(product_id) where status in ('pending','processing') do nothing;
  if tg_op='DELETE' then return old; else return new; end if;
end $$;

create or replace function private.admin_get_own_product_pim_overview(p_product_id text)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_category text; v_template public.own_product_attribute_templates%rowtype;
        v_required jsonb; v_missing jsonb; v_required_count integer; v_completed integer;
        v_percent numeric(5,2); v_fingerprint text; v_snapshot public.own_product_pim_completeness_snapshots%rowtype;
begin
  if coalesce(auth.role(),'')<>'service_role' and not private.own_pim_product_allowed(p_product_id) then
    raise exception 'Own PIM permission denied' using errcode='42501';
  end if;
  select category_id into v_category from public.products where id=p_product_id and supplier_id='own';
  if not found then raise exception 'Own product not found' using errcode='P0002'; end if;
  select * into v_template from public.own_product_attribute_templates
    where category_id=coalesce(v_category,'') and is_active limit 1;
  if found then
    v_required:=v_template.required_attribute_ids;
  else
    select coalesce(jsonb_agg(d.id order by d.sort_order,d.display_name),'[]'::jsonb)
      into v_required from public.own_product_attribute_definitions d
      where d.is_active and d.is_required and (d.category_id is null or d.category_id=v_category);
  end if;
  select count(*)::integer into v_required_count from jsonb_array_elements_text(v_required);
  select coalesce(jsonb_agg(required.id),'[]'::jsonb) into v_missing
  from jsonb_array_elements_text(v_required) required(id)
  where not exists(
    select 1 from public.own_product_attribute_values val
    where val.product_id=p_product_id and val.attribute_id=required.id
      and val.value<>'null'::jsonb and val.value<>'""'::jsonb
      and case when jsonb_typeof(val.value)='array' then jsonb_array_length(val.value)>0 else true end
  );
  v_completed:=greatest(v_required_count-jsonb_array_length(v_missing),0);
  v_percent:=case when v_required_count=0 then 100 else round(v_completed*100.0/v_required_count,2) end;
  v_fingerprint:=md5(jsonb_build_object(
    'category_id',v_category,'template_id',v_template.id,'template_version',coalesce(v_template.version,0),
    'required',v_required,'missing',v_missing
  )::text);
  select * into v_snapshot from public.own_product_pim_completeness_snapshots
    where product_id=p_product_id order by evaluated_at desc,id desc limit 1;
  if not found or v_snapshot.rule_fingerprint<>v_fingerprint then
    insert into public.own_product_pim_completeness_snapshots(
      product_id,category_id,template_id,template_version,required_count,completed_count,
      missing_attribute_ids,completeness_percent,rule_fingerprint
    ) values(p_product_id,v_category,v_template.id,coalesce(v_template.version,0),
      v_required_count,v_completed,v_missing,v_percent,v_fingerprint) returning * into v_snapshot;
  end if;
  return jsonb_build_object(
    'category_id',v_category,
    'template',case when v_template.id is null then null else to_jsonb(v_template) end,
    'completeness',jsonb_build_object(
      'product_id',v_snapshot.product_id,'template_id',v_snapshot.template_id,
      'template_version',v_snapshot.template_version,'required_count',v_snapshot.required_count,
      'completed_count',v_snapshot.completed_count,'missing_attribute_ids',v_snapshot.missing_attribute_ids,
      'completeness_percent',v_snapshot.completeness_percent,'evaluated_at',v_snapshot.evaluated_at
    )
  );
end $$;

create or replace function private.admin_process_own_pim_completeness_jobs(p_limit integer default 50)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare job record; processed integer:=0; failed integer:=0; v_now timestamptz:=now();
begin
  if coalesce(auth.role(),'')<>'service_role' then
    raise exception 'Trusted recompute worker required' using errcode='42501';
  end if;
  if p_limit<1 or p_limit>200 then raise exception 'Worker batch size invalid' using errcode='22023'; end if;
  for job in
    select * from public.own_product_pim_recompute_jobs
    where (status='pending' and available_at<=v_now)
       or (status='processing' and lease_expires_at<=v_now)
    order by requested_at,id
    limit p_limit for update skip locked
  loop
    update public.own_product_pim_recompute_jobs set
      status='processing',attempts=attempts+1,lease_token=gen_random_uuid()::text,
      lease_expires_at=v_now+interval '3 minutes',last_error=null
    where id=job.id;
    begin
      perform private.admin_get_own_product_pim_overview(job.product_id);
      update public.own_product_pim_recompute_jobs set
        status='completed',completed_at=now(),lease_token=null,lease_expires_at=null,last_error=null
      where id=job.id;
      processed:=processed+1;
    exception when others then
      update public.own_product_pim_recompute_jobs set
        status=case when attempts>=5 then 'failed' else 'pending' end,
        available_at=now()+make_interval(secs=>least(900,power(2,least(attempts,9))::integer*10)),
        lease_token=null,lease_expires_at=null,last_error=left(sqlerrm,300)
      where id=job.id;
      failed:=failed+1;
    end;
  end loop;
  return jsonb_build_object('processed',processed,'failed',failed);
end $$;

create or replace function public.admin_process_own_pim_completeness_jobs(p_limit integer default 50)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_process_own_pim_completeness_jobs($1) $$;

revoke all on function private.own_pim_enqueue_recompute(text,text),
 private.admin_process_own_pim_completeness_jobs(integer),
 public.admin_process_own_pim_completeness_jobs(integer) from public,anon,authenticated;
grant execute on function private.admin_process_own_pim_completeness_jobs(integer),
 public.admin_process_own_pim_completeness_jobs(integer) to service_role;

comment on table public.own_product_pim_recompute_jobs is
'Idempotent Own-only completeness recompute queue with worker leases, retries and dead-letter status.';
