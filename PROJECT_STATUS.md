# PROJECT STATUS

## Own Business monitoring dashboard update (2026-12-30)

- Refocused the Own Business dashboard on business monitoring only: live product and inventory metrics, product-status chart and Own order summary remain; dashboard-level management shortcuts were removed.
- Added a three-line management menu button at the upper-right of the Own Business workspace header. Product, stock, purchase, order, customer and Finance destinations are shown only when the current Admin principal has the corresponding permission; sector switch and sign-out remain available in the menu.
- Existing screen controllers and data sources were preserved. Source unit tests, Android lint and debug APK build passed in CI run 52721858738; device/runtime and live migration/RPC behavior remain NOT VERIFIED.


## 0. Current owner execution directive (2026-12-30)

- Delivery priority is maximum-speed implementation of the complete Admin App.
- Work one capability at a time, finish its approved and unblocked code scope, and move to the next dependency-ready capability without waiting on unrelated blockers.
- Routine unit tests, Android lint and debug APK builds are authorized and expected. GitHub Actions runs these as independent parallel jobs and retains test/lint reports and the APK artifact.
- Record only checks that actually passed. Device/runtime checks, live database migrations, production deployment, destructive data changes and APK publication remain separately approval- or environment-gated.
- Continue from the active tracker/checkpoint without repeating broad audits or sending tiny progress reports.
- Preserve backend security, sector separation, confirmed business rules, production data and approval boundaries.

**Last updated:** 2026-12-30  
**Target repository:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`  
**Write branch:** `main` only

## UI refresh checkpoint (2026-12-29)

- Refined the login brand area into a separate 116dp elevated navy card above the credentials card; the MM BAZAAR name now uses the existing gold accent for visibility. Authentication/session logic was untouched. Source remains NOT VERIFIED.
- Refined the login credentials card with content-driven height, 26dp top/bottom padding and 10dp elevation; removed the fixed 430dp minimum height so the card is not artificially stretched. Authentication/session logic remains unchanged and UI source is NOT VERIFIED.\n\n- Rebuilt the Admin sign-in screen with a branded dark gradient hero, clear Bengali copy, card-based credentials form, improved field styling, and visible secure-access messaging. Authentication/session logic and fail-closed access policy were preserved.\n- Rebuilt the first authenticated landing screen as a polished Admin dashboard with distinct Own Business, Supplier Business and Reseller Business cards plus permission-gated Admin Tools. Sector routing and authorization checks were preserved.\n- Source commits: `f3a639b74c2a8587ef6f86bbe6052007a5aafaf0` (login) and `9bfcc1f95d3c3fdb79ed97555f559f8cb202d106` (post-login dashboard).\n- UI source is **NOT VERIFIED**. Owner-directed focus is visual UI only; no business logic or database changes were made.\n\n## 1. Current project state

- Product target: one Android Admin App with three separately governed sectors:
  - **MM BAZAAR** — Own Business.
  - **MM BAZAAR (Supplier)** — Supplier Business.
  - **MM BAZAAR (Reseller)** — Reseller Business.
- Old Admin App is the Existing Functionality Reference Source, not the complete feature specification.
- Target architecture and approved feature plan define required scope.
- Development strategy is: reuse proven working features; correct/complete defective or incomplete features; newly develop all target-required capabilities absent from source.
- Android app structure and operational code slices now cover Dashboard, Own Products, Inventory, Purchases, Orders, Own Finance/collection history, Supplier profiles, Supplier Catalogue, Supplier Orders, Supplier Finance and Supplier operational overview. Each capability retains its own verification status. Source CI is now authorized; runtime/device and live-backend integration still require their own evidence.
- Recent supplier work added Android source, navigation, authenticated repository adapters and continuity documentation. No Supabase schema, RLS, migration or production data was changed.

## 2. Current feature and financial checkpoint

- Dashboard (OWN-001): **UI CODE COMPLETE / NOT VERIFIED**. Rebuilt the Own workspace landing page with a branded hero, compact actions, four live KPI cards (active products, stock units, stock valuation, zero-stock products), a data-driven active/inactive product chart, and a dedicated complete-Own-order summary panel. All figures use existing Own product, inventory and Own-attributed order repositories only; mixed/unclassified orders remain excluded. Stored order total is not Cash Received or Revenue. Customer counts, verified sales recognition, popular items and full financial analytics remain open. Stock valuation is sourced from the existing Own inventory snapshot. The order-summary RPC migration 20261229158000 remains unapplied, so order metrics may correctly show unavailable until the approved migration gate is cleared. Source unit tests, Android lint and debug APK build passed in CI run 52721858738; dashboard-specific device/runtime and pending live migration/RPC behavior remain NOT VERIFIED.
- Supplier Management: profile CRUD, isolated sector routing, supplier markup configuration, ResellHat API-key setup UI and server-side credential storage **CODE COMPLETE / NOT VERIFIED**. The approved Supabase project has the private credential table/RPCs applied; ResellHat API key is not yet configured. Agreement-dependent settlement configuration remains BLOCKED on verified supplier agreements.
- Supplier Catalogue (SUP-002): filters/search/sort, HTTPS image previews, CSV, 50-row paging, product visibility controls, ResellHat API-key setup and sync actions **CODE COMPLETE / NOT VERIFIED**. ResellHat Edge Function is deployed ACTIVE v3 in the approved Supabase project; its undefined-variable credential check and duplicate external-ID batch issue are fixed. Integration migrations `20261229160000`, `20261229160010`, and `20261229160020` are applied. Live database currently has 0 supplier profiles, 0 supplier products and no ResellHat API credential, so product import awaits Admin configuration of the ResellHat API key through Supplier Catalogue. Migration `20261229159500` (commercial pricing/delivery-charge contract) remains unapplied; order-time commercial snapshots and shared User App/Website checkout exposure remain incomplete.
- Orders: **CODE COMPLETE / NOT VERIFIED** for read-only list/detail/report; mutation workflows remain blocked by unsafe delete/refund semantics.
- Own customer collection history: **PARTIAL / NOT VERIFIED** for Finance-guarded read, search, CSV export, offset pagination and confirmation-gated append-only receipt recording. Both read and write RPCs accept only complete all-Own orders; mixed/unclassified receipts are excluded. Added request-level idempotency: an ambiguous submission can be retried with the same UUID/payload and returns the original receipt; mismatched reuse is rejected. Android retains the pending request in-process and exposes a guarded retry action. Migrations `20261229152000`, `20261229156000`, `20261229159300` and new idempotency migration `20261229159900` are not live-applied; the six-argument RPC is therefore source-only pending the production approval gate.
- OWN-005 Own Orders: **CODE COMPLETE / NOT VERIFIED (read-only slice)**. Dedicated queue uses canonical Own order projection, requires every item to be explicitly Own-owned, and now loads bounded 50-row pages with load-more, search, dynamic status filters, detail and CSV. Mixed, malformed, empty and unclassified baskets are excluded. Order lifecycle/refund/courier mutations remain blocked pending approved rules/contracts. Migrations `20261229153000` and `20261229159300` are not live-applied.
- OWN-006 Sales/Delivery: **PARTIAL / NOT VERIFIED**. Owner confirmed that MM BAZAAR is responsible for every order attributable to its own products, including fulfilment and delivery/courier workflow and related Own Business costs. Own Orders now reads complete all-Own baskets through product-ID attribution; mixed baskets remain excluded pending independent fulfilment and delivery/payment allocation contracts. Android detail/CSV exposes saved metadata only; current live order rows contain no courier metadata keys. Courier booking/status mutations, delivery provider/charge and mixed-basket payer allocation remain BLOCKED until guarded backend contracts and exact operational rules are available.
- Own Finance Summary: **PARTIAL / NOT VERIFIED** for separately displayed loaded customer collections, general expenses and actual delivery costs, plus append-only collection/delivery-cost entry. These remain separate ledgers and are not Profit or Cash Balance; full financial summary remains BLOCKED on sales/payment/refund/reconciliation contracts.
- Supplier recognition policy is approved and documented:
  - Delivered order + commission confirmed due = Earned Profit.
  - Unpaid earned commission = Supplier Receivable.
  - Actual remittance = Cash Received and reduces reconciled Receivable.
  - Remittance does not recognize the same profit again.
  - Supplier-collected COD is never MM BAZAAR Cash Received or Revenue.
- Supplier commission rate/calculation basis remains supplier-agreement/configuration-specific and must be verified.
- Refunds, returns, cancellation-after-delivery, settlement adjustments and disputes remain subject to verified contracts and explicit rules; unresolved cases are OPEN/BLOCKED.
- Reseller App/Website order intake and Admin queue are implemented; WhatsApp inbound intake remains absent. Customer collection events are append-only and Admin-recorded, but payment verification/reconciliation and retry idempotency are absent. RES-003/RES-004 are audited partial, not accepted.
- Reseller delivery charge scope/overrides and order-item snapshots exist, but per-product/per-order allocation semantics and carrier workflow are unresolved. Reseller payout eligibility can be configured, but no payable/payout ledger or transaction workflow exists. RES-005/RES-006 remain blocked; no formula, deduction or payout timing is inferred.
- Reseller settlement timing/deductions, refund allocation and fulfillment/courier responsibilities remain OPEN.

Recorded Dashboard source audit findings are retained as the current audit checkpoint. Do not repeat the same audit without changed/stale source/backend evidence or a specific implementation question. Dashboard implementation is scheduled as a normal feature according to app-wide dependencies; it does not gate Orders.

## 3. Permanent development strategy

For every logical capability/sub-capability:
1. Audit actual source code, behavior, callers, backend contracts, permissions and tests.
2. Classify as:
   - `EXISTING_AND_WORKING`;
   - `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`;
   - `MISSING_FROM_SOURCE`;
   - `DUPLICATE_OR_RETIREMENT_REVIEW` where overlap is evidenced.
3. Map source and target owner/path, backend/data ownership, dependencies and independence requirements.
4. Reuse, correct/complete or newly develop according to classification.
5. Migrate, test, regression-test and accept only with evidence.

A missing source feature remains required if present in Target scope. Do not blindly copy bugs or rewrite proven working code without a documented reason.

## 4. Latest strict Own Business isolation implementation (2026-12-29)

- Own Dashboard and Own Inventory use explicitly Own-owned product projections.
- Own product CRUD now targets canonical `own_business.products`; Own purchase and stock-adjustment code targets canonical `own_business.inventory_purchases` / `own_business.inventory_adjustments`. `public.products` is only a neutral storefront mirror. Migrations `20261229159000`–`20261229159200` are pending.
- Own Finance expenses use a dedicated own_business.expenses ledger contract; Own collection history is filtered to complete all-Own orders only.
- Own Orders now has a read-only product-ID-attributed queue, details, search, status filters and CSV. Mixed/unclassified baskets are excluded.
- Own Customers has a separate order-derived contact directory with search, pagination and CSV; it is not an identity master.
- Pending Own migrations 20261229150000 through 20261229159400 are not applied to live Supabase. No live schema/data changes were made. Source CI now passes (run 52721858738); live schema/RPC integration and device/runtime behavior remain NOT VERIFIED.

## 5. Documentation updated in this session

- `MASTER_INSTRUCTION.md` (repository root): present on Target `main`; canonical project-wide instruction created from the complete owner-supplied instruction and aligned to the permanent development strategy. The separate owner-supplied Project Source copy remains the original reference.
- `PROJECT_GUIDE.md`: consolidated source/target authority, classification, migration, independence, gate and Git controls.
- `docs/MASTER_ARCHITECTURE.md`: reorganized target architecture around three sectors, capability ownership, backend/financial/security boundaries and migration acceptance.
- `docs/BUSINESS_RULES.md`: consolidated confirmed sector rules, preserved all open reseller decisions and the approved supplier recognition policy.
- `docs/AGENT_HANDOFF.md`: reset to current repository rules, business invariants, gate state and next work.
- `FEATURE_TRACKER.md`: capability-level evidence schema and target capability map; source classifications remain NOT CLASSIFIED until audited.
- `docs/INDEPENDENCE_AUDIT.md`: capability-level ownership/boundary audit requirements and initial NOT VERIFIED register.
- `docs/FEATURE_MIGRATION_STRATEGY.md`: aligned detailed A/B/C reuse/correct/develop workflow and migration states.

All writes were made sequentially to Target `main`, using freshly fetched file SHA values. Each changed file was fetched again and its content compared with the intended content after the write.

## 5. Current capability statuses

- Dashboard: operational code complete; financial executive analytics blocked on canonical contract; runtime verification pending.
- Supplier Management: profile CRUD, isolated sector route and supplier markup percentage configuration code complete; secure API connection remains blocked on approved server-side contracts.
- Supplier Catalogue: read-only catalogue code complete; supplier API import/sync and pricing writes blocked on secure provider contract and approved pricing rules.
- Supplier Orders: read-only supplier-wise fulfillment queue, guarded WhatsApp handoff and bounded 50-order paging **CODE COMPLETE / NOT VERIFIED**; supplier tracking/status mutations remain blocked on approved transition policy and guarded write contract.
- Supplier Finance: guarded confirmation/remittance/allocation workflows and finance-RLS ledger reads code complete; no commission formula is calculated by the app; Supplier COD remains outside this ledger.
- Supplier COD/adjustments: blocked by absent live target tables/RPCs and unresolved delivery payer policy; no schema mutation performed.
- Core People/Permissions (CORE-003): Admin-only registered customer, guest order-contact and staff directories with search/pagination/CSV and role matrix **CODE COMPLETE / NOT VERIFIED**. Identity writes remain blocked by staff/customer overlap and missing safe Auth/RPC contracts.
- Core Activity/Alerts (CORE-004): Admin-only activity log and active Own/Supplier zero-stock alerts (stock <= 0 only) with CSV **CODE COMPLETE / NOT VERIFIED**. Generic push and unapproved alert thresholds remain blocked.
- Core Auth/Routing (CORE-001/002): Admin session and action-based sector routing **CODE COMPLETE / NOT VERIFIED**. Staff sign-in remains blocked by missing self-read RLS; Reseller remains disabled.
- Cross-sector overview (XSEC-001): Admin-only, separate Own/Supplier operational counts **CODE COMPLETE / NOT VERIFIED**; no cross-sector financial totals.
- Orders: read-only list/detail/report code complete; unsafe status/refund/delete mutations remain blocked.
- Other capability groups: source classification and detailed source-to-target mapping remain NOT AUDITED / NOT CLASSIFIED until current source/backend inspection.
- Reseller fulfillment and settlement: BLOCKED where unresolved business decisions are required.
- Application implementation: ongoing. Routine unit tests, lint and debug APK builds are authorized and run in parallel CI. Device/runtime and production integration remain unverified until evidence exists.

## 6. Verification

Performed:
- Confirmed repository-root `MASTER_INSTRUCTION.md` exists on Target `main` and read its complete contents.
- Read the complete owner-supplied `MASTER_INSTRUCTION.md` from Project Source before the documentation update.
- Read all seven mandatory Target documents before edits.
- Read existing `docs/FEATURE_MIGRATION_STRATEGY.md`.
- Fetched latest Target main content/blob SHA before each update.
- Wrote documentation files sequentially to Target main.
- Re-fetched each changed file and verified exact content equality.

Not performed:
- Android compilation/build.
- Unit, UI, integration, backend/API, permission or regression tests.
- APK build.
- Database/RPC/RLS/configuration changes or migration.
- Fresh source Admin App/User App/Website/backend audit during this documentation-only task.

## 7. Next approved work

1. SUP-005 COD, staff/customer identity writes, Own sales/delivery mutations and Reseller workflows remain blocked by absent contracts or unresolved owner policy; do not invent backend or business rules.
2. CORE-001/002/003/004 and XSEC-001 safe code slices are implemented and documented; all remain NOT VERIFIED under the owner instruction.
3. XSEC-002 integration/security/regression remains NOT AUDITED. Routine unit tests, lint and debug builds are authorized; inspect the next scoped capability and run CI. Production migrations, destructive operations and release publication remain approval-gated.
4. Continue only if a new safe code-only capability is identified from the tracker; do not repeat completed source audits.

## 8. Completion statement

This update establishes the permanent development strategy and aligns the project documents. It does **not** complete the Admin App, migrate application code or establish production readiness.


## Standing execution mode

The owner has authorized safe, non-destructive end-to-end app development to continue when instructed “কাজ চালিয়ে যাও” / “continue”. The next task is selected from the earliest incomplete, unblocked item in `FEATURE_TRACKER.md` and `docs/CONTINUOUS_EXECUTION_PLAN.md`. Verify previous work, implement and test authorized tasks, then update status, tracker and handoff. Do not ask the owner to repeatedly choose routine engineering steps. Production/destructive database changes, invented business policy, deployment/release, APK builds and writes outside Target `main` still require explicit approval.


## 9. Current continuation checkpoint — 2026-12-29

**Target main before this checkpoint:** `d97fd825884361cb94f4b2c0e0864ad29dbf14a1`.  
**Source Admin main audited read-only:** `61238507665b0f7abcc3828fe9992548359a946a`.

### Work completed in this checkpoint
- Re-read attached complete `MASTER_INSTRUCTION.md` and current Target mandatory documentation, including the newly mandatory `docs/CONTINUOUS_EXECUTION_PLAN.md` and `docs/FEATURE_MIGRATION_STRATEGY.md`.
- Re-fetched Target main and verified current status/tracker/handoff before resuming.
- Began a current source Admin Dashboard audit at code and SQL migration level.
- Classified `OWN-001 Dashboard` as `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`; recorded exact source paths/blob SHAs and initial issues in `FEATURE_TRACKER.md`.
- Recorded Dashboard aggregate-repository boundary evidence and unverified risks in `docs/INDEPENDENCE_AUDIT.md`.

### Current Dashboard audit observations
- Source Dashboard has lazy section-scoped dataset loading, per-section loading/error state, mutex-serialized refresh and table-event-based realtime refresh.
- Dashboard Sales Analytics correctly documents customer-payable as GMV-style, not MM BAZAAR cash revenue, and applies Dhaka timezone conversion for date grouping.
- Finance RPC's `supplier_collected` key represents supplier product sale value, not cash received by MM BAZAAR. One UI text currently calls the amount “সাপ্লায়ার থেকে সংগৃহীত”, which is semantically unsafe.
- Executive Overview binds period gross-profit to a view named `tvExecRevenue`; label/value semantics need correction after full view/layout trace.
- Dashboard refresh event list omits `supplier_settlement_adjustments`.
- Report Center date-range setup uses default Calendar timezone and requires Asia/Dhaka boundary verification.
- Supplier RPC migration computes markup from item sale/purchase-price snapshots; this is not sufficient proof that every supplier agreement uses that basis or that the migrations are deployed.

### Verification and limitations
- Read-only GitHub file fetches only; source repository was not modified.
- No Target application source exists in the fetched Target repository state; `settings.gradle.kts` is absent (404). README describes repository as architecture/migration destination.
- No Android build, unit/UI/integration tests, SQL execution, live RPC test, authenticated Admin permission test or financial source-record reconciliation was run.
- No backend/database/configuration or production data was changed.
- Dashboard is audited but not implemented/verified. It does not block Orders or other features.

### Next action
Stop repeating the Dashboard audit. Preserve the recorded findings. Establish the new Android app foundation from verified target architecture and repository constraints; continue capability-level source/integration mapping and implement the next ready feature. Orders may proceed when its own mapping and dependencies are ready; Dashboard is not a gate.


## 10. Owner-directed development strategy update — 2026-12-29

The owner explicitly instructed that the artificial Dashboard-first rule be removed. Target `MASTER_INSTRUCTION.md`, `PROJECT_GUIDE.md`, `docs/MASTER_ARCHITECTURE.md`, `docs/FEATURE_MIGRATION_STRATEGY.md` and `docs/CONTINUOUS_EXECUTION_PLAN.md` now use feature-driven, dependency-based delivery. Dashboard remains a required product capability with normal financial correctness and acceptance requirements, but it is not a gate for Orders or the rest of the app. Existing Dashboard audit evidence is retained; repeated audit-only work is not the next task. No app/backend code changed in this policy update.


## 11. Android foundation checkpoint — 2026-12-29

**Target main checkpoint:** `88f96a1a90e9afac00b202257503173a2f69dc7c` (this checkpoint will be amended by subsequent documentation commits).

Implemented initial Android project scaffold:
- Root Gradle settings/plugins/properties and Android `:app` module.
- Package/application ID `com.mmbazaar.admin`.
- Kotlin launcher `MainActivity` with a minimal Bengali bootstrap screen and system-bar inset handling.
- Manifest with INTERNET only, backup disabled and cleartext traffic disabled.
- Build baseline: AGP 8.10.0, Kotlin 2.2.10, compile/target SDK 36, min SDK 23, Java/Kotlin target 17.
- Exact scope and limitations: `docs/ANDROID_FOUNDATION.md`.

**Verification:** Source files were read back from Target main after each write. Local toolchain inspection found Java 21, no Gradle executable, and no Android SDK environment/path. Therefore Gradle sync/compile, lint, unit/UI/integration tests, install and runtime checks are NOT RUN. The project has no Gradle wrapper JAR/scripts; none were fabricated. No APK was built.

**Not implemented:** Authentication/session, Supabase client/repositories, roles/permissions, sector routing, Dashboard, Orders, other business features, database migrations or backend changes. The bootstrap screen explicitly does not simulate login or business access.

**Next:** Continue source-level audit/mapping of the existing Admin authentication/session and shell contracts, then inspect current backend Auth/RLS/API contracts read-only before implementing secure authentication. Do not expose business workspaces before backend authorization is established.


## 12. Authentication/session audit checkpoint — 2026-12-29

A partial read-only audit was completed for the old Admin authentication flow and live Supabase Auth-related schema/policies. Source paths and live findings are recorded in Section 10 of `FEATURE_TRACKER.md`. Key evidence: public.users and public.staff have RLS enabled; users/staff SELECT policies scope self-record access and Admin/authorized manager access; private role helper functions use SECURITY DEFINER with a fixed search_path and anon execution denied. Admin, manager and order_manager permissions are represented in the inspected helpers; product_manager needs feature-specific mapping.

Supabase Security Advisor currently reports warnings for disabled leaked-password protection, anonymous-access-policy lint, 5 anon-executable guest-order SECURITY DEFINER RPCs, 31 authenticated-executable public SECURITY DEFINER RPCs, and pg_net in public. These warnings need function-by-function/configuration review; they are not by themselves proof of an exploitable issue. Guest order compatibility must be preserved unless an approved alternative exists. No live security setting, schema, RPC or production data was changed.

No actual login, session refresh/revocation, biometric, RLS role matrix, RPC authorization, app build or runtime test was run. CORE-001 remains NOT VERIFIED. Next: inspect complete source auth dependencies and current relevant RPC bodies/grants, then design Target auth around minimal identity claims, session lifecycle and backend-enforced role/action permissions. Do not copy the source's broad `select=*` reads without evaluating data minimization and policy behavior.


## 13. Authentication contract follow-up — 2026-12-29

Expanded read-only source review covered the old Application composition root, auth domain/provider, ViewModel, login UI/manifest/dependencies, shared Supabase client, role model and shell navigation. The old client checks `users.is_blocked` and `staff.is_active`; it queries full user/staff rows although only a minimal identity projection is needed. Existing session presence is read locally, but server verification is subsequently performed before opening the shell. Biometric is only a local unlock gate around an existing server session, not a replacement for session validation.

Live schema confirms users and staff identity columns. Permission predicates are now clarified: `can_manage_products` = Admin/manager/product_manager; `can_manage_orders` and `can_manage_users` = Admin/manager/order_manager. The earlier note that product_manager required an entirely separate mapping is corrected: a product predicate exists.

Security finding requiring remediation review: `private.is_admin()` currently checks role='admin' but not `users.is_blocked`, unlike the old client's blocked-user check. Do not claim blocked Admin access is denied server-side. No live change was made. Public anon-executable guest-order token and order-tracking SECURITY DEFINER RPCs were inspected at signature/grant/body level; token/hash checks and rate limiting are present in reviewed paths. Preserve guest checkout and tracking compatibility; no grant or Auth setting changed.

No app implementation, login test, RPC mutation, RLS matrix test, build or runtime test was run. CORE-001 remains NOT VERIFIED. Next: finish per-RPC authorization/action matrix and shell gate mapping, then implement only the verified Target auth foundation; backend blocked-admin correction needs an approved, rollback-planned production change before that guarantee can be accepted.

## 14. OWN-005 Orders/customer-order audit checkpoint — 2026-12-29

Old Admin Orders UI/domain/data and live Supabase contracts were inspected read-only. Existing flows include search/status/payment/date/sort filters, bulk status updates, invoice, note, courier, refund, delete and supplier fulfillment. User App and Website share `place_order_with_guest_token`; the server reloads product price/stock, deducts stock at order creation, calculates checkout totals and stores supplier cost/identity snapshots while sanitizing those fields from public checkout responses.

Live orders RLS is enabled with customer-own read and guarded Admin/manager/order_manager access. `admin_get_orders`, status, refund, courier and supplier fulfillment RPCs were inspected. Two material migration blockers were found: `admin_delete_order` physically deletes order history, and refund approval only changes status/reverses stock/supplier billing without a payment-refund ledger. Also, status transition logic does not clearly prevent delivered/completed orders from later entering cancellation logic; supplier billing can fall back to current product cost when the stored snapshot is zero/missing. No live mutation was made.

Supplier fulfillment is embedded inside the old Orders feature but must have a single Supplier-sector owner in Target. The Orders screen's delivered total is not an accounting revenue source. Only a filter-policy unit test exists in inspected source; no integration, financial, authorization or runtime tests were run. OWN-005 is AUDITED (partial), not verified or implemented.

## 15. Authentication role/action boundary follow-up — 2026-12-29

Old Admin shell role map and live backend helper map are now cross-referenced. Admin gets all UI feature keys; Manager excludes activity/settings/staff; Order Manager gets orders/refunds/users/reviews/chats; Product Manager gets dropship/ownproducts/products/bundles/categories/banners/ads/coupons. Backend predicates align on product actions (Admin/manager/product_manager), order/user actions (Admin/manager/order_manager), and Admin-only settings. Some supplier accounting RPCs are postgres-only and cannot be called by the authenticated Android client.

Source UI bypass found: reseller-sector is always shown in SectionsFragment and MainActivity routes it without checking AdminAccessPolicy. It is only a placeholder today, but Target must fail closed before any reseller data/action is implemented. Source AdminRole.from falls back unknown values to Manager; Target must reject unknown role values.

Old SupabaseClient uses AES-GCM/Android Keystore storage and a refresh Mutex, consistent with the single-use refresh-token contract. This is source evidence, not a Target implementation or runtime proof. CORE-001 remains AUDITED (expanded partial) / NOT VERIFIED.

## 16. Own products and inventory audit checkpoint — 2026-12-29

Old Admin own-product editor/repository and inventory ledger modules were inspected alongside live table/RLS/trigger/RPC metadata. The live backend has physical `products`, `own_products` and `supplier_products` compatibility tables synchronized by a trigger. Own inventory purchase/adjustment ledgers are separate tables; direct table policies are Admin-only, while guarded RPCs allow product-role access.

Purchase RPC uses a weighted-average purchase_price update and records a purchase row. Adjustment RPC records before/after stock, reason and cost snapshot. However, old product editor/save paths also directly write stock and purchase_price, bypassing those ledgers. Target must separate catalogue metadata from inventory stock/cost writes. The summary classifies historic order items using the current product supplier_id rather than the order-time supplierId snapshot, creating historical sector reclassification risk. Product delete propagates across compatibility tables; JSON order item references are not protected by product FK. Image upload Edge Function verifies product permission, validates JPEG, converts to WebP and uses service role server-side.

No live writes, mirror-trigger tests, stock concurrency tests, cost reconciliation or app tests were run. OWN-002/003 and purchase-ledger portion of OWN-004 are AUDITED (partial), not verified.

## 17. Finance and expense audit checkpoint — 2026-12-29

Inspected old Finance UI/repository/policy/tests and live summary RPC/expenses schema/RLS. Current server formula separates Own sales/COGS, configured Supplier profit/remittance/due/delivery cost and generic expenses. `total_sales` is product-line GMV, not MM BAZAAR cash/revenue; supplier product cost is not treated as MM expense. Finance uses Asia/Dhaka for today/month. Expenses have only title/amount/by/time, are manager/Admin writable, and the old UI physically deletes them.

Critical attribution gap: live orders schema, `admin_get_orders()` and shared User App/Website checkout request have no source/order_source field. FinanceMetricsPolicy nevertheless expects those fields and defaults unknown values to App. App/Web channel totals are not reliable until source is captured at order creation and historical unknowns remain unattributed. No live mutation or financial reconciliation test was run. OWN-007 remains AUDITED (partial) / NOT VERIFIED.

## 18. Own sales/collection/delivery contract checkpoint — 2026-12-29

Cross-checked Admin order UI, User App/Website checkout and live orders schema/RPCs. Delivery stores courier/tracking metadata and status history. Payment fields are only method and transaction ID; no payment verification state, paid timestamp, own customer collection ledger, delivery cash receipt or refund payment ledger was found. Live schema includes own_customer_collections and own_refunds, plus courier_info on orders; however, no dedicated payment-verification, cash-settlement or delivery-cost ledger contract was found. Supplier COD settlement remains a separate Supplier-owned structure.

Do not infer that delivered means paid or that an entered TrxID is verified. OWN-006 is AUDITED (partial) / NOT VERIFIED; the collection/verification lifecycle remains unresolved and must not be fabricated.

## 19. Supplier Business audit checkpoint — 2026-12-29

Inspected old Supplier management/fulfillment/remittance source and live supplier schema/RLS/RPCs plus deployed ResellHat Edge Functions. The sync/backfill functions use manual auth checks despite verify_jwt=false, Vault-backed cron validation, HTTPS host allowlisting, bounded pagination, image validation and run/event logging. However the integration is hard-coded to one supplier, applies a configured markup rule, auto-reprices products when profit_percent changes, and defaults unknown new-product stock to 50. Supplier forms expose API credentials through select=* to product-role clients.

Supplier order flow only records manually entered supplier order IDs/status/tracking; it does not forward an order to supplier API. Per-supplier and legacy fulfillment tables coexist, while COD recording still checks the legacy table. Supplier remittance is aggregate per supplier, allows partial but rejects excess, and has no order allocation/status/dispute support. COD and adjustments RPCs are postgres-only with no Admin UI; delivery cost has no payer/advance field. Supplier deletion detaches products to Own before a separate delete that may fail due foreign-key restrictions.

No live mutation, sync, remittance or COD operation was run. No supplier secrets were queried. SUP-001..006 remain AUDITED (partial), not verified; financial implementation remains blocked on owner-confirmed settlement/delivery rules.

## 20. Reseller sector audit checkpoint — 2026-12-29

Old Admin ResellerSectorFragment is an empty placeholder with no data access. User App and Website contain no reseller implementation. Live backend has no reseller tables or RPCs, and no enforced reseller role/helper. The placeholder is currently exposed through a shell role-gate bypass, but no data operation exists.

The user-defined fixed base price, reseller-added margin snapshots, MM BAZAAR customer collection and separate reseller payable are requirements. Onboarding/approval, margin limits, payment verification, fulfillment/delivery responsibility, refund allocation, payout timing and deductions remain undefined. No reseller feature can be accepted until those contracts are decided. RES-001..004 are AUDITED (absent); RES-005/006 remain BLOCKED.

## 21. Staff, roles, activity logs and notifications audit — 2026-12-29

Old Admin staff UI creates Auth users through secondary signup, then separately inserts a staff row. Live Auth trigger also inserts every new Auth user into public.users as role=customer. CustomerRepository lists all role=customer rows; AuthRepository checks users.is_blocked before staff lookup. The manager/order_manager-authorized SECURITY DEFINER admin_set_user_blocked has no customer-only target guard, so a staff account can be blocked from the customer screen while staff.is_active remains true. This is a confirmed identity-boundary defect. Also, private.is_admin ignores users.is_blocked; has_staff_role treats null is_active as active; is_admin_or_staff accepts any active staff role.

Staff table RLS is Admin-only; the old UI supports manager/order_manager/product_manager and only name/role edits plus activation. Creation is two separate operations with no rollback. Activity logs have only action/by/time, are mutable by Admin, and reject non-Admin inserts; old client log writes are best-effort, so non-Admin actions are not reliably recorded. No generic push-notification tables or functions exist; ProductNotifications only shows in-app stock/category counts.

No live changes or runtime permission tests were run. CORE-002/003/004 remain AUDITED (partial) / NOT VERIFIED.
## 14. Target authorization implementation checkpoint — 2026-12-29

Added a bounded client-side authorization projection under `app/src/main/java/com/mmbazaar/admin/core/security/AdminAccessPolicy.kt`, a JUnit test suite, JUnit dependency and `docs/AUTHORIZATION_CONTRACT.md`. It strictly parses the four inspected roles, models Admin and Staff identities separately, denies unknown/null status, excludes customer-profile block state from staff identity, maps only verified backend role groups, and denies supplier-accounting/reseller actions pending verified client contracts.

Kotlin 1.9.0 standalone compilation succeeded and 18 executable policy assertions passed. JUnit tests were added but not run. Android Gradle build and runtime tests remain NOT RUN because Gradle and Android SDK are unavailable. No backend/database/production setting changed. CORE-001 overall remains AUDITED (partial) / NOT VERIFIED; this is not server-side authorization. Known live backend identity defects remain unresolved and require reviewed/approved migration before secure sign-in acceptance.

## 15. Authentication identity/session domain checkpoint — 2026-12-29

Target main now includes narrow Auth gateway/identity-data contracts, an Admin-vs-Staff identity resolver and a session coordinator for sign-in/restore/sign-out orchestration. Staff resolution ignores the legacy customer-profile users.is_blocked flag, requires explicit staff.is_active=true, rejects unknown roles, and denies ambiguous Admin+Staff identity. The coordinator does not publish an authenticated state until identity resolution succeeds and signs out denied identities. Added JUnit tests and updated docs/AUTHORIZATION_CONTRACT.md.

Verification: a local Kotlin 1.9.0 harness compiled equivalent domain/security source and passed 40 executable assertions. This does not establish byte-for-byte compilation of all repository files; JUnit suites were not run. No Gradle executable or Android SDK is available, so Android build/source compile and runtime tests are NOT RUN. Concrete Supabase adapter, secure token persistence/refresh, UI integration and coordinator concurrency serialization remain unimplemented. Live backend identity defects remain unresolved. No backend/database/production setting changed. CORE-001 remains NOT VERIFIED.

## 16. Session-token storage boundary — 2026-12-29

Added AdminSessionTokenStore.kt with a token model that redacts its string representation and a read/atomic-replace/clear storage port. Atomic replacement is required because Supabase refresh tokens rotate and are single-use. Added a JUnit token-redaction test. A local Kotlin 1.9.0 harness compiled equivalent auth/security source and passed 41 assertions. JUnit and Android Gradle tests remain NOT RUN. This is only a storage contract; Android Keystore persistence and concrete refresh handling remain unimplemented. No token was stored and no backend setting/database was changed.

## 17. Auth cancellation handling correction — 2026-12-29

AdminSessionCoordinator now propagates coroutine CancellationException instead of converting it to a generic auth failure or swallowing it during rejected-session cleanup. Added JUnit tests for cancellation during identity resolution and cleanup. A local Kotlin 1.9.0 harness passed 45 assertions against equivalent domain/security source. JUnit/Gradle/Android/backend tests remain NOT RUN. Coordinator concurrency serialization and Android lifecycle integration remain incomplete.

## 18. Exact live Auth/RPC predicate checkpoint — 2026-12-29

Read-only SQL fetched current definitions of the Admin/Staff role helpers, customer block RPC and Auth user trigger. Confirmed that private.is_admin omits users.is_blocked; private.has_staff_role treats NULL is_active as active; public.is_admin_or_staff accepts any active staff role; admin_set_user_blocked updates any users row by ID without customer-only or staff exclusion; and the Auth trigger inserts a customer-profile row for every Auth user. Schema confirms users.is_blocked and staff.is_active are nullable. Function privileges show anon cannot execute admin_set_user_blocked while authenticated can.

A safe remediation design is documented in docs/AUTHORIZATION_CONTRACT.md. No production database, schema, grant, Auth setting or data was changed. Supabase CLI is unavailable, so no generated migration was created; no migration was applied. Live changes remain approval-gated. CORE-001 remains NOT VERIFIED.


## 27. Android Keystore token storage implementation — 2026-12-29

Target `main` adds `AndroidKeystoreAdminSessionTokenStore` under the Auth boundary. It uses Android Keystore AES-256-GCM encryption and stores the entire rotating access/refresh pair plus expiry as one encrypted preference value. It surfaces commit/decryption/key errors and does not silently discard unreadable sessions. Synchronous preference commits require callers to use an IO dispatcher. The key lookup/creation path is synchronized within the process.

This is source implementation only. Android build, instrumentation/device encryption tests, process-death checks, key invalidation recovery and actual Supabase Auth/refresh are NOT RUN. Coordinator concurrency and lifecycle wiring remain pending. No Supabase/backend/database/production configuration or data changed. CORE-001 remains IN PROGRESS / NOT VERIFIED. The Project-provided attached `MASTER_INSTRUCTION.md` copy was not available as a readable mounted file in this session; the complete Target root `MASTER_INSTRUCTION.md` and other mandatory Target docs were read.


## 28. Concrete Supabase Auth adapter — 2026-12-29

Target `main` adds `core/auth/SupabaseAuthClient.kt`, an injected-config Supabase Auth and minimal identity adapter. It implements password sign-in, current-user server verification, sign-out, refresh-token rotation and minimal `users` / `staff` projections. The project URL and publishable key are constructor-injected; no credential is hard-coded. Network operations run on `Dispatchers.IO`, response size/timeouts are bounded, and a mutex serializes refresh/authenticated requests. `AdminSessionCoordinator` now serializes sign-in/restore/sign-out state transitions. Added `kotlinx-coroutines-core:1.10.2`.

**Not verified:** Gradle/Android compile, fake transport contract tests, live Auth/refresh, role/RLS matrix, Keystore device tests, UI lifecycle wiring and actual configuration injection. Current environment has Java 21 and kotlinc but no Gradle executable or Android SDK. No approved test backend configuration was supplied. No backend/database/production settings/data changed. CORE-001 remains IN PROGRESS / NOT VERIFIED. Business workspaces remain unavailable until backend authorization gaps and full integration are verified.


## 29. Auth composition root and configuration injection — 2026-12-29

Added `AdminApplication` composition root, registered it in the manifest, and configured Gradle BuildConfig injection from `MMBAZAAR_SUPABASE_URL` plus `MMBAZAAR_SUPABASE_PUBLISHABLE_KEY` Gradle properties/environment variables. No values are embedded in source. Missing config keeps Auth unavailable. Launcher status now reports configuration readiness without exposing business screens.

Source-level files were reread and verified on Target `main`. Gradle DSL evaluation, Android build, runtime, login UI, live Auth and RLS tests remain NOT RUN (no Gradle/Android SDK or approved test configuration). No backend/database/production changes. CORE-001 remains IN PROGRESS / NOT VERIFIED.


## 30. Admin sign-in UI and token IO safety — 2026-12-29

The launcher now contains a lifecycle-scoped email/password sign-in UI backed by the shared session coordinator. It restores/verifies an existing session and displays signed-out, resolving, access-denied, failure and missing-config states. An authenticated identity does not open any business workspace; those remain blocked pending backend authorization review and runtime permission evidence. The Activity cancels its coroutine scope on destroy.

Keystore and SharedPreferences operations now run on Dispatchers.IO. Auth sign-in/refresh token persistence failures trigger cleanup attempts rather than leaving a silently partial session.

All changed source files were reread and verified on Target `main`. Android compilation, UI/device/accessibility tests, real login, refresh, RLS and backend tests remain NOT RUN (no Gradle/Android SDK or approved test configuration). No backend/database/production changes. CORE-001 remains IN PROGRESS / NOT VERIFIED.


## 31. Auth contract and concurrency tests added — 2026-12-29

Added `SupabaseAuthClientTest.kt` for sign-in/token persistence, minimal identity query fields, refresh rotation, sign-out cleanup and HTTPS configuration. Added a concurrent sign-in/sign-out serialization regression test to `AdminAuthenticationDomainTest.kt`. Added `org.json:json:20240303` for JVM tests.

Attempted `gradle :app:testDebugUnitTest`: command unavailable (exit 127). `./gradlew` is absent (exit 1), and neither ANDROID_HOME nor ANDROID_SDK_ROOT is configured (exit 1). Local kotlinc is 1.9.0, while project plugin is Kotlin 2.2.10. Therefore tests and Android compilation remain NOT RUN. No backend/database/production changes. CORE-001 remains IN PROGRESS / NOT VERIFIED.

## 32. Auth restore retry-safety correction — 2026-12-29

Target main adds a correction to AdminSessionCoordinator.restoreSession(): transient failures during server session or identity lookup now produce Failed without signing out and deleting the stored refresh-token session. A confirmed identity denial still triggers cleanup; invalid refresh-token responses continue to be handled by the Supabase adapter. Added a regression test for retry preservation.

**Target commit:** the sequential code/test changes were committed to main and verified by rereading both files. A local Kotlin 1.9.0 coroutine harness for the equivalent coordinator/resolver/policy flow passed the targeted retry-preservation assertion. The repository JUnit suite and Android build were NOT RUN: no Gradle executable/wrapper or Android SDK is available. No backend/database/production change. CORE-001 remains IN PROGRESS / NOT VERIFIED.

## 33. Own Product domain foundation — 2026-12-29

Added the first bounded OWN-002 target implementation slice: OwnProduct domain model, pure OwnProductPolicy normalization/validation and four JVM test cases. Product domain excludes stock and purchase-cost mutation so Inventory/Purchases remain the only intended owners of those operations. Source reference: old Admin main 61238507665b0f7abcc3828fe9992548359a946a, recorded OWN-002 audit.

This is not a complete product feature. Repository/API mapping, editor/list UI, category/image integration, authorization and RLS, test execution and regression remain pending. Gradle/JUnit/Android build not run because Gradle and Android SDK are unavailable. No backend/database/production changes. OWN-002 remains IN PROGRESS / NOT VERIFIED.


## 34. Owner-directed execution cadence — 2026-12-29

The owner has requested larger, coherent implementation batches and shorter, less frequent progress reports. Future sessions must avoid stopping after tiny code edits or repeating long audits. Group safe dependency-ready feature work end-to-end (domain, data/repository, use cases, UI/state, permissions and tests), then continue to the next unblocked batch. Reuse current evidence and inspect only what the next implementation decision requires. Mandatory documentation, Git SHA checks, backend/security verification, business rules and test evidence remain unchanged. Detailed evidence stays in repository docs; chat reports are milestone-only and concise.

Next batch: continue OWN-002 Own Product data/repository integration only against verified backend contracts. The application remains incomplete; no new implementation or test result is claimed by this cadence update.


## 35. OWN-002 repository/data implementation checkpoint — 2026-12-29

Implemented the Own Product repository contract and Supabase data adapter against the live canonical `public.own_products` table. Added a shared authenticated REST gateway implemented by the existing serialized Supabase Auth client, so product features do not read or persist raw tokens and do not create a second Supabase client. Wired the repository in the single application composition root.

The adapter reads a narrow product projection with Range pagination and supports create, metadata update and active-state update. It does not expose hard delete, stock adjustment or purchase-cost mutation. New product creation explicitly sets initial stock to zero to override the live legacy table default of 50; subsequent stock/cost changes remain Inventory/Purchases-owned. Backend RLS is the server-side authority: `own_products_admin_all` requires `private.can_manage_products()`. Live schema/policy/grants/trigger evidence was read-only; no database or production changes.

Added repository fake-gateway tests and an Authenticated REST gateway test. All changed files were reread and exact content verified on Target main. Tests and Android build remain NOT RUN because Gradle/wrapper and Android SDK are unavailable. No authenticated live product mutation was run. OWN-002 remains IN PROGRESS / NOT VERIFIED. Remaining: actual JUnit/Android compile, UI/ViewModel, category validation, image upload contract, permission/error-state integration and regression tests.


## 36. Latest continuation checkpoint — Own Product presentation and category contract

Target `main` now includes a partial OWN-002 batch:
- Active product category projection from `public.categories` under its public SELECT policy.
- Own Product presentation controller with search, create/edit, validation, save, activation and loading/error/permission-denied/success state.
- Native Android catalogue UI component with product list, search, editor and active-category picker.
- Added controller and category contract test source; hardened duplicate action handling and cancellation cleanup.

The UI component is not registered or routed from the launcher. Business workspaces remain closed because live backend identity/authorization defects are unresolved. This is source implementation, not a usable or accepted product screen.

Read-only backend check: categories schema and public SELECT policy were inspected. `admin-image-upload` Edge Function v4 is active with JWT verification and a server-side `admin_can_manage_products()` check; its implementation accepts JPEG Base64 and returns public WebP/AVIF URLs. No upload or function invocation was performed. Image selection/upload integration remains pending.

All Target writes were sequentially targeted to `main`; each changed file was reread and exact content verified. No backend/database/production changes. Tests and Android compilation NOT RUN because Gradle/wrapper and Android SDK are unavailable. OWN-002 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. The Admin App is not complete.

## 12. Own Product image upload batch — 2026-12-29

Implemented a partial OWN-002 image-upload adapter and presentation path on Target `main`. The deployed `admin-image-upload` Edge Function v4 was inspected read-only: ACTIVE, JWT verification enabled, caller-scoped `admin_can_manage_products()`, JPEG Base64 request, decoded 5 MiB limit, and original/WebP/AVIF public storage outputs.

Target now has an upload result contract, injectable Base64 encoder, authenticated function adapter, response URL/path validation, controller upload state, catalogue view selection callback and deterministic tests. The returned WebP URL is placed in the current draft; the adapter does not write the product row, inventory or cost.

No live function invocation, storage/database mutation, migration or deployment. JUnit/Gradle/Android build and runtime permission tests were NOT RUN. Activity Result picker registration, safe URI reading, EXIF orientation, downsampling/compression, host wiring and orphan-object cleanup remain pending. OWN-002 is still IN PROGRESS / NOT VERIFIED. See `docs/OWN_PRODUCT_IMAGE_UPLOAD_CONTRACT.md`.

**Target main checkpoint:** `189461cdb4556296a1fee707db232657e4154c3e` (the current implementation/documentation batch was committed sequentially to `main`; the final note commit may advance this SHA).

## 37. Own Product bounded image processor — 2026-12-29

Added `OwnProductImageContentReader` to convert a host-provided Android URI into a correctly oriented JPEG payload compatible with the deployed image-upload contract. Source bytes are capped at 25 MiB; image decoding checks dimensions first and downsamples to at most 2048 px; EXIF rotation and mirroring are applied; JPEG compression iterates until output is at most 5 MiB or fails safely. Added AndroidX ExifInterface 1.4.1.

This is a reusable processing component only. It does not register a picker, request storage permission, upload, or expose the product feature through the launcher. Host wiring remains blocked by the unresolved backend identity/authorization remediation and business workspace access boundary. No orphan-object cleanup behavior was invented.

Verification: files and dependency were reread after Target-main writes. Gradle/JUnit/Android compile, device tests, EXIF fixtures and low-memory runtime checks NOT RUN because Gradle/wrapper and Android SDK are unavailable. No backend/database/storage mutation. OWN-002 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. The Admin App is not complete.


## 38. Own Inventory implementation checkpoint — 2026-12-29

Implemented the OWN-003 stock projection/adjustment slice on Target `main`: protected own_products reads, current product count/stock units/stock value projection, guarded stock-adjustment RPC adapter, controller state and serialized adjustments with authoritative reload after mutation, native inventory view, and domain/adapter/controller test source. Inventory owns current stock and adjustments only. It does not own purchase entry.

Target deliberately does not call the legacy inventory summary RPC because its historical purchase/adjustment and sales/COGS/gross-profit fields use current product ownership and can change historical attribution after reclassification. Current stock value is calculated from the protected current own_products projection only. No live RPC or stock mutation occurred. The component is not routed while server-side identity/authorization defects remain unresolved. Standalone kotlinc domain smoke harness passed 11 assertions across Inventory adjustment and Purchases validation/rounding; this is not the repository JUnit suite or Android build. Gradle/JUnit/Android/device tests NOT RUN because Gradle/wrapper and Android SDK are unavailable. No backend/database/storage/production changes and no APK build. OWN-003 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

## 39. Own Purchases implementation checkpoint — 2026-12-29

Implemented a separate OWN-004 Purchases owner on Target `main`: request/validation domain contract, authenticated purchase RPC adapter, controller with narrow OwnProductDirectory/search and purchase state, native purchase-entry UI, shared Auth composition and domain/adapter/controller test source.

Read-only live inspection confirmed `admin_record_own_product_purchase` checks `private.can_manage_products()`, locks the Own product, increments stock, calculates weighted-average purchase_price rounded to two decimals and writes `own_inventory_purchases`. Unit cost >= 0 is accepted; ledger precision is numeric(12,2) and total_cost numeric(14,2). Target preserves required vendor-name validation from source, allows zero cost, rounds HALF_UP to two decimals and checks bounds. No live purchase RPC was invoked.

Historical purchase totals/lists remain hidden because the existing summary RPC filters records by current product owner. The existing purchase RPC has no idempotency key; the controller prevents concurrent duplicate taps and does not auto-retry, but ambiguous timeout reconciliation remains an acceptance gap. The purchase UI is not routed while server-side auth/authorization defects remain. Gradle/JUnit/Android/device tests NOT RUN due missing Gradle/wrapper and Android SDK. No backend/database/production changes and no APK build. OWN-004 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

## 14. Own Purchase ambiguous-response safety batch — 2026-12-29

**Target main implementation:** purchase adapter now maps network I/O failures/timeouts, HTTP 5xx and unusable successful RPC responses to an explicit unknown-outcome exception. Purchases controller blocks further submissions for the lifetime of the controller after that exception; the UI warns to reconcile purchase/stock ledger before retrying and disables the action. Added controller regression test source for rejecting a second submit.

**Safety limitation:** this is in-memory client-side mitigation only, not durable across process restart. Coroutine cancellation is also rethrown while marking the operation outcome unknown, because cancellation may occur after the server commits. The live purchase RPC has no idempotency key/reconciliation token. No server-side guarantee against duplicate posting exists; do not retry an ambiguous operation until the canonical purchase and stock records are reconciled. Server-side idempotency/reconciliation remains unresolved.

**Files changed:** purchase domain contract, Supabase purchase adapter, purchase controller, purchase view, controller test, purchase implementation contract, feature tracker, project status and handoff/independence notes.

**Verification:** each Target file was fetched from latest main before write, updated sequentially using its current blob SHA, then fetched again and checked for the intended content. No Gradle executable, wrapper or Android SDK is available in this environment; JUnit, Android compilation, UI/device tests and live RPC tests are NOT RUN. No backend/database/production changes and no APK build. OWN-004 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

## 15. OWN-005 read-only Own Orders slice — 2026-12-29

Target main now contains the first bounded Own Orders slice: read-only order projection, search/status filtering, authenticated RPC adapter with 500-row pagination, controller, native list view, adapter/controller test source and shared-Auth application composition. The component is not routed and exposes no mutation actions.

Live read-only function-definition inspection confirmed public.admin_get_orders() returns the documented order projection and checks private.can_manage_orders(). The RPC returns orders.* including source/order_source; Android now exposes both raw attribution fields, but sector ownership mapping remains OPEN until actual source values and their approved meaning are confirmed. Customer total_amount is labelled only as order total; no revenue, cash-received or payment-confirmation inference. Supplier fulfillment remains Supplier-owned. No status mutation, refund, physical delete, note write, courier or fulfillment action.

A standalone kotlinc smoke harness for equivalent Own Orders domain/controller logic passed five assertions covering load, search, status filtering and 403 denial; this is not the repository JUnit suite or full Android source compile. Adapter/controller JUnit, Android compile, UI/device and authenticated live RPC tests NOT RUN; no Gradle executable/wrapper or Android SDK is available. No backend/database/production changes and no APK build. OWN-005 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; full migration remains blocked on auth/authorization remediation and unsafe delete/refund/transition semantics. See docs/OWN_ORDERS_READ_ONLY_IMPLEMENTATION_CONTRACT.md.

## Latest continuation update — Own Orders detail slice

Added a read-only order detail dialog to the existing Own Orders list component. It displays only fields already present in the verified admin_get_orders projection and explicitly distinguishes order total/payment method from actual payment collection. No mutation, refund, delete, status transition, supplier fulfillment or source-channel attribution was added.

Target main commit: c6067428004ae4135982e7c3c3536e1469129132. UI remains unrouted pending authentication/server authorization remediation. Android/JUnit/UI tests NOT RUN; no Gradle executable/wrapper or Android SDK is available in this environment. No backend/database/production change. OWN-005 remains IN PROGRESS, NOT VERIFIED and NOT ACCEPTED.


## 7. Latest Own Orders detail batch — 2026-12-29

Target `main` now maps the source-verified `items` and `status_history` JSON projections into the Own Orders read-only detail dialog. Item name, quantity, size and colour are shown; status and timestamp history are shown. Internal purchase-price, supplier identifiers and actor identity are deliberately excluded. No new backend call, mutation, payment inference, channel attribution or supplier workflow was added. The UI remains unrouted pending server-side authorization remediation and runtime role verification. Repository JUnit/Android build/UI/device tests remain NOT RUN; no backend/database change or APK build. OWN-005 remains MIGRATED (partial), NOT VERIFIED and NOT ACCEPTED.


## 16. Supabase transport redirect hardening — 2026-12-29

Target Auth transport now disables automatic HTTP redirects before setting the Authorization bearer token and publishable-key headers. This avoids automatic credential-bearing redirect requests; 3xx responses fail through the normal Supabase HTTP error path. Added a fake-connection test source for the redirect setting and header behavior.

Changed files: `app/src/main/java/com/mmbazaar/admin/core/auth/SupabaseAuthClient.kt`, `app/src/test/java/com/mmbazaar/admin/core/auth/SupabaseAuthClientTest.kt`. Target main commit: `8f680fcc5fc85f2c7f324765b4a938a462a29f9b`. Both files were reread and exact content verified after sequential writes. JUnit/Gradle/Android build and runtime tests NOT RUN because Gradle executable/wrapper and Android SDK are unavailable. No backend/database/production change, live network call or APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED.

## 17. Authenticated REST header ownership hardening — 2026-12-29

The shared Auth gateway now rejects feature-provided Authorization, apikey, Host, Proxy-Authorization and Cookie headers case-insensitively before sending a request. Feature adapters can continue to supply non-security headers (for example Range and Prefer) but cannot override the session bearer token, publishable key or request host. Added a focused JUnit test source for rejection/no network call.

Target main commit: `9e091bbb59dead4285d8f8ae7b856053f0e97891`. JUnit/Gradle/Android build NOT RUN because Gradle/wrapper and Android SDK are unavailable. No live network call or backend/database/production change. CORE-001 remains IN PROGRESS / NOT VERIFIED.

**Toolchain check for this batch:** `gradle :app:testDebugUnitTest` was attempted and returned exit 127 (`gradle: command not found`); `./gradlew` is absent; `ANDROID_HOME` and `ANDROID_SDK_ROOT` are unset. A separate temporary Kotlin/JDK probe of the fake `HttpURLConnection` redirect/header behavior compiled and passed 4 assertions; this is not the repository JUnit suite or Android compilation.

## 18. CORE-001 role/action permission regression batch — 2026-12-29

Added two test-source cases covering the full client role/action matrix for Admin, Manager, Order Manager and Product Manager, plus fail-closed handling for null, blocked/unknown-block, inactive/unknown-active and blank-ID principals. Supplier-accounting and reseller actions remain denied to all current client roles because their mobile authorization contract is not established.

**Test run:** standalone Kotlin/JDK harness against the current `AdminAccessPolicy` logic compiled and passed 80 assertions. This is a focused policy smoke test only, not repository JUnit, Android build or live RLS/API verification. Repository JUnit remains NOT RUN (no Gradle executable/wrapper or Android SDK). No backend/database/production changes. Target main test commit: `71cc4fae060d61d298dc9826770682c3a04ef239`. CORE-001 remains IN PROGRESS / NOT VERIFIED; live server `private.is_admin()` blocked-Admin enforcement defect is still unresolved.

## 19. Supabase configuration origin hardening — 2026-12-29

Target Auth configuration now parses the configured URL and requires HTTPS, a non-empty host, no embedded user credentials, no query/fragment, and no non-root path or surrounding whitespace. This constrains the authenticated transport base URL to a credential-free project origin. Added unit-test source for valid and invalid origin cases.

**Test run:** standalone Kotlin/JDK harness passed 7 URL-origin validation assertions. This does not replace repository JUnit, Android build or live Supabase verification; those remain NOT RUN (Gradle/wrapper and Android SDK unavailable). No backend/database/production changes. Target main code/test commits: `415ee86672af324c683975fc7a854ec759ffab36`, `61809590f3ff52a1df0f4fe5dd4dc1d8d962fb90`.

## Build repair retained; premature routing removed — 2026-12-29

**Retained safe changes:** compile fixes in MainActivity/token store/product repository and test source; `kotlinx-coroutines-android`; Gradle Wrapper 8.11.1; malformed Supabase build configuration now fails closed to the configuration-missing screen; purchase 4xx rejection is distinguished from ambiguous 5xx/network outcomes; stock adjustment retry is blocked until reload after uncertain outcomes; inactive/unlisted product category is preserved during edit. Associated regression test source remains.

**Removed:** the unauthorized `.github/workflows/android-checks.yml`; premature post-sign-in Own Business routing and shell/session classes; routing-only BusinessPage test. The secure sign-in-only screen is restored. Products, Inventory, Purchases and Orders remain unrouted until server-side identity/authorization defects are fixed and verified. No backend/database/production changes.

**Historical test evidence:** the pre-cleanup GitHub Actions run reported 88 unit tests and lint successful. This does not verify the cleanup commit. No APK was built. Cleanup-specific Gradle/JUnit/lint rerun remains NOT RUN at this checkpoint.

## Latest continuation — OWN-005 malformed order-total guard (2026-12-29)

Corrected `SupabaseOwnOrderRepository` so missing/null/non-numeric `total_amount` no longer silently becomes `0`. Invalid financial snapshots now fail the read with a clear parsing error; valid numeric values are retained. Added a regression test source for malformed numeric text. This prevents misleading zero-value order display and does not reinterpret order total as cash collection or revenue.

Target commits: `9d14eb9e283ce33c93bddc1a4c70bc856b2d1cdd` and `d7f8a7a3cec2f0b4455206124a22b15f9c8c6dbb`. The Gradle Wrapper files are present on Target main, but repository tests were NOT RUN: this runtime has no local checkout, outbound GitHub network resolution fails, and Android SDK variables are unset. No backend/database/production changes and no APK build. OWN-005 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

## Latest continuation — Own Orders identity/pagination safeguards (2026-12-29)

Expanded the read-only Own Orders adapter's fail-closed parsing: missing/blank order IDs now reject the malformed response rather than silently omit a row; missing/null/non-numeric `total_amount` also rejects the response rather than displaying zero. Added regression test source for all these cases and 501-row pagination across the 500-row Range boundary. Exact expected ranges are asserted as `0-499` then `500-999`.

Target commits: `55f107c888560bb2c67f0ea7023fc4de67265683` and `c3a3581c4c62f1607b7a30b4f61967c0e01177b8`. Runtime check: Java 21 exists; Gradle executable, local `gradlew`/wrapper JAR and Android SDK are absent from this runtime. Repository JUnit/Android build NOT RUN. No backend/database/production change and no APK build. OWN-005 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; the component remains unrouted pending server authorization remediation.


## 14. Own Orders pagination integrity — 2026-12-29

Implemented duplicate order-ID detection in the canonical read-only Own Orders adapter. Repeated IDs across pages now fail closed instead of silently inflating the displayed order set. Added a regression test source for a duplicate on the second page after a full 500-row first page.

Target `main` implementation commits: `b81a9865e4462198ec09ec758d7462634faaf242`; test commit: `1d42baeb75c6d3ac51953d7e61bf14fbbef3b908`.

Changed scope is limited to Own Orders read parsing and its test. No backend/database/production change. Test source has not been executed; Gradle/wrapper and Android SDK are unavailable. OWN-005 remains IN PROGRESS / NOT VERIFIED. The Admin App is not complete.


## 20. CORE-001 token lifetime validation — 2026-12-29

Hardened SupabaseAuthClient.parseTokens: token responses now require a positive relative lifetime or a future absolute expiry; relative expiry addition is overflow-checked. Invalid/expired token responses are rejected before local session persistence. Added fake-transport regression test source for missing, zero and expired expiry values.

Target commits: 380a940bcba6549a33a7bc89bf28b98bdf58a5c4 (implementation), 6da1a3af029ae80815a0a200372a95320954a989 (test). Source and test were reread and verified after writes. JUnit/Gradle/Android build NOT RUN; no Gradle executable or Android SDK is available. No backend/database/production change, live Auth request or APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED. Business workspace remains closed pending server-side authorization remediation and verification.


## Latest continuation — Supabase token presence validation (2026-12-29)

Hardened the shared Auth token parser to reject blank/missing access and refresh tokens before session persistence. Added regression test source for empty access-token and whitespace-only refresh-token payloads.

Target `main` commits: implementation `62df5c8339633466b42b558c00708516cd8cc173`; test `f907c715ce78c98c853fb94c28a32830b11945b5`. Source/test files were reread after each write and the new guards/test were confirmed. JUnit/Gradle/Android compilation and runtime tests NOT RUN; live Auth/RLS tests NOT RUN. No backend/database/production changes and no APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED; business workspaces remain closed pending server-side authorization remediation and verification.


## CORE-001 token expiry integer validation — 2026-12-29

The shared Supabase Auth token parser now accepts `expires_at` and `expires_in` only as non-negative integral JSON numbers representable by a signed 64-bit integer. Fractional, quoted-string, missing, zero-lifetime, expired and out-of-range values fail closed before token persistence. Added regression test-source cases for fractional, string and overflow expiry values. This tightens response parsing only; it does not change the Supabase backend or live authorization.

Target commits: implementation 0dc8c82995e43fd77357857d5692300649d19290; tests e99e9799c50c89a6c30a8b11469ff7d10a2a3be0. Both files were fetched before their sequential writes and reread with exact content equality. Repository JUnit/Gradle/Android compile and runtime tests remain NOT RUN; no supported Android toolchain is available in this execution environment. No backend/database/production change and no APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. The live blocked-Admin server predicate issue remains unresolved; business workspaces remain closed.

## Shared Supabase backend transition — 2026-12-29

Owner confirmed `bxffcrmelmrtircrmipp` as the final shared backend target for all three apps. Current read-only check: project `ACTIVE_HEALTHY`, PostgreSQL 17.12, `eu-west-1`; no app tables in `public/private`, no migration history and no Edge Functions. Security Advisor shows two grants warnings for `public.rls_auto_enable()`; no security or schema mutation was made.

The old Admin App, User App and Website source configurations still point to former project `xayxwilczioscmldqxxj`. Target Admin reads URL/publishable key from build properties/environment and has not yet been configured. The former project is not visible in the connected account and a project-detail request returned permission denied. The old Admin repo has 31 incremental migrations but no complete baseline schema dump was identified in the inspected migration/SQL directories. Therefore table creation and migration replay are BLOCKED until the owner provides read-only access to the former project or a schema-only SQL export. Do not fabricate tables or replay incremental migrations onto an empty database.

No database/table/RPC/RLS/Edge Function changes, no application config changes, no source repository writes and no deployment were performed. The app remains incomplete and the new backend is not yet integrated.

## Fresh backend rebuild authorization — 2026-12-29

Owner clarified that the former Supabase project was intentionally deleted. Do not request former-project access or its export again. Rebuild the backend from verified source evidence in the read-only Admin App, User App, Website, Target contracts and approved business rules. The owner confirmed `bxffcrmelmrtircrmipp` as the final shared backend and explicitly instructed that its required tables and backend components be recreated.

The new project was verified empty of application tables and migration history before setup. First applied backend hardening migration: `20261229030401_harden_rls_event_trigger_function_acl`. Verification confirmed the existing `ensure_rls` event trigger remains enabled; `anon` and `authenticated` cannot execute `public.rls_auto_enable()`; Security Advisor security findings returned none after the change. This is the only backend change so far. No application tables, business RPCs, Edge Functions, storage buckets, Auth users, customer records or financial data have yet been recreated.

**Rebuild rule:** reconstruct a clean baseline schema and then add reviewed, ordered migrations for each capability. Do not replay legacy incremental migrations blindly: several depend on pre-existing tables/functions and some early supplier COD calculations were later superseded by the approved delivered-order-item markup/receivable policy. Preserve useful source behavior, but implement the latest approved business rules and enforce RLS/permissions server-side. Keep app cutover pending until the shared schema, RPCs, storage, Edge Functions and all three app callers are mapped and tested.

## Fresh Supabase backend implementation batch 1 — 2026-12-29

Owner confirmed the old Supabase project was intentionally deleted and directed a fresh rebuild on `bxffcrmelmrtircrmipp`. Do not request old project access/export again. The new backend now has a clean baseline plus feature-ledger migrations. Live verification found 42 public tables and RLS enabled on all 42. The schema includes core customer/catalogue/order/admin tables, chat, catalog studio, own inventory and collection/refund records, supplier fulfillment and separated earned-profit/receivable/remittance/delivery-expense ledgers, and reseller order-time snapshots/collection/potential payable/payout records.

Storage buckets created: public-read `product-images` (5 MB; JPEG/PNG/WebP/AVIF) and private `chat-attachments` (25 MB; approved document/media MIME types). `admin-image-upload` Edge Function is ACTIVE with JWT verification enabled. Security Advisor security checks returned no findings after privilege hardening. Direct anonymous purchase-cost and order reads are denied. Admin product RPCs and sensitive mutation RPCs use role-checked private implementations; blocked users do not receive admin/staff permissions.

The database is still empty of app users, profiles, suppliers, products and orders. No application cutover has occurred. Product CRUD, public checkout/order/review/search RPCs, Admin order actions, secure supplier API credential storage, ResellHat sync/backfill, and full integration are still pending. Reseller payable recognition/payout remains policy-dependent and has not been automated. No customer/financial data was created or imported.

Tests/evidence: applied migration history verified; table/RLS counts, grants, function security mode, storage bucket policies and Security Advisor security check inspected. Edge Function is deployed but not runtime-tested. Android build/Gradle/JUnit/device/APK tests were NOT RUN. App is incomplete.

## 16. Live Auth/RLS contract recheck — 2026-12-29

Fresh read-only Supabase inspection corrected the stale blocked-Admin finding: `private.current_admin_role()` checks `users.is_blocked`, and `private.is_admin()` delegates to it. Current product/order/user role predicates use the same resolver. The Admin identity contract can proceed to authenticated testing; no live security change was made.

A separate Staff login blocker is confirmed: `public.staff` has only the Admin/manager-authorized `staff_admin_all` policy and no self-read policy, but Target Auth reads the current user's own staff row. Non-Admin staff cannot resolve their identity under this contract. Staff login remains BLOCKED pending owner approval of a narrow self-read RLS policy and subsequent positive/negative tests. No database or app data was changed. No authenticated runtime test was run.


## 17. Own Business workspace integration — 2026-12-29

Added an Admin-only authenticated workspace route and connected existing Own Products, Inventory, Purchases and read-only Orders presentation/controller/repository slices. Product image picking uses the platform document picker and bounded image reader without requesting broad storage permission. Only a server-resolved AdminAccount passing both product/order client action checks enters the workspace; the workspace rechecks identity and each action. Staff/Supplier/Reseller remain unavailable. Orders remain read-only; order totals are not treated as cash/revenue.

Target main implementation commits: workspace `685a9a932db9dd1dbc123a7350cc59999fe015fa`; auth route `a67afb568a4b6f084204c7f8c447f2cc08389597`; manifest `1c3fb10bbb0bb5c6254b4f61eadc7ace6bd2a73a`; explicit Intent import `2efbcc42dd9e60b0b35603cd0b1f7d7b385ef7e5`. All changed files were fetched after each sequential write and content-verified.

No backend/database/production data changed. `java -version` confirms Java 21; `gradle` is absent and no Android SDK is configured. Build, lint, JUnit, UI, device and authenticated integration tests are NOT RUN. Workspace integration is source-migrated but NOT VERIFIED / NOT ACCEPTED. The uploaded `AGENT_CONTINUATION_MASTER.md` was fully read from its mounted file; the separate owner-attached `MASTER_INSTRUCTION.md` attachment could not be parsed in this session. Target root `MASTER_INSTRUCTION.md` was read.


## Continuation verification correction — 2026-12-29

A fresh Target `main` inspection corrected the earlier toolchain note: the repository DOES contain `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` and `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.11.1). The execution container has Java 21 but no installed Gradle executable and no Android SDK / ANDROID_HOME / ANDROID_SDK_ROOT. Therefore the wrapper is available in the repository, but Gradle sync/compile, lint and Android/JUnit tasks remain NOT RUN; no APK was built. Earlier statements that the repository had no wrapper are stale and superseded by this check.

Read-only live Supabase recheck of owner-approved project `bxffcrmelmrtircrmipp`: project `ACTIVE_HEALTHY`, PostgreSQL 17.12; 19 applied migration records; 42 public tables with RLS enabled; Edge Function `admin-image-upload` ACTIVE with JWT verification; current Supabase issue checks returned no findings (security/performance/health checks complete). No Auth users or business rows were created and no backend mutation was performed. The current public/private function inventory contains product READ and inventory purchase/adjustment operations but no product create/update/delete RPCs. Own Product create/edit/active-state controls must not be treated as backend-integrated until the mutation contract is implemented and tested. Supplier/Reseller policy-dependent operations remain governed by the approved open decisions.


## 27. OWN-002 guarded product CRUD integration — 2026-12-29

Target main now routes Own Product reads through admin_get_own_products and create/update/active toggle through admin_save_own_product and admin_set_own_product_active. The live backend migration own_product_catalogue_write_rpcs is applied. Private write implementations enforce private.can_manage_products(); public RPC wrappers are SECURITY INVOKER; anonymous execute is denied and authenticated execute is granted. Product write contracts exclude stock and purchase cost; Inventory/Purchases retain those fields. Live products/categories are still empty.

Supabase issue checks: no findings; security/performance/health checks completed. Android compile, JUnit, UI/device and authenticated RPC allow/deny tests were NOT RUN because no local checkout/Android SDK/usable Gradle execution is available. OWN-002 is source/backend-integrated but NOT VERIFIED / NOT ACCEPTED. No app customer or financial data was created; no APK built. Target commits: 73f9cd7837c62e0ffa0514fb42420be4e4574b58, cb85fff6657140ad43f0707e5488eabaa3fa3563, 2382a7e23bac7db038bded20d008fdf1d6713790, 99843f69ed532fb18d8216b2c26c7635a5ecf19c.


## 28. OWN-003 inventory projection RPC alignment — 2026-12-29

Fixed another stale endpoint: Own Inventory no longer reads the removed own_products view. It now reads through admin_get_own_products, the guarded canonical Own catalogue RPC, while retaining the existing inventory-owned stock adjustment RPC. Updated the repository contract test. Target commits: 63ee7cd3b2d4b797d982851978fd1a50e73d0fee and 497038548193d731d48fbbacec1956329698fc71. JUnit/Gradle/Android compilation and authenticated runtime tests NOT RUN; OWN-003 remains NOT VERIFIED / NOT ACCEPTED.

## 29. Owner-approved execution efficiency policy — 2026-12-29

The owner approved an implementation-first cadence to address slow progress and repeated work. Use coherent end-to-end batches, approximately 80/20 implementation-to-focused-verification/documentation as a planning guide, and milestone-based reporting. Before starting a task, check its existing tracker ID, current code, latest commits and handoff; do not redo already delivered work. Reuse audit/test evidence until relevant code, backend, configuration or dependencies change. Repeat only the affected checks. Run focused tests during implementation and consolidated applicable regression at batch boundaries, while retaining all risk-required security, Auth/RLS, permission, financial and integration checks. Continue the next unblocked batch where practical and update project records once per meaningful batch. No acceptance or safety requirement is weakened.


## 30. OWN-007 Finance/expense audit and fresh backend checkpoint — 2026-12-29

Inspected the old Admin Finance repository/domain/ViewModel/UI and the current Target Android tree. OWN-007 is now classified `EXISTING_BUT_INCORRECT_OR_INCOMPLETE` and AUDITED. Source supports paginated expense listing, add, delete, search, finance metrics and best-effort activity logging. Target has no Finance/Expenses implementation or MANAGE_FINANCE action. Live `public.expenses` schema is `id,title,amount,by,created_at,created_by`, with RLS enabled and policy `private.can_manage_finance()`; the current predicate allows only Admin and Manager. There is no expense-specific RPC and the table has zero rows. The old hard-delete action must not be migrated without an approved reversal/adjustment contract because posted financial history must remain traceable. Next implementation batch: add the explicit finance permission aligned to the verified Admin/Manager backend predicate, then migrate safe expense list/add behavior and tests; keep delete/reversal blocked until a traceable policy exists.

Fresh Supabase state: owner-approved project `bxffcrmelmrtircrmipp` is `ACTIVE_HEALTHY`; applied migration history contains 20 migrations (including `own_product_catalogue_write_rpcs`); one active Edge Function `admin-image-upload` has JWT verification enabled. Supabase security/performance/health checks report complete. The all-severity issue result contains 61 informational unused-index findings; no warning/critical finding was returned in this check. These unused-index notices are not grounds for deletion in an empty, newly rebuilt database. No database mutation or data creation occurred.

No Android source was changed in this checkpoint. Gradle wrapper exists in Target, but this environment has no Android SDK and no usable local checkout/build execution; Android compile, lint, JUnit and device tests remain NOT RUN. OWN-007 remains AUDITED, not migrated/verified/accepted.

## 31. Finance permission foundation — 2026-12-29

Implemented the first OWN-007 code slice: added `MANAGE_FINANCE` to the client permission model, allowing only Admin and Manager, matching the verified live backend predicate `private.can_manage_finance()`. Added unit-test assertions that Manager/Admin are allowed and Order Manager/Product Manager are denied. Target main commits: `0a4f76fb6f153abbd4dccf2ac6591d47403e3781` (policy), `c91e2e07bfe66cc35a2c9bb4a9945642858ae2d7` (tests). Files were re-fetched and exact content verified. JUnit was NOT RUN; Android SDK/build environment is unavailable. This is only the permission foundation; no Finance/Expenses UI/repository or backend changes were made. RLS remains authoritative.


## 32. Own Business Finance/Expenses implementation slice — 2026-12-29

Target main now contains an integrated first Finance/Expenses slice. It has a Finance navigation entry inside Own Business, Admin/Manager client gate, authenticated PostgREST repository, newest-first 50-row paging, expense search, add-expense validation and actor attribution (`by` and `created_by`), plus immutable historical expense display. No delete, supplier finance or reseller finance behavior was added. Added repository/controller tests, including RLS 403 handling and protection against duplicate POST when refresh fails after a successful insert.

Implementation files:
- `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/domain/OwnExpense.kt`
- `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/data/SupabaseOwnExpenseRepository.kt`
- `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceController.kt`
- `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/presentation/OwnFinanceView.kt`
- `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt`
- `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`
- Finance repository/controller tests under `app/src/test/java/com/mmbazaar/admin/feature/ownbusiness/finance/`.

All changed files were re-fetched and content-verified. Build and JUnit remain NOT RUN due to unavailable Android SDK/build execution. No Supabase writes/migrations were run. Status: IMPLEMENTED_PENDING_BUILD_AND_RUNTIME_VERIFICATION; not claimed complete or production-ready.

## 33. Finance navigation usability — 2026-12-29

Adjusted the Own Business navigation to use a horizontal scroll container with fixed-width tab buttons, preventing the five feature tabs (including Finance) from being compressed or clipped on narrow screens. Target main commit: `429fe5064357739a17ac7ab4f4147e6ee8f889ca`. Android build/device verification remains NOT RUN because the Android SDK/build environment is unavailable.


## 34. OWN-007 Finance hardening and live-contract boundary — 2026-12-29

Continued the existing Own Business Finance module. Expense creation now fails closed if the authenticated actor ID is missing; both `by` and `created_by` use the resolved actor ID, with no synthetic fallback. Added a no-request test for missing identity, corrected the controller test timestamp fixture to the String domain type, and improved load-more visibility/disabled states.

Live Supabase read-only evidence: `public.expenses` has `id,title,amount,by,created_at,created_by`, authenticated ALL RLS policy via `private.can_manage_finance()`, and currently zero rows. No Own Business finance-summary RPC exists in the current function inventory. The existing own inventory summary reports delivered Own-product GMV/COGS/gross profit, not verified cash received. Own customer payment collection/refund ownership and trustworthy channel attribution remain absent/unverified. Therefore no net profit, cash revenue, App/Web split or paid collection figure is being fabricated. No Supabase migration or data mutation was made.

Commits: `8585e7247b7c81755534e6dd4a93f24980431423`, `c7e6ed2940bf87e007b33602055ee49e02f7689a`, `6fbb48a3eea983bad8fdf47c2b0089385d4e34f5`, `ddc17e295302d545eeef879968a1a426761de0ef`. Android Gradle/JUnit/build/runtime checks remain NOT RUN because this environment lacks Android SDK/build execution. OWN-007 remains IN PROGRESS, NOT VERIFIED and NOT ACCEPTED; remaining work is the verified finance metric/collection contract, traceable expense correction policy and applicable Android tests.


## 35. OWN-007 Finance regression-test repair and pagination coverage — 2026-12-29

Repaired malformed Finance repository regression-test source and corrected JSON body assertions. Added invalid pagination-bound coverage, simplified expense actor attribution to the required authenticated ID, replaced the stale controller test timestamp fixture with the String domain type, and added a 51-row pagination test covering append and end-of-list behavior. Target main commits: `bbe7ea0420ed154acf4491617efd74dda873407f`, `8dbbc5c5750285e2a9dd16ca3629268df717c4d4`, `37e97ca4f9a3b2971d9afc969ed3521edcc4bfce`, `12991dcdf296e178cd99f13df8587189248005dd`. Changed files were re-fetched and content-verified. No Supabase/database mutation. JUnit/Gradle/Android checks remain NOT RUN because the environment has no Android SDK/build execution. Finance remains IN PROGRESS, NOT VERIFIED and NOT ACCEPTED; metric/collection contract, expense correction policy and runtime verification remain open.


## 36. OWN-007 Finance form and feedback hardening — 2026-12-29

The Finance expense view now disables add while loading/saving, preserves successful-save messaging when list refresh fails, distinguishes no ledger entries from no search matches, and caps the description input at the repository's 240-character limit. Main commit: `b1600e0ce647d9a3ed224a9dcd8c6f0861e9aee4`; source readback verified. No Supabase mutation. Android UI/build tests remain NOT RUN due to missing Android SDK/build execution. Finance remains IN PROGRESS, NOT VERIFIED and NOT ACCEPTED.

## OWN-007 Finance regression hardening — 2026-12-29

Added controller coverage proving a second expense submission and concurrent reload are ignored while the first write is in flight. Expanded repository coverage for blank/overlong descriptions, amounts exceeding two decimal places, and propagation of denied expense inserts. Commits: `fd55fc8813cc62f24ac1ac4272c287760abe6ec6`, `36f0a810c4282ec5ba22389a7552dab67c5413c9`. Both test files were re-fetched and exact-content verified. These tests have not been executed: Android SDK/build execution remains unavailable, and no push-triggered workflow run was returned for the latest commit. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; approved finance collection/metric semantics, traceable correction policy, and Android/JUnit runtime verification remain open. No Supabase mutation.


## 37. OWN-007 Finance keyset pagination batch — 2026-12-29

Own Business expense paging now uses a stable `created_at DESC, id DESC` keyset cursor rather than offsets. This prevents newly inserted expenses from shifting page offsets and creating duplicate/missing rows during pagination. The cursor uses the live-verified non-null `expenses.created_at timestamptz` and `expenses.id text` columns; each request remains bounded to 50 rows. Finance search and count labels now explicitly describe the loaded subset.

Target main commits: `8118d68b1abc21801ccfcfd6a0fd3aec079ffe1b`, `97b22d640106d4c987d798ea6ce75100a30a70ed`, `57d15773a306a9acefa0951a203bff0fca656bf6`, `0952dfe9fde98cc6cb721c51d147f2160424e908`, `c846a1c9098377586d2fab71e38698ef4d7cde95`, `c49c9ccb645ace179519fdb8a67a5a3fe8f24b4b`. Isolated Kotlin/JDK coroutine smoke harness passed cursor progression, 50+1 append and end-of-list checks. Full repository JUnit/Gradle/Android UI/runtime and authenticated live backend tests remain NOT RUN; no Android SDK or local Target checkout is available. No Supabase schema/data change. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; financial metric/collection semantics and traceable expense correction policy remain open.


## OWN-007 expense form validation checkpoint — 2026-12-29

Improved the existing Own Business expense entry dialog: invalid description/amount input now receives inline field feedback and the dialog stays open, preventing loss of entered values; valid input continues through the existing authenticated save path. Commit: `cce950a15ba13c9f64695157d4adf78ccd5113ae`. No Supabase/database/data changes. Android build, JUnit and device/UI checks remain NOT RUN due to unavailable Android SDK/build execution. Finance remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. The outstanding policy-dependent finance summary/collection contract and traceable expense correction/reversal policy remain unresolved; do not invent them. 


## Finance expense ledger progress — 2026-12-29

Added loaded-page and filtered expense totals, Bangla-locale BDT display and localized timestamps. The UI labels the total as loaded records to avoid falsely implying it is the lifetime total. Added a controller test for loaded/filtered totals. Commits: `1dee1d40b012382db96beb7630821edf72bf8590`, `6ebe44d4e6c7200ca4840752b83d58632aea0b5a`, `84969af394dbfb2600fd22cc27d88da16a5b8933`. Build/JUnit/device verification remains NOT RUN. Finance remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## OWN-007 Own Business collection ledger continuation — 2026-12-29

Added a read-only recent customer collection ledger to the Finance feature. The authenticated repository reads the existing `own_customer_collections` table (latest 50 records); the controller keeps collection totals separate from expense totals; the UI shows order ID, amount, method, transaction reference, timestamp and note. This is a display of recorded collections only, not a claim of total order receivables or lifetime collections. The live Supabase project already has RLS enabled, the `own_customer_collections_finance_read` policy bound to `private.can_manage_finance()`, and authenticated SELECT only; no database/schema/data mutation was made. Commits: `ad8ba8949f280351711d778653a137a623158ad7`, `7364edb414881232d666ede8c67db9b86d0fbfdc`, `d681fc93ba868bce7122fbbc460f3c22148bfadf`, `6211078ef0eb886a0cacb1d7aed4bef4b0632034`, `2fb40498daa3ee5439d2c1630e4c5335152fa2b3`, `040d1fbb84c5499dbbaf82f8a288efe60164669b`. Controller tests were updated but NOT EXECUTED; Gradle/Android build and UI/device verification remain NOT RUN because no Android SDK/build runner is available. Finance remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. Next: run full build/tests in an Android-capable runner, inspect and finish approved Own Business collection/reconciliation behavior without inventing write policy, then complete Finance acceptance before switching modules.


## 10. Code-first continuation — Own Business Dashboard

Implemented and connected the operational Dashboard:
- Added Dashboard snapshot/domain projection, controller and native Android view.
- Connected Dashboard to the Own Business workspace as the initial screen, with refresh and shortcuts to Orders and Products.
- Reused existing authenticated Orders and Products repositories; no new backend tables/RPCs or production data changes.
- Clearly labels all-status customer order totals as GMV-style order value, not Cash Received, recognized Revenue or Profit.

Remaining Dashboard code: executive financial analytics, approved date-range reporting and exports, plus any additional canonical metrics whose data contract is confirmed. Status remains CODE IN PROGRESS / NOT VERIFIED. Tests/builds were not run per owner instruction.


### OWN-001 Dashboard sector-isolation correction (2026-12-29)

The previous all-orders dashboard projection is superseded. Current Own Dashboard reads only the Own product directory and displays active/inactive/total Own products. All order-derived counts, customer counts, GMV, popular items, recent orders and order CSV were removed because admin_get_orders returns all Admin-managed sectors without confirmed Own/Supplier/Reseller attribution. Own-only order metrics remain BLOCKED until a verified backend ownership contract exists. Catalogue-only dashboard slice: CODE COMPLETE / NOT VERIFIED.


### OWN-002 Products code continuation

Added richer product cards (selling/previous price, category, brand, description, image-attached state), expanded search across product metadata, category and active/inactive filters, and two-decimal price validation. Existing guarded RPC and image upload integration retained. Remaining: actual image preview and remaining catalogue/editor polish. Status CODE IN PROGRESS / NOT VERIFIED; no tests/builds run per owner instruction.


### OWN-002 Products — CODE COMPLETE / NOT VERIFIED

Completed catalogue UI and code scope: list, search across metadata/category, category and active/inactive filters, create/edit, guarded active toggle, category assignment, product metadata, secure HTTPS image previews, bounded image selection/compression/upload and two-decimal currency validation. Catalogue writes remain guarded RPC-only; stock and purchase cost are excluded. Verification is intentionally not run under current owner instruction.


### OWN-003 Inventory — CODE COMPLETE / NOT VERIFIED

Inventory now includes current own stock and stock value, guarded stock adjustment, and purchase/adjustment history via the deployed `admin_get_own_inventory_summary` RPC. History is searchable and includes adjustment stock-before/after, unit cost snapshot, vendor, invoice, note/reason and timestamp. CSV history sharing added. Financial summary fields in the RPC are intentionally ignored. No tests/builds run per owner instruction.


### OWN-004 Purchases — CODE COMPLETE / NOT VERIFIED

Purchase entry, validation and guarded purchase RPC remain in place. Added recent purchase history from the deployed inventory summary RPC (maximum 100 rows), search across product/vendor/invoice/note, post-write history refresh, purchase detail cards and CSV export. The guarded purchase RPC remains the only stock and weighted-average cost writer. No edit/delete of immutable ledger records. No tests/builds run per owner instruction.


### OWN-005 Orders — sector attribution blocker (2026-12-29)

The previous read-only all-orders list is no longer exposed in Own Business. The Own Orders screen now fails closed because admin_get_orders returns all Admin-managed sectors and source/order_source ownership mapping is not confirmed. Existing adapter/domain code is retained but is not presented as Own-owned data. Own Orders display remains BLOCKED until a verified Own-only query/ownership contract and action authorization are available.


### OWN-006 Sales, Collections and Delivery

Own customer collection ledger now has separate search by order/method/reference/note and CSV export. The screen still clearly limits totals to the latest 50 records. Payment-channel attribution, collection write/reconciliation, delivery payer and delivery-cost allocation remain blocked on confirmed business/backend contracts. No sales revenue or cash is inferred from order totals. Collection read/search/export slice CODE COMPLETE / NOT VERIFIED; full capability BLOCKED in remaining sub-capabilities.


### OWN-007 Finance approved ledger slice — CODE COMPLETE / NOT VERIFIED

Expense ledger remains paginated/searchable with guarded expense entry; added CSV export of currently loaded expenses. Own customer collections remain a separate latest-50 ledger with separate search and CSV export. No expense deletion/edit/reversal, collection mutation, profit/revenue or cash summary invented. Those sub-capabilities remain blocked on approved financial contracts. No tests/builds run per owner instruction.


## 12. Supplier Business separation and profile-management checkpoint — 2026-12-29

- Added a post-authentication business-sector selector with separate Own Business and Supplier Business entry routes.
- Supplier Business is no longer linked from the Own Business navigation; Own Business now provides a sector-switch action back to the global selector.
- Supplier profile list/search/create/edit remains connected through the shared authenticated Supabase gateway and existing `suppliers` table RLS. No database/schema/policy or production data was changed.
- Supplier profile management and sector navigation code: **CODE COMPLETE / NOT VERIFIED**.
- Secure supplier API credential storage/connection execution remains **BLOCKED** until an existing server-side secret/API contract is confirmed. Commission, pricing, settlement and automation remain read-only; no business formula was invented.
- Changed application files: `BusinessSectorActivity.kt` (new), `MainActivity.kt`, `OwnBusinessWorkspaceActivity.kt`, `AndroidManifest.xml`.
- No tests, lint, build, device checks, APK, SQL or live runtime verification were run, per current code-first instruction.



## 18. Latest code delivery checkpoint — 2026-12-29

### Implemented in Target main
- SUP-002 Supplier Catalogue: read-only supplier catalogue, filters/search/sort, HTTPS image preview and CSV export.
- SUP-003 Supplier Orders: supplier-wise queue, tracking view, filters/search, CSV export and guarded user-initiated WhatsApp handoff. Only order-time supplier ownership snapshots are used; no current-catalogue fallback. Re-forwarding is blocked for already-tracked or terminal customer orders.
- SUP-004 Supplier Finance: confirmed earned-profit ledger, actual remittance recording, explicit partial allocations, receivable calculation from allocations and separate prepaid delivery expense view. No commission formula is inferred.
- SUP-006 Supplier overview: non-financial supplier/profile/product/stock/order operational counts.
- CORE-001/002: Admin session route and action-based sector navigation. Staff self-read remains blocked by live RLS; Reseller stays disabled.
- CORE-003: Admin-only registered customer, guest-order contact and staff directories, role/action matrix, pagination/search and CSV. Identity mutations remain blocked.
- CORE-004: Admin-only read-only activity log and active Own/Supplier zero-stock alerts. No push or low-stock threshold invented.
- XSEC-001: Admin-only Global Operational Overview with Own and Supplier metrics kept separate and no financial aggregation.

### Important blockers
- Supplier API import/sync, supplier price changes, supplier fulfillment status writes and COD settlement/adjustments.
- Staff login until a safe staff self-read RLS policy is approved; customer block/unblock and staff lifecycle/role changes until safe guarded Auth/RPC contracts exist.
- Own sales recognition/delivery mutations and Reseller workflows until source mapping, backend ownership and business policies are confirmed.
- XSEC-002 verification remains paused. No build, test, lint, device check or APK was run in this batch, per owner instruction. All new code is NOT VERIFIED.

### Backend safety
No Supabase schema, RLS, migration, production data, Auth user or business ledger was changed by this batch. All reads/writes use existing authenticated feature repositories and guarded RPCs. Changes were committed sequentially to Target `main`; no branch was created.


### OWN-001 Own Dashboard inventory expansion — 2026-12-29

Dashboard now loads the Own product directory and the existing guarded Own inventory snapshot in parallel. It displays active/inactive/total Own products, total stock units and products with zero or negative stock. It does not invent a low-stock threshold or expose order-derived, Supplier or Reseller figures. Code status: **CODE COMPLETE / NOT VERIFIED**. No tests/builds run per owner instruction.


### Own Purchases screen correction — 2026-12-29

Corrected `OwnPurchaseView.render` scope so purchase history/error/empty states render within the screen render method. Existing purchase RPC, duplicate-submit protection for unknown outcomes and history projection remain unchanged. **NOT VERIFIED**; no build/tests run.

### Own Finance source correction — 2026-12-29

Removed the duplicate CSV helper declaration that would conflict in `OwnFinanceView` and corrected Finance Summary line-break rendering. Existing expense and collection exports remain limited to loaded records; no profit/cash balance inference or backend changes. **NOT VERIFIED**; no build/tests run.

## Reseller model owner decision — 2026-12-29

The owner has now confirmed the end-to-end Reseller model. Admin Reseller selects/publishes products to the MM BAZAAR Reseller App and Website; products may originate from Own Business or Supplier Business, retaining source ownership. Own/Supplier model provides the authoritative base price; reseller applies a percentage markup and publishes the resulting customer price. Orders from Reseller App, Reseller Website and MM BAZAAR WhatsApp enter the separate Admin Reseller queue with reseller/source attribution. MM BAZAAR Reseller model delivers and collects customer payment; reseller bears delivery charge at order time. MM BAZAAR retains its predetermined base price and pays the remaining reseller amount by bKash, Nagad or cash.

Binding detailed rules are in docs/BUSINESS_RULES.md sections 4–6. Implementation has not yet been updated by this decision alone. Reseller module remains NOT IMPLEMENTED until source-price contracts, product publication, reseller identity/order intake, collection, delivery-charge and payout contracts are mapped. Percentage scope and min/max, exact delivery amount/scope, and payout eligibility timing are not owner-blocking questions: the Admin Reseller model must expose settings for Admin to configure them. Until saved, dependent actions must fail closed. Deductions, refunds and partial reconciliation still require explicit policy/configuration. No backend/schema/data mutation was made as part of this owner-rule update.

## 12. LATEST OWNER ARCHITECTURE DECISION — STRICT INDEPENDENCE (2026-12-29)

Owner confirmed that the three business models must be completely independent at code, data and function level. This is a binding target and supersedes earlier architecture descriptions that allowed shared sector business implementations.

- Code: separate feature roots, screens, navigation, state, domain/use cases, validators, business services, repositories, data sources, API/RPC contracts and settings.
- Data: separate own_business, supplier_business and reseller_business namespaces with independent tables/records, functions/RPCs, triggers, RLS/grants and audit records in approved Supabase project bxffcrmelmrtircrmipp.
- Functions: no cross-model business calls, shared calculations, shared ledgers or shared mutable business state.
- Shared: neutral auth/session, app shell, generic UI primitives and non-business utilities only.
- Integration: explicit versioned and auditable contracts/events only; no direct cross-model table access.
- Acceptance: code dependency, data/RLS, function ownership and failure isolation evidence required. Existing code/data must be preserved; destructive production changes require approval.

Status: owner requirement and documentation updated; implementation is not yet proven to meet strict isolation. Existing Own/Supplier code must be aligned safely and Reseller must be implemented as an independent model. Do not mark any model fully independent based on screens or package names alone.


## Reseller independent policy foundation — 2026-12-29

Implemented the first code/data/function-isolated Reseller slice:
- Added independent Kotlin feature root `feature/resellerbusiness/policy` with its own domain model, validator, Supabase repository, controller and settings UI.
- Added dedicated `ResellerBusinessActivity`; registered it in the Android manifest and enabled the Reseller entry for Admin-only policy settings.
- Added independent database namespace `reseller_business` and RLS-enabled `policy_settings` table in approved Supabase project `bxffcrmelmrtircrmipp`.
- Added private Admin-guarded RPC implementations and public PostgREST wrappers for reading/saving pricing, delivery and payout policy sections.
- Pricing settings include min/max/default markup and scope. Delivery settings include per-product/per-order scope and configured default amount. Payout settings include eligibility event and waiting days. Each section has its own configured flag; unconfigured sections remain blocked.
- Migration `20261229100000_reseller_isolated_policy_settings.sql` was applied successfully. Database objects were confirmed present.
- No existing public reseller tables, data, Own/Supplier data, or other model functions were moved or deleted.

Status: Reseller policy settings slice **CODE IMPLEMENTED / DATABASE MIGRATION APPLIED / NOT VERIFIED**. No build, tests, lint or device checks run per owner instruction. The complete Reseller model is NOT complete. Remaining work includes independent reseller catalogue/publication and source-product integration contracts, reseller profiles, order intake, order lifecycle, fulfilment, customer collections, payable/payout ledgers, reports and full permission/failure-isolation evidence. Existing Own and Supplier implementation boundaries also remain to be progressively aligned with the strict isolation requirement.


## 2026-12-29 — Reseller catalogue foundation
- Added an isolated `reseller_business.catalogue_products` store and Admin-only RPCs for reading/saving Reseller catalogue snapshots.
- Added Android Reseller catalogue domain, Supabase repository, controller and UI; wired it into the Reseller workspace beside policy settings.
- Catalogue records preserve source sector, source product ID, supplier attribution, source revision, source base price, markup, calculated customer price and delivery override. Source-sector tables/repositories are not accessed by the Reseller feature.
- Publication is fail-closed until Reseller pricing and delivery policies are configured. Backend enforces configured markup range and global/per-product scope.
- Supabase migration `20261229110000_reseller_isolated_catalogue.sql` and policy enforcement migration `20261229111000_reseller_catalogue_policy_enforcement.sql` applied to approved project `bxffcrmelmrtircrmipp`.
- This is a catalogue-management foundation, not a completed source-feed integration or full Reseller module. Source products currently enter through the explicit versioned snapshot contract; automated Own/Supplier feed adapters, reseller profiles, order intake, fulfilment, collection, payouts and reports remain outstanding. No build/test/lint/device verification was run per owner instruction.


## 2026-12-29 — Reseller source catalogue integration
- Added a neutral `ResellerSourceCatalogueSync` adapter that reads Own and Supplier products through their existing guarded catalogue RPC projections and writes versioned snapshots only into the Reseller-owned catalogue RPC.
- Own source base price uses the Own catalogue `price`; Supplier source base price uses `purchase_price`. Source sector, product ID, supplier ID/product ID, source revision, timestamp and raw source-price provenance are retained.
- Added a dedicated backend snapshot-sync RPC. Refreshing source product details preserves Reseller-owned markup, delivery override and publication choices; new source products enter as drafts.
- Source products marked inactive are synced as inactive and their Reseller publication is automatically disabled. Source removal/deletion reconciliation remains pending because no authoritative deletion contract is available.
- Added an Admin UI action to sync Own + Supplier source catalogues. No cross-sector repository/domain dependency was introduced.
- Migrations `20261229112000_reseller_source_snapshot_sync.sql` and `20261229113000_reseller_source_deactivation_guard.sql` applied to approved Supabase project. Full downstream App/Website publication is still not implemented.

## Reseller profile management implementation
- Added isolated `reseller_business.resellers` identity records and append-only `reseller_status_history` audit records.
- Added Admin-only authenticated RPCs `admin_get_reseller_profiles` and `admin_save_reseller_profile`; direct table access remains revoked and RLS enabled.
- Added Android Reseller profile management screen with profile creation and approval/activation/suspension/rejection actions, wired through its own repository/controller.
- Profile records are independent from Own Business and Supplier Business. Payout account credentials/details are intentionally not stored in this profile foundation.
- Remaining: profile editing UX/history display, reseller-side account onboarding/auth linking, product eligibility editor, external catalogue publication, and Reseller order intake/fulfilment/settlement.
- Follow-up: added profile edit selection from the Reseller list and preserved form contents during save.


## Reseller Business implementation checkpoint — catalogue eligibility and profiles (2026-12-29)

Implemented a substantial Reseller Admin capability batch on Target `main`:

- Catalogue management now supports searching existing Own/Supplier source snapshots, editing Reseller-controlled metadata/markup/delivery override, and changing publication state without changing the authoritative source base price.
- Source snapshot revision, source-updated timestamp and JSON provenance are preserved when an Admin edits a catalogue record. Source sync completion now remains visible after the catalogue refresh.
- Reseller profile management now reads and displays append-only status history, supports profile search and confirmation before status changes, and exposes the per-reseller markup field for the `per_reseller` policy scope.
- Added an isolated `reseller_business.reseller_catalogue_access` mapping so Admin can assign published products independently to each active reseller. Backend calculates and enforces the configured global, per-reseller, per-product or per-reseller-product markup scope and stores the customer-price and delivery-charge values for that reseller/product pair.
- Source snapshot refresh now recalculates eligible reseller customer prices from the latest authoritative source base price, refreshes policy-derived delivery charge where no explicit reseller-product override exists, and disables eligibility when the source product becomes inactive.
- Added an Admin-only Reseller product-assignment screen and repository/controller wiring. Repeated screen navigation now cancels the prior state collector instead of accumulating collectors.

Applied to approved Supabase project `bxffcrmelmrtircrmipp`:
- `20261229130000_reseller_per_reseller_catalogue_eligibility.sql`
- `20261229131000_reseller_pricing_scope_publish_gate.sql`
- `20261229132000_reseller_access_delivery_override_and_source_reconcile.sql`

Status: Reseller profile/catalogue/eligibility Admin configuration code **CODE COMPLETE / NOT VERIFIED for this implemented slice**. No Android build/tests/lint/device checks run under the current owner instruction.

Still incomplete: authenticated reseller account binding, client-safe per-reseller catalogue publication to the actual Reseller App/Website, external order intake contracts, WhatsApp identity verification/manual intake, independent Reseller order queue, fulfilment, customer collection, reseller payable/payout and reports. The inspected User App and Website repositories did not expose a dedicated Reseller App or a verified reseller-specific catalogue/order contract; neither reference repository was modified. Do not publish source base price, supplier cost or private profile fields through a public client endpoint.



## 2026-12-29 — Reseller policy reconciliation
- Added and applied `20261229133000_reseller_policy_assignment_reconciliation.sql` to the approved Supabase project.
- Admin pricing-policy changes now reconcile current eligible reseller/product assignments across all four pricing scopes, recalculate customer prices from source base price and disable assignments whose effective markup is missing or outside the newly configured bounds.
- Delivery-policy changes refresh policy-derived delivery charges while preserving explicit reseller/product overrides.
- Payout settings remain configuration-only until the independent Reseller order, collection and payout ledgers are implemented.
- Status: backend policy reconciliation CODE COMPLETE / NOT VERIFIED. No tests, build, lint or device checks were run per owner instruction.


## 2026-12-29 — Reseller authenticated identity and catalogue projection code

- Added an Admin profile field for explicit Auth User UUID binding; profile reads preserve the binding and status changes retain it. The backend migration validates an existing unblocked customer identity and rejects staff identities; phone/email are not treated as proof of account ownership.
- Added an additive migration defining unique Reseller-to-Auth binding and a trusted `auth.uid()`-scoped `reseller_get_my_catalogue()` projection. The projection returns only published and eligible customer-facing product fields, calculated customer price and delivery charge; source base price, supplier cost/identity and Admin-only profile data are excluded.
- Migration `20261229140000_reseller_account_binding_and_catalogue_projection.sql` is committed but **NOT APPLIED** to the approved Supabase project. It changes authenticated access by introducing a scoped client RPC and account binding; keep it pending the required live-access/security approval. Existing live schema remains unchanged by this batch.
- Android source and migration are **CODE COMPLETE / NOT VERIFIED**. No build, tests, lint, static analysis or device checks were run under owner instruction.
- Next safe work: define and implement the independent Reseller order intake/ledger schema and backend workflows only where approved business rules are complete; external client adoption remains dependent on the dedicated Reseller App/Website contract.


## 2026-12-29 — Reseller order intake and Admin queue source

- Added an isolated Reseller order schema migration for orders, immutable item price/provenance snapshots and append-only initial submission history. It does not reuse or write to legacy `public.orders`.
- Authenticated Reseller order intake derives identity from the bound Auth account, validates current active profile and product eligibility, ignores client-supplied price/source fields, and records orders as `submitted` only. No acceptance, delivery, collection or payout is inferred.
- Added a paginated/searchable Admin-only queue RPC and Android Reseller order domain, repository, controller, detail view and workspace navigation.
- WhatsApp order intake remains excluded pending verified identity matching. Order lifecycle mutations remain absent because transition policy is not approved. Customer collection and payout are not posted by this queue.
- Migration `20261229141000_reseller_order_intake_and_admin_queue.sql` is committed but **NOT APPLIED**; it depends on the pending identity-binding migration `20261229140000_reseller_account_binding_and_catalogue_projection.sql` and introduces authenticated RPC access. Both remain behind the live-access/security approval gate. No live schema or access permissions changed.
- Android source and migrations are **CODE COMPLETE / NOT VERIFIED**. No tests/build/lint/static analysis/device checks were run.


## 2026-12-29 — Reseller operational dashboard source

- Added a dedicated Reseller dashboard repository/controller/view and wired it as the default Reseller workspace screen.
- Dashboard reads Reseller-owned operational counts only: total/active/pending resellers, published catalogue products, eligible assignments, submitted orders and policy configured flags. No Own/Supplier totals or financial figures are combined.
- The Admin-guarded dashboard RPC is included in the pending Reseller order migration `20261229141000`; it is not live until the migration is approved/applied. Code is **CODE COMPLETE / NOT VERIFIED**.


## 2026-12-29 — Reseller customer collection recording source

- Added append-only Reseller customer collection event storage and Admin-guarded record RPC to the pending order migration. Each event records actual amount received, Admin-entered method, optional reference/note, timestamp and actor.
- Added collection totals/history to the Admin-only order queue projection and a confirmation-gated record-collection dialog in order details.
- Collection records do not auto-mark an order paid/delivered, calculate revenue/profit, or create reseller payable/payout. No delivery-charge deduction or partial-payout formula is inferred.
- The order/collection migration remains **NOT APPLIED** pending live-access/security approval. Android source is **CODE COMPLETE / NOT VERIFIED**.


- Added CSV sharing for the currently loaded/filtered Reseller order page, including reseller/customer/channel/status, product subtotal, recorded customer collections and product summary. The export does not label collected amounts as revenue or payout.

## 2026-12-29 — Own Business finance isolation continuation

- Replaced Own Finance's shared `public.expenses` repository path with dedicated `own_business.expenses` RPC contract.
- Added Admin/Finance guarded, cursor-paginated read and validated add RPC migration source. Direct table/schema access is revoked; existing shared expense rows were not modified or copied.
- Android repository and migration source are committed to main. Migration `20261229150000_own_business_isolated_expense_ledger.sql` is NOT APPLIED to live Supabase, so this integration is CODE COMPLETE / NOT VERIFIED and not live-ready.
- Own Orders remains fail-closed because order item to product ownership cannot be established from the available live contract/data. No order ownership guess was introduced.


## 2026-12-29 — Own Business inventory, collections and order attribution

- Own Inventory repository now consumes a single guarded Own-only snapshot projection. The migration source enforces explicit `supplier_id='own'` for product purchase and stock-adjustment writes; null/unclassified products are not treated as Own.
- Own Finance collection history now uses an Admin/Finance-guarded RPC that includes only orders where every item resolves to an explicitly Own-owned product. Mixed, malformed, empty and unclassified orders are excluded rather than attributed to Own.
- Own Orders is no longer an empty placeholder: added a read-only order queue, search, dynamic status filter, order details, status-history/courier metadata display and CSV export. Backend attribution is by every order item's product ID joined to `products.supplier_id='own'`; generic source fields and product titles are not used.
- Mixed baskets remain excluded because independent fulfilment status and delivery/payment allocation are not approved/implemented. No order lifecycle, refund, courier booking or revenue/cash mutation is claimed.
- Migration sources `20261229151000`, `20261229152000`, and `20261229153000` are NOT APPLIED to live Supabase. The Android integrations depend on these RPCs and remain CODE COMPLETE / NOT VERIFIED. No live schema or production data was changed.


## 2026-12-29 — Own Business customer directory source

- Added a dedicated Own customer contact projection derived from complete all-Own orders only; identity grouping prefers user ID, then normalized phone, then an order-specific fallback.
- Added Own-only customer domain/repository/controller/view, debounced search, pagination, CSV export and a separate Own workspace navigation entry. It does not expose Supplier, Reseller or mixed-order contacts and does not mutate customer identities.
- Migration `20261229154000_own_business_customer_contact_projection.sql` is NOT APPLIED to live Supabase. Source is CODE COMPLETE / NOT VERIFIED; no live data/schema change.


## 2026-12-29 — Own Business purchase history pagination

- Replaced the fixed latest-100 purchase-history projection with a dedicated strict Own-only paginated RPC source.
- Own Purchases controller/view now load 50-row pages and expose a load-more action; confirmed purchase writes refresh the first history page. The query excludes supplier and unclassified product records.
- Migration `20261229155000_own_business_purchase_history_pagination.sql` is NOT APPLIED to live Supabase. Source is CODE COMPLETE / NOT VERIFIED.


## 2026-12-29 — Own customer collection recording source

- Added a confirmation-gated Finance workflow to record actual customer receipts against a complete Own Business order. Backend revalidates all product IDs against explicit Own ownership and records the authenticated actor.
- Collection entries are append-only. No automatic Paid/Delivered status, revenue/profit recognition or refund allocation is introduced. Ambiguous write outcomes require ledger refresh before retry.
- Migration `20261229156000_own_business_customer_collection_recording.sql` is NOT APPLIED to live Supabase. Android source is CODE COMPLETE / NOT VERIFIED.


## 2026-12-29 — Own inventory movement pagination

- Own Inventory now reads its movement history through a dedicated 50-row paginated RPC combining purchase and stock-adjustment events for explicitly Own-owned products only.
- Added movement paging state, load-more UI and CSV export of loaded records. Migration `20261229157000_own_business_inventory_movement_pagination.sql` is NOT APPLIED to live Supabase; source is CODE COMPLETE / NOT VERIFIED.


## 2026-12-29 — Own Dashboard order overview

- Own Dashboard now loads the dedicated all-Own order projection alongside Own catalogue/inventory data and displays complete Own order count plus stored order total.
- The stored order total is explicitly not Cash Received or Revenue. Mixed/unclassified orders remain excluded; no sales recognition or profit formula is inferred.
- Dashboard code remains CODE COMPLETE / NOT VERIFIED for this read-only metric slice; its order RPC migration is not live-applied.


## 2026-12-29 — Own Dashboard aggregate query

- Replaced the dashboard's full order-list fetch with a dedicated aggregate RPC returning only all-Own order count and stored order total. Product/inventory dashboard data remains visible even if the order-summary RPC is unavailable.
- The stored order total is not cash received or recognized revenue. Migration `20261229158000_own_business_order_dashboard_summary.sql` is NOT APPLIED to live Supabase.


## 2026-12-29 — Own checkout integration blocker

- User App and Website checkout code call `place_order_with_guest_token` and send item product IDs in each cart item's `id` field. The final Supabase project currently has no function with this name; live product/order tables are empty.
- Own Admin Orders/Customers/Finance read models now target canonical `own_business.orders` and `order_items` after the pending migration chain; legacy `public.orders` is preserved. No live migration has been applied.
- A new versioned server-side checkout intake contract and User App/Website adoption are still required. Delivery charge, tax, coupon, payment verification and mixed-basket split rules must not be guessed. No external client repository was modified.


## Remaining Own Business canonical data isolation

- Canonical Own product and inventory source migration code is now committed: `own_business.products`, `own_business.inventory_purchases` and `own_business.inventory_adjustments`; legacy public tables are preserved and `public.products` is retained only as a neutral storefront mirror. These migrations are not live-applied.
- Canonical `own_business.orders` and `own_business.order_items` source/read-model migration is now committed, including safe all-Own legacy import; migration is not live-applied. Admin order/customer/collection code targets canonical Own tables after application.
- User App/Website checkout intake and lifecycle writes remain blocked on the absent final-project checkout RPC and unresolved delivery/price/tax/coupon/payment/mixed-basket rules. No destructive migration or client breakage.


## 2026-12-29 — Own canonical product and inventory source

- Added canonical `own_business.products`, purchase and stock-adjustment table migration sources with idempotent preservation of existing Own rows and direct client access revoked.
- Own product CRUD RPCs now target `own_business.products`; inserts/updates mirror into `public.products` only as a neutral storefront projection for current User App/Website compatibility. Own Admin reads/writes no longer use the shared table as source of truth.
- Own purchase, stock-adjustment, inventory snapshot, purchase history and movement RPCs now target `own_business.inventory_purchases` / `own_business.inventory_adjustments` in the pending migration chain. Order/customer/collection ownership checks now join canonical Own products.
- Migrations `20261229159000`–`20261229159200` are NOT APPLIED to live Supabase. No production schema/data was changed. The source transition is CODE COMPLETE / NOT VERIFIED.


## 2026-12-29 — Own canonical order storage source

- Added canonical `own_business.orders` and `own_business.order_items` migration source. It idempotently copies only complete all-Own legacy orders, preserving raw item snapshots and any available quantity/price snapshot without inventing missing values.
- Own Admin order queue, dashboard summary, customer contacts and customer collection functions now read/validate canonical Own order tables rather than shared `public.orders` after migration application. Legacy shared orders remain untouched.
- Migration `20261229159300_own_business_canonical_orders_and_read_models.sql` is NOT APPLIED. Checkout intake and order lifecycle writes remain blocked on missing final-project checkout RPC and unresolved delivery, price, tax/coupon, payment verification and mixed-basket rules.


## 2026-12-29 — Own actual delivery expense ledger

- Added a separate `own_business.delivery_expenses` ledger and Finance-only read/record RPC source. Android Finance can record actual incurred delivery cost against a canonical Own order, page through the ledger and export loaded rows.
- Actual courier/provider cost is kept separate from customer delivery charge and customer collection. No courier booking, provider API, charge rate or payer allocation is invented.
- Migration `20261229159400_own_business_delivery_expense_ledger.sql` is NOT APPLIED to live Supabase; source is CODE COMPLETE / NOT VERIFIED.


## 2026-12-29 — Own Orders bounded paging continuation

- Own order repository now exposes bounded 50-row pages using the existing deterministic backend ordering.
- Own Orders controller supports initial load, load-more, duplicate-ID suppression and retained rows after a later-page error.
- Own Orders UI exposes a load-more action and keeps the read-only, all-Own ownership boundary.
- Corrected the repository mapping to match the actual OwnOrder domain fields; unused generic source/orderSource constructor values are not passed.
- Code is CODE COMPLETE / NOT VERIFIED. Builds/tests remain paused under the current owner directive. No Supabase migration or live data change.


## 2026-12-29 — Supplier code continuation

- Supplier catalogue now loads in bounded 50-product pages with load-more and retains the load-more action when current loaded rows do not match search/filter.
- Supplier order queue now loads bounded 50-order pages with deterministic order, page-scoped canonical fulfillment reads, load-more and duplicate order×supplier suppression.
- Supplier profile CRUD, finance ledger workflows and non-financial operational dashboard remain as previously implemented.
- The confirmed Supplier pricing requirement (configurable percentage uplift, per-product delivery charge and order-time snapshots delivered through the shared trusted User App/Website path) remains an implementation gap. No target backend contract/schema exists yet; no client-side calculation was added.
- API import/sync, status writes and COD adjustments remain blocked by missing provider/authorization contracts or unresolved policy.
- Code is **NOT VERIFIED**. No build/tests or live Supabase changes performed.


## 2026-12-29 — Supplier commercial terms code

- Supplier Management now exposes the existing supplier percentage field and persists it as `pricing_mode='purchase_plus_percentage'` when explicitly entered.
- Supplier Catalogue now displays, edits and exports a separate per-product delivery charge through a guarded RPC contract.
- Added migration `20261229159500_supplier_product_commercial_terms.sql` for server-side supplier price recalculation and per-product delivery-charge storage/write authorization. It is committed but NOT applied to the live Supabase project.
- Immutable order-time item snapshots and shared User App/Website checkout delivery-charge propagation remain incomplete. Supplier API import/sync remains blocked on provider contracts and server-side secrets.
- No live database mutation or build/test verification performed.

## Supplier Business continuation checkpoint — 2026-12-29

- Added migration source `20261229159600_supplier_order_commercial_snapshots.sql`. On the trusted order insert path it resolves each supplier item against the current product and supplier records, snapshots supplier purchase cost, configured markup percentage, customer-facing product price and per-product delivery charge, and stores a distinct order-level supplier delivery-charge total. The server rejects supplier checkout when purchase cost or `purchase_plus_percentage` configuration is missing; it does not trust client-supplied financial values.
- The supplier delivery amount is added to the order delivery/payable totals while remaining separately measurable. The existing general store delivery charge is not overwritten.
- Migration is source-only and NOT APPLIED. No live database or customer data was changed.
- User App and Website still point to the legacy Supabase project `xayxwilczioscmldqxxj`, not the approved target project `bxffcrmelmrtircrmipp`. Their checkout integration must not be connected to this migration until the owner-approved project credentials/configuration and the target checkout contract are supplied. No old-project client code was left modified.
- Supplier API catalogue sync/credential vault and supplier fulfillment status transitions remain BLOCKED on provider-specific contracts and an owner-approved lifecycle policy. Supplier COD/adjustments remain blocked on payer/reconciliation rules.
- All code remains NOT VERIFIED. Per owner instruction, no build, tests, lint, device checks or live migration was run.

## Supplier tracking metadata write slice — 2026-12-29

- Added migration source `20261229159700_supplier_tracking_metadata_rpc.sql` with an Admin Order Manager-guarded RPC that saves supplier order reference, courier, tracking ID and internal note while preserving the existing supplier lifecycle status. New metadata records start at `not_ordered`; updates never change status.
- Added the Supplier order repository contract, authenticated RPC adapter and Supplier Orders tracking editor. Supplier status transition controls remain intentionally unavailable until an approved transition graph exists.
- Migration is NOT APPLIED and code is NOT VERIFIED. No live database mutation or tests/builds were run.
- Supplier Orders now displays the immutable per-product delivery-charge snapshot and aggregate Supplier delivery amount on order details; tracking metadata can be edited without changing lifecycle status.
- Supplier Catalogue now has an Admin-guarded active/inactive visibility toggle for supplier-owned products. The RPC explicitly rejects Own products and does not alter historical orders.


## Shared User App and Website connection checkpoint — 2026-12-29

- The Admin App already targets the approved Supabase project `bxffcrmelmrtircrmipp` through `app/build.gradle.kts`.
- User App central client `core/core-network/src/main/java/com/mmbazaar/user/core/network/Supabase.kt` was switched from the former project to the approved project and its current publishable key.
- Website central client `src/services/supabase.ts` was switched to the approved project; deployment overrides are supported through `VITE_SUPABASE_URL` and `VITE_SUPABASE_PUBLISHABLE_KEY`.
- Both changes are source-only and not build-verified; no deployment was triggered.
- Current shared backend contains the expected storefront tables, but `products`, `categories`, `banners`, `settings`, `coupons` and `orders` each currently have zero rows.
- The customer-facing legacy order RPC contract is absent from the target backend: `place_order_with_guest_token`, `get_my_orders_safe`, `get_guest_orders_with_token`, `cancel_guest_order_with_token` and `track_order_by_phone_and_code`. Therefore shared-project configuration is connected in source, but catalogue population, checkout, order history/tracking and end-to-end Admin synchronization are NOT COMPLETE.
- No live database schema, RLS, data, hosting configuration or deployment secret was changed. Next integration work: map and implement the new customer checkout/order contracts against approved business rules and the existing target order schema, then connect catalogue/category administration and verify the User App, Website and Admin App together when build/test authorization resumes.


## 2026-12-29 — ResellHat integration implementation

- Added an Admin-only ResellHat Edge Function in the approved Supabase project. It validates the authenticated Admin via `admin_can_manage_products`, fetches the ResellHat product API with bounded pagination, and upserts products into the Supplier Business catalogue.
- Added a server-only credential table in the private schema plus service-role-only RPCs. ResellHat API credentials are not stored in Android source, GitHub Actions, or public PostgREST tables.
- Added Supplier Catalogue controls to configure the API key and trigger product sync. Newly imported products remain inactive so Admin explicitly selects which products become visible; existing activation choices are preserved on refresh.
- The approved Supabase migration and Edge Function deployment succeeded. Android build workflow run #10 is still in progress at the time of this update.
- **Live API import is not yet complete:** the old Supabase project is not accessible through the current connector permission, and GitHub Actions workflow source contains no ResellHat secret reference. The new Admin UI now provides a secure one-time API-key setup path. No key was exposed or copied into source.

## Latest Reseller Website integration checkpoint — 2026-12-29

- Connected the Reseller Website portal to the approved Supabase project `bxffcrmelmrtircrmipp` using the public publishable key and Supabase Auth. No service-role key is shipped to the browser.
- Applied additive migrations for Auth-user binding, active-reseller catalogue projection, isolated Reseller order intake/Admin queue, website self-service application/profile/order-history/wishlist RPCs, and privacy-safe client projections.
- Website signup creates a pending record in `reseller_business.resellers`; Admin activation remains required before catalogue/order access.
- Website catalogue and orders use only authenticated reseller-scoped RPCs. Direct `anon` and `authenticated` table access to all `reseller_business` tables remains revoked; RLS is enabled.
- Client projection returns Admin-calculated customer price, reseller markup/margin and configured delivery amount, but does not return source base price, supplier purchase cost, supplier ID or source product identifiers.
- Website order intake writes only `reseller_business.orders` / `order_items` and snapshots source ownership, source base price, markup, customer price and delivery charge server-side. The reseller order never enters Own or Supplier order tables.
- Website checkout no longer adds reseller-borne delivery cost to the customer's product payable. Delivery is shown separately as the reseller's cost and deducted from estimated reseller margin. No client-entered price is trusted.
- Website uses a dedicated Firebase Hosting target `mm-bazaar-reseller` in Firebase project `mm-bazaar-online`. Build passed, but deploy authentication failed because the Reseller Website repository has no `FIREBASE_SERVICE_ACCOUNT` Actions secret; no site was created/deployed. The workflow now skips cleanly until the secret is added. Main default Hosting target is not touched.
- Website CI run `52500695785` passed TypeScript check and production build for commit `a5da7830`. Later privacy/margin UI changes require a fresh CI run.
- Website API key/Webhook API Hub is deliberately disabled pending migration of its legacy local-storage backend into the isolated Reseller schema.
- Reseller order intake is currently `submitted` only. Admin fulfilment lifecycle, customer collection reconciliation, reseller payable/payout and refund/deduction policies remain incomplete or blocked.


## Reseller Website application review detail — 2026-12-29

- Applied migration `20261229146000_reseller_admin_application_details.sql` so the Admin Reseller profile list receives website application `business_name` and `website_url`.
- Updated the Admin Reseller profile model/repository/list card to display and search those fields. Existing profile status and markup actions are preserved.
- This is additive; no existing reseller identity or business records were rewritten.


- Initial live Reseller data state at the latest read-only count: `reseller_business.resellers=0`, `catalogue_products=0`, `orders=0`, `wishlist_items=0`. No demo data was seeded. Website catalogue becomes populated only after Admin syncs real Own/Supplier source products, then publishes and marks Reseller eligibility and pricing/delivery policy.

- Corrected live source-data count (2026-12-29): approved `public.products` contains 512 Supplier products and 0 Own products; 0 of the Supplier products are currently active. The Reseller projection is still empty because source snapshot sync has not been run.

- Reseller policy prerequisite: `reseller_business.policy_settings` currently has no row and all three configuration flags are effectively false. Admin must configure pricing/markup and reseller-borne delivery before website catalogue/order RPCs can proceed; configure payout eligibility separately before payout work. No default monetary values were invented.
- Reseller account prerequisite: live `reseller_business.resellers` count is 0, so there is no active website account currently eligible to receive products. Website signup creates a pending application; Admin must bind it to the Supabase Auth user, activate it, then assign published products through the Reseller Eligibility screen.

## Reseller Website product delivery investigation — 2026-12-29

- Live counts on approved project `bxffcrmelmrtircrmipp`: source products = 512 Supplier / 0 Own; active Supplier source products = 0; `reseller_business.catalogue_products` = 0; published Reseller products = 0; reseller profiles = 0; per-reseller eligibility rows = 0; `policy_settings` has no row.
- Website `getCatalog()` correctly calls the authenticated `reseller_get_my_catalogue` RPC and maps only returned `items`. Its UI also correctly blocks pending/inactive reseller accounts. The server projection requires an active Auth-bound reseller, configured pricing and delivery, published catalogue products, and eligible per-reseller access rows.
- Fixed `ResellerSourceCatalogueSync` to use the bounded `admin_get_supplier_products(p_offset,p_limit)` RPC in 50-row pages instead of calling the legacy unbounded overload. Own source remains on its existing Range-paged RPC. Change commit: `77b62106b129705ed7943d3cee6e4e7eaa86ccad`.
- Admin Reseller Catalogue's existing `Own + Supplier থেকে পণ্য Sync` action is wired to this adapter. The fix is source-committed; Admin build run `52513414832` is in progress. No product data has been imported yet because the Admin sync action has not been executed in an authenticated app session.
- Required business workflow remains explicit: sync source snapshots, configure Reseller pricing and delivery policy, publish selected products, create/activate and Auth-bind a reseller profile, then mark products eligible for that reseller. No automatic publication or pricing defaults were applied.


## 2026-12-29 — ResellHat supplier import readiness

- Fixed `supabase/functions/resellhat-sync/index.ts`: API-key guard now validates the actual scalar returned by `resellhat_get_api_key`; duplicate supplier product IDs are deduplicated before batched upsert.
- Deployed `resellhat-sync` Edge Function version 3 with JWT verification still enabled.
- Verified the integration migrations are present in the approved Supabase migration history. Current live counts: 0 supplier profiles, 0 supplier products, 0 ResellHat products, and 0 stored ResellHat credentials.
- Admin Supplier Catalogue already provides password-masked API-key setup and a separate Sync action. The remaining prerequisite for actual product import is configuring the ResellHat API key in that screen. No supplier product rows were created by this change.

## Brand identity rollout — 2026-12-29
- Added the MM BAZAAR vector logo sourced from the existing User App brand asset (`mm_logo.xml`) as a shared Admin App drawable.
- Added a shared brand header and applied it to login, first dashboard, Own Business, Supplier, Reseller, Global Overview, People & Permissions, and Activity & Alerts screens.
- Set the official logo drawable as the Android launcher icon; Android system splash uses the application icon.
- Authentication, routing, business logic, and data flows were not changed.
- Build/device verification has not been performed.



## Main Business Control Dashboard UI refresh — 2026-12-29

- Reworked the authenticated landing screen with a branded control-center header, welcome hero, structural three-model donut visualization, permission-derived access chart, independent business cards, permission-gated global admin tools and fixed bottom navigation.
- Charts intentionally show business-model structure and actual access permissions only; no fabricated sales, order, revenue or inventory metrics were introduced.
- Existing authentication checks, permission gates and sector destinations were preserved. Source is NOT VERIFIED; no build or device verification was run.

## Login screen correction — 2026-12-29

- Replaced the oversized promotional hero and duplicate helper copy with a compact Admin sign-in card; removed the ScrollView so the login screen no longer scrolls as a page.
- Located the original gold MM BAZAAR shopping-bag image in the Main Website brand assets and copied the exact image into Admin App drawable-nodpi. Shared branded headers and Android launcher/round icons now reference that golden asset.
- Preserved authentication, session restoration and permission routing. Source change commit: `e82d44f4a6075107edf0b8a4867390bd347d6dcd` (following the login/header/manifest commits `3f664246668ea639f8fe0ea53ce0cd4c49f8ee2a`, `07e2d83f439e88dcab6248908bf6a019aa1dba5b`, `bab4d0662d16aa0af7884c29b16e12016166eb8a`).
- Build and device rendering remain NOT VERIFIED; owner had paused routine builds/device checks.

## Curved bottom navigation — 2026-12-29
- Replaced the plain rectangular bottom bar with a custom curved white dock and raised center floating Businesses action.
- Added clear Overview, Businesses (floating), Admin (permission-gated), and Sign out controls; section navigation still scrolls to the existing dashboard sections and does not create duplicate business workflows.
- Source commit: `a778021c75ff41d13afcfafabf1ad66fd54f4aa7`. APK build and device layout verification pending.

## Login brand alignment — 2026-12-29
- Shifted the login screen's golden logo and MM BAZAAR wordmark 22dp to the right inside a dedicated header alignment container. Other screens' shared brand headers are unchanged.
- Source commit: `f88f5579a6b620e69b4ff0b65e0f9839149003af`. APK/device verification pending.

## Password visibility and biometric unlock — 2026-12-29
- Added a password eye toggle: password stays masked by default and is revealed only while the user taps the eye control; successful sign-in clears the password and restores hidden mode.
- Added AndroidX BiometricPrompt (BIOMETRIC_STRONG) for fingerprint/strong-biometric unlock of an existing persisted Admin session. Password sign-in remains the fallback. No password is stored by this UI and biometric data is handled by Android, not the app.
- Automatic session restoration at screen launch was moved behind explicit biometric authentication; the biometric button is enabled only when a strong biometric is enrolled and available.
- Added `androidx.biometric:biometric:1.1.0`, `USE_BIOMETRIC` permission and two vector eye icons. Source commits: `01a0bf8`, `883852e`, `2b4c164`, `2f7bdf5`, `2d5d1f5`, `c88067c`.
- APK build and device verification are pending. Confirm biometric enrollment and persisted-session behavior on a real device before release.


## Login visual refresh — Soft Circles (2026-12-29)

- Replaced the dark navy login backdrop with a light ivory canvas and soft oversized circular forms, fine gold rings and restrained dotted accents.
- Updated the login card and input surfaces to warm white, retained the official golden MM BAZAAR logo, and changed the primary action to a champagne-gold gradient.
- Adjusted system bars for the light background. Authentication, biometric unlock and access-control logic were not intentionally changed.
- Source commit: 7035bd2545be65551e7fb929dbef9d7796dbdd2a. UI remains NOT VERIFIED; no build or device check was run.


## Authenticated home layout refresh (2026-12-29)

- Replaced the post-login business-card/tool-list landing page with the approved clean MM BAZAAR home layout: branded header, Bengali welcome message, four neutral system-summary cards and a Business Overview visual.
- Added five bottom destinations: Home, Own, Supplier, Reseller and Admin. Sector destinations route to their existing independent workspace entry activities; Admin opens only the permission-allowed global administration destinations and sign-out.
- Removed business workspace cards and operational tool lists from the Home content. No fabricated order, revenue, sales or finance totals are presented. The chart is explicitly labelled as a structural visual, not business performance data.
- Source commits: `04b315a8f2d69976fc92b6b96d2490b59b9eb40d`, `3a04aa2c808533c02eaf8c8845ca32b125948b29`.
- UI code is **NOT VERIFIED**. Per owner instruction, no build, tests, lint or device check was run.

## Header settings shortcut (2026-12-29)

- Added a compact gear button to the right side of the authenticated dashboard brand header, immediately before the existing SECURE badge. This keeps settings discoverable without consuming a bottom-navigation destination or cluttering the dashboard body.
- The button opens the existing permission-gated Admin destinations (People & Permissions, Activity & Alerts, Global Overview) and Sign out. It does not expose settings actions beyond the current authorization policy.
- Source commit: `e4f98d7dd373a384148c6d7a43a1e0148b00e656`. UI remains NOT VERIFIED; no build or runtime checks were run.


### Header action rail update — 2026-12-29
- Authenticated Home header now reserves the right corner for a vertical action rail: Profile, Settings, Notifications. Brand header receives the remaining width and additional vertical space.
- Profile dialog shows only the authenticated account type available from the in-memory principal and provides sign-out. Notifications routes to existing Activity & Alerts only when `VIEW_ACTIVITY` is allowed; otherwise access is denied. Settings retains existing permission-gated destinations.
- Commit `6f217463a73076318d410d178f1289fc08beaf7f`. CODE UPDATED / NOT VERIFIED; no build or runtime checks performed.


### Compact bottom navigation — 2026-12-29
- Dashboard bottom navigation height reduced to 60dp, inset 12dp from both sides and 5dp from bottom; tighter padding, smaller icons and shorter separators create a slimmer dock while preserving all five destinations and existing actions.
- Commit `e5a18c8fc7a96ee2435f5e801a617d44c609df06`. CODE UPDATED / NOT VERIFIED; no build/runtime checks.


### Bottom navigation refinement — 2026-12-29
- Reduced authenticated Home bottom navigation height from 76dp to 62dp, tightened dock padding/corners and divider height.
- Replaced Unicode placeholder glyphs with five consistent custom-drawn outline icons for Home, Own, Supplier, Reseller and Admin. Existing navigation destinations and access gates are unchanged.
- Commit `141fe209f71d88ab390fe5980fc5a9a60d80004f`. CODE UPDATED / NOT VERIFIED; no build/runtime checks performed.


## Project-wide feature independence directive — 2026-12-29
- Owner requirement expanded from three-sector isolation to every meaningful feature and sub-feature across the complete app: dashboards, screens, tabs, actions, workflows, settings, profile, notifications, reports, search/filter, import/export and background capabilities.
- Every feature must own its applicable UI, state/lifecycle, validation, domain behavior, controller, data contract, configuration, permissions and user-visible states. No private implementation/state/data access across feature boundaries.
- Dependencies must be narrow, explicit, documented and justified; no circular or hidden coupling. Changes, disablement or failure of one feature must not silently break unrelated features.
- Shared foundations are restricted to neutral platform/app-shell/auth/session/design/transport/security utilities. Feature-specific mutable state or business rules are prohibited in shared infrastructure.
- Independence requires evidence; file/folder separation alone is insufficient. All unevidenced feature boundaries remain NOT VERIFIED. This is binding for every agent.


## Whole-app independence audit — live findings (2026-12-29)
- Status: NOT INDEPENDENT / REMEDIATION REQUIRED. Static source and live Supabase checks are partial evidence, not full acceptance.
- Confirmed: reseller_business has 10 RLS-enabled tables and Reseller source sync uses a neutral snapshot adapter.
- Confirmed blockers: live Supabase has no own_business or supplier_business schema; Own/Supplier and legacy Reseller objects still coexist in public and several FKs bind records to shared public.orders / public.products / public.suppliers.
- Confirmed app coupling: SupabaseGlobalOverviewRepository directly depends on concrete Own and Supplier repositories. Feature lifecycle/failure isolation remains unverified.
- No destructive database migration or data cutover performed. Additive schema build, backfill, parity verification, RPC/RLS migration and safe cutover remain pending; explicit owner approval is required before destructive legacy cleanup.
- Do not start unrelated feature work until complete independence remediation and evidence-based audit pass are complete.


## Independence remediation update — 2026-12-29
- Completed one app-level isolation fix: GlobalOverviewActivity is now navigation-only and no longer reads Own or Supplier repositories.
- Removed the cross-sector SupabaseGlobalOverviewRepository/domain contract and its AdminApplication wiring.
- Remaining status: NOT INDEPENDENT. Live Own/Supplier schema isolation, legacy public-table ownership, Supplier/Own feature boundaries and whole-app dependency/failure-isolation evidence remain open.
- Routine build/test/lint/device verification remains paused by owner instruction; this code change is NOT VERIFIED.


- Activity stock alerts now use a neutral OperationalAlertSnapshotProviderV1 contract and dedicated adapter instead of direct Own/Supplier repository injection. No production DB/data changed. Whole-app status remains NOT INDEPENDENT and code is NOT VERIFIED (build/tests paused).


- Corrected a malformed PostgreSQL dollar-quote delimiter in the pending Own canonical inventory-ledger migration. This prevents a known SQL parse failure when the migration is eventually reviewed/applied. Production database remains unchanged; code and migration are NOT VERIFIED.


## Login visual refinement — 2026-12-30
- Reduced login form vertical padding and internal spacing, and moved the form closer to the branded header to reduce the overall vertical footprint and raise its position.
- Added subtle dimensional text shadow to bold login labels, raised the official logo with elevation, and added depth to the MM BAZAAR wordmark.
- Authentication, biometric flow and business logic are unchanged. Build/device verification is pending.


## Biometric button visibility fix — 2026-12-30
- Wrapped the login layout in a fill-viewport vertical ScrollView so the biometric entry action remains reachable on shorter displays and can scroll instead of being clipped.
- Reduced biometric button text size slightly and enforced centered single-line text with explicit padding and font metrics.
- Authentication behavior unchanged. Build/device verification pending.


## Fixed login screen layout — 2026-12-30
- Removed scrolling from the login screen as requested. Kept the screen fixed and tightened card padding, field heights, button heights and vertical gaps so the biometric action fits within the available viewport.
- Authentication and biometric session behavior unchanged. Build/device verification pending.


## Login header cream styling — 2026-12-30
- Changed the login brand header from navy to warm cream, increased its height and inner padding, and strengthened its elevation/shadow.
- Switched the brand wordmark to dark navy for contrast; official gold logo and all login behavior remain unchanged.
- APK build/device verification pending.


## 2026-12-30 — Login brand wordmark emphasis
- Increased the login-only MM BAZAAR wordmark to 25sp and switched it to the heavy sans-serif black typeface.
- Strengthened the wordmark shadow while keeping shared branding defaults unchanged on other screens.
- No logo asset, authentication, biometric or database behavior changed. Build/device verification pending.


## Login brand hierarchy and logo weight — 2026-12-30
- Reworked the login wordmark into a centered two-line lockup: `MM` directly above `BAZAAR`.
- Applied a metallic gold vertical highlight gradient to the login wordmark while preserving its existing heavy typeface and 5dp shadow radius/offsets.
- Reinforced the existing gold logo by tightly layering the same source artwork three times with sub-dp offsets; original asset, dimensions and proportions remain unchanged. Shared non-login wordmark layout remains unchanged.
- No authentication, navigation, database or business logic changed. Build/device rendering verification pending.


## Login wordmark switched to metallic silver — 2026-12-30
- Changed only the login `MM` / `BAZAAR` wordmark from metallic gold to a high-contrast platinum/chrome silver gradient.
- Preserved the stacked centered layout, heavy typeface, existing shadow radius/offsets, logo artwork, header and authentication behavior.
- Android build and device rendering verification pending.


## 2026-12-30 — Login visual palette and border refinement
- Refreshed the login screen with a midnight-navy brand header, cool blue-gray background accents, brighter form card and coordinated field/action surfaces.
- Increased the brand card, credentials card, email/password fields and both login action borders to 2dp for clearer definition.
- Preserved login, session, password visibility and biometric behavior. Build verification is pending.

## Dashboard header card depth refinement (2026-12-30)

- Increased the authenticated Dashboard brand-header card's visual thickness using a 3dp cool-silver outline, subtle light gradient, and stronger elevation/translationZ.
- Preserved the existing header card layout footprint and width allocation; no navigation, authentication, or business logic changed.
- Source commit: `82b7f229fecc3843ba6cb5f3296ab97a1d852241`. UI source remains NOT VERIFIED; no build or device check was run.


- Dashboard header simplified: replaced the three separate Profile, Settings, and Notifications buttons with one hamburger menu; all three destinations remain available in the menu. Header card height reduced from 150dp to 96dp. UI change committed as `ba1e1a89187e129341ede5cb364bcf8506d37c9f`; build/device verification is pending.


## 2026-12-30 — Dashboard header slimmer refinement
- Reduced the authenticated dashboard brand header card height from 96dp to 72dp and tightened its vertical inner padding.
- Reduced the adjacent hamburger menu button from 48dp to 42dp to keep the header controls visually balanced.
- Preserved the existing menu actions, branding helper, border treatment, elevation, navigation and authorization behavior.
- UI source remains NOT VERIFIED; no build or device check was run.


## 2026-12-30 — Compact dashboard welcome card
- Replaced the oversized welcome heading and separate subtitle/accent strip with a compact white card immediately below the branded header.
- Reduced the welcome title to 16sp and supporting copy to 11sp; retained the existing Bengali welcome text and dashboard content/navigation.
- UI source updated; build/device verification pending.


## 2026-12-30 — Dashboard summary cards expanded
- Reworked the four summary cards into a full-width, edge-to-edge 2×2 grid directly beneath the compact welcome card; removed inter-card gutters and increased each card height.
- Reduced card label/value typography and added four distinct lightweight chart motifs (bars, ring, progress tracks and trend line). These are explicitly decorative structural visuals, not fabricated operational metrics.
- Existing summary values, dashboard navigation, access checks and business logic are unchanged. Build/device verification pending.


## 2026-12-30 — Business Overview card expansion
- Removed the gap between the four summary cards and Business Overview; expanded the overview card edge-to-edge across the dashboard content width.
- Increased chart area and upgraded its presentation with a layered surface, structural area fills, smoothed series, highlighted points, model badge and separated legend.
- Chart remains explicitly illustrative of the three independent business models; no real sales, revenue or performance metrics are fabricated.
- Existing dashboard permissions, navigation and business behavior are unchanged. Build/device verification pending.


## 2026-12-30 — Dashboard icon-only bottom navigation
- Removed all destination captions from the dashboard bottom navigation; accessible content descriptions remain on each destination.
- Replaced the divided layout with five evenly weighted, horizontally centered icon destinations while preserving the existing 60dp dock height and outer width/margins.
- Enlarged the custom vector-drawn icons and added a subtle selected-state surface for Home.
- Preserved all existing destination actions and permission checks. Per owner instruction, no build, tests or device verification were run; UI source remains NOT VERIFIED.


## 2026-12-30 — Live Business Overview catalogue metrics
- Replaced the decorative three-line chart with a live bar chart backed by each model's existing isolated catalogue repository.
- Own, Supplier and Reseller bars count active/published catalogue products only; each source is queried independently and permission-gated. Failed or inaccessible sources remain unavailable rather than being fabricated as zero.
- Removed the structural-chart disclaimer and oversized legend; compressed the chart header and reduced chart canvas height to 138dp.
- Live database inspection at implementation time showed 0 Own products, 512 Supplier products, 0 Reseller catalogue products, and 0 canonical customer orders. Therefore this chart reports catalogue counts, not sales, revenue or profit.
- No database schema or production records changed. Build/runtime verification remains pending.

## 2026-12-30 — Own Business comprehensive monitoring dashboard (source implementation)
- Expanded the Own dashboard from catalogue/inventory/order summary into six monitoring areas: finance, sales/orders, products/stock, customers, charts/analysis and alerts.
- Dashboard now loads complete paginated Own order, purchase, expense, customer-collection, delivery-expense and customer projections alongside Own products and inventory. All data remains inside Own Business repositories.
- Added daily and monthly stored-order-value trends, 7-day comparison, order-status distribution, top ordered items, customer repeat/new-customer summaries, expense-description ranking and recorded collection-versus-spend comparison.
- Added explicit unavailable indicators for Revenue, gross/net profit or loss, margin, receivables and cash balance/flow. Stored order totals are not treated as revenue; collected receipts are not double-counted as income; expense descriptions are not invented categories.
- Alerting is limited to verified zero-stock, declining order-value trend and increasing recorded-spend trend. Budget, low-stock thresholds, due dates and credit terms are not present, so overspending/overdue/low-margin alerts remain unavailable.
- No database schema, RPC or production data was changed. Source remains NOT VERIFIED; tests/build/device checks remain paused by owner directive.


## Own Business card-level chart visuals (2026-12-30)

- Added compact chart motifs to each metric card, cycling through area/sparkline, mini-bar, donut, gauge and progress styles.
- Numeric card visuals scale from the actual displayed metric values within each metric group. Unavailable finance metrics remain neutral/empty and are not assigned invented values.
- Added small visual bars to ranked product and expense rows; status distribution already uses proportional bars, and trend panels retain their full charts.
- Informational/alert cards now include a neutral chart motif where no numeric series exists; it is intentionally not presented as measured data.
- Source change commit: `7b9972f7636379e137b7d9909c8bd88cfb52aaba`.
- Build/device verification remains paused and NOT VERIFIED.


## APK build checkpoint (2026-12-30)

- Owner-requested debug APK build completed successfully from `main` commit `a473bceae6e0717a184f8ca76c5d2bf4b44a7b2e`.
- First compile attempt exposed four Kotlin errors: an outdated permission variable in `BusinessSectorActivity`, missing await before unpacking the finance Triple in `OwnDashboardController`, and Bengali count interpolation in `OwnDashboardView`. All four were corrected in commits `abc9055`, `db2cb31` and `a473bce`.
- GitHub Actions run `52704525001` completed successfully; APK artifact `mmbazaar-final-admin-debug-apk` was uploaded.
- Downloaded APK archive was extracted and ZIP integrity checked; APK is present at the generated CI artifact output. Runtime/device installation and UI verification have not been performed.


## 2026-12-30 — Live Supabase dependency repair

- Owner reported that multiple screens cannot be opened or do not load data, beyond the Own dashboard 404.
- Applied missing Own Business database dependencies in the approved Supabase project: canonical products, canonical inventory ledgers, canonical orders/read models, customer collections, delivery expenses, customer contacts, expense/purchase/movement paging, collection idempotency and order summaries.
- Applied Supplier tracking metadata and catalogue visibility RPC migrations.
- Fixed two source migration defects that blocked the canonical Own backend chain: inventory ledger unique ID conflict targets and malformed/duplicated order quantity SQL.
- Verified key public authenticated RPC signatures exist in the live database. This is not yet proof that every Admin screen works end-to-end; cross-screen RPC/data/permission validation remains in progress. Do not treat the previous APK as the repaired build.


## 2026-12-30 — Admin runtime permission and missing RPC fixes

- Log review identified real runtime blockers: authenticated RLS policy checks were denied execution on `private.can_manage_products()`, `private.can_manage_staff()` and `private.can_manage_orders()`; the reseller-profile public wrapper could not execute its private implementation; the Android Own Orders repository called a public RPC that did not exist.
- Restored the three role-check helper grants, granted the reseller-profile implementation, and created `public.admin_get_own_orders()` as an invoker wrapper over the guarded private function. Matching migration sources are committed on `main`.
- Verified the relevant function grants and public Own Orders RPC in Supabase. Critical and performance issue scans currently report no findings.
- Data verification confirms 512 Supplier products, while Own products/orders and Reseller accounts/catalogue currently have zero rows. No business data was invented or deleted.
- Full device-level navigation and authenticated screen-by-screen runtime testing remains outstanding; do not claim the whole app is production-ready until that is completed.

- Hardened the new Own Orders public wrapper to return the exposed `public.orders` composite type while delegating reads to the canonical Own-only store; the corresponding follow-up migration is applied and committed.


## Final owner directive — complete product scope and experience (2026-12-30)

- Owner confirmed that they do not code; agent is responsible for end-to-end engineering, source changes, relevant documentation, integration, testing/build verification and truthful delivery reporting.
- Product ambition: a category-leading, futuristic, premium and operationally complete business platform. “Alien-level” visual direction means exceptional polish and distinctiveness without sacrificing legibility, accessibility, performance or trust.
- Binding scope references added: `docs/COMPLETE_CAPABILITY_CATALOG.md` and `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md`.
- This is a scope/design directive only. It does not claim new business features, backend migrations, builds or tests are implemented. Existing status and blockers remain authoritative.
- Next execution: expand/sequence the capability tracker against the catalog, then implement the earliest safe unblocked capability in a coherent batch. Maintain existing branch, production and verification gates.

## Production readiness directive recorded (2026-12-30)

The binding acceptance and autonomous delivery contract is docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md. Routine local tests, lint/static analysis, compilation and build verification are authorized and expected; this supersedes the earlier blanket pause on those routine checks. Production deployment/release, destructive production operations, security-posture changes and unresolved owner-only business policies remain approval-gated. This documentation update does not itself complete any application capability or establish production readiness. Continue from the earliest incomplete, unblocked tracker item and record evidence against the acceptance gates.

## Owner roadmap and canonical design system expansion (2026-12-30)

- Read the owner-supplied `MM_BAZAAR_3_BUSINESS_MODELS_ROADMAP.md` and reconciled its Own, Supplier, Reseller, isolation, finance, navigation, integration and unresolved-policy requirements against the existing product scope.
- Expanded `docs/COMPLETE_CAPABILITY_CATALOG.md` with required workspace navigation, end-to-end lifecycle coverage, channel contracts and universal acceptance rules.
- Expanded `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md` with canonical dark/light color tokens, MM BAZAAR gold brand accent, distinct Own/Supplier/Reseller colors, semantic status palette, chart colors, typography, spacing, component and screen acceptance rules.
- Linked both standards from README. These are binding requirements, not implementation claims.
- **No Android source, Supabase schema/data, runtime behavior or APK was changed by this documentation batch.**
- Next: expand capability-level tracker coverage, then implement the existing app's canonical theme tokens and continue the earliest safe, unblocked end-to-end module. Routine local verification is authorized under the production-readiness standard.



## Initial Android design token implementation (2026-12-30)

- Added `app/src/main/java/com/mmbazaar/admin/core/design/AdminDesignTokens.kt` as the shared neutral token source for canonical dark/light palettes, sector identity, semantic status, chart series, spacing, radius, touch targets and motion timing.
- Migrated `feature/ownbusiness/dashboard/presentation/OwnDashboardView.kt` palette and `OwnBusinessWorkspaceActivity.kt` shell canvas/surface/text colors to those tokens. Business logic, repositories, permissions and Supabase were not changed.
- UX-SYS-001 is PARTIAL CODE COMPLETE / NOT VERIFIED, not accepted. Remaining work: migrate all app screens/components, add accessible component states, contrast and responsive validation, reduced-motion behavior and automated coverage.
- Android debug build workflow was triggered on the latest source commit; result is pending. No production release or APK publication occurred.

## Admin workspace design token migration expansion (2026-12-30)

- Extended token consumption across `MainActivity`, `BusinessSectorActivity`, `GlobalOverviewActivity`, `PeopleManagementActivity`, `AdminActivityActivity`, `SupplierManagementActivity`, `SupplierCatalogActivity`, `SupplierOrdersActivity`, `SupplierFinanceActivity`, `ResellerBusinessActivity`, `OwnBusinessWorkspaceActivity` and `OwnDashboardView`.
- Neutral canvas/surface/text, workspace accents and semantic success/warning/error colors now reference `AdminDesignTokens` in these shell and top-level screens. The login's decorative background and all remaining feature-level components are not yet fully tokenized.
- Updated `.github/workflows/build-apk.yml` to run `:app:testDebugUnitTest` and `:app:lintDebug` before `:app:assembleDebug`. The latest workflow run must complete before any verification result is recorded.
- UX-SYS-001 remains PARTIAL CODE COMPLETE / NOT VERIFIED. No Supabase schema, financial rule, business repository or permission behavior changed.

## Feature-level design token adoption (2026-12-30)

- Migrated neutral and semantic color references in all current Own, Supplier and Reseller feature `*View.kt` files to `AdminDesignTokens`: Own Customers/Finance/Inventory/Orders/Products/Purchases; Supplier Management; Reseller Catalogue/Dashboard/Eligibility/Orders/Policy/Profiles.
- Static source inspection confirmed each listed view imports the token object and no longer contains the targeted duplicated neutral/status RGB literals. This is a source inspection only, not a compile or UI verification result.
- UX-SYS-001 remains PARTIAL CODE COMPLETE / NOT VERIFIED. Remaining work includes sector accent application within relevant components, typography/spacing/shape migration, reusable component states, light/dark parity, accessibility, responsive/Bengali overflow, contrast, reduced motion and visual/device regression.
- Latest CI run for source commit `5584931510114ada1e3def9116871e5a2747b5be` is pending; the updated workflow includes unit tests, lint and debug APK assembly.

## UI token migration CI defect and correction (2026-12-30)

- First full CI run `52714424093` failed during Kotlin compilation because a compact conditional in `ResellerPolicyView.kt` lost whitespace around the `else` branch during palette replacement. No tests or lint could complete after compilation failed, and APK assembly was skipped.
- Corrected the conditional in commit `14d47d63098ace3a9d75f87dab1ab0e9b8ea7a32`. The replacement workflow run is queued; do not mark the batch verified until unit tests, lint and debug APK assembly complete successfully.

- Latest rerun: GitHub Actions run `52714621558`, source commit `14d47d63098ace3a9d75f87dab1ab0e9b8ea7a32`; currently IN PROGRESS in `:app:testDebugUnitTest :app:lintDebug`. APK assembly has not yet started.

## Owner authorization — full-scope MM BAZAAR execution (2026-12-30)

- Owner explicitly authorized complete MM BAZAAR project execution and directed that routine permission must not be requested again.
- Recorded binding scope and safeguards in `docs/OWNER_AUTHORIZATION_AND_EXECUTION_POLICY.md`; also added the directive to `MASTER_INSTRUCTION.md`, `docs/BUSINESS_RULES.md` and `docs/AGENT_HANDOFF.md`.
- Approved Reseller policies: verified registered reseller identity for WhatsApp intake; collection remains Pending Verification until evidence is verified; payout requires Delivered Order + Reconciled Collection; no automatic return/refund/deduction without a supported rule.
- Required additive production migrations and deployments are pre-authorized subject to exact-change review, backup/recovery, security and verification gates. Preserve data, do not incur new paid-service charges, and never expose secrets or invent unresolved financial rules.
- This documentation commit records authorization only; it does not itself apply a migration, deploy a service or change production data.


## Reseller customer collection reconciliation — 2026-12-30

- Added an additive SQL migration for Pending Verification, immutable review history, idempotent recording and Admin-only Reconciled/Rejected decisions with mandatory evidence notes.
- Wired the Reseller Orders Android repository, controller, order detail UI and Admin workspace action to the new contract.
- This is implementation in GitHub source only. CI for the latest commits was queued at checkpoint time; no tests, lint, APK, live Supabase migration or device verification is claimed as complete.
- Reseller Collection remains PARTIAL / NOT VERIFIED until all backend and runtime acceptance checks pass.

## Five-chat coordination setup (2026-12-30)

- Added owner-authorized orchestration protocol: `docs/MULTI_CHAT_ORCHESTRATION.md`.
- Added coordination records: `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md`.
- Five scoped branches are provisioned from the orchestration baseline: Own, Supplier, Reseller, Backend/Security and QA/Integration. The newer owner instruction supersedes older main-only/no-branch/no-PR text; team commits go to their assigned branch and are integrated only through reviewed PRs to `main`.
- ChatGPT chats are invocation-driven and do not remain active in the background. File reservations are advisory, not atomic locks. No feature task was claimed during bootstrap.


## Supplier operational reporting continuation — 2026-12-30

- Added an Operational Report action to Supplier Management and a dedicated CSV projection covering supplier profiles, product counts/status/stock/catalogue commercial fields, supplier-order statuses, item quantities and courier/tracking references.
- The report loads product and order data in bounded 50-row pages, preserves the distinction between no order permission and zero orders, excludes customer PII, and does not present COD, revenue, cash, commission, receivable, delivery-payer or SLA assumptions.
- Source paths: `SupplierManagementActivity.kt`, `feature/supplier/domain/SupplierOperationalReportCsv.kt`, and `feature/supplier/domain/SupplierOperationalReportCsvTest.kt`.
- PR #14 merged automatically as `70a97b120c82d24a5da3e09ec3ec45cefb7de874`. Exact-head CI run `52755071863`: Unit tests SUCCESS, Android lint SUCCESS, Debug APK SUCCESS. Artifacts: APK `18241683475`, unit tests `18241658538`, lint `18242836935`.
- `team/supplier` synchronized to main with merge commit `f8772ad1f71b858fce1085760937365396c18946`; branch compare confirms 0 behind and no file diff.
- Remaining dependencies: ResellHat import awaits Admin API-key configuration; immutable supplier commercial checkout snapshots await Backend & Security migration/contract and User App/Website integration; supplier lifecycle writes await approved transition policy and guarded backend contract; COD/adjustment workflows await backend schema and explicit payer/adjustment policy.
- Device/runtime and live supplier data acceptance remain NOT VERIFIED.

## Supplier overview pagination continuation — 2026-12-30

- Supplier landing-page operational counts now iterate catalogue and supplier-order data in bounded 50-row pages rather than loading all products/orders into a single in-memory list.
- Product counts are accumulated per page; order counts use the scoped page queue and reject a non-advancing cursor. Order reads remain permission-gated.
- This is a client-side memory/query-bound improvement only. No schema, business policy, financial treatment or supplier lifecycle mutation changed.
- Source: `app/src/main/java/com/mmbazaar/admin/SupplierManagementActivity.kt`.
- Status: CODE COMPLETE / NOT VERIFIED; no tests/build/CI or device/runtime verification initiated.
