-- Regression test: future private functions must not inherit PUBLIC EXECUTE.
-- Run after 20261230200000_private_function_default_acl.sql as postgres.

do $$
declare
  v_oid oid;
  v_public_exec boolean;
  v_anon_exec boolean;
  v_authenticated_exec boolean;
begin
  if current_user <> 'postgres' then
    raise exception 'Run this default-privilege regression test as postgres; current role is %', current_user;
  end if;

  execute 'create function private.__acl_default_probe_20261230() returns integer language sql as ''select 1''';
  select p.oid into v_oid
  from pg_proc p
  where p.pronamespace = 'private'::regnamespace
    and p.proname = '__acl_default_probe_20261230';

  if v_oid is null then
    raise exception 'Could not create private default ACL probe';
  end if;

  select exists (
    select 1
    from aclexplode(coalesce(p.proacl, acldefault('f', p.proowner))) a
    where a.grantee = 0 and a.privilege_type = 'EXECUTE'
  ) into v_public_exec
  from pg_proc p where p.oid = v_oid;

  v_anon_exec := has_function_privilege('anon', v_oid, 'EXECUTE');
  v_authenticated_exec := has_function_privilege('authenticated', v_oid, 'EXECUTE');

  execute 'drop function private.__acl_default_probe_20261230()';

  if v_public_exec or v_anon_exec or v_authenticated_exec then
    raise exception 'New private function inherited client EXECUTE: PUBLIC %, anon %, authenticated %',
      v_public_exec, v_anon_exec, v_authenticated_exec;
  end if;
end
$$;
