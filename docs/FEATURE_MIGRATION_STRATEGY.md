# FEATURE MIGRATION & DEVELOPMENT STRATEGY

**Status:** Mandatory project execution policy  
**Target:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`  
**Write branch:** `main` only

## 1. Source and target authority

- Old Admin App (`mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`, `main`) is the **Existing Functionality Reference Source**.
- Target repository architecture, `docs/BUSINESS_RULES.md` and approved feature plan define the **Final Target Structure and Required Scope**.
- Source evidence tells us what exists and how it behaves; it does not define the full scope.
- Target requirements remain mandatory even when no source implementation exists.
- Never blindly copy source code or use target restructuring as an excuse to discard useful working capability.

## 2. Three mandatory classifications and treatment

### A. EXISTING_AND_WORKING
Use only after behavior and relevant checks demonstrate the capability is correct, secure and compatible.
- Reuse proven UI, components, navigation, domain logic, adapters, contracts and tests.
- Preserve user-visible behavior and integrations unless approved change is necessary.
- Do not rewrite without a documented technical, security, compatibility or business reason.

### B. EXISTING_BUT_INCORRECT_OR_INCOMPLETE
Use when behavior, calculations, validation, state, integration, security, permissions or dependencies are defective or incomplete.
- Record actual behavior and reproducible evidence.
- Trace root cause, affected callers, records, permissions and business rules.
- Separate safe reusable UI/code from defective parts.
- Correct defects and complete target-required behavior.
- Rewrite only the smallest unsafe/incompatible part.
- Add regression tests proving the old defect is not carried forward.

### C. MISSING_FROM_SOURCE
Use when the target requires a capability absent from source or when source behavior does not satisfy the target requirement.
- The feature remains required and must be designed/developed under its target sector and canonical owner.
- Reuse neutral platform infrastructure and approved backend contracts where appropriate.
- Do not invent business policy, formula, settlement timing, fulfillment responsibility or external API contract. Mark unresolved scope BLOCKED.

`DUPLICATE_OR_RETIREMENT_REVIEW` is a controlled investigation disposition only. No capability may be removed, hidden, renamed, weakened or retired without evidence and explicit owner approval.

## 3. Three-sector target

One Android app contains:
1. **MM BAZAAR** — Own Business.
2. **MM BAZAAR (Supplier)** — Supplier Business.
3. **MM BAZAAR (Reseller)** — Reseller Business.

Each capability has one canonical sector and feature owner. Sector UI/workflows/state/permissions/calculations/ledgers/reports remain separate. Shared authentication, staff/roles, navigation, design system, networking, logging and other neutral platform mechanisms may be reused without merging business ownership.

## 4. Capability-level source-to-target record

For each feature and meaningful sub-feature record:
- Stable capability ID, sector and canonical owner.
- Target requirement, acceptance criteria and intended behavior.
- Source repository, exact module/file, screen/route, controls/actions and callers; or explicit evidence that it is missing.
- Existing behavior, validation, state transitions and loading/empty/success/error behavior.
- Reusable UI/components/logic and why reuse is safe.
- Required corrections, root causes, known defects and missing capabilities.
- Backend tables/views/RPCs/triggers/RLS, APIs and external integrations.
- Data and financial ownership, roles/permissions and dependencies.
- Target owner and target path.
- Independence boundaries and allowed/forbidden dependency directions.
- Unit, UI/state, data/contract, permission, integration and regression test cases.
- Migration state, verification evidence and unresolved business decisions.

Do not invent paths, behavior, backend contracts or source absence from a menu label, screenshot, placeholder or incomplete search.

## 5. Mandatory workflow

`AUDIT → CLASSIFY → MAP → REUSE / CORRECT / DEVELOP → MIGRATE → TEST → REGRESSION TEST → ACCEPT`

1. Read all mandatory project docs and current Target main state.
2. Audit source Admin App main and relevant callers.
3. Audit User App/Website contracts and actual backend state.
4. Identify target requirement and canonical owner.
5. Classify each capability A, B or C from evidence.
6. Map source, target, backend, permission, financial and dependency boundaries.
7. Reuse, correct/complete, or newly develop as classified.
8. Migrate one bounded capability at a time.
9. Run relevant tests and compare behavior to source and approved target rules.
10. Record evidence and update tracker/status/independence/handoff before next capability.

## 6. Reuse, correction and non-regression

- Reuse is the default when code is demonstrably correct, secure, maintainable and compatible.
- UI may be reused independently of defective business logic, and vice versa.
- Never carry forward known bugs, unsafe access, wrong financial calculations, secrets, duplicate sources of truth or unnecessary coupling.
- Never copy queries/RPC usage without checking current schema, RLS, function semantics and callers.
- Preserve working integration contracts; replacement requires compatibility analysis and required approval.
- Source behavior is compared with business rules and target requirements; preserve approved behavior, not known defects.
- Code copy alone is not migration. Compile and test where applicable before claiming migration/verification.

## 7. Independence and financial protection

Independence covers every logical page, action, filter, workflow, state, data writer, config and permission. Each capability owns its relevant UI/state, validation, domain rules, data access, authorization, errors and tests. Cross-feature use must go through narrow public contracts. Shared infrastructure remains business-neutral.

Keep Own, Supplier and Reseller financial records separate. Supplier COD is not MM BAZAAR cash. Supplier Earned Profit, Receivable, actual remittance/Cash Received and delivery expense are distinct. A remittance reduces the reconciled receivable and does not create profit again. Reseller customer collection, MM base-price entitlement and reseller margin/payable are distinct. No unapproved commission, refund, adjustment, reseller settlement or fulfillment policy may be invented.

## 8. Migration states and acceptance

Use: `NOT AUDITED`, `AUDITED`, `MAPPED`, `READY`, `MIGRATED`, `TESTING`, `VERIFIED`, `ACCEPTED`, `BLOCKED`.

- AUDITED: observed source/backend evidence exists.
- MAPPED: canonical target owner/path and dependencies are documented.
- READY: requirements, design, dependencies and tests are ready.
- MIGRATED: target code is integrated.
- TESTING: relevant checks are in progress.
- VERIFIED: actual applicable checks passed and evidence recorded.
- ACCEPTED: all acceptance criteria and business gates passed.
- BLOCKED: an unresolved policy, dependency, access or safety issue prevents progress.

A plan, placeholder, copied file or unexecuted test never qualifies as migrated or verified.

## 9. Work order and capability readiness

1. Establish Target Android foundation from verified repository and SDK evidence.
2. Complete source and integration inventory at capability/action level without repeating already verified audits.
3. Map each capability to its canonical owner, backend contract, dependencies and acceptance criteria.
4. Implement ready capabilities across all three sectors in practical dependency order.
5. Reuse/correct/develop Dashboard, Orders and all other capabilities according to their own readiness; Dashboard is not a hard gate and does not block Orders.
6. Complete cross-cutting authentication, staff, roles, permissions, notifications, logging, integration, security, financial reconciliation and regression.
7. Continue unrelated safe work when one capability is blocked by an unresolved policy or dependency.

There is no mandatory Dashboard-first sequence. A feature is blocked only by a concrete dependency it actually needs. Do not stop the whole app or repeat a completed audit because one screen remains unverified. Preserve all financial, security, ownership and acceptance requirements for each feature.

## 10. Repository and reporting restrictions

- Write only to Target `main`; no other branch and no PR.
- Fetch latest file and SHA before each write; explicitly target main; reread/verify afterward.
- Do not modify source repositories without explicit authorization.
- Do not build/trigger APK unless explicitly requested.
- Do not add GitHub Actions workflows.
- No destructive production data change; use staging. Production change requires impact analysis, backup/recovery, rollback and explicit approval.
- Report files changed, branch, checks run/results, checks not run, limitations, open decisions, tracker/status updates and next safe action.


## Continuous delivery and continuation

This migration method is executed as part of `docs/CONTINUOUS_EXECUTION_PLAN.md`, not as an endless audit-only activity. Once a capability is sufficiently audited, mapped and policy-ready, proceed to design, implementation, migration and tests without waiting for a new owner prompt. On “কাজ চালিয়ে যাও” / “continue”, resume the earliest incomplete, unblocked capability from `FEATURE_TRACKER.md`. Orders delivery follows its own verified dependencies; Dashboard is not a gate. Continue unrelated safe work while a separate capability is blocked.


## Continuous delivery and continuation

This migration method is executed as part of `docs/CONTINUOUS_EXECUTION_PLAN.md`, not as an endless audit-only activity. Once a capability is sufficiently audited, mapped and policy-ready, proceed to design, implementation, migration and tests without waiting for a new owner prompt. On “কাজ চালিয়ে যাও” / “continue”, resume the earliest incomplete, unblocked capability from `FEATURE_TRACKER.md`. Orders delivery follows its own verified dependencies; Dashboard is not a gate. Continue unrelated safe work while a separate capability is blocked.
