-- Restore execution rights for narrowly scoped Admin authorization helpers.
-- Each SECURITY DEFINER helper validates the authenticated Admin role itself.
grant execute on function private.can_manage_products() to authenticated;
grant execute on function private.can_manage_staff() to authenticated;
grant execute on function private.can_manage_orders() to authenticated;
grant execute on function private.admin_get_reseller_profiles() to authenticated;
