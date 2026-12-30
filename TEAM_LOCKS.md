# Team File Locks

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Updated:** 2026-12-30 16:34 Asia/Dhaka

This is an advisory file-reservation ledger, not a transactional mutex. Before editing, read the latest `main` and assigned branch versions. If a reservation conflicts or is stale/ambiguous, do not edit the path until the owners reconcile it.

| Path / path pattern | Owner | Reservation | State |
|---|---|---|---|
| `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/**` | Chat 1 | Own-only feature implementation | AVAILABLE |
| Own feature tests under `app/src/test/**` | Chat 1 | Claim exact test paths before editing | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/supplierbusiness/**` | Chat 2 | Supplier-only feature implementation | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/supplier/**` | Chat 2 | Supplier profile/catalogue/orders/finance implementation | AVAILABLE |
| `app/src/test/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierCatalogRepositoryTest.kt` | Chat 2 | SUP-002 authenticated catalogue adapter regression tests; branch `team/supplier`; claimed 2026-12-30 16:34 Asia/Dhaka | CLAIMED |
| `app/src/test/java/com/mmbazaar/admin/feature/resellerbusiness/**` | Chat 3 | Reseller-only test implementation | AVAILABLE |
| `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/**` | Chat 3 | Reseller-only feature implementation | AVAILABLE |
| `supabase/migrations/**`, `supabase/functions/**`, SQL/RLS/RPC backend contracts | Chat 4 | Backend and security ownership | AVAILABLE |
| Root/shared Android shell, shared design, navigation, auth, global Gradle/config | Chat 5 assigns one writer | Must be explicitly delegated to one team | RESERVED |
| `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md` | Chat 5 | Coordination ledger; sequential updates only | RESERVED |

## Active reservations

- Chat 2 / SUP-002 / `team/supplier`: `app/src/test/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierCatalogRepositoryTest.kt` (claimed 2026-12-30 16:34 Asia/Dhaka; release after PR handoff).
- SUP-001 profile repository test source remains committed on `team/supplier` as `6c2df9e56ebbcad8b985ab760b345ab586a3ba21`; included in open PR #2.
