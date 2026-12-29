-- Own Business collections/refunds and Reseller order-time snapshots.
-- Reseller payable confirmation and payout timing remain owner-policy controlled; no
-- automatic payable recognition or payout workflow is created by this migration.
create table if not exists public.own_customer_collections (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references public.orders(id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  method text not null,
  transaction_ref text not null default '',
  received_at timestamptz not null default now(),
  note text not null default '',
  recorded_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_customer_collections_order_idx
  on public.own_customer_collections(order_id, received_at desc);

create table if not exists public.own_refunds (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references public.orders(id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  status text not null default 'requested',
  reason text not null default '',
  method text not null default '',
  transaction_ref text not null default '',
  requested_at timestamptz not null default now(),
  processed_at timestamptz,
  processed_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_refunds_order_idx on public.own_refunds(order_id,created_at desc);

create table if not exists public.reseller_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  business_name text not null default '',
  contact_phone text not null default '',
  status text not null default 'pending' check (status in ('pending','active','suspended')),
  approved_by uuid references auth.users(id),
  approved_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.reseller_order_snapshots (
  id uuid primary key default gen_random_uuid(),
  order_id text not null unique references public.orders(id) on delete restrict,
  reseller_id uuid not null references public.reseller_profiles(user_id) on delete restrict,
  base_price_total numeric(14,2) not null check (base_price_total >= 0),
  reseller_margin_total numeric(14,2) not null check (reseller_margin_total >= 0),
  customer_price_total numeric(14,2) not null check (customer_price_total >= 0),
  created_at timestamptz not null default now()
);
create index if not exists reseller_order_snapshots_reseller_created_idx
  on public.reseller_order_snapshots(reseller_id,created_at desc);

create table if not exists public.reseller_order_items (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references public.orders(id) on delete restrict,
  reseller_id uuid not null references public.reseller_profiles(user_id) on delete restrict,
  item_index integer not null check (item_index >= 0),
  product_id text not null references public.products(id) on delete restrict,
  quantity integer not null check (quantity > 0),
  base_price_snapshot numeric(12,2) not null check (base_price_snapshot >= 0),
  reseller_margin_snapshot numeric(12,2) not null check (reseller_margin_snapshot >= 0),
  customer_price_snapshot numeric(12,2) not null check (customer_price_snapshot >= 0),
  item_snapshot jsonb not null default '{}'::jsonb check (jsonb_typeof(item_snapshot)='object'),
  created_at timestamptz not null default now(),
  unique(order_id,item_index)
);
create index if not exists reseller_order_items_reseller_order_idx
  on public.reseller_order_items(reseller_id,order_id);

create table if not exists public.reseller_customer_collections (
  id uuid primary key default gen_random_uuid(),
  order_id text not null references public.orders(id) on delete restrict,
  reseller_id uuid not null references public.reseller_profiles(user_id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  method text not null,
  transaction_ref text not null default '',
  collected_at timestamptz not null default now(),
  note text not null default '',
  recorded_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists reseller_customer_collections_order_idx
  on public.reseller_customer_collections(order_id,collected_at desc);

create table if not exists public.reseller_margin_payables (
  id uuid primary key default gen_random_uuid(),
  order_id text not null unique references public.orders(id) on delete restrict,
  reseller_id uuid not null references public.reseller_profiles(user_id) on delete restrict,
  margin_snapshot_amount numeric(14,2) not null check (margin_snapshot_amount >= 0),
  payable_confirmed boolean not null default false,
  payable_confirmed_at timestamptz,
  confirmed_by uuid references auth.users(id),
  note text not null default '',
  created_at timestamptz not null default now(),
  check ((payable_confirmed=false and payable_confirmed_at is null) or (payable_confirmed=true and payable_confirmed_at is not null))
);
create index if not exists reseller_margin_payables_reseller_idx
  on public.reseller_margin_payables(reseller_id,payable_confirmed,created_at desc);

create table if not exists public.reseller_payouts (
  id uuid primary key default gen_random_uuid(),
  reseller_id uuid not null references public.reseller_profiles(user_id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  method text not null default '',
  transaction_ref text not null default '',
  paid_at timestamptz not null default now(),
  note text not null default '',
  recorded_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists reseller_payouts_reseller_paid_idx
  on public.reseller_payouts(reseller_id,paid_at desc);

create table if not exists public.reseller_payout_allocations (
  id uuid primary key default gen_random_uuid(),
  payout_id uuid not null references public.reseller_payouts(id) on delete restrict,
  payable_id uuid not null references public.reseller_margin_payables(id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  allocated_by uuid references auth.users(id),
  allocated_at timestamptz not null default now(),
  unique(payout_id,payable_id)
);
create index if not exists reseller_payout_allocations_payable_idx
  on public.reseller_payout_allocations(payable_id);

alter table public.own_customer_collections enable row level security;
alter table public.own_refunds enable row level security;
alter table public.reseller_profiles enable row level security;
alter table public.reseller_order_snapshots enable row level security;
alter table public.reseller_order_items enable row level security;
alter table public.reseller_customer_collections enable row level security;
alter table public.reseller_margin_payables enable row level security;
alter table public.reseller_payouts enable row level security;
alter table public.reseller_payout_allocations enable row level security;

create or replace function private.current_reseller_id()
returns uuid language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
  select rp.user_id from public.reseller_profiles rp
  join public.users u on u.id=rp.user_id
  where rp.user_id=(select auth.uid()) and rp.status='active' and not u.is_blocked
  limit 1
$$;
revoke all on function private.current_reseller_id() from public, anon;
grant execute on function private.current_reseller_id() to authenticated;

create policy reseller_profiles_read_self_or_admin on public.reseller_profiles
for select to authenticated
using (user_id=(select auth.uid()) or private.is_admin());
create policy reseller_profiles_admin_insert on public.reseller_profiles
for insert to authenticated with check (private.is_admin());
create policy reseller_profiles_admin_update on public.reseller_profiles
for update to authenticated using (private.is_admin()) with check (private.is_admin());
create policy reseller_profiles_admin_delete on public.reseller_profiles
for delete to authenticated using (private.is_admin());

create policy reseller_order_snapshots_read_owner_or_admin on public.reseller_order_snapshots
for select to authenticated
using (reseller_id=private.current_reseller_id() or private.can_manage_orders());
create policy reseller_order_items_read_owner_or_admin on public.reseller_order_items
for select to authenticated
using (reseller_id=private.current_reseller_id() or private.can_manage_orders());
create policy reseller_customer_collections_read_owner_or_finance on public.reseller_customer_collections
for select to authenticated
using (reseller_id=private.current_reseller_id() or private.can_manage_finance());
create policy reseller_margin_payables_read_owner_or_finance on public.reseller_margin_payables
for select to authenticated
using (reseller_id=private.current_reseller_id() or private.can_manage_finance());
create policy reseller_payouts_read_owner_or_finance on public.reseller_payouts
for select to authenticated
using (reseller_id=private.current_reseller_id() or private.can_manage_finance());
create policy reseller_payout_allocations_read_owner_or_finance on public.reseller_payout_allocations
for select to authenticated
using (
  private.can_manage_finance() or exists(
    select 1 from public.reseller_margin_payables p
    where p.id=payable_id and p.reseller_id=private.current_reseller_id()
  )
);

create policy own_customer_collections_finance_read on public.own_customer_collections
for select to authenticated using (private.can_manage_finance());
create policy own_refunds_order_manager_read on public.own_refunds
for select to authenticated using (private.can_manage_orders());

revoke all on public.own_customer_collections,public.own_refunds,public.reseller_profiles,
  public.reseller_order_snapshots,public.reseller_order_items,public.reseller_customer_collections,
  public.reseller_margin_payables,public.reseller_payouts,public.reseller_payout_allocations
from public,anon,authenticated;
grant select on public.own_customer_collections,public.own_refunds,public.reseller_profiles,
  public.reseller_order_snapshots,public.reseller_order_items,public.reseller_customer_collections,
  public.reseller_margin_payables,public.reseller_payouts,public.reseller_payout_allocations
to authenticated;

comment on table public.reseller_order_items is
'Immutable order-time base price, reseller margin and customer price snapshots. Base catalogue price remains MM BAZAAR-owned.';
comment on table public.reseller_margin_payables is
'Potential reseller margin payable record. payable_confirmed remains false until owner-approved settlement policy confirms due status.';
comment on table public.reseller_customer_collections is
'Customer payments actually collected by MM BAZAAR for reseller orders; never reseller-collected cash.';
