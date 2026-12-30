-- Keep one physical Own cash drawer session open at a time until multi-drawer
-- source attribution is implemented. Cash-channel receipts require an open session.

drop index if exists own_business.own_cash_drawer_one_open_per_key_idx;
create unique index if not exists own_cash_drawer_single_open_idx
  on own_business.cash_drawer_sessions ((true))
  where status = 'open';

create or replace function private.guard_own_physical_cash_collection()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if new.payment_channel in ('cash', 'cod_cash')
     and not exists (
       select 1 from own_business.cash_drawer_sessions s where s.status = 'open'
     ) then
    raise exception 'Open the Own cash drawer before recording a physical cash collection'
      using errcode = '23514';
  end if;
  return new;
end;
$$;

create or replace function private.guard_own_physical_cash_refund()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if new.payment_channel in ('cash', 'cod_cash')
     and not exists (
       select 1 from own_business.cash_drawer_sessions s where s.status = 'open'
     ) then
    raise exception 'Open the Own cash drawer before recording a physical cash refund'
      using errcode = '23514';
  end if;
  return new;
end;
$$;

revoke all on function private.guard_own_physical_cash_collection(),
  private.guard_own_physical_cash_refund()
from public, anon, authenticated;
drop trigger if exists own_physical_cash_collection_guard
  on own_business.customer_collections;
create trigger own_physical_cash_collection_guard
before insert on own_business.customer_collections
for each row execute function private.guard_own_physical_cash_collection();

drop trigger if exists own_physical_cash_refund_guard
  on own_business.customer_refunds;
create trigger own_physical_cash_refund_guard
before insert on own_business.customer_refunds
for each row execute function private.guard_own_physical_cash_refund();
