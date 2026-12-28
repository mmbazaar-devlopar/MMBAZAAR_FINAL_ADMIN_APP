# AGENT HANDOFF — READ BEFORE EVERY TASK

This document exists so a new AI/developer agent can continue work without asking the business owner to repeat the project background.

## Mandatory reading

Read in this order:
1. `PROJECT_GUIDE.md`
2. `docs/BUSINESS_RULES.md`
3. `docs/MASTER_ARCHITECTURE.md`
4. `PROJECT_STATUS.md`
5. Relevant `FEATURE_TRACKER.md) sections.

## Project identity

Repository: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`
Target branch: `main`
Purpose: final Android Admin App for Own Business, Supplier Business and Reseller Business.

Source repositories:
- `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`
- `mmbazaar-devlopar/MM_BAZAAR_USER_APP`
- `mmbazaar-devlopar/MM_BAZAAR_WEBSITE`

## Confirmed sector models

### Own Business
MM BAZAAR owns products/inventory and owns the corresponding costs, sales, collections, refunds and profit.

### Supplier Business
Customer orders through User App/Website. MM BAZAAR forwards to supplier and prepays supplier delivery charge. Supplier delivers, collects customer payment, retains agreed product price and remits configured MM BAZAAR profit/commission. Supplier COD is not MM BAZAAR cash. Supplier delivery expense and profit/remittance are separate.

### Reseller Business
- Reseller independently collects customer orders.
- Reseller submits order to MM BAZAAR.
- MM BAZAAR collects customer payment.
- MM BAZAAR gives a fixed base price.
- Reseller adds their own margin.
- Example only: base 500 + margin 100 = customer price 600, before other charges/adjustments.
- Snapshot base price and margin per order.
- Keep customer collection, MM BAZAAR entitlement and reseller payable distinct.
- Settlement timing, delivery cost allocation, discount/refund rules and some fulfillment details remain open. Never guess them.

## Work rules

- Work on main only. No branch or PR without explicit request.
- No APK build unless explicitly requested.
- Do not add Actions workflows; exactly one workflow is allowed by project policy.
- Audit current source code/backend before migration or changes.
- Preserve all existing working functionality.
- Do not change financial formulas or schema without verified evidence and approval.
- Do not report tests/build/runtime checks that were not actually run.
- Update `FEATURE_TRACKER.md` and `PROJECT_STATUS.md` after work.
- If a decision is open, stop only that affected implementation and ask the most important question.

## First engineering task after architecture approval

1. Inspect the current destination repository and source Admin App main branch.
2. Audit source modules, routes, dependencies, screens, database contracts and docs.
3. Audit current backend schema/RPC/RLS and User App/Website order integration where relevant.
4. Create a feature-by-feature migration map.
5. Preserve the current Dashboard acceptance gate and all project-specific constraints from the source guide.
6. Propose a safe migration sequence before moving code.
7. Do not build an APK.

## Required handoff report

Report files changed, current branch, checks run, results, unverified areas, open decisions and updated tracker/status. State explicitly if no build/test was run.


## Additional mandatory rules

### Main branch only
- Perform all repository work directly on the existing main branch.
- Never create, switch to, push to or work on any other branch, including temporary, feature, fix, test, migration or release branches.
- Do not create pull requests.
- Fetch the latest file content and blob SHA before each update; explicitly target main.
- Stop if the tool cannot guarantee a write to main.
- Only an explicit instruction from the business owner can change this restriction.

### Independence down to each small feature
- Every logical feature/capability must own its responsibility, UI/state, domain rules, validation, repository/data access, loading/error states, permissions, tests and documentation as applicable.
- One feature's change or failure must not break unrelated features.
- No direct dependency on another feature's private implementation, state or data access.
- Cross-feature interaction must use narrow, explicit, documented contracts, interfaces, events or approved use cases.
- Do not bypass the owning feature to write its data.
- Shared technical infrastructure is allowed; sector-specific business logic, state and financial ownership must remain separate.
- Split a feature further when a genuine independent responsibility boundary exists.
- Do not create a Gradle module for every tiny UI element; use logical capability boundaries.
- Verify feature isolation and boundary permissions with tests.

## Source-reference and migration rules

- Old Admin App `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP` on `main` is the Existing Functionality Reference Source.
- `docs/MASTER_ARCHITECTURE.md` in this repository is the Target Structure.
- Preserve approved existing behavior. Do not blindly copy old code or use the new architecture as an excuse to remove useful capabilities.
- Inspect current source and backend state; historical notes are not proof of current behavior.
- Map every existing capability to a canonical target owner and record its source, behavior, data/backend contracts, permissions, dependencies, tests and evidence.
- Check for existing equivalent screens, workflows, tables, RPCs and calculations before creating new ones. Prevent duplicate sources of truth.
- Dashboard is a hard acceptance gate. Do not start dependent Orders work until Dashboard is ACCEPTED with evidence.
- Backend schema, RLS, RPCs, triggers and User App/Website contracts are part of feature migration. A migration file does not prove deployed database state.
- Resume from the earliest unfinished, unblocked task in the approved sequence. Do not repeat completed work unless evidence is stale or a regression requires it.
- Record migration states as NOT AUDITED, AUDITED, MAPPED, READY, MIGRATED, VERIFIED, ACCEPTED or BLOCKED. Never claim a higher state without evidence.


## Mandatory feature migration strategy

Before migrating or implementing a capability, read `docs/FEATURE_MIGRATION_STRATEGY.md`.

The old Admin App is the Existing Functionality Reference Source; the new repository's architecture and approved feature plan are the Target Structure. The old app does not contain every required feature.

Classify each capability:
- `EXISTING_AND_WORKING`: reuse proven code/UI and migrate with appropriate adaptation.
- `EXISTING_BUT_DEFECTIVE_OR_INCOMPLETE`: preserve safe parts, correct/complete the feature and regression-test.
- `MISSING_FROM_SOURCE`: build it because the target plan requires it.
- `DUPLICATE_OR_RETIREMENT_REVIEW`: investigate; no removal without evidence and explicit approval.

The target is one Android app with three separate sectors: MM BAZAAR, MM BAZAAR (Supplier), MM BAZAAR (Reseller). Preserve sector ownership and feature-level independence. Never blindly copy old code or rewrite working code without reason. Never omit a target feature because it is absent from the old app.

For every capability, record source/target paths, observed behavior, reusable code, defects/gaps, backend contracts, dependencies, permissions, financial effects, tests and evidence. Follow the workflow in the strategy document and update the tracker, independence audit and status.

## Supplier financial recognition reminder

Delivered supplier orders may create Earned Profit only when the agreed/configured commission is confirmed due. Until remittance, the amount is Supplier Receivable. Actual remittance is Cash Received and reduces receivable; it is not new profit. Supplier COD is never MM BAZAAR cash. Verify the configured commission basis and leave unresolved refunds/adjustments blocked.
