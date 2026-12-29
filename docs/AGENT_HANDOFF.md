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

## Active checkpoint — SUP-002 Supplier Product Catalogue

Implemented in `SupplierCatalogActivity.kt`:
- Supplier/category/active-state/stock filters, metadata search and product sorting.
- Supplier names resolved through the existing authenticated supplier profile repository.
- HTTPS-only image previews with bounded downloads and no redirect following.
- CSV sharing of the currently filtered catalogue.
- Separate supplier product prices and stock; removed the unapproved selling-minus-purchase margin projection.
- Read-only product source remains the existing `admin_get_supplier_products` RPC through the shared authenticated gateway.

Live backend contract observed: `public.admin_get_supplier_products()` calls a SECURITY DEFINER implementation that checks `private.can_manage_products()` and returns only products whose `supplier_id <> 'own'`. No schema, policy, data or migration change was made.

Status: read-only catalogue code **CODE COMPLETE / NOT VERIFIED**. Supplier API import/sync and price mutation remain **BLOCKED** because there is no client-safe supplier credential contract or approved guarded supplier-product write/sync RPC; legacy ResellHat stock defaults and automatic price formulas are explicitly not reused.

## Next action
Continue SUP-003 Supplier Orders/Forwarding. Implement the safe read-only supplier-order tracking slice from existing backend contracts; keep forwarding/status writes blocked unless their owner, supplier contract and guarded RPC are confirmed. Do not restart the source audit or invent supplier business rules.
## Next action
SUP-001 safe profile-management code is complete. The remaining credential/API execution path is blocked until an approved server-side secret/API contract exists. Continue with the next independently ready capability; do not invent supplier credentials, commission or settlement behavior.
