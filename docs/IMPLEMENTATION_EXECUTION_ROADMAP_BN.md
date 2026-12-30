# MM BAZAAR ADMIN APP — IMPLEMENTATION EXECUTION ROADMAP

**Version:** 1.0  
**Date:** 2026-12-30  
**Execution branch:** `main` only  
**Execution mode:** CODE ONLY — no tests, builds, checks, audits or CI during this phase.

## 1. এই রোডম্যাপের কাজ

এই নথি বলে দেবে: কী বানাতে হবে, কোন নথি দেখে বানাতে হবে, কোন ক্রমে বানাতে হবে, বর্তমান code-এর সঙ্গে কীভাবে মিলিয়ে অসমাপ্ত অংশ ধরতে হবে এবং নতুন UI কী specification অনুসারে লিখতে হবে। এটি generic idea list নয়; এটি implementation-এর কাজের ক্রম।

**Primary goal:** সম্পূর্ণ MM BAZAAR Admin App-এর প্রয়োজনীয় implementation code শেষ করা। Feature Catalog হলো scope-এর master list; Roadmap হলো কাজের ক্রম; UI/UX documents হলো screen ও interaction-এর design source; বর্তমান source code হলো ইতিমধ্যে কী লেখা আছে তার বাস্তব প্রমাণ; Progress & Handoff হলো কোথা থেকে পরের কাজ শুরু হবে তার checkpoint।

## 2. Agent কোন জিনিস দেখে কাজ করবে

প্রতিটি feature-এর জন্য agent এই চারটি জিনিস মিলিয়ে code লিখবে:

1. **কী কী feature দরকার:** `docs/MASTER_FEATURE_CATALOG_BN.md` এবং `docs/COMPLETE_ADMIN_APP_FEATURE_ROADMAP_BN.md`। Catalog-এর section/item ID (যেমন 3.1, 8.6, 10.8) feature scope-এর reference।
2. **কোন কাজ আগে/পরে:** এই নথির Phase ও Work Package এবং `docs/IMPLEMENTATION_BACKLOG_AND_ACCEPTANCE_BN.md`-এর Epic ID (E01–E16)। পুরোনো E00 discovery/verification কাজ বর্তমান coding-only phase-এ পুনরায় শুরু করা যাবে না।
3. **কেমন UI হবে:** `docs/NEXT_GENERATION_UI_UX_AND_DESIGN_SYSTEM_BN.md` এবং `docs/UI_EXPERIENCE_INNOVATION_AND_EXECUTION_STANDARD_BN.md`; responsive behaviour-এর জন্য `docs/PLATFORM_AND_RESPONSIVE_EXPERIENCE_BN.md`।
4. **কী ইতিমধ্যে লেখা আছে:** সংশ্লিষ্ট বর্তমান Kotlin/Android source, Supabase migration/RPC/RLS বা Edge Function। কেবল পরবর্তী task-এর প্রয়োজনীয় ফাইলগুলো পড়বে। বিদ্যমান implementation থাকলে সেটি পুনরায় বানাবে না; missing বা incomplete অংশ যোগ করবে।

Feature-কে complete বলা হবে যখন catalog-এর সংশ্লিষ্ট code scope বাস্তবায়িত হয়েছে এবং progress record-এ files ও remaining scope লেখা হয়েছে। এই phase-এ কোনো test/check হবে না, তাই `CODE_WRITTEN_NOT_TESTED` ছাড়া tested/verified/production-ready দাবি করা যাবে না।

## 3. Feature gap কীভাবে নির্ধারণ হবে — test ছাড়াই

প্রতিটি feature শুরু করার সময় ছোট একটি **Source-to-Scope Map** তৈরি করতে হবে:

| Catalog / Epic reference | Required behaviour | Existing source file(s) | Missing code | Action |
|---|---|---|---|---|
| Example: 8.6 / E06 | Valid order state transition | relevant domain/controller/repository | missing transition guard | implement only missing part |

নিয়ম:
- Catalog-এর প্রতিটি relevant bullet-কে source code-এর সঙ্গে map করবে।
- Code symbol/file না পাওয়া গেলে সেটিকে `NOT_FOUND_IN_INSPECTED_SOURCE` বলবে; repository-wide absence দাবি করবে না, যদি পুরো relevant scope দেখা না হয়।
- Source-এ আংশিক logic থাকলে missing behaviour লিখবে; পুরো feature rewrite নয়।
- শুধু UI placeholder থাকলে backend/domain behaviour সম্পন্ন ধরে নেওয়া যাবে না। শুধু backend function থাকলে UI সম্পন্ন ধরে নেওয়া যাবে না।
- Business rule অনির্ধারিত হলে সেই অংশ `BLOCKED_BY_BUSINESS_RULE`; অন্য স্বাধীন sub-feature চালিয়ে যাবে।
- Dashboard-এর calculation/query/UI read-only থাকবে; explicit user approval ছাড়া পরিবর্তন নয়।
- কোনো test, build, lint, compile, static analysis, CI বা runtime check চালানো যাবে না।

প্রতিটি Work Package শেষ হলে progress file-এ Source-to-Scope Map-এর সংক্ষিপ্ত ফল, লেখা code, বাকি code ও পরবর্তী task লিখবে। আলাদা বিশাল audit report তৈরি করবে না।

## 4. Implementation roadmap — dependency order

### Phase A — Shared Admin Foundation and New UI System (E01, E02)
**Scope references:** Catalog 1, 20, 21, 22, 23, 24, 25; UI/UX documents sections 3–10।

- App shell, sector switcher, role-aware navigation and workspace context.
- Design tokens, typography, spacing, colour roles, elevation, shape, density and motion tokens.
- Reusable UI primitives: buttons, fields, selectors, tables/lists, cards, status badges, dialogs, bottom sheets, banners, snackbars, empty/loading/error/permission states, timeline and approval cards.
- Global search/command surface, notifications, task/approval tray and contextual actions.
- Authentication/session presentation and permission-aware navigation, preserving current security architecture.
- Consistent navigation, deep links/back behaviour, state restoration and form draft handling.

**UI direction:** premium, calm, high-clarity Business Command Interface; not a generic admin template. Implement role-aware cockpit and contextual workspaces. Use compact, information-dense desktop/tablet layouts and focused mobile layouts. Avoid decorative effects that slow task completion.

### Phase B — Product, Catalog, Supplier and Procurement (E03, E04)
**Scope references:** Catalog 3, 4, 5, 6; Roadmap Phase 2.

- Product master, SKU/variant, category/attribute, media, product lifecycle and price data.
- Supplier profile, verification, documents, contacts, terms, scorecard and dispute history.
- Requisition, RFQ, quote comparison, PO lifecycle, receiving/GRN, QC, invoice matching, discrepancy and supplier return.
- Sector-specific catalogue visibility and ownership.

### Phase C — Warehouse and Inventory (E05)
**Scope references:** Catalog 7; Roadmap Phase 2.

- Warehouse/location, stock state, immutable movement model and stock ledger interfaces.
- Receiving/put-away, transfer, pick/pack, reservation/release, count/recount, adjustment, damage/quarantine and reorder workflow.
- Clear inventory activity timeline and linked order/PO references.

### Phase D — Independent Order Management (E06) — highest priority core domain
**Scope references:** Catalog 8; Roadmap Phase 3.

- Separate sector-specific order policies and lifecycle ownership for Own Business, Supplier and Reseller.
- Order intake, immutable line snapshots, unique IDs, source/channel attribution and duplicate-safe request contracts.
- State machine, transition guards, assignment, confirmation, reservation, split shipment, packing, dispatch, delivery, failure, cancellation and recovery workflows.
- Order timeline, linked payment/stock/shipment/return/ticket records and exception queues.
- Independent feature contracts; no direct cross-feature table mutation or hidden coupling.

### Phase E — Payment, Delivery, Returns and Settlement (E07, E08)
**Scope references:** Catalog 12, 13, 14; Roadmap Phase 4.

- Payment attempt/verification, allocation, COD, reconciliation, mismatch/dispute and refund records.
- Courier adapter contracts, shipment/tracking, delivery attempts, failed delivery and RTO.
- RMA, inspection, restock/quarantine, replacement, refund and linked accounting adjustments.
- Provider-specific integration code only where credentials/contracts are available; otherwise implement adapter boundary and explicit configuration surface, not fake integration success.

### Phase F — Reseller Business (E09)
**Scope references:** Catalog 10 and relevant 11, 12, 14, 15; Roadmap Phase 5.

- Reseller application, profile, eligibility, approval, status and policy acceptance.
- MM BAZAAR base price, allowed margin model, effective price snapshot and customer quote.
- Own-channel order intake and immutable reseller attribution.
- Margin eligibility, reversal for cancellation/return, settlement batch, payout approval and statement.
- Reseller data isolation and own-order visibility.

### Phase G — Customer, Support and Finance (E10, E11)
**Scope references:** Catalog 9, 15, 17; Roadmap Phase 6.

- Customer identity/profile, addresses, consent, history, notes, tickets, SLA and escalation.
- Finance records, expenses, payable/receivable, ledger views, journals, reconciliation, reports and period workflow.
- Keep sector cost centres and inter-sector records distinguishable. Do not invent accounting, tax or approval policy.

### Phase H — Marketing, Reporting and Automation (E12, E13, E14)
**Scope references:** Catalog 18, 19, 20, 21, 23; Roadmap Phase 7.

- Campaign, coupon, attribution, communication and retention operations.
- KPI/report pages with definitions, filters, drill-down and export surfaces.
- Integration hub, notification rules, scheduled jobs and human-approved automation.
- Existing Dashboard calculations remain unchanged unless explicitly approved. New reporting screens must not silently alter existing dashboard numbers.

### Phase I — Advanced Intelligence and Admin Operations (E15, E16 plus Catalog 24–27)
**Scope references:** Catalog 24–27; AI and Business Digital Twin specifications.

- Security/privacy administration, audit explorer, access review, operational observability and data lifecycle surfaces.
- AI assistance, decision intelligence and business digital twin only after source operational workflows and permission boundaries are implemented.
- AI remains permission-scoped and approval-controlled; no direct unrestricted database writes.
- Advanced capabilities explicitly labelled later-stage must not delay core operational Admin completion.

## 5. New UI design and code implementation standard

UI source of truth:
- `NEXT_GENERATION_UI_UX_AND_DESIGN_SYSTEM_BN.md`: global shell, information architecture, sector switcher, role cockpits, contextual workspace, design language and component inventory.
- `UI_EXPERIENCE_INNOVATION_AND_EXECUTION_STANDARD_BN.md`: Command, Workbench, Flow, Insight and Review modes; Universal Command Surface, Context Rail, Impact Preview, Exception-first Queue, Explainable Metric, Timeline/Change Diff and Safe Undo/Recovery.
- `PLATFORM_AND_RESPONSIVE_EXPERIENCE_BN.md`: Android phone/tablet behaviour and future responsive Web Admin target.

Implementation rules:
1. Before coding a new screen, read only the relevant UI spec sections and identify its user role, sector, primary task, key data, actions and failure/empty/loading states.
2. Reuse/extend existing design tokens and components. Do not create one-off visual styles for every screen.
3. The current repo has a native Kotlin Android app using Views in inspected code. Write Android UI in the current stack unless a later explicit architecture decision changes it. Do not pretend Compose or Web Admin already exists.
4. Android phone: focused task flow, readable cards/lists, touch-safe actions, bottom sheets only when appropriate.
5. Android tablet: adaptive navigation, master-detail and split workspace where useful.
6. Future Web Admin: desktop sidebar/command bar, dense tables, multi-panel workspace and responsive mobile/tablet layouts; implement only as a separately scoped client when that codebase/stack is established. Do not mix web code into Android module.
7. Every screen must include loading, empty, error, stale/offline and permission-denied states where applicable. Preserve entered form data on recoverable failure.
8. Money, stock, refund, payout, permission and destructive actions need impact preview, clear consequence and approval/reason controls according to policy.
9. Bangla and English text must wrap cleanly; avoid fixed heights that clip labels. Respect font scaling and accessibility labels.
10. Dashboard is an exception: do not redesign or change existing dashboard calculations/UI without explicit approval. New role cockpit surfaces may be added separately without changing existing dashboard behaviour.

## 6. Three-sector implementation matrix

| Domain | Own Business | Supplier | Reseller |
|---|---|---|---|
| Workspace/access | own-business scope | supplier operations scope | reseller operations scope |
| Catalogue | owned/approved products | supplier product/offer mapping | eligible MM BAZAAR catalogue and price |
| Orders | own-channel orders | supplier fulfilment/procurement orders | reseller-attributed customer orders |
| Inventory | owned stock and movements | received/committed supplier quantities as policy permits | no assumed stock ownership; follow approved fulfilment model |
| Finance | sales, cost, expense and profit | payable, invoice and supplier settlement | base price, reseller margin and payout/settlement |
| Reports | own-business KPIs | supplier performance/procurement | reseller sales, margin and settlement |

Do not merge ledgers or erase ownership/source attribution in consolidated views.

## 7. Feature completion register

The Master Feature Catalog contains sections 0–30 and the implementation backlog contains E00–E16. Existing source presence is not equivalent to completion. The agent must update this register incrementally while coding, not run a separate audit.

| Work package | Catalog references | Epic | Status at roadmap creation |
|---|---|---|---|
| Shared foundation and UI system | 0, 1, 20–25 | E01, E02 | `IN_PROGRESS / source mapping pending` |
| Product and catalog | 3, 4 | E03 | `IN_PROGRESS / source mapping pending` |
| Supplier and procurement | 5, 6 | E04 | `IN_PROGRESS / source mapping pending` |
| Warehouse and inventory | 7 | E05 | `IN_PROGRESS / source mapping pending` |
| Independent OMS | 8 | E06 | `IN_PROGRESS / source mapping pending` |
| Payment and COD | 12 | E07 | `IN_PROGRESS / source mapping pending` |
| Delivery and returns | 13, 14 | E08 | `IN_PROGRESS / source mapping pending` |
| Reseller operations | 10, 11 | E09 | `IN_PROGRESS / source mapping pending` |
| CRM and support | 9, 17 | E10 | `IN_PROGRESS / source mapping pending` |
| Finance and accounting | 15 | E11 | `IN_PROGRESS / source mapping pending` |
| Marketing and growth | 18 | E12 | `IN_PROGRESS / source mapping pending` |
| Reports and analytics | 2, 19 | E13 | `IN_PROGRESS / source mapping pending; existing dashboard protected` |
| Integrations and automation | 20, 21, 23 | E14 | `IN_PROGRESS / source mapping pending` |
| Platform security and operations | 22, 24, 25, 26 | E15 | `IN_PROGRESS / source mapping pending` |
| Advanced intelligence | 27 | E16 | `DEFERRED until core Admin workflows are coded` |

এই status গুলো current implementation-এর verified completion দাবি করে না। পরবর্তী agent সংশ্লিষ্ট কাজ ধরার সময় শুধু প্রয়োজনীয় source দেখে register আপডেট করবে।

## 8. Immediate execution order

1. Start with **Phase A — Shared Admin Foundation and New UI System**, but preserve existing authentication, session, security and navigation code. Implement the missing shared UI foundation rather than replacing existing screens wholesale.
2. Continue Phase B and C to establish catalogue, supplier/procurement and inventory capabilities.
3. Implement Phase D independent OMS as the core operational engine.
4. Continue Phase E and F for payment/delivery/returns and reseller operations.
5. Complete Phase G and H for customer, support, finance, marketing and reporting.
6. Finish Phase I and advanced intelligence only after the core Admin workflows have code.

If the latest progress checkpoint already shows a specific active Work Package, resume that exact package instead of jumping back to Phase A.

## 9. Agent session output

At the end of each coding session, update `docs/WORK_PROGRESS_AND_HANDOFF_BN.md` with:
- Phase / Work Package / Epic / Catalog IDs touched.
- Source files read and files created/changed.
- Code implemented, mapped to required behaviours.
- Remaining feature bullets, not vague phrases such as “more work needed”.
- One next coding task.
- Status: `IN_PROGRESS`, `CODE_WRITTEN_NOT_TESTED` or `BLOCKED_BY_BUSINESS_RULE`.
- Explicit note: tests/checks/build/CI not run per user instruction.

## 10. Non-negotiable execution restrictions

- Only `main`; no other branch.
- No tests, checks, builds, compile, lint, static analysis, CI, runtime verification, deployment verification or repeat audit.
- Do not modify existing Dashboard calculations, queries or UI without explicit user approval.
- Do not claim tests passed or code verified.
- Do not mark a feature complete merely because a screen or placeholder exists.
- Do not invent business/financial policies or fake external integrations.
- Keep writing implementation code until the required Admin App scope is coded.
