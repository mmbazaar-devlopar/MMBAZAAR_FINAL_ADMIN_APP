# BUSINESS RULES — AUTHORITATIVE REGISTER

Status: Confirmed rules are binding. Items marked OPEN must not be guessed or implemented as settled policy.

## 1. Own Business

MM BAZAAR owns the products and manages inventory, stock movements, purchase/cost records, sales, customer collection, delivery costs, revenue and profit. Own-product orders, costs, collections, refunds/adjustments and profit remain under Own Business ownership.

## 2. Supplier Business

Confirmed flow:
1. Supplier products are imported into Admin App through supplier APIs.
2. Customers order through MM BAZAAR User App or Website.
3. MM BAZAAR forwards the order to the supplier via WhatsApp or supplier app.
4. MM BAZAAR pays supplier delivery charge upfront.
5. Supplier delivers and collects customer payment.
6. Supplier retains the agreed product price and remits MM BAZAAR's configured profit/commission by bKash, Nagad or cash.

Accounting rules:
- MM BAZAAR does not directly collect customer payment or pay the supplier product price for this supplier flow.
- Supplier delivery charge paid upfront is a separate expense. Do not assume it is charged to the customer or deducted from supplier profit.
- Track expected profit, actual received profit, supplier receivable/pending profit, settlement history, adjustments and delivery charge separately.
- Supplier COD is not MM BAZAAR cash.
- Keep own and supplier flows separately identifiable.
- Use the authoritative configured profit percentage and verify the actual calculation basis against the current integration before changing formulas.

## 3. Reseller Business — confirmed by business owner

### 3.1 Order acquisition
- A reseller independently collects orders from their own customers.
- Reseller submits those customer orders to MM BAZAAR.
- Reseller is not using the public User App/Website as the primary order collection path in the confirmed model.

### 3.2 Customer payment
- MM BAZAAR collects the customer's payment.
- Do not record customer payment as collected by the reseller.
- Payment collection channel, COD/prepaid options and exact operational process must be checked against the current business practice before implementation.

### 3.3 Pricing
- MM BAZAAR provides a fixed base/supply price for the product.
- Reseller adds their own margin.
- Customer-facing price = MM BAZAAR base price + reseller-added margin, subject to separately defined delivery/discount/adjustment rules.
- Reseller cannot modify MM BAZAAR's base price.
- Store base price and reseller margin snapshots on each accepted order so later catalog price changes do not rewrite historical order economics.

### 3.4 Illustrative example
Base price: BDT 500.
Reseller-added margin: BDT 100.
Customer price before separately defined delivery/discount adjustments: BDT 600.
Illustrative attribution: BDT 500 to MM BAZAAR and BDT 100 reseller margin.

This example is not a final settlement formula. Do not assume when the reseller margin becomes payable or what deductions apply until the settlement policy is confirmed.

### 3.5 Data and access
- A reseller can access only their own profile, customers and orders, subject to approved product visibility.
- A reseller cannot access another reseller's private data.
- MM BAZAAR admin controls reseller approval, activation and base product price.
- Financial records must distinguish customer collection, MM BAZAAR base-price entitlement and reseller margin/payable.

## 4. Reseller operational flow

Confirmed:
Reseller sources customer order -> submits to MM BAZAAR -> MM BAZAAR administers the order -> MM BAZAAR collects customer payment.

To be verified before detailed fulfillment implementation:
- Who physically packs the product?
- Who books and manages the courier?
- Who handles delivery failure and return pickup?
The prior architecture proposal assumed MM BAZAAR would manage packaging, courier and delivery, but the business owner has not yet explicitly confirmed those operational details. Treat them as open, not as binding facts.

## 5. Open business decisions

Do not invent answers for:
1. Reseller margin: can reseller choose any margin, or is there a minimum/maximum or admin cap?
2. When reseller margin is payable: order accepted, shipped, delivered, customer payment collected, or after return window?
3. Who bears delivery charge and how is it shown to the customer?
4. How are discounts, coupons and partial refunds allocated between base price and reseller margin?
5. How are failed delivery, cancellation, return and exchange reflected in reseller payable?
6. Is reseller payout manual or automated, and which channels are supported?
7. Can a reseller edit an order after submission, and until which status?
8. Is there a reseller-facing app/portal now, or is this Admin App only? If a portal is planned, define its separate access contract.
9. What customer data is required and what privacy/consent process applies when a reseller submits an order?
10. What exact packing, courier booking and delivery responsibilities apply?

## 6. Financial invariants

- Never mix sector ledgers.
- Never count supplier COD as MM BAZAAR cash.
- Never treat reseller margin as MM BAZAAR revenue.
- Record MM BAZAAR customer collection and reseller payable distinctly.
- Preserve order-time price/margin snapshots.
- Do not post the same payment or settlement twice.
- Use auditable reversals/adjustments, not destructive edits of posted financial history.
- No formula change without source evidence and business-owner approval.
