-- Own Business shipment assignment and dispatch workflow.
-- Manual carrier records are supported; no external courier API is assumed.

create table if not exists own_business.order_shipments (
  id uuid primary key default gen_random_uuid(),
  order_id text not null unique references own_business.orders(id) on delete restrict,
  carrier_type text not null check (carrier_type in ('manual', 'courier')),
  carrier_name text not null check (length(btrim(carrier_name)) between 1 and 120),
  carrier_contact text not null default '',
  tracking_reference text not null default '',
  tracking_url text not null default '',
  dispatch_note text not null default '',
  dispatch_evidence_reference text not null default '',
  status text not null default 'prepared' check (status in ('prepared', 'dispatched', 'delivered')),
  version bigint not null default 1 check (version > 0),
  prepared_by uuid references auth.users(id) on delete set null,
  updated_by uuid references auth.users(id) on delete set null,
  dispatched_by uuid references auth.users(id) on delete set null,
  dispatched_at timestamptz,
  delivered_by uuid references auth.users(id) on delete set null,
  delivered_at timestamptz,
  delivery_proof_reference text not null default '',
  received_by text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists own_business.order_shipment_events (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
  event_type text not null check (
    event_type in ('shipment_prepared', 'shipment_updated', 'shipment_dispatched', 'delivery_confirmed')
  ),
  actor_id uuid references auth.users(id) on delete set null,
  reason text not null default '',
  payload jsonb not null default '{}'::jsonb check (jsonb_typeof(payload) = 'object'),
  created_at timestamptz not null default now()
);

create index if not exists own_order_shipment_events_order_idx
  on own_business.order_shipment_events(order_id, created_at desc, id);

alter table own_business.order_shipments enable row level security;
alter table own_business.order_shipment_events enable row level security;
revoke all on own_business.order_shipments, own_business.order_shipment_events
from public, anon, authenticated;

create or replace function private.guard_own_order_shipment_lifecycle()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if new.current_status = 'dispatched' and old.current_status is distinct from 'dispatched' then
    if not exists (
      select 1 from own_business.order_shipments s
      where s.order_id = new.order_id
        and s.status in ('dispatched', 'delivered')
        and s.carrier_name <> ''
        and s.dispatched_at is not null
    ) then
      raise exception 'Order cannot be dispatched without a prepared shipment record'
        using errcode = '23514';
    end if;
  end if;
  if new.current_status = 'delivered' and old.current_status is distinct from 'delivered' then
    if not exists (
      select 1 from own_business.order_shipments s
      where s.order_id = new.order_id
        and s.status = 'delivered'
        and s.delivered_at is not null
        and s.delivery_proof_reference <> ''
    ) then
      raise exception 'Order cannot be marked delivered without delivery proof'
        using errcode = '23514';
    end if;
  end if;
  return new;
end;
$$;

revoke all on function private.guard_own_order_shipment_lifecycle()
from public, anon, authenticated;
drop trigger if exists own_order_shipment_lifecycle_guard on own_business.order_lifecycle;
create trigger own_order_shipment_lifecycle_guard
before update of current_status on own_business.order_lifecycle
for each row execute function private.guard_own_order_shipment_lifecycle();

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
        'received_by', s.received_by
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
    ), '[]'::jsonb)
  ) into v_result;
  return v_result;
end;
$$;

create or replace function private.admin_save_own_order_shipment(
  p_order_id text,
  p_expected_lifecycle_version bigint,
  p_expected_shipment_version bigint,
  p_carrier_type text,
  p_carrier_name text,
  p_carrier_contact text default '',
  p_tracking_reference text default '',
  p_tracking_url text default '',
  p_dispatch_note text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_status text;
  v_lifecycle_version bigint;
  v_shipment own_business.order_shipments%rowtype;
  v_new boolean := false;
  v_carrier_type text := lower(btrim(coalesce(p_carrier_type, '')));
  v_carrier_name text := btrim(coalesce(p_carrier_name, ''));
  v_tracking_url text := btrim(coalesce(p_tracking_url, ''));
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if char_length(v_carrier_name) not between 1 and 120
     or v_carrier_type not in ('manual', 'courier')
     or char_length(coalesce(p_carrier_contact, '')) > 80
     or char_length(coalesce(p_tracking_reference, '')) > 160
     or char_length(v_tracking_url) > 500
     or char_length(coalesce(p_dispatch_note, '')) > 2000
     or p_expected_lifecycle_version is null
     or p_expected_shipment_version is null then
    raise exception 'Shipment assignment details are invalid' using errcode = '22023';
  end if;
  if v_tracking_url <> '' and v_tracking_url !~* '^https?://' then
    raise exception 'Tracking URL must use HTTP or HTTPS' using errcode = '22023';
  end if;

  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  where o.id = p_order_id and l.current_status = 'packed'
  for update of o, l;
  if not found then
    raise exception 'Shipment can only be prepared for a packed Own order'
      using errcode = '22023';
  end if;
  select current_status, version into v_status, v_lifecycle_version
  from own_business.order_lifecycle where order_id = p_order_id;
  if v_lifecycle_version <> p_expected_lifecycle_version then
    raise exception 'Order lifecycle changed; refresh shipment details'
      using errcode = '40001';
  end if;

  select * into v_shipment
  from own_business.order_shipments where order_id = p_order_id for update;
  if not found then
    if p_expected_shipment_version <> 0 then
      raise exception 'Shipment version is stale' using errcode = '40001';
    end if;
    insert into own_business.order_shipments(
      order_id, carrier_type, carrier_name, carrier_contact,
      tracking_reference, tracking_url, dispatch_note,
      prepared_by, updated_by
    ) values (
      p_order_id, v_carrier_type, v_carrier_name,
      btrim(coalesce(p_carrier_contact, '')),
      btrim(coalesce(p_tracking_reference, '')), v_tracking_url,
      btrim(coalesce(p_dispatch_note, '')), auth.uid(), auth.uid()
    ) returning * into v_shipment;
    v_new := true;
  else
    if v_shipment.status <> 'prepared' or v_shipment.version <> p_expected_shipment_version then
      raise exception 'Shipment is already dispatched or has changed'
        using errcode = '40001';
    end if;
    update own_business.order_shipments
    set carrier_type = v_carrier_type,
        carrier_name = v_carrier_name,
        carrier_contact = btrim(coalesce(p_carrier_contact, '')),
        tracking_reference = btrim(coalesce(p_tracking_reference, '')),
        tracking_url = v_tracking_url,
        dispatch_note = btrim(coalesce(p_dispatch_note, '')),
        version = version + 1,
        updated_by = auth.uid(),
        updated_at = now()
    where order_id = p_order_id
    returning * into v_shipment;
  end if;

  insert into own_business.order_shipment_events(
    order_id, shipment_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, v_shipment.id,
    case when v_new then 'shipment_prepared' else 'shipment_updated' end,
    auth.uid(), btrim(coalesce(p_dispatch_note, '')),
    jsonb_build_object(
      'carrier_type', v_shipment.carrier_type,
      'carrier_name', v_shipment.carrier_name,
      'tracking_reference', v_shipment.tracking_reference
    )
  );
  return private.admin_get_own_order_shipment(p_order_id);
end;
$$;

create or replace function private.admin_dispatch_own_order_shipment(
  p_order_id text,
  p_expected_lifecycle_version bigint,
  p_expected_shipment_version bigint,
  p_dispatch_reason text,
  p_evidence_reference text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_shipment own_business.order_shipments%rowtype;
  v_transition jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_dispatch_reason, '')), '') is null
     or char_length(p_dispatch_reason) > 2000
     or char_length(coalesce(p_evidence_reference, '')) > 500 then
    raise exception 'Dispatch reason or evidence reference is invalid'
      using errcode = '22023';
  end if;

  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  where o.id = p_order_id and l.current_status = 'packed'
  for update of o, l;
  if not found then
    raise exception 'Only packed Own orders can be dispatched'
      using errcode = '22023';
  end if;

  select * into v_shipment
  from own_business.order_shipments
  where order_id = p_order_id for update;
  if not found or v_shipment.status <> 'prepared'
     or v_shipment.version <> p_expected_shipment_version then
    raise exception 'Prepared shipment is missing or has changed'
      using errcode = '40001';
  end if;

  update own_business.order_shipments
  set status = 'dispatched',
      dispatch_evidence_reference = btrim(coalesce(p_evidence_reference, '')),
      dispatched_by = auth.uid(),
      dispatched_at = now(),
      version = version + 1,
      updated_by = auth.uid(),
      updated_at = now()
  where order_id = p_order_id
  returning * into v_shipment;

  v_transition := private.admin_transition_own_order_status(
    p_order_id, 'packed', p_expected_lifecycle_version,
    'dispatched', btrim(p_dispatch_reason)
  );

  insert into own_business.order_shipment_events(
    order_id, shipment_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, v_shipment.id, 'shipment_dispatched', auth.uid(),
    btrim(p_dispatch_reason),
    jsonb_build_object(
      'dispatched_at', v_shipment.dispatched_at,
      'tracking_reference', v_shipment.tracking_reference,
      'evidence_reference', v_shipment.dispatch_evidence_reference,
      'lifecycle_version', v_transition->'version'
    )
  );

  return jsonb_build_object(
    'shipment', private.admin_get_own_order_shipment(p_order_id)->'shipment',
    'events', private.admin_get_own_order_shipment(p_order_id)->'events',
    'lifecycle', v_transition
  );
end;
$$;

revoke all on function private.admin_get_own_order_shipment(text),
  private.admin_save_own_order_shipment(text,bigint,bigint,text,text,text,text,text,text),
  private.admin_dispatch_own_order_shipment(text,bigint,bigint,text,text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_order_shipment(text),
  private.admin_save_own_order_shipment(text,bigint,bigint,text,text,text,text,text,text),
  private.admin_dispatch_own_order_shipment(text,bigint,bigint,text,text)
to authenticated;

create or replace function public.admin_get_own_order_shipment(p_order_id text)
returns jsonb language sql stable security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_order_shipment(p_order_id) $$;

create or replace function public.admin_save_own_order_shipment(
  p_order_id text, p_expected_lifecycle_version bigint,
  p_expected_shipment_version bigint, p_carrier_type text, p_carrier_name text,
  p_carrier_contact text default '', p_tracking_reference text default '',
  p_tracking_url text default '', p_dispatch_note text default ''
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_save_own_order_shipment(
  p_order_id, p_expected_lifecycle_version, p_expected_shipment_version,
  p_carrier_type, p_carrier_name, p_carrier_contact, p_tracking_reference,
  p_tracking_url, p_dispatch_note
) $$;

create or replace function public.admin_dispatch_own_order_shipment(
  p_order_id text, p_expected_lifecycle_version bigint,
  p_expected_shipment_version bigint, p_dispatch_reason text,
  p_evidence_reference text default ''
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_dispatch_own_order_shipment(
  p_order_id, p_expected_lifecycle_version, p_expected_shipment_version,
  p_dispatch_reason, p_evidence_reference
) $$;

revoke all on function public.admin_get_own_order_shipment(text),
  public.admin_save_own_order_shipment(text,bigint,bigint,text,text,text,text,text,text),
  public.admin_dispatch_own_order_shipment(text,bigint,bigint,text,text)
from public, anon;
grant execute on function public.admin_get_own_order_shipment(text),
  public.admin_save_own_order_shipment(text,bigint,bigint,text,text,text,text,text,text),
  public.admin_dispatch_own_order_shipment(text,bigint,bigint,text,text)
to authenticated;

comment on table own_business.order_shipments is
'Own Business only shipment/carrier assignment and dispatch state; no Supplier or Reseller shipment records.';
comment on table own_business.order_shipment_events is
'Append-only Own shipment preparation and dispatch event history.';
