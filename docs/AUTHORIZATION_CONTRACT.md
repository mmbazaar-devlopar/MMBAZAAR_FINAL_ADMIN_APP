# Authentication & Authorization Contract — Target Domain Foundation

**Status:** Authentication/identity/session domain contracts implemented. No concrete Supabase transport, secure token store, Android UI integration or backend authorization correction is implemented. CORE-001 remains AUDITED (partial) / NOT VERIFIED.

## Identity boundary

Target distinguishes two authenticated identity sources:
- **Admin account:** canonical Admin identity from the verified `users` profile, with `role=admin` and an explicitly unblocked `is_blocked=false`.
- **Staff account:** canonical Staff identity from the verified `staff` record, keyed to the authenticated user, with an allow-listed staff role and explicitly active `is_active=true`.

A staff identity must not inherit customer-profile blocking state. Customer block/unblock and staff activation/deactivation are separate operations owned by separate capabilities. Unknown roles, missing status values, blank identities and unsupported actions fail closed. If an Admin and Staff record simultaneously claim the same Auth identity, the resolver denies the ambiguous identity.

## Target domain implementation

- `core/auth/AdminAuthContracts.kt`: narrow auth gateway and minimal identity data-source contracts; identity projections contain only user id/role/is_blocked and staff id/role/is_active.
- `core/auth/AdminIdentityResolver.kt`: resolves Admin vs Staff, rejects mismatched IDs/ambiguous identity, rejects blocked or unknown Admin status, rejects inactive/unknown Staff role/status, and deliberately ignores `users.is_blocked` for Staff identities.
- `core/auth/AdminSessionCoordinator.kt`: coordinates sign-in, restored-session validation and sign-out; publishes Authenticated only after identity resolution; signs out identities denied by the resolver; does not store credentials or tokens.
- `core/auth/AdminSessionTokenStore.kt`: sensitive token model with redacted string representation and an atomic replace/read/clear storage contract for a future Android Keystore-backed adapter.
- `core/security/AdminAccessPolicy.kt`: fail-closed UI action projection based on inspected role predicates.
- JUnit suites: `AdminAccessPolicyTest.kt` and `AdminAuthenticationDomainTest.kt`, including token string redaction.

The domain contracts do not implement an HTTP client or claim a valid server session. The concrete adapter must use the verified Supabase Auth endpoint, current project URL and publishable key from non-secret environment configuration, minimal REST projections, atomic refresh-token rotation and secure Android Keystore-backed storage. No service-role key may enter the client.

## Verified role/action projection

The current policy mirrors only inspected backend helper groups:
- Admin: all actions represented by the current policy, subject to the client-visible unblocked state.
- Manager: product, order and user management.
- Order Manager: order and user management.
- Product Manager: product management only.
- Staff/settings/activity administration: Admin only.
- Supplier accounting RPCs: denied from the mobile client because inspected operations are postgres-only.
- Reseller access: denied until a backend role predicate, data contract and explicit access policy exist.

This is a UI/access projection. It is **not** server authorization and does not replace RLS, RPC checks or API authorization. Do not expose a business operation until its backend contract is verified and enforces the same or stricter rule.

## Known backend blockers retained

Read-only inspection recorded these live issues; no production changes were made:
1. `private.is_admin()` checks `users.role='admin'` but omits `users.is_blocked`.
2. `private.has_staff_role()` treats NULL `staff.is_active` as active.
3. `public.is_admin_or_staff()` accepts any active staff role rather than a strict allow-list.
4. Customer blocking RPC can target a staff user's customer profile, which can deny the staff login through the legacy auth flow.
5. Staff Auth signup and staff-row creation are separate operations without transactional compensation; Auth trigger also creates a customer profile.

These require a reviewed backend migration and compatibility/rollback plan before claiming server-side identity isolation. This document and client code do not modify or deploy the live backend.

## Remaining session implementation requirements

- Implement the concrete Supabase Auth adapter and verify endpoint/configuration without embedding credentials.
- Fetch only minimal identity fields; never use broad `select=*` for Admin identity.
- Use the coordinator from lifecycle-aware Android presentation only after adapter and server authorization are verified.
- Handle refresh-token rotation atomically; refresh tokens are single-use.
- Clear local session on sign-out, invalid/blocked identity and unrecoverable refresh failure.
- Serialize concurrent refresh/sign-in/sign-out operations; current coordinator is a domain orchestration seam and is not yet concurrency-safe for multiple simultaneous callers.
- Do not treat a local user ID or cached role as proof of a valid server session.
- Do not expose business workspaces until server session and authorization checks succeed.

## Verification

- Local Kotlin 1.9.0 harness compiled equivalent domain/security source and passed 45 executable assertions across role/action mapping, identity resolution and session denial/sign-out behavior.
- JUnit suites were added but not executed.
- Android Gradle build, Android source compilation, Supabase login/session/refresh tests, RLS/RPC authorization tests and device runtime tests remain NOT RUN because Gradle and Android SDK are unavailable and no approved test backend credentials are configured.
- No backend/database/production setting was changed.

## Exact live backend identity-function evidence — 2026-12-29

Read-only SQL inspection of the active mm-bazaar project confirmed:
- private.is_admin() returns true when public.users.id = auth.uid()::text and role='admin'; it does not inspect is_blocked.
- private.has_staff_role(p_roles) checks staff.id = auth.uid()::text, role = ANY(p_roles), and coalesce(is_active,true)=true. NULL is_active is therefore accepted.
- private.can_manage_orders() = private.is_admin() OR has_staff_role(['manager','order_manager']).
- private.can_manage_users() uses the same Admin/manager/order_manager group.
- private.can_manage_products() uses Admin/manager/product_manager.
- public.is_admin_or_staff() checks public.is_admin() OR any matching staff row with coalesce(is_active,true)=true; it has no role allow-list.
- public.admin_set_user_blocked(text,boolean) checks can_manage_users(), then updates public.users by id only. It does not require role='customer' and does not exclude ids present in public.staff.
- auth.users has AFTER INSERT trigger on_auth_user_created calling public.handle_new_auth_user(); that function inserts a public.users profile with role='customer' for every Auth user (ON CONFLICT DO NOTHING).
- public.staff.is_active is nullable with default true; public.users.is_blocked is nullable with default false. Both role columns are nullable free text. The staff/customer overlap is therefore an actual schema/workflow behavior, not merely a UI display issue.
- anon cannot execute admin_set_user_blocked; authenticated can. Authenticated can execute the private identity helper functions.

**Safe remediation design, NOT APPLIED:** make Admin predicate require is_blocked IS FALSE; make Staff predicate require is_active IS TRUE and an explicit allow-listed role; align is_admin_or_staff with that allow-list; restrict customer block RPC to customer profiles not present in staff; and separate staff identity from customer list/block ownership. Any live change needs a reviewed migration, compatibility checks, backup/recovery and rollback, plus explicit owner approval. No SQL write or migration was performed.
