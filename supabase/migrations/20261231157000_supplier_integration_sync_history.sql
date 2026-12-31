-- Supplier-owned integration execution history.
-- Provider credentials and raw provider payloads are never stored in this history.
create table if not exists public.supplier_integration_sync_runs (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  supplier_id text not null references public.suppliers(id) on delete restrict,
  provider_key text not null check (provider_key in ('manual','resellhat','custom_api')),
  operation text not null default 'catalogue_sync' check (operation in ('catalogue_sync')),
  status text not null default 'running' check (status in ('running','succeeded','failed','partial')),
  fetched_count integer not null default 0 check (fetched_count >= 0),
  imported_count integer not null default 0 check (imported_count >= 0),
  skipped_count integer not null default 0 check (skipped_count >= 0),
  error_code text not null default '' check (length(error_code) <= 80),
  error_message text not null default '' check (length(error_message) <= 1000),
  initiated_by uuid references auth.users(id) on delete set null,
  started_at timestamptz not null default now(),
  finished_at timestamptz,
  created_at timestamptz not null default now(),
  check ((status='running' and finished_at is null) or (status<>'running' and finished_at is not null))
);
create index if not exists supplier_integration_sync_runs_supplier_started_idx
  on public.supplier_integration_sync_runs(supplier_id,started_at desc,id desc);
create index if not exists supplier_integration_sync_runs_status_started_idx
  on public.supplier_integration_sync_runs(status,started_at desc)
  where status in ('running','failed','partial');

alter table public.supplier_integration_sync_runs enable row level security;
revoke all on public.supplier_integration_sync_runs from public,anon,authenticated;
grant select,insert,update on public.supplier_integration_sync_runs to service_role;

create or replace function private.admin_get_supplier_integration_sync_runs(p_supplier_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Supplier integration history permission required' using errcode='42501';
  end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then
    raise exception 'Supplier not found' using errcode='P0002';
  end if;
  select coalesce(jsonb_agg(to_jsonb(r) order by r.started_at desc,r.id desc),'[]'::jsonb)
    into v_result
  from (
    select id,supplier_id,provider_key,operation,status,fetched_count,imported_count,skipped_count,
      error_code,error_message,initiated_by,started_at,finished_at
    from public.supplier_integration_sync_runs
    where supplier_id=p_supplier_id
    order by started_at desc,id desc
    limit 20
  ) r;
  return v_result;
end;
$$;
revoke all on function private.admin_get_supplier_integration_sync_runs(text) from public,anon;
grant execute on function private.admin_get_supplier_integration_sync_runs(text) to authenticated;

create or replace function public.admin_get_supplier_integration_sync_runs(p_supplier_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_supplier_integration_sync_runs($1) $$;
revoke all on function public.admin_get_supplier_integration_sync_runs(text) from public,anon;
grant execute on function public.admin_get_supplier_integration_sync_runs(text) to authenticated;

comment on table public.supplier_integration_sync_runs is
  'Supplier-owned catalogue integration run history. Service-role writes only; admin reads through a permission-checked RPC. Never stores credentials or raw provider payloads.';
