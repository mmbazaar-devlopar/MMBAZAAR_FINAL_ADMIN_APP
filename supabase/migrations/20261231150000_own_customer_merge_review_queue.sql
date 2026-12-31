create or replace function private.admin_get_own_customer_merge_requests(p_status text default 'all')
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if p_status not in ('all','submitted','approved','rejected') then raise exception 'Invalid merge request filter' using errcode='22023'; end if;
  return coalesce((select jsonb_agg(to_jsonb(r) order by r.created_at desc)
    from own_business.customer_identity_merge_requests r where p_status='all' or r.status=p_status),'[]'::jsonb);
end;
$$;
revoke all on function private.admin_get_own_customer_merge_requests(text) from public,anon,authenticated;
grant execute on function private.admin_get_own_customer_merge_requests(text) to authenticated;
create or replace function public.admin_get_own_customer_merge_requests(p_status text default 'all')
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_customer_merge_requests($1) $$;
revoke all on function public.admin_get_own_customer_merge_requests(text) from public,anon;
grant execute on function public.admin_get_own_customer_merge_requests(text) to authenticated;
