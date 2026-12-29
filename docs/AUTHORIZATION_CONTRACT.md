# Authentication & Authorization Contract — Target Domain Foundation

**Status:** Authentication domain, serialized session coordinator, Supabase Auth/minimal identity adapter, and Android Keystore token-store implementation are present in Target source. Android build/runtime, live login/refresh, composition-root configuration, UI integration and backend authorization correction are not verified. CORE-001 remains IN PROGRESS / NOT VERIFIED.

## Identity boundary

Target distinguishes two authenticated identity sources:
- **Admin account:** canonical Admin identity from the verified `users` profile, with `role=admin` and an explicitly unblocked `is_blocked=false`.
- **Staff account:** canonical Staff identity from the verified `staff` record, keyed to the authenticated user, with an allow-listed staff role and explicitly active `is_active=true`.

A staff identity must not inherit customer-profile blocking state. Customer block/unblock and staff activation/deactivation are separate operations owned by separate capabilities. Unknown roles, missing status values, blank identities and unsupported actions fail closed. If an Admin and Staff record simultaneously claim the same Auth identity, the resolver denies the ambiguous identity.

## Target domain implementation

- `core/auth/AdminAuthContracts.kt`: narrow auth gateway and minimal identity data-source contracts; identity projections contain only user id/role/is_blocked and staff id/role/is_active.
- `core/auth/AdminIdentityResolver.kt`: resolves Admin vs Staff, rejects mismatched IDs/ambiguous identity, rejects blocked or unknown Admin status, rejects inactive/unknown Staff role/status, and deliberately ignores `users.is_blocked` for Staff identities.
- `core/auth/AdminSessionCoordinator.kt`: coordinates sign-in, restored-session validation and sign-out; publishes Authenticated only after identity resolution; serializes lifecycle operations with a coroutine mutex; signs out identities denied by the resolver; does not store credentials or tokens.
- `AdminApplication.kt`: single composition root for the Auth runtime, using injected Gradle/environment configuration.
- `MainActivity.kt`: lifecycle-scoped sign-in and session entry UI; no business workspace is exposed after identity resolution until backend authorization gaps are resolved.
- `core/auth/AdminSessionTokenStore.kt`: sensitive token model with redacted string representation and an atomic replace/read/clear storage contract.
- `core/auth/AndroidKeystoreAdminSessionTokenStore.kt`: AES-256-GCM encrypted pair storage using Android Keystore; one preference value for access token, refresh token and expiry.
- `core/auth/SupabaseAuthClient.kt`: concrete Supabase Auth password sign-in, current-user verification, sign-out, refresh-token rotation, and minimal `users` / `staff` REST identity projections. Project URL and publishable key are injected; no service-role key is accepted or embedded. Network calls use `Dispatchers.IO`, and a mutex serializes refresh and authenticated requests.
- `core/auth/AdminSessionCoordinator.kt`: coordinator operations are serialized with a coroutine mutex to prevent concurrent state races.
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

- Verify the injected project URL and publishable key from approved non-secret build/environment configuration, then wire the adapter through a lifecycle-aware composition root.
- Exercise sign-in, current-user verification, role projection, refresh rotation, sign-out and RLS behavior against an approved non-production backend.
- Add/execute adapter contract tests and Android Keystore instrumentation tests, including key invalidation, process death and refresh concurrency.
- Review the live backend authorization defects listed below before exposing business workspaces. Client identity resolution is not a substitute for backend enforcement.
- Do not treat a local user ID or cached role as proof of a valid server session.
- Do not expose business workspaces until server session and authorization checks succeed.

## Verification

- Local Kotlin 1.9.0 harness compiled equivalent domain/security source and passed 45 executable assertions across role/action mapping, identity resolution and session denial/sign-out behavior.
- Existing JUnit suites were added but not executed. The Supabase adapter has not yet been exercised against a fake-transport test suite; the sign-in UI has not been instrumented or device-tested.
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


## Auth adapter contract test coverage — 2026-12-29

Added fake-transport tests for sign-in and token persistence, minimal identity projection fields, expiry-triggered refresh rotation, sign-out local cleanup and HTTPS configuration. Added a concurrent sign-in/sign-out coordinator serialization regression test. These tests have not been executed. Gradle executable/wrapper and Android SDK are unavailable in the current environment; do not treat test source as passing evidence.


## Authenticated feature REST gateway — 2026-12-29

Added `AuthenticatedSupabaseRestGateway` and `AuthenticatedSupabaseRequest` as the only feature-facing authenticated PostgREST seam. `SupabaseAuthClient` implements it and runs feature requests under the same session mutex used by sign-in, refresh, identity lookup and sign-out. Access/refresh tokens remain inside the Auth client/token store; request string representations redact token and body values. The gateway currently allows GET, POST and PATCH only; feature adapters cannot request DELETE through this seam.

Own Product consumes this gateway and relies on live RLS policy `own_products_admin_all` / `private.can_manage_products()`. This is not proof of live permission enforcement: no authenticated request or RLS denial test was run. Android build and JUnit remain NOT RUN because Gradle and Android SDK are unavailable.


## Supabase HTTP redirect credential boundary — 2026-12-29

The shared `UrlConnectionSupabaseTransport` now disables per-connection HTTP redirects before attaching request headers. A 3xx response is returned to the caller and treated as a failed Supabase request; the transport does not automatically follow a redirect with the Authorization bearer token or publishable-key header. The connection factory is injectable for deterministic transport tests.

Added `transportDisablesRedirectsForBearerRequests` to `SupabaseAuthClientTest`, checking redirect-following is disabled and the expected Authorization/apikey headers are attached to the original request. Test source was added but not executed: this environment has no Gradle executable/wrapper or Android SDK. No live Supabase request, backend/database/configuration change or credential use occurred. CORE-001 remains IN PROGRESS / NOT VERIFIED.

## Auth-owned request header enforcement — 2026-12-29

The feature-facing authenticated REST gateway now rejects caller-supplied `Authorization`, `apikey`, `Host`, `Proxy-Authorization` and `Cookie` headers case-insensitively. These headers are owned by the shared transport/Auth boundary; a feature adapter cannot replace the current session bearer token, publishable key or request host through its optional headers map. Ordinary feature headers such as `Prefer` and `Range` remain supported.

Added a JUnit test source that attempts each reserved header and asserts rejection occurs before any transport request. Test was NOT RUN because Gradle/wrapper and Android SDK are unavailable. No live backend/network request or database/configuration change. CORE-001 remains IN PROGRESS / NOT VERIFIED.

**Toolchain evidence for the redirect/header hardening:** attempted `gradle :app:testDebugUnitTest` → exit 127 (`gradle: command not found`); no Gradle wrapper and no Android SDK environment. A temporary standalone Kotlin/JDK probe of the fake connection redirect/header primitive passed 4 assertions. This does not verify the repository test suite, Android source compilation or runtime behavior.

## Client role/action matrix regression evidence — 2026-12-29

Added test-source coverage for Admin, Manager, Order Manager and Product Manager across all current `AdminAction` values, plus fail-closed null, blocked/unknown-block, inactive/unknown-active and blank-principal cases. Supplier accounting and reseller access remain denied in the client policy until a verified server-side action contract exists. A standalone Kotlin/JDK smoke harness passed 80 assertions against the current policy logic. Repository JUnit, Android compilation and live RLS/RPC tests were not run. This does not remediate the live `private.is_admin()` helper's missing `users.is_blocked` check; no production/backend change was made.

## Supabase project origin validation — 2026-12-29

The shared Auth configuration now constrains the project URL to an HTTPS origin with a host and rejects embedded user-info, non-root path, query, fragment and surrounding whitespace. This reduces risk of credential-bearing transport requests being configured against malformed URLs. Test source covers valid and invalid origin cases; a standalone Kotlin/JDK smoke harness passed 7 assertions. Repository JUnit/Android build and live endpoint tests were not run. No backend change.

## Supabase token lifetime validation — 2026-12-29

The Auth adapter rejects token payloads with no usable expiry, non-positive expires_in, an absolute expires_at at or before the current clock, or overflow while calculating relative expiry. This check occurs before the token pair is persisted, preventing malformed/expired responses from becoming the locally stored session. Fake-transport test source covers missing, zero and past expiry values.

These are source-level safeguards only. The test has not been executed; Gradle/JUnit, Android compilation, live refresh and device/Keystore checks remain NOT RUN. No backend or production setting was changed.


## Live authorization recheck — 2026-12-29

Read-only inspection of the owner-approved Supabase project `bxffcrmelmrtircrmipp` confirmed `private.current_admin_role()` checks `public.users.is_blocked` before returning an Admin/staff role. `private.is_admin()` delegates to that helper, so the earlier checkpoint stating that `is_admin()` omitted the blocked-user check is stale and must not be used as a current finding. `private.can_manage_products()`, `private.can_manage_orders()` and `private.can_manage_users()` also delegate to the same current role helper with their documented role allowlists.

A separate staff identity read blocker remains: `public.staff` currently has only the `staff_admin_all` RLS policy (`private.can_manage_staff()`), while the Target login resolver reads the caller's own staff row using an authenticated SELECT. A non-Admin staff member therefore cannot currently read their own staff profile through this path. `public.users` permits self SELECT, but this does not resolve the staff row. Do not broaden the policy or change live RLS without owner approval. Staff sign-in remains BLOCKED pending an approved, narrowly scoped self-read contract and positive/negative RLS tests. Admin identity resolution can proceed under the current server role helper, subject to actual authenticated tests.

Evidence: read-only `pg_get_functiondef` for `private.current_admin_role`, `private.is_admin`, `private.can_manage_products`, `private.can_manage_orders`, `private.can_manage_users`; `pg_policies` for `public.users` and `public.staff`; and `information_schema.role_table_grants` for authenticated access. No database, policy, grant or production data was changed. No authenticated end-to-end test was run.

## Admin people directory projection — 2026-12-29

Target now includes an Admin-only, read-only people directory. It reads customer profiles and staff records under existing RLS, excludes any `users.id` also present as either `staff.id` or `staff.uid`, and displays the current role/action projection from `AdminAccessPolicy`. No customer block/unblock, staff provisioning, activation or role mutation is exposed. The legacy `admin_set_user_blocked` updates `users` by ID without excluding IDs present in `staff`, while the Auth trigger creates a customer profile for each Auth identity; therefore customer blocking must remain disabled until a customer-only guarded backend contract exists. Staff lifecycle writes remain disabled until transactional Auth/staff provisioning and safe role/activation RPCs exist. This UI projection does not alter live authorization or RLS.

## Role-aware sector routing — 2026-12-29

Target `MainActivity` and `BusinessSectorActivity` now route by the existing `AdminAccessPolicy` action projection. Own Business requires both product and order actions. Supplier Business is available to product-capable users; an order-only role enters directly into Supplier Orders. People/Staff and Activity routes require their Admin-only actions. The Reseller card remains disabled. Staff identity projection is ready in the client but remains unusable for non-Admin accounts because live `public.staff` RLS has no self-read policy; no client bypass or production RLS change was made. The sign-in screen explicitly states this blocker.
