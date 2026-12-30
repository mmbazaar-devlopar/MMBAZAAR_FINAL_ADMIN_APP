-- Catalog-level regression test for private function ACL boundaries.
-- Run after applying migrations in a disposable PostgreSQL/Supabase database.

do $$
declare
  v_bad record;
  v_helper text;
  v_policy_expr text;
  v_expected text[] := array[
    'can_manage_chats',
    'can_manage_finance',
    'can_manage_orders',
    'can_manage_products',
    'can_manage_staff',
    'can_manage_users',
    'current_reseller_id',
    'is_admin'
  ];
begin
  for v_bad in
    select n.nspname, p.proname,
           pg_get_function_identity_arguments(p.oid) as identity_args,
           has_function_privilege('authenticated', p.oid, 'EXECUTE') as authenticated_exec,
           has_function_privilege('anon', p.oid, 'EXECUTE') as anon_exec,
           exists (
             select 1
             from aclexplode(coalesce(p.proacl, acldefault('f', p.proowner))) a
             where a.grantee = 0 and a.privilege_type = 'EXECUTE'
           ) as public_exec
    from pg_proc p
    join pg_namespace n on n.oid = p.pronamespace
    where n.nspname = 'private'
  loop
    if v_bad.proname = any(v_expected) then
      if not v_bad.authenticated_exec or v_bad.anon_exec or v_bad.public_exec then
        raise exception 'RLS helper ACL mismatch: private.%(%)', v_bad.proname, v_bad.identity_args;
      end if;
    elsif v_bad.authenticated_exec or v_bad.anon_exec or v_bad.public_exec then
      raise exception 'Private implementation remains directly executable: private.%(%)', v_bad.proname, v_bad.identity_args;
    end if;
  end loop;

  -- Every private function referenced by an RLS policy must be in the
  -- explicit allowlist and remain executable by authenticated.
  for v_helper in
    select distinct p.proname
    from pg_policies pol
    join pg_proc p on p.pronamespace = 'private'::regnamespace
    where (coalesce(pol.qual, '') || ' ' || coalesce(pol.with_check, ''))
          ilike '%' || p.proname || '(%'
  loop
    if not (v_helper = any(v_expected)) then
      raise exception 'RLS policy references non-allowlisted private function: %', v_helper;
    end if;
    if not has_function_privilege('authenticated',
         format('private.%I()', v_helper)::regprocedure, 'EXECUTE') then
      raise exception 'RLS helper is not executable by authenticated: %', v_helper;
    end if;
  end loop;
end
$$;
