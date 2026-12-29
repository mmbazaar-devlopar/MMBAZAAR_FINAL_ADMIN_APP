# Database Architecture Index

The authoritative database and security target is documented in docs/MASTER_ARCHITECTURE.md and docs/BUSINESS_RULES.md.

## Approved backend
Supabase project: bxffcrmelmrtircrmipp only.

## Required independent namespaces
- own_business
- supplier_business
- reseller_business

Each namespace must own its business tables/records, database functions/RPCs, triggers, RLS policies, grants and audit records. No shared business table distinguished only by a sector discriminator. No cross-model direct table access.

Authentication identity/session may remain shared infrastructure, but business permissions and records must be separately scoped. Cross-model exchange must use explicit, versioned, narrowly scoped integration contracts/events.

## Safety
This is the target architecture, not proof that the namespaces already exist. Inspect current schema/migrations before additive changes. Preserve existing data/settings. Never expose service-role credentials in the client. Destructive production changes require explicit owner approval.
