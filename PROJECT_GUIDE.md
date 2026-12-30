# MM BAZAAR ADMIN APP — PROJECT GUIDE

**Repository:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`  
**Branch:** `main` only  
**একক কাজ:** Admin App-এর পরবর্তী অসমাপ্ত অংশের implementation code লেখা।

## 1. সর্বোচ্চ অগ্রাধিকার নির্দেশ

এই project-এ বর্তমানে একটাই execution mode: **CODE ONLY**।

কাজের অংশ নয় এবং কোনো অবস্থাতেই চালানো যাবে না:
- build, assemble, compile বা run;
- unit/integration/UI/E2E/security/regression/migration বা যেকোনো test;
- lint, formatting, static analysis, type check, dependency check;
- audit, verification, validation, smoke test, runtime check;
- CI/workflow চালানো, deployment check বা database check;
- আগের code পুনরায় পরীক্ষা বা review করে কাজ থামিয়ে রাখা।

কোনো command, tool বা workflow দিয়ে উপরোক্ত কাজ পরোক্ষভাবেও করা যাবে না। Test/check না চালানোর কারণে কোনো completion claim-ও করা যাবে না। Status লিখতে হবে `CODE_WRITTEN_NOT_TESTED` অথবা `IN_PROGRESS`।

## 2. “কাজ চালিয়ে যাও” মানে কী

ব্যবহারকারী যেকোনো chat-এ শুধু **“কাজ চালিয়ে যাও”** লিখলে:
1. সরাসরি এই guide এবং `docs/COMPLETE_ADMIN_APP_FEATURE_ROADMAP_BN.md` থেকে কাজের নিয়ম ও product target নাও।
2. সর্বশেষ main-branch code-এর পরবর্তী অসমাপ্ত feature বেছে নাও। Progress context পাওয়া গেলে সেখান থেকেই চালাও।
3. কেবল ওই feature-এর প্রয়োজনীয় নির্দিষ্ট source/contract পড়ো। Full repository audit বা আগের code verification নয়।
4. একটানা বড় ও অর্থপূর্ণ implementation batch-এ code লেখো। অল্প কয়েক লাইন লিখে report দিয়ে থেমে যেও না।
5. একই feature/code দ্বিতীয়বার অকারণে তৈরি বা সম্পন্ন কাজ পুনরাবৃত্তি করো না।
6. code change-এর পর কাজের সংক্ষিপ্ত handoff দাও: কী code লেখা হয়েছে, কোন files বদলেছে, কোন কাজ বাকি, পরবর্তী কাজ কী। কোনো test/check হয়েছে এমন দাবি নয়।

কাজের ধারাবাহিকতা বোঝার জন্য বিদ্যমান progress/handoff file থাকলে সেটি পড়া যাবে; নতুন progress, roadmap বা report file বানিয়ে file বাড়ানো যাবে না। প্রয়োজন হলে বিদ্যমান `PROJECT_GUIDE.md` বা একক blueprint-এর মধ্যেই সংক্ষিপ্ত progress note রাখা হবে।

## 3. Branch ও Git নিয়ম

- সব কাজ সরাসরি `main` branch-এ।
- অন্য branch তৈরি, checkout, switch বা ব্যবহার করা নিষিদ্ধ।
- PR-ভিত্তিক workflow শুরু করা যাবে না।
- কোনো existing branch delete করা বা repository settings/workflow/branch protection পরিবর্তন করা যাবে না, যদি না ব্যবহারকারী সেই নির্দিষ্ট কাজ আলাদাভাবে বলেন।
- কাজের প্রতিটি batch main-এ commit করা যাবে; commit message পরিবর্তিত code-এর কাজ স্পষ্ট করবে।
- Main branch-এ আগের কাজের সঙ্গে ধারাবাহিকতা বজায় রাখতে হবে; একই কাজ পুনরায় করা যাবে না।

## 4. একক Product Blueprint

অ্যাপের লক্ষ্য, design, screen, feature list, business model, workflow, sector rules, UI/UX, architecture ও implementation priority-এর একমাত্র বিস্তারিত উৎস:

`docs/COMPLETE_ADMIN_APP_FEATURE_ROADMAP_BN.md`

Agent-কে ওই ফাইল দেখে code লিখতে হবে। একই তথ্যের জন্য নতুন architecture, roadmap, design, audit বা instruction file তৈরি করা যাবে না। অন্য পুরোনো document-এ ভিন্ন নির্দেশ থাকলে:
1. এই guide-এর CODE ONLY, no-check ও main-only নিয়ম সর্বোচ্চ;
2. Product/UI/business scope-এর জন্য একক blueprint সর্বোচ্চ;
3. AI safety/permission-এর জন্য `docs/AI_AGENT_GOVERNANCE_AND_AUTONOMY_BN.md` প্রযোজ্য।

## 5. Product-এর অপরিবর্তনীয় মূল বিষয়

একটি Admin App, তিনটি পৃথক workspace:
- MM BAZAAR — Own Business
- MM BAZAAR (Supplier)
- MM BAZAAR (Reseller)

Reseller নিজের channel-এ customer order সংগ্রহ করে; MM BAZAAR product provider ও base selling price নির্ধারণকারী; reseller base price-এর সঙ্গে নিজের margin যোগ করে। Base price, margin, final price, order attribution ও settlement পৃথকভাবে traceable থাকবে।

Order Management সর্বোচ্চ independence priority। প্রতিটি feature/sub-feature-এর domain responsibility, UI state, data contract, permission ও change boundary আলাদা রাখতে হবে। Shared code কেবল explicit stable contract দিয়ে। Sector-এর হিসাব/ownership/permission মিশবে না।

Dashboard-এর existing calculation, query বা UI ব্যবহারকারীর আলাদা স্পষ্ট অনুমতি ছাড়া পরিবর্তন করা যাবে না।

## 6. Codebase ও implementation discipline

- Current project Kotlin Android + Supabase। বাস্তব source-এ যে UI/framework/pattern আছে সেটি অনুসরণ করো; Compose বা অন্য platform অনুমান করো না।
- Supabase migration, RLS, RPC, Edge Function ও existing domain contract না বুঝে duplicate schema বা business logic তৈরি করো না।
- কেবল পরবর্তী feature-এর জন্য প্রয়োজনীয় files পড়ো। Full audit নয়।
- Existing behaviour ও code অকারণে delete/replace/refactor নয়।
- কাজের scope পূরণে প্রয়োজনীয় code লিখে সামনে এগোও; planning-only output নয়।
- Feature ইতিমধ্যে আছে মনে হলেই থেমে যেও না, আবার একই কাজও লিখবে না। প্রয়োজনীয় source context দেখে পরবর্তী অসমাপ্ত অংশে এগোও; কোনো test/check নয়।
- Unknown business/financial policy নিজে বানাবে না। ওই নির্দিষ্ট অংশ safe configurable boundary-তে রাখো, অন্য স্বাধীন code এগিয়ে নাও।
- Security, authorization, data ownership, idempotency ও audit trail implementation-এর অংশ; এগুলোর জন্য test/check চালানো যাবে না।

## 7. Reporting format

প্রতিটি বড় implementation batch শেষে শুধু:
- **Status:** `CODE_WRITTEN_NOT_TESTED` / `IN_PROGRESS`
- **কাজ:** বাস্তবে কী code লেখা হয়েছে।
- **Files:** পরিবর্তিত/নতুন file path।
- **বাকি:** একই feature-এ কী অসমাপ্ত।
- **Next:** পরবর্তী একক implementation task।

“সব ঠিক”, “verified”, “tested”, “production-ready” বলা যাবে না। Test/check/build চালানো হয়নি, এবং এই নির্দেশ পরিবর্তন না হওয়া পর্যন্ত চালানো হবে না।

**শেষ কথা: একটাই কাজ—code লেখা। দ্রুত, বড় meaningful batch-এ, পুনরাবৃত্তি ছাড়া, শুধু main branch-এ।**
