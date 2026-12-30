# MM BAZAAR ADMIN APP — PROJECT GUIDE

**Project:** MMBAZAAR_FINAL_ADMIN_APP  
**Primary branch:** `main` only  
**Current execution mode:** Coding only; tests and checks are disabled by explicit user instruction (2026-12-30).

## 1. Single mission

Complete the implementation code for the full MM BAZAAR Admin App in this repository. This is an existing Kotlin Android + Supabase project, not an empty scaffold and not a migration from an assumed old Admin App. Preserve existing working code and continue from the latest committed state.

Do not replace implementation work with repeated audits, generic roadmaps, speculative architecture documents or UI wishlists. Write the actual code for the next incomplete Admin capability.

## 2. Mandatory instruction for every AI agent

When the user writes **`কাজ চালিয়ে যাও`**, immediately continue implementation from the latest `main` state and the latest progress checkpoint.

- Do not ask the user to repeat project context already documented here.
- Do not restart completed tasks or repeat previous audits.
- Do not create a new plan unless a concrete implementation dependency requires a small decision.
- Do not run tests or checks of any kind. This includes unit/integration/UI/E2E/security tests, builds, compilation, lint, static analysis, formatting, type checks, CI, smoke tests, migration validation, database checks and deployment verification.
- Do not trigger CI manually or use a workflow as a substitute for a local check.
- Do not claim that code was tested, checked, verified or is production-ready. Use `CODE_WRITTEN_NOT_TESTED` for code completed under this instruction.
- Read only the specific source files and contracts needed for the next implementation task. This is not permission for a full repository audit before every task.
- Write implementation code directly, then update `docs/WORK_PROGRESS_AND_HANDOFF_BN.md` with the checkpoint.

The no-test/no-check rule is intentional and overrides test/check instructions in older planning documents for the current coding phase. It does not authorize unsafe claims or destructive operations.

## 3. Branch and repository rules

- Work directly on `main` only.
- Never create, checkout, use or depend on another branch.
- Do not create a pull request as a required step.
- Do not delete branches, modify repository settings, disable workflows or change branch protection unless the user separately instructs that exact governance action.
- Repository: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`.
- There is no old Admin App migration source established. The current repository is the source of truth.

## 4. Product structure

The Admin App is one application with three distinct business sectors:

1. **MM BAZAAR** — Own Business.
2. **MM BAZAAR (Supplier)** — Supplier operations.
3. **MM BAZAAR (Reseller)** — Reseller operations.

Keep sector boundaries explicit in domain logic, permissions, data access, navigation, financial records and reporting.

### Reseller business rule

A reseller collects customer orders through the reseller's own channel. MM BAZAAR is the product provider and defines the base selling price. The reseller adds their own profit/margin on top. Order attribution, base price, reseller margin, final customer price, fulfilment, returns and settlement must remain traceable and separate.

## 5. Architecture and implementation rules

- The current Android client is Kotlin/Gradle and uses Android framework Views in the inspected implementation. Do not assume Jetpack Compose or a Web Admin client already exists.
- Supabase migrations and backend functions already exist. Inspect only the relevant migration/RPC/RLS contract before changing a connected feature; do not invent duplicate schema objects.
- Keep feature code modular. Prefer explicit domain contracts and repository boundaries over direct cross-feature calls.
- Order Management is a major independence priority. Keep Own Business, Supplier and Reseller order lifecycles and policies distinct. Shared primitives may be reused only through stable, explicit contracts.
- Preserve authentication, session, permission, security and audit boundaries.
- Do not change dashboard calculations, queries or dashboard UI without separate explicit user approval. Dashboard work is review-only unless approved.
- Do not invent business, financial, tax, supplier, refund, payout or approval thresholds. If a critical rule is missing, isolate the unresolved rule and continue with independent implementation.
- Avoid unrelated refactors, broad rewrites and unnecessary dependencies.
- Follow the existing project conventions and design tokens unless the requested feature requires a focused improvement.

## 6. Authoritative implementation roadmap and UI source

Before selecting an incomplete feature, use `docs/IMPLEMENTATION_EXECUTION_ROADMAP_BN.md`. It maps the implementation phases to the Master Feature Catalog IDs, Backlog Epic IDs and UI specifications, and defines how to compare required behaviour against existing source without running tests or checks.

Feature scope source: `docs/MASTER_FEATURE_CATALOG_BN.md` and `docs/COMPLETE_ADMIN_APP_FEATURE_ROADMAP_BN.md`.
Implementation order: `docs/IMPLEMENTATION_EXECUTION_ROADMAP_BN.md` and `docs/IMPLEMENTATION_BACKLOG_AND_ACCEPTANCE_BN.md`.
New UI design source: `docs/NEXT_GENERATION_UI_UX_AND_DESIGN_SYSTEM_BN.md`, `docs/UI_EXPERIENCE_INNOVATION_AND_EXECUTION_STANDARD_BN.md`, and `docs/PLATFORM_AND_RESPONSIVE_EXPERIENCE_BN.md`.
Existing implementation source: relevant Kotlin/Android source and Supabase files in this repository.

Do not decide that a feature is complete from a roadmap description or a screen placeholder. Map its catalog behaviours to the relevant existing source and implement only missing code. The progress file must record exact catalog IDs, files and remaining behaviours.

## 7. What to implement first

Continue from the progress checkpoint. If it does not identify a next task, choose the next incomplete feature from the current source structure, prioritizing core Admin workflows and missing functionality across all three sectors.

Recommended priority:
1. Complete the core application shell, authentication/session and sector access paths where code is incomplete.
2. Complete product/catalogue, supplier and inventory workflows.
3. Complete independent order lifecycles and their required operational states.
4. Complete payment, delivery, return, refund and reconciliation code using approved existing business rules.
5. Complete reseller onboarding, catalogue, order attribution, margin and settlement workflows.
6. Complete finance, customer/support and operational workflows.
7. Complete reporting and AI/automation features after their underlying operational data flows exist.

This is a prioritization guide, not permission to rebuild features that are already implemented. Resume from the actual progress record and source state.

## 8. Continue-work protocol

At the beginning of each `কাজ চালিয়ে যাও` session:

1. Read this file and `docs/WORK_PROGRESS_AND_HANDOFF_BN.md`.
2. Read only the source files needed for the next incomplete task.
3. Implement the code directly on `main`.
4. Do not run tests, builds, lint, checks, audits or verification.
5. Update the progress file with:
   - task ID/name and status;
   - files created/changed;
   - concise description of code written;
   - remaining work in that feature;
   - the next single implementation task;
   - blockers that require a real business decision.
6. Report the commit/change and state clearly: `CODE_WRITTEN_NOT_TESTED`.

If the progress file is missing, create it from the current implementation context without starting a full audit. Never pretend unknown progress is known.

## 9. Progress status vocabulary

- `NOT_STARTED`: no implementation started.
- `IN_PROGRESS`: implementation is underway or incomplete.
- `CODE_WRITTEN_NOT_TESTED`: code for the stated scope has been written; no tests or checks were run, as instructed.
- `BLOCKED_BY_BUSINESS_RULE`: a necessary business/financial rule is missing and safe implementation cannot proceed for that specific part.

Do not use `TESTED`, `VERIFIED` or `PRODUCTION_READY` during this coding-only phase.

## 10. Governing detail

For AI autonomy and tool safety, see `docs/AI_AGENT_GOVERNANCE_AND_AUTONOMY_BN.md`. For verified repository facts, see `docs/REPOSITORY_REALITY_AUDIT_AND_EXECUTION_BASELINE_BN.md`. For feature scope, use the existing feature catalog and roadmap, but the immediate work instruction is always: continue the next incomplete implementation task and write code, without tests or checks.
