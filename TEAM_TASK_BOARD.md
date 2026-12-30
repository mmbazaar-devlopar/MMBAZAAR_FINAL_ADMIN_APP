# Team Task Board

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Integration branch:** `main`
**Initial branch creation baseline:** `e2cc33fe664dee99885d581219a4aac26b3aa42a`
**Current aligned main/branch SHA at bootstrap:** `fac7ea017ceca4411ef1116598ee0a0371992710`
**Updated:** 2026-12-30 16:50 Asia/Dhaka

| Team / Chat | Assigned branch | Current task | State | Claimed files | Handoff / PR |
|---|---|---|---|---|---|
| Own Business / 1 | `team/own-business` | Select earliest incomplete unblocked Own capability from tracker | AVAILABLE | None | None |
| Supplier / 2 | `team/supplier` | Select earliest incomplete unblocked Supplier capability from tracker | AVAILABLE | None | None |
| Reseller / 3 | `team/reseller` | RES-COL-001: harden ambiguous collection/review retry payload lock; acceptance tests and audit export | IN PROGRESS (2026-12-30) | `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerOrderController.kt`; `app/src/main/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerOrdersView.kt`; `app/src/test/java/com/mmbazaar/admin/feature/resellerbusiness/orders/data/SupabaseResellerOrderRepositoryTest.kt`; `app/src/test/java/com/mmbazaar/admin/feature/resellerbusiness/orders/presentation/ResellerCsvExportTest.kt` | PR #4 open to main; changed payload is now blocked after ambiguous write-success/refresh-failure for collection and review; regression tests added; latest commit `68d1685ad6a8370cd516827e1e3c1b1c5d847356`; awaiting CI and Chat 4 backend contract review |
| Backend & Security / 4 | `team/backend-security` | Review collection verification migration/RPC/RLS; next request RES-006 payout eligibility contract | AVAILABLE | None | PR #4 asks for collection migration review; payout contract request posted on PR #4 |
| QA & Integration / 5 | `team/qa-integration` | Available for PR review | AVAILABLE | None | PR #4 QA finding addressed; re-review requested; PR CI not configured on pull_request events |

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
