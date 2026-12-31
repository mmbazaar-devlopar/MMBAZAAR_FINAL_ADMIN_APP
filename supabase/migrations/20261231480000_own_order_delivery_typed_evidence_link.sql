-- Link private order evidence attachments to delivery proof and attempts.
alter table own_business.order_delivery_attempts
  add column if not exists evidence_attachment_id uuid
  references own_business.order_attachments(id) on delete restrict;
alter table own_business.order_shipments
  add column if not exists delivery_proof_attachment_id uuid
  references own_business.order_attachments(id) on delete restrict;

alter table own_business.order_shipment_events
  drop constraint if exists order_shipment_events_event_type_check;
alter table own_business.order_shipment_events
  add constraint order_shipment_events_event_type_check check(event_type in (
    'shipment_prepared','shipment_updated','shipment_dispatched',
    'delivery_attempt_failed','delivery_confirmed','return_to_origin','delivery_evidence_linked'
  ));

create or replace function private.prevent_own_delivery_attempt_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op='UPDATE'
     and old.evidence_attachment_id is null
     and new.evidence_attachment_id is not null
     and (to_jsonb(old)-'evidence_attachment_id')=(to_jsonb(new)-'evidence_attachment_id') then
    return new;
  end if;
  raise exception 'Delivery attempt records are immutable except for one-time authorized evidence linkage'
    using errcode='55000';
end $$;

create or replace function private.admin_get_own_order_shipment(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if not exists (select 1 from own_business.orders where id = p_order_id) then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;
  select jsonb_build_object(
    'shipment', (
      select jsonb_build_object(
        'shipment_id', s.id,
        'order_id', s.order_id,
        'carrier_type', s.carrier_type,
        'carrier_name', s.carrier_name,
        'carrier_contact', s.carrier_contact,
        'tracking_reference', s.tracking_reference,
        'tracking_url', s.tracking_url,
        'dispatch_note', s.dispatch_note,
        'dispatch_evidence_reference', s.dispatch_evidence_reference,
        'status', s.status,
        'version', s.version,
        'dispatched_at', s.dispatched_at,
        'delivered_at', s.delivered_at,
        'delivery_proof_reference', s.delivery_proof_reference,
        'delivery_proof_attachment_id', s.delivery_proof_attachment_id,
        'received_by', s.received_by,
        'returned_at', s.returned_at
      ) from own_business.order_shipments s where s.order_id = p_order_id
    ),
    'events', coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id', e.id,
        'event_type', e.event_type,
        'actor_id', e.actor_id,
        'reason', e.reason,
        'payload', e.payload,
        'created_at', e.created_at
      ) order by e.created_at desc, e.id desc)
      from own_business.order_shipment_events e where e.order_id = p_order_id
    ), '[]'::jsonb),
    'attempts', coalesce((
      select jsonb_agg(jsonb_build_object(
        'attempt_id', a.id,
        'attempt_number', a.attempt_number,
        'outcome', a.outcome,
        'recipient_name', a.recipient_name,
        'receiver_phone', a.receiver_phone,
        'evidence_reference', a.evidence_reference,
        'evidence_attachment_id', a.evidence_attachment_id,
        'note', a.note,
        'reason', a.reason,
        'actor_id', a.attempted_by,
        'attempted_at', a.attempted_at
      ) order by a.attempted_at desc, a.attempt_number desc)
      from own_business.order_delivery_attempts a where a.order_id = p_order_id
    ), '[]'::jsonb)
  ) into v_result;
  return v_result;
end;
$$;

create or replace function private.admin_record_own_delivery_attempt_with_attachment(
 p_order_id text,p_expected_lifecycle_version bigint,p_expected_shipment_version bigint,
 p_outcome text,p_recipient_name text,p_receiver_phone text,p_evidence_reference text,
 p_attachment_id uuid,p_note text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_reference text:=btrim(coalesce(p_evidence_reference,''));
        v_attempt_id uuid;v_result jsonb;v_snapshot jsonb;v_shipment_id uuid;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_attachment_id is not null and not exists(
   select 1 from own_business.order_attachments a
   where a.id=p_attachment_id and a.order_id=p_order_id and a.status='available'
 ) then raise exception 'Evidence attachment must be available and belong to this Own order' using errcode='42501'; end if;
 if lower(btrim(coalesce(p_outcome,'')))='delivered' and p_attachment_id is null then
   raise exception 'Delivered outcome requires an uploaded, available order evidence attachment' using errcode='22023';
 end if;
 if p_attachment_id is not null then v_reference:='attachment:'||p_attachment_id::text; end if;
 v_result:=private.admin_record_own_delivery_attempt(
   p_order_id,p_expected_lifecycle_version,p_expected_shipment_version,p_outcome,
   p_recipient_name,p_receiver_phone,v_reference,p_note,p_reason
 );
 select s.id into v_shipment_id from own_business.order_shipments s where s.order_id=p_order_id;
 select a.id into v_attempt_id from own_business.order_delivery_attempts a
 where a.shipment_id=v_shipment_id order by a.attempted_at desc,a.attempt_number desc limit 1;
 if p_attachment_id is not null then
   update own_business.order_delivery_attempts
   set evidence_attachment_id=p_attachment_id where id=v_attempt_id and evidence_attachment_id is null;
   if lower(btrim(coalesce(p_outcome,'')))='delivered' then
     update own_business.order_shipments set delivery_proof_attachment_id=p_attachment_id
     where id=v_shipment_id and status='delivered';
   end if;
   insert into own_business.order_shipment_events(order_id,shipment_id,event_type,actor_id,reason,payload)
   values(p_order_id,v_shipment_id,'delivery_evidence_linked',auth.uid(),btrim(p_reason),
     jsonb_build_object('attempt_id',v_attempt_id,'attachment_id',p_attachment_id));
 end if;
 v_snapshot:=private.admin_get_own_order_shipment(p_order_id);
 return jsonb_build_object('shipment_snapshot',v_snapshot,'attempt_id',v_attempt_id,
   'evidence_attachment_id',p_attachment_id,'outcome',p_outcome);
end $$;

create or replace function public.admin_record_own_delivery_attempt_with_attachment(
 p_order_id text,p_expected_lifecycle_version bigint,p_expected_shipment_version bigint,
 p_outcome text,p_recipient_name text,p_receiver_phone text,p_evidence_reference text,
 p_attachment_id uuid,p_note text,p_reason text
) returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_record_own_delivery_attempt_with_attachment($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) $$;

revoke all on function private.admin_record_own_delivery_attempt_with_attachment(text,bigint,bigint,text,text,text,text,uuid,text,text),
 public.admin_record_own_delivery_attempt_with_attachment(text,bigint,bigint,text,text,text,text,uuid,text,text)
from public,anon;
grant execute on function private.admin_record_own_delivery_attempt_with_attachment(text,bigint,bigint,text,text,text,text,uuid,text,text),
 public.admin_record_own_delivery_attempt_with_attachment(text,bigint,bigint,text,text,text,text,uuid,text,text)
to authenticated;

