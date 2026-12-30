# Team File Locks

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Updated:** 2026-12-30 16:36 Asia/Dhaka

This is an advisory file-reservation ledger, not a transactional mutex. Before editing, read the latest `main` and assigned branch versions. If a reservation conflicts or is stale/ambiguous, do not edit the path until the owners reconcile it.

| Path / path pattern | Owner | Reservation | State |
|---|---|---|---|
| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/**` | Chat 1 | Own-only feature implementation | AVAILABLE |
| Own feature tests under `app/src/test/**` | Chat 1 | Claim exact test paths before editing | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/supplierbusiness/**` | Chat 2 | Supplier-only feature implementation | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/supplier/**` | Chat 2 | Supplier profile/catalogue/orders/finance implementation | AVAILABLE |
| `app/src/test/java/com/mmbazaar/admin/feature/resellerbusiness/**` | Chat 3 | Reseller-only test implementation | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/**` | Chat 3 | Reseller-only feature implementation | AVAILABLE |
| `supabase/migrations/**`, `supabase/functions/**`, SQL/RLS/RPC backend contracts | Chat 4 | Backend and security ownership | AVAILABLE |
| Root/shared Android shell, shared design, navigation, auth, global Gradle/config | Chat 5 assigns one writer | Must be explicitly delegated to one team | RESERVED |
| `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md` | Chat 5 | Coordination ledger; sequential updates only | RESERVED |

## Active reservations

No active Supplier reservations. SUP-002 catalogue adapter tests are committed on `team/supplier` as `cc619e5b24edb56a61af151f53aac10171ece007`; reservation released 2026-12-30 16:36 Asia/Dhaka after handoff to PR #2. SUP-001 profile tests remain included in the same PR.
