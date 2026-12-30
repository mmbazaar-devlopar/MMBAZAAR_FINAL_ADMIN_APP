# MASTER ARCHITECTURE — MM BAZAAR FINAL ADMIN APP

**Document role:** Authoritative Final Target Structure and technical architecture.  
**Implementation status:** Android scaffold, Supabase Auth adapter, Android Keystore session storage, application composition root, sign-in entry UI, and partial Own Products/Inventory/Purchases source components exist. Business feature integration, server-side authorization remediation, Gradle compilation and runtime verification remain pending.  
**Product shape:** One Android Admin App with three separately governed business sectors.

## 1. Target scope and authority

The target app contains:
1. **MM BAZAAR** — Own Business.
2. **MM BAZAAR (Supplier)** — Supplier Business.
3. **MM BAZAAR (Reseller)** — Reseller Business.

The old Admin App is the Existing Functionality Reference Source, not the complete feature specification. This architecture and approved target feature plan define required scope. Every existing capability must be audited and mapped. Every target-required capability missing from source must still be developed. Existing working capabilities must be preserved and reused when safe; defective/incomplete capabilities must be corrected and completed before acceptance.

This is a single Android application. Feature independence means bounded ownership, controlled dependencies, independently testable behavior and reasonable failure containment, not separate OS processes or independent deployment.

## 2. Architecture principles

1. Business ownership and data authority are explicit.
2. Every logical capability has one canonical owner.
3. Dependencies point to stable abstractions and neutral platform foundations.
4. Backend is authoritative for authorization, persisted shared business state and money-affecting calculations.
5. Confirmed rules in `docs/BUSINESS_RULES.md` are binding; unresolved decisions remain open.
6. Preserve approved existing behavior; do not carry forward known defects.
7. Reuse proven code and avoid unnecessary rewrites.
8. Build target-required missing capabilities; source absence is not scope removal.
9. Failure is handled at feature boundaries and must not unnecessarily disable unrelated workflows.
10. Financial events and privileged actions are traceable.
11. Canonical records/contracts are reused; duplicate sources of truth are prohibited.
12. Actual Gradle/package boundaries follow repository evidence, not diagrams alone.

### Non-goals
- No Gradle module for every button, field or widget.
- No duplicate technical infrastructure without a need.
- No shared generic business layer that merges sector-specific rules.
- No table, RPC, API, service or folder created merely because a diagram shows it.
- No redesign of a working feature solely for stylistic uniformity.

## 3. Business domains and ownership

### 3.0 Strict sector independence — binding owner decision (2026-12-29)

Each of the three sectors is a complete, separate business workspace. Separation covers dashboards, products/catalogues, orders, customers, operations, reports, finance, collections/payables/settlements, expenses/costs, refunds/adjustments, settings, data access, domain rules, screen state, navigation and permissions wherever applicable. A sector must not borrow another sector's business feature implementation or show its records as its own.

Only business-neutral technical foundations may be shared: app shell, authentication/session plumbing, design system, generic UI primitives, transport utilities, logging and other neutral infrastructure. Shared code must contain no cross-sector business decisions.

Each sector must have its own dashboard and sector-owned feature entry points/contracts. Backend isolation must be enforced through verified ownership fields, RLS/authorization and guarded operations. UI-only filtering is insufficient. Global/unclassified records cannot be assumed to belong to Own Business. A separately authorized Global Overview, if present, is additional to and never replaces the three sector dashboards.

If a capability does not apply to a sector, declare it not applicable rather than silently sharing another sector's screen or workflow. Existing cross-sector shared business screens/repositories must be separated before the affected feature is accepted as complete.

## 3.1 MM BAZAAR — Own Business
Own Business owns its catalogue, inventory, stock movements, purchases/costs, sales, customer collections, refunds/adjustments, delivery costs and profit. It must not treat Supplier or Reseller ledgers as its own.

### 3.2 MM BAZAAR (Supplier)
Supplier products are imported through supplier APIs. Customers order through User App/Website. MM BAZAAR forwards orders using the verified existing supplier handoff and prepays delivery charge where required. Supplier delivers, collects customer COD, retains agreed product price and remits MM BAZAAR's agreed commission.

Boundaries:
- Supplier COD is never MM BAZAAR Cash Received or Revenue.
- Supplier product price, Earned Profit, Supplier Receivable, actual remittance/Cash Received, prepaid delivery expense and adjustments are distinct.
- Earned Profit is recognized only after Delivered status and confirmation that the configured/agreed commission is due.
- Actual remittance reduces the reconciled receivable; it is not new profit.
- Commission rate/basis must be verified for each supplier arrangement. Do not infer a universal formula.
- Refund, return, cancellation-after-delivery, dispute and adjustment behavior follows verified contracts and explicit rules; undefined cases remain blocked.

### 3.3 MM BAZAAR (Reseller)
Reseller independently collects customer orders and submits them to MM BAZAAR. MM BAZAAR collects customer payment. MM BAZAAR controls a fixed base price; reseller adds their margin. Base price and margin are stored as order-time snapshots. Reseller cannot modify base price.

Keep base-price entitlement, reseller margin/payable, customer-facing total, MM BAZAAR customer collection, delivery charges, refunds and adjustments distinct. Do not assume reseller settlement timing/deductions, refund allocation, delivery responsibility, packing/courier, delivery failure or return pickup policy. The illustrative base 500 + margin 100 = customer price 600 is not a final settlement formula.

### 3.4 Cross-sector overview
An authorized Global Overview may present labelled projections from all sectors. It must preserve sector, source, date basis and metric definition. It must not combine unlike cash flows or imply Supplier COD or Reseller margin is MM BAZAAR sales revenue.

## 4. System responsibility areas

### 4.1 Android app shell
Startup, dependency composition, authentication entry/session routing, authorized sector selection, top-level navigation, deep links, lifecycle coordination and global error presentation. The shell does not own sector business rules or feature persistence.

### 4.2 Shared technical platform
Business-neutral common types, result/error primitives, design system, neutral UI components, navigation primitives, network transport, justified local persistence, auth/session mechanisms, permission evaluation helpers, notification delivery, logging/audit transport, observability and environment configuration. Shared code supplies mechanisms, not sector policy.

### 4.3 Business and administration features
Own, Supplier and Reseller capabilities; administration (admins, staff, roles, permissions); and shared operational capabilities (search, notifications, activity). Every capability has a canonical owner and narrow public contract.

### 4.4 Integration adapters
Supabase/current backend; User App and Website checkout/order contracts; supplier API and handoff; payment, courier and messaging integrations only where verified and approved. Adapters translate external contracts; external DTOs do not become canonical domain models.

## 5. Capability boundaries and independence

A feature is the smallest logical capability with a distinct responsibility, rules, state or lifecycle. Examples include product search, stock adjustment, supplier import mapping, reseller approval, order submission, refund review and settlement reconciliation. A capability may be a package within a module; it need not always be a separate Gradle module.

Each feature owns as applicable:
- screen/UI and navigation destination;
- ViewModel, state, events and lifecycle;
- domain entities, rules, use cases and validation;
- repository contract and feature-owned data access;
- loading, empty, success, validation and error states;
- sector/module/action permission requirements;
- tests, documentation and acceptance criteria.

Isolation rules:
1. A change or failure in one feature must not unexpectedly break unrelated features.
2. No importing another feature's private classes, ViewModels, state, repository implementation or database details.
3. Cross-feature communication uses narrow documented interfaces, typed commands/results, approved use cases or events.
4. No bypass writes into another feature's owned data.
5. The owning feature validates inputs and enforces its rules.
6. Permission is checked at the action boundary, not only by hiding UI.
7. Each feature is independently testable.
8. Split when a genuine responsibility, data ownership or lifecycle boundary appears.
9. No circular dependencies.
10. Test allowed and forbidden interactions and failure containment.

Where compatible with the actual codebase, use Presentation → Domain ← Data. Presentation invokes domain use cases; Data implements domain repository contracts; Domain does not depend on Android, Presentation or concrete Data implementations.

Public contracts expose only stable request/response models, narrow interfaces/use cases, documented events, explicit result/error types and authorization expectations. Do not expose internal database entities, mutable state or transport DTOs.

## 6. Dependency and package architecture

Allowed:
- App shell depends on feature entry points and shared platform composition.
- Features depend on shared technical abstractions.
- A feature calls another only through its public contract and for a real workflow.
- Data adapters implement contracts owned by their feature/domain.
- Shared platform does not depend on business feature modules.

Prohibited:
- private feature imports, circular dependencies, cross-sector private repository/ledger access;
- shared code importing a sector to make business decisions;
- UI bypassing domain validation for database writes;
- external API DTOs as canonical domain model.

Possible logical map (not a required folder-creation list):
```text
app/
core/{common,design,navigation,network,database,auth,security,permission,notification,logging}/
feature/
  authentication/
  shell/{dashboard,sector-picker,settings}/
  mm-bazaar/{dashboard,products,inventory,purchases,orders,customers,finance,expenses,reports}/
  supplier/{dashboard,suppliers,products,imports,orders,settlements,finance,reports}/
  reseller/{dashboard,resellers,products,orders,customers,delivery,collections,payables,settlements,finance,reports}/
  administration/{admins,staff,roles,permissions}/
  shared/{search,notifications,activity,reports}/
data/
domain/
docs/
```

Inspect current Gradle settings, build files, package structure and dependency versions before selecting actual boundaries. Reuse stable modules where appropriate.

## 7. Data and backend architecture

Backend is authoritative for persisted shared business data and money-affecting state. Local cache may support performance/offline presentation but cannot become an alternate authority for orders, payments, inventory, permissions or settlements.

Before schema work inspect actual tables, views, RPCs, triggers, RLS, indexes, constraints, generated types, migrations and all relevant callers. Reuse/extend canonical structures where justified. A checked-in migration does not prove deployment.

Every persisted business record has one owning domain, access policy and lifecycle. Shared identifiers do not transfer ownership. Cross-domain reads use approved contracts/projections; cross-domain writes use the owning domain's supported operation.

Keep external DTOs, database rows and domain models distinct where semantics differ. Preserve order-time price, margin, rate and relevant financial snapshots. Correct posted history using traceable reversal/adjustment records, not destructive edits.

## 8. Financial architecture

Own, Supplier and Reseller calculations live in their respective domains. Shared money/date/formatting utilities may be neutral, but business calculations remain sector-owned and tested.

Required financial invariants:
- Supplier COD is not MM BAZAAR cash or revenue.
- Supplier Earned Profit, Receivable, actual remittance/Cash Received and delivery expense are separate.
- A remittance reduces matching receivable and never recognizes the same profit again.
- Reseller margin is not MM BAZAAR revenue.
- Customer collection, MM BAZAAR base-price entitlement and reseller payable are separate.
- No duplicate payment/refund/settlement posting.
- Money operations use server-side validation and idempotency.
- No formula change without source evidence and business-owner approval.

Dashboard metrics must specify definition, canonical source, sector, status inclusion, effective date, timezone, range and reconciliation method. Cross-sector metrics must remain labelled.

## 9. Authentication, authorization and privacy

Authorization covers:
1. Sector access.
2. Module/capability access.
3. Action access (view/create/edit/approve/confirm/refund/collect/settle/export etc.).

Enforce permissions in backend RLS, RPC/API and server-side operations. UI gating is usability only. Use least privilege and deny by default where access is not established. Scope reseller data to the authenticated reseller; prevent cross-reseller access. Validate privileged role changes server-side. Audit sensitive financial/admin actions. Minimize customer data and never expose secrets, credentials or restricted wholesale/margin data in public payloads/logs/analytics.

## 10. UI/UX, reliability and performance

Use an approved design system. If absent or incomplete, inspect product evidence and document a consistent proposal before broad adoption. Build mobile-first, responsive, accessible UI performant on supported low-end Android devices.

Every data feature handles loading, empty, success, validation and error states. Handle offline, timeout, expired session and permission denied. Catch feature failures at feature boundaries. Use bounded safe retries; money/order operations require idempotency. Log correlation identifiers where practical without secrets or unnecessary personal data. Shared process/device/backend failures require common resilience measures.

## 11. Integration contracts

Preserve existing User App/Website checkout, order submission, product visibility and response contracts unless an approved change is required. Audit current source and backend before shared contract changes. Admin-only wholesale price/internal margin must not leak publicly.

Supplier adapters isolate authentication, rate limits, retries, mapping, duplicate imports and supplier-specific failures. Preserve verified WhatsApp/supplier-app handoff. Payment/courier/messaging integrations are implemented only when current behavior or owner approval confirms them.

For each integration document owner, purpose, contract/version, auth, idempotency/retry, error/timeout mapping, data classification, compatibility and contract tests.

## 12. Testing architecture

- Domain: calculations, validation, state transitions, snapshots, reversals and duplicate prevention.
- Presentation: ViewModel/state, lifecycle, navigation, loading/empty/success/error and action visibility.
- Data/contracts: mapping, RPC/API behavior, schema, RLS, idempotency and external compatibility.
- Security/boundaries: unauthorized sector/module/action, reseller isolation, cross-sector ledger isolation, forbidden imports/writes, feature failure containment.
- Financial: reconcile to canonical source records, rounding, date boundaries, refunds/cancellations/adjustments.
- Regression: preserve approved source behavior while proving defects are not carried forward.

Report inspected, implemented, compiled, unit-tested, integration-tested, runtime-verified and accepted separately. Do not claim unrun checks.

## 13. Source classification and migration strategy

Classify every logical capability after current source/backend inspection:

- **EXISTING_AND_WORKING:** reuse proven UI/components/logic/adapters/tests; avoid unnecessary rewrite.
- **EXISTING_BUT_INCORRECT_OR_INCOMPLETE:** retain safe parts, correct root causes, complete missing behavior and regression-test.
- **MISSING_FROM_SOURCE:** build because target scope requires it; source absence never removes scope.
- **DUPLICATE_OR_RETIREMENT_REVIEW:** investigate overlap; removal requires evidence and explicit owner approval.

Each capability record must include stable ID/sector/owner; target requirement; exact source path/route/callers or evidence of absence; observed behavior; reusable code; corrections/gaps; backend dependencies; data/financial ownership; permissions; dependencies; target path; independence requirements; test cases/evidence; migration status and unresolved issues.

Workflow:
`AUDIT → CLASSIFY → MAP → REUSE / CORRECT / DEVELOP → MIGRATE → TEST → REGRESSION TEST → ACCEPT`

Do not infer source behavior from labels/screenshots/placeholders. Do not mark code copied as migrated or planned tests as passed.

## 14. Migration order and capability delivery

1. Audit Target docs/repository and establish the Android foundation.
2. Audit old Admin App, User App, Website and actual backend contracts.
3. Create the complete capability inventory and source-to-target map.
4. Implement the app shell, shared neutral platform and authorized sector navigation.
5. Deliver Own Business, Supplier Business and Reseller Business capabilities in practical dependency order. Select the next task by readiness, business priority, dependency and risk, not by a Dashboard-first sequence.
6. Integrate Dashboard, Orders and reporting with their canonical data contracts when ready. Neither Dashboard nor Orders is a project-wide gate for unrelated capabilities.
7. Complete authentication/staff/roles/permissions, notifications/logs, integration, security, financial reconciliation and regression as cross-cutting foundations and acceptance requirements.

A capability may be blocked only by its own unresolved policy, dependency, security/access issue or failed acceptance test. Continue unrelated safe work. No repeated audits without changed/stale evidence or a specific unanswered implementation question.

## 15. Definition of done

A capability is accepted only when responsibility/contract is documented; source classification and target mapping are evidenced; UI/state and domain behavior are implemented; backend authorization/data ownership is correct; permissions and UI states work; independence boundaries hold; applicable domain/contract/security/integration/regression tests pass; financial records reconcile; and docs/tracker/handoff are current.

A screen, folder, placeholder, plan or untested code is not completion.

## 16. Repository and operational restrictions

- All Target writes directly to existing `main`; no other branch and no PR.
- Fetch latest content/blob SHA before each write, explicitly target main, reread and verify.
- Do not force-push or overwrite user work.
- No APK build unless explicitly requested.
- Do not add GitHub Actions workflows; only the existing Admin App Low Device APK Build workflow is permitted.
- Do not experiment with production customer/financial data. Production changes require impact analysis, backup/recovery, rollback and explicit approval.
- No secrets in code, logs or client bundles.

## 17. Documentation governance and decision hierarchy

`docs/BUSINESS_RULES.md` governs confirmed workflows and open decisions. `PROJECT_GUIDE.md` governs engineering/repository execution. This document defines target architecture. `FEATURE_TRACKER.md` records capability state and evidence. `PROJECT_STATUS.md` records current state. `docs/AGENT_HANDOFF.md` enables continuity. `docs/INDEPENDENCE_AUDIT.md` records actual boundary evidence. `docs/FEATURE_MIGRATION_STRATEGY.md` governs reuse/correct/develop.

Decision hierarchy: explicit owner decision → BUSINESS_RULES → PROJECT_GUIDE → MASTER_ARCHITECTURE → other Target docs → verified implementation/backend evidence → technical best practice. If conflict cannot be resolved by hierarchy, stop affected work and report it.



## Implementation and delivery control

This document defines the target structure, not proof of implementation. Execute its capability scope through `docs/CONTINUOUS_EXECUTION_PLAN.md` and track every feature in `FEATURE_TRACKER.md`. The old Admin App is reference evidence only; target-required missing features remain in scope. Continue in dependency order without repeatedly asking the owner to choose routine tasks. Dashboard is a normal feature and does not gate Orders or unrelated work. Preserve the three sector ownership boundaries and all confirmed business rules.


## Implementation and delivery control

This document defines the target structure, not proof of implementation. Execute its capability scope through `docs/CONTINUOUS_EXECUTION_PLAN.md` and track every feature in `FEATURE_TRACKER.md`. The old Admin App is reference evidence only; target-required missing features remain in scope. Continue in dependency order without repeatedly asking the owner to choose routine tasks. Dashboard is a normal feature and does not gate Orders or unrelated work. Preserve the three sector ownership boundaries and confirmed business rules.


## 18. Initial Android source checkpoint

A minimal single-module Android application scaffold and launcher bootstrap UI were added to Target main on 2026-12-29. See `docs/ANDROID_FOUNDATION.md`, CORE-000 in `FEATURE_TRACKER.md` and the latest `docs/AGENT_HANDOFF.md`. This is not evidence that the architecture is fully implemented: authentication, authorization, backend contracts, feature modules/packages, business workflows, build/runtime tests and acceptance remain pending. Keep the implementation aligned with this architecture as capabilities are added.


## 15. Authenticated REST and Own Product data composition

The shared Auth platform is the sole owner of authenticated Supabase session transport, token refresh and request serialization. Feature data adapters consume `AuthenticatedSupabaseRestGateway`; they must not read tokens, instantiate independent Supabase clients or implement their own refresh flow. The application composition root constructs the shared Auth client once and injects it into feature adapters.

Own Business Products owns catalogue metadata and its repository adapter targets only `public.own_products` under backend RLS. Inventory/Purchases own all subsequent stock quantity, purchase-cost, purchase and adjustment operations. New product creation initializes stock at zero to avoid the current live table default of 50; it does not create a purchase or stock movement. Product image upload/category validation and UI state remain separate pending contracts and implementation.


## 19. OWN-002 category and presentation implementation boundary

Own Products owns the product catalogue, active category selection, product draft validation, list/search state and product activation UI. Its data adapter reads the canonical `own_products` table and a narrow active-category projection from `categories`. The category read is a public catalogue projection; product writes remain protected by `can_manage_products()` RLS. Product catalogue writes must not mutate purchase cost or subsequent stock movements.

The presentation controller and native view component are implemented as source components but are not routed from the application shell. Do not expose them until server-side identity and action authorization gaps are remediated and verified. Product image selection/upload is a separate adapter integration to the existing JWT-verified `admin-image-upload` Edge Function; do not send service-role credentials from Android.


## 20. Own Products, Inventory and Purchases ownership checkpoint

- Own Products owns catalogue metadata and exposes a narrow read-only `OwnProductDirectory` contract for other Own Business capabilities. Its repository implementation remains the canonical catalogue writer.
- Own Inventory owns current stock projection and stock adjustment. It reads protected `own_products` rows and uses the dedicated guarded adjustment RPC; it does not write purchase entries.
- Own Purchases owns purchase validation and the purchase ledger RPC. It consumes only the narrow OwnProductDirectory contract for product selection; it does not import Own Products presentation or data implementations.
- The purchase RPC remains the canonical purchase/weighted-average-cost writer. The adjustment RPC remains the canonical adjustment writer. Inventory performs no direct table stock/cost writes.
- All three adapters consume the one shared AuthenticatedSupabaseRestGateway. No feature owns session tokens or creates a second Supabase client.
- Historical purchase/adjustment/financial projections from the legacy inventory summary are not consumed until current-owner attribution is replaced with safe historical snapshots.
- These are source-level ownership boundaries; routing, runtime dependency/failure-isolation, permission and Android build/test evidence remain pending.

## Shared Supabase platform and quota policy

The Admin App, User App and Website must use the one owner-approved Supabase project defined in `SUPABASE_PLATFORM_POLICY.md`:

- Project ref: `bxffcrmelmrtircrmipp` (organization `mmbazaar-devlopar's org`).
- Do not create a separate project for an app without explicit owner approval.
- This shared project does not mean shared unrestricted access. Enforce least privilege, RLS and sector/customer data boundaries on the backend.
- Treat Supabase quotas as shared across all three apps. Use bounded queries, pagination, selected columns, debounced search, request deduplication, cache reuse/invalidation, selective Realtime, optimized image storage, and usage monitoring.
- Avoid polling, N+1 queries, unbounded reads, duplicate uploads, repeated Auth/profile requests, retry storms and duplicate writes.
- Before adding a feature, inspect existing schema/contracts/policies, estimate usage, reuse existing data paths where possible, and test access and request behavior.
- Never commit service-role/secret keys or place privileged credentials in client apps. Use secure per-environment configuration.
- A documentation change does not reconfigure deployed apps. Verify each app's actual Supabase URL/project ref and deployment environment before claiming it is connected.

## Fresh backend rebuild authorization — 2026-12-29

Owner clarified that the former Supabase project was intentionally deleted. Do not request former-project access or its export again. Rebuild the backend from verified source evidence in the read-only Admin App, User App, Website, Target contracts and approved business rules. The owner confirmed `bxffcrmelmrtircrmipp` as the final shared backend and explicitly instructed that its required tables and backend components be recreated.

The new project was verified empty of application tables and migration history before setup. First applied backend hardening migration: `20261229030401_harden_rls_event_trigger_function_acl`. Verification confirmed the existing `ensure_rls` event trigger remains enabled; `anon` and `authenticated` cannot execute `public.rls_auto_enable()`; Security Advisor security findings returned none after the change. This is the only backend change so far. No application tables, business RPCs, Edge Functions, storage buckets, Auth users, customer records or financial data have yet been recreated.

**Rebuild rule:** reconstruct a clean baseline schema and then add reviewed, ordered migrations for each capability. Do not replay legacy incremental migrations blindly: several depend on pre-existing tables/functions and some early supplier COD calculations were later superseded by the approved delivered-order-item markup/receivable policy. Preserve useful source behavior, but implement the latest approved business rules and enforce RLS/permissions server-side. Keep app cutover pending until the shared schema, RPCs, storage, Edge Functions and all three app callers are mapped and tested.

## Fresh backend implementation clarification — 2026-12-29

The fresh shared backend uses `public.products` as the single canonical catalogue table to preserve the existing User App/Website `/rest/v1/products` and Realtime contract. Own vs supplier ownership is a row-level domain boundary (`supplier_id='own'` vs a configured supplier ID), enforced by RLS and guarded admin RPC projections. The earlier legacy-style public `own_products`/`supplier_products` views were removed after Security Advisor identified SECURITY DEFINER view exposure; do not recreate them. New Admin product CRUD must use dedicated guarded RPCs/private implementations, never direct base-table writes or duplicated mirror tables.

Own inventory, supplier earned profit/remittance/delivery expense and reseller snapshots/customer collection/potential payable records remain separate. Supplier commission is only confirmed with an explicit configured basis and amount after Delivered status; supplier remittance is actual Cash Received allocated against earned profit. Reseller payable remains unconfirmed until the owner approves the missing settlement policy. This is the current backend structure, not proof that the app integrations or workflows are complete.
## Admin People and Activity capabilities — 2026-12-29

- `feature/people/domain/PeopleDirectory.kt` and `feature/people/data/SupabasePeopleDirectoryRepository.kt` provide Admin-only paginated reads for customer, guest-order contact and staff directories. `PeopleManagementActivity` renders the existing role/action projection. Customer profiles whose ID also exists as `staff.uid` are excluded to prevent Auth-trigger-created duplicate identities. Identity lifecycle writes are intentionally absent.
- `feature/activity/domain/AdminActivity.kt` and `feature/activity/data/SupabaseAdminActivityRepository.kt` provide read-only activity-log pages and active Own/Supplier zero-stock projections. `AdminActivityActivity` exposes the Admin-only log and alert views. Only stock <= 0 is surfaced; no low-stock threshold or generic push notification is inferred.
- Both capabilities are composed in `AdminApplication` and routed from `BusinessSectorActivity`. Existing Supabase RLS and guarded RPCs remain authoritative; no backend schema or policy was changed for these screens.

## Cross-sector Global Overview — 2026-12-29

- `feature/overview/domain/GlobalOverview.kt` and `feature/overview/data/SupabaseGlobalOverviewRepository.kt` project existing Own Inventory, Supplier profiles/catalogue and supplier-order queue into an Admin-only operational summary.
- `GlobalOverviewActivity` keeps Own and Supplier metrics in separate sections and excludes all financial/order-value aggregation. Supplier-order row counts are not represented as unique customer orders.
- The repository reuses existing authenticated feature repositories and introduces no new backend owner, table, RPC, RLS policy or migration.


## FINAL TARGET ARCHITECTURE ADDENDUM — THREE INDEPENDENT SYSTEMS (2026-12-29)

This addendum supersedes earlier wording that independence does not require separate business implementations and any allowance for shared sector business code/data. The Android application is one distributable app, but its three business models are architecturally independent systems.

### A. Independent code roots
feature/own_business/{data,domain,presentation,navigation,services}/
feature/supplier_business/{data,domain,presentation,navigation,services}/
feature/reseller_business/{data,domain,presentation,navigation,services}/

Each root owns its own screens, navigation, state, controllers, domain models, use cases, validators, business services, repositories, data sources, API/RPC contracts, configuration and error states. Cross-imports and cross-calls between business roots are prohibited. Shared neutral primitives may be used only if they contain no business rules or sector state.

### B. Independent backend/data roots
Use separate namespaces in approved Supabase project bxffcrmelmrtircrmipp:
- own_business.*
- supplier_business.*
- reseller_business.*

Each namespace owns its tables, records, views, RPCs/functions, triggers, policies, grants, audit events and storage conventions. A shared business table differentiated only by a sector column is not sufficient. Auth identity/session can remain common infrastructure, but business profiles, permissions and records remain independently scoped. No cross-model database role or client may read/write another model's namespace without a deliberately scoped integration permission.

This is an architecture target, not a claim that these namespaces already exist. Inspect current schema and migrations before additive implementation. Preserve existing data. Do not create a new Supabase project.

### C. Independent functions and workflows
Each model implements its own pricing, catalogue, order intake, order lifecycle, stock/supply, delivery, collection, finance, settlement, reporting and policy functions. Same conceptual capability does not justify sharing a business implementation. No shared RPC, trigger, mutable service or repository may execute sector-specific business logic for multiple models.

### D. Explicit integration only
When a product or event must cross model boundaries, use a versioned contract/event with stable source IDs, ownership/provenance, idempotency, audit and failure handling. The receiving model persists its own records and owns its own workflow. Product provenance never changes the receiving order's operating-model ownership. No direct cross-schema table access or hidden function call.

### E. Independence acceptance gates
- Code dependency graph contains no business-root cross-import/call.
- Each model's backend data namespace and RLS/grants are separate.
- Each model owns its functions/RPCs and calculations.
- A model's core workflow works when the other models are unavailable.
- Model-specific migrations/releases do not silently alter another model's data contract.
- Shared code is neutral infrastructure only.

Until evidence is recorded in docs/INDEPENDENCE_AUDIT.md, use status: independence target specified / implementation not yet verified.


## Reseller catalogue eligibility extension — 2026-12-29

The Reseller namespace now includes `reseller_business.reseller_catalogue_access`, a reseller-to-catalogue-product eligibility mapping. It is independent of Own and Supplier business tables and is written only through Admin-guarded Reseller RPCs. The mapping stores effective markup/customer price and delivery amount separately from the source base price and an explicit delivery override. Pricing scope is enforced in the backend for global, per-reseller, per-product and per-reseller-product modes. Source refresh recalculates current eligible customer prices and deactivates access when a source product becomes inactive.

This is an Admin configuration capability, not proof of external publication or Reseller account isolation. A separate authenticated reseller identity binding and safe per-reseller client projection remain required before the Reseller App/Website can consume this catalogue.


## 3.4 Project-wide feature-level independence — binding owner decision (2026-12-29)

Independence applies to every meaningful feature and sub-feature across the entire Admin App, not only the three business sectors or shared shell components. Every dashboard, screen, tab, workflow, control, action, report, settings capability, notification, profile capability, search/filter, import/export and background operation must have one canonical owner and an independently maintainable implementation boundary.

Each feature owns its applicable UI composition, state/lifecycle, validation, domain behavior, controller, repository/data contract, configuration, permission checks and user-visible loading/empty/success/error states. It must not access another feature's private implementation or mutable state. Dependencies must be explicit, narrow, documented, justified and non-circular. A feature's changes, disablement or failures must not silently break unrelated features.

Shared foundations are limited to genuinely neutral platform/app-shell/authentication/design/transport/security utilities. Feature-specific behavior and mutable state cannot be placed in shared infrastructure. Necessary feature interactions use stable, minimal, documented contracts; cross-sector interactions additionally obey strict sector isolation and backend-enforced authorization.

This does not require a separate Gradle module, process or duplicated infrastructure for every button or visual element. It requires real feature ownership and isolation, not artificial fragmentation. Acceptance requires evidence of dependency direction, private-state/data access, permissions, change isolation and failure containment. Separate files/folders alone are insufficient. Unverified boundaries remain NOT VERIFIED.


## Product experience and complete capability scope (2026-12-30)

The complete product ambition and visual acceptance standard are binding in `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md`; the broad operational inventory is in `docs/COMPLETE_CAPABILITY_CATALOG.md`. These documents extend, but do not weaken, the strict sector isolation, approved business rules or safety gates already defined here.

The app must cover the full operational lifecycle, not only dashboards and CRUD screens: staff/access, catalogue, procurement, inventory, orders, customer/partner operations, fulfilment, delivery, collections, finance, settlement, reconciliation, reporting, notifications, audit, integrations, system health, import/export, exception recovery and support. Each capability must have a canonical owner and real backend contract. Shared UI primitives are neutral only.

## Production architecture and acceptance alignment (2026-12-30)

The production acceptance standard is docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md. Architecture decisions must account for feature ownership, three-sector isolation, server-side authorization, audit/idempotency, integration failure containment, migration reversibility, observability, recovery and measurable performance. A capability is not accepted solely because its screen or schema exists; require end-to-end evidence and preserve the unresolved business-policy boundaries.
