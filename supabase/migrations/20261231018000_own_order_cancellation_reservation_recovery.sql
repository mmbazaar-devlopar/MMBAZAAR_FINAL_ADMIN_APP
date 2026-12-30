-- Own Business cancellation and active stock-reservation recovery.
-- Cancellation is a separate atomic workflow; generic lifecycle transitions cannot bypass it.

alter table own_business.order_fulfilment_sessions
  drop constraint if exists order_fulfilment_sessions_phase_check;
alter table own_business.order_fulfilment_sessions
  add constraint order_fulfilment_sessions_phase_check
  check (phase in ('picking', 'packing', 'qc_failed', 'qc_passed', 'packed', 'cancelled'));

alter table own_business.order_fulfilment_events
  drop constraint if exists order_fulfilment_events_event_type_check;
alter table own_business.order_fulfilment_events
  add constraint order_fulfilment_events_event_type_check
  check (event_type in (
    'picking_started', 'picked_quantity_updated', 'pack_check_updated',
    'qc_passed', 'qc_failed', 'packing_completed', 'order_cancelled'
  ));

create table if not exists own_business.order_cancellation_events (
  id uuid primary key default gen_random_uuid(),
  order_id text not null unique references own_business.orders(id) on delete restrict,
  from_status text not null,
  reason text not null check (length(btrim(reason)) between 1 and 2000),
  released_reservation_count integer not null default 0 check (released_reservation_count >= 0),
  expired_reservation_count integer not null default 0 check (expired_reservation_count >= 0),
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now()
);

alter table own_business.order_cancellation_events enable row level security;
revoke all on own_business.order_cancellation_events from public, anon, authenticated;

create or replace function private.prevent_own_order_cancellation_mutation()
returns trigger
language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  raise exception 'Own order cancellation events are immutable'
    using errcode = '55000';
end;
$$;

revoke all on function private.prevent_own_order_cancellation_mutation()
from public, anon, authenticated;
drop trigger if exists own_order_cancellation_events_immutable
  on own_business.order_cancellation_events;
create trigger own_order_cancellation_events_immutable
before update or delete on own_business.order_cancellation_events
for each row execute function private.prevent_own_order_cancellation_mutation();

create or replace function private.guard_own_order_cancellation_transition()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if new.current_status = 'cancelled' and old.current_status is distinct from 'cancelled' then
    if not exists (
      select 1 from own_business.order_cancellation_events c
      where c.order_id = new.order_id
    ) then
      raise exception 'Order cancellation must use the guarded cancellation workflow'
        using errcode = '23514';
    end if;
    if exists (
      select 1 from own_business.order_stock_reservations r
      where r.order_id = new.order_id and r.status = 'active'
    ) then
      raise exception 'Active stock reservations must be released or expired before cancellation'
        using errcode = '23514';
    end if;
    if exists (
      select 1 from own_business.order_shipments s
      where s.order_id = new.order_id and s.status in ('dispatched', 'delivered', 'returned_to_origin')
    ) then
      raise exception 'Dispatched or returned shipments cannot be cancelled through pre-dispatch cancellation'
        using errcode = '23514';
    end if;
  end if;
  return new;
end;
$$;

revoke all on function private.guard_own_order_cancellation_transition()
from public, anon, authenticated;
drop trigger if exists own_order_cancellation_transition_guard on own_business.order_lifecycle;
create trigger own_order_cancellation_transition_guard
before update of current_status on own_business.order_lifecycle
for each row execute function private.guard_own_order_cancellation_transition();

create or replace function private.admin_get_own_order_cancellation(p_order_id text)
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
  select jsonb_build_object(
    'order_id', p_order_id,
    'cancelled', c.order_id is not null,
    'from_status', coalesce(c.from_status, ''),
    'reason', coalesce(c.reason, ''),
    'released_reservation_count', coalesce(c.released_reservation_count, 0),
    'expired_reservation_count', coalesce(c.expired_reservation_count, 0),
    'actor_id', c.actor_id,
    'created_at', c.created_at
  ) into v_result
  from (select 1) seed
  left join own_business.order_cancellation_events c on c.order_id = p_order_id;
  if not exists (select 1 from own_business.orders where id = p_order_id) then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;
  return v_result;
end;
$$;

create or replace function private.admin_cancel_own_order(
  p_order_id text,
  p_expected_status text,
  p_expected_version bigint,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_current_source_status text;
  v_reason text := btrim(coalesce(p_reason, ''));
  v_expected_status text := lower(btrim(coalesce(p_expected_status, '')));
  v_existing own_business.order_cancellation_events%rowtype;
  v_released integer := 0;
  v_expired integer := 0;
  v_cancellation_id uuid;
  v_transition jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null
     or p_expected_version is null or p_expected_version < 0
     or v_reason = '' or char_length(v_reason) > 2000 then
    raise exception 'Invalid Own order cancellation request' using errcode = '22023';
  end if;
  if v_expected_status not in ('pending', 'confirmed', 'processing', 'packed') then
    raise exception 'Only pre-dispatch Own orders can be cancelled'
      using errcode = '22023';
  end if;

  select o.status into v_current_source_status
  from own_business.orders o
  where o.id = p_order_id
  for update;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select * into v_existing
  from own_business.order_cancellation_events
  where order_id = p_order_id;
  if found then
    return jsonb_build_object(
      'order_id', p_order_id,
      'status', 'cancelled',
      'idempotent_replay', true,
      'cancellation', private.admin_get_own_order_cancellation(p_order_id),
      'lifecycle', private.admin_get_own_order_lifecycle(p_order_id)
    );
  end if;

  if exists (
    select 1 from own_business.order_shipments s
    where s.order_id = p_order_id and s.status in ('dispatched', 'delivered', 'returned_to_origin')
  ) then
    raise exception 'Shipment has left the pre-dispatch cancellation boundary'
      using errcode = '22023';
  end if;

  -- Expired reservations are closed as expired; valid active reservations are
  -- explicitly released. Both events are written in this same transaction.
  with changed as (
    update own_business.order_stock_reservations
    set status = 'expired', updated_at = now()
    where order_id = p_order_id and status = 'active' and expires_at <= now()
    returning id, quantity
  )
  insert into own_business.order_stock_reservation_events(
    reservation_id, order_id, event_type, quantity, actor_id, reason
  )
  select id, p_order_id, 'expired', quantity, auth.uid(),
         'Expired during Own order cancellation'
  from changed;
  get diagnostics v_expired = row_count;

  with changed as (
    update own_business.order_stock_reservations
    set status = 'released',
        released_by = auth.uid(),
        release_reason = v_reason,
        updated_at = now()
    where order_id = p_order_id and status = 'active' and expires_at > now()
    returning id, quantity
  )
  insert into own_business.order_stock_reservation_events(
    reservation_id, order_id, event_type, quantity, actor_id, reason
  )
  select id, p_order_id, 'released', quantity, auth.uid(), v_reason
  from changed;
  get diagnostics v_released = row_count;

  insert into own_business.order_cancellation_events(
    order_id, from_status, reason, released_reservation_count,
    expired_reservation_count, actor_id
  ) values (
    p_order_id, v_expected_status, v_reason, v_released, v_expired, auth.uid()
  ) returning id into v_cancellation_id;

  update own_business.order_fulfilment_sessions
  set phase = 'cancelled', version = version + 1,
      updated_by = auth.uid(), updated_at = now()
  where order_id = p_order_id and phase <> 'cancelled';

  insert into own_business.order_fulfilment_events(
    order_id, event_type, actor_id, reason, payload
  )
  select p_order_id, 'order_cancelled', auth.uid(), v_reason,
         jsonb_build_object('cancellation_event_id', v_cancellation_id)
  where exists (
    select 1 from own_business.order_fulfilment_sessions s
    where s.order_id = p_order_id
  );

  v_transition := private.admin_transition_own_order_status(
    p_order_id, v_expected_status, p_expected_version, 'cancelled', v_reason
  );

  return jsonb_build_object(
    'order_id', p_order_id,
    'status', 'cancelled',
    'idempotent_replay', false,
    'released_reservation_count', v_released,
    'expired_reservation_count', v_expired,
    'cancellation', private.admin_get_own_order_cancellation(p_order_id),
    'lifecycle', v_transition
  );
end;
$$;

revoke all on function private.admin_get_own_order_cancellation(text),
  private.admin_cancel_own_order(text,text,bigint,text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_order_cancellation(text),
  private.admin_cancel_own_order(text,text,bigint,text)
to authenticated;

create or replace function public.admin_get_own_order_cancellation(p_order_id text)
returns jsonb language sql stable security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_order_cancellation(p_order_id) $$;

create or replace function public.admin_cancel_own_order(
  p_order_id text, p_expected_status text, p_expected_version bigint, p_reason text
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_cancel_own_order(
  p_order_id, p_expected_status, p_expected_version, p_reason
) $$;

revoke all on function public.admin_get_own_order_cancellation(text),
  public.admin_cancel_own_order(text,text,bigint,text)
from public, anon;
grant execute on function public.admin_get_own_order_cancellation(text),
  public.admin_cancel_own_order(text,text,bigint,text)
to authenticated;

comment on table own_business.order_cancellation_events is
'Immutable Own Business pre-dispatch cancellation audit with reservation recovery counts.';
