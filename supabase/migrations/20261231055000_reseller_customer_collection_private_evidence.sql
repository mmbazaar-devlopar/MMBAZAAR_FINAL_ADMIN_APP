-- Private evidence attached to immutable Reseller customer collection events.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values(
  'reseller-collection-evidence','reseller-collection-evidence',false,10485760,
  array['application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain']
)
on conflict(id) do update set
  public=false,file_size_limit=excluded.file_size_limit,allowed_mime_types=excluded.allowed_mime_types;

create table if not exists reseller_business.customer_collection_evidence (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  collection_event_id uuid not null
    references reseller_business.customer_collection_events(id) on delete restrict,
  order_id uuid not null references reseller_business.orders(id) on delete restrict,
  reseller_id uuid not null references public.reseller_profiles(user_id) on delete restrict,
  evidence_type text not null check (evidence_type in (
    'payment_receipt','bank_statement','mobile_wallet_receipt','cash_receipt','other'
  )),
  file_name text not null check (length(btrim(file_name)) between 1 and 240),
  mime_type text not null check (mime_type in (
    'application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain'
  )),
  byte_size bigint not null check (byte_size between 1 and 10485760),
  sha256 text not null check (sha256 ~ '^[0-9a-f]{64}$'),
  storage_object_path text not null unique check (
    storage_object_path ~ '^reseller-collections/[0-9a-f-]{36}/[^/]+$'
  ),
  note text not null default '' check (length(note)<=2000),
  verified_at timestamptz not null default now(),
  uploaded_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists reseller_collection_evidence_event_idx
  on reseller_business.customer_collection_evidence(collection_event_id,created_at desc);

alter table reseller_business.customer_collection_evidence enable row level security;
revoke all on reseller_business.customer_collection_evidence from public,anon,authenticated;

create or replace function private.prevent_reseller_collection_evidence_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Reseller customer collection evidence is immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_reseller_collection_evidence_mutation() from public,anon,authenticated;
drop trigger if exists reseller_collection_evidence_immutable
  on reseller_business.customer_collection_evidence;
create trigger reseller_collection_evidence_immutable before update or delete
on reseller_business.customer_collection_evidence for each row
execute function private.prevent_reseller_collection_evidence_mutation();

create or replace function private.can_access_reseller_collection_event(p_collection_event_id uuid)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$
  select private.is_admin()
    and exists(
      select 1 from reseller_business.customer_collection_events e
      where e.id=p_collection_event_id
    )
$$;
revoke all on function private.can_access_reseller_collection_event(uuid) from public,anon;
grant execute on function private.can_access_reseller_collection_event(uuid) to authenticated;

create or replace function private.can_delete_unregistered_reseller_collection_object(p_object_path text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$
  select private.is_admin()
    and not exists(
      select 1 from reseller_business.customer_collection_evidence e
      where e.storage_object_path=p_object_path
    )
$$;
revoke all on function private.can_delete_unregistered_reseller_collection_object(text) from public,anon;
grant execute on function private.can_delete_unregistered_reseller_collection_object(text) to authenticated;

drop policy if exists reseller_collection_evidence_objects_insert on storage.objects;
create policy reseller_collection_evidence_objects_insert on storage.objects
for insert to authenticated
with check (
  bucket_id='reseller-collection-evidence'
  and (storage.foldername(name))[1]='reseller-collections'
  and private.can_access_reseller_collection_event(((storage.foldername(name))[2])::uuid)
);
drop policy if exists reseller_collection_evidence_objects_select on storage.objects;
create policy reseller_collection_evidence_objects_select on storage.objects
for select to authenticated
using (
  bucket_id='reseller-collection-evidence'
  and (storage.foldername(name))[1]='reseller-collections'
  and private.can_access_reseller_collection_event(((storage.foldername(name))[2])::uuid)
);
drop policy if exists reseller_collection_evidence_objects_delete_orphan on storage.objects;
create policy reseller_collection_evidence_objects_delete_orphan on storage.objects
for delete to authenticated
using (
  bucket_id='reseller-collection-evidence'
  and (storage.foldername(name))[1]='reseller-collections'
  and private.can_access_reseller_collection_event(((storage.foldername(name))[2])::uuid)
  and private.can_delete_unregistered_reseller_collection_object(name)
);

create or replace function private.admin_get_reseller_collection_evidence_access(p_collection_event_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_access_reseller_collection_event(p_collection_event_id) then
    raise exception 'Reseller collection evidence access denied' using errcode='42501';
  end if;
  select jsonb_build_object(
    'collection_event_id',e.id,'order_id',e.order_id,'reseller_id',o.reseller_id,
    'amount',e.amount,'payment_method',e.payment_method,'received_at',e.received_at
  ) into v_result
  from reseller_business.customer_collection_events e
  join reseller_business.orders o on o.id=e.order_id
  where e.id=p_collection_event_id;
  return coalesce(v_result,'{}'::jsonb);
end;
$$;

create or replace function private.admin_register_reseller_collection_evidence(
  p_request_id uuid,p_collection_event_id uuid,p_order_id uuid,p_reseller_id uuid,
  p_evidence_type text,p_file_name text,p_mime_type text,p_byte_size bigint,
  p_sha256 text,p_storage_object_path text,p_note text,p_uploaded_by uuid
)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$
declare
  v_existing reseller_business.customer_collection_evidence%rowtype;
  v_fingerprint text;
  v_id uuid;
  v_file text:=btrim(coalesce(p_file_name,''));
  v_mime text:=lower(btrim(coalesce(p_mime_type,'')));
  v_path text:=btrim(coalesce(p_storage_object_path,''));
  v_note text:=btrim(coalesce(p_note,''));
begin
  if coalesce(auth.role(),'')<>'service_role' then
    raise exception 'Service role required for collection evidence registration' using errcode='42501';
  end if;
  if p_request_id is null or p_collection_event_id is null or p_order_id is null or p_reseller_id is null
     or p_evidence_type not in ('payment_receipt','bank_statement','mobile_wallet_receipt','cash_receipt','other')
     or length(v_file) not between 1 and 240
     or v_mime not in ('application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain')
     or p_byte_size not between 1 and 10485760
     or coalesce(p_sha256,'') !~ '^[0-9a-f]{64}$'
     or v_path !~ ('^reseller-collections/'||p_collection_event_id::text||'/[^/]+$')
     or length(v_note)>2000 or p_uploaded_by is null then
    raise exception 'Reseller collection evidence metadata is invalid' using errcode='22023';
  end if;
  if not exists(
    select 1 from reseller_business.customer_collection_events e
    join reseller_business.orders o on o.id=e.order_id
    where e.id=p_collection_event_id and e.order_id=p_order_id and o.reseller_id=p_reseller_id
  ) then
    raise exception 'Reseller collection/order ownership mismatch' using errcode='42501';
  end if;
  if not exists(
    select 1 from storage.objects o
    where o.bucket_id='reseller-collection-evidence' and o.name=v_path
  ) then
    raise exception 'Private collection evidence object does not exist' using errcode='P0002';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_collection_event_id::text,p_order_id::text,p_reseller_id::text,
    p_evidence_type,v_file,v_mime,p_byte_size,p_sha256,v_path,v_note,p_uploaded_by::text));
  select * into v_existing from reseller_business.customer_collection_evidence where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Collection evidence request ID reused with different payload' using errcode='23505';
    end if;
    return to_jsonb(v_existing);
  end if;
  insert into reseller_business.customer_collection_evidence(
    request_id,request_fingerprint,collection_event_id,order_id,reseller_id,
    evidence_type,file_name,mime_type,byte_size,sha256,storage_object_path,note,uploaded_by
  ) values(
    p_request_id,v_fingerprint,p_collection_event_id,p_order_id,p_reseller_id,
    p_evidence_type,v_file,v_mime,p_byte_size,p_sha256,v_path,v_note,p_uploaded_by
  ) on conflict(request_id) do nothing returning id into v_id;
  if v_id is null then
    select * into v_existing from reseller_business.customer_collection_evidence
    where request_id=p_request_id for update;
    if not found or v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Reseller collection evidence registration conflict' using errcode='23505';
    end if;
    return to_jsonb(v_existing);
  end if;
  select * into v_existing from reseller_business.customer_collection_evidence where id=v_id;
  return to_jsonb(v_existing);
end;
$$;

revoke all on function private.admin_get_reseller_collection_evidence_access(uuid),
  private.admin_register_reseller_collection_evidence(uuid,uuid,uuid,uuid,text,text,text,bigint,text,text,text,uuid)
  from public,anon,authenticated;
grant execute on function private.admin_get_reseller_collection_evidence_access(uuid) to authenticated;
grant execute on function private.admin_register_reseller_collection_evidence(uuid,uuid,uuid,uuid,text,text,text,bigint,text,text,text,uuid)
  to service_role;

create or replace function public.admin_get_reseller_collection_evidence_access(p_collection_event_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$ select private.admin_get_reseller_collection_evidence_access($1) $$;

create or replace function public.admin_register_reseller_collection_evidence(
  p_request_id uuid,p_collection_event_id uuid,p_order_id uuid,p_reseller_id uuid,
  p_evidence_type text,p_file_name text,p_mime_type text,p_byte_size bigint,
  p_sha256 text,p_storage_object_path text,p_note text,p_uploaded_by uuid
)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$ select private.admin_register_reseller_collection_evidence(
  $1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12
) $$;

create or replace function public.admin_get_reseller_collection_evidence(p_collection_event_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$
declare v_rows jsonb;
begin
  if not private.can_access_reseller_collection_event(p_collection_event_id) then
    raise exception 'Reseller collection evidence access denied' using errcode='42501';
  end if;
  select coalesce(jsonb_agg(to_jsonb(e) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_rows from reseller_business.customer_collection_evidence e
  where e.collection_event_id=p_collection_event_id;
  return jsonb_build_object('collection_event_id',p_collection_event_id,'evidence',v_rows);
end;
$$;

revoke all on function public.admin_get_reseller_collection_evidence_access(uuid),
  public.admin_register_reseller_collection_evidence(uuid,uuid,uuid,uuid,text,text,text,bigint,text,text,text,uuid),
  public.admin_get_reseller_collection_evidence(uuid) from public,anon;
grant execute on function public.admin_get_reseller_collection_evidence_access(uuid),
  public.admin_get_reseller_collection_evidence(uuid) to authenticated;
grant execute on function public.admin_register_reseller_collection_evidence(uuid,uuid,uuid,uuid,text,text,text,bigint,text,text,text,uuid)
  to service_role;
