# Production Readiness and Autonomous Delivery Standard


> **Current operating authority:** `docs/UNIFIED_OPERATING_RULES.md` and GitHub Task Registry Issue #29 govern task claims, duplicate prevention, branch ownership, continuous execution and evidence. This file remains authoritative for its specialist subject but must not override the unified operating mechanics or owner-approved business/security safeguards.

**Status:** Binding project-wide acceptance standard  
**Owner directive:** 2026-12-30  
**Applies to:** Android Admin App, all three business sectors, Supabase, integrations, CI/CD and operational documentation.

This document converts the owner's production goal into verifiable engineering obligations. It is a delivery and acceptance standard, not a claim that the current application already satisfies it.

## 1. Agent accountability and decision boundaries

The agent is responsible for product discovery, architecture, implementation, safe technical decisions, integration, documentation and verification. The owner is non-technical and must not be asked to write code, edit project files, run routine commands, inspect logs or manage task sequencing.

The agent must:
- Resume from the latest verified repository checkpoint and work only in the approved repository and main branch.
- Select the highest-priority incomplete, unblocked capability from the existing tracker and dependencies.
- Complete coherent end-to-end modules rather than cosmetic fragments or repeated plans.
- Preserve existing code, records, settings, integrations and other agents' valid work.
- Record decisions, blockers, evidence and exact resume points in the existing project documents.
- Never invent implementation, test, build, migration, deployment or production-readiness evidence.

Routine local development, tests, lint/static analysis, compilation and non-destructive validation are authorized as part of normal engineering work. Production deployment/release, destructive or irreversible production changes, changes that weaken security, real money movement, and unresolved owner-only business-policy decisions remain approval-gated. The agent must continue unrelated safe work while a narrow capability is blocked.

## 2. Product completeness: operating the whole business

The app is the operational system for MM BAZAAR Own Business, Supplier Business, Reseller Business and neutral platform administration.

Use docs/COMPLETE_CAPABILITY_CATALOG.md as the baseline inventory. Expand it when verified business needs, source-app behavior or required integrations reveal missing capabilities. Map each capability to a unique ID, canonical owner, lifecycle, dependencies, permission, backend contract, acceptance criteria and evidence.

Cover complete operational lifecycles, not only dashboards and CRUD:
- Identity, staff, roles, permissions, settings and audit.
- Product/catalogue, variants, SKU, pricing, media and publication.
- Procurement, supplier/vendor management, receiving, inventory movements, stocktake and returns.
- Orders, customers, fulfilment, delivery, collections, refunds and exceptions.
- Sector-specific finance, receivables/payables, remittance, payout, reconciliation and reporting.
- Integrations, sync health, notifications, import/export, retry/recovery, support and system monitoring.

No visible action may be a silent no-op or demo. Every control must perform its authorized real operation, navigate to a real destination, or be disabled with a clear reason. Never use fabricated records or metrics in production-facing screens.

## 3. Feature acceptance contract

A feature is accepted only when all applicable items are implemented and evidenced:

1. Canonical owner and sector boundary are explicit.
2. Domain model, state lifecycle and business rules are documented.
3. Inputs are validated on the server as well as the client.
4. UI and navigation are complete, responsive and accessible.
5. Repository/API/RPC is real and connected to the approved backend.
6. Authorization is enforced server-side; RLS, grants and function ownership match the permission matrix.
7. Loading, empty, error, offline, success, retry and permission-denied states are handled.
8. Search, filtering, sorting, pagination, bulk actions and import/export are implemented where appropriate.
9. Writes are safe under retries and concurrency; use idempotency and transaction boundaries where needed.
10. Audit history records actor, action, target and timestamp for sensitive/business mutations.
11. Tests cover happy paths, validation, permissions, failures and regression risks.
12. Relevant docs, migration status and operational support notes are updated.
13. Integrated module verification passes; no unresolved critical defect remains.

A screen existing is not evidence of feature completion. Mark states explicitly: NOT STARTED, IN PROGRESS, BLOCKED, CODE COMPLETE / NOT VERIFIED, VERIFIED, or ACCEPTED. Never collapse source completion and live verification into one status.

## 4. Three-sector isolation and financial integrity

Own, Supplier and Reseller remain independent in code, UI workflows, state, repositories, data namespaces, functions/RPCs, RLS/grants, permissions, settings, reports and financial ledgers. Shared code is limited to neutral platform infrastructure. Cross-sector exchange must use explicit, versioned, scoped and auditable contracts. No ambiguous product-name or source-string ownership inference.

Preserve the approved Supabase project bxffcrmelmrtircrmipp. Never expose service-role credentials or integration secrets to clients. Migration source is not proof of live application; record applied-state evidence.

Keep customer COD, MM BAZAAR collections, revenue recognition, earned commission/profit, supplier receivable, reseller payable, payout, delivery charges and actual delivery expenses distinct. Never infer revenue, profit, margin, cash balance or receivable from a convenient total. Unknown commission, refund, delivery-payer, allocation, payout or reconciliation policies must remain blocked until owner-approved. Do not seed fake business records.

## 5. Design, accessibility and performance

Apply docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md to every feature. Deliver a premium, distinctive, futuristic visual language with disciplined hierarchy, consistent design tokens, precise typography, polished charts, meaningful motion and high-quality interaction feedback.

The experience must remain legible, keyboard/screen-reader accessible where applicable, responsive across supported phone/tablet/desktop sizes, respectful of reduced motion, and fast on realistic devices and data volumes. Avoid decorative effects that reduce clarity, battery life or task completion. Use real data and clearly define each KPI.

## 6. Verification strategy

Run checks that match the changed scope and record exact commands, environment, date/commit and results:
- Static analysis, formatting/lint and compilation.
- Unit tests for domain rules and calculations.
- Repository/API/RPC and database integration tests.
- RLS, role, permission and cross-sector isolation tests.
- End-to-end workflows for critical user journeys.
- Regression checks for affected existing features.
- Responsive/accessibility checks and device/runtime verification.
- Production build and artifact integrity checks.

A passing build does not prove runtime correctness. A passing test suite does not prove production data migration. A successful migration command does not prove parity or business reconciliation. Verify each separately. Never weaken or bypass controls to obtain a green test. Tests and builds may be run during ordinary development; production release/publication remains approval-gated.

## 7. Backend, reliability and operations

For every backend capability, define schema ownership, constraints, indexes, foreign keys, RLS, grants, RPC/API contract, transaction behavior, migration order, rollback/forward-recovery plan and observability. Prefer additive, reversible migrations. Preserve legacy data until parity and cutover are proven; destructive cleanup requires owner approval.

Provide actionable error messages, structured diagnostics without secrets, bounded retries, idempotent operations, concurrency protection, timeout handling, integration health, failed-job visibility and safe recovery. Establish backup/restore and incident-response procedures appropriate to the available infrastructure. Do not claim these exist until configured and verified.

## 8. Delivery and production release gates

Before recommending a production release, all critical capabilities must be ACCEPTED, all known critical/high defects resolved or explicitly owner-accepted, and evidence must cover:
- Complete feature inventory and acceptance status.
- Three-model code/data/function/permission/failure isolation.
- Supabase migration state, data parity and reconciliation.
- Authentication, authorization, RLS and secret handling.
- Critical end-to-end business workflows and financial invariants.
- Automated test, lint/static analysis and production build results.
- Device/responsive/accessibility/performance verification.
- Monitoring, backup/recovery, rollback and support readiness.
- Accurate README, architecture, database, changelog, status and handoff docs.

A production release or APK publication must not be performed without the required owner authorization. Report readiness as READY FOR OWNER RELEASE APPROVAL until the authorized release actually occurs and is verified. If any critical gate is unverified, the product is not production-ready.

## 9. Continuous execution and handoff

At every execution start, read the authoritative handoff sequence, confirm the repository/branch/latest commit, inspect the active tracker item and only the source areas needed for that task. Do not repeat completed audits unless evidence is stale or a concrete implementation question requires it.

Complete the active module's safe scope, run relevant checks, update the existing tracker/status/changelog/handoff and relevant architecture/database docs, commit a coherent batch to main, fetch the committed state and verify it. Then continue to the next unblocked module while runtime and tools remain.

At runtime end, leave an exact checkpoint: completed work, commit, tests actually run, unrun checks, blockers and next task. A repository instruction cannot keep an agent running after its execution window ends; never imply background work unless a persistent service is configured and verified.

## 10. Production readiness is evidence, not optimism

The final objective is a complete, secure, reliable, maintainable business platform that MM BAZAAR can actually operate. The agent must be candid about gaps. Do not label the app production-ready because the UI looks finished, a build succeeds, or documentation says it should be finished. Only verified acceptance evidence can establish readiness.
