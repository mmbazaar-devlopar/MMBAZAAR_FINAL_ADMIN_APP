# MM BAZAAR — Complete Business Capability Catalog

**Status:** Binding scope inventory, 2026-12-30. This is a scope inventory, not a claim that every item is implemented. Track each capability with canonical owner and evidence in FEATURE_TRACKER.md.

## 1. Shared platform and administration (neutral infrastructure only)
- Secure sign-in, session refresh/expiry, sign-out, account recovery and supported biometric gate.
- Admin/staff profiles, onboarding/offboarding, role and permission matrix, least-privilege access.
- Workspace selection, sector-scoped navigation, permission-aware menus and deep links.
- Authorized global search and sector-local search.
- Notification center, alert rules, read/unread state, delivery preferences and history.
- Activity/audit explorer with actor, action, entity, timestamp, before/after summary and correlation ID.
- App settings, language, timezone, date/currency formatting, accessibility and appearance preferences.
- Secure file/image upload, storage paths, previews, validation and retention.
- Import/export center, supported CSV/XLSX/PDF exports, job history and access control.
- System/integration health, sync jobs, retry queue, diagnostics and operational status.
- Help, policy/document links, version/build information and support diagnostics.
- Backup/restore strategy, retention, archival and disaster-recovery runbooks.
- Safe feature availability and maintenance states.

## 2. Own Business
### Dashboard and planning
- Live operational dashboard; product/category/variant/stock/purchase/order/delivery/customer summaries.
- KPI definitions, trends, comparisons, drill-through and operational alerts.
- Low/out-of-stock, stale inventory, pending purchase, overdue delivery and exception alerts.
- Budget/target tracking only after approved definitions and data contracts.
### Catalogue and merchandising
- Product create/edit/archive/activation, SKU/barcode, category/subcategory, brand, tags and attributes.
- Variants/options, units, bundles where supported, images/media, descriptions and storefront fields.
- Cost/selling-price history, scheduled price changes and validation.
- Product visibility/channel availability, featured status and publishing.
- Bulk import/export, duplicate detection, image validation and change history.
### Inventory and procurement
- Warehouse/location/bin model where needed; stock on hand, reserved, available and damaged/quarantined.
- Append-only stock movements, opening balance, receipts, issues, transfers, adjustments and reasons.
- Reorder thresholds, stock alerts, stocktake/cycle counts and discrepancy approval.
- Vendor directory, purchase orders, goods receipt, invoices, returns and vendor payable where policy exists.
- Landed cost and valuation only under an approved accounting method.
- Batch/lot/serial/expiry tracking where product type requires it.
### Orders, customers and fulfilment
- Order intake, ownership attribution, immutable item/price snapshots and duplicate prevention.
- Order lifecycle, status history, assignment, notes, tags, cancellation/return/refund under approved rules.
- Customer directory, contact/address history, consent/preferences, support notes and order history.
- Picking, packing, dispatch, courier assignment, tracking, delivery proof and failed-delivery exceptions.
- Approved customer communications and templates.
- Customer collection, payment verification and reconciliation with references/evidence.
### Own finance and reporting
- Customer receipt ledger, payment methods, refunds and adjustments as separate governed records.
- Purchase spend, operating/delivery expenses, cash/bank accounts and transfers where approved.
- Vendor payable and customer receivable only with verified contracts.
- Revenue, COGS, gross/net profit, cash flow and balance only after approved accounting definitions and reconciled source data.
- Period close, reconciliation, audit and applicable tax/VAT reporting when approved.
- Sales, product, stock, purchase, delivery, customer and finance reports/exports.

## 3. Supplier Business
### Supplier network and integration
- Supplier profiles, contacts, agreements, service areas, status and documents.
- Provider/API connection configuration, server-side credential vault, scopes, health and rotation.
- Provider adapters, pagination, rate limits, retry/backoff, idempotency and sync scheduling.
- Catalogue sync logs, mapping, duplicate handling, provenance, conflict resolution and activation.
- Supplier performance/SLA trends only from reliable evidence.
### Catalogue, pricing and delivery
- Source product identity, variants, images, availability and source update history.
- Supplier-specific catalogue filters and Admin activation.
- Configured percentage uplift and immutable source-cost/uplift/customer-price snapshots.
- Per-product delivery-charge setup and immutable order-time snapshots.
- Price/availability alerts and safe resync/reconciliation.
### Orders and fulfilment handoff
- Supplier-owned order attribution and isolated queue.
- Supplier acceptance, rejection, handoff, dispatch, delivery and proof only with approved evidence contract.
- WhatsApp/supplier-app handoff, template, recipient validation, send log and retry state.
- Supplier references, courier/tracking metadata and exception queue.
- Customer support/escalation and supplier dispute records.
### Supplier finance
- Supplier COD visibility as supplier-held money, never MM BAZAAR cash.
- Contract-confirmed earned profit/commission, receivable, actual remittance and partial allocation.
- bKash, Nagad and cash remittance with reference, evidence, actor and reconciliation.
- Supplier delivery expense and approved deductions/adjustments as separate ledger events.
- Aging, overdue remittance, statements, disputes, reconciliation and audit reports.
- Never invent commission basis, due event, refund reversal or deductions.

## 4. Reseller Business
### Partner lifecycle
- Application, identity/contact, verification, approval, activation, suspension and rejection.
- Auth binding, profile history, notes, documents and communication history.
- Segmentation, performance and risk flags only where defined and lawful.
### Catalogue and policy
- Own/Supplier source snapshots with provenance and revision history.
- Product eligibility/assignment per reseller and publication controls.
- Fixed MM BAZAAR base price; reseller margin within approved min/max/scope.
- Effective customer price and delivery policy snapshots; reseller cannot change base price.
- Bulk eligibility assignment, policy reconciliation and stale-source alerts.
- Payout eligibility policy with server-side enforcement and explicit reasons.
### Orders and customer operations
- Reseller-channel order intake, authenticated identity, idempotency and immutable base-price/margin snapshots.
- Separate queue, detail, assignment, status history and exceptions.
- Approved MM BAZAAR fulfilment and customer collection workflows.
- Customer contact/history scoped by approved policy.
- WhatsApp intake only after sender identity and order verification rules are approved.
- Returns, cancellations, refunds and deductions only after approved allocation rules.
### Reseller finance
- Customer collection, MM BAZAAR base-price entitlement and reseller payable/margin as distinct records.
- Payout eligibility, payout batches, bKash/Nagad/cash records, references and reconciliation.
- Partial payout, carry-forward, dispute and adjustment only when approved.
- Statements, aging, payout history and audit reports.

## 5. Cross-ecosystem integration
- Shared product identity/provenance through versioned narrow contracts.
- Storefront catalogue and price/availability projections safe for public clients.
- Order routing by trusted line-level ownership, not display labels or client claims.
- Idempotent User App/Website/Reseller App/Website order intake.
- Event/notification delivery with retry, deduplication and exception visibility.
- Integration health, schema version and compatibility monitoring.
- Authorized consolidated overview with sector drilldown and financial separation.

## 6. Universal operational requirements
For every relevant capability: create/read/update/archive rules; validation; authorization; audit trail; search/filter/sort; bounded pagination; import/export; loading/empty/error/offline/success states; retry/idempotency; concurrency/conflict handling; actor/timestamp; accessibility; tests; documentation; monitoring and support diagnostics.

## 7. Explicit non-goals until approved
Do not invent financial formulas, tax/VAT rules, supplier commission basis, supplier COD ownership transfer, delivery payer, mixed-basket allocation, reseller deductions, refund/return allocation, payout timing, provider API contracts or destructive legacy-data migration. Block only dependent capabilities; continue unrelated safe work.

## 8. Mandatory workspace navigation and end-to-end lifecycle coverage

The following navigation map is part of the product scope. A destination may be hidden only when the authenticated role lacks permission; it must not be omitted merely because the first implementation is incomplete.

### 8.1 Main Admin and neutral platform
- Global Overview (authorized aggregates only, with separate Own/Supplier/Reseller breakdowns).
- People, staff, roles and permissions.
- Audit and activity history.
- Notifications and operational alerts.
- Global search and system settings.
- Integrations and system health.
- Import/export jobs and support diagnostics.

### 8.2 Own Business workspace
- Dashboard.
- Products, categories, variants and media.
- Inventory, movements, stocktake and adjustments.
- Purchases, vendors and receiving.
- Orders, customers and order history.
- Sales, collections and delivery.
- Expenses, refunds and adjustments.
- Finance, reconciliation and reports.
- Own settings and permissions.

Required lifecycle: Own product/catalogue → purchase/receiving → append-only inventory movement → verified Own-attributed customer order → fulfilment/delivery → actual customer receipt → expense/refund/adjustment records → reconciled reports. Ownership must be proven at order-item level. A mixed or unclassified basket is excluded from Own workflows until a trusted line-level allocation contract exists.

### 8.3 Supplier Business workspace
- Dashboard.
- Suppliers and agreements.
- API connections, credentials status and sync operations.
- Supplier catalogue and provenance.
- Pricing uplift and product-specific delivery charges.
- Supplier orders and handoff queue.
- Acceptance, dispatch, delivery evidence and exceptions.
- Supplier finance, receivables, remittances and reconciliation.
- Reports and Supplier settings.

Required lifecycle: supplier onboarding/API connection → catalogue sync with immutable source identity → configured uplift and per-product delivery charge → supplier-owned order intake → handoff → separately confirmed acceptance/dispatch/delivery → earned commission only under the agreed due condition → supplier receivable → matched actual remittance → reconciliation and reports. Supplier-held customer COD is never MM BAZAAR cash or revenue.

### 8.4 Reseller Business workspace
- Dashboard.
- Resellers, applications and approval.
- Source catalogue and product eligibility.
- Pricing and margin policies.
- Delivery settings and payout eligibility settings.
- Reseller orders and channel intake.
- Fulfilment and delivery.
- Customer collections.
- Reseller payables and payouts.
- Reconciliation, reports and Reseller settings.

Required lifecycle: reseller application/identity binding → approval/activation → Own/Supplier source-product eligibility → authoritative base/supply price and configured margin → published reseller catalogue → authenticated reseller order intake → MM BAZAAR fulfilment and customer collection → policy-qualified reseller payable → actual payout → reconciliation and reports. Reseller cannot alter MM BAZAAR's base price. Reseller margin is not MM BAZAAR revenue.

### 8.5 Cross-model and channel contracts
- Own and Supplier orders from the User App/Website must be routed using trusted line-level ownership and versioned backend contracts.
- Reseller orders from Reseller App/Website or approved WhatsApp intake remain in the Reseller queue, even when their source products originate in Own or Supplier.
- Product provenance and order-operating model are separate identifiers.
- Mixed baskets require an explicit server-side split/allocation contract; never infer from names or client-supplied sector labels.
- Every intake path must support stable IDs, idempotency, schema version, validation, audit, safe retry and visible exceptions.
- Global reporting may aggregate only with explicit authorization and separately identifiable sector totals.

## 9. Canonical ownership and completion rules

- Every capability and meaningful sub-capability has exactly one canonical owner: Core, Own, Supplier, Reseller or a named integration boundary.
- Every user-visible action must execute a real authorized operation, navigate to a real screen, or be visibly disabled with the reason. No silent no-op, demo-only data or fabricated metric.
- Every relevant workflow must include validation, permission enforcement, loading/empty/error/offline/success/retry states, audit, bounded pagination, search/filter/sort and export where appropriate.
- Financially material writes must be server-validated, idempotent where retries are possible, auditable and corrected through traceable reversal/adjustment rather than destructive editing.
- A module cannot be accepted based only on a screen, CRUD form, source file or migration file. Require end-to-end workflow and evidence.
- The uploaded owner roadmap `MM_BAZAAR_3_BUSINESS_MODELS_ROADMAP.md` is the detailed business-flow reference. This catalog translates its required capabilities into the product-wide inventory; the roadmap's isolation, financial and unresolved-policy constraints remain binding.

