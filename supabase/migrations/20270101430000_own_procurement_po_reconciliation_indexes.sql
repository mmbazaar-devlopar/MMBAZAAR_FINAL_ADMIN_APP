-- Support the PO-item receipt reconciliation access path.
-- Existing indexes already cover:
--   purchase_order_items(purchase_order_id, product_id) via its unique constraint;
--   goods_receipts(purchase_order_id, received_at DESC);
--   goods_receipt_items(goods_receipt_id, purchase_order_item_id) via its unique constraint;
--   inventory_purchases(source_receipt_item_id) via its partial unique provenance index.
-- The per-item PO reconciliation filters receipt lines by purchase_order_item_id,
-- which is not the leading column of the existing receipt-line unique index.
-- Keep the index scoped to Own Business and include the fields read by the aggregate.
create index if not exists own_goods_receipt_items_po_item_reconciliation_idx
  on own_business.goods_receipt_items (purchase_order_item_id, goods_receipt_id)
  include (received_quantity, accepted_quantity, rejected_quantity);

comment on index own_business.own_goods_receipt_items_po_item_reconciliation_idx is
'Supports Own PO-item physical receipt, accepted/rejected quantity reconciliation by explicit purchase_order_item_id and goods_receipt_id.';
