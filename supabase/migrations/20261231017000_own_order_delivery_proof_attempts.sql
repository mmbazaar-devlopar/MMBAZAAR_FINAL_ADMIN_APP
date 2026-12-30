-- Own Business proof-of-delivery and delivery-attempt ledger.
-- Failed attempts and return-to-origin are never represented as Delivered.

alter table own_business.order_shipments
  drop constraint if exists order_shipments_status_check;
alter table own_business.order_shipments
  add constraint order_shipments_status_check
  check (status in ('prepared', 'dispatched', 'delivered', 'returned_to_origin'));

alter table own_business.order_shipments
  add column if not exists returned_by uuid references auth.users(id) on delete set null,
  add column if not exists returned_at timestamptz;

alter table own_business.order_shipment_events
  drop constraint if exists order_shipment_events_event_type_check;
alter table own_business.order_shipment_events
  add constraint order_shipment_events_event_type_check
  check (event_type in (
    'shipment_prepared', 'shipment_updated', 'shipment_dispatched',
    'delivery_attempt_failed', 'delivery_confirmed', 'return_to_origin'
  ));

create table if not exists own_business.order_delivery_attempts (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
  attempt_number integer not null check (attempt_number > 0),
  outcome text not null check (
    outcome in ('delivered', 'failed', 'recipient_unavailable', 'address_issue', 'refused', 'return_to_origin')
  ),
  recipient_name text not null default '',
  receiver_phone text not null default '',
  evidence_reference text not null default '',
  note text not null default '',
  reason text not null,
  attempted_by uuid references auth.users(id) on delete set null,
  attempted_at timestamptz not null default now(),
  unique(shipment_id, attempt_number),
  check (length(recipient_name) <= 150),
  check (length(receiver_phone) <= 32),
  check (length(evidence_reference) <= 500),
  check (length(note) <= 2000),
  check (length(reason) between 1 and 2000),
  check (
    outcome <> 'delivered'
    or (length(btrim(recipient_name)) > 0 and length(btrim(evidence_reference)) > 0)
  )
);

create index if not exists own_order_delivery_attempts_order_idx
  on own_business.order_delivery_attempts(order_id, attempted_at desc, id);

alter table own_business.order_delivery_attempts enable row level security;
revoke all on own_business.order_delivery_attempts from public, anon, authenticated;

create or replace function private.prevent_own_delivery_attempt_mutation()
returns trigger
language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  raise exception 'Delivery attempt records are immutable'
    using errcode = '55000';
end;
$$;

revoke all on function private.prevent_own_delivery_attempt_mutation()
from public, anon, authenticated;
drop trigger if exists own_delivery_attempts_immutable on own_business.order_delivery_attempts;
create trigger own_delivery_attempts_immutable
before update or delete on own_business.order_delivery_attempts
for each row execute function private.prevent_own_delivery_attempt_mutation();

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

create or replace function private.admin_record_own_delivery_attempt(
  p_order_id text,
  p_expected_lifecycle_version bigint,
  p_expected_shipment_version bigint,
  p_outcome text,
  p_recipient_name text,
  p_receiver_phone text,
  p_evidence_reference text,
  p_note text,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_lifecycle_version bigint;
  v_shipment own_business.order_shipments%rowtype;
  v_attempt_number integer;
  v_attempt_id uuid;
  v_transition jsonb;
  v_outcome text := lower(btrim(coalesce(p_outcome, '')));
  v_reason text := btrim(coalesce(p_reason, ''));
  v_recipient text := btrim(coalesce(p_recipient_name, ''));
  v_evidence text := btrim(coalesce(p_evidence_reference, ''));
  v_event_type text;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if v_outcome not in (
      'delivered', 'failed', 'recipient_unavailable', 'address_issue', 'refused', 'return_to_origin'
    )
    or p_expected_lifecycle_version is null
    or p_expected_shipment_version is null
    or char_length(v_reason) not between 1 and 2000
    or char_length(v_recipient) > 150
    or char_length(coalesce(p_receiver_phone, '')) > 32
    or char_length(v_evidence) > 500
    or char_length(coalesce(p_note, '')) > 2000 then
    raise exception 'Delivery attempt details are invalid' using errcode = '22023';
  end if;
  if v_outcome = 'delivered' and (v_recipient = '' or v_evidence = '') then
    raise exception 'Delivered outcome requires recipient and proof reference'
      using errcode = '22023';
  end if;

  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  where o.id = p_order_id and l.current_status = 'dispatched'
  for update of o, l;
  if not found then
    raise exception 'Delivery attempts require a dispatched Own order'
      using errcode = '22023';
  end if;
  select version into v_lifecycle_version
  from own_business.order_lifecycle where order_id = p_order_id;
  if v_lifecycle_version <> p_expected_lifecycle_version then
    raise exception 'Order lifecycle changed; refresh delivery details'
      using errcode = '40001';
  end if;

  select * into v_shipment
  from own_business.order_shipments
  where order_id = p_order_id for update;
  if not found or v_shipment.status <> 'dispatched'
     or v_shipment.version <> p_expected_shipment_version then
    raise exception 'Dispatched shipment is missing or has changed'
      using errcode = '40001';
  end if;

  select coalesce(max(attempt_number), 0) + 1 into v_attempt_number
  from own_business.order_delivery_attempts
  where shipment_id = v_shipment.id;

  insert into own_business.order_delivery_attempts(
    order_id, shipment_id, attempt_number, outcome,
    recipient_name, receiver_phone, evidence_reference,
    note, reason, attempted_by
  ) values (
    p_order_id, v_shipment.id, v_attempt_number, v_outcome,
    v_recipient, btrim(coalesce(p_receiver_phone, '')), v_evidence,
    btrim(coalesce(p_note, '')), v_reason, auth.uid()
  ) returning id into v_attempt_id;

  if v_outcome = 'delivered' then
    update own_business.order_shipments
    set status = 'delivered',
        delivered_by = auth.uid(),
        delivered_at = now(),
        delivery_proof_reference = v_evidence,
        received_by = v_recipient,
        version = version + 1,
        updated_by = auth.uid(),
        updated_at = now()
    where order_id = p_order_id;

    v_transition := private.admin_transition_own_order_status(
      p_order_id, 'dispatched', p_expected_lifecycle_version,
      'delivered', v_reason
    );
    v_event_type := 'delivery_confirmed';
  elsif v_outcome = 'return_to_origin' then
    update own_business.order_shipments
    set status = 'returned_to_origin',
        returned_by = auth.uid(),
        returned_at = now(),
        version = version + 1,
        updated_by = auth.uid(),
        updated_at = now()
    where order_id = p_order_id;
    v_event_type := 'return_to_origin';
  else
    update own_business.order_shipments
    set version = version + 1,
        updated_by = auth.uid(),
        updated_at = now()
    where order_id = p_order_id;
    v_event_type := 'delivery_attempt_failed';
  end if;

  insert into own_business.order_shipment_events(
    order_id, shipment_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, v_shipment.id, v_event_type, auth.uid(), v_reason,
    jsonb_build_object(
      'attempt_id', v_attempt_id,
      'attempt_number', v_attempt_number,
      'outcome', v_outcome,
      'evidence_reference', v_evidence
    )
  );

  return jsonb_build_object(
    'shipment_snapshot', private.admin_get_own_order_shipment(p_order_id),
    'lifecycle', v_transition
  );
end;
$$;

revoke all on function private.admin_record_own_delivery_attempt(
  text,bigint,bigint,text,text,text,text,text,text
) from public, anon, authenticated;
grant execute on function private.admin_record_own_delivery_attempt(
  text,bigint,bigint,text,text,text,text,text,text
) to authenticated;

create or replace function public.admin_record_own_delivery_attempt(
  p_order_id text,
  p_expected_lifecycle_version bigint,
  p_expected_shipment_version bigint,
  p_outcome text,
  p_recipient_name text,
  p_receiver_phone text,
  p_evidence_reference text,
  p_note text,
  p_reason text
)
returns jsonb
language sql
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_record_own_delivery_attempt(
  p_order_id, p_expected_lifecycle_version, p_expected_shipment_version,
  p_outcome, p_recipient_name, p_receiver_phone, p_evidence_reference,
  p_note, p_reason
) $$;

revoke all on function public.admin_record_own_delivery_attempt(
  text,bigint,bigint,text,text,text,text,text,text
) from public, anon;
grant execute on function public.admin_record_own_delivery_attempt(
  text,bigint,bigint,text,text,text,text,text,text
) to authenticated;

comment on table own_business.order_delivery_attempts is
'Immutable Own shipment delivery-attempt and proof-of-delivery record. Failed/return outcomes remain distinct from Delivered.';
