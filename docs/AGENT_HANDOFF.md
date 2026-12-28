# AGENT HANDOFF — MM BAZAAR FINAL ADMIN APP

**Read this file at every session start, then read the full mandatory documentation listed below.**

## 1. Mandatory reading order

1. Root `MASTER_INSTRUCTION.md` (complete).
2. `PROJECT_GUIDE.md`.
3. `docs/BUSINESS_RULES.md`.
4. `docs/MASTER_ARCHITECTURE.md`.
5. `docs/FEATURE_MIGRATION_STRATEGY.md`.
6. `FEATURE_TRACKER.md`.
7. `PROJECT_STATUS.md`.
8. `docs/INDEPENDENCE_AUDIT.md`.

If any required document is unavailable, report it. Do not claim it was read.

## 2. Project identity and repository restrictions

- Target: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`
- Write branch: `main` only.
- Existing Functionality Reference Source: `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`, main, read-only.
- Integration references: `mmbazaar-devlopar/MM_BAZAAR_USER_APP` and `mmbazaar-devlopar/MM_BAZAAR_WEBSITE`, main, read-only.
- Never create/use another branch or PR.
- Fetch latest file content/SHA before every write; explicitly target main; reread and verify.
- No APK build unless explicitly requested. Do not add GitHub Actions workflows.

## 3. Final product: three sectors

One Android Admin App:
1. **MM BAZAAR** — Own Business.
2. **MM BAZAAR (Supplier)** — Supplier Business.
3. **MM BAZAAR (Reseller)** — Reseller Business.

Each sector owns its workflows, permissions, records, calculations, ledgers and reports. Shared neutral platform infrastructure is allowed; sector business ownership must not merge.

## 4. Source and target rules

Old Admin App = Existing Functionality Reference Source. Target repository architecture and approved feature plan = Final Target Structure and Required Scope. Old source is not the complete feature specification.

For every logical capability classify:
- `EXISTING_AND_WORKING`: reuse proven UI/components/logic and avoid unnecessary rewrite.
- `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`: preserve safe parts, correct root cause, complete gaps and regression-test.
- `MISSING_FROM_SOURCE`: build because Target requires it; never omit due to source absence.
- `DUPLICATE_OR_RETIREMENT_REVIEW`: investigate; retirement requires evidence and explicit owner approval.

Workflow: `AUDIT → CLASSIFY → MAP → REUSE/CORRECT/DEVELOP → MIGRATE → TEST → REGRESSION TEST → ACCEPT`.

Every capability record includes source location/behavior/reusable code/defects/gaps/backend dependencies/permissions/financial ownership/target owner and path/independence/test cases/evidence/migration state.

## 5. Confirmed business rules to preserve

- Supplier COD is never MM BAZAAR Cash Received or Revenue.
- Delivered supplier commission becomes Earned Profit only when agreed/configured commission is confirmed due.
- Unpaid earned amount remains Supplier Receivable.
- Actual remittance is Cash Received and reduces the reconciled Receivable; it does not create profit again.
- Keep supplier delivery expense separate.
- Reseller cannot change MM BAZAAR fixed base price; preserve order-time base-price and margin snapshots.
- MM BAZAAR collects reseller customer payment. Keep customer collection, MM BAZAAR base-price entitlement and reseller margin/payable separate.
- Reseller settlement timing/deductions, refund allocation, fulfillment/courier responsibilities and other open rules must not be guessed.

## 6. Current verified project checkpoint

- Target repository is documentation/specification stage; no Android source migration is claimed.
- Dashboard design/financial audit was previously reported, but Dashboard Acceptance Gate remains **NOT PASSED**.
- Dependent Orders migration/implementation remains blocked until Dashboard is explicitly ACCEPTED with reconciliation, functional and regression evidence.
- Refund, adjustment, Own Business financial reconciliation, supplier remittance allocation and other insufficiently evidenced cases remain NOT VERIFIED/OPEN.
- The current strategy documentation update does not implement code or change backend/database state.

Treat older audit summaries as historical leads, not fresh proof. Re-fetch current source/backend evidence before implementation.

## 7. Next safe work

1. Verify current Target main SHA and read latest tracker/status/audit.
2. Continue complete source Admin App feature inventory, then User App/Website and backend contract audit.
3. Classify each capability A/B/C using evidence and map source-to-target ownership.
4. Keep Dashboard financial corrections/design and evidence on the gate path.
5. Do not start dependent Orders work before Dashboard acceptance.
6. Implement only the earliest approved, unblocked capability after its mapping and tests are ready.

## 8. Handoff report

Record exact files changed, branch, commit/SHA, checks actually run and results, checks not run and reasons, backend/database changes (or none), security/financial evidence, unresolved decisions, remaining work and next action. Update tracker, status and independence audit. Never claim background work or unrun tests.


## Persistent continuation instruction

The owner has authorized end-to-end development to proceed in safe, bounded steps. On “কাজ চালিয়ে যাও” / “continue”, do not ask what task to do next. Read `MASTER_INSTRUCTION.md`, `PROJECT_GUIDE.md`, `docs/CONTINUOUS_EXECUTION_PLAN.md`, this handoff, `PROJECT_STATUS.md` and `FEATURE_TRACKER.md`; verify latest Target `main` and prior evidence; then resume the earliest incomplete, unblocked tracker item. Implement and test authorized work rather than generating another plan. Update this handoff, tracker and status after each meaningful work unit. Ask the owner only for a genuine unresolved business decision or an action explicitly requiring approval. Dashboard gate continues to block dependent Orders work, not unrelated safe work.


## 9. Latest source audit handoff — 2026-12-29

Target main checkpoint before this documentation update: `d97fd825884361cb94f4b2c0e0864ad29dbf14a1`. Source Admin App main audited read-only: `61238507665b0f7abcc3828fe9992548359a946a`.

OWN-001 Dashboard is now classified `EXISTING_BUT_INCORRECT_OR_INCOMPLETE` based on source code/migration evidence. See Section 7 of `FEATURE_TRACKER.md` and Section 9 of `docs/INDEPENDENCE_AUDIT.md` for exact paths, blob SHAs and initial findings. Main findings: supplier COD/product-value label ambiguity; Executive Overview revenue/profit view mismatch; missing adjustment-table refresh; report timezone; supplier markup agreement verification; financial RPC/RLS/runtime and source-record reconciliation still pending.

No application code or backend was changed. No build/tests/RPC/database verification was run. Dashboard gate remains NOT PASSED; dependent Orders remains BLOCKED. Next: complete Dashboard section/layout/RPC contract trace, then continue source feature inventory and User App/Website/backend audit. Do not advance to implementation until OWN-001 mapping and financial acceptance design are ready.
