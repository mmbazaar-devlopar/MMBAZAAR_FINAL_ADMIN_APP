# Team File Locks

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Updated:** 2026-12-30 16:40 Asia/Dhaka

This is an advisory file-reservation ledger, not a transactional mutex. Before editing, read the latest `main` and assigned branch versions. If a reservation conflicts or is stale/ambiguous, do not edit the path until the owners reconcile it.

| Path / path pattern | Owner | Reservation | State |
|---|---|---|---|
| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/**` | Chat 1 | Own-only feature implementation | AVAILABLE |
| Own feature tests under `app/src/test/**` | Chat 1 | Claim exact test paths before editing | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/supplierbusiness/**` | Chat 2 | Supplier-only feature implementation | AVAILABLE |
| Supplier feature tests under `app/src/test/**` | Chat 2 | Claim exact test paths before editing | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/**` | Chat 3 | Reseller-only feature implementation | AVAILABLE |
| Reseller feature tests under `app/src/test/**` | Chat 3 | Claim exact test paths before editing | AVAILABLE |
| `supabase/migrations/**`, `supabase/functions/**`, SQL/RLS/RPC backend contracts | Chat 4 | Backend and security ownership | AVAILABLE |
| Root/shared Android shell, shared design-system implementation, global navigation, auth, global Gradle/config | Chat 5 assigns one named writer per task | Chat 5 owns standards/review; a single feature team may implement a specifically delegated shared change. No parallel writers. | RESERVED |
| `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md`, `docs/MULTI_CHAT_ORCHESTRATION.md` | Chat 5 | Coordination, UI/UX design governance and integration governance; sequential updates only | RESERVED |
| `docs/TEAM_COMPETITION_AND_PROGRESS.md` | Chat 5 | Evidence-based scoring, progress and dashboard specification | RESERVED |
| App-wide UI/UX standards, design tokens/specifications and cross-sector visual review records | Chat 5 | Design-system governance, accessibility/consistency criteria, dashboard/chart and responsive/navigation review; Chat 5 reviews but does not implement sector screens | RESERVED |

## Active reservations

| Team | Task | Branch | Exact paths | State / release condition |
|---|---|---|---|---|
| Chat 5 QA & Integration | QA-INT-004: team competition and progress tracking specification | `team/qa-integration` | `docs/TEAM_COMPETITION_AND_PROGRESS.md`, `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md` | IN PROGRESS; release after PR #13 merges and main is verified |

Remove/release reservations immediately after merge or task abandonment.
