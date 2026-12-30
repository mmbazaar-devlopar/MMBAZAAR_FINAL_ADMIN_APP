# MM BAZAAR — Business Digital Twin, Simulation & Decision Intelligence

**Version:** 1.0 | **Status:** Proposed product/architecture specification

## 1. Goal

একটি trusted operational model তৈরি করা, যা actual business facts, planned commitments এবং hypothetical scenarios আলাদা রেখে ব্যবসার বর্তমান অবস্থা, সম্ভাব্য ভবিষ্যৎ এবং সিদ্ধান্তের প্রভাব ব্যাখ্যা করতে পারে।

## 2. Four separate state layers

1. Actual: confirmed source-of-truth records and immutable ledger events.
2. Planned: approved budget, PO promise, campaign plan, staffing and delivery estimate.
3. Predicted: model forecast with confidence interval and training/feature version.
4. Simulated: user-created what-if scenario; cannot post to actual ledger.

Every view must visually label the state layer. Predicted or simulated figures must never appear as actual financial results.

## 3. Canonical business graph

Nodes may include sector, product, SKU, variant, supplier, purchase order, warehouse, bin, stock lot, customer, reseller, order, order line, payment, refund, shipment, courier, campaign, employee, task, ticket, expense and journal entry.

Edges include owns, sourced_from, supplied_by, reserved_for, fulfilled_by, paid_by, attributed_to, transferred_to, returned_from, settled_by, approved_by and derived_from.

Each node/edge must carry stable ID, validity period, source system, sector scope, confidence where inferred, and access policy. Graph is a derived view; authoritative domain records remain in their owning bounded contexts.

## 4. Event and time model

- Domain events represent business facts, not arbitrary UI clicks.
- Event schema is versioned and backward-compatible.
- Event IDs and idempotency keys prevent duplicate processing.
- Store event time and ingestion time separately.
- Preserve actor, source, correlation and causation IDs.
- Late/out-of-order events must be handled explicitly.
- Corrections use compensating events; preserve original event.
- Event replay and projection rebuild must be tested.
- Sensitive data should not be copied into event payload unless necessary.

## 5. Simulation engine

Initial scenario templates:
- Price increase/decrease and margin impact.
- Discount/coupon and contribution margin.
- Reseller margin change and payout liability.
- Demand spike/drop and stockout risk.
- Reorder quantity and supplier lead-time uncertainty.
- Supplier outage and alternate supplier selection.
- Warehouse transfer and delivery service impact.
- Courier change, cost, ETA and RTO impact.
- Return-rate increase and refund/cash impact.
- Campaign budget and channel mix.
- Cash collection delay and payable schedule.

Each simulation shows baseline, assumptions, scenario inputs, affected entities, best/base/worst case, uncertainty range, time horizon, model version, limitations and comparison. Scenario outputs are advisory until approved.

## 6. Forecasting

- Start with transparent baselines before complex ML.
- Compare seasonal-naive, moving average and domain-informed baselines.
- Track forecast error by SKU/category/sector/horizon.
- Detect sparse data and cold-start products.
- Display prediction intervals, not only point estimate.
- Backtest with time-based split; avoid future data leakage.
- Monitor drift and retrain only through governed pipeline.
- Human can override forecast with reason; record override outcome.
- Never automatically purchase stock solely from an unvalidated forecast.

## 7. Decision journal

Every material decision records:
- Decision question and owner.
- Date, sector and scope.
- Known facts and data freshness.
- Assumptions and unknowns.
- Alternatives considered.
- Predicted impact and uncertainty.
- Approver and policy reference.
- Chosen action and execution references.
- Review date and actual outcome.
- Lessons and follow-up.

Decision history supports learning without claiming that correlation proves causation.

## 8. KPI lineage and explainability

For every KPI:
- Human-readable definition.
- Formula and version.
- Numerator/denominator.
- Inclusion/exclusion rules.
- Timezone and date boundary.
- Currency/rounding policy.
- Source tables/events and refresh timestamp.
- Sector/permission scope.
- Drill-down record set.
- Known data quality caveats.

A user should be able to move from a KPI to source transactions and understand how it was calculated.

## 9. Data quality and confidence

Create data-quality monitors for:
- Missing required fields.
- Duplicate identities and transaction references.
- Orphaned foreign keys.
- Impossible status transitions.
- Negative or inconsistent stock.
- Payment/settlement mismatch.
- Margin/commission mismatch.
- Late/missing integration events.
- Stale customer/product/supplier information.
- Inconsistent timezone/currency interpretation.

Confidence is not a decorative percentage. Define its computation, calibration and limitations. If evidence is weak, show “insufficient data” rather than false precision.

## 10. Closed-loop decision workflow

Observe signal → validate data → identify affected domain → compare explanations → simulate alternatives → present recommendation → obtain approval → execute through domain workflow → verify postconditions → reconcile → measure outcome → review decision.

The digital twin cannot write directly into operational ledgers. It calls authorized domain commands after approval.

## 11. Governance and safeguards

- Actual financial statements always come from accounting source records, not forecast models.
- Forecasts and scenarios are clearly labelled.
- Every recommendation links to evidence and model version.
- Role/sector access applies to graph traversal and query results.
- Sensitive data is minimized and masked.
- No automated discriminatory or punitive decision from inferred risk score.
- No unreviewed policy or model change in production.
- Simulation must be reproducible from saved inputs and versions.

## 12. Implementation stages

Stage A: KPI dictionary, event IDs, lineage and data quality.
Stage B: read-only operational graph and business snapshot.
Stage C: transparent forecast baseline and backtesting.
Stage D: scenario templates and impact graph.
Stage E: decision journal and approval workflow.
Stage F: governed agent recommendations.
Stage G: closed-loop low-risk automation with reconciliation.
