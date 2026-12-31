-- Private Reseller dispatch/delivery evidence. Evidence is descriptive only and never advances order or stock state.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('reseller-fulfillment-evidence','reseller-fulfillment-evidence',false,10485760,
 array['application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain'])
on conflict(id) do update set public=false,file_size_limit=excluded.file_size_limit,
 allowed_mime_types=excluded.allowed_mime_types;

create table if not exists reseller_business.order_fulfillment_evidence (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 order_id uuid not null references reseller_business.orders(id) on delete restrict,
 reseller_id uuid not null references public.reseller_profiles(user_id) on delete restrict,
 evidence_type text not null check(evidence_type in
  ('packing_proof','dispatch_proof','courier_receipt','delivery_proof','failed_delivery_proof','return_proof','other')),
 file_name text not null check(length(btrim(file_name)) between 1 and 240),
 mime_type text not null check(mime_type in ('application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain')),
 byte_size bigint not null check(byte_size between 1 and 10485760),
 sha256 text not null check(sha256 ~ '^[0-9a-f]{64}$'),
 storage_object_path text not null unique check(storage_object_path ~ '^reseller-fulfillment/[0-9a-f-]{36}/[^/]+$'),
 note text not null default '' check(length(note)<=2000),
 verified_at timestamptz not null default now(),
 uploaded_by uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now()
);
create index if not exists reseller_order_fulfillment_evidence_order_idx
 on reseller_business.order_fulfillment_evidence(order_id,created_at desc);
alter table reseller_business.order_fulfillment_evidence enable row level security;
revoke all on reseller_business.order_fulfillment_evidence from public,anon,authenticated;

create or replace function private.prevent_reseller_order_fulfillment_evidence_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Reseller order fulfilment evidence is immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_reseller_order_fulfillment_evidence_mutation() from public,anon,authenticated;
drop trigger if exists reseller_order_fulfillment_evidence_immutable on reseller_business.order_fulfillment_evidence;
create trigger reseller_order_fulfillment_evidence_immutable before update or delete
on reseller_business.order_fulfillment_evidence for each row
execute function private.prevent_reseller_order_fulfillment_evidence_mutation();

create or replace function private.can_access_reseller_fulfillment_order(p_order_id uuid)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$ select private.is_admin() and exists(select 1 from reseller_business.orders o where o.id=p_order_id) $$;
revoke all on function private.can_access_reseller_fulfillment_order(uuid) from public,anon;
grant execute on function private.can_access_reseller_fulfillment_order(uuid) to authenticated;

create or replace function private.can_delete_unregistered_reseller_fulfillment_object(p_path text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$ select private.is_admin() and not exists(
 select 1 from reseller_business.order_fulfillment_evidence e where e.storage_object_path=p_path) $$;
revoke all on function private.can_delete_unregistered_reseller_fulfillment_object(text) from public,anon;
grant execute on function private.can_delete_unregistered_reseller_fulfillment_object(text) to authenticated;

drop policy if exists reseller_fulfillment_objects_insert on storage.objects;
create policy reseller_fulfillment_objects_insert on storage.objects for insert to authenticated
with check(bucket_id='reseller-fulfillment-evidence'
 and (storage.foldername(name))[1]='reseller-fulfillment'
 and private.can_access_reseller_fulfillment_order(((storage.foldername(name))[2])::uuid));
drop policy if exists reseller_fulfillment_objects_select on storage.objects;
create policy reseller_fulfillment_objects_select on storage.objects for select to authenticated
using(bucket_id='reseller-fulfillment-evidence'
 and (storage.foldername(name))[1]='reseller-fulfillment'
 and private.can_access_reseller_fulfillment_order(((storage.foldername(name))[2])::uuid));
drop policy if exists reseller_fulfillment_objects_delete_orphan on storage.objects;
create policy reseller_fulfillment_objects_delete_orphan on storage.objects for delete to authenticated
using(bucket_id='reseller-fulfillment-evidence'
 and (storage.foldername(name))[1]='reseller-fulfillment'
 and private.can_access_reseller_fulfillment_order(((storage.foldername(name))[2])::uuid)
 and private.can_delete_unregistered_reseller_fulfillment_object(name));

create or replace function private.admin_get_reseller_fulfillment_evidence_access(p_order_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$ declare v_result jsonb; begin
 if not private.can_access_reseller_fulfillment_order(p_order_id) then
  raise exception 'Reseller order evidence access denied' using errcode='42501'; end if;
 select jsonb_build_object('order_id',o.id,'reseller_id',o.reseller_id,'order_status',o.status)
 into v_result from reseller_business.orders o where o.id=p_order_id;
 return coalesce(v_result,'{}'::jsonb);
end $$;

create or replace function private.admin_register_reseller_fulfillment_evidence(
 p_request_id uuid,p_order_id uuid,p_reseller_id uuid,p_evidence_type text,p_file_name text,
 p_mime_type text,p_byte_size bigint,p_sha256 text,p_storage_object_path text,p_note text,p_uploaded_by uuid)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$ declare v_existing reseller_business.order_fulfillment_evidence%rowtype;
 v_fingerprint text; v_id uuid; v_file text:=btrim(coalesce(p_file_name,''));
 v_mime text:=lower(btrim(coalesce(p_mime_type,''))); v_path text:=btrim(coalesce(p_storage_object_path,''));
 v_note text:=btrim(coalesce(p_note,''));
begin
 if coalesce(auth.role(),'')<>'service_role' then raise exception 'Service role required' using errcode='42501'; end if;
 if p_request_id is null or p_order_id is null or p_reseller_id is null
  or p_evidence_type not in ('packing_proof','dispatch_proof','courier_receipt','delivery_proof','failed_delivery_proof','return_proof','other')
  or length(v_file) not between 1 and 240
  or v_mime not in ('application/pdf','image/jpeg','image/png','image/webp','text/csv','text/plain')
  or p_byte_size not between 1 and 10485760 or coalesce(p_sha256,'') !~ '^[0-9a-f]{64}$'
  or v_path !~ ('^reseller-fulfillment/'||p_order_id::text||'/[^/]+$')
  or length(v_note)>2000 or p_uploaded_by is null then
  raise exception 'Reseller fulfilment evidence metadata is invalid' using errcode='22023'; end if;
 if not exists(select 1 from reseller_business.orders o where o.id=p_order_id and o.reseller_id=p_reseller_id) then
  raise exception 'Reseller order ownership mismatch' using errcode='42501'; end if;
 if not exists(select 1 from storage.objects s where s.bucket_id='reseller-fulfillment-evidence' and s.name=v_path) then
  raise exception 'Private evidence object does not exist' using errcode='P0002'; end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id::text,p_reseller_id::text,p_evidence_type,v_file,v_mime,
  p_byte_size,p_sha256,v_path,v_note,p_uploaded_by::text));
 select * into v_existing from reseller_business.order_fulfillment_evidence where request_id=p_request_id;
 if found then
  if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Evidence request ID reused' using errcode='23505'; end if;
  return to_jsonb(v_existing); end if;
 insert into reseller_business.order_fulfillment_evidence(request_id,request_fingerprint,order_id,reseller_id,
  evidence_type,file_name,mime_type,byte_size,sha256,storage_object_path,note,uploaded_by)
 values(p_request_id,v_fingerprint,p_order_id,p_reseller_id,p_evidence_type,v_file,v_mime,p_byte_size,
  p_sha256,v_path,v_note,p_uploaded_by) on conflict(request_id) do nothing returning id into v_id;
 if v_id is null then
  select * into v_existing from reseller_business.order_fulfillment_evidence where request_id=p_request_id for update;
  if not found or v_existing.request_fingerprint<>v_fingerprint then raise exception 'Evidence registration conflict' using errcode='23505'; end if;
  return to_jsonb(v_existing); end if;
 select * into v_existing from reseller_business.order_fulfillment_evidence where id=v_id;
 return to_jsonb(v_existing);
end $$;

revoke all on function private.admin_get_reseller_fulfillment_evidence_access(uuid),
 private.admin_register_reseller_fulfillment_evidence(uuid,uuid,uuid,text,text,text,bigint,text,text,text,uuid)
 from public,anon,authenticated;
grant execute on function private.admin_get_reseller_fulfillment_evidence_access(uuid) to authenticated;
grant execute on function private.admin_register_reseller_fulfillment_evidence(uuid,uuid,uuid,text,text,text,bigint,text,text,text,uuid)
 to service_role;

create or replace function public.admin_get_reseller_fulfillment_evidence_access(p_order_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$ select private.admin_get_reseller_fulfillment_evidence_access($1) $$;
create or replace function public.admin_register_reseller_fulfillment_evidence(
 p_request_id uuid,p_order_id uuid,p_reseller_id uuid,p_evidence_type text,p_file_name text,
 p_mime_type text,p_byte_size bigint,p_sha256 text,p_storage_object_path text,p_note text,p_uploaded_by uuid)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$ select private.admin_register_reseller_fulfillment_evidence($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11) $$;
create or replace function public.admin_get_reseller_fulfillment_evidence(p_order_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,reseller_business,pg_temp
as $$ declare v_rows jsonb; begin
 if not private.can_access_reseller_fulfillment_order(p_order_id) then
  raise exception 'Reseller order evidence access denied' using errcode='42501'; end if;
 select coalesce(jsonb_agg(to_jsonb(e) order by e.created_at desc,e.id desc),'[]'::jsonb)
 into v_rows from reseller_business.order_fulfillment_evidence e where e.order_id=p_order_id;
 return jsonb_build_object('order_id',p_order_id,'evidence',v_rows);
end $$;
revoke all on function public.admin_get_reseller_fulfillment_evidence_access(uuid),
 public.admin_register_reseller_fulfillment_evidence(uuid,uuid,uuid,text,text,text,bigint,text,text,text,uuid),
 public.admin_get_reseller_fulfillment_evidence(uuid) from public,anon;
grant execute on function public.admin_get_reseller_fulfillment_evidence_access(uuid),
 public.admin_get_reseller_fulfillment_evidence(uuid) to authenticated;
grant execute on function public.admin_register_reseller_fulfillment_evidence(uuid,uuid,uuid,text,text,text,bigint,text,text,text,uuid)
 to service_role;
