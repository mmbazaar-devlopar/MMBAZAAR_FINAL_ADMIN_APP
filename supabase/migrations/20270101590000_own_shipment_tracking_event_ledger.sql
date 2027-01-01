-- Append-only Own courier tracking event ledger. Events never mutate order lifecycle by themselves.
create table if not exists own_business.order_shipment_tracking_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  order_id text not null references own_business.orders(id) on delete restrict,
  shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
  courier_id uuid references own_business.couriers(id) on delete restrict,
  source text not null check(source in ('operator','webhook')),
  provider_event_id text,
  event_type text not null check(event_type in (
    'label_created','pickup_scheduled','picked_up','in_transit','out_for_delivery',
    'delivery_failed','delivery_exception','delivered','returned_to_origin','other'
  )),
  event_location text not null default '' check(length(event_location)<=180),
  description text not null default '' check(length(description)<=2000),
  provider_payload jsonb not null default '{}'::jsonb check(jsonb_typeof(provider_payload)='object'),
  occurred_at timestamptz not null,
  actor_id uuid references auth.users(id) on delete set null,
  recorded_at timestamptz not null default now(),
  check(source<>'webhook' or (courier_id is not null and nullif(btrim(provider_event_id),'') is not null))
);
create unique index if not exists own_shipment_tracking_provider_event_uidx
  on own_business.order_shipment_tracking_events(courier_id,provider_event_id)
  where source='webhook';
create index if not exists own_shipment_tracking_order_timeline_idx
  on own_business.order_shipment_tracking_events(order_id,occurred_at desc,id desc);
alter table own_business.order_shipment_tracking_events enable row level security;
revoke all on own_business.order_shipment_tracking_events from public,anon,authenticated;

create or replace function private.prevent_own_shipment_tracking_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Shipment tracking events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_shipment_tracking_event_mutation() from public,anon,authenticated;
drop trigger if exists own_shipment_tracking_events_immutable on own_business.order_shipment_tracking_events;
create trigger own_shipment_tracking_events_immutable before update or delete
on own_business.order_shipment_tracking_events for each row
execute function private.prevent_own_shipment_tracking_event_mutation();

create or replace function private.admin_record_own_shipment_tracking_event(
 p_request_id uuid,p_order_id text,p_expected_shipment_version bigint,p_event_type text,
 p_event_location text,p_description text,p_occurred_at timestamptz
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_shipment own_business.order_shipments%rowtype; v_existing own_business.order_shipment_tracking_events%rowtype;
 v_type text:=lower(btrim(coalesce(p_event_type,'')));
 v_location text:=btrim(coalesce(p_event_location,'')); v_description text:=btrim(coalesce(p_description,''));
 v_fingerprint text; v_event own_business.order_shipment_tracking_events%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null or
   p_expected_shipment_version is null or p_expected_shipment_version<1 or
   v_type not in ('label_created','pickup_scheduled','picked_up','in_transit','out_for_delivery',
     'delivery_failed','delivery_exception','delivered','returned_to_origin','other') or
   length(v_location)>180 or length(v_description) not between 1 and 2000 or p_occurred_at is null or
   p_occurred_at>now()+interval '5 minutes' then
   raise exception 'Shipment tracking event details are invalid' using errcode='22023';
 end if;
 select * into v_shipment from own_business.order_shipments where order_id=p_order_id for update;
 if not found then raise exception 'Own order shipment not found' using errcode='P0002'; end if;
 if v_shipment.version<>p_expected_shipment_version then
   raise exception 'Shipment changed; reload before recording tracking' using errcode='40001';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_expected_shipment_version::text,v_type,v_location,
   v_description,p_occurred_at::text,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:shipment_tracking_request:'||p_request_id::text,0));
 select * into v_existing from own_business.order_shipment_tracking_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Tracking request ID reused with different payload' using errcode='23505';
   end if;
   return jsonb_build_object('event_id',v_existing.id,'idempotent_replay',true);
 end if;
 insert into own_business.order_shipment_tracking_events(
   request_id,request_fingerprint,order_id,shipment_id,courier_id,source,event_type,
   event_location,description,provider_payload,occurred_at,actor_id
 ) values(p_request_id,v_fingerprint,p_order_id,v_shipment.id,v_shipment.courier_id,'operator',
   v_type,v_location,v_description,'{}'::jsonb,p_occurred_at,auth.uid())
 returning * into v_event;
 return jsonb_build_object('event_id',v_event.id,'idempotent_replay',false);
end $$;

-- This RPC is service-role only and is called exclusively by the HMAC-verifying Edge Function.
create or replace function private.admin_ingest_own_courier_tracking_event(
 p_request_id uuid,p_courier_code text,p_tracking_reference text,p_provider_event_id text,
 p_event_type text,p_event_location text,p_description text,p_occurred_at timestamptz,p_provider_payload jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_courier own_business.couriers%rowtype; v_shipment own_business.order_shipments%rowtype;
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
   raise exception 'Verified courier event payload is invalid' using errcode='22023';
 end if;
 select * into v_courier from own_business.couriers where courier_code=v_code;
 if not found then raise exception 'Courier code is not registered' using errcode='P0002'; end if;
 select * into v_shipment from own_business.order_shipments
 where courier_id=v_courier.id and carrier_type='courier' and tracking_reference=v_tracking
 order by created_at desc limit 1;
 if not found then raise exception 'Tracking reference is not linked to an Own courier shipment' using errcode='P0002'; end if;
 v_fingerprint:=md5(concat_ws('|',v_courier.id::text,v_tracking,v_provider_id,v_type,
   v_location,v_description,p_occurred_at::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_provider_event:'||v_courier.id::text||':'||v_provider_id,0));
 select * into v_existing from own_business.order_shipment_tracking_events
 where source='webhook' and courier_id=v_courier.id and provider_event_id=v_provider_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Provider event ID was reused with a different payload' using errcode='23505';
   end if;
   return jsonb_build_object('event_id',v_existing.id,'duplicate',true);
 end if;
 insert into own_business.order_shipment_tracking_events(
   request_id,request_fingerprint,order_id,shipment_id,courier_id,source,provider_event_id,
   event_type,event_location,description,provider_payload,occurred_at,actor_id
 ) values(p_request_id,v_fingerprint,v_shipment.order_id,v_shipment.id,v_courier.id,'webhook',
   v_provider_id,v_type,v_location,v_description,p_provider_payload,p_occurred_at,null)
 returning * into v_event;
 return jsonb_build_object('event_id',v_event.id,'duplicate',false);
end $$;

revoke all on function private.admin_record_own_shipment_tracking_event(uuid,text,bigint,text,text,text,timestamptz),
 private.admin_ingest_own_courier_tracking_event(uuid,text,text,text,text,text,text,timestamptz,jsonb)
from public,anon,authenticated;
grant execute on function private.admin_record_own_shipment_tracking_event(uuid,text,bigint,text,text,text,timestamptz)
to authenticated;
grant execute on function private.admin_ingest_own_courier_tracking_event(uuid,text,text,text,text,text,text,timestamptz,jsonb)
to service_role;

create or replace function private.admin_get_own_order_shipment(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own Business order not found' using errcode='P0002';
 end if;
 select jsonb_build_object(
  'shipment',(select jsonb_build_object(
    'shipment_id',s.id,'order_id',s.order_id,'carrier_type',s.carrier_type,'carrier_name',s.carrier_name,
    'carrier_contact',s.carrier_contact,'tracking_reference',s.tracking_reference,'tracking_url',s.tracking_url,
    'dispatch_note',s.dispatch_note,'dispatch_evidence_reference',s.dispatch_evidence_reference,
    'status',s.status,'version',s.version,'dispatched_at',s.dispatched_at,'delivered_at',s.delivered_at,
    'delivery_proof_reference',s.delivery_proof_reference,'received_by',s.received_by,'returned_at',s.returned_at,
    'courier_id',s.courier_id,'courier_coverage_id',s.courier_coverage_id,
    'courier_snapshot',s.courier_snapshot,'courier_coverage_snapshot',s.courier_coverage_snapshot
  ) from own_business.order_shipments s where s.order_id=p_order_id),
  'events',coalesce((select jsonb_agg(jsonb_build_object(
    'event_id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,'reason',e.reason,
    'payload',e.payload,'created_at',e.created_at)
    order by e.created_at desc,e.id desc) from own_business.order_shipment_events e
    where e.order_id=p_order_id),'[]'::jsonb),
  'attempts',coalesce((select jsonb_agg(jsonb_build_object(
    'attempt_id',a.id,'attempt_number',a.attempt_number,'outcome',a.outcome,
    'recipient_name',a.recipient_name,'receiver_phone',a.receiver_phone,'evidence_reference',a.evidence_reference,
    'note',a.note,'reason',a.reason,'actor_id',a.attempted_by,'attempted_at',a.attempted_at)
    order by a.attempted_at desc,a.attempt_number desc) from own_business.order_delivery_attempts a
    where a.order_id=p_order_id),'[]'::jsonb),
  'tracking_events',coalesce((select jsonb_agg(jsonb_build_object(
    'event_id',t.id,'source',t.source,'provider_event_id',t.provider_event_id,
    'event_type',t.event_type,'event_location',t.event_location,'description',t.description,
    'occurred_at',t.occurred_at,'recorded_at',t.recorded_at)
    order by t.occurred_at desc,t.id desc) from own_business.order_shipment_tracking_events t
    where t.order_id=p_order_id),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

create or replace function public.admin_record_own_shipment_tracking_event(
 p_request_id uuid,p_order_id text,p_expected_shipment_version bigint,p_event_type text,
 p_event_location text,p_description text,p_occurred_at timestamptz
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_shipment_tracking_event($1,$2,$3,$4,$5,$6,$7) $$;
revoke all on function public.admin_record_own_shipment_tracking_event(uuid,text,bigint,text,text,text,timestamptz)
from public,anon;
grant execute on function public.admin_record_own_shipment_tracking_event(uuid,text,bigint,text,text,text,timestamptz)
to authenticated;

create or replace function public.admin_ingest_own_courier_tracking_event(
 p_request_id uuid,p_courier_code text,p_tracking_reference text,p_provider_event_id text,
 p_event_type text,p_event_location text,p_description text,p_occurred_at timestamptz,p_provider_payload jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_ingest_own_courier_tracking_event($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;
revoke all on function public.admin_ingest_own_courier_tracking_event(uuid,text,text,text,text,text,text,timestamptz,jsonb)
from public,anon,authenticated;
grant execute on function public.admin_ingest_own_courier_tracking_event(uuid,text,text,text,text,text,text,timestamptz,jsonb)
to service_role;

comment on table own_business.order_shipment_tracking_events is
'Append-only Own courier tracking timeline. Provider events are accepted only through the HMAC-verifying Edge Function; tracking events never mutate order lifecycle or delivery proof.';
