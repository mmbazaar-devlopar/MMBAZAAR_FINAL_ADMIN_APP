-- Own Business courier directory and explicitly configured service coverage.
-- Rates, COD fees and SLA are stored as operator-entered values; no defaults are inferred.
create table if not exists own_business.couriers (
  id uuid primary key default gen_random_uuid(),
  courier_code text not null unique check (courier_code=upper(btrim(courier_code)) and courier_code ~ '^[A-Z0-9][A-Z0-9_-]{1,29}$'),
  name text not null check (length(btrim(name)) between 2 and 120),
  contact_name text not null default '' check (length(contact_name)<=120),
  contact_phone text not null check (length(btrim(contact_phone)) between 7 and 24 and contact_phone ~ '^[0-9+() .-]+$'),
  contact_email text not null default '' check (length(contact_email)<=254),
  website_url text not null default '' check (length(website_url)<=500),
  operational_notes text not null default '' check (length(operational_notes)<=2000),
  status text not null default 'active' check (status in ('active','archived')),
  version bigint not null default 1 check (version>0),
  created_by uuid not null references auth.users(id) on delete restrict,
  updated_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists own_couriers_status_name_idx
  on own_business.couriers(status,lower(name),id);
alter table own_business.couriers enable row level security;
revoke all on own_business.couriers from public,anon,authenticated;

create table if not exists own_business.courier_service_coverage (
  id uuid primary key default gen_random_uuid(),
  courier_id uuid not null references own_business.couriers(id) on delete restrict,
  district text not null check (length(btrim(district)) between 2 and 100),
  area text not null default '' check (length(area)<=120),
  postal_code text not null default '' check (length(postal_code)<=20),
  delivery_fee numeric(12,2) not null check (delivery_fee>=0),
  remote_area_surcharge numeric(12,2) not null check (remote_area_surcharge>=0),
  cod_fixed_fee numeric(12,2) not null check (cod_fixed_fee>=0),
  cod_percentage numeric(7,4) not null check (cod_percentage between 0 and 100),
  minimum_sla_days integer not null check (minimum_sla_days between 0 and 365),
  maximum_sla_days integer not null check (maximum_sla_days between minimum_sla_days and 365),
  currency_code text not null default 'BDT' check (currency_code ~ '^[A-Z]{3}$'),
  status text not null default 'active' check (status in ('active','archived')),
  version bigint not null default 1 check (version>0),
  created_by uuid not null references auth.users(id) on delete restrict,
  updated_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create unique index if not exists own_courier_coverage_identity_uidx
  on own_business.courier_service_coverage(courier_id,lower(district),lower(area),postal_code);
create index if not exists own_courier_coverage_lookup_idx
  on own_business.courier_service_coverage(courier_id,status,lower(district),lower(area));
alter table own_business.courier_service_coverage enable row level security;
revoke all on own_business.courier_service_coverage from public,anon,authenticated;

create table if not exists private.own_courier_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  courier_id uuid not null references own_business.couriers(id) on delete restrict,
  coverage_id uuid references own_business.courier_service_coverage(id) on delete restrict,
  event_type text not null check(event_type in ('courier_created','courier_updated','courier_archived','courier_reactivated','coverage_created','coverage_updated','coverage_archived','coverage_reactivated')),
  previous_snapshot jsonb,
  next_snapshot jsonb not null check(jsonb_typeof(next_snapshot)='object'),
  reason text not null check(length(btrim(reason)) between 3 and 500),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists own_courier_events_history_idx
  on private.own_courier_events(courier_id,created_at desc,id desc);
alter table private.own_courier_events enable row level security;
revoke all on private.own_courier_events from public,anon,authenticated;

create or replace function private.prevent_own_courier_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own courier events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_courier_event_mutation() from public,anon,authenticated;
drop trigger if exists own_courier_events_immutable on private.own_courier_events;
create trigger own_courier_events_immutable before update or delete
on private.own_courier_events for each row execute function private.prevent_own_courier_event_mutation();

create or replace function private.own_courier_snapshot(p_row own_business.couriers)
returns jsonb language sql immutable set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select jsonb_build_object(
 'id',(p_row).id,'courier_code',(p_row).courier_code,'name',(p_row).name,
 'contact_name',(p_row).contact_name,'contact_phone',(p_row).contact_phone,
 'contact_email',(p_row).contact_email,'website_url',(p_row).website_url,
 'operational_notes',(p_row).operational_notes,'status',(p_row).status,
 'version',(p_row).version,'created_at',(p_row).created_at,'updated_at',(p_row).updated_at
) $$;
revoke all on function private.own_courier_snapshot(own_business.couriers) from public,anon,authenticated;

create or replace function private.own_courier_coverage_snapshot(p_row own_business.courier_service_coverage)
returns jsonb language sql immutable set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select jsonb_build_object(
 'id',(p_row).id,'courier_id',(p_row).courier_id,'district',(p_row).district,
 'area',(p_row).area,'postal_code',(p_row).postal_code,'delivery_fee',(p_row).delivery_fee,
 'remote_area_surcharge',(p_row).remote_area_surcharge,'cod_fixed_fee',(p_row).cod_fixed_fee,
 'cod_percentage',(p_row).cod_percentage,'minimum_sla_days',(p_row).minimum_sla_days,
 'maximum_sla_days',(p_row).maximum_sla_days,'currency_code',(p_row).currency_code,
 'status',(p_row).status,'version',(p_row).version,'created_at',(p_row).created_at,
 'updated_at',(p_row).updated_at
) $$;
revoke all on function private.own_courier_coverage_snapshot(own_business.courier_service_coverage) from public,anon,authenticated;

create or replace function private.admin_list_own_couriers()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_orders() then
   raise exception 'Own courier management permission required' using errcode='42501';
 end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'courier',private.own_courier_snapshot(c),
   'coverage',coalesce((select jsonb_agg(private.own_courier_coverage_snapshot(s)
     order by case when s.status='active' then 0 else 1 end,lower(s.district),lower(s.area),s.id)
     from own_business.courier_service_coverage s where s.courier_id=c.id),'[]'::jsonb)
 ) order by case when c.status='active' then 0 else 1 end,lower(c.name),c.id),'[]'::jsonb)
 into v_rows from own_business.couriers c;
 return jsonb_build_object('couriers',v_rows,'total_count',jsonb_array_length(v_rows));
end $$;

create or replace function private.admin_save_own_courier(
 p_request_id uuid,p_courier_id uuid,p_expected_version bigint,p_courier_code text,
 p_name text,p_contact_name text,p_contact_phone text,p_contact_email text,
 p_website_url text,p_operational_notes text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_row own_business.couriers%rowtype; v_existing private.own_courier_events%rowtype;
 v_previous jsonb; v_next jsonb; v_fingerprint text; v_reason text:=btrim(coalesce(p_reason,''));
 v_code text:=upper(btrim(coalesce(p_courier_code,'')));
 v_name text:=btrim(coalesce(p_name,'')); v_phone text:=btrim(coalesce(p_contact_phone,''));
 v_email text:=lower(btrim(coalesce(p_contact_email,''))); v_url text:=btrim(coalesce(p_website_url,''));
begin
 if not private.can_manage_orders() then raise exception 'Own courier management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_expected_version is null or p_expected_version<0 or
   v_code !~ '^[A-Z0-9][A-Z0-9_-]{1,29}$' or length(v_name) not between 2 and 120 or
   length(v_phone) not between 7 and 24 or v_phone !~ '^[0-9+() .-]+$' or
   length(coalesce(p_contact_name,''))>120 or length(v_email)>254 or length(v_url)>500 or
   length(coalesce(p_operational_notes,''))>2000 or length(v_reason) not between 3 and 500 then
   raise exception 'Courier profile details are invalid' using errcode='22023';
 end if;
 if v_email<>'' and v_email !~ '^[^[:space:]@]+@[^[:space:]@]+\.[^[:space:]@]+$' then
   raise exception 'Courier contact email is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',coalesce(p_courier_id::text,'new'),p_expected_version::text,
   v_code,v_name,coalesce(p_contact_name,''),v_phone,v_email,v_url,coalesce(p_operational_notes,''),v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Courier request ID reused with different payload' using errcode='23505'; end if;
   return jsonb_build_object('courier',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
 end if;
 if p_courier_id is null then
   if p_expected_version<>0 then raise exception 'New courier version must be zero' using errcode='22023'; end if;
   insert into own_business.couriers(courier_code,name,contact_name,contact_phone,contact_email,website_url,operational_notes,created_by,updated_by)
   values(v_code,v_name,btrim(coalesce(p_contact_name,'')),v_phone,v_email,v_url,btrim(coalesce(p_operational_notes,'')),auth.uid(),auth.uid())
   returning * into v_row;
   v_next:=private.own_courier_snapshot(v_row);
   insert into private.own_courier_events(request_id,request_fingerprint,courier_id,event_type,next_snapshot,reason,actor_id)
   values(p_request_id,v_fingerprint,v_row.id,'courier_created',v_next,v_reason,auth.uid()) returning id into v_existing.id;
 else
   select * into v_row from own_business.couriers where id=p_courier_id for update;
   if not found then raise exception 'Own courier not found' using errcode='P0002'; end if;
   if v_row.status<>'active' then raise exception 'Archived courier cannot be edited; reactivate it first' using errcode='55000'; end if;
   if v_row.version<>p_expected_version then raise exception 'Courier changed elsewhere; reload before saving' using errcode='40001'; end if;
   v_previous:=private.own_courier_snapshot(v_row);
   update own_business.couriers set courier_code=v_code,name=v_name,contact_name=btrim(coalesce(p_contact_name,'')),
     contact_phone=v_phone,contact_email=v_email,website_url=v_url,operational_notes=btrim(coalesce(p_operational_notes,'')),
     version=version+1,updated_by=auth.uid(),updated_at=now()
   where id=p_courier_id returning * into v_row;
   v_next:=private.own_courier_snapshot(v_row);
   insert into private.own_courier_events(request_id,request_fingerprint,courier_id,event_type,previous_snapshot,next_snapshot,reason,actor_id)
   values(p_request_id,v_fingerprint,v_row.id,'courier_updated',v_previous,v_next,v_reason,auth.uid()) returning id into v_existing.id;
 end if;
 return jsonb_build_object('courier',v_next,'event_id',v_existing.id,'idempotent_replay',false);
end $$;

create or replace function private.admin_save_own_courier_coverage(
 p_request_id uuid,p_coverage_id uuid,p_courier_id uuid,p_expected_version bigint,
 p_district text,p_area text,p_postal_code text,p_delivery_fee numeric,
 p_remote_area_surcharge numeric,p_cod_fixed_fee numeric,p_cod_percentage numeric,
 p_minimum_sla_days integer,p_maximum_sla_days integer,p_currency_code text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_row own_business.courier_service_coverage%rowtype; v_existing private.own_courier_events%rowtype;
 v_previous jsonb; v_next jsonb; v_fingerprint text; v_reason text:=btrim(coalesce(p_reason,''));
 v_district text:=btrim(coalesce(p_district,'')); v_area text:=btrim(coalesce(p_area,''));
 v_postal text:=btrim(coalesce(p_postal_code,'')); v_currency text:=upper(btrim(coalesce(p_currency_code,'')));
begin
 if not private.can_manage_orders() then raise exception 'Own courier management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_courier_id is null or p_expected_version is null or p_expected_version<0 or
   length(v_district) not between 2 and 100 or length(v_area)>120 or length(v_postal)>20 or
   p_delivery_fee is null or p_delivery_fee<0 or p_remote_area_surcharge is null or p_remote_area_surcharge<0 or
   p_cod_fixed_fee is null or p_cod_fixed_fee<0 or p_cod_percentage is null or p_cod_percentage not between 0 and 100 or
   p_minimum_sla_days is null or p_maximum_sla_days is null or p_minimum_sla_days not between 0 and 365 or
   p_maximum_sla_days not between p_minimum_sla_days and 365 or v_currency !~ '^[A-Z]{3}$' or
   length(v_reason) not between 3 and 500 then
   raise exception 'Courier service coverage details are invalid' using errcode='22023';
 end if;
 perform 1 from own_business.couriers where id=p_courier_id and status='active' for update;
 if not found then raise exception 'An active Own courier is required' using errcode='55000'; end if;
 v_fingerprint:=md5(concat_ws('|',coalesce(p_coverage_id::text,'new'),p_courier_id::text,p_expected_version::text,
   v_district,v_area,v_postal,p_delivery_fee::text,p_remote_area_surcharge::text,p_cod_fixed_fee::text,
   p_cod_percentage::text,p_minimum_sla_days::text,p_maximum_sla_days::text,v_currency,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_coverage_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Coverage request ID reused with different payload' using errcode='23505'; end if;
   return jsonb_build_object('coverage',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
 end if;
 if p_coverage_id is null then
   if p_expected_version<>0 then raise exception 'New coverage version must be zero' using errcode='22023'; end if;
   insert into own_business.courier_service_coverage(courier_id,district,area,postal_code,delivery_fee,
     remote_area_surcharge,cod_fixed_fee,cod_percentage,minimum_sla_days,maximum_sla_days,currency_code,created_by,updated_by)
   values(p_courier_id,v_district,v_area,v_postal,p_delivery_fee,p_remote_area_surcharge,p_cod_fixed_fee,
     p_cod_percentage,p_minimum_sla_days,p_maximum_sla_days,v_currency,auth.uid(),auth.uid())
   returning * into v_row;
   v_next:=private.own_courier_coverage_snapshot(v_row);
   insert into private.own_courier_events(request_id,request_fingerprint,courier_id,coverage_id,event_type,next_snapshot,reason,actor_id)
   values(p_request_id,v_fingerprint,p_courier_id,v_row.id,'coverage_created',v_next,v_reason,auth.uid()) returning id into v_existing.id;
 else
   select * into v_row from own_business.courier_service_coverage where id=p_coverage_id and courier_id=p_courier_id for update;
   if not found then raise exception 'Courier coverage record not found' using errcode='P0002'; end if;
   if v_row.status<>'active' then raise exception 'Archived coverage cannot be edited; reactivate it first' using errcode='55000'; end if;
   if v_row.version<>p_expected_version then raise exception 'Coverage changed elsewhere; reload before saving' using errcode='40001'; end if;
   v_previous:=private.own_courier_coverage_snapshot(v_row);
   update own_business.courier_service_coverage set district=v_district,area=v_area,postal_code=v_postal,
     delivery_fee=p_delivery_fee,remote_area_surcharge=p_remote_area_surcharge,cod_fixed_fee=p_cod_fixed_fee,
     cod_percentage=p_cod_percentage,minimum_sla_days=p_minimum_sla_days,maximum_sla_days=p_maximum_sla_days,
     currency_code=v_currency,version=version+1,updated_by=auth.uid(),updated_at=now()
   where id=p_coverage_id returning * into v_row;
   v_next:=private.own_courier_coverage_snapshot(v_row);
   insert into private.own_courier_events(request_id,request_fingerprint,courier_id,coverage_id,event_type,previous_snapshot,next_snapshot,reason,actor_id)
   values(p_request_id,v_fingerprint,p_courier_id,v_row.id,'coverage_updated',v_previous,v_next,v_reason,auth.uid()) returning id into v_existing.id;
 end if;
 return jsonb_build_object('coverage',v_next,'event_id',v_existing.id,'idempotent_replay',false);
end $$;

create or replace function private.admin_transition_own_courier(
 p_request_id uuid,p_courier_id uuid,p_expected_version bigint,p_target_status text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.couriers%rowtype; v_existing private.own_courier_events%rowtype;
 v_previous jsonb; v_next jsonb; v_fingerprint text; v_reason text:=btrim(coalesce(p_reason,''));
begin
 if not private.can_manage_orders() then raise exception 'Own courier management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_courier_id is null or p_expected_version is null or p_expected_version<1 or
   p_target_status not in ('active','archived') or length(v_reason) not between 3 and 500 then
   raise exception 'Courier lifecycle request is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_courier_id::text,p_expected_version::text,p_target_status,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Courier request ID reused with different payload' using errcode='23505'; end if;
   return jsonb_build_object('courier',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
 end if;
 select * into v_row from own_business.couriers where id=p_courier_id for update;
 if not found then raise exception 'Own courier not found' using errcode='P0002'; end if;
 if v_row.version<>p_expected_version then raise exception 'Courier changed elsewhere; reload before saving' using errcode='40001'; end if;
 if v_row.status=p_target_status then raise exception 'Courier already has the requested status' using errcode='55000'; end if;
 v_previous:=private.own_courier_snapshot(v_row);
 update own_business.couriers set status=p_target_status,version=version+1,updated_by=auth.uid(),updated_at=now()
 where id=p_courier_id returning * into v_row;
 v_next:=private.own_courier_snapshot(v_row);
 insert into private.own_courier_events(request_id,request_fingerprint,courier_id,event_type,previous_snapshot,next_snapshot,reason,actor_id)
 values(p_request_id,v_fingerprint,v_row.id,case when p_target_status='archived' then 'courier_archived' else 'courier_reactivated' end,
 v_previous,v_next,v_reason,auth.uid()) returning id into v_existing.id;
 return jsonb_build_object('courier',v_next,'event_id',v_existing.id,'idempotent_replay',false);
end $$;

create or replace function private.admin_transition_own_courier_coverage(
 p_request_id uuid,p_coverage_id uuid,p_courier_id uuid,p_expected_version bigint,p_target_status text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.courier_service_coverage%rowtype; v_existing private.own_courier_events%rowtype;
 v_previous jsonb; v_next jsonb; v_fingerprint text; v_reason text:=btrim(coalesce(p_reason,''));
begin
 if not private.can_manage_orders() then raise exception 'Own courier management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_coverage_id is null or p_courier_id is null or p_expected_version is null or p_expected_version<1 or
   p_target_status not in ('active','archived') or length(v_reason) not between 3 and 500 then
   raise exception 'Coverage lifecycle request is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_coverage_id::text,p_courier_id::text,p_expected_version::text,p_target_status,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_coverage_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Coverage request ID reused with different payload' using errcode='23505'; end if;
   return jsonb_build_object('coverage',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
 end if;
 select * into v_row from own_business.courier_service_coverage where id=p_coverage_id and courier_id=p_courier_id for update;
 if not found then raise exception 'Courier coverage record not found' using errcode='P0002'; end if;
 if v_row.version<>p_expected_version then raise exception 'Coverage changed elsewhere; reload before saving' using errcode='40001'; end if;
 if v_row.status=p_target_status then raise exception 'Coverage already has the requested status' using errcode='55000'; end if;
 v_previous:=private.own_courier_coverage_snapshot(v_row);
 update own_business.courier_service_coverage set status=p_target_status,version=version+1,updated_by=auth.uid(),updated_at=now()
 where id=p_coverage_id returning * into v_row;
 v_next:=private.own_courier_coverage_snapshot(v_row);
 insert into private.own_courier_events(request_id,request_fingerprint,courier_id,coverage_id,event_type,previous_snapshot,next_snapshot,reason,actor_id)
 values(p_request_id,v_fingerprint,p_courier_id,v_row.id,
 case when p_target_status='archived' then 'coverage_archived' else 'coverage_reactivated' end,
 v_previous,v_next,v_reason,auth.uid()) returning id into v_existing.id;
 return jsonb_build_object('coverage',v_next,'event_id',v_existing.id,'idempotent_replay',false);
end $$;

revoke all on function private.admin_list_own_couriers(),
 private.admin_save_own_courier(uuid,uuid,bigint,text,text,text,text,text,text,text,text),
 private.admin_save_own_courier_coverage(uuid,uuid,uuid,bigint,text,text,text,numeric,numeric,numeric,numeric,integer,integer,text,text),
 private.admin_transition_own_courier(uuid,uuid,bigint,text,text),
 private.admin_transition_own_courier_coverage(uuid,uuid,uuid,bigint,text,text)
from public,anon,authenticated;
grant execute on function private.admin_list_own_couriers(),
 private.admin_save_own_courier(uuid,uuid,bigint,text,text,text,text,text,text,text,text),
 private.admin_save_own_courier_coverage(uuid,uuid,uuid,bigint,text,text,text,numeric,numeric,numeric,numeric,integer,integer,text,text),
 private.admin_transition_own_courier(uuid,uuid,bigint,text,text),
 private.admin_transition_own_courier_coverage(uuid,uuid,uuid,bigint,text,text) to authenticated;

create or replace function public.admin_list_own_couriers()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_couriers() $$;
create or replace function public.admin_save_own_courier(
 p_request_id uuid,p_courier_id uuid,p_expected_version bigint,p_courier_code text,p_name text,
 p_contact_name text,p_contact_phone text,p_contact_email text,p_website_url text,p_operational_notes text,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_courier($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11) $$;
create or replace function public.admin_save_own_courier_coverage(
 p_request_id uuid,p_coverage_id uuid,p_courier_id uuid,p_expected_version bigint,p_district text,p_area text,
 p_postal_code text,p_delivery_fee numeric,p_remote_area_surcharge numeric,p_cod_fixed_fee numeric,
 p_cod_percentage numeric,p_minimum_sla_days integer,p_maximum_sla_days integer,p_currency_code text,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_courier_coverage($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15) $$;
create or replace function public.admin_transition_own_courier(
 p_request_id uuid,p_courier_id uuid,p_expected_version bigint,p_target_status text,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_courier($1,$2,$3,$4,$5) $$;
create or replace function public.admin_transition_own_courier_coverage(
 p_request_id uuid,p_coverage_id uuid,p_courier_id uuid,p_expected_version bigint,p_target_status text,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_courier_coverage($1,$2,$3,$4,$5,$6) $$;
revoke all on function public.admin_list_own_couriers(),
 public.admin_save_own_courier(uuid,uuid,bigint,text,text,text,text,text,text,text,text),
 public.admin_save_own_courier_coverage(uuid,uuid,uuid,bigint,text,text,text,numeric,numeric,numeric,numeric,integer,integer,text,text),
 public.admin_transition_own_courier(uuid,uuid,bigint,text,text),
 public.admin_transition_own_courier_coverage(uuid,uuid,uuid,bigint,text,text) from public,anon;
grant execute on function public.admin_list_own_couriers(),
 public.admin_save_own_courier(uuid,uuid,bigint,text,text,text,text,text,text,text,text),
 public.admin_save_own_courier_coverage(uuid,uuid,uuid,bigint,text,text,text,numeric,numeric,numeric,numeric,integer,integer,text,text),
 public.admin_transition_own_courier(uuid,uuid,bigint,text,text),
 public.admin_transition_own_courier_coverage(uuid,uuid,uuid,bigint,text,text) to authenticated;

comment on table own_business.couriers is
'Own Business-owned courier provider directory. It is not shared with Supplier or Reseller applications.';
comment on table own_business.courier_service_coverage is
'Explicit per-courier delivery coverage, fee, COD fee and SLA configuration. No rate or delivery promise is inferred.';
comment on table private.own_courier_events is
'Append-only Own courier and coverage change evidence with request idempotency and before/after snapshots.';
