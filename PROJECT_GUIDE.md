# PROJECT GUIDE — MMBAZAAR FINAL ADMIN APP

This is the mandatory operating guide for every human or AI agent working in this repository. Read this file and the linked project documents before inspecting, planning, or changing code. Do not make the user repeat these rules in each conversation.

## 1. Source of truth and document priority

- `docs/BUSINESS_RULES.md` is authoritative for confirmed business workflows and financial ownership.
- `docs/MASTER_ARCHITECTURE.md` defines the target architecture, boundaries and integration principles.
- This file defines mandatory engineering and agent conduct.
- `FEATURE_TRACKER.md` records implementation status and acceptance gates.
- `PROJECT_STATUS.md` records current state, verified facts, blockers and next work.
- If documents conflict, stop and report the conflict. Do not silently invent a resolution. Confirmed business rules take priority over an agent's assumptions.

## 2. Repositories and migration

Known source repositories:
- Admin App: `mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP`, branch `main`.
- User App: `mmbazaar-devlopar/MM_BAZAAR_USER_APP`, branch `main`.
- Website: `mmbazaar-devlopar/MM_BAZAAR_WEBSITE`, branch `main`.
- Destination: `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`, branch `main`.

The destination repository is the new home for the Admin App. Audit the source repository's current state before copying or changing code. Preserve existing working features, navigation, integrations, business logic, data contracts and documentation unless the user explicitly approves a change.

Do not assume the old source snapshot or earlier audit notes are still current. Re-fetch the current files and commits before migration.

## 3. Branch, PR and build restrictions

- Work directly on `main` unless the user explicitly requests another branch.
- Never create a branch or pull request without explicit user instruction.
- Never trigger or build an APK unless the user explicitly asks.
- Do not add GitHub Actions workflows. The existing project rule permits exactly one workflow: Admin App Low Device APK Build. Inspect before changing workflow files.
- Never force-push, rewrite history, or overwrite user work.
- Before updating an existing GitHub file, fetch its current content and blob SHA. Use the latest SHA.
- Make writes sequentially when paths depend on one another or when updating the same file.

## 4. Existing application preservation

Before modifying a feature:
1. Inspect its current screen, route, module, dependencies, data source, backend contract and permissions.
2. Identify all callers and dependent modules.
3. Record current behavior and acceptance criteria.
4. Make the smallest safe change.
5. Verify the change with appropriate checks.
6. Update `FEATURE_TRACKER.md` and `PROJECT_STATUS.md`.

Do not remove, hide, rename, duplicate or replace a working capability merely to make the new architecture look cleaner. Migrate first, then refactor only with evidence and approval.

## 5. Sector isolation

The three business sectors must remain separately identifiable and independently governed:
- Own Business
- Supplier Business
- Reseller Business

Each sector owns its workflows, financial records, permissions and reporting. Shared UI or infrastructure is allowed only behind explicit, narrow contracts. A shared customer or product reference must not merge the financial ownership of the sectors.

Do not use one sector's sales, cash collection, stock, profit or receivables as another sector's data.

## 6. Financial safety

- Never invent, infer or silently change financial formulas.
- Do not count supplier-collected COD as MM BAZAAR cash.
- Keep supplier profit, supplier remittance/receivable and prepaid supplier delivery expense distinct.
- Keep reseller customer collection, MM BAZAAR base-price entitlement and reseller margin/payable separately identifiable.
- Preserve order-time price and margin snapshots. Later price changes must not rewrite historical order economics.
- Use server-side validation and idempotency for payment, refund, settlement and other money-affecting operations.
- Do not delete posted financial history. Use traceable adjustment/reversal entries.
- Before any financial code or SQL change, inspect the authoritative current database schema, RPCs, triggers, views, RLS and source business rules.
- Validate dashboard totals against underlying source records and ledgers before marking finance or dashboard complete.

## 7. Security and permissions

UI visibility is not authorization. Enforce sector, module and action permissions in backend policies/RPCs as well as the UI. Follow least privilege. Resellers must not access other resellers' private customer or order data. Do not expose supplier wholesale or internal financial fields to public checkout responses or unauthorized users.

Never commit secrets, service-role keys, passwords, tokens or private customer data.

## 8. Architecture and code quality

Use modular Android architecture with Presentation, Domain and Data boundaries where compatible with the existing codebase. Do not impose a theoretical folder layout that breaks established Gradle modules or build conventions. Keep dependencies one-directional and feature contracts narrow. Reuse existing stable modules when appropriate; avoid duplicate implementations.

Do not create database tables or RPCs solely because they appear in a proposed diagram. First inspect existing backend structures and decide whether reuse, extension or new structures are justified.

## 9. Verification and status honesty

- Distinguish inspected, implemented, compiled, unit-tested, integration-tested and runtime-verified.
- Never say a task is complete if it was only planned or written.
- Do not claim a build passed without running it and observing the result.
- Do not trigger an APK build without explicit user request.
- Record failed checks and unresolved blockers clearly.
- Update the tracker and project status after meaningful work.

## 10. Agent handoff protocol

At the start of every task, read:
1. `PROJECT_GUIDE.md`
2. `docs/BUSINESS_RULES.md`
3. `docs/MASTER_ARCHITECTURE.md`
4. `docs/AGENT_HANDOFF.md`
5. `PROJECT_STATUS.md`
6. Relevant sections of `FEATURE_TRACKER.md`

Then inspect current code and backend state. Report the exact files and evidence examined before proposing risky changes. If a required business rule is unresolved, ask only the most important clarifying question and do not implement that part based on guesses.

## 11. Required completion report

Every substantial task report must state:
- What changed (exact paths).
- What was deliberately not changed.
- Checks actually run and their results.
- Known limitations or unresolved decisions.
- Tracker/status updates.
- Whether any build or APK was run (normally no APK unless requested).
