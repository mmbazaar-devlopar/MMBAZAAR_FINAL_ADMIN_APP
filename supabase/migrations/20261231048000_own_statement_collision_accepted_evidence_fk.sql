-- Collision decisions now reference a typed, reviewed evidence row rather than free text.
alter table own_business.collection_statement_collision_resolution_events
  add column if not exists evidence_id uuid
  references own_business.collection_statement_evidence(id) on delete restrict;

create or replace function private.admin_resolve_own_statement_collision(
  p_request_id uuid,p_statement_row_id uuid,p_reason text,p_evidence_reference text
)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_group text;
  v_reason text := btrim(coalesce(p_reason,''));
  v_evidence_id uuid;
  v_canonical_import_id uuid;
  v_fingerprint text;
  v_existing own_business.collection_statement_collision_resolution_events%rowtype;
  v_latest own_business.collection_statement_collision_resolution_events%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or p_statement_row_id is null or
     char_length(v_reason) not between 1 and 1000 or
     coalesce(p_evidence_reference,'') !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
    raise exception 'Collision resolution requires request, reason and accepted evidence ID' using errcode='22023';
  end if;
  v_evidence_id := p_evidence_reference::uuid;

  select c.collision_group_fingerprint into v_group
  from own_business.collection_statement_reference_collisions c
  where c.statement_row_id=p_statement_row_id limit 1;
  if v_group is null then raise exception 'Statement row is not part of a collision group' using errcode='22023'; end if;

  select r.import_id into v_canonical_import_id
  from own_business.collection_statement_rows r
  where r.id=p_statement_row_id and r.match_status='matched_candidate'
    and r.candidate_collection_id is not null and coalesce(r.candidate_remaining_amount,0)>0;
  if v_canonical_import_id is null then
    raise exception 'Only a valid matched candidate can be selected as canonical' using errcode='22023';
  end if;
  if not exists (
    select 1 from own_business.collection_statement_evidence e
    where e.id=v_evidence_id and e.import_id=v_canonical_import_id
      and e.collision_group_fingerprint=v_group and e.evidence_type='collision_support'
      and coalesce((
        select ev.new_status from own_business.collection_statement_evidence_events ev
        where ev.evidence_id=e.id order by ev.created_at desc,ev.id desc limit 1
      ),'submitted')='accepted'
  ) then
    raise exception 'Collision resolution requires accepted collision-support evidence for the canonical import and group' using errcode='22023';
  end if;

  v_fingerprint := md5('resolve|'||v_group||'|'||p_statement_row_id::text||'|'||v_reason||'|'||v_evidence_id::text);
  select * into v_existing from own_business.collection_statement_collision_resolution_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Collision resolution request ID reused with different payload' using errcode='23505'; end if;
    return private.admin_get_own_statement_collision_group(p_statement_row_id);
  end if;
  select * into v_latest from own_business.collection_statement_collision_resolution_events e
  where e.collision_group_fingerprint=v_group order by e.created_at desc,e.id desc limit 1;
  if found and v_latest.event_type='resolve' then raise exception 'Collision group already has an active canonical row' using errcode='23505'; end if;

  insert into own_business.collection_statement_collision_resolution_events(
    request_id,request_fingerprint,collision_group_fingerprint,event_type,
    canonical_statement_row_id,evidence_id,reason,evidence_reference,actor_id
  ) values (
    p_request_id,v_fingerprint,v_group,'resolve',
    p_statement_row_id,v_evidence_id,v_reason,v_evidence_id::text,auth.uid()
  );
  return private.admin_get_own_statement_collision_group(p_statement_row_id);
end;
$$;

create or replace function private.admin_reverse_own_statement_collision_resolution(
  p_request_id uuid,p_statement_row_id uuid,p_reason text,p_evidence_reference text
)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_group text;
  v_reason text := btrim(coalesce(p_reason,''));
  v_evidence_id uuid;
  v_fingerprint text;
  v_existing own_business.collection_statement_collision_resolution_events%rowtype;
  v_latest own_business.collection_statement_collision_resolution_events%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or p_statement_row_id is null or
     char_length(v_reason) not between 1 and 1000 or
     coalesce(p_evidence_reference,'') !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
    raise exception 'Collision reversal requires request, reason and accepted evidence ID' using errcode='22023';
  end if;
  v_evidence_id := p_evidence_reference::uuid;

  select c.collision_group_fingerprint into v_group
  from own_business.collection_statement_reference_collisions c
  where c.statement_row_id=p_statement_row_id limit 1;
  if v_group is null then raise exception 'Statement row is not part of a collision group' using errcode='22023'; end if;
  if not exists (
    select 1 from own_business.collection_statement_evidence e
    where e.id=v_evidence_id and e.collision_group_fingerprint=v_group
      and e.evidence_type='collision_support'
      and coalesce((
        select ev.new_status from own_business.collection_statement_evidence_events ev
        where ev.evidence_id=e.id order by ev.created_at desc,ev.id desc limit 1
      ),'submitted')='accepted'
  ) then
    raise exception 'Collision reversal requires accepted collision-support evidence for this group' using errcode='22023';
  end if;

  v_fingerprint := md5('reverse|'||v_group||'|'||p_statement_row_id::text||'|'||v_reason||'|'||v_evidence_id::text);
  select * into v_existing from own_business.collection_statement_collision_resolution_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Collision reversal request ID reused with different payload' using errcode='23505'; end if;
    return private.admin_get_own_statement_collision_group(p_statement_row_id);
  end if;
  select * into v_latest from own_business.collection_statement_collision_resolution_events e
  where e.collision_group_fingerprint=v_group order by e.created_at desc,e.id desc limit 1;
  if not found or v_latest.event_type<>'resolve' then
    raise exception 'Collision group has no active resolution to reverse' using errcode='22023';
  end if;

  insert into own_business.collection_statement_collision_resolution_events(
    request_id,request_fingerprint,collision_group_fingerprint,event_type,
    canonical_statement_row_id,evidence_id,reason,evidence_reference,actor_id
  ) values (
    p_request_id,v_fingerprint,v_group,'reverse',
    null,v_evidence_id,v_reason,v_evidence_id::text,auth.uid()
  );
  return private.admin_get_own_statement_collision_group(p_statement_row_id);
end;
$$;

create or replace function private.admin_get_own_statement_collision_group(p_statement_row_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_statement_row_id is null then raise exception 'Statement row ID is required' using errcode='22023'; end if;

  with target_groups as (
    select distinct c.collision_group_fingerprint
    from own_business.collection_statement_reference_collisions c
    where c.statement_row_id=p_statement_row_id
  ),
  latest_events as (
    select distinct on (e.collision_group_fingerprint)
      e.collision_group_fingerprint,e.event_type,e.canonical_statement_row_id,e.id,e.created_at
    from own_business.collection_statement_collision_resolution_events e
    join target_groups g on g.collision_group_fingerprint=e.collision_group_fingerprint
    order by e.collision_group_fingerprint,e.created_at desc,e.id desc
  )
  select jsonb_build_object(
    'group_fingerprint',groups.group_fingerprint,
    'is_resolved',coalesce(groups.event_type='resolve',false),
    'canonical_statement_row_id',groups.canonical_row_id,
    'resolution_events',groups.resolution_events,
    'rows',groups.rows
  ) into v_result
  from (
    select c.collision_group_fingerprint as group_fingerprint,
      le.event_type,le.canonical_statement_row_id as canonical_row_id,
      coalesce((
        select jsonb_agg(jsonb_build_object(
          'event_id',e.id,'event_type',e.event_type,
          'canonical_statement_row_id',e.canonical_statement_row_id,
          'evidence_id',e.evidence_id,'reason',e.reason,
          'evidence_reference',e.evidence_reference,'actor_id',e.actor_id,'created_at',e.created_at
        ) order by e.created_at,e.id)
        from own_business.collection_statement_collision_resolution_events e
        where e.collision_group_fingerprint=c.collision_group_fingerprint
      ),'[]'::jsonb) as resolution_events,
      jsonb_agg(jsonb_build_object(
        'row_id',r.id,'import_id',i.id,'source_file_name',i.source_file_name,
        'settlement_channel',i.settlement_channel,'provider',i.provider,
        'account_reference',i.account_reference,'row_number',r.source_row_number,
        'external_reference',r.external_reference,'statement_amount',r.statement_amount,
        'posted_at',r.posted_at,
        'match_status',case when le.event_type='resolve' and le.canonical_statement_row_id=r.id
          then r.match_status else 'duplicate_reference_collision' end,
        'candidate_collection_id',r.candidate_collection_id,
        'candidate_remaining_amount',r.candidate_remaining_amount,
        'imported_at',i.imported_at,'detected_at',c.detected_at
      ) order by i.imported_at,r.source_row_number) as rows
    from own_business.collection_statement_reference_collisions c
    join own_business.collection_statement_rows r on r.id=c.statement_row_id
    join own_business.collection_statement_imports i on i.id=c.import_id
    left join latest_events le on le.collision_group_fingerprint=c.collision_group_fingerprint
    where c.collision_group_fingerprint in (select collision_group_fingerprint from target_groups)
    group by c.collision_group_fingerprint,le.event_type,le.canonical_statement_row_id
    order by c.collision_group_fingerprint limit 1
  ) groups;
  return coalesce(v_result,'{}'::jsonb);
end;
$$;

revoke all on function private.admin_resolve_own_statement_collision(uuid,uuid,text,text),
  private.admin_reverse_own_statement_collision_resolution(uuid,uuid,text,text),
  private.admin_get_own_statement_collision_group(uuid)
  from public,anon,authenticated;
grant execute on function private.admin_resolve_own_statement_collision(uuid,uuid,text,text),
  private.admin_reverse_own_statement_collision_resolution(uuid,uuid,text,text),
  private.admin_get_own_statement_collision_group(uuid)
  to authenticated;
