# Team Competition & Progress Tracking


> **Current operating authority:** `docs/UNIFIED_OPERATING_RULES.md` and GitHub Task Registry Issue #29 govern task claims, duplicate prevention, branch ownership, continuous execution and evidence. This file remains authoritative for its specialist subject but must not override the unified operating mechanics or owner-approved business/security safeguards.

**Owner:** Chat 5 — QA & Integration  
**Status:** Governance specification; implementation is not yet automated.  
**Applies to:** Own Business, Supplier, Reseller, Backend & Security, QA & Integration.

## Purpose

Create a fair, evidence-based competition that encourages all five teams to keep taking useful work until their assigned scope is complete. The competition measures verified delivery, not message count, commit count, or claims of progress.

This document defines the operating rules and the data required for a future GitHub-native dashboard/workflow. It does not create background ChatGPT agents. Each team chat still works only when a person invokes it.

## Team roster

| Team | Branch | Exclusive work area |
|---|---|---|
| Own Business | `team/own-business` | Own Business features, tests and documentation |
| Supplier | `team/supplier` | Supplier features, tests and documentation |
| Reseller | `team/reseller` | Reseller features, tests and documentation |
| Backend & Security | `team/backend-security` | Supabase schema, migrations, RPC, RLS, Edge Functions and security |
| QA & Integration | `team/qa-integration` | Integration, cross-team QA, design governance, regression and reporting |

## Continuous task rule

1. On invocation, read the current task board, handoff and relevant tracker entries.
2. Claim the earliest available, unblocked task within the team's ownership. Record task ID, acceptance criteria, exact paths and dependencies before editing.
3. Implement the complete bounded task, including required tests and documentation.
4. Commit to the team's assigned branch and open/update its PR to `main`. Never merge directly.
5. After handoff, immediately select the next independent unblocked task. Do not wait for a separate owner prompt when the tracker already contains suitable work.
6. If blocked, record the exact blocker and evidence, notify the owning team, then continue another independent task. Do not invent business rules or overwrite another team's work.
7. Release file reservations when editing ends, the task is abandoned, or the work is merged.

## Scoring rubric

Points are awarded only after evidence is available and QA or the designated acceptance owner verifies the result.

| Achievement | Points | Evidence required |
|---|---:|---|
| Accepted bounded feature/task | 10 | Acceptance criteria met, linked PR and reviewer/QA confirmation |
| Accepted bug fix | 5 | Reproducible defect, fix and regression test |
| Required automated tests added and passing | 5 | Test files and successful CI run |
| Full capability/module accepted | 15 | All tracked sub-features accepted; no duplicate points for the same task-level work |
| Cross-team contract/integration accepted | 10 | Contract documented, both owners acknowledge, integration test/evidence |
| Exact-head CI success | 5 | Required workflow green on the current PR head SHA |

Rules:
- A task can earn its task points once. Module points are an additional milestone only when the whole module is accepted and its constituent work has not already been counted as a duplicate module award.
- Commits, lines of code, chat messages, open PRs, draft work, screenshots without working behavior and self-reported percentages earn zero points.
- Failed CI, unresolved regression, copied/duplicate work, scope violations or unsupported claims earn zero points for the affected item until corrected.
- No negative points are used for honest blockers or reporting a defect. Deliberately hiding a failure invalidates the affected award and requires QA review.
- QA records the evidence link, accepted task ID, points, verifier and date for every award. Disputes remain pending until evidence is reviewed.

## Progress calculation

For each team:

`Accepted progress % = accepted weighted scope / total approved weighted scope × 100`

Weights must come from the approved feature tracker or an owner-approved task estimate. Do not use raw task counts when task sizes differ. Unestimated scope is shown as **Not estimated**, not silently excluded from a claimed 100% completion.

Show separately:
- accepted scope percentage;
- tasks available, in progress, blocked, in review and accepted;
- open PRs and current exact-head CI state;
- unresolved blockers and age;
- earned verified points;
- last activity timestamp;
- integration readiness.

A team is not “complete” until all approved scope is accepted, required CI is green, cross-sector regression is clear, and no unresolved critical blocker remains.

## Leaderboard and dashboard requirements

The future GitHub-native dashboard should show:
1. Five-team leaderboard with verified points and accepted scope.
2. Team cards with branch, active task, next available task and last update.
3. Task queue with owner, priority, dependencies, acceptance criteria and state.
4. PR list with draft/open/merged state, mergeability, head SHA and exact-head CI checks.
5. Blocker register with responsible team, dependency, age and next action.
6. Module completion and final integration readiness.
7. An auditable activity/points ledger linking every score to a task, PR, commit and CI run.

Data sources of truth are the repository task board, feature tracker, handoff ledger, GitHub PR/commit/workflow metadata and QA acceptance evidence. Never invent missing values.

## Automation boundaries

- GitHub Actions may collect repository events and calculate provisional metrics, but points become **verified** only after acceptance evidence is recorded.
- Dashboard/reporting automation must be read-only with respect to source branches and PRs.
- It must never push commits, resolve conflicts, change branch protections, approve PRs, deploy, or merge code.
- Existing CI-gated auto-merge remains a separate workflow and is not changed by this competition.
- No external monitoring app, paid service, GitHub token, database or new secret is required for this specification.
- Do not claim a live dashboard or automated scoring exists until its code, workflow, permissions and tests have actually been implemented and verified.

## Acceptance criteria for implementation

- All five teams appear exactly once and map to their canonical branches.
- Task ownership and file reservations prevent overlapping assignments.
- Every point is traceable to accepted evidence; unverified work cannot affect the leaderboard.
- Progress uses approved weighted scope and exposes unknown/unestimated scope.
- PR and CI status are tied to the current PR head SHA, not an older run.
- Blocked teams can continue independent work without bypassing ownership or business rules.
- The reporting system has read-only GitHub permissions and cannot merge or modify branches.
- Unit tests cover scoring, duplicate prevention, progress calculations, stale CI SHA handling and missing evidence.
- Documentation clearly distinguishes planned functionality from implemented functionality.

## Current implementation state

**Specification written; dashboard, scoring workflow and automated task assignment are NOT IMPLEMENTED.** The five chats remain manually invoked conversations. The existing PR auto-merge workflow remains unchanged.
