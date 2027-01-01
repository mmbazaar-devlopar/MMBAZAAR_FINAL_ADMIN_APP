-- Own Business warehouse directory. This is the authoritative Own-owned address source.
-- No default warehouse is created or inferred; each downstream transaction must select one explicitly.
create table if not exists own_business.warehouses (
  id uuid primary key default gen_random_uuid(),
  warehouse_code text not null check (warehouse_code = upper(btrim(warehouse_code)) and warehouse_code ~ '^[A-Z0-9][A-Z0-9_-]{1,29}$'),
  name text not null check (length(btrim(name)) between 2 and 120),
  address_line1 text not null check (length(btrim(address_line1)) between 3 and 180),
  address_line2 text not null default '' check (length(address_line2) <= 180),
  area text not null default '' check (length(area) <= 120),
  city text not null check (length(btrim(city)) between 2 and 100),
  district text not null check (length(btrim(district)) between 2 and 100),
  postal_code text not null default '' check (length(postal_code) <= 20),
  country_code text not null default 'BD' check (country_code ~ '^[A-Z]{2}$'),
  contact_name text not null default '' check (length(contact_name) <= 120),
  contact_phone text not null default '' check (contact_phone = '' or (length(contact_phone) between 7 and 24 and contact_phone ~ '^[0-9+() .-]+$')),
  status text not null default 'active' check (status in ('active','archived')),
  version bigint not null default 1 check (version > 0),
  created_by uuid not null references auth.users(id) on delete restrict,
  updated_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (warehouse_code)
);
create unique index if not exists own_warehouses_name_active_uidx
  on own_business.warehouses (lower(name)) where status = 'active';
create index if not exists own_warehouses_status_updated_idx
  on own_business.warehouses (status, updated_at desc, id desc);
alter table own_business.warehouses enable row level security;
revoke all on own_business.warehouses from public, anon, authenticated;

create table if not exists private.own_warehouse_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  warehouse_id uuid not null references own_business.warehouses(id) on delete restrict,
  event_type text not null check (event_type in ('created','updated','archived','reactivated')),
  previous_snapshot jsonb,
  next_snapshot jsonb not null check (jsonb_typeof(next_snapshot)='object'),
  reason text not null check (length(btrim(reason)) between 3 and 500),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists own_warehouse_events_warehouse_created_idx
  on private.own_warehouse_events (warehouse_id, created_at desc, id desc);
alter table private.own_warehouse_events enable row level security;
revoke all on private.own_warehouse_events from public, anon, authenticated;

create or replace function private.prevent_own_warehouse_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own warehouse events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_warehouse_event_mutation() from public,anon,authenticated;
drop trigger if exists own_warehouse_events_immutable on private.own_warehouse_events;
create trigger own_warehouse_events_immutable before update or delete
on private.own_warehouse_events for each row execute function private.prevent_own_warehouse_event_mutation();

create or replace function private.own_warehouse_snapshot(p_row own_business.warehouses)
returns jsonb language sql immutable
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
  select jsonb_build_object(
    'id',(p_row).id,'warehouse_code',(p_row).warehouse_code,'name',(p_row).name,
    'address_line1',(p_row).address_line1,'address_line2',(p_row).address_line2,
    'area',(p_row).area,'city',(p_row).city,'district',(p_row).district,
    'postal_code',(p_row).postal_code,'country_code',(p_row).country_code,
    'contact_name',(p_row).contact_name,'contact_phone',(p_row).contact_phone,
    'status',(p_row).status,'version',(p_row).version,
    'created_by',(p_row).created_by,'updated_by',(p_row).updated_by,
    'created_at',(p_row).created_at,'updated_at',(p_row).updated_at
  )
$$;
revoke all on function private.own_warehouse_snapshot(own_business.warehouses) from public,anon,authenticated;

create or replace function private.admin_list_own_warehouses()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb; v_total integer;
begin
  if not private.can_manage_products() then
    raise exception 'Own warehouse management permission required' using errcode='42501';
  end if;
  select count(*)::integer into v_total from own_business.warehouses;
  select coalesce(jsonb_agg(private.own_warehouse_snapshot(w)
    order by case when w.status='active' then 0 else 1 end, lower(w.name), w.id),'[]'::jsonb)
  into v_rows
  from (select * from own_business.warehouses
    order by case when status='active' then 0 else 1 end, lower(name), id limit 500) w;
  return jsonb_build_object('warehouses',v_rows,'total_count',v_total,'truncated',v_total>500);
end $$;

create or replace function private.admin_save_own_warehouse(
  p_request_id uuid,
  p_warehouse_id uuid,
  p_expected_version bigint,
  p_warehouse_code text,
  p_name text,
  p_address_line1 text,
  p_address_line2 text,
  p_area text,
  p_city text,
  p_district text,
  p_postal_code text,
  p_country_code text,
  p_contact_name text,
  p_contact_phone text,
  p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_row own_business.warehouses%rowtype;
  v_existing private.own_warehouse_events%rowtype;
  v_previous jsonb;
  v_next jsonb;
  v_fingerprint text;
  v_event_id uuid;
  v_code text:=upper(btrim(coalesce(p_warehouse_code,'')));
  v_name text:=btrim(coalesce(p_name,''));
  v_line1 text:=btrim(coalesce(p_address_line1,''));
  v_line2 text:=btrim(coalesce(p_address_line2,''));
  v_area text:=btrim(coalesce(p_area,''));
  v_city text:=btrim(coalesce(p_city,''));
  v_district text:=btrim(coalesce(p_district,''));
  v_postal text:=btrim(coalesce(p_postal_code,''));
  v_country text:=upper(btrim(coalesce(p_country_code,'')));
  v_contact text:=btrim(coalesce(p_contact_name,''));
  v_phone text:=btrim(coalesce(p_contact_phone,''));
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_products() then
    raise exception 'Own warehouse management permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_expected_version is null or p_expected_version<0 then
    raise exception 'Warehouse request is invalid' using errcode='22023';
  end if;
  if v_code !~ '^[A-Z0-9][A-Z0-9_-]{1,29}$' or length(v_name) not between 2 and 120 or
     length(v_line1) not between 3 and 180 or length(v_line2)>180 or length(v_area)>120 or
     length(v_city) not between 2 and 100 or length(v_district) not between 2 and 100 or
     length(v_postal)>20 or v_country !~ '^[A-Z]{2}$' or length(v_contact)>120 or
     (v_phone<>'' and (length(v_phone) not between 7 and 24 or v_phone !~ '^[0-9+() .-]+$')) or
     length(v_reason) not between 3 and 500 then
    raise exception 'Warehouse fields are outside allowed limits' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',coalesce(p_warehouse_id::text,'new'),p_expected_version::text,
    v_code,v_name,v_line1,v_line2,v_area,v_city,v_district,v_postal,v_country,
    v_contact,v_phone,v_reason,auth.uid()::text));
  perform pg_advisory_xact_lock(hashtextextended('own:warehouse_request:'||p_request_id::text,0));
  select * into v_existing from private.own_warehouse_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Warehouse request ID reused with different payload' using errcode='23505';
    end if;
    return jsonb_build_object('warehouse',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
  end if;

  if p_warehouse_id is null then
    if p_expected_version<>0 then raise exception 'New warehouse version must be zero' using errcode='22023'; end if;
    insert into own_business.warehouses(
      warehouse_code,name,address_line1,address_line2,area,city,district,postal_code,country_code,
      contact_name,contact_phone,created_by,updated_by
    ) values(v_code,v_name,v_line1,v_line2,v_area,v_city,v_district,v_postal,v_country,
      v_contact,v_phone,auth.uid(),auth.uid()) returning * into v_row;
    v_next:=private.own_warehouse_snapshot(v_row);
    insert into private.own_warehouse_events(
      request_id,request_fingerprint,warehouse_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
    ) values(p_request_id,v_fingerprint,v_row.id,'created',null,v_next,v_reason,auth.uid())
    returning id into v_event_id;
  else
    select * into v_row from own_business.warehouses where id=p_warehouse_id for update;
    if not found then raise exception 'Own warehouse not found' using errcode='P0002'; end if;
    if v_row.status<>'active' then raise exception 'Archived warehouse cannot be edited; reactivate it first' using errcode='55000'; end if;
    if v_row.version<>p_expected_version then raise exception 'Warehouse changed elsewhere; reload before saving' using errcode='40001'; end if;
    v_previous:=private.own_warehouse_snapshot(v_row);
    update own_business.warehouses set
      warehouse_code=v_code,name=v_name,address_line1=v_line1,address_line2=v_line2,
      area=v_area,city=v_city,district=v_district,postal_code=v_postal,country_code=v_country,
      contact_name=v_contact,contact_phone=v_phone,version=v_row.version+1,
      updated_by=auth.uid(),updated_at=now()
    where id=p_warehouse_id returning * into v_row;
    v_next:=private.own_warehouse_snapshot(v_row);
    insert into private.own_warehouse_events(
      request_id,request_fingerprint,warehouse_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
    ) values(p_request_id,v_fingerprint,v_row.id,'updated',v_previous,v_next,v_reason,auth.uid())
    returning id into v_event_id;
  end if;
  return jsonb_build_object('warehouse',v_next,'event_id',v_event_id,'idempotent_replay',false);
end $$;

create or replace function private.admin_transition_own_warehouse(
  p_request_id uuid,p_warehouse_id uuid,p_expected_version bigint,p_target_status text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_row own_business.warehouses%rowtype;
  v_existing private.own_warehouse_events%rowtype;
  v_previous jsonb;
  v_next jsonb;
  v_fingerprint text;
  v_event_id uuid;
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_products() then
    raise exception 'Own warehouse management permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_warehouse_id is null or p_expected_version is null or
     p_expected_version<1 or p_target_status not in ('active','archived') or
     length(v_reason) not between 3 and 500 then
    raise exception 'Warehouse lifecycle request is invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_warehouse_id::text,p_expected_version::text,
    p_target_status,v_reason,auth.uid()::text));
  perform pg_advisory_xact_lock(hashtextextended('own:warehouse_request:'||p_request_id::text,0));
  select * into v_existing from private.own_warehouse_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Warehouse request ID reused with different payload' using errcode='23505';
    end if;
    return jsonb_build_object('warehouse',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
  end if;
  select * into v_row from own_business.warehouses where id=p_warehouse_id for update;
  if not found then raise exception 'Own warehouse not found' using errcode='P0002'; end if;
  if v_row.version<>p_expected_version then raise exception 'Warehouse changed elsewhere; reload before saving' using errcode='40001'; end if;
  if v_row.status=p_target_status then raise exception 'Warehouse already has the requested status' using errcode='55000'; end if;
  v_previous:=private.own_warehouse_snapshot(v_row);
  update own_business.warehouses set status=p_target_status,version=v_row.version+1,
    updated_by=auth.uid(),updated_at=now()
  where id=p_warehouse_id returning * into v_row;
  v_next:=private.own_warehouse_snapshot(v_row);
  insert into private.own_warehouse_events(
    request_id,request_fingerprint,warehouse_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
  ) values(p_request_id,v_fingerprint,v_row.id,
    case when p_target_status='archived' then 'archived' else 'reactivated' end,
    v_previous,v_next,v_reason,auth.uid()) returning id into v_event_id;
  return jsonb_build_object('warehouse',v_next,'event_id',v_event_id,'idempotent_replay',false);
end $$;

revoke all on function private.admin_list_own_warehouses(),
 private.admin_save_own_warehouse(uuid,uuid,bigint,text,text,text,text,text,text,text,text,text,text,text,text),
 private.admin_transition_own_warehouse(uuid,uuid,bigint,text,text) from public,anon,authenticated;
grant execute on function private.admin_list_own_warehouses(),
 private.admin_save_own_warehouse(uuid,uuid,bigint,text,text,text,text,text,text,text,text,text,text,text,text),
 private.admin_transition_own_warehouse(uuid,uuid,bigint,text,text) to authenticated;

create or replace function public.admin_list_own_warehouses()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_warehouses() $$;
create or replace function public.admin_save_own_warehouse(
 p_request_id uuid,p_warehouse_id uuid,p_expected_version bigint,p_warehouse_code text,p_name text,
 p_address_line1 text,p_address_line2 text,p_area text,p_city text,p_district text,p_postal_code text,
 p_country_code text,p_contact_name text,p_contact_phone text,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_warehouse($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15) $$;
create or replace function public.admin_transition_own_warehouse(
 p_request_id uuid,p_warehouse_id uuid,p_expected_version bigint,p_target_status text,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_warehouse($1,$2,$3,$4,$5) $$;
revoke all on function public.admin_list_own_warehouses(),
 public.admin_save_own_warehouse(uuid,uuid,bigint,text,text,text,text,text,text,text,text,text,text,text,text),
 public.admin_transition_own_warehouse(uuid,uuid,bigint,text,text) from public,anon;
grant execute on function public.admin_list_own_warehouses(),
 public.admin_save_own_warehouse(uuid,uuid,bigint,text,text,text,text,text,text,text,text,text,text,text,text),
 public.admin_transition_own_warehouse(uuid,uuid,bigint,text,text) to authenticated;

comment on table own_business.warehouses is
'Own Business-owned warehouse directory and authoritative receiving-address source. No implicit default warehouse exists.';
comment on table private.own_warehouse_events is
'Append-only Own warehouse creation, edit, archive and reactivation evidence with request idempotency and before/after snapshots.';
