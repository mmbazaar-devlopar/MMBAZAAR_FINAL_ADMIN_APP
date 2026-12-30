-- Harden the private trigger function ACL without changing trigger behavior.
-- PostgreSQL does not require callers to have EXECUTE on a trigger function:
-- the trigger invokes it as part of the triggering statement.
-- Keep this narrow; private helper functions used by RLS and invoker RPC wrappers
-- intentionally retain their existing grants until a complete dependency audit exists.

begin;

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
    raise exception 'Expected private.guard_customer_chat_receipt_update() trigger function was not found';
  end if;

  if not exists (
    select 1
    from pg_trigger t
    join pg_class c on c.oid = t.tgrelid
    join pg_namespace n on n.oid = c.relnamespace
    where t.tgfoid = v_function
      and not t.tgisinternal
      and n.nspname = 'public'
      and c.relname = 'chat_messages'
      and t.tgname = 'guard_customer_chat_receipt_update'
  ) then
    raise exception 'Expected chat_messages receipt guard trigger is not attached';
  end if;

  execute 'revoke all privileges on function private.guard_customer_chat_receipt_update() from public, anon, authenticated';
end
$$;

commit;
