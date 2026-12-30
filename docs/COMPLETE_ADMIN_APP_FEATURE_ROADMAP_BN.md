# MM BAZAAR — পূর্ণাঙ্গ Admin App Feature & Delivery Roadmap

**ডকুমেন্টের ধরন:** Product Scope, Feature Inventory, UX/Responsive Standard ও Implementation Roadmap  
**সংস্করণ:** 1.0 | **ভাষা:** বাংলা | **Target repository:** `MMBAZAAR_FINAL_ADMIN_APP`  
**শাখা নীতি:** শুধু `main`; কোনো নতুন branch তৈরি করা যাবে না।

> এই নথি হলো Admin App-এর পূর্ণাঙ্গ লক্ষ্য-পরিকল্পনা। এখানে থাকা প্রতিটি ফিচার একসঙ্গে চালু আছে, এমন দাবি করা হচ্ছে না। বাস্তব পণ্য, মূলধন, supplier contract, কর্মী, আইন, কর, payment/courier provider এবং অনুমোদিত ব্যবসায়িক নীতি যাচাই করে সংশ্লিষ্ট ফিচার production-এ চালু করতে হবে। কোনো অনুমানকে নিশ্চিত ব্যবসায়িক তথ্য ধরা যাবে না।

---

## 1. লক্ষ্য ও পণ্যের নীতি

MM BAZAAR Admin App হবে ব্যবসার কেন্দ্রীয় অপারেশনাল কন্ট্রোল সিস্টেম। লক্ষ্য হলো নির্ভুল অর্ডার, স্টক, অর্থ, supplier, reseller, customer service, governance এবং সিদ্ধান্ত গ্রহণকে একই নিরাপদ ব্যবস্থায় পরিচালনা করা।

“পৃথিবীর সেরা” কোনো যাচাইযোগ্য প্রতিশ্রুতি নয়। এর বদলে measurable লক্ষ্য:
- নির্ভরযোগ্যতা, নিরাপত্তা, ডেটার নির্ভুলতা ও auditability।
- দ্রুত কাজ, কম ক্লিক, কম পুনরাবৃত্তি এবং কম ভুল।
- ছোট ব্যবসা থেকে বড় পরিসর পর্যন্ত ধাপে ধাপে সম্প্রসারণযোগ্যতা।
- মোবাইল, ট্যাবলেট, ল্যাপটপ, ডেস্কটপ, টাচ ও কিবোর্ড-নির্ভর ডিভাইসে ব্যবহারযোগ্যতা।
- প্রতিটি module/feature/sub-feature যতটা সম্ভব স্বাধীন; একটি feature পরিবর্তনে অন্য feature অকারণে ভাঙবে না।
- বাস্তব SOP ও অনুমোদন ছাড়া কোনো আর্থিক বা ব্যবসায়িক সিদ্ধান্ত স্বয়ংক্রিয়ভাবে নেওয়া যাবে না।

## 2. ব্যবসার তিনটি সেক্টর

একটি Admin App-এর মধ্যে তিনটি পৃথক business workspace থাকবে:

### 2.1 MM BAZAAR — Own Business
নিজস্বভাবে পণ্য সংগ্রহ/মজুত ও বিক্রয়। Purchase cost, আনুষঙ্গিক খরচ, stock, sales, return, expense ও profit আলাদা ledger/report-এ থাকবে।

### 2.2 MM BAZAAR — Supplier
Supplier directory, verification, quotation, purchase order, goods receiving, quality check, supplier invoice, payable, performance ও dispute ব্যবস্থাপনা।

### 2.3 MM BAZAAR — Reseller
Reseller নিজের channel/মাধ্যমে customer order সংগ্রহ করবে। পণ্যের provider হবে MM BAZAAR; MM BAZAAR নির্ধারিত base selling price দেবে; reseller সেই মূল্যের সঙ্গে নিজের অনুমোদিত profit/margin যোগ করবে। Customer-facing price, base price, reseller margin, payable/settlement ও order ownership স্পষ্টভাবে রেকর্ড হবে।

**বাধ্যতামূলক বিচ্ছিন্নতা:** তিন সেক্টরের sales, revenue, cost, profit, payable, inventory ownership, order source, permissions ও reports আলাদা filter এবং ledger-এ থাকবে। Shared master data ব্যবহার করা যেতে পারে, কিন্তু sector-specific transaction ও হিসাব মিশে যাবে না। Cross-sector transfer হলে source, destination, quantity/value, approval ও audit trail বাধ্যতামূলক।

## 3. পূর্ণাঙ্গ Feature Inventory

প্রতিটি module-এ প্রয়োজন অনুযায়ী Search, Filter, Sort, Pagination, Saved Views, Bulk Action, Export, Validation, Loading/Empty/Error/Success/Permission state, Activity History এবং Role Permission থাকবে।

### A. Executive Dashboard & Command Center
- Sector-wise dashboard switcher ও consolidated overview।
- Today/7 days/30 days/custom date range।
- Orders: new, pending, processing, shipped, delivered, cancelled, returned।
- Sales, net sales, gross profit, net profit, cash flow, outstanding, refund liability।
- Stock health, low stock, out-of-stock, reserved, damaged, in-transit।
- Supplier delivery/defect score, reseller activity/commission, courier performance।
- Customer complaints, unresolved tickets, SLA breach।
- KPI trend, comparison, drill-down to source records।
- Widget show/hide, rearrange, saved dashboard layouts।
- Alert center ও actionable shortcuts।
- Calculation definitions/versioning; totals must reconcile to underlying records.
- Dashboard read-only by default; calculation/logic change only with explicit approval.

### B. Product, Category & Catalog
- Product master, SKU/unique code, barcode/QR, brand, category/subcategory।
- Product variants (size/color/model), bundle/kit, unit, weight/dimensions।
- Images/media, descriptions, attributes, specifications, care/safety notes।
- Purchase cost, sector-wise price, base price, selling price, margin floor।
- Product source/provider, supplier mapping, reseller availability।
- Draft/Active/Out of Stock/Discontinued/Archived states।
- Bulk import/export with validation and duplicate detection।
- Product approval, revision history, scheduled activation।
- Product profitability, sales velocity, return/defect analytics।
- Media rights/source record; misleading product claims prohibited.

### C. Supplier Management & Procurement
- Supplier profile, contact, address, verification/KYC status, documents।
- Supplier categories, terms, lead time, minimum order, credit terms।
- Supplier scorecard: on-time delivery, defect rate, price stability, response time।
- Quotation/RFQ comparison, Purchase Requisition, approval workflow।
- Purchase Order lifecycle, PO revision, partial delivery, cancellation।
- Goods Received Note (GRN), quantity check, quality inspection, discrepancy।
- Supplier invoice, debit note/credit note, payable, payment history।
- Supplier return/replacement, dispute and evidence attachments।
- Alternative supplier mapping, risk and dependency warnings।

### D. Own Business Operations
- Demand forecast, reorder suggestion, purchase planning।
- Goods receiving, QC, warehouse put-away, stock availability।
- Own-sector order fulfilment, packing checklist, dispatch confirmation।
- Cost allocation: purchase, transport, packaging, payment fees, return loss।
- Daily sales/expense closing and stock reconciliation।
- Slow-moving/dead stock, expiry/damage alerts where applicable।

### E. Reseller Network
- Application/onboarding, unique Reseller ID, verification, agreement acceptance।
- Reseller status: Applicant, Active, Warning, Suspended, Terminated।
- Reseller profile, assigned territory/group, contact and payout method।
- Product catalogue access and availability controls।
- MM BAZAAR base price, permitted reseller margin, customer final price।
- Margin rules by product/category/reseller tier, effective date and approval।
- Reseller-created order attribution and customer details with privacy controls।
- Commission/margin ledger, eligible/pending/approved/paid/reversed states।
- Cancel/return/refund adjustment rules; no commission on ineligible orders।
- Settlement batches, payout evidence, statement and dispute handling।
- Performance, fraud flags, training/resources and communication log।
- Reseller cannot promise unauthorized discounts, guarantees or company commitments.

### F. Independent Order Management (Highest Priority)
- Unique Order ID, source channel, sector, creator, customer, reseller attribution।
- Draft/cart, Pending, Confirmed, Processing, Packed, Shipped, Delivered, Cancelled, Return Requested, Returned, Refunded; controlled transitions।
- Order line snapshot: SKU, variant, quantity, unit price, discount, tax/charge, margin।
- Customer/contact/address verification; duplicate detection and idempotency।
- Stock reservation, reservation expiry, release on cancellation/failure।
- Split shipment, partial fulfilment, backorder/waitlist where policy permits।
- Order edit with permission, reason, before/after audit trail।
- Internal notes, customer-visible notes, tags, priority and assignment।
- Packing checklist, package details, invoice/label, dispatch manifest।
- Courier tracking, delivery proof, COD status, failed-delivery reason codes।
- Cancellation reason, return link, refund link, replacement order link।
- Bulk operations with preview, permission check and confirmation।
- Timeline/event history, attachments, search by order/customer/phone/tracking/payment।
- Order-specific notification templates and escalation rules।
- Independent order domain/API/state machine; other modules integrate through stable contracts/events, not direct table coupling.

### G. Inventory & Warehouse
- Multiple warehouses/locations/bins; stock by SKU/variant/location।
- Available, Reserved, Damaged, Returned, In-Transit, Quarantine stock।
- Stock ledger with immutable movement references।
- GRN, transfer, issue, dispatch, return, adjustment and write-off।
- Stock count, cycle count, full count, variance investigation।
- Reorder point, safety stock, lead time, stock ageing।
- Lot/batch/serial/expiry tracking when product type requires it।
- Warehouse access, picker/packer assignment and scan-based workflow।
- Stock reservation rules and oversell prevention।
- Stock valuation method approved by Finance; history preserved.

### H. Pricing, Discount & Promotion
- Price lists by sector/channel/customer/reseller tier।
- Cost build-up, gross margin, net margin, minimum margin guardrail।
- Effective dates, scheduled price, price history and approval।
- Coupons, voucher, bundles, flash sale, free shipping, campaign budget।
- Usage limit, customer eligibility, product/category restrictions।
- Discount stacking rules and margin impact preview।
- Auto-disable expired/invalid campaign; full audit trail।

### I. Payments, COD & Settlement
- Cash, COD, bank, MFS and approved payment gateway records।
- Payment intent/attempt, transaction reference, verified/failed/pending states।
- One payment linked to one or more orders only under explicit allocation rules।
- Duplicate transaction prevention, refund and partial refund tracking।
- Gateway reconciliation, bank/MFS reconciliation, daily cash closing।
- Courier COD collection and settlement matching।
- Supplier payments, reseller payouts, expense payments।
- Payment evidence, verifier, timestamp, discrepancy queue।
- Role-based sensitive payment data visibility; no screenshot-only proof where official records are available.

### J. Delivery, Return, Refund & Replacement
- Courier/service provider profiles, coverage, rate, SLA and COD terms।
- Shipment creation, tracking ID, manifest, pickup and delivery status।
- Delivery fee rules, remote-area surcharge and customer disclosure।
- Failed delivery reason, reattempt, return-to-origin tracking।
- Return request, eligibility, inspection, disposition (restock/damaged/quarantine)।
- Refund method, amount, approval, payment reference and liability ledger।
- Replacement/exchange workflow and linked order records।
- Courier claims, lost/damaged parcel dispute and performance report।

### K. Customer CRM & Support
- Customer profile, verified contact, addresses, consent and preferences।
- Customer timeline: orders, payments, returns, tickets, communication।
- Segments, tags, lifetime value and repeat purchase।
- Support inbox/ticket, category, priority, assignment, SLA, escalation।
- Complaint, refund request, product question, delivery issue।
- Internal notes separated from customer-visible replies।
- Templates, knowledge base, satisfaction feedback।
- Privacy request, data correction/export/deletion workflow as legally applicable।
- Customer data minimization and access logging।

### L. Marketing & Sales Operations
- Campaign calendar, channel, target audience and budget।
- Campaign/product attribution, coupon tracking and conversion report।
- Ad spend import/manual verified entry and ROI reporting।
- Content approval, product promotion eligibility and claim checks।
- Repeat purchase, abandoned order follow-up (consent-based)।
- Referral/loyalty program only after written rules and fraud controls।
- Reseller campaign and promotional asset distribution।
- Marketing must not expose private customer data or make misleading claims.

### M. Finance, Accounting & Tax
- Chart of Accounts, double-entry accounting design where appropriate।
- Separate books/cost centres for Own, Supplier-related procurement and Reseller।
- Sales, COGS, expense, payroll, commission, tax, asset, liability, capital।
- Supplier payable, reseller payable, receivable, refund liability।
- Invoice, receipt, voucher, journal, debit/credit note।
- Profit & Loss, Cash Flow, Balance Sheet, trial balance and ledger reports।
- Budget vs actual, cash forecast, payment due and aging reports।
- Daily/weekly/monthly close with approval and lock periods।
- Tax/VAT fields configurable after local professional validation.
- Financial period lock, correction journal and full audit trail.

### N. Team, Roles & Governance
- Employee/admin account, invitation, activation, suspension, offboarding।
- RBAC roles, granular permissions by module/action/sector/record।
- Least privilege, MFA support, session/device management।
- Maker-checker approvals for refunds, discounts, stock write-off, PO and payouts।
- Delegation, backup owner, approval limits and escalation matrix।
- Task assignment, owner, deadline, status, blocker and evidence।
- Activity/audit log, export and retention policy।
- Emergency access with time limit and post-event review.

### O. Reports, Analytics & Business Intelligence
- Sales, order funnel, cancellation, return, AOV, gross/net margin।
- Product/category/variant profitability and stock turnover।
- Supplier scorecard, procurement and payable aging।
- Reseller sales, margin, commission, payout and activity।
- Payment channel, COD, reconciliation and refund reports।
- Courier SLA, failed delivery, RTO and shipping cost।
- Customer cohort, repeat purchase, complaint and support SLA।
- Marketing campaign spend, conversion, CAC/ROI where reliable data exists।
- Custom date/sector filters, saved reports, scheduled exports।
- KPI formula dictionary; every metric drill-downs to source records.

### P. Settings, Master Data & Integrations
- Business profile, sector settings, currencies, timezone, language, number formats।
- Tax/fee/discount rules configured only after approval।
- Warehouse, courier, payment provider and notification configuration।
- Email/SMS/push/WhatsApp integrations only through approved providers and consent rules।
- API keys/webhooks management, retry queue, delivery logs and secret rotation।
- Import/export mapping, data validation and migration tools।
- Feature flags, system status, maintenance mode and configuration history।
- Test/staging/production environment separation.

### Q. Audit, Security, Privacy & Fraud
- Immutable audit trail for orders, payments, stock, commission, refunds, approvals।
- Actor, timestamp, action, reason, before/after values, source and correlation ID।
- Server-side validation and authorization; UI hiding is not security।
- Database RLS/permissions, API/RPC permission review and rate limiting।
- Encryption in transit/at rest, secret manager, no secrets in source code।
- Login anomaly, brute-force, unusual refund/discount/stock activity alerts।
- Duplicate order/payment, reseller abuse and suspicious account detection।
- Backup encryption, restore drills, incident response and evidence preservation।
- Dependency/vulnerability scanning, access reviews and security testing।
- Data retention, consent, minimization and legally required deletion/retention handling.

### R. Platform Operations & Engineering
- Version-controlled database migrations; reviewed and reversible where possible।
- Structured logs, metrics, tracing, error monitoring and uptime monitoring।
- Background jobs/queues for notifications, exports and reconciliation tasks।
- Idempotent webhooks, retry/backoff, dead-letter queue and replay controls।
- Automated tests, CI checks, staging smoke tests and release notes।
- Backup/restore, rollback and disaster recovery procedures।
- Performance budgets, database indexing, caching and pagination।
- API versioning and documented module contracts.
- Feature flags for gradual rollout; no untested production change.

## 4. Architecture & Independence Rules

1. **Domain boundaries:** Orders, Catalog, Inventory, Payments, Supplier, Reseller, CRM, Finance, Delivery, Identity/Access and Reporting have clear ownership.
2. **Order independence:** Order domain owns order lifecycle and snapshots. It must not rely on direct internal implementation of unrelated modules.
3. **Contract-based integration:** Modules communicate through documented APIs/events/services. Avoid shared mutable state and circular dependencies.
4. **Single source of truth:** Each business fact has one authoritative owner. Reports derive from validated records, not duplicated manually maintained totals.
5. **Sector context:** Every relevant transaction carries sector, source channel and ownership metadata. Enforce server-side isolation and reporting boundaries.
6. **Data integrity:** Unique IDs, foreign keys, constraints, transactions, idempotency and reconciliation for money/stock-changing operations.
7. **Extensibility:** New channel, warehouse, payment/courier provider or reseller tier should be added through configuration/adapters where feasible.
8. **No premature microservices:** Begin with a well-modularized, testable architecture; split deployment only when scale, team or reliability needs justify it.
9. **No broad rewrite:** Inspect current code, preserve working business logic, change the smallest safe surface and test regression.
10. **Documentation:** Keep `MASTER_ARCHITECTURE.md`, `PROJECT_GUIDE.md`, module contracts, data dictionary and SOP references aligned.

## 5. Responsive, Cross-Device UX Standard

“সব ডিভাইসে ১০০% খাপে খাপ” বাস্তবে সব browser, OS, screen ও hardware-এ নিশ্চয়তা দেওয়া যায় না। লক্ষ্য হবে standards-based responsive design এবং নির্দিষ্ট support matrix দিয়ে যাচাই করা।

- Mobile-first responsive layout; phone portrait/landscape, small/large tablet, laptop, desktop ও ultrawide।
- Fluid grids, flexible containers, relative sizing, sensible breakpoints; fixed-width page নয়।
- Mobile: bottom navigation/drawer, thumb-friendly controls, compact cards, sticky primary action।
- Desktop: collapsible sidebar, dense data tables, multi-column workspace, keyboard shortcuts।
- Tablet: adaptive navigation, touch-friendly tables and split views।
- Tables: small screens-এ card/list view বা controlled horizontal scroll; critical actions সবসময় দৃশ্যমান।
- Forms: suitable input types, autofill, field-level errors, save draft, clear validation।
- Touch targets comfortably sized; hover-only action নয়।
- Keyboard-only navigation, visible focus, logical tab order, screen-reader labels।
- WCAG 2.2 AA লক্ষ্য: contrast, text resize, semantic structure, reduced motion, accessible status messages।
- Browser support matrix: latest stable Chrome, Edge, Firefox, Safari; mobile Safari/Chrome; actual device testing।
- PWA support (যদি business need থাকে): installability, safe offline read-only/queued draft behaviour; money/stock mutation offline silently commit করা যাবে না।
- Network resilience: slow/unstable internet indication, retry, request idempotency, unsaved-change warning।
- Print-ready invoice, packing slip and reports।
- Locale support: বাংলা/English, timezone, date/number/currency formatting; RTL readiness only if needed।
- Responsive images, lazy loading, performance budgets and low-end Android testing।
- No device-specific feature may bypass permission, validation or audit controls.

## 6. Workflow & Approval Standards

প্রতিটি গুরুত্বপূর্ণ workflow-এর state diagram, role, validation, failure path, audit event ও acceptance criteria থাকতে হবে। Minimum SOP set:
1. Product onboarding।
2. Supplier verification ও Purchase Order।
3. Goods receiving ও quality check।
4. Inventory adjustment ও stock count।
5. Order confirmation, packing ও dispatch।
6. COD/payment reconciliation।
7. Return, refund ও replacement।
8. Reseller onboarding, pricing, commission ও settlement।
9. Customer complaint ও escalation।
10. Discount/campaign approval।
11. Admin access ও employee offboarding।
12. Backup/restore ও security incident।
13. Production release/rollback।
14. Daily closing ও monthly financial closing।

আর্থিক সীমা, refund cap, discount cap, reseller margin floor ও approval authority বাস্তব বাজেট/নীতিমালা অনুযায়ী management লিখিতভাবে নির্ধারণ করবে; কোডে অনুমান করে বসানো যাবে না।

## 7. Implementation Roadmap & Priority

### Phase 0 — Discovery & Foundation
- Existing repository, app, database, integrations, workflows and docs audit।
- User App/Website/Admin repository boundaries verify।
- Existing business rules and A–Z roadmap map to modules।
- Data dictionary, domain map, permission matrix, architecture decisions।
- Existing dashboard calculations read-only audit; explicit approval ছাড়া পরিবর্তন নয়।
- Feature inventory to backlog; dependencies and risk tags।
**Exit gate:** verified current-state map, approved scope, no guessed business rule.

### Phase 1 — Secure Core & Admin Shell
- Authentication, MFA path, RBAC, sector switcher।
- Responsive shell, navigation, global search, notifications।
- Audit logging, settings, error handling, observability।
- CI, migrations, test/staging separation, backup baseline।
**Exit gate:** permission tests, responsive smoke tests, audit events, restore evidence.

### Phase 2 — Catalog, Supplier & Inventory Foundation
- Product/category/variant/SKU master।
- Supplier verification, RFQ/PO, GRN, QC।
- Warehouse, stock ledger, transfer, count, adjustment।
**Exit gate:** stock reconciliation, PO-to-GRN traceability, no unauthorized stock change.

### Phase 3 — Independent Order Engine
- Order data model, state machine, ID, idempotency, validation।
- Customer/order capture, reservation, packing, dispatch, delivery status।
- Cancellation, failed delivery, return link, complete audit history।
**Exit gate:** end-to-end order tests, duplicate prevention, stock consistency, failure-path coverage.

### Phase 4 — Payment, Delivery, Return & Refund
- Payment records and verification, COD reconciliation।
- Courier integration/adapters, tracking and settlement।
- Return inspection, refund approval, replacement।
**Exit gate:** order-payment-stock-ledger reconciliation; duplicate payment/refund prevention.

### Phase 5 — Reseller Business
- Onboarding, agreement, unique ID, access and catalogue।
- Base price + reseller margin rules, order attribution।
- Commission eligibility, cancellation/return reversal, payout/settlement।
**Exit gate:** sample reseller scenarios reconciled; sector reports separated; abuse controls tested.

### Phase 6 — Finance, CRM & Support
- Accounting foundation, expenses, payable/receivable, financial reports।
- Customer profiles, tickets, SLA, escalation and communication history।
- Daily close, monthly close and approval controls।
**Exit gate:** finance review, source-to-report traceability, role/approval tests.

### Phase 7 — Marketing, Analytics & Automation
- Campaign, coupon, attribution and performance reports।
- KPI dashboards, scheduled reports and alerts।
- Safe automations with approval gates and audit trails।
**Exit gate:** KPI formula validation, ROI data quality, automation failure/retry tests.

### Phase 8 — Scale, Optimization & Governance
- Performance/load/security testing, accessibility audit।
- Multi-warehouse, high-volume data, queue/retry improvements।
- Disaster recovery drill, vendor risk review, policy refresh।
- Progressive rollout, feedback loop and quarterly roadmap updates।
**Exit gate:** signed release checklist, no critical/high unresolved issue, recovery evidence.

**গুরুত্বপূর্ণ:** এই phase-গুলো একটি dependency-based sequence; সবকিছু একসঙ্গে তৈরি করার নির্দেশ নয়। ছোট pilot দিয়ে শুরু করতে হবে। KPI, security, customer experience ও cash flow যাচাই ছাড়া scale-up নয়।

## 8. Definition of Ready / Done

**Ready:** business purpose, actor/permission, input/output, business rule, failure case, acceptance criteria, data impact, audit requirement and dependency documented.

**Done:** code reviewed; migrations checked; unit/integration/regression/security tests pass; mobile/tablet/desktop states tested; loading/empty/error/permission states covered; audit evidence exists; documentation updated; rollback/monitoring considered. শুধু UI তৈরি বা code লেখা মানেই Done নয়।

Critical bug থাকলে release বন্ধ। Money, stock, commission, refund বা approval operation-এর জন্য evidence ও audit trail ছাড়া completion গ্রহণযোগ্য নয়।

## 9. Core KPI & Operational Reports

- Total/confirmed/delivered/cancelled/returned order, delivered rate, cancellation rate, return rate।
- Net sales, gross profit, net profit, gross/net margin, AOV, cash flow।
- COGS, inventory turnover, stockout, dead stock, stock variance।
- Supplier on-time delivery, defect rate, price stability।
- Reseller active rate, sales, eligible margin, pending/paid settlement।
- Payment success, reconciliation mismatch, COD settlement delay।
- On-time delivery, failed delivery, RTO, courier cost।
- Complaint rate, first response time, resolution time, repeat customer rate।
- System uptime, error rate, API latency, backup success, restore test result।
প্রতিটি KPI-এর formula, denominator, exclusion, time zone ও source record নথিভুক্ত করতে হবে।

## 10. GitHub Repository Documentation Layout (প্রস্তাবিত)

```text
/
├── README.md
├── PROJECT_GUIDE.md
├── MASTER_ARCHITECTURE.md
└── docs/
    ├── COMPLETE_ADMIN_APP_FEATURE_ROADMAP_BN.md
    ├── BUSINESS_RULES_AND_SOP.md
    ├── DOMAIN_MODULE_MAP.md
    ├── DATA_DICTIONARY.md
    ├── PERMISSION_MATRIX.md
    ├── ORDER_DOMAIN_SPEC.md
    ├── API_AND_EVENT_CONTRACTS.md
    ├── RESPONSIVE_UX_STANDARDS.md
    ├── SECURITY_AND_PRIVACY.md
    ├── TEST_STRATEGY.md
    ├── RELEASE_AND_ROLLBACK.md
    ├── KPI_DEFINITIONS.md
    └── DECISION_LOG.md
```

## 11. Execution Rules for Agents & Developers

- কাজের আগে শুধু সংশ্লিষ্ট code/docs inspect করে existing behaviour বুঝতে হবে; অপ্রয়োজনীয় বিশাল audit নয়।
- স্পষ্ট task হলে দ্রুত implementation; ছোট সিদ্ধান্ত নিজে; অস্পষ্ট business/financial rule অনুমান নয়।
- Main branch-এ কাজ; অন্য branch তৈরি নয়।
- Existing functionality না বুঝে delete/replace/refactor নয়।
- Feature independence বজায় রাখতে module contract ও regression test লিখতে হবে।
- Dashboard calculation পরিবর্তন করতে হলে আলাদা explicit approval প্রয়োজন।
- Sensitive change-এ least privilege, approval, audit trail ও rollback বাধ্যতামূলক।
- কাজের status, blocker, evidence এবং remaining task লিখতে হবে।
- Speed বাড়াতে automation/reuse করা যাবে; validation, security, data integrity ও essential testing বাদ দেওয়া যাবে না।

## 12. বাস্তবায়নের আগে Management-এর লিখিত সিদ্ধান্ত প্রয়োজন

নিচের বিষয়গুলো roadmap-এ কাঠামো হিসেবে আছে, কিন্তু বাস্তব নিয়ম হিসেবে ধরে নেওয়া যাবে না:
- Actual product categories, warehouse count/location, stock ownership।
- Approved supplier contracts, purchase budget and credit terms।
- Reseller margin/commission formula, payout cycle, pricing authority।
- Return/refund eligibility, time limit, shipping cost responsibility।
- Payment providers, courier providers, settlement schedule and fees।
- Tax/VAT/accounting policy, financial approval limits।
- Staff roles, approval thresholds, customer data retention policy।
- Supported countries/currencies/languages and legal obligations।

## 13. Final Product Standard

Admin App-এর সাফল্য feature-এর সংখ্যা দিয়ে নয়, বরং নির্ভুল business outcome দিয়ে মাপা হবে: প্রতিটি order traceable, প্রতিটি payment reconcilable, প্রতিটি stock movement explainable, প্রতিটি commission verifiable, প্রতিটি approval attributable এবং প্রতিটি report source data-তে drill-down করা যায়। দ্রুততা গুরুত্বপূর্ণ, কিন্তু accuracy, transparency, security ও customer trust-এর বিনিময়ে নয়।

**এই roadmap একটি living document।** বাস্তব SOP, প্রযুক্তি, আইন, বাজার ও pilot result অনুযায়ী version update করতে হবে; প্রতিটি পরিবর্তনের কারণ ও অনুমোদন Decision Log-এ রাখতে হবে।


---

## 14. Roadmap Expansion — Detailed Specifications

এই roadmap-এর সংক্ষিপ্ত feature overview-কে নিচের বিস্তারিত specification দিয়ে সম্প্রসারণ করা হয়েছে। কাজের সময় সংশ্লিষ্ট document-ও পড়তে হবে:

- `MASTER_FEATURE_CATALOG_BN.md` — module, sub-module এবং granular feature inventory; business domain, workflow ও prohibited shortcuts।
- `PLATFORM_AND_RESPONSIVE_EXPERIENCE_BN.md` — Android, Tablet, Web, Desktop, Browser, accessibility, responsive behaviour ও device testing।
- `IMPLEMENTATION_BACKLOG_AND_ACCEPTANCE_BN.md` — Epics, priority, end-to-end scenarios, acceptance criteria, release gates ও Definition of Done।

### Platform architecture clarification
বর্তমান repository-র Android Gradle/Kotlin structure একটি native Android client নির্দেশ করে। Native Android application একাই iOS, Windows, macOS বা browser-এ চলবে না। তাই cross-device লক্ষ্য পূরণে একই backend/domain/API ব্যবহার করে Android client এবং responsive Web Admin client-এর পরিকল্পনা করতে হবে। iOS client ভবিষ্যৎ প্রয়োজন ও অনুমোদিত technology decision অনুযায়ী যুক্ত হবে। প্রতিটি platform-এ বাস্তব device/browser test ছাড়া universal compatibility দাবি করা যাবে না।

### Specification precedence
Business policy-তে A–Z Business Roadmap ও management-approved SOP সর্বোচ্চ কর্তৃত্ব পাবে। Architecture, feature boundary ও domain contract-এ `MASTER_ARCHITECTURE.md` এবং `PROJECT_GUIDE.md` অনুসরণ করতে হবে। এই roadmap ও supporting specifications scope/acceptance ব্যাখ্যা করবে; কোনো conflict হলে নথি silently override নয়, Decision Log-এ conflict লিখে অনুমোদন নিতে হবে।

### Feature status discipline
এই নথিগুলো target scope বর্ণনা করে; repository-তে কোনো feature বাস্তবায়িত বা production-ready আছে তার প্রমাণ নয়। প্রতিটি feature-এর status, owner, tests, evidence ও blocker backlog-এ আলাদা রাখতে হবে।


## 15. Next-Generation Business OS specifications

এই প্রজেক্টের ambition সাধারণ ERP/Admin App-এর বাইরে। তাই নিচের strategic specifications-ও বাধ্যতামূলকভাবে review করতে হবে:

- `NEXT_GENERATION_BUSINESS_OS_VISION_BN.md` — Business Digital Twin, Decision Intelligence, Exception Center, Governed Agent Workforce, continuous improvement loop, global-ready product strategy ও measurable differentiation।
- `AI_AGENT_GOVERNANCE_AND_AUTONOMY_BN.md` — AI agent identity, autonomy levels, policy-as-code, human approvals, threat model, evaluation, kill switch ও audit।
- `BUSINESS_DIGITAL_TWIN_AND_DECISION_INTELLIGENCE_BN.md` — actual/planned/predicted/simulated state separation, business graph, event model, scenario simulation, forecasting, KPI lineage ও decision journal।

**Innovation rule:** কোনো capability-কে “পৃথিবীতে প্রথম” বা “কেউ বানায়নি” বলা যাবে না competitor research, user validation ও evidence ছাড়া। লক্ষ্য হবে existing best practices-কে MM BAZAAR-এর business model-এ নতুনভাবে integrate করে measurable superiority তৈরি করা।


### UI/UX ও Design System (আবশ্যিক)
- `NEXT_GENERATION_UI_UX_AND_DESIGN_SYSTEM_BN.md` — Business Command Interface, role-based cockpit, responsive app shell, universal command palette, contextual workspaces, design tokens, component library, Bangla accessibility, interaction states, visual testing ও UX research।
- `UI_EXPERIENCE_INNOVATION_AND_EXECUTION_STANDARD_BN.md` — Command/Workbench/Flow/Insight/Review interaction modes, signature interaction patterns, adaptive personalization, role × sector × device matrix, high-value screen families, benchmark protocol, UX scorecard, prototype gates ও mandatory design review।
- UI implementation শুরু করার আগে core workflows-এর wireframe, high-fidelity screens, interactive prototype এবং component system তৈরি ও যাচাই করতে হবে। শুধু feature list বা backend architecture দিয়ে UI quality নিশ্চিত হয় না।


---

## 16. Verified Repository Baseline — replaces unverified migration assumptions

The repository was inspected directly on `main` at commit `0c8271c3a9d647442ca0671fa4c3adf9f0080356`. The verified findings and execution constraints are recorded in `REPOSITORY_REALITY_AUDIT_AND_EXECUTION_BASELINE_BN.md`.

### Critical correction
There is no old Admin App migration source established for this project. The user has clarified that no old Admin App exists. Therefore, do not plan a migration from an assumed old repository and do not ask for an old Admin App URL. `MMBAZAAR_FINAL_ADMIN_APP` itself already contains an Android application, three business feature areas, Supabase migrations, tests and CI. Work must audit and improve this current codebase, preserving existing behaviour.

### Current technology facts
- The checked-in client is a Kotlin Android Gradle application (`:app`), currently using Android framework Views/programmatic Activity UI in inspected source.
- Jetpack Compose is not currently declared in the app module dependencies.
- Supabase SQL migrations, one checked-in Edge Function, and SQL security test assets exist.
- A responsive Web Admin client was not found in the audited repository tree. Do not describe it as already implemented.
- User App and Website repository boundaries remain unverified and must not be guessed.

### Existing implementation must be respected
Own Business, Supplier and Reseller feature packages already exist, including separate order-related code paths. This does not prove full feature completion or order independence. Review actual source, database contracts and tests before planning replacements or rewrites. Dashboard code already exists and remains review-only unless the user explicitly approves changes.

### Main-only branch governance conflict
The user requires main-only work and no new branches. The GitHub branch listing nevertheless showed multiple existing `team/*` branches, and the repository includes an auto-merge workflow designed for qualifying `team/*` pull requests. Treat this as a governance conflict. Do not create/use more branches, and do not silently delete existing branches or disable workflows. Reconcile automation with the main-only policy through a deliberate, documented governance change.

### Documentation truth
The audited tree did not contain root `README.md`, `PROJECT_GUIDE.md` or `MASTER_ARCHITECTURE.md`, although earlier roadmap text referenced them as governing documents. Create required governing documents or correct those references; never claim absent files exist.

### Mandatory next step
Before writing more speculative feature documents or starting broad UI/backend changes, complete the evidence-based source, Supabase schema/RLS/RPC, business workflow, order dependency, current UI and CI audit described in `REPOSITORY_REALITY_AUDIT_AND_EXECUTION_BASELINE_BN.md`. Every finding must be labelled Verified in source, Tested, Runtime verified, Specified only, Unknown or Blocked.
