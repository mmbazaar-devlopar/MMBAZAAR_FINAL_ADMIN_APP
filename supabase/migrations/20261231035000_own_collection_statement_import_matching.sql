-- Own Business bank/mobile statement import with immutable source rows and review-only matching.
create table if not exists own_business.collection_statement_imports (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (length(request_fingerprint) = 32),
  settlement_channel text not null check (settlement_channel in ('bank','mobile_wallet','cod_courier')),
  provider text not null check (length(btrim(provider)) between 1 and 120),
  account_reference text not null default '' check (length(account_reference) <= 200),
  source_file_name text not null check (length(btrim(source_file_name)) between 1 and 240),
  source_mime_type text not null check (length(btrim(source_mime_type)) between 1 and 120),
  source_sha256 text not null check (source_sha256 ~ '^[0-9a-f]{64}$'),
  imported_row_count integer not null check (imported_row_count between 1 and 5000),
  actor_id uuid references auth.users(id) on delete set null,
  imported_at timestamptz not null default now(),
  unique(provider, account_reference, source_sha256)
);

create table if not exists own_business.collection_statement_rows (
  id uuid primary key default gen_random_uuid(),
  import_id uuid not null references own_business.collection_statement_imports(id) on delete restrict,
  source_row_number integer not null check (source_row_number > 0),
  row_fingerprint text not null check (row_fingerprint ~ '^[0-9a-f]{32}$'),
  external_reference text not null check (length(btrim(external_reference)) between 1 and 200),
  posted_at timestamptz,
  description text not null default '' check (length(description) <= 2000),
  statement_amount numeric(14,2) not null check (statement_amount > 0),
  match_status text not null default 'unmatched'
    check (match_status in ('unmatched','matched_candidate','ambiguous','amount_variance')),
  candidate_collection_id uuid references own_business.customer_collections(id) on delete restrict,
  candidate_remaining_amount numeric(14,2),
  match_note text not null default '',
  created_at timestamptz not null default now(),
  unique(import_id, source_row_number),
  unique(import_id, row_fingerprint)
);

create index if not exists own_statement_rows_reference_idx
  on own_business.collection_statement_rows(external_reference);
create index if not exists own_statement_rows_status_idx
  on own_business.collection_statement_rows(match_status, created_at desc);

alter table own_business.collection_statement_imports enable row level security;
alter table own_business.collection_statement_rows enable row level security;
revoke all on own_business.collection_statement_imports, own_business.collection_statement_rows
from public, anon, authenticated;

create or replace function private.prevent_own_statement_mutation()
returns trigger language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ begin
  raise exception 'Imported statement source records are immutable' using errcode = '55000';
end $$;
revoke all on function private.prevent_own_statement_mutation() from public, anon, authenticated;

drop trigger if exists own_statement_imports_immutable on own_business.collection_statement_imports;
create trigger own_statement_imports_immutable before update or delete
on own_business.collection_statement_imports for each row
execute function private.prevent_own_statement_mutation();
drop trigger if exists own_statement_rows_immutable on own_business.collection_statement_rows;
create trigger own_statement_rows_immutable before update or delete
on own_business.collection_statement_rows for each row
execute function private.prevent_own_statement_mutation();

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

  insert into own_business.collection_statement_imports(
    request_id,request_fingerprint,settlement_channel,provider,account_reference,
    source_file_name,source_mime_type,source_sha256,imported_row_count,actor_id
  ) values (
    p_request_id,v_fingerprint,p_settlement_channel,v_provider,v_account,
    v_file,v_mime,p_source_sha256,jsonb_array_length(p_rows),auth.uid()
  ) returning id into v_import_id;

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

  return jsonb_build_object(
    'import_id',v_import_id,'imported_row_count',v_inserted,
    'matched_candidate_count',v_matched,'ambiguous_count',v_ambiguous,
    'amount_variance_count',v_variance,'unmatched_count',v_inserted-v_matched-v_ambiguous-v_variance
  );
end;
$$;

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
    'import_id',i.id,'provider',i.provider,'account_reference',i.account_reference,
    'source_file_name',i.source_file_name,'source_mime_type',i.source_mime_type,
    'source_sha256',i.source_sha256,'imported_row_count',i.imported_row_count,
    'actor_id',i.actor_id,'imported_at',i.imported_at,
    'rows',coalesce((
      select jsonb_agg(jsonb_build_object(
        'row_id',r.id,'row_number',r.source_row_number,
        'external_reference',r.external_reference,'posted_at',r.posted_at,
        'description',r.description,'amount',r.statement_amount,
        'match_status',r.match_status,'candidate_collection_id',r.candidate_collection_id,
        'candidate_remaining_amount',r.candidate_remaining_amount,'match_note',r.match_note
      ) order by r.source_row_number)
      from own_business.collection_statement_rows r where r.import_id=i.id
    ),'[]'::jsonb)
  ) into v_result from own_business.collection_statement_imports i where i.id=p_import_id;
  return coalesce(v_result,'{}'::jsonb);
end;
$$;

revoke all on function private.admin_import_own_collection_statement(uuid,text,text,text,text,text,text,jsonb),
  private.admin_get_own_collection_statement_import(uuid) from public,anon,authenticated;
grant execute on function private.admin_import_own_collection_statement(uuid,text,text,text,text,text,text,jsonb),
  private.admin_get_own_collection_statement_import(uuid) to authenticated;

create or replace function public.admin_import_own_collection_statement(
  p_request_id uuid,p_settlement_channel text,p_provider text,p_account_reference text,
  p_source_file_name text,p_source_mime_type text,p_source_sha256 text,p_rows jsonb
)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_import_own_collection_statement(
  p_request_id,p_settlement_channel,p_provider,p_account_reference,
  p_source_file_name,p_source_mime_type,p_source_sha256,p_rows
) $$;

create or replace function public.admin_get_own_collection_statement_import(p_import_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_collection_statement_import(p_import_id) $$;

revoke all on function public.admin_import_own_collection_statement(uuid,text,text,text,text,text,text,jsonb),
  public.admin_get_own_collection_statement_import(uuid) from public,anon;
grant execute on function public.admin_import_own_collection_statement(uuid,text,text,text,text,text,text,jsonb)
  to authenticated;
grant execute on function public.admin_get_own_collection_statement_import(uuid) to authenticated;
