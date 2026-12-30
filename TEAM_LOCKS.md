# Team File Locks — Advisory Reservation Ledger

**Authoritative rules:** `docs/UNIFIED_OPERATING_RULES.md`  
**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`  
**Last reconciled:** 2026-12-30

This file is an advisory reservation ledger, NOT an atomic mutex. Issue #29 is the canonical task registry. Before editing, inspect GitHub issue claims, branch heads, PRs and current reservations. If two chats race, stop overlapping writes and resolve ownership using actual commits. A conflict blocks only the exact overlapping path, not unrelated work.

| Path / path pattern | Owner | Reservation | State |
|---|---|---|---|
| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/**` | Chat 1 | Own sector implementation | AVAILABLE; claim exact files before edit |
| Own tests under `app/src/test/**` | Chat 1 | Exact test paths only | AVAILABLE; claim exact files |
| `app/src/main/java/com/mmbazaar/admin/feature/supplierbusiness/**` | Chat 2 | Supplier sector implementation | AVAILABLE; claim exact files |
| Supplier tests under `app/src/test/**` | Chat 2 | Exact test paths only | AVAILABLE; claim exact files |
| `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/**` | Chat 3 | Reseller sector implementation | AVAILABLE; claim exact files |
| Reseller tests under `app/src/test/**` | Chat 3 | Exact test paths only | AVAILABLE; claim exact files |
| `supabase/migrations/**`, `supabase/functions/**`, SQL/RLS/RPC | Chat 4 | Backend/security implementation | AVAILABLE; claim exact files |
| Root/shared Android shell, global navigation, auth, Gradle/config | Chat 5 assigns one named writer | Governance/review; delegated implementation only | RESERVED until explicit named writer/task |
| `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md`, `docs/MULTI_CHAT_ORCHESTRATION.md`, `docs/UNIFIED_OPERATING_RULES.md` | Chat 5 | Coordination and integration governance | RESERVED; sequential single-writer updates |
| `docs/CONTINUOUS_TEAM_EXECUTION.md`, `docs/EXECUTION_CHECKPOINT.md` | Chat 5 | Execution and evidence governance | RESERVED; sequential single-writer updates |
| `docs/TEAM_COMPETITION_AND_PROGRESS.md` | Chat 5 | Evidence-based progress specification | RESERVED; update only with verified evidence |

## Active reservation — QA governance refresh

- Owner: Chat 5 / QA & Integration.
- Branch: `team/qa-integration-ops-20261230` (temporary scoped governance PR branch, based on main SHA `39de0b926211047f38eae772bcc54dae8f85e016`).
- Scope: unified operating rules and coordination-document reconciliation only.
- No feature UI, backend migration or other team's code paths are reserved.
- Release after governance PR handoff; no broad long-lived reservation.

## No-idle and safe parallel work

Every team continues its next dependency-ready task. A backend contract, PR review or other team's completion does not justify idling on unrelated work. Use deterministic mocks only at test boundaries; never fake production integration or invent business rules. Never edit another team's paths. Release exact reservations when the edit/handoff ends.
