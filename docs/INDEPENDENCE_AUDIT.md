# INDEPENDENCE AUDIT — MM BAZAAR FINAL ADMIN APP

**Purpose:** Evidence register for canonical capability ownership, controlled dependencies and isolation. This is not proof that independence has already been achieved.

## 1. Target scope and sector ownership

One Android app contains:
- **MM BAZAAR** — Own Business.
- **MM BAZAAR (Supplier)** — Supplier Business.
- **MM BAZAAR (Reseller)** — Reseller Business.

Every capability and persisted business concept has exactly one canonical owner. Shared neutral infrastructure is allowed; sector-specific state, calculations, permissions, data writers and ledgers remain separate.

The old Admin App is the Existing Functionality Reference Source. Target architecture/feature plan defines required scope. Missing source features still require development.

## 2. Classification and evidence rules

Each logical capability must be classified after source/backend inspection:
- `EXISTING_AND_WORKING`
- `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`
- `MISSING_FROM_SOURCE`
- `DUPLICATE_OR_RETIREMENT_REVIEW`
- `NOT CLASSIFIED` until sufficient evidence exists.

Record exact source path/route/callers or evidence of absence; current behavior; reusable code; defects and missing capabilities; backend dependencies; target owner/path; permissions; financial ownership; tests and evidence. Do not infer independence from folder names, screenshots or architecture diagrams.

## 3. Capability-level independence checklist

Audit each capability down to:
- page, screen, navigation destination and sub-feature;
- tab, filter, search, menu, button, dialog and action;
- workflow, state transition, lifecycle and background task;
- domain rule, validation and calculation;
- data record, table/view/RPC/API, writer and canonical source;
- configuration, cache and mutable state;
- sector, module, record and action permission;
- loading/empty/success/error behavior;
- tests, logs and audit trail.

For each, verify:
1. One canonical owner and one authoritative writer/source.
2. Public contract is narrow, explicit and documented.
3. No private implementation imports or circular dependency.
4. No cross-sector private repository/ledger access.
5. Cross-feature writes go through the owning contract.
6. Backend RLS/RPC/API enforces permissions; UI gating alone is insufficient.
7. Failure in one capability does not unnecessarily disable unrelated capabilities.
8. State/configuration is isolated or explicitly shared by contract.
9. Duplicate screens, calculations, settings, tables and ledgers are absent or resolved.
10. Allowed and forbidden interactions have actual tests.

## 4. Required audit record

| Field | Evidence to record |
|---|---|
| Capability ID | Stable identifier and sector |
| Canonical owner | One feature/domain owner |
| Source classification | One of the classifications above |
| Source location and behavior | Exact repository/module/file/route/actions/callers or evidence of absence |
| Reusable UI/code | Specific components/logic and reuse rationale |
| Corrections/gaps | Defect, root cause, missing capability |
| Target location | Canonical target owner/module/path |
| Public contract | Interface/event/use case and caller list |
| Backend/data owner | Tables/views/RPCs/triggers/RLS/API and authoritative writer |
| Permission boundary | Sector/module/record/action enforcement |
| Dependencies | Allowed and forbidden imports/calls/data access |
| Financial ownership | Sector ledger, amount meaning, posting owner |
| Test cases/evidence | Isolation, failure, permission, contract and regression results |
| Status | NOT AUDITED / AUDITING / PASS / FAIL / NOT APPLICABLE / NOT VERIFIED |

## 5. Initial capability register

The rows below are target audit scopes, not proof of implementation or independence. All unknown details remain NOT VERIFIED.

| Capability ID | Capability / sector | Canonical owner | Source / target mapping | Backend and permission evidence | Independence tests | Status |
|---|---|---|---|---|---|---|
| OWN-001 | Dashboard — MM BAZAAR | Own Dashboard | Source/target sub-feature map pending | Not fully verified | Not run | NOT VERIFIED |
| OWN-002 | Products/catalog | Own Products | Pending audit | Not verified | Not run | NOT VERIFIED |
| OWN-003 | Inventory/stock | Own Inventory | Pending audit | Not verified | Not run | NOT VERIFIED |
| OWN-004 | Purchases/costs | Own Purchases | Pending audit | Not verified | Not run | NOT VERIFIED |
| OWN-005 | Orders/customers | Own Orders | Dependent migration blocked by Dashboard gate | Not verified | Not run | BLOCKED |
| SUP-001 | Supplier management/import | Supplier Management/Imports | Pending audit | Not verified | Not run | NOT VERIFIED |
| SUP-002 | Supplier orders/handoff | Supplier Orders | Pending audit | Not verified | Not run | NOT VERIFIED |
| SUP-003 | Earned profit/receivable/remittance | Supplier Finance | Pending audit; policy defined in BUSINESS_RULES | Not fully verified | Not run | NOT VERIFIED |
| RES-001 | Reseller profiles/access | Reseller Management | Pending audit | Not verified | Not run | NOT VERIFIED |
| RES-002 | Base price/margin snapshots | Reseller Pricing | Pending audit | Not verified | Not run | NOT VERIFIED |
| RES-003 | Reseller order/collection/payable | Reseller Orders/Finance | Some settlement/fulfillment policy OPEN | Not verified | Not run | NOT VERIFIED |
| CORE-001 | Authentication/roles/permissions | Administration/Security | Pending audit | Not verified | Not run | NOT VERIFIED |
| XSEC-001 | Cross-sector overview/integration | Authorized shared projection only | Pending audit | Not verified | Not run | NOT VERIFIED |

Expand this register to every logical action/sub-feature during source inventory. Do not mark PASS until code/backend evidence and tests exist.

## 6. Cross-feature dependency register

| Caller capability | Owner capability | Contract/event/use case | Data accessed | Allowed? | Evidence/status |
|---|---|---|---|---|---|
| TBD | TBD | TBD | TBD | NOT VERIFIED | Pending source/backend audit |

## 7. Findings and remediation

| Finding ID | Affected capability | Evidence/root cause | Severity | Proposed remediation | Retest evidence | Status |
|---|---|---|---|---|---|---|
| TBD | TBD | No current full independence test evidence recorded in this register | TBD | Complete capability-level audit | Not run | NOT VERIFIED |

For every FAIL, record reproduction, affected owners, severity, safe fix, owner and retest. Never convert a finding to PASS without actual retest.

## 8. Acceptance

Accept independence only when:
- every in-scope logical capability has one canonical owner;
- source classification and target mapping are evidenced;
- imports, calls, data writers, contracts and dependencies are documented;
- sector/record/action permissions are enforced server-side;
- no unresolved critical/high boundary or authorization defect remains;
- failure isolation, forbidden interactions and cross-sector isolation tests pass;
- exceptions are documented and explicitly approved;
- source commit, target commit and backend/environment/date are recorded.

**Current state:** Documentation register only. Application/backend independence is NOT VERIFIED.


## Continuous independence verification

Independence is verified incrementally during each capability's design, implementation and acceptance, not only in a final audit. Follow `docs/CONTINUOUS_EXECUTION_PLAN.md`; record actual owners, imports, calls, data writers, contracts, RLS/permissions and test evidence as each capability advances. Documentation or folder structure alone never proves runtime independence.
