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

### 4.1 Product eligibility and catalogue source
- The MM BAZAAR Reseller model in the Admin App determines which products are available to resellers and publishes that approved catalogue to the MM BAZAAR Reseller App and Reseller Website.
- Eligible products may be MM BAZAAR Own Business products or supplier-owned products. Preserve the canonical product owner/source (Own or the exact supplier) throughout catalogue, order and financial records. Do not copy supplier-owned products into Own Business or change their ownership.
- For supplier-owned products, the MM BAZAAR Supplier model provides the authoritative base/supply price to the Reseller model. For MM BAZAAR-owned products, the Own Business model provides the applicable base price. The Reseller model must not invent or overwrite either source price.
- Product eligibility, reseller visibility and publication state are controlled by the MM BAZAAR Reseller model. Resellers see only products approved for their own access.

### 4.2 Reseller percentage and customer pricing
- Each reseller applies a percentage markup above the base/supply price provided by the relevant MM BAZAAR model. The reseller-facing App/Website displays the resulting customer price.
- Formula: customer product price = authoritative base/supply price × (1 + reseller percentage / 100).
- Preserve base/supply price, reseller percentage and calculated customer product price as distinct values. Snapshot all three on each submitted/accepted order so later base-price or reseller-percentage changes do not rewrite historical orders.
- Reseller percentage is reseller margin, not a change to MM BAZAAR's base price. The reseller cannot edit the source base/supply price.
- The Admin Reseller model must include an Admin-only Reseller Pricing & Policy settings area. Admins configure the allowed minimum and maximum reseller percentage, and the applicable percentage value/scope (global, per reseller, per product or reseller-product) rather than relying on a hard-coded limit. The configured policy must be validated and enforced by the trusted backend for both reseller App and Website pricing.
- The Admin Reseller model must include editable delivery-charge settings so Admin can determine the exact delivery amount. Support the applicable configuration scope (at minimum the ability to set/override the charge for a reseller order/product); preserve the selected amount as an order-time snapshot and record that the reseller bears it. Do not hard-code a default amount.
- The Admin Reseller model must include payout eligibility settings so Admin can determine when a reseller payable becomes eligible for payout (for example, a selected confirmed order/delivery/payment event and/or configured waiting period). The chosen rule must be explicit, saved and enforced before payout; no automatic payout eligibility should be inferred from an unconfigured default.
- These are configurable business policies, not permanently unresolved owner questions. Their actual values and selected policy are to be set by Admin inside the Reseller model. Until configured, the affected pricing, delivery charge or payout action must remain safely unavailable rather than silently using a guessed value.

### 4.3 Order submission and intake
- A reseller receives customer orders through their MM BAZAAR Reseller App or Reseller Website and submits each order to MM BAZAAR.
- MM BAZAAR may also receive reseller orders through its official WhatsApp order channel. Such an order must be identified and recorded as a Reseller Business order with the correct reseller attribution; WhatsApp intake must not silently become an Own or Supplier order.
- Every reseller-submitted order is deposited into the separate MM BAZAAR Reseller model queue in the Final Admin App.
- Preserve reseller identity, customer/contact and delivery details, source channel (Reseller App, Reseller Website or MM BAZAAR WhatsApp), product owner/source, product identifiers, quantities and order-time price snapshots.
- Validate that the reseller is authorized and that each product is currently eligible for that reseller before accepting the order. Enforce this on the trusted backend, not only in the client.
- Do not treat an order submission or WhatsApp message as accepted, paid, dispatched or delivered unless the corresponding event is actually confirmed and recorded.

### 4.4 Fulfilment and customer collection
- The MM BAZAAR Reseller model is responsible for arranging and carrying out product delivery to the customer and for collecting the customer's payment.
- The reseller does not collect the customer's payment in this confirmed model. Customer payment collected by MM BAZAAR must be recorded in the Reseller Business collection ledger, not the reseller's personal collection.
- Delivery charge is borne by the reseller at order time. It must be represented as a distinct order-time delivery amount and reseller-borne cost/charge, separate from product base price and reseller percentage/margin. Do not silently add it to MM BAZAAR base entitlement or reseller margin.
- Record delivery charge responsibility and its order-time snapshot with the order. Do not assume an unconfirmed delivery carrier, delivery rate, deduction method or accounting treatment beyond the reseller-borne responsibility confirmed here.

### 4.5 MM BAZAAR entitlement and reseller payout
- After customer payment is collected, MM BAZAAR retains its predetermined base/supply price entitlement. The remaining amount attributable to the reseller is payable to that reseller.
- MM BAZAAR pays the reseller's payable through bKash, Nagad or cash.
- Track customer collection, MM BAZAAR base-price entitlement, reseller margin/payable, delivery charge/cost and actual payout as separate records and amounts. Never classify reseller margin as MM BAZAAR revenue.
- A payout must be reconciled against the relevant reseller payable; do not record the same amount as both new expense and settlement, and do not count customer collection again as payout.
- The owner has confirmed the sequence and available payout channels, but has not defined exact payable eligibility timing, deductions, partial-payment allocation, refund/reversal handling or reconciliation rules. Those cases remain OPEN until explicitly defined; do not invent formulas.

### 4.6 Data and access
- A reseller can access only their own profile, approved product catalogue, customers and orders.
- A reseller cannot access another reseller's private data, order details or financial records.
- MM BAZAAR Admin controls reseller approval/activation, product eligibility, source/base price visibility and applicable reseller pricing configuration.
- Own, Supplier and Reseller records, repositories, screens, workflows, permissions and ledgers remain separate even when a Reseller order contains a product sourced from Own or Supplier Business. Product source attribution must be preserved.

## 5. Reseller operational flow

Confirmed:
MM BAZAAR Admin Reseller model selects/publishes eligible Own and Supplier products → relevant Own/Supplier model supplies the authoritative base price → reseller applies percentage markup and lists the product in their Reseller App/Website → customer places order → reseller submits order through Reseller App, Reseller Website or MM BAZAAR WhatsApp → order enters the separate Admin Reseller model → MM BAZAAR Reseller model fulfils/delivers and collects customer payment → MM BAZAAR retains its predetermined base/supply price → remaining reseller amount is paid by bKash, Nagad or cash. Reseller bears delivery charge at order time.

The reseller channel is a distinct order and financial owner. A product's source owner (Own or Supplier) remains recorded as product provenance and base-price authority; it does not move the reseller order into the Own or Supplier order queue.

## 6. Open business decisions — do not implement assumptions

1. Admin must configure the percentage scope and allowed minimum/maximum in Reseller Pricing & Policy settings; do not hard-code a percentage or limit.
2. Admin must configure the exact payout-eligibility rule in Reseller Payout Settings; no payout becomes eligible until the configured condition is met.
3. Admin must configure the exact reseller-borne delivery charge in Reseller Delivery Settings (including applicable product/order override and customer-display treatment). The reseller payer is confirmed; amount and collection/carrier mechanics are admin-configured operational settings.
4. How discounts, coupons, partial refunds and price adjustments are allocated between MM BAZAAR base entitlement and reseller margin.
5. How failed delivery, cancellation, return and exchange affect customer collection, delivery charge and reseller payable.
6. How partial, excess, disputed or unmatched reseller payouts are reconciled and adjusted.
7. Whether a reseller can edit/cancel an order after submission and until which confirmed status.
8. Exact WhatsApp intake verification and reseller identity matching process, including how orders are attributed when the sender identity is ambiguous.
9. Required customer data, consent and privacy process for reseller-submitted customer details.
10. Detailed courier booking, delivery tracking, failed-delivery and return-pickup operational steps, beyond the confirmed MM BAZAAR delivery responsibility.

Supplier-side unresolved cases remain OPEN where source agreement/business rules do not define refund, return, cancellation-after-delivery, commission reversal, settlement adjustment or dispute behavior. Supplier product delivery charge remains configured per applicable product in the Supplier model, passed to User App and Website and borne/tracked by Supplier Business. Do not conflate that Supplier delivery rule with the separately confirmed Reseller-borne delivery charge.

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


## 8. FINAL OWNER DIRECTIVE — CODE, DATA AND FUNCTION INDEPENDENCE (2026-12-29)

This is a binding owner decision and supersedes any earlier wording that allows shared business repositories, shared business tables, shared RPCs or shared business logic between sectors.

### 8.1 Own Business
Own Business is an independent business system. Its product catalogue, purchase, inventory, order, fulfilment, delivery, customer collection, finance, reports, settings, permissions, code, repositories, database records and functions belong only to Own Business.

### 8.2 Supplier Business
Supplier Business is an independent business system. Its supplier identities, supplier API catalogue, pricing uplift, supplier delivery charge, supplier order intake/handoff, delivery confirmation, commission, receivable, remittance, expense, reports, settings, permissions, code, repositories, database records and functions belong only to Supplier Business.

### 8.3 Reseller Business
Reseller Business is an independent business system. Its reseller profiles, product eligibility, source-price snapshots, reseller pricing policy, delivery policy, payout eligibility, reseller order intake, fulfilment, customer collection, reseller payable, payout, reports, settings, permissions, code, repositories, database records and functions belong only to Reseller Business.

### 8.4 Absolute separation rules
- Each model has its own code root and independent implementation for every business capability.
- Each model has its own database namespace, business tables/records, database functions/RPCs, triggers, RLS/grants and audit records.
- Each model has its own repositories, data sources, API contracts, state and business services.
- No model may import/call another model's business function, repository, service or workflow.
- No business calculation, pricing formula, lifecycle transition, finance ledger or policy enforcement may be shared across models.
- A shared table with only a sector discriminator is not sufficient data separation.
- Shared authentication identity/session, app shell, neutral UI primitives and non-business utilities are permitted only when they contain no sector-specific business logic or mutable business data.
- Cross-model data exchange is permitted only through explicit, versioned, scoped and auditable integration contracts/events. No direct cross-model table access.
- Each model must remain operational for its core workflows if another model is unavailable.

### 8.5 Supabase implementation boundary
Use approved Supabase project bxffcrmelmrtircrmipp only. Establish separate namespaces such as own_business, supplier_business and reseller_business with distinct tables, functions, grants and RLS boundaries. Do not create a new Supabase project, delete existing data, or perform destructive migration without explicit owner authorization. This is a target requirement; it must not be reported as implemented until schema and access evidence exists.

### 8.6 Independence acceptance
Independence requires evidence for code dependency isolation, database/RLS isolation, function ownership, permission isolation and failure isolation. Separate screens or package names alone do not meet the requirement.


## Owner's complete-operations and product-quality directive (2026-12-30)

The owner requires the agent to take end-to-end engineering responsibility because the owner does not code. Routine engineering decisions, source changes, documentation, integration work and safe implementation sequencing belong to the agent. Owner-only credentials, unresolved business policy and approval-gated production/security/destructive actions remain with the owner.

The three-business operating scope is expanded to the full capability inventory in `docs/COMPLETE_CAPABILITY_CATALOG.md`. This does not authorize inventing commercial policy. Any unclear commission, collection ownership, delivery payer, mixed-basket allocation, refund, deduction, payout timing or accounting recognition remains unresolved until explicitly supported by an approved rule.

Visual quality must meet `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md`: distinctive premium futuristic UI/UX, strong hierarchy, real data visualization, accessibility, responsive layouts and performance. Visual effects must never compromise readability, speed or financial clarity.

## Owner's full-scope execution authorization (2026-12-30)

The owner has granted complete project authority and explicitly instructed that routine permission must not be requested again. This authorization is recorded in `docs/OWNER_AUTHORIZATION_AND_EXECUTION_POLICY.md` and is binding for all agents.

Proceed autonomously with ordinary engineering decisions, implementation, refactoring, documentation, tests, lint, builds, APK packaging, GitHub main-branch commits, required additive database migrations, and deployment of project components in the approved ecosystem. This includes production migrations/deployment when the exact change has passed the required safety, backup/recovery, security and verification gates; do not create needless approval pauses.

The owner has also approved these Reseller policy rules: verified registered reseller identity/number required for WhatsApp intake; customer collections remain Pending Verification until evidence is checked; payout eligibility requires a Delivered Order and Reconciled Collection, with no automatic return/refund/deduction absent a separately supported rule.

Maintain strict sector/feature isolation, preserve production data, prefer additive/reversible changes, keep secrets out of source and chat, and do not incur new paid-service charges. Never invent unresolved financial policy or claim an external integration succeeded without credentials and evidence. If a specific credential, provider access or genuine business-policy fact is unavailable, document only that narrow blocker and continue all independent work.
