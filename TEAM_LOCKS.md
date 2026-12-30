# Team File Locks

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Updated:** 2026-12-30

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
| Root/shared Android shell, shared design, navigation, auth, global Gradle/config | Chat 5 assigns one writer | Must be explicitly delegated to one team | RESERVED |
| `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md` | Chat 5 | Coordination ledger; sequential updates only | RESERVED |

## Active reservations

No active file reservations at bootstrap. Add exact file paths, team, task ID, branch, timestamp and expected release before starting. Remove/release reservations immediately after merge or task abandonment.




| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/domain/OwnCustomer.kt` | Chat 1 | OWN-001 first-order timestamp projection | IN PROGRESS — 2026-12-30 16:36 Asia/Dhaka |
| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/data/SupabaseOwnCustomerRepository.kt` | Chat 1 | OWN-001 first-order timestamp projection | IN PROGRESS — 2026-12-30 16:36 Asia/Dhaka |
| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/domain/OwnDashboardSnapshot.kt` | Chat 1 | OWN-001 first-order timestamp projection | IN PROGRESS — 2026-12-30 16:36 Asia/Dhaka |
| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardView.kt` | Chat 1 | OWN-001 first-order timestamp projection | IN PROGRESS — 2026-12-30 16:36 Asia/Dhaka |
| `app/src/test/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/domain/OwnDashboardSnapshotTest.kt` | Chat 1 | OWN-001 first-order timestamp projection | IN PROGRESS — 2026-12-30 16:36 Asia/Dhaka |
