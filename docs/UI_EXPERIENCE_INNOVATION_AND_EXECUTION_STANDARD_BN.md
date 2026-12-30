# MM BAZAAR — UI Experience Innovation & Execution Standard

**Version:** 1.0  
**Status:** Product-wide mandatory UX specification  
**Branch:** main  
**Companion:** `NEXT_GENERATION_UI_UX_AND_DESIGN_SYSTEM_BN.md`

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
