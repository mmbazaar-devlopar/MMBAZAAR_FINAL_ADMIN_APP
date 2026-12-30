# MM BAZAAR ADMIN APP — একক Product, Business, UI/UX ও Coding Blueprint

**এই ফাইলই অ্যাপের একমাত্র পূর্ণাঙ্গ product blueprint।** অ্যাপটি কেমন হবে, কী কী থাকবে, কীভাবে ব্যবসা চলবে, তিনটি সেক্টরের নিয়ম, UI/UX, architecture boundary এবং implementation priority এ ফাইলেই নির্ধারিত। Agent-দের আলাদা roadmap, design brief বা architecture file খুঁজে বেড়াতে হবে না। অন্য কোনো পুরোনো document-এর সঙ্গে দ্বন্দ্ব হলে এই ফাইল এবং `PROJECT_GUIDE.md)-এর coding-only নির্দেশ মানতে হবে।

**Repository:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`  
**Branch:** শুধু `main`  
**Execution mode:** শুধু implementation code লেখা। কোনো build, test, check, audit, verification, lint, compile, CI বা runtime command নয়।

---

## 1. পণ্যের পরিচয় ও লক্ষ্য

MM BAZAAR Admin App হবে একটি সমন্বিত Business Operating System, যার মাধ্যমে মালিক ও অনুমোদিত কর্মীরা ব্যবসার দৈনন্দিন কাজ, পণ্য, অর্ডার, স্টক, supplier, reseller, customer, delivery, payment, হিসাব, রিপোর্ট এবং সিদ্ধান্ত একই জায়গা থেকে পরিচালনা করবেন।

এটি তিনটি আলাদা অ্যাপ নয়। একটি অ্যাপের মধ্যে তিনটি স্পষ্ট business workspace থাকবে:
1. **MM BAZAAR** — নিজস্ব ব্যবসা (Own Business)।
2. **MM BAZAAR (Supplier)** — Supplier ও procurement operations।
3. **MM BAZAAR (Reseller)** — Reseller network ও reseller-originated sales।

প্রধান লক্ষ্য:
- অর্ডার থেকে ডেলিভারি, টাকা ও হিসাব পর্যন্ত সম্পূর্ণ traceability।
- প্রতিটি feature ও sub-feature নিজস্ব দায়িত্বে স্বাধীনভাবে পরিবর্তনযোগ্য।
- অপ্রয়োজনীয় ক্লিক ও পুনরাবৃত্তি কমিয়ে দ্রুত, পরিষ্কার, আধুনিক কাজের অভিজ্ঞতা।
- বাংলা-প্রথম, প্রয়োজনে English; ছোট Android ফোন থেকে বড় স্ক্রিন পর্যন্ত responsive UX।
- business policy, permission, money ও stock-এর ক্ষেত্রে নির্ভুলতা ও নিরাপত্তা।
- ভবিষ্যতে automation ও AI সহায়তা, কিন্তু অনুমোদন ছাড়া গুরুত্বপূর্ণ আর্থিক কাজ নয়।

কোনো feature-এর বর্ণনা থাকা মানেই সেটি বর্তমানে code-এ সম্পূর্ণ আছে এমন দাবি নয়। Agent-কে পরবর্তী অসমাপ্ত implementation code লিখতে হবে।

## 2. ব্যবসার operating model

### 2.1 Own Business
MM BAZAAR নিজে পণ্য সংগ্রহ/ক্রয় করে, stock-এর মালিকানা রাখে এবং customer-এর কাছে বিক্রি করে। প্রতিটি পণ্যের purchase cost, অতিরিক্ত খরচ, stock movement, selling price, discount, return, expense ও profit আলাদা source record থেকে হিসাব হবে। Own Business-এর অর্ডার ও আর্থিক ফল Supplier বা Reseller sector-এর সঙ্গে মিশবে না।

### 2.2 Supplier
Supplier হলো পণ্য সরবরাহকারী পক্ষ। Supplier record, verification, quotation, purchase order, goods receiving, quality inspection, supplier invoice, payable, supplier return ও performance history পরিচালিত হবে। Supplier-কে customer/reseller হিসেবে ধরে নেওয়া যাবে না। Procurement record থেকে stock-এ পণ্য আসার প্রতিটি ধাপ traceable হতে হবে।

### 2.3 Reseller
- Reseller নিজের channel/নিজের মাধ্যমে customer-এর order সংগ্রহ করবে।
- পণ্যের provider/source হবে MM BAZAAR।
- MM BAZAAR প্রতিটি পণ্যের নির্ধারিত base selling price দেবে।
- Reseller base price-এর ওপর নিজের profit/margin যোগ করে customer-facing final price নির্ধারণ করবে, তবে অনুমোদিত pricing policy অতিক্রম করতে পারবে না।
- Order-এ reseller identity, customer, source channel, MM BAZAAR base price, reseller margin, final customer price এবং settlement আলাদা field/ledger-এ traceable থাকবে।
- Reseller-এর margin কখনো MM BAZAAR-এর base revenue বা অন্য sector-এর profit-এর সঙ্গে গুলিয়ে ফেলা যাবে না।
- Cancellation, return, refund বা failed delivery হলে সংশ্লিষ্ট margin eligibility ও settlement adjustment স্পষ্টভাবে হিসাব হবে।
- Reseller অন্য reseller-এর order বা customer record দেখতে পারবে না, যদি না নির্দিষ্ট permission থাকে।

### 2.4 Shared data বনাম sector isolation
Product master, customer identity বা common reference data প্রয়োজনমতো shared হতে পারে। কিন্তু transaction ownership, order lifecycle, inventory ownership, price snapshot, revenue, cost, payable, profit, permission এবং reporting sector-aware হতে হবে। Cross-sector transfer হলে source/destination, reason, quantity/value, actor, approval এবং audit history থাকবে।

## 3. App shell ও navigation

অ্যাপ খোলার পর ব্যবহারকারী তার role ও permission অনুযায়ী workspace দেখবেন। UI-তে:
- একটি consistent global app shell।
- স্পষ্ট sector/workspace switcher।
- role-based home/dashboard।
- global search (যে record-এ permission আছে শুধু সেটি)।
- notification ও task/approval inbox।
- quick create/action area।
- recent items ও saved views।
- profile, language, theme ও app settings।
- context-aware navigation; একই feature-এ অপ্রাসঙ্গিক menu নয়।

Navigation structure:
- Overview / Dashboard
- Orders
- Products & Catalogue
- Inventory & Warehouse
- Suppliers & Procurement
- Resellers
- Customers & Support
- Payments & Settlements
- Delivery / Courier
- Finance & Accounting
- Marketing & Promotions
- Reports & Analytics
- Team & Permissions
- Approvals & Activity
- Settings & Integrations

কোনো user-এর permission না থাকলে menu hide করা যথেষ্ট নয়; server/domain layer-এও authorization বাধ্যতামূলক।

## 4. পূর্ণাঙ্গ feature map

### A. Dashboard & Business Command Center
- Consolidated এবং sector-specific overview।
- Today, 7 days, 30 days ও custom period।
- New/pending/processing/shipped/delivered/cancelled/returned order summary।
- Sales, net sales, gross profit, net profit, expense, cash flow ও outstanding।
- Stock health, low stock, out-of-stock, reserved, damaged ও in-transit।
- Supplier delivery/quality metrics; reseller sales/margin/settlement।
- Payment/COD reconciliation, delivery exceptions, support SLA।
- KPI trend, period comparison ও source-record drill-down।
- Widget arrangement, saved layout, actionable alerts ও quick actions।
- প্রতিটি KPI-এর formula ও source lineage নির্দিষ্ট থাকবে।
### B. Product & Catalogue
- Product, category, subcategory, brand, SKU, barcode/QR।
- Variant (size, colour, model), unit, bundle/kit, weight/dimensions।
- ছবি, gallery, description, specification ও attribute।
- Supplier/provider mapping এবং sector availability।
- Cost, base price, sector/channel price, margin information।
- Draft, active, out-of-stock, discontinued, archived state।
- Product revision/history, bulk import/export, duplicate handling।
- Product approval ও media source/rights record।

### C. Supplier & Procurement
- Supplier profile, contact, address, documents, verification।
- Supplier terms, lead time, MOQ, credit terms।
- RFQ, quotation comparison, purchase requisition।
- Purchase order, approval, revision, partial delivery, cancellation।
- GRN, received quantity, QC, discrepancy ও evidence।
- Supplier invoice, payable, debit/credit note ও payment history।
- Supplier return, replacement, dispute ও scorecard।

### D. Own Business Operations
- Purchase planning ও reorder suggestions।
- Receiving, QC, warehouse put-away।
- Own order fulfilment, packing, dispatch।
- Product cost allocation: purchase, transport, packaging ও applicable fees।
- Daily sales/expense close, stock reconciliation।
- Slow-moving, dead, damaged বা expiry-sensitive stock alerts।

### E. Reseller Management
- Application, onboarding, unique ID, verification ও agreement।
- Active, warning, suspended, terminated states।
- Reseller profile, assigned group/territory ও contact।
- Product catalogue access ও availability।
- MM BAZAAR base price, reseller margin, final customer price।
- Product/category/tier-based margin rules only when approved।
- Reseller order capture, customer information ও attribution।
- Margin ledger: pending, eligible, approved, paid, reversed।
- Cancellation/return/refund margin adjustment।
- Settlement batch, payout evidence, statement ও dispute।
- Performance, training, communication ও abuse flags।

### F. Independent Order Management — সর্বোচ্চ modular priority
Orders হবে স্বতন্ত্র domain/module। Own, Supplier-linked procurement এবং Reseller sales-এর order types/policies আলাদা থাকবে; common engine থাকলেও sector policy plug-in/contract দিয়ে নির্ধারিত হবে।

Order sub-features:
- Order creation, draft, source channel, sector, owner, creator ও customer।
- Unique order ID, duplicate prevention, idempotent create/update।
- Order line snapshot: product/SKU/variant, quantity, unit price, discount, charge, tax (যেখানে প্রযোজ্য)।
- Reseller order-এ base price, margin, final price ও reseller attribution snapshot।
- Customer/contact/address capture ও change history।
- Stock availability/reservation/release contract।
- Controlled lifecycle: Draft → Pending → Confirmed → Processing → Packed → Shipped → Delivered; প্রয়োজনে Cancelled, Return Requested, Returned, Refund Pending, Refunded, Replacement।
- Role- ও sector-based state transition।
- Order edit with reason, before/after history।
- Internal note বনাম customer-visible note পৃথক।
- Tag, priority, assignment, attachment ও timeline।
- Packing checklist, package, invoice/label, dispatch manifest।
- Courier tracking, delivery proof, COD status, failed-delivery reason।
- Split shipment/partial fulfilment/backorder only where policy supports।
- Cancellation, return, refund ও replacement linkage।
- Bulk actions-এর আগে preview ও permission-aware confirmation।
- Search by order ID, customer, phone, tracking, payment reference।
- Notification, SLA, exception ও escalation।
- API/service/event contract; অন্য module-এর private table বা internal implementation-এ direct coupling নয়।

প্রতিটি order sub-feature-এর নিজস্ব UI state, domain responsibility, data contract, permission, error handling এবং change surface থাকবে। একটি sub-feature পরিবর্তনে অন্য sub-feature অকারণে বদলানো যাবে না। Shared utility ব্যবহার করলে সেটি stable contract-এর মাধ্যমে হবে।

### G. Inventory & Warehouse
- Warehouse, location, bin এবং SKU/variant stock।
- Available, reserved, damaged, returned, in-transit, quarantine।
- Stock ledger ও immutable movement reference।
- GRN, transfer, issue, dispatch, return, adjustment, write-off।
- Cycle/full stock count, variance investigation।
- Reorder point, safety stock, stock ageing।
- Lot/batch/serial/expiry where applicable।
- Picker/packer assignment ও scan workflow।
- Oversell prevention; stock valuation policy Finance-approved হতে হবে।

### H. Pricing, Discount & Promotion
- Sector/channel/customer/reseller-tier price lists।
- Cost build-up, gross/net margin visibility।
- Effective date, price history, scheduled price।
- Coupon, voucher, bundle, campaign, flash sale, free shipping।
- Eligibility, usage cap, stacking rule ও budget।
- Margin impact preview ও approval record।

### I. Payments, COD & Settlement
- Cash, COD, bank, MFS এবং approved gateway records।
- Payment attempt/reference/status, verification ও evidence।
- Duplicate transaction prevention ও allocation।
- Partial/full refund tracking।
- Gateway/bank/MFS reconciliation।
- Courier COD matching ও settlement।
- Supplier payment, reseller payout, expense payment।
- Discrepancy queue, verifier ও timestamp।

### J. Delivery, Return, Refund & Replacement
- Courier profile, coverage, rates, SLA ও COD terms।
- Shipment, tracking, manifest, pickup/delivery status।
- Delivery fee ও customer disclosure।
- Failed delivery, reattempt, RTO।
- Return request, eligibility, inspection ও disposition।
- Refund approval, method, amount, payment reference।
- Replacement/exchange linked records।
- Courier lost/damaged parcel claim।

### K. Customer CRM & Support
- Customer profile, verified contacts, address, consent/preferences।
- Order/payment/return/ticket/communication timeline।
- Tags, segments, lifetime value, repeat purchase।
- Support inbox, ticket, category, priority, owner, SLA।
- Complaint, refund request, delivery issue, product inquiry।
- Internal note এবং customer reply আলাদা।
- Template, knowledge base, satisfaction feedback।
- Privacy access/correction/export/deletion workflow where applicable।

### L. Marketing & Sales
- Campaign calendar, channel, audience ও budget।
- Product/campaign attribution, coupon ও conversion।
- Ad spend source এবং ROI only when data reliable।
- Content approval ও claim review।
- Consent-based follow-up, repeat purchase।
- Referral/loyalty only after written rules and abuse controls।
- Reseller campaign/approved asset distribution।

### M. Finance & Accounting
- Chart of Accounts ও প্রয়োজনমতো double-entry foundation।
- Sector-wise books/cost centres।
- Sales, COGS, expenses, payable, receivable, commission, tax, capital/liability।
- Invoice, receipt, voucher, journal, debit/credit note।
- P&L, cash flow, balance sheet, trial balance, ledger।
- Budget vs actual, due/aging, cash forecast।
- Daily/monthly close, period lock, correction journal।
- Tax/VAT and approval rules must follow approved local policy।

### N. Team, Roles & Governance
- Admin/employee invite, activation, suspension, offboarding।
- Granular RBAC by sector/module/action/record।
- Least privilege, MFA support, session/device controls।
- Maker-checker for sensitive operations।
- Delegation, approval matrix, deadline ও escalation।
- Activity log, emergency access ও review।

### O. Reports & Analytics
- Sales/order funnel, cancellation, return, AOV, margin।
- Product/category profitability, stock turnover।
- Supplier scorecard, procurement, payable ageing।
- Reseller sales/margin/settlement।
- Payment/COD/refund/reconciliation।
- Courier SLA, RTO, shipping cost।
- Customer cohort, repeat purchase, support SLA।
- Campaign spend/conversion/ROI where reliable।
- Saved reports, sector/date filters, scheduled exports।
- প্রতিটি metric source record-এ drill-down করবে।

### P. Settings & Integrations
- Business profile, language, timezone, currency/number format।
- Sector settings, warehouse, courier, payment, notification provider।
- Approved email/SMS/push/WhatsApp integration।
- Webhook/API configuration, retry log, secret rotation।
- Import/export mapping, feature flags, maintenance settings।
- Integration status ও configuration history।

### Q. Security, Audit & Fraud Prevention
- Order/payment/stock/refund/commission/approval audit trail।
- Actor, timestamp, reason, before/after, source, correlation ID।
- Server-side authorization, database RLS ও API/RPC permissions।
- Rate limit, secret isolation, encryption।
- Suspicious login, refund, discount, stock and reseller activity alerts।
- Duplicate detection, safe retry, evidence retention।
- Customer privacy, data minimization ও access logging।

### R. Platform & Operations
- Versioned database migrations ও documented API contracts।
- Structured logs, metrics, tracing, background jobs/queues।
- Idempotent webhook, retry/backoff, dead-letter queue।
- Pagination, indexing, caching ও performance-aware data loading।
- Feature flags and controlled configuration.
- Backup/recovery concepts and operational visibility।
এই coding phase-এ agent এসবের জন্য কোনো test/build/check/verification চালাবে না।

## 5. UI/UX — visual direction ও interaction standard

### 5.1 Overall visual language
UI হবে premium, modern, clean, business-focused এবং information-dense হলেও clutter-free। পুরোনো generic admin template-এর মতো এলোমেলো card grid নয়। একটি consistent design system থাকবে:
- Clear typography hierarchy; বাংলা text-এর জন্য readable font fallback।
- Consistent spacing scale, grid, radius, border, elevation ও iconography।
- সীমিত semantic colour: primary action, success, warning, danger, neutral।
- Light ও dark theme-ready colour tokens।
- High contrast, legible numbers, clear status badges।
- Data-heavy screen-এ visual noise কম; গুরুত্বপূর্ণ metric ও action স্পষ্ট।
- Decorative animation নয়; purposeful, fast micro-interaction।

### 5.2 Main screen layout
- Top bar: current workspace, global search, notifications, quick create, profile।
- Side navigation: desktop/tablet-এ collapsible; mobile-এ compact drawer/bottom navigation pattern।
- Main content: page title, breadcrumb/context, primary action, filters, content area।
- Optional contextual panel: selected record details, activity, related tasks।
- Global approval/task inbox এবং exception indicator।
- Screen-ভেদে list, table, board, timeline, detail workspace বা analytics layout।

### 5.3 Screen family
- Dashboard: KPI cards, trend charts, actionable exceptions, drill-down।
- List/index: search, filter chips, sort, pagination, saved view, bulk action।
- Detail: summary header, status, key actions, tabs/sections, activity timeline।
- Create/edit form: grouped fields, clear required state, inline help, draft/resume, error summary।
- Workflow: stepper, state transitions, checklist, evidence upload, confirmation।
- Finance: ledger/table first, reconciled totals, filters, source link।
- Reports: KPI definition, date/sector filter, chart/table toggle, export।
- Approval: exact before/after, impact, evidence, approve/reject with reason।
- Settings: grouped configuration, permissions, connection state, change history।

### 5.4 Interaction states
প্রতিটি feature-এ loading, skeleton, empty, populated, error, offline/slow network, permission denied, read-only, saving, success, partial failure এবং destructive confirmation state থাকবে। Form-এ unsaved-change warning, field-level error, keyboard/focus support এবং clear save feedback থাকবে। Bulk action-এর আগে affected item count ও impact preview থাকবে।

### 5.5 Responsive behaviour
- Mobile: one-column, thumb-friendly controls, compact cards, bottom navigation/drawer, sticky primary action।
- Tablet: adaptive navigation, split view, touch-friendly table/list।
- Desktop: collapsible sidebar, dense tables, multi-column workspaces, keyboard shortcuts।
- Landscape/portrait ও ছোট/বড় viewport-এ content overflow নিয়ন্ত্রণ।
- Table mobile-এ card/list conversion বা controlled horizontal scroll।
- Hover-only action নয়; touch, keyboard ও screen reader-এ usable।
- বাংলা/English, date/time, number/currency locale support।
- Slow/unstable network-এ visible state; money/stock operation offline-এ silently commit নয়।

### 5.6 Accessibility
Readable contrast, scalable text, semantic labels, visible focus, logical tab order, screen-reader names, reduced-motion respect এবং যথেষ্ট touch target বজায় রাখতে হবে। WCAG 2.2 AA লক্ষ্য হিসেবে ধরতে হবে।

## 6. Architecture ও feature independence

- Current app is Kotlin Android + Supabase; বর্তমান Android UI framework/pattern অনুসরণ করতে হবে। Source না পড়ে Compose বা অন্য client ধরে নেওয়া যাবে না।
- Domain ownership: Identity/Access, Orders, Catalogue, Inventory, Supplier, Reseller, Payments, Delivery, CRM, Finance, Marketing, Reporting।
- প্রতিটি feature/sub-feature-এর input/output contract ও owner থাকবে।
- Feature-এর private state বা database detail অন্য feature সরাসরি manipulate করবে না।
- Integration হবে explicit interface/service/repository/API/event contract দিয়ে।
- Circular dependency, duplicated business fact ও hidden side effect নিষিদ্ধ।
- Order domain নিজস্ব lifecycle ও immutable price/quantity snapshot-এর মালিক।
- Shared component/utilities ব্যবহার করা যাবে; কিন্তু feature coupling বাড়ানো যাবে না।
- Existing code ও Supabase schema contract না বুঝে একই কাজের duplicate implementation/schema তৈরি করা যাবে না।
- Dashboard protected থাকবে।
- অপ্রয়োজনীয় framework migration বা broad rewrite নয়।

## 7. Business workflow overview

1. Product master ও supplier/provider association তৈরি।
2. Supplier quotation/PO approval, goods receive, QC এবং inventory posting।
3. Catalogue ও approved price configure।
4. Customer order Own Business বা Reseller channel থেকে capture।
5. Order validation, price snapshot, stock availability/reservation।
6. Confirmation, processing, packing, dispatch ও tracking।
7. Delivery/COD/payment update এবং reconciliation।
8. Return/refund/replacement হলে linked workflow ও ledger adjustment।
9. Supplier payable/reseller margin/settlement update।
10. Reports ও dashboard-এ source transaction থেকে হিসাব।
11. Exception, dispute ও approval নির্দিষ্ট owner-এর কাছে route।
12. Daily/monthly close-এ outstanding ও ledger reconciliation।

প্রতিটি workflow-এ actor, permission, state transition, validation, failure path, audit event ও source record থাকবে। বাস্তব ব্যবসার নির্দিষ্ট সীমা বা policy অজানা হলে agent নিজে থেকে বানাবে না।

## 8. Financial/business rules যা অনুমান করা যাবে না

Management-approved rule ছাড়া নিচের মান/নীতি hard-code করা যাবে না:
- Reseller margin floor/ceiling, commission eligibility ও payout cycle।
- Discount, refund, write-off, purchase ও payout approval limits।
- Return window, refund eligibility, shipping cost responsibility।
- Supplier credit terms, purchase budget, tax/VAT।
- Payment/courier provider fees, settlement schedule।
- Stock valuation method, warehouse ownership।
- Role authority, data retention ও legal obligation।

যে অংশে rule অনুপস্থিত, শুধু সেই অংশে configurable boundary/clear TODO রাখবে; স্বাধীন অন্য implementation বন্ধ করবে না।

## 9. Implementation order — code delivery priority

Agent কোনো planning-only phase তৈরি করবে না। এই order কেবল পরবর্তী code task বাছাইয়ের নির্দেশ:
1. App shell, authentication/session, permission ও sector workspace।
2. Catalogue/product foundation।
3. Inventory/procurement ও supplier workflows।
4. Independent Order domain এবং তার sub-features।
5. Payment, delivery, return, refund ও reconciliation।
6. Reseller lifecycle, order attribution, margin ও settlement।
7. CRM/support, finance/accounting, marketing।
8. Reporting, automation ও AI assistance।
9. UX polish, responsive refinement ও platform expansion।

যে feature ইতিমধ্যে source-এ আছে সেটি আবার লিখবে না; পরবর্তী বাস্তব অসমাপ্ত feature-এর code-এ এগোবে। এর জন্য full audit নয়, শুধু প্রয়োজনীয় source/contract পড়বে।

## 10. Blueprint precedence ও change rule

এই ফাইলই product scope, business workflow এবং UI/UX-এর একক বিস্তারিত নির্দেশনা। `PROJECT_GUIDE.md` execution/branch/coding protocol নিয়ন্ত্রণ করে। `AI_AGENT_GOVERNANCE_AND_AUTONOMY_BN.md` agent-এর safety ও permission নিয়ন্ত্রণ করে। কোনো agent নতুন roadmap, design document, audit document বা অতিরিক্ত instruction file তৈরি করবে না, যদি না user সরাসরি বলেন। User-এর নতুন স্পষ্ট সিদ্ধান্ত এই blueprint-এ প্রাসঙ্গিক অংশ update করে এক জায়গায় রাখতে হবে।

**মূলনীতি: পরিকল্পনা নয়, code delivery। একই কাজ দ্বিতীয়বার নয়। main branch-এ ধারাবাহিকভাবে পরবর্তী অসমাপ্ত কাজ।**

---

## 11. বিস্তারিত Master Feature Catalog (সমন্বিত)

> এই অংশে পূর্বের `MASTER_FEATURE_CATALOG_BN.md`-এর বিস্তারিত capability ও acceptance requirements অক্ষত রাখা হয়েছে। উপরের product blueprint-এর সঙ্গে এটি একত্রে পড়তে হবে। কোনো বিষয় পরস্পরবিরোধী হলে Section 10-এর precedence/change rule এবং অনুমোদিত business policy অনুসরণ করতে হবে।

**Status:** Target product specification / implementation backlog source  
**Version:** 2.0 | **Repository:** MMBAZAAR_FINAL_ADMIN_APP | **Branch:** main only

এই catalog-এ লক্ষ্য-ফিচারগুলোর বিস্তৃত তালিকা দেওয়া হয়েছে। এটি live implementation-এর প্রমাণ নয়। প্রতিটি item-এর status আলাদা backlog/issue-তে রাখতে হবে: Planned, Ready, In Progress, Review, Done, Blocked, Deferred। ব্যবসার লিখিত অনুমোদন ছাড়া কোনো অনির্ধারিত policy-কে code-এ hard-code করা যাবে না।

## 0. Product-wide capability requirements

সব business module-এ যেখানে প্রযোজ্য সেখানে:
- Unique identifier, lifecycle/status, owner, created/updated metadata।
- Search, filter, sort, pagination, saved views, column chooser।
- Detail view, activity timeline, notes, attachments, related records।
- Create/edit/view/archive permission; sensitive action-এ separate permission।
- Server-side validation, duplicate detection, idempotency, concurrency handling।
- Loading, empty, error, offline, stale data, permission denied, success state।
- Bulk action-এর আগে preview, affected-record count, validation report ও confirmation।
- CSV/XLSX/PDF export/import with field-level permissions, formula-injection protection, file size/type validation।
- Audit trail: actor, timestamp, action, reason, source, before/after values, correlation ID।
- Notification preference, escalation and SLA where applicable।
- Responsive layout, keyboard/touch accessibility, localization।
- API contract, domain events, test cases, operational metrics and docs।

## 1. Business workspace & sector control
1.1 Workspace switch: Own Business / Supplier Operations / Reseller Operations / Consolidated View (authorized roles only)।  
1.2 Sector context persisted per session but revalidated server-side on every request।  
1.3 Sector-specific dashboard, data scopes, navigation, quick actions, report presets।  
1.4 Sector metadata on transactions: sector_id, source_channel, ownership, created_by, attribution।  
1.5 Consolidated view must not merge ledgers or hide inter-sector transfers.  
1.6 Sector transfer workflow: request, reason, source/destination, stock/value snapshot, dual approval, ledger entries, audit.  
1.7 Sector-level feature flags and role assignments.  
1.8 Unauthorized sector switching must fail closed and create security event.

## 2. Executive command center
2.1 KPI tiles: gross orders, net completed orders, net sales, gross profit, net profit, cash, receivables, payables, refund liability.  
2.2 Operations tiles: pending confirmation, aging orders, packing queue, shipments delayed, failed delivery, returns waiting inspection.  
2.3 Inventory tiles: low stock, stockout, reserved stock, damaged stock, stock variance, reorder suggestions.  
2.4 Supplier tiles: PO awaiting approval, overdue delivery, GRN mismatch, invoice discrepancy, supplier defect trend.  
2.5 Reseller tiles: new applications, active resellers, flagged orders, unsettled margin, payout due.  
2.6 Customer tiles: new tickets, SLA breach, high-priority complaint, repeat buyer and churn-risk indicators (only where data supports).  
2.7 Finance tiles: cash position, daily collection, COD pending, reconciliation mismatch, expense vs budget.  
2.8 Date range, comparison period, sector, channel, warehouse, product category filters.  
2.9 Drill-down from every metric to filtered source records.  
2.10 Dashboard widget customization, role-specific layouts and saved views.  
2.11 Alert center with severity, owner, acknowledgement, resolution and linked record.  
2.12 KPI definitions and calculation version must be visible; no unexplained number.  
2.13 Dashboard is read-only unless a specific action is explicitly designed and permissioned. Existing dashboard calculation changes require user approval.

## 3. Product information management (PIM)
3.1 Product master: internal ID, SKU, barcode, name, short/long description, brand, status.  
3.2 Taxonomy: category tree, attributes, product type, tags, collections.  
3.3 Variant matrix: size, color, model, pack size, material, other configurable attributes.  
3.4 Media library: image/video/document, alt text, source, usage rights, sort order, compression.  
3.5 Specification fields by category; mandatory-field templates.  
3.6 Unit of measure, conversion and pack configuration.  
3.7 Supplier mappings and supplier-specific SKU/cost/lead time/MOQ.  
3.8 Sector-specific product availability and ownership model.  
3.9 Cost history, landed cost components and cost revision approvals.  
3.10 Price lists, base price, channel price, reseller floor/ceiling and effective dates.  
3.11 Product lifecycle: draft, pending review, active, paused, out of stock, discontinued, archived.  
3.12 Duplicate SKU/barcode detection and merge process with audit.  
3.13 Bulk import with dry-run, row-level errors, duplicate policy and rollback plan.  
3.14 Bulk edit with preview and permission check.  
3.15 Product approval workflow, scheduled publishing and revision history.  
3.16 Product bundles/kits, component availability and bundle stock calculation.  
3.17 Product compatibility/accessories/cross-sell relationships.  
3.18 Product profitability, sell-through, return/defect and stock-age analysis.  
3.19 Product claim review: avoid misleading guarantees, unsupported specifications or unauthorized brand claims.  
3.20 Product archive must preserve historical order line snapshots.

## 4. Category, attribute & catalog governance
4.1 Category/subcategory hierarchy with active/inactive and sort order.  
4.2 Attribute dictionary with type, allowed values, validation and category mapping.  
4.3 Required attribute templates and completeness score.  
4.4 Category-specific product import/export template.  
4.5 Category-level default return/handling requirements only when policy is approved.  
4.6 Change impact preview for category rename/move/deactivation.  
4.7 Prevent deleting categories referenced by active products/orders; archive instead.

## 5. Supplier relationship management
5.1 Supplier application, identity/business verification, contact and address.  
5.2 Supplier type, category coverage, service area and risk status.  
5.3 Document vault: trade/identity documents where lawful, contract, tax and bank proof; restricted access.  
5.4 Contact persons, communication log, meeting notes and reminders.  
5.5 Supplier terms: lead time, MOQ, credit days, delivery terms, return/defect policy.  
5.6 Supplier scorecard: on-time %, defect %, fill rate, price variance, response time, dispute rate.  
5.7 Supplier product mapping, alternate supplier and dependency concentration.  
5.8 Supplier status: prospect, under review, approved, conditional, suspended, blacklisted, archived.  
5.9 Periodic review, expiry reminders and re-verification.  
5.10 Supplier complaint, quality claim, corrective action and dispute evidence.  
5.11 Supplier portal/access is optional future scope; if enabled, isolate supplier's own data only.

## 6. Procurement & purchase workflow
6.1 Purchase requisition from reorder suggestion/manual request.  
6.2 Budget availability and approval limit check.  
6.3 RFQ creation, supplier invitations, quote comparison and negotiation log.  
6.4 Purchase order with lines, quantity, unit cost, taxes/charges, promised date, delivery address, terms.  
6.5 PO revision, partial approval, split supplier PO, cancellation and change reason.  
6.6 PO status: draft, submitted, approved, sent, acknowledged, partially received, received, closed, cancelled.  
6.7 Delivery appointment and expected inbound tracking.  
6.8 GRN from PO, over/under delivery tolerance, damaged/short/extra quantity.  
6.9 Quality inspection checklist, sample size and disposition.  
6.10 Supplier invoice matching: PO vs GRN vs invoice (three-way match).  
6.11 Discrepancy queue, debit note/credit note and supplier claim.  
6.12 Landed cost allocation across products using approved allocation basis.  
6.13 Supplier return and replacement shipment.  
6.14 Purchase analytics: spend, price trend, lead time, defect and supplier concentration.

## 7. Inventory & warehouse management (WMS)
7.1 Multiple warehouses, zones, aisles, shelves, bins and location labels.  
7.2 Stock by SKU/variant/location/lot/serial/condition.  
7.3 Stock states: available, reserved, picked, packed, in-transit, damaged, returned, quarantine, written-off.  
7.4 Inventory ledger with immutable movement records.  
7.5 Inbound receiving, put-away task and scan confirmation.  
7.6 Outbound picking waves, pick list, picker assignment and scan verification.  
7.7 Packing station, weight/dimension capture and package ID.  
7.8 Warehouse-to-warehouse transfer request, dispatch, in-transit and receipt confirmation.  
7.9 Stock reservation and release with expiry and order reference.  
7.10 Cycle count plans, blind count, recount and variance approval.  
7.11 Stock adjustment reason codes and maker-checker approval.  
7.12 Damage/quarantine inspection, disposal and write-off evidence.  
7.13 Batch/lot/serial/expiry tracking when applicable to product category.  
7.14 Reorder point, safety stock, lead-time demand and suggested purchase quantity.  
7.15 Stock ageing, turnover, dead stock and forecast.  
7.16 Stock valuation method set by Finance; preserve historical valuation.  
7.17 Negative stock prevention unless an approved exception policy exists.  
7.18 Inventory reconciliation against orders, returns, GRN and transfer ledgers.

## 8. Independent Order Management System (OMS)
8.1 Order capture from approved channels: admin, website, user app, reseller, phone/manual, future marketplace.  
8.2 Channel attribution, sector ownership, creator, customer, reseller and campaign reference.  
8.3 Unique order number, idempotency key and duplicate detection.  
8.4 Order header and immutable line snapshots: product name/SKU/variant/price/discount/tax/fees at purchase time.  
8.5 Customer identity/contact/address verification and delivery instruction.  
8.6 Order state machine with allowed transitions and transition guards.  
8.7 Configurable statuses without allowing arbitrary invalid transitions.  
8.8 Confirmation queue, call verification result and contact attempt log.  
8.9 Risk flags: repeated cancellation, suspicious address/phone, abnormal quantity/value.  
8.10 Stock reservation, reservation expiry, backorder and out-of-stock handling.  
8.11 Split order, partial shipment and multiple package tracking.  
8.12 Order edit with version check, reason, permission and before/after audit.  
8.13 Cancellation request, approval, restock/release reservation and payment reversal.  
8.14 Picking, packing, QC checklist, invoice and dispatch manifest.  
8.15 Courier assignment, tracking, delivery attempt and proof of delivery.  
8.16 COD amount snapshot, collected amount and courier settlement linkage.  
8.17 Failed delivery reason, reattempt, return-to-origin and customer contact.  
8.18 Return request, inspection, replacement and refund link.  
8.19 Internal note vs customer-facing note; secure attachments.  
8.20 Bulk confirmation/assignment/print with dry-run and partial-failure report.  
8.21 Order timeline, event log, linked payment, stock, shipment, ticket and ledger.  
8.22 SLA aging, queue priority, assignment and escalation.  
8.23 Order search by ID, phone, customer, SKU, tracking, payment reference.  
8.24 Export with PII masking and permission-based field selection.  
8.25 Offline mode may save draft only; no silent offline confirmation/payment/stock mutation.  
8.26 Order domain owns lifecycle and snapshot; integration via API/events, not cross-module table edits.  
8.27 Recovery tools for stuck states with approval, idempotency and audit.

## 9. Customer & CRM
9.1 Customer profile, unique identity resolution and duplicate merge workflow.  
9.2 Phone/email verification state; multiple contacts and addresses.  
9.3 Customer timeline across orders, payments, returns, tickets and consented communication.  
9.4 Tags, segments, customer groups and saved filters.  
9.5 First-time/repeat buyer, purchase frequency, AOV and lifetime value definitions.  
9.6 Customer notes with visibility classification.  
9.7 Communication preference, consent source, timestamp and opt-out.  
9.8 Customer support case creation from order/product/payment.  
9.9 Complaint reason, severity, owner, SLA and escalation.  
9.10 Refund/return status visibility with role-based controls.  
9.11 Customer data correction, export, retention and deletion workflow subject to legal obligations.  
9.12 Fraud/abuse flags with review, evidence and appeal path; avoid unsupported automated accusations.

## 10. Reseller network & reseller commerce
10.1 Reseller application, verification, approval, agreement and policy acceptance.  
10.2 Unique Reseller ID, referral source, onboarding checklist and training status.  
10.3 Reseller tier, territory, status and assigned manager.  
10.4 Reseller-only catalog visibility and product eligibility.  
10.5 MM BAZAAR base price, minimum allowed customer price, margin type and permitted range.  
10.6 Fixed amount/percentage margin configuration with effective date and product/category scope.  
10.7 Price quote preview and customer-facing quote generation.  
10.8 Reseller order capture through own channel; attribution cannot be edited without audit.  
10.9 Customer ownership/contact handling and privacy boundaries.  
10.10 Order status visibility limited to reseller's own orders.  
10.11 Margin calculation snapshot at order acceptance; policy changes do not rewrite past orders.  
10.12 Commission eligibility based on approved delivered/settled state per policy.  
10.13 Cancellation/return/refund margin reversal or adjustment.  
10.14 Reseller wallet/statement as accounting view, not unbacked stored value.  
10.15 Settlement batch, payout approval, payment proof and reconciliation.  
10.16 Reseller invoices/statements, downloadable reports and dispute process.  
10.17 Fraud indicators: self-referral abuse, fake orders, repeated returns, margin manipulation.  
10.18 Warning/suspension/termination with reason, evidence, approval and review.  
10.19 Reseller performance: sales, delivered rate, return rate, customer complaints, net margin.  
10.20 Reseller announcement, policy update acknowledgement and support tickets.

## 11. Pricing, promotion & commercial rules
11.1 Price list by sector, channel, customer group, reseller tier and date.  
11.2 Landed cost calculator with cost component traceability.  
11.3 Minimum margin guardrail and loss-making order warning.  
11.4 Price history and dual approval for high-impact price changes.  
11.5 Coupon/voucher code, usage limits, validity, eligibility and stacking policy.  
11.6 Bundle, quantity discount, tier pricing and free-shipping campaign.  
11.7 Campaign budget, owner, approval, start/end schedule and auto-expiry.  
11.8 Promotion preview: order impact, gross margin and maximum liability.  
11.9 Discount override with reason and approval threshold.  
11.10 Reseller margin cannot be silently overwritten by public campaign unless rule says so.  
11.11 Promotion performance by attributed channel and net contribution, not vanity sales only.

## 12. Payment, collection & settlement
12.1 Payment methods: cash, COD, bank transfer, MFS and approved gateway adapters.  
12.2 Payment intent/attempt, reference, payer, amount, currency, status and verification source.  
12.3 Partial payment, multiple tender and payment allocation rules.  
12.4 Duplicate transaction/reference detection and idempotent webhook handling.  
12.5 Payment mismatch/dispute queue and reconciliation evidence.  
12.6 Refund full/partial, reason, approval, destination and provider reference.  
12.7 COD expected/collected/settled/short/held state and courier statement matching.  
12.8 Bank/MFS statement import and matching suggestions.  
12.9 Daily cash closing, cash drawer and handover record.  
12.10 Supplier payable and reseller payout with approval and proof.  
12.11 Payment gateway fees, chargebacks and failed transaction analysis.  
12.12 Sensitive account details masked; no credential or OTP storage.  
12.13 Payment ledger must be append-only/corrected by reversal entries, not destructive edits.

## 13. Delivery & courier operations
13.1 Courier directory, service coverage, price matrix, COD fee, SLA and contract metadata.  
13.2 Delivery zone, remote-area surcharge and estimated delivery promise.  
13.3 Shipment creation, label, manifest, pickup and tracking.  
13.4 Multi-package, partial shipment and shipment reattempt.  
13.5 Tracking event ingestion, webhook verification and event deduplication.  
13.6 Failed delivery, customer unavailable, wrong address, refusal, courier issue reason.  
13.7 Return-to-origin tracking, parcel condition and charge allocation.  
13.8 Courier COD collection, remittance, fee and settlement reconciliation.  
13.9 Lost/damaged parcel claim and evidence.  
13.10 Courier performance scorecard and service selection report.

## 14. Return, refund, replacement & warranty
14.1 Policy configuration by category/product/channel only after management approval.  
14.2 Return request window, reason, proof, eligibility and exception approval.  
14.3 Return merchandise authorization (RMA) and unique case ID.  
14.4 Pickup/drop-off, tracking and received confirmation.  
14.5 Inspection checklist, condition grade and disposition.  
14.6 Restock, repair, quarantine, supplier claim or write-off.  
14.7 Refund amount calculation: item, discount, delivery, fees, partial quantities.  
14.8 Refund approval matrix and payment execution record.  
14.9 Replacement/exchange order linked to original order.  
14.10 Warranty/repair case and supplier responsibility where applicable.  
14.11 Return reason analytics and root-cause action.  
14.12 Commission, stock, tax and accounting adjustment must reconcile.

## 15. Finance, accounting & treasury
15.1 Chart of Accounts and accounting period.  
15.2 Double-entry ledger design and balanced journal validation.  
15.3 Sales, COGS, purchase, expense, payroll, asset, liability, capital and tax.  
15.4 Separate sector cost centres and inter-sector transaction accounts.  
15.5 Supplier payable, reseller payable, receivable, customer refund liability.  
15.6 Cash/bank/MFS accounts, transfer and reconciliation.  
15.7 Invoice, receipt, voucher, journal, debit/credit note and attachment.  
15.8 Expense request, approval, petty cash, recurring expense and budget.  
15.9 Profit & Loss, Balance Sheet, Cash Flow, Trial Balance and General Ledger.  
15.10 Budget vs actual, cash forecast, payable aging and receivable aging.  
15.11 Period closing, lock, correction journal and reopening approval.  
15.12 Tax/VAT configuration only after local professional validation.  
15.13 Financial audit pack and source-document traceability.  
15.14 No silent deletion/edit of posted transactions; use reversal/correction entries.

## 16. HR, team & workforce operations
16.1 Employee profile, employment status and emergency contact access controls.  
16.2 Role, department, manager, location and responsibility assignment.  
16.3 Invitation, activation, suspension, leave and offboarding checklist.  
16.4 Shift/attendance integration only if required and lawful.  
16.5 Task queue, workload, owner, deadline and backup owner.  
16.6 Training materials, policy acknowledgement and competency checklist.  
16.7 Performance metrics must be transparent and role-relevant.  
16.8 Access removal, token/session revocation and asset handover on exit.

## 17. Customer service & communication center
17.1 Unified ticket inbox from approved channels.  
17.2 Ticket type, category, priority, SLA, owner and escalation.  
17.3 Saved replies, templates, internal notes and approval for sensitive replies.  
17.4 Order-aware context and timeline.  
17.5 Call attempt log and outcome codes.  
17.6 Email/SMS/push/WhatsApp adapter with consent and provider policy.  
17.7 Notification queue, delivery status, retry and dead-letter monitoring.  
17.8 Customer satisfaction survey and complaint root-cause tracking.  
17.9 Knowledge base, FAQ and internal SOP search.

## 18. Marketing, growth & retention
18.1 Campaign planning calendar, owner, budget and approval.  
18.2 Channel/source/UTM tracking and attribution rules.  
18.3 Coupon, referral and loyalty rules with anti-abuse constraints.  
18.4 Content/creative asset approval and rights record.  
18.5 Product launch checklist and campaign landing-page references.  
18.6 Repeat-purchase reminders only with lawful consent.  
18.7 Abandoned cart/order follow-up with frequency cap and opt-out.  
18.8 Customer segmentation and cohort analysis.  
18.9 Campaign ROI using verified spend and net contribution.  
18.10 Reseller marketing kit and approved product assets.

## 19. Reports, analytics & decision intelligence
19.1 Sales/order funnel, channel and sector performance.  
19.2 Product/category/variant profitability and sell-through.  
19.3 Inventory ageing, turnover, stockout and forecast.  
19.4 Supplier spend, delivery, quality and price variance.  
19.5 Reseller activity, attributed sales, margin and settlement.  
19.6 Payment channel, reconciliation, COD and refund.  
19.7 Courier delivery SLA, RTO, claims and cost.  
19.8 Customer repeat rate, cohort, complaint and service SLA.  
19.9 Marketing spend, conversion, CAC and ROI where data is trustworthy.  
19.10 Finance statements, cash forecast and budget variance.  
19.11 Custom report builder with governed fields and permission filters.  
19.12 Scheduled report, export history and delivery log.  
19.13 Every metric has formula, denominator, exclusions, timezone and source lineage.  
19.14 Data quality dashboard for missing/duplicate/orphan records.

## 20. Governance, approval & workflow engine
20.1 Configurable approval matrix by action, amount, sector and role.  
20.2 Maker-checker for refund, payout, stock write-off, large discount and PO.  
20.3 Sequential/parallel approval, delegation and escalation.  
20.4 Approval comment, rejection reason, expiry and resubmission.  
20.5 Policy version and effective date.  
20.6 Workflow state history and immutable decision evidence.  
20.7 Emergency override with justification and retrospective review.  
20.8 No user may approve their own request where segregation-of-duties policy forbids it.

## 21. Notifications, tasks & calendar
21.1 In-app notification center with read/unread and priority.  
21.2 Task assignment, due date, reminder, dependency and status.  
21.3 Calendar for PO arrival, campaign, payout, supplier review and due date.  
21.4 SLA timer and escalation schedule.  
21.5 User preference, quiet hours and channel selection.  
21.6 Notification deduplication, retries and failure queue.  
21.7 Avoid sending sensitive PII in push/email body.

## 22. Document & file management
22.1 Secure attachments linked to business records.  
22.2 File type/size validation, malware scanning integration where available.  
22.3 Access policy inherited from parent record plus explicit restrictions.  
22.4 Version history, uploader, timestamp and retention class.  
22.5 Invoice/receipt/packing slip/statement PDF generation.  
22.6 Export watermark and sensitive-data classification.  
22.7 Signed agreements and policy acknowledgements.

## 23. Settings, master data & integration hub
23.1 Business profile, sector config, timezone, locale and currency.  
23.2 Tax/fee/rounding settings with effective date and approval.  
23.3 Warehouse, courier, payment, notification and accounting provider setup.  
23.4 API credentials stored in secret manager; rotate/revoke workflow.  
23.5 Webhook registration, signature verification, replay protection and event log.  
23.6 Integration health, latency, last success and failure queue.  
23.7 Import mapping, dry-run, validation, duplicate handling and rollback.  
23.8 Feature flags and staged rollout.  
23.9 Sandbox/test provider mode separated from production.

## 24. Identity, access, privacy & security
24.1 Individual account only; shared staff login prohibited.  
24.2 MFA, password policy, session/device list and revocation.  
24.3 RBAC + sector scope + record-level permissions where needed.  
24.4 Least privilege and deny-by-default.  
24.5 Server-side authorization, database RLS and API/RPC policy tests.  
24.6 Sensitive field masking and access logging.  
24.7 Login anomaly, brute force, impossible travel and suspicious session alert where supported.  
24.8 Rate limiting, CSRF/XSS/SQL injection protections according to stack.  
24.9 Encryption in transit/at rest, secrets management and key rotation.  
24.10 Privacy consent, purpose limitation, retention and data-subject request workflow.  
24.11 Security incident register, containment, evidence, recovery and notification process.  
24.12 Dependency scanning, vulnerability management and periodic access review.

## 25. System administration & observability
25.1 System health, API latency, error rate, uptime and queue depth.  
25.2 Structured logs with correlation/request IDs; redact secrets and PII.  
25.3 Crash/error monitoring and release version tracking.  
25.4 Background job status, retry, dead-letter queue and safe replay.  
25.5 Database backup status, restore drill and recovery objectives.  
25.6 Storage usage, media processing and export job monitoring.  
25.7 Maintenance mode and service status communication.  
25.8 Admin action log and system configuration history.  
25.9 Incident severity, owner, timeline, root cause and prevention.

## 26. Data lifecycle & migration
26.1 Data dictionary, ownership, classification and retention.  
26.2 Import legacy data with mapping, dry-run, row-level errors and reconciliation.  
26.3 Preserve legacy IDs as external references where required.  
26.4 Migration checkpoints, backup, rollback and duplicate strategy.  
26.5 Data quality rules: uniqueness, referential integrity, valid state and required fields.  
26.6 Archive strategy and retention lock for financial/audit records.  
26.7 Deletion/anonymization only under approved legal retention policy.  
26.8 Historical order/product/price snapshots must remain readable after catalog changes.

## 27. Advanced / later-stage capabilities (not MVP assumptions)
- Multi-currency and multi-country operations after tax/legal validation.
- Multi-company/branch and franchise support.
- Supplier/reseller self-service portals with strict tenant isolation.
- Marketplace/channel connectors.
- Forecasting and replenishment recommendations with explainable inputs.
- AI-assisted support reply drafts, product content suggestions and anomaly triage; human approval for customer-facing or financial action.
- OCR for invoices/receipts with confidence score and human verification.
- Natural-language analytics with row-level permission enforcement.
- Warehouse barcode/QR scanning, Bluetooth printers/scales where hardware is tested.
- Voice input for notes/search where language accuracy is validated.
- Advanced BI warehouse and event analytics.
- Multi-region disaster recovery only when scale and budget justify it.

## 28. Feature acceptance checklist
For each feature confirm:
1. Business owner and actor identified.
2. Sector/data ownership clear.
3. User stories and acceptance criteria approved.
4. State transitions and invalid paths defined.
5. Permission matrix complete and server-enforced.
6. Validation, duplicate and concurrency cases tested.
7. Audit events and evidence defined.
8. Money/stock/accounting effects reconciled.
9. Responsive and accessibility states covered.
10. API/event contract and failure recovery documented.
11. Unit/integration/regression/security tests pass.
12. Monitoring, support SOP and rollback plan ready.
13. Documentation and release notes updated.

## 29. Explicitly prohibited shortcuts
- Do not treat UI hiding as authorization.
- Do not directly mutate another domain's tables to bypass its rules.
- Do not calculate financial truth from client-side totals.
- Do not overwrite historical order price, margin or accounting records.
- Do not delete posted money/stock movements; reverse with traceable entries.
- Do not mark payment as verified from screenshot alone where official verification is available.
- Do not auto-approve high-risk refunds, payouts, stock write-offs or policy exceptions.
- Do not send customer messages without consent/policy checks.
- Do not claim a feature is complete without test evidence.

## 30. Product quality definition
A high-quality admin system is one where every order can be traced end-to-end, every money movement reconciles, every stock movement has a reason, every reseller margin is reproducible, every approval has an accountable actor, every report drills down to source records, and every supported device can complete its intended workflow without losing security or usability.