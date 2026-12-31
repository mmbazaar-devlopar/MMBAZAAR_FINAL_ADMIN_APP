create or replace function private.admin_get_own_support_response_template_queue()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  return coalesce((select jsonb_agg(to_jsonb(t) order by t.created_at desc)
    from own_business.support_response_templates t where t.status<>'archived'),'[]'::jsonb);
end;
$$;
revoke all on function private.admin_get_own_support_response_template_queue() from public,anon,authenticated;
grant execute on function private.admin_get_own_support_response_template_queue() to authenticated;
create or replace function public.admin_get_own_support_response_template_queue()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_support_response_template_queue() $$;
revoke all on function public.admin_get_own_support_response_template_queue() from public,anon;
grant execute on function public.admin_get_own_support_response_template_queue() to authenticated;
