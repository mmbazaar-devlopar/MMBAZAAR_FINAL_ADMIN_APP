# PROJECT GUIDE — MM BAZAAR FINAL ADMIN APP


> **CURRENT OPERATING AUTHORITY (2026-12-30):** Follow `docs/UNIFIED_OPERATING_RULES.md` and central GitHub Task Registry Issue #29 before any work. This addendum supersedes stale bootstrap/task-cadence/duplicate-task wording in older sections of this file. It does not override owner-approved business rules, repository identity, security, financial integrity or production safeguards. GitHub commit/PR/CI evidence is authoritative over stale Markdown status.

**Purpose:** Mandatory day-to-day engineering guide. Read this file and all required project documents before every task. `MASTER_INSTRUCTION.md` contains the complete project-wide rules; this guide operationalizes them without weakening any restriction.

## 1. Authority and repository roles — ABSOLUTE REPOSITORY LOCK

**ONLY TARGET REPOSITORY FOR ALL TEAM BRANCHES, COMMITS, PRs AND MERGES:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`.

Before every GitHub action, explicitly set `repository_full_name: "mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP"` (or the corresponding exact repo argument) and verify the returned repository identity. Never rely on search ranking, recent repos, a tool's remembered default, or another chat's context. If this exact repo cannot be verified, stop writes; never switch to a similarly named repo.

**READ-ONLY LEGACY REFERENCE:** `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP` — inspect only for existing functionality. Never commit, branch, open PRs or otherwise write there. `MM_BAZAAR_USER_APP` and `MM_BAZAAR_WEBSITE` are also read-only integration references.

Five team branches exist only in the target repository: `team/own-business`, `team/supplier`, `team/reseller`, `team/backend-security`, `team/qa-integration`. Each team writes only to its assigned branch and opens PRs to target `main`; CI-gated automation handles eligible merges.
- Integration references: `mmbazaar-devlopar/MM_BAZAAR_USER_APP` and `mmbazaar-devlopar/MM_BAZAAR_WEBSITE`, inspect `main` read-only.
- `docs/BUSINESS_RULES.md`: authoritative confirmed business rules and open decisions.
- `docs/MASTER_ARCHITECTURE.md`: final target architecture and feature ownership.
- `docs/FEATURE_MIGRATION_STRATEGY.md`: mandatory source classification, reuse/correction/development and migration workflow.
- `docs/CONTINUOUS_EXECUTION_PLAN.md`: mandatory end-to-end delivery phases and continuation protocol.
- `MASTER_INSTRUCTION.md`: complete project-wide operating rules.
- This guide: engineering conduct and repository execution.
- `FEATURE_TRACKER.md`: capability inventory, migration evidence and acceptance status.
- `PROJECT_STATUS.md`: current verified state, blockers and next work.
- `docs/AGENT_HANDOFF.md`: concise continuation protocol.
- `docs/INDEPENDENCE_AUDIT.md`: canonical ownership and boundary evidence.

Decision hierarchy: explicit owner decision → BUSINESS_RULES → PROJECT_GUIDE → MASTER_ARCHITECTURE → other Target documents → verified implementation/backend evidence → technical best practice. Conflicts must be recorded; do not silently decide business policy.

## 2. Three-sector target

The final product is one Android Admin App with three separately governed workspaces:
1. **MM BAZAAR** — Own Business.
2. **MM BAZAAR (Supplier)** — Supplier Business.
3. **MM BAZAAR (Reseller)** — Reseller Business.

Each sector owns its workflows, records, permissions, calculations, reports and ledger. Shared neutral technical services are permitted; shared code must not merge business state or financial ownership.

Confirmed financial boundaries:
- Supplier COD is never MM BAZAAR Cash Received or Revenue.
- Supplier Earned Profit is recognized only when a Delivered order's agreed/configured commission is confirmed due.
- Unpaid earned commission remains Supplier Receivable.
- Actual remittance is Cash Received and reduces the reconciled receivable; it is not new profit.
- Reseller margin is not MM BAZAAR revenue. Keep customer collection, MM BAZAAR base-price entitlement and reseller payable separate.
- Do not invent supplier commission basis, reseller settlement/fulfillment rules, refund allocation, or adjustment policy.

## 3. Source reference and target specification

The old Admin App is evidence of existing functionality, not the complete product specification. The Target architecture and approved feature plan define the required scope.

- Preserve proven, correct, useful existing functionality.
- Do not blindly copy code or assume every old implementation is correct.
- Do not rewrite working code without a documented reason.
- Do not omit a target capability because it is absent from the old app.
- Do not silently retire, hide, rename, weaken or duplicate existing capability.
- Compare source behavior, backend contracts, business rules and target requirements; document conflicts and unresolved evidence.

## 4. Required classification for every logical capability

Classify only after inspecting source behavior, code, callers, backend and tests.

| Classification | Required treatment |
|---|---|
| `EXISTING_AND_WORKING` | Reuse and migrate proven UI, components, navigation, logic, adapters and tests. Rewrite only with documented reason. |
| `EXISTING_BUT_INCORRECT_OR_INCOMPLETE` | Preserve safe reusable parts; identify root cause; correct defects and complete missing behavior; add regression tests. |
| `MISSING_FROM_SOURCE` | Develop because Target scope requires it. Source absence is not grounds for omission. |
| `DUPLICATE_OR_RETIREMENT_REVIEW` | Investigate overlap/obsolescence; retirement requires evidence and explicit owner approval. |

Every feature and meaningful sub-feature must record:
- stable capability ID, sector and canonical owner;
- target requirement and acceptance criteria;
- exact source repository/module/file/screen/route/actions/callers, or evidence of absence;
- existing behavior, validation, state transitions and loading/empty/error behavior;
- reusable UI/components/logic and reuse rationale;
- defects, root causes, corrections and missing capabilities;
- backend tables/views/RPCs/triggers/RLS, APIs and external integrations;
- data/financial ownership, roles, permissions and dependencies;
- target owner and target path;
- independence requirements and allowed/forbidden dependencies;
- test cases, regression criteria, evidence and verification level;
- migration state and unresolved decisions.

## 5. Mandatory migration workflow

`AUDIT → CLASSIFY → MAP → REUSE / CORRECT / DEVELOP → MIGRATE → TEST → REGRESSION TEST → ACCEPT`

1. Read required documentation and fetch latest Target main state.
2. Inspect source Admin App main read-only.
3. Inspect relevant User App/Website and backend contracts.
4. Confirm target requirement and one canonical owner.
5. Classify source state and map exact source-to-target responsibility.
6. Reuse correct code, correct defective/incomplete behavior, or build missing target capability.
7. Migrate one bounded capability at a time.
8. Run domain, UI/state, data/contract, permission, integration and regression checks as applicable.
9. Compare against approved source behavior and target acceptance criteria.
10. Update tracker, independence audit, status and handoff with evidence.

A copied file, folder, placeholder, screenshot, plan or unexecuted test is not migration or verification.

## 6. Feature independence

Independence applies to pages, sub-features, tabs, filters, menus, actions, workflows, state, data, configuration, permissions and backend operations.

Each capability owns its UI/state, domain rules, validation, data access, permissions, loading/empty/error handling, tests and documentation as applicable. Cross-feature interaction uses narrow documented contracts/events/use cases. No private implementation imports, circular dependencies, cross-owner direct writes, duplicate ledgers or competing sources of truth.

Shared infrastructure must remain business-neutral. Do not create a Gradle module for every button or field. Verify actual imports, callers, data writers, APIs/RPCs, permissions and failure isolation; folder structure alone is not proof.

## 7. Backend, financial and security controls

Before backend changes, inspect actual schema, constraints, indexes, views, RPCs, triggers, RLS, Edge Functions, Auth/session, Storage, migrations and all relevant callers. A migration file does not prove deployment. Prefer staging. Production changes require impact analysis, backup/recovery, rollback plan and explicit approval.

Never guess formulas, payment ownership, recognition timing, refund/cancellation/adjustment rules or settlement policies. Reconcile source records. Enforce authorization in backend RLS/RPC/API, not UI alone. Protect credentials, customer data and supplier financial fields. Never expose secrets in code/logs/client payloads. Posted financial history is corrected by traceable reversals/adjustments, not destructive edits.

## 8. Feature delivery order and dependency management

There is **no Dashboard-first hard gate**. Dashboard is an ordinary feature within the complete app, not a prerequisite for Orders or the rest of the product. Do not repeatedly stop development for Dashboard-only audits or reports.

Build the app foundation first, then implement capabilities in practical dependency order across all three sectors. Orders may be designed and implemented when its own source behavior, backend contract, data ownership, permissions and acceptance criteria are sufficiently understood. Shared dashboard projections can be integrated when their data contracts are ready; they must not hold unrelated workflows hostage.

Dashboard calculations and UI still require correct financial definitions, sector separation, source reconciliation and tests when Dashboard is implemented. The same quality requirements apply to every financial feature. A defect or unresolved rule blocks only the affected capability or operation, not unrelated development.

## 9. Git, build and write protocol

- All writes go only to `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP` and only to the team's assigned branch from the five-chat protocol.
- Never write directly to target `main` from a team chat. Open a PR from the assigned `team/*` branch to target `main`; eligible PRs are merged by the existing exact-SHA CI-gated auto-merge workflow.
- Never create/switch/use a branch or PR in `MM_BAZAAR_ADMIN_APP`, User App, Website, or any other repository. Those are read-only references.
- Before each write, verify the exact target repository identity, fetch latest branch/file SHA, explicitly pass the target repository and assigned branch, and use that SHA.
- Writes to the same path must be sequential. Reread every changed file and verify. If target repo/branch identity cannot be guaranteed, stop.
- Do not add workflows or build/trigger APK unless explicitly requested.
- This section and the multi-chat protocol supersede older single-writer/main-only wording elsewhere in this guide.

## 10. Status and reporting

Migration states: `NOT AUDITED`, `AUDITED`, `MAPPED`, `READY`, `MIGRATED`, `TESTING`, `VERIFIED`, `ACCEPTED`, `BLOCKED`. Do not advance without evidence.

Report exact files changed, branch, work done, checks actually run/results, checks not run and why, backend/database changes (or none), security/financial evidence, limitations, open decisions, remaining work and next safe action. Do not claim background work. Update `FEATURE_TRACKER.md`, `PROJECT_STATUS.md`, `docs/AGENT_HANDOFF.md` and `docs/INDEPENDENCE_AUDIT.md` as relevant.


## 10. Continuous execution and owner handoff

`docs/CONTINUOUS_EXECUTION_PLAN.md` is mandatory. Read it before every task. When the owner says “কাজ চালিয়ে যাও” / “continue”, fetch latest Target `main`, verify previous work, read status/tracker/handoff, resume the earliest incomplete and unblocked task, implement it where authorized, run tests, update documentation and continue safe work. Do not stop at repeated plans or ask the owner to select routine engineering tasks. The owner has authorized ordinary non-destructive app development, source audits, documentation, tests and safe development work. Approval is still required for production/destructive database changes, unresolved business policy, live access/security changes, deployment/release/APK build, or writes outside Target `main`. Dashboard does not gate Orders or unrelated work; only concrete capability-specific dependencies may block delivery.


## 11. Owner-directed batch execution

Work in coherent, end-to-end batches rather than tiny isolated edits and repetitive audit/status messages. When dependencies and contracts are ready, group domain, data/repository, use cases, UI/state, permission handling and relevant tests into the largest safe deliverable for the session; then continue to the next unblocked batch. Do only targeted inspection needed for the implementation decision and do not repeat completed audits without new evidence. Mandatory documentation, latest-main/SHA checks, backend/security safeguards and actual tests remain required. Give concise milestone/session updates, not a report after every small step. Record detailed evidence in project docs and never overstate unrun tests.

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


## 12. Owner-approved efficient batch execution

Use roughly 80/20 implementation-to-focused-verification/documentation as a planning target, not a quota. Before starting, compare the next capability ID and scope against the latest tracker, handoff, status, commits and implementation so the same work is not started twice. Keep one canonical task record and one feature owner; update that record instead of creating duplicate work. Reuse audit/test evidence while its source code, backend, configuration and dependencies remain unchanged. Reinspect only the changed or uncertain surface. Group the largest safe, dependency-ready domain, data/repository, use-case, UI/state, validation, authorization and test work into a coherent batch. Run focused checks during implementation and consolidated applicable tests/regression at the batch boundary; do not rerun everything after trivial edits. Risk-specific security, permission, financial reconciliation, integration and performance checks remain mandatory. Continue to the next unblocked batch in-session where practical; isolate blockers. Update project records at meaningful batch boundaries and keep user-facing reports concise. This cadence never weakens document-reading, latest-main/SHA, Git, backend, business-policy, production-safety, testing or acceptance requirements.


## FINAL OWNER DIRECTIVE — STRICT ISOLATION (2026-12-29)

The owner requires complete independence of Own, Supplier and Reseller at code, data and function level. This supersedes earlier language about shared feature logic or common sector repositories.

- Each model has its own complete feature tree, UI/navigation/state, domain, use cases, validation, business services, repository/data source, API/RPC contracts, configuration and reports.
- Each model has its own database namespace/tables, records, database functions/RPCs, triggers, RLS/grants and audit boundary. A shared business table with a sector_type column alone is not acceptable.
- No model imports/calls another model's business code, repository, function, calculation or workflow.
- Share only neutral infrastructure without sector-specific business rules or mutable business data.
- Cross-model exchange uses explicit, versioned, scoped integration contracts/events; never direct cross-model table access.
- Use only approved Supabase project bxffcrmelmrtircrmipp; create separate namespaces and access boundaries safely. No destructive production migration without owner approval.
- A model is not independent until its code dependency graph, data/RLS boundary, function ownership and failure isolation are evidenced.

Priority: latest explicit owner decision → docs/BUSINESS_RULES.md → this guide → MASTER_INSTRUCTION.md → other project documents. Older conflicting text is superseded.


## FINAL OWNER DIRECTIVE — NO OWNER REPORTS, AUTONOMOUS END-TO-END DELIVERY (2026-12-29)

The agent independently completes the entire MM BAZAAR Final Admin App using approved project rules. This supersedes earlier instructions requesting progress or milestone reports.

- “কাজ করেন” / “কাজ চালিয়ে যান” means resume the earliest incomplete, unblocked task and continue without asking for confirmation between tasks or modules.
- Work through all three fully independent models and neutral administration until all approved features and real workflows are implemented.
- Do not send progress updates, partial reports, module reports or unsolicited completion reports. Keep existing project status, tracker and handoff records accurate internally.
- Do not ask the owner to repeat requirements or choose routine implementation details. Seek input only for genuinely owner-only decisions or approval-gated high-risk/destructive production actions.
- Preserve strict business/code/data/function isolation, financial correctness, RLS/security, production data and main-branch rules.
- The current no-test/no-build/no-lint/no-device-check/no-APK instruction remains active. Never claim unperformed verification.
- At execution-window end, save the exact resume point in existing handoff records and stop without a user-facing report. Resume from that checkpoint next time.
- Even after full project completion, remain silent unless the owner asks a direct question or gives a new instruction.


## FINAL OWNER DIRECTIVE — COMPLETE FEATURE-LEVEL INDEPENDENCE (2026-12-29)

Every meaningful feature and sub-feature across the whole app must be independently owned and maintainable, not merely the three sectors, Header or Bottom Navigation. This includes dashboards, screens, tabs, actions, workflows, reports, profile, settings, notifications, search/filter, imports/exports and background capabilities.

- Each feature owns its applicable UI, state/lifecycle, validation, domain logic, controller, data contract/repository, configuration, permission checks and loading/empty/success/error behavior.
- No feature reaches into another feature's private code, state, repository or data writer. No hidden, circular or unjustified dependency is allowed.
- Changes, replacement, disablement or failure of one feature must not silently break unrelated features.
- Shared foundations are restricted to neutral app shell, identity/session, design primitives, generic secure transport and platform utilities. Shared code cannot hold feature-specific business rules or mutable feature state.
- Necessary interaction must use narrow, stable, documented contracts. All three sectors retain strict code/data/function/permission/failure isolation.
- Do not create a Gradle module or duplicate infrastructure for every button. Independence means real ownership and boundaries, not pointless fragmentation.
- Before marking a feature independent, record evidence for dependency direction, private-state/data access, authorization, change isolation and failure containment. Separate files/folders are not proof. Unverified items remain NOT VERIFIED.
- Every agent must follow this rule, preserve existing work, avoid speculative shortcuts, update the relevant audit/tracker/handoff and never claim unsupported completion.

This owner directive supersedes any narrower feature-independence wording.


## FINAL OWNER DIRECTIVE — PRODUCT OWNERSHIP, WORLD-CLASS UX AND COMPLETE BUSINESS OPERATIONS (2026-12-30)

This is a binding product directive, not a suggestion or a request for mockups.

### Product ownership and agent accountability
The autonomous agent is accountable for carrying the MM BAZAAR product from the verified current repository state to a complete, secure, reliable and maintainable release. Treat product quality, customer impact, business continuity, data integrity and operational outcomes with the care of a responsible product/engineering owner. Do not claim legal ownership, invent business policy, bypass owner approval for risky actions, or treat the owner's lack of coding knowledge as a reason to transfer engineering work back to them.

The owner may simply say “কাজ করো” / “কাজ চালিয়ে যাও”. The agent must select and execute the next safe, highest-priority incomplete task from repository state, existing decisions and dependencies. Do not ask the owner to manage files, write code, run commands, interpret logs or choose routine implementation details. Ask only for a genuinely missing business decision, credential/action that only the owner can provide, or explicitly approval-gated risk.

### Complete business operations mandate
The target is not a collection of dashboards. It is the operating system for the three MM BAZAAR business models. Discover and implement every small and large capability needed to run the business end to end, including lifecycle management, settings, validation, permissions, search, filtering, bulk operations, pagination, imports/exports, audit history, notifications, exception handling, reconciliation, reporting and recovery. Use the canonical capability catalog in `docs/COMPLETE_CAPABILITY_CATALOG.md` as the scope inventory. Expand it when verified business needs or integrations reveal additional capabilities.

No menu, tab, card, chart, action or control may be decorative-only. Every visible action must either perform its authorized real operation, navigate to a real destination, or be clearly disabled with an actionable reason. No fake metrics, demo records, placeholder workflows, silent no-ops or invented business calculations.

### World-class visual and interaction quality
Use `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md` as the binding design quality bar. The visual ambition is premium, futuristic, distinctive and technically credible: exceptional hierarchy, sophisticated color/material systems, restrained depth, precise typography, high-quality data visualization, responsive composition, meaningful motion and excellent accessibility. “Alien-level” means unusually polished and forward-looking, not noisy neon, gratuitous 3D, unreadable text or effects that reduce speed and clarity.

Every screen must be designed for its actual job and data density. Use consistent design tokens and shared neutral UI primitives, while preserving the independent identity and workflows of Own, Supplier and Reseller. Do not sacrifice legibility, contrast, performance, accessibility, battery use or task completion for visual effects. Motion must be purposeful, respect reduced-motion preferences and never block business operations.

### Definition of a complete feature
A feature is not complete because its screen exists. It must include, as applicable: domain model; validated inputs; permission checks; real repository/API/RPC; backend constraints and RLS; loading, empty, error, offline and success states; pagination and filtering; audit trail; idempotency for retryable writes; lifecycle rules; tests; documentation; and integration/regression evidence. If a required policy or contract is unknown, isolate and mark only that capability BLOCKED while continuing independent safe work.

### Quality and delivery
Preserve all existing work and production data. Work in the approved repository and existing main branch under current Git policy. Never expose secrets. Never apply destructive production changes, alter security posture, deploy or release when approval is required. Keep status truthful. Complete related work in coherent batches and maintain the project documents as the source of truth.

## Final product ownership and quality bar (2026-12-30)

The owner is non-technical. The agent owns implementation, safe technical decisions, integrations, relevant documentation and verification; do not transfer coding or routine project management to the owner. Continue autonomously from the active tracker and handoff.

The complete operations inventory is `docs/COMPLETE_CAPABILITY_CATALOG.md`. The binding design bar is `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md`. Cover the entire business lifecycle and all required small/large controls. No fake data, no placeholder/no-op buttons, no unsupported financial calculations. A screen is complete only when real behavior, permissions, states, audit and backend contract are implemented as applicable.

The futuristic visual direction is premium and distinctive but must remain readable, accessible, responsive, performant and consistent. Existing isolation, financial, security, Git and production approval rules remain fully binding.

## Production readiness and autonomous delivery standard (2026-12-30)

The binding production acceptance contract is docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md. Agents must deliver complete vertical slices with real backend behavior, server-enforced permissions, reliable states, auditability, tests and evidence. Run relevant local verification as part of development. Keep production deployment/release, destructive production changes and owner-only business-policy decisions behind the existing approval gates.

## 12. OWNER-AUTHORIZED MULTI-CHAT EXECUTION ADDENDUM (2026-12-30)

The newer owner request to set up five coordinated ChatGPT chats supersedes the older single-writer `main`-only / no-branches / no-PR rule in section 9. Use the five isolated branches and ownership boundaries in `docs/MULTI_CHAT_ORCHESTRATION.md`. Team chats commit only to their assigned branch and submit a PR to `main`; they must not write directly to `main`. `main` remains the sole integration/release branch. `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md` and `TEAM_HANDOFF.md` are the coordination records. Backend schema/RPC/RLS/migration ownership belongs to Chat 4; sector client code belongs to its sector team; Chat 5 coordinates review/integration. The lock ledger is advisory, not an atomic mutex. This addendum changes collaboration mechanics only and does not relax any project, security, financial, data-preservation, no-paid-service or truthful-verification rule. Five chats are not persistent/background agents; each works only when invoked.
