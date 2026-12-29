# Architecture Index

The authoritative technical architecture is docs/MASTER_ARCHITECTURE.md.

## Binding target
One Android Admin App containing three independently implemented business systems:
- Own Business
- Supplier Business
- Reseller Business

Each system has its own code root, UI/navigation/state, domain/use cases, business functions, repositories/data sources, API/RPC contracts, database namespace/tables/functions/triggers/RLS/grants, permissions and financial ledgers.

Only neutral infrastructure may be shared. Cross-model communication uses explicit, versioned and auditable integration contracts. A shared business table with only a sector discriminator is not sufficient.

See docs/BUSINESS_RULES.md for business ownership and money-flow rules, and docs/INDEPENDENCE_AUDIT.md for isolation acceptance evidence.


## Reseller implementation slice — 2026-12-29

Reseller policy settings now have a dedicated Kotlin package root at `feature/resellerbusiness/policy` and a dedicated `ResellerBusinessActivity`. The screen uses only the Reseller policy repository and its own public RPC contracts. It does not inject Own or Supplier business repositories.

Backend settings are stored in `reseller_business.policy_settings`, with private Admin-guarded implementation functions and public RPC wrappers. This establishes the first vertical slice of the strict isolation target; other Reseller capabilities and full Own/Supplier isolation remain pending.
