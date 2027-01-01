-- Own warehouse hierarchy: Zone -> Aisle -> Shelf -> Bin.
create table if not exists own_business.warehouse_locations (
  id uuid primary key default gen_random_uuid(),
  warehouse_id uuid not null references own_business.warehouses(id) on delete restrict,
  parent_id uuid references own_business.warehouse_locations(id) on delete restrict,
  location_type text not null check (location_type in ('zone','aisle','shelf','bin')),
  location_code text not null check (location_code=upper(btrim(location_code)) and location_code ~ '^[A-Z0-9][A-Z0-9_-]{1,29}$'),
  name text not null check (length(btrim(name)) between 2 and 120),
  status text not null default 'active' check (status in ('active','archived')),
  version bigint not null default 1 check (version>0),
  created_by uuid not null references auth.users(id) on delete restrict,
  updated_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (warehouse_id,location_type,location_code),
  check (
    (location_type='zone' and parent_id is null) or
    (location_type in ('aisle','shelf','bin') and parent_id is not null)
  )
);
create index if not exists own_warehouse_locations_parent_idx
  on own_business.warehouse_locations(warehouse_id,parent_id,location_type,status,location_code);
create index if not exists own_warehouse_locations_status_idx
  on own_business.warehouse_locations(warehouse_id,status,location_type,updated_at desc);
alter table own_business.warehouse_locations enable row level security;
revoke all on own_business.warehouse_locations from public,anon,authenticated;

create table if not exists private.own_warehouse_location_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  location_id uuid not null references own_business.warehouse_locations(id) on delete restrict,
  event_type text not null check(event_type in ('created','updated','archived','reactivated')),
  previous_snapshot jsonb,
  next_snapshot jsonb not null check(jsonb_typeof(next_snapshot)='object'),
  reason text not null check(length(btrim(reason)) between 3 and 500),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists own_warehouse_location_events_created_idx
  on private.own_warehouse_location_events(location_id,created_at desc,id desc);
alter table private.own_warehouse_location_events enable row level security;
revoke all on private.own_warehouse_location_events from public,anon,authenticated;

create or replace function private.prevent_own_warehouse_location_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own warehouse location events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_warehouse_location_event_mutation() from public,anon,authenticated;
drop trigger if exists own_warehouse_location_events_immutable on private.own_warehouse_location_events;
create trigger own_warehouse_location_events_immutable before update or delete
on private.own_warehouse_location_events for each row
execute function private.prevent_own_warehouse_location_event_mutation();

create or replace function private.validate_own_warehouse_location_parent()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_parent own_business.warehouse_locations%rowtype;
begin
  if new.location_type='zone' then
    if new.parent_id is not null then raise exception 'A zone cannot have a parent' using errcode='22023'; end if;
    return new;
  end if;
  if new.parent_id is null then raise exception 'A location parent is required' using errcode='22023'; end if;
  select * into v_parent from own_business.warehouse_locations
    where id=new.parent_id for share;
  if not found or v_parent.warehouse_id<>new.warehouse_id or v_parent.status<>'active' then
    raise exception 'Location parent must be active and belong to the same warehouse' using errcode='22023';
  end if;
  if (new.location_type='aisle' and v_parent.location_type<>'zone')
    or (new.location_type='shelf' and v_parent.location_type<>'aisle')
    or (new.location_type='bin' and v_parent.location_type<>'shelf') then
    raise exception 'Location hierarchy must be Zone → Aisle → Shelf → Bin' using errcode='22023';
  end if;
  return new;
end $$;
revoke all on function private.validate_own_warehouse_location_parent() from public,anon,authenticated;
drop trigger if exists own_warehouse_location_parent_guard on own_business.warehouse_locations;
create trigger own_warehouse_location_parent_guard before insert or update of warehouse_id,parent_id,location_type
on own_business.warehouse_locations for each row
execute function private.validate_own_warehouse_location_parent();

create or replace function private.own_warehouse_location_snapshot(p_row own_business.warehouse_locations)
returns jsonb language sql immutable
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
 select jsonb_build_object(
  'id',(p_row).id,'warehouse_id',(p_row).warehouse_id,'parent_id',(p_row).parent_id,
  'location_type',(p_row).location_type,'location_code',(p_row).location_code,
  'name',(p_row).name,'status',(p_row).status,'version',(p_row).version,
  'created_by',(p_row).created_by,'updated_by',(p_row).updated_by,
  'created_at',(p_row).created_at,'updated_at',(p_row).updated_at
 )
$$;
revoke all on function private.own_warehouse_location_snapshot(own_business.warehouse_locations) from public,anon,authenticated;

create or replace function private.admin_list_own_warehouse_locations(p_warehouse_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_warehouse jsonb; v_locations jsonb;
begin
 if not private.can_manage_products() then raise exception 'Own warehouse management permission required' using errcode='42501'; end if;
 select jsonb_build_object('id',id,'warehouse_code',warehouse_code,'name',name,'status',status)
 into v_warehouse from own_business.warehouses where id=p_warehouse_id;
 if not found then raise exception 'Own warehouse not found' using errcode='P0002'; end if;
 with recursive hierarchy as (
   select l.id,l.warehouse_id,l.parent_id,l.location_type,l.location_code,l.name,l.status,l.version,
     l.created_at,l.updated_at,0 as depth,
     l.location_code::text as location_path
   from own_business.warehouse_locations l
   where l.warehouse_id=p_warehouse_id and l.parent_id is null
   union all
   select c.id,c.warehouse_id,c.parent_id,c.location_type,c.location_code,c.name,c.status,c.version,
     c.created_at,c.updated_at,p.depth+1,p.location_path||' / '||c.location_code
   from own_business.warehouse_locations c
   join hierarchy p on p.id=c.parent_id
 )
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',h.id,'warehouse_id',h.warehouse_id,'parent_id',h.parent_id,
   'location_type',h.location_type,'location_code',h.location_code,'name',h.name,
   'status',h.status,'version',h.version,'created_at',h.created_at,'updated_at',h.updated_at,
   'depth',h.depth,'location_path',h.location_path,
   'parent_name',(select p.name from own_business.warehouse_locations p where p.id=h.parent_id),
   'parent_type',(select p.location_type from own_business.warehouse_locations p where p.id=h.parent_id)
 ) order by h.depth,h.location_path,h.id),'[]'::jsonb)
 into v_locations from hierarchy h;
 return jsonb_build_object('warehouse',v_warehouse,'locations',v_locations);
end $$;

create or replace function private.admin_save_own_warehouse_location(
 p_request_id uuid,p_location_id uuid,p_expected_version bigint,
 p_warehouse_id uuid,p_parent_id uuid,p_location_type text,
 p_location_code text,p_name text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_row own_business.warehouse_locations%rowtype;
 v_warehouse own_business.warehouses%rowtype;
 v_existing private.own_warehouse_location_events%rowtype;
 v_previous jsonb; v_next jsonb; v_fingerprint text; v_event_id uuid;
 v_type text:=lower(btrim(coalesce(p_location_type,'')));
 v_code text:=upper(btrim(coalesce(p_location_code,'')));
 v_name text:=btrim(coalesce(p_name,''));
 v_reason text:=btrim(coalesce(p_reason,''));
begin
 if not private.can_manage_products() then raise exception 'Own warehouse management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_expected_version is null or p_expected_version<0 or
    p_warehouse_id is null or v_type not in ('zone','aisle','shelf','bin') or
    v_code !~ '^[A-Z0-9][A-Z0-9_-]{1,29}$' or length(v_name) not between 2 and 120 or
    length(v_reason) not between 3 and 500 then
   raise exception 'Warehouse location request is invalid' using errcode='22023';
 end if;
 if (v_type='zone' and p_parent_id is not null) or
    (v_type<>'zone' and p_parent_id is null) then
   raise exception 'Select the correct parent for this location level' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',coalesce(p_location_id::text,'new'),p_expected_version::text,
   p_warehouse_id::text,coalesce(p_parent_id::text,''),v_type,v_code,v_name,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:warehouse_location_request:'||p_request_id::text,0));
 select * into v_existing from private.own_warehouse_location_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Location request ID reused with different payload' using errcode='23505'; end if;
   return jsonb_build_object('location',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
 end if;

 if p_location_id is null then
   if p_expected_version<>0 then raise exception 'New location version must be zero' using errcode='22023'; end if;
   select * into v_warehouse from own_business.warehouses where id=p_warehouse_id for share;
   if not found or v_warehouse.status<>'active' then raise exception 'Active Own warehouse is required' using errcode='55000'; end if;
   insert into own_business.warehouse_locations(
     warehouse_id,parent_id,location_type,location_code,name,created_by,updated_by
   ) values(p_warehouse_id,p_parent_id,v_type,v_code,v_name,auth.uid(),auth.uid())
   returning * into v_row;
   v_next:=private.own_warehouse_location_snapshot(v_row);
   insert into private.own_warehouse_location_events(
     request_id,request_fingerprint,location_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
   ) values(p_request_id,v_fingerprint,v_row.id,'created',null,v_next,v_reason,auth.uid())
   returning id into v_event_id;
 else
   select * into v_row from own_business.warehouse_locations where id=p_location_id for update;
   if not found then raise exception 'Warehouse location not found' using errcode='P0002'; end if;
   if v_row.status<>'active' then raise exception 'Archived location cannot be edited' using errcode='55000'; end if;
   select * into v_warehouse from own_business.warehouses where id=v_row.warehouse_id for share;
   if not found or v_warehouse.status<>'active' then
     raise exception 'Active Own warehouse is required to edit locations' using errcode='55000';
   end if;
   if v_row.version<>p_expected_version then raise exception 'Location changed elsewhere; reload before saving' using errcode='40001'; end if;
   if v_row.warehouse_id<>p_warehouse_id or v_row.parent_id is distinct from p_parent_id or v_row.location_type<>v_type then
     raise exception 'Warehouse, parent and location level are immutable after creation' using errcode='55000';
   end if;
   v_previous:=private.own_warehouse_location_snapshot(v_row);
   update own_business.warehouse_locations set location_code=v_code,name=v_name,
     version=v_row.version+1,updated_by=auth.uid(),updated_at=now()
   where id=p_location_id returning * into v_row;
   v_next:=private.own_warehouse_location_snapshot(v_row);
   insert into private.own_warehouse_location_events(
     request_id,request_fingerprint,location_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
   ) values(p_request_id,v_fingerprint,v_row.id,'updated',v_previous,v_next,v_reason,auth.uid())
   returning id into v_event_id;
 end if;
 return jsonb_build_object('location',v_next,'event_id',v_event_id,'idempotent_replay',false);
end $$;

create or replace function private.admin_transition_own_warehouse_location(
 p_request_id uuid,p_location_id uuid,p_expected_version bigint,p_target_status text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_row own_business.warehouse_locations%rowtype;
 v_existing private.own_warehouse_location_events%rowtype;
 v_previous jsonb; v_next jsonb; v_fingerprint text; v_event_id uuid;
 v_reason text:=btrim(coalesce(p_reason,''));
begin
 if not private.can_manage_products() then raise exception 'Own warehouse management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_location_id is null or p_expected_version is null or p_expected_version<1 or
    p_target_status not in ('active','archived') or length(v_reason) not between 3 and 500 then
   raise exception 'Warehouse location lifecycle request is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_location_id::text,p_expected_version::text,p_target_status,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:warehouse_location_request:'||p_request_id::text,0));
 select * into v_existing from private.own_warehouse_location_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Location request ID reused with different payload' using errcode='23505'; end if;
   return jsonb_build_object('location',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
 end if;
 select * into v_row from own_business.warehouse_locations where id=p_location_id for update;
 if not found then raise exception 'Warehouse location not found' using errcode='P0002'; end if;
 if v_row.version<>p_expected_version then raise exception 'Location changed elsewhere; reload before saving' using errcode='40001'; end if;
 if v_row.status=p_target_status then raise exception 'Location already has the requested status' using errcode='55000'; end if;
 if p_target_status='archived' and exists(
   select 1 from own_business.warehouse_locations c where c.parent_id=v_row.id and c.status='active'
 ) then
   raise exception 'Archive active child locations before archiving this parent' using errcode='55000';
 end if;
 if p_target_status='active' then
   perform 1 from own_business.warehouses w
     where w.id=v_row.warehouse_id and w.status='active' for share;
   if not found then
     raise exception 'Reactivate the warehouse before its locations' using errcode='55000';
   end if;
   if v_row.parent_id is not null then
     perform 1 from own_business.warehouse_locations p
       where p.id=v_row.parent_id and p.status='active' for share;
     if not found then raise exception 'Reactivate the parent location first' using errcode='55000'; end if;
   end if;
 end if;
 v_previous:=private.own_warehouse_location_snapshot(v_row);
 update own_business.warehouse_locations set status=p_target_status,version=v_row.version+1,
   updated_by=auth.uid(),updated_at=now() where id=p_location_id returning * into v_row;
 v_next:=private.own_warehouse_location_snapshot(v_row);
 insert into private.own_warehouse_location_events(
   request_id,request_fingerprint,location_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(p_request_id,v_fingerprint,v_row.id,
   case when p_target_status='archived' then 'archived' else 'reactivated' end,
   v_previous,v_next,v_reason,auth.uid()) returning id into v_event_id;
 return jsonb_build_object('location',v_next,'event_id',v_event_id,'idempotent_replay',false);
end $$;

create or replace function private.admin_get_own_warehouse_location_history(
 p_location_id uuid,p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_events jsonb; v_limit integer;
begin
 if not private.can_manage_products() then raise exception 'Own warehouse management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.warehouse_locations where id=p_location_id) then
   raise exception 'Warehouse location not found' using errcode='P0002';
 end if;
 v_limit:=least(greatest(coalesce(p_limit,50),1),100);
 select coalesce(jsonb_agg(jsonb_build_object(
   'event_id',e.id,'event_type',e.event_type,'previous_snapshot',e.previous_snapshot,
   'next_snapshot',e.next_snapshot,'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at
 ) order by e.created_at desc,e.id desc),'[]'::jsonb)
 into v_events
 from (
   select id,event_type,previous_snapshot,next_snapshot,reason,actor_id,created_at
   from private.own_warehouse_location_events
   where location_id=p_location_id order by created_at desc,id desc limit v_limit
 ) e;
 return jsonb_build_object('location_id',p_location_id,'events',v_events,'limit',v_limit);
end $$;

revoke all on function private.admin_list_own_warehouse_locations(uuid),
 private.admin_save_own_warehouse_location(uuid,uuid,bigint,uuid,uuid,text,text,text,text),
 private.admin_transition_own_warehouse_location(uuid,uuid,bigint,text,text),
 private.admin_get_own_warehouse_location_history(uuid,integer)
 from public,anon,authenticated;
grant execute on function private.admin_list_own_warehouse_locations(uuid),
 private.admin_save_own_warehouse_location(uuid,uuid,bigint,uuid,uuid,text,text,text,text),
 private.admin_transition_own_warehouse_location(uuid,uuid,bigint,text,text),
 private.admin_get_own_warehouse_location_history(uuid,integer) to authenticated;

create or replace function public.admin_list_own_warehouse_locations(p_warehouse_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_warehouse_locations($1) $$;
create or replace function public.admin_save_own_warehouse_location(
 p_request_id uuid,p_location_id uuid,p_expected_version bigint,p_warehouse_id uuid,p_parent_id uuid,
 p_location_type text,p_location_code text,p_name text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_warehouse_location($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;
create or replace function public.admin_transition_own_warehouse_location(
 p_request_id uuid,p_location_id uuid,p_expected_version bigint,p_target_status text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_warehouse_location($1,$2,$3,$4,$5) $$;
create or replace function public.admin_get_own_warehouse_location_history(
 p_location_id uuid,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_warehouse_location_history($1,$2) $$;

revoke all on function public.admin_list_own_warehouse_locations(uuid),
 public.admin_save_own_warehouse_location(uuid,uuid,bigint,uuid,uuid,text,text,text,text),
 public.admin_transition_own_warehouse_location(uuid,uuid,bigint,text,text),
 public.admin_get_own_warehouse_location_history(uuid,integer) from public,anon;
grant execute on function public.admin_list_own_warehouse_locations(uuid),
 public.admin_save_own_warehouse_location(uuid,uuid,bigint,uuid,uuid,text,text,text,text),
 public.admin_transition_own_warehouse_location(uuid,uuid,bigint,text,text),
 public.admin_get_own_warehouse_location_history(uuid,integer) to authenticated;

comment on table own_business.warehouse_locations is
'Own Business-only hierarchical warehouse location records: Zone → Aisle → Shelf → Bin. Parent, warehouse and level are immutable after creation.';
comment on table private.own_warehouse_location_events is
'Append-only location lifecycle and address-independent hierarchy audit history.';
