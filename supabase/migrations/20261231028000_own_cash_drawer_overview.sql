-- Finance-only Own cash drawer overview: active drawer plus recent closed sessions.
create or replace function private.admin_get_own_cash_drawer_overview()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_active_id uuid;
  v_active jsonb;
  v_recent jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;

  select id into v_active_id
  from own_business.cash_drawer_sessions
  where status = 'open'
  order by opened_at desc
  limit 1;

  if v_active_id is not null then
    v_active := private.admin_get_own_cash_drawer(v_active_id);
    v_active := v_active || jsonb_build_object(
      'unclassified_refund_amount', coalesce((
        select sum(r.amount)
        from own_business.customer_refunds r
        where r.processed_at > (v_active->>'opened_at')::timestamptz
          and r.processed_at <= now() and r.payment_channel is null
      ), 0),
      'unclassified_refund_count', (
        select count(*) from own_business.customer_refunds r
        where r.processed_at > (v_active->>'opened_at')::timestamptz
          and r.processed_at <= now() and r.payment_channel is null
      )
    );
  end if;

  select coalesce(jsonb_agg(
    private.admin_get_own_cash_drawer(s.id) || jsonb_build_object(
      'unclassified_refund_amount', coalesce((
        select sum(r.amount)
        from own_business.customer_refunds r
        where r.processed_at > s.opened_at
          and r.processed_at <= s.closed_at and r.payment_channel is null
      ), 0),
      'unclassified_refund_count', (
        select count(*) from own_business.customer_refunds r
        where r.processed_at > s.opened_at
          and r.processed_at <= s.closed_at and r.payment_channel is null
      )
    )
    order by s.opened_at desc
  ), '[]'::jsonb) into v_recent
  from (
    select * from own_business.cash_drawer_sessions
    where status = 'closed'
    order by closed_at desc
    limit 20
  ) s;

  return jsonb_build_object(
    'active_session', v_active,
    'recent_sessions', v_recent
  );
end;
$$;

revoke all on function private.admin_get_own_cash_drawer_overview()
from public, anon, authenticated;
grant execute on function private.admin_get_own_cash_drawer_overview()
to authenticated;

create or replace function public.admin_get_own_cash_drawer_overview()
returns jsonb
language sql
stable
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_cash_drawer_overview() $$;

revoke all on function public.admin_get_own_cash_drawer_overview()
from public, anon;
grant execute on function public.admin_get_own_cash_drawer_overview()
to authenticated;
