# MM BAZAAR Autonomous Development System

**Status:** Partially configured. This document records the real automation that exists and the boundaries that remain.

## 1. What is configured

### Scheduled continuation
A recurring ChatGPT task named **MM BAZAAR কাজ চালিয়ে যাও** is enabled in the Asia/Dhaka timezone. It starts with the next scheduled daily run and instructs the agent to:
- read the repository's authoritative execution instructions and latest handoff;
- verify the latest main commit and task evidence;
- resume the earliest incomplete, unblocked task without repeating completed work;
- implement a coherent feature batch and run relevant verification;
- update the existing tracker, status, changelog and handoff;
- preserve production, security and business-policy approval gates.

This is a scheduled execution opportunity, not a continuously running daemon. It cannot guarantee that the whole app will finish unattended or that a run will outlive its execution window. The user can also resume immediately in ChatGPT with “কাজ চালিয়ে যাও”.

### Parallel CI quality gates
The Android GitHub Actions workflow now runs these independent checks in parallel:
1. Unit tests
2. Android lint

The Build debug APK job starts only after both checks pass, then uploads the debug APK as a 14-day artifact. The workflow still supports manual dispatch and runs on relevant pushes to main. Concurrency cancels stale runs when a newer commit arrives.

This parallelizes verification work. It does not parallelize source-code editing or create multiple independent coding agents.

## 2. Current verified baseline

At setup time, the latest main commit was a43b3c0a997faf006242047013f9e3ca9d0f7925.

The GitHub Actions run for that commit (52715250007) failed in :app:testDebugUnitTest after compiling the app and test sources. Twelve tests failed:
- AdminAuthenticationDomainTest.roleActionMatrixMatchesVerifiedBackendRoleGroups
- SupabaseAuthClientTest.signInRejectsMissingZeroAndExpiredTokenLifetimes
- AdminAccessPolicyTest.privilegedUnverifiedAreasRemainDenied
- Six failures in SupabaseOwnOrderRepositoryTest
- Two JSON parsing failures in OwnProductRepositoryTest

The exact test output is in the run logs. Lint analysis started, but the combined job stopped before the APK job. No successful APK artifact is established by that run. These failures must be fixed against the actual contracts; tests must not be weakened or deleted merely to obtain a green result.

## 3. Why a 100x autonomous coding swarm is not yet configured

A persistent coding swarm needs an execution service that can:
- start one or more coding agents with the repository instructions and scoped tasks;
- provide isolated working directories or a safe shared-work protocol;
- authenticate to a model provider without exposing credentials;
- run tests and collect results;
- reconcile overlapping edits and commit only verified work;
- stop before production or business-policy actions requiring owner approval.

The current repository has GitHub Actions for CI and ChatGPT has a scheduled continuation task. There is no verified persistent coding-agent runner, no configured model-provider credential/endpoint for GitHub Actions, and no safe multi-agent write coordinator. Therefore this setup does not claim that multiple AI coding agents are independently editing the repository in the background.

Do not add a personal access token, model API key, service-role key or other secret to source code or workflow YAML. Do not create an unreviewed self-modifying workflow that pushes model-generated code directly to main. Any future runner must use least-privilege credentials, isolated task ownership, validation gates and explicit approval for protected actions.

## 4. Safe parallelization rules

- Parallelize read-only discovery, independent tests and static checks where useful.
- Parallelize implementation only when each agent has explicit non-overlapping file ownership and a tested integration plan.
- Respect the repository's current main-only write policy. Do not create branches or pull requests to simulate parallelism.
- Do not allow two agents to edit the same module, migration, tracker or shared contract concurrently.
- Keep one canonical task owner for each active module and record claims/checkpoints in existing project records.
- A green CI run is evidence for the checks it ran, not proof of complete business workflows or production readiness.

## 5. Next execution steps

1. Fix the 12 currently failing tests and rerun the parallel CI workflow.
2. Verify the debug APK artifact after both quality gates pass.
3. Continue the earliest incomplete, unblocked product module in FEATURE_TRACKER.md and docs/AGENT_HANDOFF.md.
4. Revisit a persistent multi-agent runner only when an approved secure execution endpoint and least-privilege credentials are available. Until then, use the scheduled continuation plus parallel CI without pretending background coding is active.


## 6. Owner-approved 18-role specialist coordination (2026-12-30)

The repository execution contract now defines 18 specialist responsibilities: Chief Project Manager, System Architect, Android Developer, UI/UX Designer, Frontend Developer, Backend Developer, Supabase Engineer, Database Architect, Database Security Engineer, API Integration Engineer, Authentication Engineer, Financial Logic Engineer, Inventory Specialist, Order Management Specialist, Performance Engineer, QA Engineer, Security Auditor and Release Engineer.

These are coordinated specialist roles within an active ChatGPT execution, not 18 independent hosted AI agents. The Chief Project Manager coordinates one accountable owner per active module. Reviews and parallel work must follow explicit non-overlapping ownership, main-only write policy, mandatory security/financial/architecture gates and truthful test evidence. The role model does not create a persistent coding swarm or background process. Each new “কাজ চালিয়ে যাও” invocation reconstructs role assignments from AGENTS.md and resumes from the latest repository checkpoint.

No model-provider API, paid runner, new secret or separate agent hosting was configured as part of this setup. The existing daily scheduled continuation and parallel CI remain exactly what they were; they are not evidence of 18 independently executing agents.
