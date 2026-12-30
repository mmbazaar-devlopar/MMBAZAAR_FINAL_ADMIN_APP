# Team Task Board

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Integration branch:** `main`
**Initial branch creation baseline:** `e2cc33fe664dee99885d581219a4aac26b3aa42a`
**Current aligned main/branch SHA at bootstrap:** `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`
**Updated:** 2026-12-30

**Integration authority:** Chat 5 (QA & Integration) is the designated Integration Maintainer and UI/UX & Design Governance owner. It defines app-wide design standards and reviews consistency, responsive/navigation quality, dashboard/chart presentation, sector identity and UI regression. Chats 1–3 implement UI only for their respective sectors. No feature team may merge its own PR. QA approval and merge eligibility are separate gates; Chat 5 merges only after all required checks pass on the exact PR head SHA. Chat 5-authored PRs require a separate authorized reviewer/maintainer.

| Team / Chat | Assigned branch | Current task | State | Claimed files | Handoff / PR |
|---|---|---|---|---|---|
| Own Business / 1 | `team/own-business` | Select earliest incomplete unblocked Own capability from tracker | AVAILABLE | None | None |
| Supplier / 2 | `team/supplier` | Select earliest incomplete unblocked Supplier capability from tracker | AVAILABLE | None | None |
| Reseller / 3 | `team/reseller` | Resume RES-COL-001 acceptance tests and collection contract verification, then next unblocked Reseller capability | AVAILABLE | None | None |
| Backend & Security / 4 | `team/backend-security` | BE-SEC-002: add least-privilege active staff self-SELECT RLS policy | REVIEW (PR pending; runtime RLS tests required) | `supabase/migrations/20261230173000_active_staff_self_read_rls.sql` | https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/6 |
| QA & Integration / Integration Maintainer / 5 | `team/qa-integration` | QA-GOV-002: establish UI/UX & Design Governance ownership and review standards; continue QA-GOV-001 independent approval gates | IN PROGRESS (2026-12-30) | `docs/MULTI_CHAT_ORCHESTRATION.md`; `TEAM_TASK_BOARD.md`; `TEAM_LOCKS.md`; `TEAM_HANDOFF.md` | Update existing governance PR #5; post-merge verification required |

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
