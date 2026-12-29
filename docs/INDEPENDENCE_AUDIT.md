# INDEPENDENCE AUDIT — MM BAZAAR FINAL ADMIN APP

**Purpose:** Evidence register for canonical capability ownership, controlled dependencies and isolation. This is not proof that independence has already been achieved.

## 1. Target scope and sector ownership

One Android app contains:
- **MM BAZAAR** — Own Business.
- **MM BAZAAR (Supplier)** — Supplier Business.
- **MM BAZAAR (Reseller)** — Reseller Business.

Every capability and persisted business concept has exactly one canonical owner. Shared neutral infrastructure is allowed; sector-specific state, calculations, permissions, data writers and ledgers remain separate.

The old Admin App is the Existing Functionality Reference Source. Target architecture/feature plan defines required scope. Missing source features still require development.

## 2. Classification and evidence rules

Each logical capability must be classified after source/backend inspection:
- `EXISTING_AND_WORKING`
- `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`
- `MISSING_FROM_SOURCE`
- `DUPLICATE_OR_RETIREMENT_REVIEW`
- `NOT CLASSIFIED` until sufficient evidence exists.

Record exact source path/route/callers or evidence of absence; current behavior; reusable code; defects and missing capabilities; backend dependencies; target owner/path; permissions; financial ownership; tests and evidence. Do not infer independence from folder names, screenshots or architecture diagrams.

## 3. Capability-level independence checklist

Audit each capability down to:
- page, screen, navigation destination and sub-feature;
- tab, filter, search, menu, button, dialog and action;
- workflow, state transition, lifecycle and background task;
- domain rule, validation and calculation;
- data record, table/view/RPC/API, writer and canonical source;
- configuration, cache and mutable state;
- sector, module, record and action permission;
- loading/empty/success/error behavior;
- tests, logs and audit trail.

For each, verify:
1. One canonical owner and one authoritative writer/source.
2. Public contract is narrow, explicit and documented.
3. No private implementation imports or circular dependency.
4. No cross-sector private repository/ledger access.
5. Cross-feature writes go through the owning contract.
6. Backend RLS/RPC/API enforces permissions; UI gating alone is insufficient.
7. Failure in one capability does not unnecessarily disable unrelated capabilities.
8. State/configuration is isolated or explicitly shared by contract.
9. Duplicate screens, calculations, settings, tables and ledgers are absent or resolved.
10. Allowed and forbidden interactions have actual tests.

## 4. Required audit record

| Field | Evidence to record |
|---|---|
| Capability ID | Stable identifier and sector |
| Canonical owner | One feature/domain owner |
| Source classification | One of the classifications above |
| Source location and behavior | Exact repository/module/file/route/actions/callers or evidence of absence |
| Reusable UI/code | Specific components/logic and reuse rationale |
| Corrections/gaps | Defect, root cause, missing capability |
| Target location | Canonical target owner/module/path |
| Public contract | Interface/event/use case and caller list |
| Backend/data owner | Tables/views/RPCs/triggers/RLS/API and authoritative writer |
| Permission boundary | Sector/module/record/action enforcement |
| Dependencies | Allowed and forbidden imports/calls/data access |
| Financial ownership | Sector ledger, amount meaning, posting owner |
| Test cases/evidence | Isolation, failure, permission, contract and regression results |
| Status | NOT AUDITED / AUDITING / PASS / FAIL / NOT APPLICABLE / NOT VERIFIED |

## 5. Initial capability register

The rows below are target audit scopes, not proof of implementation or independence. All unknown details remain NOT VERIFIED.

| Capability ID | Capability / sector | Canonical owner | Source / target mapping | Backend and permission evidence | Independence tests | Status |
|---|---|---|---|---|---|---|
| OWN-001 | Dashboard — MM BAZAAR | Own Dashboard | Source: `MM_BAZAAR_ADMIN_APP` main `6123850`; audited Dashboard VM/domain/sections/finance RPC. Target mapping pending | Dashboard repository aggregates owned datasets through a read-only projection; finance/permissions/RPC and realtime refresh boundaries require verification | Not run; source shows section-scoped loading, but no runtime isolation evidence | AUDITED / NOT VERIFIED |
| OWN-002 | Products/catalog | Own Products | Pending audit | Not verified | Not run | NOT VERIFIED |
| OWN-003 | Inventory/stock | Own Inventory | Pending audit | Not verified | Not run | NOT VERIFIED |
| OWN-004 | Purchases/costs | Own Purchases | Pending audit | Not verified | Not run | NOT VERIFIED |
| OWN-005 | Orders/customers | Own Orders | Source OrdersRepository/OrderMapper/OrderFilterPolicy mapped; Target read-only OwnOrderRepository + admin_get_orders adapter/controller/view | RPC checks private.can_manage_orders(); shared Auth gateway only; no writes | Filter smoke equivalent-domain 4 assertions; JUnit/Android/runtime/RPC tests NOT RUN | IN PROGRESS / NOT VERIFIED |
| SUP-001 | Supplier management/profile | SupplierManagementActivity + BusinessSectorActivity | Supplier profiles owned by Supplier sector; isolated global sector entry; not embedded in Own Business workspace | Authenticated shared gateway; existing suppliers RLS uses private.can_manage_products(); explicit safe projection excludes credential fields; no secret/API execution writer | No tests/build/runtime checks run | CODE COMPLETE / NOT VERIFIED; secure credential path BLOCKED |
| SUP-002 | Supplier orders/handoff | Supplier Orders | Pending audit | Not verified | Not run | NOT VERIFIED |
| SUP-003 | Earned profit/receivable/remittance | Supplier Finance | Pending audit; policy defined in BUSINESS_RULES | Not fully verified | Not run | NOT VERIFIED |
| RES-001 | Reseller profiles/access | Reseller Management | Pending audit | Not verified | Not run | NOT VERIFIED |
| RES-002 | Base price/margin snapshots | Reseller Pricing | Pending audit | Not verified | Not run | NOT VERIFIED |
| RES-003 | Reseller order/collection/payable | Reseller Orders/Finance | Some settlement/fulfillment policy OPEN | Not verified | Not run | NOT VERIFIED |
| CORE-000 | Android bootstrap shell | App Shell | Target: `app/src/main/java/com/mmbazaar/admin/MainActivity.kt`; static startup UI only | No backend calls or data writer; auth/permission boundary not implemented | Not run; no build/runtime/failure-isolation evidence | NOT VERIFIED |
| CORE-001 | Authentication/session and role authorization | Administration/Security | Old Admin AuthRepository/AuthViewModel/LoginActivity/SupabaseAuthRepository/SupabaseClient inspected; live users/staff RLS and private role helpers inspected | users/staff RLS enabled; self/Admin/manager role predicates inspected; full RPC and action matrix pending | No login, role-matrix or runtime test | AUDITED (partial) / NOT VERIFIED |
| XSEC-001 | Cross-sector overview/integration | Authorized shared projection only | Pending audit | Not verified | Not run | NOT VERIFIED |

Expand this register to every logical action/sub-feature during source inventory. Do not mark PASS until code/backend evidence and tests exist.

## 6. Cross-feature dependency register

| Caller capability | Owner capability | Contract/event/use case | Data accessed | Allowed? | Evidence/status |
|---|---|---|---|---|---|
| TBD | TBD | TBD | TBD | NOT VERIFIED | Pending source/backend audit |

## 7. Findings and remediation

| Finding ID | Affected capability | Evidence/root cause | Severity | Proposed remediation | Retest evidence | Status |
|---|---|---|---|---|---|---|
| TBD | TBD | No current full independence test evidence recorded in this register | TBD | Complete capability-level audit | Not run | NOT VERIFIED |

For every FAIL, record reproduction, affected owners, severity, safe fix, owner and retest. Never convert a finding to PASS without actual retest.

## 8. Acceptance

Accept independence only when:
- every in-scope logical capability has one canonical owner;
- source classification and target mapping are evidenced;
- imports, calls, data writers, contracts and dependencies are documented;
- sector/record/action permissions are enforced server-side;
- no unresolved critical/high boundary or authorization defect remains;
- failure isolation, forbidden interactions and cross-sector isolation tests pass;
- exceptions are documented and explicitly approved;
- source commit, target commit and backend/environment/date are recorded.

**Current state:** Initial Android bootstrap source exists, but application/backend independence is NOT VERIFIED. Authentication, sector/action authorization, feature contracts, backend RLS and runtime failure isolation remain unimplemented or unverified.


## Continuous independence verification

Independence is verified incrementally during each capability's design, implementation and acceptance, not only in a final audit. Follow `docs/CONTINUOUS_EXECUTION_PLAN.md`; record actual owners, imports, calls, data writers, contracts, RLS/permissions and test evidence as each capability advances. Documentation or folder structure alone never proves runtime independence.


## 9. OWN-001 source boundary evidence — 2026-12-29

Source checkpoint: `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP` main `61238507665b0f7abcc3828fe9992548359a946a` (read-only). Dashboard has one aggregate `DashboardRepository` contract and section-owned data contracts. `DashboardViewModel` composes section dataset requirements, caches loaded dataset keys, serializes refresh with a mutex and routes realtime table changes to loaded datasets. This is a useful separation pattern, but it does not prove feature independence or backend authorization.

Observed boundary risks requiring follow-up:
- Dashboard aggregate repository reads orders, products, suppliers, users, chats, expenses, activity logs and financial summary across owners; verify this remains read-only and is not reused as a business-feature writer.
- Dashboard refresh table list omits `supplier_settlement_adjustments`, so finance projection may become stale after an adjustment.
- Finance summary is a SECURITY DEFINER RPC guarded by `private.can_manage_orders()` in the source migration; actual authenticated Admin/manager/least-privilege behavior and grants/RLS are not runtime-verified.
- `supplier_collected` is a compatibility key for supplier product sale value, not supplier COD cash; UI wording currently risks a semantic ownership leak.

Status: source audit is partial. No independence PASS, no permission PASS and no runtime failure-isolation test is claimed. Target now has an initial Android Gradle/source scaffold; actual Target-side independence still cannot be tested until build/runtime and boundary tests exist.


## 10. Owner-directed sequencing update — 2026-12-29

The Dashboard-first hard gate has been removed by explicit owner direction. Dashboard remains a normal independently owned feature. Orders and unrelated capabilities are not blocked by Dashboard acceptance. Each capability must satisfy its own contract, ownership, permission, financial and regression criteria. Do not create artificial dependencies between feature owners. Existing Dashboard audit evidence is retained; no repeat audit is required unless code/backend evidence changes or a concrete implementation question remains.


## 11. CORE-000 Android bootstrap boundary checkpoint — 2026-12-29

**Target path:** `app/src/main/java/com/mmbazaar/admin/MainActivity.kt`.

Observed source boundary: the Activity owns only the initial static bootstrap presentation. It has no business-domain imports, no repository/data writer, no Supabase/network client, no credential handling, no sector selection and no permission decision. It does not call another feature. The manifest declares INTERNET only; that permission is not proof of an active network integration.

This is a narrow initial boundary, not proof of complete app-shell independence. Authentication/session, navigation, role/sector/action authorization, global error handling, lifecycle behavior and failure isolation are not implemented. No compilation or runtime tests were run because Gradle and Android SDK are unavailable. Status remains **NOT VERIFIED**. Reassess imports/contracts and add actual tests as each capability is implemented.


## 12. CORE-001 Authentication/session boundary evidence — 2026-12-29

**Read-only source evidence:** Old Admin main `61238507665b0f7abcc3828fe9992548359a946a`. Inspected the AuthRepository contract, AuthViewModel, LoginActivity, SupabaseAuthRepository and SupabaseClient. Source responsibilities are split into domain contract, UI/session orchestration and data/auth transport. The Application composition root provides one AuthRepository backed by the shared SupabaseClient. LoginActivity validates credentials, verifies existing sessions, optionally gates with device biometric, then opens MainActivity with a role key. SupabaseAuthRepository checks blocked user state and active staff state, then maps Admin/manager/order_manager/product_manager roles. The client persists session tokens encrypted with AES-GCM under Android Keystore and serializes refresh operations with a mutex. This is observed source behavior, not proof of security or compatibility.

**Live backend evidence:** `public.users` and `public.staff` both have RLS enabled. Users SELECT is self or `private.can_manage_users()`; staff SELECT is self (id = auth.uid) or Admin. User self-insert is restricted to customer role. Staff changes/full access are Admin-only. Private helpers `is_admin`, `has_staff_role`, `can_manage_users` and `can_manage_orders` are SECURITY DEFINER with fixed `search_path`; anon execution was false and authenticated execution true. Admin is derived from users.role; active staff role checks use staff.id = auth.uid and is_active. The inspected can_manage_users/orders predicates include Admin, manager and order_manager, not product_manager.

**Security Advisor snapshot:** warning for leaked-password protection disabled; anonymous-access-policy lint affected_count 43; five public guest-order SECURITY DEFINER RPC signatures executable by anon; 31 public SECURITY DEFINER RPCs executable by authenticated; pg_net extension in public. Guest RPCs may be intentional for User App guest checkout; authenticated functions may contain internal checks. No finding is declared exploitable until each function body, grants, caller and auth setting are reviewed. Do not disable anonymous access or modify production security settings without owner approval and compatibility analysis.

**Independence status:** Auth domain/UI/data separation is visible in source, but target-side canonical ownership, public contracts, permission enforcement and failure isolation are NOT VERIFIED. No authenticated login, session lifecycle, role/action matrix, RLS negative test, RPC authorization test or biometric runtime test was run. Target auth has not been implemented. The initial Target bootstrap Activity makes no auth/backend call and exposes no business actions.


## 12. CORE-001 follow-up — authorization contract evidence (2026-12-29)

Expanded source boundary inspection includes old Admin Application composition root, auth repository/provider, ViewModel, LoginActivity, role model, manifest/dependencies, shared Supabase client and shell navigation. Auth has one source repository contract; shell consumes the verified role passed by LoginActivity, then applies local section/action gates. This UI gating is supplemental only and does not establish backend enforcement.

Live predicate mapping:
- `private.can_manage_products()`: Admin, manager, product_manager.
- `private.can_manage_orders()` and `private.can_manage_users()`: Admin, manager, order_manager.
- `private.is_admin()`: currently checks only `users.role='admin'`; it does not include `users.is_blocked`. Old client blocks such users, but server-side privileged helpers may still authorize their session. Treat this as a high-priority authorization mismatch, not a passed boundary.
- Staff helper requires matching auth.uid and active staff row (null is treated as active by current predicate).

Anon-executable public SECURITY DEFINER guest-order token functions and order tracking were reviewed. Their current bodies include token/hash ownership checks or phone/order-code validation and throttling; preserve compatibility pending a full API caller audit. Admin RPC authorization inventory remains incomplete. No live data/config/schema was modified and no runtime permission tests were run.

Status: AUDITED (expanded partial) / NOT VERIFIED. Target-side imports/call graph, backend permission matrix and failure isolation remain untested.

## 13. OWN-005 Orders boundary evidence — 2026-12-29

Source Orders owns the customer order list, filters, status actions, invoice, notes, courier and refund UI. Its repository also owns supplier fulfillment reads/writes and supplier context, which overlaps the Supplier Business boundary. Target must split canonical supplier fulfillment ownership from customer-order aggregate/lifecycle; no duplicate supplier state writer.

Live `orders` RLS is enabled; customer reads are scoped to own user_id and administrative reads/actions use `can_manage_orders()`. Website and User App share the server checkout RPC. Order data contains order-time item price/purchasePrice/supplierId snapshots; public checkout response sanitizes internal fields.

Isolation risks: physical order deletion is exposed by old UI and implemented by a SECURITY DEFINER delete RPC; refund status is not a money-refund ledger; status transition and supplier bill fallback behavior need financial tests. Delivered total in the Orders UI is not a revenue source. Status: AUDITED (partial) / NOT VERIFIED. No Target imports/writers, dependency isolation, permission tests or regression tests have been run.

## 14. CORE-001 role/action independence follow-up — 2026-12-29

Old UI role gates and live backend role helpers were cross-mapped. Product capabilities use the product predicate; order and customer capabilities use order/user predicates; settings mutations are Admin-only. Supplier accounting functions restricted to postgres are not client API contracts. Do not infer authorization from the UI matrix alone; each Target action must map to its exact backend predicate.

Source reseller-sector navigation bypasses the UI policy (unconditionally listed and routed without an access check). The placeholder currently has no data access, but this is a known source boundary defect. Target role mapping must fail closed; unknown roles must not default to Manager. CORE-001 remains AUDITED (expanded partial) / NOT VERIFIED.

## 15. OWN-002/003 product and inventory boundary evidence — 2026-12-29

Old Admin writes own product catalogue data through `own_products`, while order/inventory operations use `products`; a SECURITY DEFINER compatibility trigger mirrors between `products`, `own_products` and `supplier_products`. Treat these as legacy compatibility surfaces for one product identity, not independent feature stores. Target must select a canonical product contract and never run independent business logic against both mirrors.

Inventory purchase and adjustment are distinct RPC-owned operations with separate ledgers. Old product editor/save and direct setStock paths also mutate stock/purchase_price, bypassing those ledgers. Target must reserve stock/cost writes for Inventory/Purchases operations; product catalogue owns only metadata and price fields according to the approved business model. Historical Own/Supplier sales classification currently relies on current product supplier_id instead of the order item supplierId snapshot. Product delete propagation can remove product rows referenced by JSON order history. Status: AUDITED (partial) / NOT VERIFIED; no dependency or financial reconciliation tests run.

## 16. OWN-007 Finance ownership and source boundary evidence — 2026-12-29

Finance is the presentation owner for the server financial summary and expense ledger. It consumes Order metrics and Supplier sync status through contracts; it must not duplicate Supplier receivable or Own COGS calculations locally. Live summary currently keeps Own margin, configured Supplier profit/remittance/due, supplier delivery expense and generic expenses separate. The `supplier_collected` wire key is product GMV, not COD cash. `total_sales` is combined product GMV, not MM BAZAAR revenue/cash.

Channel independence is not yet satisfied: the live order contract has no source/order_source, while the Finance policy defaults missing attribution to App. Expense rows have no sector/category metadata and can be hard-deleted by old UI. These need explicit source/retention decisions and reconciliation tests before Target implementation. Status: AUDITED (partial) / NOT VERIFIED.

## 17. OWN-006 collection and delivery boundary evidence — 2026-12-29

Old Admin and live order contract have one order status/courier metadata owner but no own payment-verification or collection ledger owner. Payment method and TrxID are order attributes only; courier tracking is metadata only. No own collection/refund transaction table or RPC was found. Supplier COD settlement is separate and cannot be reused as MM BAZAAR cash. Target must not infer cash received from delivered status or payment method. OWN-006 remains AUDITED (partial) / NOT VERIFIED.

## 18. Supplier feature ownership and data-boundary evidence — 2026-12-29

Supplier catalog sync is one deployed ResellHat-specific Edge Function; supplier order fulfillment is still implemented under Orders UI/OrdersRepository and SupplierRepository also fetches all orders into the shared `orders` cache. Target must move fulfillment to one Supplier-owned writer and consume a narrow customer-order reference contract. Legacy single-supplier and per-supplier fulfillment tables/functions coexist; COD RPC checks the legacy table while current UI writes the per-supplier table.

Supplier API credentials are currently selected by `select=*` through a suppliers table policy that includes product roles. Target must not return secrets to clients. Supplier delete reclassifies products as Own before attempting a separate supplier delete, violating sector isolation if the delete fails. ResellHat sync has one hard-coded integration identity, auto-repricing and unknown-stock default behavior; do not generalize these rules.

Supplier remittance, COD and adjustments are distinct but incomplete: remittance has no order allocation/status and rejects excess; COD/adjustment RPCs are postgres-only; delivery-cost payer/advance is not recorded. Supplier-collected COD is not MM cash. SUP-001..006 remain AUDITED (partial) / NOT VERIFIED; settlement/delivery implementation is policy-blocked.

## 19. Reseller capability absence and boundary — 2026-12-29

No reseller capability owner exists in old Admin beyond an empty placeholder; User App/Website have no reseller integration and live backend has no reseller tables/RPCs/role predicate. The shell exposes the placeholder without a role gate, but it currently performs no data access. Target must create one canonical Reseller feature boundary and backend authorization rather than extend the placeholder.

Explicit business rules already supplied cover fixed base price, reseller-added margin snapshots, MM customer collection and separate reseller payable. Approval/access, margin limits, payment evidence, fulfillment/delivery, refund allocation, settlement timing and deductions remain undefined. RES-001..004 are AUDITED (absent) and RES-005/006 are BLOCKED.

## 20. CORE-002/003/004 staff and audit isolation evidence — 2026-12-29

Staff Auth identity currently overlaps the customer profile owner: signup trigger creates users.role=customer for every Auth user, while Operations separately creates staff row. Customer list therefore includes staff. The customer block RPC is authorized for order/user managers and updates any users.id; login checks users.is_blocked before staff. This lets customer management mutate staff login state, violating feature isolation. Target must make customer-block and staff-activation separate canonical operations and ensure server-side target-role checks.

Activity logs are not an independent immutable audit owner: only Admin can write/read, client writes are best-effort, and rows are mutable. ProductNotifications is an in-app stock/category counter, not generic notifications. No push backend exists. CORE-002/003/004 remain AUDITED (partial) / NOT VERIFIED; no RLS failure-isolation tests run.
## 21. Target auth identity and permission projection — 2026-12-29

**Canonical owner:** shared authentication/security platform for authenticated identity projection and UI action gating. Staff activation belongs to Staff Administration; customer blocking belongs to Customer Management. These states must not share a writer or authority.

Target files:
- `app/src/main/java/com/mmbazaar/admin/core/security/AdminAccessPolicy.kt`
- `app/src/test/java/com/mmbazaar/admin/core/security/AdminAccessPolicyTest.kt`
- `docs/AUTHORIZATION_CONTRACT.md`

Independence boundaries implemented in the client projection:
- AdminAccount and StaffAccount are separate principal types.
- Staff authorization reads staff.is_active only; it cannot accidentally consume users.is_blocked.
- Unknown roles, blank IDs, null status and unsupported actions deny.
- Product, order and user action groups mirror only inspected backend helper predicates.
- Supplier accounting and Reseller access remain denied pending a verified client RPC/role contract.

**Not verified:** backend still has customer-block/staff-login coupling, blocked Admin helper mismatch, NULL staff-active permissiveness and an unrestricted active-staff helper. UI policy does not enforce server security. No imports/runtime/RLS failure-isolation test, JUnit run, Android build or device test was performed. Kotlin standalone policy compilation and 18 focused assertions passed. No database changes.

## 22. CORE-001 Target auth identity/session boundary — 2026-12-29

**Canonical owner:** shared Authentication/Security platform. Customer blocking remains Customer Management-owned; Staff activation remains Staff Administration-owned.

Target additions:
- core/auth/AdminAuthContracts.kt: minimal auth/identity ports and access projections.
- core/auth/AdminIdentityResolver.kt: canonical identity resolution.
- core/auth/AdminSessionCoordinator.kt: session orchestration.
- core/security/AdminAccessPolicy.kt: UI action projection.

Boundary guarantees implemented in domain code:
- Staff identity reads staff.is_active and role; it does not use users.is_blocked.
- Admin identity requires users.role=admin and explicit users.is_blocked=false.
- Admin+Staff identity collision, mismatched IDs, blank ID, unknown role/status and inactive staff are denied.
- Session state becomes Authenticated only after resolver authorization; denied identity is signed out.
- Identity adapter contract asks for only minimal columns, not select=*.

**Allowed dependencies:** Auth coordinator → Auth gateway + identity resolver; resolver → minimal identity data source + neutral security principal/role types.
**Forbidden dependencies:** Auth platform must not import Own/Supplier/Reseller repositories or ledgers; business features must not access raw tokens or bypass the session/permission contracts.

**Not verified:** concrete Supabase transport and query implementation, Android Keystore persistence, atomic refresh and concurrent session operations, UI lifecycle integration, server RLS/RPC consistency, actual login and failure-isolation tests. Live backend still has blocked-Admin helper mismatch, NULL staff-active permissiveness, customer-block/staff coupling and generic active-staff helper. No live changes.

A local Kotlin 1.9.0 harness compiled equivalent domain/security source and passed 40 assertions; JUnit and Android Gradle tests were not run. The domain layer is implemented but the Auth capability is NOT VERIFIED or ACCEPTED.

## 23. CORE-001 session-token boundary — 2026-12-29

Added auth-owned AdminSessionTokenStore contract. Only the Auth data adapter may own token persistence; business features and Presentation must not access raw access/refresh tokens. Token string rendering is redacted. Atomic pair replacement is required for rotating refresh-token correctness.

**Not implemented/verified:** Android Keystore-backed encrypted persistence, atomic disk transaction, refresh serialization, expiry/revocation handling, actual Auth HTTP adapter and device security tests. The token contract is not a concrete storage implementation and does not prove session security. Local equivalent-source harness passed 41 assertions; JUnit/Gradle/device tests not run.

## 24. CORE-001 cancellation/failure boundary — 2026-12-29

Auth coordinator now rethrows coroutine cancellation rather than converting cancellation into a failed or denied state. Rejected-session cleanup also rethrows cancellation, while ordinary cleanup failures preserve access denial. JUnit regression cases were added. Equivalent-source Kotlin harness passed 45 assertions.

Still NOT VERIFIED: concurrent caller serialization, lifecycle cancellation behavior on Android, concrete HTTP/token adapter, backend authorization, RLS/RPC and device tests.

## 25. CORE-001 live identity-writer and permission boundary verification — 2026-12-29

Fresh read-only SQL verified the canonical live writers/predicates:
- Auth trigger owner: auth.users AFTER INSERT → public.handle_new_auth_user → public.users role=customer.
- Customer block writer: public.admin_set_user_blocked, authorized by can_manage_users but target scope is only id-based and does not exclude staff.
- Admin predicate: users role=admin only; blocked status omitted.
- Staff predicate: staff role match with coalesce(is_active,true); null active passes.
- Generic is_admin_or_staff: any active staff record, no role allow-list.

This proves the customer-block/staff-login coupling is rooted in the backend target predicate and trigger model, not only duplicate UI. Exact schema/function evidence is recorded in docs/AUTHORIZATION_CONTRACT.md. No live mutation was made. Remediation requires a reviewed migration and owner approval. Independence remains NOT VERIFIED.


## 26. CORE-001 Android Keystore token storage ownership — 2026-12-29

**Canonical owner:** shared Authentication/Security platform, Auth data adapter only.

Target implementation: `AndroidKeystoreAdminSessionTokenStore` is confined to `core/auth` and implements only `AdminSessionTokenStore`. It does not expose token values to Presentation or business features. The full access/refresh pair and expiry are encoded into one payload, encrypted with Android Keystore AES-GCM, and persisted as one preference value. Key lookup/creation is synchronized within the process. Malformed ciphertext, decryption failure and persistence failure surface as errors; no silent session reset occurs.

**Allowed dependency:** Auth data/composition layer → `AdminSessionTokenStore`. **Forbidden:** business features or UI reading/writing raw tokens or accessing the Keystore alias/preferences directly.

**Not verified:** actual Android compile/runtime, device-backed Keystore behavior, process-death/reboot, backup/restore, key invalidation, concurrent multi-instance writes, IO-dispatcher enforcement, refresh rotation and coordinator lifecycle serialization. No dependency/import/runtime test or instrumentation test was run. Independence remains NOT VERIFIED. No backend or database changes.


## 27. CORE-001 Supabase Auth adapter ownership boundary — 2026-12-29

**Canonical owner:** shared Authentication/Security platform. `SupabaseAuthClient` is the single owner of Auth HTTP/session transport and minimal Admin/Staff identity projections.

Target file: `app/src/main/java/com/mmbazaar/admin/core/auth/SupabaseAuthClient.kt`.
- Auth gateway and identity data-source ports are implemented by one adapter, using only the required `users(id,role,is_blocked)` and `staff(id,role,is_active)` columns.
- Session token read/replace/clear remains behind `AdminSessionTokenStore`; the Android Keystore implementation owns encrypted persistence.
- Refresh, authenticated REST requests and sign-out are serialized within the adapter. Coordinator lifecycle transitions have a separate mutex.
- Config is injected; no feature owns a second Supabase Auth client or raw token store.

**Allowed:** app composition root → Auth client; Auth client → neutral HTTP transport and Auth token-store contract; identity resolver → narrow identity data-source interface. **Forbidden:** business features or UI accessing raw tokens, Auth HTTP endpoints, Keystore preferences or identity tables directly.

**Not verified:** dependency/import scan, runtime call graph, fake-transport tests, Android compile, staging RLS, refresh concurrency under device lifecycle, and backend predicate alignment. This is a source-level ownership boundary only; independence remains NOT VERIFIED. No backend change.


## 28. CORE-001 application composition boundary — 2026-12-29

`AdminApplication` is the single composition root for the Auth runtime. It creates one `SupabaseAuthClient`, one identity resolver, one session coordinator and one Keystore token store. Project URL/publishable key are supplied through Gradle properties or environment variables; feature code does not own configuration or construct duplicate clients. Missing config leaves the Auth runtime null.

Allowed dependency: Application composition root → shared Auth abstractions/adapters. Forbidden: Presentation or business features constructing independent Supabase clients, reading BuildConfig credentials directly, or accessing token storage. MainActivity only observes whether the Auth runtime is configured and exposes no business operation.

Not verified: actual Gradle config precedence, generated BuildConfig values, runtime dependency graph, live Auth/RLS and feature import scan. Independence remains NOT VERIFIED. No backend changes.


## 29. CORE-001 sign-in UI ownership and lifecycle boundary — 2026-12-29

`MainActivity` owns only the authentication entry UI and its Activity-scoped coroutine lifecycle. It consumes the single `AdminSessionCoordinator` from `AdminApplication`; it does not access Supabase HTTP, REST tables, BuildConfig values, token contents or Keystore preferences directly. Password text is transient in the UI and cleared after sign-in attempt. UI states map from the coordinator and configuration availability.

No business feature or sector destination is exposed from the Authenticated state. This is deliberate until server-side permission predicates and RLS/RPC consistency are verified. No cross-feature business dependencies were added.

Not verified: runtime navigation/call graph, lifecycle rotation/process death, accessibility, keyboard, low-end performance, UI tests and Android build. Independence remains NOT VERIFIED.

## 30. CORE-001 session restore failure boundary — 2026-12-29

**Canonical owner:** shared Authentication/Security platform (AdminSessionCoordinator / Supabase Auth adapter).

The Auth coordinator now distinguishes a confirmed identity denial from a generic restore failure:
- Confirmed Admin/Staff identity denial continues to clear the rejected session.
- Invalid refresh-token responses continue to be cleared by the Supabase adapter.
- A transient network or identity-query exception returns Failed but preserves the encrypted token pair for a later retry.
- Presentation still receives only AdminSessionState; it has no token-store access.

**Allowed:** Auth coordinator → Auth gateway/identity resolver; Auth adapter → token-store contract. **Forbidden:** UI/business features directly clearing tokens or treating arbitrary network failure as a business identity decision.

**Evidence:** Target-main coordinator and regression-test files reread and verified. A local Kotlin 1.9.0 coroutine harness passed the targeted transient-failure preservation assertion. Actual JUnit, Android build, device lifecycle, network-recovery and backend/RLS tests remain NOT RUN. Independence remains NOT VERIFIED; no backend/database changes.

## 31. OWN-002 Target product-domain ownership slice — 2026-12-29

Target adds feature/ownbusiness/products/domain/OwnProduct.kt and OwnProductPolicy.kt as the canonical Own Business catalogue domain. It owns product title, description, brand, category reference, image reference, selling price, previous price and active state. It does not own stock quantity changes, purchase-cost updates, purchase records or stock adjustments; those remain Inventory/Purchases operations.

Allowed dependency: Own Product UI/use cases → Own Product domain policy/model; Own Product data adapter → Own Product repository contract (to be added). Forbidden: product editor directly mutating stock/purchase-cost fields or calling Inventory/Purchases writers without their public operation contracts. Supplier/Reseller product records and ledgers are outside this owner.

Evidence is source-level only. Four JVM tests were added but not executed. Repository, imports/callers, backend writer, permission and failure-isolation boundaries remain NOT VERIFIED. OWN-002 remains IN PROGRESS / NOT VERIFIED.


## 32. OWN-002 product data adapter and Auth transport isolation — 2026-12-29

Canonical owner remains Own Business Products for catalogue metadata. `SupabaseOwnProductRepository` accesses only `public.own_products` through `AuthenticatedSupabaseRestGateway`; it does not import another business feature, query the legacy `products` compatibility shadow, or access token storage. The shared Auth client owns session/token refresh serialization and exposes only an authenticated request/response contract to feature adapters.

Allowed dependency: Own Product data adapter → shared AuthenticatedSupabaseRestGateway; application composition root → one Auth client + Own Product adapter. Forbidden: feature code reading tokens, creating a second Supabase client, writing `products`/supplier tables, mutating purchase cost or performing post-create stock changes. Product creation initializes stock at zero to override the current live schema default of 50; Inventory/Purchases own subsequent quantity/cost movements. Hard delete is deliberately absent pending historical reference/deletion behavior.

Live RLS evidence: `own_products_admin_all` policy for authenticated uses/checks `private.can_manage_products()`; table has an own-owner CHECK and a compatibility trigger that mirrors to `products`. Authenticated grants remain constrained by RLS. No backend mutation was made.

Evidence is source-level and read-only backend metadata. Repository/JUnit, import graph, actual authenticated requests, permission denial, failure isolation and Android runtime tests are NOT RUN. OWN-002 independence remains NOT VERIFIED.


## 33. OWN-002 Target repository and presentation ownership — 2026-12-29

**Canonical owner:** Own Business → Own Products. Target paths:
- `feature/ownbusiness/products/domain`: product and category domain projections, repository contract and product validation.
- `feature/ownbusiness/products/data`: canonical `own_products` adapter and active `categories` projection.
- `feature/ownbusiness/products/presentation`: state controller and native catalogue view component.
- Shared Auth owns the only authenticated REST transport and token refresh; Own Products receives no token and creates no Supabase client.

**Allowed backend interactions:** read/write catalogue metadata through `public.own_products`; read active category names/IDs through public SELECT on `public.categories`. Product updates do not write purchase_price or stock; new product creation sets stock=0 only to override the live table default. Inventory/Purchases remain the only future stock/cost writers. No delete API exists.

**UI/action boundary:** controller owns product list/search/draft/validation/save/activation state. The view emits user actions and renders loading, empty, error, success and permission-denied states. The component is not registered/routed, so it is not exposed while Auth/backend authorization defects remain unresolved. It is source-level separation only, not runtime independence evidence.

**Image integration:** deployed `admin-image-upload` v4 is JWT-verified and calls `admin_can_manage_products()` before server-side image conversion/storage. It was inspected read-only, not invoked. Image picker/uploader and contract tests remain pending.

**Verification:** Target source files were reread after writes. JUnit, Android compile/runtime, authenticated RLS positive/negative, feature failure-isolation and import/call-graph tests were NOT RUN. OWN-002 independence remains NOT VERIFIED / NOT ACCEPTED.

## 34. OWN-002 image upload ownership and integration boundary — 2026-12-29

**Canonical owner:** Own Business → Own Products.

- Presentation emits only the image-selection action and calls the Own Product controller with JPEG bytes supplied by the future Activity host.
- Controller owns upload lifecycle state and changes only the current Own Product draft's `imageUrl`.
- Own Product data adapter calls only the existing authenticated Supabase gateway and the dedicated `admin-image-upload` function contract.
- Shared Auth remains the sole owner of JWT/session refresh. No feature reads tokens, creates a second client or uses service-role credentials.
- Backend function owns JPEG validation, `admin_can_manage_products()` authorization, conversion and product-images storage writes.
- The product repository stores the returned WebP URL only when the product draft is subsequently saved through the existing own_products path. No stock, purchase-cost, Supplier or Reseller data is touched.

**Evidence:** Target source files and read-only deployed Edge Function v4 source/metadata inspected. No live upload invocation, storage mutation, database change or deployment.

**Not verified / pending:** Activity Result registration, URI stream limits, image orientation/downsampling/JPEG compression, host callback wiring, runtime call graph, JUnit, Android build, authenticated allow/deny upload tests, failure isolation and orphaned-object cleanup. Upload can leave unused storage objects if a draft is abandoned after upload; no delete contract is implemented. Independence remains NOT VERIFIED.

**Target main checkpoint:** `189461cdb4556296a1fee707db232657e4154c3e` (the current implementation/documentation batch was committed sequentially to `main`; the final note commit may advance this SHA).

## 35. OWN-002 image URI processing ownership — 2026-12-29

The canonical Own Products data boundary now contains `OwnProductImageContentReader`, which accepts an Android URI supplied by its host and returns a bounded JPEG byte array. It owns source-size enforcement (25 MiB), bounds-first decode/downsampling (2048 px maximum dimension), EXIF orientation/mirroring, JPEG compression (5 MiB maximum) and bitmap cleanup. AndroidX ExifInterface is a direct dependency of the app; no feature-specific image service or duplicate Supabase client is introduced.

Allowed dependency: the future Own Product presentation host supplies a picker URI to this reader, then passes the returned JPEG bytes to the existing Own Product controller/repository contract. The reader has no network, repository, token, storage, database or cross-sector access. It does not request storage permissions or retain the URI.

The reader is not host-wired and the screen remains unrouted. Activity Result lifecycle, picker callback, actual device EXIF/large-image/low-memory behavior and compile/test evidence remain NOT VERIFIED. No backend/database/storage change. OWN-002 independence remains NOT VERIFIED / NOT ACCEPTED.


## 36. OWN-003 Own Inventory canonical ownership and backend boundary — 2026-12-29

**Canonical owner:** MM BAZAAR → Own Business → Inventory.

- Own Products owns catalogue metadata and image/category/selling-price operations.
- Own Inventory owns current stock projection and stock adjustment. It reads the RLS-protected `own_products` projection under `own_products_admin_all` / `private.can_manage_products()`.
- Existing stock-adjustment RPC remains the only Inventory stock writer. It updates the legacy `products` compatibility surface; the existing synchronization trigger mirrors stock to `own_products`. Target does not directly patch either table for stock. After a successful adjustment the controller marks the local projection stale and requires an authoritative reload, avoiding stale cross-feature cost projections.
- Shared Auth is the only owner of tokens and authenticated REST transport. Inventory has no token access, independent Supabase client or cross-sector repository access.
- Current product count/stock units/stock value are calculated from the protected current product projection. Target does not call the legacy summary RPC because its historical purchase/adjustment and sales/COGS/gross-profit fields are filtered by current product ownership and can change historical attribution.
- Inventory does not own purchase entry or purchase-cost writes. Those belong to OWN-004 Purchases.

**Not verified:** UI is not routed; Android/JUnit/device runtime tests and authenticated positive/negative RPC tests have not run. No live RPC, database, RLS, trigger or storage write was performed. OWN-003 independence remains NOT VERIFIED / NOT ACCEPTED.

## 37. OWN-004 Own Purchases canonical ownership and backend boundary — 2026-12-29

**Canonical owner:** MM BAZAAR → Own Business → Purchases.

- Purchases owns purchase-entry validation, vendor/invoice/note fields, purchase lifecycle state and the single purchase RPC writer.
- Product selection uses the narrow read-only `OwnProductDirectory` contract from Own Products; Purchases does not import the product UI/controller/repository implementation or write catalogue metadata.
- `SupabaseOwnPurchaseRepository` calls only `admin_record_own_product_purchase` through the shared Auth gateway. Backend locks the Own product, updates stock and weighted-average purchase cost, and inserts the purchase ledger row.
- Inventory reads the mirrored current stock/cost projection and owns stock adjustment through its separate guarded RPC. No duplicate purchase or stock writer exists.
- Shared Auth owns the authenticated transport and token refresh. Purchases receives no token and creates no independent Supabase client.
- Historical purchase totals/lists from the legacy summary RPC are not displayed because they are filtered by current product ownership.

**Not verified:** purchase UI is not routed; JUnit/Gradle/Android/device tests and authenticated positive/negative RPC tests have not run. No live purchase RPC or database write. OWN-004 independence remains NOT VERIFIED / NOT ACCEPTED.

## 21. OWN-004 purchase ambiguous-outcome boundary — 2026-12-29

**Canonical owner:** Own Business → Purchases.

- The Purchases data adapter owns classification of ambiguous RPC outcomes; it does not retry the money/stock operation.
- Network I/O failures/timeouts, HTTP 5xx and unusable successful responses are represented by the Purchases-owned OwnPurchaseOutcomeUnknownException.
- The Purchases controller owns the fail-closed in-memory purchaseOutcomeUnknown state and rejects subsequent submissions while that controller remains alive.
- The Purchases view renders the reconciliation warning and disables the submit action in that state.
- The shared Auth gateway remains the sole owner of session/token refresh and authenticated request transport; no raw token or second client was introduced.
- HTTP 4xx remains a surfaced rejection. Coroutine cancellation propagates, while the controller records an unknown outcome because cancellation may occur after server commit.

**Boundary limitation:** the guard is process-memory only and resets after controller recreation/restart. The backend RPC has no idempotency key or reconciliation token, so no durable duplicate-prevention or authoritative retry-safety claim is possible. Server-side idempotency and a canonical reconciliation query remain unimplemented. No backend/database change. Added controller regression test source; not executed. Independence and OWN-004 remain NOT VERIFIED / NOT ACCEPTED.

## 22. OWN-005 read-only Orders boundary — 2026-12-29

**Canonical owner:** MM BAZAAR → Own Business → Orders (read-only customer-order projection only).

- Own Orders owns its read-only domain projection, repository contract, query/status filtering, controller state and list component.
- The only data operation in this slice is GET on `public.admin_get_orders()` through the shared AuthenticatedSupabaseRestGateway. Backend function body explicitly checks `private.can_manage_orders()`.
- The adapter does not query orders directly, write status/refund/delete/note/courier data or call supplier fulfillment operations.
- Supplier order forwarding/fulfillment remains Supplier Business-owned and is not duplicated in Own Orders.
- The function does not return source/order_source; no channel attribution is derived. Customer total_amount is a display-only order total and is not interpreted as payment collection or revenue.
- No cross-feature private imports, token access or independent Supabase client introduced. AdminApplication injects the existing shared Auth client.
- UI component is not routed; server-side identity/authorization defects and runtime role verification remain unresolved. Full status/refund/delete/transition actions are excluded.

**Tests:** added repository/controller test source. Five standalone kotlinc smoke assertions passed against equivalent Own Orders domain/controller logic, covering load, search, status filtering and 403 denial; repository JUnit, Android, UI, adapter and authenticated RPC tests are NOT RUN. No backend/database change. Independence remains NOT VERIFIED / NOT ACCEPTED.

## 39. OWN-005 read-only detail interaction boundary — 2026-12-29

OwnOrdersView now owns a click-to-open detail dialog over its existing OwnOrder projection. The dialog has no write path and consumes no additional repository or backend contract. It displays customer/order summary fields only and labels total amount as order total, not cash received; payment method is not treated as payment verification. No supplier fulfillment, refunds, deletion, status changes or channel attribution are introduced. Status-history and item JSON remain excluded until their exact shapes are verified. UI remains unrouted; independence/runtime tests and Android build remain NOT VERIFIED / NOT RUN. No backend/database change.


## 10. OWN-005 read-only detail boundary — 2026-12-29

Own Orders remains the canonical owner of its list and read-only detail projection. Its adapter calls only the shared authenticated REST gateway and the verified `admin_get_orders` RPC using GET/Range pagination. The detail projection owns item display fields (title, quantity, size, colour) and status/time history; it excludes supplier identifiers, purchase costs and actor identity. No supplier fulfillment write, payment/collection ledger, refund, delete, status mutation or other feature-owned data writer is introduced. No route is exposed while backend authorization defects remain unresolved. Independence is documented but NOT VERIFIED: JUnit, Android build, runtime, RLS and failure-isolation tests have not run.


## 40. CORE-001 Supabase HTTP transport redirect boundary — 2026-12-29

The shared Auth adapter remains the sole owner of Supabase HTTP/session transport. `UrlConnectionSupabaseTransport` now disables automatic redirect following before adding Authorization and apikey headers. Feature adapters still consume only `AuthenticatedSupabaseRestGateway`; no feature receives raw tokens or owns a second client. Redirect responses are surfaced as 3xx failures rather than automatically followed.

An injectable connection factory and test source were added to verify the redirect flag and request headers. The test was not executed because Gradle/wrapper and Android SDK are unavailable. This is source-level boundary hardening only; no network/RLS/backend/runtime isolation test was run. CORE-001 independence remains NOT VERIFIED. No backend/database change.

## 41. CORE-001 authenticated REST security-header ownership — 2026-12-29

Feature adapters can no longer override the Auth transport's Authorization, apikey, Host, Proxy-Authorization or Cookie headers. The shared Auth client rejects those names case-insensitively before transport access. Range, Prefer and other non-reserved feature headers remain available. This maintains a single owner for session credentials, project key and request host; no feature receives raw tokens.

A focused test source covers reserved-header rejection and confirms the fake transport receives no request. Test was NOT RUN because Gradle/wrapper and Android SDK are unavailable. This remains source-level hardening only; runtime/import/RLS isolation is NOT VERIFIED. No backend/database change.

**Toolchain evidence:** repository JUnit was attempted via `gradle :app:testDebugUnitTest` but could not start (exit 127, Gradle executable missing); wrapper and Android SDK are absent. A temporary Kotlin/JDK probe passed 4 assertions for the fake connection redirect/header primitive only. No repository build, runtime or RLS isolation verification is claimed.

## 42. CORE-001 role/action permission boundary regression coverage — 2026-12-29

The shared client permission policy remains the only client owner of role/action evaluation. New test-source cases exercise the complete current role/action matrix and fail-closed states for missing/blocked/inactive/unknown principals. Supplier-accounting and reseller actions remain denied because no mobile authorization contract is approved. Standalone Kotlin/JDK policy smoke harness passed 80 assertions. Repository JUnit, Android build, runtime navigation, live RPC/RLS positive/negative and cross-feature failure-isolation tests remain NOT RUN. Client policy tests do not substitute for server authorization; live `private.is_admin()` blocked-Admin enforcement remains unresolved. CORE-001 independence is NOT VERIFIED.

## 43. CORE-001 Supabase configuration origin boundary — 2026-12-29

The shared Auth composition root is the only owner of Supabase project configuration. Its config now rejects non-HTTPS URLs, missing hosts, embedded user-info, non-root paths, query strings, fragments and surrounding whitespace. Feature adapters cannot select or override the base origin; they continue to use the shared authenticated gateway. A standalone Kotlin/JDK smoke harness passed 7 origin validation assertions. Repository JUnit, Android build, runtime and live network/RLS tests remain NOT RUN. No backend/database change.

## 44. Business workspace exposure boundary restored — 2026-12-29

The premature `BusinessShell` / `BusinessSession` route integration was removed. `MainActivity` again remains on the sign-in-only flow after identity resolution; `AdminApplication` composes Auth and repository adapters but does not create or expose a business session. The three shell source files and the routing-only `BusinessPageTest` were deleted. OWN-002/003/004/005 components remain feature-owned and unrouted. This restores the documented security boundary while live `private.is_admin()` blocked-account enforcement remains unresolved. Client role filtering is not server authorization. No backend/database change. Cleanup build/JUnit/UI verification remains NOT RUN; independence remains NOT VERIFIED / NOT ACCEPTED.

## OWN-005 order-total parsing integrity — 2026-12-29

The Own Orders adapter remains the canonical owner of its read-only order projection and shared authenticated gateway call. Its amount parser now fails closed for missing/null/malformed `total_amount` instead of substituting zero, preventing corrupted response data from appearing as a valid zero-value order. A repository regression test source covers malformed numeric text. No new data writer, backend call, cross-feature dependency, payment-collection inference or revenue recognition was introduced. UI remains unrouted. Test source is NOT RUN; Android/Gradle, RLS and runtime independence remain NOT VERIFIED. Target commits: `9d14eb9e283ce33c93bddc1a4c70bc856b2d1cdd`, `d7f8a7a3cec2f0b4455206124a22b15f9c8c6dbb`.

## OWN-005 order response integrity and pagination boundary — 2026-12-29

Own Orders remains the canonical owner of its read-only order projection and the only feature using its adapter. The adapter rejects rows without a stable order ID and rejects missing/null/malformed customer order totals rather than silently dropping a row or defaulting a financial snapshot to zero. Test source covers the malformed cases and verifies pagination across a full 500-row page into the next page with exact Range boundaries. No extra RPC, writer, token access, cross-feature import or payment/revenue inference was introduced. JUnit, Android compile, runtime, RLS and feature-failure isolation remain NOT RUN / NOT VERIFIED. No backend/database change. Target commits: `55f107c888560bb2c67f0ea7023fc4de67265683`, `c3a3581c4c62f1607b7a30b4f61967c0e01177b8`.


## 14. OWN-005 duplicate pagination boundary — 2026-12-29

`SupabaseOwnOrderRepository` remains the sole Target owner of the read-only Own Orders projection. Its pagination loop now rejects a repeated stable order ID before appending a second row, so duplicate/overlapping RPC pages cannot inflate the order collection. A repository regression test source covers a duplicate on page two after a full 500-row page.

No new data writer, RPC, token access, cross-feature import or sector dependency was added. The test source is NOT RUN; runtime failure isolation, Android compilation, live RPC and RLS tests remain NOT VERIFIED. No backend/database change. The UI remains unrouted pending server-side authorization remediation.


## CORE-001 token lifetime validation boundary — 2026-12-29

The shared Auth adapter remains the sole owner of token parsing and persistence. It now validates expiry before handing tokens to the token store: a positive expires_in is required when no absolute expiry is supplied; expires_at must be in the future; relative expiry uses checked addition. Invalid lifetime responses fail before persistence. A fake-transport regression test source covers missing, zero and past expiry cases.

No feature token access, duplicate Auth client, backend call or business-data writer was added. JUnit/Gradle/Android compile, runtime refresh and RLS tests remain NOT RUN / NOT VERIFIED. No backend/database change. CORE-001 independence remains NOT VERIFIED.


## CORE-001 token parsing ownership — 2026-12-29

The shared Auth feature remains the sole owner of Supabase token parsing and session persistence. `SupabaseAuthClient.parseTokens` now rejects blank access/refresh token values before calling the encrypted token store. Feature adapters still receive only the authenticated gateway and cannot inspect or persist raw tokens. Regression test source covers empty access and whitespace-only refresh tokens.

No new token owner, client, data writer, feature dependency or backend operation was introduced. Source and test were reread after sequential writes. JUnit/Gradle/Android, runtime refresh, live Auth/RLS and failure-isolation tests remain NOT RUN; CORE-001 independence remains NOT VERIFIED / NOT ACCEPTED. No backend/database/production change.


## CORE-001 token expiry integer validation — 2026-12-29

The shared Supabase Auth token parser now accepts `expires_at` and `expires_in` only as non-negative integral JSON numbers representable by a signed 64-bit integer. Fractional, quoted-string, missing, zero-lifetime, expired and out-of-range values fail closed before token persistence. Added regression test-source cases for fractional, string and overflow expiry values. This tightens response parsing only; it does not change the Supabase backend or live authorization.

Target commits: implementation 0dc8c82995e43fd77357857d5692300649d19290; tests e99e9799c50c89a6c30a8b11469ff7d10a2a3be0. Both files were fetched before their sequential writes and reread with exact content equality. Repository JUnit/Gradle/Android compile and runtime tests remain NOT RUN; no supported Android toolchain is available in this execution environment. No backend/database/production change and no APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. The live blocked-Admin server predicate issue remains unresolved; business workspaces remain closed.

## SUPABASE-001 shared backend ownership and transition boundary — 2026-12-29

**Canonical backend:** Owner-confirmed project `bxffcrmelmrtircrmipp` is the single shared Supabase target for Admin, User App and Website. This does not grant unrestricted cross-app access. Each capability retains one data owner and server-enforced RLS/API permissions.

**Observed integration boundaries:** Old Admin `core/data/.../SupabaseClient.kt`, User App `core/core-network/.../Supabase.kt` and Website `src/services/supabase.ts` still target `xayxwilczioscmldqxxj`. Target Admin uses environment/Gradle-property configuration and has no committed project URL/key. No source repo was modified.

**New project evidence:** No application tables in `public/private`, no migrations or Edge Functions. The former project's schema is unavailable through the current Supabase connection (project detail access denied). No complete baseline schema dump was found in the inspected old Admin migration/SQL directories. Consequently canonical table ownership, RLS policies, RPC contracts and cross-app compatibility cannot yet be proven on the new project.

**Boundary result:** NOT VERIFIED. No table creation or migration replay was performed. Next required evidence is former-project read-only access or a schema-only export; then map all three app callers, identify canonical writers, design baseline schema/RLS and stage migrations before cutover.

## Fresh backend rebuild authorization — 2026-12-29

Owner clarified that the former Supabase project was intentionally deleted. Do not request former-project access or its export again. Rebuild the backend from verified source evidence in the read-only Admin App, User App, Website, Target contracts and approved business rules. The owner confirmed `bxffcrmelmrtircrmipp` as the final shared backend and explicitly instructed that its required tables and backend components be recreated.

The new project was verified empty of application tables and migration history before setup. First applied backend hardening migration: `20261229030401_harden_rls_event_trigger_function_acl`. Verification confirmed the existing `ensure_rls` event trigger remains enabled; `anon` and `authenticated` cannot execute `public.rls_auto_enable()`; Security Advisor security findings returned none after the change. This is the only backend change so far. No application tables, business RPCs, Edge Functions, storage buckets, Auth users, customer records or financial data have yet been recreated.

**Rebuild rule:** reconstruct a clean baseline schema and then add reviewed, ordered migrations for each capability. Do not replay legacy incremental migrations blindly: several depend on pre-existing tables/functions and some early supplier COD calculations were later superseded by the approved delivered-order-item markup/receivable policy. Preserve useful source behavior, but implement the latest approved business rules and enforce RLS/permissions server-side. Keep app cutover pending until the shared schema, RPCs, storage, Edge Functions and all three app callers are mapped and tested.

## Fresh Supabase backend ownership and access checkpoint — 2026-12-29

The new shared backend now contains 42 public tables; a live catalog query confirmed RLS enabled on all 42. Canonical catalogue storage is `public.products` for User App/Website compatibility. Own and supplier records are distinguished by the row's supplier ownership marker (`supplier_id='own'` vs a real supplier ID); guarded admin RPCs return scoped projections. Public product SELECT grants exclude purchase cost and supplier-internal columns. SECURITY DEFINER product views were removed; public RPC wrappers are SECURITY INVOKER and call private helpers that perform explicit role checks.

Own inventory purchases/adjustments, supplier earned-profit/remittance/allocation/prepaid-delivery-expense, own customer collections/refunds, and reseller order-time price/margin/customer-collection/potential-payable/payout records are separate tables. Supplier COD is not stored as MM BAZAAR cash. Supplier commission amount is not auto-derived; only a Delivered order item with a configured supplier agreement can be manually confirmed with explicit basis/amount. Remittance is actual Cash Received and must be allocated against confirmed earned profit; unallocated cash remains traceable. Reseller payable records default unconfirmed and no payout timing/formula is automated.

Security Advisor security checks returned no findings. All public tables have RLS; admin mutation implementations moved to the private schema with public SECURITY INVOKER wrappers; anonymous execute denied. Product image storage is public-read; chat attachments are private with authenticated owner/staff policies. This is schema/grant evidence, not runtime proof: no real Auth users exist, no authenticated end-to-end RLS test has run, and the deployed image function has not been invoked.

**Remaining independence/integration gaps:** product CRUD RPCs and target app adapters; checkout/order/review/search/category RPCs and three-app cutover; supplier credential isolation/ResellHat sync; full reseller operations.

## CORE-001 live Auth/RLS boundary recheck — 2026-12-29

**Canonical owner:** Core Authentication / Authorization.

- `private.current_admin_role()` is the canonical server-side role resolver and checks `users.is_blocked` before returning an Admin or staff role. `private.is_admin()` and the product/order/user action predicates delegate to this resolver. This supersedes the older audit note that `private.is_admin()` omitted the blocked-user check.
- Target Auth's user-profile read is supported by the `users_select_self_or_staff` SELECT policy for the authenticated user's own row.
- Target Auth's staff-profile read is not supported for ordinary staff: `public.staff` currently has only `staff_admin_all` using `private.can_manage_staff()` and no self-read policy. Do not widen this policy in the client or add a live RLS policy without owner approval.
- Admin-only workspace exposure may proceed only after the current authenticated Admin identity has been resolved; each feature RPC remains independently protected by server-side predicates. Staff, Supplier accounting and Reseller routes remain closed until their access contracts are verified.

**Evidence:** live function definitions and `pg_policies` inspection. No backend change and no authenticated positive/negative runtime test. CORE-001 independence remains NOT VERIFIED / NOT ACCEPTED.


## CORE-002 Own Business workspace routing and feature ownership — 2026-12-29

`OwnBusinessWorkspaceActivity` is the app-shell integration owner for top-level Own Business navigation only. It does not own product, inventory, purchase or order domain rules/data. The existing canonical owners remain:
- Own Products: `OwnProductCatalogController` / `OwnProductRepository` and `OwnProductCatalogView`.
- Own Inventory: `OwnInventoryController` / `OwnInventoryRepository` and `OwnInventoryView`.
- Own Purchases: `OwnPurchaseController` / `OwnPurchaseRepository` and `OwnPurchaseView`.
- Own Orders: `OwnOrdersController` / `OwnOrderRepository` and `OwnOrdersView` (read-only current slice).

The workspace uses only public feature presentation/repository contracts and `AdminAccessPolicy`; no cross-feature direct data writes or duplicate ledger were introduced. Purchase stock mutation remains in the purchase RPC; adjustment remains in the inventory RPC; product catalogue does not write stock/cost. Image preprocessing is delegated to the existing feature-owned image reader. Workspace route is non-exported and rechecks authenticated Admin identity and feature actions. Supplier and Reseller are not reachable from this route. Runtime/import/failure-isolation tests remain NOT RUN; independence is source-mapped only and NOT VERIFIED.


## Continuation verification correction — 2026-12-29

A fresh Target `main` inspection corrected the earlier toolchain note: the repository DOES contain `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` and `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.11.1). The execution container has Java 21 but no installed Gradle executable and no Android SDK / ANDROID_HOME / ANDROID_SDK_ROOT. Therefore the wrapper is available in the repository, but Gradle sync/compile, lint and Android/JUnit tasks remain NOT RUN; no APK was built. Earlier statements that the repository had no wrapper are stale and superseded by this check.

Read-only live Supabase recheck of owner-approved project `bxffcrmelmrtircrmipp`: project `ACTIVE_HEALTHY`, PostgreSQL 17.12; 19 applied migration records; 42 public tables with RLS enabled; Edge Function `admin-image-upload` ACTIVE with JWT verification; current Supabase issue checks returned no findings (security/performance/health checks complete). No Auth users or business rows were created and no backend mutation was performed. The current public/private function inventory contains product READ and inventory purchase/adjustment operations but no product create/update/delete RPCs. Own Product create/edit/active-state controls must not be treated as backend-integrated until the mutation contract is implemented and tested. Supplier/Reseller policy-dependent operations remain governed by the approved open decisions.


## 15. OWN-002 catalogue write ownership and RPC boundary — 2026-12-29

Own Products is the sole owner of product catalogue metadata: title, selling/previous price, brand, description, category, image URL and active state. It reads through public.admin_get_own_products and writes through public.admin_save_own_product / public.admin_set_own_product_active. The private implementations require private.can_manage_products() and filter updates to supplier_id='own'. The create/update RPC accepts no stock or purchase-cost parameters; creation initializes both at zero. Inventory remains the canonical stock-adjustment owner and Purchases remains the purchase-cost/weighted-average owner. No direct REST table writer or cross-feature write was added. Public wrappers are SECURITY INVOKER; private helpers are SECURITY DEFINER and executable only by authenticated (not anon/public). Authenticated role-specific runtime and failure-isolation tests remain NOT RUN, so this boundary is designed and catalog/ACL-verified but not runtime-verified.


## 16. OWN-003 inventory read boundary alignment — 2026-12-29

Own Inventory reads its own-product projection via the guarded admin_get_own_products RPC instead of the removed own_products view. It consumes stock and purchase_price only for the inventory projection; stock writes remain exclusively through admin_adjust_own_product_stock. Own Products remains the catalogue metadata writer and Purchases remains the weighted-average cost writer. No duplicate data owner or direct table write was added. Contract test source updated; runtime/JUnit verification NOT RUN.


## 17. OWN-007 Finance expense write attribution and test boundary — 2026-12-29

Own Finance remains the sole owner of expense list/add and its repository adapter. Expense POST now serializes the resolved authenticated actor ID directly into both `by` and `created_by`; the repository rejects missing identity before network access. No synthetic actor identity or cross-feature writer exists. Finance repository tests cover authenticated payload attribution, missing identity, invalid amounts, invalid page bounds and RLS denial. Controller tests cover validation, search, duplicate-post avoidance after refresh failure, and 50+1 pagination termination. Test sources were repaired and re-read, but JUnit/build/runtime verification is NOT RUN. No backend/schema/data mutation. The Admin/Manager client gate and live `can_manage_finance()` RLS boundary remain unchanged; authenticated positive/negative runtime access tests remain outstanding.


## 18. SUP-001 supplier profile and sector route boundary — 2026-12-29

Supplier Business has a dedicated `SupplierManagementActivity` and is entered through `BusinessSectorActivity`. Own Business no longer links directly to Supplier Management; its sector-switch action returns to the global selector. Supplier profile reads/writes use `SupabaseSupplierRepository` through the shared authenticated REST gateway and the existing `suppliers` RLS policy (which delegates to `private.can_manage_products()`). The explicit profile projection omits credential/secret fields. No API credential, automation or accounting writer exists in this client capability. Server-side supplier secret management and supplier API execution remain blocked pending an approved backend contract. No runtime, RLS access-matrix or failure-isolation verification was run.


## FINAL OWNER REQUIREMENT — STRICT CODE/DATA/FUNCTION ISOLATION (2026-12-29)

This requirement supersedes earlier audit wording that accepted bounded ownership or controlled dependencies as sufficient. The target is complete separation of the three business implementations.

| Boundary | Own Business | Supplier Business | Reseller Business | Acceptance evidence |
|---|---|---|---|---|
| Code root | Own-only feature root | Supplier-only feature root | Reseller-only feature root | Dependency/import graph; no cross-business calls |
| UI/state/navigation | Own-only | Supplier-only | Reseller-only | Independent routes, state and actions |
| Domain/functions | Own-only rules and functions | Supplier-only rules and functions | Reseller-only rules and functions | Function ownership map; no shared business service |
| Data | own_business namespace | supplier_business namespace | reseller_business namespace | Schema/table inventory and data ownership |
| Database functions | Own RPCs/triggers | Supplier RPCs/triggers | Reseller RPCs/triggers | Function/RPC inventory and grants |
| Authorization | Own scoped RLS/grants | Supplier scoped RLS/grants | Reseller scoped RLS/grants | Positive/negative access matrix |
| Finance | Own ledgers | Supplier ledgers | Reseller ledgers | Ledger source and reconciliation evidence |
| Failure isolation | Own core workflows independent | Supplier core workflows independent | Reseller core workflows independent | Dependency outage/failure containment evidence |

A common table with only a sector discriminator is not sufficient. A common repository, pricing service, order lifecycle, finance service or RPC handling multiple sectors is not sufficient. Shared authentication/session, neutral UI primitives and non-business infrastructure are allowed only when they contain no sector-specific logic or mutable business data.

Cross-model integration must be explicit, versioned, scoped, idempotent and auditable. The receiving model owns its own persisted record and workflow. Direct cross-schema table access and hidden business-function calls are prohibited.

Current status: requirement approved; implementation evidence is not established by this documentation update. Existing source paths must be preserved and incrementally aligned. Approved Supabase project remains bxffcrmelmrtircrmipp.


## Evidence update — Reseller policy settings slice (2026-12-29)

| Isolation area | Evidence now present | Remaining gap |
|---|---|---|
| Code | Dedicated `feature/resellerbusiness/policy` domain/data/presentation packages and `ResellerBusinessActivity`; no Own/Supplier repository injected into this workspace | Full Reseller features and complete dependency graph still pending |
| Data | `reseller_business.policy_settings` created; RLS enabled; direct client privileges revoked | Other Reseller business entities/ledgers still need independent tables; legacy public reseller tables remain untouched |
| Functions | Dedicated private Reseller policy functions and public RPC wrappers | Remaining catalogue/order/finance/fulfilment functions not yet implemented |
| Permissions | Private settings write function checks `private.is_admin()`; direct table access revoked | Full positive/negative access matrix pending |
| Failure isolation | Settings repository and workspace are Reseller-specific | End-to-end failure isolation cannot yet be claimed |

The migration applied successfully and the schema/table/functions were confirmed present. This proves only the settings slice. The three-model architecture and complete Reseller model are not yet fully implemented or verified.

## Evidence update — Reseller policy settings slice (2026-12-29)

| Isolation area | Evidence now present | Remaining gap |
|---|---|---|
| Code | Dedicated `feature/resellerbusiness/policy` domain/data/presentation packages and `ResellerBusinessActivity`; no Own/Supplier repository injected into this workspace | Full Reseller features and complete dependency graph still pending |
| Data | `reseller_business.policy_settings` created; RLS enabled; direct client privileges revoked | Other Reseller business entities/ledgers still need independent tables; legacy public reseller tables remain untouched |
| Functions | Dedicated private Reseller policy functions and public RPC wrappers | Remaining catalogue/order/finance/fulfilment functions not yet implemented |
| Permissions | Private settings write function checks `private.is_admin()`; direct table access revoked | Full positive/negative access matrix pending |
| Failure isolation | Settings repository and workspace are Reseller-specific | End-to-end failure isolation cannot yet be claimed |

The migration applied successfully and the schema/table/functions were confirmed present. This proves only the settings slice. The three-model architecture and complete Reseller model are not yet fully implemented or verified.


## Reseller catalogue evidence update — 2026-12-29
- Reseller catalogue persistence is isolated in `reseller_business.catalogue_products`, with direct client table access revoked and guarded Admin RPCs.
- Android catalogue code depends only on Reseller catalogue classes and neutral authenticated transport. It does not import Own Business or Supplier Business repositories/domain types.
- Source provenance is explicit and snapshot-based; automated source-feed adapters are not yet implemented. This evidence covers only the catalogue/policy slice and does not establish full three-sector independence or completion of Reseller operations.


## Own Business code/data boundary evidence — 2026-12-29

| Capability | Android owner | Backend ownership/guard | Current limitation |
|---|---|---|---|
| Products | `feature/ownbusiness/products` | Pending canonical `own_business.products` with guarded CRUD RPCs; `public.products` is a neutral storefront mirror | Migration `20261229159000` not applied; existing legacy rows preserved |
| Inventory | `feature/ownbusiness/inventory` | Pending canonical `own_business.inventory_purchases` / `inventory_adjustments` and Own product snapshot RPCs | Migration `20261229159100` not applied; legacy tables preserved |
| Purchases | `feature/ownbusiness/purchases` | Strict Own product purchase RPC helper in pending migration | Existing product purchase RPC is replaced only after migration application |
| Finance expenses | `feature/ownbusiness/finance` | Pending `own_business.expenses` plus Finance-guarded RPCs | Migration `20261229150000` not applied; legacy shared expenses untouched |
| Customer collections | `feature/ownbusiness/finance` | Pending Finance-guarded all-Own-order projection | Mixed/unclassified orders excluded; migration `20261229152000` not applied |
| Orders | `feature/ownbusiness/orders` | Pending read-only order projection requiring every item product ID to map to explicit Own product | Mixed baskets excluded; lifecycle writes absent; migration `20261229153000` not applied |

This evidence covers source-level Own slices only. It does not establish full three-sector independence, live migration state, or production readiness. No migration in this Own batch was applied to live Supabase. No tests/builds were run under the current owner directive; source is NOT VERIFIED.

| Purchases | `feature/ownbusiness/purchases` | Pending canonical Own purchase ledger and paginated history RPC | Migrations `20261229159100` and `20261229155000` not applied |
| Customers | `feature/ownbusiness/customers` | Pending Order Manager-guarded contact projection over canonical Own orders | Derived read model only; migration `20261229154000` not applied |
| Own collection write | `feature/ownbusiness/finance` | Finance-guarded append-only RPC validates complete all-Own product attribution and authenticated actor; follow-up request ledger binds UUID to actor and exact payload for atomic idempotent retry | Migrations `20261229156000` and `20261229159900` not applied; Android retains retry key in-process only; no runtime/permission test evidence |
| Own purchase history | `feature/ownbusiness/purchases` | Pending Product Manager-guarded paginated Own-only purchase history RPC | Migration `20261229155000` not applied |
| Own inventory movements | `feature/ownbusiness/inventory` | Pending Product Manager-guarded paginated purchase/adjustment RPC, strict Own product joins | Migration `20261229157000` not applied |


## Remaining Own Business canonical data isolation work — 2026-12-29

- Canonical Own product and inventory table/RPC migration sources now exist for `own_business.products`, `own_business.inventory_purchases` and `own_business.inventory_adjustments`; Admin source uses those tables after migration application. `public.products` remains a neutral storefront projection for current clients.
- Canonical `own_business.orders` / `order_items` source and Admin read-model migration are now committed, with idempotent import of complete all-Own legacy orders. Migration `20261229159300` is not live-applied.
- User App/Website checkout intake is still absent from the final Supabase project; order lifecycle writes and mixed-basket split remain blocked on approved business rules. Preserve legacy public tables.
| Delivery expenses | `feature/ownbusiness/finance` | Pending canonical `own_business.delivery_expenses` with Finance-guarded append-only recording and paginated read | Migration `20261229159400` not applied; actual cost only, no courier booking/rate policy |


### OWN-007 receipt idempotency source boundary — 2026-12-29

The Own Finance repository sends a UUID request ID only to the Own customer-collection RPC. The idempotency request table and receipt writer are owned by `own_business`; direct client table access is revoked. The function binds the key to `auth.uid()` and the complete normalized receipt payload, then atomically stores the append-only Own collection and result ID. No Supplier/Reseller business code or table is called. This is source/migration design evidence only: migration `20261229159900` is not live-applied and no authenticated integration or failure-isolation test has run. Do not mark the Own finance independence boundary VERIFIED.


## 6. Project-wide feature independence — mandatory audit extension (2026-12-29)

Apply the checklist in Section 3 to every meaningful feature and sub-feature across Own Business, Supplier Business, Reseller Business and neutral administration. Scope includes every dashboard, screen, tab, action, workflow, report, setting, profile/notification capability, search/filter, import/export and background operation.

For each capability, record canonical owner, owned state/lifecycle, UI/controller/domain/data contract, permission boundary, explicit dependencies, forbidden private access, change isolation and failure containment. A feature must not reach into another feature's private implementation or mutable state. Shared infrastructure is permitted only when genuinely neutral. Necessary interaction must use narrow documented contracts; sector crossings additionally require versioned authorized integration boundaries. Separate files or folders do not prove independence.

Acceptance states: PASS only with evidence for dependency direction, data/state ownership, authorization and change/failure isolation; FAIL for hidden/circular/private coupling; NOT VERIFIED when evidence is absent. Do not infer PASS from code organization alone.


## 7. Live implementation audit — confirmed findings (2026-12-29)

Audit basis: GitHub main source tree at commit 80d516fca5ce717014142454de18da2f821e954c and live Supabase project bxffcrmelmrtircrmipp inspected read-only. This is a partial static/database audit, not a full runtime or feature-by-feature acceptance pass.

### 7.1 Confirmed PASS / controlled boundaries
- Android feature data adapters use the neutral authenticated REST gateway in core/auth/AuthenticatedSupabaseRestGateway.kt. Central session-token ownership is an allowed neutral infrastructure dependency.
- ResellerSourceCatalogueSync.kt imports no Own/Supplier repositories or domain models. It reads guarded source RPC projections and writes a Reseller-owned snapshot through a Reseller RPC. This is an explicit integration adapter pattern.
- Live database contains reseller_business tables with RLS enabled. Observed tables include catalogue_products, resellers, reseller_catalogue_access, orders, order_items, order_status_history, customer_collection_events, policy_settings, reseller_status_history and wishlist_items. Their intra-schema foreign keys remain within reseller_business, except expected references to auth.users.
- All listed public and reseller_business business tables have RLS enabled. RLS presence alone does not prove correct policy isolation.

### 7.2 Confirmed FAIL / architecture gaps
- Live schema inventory contains no own_business schema and no supplier_business schema. Own and Supplier business objects remain in public, including shared public.products, public.orders, public.categories, public.suppliers, public.expenses, supplier accounting tables and public.own_* / public.supplier_* tables. This does not meet the required three independent database namespaces.
- Live foreign keys confirm legacy business coupling: public.own_customer_collections and public.own_refunds reference shared public.orders; public.own_inventory_adjustments and public.own_inventory_purchases reference shared public.products; Supplier fulfilment and accounting tables reference public.orders and public.suppliers; legacy Reseller public tables also reference shared public.orders and public.products.
- Own product repository reads public.categories directly (SupabaseOwnProductRepository.kt, CATEGORY_PATH=/rest/v1/categories), while Own and Supplier catalogue repositories use public RPCs and public legacy data structures. Separate Kotlin package names do not establish backend isolation.
- SupabaseGlobalOverviewRepository directly injects concrete Own and Supplier repositories (OwnInventoryRepository, OwnProductDirectory, SupplierRepository, SupabaseSupplierCatalogRepository, SupplierOrderRepository). This is cross-feature implementation coupling. Replace it with a narrow neutral read-only aggregation contract or backend-owned aggregate contract; the overview must not own or mutate sector data.
- Feature screens/workspaces compose multiple controllers/views in top-level Activity classes. This may be valid shell composition, but lifecycle/state isolation and independent failure containment remain NOT VERIFIED until demonstrated by tests.
- Comprehensive independence for every feature/sub-feature, permissions and failure-isolation tests is not yet established. These remain NOT VERIFIED.

### 7.3 Live database summary
- Schemas observed: public (42 tables, 1 view; all 42 tables have RLS), reseller_business (10 tables; all 10 have RLS), private (1 table; RLS), plus platform schemas. No Own/Supplier business schemas were present.
- Live migration history includes Reseller isolation slices and older public-schema business migrations. Repository contains later migration files absent from live migration history; repository migration files must not be assumed applied.
- Public RLS policies use shared admin predicates such as private.can_manage_products(), private.can_manage_orders() and private.can_manage_finance() for mixed business objects. Their existence is not evidence of per-sector data isolation.

### 7.4 Required remediation sequence — no destructive cutover without explicit owner approval
1. Produce a complete capability inventory and dependency graph for every app feature/sub-feature, including call sites, repositories, RPCs, tables, views, triggers, storage buckets and permission checks.
2. Introduce additive, independently owned Own and Supplier schemas and their complete table/function/RLS/grant contracts, preserving existing public data. Keep reseller_business as its own namespace.
3. Backfill with deterministic IDs and reconciliation checks; prove row counts, checksums, financial totals and referential integrity before any read/write cutover.
4. Replace shared public table writers with sector-owned repositories and RPCs; route cross-sector source publication only through versioned snapshot contracts.
5. Refactor cross-feature concrete dependencies (starting with Global Overview) to narrow read-only contracts and isolate feature lifecycle/failure handling.
6. Add automated architecture tests for forbidden imports, forbidden schema/table access, cross-sector writes, RLS/RPC authorization, dependency cycles and failure containment.
7. Cut over only after parity and security evidence; retain rollback path. Do not drop/rename legacy tables or delete data without explicit approval.

### 7.5 Current overall status
NOT INDEPENDENT / REMEDIATION REQUIRED. Reseller schema and source-snapshot adapter provide partial isolation evidence, but live Own/Supplier database namespaces and some app-level feature boundaries do not satisfy complete independence. No claim of whole-app independence is permitted until remediation and acceptance evidence are complete.


### 7.6 App remediation progress — 2026-12-29
- Global Overview direct Own/Supplier repository injection was removed; the screen is now a navigation-only Admin hub and its aggregation repository/domain contract were deleted.
- Activity stock alerts no longer inject Own inventory/product or Supplier catalogue/profile repositories. They consume a neutral OperationalAlertSnapshotProviderV1 contract through a dedicated read-only adapter using existing guarded projections.
- These changes remove two confirmed direct feature-to-feature repository couplings. The adapter is an explicit Admin integration boundary, not evidence of full sector database isolation.
- No live schema or production records changed. Build/tests remain paused, so code is NOT VERIFIED.
- Remaining: full import/call graph audit; other cross-feature edges; live own_business and supplier_business schemas; reconciliation and safe cutover; per-sector RLS/grants/RPCs; architecture and failure-isolation evidence.
