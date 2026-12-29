# CONTINUOUS EXECUTION PLAN — MM BAZAAR FINAL ADMIN APP

**Mandatory roadmap.** Read this file with MASTER_INSTRUCTION.md and all required project documents at every task start. Target writes: this repository's main branch only.

## 1. Meaning of “কাজ চালিয়ে যাও” / “continue”
This is the owner's standing instruction to continue the approved end-to-end app work. At each continuation:
1. Fetch latest Target main and verify its commit/state.
2. Read the complete mandatory documents, PROJECT_STATUS.md, FEATURE_TRACKER.md and AGENT_HANDOFF.md.
3. Verify prior agent claims against actual code, backend, commits and test evidence.
4. Select the earliest incomplete, unblocked task in the roadmap/tracker.
5. Execute it, not merely write another plan. Continue other safe, dependency-ready work in the same session where practical.
6. Run applicable tests, fix failures and regression-test.
7. Update tracker, status, handoff and relevant architecture/independence records.
8. Commit only to Target main, re-fetch and verify every changed file.
9. Report completed work, evidence/tests, blockers and next action.

Do not restart verified work, ask the owner to repeat the project brief, ask “what next?” when the tracker already determines it, or stop at an audit/report when implementation is authorized and safe.

## 2. Standing authorization and approval boundaries
The owner authorizes ordinary, non-destructive work required to complete the approved app: audits, architecture, Android implementation, documentation, tests, local compilation/build checks, safe development migrations and bug fixes. This does not authorize:
- destructive/irreversible production database changes or production customer/financial data experiments;
- inventing or changing commission, settlement, refund, payment, fulfillment or other business policy;
- changing live admin/staff access or making risky security changes that could lock out users;
- production deployment, publication/release or APK build/trigger;
- modifying source repositories or repositories other than the Target.
Use staging/test data. Before any owner-approval action, provide impact, backup/recovery and rollback details. Ask only when a genuine owner decision blocks safe progress. Continue unrelated safe work while a separate item is blocked.

## 3. Fixed product scope and business invariants
Build one complete Android Admin App with three isolated sectors: MM BAZAAR (Own Business), MM BAZAAR (Supplier), and MM BAZAAR (Reseller). Old Admin App is evidence of existing functionality, not the full feature scope. User App, Website and actual backend are integration evidence. Target architecture and confirmed business rules define required scope. Missing source capabilities remain required.

Supplier COD collected by supplier is never MM BAZAAR Cash Received/Revenue. A delivered supplier order earns only the agreed/configured commission confirmed due. Unpaid due commission remains Supplier Receivable. Actual reconciled remittance reduces receivable and is not new profit. Reseller base price and margin snapshots, customer collection, MM entitlement and reseller payable remain distinct. Never invent formulas, contractual terms, settlement, refund or fulfillment policy. Follow docs/BUSINESS_RULES.md.

## 4. End-to-end phases
**Phase 0, baseline:** verify Target main, docs, Android project/build environment, access, secrets and current tests.

**Phase 1, source/integration inventory:** read-only audit old Admin App, User App, Website and actual Supabase/backend. Inventory every meaningful module, screen, sub-feature, tab, filter, action, state, validation, calculation, permission and workflow. Classify each capability as EXISTING_AND_WORKING, EXISTING_BUT_INCORRECT_OR_INCOMPLETE, MISSING_FROM_SOURCE or controlled DUPLICATE_OR_RETIREMENT_REVIEW. Record exact source paths/callers, observed behavior, reusable code, defects, target owner/path, dependencies, backend contracts, financial effects, permissions, tests and evidence in FEATURE_TRACKER.md.

**Phase 2, architecture/foundation:** confirm actual Android language, Gradle, SDK/device constraints, navigation, DI, persistence, networking, design system and tests. Implement the smallest sound foundation for three isolated sectors and neutral shared infrastructure. Do not split every tiny control into a module.

**Phase 3, feature delivery across sectors:** implement ready capabilities in practical dependency order. Dashboard and Orders are peers within the Own Business product scope, not gate and dependent feature. Build Orders when its own source behavior, data contract, backend permissions and acceptance criteria are ready. Build Dashboard when its own metric definitions and canonical data sources are ready. Continue Supplier, Reseller and shared platform work in parallel where dependencies permit.

**Phase 5, Supplier Business:** complete supplier product/API management, order handoff/status lifecycle, delivery expenses, commission recognition, receivables, remittance reconciliation, reports and settings. Verify each supplier's actual commission configuration/agreement; do not assume a universal formula.

**Phase 6, Reseller Business:** complete reseller access, own-channel order submission, fixed MM base price, margin, order-time snapshots, MM customer collection, reseller payable and reports where rules are confirmed. Build policy-independent portions; keep unresolved fulfillment/payout/deduction/refund/settlement behavior blocked.

**Phase 7, platform/security:** complete authentication/session, staff, roles, sector/module/action permissions, notifications, audit logs, configuration, privacy, error/offline behavior and low-end-device performance. Enforce authorization server-side and in UI.

**Phase 8, final verification:** run unit, UI, contract, integration, API/RPC, RLS/permission, financial reconciliation, failure-isolation and regression tests. Verify all sectors and cross-sector denial. Resolve critical/high defects and complete security, usability, data-integrity and production-readiness audit. Do not deploy/release/build APK without owner request.

## 5. Capability delivery loop
For every capability: AUDIT → CLASSIFY → MAP → DESIGN → REUSE/CORRECT/DEVELOP → IMPLEMENT → TEST → REGRESSION → VERIFY → ACCEPT. A menu, placeholder, folder, copied file or unexecuted test is not completion. Acceptance requires target criteria, canonical owner, backend contract, permission enforcement, all UI states, passed applicable tests, financial reconciliation where relevant, no unresolved critical/high defect or invented policy, and recorded evidence/commit. Keep audit, mapping, implementation, test, verification and acceptance statuses separate.

## 6. Blocker rules
There is no Dashboard-first gate. A missing credential blocks only tasks that require it. Unresolved supplier/reseller rules block only the affected policy-dependent capability. Failed tests block the affected capability until fixed. Do not repeat verified audits without changed/stale evidence or a concrete unanswered implementation question. Continue independent safe tasks.

## 7. Documentation continuity
After each meaningful work unit update FEATURE_TRACKER.md, PROJECT_STATUS.md, docs/AGENT_HANDOFF.md and docs/INDEPENDENCE_AUDIT.md; update business/architecture/migration docs when verified rules or structure change. Record source commit, target commit, backend/environment, test commands/results, unresolved decisions and next action. Preserve owner-confirmed business rules.

## 8. Git and change safety
All writes only to Target main; never create/use another branch or PR. Before each write fetch current file and blob SHA, explicitly target main, write sequentially, re-fetch and verify. Never force-push or overwrite concurrent work. No new GitHub Actions workflows. Existing APK workflow must not be triggered without explicit owner request. Source repositories remain read-only unless explicitly authorized.

## 9. Continuation report
State current Target main commit; work/files changed; evidence and tests actually run; backend/database/production changes or “none”; gates/blockers; next unblocked task; and whether a genuine owner decision is required. Do not make the owner choose routine engineering tasks.

## 10. Definition of done
The app is complete only when every approved capability across all three sectors is accepted, sector/feature independence is verified, Dashboard and Orders feature acceptance criteria pass, supplier/reseller financial flows reconcile, backend/Auth/RLS/permissions are verified, security and low-end performance are tested, critical/high defects are resolved, required tests pass, and documentation/handoff is current. Until then report honestly that development remains in progress.


## 11. Android foundation checkpoint — 2026-12-29

Phase 2 has started: Target main now contains the initial Android Gradle project and launcher shell. See `docs/ANDROID_FOUNDATION.md` and CORE-000 in `FEATURE_TRACKER.md`. This is a scaffold, not a verified build or accepted app shell. The environment currently has Java 21 but no Gradle executable or Android SDK; Gradle sync, compile, lint, tests and runtime checks are NOT RUN. No APK was built.

Next capability work: inspect and map the old Admin App's authentication/session and shell behavior, then inspect actual Supabase Auth/RLS/API contracts read-only. Implement secure authentication only after those contracts are verified. Do not fake authentication or expose business workspaces before server-enforced authorization exists. Continue other independent safe source mapping where access permits.


## 12. Owner-approved implementation-first, non-repetitive execution

The owner approved larger delivery batches, fewer reports and less repeated inspection. Apply this operating loop on every continuation:

1. **Select once:** use the earliest incomplete, unblocked capability in FEATURE_TRACKER. Before work, compare its capability ID, scope, latest commits, handoff and current code/backend state to prevent duplicate implementation.
2. **One canonical record:** maintain a single tracker entry and canonical owner per capability. Update existing status/evidence instead of creating duplicate task entries or competing implementations.
3. **Reuse current evidence:** do not repeat a completed audit or test while the inspected code, backend schema/policy, configuration and dependencies are unchanged. If something changed, recheck only the affected part and record why.
4. **Deliver a coherent batch:** target approximately 80% implementation/progress and 20% focused verification/documentation as a planning guide. Combine all safe, dependency-ready layers of the capability and continue to the next unblocked batch within the session when practical.
5. **Verify at the right boundary:** run focused checks during development and consolidated relevant tests/regression at batch boundaries. Do not rerun the entire suite after every trivial edit. Always run risk-required Auth/RLS, permission, financial reconciliation, API/integration and security checks.
6. **Keep blockers local:** unresolved policy, access or dependency blocks only the affected capability. Continue unrelated safe work without guessing business decisions or backend contracts.
7. **Update once per meaningful batch:** update tracker, status, handoff and independence records with exact commits, tests run/not run, evidence, remaining gaps and next task. Keep chat reports short and milestone-based.
8. **No safeguard is relaxed:** mandatory document reading, latest-main/SHA checks, backend verification, production approvals, branch restrictions, test truthfulness and acceptance criteria remain mandatory.

The objective is to eliminate duplicate effort and context switching while increasing implementation throughput. It is not permission to skip necessary engineering controls.
## Continuation verification correction — 2026-12-29

A fresh Target `main` inspection corrected the earlier toolchain note: the repository DOES contain `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` and `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.11.1). The execution container has Java 21 but no installed Gradle executable and no Android SDK / ANDROID_HOME / ANDROID_SDK_ROOT. Therefore the wrapper is available in the repository, but Gradle sync/compile, lint and Android/JUnit tasks remain NOT RUN; no APK was built. Earlier statements that the repository had no wrapper are stale and superseded by this check.

Read-only live Supabase recheck of owner-approved project `bxffcrmelmrtircrmipp`: project `ACTIVE_HEALTHY`, PostgreSQL 17.12; 19 applied migration records; 42 public tables with RLS enabled; Edge Function `admin-image-upload` ACTIVE with JWT verification; current Supabase issue checks returned no findings (security/performance/health checks complete). No Auth users or business rows were created and no backend mutation was performed. The current public/private function inventory contains product READ and inventory purchase/adjustment operations but no product create/update/delete RPCs. Own Product create/edit/active-state controls must not be treated as backend-integrated until the mutation contract is implemented and tested. Supplier/Reseller policy-dependent operations remain governed by the approved open decisions.


## 13. Owner-approved efficient batch cadence

The owner approved a faster, less repetitive delivery method:

1. Aim for roughly **80% implementation/progress and 20% focused verification/documentation** across available work. This is a prioritization guide, not a hard quota; mandatory controls always take precedence.
2. Group coherent dependency-ready work into end-to-end batches. Include the relevant domain/data/repository/use-case/UI/state/permission pieces and tests rather than stopping after each small file.
3. Use focused checks during implementation, then run the applicable consolidated tests and regression suite at meaningful batch boundaries. Do not rerun all tests after every trivial edit.
4. Trigger additional security, authorization, financial reconciliation, integration or performance checks whenever the changed capability or risk requires them. Never defer a critical check merely to preserve the 80/20 ratio.
5. Reuse fresh audit and backend evidence. Repeat only the specific inspection made necessary by changed evidence, a defect or a concrete implementation decision.
6. Continue into the next unblocked batch within the same session where practical. Isolate blockers; do not let one blocked feature stop unrelated safe work.
7. Update tracker/status/handoff/independence records at batch boundaries. Keep user-facing updates concise and milestone-based; store detailed evidence in the repository.
8. Preserve all latest-main/SHA, business-policy, backend, security, financial, production-approval and truthful-status requirements.

This policy reduces repetition and context switching. It does not reduce acceptance criteria or authorize unverified claims.


## Module completion gate: finish one module before switching

The active module is the delivery unit. After beginning a module, continue through all approved in-scope capabilities and subfeatures in that module: UI and navigation, business/domain logic, backend/data contracts, permissions and RLS, validation and error/empty/loading states, search/filter/pagination, tests and regression checks, integration, and relevant docs. Do not switch modules while safe, unblocked work remains in the active module.

Do not send routine progress messages or record tiny UI tweaks as standalone delivery milestones. Batch related work into coherent commits and report only when the module reaches its acceptance gate or a genuine blocker prevents completion. A module can be marked ACCEPTED only after integrated evidence satisfies its applicable gates, including build/runtime tests where required. If the environment blocks a required check, finish all other safe in-module work, record the exact blocker and keep status pending verification. Never claim a blocked or partially implemented module is complete.
