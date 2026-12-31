-- Private binary media assets for Own Business PIM.
-- Upload is service-role mediated after the caller JWT is authorized by the Edge Function.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values(
  'own-product-media','own-product-media',false,26214400,
  array['image/jpeg','image/png','image/webp','video/mp4','application/pdf']::text[]
)
on conflict(id) do update set
  public=false,
  file_size_limit=excluded.file_size_limit,
  allowed_mime_types=excluded.allowed_mime_types;

create table if not exists public.own_product_media_assets (
  id text primary key,
  product_id text not null references public.products(id) on delete restrict,
  media_id text not null references public.own_product_media(id) on delete restrict,
  storage_object_path text not null unique,
  file_name text not null,
  mime_type text not null check (mime_type in ('image/jpeg','image/png','image/webp','video/mp4','application/pdf')),
  byte_size bigint not null check (byte_size between 1 and 26214400),
  sha256 text not null check (sha256 ~ '^[0-9a-f]{64}$'),
  scan_status text not null default 'pending_scan'
    check (scan_status in ('pending_scan','clean','quarantined','scan_failed')),
  uploaded_by uuid not null default auth.uid(),
  uploaded_at timestamptz not null default now(),
  archived_at timestamptz,
  constraint own_product_media_asset_path check (
    storage_object_path like 'own-products/' || product_id || '/%' and
    storage_object_path not like '%..%' and storage_object_path not like '/%'
  ),
  constraint own_product_media_asset_filename check (length(btrim(file_name)) between 1 and 240)
);
create index if not exists own_product_media_assets_product_idx
  on public.own_product_media_assets(product_id,uploaded_at desc);
create unique index if not exists own_product_media_assets_sha_product_uq
  on public.own_product_media_assets(product_id,sha256) where archived_at is null;

alter table public.own_product_media_assets enable row level security;
revoke all on public.own_product_media_assets from public,anon,authenticated;
grant select on public.own_product_media_assets to authenticated;
drop policy if exists own_product_media_assets_read on public.own_product_media_assets;
create policy own_product_media_assets_read on public.own_product_media_assets
for select to authenticated using (private.own_pim_product_allowed(product_id));

drop policy if exists own_product_media_private_read on storage.objects;
create policy own_product_media_private_read on storage.objects
for select to authenticated using (
  bucket_id='own-product-media' and
  private.can_manage_products() and
  exists (
    select 1 from public.own_product_media_assets a
    where a.storage_object_path=name and a.scan_status='clean' and a.archived_at is null
      and exists (select 1 from public.own_product_media m where m.id=a.media_id and m.is_active)
  )
);

create or replace function private.admin_register_own_product_media_asset(
  p_asset_id text,p_product_id text,p_media_id text,p_storage_object_path text,
  p_file_name text,p_mime_type text,p_byte_size bigint,p_sha256 text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_media_assets%rowtype;
begin
  if not private.own_pim_product_allowed(p_product_id) then
    raise exception 'নিজস্ব PIM media permission নেই' using errcode='42501';
  end if;
  if not exists(select 1 from public.own_product_media m
      where m.id=p_media_id and m.product_id=p_product_id and m.is_active
        and ((m.media_type='image' and p_mime_type like 'image/%')
          or (m.media_type='video' and p_mime_type='video/mp4')
          or (m.media_type='document' and p_mime_type='application/pdf'))) then
    raise exception 'নিজস্ব active media record পাওয়া যায়নি' using errcode='P0002';
  end if;
  if p_asset_id !~ '^[0-9a-f-]{36}$' or
     p_storage_object_path not like 'own-products/' || p_product_id || '/' || p_asset_id || '.%' or
     p_storage_object_path like '%..%' or p_storage_object_path like '/%' then
    raise exception 'Media object path সঠিক নয়' using errcode='22023';
  end if;
  if p_mime_type not in ('image/jpeg','image/png','image/webp','video/mp4','application/pdf') or
     p_byte_size not between 1 and 26214400 or p_sha256 !~ '^[0-9a-f]{64}$' or
     nullif(btrim(p_file_name),'') is null then
    raise exception 'Media file metadata সঠিক নয়' using errcode='22023';
  end if;
  insert into public.own_product_media_assets(
    id,product_id,media_id,storage_object_path,file_name,mime_type,byte_size,sha256
  ) values(p_asset_id,p_product_id,p_media_id,p_storage_object_path,btrim(p_file_name),
    p_mime_type,p_byte_size,lower(p_sha256))
  on conflict(id) do nothing
  returning * into v;
  if not found then
    select * into v from public.own_product_media_assets where id=p_asset_id;
    if v.product_id<>p_product_id or v.media_id<>p_media_id or v.sha256<>lower(p_sha256) then
      raise exception 'Upload idempotency conflict' using errcode='40001';
    end if;
  end if;
  return jsonb_build_object(
    'id',v.id,'product_id',v.product_id,'media_id',v.media_id,
    'storage_object_path',v.storage_object_path,'file_name',v.file_name,
    'mime_type',v.mime_type,'byte_size',v.byte_size,'sha256',v.sha256,
    'scan_status',v.scan_status,'uploaded_at',v.uploaded_at
  );
end $$;

create or replace function public.admin_register_own_product_media_asset(
 p_asset_id text,p_product_id text,p_media_id text,p_storage_object_path text,
 p_file_name text,p_mime_type text,p_byte_size bigint,p_sha256 text
) returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_register_own_product_media_asset($1,$2,$3,$4,$5,$6,$7,$8) $$;

revoke all on function private.admin_register_own_product_media_asset(text,text,text,text,text,text,bigint,text),
 public.admin_register_own_product_media_asset(text,text,text,text,text,text,bigint,text) from public,anon;
grant execute on function private.admin_register_own_product_media_asset(text,text,text,text,text,text,bigint,text),
 public.admin_register_own_product_media_asset(text,text,text,text,text,text,bigint,text) to authenticated;

comment on table public.own_product_media_assets is
'Private Own PIM binary media objects. Uploads remain pending_scan and are not readable through Storage until an approved scanner marks them clean.';

create or replace function private.admin_list_own_product_media_assets(p_product_id text)
returns setof public.own_product_media_assets
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.own_pim_product_allowed(p_product_id) then
    raise exception 'নিজস্ব PIM media permission নেই' using errcode='42501';
  end if;
  return query select * from public.own_product_media_assets
    where product_id=p_product_id and archived_at is null order by uploaded_at desc,id;
end $$;

create or replace function public.admin_list_own_product_media_assets(p_product_id text)
returns setof public.own_product_media_assets
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_product_media_assets($1) $$;

revoke all on function private.admin_list_own_product_media_assets(text),
 public.admin_list_own_product_media_assets(text) from public,anon;
grant execute on function private.admin_list_own_product_media_assets(text),
 public.admin_list_own_product_media_assets(text) to authenticated;
