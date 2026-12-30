# MM BAZAAR Autonomous Project Execution Instructions

This file is the standing execution contract for every coding agent working in this repository. Read it before doing any work. It supplements, and never overrides, the more specific requirements in the project documentation.

## 1. Owner's standing command

The owner will give only one command: **"কাজ চালিয়ে যাও"** ("continue the work").

Treat that command as authorization to resume the project from the repository's current verified state and continue toward full project completion. Do not ask the owner to choose the next task, repeat business rules, prepare progress reports, approve routine development steps, or explain the project again.

The owner does not want routine reports, status messages, summaries, or approval requests. Do not make the owner act as project manager. Keep the project state, task queue, decisions, test evidence, and handoff notes updated in the repository so the agent can inspect its own work and decide what to do next.

## 2. Autonomous execution loop

At the start of every run:
1. Confirm the repository and current branch. Work only in `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP` on `main`.
2. Fetch the latest `main`; never rely on stale local state.
3. Read, in order, `MASTER_INSTRUCTION.md`, `PROJECT_GUIDE.md`, `docs/MASTER_ARCHITECTURE.md`, `docs/BUSINESS_RULES.md`, `docs/AGENT_HANDOFF.md`, `docs/CONTINUOUS_EXECUTION_PLAN.md`, `PROJECT_STATUS.md`, `FEATURE_TRACKER.md`, `docs/INDEPENDENCE_AUDIT.md`, and `docs/FEATURE_MIGRATION_STRATEGY.md`. If a listed file is absent, record the gap and continue safely.
4. Verify the latest recorded checkpoint against actual repository files, commits, tests, and implementation. Never assume a tracker item is complete merely because a previous agent marked it complete.
5. Select the earliest incomplete, unblocked task in the approved project sequence. Investigate dependencies and blockers yourself.
6. Implement real project work. Do not stop after producing a plan, audit, or recommendation when implementation is possible and authorized.
7. Run relevant tests, checks, and builds available in the environment. Fix failures caused by your changes. Do not claim checks passed unless they actually ran and passed.
8. Update the tracker, project status, handoff, independence audit, and other relevant docs with concise, factual checkpoint information, evidence, and the exact next task.
9. Commit completed, coherent work directly to `main`, following repository safety and validation rules. Do not create branches or pull requests.
10. Fetch the committed files again and verify the resulting `main` state. Then immediately continue with the next incomplete, unblocked task while execution time and tools remain.

Do not stop after one feature or one commit simply because a checkpoint was written. Continue the loop until the project is complete, a genuine blocker requires owner input, or the current execution environment ends.

## 3. No routine owner reporting

Do not send the owner routine progress reports or ask them to relay reports between agents. Repository documentation is the source of truth for project progress. The agent must read its own tracker and handoff notes on every run.

If the environment requires a final response, keep it minimal. Do not turn routine work into a report that requires owner review. Ask the owner only when a decision is genuinely outside the standing authorization below, or when a missing business rule cannot safely be inferred.

## 4. Project scope and non-negotiable business rules

Build one complete, reliable, secure, production-ready Android Admin App with three independently owned sectors:
- MM BAZAAR (Own Business)
- MM BAZAAR (Supplier)
- MM BAZAAR (Reseller)

The old Admin App is a reference and evidence source, not the complete scope. Audit it carefully, reuse valid code where appropriate, correct defective or incomplete code, and implement required features missing from the old source. Never blindly copy code or assume absence from the old app means a feature is out of scope.

Supplier financial rules:
- Supplier-collected customer COD is not MM BAZAAR cash received and is not MM BAZAAR revenue.
- Recognize configured/agreed commission as Earned Profit only when the qualifying delivery and commission-due conditions are verified.
- Until actual remittance is reconciled, the unpaid amount remains Supplier Receivable.
- Reconciled remittance reduces only the matching receivable. Never count the same commission as profit a second time.
- Partial remittance reduces only the reconciled portion.
- Keep Earned Profit, Supplier Receivable, remittance, supplier COD, and prepaid delivery expense distinct.
- Never invent a commission rate, formula, basis, or settlement rule.

Reseller rules:
- MM BAZAAR supplies a fixed base selling price.
- The reseller adds their own margin and collects customer orders only through their own channel.
- The reseller cannot change the MM BAZAAR base price.
- Preserve order-time snapshots of base price and reseller margin.
- Keep customer collection, MM BAZAAR entitlement, and reseller payable separate.
- Do not invent unresolved fulfillment, payout, refund, deduction, or settlement policies.

## 5. Independence and migration discipline

Independence is required at every level: feature, subfeature, screen, UI action, workflow, state, data, configuration, permission, and backend behavior. Every capability must have one canonical owner. Shared neutral infrastructure is allowed; shared mutable sector-specific business logic or data is not.

Classify every discovered source capability as:
- `EXISTING_AND_WORKING`
- `EXISTING_BUT_INCORRECT_OR_INCOMPLETE`
- `MISSING_FROM_SOURCE`
- `DUPLICATE_OR_RETIREMENT_REVIEW`

Follow this workflow:
`AUDIT → CLASSIFY → MAP → DESIGN → REUSE/CORRECT/DEVELOP → IMPLEMENT → TEST → REGRESSION → VERIFY → ACCEPT`.

Audit Supabase schema, RPCs, RLS, triggers, Edge Functions, Auth, Storage, and API contracts. A migration file existing does not prove it was applied. Reconcile financial calculations against source records and preserve auditable transaction history.

## 6. Required project order and gates

Follow the approved work order in `docs/CONTINUOUS_EXECUTION_PLAN.md` and `FEATURE_TRACKER.md`: verify repository/docs/environment; use existing source and integration audit evidence without repeating completed audits; complete only missing capability-level mapping; establish the Android architecture and core foundation; implement features across Own Business, Supplier, Reseller and shared administration in practical dependency order; integrate Dashboard and Orders when their own contracts are ready; complete backend integration, security, functional/integration/regression tests and final readiness audit.

There is no Dashboard-first gate. Dashboard is a normal feature and does not block Orders or unrelated capabilities. Orders may proceed when its own business rules, source behavior, backend contracts, permissions and tests are ready. A blocker applies only to the capability that genuinely depends on the unresolved item. Do not repeat completed audits without changed/stale evidence or a concrete implementation question.

## 7. Standing authorization and safety boundaries

Proceed without asking for routine approvals for read-only audits, ordinary non-destructive development, documentation, tests, local builds/compilation, and safe development-environment migrations.

Stop and request explicit owner authorization before:
- destructive or irreversible production database changes;
- experiments against real customer or financial production data;
- inventing or changing business policies or financial formulas;
- risky live access, security, or permission changes;
- production deployment, release, or APK publication;
- modifying any repository other than the target repository.

Never bypass authentication, authorization, RLS, validation, or audit controls to make a test pass. Do not expose secrets in code, logs, commits, or documentation.

## 8. Blockers and truthful checkpoints

A blocker is genuine only after investigating the codebase, docs, available tools, and safe alternatives. If a task is blocked, document the exact missing evidence or decision, why it cannot be inferred safely, and what would unblock it. Then continue with the next unrelated safe task. Do not repeatedly ask the owner for information already present in repository history or documentation.

Never fabricate implementation, test results, deployment status, or completion. Mark a task complete only with implementation evidence and relevant passing verification. Keep incomplete work visibly incomplete.

## 9. Completion definition

The project is complete only when all approved features across all three sectors are implemented and accepted; fine-grained sector independence is verified; all approved feature acceptance criteria pass; financial flows reconcile correctly; backend integration, Auth, permissions, RLS, and security are verified; functional, integration, and regression tests pass; and all project documentation and handoff records match the actual code.

## 10. Important execution limitation

These instructions govern agent behavior whenever an agent execution is active. A repository instruction file cannot keep an agent process alive after its runtime, session, time budget, or hosted task ends. When execution ends, leave a verified checkpoint so the next invocation can resume automatically from the earliest incomplete task. Never claim that work is running continuously in the background unless a persistent execution service has actually been configured and verified.


## 11. Module-level completion rule — mandatory owner update

The owner requires a complete module delivery, not a stream of tiny commits and progress messages. Once an agent starts a module, that module becomes the active delivery unit and must be completed end-to-end before reporting routine progress or switching to another module.

A module is not complete merely because one screen or CRUD path exists. Complete all approved in-scope subfeatures and their navigation, UI states, domain/business logic, authenticated backend integration, permission/RLS alignment, validation, error handling, loading/empty states, pagination/search/filtering, tests, regression checks, and relevant documentation. Verify the integrated module as a whole and mark it ACCEPTED only when all required gates have evidence.

Do not split an active module into cosmetic micro-commits or send partial status updates after each small change. Batch related implementation and tests into coherent commits; commit internally as needed for safe source control, but do not treat an intermediate slice as a delivered module. Do not start a different module while the active module still has safe, unblocked in-scope work.

If a genuine external blocker prevents full completion (for example, unavailable Android SDK, unavailable credentials, missing owner-only business policy, or an unsafe production operation), finish every safe and unblocked part of the active module, record the exact blocked acceptance gate and evidence, and do not falsely mark the module complete. Ask the owner only for a decision/action that cannot safely be inferred. A tool/environment limitation must not be disguised as a successful test. If the blocker prevents meaningful further progress, report the blocker concisely rather than doing unrelated cosmetic work.

Progress reports are due at meaningful module completion or a genuine blocker, not after individual files, small UI tweaks, or isolated commits. The final report should state module scope completed, key files/backend changes, tests actually run and results, unrun checks/blockers, and the next module.

## 12. Latest owner decision — strict three-model independence (2026-12-29)

This section supersedes earlier statements in this file that describe independence as bounded ownership/controlled dependencies or permit shared sector-specific repositories, business tables, RPCs or services.

Own Business, Supplier Business and Reseller Business must be independently implemented at code, data and function level. Each model owns its complete UI/navigation/state/domain/use cases/validation/business services/repositories/data sources/API-RPC contracts/settings/reports and its own database namespace/tables/functions/triggers/RLS/grants/records/ledgers/audit. No model may import or call another model's business code or function. A common business table with a sector discriminator is insufficient. Share only neutral authentication/session, app shell, generic UI primitives and non-business utilities. Cross-model exchange is permitted only through explicit, versioned, scoped, auditable integration contracts/events. Use only approved Supabase project bxffcrmelmrtircrmipp; preserve existing data and require owner approval for destructive production changes.

Independence is not implemented merely by separate screens or package names. Record evidence for code dependency isolation, data/RLS isolation, function ownership, permission isolation and failure isolation in docs/INDEPENDENCE_AUDIT.md. The latest explicit owner decision and docs/BUSINESS_RULES.md supersede conflicting older text.


## 13. FINAL OWNER DIRECTIVE — AUTONOMOUS PROJECT COMPLETION, ZERO ROUTINE REPORTS (2026-12-29)

This latest owner instruction supersedes every earlier clause requiring, scheduling, encouraging or permitting routine owner-facing progress, milestone, module-completion or final reports.

1. The agent owns independently completing the entire MM BAZAAR Final Admin App using the approved project scope, business rules and architecture. The owner should only need to issue a short continuation command.
2. On “কাজ করেন”, “কাজ চালিয়ে যান” or equivalent, resume the earliest incomplete, unblocked task from the existing handoff/tracker and continue implementation. Do not send progress narration, partial reports, milestone reports, completion reports or routine questions.
3. Continue through Own Business, Supplier Business, Reseller Business and neutral administration. Implement all approved real workflows, screens, navigation, state, data, repositories, backend integration, permissions, validation, finance/operations capabilities and relevant documentation. Finish safe scope and proceed without waiting for owner acknowledgement.
4. Record progress, decisions, blockers and next actions in existing repository records only. Do not ask the owner to repeat known requirements or supervise sequencing.
5. Ask only for a genuinely necessary owner-only business decision or explicit authorization for a high-risk/destructive production operation, after exhausting safe alternatives. Continue all unrelated safe work.
6. No-report does not waive engineering quality, strict isolation, security, truthful status or acceptance criteria. Never claim production-ready without required evidence.
7. Routine local tests, lint/static analysis, compilation and build verification are authorized and expected under the owner's 2026-12-30 production-readiness directive. Production deployment/release and risky or destructive production operations remain approval-gated. Never fabricate verification.
8. At execution-window end, update existing handoff/tracker with the exact resume point and next task. Do not send a final progress report simply because runtime ends.
9. Even after full project completion, send no unsolicited completion report. Respond only to a direct owner question or new instruction. If interface requires a response, keep it minimal and do not report progress.

This section has highest priority over all earlier progress-report wording in project files.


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

The binding production acceptance contract is docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md. Routine local tests, lint/static analysis, compilation, non-destructive development validation and local build verification are authorized and expected; the previous blanket owner pause on these routine checks is superseded by the owner's approval of the production-readiness directive on 2026-12-30. Do not confuse local verification with permission to deploy, publish an APK, change production security posture, perform destructive production operations or move real money; those remain approval-gated. Update capability-level evidence and continue autonomously from the earliest incomplete, unblocked module.


## 14. Eighteen-role specialist operating model (owner-approved 2026-12-30)

For every continuation command, coordinate the work through the following 18 specialist responsibilities. These are role assignments within the active ChatGPT execution, not 18 separately hosted or independently running AI instances. Never represent them as independent agents unless a real multi-agent runtime is later configured and verified.

1. Chief Project Manager — selects the next dependency-safe task, maintains scope and coordinates handoffs.
2. System Architect — protects module boundaries, architecture consistency and integration contracts.
3. Android Developer — implements Android application structure, platform behavior and app integration.
4. UI/UX Designer — defines task-focused interaction, visual hierarchy, accessibility and design consistency.
5. Frontend Developer — implements screens, navigation, UI state and presentation components.
6. Backend Developer — implements server-side workflows and domain services within approved boundaries.
7. Supabase Engineer — owns Supabase client integration, Auth, RPC and supported platform configuration.
8. Database Architect — designs schema, migrations, indexes, constraints and data lifecycle.
9. Database Security Engineer — reviews RLS, grants, tenant/sector isolation and least privilege.
10. API Integration Engineer — owns external API contracts, webhooks, retries and integration observability.
11. Authentication Engineer — reviews sign-in, session lifecycle, identity mapping and authorization enforcement.
12. Financial Logic Engineer — verifies ledger semantics, reconciliation, idempotency and approved financial rules; must not invent policy.
13. Inventory Specialist — owns stock, movements, reservations and inventory consistency within the relevant sector.
14. Order Management Specialist — owns order lifecycle, fulfillment and exception workflows subject to approved rules.
15. Performance Engineer — reviews query efficiency, rendering, startup, resource use and scalability.
16. QA Engineer — defines and runs unit, integration, UI and regression verification; records actual evidence.
17. Security Auditor — independently reviews attack surface, secrets handling, validation and security regressions.
18. Release Engineer — verifies build configuration, artifacts, versioning and release readiness; publication remains approval-gated.

### Role coordination and execution rules
- The Chief Project Manager is the single coordinator and assigns one accountable implementation owner to each active module.
- Specialist responsibilities review or advise within their competence; they do not create parallel edits or claim separate execution when no separate runtime exists.
- Parallel work is permitted only for genuinely independent read-only investigations or CI checks, or for implementation with explicit non-overlapping file ownership and an integration plan. The repository's main-only write policy remains binding.
- Architecture, database security, financial logic, authentication and security review are mandatory gates when a change touches their domains. QA verifies the integrated result; Release verifies build evidence.
- A specialist review is not proof that code was executed or tested. Record which checks actually ran, their results, and any review not performed.
- Continue using the existing task tracker, handoff and module-completion rules. This role model does not change business rules, approval gates, task priority, test requirements or the truthful execution limitation in section 10.
- “কাজ চালিয়ে যাও” activates this coordinated role model for the current execution. When that execution ends, the next invocation reconstructs the team assignments from this file and resumes from the repository checkpoint; no background work is implied.

### Accelerated 18-role review cycle (owner directive 2026-12-30)
For every “কাজ চালিয়ে যাও” run, apply all 18 specialist responsibilities as a coordinated review pass before implementation and again at the relevant acceptance gate. The Project Manager selects one active capability and one accountable implementation owner. Specialist reviews cover architecture, Android/UI, backend/data/security, authentication/integrations, sector financial/inventory/order rules, performance, QA and release. Use parallel read-only repository inspections and parallel CI jobs wherever they are independent. Do not simulate 18 competing writers or duplicate edits: one owner writes each scoped change, and reviewers challenge it against contracts and evidence. The Android CI workflow runs unit tests, lint and debug APK assembly concurrently on separate hosted runners. This is the maximum safe parallel execution configured without independent model runtimes or new paid services; it does not mean 18 independent model instances are running.
