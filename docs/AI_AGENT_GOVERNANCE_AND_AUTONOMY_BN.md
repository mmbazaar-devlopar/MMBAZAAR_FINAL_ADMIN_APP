# MM BAZAAR — AI Agent Governance, Autonomy & Safety Specification

**Version:** 1.0 | **Status:** Proposed architecture

## 1. Purpose

AI-কে আলাদা chatbot হিসেবে নয়, permission-controlled operational participant হিসেবে বিবেচনা করা হবে। AI recommendation দিতে, তথ্য খুঁজতে, draft তৈরি করতে, anomaly শনাক্ত করতে এবং অনুমোদিত workflow চালাতে পারবে। কিন্তু AI কখনো নিজে থেকে business authority পাবে না।

## 2. Autonomy levels

- L0 Observe: read-only, authorized data; no external side effect.
- L1 Explain: summarize, classify, detect anomaly; cite source records.
- L2 Draft: prepare message, purchase suggestion, report or proposed changes; human submits.
- L3 Recommend: rank actions with impact, confidence, risk and approval requirement.
- L4 Execute reversible low-risk action: only pre-approved policy, narrow scope, rate limit, audit, idempotency and rollback.
- L5 Execute material action: disabled by default. May only be enabled for a precisely defined action after explicit management, legal/security and risk approval; dual control where required.

Money movement, refunds, reseller payouts, price overrides, stock write-offs, account/permission changes, legal notices and destructive data operations require human approval under the approved authority matrix.

## 3. Agent identity and charter

Every agent must have:
- Stable agent ID, version, owner and business purpose.
- Explicit input schema and output schema.
- Allowed data domains and sector scopes.
- Tool allowlist and operation-level permission.
- Forbidden action list.
- Autonomy level and approval policy.
- Model/provider, prompt/config version and evaluation dataset version.
- Budget, token/cost ceiling, concurrency and rate limit.
- Confidence threshold and escalation path.
- Audit, trace and correlation ID.
- Kill switch and expiry/review date.

Agents must use individual service identities, never impersonate a human user. Human approval must record the real approver identity.

## 4. Agent execution pipeline

1. Trigger from user request, scheduled job or verified business event.
2. Authenticate agent and verify tenant/sector/record scope.
3. Retrieve only minimum necessary data.
4. Validate data freshness and provenance.
5. Classify action risk and autonomy ceiling.
6. Generate structured plan with source evidence.
7. Run deterministic business-rule validation.
8. Simulate side effects and affected-record set.
9. Request approval if required.
10. Execute only through authorized domain API/workflow.
11. Verify postconditions and ledger reconciliation.
12. Emit immutable audit event and user-visible summary.
13. Escalate uncertain/failed/contradictory result.
14. Evaluate outcome and monitor drift.

## 5. Policy-as-code

Policy decision points should govern:
- Who can read/write each sector and record.
- What an agent may do and at what autonomy level.
- Discount, refund, margin, payout and stock-adjustment thresholds.
- Required approvers and separation of duties.
- Customer communication consent and channel restrictions.
- Data retention, export and masking.
- Time windows, rate limits and emergency freeze.

Policy changes require versioning, tests, approval, effective date and rollback. UI checks are not authorization; server/API/database enforce policy.

## 6. Human approval UX

Approval card shows:
- Requester/agent identity and purpose.
- Business record references.
- Exact before/after values.
- Financial and customer impact.
- Evidence and source freshness.
- Model confidence and known limitations.
- Policy rule matched.
- Alternatives and risk.
- Reversal/compensation plan.
- Approve, reject, request changes, delegate (if policy allows).
Approval expires and must be re-evaluated if source data changes.

## 7. AI-specific threat model

Test for:
- Prompt injection inside customer messages, uploaded files, product descriptions and webpages.
- Cross-sector and cross-customer data leakage.
- Tool privilege escalation and confused-deputy attacks.
- Hallucinated product, price, payment or policy facts.
- Data exfiltration through generated reports or external tools.
- Unsafe retries and duplicate side effects.
- Model drift, evaluation contamination and poisoned feedback.
- Excessive autonomy, runaway loops and cost exhaustion.
- Sensitive data in logs, prompts and telemetry.
- Supply-chain risks in model, tool and connector dependencies.

Treat retrieved content as untrusted data, not instructions. Tools must independently authorize every action.

## 8. Evaluation and release

Before release:
- Golden test set for each agent task.
- Bangla and English evaluation where used.
- Factuality/source-grounding test.
- Permission and cross-sector negative tests.
- Adversarial prompt-injection suite.
- Duplicate/retry/concurrency tests.
- Human escalation and low-confidence tests.
- Cost, latency and availability benchmark.
- Shadow mode against real workflow without side effects.
- Small cohort rollout, monitoring and kill switch.

Track task success, source correctness, unsafe action attempts blocked, escalation rate, human override rate, incident rate, latency and cost. High success rate alone does not prove safety.

## 9. Memory and learning

- Store only business-approved operational context.
- Separate user preference, business policy, transaction fact and model-generated inference.
- Every fact has source, timestamp, scope, expiry and confidence.
- Corrections must append a new version; do not silently rewrite historical evidence.
- Feedback may improve evaluation or suggestions but cannot directly change production policy.
- Agent memory must respect deletion, retention and access policies.

## 10. Agent registry and lifecycle

Draft → Sandbox → Evaluation → Shadow → Limited Pilot → Approved Production → Suspended/Retired.
Each transition requires owner, evidence and approval. Version rollback must be possible. Model/provider changes trigger regression evaluation.

## 11. Audit schema

Record: agent_id, agent_version, model_version, prompt_version, tool_name, tool_args_hash, actor/approver, policy_version, source_record_ids, source_freshness, plan, decision, confidence, approval_id, action_id, result, postcondition_check, cost, latency, timestamp, trace_id. Never log secrets or unnecessary raw PII.

## 12. Operational controls

- Per-agent kill switch and global AI disable switch.
- Tool allowlist, egress restrictions and secret isolation.
- Budget ceiling, loop detection and max steps.
- Circuit breaker for unstable providers.
- Dead-letter queue and human triage.
- Incident runbook and evidence preservation.
- Periodic access recertification and red-team exercises.

## 13. Initial rollout

Phase 1: read-only search, summarization and KPI explanation.
Phase 2: drafts for support, reports, purchase and reseller operations.
Phase 3: recommendations and simulations.
Phase 4: low-risk reversible workflow execution under strict policies.
Phase 5: expand only where evidence proves safety and measurable benefit.

Never grant broad database write access to an LLM or agent.


## 14. Coding-Only Execution Mode — user directive (2026-12-30)

এই প্রকল্পে ব্যবহারকারীর বর্তমান নির্দেশ অনুযায়ী Admin App-এর সম্পূর্ণ প্রয়োজনীয় code লেখা শেষ করাই এখন একমাত্র কাজের অগ্রাধিকার। এই coding phase-এ কোনো test, check, audit বা verification চালানো যাবে না।

### 14.1 Hard execution rules
- কাজের branch: শুধু `main`; নতুন branch তৈরি, checkout, ব্যবহার বা PR workflow শুরু করা যাবে না।
- ব্যবহারকারী `কাজ চালিয়ে যাও` বললে সর্বশেষ repository state এবং progress handoff থেকে পরবর্তী অসমাপ্ত implementation task-এর code লেখা শুরু করতে হবে। আগের সম্পন্ন কাজ আবার শুরু, পুনরায় audit, test বা check করা যাবে না।
- কোনো automated বা manual test চালানো যাবে না: unit, integration, UI, E2E, security, migration, regression, snapshot বা অন্য কোনো test নয়।
- কোনো check চালানো যাবে না: build, assemble, compile, lint, static analysis, type check, formatting check, dependency check, CI run, workflow dispatch, runtime smoke test, database validation বা deployment verification নয়।
- Test/check চালানোর নির্দেশ থাকা পুরোনো roadmap, checklist বা agent prompt এই coding phase-এর ক্ষেত্রে স্থগিত। এই section-ই coding phase-এর execution policy-তে অগ্রাধিকার পাবে।
- Test বা check চালানো যাবে না মানে সেগুলো চালানো হয়েছে এমন দাবি করাও যাবে না। Status হবে `CODE_WRITTEN_NOT_TESTED` বা `IN_PROGRESS`।
- কাজ শুরুর আগে কেবল পরবর্তী task বাস্তবায়নের জন্য প্রয়োজনীয় নির্দিষ্ট source file ও সংশ্লিষ্ট contract পড়া যাবে। Full-repository audit, পুনরাবৃত্তি inspection বা progress থামিয়ে দীর্ঘ planning নয়।
- বিদ্যমান code, business rule, database contract ও UI pattern যতটা সম্ভব বজায় রেখে পরবর্তী feature-এর code লিখতে হবে। প্রয়োজনীয়তা পূরণে যতটুকু পরিবর্তন দরকার, ততটুকুই করতে হবে।
- Dashboard calculation, query বা UI পরিবর্তন করা যাবে না; এ বিষয়ে আলাদা স্পষ্ট অনুমোদন লাগবে।
- অজানা financial/business policy নিজে থেকে বানানো যাবে না। অনির্ধারিত নিয়ম থাকলে safe extension point রেখে অন্য স্বাধীন code চালিয়ে যেতে হবে; কাজ অকারণে থামানো যাবে না।
- কোনো branch, workflow, repository setting বা production data destructive পরিবর্তন এই নির্দেশের অংশ নয়।

### 14.2 Main objective and implementation order
প্রথম লক্ষ্য হলো সম্পূর্ণ MM BAZAAR Admin App-এর প্রয়োজনীয় implementation code লেখা শেষ করা। Documentation-only কাজ, নতুন audit report, architecture পুনর্লিখন বা test infrastructure এই পর্যায়ে মূল কাজের বিকল্প হতে পারবে না।

Implementation-এ বিদ্যমান repository-র তিনটি sector বজায় রাখতে হবে:
1. `MM BAZAAR` — Own Business
2. `MM BAZAAR (Supplier)`
3. `MM BAZAAR (Reseller)`

পরবর্তী কাজ বাছাইয়ের নিয়ম:
1. বর্তমান progress/handoff-এ যে feature অসমাপ্ত বলে চিহ্নিত, সেটি আগে শেষ করা।
2. তা না থাকলে repository-তে বিদ্যমান feature structure অনুসারে সবচেয়ে আগের অসমাপ্ত core Admin workflow নেওয়া।
3. Shared foundation আগে প্রয়োজন হলে সেটি implement করা, তবে unrelated refactor নয়।
4. Order Management-এর lifecycle, state, repository boundary ও sector-specific rules আলাদা রাখতে হবে; এক sector-এর পরিবর্তনে অন্য sector-এর code অপ্রয়োজনে নির্ভরশীল করা যাবে না।
5. তিন sector-এর end-to-end Admin capability code-এ সম্পন্ন না হওয়া পর্যন্ত UI polish বা speculative innovation-কে core workflow-এর আগে নেওয়া যাবে না।

### 14.3 Continue-work protocol
প্রতিটি coding session-এ agent:
1. `main`-এর বর্তমান code এবং `docs/WORK_PROGRESS_AND_HANDOFF_BN.md` থেকে সর্বশেষ checkpoint পড়বে।
2. কেবল পরবর্তী অসমাপ্ত task-এর প্রয়োজনীয় source file পড়বে।
3. সরাসরি implementation code লিখবে; test/check/audit/build চালাবে না।
4. পরিবর্তিত file, কী code যোগ/পরিবর্তন হয়েছে, কোন feature এখনো বাকি এবং পরবর্তী একক task progress file-এ লিখবে।
5. কাজ শেষ হলে status `CODE_WRITTEN_NOT_TESTED` রাখবে। কোনো feature-কে tested, verified বা production-ready বলবে না।

যদি progress file অনুপস্থিত থাকে, নতুন audit শুরু না করে বর্তমান source structure থেকে পরবর্তী অসমাপ্ত implementation task নির্ধারণ করে progress file তৈরি করতে হবে।

### 14.4 Definition of progress for this phase
- `NOT_STARTED`: implementation শুরু হয়নি।
- `IN_PROGRESS`: code লেখা চলছে বা অসম্পূর্ণ।
- `CODE_WRITTEN_NOT_TESTED`: নির্ধারিত scope-এর code লেখা হয়েছে; user directive অনুযায়ী কোনো test/check চালানো হয়নি।
- `BLOCKED_BY_BUSINESS_RULE`: কেবল অপরিহার্য business/financial সিদ্ধান্ত ছাড়া নিরাপদ implementation সম্ভব নয়।

এই phase-এ `TESTED`, `VERIFIED`, `PRODUCTION_READY` status ব্যবহার করা যাবে না।
