# MM BAZAAR Admin App — Implementation Epics, Backlog & Acceptance Gates

**Version:** 1.0 | **Purpose:** Turn the Master Feature Catalog into executable, testable work.

## 1. Backlog structure

Hierarchy: Product Goal → Epic → Capability → Feature → User Story → Acceptance Criteria → Test Case → Release Evidence.

প্রতিটি item-এ রাখুন:
- ID, title, business outcome, sector, owner, priority (P0–P3)।
- User roles, preconditions, happy path, alternate/failure path।
- Data read/write, source of truth, API/event dependencies।
- Permission, audit event, privacy classification।
- Acceptance criteria, unit/integration/E2E/security tests।
- Device classes, analytics/monitoring, rollback।
- Status, blocker, estimate, evidence and decision reference।

Priority:
- P0: data/security/money/order integrity or launch blocker।
- P1: core business operation।
- P2: efficiency/analytics and quality-of-life।
- P3: advanced/scale/AI capabilities.

## 2. Epics and work packages

### E00 — Discovery, legacy audit & business validation (P0)
- E00.1 Repository and application inventory.
- E00.2 Existing Admin App workflow and order-page inspection.
- E00.3 Verify User App and Website repository boundaries.
- E00.4 Existing database schema, API, auth and integration inventory.
- E00.5 A–Z Business Roadmap to current implementation traceability matrix.
- E00.6 Confirm actual sector ownership, product source, stock ownership and financial policies.
- E00.7 Identify dashboard formula and data lineage; audit only, no change without approval.
**Acceptance:** verified current-state map; unknowns labelled; no assumption presented as fact.

### E01 — Product foundation & design system (P0)
- App shell, navigation, sector context, theme and responsive tokens.
- Shared component library and form/table patterns.
- Global search, notification center, command palette (desktop).
- Localization, timezone, currency and accessibility baseline.
- Loading/error/empty/offline/permission states.
**Acceptance:** core shell works on Android phone/tablet and responsive web target; accessibility smoke tests pass.

### E02 — Identity, RBAC & audit foundation (P0)
- Authentication, MFA readiness, session expiry/revocation.
- User invitation, role assignment, sector and record scopes.
- Permission matrix and server-side policy tests.
- Audit event schema and immutable event storage.
- Approval framework and segregation-of-duties rules.
**Acceptance:** unauthorized requests fail at server/database; critical actions logged; offboarding revokes access.

### E03 — Product & catalog (P1)
- Product/category/attribute/variant/SKU.
- Media/document handling and product approval.
- Price/cost history and supplier mappings.
- Import/export with dry-run.
**Acceptance:** duplicate SKU blocked; historical order snapshot unchanged after catalog edit.

### E04 — Supplier & procurement (P1)
- Supplier onboarding/verification/scorecard.
- RFQ, quote compare, requisition and PO.
- GRN, QC, three-way invoice match and supplier return.
- Payable linkage and performance.
**Acceptance:** PO-to-GRN-to-invoice traceable; mismatch cannot be silently closed.

### E05 — Warehouse & inventory ledger (P0/P1)
- Warehouse/location/bin setup.
- Inbound, put-away, pick, pack, transfer.
- Reservation/release and stock ledger.
- Count, adjustment, damage, quarantine and write-off.
- Reorder and stock ageing.
**Acceptance:** no unexplained stock change; order reservation and cancellation reconcile; concurrent order cannot oversell beyond approved policy.

### E06 — Independent Order Management (P0)
- Order schema, ID, idempotency and state machine.
- Channel/sector attribution and customer capture.
- Confirmation, edit, cancel and assignment.
- Reservation, pick/pack, shipment and delivery.
- Split shipment, failure, return linkage and timeline.
- Queue, SLA, bulk operations and recovery tools.
**Acceptance:** end-to-end lifecycle; invalid transitions rejected; duplicate submission safe; every state change auditable; stock/payment references reconcile.

### E07 — Payment, COD & reconciliation (P0)
- Payment intent/record, manual verification and gateway adapter.
- Partial payments, transaction allocation and duplicate detection.
- COD expected/collected/settled.
- Refund/partial refund and reversal.
- Bank/MFS import and matching.
**Acceptance:** no duplicate posting; all differences appear in reconciliation queue; posted transaction corrected by reversal, not destructive edit.

### E08 — Delivery, returns & after-sales (P1)
- Courier configuration, shipment, tracking and manifest.
- Delivery failure, reattempt and RTO.
- RMA, inspection, disposition, replacement and refund.
- Courier claim and scorecard.
**Acceptance:** delivered/returned/refunded status aligns with stock and financial ledgers.

### E09 — Reseller operations (P1)
- Application, approval, unique ID and agreement.
- Base price and reseller margin rules.
- Reseller-attributed order intake and restricted visibility.
- Margin snapshot, eligibility, reversal and payout.
- Performance/fraud review and settlement.
**Acceptance:** reseller cannot view another reseller's customers/orders; price/margin snapshot reproducible; return/cancel reversals correct.

### E10 — CRM & customer service (P1)
- Customer identity, profile, consent and timeline.
- Ticket inbox, SLA, templates and escalation.
- Communication adapters and delivery logs.
- Privacy request workflows.
**Acceptance:** access follows purpose/role; opt-out respected; customer ticket traceable to related order.

### E11 — Finance & accounting (P0/P1)
- Chart of Accounts, journal and ledger.
- Sales/COGS/expense/payable/receivable.
- Sector cost centres and inter-sector entries.
- P&L, cashflow, balance sheet, aging and close.
- Budget and approval.
**Acceptance:** balanced journal rules; reports reconcile to source ledgers; closed periods protected.

### E12 — Marketing & growth (P2)
- Campaign calendar, coupon, referral/loyalty rules.
- Attribution, spend and ROI.
- Reseller marketing assets.
**Acceptance:** campaign dates/eligibility enforced; margin impact visible; consent and abuse controls pass.

### E13 — Analytics & reporting (P1/P2)
- KPI dictionary and source lineage.
- Role/sector-specific reports.
- Custom filters, scheduled export and data quality.
**Acceptance:** each KPI formula reviewed; drill-down matches source records; exports enforce permissions.

### E14 — Integration hub & automation (P1/P2)
- Payment/courier/notification adapters.
- Webhook signature, idempotency and replay protection.
- Queue retry/dead-letter/reconciliation.
- Automation rules with approval gates.
**Acceptance:** provider failure does not corrupt core transaction; replay safe; secrets never exposed.

### E15 — Platform reliability, security & scale (P0)
- Logging, metrics, tracing, crash/error monitoring.
- Backup/restore, disaster recovery and incident response.
- Dependency/security scan and performance baseline.
- Load test, query optimization and data retention.
**Acceptance:** restore drill evidence; no critical/high vulnerabilities; agreed performance SLO measured.

### E16 — Advanced intelligence (P3)
- AI-assisted ticket draft, OCR extraction, anomaly triage.
- Forecasting and replenishment recommendations.
- Natural-language reporting under row-level permissions.
**Acceptance:** AI output labelled as suggestion; confidence/source visible; human approval before customer-facing or financial action; fallback to manual process.

## 3. Critical end-to-end scenarios

1. Website/User App order → Admin OMS → stock reservation → payment verification → pick/pack → courier → delivery → COD reconciliation → financial posting.
2. Reseller order → base price snapshot → reseller margin → order fulfilment → delivery/return → eligible margin → settlement payout.
3. Purchase request → approval → PO → supplier delivery → GRN/QC → inventory ledger → invoice match → supplier payment.
4. Customer return → RMA → inspection → stock disposition → refund approval → payment reversal/refund → commission adjustment → customer notification.
5. Stock count variance → recount → investigation → approval → adjustment journal → audit trail.
6. Cross-sector stock transfer → dual approval → dispatch → receipt → paired ledger entries.
7. Payment webhook duplicate/retry → idempotent event handling → one financial posting.
8. Employee offboarding → session/token revocation → role removal → audit evidence.

## 4. Minimum acceptance criteria by feature type

### Money-changing feature
- Server-side amount calculation.
- Currency/rounding rules explicit.
- Idempotency and duplicate prevention.
- Approval thresholds and maker-checker.
- Immutable ledger/reversal strategy.
- Reconciliation report and evidence.

### Stock-changing feature
- SKU/location/condition/quantity required.
- Source reference and reason required.
- Concurrency/oversell control.
- Reservation lifecycle tested.
- Adjustment approval and audit.
- Physical count reconciliation.

### Permission-sensitive feature
- UI visibility and server authorization.
- Database/API/RPC policy tests.
- Cross-sector and cross-user negative tests.
- Sensitive field masking.
- Audit and access review.

### External integration
- Timeout, retry/backoff and idempotency.
- Signature/authentication validation.
- Duplicate/out-of-order event handling.
- Dead-letter and replay with audit.
- Provider outage fallback.

### Reporting feature
- Formula and source data dictionary.
- Timezone and date-boundary rules.
- Sector and permission filtering.
- Drill-down reconciliation.
- Export masking and injection protection.

## 5. Release gates
- Gate A: business rule and owner approved.
- Gate B: architecture/data contract reviewed.
- Gate C: tests and security checks pass.
- Gate D: device/browser acceptance pass.
- Gate E: backup, rollback, monitoring and support SOP ready.
- Gate F: production approval and release evidence recorded.

Critical issue blocks release. High issue requires documented risk acceptance by authorized owner; developers cannot waive business/security risk alone.

## 6. Delivery approach
- Deliver vertical slices, not disconnected screens.
- Build the smallest complete workflow that can be tested end-to-end.
- Prioritize order, inventory, payment integrity before decorative dashboard expansion.
- Keep current functionality working; avoid broad rewrite.
- Parallel work only when domain contracts are stable and files/ownership do not conflict.
- Work only on main branch per project rule; use small commits and verify repository state before each change.
- Update docs, decision log and status after each meaningful slice.

## 7. Definition of Done
Feature is Done only when implementation, server-side permission, validation, failure states, audit, tests, responsive behavior, docs, monitoring and release evidence are complete. A screen that looks finished is not a completed business feature.
