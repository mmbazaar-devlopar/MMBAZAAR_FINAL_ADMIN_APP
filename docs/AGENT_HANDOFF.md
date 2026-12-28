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
