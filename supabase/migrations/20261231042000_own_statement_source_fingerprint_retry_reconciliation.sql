-- Reconcile retries after process death by source fingerprint, without duplicating statement source rows.
create or replace function private.admin_import_own_collection_statement(
  p_request_id uuid,
  p_settlement_channel text,
  p_provider text,
  p_account_reference text,
  p_source_file_name text,
  p_source_mime_type text,
  p_source_sha256 text,
  p_rows jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_provider text := btrim(coalesce(p_provider,''));
  v_account text := btrim(coalesce(p_account_reference,''));
  v_file text := btrim(coalesce(p_source_file_name,''));
  v_mime text := btrim(coalesce(p_source_mime_type,''));
  v_fingerprint text;
  v_incoming_rows_fingerprint text;
  v_existing_rows_fingerprint text;
  v_import_id uuid;
  v_existing own_business.collection_statement_imports%rowtype;
  v_row record;
  v_collection own_business.customer_collections%rowtype;
  v_match_count integer;
  v_remaining numeric(14,2);
  v_inserted integer := 0;
  v_matched integer := 0;
  v_ambiguous integer := 0;
  v_variance integer := 0;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null
     or p_settlement_channel not in ('bank','mobile_wallet','cod_courier')
     or v_provider = '' or char_length(v_provider) > 120
     or char_length(v_account) > 200
     or v_file = '' or char_length(v_file) > 240
     or v_mime = '' or char_length(v_mime) > 120
     or coalesce(p_source_sha256,'') !~ '^[0-9a-f]{64}$'
     or p_rows is null or jsonb_typeof(p_rows) <> 'array'
     or jsonb_array_length(p_rows) not between 1 and 5000 then
    raise exception 'Statement import metadata or rows are invalid' using errcode = '22023';
  end if;
  if exists (
    select 1 from jsonb_array_elements(p_rows) r
    where coalesce(r->>'row_number','') !~ '^[1-9][0-9]{0,8}$'
       or nullif(btrim(r->>'row_fingerprint'),'') is null
       or coalesce(r->>'row_fingerprint','') !~ '^[0-9a-f]{32}$'
       or nullif(btrim(r->>'external_reference'),'') is null
       or char_length(btrim(r->>'external_reference')) > 200
       or coalesce(r->>'amount','') !~ '^[0-9]+(\.[0-9]{1,2})?$'
       or (r->>'amount')::numeric <= 0
       or char_length(coalesce(r->>'description','')) > 2000
       or (nullif(r->>'posted_at','') is not null and
           (r->>'posted_at') !~ '^\\d{4}-\\d{2}-\\d{2}T')
  ) then
    raise exception 'Statement row contains invalid fields' using errcode = '22023';
  end if;
  if (select count(*) from jsonb_array_elements(p_rows))
     <> (select count(distinct r->>'row_number') from jsonb_array_elements(p_rows) r)
     or (select count(*) from jsonb_array_elements(p_rows))
     <> (select count(distinct r->>'row_fingerprint') from jsonb_array_elements(p_rows) r) then
    raise exception 'Duplicate statement row number or fingerprint' using errcode = '23505';
  end if;

  select md5(jsonb_build_object(
    'channel',p_settlement_channel,'provider',v_provider,'account',v_account,
    'file',v_file,'mime',v_mime,'sha256',p_source_sha256,'rows',p_rows
  )::text) into v_fingerprint;

  select * into v_existing from own_business.collection_statement_imports
  where request_id = p_request_id;
  if found then
    if v_existing.request_fingerprint <> v_fingerprint then
      raise exception 'Statement import request ID reused with different payload' using errcode = '23505';
    end if;
    return private.admin_get_own_collection_statement_import(v_existing.id);
  end if;

  -- A fresh process may generate a new request UUID after the previous response was lost.
  -- Reconcile by provider/account/source hash, then compare normalized parsed rows before replay.
  select * into v_existing
  from own_business.collection_statement_imports i
  where i.provider=v_provider
    and i.account_reference=v_account
    and i.source_sha256=p_source_sha256
  for update;
  if found then
    if v_existing.settlement_channel<>p_settlement_channel then
      raise exception 'Source file already imported under a different settlement channel' using errcode='23505';
    end if;
    select md5(coalesce(jsonb_agg(jsonb_build_object(
      'row_number',r.source_row_number,
      'row_fingerprint',r.row_fingerprint,
      'external_reference',r.external_reference,
      'description',r.description,
      'amount',r.statement_amount
    ) order by r.source_row_number)::text,'[]'))
    into v_existing_rows_fingerprint
    from own_business.collection_statement_rows r
    where r.import_id=v_existing.id;

    select md5(coalesce(jsonb_agg(jsonb_build_object(
      'row_number',(r->>'row_number')::integer,
      'row_fingerprint',r->>'row_fingerprint',
      'external_reference',btrim(r->>'external_reference'),
      'description',coalesce(r->>'description',''),
      'amount',(r->>'amount')::numeric(14,2)
    ) order by (r->>'row_number')::integer)::text,'[]'))
    into v_incoming_rows_fingerprint
    from jsonb_array_elements(p_rows) r;

    if v_existing.imported_row_count<>jsonb_array_length(p_rows)
       or v_existing_rows_fingerprint<>v_incoming_rows_fingerprint then
      raise exception 'Source hash already exists with a different parsed payload' using errcode='23505';
    end if;
    return private.admin_get_own_collection_statement_import(v_existing.id);
  end if;

  insert into own_business.collection_statement_imports(
    request_id,request_fingerprint,settlement_channel,provider,account_reference,
    source_file_name,source_mime_type,source_sha256,imported_row_count,actor_id
  ) values (
    p_request_id,v_fingerprint,p_settlement_channel,v_provider,v_account,
    v_file,v_mime,p_source_sha256,jsonb_array_length(p_rows),auth.uid()
  ) on conflict (provider,account_reference,source_sha256) do nothing
  returning id into v_import_id;

  if v_import_id is null then
    select * into v_existing
    from own_business.collection_statement_imports i
    where i.provider=v_provider and i.account_reference=v_account and i.source_sha256=p_source_sha256
    for update;
    if not found or v_existing.settlement_channel<>p_settlement_channel then
      raise exception 'Statement source fingerprint conflict' using errcode='23505';
    end if;
    select md5(coalesce(jsonb_agg(jsonb_build_object(
      'row_number',r.source_row_number,'row_fingerprint',r.row_fingerprint,
      'external_reference',r.external_reference,'description',r.description,
      'amount',r.statement_amount
    ) order by r.source_row_number)::text,'[]'))
    into v_existing_rows_fingerprint
    from own_business.collection_statement_rows r where r.import_id=v_existing.id;
    select md5(coalesce(jsonb_agg(jsonb_build_object(
      'row_number',(r->>'row_number')::integer,'row_fingerprint',r->>'row_fingerprint',
      'external_reference',btrim(r->>'external_reference'),
      'description',coalesce(r->>'description',''),'amount',(r->>'amount')::numeric(14,2)
    ) order by (r->>'row_number')::integer)::text,'[]'))
    into v_incoming_rows_fingerprint
    from jsonb_array_elements(p_rows) r;
    if v_existing.imported_row_count<>jsonb_array_length(p_rows)
       or v_existing_rows_fingerprint<>v_incoming_rows_fingerprint then
      raise exception 'Concurrent source import payload mismatch' using errcode='23505';
    end if;
    return private.admin_get_own_collection_statement_import(v_existing.id);
  end if;

  for v_row in
    select (r->>'row_number')::integer row_number,
           r->>'row_fingerprint' row_fingerprint,
           btrim(r->>'external_reference') external_reference,
           nullif(r->>'posted_at','')::timestamptz posted_at,
           coalesce(r->>'description','') description,
           (r->>'amount')::numeric(14,2) amount
    from jsonb_array_elements(p_rows) r
    order by (r->>'row_number')::integer
  loop
    v_match_count := 0;
    v_remaining := null;
    v_collection := null;
    select count(*) into v_match_count
    from own_business.customer_collections c
    where c.payment_channel = p_settlement_channel
      and nullif(btrim(c.transaction_ref),'') = v_row.external_reference;
    if v_match_count = 1 then
      select c.* into v_collection
      from own_business.customer_collections c
      where c.payment_channel = p_settlement_channel
        and nullif(btrim(c.transaction_ref),'') = v_row.external_reference;
      select c.amount - coalesce(sum(si.allocated_amount),0) into v_remaining
      from own_business.customer_collections c
      left join own_business.customer_collection_settlement_items si on si.collection_id = c.id
      where c.id = v_collection.id
      group by c.id,c.amount;
    end if;

    insert into own_business.collection_statement_rows(
      import_id,source_row_number,row_fingerprint,external_reference,posted_at,
      description,statement_amount,match_status,candidate_collection_id,
      candidate_remaining_amount,match_note
    ) values (
      v_import_id,v_row.row_number,v_row.row_fingerprint,v_row.external_reference,
      v_row.posted_at,v_row.description,v_row.amount,
      case
        when v_match_count = 0 then 'unmatched'
        when v_match_count > 1 then 'ambiguous'
        when v_remaining is null or v_remaining <= 0 then 'amount_variance'
        when v_row.amount > v_remaining then 'amount_variance'
        else 'matched_candidate'
      end,
      case when v_match_count = 1 then v_collection.id else null end,
      v_remaining,
      case
        when v_match_count = 0 then 'No exact collection transaction reference found'
        when v_match_count > 1 then 'More than one collection uses this transaction reference'
        when v_remaining is null or v_remaining <= 0 then 'Collection has no remaining unsettled balance'
        when v_row.amount > v_remaining then 'Statement amount exceeds remaining collection balance'
        else 'Exact reference candidate; finance confirmation is required'
      end
    );
    v_inserted := v_inserted + 1;
    if v_match_count > 1 then v_ambiguous := v_ambiguous + 1; end if;
    if v_match_count = 1 and (v_remaining is null or v_remaining <= 0 or v_row.amount > v_remaining) then v_variance := v_variance + 1; end if;
    if v_match_count = 1 and v_remaining > 0 and v_row.amount <= v_remaining then v_matched := v_matched + 1; end if;
  end loop;

  return private.admin_get_own_collection_statement_import(v_import_id);
end;
$$;

revoke all on function private.admin_import_own_collection_statement(uuid,text,text,text,text,text,text,jsonb)
  from public,anon,authenticated;
grant execute on function private.admin_import_own_collection_statement(uuid,text,text,text,text,text,text,jsonb)
  to authenticated;
