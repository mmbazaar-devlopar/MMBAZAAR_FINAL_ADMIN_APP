-- A collision resolution exposes only its explicitly selected canonical row as a settlement candidate.
create or replace function private.admin_get_own_collection_statement_import(p_import_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  select jsonb_build_object(
    'import_id',i.id,
    'settlement_channel',i.settlement_channel,
    'provider',i.provider,
    'account_reference',i.account_reference,
    'source_file_name',i.source_file_name,
    'source_mime_type',i.source_mime_type,
    'source_sha256',i.source_sha256,
    'imported_row_count',i.imported_row_count,
    'actor_id',i.actor_id,
    'imported_at',i.imported_at,
    'rows',coalesce((
      select jsonb_agg(jsonb_build_object(
        'row_id',r.id,
        'row_number',r.source_row_number,
        'external_reference',r.external_reference,
        'posted_at',r.posted_at,
        'description',r.description,
        'amount',r.statement_amount,
        'match_status',case
          when not exists (
            select 1 from own_business.collection_statement_reference_collisions c
            where c.statement_row_id=r.id
          ) then r.match_status
          when exists (
            select 1
            from own_business.collection_statement_reference_collisions c
            join lateral (
              select e.event_type,e.canonical_statement_row_id
              from own_business.collection_statement_collision_resolution_events e
              where e.collision_group_fingerprint=c.collision_group_fingerprint
              order by e.created_at desc,e.id desc
              limit 1
            ) latest on true
            where c.statement_row_id=r.id
              and latest.event_type='resolve'
              and latest.canonical_statement_row_id=r.id
          ) then r.match_status
          else 'duplicate_reference_collision'
        end,
        'candidate_collection_id',r.candidate_collection_id,
        'candidate_remaining_amount',r.candidate_remaining_amount,
        'collision_count',(
          select count(*)
          from own_business.collection_statement_reference_collisions c
          where c.collision_group_fingerprint in (
            select cx.collision_group_fingerprint
            from own_business.collection_statement_reference_collisions cx
            where cx.statement_row_id=r.id
          )
        ),
        'match_note',case
          when exists (
            select 1
            from own_business.collection_statement_reference_collisions c
            join lateral (
              select e.event_type,e.canonical_statement_row_id
              from own_business.collection_statement_collision_resolution_events e
              where e.collision_group_fingerprint=c.collision_group_fingerprint
              order by e.created_at desc,e.id desc
              limit 1
            ) latest on true
            where c.statement_row_id=r.id
              and latest.event_type='resolve'
              and latest.canonical_statement_row_id=r.id
          ) then 'This row was explicitly selected as the canonical statement row by finance review'
          when exists (
            select 1 from own_business.collection_statement_reference_collisions c
            where c.statement_row_id=r.id
          ) then 'Duplicate transaction reference remains unresolved or this row was superseded'
          else r.match_note
        end
      ) order by r.source_row_number)
      from own_business.collection_statement_rows r
      where r.import_id=i.id
    ),'[]'::jsonb)
  ) into v_result
  from own_business.collection_statement_imports i
  where i.id=p_import_id;
  return coalesce(v_result,'{}'::jsonb);
end;
$$;

revoke all on function private.admin_get_own_collection_statement_import(uuid)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_collection_statement_import(uuid)
  to authenticated;
