# Team Task Board

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Integration branch:** `main`
**Initial branch creation baseline:** `e2cc33fe664dee99885d581219a4aac26b3aa42a`
**Current aligned main/branch SHA at bootstrap:** `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`
**Updated:** 2026-12-30 19:00 Asia/Dhaka

**Integration authority:** Chat 5 (QA & Integration) is the designated Integration Maintainer and UI/UX & Design Governance owner. It defines app-wide design standards and reviews consistency, responsive/navigation quality, dashboard/chart presentation, sector identity and UI regression. Chats 1–3 implement UI only for their respective sectors. No team chat merges directly. Eligible non-draft PRs from same-repository `team/*` branches targeting `main` are automatically squash-merged by GitHub Actions only after Unit tests, Android lint and Debug APK build all succeed on the exact PR head SHA. Manual QA approval/review clicks are not part of this owner-authorized merge path; Chat 5 retains cross-team QA coordination and regression tracking.

| Team / Chat | Assigned branch | Current task | State | Claimed files | Handoff / PR |
|---|---|---|---|---|---|
| Own Business / 1 | `team/own-business` | Continuously implement next incomplete Own capability; skip only exact blocked dependencies | ACTIVE / PARALLEL | Own-only feature paths; claim exact files before editing | Independent sector delivery; PR per vertical slice |
| Supplier / 2 | `team/supplier` | Continue next incomplete Supplier capability after merged operational reporting; do not idle on backend contracts | ACTIVE / PARALLEL | Supplier-only feature paths; claim exact files before editing | PRs #2, #14, #15 merged; continue next slice |
| Reseller / 3 | `team/reseller` | Complete RES-COL-001 client acceptance/contract coverage, then immediately next incomplete Reseller capability; mock only at test boundary | ACTIVE / PARALLEL | Reseller-only feature and test paths; claim exact files before editing | Independent PRs per slice |
| Backend & Security / 4 | `team/backend-security` | Independently complete collection migration/RPC/RLS review and next backend-owned schema, API, security and SQL-test capability | ACTIVE / PARALLEL | `supabase/migrations/**`, `supabase/functions/**`, SQL/RLS/RPC | Publish contracts/handoffs; do not wait for sector UI |
| QA & Integration / Integration Maintainer / 5 | `team/qa-integration` | Continuously review PR/CI, resolve integration defects on owned governance paths, run regression and maintain evidence; do not wait for all feature teams | ACTIVE / PARALLEL | Coordination docs and QA-owned tests/review records; exact claims required | PR #13 merged; ongoing integration queue |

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
