# Own Inventory Implementation Contract

**Canonical owner:** MM BAZAAR → Own Business → Inventory  
**Target status:** IN PROGRESS / NOT VERIFIED / NOT ACCEPTED  
**Write branch:** `main`

## Ownership and data boundaries

- Own Products owns catalogue metadata, image/category/selling-price operations.
- Own Inventory owns current stock projection and stock adjustment.
- Own Purchases owns purchase entry, weighted-average purchase-cost updates and purchase ledger writes.
- Inventory reads the protected `public.own_products` projection under `own_products_admin_all` / `private.can_manage_products()`. It does not query the publicly-readable legacy `products` table for purchase-cost data.
- Existing stock-adjustment RPC updates the legacy `products` compatibility surface; the existing synchronization trigger mirrors stock to `own_products`. Target does not directly patch either table for stock.
- Shared Auth's `AuthenticatedSupabaseRestGateway` remains the only client transport and owns JWT/session handling.

## Verified live backend contract (read-only)

Active mm-bazaar Supabase project `xayxwilczioscmldqxxj`:
- `admin_adjust_own_product_stock(p_product_id text, p_quantity_delta integer, p_reason text)` returns UUID, is SECURITY DEFINER, is executable by authenticated and checks `private.can_manage_products()`.
- Adjustment rejects null/zero delta and blank reason, locks an own product, rejects negative resulting stock, updates stock and inserts `own_inventory_adjustments` with quantity delta, unit-cost snapshot, before/after stock and actor.
- `own_products` RLS uses `private.can_manage_products()`.

The old `admin_get_own_inventory_summary()` RPC also returns historical purchase totals/arrays and sales/COGS/gross-profit. Those fields filter historical records through current product supplier_id and can change attribution after supplier reclassification. Target does not call that RPC. It calculates only current product count, stock units and stock value from the paged protected `own_products` projection.

## Target implementation

- `feature/ownbusiness/inventory/domain/OwnInventoryModels.kt`: current stock/product models, summary and adjustment-only repository contract.
- `feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`: paged protected own_products read, current stock/value projection and authenticated adjustment RPC.
- `feature/ownbusiness/inventory/presentation/OwnInventoryController.kt`: loading/search, serialized stock adjustment, permission-denied/error/success state and explicit authoritative reload requirement after a successful adjustment.
- `feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`: current stock/value summary, product list and stock-adjustment dialog.
- Domain, adapter and controller test source covers non-negative adjustment, zero-delta rejection, protected table path and permission denial.

## Limitations and verification

- Inventory does not own purchase entry; see `docs/OWN_PURCHASE_IMPLEMENTATION_CONTRACT.md`.
- No live inventory RPC was invoked; no stock or database data was changed. The existing adjustment RPC has no idempotency key; the controller prevents concurrent local submissions and performs no automatic retry. Ambiguous network timeouts remain a reconciliation/acceptance gap.
- Historical ledger lists/totals remain hidden because the existing summary RPC filters historical rows by current product owner. After an adjustment the controller marks the displayed snapshot stale and requires a fresh protected product read rather than projecting a possibly stale purchase cost locally.
- The feature view is not routed/exposed. Backend identity helper defects remain unresolved; client-side permission state is not server authorization.
- JUnit/Gradle/Android compile, UI and device tests are NOT RUN because Gradle/wrapper and Android SDK are unavailable. No APK built.
- No schema, RPC, RLS, trigger, Edge Function, Storage or production change was made.
