# FEATURE MIGRATION & DEVELOPMENT STRATEGY

**Status:** Mandatory project execution policy  
**Target repository:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`  
**Target branch:** `main` only

## 1. Authority and purpose

- The old Admin App repository, `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP` on `main`, is the **Existing Functionality Reference Source**.
- This repository's `docs/MASTER_ARCHITECTURE.md`, `docs/BUSINESS_RULES.md` and approved feature plan define the **Target Structure and Required Scope**.
- The old application is not assumed to contain every required feature. The target plan is not assumed to describe what is already implemented.
- The goal is to preserve and reuse proven work, correct defects and gaps, and build all required missing capabilities. Do not rewrite working code without a documented technical reason.

## 2. Three mandatory feature classifications

Every logical capability and sub-capability must be classified after inspecting current source behavior, code, backend contracts and tests.

### A. EXISTING_AND_WORKING — Reuse and migrate

Use when the old app has the required behavior and it passes relevant checks.

- Reuse existing UI, screens, components, navigation, domain logic, data adapters and tests where compatible.
- Adapt only what is necessary for the target architecture, platform compatibility, security and maintainability.
- Preserve user-visible behavior and backend contracts unless a change is explicitly approved.
- Do not rewrite merely to achieve stylistic consistency.

### B. EXISTING_BUT_DEFECTIVE_OR_INCOMPLETE — Correct, complete and migrate

Use when a capability exists but has bugs, missing actions/states, incomplete validation, incorrect calculations, unsafe access, broken integration or excessive coupling.

- Record the observed behavior and reproducible evidence first.
- Identify root cause and affected callers, data and business rules.
- Separate safe reusable parts from defective parts.
- Correct the defect and implement missing required behavior according to confirmed business rules and target architecture.
- Reuse the existing UI/code wherever safe; rewrite only the smallest part that cannot safely be retained.
- Add regression tests so the old defect is not carried into the new app.

### C. MISSING_FROM_SOURCE — Build as a new capability

Use when the target plan requires a capability that does not exist in the old app, or the old implementation does not provide the required behavior.

- It remains required; absence from the old app is never a reason to omit it.
- Design and implement it under the correct target sector and canonical owner.
- Reuse neutral platform infrastructure and existing approved backend contracts where appropriate.
- Do not invent business policies, financial formulas, settlement rules or external contracts. Mark unresolved decisions BLOCKED and ask the business owner only for the decision that blocks implementation.

A fourth disposition, **DUPLICATE_OR_RETIREMENT_REVIEW**, may be used only when equivalent capabilities overlap or appear obsolete. Do not delete or retire anything without evidence and explicit business-owner approval.

## 3. Target business sectors

The final product is one Android Admin App with three separately governed sectors:

1. **MM BAZAAR / Own Business**
2. **MM BAZAAR (Supplier) / Supplier Business**
3. **MM BAZAAR (Reseller) / Reseller Business**

Each capability must have one canonical sector and feature owner. Sector-specific UI, workflows, state, permissions, calculations, ledgers and reports remain separate. Shared authentication, staff/roles, navigation primitives, design system, networking and other neutral infrastructure may be reused without merging business ownership.

## 4. Required source-to-target record

Before migration or new implementation, record for each capability:

- Stable capability ID, sector and canonical owner.
- Target requirement and acceptance criteria.
- Source repository, exact source file/module, screen/route and callers, or explicit MISSING_FROM_SOURCE finding.
- Current observed behavior, user actions, validation, states and error/empty/loading behavior.
- UI/components and code judged reusable, with reasons.
- Defects, missing behavior and root-cause evidence.
- Backend tables, views, RPCs, triggers, RLS, APIs and external integrations.
- Data ownership, permissions, financial effects and dependencies.
- Classification: EXISTING_AND_WORKING, EXISTING_BUT_DEFECTIVE_OR_INCOMPLETE, MISSING_FROM_SOURCE or DUPLICATE_OR_RETIREMENT_REVIEW.
- Target path/module, migration or development approach, tests, regression evidence and open decisions.
- Status and evidence references.

Do not invent source paths or claim a feature exists based only on a menu label, screenshot, placeholder or documentation entry.

## 5. Mandatory feature workflow

`INVENTORY → AUDIT → CLASSIFY → MAP → REUSE / CORRECT / DEVELOP → MIGRATE → TEST → REGRESSION TEST → ACCEPT`

1. Read all required project documentation and inspect the current `main` branch.
2. Confirm the target requirement and canonical owner.
3. Inspect the old Admin App's actual implementation and current backend behavior.
4. Classify the capability using the three categories above.
5. Map its source, dependencies, permissions and data ownership to the target architecture.
6. Reuse working code; correct and complete defective code; build missing features.
7. Migrate/implement one bounded capability at a time.
8. Run unit, feature, contract, permission, integration and regression checks as applicable.
9. Compare behavior with approved source behavior and target acceptance criteria.
10. Update the tracker, independence audit and project status with evidence before moving on.

## 6. Code reuse rules

- Reuse is the default for code that is demonstrably correct, secure, maintainable and compatible with the target.
- Reuse UI independently from business logic when only one layer is defective.
- Do not carry forward known bugs, unsafe permissions, incorrect financial calculations, duplicated sources of truth, secrets or unnecessary coupling.
- Do not copy database queries or RPC calls without checking current schema, RLS, function behavior and all callers.
- Do not replace an existing integration with a new one without documenting compatibility and obtaining required approval.
- Preserve design and behavior unless a change is required by an approved target requirement, defect correction, security issue or explicit business-owner decision.
- A code copy alone is not migration. The capability must compile and pass relevant checks before it can be marked migrated/verified.

## 7. Feature independence

Independence applies to every logical feature and sub-feature, including individual actions, filters, dialogs, state transitions and data writes. Each capability owns its relevant UI/state, validation, domain rules, data access, permissions, error handling and tests. Cross-feature communication must use explicit narrow contracts. Shared technical infrastructure is allowed; shared mutable business state and mixed sector financial ownership are not.

Do not create a Gradle module for every tiny UI element. Use real responsibility, lifecycle, data ownership and dependency boundaries.

## 8. Financial and business-rule protection

- `docs/BUSINESS_RULES.md` is authoritative for confirmed business rules.
- Supplier-collected customer COD is not MM BAZAAR cash.
- Supplier earned commission/profit, supplier receivable, actual remittance received and prepaid delivery expense must remain distinct.
- Reseller customer collection, MM BAZAAR base-price entitlement and reseller margin/payable must remain distinct.
- Do not guess commission basis, reseller settlement timing, delivery allocation, refunds or other open policies.
- Preserve order-time price and margin snapshots.
- Reconcile financial results to canonical records before acceptance.

## 9. Tracker states and acceptance

Use migration states: `NOT AUDITED`, `AUDITED`, `MAPPED`, `READY`, `MIGRATED`, `VERIFIED`, `ACCEPTED`, `BLOCKED`.

- `AUDITED` requires observed source/backend evidence.
- `MAPPED` requires source-to-target ownership and dependency mapping.
- `READY` requires requirements, design, dependencies and test criteria ready.
- `MIGRATED` requires code integrated into the target.
- `VERIFIED` requires actual passing checks and recorded evidence.
- `ACCEPTED` requires all applicable acceptance criteria and business gates to pass.
- A placeholder, plan, copied file or unexecuted test never qualifies as implementation or verification.

## 10. Required order and gates

1. Complete current source and backend audit and feature inventory.
2. Complete Dashboard design/financial audit, correction plan and tests. Dashboard acceptance remains a hard gate before dependent Orders migration/implementation.
3. Establish the Android app shell and the three-sector navigation/module foundation without prematurely copying unverified business logic.
4. Migrate/correct existing Own Business and Supplier capabilities in dependency order, reusing proven UI/code.
5. Build target-required Own Business and Supplier capabilities missing from the source.
6. Build Reseller capabilities required by the target plan, while keeping unresolved business decisions blocked.
7. Complete administration, permissions, security, integrations, financial reconciliation and regression testing.

The order of foundation work may be refined based on the actual Gradle/backend audit, but no acceptance gate or confirmed business rule may be bypassed.

## 11. Repository and reporting restrictions

- Work directly on the existing `main` branch only. Never create, switch to or use another branch; never create a pull request.
- Fetch the latest file and blob SHA before each GitHub update, explicitly target `main`, and stop if the tool cannot guarantee that target.
- Do not build or trigger an APK unless the business owner explicitly asks.
- Do not add GitHub Actions workflows.
- Do not make destructive production database changes or use production financial/customer data for experiments.
- Every substantial report must list files changed, branch, checks actually run, results, limitations, open decisions and tracker updates. Never claim background work or checks that did not happen.
