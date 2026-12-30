-- BE-SEC-002: allow an authenticated staff member to resolve only their
-- own active staff identity. Staff administration remains Admin-only.
--
-- This policy grants no INSERT, UPDATE, or DELETE path. Existing
-- staff_admin_all policy remains the sole write-capable policy and continues
-- to require private.can_manage_staff().

drop policy if exists staff_active_self_select on public.staff;

create policy staff_active_self_select
  on public.staff
  for select
  to authenticated
  using (
    uid = (select auth.uid())
    and is_active is true
  );

comment on policy staff_active_self_select on public.staff is
  'Allows an authenticated user to read only their own active staff identity; no self-service staff mutations.';
