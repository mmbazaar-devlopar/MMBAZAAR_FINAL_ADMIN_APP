# MM BAZAAR Multi-Chat Orchestration

**Status:** Active operating protocol, owner-authorized 2026-12-30.
**Repository:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`
**Integration branch:** `main`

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
7. Before handoff, run relevant available checks, update task/lock/handoff records, and open a PR from the assigned branch to `main`. Do not self-merge or bypass required checks/review.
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

## Integration gates

- Every PR names its capability IDs, changed paths, backend contracts, tests run/results, security/sector-isolation impact and unresolved blockers.
- No PR is accepted with failing required checks, unreviewed conflicts, missing migrations/contracts, secrets, invented business rules or cross-sector coupling.
- Chat 5 is the designated QA authority and Integration Maintainer. It reviews scope overlap, backend contracts, security, sector isolation, regression impact and CI evidence. The code owner remains responsible for fixing defects.
- Only Chat 5 may perform the routine merge of team PRs into `main`, and only after QA approval is recorded, all required GitHub checks pass on the exact PR head SHA, conflicts are resolved, and the PR is mergeable. Feature teams must never self-merge. Chat 5 must not merge its own PR; any PR authored by Chat 5 requires a separate authorized maintainer/reviewer to approve and merge it.
- QA approval and merge are distinct recorded gates even though Chat 5 coordinates both roles. Never use admin bypass or merge while required checks are pending/failing. If GitHub branch protection/rulesets are not configured to enforce these gates, treat this protocol as a process requirement and report that repository-level enforcement is still pending.
- Merge one coherent PR at a time. After merge, refresh `main`, verify the merge commit, run/check post-merge CI and regression evidence, reconcile checkpoint/tracker/status and update the task board before the next dependent PR.
- Existing GitHub Actions workflows are not to be duplicated or expanded without a separate architecture review. Do not claim a PR is CI-verified unless a workflow actually ran on its head SHA.

## When to stop

Stop only the conflicting file/task, not the entire project. Record the exact conflict or missing policy in `TEAM_HANDOFF.md`; continue independent work within the assigned scope. Never guess ambiguous delivery, payout, refund, commission or settlement policy.

## Honest capability statement

Five chats are five separately invoked conversations, not five continuously running agents. They can work on isolated branches when invoked, but this setup does not itself schedule them, keep them awake, guarantee concurrent execution, or make their GitHub writes atomic. The board, branch scopes, locks, PRs and integrator reduce collisions; they do not eliminate the need for review.
