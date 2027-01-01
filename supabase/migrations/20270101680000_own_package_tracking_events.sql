-- Associate operator and verified provider tracking events with individual packages.
alter table own_business.order_shipment_tracking_events
 add column if not exists package_id uuid references own_business.order_shipment_packages(id) on delete restrict;

create index if not exists own_shipment_tracking_package_idx
 on own_business.order_shipment_tracking_events(package_id,occurred_at desc)
 where package_id is not null;

create or replace function private.admin_ingest_own_courier_package_tracking_event(
 p_request_id uuid,p_courier_code text,p_tracking_reference text,p_provider_event_id text,
 p_event_type text,p_event_location text,p_description text,p_occurred_at timestamptz,p_provider_payload jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_courier own_business.couriers%rowtype; v_shipment own_business.order_shipments%rowtype;
 v_package own_business.order_shipment_packages%rowtype;
 v_existing own_business.order_shipment_tracking_events%rowtype; v_event own_business.order_shipment_tracking_events%rowtype;
 v_type text:=lower(btrim(coalesce(p_event_type,''))); v_code text:=upper(btrim(coalesce(p_courier_code,'')));
 v_tracking text:=btrim(coalesce(p_tracking_reference,'')); v_provider_id text:=btrim(coalesce(p_provider_event_id,''));
 v_location text:=btrim(coalesce(p_event_location,'')); v_description text:=btrim(coalesce(p_description,''));
 v_fingerprint text;
begin
 if coalesce(current_setting('request.jwt.claim.role',true),'')<>'service_role' then
   raise exception 'Verified courier webhook service role required' using errcode='42501';
 end if;
 if p_request_id is null or v_code !~ '^[A-Z0-9][A-Z0-9_-]{1,29}$' or
   length(v_tracking) not between 1 and 160 or length(v_provider_id) not between 1 and 180 or
   v_type not in ('label_created','pickup_scheduled','picked_up','in_transit','out_for_delivery',
     'delivery_failed','delivery_exception','delivered','returned_to_origin','other') or
   length(v_location)>180 or length(v_description) not between 1 and 2000 or
   p_occurred_at is null or p_occurred_at>now()+interval '5 minutes' or
   p_provider_payload is null or jsonb_typeof(p_provider_payload)<>'object' then
   raise exception 'Verified courier package event payload is invalid' using errcode='22023';
 end if;
 select * into v_courier from own_business.couriers where courier_code=v_code;
 if not found then raise exception 'Courier code is not registered' using errcode='P0002'; end if;
 select s.* into v_shipment
 from own_business.order_shipments s
 join own_business.order_shipment_packages p on p.shipment_id=s.id
 where s.courier_id=v_courier.id and s.carrier_type='courier' and p.tracking_reference=v_tracking
 order by s.created_at desc limit 1;
 if not found then raise exception 'Package tracking reference is not linked to an Own courier shipment' using errcode='P0002'; end if;
 select * into v_package from own_business.order_shipment_packages
 where shipment_id=v_shipment.id and tracking_reference=v_tracking;
 v_fingerprint:=md5(concat_ws('|',v_courier.id::text,v_package.id::text,v_tracking,v_provider_id,v_type,
   v_location,v_description,p_occurred_at::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_provider_event:'||v_courier.id::text||':'||v_provider_id,0));
 select * into v_existing from own_business.order_shipment_tracking_events
 where source='webhook' and courier_id=v_courier.id and provider_event_id=v_provider_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Provider event ID was reused with a different payload' using errcode='23505';
   end if;
   return jsonb_build_object('event_id',v_existing.id,'package_id',v_existing.package_id,'duplicate',true);
 end if;
 insert into own_business.order_shipment_tracking_events(
   request_id,request_fingerprint,order_id,shipment_id,package_id,courier_id,source,provider_event_id,
   event_type,event_location,description,provider_payload,occurred_at,actor_id
 ) values(p_request_id,v_fingerprint,v_shipment.order_id,v_shipment.id,v_package.id,v_courier.id,'webhook',
   v_provider_id,v_type,v_location,v_description,p_provider_payload,p_occurred_at,null)
 returning * into v_event;
 return jsonb_build_object('event_id',v_event.id,'package_id',v_package.id,'duplicate',false);
end $$;

create or replace function private.admin_record_own_package_tracking_event(
 p_request_id uuid,p_order_id text,p_package_id uuid,p_expected_package_version bigint,
 p_event_type text,p_event_location text,p_description text,p_occurred_at timestamptz
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_shipment own_business.order_shipments%rowtype; v_package own_business.order_shipment_packages%rowtype;
 v_existing own_business.order_shipment_tracking_events%rowtype; v_event own_business.order_shipment_tracking_events%rowtype;
 v_type text:=lower(btrim(coalesce(p_event_type,'')));
 v_location text:=btrim(coalesce(p_event_location,'')); v_description text:=btrim(coalesce(p_description,''));
 v_fingerprint text;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_package_id is null or p_expected_package_version is null or p_expected_package_version<1 or
   v_type not in ('label_created','pickup_scheduled','picked_up','in_transit','out_for_delivery',
     'delivery_failed','delivery_exception','delivered','returned_to_origin','other') or
   length(v_location)>180 or length(v_description) not between 1 and 2000 or p_occurred_at is null or
   p_occurred_at>now()+interval '5 minutes' then
   raise exception 'Package tracking event details are invalid' using errcode='22023';
 end if;
 select * into v_package from own_business.order_shipment_packages
 where id=p_package_id and order_id=p_order_id for update;
 if not found then raise exception 'Own shipment package not found' using errcode='P0002'; end if;
 if v_package.version<>p_expected_package_version then
   raise exception 'Package changed; refresh before recording tracking' using errcode='40001';
 end if;
 select * into v_shipment from own_business.order_shipments where id=v_package.shipment_id for share;
 if not found then raise exception 'Package shipment not found' using errcode='P0002'; end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_package_id::text,p_expected_package_version::text,
   v_type,v_location,v_description,p_occurred_at::text,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:package_tracking_request:'||p_request_id::text,0));
 select * into v_existing from own_business.order_shipment_tracking_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Package tracking request ID reused with different payload' using errcode='23505';
   end if;
   return jsonb_build_object('event_id',v_existing.id,'idempotent_replay',true);
 end if;
 insert into own_business.order_shipment_tracking_events(
   request_id,request_fingerprint,order_id,shipment_id,package_id,courier_id,source,event_type,
   event_location,description,provider_payload,occurred_at,actor_id
 ) values(p_request_id,p_order_id,v_shipment.id,v_package.id,v_shipment.courier_id,'operator',
   v_type,v_location,v_description,'{}'::jsonb,p_occurred_at,auth.uid())
 returning * into v_event;
 return jsonb_build_object('event_id',v_event.id,'idempotent_replay',false);
end $$;

create or replace function private.admin_list_own_order_shipment_tracking_events(p_order_id text)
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
   'event_id',t.id,'package_id',t.package_id,'package_number',p.package_number,
   'package_label',p.package_label,'source',t.source,'provider_event_id',t.provider_event_id,
   'event_type',t.event_type,'event_location',t.event_location,'description',t.description,
   'occurred_at',t.occurred_at,'recorded_at',t.recorded_at
 ) order by t.occurred_at desc,t.id desc),'[]'::jsonb)
 into v_rows
 from own_business.order_shipment_tracking_events t
 left join own_business.order_shipment_packages p on p.id=t.package_id
 where t.order_id=p_order_id;
 return jsonb_build_object('events',v_rows);
end $$;

revoke all on function private.admin_ingest_own_courier_package_tracking_event(uuid,text,text,text,text,text,text,timestamptz,jsonb),
 private.admin_record_own_package_tracking_event(uuid,text,uuid,bigint,text,text,text,timestamptz),
 private.admin_list_own_order_shipment_tracking_events(text)
from public,anon,authenticated;
grant execute on function private.admin_ingest_own_courier_package_tracking_event(uuid,text,text,text,text,text,text,timestamptz,jsonb)
to service_role;
grant execute on function private.admin_record_own_package_tracking_event(uuid,text,uuid,bigint,text,text,text,timestamptz),
 private.admin_list_own_order_shipment_tracking_events(text) to authenticated;

create or replace function public.admin_record_own_package_tracking_event(
 p_request_id uuid,p_order_id text,p_package_id uuid,p_expected_package_version bigint,
 p_event_type text,p_event_location text,p_description text,p_occurred_at timestamptz
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_package_tracking_event($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_list_own_order_shipment_tracking_events(p_order_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_order_shipment_tracking_events($1) $$;
revoke all on function public.admin_record_own_package_tracking_event(uuid,text,uuid,bigint,text,text,text,timestamptz),
 public.admin_list_own_order_shipment_tracking_events(text) from public,anon;
grant execute on function public.admin_record_own_package_tracking_event(uuid,text,uuid,bigint,text,text,text,timestamptz),
 public.admin_list_own_order_shipment_tracking_events(text) to authenticated;
