# Changelog

## 2026-12-29 — Strict three-model independence owner decision
- Updated master instructions, agent instructions, project guide, business rules, architecture, handoff, continuous execution plan, independence audit, feature tracker, project status and README.
- Confirmed Own Business, Supplier Business and Reseller Business must have completely separate code, business data and functions.
- Shared infrastructure is limited to neutral platform capabilities; cross-model communication requires explicit integration contracts.
- Added root TASKS.md, ARCHITECTURE.md and DATABASE.md indexes to make project handoff/documentation order explicit.
- No application source code, Supabase schema or production data was changed by this documentation update.


## 2026-12-29 — Reseller isolated policy settings foundation
- Added independent Reseller policy domain, validation, repository, controller, settings UI and workspace activity.
- Enabled Admin-only Reseller entry from sector selection.
- Applied migration creating `reseller_business.policy_settings`, RLS and Admin-guarded policy RPCs.
- Added configurable markup range/scope, delivery scope/amount, and payout eligibility event/waiting period.
- Existing legacy business tables and data were preserved. Implementation remains partial and not verified.


## 2026-12-29
- Added the isolated Reseller catalogue database foundation, Admin-only RPCs, source provenance snapshots and backend markup-policy enforcement.
- Added Reseller catalogue Android domain/repository/controller/view and wired Catalogue plus Policy/Settings navigation into the Reseller workspace.
- Applied the Reseller catalogue migrations to the approved Supabase project. Automated source feeds and downstream publication remain pending.


## 2026-12-29
- Added a neutral Own/Supplier-to-Reseller source snapshot sync action using guarded catalogue RPCs and versioned provenance.
- Added backend upsert semantics that preserve Reseller-owned pricing/publication settings and automatically unpublish products whose source is inactive.

## 2026-12-29
- Added independent Reseller profile lifecycle storage, Admin-only RPCs and status history audit trail.
- Added Reseller profile management UI with create and approval/activation/suspension/rejection controls.


## 2026-12-29 — Reseller Admin catalogue eligibility and profile improvements

- Added searchable/editable Reseller catalogue management with immutable source base price and preserved source provenance.
- Added Reseller profile status history, profile search, status confirmation and per-reseller markup configuration.
- Added independent per-reseller product eligibility mapping, Admin-only backend RPCs and a dedicated eligibility screen.
- Enforced all four configured Reseller markup scopes in the trusted backend.
- Separated effective delivery charge from explicit reseller-product override and reconciled eligible customer prices on source catalogue refresh.
- External Reseller App/Website publication, identity binding, orders and finance remain incomplete; no tests/builds were run.
