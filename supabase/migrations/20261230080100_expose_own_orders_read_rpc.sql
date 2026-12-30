-- Public PostgREST entry point for the Own Business order list.
-- The private implementation performs the order-manager role check.
create or replace function public.admin_get_own_orders()
returns setof public.orders
language sql
stable
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select * from private.admin_get_own_orders() $$;

revoke all on function public.admin_get_own_orders() from public, anon;
grant execute on function public.admin_get_own_orders() to authenticated;
