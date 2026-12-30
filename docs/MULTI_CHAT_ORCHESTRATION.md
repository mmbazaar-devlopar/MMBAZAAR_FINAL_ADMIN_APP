# MM BAZAAR Multi-Chat Orchestration

> **Current authority:** Read `docs/UNIFIED_OPERATING_RULES.md` and GitHub Issue #29 first. They define the canonical task registry, duplicate prevention, branch/file coordination, exact-head verification and stop conditions. Older bootstrap instructions are historical where they conflict. GitHub evidence supersedes stale board/lock/handoff text.

**Status:** Active operating protocol, owner-authorized 2026-12-30.
**Repository:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`
**Integration branch:** `main`



## ABSOLUTE REPOSITORY IDENTITY LOCK — MANDATORY FOR EVERY CHAT

**Target repository for all five teams:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`.

Every agent must explicitly pass this exact repository identity to every GitHub read/write action, then verify the returned repository/PR URL belongs to this repository. The five assigned branches exist only here. Do not choose a repository from search results, recent items, cached chat memory or a connector default. Do not perform any write if this exact target cannot be verified; stop rather than guessing.

**Legacy reference only (read-only):** `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`. This is the previous Admin App and may be inspected only to recover existing functionality. It is never the target repository. User App and Website repositories are also read-only integration references. Never create a branch, commit, issue or PR in any reference repository.

**Mandatory first line in every newly opened team chat:**
`Work ONLY in GitHub repository mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP. Verify this exact repository before every GitHub operation. Your assigned team branch exists in this repository only. MM_BAZAAR_ADMIN_APP is read-only legacy reference, never the target. If target identity cannot be verified, stop and report; do not switch repositories.`

## Purpose and limits

This protocol lets up to five separate ChatGPT conversations contribute through isolated Git branches and reviewed pull requests. It does not create five persistent/background AI agents, guarantee simultaneous execution, or provide a transactional distributed lock. Each chat acts only when invoked. GitHub branches isolate commits; pull requests and the coordination ledger control integration.

## Team assignments

| Chat | Team | Branch | Exclusive primary scope |
|---|---|---|---|
| 1 | Own Business | `team/own-business` | Own-only Android feature code, tests and docs |
| 2 | Supplier Business | `team/supplier` | Supplier-only Android feature code, tests and docs |
| 3 | Reseller Business | `team/reseller` | Reseller-only Android feature code, tests and docs |
| 4 | Backend & Security | `team/backend-security` | Supabase migrations, SQL/RPC/RLS, Edge Functions, backend contracts and security review |
| 5 | QA & Integration / Integration Maintainer / UI/UX & Design Governance | `team/qa-integration` | App-wide design-system governance, UI/UX standards and consistency review, responsive/navigation and dashboard/chart quality review, sector-identity review, UI regression, cross-team QA and controlled integration; no feature UI implementation by default |

## Authority and conflict resolution

This addendum is the owner's newer explicit instruction and supersedes older repository instructions that require all writes directly to `main`, prohibit branches/PRs, or prohibit parallel scoped teams. The owner-approved repository and business/security rules remain binding. `main` is protected by process: team chats must not write directly to it.

Decision order: latest explicit owner decision → `docs/BUSINESS_RULES.md` → `PROJECT_GUIDE.md` / `MASTER_INSTRUCTION.md` → architecture and feature specs → verified implementation. This protocol changes collaboration mechanics only; it does not relax financial, privacy, security, isolation, migration, cost or verification safeguards.

## Required start procedure in every chat

1. Read this file, `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md`, `docs/EXECUTION_CHECKPOINT.md`, `docs/AGENT_HANDOFF.md`, and the relevant tracker/status section.
2. Fetch the latest `main` SHA and the assigned branch SHA. Never assume a previous chat's memory is current.
3. Confirm the branch matches the assignment above. Do not work on another team's branch.
4. Claim a task in `TEAM_TASK_BOARD.md` and reserve the exact files in `TEAM_LOCKS.md` before editing. These markdown reservations are advisory coordination records, not atomic GitHub locks. If another active claim conflicts, do not edit those paths; select a non-overlapping task or leave a handoff.
5. Keep work bounded to the assigned domain. For cross-domain changes, submit a contract/request to the owning team instead of editing its files.
6. Use latest file content/SHA for each write. Commit only to the assigned branch. Never force-push.
7. Before handoff, run relevant available checks, update task/lock/handoff records, and open a PR from the assigned branch to `main`. Do not merge directly from a team chat. The repository automation merges eligible PRs after the exact PR head SHA passes the required CI workflow.
8. If branch conflicts or stale-base problems arise, fetch latest state and resolve only on the assigned branch. Never overwrite another team's commits.

## Ownership boundaries

- Chats 1–3 own their sector's Android UI, visual design implementation, domain, controller, repository/client-side adapter, tests and sector docs. Chat 1 implements Own Business UI; Chat 2 implements Supplier UI; Chat 3 implements Reseller UI. Each team may change only its own sector's UI and must follow the approved shared design-system standards.
- Chat 4 owns database schema, SQL migrations, RPCs, RLS/grants/triggers, Edge Functions and backend authorization contracts. Sector chats must not edit migrations or shared backend security files.
- Chat 5 owns UI/UX & Design Governance in addition to QA/integration. It defines and maintains app-wide design-system tokens, typography, spacing, component patterns, accessibility and interaction standards; reviews UI consistency, modern dashboard/chart presentation, responsive layouts, navigation and distinct Own/Supplier/Reseller identities; and owns UI regression review. Chat 5 governs and reviews, but does not implement sector feature screens or modify feature UI while reviewing the same PR. It records standards and actionable findings for the owning feature team.
- Feature teams (Chats 1–3) implement and maintain their own pages using the approved design system. They must not edit another sector's screens or visual identity. Shared shell, global navigation and shared design-system implementation paths require an explicitly assigned single writer from Chat 5 before any edits; Chat 5 may assign that implementation task to one team, while retaining governance and review authority.
- Shared neutral Android infrastructure and root architecture/security policy require a task explicitly assigned by Chat 5 to one named writer. Never have multiple teams edit the same shared path.
- Feature teams must publish backend contract needs to Chat 4 before depending on new database behavior. Backend changes return through a PR and contract handoff.
- No team may change another sector's financial rules, ledger ownership, permissions or workflows.

## Task lifecycle

`AVAILABLE → CLAIMED → IN PROGRESS → REVIEW → MERGED → VERIFIED`

Use `BLOCKED` only for a concrete dependency or unresolved owner policy. A claim must include chat/team, task ID, branch, exact file paths, start timestamp and expected handoff. Release locks immediately when the task is merged, abandoned or no longer editing those paths.

## Parallel execution and no-idle rule (owner-mandated)

All five teams work independently and continuously within their exclusive ownership boundaries. A team completing one task MUST select and claim its next incomplete, unblocked capability from the relevant tracker; it must not wait for another team merely because a cross-team feature is unfinished. "AVAILABLE" means work is ready to be claimed, not that the team should remain idle.

- Work in small, independently testable vertical slices. Each team owns its sector/client implementation and tests; Chat 4 owns backend implementation/contracts; Chat 5 owns integration, cross-sector QA and governance.
- A dependency blocks only the exact deliverable that needs it. The team records the dependency, owner, requested contract and unblock condition, then immediately continues other work that does not touch the blocked paths.
- For client work awaiting a backend endpoint, use a clearly labelled interface/contract fixture, fake repository or deterministic mock in tests and local UI development. Do not ship a fake production integration or invent business/financial/security rules. When the real contract arrives, replace the adapter and run contract/regression tests.
- Backend work must not wait for sector UI. It can inspect schema/security, implement approved migrations/RPC/RLS, add SQL tests and publish versioned contracts independently. If business policy is genuinely missing, isolate only that policy-dependent behavior.
- QA must not wait for every feature to finish. Review open PRs continuously, run exact-head CI checks, report actionable defects, maintain integration/regression evidence and prepare test coverage. QA does not become a serial gate for unrelated development.
- After merge or handoff, release file reservations promptly and claim the next task. Keep each task small enough to integrate; do not accumulate a giant end-of-project PR.
- At every invocation, read the current board and branch head, claim one next task before editing, and continue until the current invocation's work budget is exhausted or all remaining tasks are concretely blocked. Never report "waiting for another team" without naming the exact blocked paths and demonstrating what independent work was continued.

This rule supersedes any interpretation of the task lifecycle or handoff process that would make an entire team wait for another team's completion. It does not permit cross-ownership edits, unsafe production mocks, speculative business rules, direct main writes or force pushes.

## Integration gates

- Every PR names its capability IDs, changed paths, backend contracts, tests run/results, security/sector-isolation impact and unresolved blockers.
- Every PR targeting `main` runs the `Build Android APK` workflow, including documentation/config-only PRs. The workflow runs Android unit tests, Android lint and debug APK build as independent jobs.
- The `Auto-merge verified team PRs` workflow listens for completion of `Build Android APK`. It merges only a non-draft, same-repository PR targeting `main` from a `team/*` branch when the workflow conclusion is `success` and the PR head SHA exactly matches the SHA that passed CI. Merge uses squash. Failed, cancelled, stale-SHA, draft, fork-origin and non-team PRs are not auto-merged.
- No separate manual QA approval or GitHub review click is required for this owner-authorized automation. Chat 5 remains responsible for cross-team QA coordination, scope/contract/security review and follow-up regression tracking; automation does not replace those engineering responsibilities.
- The automation does not invent business rules, resolve conflicts, or force-merge. GitHub's normal mergeability and repository rules still apply; a conflict or enforced rule that blocks the API merge leaves the PR open for correction.
- Feature teams must never merge directly. The automation is the only routine merge path for eligible `team/*` PRs. Do not claim a PR is merged until GitHub reports `merged: true`.
- After merge, refresh `main`, verify the merge commit, check post-merge CI and regression evidence, reconcile checkpoint/tracker/status and update the task board before dependent work.
- Do not claim a PR is CI-verified unless a workflow actually ran successfully on its exact head SHA.

## When to stop

Stop only the conflicting file/task, not the entire project. Record the exact conflict or missing policy in `TEAM_HANDOFF.md`; continue independent work within the assigned scope. Never guess ambiguous delivery, payout, refund, commission or settlement policy.

## Honest capability statement

Five chats are five separately invoked conversations, not five continuously running agents. They can work on isolated branches when invoked, but this setup does not itself schedule them, keep them awake, guarantee concurrent execution, or make their GitHub writes atomic. The board, branch scopes, locks, PRs and integrator reduce collisions; they do not eliminate the need for review.

## Continuous execution loop (owner-mandated)

Every invocation must resume from the latest verified checkpoint, inspect the current board/branch/PR/CI state, claim a concrete next task, implement and verify a small vertical slice, commit and hand it off, then immediately claim the next independent task while the invocation can safely continue. A progress report, commit, or PR is not a reason to stop after one small task. A dependency blocks only its exact dependent deliverable; continue all unrelated work. Stop only when the available execution window/tool budget is exhausted, all remaining owned tasks are concretely blocked with recorded owners/unblock conditions, or a safety/identity/permission conflict prevents safe work. Record exact next action and resume point before stopping. Never claim completion without commit and verification evidence.

The detailed mandatory loop, valid stop conditions, team-specific continuation duties, and end-of-invocation reporting format are defined in `docs/CONTINUOUS_TEAM_EXECUTION.md`. Every team chat must follow that document whenever the owner says `কাজ চালিয়ে যাও`.
