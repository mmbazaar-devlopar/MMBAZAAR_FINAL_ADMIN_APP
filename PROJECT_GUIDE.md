# PROJECT GUIDE — MMBAZAAR FINAL ADMIN APP

This is the mandatory operating guide for every human or AI agent working in this repository. Read it and the linked project documents before inspecting, planning or changing code. These rules must not need to be repeated for each task.

## 1. Source of truth and document priority

- `docs/BUSINESS_RULES.md` is authoritative for confirmed business workflows, financial ownership and explicitly open business decisions.
- `docs/MASTER_ARCHITECTURE.md` defines the target technical architecture, feature boundaries, dependency direction and integration principles.
- This file defines mandatory engineering conduct, repository restrictions and verification requirements.
- `FEATURE_TRACKER.md` records implementation status and acceptance gates.
- `PROJECT_STATUS.md` records current state, verified facts, blockers and next work.
- `docs/AGENT_HANDOFF.md` provides the concise continuation context for a new agent.

If documents conflict, stop and report the conflict. Do not silently invent a resolution. Confirmed business rules take priority over architectural assumptions.

## 2. Repositories and migration scope

Known repositories:
- Admin App source: `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`, branch `main`.
- User App: `mmbazaar-devlopar/MM_BAZAAR_USER_APP`, branch `main`.
- Website: `mmbazaar-devlopar/MM_BAZAAR_WEBSITE`, branch `main`.
- Final Admin App destination: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`, branch `main`.

The destination repository is the new home for the Admin App. Before migration or source changes, inspect the current source repositories and relevant backend contracts. Do not assume an earlier snapshot or audit note is still current.

Preserve existing working screens, routes, navigation, modules, integrations, business logic, data contracts, build conventions and documentation unless the business owner explicitly approves a change. Do not remove, hide, rename, duplicate or replace a capability merely to fit a proposed architecture.

## 3. Branch, pull request and build restrictions (mandatory)

- Perform all repository work directly on the existing `main` branch.
- Never create, switch to, push to or work on another branch. This includes feature, fix, test, migration, release, temporary and backup branches.
- Never create a pull request.
- Before every GitHub write, fetch the latest file content and blob SHA, explicitly target `main`, and use that latest SHA.
- Make dependent writes sequentially. Never update the same path concurrently.
- If a tool or workflow cannot guarantee a write to `main`, stop without writing.
- Never force-push, rewrite history or overwrite user work.
- Do not trigger or build an APK unless the business owner explicitly asks.
- Do not add GitHub Actions workflows. Exactly one workflow is permitted by project policy: **Admin App Low Device APK Build**. Inspect existing workflow files before any workflow-related action.
- Only an explicit instruction from the business owner can change these restrictions.

## 4. Existing application preservation and change process

Before modifying a feature:

1. Inspect its current screen, route, module/package, dependencies and callers.
2. Inspect its data source, backend contract, permissions and relevant business rules.
3. Record current behavior and acceptance criteria.
4. Identify affected features and integration contracts.
5. Make the smallest safe change within the owning feature.
6. Run appropriate checks and record their actual results.
7. Update `FEATURE_TRACKER.md` and `PROJECT_STATUS.md` when status or project state changes.

Do not refactor unrelated features as collateral work. Do not migrate dependent functionality ahead of its required acceptance gate. Preserve the source project's Dashboard acceptance gate; do not begin dependent Orders work if that gate is still pending under the source project's rules.

## 5. Feature-level independence and dependency rules

Independence applies recursively to every small **logical feature/capability**, not only to business sectors or large modules.

Each feature owns, as applicable:
- its UI/screen and navigation destination;
- ViewModel, state, events and lifecycle behavior;
- domain rules, use cases and validation;
- repository contract and feature-owned data access;
- loading, empty, success and error states;
- sector, module and action permission requirements;
- tests, documentation and acceptance criteria.

Mandatory boundaries:
1. A change, defect, replacement or failure in one feature must not unintentionally break unrelated features.
2. A feature must not depend on another feature's private implementation, internal state, concrete repository or database details.
3. Cross-feature communication must use explicit, narrow, documented interfaces, contracts, events or approved use cases.
4. A feature must not bypass another feature's data ownership by writing directly to its storage or tables.
5. Each feature owns its business validation, error handling and permission requirements. Shared helpers do not replace feature-level enforcement.
6. Features must be independently testable and replaceable where practical.
7. Split a feature when a genuine responsibility, data ownership or lifecycle boundary exists.
8. Do not create a separate Gradle module for every button, field or tiny UI widget. Use logical capability boundaries and respect the existing build structure.
9. Shared technical infrastructure may be reused, but shared code must remain business-neutral.
10. Never merge sector-specific business rules, state, calculations or ledger ownership into generic shared code.
11. Avoid circular dependencies and test both allowed and forbidden feature interactions.
12. Feature independence does not mean separate Android processes or independent deployment. Shared process, platform and backend failures still require common resilience measures.

Use Presentation, Domain and Data boundaries where compatible with the current codebase. Do not impose a theoretical folder or Gradle layout that breaks existing modules or build conventions. Reuse stable implementations and avoid duplicate infrastructure.

## 6. Sector and business ownership

The three sectors remain separately identifiable and independently governed:
- Own Business;
- Supplier Business;
- Reseller Business.

Each sector owns its workflows, permissions, records, financial calculations and reports. Shared identifiers or references do not merge financial ownership. Cross-sector access must use explicit approved contracts and must preserve source ownership.

### Own Business
MM BAZAAR owns the products and manages inventory, stock movements, purchase/cost records, sales, customer collection, delivery costs, refunds/adjustments and profit. These records remain in Own Business.

### Supplier Business
- Customers order through the User App or Website.
- MM BAZAAR forwards orders to the supplier through the currently supported supplier handoff.
- MM BAZAAR prepays the supplier delivery charge.
- Supplier delivers, collects customer payment, retains the agreed product price and remits MM BAZAAR's configured profit/commission.
- Supplier COD is not MM BAZAAR cash.
- Keep supplier profit/remittance/receivable separate from prepaid supplier delivery expense.
- Verify the configured formula and current integration before changing supplier calculations.

### Reseller Business
- Reseller independently collects orders from their own customers and submits them to MM BAZAAR.
- MM BAZAAR collects customer payment.
- MM BAZAAR controls the fixed base price; reseller adds a separate margin.
- Reseller cannot change the base price.
- Preserve base price and margin snapshots on accepted orders.
- Keep customer collection, MM BAZAAR base-price entitlement and reseller payable separately identifiable.
- Do not invent settlement timing, deductions, delivery-cost allocation, refund allocation, courier or physical fulfillment responsibilities. Follow `docs/BUSINESS_RULES.md` and leave open decisions unresolved.

## 7. Financial safety

- Never invent, infer or silently change a financial formula.
- Never count supplier-collected COD as MM BAZAAR cash.
- Never treat reseller margin as MM BAZAAR revenue.
- Keep supplier profit, remittance/receivable and prepaid delivery expense distinct.
- Keep reseller customer collection, base-price entitlement and margin/payable distinct.
- Preserve order-time price, margin and other required snapshots.
- Use backend/server-side validation and idempotency for payment, refund, settlement and other money-affecting operations.
- Do not delete posted financial history. Use traceable reversal or adjustment entries.
- Before financial code or SQL changes, inspect the authoritative current schema, RPCs, triggers, views, RLS, indexes and source business rules.
- Reconcile dashboard totals against canonical source records and the relevant sector ledgers before marking finance or dashboard complete.

## 8. Security, permissions and privacy

UI visibility is not authorization. Enforce sector, module and action permissions in backend RLS/RPC/API operations as well as the UI. Use least privilege and deny access where authorization is not established.

Resellers must not access another reseller's private profile, customer or order data. Do not expose supplier wholesale prices, internal margins, credentials or other restricted financial fields to public checkout responses or unauthorized users.

Never commit secrets, service-role keys, passwords, tokens or private customer data. Do not expose credentials or unnecessary personal information in logs, analytics or crash reports.

## 9. Backend and integration change rules

Before changing backend structures or integrations:
- inspect current tables, views, functions/RPCs, triggers, RLS policies, indexes, migrations and generated types;
- inspect all relevant Admin App, User App and Website callers/contracts;
- identify canonical records and current data ownership;
- prefer safe reuse or extension over duplicate structures;
- document compatibility, authorization, idempotency, retry and error behavior;
- test affected contracts and permissions.

Do not create database tables, RPCs, APIs or services solely because they appear in a proposed diagram. Do not change User App or Website contracts without identifying impact and obtaining required approval.

## 10. Verification and status honesty

Distinguish clearly between:
- inspected;
- planned/documented;
- implemented;
- compiled;
- unit-tested;
- integration-tested;
- runtime-verified;
- accepted.

Never say a task is complete if it was only planned or documented. Never claim a build or test passed without running it and observing the result. Record failed checks, unverified areas and unresolved blockers. Do not trigger an APK build unless explicitly requested.

## 11. Agent handoff protocol

At the start of each task, read:
1. `PROJECT_GUIDE.md`;
2. `docs/BUSINESS_RULES.md`;
3. `docs/MASTER_ARCHITECTURE.md`;
4. `docs/AGENT_HANDOFF.md`;
5. `PROJECT_STATUS.md`;
6. relevant sections of `FEATURE_TRACKER.md`.

Then inspect the current code and backend state relevant to the task. If a required business decision is open, stop only the affected implementation and ask the single most important clarifying question. Do not implement that part based on assumptions.

## 12. Required completion report

Every substantial task report must state:
- exact files changed;
- what was deliberately not changed;
- current branch;
- checks actually run and their results;
- known limitations and unresolved decisions;
- tracker/status updates;
- whether any build or APK was run.

Do not report a test, build, migration or runtime verification that did not occur.

## 13. Source-of-truth rule for migration

The old Admin App repository (`mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`, `main`) is the **Existing Functionality Reference Source**. This destination repository's architecture is the **Target Structure**.

- The old app is the evidence source for existing screens, workflows, calculations, integrations, permissions, navigation and user-visible behavior.
- The new architecture defines where and how capabilities should be organized after migration. It is not evidence that a capability already exists or permission to remove an existing one.
- Do not blindly copy old code, and do not blindly redesign it. Inspect behavior and dependencies, then migrate or restructure while preserving approved business behavior.
- Do not remove, hide, weaken or replace a useful existing capability because it is inconvenient to migrate. Any genuine retirement or behavior change requires explicit business-owner approval.
- Where old code, current backend behavior, business rules and documentation disagree, record the exact conflict and evidence. Do not silently choose one.
- Historical notes and previous agent reports are leads only. Re-fetch current `main` source and backend state before relying on them.

## 14. Mandatory feature migration record

Before migrating each capability, record in `FEATURE_TRACKER.md` or the linked audit record:
1. Stable capability ID and business-sector owner.
2. Exact source file/module, route and screen, plus relevant callers.
3. Observed current behavior, user actions, validation and state transitions.
4. Backend tables/views/RPCs/triggers/RLS, APIs and external integrations used.
5. Permissions, data ownership, financial effects and cross-feature dependencies.
6. Known defects, missing behavior and proposed target location.
7. Migration approach and compatibility impact.
8. Tests and acceptance criteria, including regression checks against source behavior.
9. Evidence links or commit/file references, verification level and remaining gaps.

Use explicit migration states: NOT AUDITED, AUDITED, MAPPED, READY, MIGRATED, VERIFIED, ACCEPTED or BLOCKED. Do not advance a state without evidence. A source inventory or architecture plan alone is not migration.

## 15. Required migration sequence and acceptance gates

1. Read current project documents and inspect the current source Admin App on `main`.
2. Audit the source app comprehensively: modules, packages, screens, routes, menus, tabs, filters, actions, workflows, state, data, permissions, design and build configuration.
3. Audit the live backend and relevant User App/Website contracts, including schema, migrations, RLS, RPCs, triggers, views, generated types and integration behavior.
4. Build the complete feature inventory and source-to-target map. Record gaps, duplication, ownership and dependencies.
5. Complete the Own Business Dashboard audit, migration and verification first. Dashboard acceptance is a hard gate: do not start dependent Orders work until the gate is explicitly ACCEPTED with evidence.
6. Continue through the approved dependency order, one bounded capability at a time. After each capability, test its behavior and regression impact before proceeding.
7. Finish with cross-sector, security, financial reconciliation and integration regression checks.

Backend work is part of the feature migration, not an optional later task. A checked-in migration file does not prove that a database migration was applied. Verify actual deployed schema and policies using available authoritative evidence.

## 16. No-repeat continuation protocol

At each handoff, read the latest tracker, status and audit evidence before doing work. Resume from the earliest unfinished, unblocked task in the approved sequence. Do not repeat completed inspections, edits or checks unless source state changed, evidence is stale, or a regression requires it. Record what was actually completed and what remains. Never imply background work continued between sessions.


## 17. Mandatory development strategy: reuse, correct, and build missing features

Read `docs/FEATURE_MIGRATION_STRATEGY.md` before any source-to-target migration or feature implementation. This strategy is mandatory and complements the rules above.

The old Admin App is the Existing Functionality Reference Source; this repository's approved architecture and feature plan are the Target Structure. The old app is not a complete feature specification and must not limit the target scope.

Classify every logical capability after evidence-based inspection:
- `EXISTING_AND_WORKING`: reuse and migrate its proven UI/code/logic where compatible. Do not rewrite working code without a documented reason.
- `EXISTING_BUT_DEFECTIVE_OR_INCOMPLETE`: retain safe reusable parts, correct defects, complete missing behavior, then migrate and regression-test.
- `MISSING_FROM_SOURCE`: build the capability because it is required by the target plan. Never omit it merely because the old app lacks it.
- `DUPLICATE_OR_RETIREMENT_REVIEW`: investigate overlap; never retire/remove without evidence and explicit owner approval.

The one Android app must contain three separately governed sectors: MM BAZAAR (Own Business), MM BAZAAR (Supplier), and MM BAZAAR (Reseller). Shared neutral platform services may be reused; sector workflows, data ownership, permissions, financial rules and ledgers must remain separate.

For every capability, record source path or missing-source evidence, target owner/path, observed behavior, reusable code, defects/gaps, backend contracts, permissions, dependencies, financial impact, tests and migration state. Follow:
`INVENTORY → AUDIT → CLASSIFY → MAP → REUSE/CORRECT/DEVELOP → MIGRATE → TEST → REGRESSION → ACCEPT`.

A copied screen or file is not migration. Do not carry forward known bugs, unsafe access, incorrect financial logic or duplicate sources of truth. Use the tracker states and evidence rules in `docs/FEATURE_MIGRATION_STRATEGY.md`. Dashboard remains a hard acceptance gate before dependent Orders work.

Update the migration tracker, independence audit and project status after each bounded capability. Resume from the earliest unfinished, unblocked task; do not repeatedly ask the owner to restate documented decisions.
