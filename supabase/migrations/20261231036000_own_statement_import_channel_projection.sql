-- Preserve the exact source settlement channel in the statement import review projection.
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
        'match_status',r.match_status,
        'candidate_collection_id',r.candidate_collection_id,
        'candidate_remaining_amount',r.candidate_remaining_amount,
        'match_note',r.match_note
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
