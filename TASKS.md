# MM BAZAAR FINAL ADMIN APP — TASKS

## Binding architecture task
Implement Own Business, Supplier Business and Reseller Business as three fully independent systems inside one Android app.

## Required tasks
- [ ] Preserve and complete Own Business under its own code root, database namespace, functions, repositories, permissions and ledgers.
- [ ] Preserve and complete Supplier Business under its own code root, database namespace, functions, repositories, permissions and ledgers.
- [ ] Implement Reseller Business as an independent code/data/function system.
- [ ] Remove business-level cross-imports, cross-repository calls and shared business calculations.
- [ ] Establish separate own_business, supplier_business and reseller_business namespaces in approved Supabase project bxffcrmelmrtircrmipp, after safe schema inspection.
- [ ] Establish separate RLS/grants and model-owned RPCs/functions/triggers.
- [ ] Implement only explicit versioned integration contracts between models and connected apps.
- [ ] Record code/data/function/permission/failure isolation evidence in docs/INDEPENDENCE_AUDIT.md.
- [ ] Preserve existing production data; destructive changes require explicit owner approval.

## Execution order
Resume the active module recorded in PROJECT_STATUS.md and docs/AGENT_HANDOFF.md. Batch related implementation. Do not repeat completed work. Keep status truthful and update relevant docs at meaningful milestones.

## Authority
Latest explicit owner decision → docs/BUSINESS_RULES.md → MASTER_INSTRUCTION.md → PROJECT_GUIDE.md → docs/MASTER_ARCHITECTURE.md → other project records.


## Active Reseller continuation
- [x] Admin Reseller policy, catalogue, profile, eligibility and policy reconciliation source.
- [x] Reseller account-binding and safe catalogue-projection migration source plus Admin profile binding UI.
- [x] Reseller order intake and isolated Admin queue migration source plus Android queue UI.
- [ ] Obtain live-access/security approval and apply the two pending Reseller identity/order migrations in dependency order.
- [ ] Integrate actual Reseller App/Website clients when their dedicated code/contracts are available.
- [ ] Resolve WhatsApp sender identity verification before WhatsApp order intake.
- [ ] Complete approved Reseller fulfilment, customer collection, reseller payable/payout and reporting; keep unresolved refund/deduction/partial settlement cases blocked.

## Active Own Business continuation
- [x] Replace Own Finance expense repository's shared `public.expenses` access with dedicated `own_business.expenses` RPC contract.
- [x] Add Own-only inventory snapshot and strict product ownership guards for purchase/stock-adjustment writes.
- [x] Filter Own customer collection reads through verified product ownership; exclude mixed/unclassified baskets.
- [x] Implement read-only Own Orders queue, search, status filter, detail and CSV over a dedicated product-ID ownership RPC.
- [ ] Apply pending Own Business migrations `20261229150000` through `20261229159300` after the required live-access/security approval.
- [ ] Build independent mixed-basket line fulfilment and allocation only after approved status, delivery, charge and payment rules are established.
- [ ] Complete Own delivery/courier, customer, sales and financial capabilities against confirmed business rules and backend contracts.
- [ ] Integrate order attribution at User App/Website order creation so the dedicated read projection can include actual live Own orders without legacy inference.
- [x] Add an Own-only customer contact directory projection and independent read-only Android screen with search, pagination and CSV export.
- [ ] Apply migration `20261229154000_own_business_customer_contact_projection.sql` after the required live-access/security approval.
- [ ] Implement customer identity/profile writes only with a dedicated Own customer master and approved identity rules; current directory is read-only order-derived data.
- [x] Replace fixed 100-row Own purchase history with a strict Own-only paginated RPC and load-more UI.
- [ ] Apply migration `20261229155000_own_business_purchase_history_pagination.sql` after live-access/security approval.
- [x] Add an append-only, Finance-guarded Own customer collection recording RPC and confirmation-gated Finance UI for actual receipts on complete all-Own orders.
- [ ] Apply migration `20261229156000_own_business_customer_collection_recording.sql` after live-access/security approval.
- [ ] Add request-level idempotency to receipt recording before enabling automatic retry of ambiguous network outcomes.
- [x] Add strict Own-only paginated inventory movement history and load-more UI.
- [ ] Apply migration `20261229157000_own_business_inventory_movement_pagination.sql` after live-access/security approval.
- [x] Replace Own Dashboard full order loading with a lightweight all-Own order count/total summary RPC.
- [ ] Apply migration `20261229158000_own_business_order_dashboard_summary.sql` after live-access/security approval.

## Own Business canonical data isolation
- [x] Establish canonical `own_business.products`, inventory purchases and adjustments with guarded RPCs and idempotent preservation of legacy Own rows.
- [x] Add a neutral storefront projection trigger so current User App/Website can read Own products while Admin writes canonical `own_business.products`.
- [ ] Establish canonical `own_business.orders`, `order_items` and order-time ownership/price snapshots after checkout pricing/delivery/payment rules are approved.
- [ ] Replace transitional Admin projections over `public.orders` with the canonical Own order store only after client/backend integration is ready.
- [x] Add canonical `own_business.products` source and switch Own product CRUD RPCs to it with a neutral storefront projection.
- [x] Add canonical Own purchase/adjustment ledgers and switch purchase, stock, inventory snapshot/history RPCs to them.
- [x] Switch Own order/customer/collection attribution checks to canonical Own product ownership.
- [ ] Apply migrations `20261229159000`–`20261229159200` after live-access/security approval.
- [ ] Establish canonical `own_business.orders` and `order_items` plus order-time snapshots after checkout rules/client integration are approved.
- [x] Create canonical `own_business.orders` / `order_items` schema and idempotently copy only complete all-Own legacy orders.
- [x] Switch Own Admin order queue, dashboard summary, customer directory and collection recording/read functions to canonical Own order tables.
- [ ] Apply migration `20261229159300_own_business_canonical_orders_and_read_models.sql` after live-access/security approval.
- [ ] Implement authenticated/guest Own checkout intake and order-time pricing/ownership snapshots after authoritative checkout rules are approved.
- [ ] Implement approved Own order lifecycle, fulfilment and delivery operations without guessing status or financial transitions.
- [x] Add actual Own delivery expense ledger, guarded record/list RPCs, confirmation-gated Finance entry and CSV.
- [ ] Apply migration `20261229159400_own_business_delivery_expense_ledger.sql` after live-access/security approval.
- [ ] Implement courier booking/tracking integrations only after provider credentials, provider selection and exact workflow are approved.
