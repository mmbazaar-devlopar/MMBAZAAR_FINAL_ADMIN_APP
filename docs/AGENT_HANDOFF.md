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

## Active checkpoint — SUP-004 Supplier Earned Profit/Receivable/Remittance

Implemented:
- New Supplier Finance domain, finance repository and screen, wired through `AdminApplication` and Supplier Business navigation.
- Reads `supplier_earned_profit`, `supplier_remittances`, `supplier_remittance_allocations` and `supplier_delivery_expenses` under their existing finance RLS policies.
- Shows confirmed Earned Profit, actual Cash Received/Remittance, outstanding Supplier Receivable, unallocated remittance and prepaid delivery expenses as separate totals and records.
- Lists only Delivered/Completed order-item candidates whose order-time `supplierId` exactly matches a supplier with `business_rules_status='configured'`; no fallback to current catalogue ownership for financial confirmation.
- Earned Profit confirmation requires the operator to enter the supplier-agreement commission basis and amount, with optional rate. The guarded RPC rechecks Delivered status, item supplier ownership, configured agreement and duplicate item confirmation. No formula or commission rate is calculated by the app.
- Actual remittance is recorded through `admin_record_supplier_remittance`. It remains unallocated until an explicit selection is made.
- Partial remittance allocation uses `admin_allocate_supplier_remittance`; backend enforces same supplier, confirmed due status, and remaining remittance/receivable amounts.
- Supplier COD is excluded. Delivery expenses remain a separate read-only ledger.

Status: finance ledger and guarded confirmation/remittance/allocation workflows **CODE COMPLETE / NOT VERIFIED**. No schema, RLS, migration, policy or production data changes. No tests/builds run under the owner code-first instruction.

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

## Active module — OWN-006 Sales, Collections and Delivery
Continue only safe Own Business code. Sales recognition, payment settlement, delivery expense/payer and delivery workflow remain blocked until a canonical backend contract and explicit business rules exist. Next inspect/implement any other already-authorized Own-only read capability in this module without inferring revenue or delivery cost. Do not resume Supplier work until the owner-approved Own Business scope is code complete.
