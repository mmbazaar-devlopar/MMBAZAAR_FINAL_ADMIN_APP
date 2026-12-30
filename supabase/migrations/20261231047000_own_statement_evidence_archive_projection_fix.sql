-- Archive timestamp is active only while the latest evidence status is archived.
create or replace function public.admin_get_own_statement_evidence(p_import_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'evidence_id',e.id,'import_id',e.import_id,
    'collision_group_fingerprint',e.collision_group_fingerprint,
    'evidence_type',e.evidence_type,'file_name',e.file_name,
    'mime_type',e.mime_type,'byte_size',e.byte_size,'sha256',e.sha256,
    'storage_object_path',e.storage_object_path,'description',e.description,
    'sha256_verified_at',e.sha256_verified_at,'submitted_by',e.submitted_by,
    'created_at',e.created_at,
    'status',coalesce(latest.new_status,'submitted'),
    'archived_at',case when latest.new_status='archived' then latest.created_at else null end,
    'events',coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id',ev.id,'event_type',ev.event_type,
        'previous_status',ev.previous_status,'new_status',ev.new_status,
        'note',ev.note,'actor_id',ev.actor_id,'created_at',ev.created_at
      ) order by ev.created_at,ev.id)
      from own_business.collection_statement_evidence_events ev
      where ev.evidence_id=e.id
    ),'[]'::jsonb)
  ) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_rows
  from own_business.collection_statement_evidence e
  left join lateral (
    select ev.new_status,ev.created_at
    from own_business.collection_statement_evidence_events ev
    where ev.evidence_id=e.id
    order by ev.created_at desc,ev.id desc
    limit 1
  ) latest on true
  where e.import_id=p_import_id;
  return jsonb_build_object('import_id',p_import_id,'evidence',v_rows);
end;
$$;
revoke all on function public.admin_get_own_statement_evidence(uuid) from public,anon;
grant execute on function public.admin_get_own_statement_evidence(uuid) to authenticated;
