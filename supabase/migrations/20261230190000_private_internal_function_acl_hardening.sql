-- Restrict direct execution of private implementation functions.
-- Only functions called directly by RLS policies remain executable by authenticated.
-- SECURITY DEFINER public/business-schema wrappers continue to call private routines
-- as their owner; trigger functions are invoked by PostgreSQL, not client EXECUTE.

begin;

revoke all privileges on all functions in schema private
  from public, anon, authenticated;

grant execute on function private.can_manage_chats() to authenticated;
grant execute on function private.can_manage_finance() to authenticated;
grant execute on function private.can_manage_orders() to authenticated;
grant execute on function private.can_manage_products() to authenticated;
grant execute on function private.can_manage_staff() to authenticated;
grant execute on function private.can_manage_users() to authenticated;
grant execute on function private.current_reseller_id() to authenticated;
grant execute on function private.is_admin() to authenticated;

commit;
