# Authentication & Authorization Contract — Initial Target Implementation

**Status:** Initial client-side policy projection implemented; authentication, backend enforcement and runtime verification remain pending.

## Identity boundary

Target distinguishes two authenticated identity sources:
- **Admin account:** canonical admin identity from the verified Admin user profile. Access requires an explicit unblocked state in the client projection.
- **Staff account:** canonical staff identity from the verified staff record, keyed to the authenticated user. Access requires an explicitly active staff record and an allow-listed staff role.

A staff identity must not inherit customer-profile blocking state. Customer block/unblock and staff activation/deactivation are separate operations owned by separate capabilities. Unknown roles, missing status values, blank identities and unsupported actions fail closed.

## Verified role/action projection

The following client policy mirrors only inspected backend helper groups:
- Admin: all actions represented by the current policy, subject to the client-visible unblocked state.
- Manager: product, order and user management.
- Order Manager: order and user management.
- Product Manager: product management only.
- Staff/settings/activity administration: Admin only.
- Supplier accounting RPCs: denied from the mobile client because inspected operations are postgres-only.
- Reseller access: denied until a backend role predicate, data contract and explicit access policy exist.

This is a UI/access projection for navigation and action affordances. It is **not** server authorization and does not replace RLS, RPC checks or API authorization. Do not expose a business operation until its backend contract is verified and enforces the same or stricter rule.

## Known backend blockers retained

Read-only inspection recorded these live issues; no production changes were made:
1. `private.is_admin()` checks `users.role='admin'` but omits `users.is_blocked`.
2. `private.has_staff_role()` treats NULL `staff.is_active` as active.
3. `public.is_admin_or_staff()` accepts any active staff role rather than a strict allow-list.
4. Customer blocking RPC can target a staff user's customer profile, which can deny the staff login through the legacy auth flow.
5. Staff Auth signup and staff-row creation are separate operations without transactional compensation; Auth trigger also creates a customer profile.

These require a reviewed backend migration and compatibility/rollback plan before claiming server-side identity isolation. This document and client code do not modify or deploy the live backend.

## Session requirements before sign-in implementation

- Use the verified Supabase Auth sign-in endpoint and current project URL/key configuration without embedding secrets.
- Fetch only minimal identity fields; never use broad `select=*` for Admin identity.
- Resolve Admin vs Staff using canonical identity ownership and explicit precedence/uniqueness rules.
- Handle refresh-token rotation atomically; refresh tokens are single-use.
- Clear local session on sign-out, invalid/blocked identity and unrecoverable refresh failure.
- Do not treat a local user ID or cached role as proof of a valid server session.
- Do not expose business workspaces until server session and authorization checks succeed.

## Verification

- Pure Kotlin policy source compiled independently with the available Kotlin compiler.
- Focused executable policy checks recorded in the session handoff.
- Android Gradle build, JUnit execution, Supabase login/session tests, RLS/RPC authorization tests and device runtime tests remain NOT RUN because the environment has no Gradle executable or Android SDK and no approved test backend credentials.
