# CONTINUOUS EXECUTION PLAN — CODE-FIRST DELIVERY

This roadmap follows the current owner instruction in root `MASTER_INSTRUCTION.md`. The command “কাজ চালিয়ে যাও” authorizes immediate continuation of actual app implementation at maximum practical speed.

## 1. Every continuation
1. Read the latest `docs/AGENT_HANDOFF.md`, active module in `PROJECT_STATUS.md`, and relevant `FEATURE_TRACKER.md) entry.
2. Check latest Target `main` and the relevant source files. Do not restart a broad audit because the conversation changed.
3. Resume the exact recorded next coding task.
4. Batch all related code for the active module: screens, navigation, state, domain rules, repositories, backend integration, permissions, validations and UI states.
5. Keep the module active until its approved, unblocked code scope is complete.
6. Update only the relevant tracker/status/handoff records and move to the next module.
7. Report only a meaningful module milestone or genuine blocker.

## 2. Testing is paused
The owner has explicitly prioritized writing the app code and directed that no tests or other verification work be performed during this phase. Do not run tests, lint, builds, device checks, APK generation or repetitive audits. Do not add test-only tasks instead of app code. Keep status honest: implemented but unverified code is `CODE COMPLETE / NOT VERIFIED`, never tested or production-ready.

## 3. Module completion
A module's code is complete only when all approved and unblocked screens, navigation, actions, business logic, data access, backend integration, permissions, validation and loading/empty/error states in its scope are implemented and connected. Do not move to unrelated modules while safe in-scope coding remains.

If a real backend, access or unresolved business-policy dependency blocks one capability, finish the rest of the safe module code, record the exact blocker, and continue only where the next task does not depend on it.

## 4. Product scope
Complete one Android Admin App with three separate sectors:
- MM BAZAAR — Own Business.
- MM BAZAAR (Supplier) — Supplier Business.
- MM BAZAAR (Reseller) — Reseller Business.

Reuse working code, correct incomplete code and build target-required missing features. Do not duplicate existing implementations or create placeholder functionality.

## 5. Non-negotiable safeguards
- Target repository writes: existing `main` only. No new branches, PRs, force pushes or reference-repository writes.
- Final shared Supabase project: `bxffcrmelmrtircrmipp`. No old project or new project.
- No secrets in client code. Respect RLS, guarded RPCs and sector ownership.
- Preserve production data/settings. Destructive production changes, access lockouts, deployment/release and APK builds require explicit approval.
- Preserve confirmed business rules. Never invent commission, settlement, refund, payment or fulfillment policy.
- “Code-first” does not authorize unsafe or destructive backend changes.

## 6. Honest status labels
Use:
- `CODE IN PROGRESS`
- `CODE COMPLETE / NOT VERIFIED`
- `BLOCKED`

Do not use TESTED, VERIFIED, ACCEPTED or PRODUCTION-READY without later evidence and owner-authorized verification.

## 7. Handoff
At a meaningful module boundary, update the active module, code delivered, important paths, precise remaining code gaps/blockers and next coding task in `docs/AGENT_HANDOFF.md`, `PROJECT_STATUS.md` and the existing tracker entry. Keep updates short and do not create duplicate task records.
