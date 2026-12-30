-- Private Own Business statement evidence with server-verified SHA-256 metadata.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values (
  'own-collection-statement-evidence',
  'own-collection-statement-evidence',
  false,
  10485760,
  array['application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain']
)
on conflict (id) do update set
  public=false,
  file_size_limit=10485760,
  allowed_mime_types=excluded.allowed_mime_types;

create table if not exists own_business.collection_statement_evidence (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  import_id uuid not null references own_business.collection_statement_imports(id) on delete restrict,
  collision_group_fingerprint text check (
    collision_group_fingerprint is null or collision_group_fingerprint ~ '^[0-9a-f]{32}$'
  ),
  evidence_type text not null check (evidence_type in ('statement_document','transaction_receipt','collision_support','other')),
  file_name text not null check (length(btrim(file_name)) between 1 and 240),
  mime_type text not null check (mime_type in ('application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain')),
  byte_size bigint not null check (byte_size between 1 and 10485760),
  sha256 text not null check (sha256 ~ '^[0-9a-f]{64}$'),
  storage_object_path text not null unique check (
    storage_object_path like 'own-statements/%' and
    storage_object_path !~ '(^/|\\.\\.)'
  ),
  description text not null default '' check (length(description) <= 2000),
  sha256_verified_at timestamptz not null default now(),
  submitted_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now()
);

create index if not exists own_statement_evidence_import_idx
  on own_business.collection_statement_evidence(import_id,created_at desc);
create index if not exists own_statement_evidence_collision_idx
  on own_business.collection_statement_evidence(collision_group_fingerprint,created_at desc)
  where collision_group_fingerprint is not null;

alter table own_business.collection_statement_evidence enable row level security;
revoke all on own_business.collection_statement_evidence from public,anon,authenticated;

create or replace function private.prevent_own_statement_evidence_mutation()
returns trigger language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ begin
  raise exception 'Statement evidence records are immutable' using errcode='55000';
end $$;
revoke all on function private.prevent_own_statement_evidence_mutation() from public,anon,authenticated;

drop trigger if exists own_statement_evidence_immutable on own_business.collection_statement_evidence;
create trigger own_statement_evidence_immutable before update or delete
on own_business.collection_statement_evidence for each row
execute function private.prevent_own_statement_evidence_mutation();

create or replace function private.can_delete_unregistered_own_statement_evidence(p_object_name text)
returns boolean
language sql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
  select private.can_manage_finance()
    and p_object_name like 'own-statements/%'
    and not exists (
      select 1 from own_business.collection_statement_evidence e
      where e.storage_object_path=p_object_name
    )
$$;
revoke all on function private.can_delete_unregistered_own_statement_evidence(text) from public,anon;
grant execute on function private.can_delete_unregistered_own_statement_evidence(text) to authenticated;

drop policy if exists own_statement_evidence_objects_insert on storage.objects;
create policy own_statement_evidence_objects_insert on storage.objects
for insert to authenticated
with check (
  bucket_id='own-collection-statement-evidence'
  and (storage.foldername(name))[1]='own-statements'
  and exists (
    select 1 from own_business.collection_statement_imports i
    where i.id::text=(storage.foldername(name))[2]
  )
  and private.can_manage_finance()
);

drop policy if exists own_statement_evidence_objects_select on storage.objects;
create policy own_statement_evidence_objects_select on storage.objects
for select to authenticated
using (
  bucket_id='own-collection-statement-evidence'
  and (storage.foldername(name))[1]='own-statements'
  and exists (
    select 1 from own_business.collection_statement_imports i
    where i.id::text=(storage.foldername(name))[2]
  )
  and private.can_manage_finance()
);

drop policy if exists own_statement_evidence_objects_delete_unregistered on storage.objects;
create policy own_statement_evidence_objects_delete_unregistered on storage.objects
for delete to authenticated
using (
  bucket_id='own-collection-statement-evidence'
  and private.can_delete_unregistered_own_statement_evidence(name)
);

create or replace function private.admin_register_own_statement_evidence(
  p_request_id uuid,
  p_import_id uuid,
  p_collision_group_fingerprint text,
  p_evidence_type text,
  p_file_name text,
  p_mime_type text,
  p_byte_size bigint,
  p_sha256 text,
  p_storage_object_path text,
  p_description text,
  p_actor_id uuid
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_fingerprint text;
  v_existing own_business.collection_statement_evidence%rowtype;
  v_id uuid;
begin
  if p_request_id is null or p_import_id is null or p_actor_id is null
     or p_evidence_type not in ('statement_document','transaction_receipt','collision_support','other')
     or length(btrim(coalesce(p_file_name,''))) not between 1 and 240
     or p_mime_type not in ('application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain')
     or p_byte_size not between 1 and 10485760
     or coalesce(p_sha256,'') !~ '^[0-9a-f]{64}$'
     or p_storage_object_path is null
     or p_storage_object_path !~ ('^own-statements/'||p_import_id::text||'/[^/]+$')
     or p_storage_object_path ~ '(^/|\\.\\.)'
     or length(coalesce(p_description,'')) > 2000 then
    raise exception 'Statement evidence metadata is invalid' using errcode='22023';
  end if;
  if not exists (
    select 1 from own_business.collection_statement_imports i where i.id=p_import_id
  ) then
    raise exception 'Statement import does not exist' using errcode='23503';
  end if;
  if p_collision_group_fingerprint is not null and not exists (
    select 1 from own_business.collection_statement_reference_collisions c
    where c.collision_group_fingerprint=p_collision_group_fingerprint
      and c.import_id=p_import_id
  ) then
    raise exception 'Collision group does not belong to this import' using errcode='22023';
  end if;
  if not exists (
    select 1 from storage.objects o
    where o.bucket_id='own-collection-statement-evidence'
      and o.name=p_storage_object_path
  ) then
    raise exception 'Uploaded private evidence object was not found' using errcode='P0002';
  end if;

  v_fingerprint := md5(concat_ws('|',p_import_id::text,coalesce(p_collision_group_fingerprint,''),
    p_evidence_type,p_file_name,p_mime_type,p_byte_size::text,p_sha256,
    p_storage_object_path,coalesce(p_description,''),p_actor_id::text));
  select * into v_existing from own_business.collection_statement_evidence
  where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Evidence request ID reused with different payload' using errcode='23505';
    end if;
    return jsonb_build_object(
      'evidence_id',v_existing.id,'import_id',v_existing.import_id,
      'collision_group_fingerprint',v_existing.collision_group_fingerprint,
      'evidence_type',v_existing.evidence_type,'file_name',v_existing.file_name,
      'mime_type',v_existing.mime_type,'byte_size',v_existing.byte_size,
      'sha256',v_existing.sha256,'storage_object_path',v_existing.storage_object_path,
      'description',v_existing.description,'sha256_verified_at',v_existing.sha256_verified_at,
      'submitted_by',v_existing.submitted_by,'created_at',v_existing.created_at
    );
  end if;

  insert into own_business.collection_statement_evidence(
    request_id,request_fingerprint,import_id,collision_group_fingerprint,
    evidence_type,file_name,mime_type,byte_size,sha256,storage_object_path,
    description,submitted_by
  ) values (
    p_request_id,v_fingerprint,p_import_id,p_collision_group_fingerprint,
    p_evidence_type,btrim(p_file_name),p_mime_type,p_byte_size,p_sha256,
    p_storage_object_path,btrim(coalesce(p_description,'')),p_actor_id
  ) returning id into v_id;

  return jsonb_build_object(
    'evidence_id',v_id,'import_id',p_import_id,
    'collision_group_fingerprint',p_collision_group_fingerprint,
    'evidence_type',p_evidence_type,'file_name',btrim(p_file_name),
    'mime_type',p_mime_type,'byte_size',p_byte_size,'sha256',p_sha256,
    'storage_object_path',p_storage_object_path,'description',btrim(coalesce(p_description,'')),
    'sha256_verified_at',now(),'submitted_by',p_actor_id,'created_at',now()
  );
end;
$$;

revoke all on function private.admin_register_own_statement_evidence(uuid,uuid,text,text,text,text,bigint,text,text,text,uuid)
  from public,anon,authenticated;
grant execute on function private.admin_register_own_statement_evidence(uuid,uuid,text,text,text,text,bigint,text,text,text,uuid)
  to service_role;

create or replace function public.admin_register_own_statement_evidence(
  p_request_id uuid,p_import_id uuid,p_collision_group_fingerprint text,
  p_evidence_type text,p_file_name text,p_mime_type text,p_byte_size bigint,
  p_sha256 text,p_storage_object_path text,p_description text,p_actor_id uuid
)
returns jsonb language sql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_register_own_statement_evidence(
  p_request_id,p_import_id,p_collision_group_fingerprint,p_evidence_type,
  p_file_name,p_mime_type,p_byte_size,p_sha256,p_storage_object_path,p_description,p_actor_id
) $$;

revoke all on function public.admin_register_own_statement_evidence(uuid,uuid,text,text,text,text,bigint,text,text,text,uuid)
  from public,anon,authenticated;
grant execute on function public.admin_register_own_statement_evidence(uuid,uuid,text,text,text,text,bigint,text,text,text,uuid)
  to service_role;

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
    'created_at',e.created_at
  ) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_rows
  from own_business.collection_statement_evidence e
  where e.import_id=p_import_id;
  return jsonb_build_object('import_id',p_import_id,'evidence',v_rows);
end;
$$;
revoke all on function public.admin_get_own_statement_evidence(uuid) from public,anon;
grant execute on function public.admin_get_own_statement_evidence(uuid) to authenticated;
