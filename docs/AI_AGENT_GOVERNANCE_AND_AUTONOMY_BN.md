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
