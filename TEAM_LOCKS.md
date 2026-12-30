# Team File Locks

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Updated:** 2026-12-30 16:50 Asia/Dhaka

This is an advisory file-reservation ledger, not a transactional mutex. Before editing, read the latest `main` and assigned branch versions. If a reservation conflicts or is stale/ambiguous, do not edit the path until the owners reconcile it.

| Path / path pattern | Owner | Reservation | State |
|---|---|---|---|
| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/**` | Chat 1 | Own-only feature implementation | AVAILABLE |
| Own feature tests under `app/src/test/**` | Chat 1 | Claim exact test paths before editing | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/supplierbusiness/**` | Chat 2 | Supplier-only feature implementation | AVAILABLE |
| Supplier feature tests under `app/src/test/**` | Chat 2 | Claim exact test paths before editing | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/**` | Chat 3 | Reseller-only feature implementation | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerOrderController.kt` | Chat 3 | RES-COL-001: bind ambiguous collection retry UUID to exact normalized payload; branch `team/reseller`; claimed 2026-12-30 16:32 Asia/Dhaka | CLAIMED |
| `app/src/test/java/com/mmbazaar/admin/feature/resellerbusiness/orders/data/SupabaseResellerOrderRepositoryTest.kt` | Chat 3 | RES-COL-001: collection/review RPC payload, projection and controller retry acceptance tests; branch `team/reseller`; claimed 2026-12-30 16:29 Asia/Dhaka | CLAIMED |
| `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerOrdersView.kt` | Chat 3 | RES-COL-001: include reconciled totals and collection verification audit details in CSV export/order detail; branch `team/reseller`; claimed 2026-12-30 16:41 Asia/Dhaka | CLAIMED |
| `app/src/test/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerCsvExportTest.kt` | Chat 3 | RES-COL-001: formula-injection-safe CSV cell encoding regression tests; branch `team/reseller`; claimed 2026-12-30 16:47 Asia/Dhaka | CLAIMED |
| `supabase/migrations/**`, `supabase/functions/**`, SQL/RLS/RPC backend contracts | Chat 4 | Backend and security ownership | AVAILABLE |
| Root/shared Android shell, shared design, navigation, auth, global Gradle/config | Chat 5 assigns one writer | Must be explicitly delegated to one team | RESERVED |
| `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md` | Chat 5 | Coordination ledger; sequential updates only | RESERVED |

## Active reservations

- Chat 3 / RES-COL-001: collection retry controller and Reseller collection contract tests on `team/reseller`. Release after PR handoff or abandonment.
