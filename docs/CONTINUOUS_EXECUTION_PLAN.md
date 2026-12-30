# CONTINUOUS EXECUTION PLAN — CODE-FIRST DELIVERY


> **Current operating authority:** `docs/UNIFIED_OPERATING_RULES.md` and GitHub Task Registry Issue #29 govern task claims, duplicate prevention, branch ownership, continuous execution and evidence. This file remains authoritative for its specialist subject but must not override the unified operating mechanics or owner-approved business/security safeguards.

This roadmap follows the current owner instruction in root `MASTER_INSTRUCTION.md`. The command “কাজ চালিয়ে যাও” authorizes immediate continuation of actual app implementation at maximum practical speed.

## 1. Every continuation
1. Read the latest `docs/AGENT_HANDOFF.md`, active module in `PROJECT_STATUS.md`, and relevant `FEATURE_TRACKER.md) entry.
2. Check latest Target `main` and the relevant source files. Do not restart a broad audit because the conversation changed.
3. Resume the exact recorded next coding task.
4. Batch all related code for the active module: screens, navigation, state, domain rules, repositories, backend integration, permissions, validations and UI states.
5. Keep the module active until its approved, unblocked code scope is complete.
6. Update only the relevant tracker/status/handoff records and move to the next module.
7. Report only a meaningful module milestone or genuine blocker.

## 2. Routine verification is required
The owner's 2026-12-30 production-readiness directive supersedes the earlier testing pause. Run relevant unit/integration tests, lint/static analysis, compilation and routine debug builds as part of each coherent implementation batch. Do not claim a check passed unless it actually ran and passed. Device/runtime checks should be run when a suitable environment is available. Production release, APK publication, destructive production changes and risky live permission/security changes remain approval-gated.

## 3. Module completion
A module's code is complete only when all approved and unblocked screens, navigation, actions, business logic, data access, backend integration, permissions, validation and loading/empty/error states in its scope are implemented and connected. Do not move to unrelated modules while safe in-scope coding remains.

If a real backend, access or unresolved business-policy dependency blocks one capability, finish the rest of the safe module code, record the exact blocker, and continue only where the next task does not depend on it.

## 4. Product scope
Complete one Android Admin App with three separate sectors:
- MM BAZAAR — Own Business.
- MM BAZAAR (Supplier) — Supplier Business.
- MM BAZAAR (Reseller) — Reseller Business.

Reuse working code, correct incomplete code and build target-required missing features. Do not duplicate existing implementations or create placeholder functionality.

## 5. Non-negotiable safeguards
- Target repository writes: existing `main` only. No new branches, PRs, force pushes or reference-repository writes.
- Final shared Supabase project: `bxffcrmelmrtircrmipp`. No old project or new project.
- No secrets in client code. Respect RLS, guarded RPCs and sector ownership.
- Preserve production data/settings. Destructive production changes, access lockouts, deployment/release and APK builds require explicit approval.
- Preserve confirmed business rules. Never invent commission, settlement, refund, payment or fulfillment policy.
- “Code-first” does not authorize unsafe or destructive backend changes.

## 6. Honest status labels
Use:
- `CODE IN PROGRESS`
- `CODE COMPLETE / NOT VERIFIED`
- `BLOCKED`

Do not use TESTED, VERIFIED, ACCEPTED or PRODUCTION-READY without later evidence and owner-authorized verification.

## 7. Handoff
At a meaningful module boundary, update the active module, code delivered, important paths, precise remaining code gaps/blockers and next coding task in `docs/AGENT_HANDOFF.md`, `PROJECT_STATUS.md` and the existing tracker entry. Keep updates short and do not create duplicate task records.


## 8. OWNER-APPROVED STRICT ISOLATION UPDATE (2026-12-29)

This addendum supersedes any earlier instruction that permits shared sector business logic, repositories, tables or RPCs. Own, Supplier and Reseller are three separate business systems inside one Android application.

1. Each model gets its own complete code tree, UI/navigation/state, domain/use cases, validation, services, repositories, data sources, API/RPC contracts and settings.
2. Each model gets its own database namespace, tables, functions/RPCs, triggers, grants, RLS, records and audit data within approved Supabase project bxffcrmelmrtircrmipp.
3. No cross-model business imports/calls, shared calculations, shared ledgers or shared mutable business state.
4. Only neutral infrastructure can be shared. Cross-model communication must use explicit versioned integration contracts/events.
5. Existing code and data must be preserved while the new boundary is implemented. No destructive production changes without owner approval.
6. Track independence as a separate acceptance gate. Do not call the architecture implemented/verified until code dependency, data/RLS, function and failure-isolation evidence is recorded.
7. Continue module implementation in the active order. Complete safe in-scope work, and incorporate isolation refactoring in the relevant module rather than restarting a broad audit.


## 9. FINAL OWNER DIRECTIVE — COMPLETE MODULE BATCHES, NO MICRO-REPORTS (2026-12-29)

The owner has clarified that delivery must not be split into tiny incremental slices when the related work can be completed together.

- Select the earliest incomplete, unblocked module from the current tracker and keep working inside that module until its full safe, approved code scope is implemented.
- Deliver the full vertical slice in one coherent batch: domain/business rules, validation, data/repository, backend integration, permissions, controller/state, screens/navigation and all relevant UI states. Include required backend migrations and documentation when they are part of the module.
- Do not report a foundation-only or partial slice as a module milestone while approved dependent work remains implementable.
- Do not stop for repeated plans, tiny progress updates, cosmetic-only changes or avoidable re-audits.
- Commit coherent substantial batches, not a sequence of trivial edits. Preserve existing work and use latest file SHA for every main-branch write.
- After the module batch, update its existing tracker/status/handoff entry once with accurate scope and limitations, then continue to the next unblocked module where practical.
- User-facing reporting happens only at a substantial module milestone or genuine blocker. State the actual work, key files, remaining gaps and next task briefly.
- The current owner instruction pauses tests, builds, lint, static analysis, device checks and APK generation. Record unverified code honestly as CODE COMPLETE / NOT VERIFIED.
- Strict sector isolation, correct financial ownership, backend security, no secrets in frontend and production data safety remain mandatory. Speed is not permission to guess business policy or make destructive changes.

This section takes precedence over any older cadence wording that would encourage frequent small reports or stopping after a partial implementation slice.


## 10. FINAL OWNER DIRECTIVE — AUTONOMOUS EXECUTION / NO USER-FACING REPORTING (2026-12-29)

This section overrides every earlier reporting cadence in this plan.

1. The agent is responsible for completing the full project end-to-end, not merely the current module. Continue through Own Business, Supplier Business, Reseller Business and neutral administration using approved requirements.
2. “কাজ করেন” authorizes immediate resumption from the earliest incomplete unblocked task in the current handoff/tracker. Do not ask permission between normal tasks or modules.
3. No routine progress update, partial report, module milestone report, completion report or unsolicited summary is allowed. Record changes, status, blockers and next task in existing project files only.
4. Do not ask the owner to repeat known instructions or make ordinary implementation choices. Escalate only a true owner-only policy decision or approval-gated risky/destructive production action, while continuing unrelated safe work.
5. Full completion criteria, strict isolation, security, financial correctness and truthful evidence remain unchanged. Silence is not permission to lower quality or claim completion without evidence.
6. Routine tests, builds, lint and static analysis are authorized and expected under the 2026-12-30 production-readiness directive. Do not claim unrun checks passed. Production release and APK publication remain approval-gated.
7. At execution-window end, update existing handoff/tracker files with exact resume location and next task, then stop without a user-facing report.
8. Do not send an unsolicited report even when all project work is complete. Respond only to a direct owner question or new instruction.


## Final product ownership and experience directive (2026-12-30)

The agent is accountable for autonomous end-to-end delivery, not merely advice or small isolated code edits. On a generic “কাজ করো” / “কাজ চালিয়ে যাও”, inspect the latest handoff/tracker, select the earliest safe unblocked capability and implement a coherent batch. Do not require the non-coding owner to manage code, files, builds or routine decisions.

Use `docs/COMPLETE_CAPABILITY_CATALOG.md` as the full operational scope inventory and `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md` as the binding UI/UX quality bar. For each capability, implement real behavior and states, backend/permission contracts, auditability, tests and documentation as applicable. Never equate a polished screen with a complete workflow.

Preserve current repository safety and production approval gates. Verification is mandatory before production-ready claims even if routine verification is deferred by a prior owner instruction; record any deferred check honestly and schedule the verification gate rather than silently treating it as passed.

## Production-readiness execution gates (2026-12-30)

Use docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md as the execution contract. For each active module, complete the whole safe vertical slice, run relevant local tests/lint/compile/build checks, fix regressions caused by the work, and record exact evidence. Keep the tracker granular by capability and distinguish CODE COMPLETE / NOT VERIFIED from VERIFIED and ACCEPTED. Production deployment/release, destructive production changes and unresolved owner-only business decisions remain approval-gated. At runtime end, leave a reproducible checkpoint and exact next task.

## Owner's full-scope authorization (2026-12-30)

The owner has granted complete MM BAZAAR project authority and explicitly directed that routine permission must not be requested again. This supersedes earlier wording in this plan that required repeated owner approval for normal project operations.

Agents may autonomously implement and commit code/docs, run CI/tests/lint/builds, package APKs, apply required additive production migrations and deploy project components in the approved ecosystem after exact-change review, backup/recovery preparation, security checks and applicable verification. Preserve production data and prefer reversible/idempotent changes. Do not create avoidable data loss.

The owner approved the following Reseller rules: WhatsApp intake requires a verified registered reseller identity; customer collection remains Pending Verification until payment evidence is checked; payout eligibility requires a Delivered Order and Reconciled Collection; no automatic return/refund/deduction is allowed without a separately supported rule.

Do not request routine permission again. Missing credentials/provider access or genuinely undefined business-policy facts remain narrow technical/policy blockers. Do not incur new paid-service charges, expose secrets, bypass security controls or invent financial rules. See `docs/OWNER_AUTHORIZATION_AND_EXECUTION_POLICY.md` for the complete binding authorization.

## 11. OWNER-AUTHORIZED FIVE-CHAT EXECUTION ADDENDUM (2026-12-30)

The newer owner request supersedes earlier rules in this plan that require all writes to `main` and prohibit branches/PRs. Follow `docs/MULTI_CHAT_ORCHESTRATION.md`: Chats 1–5 work only on their assigned branches, claim tasks and exact file paths in the shared ledgers, and submit reviewed PRs to `main`. Backend schema/security belongs to Chat 4; sector client implementation belongs to Chats 1–3; Chat 5 coordinates QA/review/integration. Never let multiple teams edit the same path. The lock ledger is advisory and must be reconciled with GitHub branch/PR state. This is an invocation-based collaboration setup, not a persistent daemon or guarantee of simultaneous execution. All existing product, financial, security, data-preservation and no-paid-service requirements remain in force.
