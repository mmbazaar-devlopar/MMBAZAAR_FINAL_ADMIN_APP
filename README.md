# MMBAZAAR FINAL ADMIN APP

Central administration platform for three separately governed MM BAZAAR business sectors:

1. MM BAZAAR (own products and business)
2. MM BAZAAR (supplier business)
3. MM BAZAAR (reseller business)



## Canonical GitHub repository — mandatory

The only target repository for this project, all five team branches, commits, pull requests and automated merges is **`mmbazaar-devlopar/MMBAZAAR_FINAL_ADMIN_APP`**. Verify this exact owner/repository before every GitHub operation. Never switch to a similarly named repository or a connector/search default.

`mmbazaar-devlopar/MM_BAZAAR_ADMIN_APP` is the old Admin App and is **read-only reference material only**, never the target. The User App and Website repositories are also read-only integration references. If the canonical target cannot be verified, stop all writes rather than guessing.

## Authoritative project documents

Read these before making changes:

- [PROJECT_GUIDE.md](PROJECT_GUIDE.md): mandatory agent and engineering rules.
- [docs/MASTER_ARCHITECTURE.md](docs/MASTER_ARCHITECTURE.md): target application, module, integration and security architecture.
- [docs/BUSINESS_RULES.md](docs/BUSINESS_RULES.md): confirmed business rules and unresolved decisions.
- [docs/AGENT_HANDOFF.md](docs/AGENT_HANDOFF.md): required context and workflow for every AI/developer agent.
- [FEATURE_TRACKER.md](FEATURE_TRACKER.md): feature status and acceptance gates.
- [PROJECT_STATUS.md](PROJECT_STATUS.md): current project state and next approved work.

## Important

This repository starts as an architecture and migration destination. Do not claim that the application implementation, migration, build, tests, financial validation, or runtime verification are complete until evidence exists. Preserve the existing Admin App's working behavior during migration.

## Strict three-model independence

Own Business, Supplier Business and Reseller Business are three independently implemented business systems inside one Android Admin App. Their code, business data, functions, repositories, workflows, permissions and financial ledgers are separate. Only neutral infrastructure may be shared. Cross-model exchange uses explicit integration contracts; see docs/MASTER_ARCHITECTURE.md and docs/BUSINESS_RULES.md for binding details. This is a target requirement, not a claim that implementation has already been verified.

## Product ambition and complete scope

The owner is non-technical and expects the agent to deliver the project end to end. The target is a premium, futuristic, accessible and high-performance business operating platform, not a dashboard mockup. See:
- `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md` — binding visual, UI/UX and quality standard.
- `docs/COMPLETE_CAPABILITY_CATALOG.md` — full operational capability inventory for shared administration, Own, Supplier, Reseller and integrations.

These are scope and quality requirements, not claims that all capabilities are implemented. Check `PROJECT_STATUS.md`, `TASKS.md` and `FEATURE_TRACKER.md` for actual progress and evidence.

## Production readiness and delivery standard

The binding definition of complete features, verification evidence, backend reliability and production release gates is documented in docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md. Routine local verification is part of normal development. Production readiness must be evidenced, not inferred from a polished UI, successful compile or documentation. Production release and destructive production operations remain approval-gated.

## Full three-workspace lifecycle map

The complete capability inventory is `docs/COMPLETE_CAPABILITY_CATALOG.md`. Its required Own, Supplier and Reseller workspace navigation and end-to-end lifecycle map is binding. The detailed business-flow roadmap supplied by the owner is represented there, including order ownership, supplier handoff/remittance, reseller pricing/fulfilment/payout, integration contracts and unresolved policy gates.

The canonical visual tokens and screen acceptance rules are in `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md`. The palette defines a midnight-navy foundation, visible champagne-gold MM BAZAAR brand accent, separate teal/blue/violet workspace signatures, semantic status colors, and light/dark mappings. It is a design target, not a claim that all screens already use it.

## Multi-chat collaboration

Five-chat collaboration and branch ownership are defined in `docs/MULTI_CHAT_ORCHESTRATION.md`. The live coordination records are `TEAM_TASK_BOARD.md`, `TEAM_LOCKS.md` and `TEAM_HANDOFF.md`. Each chat must use its assigned branch and submit a PR to `main`; never let two teams edit the same file. This is an invocation-based workflow, not a continuously running agent service.
