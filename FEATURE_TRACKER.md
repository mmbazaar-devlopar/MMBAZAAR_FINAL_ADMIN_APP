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
