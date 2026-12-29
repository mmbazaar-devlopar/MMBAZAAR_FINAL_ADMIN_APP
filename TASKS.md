# MM BAZAAR FINAL ADMIN APP — TASKS

## Binding architecture task
Implement Own Business, Supplier Business and Reseller Business as three fully independent systems inside one Android app.

## Required tasks
- [ ] Preserve and complete Own Business under its own code root, database namespace, functions, repositories, permissions and ledgers.
- [ ] Preserve and complete Supplier Business under its own code root, database namespace, functions, repositories, permissions and ledgers.
- [ ] Implement Reseller Business as an independent code/data/function system.
- [ ] Remove business-level cross-imports, cross-repository calls and shared business calculations.
- [ ] Establish separate own_business, supplier_business and reseller_business namespaces in approved Supabase project bxffcrmelmrtircrmipp, after safe schema inspection.
- [ ] Establish separate RLS/grants and model-owned RPCs/functions/triggers.
- [ ] Implement only explicit versioned integration contracts between models and connected apps.
- [ ] Record code/data/function/permission/failure isolation evidence in docs/INDEPENDENCE_AUDIT.md.
- [ ] Preserve existing production data; destructive changes require explicit owner approval.

## Execution order
Resume the active module recorded in PROJECT_STATUS.md and docs/AGENT_HANDOFF.md. Batch related implementation. Do not repeat completed work. Keep status truthful and update relevant docs at meaningful milestones.

## Authority
Latest explicit owner decision → docs/BUSINESS_RULES.md → MASTER_INSTRUCTION.md → PROJECT_GUIDE.md → docs/MASTER_ARCHITECTURE.md → other project records.
