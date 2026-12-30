# FEATURE TRACKER — CAPABILITY INVENTORY AND MIGRATION STATUS

**Target:** MM BAZAAR FINAL ADMIN APP  
**Write branch:** `main` only  
**Scope authority:** Target architecture and approved feature plan. Source Admin App is the Existing Functionality Reference Source, not the full feature specification.

## 1. Three-sector target inventory

The single Android app has three separately governed sectors:
- **MM BAZAAR** — Own Business.
- **MM BAZAAR (Supplier)** — Supplier Business.
- **MM BAZAAR (Reseller)** — Reseller Business.

Core administration and neutral platform capabilities support the sectors without merging their business rules or ledgers.

## 2. Source classification

Use one classification per logical capability, based on current source/backend evidence:
- `EXISTING_AND_WORKING` — reuse proven UI/components/logic/adapters/tests.
- `EXISTING_BUT_INCORRECT_OR_INCOMPLETE` — preserve safe parts, correct defects and complete gaps.
- `MISSING_FROM_SOURCE` — develop because Target scope requires it.
- `DUPLICATE_OR_RETIREMENT_REVIEW` — investigate; no retirement without evidence and explicit approval.
- `NOT CLASSIFIED` — audit evidence is not yet sufficient.

## 3. Required capability record

Every feature and meaningful sub-feature must have a record with all fields below. Add rows or link a detailed inventory document as the source audit progresses.

| Field | Required evidence |
|---|---|
| Capability ID | Stable unique identifier |
| Sector / canonical owner | MM BAZAAR / Supplier / Reseller / Core and one owner |
| Target requirement | Approved target capability and acceptance criteria |
| Source location | Repository, module, file, screen/route, actions and callers; or evidence of absence |
| Existing functionality | Observed user behavior, validation, states and transitions |
| Source classification | A/B/C or duplicate review; no guesses |
| Reusable code | UI/components/navigation/logic/adapters/tests and why safe |
| Required corrections | Root cause, defects, security/financial issues |
| Missing capabilities | Target-required behavior absent from source |
| Backend dependencies | Tables/views/RPCs/triggers/RLS/Edge Functions/APIs/external services |
| Permissions and data ownership | Sector/module/action/record scope and canonical data writer |
| Target location | Target owner, module/package/path and public contract |
| Independence requirements | Allowed/forbidden imports, calls, writes, state/config boundaries |
| Test cases | Domain, UI/state, contract, permission, integration, financial and regression cases |
| Test evidence | Exact run/result; unrun checks clearly marked |
| Migration status | NOT AUDITED / AUDITED / MAPPED / READY / MIGRATED / TESTING / VERIFIED / ACCEPTED / BLOCKED |
| Open decisions / risks | Business-policy, access, integration and safety blockers |

## 4. Target capability map — initial status

These are target capability groups, not claims of source audit or implementation. Unless explicit evidence is linked, source classification is **NOT CLASSIFIED** and migration status is **NOT AUDITED**.

| ID | Sector / area | Capability group | Source classification | Migration status | Acceptance focus |
|---|---|---|---|---|---|
| CORE-000 | Core | Android app foundation/bootstrap shell | AUDITED (target structure) | CODE COMPLETE / NOT VERIFIED (Android shell, composition root and navigation) | Manifest, BuildConfig Supabase configuration injection, Application composition root, lifecycle sign-in shell, role-aware sector routing, feature packages and Admin/Supplier/People/Activity/Overview screens are wired. Android build/runtime verification remains paused by owner instruction. |
| CORE-001 | Core | Authentication and session | AUDITED (expanded partial) | CODE COMPLETE / NOT VERIFIED (Admin sign-in/session + action-based route); Staff sign-in BLOCKED by self-read RLS | Existing Auth client, Keystore token store, serialized session coordinator and identity resolver are wired into MainActivity. Admin identity requires explicit is_blocked=false; MainActivity restores/signs in/out and opens role-allowed sectors. Staff session projection is ready but live staff RLS has no self-read policy, so non-Admin staff cannot resolve identity; no production RLS change made. Sign-in copy now states this blocker. |
| CORE-002 | Core | Sector access and navigation | AUDITED (partial) | CODE COMPLETE / NOT VERIFIED (role-aware sector routing; Admin-only Reseller workspace) | BusinessSectorActivity allows only action-authorized routes: Own Business requires product+order permissions; Supplier Business opens product management for product roles or directly opens supplier orders for order-only roles. Admin People, Activity and Reseller workspace routes are Admin-only. Reseller user/staff access remains blocked pending authenticated reseller identity and role contract. |
| CORE-003 | Core | Admin/staff/roles/permissions | AUDITED (partial) | CODE COMPLETE / NOT VERIFIED (read-only customer/guest/staff directory + role matrix); identity mutations BLOCKED | Added Admin-only PeopleManagementActivity with paginated/searchable registered customer, guest order-contact and staff directories, CSV export and a live client role/action matrix. Customer profiles whose id matches either staff.id or staff.uid are excluded to prevent auth-trigger-created staff/customer duplicates. Customer block/unblock is not exposed because legacy admin_set_user_blocked updates users by id without excluding staff. Staff invite/provisioning, activation and role changes remain blocked: no safe transactional Auth/staff contract or guarded write RPC exists. No identity, Auth, RLS or production data mutation. |
| CORE-004 | Core | Notifications and activity logs | AUDITED (partial) | CODE COMPLETE / NOT VERIFIED (read-only activity + zero-stock alerts); push BLOCKED | Added Admin-only paginated/searchable activity log view from activity_logs SELECT RLS and a separate in-app out-of-stock list for active Own and Supplier products (stock <= 0 only). CSV export is available. Legacy 1..10 low-stock threshold and pending category-review notifications were not reused because no approved target threshold/review workflow exists. No push-token/device-subscription backend or generic notification RPC/table exists. No activity insert/update/delete or notification mutation. |
| OWN-001 | MM BAZAAR | Dashboard | EXISTING_BUT_INCORRECT_OR_INCOMPLETE | UI CODE COMPLETE / NOT VERIFIED | Rebuilt the Own-only dashboard UI with branded hero, refresh/orders/products actions, live active-product, stock-unit, stock-valuation and zero-stock KPI cards, active/inactive product chart, and Own order count/stored-order-total summary. Uses only Own product directory, Own inventory snapshot and the guarded Own-attributed order summary repository; no cross-sector global order feed or invented financial metrics. Stored order total is not Cash Received or Revenue. The order summary RPC migration 20261229158000 remains unapplied; unavailable order metrics fail closed. Customer count, verified sales/collection analytics, recent orders, popular items and complete finance analytics remain open. NOT VERIFIED: build/tests paused by owner instruction. |
| OWN-002 | MM BAZAAR | Products/catalog/search | CODE COMPLETE / NOT VERIFIED | MIGRATED (code scope complete; NOT VERIFIED) | Own catalogue list/search by title, brand, description and category; category and active/inactive filters; create/edit; guarded active toggle; category selection; previous/selling price, brand, description; secure HTTPS image preview; bounded image picker compression and guarded upload; two-decimal price validation; no stock/cost writes |
| OWN-003 | MM BAZAAR | Inventory/stock movements/adjustments | CODE COMPLETE / NOT VERIFIED | MIGRATED (code scope complete; NOT VERIFIED) | Current own-stock projection and stock valuation; guarded stock adjustment RPC with underflow protection; purchase and adjustment history loaded through deployed admin_get_own_inventory_summary RPC; searchable movement history with stock before/after, quantity, cost snapshot, vendor/invoice/reason/date; CSV history export; no direct ledger writes |
| OWN-004 | MM BAZAAR | Purchases and costs | CODE COMPLETE / NOT VERIFIED | MIGRATED (code scope complete; NOT VERIFIED) | Purchase entry with product validation, quantity/vendor/invoice/note and two-decimal weighted-average cost policy; guarded admin_record_own_product_purchase RPC is sole purchase/stock/cost writer; recent 100 purchase ledger records loaded from deployed admin_get_own_inventory_summary; searchable history and CSV export; no destructive edit/delete |
| OWN-005 | MM BAZAAR | Orders and customers | CODE COMPLETE / NOT VERIFIED (read-only isolated queue) | CODE COMPLETE / NOT VERIFIED for bounded 50-row paging, load-more, search, status filter, detail and CSV; lifecycle writes BLOCKED | Queue reads only the dedicated Own-attributed RPC, ordered by created_at/id; mixed/unclassified baskets remain excluded. Android now requests 50-row pages and exposes load-more. Order lifecycle, refunds and courier mutations remain blocked pending approved business transitions/contracts. Canonical Own order migration is not live-applied; no production data/schema changed. |
| OWN-006 | MM BAZAAR | Sales, collections and delivery | CODE IN PROGRESS (collection ledger read slice + courier/refund/source metadata projections) | PARTIAL IMPLEMENTATION (read-only ledger and order metadata; sector Sales aggregation and delivery execution BLOCKED) | Customer collections are read from own_customer_collections under Finance RLS with offset pagination, search and CSV export; Finance shows loaded collection/expense totals separately, not Profit/Cash Balance. admin_get_orders() returns orders.* for all Admin-managed orders. Android now maps source/order_source, delivery_zone, courier_info, refund_status and refund_reason; detail/CSV expose saved values. Current live order rows have no courier_info keys, and source enum semantics/Own ownership mapping are not confirmed. Therefore sector Sales/Delivery totals are withheld rather than mixing Own with Supplier/Reseller orders. Revenue recognition, payment verification/reconciliation, courier booking/status mutation and delivery-cost payer remain blocked on explicit rules and guarded contracts. Code changes CODE COMPLETE / NOT VERIFIED for read-only projections only. |
| OWN-007 | MM BAZAAR | Expenses, finance and reports | CODE COMPLETE / NOT VERIFIED (expense/collection ledger slice; idempotent receipt retry source added) | MIGRATED (expense entry, pagination/search, collection search/export and append-only receipt source); live Own migrations and financial summary remain BLOCKED/PENDING | Admin/Manager-only Own expense ledger; customer collections require complete all-Own orders; receipt writes now carry an actor-bound UUID request key, exact retries return the original receipt and mismatched payload reuse is rejected. Client retry retains the same key in-process only. Migration `20261229159900` is pending live approval; no live schema change. No approved cash/profit/reconciliation summary contract; no destructive expense/collection mutation. |
| SUP-001 | Supplier | Supplier management/API/configuration | CODE COMPLETE / NOT VERIFIED (profile CRUD, markup configuration, ResellHat credential setup path) | Global BusinessSectorActivity routes Supplier independently. Supplier profile list/search/create/edit covers contact/API endpoint/integration identifier and configured `profit_percent`. ResellHat credentials are written only through the Admin-only Edge Function into `private.supplier_integration_secrets`; the table and service-role-only RPCs are applied in the approved Supabase project. API key itself remains unconfigured in live data. Existing commission/settlement policy is not inferred from markup. |
| SUP-002 | Supplier | Product import/catalogue/pricing | CODE COMPLETE / NOT VERIFIED (catalogue, ResellHat API import/sync code and deployed Edge Function v3); actual import pending API-key setup; checkout snapshots NOT COMPLETE | Catalogue supports supplier/category/active/stock filters, metadata search, sorting, HTTPS image previews, CSV and bounded 50-row load-more via authenticated `admin_get_supplier_products`. ResellHat sync uses an Admin-only JWT-verified Edge Function, stores credentials in the private schema through service-role-only RPCs, paginates the supplier API, preserves existing activation choices and imports new products inactive. The credential guard now reads the scalar RPC result correctly and duplicate external IDs are deduplicated before upsert. Integration migrations `20261229160000`, `20261229160010`, `20261229160020` are applied; Edge Function v3 is ACTIVE. Live project currently has no supplier profile, supplier product or stored ResellHat key, so sync awaits API-key setup in Admin Supplier Catalogue. Migration `20261229159500` remains unapplied; checkout still needs immutable supplier cost/markup/customer-price/delivery snapshots and User App/Website propagation. |
| SUP-003 | Supplier | Orders/forwarding/fulfillment status | AUDITED (partial) | CODE COMPLETE / NOT VERIFIED (read-only queue + WhatsApp handoff + bounded paging); tracking mutations BLOCKED | Supplier queue groups only explicit order-time supplierId snapshots; no current-catalogue fallback. Reads authenticated `admin_get_orders` in deterministic 50-order pages and only fetches canonical supplier fulfillment rows for those page order IDs. Search, supplier/status filters, customer/product/tracking details, filtered CSV and guarded user-initiated WhatsApp handoff remain available. Handoff is limited to unrecorded/explicitly not_ordered rows on non-terminal customer orders; it is not supplier acceptance or delivery. Status/courier/tracking writes remain blocked until approved transition policy and guarded write contract exist. No schema or data mutation. |
| SUP-004 | Supplier | Earned profit/receivable/remittance | AUDITED (partial) | CODE COMPLETE / NOT VERIFIED (confirmed-profit, remittance and partial-allocation ledger) | Added Supplier Finance screen and repository over existing finance-RLS tables: supplier_earned_profit, supplier_remittances, supplier_remittance_allocations and supplier_delivery_expenses. Confirmed Earned Profit requires a manually entered supplier-agreement basis/amount and optional rate; candidates are only Delivered/Completed order-item snapshots with exact supplierId and configured supplier rules, then the guarded RPC revalidates all conditions. Actual remittance is recorded via guarded RPC; explicit partial allocations reduce only the selected confirmed profit and backend checks supplier identity and both remaining balances. UI separately displays Earned Profit, Cash Received, Supplier Receivable, unallocated remittance and delivery expense. No commission formula inferred; Supplier COD excluded. No schema/RLS/data changes. |
| SUP-005 | Supplier | COD settlement/delivery expense/adjustments | AUDITED (partial) | BLOCKED (live target COD/adjustment tables and RPCs absent; payer policy unresolved) | Live final Supabase schema currently exposes no supplier COD settlement or supplier settlement adjustment tables/RPCs. `supplier_delivery_expenses` exists with finance-RLS read access and is displayed separately in SUP-004. No delivery payer/advance field or approved payer rule exists. Do not create COD write paths, settlement adjustments or infer COD as MM BAZAAR cash/revenue. |
| SUP-006 | Supplier | Supplier reports/dashboard | AUDITED (partial) | CODE COMPLETE / NOT VERIFIED (non-financial overview and paginated operational CSV report) | Supplier landing view retains profile/product/active/out-of-stock/order/tracking counts. PR #14 adds a permission-aware operational CSV report with supplier-level counts, product identity/status/stock/catalogue price/delivery charge and order status/item quantity/courier/tracking rows; data loads in bounded 50-row pages, omits customer PII, and does not infer financial/SLA metrics. Exact-head CI run 52755071863 passed Unit tests, Android lint and Debug APK; auto-merge PR #14 commit 70a97b120c82d24a5da3e09ec3ec45cefb7de874. Device/runtime and live-data acceptance remain NOT VERIFIED. |
| RES-001 | Reseller | Reseller profiles/approval/access | MAPPED (partial) | CODE COMPLETE / NOT VERIFIED (Admin profile CRUD, approval, status history, search and per-reseller markup) | Dedicated reseller profiles and append-only status history; Admin-only approval/activation/suspension/rejection; authenticated Reseller identity binding and external account onboarding remain BLOCKED. |
| RES-002 | Reseller | Product eligibility, source base price and reseller percentage pricing | MAPPED (partial) | CODE COMPLETE / NOT VERIFIED (Admin source sync, catalogue edit/publish, per-reseller eligibility and pricing-policy enforcement) | Reseller-owned catalogue snapshots preserve Own/Supplier source provenance and authoritative base price. Admin assigns published products per active reseller. Backend enforces global/per-reseller/per-product/per-reseller-product markup, min/max, customer-price calculation and separate delivery overrides. External client-safe publication and order-time snapshots remain BLOCKED on authenticated Reseller identity and verified App/Website contracts. |
| RES-003 | Reseller | Reseller App/Website/WhatsApp order intake | AUDITED (partial) | PARTIAL / NOT VERIFIED (authenticated App/Website intake, immutable order snapshots, idempotent client request ID and separate Admin queue; WhatsApp inbound intake absent) | Migration 20261229141000 accepts reseller_app/reseller_website only, binds the active authenticated reseller, resolves eligible products server-side, ignores client-supplied price/ownership/delivery and snapshots base price, markup, customer price and delivery. Unique (reseller_id,client_request_id) makes order submission idempotent. Admin queue uses an Admin-only guarded paginated RPC. No WhatsApp inbound/webhook order contract exists yet. |
| RES-004 | Reseller | MM BAZAAR customer collection | AUDITED (partial) | PARTIAL / NOT VERIFIED (append-only Admin-recorded collection events; payment verification, reconciliation and retry idempotency absent) | Migration 20261229141000 creates an RLS-isolated customer_collection_events ledger and Admin-only guarded RPC that records positive actual receipts with method, reference, actor and timestamp. Admin queue separately aggregates/displays recorded collection events and asks Admin to confirm money was actually received. No payment-provider verification or request-idempotency contract exists; retry after an ambiguous network result could duplicate an event. Do not infer outstanding balance, overpayment, refund or settlement policy. |
| RES-005 | Reseller | MM BAZAAR fulfilment and reseller-borne delivery charge | AUDITED (partial) | BLOCKED (policy settings and per-item snapshots exist; charge allocation semantics and fulfilment/courier workflow are incomplete) | Policy permits per_product/per_order delivery scope and default/per-product overrides. Order intake snapshots scope and each item's delivery charge; reseller bears this charge separately from customer product subtotal. Current order schema has no aggregate delivery total or courier assignment/status evidence. Do not infer whether per_product means per unit or per line, how per_order is allocated across lines, or carrier booking/status rules. |
| RES-006 | Reseller | Base entitlement, reseller payable and payout | AUDITED (partial) | BLOCKED (payout eligibility configuration only; payable/settlement ledger and payout execution absent) | Reseller pricing snapshots preserve source base price and reseller markup. Admin policy stores payout eligibility event and waiting days, but no payable ledger, payout transaction, partial settlement, reversal or reconciliation RPC exists. Delivery charge is reseller-borne but exact deduction/allocation and payout timing/formula remain unresolved. Do not calculate or post payouts until these rules and an auditable ledger contract are approved. |
| XSEC-001 | Cross-sector | Authorized global overview | AUDITED (target contracts) | CODE COMPLETE / NOT VERIFIED (non-financial operational counts) | Added Admin-only GlobalOverviewActivity with Own and Supplier counts kept in separate sections: Own product count, stock units and active zero-stock count; supplier profile count, product count, active product count, active zero-stock count and supplier-order rows/tracking-unrecorded rows/explicitly not-ordered rows. Supplier-order rows are explicitly not unique customer orders. No GMV, revenue, COD, cash, commission or receivable is aggregated. Existing sector repositories and RLS/RPC contracts are reused; no backend/schema change. |
| XSEC-002 | Cross-sector | Integration/security/regression | NOT CLASSIFIED | NOT AUDITED | Contracts, RLS, permissions and isolation |

* OWN-001 status is based on the recorded source audit checkpoint. It is not an implementation or acceptance claim. OWN-005 is not blocked by Dashboard; it requires its own source, backend, permission and business-rule mapping.

## 5. Mandatory capability delivery workflow

`AUDIT → CLASSIFY → MAP → DESIGN → REUSE / CORRECT / DEVELOP → IMPLEMENT → TEST → REGRESSION TEST → VERIFY → ACCEPT`

There is no Dashboard-first hard gate. Dashboard is one feature, not a prerequisite for Orders or unrelated work. Select the next capability by its own readiness, dependencies, risk and product value. A blocker applies only to the capability that genuinely depends on the unresolved item. The Supplier recognition policy remains binding: Earned Profit only when delivered and commission confirmed due; unpaid amount is Receivable; actual remittance is Cash Received and reduces receivable; Supplier COD is never MM BAZAAR cash or revenue.

## 6. Status semantics

- NOT AUDITED: no adequate source/backend audit.
- AUDITED: observed source/backend evidence recorded.
- MAPPED: canonical target owner/path and dependencies documented.
- READY: requirements/design/dependencies/test criteria ready.
- MIGRATED: code integrated into Target.
- TESTING: checks in progress.
- VERIFIED: applicable checks actually passed with evidence.
- ACCEPTED: all acceptance criteria and required gates passed.
- BLOCKED: unresolved business rule, dependency, access or safety issue prevents progress.

A plan, file copy, placeholder, unexecuted test or old summary is not verification. Update this tracker and linked independence audit after each bounded capability.


## Continuous execution rule

This tracker is the operational source for selecting the next task. On owner instruction “কাজ চালিয়ে যাও” / “continue”, resume the earliest incomplete, unblocked capability in dependency order, verify its evidence, implement it when authorized, test it, and update its record. Do not repeatedly restart audits or ask the owner to select routine tasks. Keep audit, mapping, implementation, test, verification and acceptance states separate. Dashboard does not gate Orders; record concrete per-capability dependencies and continue all unrelated safe work. Follow `docs/CONTINUOUS_EXECUTION_PLAN.md`.


## Continuous execution rule

This tracker determines the next engineering task. On “কাজ চালিয়ে যাও” / “continue”, resume the earliest incomplete, unblocked capability in dependency order, verify its evidence, implement when authorized, run tests and update this record. Do not restart verified work or repeatedly ask the owner to select routine tasks. Keep audit, mapping, implementation, test, verification and acceptance states distinct. Dashboard does not gate Orders; record concrete per-capability dependencies and continue safe work. Follow `docs/CONTINUOUS_EXECUTION_PLAN.md`.


## 7. Source Admin Dashboard audit checkpoint — 2026-12-29

**Source repository:** `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`, `main` commit `61238507665b0f7abcc3828fe9992548359a946a` (read-only).  
**Target repository checkpoint before this documentation update:** `main` commit `d97fd825884361cb94f4b2c0e0864ad29dbf14a1`.

OWN-001 is classified `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`: the source contains a substantial Dashboard with independent sections, lazy dataset loading, realtime refresh, sales analytics, metrics, executive overview, reports and financial RPC integration. Current code evidence also shows material financial-labeling and presentation issues that must not be copied unchanged.

Audited source locations:
- `feature/dashboard/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/DashboardViewModel.kt` (blob `152f97d62d0b6f8c0b587639da2501c4059d1135`): section-specific dataset loading, mutex-protected refresh, realtime table refresh, separate section load states; finance refresh table set currently includes `supplier_cod_settlements` and `supplier_remittances` but not `supplier_settlement_adjustments`.
- `feature/dashboard/dashboard-domain/src/main/kotlin/com/mmbazaar/admin/domain/dashboard/DashboardSalesAnalyticsPolicy.kt` (blob `480c58cf2605e64ddfbfac06137f21a7ff5b9285`): Dhaka business-date conversion, delivered/completed filtering, approved-refund exclusion, customer-payable metric explicitly described as GMV-style rather than MM BAZAAR cash revenue.
- `feature/dashboard/dashboard-domain/src/main/kotlin/com/mmbazaar/admin/domain/dashboard/DashboardStatsMapper.kt` (blob `b285ab3a52cd328f17669314ff801f928e950472`): maps financial RPC fields into DashboardStats; unique customer count also merges users, orders and chats.
- `feature/dashboard/dashboard-domain/src/main/kotlin/com/mmbazaar/admin/domain/dashboard/DashboardInventorySummaryMapper.kt` (blob `3eb0b7b676c8194f38e84061e99c2652501440f9`): inventory projection intentionally filters to own products; supplier catalogue is not treated as warehouse stock.
- `feature/dashboard/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/ExecutiveOverviewSectionFragment.kt` (blob `862b2ede2ec92bf0933e4a3080a801ad86cff6ef`): executive charts and range controls; code labels the period gross-profit value into the `tvExecRevenue` view, hides month/processing views, and derives charts from delivered customer-payable/order-item snapshots.
- `feature/dashboard/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/StatisticsMetricsSectionFragment.kt` (blob `4bd9a66576914febe076795f72f723c0bf0fb3bd`): displays supplier amount with Bengali label “সাপ্লায়ার থেকে সংগৃহীত” and compares it with remittance; this wording risks presenting supplier-collected COD/product value as MM BAZAAR cash received.
- `feature/dashboard/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/ReportCenterSectionFragment.kt` (blob `6d168d654c0a55c651ef96caa8519d27e60f0eea`): date range controls and PDF/XLSX/HTML/image export; initial date calculations use default `Calendar` timezone and need explicit business-timezone verification.
- `feature/finance/finance-data/src/main/kotlin/com/mmbazaar/admin/data/finance/SupabaseFinanceRepository.kt` (blob `f1af0954def3a9fb4eef6b7e80d91bcf6082e3e6`): calls `admin_get_dashboard_financial_summary`; expense pagination; expense insert and delete.
- `supabase/migrations/20261227141152_dashboard_supplier_percentage_profit.sql` (blob `2246b3dbc1f6cd547ee5e269c403cb4d4e22fe65`): RPC includes supplier product sales under backward-compatible `supplier_collected`, excludes supplier COD from cash/revenue by SQL comment, computes supplier expected profit from item sale-price less purchase-price snapshots, sums remittances, and currently does not apply `supplier_settlement_adjustments` in its summary calculation.
- `supabase/migrations/20261227141112_supplier_percentage_only_profit_ledger.sql` (blob `597cd6b6858afe505e23b1ee61303f0f88ce19e8`): supplier settlement RPC computes delivered-item markup and remittance due; legacy COD/adjustments are exposed for audit but excluded from profit/due. This is source implementation evidence only, not proof that the formula matches every current supplier agreement or that migrations are deployed.

Initial correction/reconciliation items (not accepted findings until all callers/backend/runtime are checked):
1. Remove/rename any Dashboard presentation that describes supplier-collected COD or supplier product sales as MM BAZAAR “collected” cash.
2. Trace the Executive Overview revenue/profit view IDs and labels; verify that values are not bound to misleading labels.
3. Reconcile Dashboard total-sales, revenue, expenses and net-profit definitions by sector and payment ownership; do not treat combined product GMV as MM BAZAAR cash revenue.
4. Trace `supplier_settlement_adjustments` semantics and decide only from approved rules/contracts whether and where it belongs; refresh behavior currently omits that table.
5. Verify report date-range timezone and inclusive/exclusive boundaries using Asia/Dhaka.
6. Verify supplier commission due against each supplier's configured agreement; SQL markup formula alone is insufficient approval.
7. Verify order status completeness, refund/partial refund behavior, duplicate counting, source records, RLS and authenticated Admin RPC execution.

**Tests:** none run in this source-only audit checkpoint. No Android build, UI/runtime test, SQL execution, live RPC call, authenticated permission test or financial reconciliation was performed. Dashboard remains audited but not implemented/verified; it does not block Orders.


## 8. Owner direction update — 2026-12-29

The owner explicitly removed the Dashboard-first acceptance gate. Do not treat Dashboard as a prerequisite for Orders or as the project-wide priority. Retain the existing Dashboard audit findings as completed audit evidence; do not repeat that audit without changed/stale evidence or a specific implementation need. Continue building the new Admin App according to the target architecture, three-sector business rules, capability ownership, verified backend contracts, security and test requirements. Select work by actual dependency/readiness and continue unrelated safe capabilities while any one item is blocked. Financial correctness and per-feature acceptance remain mandatory; only the artificial Dashboard sequencing gate is removed.


## 9. Android foundation implementation checkpoint — 2026-12-29

Target `main` now contains the initial Android source scaffold. Added `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, `.gitignore`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml` and `app/src/main/java/com/mmbazaar/admin/MainActivity.kt`. Details and constraints are recorded in `docs/ANDROID_FOUNDATION.md`.

CORE-000 is MIGRATED only in the narrow sense that initial scaffold source is integrated into Target. It is **not VERIFIED or ACCEPTED**: Gradle compilation, lint, tests, install and runtime checks were not run because this environment has no Gradle executable or Android SDK. No authentication, Supabase integration, role/sector/action permissions, business workflow, business data access or backend change was implemented. Do not treat the bootstrap screen as a production-ready Admin experience.

Build baseline follows the read-only source Admin app's declared AGP 8.10.0/Kotlin 2.2.10 baseline; Target compile/target SDK 36, min SDK 23 and Java 17. Compatibility remains unverified until a real Android build is run.


## 10. CORE-001 Authentication/session source and backend audit — 2026-12-29

**Source Admin:** `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP` main `61238507665b0f7abcc3828fe9992548359a946a`, read-only.

Inspected source components:
- `feature/auth/auth-domain/.../AuthRepository.kt`: session/login contract and sign-out.
- `feature/auth/auth-ui/.../AuthViewModel.kt`: session-presence check and repository delegation.
- `feature/auth/auth-ui/.../LoginActivity.kt`: email/password login, existing-session verification, optional biometric prompt and post-verification navigation.
- `feature/auth/auth-data/.../SupabaseAuthRepository.kt`: signs in through Supabase client, reads `users` then `staff`, checks blocked/active state and maps admin/staff role.
- `core/data/.../SupabaseClient.kt`: custom REST/Auth client, refresh mutex, AES-GCM session persistence using Android Keystore, REST/RPC calls and Realtime connection. Public publishable-key usage is not a service-role credential; no secret copied into Target.

**Live backend read-only evidence:** Supabase project `mm-bazaar` reports `ACTIVE_HEALTHY`, Postgres 17.12. Tables `public.users` (15 rows at inspection) and `public.staff` (4 rows) both have RLS enabled. Inspected policies: users can read their own row or users visible to `private.can_manage_users()`; staff can read their own row (id = auth.uid) or Admin; staff mutations and full access are Admin-only. User self-insert is constrained to role `customer`. `private.is_admin()`, `private.has_staff_role()`, `private.can_manage_users()` and `private.can_manage_orders()` are SECURITY DEFINER helpers in the private schema with fixed search_path; metadata showed anon cannot execute them and authenticated can. Role helpers identify Admin via `users.role='admin'` and active staff via `staff.id=auth.uid()` plus role list. `can_manage_users/orders` currently include Admin, manager and order_manager; product_manager is not included in those two helper predicates and requires explicit feature-level authorization mapping.

**Supabase Security Advisor warnings observed (not treated as proof of exploit):** leaked-password protection is disabled; anonymous-access-policy lint lists 43 resources; 5 public SECURITY DEFINER guest-order RPC signatures are executable by anon; 31 public SECURITY DEFINER RPCs are executable by authenticated; pg_net is installed in public. Guest-order functions may be intentional for the User App, and authenticated SECURITY DEFINER functions may contain internal checks. Each function and the anonymous-auth setting require individual contract/security review. Do not disable guest access or change live Auth/security settings without impact analysis and explicit owner approval.

**Not verified:** actual Admin/staff login, session refresh/revocation, biometric behavior, every RLS role/action matrix, product_manager permissions, public RPC function-body authorization, anonymous signup setting's dependency on guest checkout, Auth rate limits/password policy, client-side session corruption recovery and runtime low-end device behavior. No live customer rows were queried. No backend/database/Auth configuration was changed.

Status: source/backend audit is partial; CORE-001 remains NOT VERIFIED and no Target auth code is implemented. Do not copy the old implementation blindly; design against verified current backend contracts and minimize selected user/staff columns rather than assuming `select=*` is necessary.


### CORE-001 follow-up — auth dependencies and live RPC contract review (2026-12-29)

Additional read-only evidence:
- Old Admin source main remains `61238507665b0f7abcc3828fe9992548359a946a`. Inspected `MMBazaarAdminApp.kt`, auth repository/provider, `AuthViewModel`, `LoginActivity`, auth manifests/Gradle dependencies, shared `SupabaseClient`, role models and shell `MainActivity`.
- Source role map: Admin from `users.role=admin`; active staff roles manager, order_manager and product_manager. Login reads `users?select=*` and `staff?select=*`; this is broader than the identity decision requires. Login UI performs local credential validation, session re-check, optional biometric unlock and only then passes verified display name/role to an internal shell. Logout attempts remote sign-out and clears local session.
- Live schema columns verified read-only: `users(id,email,name,role,is_blocked,...)`; `staff(id,uid,name,email,role,is_active,...)`. Existing target implementation remains absent.
- Corrected permission finding: live `private.can_manage_products()` explicitly permits Admin, manager and product_manager. `private.can_manage_orders()` and `private.can_manage_users()` permit Admin, manager and order_manager. Thus product_manager is represented in the product predicate, not in order/user predicates.
- Important backend mismatch: `private.is_admin()` checks only `users.role='admin'` and does not check `users.is_blocked`, while the old client AuthRepository signs out blocked users. A blocked Admin could therefore still satisfy server-side Admin helper predicates if their Auth session remains valid. This requires a reviewed server-side authorization correction before blocked-admin enforcement can be claimed. No live change made.
- Public SECURITY DEFINER function grant/body review confirmed anon access is present for guest-order token create/read/cancel and phone+order-code tracking functions. The inspected guest token functions validate a high-entropy token/hash; tracking function applies phone/order-code validation and rate limits. These are customer-facing contracts, not Admin sign-in endpoints; do not revoke anon grants or disable anonymous compatibility as part of Admin auth work.
- Admin RPCs inspected include order read/status/dispatch/note, product stock adjustment, own inventory summary, supplier fulfillment/remittance and settings. Their authorization predicates vary by operation; continue inventorying all action-specific RPCs before declaring the role/action matrix complete. No RPC was invoked for mutation.
- Supabase session docs confirm refresh tokens are single-use with reuse-detection tolerance; refresh serialization and token replacement must be atomic. A local user ID alone is not proof of a valid/revocable session.

Status remains AUDITED (expanded partial) / NOT VERIFIED. No Target app code or backend configuration changed in this follow-up; live queries were catalog/schema metadata reads only. Next: map all admin RPC action predicates and source role-based shell gates, then design Target auth/permission contracts.

## 11. OWN-005 Orders/customer-order source and backend audit — 2026-12-29

**Status:** AUDITED (source/backend partial), not implemented or verified. Dashboard is not a dependency or gate.

**Source mapping (old Admin, read-only):**
- Domain/data: `feature/orders/orders-domain/.../OrdersRepository.kt`, `OrderFilterPolicy.kt`, `OrdersUseCases.kt`; `feature/orders/orders-data/.../SupabaseOrdersRepository.kt`, `OrderMapper.kt`.
- UI/state: `OrdersFragment`, `OrdersHubFragment`, `OrdersListViewModel`, `OrderDetailsViewModel`, `RefundManagementViewModel`, `CourierOrdersViewModel`, `SupplierOrdersViewModel`, and their dedicated workflow fragments.
- Existing behavior includes order list/cache/refresh; status chips; customer/phone/address/order-ID search; payment/date filters; sorting; selection and bulk status changes; invoice sharing; order notes; courier/tracking; refund approval/rejection; permanent delete; supplier-forwarding/fulfillment views.
- Supplier-specific fulfillment is currently embedded in the Orders feature. Target must assign one canonical owner under Supplier Business and expose a narrow contract to customer-order workflows, rather than duplicate the same supplier state in both features.
- Only one domain unit test was found for filter behavior. No order repository, RPC contract, transition, stock, supplier bill, refund, deletion, permission or reconciliation tests were run.

**Live backend evidence (read-only):**
- `public.orders` has RLS enabled; SELECT permits own customer orders or `private.can_manage_orders()`; Admin full-access policy and manager/order_manager order policies exist. Orders table has a primary key and observed indexes on created_at, phone, normalized phone digits, user_id and user_id+created_at. Catalog inspection found no other orders constraints or user triggers.
- `admin_get_orders()` is SECURITY DEFINER and checks `private.can_manage_orders()`; it returns the admin order projection. Old source pages results in ranges of 500.
- Website and User App both call `place_order_with_guest_token`. Its underlying `place_order_atomic` validates customer inputs/payment/settings, blocks blocked customer accounts, reloads authoritative product prices/stock/variants server-side, deducts stock during order creation, computes coupon/tax/delivery and inserts a pending order with `stock_deducted=true`. Guest access token is stored as a hash. Public checkout response strips `purchasePrice` and `supplierId`; admin order rows retain internal snapshots. Preserve this shared API contract.
- `admin_update_order_status()` checks order-manager permission, locks the order, avoids duplicate stock deduction through `stock_deducted`, records supplier bills on fulfillment statuses and reverses stock/bill on cancellation. However, its transition validation is incomplete: a delivered/completed order is not explicitly protected from a later cancellation path. Supplier bill calculation can fall back to the current product purchase price when an order snapshot is zero/missing. These require targeted transition and financial reconciliation tests before migration.
- `admin_handle_order_refund()` changes refund/order status and invokes cancellation-side stock/supplier-bill reversal; it does not itself record a payment refund transaction or refund ledger. Do not describe “approved” as money returned, and do not invent refund ownership/allocation.
- `admin_delete_order()` physically deletes the order after cancellation (and also permits deletion when already cancelled/refunded); the old UI explicitly exposes permanent delete. This destroys order/audit history and must not be migrated blindly. Keep deletion out of Target until an explicit owner decision defines retention/voiding behavior.
- Courier dispatch and supplier fulfillment RPCs are server-guarded by `can_manage_orders()`. Supplier fulfillment APIs are per-order/per-supplier and must remain supplier-owned.
- Orders list's delivered `total_amount` statistic is a UI summary, not a verified MM BAZAAR revenue measure. It must not feed financial reports. Date filtering uses device-local date parsing and needs timezone acceptance tests.

**Next:** complete status transition and refund/financial source mapping, map the full UI action inventory, and define the Target shared customer-order aggregate vs Supplier-owned fulfillment boundary. No live database mutation or source-repo write occurred.

### CORE-001 follow-up — role gates and RPC authorization matrix (2026-12-29)

Old Admin shell policy:
- Admin: all feature keys.
- Manager: all except activity/settings/staff.
- Order manager: orders/refunds/users/reviews/chats.
- Product manager: dropship/ownproducts/products/bundles/categories/banners/ads/coupons.
Backend helper map: products use Admin/manager/product_manager; orders and users use Admin/manager/order_manager; settings RPCs use Admin only. Admin action RPCs inspected so far consistently call the matching predicate; two supplier-accounting RPCs are postgres-only and must not be invoked from the mobile client. A full action-by-action source caller matrix is still pending.

Source shell defect: SectionsFragment always exposes `reseller-sector`, and MainActivity routes that key without checking AdminAccessPolicy. The reseller page is currently a placeholder with no data access, but Target must enforce a fail-closed role decision before any reseller capability is added. Source AdminRole.from also defaults unknown values to MANAGER; Target must reject unknown roles rather than grant a fallback role.

SupabaseClient source stores sessions AES-GCM encrypted with Android Keystore, serializes refresh with a Mutex and clears local state on sign-out; Supabase session documentation confirms refresh tokens are single-use with reuse-detection tolerance. Target still needs its own implementation and lifecycle tests.

## 12. OWN-002/003/004 Own products and inventory source/backend audit — 2026-12-29

**Source mapping (old Admin, read-only):**
- Own product domain/data/UI: `feature/own-products/own-products-domain/.../OwnProductPolicy.kt`, `OwnProductRepository.kt`, `OwnProductUseCases.kt`; `own-products-data/.../SupabaseOwnProductRepository.kt`, `OwnProductMapper.kt`; `own-products-ui/.../OwnProductsFragment.kt`, `OwnProductEditorViewModel.kt`, `OwnProductFormBottomSheet.kt`.
- Inventory domain/data/UI: `feature/inventory/inventory-domain/.../InventoryRepository.kt`, `InventorySummaryMapper.kt`; `inventory-data/.../SupabaseInventoryRepository.kt`; `inventory-ui/.../InventoryViewModel.kt`, `OwnInventoryFragment.kt`.
- Own product fields include identity/title/description/brand/category, sale price/old price, purchase price, stock, sizes/colors/variant stock, image/gallery, active/flash-sale metadata. Image upload calls `admin-image-upload`; server checks `admin_can_manage_products`, validates JPEG bytes/size, converts to WebP, and stores original plus WebP via server-side service role. No service-role key is sent to the app.
- Inventory UI records product purchases and stock adjustments, and displays all-time product/stock/stock value, purchase totals/units, delivered sales, COGS and gross profit, plus recent purchase/adjustment records.

**Live backend evidence (read-only):**
- `products`, `own_products`, `own_inventory_purchases` and `own_inventory_adjustments` are physical tables with RLS enabled. `own_products` has an owner CHECK requiring supplier_id='own'; its RLS uses `can_manage_products()`. `products` writes use product-role policies. Inventory purchase/adjustment tables have Admin-only direct table policies; authenticated product managers access them through guarded SECURITY DEFINER RPCs.
- `products`, `own_products` and `supplier_products` are synchronized by a SECURITY DEFINER compatibility trigger. It mirrors writes in either direction and propagates deletes. This is a legacy compatibility mechanism, not permission for Target to maintain independent caches or competing product writers. Target must select one canonical product data contract and treat compatibility mirrors as backend implementation detail.
- Purchase RPC `admin_record_own_product_purchase` locks an own product, increments stock and recalculates purchase_price using a weighted-average formula, then records quantity/unit_cost/vendor/invoice/note in `own_inventory_purchases`. Adjustment RPC locks product, validates nonzero delta/reason/nonnegative resulting stock, writes stock_before/after and unit-cost snapshot to `own_inventory_adjustments`.
- Material source defect: own-product editor and repository save `stock` and `purchase_price` directly to `own_products`; `setStock` also directly patches stock. These paths mirror into `products` but bypass the purchase/adjustment ledger. Target must keep catalogue metadata writes separate from inventory stock/cost writers.
- Inventory summary currently classifies historic order items using the product's current `supplier_id`, although checkout snapshots `supplierId` into each order item. If product ownership changes later, historical Own/Supplier classification can change. It also joins ledger records to current products. This requires historical snapshot/reconciliation design before financial acceptance; do not silently change the existing formula.
- Product delete propagates from own_products to products. Inventory purchase/adjustment FKs restrict deletion when those ledgers exist, but order items are JSON and do not create a relational FK. Product deletion may therefore affect order history and future stock reversal when no inventory ledger FK prevents it.
- The source UI allows purchase price 0 at form level, but repository purchase path requires unitCost > 0 while backend allows >= 0; the UI/repository contract is inconsistent.

**Tests/evidence:** source has pure OwnProductPolicy and InventorySummaryMapper tests, but no live RPC, mirror-trigger, stock concurrency, product delete/order-history, average-cost or financial reconciliation tests were run. No live mutation or source-repository write occurred. OWN-002/003 and purchase-ledger portion of OWN-004 remain AUDITED (partial), not verified.

## 13. OWN-007 Finance/expense/report source and backend audit — 2026-12-29

**Source mapping (old Admin, read-only):** `feature/finance/finance-domain/.../FinanceRepository.kt`, `FinanceMetricsPolicy.kt`; `finance-data/.../SupabaseFinanceRepository.kt`; `finance-ui/.../FinanceViewModel.kt`, `FinanceFragment.kt`; `FinanceMetricsPolicyTest.kt`. UI shows Own sales/COGS, Supplier product GMV/cost/configured profit/remittance/due/delivery expense, generic expenses, total product sales/gross/net profit and App/Web customer-payable channel totals. Expenses can be added and physically deleted.

**Live backend evidence (read-only):**
- `expenses` is an RLS-enabled table with id/title/amount/by/created_at only; Admin and manager policies allow full access. There is no sector/category/payment/status field. Finance adds rows directly and deletes rows directly; deletion has no ledger reversal/void record.
- `admin_get_dashboard_financial_summary()` is SECURITY DEFINER and checks `can_manage_orders()`. It uses Asia/Dhaka for today/month.
- Own sales/COGS use delivered/completed orders excluding approved refunds and order-line price/purchasePrice snapshots; Own classification uses order-item supplierId with current product fallback. Supplier GMV/cost/profit are separate; supplier expected profit is only included when supplier settlement_mode is `delivered_item_markup_remittance` and business_rules_status is `configured`. Supplier remitted is aggregated separately; due is expected profit minus remitted. Supplier delivery cost and generic other expenses are separate. Supplier COD product cost is not treated as MM BAZAAR expense. This is the current server formula, not a new policy decision.
- `total_sales` is Own+Supplier product-line GMV, not MM BAZAAR cash/revenue; gross/net profit use Own margin plus configured Supplier profit, less supplier delivery cost and other expenses. UI labels must preserve these distinctions.
- Critical channel attribution gap: live `orders` schema and `admin_get_orders()` output have no `source` or `order_source` field. Website and User App both call the same checkout RPC without a source argument. Yet FinanceMetricsPolicy expects these fields and defaults unknown values to App. App/Web metrics therefore cannot currently be trusted as channel attribution.
- The Finance summary has no date range parameter; most metrics are all-time, with separate today/month product GMV. Expenses are aggregated across all rows. Expense delete physically removes records.

**Tests/evidence:** pure FinanceMetricsPolicy tests cover expense rate, supplier/own projections, refund exclusion and payable amount selection. No live financial reconciliation, source attribution, refund accounting, expense retention, supplier remittance matching or permission tests were run. OWN-007 remains AUDITED (partial), not verified.

## 14. OWN-006 Own sales, collections and delivery audit — 2026-12-29

Old Admin order UI and live order contract were cross-checked with User App/Website checkout. Delivery workflow stores courier service/tracking in `orders.courier_info` and order status history; order payment fields are only `payment_method` and `trx_id`. `admin_update_order_status` changes fulfillment status and inventory/supplier billing but does not record customer cash receipt or online payment verification. The orders schema has no payment_status/paid_at/collection record, and a read-only table inventory found no own sales, payment, cash-collection, delivery or refund ledger tables. The only dedicated collection-like table family discovered is supplier COD settlement.

Therefore, delivered status must not be treated as proof that MM BAZAAR received customer payment. No collection ownership, COD handover, payment verification or refund cash movement may be invented. OWN-006 remains AUDITED (partial) / NOT VERIFIED; a business decision and backend contract are required before implementing own customer collection and reconciliation.

## 15. Supplier Business source/backend audit — 2026-12-29

**Source mapping (old Admin, read-only):**
- Supplier management: `feature/supplier/supplier-domain/.../SupplierRepository.kt`, `supplier-data/.../SupabaseSupplierRepository.kt`, `supplier-ui/.../SupplierListFragment.kt`, `SupplierManagementDialogs.kt`, `SupplierDashboardFragment.kt`, `SupplierViewModel.kt`.
- Product import is source-controlled in old Admin at `supabase/functions/resellhat-sync/index.ts` (and image backfill at `supabase/functions/resellhat-image-backfill/index.ts`). Deployed active versions 13 and 3 were compared byte-for-byte and exactly match old Admin main `61238507665b0f7abcc3828fe9992548359a946a` (source blob SHAs `b2409f4` and `6e1f792`). Target currently has no `supabase/` directory, so these functions are not yet migrated into Target. Image backfill is a second deployed function. Both have `verify_jwt=false` but manually validate either an authenticated `admin_can_manage_products()` call or a Vault-backed cron token; cron-token validation RPC is executable only by postgres/service_role. Sync restricts the external endpoint to approved ResellHat HTTPS host/path, disables redirects, applies timeouts/pagination limits, validates image MIME/signatures and 5 MB size, logs run/events, and uses upsert.
- The integration is hard-coded to one supplier ID. Sync calculates selling price as ceil(wholesale + wholesale*profit_percent/100), sets products active, and if supplier API stock is absent uses existing stock or defaults new products to 50. A supplier-table trigger also reprices all ResellHat products when profit_percent changes. These are existing source rules, not approved generic Supplier policy; do not apply to other suppliers or silently change existing customer prices.
- Supplier form exposes API key/endpoint and hard-codes ResellHat config, including a 30% fallback and auto-enabling configured/automation flags when saved. Generic suppliers remain unconfigured. `fetchSuppliers()` uses `select=*`; suppliers RLS permits product-role access, so product managers can read api_key/api_endpoint from the client. Target must keep credentials server-side and use a write-only secret update path.
- Supplier deletion calls `admin_detach_supplier_products` then deletes the supplier in a separate request. Detach changes products' supplier_id to `own` (and mirrors to own_products). Supplier deletion can then fail due RESTRICT references from remittance/COD/adjustment/fulfillment/sync records, leaving products reclassified as Own while supplier remains. Do not migrate this delete flow.
- Supplier dashboard fetches all orders through `admin_get_orders`, caches them under the shared `orders` key, then filters supplier items locally. Supplier fulfillment queue is in Orders UI and its ViewModel uses OrdersRepository. This is a competing writer/cache and cross-feature ownership overlap.
- Supplier order UI does not send orders to supplier API. It groups supplier items and manually records supplier order ID, status, courier, tracking and note. Per-supplier fulfillment uses `order_supplier_fulfillment_by_supplier`; legacy single-supplier functions/table remain alongside it. COD recording RPC still checks legacy `order_supplier_fulfillment`, so it may not recognize the per-supplier delivered status used by the current UI.
- `supplier_remittances` stores supplier-level amount/method/reference/note/time, with bkash/nagad/cash constraints. It has no order_id, status, transaction_ref uniqueness or allocation; the RPC allows partial amounts but rejects amounts above current due. UI also blocks excess. No unmatched/disputed/excess workflow exists.
- `admin_get_supplier_settlement` calculates delivered/completed non-approved-refund item markup from order snapshots and subtracts aggregate remittances. It only runs for configured `delivered_item_markup_remittance` suppliers. This is the current configured ResellHat rule, not a generic formula.
- `supplier_cod_settlements` stores supplier-collected COD, product cost, delivery cost and other deductions separately; the COD RPC is postgres-only and has no Admin UI. It requires supplier fulfillment status in the legacy table. No field identifies whether delivery cost was advanced/paid by MM BAZAAR. Supplier settlement adjustments are also postgres-only; their aggregate is returned for display but not included in outstanding calculation.
- Supplier COD is not MM BAZAAR cash in the inspected Finance summary. Supplier remittance is separate. Do not merge these ledgers or assume delivery cost payer.

**Tests/evidence:** no Supplier unit tests were found in old source. No live sync, image backfill, remittance, COD or fulfillment mutation was executed. No supplier API key or secret value was queried or disclosed. SUP-001..006 are AUDITED (partial), not verified; SUP-004/005 implementation remains blocked on explicit business rules and missing data contracts.

## 16. Reseller source/backend absence audit — 2026-12-29

Old Admin contains only `feature/reseller/reseller-ui/.../ResellerSectorFragment.kt`, an explicit empty placeholder with no repository, ViewModel, business logic or data access. SectionsFragment shows the sector and MainActivity routes it without a role-policy check; this is only a UI boundary defect today because the fragment has no backend calls. User App and Website trees contain no reseller-specific implementation. Live public schema contains no reseller profile/order/price/settlement tables or reseller RPCs; users.role and staff.role are free text with no reseller constraint/helper.

User-approved requirements available: fixed MM BAZAAR Base Selling Price, reseller-added margin, immutable order-time base-price/margin snapshot, MM BAZAAR owns customer collection, and customer collection/MM entitlement/reseller payable must remain separate. Not defined: reseller onboarding/approval/access policy, margin limits, payment verification/collection evidence, fulfillment/delivery responsibility, refund allocation, payable timing, deductions and payout workflow. Do not invent these.

RES-001..004 are AUDITED (source/backend absent) and not implemented; RES-005/006 remain BLOCKED by the unresolved fulfillment and settlement policies. Target currently has no Supabase directory or reseller code.

## 17. CORE-002/003/004 staff, permission, activity and notification audit — 2026-12-29

**Staff source behavior:**
- Old Admin has Operations staff UI. Admin can create staff with manager/order_manager/product_manager roles, edit name/role and toggle staff.is_active. Email is immutable on edit; there is no password reset/update workflow.
- Creation uses `/auth/v1/signup` through `signUpSecondary()`, then separately inserts the `staff` row. There is no transaction/compensation if the second write fails.
- Live `auth.users` has an active `on_auth_user_created` trigger calling `handle_new_auth_user()`, which inserts every new Auth user into `public.users` with role='customer'. Thus staff signups also create a customer-profile row. Old CustomerRepository queries all users with role=customer, so staff accounts appear in the customer list.
- Login checks `users.is_blocked` before looking up the staff row. `admin_set_user_blocked()` is SECURITY DEFINER, permits `can_manage_users()` (Admin/manager/order_manager), updates any users.id, and has no target-role/staff exclusion. The privileged-field trigger also allows can_manage_users to change is_blocked. Therefore a manager/order_manager can block a staff account from the customer list; that user's next Admin login is denied even if staff.is_active remains true. This is a confirmed cross-feature account-isolation defect.
- `private.is_admin()` still ignores users.is_blocked, so blocked Admin accounts continue satisfying server-side Admin helper predicates. `private.has_staff_role()` treats null is_active as true. `public.is_admin_or_staff()` grants its staff branch to any active staff row without checking an allowed role.
- Staff table writes are Admin-only via RLS; role/action helpers are server-side. No staff CRUD RPC exists. The old UI role list is hard-coded.

**Activity/notification source behavior:**
- `activity_logs` contains only id/action/by/at. RLS grants ALL only to Admin; no actor_id, entity reference, before/after payload or append-only protection. Admin can update/delete logs.
- Old repositories write activity logs best-effort and suppress failures. Non-admin staff writes are denied by RLS, so manager/order_manager actions are not reliably logged.
- No generic notifications, push-token or device-subscription table/Edge Function was found. ProductNotifications is only an in-app count of low/out-of-stock products and pending category reviews. Realtime events refresh open screens; they are not background push notifications.

**Status:** CORE-002/003/004 AUDITED (partial), NOT VERIFIED. No Auth, staff, block-user, RLS matrix or activity-log runtime tests were run. No live mutation was made.
## 22. Target authorization policy projection — 2026-12-29

**Sub-capability:** CORE-001 client role/action projection. **State:** MIGRATED (client-side only); overall CORE-001 remains AUDITED (partial) / NOT VERIFIED.

Target implementation:
- `app/src/main/java/com/mmbazaar/admin/core/security/AdminAccessPolicy.kt`: strict role parser; separate AdminAccount and StaffAccount identity projections; fail-closed status/unknown-role handling; action policy aligned only to inspected backend helper groups.
- `app/src/test/java/com/mmbazaar/admin/core/security/AdminAccessPolicyTest.kt`: focused JUnit tests.
- `docs/AUTHORIZATION_CONTRACT.md`: verified scope, backend blockers and session requirements.
- `app/build.gradle.kts`: JUnit 4.13.2 test dependency.

Policy decisions grounded in inspected evidence:
- Manager: product, order and user management.
- Order Manager: order and user management.
- Product Manager: product management only.
- Staff/settings/activity administration: Admin only.
- Supplier accounting (postgres-only operations) and Reseller access (no verified role/data contract): denied.
- Staff identity uses staff.is_active and does not consume customer users.is_blocked; null status and unknown roles fail closed.

Verification actually run: Kotlin 1.9.0 compiled the policy source independently; a local executable harness passed 18 focused assertions covering role parsing, action matrix, blocked/inactive/null states, customer/staff separation and unverified-area denial. The JUnit suite was added but not executed. Android Gradle build, app compilation, Supabase login/session, RLS/RPC authorization and device tests remain NOT RUN. No backend/database/production setting changed.

Known server-side gaps remain: private.is_admin omits users.is_blocked; private.has_staff_role treats NULL is_active as active; is_admin_or_staff has no strict role allow-list; customer block RPC can target staff customer-profile rows; staff Auth/profile creation is non-transactional. This client policy does not repair those backend defects or authorize exposing business screens.

## 23. CORE-001 Target authentication identity/session domain foundation — 2026-12-29

**Target main implementation:** auth contracts and domain orchestration added. Overall CORE-001 remains NOT VERIFIED; this is not a working sign-in screen or a production Supabase adapter.

Added:
- app/src/main/java/com/mmbazaar/admin/core/auth/AdminAuthContracts.kt: narrow Auth gateway and minimal identity projections.
- app/src/main/java/com/mmbazaar/admin/core/auth/AdminIdentityResolver.kt: explicit Admin/Staff resolution, identity ID checks, ambiguous-identity denial, fail-closed Admin blocked status and Staff active/role validation.
- app/src/main/java/com/mmbazaar/admin/core/auth/AdminSessionCoordinator.kt: sign-in, restore and sign-out orchestration; no authenticated state before successful identity resolution; denied identity triggers sign-out.
- app/src/test/java/com/mmbazaar/admin/core/auth/AdminAuthenticationDomainTest.kt: JUnit tests for identity resolution and session behavior.
- docs/AUTHORIZATION_CONTRACT.md: updated implemented scope and remaining requirements.

Staff resolution deliberately does not consume users.is_blocked; this isolates the legacy customer-profile flag from Staff activation. Simultaneous Admin+Staff identity is denied as ambiguous. The data-source contract requires only id/role/status fields; concrete adapter is not yet implemented.

**Verification:** local Kotlin 1.9.0 harness compiled equivalent domain/security source and passed 40 executable assertions. JUnit suites were not run. Android Gradle build/source compilation, Supabase Auth/session/refresh, RLS/RPC and device tests remain NOT RUN (no Gradle executable/Android SDK; no approved test backend configuration). No backend/database/production setting changed.

The previous Section 22 note about 18 policy assertions is superseded by this fresh 40-assertion combined harness. Do not claim byte-for-byte compilation of repository source or JUnit execution.

**Remaining:** concrete Supabase Auth/data adapter; secure Android Keystore token persistence and atomic refresh; lifecycle-aware UI integration; coordinator concurrency serialization; server-side correction/approval for blocked Admin, NULL staff active and customer-block/staff coupling. CORE-001 overall remains AUDITED (partial) / NOT VERIFIED.

## 24. CORE-001 atomic session-token storage contract — 2026-12-29

Added app/src/main/java/com/mmbazaar/admin/core/auth/AdminSessionTokenStore.kt:
- AdminSessionTokens validates non-empty token values and positive expiry.
- toString redacts access and refresh tokens.
- AdminSessionTokenStore defines read, replaceAtomically and clear; the atomic replacement contract protects rotated refresh-token/access-token pairs from partial persistence.

Added a JUnit redaction test to AdminAuthenticationDomainTest.kt. A fresh local Kotlin 1.9.0 harness compiled equivalent auth/security source and passed 41 assertions, including token string redaction. JUnit was not run. No Android Keystore implementation exists yet; no credentials/tokens are persisted by this contract. No backend change. CORE-001 remains NOT VERIFIED.

## 25. CORE-001 session cancellation safety correction — 2026-12-29

Review found that the coordinator initially caught generic Exception and used runCatching for rejected-session cleanup, which could swallow coroutine CancellationException. Updated AdminSessionCoordinator.kt to rethrow cancellation from sign-in, restore, sign-out and rejected-session cleanup. Added JUnit cases for cancellation during identity resolution and cleanup. Cancellation never produces Authenticated state.

A local Kotlin 1.9.0 harness recompiled equivalent auth/security source and passed 45 assertions. JUnit, Gradle, Android and backend tests remain NOT RUN. This is a domain correctness fix; concrete concurrency serialization and Android lifecycle wiring remain pending.

## 26. CORE-001 live backend identity predicate verification — 2026-12-29

Fresh read-only SQL inspected exact definitions for private.is_admin, private.has_staff_role, private.can_manage_orders, private.can_manage_users, private.can_manage_products, public.is_admin_or_staff, public.admin_set_user_blocked and public.handle_new_auth_user, plus auth.users trigger binding and identity column nullability.

Confirmed:
- is_admin ignores users.is_blocked.
- has_staff_role uses coalesce(staff.is_active,true), so NULL is active.
- is_admin_or_staff accepts any active staff row, with no role allow-list.
- admin_set_user_blocked updates users by id after can_manage_users only; it does not require customer role or exclude staff IDs.
- auth.users AFTER INSERT trigger inserts a customer-role users profile for every Auth user.
- staff.is_active and users.is_blocked are nullable; both role columns are nullable free text.
- anon execute on admin_set_user_blocked is false; authenticated execute is true.

A safe remediation design is recorded in docs/AUTHORIZATION_CONTRACT.md. No production SQL, schema, grants, Auth settings or data were changed. No migration file was created because Supabase CLI is unavailable and the skill requires using its migration generator; no deployment was attempted. Live remediation requires reviewed migration, backup/recovery, rollback and explicit owner approval. CORE-001 remains NOT VERIFIED.


## 27. CORE-001 Android Keystore session-token storage — 2026-12-29

**State:** `MIGRATED` (implementation added; runtime verification pending).

Added `app/src/main/java/com/mmbazaar/admin/core/auth/AndroidKeystoreAdminSessionTokenStore.kt`. The auth-owned adapter encrypts the complete access/refresh-token pair and expiry as one AES-256-GCM payload using an Android Keystore key. It stores one Base64 ciphertext value in private SharedPreferences and uses synchronous `commit()` so persistence failure is surfaced rather than silently ignored. Token payload buffers are cleared on a best-effort basis. Key initialization is synchronized within the process. Corrupt or undecryptable state fails closed and is not silently replaced.

**Boundary/limitations:** only the Auth data adapter may call this class. Callers must invoke it from an IO dispatcher because persistence is synchronous. The adapter does not implement Supabase HTTP, token refresh, expiry/revocation, multi-process locking or coordinator-level sign-in/refresh/sign-out serialization. Atomicity is one encrypted pair under one preference key, not a transaction across other session operations. Android Keystore invalidation is surfaced as a failure; recovery UX remains unimplemented.

**Verification:** source file was reread from Target `main` and exact content matched after write. Android compilation, instrumentation, encryption/decryption, key invalidation, process-death and device tests were NOT RUN because Android SDK/Gradle are unavailable. CORE-001 remains NOT VERIFIED / NOT ACCEPTED. No backend/database/production change.


## 28. CORE-001 concrete Supabase Auth and identity adapter — 2026-12-29

**State:** `MIGRATED` (source implementation added; integration/runtime verification pending).

Added `app/src/main/java/com/mmbazaar/admin/core/auth/SupabaseAuthClient.kt`:
- Injected HTTPS project URL and publishable/anon key; no URL/key or service-role credential is hard-coded.
- Password sign-in through Supabase Auth, session token/expiry parsing and atomic token-store replacement.
- Current-user verification through `/auth/v1/user`; local session alone is not treated as proof of identity.
- Refresh-token rotation with a 60-second expiry skew and one retry after HTTP 401. Refresh and authenticated requests are serialized by a mutex.
- Minimal PostgREST identity reads only: `users(id,role,is_blocked)` and `staff(id,role,is_active)`; no broad select.
- Sign-out calls the remote endpoint when a token exists and clears local token storage in a finally block.
- HTTP transport runs on `Dispatchers.IO`, uses HTTPS configuration, bounded response size and connection/read timeouts. HTTP errors do not echo response bodies or credentials.

Updated `AdminSessionCoordinator` to serialize sign-in, restore and sign-out state transitions with a coroutine mutex. Added `kotlinx-coroutines-core:1.10.2`.

**Verification:** GitHub Target-main file content was reread and matched after each write. Android Gradle compilation, unit/contract tests, live Supabase Auth, refresh/revocation, RLS role matrix, and device tests were NOT RUN because no Gradle executable/Android SDK or approved test backend configuration is available. No backend/database/production change. Composition-root injection of approved project configuration and lifecycle UI wiring remain pending. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## 29. CORE-001 application composition and configuration injection — 2026-12-29

**State:** `MIGRATED` (composition source added; Android build and live configuration not verified).

Added `app/src/main/java/com/mmbazaar/admin/AdminApplication.kt` as the application composition root. It creates the Keystore token store, Supabase HTTP transport/client, identity resolver and serialized session coordinator only when both configuration values are present. Registered the Application in `AndroidManifest.xml`.

Updated `app/build.gradle.kts` to read `MMBAZAAR_SUPABASE_URL` and `MMBAZAAR_SUPABASE_PUBLISHABLE_KEY` from Gradle properties or environment variables and expose them through generated BuildConfig constants. No project URL/key is committed. The only accepted client key is a publishable/anon key; service-role credentials must never be supplied. Missing configuration leaves Auth unavailable rather than crashing or using fake values. MainActivity now distinguishes missing configuration from an available Auth adapter and continues to expose no business workspace.

**Verification:** all changed files were reread from Target `main` and exact content matched after write. Gradle configuration evaluation, Android compile, login/session UI and live backend were NOT RUN because Gradle and Android SDK are unavailable and no approved configuration was supplied. No backend/database/production changes. CORE-001 remains IN PROGRESS / NOT VERIFIED.


## 30. CORE-001 lifecycle-scoped sign-in UI — 2026-12-29

**State:** `MIGRATED` (source implementation added; UI/runtime verification pending).

Replaced the static launcher status page with a native Android Admin sign-in entry screen in `app/src/main/java/com/mmbazaar/admin/MainActivity.kt`:
- Email/password entry and sign-in action call the shared session coordinator.
- Startup restores and server-verifies an existing session.
- Loading/resolving, signed-out, access-denied, failure and configuration-missing states are represented.
- Password field is cleared after sign-in attempt; no credential persistence was added in Presentation.
- Activity-owned coroutine scope is cancelled on destroy.
- Authenticated identity is shown as verified, but no business workspace or business action is exposed because server authorization gaps remain unresolved.

Moved Android Keystore and SharedPreferences token operations to `Dispatchers.IO`. Supabase token-persistence failures after sign-in/refresh now trigger cleanup attempts and preserve the original failure.

**Verification:** MainActivity, Auth client and token-store source were reread from Target `main` and verified after writes. Android compile, UI tests, device/accessibility/keyboard checks, login, restore, refresh and RLS tests were NOT RUN because Gradle/Android SDK and approved backend configuration are unavailable. No backend/database/production change. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## 31. CORE-001 Auth adapter and concurrency test coverage added — 2026-12-29

Added `SupabaseAuthClientTest.kt` with deterministic fake-transport cases for password sign-in/token persistence, minimal user identity projection, expired-session refresh-token rotation, local cleanup after remote sign-out failure, and HTTPS-only project configuration. Added JVM `org.json` test dependency. Added a coroutine concurrency regression test to `AdminAuthenticationDomainTest.kt` proving a sign-out waits for an in-flight sign-in operation and final state is serialized.

**Status:** test source added; tests NOT RUN. The environment has Kotlin 1.9.0 but no Gradle executable, no Gradle wrapper and no Android SDK. No test result is claimed. CORE-001 remains IN PROGRESS / NOT VERIFIED.

## 32. CORE-001 transient session-restore failure handling — 2026-12-29

**State:** MIGRATED (target source correction and regression case added; JUnit/Android verification pending).

Review found that AdminSessionCoordinator.restoreSession() treated every exception as proof of a rejected session and called signOut(). A temporary network/identity lookup failure therefore cleared the locally stored refresh-token session and prevented retry when connectivity returned.

Changed app/src/main/java/com/mmbazaar/admin/core/auth/AdminSessionCoordinator.kt: generic restore failures now return Failed without clearing the stored session. Confirmed identity denial still clears the session through the existing denial path; invalid refresh-token responses are still handled by SupabaseAuthClient. Added transientRestoreFailurePreservesSessionForRetry to AdminAuthenticationDomainTest.kt.

**Verification:** Target-main source files were reread and exact content verified. A local Kotlin 1.9.0 coroutine harness exercising the equivalent coordinator/resolver/policy logic passed the targeted assertion: transient restore failure returns Failed and does not call sign-out. This is not execution of the repository JUnit suite or byte-for-byte compilation of the complete Android project. JUnit/Gradle/Android tests remain NOT RUN because Gradle wrapper/executable and Android SDK are unavailable. No backend/database/production changes.

CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. Remaining: execute repository JUnit and Android build in an approved toolchain, verify actual network recovery/session retry, resolve backend identity predicate defects through an approved migration, and complete live Auth/RLS/role tests.

## 33. OWN-002 Own Product domain foundation — 2026-12-29

**State:** MIGRATED (domain slice only; feature not complete or verified).

Added:
- app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProduct.kt: own-catalog metadata model using BigDecimal for prices. Stock quantity and purchase-cost movement are intentionally excluded because Inventory/Purchases own those operations.
- .../OwnProductPolicy.kt: trims user-entered text, normalizes optional references and rejects blank titles/negative price values.
- app/src/test/java/com/mmbazaar/admin/feature/ownbusiness/products/domain/OwnProductPolicyTest.kt: four focused JVM test cases.

Source basis: Old Admin main 61238507665b0f7abcc3828fe9992548359a946a, OWN-002 audit section 12. Legacy source exposes own product metadata/price and also incorrectly permits direct stock/cost mutation. Target deliberately keeps stock and purchase-cost mutation outside this product domain.

Not done: backend repository/RPC contract, image upload adapter, category references, product editor/list UI, permissions/RLS and integration tests. Existing legacy mirror tables are not treated as independent stores. JUnit/Gradle/Android build not run because this environment has no Gradle wrapper/executable or Android SDK. No backend/database/production changes. OWN-002 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## 34. Owner-directed batch delivery cadence — 2026-12-29

Use coherent end-to-end implementation batches instead of tiny isolated edits and repeated progress reports. Group safe, dependency-ready domain, data/repository, use-case, UI/state, permission, test and regression work; continue to the next unblocked batch within the session where practical. Reuse current audit evidence and do targeted inspection only. Mandatory documentation, Git/SHA, backend, financial, security and testing requirements remain in force. Report at meaningful milestones only, with concise chat updates and detailed evidence retained here and in the other continuity documents.


## 35. OWN-002 Own Product repository/data integration — 2026-12-29

**State:** IN PROGRESS (repository/data slice migrated; NOT VERIFIED / NOT ACCEPTED).

Target implementation added:
- `core/auth/AuthenticatedSupabaseRestGateway.kt`: narrow authenticated REST contract. Feature adapters do not receive access/refresh tokens.
- `core/auth/SupabaseAuthClient.kt`: implements the gateway using the existing session mutex, refresh-token rotation and retry path. Request headers are forwarded without exposing token values; supported feature methods are GET, POST and PATCH.
- `feature/ownbusiness/products/domain/OwnProductRepository.kt`: Own catalogue repository contract.
- `feature/ownbusiness/products/data/OwnProductJsonMapper.kt`: maps only catalogue metadata and excludes stock/purchase cost from normal updates.
- `feature/ownbusiness/products/data/SupabaseOwnProductRepository.kt`: paged reads and create/update/activate operations against canonical `own_products` only. New rows explicitly start with stock 0 to avoid the live table's legacy default of 50; later stock/cost movements remain Inventory/Purchases-owned. No hard-delete method is exposed because product deletion can damage linked historical order/product references.
- `AdminApplication.kt`: composes one repository over the existing Auth client; no second Supabase client.
- Added `OwnProductRepositoryTest.kt` and an authenticated REST gateway regression case in `SupabaseAuthClientTest.kt`.

**Live backend evidence (read-only, active mm-bazaar project):** `public.own_products` exists with RLS enabled; the active policy is `own_products_admin_all` for authenticated users using/checking `private.can_manage_products()`. Authenticated has SELECT/INSERT/UPDATE/DELETE table grants, constrained by RLS. The table has an own-owner CHECK and a compatibility trigger to the legacy `products` shadow. The `admin_get_own_products()` RPC exists and is granted to authenticated, but Target uses a narrow direct table projection under RLS. No schema, policy, RPC, data or production configuration was changed.

**Boundaries/limitations:** product adapter never writes `purchase_price`; only creation initializes stock to zero, and no later stock writer is exposed. Product image upload and category picker/active-category validation remain pending. No hard delete is exposed. UI/ViewModel, permission-denied UI states, integration/runtime checks and actual JUnit execution remain pending.

**Verification:** every changed Target file was fetched after write and exact content verified. JUnit/Gradle/Android build NOT RUN: no Gradle executable/wrapper or Android SDK is installed. No live authenticated product operation was executed. OWN-002 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## 36. OWN-002 Own Product category and presentation batch — 2026-12-29

**State:** IN PROGRESS / MIGRATED (partial) / NOT VERIFIED / NOT ACCEPTED.

Added:
- `OwnProductCategory.kt`: narrow category projection owned by Own Products.
- `OwnProductRepository.fetchCategories()` and the Supabase adapter's active-category query against `public.categories`, selecting only id/name/parent_id and ordering by sort_order.
- `OwnProductCatalogController.kt`: lifecycle-scope-injected state owner for loading, search, create/edit draft, validation, save, activation and permission-denied/error/success states. It does not own inventory or purchase-cost operations.
- `OwnProductCatalogView.kt`: native Android UI component for search, product list, edit/create fields, active category selection, save/cancel and status messaging. It is not registered or routed from MainActivity; business access remains closed pending server authorization remediation.
- `OwnProductCatalogControllerTest.kt`: source tests for load/search, create normalization, invalid price rejection and HTTP 403 state.
- `OwnProductRepositoryTest.kt`: active category projection test.

**Read-only backend contract evidence:** `public.categories` exposes id/name/icon_url/sort_order/is_active/parent_id; public SELECT policy is present. The active-category query uses `is_active=eq.true`. Storage bucket `product-images` is public, permits JPEG/PNG/WebP and has a 5 MiB limit. Deployed `admin-image-upload` Edge Function is ACTIVE v4 with JWT verification; it checks `admin_can_manage_products()`, accepts JPEG Base64 and server-side converts/stores WebP/AVIF using server-held service-role credentials. Function was inspected only; no invocation or upload occurred. Image picker/uploader is not yet integrated.

**Security boundary:** UI component is not exposed by the manifest or navigation. Existing live identity/authorization defects still prevent opening business workspace. UI-only gating is not treated as authorization; RLS/Edge Function checks remain authoritative. No backend/database/production changes.

**Verification:** changed files were written sequentially to Target `main` and reread for exact content equality. New/updated JUnit tests are source-only and NOT RUN; Gradle/wrapper and Android SDK are unavailable. Android compile, UI/runtime, authenticated category/product operations, RLS negative tests and image upload tests remain NOT RUN. OWN-002 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

## 9. OWN-002 image upload implementation checkpoint — 2026-12-29

**Status:** IN PROGRESS / MIGRATED (partial); NOT VERIFIED.

The deployed `admin-image-upload` Edge Function v4 was inspected read-only through the connected Supabase project. It is ACTIVE with `verify_jwt=true`, accepts POST JSON containing `content_type=image/jpeg` and raw Base64 `image_base64`, enforces a decoded 5 MiB limit and JPEG magic bytes, and calls `admin_can_manage_products()` using the caller JWT. It stores original JPEG, WebP and AVIF variants in `product-images` and returns their URLs/paths.

Target changes:
- Added `OwnProductImageUploadResult` domain response.
- Added injectable `OwnProductImageEncoder` with Android Base64 implementation.
- Extended the Own Product repository contract and Supabase adapter to POST through the shared authenticated gateway to `/functions/v1/admin-image-upload`.
- Adapter rejects empty/oversized/non-JPEG bytes before network access, validates HTTPS product-images storage URLs and expected path suffixes, and returns all three variants. It never reads tokens or uses a service-role key.
- Controller now owns upload state and attaches the returned WebP URL to the current product draft.
- Catalogue editor exposes an image-selection action and upload status; Activity Result picker and URI/JPEG processing are not yet host-wired.
- Added deterministic repository/controller test cases for request contract, invalid JPEG rejection, permission denial and draft update.

Backend/database/storage were not changed and the Edge Function was not invoked. JUnit/Gradle/Android build and authenticated staging upload tests remain NOT RUN. See `docs/OWN_PRODUCT_IMAGE_UPLOAD_CONTRACT.md`. The image picker, orientation/downsampling/compression, host wiring, orphan cleanup policy and server-side permission verification remain open. Do not route the catalogue screen yet.

**Target main checkpoint:** `189461cdb4556296a1fee707db232657e4154c3e` (the current implementation/documentation batch was committed sequentially to `main`; the final note commit may advance this SHA).

## 10. OWN-002 bounded image-content processing — 2026-12-29

Added `OwnProductImageContentReader` under the Own Products data boundary. It accepts a host-provided Android `Uri`, reads the source with a 25 MiB input cap, inspects image bounds before decoding, downsamples to a maximum 2048 px dimension, applies EXIF orientation/mirroring, and iteratively encodes JPEG output under the deployed function's 5 MiB decoded-payload limit. Added AndroidX ExifInterface 1.4.1. Bitmap lifecycle is explicitly recycled on successful return and failure paths.

The reader does not request broad storage permissions, retain URI grants, upload, persist a product, or open the product screen. Activity Result picker registration and lifecycle/host callback remain pending because the app shell does not yet expose the feature under verified server authorization. No upload/delete/orphan-cleanup policy was added.

**Verification:** source and Gradle dependency were reread after each sequential Target-main write. Android compilation, JVM/JUnit tests, device memory/orientation tests and actual picker tests were NOT RUN because Gradle/wrapper and Android SDK are unavailable. No backend/database/storage mutation. OWN-002 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## 11. OWN-003 Own Inventory implementation batch — 2026-12-29

Target `main` includes the Own Inventory stock projection and adjustment slice:
- Domain models for own stock/current-stock summary and adjustment-only repository contract.
- Paged current stock/cost read from protected `public.own_products` with `supplier_id=own`; avoids querying publicly-readable legacy `products` for purchase-cost data.
- Current product count, stock units and stock value are calculated from the protected product projection; the legacy summary RPC with unsafe historical attribution is not called.
- Authenticated `admin_adjust_own_product_stock` call through shared Auth gateway.
- Controller handles loading/search/adjustment/permission/error/success state, serializes stock adjustments and requires an authoritative reload after a successful RPC.
- Native inventory view shows current product count, stock units and stock value, with a stock-adjustment dialog.
- Domain, adapter and controller test source.

**Live backend evidence (read-only):** adjustment RPC exists, is SECURITY DEFINER, grants execute to authenticated and checks `private.can_manage_products()`. It rejects zero delta/blank reason/negative resulting stock, locks the own product, updates stock and writes before/after plus cost snapshot to `own_inventory_adjustments`. `own_products` RLS uses the same product permission. No live RPC was invoked.

**Financial safety:** Target does not call `admin_get_own_inventory_summary()` because it also returns historical purchase/adjustment and sales/COGS/gross-profit projections filtered by current product ownership. Target calculates current stock value from protected current product stock and purchase-cost fields only. Historical ledger lists/totals remain withheld until owner snapshots are safe. Existing adjustment/purchase RPCs have no idempotency key; controllers prevent concurrent local taps and do not auto-retry, but ambiguous timeout reconciliation remains open.

**Verification:** all changed files reread after sequential Target-main writes. Standalone kotlinc domain smoke harness passed 11 assertions across Inventory adjustment and Purchases validation/rounding. This is not the repository JUnit suite or Android build. JUnit/Gradle/Android compile, UI and backend runtime tests NOT RUN; Gradle/wrapper and Android SDK unavailable. No live mutation. OWN-003 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

## 12. OWN-004 Own Purchases implementation batch — 2026-12-29

Target `main` now includes a separate Purchases owner:
- `OwnPurchaseContracts.kt`: request, validation/normalization and repository contract.
- `SupabaseOwnPurchaseRepository.kt`: calls only `admin_record_own_product_purchase` through the shared authenticated gateway.
- `OwnPurchaseController.kt`: loads own products through the Own Products public repository contract, handles search, input validation, saving, permission-denied/error/success state.
- `OwnPurchaseView.kt`: product selection and purchase-entry dialog.
- `AdminApplication` composes one Own Purchases adapter over the existing shared Auth client.
- Domain, adapter and controller test source covers numeric precision/bounds, required vendor, zero unit cost, exact RPC arguments and 403 handling.

**Live backend evidence (read-only):** purchase RPC exists, is SECURITY DEFINER, is executable by authenticated and checks `private.can_manage_products()`. It locks an own product, increases stock, calculates weighted-average purchase_price rounded to two decimals and writes `own_inventory_purchases`. Unit cost must be >= 0; zero is accepted. Ledger precision is unit_cost numeric(12,2) and total_cost numeric(14,2). Target rounds HALF_UP to two decimals, validates the column bounds and preserves the old source repository's required vendor name. No live purchase RPC was invoked.

Purchase history/totals remain hidden because the current summary RPC filters historical rows by current product owner. The purchase RPC has no idempotency key; concurrent local taps are blocked and no automatic retry is performed, but timeout-after-commit reconciliation remains open. No direct table writes or duplicate stock/cost writer was introduced. Standalone kotlinc domain smoke harness passed 11 assertions across Inventory adjustment and Purchases validation/rounding; this is not the repository JUnit suite or Android build. JUnit/Gradle/Android compile/UI/backend tests NOT RUN due missing Gradle/wrapper and Android SDK. No backend/database/production mutation. OWN-004 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. See `docs/OWN_PURCHASE_IMPLEMENTATION_CONTRACT.md`.

### OWN-004 continuation — ambiguous purchase response guard (2026-12-29)

Target main now classifies purchase RPC network I/O failures/timeouts, HTTP 5xx responses and malformed success responses as `OwnPurchaseOutcomeUnknownException`. The Purchases controller enters a fail-closed state for the lifetime of that controller and refuses another submission; the view displays a ledger-reconciliation warning and disables the purchase action. HTTP 4xx remains a request failure. Coroutine cancellation is rethrown, while the controller also marks the outcome unknown because cancellation may arrive after commit.

This reduces immediate duplicate submissions but is **not durable across process restart** and does not provide server-side idempotency. The live RPC has no idempotency key or client-queryable reconciliation token. OWN-004 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. No backend/database/production change. Regression test source added for blocking a second submission after an ambiguous outcome; JUnit/Gradle/Android tests NOT RUN because Gradle/wrapper and Android SDK are unavailable. See `docs/OWN_PURCHASE_IMPLEMENTATION_CONTRACT.md`.

## 13. OWN-005 read-only Own Orders list slice — 2026-12-29

Target main now includes a bounded read-only Own Orders projection:
- Domain model/repository contract and isolated customer/order-id/address/phone plus status filtering.
- Supabase adapter calls only GET `/rest/v1/rpc/admin_get_orders?select=*` through the shared authenticated gateway and uses 500-row Range pagination.
- Controller and native view support loading, empty, error, 401/403, refresh, search and status filter.
- Application composition injects one repository over the existing shared Auth client.
- Adapter/controller test source covers mapping, GET RPC path, permission denial and independent query/status filtering.

Source behavior was inspected from old Admin main `61238507665b0f7abcc3828fe9992548359a946a`; live `admin_get_orders()` definition was inspected read-only. Its projection has no `source`/`order_source`; Target does not infer App/Web attribution. Customer `total_amount` is displayed as order total only, not cash received/revenue; payment_method is not collection status. No delivered-as-paid assumption.

This slice intentionally exposes no status update, refund, delete, admin note, courier dispatch or supplier fulfillment action. Supplier fulfillment remains Supplier-owned. UI is not routed pending server-side identity/authorization remediation and runtime role verification. OWN-005 full capability remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; unsafe physical delete/refund and incomplete transition semantics remain unresolved.

A standalone kotlinc smoke harness for equivalent Own Orders domain/controller logic passed five assertions covering load, search, status filtering and 403 denial; this is not the repository JUnit suite or full Android source compile. Repository adapter/controller JUnit, Android compile/UI/runtime and authenticated live RPC tests were NOT RUN. No backend/database/production mutation or APK build. Details: `docs/OWN_ORDERS_READ_ONLY_IMPLEMENTATION_CONTRACT.md`.

- OWN-005 continuation: read-only detail dialog added to the existing list component (Target commit c6067428004ae4135982e7c3c3536e1469129132). Shows only fields in verified admin_get_orders projection; no mutation or payment/revenue inference. Status history and item-level detail remain pending source JSON verification. UI not routed; tests/build not run.


## 24. OWN-005 read-only detail projection — 2026-12-29

Target Own Orders now maps source-verified item snapshot fields (`title`, `qty`, `selectedSize`, `selectedColor`) and status-history fields (`status`, `at`) into the read-only detail dialog. It intentionally excludes item purchase cost, supplier identifiers and actor identity. No mutation, payment collection, revenue, channel attribution or supplier fulfillment behavior was added. Regression test source covers item/status mapping. UI remains unrouted pending server-side authorization remediation. JUnit/Android build/UI/device/RLS tests remain NOT RUN; OWN-005 is MIGRATED (partial), NOT VERIFIED / NOT ACCEPTED.


## 25. CORE-001 Supabase transport redirect hardening — 2026-12-29

Target `main` now sets `HttpURLConnection.instanceFollowRedirects=false` before attaching Supabase request headers. This prevents automatic redirect following for requests carrying the session bearer token and publishable-key header; 3xx responses are surfaced as failures rather than followed. Added an injectable connection factory and a focused test-source case verifying the redirect flag and request headers.

Verification: code and test files were fetched from latest Target main before each sequential write and reread with exact content equality. The new JUnit test was NOT RUN because Gradle executable/wrapper and Android SDK are unavailable. No live HTTP/Supabase call, backend/database/production change or APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

## 26. CORE-001 authenticated gateway header ownership — 2026-12-29

The shared Auth client now rejects feature-supplied `Authorization`, `apikey`, `Host`, `Proxy-Authorization` and `Cookie` headers (case-insensitive) before network access. This preserves the Auth transport as the only owner of bearer credentials, publishable-key and host headers while retaining normal feature headers such as Range/Prefer. Added a focused test-source case covering all five reserved headers and no-request behavior.

Target main commit for the test: `9e091bbb59dead4285d8f8ae7b856053f0e97891` (transport guard was committed immediately before it). Both code and test files were fetched from latest main before their writes and reread with exact content equality. JUnit test NOT RUN; no Gradle executable/wrapper or Android SDK. No backend/database/production change or live network call. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

**Toolchain evidence:** `gradle :app:testDebugUnitTest` attempted → exit 127 (`gradle: command not found`); no `./gradlew`; Android SDK environment variables unset. A temporary standalone Kotlin/JDK probe of the fake `HttpURLConnection` redirect/header behavior passed 4 assertions; this is not repository JUnit or Android build evidence.

## 27. CORE-001 role/action matrix regression coverage — 2026-12-29

Added two Auth-domain regression test cases to `AdminAuthenticationDomainTest.kt`:
- `roleActionMatrixMatchesVerifiedBackendRoleGroups` covers Admin, Manager, Order Manager and Product Manager against every `AdminAction`; supplier-accounting and reseller access remain denied to all client roles, while product/order/user/settings/staff/activity groups follow the inspected role matrix.
- `blockedInactiveBlankAndMissingPrincipalsFailClosedForEveryAction` covers null principal, blocked/unknown-block Admin, inactive/unknown-active Staff and blank user ID across every action.

**Executed evidence:** compiled a standalone Kotlin/JDK smoke harness against the same current `AdminAccessPolicy` implementation and ran 80 role/action/fail-closed assertions; result PASS. This is not the repository JUnit suite, Android compile or server-side RLS test. Repository JUnit remains NOT RUN because Gradle executable/wrapper and Android SDK are unavailable. No backend/database/production change. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; the live `private.is_admin()` blocked-Admin defect remains unresolved and business workspace remains closed.

## 28. CORE-001 Supabase project-origin validation — 2026-12-29

Hardened `SupabaseProjectConfig` to accept only a syntactically valid HTTPS origin with a host and no user-info, path beyond root, query, fragment or surrounding whitespace. Publishable key must remain nonblank. This prevents malformed configuration from embedding URL credentials or redirect/query material in the base URL used by the authenticated transport.

Added test-source coverage for a valid trailing-slash origin and rejection of HTTP, user-info, non-root path, query, fragment and whitespace. Standalone Kotlin/JDK smoke harness compiled and passed 7 assertions. Repository JUnit/Android compile and live Supabase connectivity remain NOT RUN because Gradle/wrapper and Android SDK are unavailable. No backend/database/production changes. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

## Build repair checkpoint — 2026-12-29

Kept the safe build and feature fixes from the preceding batch: Gradle Wrapper 8.11.1, Android coroutine dependency, malformed Supabase configuration fail-safe handling, purchase 4xx/5xx outcome classification, inventory retry guard, inactive-category preservation and associated regression test source. The premature Own Business routing was removed during the subsequent security cleanup; OWN-002/003/004/005 remain implemented only as unrouted partial slices, IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. The newly added GitHub Actions workflow was removed because adding workflows is prohibited. The workflow's earlier 88-unit-test/lint result remains historical evidence for the pre-cleanup tree only; cleanup changes have not yet been rerun through Gradle. Backend blocked-Admin authorization remains unresolved; business workspace stays closed.

### OWN-005 read-only order total parsing safety — 2026-12-29

The authenticated Orders adapter no longer silently substitutes `0` when the backend `total_amount` field is missing, null or malformed. It now rejects the malformed response so an invalid financial snapshot cannot be presented as a legitimate zero-value order. Added repository regression test source for malformed numeric text. Valid numeric values, including an actual zero, continue through `BigDecimal` parsing. This is display-data integrity only; order total remains distinct from payment collection/revenue. Target commits: `9d14eb9e283ce33c93bddc1a4c70bc856b2d1cdd`, `d7f8a7a3cec2f0b4455206124a22b15f9c8c6dbb`. Test source added but not run; Android SDK is unavailable and no local checkout/network is available to execute the repository wrapper. OWN-005 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

### OWN-005 order identity and pagination integrity — 2026-12-29

The read-only Orders adapter now rejects response rows with missing/blank order IDs instead of silently dropping them, and its required `total_amount` parser fails closed for missing, null or malformed values. Repository regression test source now covers malformed/missing/null totals, missing order ID and a 501-order two-page boundary (500 + 1), asserting exact Range offsets `0-499` and `500-999`. Valid zero totals remain valid. No new RPC or write operation; order totals remain customer-order snapshots, not collection/revenue. Target commits: `55f107c888560bb2c67f0ea7023fc4de67265683`, `c3a3581c4c62f1607b7a30b4f61967c0e01177b8`. Tests are source-only and NOT RUN; Gradle/wrapper files are not mounted in this runtime and Android SDK is absent. OWN-005 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## 25. OWN-005 duplicate-page response protection — 2026-12-29

Target `SupabaseOwnOrderRepository` now maintains a request-local set of stable order IDs and rejects a duplicate ID across or within returned pages. This prevents overlapping/inconsistent RPC pages from silently double-counting an order in the read-only list. Added `duplicateOrderAcrossPagesIsRejectedInsteadOfDoubleCounting` to the repository test source, exercising a repeated ID on page two after a full 500-row page.

**Verification:** implementation and test files were fetched after their sequential Target `main` writes and matched the intended content. Repository JUnit/Gradle, Android compilation, live RPC and RLS tests were NOT RUN because Gradle/wrapper and Android SDK are unavailable. No backend/database/production change. OWN-005 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## CORE-001 Supabase token lifetime validation — 2026-12-29

The shared Auth adapter now rejects token responses that omit both usable expiry fields, provide a non-positive expires_in, or provide an expires_at that is not in the future. Relative expiry uses checked addition to avoid overflow. Invalid token lifetimes are rejected before the token pair is persisted. Added a fake-transport regression test covering missing, zero and already-expired lifetime payloads.

Target commits: implementation 380a940bcba6549a33a7bc89bf28b98bdf58a5c4; test 6da1a3af029ae80815a0a200372a95320954a989. Files were reread after each write and matched. Test source is NOT RUN; no Gradle executable, local wrapper runtime or Android SDK is available in this environment. No live Auth request or backend/database change. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; live server-side identity predicate defects remain unresolved.


## CORE-001 Supabase token presence validation — 2026-12-29

`SupabaseAuthClient.parseTokens` now rejects blank/missing `access_token` and `refresh_token` values before constructing or persisting a session. Added `signInRejectsBlankAccessOrRefreshTokensBeforePersistence` test source for empty access token and whitespace-only refresh token. This closes a malformed-auth-response acceptance gap; it does not resolve the live server-side blocked-Admin predicate issue.

Target `main` implementation commit: `62df5c8339633466b42b558c00708516cd8cc173`; test commit: `f907c715ce78c98c853fb94c28a32830b11945b5`. Both changed files were fetched from `main` before their writes and reread after each write. Repository JUnit/Gradle, Android compile, runtime Auth refresh and live RLS tests were NOT RUN. No backend/database/production changes and no APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## CORE-001 token expiry integer validation — 2026-12-29

The shared Supabase Auth token parser now accepts `expires_at` and `expires_in` only as non-negative integral JSON numbers representable by a signed 64-bit integer. Fractional, quoted-string, missing, zero-lifetime, expired and out-of-range values fail closed before token persistence. Added regression test-source cases for fractional, string and overflow expiry values. This tightens response parsing only; it does not change the Supabase backend or live authorization.

Target commits: implementation 0dc8c82995e43fd77357857d5692300649d19290; tests e99e9799c50c89a6c30a8b11469ff7d10a2a3be0. Both files were fetched before their sequential writes and reread with exact content equality. Repository JUnit/Gradle/Android compile and runtime tests remain NOT RUN; no supported Android toolchain is available in this execution environment. No backend/database/production change and no APK build. CORE-001 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. The live blocked-Admin server predicate issue remains unresolved; business workspaces remain closed.

## Shared Supabase project transition checkpoint — 2026-12-29

**Owner decision:** The owner confirmed that Supabase project `bxffcrmelmrtircrmipp` is the final shared backend target for Admin App, User App and Website. This confirms `SUPABASE_PLATFORM_POLICY.md`; it does not imply the applications or schema are already migrated.

**Read-only backend evidence:** Project is `ACTIVE_HEALTHY` in `eu-west-1`, PostgreSQL 17.12. The project currently has no application tables in `public` or `private`, no recorded migrations and no Edge Functions. Auth users and Storage objects were previously observed empty. Security Advisor reports two warnings for `public.rls_auto_enable()`, a SECURITY DEFINER event-trigger function with EXECUTE grants to `anon` and `authenticated`; no grant/function change was made.

**Integration mismatch:** Current old Admin App `SupabaseClient.kt`, User App `Supabase.kt` and Website `src/services/supabase.ts` still reference the former project `xayxwilczioscmldqxxj`. Target Admin build configuration accepts `MMBAZAAR_SUPABASE_URL` and `MMBAZAAR_SUPABASE_PUBLISHABLE_KEY` from Gradle properties/environment, but no project configuration was committed. Source repositories remain read-only under the current Git policy.

**Schema blocker:** The former project is not listed in the connected Supabase account; a read-only `get_project` request for its ref returned permission denied. The old Admin repository exposes 31 incremental migration files, but no complete baseline schema dump was identified in the inspected `supabase/migrations` or `supabase/sql` paths. Do not replay incremental migrations against the empty new project or invent replacement tables/RPCs. Obtain a schema-only export from the former backend or restore read-only access before building a compatibility-preserving baseline.

**Status:** SUPABASE-001 = BLOCKED for schema bootstrap and app cutover pending former-backend schema evidence. No database migration, table creation, function deployment, app config change or source-repository write was performed.

## Fresh backend rebuild authorization — 2026-12-29

Owner clarified that the former Supabase project was intentionally deleted. Do not request former-project access or its export again. Rebuild the backend from verified source evidence in the read-only Admin App, User App, Website, Target contracts and approved business rules. The owner confirmed `bxffcrmelmrtircrmipp` as the final shared backend and explicitly instructed that its required tables and backend components be recreated.

The new project was verified empty of application tables and migration history before setup. First applied backend hardening migration: `20261229030401_harden_rls_event_trigger_function_acl`. Verification confirmed the existing `ensure_rls` event trigger remains enabled; `anon` and `authenticated` cannot execute `public.rls_auto_enable()`; Security Advisor security findings returned none after the change. This is the only backend change so far. No application tables, business RPCs, Edge Functions, storage buckets, Auth users, customer records or financial data have yet been recreated.

**Rebuild rule:** reconstruct a clean baseline schema and then add reviewed, ordered migrations for each capability. Do not replay legacy incremental migrations blindly: several depend on pre-existing tables/functions and some early supplier COD calculations were later superseded by the approved delivered-order-item markup/receivable policy. Preserve useful source behavior, but implement the latest approved business rules and enforce RLS/permissions server-side. Keep app cutover pending until the shared schema, RPCs, storage, Edge Functions and all three app callers are mapped and tested.

## Fresh Supabase backend rebuild — implementation batch 1 (2026-12-29)

**Target:** `bxffcrmelmrtircrmipp` (owner-confirmed final shared project). Former project was intentionally deleted; no old-project access/export is required.

**Applied and verified:** 19 live migration records are present. The core baseline plus follow-up migrations now create 42 public tables, and a catalog query confirmed RLS enabled on all 42. Core baseline plus follow-up migrations now create 42 public tables, and a catalog query confirmed RLS enabled on all 42. Includes users/staff, suppliers, categories/products/orders, settings/banners/ads/coupons/reviews, expenses/activity logs, chat/presence/reactions/stars, supplier sync metadata, own inventory purchase/adjustment ledger, single/multi-supplier fulfillment, supplier earned-profit/remittance/allocation/prepaid-delivery ledgers, own collection/refund records, reseller profiles/order-time price-margin snapshots/customer collections/potential payables/payout records, and catalog studio. Product images and private chat attachments buckets are created. `admin-image-upload` Edge Function is ACTIVE with JWT verification enabled.

**Security evidence:** Security Advisor security checks currently report no findings. All 42 public tables have RLS enabled. Anonymous access to purchase_price and orders is denied; anonymous execute on admin mutation RPCs is denied. Admin product RPCs are SECURITY INVOKER public wrappers calling role-checked private implementations. Product read views that triggered SECURITY DEFINER view findings were removed. Blocked-user status is checked by the role helper. This is not yet full Auth/RLS runtime acceptance because no real admin/staff/customer identities exist in the new project.

**Still IN PROGRESS:** product create/update/delete RPCs; checkout/order RPCs and guest-token flows; order status/refund/courier/note RPCs; review/search/category-resolution RPCs; supplier API credential vault/management and ResellHat sync/backfill Edge Functions; notifications; complete reseller workflow; app configuration/cutover; end-to-end integration and runtime tests. Reseller payable records remain unconfirmed until settlement policy is approved. Supplier commission is not inferred; Earned Profit confirmation requires explicit supplier basis and amount. No customer/financial rows have been seeded.

**Verification limitations:** SQL migrations applied and schema/security metadata queried. Edge Function deployment status verified, but no authenticated image-upload runtime test was possible because there are no admin accounts or product data. No Android build, Gradle/JUnit, device or APK test was run.

## CORE-001 live authorization contract recheck — 2026-12-29

**Status:** Admin identity contract `AUDITED` (server blocked-account predicate confirmed); staff identity read `BLOCKED` on current RLS policy; overall CORE-001 remains `IN PROGRESS`, `NOT VERIFIED`, `NOT ACCEPTED`.

Fresh read-only inspection of the final Supabase project `bxffcrmelmrtircrmipp` corrected a stale earlier finding: `private.current_admin_role()` checks `users.is_blocked` before returning the role, and `private.is_admin()` delegates to it. Product/order/user role helpers also use this current role resolver. Therefore the old statement that `private.is_admin()` ignores blocked Admin status is no longer current.

A distinct staff sign-in blocker was verified. `public.staff` has only `staff_admin_all`, guarded by `private.can_manage_staff()`, and no self-read policy. The Target `SupabaseAuthClient.findStaffAccessProfile()` requests the signed-in user's own staff row. A non-Admin staff user cannot satisfy the existing staff policy, so the resolver sees no staff row and denies access. `public.users` self-select policy does not grant staff-table access. Do not alter live RLS without owner approval. Admin identity path remains eligible for further implementation/testing; staff login requires an approved self-read RLS contract.

Evidence: live function definitions for `private.current_admin_role`, `private.is_admin`, `private.can_manage_products`, `private.can_manage_orders`, `private.can_manage_users`; current RLS policy definitions for `public.users` and `public.staff`; authenticated table grants. No backend mutation, authenticated user test or app runtime test was performed.


## CORE-002 Own Business workspace integration — 2026-12-29

**Status:** `MIGRATED` source integration only; `TESTING` / runtime and acceptance NOT VERIFIED.

Added `OwnBusinessWorkspaceActivity` as a non-exported, Admin-only authenticated workspace. `MainActivity` routes only a server-resolved `AdminAccount` whose client policy allows both product and order management. The workspace rechecks the in-memory authenticated principal and applies action policy again before each feature route. It does not expose Staff, Supplier or Reseller routes. Sign-out returns to the sign-in activity.

Connected the existing canonical feature components/controllers/repositories for Own Products, Inventory, Purchases and read-only Orders. Product image selection uses the platform document picker and the existing bounded JPEG/EXIF image reader; no broad storage permission was added. Purchases use the purchase repository/RPC adapter; stock adjustment remains inventory-owned; Orders remains read-only and its amount is not labelled as cash received or revenue. No new business data owner or backend contract was introduced.

Target files: `OwnBusinessWorkspaceActivity.kt`, `MainActivity.kt`, `AndroidManifest.xml`. The Activity is `exported=false`. Backend/RLS and production data were not changed. Build/lint/JUnit/UI/device and authenticated integration tests are NOT RUN because Gradle and Android SDK are unavailable in this environment. CORE-002 remains NOT VERIFIED / NOT ACCEPTED; do not treat this integration as app completion.


## Continuation verification correction — 2026-12-29

A fresh Target `main` inspection corrected the earlier toolchain note: the repository DOES contain `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` and `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.11.1). The execution container has Java 21 but no installed Gradle executable and no Android SDK / ANDROID_HOME / ANDROID_SDK_ROOT. Therefore the wrapper is available in the repository, but Gradle sync/compile, lint and Android/JUnit tasks remain NOT RUN; no APK was built. Earlier statements that the repository had no wrapper are stale and superseded by this check.

Read-only live Supabase recheck of owner-approved project `bxffcrmelmrtircrmipp`: project `ACTIVE_HEALTHY`, PostgreSQL 17.12; 19 applied migration records; 42 public tables with RLS enabled; Edge Function `admin-image-upload` ACTIVE with JWT verification; current Supabase issue checks returned no findings (security/performance/health checks complete). No Auth users or business rows were created and no backend mutation was performed. The current public/private function inventory contains product READ and inventory purchase/adjustment operations but no product create/update/delete RPCs. Own Product create/edit/active-state controls must not be treated as backend-integrated until the mutation contract is implemented and tested. Supplier/Reseller policy-dependent operations remain governed by the approved open decisions.


## 26. OWN-002 Own product catalogue RPC integration — 2026-12-29

**Delivered:** replaced the stale /rest/v1/own_products access (the view had been removed by the live hardening migration) with admin_get_own_products. Added admin_save_own_product for create/update and admin_set_own_product_active for activation changes. Private SECURITY DEFINER implementations explicitly check private.can_manage_products(); public wrappers are SECURITY INVOKER. Product create/update accepts only catalogue fields. Stock and purchase cost are not accepted from the client; new products start with zero stock/cost, and subsequent stock/cost changes remain owned by Inventory/Purchases.

**Target main commits:** backend migration file 73f9cd7837c62e0ffa0514fb42420be4e4574b58; repository adapter cb85fff6657140ad43f0707e5488eabaa3fa3563; JSON mapper 2382a7e23bac7db038bded20d008fdf1d6713790; repository contract tests 99843f69ed532fb18d8216b2c26c7635a5ecf19c.

**Backend evidence:** migration own_product_catalogue_write_rpcs is present in live applied migration history. Live catalog inspection confirmed private implementations are SECURITY DEFINER, public wrappers SECURITY INVOKER, anon cannot execute either write RPC, and authenticated has EXECUTE. Products/categories remain empty (zero rows). Supabase issue checks returned no findings; security/performance/health checks completed. No customer or financial records were created.

**Not run:** Android compilation, JUnit, UI/device and authenticated positive/negative RPC tests; this environment has no local Target checkout/Android SDK/usable Gradle execution. The SQL migration applied successfully and metadata/ACL were read back, but authenticated behavior is NOT VERIFIED. OWN-002 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## 27. OWN-003 inventory read contract correction — 2026-12-29

The inventory adapter's former direct /rest/v1/own_products read was stale because the live view was removed during product security hardening. Inventory now uses the same guarded admin_get_own_products RPC as Own Products, preserving its stock and purchase_price projection for the authenticated product manager while keeping the feature's stock-adjustment RPC as the only inventory writer. Updated the inventory repository contract test. Target commits: 63ee7cd3b2d4b797d982851978fd1a50e73d0fee (repository), 497038548193d731d48fbbacec1956329698fc71 (test). JUnit/Android compile and live authenticated runtime tests NOT RUN. OWN-003 remains IN PROGRESS / NOT VERIFIED.

## 28. Owner-approved task deduplication and batch delivery — 2026-12-29

**Execution rule:** before starting a capability, match its existing capability ID and scope against this tracker, latest Target main commits, current implementation and docs/AGENT_HANDOFF.md. Do not create or implement duplicate work. Keep one canonical owner and update the existing tracker entry with current state/evidence/next action.

**Evidence reuse:** completed audit or test evidence remains reusable while the inspected code, backend schema/policies, configuration and dependencies are unchanged. Repeat only the affected check when evidence becomes stale, a defect appears or a concrete implementation decision requires it. No project-wide re-audit for a local change.

**Delivery cadence:** group dependency-ready work into coherent end-to-end batches; use approximately 80/20 implementation-to-focused-verification/documentation as a planning guide. Run focused checks during work and consolidated applicable regression checks at batch boundaries. Continue the next unblocked capability within the session where practical. Security, Auth/RLS, permissions, financial reconciliation and integration tests remain risk-driven mandatory checks.

**Reporting:** update tracker/status/handoff/independence at meaningful batch boundaries, not after every file. Keep chat updates concise. This policy reduces duplicate effort but does not relax Git, business-policy, backend, production-safety, testing or acceptance rules.


## 29. OWN-007 Finance and expenses source/backend audit — 2026-12-29

**Source classification:** `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`. Old Admin source contains Finance domain, data repository, ViewModel, UI, expense list/add/delete and financial metrics. Exact source paths:
- `feature/finance/finance-data/src/main/kotlin/com/mmbazaar/admin/data/finance/SupabaseFinanceRepository.kt`
- `feature/finance/finance-domain/src/main/kotlin/com/mmbazaar/admin/domain/finance/FinanceRepository.kt`
- `feature/finance/finance-domain/src/main/kotlin/com/mmbazaar/admin/domain/finance/FinanceMetricsPolicy.kt`
- `feature/finance/finance-ui/src/main/kotlin/com/mmbazaar/admin/ui/finance/FinanceViewModel.kt`
- `feature/finance/finance-ui/src/main/kotlin/com/mmbazaar/admin/ui/finance/FinanceFragment.kt`

Observed source behavior: expenses are paginated (500 rows per page for full fetch; separate bounded page method), newest-first, searchable, addable with nonblank title and positive finite amount, and deletable. Expense add also attempts a best-effort activity log. Finance metrics combine an authoritative server summary with delivered/non-refunded App/Web customer-payable attribution and supplier ledger values. Preserve the sector-specific metric labels and do not reinterpret supplier product sales as MM BAZAAR cash received.

Live target backend evidence: `public.expenses` has columns `id, title, amount, by, created_at, created_by`; RLS is enabled and its sole policy is authenticated `ALL` guarded by `private.can_manage_finance()`. The live predicate is `private.current_admin_role() in ('admin','manager')`. No expense-specific RPC exists. The live database has no expense rows. Existing Target Android tree has no Finance/Expenses feature implementation or finance permission action.

**Target mapping:** OWN-007 remains AUDITED, not migrated. Canonical owner: Own Business Finance/Expenses. Implement a read/add flow behind an explicit Admin/Manager finance permission and RLS. Do not migrate the old hard-delete behavior: posted financial history must be corrected by traceable reversals/adjustments, and no approved expense reversal policy or backend contract is present. Finance metrics need their own verified summary contract and reconciliation before display. Do not add supplier/reseller amounts into Own Business expenses or revenue.

Checks: read-only source file inspection; read-only live schema, RLS policy and finance predicate inspection; Target tree inspection. No database mutation, application code change, authenticated RPC test or Android build/test was run. OWN-007 is not VERIFIED or ACCEPTED.


## 30. OWN-007 finance permission foundation — 2026-12-29

Added `AdminAction.MANAGE_FINANCE` to the Target client access policy, aligned to the live `private.can_manage_finance()` predicate: Admin and Manager only. Product Manager and Order Manager are denied. Added unit-test cases for Manager/Admin allow and Order Manager/Product Manager deny. Files: `app/src/main/java/com/mmbazaar/admin/core/security/AdminAccessPolicy.kt` and `app/src/test/java/com/mmbazaar/admin/core/security/AdminAccessPolicyTest.kt`. Both writes targeted main and were re-fetched/content-verified. Tests were added but NOT RUN. This client action is only a UI gate; live RLS remains authoritative. Finance/Expenses feature itself is not yet implemented.


## 31. OWN-007 Own Business Finance expense ledger implementation — 2026-12-29

Implemented the first usable Finance/Expenses slice in Target main:
- Added Own Business-owned expense domain contract and Supabase PostgREST repository.
- Added authenticated, bounded 50-row paging against live `public.expenses`, newest-first.
- Added validated expense creation with authenticated actor attribution in both `by` and `created_by`.
- Added controller state, search, paging, add flow and refresh behavior.
- Added native Finance screen to Own Business workspace navigation, gated by `MANAGE_FINANCE` (Admin/Manager only); existing RLS remains authoritative.
- Historical entries are read-only in this screen. No hard delete or mutation/reversal path was added.
- Added repository tests for paging, mapping, create payload, validation and RLS denial; controller tests for add, search, validation and no duplicate retry after successful write / failed refresh.

Files under `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/finance/`, plus `AdminApplication.kt`, `OwnBusinessWorkspaceActivity.kt`; tests under matching `app/src/test/java/.../finance/`.

Writes were made to main and re-fetched/content-verified. Android Gradle/JUnit execution remains NOT RUN because the available environment has no Android SDK/build runner. Live database was inspected read-only; no migration or business data was created. OWN-007 remains IMPLEMENTED_PENDING_BUILD_AND_RUNTIME_VERIFICATION, not accepted/production-ready.

## 32. Finance navigation usability — 2026-12-29

- [x] Make Own Business feature navigation horizontally scrollable so Finance remains reachable on narrow displays.
- [ ] Verify layout on Android emulator/device and run app build when Android SDK environment is available.


## 33. OWN-007 Finance implementation hardening and live-contract boundary — 2026-12-29

Continued the existing Finance module without redoing its implementation. Hardened expense creation so it fails closed when the authenticated actor ID is unavailable instead of writing a synthetic `admin` attribution; `by` and `created_by` now both require the resolved authenticated user ID. Added a repository test proving missing actor identity causes no backend request. Corrected the controller test fixture to use the current String timestamp domain contract (the previous Instant fixture was incompatible). Finance pagination UI now disables the load-more action while loading/saving and hides it when the server page is exhausted.

Fresh live schema check: `public.expenses` contains `id, title, amount, by, created_at, created_by`; its only authenticated policy is ALL guarded by `private.can_manage_finance()`. Expense count is currently zero. The current public/private function inventory contains no Own Business finance-summary RPC; the only financial-summary RPC found is supplier-specific. `admin_get_own_inventory_summary()` includes delivered Own-product sales GMV, COGS and gross profit, but this is not evidence of customer cash received and has no expense-period reconciliation contract. The live `orders` table has `source` and `order_source` columns but no verified populated attribution contract, and the earlier source audit established checkout does not pass source attribution. Do not infer paid collections from delivered status or label GMV as cash/revenue.

Remaining OWN-007 gates: define/verify Own Business finance metric semantics and reconciliation (including cash receipt/refund ownership and expense period treatment); provide a trusted own finance summary/collection backend contract; determine a safe traceable expense correction/reversal policy before any edit/delete action; run Gradle/JUnit/Android integration checks in an Android SDK-capable environment. No Supabase schema/data mutation was made. Latest source commits: repository actor hardening `8585e7247b7c81755534e6dd4a93f24980431423`; controller fixture correction `c7e6ed2940bf87e007b33602055ee49e02f7689a`; repository test `6fbb48a3eea983bad8fdf47c2b0089385d4e34f5`; pagination UI `ddc17e295302d545eeef879968a1a426761de0ef`. These are source changes, not test-pass evidence. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## 34. OWN-007 Finance regression-test repair and pagination coverage — 2026-12-29

Continued the active Finance module. Repaired the expense repository test file's malformed escaped-newline test body and corrected JSON payload assertions to match the actual serialized request. Added a guard test proving invalid page bounds do not reach the backend. Removed the unreachable synthetic actor fallback from the repository payload; both attribution columns now use the already-required authenticated actor ID directly. Rebuilt the controller test fixture around the String timestamp contract and added a 51-row pagination test proving the second page appends once and load-more stops after the final partial page.

Target main commits: `bbe7ea0420ed154acf4491617efd74dda873407f` (repository tests), `8dbbc5c5750285e2a9dd16ca3629268df717c4d4` (repository attribution cleanup), `37e97ca4f9a3b2971d9afc969ed3521edcc4bfce` (controller tests), `12991dcdf296e178cd99f13df8587189248005dd` (JSON assertion correction). Each write targeted main with the current blob SHA and was re-fetched for content verification.

No Supabase schema/data mutation. Tests are added/repaired but NOT RUN; Android Gradle/JUnit execution remains unavailable because this environment has no Android SDK/build execution. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. Remaining blockers are the owner-approved own-finance collection/metric semantics and trusted summary contract, traceable expense correction/reversal policy, plus Android build/runtime verification.


## 35. OWN-007 Finance form and feedback hardening — 2026-12-29

Improved the expense screen's submission and feedback behavior: the add-expense action is disabled while loading/saving, save-success messaging takes priority over a follow-up refresh error (so a committed expense is not mistaken for a failed write), and the empty state distinguishes an empty ledger from a search with no matches. The expense description field now applies the same 240-character input cap as repository validation. Existing history remains immutable in this screen. Main commit: `b1600e0ce647d9a3ed224a9dcd8c6f0861e9aee4`. Source was re-fetched and content-verified. Android UI/build tests remain NOT RUN because the environment lacks Android SDK/build execution. Finance remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.

## OWN-007 Finance regression hardening — 2026-12-29

Added controller coverage proving a second expense submission and concurrent reload are ignored while the first write is in flight. Expanded repository coverage for blank/overlong descriptions, amounts exceeding two decimal places, and propagation of denied expense inserts. Commits: `fd55fc8813cc62f24ac1ac4272c287760abe6ec6`, `36f0a810c4282ec5ba22389a7552dab67c5413c9`. Both test files were re-fetched and exact-content verified. These tests have not been executed: Android SDK/build execution remains unavailable, and no push-triggered workflow run was returned for the latest commit. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED; approved finance collection/metric semantics, traceable correction policy, and Android/JUnit runtime verification remain open. No Supabase mutation.


## 36. OWN-007 Finance keyset pagination and loaded-scope clarity — 2026-12-29

Replaced offset pagination for the Own Business expense ledger with stable keyset pagination ordered by `created_at DESC, id DESC`. The next page is anchored to the last row's timestamp and text ID, so new expense inserts ahead of the current list no longer shift offsets and cause duplicate/missing rows across page boundaries. The repository keeps each bounded request at Range `0-(limit-1)`; the cursor predicate uses the verified non-null `expenses.created_at timestamptz` and `expenses.id text` fields. No schema/index/data mutation was made.

Updated the controller/domain contract to carry the cursor, added adapter test coverage for encoded PostgREST cursor predicates and first-page behavior, and updated controller test coverage for cursor progression and end-of-list handling. The Finance search hint and status now clarify that search/count cover currently loaded entries, not the entire unpaged ledger.

Target main commits: `8118d68b1abc21801ccfcfd6a0fd3aec079ffe1b` (domain cursor), `97b22d640106d4c987d798ea6ce75100a30a70ed` (keyset adapter), `57d15773a306a9acefa0951a203bff0fca656bf6` (controller), `0952dfe9fde98cc6cb721c51d147f2160424e908` (UI scope labels), `c846a1c9098377586d2fab71e38698ef4d7cde95` and `c49c9ccb645ace179519fdb8a67a5a3fe8f24b4b` (repository/controller regression tests).

Verification: compiled the Finance domain/controller logic with Kotlin 2.2/JDK 21 and ran an isolated coroutine smoke harness; keyset cursor progression, 50+1 append and end-of-list guard passed. Repository JUnit, Android Gradle compilation, Android UI/runtime and authenticated live Supabase integration tests remain NOT RUN because this environment has no Android SDK and no local Target checkout/build runner. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED. Finance summary/collection semantics and traceable expense correction/reversal policy remain unresolved; no destructive action was added.


## 37. OWN-007 expense form inline validation — 2026-12-29

The new-expense dialog now validates the trimmed description and amount before closing. Empty/overlong descriptions and non-positive, malformed or over-precision amounts show field-level errors while preserving the entered values; valid submissions proceed through the existing controller and authenticated repository path. This is UI input handling only and does not alter finance policy, backend schema or historical records. Source commit: `cce950a15ba13c9f64695157d4adf78ccd5113ae`. Android compilation, UI/device and JUnit tests were NOT RUN because this environment has no Android SDK/build runner. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## OWN-007 expense ledger presentation checkpoint — 2026-12-29

Added loaded-ledger and filtered-result expense totals, Bangla-locale BDT formatting and localized date display. Added controller coverage for loaded and filtered totals. This total is explicitly scoped to currently loaded pages; it must not be represented as a lifetime/all-record total. Source commits: `1dee1d40b012382db96beb7630821edf72bf8590`, `6ebe44d4e6c7200ca4840752b83d58632aea0b5a`, `84969af394dbfb2600fd22cc27d88da16a5b8933`. Android build/JUnit/device checks NOT RUN in this environment; OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


## OWN-007 Finance collection-ledger continuation — 2026-12-29

Target now reads the latest 50 rows from the existing `public.own_customer_collections` table through the authenticated Supabase REST gateway. Controller and UI keep collection amount separate from expense amount and label the aggregate as the recent loaded subset. Each record displays order ID, amount, method, transaction reference, received timestamp and note. Live database verification confirmed RLS enabled, policy `own_customer_collections_finance_read` using `private.can_manage_finance()`, and authenticated SELECT only. No schema, data, or write privilege was changed; no collection-write, refund, reconciliation or profit formula was invented.

Commits: `ad8ba8949f280351711d778653a137a623158ad7`, `7364edb414881232d666ede8c67db9b86d0fbfdc`, `d681fc93ba868bce7122fbbc460f3c22148bfadf`, `6211078ef0eb886a0cacb1d7aed4bef4b0632034`, `2fb40498daa3ee5439d2c1630e4c5335152fa2b3`, `040d1fbb84c5499dbbaf82f8a288efe60164669b`. Controller tests updated but NOT RUN. Gradle/Android build, UI/device and authenticated runtime verification remain NOT RUN. OWN-007 remains IN PROGRESS / NOT VERIFIED / NOT ACCEPTED.


### OWN-007 collection repository regression coverage — 2026-12-29

Added adapter tests for collection row mapping, bounded newest-first query shape, finance-RLS denial propagation and invalid page bounds. Commit: `1a66c7835da46220b6fac941091dec67a4035f9b`. Tests remain NOT RUN; no Android SDK/build runner is available in this environment. This does not change the Finance acceptance status.


## 11. Code-first Dashboard implementation checkpoint — 2026-12-29

Target `main` now includes the first integrated Own Business Dashboard slice:
- `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/domain/OwnDashboardSnapshot.kt`: derives operational counts and a clearly labelled all-status customer order-value projection from existing order/product repositories. It explicitly documents that the projection is not cash received, recognized revenue or profit.
- `.../dashboard/presentation/OwnDashboardController.kt`: loads orders and own catalogue concurrently, exposes loading/error/snapshot state.
- `.../dashboard/presentation/OwnDashboardView.kt`: responsive native scrollable overview with order, delivered, open-order and active-product metrics, GMV-style total, recent orders and a shareable CSV export of order ID/status/customer order value/item count/created date.
- `app/src/main/java/com/mmbazaar/admin/OwnBusinessWorkspaceActivity.kt`: adds Overview navigation and opens the Dashboard on workspace entry; refresh, Orders and Products shortcuts are connected.

The Dashboard is **CODE IN PROGRESS**, not complete: executive financial analytics, verified date-range reporting/export, and a canonical approved financial summary contract are not yet implemented. Supplier COD is not presented as MM BAZAAR cash. No test/build/runtime verification was run per current owner instruction.


### Dashboard operational analytics completion update

Added customer count (distinct non-empty phone numbers), cancelled-order count, average customer order value, order-status breakdown and top-five item demand using order-item quantity snapshots. Added all-order CSV report sharing. Dashboard now covers the safe operational data already available through the existing Orders and Own Products repositories. The separate financial executive summary remains blocked because Target has no confirmed canonical approved financial-summary contract wired into its composition root. No Supplier COD, revenue or profit inference was added. Dashboard operational slice is CODE COMPLETE / NOT VERIFIED; financial analytics are BLOCKED on the backend contract.


## 12. Own Products code continuation — 2026-12-29

Target `main` adds:
- Product cards show selling price, optional previous price, category, brand, description and whether an image is attached.
- Search now covers title, brand, description and category name.
- Category and active/inactive filters are exposed in the catalogue UI and wired through workspace actions into controller state.
- Product price policy rejects values with more than two decimal places.
- Existing guarded RPC persistence and image upload path remain in place; no direct table writes or inventory/cost fields added.

OWN-002 remains CODE IN PROGRESS / NOT VERIFIED. Remaining UI work includes an actual remote image preview and any incomplete category/editor workflow. No tests/builds run per owner instruction.


### OWN-002 completion update

Own Products catalogue code scope is complete: list, metadata search, category/status filters, create/edit, active/inactive guarded RPC, category assignment, selling/previous price, brand/description, HTTPS public product-image previews, bounded image picker/compression/upload, and two-decimal price validation. Inventory quantity and purchase cost remain excluded. Status: CODE COMPLETE / NOT VERIFIED. No tests/builds run per owner instruction.


## 13. Own Inventory code completion — 2026-12-29

- Added unified movement domain projection for own purchases and stock adjustments.
- Extended the authenticated repository to call the deployed `admin_get_own_inventory_summary` RPC and map its `purchases` and `adjustments` arrays. Financial summary fields from that RPC are deliberately ignored; this module does not infer revenue/profit.
- Inventory screen now renders searchable purchase/adjustment history, quantities, stock-before/after, unit-cost snapshots, purchase totals, vendor, invoice, reason/note and timestamp.
- Added CSV sharing for the inventory movement ledger.
- Existing current-stock projection and guarded adjustment RPC remain the only stock mutation path; negative stock is prevented and ambiguous network outcomes require refresh before retry.
- Status: CODE COMPLETE / NOT VERIFIED. No tests/builds run per owner instruction.


## 14. Own Purchases code completion — 2026-12-29

- Added `OwnPurchaseRecord` history projection and repository contract.
- `SupabaseOwnPurchaseRepository` now reads the purchase ledger from deployed `admin_get_own_inventory_summary` and maps the latest maximum 100 purchase rows.
- Purchase controller loads catalogue and history, searches history by product/vendor/invoice/note, refreshes history after a successful purchase and distinguishes a committed purchase from a cancelled later history refresh.
- Purchase screen now displays recent purchase records with quantity, unit cost, total cost, vendor, invoice, note and timestamp; added CSV sharing.
- Existing guarded purchase RPC remains the only purchase/stock/weighted-average cost writer. No direct table mutation, edit or destructive delete added.
- Status: CODE COMPLETE / NOT VERIFIED. No tests/builds run per owner instruction.


## 15. Own Orders read-only capability completion — 2026-12-29

- Expanded order search to include item titles in addition to order ID, customer, phone and address.
- Added completed, returned, refunded and failed status filters alongside existing operational states.
- Added shareable CSV export of the complete loaded order list, including customer/order snapshots and item summary.
- Existing read-only detail dialog retains customer contact/address, order value, payment method, item options and status timeline.
- Customer order value is explicitly not cash received/revenue. No order status, refund, delete or Supplier fulfillment mutation was added because the required semantics/ownership are not approved.
- Status: read-only capability CODE COMPLETE / NOT VERIFIED; write actions BLOCKED on approved workflow/backend contracts. No tests/builds run per owner instruction.


## 16. Own customer collection read-only improvements — 2026-12-29

- Added separate collection-ledger search by order ID, payment method, transaction reference and note.
- Added CSV export for the loaded Own customer collection records.
- The view continues to label the list as the latest 50 records and totals only those loaded records.
- No payment channel, cash-received/revenue classification, collection write, refund/reversal, delivery cost or payer rule was inferred.
- Collection read/search/export slice: CODE COMPLETE / NOT VERIFIED. Full OWN-006 sales/delivery remains BLOCKED on canonical payment attribution and delivery ownership/contracts.


## 17. Own Finance approved ledger code completion — 2026-12-29

- Existing paginated Own expense ledger, search, Admin/Manager-governed expense entry and latest-50 Own collection read projection retained.
- Added CSV export of currently loaded expense rows; export explicitly contains loaded rows only, not a full-ledger claim.
- Added separate collection search and CSV export for latest 50 records.
- Expense edit/delete/reversal, collection writes/reconciliation, profit/revenue and cash summary remain blocked until immutable-ledger and approved financial contracts exist.
- Approved ledger UI/code slice: CODE COMPLETE / NOT VERIFIED. No tests/builds run per owner instruction.


### OWN-001 Own Dashboard inventory expansion — 2026-12-29

- Connected the dashboard to the existing Own-only inventory repository alongside the Own product directory.
- Added current Own stock-unit total and count of products at zero or negative stock. No low-stock threshold, order metric, revenue or financial inference is introduced.
- Own product counts remain sourced only from the Own catalogue; inventory figures remain sourced only from the guarded Own inventory projection.
- Status: expanded Own operational dashboard **CODE COMPLETE / NOT VERIFIED**. No tests/builds run per owner instruction.


### OWN-004 Purchases screen rendering correction — 2026-12-29

- Restored purchase-history rendering inside `OwnPurchaseView.render`; the history branch had been outside the function scope and prevented the screen source from being valid Kotlin.
- Product cards, purchase outcome safeguards and the existing 100-record history projection are preserved.
- Status: source correction committed; **NOT VERIFIED** (no build/tests run per owner instruction).

### OWN-005 Own Finance view source correction — 2026-12-29

- Removed a duplicate `csvCell` helper declaration in `OwnFinanceView`, leaving one shared CSV-escaping implementation for both expense and collection exports.
- Corrected Finance Summary line breaks so the separate loaded-ledger totals render as distinct lines rather than literal escape characters.
- No financial formula, data scope, backend contract or sector attribution changed.
- Status: source correction committed; **NOT VERIFIED** (no build/tests run per owner instruction).

## FINAL OWNER DIRECTIVE — STRICT INDEPENDENCE ACCEPTANCE GATE (2026-12-29)

All feature records and future implementation must conform to the strict owner requirement: Own, Supplier and Reseller have separate code roots, UI/state/navigation, domain functions, repositories/data sources, API/RPC contracts, settings, database namespaces/tables/functions/triggers/RLS/grants, ledgers and audit records. No cross-model business imports/calls or shared business logic/data. Only neutral infrastructure may be shared. Cross-model exchange uses explicit versioned integration contracts/events only.

A sector discriminator in a shared business table is not sufficient. A model cannot be marked independent until its code dependency graph, data/RLS access boundary, function ownership and failure isolation are evidenced in docs/INDEPENDENCE_AUDIT.md. This is a target/acceptance rule, not a claim that existing modules already satisfy it. Preserve existing code and data while refactoring safely; no destructive production migration without owner approval.


## Reseller policy settings foundation — 2026-12-29

- [x] Independent Reseller policy domain, validation, repository, controller and Admin settings UI.
- [x] Independent Reseller workspace Activity and Admin-only navigation entry.
- [x] Dedicated `reseller_business.policy_settings` table with RLS enabled and direct client table privileges revoked.
- [x] Admin-guarded private RPCs and public RPC wrappers for independent pricing, delivery and payout policy settings.
- [x] Per-section configured flags; dependent actions must remain fail-closed until their policy section is configured.
- [ ] Reseller catalogue eligibility/publication, source provenance and versioned Own/Supplier price integration.
- [ ] Reseller profiles, order intake, fulfilment, customer collections, payable/payout, reporting and full workflow.
- [ ] Prove end-to-end code, data/RLS, function, permission and failure isolation.

This is a partial implementation milestone, not Reseller model completion. **NOT VERIFIED**; no build/tests/lint/device checks run.


## Reseller catalogue implementation slice (2026-12-29)
- [x] Separate Reseller catalogue table, RLS and Admin-only read/write RPCs.
- [x] Versioned source provenance fields for Own/Supplier catalogue snapshots; source sector and source product identifiers remain explicit.
- [x] Reseller catalogue Android domain/repository/controller/view and workspace navigation.
- [x] Customer price calculation from source base price and configured markup; backend publication gate and configured min/max enforcement.
- [ ] Automated source snapshot adapters from Own Business and Supplier Business (must use explicit versioned integration contract; no direct cross-sector repository/table dependency).
- [ ] Reseller profile/eligibility and per-reseller pricing configuration.
- [ ] Product publication sync to Reseller App and Website, order intake, fulfilment, collection, payable/payout, reports and end-to-end lifecycle.
- [ ] Build/test/device verification remains intentionally deferred by owner instruction.


## Reseller source integration slice (2026-12-29)
- [x] Neutral source adapter reads guarded Own and Supplier catalogue projections and maps them into versioned Reseller-owned snapshots.
- [x] Own source price and Supplier purchase cost are mapped as separate authoritative source-base-price inputs.
- [x] Source refresh preserves Reseller markup, delivery override and publication state; new source products remain drafts.
- [x] Inactive source products automatically become unpublished in the Reseller catalogue.
- [x] Admin workspace action for Own + Supplier source sync.
- [ ] Reconcile hard-deleted/source-removed products once an authoritative deletion contract is defined.
- [ ] Publish eligible Reseller catalogue to Reseller App and Reseller Website through their approved integration contract.

## Reseller profile management
- [x] Isolated Reseller profile table and status history audit table.
- [x] Admin-only read/save RPCs and RLS/direct-access denial.
- [x] Reseller profile create UI and independent repository/controller.
- [x] Approval, activation, suspension and rejection actions.
- [ ] Profile edit UX and status history display.
- [ ] Reseller account onboarding/auth identity binding.
- [x] Edit an existing profile by selecting it from the Reseller list.


## Reseller Business — expanded Admin catalogue/profile/eligibility implementation (2026-12-29)

- [x] Catalogue search and edit of existing source snapshots, including Reseller markup, delivery override and publication state; source base price is read-only in edit mode.
- [x] Preserve source revision, source update timestamp and source snapshot provenance on Admin catalogue edits.
- [x] Keep source-sync completion feedback after refreshing the catalogue list.
- [x] Profile search, status-change confirmation and status-history rendering from the existing append-only audit trail.
- [x] Per-reseller markup field with backend min/max enforcement when pricing scope is `per_reseller`.
- [x] Dedicated `reseller_business.reseller_catalogue_access` mapping with Admin-only get/save RPCs, unique reseller/product assignment and RLS/direct access revoked.
- [x] Backend pricing-scope enforcement for `global`, `per_reseller`, `per_product` and `per_reseller_product`; customer price is calculated from authoritative source base price.
- [x] Per-reseller/product delivery override is distinct from the effective delivery charge; both values are stored separately.
- [x] Source refresh recalculates current eligible reseller prices from new source base prices, refreshes non-overridden product/order policy delivery amounts, and disables assignments when the source becomes inactive.
- [x] Independent Reseller eligibility repository/controller/view and Admin workspace navigation.
- [ ] Bind approved Reseller profiles to authenticated Reseller App identities; do not infer identity from phone/email alone.
- [ ] Publish safe, per-reseller catalogue projections to the actual Reseller App and Reseller Website. Do not expose supplier purchase cost, source base price, Admin notes or other private fields.
- [ ] Reseller App/Website order intake, Admin WhatsApp intake verification, independent Reseller order queue and order lifecycle.
- [ ] MM BAZAAR fulfilment/delivery workflow, customer collection ledger, base entitlement, reseller payable and payout workflow.
- [ ] Reseller reports and end-to-end lifecycle/permission/isolation acceptance.

Status: implemented Admin profile/catalogue/eligibility slice **CODE COMPLETE / NOT VERIFIED**. Reseller Business as a whole remains **CODE IN PROGRESS**. No tests/builds/lint/device checks run under owner instruction.

Read-only integration mapping note: the inspected `MM_BAZAAR_USER_APP` is the customer User App and `MM_BAZAAR_WEBSITE` is the customer storefront. Their current source trees did not provide a dedicated Reseller App or a verified reseller-specific catalogue/order contract. Reference repositories were not modified.


## Reseller authenticated identity and safe catalogue projection — 2026-12-29

- [x] Add explicit Auth User UUID binding field to Admin-managed Reseller profile model, repository, controller and UI.
- [x] Preserve bound identity during profile status changes; do not infer identity from phone/email.
- [x] Author additive migration for unique `reseller_business.resellers.auth_user_id` binding and Admin-side validation of existing unblocked customer identities; reject staff identities.
- [x] Author trusted active-reseller resolver based on `auth.uid()` and a scoped catalogue RPC returning only published/eligible customer-facing rows, price and delivery charge.
- [ ] Obtain required live-access/security approval and apply `20261229140000_reseller_account_binding_and_catalogue_projection.sql` to approved Supabase project.
- [ ] Integrate the RPC into the actual Reseller App and Reseller Website after their dedicated client contracts are available.

Status: Android and migration source **CODE COMPLETE / NOT VERIFIED**; migration **NOT APPLIED**. No live schema or access permissions changed in this batch.


## Reseller order intake and Admin queue — 2026-12-29

- [x] Define isolated Reseller-owned order, item snapshot and submission-history tables in migration source.
- [x] Add authenticated intake that derives reseller identity from the bound Auth session and validates active profile, configured policy and current product eligibility.
- [x] Snapshot source provenance, source base price, reseller markup, customer price, delivery charge and quantity per order item.
- [x] Keep initial state as submitted; no auto-acceptance or unapproved lifecycle transitions.
- [x] Add Admin-guarded paginated/searchable queue RPC and Android Reseller order list/detail UI.
- [ ] Obtain required live-access/security approval and apply identity/catalogue migration `20261229140000` plus order migration `20261229141000` in order.
- [ ] Integrate authenticated submission with the actual Reseller App and Website clients.
- [ ] Define verified WhatsApp reseller identity attribution before implementing WhatsApp intake.
- [ ] Implement approved order lifecycle, fulfilment, customer collection, entitlement, payable/payout and reports without inventing unresolved financial rules.

Status: Android and migration source **CODE COMPLETE / NOT VERIFIED**; both migrations **NOT APPLIED**. No live database change in this batch.


## Reseller dashboard — 2026-12-29

- [x] Add independent Reseller operational dashboard domain/repository/controller/view.
- [x] Add Admin-guarded summary RPC for Reseller-only profile, catalogue, eligibility, submitted-order counts and policy flags.
- [x] Wire dashboard as default Reseller workspace screen.
- [ ] Apply dashboard RPC with the pending Reseller order migration after live-access/security approval.

Status: CODE COMPLETE / NOT VERIFIED; backend migration NOT APPLIED.


## Reseller customer collection event ledger — 2026-12-29

- [x] Add independent append-only customer collection event table with RLS and direct access revoked.
- [x] Add Admin-only RPC to record actual received amount, method, reference/note and actor.
- [x] Add collection history/total to Admin order queue projection.
- [x] Add confirmation-gated collection entry UI to Reseller order details.
- [ ] Apply pending migration after live-access/security approval.
- [ ] Define and implement any later collection reconciliation, refund, payable or payout policies only after owner-approved rules.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.

- [x] Add CSV sharing for the currently loaded Reseller order page and expose recorded collection history in order details.
- [x] Include configured delivery scope and the authenticated reseller's effective markup in the safe catalogue projection without exposing source base price or supplier cost.

## Own Business finance expense isolation — 2026-12-29

- [x] Move Own expense Android reads from shared `public.expenses` to dedicated Own Business RPC contract.
- [x] Move Own expense Android writes to validated Admin/Finance RPC contract.
- [x] Add `own_business.expenses` migration source with RLS enabled, direct client access revoked, cursor pagination and server-side permission/input checks.
- [ ] Apply migration after live-access/security approval.
- [ ] Reconcile existing shared `public.expenses` historical rows only after their sector ownership is proven; no bulk copy or deletion is authorized.

Status: Android and migration source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED. Existing shared records preserved.


## Own Business strict inventory and attributed orders — 2026-12-29

- [x] Add strict Own inventory snapshot projection using explicit `products.supplier_id='own'` ownership.
- [x] Add strict ownership guards to Own purchase and stock-adjustment RPCs.
- [x] Replace Own Finance collection direct table reads with a Finance-guarded all-Own-order projection; exclude mixed/unclassified baskets.
- [x] Implement read-only Own Orders list, detail, search, dynamic status filters and CSV export through product-ID attribution; no generic source-field inference.
- [ ] Apply pending migrations `20261229151000`, `20261229152000` and `20261229153000` after live-access/security approval.
- [ ] Implement approved Own mixed-basket split fulfilment, delivery, collection allocation, refund and adjustment rules only when backend contracts are defined.

Status: Android and migration source CODE COMPLETE / NOT VERIFIED for the listed read-only slice; migrations NOT APPLIED. Mixed/unclassified baskets excluded.


## Own Business customer contacts — 2026-12-29

- [x] Add an Order Manager-guarded customer-contact projection derived only from fully Own-owned orders.
- [x] Group known customer identity by Auth user ID, otherwise normalized phone, with order-specific fallback when no stable identity is available.
- [x] Add independent Own customer domain/repository/controller/view, debounced search, pagination, CSV and workspace navigation.
- [ ] Apply migration `20261229154000_own_business_customer_contact_projection.sql` after live-access/security approval.
- [ ] Add customer master/profile writes only after defining identity ownership and safe mutation contracts.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED. This is an order-derived read model, not a customer master.


## Own Business purchase history pagination — 2026-12-29

- [x] Add product-ownership-guarded paginated purchase history RPC.
- [x] Wire Own Purchases repository, controller and view to page through history and refresh after successful purchase recording.
- [ ] Apply migration `20261229155000_own_business_purchase_history_pagination.sql` after live-access/security approval.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.


## Own Business customer collection recording — 2026-12-29

- [x] Add Finance-guarded append-only actual receipt RPC with strict all-Own product ownership validation.
- [x] Add Android Finance collection entry dialog, validation, confirmation, authenticated actor recording and ledger refresh.
- [x] Prevent immediate resubmission after ambiguous write outcomes until the ledger is refreshed.
- [ ] Apply migration `20261229156000_own_business_customer_collection_recording.sql` after live-access/security approval.
- [ ] Add request-level idempotency before supporting automatic retries for ambiguous outcomes.

Status: Android and migration source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.


## Own Business inventory movement pagination — 2026-12-29

- [x] Add Product Manager-guarded paginated purchase/adjustment movement RPC filtered by explicit Own product ownership.
- [x] Wire Own Inventory repository/controller/view to load 50-row movement pages and export loaded history.
- [ ] Apply migration `20261229157000_own_business_inventory_movement_pagination.sql` after live-access/security approval.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.


## Own Business Dashboard order overview — 2026-12-29

- [x] Connect Own Dashboard to the dedicated all-Own order projection.
- [x] Show complete Own order count and stored order total without labeling it as Cash Received or Revenue.
- [ ] Apply the Own order projection migration `20261229153000_own_business_order_attribution_read_model.sql` after live-access/security approval.
- [ ] Add customer counts and sales analytics only after their ownership and financial definitions are approved.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.


## Own Dashboard aggregate query — 2026-12-29

- [x] Add a lightweight Product/Order Manager-guarded summary RPC over complete all-Own orders.
- [x] Switch Own Dashboard to the aggregate contract and preserve catalogue/inventory display when order summary is unavailable.
- [ ] Apply migration `20261229158000_own_business_order_dashboard_summary.sql` after live-access/security approval.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.


## Own Business checkout and canonical order store — 2026-12-29

- [x] Confirm User App and Website call `place_order_with_guest_token` and submit product IDs in cart item `id` fields.
- [x] Confirm final Supabase currently has no `place_order_with_guest_token` function and live product/order tables are empty.
- [x] Define canonical `own_business.orders` / `own_business.order_items` schema and Admin read-model source.
- [ ] Implement versioned authenticated/guest checkout intake with server-validated pricing and order-time ownership snapshots after checkout rules are approved.
- [ ] Integrate User App and Website with the approved Own order intake contract without copying secrets or trusting client financial totals.
- [ ] Define checkout delivery charge, tax/coupon, payment verification and mixed-basket split rules before implementation.

Status: canonical schema/read model CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED. Checkout intake remains BLOCKED on business rules and client/backend contract.


## Own Business canonical product/inventory/order storage — 2026-12-29

- [x] Add canonical Own product, purchase and stock-adjustment tables/RPCs in `own_business`, preserving legacy Own rows.
- [x] Add neutral storefront product projection for current User App/Website readers while Admin uses canonical Own tables.
- [ ] Create canonical `own_business.orders` and `order_items` plus order-time snapshots and update Admin read models after approved checkout rules and client intake integration.
- [ ] Apply canonical product/inventory migrations `20261229159000`–`20261229159200` after live-access/security approval.

Status: product/inventory source code and migrations CODE COMPLETE / NOT VERIFIED; migrations NOT APPLIED. Canonical Own order storage remains OPEN.


## Own Business canonical products and inventory — 2026-12-29

- [x] Create canonical `own_business.products` source with idempotent copy from legacy Own rows and direct access revoked.
- [x] Switch Own product CRUD RPCs to the canonical table; mirror writes to `public.products` only for neutral storefront compatibility.
- [x] Create canonical `own_business.inventory_purchases` and `own_business.inventory_adjustments`; switch all Own purchase/stock/inventory read RPCs.
- [x] Switch Own order/customer/collection attribution to canonical Own products.
- [ ] Apply migrations `20261229159000`–`20261229159200` after live-access/security approval.

Status: Android and migration source CODE COMPLETE / NOT VERIFIED; migrations NOT APPLIED. Legacy public tables are preserved.


## Own Business canonical orders and normalized items — 2026-12-29

- [x] Add isolated `own_business.orders` and `own_business.order_items` tables with strict all-Own legacy import.
- [x] Switch Admin order queue, dashboard summary, customer contacts and collection RPCs to canonical Own order storage.
- [ ] Apply migration `20261229159300_own_business_canonical_orders_and_read_models.sql` after live-access/security approval.
- [ ] Implement versioned User App/Website Own checkout intake after server-side delivery, price, tax/coupon, payment verification and mixed-basket rules are approved.
- [ ] Implement order lifecycle, fulfilment and delivery mutations only against approved transitions and allocation rules.

Status: canonical schema/read-model source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED. Checkout intake and lifecycle remain OPEN/BLOCKED.


## Own Business actual delivery expense ledger — 2026-12-29

- [x] Add canonical `own_business.delivery_expenses` table with direct access revoked and Finance-guarded read/record RPCs.
- [x] Add confirmation-gated Android entry, pagination and CSV export.
- [x] Keep actual delivery cost separate from customer delivery charge, collections and general expenses.
- [ ] Apply migration `20261229159400_own_business_delivery_expense_ledger.sql` after live-access/security approval.
- [ ] Add courier booking/tracking provider integration only after exact provider/API/workflow approval.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.


## Own Orders bounded pagination — 2026-12-29

- [x] Add a bounded 50-row page contract to the Own order repository while retaining compatibility for existing repository fakes.
- [x] Add controller load-more state, duplicate-ID suppression and retry-safe error handling.
- [x] Add Own Orders load-more UI and wire it through the Own workspace.
- [x] Remove unused `source` / `orderSource` constructor arguments that were not part of the Own order domain contract.

Status: CODE COMPLETE / NOT VERIFIED. Uses the existing stable `created_at DESC, id DESC` Own order projection and PostgREST range paging. Android build/tests remain paused by owner instruction. No migration or live Supabase change.


## Supplier code continuation — 2026-12-29

- [x] Supplier catalogue now loads 50 products per request and supports load-more; filtering can continue across additional loaded pages, including empty first-page search results.
- [x] Supplier order queue now loads 50 customer orders per request, uses deterministic created_at/id ordering, fetches fulfillment rows only for the current page order IDs, and supports load-more without duplicate order×supplier rows.
- [x] Existing supplier profile, read-only catalogue, guarded WhatsApp handoff, finance ledgers and operational overview remain sector-owned; no Own or Reseller repository/data path was added.
- [ ] Implement the confirmed Supplier markup percentage, per-product delivery charge and immutable order-time price/delivery snapshots through trusted backend catalogue/checkout contracts shared by User App and Website. Current schema/RPC integration is not present in Target; Android-only calculations are prohibited.
- [ ] Supplier API catalogue import/sync remains blocked on verified provider contracts and server-side secret storage.
- [ ] Supplier COD/settlement adjustments and fulfillment status writes remain blocked on absent contracts or unresolved policy.

Status: supplier read-only catalogue/order code slice is CODE COMPLETE / NOT VERIFIED. Supplier end-to-end pricing/integration is NOT COMPLETE. No build/tests, Supabase migration application or live data mutation performed.


## Supplier commercial terms implementation — 2026-12-29

- [x] Expose existing supplier `profit_percent` in Supplier profile editor; persist it with `pricing_mode='purchase_plus_percentage'` when explicitly entered.
- [x] Add prepared migration `20261229159500_supplier_product_commercial_terms.sql`: trusted database triggers maintain supplier customer-facing `products.price` from source purchase cost and configured percentage; per-product delivery charge column; guarded delivery-charge RPC.
- [x] Add per-product delivery charge editor and CSV field in Supplier catalogue.
- [ ] Apply the migration to the approved live Supabase project only under the existing database-change approval/gate; it has not been applied in this code session.
- [ ] Update the shared checkout/order-write path to preserve supplier purchase cost, markup percentage, customer price and product delivery charge as immutable order-time item snapshots and expose the separate delivery charge to User App and Website.
- [ ] Implement supplier API catalogue import/sync with server-side credentials and verified provider contracts.

Status: Admin-side configuration code is implemented but NOT VERIFIED; live schema and checkout integration remain incomplete. Supplier end-to-end pricing must not be called complete yet.

## SUP-002 / Supplier checkout commercial snapshots — 2026-12-29 continuation

- [x] Prepared trusted database snapshot trigger for Supplier purchase cost, configured markup percentage, customer price and product delivery charge at order insertion.
- [x] Preserved distinct aggregate supplier delivery charge and incorporated it into saved order totals.
- [x] Enforced configured purchase-plus-percentage pricing before accepting supplier items.
- [ ] Apply migration after live database authorization.
- [ ] Integrate User App and Website only after their Supabase configuration is cut over from legacy project `xayxwilczioscmldqxxj` to approved project `bxffcrmelmrtircrmipp`.
- [ ] Implement isolated `supplier_business` canonical schema/repository integration; current legacy public-table adapters are not yet a full independence acceptance.
- [ ] Supplier API sync/credential vault and fulfillment status writes remain blocked on provider contracts and approved transition policy.

Status: source migration CODE COMPLETE / NOT VERIFIED; end-to-end Supplier Business is NOT COMPLETE.

## SUP-003 / Supplier tracking metadata — 2026-12-29

- [x] Add guarded tracking-only RPC with order-time supplier attribution and length validation.
- [x] Add Android tracking metadata editor and authenticated repository adapter.
- [x] Preserve lifecycle status on update; do not infer supplier acceptance or delivery.
- [ ] Apply migration after live database authorization.
- [ ] Implement status transitions only after approved transition policy.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.

## SUP-002 / Supplier catalogue visibility controls — 2026-12-29

- [x] Add Admin activation/deactivation UI for Supplier products.
- [x] Add Product Manager-guarded RPC that rejects Own products and changes catalogue visibility only.
- [ ] Apply migration after live database authorization.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.


## SUP-002 / ResellHat API import execution checkpoint — 2026-12-29

- Target source: `supabase/functions/resellhat-sync/index.ts` (commit `a6a1b7af7106c77907efe00b2021db3d31c1498c`).
- Fixed scalar API-key RPC result validation (previous code referenced undefined `secret`) and deduplicated supplier external IDs before batched upsert.
- Deployed approved Supabase Edge Function `resellhat-sync` version 3; `verify_jwt=true` retained.
- Integration migrations `20261229160000`, `20261229160010`, `20261229160020` confirmed applied.
- Live project query: supplier profiles 0, supplier products 0, ResellHat products 0, stored API credentials 0. No products imported because the provider key is not configured.
- Admin Supplier Catalogue already contains masked API-key setup and Sync controls; user must configure the API key in-app before the import can run. Do not request or store the key in chat/GitHub.


## OWN-007 customer receipt idempotency — 2026-12-29

Added an actor-bound UUID idempotency contract for Own customer receipt recording. Android Finance domain, Supabase adapter, controller, view and workspace action wiring now retain the same request ID after an ambiguous response and expose a retry action; retry does not generate a second receipt when the same request and payload already committed. Conflicting payload reuse is rejected server-side. Test fake signature was updated, but no tests/build/lint/device checks were run. Migration source `20261229159900_own_business_customer_collection_idempotency.sql` is NOT APPLIED to live Supabase; six-argument RPC integration remains CODE COMPLETE / NOT VERIFIED / NOT LIVE. Client request retention is in-process only, not durable across app process restart.

- Added controller regression coverage for a receipt that commits but returns an ambiguous outcome: retry uses the identical request UUID and the fake ledger confirms only one receipt is created. Test is NOT RUN under the current owner pause.

### OWN-001 comprehensive monitoring dashboard expansion — 2026-12-30

- Expanded the Own dashboard across finance, sales/orders, product/stock, customer insights, charts and alerts.
- Controller composes Own-only product, inventory, order, purchase, finance and customer repositories and reads complete bounded pages until each ledger is exhausted.
- Added daily/monthly stored order-value trends, 7-day comparison, order-status distribution, top ordered item quantities, customer new/repeat metrics, operating-expense description ranking, and customer collection versus recorded-ledger-spend comparison.
- Explicitly unavailable: recognized Revenue, gross/net P&L, profit margin, receivables, cash balance/cash flow, regular-customer policy, product profit ranking, unsold-stock aging, expense category reporting, budget overspend, configured low-stock and overdue alerts. These require additional canonical backend fields/contracts or approved business policies.
- No database changes. Status: expanded source implemented / NOT VERIFIED / NOT ACCEPTED. Owner-directed build, tests and device checks remain paused.


## Product-wide capability and experience directive (2026-12-30)

Scope is the complete business operating platform, not only the currently implemented screens. Use `docs/COMPLETE_CAPABILITY_CATALOG.md` to expand the tracker into independently owned capabilities for platform administration, Own, Supplier, Reseller, cross-ecosystem integrations and universal operational requirements. Do not mark catalog entries complete without implementation and evidence.

Every screen/action must meet `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md`. Track visual/interaction acceptance separately from business-function acceptance; both are required. A visible control must work, navigate to a real destination, or show a clear disabled reason. No fake chart data, demo business records or placeholder actions.

The owner is non-technical; the agent owns the next-task selection, code changes, docs and technical verification. Unresolved business-policy items remain BLOCKED individually while unrelated work continues.

## Production readiness acceptance gates (2026-12-30)

Every capability tracked here must map to the acceptance contract in docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md. Track canonical owner, dependencies, backend contract, permissions/RLS, UI states, audit/idempotency, tests, regression evidence and live verification separately. Do not mark a screen-only implementation ACCEPTED. Add explicit release-level gates for three-sector isolation, critical end-to-end workflows, financial invariants, security, migration parity, runtime/device verification, monitoring and recovery.

## 5. Owner-approved full-scope coverage and design authority (2026-12-30)

The complete capability inventory and mandatory workspace lifecycle map are defined in `docs/COMPLETE_CAPABILITY_CATALOG.md`. The exact UI/UX and canonical visual tokens are defined in `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md`. The acceptance and verification contract is `docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md`.

The following parent capability IDs are reserved to ensure every catalog area is tracked. Each meaningful sub-capability must receive a child ID in this section or a detailed tracker subsection before implementation/acceptance. Parent IDs are not proof of implementation.

| Parent ID | Canonical owner | Coverage | Initial tracking state |
|---|---|---|---|
| CORE-PLAT-001 | Core | Authentication, sessions, account recovery, biometric gate | NOT CLASSIFIED |
| CORE-PLAT-002 | Core | Staff, identity, roles, permission matrix and onboarding/offboarding | PARTIAL; see CORE-003 |
| CORE-PLAT-003 | Core | Workspace routing, scoped navigation and deep links | PARTIAL; see CORE-002 |
| CORE-PLAT-004 | Core | Global and sector-local search | NOT CLASSIFIED |
| CORE-PLAT-005 | Core | Notifications, alert rules, delivery preferences and history | PARTIAL; see CORE-004 |
| CORE-PLAT-006 | Core | Audit/activity explorer and privileged-action history | PARTIAL; see CORE-004 |
| CORE-PLAT-007 | Core | Settings, language, timezone, appearance and accessibility preferences | NOT CLASSIFIED |
| CORE-PLAT-008 | Core | Secure media/file storage and upload lifecycle | PARTIAL; source evidence required |
| CORE-PLAT-009 | Core | Import/export center, formats, jobs and access control | NOT CLASSIFIED |
| CORE-PLAT-010 | Core | Integration/system health, retry queue and diagnostics | NOT CLASSIFIED |
| CORE-PLAT-011 | Core | Help, support diagnostics, version and maintenance states | NOT CLASSIFIED |
| CORE-PLAT-012 | Core | Backup, restore, retention and disaster recovery | NOT CLASSIFIED |
| OWN-CAT-001 | Own | Product, category, variant, SKU, barcode and media | PARTIAL; see OWN-002 |
| OWN-INV-001 | Own | Stock movements, valuation, stocktake, alerts and traceability | PARTIAL; see OWN-003 |
| OWN-PROC-001 | Own | Vendors, purchase orders, receiving, invoices and returns | PARTIAL; see OWN-004 |
| OWN-ORD-001 | Own | Order ownership, intake, lifecycle, assignment and exceptions | PARTIAL; see OWN-005 |
| OWN-CUS-001 | Own | Customer identity, contact, address, consent and history | PARTIAL; directory read-only |
| OWN-FUL-001 | Own | Picking, packing, dispatch, courier, tracking and proof | NOT COMPLETE |
| OWN-COL-001 | Own | Customer receipts, payment evidence and reconciliation | PARTIAL |
| OWN-FIN-001 | Own | Expense, refund, adjustment, receivable, revenue and reporting | PARTIAL; policy/contract gated |
| OWN-RPT-001 | Own | Sales, product, stock, purchase, delivery and finance reports | PARTIAL |
| SUP-NET-001 | Supplier | Supplier profiles, agreements, contacts, service areas and documents | PARTIAL |
| SUP-API-001 | Supplier | API connection, secret vault, scopes, health and credential rotation | PARTIAL |
| SUP-SYNC-001 | Supplier | Catalogue sync, pagination, retry, mapping and provenance | PARTIAL |
| SUP-PRICE-001 | Supplier | Uplift policy, effective versions and price snapshots | PARTIAL |
| SUP-DEL-001 | Supplier | Product-level delivery charge and expense tracking | PARTIAL |
| SUP-ORD-001 | Supplier | Order intake, ownership, isolated queue and snapshots | PARTIAL |
| SUP-HAND-001 | Supplier | WhatsApp/app handoff, acceptance, dispatch, delivery evidence and exceptions | PARTIAL |
| SUP-FIN-001 | Supplier | Earned profit, receivable, remittance, allocation and reconciliation | PARTIAL; agreement-dependent cases blocked |
| SUP-RPT-001 | Supplier | Statements, aging, disputes and operational/financial reports | NOT COMPLETE |
| RES-PART-001 | Reseller | Application, identity binding, approval, activation and suspension | PARTIAL |
| RES-CAT-001 | Reseller | Own/Supplier source catalogue, eligibility and publication | PARTIAL |
| RES-PRICE-001 | Reseller | Base price, min/max/scope margin policy and snapshots | PARTIAL |
| RES-DEL-001 | Reseller | Delivery amount/rules and immutable order snapshots | PARTIAL |
| RES-PAYOUT-001 | Reseller | Payout eligibility policy and server-side enforcement | PARTIAL |
| RES-ORD-001 | Reseller | App/website/approved WhatsApp intake, identity and isolated queue | PARTIAL |
| RES-FUL-001 | Reseller | MM BAZAAR fulfilment, delivery and evidence | NOT COMPLETE |
| RES-COL-001 | Reseller | Customer collection and reconciliation | PARTIAL |
| RES-FIN-001 | Reseller | Reseller payable, payout, partial settlement and adjustment | PARTIAL; policy-dependent cases blocked |
| RES-RPT-001 | Reseller | Statements, payout history, aging and reports | NOT COMPLETE |
| INT-CHAN-001 | Integration | User App/Website Own and Supplier order routing | NOT COMPLETE |
| INT-RES-001 | Integration | Reseller App/Website catalogue, pricing and order contracts | PARTIAL |
| INT-WA-001 | Integration | WhatsApp identity, order confirmation and handoff contracts | BLOCKED where identity policy is unresolved |
| INT-EVT-001 | Integration | Versioned events, idempotency, retries and exception handling | NOT CLASSIFIED |
| INT-GLOBAL-001 | Integration | Authorized consolidated reporting with sector breakdown | PARTIAL; navigation/read-only constraints apply |
| UX-SYS-001 | Core | Canonical design tokens and theme implementation | PARTIAL CODE COMPLETE / NOT VERIFIED |
| UX-COMP-001 | Core | Shared neutral components, component states and interaction patterns | NOT CLASSIFIED |
| UX-RESP-001 | Core | Phone/tablet responsiveness, Bengali text fit and accessibility | NOT CLASSIFIED |
| UX-PERF-001 | Core | Startup, scrolling, rendering, network and battery performance | NOT CLASSIFIED |

Before a child capability is marked VERIFIED or ACCEPTED, record its exact source paths, dependency, permission, backend contract, acceptance tests, evidence and unresolved policy blockers. Status labels above are initial scope-mapping placeholders and must be reconciled against current code/backend evidence before they are treated as current implementation facts.


## UX-SYS-001 — Initial Android design token foundation (2026-12-30)

- Added `app/src/main/java/com/mmbazaar/admin/core/design/AdminDesignTokens.kt` with canonical dark/light surface and text palettes, brand gold, independent Own/Supplier/Reseller identity accents, semantic status colors, chart series, spacing/radius/touch-target and motion-duration tokens.
- Migrated the Own Business dashboard palette and Own workspace shell canvas/surface/text colors to the shared neutral token source. No business logic, data access, permissions or backend behavior changed.
- Remaining: migrate every screen and component to semantic tokens, establish reusable component/state primitives, validate contrast and Bengali/large-value layouts, add reduced-motion/accessibility handling and tests. This capability is not complete or verified.
- Verification: GitHub Actions Android debug build triggered by the source commits; run status pending at checkpoint creation. No production APK was published.

### UX-SYS-001 — Feature screen palette adoption (2026-12-30)

Migrated existing neutral surface/text/border and semantic success/error colors to `AdminDesignTokens` in the following feature views: Own Customers, Finance, Inventory, Orders, Products, Purchases; Reseller Catalogue, Dashboard, Eligibility, Orders, Policy and Profiles; Supplier Management. This is palette centralization only. Typography, spacing, shape, component state, contrast, responsive behavior and reduced-motion acceptance are still open. No screen is accepted by this change.


## RES-COL-001 — Collection verification and reconciliation implementation (2026-12-30)

**State: CODE IMPLEMENTED / CI AND LIVE DATABASE NOT VERIFIED.**

- Canonical owner: Reseller Business. Backend owner: `reseller_business.customer_collection_events` and `reseller_business.customer_collection_reviews`.
- Migration: `supabase/migrations/20261230170000_reseller_collection_verification_and_idempotency.sql`.
- New events default to `pending_verification` in the read model. They are not included as reconciled money until an Admin records a final review decision.
- Idempotency: `client_request_id` unique per collection event; exact payload replay returns the same event, changed-payload reuse is rejected. Android retains the same request UUID across an ambiguous failed response for that order.
- Review: Admin-only RPC `admin_review_reseller_customer_collection`; one terminal decision (`reconciled` or `rejected`) per collection event; evidence note required; reviewer UUID and timestamp are persisted in an append-only review ledger. RLS is enabled and direct client table privileges are revoked.
- Admin order read RPC exposes verification status and review audit metadata. Android order details show status; Admin can select pending collection, enter evidence note, and reconcile or reject. Recorded collection total and reconciled-only total are distinct; pending/rejected entries are excluded from the reconciled total.
- No payment-provider verification is claimed. Admin evidence inspection remains a human control. No collection amount is automatically treated as MM BAZAAR revenue or reseller payable.
- Source files: migration above; `SupabaseResellerOrderRepository.kt`, `ResellerOrder.kt`, `ResellerOrderController.kt`, `ResellerOrdersView.kt`, `ResellerBusinessActivity.kt`.
- Acceptance still requires unit/contract tests, CI pass, SQL migration execution in a safe test DB, RLS/RPC verification, and end-to-end runtime test. No live migration has been applied.


## SUP-006 — bounded Supplier overview loading continuation (2026-12-30)

- Replaced the Supplier landing overview's unbounded catalogue/order fetch helpers with 50-row page iteration.
- Product summary counts are accumulated page-by-page without retaining the full catalogue in memory.
- Supplier-order summary counts use the page-scoped fulfillment projection and enforce forward cursor progress; order queries remain gated by `MANAGE_ORDERS`.
- Report export retains its separate bounded paging implementation. No business calculations, customer PII, backend schema, or financial/status policy changed.
- Source: `app/src/main/java/com/mmbazaar/admin/SupplierManagementActivity.kt`.
- Status: CODE COMPLETE / NOT VERIFIED. No local test/build or CI run was initiated for this continuation.
