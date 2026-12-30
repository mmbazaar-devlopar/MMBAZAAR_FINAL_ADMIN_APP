# MM BAZAAR FINAL ADMIN APP — TASKS

## Binding architecture task
Implement Own Business, Supplier Business and Reseller Business as three fully independent systems inside one Android app.

## Required tasks
- [ ] Preserve and complete Own Business under its own code root, database namespace, functions, repositories, permissions and ledgers.
- [ ] Preserve and complete Supplier Business under its own code root, database namespace, functions, repositories, permissions and ledgers.
- [ ] Implement Reseller Business as an independent code/data/function system.
- [ ] Remove business-level cross-imports, cross-repository calls and shared business calculations.
- [ ] Establish separate own_business, supplier_business and reseller_business namespaces in approved Supabase project bxffcrmelmrtircrmipp, after safe schema inspection.
- [ ] Establish separate RLS/grants and model-owned RPCs/functions/triggers.
- [ ] Implement only explicit versioned integration contracts between models and connected apps.
- [ ] Record code/data/function/permission/failure isolation evidence in docs/INDEPENDENCE_AUDIT.md.
- [ ] Preserve existing production data; destructive changes require explicit owner approval.

## Execution order
Resume the active module recorded in PROJECT_STATUS.md and docs/AGENT_HANDOFF.md. Batch related implementation. Do not repeat completed work. Keep status truthful and update relevant docs at meaningful milestones.

## Authority
Latest explicit owner decision → docs/BUSINESS_RULES.md → MASTER_INSTRUCTION.md → PROJECT_GUIDE.md → docs/MASTER_ARCHITECTURE.md → other project records.


## Active Reseller continuation
- [x] Admin Reseller policy, catalogue, profile, eligibility and policy reconciliation source.
- [x] Reseller account-binding and safe catalogue-projection migration source plus Admin profile binding UI.
- [x] Reseller order intake and isolated Admin queue migration source plus Android queue UI.
- [x] Apply Reseller identity binding and isolated order intake/Admin queue migrations to the approved Supabase project.
- [x] Integrate Reseller Website Supabase Auth, pending application, reseller-scoped catalogue, wishlist, order submission and order history.
- [ ] Migrate legacy API key/Webhook API Hub into `reseller_business`; it is disabled in the website until this is complete.
- [ ] Add `FIREBASE_SERVICE_ACCOUNT` Actions secret to the Reseller Website repository, then let the guarded workflow provision/deploy the dedicated `mm-bazaar-reseller` site.
- [ ] Resolve WhatsApp sender identity verification before WhatsApp order intake.
- [ ] Complete Reseller order lifecycle, fulfilment, customer collection reconciliation, reseller payable/payout and reporting; keep unresolved refund/deduction/partial settlement cases blocked.

## Active Own Business continuation
- [x] Replace Own Finance expense repository's shared `public.expenses` access with dedicated `own_business.expenses` RPC contract.
- [x] Add Own-only inventory snapshot and strict product ownership guards for purchase/stock-adjustment writes.
- [x] Filter Own customer collection reads through verified product ownership; exclude mixed/unclassified baskets.
- [x] Implement read-only Own Orders queue, search, status filter, detail and CSV over a dedicated product-ID ownership RPC.
- [ ] Apply pending Own Business migrations `20261229150000` through `20261229159400` after the required live-access/security approval.
- [ ] Build independent mixed-basket line fulfilment and allocation only after approved status, delivery, charge and payment rules are established.
- [ ] Complete Own delivery/courier, customer, sales and financial capabilities against confirmed business rules and backend contracts.
- [ ] Integrate order attribution at User App/Website order creation so the dedicated read projection can include actual live Own orders without legacy inference.
- [x] Add an Own-only customer contact directory projection and independent read-only Android screen with search, pagination and CSV export.
- [ ] Apply migration `20261229154000_own_business_customer_contact_projection.sql` after the required live-access/security approval.
- [ ] Implement customer identity/profile writes only with a dedicated Own customer master and approved identity rules; current directory is read-only order-derived data.
- [x] Replace fixed 100-row Own purchase history with a strict Own-only paginated RPC and load-more UI.
- [ ] Apply migration `20261229155000_own_business_purchase_history_pagination.sql` after live-access/security approval.
- [x] Add an append-only, Finance-guarded Own customer collection recording RPC and confirmation-gated Finance UI for actual receipts on complete all-Own orders.
- [ ] Apply migration `20261229156000_own_business_customer_collection_recording.sql` after live-access/security approval.
- [x] Add request-level idempotency to Own customer receipt recording; same request ID and payload returns the original receipt, while mismatched reuse is rejected.
- [ ] Apply migration `20261229159900_own_business_customer_collection_idempotency.sql` after the required live-access/security approval; Android six-argument RPC remains inactive until migration is applied.
- [x] Add strict Own-only paginated inventory movement history and load-more UI.
- [ ] Apply migration `20261229157000_own_business_inventory_movement_pagination.sql` after live-access/security approval.
- [x] Replace Own Dashboard full order loading with a lightweight all-Own order count/total summary RPC.
- [ ] Apply migration `20261229158000_own_business_order_dashboard_summary.sql` after live-access/security approval.

## Active Own Business completion

### Completed in source (NOT VERIFIED)
- [x] Dedicated Own Business expense ledger contract and Finance RPC source.
- [x] Canonical `own_business.products` with guarded CRUD and neutral storefront mirror source.
- [x] Canonical `own_business.inventory_purchases` and `inventory_adjustments`, strict purchase/stock RPCs, inventory snapshot, paginated purchase and movement history.
- [x] Canonical `own_business.orders` and `order_items` schema source; idempotent import of complete all-Own legacy orders only.
- [x] Own order queue, dashboard summary, customer contact directory and collection ledger read models switched to canonical Own tables.
- [x] Actual customer collection recording and actual delivery expense recording, separately guarded and append-only.
- [x] Own Products, Inventory, Purchases, Orders, Customers and Finance screens wired in the Own workspace.
- [x] Own Business Dashboard UI expanded with Own-only product/inventory KPIs, stock valuation, product-status chart and guarded Own order summary presentation.

### Pending approval / integration
- [ ] Apply Own migrations `20261229150000` through `20261229159400` to the approved Supabase project after the required live-access/security approval. None of these migrations has been applied in this work.
- [ ] Implement versioned User App/Website Own checkout intake. The final Supabase project currently lacks `place_order_with_guest_token`; do not invent delivery, pricing, tax/coupon, payment-verification or mixed-basket rules.
- [ ] Implement approved Own order lifecycle/status transitions and fulfilment.
- [ ] Implement refund/return/cancellation accounting only after the financial rules are confirmed.
- [ ] Integrate courier booking/tracking only after provider selection, credentials and workflow are approved.
- [ ] Complete final canonical data/permission isolation review and authorized build/test verification.

### Current blockers
- No live Supabase migrations applied; Android source depends on the pending RPCs and remains NOT VERIFIED.
- User App/Website checkout intake is absent from the final Supabase project.
- Mixed baskets and delivery/payment allocation remain excluded until an approved sector-split contract exists.
- No routine tests, builds, lint, device checks or APK generation under current owner instruction.


## Supplier Business completion — current code checkpoint (2026-12-29)

### Completed in source (NOT VERIFIED)
- [x] Supplier profile CRUD and isolated Supplier Business routing.
- [x] Supplier profile markup percentage configuration using existing `suppliers.profit_percent` and `pricing_mode='purchase_plus_percentage'` fields.
- [x] Supplier catalogue filters/search/sort, secure HTTPS image preview, CSV and bounded 50-product load-more.
- [x] Per-product Supplier delivery-charge editor and guarded RPC source in migration `20261229159500_supplier_product_commercial_terms.sql`.
- [x] Supplier order queue with order-time supplier attribution, bounded 50-order pages, page-scoped fulfillment reads, filters/details/CSV and guarded WhatsApp handoff.
- [x] Supplier earned-profit confirmation, receivable, actual remittance and partial allocation workflows; supplier-collected COD excluded from MM BAZAAR cash/revenue.
- [x] Supplier non-financial operational dashboard.

### Pending integration / approval
- [ ] Apply migration `20261229159500_supplier_product_commercial_terms.sql` to the approved live Supabase project after the required live-access/security approval. It has not been applied in this work.
- [ ] Integrate supplier product catalogue API import/sync through verified per-provider contracts and a server-side credential vault; never expose API secrets to Android.
- [ ] Update the shared User App/Website checkout and order-write contract to snapshot supplier purchase cost, markup percentage, customer price and per-product delivery charge immutably at order time.
- [ ] Expose the separate per-product delivery charge to User App and Website and include it in the approved checkout totals without merging it into purchase cost or markup.
- [ ] Add approved Supplier fulfilment status/tracking writes only after the transition policy and guarded RPC contract are finalized.
- [ ] Supplier COD settlement/adjustments remain blocked until schema, delivery payer/advance policy and reconciliation rules are explicitly approved.
- [ ] Complete authorized build/test/security verification; tests/builds remain paused under the current owner instruction.

## Supplier Business commercial checkout snapshot — 2026-12-29

- [x] Add trusted order-insert snapshot migration for supplier purchase cost, configured percentage, customer-facing product price and per-product delivery charge.
- [x] Preserve the aggregate supplier delivery amount as a distinct order field and include it in payable/order totals without merging it into the general delivery configuration.
- [x] Fail closed when supplier purchase-cost or percentage-pricing configuration is missing.
- [ ] Apply migration only after approved live-database access/change authorization.
- [ ] Point User App and Website at the approved Supabase project and integrate their checkout/catalogue against the approved target contract. Both currently reference the legacy project; do not write to it.
- [ ] Complete supplier API sync only after provider API contracts and server-side credential storage are confirmed.
- [ ] Complete fulfillment transitions only after explicit lifecycle policy is approved.

Status: migration source CODE COMPLETE / NOT VERIFIED; checkout integration and live schema remain NOT COMPLETE.

## Supplier tracking metadata — 2026-12-29

- [x] Add Admin-guarded tracking-only RPC that preserves Supplier status.
- [x] Add authenticated Android repository method and Supplier Orders tracking editor for supplier order ID, courier, tracking ID and internal note.
- [ ] Apply migration after live database authorization.
- [ ] Add lifecycle status changes only after owner-approved transition rules are documented.

Status: source CODE COMPLETE / NOT VERIFIED; migration NOT APPLIED.
- [x] Show order-time Supplier per-product delivery charges and aggregate Supplier delivery amount in Supplier order details.
- [x] Add Supplier-only catalogue activation/deactivation control through a Product Manager-guarded RPC.


## ResellHat supplier integration
- [x] Port the supplier API integration pattern into the approved Supabase project using an authenticated Edge Function.
- [x] Add server-only ResellHat credential storage and service-role-only secret RPCs.
- [x] Add Admin UI controls to configure the key and sync supplier products.
- [x] Keep newly imported products inactive and let Admin selectively activate them from Supplier Catalogue.
- [ ] Configure the valid ResellHat API key through the Admin UI, then run a live sync and confirm the imported product list.
- [ ] Complete APK build verification for the ResellHat UI changes.

## Reseller Website integration — 2026-12-29
- [x] Apply authenticated account binding, catalogue projection and isolated order-intake migrations.
- [x] Add website self-service application/profile/order-history/wishlist RPCs and privacy-safe client projection.
- [x] Wire website Supabase Auth and reseller-scoped catalogue/order/wishlist operations.
- [x] Remove hard-coded delivery zones and separate reseller-borne delivery cost from customer payable.
- [x] Add dedicated Firebase Hosting configuration and guarded manual deployment workflow.
- [x] CI passed TypeScript and production build before the final privacy/margin UI adjustments; rerun CI on latest commit.
- [ ] Complete API Hub/API key/Webhook migration; old API Hub is disabled until this is safe.
- [ ] Deploy to Firebase dedicated site; deployment has not been executed.
- [ ] Implement order fulfilment lifecycle, collections, reseller payable/payout and reporting.

- [ ] After real Own/Supplier products exist, run Reseller source sync in Admin, configure markup/delivery, and publish/enable intended catalogue items. No placeholder products should be seeded.
- [ ] Populate/migrate real Own Business and Supplier Business products into the approved source catalogue before expecting Reseller source sync to import items. Current `public.products` count is 0; do not seed fake products.
- [ ] In Admin Reseller Policy, configure pricing scope/range/default markup and delivery scope/amount; configure payout eligibility before enabling payout. Current policy settings are intentionally unconfigured.
## Brand identity follow-up
- [x] Add official MM BAZAAR logo asset from the existing User App vector resource.
- [x] Apply logo header across Login, Dashboard, Own Business, Supplier, Reseller, and Admin tools screens.
- [x] Configure Android launcher icon so the system launch screen can display the brand mark.
- [ ] Verify APK build and on-device rendering when build verification is authorized.



## Main Admin Dashboard UI
- [x] Add branded control-center header and welcome hero to the post-login landing screen.
- [x] Add a three-model structural donut chart without presenting model proportions as sales or revenue.
- [x] Add an access overview chart derived from the current Admin permission checks.
- [x] Add fixed bottom navigation for Overview, Businesses, permission-gated Admin and Sign out.
- [ ] Verify build and on-device layout when build verification is authorized.

## Login and brand correction
- [x] Replace the incorrect teal shopping-bag mark with the original golden MM BAZAAR logo from the Main Website brand asset.
- [x] Apply the golden logo to shared Admin headers and Android launcher/round icon.
- [x] Remove redundant login hero copy and the page ScrollView; make the login form compact.
- [ ] Verify the updated login screen on a small Android device and confirm the form remains visible with the keyboard open.
- [ ] Build and verify a new APK when build verification is authorized.

## Dashboard navigation polish
- [x] Replace flat bottom bar with curved dock and raised central Businesses floating button.
- [x] Preserve Overview/Admin/Sign out actions and permission-gated Admin visibility.
- [ ] Verify curve, FAB spacing, touch targets and bottom system-inset behavior on Android devices.
- [ ] Build a fresh APK after source changes.

## Login header alignment
- [x] Move the login screen logo and brand text right without changing other screen headers.
- [ ] Confirm final alignment on the target phone after APK build.

## Login security UX
- [x] Keep password masked by default and add an eye toggle to reveal/hide it.
- [x] Clear password and restore masked state after sign-in attempt.
- [x] Add AndroidX strong-biometric prompt to unlock a persisted Admin session; keep password sign-in as fallback.
- [x] Enable biometric action only when a strong biometric is enrolled and available.
- [ ] Build and verify on Android hardware with enrolled fingerprint and without biometric enrollment.
- [ ] Confirm session persistence/expiry behavior and verify that biometric unlock never bypasses server-side Admin permission checks.


## Login visual refresh — Soft Circles
- [x] Apply the selected light ivory background with soft circular shapes, subtle gold rings and dotted print accents.
- [x] Restyle login card, input fields, sign-in button and biometric action to match the champagne-gold palette.
- [ ] Build and verify the login layout on target Android devices, including keyboard and small-screen behavior.


## Home dashboard and navigation refresh (2026-12-29)
- [x] Redesign authenticated Home to match the owner-approved visual layout: welcome message, four neutral summary cards, structural overview chart and no operational business modules on the Home screen.
- [x] Replace the prior four-slot curved dock with five bottom destinations: Home, Own, Supplier, Reseller and Admin.
- [x] Route each sector destination to its existing sector-owned entry activity and keep Admin destinations permission-gated.
- [ ] Verify layout and navigation after the owner authorizes build/device checks.

## Completed UI task — dashboard settings shortcut (2026-12-29)

- [x] Add a compact settings gear to the authenticated Home header, before the SECURE badge.
- [x] Connect it to existing permission-gated Admin destinations and sign-out; no placeholder action was added.
- [ ] Build/runtime verification remains pending under owner instruction.


### Header action rail — 2026-12-29
- [x] Move Profile, Settings and Notifications into a vertically stacked top-right header rail.
- [x] Keep branding in the wider left header column.
- [x] Wire Profile to current session identity/sign-out, Settings to existing menu, Notifications to permission-gated Activity & Alerts.
- [ ] Build/runtime verification (paused by owner instruction).


### Compact bottom navigation — 2026-12-29
- [x] Reduce dock height and horizontal footprint; tighten icon, divider and internal spacing.
- [x] Preserve Home, Own, Supplier, Reseller and Admin actions.
- [ ] Build/runtime verification remains paused.


### Bottom navigation visual refinement — 2026-12-29
- [x] Make the bottom navigation slimmer and more compact.
- [x] Replace placeholder text glyphs with consistent premium-style outline icons.
- [x] Preserve existing navigation actions and permission checks.
- [ ] Build/runtime verification (paused by owner instruction).


## Mandatory architecture rule — complete feature-level independence (2026-12-29)
- [x] Add owner directive to master instructions and engineering guide: every meaningful feature/sub-feature must be independently owned and maintainable.
- [x] Define feature-owned UI/state/lifecycle/validation/domain/controller/data contract/configuration/permissions and user-visible states.
- [x] Prohibit hidden, circular, unjustified dependencies and private cross-feature state/repository/data access.
- [x] Require change isolation, failure containment and evidence-based acceptance; separate files/folders alone are not proof.
- [ ] Apply the independence audit to every feature and sub-feature; record PASS/FAIL/NOT VERIFIED with dependency, data, permission and failure-isolation evidence.
- [ ] Refactor discovered hidden coupling without breaking approved workflows or existing data.


## Whole-app independence remediation — 2026-12-29 (priority zero)
- [x] Inspect current GitHub main tree and identify existing feature roots and source integration adapter.
- [x] Inspect approved live Supabase project bxffcrmelmrtircrmipp schema inventory, migration history, RLS presence, policies and foreign-key relationships (read-only).
- [x] Record confirmed database and app-level independence blockers in docs/INDEPENDENCE_AUDIT.md.
- [ ] Inventory every app feature/sub-feature and build a source/import/call graph, including screen composition, controllers, repositories, RPCs, tables, views, triggers, storage and permissions.
- [ ] Refactor cross-feature concrete dependencies to stable, narrow, neutral contracts (begin with Global Overview); add architecture tests to prevent regression.
- [ ] Design additive own_business and supplier_business schema migrations with isolated functions, RLS, grants and audit ownership; retain existing data and legacy compatibility.
- [ ] Backfill and reconcile all Own/Supplier business records; verify row counts, checksums, financial totals and FK integrity before changing writers/readers.
- [ ] Migrate feature repositories/RPCs and approved integration adapters to the new owners; verify sector-specific permissions and failure containment.
- [ ] Run dependency, contract, RLS, permission, failure-isolation and regression tests; record evidence per feature.
- [ ] Obtain explicit owner approval before destructive legacy-table cleanup or irreversible production cutover. No legacy data/table deletion is authorized by this audit.
- [ ] Whole-app independence acceptance: every feature PASS with evidence; no FAIL/NOT VERIFIED items remain before unrelated development resumes.


## Independence remediation progress — 2026-12-29
- [x] Remove Global Overview's direct concrete Own/Supplier repository dependencies; make the Admin overview navigation-only.
- [ ] Continue feature/import/call graph remediation beyond the overview; audit remaining cross-feature dependencies such as activity reporting and integration adapters.
- [ ] Build and safely migrate isolated Own and Supplier database namespaces, preserving all existing production records.
- [ ] Verify RLS, grants, RPC ownership, permissions and failure isolation for all three business models.
- [ ] Build/tests remain paused under owner instruction; current code change is NOT VERIFIED.


- [x] Remove Activity's direct Own/Supplier repository dependencies for stock alerts using a neutral versioned integration contract.
- [ ] Continue remaining cross-feature dependency/call-graph remediation and complete Own/Supplier schema isolation, RLS/RPC, data reconciliation and failure-isolation evidence.


- [x] Fix malformed dollar-quote delimiter in pending Own canonical inventory-ledger migration source.
- [ ] Review and safely sequence all remaining Own/Supplier source migrations against live schema before any production application.

## Own Business dashboard analytics expansion — 2026-12-30
- [x] Expand Own dashboard monitoring sections across finance, sales/orders, products/stock, customers, charts and operational alerts.
- [x] Aggregate complete paginated Own orders, purchases, expenses, customer collections, delivery expenses and customer contacts for dashboard summaries.
- [x] Add daily/monthly order-value trends, 7-day comparison, order-status chart, top ordered items, customer cohort summary, expense-description breakdown and collection-versus-recorded-spend chart.
- [x] Clearly mark Revenue, gross/net profit, margin, receivables and cash balance/flow unavailable rather than infer them from stored order totals or incomplete ledger semantics.
- [ ] Add backend-supported, reconciled Own financial reporting projection with order-time revenue/cost snapshots, receipt allocation, expense payment state, opening cash balance and receivables before enabling P&L/cashflow metrics.
- [ ] Add explicit Own expense categories, low-stock thresholds, stock aging, delivery due dates and budget/credit policies before enabling category, aging, low-stock, overspending and overdue alerts.
- [ ] Run dashboard compile, tests and device verification when the owner lifts the current verification pause.


## Final product scope expansion — 2026-12-30

- [ ] Expand FEATURE_TRACKER.md against `docs/COMPLETE_CAPABILITY_CATALOG.md`; assign a unique capability ID, canonical sector/owner, dependency, acceptance criteria and evidence status to every meaningful capability.
- [ ] Establish/finish the shared neutral design token and component system under `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md`; apply it consistently to all existing and new screens.
- [ ] Ensure every visible UI action has a real authorized operation or destination, or a clear disabled reason; remove/resolve no-op and placeholder actions.
- [ ] Implement all unblocked small and large capabilities across Own, Supplier, Reseller and neutral platform administration in dependency order.
- [ ] Add operational exception queues, retry/idempotency, audit visibility, import/export, notifications, health monitoring and recovery capabilities where required.
- [ ] Complete responsive/accessibility/performance and screen-level visual acceptance across supported device sizes.
- [ ] Verify all critical business, security, integration, financial and regression paths before production-ready release; do not infer success from source-only status.

## Production readiness workstream (2026-12-30)

- [ ] Map every capability in docs/COMPLETE_CAPABILITY_CATALOG.md to a unique tracker ID, owner, dependencies, permission, backend contract and acceptance evidence.
- [ ] Complete active modules as end-to-end vertical slices, including real data behavior, server-side authorization, lifecycle/error states, audit and idempotency where applicable.
- [ ] Run and record relevant unit, integration, RLS/permission, regression, lint/static-analysis, compile and build checks; do not leave the previous blanket local-verification pause in force.
- [ ] Verify three-sector code/data/function/permission/failure isolation and preserve financial separation.
- [ ] Establish evidence-backed monitoring, backup/recovery, rollback and operational support readiness.
- [ ] Do not declare production-ready or publish a release until every critical acceptance gate passes and required owner release approval is obtained.

## Production readiness workstream (2026-12-30)

- [ ] Map every capability in docs/COMPLETE_CAPABILITY_CATALOG.md to a unique tracker ID, owner, dependencies, permission, backend contract and acceptance evidence.
- [ ] Complete active modules as end-to-end vertical slices, including real data behavior, server-side authorization, lifecycle/error states, audit and idempotency where applicable.
- [ ] Run and record relevant unit, integration, RLS/permission, regression, lint/static-analysis, compile and build checks.
- [ ] Verify three-sector code/data/function/permission/failure isolation and preserve financial separation.
- [ ] Establish evidence-backed monitoring, backup/recovery, rollback and operational support readiness.
- [ ] Do not declare production-ready or publish a release until every critical acceptance gate passes and required owner release approval is obtained.

## Owner's complete-scope and visual-system directive (2026-12-30)

- [x] Read and reconcile the owner-supplied three-business-model roadmap against the existing capability catalog.
- [x] Expand the catalog with complete workspace navigation, three end-to-end business lifecycles, channel contracts and capability acceptance rules.
- [x] Define the canonical dark/light palette, workspace signatures, semantic colors, typography, spacing, shape, motion and screen composition tokens in the product experience standard.
- [x] Link the complete scope and design standards from README and the project handoff.
- [ ] Expand FEATURE_TRACKER.md so every meaningful catalog capability has a stable capability ID, one canonical owner, dependency, permission, backend contract and acceptance evidence.
- [ ] Implement the canonical design tokens in the existing Android theme foundation, then migrate screens in coherent batches without changing business behavior.
- [ ] Continue the earliest incomplete, unblocked business module from verified repository evidence; do not reopen policy-blocked financial calculations.
- [ ] Run routine local verification as required by the production-readiness standard; production release and destructive production changes remain approval-gated.




### UX-SYS-001 implementation checkpoint — 2026-12-30
- Partial token foundation is implemented in `app/src/main/java/com/mmbazaar/admin/core/design/AdminDesignTokens.kt` and consumed by the core shell, sector chooser, Own dashboard/workspace, global overview, People, Activity, Supplier management/catalogue/orders/finance and Reseller workspace shell.
- Full feature-level component migration, typography/spacing/shape application, accessible states, responsive/Bengali overflow validation, contrast checks, reduced-motion behavior and test coverage remain open. Keep the design-system task unchecked until these gates pass.
- CI now runs unit tests, Android lint and debug APK assembly in sequence.
