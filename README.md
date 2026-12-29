# MMBAZAAR FINAL ADMIN APP

Central administration platform for three separately governed MM BAZAAR business sectors:

1. MM BAZAAR (own products and business)
2. MM BAZAAR (supplier business)
3. MM BAZAAR (reseller business)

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
