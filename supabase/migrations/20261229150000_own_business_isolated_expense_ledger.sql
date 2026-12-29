-- Own Business expense ledger isolation.
-- Replaces the shared public.expenses path for Own Finance without changing
-- or migrating any existing shared expense records.
create schema if not exists own_business;
revoke all on schema own_business from public, anon, authenticated;

create table if not exists own_business.expenses (
  id uuid primary key default gen_random_uuid(),
  title text not null check (char_length(btrim(title)) between 1 and 240),
  amount numeric(14,2) not null check (amount > 0),
  recorded_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists own_business_expenses_cursor_idx
  on own_business.expenses(created_at desc, id desc);

alter table own_business.expenses enable row level security;
revoke all on own_business.expenses from public, anon, authenticated;

create or replace function private.admin_get_own_expenses(
  p_after_created_at timestamptz default null,
  p_after_id uuid default null,
  p_limit integer default 50
)
returns table(id uuid, title text, amount numeric, "by" text, created_at timestamptz)
language plpgsql stable security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid page size' using errcode = '22023';
  end if;
  if (p_after_created_at is null) <> (p_after_id is null) then
    raise exception 'Both cursor fields are required' using errcode = '22023';
  end if;
  return query
    select e.id, e.title, e.amount, coalesce(e.recorded_by::text, ''), e.created_at
    from own_business.expenses e
    where p_after_created_at is null
       or (e.created_at, e.id) < (p_after_created_at, p_after_id)
    order by e.created_at desc, e.id desc
    limit p_limit;
end;
$$;

create or replace function private.admin_add_own_expense(p_title text, p_amount numeric)
returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_id uuid;
  v_title text := btrim(coalesce(p_title, ''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if char_length(v_title) not between 1 and 240 then
    raise exception 'Expense title must contain 1 to 240 characters' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
    raise exception 'Expense amount must be positive with at most two decimals' using errcode = '22023';
  end if;
  insert into own_business.expenses(title, amount, recorded_by)
  values (v_title, p_amount, auth.uid())
  returning id into v_id;
  return v_id;
end;
$$;

revoke all on function private.admin_get_own_expenses(timestamptz,uuid,integer),
  private.admin_add_own_expense(text,numeric) from public, anon, authenticated;
grant execute on function private.admin_get_own_expenses(timestamptz,uuid,integer),
  private.admin_add_own_expense(text,numeric) to authenticated;

create or replace function public.admin_get_own_expenses(
  p_after_created_at timestamptz default null,
  p_after_id uuid default null,
  p_limit integer default 50
)
returns table(id uuid, title text, amount numeric, "by" text, created_at timestamptz)
language sql stable security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select * from private.admin_get_own_expenses($1,$2,$3) $$;

create or replace function public.admin_add_own_expense(p_title text, p_amount numeric)
returns uuid
language sql security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$ select private.admin_add_own_expense($1,$2) $$;

revoke all on function public.admin_get_own_expenses(timestamptz,uuid,integer),
  public.admin_add_own_expense(text,numeric) from public, anon;
grant execute on function public.admin_get_own_expenses(timestamptz,uuid,integer),
  public.admin_add_own_expense(text,numeric) to authenticated;

comment on table own_business.expenses is
'Exclusive MM BAZAAR Own Business expense ledger. Supplier and Reseller expenses must never be written here.';
