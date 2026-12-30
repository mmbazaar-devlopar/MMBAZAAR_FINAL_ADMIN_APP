-- Finance-only paginated statement import history and duplicate collision group drill-down.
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
    'imported_at',page.imported_at
  ) order by page.imported_at desc, page.id desc),'[]'::jsonb)
  into v_imports
  from (
    select i.*,
      (select count(distinct c.statement_row_id)
       from own_business.collection_statement_reference_collisions c
       where c.import_id=i.id) as collision_row_count
    from own_business.collection_statement_imports i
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

create or replace function private.admin_get_own_statement_collision_group(p_statement_row_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_statement_row_id is null then
    raise exception 'Statement row ID is required' using errcode = '22023';
  end if;

  select jsonb_build_object(
    'group_fingerprint',groups.group_fingerprint,
    'rows',groups.rows
  ) into v_result
  from (
    select c.collision_group_fingerprint as group_fingerprint,
      jsonb_agg(jsonb_build_object(
        'row_id',r.id,
        'import_id',i.id,
        'source_file_name',i.source_file_name,
        'settlement_channel',i.settlement_channel,
        'provider',i.provider,
        'account_reference',i.account_reference,
        'row_number',r.source_row_number,
        'external_reference',r.external_reference,
        'statement_amount',r.statement_amount,
        'posted_at',r.posted_at,
        'match_status',r.match_status,
        'candidate_collection_id',r.candidate_collection_id,
        'candidate_remaining_amount',r.candidate_remaining_amount,
        'imported_at',i.imported_at,
        'detected_at',c.detected_at
      ) order by i.imported_at, r.source_row_number) as rows
    from own_business.collection_statement_reference_collisions c
    join own_business.collection_statement_rows r on r.id=c.statement_row_id
    join own_business.collection_statement_imports i on i.id=c.import_id
    where c.collision_group_fingerprint in (
      select cx.collision_group_fingerprint
      from own_business.collection_statement_reference_collisions cx
      where cx.statement_row_id=p_statement_row_id
    )
    group by c.collision_group_fingerprint
    order by c.collision_group_fingerprint
    limit 1
  ) groups;

  return coalesce(v_result,'{}'::jsonb);
end;
$$;

revoke all on function private.admin_list_own_collection_statement_imports(text,integer,integer),
  private.admin_get_own_statement_collision_group(uuid) from public,anon,authenticated;
grant execute on function private.admin_list_own_collection_statement_imports(text,integer,integer),
  private.admin_get_own_statement_collision_group(uuid) to authenticated;

create or replace function public.admin_list_own_collection_statement_imports(
  p_query text default '', p_offset integer default 0, p_limit integer default 30
)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_collection_statement_imports(p_query,p_offset,p_limit) $$;

create or replace function public.admin_get_own_statement_collision_group(p_statement_row_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_statement_collision_group(p_statement_row_id) $$;

revoke all on function public.admin_list_own_collection_statement_imports(text,integer,integer),
  public.admin_get_own_statement_collision_group(uuid) from public,anon;
grant execute on function public.admin_list_own_collection_statement_imports(text,integer,integer),
  public.admin_get_own_statement_collision_group(uuid) to authenticated;
