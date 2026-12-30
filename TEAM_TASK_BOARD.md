# Team Task Board

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Integration branch:** `main`
**Initial branch creation baseline:** `e2cc33fe664dee99885d581219a4aac26b3aa42a`
**Current aligned main/branch SHA at bootstrap:** `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`
**Updated:** 2026-12-30 16:31 Asia/Dhaka

| Team / Chat | Assigned branch | Current task | State | Claimed files | Handoff / PR |
|---|---|---|---|---|---|
| Own Business / 1 | `team/own-business` | Select earliest incomplete unblocked Own capability from tracker | AVAILABLE | None | None |
| Supplier / 2 | `team/supplier` | SUP-001: supplier profile policy and Supabase repository contract tests | REVIEW | `app/src/test/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierRepositoryTest.kt` | PR creation pending |
| Reseller / 3 | `team/reseller` | Resume RES-COL-001 acceptance tests and collection contract verification, then next unblocked Reseller capability | AVAILABLE | None | None |
| Backend & Security / 4 | `team/backend-security` | Review Reseller collection migration/RPC/RLS and identify next backend-owned task | AVAILABLE | None | None |
| QA & Integration / 5 | `team/qa-integration` | Available for incoming PR review; baseline run 52728531209 inspected (all three jobs SUCCESS) | AVAILABLE | None | None |

## Branch bootstrap

All five team branches were initially created from main SHA `dc12195ef12b9ca7fac65ee2111d137e218a81ef`, then fast-forwarded together to bootstrap main SHA `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`. Current main and `team/supplier` were reverified at `fac7ea017ceca4411ef1116598ee0a0371992710` before this task.

## Claim format

A team must update its row before editing code:
- Task ID and precise deliverable.
- State and timestamp.
- Exact paths claimed.
- Dependencies and owner team.
- Expected PR/handoff.

Do not assign the same path to two teams. Do not mark work complete without commit SHA and verification evidence. Keep this board concise and update only on meaningful state transitions.
