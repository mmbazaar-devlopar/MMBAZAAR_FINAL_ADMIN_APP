# Team Task Board

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Integration branch:** `main`
**Initial branch creation baseline:** `e2cc33fe664dee99885d581219a4aac26b3aa42a`
**Current aligned main/branch SHA at bootstrap:** `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`
**Updated:** 2026-12-30 16:40 Asia/Dhaka

| Team / Chat | Assigned branch | Current task | State | Claimed files | Handoff / PR |
|---|---|---|---|---|---|
| Own Business / 1 | `team/own-business` | Select earliest incomplete unblocked Own capability from tracker | AVAILABLE | None | None |
| Supplier / 2 | `team/supplier` | SUP-001–SUP-003: supplier profile, catalogue and order adapter contract tests | REVIEW | None | [PR #2](https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/2) |
| Reseller / 3 | `team/reseller` | Resume RES-COL-001 acceptance tests and collection contract verification, then next unblocked Reseller capability | AVAILABLE | None | None |
| Backend & Security / 4 | `team/backend-security` | Review Reseller collection migration/RPC/RLS and identify next backend-owned task | AVAILABLE | None | None |
| QA & Integration / 5 | `team/qa-integration` | Available for incoming PR review; baseline run 52728531209 inspected (all three jobs SUCCESS) | AVAILABLE | None | None |

## Branch bootstrap

All five branches were initially created from main SHA `dc12195ef12b9ca7fac65ee2111d137e218a81ef`, then fast-forwarded together to current bootstrap main SHA `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`. No feature work has been committed to them yet.

## Supplier handoff

SUP-001 profile, SUP-002 catalogue adapter and SUP-003 order queue/tracking regression tests are committed on `team/supplier` and included in PR #2. Tests and Android build have not been run; capabilities remain CODE COMPLETE / NOT VERIFIED. Remaining SUP-002 canonical `supplier_business` schema/repository integration and customer-channel checkout snapshots require Backend & Security contracts and User App/Website cutover. SUP-003 supplier acceptance/status mutations remain blocked pending approved transition policy and backend contracts.

## Supplier task boundary

SUP-004 tests validate explicit confirmed-profit, remittance, allocation and delivery-expense records only. No commission formula, COD treatment, settlement adjustment or delivery-payer rule is invented. Backend financial contracts remain owned by Chat 4.

## Supplier handoff

SUP-001 profile, SUP-002 catalogue adapter, SUP-003 order queue/tracking and SUP-004 finance ledger regression tests are committed on `team/supplier` and included in PR #2. Tests and Android build have not been run; capabilities remain CODE COMPLETE / NOT VERIFIED. Remaining SUP-002 canonical `supplier_business` schema/repository integration and customer-channel checkout snapshots require Backend & Security contracts and User App/Website cutover. SUP-003 supplier acceptance/status mutations remain blocked pending approved transition policy. SUP-005 COD/adjustment remains blocked by missing backend contracts and payer policy.

## Claim format

A team must update its row before editing code:
- Task ID and precise deliverable.
- State and timestamp.
- Exact paths claimed.
- Dependencies and owner team.
- Expected PR/handoff.

Do not assign the same path to two teams. Do not mark work complete without commit SHA and verification evidence. Keep this board concise and update only on meaningful state transitions.
