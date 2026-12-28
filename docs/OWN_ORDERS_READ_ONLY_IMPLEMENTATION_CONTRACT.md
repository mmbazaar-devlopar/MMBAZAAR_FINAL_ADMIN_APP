# Own Orders — Read-only List Implementation Contract

**Canonical owner:** MM BAZAAR → Own Business → Orders  
**Target status:** IN PROGRESS / NOT VERIFIED / NOT ACCEPTED  
**Write branch:** main

## Verified source behavior

Read-only source Admin inspection at main commit `61238507665b0f7abcc3828fe9992548359a946a`:
- `OrdersRepository.fetchOrders()` reads `rpc/admin_get_orders?select=*` in pages of 500.
- `OrderMapper` maps customer identity/contact/address, order amounts, payment method, item snapshots, status, stock/supplier billing flags, status history, courier info, admin note and refund fields.
- `OrderFilterPolicy` filters by customer name, phone, address, order ID and status.
- The old screen also exposes mutations, refund, physical delete, courier and supplier fulfillment actions. Those are not included in this read-only slice.

## Live backend contract (read-only metadata inspection)

The active `public.admin_get_orders()` function returns a table with:
`id, user_id, customer_name, phone, address, notes, delivery_zone, delivery_charge, subtotal, discount, tax, payable_amount, total_amount, payment_method, trx_id, items, status, stock_deducted, supplier_billed, coupon_code, status_history, courier_info, admin_note, refund_status, refund_reason, created_at`.

It is STABLE SECURITY DEFINER and explicitly checks `private.can_manage_orders()`. The Target adapter calls it only through the shared authenticated gateway and uses GET plus PostgREST Range pagination. No direct table access or mutation is added.

Important verified limitations:
- The RPC does not return `source` or `order_source`; App/Web attribution must not be inferred or defaulted.
- `total_amount` is displayed only as customer-facing order total. It is not treated as cash received, revenue, sales recognition or proof of payment.
- `payment_method` is not a payment status or customer collection record.
- Delivered status is not proof of customer payment.
- Supplier item fulfillment remains Supplier Business-owned and is not implemented by this Own Orders slice.
- No status update, refund, delete, note write, courier dispatch or supplier fulfillment action is exposed.
- The component is not routed through the application shell while server-side identity/authorization remediation and runtime role verification remain pending.

## Target implementation

- `feature/ownbusiness/orders/domain/OwnOrderContracts.kt`: read-only order projection, repository contract and query/status filter.
- `feature/ownbusiness/orders/data/SupabaseOwnOrderRepository.kt`: authenticated read-only RPC adapter with 500-row pagination.
- `feature/ownbusiness/orders/presentation/OwnOrdersController.kt`: loading, search, status filter, error and permission-denied state.
- `feature/ownbusiness/orders/presentation/OwnOrdersView.kt`: read-only order cards and refresh/search UI.
- Adapter/controller tests cover RPC path/method, customer total/item quantity mapping, 403 denial and independent query/status filtering.
- App composition exposes one repository over the existing shared Auth gateway. The feature does not own credentials or create another Supabase client.

No route/navigation exposure is added. This is a bounded read-only slice, not full OWN-005 migration or acceptance.

## Verification

A standalone kotlinc smoke harness for equivalent Own Orders domain/controller logic passed five assertions covering load, search, status filtering and 403 denial. This is not the repository JUnit suite or a full-source Android compile. Repository adapter/controller JUnit, Android compile, UI/device and authenticated live RPC tests are NOT RUN because no Gradle executable/wrapper or Android SDK is available. No live RPC invocation, database mutation, migration, production change or APK build.

## Read-only detail interaction — 2026-12-29

The Own Orders list cards now open a read-only detail dialog using the already verified list projection: order ID, customer name/contact/address, status, customer-facing order total, item quantity count, payment method and creation time. The dialog deliberately does not expose mutation controls, supplier fulfillment, channel attribution, refund actions or payment confirmation. It explicitly warns that payment method and order total do not prove collection. No additional backend field or RPC was assumed. Status-history rendering and item-level detail remain pending because their exact JSON shape has not yet been verified against source mapper/runtime evidence.

The detail component remains unrouted. UI/device and repository JUnit tests are NOT RUN; Android build is unavailable in the current environment. No backend/database change.


## Read-only detail projection — 2026-12-29

The Target Orders adapter now maps the verified source item JSON keys `title`, `qty`, `selectedSize` and `selectedColor`, and status-history keys `status` and `at`. The source `OrderMapper` maps status history to `(status, at, by)` and item snapshots to title/qty/options plus sensitive/internal purchase-price and supplier identifiers; the Target intentionally excludes actor identity, purchase cost and supplier identifiers from the Own Orders detail projection. The detail dialog renders product names/quantities/options and chronological status entries only. It still does not claim payment collection, revenue, source channel or supplier fulfillment. Repository regression test source covers the new projections; JUnit/Android execution remains NOT RUN until toolchain is available.