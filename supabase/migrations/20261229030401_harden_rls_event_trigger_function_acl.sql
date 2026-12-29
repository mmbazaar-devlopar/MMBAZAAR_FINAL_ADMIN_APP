-- Restrict the internal RLS-enforcement event trigger function to trusted database roles.
-- The existing ensure_rls event trigger remains enabled and continues to run as its owner.
REVOKE EXECUTE ON FUNCTION public.rls_auto_enable() FROM PUBLIC, anon, authenticated;

COMMENT ON FUNCTION public.rls_auto_enable() IS
'Internal DDL event-trigger function. Execution is restricted to the database owner; it automatically enables RLS on newly created public tables.';
