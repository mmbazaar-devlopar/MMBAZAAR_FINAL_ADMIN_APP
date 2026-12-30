-- Prevent stock reservations from being created after Own order terminal/dispatched states.
create or replace function private.guard_own_order_active_reservation()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_status text;
begin
  if new.status = 'active' then
    select l.current_status into v_status
    from own_business.order_lifecycle l
    where l.order_id = new.order_id;
    if not found or v_status not in ('pending', 'confirmed', 'processing', 'packed') then
      raise exception 'Active stock reservation is not allowed for this Own order lifecycle state'
        using errcode = '23514';
    end if;
  end if;
  return new;
end;
$$;

revoke all on function private.guard_own_order_active_reservation()
from public, anon, authenticated;
drop trigger if exists own_order_active_reservation_guard
  on own_business.order_stock_reservations;
create trigger own_order_active_reservation_guard
before insert or update of status on own_business.order_stock_reservations
for each row execute function private.guard_own_order_active_reservation();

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

  perform 1 from own_business.orders o where o.id = p_order_id for update;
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

  if exists (
    select 1 from own_business.order_stock_reservations r
    where r.order_id = p_order_id and r.status = 'consumed'
  ) then
    raise exception 'Stock was already consumed; inventory recovery is required before cancellation'
      using errcode = '23514';
  end if;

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

revoke all on function private.admin_cancel_own_order(text,text,bigint,text)
from public, anon, authenticated;
grant execute on function private.admin_cancel_own_order(text,text,bigint,text)
to authenticated;
