-- Supplier remittance is an append-only financial event with retry-safe recording.
alter table public.supplier_remittances add column if not exists request_id uuid;
alter table public.supplier_remittances add column if not exists request_fingerprint text;
update public.supplier_remittances
set request_id=coalesce(request_id,gen_random_uuid()),
    request_fingerprint=coalesce(nullif(request_fingerprint,''),md5('legacy|'||id::text))
where request_id is null or request_fingerprint is null or request_fingerprint='';
alter table public.supplier_remittances
  alter column request_id set default gen_random_uuid(),
  alter column request_id set not null,
  alter column request_fingerprint set not null;
create unique index if not exists supplier_remittances_request_id_unique
  on public.supplier_remittances(request_id);

create or replace function private.prevent_supplier_finance_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,pg_temp
as $$ begin
  raise exception 'Supplier finance events are immutable; use an approved adjustment workflow' using errcode='55000';
end $$;
revoke all on function private.prevent_supplier_finance_event_mutation() from public,anon,authenticated;

drop trigger if exists supplier_remittances_immutable on public.supplier_remittances;
create trigger supplier_remittances_immutable before update or delete
on public.supplier_remittances for each row
execute function private.prevent_supplier_finance_event_mutation();
drop trigger if exists supplier_remittance_allocations_immutable on public.supplier_remittance_allocations;
create trigger supplier_remittance_allocations_immutable before update or delete
on public.supplier_remittance_allocations for each row
execute function private.prevent_supplier_finance_event_mutation();

create or replace function private.admin_record_supplier_remittance_v2_impl(
  p_request_id uuid,p_supplier_id text,p_amount numeric,p_method text,
  p_transaction_ref text default '',p_note text default ''
)
returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_reference text:=btrim(coalesce(p_transaction_ref,''));
  v_note text:=btrim(coalesce(p_note,''));
  v_fingerprint text;
  v_existing public.supplier_remittances%rowtype;
  v_id uuid;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or nullif(btrim(coalesce(p_supplier_id,'')),'') is null
     or p_amount is null or p_amount<=0 or p_amount::text !~ '^[0-9]+(\\.[0-9]{1,2})?$'
     or p_method not in ('bkash','nagad','cash')
     or length(v_reference)>200 or length(v_note)>2000 then
    raise exception 'Supplier remittance details are invalid' using errcode='22023';
  end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then
    raise exception 'Supplier not found' using errcode='P0002';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_supplier_id,p_amount::numeric(14,2)::text,p_method,v_reference,v_note));
  select * into v_existing from public.supplier_remittances where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Supplier remittance request ID reused with different payload' using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  insert into public.supplier_remittances(
    request_id,request_fingerprint,supplier_id,amount,method,transaction_ref,note,created_by
  ) values(
    p_request_id,v_fingerprint,p_supplier_id,p_amount,p_method,v_reference,v_note,auth.uid()
  ) on conflict(request_id) do nothing returning id into v_id;
  if v_id is null then
    select * into v_existing from public.supplier_remittances where request_id=p_request_id for update;
    if not found or v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Supplier remittance request conflict' using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  return v_id;
end;
$$;
revoke all on function private.admin_record_supplier_remittance_v2_impl(uuid,text,numeric,text,text,text)
  from public,anon,authenticated;
grant execute on function private.admin_record_supplier_remittance_v2_impl(uuid,text,numeric,text,text,text)
  to authenticated;

create or replace function public.admin_record_supplier_remittance_v2(
  p_request_id uuid,p_supplier_id text,p_amount numeric,p_method text,
  p_transaction_ref text default '',p_note text default ''
)
returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_supplier_remittance_v2_impl($1,$2,$3,$4,$5,$6) $$;
revoke all on function public.admin_record_supplier_remittance_v2(uuid,text,numeric,text,text,text)
  from public,anon;
grant execute on function public.admin_record_supplier_remittance_v2(uuid,text,numeric,text,text,text)
  to authenticated;

revoke all on function public.admin_record_supplier_remittance(text,numeric,text,text,text)
  from public,anon,authenticated;
revoke all on function private.admin_record_supplier_remittance_impl(text,numeric,text,text,text)
  from public,anon,authenticated;

-- Supplier remittance proof is stored separately from Supplier fulfilment documents.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values(
  'supplier-remittance-evidence','supplier-remittance-evidence',false,10485760,
  array['application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain']
)
on conflict(id) do update set
  public=false,file_size_limit=excluded.file_size_limit,allowed_mime_types=excluded.allowed_mime_types;

create table if not exists public.supplier_remittance_evidence (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  remittance_id uuid not null references public.supplier_remittances(id) on delete restrict,
  supplier_id text not null references public.suppliers(id) on delete restrict,
  evidence_type text not null check (evidence_type in ('payment_receipt','bank_statement','cash_receipt','other')),
  file_name text not null check (length(btrim(file_name)) between 1 and 240),
  mime_type text not null check (mime_type in ('application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain')),
  byte_size bigint not null check (byte_size between 1 and 10485760),
  sha256 text not null check (sha256 ~ '^[0-9a-f]{64}$'),
  storage_object_path text not null unique check (
    storage_object_path ~ '^supplier-remittances/[0-9a-f-]{36}/[^/]+$'
  ),
  note text not null default '' check (length(note)<=2000),
  verified_at timestamptz not null default now(),
  uploaded_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists supplier_remittance_evidence_remittance_idx
  on public.supplier_remittance_evidence(remittance_id,created_at desc);

alter table public.supplier_remittance_evidence enable row level security;
revoke all on public.supplier_remittance_evidence from public,anon,authenticated;

create or replace function private.prevent_supplier_remittance_evidence_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Supplier remittance evidence is immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_supplier_remittance_evidence_mutation() from public,anon,authenticated;
drop trigger if exists supplier_remittance_evidence_immutable on public.supplier_remittance_evidence;
create trigger supplier_remittance_evidence_immutable before update or delete
on public.supplier_remittance_evidence for each row
execute function private.prevent_supplier_remittance_evidence_mutation();

create or replace function private.can_access_supplier_remittance_scope(p_remittance_id text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
  select private.can_manage_finance()
    and exists(select 1 from public.supplier_remittances r where r.id::text=p_remittance_id)
$$;
revoke all on function private.can_access_supplier_remittance_scope(text) from public,anon;
grant execute on function private.can_access_supplier_remittance_scope(text) to authenticated;

create or replace function private.can_delete_unregistered_supplier_remittance_object(p_object_path text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
  select private.can_manage_finance()
    and not exists(select 1 from public.supplier_remittance_evidence e where e.storage_object_path=p_object_path)
$$;
revoke all on function private.can_delete_unregistered_supplier_remittance_object(text) from public,anon;
grant execute on function private.can_delete_unregistered_supplier_remittance_object(text) to authenticated;

drop policy if exists supplier_remittance_evidence_objects_insert on storage.objects;
create policy supplier_remittance_evidence_objects_insert on storage.objects
for insert to authenticated
with check (
  bucket_id='supplier-remittance-evidence'
  and (storage.foldername(name))[1]='supplier-remittances'
  and private.can_access_supplier_remittance_scope((storage.foldername(name))[2])
);
drop policy if exists supplier_remittance_evidence_objects_select on storage.objects;
create policy supplier_remittance_evidence_objects_select on storage.objects
for select to authenticated
using (
  bucket_id='supplier-remittance-evidence'
  and (storage.foldername(name))[1]='supplier-remittances'
  and private.can_access_supplier_remittance_scope((storage.foldername(name))[2])
);
drop policy if exists supplier_remittance_evidence_objects_delete_orphan on storage.objects;
create policy supplier_remittance_evidence_objects_delete_orphan on storage.objects
for delete to authenticated
using (
  bucket_id='supplier-remittance-evidence'
  and (storage.foldername(name))[1]='supplier-remittances'
  and private.can_access_supplier_remittance_scope((storage.foldername(name))[2])
  and private.can_delete_unregistered_supplier_remittance_object(name)
);

create or replace function private.admin_get_supplier_remittance_evidence_access(p_remittance_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_access_supplier_remittance_scope(p_remittance_id::text) then
    raise exception 'Supplier remittance access denied' using errcode='42501';
  end if;
  select jsonb_build_object(
    'remittance_id',r.id,'supplier_id',r.supplier_id,'amount',r.amount,
    'method',r.method,'transaction_ref',r.transaction_ref,'received_at',r.received_at
  ) into v_result from public.supplier_remittances r where r.id=p_remittance_id;
  return coalesce(v_result,'{}'::jsonb);
end;
$$;

create or replace function private.admin_register_supplier_remittance_evidence(
  p_request_id uuid,p_remittance_id uuid,p_supplier_id text,p_evidence_type text,
  p_file_name text,p_mime_type text,p_byte_size bigint,p_sha256 text,
  p_storage_object_path text,p_note text,p_uploaded_by uuid
)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_existing public.supplier_remittance_evidence%rowtype;
  v_fingerprint text;
  v_id uuid;
  v_file text:=btrim(coalesce(p_file_name,''));
  v_mime text:=lower(btrim(coalesce(p_mime_type,'')));
  v_path text:=btrim(coalesce(p_storage_object_path,''));
  v_note text:=btrim(coalesce(p_note,''));
begin
  if coalesce(auth.role(),'')<>'service_role' then
    raise exception 'Service role required for remittance evidence registration' using errcode='42501';
  end if;
  if p_request_id is null or p_remittance_id is null or nullif(btrim(coalesce(p_supplier_id,'')),'') is null
     or p_evidence_type not in ('payment_receipt','bank_statement','cash_receipt','other')
     or length(v_file) not between 1 and 240
     or v_mime not in ('application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain')
     or p_byte_size not between 1 and 10485760
     or coalesce(p_sha256,'') !~ '^[0-9a-f]{64}$'
     or v_path !~ ('^supplier-remittances/'||p_remittance_id::text||'/[^/]+$')
     or length(v_note)>2000 or p_uploaded_by is null then
    raise exception 'Supplier remittance evidence metadata is invalid' using errcode='22023';
  end if;
  if not exists(
    select 1 from public.supplier_remittances r
    where r.id=p_remittance_id and r.supplier_id=p_supplier_id
  ) then
    raise exception 'Supplier remittance scope mismatch' using errcode='42501';
  end if;
  if not exists(select 1 from storage.objects o where o.bucket_id='supplier-remittance-evidence' and o.name=v_path) then
    raise exception 'Private remittance evidence object does not exist' using errcode='P0002';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_remittance_id::text,p_supplier_id,p_evidence_type,
    v_file,v_mime,p_byte_size,p_sha256,v_path,v_note,p_uploaded_by::text));
  select * into v_existing from public.supplier_remittance_evidence where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Supplier remittance evidence request ID reused with different payload' using errcode='23505';
    end if;
    return to_jsonb(v_existing);
  end if;
  insert into public.supplier_remittance_evidence(
    request_id,request_fingerprint,remittance_id,supplier_id,evidence_type,
    file_name,mime_type,byte_size,sha256,storage_object_path,note,uploaded_by
  ) values(
    p_request_id,v_fingerprint,p_remittance_id,p_supplier_id,p_evidence_type,
    v_file,v_mime,p_byte_size,p_sha256,v_path,v_note,p_uploaded_by
  ) on conflict(request_id) do nothing returning id into v_id;
  if v_id is null then
    select * into v_existing from public.supplier_remittance_evidence where request_id=p_request_id for update;
    if not found or v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Supplier remittance evidence registration conflict' using errcode='23505';
    end if;
    return to_jsonb(v_existing);
  end if;
  select * into v_existing from public.supplier_remittance_evidence where id=v_id;
  return to_jsonb(v_existing);
end;
$$;

revoke all on function private.admin_get_supplier_remittance_evidence_access(uuid),
  private.admin_register_supplier_remittance_evidence(uuid,uuid,text,text,text,text,bigint,text,text,text,uuid)
  from public,anon,authenticated;
grant execute on function private.admin_get_supplier_remittance_evidence_access(uuid) to authenticated;
grant execute on function private.admin_register_supplier_remittance_evidence(uuid,uuid,text,text,text,text,bigint,text,text,text,uuid)
  to service_role;

create or replace function public.admin_get_supplier_remittance_evidence_access(p_remittance_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_supplier_remittance_evidence_access($1) $$;

create or replace function public.admin_register_supplier_remittance_evidence(
  p_request_id uuid,p_remittance_id uuid,p_supplier_id text,p_evidence_type text,
  p_file_name text,p_mime_type text,p_byte_size bigint,p_sha256 text,
  p_storage_object_path text,p_note text,p_uploaded_by uuid
)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_register_supplier_remittance_evidence(
  $1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11
) $$;

create or replace function public.admin_get_supplier_remittance_evidence(p_remittance_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_rows jsonb;
begin
  if not private.can_access_supplier_remittance_scope(p_remittance_id::text) then
    raise exception 'Supplier remittance access denied' using errcode='42501';
  end if;
  select coalesce(jsonb_agg(to_jsonb(e) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_rows from public.supplier_remittance_evidence e where e.remittance_id=p_remittance_id;
  return jsonb_build_object('remittance_id',p_remittance_id,'evidence',v_rows);
end;
$$;

revoke all on function public.admin_get_supplier_remittance_evidence_access(uuid),
  public.admin_register_supplier_remittance_evidence(uuid,uuid,text,text,text,text,bigint,text,text,text,uuid),
  public.admin_get_supplier_remittance_evidence(uuid) from public,anon;
grant execute on function public.admin_get_supplier_remittance_evidence_access(uuid),
  public.admin_get_supplier_remittance_evidence(uuid) to authenticated;
grant execute on function public.admin_register_supplier_remittance_evidence(uuid,uuid,text,text,text,text,bigint,text,text,text,uuid)
  to service_role;
