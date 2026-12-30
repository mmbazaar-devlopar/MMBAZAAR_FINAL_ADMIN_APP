# Owner Authorization — Full MM BAZAAR Project Execution

**Owner authorization recorded:** 2026-12-30  
**Applies to:** `mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`, the approved MM BAZAAR ecosystem integrations, and approved Supabase project `bxffcrmelmrtircrmipp`.

## Binding authorization

The business owner has explicitly granted the project agent complete authority to carry out all work reasonably required to complete MM BAZAAR, and has stated that routine or project-related permission must not be requested again.

This authorization covers, without requiring repeated owner approval:

- Product and technical decisions; requirements decomposition; architecture; code changes; refactoring; documentation; testing; linting; builds; APK packaging and release preparation.
- Own Business, Supplier Business, Reseller Business, shared administration, the Admin App, connected User App/Website contracts and required integrations.
- Database schema design, additive migrations, RLS, grants, RPCs, triggers, Edge Functions, data adapters, deployment and operational configuration in the already approved Supabase project.
- GitHub source changes and commits to the existing `main` branch, CI configuration and workflow execution.
- Applying necessary production migrations and deploying approved project components when the implementation has passed the applicable safety and verification gates.
- The three reseller policy decisions explicitly approved in the owner's message: (1) WhatsApp order intake is restricted to verified, registered reseller identities/numbers; (2) customer collection remains Pending Verification until acceptable payment evidence is checked; and (3) payout eligibility requires a Delivered Order and Reconciled Collection, with no automatic return/refund/deduction until a separately supported event/rule exists.

## Execution rules

1. Do not ask the owner for routine implementation choices, sequencing, ordinary code/database changes, or repeat permission for work within this project scope.
2. Continue from the latest repository checkpoint and choose the next dependency-safe task. Record decisions, implementation, evidence and blockers in the existing project documentation.
3. Keep Own, Supplier and Reseller strictly isolated in code, data, permissions, workflows, calculations and failure domains. Shared components must remain neutral.
4. Preserve existing production data. Prefer additive, idempotent, reversible migrations. Before any production migration or deployment, inspect its exact effects, verify backups/restore path where available, run applicable tests and checks, and prepare a rollback/recovery procedure. Do not drop, overwrite or irreversibly transform business data when a safe additive alternative exists.
5. Do not invent unresolved financial/commercial policy, including commission rates, settlement formulas, delivery-fee interpretation/allocation, refunds, deductions, chargebacks or payout timing. Implement only approved rules and verified contracts; isolate unresolved cases as explicit blockers while continuing unrelated work.
6. Never commit or expose passwords, API keys, access tokens, service-role keys, private customer data or other secrets. Use approved secure secret storage and least-privilege access. Missing credentials or unavailable provider access remain technical blockers, not reasons to fabricate integration success.
7. Continue the existing no-paid-services constraint: do not subscribe to, purchase, or enable billable third-party services or incur new charges. Use existing approved/free capabilities unless the owner changes this constraint.
8. This authorization does not waive platform safety, applicable law, provider terms, GitHub/Supabase access controls, security review, data protection, or the requirement to report verification honestly.
9. Never claim a migration, deployment, integration, build, test or release is complete unless the action actually succeeded and its evidence is recorded.

## Delivery standard

The target is a complete, operational, secure and independently governed MM BAZAAR platform, not a collection of disconnected screens. Every capability must have real behavior, backend enforcement, appropriate audit/idempotency, tested failure states and evidence against the production-readiness acceptance contract. Keep the checkpoint and feature tracker current at every meaningful execution boundary.

**Authority:** Direct explicit owner authorization dated 2026-12-30. This document removes repeated owner-approval pauses for work in scope; it does not authorize guessing business rules, exposing secrets, incurring new costs, or risking avoidable production data loss.
