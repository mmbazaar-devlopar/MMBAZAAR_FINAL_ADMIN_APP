# AGENT HANDOFF — MM BAZAAR FINAL ADMIN APP


> **Current operating authority:** `docs/UNIFIED_OPERATING_RULES.md` and GitHub Task Registry Issue #29 govern task claims, duplicate prevention, branch ownership, continuous execution and evidence. This file remains authoritative for its specialist subject but must not override the unified operating mechanics or owner-approved business/security safeguards.

## Current owner execution instruction
The owner requires complete end-to-end delivery of every capability in `docs/COMPLETE_CAPABILITY_CATALOG.md`, with the premium visual system in `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md`. The detailed workspace lifecycle and owner roadmap constraints are binding. Continue from the earliest incomplete, unblocked module; do not restart broad audits or send tiny progress reports. Routine tests, lint, static analysis, compilation, builds, GitHub main commits, required additive migrations and approved ecosystem deployment are authorized by the owner's full-scope directive. Apply backup/recovery, security, least-privilege, no-new-paid-service and verification gates. Destructive or irreversible data loss is not authorized; unresolved business policy must not be invented.

## Continuation reading order
1. Compact resume pointer: `docs/EXECUTION_CHECKPOINT.md`; verify its recorded HEAD against Target `main` before relying on it.
2. This file: `docs/AGENT_HANDOFF.md`, only the active module and relevant latest decision sections.
3. Active capability in `FEATURE_TRACKER.md` and matching status in `PROJECT_STATUS.md`.
4. Latest Target `main` commit and only the source files/contracts needed for the next coding task.

A new chat is not a new project. Do not redo completed work or repeat broad audits.

## Repository and backend
- Target: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`.
- Write branch: existing `main` only. No branches, PRs, force pushes or reference-repository writes.
- Final shared Supabase project: `bxffcrmelmrtircrmipp`.
- Preserve RLS, guarded RPCs, secrets, sector boundaries and existing production data.
- Owner authorization dated 2026-12-30 removes repeated permission pauses for routine engineering, required additive/reversible migrations, builds, APK packaging and approved project deployments. Preserve data, verify backups/recovery, and do not incur new paid charges.

## Product scope
One Android Admin App with three separate sectors:
1. MM BAZAAR — Own Business.
2. MM BAZAAR (Supplier) — Supplier Business.
3. MM BAZAAR (Reseller) — Reseller Business.

Reuse working code, complete incomplete code and build target-required missing capabilities. Keep business data, permissions, workflows and ledgers separate.

## Binding legacy-business-logic rule (owner confirmed 2026-12-29)
- Previous Admin App is reference-only for feature discovery, UI/workflow evidence, APIs, integrations and technical implementation.
- Its business logic is known to contain errors. Do not copy its formulas, accounting, pricing, commission, profit, COD, stock, payment, settlement, refund, delivery or status rules unless independently confirmed by the NEW APP rules.
- Target `docs/BUSINESS_RULES.md` and latest explicit owner decisions control all business behavior. If undefined, mark OPEN/BLOCKED; never infer from legacy code.

## Binding owner clarification — complete sector-by-sector separation (2026-12-29)

The owner explicitly requires everything business-facing to be separate across Own Business, Supplier Business and Reseller Business. This includes a separate dashboard, products/catalogue, orders, customers, operational workflows, reports, finance, collections/payables/settlements, expenses/costs, refunds/adjustments, settings, navigation destinations, screen state, repositories/data access, domain logic and action permissions wherever applicable.

Only neutral technical infrastructure may be shared (app shell, authentication/session plumbing, design system, generic UI primitives and transport utilities). Do not share another sector's business screens, ViewModels, repositories, domain rules, calculations or ledgers. Backend authorization/RLS must enforce ownership; hiding tabs or applying UI filters alone is not isolation. Unclassified/global orders or records must not be presented as Own Business data. A Global Overview, if authorized, is additional and never replaces the three separate dashboards.

This is a binding owner decision. Reconcile implementation and feature acceptance against BUSINESS_RULES.md section 1.1 and MASTER_ARCHITECTURE.md section 3.0. Continue Own Business as the active coding priority; Supplier and Reseller remain separate future workspaces, not shared variants of Own Business.

### New explicit Own Business ownership decision — 2026-12-29

MM BAZAAR directly owns its Own Business products and is responsible for their full lifecycle. Every order attributable to MM BAZAAR-owned products, including order administration, fulfilment and delivery/courier coordination and related Own Business records/costs, belongs to MM BAZAAR. Supplier-owned product orders and Reseller-submitted orders remain separate. Do not classify every row from a global Admin order RPC as Own; use verified order-item-to-product ownership. The current Own Orders screen remains fail-closed until that reliable relationship is available. This decision establishes business ownership but does not authorize guessing payment, revenue, delivery pricing/payer allocation for mixed baskets, refunds or status-transition policies.

### Supplier workflow owner clarification — 2026-12-29

Supplier model is the separate MM BAZAAR marketplace-to-supplier channel: supplier APIs provide product catalogue/details into Admin Supplier Business; customer orders arrive from MM BAZAAR User App and Website into the Admin Supplier model with supplier/product attribution; Admin forwards each order to the relevant supplier via WhatsApp or the supplier app; the supplier directly delivers to the customer and collects customer payment; supplier retains its agreed product amount and remits MM BAZAAR's profit share by bKash, Nagad or cash. Supplier COD is not MM BAZAAR cash/revenue. Track supplier product amount, earned commission, receivable, actual remittance and any separately confirmed delivery cost independently. Do not mark WhatsApp/app handoff as supplier acceptance or delivery without confirmation. Commission basis, delivery payer/deduction, refunds and exception policies remain governed by the explicit rules in BUSINESS_RULES.md; never invent them.

### New Reseller model owner clarification — 2026-12-29

- Admin Reseller model selects and publishes eligible products to the MM BAZAAR Reseller App and Reseller Website. Eligible catalogue products may originate from MM BAZAAR Own Business or Supplier Business; preserve product source ownership and identifiers.
- Own Business supplies the authoritative base price for Own products. Supplier Business supplies the authoritative base/supply price for supplier products. Reseller model must not rewrite source prices.
- Resellers apply a percentage markup over the source base/supply price and list the calculated customer price in their App/Website. Formula: base price × (1 + reseller percentage / 100). Snapshot base price, percentage and calculated customer price per order. Exact percentage scope/limits remain OPEN unless configured/confirmed.
- Orders from Reseller App, Reseller Website or MM BAZAAR WhatsApp must be attributed to the correct reseller and deposited into the separate Admin Reseller queue. WhatsApp intake is not automatically an accepted/paid/delivered order.
- MM BAZAAR Reseller model fulfils/delivers the order and collects customer payment. The reseller does not collect customer payment in this confirmed model.
- Reseller bears delivery charge at order time. The Admin Reseller model must provide Admin-configurable delivery amount settings (with applicable product/order overrides), snapshot the selected amount and keep it separate from source base price and reseller margin. Do not hard-code a default.
- Admin Reseller model must provide an Admin-only pricing policy area to configure reseller percentage scope/value and minimum/maximum allowed limits; the trusted backend must enforce the saved policy.
- Admin Reseller model must provide payout settings where Admin selects and saves the exact eligibility condition/waiting rule. A reseller payable is not payout-eligible until that configured rule is satisfied.
- These three policies are to be determined by Admin inside the Reseller model, not returned to the owner as unresolved questions. Until configured, dependent actions must fail closed.
- After customer collection, MM BAZAAR retains its predetermined base/supply price entitlement and pays the remaining reseller amount through bKash, Nagad or cash. Track customer collection, MM BAZAAR entitlement, reseller payable, delivery amount and actual payout separately. Exact payout eligibility timing, deductions, reversals and partial reconciliation remain OPEN.
- Keep Reseller workflows, screens, repositories, permissions and ledgers independent from Own and Supplier. Product provenance does not transfer the reseller order into the source sector's order queue.

Continue to use docs/BUSINESS_RULES.md sections 4–6 as the binding detailed rules. Reseller is the active next sector after the Own Business module boundary; do not reuse Own/Supplier business repositories or calculations as Reseller implementations.

## Business invariants
- Supplier-collected COD is never MM BAZAAR Cash Received or Revenue.
- Recognize supplier Earned Profit only when Delivered and configured/agreed commission is confirmed due.
- Unpaid earned commission is Supplier Receivable. Actual reconciled remittance is Cash Received reducing Receivable, not new profit.
- Supplier delivery expense is separate.
- Reseller base price is fixed by MM BAZAAR; preserve order-time base-price and margin snapshots.
- Customer collection, MM BAZAAR entitlement and reseller payable/margin remain separate.
- Never invent unresolved commission formulas, settlement, refund, deduction or fulfillment policies.

## Delivery method
- Keep one module active and complete all approved, unblocked code in that module before moving on.
- Batch UI, navigation, state, domain logic, repository/API integration, permissions, validation and loading/empty/error states.
- Do not create placeholders, empty buttons, duplicate modules or unnecessary files.
- If a genuine dependency blocks one capability, finish the rest of the safe module code and record the exact blocker.
- Routine unit tests, lint/static analysis, compilation and debug builds are authorized and expected under `docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md`. Run independent checks in parallel through CI; preserve reports. Production release, deployment and risky/destructive production operations remain approval-gated. Never claim unrun verification.
- Status labels: `CODE IN PROGRESS`, `CODE COMPLETE / NOT VERIFIED`, `BLOCKED`.
- Update tracker/status/handoff only at meaningful module boundaries.

## Latest owner-separation implementation — Own Dashboard and Orders fail-closed (2026-12-29)

- Own Dashboard now reads only the Own product directory and displays active/inactive/total Own products. Removed all order-derived counts, customer counts, GMV, popular items, recent orders and order CSV because the current admin_get_orders RPC returns all Admin-managed sectors and source/order_source ownership mapping is unconfirmed.
- Own Orders screen no longer queries or displays admin_get_orders. It presents the exact sector-attribution blocker instead of exposing Supplier/Reseller records as Own Business. The existing read-only adapter/model is retained but is not routed as sector-owned data.
- OwnBusinessWorkspaceActivity now constructs these fail-closed controllers.
- No Supabase schema, RLS, data or privileged operation changed. No tests/build/lint/device checks run; code is NOT VERIFIED.

## Latest OWN-001 Dashboard expansion — 2026-12-29

- Own Dashboard now reads both the Own catalogue and existing guarded Own inventory repository.
- Shows active/inactive/total Own products, total Own stock units and count of Own products with stock <= 0.
- No low-stock threshold, order figures, sales, revenue or cross-sector data is inferred.
- Code is **CODE COMPLETE / NOT VERIFIED**. No tests/build/lint/device checks run.

## Superseded checkpoint — OWN-001 Dashboard

The earlier all-orders operational dashboard was narrowed on 2026-12-29 after the owner made complete sector separation explicit. It no longer displays any order-derived figures or order rows. Current implementation is an Own-products-only catalogue overview; all order-derived dashboard metrics and reports remain blocked until the backend provides verified Own-only order attribution. See the latest owner-separation implementation above.

## Completed checkpoint — SUP-001 Supplier Management

Supplier profile CRUD, isolated Supplier Business routing and explicit markup percentage configuration are CODE COMPLETE / NOT VERIFIED. Secure API credential management, provider sync and agreement-dependent settlement configuration remain BLOCKED until server-side contracts and verified supplier agreements exist.

## Completed checkpoint — SUP-002 Supplier Product Catalogue

Supplier catalogue UI is **CODE COMPLETE / NOT VERIFIED** with filters/search/sort, HTTPS image previews, CSV, paging, visibility controls, masked ResellHat API-key setup and Sync actions. `resellhat-sync` Edge Function v3 is deployed with JWT verification; API-key RPC handling and duplicate-ID upsert bugs are fixed. Live API key is not configured, and live supplier/product counts are zero. Actual import is pending key configuration from Admin Supplier Catalogue. Legacy defaults/auto-repricing were not reused.

## Completed checkpoint — SUP-003 Supplier Orders/Forwarding

Supplier-wise order queue, tracking details, search/status/supplier filters, CSV export and guarded user-initiated WhatsApp order handoff are **CODE COMPLETE / NOT VERIFIED**. Handoff is available only for unrecorded/explicitly not_ordered supplier rows on non-terminal customer orders; already-tracked and terminal orders cannot be re-forwarded. It reads canonical per-supplier fulfillment records and does not use the legacy single-supplier table. Supplier status writes and API forwarding remain blocked on approved transition policy and secure API contracts.

## Completed checkpoint — SUP-004 Supplier Earned Profit/Receivable/Remittance

Supplier finance ledger and guarded workflows are **CODE COMPLETE / NOT VERIFIED**. Confirmed Earned Profit is entered from the supplier agreement, actual remittance is recorded separately, partial allocations reduce only selected confirmed receivables, and prepaid delivery expense remains a separate read-only ledger. No commission formula is inferred; Supplier COD is excluded.

## Blocked checkpoint — SUP-005 Supplier COD Settlement/Adjustments

Current live final Supabase project has no supplier COD settlement or supplier settlement adjustment tables/RPCs. Existing `supplier_delivery_expenses` is available under finance RLS and already displayed separately in SUP-004. Delivery payer/advance policy is not confirmed. Do not create COD write paths, settlement adjustments or treat supplier-collected COD as MM BAZAAR Cash Received/Revenue. This capability is **BLOCKED** until the required schema/contract and business policy are approved.

## Completed checkpoint — SUP-006 Supplier operational dashboard

Supplier Business landing view now shows non-financial operational counts: supplier profiles, supplier products, active products, active out-of-stock products, supplier-order rows, tracking-unrecorded count and explicitly not-ordered count when the current role has order access. Product catalogue and supplier-order screens retain filtered CSV exports. No order GMV, revenue, Cash Received, commission or settlement metric is inferred.

Status: operational overview code **CODE COMPLETE / NOT VERIFIED**. No backend/schema changes.

## Completed checkpoint — CORE-003 Admin people and permissions

Added Admin-only `PeopleManagementActivity` and an authenticated read-only repository:
- Registered customer directory is paginated/searchable and shows account status, loyalty points and contact profile.
- Guest order contacts are paginated/searchable from guest orders.
- Staff directory is paginated/searchable and shows role/active state.
- Role permissions tab renders the existing fail-closed `AdminAccessPolicy` for Admin, Manager, Order Manager and Product Manager.
- Customer rows whose `users.id` matches either `staff.id` or `staff.uid` are excluded, preventing Auth-trigger-created staff/customer profile duplicates.
- CSV export is available for loaded/filtered customer, guest-order and staff rows.

Identity writes are intentionally not exposed. Legacy `admin_set_user_blocked` can block a staff user's duplicate customer profile; no safe customer-only block RPC exists. Staff provisioning/activation/role changes lack a safe transactional Auth/staff contract and guarded RPC. The screen is Admin-only, consistent with staff RLS. No Auth, user, staff, RLS or production data mutation.

Status: read-only people/role directory **CODE COMPLETE / NOT VERIFIED**; identity writes **BLOCKED**.

## Completed checkpoint — CORE-004 Activity Log and In-App Alerts

Implemented:
- Admin-only Activity & Stock Alerts screen with paginated/searchable `activity_logs` read path, CSV export and no mutation controls.
- In-app zero-stock alerts for active Own and Supplier products using the existing own-product, inventory and supplier catalogue repositories.
- Only `stock <= 0` is treated as an alert. The legacy low-stock range 1..10 and pending category-review notifications were not reused because the target policy/threshold is not approved.
- Activity log reads use the existing `activity_logs` SELECT RLS policy. No insert/update/delete is exposed.
- No generic push-token/device-subscription table or notification backend exists; no push behavior is claimed or fabricated.

Status: read-only activity and zero-stock alert slice **CODE COMPLETE / NOT VERIFIED**. No backend/schema/data changes.

## Completed checkpoint — CORE-001/CORE-002 Authentication and role-aware routing

- Existing Supabase Auth adapter, Android Keystore token store, serialized session coordinator and identity resolver are connected through `AdminApplication` and `MainActivity`.
- Admin sign-in requires explicit unblocked identity. MainActivity now opens the sector chooser for any principal with an approved action route, not only Admin.
- BusinessSectorActivity routes by current action policy: Own Business requires product + order access; Supplier Business routes product-capable roles to Supplier Management and order-only roles directly to Supplier Orders. Admin People and Activity routes remain Admin-only.
- Sign-in copy explicitly states that Staff login is currently blocked by the live staff self-read RLS gap. The client staff identity projection is retained, but no client-only bypass or production RLS change was introduced.
- Reseller remains disabled pending a verified role/data contract.

Status: Admin Auth/session and role-aware routing **CODE COMPLETE / NOT VERIFIED**. Staff login **BLOCKED** on approved staff self-read RLS; Reseller **BLOCKED** on access/business contract.

## Completed checkpoint — XSEC-001 Cross-sector Global Overview

Added Admin-only `GlobalOverviewActivity` and a read-only repository using existing Own Inventory, Supplier profile, Supplier Catalogue and Supplier Orders repositories. Own and Supplier metrics remain in separate sections:
- Own product count, stock units and active out-of-stock products.
- Supplier profile count, product count, active products, active out-of-stock products, supplier-order rows, tracking-unrecorded rows and explicitly not-ordered rows.
- Supplier-order rows are explicitly order × supplier projections, not unique customer orders.
- No GMV, revenue, COD, cash received, commission, receivable or cross-sector financial total is shown.
- No backend/schema/policy/data change.

Status: global operational overview **CODE COMPLETE / NOT VERIFIED**.

## Next action
The code-first testing pause is superseded by `docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md`: routine tests, lint and debug builds are authorized. First inspect CI run `52721858738` for current main commit `b6e9fdb75f295b4c95f98a07348765c176ab1129`, fix any remaining failures using retained reports, and keep the active CI repair batch open until the checks are clean. Then resume the next dependency-safe incomplete capability from the compact execution checkpoint and tracker. Existing narrow blockers remain: staff self-read RLS and identity writes; Own sales/delivery policies; Supplier API/fulfillment/COD contracts; Reseller identity and unresolved lifecycle/payout rules.

### Latest Own Purchases source correction — 2026-12-29

`OwnPurchaseView.render` now contains both product and purchase-history rendering branches. This corrects an out-of-scope history block in the Kotlin source. The change is committed but **NOT VERIFIED**; no build/test/lint/device check was run. Continue Own Business before Supplier. Own Orders now has a read-only projection for complete all-Own baskets using explicit product-ID ownership; mixed baskets and all lifecycle/delivery/payment mutations remain excluded pending approved split-fulfilment contracts.

### Latest Own Finance source correction — 2026-12-29

`OwnFinanceView.kt` now has one shared CSV escaping helper for both expense and collection exports, removing the duplicate declaration. Finance Summary line breaks render as separate lines. No backend, business formula or data-scope changes. **NOT VERIFIED**; do not run tests/build/lint/device checks under owner instruction. Continue Own Business before Supplier.


### New explicit Supplier pricing and delivery decision — 2026-12-29

- MM BAZAAR configures a percentage in the Supplier Business model and applies it to each supplier product's purchase price/cost to derive the customer-facing product price shown in both the User App and Website: supplier purchase price × (1 + configured percentage / 100).
- Preserve supplier source cost, configured percentage and resulting customer price separately, with order-time snapshots. Later catalogue cost/rate changes must not rewrite existing order economics.
- A delivery charge is configured/attached per applicable supplier product in the MM BAZAAR Supplier model and passed to both the User App and Website as a distinct customer-facing charge. Keep it separate from the supplier purchase cost and percentage-based product price uplift.
- MM BAZAAR Supplier model bears and tracks that charge as a separate Supplier Business delivery cost/expense. Preserve the configured charge as an order-time snapshot; later product setting changes must not rewrite existing orders.
- Delivery charge is product-specific; do not invent a default amount or universal rate. Whether checkout visually shows it as a separate line or includes it in the displayed total is a presentation detail, but its distinct value must remain in data. Do not invent these.
- Apply authoritative customer pricing through the trusted backend/catalogue path shared by the User App and Website, not as independent Android-client calculations. Supplier API credentials remain server-side.
- Full rule is recorded in `docs/BUSINESS_RULES.md` section 3.1. Supplier Business remains separate from Own Business and Reseller Business.


### Supplier product delivery-charge clarification — 2026-12-29

Owner confirmed that the delivery charge is configured on each applicable supplier product from the MM BAZAAR Supplier model and passed to the User App and Website as a customer-facing charge. Supplier model bears/tracks it separately as delivery cost. Keep its amount distinct from supplier purchase cost and percentage uplift, and snapshot it on the order. No default amount or universal delivery rate is assumed.


## LATEST OWNER DIRECTIVE — STRICT THREE-MODEL ISOLATION (2026-12-29)

The owner confirmed that Own Business, Supplier Business and Reseller Business must have completely separate code, data and business functions. This supersedes older handoff language that described independence only as bounded ownership or controlled dependencies.

- Separate code roots with each model's own UI/navigation/state/domain/use cases/validation/business services/repositories/data sources/API-RPC contracts/settings/reports.
- Separate backend namespaces/tables/records/RPCs/functions/triggers/RLS/grants/audit records within approved Supabase project bxffcrmelmrtircrmipp.
- No cross-model business imports, function calls, repository calls, shared business calculations, shared ledgers or shared mutable state.
- Shared neutral infrastructure only: auth/session, app shell, generic design primitives and non-business utilities.
- Cross-model communication only through explicit versioned integration contracts/events with provenance, idempotency, audit and failure containment.
- A sector discriminator on shared business tables does not meet the requirement.
- Do not claim implementation complete until docs/INDEPENDENCE_AUDIT.md contains evidence for code, data/RLS, function, permission and failure isolation.

Next architecture work: Preserve current feature code and data. Map existing Own/Supplier implementation against the new boundary, then implement Reseller as a separate root and progressively separate existing model dependencies safely. No destructive data migration without approval. Continue current active module order from PROJECT_STATUS.md and FEATURE_TRACKER.md.


## Latest implementation handoff — Reseller isolated policy foundation (2026-12-29)

The first Reseller-specific implementation slice is now committed:
- Kotlin root: `feature/resellerbusiness/policy/{domain,data,presentation}`.
- Workspace entry: `ResellerBusinessActivity`, registered in manifest and linked from Admin-only sector selection.
- Backend: schema `reseller_business`, table `policy_settings`, RLS enabled, direct table access revoked, private Admin-guarded functions and public RPC wrappers.
- Applied migration: `20261229100000_reseller_isolated_policy_settings.sql` in approved Supabase project `bxffcrmelmrtircrmipp`.
- Admin can configure markup minimum/maximum/default/scope, delivery charge scope/default, and payout eligibility event/waiting days. Each section has an independent configured flag. No hard-coded business percentage or delivery amount is assumed.
- Existing `public.reseller_*` records/tables were left untouched; they are not yet migrated into the new namespace.

Continue by implementing the rest of Reseller entirely inside its own code root and `reseller_business` namespace, using explicit versioned read/integration contracts for source catalogue information. Do not directly call Own/Supplier repositories or access their business tables from Reseller. Preserve existing data. This slice is NOT VERIFIED; do not run build/tests/lint/device checks under the current owner instruction.


### Reseller catalogue implementation checkpoint — 2026-12-29
- New code under `feature/resellerbusiness/catalogue/{domain,data,presentation}` provides a separate catalogue model, authenticated repository, controller and UI. `ResellerBusinessActivity` now has Catalogue and Policy/Settings destinations; `AdminApplication` composes the Reseller catalogue repository independently.
- Database: `reseller_business.catalogue_products`; Admin-only RPCs `admin_get_reseller_catalogue` and `admin_save_reseller_catalogue_product`. Both migrations `20261229100000_reseller_isolated_policy_settings.sql`, `20261229110000_reseller_isolated_catalogue.sql`, and `20261229111000_reseller_catalogue_policy_enforcement.sql` are applied on approved Supabase project.
- The source integration contract is snapshot-based and versioned (`source_sector`, `source_product_id`, `source_revision`, source base price and product snapshot). No Reseller code reads Own/Supplier business tables or repositories. Automated source adapters are still required; do not claim feed integration is complete.
- Publication fails closed until pricing and delivery settings exist. Backend computes customer price from the source base price and policy markup; only `per_product` scope accepts product-level markup, while other scopes use configured default markup. The UI currently captures source snapshots manually and is a foundation, not production feed synchronization.
- Continue by implementing secure Own/Supplier source snapshot adapters with explicit contract versioning, then reseller profiles and public catalogue sync. Keep all data writes in Reseller schema and do not change source-sector records.


### Reseller source sync checkpoint — 2026-12-29
- `integration/catalogue/ResellerSourceCatalogueSync.kt` is a neutral adapter that calls the existing guarded Own/Supplier product RPC projections and maps raw product snapshots into `admin_sync_reseller_source_snapshot`. It intentionally does not import either sector's repository or domain model.
- Own `price` is used as Own source base price; Supplier `purchase_price` is used as Supplier source base price. The snapshot retains sector, source product ID, supplier ID, supplier product ID, revision/timestamp and source price provenance. New records are drafts.
- Source refresh preserves Reseller-controlled markup, delivery override and publication. Source inactive status automatically unpublishes the Reseller projection. Do not automatically delete Reseller records when a source disappears; deletion/revocation contract is still undefined.
- `ResellerBusinessActivity` exposes the Own + Supplier sync action on the Catalogue screen. `AdminApplication` composes the neutral sync adapter separately.
- Applied migrations: `20261229112000_reseller_source_snapshot_sync.sql`, `20261229113000_reseller_source_deactivation_guard.sql`. Next: implement downstream Reseller App/Website catalogue publication and secure source removal/revocation reconciliation, then Reseller profiles and order intake.

## Latest continuation: Reseller profile management
- Added `reseller_business.resellers` and `reseller_business.reseller_status_history` through migration `20261229120000_reseller_profile_management.sql` on approved project `bxffcrmelmrtircrmipp`.
- Profile fields: display name, phone, WhatsApp, email, address, Admin notes, lifecycle status. Statuses: pending, approved, active, suspended, rejected.
- Admin-only RPCs: `admin_get_reseller_profiles()` and `admin_save_reseller_profile(jsonb)`. Direct authenticated table access is revoked; RLS enabled.
- Android files under `feature/resellerbusiness/profiles/` provide domain state, Supabase repository, controller and profile/status UI. `ResellerBusinessActivity` adds a dedicated Reseller tab; `AdminApplication` injects the independent repository.
- No payout credentials or sensitive payout account details were added. Existing records were not migrated or modified.
- Next: add profile editing/history UI, account onboarding/auth linkage, then catalogue eligibility editing and downstream publication contract. Continue without repeating completed catalogue/policy work.
- Follow-up: profile list cards now load an existing record into the editor; save preserves entered values while the request is in progress.


## Latest execution-cadence directive — large-batch delivery (2026-12-29)

The owner explicitly requires substantial end-to-end module work rather than repeated tiny slices. The next agent must:

- Resume from the active module recorded in this handoff/status/tracker; do not restart broad project audits.
- Complete the whole safe, approved module scope in a coherent batch, including domain, rules, validation, repository/backend, permissions, state/controller, UI/navigation and relevant UI states. Do not stop after a foundation-only slice when related work is ready.
- Avoid repeated micro-commits and user-facing updates after each small change. Commit coherent substantial batches.
- Update the existing tracker/status/handoff records at a meaningful module boundary, then proceed to the next unblocked module where practical.
- Report only a substantial milestone or genuine blocker. Keep the report concise and factual.
- Do not run tests, builds, lint, static analysis, device checks or APK generation during this owner-directed code-writing phase. Label unverified work CODE COMPLETE / NOT VERIFIED.
- Preserve strict Own/Supplier/Reseller code, data and function isolation, backend security, existing data and all Git main-branch rules. Never invent unresolved business policy or perform destructive production changes without approval.

Current active module remains Reseller Business. Continue from its latest recorded implementation checkpoint; do not repeat completed policy, catalogue source-sync or profile foundation work.


## Latest Reseller continuation — Admin catalogue eligibility and profile batch (2026-12-29)

Target `main` now includes:
- Reseller catalogue search/edit, read-only source base price during edit, preserved source revision/timestamp/snapshot, publication control and persistent source-sync feedback.
- Reseller profile search, status confirmation, status-history rendering and per-reseller markup configuration.
- New `reseller_business.reseller_catalogue_access` table and Admin-only RPCs for per-reseller product eligibility and pricing.
- Trusted backend enforcement of global/per-reseller/per-product/per-reseller-product pricing scope and configured min/max; source base price remains authoritative.
- Separate effective delivery charge and explicit reseller-product delivery override.
- Source refresh recalculates eligible customer prices, refreshes policy-derived delivery charges where not overridden and disables assignments when the source product becomes inactive.
- Admin eligibility screen wired through its own Reseller repository/controller/view.
- State collector lifecycle fixed in Reseller workspace navigation.

Applied migrations in approved project `bxffcrmelmrtircrmipp`:
`20261229130000_reseller_per_reseller_catalogue_eligibility`,
`20261229131000_reseller_pricing_scope_publish_gate`,
`20261229132000_reseller_access_delivery_override_and_source_reconcile`.

Continue with the remaining Reseller module, without redoing the completed policy/profile/catalogue/eligibility slices. Critical next dependencies:
1. Establish authenticated Reseller identity binding and a safe read-only per-reseller catalogue projection; external clients must never receive source base price, supplier purchase cost or Admin-only profile data.
2. Map/build the actual Reseller App and Website integration contract. The inspected customer User App and customer Website trees did not contain a dedicated Reseller App or a verified reseller-specific catalogue/order contract. Do not edit those reference repositories.
3. Implement independent Reseller order intake and queue only against a verified client/WhatsApp identity contract; do not accept arbitrary reseller identity from public payloads.
4. Continue into MM BAZAAR fulfilment, customer collections, reseller payable/payout and reporting. Preserve unresolved refund, cancellation, deduction and partial payout rules as blocked.
5. No tests/build/lint/device checks/APK during the current owner-directed code-writing phase. All new code remains NOT VERIFIED.



## Latest continuation — Reseller policy reconciliation
- Applied `20261229133000_reseller_policy_assignment_reconciliation.sql` to approved Supabase project `bxffcrmelmrtircrmipp`; the checked-in migration file matches the applied SQL.
- Policy saves now reconcile existing eligible reseller/product assignments. Pricing scope changes recalculate effective markup and customer price from authoritative source base price. Missing/out-of-range markup disables the affected assignment and clears its customer price.
- Delivery policy changes refresh effective delivery charges only where no explicit assignment override exists. Explicit overrides remain untouched.
- Payout policy remains configuration-only. Continue with authenticated reseller identity binding and safe catalogue projection, then verified intake contract, independent orders, fulfilment, customer collections, reseller payable/payout and reports. Do not invent public identity claims or external contracts.
- No build/test/lint/device checks were run. This batch is CODE COMPLETE / NOT VERIFIED.


## Latest Reseller identity/projection implementation — 2026-12-29

- Android profile model/repository/controller/view now expose an explicit Auth User UUID binding field. Existing binding is loaded and retained during status changes; no phone/email-based identity inference is used.
- Added migration `20261229140000_reseller_account_binding_and_catalogue_projection.sql`. It adds a unique Auth-user binding, validates customer/unblocked/non-staff identities in the Admin-only save RPC, resolves the active Reseller from `auth.uid()`, and adds `public.reseller_get_my_catalogue()` as a safe per-reseller projection.
- Safe projection contains only the caller's active Reseller summary and published/eligible customer-facing product fields, customer price and delivery charge. It excludes source base price, supplier purchase cost/identity, Admin notes and other private profile fields.
- **The migration is committed but NOT APPLIED** to the approved Supabase project. Do not call the backend feature live or complete until the additive account-binding/authenticated-RPC migration passes the live-access/security approval gate and is applied. Existing live database schema has not been changed by this batch.
- Android code and migration are CODE COMPLETE / NOT VERIFIED. No tests/build/lint/static analysis/device checks were run.

## Highest-priority owner reporting directive

The owner requires silent autonomous execution. Do not send routine progress, milestone, partial, completion or unsolicited final reports, including after project completion. Keep checkpoints, blockers and next tasks in repository documentation only. Continue independently from the earliest incomplete safe task whenever the owner says `কাজ করেন`. Ask only for a genuinely owner-only business decision or explicit approval-gated high-risk/destructive operation after completing unrelated safe work. Do not claim verification that was not performed.


## Latest Reseller order intake and Admin queue source — 2026-12-29

- Added independent `reseller_business.orders`, `order_items` and `order_status_history` migration code. It does not read/write legacy `public.orders`.
- Authenticated order intake uses the bound Auth identity and active Reseller profile. Backend resolves product eligibility and authoritative prices; client-supplied reseller ID, source owner, markup, price and delivery amount are not trusted.
- Immutable order item snapshots include source ownership/identifiers, source base price, reseller markup, customer price, delivery charge and quantity. Initial order state is `submitted` only; no automatic acceptance or financial posting occurs.
- Admin-only paginated/searchable queue RPC and Android Reseller Orders screen are wired into the Reseller workspace.
- Migrations `20261229140000_reseller_account_binding_and_catalogue_projection.sql` and `20261229141000_reseller_order_intake_and_admin_queue.sql` are committed but **NOT APPLIED**. They depend on each other and add authenticated RPC access; live application requires the live-access/security approval gate. No live schema was changed.
- WhatsApp intake remains blocked on verified sender-to-reseller attribution. No order status mutation, fulfilment, customer collection or payout workflow is claimed complete. Their transition/financial policies must not be invented.


## Latest Reseller dashboard source — 2026-12-29

- Added dedicated Reseller dashboard domain/repository/controller/view and wired it as the default Reseller workspace landing screen.
- Dashboard metrics are limited to Reseller-owned operational counts and configured-policy flags; no cross-sector metrics or financial totals are combined.
- Admin dashboard RPC is included in pending migration `20261229141000_reseller_order_intake_and_admin_queue.sql`; it is not live until that migration is approved/applied. Source is CODE COMPLETE / NOT VERIFIED.


## Latest Reseller customer collection source — 2026-12-29

- Pending order migration now includes append-only `reseller_business.customer_collection_events` and Admin-only recording RPC. It stores actual amount, Admin-entered method, optional reference/note, timestamp and actor.
- Admin order detail reads the collection history and recorded total; a confirmation dialog precedes recording. No direct table writes, updates or deletes are exposed.
- Recording a collection does not change order status, recognize revenue/profit, or calculate reseller payable/payout. Delivery charge deduction, refunds and partial payout remain unimplemented pending policy.
- The migration remains NOT APPLIED pending live-access/security approval. Source is CODE COMPLETE / NOT VERIFIED.

- Reseller order queue now supports CSV sharing for the currently loaded page and displays the recorded customer collection history/total in order details. No revenue or reseller payout is inferred.
- Safe Reseller catalogue projection includes configured delivery scope and the caller's effective markup with customer-facing prices; source base price and supplier cost remain excluded.

## Latest Own Business continuation — 2026-12-29

- Own Finance expense repository now uses dedicated Own Business RPCs rather than shared `public.expenses`.
- Migration source `20261229150000_own_business_isolated_expense_ledger.sql` creates `own_business.expenses`, guarded cursor-paginated read and validated add RPCs, and revokes direct client table/schema access.
- Migration is committed but NOT APPLIED to live Supabase. Existing shared expense records were not moved or deleted. Do not report this as live-ready.
- Own Orders remains safely fail-closed; no reliable order-item-to-product ownership mapping is exposed by the verified current contract, and live orders/products currently contain no records to inspect for item shape. Do not infer ownership from generic source fields or product titles.
- Continue Own Business work from the earliest unblocked capability; do not repeat the completed product/inventory/purchase implementation. Owner has paused routine tests/builds, so source remains NOT VERIFIED.


## Latest Own Business implementation checkpoint — 2026-12-29

- Own expense Android reads/writes use dedicated `own_business.expenses` RPC source; migration `20261229150000` is pending live application.
- Own Inventory now uses a dedicated Own-only snapshot RPC; purchase and stock adjustment helpers enforce explicit `products.supplier_id='own'`. Null/unclassified products are excluded. Migration `20261229151000` is pending live application.
- Own Finance collection history now calls `admin_get_own_customer_collections`, which includes only complete all-Own orders based on every item product ID matching `products.supplier_id='own'`. Mixed/unclassified orders are excluded. Migration `20261229152000` is pending live application.
- Own Orders is implemented as a read-only queue with search, dynamic status filter, details, saved courier/status-history metadata and CSV. It calls `admin_get_own_orders`, which includes only orders whose every item maps by product ID to an explicitly Own-owned product. Generic `source` / `order_source` fields are not used. Canonical read models are switched by migration `20261229159300`; migration `20261229153000` remains a prerequisite in the dependency chain.
- All fourteen Own migrations `20261229150000`–`20261229159400` remain NOT APPLIED to live Supabase. Do not claim the corresponding RPC integrations are live-ready. No production schema/data changes were made.
- Mixed baskets, order lifecycle writes, refunds, courier booking and delivery/payment allocation remain blocked on approved rules/contracts. Canonical Own order import intentionally excludes mixed/unclassified baskets.
- Continue with the next safe Own Business capability. Do not redo products, inventory, purchases, finance expense isolation or the completed read-only order UI. Routine tests/builds remain paused by owner instruction; source is NOT VERIFIED.


### Own Business customer directory — 2026-12-29

- Added dedicated Own customer contact domain/repository/controller/view and navigation. The read-only directory is paginated, search-debounced and supports CSV export.
- Backend migration `20261229154000_own_business_customer_contact_projection.sql` derives contacts only from fully Own-owned orders. Grouping prefers user ID, then normalized phone, then order ID. Mixed/unclassified orders are excluded.
- Migration is NOT APPLIED to live Supabase; no customer data was changed. The directory is not a customer master and does not support identity/profile mutations. Source is CODE COMPLETE / NOT VERIFIED.


### Own Business purchase history pagination — 2026-12-29

- Own Purchases now uses `admin_get_own_purchase_history` with 50-row pages and a load-more action; rows are restricted to products explicitly marked `supplier_id='own'`.
- Successful purchase recording refreshes the first history page. Migration `20261229155000_own_business_purchase_history_pagination.sql` is NOT APPLIED to live Supabase. Source remains CODE COMPLETE / NOT VERIFIED.


### Own Business customer collection recording — 2026-12-29

- Own Finance now has a confirmation-gated form to record actual customer receipts by Own order ID, amount, method, optional transaction reference and note.
- Backend RPC revalidates that every order item is explicitly Own-owned, writes append-only to `public.own_customer_collections` and records `auth.uid()`. It does not change order status or recognize revenue/profit.
- Ambiguous network/server outcomes now retain the original UUID request ID in the current app process and expose an explicit retry action. The same UUID plus identical actor/payload returns the original receipt; mismatched reuse is rejected by the new server contract. This client retention is not durable across process restart.
- Migration `20261229156000_own_business_customer_collection_recording.sql` and follow-up `20261229159900_own_business_customer_collection_idempotency.sql` are NOT APPLIED to live Supabase. The six-argument idempotent RPC is source-only until the production approval gate is cleared. No live database mutation was made.


### Own Business inventory movement pagination — 2026-12-29

- Own Inventory now loads purchase/adjustment movement events through `admin_get_own_inventory_movements` in 50-row pages. Backend filters every event by explicit `products.supplier_id='own'` ownership.
- Migration `20261229157000_own_business_inventory_movement_pagination.sql` is NOT APPLIED to live Supabase. Source is CODE COMPLETE / NOT VERIFIED.


### Own Business Dashboard order overview — 2026-12-29

- Own Dashboard now loads the read-only all-Own order repository and displays total complete Own orders plus stored order total. It does not call the cross-sector `admin_get_orders` RPC.
- Stored order total is not presented as Cash Received or Revenue. Mixed/unclassified baskets are excluded. Customer counts, sales recognition and full financial analytics remain open.
- Depends on pending migration `20261229153000_own_business_order_attribution_read_model.sql`; no live schema change. Source remains CODE COMPLETE / NOT VERIFIED.


### Own Dashboard aggregate query — 2026-12-29

- Own Dashboard now calls `admin_get_own_order_summary` instead of loading every order. It shows all-Own order count and stored order total only; not Cash Received or Revenue.
- Catalogue/inventory dashboard metrics remain visible if the order summary RPC is unavailable. Migration `20261229158000_own_business_order_dashboard_summary.sql` is NOT APPLIED to live Supabase.


### Own checkout integration blocker — 2026-12-29

- User App and Website checkout source both call `place_order_with_guest_token`; the final Supabase project currently has no function with that name. Their item payload includes product ID in `id`, quantity and selected variants. Current final live products/orders are empty.
- Own order/customer/collection read models now target canonical `own_business.orders` / `order_items` after migration `20261229159300`; legacy `public.orders` remains preserved. The migration is not live-applied.
- Do not invent checkout price/delivery/tax/coupon/payment verification or mixed-basket allocation. Build the versioned Own order intake contract and client integration only after those authoritative checkout rules are available. Old Admin search found no matching checkout RPC implementation; User App/Website repositories were inspected read-only and not modified.


### Next Own Business canonical isolation task

Canonical Own product/inventory/purchase/order schema and read-model migration sources are now committed; Admin source targets `own_business` tables after migrations apply. `public.products` remains a neutral storefront mirror and legacy `public.orders` remains preserved. All Own migrations remain unapplied to live Supabase.

Resume with approved checkout intake and Own order lifecycle integration. Do not destructively remove legacy tables or break existing clients. Checkout delivery, pricing, tax/coupon, payment verification and mixed-basket rules must be settled before implementation.


### Own Business canonical products and inventory — 2026-12-29

- Canonical Own product source is now defined as `own_business.products`; Own product CRUD private RPCs target it. Existing `public.products` is retained as a neutral storefront projection for current User App/Website compatibility. Trigger mirrors inserts/updates only and refuses cross-owner ID collisions.
- Canonical Own inventory ledgers are `own_business.inventory_purchases` and `own_business.inventory_adjustments`; purchase, stock-adjustment, inventory snapshot, purchase history and movement RPCs target them. Existing public tables are copied idempotently and preserved.
- Own order/customer/collection attribution functions now validate against `own_business.products` rather than the storefront mirror.
- Migrations `20261229159000`–`20261229159200` are NOT APPLIED to live Supabase. Android source uses preserved RPC names and remains CODE COMPLETE / NOT VERIFIED.
- Canonical `own_business.orders` / `order_items` and Admin read-model source are now defined in migration `20261229159300`; it is not live-applied. User App/Website checkout intake is still absent from the final project. Checkout price, delivery, tax/coupon, payment verification and mixed-basket allocation must not be guessed.


### Own Business canonical order store — 2026-12-29

- Added `own_business.orders` and `own_business.order_items` with idempotent copy of complete all-Own legacy orders only. Raw item snapshots are preserved; invalid/missing quantity or unit price is left null rather than guessed.
- Own Admin order queue, dashboard summary, customer directory and customer collection read/write RPCs now target canonical Own order/product tables after migrations apply. Legacy `public.orders` remains unchanged.
- Migration `20261229159300_own_business_canonical_orders_and_read_models.sql` is NOT APPLIED to live Supabase. User App/Website checkout still calls `place_order_with_guest_token`, which is absent from the final project. Checkout pricing, delivery, tax/coupon, payment verification and mixed-basket rules remain unresolved; do not invent them.


### Own Business actual delivery expense ledger — 2026-12-29

- Own Finance now supports recording actual courier/provider cost against canonical Own orders, with amount, optional provider/tracking reference, note and authenticated actor. The ledger is paginated and exportable to CSV.
- Actual delivery cost is distinct from customer delivery charge and customer collections. No provider booking, delivery-rate or payer allocation is inferred.
- Migration `20261229159400_own_business_delivery_expense_ledger.sql` is NOT APPLIED to live Supabase. Source is CODE COMPLETE / NOT VERIFIED.


## Latest Own Business code continuation — Own Orders paging (2026-12-29)

- Own Orders repository now fetches 50-row pages through the existing Own-only `admin_get_own_orders` projection; the UI exposes load-more.
- Controller preserves loaded rows on later-page errors and prevents concurrent page requests; IDs are de-duplicated when appending.
- Repository mapping now matches the actual `OwnOrder` domain contract and no longer passes unused generic `source` / `orderSource` fields.
- This is read-only code completion only. Order status/fulfilment/refund/courier writes remain blocked by unapproved transitions/provider contracts. Own migrations `20261229150000`–`20261229159400` remain unapplied; no production database changes.
- Resume Own Business only for newly identified safe code gaps. Do not invent checkout, delivery-charge, payment, refund or mixed-basket policies. If no further safe Own code exists, continue with the next project module while keeping Own's live migration and integration gates pending.


## Latest Supplier Business code continuation — 2026-12-29

- Supplier Catalogue now fetches bounded 50-product pages through the existing guarded `admin_get_supplier_products` RPC. Load-more remains available even when the current loaded page has no search/filter matches.
- Supplier Orders now fetches 50 customer orders per page using deterministic `created_at DESC, id DESC` ordering. Canonical supplier fulfillment rows are fetched only for the order IDs in that page. The screen supports load-more, retains the existing supplier/status filters and CSV, and suppresses duplicate order×supplier queue rows.
- Existing Supplier profiles, guarded user-initiated WhatsApp handoff, finance ledger and non-financial operational dashboard remain unchanged.
- Important incomplete work: owner-confirmed Supplier pricing needs a configurable percentage applied to supplier purchase cost, a separate per-product delivery charge, and immutable order-time snapshots delivered through the trusted backend/catalogue/checkout contract shared by User App and Website. Target currently has no corresponding write/snapshot/checkout contract. Do not add Android-only calculations or pretend the current `products.price` is this approved pricing policy.
- ResellHat API import/sync code and server-side credential vault are implemented; Edge Function v3 is active. Actual import awaits API-key configuration. Fulfillment status writes still need approved transition policy and guarded RPC. Supplier COD/adjustments remain blocked by missing schema and delivery-payer policy.
- Code changes are **CODE COMPLETE / NOT VERIFIED** for paging only. No tests/build/lint/device checks, migration application or live Supabase mutation.


## Supplier commercial terms continuation — 2026-12-29

- Supplier Management exposes the existing `suppliers.profit_percent` field. Explicitly entering a value persists `pricing_mode='purchase_plus_percentage'`; existing profile edits that leave it blank do not silently reset the configured percentage.
- Supplier Catalogue displays, edits and exports `products.supplier_delivery_charge` through `admin_set_supplier_product_delivery_charge`.
- Prepared migration `supabase/migrations/20261229159500_supplier_product_commercial_terms.sql` adds the delivery-charge column, guarded RPC, and database triggers that recalculate supplier `products.price` from purchase cost and configured supplier percentage. The migration is committed but NOT applied to live Supabase.
- Important remaining gate: the shared checkout/order-write path still needs immutable order-item snapshots of supplier purchase cost, markup percentage, customer price and per-product delivery charge, plus the distinct delivery charge exposed to both User App and Website. Do not claim pricing/checkout integration complete before that contract exists and is implemented.
- Supplier API import/sync remains blocked on verified per-provider API contracts and server-side credential vault. COD settlement adjustments and supplier status writes remain blocked on missing schema/approved transition policy.
- No tests/build/lint/device checks and no live Supabase changes were performed.

## Supplier continuation handoff — 2026-12-29

Latest Supplier-specific commit: `5f64d1238c9af7f149ae16798b154e9d4b3d344a` (markup configuration guard in order snapshot migration).

Added `supabase/migrations/20261229159600_supplier_order_commercial_snapshots.sql`. It creates the distinct supplier delivery total on orders and a trusted before-insert trigger that snapshots supplierId, purchasePrice, profitPercent, customerPrice and supplierDeliveryCharge from current supplier/product records. It adds the per-product delivery amount to saved order delivery/payable totals. Supplier items fail closed if purchase cost or purchase-plus-percentage pricing is not configured. The migration is NOT APPLIED.

The User App and Website repositories currently hard-code legacy Supabase project `xayxwilczioscmldqxxj`; the approved target is `bxffcrmelmrtircrmipp`. Do not integrate customer checkout against the new migration until the approved project connection/configuration and checkout contract are available. No net User App/Website source changes remain.

Still open: supplier_business canonical namespace and Admin repository cutover; customer-channel target project cutover; supplier API credential vault/provider sync; fulfillment lifecycle transition policy; COD/settlement adjustments; migration application approval. Do not invent provider APIs, transition rules or financial adjustments. No tests/builds/live DB operations were run.

### Latest Supplier tracking write slice

Commit: `b4bdff47c58c4dc0b8d5418bda248bce102fb3a5`. Added migration `20261229159700_supplier_tracking_metadata_rpc.sql`, SupplierOrderRepository.updateTrackingDetails, authenticated RPC adapter, and a tracking editor in Supplier Orders. The editor changes supplier order ID, courier, tracking ID and internal note only. New rows start at `not_ordered`; updates preserve the current status. The RPC verifies order-time supplier attribution and requires Order Manager permission. Migration NOT APPLIED; code NOT VERIFIED. Lifecycle status transitions are still blocked pending approved transition policy.
The Supplier Orders UI now maps and displays `supplierDeliveryCharge` from each order-time item snapshot and the aggregate Supplier delivery charge total. Tracking editor saves metadata only; lifecycle status is preserved.
Latest Supplier catalogue capability: migration `20261229159800_supplier_catalog_visibility_rpc.sql`, repository adapter `setProductActive`, and Admin UI activation/deactivation controls. Backend requires Product Manager permission and rejects Own products. Migration NOT APPLIED; code NOT VERIFIED.


## Active integration checkpoint — User App + Website → shared Supabase

**Completed source cutover (2026-12-29):**
- Admin App uses bxffcrmelmrtircrmipp via app/build.gradle.kts.
- User App core/core-network/src/main/java/com/mmbazaar/user/core/network/Supabase.kt now targets the same project and current publishable key.
- Website src/services/supabase.ts now targets the same project by default and supports VITE_SUPABASE_URL / VITE_SUPABASE_PUBLISHABLE_KEY overrides.
- No build, test, deployment, database migration or RLS change was run/performed.

**Verified blockers before calling this end-to-end connected:**
- The target backend currently has zero rows in public products, categories, banners, settings, coupons and orders.
- Existing User App/Website checkout and order-history clients still call legacy RPCs absent from the target backend: place_order_with_guest_token, get_my_orders_safe, get_guest_orders_with_token, cancel_guest_order_with_token and track_order_by_phone_and_code.
- The source clients were switched to the new project, but storefront data population and customer order API compatibility are not complete. Do not represent this as full functional integration.

**Next task:** inspect current target order schema, RLS, all checkout callers and confirmed docs/BUSINESS_RULES.md rules; implement a secure new customer order contract (guest/authenticated ownership, server-side price/stock validation, idempotency, guest tracking/cancellation token handling and safe status rules) with an additive migration. Do not trust client totals or copy legacy pricing/fulfillment behavior. Then map catalogue/category/banner/settings/coupon reads and writes, preserving Admin-owned writes and public-safe projections. Keep all three apps on the one approved project. No destructive migration or deployment; builds/tests remain paused by owner instruction.


## Latest Reseller Website integration handoff — 2026-12-29

The Reseller Website repository `mmbazaar-devlopar/MM-BAZAAR-RESELLER-Final-WEBSITE-` is now connected at source level to the approved Supabase Reseller model.

- Applied Supabase migrations: account binding/catalogue projection, isolated order intake/Admin queue, website self-service profile/order-history/wishlist, privacy-safe client projections.
- Website uses Supabase Auth and authenticated RPCs. New registrations remain pending until Admin activates them.
- Website catalogue/order history are scoped to the active reseller. Client projections do not return source base price, supplier cost or source product identifiers.
- Orders write only to `reseller_business.orders` and remain `submitted`; Admin fulfilment, collection and payout lifecycle are not complete.
- Reseller delivery cost is borne separately by the reseller and reduces estimated margin; it is not added to customer product payable.
- Dedicated Firebase Hosting config/workflow is committed for `mm-bazaar-reseller` in project `mm-bazaar-online`. Build passed, but deployment auth failed because the Reseller Website repository lacks `FIREBASE_SERVICE_ACCOUNT`; no site was created or deployed. Add the repository Actions secret to continue.
- Website API Hub is disabled until its legacy local-storage API key/Webhook backend is migrated to isolated Reseller tables/RPCs.
- Website CI run `52500695785` succeeded for commit `a5da7830`; final privacy/margin UI changes are newer and require a fresh CI run.

Continue from these exact states. Do not repeat the completed Supabase schema integration. Next priorities: run CI on the latest Website commit, complete API Hub migration, then execute guarded Firebase deployment; continue Admin Reseller order lifecycle/collection/payout work separately.


### Reseller Website application details visible to Admin — 2026-12-29

The Admin Reseller profile read RPC now returns website application business name and website URL. The Kotlin profile model, repository and list card display/search these fields. Migration `20261229146000_reseller_admin_application_details.sql` is applied. Do not redo this work. Continue with order lifecycle, collection reconciliation, payable/payout and API Hub migration.


Initial data note: current `reseller_business` counts are zero for reseller profiles, catalogue products, orders and wishlist. No fake records were inserted. After actual Own/Supplier products are available, use the existing Admin Reseller source sync, then configure pricing/delivery and publish/enable the catalogue; do not seed demo data.

Source catalogue prerequisite: current approved `public.products` table count is zero (no active Own or Supplier source products). The existing Reseller source sync is wired but has nothing to import yet. Populate real Own/Supplier source records before running sync; do not invent/demo-seed products.

Reseller policy is intentionally unconfigured (`reseller_business.policy_settings` has no row). The website catalogue fails closed until Admin sets pricing/markup and reseller-borne delivery. Payout eligibility remains a separate Admin policy gate. Do not invent financial defaults.

## Latest Supplier import handoff — 2026-12-29

- Target main includes the `resellhat-sync` Edge Function fix (commit `a6a1b7af7106c77907efe00b2021db3d31c1498c`); Supabase deployment is ACTIVE version 3 with `verify_jwt=true`.
- The integration schema/RPC/index migrations are confirmed applied to approved project `bxffcrmelmrtircrmipp`.
- The Supplier Catalogue screen already has `ResellHat API সেটআপ` and `ResellHat পণ্য Sync` actions. API key is stored only in `private.supplier_integration_secrets` via the Edge Function.
- Live database has no ResellHat credential and no supplier products yet. Next action: Admin enters the provider API key in the app, then triggers Sync. Never request the key in chat or commit it. Newly imported products stay inactive until Admin explicitly activates them.
- Supplier commercial pricing migration `20261229159500` and order-time/User App/Website commercial snapshots remain separate incomplete work; do not conflate with product ingestion.


### Latest Own Finance receipt idempotency source checkpoint — 2026-12-29

- Added `p_request_id uuid` to the Android Own Finance repository contract and six-argument RPC payload.
- Controller retains the pending receipt UUID and full normalized payload after an ambiguous response; a retry action reuses it. A successful response clears the pending request. A ledger refresh does not discard an unresolved retry key.
- Added `20261229159900_own_business_customer_collection_idempotency.sql`: isolated request ledger, actor/payload binding, atomic append-only receipt creation and exact-retry response. Reusing a key with a different payload is rejected.
- Updated the Own workspace action bridge and controller fake repository signature.
- No tests/build/lint/device checks run under the current owner directive. No Supabase migration applied; production schema remains unchanged.
- Current Own Business blockers remain: migrations `20261229150000`–`20261229159900` pending the live-access/security approval gate; Own finance summary/reconciliation policy and expense reversal rules remain unresolved; User App/Website Own checkout intake and mixed-basket delivery/payment allocation remain incomplete or blocked.
- Resume from the earliest unblocked Own Business code task. Do not build or generate APK until the owner changes the current pause.

- Added `ambiguousCollectionRetryReusesRequestIdWithoutDuplicateReceipt` to `OwnFinanceControllerTest.kt`. The test is source-only and NOT RUN; no build, lint, device or runtime verification was performed.


## Reseller Website products not appearing — 2026-12-29

- Diagnosed approved project `bxffcrmelmrtircrmipp` directly. Live counts: `public.products` has 512 Supplier rows and 0 Own rows; 0 Supplier rows are active. `reseller_business.catalogue_products` = 0, published products = 0, reseller profiles = 0, eligibility rows = 0, and `reseller_business.policy_settings` has no row.
- Website code path is `useCatalog` → `api.getCatalog()` → `reseller_get_my_catalogue`. It is correctly scoped to active Auth-bound reseller accounts and returns only published catalogue products with eligible per-reseller access and configured price/delivery. It is not a public global product feed.
- Fixed Admin `ResellerSourceCatalogueSync` to call `admin_get_supplier_products(p_offset,p_limit)` with 50-row bounded pages; old no-argument overload was being used and did not use the new bounded RPC. Commit `77b62106b129705ed7943d3cee6e4e7eaa86ccad`. Own source remains Range-paged. Build workflow `52513414832` was in progress at checkpoint.
- No live product sync or data writes were run: sync requires an authenticated Admin session. Next: finish build; in Admin run Reseller Business → Catalogue → `Own + Supplier থেকে পণ্য Sync`; configure pricing and delivery policy; publish selected source snapshots; website signup creates a pending profile, then Admin must bind its Auth user ID and activate it; finally use `পণ্য বরাদ্দ` to enable published products for that reseller. Do not auto-publish or invent prices/delivery defaults.


## Latest UI checkpoint — authenticated Home (2026-12-29)
- Implemented the owner-approved dashboard composition in `BusinessSectorActivity.kt`: branded header, welcome message, four neutral system cards, structural overview chart and five bottom-navigation destinations.
- Home no longer displays sector cards or operational tool lists. Own, Supplier and Reseller tabs route to their existing independent workspace entry points. Admin opens a permission-filtered menu with Global Overview, People & Permissions, Activity & Alerts and Sign out.
- The chart is explicitly described as a structural visual, not sales/revenue data. Do not interpret its decorative lines as live business metrics.
- Commits: `04b315a8f2d69976fc92b6b96d2490b59b9eb40d`, `3a04aa2c808533c02eaf8c8845ca32b125948b29`.
- Status: **CODE UPDATED / NOT VERIFIED**. Testing/build/device verification remains paused by owner instruction.

## Latest UI update — header settings shortcut (2026-12-29)

- `BusinessSectorActivity.kt` now shows a compact gear settings button in the authenticated dashboard header, immediately before the SECURE badge.
- It opens only existing permission-gated Admin destinations and sign-out. No new settings backend or permissions were introduced.
- Commit: `e4f98d7dd373a384148c6d7a43a1e0148b00e656`.
- Build/runtime verification was not run; preserve NOT VERIFIED status.


### Header action rail continuation — 2026-12-29
- Latest UI commit: `6f217463a73076318d410d178f1289fc08beaf7f`.
- `BusinessSectorActivity.kt` now stacks Profile, Settings and Notifications vertically at the top-right corner. Brand column receives the remaining width and a 150dp header height.
- Profile displays authenticated account type from the existing in-memory principal and offers sign-out. Settings reuses the permission-filtered menu. Notifications opens Activity & Alerts only with `VIEW_ACTIVITY`; otherwise it denies access.
- No notification unread count or personal profile fields were fabricated. Build/runtime checks remain paused; status is CODE UPDATED / NOT VERIFIED.


### Compact bottom navigation handoff — 2026-12-29
- Commit `e5a18c8fc7a96ee2435f5e801a617d44c609df06` reduces dashboard dock to 60dp with 12dp side insets, 5dp bottom inset, smaller icons and 34dp dividers. All five existing destinations/actions are preserved.
- No build or runtime checks were run; status CODE UPDATED / NOT VERIFIED.


### Bottom navigation refinement handoff — 2026-12-29
- Latest UI commit: `141fe209f71d88ab390fe5980fc5a9a60d80004f`.
- `BusinessSectorActivity.kt`: dock height is 62dp; padding and dividers are tighter. Home, Own, Supplier, Reseller and Admin now use custom Canvas-drawn outline icons instead of Unicode glyphs.
- Navigation routes and permission gating were preserved. No build/test/runtime checks were run under the owner pause.


## Latest owner architecture directive — complete feature-level independence (2026-12-29)
- Binding rule now applies to every meaningful feature/sub-feature across the app, not only Own/Supplier/Reseller, Header or Bottom Navigation.
- Each feature must own applicable UI, state/lifecycle, validation, domain logic, controller, data contract/repository, configuration, permissions and user-visible states.
- No hidden/circular/unjustified dependency or private cross-feature state/repository/data access. Feature changes, disablement and failures must be contained from unrelated capabilities.
- Shared foundations must remain genuinely neutral. Necessary interactions use narrow documented contracts; sector boundaries remain stricter and backend-enforced.
- Separate files/folders are not proof. Require evidence for dependency direction, data/state ownership, authorization, change isolation and failure containment. Unverified boundaries remain NOT VERIFIED.
- Apply this directive to every future code change and expand docs/INDEPENDENCE_AUDIT.md coverage before marking any feature independent.


## Priority-zero handoff — whole-app independence remediation (2026-12-29)

Do not begin unrelated feature work until whole-app independence is proven. Read docs/INDEPENDENCE_AUDIT.md Section 7 first. The live Supabase project bxffcrmelmrtircrmipp currently has reseller_business but no own_business or supplier_business schema. Own/Supplier and legacy Reseller data still use shared public tables and cross-domain FKs. GlobalOverview directly depends on concrete Own and Supplier repositories. These are confirmed blockers, not hypothetical concerns.

Next agent must continue the additive migration/refactor sequence in TASKS.md: inventory all feature dependencies; remove concrete cross-feature dependencies using narrow contracts; design additive Own/Supplier schemas and isolated RLS/RPCs; preserve and backfill existing records; reconcile IDs, counts, totals and FKs; switch readers/writers only after parity evidence; add architecture/security/failure-isolation tests. Never drop or destructively move legacy data without explicit owner approval. Mark each feature PASS only with evidence; all unknowns remain NOT VERIFIED.

 
## Latest OWN-001 Own Business dashboard UI — 2026-12-30
- Rebuilt the existing Own dashboard view as a scrolling dashboard: branded Own hero, refresh/orders/products actions, four live KPI cards, active/inactive product chart, Own order summary panel and quick-navigation cards.
- Added stock valuation to OwnDashboardSnapshot from the existing Own inventory snapshot; all displayed metrics remain Own-only.
- The order panel uses the existing guarded Own order summary projection. It does not fall back to the global Admin orders endpoint. Stored order total is explicitly not Cash Received or Revenue.
- No database changes. Pending migration 20261229158000 remains unapplied, so order summary may be unavailable until the approval gate is cleared.
- Source is CODE COMPLETE / NOT VERIFIED. No build, test, lint or device checks run under the current owner pause.

## 2026-12-30 — Own Business dashboard continuation checkpoint

- Active source area: `feature/ownbusiness/dashboard`.
- Dashboard now includes six monitoring groups and full paginated Own-only repository aggregation for product, inventory, orders, purchases, operating expenses, customer collections, delivery expenses and customer contacts.
- The view deliberately labels order totals as stored order value, collection totals as actual recorded receipts, and combined ledger spend as a ledger sum that may contain duplicate entries across ledgers.
- Profit/loss, recognized revenue, margin, receivables and cash position remain unavailable until a reconciled backend reporting contract is designed and implemented. Expense categories, low-stock thresholds, budgets, delivery due dates and credit terms are not currently modeled.
- No DB changes; source not compile/test/device verified because the current owner directive pauses verification.
- Next safe task: inspect and implement the canonical Own financial reporting data contract only after verifying order-time sale/cost snapshots, receipt allocation, expense payment state and the migration/isolated-schema plan; do not invent P&L rules or apply destructive production changes.


## Owner's final product directive — 2026-12-30

Owner is non-technical and will not perform coding, file editing, command execution or routine project management. Agent owns implementation, technical choices, relevant documentation, integration and verification work. Do not ask owner to repeat repository facts or choose the next safe task.

The product must include all operational capabilities in `docs/COMPLETE_CAPABILITY_CATALOG.md`, not merely attractive dashboards. Apply `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md` to every screen and interaction. Continue from the actual tracker and repository evidence; preserve main branch, production data, security boundaries and unresolved-policy blocks.

## Production-readiness handoff rule (2026-12-30)

Before implementation, consult docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md for the feature acceptance contract and release gates. Routine local verification is authorized and expected. Never mark a capability accepted without implementation and evidence; never claim production readiness while critical isolation, security, financial, workflow, runtime or recovery gates remain unverified. Production release and destructive production actions remain approval-gated.


## Latest execution checkpoint — initial design token foundation (2026-12-30)

- Latest implementation added `core/design/AdminDesignTokens.kt` and migrated the Own dashboard palette plus Own workspace shell colors to canonical semantic tokens.
- UX-SYS-001 remains PARTIAL CODE COMPLETE / NOT VERIFIED. Continue migrating remaining screens/components in coherent batches; do not claim the design system complete until states, accessibility, responsive layouts, contrast and reduced-motion behavior are implemented and verified.
- Routine verification is authorized by the owner's 2026-12-30 production-readiness directive. This supersedes earlier handoff sentences that paused builds/tests/lint. Run relevant checks and record actual results; production release and destructive production changes remain approval-gated.
- Latest source commits: `80fa3fa2e8d447d2085f89ac63f4018b0e2f58c4`, `c9a23a138fbe19bfecbc31dd8fa29f6ce66abe3a`, `fc4f1322a3166050fa0f6078c47d35ce2e0bac1d`, `252f002a7c3881ad780a48d79291a866eb0c49d6`.
- GitHub Actions debug APK build triggered; verify workflow outcome before recording build success. No production APK publication.


## Design token migration continuation — 2026-12-30

- Token adoption now covers the core shell, sector chooser, Own dashboard/workspace, global overview, People, Activity, Supplier management/catalogue/orders/finance and Reseller workspace shell.
- Remaining UI work is feature-level: reusable component primitives and states, typography/spacing/radius consistency, full dark/light screen support, accessibility/focus/touch semantics, contrast, Bengali/large-number overflow, reduced motion and responsive checks. Do not mark UX-SYS-001 accepted yet.
- CI workflow now executes unit tests, Android lint and debug APK assembly. Latest run must be checked against the final source commit before recording results.


## Feature view palette migration checkpoint — 2026-12-30

- `AdminDesignTokens` is now consumed by the core/shell screens and all current Own, Supplier and Reseller feature views. Targeted duplicated neutral/status RGB literals were checked absent from the migrated views.
- This is only the first visual-system layer. Continue with sector accent usage, typography/spacing/shape tokens, reusable component states, dark/light parity, accessibility and responsive/contrast validation. Keep UX-SYS-001 PARTIAL / NOT VERIFIED.
- Latest source commit for this batch: `5584931510114ada1e3def9116871e5a2747b5be`. CI run pending with unit tests, lint and debug APK assembly enabled.


## CI correction note — 2026-12-30

The first combined unit-test/lint workflow failed at Kotlin compilation in `ResellerPolicyView.kt` due to an `else`-branch spacing defect introduced by the automated color migration. Fixed in `14d47d63098ace3a9d75f87dab1ab0e9b8ea7a32`; latest rerun is queued. Verify all three CI steps before changing UX-SYS-001 from PARTIAL / NOT VERIFIED.

- Exact latest CI rerun: `52714621558` at source commit `14d47d63098ace3a9d75f87dab1ab0e9b8ea7a32`; currently executing unit tests and Android lint. APK assembly remains pending.


## Autonomous development setup — 2026-12-30

- Added docs/AUTONOMOUS_DEVELOPMENT_SYSTEM.md as the factual setup/limits record.
- Enabled a daily Asia/Dhaka ChatGPT continuation task named MM BAZAAR কাজ চালিয়ে যাও. It resumes from repository instructions and handoff; it is a scheduled run, not an always-on daemon.
- Split GitHub Android CI into parallel Unit tests and Android lint jobs. APK assembly/upload is gated on both passing.
- Baseline at setup: commit a43b3c0a997faf006242047013f9e3ca9d0f7925; run 52715250007 failed with 12 unit-test failures. No APK artifact was produced by that run.
- No persistent external coding-agent runner or model API credential is configured. No unattended multi-agent code-writing or automatic main-branch model commits are claimed.
- Immediate next task: investigate and fix the 12 failing tests against current production contracts, then rerun parallel CI and verify APK artifact.

## Owner authorization recorded — 2026-12-30

The owner granted full-scope authority for MM BAZAAR project completion and instructed agents not to request routine permission again. See `docs/OWNER_AUTHORIZATION_AND_EXECUTION_POLICY.md`. The authorization includes required project code, docs, tests, CI, APK packaging, additive production migrations and deployment after safety/verification gates. No new paid services, secret exposure, guessed financial policy or avoidable data loss. Three reseller rules are approved: verified reseller identity for WhatsApp intake; collection Pending Verification until evidence is checked; payout requires Delivered + Reconciled, with no automatic refund/return/deduction absent an explicit rule.

Continue autonomously from the current tracker/checkpoint. Only missing credentials/provider access or genuinely undefined business-policy facts should block their directly dependent capability; proceed with unrelated safe work.


## Owner full-scope authorization reconciliation — 2026-12-30

The owner's explicit full-scope authorization is binding and is recorded in `docs/OWNER_AUTHORIZATION_AND_EXECUTION_POLICY.md`. It supersedes any earlier handoff sentence that requires another approval for routine builds, commits, additive migrations or project deployments. Continue without asking routine permission. Never bypass security, backup/recovery, access controls, no-new-paid-service constraint, data preservation or verification. Do not invent unresolved commercial/accounting rules. The three Reseller intake/collection/payout rules listed in the owner authorization are approved and may be implemented as stated.

## Owner-authorized multi-chat handoff (2026-12-30)

The five-chat collaboration protocol in `docs/MULTI_CHAT_ORCHESTRATION.md` supersedes the older main-only write rule above. Each chat must use its dedicated team branch, claim its work in `TEAM_TASK_BOARD.md`, reserve exact paths in `TEAM_LOCKS.md`, and record handoffs in `TEAM_HANDOFF.md`. Submit changes as PRs to `main`; do not write directly to `main`. Chat 4 owns backend SQL/migrations/RLS/RPC/security; Chats 1–3 own Own/Supplier/Reseller client features; Chat 5 coordinates review and integration. The file ledger is advisory, not a mutex. Five conversations do not run continuously in the background; invoke each chat to make progress. All existing business/security/production safety rules remain binding.


## Supplier continuation handoff — 2026-12-30

- Completed SUP-006 operational reporting continuation. Supplier Management now offers an operational CSV export with per-supplier catalogue/order counts, product identity, active/stock status, catalogue purchase/customer price and delivery-charge fields, and order status/item quantity/courier/tracking references.
- Report uses bounded 50-row pagination, distinguishes unavailable/unauthorized order scope from a zero-order result, omits customer PII and does not infer finance or SLA metrics.
- Exact source files: `app/src/main/java/com/mmbazaar/admin/SupplierManagementActivity.kt`, `app/src/main/java/com/mmbazaar/admin/feature/supplier/domain/SupplierOperationalReportCsv.kt`, `app/src/test/java/com/mmbazaar/admin/feature/supplier/domain/SupplierOperationalReportCsvTest.kt`.
- PR #14 merged by CI automation: `70a97b120c82d24a5da3e09ec3ec45cefb7de874`. Exact-head run `52755071863` passed Unit tests, Android lint and Debug APK build. Retained APK artifact: `18241683475`.
- Branch sync commit: `f8772ad1f71b858fce1085760937365396c18946`; `team/supplier` is 0 behind main and has no file diff.
- Next safe Supplier work: resume only when backend contracts/customer-channel integration are available for immutable checkout snapshots and supplier lifecycle; live ResellHat import additionally needs Admin API-key configuration. SUP-005 COD/adjustments remain blocked by missing schema and unresolved payer/adjustment rules. Do not implement speculative financial or status policy.
- Device/runtime and live-data acceptance remain NOT VERIFIED.

## Supplier overview paging handoff — 2026-12-30

- Supplier landing overview no longer calls unbounded `fetchProducts()` / `fetchQueue()` aggregation paths. It iterates 50-row catalogue and order pages and accumulates summary counts without retaining all rows.
- Supplier order summary remains gated by `MANAGE_ORDERS` and checks that each reported next offset advances.
- Source: `app/src/main/java/com/mmbazaar/admin/SupplierManagementActivity.kt`.
- CODE COMPLETE / NOT VERIFIED. No tests/build/CI or device/runtime verification initiated.
- Continue to treat checkout snapshots, supplier lifecycle status writes, COD/adjustments and live ResellHat import as blocked by their recorded dependencies; do not infer policies or bypass credential configuration.
