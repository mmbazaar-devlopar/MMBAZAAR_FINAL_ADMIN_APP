# Team Task Board

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Integration branch:** `main`
**Initial branch creation baseline:** `e2cc33fe664dee99885d581219a4aac26b3aa42a`
**Current aligned main/branch SHA at bootstrap:** `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`
**Updated:** 2026-12-30

| Team / Chat | Assigned branch | Current task | State | Claimed files | Handoff / PR |
|---|---|---|---|---|---|
| Own Business / 1 | `team/own-business` | OWN-001: first-time customer metric now fails closed until canonical first_order_at is supplied; awaiting review | REVIEW (2026-12-30 16:38 Asia/Dhaka) | `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/domain/OwnCustomer.kt`; `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/data/SupabaseOwnCustomerRepository.kt`; `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/domain/OwnDashboardSnapshot.kt`; `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardView.kt`; `app/src/test/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/domain/OwnDashboardSnapshotTest.kt` | Included in PR #1 draft; CI not triggered by branch push workflow policy; backend contract pending Chat 4 |
| Supplier / 2 | `team/supplier` | Select earliest incomplete unblocked Supplier capability from tracker | AVAILABLE | None | None |
| Reseller / 3 | `team/reseller` | Resume RES-COL-001 acceptance tests and collection contract verification, then next unblocked Reseller capability | AVAILABLE | None | None |
| Backend & Security / 4 | `team/backend-security` | Review Reseller collection migration/RPC/RLS and identify next backend-owned task | AVAILABLE | None | None |
| QA & Integration / 5 | `team/qa-integration` | Available for incoming PR review; baseline run 52728531209 inspected (all three jobs SUCCESS) | AVAILABLE | None | None |

## Branch bootstrap

All five branches were initially created from main SHA `dc12195ef12b9ca7fac65ee2111d137e218a81ef`, then fast-forwarded together to current bootstrap main SHA `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`. No feature work has been committed to them yet.

## Claim format

A team must update its row before editing code:
- Task ID and precise deliverable.
- State and timestamp.
- Exact paths claimed.
- Dependencies and owner team.
- Expected PR/handoff.

Do not assign the same path to two teams. Do not mark work complete without commit SHA and verification evidence. Keep this board concise and update only on meaningful state transitions.
