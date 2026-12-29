-- Lightweight Own Business dashboard summary over the strict all-Own order projection.
create or replace function private.admin_get_own_order_summary()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;

  select jsonb_build_object(
    'order_count', count(*),
    'stored_order_total', coalesce(sum(o.total_amount), 0)
  )
  into v_result
  from public.orders o
  where jsonb_typeof(o.items) = 'array'
    and jsonb_array_length(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) > 0
    and not exists (
      select 1
      from jsonb_array_elements(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) item
      where jsonb_typeof(item) <> 'object'
         or nullif(btrim(item->>'id'), '') is null
         or not exists (
           select 1 from public.products p
           where p.id = item->>'id' and p.supplier_id = 'own'
         )
    );

  return v_result;
end;
$$;

revoke all on function private.admin_get_own_order_summary()
from public, anon, authenticated;
grant execute on function private.admin_get_own_order_summary()
to authenticated;

create or replace function public.admin_get_own_order_summary()
returns jsonb
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select private.admin_get_own_order_summary() $$;

revoke all on function public.admin_get_own_order_summary()
from public, anon;
grant execute on function public.admin_get_own_order_summary()
to authenticated;

comment on function private.admin_get_own_order_summary() is
'Own Dashboard summary over complete all-Own orders only. stored_order_total is not Cash Received or Revenue.';
