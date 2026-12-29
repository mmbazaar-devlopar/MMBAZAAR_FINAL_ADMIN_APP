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


## Reseller source snapshot sync (2026-12-29)
- Admin RPC `admin_sync_reseller_source_snapshot(jsonb)` upserts versioned source product snapshots into `reseller_business.catalogue_products`.
- Existing Reseller-owned `markup_percent`, `delivery_charge_override` and `published` state are preserved on source refresh. New source products are created as unpublished drafts.
- Inactive source products are marked in the snapshot and automatically unpublished. Source disappearance is not treated as deletion until a verified source-removal contract exists.
- The RPC is Admin-only. Migrations `20261229112000_reseller_source_snapshot_sync.sql` and `20261229113000_reseller_source_deactivation_guard.sql` applied to `bxffcrmelmrtircrmipp`.

## Reseller profile lifecycle
- Added `reseller_business.resellers` for Reseller-only identity/contact and Admin notes with lifecycle status constraint.
- Added `reseller_business.reseller_status_history` for append-only status transition audit records.
- Both tables have RLS enabled and direct `public`/`anon`/`authenticated` privileges revoked. Admin access is via `private.admin_get_reseller_profiles()` and `private.admin_save_reseller_profile(jsonb)` exposed through authenticated public RPC wrappers and guarded by `private.is_admin()`.
- Migration: `20261229120000_reseller_profile_management.sql`.
- No payout account secrets, existing user identities or legacy tables were modified.
