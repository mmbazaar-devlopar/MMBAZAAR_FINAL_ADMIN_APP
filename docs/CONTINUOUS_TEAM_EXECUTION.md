# Continuous Team Execution Standard

> **Mandatory preflight:** Read `docs/UNIFIED_OPERATING_RULES.md` and GitHub Issue #29 before resuming. Search existing canonical issues/PRs/commits before claiming or creating a task. Continue an existing task from its last commit; never restart a completed or already claimed deliverable.

**Owner-mandated:** 2026-12-30  
**Applies to:** Chats 1–5 in this repository.

## Objective

Prevent a team from completing one small change, posting a progress report, and treating that as the end of its work. Every invocation must produce the maximum safe, verifiable progress within the available execution window.

## Mandatory execution loop

At the start of every invocation:

1. Verify the exact repository identity and assigned branch from `docs/MULTI_CHAT_ORCHESTRATION.md`.
2. Read the latest `main`, assigned branch, `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md`, execution checkpoint, and the team's relevant feature tracker.
3. Inspect open PRs, exact-head CI state, recent commits, and current blockers to avoid duplicate or already-completed work.
4. Claim one concrete, unblocked task with task ID, expected outcome, exact paths, timestamp, and handoff in the task board before editing.
5. Implement a small, independently verifiable vertical slice. Run the most relevant available tests/checks.
6. Commit only to the assigned branch. Update task/lock/handoff records with commit SHA and actual verification evidence. Open/update a PR to `main` when the slice is ready.
7. Immediately select the next incomplete, unblocked task and repeat steps 4–6 while the current invocation can continue safely.

## No early stop after a single task

- A progress report is not a deliverable and is not a reason to stop.
- A commit or PR is a handoff point, not the end of the team's responsibility. After recording it, continue with the next independent task.
- Do not wait for another team, a PR merge, a UI screen, or a backend contract when other owned work can proceed.
- A dependency blocks only the exact paths/deliverable that require it. Record the dependency owner, requested contract, exact blocked scope, and measurable unblock condition. Continue unrelated work.
- Do not create fake production integrations or invent business, financial, authorization, or security rules. Test-only mocks/fixtures must be explicit and deterministic.
- Do not create oversized speculative changes merely to increase task count. Prefer small slices with tests and evidence.
- Do not claim tests, builds, runtime behavior, or deployment succeeded unless the relevant check actually ran and its result is known.
- Never edit another team's ownership paths, write directly to `main`, or force-push.

## Valid stop conditions

A team may stop the current invocation only when:
- its available execution window/tool budget is exhausted;
- every remaining task in its ownership scope is concretely blocked, with evidence and an owner/unblock condition recorded; or
- a safety, repository identity, permission, or unresolved file-conflict condition makes further writes unsafe.

If the invocation must stop because of tool/runtime limits, record the exact next action and resume point. Do not label the team's overall work complete.

## Required end-of-invocation update

Update the task board/handoff with:
- tasks completed in this invocation and their commit/PR references;
- checks actually run and pass/fail/pending results;
- current task and exact files being edited;
- blockers, dependency owner, and unblock condition;
- the next task ID and exact next action.

Use `IN PROGRESS` for active work, `BLOCKED` only for a concrete dependency, and `COMPLETE` only with commit plus verification evidence. Release file reservations promptly after editing ends.

## Team-specific continuation

- Chat 1: continue Own Business tracker items and Own-sector UI/domain/tests.
- Chat 2: continue Supplier tracker items and Supplier-sector UI/domain/tests.
- Chat 3: continue Reseller tracker items and Reseller-sector UI/domain/tests.
- Chat 4: continue approved database, migration, RPC, RLS, Edge Function, contract, and SQL-security work independently of sector UI.
- Chat 5: continuously review PRs and exact-head CI, perform integration/regression analysis, maintain QA evidence and design governance; report actionable defects to the owning team without taking over its feature implementation.

## Invocation command

When the owner says `কাজ চালিয়ে যাও`, resume from the latest verified checkpoint and execute this loop. Do not merely repeat the plan or provide a short status report. Start or continue actual work in the assigned repository branch.
