-- Bind an Own shipment to an explicitly selected active courier and service coverage.
alter table own_business.order_shipments
  add column if not exists courier_id uuid references own_business.couriers(id) on delete restrict,
  add column if not exists courier_coverage_id uuid references own_business.courier_service_coverage(id) on delete restrict,
  add column if not exists courier_snapshot jsonb,
  add column if not exists courier_coverage_snapshot jsonb;

create index if not exists own_order_shipments_courier_idx
  on own_business.order_shipments(courier_id,courier_coverage_id)
  where courier_id is not null;

create or replace function private.guard_own_order_shipment_courier_snapshot()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if new.carrier_type='courier' then
   if new.courier_id is null or new.courier_coverage_id is null or
      new.courier_snapshot is null or jsonb_typeof(new.courier_snapshot)<>'object' or
      new.courier_coverage_snapshot is null or jsonb_typeof(new.courier_coverage_snapshot)<>'object' then
     raise exception 'Courier shipment requires an explicit courier and coverage snapshot' using errcode='23514';
   end if;
 elsif new.courier_id is not null or new.courier_coverage_id is not null or
       new.courier_snapshot is not null or new.courier_coverage_snapshot is not null then
   raise exception 'Manual shipment cannot carry courier directory references' using errcode='23514';
 end if;
 if tg_op='UPDATE' and old.status in ('dispatched','delivered','returned_to_origin') and
    (new.courier_id is distinct from old.courier_id or
     new.courier_coverage_id is distinct from old.courier_coverage_id or
     new.courier_snapshot is distinct from old.courier_snapshot or
     new.courier_coverage_snapshot is distinct from old.courier_coverage_snapshot) then
   raise exception 'Courier and rate snapshots are immutable after dispatch' using errcode='55000';
 end if;
 return new;
end $$;
revoke all on function private.guard_own_order_shipment_courier_snapshot() from public,anon,authenticated;
drop trigger if exists own_order_shipment_courier_snapshot_guard on own_business.order_shipments;
create trigger own_order_shipment_courier_snapshot_guard
before insert or update on own_business.order_shipments
for each row execute function private.guard_own_order_shipment_courier_snapshot();

create or replace function private.admin_get_own_order_shipment(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then
   raise exception 'Order management permission required' using errcode='42501';
 end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own Business order not found' using errcode='P0002';
 end if;
 select jsonb_build_object(
   'shipment',(select jsonb_build_object(
     'shipment_id',s.id,'order_id',s.order_id,'carrier_type',s.carrier_type,
     'carrier_name',s.carrier_name,'carrier_contact',s.carrier_contact,
     'tracking_reference',s.tracking_reference,'tracking_url',s.tracking_url,
     'dispatch_note',s.dispatch_note,'dispatch_evidence_reference',s.dispatch_evidence_reference,
     'status',s.status,'version',s.version,'dispatched_at',s.dispatched_at,
     'delivered_at',s.delivered_at,'delivery_proof_reference',s.delivery_proof_reference,
     'received_by',s.received_by,'returned_at',s.returned_at,
     'courier_id',s.courier_id,'courier_coverage_id',s.courier_coverage_id,
     'courier_snapshot',s.courier_snapshot,'courier_coverage_snapshot',s.courier_coverage_snapshot
   ) from own_business.order_shipments s where s.order_id=p_order_id),
   'events',coalesce((select jsonb_agg(jsonb_build_object(
     'event_id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,
     'reason',e.reason,'payload',e.payload,'created_at',e.created_at
   ) order by e.created_at desc,e.id desc)
   from own_business.order_shipment_events e where e.order_id=p_order_id),'[]'::jsonb),
   'attempts',coalesce((select jsonb_agg(jsonb_build_object(
     'attempt_id',a.id,'attempt_number',a.attempt_number,'outcome',a.outcome,
     'recipient_name',a.recipient_name,'receiver_phone',a.receiver_phone,
     'evidence_reference',a.evidence_reference,'note',a.note,'reason',a.reason,
     'actor_id',a.attempted_by,'attempted_at',a.attempted_at
   ) order by a.attempted_at desc,a.attempt_number desc)
   from own_business.order_delivery_attempts a where a.order_id=p_order_id),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

create or replace function private.admin_save_own_order_shipment_with_courier(
 p_order_id text,p_expected_lifecycle_version bigint,p_expected_shipment_version bigint,
 p_carrier_type text,p_courier_id uuid,p_coverage_id uuid,p_carrier_name text,
 p_carrier_contact text default '',p_tracking_reference text default '',
 p_tracking_url text default '',p_dispatch_note text default ''
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_lifecycle_version bigint; v_shipment own_business.order_shipments%rowtype;
 v_courier own_business.couriers%rowtype; v_coverage own_business.courier_service_coverage%rowtype;
 v_carrier_type text:=lower(btrim(coalesce(p_carrier_type,'')));
 v_carrier_name text:=btrim(coalesce(p_carrier_name,''));
 v_tracking_url text:=btrim(coalesce(p_tracking_url,''));
 v_new boolean:=false; v_courier_snapshot jsonb; v_coverage_snapshot jsonb;
begin
 if not private.can_manage_orders() then
   raise exception 'Order management permission required' using errcode='42501';
 end if;
 if v_carrier_type not in ('manual','courier') or
    char_length(v_carrier_name)>120 or char_length(coalesce(p_carrier_contact,''))>80 or
    char_length(coalesce(p_tracking_reference,''))>160 or char_length(v_tracking_url)>500 or
    char_length(coalesce(p_dispatch_note,''))>2000 or
    p_expected_lifecycle_version is null or p_expected_shipment_version is null then
   raise exception 'Shipment assignment details are invalid' using errcode='22023';
 end if;
 if v_tracking_url<>'' and v_tracking_url !~* '^https?://' then
   raise exception 'Tracking URL must use HTTP or HTTPS' using errcode='22023';
 end if;
 if v_carrier_type='courier' then
   if p_courier_id is null or p_coverage_id is null then
     raise exception 'Select an active courier and its configured coverage' using errcode='22023';
   end if;
   select * into v_courier from own_business.couriers
   where id=p_courier_id and status='active' for share;
   if not found then raise exception 'Selected courier is not active' using errcode='55000'; end if;
   select * into v_coverage from own_business.courier_service_coverage
   where id=p_coverage_id and courier_id=p_courier_id and status='active' for share;
   if not found then raise exception 'Selected courier coverage is not active or does not belong to this courier' using errcode='55000'; end if;
   v_carrier_name:=v_courier.name;
   v_courier_snapshot:=private.own_courier_snapshot(v_courier);
   v_coverage_snapshot:=private.own_courier_coverage_snapshot(v_coverage);
 else
   if p_courier_id is not null or p_coverage_id is not null then
     raise exception 'Manual shipment cannot reference a courier profile' using errcode='22023';
   end if;
   if char_length(v_carrier_name) not between 1 and 120 then
     raise exception 'Manual carrier name is required' using errcode='22023';
   end if;
 end if;

 perform 1 from own_business.orders o join own_business.order_lifecycle l on l.order_id=o.id
 where o.id=p_order_id and l.current_status='packed' for update of o,l;
 if not found then raise exception 'Shipment can only be prepared for a packed Own order' using errcode='22023'; end if;
 select version into v_lifecycle_version from own_business.order_lifecycle where order_id=p_order_id;
 if v_lifecycle_version<>p_expected_lifecycle_version then
   raise exception 'Order lifecycle changed; refresh shipment details' using errcode='40001';
 end if;
 select * into v_shipment from own_business.order_shipments where order_id=p_order_id for update;
 if not found then
   if p_expected_shipment_version<>0 then raise exception 'Shipment version is stale' using errcode='40001'; end if;
   insert into own_business.order_shipments(
     order_id,carrier_type,carrier_name,carrier_contact,tracking_reference,tracking_url,dispatch_note,
     courier_id,courier_coverage_id,courier_snapshot,courier_coverage_snapshot,prepared_by,updated_by
   ) values (
     p_order_id,v_carrier_type,v_carrier_name,btrim(coalesce(p_carrier_contact,'')),
     btrim(coalesce(p_tracking_reference,'')),v_tracking_url,btrim(coalesce(p_dispatch_note,'')),
     p_courier_id,p_coverage_id,v_courier_snapshot,v_coverage_snapshot,auth.uid(),auth.uid()
   ) returning * into v_shipment;
   v_new:=true;
 else
   if v_shipment.status<>'prepared' or v_shipment.version<>p_expected_shipment_version then
     raise exception 'Shipment is already dispatched or has changed' using errcode='40001';
   end if;
   update own_business.order_shipments set
     carrier_type=v_carrier_type,carrier_name=v_carrier_name,
     carrier_contact=btrim(coalesce(p_carrier_contact,'')),
     tracking_reference=btrim(coalesce(p_tracking_reference,'')),tracking_url=v_tracking_url,
     dispatch_note=btrim(coalesce(p_dispatch_note,'')),courier_id=p_courier_id,
     courier_coverage_id=p_coverage_id,courier_snapshot=v_courier_snapshot,
     courier_coverage_snapshot=v_coverage_snapshot,version=version+1,
     updated_by=auth.uid(),updated_at=now()
   where order_id=p_order_id returning * into v_shipment;
 end if;
 insert into own_business.order_shipment_events(order_id,shipment_id,event_type,actor_id,reason,payload)
 values(p_order_id,v_shipment.id,case when v_new then 'shipment_prepared' else 'shipment_updated' end,
 auth.uid(),btrim(coalesce(p_dispatch_note,'')),jsonb_build_object(
   'carrier_type',v_shipment.carrier_type,'carrier_name',v_shipment.carrier_name,
   'tracking_reference',v_shipment.tracking_reference,'courier_id',v_shipment.courier_id,
   'courier_coverage_id',v_shipment.courier_coverage_id,
   'courier_snapshot',v_shipment.courier_snapshot,'courier_coverage_snapshot',v_shipment.courier_coverage_snapshot
 ));
 return private.admin_get_own_order_shipment(p_order_id);
end $$;

revoke all on function private.admin_get_own_order_shipment(text),
 private.admin_save_own_order_shipment_with_courier(text,bigint,bigint,text,uuid,uuid,text,text,text,text,text)
from public,anon,authenticated;
grant execute on function private.admin_get_own_order_shipment(text),
 private.admin_save_own_order_shipment_with_courier(text,bigint,bigint,text,uuid,uuid,text,text,text,text,text)
to authenticated;

create or replace function public.admin_get_own_order_shipment(p_order_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_order_shipment(p_order_id) $$;

create or replace function public.admin_save_own_order_shipment_with_courier(
 p_order_id text,p_expected_lifecycle_version bigint,p_expected_shipment_version bigint,
 p_carrier_type text,p_courier_id uuid,p_coverage_id uuid,p_carrier_name text,
 p_carrier_contact text default '',p_tracking_reference text default '',
 p_tracking_url text default '',p_dispatch_note text default ''
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_order_shipment_with_courier(
 $1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11
) $$;

revoke all on function public.admin_get_own_order_shipment(text),
 public.admin_save_own_order_shipment_with_courier(text,bigint,bigint,text,uuid,uuid,text,text,text,text,text)
from public,anon;
grant execute on function public.admin_get_own_order_shipment(text),
 public.admin_save_own_order_shipment_with_courier(text,bigint,bigint,text,uuid,uuid,text,text,text,text,text)
to authenticated;

comment on column own_business.order_shipments.courier_snapshot is
'Immutable-at-dispatch Own courier profile snapshot captured when preparing shipment.';
comment on column own_business.order_shipments.courier_coverage_snapshot is
'Immutable-at-dispatch configured fee, COD and SLA snapshot captured when preparing shipment.';
