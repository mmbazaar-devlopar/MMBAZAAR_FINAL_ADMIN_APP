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
