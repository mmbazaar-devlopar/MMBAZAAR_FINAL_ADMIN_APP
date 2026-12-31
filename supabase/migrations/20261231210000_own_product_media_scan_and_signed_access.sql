-- Own PIM media scan event ledger and clean-only signed access contract.
create table if not exists public.own_product_media_scan_events (
  id bigint generated always as identity primary key,
  asset_id text not null references public.own_product_media_assets(id) on delete restrict,
  product_id text not null references public.products(id) on delete restrict,
  scanner_job_id text not null unique,
  scanner_provider text not null,
  scanner_version text,
  file_sha256 text not null check(file_sha256 ~ '^[0-9a-f]{64}$'),
  verdict text not null check(verdict in ('clean','quarantined','scan_failed')),
  detail_code text,
  occurred_at timestamptz not null default now()
);
create index if not exists own_product_media_scan_asset_idx
  on public.own_product_media_scan_events(asset_id,occurred_at desc);

alter table public.own_product_media_scan_events enable row level security;
revoke all on public.own_product_media_scan_events from public,anon,authenticated;
grant select on public.own_product_media_scan_events to authenticated;
drop policy if exists own_product_media_scan_events_read on public.own_product_media_scan_events;
create policy own_product_media_scan_events_read on public.own_product_media_scan_events
for select to authenticated using (private.own_pim_product_allowed(product_id));

create or replace function private.admin_apply_own_product_media_scan_result(
 p_asset_id text,p_scanner_job_id text,p_scanner_provider text,p_scanner_version text,
 p_file_sha256 text,p_verdict text,p_detail_code text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_media_assets%rowtype; existing public.own_product_media_scan_events%rowtype;
begin
  if coalesce(auth.role(),'') <> 'service_role' then
    raise exception 'Trusted scanner service required' using errcode='42501';
  end if;
  if p_verdict not in ('clean','quarantined','scan_failed') or
     nullif(btrim(p_scanner_job_id),'') is null or
     nullif(btrim(p_scanner_provider),'') is null or
     p_file_sha256 !~ '^[0-9a-f]{64}$' then
    raise exception 'Scan result payload is invalid' using errcode='22023';
  end if;
  select * into v from public.own_product_media_assets where id=p_asset_id for update;
  if not found then raise exception 'Own media asset not found' using errcode='P0002'; end if;
  if v.sha256<>lower(p_file_sha256) then raise exception 'Scanner digest mismatch' using errcode='40001'; end if;
  select * into existing from public.own_product_media_scan_events where scanner_job_id=p_scanner_job_id;
  if found then
    if existing.asset_id<>v.id or existing.file_sha256<>lower(p_file_sha256) or existing.verdict<>p_verdict then
      raise exception 'Scanner job idempotency conflict' using errcode='40001';
    end if;
    return jsonb_build_object('asset_id',v.id,'scan_status',v.scan_status,'idempotent_replay',true);
  end if;
  if v.scan_status='clean' and p_verdict<>'clean' then
    raise exception 'Clean asset cannot be downgraded by a later callback' using errcode='40001';
  end if;
  if v.scan_status='quarantined' and p_verdict<>'quarantined' then
    raise exception 'Quarantined asset requires a separately authorized release workflow' using errcode='42501';
  end if;
  insert into public.own_product_media_scan_events(
    asset_id,product_id,scanner_job_id,scanner_provider,scanner_version,file_sha256,verdict,detail_code
  ) values(
    v.id,v.product_id,btrim(p_scanner_job_id),btrim(p_scanner_provider),
    nullif(btrim(coalesce(p_scanner_version,'')),''),lower(p_file_sha256),p_verdict,
    nullif(left(btrim(coalesce(p_detail_code,'')),120),'')
  );
  update public.own_product_media_assets set scan_status=p_verdict
    where id=v.id;
  return jsonb_build_object('asset_id',v.id,'scan_status',p_verdict,'idempotent_replay',false);
end $$;

create or replace function private.admin_get_own_product_media_asset(p_asset_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_media_assets%rowtype;
begin
  select * into v from public.own_product_media_assets a
  where a.id=p_asset_id and private.own_pim_product_allowed(a.product_id)
    and a.scan_status='clean' and a.archived_at is null
    and exists(select 1 from public.own_product_media m
      where m.id=a.media_id and m.product_id=a.product_id and m.is_active);
  if not found then raise exception 'Clean active Own media asset not found or access denied' using errcode='42501'; end if;
  return jsonb_build_object(
    'asset_id',v.id,'product_id',v.product_id,'media_id',v.media_id,
    'storage_object_path',v.storage_object_path,'mime_type',v.mime_type,
    'file_name',v.file_name,'sha256',v.sha256,'scan_status',v.scan_status
  );
end $$;

create or replace function public.admin_get_own_product_media_asset(p_asset_id text)
returns jsonb language sql stable security invoker set search_path=public,private,pg_temp
as $$ select private.admin_get_own_product_media_asset($1) $$;

revoke all on function private.admin_apply_own_product_media_scan_result(text,text,text,text,text,text,text),
 public.admin_apply_own_product_media_scan_result(text,text,text,text,text,text,text),
 private.admin_get_own_product_media_asset(text),
 public.admin_get_own_product_media_asset(text) from public,anon,authenticated;
grant execute on function private.admin_apply_own_product_media_scan_result(text,text,text,text,text,text,text),
 public.admin_apply_own_product_media_scan_result(text,text,text,text,text,text,text)
to service_role;
grant execute on function private.admin_get_own_product_media_asset(text),
 public.admin_get_own_product_media_asset(text) to authenticated;

comment on table public.own_product_media_scan_events is
'Immutable Own PIM malware/content scan event ledger. Only trusted service-role scanner callbacks can append results.';

create or replace function private.admin_list_own_product_media_scan_events(p_product_id text)
returns setof public.own_product_media_scan_events
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.own_pim_product_allowed(p_product_id) then
    raise exception 'Own media scan history permission denied' using errcode='42501';
  end if;
  return query select * from public.own_product_media_scan_events
    where product_id=p_product_id order by occurred_at desc,id desc limit 250;
end $$;

create or replace function public.admin_list_own_product_media_scan_events(p_product_id text)
returns setof public.own_product_media_scan_events
language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_product_media_scan_events($1) $$;

revoke all on function private.admin_list_own_product_media_scan_events(text),
 public.admin_list_own_product_media_scan_events(text) from public,anon;
grant execute on function private.admin_list_own_product_media_scan_events(text),
 public.admin_list_own_product_media_scan_events(text) to authenticated;
