# FEATURE TRACKER

Status legend: NOT STARTED / IN PROGRESS / BLOCKED / IMPLEMENTED / VERIFIED / ACCEPTED.

This tracker records the target capability map. No application feature is claimed implemented or verified by creating these planning documents.

| Area | Capability | Status | Acceptance evidence / notes |
|---|---|---|---|
| Core | Authentication and session | NOT STARTED | Backend and UI session behavior verified |
| Core | Sector access and navigation | NOT STARTED | Only authorized sectors shown and enforced |
| Core | Admin/staff/roles/permissions | NOT STARTED | RLS/RPC and UI tests |
| Core | Notifications and activity logs | NOT STARTED | Events and audit records verified |
| Own Business | Dashboard | IN PROGRESS / SOURCE GATE | Preserve source project's Dashboard acceptance gate; audit before migration |
| Own Business | Products/catalog | NOT STARTED | Existing capability mapped and migrated |
| Own Business | Inventory and stock movements | NOT STARTED | Stock ledger and edge cases verified |
| Own Business | Purchases and costs | NOT STARTED | Source records reconcile |
| Own Business | Orders and customers | NOT STARTED | Do not start dependent work before Dashboard gate passes where required |
| Own Business | Finance and reports | NOT STARTED | Ledger/dashboard reconciliation |
| Supplier | Supplier management and API | NOT STARTED | Existing integration and settings verified |
| Supplier | Product import and pricing | NOT STARTED | Price calculation and mapping verified |
| Supplier | Orders and forwarding | NOT STARTED | Current supplier handoff contract verified |
| Supplier | Profit/remittance/expense ledger | NOT STARTED | COD excluded from MM BAZAAR cash; reconciled |
| Reseller | Reseller profiles and approvals | NOT STARTED | Role and isolation tests |
| Reseller | Base product price and margin | NOT STARTED | Base price immutable to reseller; snapshots persist |
| Reseller | Reseller order submission | NOT STARTED | Reseller submits own customer order |
| Reseller | MM BAZAAR customer collection | NOT STARTED | Collection source and ledger reconciled |
| Reseller | Fulfilment and delivery | BLOCKED | Physical responsibility and courier flow require confirmation |
| Reseller | Reseller payable and settlement | BLOCKED | Settlement timing and deductions require confirmation |
| Cross-sector | Global overview | NOT STARTED | Metrics clearly labelled; no mixed cash claims |
| Cross-sector | Security and audit | NOT STARTED | Backend permission and audit tests |
| Cross-sector | Integration tests | NOT STARTED | User App, Website, APIs and Admin App contracts |

## Completion rule

A module is not complete because a directory, placeholder screen, plan or documentation entry exists. Update status only with implementation evidence. VERIFIED requires actual checks and recorded results. ACCEPTED requires the applicable acceptance criteria to be met.


## Architecture-wide acceptance rules

- Every logical feature, including small capabilities within a larger module, must have an explicit responsibility and boundary.
- Feature-owned UI/state, domain rules, validation, data access, error/loading states, permissions, tests and documentation must be independently maintained where applicable.
- No direct dependency on another feature's private implementation or data access; cross-feature communication uses explicit contracts.
- Changes or failures in one feature must not unintentionally break unrelated features.
- Shared technical infrastructure is reusable, but business rules, state and financial ownership remain with their owning sector/feature.
- Do not split every tiny UI control into a Gradle module; split at genuine capability boundaries.
- All repository work is performed directly on main. No other branch or pull request may be created or used.

## Migration evidence and status rules

The tracker status above describes implementation capability status. Source migration progress must additionally be recorded using these states: NOT AUDITED / AUDITED / MAPPED / READY / MIGRATED / VERIFIED / ACCEPTED / BLOCKED.

For every capability, add or link a record containing:
- stable capability ID and sector/canonical owner;
- source module, files, screen/route and callers;
- existing behavior, actions, validation and state transitions;
- backend tables, views, RPCs, triggers, RLS, APIs and external integrations;
- permissions, data/financial ownership and dependencies;
- target mapping, known gaps and migration notes;
- test/acceptance criteria, regression evidence and verification level.

Do not mark a capability MIGRATED merely because code was copied or a screen was created. VERIFIED requires actual checks and evidence. ACCEPTED requires all applicable acceptance criteria, including preserved behavior, to pass.

## Mandatory migration order

1. Current source Admin App and backend audit.
2. Complete feature inventory and source-to-target mapping.
3. Own Business Dashboard migration, functional/financial checks and regression checks.
4. Dashboard acceptance gate.
5. Only after Dashboard is ACCEPTED, begin dependent Orders work.
6. Continue remaining capabilities in dependency order, then cross-feature/security/integration/financial regression.

The old Admin App is the Existing Functionality Reference Source; this repository's master architecture is the Target Structure. Existing working behavior must be preserved unless a change or retirement is explicitly approved. Before adding a capability, check for an existing canonical implementation to prevent duplication.


## Required source classification and migration tracking

The target feature list is authoritative for required scope. The old Admin App is only the reference source for what currently exists; it is not assumed to contain every target capability.

For every capability and logical sub-capability, record one source classification:
- `EXISTING_AND_WORKING` — proven behavior/code can be reused and migrated.
- `EXISTING_BUT_DEFECTIVE_OR_INCOMPLETE` — safe parts reused; defects corrected and missing behavior completed before acceptance.
- `MISSING_FROM_SOURCE` — required target feature must be newly developed.
- `DUPLICATE_OR_RETIREMENT_REVIEW` — investigate overlap; removal requires explicit approval.

Add to each capability's record: source path/module/screen and callers (or evidence of absence), target sector/owner/path, current behavior, reusable UI/code, defects/gaps, backend tables/views/RPC/RLS/API, permissions, dependencies, financial effects, test cases, regression evidence and unresolved decisions.

Do not classify capabilities without inspecting current source and backend evidence. Do not mark a copied screen as migrated or a planned test as passed. Update statuses only from actual work and observed results. See `docs/FEATURE_MIGRATION_STRATEGY.md` for the complete workflow and acceptance definitions.
