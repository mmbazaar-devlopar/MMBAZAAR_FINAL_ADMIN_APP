# MM BAZAAR Autonomous Development System

**Status:** Partially configured. This document records the real automation that exists and the boundaries that remain.

## 1. What is configured

### Scheduled continuation
A recurring ChatGPT task named **MM BAZAAR কাজ চালিয়ে যাও** is enabled in the Asia/Dhaka timezone. It is a scheduled execution opportunity, not a continuously running daemon. It instructs each run to read the repository's authoritative execution instructions and handoff, verify the latest main commit, resume the earliest incomplete unblocked task, implement a coherent batch, run checks, and leave an evidence-backed checkpoint. The user can also resume immediately in ChatGPT with “কাজ চালিয়ে যাও”.

### Three-way parallel CI
The Android GitHub Actions workflow starts three independent jobs at the same time, each on its own GitHub-hosted runner:
1. Unit tests: `:app:testDebugUnitTest`
2. Android lint: `:app:lintDebug`
3. Debug APK assembly: `:app:assembleDebug`

All three jobs use Gradle's build cache and parallel project execution. The APK artifact is uploaded independently, even if a test or lint job fails, so a usable development build can be inspected without waiting for unrelated checks. A successful APK assembly is not a substitute for passing tests and lint; the overall workflow remains failed if any job fails. Artifacts are retained for 14 days. The workflow supports manual dispatch and relevant pushes to main. New commits cancel stale runs.

This uses more concurrent runner capacity and shortens wall-clock feedback compared with waiting for tests and lint before starting APK assembly. Actual speed depends on GitHub runner availability, Gradle cache hits and project size.

### 18 specialist responsibilities in each active ChatGPT run
The 18 roles in `AGENTS.md` are used as a structured specialist review system on every “কাজ চালিয়ে যাও” invocation:
- Project Manager coordinates priority, ownership and the checkpoint.
- Architecture, Android, UI/UX and Frontend review structure, screens and interaction.
- Backend, Supabase, Database, Database Security, API and Authentication review data contracts, isolation and access.
- Financial Logic, Inventory and Order Management review sector rules and lifecycle correctness.
- Performance reviews expensive operations and responsiveness.
- QA and Security independently challenge the proposed change and its evidence.
- Release checks build, artifact and release-readiness boundaries.

The active ChatGPT execution performs these specialist reviews as coordinated reasoning/review passes, then assigns one accountable implementation owner to avoid conflicting edits. Independent repository reads and CI jobs are parallelized where safe. These roles are not 18 separate model instances and do not run independently in the background. The arrangement aims to reproduce the coverage and hand-off discipline of a specialist team without buying or hosting 18 agents; it cannot reproduce 18 independent model contexts.

## 2. Current CI findings and repair status

- Run `52719719946`: debug APK succeeded and uploaded a 3,903,969-byte artifact; tests and lint failed.
- Run `52720914466`: debug APK succeeded; the retained test report exposed five defects/contract mismatches and lint reported 54 errors plus 210 warnings. Test failures were traced to Own Orders 500-row pagination validation and cross-page duplicate detection, strict token lifetime parsing, mismatched Own Product test response fixtures, an Admin access-policy bypass for unverified Supplier Accounting/Reseller areas, and inconsistent Manager finance expectations. The Manager finance rule was reconciled to the backend helper `private.can_manage_finance()`, which grants Admin and Manager.
- Run `52721410786`: APK succeeded; test report narrowed the remaining failure to accepting a string-valued `expires_in`. The parser now requires the JSON value to be numeric.
- Lint report: 47 Java Time API compatibility errors on minSdk 23, six invalid numeric Typeface style constants, one literal BOM in a Kotlin source file; 210 warnings. Current source enables core-library desugaring, uses `Typeface.BOLD`, and escapes the CSV BOM character. These fixes are pending CI confirmation.
- Run `52721858738` is the verification run for current main commit `b6e9fdb75f295b4c95f98a07348765c176ab1129`. Do not mark tests/lint passed until its jobs and reports are inspected.

Retain test and lint reports as workflow artifacts for diagnosis. Never weaken or delete tests to obtain a green run.

Do not weaken or delete tests to obtain a green result. Fix failures against the actual contracts and preserve security/business rules.

## 3. Why a persistent autonomous coding swarm is not configured

A true persistent coding swarm requires an execution service that starts multiple coding models, supplies isolated workspaces and scoped tasks, authenticates securely to a model provider, gathers results, reconciles edits and commits only verified work. The repository currently has GitHub Actions for CI and a scheduled ChatGPT continuation task, but no verified persistent coding-agent runner, no model-provider endpoint/credential for GitHub Actions, and no safe multi-agent write coordinator.

Do not add personal access tokens, model API keys, service-role keys or other secrets to source code or workflow YAML. Do not create an unreviewed self-modifying workflow that pushes model-generated code directly to main. No paid service or new secret is authorized.

## 4. Safe parallelization rules

- Parallelize independent tests, lint, builds and read-only investigations.
- Parallel implementation is allowed only with explicit non-overlapping file ownership and a tested integration plan; otherwise one accountable implementation owner writes.
- Respect the existing main-only write policy. Do not create branches or pull requests to simulate parallelism.
- Do not allow two owners to edit the same module, migration, tracker or shared contract concurrently.
- A green CI run is evidence only for the checks it ran, not proof of complete business workflows or production readiness.
- Preserve production data, RLS, guarded RPCs and all approval gates.

## 5. Next execution steps

1. Observe the new three-way CI run and fix real failures without weakening tests.
2. Continue the earliest incomplete, unblocked product capability in `FEATURE_TRACKER.md` and `docs/AGENT_HANDOFF.md`.
3. Use the 18-role review pass for architecture, domain, security, performance, QA and release checks on each meaningful batch.
4. Revisit a true multi-agent runner only if a secure, approved, zero-cost execution option becomes available. Until then, do not describe coordinated roles as 18 independent hosted agents.

## 6. Owner-approved 18-role specialist coordination

The 18 responsibilities are: Chief Project Manager, System Architect, Android Developer, UI/UX Designer, Frontend Developer, Backend Developer, Supabase Engineer, Database Architect, Database Security Engineer, API Integration Engineer, Authentication Engineer, Financial Logic Engineer, Inventory Specialist, Order Management Specialist, Performance Engineer, QA Engineer, Security Auditor and Release Engineer.

They are mandatory review responsibilities inside each active ChatGPT execution. They do not change business rules, task priority, approval gates or the truthful limitation that a repository instruction cannot keep an agent process alive after its execution window ends.


## 7. Acceleration protocol added — dependency queue, checkpoints and diagnostic artifacts

Each continuation now follows a short critical-path loop:

1. Read `docs/EXECUTION_CHECKPOINT.md` first, then validate its HEAD and active-task pointers against `main`; read only the linked handoff/tracker sections and source files needed for that task.
2. Keep one active capability and one accountable writer. Run independent read-only reviews and non-overlapping work in parallel only when file ownership and integration order are explicit. Never create competing writes to the same file or bypass main-only repository policy.
3. Select the highest-priority task whose dependencies are satisfied. If a capability is blocked, record its exact blocker and immediately advance to the next independent, unblocked task rather than waiting or repeating discovery.
4. Run unit tests, lint and debug APK assembly as independent CI jobs. Preserve test/lint reports even when jobs fail, so the next run can inspect exact failures without reconstructing them from console logs.
5. Commit coherent implementation batches and update the checkpoint with HEAD, active capability, completed scope, test evidence, blockers and next task. The checkpoint is a compact index, not a replacement for authoritative specifications.
6. At the start of each invocation, validate the checkpoint against GitHub. If stale or contradictory, the repository's latest code and binding owner decisions win; repair the checkpoint before proceeding.

The protocol improves context efficiency, reduces idle time around blocked tasks, shortens feedback latency and preserves actionable diagnostics. It does not create a persistent background process or 18 independent coding models.