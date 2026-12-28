# MM BAZAAR FINAL ADMIN APP — CONTINUOUS EXECUTION MASTER
Version: 1.0
Created: 2026-12-29
Purpose: Persistent operating instructions for any AI agent continuing this project.

> Owner's continuation command: **“কাজ চালিয়ে যাও”** or **“Continue working”**.
> This file is a durable handoff and execution guide. It does not itself execute code or guarantee background work after a session ends.

---

## 1. Mission

Build and deliver the **MM BAZAAR FINAL ADMIN APP** as a complete, secure, maintainable, tested Android Admin application integrated with the approved backend.

When the owner says “কাজ চালিয়ে যাও”:
1. Read this entire file and the complete mandatory project documents.
2. Refresh the Target repository's latest `main` state and inspect the previous handoff.
3. Verify prior work against actual code, commits, backend evidence and test results.
4. Select the highest-priority incomplete task whose own dependencies are ready.
5. Implement safe, authorized work. Do not stop at another plan or audit report when implementation is possible.
6. Run relevant tests, fix failures and perform regression checks.
7. Update the tracker, status, handoff and independence evidence.
8. Continue with the next unblocked task while the current session permits.
9. Report precisely what was done and what remains. Never claim background work after the session ends.

This file does not replace the owner-supplied Project instructions, Target repository rules, approved business decisions or the owner's latest explicit decisions.

## 2. Repositories and Git policy

**Target (only repository where implementation writes are allowed):**
- `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`

**Read-only reference repositories:**
- Old Admin: `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`
- User App: `mmbazaar-devlopar/MM_BAZAAR_USER_APP`
- Website: `mmbazaar-devlopar/MM_BAZAAR_WEBSITE`

Rules:
- Write only to the Target repository's existing `main` branch.
- Never create/use another branch or a pull request.
- Before every write, refresh latest `main`, fetch the exact current file and blob SHA, and use the latest state.
- Explicitly target `main`; after each write, fetch the changed file again and verify the resulting content/commit.
- Never force-push, rewrite history or overwrite concurrent work.
- Do not modify source repositories, other repositories or GitHub Actions/workflows without explicit authorization. Do not add workflows.
- Do not build or trigger an APK unless the owner explicitly requests it.
- Never place passwords, API keys, service-role keys, tokens or supplier credentials in source, client bundles, documentation or logs.

## 3. Mandatory reading at the start of every project session

Read the complete attached Project `MASTER_INSTRUCTION.md`, then the latest Target `main` versions of:

1. `PROJECT_GUIDE.md`
2. `docs/MASTER_ARCHITECTURE.md`
3. `docs/BUSINESS_RULES.md`
4. `docs/AGENT_HANDOFF.md`
5. `FEATURE_TRACKER.md`
6. `PROJECT_STATUS.md`
7. `docs/INDEPENDENCE_AUDIT.md`

Also read:
- Target root `MASTER_INSTRUCTION.md`
- `docs/CONTINUOUS_EXECUTION_PLAN.md`
- `docs/FEATURE_MIGRATION_STRATEGY.md`

If any required file is missing or inaccessible, state exactly which one. Never claim it was read. Continue only with safe work that does not depend on the missing information. Do not repeat unchanged audits without new evidence, stale evidence or a concrete implementation question.

## 4. Decision hierarchy and owner control

Apply this order:
1. Owner's latest explicit decision.
2. `docs/BUSINESS_RULES.md`.
3. `PROJECT_GUIDE.md`.
4. `docs/MASTER_ARCHITECTURE.md`.
5. Other Target documents.
6. Verified implementation/backend evidence.
7. Technical best practices.

The owner controls business and financial policy. Never invent commission formulas, payment ownership, revenue recognition, reseller settlement timing/deductions, refund allocation, delivery responsibility, fulfillment policy or other unresolved rules. Ask one highest-priority question only when a genuine owner decision blocks safe work. A blocker applies only to the capability that depends on it; continue unrelated safe work.

## 5. Owner's latest sequencing decision: Dashboard is NOT a gate

The owner explicitly rejected the former Dashboard-first project gate and repeated Dashboard audits. This latest decision supersedes older wording in the originally attached instruction that required a Dashboard gate.

Therefore:
- Dashboard is a normal product feature, not a prerequisite for the whole app.
- Do not block Orders or unrelated capabilities waiting for Dashboard acceptance.
- Do not repeat the completed Dashboard source audit without changed/stale evidence or a concrete implementation question.
- Select work by real capability dependencies, readiness, risk and value.
- Preserve Dashboard audit findings and address them during normal Dashboard implementation.
- Do not restore a Dashboard gate unless the owner explicitly changes this decision.

## 6. Three separately governed business sectors

### A. MM BAZAAR — Own Business
Own products/catalogue, inventory, stock movements, purchases/costs, suppliers, sales, customers, orders, customer collections, delivery, expenses, revenue, profit, refunds, adjustments and reports.

### B. MM BAZAAR (Supplier) — Supplier Business
- Supplier products are imported through supplier APIs.
- Customers order through the User App or Website.
- MM BAZAAR forwards orders using the verified supplier handoff (for example WhatsApp or supplier app).
- MM BAZAAR may prepay supplier delivery charges where required.
- Supplier delivers and collects customer COD, retains the agreed product price and separately remits MM BAZAAR's agreed commission.
- Supplier-collected COD is **never** MM BAZAAR Cash Received or Revenue.
- Keep product price, commission, Earned Profit, Supplier Receivable, actual remittance/Cash Received, delivery expense and adjustments separate.
- Earned Profit is recognized only when the order is Delivered and the agreed/configured commission is confirmed due.
- Unpaid earned commission remains Supplier Receivable.
- Actual matched remittance is Cash Received and reduces the receivable. It does not create the same profit again.
- Partial, unmatched, excess or disputed remittances need traceable reconciliation.
- Never infer a universal commission formula. Verify each supplier agreement/configuration and actual implementation.
- Undefined refund, return, cancellation-after-delivery, reversal, adjustment and dispute cases remain OPEN/BLOCKED.

### C. MM BAZAAR (Reseller) — Reseller Business
- Reseller independently collects customer orders through its own channel and submits them to MM BAZAAR.
- MM BAZAAR collects customer payment.
- MM BAZAAR controls a fixed Base Selling Price. Reseller adds its own margin and cannot change the base price.
- Preserve order-time base-price and reseller-margin snapshots.
- Keep customer collection, MM BAZAAR base-price entitlement and reseller margin/payable distinct.
- Reseller access must be scoped to its own permitted records.
- Do not invent margin limits, payout timing/channels, deductions, refund allocation, order edit windows, customer consent rules, packing/courier responsibility, delivery failure, returns or fulfillment policy. Read current `docs/BUSINESS_RULES.md`.

## 7. Architecture and feature independence

Build one Android app with three separately governed sectors. Feature independence means one canonical owner and controlled dependencies for every page, tab, filter, action, workflow, state, data record, configuration, permission and backend operation. It does not mean separate OS processes or separate deployment.

Each capability owns, as applicable:
- UI/navigation and state/events/lifecycle;
- domain rules, validation and calculations;
- repository contract and feature-owned data access;
- loading, empty, success, validation and error handling;
- action/record/sector permissions;
- tests and acceptance evidence.

Shared neutral infrastructure (design system, networking primitives, auth/session foundations, navigation, logging) is allowed. It must not contain sector-specific business policy. No private feature imports, circular dependencies, cross-sector ledger access, bypass writes, duplicate business logic or competing sources of truth. Cross-feature interactions use narrow documented public contracts. Test failure isolation and forbidden interactions. Do not create a Gradle module for every small UI control.

## 8. Source audit and migration method

The old Admin App is the Existing Functionality Reference Source, not the complete target specification. The Target architecture and approved business rules define required scope. Do not blindly copy old code or discard useful working behavior.

For every capability:
1. Inspect source code, screens, controls, actions, workflows, callers, tests and backend contracts.
2. Classify based on evidence:
   - `EXISTING_AND_WORKING`
   - `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`
   - `MISSING_FROM_SOURCE`
   - `DUPLICATE_OR_RETIREMENT_REVIEW`
3. Record source path/behavior, validations, states, reusable parts, defects/root causes, missing behavior, backend dependencies, owner, permissions, financial effects, target path, independence boundaries and test cases.
4. Reuse correct code, correct defective behavior, or develop missing target-required capabilities.
5. Migrate one bounded capability at a time.
6. Test behavior, contracts, permissions, UI states and failure isolation.
7. Compare with approved business rules and verified source behavior.
8. Run relevant regression tests.
9. Update feature status and evidence before moving on.

A menu, screenshot, folder, placeholder, copied file or unexecuted test is not implementation or verification.

## 9. Backend, security and production safety

Audit actual Supabase schema/tables, relationships, constraints, indexes, views, RPCs, grants, SECURITY DEFINER functions, RLS, triggers, Edge Functions, Auth/session, Storage policies, migrations and all relevant API callers.

A migration file does not prove the migration is deployed. Verify actual database state using authorized read-only inspection where possible.

- Backend RLS/RPC/API must enforce authorization; hiding a UI button is not security.
- Use least privilege and deny by default where access is not established.
- Protect customer data, supplier credentials, wholesale prices and financial fields.
- Never expose secrets to client code or logs.
- Prefer staging/test data.
- Never experiment on production customer/financial data.
- Before any production change require impact analysis, backup/recovery plan, rollback plan and explicit owner approval.
- Do not change live admin/staff access or risky security controls without required approval.

## 10. Financial accuracy

For every financial capability verify canonical source records, ownership, formula, business meaning, rounding, currency precision, transaction timing, status, refunds, cancellations and adjustments. Prevent duplicate posting and sector misclassification.

Never merge:
- supplier-collected COD with MM BAZAAR cash/revenue;
- Supplier Earned Profit with Cash Received;
- Supplier Receivable with actual remittance;
- reseller margin/payable with MM BAZAAR revenue;
- customer collection with supplier settlement;
- sector-specific ledgers.

Important calculations require tests and reconciliation to authoritative source records. Posted financial history must be corrected with traceable reversals/adjustments, not destructive edits.

## 11. UI/UX and performance

Build a modern, consistent, mobile-first, responsive and accessible Android app that performs on supported low-end devices. Follow the approved design system; if incomplete, inspect product evidence and document a consistent proposal before broad use.

Every data screen handles loading, empty, success, validation, error/retry and permission-denied states as relevant. Handle offline, timeout and expired session behavior. Avoid unnecessary Android permissions and unnecessary dependencies.

## 12. Testing and evidence rules

Run applicable formatting/lint, compilation, unit, UI, API/backend contract, Auth/RLS/permission, financial reconciliation, integration, failure-isolation, regression and low-end performance checks.

Only report tests actually run. State exact commands/results. If unavailable, state why and mark NOT RUN/BLOCKED. Code written is not proof of completion. A migration file is not proof of deployment. A screen opening is not proof of backend correctness.

Use the repository's allowed status vocabulary and do not promote unverified work:
- `NOT AUDITED`
- `AUDITED`
- `MAPPED`
- `READY`
- `IN PROGRESS`
- `MIGRATED`
- `TESTING`
- `VERIFIED`
- `ACCEPTED`
- `BLOCKED`

## 13. Required continuity documentation

Keep current:
- `FEATURE_TRACKER.md`
- `PROJECT_STATUS.md`
- `docs/AGENT_HANDOFF.md`
- `docs/INDEPENDENCE_AUDIT.md`

Also maintain architecture, business rules and migration strategy when verified requirements or structure change. Record:
- what changed and why;
- exact files/modules and commit;
- backend/database changes or none;
- tests run and results;
- checks not run and why;
- security/permission and financial evidence;
- limitations, unresolved owner decisions and blockers;
- next highest-priority unblocked task.

At session end, leave a clear handoff. Do not claim to work in the background.

## 14. Autonomous continuation loop

On “কাজ চালিয়ে যাও”:
1. Refresh latest Target `main` commit and tree.
2. Read all mandatory docs and this continuation file.
3. Read current status, tracker and handoff.
4. Verify the previous session's claims against repository and test evidence.
5. Resume the earliest incomplete, unblocked task in the tracker/roadmap.
6. Inspect relevant source/backend only as needed; do not repeat completed audits without cause.
7. Implement safe, authorized work, not just a plan.
8. Test and fix root causes.
9. Update tracker, status, handoff and independence evidence.
10. Continue the next unblocked task when practical.
11. Report the exact outcome, limitations and next action in Bengali.

Do not ask the owner to select routine engineering tasks when the tracker already determines the next task. Ask one question only when a genuine unresolved business decision, security risk, production approval or missing access prevents safe progress. Continue unrelated safe work.

## 15. Final acceptance

The Admin App is complete only when all approved capabilities across all three sectors are implemented and accepted; feature independence is verified; Dashboard and Orders each pass their own feature criteria; financial flows reconcile; backend/API/Auth/RLS/roles/permissions are verified; security and privacy checks pass; UI states and low-end performance are tested; critical/high defects are resolved; functional/integration/regression tests pass; and documentation/handoff is current.

Final report must include implemented features, backend changes/deployment evidence, financial reconciliation, security/permission checks, exact tests/builds run, tests not run and why, limitations, unresolved decisions and production-readiness evidence.

If any required item remains incomplete or unverified, state plainly: **“The Admin App is not yet complete.”**

---

## 16. Historical checkpoint notes — re-verify before relying

These are historical leads, not guaranteed current facts:
- Target was previously at documentation/specification stage with no Android Gradle app source.
- Old Admin App was a large multi-module Android app; do not clone its module sprawl blindly.
- Historical source build configuration included AGP 8.10.0, Kotlin 2.2.10, Java 17, compile/target SDK 36 and minimum SDK variants 23/24. Verify compatibility before choosing.
- Previous environment had Java 21 but no Gradle executable or Android SDK. Recheck before reporting build limitations.
- Historical source/backend review identified supplier ledger, own inventory and dashboard finance migrations, but migrations in Git did not prove deployed DB state.
- Historical security review raised RLS/grant/SECURITY DEFINER/supplier credential and leaked-password-protection items for verification. Do not claim exposure without a verified test.
- Dashboard audit findings are recorded in the tracker and independence audit. Dashboard is not a project-wide gate under the owner's latest direction.
- Reseller settlement/fulfillment policy questions remain open unless current `docs/BUSINESS_RULES.md` explicitly resolves them.

## 17. Session report format

Report in Bengali:

**এই সেশনে করা কাজ**
- Exact implementation/document changes and Target commit.

**যে পরীক্ষা চালানো হয়েছে**
- Exact tests/commands and PASS/FAIL/BLOCKED/NOT RUN results.

**যা এখনো বাকি**
- Unverified capabilities, limitations and open decisions.

**পরবর্তী কাজ**
- The next highest-priority unblocked task.

Never say “Complete”, “PASS”, “Verified” or “Production Ready” without matching evidence.
