# Own Purchases Implementation Contract

**Canonical owner:** MM BAZAAR → Own Business → Purchases  
**Target status:** IN PROGRESS / NOT VERIFIED / NOT ACCEPTED  
**Write branch:** `main`

## Backend contract evidence

Read-only inspection of active mm-bazaar Supabase project `xayxwilczioscmldqxxj` confirmed:
- RPC: `public.admin_record_own_product_purchase(p_product_id text, p_quantity integer, p_unit_cost numeric, p_vendor_name text, p_invoice_ref text, p_note text)`
- Result: UUID.
- SECURITY DEFINER, EXECUTE granted to authenticated, explicit `private.can_manage_products()` guard.
- Requires quantity > 0 and unit_cost >= 0. Zero unit cost is accepted by the backend.
- Locks the matching Own product row, increments stock, calculates weighted-average purchase_price rounded to two decimal places, and inserts `own_inventory_purchases`.
- Ledger column precision: `unit_cost numeric(12,2)`, `total_cost numeric(14,2)`.
- Existing source repository requires vendor name even though the backend accepts blank; Target preserves the source validation. Invoice and note are optional.

No RPC invocation, purchase insert, stock mutation or backend deployment was performed.

## Target implementation

- `feature/ownbusiness/purchases/domain/OwnPurchaseContracts.kt`: request model, pure validation/normalization and repository contract.
- `feature/ownbusiness/purchases/data/SupabaseOwnPurchaseRepository.kt`: only the verified purchase RPC through the shared authenticated gateway.
- `feature/ownbusiness/purchases/presentation/OwnPurchaseController.kt`: own product selection/search, validation, save state, permission denial and success/error handling.
- `feature/ownbusiness/purchases/presentation/OwnPurchaseView.kt`: product list and purchase-entry dialog.
- `AdminApplication` composes the Purchases adapter using the existing shared Auth client; it does not create a second Supabase client.
- Domain, adapter and controller test source covers rounding, bounds, required vendor, zero cost, exact RPC request and permission denial.

The purchase feature calls the shared Own Product repository only for the public product catalogue projection. It owns the purchase operation and does not write stock/cost directly. The backend purchase RPC is the only stock/cost writer for this workflow.

## Financial/data limitations

- Purchase ledger history and purchase totals are not displayed because the existing summary RPC filters historical records through the product's current supplier_id. Historical ownership changes can therefore alter attribution.
- Inventory owns current stock presentation and stock adjustments; Purchases owns purchase entry. Neither feature exposes direct table writes.
- The existing purchase RPC has no idempotency key. The controller prevents concurrent duplicate taps, but a timeout after server commit can leave the result ambiguous; Target performs no automatic retry. Safe acceptance requires a reviewed idempotency/reconciliation contract.
- The feature view is not routed while server-side identity/authorization defects remain unresolved.

## Ambiguous RPC outcome handling — 2026-12-29

The Target adapter now distinguishes a confirmed HTTP rejection from an ambiguous execution result:
- Network I/O failure/timeout, HTTP 5xx, or an unusable success response is surfaced as `OwnPurchaseOutcomeUnknownException`.
- The Purchases controller enters a fail-closed `purchaseOutcomeUnknown` state and rejects further purchase submissions for the lifetime of that controller.
- The view explains that the purchase/stock ledger must be checked before another submission and disables the purchase action.
- HTTP 4xx remains a surfaced request failure. Cancellation is rethrown to preserve coroutine lifecycle semantics, while the controller marks the purchase outcome unknown because cancellation may occur after server commit.

This is a client-side duplicate-risk mitigation only. It is **not durable across process restart**, and it does not replace server idempotency. The deployed RPC accepts no idempotency key, so timeout-after-commit cannot yet be authoritatively reconciled by the app. Do not claim the purchase workflow is safe for unattended retry or accepted. A server-side idempotency/reconciliation contract and controlled backend migration are still required.

## Verification

All Target files are reread after sequential writes to Target `main`. JUnit, Android compile, UI/device and authenticated RPC tests are NOT RUN because Gradle/wrapper and Android SDK are unavailable. No live RPC, database, RLS, trigger, storage or production mutation. No APK built.
