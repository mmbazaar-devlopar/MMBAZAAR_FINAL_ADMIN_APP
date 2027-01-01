package com.mmbazaar.admin.integration.ownbusiness.cost

import java.math.BigDecimal

data class OwnProductCostEvidenceSnapshot(
    val productId: String,
    val productTitle: String,
    val isActive: Boolean,
    val currentStock: Int,
    val sellingPrice: BigDecimal,
    val legacyPurchasePriceReference: BigDecimal,
    val purchaseCount: Int,
    val purchasedQuantity: Long,
    val purchaseCostTotal: BigDecimal,
    val ledgerWeightedPurchaseUnitCost: BigDecimal?,
    val grnLinkedPurchaseCount: Int,
    val unlinkedPurchaseCount: Int,
    val adjustmentCount: Int,
    val latestAdjustmentAt: String,
    val openingBalanceVerified: Boolean,
    val costStatus: String,
    val landedCostStatus: String,
    val verifiedUnitCost: BigDecimal?,
    val marginEligible: Boolean
)

/** Explicit Own Business read-only integration contract; it cannot mutate Purchases or Inventory. */
interface OwnProductCostEvidenceProvider {
    suspend fun fetchCostEvidence(productIds: List<String>): List<OwnProductCostEvidenceSnapshot> {
        throw UnsupportedOperationException("Own product cost evidence is unavailable")
    }
}
