-- Supplier onboarding, KYC, service coverage, agreement and secret-reference vault boundaries.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('supplier-kyc-private','supplier-kyc-private',false,10485760,
  array['application/pdf','image/jpeg','image/png','image/webp'])
on conflict(id) do update set public=false,file_size_limit=excluded.file_size_limit,
  allowed_mime_types=excluded.allowed_mime_types;

create table if not exists public.supplier_business_profiles (
  supplier_id text primary key references public.suppliers(id) on delete restrict,
  legal_name text not null default '',
  business_registration_number text not null default '',
  tax_identifier text not null default '',
  contact_person text not null default '',
  email text not null default '',
  service_capabilities text[] not null default '{}',
  delivery_lead_time_days integer check (delivery_lead_time_days is null or delivery_lead_time_days between 0 and 365),
  working_hours jsonb not null default '{}'::jsonb,
  risk_flags jsonb not null default '[]'::jsonb check (jsonb_typeof(risk_flags)='array'),
  verification_status text not null default 'applicant'
    check (verification_status in ('applicant','under_review','active','restricted','suspended','terminated')),
  next_review_at timestamptz,
  last_reviewed_by uuid references auth.users(id),
  last_reviewed_at timestamptz,
  review_reason text not null default '',
  created_by uuid not null references auth.users(id),
  updated_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.supplier_service_areas (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  area_code text not null,
  area_name text not null,
  coverage_type text not null default 'delivery' check (coverage_type in ('delivery','pickup','both')),
  delivery_lead_time_days integer check (delivery_lead_time_days is null or delivery_lead_time_days between 0 and 365),
  capabilities text[] not null default '{}',
  status text not null default 'active' check (status in ('active','inactive')),
  created_by uuid not null references auth.users(id),
  updated_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(supplier_id,area_code)
);
create index if not exists supplier_service_areas_supplier_idx
  on public.supplier_service_areas(supplier_id,status,area_name);

create table if not exists public.supplier_kyc_documents (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  supplier_id text not null references public.suppliers(id) on delete restrict,
  document_type text not null,
  file_name text not null,
  mime_type text not null check (mime_type in ('application/pdf','image/jpeg','image/png','image/webp')),
  byte_size bigint not null check (byte_size between 1 and 10485760),
  sha256 text not null check (sha256 ~ '^[0-9a-f]{64}$'),
  storage_object_path text not null unique check (storage_object_path ~ '^supplier-kyc/[A-Za-z0-9_-]{1,128}/[^/]+$'),
  status text not null default 'pending' check (status in ('pending','verified','rejected','expired')),
  expiry_date date,
  review_reason text not null default '',
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  uploaded_by uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_kyc_documents_supplier_idx
  on public.supplier_kyc_documents(supplier_id,status,created_at desc);

create table if not exists public.supplier_kyc_events (
  id uuid primary key default gen_random_uuid(),
  document_id uuid not null references public.supplier_kyc_documents(id) on delete restrict,
  event_type text not null check (event_type in ('uploaded','verified','rejected','expired')),
  reason text not null default '',
  actor_id uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_kyc_events_document_idx
  on public.supplier_kyc_events(document_id,created_at desc);

create table if not exists public.supplier_agreements (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  agreement_code text not null,
  version text not null,
  status text not null default 'draft' check (status in ('draft','accepted','expired','superseded')),
  terms_snapshot jsonb not null default '{}'::jsonb,
  document_reference text not null default '',
  effective_from date,
  effective_to date,
  accepted_by uuid references auth.users(id),
  accepted_at timestamptz,
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  unique(supplier_id,agreement_code,version),
  check (effective_to is null or effective_from is null or effective_to>=effective_from)
);
create index if not exists supplier_agreements_supplier_idx
  on public.supplier_agreements(supplier_id,status,created_at desc);

create table if not exists public.supplier_integrations (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  provider_key text not null check (provider_key in ('manual','resellhat','custom_api')),
  endpoint_url text not null default '',
  auth_mode text not null default 'none' check (auth_mode in ('none','api_key','oauth2','signed_request')),
  secret_reference text not null default '',
  sync_enabled boolean not null default false,
  sync_interval_minutes integer not null default 60 check (sync_interval_minutes between 5 and 1440),
  status text not null default 'disabled' check (status in ('disabled','configured','error','paused')),
  last_sync_at timestamptz,
  last_error text not null default '',
  created_by uuid not null references auth.users(id),
  updated_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(supplier_id,provider_key)
);

create table if not exists public.supplier_payment_destinations (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  provider_key text not null check (provider_key in ('bank','bkash','nagad','rocket','cash')),
  beneficiary_name text not null default '',
  masked_identifier text not null default '',
  secret_reference text not null,
  status text not null default 'pending' check (status in ('pending','verified','disabled')),
  verified_by uuid references auth.users(id),
  verified_at timestamptz,
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_payment_destinations_supplier_idx
  on public.supplier_payment_destinations(supplier_id,status);

create table if not exists public.supplier_onboarding_events (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  event_type text not null,
  previous_status text not null default '',
  new_status text not null default '',
  reason text not null default '',
  actor_id uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_onboarding_events_supplier_idx
  on public.supplier_onboarding_events(supplier_id,created_at desc);

alter table public.supplier_business_profiles enable row level security;
alter table public.supplier_service_areas enable row level security;
alter table public.supplier_kyc_documents enable row level security;
alter table public.supplier_kyc_events enable row level security;
alter table public.supplier_agreements enable row level security;
alter table public.supplier_integrations enable row level security;
alter table public.supplier_payment_destinations enable row level security;
alter table public.supplier_onboarding_events enable row level security;
revoke all on public.supplier_business_profiles,public.supplier_service_areas,
  public.supplier_kyc_documents,public.supplier_kyc_events,public.supplier_agreements,
  public.supplier_integrations,public.supplier_payment_destinations,public.supplier_onboarding_events
from public,anon,authenticated;

create or replace function private.can_access_supplier_kyc_object(p_supplier_id text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
  select private.can_manage_products() and exists(select 1 from public.suppliers where id=p_supplier_id)
$$;
revoke all on function private.can_access_supplier_kyc_object(text) from public,anon;
grant execute on function private.can_access_supplier_kyc_object(text) to authenticated;

drop policy if exists supplier_kyc_objects_insert on storage.objects;
create policy supplier_kyc_objects_insert on storage.objects for insert to authenticated
with check (
  bucket_id='supplier-kyc-private'
  and (storage.foldername(name))[1]='supplier-kyc'
  and private.can_access_supplier_kyc_object((storage.foldername(name))[2])
);
drop policy if exists supplier_kyc_objects_select on storage.objects;
create policy supplier_kyc_objects_select on storage.objects for select to authenticated
using (
  bucket_id='supplier-kyc-private'
  and (storage.foldername(name))[1]='supplier-kyc'
  and private.can_access_supplier_kyc_object((storage.foldername(name))[2])
);
drop policy if exists supplier_kyc_objects_delete_orphan on storage.objects;
create policy supplier_kyc_objects_delete_orphan on storage.objects for delete to authenticated
using (
  bucket_id='supplier-kyc-private'
  and (storage.foldername(name))[1]='supplier-kyc'
  and private.can_access_supplier_kyc_object((storage.foldername(name))[2])
  and not exists(select 1 from public.supplier_kyc_documents d where d.storage_object_path=name)
);

create or replace function private.admin_get_supplier_onboarding(p_supplier_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then raise exception 'Supplier not found' using errcode='P0002'; end if;
  select jsonb_build_object(
    'supplier',to_jsonb(s),
    'onboarding',coalesce(to_jsonb(bp),jsonb_build_object('supplier_id',p_supplier_id,'verification_status','applicant')),
    'service_areas',coalesce((select jsonb_agg(to_jsonb(a) order by a.area_name) from public.supplier_service_areas a where a.supplier_id=p_supplier_id),'[]'::jsonb),
    'documents',coalesce((select jsonb_agg(to_jsonb(d) order by d.created_at desc) from public.supplier_kyc_documents d where d.supplier_id=p_supplier_id),'[]'::jsonb),
    'agreements',coalesce((select jsonb_agg(to_jsonb(g) order by g.created_at desc) from public.supplier_agreements g where g.supplier_id=p_supplier_id),'[]'::jsonb),
    'integrations',coalesce((select jsonb_agg(jsonb_build_object('id',i.id,'provider_key',i.provider_key,'endpoint_url',i.endpoint_url,
      'auth_mode',i.auth_mode,'sync_enabled',i.sync_enabled,'sync_interval_minutes',i.sync_interval_minutes,
      'status',i.status,'last_sync_at',i.last_sync_at,'last_error',i.last_error)
      order by i.provider_key) from public.supplier_integrations i where i.supplier_id=p_supplier_id),'[]'::jsonb),
    'onboarding_events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc)
      from public.supplier_onboarding_events e where e.supplier_id=p_supplier_id),'[]'::jsonb)
  ) into v_result
  from public.suppliers s
  left join public.supplier_business_profiles bp on bp.supplier_id=s.id
  where s.id=p_supplier_id;
  return v_result;
end;
$$;

create or replace function private.admin_save_supplier_business_profile(
  p_supplier_id text,p_legal_name text,p_registration_number text,p_tax_identifier text,
  p_contact_person text,p_email text,p_service_capabilities text[],
  p_delivery_lead_time_days integer,p_working_hours jsonb,p_risk_flags jsonb,p_next_review_at timestamptz
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then raise exception 'Supplier not found' using errcode='P0002'; end if;
  if length(coalesce(p_legal_name,''))>200 or length(coalesce(p_registration_number,''))>100
    or length(coalesce(p_tax_identifier,''))>100 or length(coalesce(p_contact_person,''))>160
    or length(coalesce(p_email,''))>254 or (p_delivery_lead_time_days is not null and p_delivery_lead_time_days not between 0 and 365)
    or jsonb_typeof(coalesce(p_working_hours,'{}'::jsonb))<>'object'
    or jsonb_typeof(coalesce(p_risk_flags,'[]'::jsonb))<>'array' then
    raise exception 'Invalid supplier onboarding profile' using errcode='22023';
  end if;
  insert into public.supplier_business_profiles(
    supplier_id,legal_name,business_registration_number,tax_identifier,contact_person,email,
    service_capabilities,delivery_lead_time_days,working_hours,risk_flags,next_review_at,created_by,updated_by
  ) values (
    p_supplier_id,left(btrim(coalesce(p_legal_name,'')),200),left(btrim(coalesce(p_registration_number,'')),100),
    left(btrim(coalesce(p_tax_identifier,'')),100),left(btrim(coalesce(p_contact_person,'')),160),
    left(btrim(coalesce(p_email,'')),254),coalesce(p_service_capabilities,'{}'),
    p_delivery_lead_time_days,coalesce(p_working_hours,'{}'::jsonb),coalesce(p_risk_flags,'[]'::jsonb),
    p_next_review_at,auth.uid(),auth.uid()
  ) on conflict(supplier_id) do update set legal_name=excluded.legal_name,
    business_registration_number=excluded.business_registration_number,tax_identifier=excluded.tax_identifier,
    contact_person=excluded.contact_person,email=excluded.email,service_capabilities=excluded.service_capabilities,
    delivery_lead_time_days=excluded.delivery_lead_time_days,working_hours=excluded.working_hours,
    risk_flags=excluded.risk_flags,next_review_at=excluded.next_review_at,
    updated_by=auth.uid(),updated_at=now();
  insert into public.supplier_onboarding_events(supplier_id,event_type,reason,actor_id)
  values(p_supplier_id,'profile_updated','Supplier business profile updated',auth.uid());
end;
$$;

create or replace function private.admin_save_supplier_service_area(
  p_area_id uuid,p_supplier_id text,p_area_code text,p_area_name text,
  p_coverage_type text,p_lead_time_days integer,p_capabilities text[],p_status text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_id uuid:=coalesce(p_area_id,gen_random_uuid());
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then raise exception 'Supplier not found' using errcode='P0002'; end if;
  if nullif(btrim(p_area_code),'') is null or nullif(btrim(p_area_name),'') is null
    or p_coverage_type not in ('delivery','pickup','both') or p_status not in ('active','inactive')
    or (p_lead_time_days is not null and p_lead_time_days not between 0 and 365) then
    raise exception 'Invalid supplier service area' using errcode='22023';
  end if;
  if p_area_id is null then
    insert into public.supplier_service_areas(id,supplier_id,area_code,area_name,coverage_type,delivery_lead_time_days,capabilities,status,created_by,updated_by)
    values(v_id,p_supplier_id,upper(btrim(p_area_code)),btrim(p_area_name),p_coverage_type,p_lead_time_days,
      coalesce(p_capabilities,'{}'),p_status,auth.uid(),auth.uid());
  else
    update public.supplier_service_areas set area_code=upper(btrim(p_area_code)),area_name=btrim(p_area_name),
      coverage_type=p_coverage_type,delivery_lead_time_days=p_lead_time_days,
      capabilities=coalesce(p_capabilities,'{}'),status=p_status,updated_by=auth.uid(),updated_at=now()
    where id=p_area_id and supplier_id=p_supplier_id;
    if not found then raise exception 'Supplier service area not found' using errcode='P0002'; end if;
  end if;
  return v_id;
end;
$$;

create or replace function private.admin_register_supplier_kyc_document(
  p_request_id uuid,p_supplier_id text,p_document_type text,p_file_name text,
  p_mime_type text,p_byte_size bigint,p_sha256 text,p_storage_object_path text,p_expiry_date date
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_existing public.supplier_kyc_documents%rowtype;
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if p_request_id is null or not exists(select 1 from public.suppliers where id=p_supplier_id)
    or nullif(btrim(p_document_type),'') is null or length(p_document_type)>80
    or nullif(btrim(p_file_name),'') is null or length(p_file_name)>240
    or p_mime_type not in ('application/pdf','image/jpeg','image/png','image/webp')
    or p_byte_size not between 1 and 10485760 or coalesce(p_sha256,'') !~ '^[0-9a-f]{64}$'
    or p_storage_object_path !~ ('^supplier-kyc/'||p_supplier_id||'/[^/]+$') then
    raise exception 'Supplier KYC document metadata is invalid' using errcode='22023';
  end if;
  if not exists(select 1 from storage.objects where bucket_id='supplier-kyc-private' and name=p_storage_object_path) then
    raise exception 'Private KYC object not found' using errcode='P0002';
  end if;
  select * into v_existing from public.supplier_kyc_documents where request_id=p_request_id;
  if found then
    if v_existing.supplier_id<>p_supplier_id or v_existing.storage_object_path<>p_storage_object_path
      or v_existing.sha256<>p_sha256 then raise exception 'KYC request ID reused with different payload' using errcode='23505'; end if;
    return v_existing.id;
  end if;
  insert into public.supplier_kyc_documents(
    id,request_id,supplier_id,document_type,file_name,mime_type,byte_size,sha256,storage_object_path,expiry_date,uploaded_by
  ) values(v_id,p_request_id,p_supplier_id,left(p_document_type,80),left(p_file_name,240),
    p_mime_type,p_byte_size,p_sha256,p_storage_object_path,p_expiry_date,auth.uid());
  insert into public.supplier_kyc_events(document_id,event_type,actor_id)
  values(v_id,'uploaded',auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_review_supplier_kyc_document(
  p_document_id uuid,p_decision text,p_reason text
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_doc public.supplier_kyc_documents%rowtype;
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if p_decision not in ('verified','rejected','expired') or length(btrim(coalesce(p_reason,'')))<4 then
    raise exception 'KYC review decision and reason are required' using errcode='22023';
  end if;
  select * into v_doc from public.supplier_kyc_documents where id=p_document_id and status='pending' for update;
  if not found then raise exception 'Pending KYC document not found' using errcode='P0002'; end if;
  if v_doc.uploaded_by=auth.uid() then raise exception 'Uploader cannot review their own KYC document' using errcode='42501'; end if;
  update public.supplier_kyc_documents set status=p_decision,review_reason=left(p_reason,2000),
    reviewed_by=auth.uid(),reviewed_at=now() where id=p_document_id;
  insert into public.supplier_kyc_events(document_id,event_type,reason,actor_id)
  values(p_document_id,p_decision,left(p_reason,2000),auth.uid());
end;
$$;

create or replace function private.admin_create_supplier_agreement(
  p_supplier_id text,p_agreement_code text,p_version text,p_terms_snapshot jsonb,
  p_document_reference text,p_effective_from date,p_effective_to date
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_id uuid:=gen_random_uuid();
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id)
    or nullif(btrim(p_agreement_code),'') is null or nullif(btrim(p_version),'') is null
    or jsonb_typeof(coalesce(p_terms_snapshot,'{}'::jsonb))<>'object'
    or (p_effective_to is not null and p_effective_from is not null and p_effective_to<p_effective_from) then
    raise exception 'Invalid supplier agreement' using errcode='22023';
  end if;
  insert into public.supplier_agreements(id,supplier_id,agreement_code,version,terms_snapshot,
    document_reference,effective_from,effective_to,created_by)
  values(v_id,p_supplier_id,left(btrim(p_agreement_code),80),left(btrim(p_version),40),
    coalesce(p_terms_snapshot,'{}'::jsonb),left(coalesce(p_document_reference,''),300),
    p_effective_from,p_effective_to,auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_accept_supplier_agreement(p_agreement_id uuid,p_reason text)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_agreement public.supplier_agreements%rowtype;
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Agreement acceptance evidence is required' using errcode='22023'; end if;
  select * into v_agreement from public.supplier_agreements where id=p_agreement_id and status='draft' for update;
  if not found then raise exception 'Draft supplier agreement not found' using errcode='P0002'; end if;
  update public.supplier_agreements set status='accepted',accepted_by=auth.uid(),accepted_at=now()
    where id=p_agreement_id;
  insert into public.supplier_onboarding_events(supplier_id,event_type,reason,actor_id)
  values(v_agreement.supplier_id,'agreement_accepted',left(p_reason,2000),auth.uid());
end;
$$;

create or replace function private.admin_set_supplier_lifecycle_status(
  p_supplier_id text,p_new_status text,p_reason text,p_next_review_at timestamptz default null
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_profile public.supplier_business_profiles%rowtype; v_has_doc boolean; v_has_agreement boolean;
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if p_new_status not in ('applicant','under_review','active','restricted','suspended','terminated')
    or length(btrim(coalesce(p_reason,'')))<10 then raise exception 'Supplier status and review reason are required' using errcode='22023'; end if;
  insert into public.supplier_business_profiles(supplier_id,created_by,updated_by)
  values(p_supplier_id,auth.uid(),auth.uid()) on conflict(supplier_id) do nothing;
  select * into v_profile from public.supplier_business_profiles where supplier_id=p_supplier_id for update;
  if not found then raise exception 'Supplier profile not found' using errcode='P0002'; end if;
  if v_profile.verification_status='terminated' and p_new_status<>'terminated' then
    raise exception 'Terminated supplier cannot be reactivated through lifecycle update' using errcode='55000';
  end if;
  if p_new_status='active' then
    select exists(select 1 from public.supplier_kyc_documents where supplier_id=p_supplier_id and status='verified') into v_has_doc;
    select exists(select 1 from public.supplier_agreements where supplier_id=p_supplier_id and status='accepted'
      and (effective_from is null or effective_from<=current_date)
      and (effective_to is null or effective_to>=current_date)) into v_has_agreement;
    if not v_has_doc or not v_has_agreement then
      raise exception 'At least one verified KYC document and one effective accepted agreement are required for activation' using errcode='55000';
    end if;
  end if;
  update public.supplier_business_profiles set verification_status=p_new_status,
    last_reviewed_by=auth.uid(),last_reviewed_at=now(),review_reason=left(p_reason,2000),
    next_review_at=p_next_review_at,updated_by=auth.uid(),updated_at=now()
  where supplier_id=p_supplier_id;
  insert into public.supplier_onboarding_events(supplier_id,event_type,previous_status,new_status,reason,actor_id)
  values(p_supplier_id,'lifecycle_status_changed',v_profile.verification_status,p_new_status,left(p_reason,2000),auth.uid());
end;
$$;

create or replace function private.admin_save_supplier_integration(
  p_supplier_id text,p_provider_key text,p_endpoint_url text,p_auth_mode text,
  p_secret_reference text,p_sync_enabled boolean,p_sync_interval_minutes integer
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_endpoint text:=btrim(coalesce(p_endpoint_url,''));
  v_secret text:=btrim(coalesce(p_secret_reference,''));
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id)
    or p_provider_key not in ('manual','resellhat','custom_api')
    or p_auth_mode not in ('none','api_key','oauth2','signed_request')
    or (v_endpoint<>'' and v_endpoint !~ '^https://[^[:space:]]+$')
    or (p_auth_mode<>'none' and v_secret !~ '^(vault|secret)://[A-Za-z0-9/_-]{3,200}$')
    or (p_auth_mode='none' and v_secret<>'')
    or p_sync_interval_minutes not between 5 and 1440 then
    raise exception 'Invalid supplier integration configuration; raw credentials are not accepted' using errcode='22023';
  end if;
  insert into public.supplier_integrations(supplier_id,provider_key,endpoint_url,auth_mode,secret_reference,
    sync_enabled,sync_interval_minutes,status,created_by,updated_by)
  values(p_supplier_id,p_provider_key,v_endpoint,p_auth_mode,v_secret,coalesce(p_sync_enabled,false),
    p_sync_interval_minutes,case when p_auth_mode='none' then 'configured' else 'disabled' end,auth.uid(),auth.uid())
  on conflict(supplier_id,provider_key) do update set endpoint_url=excluded.endpoint_url,
    auth_mode=excluded.auth_mode,secret_reference=excluded.secret_reference,
    sync_enabled=excluded.sync_enabled,sync_interval_minutes=excluded.sync_interval_minutes,
    status=case when excluded.auth_mode='none' then 'configured' else 'disabled' end,
    updated_by=auth.uid(),updated_at=now()
  returning id into v_id;
  return v_id;
end;
$$;

create or replace function private.admin_save_supplier_payment_destination(
  p_supplier_id text,p_provider_key text,p_beneficiary_name text,
  p_masked_identifier text,p_secret_reference text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_secret text:=btrim(coalesce(p_secret_reference,''));
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id)
    or p_provider_key not in ('bank','bkash','nagad','rocket','cash')
    or length(coalesce(p_beneficiary_name,''))>160 or length(coalesce(p_masked_identifier,''))>80
    or v_secret !~ '^(vault|secret)://[A-Za-z0-9/_-]{3,200}$' then
    raise exception 'Invalid supplier payment destination; full account numbers or raw credentials are not accepted' using errcode='22023';
  end if;
  insert into public.supplier_payment_destinations(
    supplier_id,provider_key,beneficiary_name,masked_identifier,secret_reference,created_by
  ) values(p_supplier_id,p_provider_key,left(btrim(p_beneficiary_name),160),
    left(btrim(p_masked_identifier),80),v_secret,auth.uid())
  returning id into v_id;
  return v_id;
end;
$$;

create or replace function private.admin_get_supplier_payment_destinations(p_supplier_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  return coalesce((select jsonb_agg(jsonb_build_object(
    'id',d.id,'supplier_id',d.supplier_id,'provider_key',d.provider_key,
    'beneficiary_name',d.beneficiary_name,'masked_identifier',d.masked_identifier,
    'status',d.status,'verified_at',d.verified_at
  ) order by d.created_at desc) from public.supplier_payment_destinations d where d.supplier_id=p_supplier_id),'[]'::jsonb);
end;
$$;

revoke all on function private.admin_get_supplier_onboarding(text),
  private.admin_save_supplier_business_profile(text,text,text,text,text,text,text[],integer,jsonb,jsonb,timestamptz),
  private.admin_save_supplier_service_area(uuid,text,text,text,text,integer,text[],text),
  private.admin_register_supplier_kyc_document(uuid,text,text,text,text,bigint,text,text,date),
  private.admin_review_supplier_kyc_document(uuid,text,text),
  private.admin_create_supplier_agreement(text,text,text,jsonb,text,date,date),
  private.admin_accept_supplier_agreement(uuid,text),
  private.admin_set_supplier_lifecycle_status(text,text,text,timestamptz),
  private.admin_save_supplier_integration(text,text,text,text,text,boolean,integer),
  private.admin_save_supplier_payment_destination(text,text,text,text,text),
  private.admin_get_supplier_payment_destinations(text)
from public,anon,authenticated;
grant execute on function private.admin_get_supplier_onboarding(text),
  private.admin_save_supplier_business_profile(text,text,text,text,text,text,text[],integer,jsonb,jsonb,timestamptz),
  private.admin_save_supplier_service_area(uuid,text,text,text,text,integer,text[],text),
  private.admin_register_supplier_kyc_document(uuid,text,text,text,text,bigint,text,text,date),
  private.admin_review_supplier_kyc_document(uuid,text,text),
  private.admin_create_supplier_agreement(text,text,text,jsonb,text,date,date),
  private.admin_accept_supplier_agreement(uuid,text),
  private.admin_set_supplier_lifecycle_status(text,text,text,timestamptz),
  private.admin_save_supplier_integration(text,text,text,text,text,boolean,integer)
to authenticated;
grant execute on function private.admin_save_supplier_payment_destination(text,text,text,text,text),
  private.admin_get_supplier_payment_destinations(text) to authenticated;

create or replace function public.admin_get_supplier_onboarding(p_supplier_id text)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_supplier_onboarding($1) $$;
create or replace function public.admin_save_supplier_business_profile(
 p_supplier_id text,p_legal_name text,p_registration_number text,p_tax_identifier text,p_contact_person text,
 p_email text,p_service_capabilities text[],p_delivery_lead_time_days integer,p_working_hours jsonb,
 p_risk_flags jsonb,p_next_review_at timestamptz
) returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_save_supplier_business_profile($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11) $$;
create or replace function public.admin_save_supplier_service_area(
 p_area_id uuid,p_supplier_id text,p_area_code text,p_area_name text,p_coverage_type text,
 p_lead_time_days integer,p_capabilities text[],p_status text
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_save_supplier_service_area($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_register_supplier_kyc_document(
 p_request_id uuid,p_supplier_id text,p_document_type text,p_file_name text,p_mime_type text,
 p_byte_size bigint,p_sha256 text,p_storage_object_path text,p_expiry_date date
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_register_supplier_kyc_document($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;
create or replace function public.admin_review_supplier_kyc_document(p_document_id uuid,p_decision text,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_supplier_kyc_document($1,$2,$3) $$;
create or replace function public.admin_create_supplier_agreement(
 p_supplier_id text,p_agreement_code text,p_version text,p_terms_snapshot jsonb,
 p_document_reference text,p_effective_from date,p_effective_to date
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_supplier_agreement($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_accept_supplier_agreement(p_agreement_id uuid,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_accept_supplier_agreement($1,$2) $$;
create or replace function public.admin_set_supplier_lifecycle_status(
 p_supplier_id text,p_new_status text,p_reason text,p_next_review_at timestamptz default null
) returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_set_supplier_lifecycle_status($1,$2,$3,$4) $$;
create or replace function public.admin_save_supplier_integration(
 p_supplier_id text,p_provider_key text,p_endpoint_url text,p_auth_mode text,
 p_secret_reference text,p_sync_enabled boolean,p_sync_interval_minutes integer
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_save_supplier_integration($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_save_supplier_payment_destination(
 p_supplier_id text,p_provider_key text,p_beneficiary_name text,p_masked_identifier text,p_secret_reference text
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_save_supplier_payment_destination($1,$2,$3,$4,$5) $$;
create or replace function public.admin_get_supplier_payment_destinations(p_supplier_id text)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_supplier_payment_destinations($1) $$;

revoke all on function public.admin_get_supplier_onboarding(text),
  public.admin_save_supplier_business_profile(text,text,text,text,text,text,text[],integer,jsonb,jsonb,timestamptz),
  public.admin_save_supplier_service_area(uuid,text,text,text,text,integer,text[],text),
  public.admin_register_supplier_kyc_document(uuid,text,text,text,text,bigint,text,text,date),
  public.admin_review_supplier_kyc_document(uuid,text,text),
  public.admin_create_supplier_agreement(text,text,text,jsonb,text,date,date),
  public.admin_accept_supplier_agreement(uuid,text),
  public.admin_set_supplier_lifecycle_status(text,text,text,timestamptz),
  public.admin_save_supplier_integration(text,text,text,text,text,boolean,integer),
  public.admin_save_supplier_payment_destination(text,text,text,text,text),
  public.admin_get_supplier_payment_destinations(text)
from public,anon;
grant execute on function public.admin_get_supplier_onboarding(text),
  public.admin_save_supplier_business_profile(text,text,text,text,text,text,text[],integer,jsonb,jsonb,timestamptz),
  public.admin_save_supplier_service_area(uuid,text,text,text,text,integer,text[],text),
  public.admin_register_supplier_kyc_document(uuid,text,text,text,text,bigint,text,text,date),
  public.admin_review_supplier_kyc_document(uuid,text,text),
  public.admin_create_supplier_agreement(text,text,text,jsonb,text,date,date),
  public.admin_accept_supplier_agreement(uuid,text),
  public.admin_set_supplier_lifecycle_status(text,text,text,timestamptz),
  public.admin_save_supplier_integration(text,text,text,text,text,boolean,integer),
  public.admin_save_supplier_payment_destination(text,text,text,text,text),
  public.admin_get_supplier_payment_destinations(text)
to authenticated;
