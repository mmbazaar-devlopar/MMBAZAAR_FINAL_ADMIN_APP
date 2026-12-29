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
