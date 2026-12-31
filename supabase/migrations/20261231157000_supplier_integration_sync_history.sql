-- Extend the existing ResellHat sync ledger instead of creating a parallel supplier run table.
alter table public.resellhat_sync_runs
  add column if not exists request_id uuid,
  add column if not exists operation text not null default 'catalogue_sync',
  add column if not exists error_code text not null default '',
  add column if not exists error_message text not null default '',
  add column if not exists initiated_by uuid references auth.users(id) on delete set null;

create unique index if not exists resellhat_sync_runs_request_id_uidx
  on public.resellhat_sync_runs(request_id)
  where request_id is not null;
create index if not exists resellhat_sync_runs_supplier_started_idx
  on public.resellhat_sync_runs(supplier_id,started_at desc,id desc);

alter table public.resellhat_sync_runs enable row level security;
revoke all on public.resellhat_sync_runs from public,anon,authenticated;
grant select on public.resellhat_sync_runs to authenticated;
grant insert,update on public.resellhat_sync_runs to service_role;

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
    select id,supplier_id,'resellhat'::text as provider_key,operation,status,
      total_api as fetched_count,(added+updated) as imported_count,skipped as skipped_count,
      error_code,error_message,initiated_by,started_at,completed_at as finished_at
    from public.resellhat_sync_runs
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

comment on table public.resellhat_sync_runs is
  'Existing ResellHat sync ledger extended with idempotent request identity and safe operational outcome metadata; no credentials or raw provider payloads.';
