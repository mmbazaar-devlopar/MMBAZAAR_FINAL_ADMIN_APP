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

## Immediate next task

**TASK-001 — Resume Admin feature implementation from the current source state.**

Status: `NOT_STARTED`

পরবর্তী agent-এর করণীয়:
1. `PROJECT_GUIDE.md` এবং এই progress file পড়বে।
2. বিদ্যমান feature catalog/roadmap-এ প্রথম অগ্রাধিকার পাওয়া Admin workflow-এর সংশ্লিষ্ট source file-গুলো সীমিতভাবে পড়বে।
3. শুধু ওই workflow-তে অনুপস্থিত/অসমাপ্ত code implement করবে; full repository audit বা পুরোনো কাজের পুনরাবৃত্তি করবে না।
4. কোনো test, build, lint, compile, CI, check বা verification চালাবে না।
5. এই ফাইল update করে পরবর্তী নির্দিষ্ট coding task লিখে যাবে।

প্রথম implementation task বাছাইয়ের সময় বিদ্যমান feature code যেন অকারণে replace না হয় এবং Dashboard পরিবর্তিত না হয়, তা মানতে হবে।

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
