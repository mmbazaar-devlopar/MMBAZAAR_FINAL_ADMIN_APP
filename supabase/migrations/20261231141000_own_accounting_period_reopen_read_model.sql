create or replace function private.admin_get_own_accounting_period_reopen_requests()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  return coalesce((select jsonb_agg(jsonb_build_object(
    'id',r.id,'period_id',r.period_id,'period_code',p.period_code,'period_name',p.period_name,
    'status',r.status,'reason',r.reason,'requested_by',r.requested_by,'created_at',r.created_at,
    'reviewed_by',r.reviewed_by,'reviewed_at',r.reviewed_at,'review_reason',r.review_reason
  ) order by r.created_at desc)
  from own_business.accounting_period_reopen_requests r
  join own_business.accounting_periods p on p.id=r.period_id),'[]'::jsonb);
end;
$$;
revoke all on function private.admin_get_own_accounting_period_reopen_requests() from public,anon,authenticated;
grant execute on function private.admin_get_own_accounting_period_reopen_requests() to authenticated;
create or replace function public.admin_get_own_accounting_period_reopen_requests()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_accounting_period_reopen_requests() $$;
revoke all on function public.admin_get_own_accounting_period_reopen_requests() from public,anon;
grant execute on function public.admin_get_own_accounting_period_reopen_requests() to authenticated;
