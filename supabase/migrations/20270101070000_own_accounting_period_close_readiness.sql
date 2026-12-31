-- Read-only Own Business accounting period close readiness.
-- The blocker definition mirrors the existing lock RPC: submitted/approved journals block locking.
create or replace function private.admin_get_own_accounting_period_close_readiness()
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;

  return coalesce((
    select jsonb_agg(
      jsonb_build_object(
        'period_id', p.id,
        'period_code', p.period_code,
        'period_name', p.period_name,
        'starts_on', p.starts_on,
        'ends_on', p.ends_on,
        'period_status', p.status,
        'draft_journal_count', coalesce(j.draft_count, 0),
        'submitted_journal_count', coalesce(j.submitted_count, 0),
        'approved_journal_count', coalesce(j.approved_count, 0),
        'rejected_journal_count', coalesce(j.rejected_count, 0),
        'posted_journal_count', coalesce(j.posted_count, 0),
        'reversed_journal_count', coalesce(j.reversed_count, 0),
        'close_blocker_count', coalesce(j.submitted_count, 0) + coalesce(j.approved_count, 0),
        'can_lock', coalesce(j.submitted_count, 0) + coalesce(j.approved_count, 0) = 0,
        'checked_at', statement_timestamp()
      )
      order by p.starts_on desc, p.period_code
    )
    from own_business.accounting_periods p
    left join lateral (
      select
        count(*) filter (where e.status = 'draft')::integer as draft_count,
        count(*) filter (where e.status = 'submitted')::integer as submitted_count,
        count(*) filter (where e.status = 'approved')::integer as approved_count,
        count(*) filter (where e.status = 'rejected')::integer as rejected_count,
        count(*) filter (where e.status = 'posted')::integer as posted_count,
        count(*) filter (where e.status = 'reversed')::integer as reversed_count
      from own_business.journal_entries e
      where e.period_id = p.id
    ) j on true
  ), '[]'::jsonb);
end;
$$;

revoke all on function private.admin_get_own_accounting_period_close_readiness()
  from public, anon, authenticated;
grant execute on function private.admin_get_own_accounting_period_close_readiness()
  to authenticated;

create or replace function public.admin_get_own_accounting_period_close_readiness()
returns jsonb
language sql
stable
security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$
  select private.admin_get_own_accounting_period_close_readiness()
$$;

revoke all on function public.admin_get_own_accounting_period_close_readiness()
  from public, anon;
grant execute on function public.admin_get_own_accounting_period_close_readiness()
  to authenticated;
