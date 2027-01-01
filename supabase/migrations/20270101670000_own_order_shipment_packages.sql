-- Add immutable package identities under the existing order-level shipment header.
create table if not exists own_business.order_shipment_packages (
 id uuid primary key default gen_random_uuid(),
 shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 package_number integer not null check(package_number between 1 and 20),
 package_label text not null check(length(btrim(package_label)) between 1 and 120),
 tracking_reference text not null default '' check(length(tracking_reference)<=160),
 weight_grams integer check(weight_grams is null or weight_grams>0),
 length_mm integer check(length_mm is null or length_mm>0),
 width_mm integer check(width_mm is null or width_mm>0),
 height_mm integer check(height_mm is null or height_mm>0),
 status text not null default 'prepared' check(status in ('prepared','dispatched','delivered','returned_to_origin')),
 delivered_at timestamptz,
 delivery_proof_reference text not null default '',
 received_by text not null default '',
 returned_at timestamptz,
 version bigint not null default 1 check(version>0),
 created_by uuid references auth.users(id) on delete set null,
 updated_by uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 unique(shipment_id,package_number),
 check(status<>'delivered' or (delivered_at is not null and length(btrim(delivery_proof_reference))>0 and length(btrim(received_by))>0))
);
drop index if exists own_business.own_shipment_package_tracking_reference_uidx;
create unique index own_shipment_package_tracking_reference_uidx
 on own_business.order_shipment_packages(shipment_id,tracking_reference)
 where tracking_reference<>'';
create index if not exists own_shipment_packages_order_idx
 on own_business.order_shipment_packages(order_id,shipment_id,package_number);
alter table own_business.order_shipment_packages enable row level security;
revoke all on own_business.order_shipment_packages from public,anon,authenticated;

insert into own_business.order_shipment_packages(
 shipment_id,order_id,package_number,package_label,tracking_reference,status,
 delivered_at,delivery_proof_reference,received_by,returned_at,created_by,updated_by
)
select s.id,s.order_id,1,'Package 1',coalesce(s.tracking_reference,''),s.status,
 s.delivered_at,coalesce(s.delivery_proof_reference,''),coalesce(s.received_by,''),
 s.returned_at,s.created_by,s.updated_by
from own_business.order_shipments s
where not exists(select 1 from own_business.order_shipment_packages p where p.shipment_id=s.id);

create table if not exists private.own_order_shipment_package_events (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
 package_id uuid references own_business.order_shipment_packages(id) on delete restrict,
 event_type text not null check(event_type in ('packages_added','package_dispatched','package_delivered','package_returned')),
 previous_snapshot jsonb,
 next_snapshot jsonb not null check(jsonb_typeof(next_snapshot)='object'),
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 actor_id uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now()
);
alter table private.own_order_shipment_package_events enable row level security;
revoke all on private.own_order_shipment_package_events from public,anon,authenticated;
create or replace function private.prevent_own_shipment_package_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Shipment package events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_shipment_package_event_mutation() from public,anon,authenticated;
drop trigger if exists own_shipment_package_events_immutable on private.own_order_shipment_package_events;
create trigger own_shipment_package_events_immutable before update or delete
on private.own_order_shipment_package_events for each row
execute function private.prevent_own_shipment_package_event_mutation();

create or replace function private.admin_add_own_order_shipment_packages(
 p_request_id uuid,p_order_id text,p_expected_shipment_version bigint,p_packages jsonb,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_shipment own_business.order_shipments%rowtype; v_existing private.own_order_shipment_package_events%rowtype;
 v_item jsonb; v_package_ids uuid[]:=array[]::uuid[]; v_package_id uuid; v_package_number integer;
 v_label text; v_tracking text; v_weight integer; v_length integer; v_width integer; v_height integer;
 v_reason text:=btrim(coalesce(p_reason,'')); v_fingerprint text; v_count integer:=0;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null or
   p_expected_shipment_version is null or p_expected_shipment_version<1 or
   p_packages is null or jsonb_typeof(p_packages)<>'array' or
   jsonb_array_length(p_packages) not between 1 and 19 or length(v_reason) not between 3 and 2000 then
   raise exception 'Shipment package details are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(jsonb_build_object('order_id',p_order_id,'shipment_version',p_expected_shipment_version,
   'packages',p_packages,'reason',v_reason,'actor_id',auth.uid())::text);
 perform pg_advisory_xact_lock(hashtextextended('own:shipment_packages:'||p_request_id::text,0));
 select * into v_existing from private.own_order_shipment_package_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Package request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('idempotent_replay',true,'shipment_id',v_existing.shipment_id);
 end if;
 select * into v_shipment from own_business.order_shipments where order_id=p_order_id for update;
 if not found or v_shipment.status<>'prepared' or v_shipment.carrier_type<>'courier' or
   v_shipment.customer_consented_at is null or v_shipment.version<>p_expected_shipment_version then
   raise exception 'Only a prepared, consented courier shipment at the expected version can add packages' using errcode='40001';
 end if;
 select coalesce(max(package_number),0) into v_package_number
 from own_business.order_shipment_packages where shipment_id=v_shipment.id;
 if v_package_number+jsonb_array_length(p_packages)>20 then
   raise exception 'Shipment package limit is 20' using errcode='22023';
 end if;
 for v_item in select value from jsonb_array_elements(p_packages) loop
   v_count:=v_count+1;
   v_label:=btrim(coalesce(v_item->>'package_label',''));
   v_tracking:=btrim(coalesce(v_item->>'tracking_reference',''));
   v_weight:=nullif(v_item->>'weight_grams','')::integer;
   v_length:=nullif(v_item->>'length_mm','')::integer;
   v_width:=nullif(v_item->>'width_mm','')::integer;
   v_height:=nullif(v_item->>'height_mm','')::integer;
   if length(v_label) not between 1 and 120 or length(v_tracking) not between 1 and 160 or
     (v_weight is not null and v_weight<=0) or (v_length is not null and v_length<=0) or
     (v_width is not null and v_width<=0) or (v_height is not null and v_height<=0) then
     raise exception 'Package label, tracking reference or dimensions are invalid' using errcode='22023';
   end if;
   if v_tracking<>'' and exists(select 1 from own_business.order_shipment_packages where shipment_id=v_shipment.id and tracking_reference=v_tracking) then
     raise exception 'Package tracking reference is already assigned' using errcode='23505';
   end if;
   insert into own_business.order_shipment_packages(
     shipment_id,order_id,package_number,package_label,tracking_reference,
     weight_grams,length_mm,width_mm,height_mm,created_by,updated_by
   ) values(v_shipment.id,p_order_id,v_package_number+v_count,v_label,v_tracking,
     v_weight,v_length,v_width,v_height,auth.uid(),auth.uid())
   returning id into v_package_id;
   v_package_ids:=array_append(v_package_ids,v_package_id);
 end loop;
 update own_business.order_shipments set version=version+1,updated_by=auth.uid(),updated_at=now()
 where id=v_shipment.id;
 insert into private.own_order_shipment_package_events(
   request_id,request_fingerprint,shipment_id,event_type,next_snapshot,reason,actor_id
 ) values(p_request_id,v_fingerprint,v_shipment.id,'packages_added',
   jsonb_build_object('package_ids',to_jsonb(v_package_ids),'package_count',v_count,
     'package_numbers',to_jsonb(array(select p.package_number from own_business.order_shipment_packages p where p.id=any(v_package_ids) order by p.package_number))),
   v_reason,auth.uid());
 return jsonb_build_object('shipment_id',v_shipment.id,'package_ids',to_jsonb(v_package_ids),'package_count',v_count);
end $$;

create or replace function private.admin_list_own_order_shipment_packages(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select jsonb_build_object(
  'packages',coalesce((select jsonb_agg(jsonb_build_object(
    'package_id',p.id,'package_number',p.package_number,'package_label',p.package_label,
    'tracking_reference',p.tracking_reference,'weight_grams',p.weight_grams,
    'length_mm',p.length_mm,'width_mm',p.width_mm,'height_mm',p.height_mm,
    'status',p.status,'version',p.version,'delivered_at',p.delivered_at,
    'delivery_proof_reference',p.delivery_proof_reference,'received_by',p.received_by,
    'returned_at',p.returned_at)
    order by p.package_number) from own_business.order_shipment_packages p where p.order_id=p_order_id),'[]'::jsonb),
  'events',coalesce((select jsonb_agg(jsonb_build_object(
    'event_type',e.event_type,'reason',e.reason,'created_at',e.created_at)
    order by e.created_at desc) from private.own_order_shipment_package_events e
    join own_business.order_shipments s on s.id=e.shipment_id where s.order_id=p_order_id),'[]'::jsonb)
 ) into v_result;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 return v_result;
end $$;

-- Mirror order-level dispatch/terminal states onto package rows; later package-level attempts can diverge them.
create or replace function private.sync_own_shipment_package_header_status()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_event_id uuid;
begin
 if new.status is distinct from old.status and new.status in ('dispatched','delivered','returned_to_origin') then
   update own_business.order_shipment_packages set status=new.status,
     delivered_at=case when new.status='delivered' then coalesce(new.delivered_at,now()) else delivered_at end,
     delivery_proof_reference=case when new.status='delivered' then coalesce(new.delivery_proof_reference,'') else delivery_proof_reference end,
     received_by=case when new.status='delivered' then coalesce(new.received_by,'') else received_by end,
     returned_at=case when new.status='returned_to_origin' then coalesce(new.returned_at,now()) else returned_at end,
     version=version+1,updated_by=auth.uid(),updated_at=now()
   where shipment_id=new.id and status in ('prepared','dispatched');
 end if;
 return new;
end $$;
revoke all on function private.sync_own_shipment_package_header_status() from public,anon,authenticated;
drop trigger if exists own_shipment_package_header_status_sync on own_business.order_shipments;
create trigger own_shipment_package_header_status_sync
after update of status on own_business.order_shipments
for each row execute function private.sync_own_shipment_package_header_status();

alter table own_business.courier_manifest_items
 add column if not exists packages_snapshot jsonb not null default '[]'::jsonb;

create or replace function private.admin_list_own_courier_manifests()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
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
     'packages_snapshot',i.packages_snapshot,
     'customer_disclosure_snapshot',i.customer_disclosure_snapshot)
     order by i.order_id) from own_business.courier_manifest_items i where i.manifest_id=m.id),'[]'::jsonb),
   'events',coalesce((select jsonb_agg(jsonb_build_object(
     'event_type',e.event_type,'reason',e.reason,'created_at',e.created_at)
     order by e.created_at,e.id) from private.own_courier_manifest_events e where e.manifest_id=m.id),'[]'::jsonb)
 ) order by m.created_at desc),'[]'::jsonb) into v_result
 from own_business.courier_manifests m;
 return jsonb_build_object('manifests',v_result);
end $;


create or replace function private.snapshot_own_courier_manifest_packages()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 select coalesce(jsonb_agg(jsonb_build_object(
   'package_id',p.id,'package_number',p.package_number,'package_label',p.package_label,
   'tracking_reference',p.tracking_reference,'weight_grams',p.weight_grams,
   'length_mm',p.length_mm,'width_mm',p.width_mm,'height_mm',p.height_mm
 ) order by p.package_number),'[]'::jsonb)
 into new.packages_snapshot
 from own_business.order_shipment_packages p where p.shipment_id=new.shipment_id;
 return new;
end $$;
revoke all on function private.snapshot_own_courier_manifest_packages() from public,anon,authenticated;
drop trigger if exists own_courier_manifest_package_snapshot on own_business.courier_manifest_items;
create trigger own_courier_manifest_package_snapshot
before insert on own_business.courier_manifest_items
for each row execute function private.snapshot_own_courier_manifest_packages();

revoke all on function private.admin_add_own_order_shipment_packages(uuid,text,bigint,jsonb,text),
 private.admin_list_own_order_shipment_packages(text) from public,anon,authenticated;
grant execute on function private.admin_add_own_order_shipment_packages(uuid,text,bigint,jsonb,text),
 private.admin_list_own_order_shipment_packages(text) to authenticated;

create or replace function public.admin_add_own_order_shipment_packages(
 p_request_id uuid,p_order_id text,p_expected_shipment_version bigint,p_packages jsonb,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_add_own_order_shipment_packages($1,$2,$3,$4,$5) $$;
create or replace function public.admin_list_own_order_shipment_packages(p_order_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_order_shipment_packages($1) $$;

revoke all on function public.admin_add_own_order_shipment_packages(uuid,text,bigint,jsonb,text),
 public.admin_list_own_order_shipment_packages(text) from public,anon;
grant execute on function public.admin_add_own_order_shipment_packages(uuid,text,bigint,jsonb,text),
 public.admin_list_own_order_shipment_packages(text) to authenticated;

comment on table own_business.order_shipment_packages is
'Package-level tracking identities under a single Own order shipment header. Header stock consumption remains once per order; package delivery attempts are recorded separately.';
