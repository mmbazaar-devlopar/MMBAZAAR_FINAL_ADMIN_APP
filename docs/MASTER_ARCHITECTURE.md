# MASTER ARCHITECTURE — MMBAZAAR FINAL ADMIN APP

**Document role:** Authoritative target architecture for the final Android Admin App.  
**Implementation status:** Architecture specification only. The current application source, backend implementation and migration are not yet verified against this target.

## 1. Purpose, scope and architectural outcomes

The Admin App is one Android application that operates three distinct MM BAZAAR business sectors:

1. **Own Business:** MM BAZAAR owns products and inventory and operates its own sales, fulfilment and financial flow.
2. **Supplier Business:** supplier-owned products are sold through MM BAZAAR customer channels under the confirmed supplier workflow.
3. **Reseller Business:** resellers independently collect orders from their own customers and submit them to MM BAZAAR. MM BAZAAR collects customer payment. MM BAZAAR supplies a fixed base price and the reseller adds a separate margin.

The architecture must provide:
- clear business and data ownership;
- feature-level independence down to each small logical capability;
- controlled, explicit communication between features;
- separate sector permissions, workflows, ledgers and reporting;
- reliable integration with the existing User App, Website, backend and supplier services;
- preservation of existing Admin App behavior during migration;
- testable boundaries and observable failures.

This is a **single Android application architecture**. Feature independence means bounded responsibility, controlled dependencies, independently testable behavior and reasonable fault containment. It does not promise separate operating-system processes, independent deployment or immunity from shared Android-process, device, backend or infrastructure failures.

## 2. Architecture principles and non-goals

### 2.1 Mandatory principles

1. **Business ownership first:** a feature and its data belong to an explicitly identified business domain.
2. **Feature independence:** every logical capability owns its implementation responsibilities and exposes only a narrow public contract.
3. **One-way dependencies:** dependencies point toward stable abstractions and shared technical foundations, never toward another feature's private implementation.
4. **Backend authority:** the backend is authoritative for authorization, persisted business state and money-affecting calculations.
5. **No silent business assumptions:** confirmed rules in `docs/BUSINESS_RULES.md` are binding; unresolved decisions remain open.
6. **Preserve before refactor:** existing working behavior and integration contracts must be audited and preserved before architectural migration.
7. **Evidence-based structure:** package and Gradle boundaries follow real responsibilities and existing project constraints, not diagrams alone.
8. **Failure containment:** feature errors should be handled at the feature boundary and should not unnecessarily disable unrelated workflows.
9. **Traceability:** privileged actions, financial events, state transitions and integration failures must be auditable.
10. **No duplicate source of truth:** reuse canonical backend records and contracts rather than creating parallel versions of products, customers, orders or balances.

### 2.2 Non-goals

- Do not create a Gradle module for every screen control, field or tiny widget.
- Do not duplicate common infrastructure separately in every feature.
- Do not combine sector-specific business logic into a generic shared business layer.
- Do not create tables, RPCs, APIs, services or folders merely because they appear in this document.
- Do not claim feature-level independence means separate deployment or total fault isolation.
- Do not redesign a working feature solely to make the code resemble the proposed structure.

## 3. Business domains and ownership boundaries

### 3.1 Own Business

Own Business owns its product catalogue, inventory, stock movements, purchases and costs, sales, customer collections, refunds/adjustments, delivery costs and profit.

Own Business features may reuse neutral platform services, but must not read or mutate Supplier or Reseller ledgers as if those records were their own.

### 3.2 Supplier Business

Confirmed supplier flow:

1. Supplier products are imported through supplier APIs.
2. Customers place orders through the MM BAZAAR User App or Website.
3. MM BAZAAR forwards orders to the supplier through WhatsApp or the supplier app, according to the existing supported workflow.
4. MM BAZAAR prepays the supplier delivery charge.
5. Supplier delivers and collects customer payment.
6. Supplier retains the agreed product price and remits MM BAZAAR's configured profit/commission through supported channels such as bKash, Nagad or cash.

Ownership and accounting boundaries:
- Supplier-collected COD is not MM BAZAAR cash.
- Supplier product price, MM BAZAAR profit/commission, supplier receivable/remittance and prepaid delivery expense remain separately identifiable.
- The configured profit calculation basis must be verified against current source integration and backend behavior before any formula is changed.
- Supplier API credentials and internal wholesale/financial fields must not leak into public client payloads.

### 3.3 Reseller Business

Confirmed reseller flow:
1. A reseller independently collects an order from their own customer.
2. The reseller submits the order to MM BAZAAR.
3. MM BAZAAR validates and administers the order.
4. MM BAZAAR collects the customer payment.
5. The order retains the MM BAZAAR base price and reseller-added margin as separate order-time snapshots.

Pricing:
- MM BAZAAR controls the fixed base/supply price.
- The reseller adds their own margin.
- Customer-facing price is base price plus reseller margin, subject to separately approved delivery, discount and adjustment rules.
- A reseller cannot change the MM BAZAAR base price.
- Example only: BDT 500 base price + BDT 100 margin = BDT 600 before other charges or adjustments. This is not a final settlement formula.

Reseller financial records must distinguish:
- base-price entitlement of MM BAZAAR;
- reseller margin;
- customer-facing total;
- amount collected by MM BAZAAR;
- delivery and other separately defined charges;
- refunds, returns, discounts and adjustments;
- reseller payable and settlement history.

Do not assume when margin becomes payable or what deductions apply until the business owner confirms settlement policy. Packing, courier booking, delivery failure and return pickup responsibilities are also open and must not be silently assigned.

### 3.4 Cross-sector overview

An authorized Global Overview may show labelled metrics from all sectors. It must not combine unlike cash flows or imply that supplier COD or reseller margin is MM BAZAAR sales revenue. Every metric must retain its sector, source and definition.

## 4. Logical system architecture

The application is organized into four responsibility areas:

### 4.1 Android application shell
- application startup and dependency composition;
- authentication entry and session routing;
- authorized sector selection;
- top-level navigation and deep-link routing;
- global error presentation and app lifecycle coordination.

The shell coordinates features. It must not become the owner of sector business rules or feature-specific persistence.

### 4.2 Shared technical platform
- common types and result/error primitives;
- design system and reusable neutral UI components;
- navigation primitives;
- network client and transport configuration;
- local persistence primitives where justified;
- authentication/session primitives;
- security and permission evaluation helpers;
- notification delivery infrastructure;
- logging, audit transport and observability;
- configuration and environment handling.

Shared platform code must remain business-neutral. It may provide mechanisms, not decide sector-specific business policy.

### 4.3 Business and administration features
- Own Business capabilities;
- Supplier Business capabilities;
- Reseller Business capabilities;
- administration capabilities such as staff, roles and permissions;
- shared operational capabilities such as search, activity and notifications.

Each feature has its own bounded responsibility and public contract.

### 4.4 Integration adapters
- backend/Supabase or currently adopted backend services;
- User App order and checkout contracts;
- Website order and checkout contracts;
- supplier API and order handoff adapters;
- payment, courier or messaging integrations where verified and approved.

Adapters translate external contracts into internal feature contracts. External DTOs must not spread through unrelated feature implementations.

## 5. Feature independence and internal structure

### 5.1 Definition of a feature

A feature is the smallest **logical capability** with a distinct responsibility, rules, state or lifecycle. Examples include product search, stock adjustment, supplier import mapping, reseller approval, order submission, refund review or settlement reconciliation.

A feature is not necessarily a separate Gradle module. A small capability may be a package within a larger module when that is the safest boundary for the current codebase.

### 5.2 Feature ownership checklist

Each feature must own, as applicable:
- its screen/UI and navigation destination;
- ViewModel, state, events and lifecycle handling;
- domain entities, business rules, use cases and validation;
- repository interface and feature-owned data access;
- loading, empty, success and error states;
- sector, module and action permission requirements;
- tests for its rules and boundary behavior;
- documentation and acceptance criteria.

Ownership does not require duplicating neutral technical infrastructure. It does require keeping the feature's business decisions and state inside its boundary.

### 5.3 Isolation rules

1. A change, defect, replacement or disablement in one feature must not unintentionally break an unrelated feature.
2. A feature must not import another feature's private classes, ViewModels, internal state, repository implementation or database details.
3. Cross-feature communication uses explicit, narrow, documented interfaces, typed commands/results, approved use cases or events.
4. A feature must not bypass the owner of data by writing directly to another feature's store or tables.
5. The owning feature validates its inputs and enforces its business rules. Shared validation helpers do not replace domain validation.
6. Feature permissions must be checked at the relevant action boundary, not merely by hiding UI controls.
7. Each feature must be independently testable. Replacement without unrelated rewrites should be possible where practical.
8. A growing feature should be split when a genuine responsibility, data ownership or lifecycle boundary appears.
9. Do not fragment the project into a Gradle module for every button, field or widget.
10. Shared technical failures may affect multiple features, but feature-specific failures must be contained and surfaced without crashing unrelated workflows where practical.
11. Test both allowed and forbidden interactions across feature boundaries.
12. Do not create circular dependencies between features.

### 5.4 Feature internal layers

Where compatible with the existing project, use:

- **Presentation:** screens, UI state, events, ViewModels and presentation mapping.
- **Domain:** business entities, rules, validation, use cases and repository contracts. Avoid Android and transport-specific dependencies.
- **Data:** repository implementations, backend/API DTOs, mapping and persistence adapters.

Dependency direction:

`Presentation -> Domain <- Data`

Presentation invokes domain use cases. Data implements domain repository contracts. Domain must not depend on presentation or concrete data implementations.

### 5.5 Public feature contracts

A feature's public API should expose only what callers need:
- stable request/response models;
- narrow interfaces or use cases;
- documented events when asynchronous notification is required;
- explicit error/result types;
- authorization expectations.

Do not expose internal database entities, mutable state holders, implementation classes or transport DTOs as cross-feature APIs. Changes to public contracts require caller impact analysis and contract tests.

## 6. Dependency architecture

### 6.1 Allowed dependency direction

- App shell may depend on feature entry points and shared platform composition.
- Features may depend on shared technical platform abstractions.
- A feature may call another feature only through that feature's published contract and only where the business workflow requires it.
- Data adapters implement contracts owned by their relevant feature/domain.
- Shared platform modules must not depend on business feature modules.
- Business features must not depend on app-shell internals.

### 6.2 Prohibited dependencies

- Feature A importing Feature B's private implementation.
- One sector accessing another sector's private repository or ledger tables.
- Shared code importing a sector module to make a business decision.
- UI directly invoking database writes that bypass domain validation and ownership.
- Circular feature dependencies.
- External API DTOs used as the application's canonical domain model.

### 6.3 Gradle and package boundaries

The actual module graph must be based on an audit of existing Gradle settings, build files, dependency versions and source packages. Reuse stable existing modules where appropriate. A logical feature may remain a package until independent build/test boundaries justify a Gradle module.

A possible capability map is:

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
  administration/
    admins/
    staff/
    roles/
    permissions/
  shared/
    search/
    notifications/
    activity/
    reports/
data/
domain/
docs/
```

This is a logical capability map, not a mandatory directory creation list or a verified description of the current repository.

## 7. Data architecture and ownership

### 7.1 Canonical data

The backend is authoritative for persisted shared business data and money-affecting state. The app may cache data for performance and offline presentation, but local cache must not silently become an alternate authority for orders, payments, inventory, permissions or settlements.

Before schema work, inspect current tables, views, functions/RPCs, triggers, RLS policies, indexes, generated types, migrations and all relevant client contracts. Reuse or extend canonical structures when justified. Create new structures only when an evidenced requirement cannot be safely met by existing structures.

### 7.2 Data ownership

Every persisted business record must have a clear owning domain, access policy and lifecycle. Shared identifiers or references do not transfer ownership. Cross-domain reads must be limited to approved contracts or projections. Cross-domain writes must go through the owning domain's supported operation.

### 7.3 Data mapping

Keep external DTOs, database rows and domain models distinct where their semantics differ. Use explicit mapping at adapter boundaries. Do not expose database schema details to presentation layers.

### 7.4 Historical integrity

For accepted orders and financial records, preserve the relevant order-time price, margin, rate and other business snapshots. Later catalogue or configuration changes must not rewrite historical economics. Posted financial history must be corrected through traceable reversal or adjustment records, not destructive edits.

## 8. Business logic and financial architecture

### 8.1 Sector-specific logic

Own, Supplier and Reseller calculations belong to their respective domains. Similar-looking fields do not prove that formulas or meanings are interchangeable. Shared money, date or formatting utilities may be reused, but business calculations remain in the owning domain and are validated against authoritative rules.

### 8.2 Ledger boundaries

Maintain separately identifiable records/ledgers for:
- Own Business;
- Supplier Business;
- Reseller Business.

Every financial event should have a source reference, owning sector/domain, amount and currency, effective time, status, actor where applicable, and audit trail.

### 8.3 Financial invariants

- Supplier COD is not MM BAZAAR cash.
- Supplier profit/remittance/receivable and prepaid delivery expense remain distinct.
- Reseller margin is not MM BAZAAR revenue.
- MM BAZAAR customer collection, base-price entitlement and reseller payable remain distinct.
- No duplicate payment, refund or settlement posting.
- Use server-side validation and idempotency for money-affecting operations.
- Use reversal/adjustment records for posted history.
- Do not change formulas without source evidence and business-owner approval.

### 8.4 Dashboard and reporting calculations

Dashboard values must be traceable to canonical source records and the relevant sector ledger. Define the metric, source, status inclusion, date range and timezone. Reconcile totals before marking a dashboard or finance feature accepted. A cross-sector overview must label the sector and must not imply unlike values are equivalent.

## 9. Authentication, authorization and privacy

### 9.1 Permission model

Authorization is evaluated across:
1. **Sector:** whether the user can enter a business sector.
2. **Module:** whether the user can access a capability group.
3. **Action:** whether the user can view, create, edit, approve, confirm, refund, collect, settle, export or perform another defined operation.

### 9.2 Enforcement

- Enforce authorization in backend RLS, RPC/API handlers and relevant server operations.
- Apply UI gating for usability, but never treat UI visibility as security.
- Use least privilege and deny by default where access is not established.
- Scope reseller data to the authenticated reseller identity. A reseller must not access another reseller's private profile, customer or order data.
- Validate role changes and privileged actions server-side.
- Record sensitive administrative and financial actions in an audit trail.

### 9.3 Privacy and secrets

Collect only data required for the approved workflow. Do not expose customer or supplier information to unauthorized users. Never commit credentials, service-role keys, passwords, tokens or private customer data. Do not place secrets in logs, crash reports or analytics payloads.

## 10. Navigation, state and user experience

- Authenticate before exposing protected workspaces.
- Resolve authorized sectors, modules and actions from trusted session/permission data.
- Show only authorized sector entry points while retaining backend enforcement.
- Keep each sector workspace and navigation context distinct.
- Global Overview is available only to explicitly authorized roles.
- A feature owns its loading, empty, success, validation and error states.
- Navigation must not become a backdoor around permission checks.
- Preserve existing routes and user workflows during migration until their replacements are verified.
- Avoid global mutable state for feature-specific business data.

## 11. Integration architecture

### 11.1 User App and Website

Preserve existing checkout, order submission, product visibility and response contracts unless an approved change is necessary. Audit current source code and backend behavior before modifying shared contracts. Admin-only fields such as supplier wholesale price and internal margins must not leak into public responses.

### 11.2 Supplier services

Supplier APIs and handoff methods must be isolated behind supplier integration adapters. Handle authentication, rate limits, retries, mapping, duplicate imports and supplier-specific errors within that boundary. Preserve the currently supported WhatsApp or supplier-app workflow until source audit establishes the actual contract.

### 11.3 Payment, courier and messaging

Integrate only services and workflows confirmed by current implementation or business-owner approval. Keep provider-specific request/response models inside adapters. Do not invent courier responsibility, payment timing, payout automation or settlement policy.

### 11.4 Contract compatibility

For every external integration, document:
- owner and purpose;
- request/response contract and version;
- authentication and permission requirements;
- idempotency and retry behavior;
- error mapping and timeout behavior;
- data classification;
- compatibility and migration plan;
- contract tests.

## 12. Reliability, failure isolation and observability

- Catch and map feature-level failures at the feature boundary.
- Provide actionable error states without exposing secrets or internal stack traces to users.
- Use bounded retries only for safe, retryable operations. Money-affecting and order-submission operations require idempotency.
- Prevent one failed feature request from blocking unrelated navigation or feature state.
- Handle offline, timeout, expired-session and permission-denied states explicitly.
- Avoid unbounded background work and uncontrolled duplicate submissions.
- Record operational events with correlation identifiers where practical.
- Log enough for diagnosis while excluding credentials and unnecessary personal data.
- Define recovery and reconciliation procedures for partial integration failures.

Feature-level isolation cannot eliminate failures in shared Android process resources, device connectivity, shared platform modules or backend infrastructure. Those common dependencies require their own resilience and monitoring.

## 13. Testing architecture

Testing must validate both feature behavior and the boundaries between features.

### 13.1 Domain tests
- business calculations and validation;
- state transitions and status rules;
- financial invariants and historical snapshots;
- edge cases, reversals and duplicate requests.

### 13.2 Feature and presentation tests
- ViewModel/state transitions;
- loading, empty, success and failure states;
- navigation and action availability;
- validation feedback and lifecycle behavior.

### 13.3 Data and contract tests
- repository mapping and error handling;
- backend RPC/API contracts;
- schema and RLS behavior;
- idempotency and retry semantics;
- User App, Website and supplier integration compatibility.

### 13.4 Boundary and security tests
- forbidden cross-feature imports/dependencies;
- unauthorized sector/module/action access;
- reseller-to-reseller data isolation;
- prevention of cross-sector ledger writes;
- feature failure not unintentionally disabling unrelated workflows.

### 13.5 Verification levels

Report separately whether work was inspected, implemented, compiled, unit-tested, integration-tested or runtime-verified. A placeholder or documentation entry is not implementation evidence. Do not claim a test passed unless it was actually run.

## 14. Migration and change management

Migration must be incremental and evidence-based:

1. Fetch and inspect the current source Admin App and destination repository on their approved main branches.
2. Audit current Gradle modules, packages, routes, screens, navigation, dependencies, build conventions and feature behavior.
3. Audit backend schema, RLS, RPCs, triggers, views, generated types and relevant integrations.
4. Audit User App and Website contracts where Admin changes could affect them.
5. Build a feature inventory and map every existing capability to its target owner and acceptance criteria.
6. Record dependencies, callers, data ownership and permission boundaries before moving a feature.
7. Preserve working behavior and current acceptance gates. In particular, preserve the source project's Dashboard gate and do not begin dependent Orders work before the required Dashboard acceptance.
8. Migrate a bounded feature, adapt only necessary contracts, and test it before proceeding.
9. Implement reseller features only against confirmed business rules; keep unresolved fulfillment and settlement decisions blocked.
10. Reconcile financial calculations and dashboard values against authoritative records.
11. Update tracker and status documents with actual evidence.

Never use architecture migration as justification to remove, hide, rename or silently replace a working capability. Do not refactor unrelated features as collateral work.

## 15. Architecture decision and documentation governance

- `docs/BUSINESS_RULES.md` governs confirmed business workflows and financial ownership.
- `PROJECT_GUIDE.md` governs mandatory engineering conduct, repository restrictions and verification honesty.
- This document defines target architecture and technical boundaries.
- `FEATURE_TRACKER.md` records feature status and acceptance evidence.
- `PROJECT_STATUS.md` records current implementation state and blockers.

If these documents conflict, stop and report the conflict. Do not invent a resolution. Confirmed business rules override architectural assumptions. A target architecture does not authorize an unapproved business or schema change.

Record material architecture decisions with the reason, alternatives considered, affected contracts, migration impact and approval where required. Keep documentation aligned when decisions change.

## 16. Definition of done

A feature is complete only when all applicable items are evidenced:
- responsibility and public contract are documented;
- UI and state behavior are implemented;
- domain rules and validation are implemented;
- owned data access and backend authorization are correct;
- feature permissions are enforced;
- loading, empty, success and error states are handled;
- no forbidden private cross-feature dependency exists;
- relevant domain, feature, contract, security and boundary tests pass;
- integration and financial records reconcile where applicable;
- documentation, tracker and project status are updated;
- verification level is stated accurately.

A screen, folder, placeholder, proposed design or untested code is not a completed feature.

## 17. Repository execution constraints

The following repository rules are mandatory and are also defined in `PROJECT_GUIDE.md`:

- All repository work is performed directly on the existing `main` branch.
- Do not create, switch to, push to or work on any other branch, including feature, fix, test, migration, release, temporary or backup branches.
- Do not create pull requests.
- Before every write, fetch the latest file content and blob SHA, explicitly target `main`, and use the latest SHA.
- If a tool cannot guarantee a write to `main`, stop without writing.
- Do not build or trigger an APK unless the business owner explicitly requests it.
- Do not add GitHub Actions workflows. The project permits exactly one workflow: Admin App Low Device APK Build.
- Never force-push, rewrite history or overwrite user work.
- Only an explicit instruction from the business owner may change these restrictions.

## 18. Existing functionality reference and target-structure rule

The old Admin App repository (`mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`, `main`) is the Existing Functionality Reference Source. This document is the Target Structure.

Migration must preserve approved existing behavior while adapting implementation to the target architecture. The old code is not copied blindly, and the target architecture is not used as a reason to discard existing capabilities. Every existing capability must be inventoried and mapped to a target owner, or explicitly recorded as a documented duplicate, obsolete item or approved retirement. Uncertain cases remain unresolved until evidence and business-owner approval exist.

The source app's current behavior, current backend implementation and confirmed business rules must be compared. Where they conflict, capture the evidence and stop the affected change rather than silently selecting a behavior.

## 19. Capability-level migration evidence

For each logical capability, maintain:
- stable capability ID, sector owner and canonical target owner;
- source module/files, screen/route, callers and user-visible behavior;
- state transitions, validation, actions, filters, menus and error/empty/loading states;
- backend schema, RLS, RPCs, triggers, views, API contracts and external integrations;
- data ownership, permission checks, financial effects and dependencies;
- target mapping, migration notes and compatibility impact;
- test cases, regression evidence, verification level and unresolved gaps.

Migration state must be explicit: NOT AUDITED, AUDITED, MAPPED, READY, MIGRATED, VERIFIED, ACCEPTED or BLOCKED. A folder, placeholder, copied screen or proposed architecture is not migration evidence.

## 20. Canonical ownership and duplicate prevention

Every capability, screen, workflow and persisted business concept must have one documented canonical owner. Other features may consume it only through a documented contract or read model appropriate to their permissions. Do not create parallel screens, calculations, tables, ledgers, settings or status sources for the same responsibility. Before adding a capability, search the source app, destination and backend for an existing implementation or equivalent contract. If overlap exists, reuse or explicitly resolve it rather than creating a second source of truth.

Independence applies to the complete action surface, not merely the parent screen: tabs, filters, menu items, buttons, dialogs, background jobs, state transitions, data writes and permission checks must remain within the owning feature or cross a documented contract. Audit actual dependency and data flow; folder names alone do not prove independence.

## 21. Migration gates

- Audit the current source Admin App and backend before implementation.
- Map all existing capabilities and their dependencies before moving code.
- Dashboard is the first acceptance gate. Dependent Orders work must not begin until Dashboard is ACCEPTED with recorded functional, financial and regression evidence.
- Migrate one bounded capability at a time and verify behavior against the source reference.
- Treat backend schema, RLS, RPCs, triggers and integration contracts as part of the same capability's migration.
- Verify deployed database state; a migration file in a repository is not proof that it has run.
- Finish with cross-feature, cross-sector, security, integration and financial reconciliation checks.
- Never silently remove or weaken existing functionality. Retirement or material behavior changes require explicit approval.


## 22. Source reuse and target-scope completeness

The old Admin App is a reference for existing implementation, not the complete feature specification. This architecture and the approved target feature plan define the required final scope. A capability absent from the old app remains required if it is present in the target plan.

For every logical capability, classify its source state as:
- **EXISTING_AND_WORKING:** reuse proven UI, components, navigation, logic and tests where compatible; avoid unnecessary rewrites.
- **EXISTING_BUT_DEFECTIVE_OR_INCOMPLETE:** preserve safe parts, correct the defect or complete the gap, then migrate with regression evidence.
- **MISSING_FROM_SOURCE:** design and build the required capability under its target sector and canonical owner.
- **DUPLICATE_OR_RETIREMENT_REVIEW:** resolve overlap only with evidence; do not remove a capability without explicit owner approval.

The three-sector target remains one Android app with separately owned MM BAZAAR (Own Business), MM BAZAAR (Supplier) and MM BAZAAR (Reseller) workspaces. Existing Own Business and Supplier UI/code should be reused when demonstrably sound; target-required missing features must be newly developed. Reseller requirements must be implemented from confirmed business rules, with unresolved settlement/fulfillment rules left open.

Use the mandatory capability workflow and evidence fields in `docs/FEATURE_MIGRATION_STRATEGY.md`. No code copy, folder creation, placeholder or architecture diagram counts as a migrated or accepted capability.
