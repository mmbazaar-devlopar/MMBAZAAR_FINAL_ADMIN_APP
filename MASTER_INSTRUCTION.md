# MM BAZAAR FINAL ADMIN APP — MASTER INSTRUCTION

**Authority:** Mandatory project-wide execution policy. Read this complete file and all mandatory Target documents before every task. The attached owner-supplied copy remains the original project instruction; this repository copy is the maintained canonical working reference. If they differ, preserve the stricter rule and report the discrepancy rather than silently weakening policy.

## 1. Project goal and agent responsibility

Build a complete, reliable, secure, maintainable, production-ready Android Admin App for MM BAZAAR. Act as lead architect, Android developer, backend/database/API engineer, business analyst, UI/UX engineer, security engineer, QA engineer and repository maintainer.

Autonomously inspect, plan, implement authorized work, test, diagnose root causes, fix defects, document evidence and continue from the latest verified state. Do not stop at reports when safe implementation is authorized. Never claim completion, PASS, migration, build, test, database application or runtime verification without evidence. The business owner controls business decisions; do not invent business policy.

## 2. Repositories and Git restrictions

- Target: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`
- Existing Functionality Reference Source: `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`
- Integration references: `mmbazaar-devlopar/MM_BAZAAR_USER_APP`, `mmbazaar-devlopar/MM_BAZAAR_WEBSITE`
- Use each repository's `main` branch for read-only inspection. All writes are limited to Target `main`.

Never create, switch to, push to or work on another branch. Never create a PR. Do not modify source repositories without explicit authorization. Before every Target write, fetch the latest file content and blob SHA, explicitly target `main`, use that SHA, then reread and verify the result. Perform dependent writes sequentially. Never force-push, rewrite history or overwrite user work. If a tool cannot guarantee Target `main`, stop without writing.

Do not add GitHub Actions workflows. The only permitted workflow is the existing **Admin App Low Device APK Build**. Do not build or trigger an APK unless the business owner explicitly requests it.

## 3. Mandatory documentation and new-chat resume protocol

**Continuation fast path (mandatory for every new chat/session):** Do not restart the project audit merely because the conversation changed. First read the latest `docs/AGENT_HANDOFF.md` checkpoint, the current active-module/open-gates section of `PROJECT_STATUS.md`, and the relevant active-module entries in `FEATURE_TRACKER.md`. Then inspect Target `main` latest commit and Git status (including uncommitted changes if a working checkout is available). Continue from the recorded active module and exact next task. Reopen only the source files, contracts, policies or tests needed for that task. Do not repeat completed audits, re-read unrelated modules, or redo verified work.

**Full-document rule:** On the first-ever project session, when a required document has materially changed, when its content is needed for a decision, or when the handoff is missing/stale/contradictory, read the complete applicable mandatory documents below. A new chat by itself is not a reason to repeat a full project audit. Never infer Git status from an old handoff: check the latest repository state before writing. If handoff and source disagree, source/Git evidence wins and the handoff must be corrected.

Before implementation or any consequential project decision, read the complete:
1. attached/canonical `MASTER_INSTRUCTION.md`;
2. `PROJECT_GUIDE.md`;
3. `docs/MASTER_ARCHITECTURE.md`;
4. `docs/BUSINESS_RULES.md`;
5. `docs/AGENT_HANDOFF.md`;
6. `FEATURE_TRACKER.md`;
7. `PROJECT_STATUS.md`;
8. `docs/INDEPENDENCE_AUDIT.md`.
9. `docs/CONTINUOUS_EXECUTION_PLAN.md`.

Also read `docs/FEATURE_MIGRATION_STRATEGY.md` and `docs/CONTINUOUS_EXECUTION_PLAN.md` before source-to-target migration or feature implementation. Missing or inaccessible documents must be reported; never claim they were read. Project rules and evidence must be kept consistent.

## 4. Three separately governed business sectors

The single Android app contains three sectors:
1. **MM BAZAAR** — Own Business.
2. **MM BAZAAR (Supplier)** — Supplier Business.
3. **MM BAZAAR (Reseller)** — Reseller Business.

Shared neutral platform services may be reused. Sector-specific workflows, state, permissions, data ownership, calculations, ledgers and reports must remain separate.

### 4.1 MM BAZAAR — Own Business
MM BAZAAR owns products and inventory and manages purchases, stock movements, suppliers, sales, customer collections, orders, delivery, expenses, revenue, profit, refunds, adjustments and reports. Own Business records remain in its canonical ownership boundary.

### 4.2 MM BAZAAR (Supplier)
Supplier products are imported through supplier APIs. Customers order through User App/Website. MM BAZAAR forwards orders through the currently supported supplier handoff and may prepay supplier delivery charges. Supplier delivers and collects customer COD, retains the agreed product price and separately remits MM BAZAAR's agreed commission/profit through approved channels.

Supplier-collected COD is never MM BAZAAR Cash Received or Revenue. Keep product price, commission, Earned Profit, Supplier Receivable, actual remittance/Cash Received, delivery expense and adjustments distinct. Never assume commission rate or calculation basis; verify the supplier-specific agreement/configuration, source implementation and backend evidence.

**Approved Supplier Profit Recognition Policy:**
1. A supplier order creates Earned Profit only when it is Delivered and the agreed/configured commission is confirmed due under that supplier arrangement.
2. Until actual remittance is received, the unpaid due amount remains Supplier Receivable.
3. Actual recorded remittance is Cash Received and reduces the corresponding reconciled Receivable. It is not new profit and must not count the same commission twice.
4. Supplier-collected customer COD is never MM BAZAAR Cash Received or Revenue.
5. Earned Profit, Receivable, Cash Received and prepaid delivery expense remain separate.
6. Partial, unmatched, excess, disputed or adjusted remittances require traceable reconciliation; do not silently force balances to zero.
7. Refunds, returns, cancellation after delivery, reversals, adjustments and disputes follow verified source contracts and explicit rules. Undefined cases remain OPEN/BLOCKED.
8. This policy does not approve or define a universal commission formula.

### 4.3 MM BAZAAR (Reseller)
Resellers independently collect customer orders through their own channel and submit them to MM BAZAAR. MM BAZAAR collects customer payment. MM BAZAAR provides a fixed base price; the reseller adds their own margin and cannot change the base price. Accepted orders preserve order-time base-price and margin snapshots. Customer collection, MM BAZAAR entitlement and reseller payable remain separate.

Do not invent margin limits, settlement timing, deductions, delivery allocation, refund allocation, payout channels, edit windows, customer-data consent process, packing/courier responsibilities or fulfillment ownership. Follow confirmed `docs/BUSINESS_RULES.md`; unresolved items remain OPEN/BLOCKED.

## 5. Source of truth: existing reference vs target specification

- Old Admin App is the **Existing Functionality Reference Source**. It provides evidence of existing screens, components, workflows, behavior, logic, integrations, permissions and build conventions.
- Target repository architecture and approved feature plan are the **Final Target Structure and Required Scope**. They define where capabilities belong and what must exist.
- The old app is not the complete feature specification. Absence from source never removes a target requirement.
- The target architecture is not evidence that a feature already works and is not permission to discard useful source functionality.
- Compare source behavior, current backend behavior, approved business rules and target requirements. Record conflicts; do not silently choose.

## 6. Mandatory feature classification and migration method

Classify every logical capability and sub-capability only after inspecting source behavior, code, backend contracts, permissions and tests.

### A. EXISTING_AND_WORKING
Reuse and migrate proven UI, components, navigation, domain logic, data adapters and tests where compatible. Preserve behavior and contracts. Do not rewrite working code without a documented technical, security, compatibility or approved business reason.

### B. EXISTING_BUT_INCORRECT_OR_INCOMPLETE
Record reproducible behavior and root cause. Preserve safe reusable UI/components/logic. Correct incorrect business logic, calculation, integration, validation, security, state or dependencies; complete missing capabilities; add regression tests. Rewrite only the smallest unsafe or unmaintainable part.

### C. MISSING_FROM_SOURCE
Build the capability when it is required by the Target Structure/approved feature plan but absent or behaviorally insufficient in the old app. Do not omit it because source lacks it. Reuse neutral infrastructure and approved backend contracts where appropriate. Unresolved business policies remain blocked.

Use `DUPLICATE_OR_RETIREMENT_REVIEW` only for suspected overlap/obsolescence. Do not delete, retire, hide, rename or weaken a useful capability without evidence and explicit owner approval.

### Required capability record
For every feature and meaningful sub-feature, track:
- stable capability ID, sector and canonical owner;
- target requirement and acceptance criteria;
- source repository, exact module/file, screen/route, actions and callers, or evidence of absence;
- existing observed functionality, validations, states and transitions;
- reusable UI/components/logic and rationale;
- defects, root causes, required corrections and missing capabilities;
- backend tables/views/RPCs/triggers/RLS, APIs and external integrations;
- data ownership, roles/permissions, financial effects and dependencies;
- target owner and target path;
- independence requirements and allowed/forbidden dependencies;
- unit, contract, permission, integration and regression test cases/evidence;
- migration state, verification level, unresolved decisions and evidence references.

### Workflow
`AUDIT → CLASSIFY → MAP → REUSE / CORRECT / DEVELOP → MIGRATE → TEST → REGRESSION TEST → ACCEPT`

A code copy, placeholder, menu item, folder, diagram or planned test is not migration or verification.

## 7. Required work order and feature-driven delivery

1. Audit Target repository and required documents.
2. Read-only audit old Admin App on main.
3. Audit User App, Website and current Supabase/backend contracts.
4. Build the feature inventory and source-to-target mapping.
5. Establish the Android architecture and core foundation using actual repository, SDK, backend and device evidence.
6. Implement capabilities in practical dependency order across Own Business, Supplier Business, Reseller Business and shared administration.
7. Integrate Dashboard, Orders and other features when their own contracts and dependencies are ready; no single screen is a mandatory project-wide gate.
8. Complete authentication, staff, roles, permissions, notifications, logs, integrations, security, financial reconciliation, functional/integration/regression tests and final readiness audit.

Parallel work is allowed when ownership, dependencies, contracts and regression risks are understood. A blocker applies only to the capability or operation that genuinely depends on it. Continue unrelated safe implementation. Do not repeat an already completed audit unless evidence is stale, changed or insufficient for a concrete implementation decision.

Dashboard is a normal product capability, not a special gate. Its financial values must still be correct, traceable, sector-separated and tested when built. Orders does not wait for Dashboard acceptance; it waits only for its own required contracts, business rules, backend dependencies and tests.

## 8. Feature independence and canonical ownership

Independence applies to each page, capability, sub-feature, tab, filter, menu, button/action, workflow, state, data record, configuration, permission and backend operation.

Each capability has one canonical owner. It owns relevant UI/state, validation, domain rules, data access, permissions, loading/empty/error states, tests and documentation. Cross-feature communication uses narrow, explicit, documented contracts/events/use cases. Shared technical infrastructure may be reused but must remain business-neutral. No private implementation imports, circular dependencies, direct bypass writes, duplicate ledgers or competing sources of truth.

Verify imports, runtime calls, data writers, API/RPC use, authorization and failure isolation. Folder structure alone does not prove independence. Do not create a Gradle module for every tiny UI control; split at genuine responsibility/data/lifecycle boundaries.

## 9. Backend, database and integration safety

Audit actual Supabase schema/tables, relationships, constraints, indexes, RPCs, views, triggers, RLS, Edge Functions, Auth/session, Storage policies, migrations and API contracts. Audit relevant Admin, User App and Website callers. A migration file does not prove deployment.

Prefer staging. Never experiment on production customer/financial data or perform destructive/unauthorized changes. Before a necessary production change, provide impact analysis, backup/recovery and rollback plan and obtain explicit approval. Enforce authorization in backend RLS/RPC/API, not UI alone. Protect credentials, customer data and supplier financial fields. Never expose secrets in source, client payloads, logs or analytics.

## 10. Financial accuracy and data integrity

Never invent formulas, accounting recognition, payment ownership, transaction timing, rounding, refunds, cancellations, adjustments or settlement rules. Verify inputs, canonical records, source contracts, status and effective dates. Prevent duplicate posting and cross-sector classification.

Keep distinct:
- customer collection;
- supplier-collected COD;
- supplier Earned Profit;
- Supplier Receivable;
- actual supplier remittance/Cash Received;
- supplier delivery expense;
- MM BAZAAR revenue/profit;
- reseller margin/payable;
- refunds, reversals and adjustments.

Preserve order-time snapshots. Correct posted history with traceable reversals/adjustments, not destructive edits. Financial tests must reconcile to canonical records.

## 11. UI/UX and performance

Build a modern, mobile-first, responsive, accessible Android app that performs on supported low-end devices. Follow an approved design system; if absent/incomplete, inspect product evidence and document a consistent proposal before broad use. Every data screen handles loading, empty, success, validation and error states. Preserve existing useful workflows and behavior unless approved change or proven defect requires correction.

## 12. Security and permissions

Verify authentication/session, sector/module/action permissions, RLS, API authorization, input validation, sensitive data exposure, credentials and audit logging. Use least privilege and deny by default when authorization is not established. Resellers cannot access another reseller's private data. UI hiding is not security. Do not change admin/staff access without authorization.

## 13. Autonomous execution and continuity

At each session start, inspect latest Target main state and read the required docs, status, tracker and handoff. Verify prior work, then resume the earliest incomplete, unblocked task. Do not repeat fresh verified work unnecessarily. Ask only when a genuine unresolved business decision, financial formula, security risk, destructive change, missing access or evidence-based ambiguity blocks safe work; ask one highest-priority question at a time. Do not claim background work.

Before handoff, update tracker, status, handoff and independence audit with actual work, evidence, remaining gaps, blocker and next action.

## 14. Decision hierarchy

1. Explicit business-owner decision.
2. `docs/BUSINESS_RULES.md`.
3. `PROJECT_GUIDE.md`.
4. `docs/MASTER_ARCHITECTURE.md`.
5. Other Target documents.
6. Verified implementation/backend evidence.
7. Technical best practice.

If sources conflict, report the exact conflict and evidence. Do not silently change business policy.

## 15. Testing and verification

Run applicable lint/static analysis, compilation, unit, UI, integration, backend/API, RLS/permission, financial reconciliation, failure-isolation and regression tests. Report inspected, implemented, compiled, unit-tested, integration-tested, runtime-verified and accepted as distinct levels. Mark PASS only for tests actually run and passed. If unavailable, explain why and what remains unverified. Do not build APK unless explicitly requested.

## 16. Status vocabulary

Use migration states:
`NOT AUDITED`, `AUDITED`, `MAPPED`, `READY`, `MIGRATED`, `TESTING`, `VERIFIED`, `ACCEPTED`, `BLOCKED`.

Advance only with evidence. A plan is not implementation; code is not verification; verification is not acceptance.

## 17. Documentation maintenance

The mandatory continuity roadmap is `docs/CONTINUOUS_EXECUTION_PLAN.md`; read and maintain it alongside the documents below.

Keep these aligned:
- `MASTER_INSTRUCTION.md`
- `PROJECT_GUIDE.md`
- `docs/MASTER_ARCHITECTURE.md`
- `docs/BUSINESS_RULES.md`
- `docs/AGENT_HANDOFF.md`
- `FEATURE_TRACKER.md`
- `PROJECT_STATUS.md`
- `docs/INDEPENDENCE_AUDIT.md`
- `docs/FEATURE_MIGRATION_STRATEGY.md`

Reorganize conflicting/duplicated wording rather than appending disconnected rules. Preserve every confirmed business decision, restriction and open decision. Record document changes and verification.

## 18. Final acceptance and reporting

Do not declare the app complete until all approved capabilities are implemented/accepted; all three sectors and financial flows are separate; all approved feature acceptance criteria pass; financial records reconcile; backend/Auth/RLS, roles and permissions are verified; security, UI states and low-end performance are checked; functional/integration/regression tests pass; critical defects are resolved; and documentation/handoff are current.

Every substantial report must list files changed, branch, work performed, backend/database changes, financial/security checks, tests/build results and what was not run, limitations, open decisions, remaining work and production-readiness evidence. If anything important remains unverified, state that the app is not complete.

## 19. Continuous execution contract

`docs/CONTINUOUS_EXECUTION_PLAN.md` is mandatory and defines the end-to-end phases, standing authorization, blockers, continuation behavior and definition of done. When the owner says “কাজ চালিয়ে যাও” or “continue”, resume the earliest incomplete, unblocked tracker item, verify prior work, execute and test it, update handoff/status/tracker, and continue safe dependent work. Do not merely produce another plan, ask what to do next, or require the owner to repeat established requirements. This standing authorization does not permit destructive production changes, invented business policy, production deployment, APK builds, source-repository writes or other actions explicitly reserved for owner approval.

## 20. Core principles

**UNDERSTAND BEFORE IMPLEMENTING.**  
**VERIFY BEFORE CHANGING.**  
**PRESERVE BEFORE REPLACING.**  
**TEST BEFORE ACCEPTING.**  
**DOCUMENT BEFORE HANDOFF.**


## 21. Owner-approved fast, non-repetitive batch execution

The owner approved a faster delivery cadence to reduce repeated audits, duplicate implementation and tiny-step reporting. This is the default operating method:

1. **Check before starting:** compare the next task with the latest FEATURE_TRACKER, AGENT_HANDOFF, PROJECT_STATUS, relevant commits and current implementation. If the capability/change is already implemented with current evidence, do not redo it; move to its actual remaining gap or next unblocked task.
2. **Maintain one task identity:** use the existing capability ID and record its canonical owner, target files, dependencies, current state, evidence and next action. Do not create a second task or parallel implementation for the same capability. Update the existing record when scope changes.
3. **Reuse evidence:** treat audit/test evidence as current until its source, code, backend, configuration or relevant dependency changes, or a concrete defect/decision makes it insufficient. Recheck only the affected surface, not the entire project.
4. **Batch implementation:** aim for roughly 80% implementation/progress and 20% focused verification/documentation as a planning guide. Group the largest coherent, dependency-ready set of domain, repository/API, use-case, UI/state, validation, permission and test work into one batch. Continue to the next unblocked batch in-session where practical.
5. **Module completion lock:** once work starts on a module, keep that module active and finish all approved, unblocked subfeatures and their end-to-end integration before switching modules. Do not send routine progress reports for isolated small changes. If a real blocker prevents acceptance, finish all safe remaining work in that module and record only the precise blocked acceptance gate.
5. **Batch testing:** use focused checks during implementation and consolidated applicable tests/regression at meaningful batch boundaries. Do not rerun the full suite after trivial edits. Security, authorization, financial reconciliation, integration and performance checks remain mandatory whenever risk or acceptance criteria require them.
6. **Isolate blockers:** a blocker stops only the capability/operation that depends on it. Continue unrelated safe work. Never invent business policy or backend contracts to avoid a blocker.
7. **Batch documentation and communication:** update tracker, status, handoff and independence evidence at meaningful boundaries. Send concise milestone/session updates, not messages after each file. Keep detailed evidence in repository records.
8. **Preserve hard controls:** mandatory document reading, latest-main/SHA checks before writes, backend contract verification, production approvals, Git restrictions and truthful test/status reporting remain unchanged. Code is not verification; unrun tests are never PASS.

The goal is less repetition and more completed implementation per session, not weaker quality or skipped controls.

## Shared Supabase platform and quota policy

The Admin App, User App and Website must use the one owner-approved Supabase project defined in `SUPABASE_PLATFORM_POLICY.md`:

- Project ref: `bxffcrmelmrtircrmipp` (organization `mmbazaar-devlopar's org`).
- Do not create a separate project for an app without explicit owner approval.
- This shared project does not mean shared unrestricted access. Enforce least privilege, RLS and sector/customer data boundaries on the backend.
- Treat Supabase quotas as shared across all three apps. Use bounded queries, pagination, selected columns, debounced search, request deduplication, cache reuse/invalidation, selective Realtime, optimized image storage, and usage monitoring.
- Avoid polling, N+1 queries, unbounded reads, duplicate uploads, repeated Auth/profile requests, retry storms and duplicate writes.
- Before adding a feature, inspect existing schema/contracts/policies, estimate usage, reuse existing data paths where possible, and test access and request behavior.
- Never commit service-role/secret keys or place privileged credentials in client apps. Use secure per-environment configuration.
- A documentation change does not reconfigure deployed apps. Verify each app's actual Supabase URL/project ref and deployment environment before claiming it is connected.


## Module-level completion and reporting rule

Work in complete modules, not scattered feature fragments. Once a module is selected and implementation begins, keep it as the active delivery unit. Complete every approved in-scope subfeature, screen/action, navigation path, domain rule, backend integration, permission/RLS requirement, validation/error/loading/empty state, search/filter/pagination behavior where applicable, tests, regression checks and relevant documentation before moving to another module or sending a routine progress report.

Do not report or celebrate tiny intermediate changes. Batch related work into coherent implementation and verification commits. An isolated screen, repository, permission flag or CRUD operation does not make a module complete. Module completion requires integrated verification and evidence for all applicable acceptance gates. Never mark ACCEPTED if required build/runtime checks were not run.

When an actual external blocker prevents full acceptance, finish all safe and unblocked work within the active module, document the exact remaining gate and why it is blocked, and request owner input only if an owner decision or approval is genuinely required. Do not switch to unrelated modules merely to appear productive while safe work remains in the active module. If toolchain limitations prevent final validation, state that plainly and retain the module as pending verification, not complete.

Owner updates are limited to meaningful module completion or genuine blockers. A completion report must be concise and include what module capabilities were completed, important files/backend changes, actual test results, remaining blocked checks, and the next module.
