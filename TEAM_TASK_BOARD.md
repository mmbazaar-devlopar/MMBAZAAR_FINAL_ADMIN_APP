# Team Task Board

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Integration branch:** `main`
**Updated:** 2026-12-30 16:34 Asia/Dhaka

| Team / Chat | Assigned branch | Current task | State | Claimed files | Handoff / PR |
|---|---|---|---|---|---|
| Own Business / 1 | `team/own-business` | Select earliest incomplete unblocked Own capability from tracker | AVAILABLE | None | None |
| Supplier / 2 | `team/supplier` | SUP-002: add regression tests for authenticated Supplier catalogue paging, mapping and guarded actions | IN PROGRESS | `app/src/test/java/com/mmbazaar/admin/feature/supplier/data/SupabaseSupplierCatalogRepositoryTest.kt` | Extend existing Supplier PR #2; no second branch |
| Reseller / 3 | `team/reseller` | Resume RES-COL-001 acceptance tests and collection contract verification, then next unblocked Reseller capability | AVAILABLE | None | None |
| Backend & Security / 4 | `team/backend-security` | Review Reseller collection migration/RPC/RLS and identify next backend-owned task | AVAILABLE | None | None |
| QA & Integration / 5 | `team/qa-integration` | Available for incoming PR review; baseline run 52728531209 inspected (all three jobs SUCCESS) | AVAILABLE | None | None |

## Supplier task boundary

SUP-002 test-only work covers the existing Supplier-owned Android catalogue adapter. Backend schema, RPCs, migrations, Edge Functions, User App and Website remain outside this team's ownership. The open Supplier PR #2 already uses the assigned branch, so this follow-up is added to that same review rather than creating a competing branch/PR.

## Claim format

A team must update its row before editing code:
- Task ID and precise deliverable.
- State and timestamp.
- Exact paths claimed.
- Dependencies and owner team.
- Expected PR/handoff.

Do not assign the same path to two teams. Do not mark work complete without commit SHA and verification evidence. Keep this board concise and update only on meaningful state transitions.
