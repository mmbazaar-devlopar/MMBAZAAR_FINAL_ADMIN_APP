-- Explicit package-to-order-item allocation for safe partial return and stock reconciliation.
create table if not exists own_business.order_shipment_package_items (
 id uuid primary key default gen_random_uuid(),
 package_id uuid not null references own_business.order_shipment_packages(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 order_item_id uuid not null references own_business.order_items(id) on delete restrict,
 product_id text not null references own_business.products(id) on delete restrict,
 product_title_snapshot text not null,
 quantity_snapshot integer not null check(quantity_snapshot>0),
 unit_price_snapshot numeric(14,2),
 created_by uuid references auth.users(id) on delete set null,
 updated_by uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 unique(package_id,order_item_id),
 check(unit_price_snapshot is null or unit_price_snapshot>=0)
);
create index if not exists own_shipment_package_items_order_idx
 on own_business.order_shipment_package_items(order_id,order_item_id,package_id);
alter table own_business.order_shipment_package_items enable row level security;
revoke all on own_business.order_shipment_package_items from public,anon,authenticated;

insert into own_business.order_shipment_package_items(
 package_id,order_id,order_item_id,product_id,product_title_snapshot,
 quantity_snapshot,unit_price_snapshot,created_by,updated_by
)
select p.id,p.order_id,oi.id,oi.product_id,oi.product_title_snapshot,
 oi.quantity_snapshot,oi.unit_price_snapshot,p.created_by,p.updated_by
from own_business.order_shipment_packages p
join own_business.order_items oi on oi.order_id=p.order_id
where p.package_number=1 and oi.quantity_snapshot is not null
 and not exists(select 1 from own_business.order_shipment_package_items pi where pi.package_id=p.id);

create table if not exists private.own_order_shipment_package_content_events (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
 package_id uuid not null references own_business.order_shipment_packages(id) on delete restrict,
 previous_snapshot jsonb not null check(jsonb_typeof(previous_snapshot)='array'),
 next_snapshot jsonb not null check(jsonb_typeof(next_snapshot)='array'),
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 actor_id uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table private.own_order_shipment_package_content_events enable row level security;
revoke all on private.own_order_shipment_package_content_events from public,anon,authenticated;
create or replace function private.prevent_own_package_content_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Package content allocation history is immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_package_content_event_mutation() from public,anon,authenticated;
drop trigger if exists own_package_content_events_immutable on private.own_order_shipment_package_content_events;
create trigger own_package_content_events_immutable before update or delete
on private.own_order_shipment_package_content_events for each row
execute function private.prevent_own_package_content_event_mutation();

create or replace function private.admin_set_own_order_package_contents(
 p_request_id uuid,p_order_id text,p_expected_shipment_version bigint,
 p_package_id uuid,p_items jsonb,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_shipment own_business.order_shipments%rowtype; v_package own_business.order_shipment_packages%rowtype;
 v_item jsonb; v_order_item own_business.order_items%rowtype; v_id uuid; v_quantity integer;
 v_previous jsonb; v_next jsonb:='[]'::jsonb; v_fingerprint text;
 v_existing private.own_order_shipment_package_content_events%rowtype;
 v_reason text:=btrim(coalesce(p_reason,''));
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null or
   p_expected_shipment_version is null or p_expected_shipment_version<1 or p_package_id is null or
   p_items is null or jsonb_typeof(p_items)<>'array' or jsonb_array_length(p_items) not between 1 and 50 or
   length(v_reason) not between 3 and 2000 then
   raise exception 'Package content allocation details are invalid' using errcode='22023';
 end if;
 if (select count(*) from (select value->>'order_item_id' from jsonb_array_elements(p_items) group by value->>'order_item_id') d)
    <> jsonb_array_length(p_items) then
   raise exception 'Duplicate order item in package allocation' using errcode='22023';
 end if;
 v_fingerprint:=md5(jsonb_build_object('order_id',p_order_id,'shipment_version',p_expected_shipment_version,
   'package_id',p_package_id,'items',p_items,'reason',v_reason,'actor',auth.uid())::text);
 perform pg_advisory_xact_lock(hashtextextended('own:package_contents:'||p_request_id::text,0));
 select * into v_existing from private.own_order_shipment_package_content_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Package content request ID reused with different details' using errcode='23505';
   end if;
   return jsonb_build_object('package_id',p_package_id,'idempotent_replay',true);
 end if;
 select * into v_shipment from own_business.order_shipments where order_id=p_order_id for update;
 if not found or v_shipment.status<>'prepared' or v_shipment.carrier_type<>'courier' or
   v_shipment.customer_consented_at is null or v_shipment.version<>p_expected_shipment_version then
   raise exception 'Package contents can only change on the current prepared, consented courier shipment' using errcode='40001';
 end if;
 if exists(select 1 from own_business.courier_manifest_items where shipment_id=v_shipment.id) then
   raise exception 'Package contents are locked after manifest membership' using errcode='55000';
 end if;
 select * into v_package from own_business.order_shipment_packages
 where id=p_package_id and shipment_id=v_shipment.id for update;
 if not found then raise exception 'Shipment package not found' using errcode='P0002'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'order_item_id',pi.order_item_id,'product_id',pi.product_id,'product_title',pi.product_title_snapshot,
   'quantity',pi.quantity_snapshot,'unit_price',pi.unit_price_snapshot)
   order by pi.order_item_id),'[]'::jsonb)
 into v_previous from own_business.order_shipment_package_items pi where pi.package_id=p_package_id;

 for v_item in select value from jsonb_array_elements(p_items) loop
   begin v_id:=(v_item->>'order_item_id')::uuid; exception when others then
     raise exception 'Package item order_item_id must be a UUID' using errcode='22023';
   end;
   v_quantity:=nullif(v_item->>'quantity','')::integer;
   if v_quantity is null or v_quantity<=0 then raise exception 'Package item quantity must be positive' using errcode='22023'; end if;
   select * into v_order_item from own_business.order_items
   where id=v_id and order_id=p_order_id;
   if not found or v_order_item.quantity_snapshot is null then
     raise exception 'Order item is missing or has no reliable quantity snapshot' using errcode='23514';
   end if;
   if v_quantity + coalesce((
     select sum(pi.quantity_snapshot) from own_business.order_shipment_package_items pi
     where pi.order_item_id=v_id and pi.package_id<>p_package_id
   ),0) > v_order_item.quantity_snapshot then
     raise exception 'Package allocation exceeds the ordered quantity for an order item' using errcode='23514';
   end if;
   v_next:=v_next||jsonb_build_array(jsonb_build_object(
     'order_item_id',v_order_item.id,'product_id',v_order_item.product_id,
     'product_title',v_order_item.product_title_snapshot,'quantity',v_quantity,
     'unit_price',v_order_item.unit_price_snapshot
   ));
 end loop;

 delete from own_business.order_shipment_package_items where package_id=p_package_id;
 update own_business.order_shipment_packages set version=version+1,
   updated_by=auth.uid(),updated_at=now() where id=p_package_id;
 for v_item in select value from jsonb_array_elements(v_next) loop
   insert into own_business.order_shipment_package_items(
     package_id,order_id,order_item_id,product_id,product_title_snapshot,
     quantity_snapshot,unit_price_snapshot,created_by,updated_by
   ) values(
     p_package_id,p_order_id,(v_item->>'order_item_id')::uuid,v_item->>'product_id',
     v_item->>'product_title',(v_item->>'quantity')::integer,
     nullif(v_item->>'unit_price','')::numeric,auth.uid(),auth.uid()
   );
 end loop;
 update own_business.order_shipments set version=version+1,updated_by=auth.uid(),updated_at=now()
 where id=v_shipment.id;
 insert into private.own_order_shipment_package_content_events(
   request_id,request_fingerprint,shipment_id,package_id,previous_snapshot,next_snapshot,reason,actor_id
 ) values(p_request_id,v_fingerprint,v_shipment.id,p_package_id,v_previous,v_next,v_reason,auth.uid());
 return jsonb_build_object('package_id',p_package_id,'item_count',jsonb_array_length(v_next));
end $$;

create or replace function private.admin_list_own_order_shipment_packages(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 select jsonb_build_object(
  'packages',coalesce((select jsonb_agg(jsonb_build_object(
    'package_id',p.id,'package_number',p.package_number,'package_label',p.package_label,
    'tracking_reference',p.tracking_reference,'weight_grams',p.weight_grams,
    'length_mm',p.length_mm,'width_mm',p.width_mm,'height_mm',p.height_mm,
    'status',p.status,'version',p.version,'delivered_at',p.delivered_at,
    'delivery_proof_reference',p.delivery_proof_reference,'received_by',p.received_by,
    'returned_at',p.returned_at,
    'items',coalesce((select jsonb_agg(jsonb_build_object(
      'order_item_id',pi.order_item_id,'product_id',pi.product_id,
      'product_title',pi.product_title_snapshot,'quantity',pi.quantity_snapshot,
      'unit_price',pi.unit_price_snapshot) order by pi.order_item_id)
      from own_business.order_shipment_package_items pi where pi.package_id=p.id),'[]'::jsonb),
    'attempts',coalesce((select jsonb_agg(jsonb_build_object(
      'attempt_id',a.id,'attempt_number',a.attempt_number,'outcome',a.outcome,
      'recipient_name',a.recipient_name,'evidence_reference',a.evidence_reference,
      'note',a.note,'reason',a.reason,'attempted_at',a.attempted_at)
      order by a.attempted_at desc,a.attempt_number desc)
      from own_business.order_shipment_package_attempts a where a.package_id=p.id),'[]'::jsonb)
   ) order by p.package_number) from own_business.order_shipment_packages p where p.order_id=p_order_id),'[]'::jsonb),
  'events',coalesce((select jsonb_agg(jsonb_build_object(
    'event_type',e.event_type,'reason',e.reason,'created_at',e.created_at)
    order by e.created_at desc) from private.own_order_shipment_package_events e
    join own_business.order_shipments s on s.id=e.shipment_id where s.order_id=p_order_id),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

-- Snapshot item allocations alongside package identities in each manifest.
alter table own_business.courier_manifest_items
 add column if not exists package_contents_snapshot jsonb not null default '[]'::jsonb;
create or replace function private.snapshot_own_courier_manifest_packages()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 select coalesce(jsonb_agg(jsonb_build_object(
   'package_id',p.id,'package_number',p.package_number,'package_label',p.package_label,
   'tracking_reference',p.tracking_reference,'weight_grams',p.weight_grams,
   'length_mm',p.length_mm,'width_mm',p.width_mm,'height_mm',p.height_mm,
   'items',coalesce((select jsonb_agg(jsonb_build_object(
     'order_item_id',pi.order_item_id,'product_id',pi.product_id,
     'product_title',pi.product_title_snapshot,'quantity',pi.quantity_snapshot,
     'unit_price',pi.unit_price_snapshot) order by pi.order_item_id)
     from own_business.order_shipment_package_items pi where pi.package_id=p.id),'[]'::jsonb)
 ) order by p.package_number),'[]'::jsonb)
 into new.packages_snapshot
 from own_business.order_shipment_packages p where p.shipment_id=new.shipment_id;
 new.package_contents_snapshot:=new.packages_snapshot;
 return new;
end $$;

create or replace function private.admin_create_own_courier_manifest(
 p_request_id uuid,p_courier_id uuid,p_route_code text,p_pickup_scheduled_at timestamptz,
 p_notes text,p_shipment_ids uuid[],p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_courier own_business.couriers%rowtype; v_manifest own_business.courier_manifests%rowtype;
 v_shipment own_business.order_shipments%rowtype; v_order_item own_business.order_items%rowtype;
 v_id uuid; v_fingerprint text; v_existing private.own_courier_manifest_events%rowtype;
 v_reason text:=btrim(coalesce(p_reason,'')); v_route text:=btrim(coalesce(p_route_code,''));
 v_notes text:=btrim(coalesce(p_notes,'')); v_item_total integer;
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
   -- Every order item must be fully allocated to one or more packages; no empty package may be manifested.
   if exists(select 1 from own_business.order_shipment_packages p
      where p.shipment_id=v_id and not exists(
        select 1 from own_business.order_shipment_package_items pi where pi.package_id=p.id
      )) then
     raise exception 'Every package must have assigned order items before manifest creation' using errcode='23514';
   end if;
   if exists(select 1 from own_business.order_items oi
      where oi.order_id=v_shipment.order_id and (
        oi.quantity_snapshot is null or
        coalesce((select sum(pi.quantity_snapshot) from own_business.order_shipment_package_items pi
          where pi.order_item_id=oi.id),0)<>oi.quantity_snapshot
      )) then
     raise exception 'Package item quantities must exactly reconcile to the original order quantities' using errcode='23514';
   end if;
   select * into v_order_item from own_business.order_items where order_id=v_shipment.order_id limit 1;
   insert into own_business.courier_manifest_items(
     manifest_id,shipment_id,order_id,shipment_version,tracking_reference,
     courier_snapshot,coverage_snapshot,destination_snapshot,customer_disclosure_snapshot
   ) values(
     v_manifest.id,v_shipment.id,v_shipment.order_id,v_shipment.version,v_shipment.tracking_reference,
     v_shipment.courier_snapshot,v_shipment.courier_coverage_snapshot,
     jsonb_build_object('district',(select delivery_district from own_business.orders where id=v_shipment.order_id),
       'area',(select delivery_area from own_business.orders where id=v_shipment.order_id),
       'postal_code',(select delivery_postal_code from own_business.orders where id=v_shipment.order_id)),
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

revoke all on function private.admin_set_own_order_package_contents(uuid,text,bigint,uuid,jsonb,text),
 private.admin_list_own_order_shipment_packages(text)
from public,anon,authenticated;
grant execute on function private.admin_set_own_order_package_contents(uuid,text,bigint,uuid,jsonb,text),
 private.admin_list_own_order_shipment_packages(text) to authenticated;

create or replace function public.admin_set_own_order_package_contents(
 p_request_id uuid,p_order_id text,p_expected_shipment_version bigint,
 p_package_id uuid,p_items jsonb,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_set_own_order_package_contents($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_list_own_order_shipment_packages(p_order_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_order_shipment_packages($1) $$;
revoke all on function public.admin_set_own_order_package_contents(uuid,text,bigint,uuid,jsonb,text),
 public.admin_list_own_order_shipment_packages(text) from public,anon;
grant execute on function public.admin_set_own_order_package_contents(uuid,text,bigint,uuid,jsonb,text),
 public.admin_list_own_order_shipment_packages(text) to authenticated;

comment on table own_business.order_shipment_package_items is
'Explicit immutable-at-manifest package contents mapping to canonical order items and original quantity/price snapshots; used for partial return and stock reconciliation.';
