# Team Task Board

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Integration branch:** `main`
**Initial branch creation baseline:** `e2cc33fe664dee99885d581219a4aac26b3aa42a`
**Current aligned main/branch SHA at bootstrap:** `fac7ea017ceca4411ef1116598ee0a0371992710`
**Updated:** 2026-12-30 16:41 Asia/Dhaka

| Team / Chat | Assigned branch | Current task | State | Claimed files | Handoff / PR |
|---|---|---|---|---|---|
| Own Business / 1 | `team/own-business` | Select earliest incomplete unblocked Own capability from tracker | AVAILABLE | None | None |
| Supplier / 2 | `team/supplier` | Select earliest incomplete unblocked Supplier capability from tracker | AVAILABLE | None | None |
| Reseller / 3 | `team/reseller` | RES-COL-001: collection/review idempotency and acceptance coverage; QA refresh-retry finding fixed, regression tests added | IN PROGRESS | `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerOrderController.kt`; `app/src/test/java/com/mmbazaar/admin/feature/resellerbusiness/orders/data/SupabaseResellerOrderRepositoryTest.kt` | PR #4 open to main; latest head `7fdd9aa94433e2613c903c21807e7d10ca0d896a`; QA refresh-retry finding fixed; waiting for PR-head tests and Chat 4 backend contract review |
| Backend & Security / 4 | `team/backend-security` | Review Reseller collection migration/RPC/RLS and identify next backend-owned task | AVAILABLE | None | PR #4 requests contract review of `20261230170000_reseller_collection_verification_and_idempotency.sql` |
| QA & Integration / 5 | `team/qa-integration` | Available for incoming PR review; baseline run 52728531209 inspected (all three jobs SUCCESS) | AVAILABLE | None | PR #4 QA finding addressed; PR CI not configured on pull_request events |

## Branch bootstrap

All five team branches were initially aligned to bootstrap main SHA `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`. Current main and `team/reseller` heads were re-read at `fac7ea017ceca4411ef1116598ee0a0371992710` before work began.

## Claim format

A team must update its row before editing code:
- Task ID and precise deliverable.
- State and timestamp.
- Exact paths claimed.
- Dependencies and owner team.
- Expected PR/handoff.

Do not assign the same path to two teams. Do not mark work complete without commit SHA and verification evidence. Keep this board concise and update only on meaningful state transitions.
