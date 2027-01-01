-- Own package RTO reattempts are separate immutable transport records.
-- The original package and its historical manifest membership are never rewritten.
create table if not exists own_business.order_shipment_package_reattempts (
 id uuid primary key default gen_random_uuid(),
 package_id uuid not null references own_business.order_shipment_packages(id) on delete restrict,
 shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 manifest_id uuid not null references own_business.courier_manifests(id) on delete restrict,
 courier_id uuid not null references own_business.couriers(id) on delete restrict,
 reattempt_number integer not null check(reattempt_number between 1 and 20),
 tracking_reference text not null check(length(btrim(tracking_reference)) between 1 and 160),
 courier_snapshot jsonb not null check(jsonb_typeof(courier_snapshot)='object'),
 coverage_snapshot jsonb not null check(jsonb_typeof(coverage_snapshot)='object'),
 destination_snapshot jsonb not null check(jsonb_typeof(destination_snapshot)='object'),
 customer_disclosure_snapshot jsonb not null check(jsonb_typeof(customer_disclosure_snapshot)='object'),
 package_contents_snapshot jsonb not null check(jsonb_typeof(package_contents_snapshot)='array' and jsonb_array_length(package_contents_snapshot)>0),
 status text not null default 'prepared' check(status in ('prepared','pickup_confirmed')),
 version bigint not null default 1 check(version>0),
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 created_by uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 pickup_confirmed_at timestamptz,
 pickup_confirmation_reference text,
 pickup_confirmed_by uuid references auth.users(id) on delete restrict,
 updated_at timestamptz not null default now(),
 unique(package_id,reattempt_number),
 unique(manifest_id),
 check((status='prepared' and pickup_confirmed_at is null and pickup_confirmation_reference is null and pickup_confirmed_by is null)
    or (status='pickup_confirmed' and pickup_confirmed_at is not null and nullif(btrim(pickup_confirmation_reference),'') is not null and pickup_confirmed_by is not null))
);
create unique index if not exists own_package_reattempt_active_uidx
 on own_business.order_shipment_package_reattempts(package_id)
 where status in ('prepared','pickup_confirmed');
create unique index if not exists own_package_reattempt_tracking_uidx
 on own_business.order_shipment_package_reattempts(courier_id,tracking_reference);
create index if not exists own_package_reattempt_order_idx
 on own_business.order_shipment_package_reattempts(order_id,created_at desc,id desc);
alter table own_business.order_shipment_package_reattempts enable row level security;
revoke all on own_business.order_shipment_package_reattempts from public,anon,authenticated;

create table if not exists own_business.courier_manifest_package_reattempts (
 id uuid primary key default gen_random_uuid(),
 manifest_id uuid not null references own_business.courier_manifests(id) on delete restrict,
 reattempt_id uuid not null unique references own_business.order_shipment_package_reattempts(id) on delete restrict,
 package_id uuid not null references own_business.order_shipment_packages(id) on delete restrict,
 shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 package_number integer not null,
 reattempt_number integer not null,
 tracking_reference text not null,
 package_contents_snapshot jsonb not null check(jsonb_typeof(package_contents_snapshot)='array'),
 courier_snapshot jsonb not null check(jsonb_typeof(courier_snapshot)='object'),
 coverage_snapshot jsonb not null check(jsonb_typeof(coverage_snapshot)='object'),
 destination_snapshot jsonb not null check(jsonb_typeof(destination_snapshot)='object'),
 customer_disclosure_snapshot jsonb not null check(jsonb_typeof(customer_disclosure_snapshot)='object'),
 added_at timestamptz not null default now()
);
create index if not exists own_courier_manifest_package_reattempts_manifest_idx
 on own_business.courier_manifest_package_reattempts(manifest_id,added_at,id);
alter table own_business.courier_manifest_package_reattempts enable row level security;
revoke all on own_business.courier_manifest_package_reattempts from public,anon,authenticated;

create table if not exists private.own_package_reattempt_events (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 reattempt_id uuid not null references own_business.order_shipment_package_reattempts(id) on delete restrict,
 event_type text not null check(event_type in ('reattempt_prepared','pickup_confirmed')),
 previous_snapshot jsonb,
 next_snapshot jsonb not null check(jsonb_typeof(next_snapshot)='object'),
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 actor_id uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table private.own_package_reattempt_events enable row level security;
revoke all on private.own_package_reattempt_events from public,anon,authenticated;

create or replace function private.prevent_own_package_reattempt_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if tg_op='DELETE' then
   raise exception 'Package reattempt records are immutable' using errcode='55000';
 end if;
 if new.id is distinct from old.id
    or new.package_id is distinct from old.package_id
    or new.shipment_id is distinct from old.shipment_id
    or new.order_id is distinct from old.order_id
    or new.manifest_id is distinct from old.manifest_id
    or new.courier_id is distinct from old.courier_id
    or new.reattempt_number is distinct from old.reattempt_number
    or new.tracking_reference is distinct from old.tracking_reference
    or new.courier_snapshot is distinct from old.courier_snapshot
    or new.coverage_snapshot is distinct from old.coverage_snapshot
    or new.destination_snapshot is distinct from old.destination_snapshot
    or new.customer_disclosure_snapshot is distinct from old.customer_disclosure_snapshot
    or new.package_contents_snapshot is distinct from old.package_contents_snapshot
    or new.reason is distinct from old.reason
    or new.created_by is distinct from old.created_by
    or new.created_at is distinct from old.created_at
    or old.status<>'prepared' or new.status<>'pickup_confirmed'
    or new.version<>old.version+1
    or new.pickup_confirmed_at is null
    or nullif(btrim(new.pickup_confirmation_reference),'') is null
    or new.pickup_confirmed_by is null then
   raise exception 'Only the controlled pickup-confirmation transition is permitted' using errcode='55000';
 end if;
 return new;
end $$;
revoke all on function private.prevent_own_package_reattempt_mutation() from public,anon,authenticated;
drop trigger if exists own_package_reattempt_immutable on own_business.order_shipment_package_reattempts;
create trigger own_package_reattempt_immutable before update or delete
on own_business.order_shipment_package_reattempts for each row
execute function private.prevent_own_package_reattempt_mutation();

create or replace function private.prevent_own_package_reattempt_child_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Package reattempt membership and audit events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_package_reattempt_child_mutation() from public,anon,authenticated;
drop trigger if exists own_courier_manifest_package_reattempts_immutable on own_business.courier_manifest_package_reattempts;
create trigger own_courier_manifest_package_reattempts_immutable before update or delete
on own_business.courier_manifest_package_reattempts for each row
execute function private.prevent_own_package_reattempt_child_mutation();
drop trigger if exists own_package_reattempt_events_immutable on private.own_package_reattempt_events;
create trigger own_package_reattempt_events_immutable before update or delete
on private.own_package_reattempt_events for each row
execute function private.prevent_own_package_reattempt_child_mutation();

create or replace function private.prevent_own_package_return_after_reattempt()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if exists(
   select 1 from own_business.order_shipment_package_reattempts r
   where r.package_id=new.package_id and r.status in ('prepared','pickup_confirmed')
 ) then
   raise exception 'Package RTO return intake is unavailable while a courier reattempt is active' using errcode='23514';
 end if;
 return new;
end $$;
revoke all on function private.prevent_own_package_return_after_reattempt() from public,anon,authenticated;
drop trigger if exists own_package_return_reattempt_guard on own_business.order_shipment_package_returns;
create trigger own_package_return_reattempt_guard before insert
on own_business.order_shipment_package_returns for each row
execute function private.prevent_own_package_return_after_reattempt();

create or replace function private.admin_create_own_package_rto_reattempt(
 p_request_id uuid,p_order_id text,p_package_id uuid,p_expected_package_version bigint,
 p_tracking_reference text,p_route_code text,p_pickup_scheduled_at timestamptz,
 p_notes text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_package own_business.order_shipment_packages%rowtype;
 v_shipment own_business.order_shipments%rowtype;
 v_courier own_business.couriers%rowtype;
 v_manifest own_business.courier_manifests%rowtype;
 v_reattempt own_business.order_shipment_package_reattempts%rowtype;
 v_contents jsonb;
 v_destination jsonb;
 v_disclosure jsonb;
 v_reason text:=btrim(coalesce(p_reason,''));
 v_tracking text:=btrim(coalesce(p_tracking_reference,''));
 v_route text:=btrim(coalesce(p_route_code,''));
 v_notes text:=btrim(coalesce(p_notes,''));
 v_fingerprint text;
 v_existing private.own_package_reattempt_events%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null or p_package_id is null
    or p_expected_package_version is null or p_expected_package_version<1
    or length(v_tracking) not between 1 and 160
    or length(v_route) not between 1 and 120
    or p_pickup_scheduled_at is null or p_pickup_scheduled_at<now()-interval '1 day'
    or length(v_notes)>2000 or length(v_reason) not between 3 and 2000 then
   raise exception 'Package reattempt details are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_package_id::text,p_expected_package_version::text,
   v_tracking,v_route,p_pickup_scheduled_at::text,v_notes,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:package_reattempt_request:'||p_request_id::text,0));
 select * into v_existing from private.own_package_reattempt_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Package reattempt request ID was reused with different details' using errcode='23505';
   end if;
   select * into v_reattempt from own_business.order_shipment_package_reattempts where id=v_existing.reattempt_id;
   return jsonb_build_object('reattempt_id',v_reattempt.id,'manifest_id',v_reattempt.manifest_id,'idempotent_replay',true);
 end if;
 select * into v_package from own_business.order_shipment_packages
 where id=p_package_id and order_id=p_order_id for update;
 if not found or v_package.status<>'returned_to_origin' or v_package.version<>p_expected_package_version then
   raise exception 'Only the current returned-to-origin package can be reattempted' using errcode='40001';
 end if;
 if exists(select 1 from own_business.order_shipment_package_returns pr where pr.package_id=p_package_id) then
   raise exception 'Package already entered return/QC intake and cannot be reattempted' using errcode='23514';
 end if;
 if exists(select 1 from own_business.order_shipment_package_reattempts r
   where r.package_id=p_package_id and r.status in ('prepared','pickup_confirmed')) then
   raise exception 'Package already has an active courier reattempt' using errcode='23505';
 end if;
 select * into v_shipment from own_business.order_shipments
 where id=v_package.shipment_id and order_id=p_order_id for update;
 if not found or v_shipment.carrier_type<>'courier' or v_shipment.courier_id is null
    or v_shipment.courier_snapshot is null or v_shipment.courier_coverage_snapshot is null
    or v_shipment.customer_consented_at is null then
   raise exception 'RTO reattempt requires the original consented Own courier shipment snapshots' using errcode='23514';
 end if;
 select * into v_courier from own_business.couriers
 where id=v_shipment.courier_id and status='active' for share;
 if not found then raise exception 'The original courier must be active for a reattempt' using errcode='23514'; end if;
 if v_tracking=v_package.tracking_reference or exists(
   select 1 from own_business.order_shipment_package_reattempts r
   where r.courier_id=v_shipment.courier_id and r.tracking_reference=v_tracking
 ) or exists(
   select 1 from own_business.order_shipment_packages p
   join own_business.order_shipments s on s.id=p.shipment_id
   where s.courier_id=v_shipment.courier_id and p.tracking_reference=v_tracking
 ) or exists(
   select 1 from own_business.order_shipments s
   where s.courier_id=v_shipment.courier_id and s.tracking_reference=v_tracking
 ) then
   raise exception 'A new unique tracking reference is required for the reattempt' using errcode='23505';
 end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'order_item_id',pi.order_item_id,'product_id',pi.product_id,
   'product_title',pi.product_title_snapshot,'quantity',pi.quantity_snapshot,
   'unit_price',pi.unit_price_snapshot) order by pi.order_item_id),'[]'::jsonb)
 into v_contents from own_business.order_shipment_package_items pi where pi.package_id=p_package_id;
 if jsonb_array_length(v_contents)=0 then
   raise exception 'RTO package has no frozen item allocation' using errcode='23514';
 end if;
 v_destination:=jsonb_build_object('district',(select delivery_district from own_business.orders where id=p_order_id),
   'area',(select delivery_area from own_business.orders where id=p_order_id),
   'postal_code',(select delivery_postal_code from own_business.orders where id=p_order_id));
 v_disclosure:=jsonb_build_object('delivery_fee',v_shipment.quoted_delivery_fee,
   'remote_area_surcharge',v_shipment.quoted_remote_area_surcharge,
   'quoted_total',v_shipment.quoted_delivery_total,
   'consent_channel',v_shipment.customer_consent_channel,
   'consent_reference',v_shipment.customer_consent_reference,
   'consented_at',v_shipment.customer_consented_at,'consented_by',v_shipment.customer_consented_by);
 insert into own_business.courier_manifests(
   courier_id,courier_snapshot,route_code,pickup_scheduled_at,notes,created_by,updated_by
 ) values(v_shipment.courier_id,v_shipment.courier_snapshot,v_route,p_pickup_scheduled_at,v_notes,auth.uid(),auth.uid())
 returning * into v_manifest;
 insert into own_business.order_shipment_package_reattempts(
   package_id,shipment_id,order_id,manifest_id,courier_id,reattempt_number,tracking_reference,
   courier_snapshot,coverage_snapshot,destination_snapshot,customer_disclosure_snapshot,
   package_contents_snapshot,reason,created_by
 ) values(
   p_package_id,v_shipment.id,p_order_id,v_manifest.id,v_shipment.courier_id,
   coalesce((select max(r.reattempt_number)+1 from own_business.order_shipment_package_reattempts r where r.package_id=p_package_id),1),
   v_tracking,v_shipment.courier_snapshot,v_shipment.courier_coverage_snapshot,
   v_destination,v_disclosure,v_contents,v_reason,auth.uid()
 ) returning * into v_reattempt;
 insert into own_business.courier_manifest_package_reattempts(
   manifest_id,reattempt_id,package_id,shipment_id,order_id,package_number,reattempt_number,
   tracking_reference,package_contents_snapshot,courier_snapshot,coverage_snapshot,
   destination_snapshot,customer_disclosure_snapshot
 ) values(
   v_manifest.id,v_reattempt.id,v_package.id,v_shipment.id,p_order_id,v_package.package_number,
   v_reattempt.reattempt_number,v_tracking,v_contents,v_shipment.courier_snapshot,
   v_shipment.courier_coverage_snapshot,v_destination,v_disclosure
 );
 insert into private.own_courier_manifest_events(
   request_id,request_fingerprint,manifest_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(
   p_request_id,v_fingerprint,v_manifest.id,'manifest_created',null,
   jsonb_build_object('manifest_code',v_manifest.manifest_code,'courier_id',v_shipment.courier_id,
     'package_reattempt_id',v_reattempt.id,'package_id',p_package_id,'order_id',p_order_id,
     'tracking_reference',v_tracking,'route_code',v_route,'pickup_scheduled_at',p_pickup_scheduled_at),
   v_reason,auth.uid()
 );
 insert into private.own_package_reattempt_events(
   request_id,request_fingerprint,reattempt_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(
   p_request_id,v_fingerprint,v_reattempt.id,'reattempt_prepared',null,
   jsonb_build_object('manifest_id',v_manifest.id,'manifest_code',v_manifest.manifest_code,
     'tracking_reference',v_tracking,'reattempt_number',v_reattempt.reattempt_number,
     'courier_id',v_shipment.courier_id,'status',v_reattempt.status),
   v_reason,auth.uid()
 );
 return jsonb_build_object('reattempt_id',v_reattempt.id,'manifest_id',v_manifest.id,
   'manifest_code',v_manifest.manifest_code,'idempotent_replay',false);
end $$;

create or replace function private.admin_confirm_own_package_rto_reattempt_manifest_pickup(
 p_request_id uuid,p_manifest_id uuid,p_expected_version bigint,
 p_confirmation_reference text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_manifest own_business.courier_manifests%rowtype;
 v_reattempt own_business.order_shipment_package_reattempts%rowtype;
 v_reference text:=btrim(coalesce(p_confirmation_reference,''));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_fingerprint text;
 v_existing private.own_courier_manifest_events%rowtype;
 v_now timestamptz:=now();
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_manifest_id is null or p_expected_version is null or p_expected_version<1
    or length(v_reference) not between 1 and 200 or length(v_reason) not between 3 and 2000 then
   raise exception 'Package reattempt pickup confirmation is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_manifest_id::text,p_expected_version::text,v_reference,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_manifest_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_manifest_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Pickup request ID reused with different details' using errcode='23505';
   end if;
   return jsonb_build_object('manifest_id',v_existing.manifest_id,'idempotent_replay',true);
 end if;
 select * into v_manifest from own_business.courier_manifests where id=p_manifest_id for update;
 if not found or v_manifest.status<>'open' or v_manifest.version<>p_expected_version then
   raise exception 'Package reattempt manifest changed or is already closed' using errcode='40001';
 end if;
 if exists(select 1 from own_business.courier_manifest_items where manifest_id=p_manifest_id)
    or not exists(select 1 from own_business.courier_manifest_package_reattempts where manifest_id=p_manifest_id) then
   raise exception 'This confirmation path requires a dedicated package reattempt manifest' using errcode='23514';
 end if;
 update own_business.courier_manifests set status='closed',pickup_confirmed_at=v_now,
   pickup_confirmation_reference=v_reference,pickup_confirmed_by=auth.uid(),
   updated_by=auth.uid(),updated_at=v_now,version=version+1
 where id=p_manifest_id returning * into v_manifest;
 for v_reattempt in
   select r.* from own_business.order_shipment_package_reattempts r
   join own_business.courier_manifest_package_reattempts m on m.reattempt_id=r.id
   where m.manifest_id=p_manifest_id order by r.id for update of r
 loop
   update own_business.order_shipment_package_reattempts set status='pickup_confirmed',
     version=version+1,pickup_confirmed_at=v_now,pickup_confirmation_reference=v_reference,
     pickup_confirmed_by=auth.uid(),updated_at=v_now
   where id=v_reattempt.id returning * into v_reattempt;
   insert into private.own_package_reattempt_events(
     request_id,request_fingerprint,reattempt_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
   ) values(
     gen_random_uuid(),md5(concat_ws('|',v_reattempt.id::text,v_reference,v_now::text)),
     v_reattempt.id,'pickup_confirmed',
     jsonb_build_object('status','prepared','version',v_reattempt.version-1),
     jsonb_build_object('status','pickup_confirmed','version',v_reattempt.version,
       'pickup_confirmed_at',v_now,'pickup_confirmation_reference',v_reference),
     v_reason,auth.uid()
   );
 end loop;
 insert into private.own_courier_manifest_events(
   request_id,request_fingerprint,manifest_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(
   p_request_id,v_fingerprint,p_manifest_id,'pickup_confirmed',
   jsonb_build_object('status','open','version',p_expected_version),
   jsonb_build_object('status','closed','version',v_manifest.version,
     'pickup_confirmed_at',v_now,'pickup_confirmation_reference',v_reference),
   v_reason,auth.uid()
 );
 return jsonb_build_object('manifest_id',p_manifest_id,'status','closed','idempotent_replay',false);
end $$;

create or replace function private.admin_list_own_package_rto_reattempts(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'reattempt_id',r.id,'package_id',r.package_id,'shipment_id',r.shipment_id,
   'manifest_id',r.manifest_id,'manifest_code',m.manifest_code,
   'reattempt_number',r.reattempt_number,'tracking_reference',r.tracking_reference,
   'status',r.status,'version',r.version,'reason',r.reason,'created_at',r.created_at,
   'pickup_confirmed_at',r.pickup_confirmed_at,
   'pickup_confirmation_reference',r.pickup_confirmation_reference,
   'package_contents_snapshot',r.package_contents_snapshot)
   order by r.created_at desc,r.id desc),'[]'::jsonb)
 into v_rows
 from own_business.order_shipment_package_reattempts r
 join own_business.courier_manifests m on m.id=r.manifest_id
 where r.order_id=p_order_id;
 return jsonb_build_object('reattempts',v_rows);
end $$;

create or replace function private.admin_list_own_package_rto_reattempt_manifests()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'manifest_id',m.id,'manifest_code',m.manifest_code,'courier_id',m.courier_id,
   'courier_snapshot',m.courier_snapshot,'route_code',m.route_code,
   'pickup_scheduled_at',m.pickup_scheduled_at,'status',m.status,'notes',m.notes,
   'version',m.version,'created_at',m.created_at,'pickup_confirmed_at',m.pickup_confirmed_at,
   'pickup_confirmation_reference',m.pickup_confirmation_reference,
   'package_reattempts',coalesce((select jsonb_agg(jsonb_build_object(
     'reattempt_id',r.id,'package_id',r.package_id,'shipment_id',r.shipment_id,
     'order_id',r.order_id,'package_number',mi.package_number,
     'reattempt_number',r.reattempt_number,'tracking_reference',r.tracking_reference,
     'status',r.status,'package_contents_snapshot',mi.package_contents_snapshot,
     'destination_snapshot',mi.destination_snapshot)
     order by r.order_id,mi.package_number,r.reattempt_number)
     from own_business.courier_manifest_package_reattempts mi
     join own_business.order_shipment_package_reattempts r on r.id=mi.reattempt_id
     where mi.manifest_id=m.id),'[]'::jsonb)
 ) order by m.created_at desc,m.id desc),'[]'::jsonb)
 into v_rows
 from own_business.courier_manifests m
 where exists(select 1 from own_business.courier_manifest_package_reattempts mi where mi.manifest_id=m.id);
 return jsonb_build_object('manifests',v_rows);
end $$;

revoke all on function private.admin_create_own_package_rto_reattempt(
 uuid,text,uuid,bigint,text,text,timestamptz,text,text
) from public,anon,authenticated;
grant execute on function private.admin_create_own_package_rto_reattempt(
 uuid,text,uuid,bigint,text,text,timestamptz,text,text
) to authenticated;
create or replace function public.admin_create_own_package_rto_reattempt(
 p_request_id uuid,p_order_id text,p_package_id uuid,p_expected_package_version bigint,
 p_tracking_reference text,p_route_code text,p_pickup_scheduled_at timestamptz,
 p_notes text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_package_rto_reattempt(
 $1,$2,$3,$4,$5,$6,$7,$8,$9
) $$;
revoke all on function public.admin_create_own_package_rto_reattempt(
 uuid,text,uuid,bigint,text,text,timestamptz,text,text
) from public,anon;
grant execute on function public.admin_create_own_package_rto_reattempt(
 uuid,text,uuid,bigint,text,text,timestamptz,text,text
) to authenticated;

revoke all on function private.admin_confirm_own_package_rto_reattempt_manifest_pickup(
 uuid,uuid,bigint,text,text
) from public,anon,authenticated;
grant execute on function private.admin_confirm_own_package_rto_reattempt_manifest_pickup(
 uuid,uuid,bigint,text,text
) to authenticated;
create or replace function public.admin_confirm_own_package_rto_reattempt_manifest_pickup(
 p_request_id uuid,p_manifest_id uuid,p_expected_version bigint,
 p_confirmation_reference text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_confirm_own_package_rto_reattempt_manifest_pickup($1,$2,$3,$4,$5) $$;
revoke all on function public.admin_confirm_own_package_rto_reattempt_manifest_pickup(
 uuid,uuid,bigint,text,text
) from public,anon;
grant execute on function public.admin_confirm_own_package_rto_reattempt_manifest_pickup(
 uuid,uuid,bigint,text,text
) to authenticated;

revoke all on function private.admin_list_own_package_rto_reattempts(text) from public,anon,authenticated;
grant execute on function private.admin_list_own_package_rto_reattempts(text) to authenticated;
create or replace function public.admin_list_own_package_rto_reattempts(p_order_id text)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_package_rto_reattempts($1) $$;
revoke all on function public.admin_list_own_package_rto_reattempts(text) from public,anon;
grant execute on function public.admin_list_own_package_rto_reattempts(text) to authenticated;

revoke all on function private.admin_list_own_package_rto_reattempt_manifests() from public,anon,authenticated;
grant execute on function private.admin_list_own_package_rto_reattempt_manifests() to authenticated;
create or replace function public.admin_list_own_package_rto_reattempt_manifests()
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_package_rto_reattempt_manifests() $$;
revoke all on function public.admin_list_own_package_rto_reattempt_manifests() from public,anon;
grant execute on function public.admin_list_own_package_rto_reattempt_manifests() to authenticated;

create or replace function private.guard_own_package_reattempt_tracking_reference()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 perform pg_advisory_xact_lock(hashtextextended(
   'own:package_reattempt_tracking:'||new.courier_id::text||':'||new.tracking_reference,0
 ));
 if exists(
   select 1 from own_business.order_shipment_packages p
   join own_business.order_shipments s on s.id=p.shipment_id
   where s.courier_id=new.courier_id and p.tracking_reference=new.tracking_reference
 ) or exists(
   select 1 from own_business.order_shipments s
   where s.courier_id=new.courier_id and s.tracking_reference=new.tracking_reference
 ) then
   raise exception 'Reattempt tracking reference is already assigned to this courier' using errcode='23505';
 end if;
 return new;
end $$;
revoke all on function private.guard_own_package_reattempt_tracking_reference() from public,anon,authenticated;
drop trigger if exists own_package_reattempt_tracking_guard on own_business.order_shipment_package_reattempts;
create trigger own_package_reattempt_tracking_guard before insert
on own_business.order_shipment_package_reattempts for each row
execute function private.guard_own_package_reattempt_tracking_reference();
