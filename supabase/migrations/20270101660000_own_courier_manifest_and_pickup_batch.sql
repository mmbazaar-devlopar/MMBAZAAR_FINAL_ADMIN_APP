-- Immutable Own courier pickup manifests and shipment membership snapshots.
create table if not exists own_business.courier_manifests (
 id uuid primary key default gen_random_uuid(),
 manifest_code text not null unique default ('OMF-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,10))),
 courier_id uuid not null references own_business.couriers(id) on delete restrict,
 courier_snapshot jsonb not null check(jsonb_typeof(courier_snapshot)='object'),
 route_code text not null check(length(btrim(route_code)) between 1 and 120),
 pickup_scheduled_at timestamptz not null,
 status text not null default 'open' check(status in ('open','closed')),
 notes text not null default '' check(length(notes)<=2000),
 version bigint not null default 1 check(version>0),
 created_by uuid not null references auth.users(id) on delete restrict,
 updated_by uuid not null references auth.users(id) on delete restrict,
 pickup_confirmed_at timestamptz,
 pickup_confirmation_reference text,
 pickup_confirmed_by uuid references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 check((status='open' and pickup_confirmed_at is null and pickup_confirmation_reference is null and pickup_confirmed_by is null)
    or (status='closed' and pickup_confirmed_at is not null and nullif(btrim(pickup_confirmation_reference),'') is not null and pickup_confirmed_by is not null))
);
create index if not exists own_courier_manifests_courier_idx
 on own_business.courier_manifests(courier_id,status,pickup_scheduled_at desc);

create table if not exists own_business.courier_manifest_items (
 id uuid primary key default gen_random_uuid(),
 manifest_id uuid not null references own_business.courier_manifests(id) on delete restrict,
 shipment_id uuid not null unique references own_business.order_shipments(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 shipment_version bigint not null,
 tracking_reference text not null,
 courier_snapshot jsonb not null check(jsonb_typeof(courier_snapshot)='object'),
 coverage_snapshot jsonb not null check(jsonb_typeof(coverage_snapshot)='object'),
 destination_snapshot jsonb not null check(jsonb_typeof(destination_snapshot)='object'),
 customer_disclosure_snapshot jsonb not null check(jsonb_typeof(customer_disclosure_snapshot)='object'),
 added_at timestamptz not null default now()
);
create index if not exists own_courier_manifest_items_manifest_idx
 on own_business.courier_manifest_items(manifest_id,added_at,shipment_id);
alter table own_business.courier_manifests enable row level security;
alter table own_business.courier_manifest_items enable row level security;
revoke all on own_business.courier_manifests,own_business.courier_manifest_items from public,anon,authenticated;

create table if not exists private.own_courier_manifest_events (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 manifest_id uuid not null references own_business.courier_manifests(id) on delete restrict,
 event_type text not null check(event_type in ('manifest_created','pickup_confirmed')),
 previous_snapshot jsonb,
 next_snapshot jsonb not null check(jsonb_typeof(next_snapshot)='object'),
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 actor_id uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table private.own_courier_manifest_events enable row level security;
revoke all on private.own_courier_manifest_events from public,anon,authenticated;

create or replace function private.prevent_own_courier_manifest_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Courier manifest membership snapshots and events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_courier_manifest_mutation() from public,anon,authenticated;
drop trigger if exists own_courier_manifest_items_immutable on own_business.courier_manifest_items;
create trigger own_courier_manifest_items_immutable before update or delete
on own_business.courier_manifest_items for each row execute function private.prevent_own_courier_manifest_mutation();
drop trigger if exists own_courier_manifest_events_immutable on private.own_courier_manifest_events;
create trigger own_courier_manifest_events_immutable before update or delete
on private.own_courier_manifest_events for each row execute function private.prevent_own_courier_manifest_mutation();

create or replace function private.admin_list_own_courier_manifest_candidates()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'shipment_id',s.id,'order_id',s.order_id,'shipment_version',s.version,
   'carrier_name',s.carrier_name,'tracking_reference',s.tracking_reference,
   'delivery_district',o.delivery_district,'delivery_area',o.delivery_area,
   'delivery_postal_code',o.delivery_postal_code,'courier_id',s.courier_id,
   'courier_code',c.courier_code,'courier_name',c.name,
   'coverage_snapshot',s.courier_coverage_snapshot,
   'quoted_delivery_total',s.quoted_delivery_total,
   'currency_code',s.courier_coverage_snapshot->>'currency_code',
   'customer_consent_channel',s.customer_consent_channel,
   'customer_consented_at',s.customer_consented_at
 ) order by c.courier_code,s.created_at,s.id),'[]'::jsonb)
 into v_rows
 from own_business.order_shipments s
 join own_business.orders o on o.id=s.order_id
 join own_business.couriers c on c.id=s.courier_id
 where s.carrier_type='courier' and s.status='prepared'
   and s.customer_consented_at is not null and c.status='active'
   and not exists(select 1 from own_business.courier_manifest_items mi where mi.shipment_id=s.id);
 return jsonb_build_object('shipments',v_rows,'count',jsonb_array_length(v_rows));
end $$;

create or replace function private.admin_create_own_courier_manifest(
 p_request_id uuid,p_courier_id uuid,p_route_code text,p_pickup_scheduled_at timestamptz,
 p_notes text,p_shipment_ids uuid[],p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_courier own_business.couriers%rowtype; v_manifest own_business.courier_manifests%rowtype;
 v_shipment own_business.order_shipments%rowtype; v_order own_business.orders%rowtype;
 v_id uuid; v_fingerprint text; v_existing private.own_courier_manifest_events%rowtype;
 v_reason text:=btrim(coalesce(p_reason,'')); v_route text:=btrim(coalesce(p_route_code,''));
 v_notes text:=btrim(coalesce(p_notes,'')); v_ids uuid[];
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_courier_id is null or length(v_route) not between 1 and 120 or
   p_pickup_scheduled_at is null or p_pickup_scheduled_at<now()-interval '1 day' or
   length(v_notes)>2000 or length(v_reason) not between 3 and 2000 or
   p_shipment_ids is null or cardinality(p_shipment_ids) not between 1 and 100 then
   raise exception 'Courier manifest details are invalid' using errcode='22023';
 end if;
 if cardinality(p_shipment_ids)<>(select count(distinct x) from unnest(p_shipment_ids) x) then
   raise exception 'Duplicate shipment in courier manifest' using errcode='22023';
 end if;
 select * into v_courier from own_business.couriers where id=p_courier_id and status='active' for share;
 if not found then raise exception 'Active Own courier not found' using errcode='P0002'; end if;
 v_fingerprint:=md5(concat_ws('|',p_courier_id::text,v_route,p_pickup_scheduled_at::text,v_notes,
   (select string_agg(x::text,',' order by x::text) from unnest(p_shipment_ids) x),v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_manifest_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_manifest_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Manifest request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('manifest_id',v_existing.manifest_id,'idempotent_replay',true);
 end if;
 insert into own_business.courier_manifests(
   courier_id,courier_snapshot,route_code,pickup_scheduled_at,notes,created_by,updated_by
 ) values(p_courier_id,private.own_courier_snapshot(v_courier),v_route,p_pickup_scheduled_at,v_notes,auth.uid(),auth.uid())
 returning * into v_manifest;
 foreach v_id in array p_shipment_ids loop
   select * into v_shipment from own_business.order_shipments where id=v_id for update;
   if not found or v_shipment.carrier_type<>'courier' or v_shipment.courier_id<>p_courier_id or
      v_shipment.status<>'prepared' or v_shipment.customer_consented_at is null or
      v_shipment.courier_coverage_snapshot is null then
     raise exception 'Every manifest shipment must be a prepared, consented shipment for the selected courier' using errcode='23514';
   end if;
   if exists(select 1 from own_business.courier_manifest_items where shipment_id=v_id) then
     raise exception 'Shipment already belongs to a courier manifest' using errcode='23505';
   end if;
   select * into v_order from own_business.orders where id=v_shipment.order_id;
   insert into own_business.courier_manifest_items(
     manifest_id,shipment_id,order_id,shipment_version,tracking_reference,
     courier_snapshot,coverage_snapshot,destination_snapshot,customer_disclosure_snapshot
   ) values(
     v_manifest.id,v_shipment.id,v_shipment.order_id,v_shipment.version,v_shipment.tracking_reference,
     v_shipment.courier_snapshot,v_shipment.courier_coverage_snapshot,
     jsonb_build_object('district',v_order.delivery_district,'area',v_order.delivery_area,'postal_code',v_order.delivery_postal_code),
     jsonb_build_object('delivery_fee',v_shipment.quoted_delivery_fee,
       'remote_area_surcharge',v_shipment.quoted_remote_area_surcharge,
       'quoted_total',v_shipment.quoted_delivery_total,
       'consent_channel',v_shipment.customer_consent_channel,
       'consent_reference',v_shipment.customer_consent_reference,
       'consented_at',v_shipment.customer_consented_at,'consented_by',v_shipment.customer_consented_by)
   );
 end loop;
 insert into private.own_courier_manifest_events(
   request_id,request_fingerprint,manifest_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(p_request_id,v_fingerprint,v_manifest.id,'manifest_created',null,
   jsonb_build_object('manifest_code',v_manifest.manifest_code,'courier_id',p_courier_id,
     'route_code',v_route,'pickup_scheduled_at',p_pickup_scheduled_at,
     'shipment_ids',to_jsonb(p_shipment_ids),'shipment_count',cardinality(p_shipment_ids)),
   v_reason,auth.uid());
 return jsonb_build_object('manifest_id',v_manifest.id,'manifest_code',v_manifest.manifest_code,
   'shipment_count',cardinality(p_shipment_ids),'idempotent_replay',false);
end $$;

create or replace function private.admin_confirm_own_courier_manifest_pickup(
 p_request_id uuid,p_manifest_id uuid,p_expected_version bigint,p_confirmation_reference text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_manifest own_business.courier_manifests%rowtype; v_previous jsonb; v_next jsonb;
 v_reference text:=btrim(coalesce(p_confirmation_reference,'')); v_reason text:=btrim(coalesce(p_reason,''));
 v_fingerprint text; v_existing private.own_courier_manifest_events%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_manifest_id is null or p_expected_version is null or p_expected_version<1 or
   length(v_reference) not between 1 and 200 or length(v_reason) not between 3 and 2000 then
   raise exception 'Courier pickup confirmation details are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_manifest_id::text,p_expected_version::text,v_reference,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_manifest_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_manifest_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Pickup request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('manifest_id',v_existing.manifest_id,'idempotent_replay',true);
 end if;
 select * into v_manifest from own_business.courier_manifests where id=p_manifest_id for update;
 if not found then raise exception 'Courier manifest not found' using errcode='P0002'; end if;
 if v_manifest.version<>p_expected_version or v_manifest.status<>'open' then
   raise exception 'Courier manifest changed or is already closed' using errcode='40001';
 end if;
 if not exists(select 1 from own_business.courier_manifest_items where manifest_id=p_manifest_id) then
   raise exception 'Empty courier manifest cannot be picked up' using errcode='23514';
 end if;
 v_previous:=jsonb_build_object('status',v_manifest.status,'version',v_manifest.version);
 update own_business.courier_manifests set status='closed',pickup_confirmed_at=now(),
   pickup_confirmation_reference=v_reference,pickup_confirmed_by=auth.uid(),
   updated_by=auth.uid(),updated_at=now(),version=version+1
 where id=p_manifest_id returning * into v_manifest;
 v_next:=jsonb_build_object('manifest_code',v_manifest.manifest_code,'status',v_manifest.status,
   'pickup_confirmed_at',v_manifest.pickup_confirmed_at,
   'pickup_confirmation_reference',v_manifest.pickup_confirmation_reference,'version',v_manifest.version);
 insert into private.own_courier_manifest_events(
   request_id,request_fingerprint,manifest_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(p_request_id,v_fingerprint,p_manifest_id,'pickup_confirmed',v_previous,v_next,v_reason,auth.uid());
 return jsonb_build_object('manifest_id',p_manifest_id,'status','closed','idempotent_replay',false);
end $$;

create or replace function private.admin_list_own_courier_manifests()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'manifest_id',m.id,'manifest_code',m.manifest_code,'courier_id',m.courier_id,
   'courier_snapshot',m.courier_snapshot,'route_code',m.route_code,
   'pickup_scheduled_at',m.pickup_scheduled_at,'status',m.status,'notes',m.notes,
   'version',m.version,'created_at',m.created_at,'pickup_confirmed_at',m.pickup_confirmed_at,
   'pickup_confirmation_reference',m.pickup_confirmation_reference,
   'items',coalesce((select jsonb_agg(jsonb_build_object(
     'shipment_id',i.shipment_id,'order_id',i.order_id,'tracking_reference',i.tracking_reference,
     'shipment_version',i.shipment_version,'destination_snapshot',i.destination_snapshot,
     'customer_disclosure_snapshot',i.customer_disclosure_snapshot)
     order by i.order_id) from own_business.courier_manifest_items i where i.manifest_id=m.id),'[]'::jsonb),
   'events',coalesce((select jsonb_agg(jsonb_build_object(
     'event_type',e.event_type,'reason',e.reason,'created_at',e.created_at)
     order by e.created_at,e.id) from private.own_courier_manifest_events e where e.manifest_id=m.id),'[]'::jsonb)
 ) order by m.created_at desc),'[]'::jsonb) into v_result
 from own_business.courier_manifests m;
 return jsonb_build_object('manifests',v_result);
end $$;

create or replace function private.guard_own_order_shipment_manifest_pickup()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
declare
 v_previous_status text:=null;
begin
 if tg_op='UPDATE' then v_previous_status:=old.status; end if;
 if new.carrier_type='courier' and new.status='dispatched' and
   v_previous_status is distinct from 'dispatched' then
   if not exists(
     select 1 from own_business.courier_manifest_items i
     join own_business.courier_manifests m on m.id=i.manifest_id
     where i.shipment_id=new.id and m.status='closed' and m.pickup_confirmed_at is not null
   ) then
     raise exception 'Courier shipment must have a pickup-confirmed manifest before dispatch' using errcode='23514';
   end if;
 end if;
 return new;
end $$;
revoke all on function private.guard_own_order_shipment_manifest_pickup() from public,anon,authenticated;
drop trigger if exists own_order_shipment_manifest_pickup_guard on own_business.order_shipments;
create trigger own_order_shipment_manifest_pickup_guard
before insert or update of status on own_business.order_shipments
for each row execute function private.guard_own_order_shipment_manifest_pickup();

revoke all on function private.admin_list_own_courier_manifest_candidates(),
 private.admin_create_own_courier_manifest(uuid,uuid,text,timestamptz,text,uuid[],text),
 private.admin_confirm_own_courier_manifest_pickup(uuid,uuid,bigint,text,text),
 private.admin_list_own_courier_manifests() from public,anon,authenticated;
grant execute on function private.admin_list_own_courier_manifest_candidates(),
 private.admin_create_own_courier_manifest(uuid,uuid,text,timestamptz,text,uuid[],text),
 private.admin_confirm_own_courier_manifest_pickup(uuid,uuid,bigint,text,text),
 private.admin_list_own_courier_manifests() to authenticated;

create or replace function public.admin_list_own_courier_manifest_candidates()
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_courier_manifest_candidates() $$;
create or replace function public.admin_create_own_courier_manifest(
 p_request_id uuid,p_courier_id uuid,p_route_code text,p_pickup_scheduled_at timestamptz,
 p_notes text,p_shipment_ids uuid[],p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_courier_manifest($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_confirm_own_courier_manifest_pickup(
 p_request_id uuid,p_manifest_id uuid,p_expected_version bigint,p_confirmation_reference text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_confirm_own_courier_manifest_pickup($1,$2,$3,$4,$5) $$;
create or replace function public.admin_list_own_courier_manifests()
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_courier_manifests() $$;

revoke all on function public.admin_list_own_courier_manifest_candidates(),
 public.admin_create_own_courier_manifest(uuid,uuid,text,timestamptz,text,uuid[],text),
 public.admin_confirm_own_courier_manifest_pickup(uuid,uuid,bigint,text,text),
 public.admin_list_own_courier_manifests() from public,anon;
grant execute on function public.admin_list_own_courier_manifest_candidates(),
 public.admin_create_own_courier_manifest(uuid,uuid,text,timestamptz,text,uuid[],text),
 public.admin_confirm_own_courier_manifest_pickup(uuid,uuid,bigint,text,text),
 public.admin_list_own_courier_manifests() to authenticated;

comment on table own_business.courier_manifest_items is
'Immutable shipment membership snapshots for an Own courier pickup manifest; adding an item never changes shipment dispatch state.';
comment on function public.admin_confirm_own_courier_manifest_pickup(uuid,uuid,bigint,text,text) is
'Records pickup confirmation for a courier manifest only; dispatch remains a separate order shipment action.';
