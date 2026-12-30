# Team Task Board

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Integration branch:** `main`
**Initial branch creation baseline:** `e2cc33fe664dee99885d581219a4aac26b3aa42a`
**Current aligned main/branch SHA at bootstrap:** `fac7ea017ceca4411ef1116598ee0a0371992710`
**Updated:** 2026-12-30 16:30 Asia/Dhaka

| Team / Chat | Assigned branch | Current task | State | Claimed files | Handoff / PR |
|---|---|---|---|---|---|
| Own Business / 1 | `team/own-business` | Select earliest incomplete unblocked Own capability from tracker | AVAILABLE | None | None |
| Supplier / 2 | `team/supplier` | Select earliest incomplete unblocked Supplier capability from tracker | AVAILABLE | None | None |
| Reseller / 3 | `team/reseller` | Resume RES-COL-001 acceptance tests and collection contract verification, then next unblocked Reseller capability | AVAILABLE | None | None |
| Backend & Security / 4 | `team/backend-security` | BE-SEC-001: harden concurrent idempotent collection-review request handling; review collection migration security contract | REVIEW (PR #3 open; SQL runtime verification pending) | `supabase/migrations/20261230170000_reseller_collection_verification_and_idempotency.sql` | https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/3 |
| Backend & Security / 4 | `team/backend-security` | BE-SEC-002: restore least-privilege active staff self-SELECT for authenticated identity resolution | IN PROGRESS (separate additive migration; live deployment not authorized by this task) | `supabase/migrations/20261230173000_active_staff_self_read_rls.sql` | Pending PR |
| QA & Integration / 5 | `team/qa-integration` | Available for incoming PR review; baseline run 52728531209 inspected (all three jobs SUCCESS) | AVAILABLE | None | None |

## Branch bootstrap

All five team branches were initially created from main SHA `dc12195ef12b9ca7fac65ee2111d137e218a81ef`, then fast-forwarded together to aligned main SHA `fac7ea017ceca4411ef1116598ee0a0371992710`. Each team must refresh its branch before writing.

## Claim format

A team must update its row before editing code:
- Task ID and precise deliverable.
- State and timestamp.
- Exact paths claimed.
- Dependencies and owner team.
- Expected PR/handoff.

Do not assign the same path to two teams. Do not mark work complete without commit SHA and verification evidence. Keep this board concise and update only on meaningful state transitions.
