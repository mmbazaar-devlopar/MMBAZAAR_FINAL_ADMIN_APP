# AGENT HANDOFF — MM BAZAAR FINAL ADMIN APP

## Current owner execution instruction
The owner has changed the delivery cadence: prioritize writing the complete application code at maximum practical speed. Do not restart broad audits, create repeated plans, send tiny progress reports or run tests/builds/lint/device checks during this phase. Read this checkpoint, resume the active module and implement code.

## Continuation reading order
1. This file: `docs/AGENT_HANDOFF.md`.
2. Active-module section in `PROJECT_STATUS.md`.
3. Relevant active capability in `FEATURE_TRACKER.md).
4. Latest Target `main` commit and only the source files/contracts needed for the next coding task.

A new chat is not a new project. Do not redo completed work or repeat broad audits.

## Repository and backend
- Target: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`.
- Write branch: existing `main` only. No branches, PRs, force pushes or reference-repository writes.
- Final shared Supabase project: `bxffcrmelmrtircrmipp`.
- Preserve RLS, guarded RPCs, secrets, sector boundaries and existing production data.
- No destructive production changes, access lockouts, deployment/release or APK build without explicit approval.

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
- Do not run tests, lint, builds, device checks or APK generation during this code-first phase. Never claim unrun verification.
- Status labels: `CODE IN PROGRESS`, `CODE COMPLETE / NOT VERIFIED`, `BLOCKED`.
- Update tracker/status/handoff only at meaningful module boundaries.

## Completed checkpoint — OWN-001 Dashboard operational slice

Implemented and connected:
- Operational KPIs: total, delivered, open and cancelled orders; active/inactive own products.
- Distinct customer count by non-empty phone number and average/total GMV-style customer order value.
- Order status breakdown, top-five ordered items based on item quantity, recent orders and shareable CSV order report.
- Dashboard is the initial Own Business workspace screen, with refresh and Orders/Products shortcuts.
- Uses the existing authenticated Own Orders and Own Products repositories. No new backend schema or privileged writes.
- Status: operational slice CODE COMPLETE / NOT VERIFIED.
- Financial executive summary is separately BLOCKED pending a confirmed canonical backend summary contract. Do not infer cash, revenue, profit, supplier COD or supplier commission from GMV.

## Completed checkpoint — SUP-001 Supplier Management

Supplier profile CRUD and isolated Supplier Business routing are CODE COMPLETE / NOT VERIFIED. Secure API credential management and supplier-specific configuration remain BLOCKED until a server-side secret/API contract and verified supplier agreements exist.

## Completed checkpoint — SUP-002 Supplier Product Catalogue

Read-only supplier catalogue code is **CODE COMPLETE / NOT VERIFIED**: supplier/category/status/stock filters, metadata search, sorting, HTTPS image previews and CSV sharing. API import/sync and price mutation remain blocked on the secure supplier API contract and approved pricing rules. Legacy ResellHat defaults and auto-repricing were not reused.

## Completed checkpoint — SUP-003 Supplier Orders/Forwarding

Supplier-wise order queue, tracking details, search/status/supplier filters, CSV export and user-initiated WhatsApp order handoff are **CODE COMPLETE / NOT VERIFIED**. It reads canonical per-supplier fulfillment records and does not use the legacy single-supplier table. Supplier status writes and API forwarding remain blocked on approved transition policy and secure API contracts.

## Completed checkpoint — SUP-004 Supplier Earned Profit/Receivable/Remittance

Supplier finance ledger and guarded workflows are **CODE COMPLETE / NOT VERIFIED**. Confirmed Earned Profit is entered from the supplier agreement, actual remittance is recorded separately, partial allocations reduce only selected confirmed receivables, and prepaid delivery expense remains a separate read-only ledger. No commission formula is inferred; Supplier COD is excluded.

## Blocked checkpoint — SUP-005 Supplier COD Settlement/Adjustments

Current live final Supabase project has no supplier COD settlement or supplier settlement adjustment tables/RPCs. Existing `supplier_delivery_expenses` is available under finance RLS and already displayed separately in SUP-004. Delivery payer/advance policy is not confirmed. Do not create COD write paths, settlement adjustments or treat supplier-collected COD as MM BAZAAR Cash Received/Revenue. This capability is **BLOCKED** until the required schema/contract and business policy are approved.

## Completed checkpoint — SUP-006 Supplier operational dashboard

Supplier Business landing view now shows non-financial operational counts: supplier profiles, supplier products, active products, out-of-stock products, supplier-order rows and not-ordered queue count when the current role has order access. Product catalogue and supplier-order screens retain filtered CSV exports. No order GMV, revenue, Cash Received, commission or settlement metric is inferred.

Status: operational overview code **CODE COMPLETE / NOT VERIFIED**. No backend/schema changes.

## Completed checkpoint — CORE-003 Admin people and permissions

Added Admin-only `PeopleManagementActivity` and an authenticated read-only repository:
- Registered customer directory is paginated/searchable and shows account status, loyalty points and contact profile.
- Guest order contacts are paginated/searchable from guest orders.
- Staff directory is paginated/searchable and shows role/active state.
- Role permissions tab renders the existing fail-closed `AdminAccessPolicy` for Admin, Manager, Order Manager and Product Manager.
- Customer rows whose `users.id` matches a `staff.uid` are excluded, preventing Auth-trigger-created staff/customer profile duplicates.
- CSV export is available for loaded/filtered customer, guest-order and staff rows.

Identity writes are intentionally not exposed. Legacy `admin_set_user_blocked` can block a staff user's duplicate customer profile; no safe customer-only block RPC exists. Staff provisioning/activation/role changes lack a safe transactional Auth/staff contract and guarded RPC. The screen is Admin-only, consistent with staff RLS. No Auth, user, staff, RLS or production data mutation.

Status: read-only people/role directory **CODE COMPLETE / NOT VERIFIED**; identity writes **BLOCKED**.

## Next action
Continue CORE-004 activity log and in-app notification read capabilities from the existing audit. Do not implement push delivery or mutable audit-log actions without a verified backend contract.
## Next action
Continue SUP-006 Supplier operational dashboard/reports using catalogue and supplier-order operational projections only. Do not use all-status customer order value as revenue, Cash Received or settlement.
## Next action
Continue SUP-005 Supplier COD Settlement/Delivery Expense. Build safe read-only projections from existing RLS-protected ledgers. Keep COD mutations, settlement adjustments and delivery-payer attribution blocked until a safe Admin RPC and confirmed payer policy exist.
## Owner priority override — Own Business first (2026-12-29)
The owner explicitly corrected the execution order: do not continue Supplier work until Own Business code scope is complete. Supplier implementation is paused. Keep Own Business as the active sector.

## Completed Own Business continuation slice — OWN-006 customer collections pagination
- Extended the existing Own customer collection read contract with offset/limit pagination using PostgREST Range.
- Controller now loads the first 50 rows on refresh and appends subsequent pages without replacing prior rows.
- Finance UI exposes a separate load-more action and reports totals only for rows actually loaded.
- Existing Finance RLS remains the access boundary. Search and CSV export continue to operate on loaded collection rows.
- No payment inference, revenue recognition, sales formula, collection write, delivery-cost allocation or backend mutation was added.
- Status: collection read/search/export/pagination **CODE COMPLETE / NOT VERIFIED**.

## Completed Own Business continuation slice — OWN-006 Sales/Delivery operational overview and Finance Summary
- Own Orders UI reads the canonical `admin_get_orders()` RPC, which returns all Admin-managed `orders.*` rows, not a confirmed Own-only subset. The screen therefore withholds sector Sales/Delivery aggregates until `source`/`order_source` values have an approved Own/Supplier/Reseller mapping.
- Order details and CSV expose raw source attribution; do not assume returned rows belong to Own Business.
- Finance UI shows loaded Own customer collection and expense ledger totals separately, explicitly not Profit or Cash Balance.
- Customer collections remain read-only under Finance RLS with pagination, search and CSV export.
- Changed OwnOrdersView.kt and OwnFinanceView.kt. No database/schema/policy changes.
- Status: read-only operational projections CODE COMPLETE / NOT VERIFIED. True sales recognition, payment verification/reconciliation, courier/tracking, delivery workflow and delivery-cost ownership remain BLOCKED on canonical backend contracts and explicit business rules.

## Completed Own Business continuation slice — OWN-006 courier metadata projection
- Confirmed the live `admin_get_orders()` function returns `SETOF orders`, so the projection includes the canonical `delivery_zone` and `courier_info` columns.
- Extended `OwnOrder` and `SupabaseOwnOrderRepository` to map delivery zone and arbitrary saved courier metadata without assuming provider-specific key names.
- Extended the same read model with existing `refund_status` and `refund_reason` columns; order detail and CSV show these fields without enabling refund processing or changing financial records.
- Own Orders summary now counts orders with courier metadata and tracking-reference-like keys. Read-only order detail and CSV include the saved metadata.
- Current live order data has no courier_info keys, so the interface reports no saved courier metadata rather than inventing a courier/tracking value.
- Existing `refund_status` and `refund_reason` are mapped and shown read-only. No refund workflow or financial mutation is enabled.
- Changed `OwnOrderContracts.kt`, `SupabaseOwnOrderRepository.kt`, `OwnOrdersView.kt`. No database/schema/policy change.
- Status: courier metadata read/display **CODE COMPLETE / NOT VERIFIED**. Courier booking, status mutation and delivery-cost attribution remain blocked on explicit business rules and guarded write contracts.

## Active module — OWN-006 Sales, Collections and Delivery
Continue remaining unblocked Own Business code only. Do not invent accounting recognition, payment settlement, courier booking/status transitions or delivery-cost payer rules. Complete the remaining approved Own Business scope before resuming Supplier work. Supplier remains paused.
