-- Own PIM import before/after snapshots and guarded compensation for committed partial batches.
alter table public.own_product_pim_import_job_rows
  add column if not exists before_values jsonb not null default '{}'::jsonb
    check(jsonb_typeof(before_values)='object'),
  add column if not exists after_values jsonb not null default '{}'::jsonb
    check(jsonb_typeof(after_values)='object'),
  add column if not exists applied_at timestamptz,
  add column if not exists compensation_status text not null default 'not_applicable'
    check(compensation_status in ('not_applicable','pending','compensated','conflict')),
  add column if not exists compensation_details jsonb not null default '{}'::jsonb
    check(jsonb_typeof(compensation_details)='object'),
  add column if not exists compensated_at timestamptz;

alter table public.own_product_pim_import_job_events
  drop constraint if exists own_product_pim_import_job_events_event_type_check;
alter table public.own_product_pim_import_job_events
  add constraint own_product_pim_import_job_events_event_type_check
  check(event_type in ('created','previewed','apply_started','batch_applied','cancelled','completed','failed',
    'mapping_reviewed','row_corrected','archived','restored',
    'compensation_previewed','compensation_completed','compensation_conflict'));

create or replace function private.admin_apply_own_pim_import_job_batch(
 p_job_id text,p_mode text,p_batch_size integer default 100
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_job public.own_product_pim_import_jobs%rowtype;
  v_batch jsonb;
  v_result jsonb;
  v_row jsonb;
  v_before jsonb;
  v_after jsonb;
  v_before_by_product jsonb:='{}'::jsonb;
  v_batch_count integer;
  v_next integer;
  v_invalid_count integer:=0;
  v_saved integer:=0;
  v_failed integer:=0;
  v_status text;
  v_product_id text;
begin
  select * into v_job from public.own_product_pim_import_jobs where id=p_job_id for update;
  if not found or v_job.created_by<>auth.uid() or not private.can_manage_products() then
    raise exception 'Own PIM import job not found or access denied' using errcode='42501';
  end if;
  if v_job.status in ('completed','cancelled','failed') or v_job.archived_at is not null then
    raise exception 'Import job is not resumable' using errcode='22023';
  end if;
  if p_mode is null or p_mode not in ('atomic','partial') or p_batch_size<1 or p_batch_size>100 then
    raise exception 'Import batch mode/size invalid' using errcode='22023';
  end if;
  if p_mode='atomic' and (v_job.total_rows>100 or v_job.invalid_rows>0 or
      v_job.next_offset>0 or p_batch_size<v_job.total_rows) then
    raise exception 'Atomic mode requires <=100 valid rows and no previous partial batch' using errcode='22023';
  end if;

  v_batch_count:=case when p_mode='atomic' then v_job.total_rows
    else least(p_batch_size,v_job.total_rows-v_job.next_offset) end;
  if v_batch_count<=0 then raise exception 'No import rows remain' using errcode='22023'; end if;

  select count(*) filter(where status='invalid')::integer into v_invalid_count
  from public.own_product_pim_import_job_rows
  where job_id=v_job.id and row_number>v_job.next_offset
    and row_number<=v_job.next_offset+v_batch_count;

  select coalesce(jsonb_agg(payload.value order by payload.ordinality),'[]'::jsonb) into v_batch
  from jsonb_array_elements(v_job.payload_rows) with ordinality payload(value,ordinality)
  join public.own_product_pim_import_job_rows job_row
    on job_row.job_id=v_job.id and job_row.row_number=payload.ordinality
  where payload.ordinality>v_job.next_offset
    and payload.ordinality<=v_job.next_offset+v_batch_count
    and job_row.status='valid';

  -- Capture the exact pre-write values for every attribute in this batch.
  for v_row in select value from jsonb_array_elements(v_batch) loop
    v_product_id:=v_row->>'product_id';
    select coalesce(jsonb_object_agg(input.key,coalesce(current_value.value,'null'::jsonb)),'{}'::jsonb)
      into v_before
    from jsonb_each(coalesce(v_row->'values','{}'::jsonb)) input
    left join public.own_product_attribute_values current_value
      on current_value.product_id=v_product_id and current_value.attribute_id=input.key;
    v_before_by_product:=jsonb_set(v_before_by_product,ARRAY[v_product_id],v_before,true);
  end loop;

  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
  values(v_job.id,'apply_started',jsonb_build_object(
    'mode',p_mode,'offset',v_job.next_offset,'batch_size',v_batch_count
  ));

  if jsonb_array_length(v_batch)>0 then
    v_result:=private.admin_apply_own_pim_import(v_batch,p_mode);
    v_saved:=(v_result->>'saved_count')::integer;
    v_failed:=(v_result->>'failed_count')::integer;

    for v_row in select value from jsonb_array_elements(v_result->'rows') loop
      v_product_id:=nullif(v_row->>'product_id','');
      if v_row->>'status'='saved' and v_product_id is not null then
        select coalesce(jsonb_object_agg(input.key,coalesce(current_value.value,'null'::jsonb)),'{}'::jsonb)
          into v_after
        from jsonb_each(coalesce(v_before_by_product->v_product_id,'{}'::jsonb)) input
        left join public.own_product_attribute_values current_value
          on current_value.product_id=v_product_id and current_value.attribute_id=input.key;
        update public.own_product_pim_import_job_rows set
          status='saved',errors='[]'::jsonb,
          before_values=coalesce(v_before_by_product->v_product_id,'{}'::jsonb),
          after_values=v_after,applied_at=now(),compensation_status='pending',
          compensation_details='{}'::jsonb,compensated_at=null,updated_at=now()
        where job_id=v_job.id and product_id=v_product_id and status='valid';
      else
        update public.own_product_pim_import_job_rows set
          status='failed',
          errors=case when v_row->>'message' is null then '[]'::jsonb
            else jsonb_build_array(v_row->>'message') end,
          updated_at=now()
        where job_id=v_job.id and product_id=v_product_id and status='valid';
      end if;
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

create or replace function private.admin_preview_own_pim_import_compensation(p_job_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_job public.own_product_pim_import_jobs%rowtype;
  v_row public.own_product_pim_import_job_rows%rowtype;
  v_key text;
  v_before jsonb;
  v_after jsonb;
  v_current jsonb;
  v_conflicts jsonb;
  v_rows jsonb:='[]'::jsonb;
  v_can boolean;
begin
  select * into v_job from public.own_product_pim_import_jobs
  where id=p_job_id and created_by=auth.uid();
  if not found or not private.can_manage_products() then
    raise exception 'Own PIM import job access denied' using errcode='42501';
  end if;
  for v_row in select * from public.own_product_pim_import_job_rows
    where job_id=p_job_id and status='saved' and compensation_status<>'not_applicable' order by row_number
  loop
    v_conflicts:='[]'::jsonb;
    for v_key in select key from jsonb_each(v_row.after_values) loop
      select value into v_current from public.own_product_attribute_values
      where product_id=v_row.product_id and attribute_id=v_key;
      if not found then v_current:='null'::jsonb; end if;
      if v_current is distinct from v_row.after_values->v_key then
        v_conflicts:=v_conflicts||jsonb_build_array('Current value changed after import: '||v_key);
      end if;
      if v_row.before_values->v_key='null'::jsonb and exists(
        select 1 from public.own_product_attribute_definitions d
        where d.id=v_key and d.is_required
      ) then
        v_conflicts:=v_conflicts||jsonb_build_array('Required attribute cannot be restored to missing: '||v_key);
      end if;
    end loop;
    v_can:=jsonb_array_length(v_conflicts)=0 and v_row.compensation_status<>'compensated';
    v_rows:=v_rows||jsonb_build_array(jsonb_build_object(
      'row_number',v_row.row_number,'product_id',v_row.product_id,
      'compensation_status',v_row.compensation_status,'can_compensate',v_can,
      'attribute_count',jsonb_object_length(v_row.before_values),
      'conflicts',v_conflicts,'compensated_at',v_row.compensated_at
    ));
  end loop;
  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
  values(p_job_id,'compensation_previewed',jsonb_build_object('rows',jsonb_array_length(v_rows)));
  return jsonb_build_object('job_id',p_job_id,'rows',v_rows);
end $$;

create or replace function private.admin_compensate_own_pim_import_job_rows(
 p_job_id text,p_row_numbers integer[] default null
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_job public.own_product_pim_import_jobs%rowtype;
  v_row public.own_product_pim_import_job_rows%rowtype;
  v_key text;
  v_current jsonb;
  v_conflicts jsonb;
  v_rows jsonb:='[]'::jsonb;
  v_status text;
  v_compensated integer:=0;
  v_conflicted integer:=0;
begin
  select * into v_job from public.own_product_pim_import_jobs where id=p_job_id for update;
  if not found or v_job.created_by<>auth.uid() or not private.can_manage_products() then
    raise exception 'Own PIM import job not found or access denied' using errcode='42501';
  end if;
  if v_job.status not in ('completed','cancelled','failed') then
    raise exception 'Compensation is allowed only after the import job is terminal' using errcode='22023';
  end if;
  if v_job.archived_at is not null then raise exception 'Restore the import job before compensation' using errcode='22023'; end if;

  for v_row in select * from public.own_product_pim_import_job_rows
    where job_id=p_job_id and status='saved'
      and compensation_status in ('pending','conflict')
      and (p_row_numbers is null or row_number=any(p_row_numbers))
    order by row_number for update
  loop
    v_conflicts:='[]'::jsonb;
    for v_key in select key from jsonb_each(v_row.after_values) loop
      select value into v_current from public.own_product_attribute_values
      where product_id=v_row.product_id and attribute_id=v_key;
      if not found then v_current:='null'::jsonb; end if;
      if v_current is distinct from v_row.after_values->v_key then
        v_conflicts:=v_conflicts||jsonb_build_array('Current value changed after import: '||v_key);
      end if;
      if v_row.before_values->v_key='null'::jsonb and exists(
        select 1 from public.own_product_attribute_definitions d
        where d.id=v_key and d.is_required
      ) then
        v_conflicts:=v_conflicts||jsonb_build_array('Required attribute cannot be restored to missing: '||v_key);
      end if;
    end loop;

    if jsonb_array_length(v_conflicts)>0 then
      v_status:='conflict';
      v_conflicted:=v_conflicted+1;
      update public.own_product_pim_import_job_rows set
        compensation_status='conflict',compensation_details=jsonb_build_object('conflicts',v_conflicts),
        updated_at=now()
      where job_id=p_job_id and row_number=v_row.row_number;
      v_rows:=v_rows||jsonb_build_array(jsonb_build_object(
        'row_number',v_row.row_number,'product_id',v_row.product_id,
        'status',v_status,'conflicts',v_conflicts
      ));
    else
      begin
        perform private.admin_save_own_pim_values(v_row.product_id,v_row.before_values);
        v_status:='compensated';
        v_compensated:=v_compensated+1;
        update public.own_product_pim_import_job_rows set
          compensation_status='compensated',compensation_details='{}'::jsonb,
          compensated_at=now(),updated_at=now()
        where job_id=p_job_id and row_number=v_row.row_number;
        v_rows:=v_rows||jsonb_build_array(jsonb_build_object(
          'row_number',v_row.row_number,'product_id',v_row.product_id,
          'status',v_status,'conflicts','[]'::jsonb
        ));
      exception when others then
        v_status:='conflict';
        v_conflicted:=v_conflicted+1;
        v_conflicts:=jsonb_build_array(left(sqlerrm,240));
        update public.own_product_pim_import_job_rows set
          compensation_status='conflict',compensation_details=jsonb_build_object('conflicts',v_conflicts),
          updated_at=now()
        where job_id=p_job_id and row_number=v_row.row_number;
        v_rows:=v_rows||jsonb_build_array(jsonb_build_object(
          'row_number',v_row.row_number,'product_id',v_row.product_id,
          'status',v_status,'conflicts',v_conflicts
        ));
      end;
    end if;
  end loop;

  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
  values(p_job_id,case when v_conflicted>0 then 'compensation_conflict' else 'compensation_completed' end,
    jsonb_build_object('compensated_count',v_compensated,'conflict_count',v_conflicted,'rows',v_rows));
  return jsonb_build_object('job_id',p_job_id,'compensated_count',v_compensated,
    'conflict_count',v_conflicted,'rows',v_rows);
end $$;

create or replace function public.admin_preview_own_pim_import_compensation(p_job_id text)
returns jsonb language sql stable security invoker set search_path=public,private,pg_temp
as $$ select private.admin_preview_own_pim_import_compensation($1) $$;
create or replace function public.admin_compensate_own_pim_import_job_rows(
 p_job_id text,p_row_numbers integer[] default null
) returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_compensate_own_pim_import_job_rows($1,$2) $$;

revoke all on function private.admin_preview_own_pim_import_compensation(text),
 private.admin_compensate_own_pim_import_job_rows(text,integer[]),
 public.admin_preview_own_pim_import_compensation(text),
 public.admin_compensate_own_pim_import_job_rows(text,integer[]) from public,anon;
grant execute on function private.admin_preview_own_pim_import_compensation(text),
 private.admin_compensate_own_pim_import_job_rows(text,integer[]),
 public.admin_preview_own_pim_import_compensation(text),
 public.admin_compensate_own_pim_import_job_rows(text,integer[]) to authenticated;

comment on table public.own_product_pim_import_job_rows is
'Own PIM import row outcomes with immutable before/after attribute snapshots and guarded compensation state.';
