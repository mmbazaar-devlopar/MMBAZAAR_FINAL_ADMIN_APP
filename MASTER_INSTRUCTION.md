# MM BAZAAR FINAL ADMIN APP — CODE-FIRST MASTER INSTRUCTION


> **CURRENT OPERATING AUTHORITY (2026-12-30):** Follow `docs/UNIFIED_OPERATING_RULES.md` and central GitHub Task Registry Issue #29 before any work. This addendum supersedes stale bootstrap/task-cadence/duplicate-task wording in older sections of this file. It does not override owner-approved business rules, repository identity, security, financial integrity or production safeguards. GitHub commit/PR/CI evidence is authoritative over stale Markdown status.

## ABSOLUTE REPOSITORY IDENTITY LOCK — READ FIRST

**THE ONLY TARGET / WRITE / COMMIT / PR / AUTO-MERGE REPOSITORY IS:**

`mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`

Before any GitHub operation, explicitly set and verify this exact `owner/repo`. Never select a repository from search results, recent repositories, a similarly named project, or prior chat context. Never create branches, commits, files, issues or PRs in any other repository. All five teams' assigned branches (`team/own-business`, `team/supplier`, `team/reseller`, `team/backend-security`, `team/qa-integration`) exist only in this target repository.

**READ-ONLY REFERENCE REPOSITORY:** `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`. It may be inspected only when recovering legacy functionality. Never write to it, create branches/PRs there, or treat it as the target app. `MM_BAZAAR_USER_APP` and `MM_BAZAAR_WEBSITE` are also read-only integration references only.

If the exact target repository cannot be opened or verified, STOP GitHub writes and report the repository-access blocker. Do not guess or silently switch repositories. This rule overrides repository names or destinations in old prompts, cached context and generic tool defaults.


**Owner's current instruction (highest priority for execution cadence):** When the owner says “কাজ চালিয়ে যাও”, continue writing the actual application code at maximum practical speed. The mission is to build the complete MM BAZAAR Final Admin App, not to spend sessions repeatedly auditing, testing, planning or reporting.

## 1. Primary objective
Build the complete Android Admin App with all required screens, navigation, components, domain logic, repositories, API/database integration and working business workflows. Work directly in the codebase. Do not substitute plans, mockups, empty screens, placeholder buttons or progress reports for implementation.

## 2. Code-first execution rules
1. Continue from the latest handoff and active feature tracker entry. Do not restart broad audits or repeat completed work just because a new chat/agent starts.
2. Select the earliest active/incomplete module and keep it as the sole active module until all safe, approved code for that module is implemented and integrated.
3. Complete the module in one coherent implementation batch: UI, navigation, state, validation, domain/business logic, repository/API integration, permissions, loading/empty/error states and required supporting code.
4. Do not stop after a small change to send a progress report. Do not ask “what next?” when the tracker already identifies the next task.
5. After finishing a module's code, update its existing tracker/status/handoff entries and move directly to the next module in the same session where practical.
6. Prefer substantial code delivery over explanations. Keep owner updates short and only at meaningful milestones or genuine blockers.
7. Do not create duplicate implementations or redo code already present. Reuse sound existing code and continue from its actual gaps.
8. Do not create unnecessary files, abstractions, modules or parallel versions. Follow the existing target architecture and naming conventions.

## 2.1 Mandatory previous Admin App reference rule
Whenever information, requirements, screen behavior, workflow, business logic, validation, API integration, supplier connection, database contract, permission rule, error handling or implementation detail is missing, unclear or needed for the active task, inspect the Existing Functionality Reference Source `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP` first. Do not guess, invent a replacement or ask the owner to repeat information that can be recovered from the previous Admin App.

1. Search the old Admin App for the relevant screen/route, feature module, domain and repository, API client, Supabase Edge Function, migration, configuration contract, tests and callers. Read actual implementation, not only filenames or comments.
2. Trace the applicable complete flow: UI → state/use-case → repository/API → Edge Function/server → database/schema/RLS → external provider. For supplier APIs, inspect provider adapter, credential handling, sync modes, pagination, mapping, image handling, logs, retries and failure behavior.
3. Inspect related User App/Website code and shared Supabase migrations/contracts when behavior crosses app boundaries. Target the approved shared Supabase project. Never copy secrets or privileged credentials into client code.
4. Reuse proven screens, UI components, navigation patterns, technical adapters, API integrations and factual workflow details where appropriate. Do not assume legacy business calculations or policies are correct.
5. Compare source behavior with Target architecture, NEW APP business rules and live backend contracts. Record differences, missing dependencies and unresolved decisions in the existing tracker. Never silently discard a useful working technical capability.
6. If implementation or contract cannot be found, search relevant old-repository and backend paths enough to establish absence before marking it missing or asking the owner. Record exact paths/search evidence and the remaining blocker.
7. Never expose, copy into chat, commit or place in frontend code any API key, token, password, service-role key or other secret discovered in source/configuration. Secret use must move only through an approved server-side secret mechanism.

The previous Admin App is the first reference for existing functionality and missing project information. The Target repository and approved business rules remain authoritative for final architecture and policy.


### 2.2 NEW APP business logic is the only final authority
The previous Admin App contains known incorrect business logic. It is a reference for discovering existing features and technical implementation details only. It is NOT an authority for correctness of business rules, financial calculations, accounting treatment, pricing, commission, profit, COD, stock, payment, settlement, refund, delivery or other business decisions.

Mandatory rules:
1. Implement business logic only according to the NEW APP rules in Target `docs/BUSINESS_RULES.md`, the Target Master Instruction, explicit latest owner decisions and approved Target architecture.
2. If legacy business logic conflicts with, differs from, or is not explicitly confirmed by NEW APP rules, do not migrate or reuse that logic. Rebuild the behavior under NEW APP rules.
3. Treat legacy calculations, statuses, defaults, data mappings and workflows as untrusted until independently matched to an approved NEW APP rule and current backend contract.
4. Never preserve an old formula merely for compatibility or because it exists in old code. Never infer a new formula from legacy behavior.
5. Reuse legacy API endpoints, provider adapters, UI behavior and technical flow only after checking security and contract compatibility. NEW APP domain rules and financial ownership remain authoritative at every boundary.
6. If a NEW APP rule is absent, ambiguous or incomplete, mark the affected behavior OPEN/BLOCKED. Do not invent policy; ask the owner only when the missing decision cannot be recovered from approved Target documents or existing owner decisions.
7. For each migrated feature with business impact, record whether legacy business logic was rejected, adapted or independently confirmed against a NEW APP rule.

**Business-behavior authority:** latest explicit owner decision → Target `docs/BUSINESS_RULES.md` → Target `MASTER_INSTRUCTION.md` → approved Target architecture/feature specification. The previous Admin App is never above these sources for business policy.


## 3. Testing and verification cadence
The current delivery priority is real application implementation, but the later owner-approved `docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md` supersedes the earlier blanket pause on routine verification.
- Run relevant local tests, lint/static analysis, compilation and builds as part of normal development; do not substitute test work for missing implementation.
- Do not claim that unrun tests/builds passed, and do not label unverified code as tested, production-verified or production-ready.
- Record implementation status honestly as CODE COMPLETE / NOT VERIFIED until the relevant checks actually pass.
- Production deployment/release, APK publication and destructive/irreversible production operations remain approval-gated.

## 4. App scope and sector separation
One Android app must contain three separately governed sectors:
1. MM BAZAAR — Own Business.
2. MM BAZAAR (Supplier) — Supplier Business.
3. MM BAZAAR (Reseller) — Reseller Business.

Implement all approved modules and their real workflows. Keep sector-specific records, permissions, calculations, workflows and ledgers separate. Shared neutral infrastructure is allowed; business ownership must not be mixed.

## 5. Business rules that must not be guessed or broken
- Supplier-collected customer COD is never MM BAZAAR Cash Received or Revenue.
- Supplier Earned Profit is recognized only when the order is Delivered and the configured/agreed commission is confirmed due.
- Unpaid earned commission remains Supplier Receivable. Actual reconciled remittance is Cash Received and reduces Receivable; it is not new profit again.
- Supplier delivery expense remains separate.
- Reseller cannot change MM BAZAAR's fixed base price. Preserve order-time base-price and reseller-margin snapshots.
- MM BAZAAR customer collections, its base-price entitlement and reseller payable/margin remain distinct.
- Never invent commission formulas, settlement timing, deductions, refund allocation, fulfillment ownership or other unresolved business policy. Preserve unresolved items as blocked instead of fabricating behavior.

## 6. Backend, data and security boundaries
- Final shared Supabase project: `bxffcrmelmrtircrmipp`. Never use the deleted/old project or create another project without explicit approval.
- Keep the Admin App, User App and Website compatible with the same shared backend while enforcing least privilege and sector boundaries.
- Use existing canonical tables and approved backend contracts. Do not create duplicate mirror tables or bypass guarded RPCs/RLS with direct privileged writes.
- Never put service-role keys, secrets or privileged credentials in frontend code or commits.
- Preserve existing data and settings. No destructive/irreversible production database changes, access lockouts, production deployment or release without explicit owner approval.
- Do not invent backend contracts or silently change financial/security behavior to make a screen appear functional. Continue other safe code work if a specific dependency is blocked.

## 7. Git and repository rules
- The only target repository is `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`; see the ABSOLUTE REPOSITORY IDENTITY LOCK at the top.
- Follow the five-branch/PR workflow in `docs/MULTI_CHAT_ORCHESTRATION.md`: each team writes only to its assigned `team/*` branch in the target repository and opens a PR to target `main`. Never write directly to `main` from a team chat.
- `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP` is a read-only legacy reference, never the destination. User App and Website repositories are read-only integration references.
- Fetch the latest target branch/file SHA before each write; explicitly pass the exact target `repository_full_name` and assigned branch. Preserve other agents' work.
- Never force-push or rewrite history. Do not create a branch/commit/PR in any repository other than the target.
- Do not add GitHub Actions workflows or trigger APK builds unless explicitly requested. Existing CI-gated auto-merge is the routine PR merge path.

## 8. New-chat continuation
At the start of a continuation, read only:
1. `docs/AGENT_HANDOFF.md`;
2. the active-module section of `PROJECT_STATUS.md`;
3. the relevant active-module entry in `FEATURE_TRACKER.md`;
4. the latest Target `main` commit and relevant source files.

Read additional documents only when the active code task depends on them or a real conflict/blocker requires it. Do not perform a full-project audit on every new chat. Do not redo completed work.

## 9. Definition of code completion
A module is CODE COMPLETE when every approved, unblocked screen, action, navigation path, domain rule, repository/backend integration, permission boundary and user-visible state in that module has been implemented in source code. A placeholder, partial screen or disconnected repository does not count.

Because routine tests/builds are paused by owner instruction, distinguish clearly:
- CODE IN PROGRESS;
- CODE COMPLETE / NOT VERIFIED;
- BLOCKED (only the specific capability whose required policy/access/backend dependency is genuinely unavailable).

Do not claim tested, accepted or production-ready without later evidence.

## 10. Owner command
“কাজ চালিয়ে যাও” means: resume the recorded active module immediately, write as much complete application code as possible, finish that module's safe approved scope, update the handoff/tracker, then continue to the next module. No repeated planning, no tiny progress reports, no unnecessary questions and no testing phase unless the owner changes this instruction.


## 11. FINAL OWNER DIRECTIVE — STRICT THREE-MODEL ISOLATION (2026-12-29)

This section supersedes any earlier wording that permits shared sector business code, shared sector repositories, shared business tables, shared business RPCs, or merely logical separation inside common business implementations.

The app remains one Android Admin App, but Own Business, Supplier Business and Reseller Business must be three independently implemented business systems:

1. Code isolation: Each model has its own feature root, screens, navigation destinations, state, controllers/view-models, domain entities, use cases, validators, business services, repositories, data sources, API/RPC clients/contracts, configuration and error handling. No model imports, invokes, mutates or depends on another model's business implementation.
2. Data isolation: Each model has its own business data namespace, tables, records, policies, database functions/RPCs, triggers, storage paths where relevant, audit records and data-access boundary. Preferred namespaces are own_business, supplier_business and reseller_business. A single shared business table distinguished only by a sector discriminator does not satisfy complete data separation.
3. Function isolation: Every business operation, calculation, lifecycle transition, pricing rule, stock operation, collection, finance action, settlement, report and policy enforcement is implemented independently within its owning model.
4. Failure isolation: A model's core workflows must remain operable when another model's module or integration is unavailable. A change or migration in one model must not silently break another model.
5. Allowed shared foundation only: Authentication identity/session, neutral app shell, design primitives, generic transport/security infrastructure and non-business utilities may be shared. Shared foundations must contain no sector-specific business conditions, mutable business state, pricing formula, finance formula or workflow logic.
6. Cross-model communication: Only explicit, versioned, narrowly scoped integration contracts/events are allowed. No direct cross-model table access and no calling another model's business function.
7. Backend boundary: Continue using only approved Supabase project bxffcrmelmrtircrmipp. Separate schemas/namespaces, grants, RLS and RPC/function ownership are required. Do not create another Supabase project. Do not destructively migrate or delete existing data/settings without approval.
8. Acceptance: Do not describe a model as independent until code dependency, data access, function, permission and failure-isolation criteria are evidenced. Folder naming alone is not proof.

This directive has higher priority than any older shared-sector architecture statement. Detailed workflows remain in docs/BUSINESS_RULES.md and docs/MASTER_ARCHITECTURE.md.


## 12. FINAL OWNER DIRECTIVE — LARGE-BATCH MODULE DELIVERY (2026-12-29)

This directive clarifies and supersedes any earlier cadence that caused tiny code slices, repeated status messages or unnecessary pauses.

1. Finish a meaningful module in one continuous work batch. Once a module is selected, implement its complete approved and unblocked scope together: domain models, business rules, validation, repository/data source, backend RPC/schema integration where safe, permissions, controller/state, all required screens, navigation, loading/empty/error/success states and related documentation.
2. Do not stop after a foundation or cosmetic slice when the remaining approved work in that same module can be implemented safely. Continue through dependent parts of the module before reporting.
3. Batch related changes. Avoid one-file-at-a-time progress reports and repeated micro-commits. Make coherent commits for substantial completed batches while preserving the latest main SHA and other agents' work.
4. No routine progress chatter. Do not send a report after each small edit. Report only after a substantial module milestone or a genuine blocker, stating what was implemented, important files changed, what remains and the next module/task.
5. No unnecessary re-audits or repeated work. Use the latest handoff, tracker, status and relevant source files to resume. Reopen only changed or uncertain areas. Never redo completed work without new evidence of a defect.
6. Continue to the next unblocked task. After a module's safe approved scope is complete, update its existing tracker/status/handoff records and continue with the next dependency-ready module in the same work session where practical.
7. Testing remains paused under the latest owner instruction. Do not run tests, builds, lint, static analysis, device checks or APK generation in this phase. Record code as CODE COMPLETE / NOT VERIFIED; do not claim verification.
8. Speed must not override business correctness, strict Own/Supplier/Reseller isolation, backend authorization, data preservation, secret protection or the requirement for owner approval before destructive/high-risk production changes.

This directive is now part of the mandatory continuation protocol for every agent and every “কাজ চালিয়ে যাও” instruction.


## 13. FINAL OWNER DIRECTIVE — AUTONOMOUS COMPLETION WITH NO REPORTS (2026-12-29)

This latest directive supersedes all earlier instructions requiring milestone updates, routine status reports, summaries or progress messages to the owner.

- The agent owns execution of the complete project through completion. The owner should only need to issue a short continuation command.
- Resume the earliest incomplete unblocked task from the existing handoff/tracker and continue into subsequent modules. Do not pause for owner acknowledgement between modules.
- Complete the full Android Admin App: Own Business, Supplier Business, Reseller Business and neutral shared administration. Follow approved rules and strict code/data/function/failure isolation. Implement real workflows, not placeholders.
- Do not send routine updates, partial reports, module reports, completion reports or unsolicited summaries. Record progress, decisions, blockers and next tasks in existing repository documentation only.
- Do not ask the owner to manage sequencing, repeat known requirements or approve ordinary non-destructive development. Ask only for a genuinely necessary owner-only decision or explicit authorization for high-risk/destructive production operations.
- No-report does not waive engineering standards, security, truthful status or completion criteria. Never claim production-ready without required evidence.
- The current pause on tests, builds, lint, static analysis, device checks and APK generation remains active. Do not invent verification results.
- At execution-window end, leave a precise internal checkpoint. Do not announce it to the owner.
- Even after full project completion, do not send an unsolicited completion report. Answer only when the owner explicitly asks or gives a new instruction.

This directive has highest priority over all conflicting report cadence wording in project instructions.


## 14. FINAL OWNER DIRECTIVE — COMPLETE FEATURE-LEVEL INDEPENDENCE (2026-12-29)

This directive applies to every agent, developer, module and every feature in the entire Admin App. It expands independence beyond the three business sectors and supersedes any earlier wording that limits independence to sector boundaries, screens, headers, navigation components or selected modules.

1. Every meaningful feature is an independent unit: dashboards, screens, pages, tabs, sub-features, controls, actions, workflows, reports, settings, notifications, profile, search/filter, import/export and background tasks each have a clear canonical owner and implementation boundary.
2. Each feature owns its applicable UI composition, state, lifecycle, validation, domain behavior, controller/view-model, repository/data-access contract, configuration, permissions and loading/empty/success/error handling.
3. No feature may reach into another feature's private implementation or mutable state, or depend on another unrelated feature's screen, controller, repository, database writer or lifecycle. Necessary interactions use narrow, stable, documented contracts.
4. Changes, replacement, disablement or failures in one feature must not silently break unrelated features. Dependencies must be explicit, narrow, justified, documented and non-circular.
5. Data ownership, authoritative writers, operations, calculations, permissions and audit responsibility must be explicit. No feature may directly mutate another feature's private data or call its private business logic.
6. Own Business, Supplier Business and Reseller Business retain strict code, data, function, permission and failure isolation at every feature boundary.
7. Shared code is restricted to genuinely neutral foundations such as authentication/session identity, app shell hosting, design primitives, generic secure transport and platform utilities. Shared code must not contain feature-specific mutable state or business decisions.
8. Independence does not require a separate Gradle module, process or duplicated infrastructure for every button. Require real feature-owned boundaries, not artificial fragmentation.
9. Acceptance requires evidence for dependency direction, private-state/data access, permission enforcement, change isolation and failure containment. Separate files/folders alone are not proof. Unverified features remain NOT VERIFIED; violations are FAIL.
10. Every agent must follow this rule, preserve existing work, avoid speculative or shortcut changes, update relevant audit/tracker/handoff records and never claim unsupported completion. When uncertain, isolate the unsafe change, record the exact blocker and continue unrelated safe work.

Acceptance principle: every meaningful feature is independently owned, independently maintainable and isolated from unrelated features, while using only explicit, justified contracts for necessary interaction. This is a project-wide architecture and execution rule, not a cosmetic UI preference.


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

## Production readiness and autonomous delivery standard (2026-12-30)

Follow docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md as the binding acceptance and execution standard. It defines agent accountability, complete business operations, feature-level acceptance, verification, backend reliability, release gates and truthful readiness status. Routine local tests/builds are expected; production release and risky/destructive production actions remain approval-gated. Documentation is not implementation evidence.

## Owner's full-scope execution authorization (2026-12-30)

The owner has granted complete project authority and explicitly instructed that routine permission must not be requested again. This authorization is recorded in `docs/OWNER_AUTHORIZATION_AND_EXECUTION_POLICY.md` and is binding for all agents.

Proceed autonomously with ordinary engineering decisions, implementation, refactoring, documentation, tests, lint, builds, APK packaging, GitHub main-branch commits, required additive database migrations, and deployment of project components in the approved ecosystem. This includes production migrations/deployment when the exact change has passed the required safety, backup/recovery, security and verification gates; do not create needless approval pauses.

The owner has also approved these Reseller policy rules: verified registered reseller identity/number required for WhatsApp intake; customer collections remain Pending Verification until evidence is checked; payout eligibility requires a Delivered Order and Reconciled Collection, with no automatic return/refund/deduction absent a separately supported rule.

Maintain strict sector/feature isolation, preserve production data, prefer additive/reversible changes, keep secrets out of source and chat, and do not incur new paid-service charges. Never invent unresolved financial policy or claim an external integration succeeded without credentials and evidence. If a specific credential, provider access or genuine business-policy fact is unavailable, document only that narrow blocker and continue all independent work.

## OWNER-AUTHORIZED FIVE-CHAT COORDINATION ADDENDUM (2026-12-30)

The owner's later explicit instruction to set up five coordinated chats supersedes any older single-writer/main-only/no-branch/no-PR instructions in this file. Follow `docs/MULTI_CHAT_ORCHESTRATION.md` and the three root coordination ledgers. The assigned chats work only on their dedicated branches: `team/own-business`, `team/supplier`, `team/reseller`, `team/backend-security`, and `team/qa-integration`. Feature teams submit PRs to `main`; no team writes directly to `main`. Chat 4 exclusively owns SQL migrations, RLS, RPCs, backend security and Edge Functions. Chats 1–3 own their respective sector client code. Chat 5 coordinates read-only review and integration by default. The advisory file lock ledger is not an atomic lock; always check it and use non-overlapping paths. This collaboration change does not relax any business, privacy, security, verification, production-data or cost safeguard. Chats are invocation-driven, not persistent background agents.
