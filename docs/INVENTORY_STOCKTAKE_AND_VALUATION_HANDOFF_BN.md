# Own Inventory — Stocktake & Valuation Handoff

**Status:** NEXT_IMPLEMENTATION_BATCH_REQUIRED  
**Scope:** MM BAZAAR Admin App / Own Business only  
**Blueprint references:** §§6.2, 7.10, 7.16, 7.18, 15.3 and E05.

## Existing source-backed reconciliation

The current Own Inventory reconciliation is already grounded in the canonical product stock, purchase/GRN ledger, manual adjustment anchors and private warehouse-bin allocation ledger. It reports:

- anchored adjustment matches and aggregate stock mismatches;
- products without an adjustment/opening-balance anchor;
- purchases after the latest adjustment anchor;
- accepted GRN lines not linked to the inventory purchase ledger;
- unverified opening balances;
- bin allocation overage and overage units.

This is a ledger-integrity reconciliation. It is not a physical stocktake and must not be presented as one.

## Remaining P1 inventory controls

The current domain exposes manual stock adjustment and bin allocation/transfer, but no first-class cycle-count/full-stocktake session, blind count, independent recount, variance investigation, approval and count-to-adjustment audit chain was found.

A dedicated Own stocktake implementation should introduce:

1. Immutable count session and line snapshots tied to an active warehouse/bin and the exact product/bin balance at count start.
2. Blind count entry that does not disclose expected quantity to the counter.
3. Independent recount for variance; a differing recount enters investigation rather than auto-selecting a count.
4. Reason-bearing, independent approval of the investigated final quantity.
5. Stale-snapshot protection: any intervening stock/bin movement invalidates the approval/application and requires recount.
6. An idempotent application step that reuses the existing bin-aware stock adjustment RPC and preserves product aggregate stock, bin allocation, inventory movement and audit ledgers.
7. Append-only count/recount/investigation/approval/application events; no direct stock edits.

## Valuation boundary

The Blueprint requires Finance-approved FIFO/FEFO/weighted-average or another explicit valuation method and preservation of historical valuation. Current product purchase cost and approved landed-cost baselines are not, by themselves, authorization to choose a perpetual valuation method. Do not calculate or post inventory value/COGS using an assumed latest-cost or average-cost rule.

A safe first valuation deliverable may report baseline coverage and missing-cost exceptions only. Monetary inventory valuation and COGS require the approved method, effective-date rules, returns/landed-cost treatment and rounding/currency policy.

## Handoff

The next coherent implementation batch is the Own physical stocktake workflow above, built on the existing bin-aware adjustment RPC. Do not alter the current ledger reconciliation semantics or introduce a valuation method without Finance approval.
