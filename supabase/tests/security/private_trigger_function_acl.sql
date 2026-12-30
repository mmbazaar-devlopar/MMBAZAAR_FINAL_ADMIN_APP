-- Run after migration 20261230180000_private_trigger_function_acl_hardening.sql.
-- This is a catalog-level regression test; it does not mutate application data.

do $$
declare
  v_function oid;
begin
  select p.oid
    into v_function
  from pg_proc p
  join pg_namespace n on n.oid = p.pronamespace
  where n.nspname = 'private'
    and p.proname = 'guard_customer_chat_receipt_update'
    and p.prorettype = 'trigger'::regtype;

  if v_function is null then
    raise exception 'FAIL: private receipt guard trigger function is missing';
  end if;

  if has_function_privilege('anon', v_function, 'EXECUTE')
     or has_function_privilege('authenticated', v_function, 'EXECUTE')
     or has_function_privilege('public', v_function, 'EXECUTE') then
    raise exception 'FAIL: trigger function remains executable by an API role or PUBLIC';
  end if;

  if not exists (
    select 1
    from pg_trigger t
    join pg_class c on c.oid = t.tgrelid
    join pg_namespace n on n.oid = c.relnamespace
    where t.tgfoid = v_function
      and not t.tgisinternal
      and t.tgenabled <> 'D'
      and n.nspname = 'public'
      and c.relname = 'chat_messages'
      and t.tgname = 'guard_customer_chat_receipt_update'
  ) then
    raise exception 'FAIL: chat_messages receipt guard trigger is missing or disabled';
  end if;

  raise notice 'PASS: trigger function ACL is restricted and trigger remains enabled';
end
$$;
