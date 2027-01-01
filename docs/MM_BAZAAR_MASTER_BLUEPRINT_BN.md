# MM BAZAAR MASTER BLUEPRINT

**Canonical product, business, architecture, operations, finance, UI/UX and delivery specification**
**Repository:** mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP
**Branch:** main
**Language:** বাংলা
**Authority:** এই ফাইলই একমাত্র product/business/architecture/UI/UX blueprint।

## 0. Agent-এর জন্য কর্তৃত্ব ও conflict resolution

এই blueprint-এ সংযুক্ত দুইটি মূল উৎসের সব বিষয়বস্তু রাখা হয়েছে, যাতে কোনো unique requirement হারিয়ে না যায়। প্রথমে দেওয়া MM_BAZAAR_COMPLETE_MASTER_ROADMAP_BN.txt-এর ব্যবসায়িক operating model ও তিনটি স্বতন্ত্র Business Application সংক্রান্ত সিদ্ধান্ত সর্বশেষ ব্যবহারকারী-নির্ধারিত এবং সর্বোচ্চ কর্তৃত্বপূর্ণ। পরের legacy product roadmap-এর কোনো পুরোনো বাক্য, উদাহরণ, diagram বা workspace wording যদি তিনটি সম্পূর্ণ আলাদা application, data ownership, dashboard, navigation, business rule ও ledger-এর সঙ্গে সাংঘর্ষিক হয়, তাহলে এই section এবং প্রথম উৎসের নির্দিষ্ট তিন-app model প্রাধান্য পাবে।

### অপরিবর্তনীয় তিন-app সিদ্ধান্ত

MM BAZAAR Admin App একটি Parent Admin Application। এর ভিতরে তিনটি সম্পূর্ণ স্বতন্ত্র Business Application থাকবে:

1. **MM BAZAAR OWN BUSINESS**
2. **MM BAZAAR SUPPLIER**
3. **MM BAZAAR RESELLER**

এগুলো tab, role, filter বা shared workspace নয়। প্রতিটির পৃথক Dashboard, Navigation, Product, Category, Order, Customer, Inventory/Stock policy, Pricing, Payment, Finance, Reports, Settings, Roles, Permissions, Business Rules, Workflow এবং Data Ownership থাকবে। কোনো business-এর mutable operational record অন্য business-এর record হিসেবে সরাসরি ব্যবহার করা যাবে না। Cross-app sharing কেবল explicit API/event/integration contract দিয়ে হবে; destination app-এ নিজস্ব record ও source reference/correlation ID থাকবে। Shared technical infrastructure ব্যবহার করা যেতে পারে, কিন্তু shared mutable business record বা merged financial ledger নয়। Consolidated overview থাকলে তা governed, read-only, source-labelled aggregation হবে।

### অপরিবর্তনীয় Feature/Function-level Independence

তিনটি Business Application-এর পারস্পরিক স্বাধীনতার পাশাপাশি প্রতিটি Business Application-এর অভ্যন্তরের প্রতিটি Feature, Sub-feature, Function Group এবং Operational Capability-ও নিজস্ব bounded context ও ownership boundary-তে স্বাধীনভাবে maintainable হতে হবে। এই নিয়ম Own Business-এর জন্য বিশেষভাবে non-negotiable এবং Supplier ও Reseller-এর ক্ষেত্রেও একইভাবে প্রযোজ্য।

1. Own Business-এর Product, Category, Procurement, Inventory, Order, Customer, Payment, Delivery, Accounting, Expense, Reports, Settings এবং এই Blueprint-এ নির্ধারিত প্রতিটি অন্য capability নিজস্ব domain responsibility, data ownership, state, permission, workflow, repository contract ও UI destination বজায় রাখবে।
2. কোনো feature অন্য feature-এর private repository, ViewModel, internal state, database mutation path বা business rule সরাসরি access/modify করবে না। Feature-to-feature interaction explicit typed contract, owner-controlled use case, application-scoped orchestrator অথবা versioned domain event দিয়ে হবে।
3. Feature প্রয়োজন অনুযায়ী অন্য feature-এর record reference করতে পারবে, কিন্তু source record-এর owner পরিবর্তন করতে পারবে না। Cross-feature write অবশ্যই owning feature-এর authorized command/use case দিয়ে হবে; source snapshot, correlation ID ও audit trail সংরক্ষণ করতে হবে।
4. Shared UI components, design tokens, formatting, networking/storage adapters, auth/session primitives এবং domain-neutral technical utilities অনুমোদিত। Shared mutable business state, cross-feature business repository, shared operational record বা merged ledger অনুমোদিত নয়।
5. Own, Supplier ও Reseller-এর মধ্যে কোনো feature-এর private data, repository, state বা ledger সরাসরি reuse করা যাবে না। Cross-app interaction কেবল explicit, authorized, auditable integration contract দিয়ে হবে; destination app প্রয়োজনমতো নিজস্ব record/snapshot তৈরি করবে।
6. Feature independence মানে প্রতিটি helper function-কে আলাদা module বা database-এ ভাগ করা নয়। Bounded context, business capability, data ownership এবং change boundary অনুযায়ী modularization করতে হবে; feature-এর অভ্যন্তরীণ helper একই feature-এর মধ্যে থাকতে পারে।
7. Dashboard/report-এর cross-feature projection প্রয়োজন হলে সেটি governed, source-labelled এবং read-only হবে; operational source record বা financial ledger merge করা যাবে না।
8. Feature-এর public contract-এ owner, caller, allowed operation, payload/version, authorization, idempotency, result/error semantics এবং প্রয়োজনীয় audit information নির্ধারিত থাকবে।

এই Feature-level rule সব architecture, UI, database, API, Supabase RLS/RPC, navigation, integration এবং future code implementation-এ বাধ্যতামূলক। PROJECT_GUIDE.md Section 15 execution discipline নির্ধারণ করবে এবং AGENT_PROGRESS_AND_HANDOFF_BN.md-এর সর্বশেষ governing section কাজের বর্তমান queue নির্ধারণ করবে।

### ব্যবসায়িক flow-এর সংক্ষিপ্ত authoritative map

- **Own Business:** MM BAZAAR পণ্য সংগ্রহ/ক্রয়/যোগ করে, stock-এর মালিক হয়, নিজে বিক্রি ও fulfilment/delivery করে এবং customer payment সংগ্রহ করে। Supplier procurement থেকে Own Business stock-এ আনতে receiving/QC/ownership transition প্রয়োজন।
- **Supplier:** supplier API/catalogue/manual entry থেকে supplier product; MM BAZAAR supplier base price-এর ওপর configured percentage যোগ করে বিক্রি করে; order Supplier Business-এ থাকে; supplier-কে order পাঠানো হয়; MM BAZAAR delivery charge supplier-কে দেয়; supplier customer-কে deliver ও payment collect করে; supplier তার product price রাখে এবং agreed share MM BAZAAR-কে cash/bKash/Nagad/Rocket-এ remit করে।
- **Reseller:** Own ও Supplier app-এর অনুমোদিত product feed থেকে Reseller Business-এ নিজস্ব product record; reseller supplied price-এর ওপর নিজস্ব markup যোগ করে বিক্রি করে; order MM BAZAAR Reseller Business-এ আসে; MM BAZAAR fulfil/deliver করে ও customer payment সংগ্রহ করে; policy অনুযায়ী reseller margin manual payout হয়।

কোনো অনির্ধারিত financial, tax, delivery cost, refund, margin eligibility, payout বা stock policy agent অনুমান করবে না। Price/order snapshot, ledger, settlement, audit এবং reversal path আলাদা ও traceable হবে।

## 1. Source preservation and reading order

এই master blueprint-এ নিম্নের উৎসগুলোর পূর্ণ মূল content সংযুক্ত করা হয়েছে:
1. Authoritative business roadmap: MM_BAZAAR_COMPLETE_MASTER_ROADMAP_BN.txt (সম্পূর্ণ সংযুক্তি A)।
2. Detailed product and implementation roadmap: COMPLETE_ADMIN_APP_FEATURE_ROADMAP_BN.md (সম্পূর্ণ সংযুক্তি B)।

কোনো unique detail বাদ দেওয়া হয়নি। পুনরাবৃত্ত বিষয়বস্তু ইচ্ছাকৃতভাবে source-preservation appendix-এ রাখা হয়েছে; agent-এর জন্য উপরের authority rules conflict resolve করবে।

---

# সংযুক্তি A — সম্পূর্ণ ব্যবসা পরিচালনা ও master roadmap

MM BAZAAR ADMIN APP সম্পূর্ণ ব্যবসা পরিচালনা, সফটওয়্যার আর্কিটেকচার, অপারেশন,
ফাইন্যান্স, UI/UX ও বাস্তবায়ন রোডম্যাপ Version: 2.0 | Status: Master Product
& Architecture Roadmap | Language: বাংলা

======================================================================
0. এই রোডম্যাপের কর্তৃত্ব ও মূল সিদ্ধান্ত
======================================================================

এই ডকুমেন্ট MM BAZAAR Admin App-এর পূর্ণাঙ্গ Product, Business, Architecture,
Operations, Finance, Security, UI/UX, Data, Integration, Automation এবং
Delivery Blueprint। এখানে উল্লেখিত কোনো capability-কে ইতোমধ্যে তৈরি বা চালু
আছে বলে ধরে নেওয়া যাবে না। প্রতিটি capability বাস্তবায়নের আগে বর্তমান
codebase, business policy, data model এবং dependency যাচাই করতে হবে।

সবচেয়ে গুরুত্বপূর্ণ স্থায়ী সিদ্ধান্ত:

MM BAZAAR ADMIN APP হলো একটি Parent Admin Application, যার ভিতরে তিনটি
সম্পূর্ণ স্বতন্ত্র Business Application থাকবে:

1.  MM BAZAAR OWN BUSINESS
2.  MM BAZAAR SUPPLIER
3.  MM BAZAAR RESELLER

এগুলো শুধু তিনটি tab, role, sector filter বা workspace নয়। প্রতিটি নিজস্ব
অ্যাপ্লিকেশন-সদৃশ স্বতন্ত্র ব্যবসা পরিচালনা ব্যবস্থা। প্রতিটির আলাদা Dashboard,
Navigation, Product, Category, Order, Customer, Inventory/Stock policy,
Pricing, Payment, Finance, Reports, Settings, User Roles, Permissions,
Business Rules, Workflow এবং Data Ownership থাকবে।

কোনো একটি অ্যাপের business record অন্য অ্যাপের নিজস্ব record হিসেবে সরাসরি
ব্যবহৃত হবে না। প্রয়োজনীয় যোগাযোগ হবে নির্দিষ্ট, অনুমোদিত Integration
Contract, API বা Event-এর মাধ্যমে। Source এবং destination উভয় পাশে
প্রয়োজনমতো নিজস্ব রেকর্ড তৈরি হবে এবং reference/correlation ID দিয়ে সম্পর্ক
থাকবে।

Parent App-এর দায়িত্ব: - Authentication ও কেন্দ্রীয় পরিচয় যাচাই। - তিনটি
অ্যাপের প্রবেশদ্বার ও app launcher। - অনুমোদিত কেন্দ্রীয় user/app access
administration। - তিন অ্যাপের পৃথক access ও security policy enforce করা। -
প্রয়োজন হলে সীমিত, অনুমোদিত consolidated executive overview। - Cross-app
integration governance ও audit। - কোনো অ্যাপের operational dashboard বা
ledger-কে অন্য অ্যাপের সঙ্গে মিশিয়ে না ফেলা।

Parent App-এর একটি Main Launcher থাকবে। সেখান থেকে অনুমোদিত ব্যবহারকারী
তিনটি অ্যাপের যেকোনো একটিতে প্রবেশ করবেন। প্রতিটি অ্যাপে প্রবেশের পর সেই
অ্যাপের নিজস্ব সম্পূর্ণ Navigation ও Dashboard খুলবে।

====================================================================== 1.
BUSINESS MODEL: তিনটি ব্যবসার নির্দিষ্ট কার্যপদ্ধতি
======================================================================

1.1 MM BAZAAR OWN BUSINESS

এটি MM BAZAAR-এর নিজস্ব ব্যবসা। - পণ্য MM BAZAAR নিজে তৈরি/সংগ্রহ/ক্রয়/যোগ
করে। - পণ্যের মালিকানা ও নিজস্ব stock MM BAZAAR-এর। - নিজস্ব product
catalogue, category, SKU, variant, cost ও selling price থাকবে। - MM
BAZAAR নিজেই customer-এর কাছে বিক্রি করবে। - Order MM BAZAAR OWN
BUSINESS-এর নিজস্ব Order System-এ থাকবে। - MM BAZAAR নিজেই order
processing, packing, dispatch ও delivery পরিচালনা করবে। - Customer-এর
payment MM BAZAAR সংগ্রহ করবে। - Own Business-এর sales, cost, expense,
refund, stock, profit ও accounting সম্পূর্ণ নিজস্ব ledger-এ থাকবে। -
Supplier থেকে কেনা পণ্য Own Business-এর inventory-তে আনতে হলে
procurement, receiving, QC এবং stock ownership transfer সম্পন্ন হতে হবে।
Supplier-এর Supplier Business record-কে Own Business-এর stock বলে গণ্য
করা যাবে না।

1.2 MM BAZAAR SUPPLIER

এই অ্যাপ Supplier Business Model পরিচালনা করবে। Supplier পণ্য দিতে পারে: -
Supplier API থেকে। - Supplier-এর catalogue থেকে। - MM BAZAAR কর্তৃক
ম্যানুয়ালি যোগ করা supplier product হিসেবে।

Supplier pricing: - প্রত্যেক supplier-এর আলাদা pricing rule/percentage
থাকবে। - Supplier-এর নির্ধারিত base/purchase price-এর ওপর MM BAZAAR-এর
নির্ধারিত percentage যোগ করে customer-facing price নির্ধারণ হবে। -
Supplier-specific percentage, product-specific override, effective date,
rule version ও price snapshot রাখতে হবে। - Formula, delivery cost, tax
বা অন্য charge সম্পর্কে অনুমোদিত business policy ছাড়া অনুমান করা যাবে না।

Supplier order flow: 1. MM BAZAAR নিজের website/app/social media-তে
supplier product বিক্রি করে। 2. Customer order Supplier Business-এর নিজস্ব
Order Management-এ রেকর্ড হয়। 3. MM BAZAAR order supplier-কে supplier
WhatsApp বা supplier app-এর মাধ্যমে পাঠায়। 4. MM BAZAAR supplier-কে
delivery charge প্রদান করে। 5. Supplier সরাসরি customer-এর কাছে পণ্য
deliver করে। 6. Supplier customer-এর কাছ থেকে payment সংগ্রহ করে। 7.
Supplier নিজের product price রাখে। 8. Supplier সম্মত percentage/profit
share MM BAZAAR-কে দেয়। 9. MM BAZAAR-এর share cash, bKash, Nagad বা
Rocket-এ manual remittance হতে পারে। 10. প্রতিটি payable/receivable,
payment, due, evidence, dispute ও settlement Supplier Business-এর নিজস্ব
ledger-এ থাকবে।

Supplier Business-এর উদ্দেশ্য সাধারণ procurement module হওয়া নয়। এটি উপরের
commercial model অনুযায়ী supplier-sourced product sale, supplier
fulfilment, customer collection এবং MM BAZAAR-এর share settlement
পরিচালনা করবে। Supplier-কে procurement supplier, vendor, carrier বা
customer হিসেবে একই identity type-এ জোর করে মেলানো যাবে না; প্রয়োজন হলে
পৃথক role/profile থাকবে।

1.3 MM BAZAAR RESELLER

Reseller Business-এ Reseller MM BAZAAR-এর নিজস্ব পণ্য এবং Supplier
Business-এর অনুমোদিত পণ্য উভয়ই পেতে পারে।

Product sourcing: - Own Business থেকে অনুমোদিত product catalogue feed। -
Supplier Business থেকে অনুমোদিত supplier product feed। - API, reseller
catalogue বা integration দিয়ে reseller-এর website/app-এ বিতরণ। - প্রতিটি
imported/listed product Reseller Business-এ নিজস্ব Product Record হবে। -
Source business, source product ID, source version এবং sync timestamp
reference হিসেবে থাকবে। Reseller-এর product record source record-এর
সরাসরি বিকল্প নয়।

Pricing: - Reseller প্রদত্ত base/supplied price-এর ওপর নিজের percentage বা
অনুমোদিত markup যোগ করে customer-facing price নির্ধারণ করবে। - Reseller
অনুযায়ী আলাদা markup rule থাকবে। - প্রয়োজনে product/category/tier-specific
rule ও override থাকবে। - Order-এ base price, markup percentage/amount,
final price এবং rule version snapshot রাখতে হবে।

Reseller order flow: 1. Reseller নিজের website/app/social media-তে পণ্য
বিক্রি করে। 2. Customer order Reseller-এর channel-এ তৈরি হয়। 3. Reseller
order MM BAZAAR Reseller Business-এ পাঠায়, অথবা অনুমোদিত WhatsApp
workflow দিয়ে জমা দেয়। 4. MM BAZAAR order গ্রহণ, যাচাই, fulfilment ও
delivery পরিচালনা করে। 5. MM BAZAAR সরাসরি customer-এর কাছে পণ্য deliver
করে। 6. MM BAZAAR customer-এর কাছ থেকে payment সংগ্রহ করে। 7. MM
BAZAAR-এর নির্ধারিত base amount/price তার নিজস্ব policy অনুযায়ী থাকবে। 8.
Reseller-এর প্রাপ্য profit/margin MM BAZAAR cash, bKash, Nagad বা Rocket-এ
manual payout করতে পারে। 9. Reseller-এর payable, payout, due, reversal,
dispute ও evidence Reseller Business-এর নিজস্ব ledger-এ থাকবে।

Reseller margin eligibility cancellation, return, refund, failed
delivery, partial fulfilment এবং dispute-এর ক্ষেত্রে স্পষ্ট policy দ্বারা
নির্ধারিত হবে। অনুমোদিত policy ছাড়া payout eligibility অনুমান করা যাবে না।

1.4 তিন ব্যবসার পার্থক্য

OWN BUSINESS: MM BAZAAR owns product/stock → MM BAZAAR sells → MM BAZAAR
delivers → MM BAZAAR collects customer payment.

SUPPLIER: Supplier product source → MM BAZAAR markets/sells → supplier
receives order → MM BAZAAR pays supplier delivery charge → supplier
delivers → supplier collects customer payment → supplier remits MM
BAZAAR share.

RESELLER: Own/Supplier product is exposed to reseller → reseller adds
markup and sells → order reaches MM BAZAAR Reseller Business → MM BAZAAR
fulfils and delivers → MM BAZAAR collects customer payment → MM BAZAAR
pays reseller margin.

কোনো business flow-কে অন্যটির সঙ্গে এক করে ফেলা যাবে না।

======================================================================
2. PARENT ADMIN APP: APPLICATION SHELL
======================================================================

2.1 Main Launcher - MM BAZAAR Admin branding। - তিনটি পৃথক app
card/entry। - প্রতিটি অ্যাপের access status। - role/permission অনুযায়ী অ্যাপ
hide/disable। - recent app ও last visited state। - global
security/session status। - কেন্দ্রীয় notification কেবল
parent-level/security/integration event-এর জন্য। - অ্যাপের নিজস্ব
operational notification সংশ্লিষ্ট অ্যাপেই থাকবে।

2.2 Parent-level capabilities - Authentication entry point। - User
identity and account lifecycle। - App-level entitlement। -
Session/device management। - Cross-app integration registry। -
Integration health summary। - Parent audit trail। - Emergency access
revoke। - Global maintenance notice। - App version and release
information। - Controlled consolidated overview, যেখানে অনুমোদন আছে। -
Data export governance এবং retention policy registry।

2.3 Isolation rule Parent App কোনো তিনটি business-এর Product, Order,
Inventory, Customer, Payment বা Finance data-কে একক mutable database
record-এ একীভূত করবে না। Consolidated view থাকলে সেটি read-only governed
aggregation হবে এবং প্রতিটি সংখ্যার source app, formula, time range ও
freshness দেখাবে।

======================================================================
3. তিনটি স্বতন্ত্র অ্যাপের Dashboard
======================================================================

প্রতিটি অ্যাপের Dashboard আলাদা route, data query, KPI dictionary, widget
configuration, access policy, navigation ও visual identity পাবে। একই
dashboard component reusable হতে পারে, কিন্তু dashboard configuration,
data scope এবং business logic কখনো shared mutable state হবে না।

3.1 OWN BUSINESS Dashboard - আজকের order, pending, processing, shipped,
delivered, cancelled, returned। - Gross sales, net sales, discount,
refund, revenue। - Gross profit, contribution margin, net profit (যে
হিসাবের data আছে)। - Purchase cost, operating expense, delivery
expense। - Cash/bank/mobile financial collection summary। - Stock on
hand, reserved, available, damaged, low stock, out of stock। - Warehouse
receiving, picking, packing ও dispatch queue। - Supplier
purchase/receiving alerts (Own Business procurement context)। - Customer
complaints, returns, refund pending। - Courier delivery performance ও
COD reconciliation। - Daily close, cash variance, stock variance। -
Top/slow-moving products। - Approval queue, critical exceptions ও
tasks। - Date range, branch/warehouse/category/channel filters। - KPI
click করলে source transaction drill-down।

3.2 SUPPLIER Dashboard - Supplier-wise order volume ও status। - Supplier
product sales value ও order count। - Supplier base price, MM BAZAAR
percentage/share calculation। - Supplier-এর কাছ থেকে MM BAZAAR-এর
পাওনা। - Supplier remittance received, pending due, overdue। -
Supplier-কে দেওয়া delivery charge এবং supporting records। - Supplier
fulfilment, delivery success, delay ও failed delivery। - Supplier-wise
collection/remittance performance। - Supplier API/catalogue sync
health। - Product pricing rule changes। - Supplier disputes,
return/complaints ও exceptions। - Supplier reliability/quality
indicators যেখানে evidence আছে। - Pending WhatsApp/app order
acknowledgement। - Supplier statement ও settlement queue। -
Supplier-specific filters এবং drill-down।

3.3 RESELLER Dashboard - Reseller-wise orders, sales attribution ও order
status। - Own-origin vs supplier-origin product split। - Reseller base
price, markup, customer price। - Gross eligible margin, pending,
approved, paid ও reversed margin। - MM BAZAAR-এর reseller payable
liability। - Payout batch, cash/bKash/Nagad/Rocket records। - Reseller
order submission ও fulfilment queue। - Product feed/API sync status। -
Return, cancellation, refund ও failed delivery impact। - Reseller
performance, inactive reseller ও disputes। - Customer/order exception
queue। - Reseller onboarding/verification status। - Reseller-wise
statements ও payout reconciliation।

প্রতিটি dashboard KPI-এর definition, formula, numerator/denominator,
source, period, timezone, currency, refresh time, permissions এবং
drill-down থাকবে। Forecast বা simulation value-কে actual value হিসেবে
দেখানো যাবে না।

======================================================================
4. প্রতিটি অ্যাপের নিজস্ব MODULES
======================================================================

প্রতিটি অ্যাপে প্রয়োজন অনুযায়ী নিচের module থাকবে। নাম কাছাকাছি হলেও প্রতিটি
অ্যাপের module আলাদা bounded context, আলাদা data ownership এবং আলাদা
policy।

A. Dashboard & Command Center B. Products & Catalogue C. Category, Brand
& Attributes D. Pricing & Promotion E. Orders & Order Lifecycle F.
Customers & Customer Support G. Inventory / Stock (business model
অনুযায়ী) H. Warehouse & Fulfilment (যেখানে প্রযোজ্য) I. Delivery / Courier
J. Payments & Collection K. Finance & Accounting L. Returns, Refunds &
Disputes M. Reports & Analytics N. Notifications & Communication O.
Staff, Roles & Permissions P. Tasks, Approvals & Activity Q. Documents &
Attachments R. Integrations & API S. Settings & Business Policies T.
Audit & Compliance U. Automation & AI Assistance V. Data Quality &
System Health

প্রতিটি module-এর ভিতরে list, search, filter, sort, pagination, detail,
create, edit, archive, history, bulk operation, export এবং
permission-aware action থাকবে। প্রযোজ্য নয় এমন capability জোর করে যোগ করা
হবে না।

======================================================================
5. PRODUCT & CATALOGUE MANAGEMENT
======================================================================

5.1 Product master fields - Internal product ID এবং public product ID। -
Name বাংলা/English, slug, short/long description। - Category,
subcategory, brand, tags। - SKU, barcode, QR code, model/MPN। - Product
type: physical, bundle, kit, service (যদি প্রযোজ্য)। - Variant: size,
colour, material, model, capacity ইত্যাদি। - Unit of measure, pack size,
conversion। - Weight, dimensions, shipping attributes। - Images,
gallery, video, media alt text। - Specification, attribute, warranty ও
care information। - Status: draft, pending approval, active, paused, out
of stock, discontinued, archived। - SEO title/meta/slug (online
catalogue integration থাকলে)। - Created/updated actor, timestamp ও
version। - Product source/provenance ও data ownership। - Restricted
product/compliance flags, যেখানে আইনগতভাবে প্রযোজ্য।

5.2 Product lifecycle Draft → validation → approval → active →
paused/discontinued → archived। Delete-এর বদলে archive/soft delete;
transaction-এ ব্যবহৃত product snapshot অপরিবর্তিত রাখতে হবে।

5.3 Catalogue controls - Duplicate detection by
SKU/barcode/name/attribute। - Bulk CSV/XLSX import/export। - Import
preview, validation report ও row-level errors। - Image upload,
compression, storage, CDN, rights/source metadata। - Product revision
diff ও rollback। - Product approval workflow। - Product availability per
app/channel। - Search synonyms, typo tolerance ও filter facets। -
Product feed generation এবং API distribution। - Product data
completeness score। - Price history এবং effective dates।

5.4 Source-aware product integration একটি app থেকে অন্য app-এ product
প্রকাশ করলে destination app-এ local record, source reference, sync
version ও mapping তৈরি হবে। Source product update হলে policy অনুযায়ী
proposed update/automatic safe sync হবে; destination-এর নিজস্ব markup,
status, content বা order snapshot নষ্ট করা যাবে না।

======================================================================
6. OWN BUSINESS: সম্পূর্ণ অপারেশন
======================================================================

6.1 Product sourcing & procurement - Supplier/vendor directory। -
Purchase requisition। - RFQ ও quotation comparison। - Purchase order
creation, approval, revision ও cancellation। - Supplier terms, MOQ, lead
time ও credit terms। - Partial delivery ও backorder। - Goods Received
Note (GRN)। - Quantity/quality inspection। - Short/excess/damaged
receipt। - Supplier invoice matching। - Purchase cost allocation:
freight, packaging, handling ও অনুমোদিত charge। - Supplier return,
replacement, debit/credit note। - Procurement performance ও purchase
history।

6.2 Inventory - Stock by product, variant, warehouse, bin/location ও
lot। - On-hand, available, reserved, committed, in-transit, damaged,
quarantined। - Stock receive, issue, adjustment, transfer, return ও
write-off। - Stock reservation/release। - Batch/lot/serial/expiry
tracking যেখানে দরকার। - FIFO/FEFO/weighted average বা অন্য valuation
method কেবল অনুমোদিত policy অনুযায়ী। - Reorder point, safety stock,
min/max stock। - Cycle count ও full stocktake। - Variance investigation
ও approval। - Stock movement ledger; direct quantity overwrite নয়। -
Negative stock prevention বা controlled exception policy। - Stock
ageing, dead stock, slow-moving analysis। - Inventory valuation
report। - Warehouse/bin mapping ও barcode scan।

6.3 Own order operations - Manual, website, app, social, phone বা
imported order source। - Customer identity deduplication। - Order
confirmation ও fraud/duplicate review। - Stock check/reservation। -
Picking, packing, quality check। - Invoice, packing slip, shipping
label। - Dispatch manifest। - Courier assignment ও tracking। - Delivery
proof, failed attempt ও reattempt। - COD collection reconciliation। -
Partial shipment, split shipment বা backorder যেখানে policy অনুমোদন
করে। - Cancellation, return, refund, replacement। - Order timeline ও
staff assignment।

6.4 Customer service - Customer profile ও contact verification। -
Address book ও delivery instruction। - Order/purchase history। - Consent
and communication preference। - Complaint, ticket, SLA, escalation। -
Return/refund request। - Verified response templates। - Customer
feedback ও product review। - Customer merge only with audit and conflict
handling। - Data access/export/deletion requests under applicable
policy।

======================================================================
7. SUPPLIER BUSINESS: সম্পূর্ণ অপারেশন
======================================================================

7.1 Supplier onboarding - Supplier profile, legal/business name ও unique
ID। - Contact person, phone, email, address ও service area। -
Identity/business documents এবং verification status। - Bank/mobile
wallet payment details with restricted access। - Product categories ও
service capabilities। - Supplier agreement, terms, commission/share
agreement। - Delivery capability, coverage, lead time ও working hours। -
Status: applicant, under review, active, restricted, suspended,
terminated। - Risk flags, review date ও evidence। - Supplier portal/app
access এবং role assignment।

7.2 Supplier product acquisition - API connector configuration। - API
credential vault; secrets কখনো plain text নয়। - Supplier catalogue
import। - Manual product creation। - Mapping of supplier SKU, MM BAZAAR
SKU, variant and attributes। - Duplicate matching ও conflict review। -
Source price, currency, availability, stock indication ও update time। -
Supplier product status এবং sync logs। - Product image/content
validation। - Supplier product availability stale হলে সতর্কতা। - Product
feed version এবং source snapshot।

7.3 Supplier pricing engine - Supplier-specific percentage rule। -
Product-specific override। - Category/group rule if approved। - Fixed
markup বা percentage only if policy allows। - Effective-from/to date। -
Rule priority ও conflict resolution। - Minimum/maximum margin guardrail
only when approved। - Rounding/currency policy। - Price preview before
publish। - Historical rule versions। - Order-level immutable price
snapshot। - Manual override with reason and approval। - Supplier base
price update হলে price impact preview।

7.4 Supplier order management - Order source channel ও customer
details। - Supplier/source product snapshot। - Base price, agreed
percentage, MM BAZAAR share, customer price। - Supplier acknowledgement
status। - WhatsApp message draft/template and delivery log। - Supplier
app/API order submission where available। - Manual order handoff
record। - Supplier acceptance/rejection। - Estimated delivery and status
updates। - Customer address/contact validation। - Delivery charge
payable record from MM BAZAAR to supplier। - Supplier direct delivery
tracking। - Supplier-collected customer payment record। - Failed
delivery, partial fulfilment, cancellation, return and dispute। -
Evidence: message reference, supplier confirmation, delivery proof। -
Supplier/customer communication timeline। - Order-level settlement
eligibility and calculation snapshot।

7.5 Supplier collection and settlement ledger প্রতিটি order-এর জন্য আলাদা
হিসাব: - Customer amount supplier-এর কাছে collected হয়েছে কি না। -
Supplier product price retained। - MM BAZAAR-এর agreed
percentage/share। - MM BAZAAR কর্তৃক supplier-কে দেওয়া delivery charge। -
Supplier-এর কাছ থেকে MM BAZAAR-এর receivable। - Supplier remittance
received amount। - Payment method: cash, bKash, Nagad, Rocket; future
provider only after integration। - Transaction reference,
sender/receiver, date/time, evidence। - Partial payment ও multiple
payment। - Unallocated payment/suspense handling। - Outstanding balance,
due date, ageing। - Supplier statement। - Settlement batch এবং
reconciliation। - Dispute, adjustment, credit/debit note। -
Reversal/correction through compensating entry। - No silent overwrite of
settled amount।

Supplier-এর customer collection এবং MM BAZAAR-এর share collection পৃথক
transaction। Supplier delivery charge payment-ও পৃথক transaction। একই
payment record-এ সব কিছু মিশিয়ে ফেলা যাবে না।

======================================================================
8. RESELLER BUSINESS: সম্পূর্ণ অপারেশন
======================================================================

8.1 Reseller onboarding and lifecycle - Application, referral/source,
unique reseller ID। - Identity/contact/business verification। -
Agreement, terms and policy acceptance। - Training and onboarding
checklist। - Territory/group/tier where approved। - Status: pending,
active, restricted, suspended, terminated। - Login/access and
device/session control। - Profile, support, communication preferences। -
Risk/dispute history with evidence and review।

8.2 Reseller catalogue distribution - Own Business product feed
integration। - Supplier Business product feed integration। - Product
eligibility and channel availability। - Reseller-local product record
creation। - Source app/product ID and source version। -
Reseller-specific title/content/image override within rights। -
Stock/availability freshness indicator। - API key/webhook management। -
Product sync logs and retry queue। - Unpublish/disable when source
unavailable। - No source record mutation from reseller catalogue।

8.3 Reseller pricing and margin - Reseller-specific markup percentage। -
Fixed amount markup if approved। - Product/category/tier-specific rules
where configured। - Price floor/ceiling policy if approved। - Effective
date, version and rule precedence। - Customer-facing final price
preview। - Rounding and currency policy। - Price snapshot at order
submission। - Manual override with reason and approval। - Margin
eligibility policy। - Margin reversal on
cancellation/refund/return/failure per approved rules। - No retroactive
silent change to historic order price or margin।

8.4 Reseller order intake - API, reseller app, website, CSV/manual and
WhatsApp intake। - Unique external order ID and idempotency key। -
Reseller ID and channel attribution। - Customer name, phone, address,
delivery instructions। - Product source and source product reference। -
Base price, reseller markup, final customer price। - Duplicate order
detection। - Validation and incomplete-order queue। - Reseller
confirmation and order acceptance response। - Status mapping between
reseller and MM BAZAAR। - Customer data minimization and access
policy। - Order change/cancellation request with audit trail।

8.5 MM BAZAAR fulfilment for reseller - Product source validation। -
Stock/availability confirmation with source business। - Order
acceptance/rejection and reason। - Own product fulfilment from Own
Business through controlled inter-app request। - Supplier product
fulfilment coordination through Supplier Business। - Delivery assignment
and tracking। - MM BAZAAR customer payment collection record। - Delivery
proof and COD/payment reconciliation। - Customer support and
return/refund handling। - Reseller status notification। - No direct
mutation of source app inventory/order records; integration commands
only।

8.6 Reseller margin and payout - Margin calculation snapshot। - Pending,
eligible, under review, approved, payable, paid, reversed, disputed। -
Reseller payable ledger। - Payout batch। - Cash, bKash, Nagad, Rocket
payment methods। - Transaction reference, recipient verification,
evidence। - Partial payout and multiple payout। - Payout approval and
maker-checker where required। - Unallocated payout and reconciliation। -
Statement and downloadable receipt। - Return/refund/cancellation
adjustment। - Dispute case and resolution। - Reseller balance and
ageing। - Payout history immutable; correction via reversal/adjustment।

======================================================================
9. ORDER MANAGEMENT: তিনটি আলাদা ব্যবস্থা
======================================================================

প্রতিটি অ্যাপের Order Management আলাদা database ownership, order ID
namespace, lifecycle, policy, screens, permission এবং ledger references
পাবে। Common UI library বা shared technical engine ব্যবহার করা গেলেও
business state বা order table একত্র করা যাবে না।

Common order capabilities within each app: - Unique order number and
external reference। - Draft, submitted, accepted, confirmed, processing,
fulfilled, shipped, delivered, cancelled, return requested, returned,
refund pending, refunded, disputed, closed states as applicable। -
Explicit allowed state transition graph। - Order line snapshot with
product, SKU, variant, qty, price, discount, charges। - Address/contact
snapshot। - Order source/channel and attribution। - Staff
owner/assignee। - Notes: internal vs customer-visible। - Attachments,
timeline and audit history। - Validation, duplicate prevention,
idempotency। - Search/filter/sort/pagination। - Bulk operation preview
and approval। - Split/partial fulfilment only where supported। -
Cancellation reason and policy validation। - Return/refund/replacement
linkage। - Order invoice/receipt and document history। - SLA timers and
stuck-order alerts। - Reconciliation status। - Export with access
controls।

Order snapshot immutable financial facts preserve করবে। Product বা price
পরে বদলালেও পুরোনো order-এর original commercial terms পরিবর্তন হবে না।
Correction হলে adjustment event এবং audit trail হবে।

======================================================================
10. DELIVERY, COURIER & RETURNS
======================================================================

প্রতিটি অ্যাপের delivery data ও responsibility আলাদা থাকবে।

10.1 Delivery management - Delivery method and service area। -
Courier/provider registry। - Provider credentials and secure
configuration। - Shipment creation and label। - Tracking ID and status
mapping। - Pickup scheduling। - Dispatch manifest। - Delivery attempt
history। - Proof of delivery: OTP/signature/photo where lawful and
appropriate। - Recipient name and timestamp। - Failed delivery reason
and reattempt। - RTO and return-to-origin। - Delivery charge, payer,
payable and reconciliation। - Courier invoice and claim। - SLA and
courier scorecard। - Manual delivery workflow। - Delivery exception
queue।

10.2 Model-specific responsibility - Own Business: MM BAZAAR delivery
পরিচালনা করে। - Supplier Business: Supplier সরাসরি customer-কে deliver
করে; MM BAZAAR supplier-কে delivery charge দেয়। - Reseller Business: MM
BAZAAR customer-কে deliver করে। কোনো অজানা delivery cost responsibility
নিজে থেকে নির্ধারণ করা যাবে না।

10.3 Returns and refunds - Return request and reason codes। -
Eligibility window configurable by approved policy। - Evidence and
inspection। - Return pickup/receipt। - Restock, quarantine, damaged,
supplier return or disposal decision। - Refund method and approval। -
Partial/full refund। - Replacement/exchange। - Shipping/return cost
allocation per approved policy। - Refund status and payment provider
reference। - Margin/commission/settlement reversal। -
Customer/reseller/supplier communication। - Return analytics and
root-cause analysis।

======================================================================
11. PAYMENT, CASH & COLLECTION
======================================================================

11.1 Payment records - Payment intent, authorization, capture,
collection, settlement, refund। - Cash, bank, card, mobile financial
service and COD where supported। - bKash, Nagad, Rocket manual record
initially; official API integration only when approved and available। -
Transaction reference and provider reference। - Amount, currency, fee,
net amount। - Payer/payee and owning app। - Related order, invoice,
settlement or expense। - Partial and multiple payment। - Failed,
pending, reversed, disputed, refunded state। - Duplicate transaction
prevention। - Evidence/receipt। - Reconciliation and unmatched queue।

11.2 Separation - Own Business customer payment collection। - Supplier
Business supplier-collected customer payment। - Supplier-to-MM BAZAAR
share remittance। - MM BAZAAR-to-supplier delivery charge payment। -
Reseller Business MM BAZAAR customer collection। - MM BAZAAR-to-reseller
margin payout। এগুলো পৃথক payment purpose এবং ledger account-এ থাকবে।

11.3 Cash management - Cash drawer/register। - Opening float, cash
receipt, cash payment, transfer, closing count। - Cash handover and dual
acknowledgement। - Cash variance and investigation। - Deposit and bank
reconciliation। - Petty cash and expense vouchers। - Daily cashier
close। - Cash forecast and cash position।

======================================================================
12. FINANCE, ACCOUNTING & BUSINESS CONTROL
======================================================================

12.1 Accounting foundation - পৃথক app-wise chart of accounts বা isolated
ledger namespace। - Double-entry accounting where applicable। - Journal
entry with balanced debit/credit। - General ledger, sub-ledger and
control accounts। - Accounts receivable and payable। - Sales, cost of
goods sold, inventory, expense, revenue, tax and liability। -
Accrual/cash basis configuration only after accounting policy
decision। - Fiscal year and accounting period। - Period lock and
controlled reopen। - Journal approval and posting। - Reversal and
adjustment entries; no destructive edits। - Trial balance। - Profit and
loss। - Balance sheet। - Cash flow statement। - Account
reconciliation। - Audit export।

12.2 Cost and profitability - Product landed cost and cost allocation। -
Gross margin and contribution margin। - Discount and promotion cost। -
Delivery and payment fees। - Return/refund impact। - Supplier share and
reseller payout liability। - Operating expenses and overhead
allocation। - Product/category/channel profitability। - Profit
calculation definition and version। - No claim of net profit without
complete cost coverage।

12.3 Financial close - Daily sales close। - Cash/COD close। - Payment
provider reconciliation। - Supplier settlement close। - Reseller payout
close। - Inventory valuation close। - Expense review। - Period-end
journal review। - Unmatched/aged balance report। - Approval and close
checklist।

12.4 Tax/legal - VAT/tax configuration only after jurisdiction and
professional review। - Tax invoice/receipt numbering। -
Tax-inclusive/exclusive pricing policy। - Tax report and audit
evidence। - Legal retention and privacy requirements। - Do not hard-code
legal rates without verified current rules.

======================================================================
13. CUSTOMER, CRM & SUPPORT
======================================================================

প্রতিটি অ্যাপের customer data আলাদা থাকবে। প্রয়োজনে একই ব্যক্তি একাধিক অ্যাপে
customer হিসেবে থাকলে cross-app identity matching শুধু explicit
consent/policy, restricted reference ও audit-এর মাধ্যমে হবে।

-   Customer profile and unique local ID।
-   Name, phone, email, address।
-   Verified/unverified contact state।
-   Address validation and delivery notes।
-   Order and interaction history।
-   Consent, marketing preference and communication opt-out।
-   Customer segmentation only from lawful, explainable criteria।
-   Support tickets, categories, priority, SLA।
-   Assignment, escalation and internal notes।
-   Customer-visible conversation।
-   WhatsApp/SMS/email/in-app communication integration।
-   Templates and message delivery status।
-   Complaint and dispute workflow।
-   Refund/return support।
-   Feedback, review and satisfaction।
-   Customer data export/correction/deletion request handling।
-   Duplicate detection and audited merge।
-   Sensitive data masking and role restrictions।

======================================================================
14. MARKETING, SALES & GROWTH
======================================================================

যে অ্যাপে marketing capability প্রয়োজন, সেই অ্যাপের নিজস্ব campaign data
থাকবে। - Campaign planning and calendar। - Channel: website, app,
social, messaging, offline। - Coupon and promotion rules। - Discount
budget and approval। - Product bundles and offers। - Landing/catalogue
campaign references। - Campaign attribution and UTM tracking। - Sales
channel performance। - Customer consent-aware audience। - A/B test and
controlled experiment। - Campaign spend, conversion, CAC/ROAS where
measurable। - Fraud/abuse monitoring। - Promotion margin simulation
before publish। - Campaign pause/expiry and audit। - Reseller referral
and acquisition tracking where relevant।

======================================================================
15. STAFF, TASKS, WORKFLOW & APPROVALS
======================================================================

প্রতিটি business app-এ আলাদা operational team, role, permission এবং
workflow থাকবে। Parent identity system user authentication করতে পারে,
কিন্তু app-specific authorization পৃথক থাকবে।

-   Staff profile and employment/contract metadata as necessary।
-   Role, permission, scope and data ownership।
-   Invite, activate, suspend, revoke।
-   MFA for privileged users।
-   Task assignment, due date, priority and checklist।
-   Shift/attendance only if business requires।
-   SOP and training acknowledgement।
-   Approval inbox।
-   Maker-checker for high-risk actions।
-   Approval limits and delegation।
-   Conflict-of-interest controls।
-   Escalation and SLA।
-   Task comments, evidence and history।
-   Workload and queue distribution।
-   Staff performance measured with fair, transparent metrics।
-   Access review and periodic recertification।

Approval-required examples: - High-value purchase। - Price override। -
Large discount। - Refund/write-off। - Stock adjustment/write-off। -
Supplier settlement। - Reseller payout। - Accounting journal posting। -
Permission escalation। - Integration credential rotation। - Bulk
destructive operation।

Approval limits are configurable and must be management-approved.

======================================================================
16. DOCUMENTS, RECORDS & KNOWLEDGE
======================================================================

-   Product/supplier/reseller agreements।
-   Purchase orders and invoices।
-   Delivery proof and receipts।
-   Payment evidence।
-   Return inspection images।
-   Tax and accounting documents।
-   Staff SOP and training material।
-   Document categories, tags and metadata।
-   Versioning and retention।
-   Access-controlled preview/download।
-   Malware scanning for uploaded files।
-   File type/size validation।
-   Secure signed URL or equivalent access।
-   Document expiry reminders।
-   Legal hold where required।
-   Export package with manifest and audit log।

======================================================================
17. NOTIFICATION & COMMUNICATION CENTER
======================================================================

প্রতিটি app-এর নিজস্ব notification inbox থাকবে। - In-app, push, email,
SMS, WhatsApp channel adapters। - Event-based notification templates। -
Bangla/English localization। - Delivery/read status where provider
supports। - Retry, dead-letter and failure log। - User preferences and
quiet hours। - Critical alert escalation। - Deduplication and rate
limiting। - Sensitive content minimization। - Notification deep link
must re-check authorization। - Message audit and consent compliance। -
Provider outage fallback। - No secret, OTP or full sensitive payment
detail in logs।

======================================================================
18. REPORTS, ANALYTICS & BUSINESS INTELLIGENCE
======================================================================

প্রতিটি app-এর পৃথক report catalogue, KPI dictionary, query scope এবং
export permission থাকবে।

Common report types: - Sales/order report। - Product/category
performance। - Inventory/stock movement। - Delivery/courier
performance। - Payment collection and reconciliation। - Refund/return
analysis। - Expense and profitability। - Customer/support performance। -
Supplier performance and settlement (Supplier app)। - Reseller
performance and payout (Reseller app)। - Staff workload and SLA। -
Exception and audit report। - Daily/weekly/monthly/quarterly/custom
period। - CSV/XLSX/PDF export with filters and generation timestamp। -
Scheduled report delivery with access control। - Drill-down to source
records। - Formula version and data freshness display।

KPI governance: - Metric owner। - Business definition। -
Formula/version। - Inclusion/exclusion rules। - Currency and rounding। -
Timezone/date boundary। - Source of truth। - Refresh schedule। - Data
quality caveat। - Permission scope। - Reconciliation status।

======================================================================
19. BUSINESS DIGITAL TWIN, FORECAST & DECISION INTELLIGENCE
======================================================================

চারটি state আলাদা: 1. Actual: confirmed order, payment, stock, ledger
and delivery facts। 2. Planned: approved budget, purchase commitment,
campaign and delivery plan। 3. Predicted: forecast with confidence
interval and model version। 4. Simulated: hypothetical scenario; never
actual ledger data।

Features: - Business snapshot and time-based replay। - Demand and
stockout forecast। - Supplier delay/outage simulation। -
Price/discount/margin simulation। - Reseller markup and payout liability
simulation। - Delivery cost/ETA/RTO simulation। - Return/refund cash
impact। - Cash gap and payable schedule forecast। - Campaign
budget/channel mix simulation। - Warehouse transfer and stock
redistribution scenario। - Best/base/worst case with assumptions and
uncertainty। - Forecast vs actual variance and backtesting। - Sparse
data/cold start handling। - Model drift and monitoring। - Human override
with reason। - Decision journal: question, owner, facts, assumptions,
alternatives, expected impact, approver, action, review date and actual
outcome। - KPI lineage and explainability। - Data quality/confidence
indicators। - Simulation output cannot directly post to actual ledger। -
Any real action must use authorized domain workflow and approval।

======================================================================
20. AUTOMATION & AI ASSISTANCE
======================================================================

AI capability হবে governed assistant, autonomous uncontrolled
administrator নয়। - Natural language search across permitted records। -
Order exception summarization। - Product content draft and
translation। - Customer support reply draft from verified policy। -
Inventory reorder suggestion। - Supplier performance insight। - Reseller
margin discrepancy detection। - Payment reconciliation candidate
matching। - Report explanation and query assistance। - Campaign insight
and experiment proposal। - Executive decision brief। - Data quality
anomaly triage।

প্রতিটি AI/agent-এর contract: - Unique identity and owner। - Purpose and
narrow scope। - Allowed tools and data scopes। - Prohibited actions। -
Confidence threshold। - Budget/rate limit। - Approval class। -
Evidence/provenance। - Audit format। - Evaluation suite। - Human
escalation। - Kill switch।

AI কখনো অনুমোদন ছাড়া bank transfer, refund, payout, journal posting,
stock write-off, policy change বা production schema change করবে না।
Prompt injection, data leakage, privilege escalation, hallucination এবং
tool misuse প্রতিরোধে sandbox, allowlist, red-team ও monitoring দরকার।

======================================================================
21. INTEGRATION & API ECOSYSTEM
======================================================================

21.1 Inter-app integration - Own → Reseller product feed। - Supplier →
Reseller product feed। - Reseller → Own/Supplier fulfilment request as
approved। - Supplier order handoff and status update। - Supplier
settlement remittance record। - Reseller payout record। - Product source
reference and sync version। - Cross-app correlation ID। - Explicit
command/event contract। - Retry, idempotency and dead-letter queue। -
Integration permission and audit। - Source/destination reconciliation। -
No direct cross-app table writes।

21.2 External providers - Website/e-commerce platform। - Android app and
web portal। - Supplier API। - Courier and logistics API। - Payment
gateway and mobile financial services। - WhatsApp Business provider,
SMS, email। - Accounting/export integrations। - Analytics/advertising
platforms where lawful। - Cloud storage/CDN। - Maps/address services
where appropriate।

21.3 API standards - Versioned REST/GraphQL only where justified। -
Webhooks with signature verification। - OAuth/token scope or secure API
key। - Rate limits and quotas। - Idempotency key। - Request/response
schema validation। - Pagination and filtering। - Error taxonomy and
retry guidance। - API deprecation policy। - Sandbox and test
credentials। - Partner onboarding and integration certification। -
Secret rotation and revocation।

======================================================================
22. ARCHITECTURE: তিনটি স্বাধীন Business Application
======================================================================

22.1 High-level structure Parent Admin App ├── Own Business Application
├── Supplier Business Application └── Reseller Business Application

প্রতিটি app-এর: - নিজস্ব domain model। - নিজস্ব repository/data access
boundary। - নিজস্ব business rules। - নিজস্ব order lifecycle। - নিজস্ব
pricing rules। - নিজস্ব financial ledger। - নিজস্ব permission policy। -
নিজস্ব dashboard query model। - নিজস্ব audit scope। - নিজস্ব
migration/versioning। - নিজস্ব API contract।

22.2 Database isolation Preferred target: তিনটি পৃথক database/schema
boundary with enforceable isolation. বাস্তব deployment choice বর্তমান
Supabase/project structure, operational cost, backup/restore এবং RLS
capability যাচাই করে নির্ধারণ করতে হবে। আলাদা schema হলেও cross-app
access default-deny হবে। সবচেয়ে শক্ত isolation দরকার হলে পৃথক
database/project ব্যবহার করতে হবে।

প্রতিটি record-এ app/business scope থাকা ছাড়াও database permission, API
authorization ও query policy দিয়ে isolation enforce করতে হবে। শুধু UI
filter দিয়ে isolation নিশ্চিত হয় না।

22.3 Shared technical infrastructure, not shared business records Shared
হতে পারে: - Authentication provider। - Design system primitives। -
Logging/observability infrastructure। - File storage infrastructure with
separate namespaces/policies। - Notification delivery adapter। - API
gateway/integration broker। - Common utility libraries।

Shared করা যাবে না: - একক mutable product/order/customer/stock/payment
ledger। - একক business pricing state। - একক app dashboard state। - এক
app-এর unrestricted access অন্য app-এর records। - cross-app direct table
mutation।

22.4 Domain boundaries - Parent Identity & App Access। - Own
Product/Catalogue। - Own Order/Fulfilment। - Own Inventory/Warehouse। -
Supplier Product/Order/Settlement। - Reseller
Catalogue/Order/Margin/Payout। - Payment & Accounting per app। -
Integration Gateway। - Reporting/Analytics per app। - Audit & Policy।

22.5 Data model principles - Stable UUID/ULID IDs। - Foreign keys and
constraints। - Explicit ownership and tenant/app scope। - UTC timestamps
plus business timezone। - Money as integer minor units or exact decimal,
never floating point। - Currency code explicit। - Immutable transaction
snapshots। - Created/updated/deleted actor and timestamps। - Soft
delete/archive where appropriate। - Versioned schemas and migrations। -
Unique constraints and idempotency keys। - Optimistic
concurrency/version checks। - Referential integrity and retention
policy। - PII minimization and encryption।

22.6 Event-driven integration - Domain events represent business
facts। - Versioned backward-compatible schema। - Event ID, correlation
ID, causation ID। - Event time and ingestion time। - Retry with bounded
backoff। - Idempotent consumer। - Dead-letter queue and replay
controls। - Out-of-order/late event handling। - Compensating event for
correction। - Sensitive data minimized in payload। - Projection rebuild
and reconciliation procedure।

======================================================================
23. SECURITY, PRIVACY & GOVERNANCE
======================================================================

-   Secure authentication and session lifecycle।
-   MFA for privileged accounts।
-   RBAC plus resource/record-level authorization।
-   App-specific role and permission matrix।
-   Least privilege and default deny।
-   Row Level Security where supported।
-   Server-side authorization for every sensitive action।
-   Object-level access checks।
-   Encryption in transit and at rest।
-   Secret vault and key rotation।
-   PII masking and restricted fields।
-   Audit log for view/export/change/approval where appropriate।
-   Rate limiting and abuse prevention।
-   CSRF/XSS/SQL injection/SSRF protections as relevant।
-   Secure file upload and malware scan।
-   Backup encryption and restore drills।
-   Incident response and breach procedure।
-   Device/session revocation।
-   Data retention/deletion policy।
-   Consent and communication opt-out।
-   Security review and penetration test।
-   Dependency and vulnerability management।
-   Admin action reason and evidence।
-   Tamper-evident audit for critical financial events।
-   Break-glass access with time limit and review।

======================================================================
24. DATA QUALITY, RECONCILIATION & SYSTEM HEALTH
======================================================================

Monitors: - Missing required fields। - Duplicate
product/customer/order/payment IDs। - Broken references/orphan
records। - Invalid state transitions। - Negative or inconsistent
stock। - Product source sync mismatch। - Supplier share mismatch। -
Reseller margin mismatch। - Payment/settlement mismatch। - Unmatched
bank/MFS/courier transactions। - Stale integration events। -
Currency/timezone inconsistencies। - Stale product availability। -
Failed notification। - Unusual export/access activity। - KPI source
mismatch।

প্রতিটি issue-এর severity, owner, first seen, last seen, affected
records, root cause, resolution, evidence ও audit trail থাকবে।

System health: - API latency/error rate। - Database performance and
connection health। - Queue depth and dead-letter count। - Integration
uptime। - Storage usage। - Push/email/SMS delivery health। - Backup
status। - App crash/ANR and client performance। - Service incident and
maintenance history।

======================================================================
25. UI/UX & DESIGN SYSTEM
======================================================================

25.1 Experience principles - Task-first, not decoration-first। - Clear
hierarchy and predictable navigation। - Bangla-first with English
support। - Low cognitive load। - Consistent interaction patterns। - Fast
search and keyboard/touch efficiency। - Clear loading, empty, success,
error, offline and stale states। - Safe destructive/financial actions। -
Accessible by default। - Personalization without weakening permissions।

25.2 Three app visual identity প্রতিটি app-এর dashboard, navigation
label, accent identity ও context আলাদা হবে। Shared design system-এর
typography, spacing, controls, accessibility এবং component quality reuse
করা যাবে। কিন্তু app-specific navigation, widget, business terminology এবং
dashboard content পৃথক থাকবে। App switch করলে স্পষ্ট visual/context
indicator থাকবে।

25.3 Responsive layout Desktop: - Collapsible sidebar। - Top
command/search bar। - Breadcrumb, title, contextual action। - Dense data
table and multi-panel workflow। Tablet: - Navigation rail/drawer। -
Master-detail layout। - Touch-friendly controls। Mobile: - Task-focused
full-width screen। - Bottom navigation only for few high-frequency
destinations। - Filter bottom sheet। - Readable card/list instead of
squeezed table। - One-hand reach and keyboard-safe layout।

25.4 Design system - Colour tokens and semantic states। - Typography
scale including Bangla fonts। - Spacing, radius, elevation, border
tokens। - Iconography and illustration rules। - Buttons, inputs,
dropdown, date/time picker। - Table, list, card, tabs, chips, badges। -
Dialog, bottom sheet, drawer, tooltip। - Toast/snackbar and inline
validation। - Charts, KPI cards, timeline। - Loading skeleton and empty
state। - Error/retry/offline components। - Form patterns and validation
summary। - Dark/light themes। - Motion and reduced-motion support। -
Component versioning and documentation।

25.5 Accessibility - Semantic labels and logical focus order। - Screen
reader announcements। - Text scaling and zoom। - Contrast for every
state। - Keyboard navigation। - Adequate touch targets। - No hover-only
critical action। - Bangla/English layout validation। - Long text and
large number handling। - WCAG 2.2 AA target for Web; Android platform
accessibility practices।

25.6 UX validation - Owner, operator, finance, warehouse,
supplier/reseller manager interview। - Real task observation। -
Low-fidelity IA prototype। - High-fidelity screen test on actual
devices। - Task success, time, error, recovery and confidence metrics। -
Bangla and English usability test। - Visual regression baseline। - No
dead button or fake production data।

======================================================================
26. ANDROID NATIVE APP REQUIREMENTS
======================================================================

-   Kotlin-first native Android architecture।
-   Jetpack Compose or existing UI stack according to codebase decision।
-   Material 3 adapted to MM BAZAAR design system।
-   MVVM/MVI or clearly defined presentation pattern।
-   Clean modular boundaries; avoid needless abstraction।
-   Coroutines and Flow।
-   Repository and data source separation।
-   Dependency injection with consistent framework।
-   Navigation with typed routes where feasible।
-   Offline-safe drafts and retry queue।
-   Room/local cache only for justified use cases।
-   WorkManager for deferrable background work।
-   Secure token storage using platform-backed security।
-   Biometric re-authentication for sensitive actions where appropriate।
-   Deep links with authorization re-check।
-   Push notification handling without leaking sensitive data।
-   Camera/barcode/QR scanning where workflows require।
-   Image upload compression and retry।
-   Network state and graceful timeout handling।
-   Process death and configuration change resilience।
-   Large font, TalkBack, keyboard and landscape support।
-   Crash/ANR/performance telemetry with privacy controls।
-   Minimum SDK/device matrix based on actual user device research।
-   No blocking network call on main thread।
-   No secrets embedded in APK।

======================================================================
27. SUPABASE & BACKEND IMPLEMENTATION PRINCIPLES
======================================================================

যদি Supabase বর্তমান backend হয় বা নির্বাচিত হয়: - Auth for identity, but
app-specific authorization remains explicit। - Separate schemas/projects
based on required isolation and operational trade-offs। - RLS policies
default deny। - Never trust client-provided app scope or role। - SQL
constraints for financial and relational invariants। - RPC/Edge Function
for privileged multi-step transactions। - Service role key never shipped
to Android/Web client। - Storage bucket separation and object-level
policies। - Realtime only where business value justifies it। - Database
migrations versioned and reviewed। - Edge Function idempotency and
request validation। - Audit events for privileged operations। - Backups,
PITR/restore capability as plan permits। - Query/index review based on
measured workload। - Connection pooling and pagination। - Secrets in
managed secret storage। - Integration webhook signature verification। -
Cross-app integration through controlled server-side service, not client
bypass।

Financial posting, stock movement, settlement and payout should be
atomic where possible, with idempotency, constraints and compensating
transactions.

======================================================================
28. PERFORMANCE, RELIABILITY & OFFLINE
======================================================================

-   Server-side pagination/filtering/sorting।
-   Proper indexes and query plans।
-   Image resizing, lazy loading and caching।
-   Avoid main-thread blocking।
-   Monitor Android jank/ANR/crash।
-   API p50/p95/p99 latency।
-   Timeout and bounded retry with jitter।
-   Circuit breaker for unstable providers।
-   Idempotent commands।
-   Offline draft queue with conflict resolution।
-   Clear stale-data indicators।
-   No optimistic success for financial posting।
-   Background sync with user-visible status।
-   Graceful degradation if courier/payment/API provider fails।
-   Backup and restore objectives।
-   Disaster recovery and incident communication।
-   Defined RPO/RTO after business impact analysis।
-   Load and capacity planning।
-   Queue backpressure and dead-letter handling।

======================================================================
29. TESTING, ACCEPTANCE & RELEASE GOVERNANCE
======================================================================

প্রতিটি app ও module-এর জন্য: - Unit tests for domain rules। - Integration
tests for database/API contracts। - RLS/authorization tests। - State
transition tests। - Financial calculation/property tests। - Idempotency
and concurrency tests। - Contract tests for external providers। - UI
tests for critical workflows। - Accessibility tests। - Responsive/device
tests। - Offline/retry/recovery tests। - Security and abuse tests। -
Migration/backup/restore tests। - Regression suite।

Critical journeys: 1. Own product → stock receive → customer order →
delivery → collection → close। 2. Supplier product → pricing → customer
order → supplier handoff → direct delivery → supplier customer
collection → MM BAZAAR share remittance। 3. Reseller catalogue → markup
→ customer order → MM BAZAAR fulfilment → customer collection → reseller
payout। 4. Return/refund → inventory/settlement/ledger adjustment। 5.
Supplier partial remittance → reconciliation → outstanding update। 6.
Reseller partial payout → reconciliation → remaining liability। 7.
Permission denied cross-app access attempt। 8. Integration outage →
retry → idempotent recovery। 9. Financial close with unmatched
transaction exception। 10. Dashboard KPI drill-down to exact source
records।

Definition of Done: - Requirement and acceptance criteria satisfied। -
Domain/business rule documented। - Permission and app isolation
enforced। - Loading/empty/error/offline states handled। - Audit and
source lineage present। - No placeholder/dead action। - Accessibility
and responsive requirements met। - Tests and evidence recorded। -
Migration and rollback strategy available। - Operational monitoring and
support owner defined। - Documentation updated।

Release gates: - Product/business approval। - Security/privacy
approval। - Finance/accounting validation। - Data
migration/reconciliation approval। - UX/accessibility acceptance। -
Support/incident readiness। - Rollback/restore readiness। - Staged
rollout and post-release monitoring।

======================================================================
30. IMPLEMENTATION ROADMAP & PRIORITY
======================================================================

Phase 0: Discovery and current-state audit - Existing codebase and
schema inventory। - Existing feature/status matrix। - Business policy
confirmation। - Data ownership and migration assessment। - User roles
and workflow interviews। - Risk register and dependency map।

Phase 1: Parent foundation - Authentication, identity, app launcher। -
App entitlement and app-specific authorization। - Audit, logging,
configuration and secret management। - Integration gateway skeleton। -
Design system foundation।

Phase 2: Three independent app foundations - Separate navigation and
dashboard shell for each। - Separate domain modules and data
boundaries। - Separate app settings and permission matrix। - Separate
reporting/KPI dictionaries। - Cross-app integration contracts।

Phase 3: Core business transaction - Own
product/order/inventory/fulfilment। - Supplier
product/pricing/order/handoff/settlement। - Reseller
catalogue/markup/order/fulfilment/payout। - Payment records and finance
foundation।

Phase 4: Operational completeness - Customer/support। -
Delivery/courier/returns। - Procurement/warehouse। -
Staff/task/approval। - Notifications/documents। - Reporting and
reconciliation।

Phase 5: Growth and controls - Marketing and campaign। - Advanced
accounting and financial close। - Supplier/reseller performance। - Data
quality and system health। - API partner ecosystem।

Phase 6: Intelligence - KPI lineage and operational graph। - Read-only
digital twin। - Forecast baselines and backtesting। - Scenario
simulation and decision journal। - Governed AI copilots in read/draft
mode।

Phase 7: Controlled automation - Approval-aware low-risk automation। -
Agent evaluation and sandbox। - Human escalation and kill switch। -
Closed-loop verification and reconciliation।

Phase 8: Scale and optimization - Performance/load tuning। - Disaster
recovery। - Multi-region/device support only as justified। - Advanced
experimentation and ecosystem。 - Continuous UX research and
improvement।

Priority model: P0: Security, data isolation, money/stock correctness,
authentication, core orders। P1: Essential operations, settlement,
delivery, reconciliation। P2: Reporting, customer support, workflow,
growth। P3: Forecasting, digital twin, advanced AI and ecosystem
innovation।

Dependency must be respected. A feature is not promoted to production
only because its UI is ready.

======================================================================
31. BUSINESS POLICIES THAT REQUIRE OWNER APPROVAL
======================================================================

এই বিষয়গুলো business owner/qualified professional দ্বারা নির্ধারিত না হওয়া
পর্যন্ত hard-code করা যাবে না: - Supplier percentage formula and exact
calculation base। - Supplier delivery charge amount and exceptional
responsibility। - Reseller margin eligibility and payout schedule। -
Refund/return window and shipping cost responsibility। - Discount and
price override limits। - Tax/VAT rules and invoice requirements। -
Accounting valuation method। - Credit terms and due dates। - Currency
and rounding rules। - Approval thresholds। - Customer data retention and
consent। - Staff access and separation of duties। - Legal
jurisdiction-specific obligations। - Multi-currency/foreign supplier
policy। - Commission treatment for failed/returned orders। - Whether
supplier/reseller can access customer PII and to what extent।

Unknown policy must be marked as configurable pending approval, not
guessed.

======================================================================
32. BUSINESS CONTINUITY & ADMINISTRATION
======================================================================

-   Daily operational checklist।
-   Opening/closing procedures।
-   Cash and stock handover।
-   Supplier/reseller agreement renewal।
-   Credential and certificate expiry alerts।
-   Backup schedule and restore drill।
-   Incident response playbook।
-   Provider outage manual fallback।
-   Business continuity contact tree।
-   Staff onboarding/offboarding।
-   Access recertification।
-   Monthly financial close checklist।
-   Data export and archive।
-   Disaster recovery exercise।
-   Fraud and dispute escalation।
-   Service-level ownership matrix।
-   Vendor and provider register।
-   Change management and release notes।

======================================================================
33. FUTURE INNOVATION PORTFOLIO
======================================================================

-   Predictive demand and inventory planning।
-   Supplier reliability and delivery risk prediction।
-   Reseller growth and payout readiness insights।
-   Smart exception clustering and root-cause graph।
-   Natural language business search with citations।
-   Voice notes/search after Bangla privacy/accuracy validation।
-   Scenario-based price and promotion optimization।
-   Cash runway and liquidity forecast।
-   Automated reconciliation suggestions।
-   Digital twin time replay।
-   Decision replay and counterfactual analysis।
-   Explainable business health score।
-   Queue balancing and workload optimization।
-   Partner integration certification।
-   Scoped automation marketplace।
-   Advanced experimentation and cohort analysis।
-   Tamper-evident audit export।
-   Sandbox environment with synthetic data।

Innovation claims must be validated against market research, user
research, prototype evidence and measurable business outcomes. Do not
claim that a feature is globally unique without evidence.

======================================================================
34. SUCCESS METRICS
======================================================================

OWN BUSINESS: - Order processing time। - Order
error/duplicate/cancellation rate। - Stock accuracy and stockout rate। -
Inventory days and dead stock। - Delivery success and RTO। - Payment
reconciliation time। - Gross/contribution/net margin accuracy। -
Return/refund rate। - Customer response and resolution time।

SUPPLIER: - Supplier acknowledgement time। - Supplier on-time
delivery। - Supplier fulfilment success। - Supplier-collected payment
confirmation। - MM BAZAAR share collection delay। - Outstanding
receivable ageing। - Delivery charge payment reconciliation। - Supplier
dispute and return rate। - Product feed freshness and sync error।

RESELLER: - Reseller activation and retention। - Order submission error
rate। - Reseller order fulfilment time। - Margin calculation accuracy। -
Payout processing time। - Payout dispute rate। - Return/cancellation
impact। - Product feed freshness। - Reseller attributed sales and
contribution।

PLATFORM: - Crash-free sessions and ANR। - API availability and
latency। - Security incidents। - Cross-app access violations। -
Integration retry/recovery rate। - Data quality defects। - Backup
restore success। - Task completion time। - Accessibility defects। - User
training time।

======================================================================
35. FINAL NON-NEGOTIABLE RULES
======================================================================

1.  তিনটি ব্যবসা তিনটি সম্পূর্ণ স্বতন্ত্র Business Application।
2.  তিনটির Dashboard আলাদা।
3.  তিনটির Product, Order, Customer, Pricing, Payment, Finance, Report ও
    Settings আলাদা।
4.  প্রতিটি app-এর নিজস্ব business rules, lifecycle, permissions ও data
    ownership।
5.  Cross-app communication কেবল controlled API/event integration দিয়ে।
6.  Product share করলে destination app-এ নিজস্ব record এবং source
    reference থাকবে।
7.  Order snapshot ও financial ledger immutable; correction হবে audited
    adjustment।
8.  Supplier customer payment collection এবং MM BAZAAR share remittance
    আলাদা।
9.  Supplier delivery charge payment আলাদা।
10. Reseller customer collection এবং reseller margin payout আলাদা।
11. Own Business customer payment এবং own delivery workflow আলাদা।
12. Consolidated overview কখনো source ledger merge করবে না।
13. UI hide করলেই security হয় না; server/database authorization
    বাধ্যতামূলক।
14. Forecast/simulation actual financial fact নয়।
15. AI অনুমোদন ছাড়া sensitive financial বা destructive action করবে না।
16. অজানা business policy বানিয়ে নেওয়া যাবে না।
17. সব গুরুত্বপূর্ণ action actor, timestamp, reason, source ও audit trail
    রাখবে।
18. Money calculation floating point দিয়ে নয়; exact decimal/minor unit
    policy।
19. প্রতিটি workflow-এর failure, retry, reversal ও reconciliation path
    থাকতে হবে।
20. প্রতিটি release-এ security, data correctness, usability ও recovery
    যাচাই করতে হবে।

এই রোডম্যাপের চূড়ান্ত লক্ষ্য হলো MM BAZAAR-এর জন্য এমন একটি নিরাপদ, modular,
সম্পূর্ণ traceable এবং scale-ready Business Operating Platform তৈরি করা,
যেখানে তিনটি ব্যবসা একই Parent Admin App-এর মধ্যে থাকলেও প্রত্যেকটি নিজস্ব
স্বতন্ত্র ব্যবসা ও নিজস্ব স্বতন্ত্র অ্যাপ্লিকেশন হিসেবে পরিচালিত হবে।

---

# সংযুক্তি B — সম্পূর্ণ feature, UI/UX, architecture ও implementation roadmap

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

---

# সংযুক্ত পূর্ণাঙ্গ ডকুমেন্টসমূহ

এই অংশে `docs` ফোল্ডারের অন্যান্য প্রাসঙ্গিক নথির সম্পূর্ণ মূল কনটেন্ট সংযুক্ত করা হয়েছে। `AI_AGENT_GOVERNANCE_AND_AUTONOMY_BN.md` ব্যবহারকারীর নির্দেশ অনুযায়ী বাদ রাখা হয়েছে। প্রতিটি সংযুক্ত নথির মূল শিরোনাম ও বিষয়বস্তু অপরিবর্তিত রাখা হয়েছে।


---

# সংযুক্ত নথি 1: সম্পূর্ণ Admin App Feature Roadmap

> মূল ফাইল: `docs/COMPLETE_ADMIN_APP_FEATURE_ROADMAP_BN.md`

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
13.11 Own Business courier directory owns its provider profiles independently from Supplier and Reseller applications. Each courier profile has a unique operator-managed code, contact channels, operational notes, active/archive lifecycle and reason-bearing immutable audit evidence.
13.12 Own courier service coverage is configured per district with optional area and postal-code refinement. A coverage record must explicitly store delivery fee, remote-area surcharge, COD fixed fee, COD percentage, currency and minimum/maximum SLA days; no charge or delivery promise may be inferred from a courier name or location.
13.13 Courier and coverage changes use optimistic versions, request idempotency, server-side order-management authorization and append-only before/after audit events. Archived couriers/coverage cannot be selected for new shipments; historical order snapshots remain independent.
13.14 Courier shipment preparation must select an active Own courier and one of its active configured coverage records. Manual-carrier shipments remain supported without courier directory references.
13.15 Shipment preparation snapshots the courier identity and the selected coverage's delivery fee, remote surcharge, COD fixed/percentage fee, currency and SLA. The snapshot is retained on the shipment and cannot be changed after dispatch; later directory edits do not rewrite shipment history.
13.16 Dispatch remains blocked unless the prepared shipment has a valid carrier record and the existing order stock-consumption/bin-ledger invariants are satisfied. Courier selection does not bypass stock, order lifecycle or proof-of-delivery controls.
13.17 Shipment tracking events are append-only and deduplicated by provider/courier event identity. Authorized operators may record manual tracking updates; provider webhook events require timestamped HMAC-SHA256 verification at a server-side Edge Function.
13.18 Tracking events are evidence/timeline data only. A provider's `delivered` or `returned_to_origin` event cannot independently change Own order lifecycle, release/recover stock, or replace proof-of-delivery and authorized return workflows.
13.19 Courier COD remittance batches must allocate only to actual `cod_courier` customer collections linked to delivered Own courier shipments with proof of delivery. A batch cannot mix courier providers.
13.20 Expected COD fee is calculated from each shipment's immutable coverage snapshot: the configured fixed COD fee once per shipment plus the configured percentage on each allocated collection amount. Record actual provider fee, contractual expected fee, fee variance, expected net remittance and actual-received remittance variance separately.
13.21 Settlement records and allocations remain append-only. Corrections use separately authorized reversal/correction records; settlement evidence must retain shipment, courier and coverage snapshot references.
13.22 Lost/damaged courier parcel claims must reference an Own courier shipment and at least one available private order evidence attachment. Claim submission, review, approval/rejection and recovery are separate reason-bearing, versioned transitions with append-only before/after events.
13.23 Approval/rejection and recovered-amount recording require finance permission. Approved amount cannot exceed the requested amount; confirmed recovery cannot exceed the approved outstanding balance. Recovery records mean funds actually received by Own Business, not a payout instruction or automatic accounting posting.
13.24 Courier performance reports must disclose sample counts and data gaps. Delivery success uses Delivered / (Delivered + RTO); SLA-on-time uses delivered shipments with saved SLA and both dispatch/delivery timestamps; average delivery time uses only rows with both timestamps.
13.25 Courier COD fee/remittance variance and claim amounts are finance-sensitive and must be omitted unless the viewer has finance permission. Missing provider events, timestamps or SLA snapshots must never be converted into assumed success/failure values.
13.26 Courier serviceability must use explicit structured order destination fields: district is required, area and postal code are optional refinements. Match the selected active coverage on district and every configured refinement; do not parse district from free-form address or fall back to an unconfigured coverage.
13.27 Manual Own order intake must capture structured destination alongside the delivery address. Legacy orders without a structured district may continue with manual carrier handling but must not be assigned an Own courier until a valid destination is recorded.
13.28 Legacy Own order destination corrections require order-management permission, optimistic destination version, mandatory reason and immutable before/after audit event. The amendment must not rewrite the original free-form address, items, price snapshots or lifecycle status.
13.29 Destination amendments are blocked after courier assignment or dispatch. A courier shipment must be prepared only against a matching active district/area/postal coverage record; manual carrier handling remains a separate path.
13.30 Before courier dispatch, record the configured delivery fee and remote-area surcharge as an explicit customer disclosure quote, together with the disclosure channel, confirmation reference, timestamp and actor. The quote must match the immutable shipment coverage snapshot.
13.31 Customer delivery disclosure is evidence only until a separate approved pricing/payment policy is defined. Do not silently add courier charges to order payable, overwrite existing delivery charge, alter paid totals or fabricate a payment collection. Courier dispatch is blocked without recorded customer consent.
13.32 Disclosure evidence and quoted amounts become immutable after dispatch. Manual-carrier shipments remain unaffected by courier-specific disclosure requirements.
13.33 Courier pickup manifests group prepared, customer-consented shipments for one active courier and retain immutable shipment, destination, courier coverage and customer disclosure snapshots with route and scheduled pickup metadata.
13.34 Manifest creation does not mark shipments picked up or dispatched. A separate reason-bearing pickup confirmation with a courier handover/receipt reference closes the manifest; courier dispatch is blocked until the shipment belongs to a pickup-confirmed manifest.
13.35 Shipment dispatch remains a separate action and must continue to enforce existing order lifecycle, stock-consumption, bin-ledger and proof requirements.
13.36 One Own order shipment may contain up to 20 uniquely identified packages, each with its own package number, label, tracking reference and optional physical dimensions. Existing shipments are backfilled as one package without duplicating order or stock records.
13.37 Manifest membership snapshots must include all package identities. Package registration is allowed only while the courier shipment is prepared and before manifest membership; package-level delivery/return attempts must preserve one-time order stock consumption and order-level revenue/collection identity.
13.38 Verified courier webhooks and operator tracking events must resolve the exact package tracking reference and retain package identity in the event ledger. Package tracking events are informational evidence and cannot independently mark a package delivered or returned.
13.39 Package delivery attempts require package, shipment and order lifecycle versions. Delivered packages require recipient and proof reference; failed attempts and RTO retain reason-bearing immutable attempt records.
13.40 Order-level delivery status is derived from package outcomes: Delivered only when every package has delivery proof; Partially Delivered when at least one package is delivered and others remain in progress/returned; Returned to Origin only when all packages are returned. Mixed package outcomes must remain explicit and must not create duplicate order revenue, payment collection or stock consumption.
13.41 Each package must map to canonical order-item IDs and quantities. Total package allocation per order item must exactly reconcile to the original ordered quantity before manifest creation; no package may be empty. Allocation changes are reason-bearing and versioned, and manifest membership snapshots freeze package contents for later RTO/return/stock reconciliation.
13.42 A returned-to-origin package may create one linked Own return/QC case using only its frozen package contents and courier/warehouse receipt evidence. Package-level RTO intake may occur while other packages remain in transit; QC disposition and any refund must continue through the existing controlled return, stock and payment ledgers.
13.43 When a returned package enters a courier reattempt, the latest reattempt status is the effective package outcome for shipment/order delivery aggregation. The original package row and original manifest membership snapshot remain immutable; the effective read model must expose both original and latest reattempt outcomes. Delivered is counted only from a reattempt with recipient and proof evidence. A returned reattempt may enter the existing package RTO/QC intake exactly once using the frozen package contents; a delivered or active reattempt must block that intake.
13.44 Reattempt delivery reconciliation updates only the canonical package/shipment/order delivery outcome and append-only lifecycle evidence. It must not repeat stock consumption, inventory recovery, order revenue, customer collection, payment, refund or accounting postings.
13.45 Courier reattempt and manifest audit read models must be bounded and deterministically ordered. The Own Order Detail reattempt feed returns at most the newest 50 reattempts for the selected Own order, with at most 20 delivery attempts and 30 tracking events per reattempt; the Own reattempt-manifest history returns at most the newest 40 manifests and 50 reattempt rows per manifest. Every bounded response exposes total counts and truncation metadata so the UI never presents a partial window as complete history. Immutable audit rows are retained; pagination or a larger authorized window may retrieve older history without changing the source ledger.
13.46 Async order-detail requests are isolated by a monotonically increasing request generation. A response or error from a superseded selection must not overwrite the currently selected order detail or its loading/error state. All reattempt history reads remain scoped to one validated Own order and must not mix records across Own Business, Supplier or Reseller applications.
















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
14.13 Customer return cases may link up to 10 already uploaded private Own order evidence attachments. Each attachment must be available, checksum-registered and owned by the same canonical Own order; a return cannot link evidence from another order or business application.
14.14 Return-evidence links and link batches are append-only, actor/reason/time attributable and request-idempotent. Original private attachment bytes remain in the existing private storage bucket; preview/download uses the existing authenticated attachment flow and records download audit. Evidence linkage must not mutate QC, inventory, collection or refund ledgers.
14.15 Own customer return pickup/drop-off is a separate return-transport lifecycle, not an outbound courier shipment or package RTO reattempt. A delivered Own order with POD may open a pickup or customer drop-off request with immutable order-item quantity snapshots and request idempotency.
14.16 Return transport states are reason-bearing and versioned: pickup requested → pickup scheduled → in transit → warehouse received (or exception/cancelled); customer drop-off waits for warehouse receipt. Receipt confirmation requires a warehouse receipt reference and delegates to the existing immutable customer return/QC intake. Active return transport reservations and direct return intake must share an order-item quantity cap so concurrent workflows cannot over-return. No stock recovery, refund, collection or accounting posting occurs until the existing controlled ledgers are invoked.
14.17 Return logistics read models must be bounded and deterministic: at most the newest 100 requests per Own order and 30 events per request, with total counts and explicit truncation metadata. Immutable event records remain retained for authorized older-page retrieval.
14.18 Return-related asynchronous detail refreshes must use the shared request-generation guard; superseded responses must not overwrite the currently selected Own order, including after pickup, transit, exception, receipt or QC actions.
14.19 Every new Own customer refund requires a maker-checker approval request before actual execution is recorded. The requester cannot approve or reject their own request; the approver cannot execute that same refund. Approval requests reserve the selected actual collection balance so pending and approved requests cannot collectively exceed the unrefunded amount.
14.20 Approval, rejection and actual execution are separate immutable audit events. Actual refund execution must match the approved return, collection, amount, method, payment channel and reason, and include the actual external transaction reference. The application records an already executed refund; it does not initiate a transfer or infer a refund amount from order totals.
14.21 Refund approval read models must return at most the newest 100 approval requests per Own order and at most 30 events per approval, with total counts and explicit truncation metadata. Older immutable approval events must remain retained for authorized retrieval.
14.22 Finance eligibility refreshes use a monotonic request generation. A superseded response or error cannot overwrite the latest selected order's approval, collection or refund state.
14.23 Refund approval requests store a finance-entered allocation breakdown for every QC-accepted return item: accepted quantity snapshot, gross item refund amount, discount deduction and item-level reason. Delivery refund, fee refund and signed other adjustment are explicit separate components with an overall allocation justification.
14.24 The approved refund amount must exactly equal the sum of item refund amounts less item discount deductions plus delivery, fee and other adjustment components. Every accepted return item must be covered exactly once. No item, discount, delivery or fee amount is inferred from aggregate order totals; actual execution must match the approved total and external transaction reference.
14.25 Refund approval audit CSV export is finance-only, order-scoped, date-filterable and bounded to 1,000 rows. Its fixed column set excludes customer name, phone, email, address, raw staff IDs and free-text reasons; actor references are pseudonymous and reason integrity is represented by hashes. Every export writes an immutable actor/order/filter/row-count/purpose audit record.
14.26 Export truncation must be disclosed by the server response. The export projection may include approval state, return/collection references, allocation amounts and accepted quantities, but must not expose unrelated order PII or mutate refund approval/execution ledgers.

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
15.15 Own physical cash drawer close with zero variance may close directly. Any non-zero counted-versus-expected variance requires a reason and independent Finance approval; the drawer closer cannot approve or reject their own variance.
15.16 While non-zero cash variance approval is pending, physical cash collection, cash refund and manual cash-in/cash-out writes are paused for that drawer. Approval closes the drawer; rejection preserves the audit decision and reopens it for recount/resubmission. Legacy closed sessions remain explicitly marked as legacy and are not represented as retrospectively approved.
15.17 Legacy Own collection/refund rows with a null original payment channel may receive an append-only, reason-bearing effective-channel classification. Original posted ledger rows, amounts, timestamps and transaction references are never rewritten.
15.18 Reclassification requires an explicit reversal event before a new channel assignment and is prohibited for settled records, records in a closed cash-drawer window, or while a cash close variance is pending. Cash drawer and collection settlement projections use the latest effective channel while settlement ledgers remain independent.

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
17.10 Customer identity merge requests must capture a conflict snapshot for email, display name and default address. Approval requires an independent reviewer and an explicit source/target choice for each conflict; merge execution is version-guarded and reason-bearing.
17.11 Merge aliases preserve order history, consent history, customer addresses, support tickets, feedback and privacy-request continuity. Verification state must remain bound to the exact selected contact value; a merge must never silently upgrade an unselected email or phone to verified.
17.12 Support-ticket phone call attempts are immutable, request-idempotent records with controlled outcome codes, duration, note, actor and optional future follow-up timestamp. Callback-requested outcomes require a follow-up time; ticket detail exposes the newest 50 attempts and explicit truncation metadata.
17.13 Customer-visible support messages must use an approved response template and an explicitly selected email/SMS/WhatsApp/push channel with latest granted customer consent. Enqueue is idempotent; consent is rechecked by the delivery worker before each attempt.
17.14 Notification outbox state is queued/sending/sent/failed/dead-letter with bounded five-attempt retry, backoff, worker lease recovery, provider reference/error evidence and immutable events. Admin UI may enqueue, inspect and retry eligible failures but never sends messages directly.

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


---

# সংযুক্ত নথি 2: Implementation Backlog & Acceptance Criteria

> মূল ফাইল: `docs/IMPLEMENTATION_BACKLOG_AND_ACCEPTANCE_BN.md`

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


---

# সংযুক্ত নথি 3: Platform & Responsive Experience Standard

> মূল ফাইল: `docs/PLATFORM_AND_RESPONSIVE_EXPERIENCE_BN.md`

# MM BAZAAR — Cross-Platform & Responsive Experience Specification

**Version:** 1.0 | **Target:** Android Admin App + future Web/Desktop Admin experience

## 1. গুরুত্বপূর্ণ platform reality

বর্তমান repository-র root/app Gradle structure এবং Kotlin Android module থেকে বোঝা যায় এটি Android application project। Native Android APK নিজে থেকে iPhone, Windows, macOS বা browser-এ চলবে না। তাই “একই অ্যাপ সব ডিভাইসে ১০০% চলবে” বলে ভুল architecture তৈরি করা যাবে না।

সঠিক লক্ষ্য হবে:
- Android phone/tablet-এর জন্য native Android client।
- Desktop/laptop এবং browser-capable tablet-এর জন্য responsive Web Admin client (একই backend/domain contracts ব্যবহার করে)।
- প্রয়োজন হলে PWA installability, offline draft এবং desktop shortcut।
- iOS support ভবিষ্যতে দরকার হলে আলাদা iOS client বা cross-platform strategy-এর সিদ্ধান্ত।
- Android, Web, future clients একই business rules/API/security boundary ব্যবহার করবে; প্রতিটি client নিজস্ব UI ও platform integration রাখবে।

কোনো client সরাসরি অন্য client-এর private local database-কে source of truth হিসেবে ব্যবহার করবে না।

## 2. Supported device matrix (target, guarantee নয়)

| Device class | Primary experience | Critical validation |
|---|---|---|
| Android phone 4.7–6.9 inch | Native Android, one-hand workflow | Low-end RAM, slow network, portrait/landscape |
| Android tablet 7–14 inch | Adaptive native layout, split pane | Touch, keyboard, multi-window |
| iPhone/iPad (future) | Dedicated iOS client or approved shared UI strategy | Safari, safe areas, touch, accessibility |
| Windows laptop/desktop | Responsive Web Admin | Chrome/Edge/Firefox, keyboard, zoom |
| macOS laptop/desktop | Responsive Web Admin | Safari/Chrome, trackpad, keyboard |
| Linux desktop | Responsive Web Admin | Supported browser matrix |
| Chromebook | Web/PWA | Touch + keyboard, offline states |
| Large/ultrawide monitor | Web multi-column workspace | Max content width, density and readability |
| POS/kiosk/touch display | Dedicated restricted mode if justified | Large controls, session timeout, restricted permissions |
| Barcode scanner/printer/scale | Device adapter/integration | Hardware model certification and fallback |

“১০০% compatibility” কোনো বাস্তবসম্মত universal promise নয়। Versioned browser/device support matrix, automated tests এবং representative real-device tests দিয়ে measurable compatibility নিশ্চিত করতে হবে।

## 3. Layout behaviour
- Mobile-first but not mobile-only.
- Breakpoints content pressure অনুযায়ী নির্ধারণ; কোনো single device model hard-code নয়।
- Use fluid width, max-width containers, CSS grid/flex and responsive typography on web.
- Android-এ window size class/adaptive navigation ব্যবহার; orientation বদলালে layout ভেঙে যাবে না।
- Mobile primary nav: bottom navigation only for a few top-level destinations; otherwise navigation drawer/rail.
- Tablet: navigation rail + list/detail split pane.
- Desktop: collapsible sidebar, top command bar, dense table and multi-panel workspace.
- Very wide screen: max readable content width; excessive stretched form/table নয়.
- Respect system font scaling, display scaling, safe areas, status/navigation bars and keyboard insets.

## 4. Data table and form adaptation
- Desktop: sortable/filterable tables, configurable columns, sticky header, bulk selection.
- Tablet: compact table or master-detail view.
- Phone: structured cards or focused list; critical columns surfaced first; horizontal scroll only where justified.
- Never hide essential status, price, amount, customer identity or action behind hover-only UI.
- Forms: one-column on phone, two-column only when readable on larger screens.
- Field validation next to input; preserve entered data on recoverable error.
- Use numeric keypad, date picker, phone/email autocomplete and scanner input where appropriate.
- Large forms use sections, progress and save draft.
- Destructive action requires clear consequence and confirmation; money/stock actions may require reason and approval.

## 5. Interaction and accessibility
- Touch controls sized for comfortable use; no tiny icon-only critical action.
- Keyboard navigation, visible focus, shortcuts documented and configurable.
- Screen-reader semantics, labels, error announcement and logical focus order.
- Contrast and text scaling; target WCAG 2.2 AA for Web and equivalent platform accessibility practices on Android.
- Reduced motion preference and no colour-only status encoding.
- Support Bangla and English; prevent text clipping and broken line wrapping.
- Date/time, number, currency and timezone formatting must be locale-aware.
- Confirm destructive actions with accessible dialogs.
- Respect OS back navigation and browser history.

## 6. Responsive workflows by role
- Owner/Management: dashboard, approvals, financial overview, risk alerts; sensitive data protected.
- Order operator: fast queue, phone search, confirmation, assignment, packing/dispatch.
- Warehouse: scan-first receive/pick/pack/count workflows with large touch targets.
- Finance: reconciliation tables, evidence, approval, export and period close.
- Supplier manager: supplier profile, quote/PO/GRN and discrepancy.
- Reseller manager: onboarding, price/margin, attributed orders, commission and settlement.
- Support: ticket inbox, customer/order context, response templates and SLA.
Each role should see only its permitted navigation and data.

## 7. Network and offline behaviour
- Show connection state and last successful sync time.
- Retry transient failures with bounded backoff; never create duplicate order/payment due to retry.
- Offline: read-only cached data only where privacy policy permits; allow unsent notes/drafts only if clearly marked.
- Never silently confirm order, reserve stock, record payment, issue refund or approve payout offline.
- Conflict resolution must be explicit; stale data warnings before critical action.
- Background sync must be idempotent and observable.
- Preserve draft content when app is interrupted or process is killed.

## 8. Performance and reliability budgets (initial targets to validate)
- First meaningful screen should be prioritized; skeleton/loading states rather than blank screen.
- Paginate large lists; never download entire transaction history to render a page.
- Search should use server-side indexes and debounce.
- Images responsive/compressed/lazy loaded.
- Keep critical interaction responsive on low/mid-range Android hardware.
- Track p50/p95 API latency, crash-free sessions, ANR, Web Core Web Vitals, sync failure and queue lag.
- Targets must be baselined from real devices/network and revised from measured data, not marketing claims.

## 9. Testing matrix
- Android: minimum supported OS, current OS, low/mid/high memory devices, small/large screens, portrait/landscape, font scaling, keyboard, multi-window.
- Web: supported stable Chrome, Edge, Firefox and Safari versions; Windows/macOS/Linux where relevant.
- Viewports: narrow phone, large phone, small tablet, large tablet, laptop, 1080p, 1440p and ultrawide.
- Network: fast, slow, intermittent, offline, reconnect and duplicate request.
- Accessibility: keyboard-only, screen reader, zoom/text scaling, contrast.
- Critical business journeys: login, sector switch, create/confirm order, stock reserve, payment verify, dispatch, return/refund, reseller settlement, report export.
- Test both success and failure/permission-denied states.
- Use real devices for hardware-dependent features; emulators alone are insufficient.

## 10. Design system
- Design tokens: colour, typography, spacing, radius, elevation, motion, density.
- Components: buttons, inputs, select, date range, status badge, data table, card, drawer, modal, toast, alert, tabs, pagination, upload, timeline, empty/error states.
- Status colours must be paired with text/icon.
- Density modes: comfortable and compact, role preference where useful.
- Shared interaction specification across Android and Web; implementation may use platform-native components.
- Component versioning and visual regression tests.
- Brand identity and final visual theme require approved design direction; do not invent company brand assets as fact.

## 11. Cross-platform architecture
- Shared backend, domain logic, API schemas, permission semantics and event contracts.
- Android and Web are separate presentation clients.
- Use typed API client and consistent error envelope.
- Client-side validation improves UX; server remains authoritative.
- Feature flags and API versioning for gradual client rollout.
- Authentication/session model must support secure token storage on Android and secure browser session handling on Web.
- No secrets embedded in app binaries or frontend bundles.
- Device-specific integrations isolated behind adapters.
- Avoid duplicate business rules across clients; server/domain layer owns critical calculations.

## 12. Release gates
A release is not accepted until:
1. All critical user journeys pass on representative phone, tablet and desktop browser.
2. Role/sector authorization passes server-side tests.
3. Money, inventory and order operations pass idempotency/reconciliation tests.
4. Accessibility and responsive smoke tests pass.
5. No critical/high security issue remains unresolved.
6. Monitoring, support instructions, rollback and release notes exist.


---

# সংযুক্ত নথি 4: UI Experience Innovation & Execution Standard

> মূল ফাইল: `docs/UI_EXPERIENCE_INNOVATION_AND_EXECUTION_STANDARD_BN.md`

# MM BAZAAR — UI Experience Innovation & Execution Standard

**Version:** 1.0  
**Status:** Product-wide mandatory UX specification  
**Branch:** main  
**Integrated document:** `NEXT_GENERATION_UI_UX_AND_DESIGN_SYSTEM_BN.md`-এর সম্পূর্ণ design system, UI/UX specification ও Business OS vision এই নথির পরবর্তী অংশে একীভূত করা হয়েছে।

> লক্ষ্য কোনো পরিচিত Admin Template-কে সাজিয়ে দেওয়া নয়। লক্ষ্য এমন একটি Business Experience তৈরি করা, যেখানে মানুষ কম cognitive load-এ দ্রুত, নির্ভুল ও আত্মবিশ্বাসের সঙ্গে জটিল ব্যবসা পরিচালনা করতে পারে। “বিশ্বের ১ নম্বর” একটি ambition; সেটি প্রমাণ করতে হবে benchmark, usability evidence, quality metrics ও বাস্তব ফল দিয়ে।

---

## 1. Product experience thesis

MM BAZAAR হবে **Adaptive Business Command Environment**। এটি শুধু পেজ ও মেনুর সমষ্টি নয়; এটি কাজ, সিদ্ধান্ত, তথ্য, মানুষ ও AI-কে একই ধারাবাহিক অভিজ্ঞতায় যুক্ত করবে।

প্রতিটি interaction-এর আগে ডিজাইন টিমকে পাঁচটি প্রশ্নের উত্তর দিতে হবে:

1. ব্যবহারকারী এখানে কী outcome অর্জন করতে এসেছে?
2. প্রয়োজনীয় তথ্য ও পরবর্তী সঠিক action কি স্পষ্ট?
3. অপ্রয়োজনীয় navigation, typing, memory burden ও context switching কীভাবে কমানো যায়?
4. ভুল হলে কীভাবে বুঝবে, থামবে এবং নিরাপদে recover করবে?
5. এই interaction-এর মান কীভাবে বাস্তব ব্যবহারকারীর মাধ্যমে মাপা হবে?

কোনো feature শুধু “দেখতে futuristic” বলে গ্রহণযোগ্য নয়। এটি সময়, নির্ভুলতা, বোঝাপড়া বা accessibility উন্নত না করলে বাদ দিতে হবে।

## 2. Experience architecture: একাধিক interaction mode

একটি মাত্র dashboard বা navigation pattern সব কাজের জন্য যথেষ্ট নয়। কাজের প্রকৃতি অনুযায়ী UI-তে কয়েকটি সমন্বিত mode থাকবে:

### 2.1 Command mode
- Universal command palette: search, navigation, create, task launch, help ও permitted natural-language query।
- Keyboard-first power-user flow; mobile-এ একই ক্ষমতার touch-accessible equivalent।
- Recent actions, pinned commands এবং role-aware suggestions।
- Command execute হওয়ার আগে entity, scope, impact ও permission preview।
- Ambiguous command কখনো silently execute নয়।

### 2.2 Workbench mode
- Order, customer, supplier, reseller, payment বা ticket নিয়ে focused workspace।
- Desktop-এ list + detail + activity/context panel; user প্রয়োজনমতো panel resize/collapse করতে পারবে।
- একাধিক record compare করার workspace, কিন্তু data scope ও selection স্পষ্ট।
- Tab/route বদলালেও unsaved draft, filters, sorting, scroll ও selection যথাসম্ভব অক্ষুণ্ণ।
- Mobile-এ একই কাজ task-focused full-screen flow-তে রূপান্তরিত হবে।

### 2.3 Flow mode
- Step-by-step guided workflows: receiving, picking, packing, reconciliation, refund review, reseller settlement ইত্যাদি।
- Step-এর উদ্দেশ্য, প্রয়োজনীয় তথ্য, validation, completion status এবং পরবর্তী ধাপ স্পষ্ট।
- Conditional branch কেবল প্রাসঙ্গিক হলে প্রকাশ।
- Back/forward navigation-এ ইতিমধ্যে দেওয়া তথ্য হারাবে না।
- Workflow pause/resume ও handoff support; কে কোথায় থেমেছে তা audit-যোগ্য।

### 2.4 Insight mode
- Actual, target, forecast, risk এবং simulation আলাদা visual encoding-এ।
- Chart থেকে source record, formula, period, sector ও freshness-এ drill-down।
- Insight-এর পাশে “কেন গুরুত্বপূর্ণ”, “কী প্রভাব”, “কী action সম্ভব”।
- AI-generated insight-এ evidence, confidence/limitations এবং timestamp।
- Chart কখনো source table বা accessible text alternative-এর একমাত্র বিকল্প হবে না।

### 2.5 Review & approval mode
- Approver-এর জন্য compact decision brief: request, requester, reason, policy, evidence, affected records, before/after, financial/stock impact।
- Approve, reject, request changes এবং delegate action স্পষ্টভাবে পৃথক।
- Batch approval-এ প্রতিটি record ও exception review করা সম্ভব।
- Approval চাপ দিয়ে করানো যাবে না; uncertainty ও missing evidence দৃশ্যমান থাকবে।

## 3. Signature interaction patterns

এগুলো MM BAZAAR-এর নিজস্ব interaction vocabulary হিসেবে design ও prototype করতে হবে।

### 3.1 Universal Command Surface
একটি unified entry point থেকে:
- যেকোনো permitted record খোঁজা;
- module ও saved view-তে যাওয়া;
- authorized action শুরু করা;
- SOP/policy খোঁজা;
- business data সম্পর্কে প্রশ্ন করা;
- recent/relevant কাজ পুনরায় খোলা।

Search result-এ record type, identifier, sector, status, match context ও freshness দেখাতে হবে। Natural-language query-র উত্তরে source records ও applied filters দেখাতে হবে।

### 3.2 Context Rail
প্রাসঙ্গিক record-এর পাশে স্থায়ীভাবে দেখাবে:
- current status ও owner;
- linked order/payment/customer/stock/supplier/reseller;
- recent activity;
- SLA/deadline;
- risk/exception;
- next permitted action।

এটি generic sidebar নয়; বর্তমান task অনুযায়ী content বদলাবে এবং user চাইলে collapse করতে পারবে।

### 3.3 Impact Preview
যে action একাধিক record, stock, money, customer বা sector-কে প্রভাবিত করে, সেখানে execution-এর আগে:
- affected entities;
- before/after values;
- totals and calculated impact;
- irreversible effects;
- policy/approval requirement;
- failure/rollback limitations
দেখাতে হবে।

### 3.4 Exception-first Queue
শুধু সব কাজের তালিকা নয়। User প্রথমে দেখবে কোন কাজ আটকে আছে, SLA ভাঙার ঝুঁকি, data mismatch, stock/payment conflict, missing information এবং কোন সিদ্ধান্ত তার প্রয়োজন। প্রতিটি exception-এ evidence, severity, owner, age, next action ও resolution path থাকবে।

### 3.5 Explainable Metric
প্রতিটি গুরুত্বপূর্ণ KPI/amount থেকে formula, source, included/excluded records, timezone, period, sector scope এবং last updated সময় দেখা যাবে। “সংখ্যাটি কোথা থেকে এলো?” প্রশ্নের উত্তর এক interaction দূরে থাকবে।

### 3.6 Timeline & Change Diff
একটি entity-র event timeline-এ actor, timestamp, channel, source ও change summary থাকবে। গুরুত্বপূর্ণ পরিবর্তনে before/after diff, reason এবং approval reference থাকবে।

### 3.7 Safe Undo & Recovery
যেখানে domain rules অনুমতি দেয়, reversible action-এ undo window বা compensating action। Financial/stock ledger-এ history মুছে ফেলা নয়; correction হবে নতুন traceable entry দিয়ে। Recovery path UI-তেই ব্যাখ্যা করতে হবে।

## 4. Adaptive personalization without chaos

ব্যবহারকারী customize করতে পারবে:
- dashboard widget order ও visibility;
- saved filters/views;
- compact/comfortable density;
- pinned modules, tasks ও records;
- notification preferences within policy;
- preferred language ও theme;
- keyboard shortcuts where supported।

কিন্তু customization কখনো:
- permission bypass করবে না;
- sector isolation বদলাবে না;
- required compliance information লুকাবে না;
- একই metric-এর অর্থ পরিবর্তন করবে না;
- critical warning বা audit evidence মুছে দেবে না।

System usage pattern থেকে suggestion দিতে পারে; নীরবে layout বা business rule বদলাবে না। User-এর control ও reset path থাকতে হবে।

## 5. Role × sector × device experience matrix

প্রতিটি screen design করার সময় তিনটি axis একসঙ্গে বিবেচনা করতে হবে:

- **Role:** Owner, manager, order operator, warehouse operator, finance, supplier manager, reseller manager, support, auditor, system administrator।
- **Sector:** MM BAZAAR Own Business, Supplier, Reseller, অথবা explicitly labelled consolidated view।
- **Device/context:** Android phone, tablet, desktop browser, large display, low bandwidth, keyboard/scanner use।

Role শুধু menu hide/show নয়। Role অনুযায়ী task priority, default landing, data density, action placement ও alert relevance বদলাবে। Sector context সবসময় দৃশ্যমান থাকবে। Consolidated view-তে প্রতিটি record-এর originating sector বোঝা যাবে।

## 6. High-value screen families

প্রতিটি screen family-এর জন্য responsive prototype ও state matrix তৈরি করতে হবে:

1. **Executive cockpit:** business pulse, decision queue, exceptions, trend/forecast, scenario launch।
2. **Order command workspace:** queue lanes, SLA/age, bulk review, detail/context panel, lifecycle timeline।
3. **Warehouse scan console:** scan target, item/quantity/bin, mismatch guard, offline queue, large touch targets।
4. **Finance control room:** reconciliation inbox, matched/unmatched grouping, variance, evidence, approval preview।
5. **Supplier workspace:** supplier scorecard, PO/GRN comparison, quality issue, delivery timeline।
6. **Reseller business center:** base price, reseller price, margin, attributed order, return reversal, settlement state।
7. **Customer 360 workspace:** consent-aware profile, order/support history, contact preference, current issue।
8. **Support desk:** ticket queue, SLA, customer/order context, response draft, escalation।
9. **Product studio:** product content, variants, media, pricing, stock availability, publishing readiness।
10. **Insight & simulation studio:** scenario inputs, assumptions, compare outcomes, actual-vs-simulated distinction।
11. **AI operations center:** agent identity, allowed tools, current run, evidence, approval, output, evaluation, stop control।
12. **Governance center:** access review, policy, audit search, system health, integration status।

## 7. Visual direction and brand expression

চূড়ান্ত brand assets, logo ও palette যাচাই ছাড়া বিদ্যমান brand identity বানিয়ে বলা যাবে না। Design exploration-এ অন্তত তিনটি materially different visual direction prototype করতে হবে, যেমন:

- **Precision Enterprise:** restrained, high-clarity, data-dense, calm surfaces।
- **Modern Command:** stronger hierarchy, purposeful accent, high-signal operational cockpit।
- **Warm Human Commerce:** approachable customer/reseller workflows, less intimidating forms and guidance।

প্রতিটি direction একই representative screens-এ তুলনা করতে হবে। শুধু landing page বা hero screen দিয়ে নির্বাচন নয়।

Visual system-এ নির্ধারণ করতে হবে:
- semantic colour tokens এবং sector identity;
- Bangla/Latin typography pairing ও font fallback;
- spacing/grid/breakpoints;
- surface, border, radius, elevation;
- icon family, stroke, optical alignment;
- chart grammar, status language ও number formatting;
- motion curve/duration ও reduced-motion behaviour;
- dark/light theme contrast ও elevation mapping।

অতিরিক্ত gradient, glass effect, giant cards, tiny text, decorative charts, excessive shadows বা animation দিয়ে premium look অনুকরণ করা যাবে না। প্রতিটি visual choice hierarchy, comprehension বা task performance-এ অবদান রাখবে।

## 8. Micro-interaction and motion specification

প্রতিটি interactive component-এর state transitions নথিভুক্ত করতে হবে:
- idle, hover, focus, pressed, selected;
- loading, saving, success, warning, error;
- disabled, permission denied, stale, offline, syncing;
- expanded/collapsed, validation, destructive confirmation।

Motion:
- panel transition context continuity বোঝাবে;
- status change তাৎক্ষণিক ও স্পষ্ট হবে;
- progress বাস্তব progress-ই দেখাবে;
- reduced-motion preference মানতে হবে;
- animation কখনো data entry বা critical action আটকে রাখবে না;
- motion failure হলেও functionality অক্ষুণ্ণ থাকবে।

## 9. Content design and localization

- Button label হবে action + clear object; অস্পষ্ট “OK/Submit” এড়ানো।
- Error message বলবে কী ঘটেছে, কী ঠিক করতে হবে এবং data হারিয়েছে কি না।
- Empty state-এ কেন খালি এবং next useful action দেখাবে।
- Confirmation dialog শুধু ভয় দেখাবে না; impact ও recovery বোঝাবে।
- AI suggestion, system fact ও user-entered data আলাদা label পাবে।
- বাংলা ও ইংরেজিতে একই meaning ও workflow parity থাকবে।
- Bangla যুক্তাক্ষর, line-height, truncation, mixed script, phone, currency, decimal ও large number বাস্তব data দিয়ে পরীক্ষা করতে হবে।
- Locale/timezone/currency formatting centralized হবে; component নিজে নিজে format বানাবে না।

## 10. Performance as a UX feature

প্রাথমিক budget instrumentation দিয়ে validate করতে হবে। লক্ষ্য নির্ধারণের আগে baseline সংগ্রহ বাধ্যতামূলক।

পরিমাপ:
- cold/warm app start;
- first meaningful content;
- route transition;
- search response;
- table/filter interaction;
- input latency ও scroll jank;
- crash/ANR;
- web Core Web Vitals;
- low-end Android এবং slow network behaviour।

প্রয়োগ:
- server-side filtering/pagination;
- virtualization only when justified;
- responsive image loading;
- route-level code splitting on web;
- caching with explicit freshness;
- optimistic updates only for safe reversible actions;
- financial/stock mutation server-confirmed না হওয়া পর্যন্ত final success নয়;
- draft persistence ও retry idempotency।

## 11. Design system governance

প্রতিটি component-এর জন্য:
- purpose and do/don't;
- variants and tokens;
- state matrix;
- responsive rules;
- keyboard/touch behaviour;
- accessibility semantics;
- localization constraints;
- usage examples;
- automated test hooks;
- owner/version/deprecation policy।

একই pattern ভিন্ন module-এ ভিন্নভাবে implement করা যাবে না, যদি না documented domain-specific reason থাকে। Shared component business logic নিজের মধ্যে ধারণ করবে না। Domain-owned behaviour component-এর বাইরে contract-এর মাধ্যমে আসবে।

## 12. Research and benchmark protocol

“বিশ্বের সেরা” দাবি যাচাইয়ের জন্য benchmark program চালাতে হবে:

1. Relevant products-এর public workflow ও interaction pattern বিশ্লেষণ।
2. MM BAZAAR-এর বাস্তব user role ও কাজ পর্যবেক্ষণ।
3. একই task-এর baseline time, error, navigation count ও abandonment মাপা।
4. Competitor pattern-এর সুবিধা/অসুবিধা ও applicability নথিভুক্ত।
5. অন্তত তিনটি design concept-এ core workflows prototype।
6. বাংলা ভাষাভাষী ব্যবহারকারীসহ moderated usability test।
7. Findings থেকে iteration; opinion-only approval নয়।
8. Release-এর পর telemetry ও support evidence দিয়ে পুনর্মূল্যায়ন।

Competitor-কে pixel-level copy করা যাবে না। Brand, accessibility, workflow এবং business-specific differentiation বজায় রাখতে হবে।

## 13. UX measurement scorecard

প্রতিটি critical workflow-এর জন্য baseline ও target নির্ধারণ করতে হবে:

- task success rate;
- median এবং 90th percentile task completion time;
- error rate ও error recovery time;
- misclick/backtrack count;
- steps/navigation transitions;
- abandonment rate;
- support request rate per workflow;
- accessibility defect count;
- user confidence/clarity rating;
- device/network performance.

Target বাস্তব baseline ও user research ছাড়া কল্পনা করে বসানো যাবে না। Release-এ before/after evidence সংরক্ষণ করতে হবে।

## 14. Prototype and implementation sequence

### Gate A — Discovery
- role/task inventory;
- workflow observation;
- current-state friction map;
- sector and permission matrix;
- device and network constraints।

### Gate B — Experience architecture
- navigation model;
- command/workbench/flow/insight/review mode;
- role × sector × device matrix;
- task flows and error recovery paths।

### Gate C — Visual exploration
- 3 visual directions;
- representative desktop, tablet and mobile screens;
- Bangla/English sample data;
- design review and usability comparison।

### Gate D — High-fidelity prototype
কমপক্ষে এই journeys clickable prototype-এ সম্পন্ন হতে হবে:
1. Order search → verify → action → timeline।
2. Warehouse scan → pick/pack → mismatch recovery।
3. Payment reconciliation → discrepancy → approval।
4. Reseller price → margin → attributed order → settlement।
5. AI recommendation → evidence → approval → execution preview।
6. Executive exception → drill-down → decision journal।

### Gate E — Design system and handoff
- token package;
- component library;
- responsive specs;
- state inventory;
- accessibility annotations;
- interaction and content guidelines;
- visual regression baselines।

### Gate F — Implementation and validation
- shared design system implementation per platform;
- component and E2E tests;
- visual regression;
- real-device/browser checks;
- usability retest;
- measured release scorecard।

## 15. Mandatory design review checklist

কোনো critical screen review-এ pass করবে না যদি:
- current sector/role/scope অস্পষ্ট হয়;
- primary action বোঝা না যায়;
- key data source, freshness বা formula trace করা না যায়;
- loading/empty/error/offline/permission state অনুপস্থিত;
- Bangla/English content clipping হয়;
- keyboard, touch বা screen reader দিয়ে কাজ শেষ করা না যায়;
- destructive/financial impact preview না থাকে;
- user context হারিয়ে ফেলে;
- fake data বা placeholder control থাকে;
- mobile-এ desktop table সঙ্কুচিত করে unreadable করা হয়;
- actual task test-এ success/time/error baseline-এর চেয়ে খারাপ হয়।

## 16. Non-negotiable product rules

1. UI quality শুধু screenshot দিয়ে বিচার নয়; real task performance দিয়ে বিচার।
2. Accessibility ও localization পরে জোড়া লাগানো হবে না; শুরু থেকেই design constraint।
3. AI কখনো verified business fact-এর ছদ্মবেশ নেবে না।
4. User-এর অনুমতি ছাড়া system layout বা workflow silently বদলাবে না।
5. Business rule UI-তে hard-code করে domain logic duplicate করা যাবে না।
6. UI optimistic success দেখিয়ে money/stock mutation হয়েছে এমন ভান করবে না।
7. Sector separation, permissions ও audit UI affordance নয়; backend-enforced control।
8. “Done” বলতে design, implementation, responsive states, accessibility, tests ও evidence সম্পূর্ণ বোঝাবে।
9. প্রতিটি নতুন visual flourish-এর পেছনে usability rationale থাকতে হবে।
10. Release-এর পর ব্যবহারকারীর feedback ও measured friction অনুযায়ী ধারাবাহিক উন্নয়ন চলবে।

---

**Definition of ambition:** MM BAZAAR-এর UI-কে বিশ্বমানের বলা হবে তখনই, যখন বাস্তব ব্যবহারকারীরা জটিল কাজ অন্য বিকল্পের তুলনায় আরও নির্ভুল, দ্রুত, সহজে এবং কম ভুলে সম্পন্ন করতে পারবেন—এবং সেই ফল পরিমাপযোগ্য প্রমাণে সমর্থিত হবে।


---

# সংযুক্ত নথি: Next-Generation UI/UX, Design System & Business OS Blueprint

> `NEXT_GENERATION_UI_UX_AND_DESIGN_SYSTEM_BN.md`-এর সম্পূর্ণ মূল বিষয়বস্তু নিচে সংরক্ষিত হয়েছে। বিদ্যমান section numbering ও technical requirements অক্ষুণ্ণ রাখা হয়েছে।

# MM BAZAAR — Next-Generation UI/UX & Design System Blueprint

**Version:** 1.0 | **Status:** Proposed experience specification | **Branch:** main

> UI-র লক্ষ্য সুন্দর screenshot নয়। লক্ষ্য: কম সময়ে, কম ভুলে, কম cognitive load-এ জটিল ব্যবসা পরিচালনা। প্রতিটি স্ক্রিনকে কাজ সম্পন্ন করতে সাহায্য করতে হবে।

## 1. Experience ambition

MM BAZAAR-এর UI হবে একটি **Business Command Interface**: ERP-এর অসংখ্য menu-র বদলে role-aware cockpit, universal command/search, contextual workspace, live operational signals এবং guided workflows। UI হবে premium, calm, precise, fast, accessible এবং তথ্য-ঘন হলেও বিশৃঙ্খল নয়।

এটি generic admin template হবে না। Brand identity, visual language, interaction grammar, component system, motion, responsive behaviour এবং information architecture একসঙ্গে ডিজাইন করতে হবে।

## 2. Design principles

1. Action-first, dashboard-first নয়: user-এর পরবর্তী কাজ সামনে।
2. Progressive disclosure: সাধারণ কাজ সহজ; advanced control প্রয়োজন হলে প্রকাশ।
3. One source of truth: একই metric/order/status বিভিন্ন স্ক্রিনে ভিন্নভাবে দেখানো যাবে না।
4. Context preservation: detail খুলে ফিরে এলে filter, scroll, selection ও draft নষ্ট নয়।
5. Density with clarity: desktop-এ বেশি তথ্য, mobile-এ প্রয়োজনীয় তথ্য; কোনোটিই cramped নয়।
6. Feedback always: loading, saving, success, failure, stale/offline state স্পষ্ট।
7. Safe by design: destructive/financial action-এ preview, reason, confirmation ও approval।
8. Accessible by default: keyboard, touch, screen reader, contrast, zoom ও font scaling।
9. Personalizable within policy: saved views, compact/comfortable density, pinned tasks; permissions কখনো user preference নয়।
10. Delight through speed and coherence, decorative animation নয়।

## 3. Global application shell

### Desktop / laptop
- Left collapsible navigation sidebar with sector switcher and role-aware modules.
- Top command bar: global search/command palette, create action, notifications, help, profile.
- Breadcrumb + page title + contextual actions.
- Main workspace with adjustable content density and optional right context panel.
- Persistent task/approval tray where useful.
- Multi-panel layout for list-detail-review workflows.
- Sidebar can collapse to icon rail; labels appear on hover/focus with accessible tooltip.
- Avoid permanent giant header or oversized decorative hero consuming work area.

### Tablet
- Navigation rail or drawer based on width.
- Master-detail split view for orders, customers, tickets and approvals.
- Touch-friendly table/list controls.
- Context panel becomes overlay or second pane.

### Mobile
- Compact top bar with page title, back, search and critical action.
- Bottom navigation only for a small number of high-frequency destinations; other modules in grouped navigation drawer.
- Task-focused screens, full-width forms, sticky primary action where useful.
- Cards/list rows replace wide tables; filters open in bottom sheet.
- Quick actions must not obscure content or conflict with OS navigation.
- One-hand reach and keyboard-safe layout.
- Never squeeze desktop table into unreadable tiny columns.

## 4. Information architecture

Top-level navigation is organized around work, not database tables:

1. **Home / Command Center** — personal work queue, business pulse, exceptions, approvals.
2. **Orders** — order inbox, lifecycle, fulfillment, returns, exceptions.
3. **Catalog** — products, variants, categories, pricing and content.
4. **Inventory** — stock, warehouse, receiving, picking, transfers, counts.
5. **Suppliers** — supplier network, sourcing, purchase, quality and payables.
6. **Resellers** — onboarding, price lists, attributed orders, margin, settlement.
7. **Customers** — customer profile, history, support and consent.
8. **Finance** — payments, reconciliation, refunds, ledger, cash and reports.
9. **Delivery** — shipments, courier performance, tracking and claims.
10. **Growth** — campaigns, offers, experiments and analytics.
11. **Insights** — forecasts, scenarios, digital twin and decision journal.
12. **People & Operations** — staff, tasks, shifts, SOP and approvals.
13. **Automation & AI** — agent registry, runs, approvals, evaluations and audit.
14. **Reports** — governed metrics and exports.
15. **Settings & Governance** — access, policies, integrations, audit and system health.

Navigation is permission-filtered and sector-aware. Do not show inaccessible modules as active destinations.

## 5. Sector switcher and visual separation

Three workspaces:
- MM BAZAAR (Own Business)
- MM BAZAAR (Supplier)
- MM BAZAAR (Reseller)

Sector switcher must be globally visible in the shell, clearly show current sector, and confirm when a switch would discard unsaved work. Use a distinct but restrained accent/label per sector; do not rely on colour alone. Current sector scope must appear on relevant records, filters, exports and approval cards. Consolidated view is a separate explicitly labelled mode.

## 6. Home: role-based Command Center

No single overloaded dashboard for everyone. Build configurable role-based cockpit templates.

### Owner / executive cockpit
- Business pulse: sales, contribution margin, cash, order health, stock risk.
- “Needs decision” approval queue.
- Exceptions requiring intervention.
- Forecast vs actual with confidence and data freshness.
- Sector comparison and consolidated view with clear scope.
- Decision journal and scenario shortcuts.

### Order operations cockpit
- Live order queues by lifecycle state and SLA.
- Aging and stuck-order exceptions.
- Bulk actions only when safe and authorized.
- Search by order/customer/phone/payment/shipment reference.
- Quick open detail drawer without losing queue context.

### Warehouse cockpit
- Scan-first receiving, putaway, pick, pack, count and dispatch.
- Large tap targets, clear quantities and bin/location.
- Progress and mismatch warning.
- Offline/draft state unmistakable; no fake success.

### Finance cockpit
- Reconciliation inbox, unmatched transactions, settlement status.
- Cash position and upcoming payable/receivable.
- Period close checklist and audit evidence.
- Amounts, currency, dates and sign conventions consistent.

### Supplier cockpit
- RFQ/PO/GRN/quality issue timeline.
- Expected vs received quantity and cost variance.
- Supplier risk signals with source evidence.

### Reseller cockpit
- Reseller onboarding and verification state.
- Base price, reseller price and margin shown separately.
- Attributed orders, cancellations/returns and commission eligibility.
- Settlement readiness and payout history.

### Support cockpit
- Ticket inbox, SLA, priority and assigned owner.
- Customer/order context side-by-side.
- Verified policy snippet and AI-generated draft clearly labelled.

Every widget has definition, formula, date range, timezone, sector scope, source freshness, drill-down and permission-aware data.

## 7. Universal command palette and search

A global command surface (keyboard shortcut and visible search entry) supports:
- Search orders, products, customers, suppliers, resellers, payments and tickets.
- Jump to module/page.
- Start authorized common actions.
- Search help/SOP/policy.
- Ask natural-language questions over permitted business data.

Search results show record type, key identifier, status, sector and matching context. Natural-language answers cite source records and timestamp. AI cannot bypass permissions. Destructive commands never execute from ambiguous text; show a structured preview and approval.

## 8. Contextual workspaces

### List → detail → action
- Keep list context while opening detail in side panel on desktop/tablet.
- Full page on mobile, with reliable back-to-list state restoration.
- Timeline, key facts, related records, notes and actions in predictable tabs/sections.
- Pin critical identifiers and current status.
- Show provenance for imported or AI-inferred data.

### Record timeline
Unified chronological events with actor, timestamp, source and change summary. Filter internal/system/customer-facing events. Sensitive details obey access policy.

### Smart forms
- Group by task, not database schema.
- Inline validation and clear required/optional distinction.
- Autosave draft only when safe; show saved time and sync state.
- Conditional fields and progressive disclosure.
- Explain calculated values and show formula breakdown.
- Warn about unsaved changes and stale data.
- Keyboard-friendly tab order and mobile-friendly input types.

## 9. Visual design language

The final brand palette and logo must be approved; do not invent existing brand assets. Establish semantic tokens:
- Brand primary, secondary and accent.
- Neutral surfaces: canvas, panel, elevated panel, border.
- Semantic: success, warning, danger, info.
- Text: primary, secondary, muted, inverse.
- Focus ring and disabled states.
- Typography scale with Bangla/Latin font fallback.
- Spacing scale, radii, elevation, border widths and motion durations.

Visual direction:
- Calm premium enterprise aesthetic.
- Strong typographic hierarchy.
- Restrained colour, purposeful accent.
- High-quality data visualization with labelled axes and accessible legends.
- Consistent status badges with text/icon + colour.
- Consistent icon family and stroke weight.
- Avoid gradients everywhere, glassmorphism overload, excessive shadows, tiny low-contrast text and decorative charts without action value.

Bangla typography must be tested for line height, conjuncts, punctuation, truncation and mixed Bangla/English/number alignment.

## 10. Design system component inventory

### Foundation
Design tokens, typography, iconography, grid, breakpoints, elevation, motion, accessibility primitives.

### Navigation
App shell, sidebar, rail, bottom navigation, breadcrumbs, tabs, sector switcher, command palette.

### Inputs
Text, phone, email, number, money, date/time, date range, select, multi-select, autocomplete, search, file upload, scanner input, rich text, segmented control.

### Data display
Responsive table, card list, key-value grid, metric card, chart, status badge, avatar, timeline, activity feed, progress, empty state, skeleton, freshness indicator.

### Feedback
Toast, inline alert, banner, modal, bottom sheet, tooltip, popover, loading, retry state, offline indicator, error boundary.

### Workflow
Approval card, audit event, task item, assignment control, bulk action bar, stepper, confirmation preview, comparison view, diff viewer.

Every component requires documented variants, states, responsive behaviour, keyboard/touch behaviour, accessibility semantics, loading/error/empty states and visual regression coverage.

## 11. Data visualization standards

- Every chart states metric, unit, time period and aggregation.
- Axes start/scale honestly; no misleading truncation.
- Distinguish actual, target, forecast and simulation.
- Forecast shows uncertainty range and model/data freshness.
- Tooltips provide exact values and source context.
- Colour is never the only encoding.
- Provide table/download alternative for key chart data.
- Clicking a chart segment opens permission-filtered underlying records.
- Do not display vanity metrics without a decision or action.

## 12. Motion and micro-interactions

Use motion to communicate state, hierarchy and continuity:
- Short transitions for drawer/panel navigation.
- Subtle state change on save, approval, status update.
- Skeleton shimmer only when it improves perceived loading; respect reduced motion.
- No looping decorative animations.
- No animation blocking critical actions.
- Provide reduced-motion mode.

## 13. Trust, privacy and safety in UI

- Show current user, role, sector and relevant permission context.
- Mask sensitive customer/financial data unless authorized.
- Sensitive reveal may require re-authentication according to policy.
- AI output visually distinguished from verified system facts.
- Show AI sources, confidence and generated timestamp.
- Approval preview lists exact records and before/after values.
- Dangerous action uses typed confirmation only when risk justifies it.
- Never use dark patterns, deceptive urgency or hidden opt-outs.
- Audit and history are discoverable by authorized users.

## 14. Accessibility and localization

- Target WCAG 2.2 AA for web; equivalent native Android accessibility.
- Keyboard-only completion for every critical workflow.
- Visible focus, logical focus order, semantic labels and announced errors.
- Text zoom and system font scaling without clipping.
- Contrast checked for all states.
- Touch targets appropriate to platform guidance.
- Bangla and English language switching without layout breakage.
- Locale-aware dates, number separators, currency and timezone.
- Avoid hard-coded text; use translation keys.
- Screen reader output must announce status, amount, validation and action result.

## 15. Responsive and device behaviour

Follow `PLATFORM_AND_RESPONSIVE_EXPERIENCE_BN.md`. Android native and Web are distinct presentation clients sharing backend/domain contracts. Define and test a supported matrix; do not claim universal compatibility. Test low-end Android, slow/intermittent network, landscape, tablet, keyboard, browser zoom and screen readers.

## 16. UI performance budgets

Initial targets, to be validated by instrumentation:
- App shell interactive quickly on representative low/mid-range devices.
- Avoid blocking main thread; monitor Android jank and ANR.
- Web monitor Core Web Vitals and route transition performance.
- Search and list use pagination/server filtering.
- Keep table virtualization for very large datasets where appropriate.
- Image lazy loading and responsive sizing.
- Optimistic UI only for reversible actions; financial/stock status waits for server confirmation.
- Preserve drafts across recoverable interruption.
- Track task completion time, error rate and abandonment, not only page load.

## 17. UI testing and acceptance

For every screen:
- Loading, success, empty, error, offline, stale and permission-denied states.
- Responsive layouts at phone/tablet/laptop/desktop widths.
- Keyboard, touch, screen reader, zoom and font scaling.
- Bangla and English content, long names and large numbers.
- Visual regression on critical routes.
- E2E tests for complete business journeys.
- No inaccessible hover-only critical action.
- No clipped text, overlapping controls or accidental horizontal overflow.
- No fake data presented as actual production data.
- No placeholder buttons or dead navigation in released scope.

Critical end-to-end journeys:
1. Login → choose sector → open assigned work → complete task.
2. Order search → detail → verify → reserve/fulfil → audit trail.
3. Warehouse scan → pick/pack → dispatch.
4. Finance reconciliation → discrepancy review → approval.
5. Reseller price → attributed order → margin calculation → settlement.
6. AI recommendation → evidence → approval → execution → verification.

## 18. UX research and design validation

Before locking visual direction:
- Review leading enterprise products and best-in-class task workflows.
- Interview owner, order operator, warehouse, finance, supplier/reseller manager and support roles.
- Observe actual tasks and capture time/error baseline.
- Prototype low-fidelity information architecture first.
- Test navigation labels and sector switching.
- Test high-fidelity screens on actual Android phones and desktop browsers.
- Run usability sessions in Bangla and English.
- Track task success, time-on-task, misclicks, error recovery and user confidence.
- Iterate from evidence, not personal taste.

## 19. Design deliverables required before implementation

1. Product UX principles and information architecture.
2. Role/sector navigation matrix.
3. User journey and task flow diagrams.
4. Responsive wireframes for core workflows.
5. High-fidelity design for core screens.
6. Design token and component library.
7. Interactive prototype with critical navigation.
8. Accessibility and responsive audit.
9. UI state inventory and content guidelines.
10. Handoff specs and visual regression baselines.

## 20. Release quality bar

A screen is not complete because it renders. It is complete only when:
- The intended user can finish the task efficiently.
- All permissions and sector boundaries are correct.
- All states are designed and tested.
- Responsive behaviour works at supported breakpoints.
- Accessibility checks pass.
- Data is accurate and clearly scoped.
- Errors are recoverable and explainable.
- Visual system is consistent.
- Analytics measure usability outcomes.
- No placeholder or misleading control remains.

---

# 21. Next-Generation Business OS — Product Vision & Differentiation Blueprint

> পূর্বের `NEXT_GENERATION_BUSINESS_OS_VISION_BN.md`-এর সম্পূর্ণ product vision, digital twin, governed agent, innovation portfolio, sector operating model, validation ও delivery strategy এই অংশে একত্র করা হয়েছে। প্রস্তাবিত capability-কে implemented feature হিসেবে ধরা যাবে না।

**Version:** 1.0 | **Status:** Research-backed product direction, not implemented capability | **Branch:** main

## 1. Ambition

লক্ষ্য একটি সাধারণ Admin Dashboard নয়। লক্ষ্য হলো **Business Operating System (BOS)**: এমন একটি governed, modular, intelligent operating platform যা ব্যবসার বাস্তব অবস্থা বুঝবে, ভবিষ্যৎ ঝুঁকি অনুমান করবে, বিকল্প সিদ্ধান্ত simulate করবে, অনুমোদিত কাজ সম্পাদন করবে এবং প্রতিটি ফলাফলের প্রমাণ রাখবে।

“পৃথিবীতে কেউ বানায়নি” এমন দাবি গবেষণা ও বাজার যাচাই ছাড়া করা যাবে না। ERP, OMS, WMS, BI, workflow automation এবং agentic AI-তে অনেক উন্নত capability আগে থেকেই আছে। আমাদের উদ্ভাবনের লক্ষ্য হবে এগুলোকে MM BAZAAR-এর তিন সেক্টরের জন্য একীভূত, পরিমাপযোগ্য, নিরাপদ ও ব্যবহারযোগ্য নতুন operating model-এ রূপ দেওয়া। প্রতিটি সম্ভাব্য differentiator-কে competitor research, user validation এবং prototype দিয়ে যাচাই করতে হবে।

## 2. Product principles

1. Business outcome first: স্ক্রিন বা feature count নয়, measurable outcome।
2. Truth before intelligence: ভুল/অসম্পূর্ণ data-এর ওপর AI চালানো যাবে না।
3. Explain before act: recommendation-এর কারণ, evidence, confidence ও impact দেখাতে হবে।
4. Human authority: আইন, টাকা, stock ownership, customer impact ও business policy-তে অনুমোদিত মানুষই accountable।
5. Reversible by design: যেখানে সম্ভব preview, undo, compensating action ও rollback।
6. Domain independence: module নিজস্ব contract, lifecycle, data ownership ও tests রাখবে।
7. Open ecosystem: documented API, events, export এবং replaceable provider adapters।
8. Progressive complexity: ছোট ব্যবসার জন্য সহজ default; scale হলে advanced controls।
9. Accessible everywhere: supported device matrix-এ workflow parity; universal 100% claim নয়।
10. Evidence-based quality: প্রতিটি গুরুত্বপূর্ণ সিদ্ধান্ত ও transaction traceable।

## 3. The differentiating operating model

### 3.1 Business Digital Twin
একটি continuously updated operational model, যা আলাদা করে রাখবে:
- Actual state: বাস্তব ledger, stock, order, payment, shipment, people ও supplier facts।
- Expected state: approved plans, forecasts, budgets, supplier promises ও delivery ETAs।
- Simulated state: scenario planning-এ তৈরি সম্ভাব্য ভবিষ্যৎ; কখনো actual ledger নয়।
- Confidence/provenance: source, freshness, completeness, uncertainty ও calculation version।

Capabilities:
- “আজকের ব্যবসার অবস্থা” snapshot এবং সময়ভিত্তিক replay।
- Demand, stockout, cash gap, supplier delay, delivery failure ও return-risk forecast।
- What-if simulation: price change, promotion, reorder, supplier delay, courier change, reseller margin change।
- Impact graph: সিদ্ধান্তে কোন order, customer, SKU, sector, cash flow বা team প্রভাবিত হবে।
- Forecast vs actual variance; forecast ভুল হলে model monitoring ও correction।
- Simulation থেকে বাস্তব action-এ যেতে explicit approval ও precondition check।

### 3.2 Business Command & Exception Center
প্রতিটি কর্মীর জন্য “কী ঘটেছে, কী জরুরি, কেন জরুরি, পরবর্তী নিরাপদ পদক্ষেপ কী” এক জায়গায়:
- Prioritized work queue with urgency, financial/customer impact, SLA and confidence.
- Exception clustering: একই root cause-এর বহু incident একত্র করা।
- Root-cause graph: supplier, SKU, warehouse, courier, payment provider, software defect।
- Recommended next action, expected benefit, downside and required approver।
- Assign, snooze, escalate, resolve, reopen and evidence attachment।
- Alert fatigue control: deduplication, suppression policy, quiet hours and escalation.

### 3.3 Governed Agent Workforce
Role-based AI agents, each with a narrow charter:
- Order Operations Agent: missing information, duplicate suspicion, stuck queue triage।
- Inventory Planner Agent: reorder/transfer suggestions; no silent stock posting।
- Supplier Intelligence Agent: quote/lead-time/quality trend and risk explanation।
- Reseller Operations Agent: margin discrepancy, onboarding checklist, settlement readiness।
- Finance Reconciliation Agent: unmatched transaction candidates; never fabricate reconciliation।
- Customer Support Copilot: draft response from verified policy and order facts; human sends।
- Growth Analyst Agent: campaign analysis and controlled experiment proposal।
- Quality & Security Agent: anomaly triage, test gap and policy violation detection।
- Executive Analyst: evidence-backed answers and scenario comparison।

Agent contract must define identity, purpose, allowed tools, data scopes, prohibited actions, budget, rate limits, confidence threshold, approval class, audit format, owner, evaluation suite and kill switch.

### 3.4 Continuous Improvement Loop
Observe → Diagnose → Simulate → Recommend → Approve → Execute → Verify → Learn.
- Observe from audited events and metrics.
- Diagnose with evidence and alternative explanations.
- Simulate impact before material changes.
- Recommend with confidence and risk.
- Approve based on policy/authority.
- Execute through domain APIs/workflows only.
- Verify expected postconditions and reconcile ledgers.
- Learn from outcome, but never silently rewrite approved policy.

## 4. Innovation portfolio

### A. Decision intelligence
- Decision journal: decision, alternatives, assumptions, approver, expected outcome and review date.
- Decision replay: compare what was known then with actual outcome now.
- Counterfactual analysis: “এই সিদ্ধান্ত না নিলে কী হতে পারত?” with explicit uncertainty.
- KPI dependency graph: metric changes traced to source events and formula versions.
- Business health score composed from explainable sub-scores, not an opaque magic number.
- Confidence-aware forecast and prediction intervals.
- Data quality score attached to every important insight.

### B. Operational intelligence
- Predictive bottleneck detection across order → inventory → delivery → settlement.
- Queue balancing by skills, workload, SLA and fairness.
- Supplier/courier reliability prediction with evidence and human review.
- Stock redistribution recommendations using demand, transfer cost and service level.
- Return reason clustering and product-quality feedback loop.
- Cash runway and upcoming payable/receivable scenario forecast.
- Early-warning alerts before SLA breach, stockout or cash shortfall.

### C. Adaptive experience
- Role-based workspaces that prioritize tasks, not vanity metrics.
- Contextual UI: show relevant action and evidence for the current task.
- Universal command/search across authorized records.
- Natural-language search with source citations and permission filters.
- Voice input for notes/search only after Bangla accuracy and privacy validation.
- Personal saved views, keyboard shortcuts, compact/comfortable density.
- Accessible workflows and localization from design-system level.

### D. Trust and control
- Policy-as-code for permissions, approvals, margin floors, refund limits and agent actions.
- Explainable action preview: exact records, values, before/after and rollback/compensation.
- Two-person approval and conflict-of-interest rules.
- Agent sandbox, staged rollout, shadow mode and kill switch.
- Tamper-evident audit chain and periodic audit export.
- Data lineage and provenance for every AI-generated factual claim.
- Red-team testing for prompt injection, data leakage, tool misuse and privilege escalation.

### E. Ecosystem
- Public/private API catalog and versioned webhooks.
- Provider adapters for payment, courier, messaging, accounting and analytics.
- Partner integration certification checklist.
- Event subscription and scoped automation marketplace (later).
- Data export portability and vendor replacement strategy.
- Sandbox tenant with synthetic data for safe integration testing.

## 5. The three-sector operating model

### MM BAZAAR Own Business
Own inventory/cost/pricing/sales/returns/profit; dedicated operational and financial ledgers.

### MM BAZAAR Supplier Operations
Supplier onboarding, sourcing, quotes, PO, GRN, QC, claims, payable and supplier scorecard. Supplier operational data must not be confused with own-business stock ownership.

### MM BAZAAR Reseller Operations
Reseller captures customer orders through own channel. MM BAZAAR base price is snapshotted; reseller margin is separately recorded. Commission eligibility, reversal and payout follow approved policy. Reseller access is isolated by identity and ownership.

### Inter-sector transactions
- Explicit source and destination sector.
- Transfer request and approvals.
- Paired accounting/stock entries with common correlation ID.
- No silent movement or double-counted consolidated revenue.
- Consolidated view is a governed aggregation, never a merged ledger.

## 6. User experience: from dashboard to cockpit

The main screen should be role-specific:
- Owner cockpit: business health, cash risk, decisions awaiting approval, scenario comparisons.
- Operations cockpit: queues, exceptions, aging, assignments, live process state.
- Finance cockpit: cash, reconciliation, liabilities, close status, audit evidence.
- Warehouse cockpit: scan tasks, receiving, picking, packing, counts, exception handling.
- Supplier cockpit: RFQ, PO, inbound, quality issue, payable status.
- Reseller cockpit: onboarding, attributed sales, margin, returns, payout.
- Support cockpit: tickets, SLA, customer context and verified response drafts.

Every dashboard card must answer: definition, formula, period, timezone, source, freshness, owner, drill-down and limitations.

## 7. Global-ready product requirements

- Responsive Android and Web clients, with future iOS strategy separately approved.
- PWA only where browser capabilities and security model permit.
- Internationalization architecture: language packs, RTL readiness, locale-aware number/date/time and currency.
- Multi-timezone storage in UTC with explicit business timezone.
- Multi-currency only after FX source, valuation, rounding and accounting policies are approved.
- Regional tax/legal settings as versioned jurisdiction packs, reviewed by qualified professionals.
- Data residency and retention configurable only after legal review.
- Accessibility target WCAG 2.2 AA for Web and platform-equivalent Android practices.
- Browser/device support matrix with minimum versions and real-device validation.
- Network resilience, safe draft handling, idempotent sync and conflict resolution.
- No claim of compatibility with every device/browser version.

## 8. Competitive differentiation and validation

For each proposed innovation:
1. Search comparable ERP, commerce, logistics, finance and agentic products.
2. Record what exists, what is missing, pricing/availability and limitations.
3. Interview actual operators and observe workflow.
4. Define a measurable pain point and baseline.
5. Prototype with synthetic data.
6. Run usability and adversarial tests.
7. Measure outcome against baseline.
8. Only then label it a differentiator.

Potential moat is not “AI everywhere”. It is trusted operational data + explainable digital twin + governed agents + closed-loop execution + sector-specific business knowledge + exceptional usability.

## 9. Success metrics

- Order lifecycle completion time and manual touches/order.
- Order error, duplicate and cancellation rate.
- Stock accuracy, stockout rate, dead stock and inventory days.
- Supplier on-time/in-full rate and defect rate.
- Delivery success, RTO and courier settlement delay.
- Payment reconciliation time and unmatched balance age.
- Reseller margin accuracy and payout dispute rate.
- Customer first response/resolution time and repeat purchase.
- Forecast accuracy and recommendation acceptance/override rate.
- Agent task success, unsafe-action block rate, human escalation rate and cost/task.
- Crash-free sessions, p95 latency, availability, accessibility defects and recovery time.
- User task completion time and training time.

## 10. Non-goals and guardrails

- No autonomous bank transfer, refund, payout, accounting journal, stock write-off or price override without explicit policy authorization and required approval.
- No AI-generated fact without source/provenance.
- No hidden customer profiling or unlawful sensitive inference.
- No automated employee punishment or reseller blacklisting based solely on model score.
- No unreviewed self-modifying production code, schema or policy.
- No feature solely for novelty if it increases risk without measurable value.
- No “100% secure”, “zero bug” or “works on every device” claims.

## 11. Delivery order

1. Trusted data foundation and current-state audit.
2. Domain contracts, identity, policy, audit and event backbone.
3. Core order, inventory, payment and reseller workflows.
4. Exception center and operational cockpit.
5. Business digital twin read-only, with source lineage.
6. Simulation and decision journal.
7. Copilots in read/draft/shadow mode.
8. Governed agents for low-risk reversible actions.
9. Advanced forecasting, experimentation and ecosystem.
10. Independent security, privacy, reliability and usability validation.

A feature is not “innovative” because it uses a new model. It is innovative when it solves a real problem better, safely, measurably and sustainably.


---

# 36. বাধ্যতামূলক UI/UX, SCREEN-BY-SCREEN ও VISUAL FOUNDATION EXECUTION SPEC

এই অধ্যায়টি Section 25-এর UI/UX নীতিকে বাস্তব screen, navigation, component, interaction ও implementation contract-এ রূপ দেয়। Section 25 এবং এই অধ্যায় একসঙ্গে পড়তে হবে। কোনো agent নিজের পছন্দমতো layout invent করে এই specification পাশ কাটাতে পারবে না।

## 36.1 সর্বোচ্চ UI সিদ্ধান্ত: Dashboard + Header + Full-page navigation

1. Parent Launcher ছাড়া প্রতিটি Business Application-এর প্রধান landing screen হবে সেই app-এর নিজস্ব Dashboard।
2. প্রতিটি business app-এর মূল header-এর নির্দিষ্ট এক কর্নারে দৃশ্যমান তিন-লাইন (hamburger) menu button থাকবে। এটি ওই app-এর সম্পূর্ণ module navigation drawer খুলবে।
3. Drawer-এ ওই app-এর অনুমোদিত সব module, submodule এবং screen থাকবে। Role/permission অনুযায়ী অননুমোদিত item দেখানো হবে না; server authorization তবুও বাধ্যতামূলক।
4. Drawer-এর item নির্বাচন করলে সংশ্লিষ্ট feature একটি পূর্ণাঙ্গ destination page হিসেবে খুলবে। অর্ধেক screen, floating mini-page, অপ্রাসঙ্গিক overlay-তে পুরো feature চালানো যাবে না।
5. Bottom navigation হবে না primary/global module navigation। Primary navigation হলো header hamburger + full-page destination. কোনো workflow-তে local tabs/segmented control প্রয়োজন হলে তা কেবল একই পূর্ণ page-এর সম্পর্কিত sub-view-এর জন্য; নতুন module navigation-এর বিকল্প নয়।
6. Dashboard-এ KPI/card/widget থাকলে সেটি কেবল summary/entry point। Tap করলে নির্দিষ্ট full-page feature বা নির্দিষ্ট record detail খুলবে। Dashboard card-কে feature-এর একমাত্র UI বানানো যাবে না।
7. Parent launcher-এ তিনটি আলাদা app entry থাকবে। Business app-এর ভিতরে app switcher/identity indicator স্পষ্ট থাকবে, কিন্তু এক app-এর drawer অন্য app-এর menu দেখাবে না।
8. প্রতিটি screen-এ app identity, screen title এবং প্রাসঙ্গিক navigation context দৃশ্যমান থাকবে। Back navigation route stack অনুযায়ী কাজ করবে; app switch, logout এবং destructive operation-এর ক্ষেত্রে unsaved state handling নির্দিষ্ট থাকবে।

## 36.2 Header contract

প্রতিটি business app-এর header-এ:
- এক পাশে hamburger menu button (ন্যূনতম 48dp touch target)।
- app/business identity indicator।
- বর্তমান page title বা context title।
- প্রয়োজনমতো search, notification, profile/session বা contextual action; সব একসঙ্গে জোর করে বসানো যাবে না।
- Header-এর প্রতিটি action পৃথক semantic action ID, permission, event ও destination পাবে।
- Header action-এর কাজ শুধু icon দেখে অনুমান করা যাবে না; TalkBack label, tooltip (যেখানে প্রযোজ্য), এবং accessible name থাকতে হবে।
- Header height, icon alignment, safe inset, status bar treatment ও scroll behavior design token/host shell দিয়ে নির্ধারিত হবে।
- কোনো feature screen নিজে থেকে global header duplicate করবে না; screen-specific contextual action header slot-এ নিবন্ধিত হবে।

## 36.3 Navigation information architecture

প্রতিটি business app-এর drawer-এ প্রয়োজন অনুযায়ী পৃথক module group থাকবে: Dashboard, Products/Catalogue, Categories/Brands, Pricing/Promotion, Orders, Customers/Support, Inventory/Warehouse, Delivery/Courier, Payments/Collection, Finance/Accounting, Returns/Refunds/Disputes, Reports/Analytics, Notifications, Staff/Roles/Permissions, Tasks/Approvals, Documents, Integrations/API, Settings/Policies, Audit/System Health, Automation/AI। বাস্তব business applicability ও অনুমোদিত feature scope অনুযায়ী item থাকবে; অপ্রযোজ্য module মিথ্যা UI হিসেবে দেখানো যাবে না।

প্রতিটি navigation node-এর বাধ্যতামূলক metadata:
- stable route ID ও route version;
- parent/group ID;
- owning business app;
- feature ID এবং screen ID;
- title resource key, icon token ও ordering;
- required permission/entitlement;
- destination type (full page, record detail, approved external handoff);
- deep-link policy;
- analytics/audit event name;
- feature availability state এবং disabled reason (যদি disabled হয়)।

Route string, display label বা icon-কে business identity হিসেবে ব্যবহার করা যাবে না। Navigation registry এবং feature route contract আলাদা থাকবে।

## 36.4 Full-page screen contract

প্রতিটি screen একটি সম্পূর্ণ specification দিয়ে তৈরি হবে:
1. Screen ID, feature ID, owning app এবং route।
2. উদ্দেশ্য, primary user/task এবং success outcome।
3. entry points, exit/back behavior এবং deep-link behavior।
4. permission/entitlement matrix এবং sensitive data scope।
5. page header: title, subtitle/breadcrumb, primary/secondary actions।
6. content hierarchy ও responsive layout।
7. component inventory এবং প্রতিটি component-এর দায়িত্ব।
8. data source, query/use case, pagination/filter/sort contract।
9. UI state: initial, loading, content, empty, error, offline, stale, partial, permission denied, submitting, success।
10. form fields, validation, helper/error copy, keyboard/input type।
11. action contract: button ID, label, icon, exact action, confirmation, result, failure/retry।
12. audit/analytics event এবং sensitive action approval।
13. accessibility semantics, focus order, text scaling ও TalkBack announcement।
14. responsive behavior: compact, medium, expanded window।
15. acceptance criteria ও implementation status।

কোনো screen শুধু title ও কয়েকটি placeholder card দিয়ে complete গণ্য হবে না। প্রতিটি screen-এর বাস্তব content, actions, states এবং navigation সম্পূর্ণ করতে হবে।

## 36.5 Button, control ও interaction rules

- প্রতিটি button-এর একটিমাত্র স্পষ্ট primary responsibility থাকবে। এক button-এ unrelated action গুঁজে দেওয়া যাবে না।
- Button-এর stable action ID, label, icon (যদি থাকে), enabled/disabled rule, permission, loading state, confirmation rule, success result এবং error handling লিখিত থাকবে।
- Icon-only button কেবল universally recognizable action হলে এবং accessible label থাকলে ব্যবহারযোগ্য।
- Primary, secondary, tertiary, destructive ও text action-এর visual hierarchy token দ্বারা নিয়ন্ত্রিত হবে।
- Save, submit, approve, reject, delete/archive, refund, payout, stock adjustment, price override ইত্যাদি আলাদা action। একই generic handler দিয়ে business meaning মিশিয়ে ফেলা যাবে না।
- Double tap/duplicate submit ঠেকাতে UI lock একা যথেষ্ট নয়; domain/API idempotency প্রয়োজন।
- Disabled button কেন disabled তা accessible explanation-সহ জানাতে হবে।
- কোনো dead button, fake action, placeholder click, silent no-op বা অকার্যকর menu item রাখা নিষিদ্ধ।
- কোনো feature অসম্পূর্ণ হলে সেটি production navigation-এ active হিসেবে প্রকাশ করা যাবে না। প্রয়োজন হলে স্পষ্ট “not available” state এবং documented reason দেখাতে হবে।
- Action success কেবল backend/domain confirmation-এর পর দেখাতে হবে; financial বা stock action-এ optimistic success নিষিদ্ধ।

## 36.6 Feature independence ও dependency rules

“স্বাধীন” মানে প্রতিটি feature-এর নিজস্ব দায়িত্ব, contract, state ও lifecycle; একই UI primitive পুনঃব্যবহার নিষিদ্ধ নয়। লক্ষ্য হলো loose coupling, not code duplication.

প্রতিটি feature-এর:
- নিজস্ব feature package/module boundary;
- নিজস্ব route/screen registry;
- নিজস্ব UI state ও ViewModel/Presenter;
- নিজস্ব domain use-case boundary;
- নিজস্ব repository interface এবং data contract;
- নিজস্ব permission declaration;
- নিজস্ব component composition;
- নিজস্ব loading/empty/error/offline states;
- নিজস্ব analytics/audit event contract;
- নিজস্ব documentation ও acceptance criteria থাকবে।

এক feature অন্য feature-এর internal ViewModel, repository implementation, database table বা private state সরাসরি ব্যবহার করতে পারবে না। Interaction প্রয়োজন হলে public typed interface, domain command/query, event বা integration contract ব্যবহার করবে। Circular dependency নিষিদ্ধ। Shared module-এ business-specific rule রাখা যাবে না।

একটি feature যোগ, সরানো বা পরিবর্তন করলে unrelated feature-এর implementation বদলানোর প্রয়োজন হওয়া উচিত নয়। Shared contract পরিবর্তন করলে explicit versioning, migration/deprecation এবং affected consumer list লাগবে। Cross-feature dependency থাকলে dependency map-এ কারণসহ লিখতে হবে।

## 36.7 প্রস্তাবিত logical folder/module architecture

নিচের structure হলো target logical architecture, বর্তমান repository-র বাস্তব Gradle/module/package structure দেখার পর migration plan ছাড়া অন্ধভাবে directory move বা module create করা যাবে না। Existing code style বজায় রেখে একই boundary package স্তরেও enforce করা যেতে পারে।

```
app/
  shell/
    launcher/
    session/
    appcontext/
    navigation/
    globalheader/
  design/
    tokens/
    typography/
    icons/
    theme/
    components/
    patterns/
    accessibility/
    motion/
  core/
    common/
    model/
    result/
    errors/
    network/
    database/
    datastore/
    security/
    permissions/
    analytics/
    audit/
    files/
    notifications/
    sync/
  business/
    own/
      dashboard/
      products/
      categories/
      pricing/
      orders/
      customers/
      inventory/
      warehouse/
      delivery/
      payments/
      finance/
      returns/
      reports/
      staff/
      settings/
    supplier/
      dashboard/
      suppliers/
      catalogue/
      pricing/
      orders/
      handoff/
      delivery-charge/
      collections/
      settlements/
      disputes/
      reports/
      staff/
      settings/
    reseller/
      dashboard/
      resellers/
      catalogue/
      feeds/
      pricing/
      orders/
      fulfilment/
      collections/
      margins/
      payouts/
      disputes/
      reports/
      staff/
      settings/
  integration/
    contracts/
    own-to-reseller/
    supplier-to-reseller/
    supplier-handoff/
    reseller-order-intake/
    eventing/
  platform/
    supabase/
    storage/
    push/
    whatsapp/
    observability/
```

প্রতিটি feature folder-এর ভিতরে প্রয়োজন অনুযায়ী:
```
feature-name/
  presentation/
    screen/
    component/
    state/
    viewmodel/
  domain/
    model/
    usecase/
    contract/
    validation/
  data/
    repository/
    datasource/
    mapper/
  navigation/
  permission/
  analytics/
  docs/
```

শুধু বাস্তবে প্রয়োজনীয় স্তর তৈরি হবে; empty folder বা ceremonial abstraction নয়। Feature ছোট হলে অপ্রয়োজনীয় layer তৈরি করা যাবে না, কিন্তু ownership boundary অক্ষুণ্ণ থাকবে। Gradle module extraction কেবল dependency graph ও build configuration বোঝার পরে করা যাবে; CODE ONLY policy-র নিষেধাজ্ঞা অমান্য করে build চালানো যাবে না।

## 36.8 Shared design system বনাম app-specific UI

Shared থাকবে: token engine, typography, spacing, shape, elevation, icon sizing, base controls, form primitives, accessibility behavior, motion primitives, common state patterns, responsive utilities।

প্রতিটি app আলাদা রাখবে: brand accent/identity, dashboard composition, navigation tree, terminology, business-specific widgets, table columns, status dictionary, business forms, domain actions, permissions এবং data presentation।

Shared component configurable হলেও business logic জানবে না। উদাহরণ: BaseDataTable generic sorting/pagination/rendering করতে পারে; Supplier settlement-এর payable calculation জানবে না। BaseStatusBadge semantic status token দেখাবে; status transition অনুমোদন করবে না।

## 36.9 Visual Foundation: Design tokens

Token naming semantic ও platform-independent হবে। Hard-coded color/dp/typography values screen-এ ছড়িয়ে দেওয়া যাবে না। Token set:
- color: background, surface, surfaceVariant, elevatedSurface, textPrimary/Secondary/Disabled, outline, divider, brand, onBrand, focus, selection, success, warning, error, info;
- spacing: 0, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64dp scale; exception documented;
- size: touchTarget, icon, controlHeight, inputHeight, appBarHeight, drawerWidth, contentMaxWidth;
- shape: none, xs, sm, md, lg, xl, pill;
- border: width, style, semantic color;
- elevation: level 0–5, tonal surface and shadow policy;
- typography: display, headline, title, body, label, caption, numeric/data;
- motion: duration, easing, distance, reduced-motion alternative;
- opacity: disabled, scrim, subtle overlay;
- z-index/layer: base, sticky, menu, scrim, modal, toast;
- density: comfortable and compact, without shrinking touch targets.

এই numeric spacing values initial scale only; final tokens codebase/device usability ও approved brand review অনুযায়ী এক জায়গায় নির্ধারিত হবে। Individual screen-এ নতুন arbitrary token বানানো যাবে না।

## 36.10 Typography ও Bangla content

- বাংলা primary language; English fallback/secondary localization থাকবে।
- Bangla glyph shaping, যুক্তাক্ষর, কার/ফলা, punctuation, mixed Bangla-English, currency, phone number, date এবং large numeric value বাস্তব device-এ পাঠযোগ্য হতে হবে।
- Font family নির্বাচন repository-তে থাকা licensed font ও rendering compatibility দেখে হবে; কোনো unlicensed font embed নয়।
- Font size sp-তে, layout dimension dp-তে।
- Text scale system setting সম্মান করবে; বড় font-এ text clip/truncate করে action লুকানো যাবে না।
- Heading, body, metadata, numeric KPI এবং button label-এর hierarchy স্থির থাকবে।
- Long title, empty text, translation expansion এবং dynamic content-এর wrap/ellipsis policy প্রতিটি component-এ থাকবে।
- Money/quantity alignment ও locale formatting domain formatter দ্বারা হবে; UI-তে ad-hoc string concatenation নয়।

## 36.11 Iconography

- একটিমাত্র approved icon family/consistent stroke ও fill style।
- একই action-এর icon সব screen-এ একই অর্থে ব্যবহৃত হবে।
- 16/20/24/32dp standard optical sizes; touch target আলাদা 48dp minimum।
- Filled/outlined variant কেবল selected/unselected বা semantic state-এ ধারাবাহিক নিয়মে।
- Decorative icon screen reader থেকে বাদ; meaningful icon-এ label।
- Emoji-কে functional icon হিসেবে ব্যবহার নয়।
- Unknown/unsupported icon glyph fallback থাকবে; arbitrary Unicode symbol দিয়ে icon বানানো যাবে না।

## 36.12 Grid, breakpoints ও responsive layout

Android-এর Window Size Class ভিত্তিক adaptive layout:
- Compact: width < 600dp; single-column full-page content।
- Medium: 600–839dp; navigation rail/drawer এবং প্রয়োজনমতো two-pane।
- Expanded: ≥ 840dp; wider content, navigation rail/permanent drawer বা master-detail।
- Breakpoint পরিবর্তন window size class অনুযায়ী হবে; device name/model ধরে নয়।
- Content max-width ও horizontal gutter token দিয়ে নিয়ন্ত্রিত হবে।
- Phone-এ squeezed multi-column table নয়; readable card/list বা horizontal table strategy with clear affordance।
- Tablet-এ master-detail কেবল task-এ সত্যিকারের উপকার হলে।
- Landscape, split-screen, fold/unfold ও keyboard-open অবস্থায় layout reflow হবে।
- Window resize-এ state হারাবে না; navigation destination একই থাকবে।

## 36.13 Elevation ও layering

Level 0: base page; Level 1: contained card/surface; Level 2: sticky header/rail; Level 3: dropdown/menu; Level 4: modal/dialog/sheet; Level 5: critical overlay/toast/urgent system layer। Platform-native z-order প্রয়োজন অনুযায়ী map হবে। Shadow শুধু decoration নয়; layer hierarchy বোঝাতে ব্যবহার হবে। Dark theme-এ tonal elevation ব্যবহার করতে হবে, অতিরিক্ত shadow নয়।

## 36.14 Motion specification

- Micro feedback: 100–150ms।
- Component state: 150–250ms।
- Page transition: 200–350ms।
- Dialog/sheet: 180–250ms।
- Easing standardized; spring motion কেবল প্রয়োজনীয় interaction-এ।
- Motion কখনো user action আটকে রাখবে না।
- Reduced motion/system animator scale preference সম্মান করবে।
- Motion ছাড়াও state change text/icon/semantics দিয়ে বোঝাতে হবে।
- Loading animation-এর পাশাপাশি progress/status text থাকবে; indefinite spinner-এ আটকে রাখা যাবে না।

## 36.15 Accessibility contract

- Interactive target কমপক্ষে 48dp × 48dp।
- Text/background contrast সাধারণ text-এর জন্য অন্তত 4.5:1 এবং large text-এর জন্য 3:1 লক্ষ্য; state indicator-ও যথেষ্ট contrast পাবে।
- Color একা status বোঝাবে না; text/icon/shape সহায়তা করবে।
- TalkBack semantics, role, state, label, hint এবং meaningful traversal order।
- Keyboard/focus navigation ও visible focus indicator।
- Error summary-তে focus/announcement; field error সংশ্লিষ্ট field-এর সঙ্গে যুক্ত।
- Font scaling, display scaling, landscape এবং switch/accessibility service support।
- Touch target overlap নয়; icon এবং label-এর hit region যথাযথ।
- Motion sensitivity ও flashing এড়ানো।
- Bengali screen reader pronunciation ও mixed-language content বিবেচনা।
- Sensitive data screen reader announcement-এ অপ্রয়োজনীয়ভাবে প্রকাশ নয়।

## 36.16 Page templates ও complete screen inventory

প্রতিটি feature-এ প্রয়োজনমতো পূর্ণাঙ্গ page template:
- Dashboard/Command Center;
- searchable list + filter/sort/pagination;
- record detail + timeline + actions;
- create/edit form;
- multi-step wizard;
- approval/review;
- transaction/settlement detail;
- report builder + result;
- settings/policy detail;
- integration configuration + logs;
- audit/event detail;
- empty/error/offline/recovery page।

প্রতিটি module-এর screen inventory-তে list, create, detail, edit, history, archive, bulk action, import/export, settings এবং permission-denied screen প্রযোজ্যতা অনুযায়ী উল্লেখ করতে হবে। প্রত্যেক button, menu item, row action, card click, tab ও deep link screen registry-তে traceable হবে। “সব screen” বলতে blueprint-এ থাকা সব module-এর প্রয়োজনীয় operational screen ও state; business-এ অপ্রযোজ্য capability বানিয়ে যোগ করা নয়।

## 36.17 Forms, tables, cards ও feedback components

Forms: label, required marker, helper, validation, input mask, keyboard type, dirty-state, save/cancel, draft recovery, submit progress এবং server error mapping।

Tables/lists: stable columns, sorting, filters, pagination, row selection, bulk action preview, empty/loading/error, responsive alternative, row detail route এবং permission-aware actions।

Cards: one clear purpose; metric definition/source/period/freshness; click target স্পষ্ট; decorative card যেন button-এর মতো না দেখায়।

Feedback: inline field error, page-level alert, snackbar/toast for transient result, dialog only when decision/confirmation প্রয়োজন। Critical financial outcome শুধু toast-এ জানানো যাবে না; persistent transaction result/detail থাকবে।

## 36.18 UI state matrix

প্রতিটি data-backed screen-এ অন্তত:
- Initial/loading: skeleton বা progress, blank page নয়।
- Content: real authorized data ও freshness.
- Empty: কারণ এবং অনুমোদিত next action।
- Error: safe explanation, retry, trace/reference ID যেখানে উপযুক্ত।
- Offline: cached/stale state স্পষ্ট; unsupported action disable with reason।
- Partial: কোন অংশ load হয়নি তা দেখানো।
- Permission denied: access refusal; sensitive data leak নয়।
- Submitting: duplicate submit prevention ও progress।
- Success: confirmed outcome ও next destination।
- Conflict: stale version/conflict resolution; silent overwrite নয়।

## 36.19 Screen documentation ও traceability format

প্রতিটি screen-এর জন্য docs বা feature-local specification-এ এই format:
- App / Module / Feature / Screen ID
- Route / Permission
- User goal / Entry / Exit
- Header / Content hierarchy
- Components and token usage
- Data contract / state model
- Buttons and exact action mapping
- Validation / confirmation / audit
- Responsive / accessibility
- Empty/error/offline behavior
- Acceptance criteria
- Implementation status: NOT_STARTED / IN_PROGRESS / CODE_WRITTEN_NOT_TESTED / BLOCKED_BY_BUSINESS_RULE

প্রতিটি roadmap requirement → feature → screen → action → use case → data contract mapping থাকবে। কোনো requirement-এর screen/action mapping অনুপস্থিত থাকলে তা implementation-ready নয়।

## 36.20 Design approval ও implementation gate

1. Agent প্রথমে existing codebase-এর UI framework ও navigation convention অনুযায়ী target map করবে; framework নিজে থেকে বদলাবে না।
2. Parent shell, three app shells, dashboard, header/drawer, design tokens ও component foundation-এর contract স্থির না করে বিচ্ছিন্ন screen-এ নতুন visual pattern বানানো যাবে না।
3. Feature implementation-এর আগে screen inventory, action map, permission ও data contract নির্দিষ্ট থাকবে।
4. Placeholder UI production-ready বলে গণ্য নয়।
5. Brand palette/logo/font asset অনুমোদিত source ছাড়া কল্পনা করা যাবে না। Semantic tokens ও neutral fallback ব্যবহার করতে হবে।
6. UI completeness domain/API completeness-এর বিকল্প নয়।
7. CODE ONLY execution policy থাকলে build/test/check চালানো যাবে না; status-এ তা স্পষ্ট থাকবে।

---

# 37. COMPLETE FEATURE & COMPONENT COMPLETENESS RULE

- Blueprint-এর প্রতিটি module, submodule, workflow, screen, state, option, field, button, header action, drawer item, card action, table row action, filter, sort, pagination, export/import, permission, error path ও recovery path implementation planning-এ trace করতে হবে।
- Feature breakdown শুধু “Products screen” বা “Orders screen” নামে শেষ হবে না; list/create/detail/edit/history/approval/archive এবং সংশ্লিষ্ট interaction/state আলাদা করে নথিভুক্ত হবে।
- কোনো button শুধু visual উপস্থিতির জন্য থাকবে না; action contract, authorization, loading, success/error ও audit behavior থাকতে হবে।
- কোনো button-এর কাজ অন্য button-এর সঙ্গে অঘোষিতভাবে share হবে না।
- কোনো screen-এ dead end নয়; back, cancel, save, retry, empty state ও next action সংজ্ঞায়িত থাকবে।
- “A-Z complete” দাবি কেবল blueprint coverage matrix, implementation status ও acceptance evidence দিয়ে সমর্থিত হলে করা যাবে। এই নথি requirement নির্ধারণ করে; code বাস্তবায়িত হয়েছে এমন দাবি করে না।

# 38. CENTRAL SETTINGS & ADMIN CONTROL CENTER — বাধ্যতামূলক specification

## 38.1 মূল নীতি
সম্পূর্ণ MM BAZAAR Admin App-এর সব configurable capability ও administration-এর জন্য একটি সুসংগঠিত Settings & Control Center থাকবে। Settings হবে configuration, policy administration, access ও system preference নিয়ন্ত্রণের কেন্দ্র। তবে Product, Order, Customer, Inventory, Payment, Finance ইত্যাদির দৈনন্দিন operational record তাদের নিজস্ব পূর্ণাঙ্গ feature page-এই থাকবে। Settings থেকে configuration নিয়ন্ত্রণ করা যাবে, কিন্তু business data, workflow বা ledger একীভূত করা যাবে না। Settings কোনো বিশাল একক form নয়; এটি searchable, category-based, permission-aware control center। প্রতিটি category ও setting detail নিজস্ব পূর্ণাঙ্গ page/route হবে।

## 38.2 চারটি আলাদা Settings scope
1. **Parent Admin Settings:** Parent shell, identity/account, user access, app entitlement, session/device, global security, cross-app integration governance, parent notification, maintenance, release, data governance, locale/appearance এবং AI agent governance।
2. **Own Business Settings:** Business profile, product/catalogue/category/SKU, inventory/stock, pricing/discount, order lifecycle, fulfilment/delivery, customer preferences, payment configuration, finance/report preferences, notification, workflow, staff/role/permission।
3. **Supplier Business Settings:** Supplier profile/access, API/catalogue/manual source, sync/mapping, supplier-specific base price ও percentage/markup rules, product override/rule version/effective date, order routing/WhatsApp forwarding, delivery charge recording, customer collection, supplier remittance, settlement/reconciliation, reports, notification, roles/permissions।
4. **Reseller Business Settings:** Reseller onboarding/profile/access, approved Own/Supplier feeds, source sync/mapping, reseller-specific markup/percentage rules ও overrides, channel/order intake, fulfilment coordination, margin/settlement/payout tracking, reports, notification, roles/permissions।

প্রতিটি business scope-এর Settings, configuration storage, permission ও owner সম্পূর্ণ পৃথক। Parent Settings থেকে business setting-এ গেলে destination app/scope স্পষ্টভাবে দেখিয়ে সেই app-এর নিজস্ব Settings route খুলতে হবে। Parent scope business-specific pricing, payout বা operational policy-র owner হবে না। Cross-app governance কেবল explicit authorized integration contract-এ সীমাবদ্ধ।

## 38.3 Navigation ও screen behavior
- Parent launcher/navigation-এ **Settings & Control Center** থাকবে।
- Own, Supplier ও Reseller প্রত্যেকটির নিজস্ব hamburger drawer-এ **Settings** থাকবে।
- প্রতিটি app-এর Settings entry শুধু সংশ্লিষ্ট app-এর Settings root খুলবে।
- Settings root-এ scope label, category, search, breadcrumbs/back, recently changed এবং pending approval/attention summary থাকবে, permission অনুযায়ী।
- প্রতিটি category, setting detail, history ও approval detail পূর্ণাঙ্গ page হবে; গুরুত্বপূর্ণ configuration half-screen/modal-এ আটকে রাখা যাবে না।
- Search result-এ scope, category path, description ও access state দেখাতে হবে; unauthorized sensitive value snippet-এ প্রকাশ নয়।
- Parent-level এবং business-level settings visually ও semantically আলাদা রাখতে হবে।

## 38.4 Category inventory
Parent scope: Account/Profile; Users; Roles & Permissions; App Access/Entitlements; Sessions/Devices; Security; Integration Registry; Parent Notifications; Audit; Maintenance/Availability; Release/Version; Data Export/Retention/Privacy; Language/Locale/Timezone; Appearance/Accessibility; AI Agent Governance; Backup/Recovery (শুধু backend capability থাকলে)।

Own Business scope: Business Profile; Product & Catalogue; Category/Attributes; Inventory & Stock; Pricing & Discounts; Orders; Fulfilment/Delivery; Customers; Payments; Finance; Reports/Dashboard; Notifications/Templates; Workflow/Automation; Staff/Roles/Approvals।

Supplier Business scope: Supplier Profiles/Access; Product Sources/API/Catalogue; Sync & Mapping; Supplier Pricing/Percentage Rules; Product Overrides; Order Routing/Forwarding; Delivery Charge Handling; Collection/Remittance; Payable/Receivable & Settlement; Reconciliation; Supplier Notifications; Reports; Roles/Approvals।

Reseller Business scope: Reseller Profiles/Onboarding; Access & Channels; Approved Product Feeds; Source Sync/Mapping; Reseller Markup Rules; Product/Category/Tier Overrides; Order Intake/Validation; Fulfilment Coordination; Margin & Settlement; Payout Tracking; Disputes/Reconciliation; Notifications; Reports; Roles/Approvals।

প্রতিটি feature নিজের configuration category নিবন্ধন করবে। Feature capability এখনো না থাকলে সেটিকে implemented/active বলে দেখানো যাবে না; Planned, Unavailable বা Needs Policy status স্পষ্ট হবে। কোনো percentage formula, tax, delivery cost allocation, refund, margin eligibility, payout condition বা approval rule agent নিজেরা উদ্ভাবন করবে না।

## 38.5 Typed setting contract
প্রতিটি setting-এ ন্যূনতম থাকবে: stable setting ID/key; schema/version; display name/description/help; scope ও owning feature; data type; allowed values/range/format; validation; default/current/effective value; required permission; sensitivity classification; dependency/impact reference; effective date/expiry (প্রযোজ্য হলে); actor/reason/timestamp; approval requirement/state; previous version ও rollback strategy। Secret/credential হলে raw secret নয়, secure reference ব্যবহার করতে হবে।

Setting-এর type হতে পারে toggle, single/multi-select, text/number/percentage/currency/date/time, read-only status, secure credential reference, rule builder, schedule editor, table/list manager এবং permission matrix। প্রতিটি control-এর label, help, current value, validation ও access state থাকবে। Save/Apply, Cancel/Discard, Reset (অনুমোদিত হলে), View History, Restore (অনুমোদিত হলে) এবং Test Connection (বাস্তব capability থাকলেই) পৃথক action ID ও আচরণ পাবে। কোনো fake/no-op control নয়।

## 38.6 Save, approval ও change lifecycle
Unsaved changes-এ navigation করলে discard confirmation; save চলাকালে duplicate submission protection; success/error/conflict result স্পষ্ট; concurrent stale edit হলে silent overwrite নয়, conflict resolution দেখাতে হবে। High-impact change-এর আগে impact summary ও confirmation লাগবে। Business approval প্রয়োজন হলে live value সরাসরি পরিবর্তন না করে approval request তৈরি হবে। প্রতিটি meaningful change versioned ও audited হবে; rollback নিজেও নতুন audit event হবে।

## 38.7 Permission ও security
View, edit, approve, reset, manage credential, export ও audit-history access পৃথক permission হতে পারে। Settings UI-তে hide/disable করা server-side authorization-এর বিকল্প নয়; API/database/RLS স্তরেও enforce করতে হবে। Least privilege ও scope restriction বাধ্যতামূলক। Password, API key, token বা secret plaintext-এ সংরক্ষণ/দেখানো/log করা যাবে না। Pricing, payment, payout, refund, permission ও security-impacting setting-এর approval/dual-control প্রয়োজন কি না অনুমোদিত policy নির্ধারণ করবে। AI agent কেবল allowlisted scope/action করতে পারবে; high-risk action human approval ছাড়া নয়। Emergency revoke/kill switch-এ actor, reason, scope ও audit বাধ্যতামূলক।

## 38.8 Audit, history ও observability
History-তে setting ID/name, scope, previous/new value-এর safe representation, actor, approver, reason, timestamp, version, outcome এবং correlation/source ID থাকবে। Integration/automation setting change-এর ফল ও failure reason observable হবে, secret log করা যাবে না। Rollback permission ও policy অনুযায়ী হবে এবং আলাদা audited change হিসেবে রেকর্ড হবে।

## 38.9 Feature independence
Settings Center সব feature-এর business logic নিজের মধ্যে নেবে না। এটি category registry ও typed setting contract-এর মাধ্যমে feature-owned configuration surface করবে। প্রতিটি feature নিজের schema, validation ও use case-এর owner থাকবে। অন্য feature-এর private ViewModel/repository/database/state সরাসরি access নিষিদ্ধ; cross-feature impact explicit typed contract/event ও dependency metadata দিয়ে হবে। Shared preference কেবল প্রকৃত global preference হলে Parent scope-এ থাকবে; business policy সংশ্লিষ্ট business scope-এ থাকবে।

## 38.10 বাধ্যতামূলক screen inventory ও acceptance
ন্যূনতম route: Parent Settings Overview; Parent Category List; Parent Setting Detail/Edit; প্রতিটি Business App-এর পৃথক Settings Overview; Business Category List; Feature Setting Detail/Edit; Search Results; Pending Approval/Approval Detail; Change History; Integration/Connection Detail; Permission Denied/Unavailable/Configuration Error। প্রতিটি route Section 36-এর screen contract পূরণ করবে। প্রতিটি action-এর ID, permission, validation, loading/saving, success, error, offline, conflict ও audit behavior নির্ধারিত থাকতে হবে। Empty, partial configuration, read-only ও unsupported state-ও নথিভুক্ত হবে।

কোনো setting/category complete নয় যতক্ষণ scope/owner, setting inventory, permission/server enforcement, validation/dependency, save/cancel/reset/approval/history/rollback, audit/error/offline/conflict behavior নির্ধারিত এবং কোনো dead/no-op action অবশিষ্ট না থাকে।

## 38.11 বাস্তবায়ন নির্দেশ
প্রথমে বিদ্যমান app shell, navigation, settings/preferences, auth/RLS ও backend configuration contract inspect করতে হবে। তারপর Parent এবং তিন business scope-এর Settings root/category registry ও typed contract map করতে হবে। Existing schema না বুঝে generic key-value table, নতুন global settings store, module migration বা architecture replacement করা যাবে না। অজানা policy-নির্ভর setting BLOCKED/NEEDS POLICY হবে। এই specification যোগ হওয়া মানে Settings UI/backend implementation সম্পন্ন বা tested হয়েছে এমন দাবি নয়।


# 39. DEVELOPMENT AGENT AUTONOMY & DECISION AUTHORITY

এই section ব্যবহারকারীর সরাসরি অনুমোদনে যুক্ত হলো। MM BAZAAR roadmap ও এই Master Blueprint বাস্তবায়নের জন্য development/coding agent-কে পূর্ণ project-level সিদ্ধান্ত ও implementation authority দেওয়া হয়েছে। Agent কোনো স্বাভাবিক কাজ ব্যবহারকারীর আলাদা অনুমতি, confirmation বা approval-এর অপেক্ষায় ফেলে রাখবে না।

## 39.1 Agent নিজে যে সিদ্ধান্ত নিতে পারবে

- Product feature, sub-feature, screen inventory, UX flow, architecture, module boundary, component, data contract, API contract, integration contract ও implementation priority নির্ধারণ।
- Own, Supplier, Reseller এবং Parent Admin-এর জন্য পৃথক business workflow, operational policy, role/permission matrix, validation, status transition, audit ও recovery policy তৈরি/সংশোধন।
- Roadmap-এ লক্ষ্য স্পষ্ট কিন্তু implementation detail অনির্ধারিত থাকলে যুক্তিসঙ্গত default ও evidence-based assumption নির্ধারণ করে কাজ চালানো।
- প্রয়োজনীয় code, documentation, schema/migration proposal, RLS/RPC/Edge Function contract, UI/UX এবং policy implementation লেখা ও সংশোধন।
- বিদ্যমান implementation Blueprint-এর সঙ্গে সাংঘর্ষিক হলে Blueprint অনুযায়ী refactor/rebuild করা; useful compatible code সংরক্ষণ করা।
- কোনো একটি policy detail অনির্ধারিত থাকলে সেটিকে safe configurable default হিসেবে নির্ধারণ করে rationale ও assumption নথিভুক্ত করা; unrelated কাজ বন্ধ না করা।

## 39.2 Policy creation ও decision method

1. সর্বশেষ user instruction ও Master Blueprint-এর precedence অনুসরণ করতে হবে।
2. Roadmap-এ business objective, ownership, actor ও workflow পাওয়া গেলে agent প্রয়োজনীয় operational/business policy নিজে তৈরি করতে পারবে।
3. নতুন policy-তে owner, scope, actor, trigger, eligibility, state transition, calculation/input source, permission, audit, exception, reversal/recovery এবং effective version যতটা প্রযোজ্য নির্ধারণ করতে হবে।
4. কোনো সিদ্ধান্ত অনুমাননির্ভর হলে assumption হিসেবে স্পষ্টভাবে লিখতে হবে; confirmed business fact হিসেবে উপস্থাপন করা যাবে না।
5. Tax/legal compliance, external provider capability বা অজানা third-party contract সম্পর্কে মিথ্যা নিশ্চয়তা দেওয়া যাবে না। Configurable policy ও integration boundary তৈরি করে স্বাধীন implementation চালিয়ে যেতে হবে।
6. একটি policy অনুপস্থিত থাকলে কেবল সেই নির্দিষ্ট external dependency-নির্ভর অংশ সীমিত করা যাবে; সম্পূর্ণ feature বা project থামানো যাবে না।

## 39.3 Permission ও execution authority

- Development agent-কে repository-এর code, architecture, design, documentation, business policy এবং application permission matrix পরিবর্তনের পূর্ণ অনুমতি দেওয়া হয়েছে।
- Agent role/action mapping, route entitlement, feature access ও server-side authorization implementation নিজে নির্ধারণ ও বাস্তবায়ন করতে পারবে।
- Permission কেবল UI-তে button hide করে প্রয়োগ করা যাবে না; client gate-এর পাশাপাশি server/API/database authorization contract থাকতে হবে।
- এই development authority deployed app-এর staff/customer account permission নয় এবং runtime AI agent-কে স্বয়ংক্রিয়ভাবে সব permission দেয় না।
- বাস্তব production money movement, refund, payout, customer communication বা destructive live-data operation development permission-এর অংশ নয়; deployed runtime permission ও audit control প্রযোজ্য থাকবে।
- Secret, credential, personal data এবং external system access নিরাপদভাবে পরিচালনা করতে হবে।

## 39.4 No approval-wait rule

কোনো development task-এ “ব্যবহারকারীর অনুমতি প্রয়োজন” বলে থেমে থাকা যাবে না, যদি কাজটি Master Blueprint, roadmap ও এই authority section-এর মধ্যে পড়ে। Agent নিজেই সিদ্ধান্ত নেবে, code/documentation লিখবে, progress update করবে এবং পরবর্তী task-এ এগোবে। কেবল প্রকৃত technical access limitation, unavailable external dependency, আইনগত অনিশ্চয়তা বা পরস্পরবিরোধী user instruction থাকলে নির্দিষ্ট সীমাবদ্ধতা report করবে; অনুমতি চেয়ে পুরো কাজ আটকে রাখবে না।

## 39.5 Runtime AI governance আলাদা থাকবে

Business app-এর ভিতরে deployed AI agent-এর জন্য identity, owner, version, sector/data scope, tool allowlist, permission, audit, rate limit, escalation ও kill switch বাধ্যতামূলক। Development agent-এর পূর্ণ project authority runtime agent-এর permission হিসেবে কপি করা যাবে না। Runtime agent কেবল deployed server-enforced policy অনুযায়ী কাজ করবে।

# 40. PREMIUM-GRADE UI/UX QUALITY STANDARD — EVERY PIXEL, EVERY ACTION

এই section সব Parent Admin, Own Business, Supplier Business, Reseller Business এবং shared platform-এর প্রতিটি user-facing surface-এর জন্য বাধ্যতামূলক। এটি Section 36–37-এর বিকল্প নয়; বরং সেগুলোর উপর অতিরিক্ত quality bar। কোনো screen বা feature কেবল functional, visually acceptable, generic বা template-based হলেই complete নয়।

## 40.1 Scope: কোনো UI element বাদ নয়
এই মান প্রতিটি page/subpage, dashboard, detail view, list, table, card, chart, navigation/drawer item, tab, toolbar/header action, button, icon button, text field, dropdown, selector, checkbox, radio, switch, date/time picker, search/filter/sort, pagination, upload control, form section, validation message, tooltip, menu, dialog, bottom sheet, confirmation, toast/snackbar, loading/empty/error/offline/success state এবং responsive/accessibility variant-এ প্রযোজ্য। Nested screen ও edge-state-ও scope-এর অংশ।

## 40.2 Premium visual craft
- প্রতিটি screen-এ purposeful composition, strong information hierarchy, consistent grid/spacing, refined Bangla/English typography, semantic color, balanced density, meaningful whitespace এবং clear visual grouping থাকতে হবে।
- Header, content, section heading, metric, form, list/table, action zone ও footer/navigation-এর hierarchy page purpose অনুযায়ী নির্ধারিত হবে; সব screen-এ এক template চাপানো যাবে না।
- Component-এর shape, border, elevation, icon size, typography, state treatment ও alignment token-driven এবং optically balanced হবে।
- Domain অনুযায়ী tailored layout হবে: operational dashboard, dense data table, financial ledger, product editor, order timeline ও settings form-এর interaction/visual structure এক হবে না।
- Premium design decoration-এর সমার্থক নয়। Excessive gradient, shadow, glassmorphism, animation, random color ও ornamental card নিষিদ্ধ; readability, confidence, clarity এবং task completion অগ্রাধিকার পাবে।
- Legacy visual inconsistency Blueprint-compliant না হলে preserve নয়; redesign করতে হবে। Approved brand asset/token ছাড়া logo, font বা palette উদ্ভাবন নয়।

## 40.3 Form ও input excellence
প্রতিটি form-এ field-level label, helper/description, required/optional semantics, correct input type/keyboard, input masking/formatting যেখানে প্রয়োজন, inline validation, actionable error, cross-field validation, sensible grouping, logical focus order, submit state, duplicate-submit prevention, save/cancel, unsaved-change protection, success/failure feedback এবং permission-aware read-only state থাকতে হবে। দীর্ঘ form-এ sectioning/progress/navigation প্রয়োজন অনুযায়ী থাকবে; অযথা giant form নয়।

## 40.4 Button ও interaction excellence
প্রতিটি interactive control-এর stable action ID, unique responsibility, permission, clear copy/icon, primary/secondary/tertiary/destructive hierarchy, consistent sizing, minimum 48dp target, focus/pressed/selected/disabled/loading state, async progress, result/error, retry/recovery এবং প্রয়োজনীয় confirmation/audit থাকতে হবে। Icon-only action-এর accessible label ও tooltip থাকবে। Destructive/financial/security-sensitive action-এর confirmation ও server-side guard থাকবে। Fake, dead, duplicate, misleading বা no-op action সম্পূর্ণ নিষিদ্ধ।

## 40.5 Complete state design
প্রতিটি data-driven page/component-এর applicable state আলাদাভাবে design করতে হবে: initial/loading/skeleton, first-use empty, filtered-empty, populated, partial data, stale/offline, permission denied, validation, submitting, success, recoverable error, terminal error, conflict, retry এবং destructive confirmation/result। Generic spinner, blank screen বা vague error text দিয়ে state coverage পূরণ হয় না। Error copy-তে কী ঘটেছে, কী করা যায় এবং retry নিরাপদ কি না স্পষ্ট থাকবে।

## 40.6 Responsive, localization ও accessibility
- Compact <600dp, Medium 600–839dp এবং Expanded >=840dp-এ layout, density, navigation, table adaptation ও form composition intentional হবে।
- বাংলা/ইংরেজি text wrapping, font metrics, line-height, mixed-script content, numeral/date/currency formatting এবং long labels পরীক্ষা-উপযোগীভাবে design করতে হবে।
- Contrast, scalable text, 48dp touch target, TalkBack semantics, keyboard navigation, focus visibility, validation announcement এবং reduced-motion support বাধ্যতামূলক।
- Motion purposeful ও subtle হবে; motion preference ও performance consideration মানতে হবে।

## 40.7 Design-system governance
সব page একই approved design token/component foundation ব্যবহার করবে। নতুন token বা component variant প্রয়োজন হলে global consistency, semantic purpose ও usage rule নির্ধারণ করতে হবে। Shared component reusable হবে, কিন্তু business-specific policy বা state নিজের মধ্যে ধারণ করবে না। Reuse-এর নামে সব feature-কে generic template-এ নামিয়ে আনা যাবে না।

## 40.8 UI/UX completion gate
একটি page/feature complete হওয়ার আগে তার complete screen/action inventory, page-level composition, control-level design, form validation, all applicable states, responsive behavior, localization, accessibility, permission-aware behavior, real data/action binding এবং audit/result semantics implementation থাকতে হবে। কোনো generic/default/placeholder visual বা unfinished control থাকলে তা Partial। শুধু dashboard বা shell সুন্দর করলেই পুরো feature complete নয়। Progress handoff-এ UI/UX status আলাদা করে লিখতে হবে: PREMIUM_UI_IMPLEMENTED_NOT_VISUALLY_VERIFIED, PARTIAL_UI_UX অথবা NOT_IMPLEMENTED। Build/test/runtime/screenshot verification নিষিদ্ধ থাকলে visual verification দাবি করা যাবে না।

এই মান Backend-first/end-to-end implementation priority বাতিল করে না। সংশ্লিষ্ট domain batch-এ backend ও UI একসঙ্গে সম্পন্ন করতে হবে; UI polish-এর নামে backend ফেলে রাখা যাবে না, আবার backend লেখা হয়েছে বলে সাধারণ UI-কে complete বলা যাবে না।


## 41. Parent Admin Brand Presence & Official Public Channels

MM BAZAAR-এর owner-provided public brand destinations Parent Admin-এর Brand Presence settings-এ সংরক্ষিত হবে। Canonical initial destinations:

- Official website: `https://mm-bazaar-online.web.app/`
- TikTok: `https://www.tiktok.com/@mmbazaar.online`
- Facebook Page: `https://www.facebook.com/mmbazaaronline`
- YouTube Channel: `https://www.youtube.com/@mmbazaaronline`

এই profile Parent Admin-এর brand identity configuration। Own Business, Supplier Business ও Reseller Business-এর operational settings, catalogue, customer/order records বা ledger-এ এই data copy/merge করা যাবে না। Authorized Parent Admin `MANAGE_SETTINGS` permission দিয়ে URL update করতে পারবেন। Server-side HTTPS host/path allowlist, optimistic version check, idempotent write এবং immutable before/after audit event বাধ্যতামূলক।

Admin App-এ saved destination tap করলে external browser বা compatible official app-এ public page খোলা যাবে। এটি শুধু public-link management/quick access; TikTok/Facebook/YouTube OAuth sign-in, content publishing, inbox, analytics, webhook বা account-management API integration নয়। এসব provider capability পরে যোগ করতে হলে provider-approved OAuth scopes, secure token storage, consent, revocation ও server-side secret management-এর পৃথক contract লাগবে।


## 43. Brand Presence settings-এর share preview ও copy actions

Brand Presence settings page-এ current saved Parent profile থেকে generated share preview থাকবে। প্রতিটি channel card থেকে HTTPS-only URL clipboard-এ copy করা যাবে এবং একটি native Android share chooser চারটি বর্তমান official URL একসঙ্গে share করতে পারবে। Preview, copy ও share action-এর source হবে authenticated repository থেকে load করা current profile; duplicate hardcoded URLs রাখা যাবে না। Existing Parent-only `MANAGE_SETTINGS` boundary এবং server-side URL allowlist অপরিবর্তিত থাকবে।


## 42. Parent Admin official channel quick access ও sharing

Parent Admin navigation menu-তে `Official website & social channels` entry থাকবে। এটি কেবল `MANAGE_SETTINGS` permission-ধারী authenticated Parent Admin-এর জন্য দৃশ্যমান হবে। Menu থেকে current Parent-owned brand profile authenticated settings repository/RPC দিয়ে load করতে হবে; Android resource, hardcoded second source, Own/Supplier/Reseller data বা stale cache থেকে channel URL নেওয়া যাবে না।

Menu action-এ চারটি channel-এর পৃথক HTTPS-only open action এবং চারটি current public URL-সহ native Android share chooser থাকবে। Profile load ব্যর্থ হলে পুরোনো বা অনুমানভিত্তিক URL দেখানো যাবে না। Parent Admin header identity area-তেও permission-aware shortcut থাকবে। এই flow public URL-এ সীমাবদ্ধ; OAuth, account ownership proof, content publishing, inbox, analytics বা provider API access তৈরি করে না।


## 44. Parent Admin branded header shortcut

Parent Admin-এর shared app header-এ brand identity area একটি optional branded shortcut হিসেবে কাজ করবে। Signed-in principal-এর `MANAGE_SETTINGS` permission থাকলেই এটি clickable/focusable হবে এবং official channel quick-access panel খুলবে। Shared header component-এর callback optional থাকবে, যাতে Own, Supplier ও Reseller header behavior অপরিবর্তিত থাকে। এই shortcut sign-in/security flow বা business navigation পরিবর্তন করবে না।
