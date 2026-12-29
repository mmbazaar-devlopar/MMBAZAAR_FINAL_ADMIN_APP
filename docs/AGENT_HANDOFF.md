# AGENT HANDOFF — MM BAZAAR FINAL ADMIN APP

**New-chat continuation rule:** A new conversation is not a new project. Start from the latest checkpoint in this file, verify Target `main` latest commit and Git status, read the active module's open gates in `PROJECT_STATUS.md` and relevant tracker entries, then continue the recorded next task. Do not restart a whole-project audit or repeat completed work just because the chat changed. Read unrelated documentation/source only when the active task, a changed contract, a stale checkpoint or a real discrepancy requires it. The full mandatory-document reading rule below applies to first-time onboarding and relevant changed/decision-critical documents, not as a reason for repetitive audits.

## 1. Mandatory reading order

1. Root `MASTER_INSTRUCTION.md` (complete).
2. `PROJECT_GUIDE.md`.
3. `docs/BUSINESS_RULES.md`.
4. `docs/MASTER_ARCHITECTURE.md`.
5. `docs/FEATURE_MIGRATION_STRATEGY.md`.
6. `FEATURE_TRACKER.md`.
7. `PROJECT_STATUS.md`.
8. `docs/INDEPENDENCE_AUDIT.md`.

If any required document is unavailable, report it. Do not claim it was read.

## 2. Project identity and repository restrictions

- Target: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`
- Write branch: `main` only.
- Existing Functionality Reference Source: `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`, main, read-only.
- Integration references: `mmbazaar-devlopar/MM_BAZAAR_USER_APP` and `mmbazaar-devlopar/MM_BAZAAR_WEBSITE`, main, read-only.
- Never create/use another branch or PR.
- Fetch latest file content/SHA before every write; explicitly target main; reread and verify.
- No APK build unless explicitly requested. Do not add GitHub Actions workflows.

## 3. Final product: three sectors

One Android Admin App:
1. **MM BAZAAR** — Own Business.
2. **MM BAZAAR (Supplier)** — Supplier Business.
3. **MM BAZAAR (Reseller)** — Reseller Business.

Each sector owns its workflows, permissions, records, calculations, ledgers and reports. Shared neutral platform infrastructure is allowed; sector business ownership must not merge.

## 4. Source and target rules

Old Admin App = Existing Functionality Reference Source. Target repository architecture and approved feature plan = Final Target Structure and Required Scope. Old source is not the complete feature specification.

For every logical capability classify:
- `EXISTING_AND_WORKING`: reuse proven UI/components/logic and avoid unnecessary rewrite.
- `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`: preserve safe parts, correct root cause, complete gaps and regression-test.
- `MISSING_FROM_SOURCE`: build because Target requires it; never omit due to source absence.
- `DUPLICATE_OR_RETIREMENT_REVIEW`: investigate; retirement requires evidence and explicit owner approval.

Workflow: `AUDIT → CLASSIFY → MAP → REUSE/CORRECT/DEVELOP → MIGRATE → TEST → REGRESSION TEST → ACCEPT`.

Every capability record includes source location/behavior/reusable code/defects/gaps/backend dependencies/permissions/financial ownership/target owner and path/independence/test cases/evidence/migration state.

## 5. Confirmed business rules to preserve

- Supplier COD is never MM BAZAAR Cash Received or Revenue.
- Delivered supplier commission becomes Earned Profit only when agreed/configured commission is confirmed due.
- Unpaid earned amount remains Supplier Receivable.
- Actual remittance is Cash Received and reduces the reconciled Receivable; it does not create profit again.
- Keep supplier delivery expense separate.
- Reseller cannot change MM BAZAAR fixed base price; preserve order-time base-price and margin snapshots.
- MM BAZAAR collects reseller customer payment. Keep customer collection, MM BAZAAR base-price entitlement and reseller margin/payable separate.
- Reseller settlement timing/deductions, refund allocation, fulfillment/courier responsibilities and other open rules must not be guessed.

## 6. Current verified project checkpoint

- Target repository now contains an initial Android app scaffold; no business-feature migration or authentication integration is claimed.
- Dashboard source audit is recorded; implementation/runtime verification remains pending.
- Dashboard is not a project-wide gate. Orders proceeds when its own source, backend, policy and test dependencies are ready.
- Refund, adjustment, Own Business financial reconciliation, supplier remittance allocation and other insufficiently evidenced cases remain NOT VERIFIED/OPEN.
- The current strategy documentation update does not implement code or change backend/database state.

Treat older audit summaries as historical leads, not fresh proof. Re-fetch current source/backend evidence before implementation.

## 7. Next safe work

1. Verify current Target main SHA and read latest tracker/status/audit.
2. Continue complete source Admin App feature inventory, then User App/Website and backend contract audit.
3. Classify each capability A/B/C using evidence and map source-to-target ownership.
4. Stop repeating the completed Dashboard source audit; retain findings for its normal implementation.
5. The initial Android foundation scaffold now exists; verify/build it when the Android toolchain is available.
6. Continue source-level mapping of Admin authentication/session and shell, then verify backend Auth/RLS/API contracts before implementing secure sign-in. Orders and Dashboard remain independent delivery items.

## 8. Handoff report

Record exact files changed, branch, commit/SHA, checks actually run and results, checks not run and reasons, backend/database changes (or none), security/financial evidence, unresolved decisions, remaining work and next action. Update tracker, status and independence audit. Never claim background work or unrun tests.


## Persistent continuation instruction

The owner has authorized end-to-end development to proceed in safe, bounded steps. On “কাজ চালিয়ে যাও” / “continue”, do not ask what task to do next. Read `MASTER_INSTRUCTION.md`, `PROJECT_GUIDE.md`, `docs/CONTINUOUS_EXECUTION_PLAN.md`, this handoff, `PROJECT_STATUS.md` and `FEATURE_TRACKER.md`; verify latest Target `main` and prior evidence; then resume the earliest incomplete, unblocked tracker item. Implement and test authorized work rather than generating another plan. Update this handoff, tracker and status after each meaningful work unit. Ask the owner only for a genuine unresolved business decision or an action explicitly requiring approval. Dashboard does not gate Orders or unrelated work; only concrete capability-specific dependencies may block delivery.


## 9. Latest source audit handoff — 2026-12-29

Target main checkpoint before this documentation update: `d97fd825884361cb94f4b2c0e0864ad29dbf14a1`. Source Admin App main audited read-only: `61238507665b0f7abcc3828fe9992548359a946a`.

OWN-001 Dashboard is now classified `EXISTING_BUT_INCORRECT_OR_INCOMPLETE` based on source code/migration evidence. See Section 7 of `FEATURE_TRACKER.md` and Section 9 of `docs/INDEPENDENCE_AUDIT.md` for exact paths, blob SHAs and initial findings. Main findings: supplier COD/product-value label ambiguity; Executive Overview revenue/profit view mismatch; missing adjustment-table refresh; report timezone; supplier markup agreement verification; financial RPC/RLS/runtime and source-record reconciliation still pending.

No application code or backend was changed in that audit checkpoint. No build/tests/RPC/database verification was run. Dashboard remains audited but not implemented/verified; it does not block Orders. Next: build the new Android app foundation and continue feature-driven delivery. Do not repeat the Dashboard audit without new evidence or a concrete implementation question.


## 10. Owner direction — Dashboard gate removed

The owner explicitly removed the Dashboard-first sequencing rule. Do not block Orders on Dashboard acceptance and do not spend sessions repeating the Dashboard audit. Keep the findings in `FEATURE_TRACKER.md` and implement Dashboard as a normal feature when its own delivery slot is ready. Continue the new Admin App according to target architecture, three-sector boundaries, approved business rules, backend contracts, security and testing. Ask only for genuine unresolved business decisions or approval-bound actions.


## 11. Android foundation implementation handoff — 2026-12-29

Target `main` now contains an initial single-module Android project scaffold. See `docs/ANDROID_FOUNDATION.md` and CORE-000 in `FEATURE_TRACKER.md`.

Files added: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `.gitignore`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/java/com/mmbazaar/admin/MainActivity.kt`. The launcher screen is intentionally informational only. No login, permissions, sector access, business data or backend operations are simulated.

Source Admin build baseline was freshly checked read-only at commit `61238507665b0f7abcc3828fe9992548359a946a`: AGP 8.10.0, Kotlin 2.2.10, compileSdk 36, targetSdk 36, universal minSdk 24 / legacy minSdk 23, Java 17. Target uses minSdk 23 to preserve the lower historical source variant; this choice still needs device/build verification.

Verification limitation: environment has Java 21 but no Gradle executable and no Android SDK configured. No Gradle wrapper JAR/scripts were available in source/Target and none were invented. Build, lint, tests, install and runtime verification are NOT RUN. No APK was built and no backend/database was changed.

Next task: inspect source Admin authentication/session and shell workflows, then inspect current Supabase Auth/RLS/API contracts read-only. Implement only after the actual auth contract and authorization rules are verified. Continue other safe feature mapping if auth evidence is unavailable.


## 12. Authentication/session audit handoff — 2026-12-29

Partial read-only source/backend audit is recorded in Section 10 of `FEATURE_TRACKER.md`. Old Admin source inspected: AuthRepository, AuthViewModel, LoginActivity, SupabaseAuthRepository and custom SupabaseClient. Live Supabase inspection confirmed RLS enabled on `public.users` and `public.staff`; self/admin role policies and private helper predicates were inspected. Current helper predicates allow Admin/manager/order_manager for user/order management; product_manager requires separate feature-specific authorization. Security Advisor warnings include leaked-password protection disabled, anonymous-access-policy lint, guest-order SECURITY DEFINER RPCs executable by anon, authenticated-executable public SECURITY DEFINER RPCs, and pg_net in public. These are audit findings, not confirmed exploit claims. No live setting/schema/data was changed.

Do not copy the source auth flow blindly. Its repository queries broad `select=*` responses from users/staff; evaluate a minimal identity projection. Preserve guest checkout compatibility while reviewing anonymous access. Do not change live security settings without owner approval. Actual login, session refresh/revocation, biometric, RLS matrix and RPC authorization tests remain NOT RUN. CORE-001 is AUDITED (partial) / NOT VERIFIED.

**Next task:** complete auth-related source dependency and RPC contract review, then implement Target authentication/session and permission boundaries only against verified contracts. Keep the current static bootstrap screen from exposing any business workspace until auth is verified.


## 13. Auth contract follow-up — 2026-12-29

Expanded old Admin read-only inspection to the Application composition root, AuthRepository/provider, AuthViewModel, LoginActivity/manifest/dependencies, shared SupabaseClient, role model and shell MainActivity. The source performs server session/role verification before shell navigation; local biometric is an additional unlock gate only. It checks `users.is_blocked` and `staff.is_active`, but uses broad `select=*` queries that should be reduced to minimal identity fields in Target.

Live permission predicates clarified: product actions are Admin, manager and product_manager; order and user actions are Admin, manager and order_manager. Correction to earlier partial note: `private.can_manage_products()` exists and includes product_manager. Critical mismatch: `private.is_admin()` does not test `users.is_blocked`, so the client block check is not a server-side access boundary. This needs impact/rollback review and owner approval before a live fix. Reviewed anon guest-order/token and order-tracking RPCs have token/hash validation or phone/order-code throttling; preserve their customer-facing contracts. No backend changes or mutating RPC calls were made.

Next: complete the admin RPC action-to-role matrix and shell gating map, then implement Target auth/session against the verified contract. CORE-001 remains NOT VERIFIED; no app code/build/login test has been completed.

## 14. OWN-005 Orders audit handoff — 2026-12-29

Old Admin Orders domain/data/UI and live orders schema/RLS/RPCs were inspected read-only. Customer checkout contract is shared by User App and Website via `place_order_with_guest_token`; server prices, stock, variants, coupons and totals remain authoritative. Public response strips internal purchasePrice/supplierId snapshots.

Do not migrate `admin_delete_order` as-is: it physically deletes orders including cancelled/refunded records. Refund approval is only a status update plus stock/supplier-bill reversal; no money-refund ledger is recorded. `admin_update_order_status` needs tests/fixes for delivered/completed-to-cancelled transitions and zero/missing supplier purchase-price snapshots. Do not treat the Orders screen delivered total as revenue. Supplier fulfillment currently embedded in Orders must have a single Supplier-sector owner in Target.

Next: finish action/transition map and cross-app checkout contract comparison, then map a non-destructive target order lifecycle. No Target Orders implementation or live DB changes yet.

## 15. Auth role/action matrix follow-up — 2026-12-29

Mapped old AdminAccessPolicy and shell role gates against live private helper predicates. UI role map: Admin all; Manager except activity/settings/staff; Order Manager orders/refunds/users/reviews/chats; Product Manager dropship/ownproducts/products/bundles/categories/banners/ads/coupons. Backend: product predicate includes Admin/manager/product_manager; order/user predicates include Admin/manager/order_manager; settings is Admin-only. Supplier accounting adjustment/COD RPCs are postgres-only; never call them from mobile.

Found a source UI gate bypass: reseller-sector is always included in SectionsFragment and MainActivity routes it without a role check. It is currently an empty placeholder; Target must deny by default until an explicit role/action mapping and backend contract exist. Also reject unknown roles rather than copying source AdminRole.from's fallback to Manager.

Source SupabaseClient uses Keystore AES-GCM and a refresh Mutex. Target session lifecycle remains unimplemented and untested. CORE-001 remains NOT VERIFIED.

## 16. Own products/inventory handoff — 2026-12-29

Old Admin own-product CRUD/editor and own-inventory purchase/adjustment workflows were inspected with live table/RLS/trigger/RPC definitions. Backend mirrors `products`, `own_products`, `supplier_products` bidirectionally through a compatibility trigger. Purchase RPC updates stock and weighted-average purchase_price and records a ledger row; adjustment RPC records before/after stock and reason.

Do not migrate direct stock/cost writes from the old product editor/repository: they bypass the inventory purchase/adjustment ledger. Inventory summary uses current product supplier_id to classify historic order lines rather than order-time supplierId snapshot; this can misclassify historical Own/Supplier sales. Product deletion mirrors to products; JSON order item references have no FK, so history/stock-reversal behavior needs review. Old UI permits zero purchase price while repository requires >0 but backend accepts >=0. Image upload function checks product role and converts JPEG to WebP with service role only server-side.

Next: finish purchase/expense workflows and source formula reconciliation, then define Target's single product-data contract and separate catalog vs inventory write ownership. No Target feature implementation or live DB mutation yet.

## 17. Finance/expense audit handoff — 2026-12-29

Old Finance UI/policy/repository and live `admin_get_dashboard_financial_summary` plus expenses RLS/schema were inspected. Current summary separates Own product margin, configured Supplier profit, supplier remittance/due, supplier delivery expense and generic expenses. `total_sales` is product GMV, not MM BAZAAR cash/revenue. Supplier COD product cost is not counted as MM expense. Expense records are direct rows and the old UI hard-deletes them.

Important gap: orders schema and admin RPC lack source/order_source; User App and Website share the same checkout RPC without a source argument. FinanceMetricsPolicy defaults unknown to App, so App/Web attribution is untrusted. Target should not display guessed channel values. No financial reconciliation tests or live mutations were run. OWN-007 remains AUDITED (partial).

## 18. Own collection/delivery handoff — 2026-12-29

Old Admin order workflow and shared User App/Website checkout only capture payment_method and trx_id; courier service/tracking lives in courier_info. The status RPC does not record customer cash receipt or online payment verification. No own payment/collection/refund ledger table was found in the live public schema. Do not treat delivered status as proof of MM BAZAAR collection or a customer-entered TrxID as verified. Supplier COD settlement is separate. OWN-006 remains AUDITED (partial); business/payment contract is unresolved.

## 19. Supplier Business audit handoff — 2026-12-29

Supplier source and live backend are audited partially. ResellHat sync/backfill are deployed Edge Functions (not in old Admin repo) and manually authorize user/cron despite verify_jwt=false. API endpoint host/path, redirects, image signatures/size and pagination are constrained. However only one supplier ID is integrated; sync uses a configured markup formula, auto-reprices products on profit_percent changes, and defaults unknown new-product stock to 50. Supplier select=* exposes api_key to product-role clients. Target must use server-side secret handling and never copy those defaults as generic supplier rules.

Supplier order queue is manual tracking only, not order forwarding; per-supplier and legacy fulfillment tables coexist, and COD RPC checks the legacy table. Remittance is supplier-level aggregate only, no order allocation/status/excess/dispute. COD and adjustment RPCs are postgres-only; no Admin UI. Delivery cost payer/advance is not represented. Supplier deletion detaches products to Own before a separate delete, which can fail due FK references.

No live sync/financial mutations or tests were run. Next: map Supplier-owned fulfillment contract and secure API key boundary, then wait for explicit commission/settlement and delivery-advance rules before implementing SUP-004/005.

## 20. Reseller audit handoff — 2026-12-29

Old Admin has only an empty ResellerSectorFragment placeholder; User App and Website have no reseller paths. Live backend has no reseller tables/RPCs or enforced reseller role. The placeholder is exposed without a role check but has no data access. Target has no reseller code or Supabase folder.

Preserve the user's explicit base-price/margin snapshots and MM collection ownership. Do not invent reseller approval/access, margin caps, payment verification, fulfillment/delivery responsibility, refund allocation, payout timing or deductions. RES-001..004 are source/backend absent; RES-005/006 remain policy-blocked.

## 21. Staff/permissions/logs handoff — 2026-12-29

Critical identity defect: staff creation calls Auth signup, and the live on_auth_user_created trigger creates a users row with role=customer. CustomerRepository lists role=customer; AuthRepository checks users.is_blocked before staff. The manager/order_manager-authorized admin_set_user_blocked RPC can update any users.id without excluding staff, so blocking a staff row from the customer screen denies the next staff login even if staff.is_active is true. No live change made.

Other findings: private.is_admin ignores users.is_blocked; has_staff_role treats null is_active as true; is_admin_or_staff accepts any active staff role. Staff creation is Auth signup then separate staff insert with no rollback. Activity logs are Admin-only and mutable, have no actor_id/entity/before-after fields, and non-Admin best-effort log inserts fail. No generic push notification backend exists; ProductNotifications is only an in-app summary.

Next: design a safe staff/customer identity boundary and server-side block target restriction, then implement role-gated Target staff management and append-only audit events only after reviewed backend contract.
## 22. Target authorization projection — 2026-12-29

Target main now contains:
- `app/src/main/java/com/mmbazaar/admin/core/security/AdminAccessPolicy.kt`
- `app/src/test/java/com/mmbazaar/admin/core/security/AdminAccessPolicyTest.kt`
- JUnit 4.13.2 test dependency in `app/build.gradle.kts`
- `docs/AUTHORIZATION_CONTRACT.md`

This is a fail-closed client projection only. It keeps Admin and Staff identity records separate, does not use customer-profile blocking to disable staff, rejects unknown roles/null active states, mirrors only inspected backend helper groups, and denies supplier-accounting and reseller access until callable authorization contracts exist. Kotlin 1.9.0 standalone compilation and 18 executable assertions passed. JUnit suite, Android build, login/session, backend permission and device tests were not run. No backend/database changes.

Do not route to business screens based on this policy alone. Live backend still has the recorded blocked-Admin, NULL staff-active, generic is_admin_or_staff and customer-block/staff overlap issues. Next: complete action-to-RPC authorization inventory and design a reviewed, non-applied development migration for identity isolation; continue safe Android session foundation only after endpoint/configuration and identity precedence are fully verified. No production migration or live access change without explicit approval.

## 23. Target Auth identity/session domain implementation — 2026-12-29

Target main adds:
- app/src/main/java/com/mmbazaar/admin/core/auth/AdminAuthContracts.kt
- app/src/main/java/com/mmbazaar/admin/core/auth/AdminIdentityResolver.kt
- app/src/main/java/com/mmbazaar/admin/core/auth/AdminSessionCoordinator.kt
- app/src/test/java/com/mmbazaar/admin/core/auth/AdminAuthenticationDomainTest.kt
- Updated docs/AUTHORIZATION_CONTRACT.md

The resolver uses minimal identity projections, recognizes Admin only with users.role=admin and explicit is_blocked=false, recognizes Staff only with a known non-Admin role and explicit staff.is_active=true, and ignores the customer-profile block flag for Staff. It rejects mismatched IDs and simultaneous Admin+Staff records. Session coordinator exposes Authenticated only after successful identity resolution; denied identities are signed out. No credential/token storage or HTTP adapter is in this layer.

A local Kotlin 1.9.0 harness compiled equivalent domain/security source and passed 40 assertions. This is not a full repository Gradle/JUnit build; JUnit suites were not run. Android build, Supabase login/refresh, RLS/RPC and device tests remain NOT RUN. No live backend/database change.

**Next:** implement a serialized, lifecycle-safe concrete Supabase Auth adapter using minimal REST identity projections and Android Keystore token storage. Before wiring the UI, verify the current project URL/publishable-key configuration and design refresh-token rotation. Do not expose business navigation until server-side permission gaps are resolved. CORE-001 remains NOT VERIFIED.

## 24. Session-token storage contract — 2026-12-29

Added app/src/main/java/com/mmbazaar/admin/core/auth/AdminSessionTokenStore.kt. It defines a redacted token holder and an atomic read/replace/clear storage interface. Added a JUnit redaction case. A local Kotlin 1.9.0 harness passed 41 assertions across policy, identity/session orchestration and token redaction. This does not implement Android Keystore storage or a Supabase adapter; JUnit/Gradle/device tests were not run. No credentials were persisted and no backend changes were made.

Next: concrete secure token store and Supabase adapter after verifying client configuration and documented Auth API behavior; serialize refresh/sign-in/sign-out before UI integration. Do not expose business workspaces.

## 25. Auth cancellation handling correction — 2026-12-29

Updated AdminSessionCoordinator to propagate coroutine CancellationException through sign-in, restore, sign-out and rejected-session cleanup. Added JUnit tests for cancellation during identity resolution and sign-out cleanup. A local Kotlin 1.9.0 harness compiled equivalent source and passed 45 assertions. JUnit/Gradle/Android/backend tests were not run. Coordinator is still not safe for concurrent simultaneous callers; lifecycle integration and concrete Supabase/Keystore adapters remain next.

## 26. Exact live Auth/RPC predicate checkpoint — 2026-12-29

Read-only SQL fetched exact function definitions and trigger binding. Confirmed:
- private.is_admin does not check users.is_blocked.
- private.has_staff_role treats NULL staff.is_active as active.
- public.is_admin_or_staff permits any active staff role.
- admin_set_user_blocked updates users by id without requiring customer role or excluding staff.
- auth.users AFTER INSERT trigger calls handle_new_auth_user, which creates users.role=customer for every Auth account.
- users.is_blocked and staff.is_active are nullable; authenticated can execute admin_set_user_blocked, anon cannot.

Safe remediation design is in docs/AUTHORIZATION_CONTRACT.md. No production SQL/configuration/data was changed. Supabase CLI is unavailable; no migration file was generated or applied. Any live fix requires owner approval and rollback planning. Continue safe Target implementation; do not expose business workspaces based on client policy alone.


## 27. Latest continuation checkpoint — Android Keystore token storage

Target `main` now contains `app/src/main/java/com/mmbazaar/admin/core/auth/AndroidKeystoreAdminSessionTokenStore.kt`. It encrypts the complete access/refresh token pair and expiry in one AES-256-GCM payload with an Android Keystore key, stores one ciphertext preference value, checks synchronous commit success, and fails closed on malformed/undecryptable state. Key initialization is synchronized in-process. File content was reread and verified after the Target-main write.

Not yet verified: Android compilation/runtime, instrumentation/device encryption, process death, key invalidation/recovery, refresh rotation, coordinator operation serialization, concrete Supabase Auth/REST adapter, and server-side permission consistency. The store must be called off the main thread. Do not wire business navigation or claim Auth complete. No backend/database changes.

Next highest-priority safe task: add a transport-independent Supabase Auth request/response contract and deterministic tests, then implement the concrete adapter only after current project URL and publishable-key configuration can be verified without exposing secrets. Continue resolving Android toolchain availability; do not trigger APK workflow.


## 28. Latest continuation checkpoint — Supabase Auth adapter

Target `main` now includes:
- `core/auth/SupabaseAuthClient.kt`: injected-config Supabase Auth password sign-in, `/auth/v1/user` verification, refresh rotation, sign-out and minimal `users` / `staff` REST identity projections. Transport uses IO dispatcher, HTTPS config, timeouts and bounded responses.
- `AdminSessionCoordinator.kt`: serialized lifecycle operations via coroutine mutex.
- `app/build.gradle.kts`: coroutines-core 1.10.2.
- `docs/AUTHORIZATION_CONTRACT.md`: updated implemented/remaining scope.

Every changed file was reread from Target `main` and verified after write. No backend/database/production change.

Next: inspect approved non-secret configuration source and app composition root; wire injected `SupabaseProjectConfig` without embedding secrets. Add fake-transport contract tests, then verify Android compilation and run against an approved staging/test project. Do not wire business navigation yet: live backend identity predicate/customer-staff coupling defects remain, and no actual RLS/Auth/device tests have passed. Current environment lacks Gradle and Android SDK. CORE-001 is IN PROGRESS / NOT VERIFIED.


## 29. Auth composition root checkpoint

`AdminApplication.kt` now composes `AndroidKeystoreAdminSessionTokenStore`, `UrlConnectionSupabaseTransport`, `SupabaseAuthClient`, `AdminIdentityResolver` and `AdminSessionCoordinator`. Manifest registers the Application. Gradle reads project URL and publishable key from `MMBAZAAR_SUPABASE_URL` and `MMBAZAAR_SUPABASE_PUBLISHABLE_KEY` Gradle properties/environment variables; no values are hard-coded. MainActivity accurately shows missing configuration vs configured Auth foundation.

Next: create a lifecycle-aware login UI and ViewModel using the injected coordinator, but first add deterministic fake-transport/session tests and verify Gradle BuildConfig configuration. No actual configuration values or staging credentials were available. No live backend/DB change. Android build/runtime remains NOT RUN; Gradle/SDK unavailable. Do not expose business workspaces while server authorization gaps remain.


## 30. Admin sign-in entry screen added

`MainActivity.kt` now provides native email/password sign-in using the application-composed session coordinator, attempts session restoration on launch, and renders resolving/signed-out/denied/failed/config-missing states. Activity coroutine work is cancelled on destroy. Authenticated users are not routed to business workspaces because backend authorization defects and RLS tests remain unresolved.

Keystore/preferences operations now run on Dispatchers.IO. Supabase Auth token-persistence failure paths attempt cleanup and retain the original failure. Files were reread and verified from Target `main`.

Next: run actual Gradle configuration/build and deterministic Auth/UI tests when toolchain becomes available; inspect the configuration injection and implement a testable contract suite. No Gradle executable/Android SDK or approved staging config currently exists. No backend/DB change. Do not report Auth verified.


## 31. Auth tests added; execution blocked by toolchain

Added fake-transport `SupabaseAuthClientTest` cases and a coroutine concurrency regression test for coordinator sign-in/sign-out serialization. Added JVM org.json test dependency. These tests are source-only and NOT RUN.

Exact environment check: `gradle :app:testDebugUnitTest` returned command not found (127); `./gradlew` is absent; ANDROID_HOME and ANDROID_SDK_ROOT are unset; local kotlinc is 1.9.0. No Android build/device/live Auth/RLS test is claimed. Next: obtain an approved build environment and run the Gradle unit suite, fix any compile/test failures, then proceed to lifecycle/UI and backend authorization verification. No backend/DB change.

## 32. Latest continuation — Auth restore retry safety

A source review found that restoreSession() signed out on any exception, including transient network or identity-query failure. That erased a potentially valid local refresh-token session and prevented a later retry. Target main now preserves the stored session on generic restore failure and reports Failed; explicit identity denial and invalid refresh-token handling still clear rejected sessions. Added a regression test in AdminAuthenticationDomainTest.kt.

A local Kotlin 1.9.0 coroutine harness covering the equivalent coordinator/resolver/policy behavior passed the targeted retry-preservation assertion. Repository JUnit/Gradle/Android tests remain NOT RUN because Gradle and Android SDK are unavailable. No backend/database/production changes. Next: obtain a supported build environment and run the actual JUnit suite/Android compile, then address the backend identity predicate remediation only through reviewed migration and owner approval. Keep all business workspaces closed pending server-side authorization verification.

## 33. Own Product domain implementation handoff — 2026-12-29

Target main now has the first OWN-002 domain slice:
- feature/ownbusiness/products/domain/OwnProduct.kt — own-catalog metadata with decimal-safe prices; no stock/cost ledger fields.
- feature/ownbusiness/products/domain/OwnProductPolicy.kt — title/price validation and text normalization.
- matching OwnProductPolicyTest.kt with four JVM cases.

This follows the source audit: old OwnProductPolicy normalizes ownership to own; legacy editor also changes stock and purchase_price directly, which Target must not reproduce because Inventory/Purchases own those writes. No repository, UI, backend or database integration has been added yet. Tests are source-only and NOT RUN (no Gradle/wrapper/Android SDK). No production changes. Next: implement a read-only product list contract against the verified canonical backend projection and keep all stock/cost mutation out of the product catalogue.


## 34. Owner direction — batch execution and concise reporting

The owner has directed that work must not be fragmented into tiny steps with repeated long audit reports. Continue using coherent end-to-end batches: combine all safe, dependency-ready implementation, integration, permission, test and regression work; then move to the next unblocked batch in the same session where practical. Use existing verified audit evidence and perform only targeted additional inspection. Mandatory docs, main/SHA write checks, backend contract verification, business-policy safeguards and tests are unchanged. Report only at meaningful milestones and keep chat updates short; keep detailed evidence in the repository. Current next implementation area remains OWN-002 Own Product repository/data integration, subject to its verified backend contract.


## 35. Latest continuation — Own Product repository/data slice

Target main now has a canonical Own Product repository contract and Supabase adapter. It reads/writes only `public.own_products`, uses the shared Auth client's serialized authenticated REST gateway, pages list reads, and supports create/update/active toggle. New records explicitly initialize stock to zero because the live table's default is 50; the Product adapter does not update stock afterward or touch purchase cost. No hard-delete method is exposed. The composition root creates one adapter over the existing Auth client.

Read-only live backend evidence: RLS enabled; authenticated `own_products_admin_all` policy uses/checks `private.can_manage_products()`; authenticated table grants exist but are RLS-constrained; own-owner CHECK and compatibility trigger are present. No backend/database/production mutation.

Added repository tests and an Auth gateway regression case. Tests/Android build NOT RUN because Gradle executable/wrapper and Android SDK are unavailable. No authenticated live product operation. Next: add Own Product list/editor UI and lifecycle state around this repository, while resolving category and image upload contracts. Keep OWN-002 IN PROGRESS / NOT VERIFIED.

**Target main implementation checkpoint:** `5fada91a196616148166a56906b60f31e5def65b`. All code and documentation writes in this batch were sequentially targeted to `main`; each changed file was fetched again and exact content equality was checked.


## 36. Latest continuation — Own Product category/presentation batch

Target `main` now contains:
- `feature/ownbusiness/products/domain/OwnProductCategory.kt`.
- `OwnProductRepository.fetchCategories()` plus a narrow active-category read from `public.categories`.
- `feature/ownbusiness/products/presentation/OwnProductCatalogController.kt` with state, search, draft editing, validation, save, active toggle and fail-closed 401/403 UI state.
- `OwnProductCatalogView.kt` native Android view component for list/search/editor/category selection and loading/empty/error/permission/success messaging.
- `OwnProductCatalogControllerTest.kt` and a category projection test in `OwnProductRepositoryTest.kt`.

The view component is deliberately not registered or routed. Do not expose business workspace until server-side authorization defects are remediated and verified. Live `public.categories` schema and public SELECT policy were inspected read-only. Deployed `admin-image-upload` Edge Function v4 is active with JWT verification and `admin_can_manage_products()` authorization; it was inspected but not invoked. Image picker/uploader integration remains pending.

No backend/database/production changes. All changed Target files were reread and exact content verified after sequential writes to `main`. JUnit/Gradle/Android compile and runtime tests remain NOT RUN because no Gradle executable/wrapper or Android SDK is available. No APK was built.

**Next:** integrate the approved JPEG picker/upload path with the existing Edge Function contract, add deterministic tests, then complete a safe host/navigation permission boundary only after the backend identity issue is resolved. Target app remains incomplete.


**Code checkpoint immediately before this handoff update:** Target `main` commit `b9f6f26d00e4734f18edc1b9d6a983ad2879754e`. The Own Product controller prevents repeated concurrent save/toggle actions at the state boundary and resets busy/loading flags on coroutine cancellation. The catalogue view includes explicit refresh action and uses explicit ViewGroup layout constants. These source changes were read back and verified. Repository tests remain NOT RUN.

## 37. Own Product image upload continuation — 2026-12-29

Target `main` now includes a partial Own Product image upload path:
- `OwnProductImageUploadResult.kt` and `OwnProductImageEncoder.kt`.
- `OwnProductRepository.uploadProductImage()` and `SupabaseOwnProductRepository` integration with authenticated POST `/functions/v1/admin-image-upload`.
- Client JPEG signature/5 MiB validation, Base64 encoding seam, response URL/path validation.
- Controller upload state and draft WebP URL update.
- Catalogue view emits `onSelectImage()` and displays upload/attached state.
- Repository/controller tests added.

Read-only live Edge Function inspection confirmed version 4 is ACTIVE, `verify_jwt=true`, enforces JPEG and 5 MiB decoded limit, and calls `admin_can_manage_products()` using the caller JWT. No function invocation, storage write, database mutation or deployment occurred.

Tests and Android build remain NOT RUN; Gradle executable/wrapper and Android SDK were unavailable in the previous check and must be rechecked. Picker Activity Result wiring, URI reading, EXIF/orientation, bounded JPEG compression, host integration, authenticated positive/negative tests and image orphan lifecycle remain pending. The product screen stays unrouted until server-side auth/permission defects are resolved. Details: `docs/OWN_PRODUCT_IMAGE_UPLOAD_CONTRACT.md`.

**Target main checkpoint:** `189461cdb4556296a1fee707db232657e4154c3e` (the current implementation/documentation batch was committed sequentially to `main`; the final note commit may advance this SHA).

## 38. OWN-002 image content processor continuation — 2026-12-29

Target `main` adds `feature/ownbusiness/products/data/OwnProductImageContentReader.kt` and `androidx.exifinterface:exifinterface:1.4.1`. The processor reads a host-provided URI with a 25 MiB source cap, bounds decode dimensions to 2048 px, applies EXIF orientation/mirroring, and compresses JPEG to at most 5 MiB for the verified `admin-image-upload` function. Bitmap references are recycled through the processing lifecycle.

The component is not yet called by an Activity picker. No broad storage permission is requested; picker registration and host wiring remain pending. The product screen remains unrouted pending server-side auth/permission remediation. No backend/database/storage mutation or deployment.

Android compile, JUnit, device/EXIF/memory tests and picker runtime tests are NOT RUN because Gradle/wrapper and Android SDK are unavailable. No APK built. OWN-002 remains IN PROGRESS / NOT VERIFIED. Next: once the server authorization gate is remediated and verified, wire a system photo/document picker into the owning host and add real-device processing tests; continue other independent unblocked feature work in parallel.

**Target `main` checkpoint after this batch:** `3bdeb19cbc264074c4db12ee9b96aca78470ca4f` (checkpoint before this handoff SHA update).


## 39. OWN-003 Own Inventory implementation continuation — 2026-12-29

Target `main` adds:
- `feature/ownbusiness/inventory/domain/OwnInventoryModels.kt`
- `feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`
- `feature/ownbusiness/inventory/presentation/OwnInventoryController.kt`
- `feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`
- Domain, adapter and controller test source
- `docs/OWN_INVENTORY_IMPLEMENTATION_CONTRACT.md`

Inventory reads current stock/cost from RLS-protected `own_products`, calculates current stock/value projection from those rows and uses only the existing guarded stock-adjustment RPC. After a successful adjustment, the controller marks the projection stale and requires a protected reload rather than guessing updated value locally. It owns current stock and adjustment only. Purchase entry is a separate OWN-004 feature. No direct table stock/cost writes or live RPC invocation.

The legacy summary RPC is not called because it also returns historical purchase/adjustment and sales/COGS/gross-profit fields filtered by current product owner. Target shows current product count, stock units and stock value only.

The view is not routed; backend auth defects remain. Standalone kotlinc domain smoke harness passed 11 assertions across Inventory adjustment and Purchases validation/rounding; this is not the repository JUnit suite or Android build. Gradle/JUnit/Android compile, UI and device tests NOT RUN because Gradle/wrapper and Android SDK are unavailable. No APK or backend mutation. OWN-003 remains IN PROGRESS / NOT VERIFIED.

## 40. OWN-004 Own Purchases implementation continuation — 2026-12-29

Target `main` adds:
- `feature/ownbusiness/purchases/domain/OwnPurchaseContracts.kt`
- `feature/ownbusiness/purchases/data/SupabaseOwnPurchaseRepository.kt`
- `feature/ownbusiness/purchases/presentation/OwnPurchaseController.kt`
- `feature/ownbusiness/purchases/presentation/OwnPurchaseView.kt`
- Domain, adapter and controller test source
- `docs/OWN_PURCHASE_IMPLEMENTATION_CONTRACT.md`

Purchases uses the narrow read-only `OwnProductDirectory` contract to select a product; it owns only the purchase RPC operation. Live read-only inspection confirmed the purchase RPC's product-role guard, weighted-average cost update, purchase ledger insert, unit_cost numeric(12,2) and total_cost numeric(14,2). Target rounds unit cost to two decimals, checks numeric bounds, preserves required vendor name and allows zero unit cost as the live RPC does. No live purchase RPC or database mutation.

Historical purchase totals/lists remain hidden due current product owner filtering. The existing RPC has no idempotency key; the controller prevents concurrent local taps and does not auto-retry, but timeout-after-commit reconciliation remains unresolved. The purchase view is not routed. Standalone kotlinc domain smoke harness passed 11 assertions across Inventory adjustment and Purchases validation/rounding; this is not the repository JUnit suite or Android build. Gradle/JUnit/Android compile/UI/runtime tests NOT RUN; no APK. OWN-004 remains IN PROGRESS / NOT VERIFIED.


**Target `main` checkpoint before this handoff note:** `3957704ea0ef34ac9a0423d1f6a55eebc6f940ef`. The inventory/purchases source, tests and all four mandatory continuity documents were checked against the Target-main tree at that checkpoint; all compared blob SHAs matched. Standalone Kotlin domain smoke harness: 11 assertions passed. Full Gradle/JUnit/Android build and runtime tests remain NOT RUN.

## 41. OWN-004 ambiguous purchase outcome guard — 2026-12-29

Target main now classifies purchase RPC network I/O failures/timeouts, HTTP 5xx and unusable success responses as an unknown outcome. The Purchases controller blocks repeat submission for the lifetime of that controller and the view instructs the operator to reconcile the purchase/stock ledger before retrying. A regression test was added for this guard.

Coroutine cancellation is rethrown but also marks the outcome unknown. This is not durable across process restart and is not server idempotency. The active purchase RPC still accepts no idempotency key/reconciliation token. No backend/database/production change was made. JUnit/Gradle/Android/UI/live RPC tests were NOT RUN; no Gradle executable, wrapper or Android SDK is available. OWN-004 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

**Next:** pursue a server-side idempotency/reconciliation contract only after impact analysis, backup/recovery and rollback planning plus explicit owner approval for the backend environment. In parallel, continue safe feature work that does not require the unresolved purchase retry contract or unverified business access.

## 42. OWN-005 read-only Orders slice — 2026-12-29

Target main adds a bounded Own Orders read-only slice:
- domain projection/repository/filter;
- authenticated GET adapter for public.admin_get_orders() with 500-row Range pagination;
- loading/search/status/error/permission-denied controller and native list view;
- shared Auth application composition;
- repository/controller test source;
- docs/OWN_ORDERS_READ_ONLY_IMPLEMENTATION_CONTRACT.md.

Read-only backend function definition confirms SECURITY DEFINER plus private.can_manage_orders() guard and the returned columns. No source/order_source is returned, so channel attribution is not guessed. total_amount is shown only as customer order total, not revenue/cash receipt; payment_method is not payment status. No mutation/refund/delete/courier/supplier fulfillment operation is included. Supplier fulfillment remains Supplier-owned.

A standalone kotlinc smoke harness for equivalent Own Orders domain/controller logic passed five assertions covering load, search, status filtering and 403 denial; this is not the repository JUnit suite or full Android source compile. JUnit/adapter tests and Android compile/UI/runtime/live RPC tests NOT RUN; no Gradle executable/wrapper or Android SDK is available. No backend/database/production mutation and no APK build. UI is not routed pending auth/authorization remediation and runtime role verification. OWN-005 full capability remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; physical delete/refund and status-transition defects remain unresolved.

**Next:** continue safe read-only Orders detail/status-history projection only after verifying its source/backend contract; keep all financial or destructive actions excluded until their own contracts and approvals are settled. Continue other unblocked capability work without waiting for Dashboard.

## 23. Own Orders read-only detail interaction — 2026-12-29

Target main adds click-to-open read-only detail dialog in OwnOrdersView. It shows only existing verified list projection fields and explicitly states that order total/payment method do not confirm collection. No new backend field or RPC, mutation action, supplier operation, refund/delete/status transition or channel attribution was introduced. Status history and item-level detail are not yet rendered because their exact JSON structures remain unverified. The component remains unrouted pending Auth/server authorization verification. Android/JUnit/UI tests NOT RUN; no backend/database change.

Target commit: c6067428004ae4135982e7c3c3536e1469129132. Next: verify source mapper's item/status_history JSON contracts before adding detailed projections; continue Auth authorization remediation only with owner approval for live security changes.


## 43. OWN-005 read-only detail projection batch — 2026-12-29

Target `main` now maps the verified old Admin Orders JSON item and status-history shapes into the Own Orders read-only detail projection. Detail shows item title/quantity/size/colour and status/timestamp history. Sensitive/internal purchase-price, supplier identifiers and actor identity are excluded. Adapter and controller boundaries remain read-only; no new RPC, data writer, backend/database change or route exposure. Regression test source was added for item/status mapping. JUnit/Gradle/Android compile/UI/device/RLS tests remain NOT RUN; no APK was built. OWN-005 remains MIGRATED (partial), NOT VERIFIED / NOT ACCEPTED. Server-side identity and authorization defects still prevent business workspace exposure.

**Next:** continue the next independent, policy-ready Own Business capability while preserving the Orders read-only boundary; revisit Orders mutations only after their transition/refund/payment contracts and server authorization are resolved.


## 44. CORE-001 Supabase transport redirect hardening — 2026-12-29

Target `main` commit: `8f680fcc5fc85f2c7f324765b4a938a462a29f9b`. The shared Supabase HTTP transport now sets `instanceFollowRedirects=false` before attaching Authorization and apikey headers. Automatic redirect forwarding is disabled; 3xx responses remain failures. Added injectable connection factory and a JUnit test source checking redirect setting and request headers.

Files changed: `SupabaseAuthClient.kt`, `SupabaseAuthClientTest.kt`. Both were fetched from latest main before their sequential writes and reread for exact content equality. Test was NOT RUN: no Gradle executable/wrapper or Android SDK. No backend/database/production mutation, live Supabase request or APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. Next: run the actual transport/Auth test suite and Android compile when a supported toolchain is available; continue safe, unexposed feature work while backend identity remediation remains approval-gated.

## 45. CORE-001 authenticated gateway header ownership — 2026-12-29

Target main commit: `9e091bbb59dead4285d8f8ae7b856053f0e97891`. In addition to redirect hardening, the shared Auth gateway rejects feature-supplied Authorization, apikey, Host, Proxy-Authorization and Cookie headers case-insensitively before transport access. Non-security headers (Range/Prefer) remain supported. Added JUnit test source asserting all five reserved headers are rejected and no request is sent.

Files: `SupabaseAuthClient.kt`, `SupabaseAuthClientTest.kt`. Both were reread and exact content verified. Test NOT RUN because Gradle/wrapper and Android SDK are unavailable. No backend/database/production mutation or live network call. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. Next: actual Gradle/JUnit/Android verification when a supported toolchain is available; do not expose business workspace until live server-side authorization issues are remediated and tested.

**Verification detail:** attempted `gradle :app:testDebugUnitTest` → exit 127 (`gradle: command not found`); `./gradlew` absent; `ANDROID_HOME` / `ANDROID_SDK_ROOT` unset. A temporary standalone Kotlin/JDK probe of the fake connection redirect/header primitive compiled and passed 4 assertions. This does not count as repository JUnit, Android build or runtime verification.

## 46. CORE-001 role/action matrix regression batch — 2026-12-29

Target main commit: `71cc4fae060d61d298dc9826770682c3a04ef239`. Added two tests to `AdminAuthenticationDomainTest.kt` covering the complete client action matrix for Admin/Manager/Order Manager/Product Manager and fail-closed null/blocked/inactive/unknown/blank principals. Executed a standalone Kotlin/JDK smoke harness against the same `AdminAccessPolicy` logic: 80 assertions PASS. This is not repository JUnit, Android compilation or server RLS/API proof. Gradle executable/wrapper and Android SDK remain unavailable; repository JUnit NOT RUN. No backend/database/production changes. Live `private.is_admin()` does not check `users.is_blocked`; this server defect remains unresolved and workspace routing must remain closed. Next: continue safe auth/session hardening and source-level work; do not modify live authorization helper or expose business workspace without explicit owner approval and impact/rollback plan.

## 47. CORE-001 Supabase project-origin validation — 2026-12-29

Target main commits: `415ee86672af324c683975fc7a854ec759ffab36` (Auth config) and `61809590f3ff52a1df0f4fe5dd4dc1d8d962fb90` (tests). `SupabaseProjectConfig` now accepts only a credential-free HTTPS origin (host required; no user-info, non-root path, query, fragment or surrounding whitespace). Test source covers a valid origin and six invalid forms. Standalone Kotlin/JDK smoke harness passed 7 assertions. Repository JUnit, Android compile and live Supabase request tests remain NOT RUN; Gradle/wrapper and Android SDK unavailable. No backend/database/production mutation. CORE-001 remains IN PROGRESS / NOT VERIFIED; live blocked-Admin server predicate remains unresolved and business workspace remains closed.

## Build repair retained; routing cleanup — 2026-12-29

Kept the independent build and feature fixes from the latest batch: Gradle Wrapper 8.11.1, Android coroutine dependency, safe malformed-config handling, purchase outcome classification, stock retry guard, inactive-category preservation and associated tests. Removed the unauthorized Android checks workflow and all premature Own Business routing/session-shell code. MainActivity is back to the authenticated sign-in-only flow; `AdminApplication` still composes the Auth and feature repositories but does not create or expose a business session. OWN-002/003/004/005 UI slices remain unrouted until server-side identity and authorization are remediated and verified.

The preceding GitHub Actions run reported 88 unit tests and lint success on the pre-cleanup commit only. Cleanup changes have not yet been rerun through Gradle. No backend/database/production change or APK build. Next: keep workspace closed, continue safe Auth and unexposed feature work; any live server authorization correction remains approval-gated.

## Latest continuation — OWN-005 order-total parsing integrity (2026-12-29)

- `SupabaseOwnOrderRepository.decimalOrZero` now rejects missing, null or malformed `total_amount` rather than silently converting bad backend data to zero.
- Added `malformedCustomerOrderTotalIsRejectedInsteadOfDefaultingToZero` regression test source.
- Target commits: `9d14eb9e283ce33c93bddc1a4c70bc856b2d1cdd`, `d7f8a7a3cec2f0b4455206124a22b15f9c8c6dbb`.
- Repository JUnit/Gradle and Android checks NOT RUN. Gradle wrapper exists in Target main, but no local checkout can be obtained in this runtime (GitHub DNS/network unavailable) and Android SDK is absent.
- No backend/database/production mutation; no APK build. Orders remains read-only and unrouted pending server-side auth remediation. OWN-005 is not verified or accepted.
- Next: continue safe feature work that does not expose business screens or require the blocked live authorization change; run wrapper/JUnit/build checks in a connected Android build environment.

## Latest continuation — Own Orders identity and pagination (2026-12-29)

- Orders adapter now rejects rows with missing/blank IDs; it no longer silently drops malformed order rows.
- Required `total_amount` now fails closed when missing, null or non-numeric; legitimate numeric zero is still accepted.
- Added regression test source for malformed/missing/null totals, missing order ID, and a 501-order two-page case asserting Range `0-499` and `500-999`.
- Target commits: `55f107c888560bb2c67f0ea7023fc4de67265683`, `c3a3581c4c62f1607b7a30b4f61967c0e01177b8`.
- Java 21 is present, but Gradle executable, local wrapper script/JAR and Android SDK are absent. Repository JUnit/Android build NOT RUN.
- No backend/database/production change; no APK build. Orders remains read-only/unrouted. OWN-005 remains NOT VERIFIED / NOT ACCEPTED.
- Next: continue independent Own Business work that does not assume payment collection or change live authorization; keep workspace closed until server-side blocked-admin enforcement is remediated and verified.


## 22. OWN-005 duplicate pagination response guard — 2026-12-29

Target `SupabaseOwnOrderRepository` now rejects duplicate order IDs within/across pages using a request-local identity set. This prevents overlapping or unstable RPC pagination from silently double-counting records. Regression test source covers a duplicate ID on the second page after a full first page.

Implementation commit: `b81a9865e4462198ec09ec758d7462634faaf242`; test commit: `1d42baeb75c6d3ac51953d7e61bf14fbbef3b908`. Both files were reread from Target `main` and matched after write. JUnit/Gradle/Android compile, live RPC/RLS and runtime tests remain NOT RUN; no backend/database/production changes.

Next: continue the earliest unblocked capability batch from the tracker. OWN-005 remains read-only and unrouted pending verified server-side authorization; do not add mutation actions or infer payment/revenue from order status.


## 23. CORE-001 invalid token lifetime rejection — 2026-12-29

SupabaseAuthClient.parseTokens now rejects missing/non-positive relative expiry, expired absolute expiry and overflow in relative expiry arithmetic before storing the token pair. Added a fake-transport regression test for missing expires_in, zero lifetime and past expires_at.

Target implementation commit: 380a940bcba6549a33a7bc89bf28b98bdf58a5c4; test commit: 6da1a3af029ae80815a0a200372a95320954a989. Both files were fetched after write and verified. JUnit/Gradle/Android build remain NOT RUN because Gradle and Android SDK are unavailable. No live Auth call or backend/database/production change. CORE-001 remains NOT VERIFIED; business workspace stays closed pending server-side identity remediation and RLS verification.


## Latest continuation handoff — token presence validation (2026-12-29)

- Shared `SupabaseAuthClient.parseTokens` now requires nonblank access and refresh tokens before persisting session tokens.
- Added `signInRejectsBlankAccessOrRefreshTokensBeforePersistence` regression test source.
- Target `main` commits: `62df5c8339633466b42b558c00708516cd8cc173` (implementation), `f907c715ce78c98c853fb94c28a32830b11945b5` (test).
- Files were fetched before each write and reread after each write. Tests/build/runtime/RLS were NOT RUN. No backend/database/production change and no APK build.
- CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. Existing live `private.is_admin()` blocked-Admin enforcement issue remains unresolved; business workspaces stay closed.
- Next: continue safe CORE-001 auth contract hardening and source-level verification; do not change live authorization functions/settings without owner approval. Continue unrelated ready capabilities where their own contracts and security boundaries permit.


## CORE-001 token expiry integer validation — 2026-12-29

The shared Supabase Auth token parser now accepts `expires_at` and `expires_in` only as non-negative integral JSON numbers representable by a signed 64-bit integer. Fractional, quoted-string, missing, zero-lifetime, expired and out-of-range values fail closed before token persistence. Added regression test-source cases for fractional, string and overflow expiry values. This tightens response parsing only; it does not change the Supabase backend or live authorization.

Target commits: implementation 0dc8c82995e43fd77357857d5692300649d19290; tests e99e9799c50c89a6c30a8b11469ff7d10a2a3be0. Both files were fetched before their sequential writes and reread with exact content equality. Repository JUnit/Gradle/Android compile and runtime tests remain NOT RUN; no supported Android toolchain is available in this execution environment. No backend/database/production change and no APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. The live blocked-Admin server predicate issue remains unresolved; business workspaces remain closed.

## Latest handoff — owner confirmed shared Supabase target (2026-12-29)

Owner confirmed project `bxffcrmelmrtircrmipp` as the final shared Supabase backend for all three apps. It is active/healthy but currently empty of application tables, migration history and Edge Functions. Security Advisor has two warnings for `public.rls_auto_enable()`; no live changes were made.

Old Admin, User App and Website source configs still point to `xayxwilczioscmldqxxj`; Target Admin config is environment-driven and not yet set. The former project is not visible to the connected Supabase account and project-detail access returned permission denied. Old Admin repo has 31 incremental migrations, but no complete baseline schema dump was found in inspected migration/SQL paths. Do not create speculative tables or replay those migrations onto the empty target.

**Current blocker:** need read-only access to former Supabase project or a schema-only SQL export (DDL only, no customer/financial rows or credentials). Once supplied, continue schema/caller mapping, create a reviewed baseline migration, verify RLS/grants/RPCs and then coordinate app cutover. No database changes, no source-repo writes, no app config changes, no APK/deployment.

## Fresh backend rebuild authorization — 2026-12-29

Owner clarified that the former Supabase project was intentionally deleted. Do not request former-project access or its export again. Rebuild the backend from verified source evidence in the read-only Admin App, User App, Website, Target contracts and approved business rules. The owner confirmed `bxffcrmelmrtircrmipp` as the final shared backend and explicitly instructed that its required tables and backend components be recreated.

The new project was verified empty of application tables and migration history before setup. First applied backend hardening migration: `20261229030401_harden_rls_event_trigger_function_acl`. Verification confirmed the existing `ensure_rls` event trigger remains enabled; `anon` and `authenticated` cannot execute `public.rls_auto_enable()`; Security Advisor security findings returned none after the change. This is the only backend change so far. No application tables, business RPCs, Edge Functions, storage buckets, Auth users, customer records or financial data have yet been recreated.

**Rebuild rule:** reconstruct a clean baseline schema and then add reviewed, ordered migrations for each capability. Do not replay legacy incremental migrations blindly: several depend on pre-existing tables/functions and some early supplier COD calculations were later superseded by the approved delivered-order-item markup/receivable policy. Preserve useful source behavior, but implement the latest approved business rules and enforce RLS/permissions server-side. Keep app cutover pending until the shared schema, RPCs, storage, Edge Functions and all three app callers are mapped and tested.

## Latest handoff — fresh shared backend foundation (2026-12-29)

The owner confirmed the old Supabase project was intentionally deleted. Continue rebuilding on `bxffcrmelmrtircrmipp`; do not ask for the old project or its export again.

**Delivered:** 42 public tables with RLS enabled on all 42; core user/staff/supplier/catalogue/order/store/chat/catalog-studio schema; own inventory purchase/adjustment records; multi-supplier fulfillment; separated supplier confirmed-earned-profit, remittance, allocation and prepaid-delivery-expense records; own customer collection/refund records; reseller profiles, order-time base-price/margin snapshots, MM-collected customer collections, unconfirmed payable records and payout allocation structures. Storage buckets `product-images` and `chat-attachments` created. `admin-image-upload` deployed ACTIVE with JWT verification.

**Security:** Security Advisor security check currently returns no findings. Anonymous purchase-price/order access and anonymous admin RPC execution are denied. Sensitive product projections and operational writes use private, role-checked functions behind SECURITY INVOKER wrappers. The public product views were removed after the advisor flagged SECURITY DEFINER views. All current app tables are empty; there are no real Auth users, so authenticated role/RLS behavior is not yet end-to-end tested.

**Next batch:** finish product CRUD RPCs and Admin data adapter; implement Website/User App compatibility RPCs (checkout, guest order access/cancel/track, reviews, product search/category resolution); implement Admin order status/refund/note/courier RPCs; design private supplier credential storage and adapt ResellHat functions before deploying them. Then create/configure the first approved admin identity and run Auth/RLS contract tests. Keep reseller payable/payout automation blocked until owner settlement policy is explicit. No APK/build/runtime test was run.

## 14. Fresh Auth/RLS verification — 2026-12-29

The previous note claiming `private.is_admin()` omits blocked-Admin enforcement is stale. Current live `private.current_admin_role()` checks `users.is_blocked`; `private.is_admin()` and the product/order/user permission predicates delegate to that helper. Admin identity can proceed to authenticated app testing.

Staff login has a separate current blocker: `public.staff` has only `staff_admin_all` guarded by `private.can_manage_staff()` and no self-read policy, while Target Auth queries the signed-in staff member's own row. Do not change live RLS without owner approval. Staff login is BLOCKED until a narrow self-read policy is approved and tested. No database mutation or authenticated test was performed. Next safe app task: implement the Admin-only authenticated workspace route against existing Own Business feature adapters, keeping staff and Supplier/Reseller access closed until their contracts are resolved.


## 22. Own Business workspace integration — 2026-12-29

Target `main` now contains an Admin-only Own Business workspace. `MainActivity` routes only a server-resolved `AdminPrincipal.AdminAccount` that passes product and order client policy checks. `OwnBusinessWorkspaceActivity` rechecks identity and policy before constructing routes. It connects existing Own Products, Inventory, Purchases and read-only Orders views/controllers to the app composition root. Product image selection uses `ACTION_OPEN_DOCUMENT` and the bounded JPEG/EXIF reader. No broad storage permission, new backend contract, Supplier/Reseller route or Staff route was added. Orders remain read-only; customer order totals are not represented as collected cash/revenue.

Commits: `685a9a932db9dd1dbc123a7350cc59999fe015fa` (workspace), `a67afb568a4b6f084204c7f8c447f2cc08389597` (Admin route), `1c3fb10bbb0bb5c6254b4f61eadc7ace6bd2a73a` (manifest), `2efbcc42dd9e60b0b35603cd0b1f7d7b385ef7e5` (Intent import). Each changed file was reread and content-verified. No backend/database/production data changed.

Tests/build not run: Java 21 is present, but `gradle` is not installed and Android SDK is not configured. No APK was built. CORE-002 source integration is NOT VERIFIED / NOT ACCEPTED until compilation, unit/UI/device and authenticated Admin/RLS integration tests run. The current Staff self-read RLS blocker remains isolated; Supplier/Reseller routes remain closed.

Next: when a supported Android toolchain is available, compile and resolve any integration errors, then add focused controller/navigation permission tests. Continue Dashboard and other Own Business features by their own dependencies; no Dashboard gate.


## Continuation verification correction — 2026-12-29

A fresh Target `main` inspection corrected the earlier toolchain note: the repository DOES contain `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` and `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.11.1). The execution container has Java 21 but no installed Gradle executable and no Android SDK / ANDROID_HOME / ANDROID_SDK_ROOT. Therefore the wrapper is available in the repository, but Gradle sync/compile, lint and Android/JUnit tasks remain NOT RUN; no APK was built. Earlier statements that the repository had no wrapper are stale and superseded by this check.

Read-only live Supabase recheck of owner-approved project `bxffcrmelmrtircrmipp`: project `ACTIVE_HEALTHY`, PostgreSQL 17.12; 19 applied migration records; 42 public tables with RLS enabled; Edge Function `admin-image-upload` ACTIVE with JWT verification; current Supabase issue checks returned no findings (security/performance/health checks complete). No Auth users or business rows were created and no backend mutation was performed. The current public/private function inventory contains product READ and inventory purchase/adjustment operations but no product create/update/delete RPCs. Own Product create/edit/active-state controls must not be treated as backend-integrated until the mutation contract is implemented and tested. Supplier/Reseller policy-dependent operations remain governed by the approved open decisions.


## 23. Owner-approved execution cadence — effective 2026-12-29

The owner approved coherent, larger implementation batches and fewer progress messages. Use an approximately 80/20 implementation-to-focused-verification/documentation balance as a planning guide, not a rigid quota. Combine dependency-ready layers into the largest safe end-to-end batch; run focused checks during work and consolidated applicable tests/regression checks at batch boundaries instead of rerunning everything after trivial edits. Still run risk-specific security, permission, financial reconciliation and integration checks when required. Reuse current audit evidence; repeat only when stale/changed or needed for a concrete decision. Continue the next unblocked batch in-session where practical. Update tracker/status/handoff/independence evidence at meaningful boundaries and keep chat reports concise. No Git, backend, business-policy, security, testing, production-approval or acceptance safeguard is relaxed by this cadence.

Next agent action: follow the earliest incomplete, unblocked item in the latest FEATURE_TRACKER.md and execute a coherent implementation batch; do not spend the session repeating already documented audits or reporting after every small edit.


## 24. Latest implementation handoff — OWN-002 Own Product catalogue RPCs (2026-12-29)

Delivered Target main commits: migration 73f9cd7837c62e0ffa0514fb42420be4e4574b58; repository cb85fff6657140ad43f0707e5488eabaa3fa3563; mapper 2382a7e23bac7db038bded20d008fdf1d6713790; tests 99843f69ed532fb18d8216b2c26c7635a5ecf19c.

The old /rest/v1/own_products endpoint was stale because the view was dropped by hardening migration. Own product reads now use admin_get_own_products; create/update and active toggle use new guarded RPCs. Product metadata only; stock/cost stay with Inventory/Purchases. Live migration applied and verified in migration history. Catalog ACL: anon EXECUTE false; authenticated EXECUTE true; private bodies SECURITY DEFINER, public wrappers SECURITY INVOKER. Product/category tables remain empty. Supabase issues checks returned no findings.

Tests NOT RUN: JUnit/Gradle/Android compilation, UI/device and authenticated RPC positive/negative tests. No local checkout/Android SDK/usable Gradle execution. No APK built. No customer/financial data created. OWN-002 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

Next: validate the repository test contract when Android toolchain is available; continue the next unblocked Own Business capability, while keeping authentication/business routes closed until live Admin identity and RLS integration tests pass. Staff self-read RLS remains blocked; no live staff policy change.


## 25. OWN-003 inventory RPC alignment — 2026-12-29

Corrected the inventory adapter's stale /rest/v1/own_products read to use admin_get_own_products. The existing inventory-only stock-adjustment RPC remains unchanged. Updated repository contract test. Target commits: 63ee7cd3b2d4b797d982851978fd1a50e73d0fee and 497038548193d731d48fbbacec1956329698fc71. JUnit/Android compile and authenticated runtime checks NOT RUN. Next: continue Own Business capability integration and avoid exposing workspaces until Admin Auth/RLS runtime verification is available.

## 26. Owner-approved task deduplication and execution cadence — 2026-12-29

The owner approved faster implementation with fewer repeated audits and shorter milestone reports. Next agent must:
- Start from the earliest incomplete, unblocked existing capability ID in FEATURE_TRACKER; compare it with latest code/commits and this handoff before doing work.
- Never create duplicate implementation for an already delivered capability. Update the canonical tracker entry and work only on its documented remaining gap.
- Reuse audit/test evidence while relevant code, backend, configuration and dependencies are unchanged. Repeat only the inspection/test affected by new evidence, a defect or a concrete decision.
- Deliver the largest coherent safe batch practical, including related domain/data/repository/UI/permission/test layers; then continue to the next unblocked task within the session where practical.
- Use focused checks during work and consolidated applicable regression at batch boundaries. Keep security, Auth/RLS, permissions, financial reconciliation, integration and production controls mandatory.
- Update tracker/status/handoff/independence at meaningful batch boundaries and keep user-facing updates concise.

Approximate 80/20 implementation-to-focused-verification/documentation is a planning guide, not a quota. No Git, business-policy, backend, security, testing or acceptance safeguard is relaxed.

**Immediate continuation:** resume the next unblocked Own Business capability after OWN-002/OWN-003. Do not repeat their already recorded repository/RPC audit; only perform missing toolchain and authenticated runtime verification when the required environment/access exists. Keep Dashboard as a normal feature, not a gate. Do not expose Staff/Supplier/Reseller routes while their access/policy contracts remain blocked.


## 12. Latest continuation checkpoint — OWN-007 Finance/Expenses

Freshly inspected the Target main tree and current Supabase project. Source Finance/Expenses is classified `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`; see Section 29 of `FEATURE_TRACKER.md` and Section 30 of `PROJECT_STATUS.md`. Old source paths and observed behavior are recorded there. Current Target has no Finance/Expenses implementation or MANAGE_FINANCE client action. Live `public.expenses` RLS policy delegates to `private.can_manage_finance()`, currently Admin/Manager only. The table is empty and no expense-specific RPC exists. Do not migrate old hard-delete behavior without an approved traceable reversal policy.

Current Supabase: project ACTIVE_HEALTHY; 20 applied migrations; one ACTIVE JWT-verified `admin-image-upload` Edge Function; security/performance/health checks complete. 61 unused-index results are informational and should not be removed from this empty new database without workload evidence. No backend writes or business data creation were made.

**Next action:** implement OWN-007 safe expense list/add capability with an explicit Admin/Manager finance action aligned to the live predicate, preserve feature ownership and bounded pagination, add domain/repository/controller tests, and leave destructive delete/reversal blocked pending policy. Android build and JUnit remain unrun until a usable Android SDK/build environment is available.


## 13. OWN-007 implementation continuation

Added client `MANAGE_FINANCE` action, aligned with live `private.can_manage_finance()`: Admin/Manager allowed; Order Manager/Product Manager denied. Added unit-test assertions. Commits: `0a4f76fb6f153abbd4dccf2ac6591d47403e3781`, `c91e2e07bfe66cc35a2c9bb4a9945642858ae2d7`. Both source/test files were re-fetched and verified. JUnit was not run. Next: implement bounded expense list and add flow with finance permission; do not implement hard delete or unapproved reversal behavior. Keep RLS authoritative.


## 14. OWN-007 Finance implementation continuation

A first Own Business Finance/Expenses slice is now implemented on main. Finance is integrated into `OwnBusinessWorkspaceActivity`, gated by `MANAGE_FINANCE` (Admin/Manager), and backed by authenticated PostgREST calls to existing `public.expenses`. Supports bounded newest-first paging (50), search, add with validation, and authenticated `created_by`/actor attribution. Historical rows are immutable in this screen. No hard delete, reversal, Supplier Finance or Reseller Finance behavior was added. Repository and controller test files were added. Exact files and scope are in Section 31 of `FEATURE_TRACKER.md` and Section 32 of `PROJECT_STATUS.md`. All changed files were re-fetched/content-verified. Build and JUnit remain NOT RUN due to unavailable Android SDK/build execution. Next: get a usable Android build runner, run compile and all tests, fix any compile/test failures, then validate authenticated Admin/Manager and denied staff flows against the live project without altering existing data. Finance summary metrics/reconciliation remain a separate pending slice.

## 15. Finance navigation follow-up — 2026-12-29

The Own Business feature tab row is now horizontally scrollable with fixed-width buttons (main commit `429fe5064357739a17ac7ab4f4147e6ee8f889ca`). This avoids squeezing five navigation actions on narrow screens. Continue from Finance summary/reporting after verifying the exact own-sales collection and order attribution contract; do not mix supplier/reseller ledgers into Own Business finance. Android build/JUnit/device checks are still not run due to unavailable Android SDK.


## Module delivery discipline (owner-mandated)

The current active module must be completed end-to-end before moving to another module or sending routine progress updates. Complete all approved subfeatures, screens/actions, navigation, business logic, backend/RLS/permission integration, validation and UI states, tests/regression and documentation as applicable. Batch related changes; do not issue micro-updates for each small commit. Mark the module accepted only with integrated evidence. If an external blocker remains, finish all safe in-module work, record the exact pending gate and leave the module unaccepted. Continue from the active module on the next agent run; do not restart it or jump to unrelated work while safe in-scope tasks remain.


## 16. OWN-007 Finance continuation handoff — 2026-12-29

Continue the active Finance module; do not switch modules while safe in-scope work remains. Current source includes Admin/Manager-gated Own Business expense list/add, 50-row pagination, search, validation and immutable history. Actor attribution is fail-closed: no authenticated actor ID means no insert request. Repository/controller tests were updated, including missing-actor rejection and timestamp type correction; pagination UI now hides/disables load-more appropriately. Commits: `8585e7247b7c81755534e6dd4a93f24980431423`, `c7e6ed2940bf87e007b33602055ee49e02f7689a`, `6fbb48a3eea983bad8fdf47c2b0089385d4e34f5`, `ddc17e295302d545eeef879968a1a426761de0ef`.

Live Supabase read-only state: `public.expenses` columns `id,title,amount,by,created_at,created_by`; authenticated ALL policy via `private.can_manage_finance()`; zero rows. No Own Business finance-summary RPC exists. Own inventory summary values are product GMV/COGS/gross profit, not verified customer cash receipts. Do not label delivered orders as paid, invent own collection/refund logic, assume App/Web source attribution, or merge Supplier/Reseller accounting. No DB changes were made.

Remaining in-module work: obtain/verify owner-approved Own Business finance and cash-collection semantics, build a trustworthy summary/reconciliation backend contract, decide traceable expense correction/reversal policy before any destructive/edit action, and run Gradle/JUnit/Android integration tests when Android SDK/build execution is available. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. No routine micro-reporting; report only at a meaningful milestone or when a precise owner decision is genuinely required.


## 17. OWN-007 Finance regression-test repair continuation — 2026-12-29

The Finance expense repository test source was repaired: malformed escaped-newline test content was replaced with valid Kotlin, JSON body assertions now check the actual serialized actor/title fields, and invalid page bounds are covered. Repository payload attribution uses the already-required authenticated actor ID directly. Controller tests now use the String timestamp type and cover 51-row pagination, append and end-of-list behavior. Commits: `bbe7ea0420ed154acf4491617efd74dda873407f`, `8dbbc5c5750285e2a9dd16ca3629268df717c4d4`, `37e97ca4f9a3b2971d9afc969ed3521edcc4bfce`, `12991dcdf296e178cd99f13df8587189248005dd`.

These tests are source changes only and remain NOT RUN. Android SDK/build execution is unavailable. No Supabase/database mutation. Continue OWN-007; do not fabricate Own Business cash/revenue or profit metrics from delivered GMV. Owner-approved collection/metric semantics and summary contract, traceable expense correction policy, and Android build/runtime verification remain open. Do not switch modules while safe Finance work remains.


## 18. OWN-007 Finance UI continuation — 2026-12-29

Latest Finance screen hardening is in main commit `b1600e0ce647d9a3ed224a9dcd8c6f0861e9aee4`: add-expense is disabled while a request is in progress, successful-save messaging remains visible if the post-save refresh fails, empty ledger and no-search-match states are distinct, and description input is capped at 240 characters. Source readback verified. Continue Finance; no Supabase mutation. Build/UI runtime verification and the previously documented finance summary/collection and expense correction policy gates remain open.

## OWN-007 Finance regression hardening — 2026-12-29

Added controller coverage proving a second expense submission and concurrent reload are ignored while the first write is in flight. Expanded repository coverage for blank/overlong descriptions, amounts exceeding two decimal places, and propagation of denied expense inserts. Commits: `fd55fc8813cc62f24ac1ac4272c287760abe6ec6`, `36f0a810c4282ec5ba22389a7552dab67c5413c9`. Both test files were re-fetched and exact-content verified. These tests have not been executed: Android SDK/build execution remains unavailable, and no push-triggered workflow run was returned for the latest commit. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; approved finance collection/metric semantics, traceable correction policy, and Android/JUnit runtime verification remain open. No Supabase mutation.


## 19. OWN-007 Finance keyset pagination continuation — 2026-12-29

Finance expense paging has been moved from offsets to a stable keyset cursor on `created_at DESC, id DESC`. Domain/repository/controller now pass the last row's timestamp+text ID; the adapter applies the cursor predicate and requests a bounded `0-49` range per page. UI copy makes clear that count/search cover loaded entries only. Live schema confirms both cursor columns are non-null and correctly typed. No database mutation.

Commits: `8118d68b1abc21801ccfcfd6a0fd3aec079ffe1b`, `97b22d640106d4c987d798ea6ce75100a30a70ed`, `57d15773a306a9acefa0951a203bff0fca656bf6`, `0952dfe9fde98cc6cb721c51d147f2160424e908`, `c846a1c9098377586d2fab71e38698ef4d7cde95`, `c49c9ccb645ace179519fdb8a67a5a3fe8f24b4b`. An isolated Kotlin/JDK coroutine smoke harness passed the controller cursor/50+1/end-of-list path. Repository JUnit, Gradle/Android compile, UI/runtime and authenticated Supabase tests remain NOT RUN; Android SDK and local Target checkout are unavailable. Finance remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. Do not invent own collection/profit metrics or add expense edit/delete before the approved traceable correction policy exists.


## OWN-007 latest continuation — 2026-12-29

The expense-entry dialog now validates description and amount inline before dismissing, preserving user input on invalid values. Source commit: `cce950a15ba13c9f64695157d4adf78ccd5113ae`. No backend/database changes. Android build/JUnit/device checks remain NOT RUN because Android SDK/build execution is unavailable. Continue the active Finance module; do not switch modules. Safe UI/repository/controller hardening may continue, but do not fabricate own cash-collection or profit metrics, and do not add expense edit/delete/reversal until an approved traceable policy exists. Finance remains NOT VERIFIED / NOT ACCEPTED.


## Latest Finance continuation — 2026-12-29

Expense ledger now shows loaded-page and filtered-result totals, BDT values and localized timestamps; it does not claim the loaded-page total is the lifetime total. Controller test added for total calculations. Commits: `1dee1d40b012382db96beb7630821edf72bf8590`, `6ebe44d4e6c7200ca4840752b83d58632aea0b5a`, `84969af394dbfb2600fd22cc27d88da16a5b8933`. Android build/JUnit/device checks NOT RUN. Continue Finance only; no assumption-based collection/refund/reversal formulas. Finance remains NOT VERIFIED / NOT ACCEPTED.


## Latest OWN-007 Finance continuation — 2026-12-29

Added a read-only recent Own Business customer collection ledger alongside the expense ledger. Data is fetched through the authenticated Supabase gateway from `own_customer_collections`; RLS policy `own_customer_collections_finance_read` uses `private.can_manage_finance()`, and authenticated users have SELECT only. The UI labels the total as the recent 50 loaded collection records and keeps it separate from expense totals. No collection-write RPC, refund, reconciliation formula, expense edit/delete, or database change was introduced. Commits: `ad8ba8949f280351711d778653a137a623158ad7`, `7364edb414881232d666ede8c67db9b86d0fbfdc`, `d681fc93ba868bce7122fbbc460f3c22148bfadf`, `6211078ef0eb886a0cacb1d7aed4bef4b0632034`, `2fb40498daa3ee5439d2c1630e4c5335152fa2b3`, `040d1fbb84c5499dbbaf82f8a288efe60164669b`. Controller and repository tests changed but not run; Android build/device verification remains NOT RUN. Continue OWN-007 Finance until acceptance; first run Gradle/JUnit on an Android-capable runner, then implement only business-rule-approved collection/reconciliation operations. Do not claim Finance complete.
