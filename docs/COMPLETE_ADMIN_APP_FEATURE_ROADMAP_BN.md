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
**Dashboard-এর বর্তমান calculation, query বা UI user-এর আলাদা অনুমতি ছাড়া পরিবর্তন করা যাবে না।**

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
