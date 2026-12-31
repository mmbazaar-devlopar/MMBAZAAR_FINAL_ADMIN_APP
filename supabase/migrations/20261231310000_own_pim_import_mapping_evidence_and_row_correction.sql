-- Persist reviewed CSV column mapping and identity evidence; allow audited pre-apply row correction.
alter table public.own_product_pim_import_jobs
  add column if not exists mapping_snapshot jsonb not null default '{}'::jsonb
    check(jsonb_typeof(mapping_snapshot)='object'),
  add column if not exists identity_resolution jsonb not null default '[]'::jsonb
    check(jsonb_typeof(identity_resolution)='array');

alter table public.own_product_pim_import_job_rows
  add column if not exists identity_status text
    check(identity_status is null or identity_status in ('matched','ambiguous','conflict','not_found','missing_identifier','manual_match')),
  add column if not exists identity_match_type text,
  add column if not exists identity_candidate_product_ids jsonb not null default '[]'::jsonb
    check(jsonb_typeof(identity_candidate_product_ids)='array');

alter table public.own_product_pim_import_job_events
  drop constraint if exists own_product_pim_import_job_events_event_type_check;
alter table public.own_product_pim_import_job_events
  add constraint own_product_pim_import_job_events_event_type_check
  check(event_type in ('created','previewed','apply_started','batch_applied','cancelled','completed','failed','mapping_reviewed','row_corrected'));

create or replace function private.admin_attach_own_pim_import_identity_snapshot(
  p_job_id text,p_mapping_snapshot jsonb,p_identity_resolution jsonb
) returns jsonb
language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_job public.own_product_pim_import_jobs%rowtype;
        v_item jsonb; v_row_number integer; v_status text;
        v_matched integer:=0; v_unresolved integer:=0;
begin
  select * into v_job from public.own_product_pim_import_jobs
  where id=p_job_id for update;
  if not found or v_job.created_by<>auth.uid() or not private.can_manage_products() then
    raise exception 'Own PIM import job not found or access denied' using errcode='42501';
  end if;
  if v_job.status<>'previewed' or v_job.next_offset<>0 then
    raise exception 'Mapping evidence can only be attached before apply' using errcode='22023';
  end if;
  if jsonb_typeof(p_mapping_snapshot)<>'object' or jsonb_typeof(p_identity_resolution)<>'array'
     or jsonb_array_length(p_identity_resolution)<>v_job.total_rows then
    raise exception 'Mapping evidence does not match import job rows' using errcode='22023';
  end if;

  update public.own_product_pim_import_jobs
  set mapping_snapshot=p_mapping_snapshot,identity_resolution=p_identity_resolution,updated_at=now()
  where id=p_job_id;

  for v_item in select value from jsonb_array_elements(p_identity_resolution) loop
    v_row_number:=(v_item->>'row_number')::integer;
    v_status:=coalesce(v_item->>'status','missing_identifier');
    if v_status='matched' then v_matched:=v_matched+1; else v_unresolved:=v_unresolved+1; end if;
    update public.own_product_pim_import_job_rows set
      identity_status=v_status,
      identity_match_type=nullif(v_item->>'match_type',''),
      identity_candidate_product_ids=coalesce(v_item->'candidate_product_ids','[]'::jsonb),
      product_id=case when v_status='matched' then nullif(v_item->>'product_id','') else null end,
      status=case when v_status='matched' and status='valid' then 'valid' else 'invalid' end,
      errors=case when v_status='matched' then errors
        else errors||jsonb_build_array('Identity resolution: '||v_status) end,
      updated_at=now()
    where job_id=p_job_id and row_number=v_row_number;
  end loop;

  update public.own_product_pim_import_jobs set
    valid_rows=(select count(*) from public.own_product_pim_import_job_rows where job_id=p_job_id and status='valid'),
    invalid_rows=(select count(*) from public.own_product_pim_import_job_rows where job_id=p_job_id and status='invalid'),
    updated_at=now()
  where id=p_job_id;

  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
  values(p_job_id,'mapping_reviewed',jsonb_build_object(
    'mapped_columns',p_mapping_snapshot,'matched_rows',v_matched,'unresolved_rows',v_unresolved
  ));
  return jsonb_build_object('job_id',p_job_id,'matched_rows',v_matched,'unresolved_rows',v_unresolved);
end $$;

create or replace function private.admin_correct_own_pim_import_job_row(
  p_job_id text,p_row_number integer,p_product_id text
) returns jsonb
language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_job public.own_product_pim_import_jobs%rowtype;
        v_row public.own_product_pim_import_job_rows%rowtype;
        v_payload jsonb; v_preview jsonb; v_preview_row jsonb;
        v_errors jsonb; v_new_status text; v_old_valid integer; v_new_valid integer;
begin
  select * into v_job from public.own_product_pim_import_jobs where id=p_job_id for update;
  if not found or v_job.created_by<>auth.uid() or not private.can_manage_products() then
    raise exception 'Own PIM import job not found or access denied' using errcode='42501';
  end if;
  if v_job.status<>'previewed' or v_job.next_offset<>0 then
    raise exception 'Rows can only be corrected before import apply starts' using errcode='22023';
  end if;
  if p_row_number<1 or p_row_number>v_job.total_rows or nullif(btrim(p_product_id),'') is null then
    raise exception 'Row number or product ID is invalid' using errcode='22023';
  end if;
  if not exists(select 1 from public.products p
      where p.id=p_product_id and p.supplier_id='own' and p.category_id=v_job.category_id and p.is_active) then
    raise exception 'Selected product is not an active Own product in this category' using errcode='22023';
  end if;
  select * into v_row from public.own_product_pim_import_job_rows
  where job_id=p_job_id and row_number=p_row_number for update;
  if not found then raise exception 'Import row not found' using errcode='P0002'; end if;

  v_payload:=jsonb_set(v_job.payload_rows,ARRAY[(p_row_number-1)::text,'product_id'],to_jsonb(p_product_id),false);
  v_preview:=private.admin_preview_own_pim_import(jsonb_build_array(v_payload->(p_row_number-1)));
  v_preview_row:=coalesce(v_preview->'rows'->0,'{}'::jsonb);
  v_errors:=coalesce(v_preview_row->'errors','[]'::jsonb);
  v_new_status:=case when coalesce((v_preview_row->>'valid')::boolean,false) then 'valid' else 'invalid' end;
  v_old_valid:=case when v_row.status='valid' then 1 else 0 end;
  v_new_valid:=case when v_new_status='valid' then 1 else 0 end;

  update public.own_product_pim_import_jobs
  set payload_rows=v_payload,
      valid_rows=greatest(0,valid_rows-v_old_valid+v_new_valid),
      invalid_rows=greatest(0,invalid_rows+v_old_valid-v_new_valid),
      updated_at=now()
  where id=p_job_id;
  update public.own_product_pim_import_job_rows set
    product_id=p_product_id,status=v_new_status,errors=v_errors,
    identity_status='manual_match',identity_match_type='manual_product_selection',
    identity_candidate_product_ids=jsonb_build_array(p_product_id),updated_at=now()
  where job_id=p_job_id and row_number=p_row_number;

  insert into public.own_product_pim_import_job_events(job_id,event_type,details)
  values(p_job_id,'row_corrected',jsonb_build_object(
    'row_number',p_row_number,'product_id',p_product_id,'result_status',v_new_status
  ));
  return jsonb_build_object('job_id',p_job_id,'row_number',p_row_number,
    'product_id',p_product_id,'status',v_new_status,'errors',v_errors);
end $$;

create or replace function public.admin_attach_own_pim_import_identity_snapshot(
 p_job_id text,p_mapping_snapshot jsonb,p_identity_resolution jsonb
) returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_attach_own_pim_import_identity_snapshot($1,$2,$3) $$;

create or replace function public.admin_correct_own_pim_import_job_row(
 p_job_id text,p_row_number integer,p_product_id text
) returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_correct_own_pim_import_job_row($1,$2,$3) $$;

revoke all on function private.admin_attach_own_pim_import_identity_snapshot(text,jsonb,jsonb),
 private.admin_correct_own_pim_import_job_row(text,integer,text),
 public.admin_attach_own_pim_import_identity_snapshot(text,jsonb,jsonb),
 public.admin_correct_own_pim_import_job_row(text,integer,text) from public,anon;
grant execute on function private.admin_attach_own_pim_import_identity_snapshot(text,jsonb,jsonb),
 private.admin_correct_own_pim_import_job_row(text,integer,text),
 public.admin_attach_own_pim_import_identity_snapshot(text,jsonb,jsonb),
 public.admin_correct_own_pim_import_job_row(text,integer,text) to authenticated;
