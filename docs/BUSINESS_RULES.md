# BUSINESS RULES — AUTHORITATIVE REGISTER

## 0. Business logic authority and legacy-source restriction

The NEW APP business rules in this document are authoritative. The previous Admin App is known to contain incorrect business logic and must never be treated as the authority for business calculations or policy. It may be consulted only to discover existing features, UI/workflow references, API integrations, technical adapters, provider contracts and historical implementation details.

- Do not copy legacy formulas, accounting treatment, pricing, commission, profit, COD, stock, payment, settlement, refund, delivery or status-transition logic unless each behavior is independently confirmed by an explicit NEW APP rule and the current backend contract.
- When legacy behavior conflicts with or is not confirmed by this register or a newer explicit owner decision, reject it and implement the NEW APP rule instead.
- Do not infer missing NEW APP rules from legacy code. Mark undefined behavior OPEN/BLOCKED until the owner confirms it.
- Reusing a legacy API or technical workflow does not authorize reusing its business calculations or financial ownership rules.
- For every migrated business-impacting capability, document whether legacy logic was rejected, adapted or independently confirmed.

**Authority:** Explicit business-owner decisions. Confirmed rules are binding. Items marked OPEN must not be guessed, inferred or implemented as settled policy. Technical architecture and migration strategy cannot alter these rules.

## 1. Sector model

The single Admin App contains three separately governed sectors:
1. **MM BAZAAR** — Own Business.
2. **MM BAZAAR (Supplier)** — Supplier Business.
3. **MM BAZAAR (Reseller)** — Reseller Business.

Never merge their workflows, financial ownership, ledgers or permissions merely because they share the app or customer/order identifiers.

## 1.1 Strict sector independence — explicit owner decision (2026-12-29)

“Separate” means the complete business workspace and every business-owned capability are separate for each sector, not merely separate ledgers or a sector filter on shared screens.

- Own Business, Supplier Business and Reseller Business each have their own dashboard, products/catalogue, orders, customers/contacts, operational workflows, reports, finance, collections/payables/settlements, expenses/costs, refunds/adjustments and sector-specific settings wherever that capability applies.
- Each sector owns its own records, repository/data access, domain rules, calculations, screen state, navigation destinations and action permissions. A sector screen must never display another sector's records as if they belonged to it.
- A common Android shell, sign-in/session, design-system components, neutral utilities and infrastructure may be shared. These are technical foundations only; they must not merge business screens, data, workflows, permissions, calculations or ledgers.
- A shared backend table or identifier may be used only where the verified contract explicitly supports sector ownership and enforced isolation. A global/unclassified dataset must not be presented as sector-owned.
- Cross-sector/global overview is not a substitute for the three separate dashboards. It may exist only as a separately labelled, explicitly authorized overview and must preserve sector attribution and metric meaning.
- If a capability is not applicable to a sector, mark it not applicable; do not silently route it to another sector's implementation.
- Enforce isolation in backend authorization/RLS and owning domain boundaries, not only by hiding navigation or filtering UI.
- Existing shared screens or repositories must be split or wrapped behind sector-owned contracts before being treated as compliant. Do not reuse another sector's business repository, ViewModel, domain model or ledger.

This owner decision is binding and supersedes any weaker interpretation of separate sector workspaces elsewhere in architecture or handoff documents.

## 2. MM BAZAAR — Own Business

MM BAZAAR is the direct owner and operator of Own Business. Its products are MM BAZAAR's own products, not supplier-owned or reseller-owned products. MM BAZAAR bears responsibility for the complete own-product business lifecycle: catalogue and inventory, purchases/costs, customer orders, order administration, sales, packing/fulfilment, delivery/courier coordination, customer payment collection, delivery costs, refunds/adjustments, revenue and profit. An order for MM BAZAAR-owned products and its delivery remain within MM BAZAAR's Own Business responsibility and records.

### 2.1 Own-product order and delivery ownership — explicit owner decision (2026-12-29)

- MM BAZAAR itself owns the products registered in the Own Business catalogue.
- Every customer order attributable to those MM BAZAAR-owned products belongs to Own Business. MM BAZAAR is responsible for administering that order from receipt through fulfilment and delivery, including the applicable customer-facing and operational records.
- Delivery/courier handling and costs for Own Business orders belong to the MM BAZAAR Own Business workflow; they must not be treated as Supplier delivery expense or Reseller fulfilment by default.
- Supplier-owned products/orders and Reseller-submitted orders remain in their respective separate sectors. Do not classify an order as Own merely because it appears in a global Admin order list.
- The backend must provide a reliable product/order-item ownership relationship so the app can identify orders containing MM BAZAAR-owned products and keep mixed/unclassified rows safe. Do not guess from `source`, `order_source`, product title or current supplier catalogue.
- This ownership decision confirms who is responsible; it does not invent delivery provider, delivery charge amount/payer allocation for mixed baskets, payment verification, revenue recognition, refund formula or status-transition rules where those operational contracts remain undefined.

## 3. MM BAZAAR (Supplier) — confirmed end-to-end workflow

1. **Supplier catalogue import:** Each supplier's product catalogue and available product details are obtained from that supplier's API and brought into the MM BAZAAR Admin App's separate Supplier Business catalogue. Supplier identity and source-product identifiers must be retained so catalogue records are traceable to the correct supplier. Do not invent missing API fields or expose supplier API secrets in the Android app.
2. **Customer order acquisition:** Customers place orders through the MM BAZAAR User App or MM BAZAAR Website. Those customer orders must flow into the Supplier model/workspace in the MM BAZAAR Admin App when they concern supplier-owned catalogue products. The order must retain its supplier and product attribution.
3. **Admin-to-supplier order handoff:** MM BAZAAR manages the supplier order in its Admin App Supplier model and forwards the order to the relevant supplier using WhatsApp or the supplier's own app, according to that supplier's supported channel. The supplier-facing handoff must include the required customer, delivery and ordered-product details. A WhatsApp handoff or supplier-app handoff is an operational supplier order, not an Own Business order.
4. **Supplier fulfilment and customer collection:** The supplier delivers the product directly to the customer and collects the customer's payment. MM BAZAAR does not treat that supplier-collected customer payment/COD as money received by MM BAZAAR.
5. **Supplier retains its product amount and remits MM BAZAAR's share:** The supplier retains its agreed product amount/entitlement. The supplier then pays MM BAZAAR's agreed profit/commission share through bKash, Nagad or cash. Each actual remittance must be recorded and reconciled against the relevant supplier receivable.
6. **Delivery charge:** The MM BAZAAR Supplier model bears the delivery charge. Track it separately as a Supplier Business cost/expense. The amount, carrier, customer display and any deduction from supplier remittance remain unspecified unless confirmed by the actual transaction.


### 3.1 Supplier customer pricing and delivery-charge responsibility — explicit owner decision (2026-12-29)

- MM BAZAAR sets a configurable percentage in the Supplier Business model and applies it to the supplier's product purchase price/cost to calculate the customer-facing product price shown in both the MM BAZAAR User App and MM BAZAAR Website.
- Calculation basis: supplier product purchase price × (1 + configured MM BAZAAR percentage / 100). Preserve the supplier's source purchase price/cost, configured percentage and resulting customer-facing price as distinct values. Store order-time snapshots so later supplier cost or percentage changes do not rewrite existing orders.
- The configured percentage is the MM BAZAAR Supplier model's pricing uplift/share. Do not confuse it with the supplier's retained product amount or treat the supplier's customer COD as MM BAZAAR cash.
- A delivery charge must be configured/attached to each applicable supplier product from the MM BAZAAR Supplier model. The configured product delivery charge is part of the customer-facing pricing information supplied to both the User App and Website. Keep it as a distinct delivery-charge field/line, separate from supplier product purchase cost and the percentage-based product price uplift.
- MM BAZAAR Supplier model bears and tracks this delivery charge as a separate Supplier Business delivery cost/expense against the relevant product/order. Do not merge it into supplier product purchase cost or supplier-collected COD.
- Preserve the delivery-charge value as an order-time snapshot so later product delivery-charge edits do not rewrite existing orders. The actual delivery-charge amount is configured per product in the Supplier model; do not invent a default amount or universal rate.
- The owner has confirmed that the delivery charge is attached to the supplier product and presented through the customer channels. Whether the UI displays it as a separate checkout line or includes it in a displayed total is a presentation detail; preserve the distinct amount in the data and do not silently drop it.
- The configured percentage must be applied consistently by the trusted backend/catalogue pricing path used by both customer channels. Do not calculate authoritative customer prices independently in the Android client or expose supplier API credentials.

### 3.2 Accounting ownership and separation

- Supplier catalogue products remain supplier-owned; MM BAZAAR operates the marketplace/order handoff and tracks its contractual profit share.
- MM BAZAAR does not directly collect the supplier's customer COD and does not treat the supplier's retained product amount as MM BAZAAR Cash Received or Revenue.
- Supplier-collected customer COD is never MM BAZAAR Cash Received or MM BAZAAR Revenue.
- The supplier's retained product amount, MM BAZAAR Earned Profit, actual received profit/remittance, Supplier Receivable and any separately confirmed delivery expense must be tracked as distinct values/records.
- Keep supplier attribution, supplier-specific API catalogue data, customer order data, supplier handoff state and supplier finance separate from Own Business and Reseller Business.
- Use the authoritative configured Supplier Business pricing percentage and the approved supplier purchase-price basis described in section 3.1. Verify the source cost and backend price contract before applying it.
- WhatsApp/app handoff must not be represented as successful supplier acceptance or delivery unless that event is actually confirmed and recorded.

### 3.3 Supplier profit recognition and remittance policy — approved

1. When a supplier order is **Delivered** and the agreed/configured MM BAZAAR commission is confirmed as due under the applicable supplier arrangement, that commission is recognized as **Earned Profit**.
2. Until the supplier actually remits that commission to MM BAZAAR, the unpaid amount remains **Supplier Receivable**.
3. When remittance is actually received and recorded, recognize **Cash Received** and reduce the corresponding Supplier Receivable by the reconciled amount. Do not recognize the same commission as new profit a second time.
4. Supplier-collected customer COD remains the supplier's collection and is never MM BAZAAR Cash Received or MM BAZAAR Revenue.
5. Keep Earned Profit, Supplier Receivable, Actual Cash Received/Remittance and separately confirmed delivery expense as distinct measures/records.
6. A partial remittance reduces only the matching outstanding receivable by the reconciled amount. Unmatched, excess, disputed or adjusted amounts require traceable reconciliation/adjustment; do not silently force balances to zero.
7. Refunds, returns, cancellation after delivery, commission reversals, settlement adjustments and disputes must follow verified source contracts and explicit business rules. If not defined, mark the affected case OPEN/BLOCKED rather than inventing a formula.
8. The configured commission rate and calculation basis must still be verified against the current supplier agreement, source implementation and backend. This recognition policy does not authorize guessing or changing the commission formula.

This policy defines accounting recognition and separation only. It does not imply that every delivered order automatically earns a commission when the contract/configuration does not confirm the amount as due.

## 4. MM BAZAAR (Reseller) — confirmed business model

### 4.1 Order acquisition
- A reseller independently collects orders from their own customers.
- Reseller submits those customer orders to MM BAZAAR.
- Reseller is not using the public User App/Website as the primary order collection path in the confirmed model.

### 4.2 Customer payment
- MM BAZAAR collects the customer's payment.
- Do not record customer payment as collected by the reseller.
- Payment collection channel, COD/prepaid options and exact operational process must be checked against current business practice before implementation.

### 4.3 Pricing
- MM BAZAAR provides a fixed base/supply price for the product.
- Reseller adds their own margin.
- Customer-facing price = MM BAZAAR base price + reseller-added margin, subject to separately defined delivery/discount/adjustment rules.
- Reseller cannot modify MM BAZAAR's base price.
- Store base price and reseller margin snapshots on each accepted order so later catalogue price changes do not rewrite historical order economics.

### 4.4 Illustrative example
Base price: BDT 500.  
Reseller-added margin: BDT 100.  
Customer price before separately defined delivery/discount adjustments: BDT 600.  
Illustrative attribution: BDT 500 to MM BAZAAR and BDT 100 reseller margin.

This example is not a final settlement formula. Do not assume when reseller margin becomes payable or what deductions apply until settlement policy is confirmed.

### 4.5 Data and access
- A reseller can access only their own profile, customers and orders, subject to approved product visibility.
- A reseller cannot access another reseller's private data.
- MM BAZAAR admin controls reseller approval, activation and base product price.
- Financial records must distinguish customer collection, MM BAZAAR base-price entitlement and reseller margin/payable.

## 5. Reseller operational flow

Confirmed:
Reseller sources customer order → submits to MM BAZAAR → MM BAZAAR administers the order → MM BAZAAR collects customer payment.

To be verified before detailed fulfillment implementation:
- Who physically packs the product?
- Who books and manages the courier?
- Who handles delivery failure and return pickup?

The prior architecture proposal assumed MM BAZAAR would manage packaging, courier and delivery, but the business owner has not explicitly confirmed those operational details. Treat them as OPEN, not binding facts.

## 6. Open business decisions — do not implement assumptions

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

Supplier-side unresolved cases remain OPEN where source agreement/business rules do not define refund, return, cancellation-after-delivery, commission reversal, settlement adjustment or dispute behavior. Delivery charge is configured per applicable supplier product in the MM BAZAAR Supplier model, passed to the User App and Website as a distinct customer-facing charge, and borne/tracked by the Supplier model. The configured amount is product-specific; no default amount or supplier-remittance deduction rule is implied. Do not infer a formula.

## 7. Financial invariants

- Never mix sector ledgers.
- Never count supplier COD as MM BAZAAR cash or revenue.
- Supplier Earned Profit, Supplier Receivable, actual remittance/Cash Received and the Supplier-model-borne delivery expense are distinct.
- A remittance reduces the reconciled receivable; it does not create the same profit again.
- Never treat reseller margin as MM BAZAAR revenue.
- Record MM BAZAAR customer collection and reseller payable distinctly.
- Preserve order-time price/margin snapshots.
- Do not post the same payment or settlement twice.
- Use auditable reversals/adjustments, not destructive edits of posted financial history.
- No formula or accounting policy change without source evidence and business-owner approval.
