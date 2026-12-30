-- Cross-import duplicate transaction references are review collisions, never settlement candidates.
create table if not exists own_business.collection_statement_reference_collisions (
  id uuid primary key default gen_random_uuid(),
  collision_group_fingerprint text not null check (collision_group_fingerprint ~ '^[0-9a-f]{32}$'),
  import_id uuid not null references own_business.collection_statement_imports(id) on delete restrict,
  statement_row_id uuid not null references own_business.collection_statement_rows(id) on delete restrict,
  external_reference text not null check (length(btrim(external_reference)) between 1 and 200),
  detected_at timestamptz not null default now(),
  actor_id uuid references auth.users(id) on delete set null,
  unique(collision_group_fingerprint, statement_row_id)
);

create index if not exists own_statement_collision_import_idx
  on own_business.collection_statement_reference_collisions(import_id, detected_at desc);
create index if not exists own_statement_collision_row_idx
  on own_business.collection_statement_reference_collisions(statement_row_id);

alter table own_business.collection_statement_reference_collisions enable row level security;
revoke all on own_business.collection_statement_reference_collisions from public, anon, authenticated;

create or replace function private.prevent_own_statement_collision_mutation()
returns trigger language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ begin
  raise exception 'Statement collision history is immutable' using errcode = '55000';
end $$;
revoke all on function private.prevent_own_statement_collision_mutation() from public, anon, authenticated;

drop trigger if exists own_statement_collisions_immutable on own_business.collection_statement_reference_collisions;
create trigger own_statement_collisions_immutable before update or delete
on own_business.collection_statement_reference_collisions for each row
execute function private.prevent_own_statement_collision_mutation();

create or replace function private.detect_own_statement_reference_collision()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_channel text;
  v_provider text;
  v_account text;
  v_group text;
  v_existing record;
begin
  select i.settlement_channel, i.provider, i.account_reference
  into v_channel, v_provider, v_account
  from own_business.collection_statement_imports i
  where i.id = new.import_id;

  if not found then
    raise exception 'Statement import scope not found' using errcode = '23503';
  end if;

  v_group := md5(
    lower(v_channel) || '|' ||
    lower(btrim(v_provider)) || '|' ||
    lower(btrim(v_account)) || '|' ||
    lower(btrim(new.external_reference))
  );

  for v_existing in
    select r.id as row_id, r.import_id
    from own_business.collection_statement_rows r
    join own_business.collection_statement_imports i on i.id = r.import_id
    where r.id <> new.id
      and i.settlement_channel = v_channel
      and lower(btrim(i.provider)) = lower(btrim(v_provider))
      and lower(btrim(i.account_reference)) = lower(btrim(v_account))
      and lower(btrim(r.external_reference)) = lower(btrim(new.external_reference))
  loop
    insert into own_business.collection_statement_reference_collisions(
      collision_group_fingerprint, import_id, statement_row_id,
      external_reference, actor_id
    ) values
      (v_group, v_existing.import_id, v_existing.row_id, new.external_reference, auth.uid()),
      (v_group, new.import_id, new.id, new.external_reference, auth.uid())
    on conflict (collision_group_fingerprint, statement_row_id) do nothing;
  end loop;

  return new;
end;
$$;
revoke all on function private.detect_own_statement_reference_collision() from public, anon, authenticated;

drop trigger if exists own_statement_reference_collision_detect on own_business.collection_statement_rows;
create trigger own_statement_reference_collision_detect
after insert on own_business.collection_statement_rows
for each row execute function private.detect_own_statement_reference_collision();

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
          when exists (
            select 1 from own_business.collection_statement_reference_collisions c
            where c.statement_row_id=r.id
          ) then 'duplicate_reference_collision'
          else r.match_status
        end,
        'candidate_collection_id',r.candidate_collection_id,
        'candidate_remaining_amount',r.candidate_remaining_amount,
        'collision_count',(
          select count(*) from own_business.collection_statement_reference_collisions c
          where c.collision_group_fingerprint in (
            select cx.collision_group_fingerprint
            from own_business.collection_statement_reference_collisions cx
            where cx.statement_row_id=r.id
          )
        ),
        'match_note',case
          when exists (
            select 1 from own_business.collection_statement_reference_collisions c
            where c.statement_row_id=r.id
          ) then 'Duplicate transaction reference exists in another statement row/import; manual duplicate review required'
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
  from public, anon, authenticated;
grant execute on function private.admin_get_own_collection_statement_import(uuid)
  to authenticated;
