-- Idempotent manual Own cash drawer movement recording.
alter table own_business.cash_drawer_events
  add column if not exists request_id uuid;
create unique index if not exists own_cash_drawer_events_request_id_uidx
  on own_business.cash_drawer_events(request_id)
  where request_id is not null;

create or replace function private.admin_record_own_cash_movement_v2(
  p_request_id uuid,
  p_session_id uuid,
  p_event_type text,
  p_amount numeric,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_session own_business.cash_drawer_sessions%rowtype;
  v_existing own_business.cash_drawer_events%rowtype;
  v_reason text := btrim(coalesce(p_reason, ''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null or p_session_id is null
     or p_event_type not in ('cash_in', 'cash_out')
     or p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2)
     or v_reason = '' or char_length(v_reason) > 1000 then
    raise exception 'Cash movement details are invalid' using errcode = '22023';
  end if;

  select * into v_session from own_business.cash_drawer_sessions
  where id = p_session_id for update;
  if not found then
    raise exception 'Cash drawer session not found' using errcode = 'P0002';
  end if;

  select * into v_existing from own_business.cash_drawer_events
  where request_id = p_request_id;
  if found then
    if v_existing.session_id <> p_session_id
       or v_existing.event_type <> p_event_type
       or v_existing.amount <> p_amount
       or v_existing.reason <> v_reason
       or v_existing.actor_id <> auth.uid() then
      raise exception 'Cash movement request ID was reused with different details'
        using errcode = '23505';
    end if;
    return private.admin_get_own_cash_drawer(p_session_id);
  end if;

  if v_session.status <> 'open' then
    raise exception 'Cash movement requires an open drawer session'
      using errcode = '22023';
  end if;

  insert into own_business.cash_drawer_events(
    session_id, request_id, event_type, amount, reason, actor_id
  ) values (
    p_session_id, p_request_id, p_event_type, p_amount, v_reason, auth.uid()
  );
  return private.admin_get_own_cash_drawer(p_session_id);
end;
$$;

revoke all on function private.admin_record_own_cash_movement_v2(uuid,uuid,text,numeric,text)
from public, anon, authenticated;
grant execute on function private.admin_record_own_cash_movement_v2(uuid,uuid,text,numeric,text)
to authenticated;

create or replace function public.admin_record_own_cash_movement_v2(
  p_request_id uuid, p_session_id uuid, p_event_type text,
  p_amount numeric, p_reason text
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_record_own_cash_movement_v2(
  p_request_id, p_session_id, p_event_type, p_amount, p_reason
) $$;

revoke all on function public.admin_record_own_cash_movement_v2(uuid,uuid,text,numeric,text)
from public, anon;
grant execute on function public.admin_record_own_cash_movement_v2(uuid,uuid,text,numeric,text)
to authenticated;
