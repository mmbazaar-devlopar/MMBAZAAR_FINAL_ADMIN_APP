-- Own Business customer collections are stored in the dedicated own_business namespace.
-- Preserve the legacy public table; copy only rows with proven all-Own order attribution.
create table if not exists own_business.customer_collections (
  id uuid primary key,
  order_id text not null,
  amount numeric(14,2) not null check (amount > 0),
  method text not null,
  transaction_ref text not null default '',
  received_at timestamptz not null default now(),
  note text not null default '',
  recorded_by uuid,
  created_at timestamptz not null default now()
);
create index if not exists own_business_customer_collections_order_idx
  on own_business.customer_collections(order_id, received_at desc, id desc);
alter table own_business.customer_collections enable row level security;
revoke all on own_business.customer_collections from public, anon, authenticated;

insert into own_business.customer_collections(
  id, order_id, amount, method, transaction_ref, received_at, note, recorded_by, created_at
)
select c.id, c.order_id, c.amount, c.method, c.transaction_ref, c.received_at,
       c.note, c.recorded_by, c.created_at
from public.own_customer_collections c
join public.orders o on o.id = c.order_id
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
  )
on conflict (id) do nothing;

-- Own Business collection reads must not expose Supplier/Reseller or mixed-order receipts.
-- A collection is shown as Own only when every order item resolves to an explicitly
-- Own-owned product (products.supplier_id = 'own'). Empty/malformed/mixed orders fail closed.
create or replace function private.admin_get_own_customer_collections(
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
  note text
)
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid collection page request' using errcode = '22023';
  end if;

  return query
  select c.id, c.order_id, c.amount, c.method, c.transaction_ref, c.received_at, c.note
  from own_business.customer_collections c
  join public.orders o on o.id = c.order_id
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
    )
  order by c.received_at desc, c.id desc
  offset p_offset
  limit p_limit;
end;
$$;

revoke all on function private.admin_get_own_customer_collections(integer,integer)
from public, anon, authenticated;
grant execute on function private.admin_get_own_customer_collections(integer,integer)
to authenticated;

create or replace function public.admin_get_own_customer_collections(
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
  note text
)
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select * from private.admin_get_own_customer_collections($1,$2) $$;

revoke all on function public.admin_get_own_customer_collections(integer,integer)
from public, anon;
grant execute on function public.admin_get_own_customer_collections(integer,integer)
to authenticated;

comment on function private.admin_get_own_customer_collections(integer,integer) is
'Finance-only Own collection projection. Excludes Supplier, Reseller, unclassified, malformed and mixed-sector orders; does not allocate mixed-order receipts.';
