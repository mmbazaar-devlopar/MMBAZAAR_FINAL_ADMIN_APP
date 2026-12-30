# Team File Locks

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Updated:** 2026-12-30 16:30 Asia/Dhaka

This is an advisory file-reservation ledger, not a transactional mutex. Before editing, read the latest `main` and assigned branch versions. If a reservation conflicts or is stale/ambiguous, do not edit the path until the owners reconcile it.

| Path / path pattern | Owner | Reservation | State |
|---|---|---|---|
| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/**` | Chat 1 | Own-only feature implementation | AVAILABLE |
| Own feature tests under `app/src/test/**` | Chat 1 | Claim exact test paths before editing | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/supplierbusiness/**` | Chat 2 | Supplier-only feature implementation | AVAILABLE |
| Supplier feature tests under `app/src/test/**` | Chat 2 | Claim exact test paths before editing | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/**` | Chat 3 | Reseller-only feature implementation | AVAILABLE |
| Reseller feature tests under `app/src/test/**` | Chat 3 | Claim exact test paths before editing | AVAILABLE |
| `supabase/migrations/20261230170000_reseller_collection_verification_and_idempotency.sql` | Chat 4 / BE-SEC-001 | Review and harden concurrent review-request idempotency | IN PROGRESS |
| `supabase/migrations/20261230173000_active_staff_self_read_rls.sql` | Chat 4 / BE-SEC-002 | Add SELECT-only RLS for the authenticated user's active staff row | IN PROGRESS |
| `supabase/migrations/**`, `supabase/functions/**`, SQL/RLS/RPC backend contracts | Chat 4 | Backend and security ownership | AVAILABLE (except exact path above) |
| Root/shared Android shell, shared design, navigation, auth, global Gradle/config | Chat 5 assigns one writer | Must be explicitly delegated to one team | RESERVED |
| `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md` | Chat 5 | Coordination ledger; sequential updates only | RESERVED (Chat 4 made this claim update sequentially) |

## Active reservations

- Chat 4 / BE-SEC-002 / `team/backend-security` / 2026-12-30 / `supabase/migrations/20261230173000_active_staff_self_read_rls.sql` / release after PR handoff.

- Chat 4 / BE-SEC-001 / `team/backend-security` / 2026-12-30 16:30 Asia/Dhaka / `supabase/migrations/20261230170000_reseller_collection_verification_and_idempotency.sql` / release after PR handoff.
