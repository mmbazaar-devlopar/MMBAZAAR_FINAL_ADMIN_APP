-- Own Business only: pick, pack checklist and QC workflow.
-- Packing is guarded at the canonical lifecycle table; stock and payment remain separate.

create table if not exists own_business.order_fulfilment_sessions (
  order_id text primary key references own_business.orders(id) on delete restrict,
  phase text not null default 'picking'
    check (phase in ('picking', 'packing', 'qc_failed', 'qc_passed', 'packed')),
  version bigint not null default 1 check (version > 0),
  started_by uuid references auth.users(id) on delete set null,
  updated_by uuid references auth.users(id) on delete set null,
  started_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  packed_at timestamptz
);

create table if not exists own_business.order_fulfilment_items (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  order_item_id uuid not null references own_business.order_items(id) on delete restrict,
  expected_quantity integer not null check (expected_quantity > 0),
  picked_quantity integer not null default 0 check (picked_quantity >= 0),
  qc_status text not null default 'pending' check (qc_status in ('pending', 'passed', 'failed')),
  qc_note text not null default '',
  picked_by uuid references auth.users(id) on delete set null,
  qc_by uuid references auth.users(id) on delete set null,
  picked_at timestamptz,
  qc_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(order_id, order_item_id)
);

create table if not exists own_business.order_pack_checks (
  order_id text not null references own_business.orders(id) on delete restrict,
  check_key text not null check (
    check_key in ('item_identity', 'quantity_match', 'package_integrity', 'shipping_label')
  ),
  label text not null,
  is_required boolean not null default true,
  is_checked boolean not null default false,
  checked_by uuid references auth.users(id) on delete set null,
  checked_at timestamptz,
  note text not null default '',
  primary key(order_id, check_key)
);

create table if not exists own_business.order_fulfilment_events (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  event_type text not null check (
    event_type in (
      'picking_started', 'picked_quantity_updated', 'pack_check_updated',
      'qc_passed', 'qc_failed', 'packing_completed'
    )
  ),
  order_item_id uuid references own_business.order_items(id) on delete restrict,
  check_key text,
  actor_id uuid references auth.users(id) on delete set null,
  reason text not null default '',
  payload jsonb not null default '{}'::jsonb check (jsonb_typeof(payload) = 'object'),
  created_at timestamptz not null default now()
);

create index if not exists own_order_fulfilment_events_order_idx
  on own_business.order_fulfilment_events(order_id, created_at desc, id);

alter table own_business.order_fulfilment_sessions enable row level security;
alter table own_business.order_fulfilment_items enable row level security;
alter table own_business.order_pack_checks enable row level security;
alter table own_business.order_fulfilment_events enable row level security;
revoke all on own_business.order_fulfilment_sessions,
  own_business.order_fulfilment_items,
  own_business.order_pack_checks,
  own_business.order_fulfilment_events
from public, anon, authenticated;

create or replace function private.guard_own_order_packed_transition()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if new.current_status = 'packed' and old.current_status is distinct from 'packed' then
    if not exists (
      select 1 from own_business.order_fulfilment_sessions s
      where s.order_id = new.order_id and s.phase = 'qc_passed'
    ) then
      raise exception 'Order cannot enter packed state before QC passes'
        using errcode = '23514';
    end if;
    if (select count(*) from own_business.order_fulfilment_items where order_id = new.order_id)
       <> (select count(*) from own_business.order_items where order_id = new.order_id)
       or exists (
      select 1
      from own_business.order_fulfilment_items fi
      where fi.order_id = new.order_id
        and (fi.picked_quantity <> fi.expected_quantity or fi.qc_status <> 'passed')
    ) or not exists (
      select 1 from own_business.order_fulfilment_items fi
      where fi.order_id = new.order_id
    ) then
      raise exception 'Every order line must be fully picked and QC passed'
        using errcode = '23514';
    end if;
    if exists (
      select 1 from own_business.order_pack_checks pc
      where pc.order_id = new.order_id
        and pc.is_required and not pc.is_checked
    ) or not exists (
      select 1 from own_business.order_pack_checks pc
      where pc.order_id = new.order_id
    ) then
      raise exception 'All required packing checks must be complete'
        using errcode = '23514';
    end if;
  end if;
  return new;
end;
$$;

revoke all on function private.guard_own_order_packed_transition()
from public, anon, authenticated;
drop trigger if exists own_order_packed_transition_guard on own_business.order_lifecycle;
create trigger own_order_packed_transition_guard
before update of current_status on own_business.order_lifecycle
for each row execute function private.guard_own_order_packed_transition();

create or replace function private.admin_get_own_order_fulfilment(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_result jsonb;
  v_phase text := 'not_started';
  v_version bigint := 0;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if not exists (select 1 from own_business.orders where id = p_order_id) then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select s.phase, s.version into v_phase, v_version
  from own_business.order_fulfilment_sessions s
  where s.order_id = p_order_id;

  select jsonb_build_object(
    'order_id', p_order_id,
    'phase', coalesce(v_phase, 'not_started'),
    'version', coalesce(v_version, 0),
    'items', coalesce((
      select jsonb_agg(jsonb_build_object(
        'order_item_id', fi.order_item_id,
        'product_id', oi.product_id,
        'product_title', oi.product_title_snapshot,
        'expected_quantity', fi.expected_quantity,
        'picked_quantity', fi.picked_quantity,
        'qc_status', fi.qc_status,
        'qc_note', fi.qc_note,
        'picked_at', fi.picked_at,
        'qc_at', fi.qc_at
      ) order by oi.item_index)
      from own_business.order_fulfilment_items fi
      join own_business.order_items oi on oi.id = fi.order_item_id
      where fi.order_id = p_order_id
    ), '[]'::jsonb),
    'checks', coalesce((
      select jsonb_agg(jsonb_build_object(
        'check_key', pc.check_key,
        'label', pc.label,
        'required', pc.is_required,
        'checked', pc.is_checked,
        'note', pc.note,
        'checked_at', pc.checked_at
      ) order by pc.check_key)
      from own_business.order_pack_checks pc
      where pc.order_id = p_order_id
    ), '[]'::jsonb),
    'events', coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id', e.id,
        'event_type', e.event_type,
        'order_item_id', e.order_item_id,
        'check_key', e.check_key,
        'actor_id', e.actor_id,
        'reason', e.reason,
        'payload', e.payload,
        'created_at', e.created_at
      ) order by e.created_at desc, e.id desc)
      from own_business.order_fulfilment_events e
      where e.order_id = p_order_id
    ), '[]'::jsonb)
  ) into v_result;
  return v_result;
end;
$$;

create or replace function private.admin_start_own_order_picking(p_order_id text)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_inserted_count integer := 0;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  where o.id = p_order_id and l.current_status = 'processing'
  for update of o, l;
  if not found then
    raise exception 'Only processing Own orders can enter picking'
      using errcode = '22023';
  end if;
  if not exists (
    select 1 from own_business.order_items oi where oi.order_id = p_order_id
  ) or exists (
    select 1 from own_business.order_items oi
    where oi.order_id = p_order_id
      and (oi.source_owner <> 'own' or oi.quantity_snapshot is null or oi.quantity_snapshot <= 0)
  ) then
    raise exception 'Picking requires complete Own order lines with positive quantities'
      using errcode = '23514';
  end if;
  insert into own_business.order_fulfilment_sessions(order_id, phase, started_by, updated_by)
  values (p_order_id, 'picking', auth.uid(), auth.uid())
  on conflict (order_id) do nothing;
  get diagnostics v_inserted_count = row_count;

  if v_inserted_count > 0 then
    insert into own_business.order_fulfilment_items(
      order_id, order_item_id, expected_quantity
    )
    select oi.order_id, oi.id, oi.quantity_snapshot
    from own_business.order_items oi
    where oi.order_id = p_order_id and oi.quantity_snapshot > 0;

    insert into own_business.order_pack_checks(order_id, check_key, label, is_required)
    values
      (p_order_id, 'item_identity', 'পণ্য ও অর্ডার মিলেছে', true),
      (p_order_id, 'quantity_match', 'পণ্যের পরিমাণ মিলেছে', true),
      (p_order_id, 'package_integrity', 'প্যাকেজ অক্ষত ও সুরক্ষিত', true),
      (p_order_id, 'shipping_label', 'শিপিং লেবেল প্রস্তুত', true);

    insert into own_business.order_fulfilment_events(
      order_id, event_type, actor_id, reason, payload
    ) values (
      p_order_id, 'picking_started', auth.uid(),
      'Own order picking workflow started',
      jsonb_build_object('line_count', (select count(*) from own_business.order_items where order_id = p_order_id))
    );
  end if;
  return private.admin_get_own_order_fulfilment(p_order_id);
end;
$$;

create or replace function private.admin_update_own_order_picked_quantity(
  p_order_id text,
  p_order_item_id uuid,
  p_picked_quantity integer,
  p_expected_version bigint,
  p_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_phase text;
  v_version bigint;
  v_expected integer;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_picked_quantity is null or p_picked_quantity < 0 or p_expected_version is null then
    raise exception 'Invalid picked quantity update' using errcode = '22023';
  end if;
  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  where o.id = p_order_id and l.current_status = 'processing'
  for update of o, l;
  if not found then
    raise exception 'Pick/pack/QC is available only while the Own order is processing'
      using errcode = '22023';
  end if;
  select phase, version into v_phase, v_version
  from own_business.order_fulfilment_sessions
  where order_id = p_order_id for update;
  if not found or v_phase not in ('picking', 'packing', 'qc_failed') then
    raise exception 'Picking session is not editable' using errcode = '22023';
  end if;
  if v_version <> p_expected_version then
    raise exception 'Fulfilment session changed; refresh before retrying'
      using errcode = '40001';
  end if;
  select expected_quantity into v_expected
  from own_business.order_fulfilment_items
  where order_id = p_order_id and order_item_id = p_order_item_id
  for update;
  if not found or p_picked_quantity > v_expected then
    raise exception 'Picked quantity must be between zero and ordered quantity'
      using errcode = '22023';
  end if;
  update own_business.order_fulfilment_items
  set picked_quantity = p_picked_quantity,
      picked_by = auth.uid(),
      picked_at = now(),
      qc_status = 'pending',
      qc_note = '',
      qc_by = null,
      qc_at = null,
      updated_at = now()
  where order_id = p_order_id and order_item_id = p_order_item_id;

  update own_business.order_fulfilment_sessions
  set phase = 'picking', version = version + 1, updated_by = auth.uid(), updated_at = now()
  where order_id = p_order_id;

  insert into own_business.order_fulfilment_events(
    order_id, event_type, order_item_id, actor_id, reason, payload
  ) values (
    p_order_id, 'picked_quantity_updated', p_order_item_id, auth.uid(),
    btrim(coalesce(p_reason, '')),
    jsonb_build_object('picked_quantity', p_picked_quantity, 'expected_quantity', v_expected)
  );
  return private.admin_get_own_order_fulfilment(p_order_id);
end;
$$;

create or replace function private.admin_update_own_order_pack_check(
  p_order_id text,
  p_check_key text,
  p_checked boolean,
  p_expected_version bigint,
  p_note text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_phase text;
  v_version bigint;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_check_key not in ('item_identity', 'quantity_match', 'package_integrity', 'shipping_label')
     or p_checked is null or p_expected_version is null
     or char_length(coalesce(p_note, '')) > 1000 then
    raise exception 'Invalid packing checklist update' using errcode = '22023';
  end if;
  select phase, version into v_phase, v_version
  from own_business.order_fulfilment_sessions
  where order_id = p_order_id for update;
  if not found or v_phase not in ('picking', 'packing', 'qc_failed') then
    raise exception 'Packing checklist is not editable' using errcode = '22023';
  end if;
  if v_version <> p_expected_version then
    raise exception 'Fulfilment session changed; refresh before retrying'
      using errcode = '40001';
  end if;

  update own_business.order_pack_checks
  set is_checked = p_checked,
      checked_by = case when p_checked then auth.uid() else null end,
      checked_at = case when p_checked then now() else null end,
      note = btrim(coalesce(p_note, ''))
  where order_id = p_order_id and check_key = p_check_key;
  if not found then
    raise exception 'Packing checklist item not found' using errcode = 'P0002';
  end if;

  update own_business.order_fulfilment_sessions
  set phase = 'packing', version = version + 1, updated_by = auth.uid(), updated_at = now()
  where order_id = p_order_id;

  insert into own_business.order_fulfilment_events(
    order_id, event_type, check_key, actor_id, reason, payload
  ) values (
    p_order_id, 'pack_check_updated', p_check_key, auth.uid(),
    btrim(coalesce(p_note, '')),
    jsonb_build_object('checked', p_checked)
  );
  return private.admin_get_own_order_fulfilment(p_order_id);
end;
$$;

create or replace function private.admin_record_own_order_qc(
  p_order_id text,
  p_passed boolean,
  p_expected_version bigint,
  p_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_phase text;
  v_version bigint;
  v_event text;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_passed is null or p_expected_version is null
     or char_length(coalesce(p_reason, '')) > 2000
     or (not p_passed and nullif(btrim(coalesce(p_reason, '')), '') is null) then
    raise exception 'QC decision and a failure reason are required' using errcode = '22023';
  end if;
  select phase, version into v_phase, v_version
  from own_business.order_fulfilment_sessions
  where order_id = p_order_id for update;
  if not found or v_phase not in ('picking', 'packing', 'qc_failed') then
    raise exception 'QC is not available in the current fulfilment phase'
      using errcode = '22023';
  end if;
  if v_version <> p_expected_version then
    raise exception 'Fulfilment session changed; refresh before QC'
      using errcode = '40001';
  end if;

  if p_passed and (
    (select count(*) from own_business.order_fulfilment_items where order_id = p_order_id)
      <> (select count(*) from own_business.order_items where order_id = p_order_id)
    or exists (
      select 1 from own_business.order_fulfilment_items fi
      where fi.order_id = p_order_id
        and fi.picked_quantity <> fi.expected_quantity
    )
    or not exists (
      select 1 from own_business.order_fulfilment_items fi
      where fi.order_id = p_order_id
    )
    or exists (
      select 1 from own_business.order_pack_checks pc
      where pc.order_id = p_order_id and pc.is_required and not pc.is_checked
    )
    or not exists (
      select 1 from own_business.order_pack_checks pc where pc.order_id = p_order_id
    )
  ) then
    raise exception 'All quantities and required pack checks must be complete before QC pass'
      using errcode = '23514';
  end if;

  update own_business.order_fulfilment_items
  set qc_status = case when p_passed then 'passed' else 'failed' end,
      qc_note = btrim(coalesce(p_reason, '')),
      qc_by = auth.uid(), qc_at = now(), updated_at = now()
  where order_id = p_order_id;

  update own_business.order_fulfilment_sessions
  set phase = case when p_passed then 'qc_passed' else 'qc_failed' end,
      version = version + 1, updated_by = auth.uid(), updated_at = now()
  where order_id = p_order_id;

  v_event := case when p_passed then 'qc_passed' else 'qc_failed' end;
  insert into own_business.order_fulfilment_events(
    order_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, v_event, auth.uid(), btrim(coalesce(p_reason, '')),
    jsonb_build_object('line_count', (
      select count(*) from own_business.order_fulfilment_items where order_id = p_order_id
    ))
  );
  return private.admin_get_own_order_fulfilment(p_order_id);
end;
$$;

create or replace function private.admin_complete_own_order_packing(
  p_order_id text,
  p_expected_lifecycle_version bigint,
  p_expected_fulfilment_version bigint,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_session own_business.order_fulfilment_sessions%rowtype;
  v_transition jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_reason, '')), '') is null
     or char_length(p_reason) > 2000 then
    raise exception 'Packing completion reason is required' using errcode = '22023';
  end if;

  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  where o.id = p_order_id and l.current_status = 'processing'
  for update of o, l;
  if not found then
    raise exception 'Pick/pack/QC is available only while the Own order is processing'
      using errcode = '22023';
  end if;
  select * into v_session
  from own_business.order_fulfilment_sessions
  where order_id = p_order_id for update;
  if not found or v_session.phase <> 'qc_passed'
     or v_session.version <> p_expected_fulfilment_version then
    raise exception 'QC-passed fulfilment snapshot is stale or unavailable'
      using errcode = '40001';
  end if;

  v_transition := private.admin_transition_own_order_status(
    p_order_id, 'processing', p_expected_lifecycle_version,
    'packed', btrim(p_reason)
  );

  update own_business.order_fulfilment_sessions
  set phase = 'packed', version = version + 1,
      updated_by = auth.uid(), updated_at = now(), packed_at = now()
  where order_id = p_order_id;

  insert into own_business.order_fulfilment_events(
    order_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, 'packing_completed', auth.uid(), btrim(p_reason),
    jsonb_build_object('lifecycle_version', v_transition->'version')
  );

  return jsonb_build_object(
    'lifecycle', v_transition,
    'fulfilment', private.admin_get_own_order_fulfilment(p_order_id)
  );
end;
$$;

revoke all on function private.admin_get_own_order_fulfilment(text),
  private.admin_start_own_order_picking(text),
  private.admin_update_own_order_picked_quantity(text,uuid,integer,bigint,text),
  private.admin_update_own_order_pack_check(text,text,boolean,bigint,text),
  private.admin_record_own_order_qc(text,boolean,bigint,text),
  private.admin_complete_own_order_packing(text,bigint,bigint,text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_order_fulfilment(text),
  private.admin_start_own_order_picking(text),
  private.admin_update_own_order_picked_quantity(text,uuid,integer,bigint,text),
  private.admin_update_own_order_pack_check(text,text,boolean,bigint,text),
  private.admin_record_own_order_qc(text,boolean,bigint,text),
  private.admin_complete_own_order_packing(text,bigint,bigint,text)
to authenticated;

create or replace function public.admin_get_own_order_fulfilment(p_order_id text)
returns jsonb language sql stable security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_order_fulfilment(p_order_id) $$;

create or replace function public.admin_start_own_order_picking(p_order_id text)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_start_own_order_picking(p_order_id) $$;

create or replace function public.admin_update_own_order_picked_quantity(
  p_order_id text, p_order_item_id uuid, p_picked_quantity integer,
  p_expected_version bigint, p_reason text default ''
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_update_own_order_picked_quantity(
  p_order_id, p_order_item_id, p_picked_quantity, p_expected_version, p_reason
) $$;

create or replace function public.admin_update_own_order_pack_check(
  p_order_id text, p_check_key text, p_checked boolean,
  p_expected_version bigint, p_note text default ''
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_update_own_order_pack_check(
  p_order_id, p_check_key, p_checked, p_expected_version, p_note
) $$;

create or replace function public.admin_record_own_order_qc(
  p_order_id text, p_passed boolean, p_expected_version bigint, p_reason text default ''
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_record_own_order_qc(
  p_order_id, p_passed, p_expected_version, p_reason
) $$;

create or replace function public.admin_complete_own_order_packing(
  p_order_id text, p_expected_lifecycle_version bigint,
  p_expected_fulfilment_version bigint, p_reason text
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_complete_own_order_packing(
  p_order_id, p_expected_lifecycle_version, p_expected_fulfilment_version, p_reason
) $$;

revoke all on function public.admin_get_own_order_fulfilment(text),
  public.admin_start_own_order_picking(text),
  public.admin_update_own_order_picked_quantity(text,uuid,integer,bigint,text),
  public.admin_update_own_order_pack_check(text,text,boolean,bigint,text),
  public.admin_record_own_order_qc(text,boolean,bigint,text),
  public.admin_complete_own_order_packing(text,bigint,bigint,text)
from public, anon;
grant execute on function public.admin_get_own_order_fulfilment(text),
  public.admin_start_own_order_picking(text),
  public.admin_update_own_order_picked_quantity(text,uuid,integer,bigint,text),
  public.admin_update_own_order_pack_check(text,text,boolean,bigint,text),
  public.admin_record_own_order_qc(text,boolean,bigint,text),
  public.admin_complete_own_order_packing(text,bigint,bigint,text)
to authenticated;

comment on table own_business.order_fulfilment_sessions is
'Own-only pick/pack/QC workflow state with optimistic concurrency version.';
comment on table own_business.order_fulfilment_events is
'Append-only Own order pick/pack/QC actor and reason audit trail.';
