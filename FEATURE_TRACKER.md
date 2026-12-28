# FEATURE TRACKER — CAPABILITY INVENTORY AND MIGRATION STATUS

**Target:** MM BAZAAR FINAL ADMIN APP  
**Write branch:** `main` only  
**Scope authority:** Target architecture and approved feature plan. Source Admin App is the Existing Functionality Reference Source, not the full feature specification.

## 1. Three-sector target inventory

The single Android app has three separately governed sectors:
- **MM BAZAAR** — Own Business.
- **MM BAZAAR (Supplier)** — Supplier Business.
- **MM BAZAAR (Reseller)** — Reseller Business.

Core administration and neutral platform capabilities support the sectors without merging their business rules or ledgers.

## 2. Source classification

Use one classification per logical capability, based on current source/backend evidence:
- `EXISTING_AND_WORKING` — reuse proven UI/components/logic/adapters/tests.
- `EXISTING_BUT_INCORRECT_OR_INCOMPLETE` — preserve safe parts, correct defects and complete gaps.
- `MISSING_FROM_SOURCE` — develop because Target scope requires it.
- `DUPLICATE_OR_RETIREMENT_REVIEW` — investigate; no retirement without evidence and explicit approval.
- `NOT CLASSIFIED` — audit evidence is not yet sufficient.

## 3. Required capability record

Every feature and meaningful sub-feature must have a record with all fields below. Add rows or link a detailed inventory document as the source audit progresses.

| Field | Required evidence |
|---|---|
| Capability ID | Stable unique identifier |
| Sector / canonical owner | MM BAZAAR / Supplier / Reseller / Core and one owner |
| Target requirement | Approved target capability and acceptance criteria |
| Source location | Repository, module, file, screen/route, actions and callers; or evidence of absence |
| Existing functionality | Observed user behavior, validation, states and transitions |
| Source classification | A/B/C or duplicate review; no guesses |
| Reusable code | UI/components/navigation/logic/adapters/tests and why safe |
| Required corrections | Root cause, defects, security/financial issues |
| Missing capabilities | Target-required behavior absent from source |
| Backend dependencies | Tables/views/RPCs/triggers/RLS/Edge Functions/APIs/external services |
| Permissions and data ownership | Sector/module/action/record scope and canonical data writer |
| Target location | Target owner, module/package/path and public contract |
| Independence requirements | Allowed/forbidden imports, calls, writes, state/config boundaries |
| Test cases | Domain, UI/state, contract, permission, integration, financial and regression cases |
| Test evidence | Exact run/result; unrun checks clearly marked |
| Migration status | NOT AUDITED / AUDITED / MAPPED / READY / MIGRATED / TESTING / VERIFIED / ACCEPTED / BLOCKED |
| Open decisions / risks | Business-policy, access, integration and safety blockers |

## 4. Target capability map — initial status

These are target capability groups, not claims of source audit or implementation. Unless explicit evidence is linked, source classification is **NOT CLASSIFIED** and migration status is **NOT AUDITED**.

| ID | Sector / area | Capability group | Source classification | Migration status | Acceptance focus |
|---|---|---|---|---|---|
| CORE-001 | Core | Authentication and session | NOT CLASSIFIED | NOT AUDITED | Session lifecycle, expiry, secure routing |
| CORE-002 | Core | Sector access and navigation | NOT CLASSIFIED | NOT AUDITED | Authorized sector entry and isolation |
| CORE-003 | Core | Admin/staff/roles/permissions | NOT CLASSIFIED | NOT AUDITED | Backend enforcement and audit |
| CORE-004 | Core | Notifications and activity logs | NOT CLASSIFIED | NOT AUDITED | Event source, permissions, reliability |
| OWN-001 | MM BAZAAR | Dashboard | NOT CLASSIFIED | AUDITED / GATE NOT PASSED* | Financial reconciliation and dashboard gate |
| OWN-002 | MM BAZAAR | Products/catalog/search | NOT CLASSIFIED | NOT AUDITED | Canonical product ownership and validation |
| OWN-003 | MM BAZAAR | Inventory/stock movements/adjustments | NOT CLASSIFIED | NOT AUDITED | Stock ledger and invariants |
| OWN-004 | MM BAZAAR | Purchases and costs | NOT CLASSIFIED | NOT AUDITED | Purchase/COGS source reconciliation |
| OWN-005 | MM BAZAAR | Orders and customers | NOT CLASSIFIED | BLOCKED* | Dependent work waits for Dashboard ACCEPTED |
| OWN-006 | MM BAZAAR | Sales, collections and delivery | NOT CLASSIFIED | NOT AUDITED | Payment ownership and status |
| OWN-007 | MM BAZAAR | Expenses, finance and reports | NOT CLASSIFIED | NOT AUDITED | Sector ownership and reconciliation |
| SUP-001 | Supplier | Supplier management/API/configuration | NOT CLASSIFIED | NOT AUDITED | Credentials, contracts, isolation |
| SUP-002 | Supplier | Product import/catalogue/pricing | NOT CLASSIFIED | NOT AUDITED | Mapping, duplicate prevention, pricing basis |
| SUP-003 | Supplier | Orders/forwarding/fulfillment status | NOT CLASSIFIED | NOT AUDITED | Existing handoff contract |
| SUP-004 | Supplier | Earned profit/receivable/remittance | NOT CLASSIFIED | NOT AUDITED | Approved recognition policy, reconciliation |
| SUP-005 | Supplier | COD settlement/delivery expense/adjustments | NOT CLASSIFIED | NOT AUDITED | COD excluded from MM cash; open adjustment rules |
| SUP-006 | Supplier | Supplier reports/dashboard | NOT CLASSIFIED | NOT AUDITED | Consistent source and date basis |
| RES-001 | Reseller | Reseller profiles/approval/access | NOT CLASSIFIED | NOT AUDITED | Per-reseller isolation |
| RES-002 | Reseller | Base price and reseller margin | NOT CLASSIFIED | NOT AUDITED | Immutable base price and snapshots |
| RES-003 | Reseller | Reseller order submission | NOT CLASSIFIED | NOT AUDITED | Order ownership and validation |
| RES-004 | Reseller | MM BAZAAR customer collection | NOT CLASSIFIED | NOT AUDITED | Collection source and ledger |
| RES-005 | Reseller | Fulfillment and delivery | NOT CLASSIFIED | BLOCKED | Physical/courier responsibilities OPEN |
| RES-006 | Reseller | Reseller payable and settlement | NOT CLASSIFIED | BLOCKED | Timing/deductions/payout rules OPEN |
| XSEC-001 | Cross-sector | Authorized global overview | NOT CLASSIFIED | NOT AUDITED | Clearly labelled sector projections |
| XSEC-002 | Cross-sector | Integration/security/regression | NOT CLASSIFIED | NOT AUDITED | Contracts, RLS, permissions and isolation |

* OWN-001 status is based on the prior Dashboard audit/report checkpoint. It is not an acceptance claim. OWN-005 is blocked only for work dependent on Dashboard gate; independent discovery may proceed.

## 5. Mandatory workflow and gates

`AUDIT → CLASSIFY → MAP → REUSE / CORRECT / DEVELOP → MIGRATE → TEST → REGRESSION TEST → ACCEPT`

Dashboard is a hard gate before dependent Orders implementation/migration. No Orders dependency may bypass it. The Supplier recognition policy is binding: Earned Profit only when delivered and commission confirmed due; unpaid amount is Receivable; actual remittance is Cash Received and reduces receivable; Supplier COD is never MM BAZAAR cash or revenue.

## 6. Status semantics

- NOT AUDITED: no adequate source/backend audit.
- AUDITED: observed source/backend evidence recorded.
- MAPPED: canonical target owner/path and dependencies documented.
- READY: requirements/design/dependencies/test criteria ready.
- MIGRATED: code integrated into Target.
- TESTING: checks in progress.
- VERIFIED: applicable checks actually passed with evidence.
- ACCEPTED: all acceptance criteria and required gates passed.
- BLOCKED: unresolved business rule, dependency, access or safety issue prevents progress.

A plan, file copy, placeholder, unexecuted test or old summary is not verification. Update this tracker and linked independence audit after each bounded capability.


## Continuous execution rule

This tracker is the operational source for selecting the next task. On owner instruction “কাজ চালিয়ে যাও” / “continue”, resume the earliest incomplete, unblocked capability in dependency order, verify its evidence, implement it when authorized, test it, and update its record. Do not repeatedly restart audits or ask the owner to select routine tasks. Keep audit, mapping, implementation, test, verification and acceptance states separate. Dashboard gate blocks dependent Orders only; record unrelated work that can safely proceed. Follow `docs/CONTINUOUS_EXECUTION_PLAN.md`.


## Continuous execution rule

This tracker determines the next engineering task. On “কাজ চালিয়ে যাও” / “continue”, resume the earliest incomplete, unblocked capability in dependency order, verify its evidence, implement when authorized, run tests and update this record. Do not restart verified work or repeatedly ask the owner to select routine tasks. Keep audit, mapping, implementation, test, verification and acceptance states distinct. Dashboard gate blocks dependent Orders only; record safe independent work that can continue. Follow `docs/CONTINUOUS_EXECUTION_PLAN.md`.
