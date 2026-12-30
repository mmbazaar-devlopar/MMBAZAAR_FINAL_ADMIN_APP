# Team Handoff Ledger

**Protocol:** `docs/MULTI_CHAT_ORCHESTRATION.md`
**Updated:** 2026-12-30

## Bootstrap handoff

- All five team branches were created from baseline main SHA `dc12195ef12b9ca7fac65ee2111d137e218a81ef`, then fast-forwarded together to final bootstrap SHA `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9` after all coordination docs were committed.
- All five branches are now verified at final bootstrap main SHA `cb25bee5e9cf82403150fa18eb9a566ee2f2dbc9`. Confirm latest branch SHA before first work.
- No feature task is claimed by any team at bootstrap.
- Reseller collection reconciliation is the latest active implementation milestone: source committed, but live database acceptance remains a separate gate. CI run 52728531209 completed successfully for code source SHA `98e12fca0ada6f605365b072d252635aab064446`; main later received documentation-only commits. Live migration remains unapplied.
- Chat 4 must inspect migration SQL and backend contract; Chat 3 owns Reseller client feature work. Avoid both editing the same migration/client paths.
- CI baseline review: run 52728531209 completed with Unit tests SUCCESS, Android lint SUCCESS, and Debug APK build/upload SUCCESS for source SHA 98e12fca0ada6f605365b072d252635aab064446. Chat 5 is integration reviewer, not an autonomous background worker. It must verify PR head SHA and actual CI evidence before recommending merge.

## Handoff entry template

### [Task ID] — [Short title]
- From / to:
- Source branch and commit:
- Target branch:
- Changed paths:
- Contract and ownership notes:
- Checks run and exact results:
- Known limitations / blockers:
- PR:
- Next owner action:

Append new entries in reverse chronological order. Do not use this file as a substitute for the feature tracker or production evidence.


### OWN-001 — Recent Own orders dashboard panel
- From / to: Chat 1 Own Business / Chat 5 integration review
- Source branch and commit: `team/own-business` / `cd552db26ffc44378de5f730b3513f88bd8ae186` (dashboard view commit; preceded by snapshot commit `d0a8ac2504cff7912e420b690f8800e042d872dd`)
- Target branch: `main`
- Changed paths: `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/domain/OwnDashboardSnapshot.kt`; `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/presentation/OwnDashboardView.kt`
- Contract and ownership notes: Uses only existing Own-attributed `OwnOrder` projection; shows latest five by ISO timestamp, customer, status and stored order amount. Explicitly labels amount as stored order value, not cash received, revenue or profit. No backend or cross-sector files changed.
- Checks run and exact results: Source re-fetched and inspected after writes; no tests/build/lint run under the current owner no-verification instruction. Status: CODE COMPLETE / NOT VERIFIED.
- Known limitations / blockers: Existing `fetchOrders()` projection availability and its upstream pagination remain unchanged; this panel reflects the orders supplied by that repository.
- PR: https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/1 (draft; awaiting review/CI).
- Next owner action: Chat 5 review scope and request any required correction; do not merge without required CI/review evidence.


### OWN-001 — Customer identity analytics correction
- From / to: Chat 1 Own Business / Chat 5 integration review
- Source branch: `team/own-business`; source commits: `43467bd17a5c934206a40e6ce8c819752bed3026` (snapshot correction), `13983bc1bf1ef868253758dc98928443b770e4eb` (new regression tests)
- Target branch: `main`; included in existing draft PR #1.
- Changed paths: `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/domain/OwnDashboardSnapshot.kt`; `app/src/test/java/com/mmbazaar/admin/feature/ownbusiness/dashboard/domain/OwnDashboardSnapshotTest.kt`.
- Contract and ownership notes: repeat-customer count now comes from the canonical Own customer contact projection's stable customer identity/order_count. Orders lacking both phone and name are assigned per-order fallback keys and are not falsely merged. No cross-sector, backend, finance or shared files changed.
- Checks: two focused JUnit tests added for anonymous-order separation and canonical repeat-customer counts. CI/build/test results pending; no test result claimed.
- Known limitation: first-order timestamp is not returned by the Own customer contacts RPC, so first-time customer-in-30-days metric remains derived from available order contact history and must not be treated as authoritative for anonymous/changed contact records.
- PR: https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/1 (draft).
- Next owner action: review latest PR head and verify CI before merge.


### OWN-001 — Own dashboard analytics backend contract request
- From / to: Chat 1 Own Business / Chat 4 Backend & Security
- Request document: `docs/OWN_DASHBOARD_BACKEND_CONTRACT_REQUEST.md` (commit `fb2cb40ad30be4d7c64f0b6ace0c5f9ba3a63333`).
- Requested fields: `first_order_at` from the canonical Own customer grouping and `product_id` on safely attributed Own order items.
- Security boundary: Backend Team owns migrations/RPC/RLS/grants. Own team does not modify backend files. Existing Own attribution, pagination, permissions and mixed/Supplier/Reseller exclusions must remain unchanged.
- Reason: customer first-order analytics cannot be reliably reconstructed from mutable phone/name fields; product ranking must group by stable product UUID rather than title.
- State: REQUESTED / BLOCKED ON BACKEND CONTRACT. No SQL change or live database change made by Own team.
- Next action: Backend Team reviews request and implements a versioned, permission-checked additive contract if accepted; Own team will integrate only after the backend PR is available.


### OWN-001 — Fail-closed first-time customer metric
- Source branch: `team/own-business`; relevant commits: `d77cc63caa894f07745024dfe04a96ea9e5fb668` (customer model), `8c140ce3c284d3a3aa7a6d7bf19f1750643acdf5` (optional RPC field mapping), `96d52f0d61affade636c58633645303ecf5a8e85` and `8886f5bf75d5bc1c92b3000c7396b9b3f57d9424` (dashboard fail-closed aggregation), `71ec08ac504ee86fbf42ab287b69ba38164bb280` and `1f34bf7d81e7f12080b6c871ba551db590ecc697` (UI state and explanation), `1aba3d89e9461b1d7fc1a6e05aa834a768aa834e` (regression test).
- Changed paths: Own customer domain/data projection, Own dashboard snapshot/view and dashboard unit test.
- Behavior: if no parseable canonical `first_order_at` exists, the dashboard shows “তথ্য নেই” and explains the backend dependency. When the field is supplied, only that timestamp determines the 30-day new-customer count. The client no longer guesses first order date from mutable phone/name grouping.
- Checks: regression test added for canonical timestamp window; test not run. The GitHub Actions workflow currently triggers on `main` push or manual dispatch, not feature-branch push/PR; no run exists for this branch head. Do not claim CI/build verification.
- State: CODE COMPLETE / NOT VERIFIED; PR #1 remains draft.


### OWN-CUS-001 — Own customer controller regression coverage
- From / to: Chat 1 Own Business / Chat 5 QA & Integration
- Source branch: `team/own-business`; test commit: `4c8c4359a4fec0c58978a8203354544a3a76037f`.
- Changed path: `app/src/test/java/com/mmbazaar/admin/feature/ownbusiness/customers/presentation/OwnCustomerControllerTest.kt`.
- Coverage: 50-row page offsets and end-of-list behavior; search debounce resetting pagination and applying the new query; 403 permission-denied state; transient fetch failure and retry preserving the query. Uses a fake Own customer repository; no live customer data or backend contract changed.
- Checks: source committed and re-fetched. Tests NOT RUN; feature-branch CI is not triggered by current workflow filters. Do not claim test/build/lint pass.
- Known limits: customer directory remains read-only. Contact/address history, consent/preferences and per-customer order history require backend projection contracts and are not fabricated by this change.
- PR: https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/1 (draft).
- Next owner action: QA review and execute focused test plus full CI against latest PR head.


### OWN-CUS-001 — Own customer repository RPC contract regression coverage
- From / to: Chat 1 Own Business / Chat 5 QA & Integration
- Source branch: `team/own-business`; commits: `068b5cb0c15e7c778e376726a2d1277f20d19c9f` (initial contract tests), `69be4275cb823f0581adea8036c49492a242acef` (suspend test cleanup).
- Changed path: `app/src/test/java/com/mmbazaar/admin/feature/ownbusiness/customers/data/SupabaseOwnCustomerRepositoryTest.kt`.
- Coverage: Own-only RPC endpoint/method and bounded offset/limit/search payload; customer key/name/phone/address/order count/first and last order timestamp mapping; absent/null first_order_at remains unavailable; 403 propagation; invalid page/search bounds rejected before network; empty page remains empty.
- Checks: committed and source re-fetched. Unit tests NOT RUN; no CI result claimed.
- Security: no table access, SQL, grants or RLS changed. Adapter continues to use the authenticated gateway and dedicated Own customer RPC.
- PR: https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/1 (draft).
- Next owner action: QA execute focused and full test/lint/build against latest PR head.


### OWN-CUS-001 — Optional canonical first-order display
- Source branch: `team/own-business`; commit: `89886842f0deca928313a8a83ae627dae61c52a6`.
- Changed path: `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/customers/presentation/OwnCustomerView.kt`.
- Behavior: render the customer's first-order timestamp only when a nonblank canonical `first_order_at` value is present; include the same optional field in the customer CSV. Missing values remain omitted, not inferred. Existing read-only customer directory and Own-only projection are unchanged.
- Checks: source re-fetched and inspected; UI/device test not run. Backend contract remains pending Chat 4.
- PR: https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/1 (draft).
- Next: QA review; test after backend supplies canonical field.


### OWN-FUL-001 / OWN-006 — Read-only Own delivery metadata presentation
- Source branch: `team/own-business`; implementation commit: `7bae391c9984dfe9334d2b09e64cf0a249b3bb1f`; adapter test commit: `b7774279ed4f0f6fabcc7ef07e6bbc7e3e78fd3e`; Backend contract request commit: `8448652476644873bf9b81258c5d5c0a95501fe2`.
- Changed paths: `app/src/main/java/com/mmbazaar/admin/feature/ownbusiness/orders/presentation/OwnOrdersView.kt`; `app/src/test/java/com/mmbazaar/admin/feature/ownbusiness/orders/data/SupabaseOwnOrderRepositoryTest.kt`; `docs/OWN_DASHBOARD_BACKEND_CONTRACT_REQUEST.md`.
- Behavior: Own order cards now show saved delivery zone, saved courier/tracking key-values, and status-history event count. Missing fields explicitly display “তথ্য সংরক্ষিত নেই”. Existing detail dialog retains delivery zone/courier/refund/status history. CSV now exports those persisted metadata fields. No mutation actions added.
- Regression tests: adapter maps saved delivery/courier/refund metadata and leaves absent metadata empty; tests NOT RUN.
- Backend dependency: Contract C requests a canonical read-only delivery metadata projection on the dedicated Own orders RPC. Backend Team owns SQL/RPC/RLS. Global admin_get_orders is not used.
- Policy boundaries: no courier booking, dispatch/delivery status transition, proof upload, delivery-cost payer, refund action or financial formula implemented. Mixed/unclassified/Supplier/Reseller orders remain excluded by the dedicated Own projection.
- PR: https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/1 (draft).
- QA: please run Own order repository tests and inspect CSV/card states once backend fields are available; no build/test/lint result claimed.
