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
