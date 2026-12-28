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
- The summary returns current own product count/stock units/stock value, plus purchase totals/units, sales/COGS/gross-profit and latest 100 purchase/adjustment rows. Historical purchase and ledger projections are also filtered by current product supplier_id. Target deliberately consumes only current product count/stock units/stock value; it does not parse or display historical purchase totals, purchase/adjustment history or sales/COGS/gross-profit. These require order-time/product-owner snapshot correction and reconciliation before use.

## Target implementation

- `feature/ownbusiness/inventory/domain/OwnInventoryModels.kt`: inventory entities, repository contract and pure stock/cost projection.
- `feature/ownbusiness/inventory/data/SupabaseOwnInventoryRepository.kt`: paged protected own_products read and authenticated calls to the three verified RPCs.
- `feature/ownbusiness/inventory/presentation/OwnInventoryController.kt`: loading/search, serialized purchase/adjustment actions, permission-denied/error/success state and local post-success stock/value projection.
- `feature/ownbusiness/inventory/presentation/OwnInventoryView.kt`: current stock/value summary, stock list and purchase/adjustment dialogs. Historical ledger lists/totals are intentionally not displayed.
- Unit/adapter/controller test source covers weighted-average purchase projection, zero cost, negative-stock prevention, integer overflow, protected table path, RPC arguments and permission denial.

## Explicit limitations

- No live purchase or adjustment RPC was invoked; no inventory data was changed.
- Target does not display purchase/adjustment history or purchase totals because the existing RPC filters historical ledger rows/totals by current product owner; a later supplier reclassification could change historical attribution. The ledger writes still occur through the verified RPCs.
- Target ignores purchase_total, purchase_units, sales_total, sold_units, cost_of_goods_sold, gross_profit and history arrays from the summary RPC until historical owner/cost attribution is safe.
- After a successful write the controller updates only current stock/stock-value projections using the verified backend formula; a full reload refreshes current stock values.
- The feature view is not routed/exposed. Backend identity helper defects remain unresolved; client-side permission state is not a substitute for server enforcement.
- Gradle/JUnit/Android compile and device tests are NOT RUN because the environment has no Gradle executable/wrapper or Android SDK. No APK built.
- No schema, RPC, RLS, trigger, Edge Function, Storage or production change was made.
