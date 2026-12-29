-- Fresh shared MM BAZAAR Supabase baseline.
-- Canonical product rows live once in public.products. Own/supplier views expose
-- separate admin write boundaries while Website/User App keep the public products API.
create schema if not exists private;
revoke all on schema private from public, anon, authenticated;
grant usage on schema private to authenticated;

create table if not exists public.users (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null default '',
  name text not null default '',
  phone text not null default '',
  address text not null default '',
  role text not null default 'customer' check (role in ('customer','admin')),
  loyalty_points integer not null default 0 check (loyalty_points >= 0),
  is_blocked boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.staff (
  id uuid primary key default gen_random_uuid(),
  uid uuid not null unique references auth.users(id) on delete cascade,
  name text not null default '',
  email text not null default '',
  role text not null default 'manager'
    check (role in ('manager','order_manager','product_manager')),
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.suppliers (
  id text primary key default gen_random_uuid()::text,
  name text not null,
  phone text not null default '',
  whatsapp text not null default '',
  address text not null default '',
  api_endpoint text not null default '',
  integration_key text not null default 'manual',
  business_rules_status text not null default 'unconfigured'
    check (business_rules_status in ('unconfigured','configured')),
  pricing_mode text not null default 'manual'
    check (pricing_mode in ('manual','purchase_plus_percentage','custom')),
  delivery_cost_mode text not null default 'unconfigured'
    check (delivery_cost_mode in ('unconfigured','excluded','separate_expense','included_in_price','custom')),
  settlement_mode text not null default 'unconfigured'
    check (settlement_mode in ('unconfigured','delivered_item_markup_remittance','custom')),
  automation_enabled boolean not null default false,
  profit_percent numeric(8,4) not null default 0 check (profit_percent >= 0),
  delivery_cost numeric(12,2) not null default 0 check (delivery_cost >= 0),
  total_bill numeric(14,2) not null default 0 check (total_bill >= 0),
  total_paid numeric(14,2) not null default 0 check (total_paid >= 0),
  payment_history jsonb not null default '[]'::jsonb check (jsonb_typeof(payment_history) = 'array'),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.categories (
  id text primary key default gen_random_uuid()::text,
  name text not null,
  parent_id text references public.categories(id) on delete set null,
  icon_url text not null default '',
  sort_order integer not null default 1,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create unique index if not exists categories_name_parent_unique
  on public.categories (lower(name), coalesce(parent_id, ''));

create table if not exists public.products (
  id text primary key default gen_random_uuid()::text,
  title text not null,
  price numeric(12,2) not null default 0 check (price >= 0),
  old_price numeric(12,2) check (old_price is null or old_price >= 0),
  purchase_price numeric(12,2) not null default 0 check (purchase_price >= 0),
  brand text not null default '',
  description text not null default '',
  category_id text references public.categories(id) on delete set null,
  category_locked boolean not null default false,
  category_confidence numeric(6,5),
  category_match_type text,
  category_review_status text not null default 'unreviewed',
  supplier_category_raw text,
  supplier_id text not null default 'own' check (length(trim(supplier_id)) > 0),
  supplier_product_id text,
  stock integer not null default 0 check (stock >= 0),
  image_url text not null default '',
  image_gallery text[] not null default '{}',
  sizes text[] not null default '{}',
  colors text[] not null default '{}',
  variant_stock jsonb,
  is_flash_sale boolean not null default false,
  flash_ends_at timestamptz,
  avg_rating numeric(4,2) not null default 0 check (avg_rating between 0 and 5),
  review_count integer not null default 0 check (review_count >= 0),
  is_active boolean not null default true,
  category_image_label text,
  category_image_confidence numeric(6,5),
  category_text_label text,
  category_ai_model text,
  category_ai_notes text,
  category_ai_checked_at timestamptz,
  category_ai_status text,
  category_previous_id text,
  search_keywords text[] not null default '{}',
  search_vector tsvector,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists products_active_created_idx on public.products(is_active, created_at desc);
create index if not exists products_category_active_idx on public.products(category_id, is_active);
create index if not exists products_supplier_idx on public.products(supplier_id);
create unique index if not exists products_supplier_external_id_unique
  on public.products(supplier_id, supplier_product_id)
  where supplier_id <> 'own' and supplier_product_id is not null;
create index if not exists products_search_vector_idx on public.products using gin(search_vector);


create table if not exists public.orders (
  id text primary key default gen_random_uuid()::text,
  user_id text not null default 'guest',
  source text,
  order_source text,
  customer_name text not null default '',
  phone text not null default '',
  address text not null default '',
  notes text not null default '',
  delivery_zone text not null default 'in',
  delivery_charge numeric(12,2) not null default 0 check (delivery_charge >= 0),
  subtotal numeric(14,2) not null default 0 check (subtotal >= 0),
  discount numeric(14,2) not null default 0 check (discount >= 0),
  tax numeric(12,2) not null default 0 check (tax >= 0),
  payable_amount numeric(14,2) not null default 0 check (payable_amount >= 0),
  total_amount numeric(14,2) not null default 0 check (total_amount >= 0),
  payment_method text not null default 'cod',
  trx_id text,
  items jsonb not null default '[]'::jsonb check (jsonb_typeof(items) = 'array'),
  status text not null default 'pending',
  stock_deducted boolean not null default false,
  supplier_billed boolean not null default false,
  coupon_code text,
  status_history jsonb not null default '[]'::jsonb check (jsonb_typeof(status_history) = 'array'),
  courier_info jsonb,
  admin_note text not null default '',
  refund_status text,
  refund_reason text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists orders_created_idx on public.orders(created_at desc);
create index if not exists orders_status_created_idx on public.orders(status, created_at desc);
create index if not exists orders_user_created_idx on public.orders(user_id, created_at desc);
create index if not exists orders_phone_created_idx on public.orders(phone, created_at desc);

create table if not exists public.settings (
  id text primary key,
  data jsonb not null default '{}'::jsonb check (jsonb_typeof(data) = 'object'),
  updated_at timestamptz not null default now(),
  updated_by uuid references auth.users(id)
);
comment on table public.settings is
'Public store configuration only. Supplier/API credentials and private integration secrets must never be stored in data.';

create table if not exists public.banners (
  id text primary key default gen_random_uuid()::text,
  title text not null default '',
  image_url text not null default '',
  link_url text not null default '',
  sort_order integer not null default 1,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists banners_active_order_idx on public.banners(is_active, sort_order);

create table if not exists public.ads (
  id text primary key default gen_random_uuid()::text,
  title text not null default '',
  subtitle text not null default '',
  badge_text text not null default 'FEATURED',
  button_text text not null default 'এখনই দেখুন',
  image_url text not null default '',
  link_url text not null default '',
  sort_order integer not null default 1,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists ads_active_order_idx on public.ads(is_active, sort_order);

create table if not exists public.coupons (
  id text primary key default gen_random_uuid()::text,
  code text not null unique,
  type text not null default 'percent' check (type in ('percent','fixed')),
  value numeric(12,2) not null default 0 check (value >= 0),
  min_order numeric(12,2) not null default 0 check (min_order >= 0),
  max_discount numeric(12,2) check (max_discount is null or max_discount >= 0),
  usage_limit integer check (usage_limit is null or usage_limit >= 0),
  used_count integer not null default 0 check (used_count >= 0),
  expires_at timestamptz,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

create table if not exists public.reviews (
  id text primary key default gen_random_uuid()::text,
  product_id text not null references public.products(id) on delete cascade,
  user_id text not null default '',
  user_name text not null default 'গ্রাহক',
  rating numeric(3,2) not null check (rating between 1 and 5),
  text text not null default '',
  reply text,
  replied_at timestamptz,
  created_at timestamptz not null default now()
);
create index if not exists reviews_product_created_idx on public.reviews(product_id, created_at desc);

create table if not exists public.expenses (
  id text primary key default gen_random_uuid()::text,
  title text not null,
  amount numeric(14,2) not null check (amount >= 0),
  by text not null default '',
  created_at timestamptz not null default now(),
  created_by uuid references auth.users(id)
);
create index if not exists expenses_created_idx on public.expenses(created_at desc);

create table if not exists public.activity_logs (
  id text primary key default gen_random_uuid()::text,
  action text not null,
  by text not null default '',
  at timestamptz not null default now(),
  actor_id uuid references auth.users(id),
  sector text
);
create index if not exists activity_logs_at_idx on public.activity_logs(at desc);

create table if not exists public.chats (
  id text primary key,
  user_id text not null,
  user_name text not null default 'Customer',
  phone text not null default '',
  email text not null default '',
  last_message text not null default '',
  unread_for_admin boolean not null default false,
  unread_for_user boolean not null default false,
  welcome_message_sent boolean not null default false,
  updated_at timestamptz not null default now(),
  is_archived boolean not null default false,
  is_muted boolean not null default false,
  is_pinned boolean not null default false,
  pinned_message_id text
);

create table if not exists public.chat_messages (
  id text primary key default gen_random_uuid()::text,
  chat_id text not null references public.chats(id) on delete cascade,
  sender_id text not null,
  text text not null default '',
  "timestamp" timestamptz not null default now(),
  message_type text not null default 'text'
    check (message_type in ('text','image','video','audio','voice','document')),
  attachment_path text,
  attachment_name text,
  attachment_mime text,
  attachment_size bigint check (attachment_size is null or attachment_size >= 0),
  reply_to_id text,
  forwarded_from_id text,
  edited_at timestamptz,
  deleted_at timestamptz,
  delivered_at timestamptz,
  read_at timestamptz
);
create index if not exists chat_messages_chat_timestamp_idx on public.chat_messages(chat_id, "timestamp" desc);

create table if not exists public.chat_presence (
  chat_id text not null references public.chats(id) on delete cascade,
  user_id text not null,
  role text not null check (role in ('customer','staff')),
  is_online boolean not null default false,
  typing_until timestamptz,
  last_seen_at timestamptz,
  updated_at timestamptz not null default now(),
  primary key(chat_id, user_id)
);

create table if not exists public.resellhat_sync_runs (
  id text primary key default gen_random_uuid()::text,
  supplier_id text not null references public.suppliers(id) on delete restrict,
  status text not null default 'queued',
  started_at timestamptz not null default now(),
  completed_at timestamptz,
  total_api integer not null default 0,
  pages_fetched integer not null default 0,
  added integer not null default 0,
  updated integer not null default 0,
  skipped integer not null default 0,
  failed integer not null default 0,
  duplicates integer not null default 0,
  image_errors integer not null default 0,
  message text not null default '',
  triggered_by text not null default 'admin',
  created_at timestamptz not null default now()
);
create index if not exists resellhat_sync_runs_started_idx on public.resellhat_sync_runs(started_at desc);

create table if not exists public.resellhat_sync_events (
  id bigint generated always as identity primary key,
  run_id text not null references public.resellhat_sync_runs(id) on delete cascade,
  level text not null default 'info',
  event_type text not null default '',
  message text not null default '',
  supplier_product_id text,
  product_title text,
  created_at timestamptz not null default now()
);
create index if not exists resellhat_sync_events_run_created_idx on public.resellhat_sync_events(run_id, created_at desc);

create table if not exists public.supplier_product_image_sources (
  supplier_product_id text primary key,
  original_image_url text not null,
  source_hash text not null,
  cached_at timestamptz not null default now()
);

-- Server-owned access predicates. Blocked users never receive an admin/staff role.
create or replace function private.current_admin_role()
returns text
language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
  select case
    when u.is_blocked then null
    when u.role = 'admin' then 'admin'
    when s.is_active then s.role
    else null
  end
  from public.users u
  left join public.staff s on s.uid = u.id
  where u.id = (select auth.uid())
  limit 1
$$;

create or replace function private.is_admin()
returns boolean language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$ select coalesce(private.current_admin_role() = 'admin', false) $$;

create or replace function private.can_manage_products()
returns boolean language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$ select coalesce(private.current_admin_role() in ('admin','manager','product_manager'), false) $$;

create or replace function private.can_manage_orders()
returns boolean language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$ select coalesce(private.current_admin_role() in ('admin','manager','order_manager'), false) $$;

create or replace function private.can_manage_chats()
returns boolean language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$ select coalesce(private.current_admin_role() in ('admin','manager','order_manager'), false) $$;

create or replace function private.can_manage_users()
returns boolean language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$ select coalesce(private.current_admin_role() in ('admin','manager','order_manager'), false) $$;

create or replace function private.can_manage_staff()
returns boolean language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$ select coalesce(private.current_admin_role() = 'admin', false) $$;

create or replace function private.can_manage_finance()
returns boolean language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$ select coalesce(private.current_admin_role() in ('admin','manager'), false) $$;

revoke all on all functions in schema private from public, anon;
grant execute on function private.current_admin_role(), private.is_admin(),
  private.can_manage_products(), private.can_manage_orders(), private.can_manage_chats(),
  private.can_manage_users(), private.can_manage_staff(), private.can_manage_finance()
to authenticated;

-- These simple, check-option views are the feature-owned write boundaries.
-- The base products table remains the single canonical record for public catalogue,
-- checkout, order snapshots and historical product references.
create or replace view public.own_products with (security_barrier=true) as
  select * from public.products
  where supplier_id = 'own' and private.can_manage_products()
  with local check option;
create or replace view public.supplier_products with (security_barrier=true) as
  select * from public.products
  where supplier_id <> 'own' and private.can_manage_products()
  with local check option;

create or replace function public.handle_new_auth_user()
returns trigger language plpgsql security definer
set search_path = public, pg_temp
as $$
begin
  insert into public.users(id, email, name, phone)
  values (
    new.id,
    coalesce(new.email, ''),
    coalesce(new.raw_user_meta_data->>'name', ''),
    coalesce(new.raw_user_meta_data->>'phone', '')
  )
  on conflict (id) do update set
    email = excluded.email,
    name = case when public.users.name = '' then excluded.name else public.users.name end,
    phone = case when public.users.phone = '' then excluded.phone else public.users.phone end,
    updated_at = now();
  return new;
end;
$$;
revoke all on function public.handle_new_auth_user() from public, anon, authenticated;
drop trigger if exists on_auth_user_created_profile on auth.users;
create trigger on_auth_user_created_profile
after insert on auth.users
for each row execute function public.handle_new_auth_user();

-- RLS and least-privilege policies.
alter table public.users enable row level security;
alter table public.staff enable row level security;
alter table public.suppliers enable row level security;
alter table public.categories enable row level security;
alter table public.products enable row level security;
alter table public.orders enable row level security;
alter table public.settings enable row level security;
alter table public.banners enable row level security;
alter table public.ads enable row level security;
alter table public.coupons enable row level security;
alter table public.reviews enable row level security;
alter table public.expenses enable row level security;
alter table public.activity_logs enable row level security;
alter table public.chats enable row level security;
alter table public.chat_messages enable row level security;
alter table public.chat_presence enable row level security;
alter table public.resellhat_sync_runs enable row level security;
alter table public.resellhat_sync_events enable row level security;
alter table public.supplier_product_image_sources enable row level security;

create policy users_select_self_or_staff on public.users
for select to authenticated
using (id = (select auth.uid()) or private.can_manage_users());
create policy users_update_self_profile on public.users
for update to authenticated
using (id = (select auth.uid()))
with check (id = (select auth.uid()));

create policy staff_admin_all on public.staff
for all to authenticated
using (private.can_manage_staff())
with check (private.can_manage_staff());

create policy suppliers_product_managers on public.suppliers
for all to authenticated
using (private.can_manage_products())
with check (private.can_manage_products());

create policy categories_public_active on public.categories
for select to anon, authenticated using (is_active = true);
create policy categories_admin_all on public.categories
for all to authenticated
using (private.can_manage_products())
with check (private.can_manage_products());

create policy products_public_active on public.products
for select to anon, authenticated using (is_active = true);
create policy products_admin_all on public.products
for all to authenticated
using (private.can_manage_products())
with check (private.can_manage_products());

create policy orders_customer_or_admin_read on public.orders
for select to authenticated
using (user_id = (select auth.uid())::text or private.can_manage_orders());

create policy settings_public_store_rows on public.settings
for select to anon, authenticated
using (id in ('global_config','feature_toggles'));
create policy settings_admin_all on public.settings
for all to authenticated
using (private.can_manage_staff())
with check (private.can_manage_staff());

create policy banners_public_active on public.banners
for select to anon, authenticated using (is_active = true);
create policy banners_admin_all on public.banners
for all to authenticated
using (private.can_manage_products())
with check (private.can_manage_products());

create policy ads_public_active on public.ads
for select to anon, authenticated using (is_active = true);
create policy ads_admin_all on public.ads
for all to authenticated
using (private.can_manage_products())
with check (private.can_manage_products());

create policy coupons_public_active on public.coupons
for select to anon, authenticated using (is_active = true);
create policy coupons_admin_all on public.coupons
for all to authenticated
using (private.can_manage_orders())
with check (private.can_manage_orders());

create policy reviews_public_read on public.reviews
for select to anon, authenticated using (true);
create policy reviews_admin_update on public.reviews
for update to authenticated
using (private.can_manage_orders())
with check (private.can_manage_orders());

create policy expenses_finance_admin_all on public.expenses
for all to authenticated
using (private.can_manage_finance())
with check (private.can_manage_finance());

create policy activity_logs_admin_read on public.activity_logs
for select to authenticated using (private.can_manage_orders());
create policy activity_logs_admin_insert on public.activity_logs
for insert to authenticated with check (private.can_manage_orders());

create policy chats_customer_or_staff on public.chats
for all to authenticated
using (user_id = (select auth.uid())::text or private.can_manage_chats())
with check (user_id = (select auth.uid())::text or private.can_manage_chats());

create policy chat_messages_customer_or_staff on public.chat_messages
for all to authenticated
using (chat_id = (select auth.uid())::text or private.can_manage_chats())
with check (chat_id = (select auth.uid())::text or private.can_manage_chats());

create policy chat_presence_customer_or_staff on public.chat_presence
for all to authenticated
using (chat_id = (select auth.uid())::text or private.can_manage_chats())
with check (chat_id = (select auth.uid())::text or private.can_manage_chats());

create policy resellhat_sync_runs_admin_read on public.resellhat_sync_runs
for select to authenticated using (private.can_manage_products());
create policy resellhat_sync_events_admin_read on public.resellhat_sync_events
for select to authenticated using (private.can_manage_products());

-- Private cache and sync internals are service-role-only.
revoke all on public.supplier_product_image_sources from public, anon, authenticated;
grant all on public.supplier_product_image_sources to service_role;
revoke all on public.resellhat_sync_runs, public.resellhat_sync_events from anon, authenticated;
grant select on public.resellhat_sync_runs, public.resellhat_sync_events to authenticated;

-- Public catalog gets only customer-safe product columns. Internal purchase cost and supplier IDs
-- are available only through authenticated admin views/RPCs.
revoke all on public.products from public, anon, authenticated;
grant select(id,title,price,old_price,brand,description,category_id,category_review_status,
  stock,image_url,image_gallery,sizes,colors,variant_stock,is_flash_sale,flash_ends_at,
  avg_rating,review_count,is_active,created_at)
on public.products to anon, authenticated;
grant select, insert, update, delete on public.own_products, public.supplier_products to authenticated;
revoke all on public.own_products, public.supplier_products from public, anon;

revoke all on public.users from public, anon, authenticated;
grant select on public.users to authenticated;
grant update(name,phone,address) on public.users to authenticated;
revoke all on public.staff from public, anon, authenticated;
grant select, insert, update, delete on public.staff to authenticated;
revoke all on public.suppliers from public, anon, authenticated;
grant select, insert, update, delete on public.suppliers to authenticated;
revoke all on public.categories from public, anon, authenticated;
grant select on public.categories to anon, authenticated;
grant insert, update, delete on public.categories to authenticated;
revoke all on public.orders from public, anon, authenticated;
grant select on public.orders to authenticated;
revoke all on public.settings from public, anon, authenticated;
grant select on public.settings to anon, authenticated;
grant insert, update, delete on public.settings to authenticated;
revoke all on public.banners, public.ads from public, anon, authenticated;
grant select on public.banners, public.ads to anon, authenticated;
grant insert, update, delete on public.banners, public.ads to authenticated;
revoke all on public.coupons from public, anon, authenticated;
grant select on public.coupons to anon, authenticated;
grant insert, update, delete on public.coupons to authenticated;
revoke all on public.reviews from public, anon, authenticated;
grant select on public.reviews to anon, authenticated;
grant update(reply,replied_at) on public.reviews to authenticated;
revoke all on public.expenses from public, anon, authenticated;
grant select, insert, update, delete on public.expenses to authenticated;
revoke all on public.activity_logs from public, anon, authenticated;
grant select, insert on public.activity_logs to authenticated;
revoke all on public.chats, public.chat_messages, public.chat_presence from public, anon, authenticated;
grant select, insert, update on public.chats, public.chat_messages, public.chat_presence to authenticated;

create or replace function public.admin_get_products()
returns setof public.products
language sql stable security definer
set search_path = public, private, pg_temp
as $$ select p.* from public.products p where private.can_manage_products() order by p.created_at desc $$;

create or replace function public.admin_get_own_products()
returns setof public.products
language sql stable security definer
set search_path = public, private, pg_temp
as $$ select p.* from public.products p where private.can_manage_products() and p.supplier_id='own' order by p.created_at desc $$;

create or replace function public.admin_get_supplier_products()
returns setof public.products
language sql stable security definer
set search_path = public, private, pg_temp
as $$ select p.* from public.products p where private.can_manage_products() and p.supplier_id<>'own' order by p.created_at desc $$;

create or replace function public.admin_get_orders()
returns setof public.orders
language sql stable security definer
set search_path = public, private, pg_temp
as $$ select o.* from public.orders o where private.can_manage_orders() order by o.created_at desc $$;

create or replace function public.admin_get_settings()
returns setof public.settings
language sql stable security definer
set search_path = public, private, pg_temp
as $$ select s.* from public.settings s where private.can_manage_staff() order by s.id $$;

revoke all on function public.admin_get_products(), public.admin_get_own_products(),
  public.admin_get_supplier_products(), public.admin_get_orders(), public.admin_get_settings()
from public, anon;
grant execute on function public.admin_get_products(), public.admin_get_own_products(),
  public.admin_get_supplier_products(), public.admin_get_orders(), public.admin_get_settings()
to authenticated;

comment on table public.products is 'Single canonical catalogue table. Own and supplier product views are isolated write surfaces; public reads are column-limited.';
comment on view public.own_products is 'Own Business product write/read boundary over the canonical products table.';
comment on view public.supplier_products is 'Supplier Business product write/read boundary over the canonical products table.';
comment on table public.orders is 'Canonical customer orders; supplier/own item attribution is retained in immutable item snapshots.';
