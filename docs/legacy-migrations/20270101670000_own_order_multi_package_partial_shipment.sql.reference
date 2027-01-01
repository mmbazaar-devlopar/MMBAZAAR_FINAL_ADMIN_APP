-- Own Business multi-package shipment foundation.
-- The order-level shipment remains the commercial/lifecycle parent. Packages carry
-- independent physical tracking and immutable item/courier/disclosure snapshots.
create table if not exists own_business.order_shipment_packages (
 id uuid primary key default gen_random_uuid(),
 order_id text not null references own_business.orders(id) on delete restrict,
 parent_shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
 package_number integer not null check(package_number>0),
 package_code text not null,
 carrier_type text not null check(carrier_type in ('manual','courier')),
 carrier_name text not null check(length(btrim(carrier_name)) between 1 and 120),
 carrier_contact text not null default '',
 tracking_reference text not null default '',
 tracking_url text not null default '',
 status text not null default 'prepared' check(status in ('prepared','dispatched','delivered','returned_to_origin')),
 version bigint not null default 1 check(version>0),
 courier_id uuid references own_business.couriers(id) on delete restrict,
 courier_coverage_id uuid,
 courier_snapshot jsonb,
 courier_coverage_snapshot jsonb,
 customer_disclosure_snapshot jsonb not null default '{}'::jsonb
   check(jsonb_typeof(customer_disclosure_snapshot)='object'),
 dispatch_evidence_reference text not null default '',
 dispatched_by uuid references auth.users(id) on delete restrict,
 dispatched_at timestamptz,
 delivered_by uuid references auth.users(id) on delete restrict,
 delivered_at timestamptz,
 delivery_proof_reference text not null default '',
 received_by text not null default '',
 returned_at timestamptz,
 return_reason text not null default '',
 created_by uuid not null references auth.users(id) on delete restrict,
 updated_by uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 unique(order_id,package_number),
 unique(order_id,package_code),
 check((carrier_type='courier' and courier_id is not null and courier_snapshot is not null
        and courier_coverage_snapshot is not null
        and nullif(btrim(coalesce(customer_disclosure_snapshot->>'consent_reference','')),'') is not null)
    or (carrier_type='manual' and courier_id is null and courier_coverage_id is null
        and courier_snapshot is null and courier_coverage_snapshot is null
        and customer_disclosure_snapshot='{}'::jsonb)),
 check((status='prepared' and dispatched_at is null and delivered_at is null and returned_at is null)
    or (status='dispatched' and dispatched_at is not null and delivered_at is null and returned_at is null)
    or (status='delivered' and dispatched_at is not null and delivered_at is not null
        and nullif(btrim(delivery_proof_reference),'') is not null and returned_at is null)
    or (status='returned_to_origin' and dispatched_at is not null and returned_at is not null
        and length(btrim(return_reason)) between 3 and 2000))
);
create index if not exists own_order_shipment_packages_order_idx
 on own_business.order_shipment_packages(order_id,package_number);
create index if not exists own_order_shipment_packages_status_idx
 on own_business.order_shipment_packages(status,updated_at desc);

create table if not exists own_business.order_shipment_package_items (
 id uuid primary key default gen_random_uuid(),
 package_id uuid not null references own_business.order_shipment_packages(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 order_item_id text not null,
 product_id text not null,
 product_title_snapshot text not null,
 quantity integer not null check(quantity>0),
 unit_price_snapshot numeric(14,2) not null check(unit_price_snapshot>=0),
 line_total_snapshot numeric(14,2) not null check(line_total_snapshot>=0),
 created_at timestamptz not null default now(),
 unique(package_id,order_item_id)
);
create index if not exists own_order_shipment_package_items_order_line_idx
 on own_business.order_shipment_package_items(order_id,order_item_id);

create table if not exists own_business.order_shipment_package_events (
 id uuid primary key default gen_random_uuid(),
 package_id uuid not null references own_business.order_shipment_packages(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 event_type text not null check(event_type in ('package_created','package_dispatched','package_delivered','package_returned','delivery_attempt')),
 previous_snapshot jsonb,
 next_snapshot jsonb not null check(jsonb_typeof(next_snapshot)='object'),
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 evidence_reference text not null default '',
 actor_id uuid not null references auth.users(id) on delete restrict,
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 created_at timestamptz not null default now()
);
create index if not exists own_order_shipment_package_events_order_idx
 on own_business.order_shipment_package_events(order_id,created_at desc,id);

create table if not exists own_business.order_shipment_package_attempts (
 id uuid primary key default gen_random_uuid(),
 package_id uuid not null references own_business.order_shipment_packages(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 attempt_number integer not null check(attempt_number>0),
 outcome text not null check(outcome in ('delivered','failed','customer_unavailable','address_issue','refused','courier_issue','other')),
 recipient_name text not null default '',
 receiver_phone text not null default '',
 evidence_reference text not null default '',
 note text not null default '',
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 actor_id uuid not null references auth.users(id) on delete restrict,
 attempted_at timestamptz not null default now(),
 request_id uuid not null unique,
 unique(package_id,attempt_number)
);
create index if not exists own_order_shipment_package_attempts_order_idx
 on own_business.order_shipment_package_attempts(order_id,attempted_at desc);

alter table own_business.order_shipment_packages enable row level security;
alter table own_business.order_shipment_package_items enable row level security;
alter table own_business.order_shipment_package_events enable row level security;
alter table own_business.order_shipment_package_attempts enable row level security;
revoke all on own_business.order_shipment_packages,own_business.order_shipment_package_items,
 own_business.order_shipment_package_events,own_business.order_shipment_package_attempts
from public,anon,authenticated;

create or replace function private.prevent_own_order_shipment_package_history_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Shipment package item and event history is immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_order_shipment_package_history_mutation() from public,anon,authenticated;
drop trigger if exists own_order_shipment_package_items_immutable on own_business.order_shipment_package_items;
create trigger own_order_shipment_package_items_immutable before update or delete
on own_business.order_shipment_package_items for each row execute function private.prevent_own_order_shipment_package_history_mutation();
drop trigger if exists own_order_shipment_package_events_immutable on own_business.order_shipment_package_events;
create trigger own_order_shipment_package_events_immutable before update or delete
on own_business.order_shipment_package_events for each row execute function private.prevent_own_order_shipment_package_history_mutation();

create or replace function private.admin_create_own_order_shipment_package(
 p_request_id uuid,p_order_id text,p_expected_lifecycle_version bigint,
 p_package_code text,p_tracking_reference text,p_tracking_url text,
 p_item_allocations jsonb,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_parent own_business.order_shipments%rowtype;
 v_package own_business.order_shipment_packages%rowtype;
 v_lifecycle own_business.order_lifecycle%rowtype;
 v_detail jsonb; v_line jsonb; v_requested jsonb;
 v_item_id text; v_quantity integer; v_ordered integer; v_allocated integer;
 v_number integer; v_fingerprint text; v_existing own_business.order_shipment_package_events%rowtype;
 v_code text:=btrim(coalesce(p_package_code,'')); v_reason text:=btrim(coalesce(p_reason,''));
 v_tracking text:=btrim(coalesce(p_tracking_reference,'')); v_url text:=btrim(coalesce(p_tracking_url,''));
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null or
    p_expected_lifecycle_version is null or p_expected_lifecycle_version<1 or
    length(v_code) not between 1 and 80 or length(v_tracking)>160 or length(v_url)>500 or
    (v_url<>'' and v_url !~* '^https?://') or length(v_reason) not between 3 and 2000 or
    jsonb_typeof(p_item_allocations)<>'array' or jsonb_array_length(p_item_allocations) not between 1 and 100 then
   raise exception 'Shipment package details are invalid' using errcode='22023';
 end if;
 perform 1 from own_business.orders o join own_business.order_lifecycle l on l.order_id=o.id
 where o.id=p_order_id and l.current_status='packed' and l.version=p_expected_lifecycle_version
 for update of o,l;
 if not found then raise exception 'Only the current packed Own order can receive shipment packages' using errcode='40001'; end if;
 select * into v_parent from own_business.order_shipments where order_id=p_order_id for update;
 if not found or v_parent.status<>'prepared' then
   raise exception 'A prepared order shipment parent is required before package creation' using errcode='23514';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,v_code,v_tracking,v_url,p_item_allocations::text,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:shipment_package_request:'||p_request_id::text,0));
 select * into v_existing from own_business.order_shipment_package_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Package request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('package_id',v_existing.package_id,'idempotent_replay',true);
 end if;
 v_detail:=private.admin_get_own_order_detail(p_order_id);
 if jsonb_typeof(v_detail->'items')<>'array' then raise exception 'Order item snapshot is unavailable' using errcode='23514'; end if;
 for v_requested in select value from jsonb_array_elements(p_item_allocations) loop
   v_item_id:=btrim(coalesce(v_requested->>'order_item_id',''));
   v_quantity:=coalesce((v_requested->>'quantity')::integer,0);
   if v_item_id='' or v_quantity<1 then raise exception 'Package item allocation is invalid' using errcode='22023'; end if;
   select value into v_line from jsonb_array_elements(v_detail->'items')
    where value->>'order_item_id'=v_item_id;
   if v_line is null then raise exception 'Package allocation references an item outside this order' using errcode='23503'; end if;
   v_ordered:=coalesce((v_line->>'quantity')::integer,0);
   select coalesce(sum(i.quantity),0)::integer into v_allocated
    from own_business.order_shipment_package_items i
    where i.order_id=p_order_id and i.order_item_id=v_item_id;
   if v_allocated+v_quantity>v_ordered then
     raise exception 'Package allocation exceeds the order item quantity' using errcode='23514';
   end if;
 end loop;
 if (select count(*) from jsonb_array_elements(p_item_allocations)) <>
    (select count(distinct value->>'order_item_id') from jsonb_array_elements(p_item_allocations)) then
   raise exception 'Duplicate order item allocation in package' using errcode='22023';
 end if;
 select coalesce(max(package_number),0)+1 into v_number
 from own_business.order_shipment_packages where order_id=p_order_id;
 insert into own_business.order_shipment_packages(
   order_id,parent_shipment_id,package_number,package_code,carrier_type,carrier_name,carrier_contact,
   tracking_reference,tracking_url,courier_id,courier_coverage_id,courier_snapshot,
   courier_coverage_snapshot,customer_disclosure_snapshot,created_by,updated_by
 ) values(
   p_order_id,v_parent.id,v_number,v_code,v_parent.carrier_type,v_parent.carrier_name,v_parent.carrier_contact,
   v_tracking,v_url,v_parent.courier_id,v_parent.courier_coverage_id,v_parent.courier_snapshot,
   v_parent.courier_coverage_snapshot,
   case when v_parent.carrier_type='courier' then jsonb_build_object(
     'quoted_delivery_fee',v_parent.quoted_delivery_fee,
     'quoted_remote_area_surcharge',v_parent.quoted_remote_area_surcharge,
     'quoted_delivery_total',v_parent.quoted_delivery_total,
     'consent_channel',v_parent.customer_consent_channel,
     'consent_reference',v_parent.customer_consent_reference,
     'consented_at',v_parent.customer_consented_at,
     'consented_by',v_parent.customer_consented_by) else '{}'::jsonb end,
   auth.uid(),auth.uid()
 ) returning * into v_package;
 for v_requested in select value from jsonb_array_elements(p_item_allocations) loop
   v_item_id:=btrim(v_requested->>'order_item_id');
   v_quantity:=(v_requested->>'quantity')::integer;
   select value into v_line from jsonb_array_elements(v_detail->'items')
    where value->>'order_item_id'=v_item_id;
   insert into own_business.order_shipment_package_items(
     package_id,order_id,order_item_id,product_id,product_title_snapshot,
     quantity,unit_price_snapshot,line_total_snapshot
   ) values(
     v_package.id,p_order_id,v_item_id,v_line->>'product_id',v_line->>'product_title',
     v_quantity,(v_line->>'unit_price')::numeric,(v_line->>'unit_price')::numeric*v_quantity
   );
 end loop;
 insert into own_business.order_shipment_package_events(
   package_id,order_id,event_type,previous_snapshot,next_snapshot,reason,actor_id,request_id,request_fingerprint
 ) values(v_package.id,p_order_id,'package_created',null,
   jsonb_build_object('package_code',v_code,'package_number',v_number,
     'item_allocations',p_item_allocations,'carrier_type',v_package.carrier_type,
     'carrier_name',v_package.carrier_name,'tracking_reference',v_tracking),
   v_reason,auth.uid(),p_request_id,v_fingerprint);
 return jsonb_build_object('package_id',v_package.id,'package_code',v_code,
   'package_number',v_number,'idempotent_replay',false);
end $$;

create or replace function private.admin_transition_own_order_shipment_package(
 p_request_id uuid,p_package_id uuid,p_expected_version bigint,
 p_target_status text,p_reason text,p_evidence_reference text default '',p_received_by text default ''
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_package own_business.order_shipment_packages%rowtype; v_previous jsonb; v_next jsonb;
 v_reason text:=btrim(coalesce(p_reason,'')); v_evidence text:=btrim(coalesce(p_evidence_reference,''));
 v_target text:=lower(btrim(coalesce(p_target_status,''))); v_fingerprint text;
 v_existing own_business.order_shipment_package_events%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_package_id is null or p_expected_version is null or p_expected_version<1 or
   v_target not in ('dispatched','delivered','returned_to_origin') or
   length(v_reason) not between 3 and 2000 or length(v_evidence)>500 or length(coalesce(p_received_by,''))>120 then
   raise exception 'Package transition details are invalid' using errcode='22023';
 end if;
 if v_target='delivered' and v_evidence='' then
   raise exception 'Delivery proof reference is required for a delivered package' using errcode='22023';
 end if;
 if v_target='returned_to_origin' and v_reason='' then
   raise exception 'Return reason is required' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_package_id::text,p_expected_version::text,v_target,v_reason,v_evidence,coalesce(p_received_by,''),auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:shipment_package_request:'||p_request_id::text,0));
 select * into v_existing from own_business.order_shipment_package_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Package transition request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('package_id',v_existing.package_id,'idempotent_replay',true);
 end if;
 select * into v_package from own_business.order_shipment_packages where id=p_package_id for update;
 if not found then raise exception 'Shipment package not found' using errcode='P0002'; end if;
 if v_package.version<>p_expected_version then raise exception 'Shipment package version is stale' using errcode='40001'; end if;
 if not ((v_package.status='prepared' and v_target='dispatched') or
         (v_package.status='dispatched' and v_target in ('delivered','returned_to_origin'))) then
   raise exception 'Shipment package status transition is not allowed' using errcode='23514';
 end if;
 v_previous:=jsonb_build_object('status',v_package.status,'version',v_package.version);
 update own_business.order_shipment_packages set
   status=v_target,version=version+1,updated_by=auth.uid(),updated_at=now(),
   dispatched_by=case when v_target='dispatched' then auth.uid() else dispatched_by end,
   dispatched_at=case when v_target='dispatched' then now() else dispatched_at end,
   dispatch_evidence_reference=case when v_target='dispatched' then v_evidence else dispatch_evidence_reference end,
   delivered_by=case when v_target='delivered' then auth.uid() else delivered_by end,
   delivered_at=case when v_target='delivered' then now() else delivered_at end,
   delivery_proof_reference=case when v_target='delivered' then v_evidence else delivery_proof_reference end,
   received_by=case when v_target='delivered' then btrim(coalesce(p_received_by,'')) else received_by end,
   returned_at=case when v_target='returned_to_origin' then now() else returned_at end,
   return_reason=case when v_target='returned_to_origin' then v_reason else return_reason end
 where id=p_package_id returning * into v_package;
 v_next:=jsonb_build_object('status',v_package.status,'version',v_package.version,
   'dispatched_at',v_package.dispatched_at,'delivered_at',v_package.delivered_at,
   'delivery_proof_reference',v_package.delivery_proof_reference,
   'returned_at',v_package.returned_at,'return_reason',v_package.return_reason);
 insert into own_business.order_shipment_package_events(
   package_id,order_id,event_type,previous_snapshot,next_snapshot,reason,evidence_reference,actor_id,request_id,request_fingerprint
 ) values(v_package.id,v_package.order_id,
   case v_target when 'dispatched' then 'package_dispatched' when 'delivered' then 'package_delivered' else 'package_returned' end,
   v_previous,v_next,v_reason,v_evidence,auth.uid(),p_request_id,v_fingerprint);
 return jsonb_build_object('package_id',v_package.id,'status',v_package.status,'version',v_package.version);
end $$;

create or replace function private.admin_get_own_order_shipment_packages(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_packages jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'package_id',p.id,'package_number',p.package_number,'package_code',p.package_code,
   'parent_shipment_id',p.parent_shipment_id,'carrier_type',p.carrier_type,'carrier_name',p.carrier_name,
   'carrier_contact',p.carrier_contact,'tracking_reference',p.tracking_reference,'tracking_url',p.tracking_url,
   'status',p.status,'version',p.version,'courier_id',p.courier_id,
   'courier_snapshot',p.courier_snapshot,'courier_coverage_snapshot',p.courier_coverage_snapshot,
   'customer_disclosure_snapshot',p.customer_disclosure_snapshot,
   'dispatched_at',p.dispatched_at,'delivered_at',p.delivered_at,
   'delivery_proof_reference',p.delivery_proof_reference,'received_by',p.received_by,
   'returned_at',p.returned_at,'return_reason',p.return_reason,
   'items',coalesce((select jsonb_agg(jsonb_build_object(
      'order_item_id',i.order_item_id,'product_id',i.product_id,
      'product_title',i.product_title_snapshot,'quantity',i.quantity,
      'unit_price',i.unit_price_snapshot,'line_total',i.line_total_snapshot)
      order by i.order_item_id) from own_business.order_shipment_package_items i where i.package_id=p.id),'[]'::jsonb),
   'events',coalesce((select jsonb_agg(jsonb_build_object(
      'event_type',e.event_type,'reason',e.reason,'evidence_reference',e.evidence_reference,'created_at',e.created_at)
      order by e.created_at,e.id) from own_business.order_shipment_package_events e where e.package_id=p.id),'[]'::jsonb),
   'attempts',coalesce((select jsonb_agg(jsonb_build_object(
      'attempt_number',a.attempt_number,'outcome',a.outcome,'recipient_name',a.recipient_name,
      'receiver_phone',a.receiver_phone,'evidence_reference',a.evidence_reference,'note',a.note,
      'reason',a.reason,'attempted_at',a.attempted_at)
      order by a.attempt_number) from own_business.order_shipment_package_attempts a where a.package_id=p.id),'[]'::jsonb)
 ) order by p.package_number),'[]'::jsonb) into v_packages
 from own_business.order_shipment_packages p where p.order_id=p_order_id;
 return jsonb_build_object('order_id',p_order_id,'packages',v_packages,
   'package_count',jsonb_array_length(v_packages),
   'delivered_count',(select count(*) from own_business.order_shipment_packages where order_id=p_order_id and status='delivered'),
   'returned_count',(select count(*) from own_business.order_shipment_packages where order_id=p_order_id and status='returned_to_origin'),
   'open_count',(select count(*) from own_business.order_shipment_packages where order_id=p_order_id and status in ('prepared','dispatched')));
end $$;

revoke all on function private.admin_create_own_order_shipment_package(uuid,text,bigint,text,text,text,jsonb,text),
 private.admin_transition_own_order_shipment_package(uuid,uuid,bigint,text,text,text,text),
 private.admin_get_own_order_shipment_packages(text) from public,anon,authenticated;
grant execute on function private.admin_create_own_order_shipment_package(uuid,text,bigint,text,text,text,jsonb,text),
 private.admin_transition_own_order_shipment_package(uuid,uuid,bigint,text,text,text,text),
 private.admin_get_own_order_shipment_packages(text) to authenticated;

create or replace function public.admin_create_own_order_shipment_package(
 p_request_id uuid,p_order_id text,p_expected_lifecycle_version bigint,
 p_package_code text,p_tracking_reference text,p_tracking_url text,p_item_allocations jsonb,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_order_shipment_package($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_transition_own_order_shipment_package(
 p_request_id uuid,p_package_id uuid,p_expected_version bigint,
 p_target_status text,p_reason text,p_evidence_reference text default '',p_received_by text default ''
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_order_shipment_package($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_get_own_order_shipment_packages(p_order_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_order_shipment_packages($1) $$;
revoke all on function public.admin_create_own_order_shipment_package(uuid,text,bigint,text,text,text,jsonb,text),
 public.admin_transition_own_order_shipment_package(uuid,uuid,bigint,text,text,text,text),
 public.admin_get_own_order_shipment_packages(text) from public,anon;
grant execute on function public.admin_create_own_order_shipment_package(uuid,text,bigint,text,text,text,jsonb,text),
 public.admin_transition_own_order_shipment_package(uuid,uuid,bigint,text,text,text,text),
 public.admin_get_own_order_shipment_packages(text) to authenticated;

comment on table own_business.order_shipment_packages is
'Physical package records for an Own order. Package status and delivery proof are independent; package operations never consume stock or rewrite order financial snapshots.';
comment on table own_business.order_shipment_package_items is
'Immutable order-line quantity allocation and price snapshot for an Own shipment package. Aggregate allocations cannot exceed ordered quantity.';


alter table own_business.order_shipment_package_attempts
 add column if not exists request_fingerprint text
 check(request_fingerprint is null or request_fingerprint ~ '^[0-9a-f]{32}$');

create or replace function private.admin_record_own_shipment_package_attempt(
 p_request_id uuid,p_package_id uuid,p_expected_version bigint,p_outcome text,
 p_recipient_name text,p_receiver_phone text,p_evidence_reference text,p_note text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_package own_business.order_shipment_packages%rowtype; v_number integer;
 v_outcome text:=lower(btrim(coalesce(p_outcome,'')));
 v_reason text:=btrim(coalesce(p_reason,'')); v_evidence text:=btrim(coalesce(p_evidence_reference,''));
 v_fingerprint text; v_existing own_business.order_shipment_package_attempts%rowtype;
 v_previous jsonb; v_next jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_package_id is null or p_expected_version is null or p_expected_version<1 or
   v_outcome not in ('delivered','failed','customer_unavailable','address_issue','refused','courier_issue','other') or
   length(coalesce(p_recipient_name,''))>120 or length(coalesce(p_receiver_phone,''))>40 or
   length(v_evidence)>500 or length(coalesce(p_note,''))>2000 or length(v_reason) not between 3 and 2000 then
   raise exception 'Package delivery attempt details are invalid' using errcode='22023';
 end if;
 if v_outcome='delivered' and v_evidence='' then
   raise exception 'Delivery proof reference is required for a delivered package' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_package_id::text,p_expected_version::text,v_outcome,
   coalesce(p_recipient_name,''),coalesce(p_receiver_phone,''),v_evidence,coalesce(p_note,''),v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:shipment_package_request:'||p_request_id::text,0));
 select * into v_existing from own_business.order_shipment_package_attempts where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Package attempt request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('package_id',v_existing.package_id,'attempt_number',v_existing.attempt_number,'idempotent_replay',true);
 end if;
 select * into v_package from own_business.order_shipment_packages where id=p_package_id for update;
 if not found then raise exception 'Shipment package not found' using errcode='P0002'; end if;
 if v_package.version<>p_expected_version or v_package.status<>'dispatched' then
   raise exception 'Package is not in the current dispatched state' using errcode='40001';
 end if;
 select coalesce(max(attempt_number),0)+1 into v_number
 from own_business.order_shipment_package_attempts where package_id=p_package_id;
 insert into own_business.order_shipment_package_attempts(
   package_id,order_id,attempt_number,outcome,recipient_name,receiver_phone,
   evidence_reference,note,reason,actor_id,request_id,request_fingerprint
 ) values(p_package_id,v_package.order_id,v_number,v_outcome,btrim(coalesce(p_recipient_name,'')),
   btrim(coalesce(p_receiver_phone,'')),v_evidence,btrim(coalesce(p_note,'')),v_reason,auth.uid(),
   p_request_id,v_fingerprint);
 v_previous:=jsonb_build_object('status',v_package.status,'version',v_package.version);
 if v_outcome='delivered' then
   update own_business.order_shipment_packages set status='delivered',version=version+1,
     delivered_by=auth.uid(),delivered_at=now(),delivery_proof_reference=v_evidence,
     received_by=btrim(coalesce(p_recipient_name,'')),updated_by=auth.uid(),updated_at=now()
   where id=p_package_id returning * into v_package;
 else
   update own_business.order_shipment_packages set version=version+1,updated_by=auth.uid(),updated_at=now()
   where id=p_package_id returning * into v_package;
 end if;
 v_next:=jsonb_build_object('status',v_package.status,'version',v_package.version,
   'attempt_number',v_number,'outcome',v_outcome,'delivered_at',v_package.delivered_at);
 insert into own_business.order_shipment_package_events(
   package_id,order_id,event_type,previous_snapshot,next_snapshot,reason,evidence_reference,
   actor_id,request_id,request_fingerprint
 ) values(p_package_id,v_package.order_id,'delivery_attempt',v_previous,v_next,v_reason,v_evidence,
   auth.uid(),p_request_id,v_fingerprint);
 return jsonb_build_object('package_id',p_package_id,'attempt_number',v_number,
   'status',v_package.status,'version',v_package.version,'idempotent_replay',false);
end $$;

revoke all on function private.admin_record_own_shipment_package_attempt(uuid,uuid,bigint,text,text,text,text,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_record_own_shipment_package_attempt(uuid,uuid,bigint,text,text,text,text,text,text)
 to authenticated;
create or replace function public.admin_record_own_shipment_package_attempt(
 p_request_id uuid,p_package_id uuid,p_expected_version bigint,p_outcome text,
 p_recipient_name text,p_receiver_phone text,p_evidence_reference text,p_note text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_shipment_package_attempt($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;
revoke all on function public.admin_record_own_shipment_package_attempt(uuid,uuid,bigint,text,text,text,text,text,text)
 from public,anon;
grant execute on function public.admin_record_own_shipment_package_attempt(uuid,uuid,bigint,text,text,text,text,text,text)
 to authenticated;
