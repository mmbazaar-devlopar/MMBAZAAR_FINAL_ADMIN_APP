# Team Task Board — Live Coordination Index

**Authoritative rules:** `docs/UNIFIED_OPERATING_RULES.md`  
**Canonical task registry:** GitHub Issue #29  
**Integration target:** `main`  
**Last reconciled:** 2026-12-30 (Asia/Dhaka)  
**Audit base main SHA:** `39de0b926211047f38eae772bcc54dae8f85e016`

GitHub issues, commits, PRs and exact-head CI are the source of truth. This Markdown board is a compact index, not a mutex. Reconcile it whenever GitHub evidence advances. Never infer completion from a stale row.

## Team ownership and current integration queue

| Team | Assigned branch | Current responsibility | Latest observed state | Immediate next action |
|---|---|---|---|---|
| Own Business / Chat 1 | `team/own-business` | Own-only features, domain, client integration and tests | PR #1 Draft; branch 77 ahead / 34 behind main; non-mergeable; no exact-head CI | Reconcile own branch with latest main, preserve Own-only work, run exact-head Unit tests/Lint/Debug APK, update PR #1 |
| Supplier / Chat 2 | `team/supplier` | Supplier features, finance, integrations and tests | PRs #2, #14, #15 recorded merged; no open Supplier PR surfaced in latest open-PR audit | Continue next incomplete Supplier tracker capability; do not recreate merged deliverables |
| Reseller / Chat 3 | `team/reseller` | Reseller features, collection/order workflows and tests | Canonical issue #21 remains; no open Reseller PR surfaced in latest open-PR audit | Continue #21 or next existing canonical Reseller task after checking its latest commit/PR evidence |
| Backend & Security / Chat 4 | `team/backend-security` | Supabase schema, migrations, SQL/RPC/RLS, Edge Functions and security | PR #3 and #6 open, diverged and without exact-head CI; PR #28 exact-head Android CI passed but SQL runtime gate remains | Reconcile owned branches; run disposable PostgreSQL concurrency/RLS/ACL tests; update each canonical PR with exact evidence |
| QA & Integration / Chat 5 | `team/qa-integration` | PR/CI, integration, regression, evidence, UI/UX governance | Audit completed against main SHA above; temporary QA governance PR branch created for this unified rules refresh | Complete docs refresh, open governance PR, verify exact-head CI and reconcile main after merge |

## Canonical open integration items (observed 2026-12-30)

| PR | Owner | Current QA state | Required gate |
|---|---|---|---|
| #1 | Own | Draft, 77 ahead / 34 behind, mergeable=false; exact-head CI absent | Own branch reconciliation + exact-head Android CI + responsive/device evidence |
| #3 | Backend | 24 ahead / 34 behind, mergeable=false; exact-head CI absent | Backend branch reconciliation + exact-head CI + PostgreSQL idempotency/concurrency/authorization tests |
| #6 | Backend | 6 ahead / 25 behind, mergeable=false; exact-head CI absent | Backend branch reconciliation + exact-head CI + positive/negative PostgreSQL RLS tests |
| #28 | Backend | 3 ahead / 2 behind, mergeable=true; exact-head Android CI run 52766328368 passed | Disposable PostgreSQL/Supabase ACL regression tests; keep Draft/unmerged until SQL tests pass |

No Supplier or Reseller open PR was returned by the latest repository-scoped open-PR search. This is an audit observation, not proof that their entire feature scope is complete.

## Canonical issues

- #29 — OPS registry and duplicate-task prevention. Read before every new task.
- #18 — BE-RES-006 reseller payout eligibility contract. Continue; do not recreate.
- #21 — RES-RPT-001 complete filtered reseller order/collection audit report. Continue; do not recreate.

## Operating requirements

1. Search Issue #29, existing issues, PRs, commits and tracker before creating or claiming work.
2. Every deliverable has one canonical Task ID. Use existing issue where it exists.
3. Record exact branch, paths, commit, PR, checks and next action.
4. A blocked dependency blocks only its dependent paths; teams continue unrelated work.
5. No direct main writes, force-push, cross-team edits or manual PR merges.
6. Exact-head CI is required; Android CI does not replace database, device, UI or live integration tests.
7. A task is COMPLETE only after merge + applicable verification evidence.

## Claim format

- Canonical Task ID / owner:
- Branch / exact start SHA:
- Exact paths:
- Start timestamp:
- Dependency and measurable unblock condition:
- Expected tests / PR:

Update only on meaningful state transitions. Release file reservations promptly.
