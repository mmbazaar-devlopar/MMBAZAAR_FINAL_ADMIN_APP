-- Actual Own Business delivery-cost ledger.
-- This records incurred courier/provider cost only; it does not define customer delivery charges.
create table if not exists own_business.delivery_expenses (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references own_business.orders(id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  provider text not null default '',
  tracking_ref text not null default '',
  note text not null default '',
  incurred_at timestamptz not null default now(),
  recorded_by uuid,
  created_at timestamptz not null default now()
);
create index if not exists own_business_delivery_expenses_order_idx
  on own_business.delivery_expenses(order_id, incurred_at desc, id desc);
alter table own_business.delivery_expenses enable row level security;
revoke all on own_business.delivery_expenses from public, anon, authenticated;

create or replace function private.admin_get_own_delivery_expenses(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid, order_id text, amount numeric, provider text,
  tracking_ref text, note text, incurred_at timestamptz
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
    raise exception 'Invalid delivery expense page request' using errcode = '22023';
  end if;
  return query
  select d.id, d.order_id, d.amount, d.provider, d.tracking_ref, d.note, d.incurred_at
  from own_business.delivery_expenses d
  order by d.incurred_at desc, d.id desc
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_record_own_delivery_expense(
  p_order_id text,
  p_amount numeric,
  p_provider text default '',
  p_tracking_ref text default '',
  p_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Own order ID is required' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
    raise exception 'Delivery expense must be positive with at most two decimals' using errcode = '22023';
  end if;
  if char_length(coalesce(p_provider, '')) > 120
     or char_length(coalesce(p_tracking_ref, '')) > 200
     or char_length(coalesce(p_note, '')) > 2000 then
    raise exception 'Delivery expense details are too long' using errcode = '22023';
  end if;
  if not exists (select 1 from own_business.orders o where o.id = p_order_id) then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  insert into own_business.delivery_expenses(
    order_id, amount, provider, tracking_ref, note, recorded_by
  ) values (
    p_order_id, p_amount, btrim(coalesce(p_provider, '')),
    btrim(coalesce(p_tracking_ref, '')), btrim(coalesce(p_note, '')), auth.uid()
  ) returning id into v_id;
  return v_id;
end;
$$;

revoke all on function private.admin_get_own_delivery_expenses(integer,integer),
  private.admin_record_own_delivery_expense(text,numeric,text,text,text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_delivery_expenses(integer,integer),
  private.admin_record_own_delivery_expense(text,numeric,text,text,text)
to authenticated;

create or replace function public.admin_get_own_delivery_expenses(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid, order_id text, amount numeric, provider text,
  tracking_ref text, note text, incurred_at timestamptz
)
language sql
stable
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select * from private.admin_get_own_delivery_expenses($1,$2) $$;

create or replace function public.admin_record_own_delivery_expense(
  p_order_id text,
  p_amount numeric,
  p_provider text default '',
  p_tracking_ref text default '',
  p_note text default ''
)
returns uuid
language sql
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select private.admin_record_own_delivery_expense($1,$2,$3,$4,$5) $$;

revoke all on function public.admin_get_own_delivery_expenses(integer,integer),
  public.admin_record_own_delivery_expense(text,numeric,text,text,text)
from public, anon;
grant execute on function public.admin_get_own_delivery_expenses(integer,integer),
  public.admin_record_own_delivery_expense(text,numeric,text,text,text)
to authenticated;

comment on table own_business.delivery_expenses is
'Actual incurred delivery/courier costs for Own Business orders. Separate from customer delivery charges, collections and general expenses.';
