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


## Reseller per-reseller catalogue eligibility — 2026-12-29

Applied to approved Supabase project `bxffcrmelmrtircrmipp`:

- Added nullable `reseller_business.resellers.markup_percent` for Admin-configured `per_reseller` pricing scope, with non-negative constraint.
- Added `reseller_business.reseller_catalogue_access`, uniquely mapping each Reseller profile to each Reseller-owned catalogue product. It stores eligibility, effective markup, customer price, effective delivery charge, explicit delivery override, audit actor and timestamps.
- RLS enabled; direct anon/authenticated table access revoked.
- Added Admin-guarded `admin_get_reseller_product_access(uuid)` and `admin_save_reseller_product_access(uuid,uuid,boolean,numeric,numeric)` RPCs.
- Extended Admin profile read/save RPCs to expose and validate per-reseller markup against configured policy min/max. Active profiles require a markup when the selected policy scope is per_reseller.
- Updated catalogue save publication gate: global/per-product price is calculated at product level; per-reseller/per-reseller-product pricing is calculated only in the reseller/product assignment context.
- Updated source snapshot sync to recalculate active reseller assignment customer prices after authoritative source-base-price changes, refresh policy-derived delivery charge where no explicit assignment override exists, and disable assignments when a source product becomes inactive.
- No existing records were deleted or rewritten. No Own/Supplier tables were changed. Supplier purchase cost remains confined to Admin/source integration and is not intended for Reseller client publication.

Migrations: `20261229130000_reseller_per_reseller_catalogue_eligibility.sql`, `20261229131000_reseller_pricing_scope_publish_gate.sql`, `20261229132000_reseller_access_delivery_override_and_source_reconcile.sql`.

External Reseller client access is not yet implemented. Do not grant public/anon execution to these Admin RPCs or expose source base price/supplier cost; authenticated Reseller identity binding and a separate safe projection are still required.



## Reseller policy-driven assignment reconciliation — 2026-12-29
- Applied migration `20261229133000_reseller_policy_assignment_reconciliation.sql` to approved project `bxffcrmelmrtircrmipp`.
- Saving a pricing policy now reconciles existing eligible reseller/product assignments against the selected global, per-reseller, per-product or per-reseller-product scope and recalculates customer prices from the current authoritative source base price.
- Assignments with missing/out-of-range effective markup are disabled and their customer price is cleared (fail-closed). The existing assignment markup is retained as the effective value only for per-reseller-product scope.
- Saving delivery policy refreshes eligible assignments that do not have an explicit per-reseller/product delivery override. Explicit overrides are preserved.
- Payout policy changes remain configuration-only; no payout/order ledger exists yet.


## Reseller authenticated account binding and safe catalogue projection — 2026-12-29

Migration authored: `supabase/migrations/20261229140000_reseller_account_binding_and_catalogue_projection.sql` (**not applied** to the approved Supabase project; the additive Auth identity binding and authenticated client RPC require the normal live-access/security approval gate).

- Adds nullable unique `reseller_business.resellers.auth_user_id` referencing `auth.users`; one Auth account can be bound to at most one Reseller profile. Deleting an Auth account only clears the binding; it does not delete the Reseller business record.
- Extends Admin-only profile read/save RPCs to manage the binding. Binding accepts only an existing, unblocked `public.users` customer identity and rejects staff identities. Admin notes and other profile fields remain Admin-only.
- Adds a trusted identity resolver using `auth.uid()` and active Reseller profile status. No reseller identifier is accepted from the client as an authority claim.
- Adds authenticated `public.reseller_get_my_catalogue()`, returning only the caller's active profile summary and its published, eligible catalogue rows with customer-facing price and delivery charge. It deliberately excludes source base price, supplier purchase cost, supplier identifiers, Admin notes and other private profile fields.
- Direct table access remains revoked; the client projection is a narrowly scoped RPC. Unlinked/inactive/blocked accounts and unconfigured pricing/delivery policy fail closed.

The migration is committed as code but not live-applied. Do not mark external Reseller App/Website integration complete until those clients adopt the RPC and the backend migration is approved/applied.


## Reseller order intake and Admin queue — 2026-12-29

Migration authored: `supabase/migrations/20261229141000_reseller_order_intake_and_admin_queue.sql` (**not applied**; it introduces authenticated order submission and Admin order-read RPC grants and remains behind the live-access/security approval gate).

- Adds independent `reseller_business.orders`, `reseller_business.order_items` and append-only `reseller_business.order_status_history`; no writes to legacy `public.orders`.
- Authenticated order submission derives the Reseller identity from the account binding and `auth.uid()`; the client cannot choose a reseller ID or authoritative prices.
- Backend validates current active reseller identity, configured pricing/delivery policies and every product's current published/eligible assignment. Client-supplied prices, markup, source ownership and delivery amounts are ignored.
- Each item snapshots source owner/product/supplier identifiers, source base price, reseller markup, customer price, delivery charge and quantity. The order stores the product subtotal and configured delivery-scope snapshot.
- Initial status is only `submitted`. Submission does not accept, dispatch, deliver, collect payment or create a reseller payable. No status mutation RPC is provided because transition rules are not approved.
- App/Website submission channels are recorded as client-provided channel metadata. WhatsApp intake is not included until the owner-approved identity verification/attribution process exists.
- Admin queue RPC is Admin-guarded and paginated/searchable. RLS is enabled and direct table access remains revoked.

This migration depends on `20261229140000_reseller_account_binding_and_catalogue_projection.sql` and is not live-applied. Android Admin queue source is CODE COMPLETE / NOT VERIFIED; live backend integration remains pending migration approval/application.


## Reseller operational dashboard RPC — 2026-12-29

The pending order-intake migration also defines Admin-guarded `admin_get_reseller_dashboard()`. It returns only Reseller-owned operational counts (total/active/pending resellers, published catalogue products, eligible reseller-product assignments, submitted Reseller orders) and policy-configured flags. It contains no Own/Supplier metrics and no financial totals. The RPC is not live until the pending migration is approved and applied.


## Reseller customer collection event ledger — 2026-12-29

The pending Reseller order migration now also defines append-only `reseller_business.customer_collection_events` and an Admin-guarded `admin_record_reseller_customer_collection(uuid,numeric,text,text,text)` RPC. Each entry records the actual received amount, Admin-entered payment method, optional reference/note, timestamp and Admin actor. Direct table access is revoked; no update/delete or automatic status transition exists. The Admin order queue returns the recorded collection entries and their sum. This is a record of actual customer money received by MM BAZAAR, not an automatic revenue/profit or reseller-payout calculation. Delivery charge allocation, payable and payout remain separate/unimplemented. The migration is not applied live.


The authenticated catalogue projection also returns the configured delivery-charge scope and each assigned product's effective reseller markup, alongside customer price and delivery charge. It still excludes source base price and supplier purchase cost.

## Own Business isolated expense ledger — 2026-12-29

- Added migration source `20261229150000_own_business_isolated_expense_ledger.sql` creating `own_business.expenses` as a dedicated Own Business expense store.
- Added Admin/Finance-guarded private RPC implementations and authenticated public wrappers: `admin_get_own_expenses` (cursor pagination) and `admin_add_own_expense`. Direct schema/table access is revoked; the RPCs enforce finance permission and input constraints.
- Updated Android `SupabaseOwnExpenseRepository` to use the isolated RPCs instead of the shared `public.expenses` table. Existing shared expense records were not copied, altered or deleted.
- Migration source is committed but NOT applied to the live Supabase project. The Own expense screen therefore requires this migration before the new path can operate against live backend. No live schema/data changes were made.


## Own Business strict ownership and read projections — 2026-12-29

- Added migration source `20261229151000_own_business_strict_product_ownership_and_inventory_projection.sql`. Own inventory reads include only products explicitly marked `products.supplier_id = 'own'`; null/unclassified and supplier-owned products are excluded. Own purchase and stock-adjustment RPCs now have strict product ownership checks before mutation.
- Android Own Inventory now reads products, stock metrics, purchases and adjustments through the dedicated Own-only snapshot RPC rather than combining separate legacy projections.
- Added `20261229152000_own_business_collection_attribution_guard.sql`: Finance-only collection reads include only orders where every item product ID resolves to an explicitly Own-owned product. Mixed, malformed, empty and unclassified orders are excluded; no mixed-order receipt allocation is inferred.
- Added `20261229153000_own_business_order_attribution_read_model.sql`: read-only Own Orders projection includes only complete orders whose every item resolves to an explicitly Own-owned product. It never uses generic `source` or `order_source` fields. Mixed/unclassified baskets remain excluded pending a sector-split fulfilment/financial contract.
- Android Own Orders now has a dedicated repository path, refresh, search, status filter, detail display and CSV sharing. No status, refund, courier or financial mutation is exposed.
- These migration sources are committed but NOT APPLIED to live Supabase. Android code is CODE COMPLETE / NOT VERIFIED; no live database change occurred in this work.


## Own Business customer contact projection — 2026-12-29

- Added migration source `20261229154000_own_business_customer_contact_projection.sql` with Finance-independent Order Manager-guarded, paginated/searchable `admin_get_own_customer_contacts`.
- Customer contacts are derived only from complete Own orders whose every item product ID maps to `products.supplier_id='own'`. Authenticated user ID is preferred as the grouping key, then normalized phone, then order ID for contacts without either. This is a read model, not an identity verification system or a separately managed customer master.
- Android Own Business now has its own Customers domain/repository/controller/view and navigation destination, with search, pagination and CSV export. Supplier, Reseller and mixed-order contacts are excluded.
- Migration is committed but NOT APPLIED to live Supabase. Android source is CODE COMPLETE / NOT VERIFIED for the read-only contact directory.


## Own Business purchase history pagination — 2026-12-29

- Added migration source `20261229155000_own_business_purchase_history_pagination.sql` with an Order/Product Manager-guarded offset-paginated purchase history RPC.
- Purchase rows join only products explicitly marked `supplier_id='own'`; Supplier and unclassified product purchase rows are excluded.
- Android Own Purchases now loads history in 50-row pages, appends further pages, and refreshes the first page after a confirmed purchase. Existing purchase recording still uses the strict Own-only write RPC from migration `20261229151000`.
- Migration is NOT APPLIED to live Supabase; source is CODE COMPLETE / NOT VERIFIED.


## Own Business customer collection recording — 2026-12-29

- Added migration source `20261229156000_own_business_customer_collection_recording.sql` with a Finance-guarded, append-only RPC to record an actual customer receipt against a complete all-Own order.
- The RPC revalidates every item product ID against `products.supplier_id='own'`, validates positive amount/method/reference/note, records `auth.uid()` and relies on the existing append-only collection table. Mixed/unclassified orders are rejected.
- Android Own Finance now exposes a confirmation-gated collection entry form and calls the dedicated RPC. Successful writes refresh the collection ledger. Timeout/server-error outcomes block immediate resubmission until the ledger is refreshed and reconciled.
- Recording a collection does not mark the order paid/delivered, calculate revenue/profit, or create a financial summary. Migration is NOT APPLIED to live Supabase; source is CODE COMPLETE / NOT VERIFIED.


## Own Business inventory movement pagination — 2026-12-29

- Added migration source `20261229157000_own_business_inventory_movement_pagination.sql` with an authenticated Product Manager-guarded paginated union of Own purchase and stock-adjustment events.
- Every movement joins a product explicitly marked `supplier_id='own'`; supplier and unclassified movements are excluded. The Android Own Inventory screen now loads 50 movement rows at a time and supports load-more while keeping product stock metrics separate.
- Migration is NOT APPLIED to live Supabase. Source is CODE COMPLETE / NOT VERIFIED.


## Own Dashboard order summary — 2026-12-29

- Added migration source `20261229158000_own_business_order_dashboard_summary.sql` with a Product/Order Manager-guarded lightweight aggregate over complete all-Own orders only.
- The RPC returns order count and stored order total; it never labels the total as Cash Received or Revenue. Android dashboard uses this small summary instead of loading every order row.
- Migration is NOT APPLIED to live Supabase. Source is CODE COMPLETE / NOT VERIFIED.


## Own Business integration boundary — User App / Website checkout — 2026-12-29

- The current User App and Website checkout adapters call `place_order_with_guest_token` and submit product identifiers as each cart item's `id`, with quantity and selected variant fields. The final Supabase project currently has no function with that name (live catalog/order data are also currently empty), so the existing checkout-to-orders path is not active on the final project.
- Own Admin order/customer/collection read models now target canonical `own_business.orders` / `order_items` after migration `20261229159300`, which idempotently imports only complete all-Own legacy orders. Legacy `public.orders` is preserved.
- The User App/Website checkout intake function is still absent from final Supabase. Do not create a new intake function by guessing delivery-charge, tax, coupon, payment verification or mixed-basket split rules. A versioned server-side intake contract and client integration are still required. No User App/Website repository was modified.


## Own Business canonical products and inventory — 2026-12-29

- Added migration `20261229159000_own_business_canonical_products.sql`: creates `own_business.products`, copies existing explicitly Own-owned product rows idempotently, enables RLS and revokes direct client table access. Existing `public.products` rows are not deleted or rewritten by the copy.
- Own product Admin RPC implementations now read/write `own_business.products`. A guarded trigger mirrors canonical Own product inserts/updates into `public.products` as a neutral storefront projection for the current User App/Website readers; Admin source-of-truth is no longer the shared table. The trigger refuses to overwrite a row owned by another catalogue.
- Added migration `20261229159100_own_business_canonical_inventory_ledgers.sql`: creates `own_business.inventory_purchases` and `own_business.inventory_adjustments`, copies existing Own-linked rows idempotently, and switches purchase, stock-adjustment, inventory snapshot, purchase history and movement RPCs to those canonical tables. Legacy public tables are preserved.
- Added migration `20261229159200_own_business_order_attribution_canonical_products.sql`: switches Own order/customer/collection attribution checks from the storefront mirror to canonical `own_business.products`.
- These migrations are committed but NOT APPLIED to live Supabase. The Android repositories already use the preserved RPC contracts and are CODE COMPLETE / NOT VERIFIED for this source transition. No live database changes occurred.


## Own Business canonical orders and normalized items — 2026-12-29

- Added migration `20261229159300_own_business_canonical_orders_and_read_models.sql`: creates `own_business.orders` and normalized `own_business.order_items`, copies only complete legacy orders whose every item product ID maps to canonical `own_business.products`, and copies raw item snapshots without inventing missing quantity/price values.
- Existing `public.orders` is preserved. The new Admin order queue, dashboard summary, customer contact projection and customer collection validation/read functions now target `own_business.orders` / `order_items` / `customer_collections`.
- Customer collection order foreign key is added after copying verified all-Own orders. Mixed, malformed, empty and unclassified legacy orders are not copied.
- This migration does not implement customer checkout intake or order lifecycle mutations. The existing User App/Website checkout RPC is absent from final Supabase, and delivery/price/tax/coupon/payment/mixed-basket rules remain unresolved. Migration is NOT APPLIED to live Supabase.


## Own Business actual delivery expense ledger — 2026-12-29

- Added migration `20261229159400_own_business_delivery_expense_ledger.sql` creating `own_business.delivery_expenses` with a Finance-guarded paginated read RPC and append-only actual-cost recording RPC.
- Each record is tied to a canonical Own order and stores actual incurred amount, optional provider/tracking reference, note, timestamp and authenticated Admin actor. Direct table access is revoked.
- Android Own Finance now supports confirmation-gated recording, paginated history and CSV export. This ledger is explicitly actual courier/provider cost, separate from customer delivery charge, customer collection and general expenses. No courier booking/provider integration or customer charge formula is inferred.
- Migration is NOT APPLIED to live Supabase; source is CODE COMPLETE / NOT VERIFIED.


## Supplier Business commercial terms — prepared migration (2026-12-29)

Migration source: `supabase/migrations/20261229159500_supplier_product_commercial_terms.sql`.

- Adds `public.products.supplier_delivery_charge numeric(12,2) NOT NULL DEFAULT 0` with a non-negative constraint. This is a per-supplier-product delivery charge and remains separate from `purchase_price`, supplier markup and supplier-collected COD.
- Uses the existing `public.suppliers.profit_percent` and `pricing_mode='purchase_plus_percentage'` fields. Database triggers recalculate supplier `products.price` from `purchase_price × (1 + profit_percent / 100)` when supplier pricing mode/rate or supplier product purchase cost changes. Own products are excluded.
- Adds `public.admin_set_supplier_product_delivery_charge(p_product_id text, p_delivery_charge numeric)`, a public authenticated wrapper over a private SECURITY DEFINER implementation. The private implementation requires `private.can_manage_products()` and rejects Own products, invalid IDs and negative/out-of-range amounts.
- `admin_get_supplier_products()` returns `products.*`, so the new delivery-charge field is included after migration application.
- Migration is committed as source only and has NOT been applied to the live approved Supabase project. No live schema or data has changed.
- Required follow-up: shared User App/Website checkout must preserve immutable order-item snapshots of supplier purchase cost, markup percentage, customer price and per-product delivery charge, and expose the separate delivery charge. This migration alone does not complete order-time snapshot or customer-channel integration.

## Supplier order commercial snapshots — migration 20261229159600

- Adds `public.orders.supplier_delivery_charge_total numeric(12,2)` with a nonnegative constraint.
- Adds a private SECURITY DEFINER before-insert trigger on `public.orders`. For supplier-owned order items it reads authoritative values from `public.products` and `public.suppliers`, snapshots `supplierId`, `purchasePrice`, `profitPercent`, `customerPrice` and `supplierDeliveryCharge`, and adds the per-unit product delivery charge multiplied by quantity to the saved order delivery/payable totals.
- Supplier checkout fails closed unless purchase cost exists and the supplier uses `purchase_plus_percentage` pricing. Own items are not modified.
- This is an integration bridge for the existing neutral storefront order intake. It is not a substitute for the required fully isolated `supplier_business` namespace; the canonical namespace migration and Admin repository cutover remain outstanding.
- Migration is prepared only. It has not been applied to the approved live project.

## Supplier tracking metadata — migration 20261229159700

- Adds private implementation and authenticated wrapper RPC `admin_update_supplier_fulfillment_tracking`.
- Requires `private.can_manage_orders()`, verifies the order-time supplier item attribution, bounds input lengths, and inserts/updates supplier order reference, courier, tracking ID and internal note.
- On conflict it intentionally does not update `supplier_order_status`; new metadata rows start at `not_ordered`. Supplier lifecycle transition policy remains separate and unimplemented.
- Migration is prepared only and NOT APPLIED.

## Supplier catalogue visibility — migration 20261229159800

- Adds `admin_set_supplier_product_active`, guarded by `private.can_manage_products()`.
- Updates only non-Own product rows and rejects missing/Own product IDs. It changes catalogue visibility only; no order snapshots or historical orders are rewritten.
- Migration is prepared only and NOT APPLIED.


## ResellHat integration (2026-12-29)
- Applied migrations `20261229160000_resellhat_supplier_integration` and `20261229160010_resellhat_secret_rpcs` in the approved project.
- Added `private.supplier_integration_secrets` with RLS enabled and direct privileges revoked from public, anon and authenticated; service_role is the only direct accessor.
- Added `public.resellhat_store_api_key(text)` and `public.resellhat_get_api_key()`, executable only by service_role. The Edge Function uses these RPCs so the private schema is not exposed through the Data API.
- Added a unique supplier/external-product index to make product sync idempotent.
- Provider credentials are never returned to the Android client after storage.


## Reseller Website integration and client projection privacy — 2026-12-29

Applied additive migrations to approved project `bxffcrmelmrtircrmipp`:
- Account binding and safe reseller catalogue projection.
- Independent `reseller_business.orders`, `order_items`, `order_status_history` and `customer_collection_events` intake/Admin queue structures.
- `reseller_business.wishlist_items` with RLS and no direct client table grants.
- Authenticated `reseller_apply`, `reseller_get_my_profile`, `reseller_get_my_orders`, `reseller_get_my_wishlist` and `reseller_toggle_my_wishlist` RPCs.
- Privacy-safe `reseller_get_my_catalogue` and `reseller_get_my_orders` projections: source base price, supplier purchase cost, source supplier identity and source product identifiers are not returned to the Reseller Website. The RPC exposes customer price, configured markup/margin and delivery amount only.
- `reseller_business.resellers` now stores `business_name` and `website_url` separately.

Applied migration records in Supabase: `reseller_account_binding_and_catalogue_projection`, `reseller_order_intake_and_admin_queue`, `reseller_website_self_service`, `reseller_website_catalogue_projection`, `reseller_application_business_profile_fields`, and `reseller_client_projection_privacy`. Corresponding SQL source files are maintained under `supabase/migrations/`.

Security verification: all ten current `reseller_business` tables have RLS enabled; direct `anon` and `authenticated` SELECT privileges are false. The seven website-facing RPCs have `authenticated` EXECUTE and no `anon` EXECUTE. No production reseller account/order was seeded.

Order semantics: website order submission is `submitted` only. Delivery amount is a reseller-borne cost and remains separate from customer product payable. Order snapshots preserve source base price and source ownership for Admin accounting, but those fields are not exposed by reseller-side read RPCs. Admin fulfilment, collection reconciliation and payout lifecycle remain pending.
## Reseller Admin application review details — 2026-12-29

- Applied migration `20261229146000_reseller_admin_application_details.sql`.
- `admin_get_reseller_profiles()` now includes `business_name` and `website_url` for Admin-only profile review.
- Admin Reseller profile model/repository/view now read, search and display those website application fields. Existing status/markup/auth binding actions remain unchanged.
- No application business details or user records were rewritten.

### ResellHat sync runtime fix — 2026-12-29

- `resellhat-sync` Edge Function deployed as ACTIVE version 3 in project `bxffcrmelmrtircrmipp`; JWT verification remains enabled.
- Fixed the sync credential guard to validate the scalar value returned by `resellhat_get_api_key()` rather than referencing an undefined variable.
- Deduplicated supplier source product IDs before batched upsert to avoid PostgreSQL's duplicate conflict-key failure.
- Confirmed the three integration migrations (`20261229160000`, `20261229160010`, `20261229160020`) are applied. Current supplier integration has no supplier profile/product/key records; no live products were imported in this session.


## Own Business live backend repair — 2026-12-30

- Applied the Own Business expense, strict product ownership, customer-contact, purchase-history, collection guard/idempotency, inventory movement, order summary, canonical product, canonical inventory ledger, canonical order/read-model and delivery-expense migrations to approved project `bxffcrmelmrtircrmipp`.
- Applied Supplier tracking metadata and catalogue visibility RPC migrations so the corresponding Admin actions have public authenticated RPC endpoints.
- Corrected the canonical inventory migration to explicitly add unique ID indexes before using `ON CONFLICT (id)`; corrected the canonical order migration's quantity regex and removed a duplicated trailing SQL fragment.
- Verified the expected public Own Business read/write RPC signatures exist, including the six-argument idempotent collection RPC. Older five-argument overload remains for backward compatibility.
- No legacy tables or business records were deleted. This repairs backend dependencies only; end-to-end verification of every screen, permission path and data response is still pending.


## Live database independence verification — 2026-12-29

Read-only inspection of approved project bxffcrmelmrtircrmipp found:
- reseller_business: 10 tables, all with RLS enabled.
- public: 42 tables and 1 view; all 42 tables have RLS, but RLS presence does not establish business-sector isolation.
- No own_business schema and no supplier_business schema exist in the live project at inspection time.
- Own, Supplier and legacy Reseller business records still use shared public objects. Examples include shared products/orders/suppliers and legacy Own/Supplier/Reseller tables whose foreign keys point to those shared objects.
- Reseller's dedicated schema is a partial isolation slice; it does not make the complete Reseller business independent while legacy public tables remain in use.

Status: NOT INDEPENDENT / REMEDIATION REQUIRED. Do not claim the target namespaces exist until live schema inspection proves it. Additive schemas, data backfill, parity checks and safe read/write cutover are required. Preserve legacy data and tables; destructive cleanup needs explicit owner approval. See docs/INDEPENDENCE_AUDIT.md Section 7.


## Pending migration source correction — 2026-12-29
- Corrected the malformed dollar-quote delimiters in `20261229159100_own_business_canonical_inventory_ledgers.sql` (`DO $$ ... $$;`). The source migration was syntactically invalid before this correction.
- This is a repository-only correction. The migration remains unapplied in the approved live Supabase project; no production schema or records were changed.

## Own Business dashboard reporting source boundary — 2026-12-30
- Dashboard reads existing authenticated Own-only repository projections for products, inventory, orders, purchase history, operating expenses, customer collections, actual delivery expenses and customer contacts.
- No schema, RPC, policy, grant, trigger or production record was changed for this dashboard update.
- Existing reporting limitations remain: order total is a stored customer-order snapshot, not recognized revenue; expense records do not expose payment state/category; customer collections do not establish full receivables allocation; no opening cash balance is available. Therefore P&L, margin, receivables and cash balance/flow remain unavailable in the UI.


## 2026-12-30 — Additional runtime permission and RPC repair

- Supersedes earlier notes that marked Own Business migrations as pending: the listed Own Business migrations have now been applied to approved project `bxffcrmelmrtircrmipp`.
- Granted `authenticated` execution on the three narrowly scoped private authorization helpers `can_manage_products()`, `can_manage_staff()` and `can_manage_orders()`. Each helper is `SECURITY DEFINER` and evaluates the current Admin role before returning permission; this fixes RLS policies failing with `permission denied for function ...`.
- Granted authenticated execution on `private.admin_get_reseller_profiles()` because its public PostgREST wrapper is `SECURITY INVOKER` and delegates to that guarded implementation.
- Added the missing public PostgREST entry point `public.admin_get_own_orders()` delegating to the guarded private implementation. This fixes the Android repository's `/rest/v1/rpc/admin_get_own_orders` route.
- Confirmed all four function grants and the public Own orders RPC exist. Current canonical table counts: Own products 0, Own orders 0, Own inventory purchase/adjustment/collection/expense rows 0; Supplier products 512; Reseller accounts/catalogue products 0. Empty Own/Reseller data is reported as empty, not replaced with synthetic records.
- Supabase critical issue scan and performance warning scan returned no findings. The general warning scan still reports authenticated SECURITY DEFINER functions; many are deliberate role-checked Admin RPCs and should not be globally revoked.

- The public Own Orders RPC returns `public.orders` as its PostgREST-visible composite type while reading from the canonical `own_business.orders` store. This avoids requiring the private business schema to be exposed through PostgREST.

## Product capability and database completeness directive (2026-12-30)

Database work must support the complete operational catalog in `docs/COMPLETE_CAPABILITY_CATALOG.md`, but only after the canonical owner, business rule, data lifecycle, access matrix and migration safety are established. Each sector owns its tables, functions/RPCs, triggers, RLS/grants and audit data. Cross-sector exchange uses explicit versioned contracts only. No migration is considered live until applied state is verified. Preserve existing records and never fabricate financial fields or defaults.

## Production database acceptance alignment (2026-12-30)

Follow docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md for database acceptance. Every capability must have canonical schema ownership, constraints, indexes, relationships, RLS/grants, guarded RPC/API contracts, transaction/idempotency behavior, migration order, parity evidence and recovery planning. Migration source is not proof of live application. Preserve existing data; destructive cleanup and risky production changes remain owner-approval gated. Never fabricate financial values or cross-sector ownership.
