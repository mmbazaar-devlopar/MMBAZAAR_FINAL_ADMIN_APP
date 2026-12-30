# Architecture Index

The authoritative technical architecture is docs/MASTER_ARCHITECTURE.md.

## Binding target
One Android Admin App containing three independently implemented business systems:
- Own Business
- Supplier Business
- Reseller Business

Each system has its own code root, UI/navigation/state, domain/use cases, business functions, repositories/data sources, API/RPC contracts, database namespace/tables/functions/triggers/RLS/grants, permissions and financial ledgers.

Only neutral infrastructure may be shared. Cross-model communication uses explicit, versioned and auditable integration contracts. A shared business table with only a sector discriminator is not sufficient.

See docs/BUSINESS_RULES.md for business ownership and money-flow rules, and docs/INDEPENDENCE_AUDIT.md for isolation acceptance evidence.


## Reseller implementation slice — 2026-12-29

Reseller policy settings now have a dedicated Kotlin package root at `feature/resellerbusiness/policy` and a dedicated `ResellerBusinessActivity`. The screen uses only the Reseller policy repository and its own public RPC contracts. It does not inject Own or Supplier business repositories.

Backend settings are stored in `reseller_business.policy_settings`, with private Admin-guarded implementation functions and public RPC wrappers. This establishes the first vertical slice of the strict isolation target; other Reseller capabilities and full Own/Supplier isolation remain pending.


## Reseller catalogue slice (2026-12-29)
- Reseller catalogue is a vertical slice under `feature/resellerbusiness/catalogue`, with its own domain, Supabase repository, controller and UI. It is composed only into the Reseller workspace.
- Source product provenance is represented as a versioned snapshot contract, not a direct dependency on Own/Supplier repositories or tables. Source product ownership remains explicit.
- Backend `reseller_business.catalogue_products` and guarded Admin RPCs own publication and pricing calculation. Reseller policy configuration gates publication; source price, markup, customer price and delivery override remain separate fields.
- Current UI supports manual snapshot entry. Automated source feed adapters and downstream App/Website publication are not yet implemented.


## Reseller source integration (2026-12-29)
- `integration/catalogue/ResellerSourceCatalogueSync` is a neutral adapter that reads Own and Supplier through guarded source RPCs and writes snapshots through a Reseller-owned RPC. It imports neither sector's repositories nor domain models.
- Source provenance and price basis are explicit: Own catalogue price vs Supplier purchase cost. Source refresh does not overwrite Reseller policy overrides or publication state; source deactivation unpublishes the Reseller projection.
- This integration currently feeds the Admin App's Reseller catalogue only. Downstream Reseller App and Website publication remains a separate pending integration.

## Reseller profile boundary
- Reseller identity and approval state are owned by `reseller_business.resellers`; status changes are audited in `reseller_business.reseller_status_history`.
- Android feature boundary: `feature/resellerbusiness/profiles/{domain,data,presentation}` with a dedicated repository injected by `AdminApplication` and rendered in `ResellerBusinessActivity`.
- Profile operations do not reuse Own Business or Supplier Business repositories or records. Backend Admin RPC guards remain authoritative.

## Supplier order-time commercial integration

The Supplier model owns the authoritative markup and per-product delivery settings. The neutral storefront order intake is only an integration boundary: a trusted database trigger resolves supplier product terms from authoritative records and snapshots them at order insertion. Supplier cost, markup, customer price and product delivery amount remain distinct; the aggregate supplier delivery amount is separately preserved on the order. The migration is not live-applied. User App and Website are still configured to a legacy Supabase project and require an approved connection cutover before integration.

Supplier tracking metadata is written through a Supplier-specific authenticated adapter and guarded RPC. The RPC changes only supplier order reference and tracking metadata, preserving lifecycle status. Status transitions remain blocked until an explicit transition policy is approved.


## Reseller Website integration boundary — 2026-12-29

- The Reseller Website authenticates with Supabase Auth and uses only the approved project's authenticated Reseller RPC surface.
- Website signup creates a pending `reseller_business.resellers` profile. The Admin App remains the authority for activation, product publication, per-reseller eligibility, markup and delivery policy.
- Catalogue/order reads are reseller-scoped. Source base price, supplier cost and source identifiers remain server-side/Admin-only; the client receives customer price and margin outputs only.
- Website order writes target `reseller_business.orders` and `order_items`, never Own or Supplier order tables. Order-time source, price, markup and delivery snapshots remain immutable for Admin accounting.
- Customer product payable is separate from reseller-borne delivery cost. Delivery cost reduces the reseller's margin/entitlement; it is not silently added to the customer's product payable.
- Production hosting is a static SPA on a dedicated Firebase Hosting site, separate from the main MM BAZAAR default site. Legacy Express API Hub routes are not deployed; API key/Webhook management is disabled until migrated into `reseller_business`.

## Live independence audit status — 2026-12-29

The live approved Supabase project was inspected read-only. It currently has reseller_business but no own_business or supplier_business schema. Own and Supplier records remain in shared public tables and several legacy foreign keys cross business ownership boundaries. The Android Global Overview repository also directly injects concrete Own and Supplier repositories. Therefore the app is not yet fully independent. See docs/INDEPENDENCE_AUDIT.md Section 7 for evidence and the required additive migration/refactor sequence. Do not perform destructive data moves or legacy cleanup without explicit owner approval.


## Admin hub decoupling — 2026-12-29
- GlobalOverviewActivity is now a navigation-only Admin hub. It does not fetch, aggregate or calculate Own/Supplier business data.
- Removed SupabaseGlobalOverviewRepository and its domain contract; AdminApplication no longer composes a repository across business-sector roots.
- Sector dashboards remain the only destinations for their respective operational data. This closes the identified Global Overview repository coupling only; it does not establish whole-app independence.


- Activity no longer depends directly on Own/Supplier repositories for stock alerts. It consumes the neutral versioned OperationalAlertSnapshotProviderV1 contract through a dedicated read-only adapter. This closes that direct coupling only; overall independence remains incomplete.

## Own Business monitoring dashboard aggregation — 2026-12-30
- OwnDashboardController composes only Own product, inventory, order, purchase, finance and customer repositories.
- Dashboard aggregates complete paginated Own orders, purchase history, operating expenses, customer collections, delivery expenses and customer contacts; it does not consume Supplier, Reseller or global business data.
- OwnDashboardSnapshot is a pure projection for inventory, order-value trends, item quantities, customer cohorts, receipt/expense totals and trend alerts.
- Financial boundaries: stored order totals are not Revenue; collections are actual recorded receipts; operating expenses, delivery costs and purchase spend remain separately visible. Profit/loss, margin, receivables and cash balance/flow are not derived without reconciled backend evidence.
- Source changes are not compile/device verified because owner-directed build/test pause remains active.

## Product scope and experience standard (2026-12-30)

See `docs/PRODUCT_VISION_AND_EXPERIENCE_STANDARD.md` for the binding premium futuristic design/UX quality bar and `docs/COMPLETE_CAPABILITY_CATALOG.md` for the complete business capability inventory. Architecture must support real workflows, isolated domain ownership, server-enforced permissions, auditability, resilient integrations and responsive UI. Visual primitives may be shared; business state and calculations may not.

## Production readiness architecture contract (2026-12-30)

The binding acceptance standard is docs/PRODUCTION_READINESS_AND_AUTONOMOUS_DELIVERY.md. The architecture must provide feature ownership, strict three-sector isolation, server-enforced permissions, audit/idempotency, resilient integrations, observable failure handling and safe recovery. A code or UI change is not accepted without relevant runtime and regression evidence; production release remains approval-gated.
