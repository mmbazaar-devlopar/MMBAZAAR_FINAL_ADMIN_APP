-- ResellHat credentials remain server-side and are never exposed through the Admin Data API.
create schema if not exists private;
create table if not exists private.supplier_integration_secrets (
  supplier_id text primary key references public.suppliers(id) on delete cascade,
  api_key text not null check (length(trim(api_key)) > 0),
  updated_at timestamptz not null default now()
);
alter table private.supplier_integration_secrets enable row level security;
revoke all on private.supplier_integration_secrets from public, anon, authenticated;
grant all on private.supplier_integration_secrets to service_role;

create unique index if not exists products_supplier_external_id_uidx
  on public.products (supplier_id, supplier_product_id)
  where supplier_product_id is not null;

comment on table private.supplier_integration_secrets is
  'Server-only integration credentials. Access is restricted to Supabase service_role; never expose via PostgREST.';
