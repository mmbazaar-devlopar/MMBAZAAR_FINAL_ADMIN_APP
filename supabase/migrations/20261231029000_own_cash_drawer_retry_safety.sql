-- Make cash drawer open/close operations safe to retry after uncertain responses.

create or replace function private.admin_open_own_cash_drawer(
  p_drawer_key text,
  p_business_date date,
  p_opening_float numeric,
  p_note text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_session_id uuid;
  v_existing own_business.cash_drawer_sessions%rowtype;
  v_key text := btrim(coalesce(p_drawer_key, ''));
  v_note text := btrim(coalesce(p_note, ''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if v_key = '' or char_length(v_key) > 60 or p_business_date is null
     or p_opening_float is null or p_opening_float < 0
     or p_opening_float <> round(p_opening_float, 2)
     or char_length(v_note) > 1000 then
    raise exception 'Cash drawer opening details are invalid' using errcode = '22023';
  end if;

  select * into v_existing
  from own_business.cash_drawer_sessions
  where status = 'open'
  for update;
  if found then
    if v_existing.drawer_key = v_key
       and v_existing.business_date = p_business_date
       and v_existing.opening_float = p_opening_float
       and v_existing.note = v_note
       and v_existing.opened_by = auth.uid() then
      return private.admin_get_own_cash_drawer(v_existing.id);
    end if;
    raise exception 'Another Own cash drawer session is already open'
      using errcode = '23505';
  end if;

  insert into own_business.cash_drawer_sessions(
    drawer_key, business_date, opening_float, note, opened_by
  ) values (
    v_key, p_business_date, p_opening_float, v_note, auth.uid()
  ) returning id into v_session_id;

  insert into own_business.cash_drawer_events(
    session_id, event_type, amount, reason, actor_id
  ) values (
    v_session_id, 'drawer_opened', p_opening_float, v_note, auth.uid()
  );
  return private.admin_get_own_cash_drawer(v_session_id);
end;
$$;

create or replace function private.admin_close_own_cash_drawer(
  p_session_id uuid,
  p_counted_cash numeric,
  p_variance_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_session own_business.cash_drawer_sessions%rowtype;
  v_expected numeric(14,2);
  v_collected numeric(14,2);
  v_refunded numeric(14,2);
  v_movements numeric(14,2);
  v_unclassified numeric(14,2);
  v_unclassified_count integer;
  v_variance numeric(14,2);
  v_reason text := btrim(coalesce(p_variance_reason, ''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_session_id is null or p_counted_cash is null or p_counted_cash < 0
     or p_counted_cash <> round(p_counted_cash, 2)
     or char_length(v_reason) > 1000 then
    raise exception 'Cash close count is invalid' using errcode = '22023';
  end if;
  select * into v_session from own_business.cash_drawer_sessions
  where id = p_session_id for update;
  if not found then
    raise exception 'Cash drawer session not found' using errcode = 'P0002';
  end if;
  if v_session.status = 'closed' then
    if v_session.counted_cash = p_counted_cash
       and v_session.variance_reason = v_reason then
      return private.admin_get_own_cash_drawer(p_session_id);
    end if;
    raise exception 'Cash drawer is already closed with a different count'
      using errcode = '23505';
  end if;

  select coalesce(sum(c.amount), 0) into v_collected
  from own_business.customer_collections c
  where c.received_at > v_session.opened_at and c.received_at <= now()
    and c.payment_channel in ('cash', 'cod_cash');
  select coalesce(sum(r.amount), 0) into v_refunded
  from own_business.customer_refunds r
  where r.processed_at > v_session.opened_at and r.processed_at <= now()
    and r.payment_channel in ('cash', 'cod_cash');
  select coalesce(sum(case when e.event_type = 'cash_in' then e.amount
                           when e.event_type = 'cash_out' then -e.amount else 0 end), 0)
    into v_movements
  from own_business.cash_drawer_events e
  where e.session_id = p_session_id;
  select coalesce(sum(c.amount), 0), count(*)::integer
    into v_unclassified, v_unclassified_count
  from own_business.customer_collections c
  where c.received_at > v_session.opened_at and c.received_at <= now()
    and c.payment_channel is null;

  v_expected := v_session.opening_float + v_collected - v_refunded + v_movements;
  v_variance := p_counted_cash - v_expected;
  if v_variance <> 0 and v_reason = '' then
    raise exception 'Cash variance reason is required'
      using errcode = '22023';
  end if;

  update own_business.cash_drawer_sessions
  set status = 'closed', expected_cash = v_expected,
      counted_cash = p_counted_cash, variance = v_variance,
      variance_reason = v_reason, unclassified_amount = v_unclassified,
      unclassified_count = v_unclassified_count,
      closed_by = auth.uid(), closed_at = now()
  where id = p_session_id;

  insert into own_business.cash_drawer_events(
    session_id, event_type, amount, reason, actor_id
  ) values (
    p_session_id, 'drawer_closed', p_counted_cash,
    case when v_reason = '' then 'Cash drawer closed with zero variance' else v_reason end,
    auth.uid()
  );
  return private.admin_get_own_cash_drawer(p_session_id);
end;
$$;

revoke all on function private.admin_open_own_cash_drawer(text,date,numeric,text),
  private.admin_close_own_cash_drawer(uuid,numeric,text)
from public, anon, authenticated;
grant execute on function private.admin_open_own_cash_drawer(text,date,numeric,text),
  private.admin_close_own_cash_drawer(uuid,numeric,text)
to authenticated;
