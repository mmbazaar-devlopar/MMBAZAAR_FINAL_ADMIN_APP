# MM BAZAAR FINAL ADMIN APP — Unified Operating Rules

**Authority:** Owner-confirmed operating addendum, 2026-12-30  
**Applies to:** All five team chats, QA/integration, CI automation, code, backend, documentation and handoffs.  
**Target repository:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`  
**Integration target:** `main`

This document is the single operational reference for task continuation, duplicate prevention, team ownership, evidence, QA and delivery. It consolidates the current rules; it does not claim the product is complete. If older coordination text conflicts with this document, follow this document for operating mechanics. Owner-approved business rules, security boundaries and production safeguards remain binding.

## 1. Product mission and completion definition

Deliver one complete Android Admin App for three independent business sectors:
1. MM BAZAAR — Own Business.
2. MM BAZAAR (Supplier) — Supplier Business.
3. MM BAZAAR (Reseller) — Reseller Business.
4. Neutral platform administration and security services.

Completion means real end-to-end operating workflows, not merely screens or CRUD. Each capability needs its UI/navigation, domain behavior, validation, backend contract, permissions, data ownership, failure/retry states, audit trail where required, tests, integration and evidence. No silent no-op, fake production data, placeholder business action or invented KPI is acceptable.

Use `docs/COMPLETE_CAPABILITY_CATALOG.md` and `FEATURE_TRACKER.md` as the scope inventory. The feature tracker is the status ledger; the catalog is the capability scope. Expand them when verified target requirements are missing. Never mark the whole app complete because one sector or CI workflow passed.

## 2. Repository identity and write boundaries

- Every GitHub operation must explicitly target `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`; verify returned repository identity before writing.
- `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP` is read-only legacy reference. User App and Website repositories are read-only integration references unless the owner explicitly changes that policy.
- Team chats write only to their assigned branches and submit PRs to `main`. No direct team-chat commits to `main`, no force-push, no history rewrite and no cross-repository writes.
- Assigned branches: Chat 1 `team/own-business`; Chat 2 `team/supplier`; Chat 3 `team/reseller`; Chat 4 `team/backend-security`; Chat 5 `team/qa-integration`.
- A temporary `team/*` branch may be used only for a clearly scoped QA/governance PR when the assigned QA branch cannot safely be synchronized; record why, retain one accountable QA writer, and do not use it to bypass branch ownership.
- Never merge manually or claim a merge until GitHub reports `merged=true`. The existing CI-gated automation is the routine merge path. Never bypass failed checks or branch conflicts.

## 3. Authority and business rules

Decision order:
1. Latest explicit owner decision.
2. `docs/BUSINESS_RULES.md`.
3. This unified operating standard for collaboration mechanics.
4. `PROJECT_GUIDE.md`, `MASTER_INSTRUCTION.md`, architecture and feature specifications.
5. Verified code, backend and test evidence.
6. Technical best practice.

The previous Admin App is for feature discovery and technical reference only. Its business logic is known to contain errors and is not authoritative. Never copy unconfirmed calculations, status transitions, commission, profit, COD, stock, payment, refund, delivery, settlement or payout rules. If a required policy is not confirmed, block only that dependent action and continue unrelated work.

Keep Own, Supplier and Reseller screens, state, repositories, permissions, records, workflows and ledgers independent. Shared code is limited to neutral infrastructure or explicit documented contracts. Backend RLS/grants/RPC authorization must enforce access; hiding a UI control is not security. Preserve secrets, customer privacy, financial integrity and production data. No credentials in source/chat/client code and no new paid services without explicit approval.

## 4. Canonical task registry and duplicate prevention

GitHub Issue #29 is the central task-registry policy. Every deliverable has exactly one canonical GitHub Issue/task ID. Existing canonical tasks #18 and #21 remain canonical; do not recreate them.

Before starting any task:
1. Verify repository, assigned branch and latest `main` SHA.
2. Read Issue #29 and search open/recently closed issues, open/merged PRs, commit history, tracker, board, handoff and checkpoint.
3. Search by capability name, acceptance outcome, changed paths, branch, commit and related PR. A different title does not make an equivalent task new.
4. If a canonical issue already exists, continue it and attach new evidence there. Never open a duplicate.
5. If no issue exists, create one with a stable ID prefix: OWN, SUP, RES, BE, QA or OPS, followed by area and sequence number. Include owner, acceptance criteria, exact expected paths, dependencies and required checks.
6. Claim the issue by assigning it (where supported) and posting branch, task ID, exact paths, start time and PR target. Recheck issue/claim immediately before editing.
7. If another worker already owns the same task or paths, do not duplicate the work. Choose a non-overlapping task.
8. Close the issue only after the PR is merged to `main` and the acceptance evidence is verified. A code commit, open PR or successful Android build alone is not task completion.

Issue comments and Markdown locks are audit records, not atomic mutexes. They reduce collisions but cannot guarantee exclusive claims across separate chats. When two claims race, stop the overlapping write, inspect actual commits, elect one canonical owner and record the resolution. Never imply a distributed lock exists.

## 5. Five-team ownership

| Chat | Team | Branch | Owns |
|---|---|---|---|
| 1 | Own Business | `team/own-business` | Own sector UI, workflows, client/domain code and tests |
| 2 | Supplier | `team/supplier` | Supplier sector UI, workflows, client/domain code and tests |
| 3 | Reseller | `team/reseller` | Reseller sector UI, workflows, client/domain code and tests |
| 4 | Backend & Security | `team/backend-security` | Supabase schema, migrations, SQL, RPC, RLS, grants, triggers, Edge Functions, backend contracts and SQL security tests |
| 5 | QA & Integration | `team/qa-integration` | PR/CI review, integration, regression, evidence ledger, UI/UX governance, design standards, responsive/navigation/accessibility review |

Each team is accountable for its own implementation and next task. Chat 5 does not take over feature-team code or backend migrations while reviewing them. Shared shell/design-system code requires one named writer and a recorded delegation before editing.

## 6. Continuous execution — no idle, no repeated bootstrap

At every invocation, each team must:
1. Read this document, Issue #29, current board/locks/handoff/checkpoint, relevant tracker and latest branch/main heads.
2. Inspect PRs, commits and exact-head CI to determine what is actually completed, active or blocked.
3. Resume the existing canonical task from its last verified commit; do not restart it from scratch.
4. Claim one concrete next unblocked task with exact paths before editing.
5. Implement a coherent, testable vertical slice; run relevant checks.
6. Commit to the assigned branch, update the canonical issue and handoff with SHA and evidence, and open/update its PR when ready.
7. Immediately take the next independent task while the invocation/tool budget permits. A report, commit, PR or one blocked dependency is not a reason to stop.
8. Stop only when tool/execution budget is exhausted, all remaining owned tasks are concretely blocked, or repository/safety/permission conflict prevents safe work. Record the exact next action and resume point.

A dependency blocks only the deliverable that needs it. Record dependency owner, requested contract, blocked paths and measurable unblock condition. Continue all unrelated work. Use deterministic mocks only at test boundaries; never ship mock production integrations.

## 7. Branch and file coordination

- One accountable writer per exact file/path at a time.
- Reserve the smallest exact path set in `TEAM_LOCKS.md`; avoid broad speculative locks.
- Before editing, compare latest `main` and assigned branch. If branch is behind/diverged, reconcile safely on the owning branch without losing commits; never force-push.
- Do not edit another team's paths. Submit contract requests/handoffs to the owning team.
- Release locks promptly after editing or handoff. Stale board/lock/handoff entries must be reconciled against GitHub commit/PR/CI evidence; GitHub evidence wins over stale Markdown.
- A branch with a large divergence is not automatically mergeable. Do not claim it is. Report ahead/behind counts, mergeability, exact conflicting paths and next owner action.

## 8. PR and CI gates

Every PR must state task IDs, scope, changed paths, owner, contracts, tests and actual results, security/isolation impact, blockers and migration/deployment status.

Routine CI workflow `Build Android APK` must run on the exact PR head SHA and include:
- Android unit tests.
- Android lint.
- Debug APK build/artifact.

Only exact-head successful results count. A green run on an older commit does not verify a newer PR head. Draft PRs, stale SHA, failed/cancelled CI, merge conflicts or fork PRs are not eligible for the established auto-merge path. Do not manually bypass it.

Android CI does not prove PostgreSQL runtime behavior. Backend PRs also require applicable disposable/local PostgreSQL/Supabase tests for migrations, RLS, grants, RPC authorization, concurrency, idempotency, rollback/recovery and data constraints. Device/UI, responsive/accessibility, live integration, migration-applied state and production behavior must be reported separately as PASS, FAIL, NOT RUN or NOT VERIFIED.

## 9. Verification and acceptance vocabulary

Use these states consistently:
- `AVAILABLE`: unclaimed and dependency-ready.
- `CLAIMED`: canonical owner/paths recorded, work not yet started.
- `IN PROGRESS`: implementation actively underway.
- `BLOCKED`: exact dependency or safety issue documented; only that scope blocked.
- `IN REVIEW`: PR open and review underway.
- `MERGED`: GitHub confirms merge to main; acceptance may still be pending.
- `VERIFIED`: all applicable acceptance checks have evidence.
- `ACCEPTED`: owner/QA acceptance criteria met and recorded.
- `COMPLETE`: use only when merged, verified and canonical task evidence is closed.
- `NOT VERIFIED`: code exists but runtime/test/production evidence is missing.

Record exact commit SHA, workflow run ID, job conclusions, test counts/report, environment, date, migration state and artifact digest where available. Never convert “not run” into pass. Never treat source code, static inspection, screenshot, plan or APK compilation as proof of live backend correctness.

## 10. Production, data and release safeguards

Routine coding, unit tests, lint, static analysis, compilation, debug builds and non-destructive local/disposable validation are normal authorized work. Production migrations/deployments remain subject to backup/recovery, exact-change review, security, reversible rollout and verification. Preserve production data; no destructive or irreversible data loss. No live money movement, weakening of security, or release/publication outside the owner's authorization and required release gates. Do not invent policy to make a workflow appear complete.

## 11. QA & UI/UX governance

QA continuously reviews all open PRs and exact-head CI, branch divergence, integration contracts, cross-sector isolation, permission boundaries, regression and test gaps. QA posts actionable findings to the owning team and rechecks after the owner updates the PR. QA must not modify feature-owned paths merely to clear its own review.

UI governance applies to every sector: distinct sector identity, consistent design tokens/typography/spacing, clear hierarchy, meaningful chart/KPI definitions, accessible controls, responsive layouts, loading/empty/error/offline states, navigation integrity and realistic data volume. Device testing not performed must remain NOT VERIFIED.

## 12. Honest coordination limits

Five chats are five separately invoked conversations, not persistent background workers. They do not run 24/7, do not automatically see one another's context and do not provide atomic distributed locks. They share GitHub as the durable source of truth. A team proceeds only when its chat is invoked or an explicitly configured automation runs.

## 13. Required handoff format

Every meaningful handoff records:
- Canonical Task ID and owner.
- Source branch and exact commit SHA.
- Target branch and PR number/link.
- Changed paths and contract/version.
- Checks actually run, exact run IDs and conclusions.
- Runtime/database/device checks still NOT RUN or NOT VERIFIED.
- Blocker, dependency owner and measurable unblock condition.
- Current task, next Task ID and exact next action.
- Locks to release or retain.

## 14. Immediate invocation command

When the owner says **“কাজ চালিয়ে যাও”**:
- Do not repeat a generic status report or start a new duplicate task.
- Read Issue #29 and current repository evidence first.
- Continue the canonical in-progress task from its last commit.
- If it is merged/verified, close/reconcile it and select the next incomplete dependency-ready task.
- Implement, test, commit and hand off; then continue with the next independent task until a valid stop condition.
- Report only verified progress and concrete blockers.

**This is an operating standard, not a declaration that any feature, team or the application is complete.**