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


## Reseller namespace foundation — 2026-12-29

Applied migration: `supabase/migrations/20261229100000_reseller_isolated_policy_settings.sql`.

Created:
- Schema `reseller_business` (direct usage revoked from public, anon and authenticated).
- Table `reseller_business.policy_settings` with RLS enabled and direct table privileges revoked.
- Private functions `private.admin_get_reseller_policy_settings()` and `private.admin_save_reseller_policy_settings(text,jsonb)`, guarded by `private.is_admin()`.
- Public authenticated RPC wrappers `public.admin_get_reseller_policy_settings()` and `public.admin_save_reseller_policy_settings(text,jsonb)`.

Pricing, delivery and payout sections are configured independently. No settings row/section is considered configured until Admin saves it. Existing legacy `public.reseller_*` tables were not moved, altered or deleted. This is the first isolated Reseller settings slice, not the complete Reseller database.


## Reseller isolated catalogue (2026-12-29)
- `reseller_business.catalogue_products` stores a Reseller-owned projection of eligible source products. Provenance columns: `source_sector`, `source_product_id`, `source_supplier_id`, `source_revision`, `source_updated_at`, and `source_snapshot`.
- Pricing columns preserve `source_base_price`, `markup_percent`, and calculated `customer_price`; `delivery_charge_override` remains separate. `published` is controlled only through the guarded Admin RPC.
- Direct anon/authenticated table access is revoked and RLS is enabled. Admin RPCs: `admin_get_reseller_catalogue()` and `admin_save_reseller_catalogue_product(jsonb)`.
- Publishing requires configured Reseller pricing and delivery policy. Backend validates markup against configured bounds and uses product-level markup only when scope is `per_product`; other scopes use the configured default. The catalogue table never queries Own/Supplier tables.
- Migrations: `20261229110000_reseller_isolated_catalogue.sql`, `20261229111000_reseller_catalogue_policy_enforcement.sql` (applied to `bxffcrmelmrtircrmipp`).
