# MASTER ARCHITECTURE — MMBAZAAR FINAL ADMIN APP

Status: Approved target architecture proposal; implementation and migration are not yet verified.

## 1. Product goal

Build one Android Admin App for three distinct MM BAZAAR business sectors. The sectors share platform infrastructure but retain separate workflows, authorization, financial ownership and reporting.

### Business sectors
1. **MM BAZAAR — Own Business:** MM BAZAAR owns the products/inventory and operates the sales flow.
2. **MM BAZAAR — Supplier Business:** supplier-owned products are sold through MM BAZAAR's customer channels under the confirmed supplier workflow.
3. **MM BAZAAR — Reseller Business:** resellers source products/prices from MM BAZAAR, collect customer orders themselves, and submit those orders to MM BAZAAR. MM BAZAAR collects the customer payment. Resellers add their own margin to the MM BAZAAR-provided base price.

## 2. Application entry and navigation

- Authenticate the admin/staff member.
- Resolve their assigned sectors, modules and actions.
- Show only authorized sectors. Super Admin may access all sectors.
- Provide a distinct sector workspace with its own dashboard and navigation.
- Provide a controlled Global Overview for authorized Super Admin users.
- Preserve existing Admin App navigation and features during migration; map them into this target structure only after an audit.

## 3. Logical platform layers

### Core platform
- Authentication and session management
- Admin/staff identity
- Roles and permissions
- Navigation and design system
- Networking and API client
- Error handling and observability
- Notification infrastructure
- Activity/audit logging
- Shared search primitives
- Configuration

### Sector feature domains
- Own Business
- Supplier Business
- Reseller Business

Each domain has its own presentation, domain rules, repositories/data access, permission requirements and financial ownership.

### Integration layer
- Supabase/backend data access
- Existing User App checkout and order integration
- Existing Website checkout and order integration
- Supplier API/import integration
- WhatsApp or supplier-app handoff where already supported
- Courier/delivery and payment integration, subject to current contracts

## 4. Android modular structure (logical target)

Use this as a capability map, not an instruction to blindly create every directory. Preserve and adapt existing Gradle modules after source audit.

```text
app/
core/
  common/
  design/
  navigation/
  network/
  database/
  auth/
  security/
  permission/
  notification/
  logging/
feature/
  authentication/
  shell/
    dashboard/
    sector-picker/
    settings/
  own-business/
    dashboard/
    products/
    inventory/
    purchases/
    orders/
    customers/
    finance/
    expenses/
    reports/
  supplier-business/
    dashboard/
    suppliers/
    products/
    imports/
    orders/
    settlements/
    finance/
    reports/
  reseller-business/
    dashboard/
    resellers/
    products/
    orders/
    customers/
    delivery/
    collections/
    payables/
    settlements/
    finance/
    reports/
  shared/
    search/
    notifications/
    activity/
    reports/
  administration/
    admins/
    staff/
    roles/
    permissions/
data/
  remote/
  local/
  repository/
  mapper/
domain/
  entities/
  contracts/
  usecases/
docs/
```

## 5. Layering

Feature UI -> ViewModel/UI state -> domain use case -> repository contract -> data repository -> backend/API.

- Presentation contains screens, state and UI events.
- Domain contains business concepts, validations and use cases, without Android or transport-specific dependencies.
- Data contains backend/API implementations, DTOs, mapping and persistence.
- Shared modules must not import sector implementation details.
- Sector modules must not write directly into another sector's ledger.

## 6. Own Business capability map

- Dashboard and reports
- Product/catalog management
- Categories, variants, SKU and media
- Inventory, stock movements and valuation
- Purchases and purchase costs
- Orders and fulfilment
- Customers and customer history
- Collections, refunds and adjustments
- Expenses and financial reporting

Ownership: own-business products, inventory, sales, costs, collections and profit belong to the Own Business domain.

## 7. Supplier Business capability map

- Supplier profiles and configuration
- Supplier API integrations and product imports
- Supplier product mapping and price configuration
- Supplier order forwarding and status tracking
- Supplier settlement/remittance records
- Expected/received/pending profit reporting
- Prepaid supplier delivery expense tracking
- Supplier-specific reports

Confirmed supplier flow: customer orders through User App or Website; MM BAZAAR forwards the order to the supplier; MM BAZAAR pays supplier delivery charge upfront; supplier delivers and collects customer payment; supplier retains the agreed product price and remits MM BAZAAR's configured profit/commission. Supplier COD is not MM BAZAAR cash. Keep supplier delivery expense separate from supplier profit and remittance.

## 8. Reseller Business capability map

### Reseller lifecycle
- Reseller application/record, approval and activation
- Profile and contact details
- Status and activity history
- Sector-scoped permissions

### Product and pricing
- Admin publishes eligible MM BAZAAR products to reseller catalog.
- MM BAZAAR supplies a base price.
- Reseller adds their own margin and communicates the final customer price.
- Store the base price and reseller-added margin as order-time snapshots.
- Do not allow a reseller to change the MM BAZAAR base price.
- Product availability and order acceptance must be validated by MM BAZAAR.

### Order and fulfilment
1. Reseller independently finds their customer and collects the order details.
2. Reseller submits the order to MM BAZAAR.
3. MM BAZAAR verifies and accepts/rejects the order.
4. MM BAZAAR administers the order and customer payment collection.
5. Delivery/fulfilment is tracked by MM BAZAAR.
6. Reconcile the MM BAZAAR base-price entitlement and reseller margin after the order reaches the applicable settlement state.

The business owner confirmed that MM BAZAAR collects customer payment. Packaging/courier booking/physical delivery responsibility should be checked against current operating practice before implementing detailed fulfillment automation; do not silently assume a specific courier workflow.

### Reseller financial records
For each order, keep separate fields/ledger references for:
- MM BAZAAR base price
- Reseller-added margin
- Customer-facing order total
- Customer amount collected by MM BAZAAR
- Delivery charge and other separately defined charges
- Refund/return/discount adjustments
- Amount due to MM BAZAAR
- Amount payable to reseller
- Settlement state and settlement history

Illustrative example only: base price 500, reseller margin 100, customer price 600. Before separately defined delivery/discount/refund adjustments, 500 is attributable to MM BAZAAR and 100 is the reseller margin. Do not assume the margin becomes payable before successful collection and the applicable return/refund window or business settlement policy is known. The exact settlement timing and deductions remain to be confirmed.

## 9. Financial architecture

Maintain separate sector ledgers and source ownership:
- Own Business Ledger
- Supplier Business Ledger
- Reseller Business Ledger

Every financial event must have an owner, source reference, currency, amount, effective timestamp, status and audit trail. Use immutable posted records with reversal/adjustment entries. Prevent duplicate processing with idempotency keys. Use server-side authoritative calculations and validation.

A Global Overview may aggregate clearly labelled operational metrics, but must not merge unlike cash flows or imply that supplier COD or reseller margin is MM BAZAAR sales revenue.

## 10. Permissions

Three levels:
1. Sector access.
2. Module access.
3. Action permission (view, create, edit, approve, confirm, refund, collect, settle, export, etc.).

Enforce access in backend RLS/RPC/API and UI. UI hiding is not security. Scope reseller data by reseller identity; one reseller must not access another reseller's private records.

## 11. Data and integration boundaries

Before designing migrations, inspect current schema, tables, views, functions/RPCs, triggers, RLS policies, indexes, generated types and app contracts. Prefer reusing stable canonical data structures. Do not create duplicate product/order/customer sources.

Preserve current User App and Website checkout contracts unless a separately approved change is required. Supplier integrations must remain isolated from public customer response payloads. Never expose supplier purchase price, supplier identifiers or internal margin fields to public clients unless explicitly approved and safe.

## 12. Dashboards and reports

Each sector has its own dashboard. Global Overview is an authorized cross-sector operational view with clear sector labels. Dashboard totals must reconcile to canonical source records and ledger entries. Display definitions and date/timezone rules should be explicit.

## 13. Reliability and security

- Backend-enforced authorization and validation
- Secure session/token handling
- No secrets in source control
- Input validation and safe error handling
- Idempotent order/payment/refund/settlement operations
- Audit logs for privileged and financial actions
- Database backup and recovery strategy
- Observability without logging secrets or sensitive customer data
- Tests for domain rules, repository behavior, permission boundaries and integration contracts

## 14. Migration principles

1. Audit source Admin App and backend.
2. Inventory all modules, routes, features, dependencies and current status.
3. Map existing features to target capabilities.
4. Migrate without losing behavior.
5. Preserve current Dashboard phase and its acceptance gates; do not begin dependent Orders work if the existing project guide says Dashboard acceptance is pending.
6. Migrate own and supplier workflows against verified current contracts.
7. Implement reseller workflows only against confirmed rules and explicit unresolved decisions.
8. Validate financial calculations against source records.
9. Test permissions and cross-sector isolation.
10. Update project documents with evidence.

## 15. Definition of done

A feature is complete only when its requirements, UI, domain logic, data integration, permission enforcement, error states, tests and documentation are implemented and verified. A screen or placeholder alone is not complete. Do not mark build/test/runtime verification without actually running it.


## 16. Feature-level independence (mandatory)

Independence applies to **every feature and every small logical capability**, not only to the three business sectors or their large modules. Every feature must have a clearly bounded responsibility and be independently understandable, testable and changeable.

For each feature/capability, maintain its own responsibility for:
- UI/screen and navigation entry where applicable;
- ViewModel, state, events and lifecycle behavior;
- domain rules, use cases and validation;
- repository contract and feature-owned data access;
- loading, empty, success and error states;
- sector/module/action permission checks;
- tests for its rules and boundary behavior;
- relevant documentation and acceptance criteria.

Mandatory isolation rules:
1. Changing, replacing, disabling or fixing one feature must not unintentionally break an unrelated feature.
2. A failure in one feature must be contained and must not take down unrelated workflows.
3. A feature must not directly depend on another feature's private implementation, internal state, database details or repository implementation.
4. Cross-feature communication must use explicit, narrow and documented contracts, interfaces, events or approved use cases.
5. A feature must not bypass another feature's ownership by writing directly to its data. Use the owning feature's public contract.
6. Each feature owns its validation, permission requirements and business rules. Shared technical utilities do not replace feature-level authorization or validation.
7. Features should be independently testable and, where practical, replaceable without rewriting unrelated features.
8. Split a growing feature into smaller capabilities when a genuine responsibility boundary exists.
9. Do not create a separate Gradle module for every button, field or tiny UI widget. Independence is based on logical responsibility, not arbitrary module count.
10. Shared technical infrastructure such as authentication primitives, network clients, logging, design tokens and common UI components may be reused. Business rules, business state, financial ownership and sector ledgers must not be merged into generic shared logic.
11. Shared code must remain business-neutral. Sector-specific decisions belong to the owning feature/domain.
12. Test feature boundaries, including unauthorized access and failure isolation.

These rules apply recursively to Own Business, Supplier Business, Reseller Business, administration and shared capabilities. No feature is exempt because it is small.

## 17. Repository branch policy (mandatory)

- All repository work must be performed directly on the existing **main** branch.
- Do not create, switch to or push to any other branch.
- Do not create feature, fix, test, migration, release or temporary branches.
- Do not create pull requests as a substitute for direct main-branch work.
- Before every write, confirm the target is main and fetch the latest file content/blob SHA.
- If a tool or workflow attempts to create or use another branch, stop and do not proceed.
- This restriction can be changed only by the business owner explicitly instructing otherwise.
