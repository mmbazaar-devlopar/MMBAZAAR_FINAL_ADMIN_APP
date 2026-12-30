# Own Dashboard Backend Contract Request

**Requesting owner:** Own Business Team (Chat 1)  
**Receiving owner:** Backend & Security Team (Chat 4)  
**Status:** REQUESTED — backend implementation and approval pending  
**Date:** 2026-12-30  
**Scope:** Own-only dashboard analytics; no cross-sector aggregation.

## Context

The Own dashboard currently consumes the existing Own-attributed order projection and the Own customer-contact projection. The client intentionally does not infer revenue, profit, receivables, cash balance or delivery allocation from stored order totals. Two useful operational rankings remain less reliable than the canonical backend identity model allows.

## Contract A — first order timestamp for an Own customer

Extend the existing `admin_get_own_customer_contacts` read contract with:

- `first_order_at`: earliest `created_at` among the eligible orders represented by that exact stable Own `customer_key`.
- Keep the existing `customer_key`, `customer_name`, `phone`, `address`, `order_count`, and `last_order_at` semantics unchanged.
- Apply the existing Own order-attribution rules before grouping. Mixed, unclassified, Supplier-owned and Reseller-submitted orders must remain excluded.
- Preserve bounded pagination, search behavior, deterministic ordering, caller authorization and existing RLS/RPC security.
- Return a nullable value only when the canonical source genuinely has no timestamp; do not substitute current time.

**Client use:** Calculate new customers in a date window from the first qualifying Own order, not from an unreliable reconstruction using mutable phone/name values. Do not expose customer identity across sectors.

## Contract B — stable Own product identity in order item snapshots

Extend the item objects returned by the existing `admin_get_own_orders` Own-only read projection with:

- `product_id`: the canonical Own product UUID for the item at order attribution time.
- Preserve existing title, quantity, selected size and selected color fields.
- Only emit the item when its product ownership is verifiably Own under the same canonical attribution rule used by the Own order projection. Do not infer ownership from title, source text or a current catalogue lookup.
- If a historical item cannot be linked safely to an Own product, omit its `product_id` or mark it unavailable; never fabricate an identifier.
- Preserve read-only behavior, order pagination, caller authorization, RLS and sector isolation.

**Client use:** Aggregate top-selling products by stable product ID, with title used only as a display label. Historical rows without a stable product ID must be excluded from product-identity rankings and may be counted separately as unattributed item rows.

## Acceptance tests requested from Backend Team

1. An Own-only customer with multiple eligible orders returns stable customer key, correct order count, earliest timestamp and latest timestamp.
2. A customer with an order outside the Own attribution boundary is not included in Own customer aggregates.
3. Search and pagination remain deterministic and do not duplicate/skip customers.
4. Own order item payloads return the correct Own product UUID for verified Own items.
5. Mixed/unclassified baskets and Supplier/Reseller products never leak into the Own item projection.
6. Authenticated callers without the required Own read permission are denied; no direct table grants are added.
7. Existing callers remain compatible or are updated in the same backend PR with an explicit version/contract note.

## Ownership and change boundary

Backend Team owns all SQL migrations, RPC definitions, grants and RLS changes. Own Business Team will not edit backend files. This request does not authorize a new revenue, profit, collection, delivery or accounting formula. Existing stored order values remain non-revenue snapshots.
