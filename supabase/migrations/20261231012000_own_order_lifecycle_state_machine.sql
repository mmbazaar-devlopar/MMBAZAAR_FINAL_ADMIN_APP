-- Canonical Own Business order lifecycle state machine with optimistic concurrency.
create table if not exists own_business.order_lifecycle (
  order_id text primary key references own_business.orders(id) on delete restrict,
  current_status text not null check (
    current_status in ('pending', 'confirmed', 'processing', 'packed', 'dispatched', 'delivered', 'cancelled')
  ),
  version bigint not null default 1 check (version > 0),
  updated_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists own_business.order_lifecycle_events (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  from_status text,
  to_status text not null check (
    to_status in ('pending', 'confirmed', 'processing', 'packed', 'dispatched', 'delivered', 'cancelled')
  ),
  event_type text not null check (event_type in ('legacy_initialized', 'status_transition')),
  version bigint not null check (version > 0),
  reason text not null default '',
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now()
);

create index if not exists own_order_lifecycle_events_order_idx
  on own_business.order_lifecycle_events(order_id, created_at desc, id);

alter table own_business.order_lifecycle enable row level security;
alter table own_business.order_lifecycle_events enable row level security;
revoke all on own_business.order_lifecycle,
  own_business.order_lifecycle_events from public, anon, authenticated;

create or replace function private.admin_transition_own_order_status(
  p_order_id text,
  p_expected_status text,
  p_expected_version bigint,
  p_next_status text,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_order_status text;
  v_current_status text;
  v_next_status text := lower(btrim(coalesce(p_next_status, '')));
  v_expected_status text := lower(btrim(coalesce(p_expected_status, '')));
  v_version bigint;
  v_reason text := btrim(coalesce(p_reason, ''));
  v_event_id uuid;
  v_initialized boolean := false;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null
     or v_expected_status = '' or v_next_status = ''
     or p_expected_version is null or p_expected_version < 1
     or v_reason = '' or char_length(v_reason) > 2000 then
    raise exception 'Invalid order transition request' using errcode = '22023';
  end if;
  if v_next_status not in ('pending', 'confirmed', 'processing', 'packed', 'dispatched', 'delivered', 'cancelled') then
    raise exception 'Unsupported Own Business order status' using errcode = '22023';
  end if;

  select lower(btrim(coalesce(o.status, '')))
    into v_order_status
    from own_business.orders o
   where o.id = p_order_id
   for update;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select l.current_status, l.version
    into v_current_status, v_version
    from own_business.order_lifecycle l
   where l.order_id = p_order_id
   for update;

  if not found then
    v_current_status := case v_order_status
      when 'pending' then 'pending'
      when 'new' then 'pending'
      when 'placed' then 'pending'
      when 'order placed' then 'pending'
      when 'confirmed' then 'confirmed'
      when 'accepted' then 'confirmed'
      when 'processing' then 'processing'
      when 'in progress' then 'processing'
      when 'packed' then 'packed'
      when 'dispatched' then 'dispatched'
      when 'shipped' then 'dispatched'
      when 'delivered' then 'delivered'
      when 'completed' then 'delivered'
      when 'cancelled' then 'cancelled'
      when 'canceled' then 'cancelled'
      else null
    end;
    if v_current_status is null then
      raise exception 'Legacy order status is not mapped; manual lifecycle migration is required'
        using errcode = '22023';
    end if;

    insert into own_business.order_lifecycle(order_id, current_status, version, updated_by)
    values (p_order_id, v_current_status, 1, auth.uid())
    on conflict (order_id) do nothing;

    select l.current_status, l.version
      into v_current_status, v_version
      from own_business.order_lifecycle l
     where l.order_id = p_order_id
     for update;
    v_initialized := true;

    insert into own_business.order_lifecycle_events(
      order_id, from_status, to_status, event_type, version, reason, actor_id
    )
    select p_order_id, v_order_status, v_current_status, 'legacy_initialized',
           v_version, 'Lifecycle initialized from existing Own order status', auth.uid()
    where not exists (
      select 1 from own_business.order_lifecycle_events e
       where e.order_id = p_order_id and e.event_type = 'legacy_initialized'
    );
  end if;

  if v_current_status <> v_expected_status
     or (v_version <> p_expected_version and not (v_initialized and p_expected_version = 0 and v_version = 1)) then
    raise exception 'Order status changed; refresh the order before retrying'
      using errcode = '40001',
            detail = jsonb_build_object(
              'current_status', v_current_status,
              'current_version', v_version
            )::text;
  end if;

  if not (
    (v_current_status = 'pending' and v_next_status in ('confirmed', 'cancelled'))
    or (v_current_status = 'confirmed' and v_next_status in ('processing', 'cancelled'))
    or (v_current_status = 'processing' and v_next_status in ('packed', 'cancelled'))
    or (v_current_status = 'packed' and v_next_status in ('dispatched', 'cancelled'))
    or (v_current_status = 'dispatched' and v_next_status = 'delivered')
  ) then
    raise exception 'Transition from % to % is not allowed', v_current_status, v_next_status
      using errcode = '22023';
  end if;

  update own_business.order_lifecycle
     set current_status = v_next_status,
         version = version + 1,
         updated_by = auth.uid(),
         updated_at = now()
   where order_id = p_order_id
   returning version into v_version;

  update own_business.orders
     set status = v_next_status
   where id = p_order_id;

  insert into own_business.order_lifecycle_events(
    order_id, from_status, to_status, event_type, version, reason, actor_id
  ) values (
    p_order_id, v_current_status, v_next_status, 'status_transition',
    v_version, v_reason, auth.uid()
  ) returning id into v_event_id;

  return jsonb_build_object(
    'order_id', p_order_id, 'status', v_next_status,
    'version', v_version, 'event_id', v_event_id
  );
end;
$$;

create or replace function private.admin_get_own_order_lifecycle(
  p_order_id text
)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_order_status text;
  v_status text;
  v_version bigint;
  v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;

  select lower(btrim(coalesce(o.status, '')))
    into v_order_status
    from own_business.orders o
   where o.id = p_order_id;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select l.current_status, l.version
    into v_status, v_version
    from own_business.order_lifecycle l
   where l.order_id = p_order_id;

  if v_status is null then
    v_status := case v_order_status
      when 'pending' then 'pending'
      when 'new' then 'pending'
      when 'placed' then 'pending'
      when 'order placed' then 'pending'
      when 'confirmed' then 'confirmed'
      when 'accepted' then 'confirmed'
      when 'processing' then 'processing'
      when 'in progress' then 'processing'
      when 'packed' then 'packed'
      when 'dispatched' then 'dispatched'
      when 'shipped' then 'dispatched'
      when 'delivered' then 'delivered'
      when 'completed' then 'delivered'
      when 'cancelled' then 'cancelled'
      when 'canceled' then 'cancelled'
      else null
    end;
    v_version := 0;
  end if;

  select jsonb_build_object(
    'order_id', p_order_id,
    'status', v_status,
    'version', v_version,
    'can_transition', v_status in ('pending', 'confirmed', 'processing', 'packed', 'dispatched'),
    'events', coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id', e.id,
        'from_status', e.from_status,
        'to_status', e.to_status,
        'event_type', e.event_type,
        'version', e.version,
        'reason', e.reason,
        'actor_id', e.actor_id,
        'created_at', e.created_at
      ) order by e.created_at desc, e.id desc)
      from own_business.order_lifecycle_events e
      where e.order_id = p_order_id
    ), '[]'::jsonb)
  ) into v_result;

  return v_result;
end;
$$;

revoke all on function private.admin_transition_own_order_status(text,text,bigint,text,text),
  private.admin_get_own_order_lifecycle(text)
from public, anon, authenticated;
grant execute on function private.admin_transition_own_order_status(text,text,bigint,text,text),
  private.admin_get_own_order_lifecycle(text)
to authenticated;

create or replace function public.admin_transition_own_order_status(
  p_order_id text,
  p_expected_status text,
  p_expected_version bigint,
  p_next_status text,
  p_reason text
)
returns jsonb
language sql
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_transition_own_order_status(
  p_order_id, p_expected_status, p_expected_version, p_next_status, p_reason
) $$;

create or replace function public.admin_get_own_order_lifecycle(p_order_id text)
returns jsonb
language sql
stable
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_order_lifecycle(p_order_id) $$;

revoke all on function public.admin_transition_own_order_status(text,text,bigint,text,text),
  public.admin_get_own_order_lifecycle(text)
from public, anon;
grant execute on function public.admin_transition_own_order_status(text,text,bigint,text,text),
  public.admin_get_own_order_lifecycle(text)
to authenticated;

comment on table own_business.order_lifecycle is
'Canonical Own Business order status and optimistic concurrency version.';
comment on table own_business.order_lifecycle_events is
'Append-only Own Business order status history with actor, reason and version.';
