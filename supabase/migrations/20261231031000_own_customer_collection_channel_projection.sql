-- Expose the new explicit payment channel in the paginated Own collection ledger.
drop function if exists public.admin_get_own_customer_collections(integer, integer);
drop function if exists private.admin_get_own_customer_collections(integer, integer);

create function private.admin_get_own_customer_collections(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid,
  order_id text,
  amount numeric,
  method text,
  transaction_ref text,
  received_at timestamptz,
  note text,
  payment_channel text
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid collection page request' using errcode = '22023';
  end if;
  return query
  select c.id, c.order_id, c.amount, c.method, c.transaction_ref,
         c.received_at, c.note, c.payment_channel
  from own_business.customer_collections c
  join own_business.orders o on o.id = c.order_id
  order by c.received_at desc, c.id desc
  offset p_offset limit p_limit;
end;
$$;

revoke all on function private.admin_get_own_customer_collections(integer,integer)
from public, anon, authenticated;
grant execute on function private.admin_get_own_customer_collections(integer,integer)
to authenticated;

create function public.admin_get_own_customer_collections(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid,
  order_id text,
  amount numeric,
  method text,
  transaction_ref text,
  received_at timestamptz,
  note text,
  payment_channel text
)
language sql
stable
security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select * from private.admin_get_own_customer_collections(p_offset, p_limit) $$;

revoke all on function public.admin_get_own_customer_collections(integer,integer)
from public, anon;
grant execute on function public.admin_get_own_customer_collections(integer,integer)
to authenticated;
