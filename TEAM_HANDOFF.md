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

### BE-SEC-001 — Concurrent collection-review idempotency
- From / to: Chat 4 Backend & Security → Chat 5 QA & Integration; contract notice to Chat 3 Reseller.
- Source branch and commit: `team/backend-security` @ `ab6471a3b603d4bd9bea7fd9da3e96b69a643696` (PR #3 head; 13 commits ahead of current `main` HEAD `fac7ea017ceca4411ef1116598ee0a0371992710`, 0 behind; verified against GitHub compare on 2026-12-30).
- Target branch: `main`.
- Changed paths: `supabase/migrations/20261230170000_reseller_collection_verification_and_idempotency.sql`, `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md`, `TEAM_HANDOFF.md`.
- Contract and ownership notes: Collection-review RPC signature is unchanged. A transaction-scoped advisory lock serializes identical request UUIDs globally before the existing payload comparison; the collection event row lock continues to serialize competing terminal decisions. Admin-only authorization, append-only review history, RLS and grants are unchanged. No Android feature files changed.
- Checks run and exact results: Static review covers fixed search_path, SECURITY DEFINER, Admin guard, grants, RLS, immutable trigger, request-level advisory lock and event-level row lock. Follow-up correction rejects a second distinct request even when it repeats the same decision, so its evidence note is never silently discarded. Latest PR review is COMMENTED, not APPROVED, and requires automated PostgreSQL concurrency tests. No PostgreSQL runtime/integration test, live migration or deploy was run; no workflow run is attached to current PR head `c1cbf15612d521141a0b013718a7ae4cec9cc8c6`.
- Known limitations / blockers: Must verify advisory-lock behavior, exact-retry behavior, changed-payload rejection, competing terminal decisions and evidence-note persistence in disposable PostgreSQL/Supabase before merge or live migration. Migration remains unapplied.
- PR: https://github.com/mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP/pull/3 (OPEN, mergeable; QA COMMENTED, not APPROVED).
- Next owner action: Chat 5 to review; Backend team to run PostgreSQL concurrency contract tests when a disposable database runner is available. Keep the migration reservation until review/merge or explicit handoff.

### Backend follow-up discovery — Staff self-read RLS (queued, not claimed)
- From / to: Chat 4 Backend & Security → Chat 5 QA & Integration; future backend task after BE-SEC-001 review.
- Evidence source: live Supabase project `bxffcrmelmrtircrmipp`, read-only catalog query on 2026-12-30.
- Observed contract: `public.staff` has RLS enabled and only the `staff_admin_all` policy (`FOR ALL`, predicate `private.can_manage_staff()`). No active-staff self-SELECT policy exists. Authenticated has table SELECT privilege and column SELECT privileges for `uid` and `role`. Live `staff.is_active` is NOT NULL, unlike an older audit note. The live migration history does not include `20261230170000`; BE-SEC-001 remains source-only.
- Impact: the Admin client cannot resolve an active non-Admin staff identity by selecting its own staff row under current RLS. This matches the documented CORE-001 staff sign-in blocker.
- Candidate next task: BE-SEC-002 — add a narrowly scoped SELECT-only policy for the authenticated active staff row where `staff.uid = auth.uid()`; preserve the Admin policy and deny all staff self INSERT/UPDATE/DELETE. Before implementation, confirm the Target identity resolver's exact projected columns and add positive/negative RLS tests (active own row allowed; inactive own row denied; other staff rows denied; customer with no staff row denied; no self-mutation).
- Status: queued only; no migration, policy, grants, data or production setting changed. Do not fold this follow-up into PR #3.

### Backend follow-up discovery — SECURITY DEFINER ACL inventory (queued, not claimed)
- From / to: Chat 4 Backend & Security → Chat 5 QA & Integration; future backend review after BE-SEC-001.
- Evidence source: Supabase Security Issues check and read-only catalog query on project `bxffcrmelmrtircrmipp`, 2026-12-30.
- Advisor result: 81 warnings for SECURITY DEFINER functions executable by `authenticated`, plus leaked-password protection disabled. The function inventory includes intended public API wrappers in `public`, `own_business`, `supplier_business`, and `reseller_business`, as well as internal implementation/helper functions in `private`. Catalog inspection found `PUBLIC EXECUTE=false` on the sampled functions; some private implementation functions still have explicit `authenticated EXECUTE`.
- Interpretation: this is not proof that all 81 functions are exploitable. Public/business schema wrappers are intentionally authenticated RPC entry points and must retain their grants only after body authorization review. Internal `private` implementations should be reviewed for unnecessary authenticated EXECUTE; do not mass-revoke because RLS predicate helpers and approved call paths may require it. Leaked-password protection is an Auth project setting, not a SQL migration.
- Candidate next task: BE-SEC-003 — inventory each SECURITY DEFINER function by exposed schema, caller, authorization predicate, fixed search_path, and required role grants; revoke authenticated execution only from confirmed internal functions with no direct client contract. Separately report leaked-password protection as a platform setting recommendation.
- Status: queued only; no ACL, Auth setting, migration or production configuration changed.
