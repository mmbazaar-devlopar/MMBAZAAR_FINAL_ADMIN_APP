create or replace function public.resellhat_store_api_key(p_api_key text)
returns void language plpgsql security definer
set search_path = private, pg_temp
as $$
begin
  if current_setting('request.jwt.claim.role', true) <> 'service_role' then
    raise exception 'service role required' using errcode = '42501';
  end if;
  if p_api_key is null or length(trim(p_api_key)) < 12 or length(p_api_key) > 512 then
    raise exception 'invalid API credential' using errcode = '22023';
  end if;
  insert into private.supplier_integration_secrets(supplier_id, api_key, updated_at)
  values ('resellhat', trim(p_api_key), now())
  on conflict (supplier_id) do update
    set api_key = excluded.api_key, updated_at = excluded.updated_at;
end;
$$;
revoke all on function public.resellhat_store_api_key(text) from public, anon, authenticated;
grant execute on function public.resellhat_store_api_key(text) to service_role;

create or replace function public.resellhat_get_api_key()
returns text language plpgsql security definer
set search_path = private, pg_temp
as $$
declare v_key text;
begin
  if current_setting('request.jwt.claim.role', true) <> 'service_role' then
    raise exception 'service role required' using errcode = '42501';
  end if;
  select api_key into v_key from private.supplier_integration_secrets where supplier_id = 'resellhat';
  return v_key;
end;
$$;
revoke all on function public.resellhat_get_api_key() from public, anon, authenticated;
grant execute on function public.resellhat_get_api_key() to service_role;
