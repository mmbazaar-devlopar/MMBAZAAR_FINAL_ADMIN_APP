# MM BAZAAR ADMIN APP — WORK PROGRESS & HANDOFF

**Execution mode:** CODING ONLY — NO TESTS / NO CHECKS  
**Branch:** `main` only  
**Last handoff update:** 2026-12-30

## Current project objective
সম্পূর্ণ MM BAZAAR Admin App-এর প্রয়োজনীয় implementation code শেষ করা। তিনটি sector একই Admin App-এর মধ্যে থাকবে: Own Business, Supplier, Reseller।

## Current checkpoint

- Repository-তে Kotlin Android Admin App, Supabase backend assets এবং তিনটি business-sector-এর existing implementation রয়েছে।
- Repository audit ও roadmap documentation আগেই করা হয়েছে; সেগুলো আবার শুরু করার প্রয়োজন নেই।
- সাম্প্রতিক commits-এ repository baseline documentation এবং agent coding-only execution rules যোগ/আপডেট করা হয়েছে। এগুলো documentation কাজ, Admin feature implementation completion নয়।
- এই handoff তৈরির সময় কোনো নতুন Admin feature code লেখা হয়নি। তাই কোনো feature-কে এই checkpoint-এ সম্পূর্ণ বলা হচ্ছে না।
- আগের implementation অকারণে পুনরায় লেখা যাবে না। পরবর্তী agent source-এর নির্দিষ্ট অংশ দেখে অসমাপ্ত কাজের পরের code লিখবে।

## Authoritative roadmap and feature gap method

নতুন `docs/IMPLEMENTATION_EXECUTION_ROADMAP_BN.md` হলো কাজের ক্রম ও feature gap নির্ধারণের মূল execution map। এটি `MASTER_FEATURE_CATALOG_BN.md`-এর feature IDs, `IMPLEMENTATION_BACKLOG_AND_ACCEPTANCE_BN.md`-এর Epic IDs এবং নতুন UI/UX specification files-কে একত্র করেছে। নতুন UI এই তিনটি UI/UX specification দেখে লিখতে হবে; শুধু পুরোনো screen দেখে নতুন design অনুমান করা যাবে না।

অসমাপ্ত কাজ নির্ধারণ হবে সংশ্লিষ্ট Catalog ID-র required behaviour-কে বর্তমান source file-এর সঙ্গে মিলিয়ে। যে behaviour-এর code নেই বা আংশিক আছে, শুধু সেটুকু implement করতে হবে। Test/check চালানো হবে না। Progress-এ প্রতিটি task-এর Catalog ID, Epic, source file, missing behaviour এবং changed file লিখতে হবে।

## Immediate next task

**TASK-001 — Phase A: Shared Admin Foundation and New UI System (E01/E02).**

Status: `IN_PROGRESS / source mapping pending`

প্রথমে `IMPLEMENTATION_EXECUTION_ROADMAP_BN.md`-এর Phase A এবং UI spec-এর relevant sections ধরে বর্তমান app shell, navigation, sector switcher, design tokens ও reusable component implementation-এর প্রয়োজনীয় source files সীমিতভাবে পড়বে। Source-to-Scope Map করে missing code লিখবে। Existing auth/session/security/navigation অকারণে replace করবে না। Existing Dashboard UI/calculations পরিবর্তন করবে না।

পরবর্তী agent-এর করণীয়:
1. `PROJECT_GUIDE.md`, `IMPLEMENTATION_EXECUTION_ROADMAP_BN.md` এবং এই progress file পড়বে।
2. Phase A-র relevant UI spec sections এবং সংশ্লিষ্ট source files পড়বে।
3. Missing shared foundation/UI code implement করবে।
4. কোনো test, build, lint, compile, CI, check, audit বা verification চালাবে না।
5. এই ফাইল update করে Catalog/Epic mapping, files changed, remaining behaviours এবং পরবর্তী task লিখবে।

## Feature progress register

| Area | Known repository presence | Current completion status |
|---|---|---|
| Own Business | Customers, dashboard, finance, inventory, orders, products, purchases | `IN_PROGRESS` — full completion not established |
| Supplier | Catalog, finance, orders, supplier management | `IN_PROGRESS` — full completion not established |
| Reseller | Catalogue, dashboard, eligibility, orders, policy, profiles | `IN_PROGRESS` — full completion not established |
| Shared app/core | Auth/session, design tokens, security/access policy, integrations | `IN_PROGRESS` — full completion not established |
| Order independence | Separate sector-specific order code paths exist | `IN_PROGRESS` — implementation gaps remain to be addressed in coding sequence |
| Responsive Web Admin | Not found in the previous repository tree audit | `NOT_STARTED/UNKNOWN` — do not assume existing implementation |

এই status-গুলো progress planning-এর জন্য; test বা verification status নয়।

## Session update template

প্রতিটি পরবর্তী coding session শেষে এই অংশ update করতে হবে:

- **Completed task:** TASK-___
- **Status:** `CODE_WRITTEN_NOT_TESTED` / `IN_PROGRESS` / `BLOCKED_BY_BUSINESS_RULE`
- **Files changed:** তালিকা
- **Code written:** সংক্ষিপ্ত বিবরণ
- **Remaining in this feature:** অসমাপ্ত অংশ
- **Next task:** একটি নির্দিষ্ট coding task
- **Tests/checks:** Not run, per explicit user instruction.

## Non-negotiable reminder

কাজের trigger: ব্যবহারকারী লিখবেন **`কাজ চালিয়ে যাও`**। তখন এখানকার পরবর্তী task থেকে code লেখা শুরু করতে হবে। কোনো test/check/audit/build/CI নয়। শুধু implementation code, progress update, এবং `main` branch।
