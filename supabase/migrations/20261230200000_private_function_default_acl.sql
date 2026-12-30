-- Prevent newly-created private functions from inheriting PostgreSQL's
-- default EXECUTE grant to PUBLIC (which also includes anon/authenticated).
-- Existing functions are handled by the separate private-function ACL migration.
-- RLS helper functions must receive an explicit authenticated grant in their
-- own migration when directly referenced by a policy.

begin;

alter default privileges for role postgres in schema private
  revoke execute on functions from public;

commit;
