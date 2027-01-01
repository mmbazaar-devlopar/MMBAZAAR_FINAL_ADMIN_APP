-- Reattempt transport lifecycle is independent from the original package row and order lifecycle.
alter table own_business.order_shipment_package_reattempts
 add column if not exists dispatched_at timestamptz,
 add column if not exists dispatch_reference text,
 add column if not exists dispatched_by uuid references auth.users(id) on delete restrict,
 add column if not exists delivered_at timestamptz,
 add column if not exists delivery_proof_reference text,
 add column if not exists received_by text,
 add column if not exists returned_at timestamptz;

alter table own_business.order_shipment_package_reattempts
 drop constraint if exists order_shipment_package_reattempts_status_check;
alter table own_business.order_shipment_package_reattempts
 add constraint order_shipment_package_reattempts_status_check
 check(status in ('prepared','pickup_confirmed','dispatched','delivered','returned_to_origin'));
alter table own_business.order_shipment_package_reattempts
 drop constraint if exists order_shipment_package_reattempts_check;
alter table own_business.order_shipment_package_reattempts
 add constraint own_package_reattempt_lifecycle_evidence_check check(
   (status='prepared' and pickup_confirmed_at is null and pickup_confirmation_reference is null
       and pickup_confirmed_by is null and dispatched_at is null and dispatch_reference is null
       and dispatched_by is null and delivered_at is null and delivery_proof_reference is null
       and received_by is null and returned_at is null)
   or (status='pickup_confirmed' and pickup_confirmed_at is not null and nullif(btrim(pickup_confirmation_reference),'') is not null
       and pickup_confirmed_by is not null and dispatched_at is null and dispatch_reference is null
       and dispatched_by is null and delivered_at is null and delivery_proof_reference is null
       and received_by is null and returned_at is null)
   or (status='dispatched' and pickup_confirmed_at is not null and dispatched_at is not null
       and nullif(btrim(dispatch_reference),'') is not null and dispatched_by is not null
       and delivered_at is null and returned_at is null)
   or (status='delivered' and pickup_confirmed_at is not null and dispatched_at is not null
       and delivered_at is not null and nullif(btrim(delivery_proof_reference),'') is not null
       and nullif(btrim(received_by),'') is not null and returned_at is null)
   or (status='returned_to_origin' and pickup_confirmed_at is not null and dispatched_at is not null
       and returned_at is not null and delivered_at is null)
 );
drop index if exists own_business.own_package_reattempt_active_uidx;
create unique index own_package_reattempt_active_uidx
 on own_business.order_shipment_package_reattempts(package_id)
 where status in ('prepared','pickup_confirmed','dispatched','delivered');

alter table private.own_package_reattempt_events
 drop constraint if exists own_package_reattempt_events_event_type_check;
alter table private.own_package_reattempt_events
 add constraint own_package_reattempt_events_event_type_check
 check(event_type in ('reattempt_prepared','pickup_confirmed','dispatch_confirmed','delivery_attempt_recorded','delivered','returned_to_origin'));

alter table own_business.order_shipment_tracking_events
 add column if not exists package_reattempt_id uuid
 references own_business.order_shipment_package_reattempts(id) on delete restrict;
create index if not exists own_shipment_tracking_reattempt_idx
 on own_business.order_shipment_tracking_events(package_reattempt_id,occurred_at desc)
 where package_reattempt_id is not null;

create table if not exists own_business.order_shipment_package_reattempt_attempts (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 reattempt_id uuid not null references own_business.order_shipment_package_reattempts(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 attempt_number integer not null check(attempt_number>0),
 outcome text not null check(outcome in ('delivered','failed','recipient_unavailable','address_issue','refused','return_to_origin')),
 recipient_name text not null default '',
 receiver_phone text not null default '',
 evidence_reference text not null default '',
 note text not null default '',
 reason text not null check(length(btrim(reason)) between 1 and 2000),
 attempted_by uuid not null references auth.users(id) on delete restrict,
 attempted_at timestamptz not null default now(),
 unique(reattempt_id,attempt_number),
 check(outcome<>'delivered' or (length(btrim(recipient_name))>0 and length(btrim(evidence_reference))>0))
);
create index if not exists own_package_reattempt_attempts_order_idx
 on own_business.order_shipment_package_reattempt_attempts(order_id,attempted_at desc,id desc);
alter table own_business.order_shipment_package_reattempt_attempts enable row level security;
revoke all on own_business.order_shipment_package_reattempt_attempts from public,anon,authenticated;
create or replace function private.prevent_own_package_reattempt_attempt_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Package reattempt delivery attempts are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_package_reattempt_attempt_mutation() from public,anon,authenticated;
drop trigger if exists own_package_reattempt_attempts_immutable on own_business.order_shipment_package_reattempt_attempts;
create trigger own_package_reattempt_attempts_immutable before update or delete
on own_business.order_shipment_package_reattempt_attempts for each row
execute function private.prevent_own_package_reattempt_attempt_mutation();

create or replace function private.prevent_own_package_reattempt_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_allowed boolean:=false;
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
    or new.created_at is distinct from old.created_at then
   raise exception 'Package reattempt snapshots are immutable' using errcode='55000';
 end if;
 if old.status='prepared' and new.status='pickup_confirmed' then
   v_allowed:=new.version=old.version+1 and new.pickup_confirmed_at is not null
     and nullif(btrim(new.pickup_confirmation_reference),'') is not null and new.pickup_confirmed_by is not null;
 elsif old.status='pickup_confirmed' and new.status='dispatched' then
   v_allowed:=new.version=old.version+1 and new.pickup_confirmed_at=old.pickup_confirmed_at
     and new.pickup_confirmation_reference=old.pickup_confirmation_reference
     and new.pickup_confirmed_by=old.pickup_confirmed_by
     and new.dispatched_at is not null and nullif(btrim(new.dispatch_reference),'') is not null
     and new.dispatched_by is not null;
 elsif old.status='dispatched' and new.status='dispatched' then
   v_allowed:=new.version=old.version+1 and new.pickup_confirmed_at=old.pickup_confirmed_at
     and new.dispatched_at=old.dispatched_at and new.dispatch_reference=old.dispatch_reference
     and new.dispatched_by=old.dispatched_by and new.delivered_at is null and new.returned_at is null;
 elsif old.status='dispatched' and new.status='delivered' then
   v_allowed:=new.version=old.version+1 and new.pickup_confirmed_at=old.pickup_confirmed_at
     and new.dispatched_at=old.dispatched_at and new.dispatch_reference=old.dispatch_reference
     and new.dispatched_by=old.dispatched_by and new.delivered_at is not null
     and nullif(btrim(new.delivery_proof_reference),'') is not null
     and nullif(btrim(new.received_by),'') is not null;
 elsif old.status='dispatched' and new.status='returned_to_origin' then
   v_allowed:=new.version=old.version+1 and new.pickup_confirmed_at=old.pickup_confirmed_at
     and new.dispatched_at=old.dispatched_at and new.dispatch_reference=old.dispatch_reference
     and new.dispatched_by=old.dispatched_by and new.returned_at is not null and new.delivered_at is null;
 end if;
 if not v_allowed then
   raise exception 'Only controlled package reattempt lifecycle transitions are permitted' using errcode='55000';
 end if;
 return new;
end $$;

create or replace function private.prevent_own_package_return_after_reattempt()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if exists(
   select 1 from own_business.order_shipment_package_reattempts r
   where r.package_id=new.package_id and r.status in ('prepared','pickup_confirmed','dispatched','delivered')
 ) then
   raise exception 'Package RTO return intake is unavailable while a courier reattempt is active or delivered' using errcode='23514';
 end if;
 return new;
end $$;

create or replace function private.admin_ingest_own_courier_package_tracking_event(
 p_request_id uuid,p_courier_code text,p_tracking_reference text,p_provider_event_id text,
 p_event_type text,p_event_location text,p_description text,p_occurred_at timestamptz,p_provider_payload jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_courier own_business.couriers%rowtype;
 v_shipment own_business.order_shipments%rowtype;
 v_package own_business.order_shipment_packages%rowtype;
 v_reattempt own_business.order_shipment_package_reattempts%rowtype;
 v_reattempt_id uuid;
 v_existing own_business.order_shipment_tracking_events%rowtype;
 v_event own_business.order_shipment_tracking_events%rowtype;
 v_type text:=lower(btrim(coalesce(p_event_type,'')));
 v_code text:=upper(btrim(coalesce(p_courier_code,'')));
 v_tracking text:=btrim(coalesce(p_tracking_reference,''));
 v_provider_id text:=btrim(coalesce(p_provider_event_id,''));
 v_location text:=btrim(coalesce(p_event_location,''));
 v_description text:=btrim(coalesce(p_description,''));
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
 select * into v_reattempt
 from own_business.order_shipment_package_reattempts r
 where r.courier_id=v_courier.id and r.tracking_reference=v_tracking
   and r.status in ('prepared','pickup_confirmed','dispatched','delivered','returned_to_origin')
 order by r.created_at desc,r.id desc limit 1;
 if found then
   v_reattempt_id:=v_reattempt.id;
   select * into v_shipment from own_business.order_shipments where id=v_reattempt.shipment_id;
   select * into v_package from own_business.order_shipment_packages where id=v_reattempt.package_id;
 else
   select s.* into v_shipment
   from own_business.order_shipments s
   join own_business.order_shipment_packages p on p.shipment_id=s.id
   where s.courier_id=v_courier.id and s.carrier_type='courier' and p.tracking_reference=v_tracking
   order by s.created_at desc limit 1;
   if not found then raise exception 'Package tracking reference is not linked to an Own courier shipment or reattempt' using errcode='P0002'; end if;
   select * into v_package from own_business.order_shipment_packages
   where shipment_id=v_shipment.id and tracking_reference=v_tracking;
 end if;
 v_fingerprint:=md5(concat_ws('|',v_courier.id::text,coalesce(v_reattempt_id::text,v_package.id::text),
   v_tracking,v_provider_id,v_type,v_location,v_description,p_occurred_at::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_provider_event:'||v_courier.id::text||':'||v_provider_id,0));
 select * into v_existing from own_business.order_shipment_tracking_events
 where source='webhook' and courier_id=v_courier.id and provider_event_id=v_provider_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Provider event ID was reused with a different payload' using errcode='23505';
   end if;
   return jsonb_build_object('event_id',v_existing.id,'package_id',v_existing.package_id,
     'package_reattempt_id',v_existing.package_reattempt_id,'duplicate',true);
 end if;
 insert into own_business.order_shipment_tracking_events(
   request_id,request_fingerprint,order_id,shipment_id,package_id,package_reattempt_id,
   courier_id,source,provider_event_id,event_type,event_location,description,
   provider_payload,occurred_at,actor_id
 ) values(
   p_request_id,v_fingerprint,v_shipment.order_id,v_shipment.id,v_package.id,v_reattempt_id,
   v_courier.id,'webhook',v_provider_id,v_type,v_location,v_description,
   p_provider_payload,p_occurred_at,null
 ) returning * into v_event;
 return jsonb_build_object('event_id',v_event.id,'package_id',v_event.package_id,
   'package_reattempt_id',v_event.package_reattempt_id,'duplicate',false);
end $$;

create or replace function private.admin_record_own_package_reattempt_tracking_event(
 p_request_id uuid,p_order_id text,p_reattempt_id uuid,p_expected_version bigint,
 p_event_type text,p_event_location text,p_description text,p_occurred_at timestamptz
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_reattempt own_business.order_shipment_package_reattempts%rowtype;
 v_existing own_business.order_shipment_tracking_events%rowtype;
 v_event own_business.order_shipment_tracking_events%rowtype;
 v_type text:=lower(btrim(coalesce(p_event_type,'')));
 v_location text:=btrim(coalesce(p_event_location,''));
 v_description text:=btrim(coalesce(p_description,''));
 v_fingerprint text;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_reattempt_id is null or p_expected_version is null or p_expected_version<1
   or v_type not in ('label_created','pickup_scheduled','picked_up','in_transit','out_for_delivery',
     'delivery_failed','delivery_exception','delivered','returned_to_origin','other')
   or length(v_location)>180 or length(v_description) not between 1 and 2000
   or p_occurred_at is null or p_occurred_at>now()+interval '5 minutes' then
   raise exception 'Package reattempt tracking event is invalid' using errcode='22023';
 end if;
 select * into v_reattempt from own_business.order_shipment_package_reattempts
 where id=p_reattempt_id and order_id=p_order_id for share;
 if not found or v_reattempt.status not in ('pickup_confirmed','dispatched') then
   raise exception 'Only a picked-up or dispatched reattempt can receive tracking events' using errcode='40001';
 end if;
 if v_reattempt.version<>p_expected_version then raise exception 'Reattempt changed; refresh before tracking update' using errcode='40001'; end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_reattempt_id::text,p_expected_version::text,
   v_type,v_location,v_description,p_occurred_at::text,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:package_reattempt_tracking_request:'||p_request_id::text,0));
 select * into v_existing from own_business.order_shipment_tracking_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Tracking request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('event_id',v_existing.id,'idempotent_replay',true);
 end if;
 insert into own_business.order_shipment_tracking_events(
   request_id,request_fingerprint,order_id,shipment_id,package_id,package_reattempt_id,
   courier_id,source,event_type,event_location,description,provider_payload,occurred_at,actor_id
 ) values(
   p_request_id,v_fingerprint,p_order_id,v_reattempt.shipment_id,v_reattempt.package_id,
   v_reattempt.id,v_reattempt.courier_id,'operator',v_type,v_location,v_description,'{}'::jsonb,
   p_occurred_at,auth.uid()
 ) returning * into v_event;
 return jsonb_build_object('event_id',v_event.id,'idempotent_replay',false);
end $$;

create or replace function private.admin_dispatch_own_package_rto_reattempt(
 p_request_id uuid,p_order_id text,p_reattempt_id uuid,p_expected_version bigint,
 p_dispatch_reference text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_reattempt own_business.order_shipment_package_reattempts%rowtype;
 v_existing private.own_package_reattempt_events%rowtype;
 v_reference text:=btrim(coalesce(p_dispatch_reference,''));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_fingerprint text;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_reattempt_id is null or p_expected_version is null or p_expected_version<1
   or length(v_reference) not between 1 and 200 or length(v_reason) not between 3 and 2000 then
   raise exception 'Package reattempt dispatch details are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_reattempt_id::text,p_expected_version::text,v_reference,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:package_reattempt_request:'||p_request_id::text,0));
 select * into v_existing from private.own_package_reattempt_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Dispatch request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('reattempt_id',v_existing.reattempt_id,'idempotent_replay',true);
 end if;
 select * into v_reattempt from own_business.order_shipment_package_reattempts
 where id=p_reattempt_id and order_id=p_order_id for update;
 if not found or v_reattempt.status<>'pickup_confirmed' or v_reattempt.version<>p_expected_version then
   raise exception 'Reattempt must be pickup-confirmed and current before dispatch' using errcode='40001';
 end if;
 update own_business.order_shipment_package_reattempts set status='dispatched',
   dispatched_at=now(),dispatch_reference=v_reference,dispatched_by=auth.uid(),
   version=version+1,updated_at=now()
 where id=p_reattempt_id returning * into v_reattempt;
 insert into private.own_package_reattempt_events(
   request_id,request_fingerprint,reattempt_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(
   p_request_id,v_fingerprint,p_reattempt_id,'dispatch_confirmed',
   jsonb_build_object('status','pickup_confirmed','version',p_expected_version),
   jsonb_build_object('status','dispatched','version',v_reattempt.version,
     'dispatch_reference',v_reference,'dispatched_at',v_reattempt.dispatched_at),
   v_reason,auth.uid()
 );
 return jsonb_build_object('reattempt_id',p_reattempt_id,'status','dispatched','version',v_reattempt.version);
end $$;

create or replace function private.admin_record_own_package_rto_reattempt_attempt(
 p_request_id uuid,p_order_id text,p_reattempt_id uuid,p_expected_version bigint,
 p_outcome text,p_recipient_name text,p_receiver_phone text,p_evidence_reference text,
 p_note text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_reattempt own_business.order_shipment_package_reattempts%rowtype;
 v_existing own_business.order_shipment_package_reattempt_attempts%rowtype;
 v_attempt own_business.order_shipment_package_reattempt_attempts%rowtype;
 v_outcome text:=lower(btrim(coalesce(p_outcome,'')));
 v_recipient text:=btrim(coalesce(p_recipient_name,''));
 v_phone text:=btrim(coalesce(p_receiver_phone,''));
 v_evidence text:=btrim(coalesce(p_evidence_reference,''));
 v_note text:=btrim(coalesce(p_note,''));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_fingerprint text;
 v_next_status text;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_reattempt_id is null or p_expected_version is null or p_expected_version<1
   or v_outcome not in ('delivered','failed','recipient_unavailable','address_issue','refused','return_to_origin')
   or length(v_recipient)>160 or length(v_phone)>80 or length(v_evidence)>500
   or length(v_note)>2000 or length(v_reason) not between 1 and 2000
   or (v_outcome='delivered' and (v_recipient='' or v_evidence='')) then
   raise exception 'Package reattempt delivery attempt is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_reattempt_id::text,p_expected_version::text,
   v_outcome,v_recipient,v_phone,v_evidence,v_note,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:package_reattempt_attempt:'||p_request_id::text,0));
 select * into v_existing from own_business.order_shipment_package_reattempt_attempts where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Delivery attempt request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('attempt_id',v_existing.id,'reattempt_id',v_existing.reattempt_id,'idempotent_replay',true);
 end if;
 select * into v_reattempt from own_business.order_shipment_package_reattempts
 where id=p_reattempt_id and order_id=p_order_id for update;
 if not found or v_reattempt.status<>'dispatched' or v_reattempt.version<>p_expected_version then
   raise exception 'Only the current dispatched reattempt can receive a delivery attempt' using errcode='40001';
 end if;
 v_next_status:=case when v_outcome='delivered' then 'delivered'
   when v_outcome='return_to_origin' then 'returned_to_origin' else 'dispatched' end;
 insert into own_business.order_shipment_package_reattempt_attempts(
   request_id,request_fingerprint,reattempt_id,order_id,attempt_number,outcome,
   recipient_name,receiver_phone,evidence_reference,note,reason,attempted_by
 ) values(
   p_request_id,v_fingerprint,p_reattempt_id,p_order_id,
   coalesce((select max(a.attempt_number)+1 from own_business.order_shipment_package_reattempt_attempts a where a.reattempt_id=p_reattempt_id),1),
   v_outcome,v_recipient,v_phone,v_evidence,v_note,v_reason,auth.uid()
 ) returning * into v_attempt;
 update own_business.order_shipment_package_reattempts set status=v_next_status,
   delivered_at=case when v_next_status='delivered' then now() else null end,
   delivery_proof_reference=case when v_next_status='delivered' then v_evidence else '' end,
   received_by=case when v_next_status='delivered' then v_recipient else '' end,
   returned_at=case when v_next_status='returned_to_origin' then now() else null end,
   version=version+1,updated_at=now()
 where id=p_reattempt_id returning * into v_reattempt;
 insert into private.own_package_reattempt_events(
   request_id,request_fingerprint,reattempt_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(
   gen_random_uuid(),md5(concat_ws('|',v_attempt.id::text,v_outcome,v_reattempt.version::text)),
   p_reattempt_id,
   case when v_next_status='delivered' then 'delivered'
     when v_next_status='returned_to_origin' then 'returned_to_origin'
     else 'delivery_attempt_recorded' end,
   jsonb_build_object('status','dispatched','version',p_expected_version),
   jsonb_build_object('status',v_next_status,'version',v_reattempt.version,
     'attempt_id',v_attempt.id,'outcome',v_outcome,'attempt_number',v_attempt.attempt_number),
   v_reason,auth.uid()
 );
 return jsonb_build_object('attempt_id',v_attempt.id,'reattempt_id',p_reattempt_id,
   'status',v_reattempt.status,'version',v_reattempt.version,'idempotent_replay',false);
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
   'dispatched_at',r.dispatched_at,'dispatch_reference',r.dispatch_reference,
   'delivered_at',r.delivered_at,'delivery_proof_reference',r.delivery_proof_reference,
   'received_by',r.received_by,'returned_at',r.returned_at,
   'package_contents_snapshot',r.package_contents_snapshot,
   'attempts',coalesce((select jsonb_agg(jsonb_build_object(
     'attempt_id',a.id,'attempt_number',a.attempt_number,'outcome',a.outcome,
     'recipient_name',a.recipient_name,'receiver_phone',a.receiver_phone,
     'evidence_reference',a.evidence_reference,'note',a.note,'reason',a.reason,
     'attempted_at',a.attempted_at) order by a.attempted_at desc,a.attempt_number desc)
     from own_business.order_shipment_package_reattempt_attempts a where a.reattempt_id=r.id),'[]'::jsonb),
   'tracking_events',coalesce((select jsonb_agg(jsonb_build_object(
     'event_id',t.id,'source',t.source,'provider_event_id',t.provider_event_id,
     'event_type',t.event_type,'event_location',t.event_location,'description',t.description,
     'occurred_at',t.occurred_at,'recorded_at',t.recorded_at)
     order by t.occurred_at desc,t.id desc)
     from own_business.order_shipment_tracking_events t where t.package_reattempt_id=r.id),'[]'::jsonb)
 ) order by r.created_at desc,r.id desc),'[]'::jsonb)
 into v_rows
 from own_business.order_shipment_package_reattempts r
 join own_business.courier_manifests m on m.id=r.manifest_id
 where r.order_id=p_order_id;
 return jsonb_build_object('reattempts',v_rows);
end $$;

revoke all on function private.admin_record_own_package_reattempt_tracking_event(uuid,text,uuid,bigint,text,text,text,timestamptz) from public,anon,authenticated;
grant execute on function private.admin_record_own_package_reattempt_tracking_event(uuid,text,uuid,bigint,text,text,text,timestamptz) to authenticated;
create or replace function public.admin_record_own_package_reattempt_tracking_event(
 p_request_id uuid,p_order_id text,p_reattempt_id uuid,p_expected_version bigint,
 p_event_type text,p_event_location text,p_description text,p_occurred_at timestamptz
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_package_reattempt_tracking_event($1,$2,$3,$4,$5,$6,$7,$8) $$;
revoke all on function public.admin_record_own_package_reattempt_tracking_event(uuid,text,uuid,bigint,text,text,text,timestamptz) from public,anon;
grant execute on function public.admin_record_own_package_reattempt_tracking_event(uuid,text,uuid,bigint,text,text,text,timestamptz) to authenticated;

revoke all on function private.admin_dispatch_own_package_rto_reattempt(uuid,text,uuid,bigint,text,text) from public,anon,authenticated;
grant execute on function private.admin_dispatch_own_package_rto_reattempt(uuid,text,uuid,bigint,text,text) to authenticated;
create or replace function public.admin_dispatch_own_package_rto_reattempt(
 p_request_id uuid,p_order_id text,p_reattempt_id uuid,p_expected_version bigint,
 p_dispatch_reference text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_dispatch_own_package_rto_reattempt($1,$2,$3,$4,$5,$6) $$;
revoke all on function public.admin_dispatch_own_package_rto_reattempt(uuid,text,uuid,bigint,text,text) from public,anon;
grant execute on function public.admin_dispatch_own_package_rto_reattempt(uuid,text,uuid,bigint,text,text) to authenticated;

revoke all on function private.admin_record_own_package_rto_reattempt_attempt(uuid,text,uuid,bigint,text,text,text,text,text,text) from public,anon,authenticated;
grant execute on function private.admin_record_own_package_rto_reattempt_attempt(uuid,text,uuid,bigint,text,text,text,text,text,text) to authenticated;
create or replace function public.admin_record_own_package_rto_reattempt_attempt(
 p_request_id uuid,p_order_id text,p_reattempt_id uuid,p_expected_version bigint,
 p_outcome text,p_recipient_name text,p_receiver_phone text,p_evidence_reference text,
 p_note text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_package_rto_reattempt_attempt($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) $$;
revoke all on function public.admin_record_own_package_rto_reattempt_attempt(uuid,text,uuid,bigint,text,text,text,text,text,text) from public,anon;
grant execute on function public.admin_record_own_package_rto_reattempt_attempt(uuid,text,uuid,bigint,text,text,text,text,text,text) to authenticated;
