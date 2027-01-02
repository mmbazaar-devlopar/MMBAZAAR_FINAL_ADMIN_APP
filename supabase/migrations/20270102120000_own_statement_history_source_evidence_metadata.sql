-- Add finance-only source evidence metadata to paginated Own statement import history.
-- File bytes remain in the existing private bucket; this projection exposes metadata only.
create or replace function private.admin_list_own_collection_statement_imports(
  p_query text default '',
  p_offset integer default 0,
  p_limit integer default 30
)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_query text := btrim(coalesce(p_query,''));
  v_total bigint;
  v_imports jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if char_length(v_query) > 200 or p_offset < 0 or p_offset > 100000 or p_limit not between 1 and 100 then
    raise exception 'Invalid statement history page request' using errcode = '22023';
  end if;

  select count(*) into v_total
  from own_business.collection_statement_imports i
  where v_query = ''
     or i.provider ilike '%' || v_query || '%'
     or i.account_reference ilike '%' || v_query || '%'
     or i.source_file_name ilike '%' || v_query || '%'
     or i.source_sha256 ilike '%' || v_query || '%'
     or i.settlement_channel ilike '%' || v_query || '%';

  select coalesce(jsonb_agg(jsonb_build_object(
    'import_id',page.id,
    'settlement_channel',page.settlement_channel,
    'provider',page.provider,
    'account_reference',page.account_reference,
    'source_file_name',page.source_file_name,
    'source_sha256',page.source_sha256,
    'imported_row_count',page.imported_row_count,
    'collision_row_count',page.collision_row_count,
    'actor_id',page.actor_id,
    'imported_at',page.imported_at,
    'source_evidence_count',page.source_evidence_count,
    'latest_source_evidence_file_name',page.latest_source_evidence_file_name,
    'latest_source_evidence_verified_at',page.latest_source_evidence_verified_at
  ) order by page.imported_at desc, page.id desc),'[]'::jsonb)
  into v_imports
  from (
    select i.*,
      (select count(distinct c.statement_row_id)
       from own_business.collection_statement_reference_collisions c
       where c.import_id=i.id) as collision_row_count,
      evidence.source_evidence_count,
      evidence.latest_source_evidence_file_name,
      evidence.latest_source_evidence_verified_at
    from own_business.collection_statement_imports i
    left join lateral (
      select count(*)::integer as source_evidence_count,
        (array_agg(e.file_name order by e.created_at desc, e.id desc))[1] as latest_source_evidence_file_name,
        max(e.sha256_verified_at) as latest_source_evidence_verified_at
      from own_business.collection_statement_evidence e
      where e.import_id=i.id and e.evidence_type='statement_document'
    ) evidence on true
    where v_query = ''
       or i.provider ilike '%' || v_query || '%'
       or i.account_reference ilike '%' || v_query || '%'
       or i.source_file_name ilike '%' || v_query || '%'
       or i.source_sha256 ilike '%' || v_query || '%'
       or i.settlement_channel ilike '%' || v_query || '%'
    order by i.imported_at desc, i.id desc
    limit p_limit offset p_offset
  ) page;

  return jsonb_build_object(
    'total_count',v_total,
    'offset',p_offset,
    'limit',p_limit,
    'imports',v_imports
  );
end;
$$;

revoke all on function private.admin_list_own_collection_statement_imports(text,integer,integer)
  from public,anon,authenticated;
grant execute on function private.admin_list_own_collection_statement_imports(text,integer,integer)
  to authenticated;

create or replace function public.admin_list_own_collection_statement_imports(
  p_query text default '', p_offset integer default 0, p_limit integer default 30
)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_collection_statement_imports(p_query,p_offset,p_limit) $$;

revoke all on function public.admin_list_own_collection_statement_imports(text,integer,integer)
  from public,anon;
grant execute on function public.admin_list_own_collection_statement_imports(text,integer,integer)
  to authenticated;
