# Own Inventory Implementation Contract

**Owner:** MM BAZAAR → Own Business → Inventory  
**Target status:** IN PROGRESS / NOT VERIFIED / NOT ACCEPTED  
**Target branch:** `main`

## Canonical ownership

- Own Products owns catalogue metadata, category, selling price, image and active state.
- Own Inventory owns stock reads, stock adjustments, purchase entries, current stock projection and inventory history presentation.
- Inventory reads the protected `public.own_products` projection for product id/title/stock/purchase_price. Its RLS policy `own_products_admin_all` uses `private.can_manage_products()`.
- Existing backend inventory RPCs mutate the legacy `public.products` compatibility surface and its synchronization trigger mirrors those fields to `own_products`. Target does not add a second stock writer or direct table update.
- Shared Auth's `AuthenticatedSupabaseRestGateway` remains the only client transport and owns JWT/session handling.

## Verified live RPC contracts (read-only inspection)

Project inspected: active mm-bazaar Supabase project `xayxwilczioscmldqxxj`.

| RPC | Exact arguments | Result | Server guard |
|---|---|---|---|
| `admin_get_own_inventory_summary()` | none | jsonb | `private.can_manage_products()` |
| `admin_record_own_product_purchase(text, integer, numeric, text, text, text)` | `p_product_id, p_quantity, p_unit_cost, p_vendor_name, p_invoice_ref, p_note` | uuid | `private.can_manage_products()` |
| `admin_adjust_own_product_stock(text, integer, text)` | `p_product_id, p_quantity_delta, p_reason` | uuid | `private.can_manage_products()` |

Observed backend behavior:
- Purchase quantity must be positive; unit cost must be non-negative (zero is accepted by the live RPC). The existing source repository requires a vendor name, so Target preserves that validation while allowing invoice/note to remain optional. The purchase ledger stores unit_cost as numeric(12,2) and total_cost as numeric(14,2); Target rounds unit cost to two decimals using HALF_UP and rejects values beyond the verified column bounds before calling the RPC.
- Purchase locks the own product, increases stock, calculates weighted-average purchase_price rounded to two decimals, and inserts `own_inventory_purchases`.
- Adjustment requires a non-zero delta and non-empty reason, locks the own product, rejects negative resulting stock, updates stock, and inserts before/after plus unit-cost snapshot into `own_inventory_adjustments`.
- The summary returns current own product count/stock units/stock value, purchase totals/units and latest 100 purchase/adjustment rows.
- The summary also returns legacy sales/COGS/gross-profit fields that classify historic order lines using current product supplier_id and may fall back to current product purchase_price. Target deliberately does not parse or display those financial fields. They require order-time owner/cost snapshot correction and reconciliation before use.

## Target implementation

- `feature/ownbusiness/inventory/domain/OwnInventoryModels.kt`: inventory entities, repository contract and pure stock/cost projection.
- `feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`: paged protected own_products read and authenticated calls to the three verified RPCs.
- `feature/ownbusiness/inventory/presentation/OwnInventoryController.kt`: loading/search, serialized purchase/adjustment actions, permission-denied/error/success state and local post-success stock/value projection.
- `feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`: inventory summary, stock list, purchase/adjustment dialogs and recent ledger display.
- Unit/adapter/controller test source covers weighted-average purchase projection, zero cost, negative-stock prevention, integer overflow, protected table path, RPC arguments and permission denial.

## Explicit limitations

- No live purchase or adjustment RPC was invoked; no inventory data was changed.
- Summary history is limited by the existing RPC to the latest 100 records.
- Target ignores summary sales_total, sold_units, cost_of_goods_sold and gross_profit because their historical owner/cost attribution is not safe.
- Purchase and adjustment history is refreshed on explicit reload after a write; the controller marks history stale and updates current stock/summary locally using the verified backend formula.
- The feature view is not routed/exposed. Backend identity helper defects remain unresolved; client-side permission state is not a substitute for server enforcement.
- Gradle/JUnit/Android compile and device tests are NOT RUN because the environment has no Gradle executable/wrapper or Android SDK. No APK built.
- No schema, RPC, RLS, trigger, Edge Function, Storage or production change was made.
