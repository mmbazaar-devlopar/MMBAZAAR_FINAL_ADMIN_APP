package com.mmbazaar.admin.feature.ownbusiness.inventory.domain

import java.math.BigDecimal

data class OwnInventoryProduct(
    val id: String,
    val title: String,
    val stock: Int,
    val purchaseUnitCost: BigDecimal
)

data class OwnInventoryVariantReference(
    val variantId: String,
    val productId: String,
    val sku: String,
    val barcode: String?,
    val optionValues: Map<String, String>,
    val unit: String,
    val isActive: Boolean,
    val version: Int,
    val updatedAt: String
)

data class OwnInventorySummary(
    val productCount: Int,
    val stockUnits: Long,
    val stockValue: BigDecimal
)

data class OwnInventoryMovement(
    val id: String,
    val productId: String,
    val productTitle: String,
    val type: String,
    val quantity: Int,
    val unitCost: BigDecimal,
    val totalCost: BigDecimal?,
    val stockBefore: Int?,
    val stockAfter: Int?,
    val vendorName: String = "",
    val invoiceRef: String = "",
    val reason: String = "",
    val createdAt: String
)

data class OwnInventoryMovementExport(
    val csv: String,
    val exportedRowCount: Int,
    val totalRowCount: Int,
    val truncated: Boolean
)

enum class OwnInventoryReconciliationStatus {
    ANCHORED_MATCH,
    STOCK_MISMATCH,
    NO_ADJUSTMENT_ANCHOR,
    PURCHASE_AFTER_ANCHOR,
    UNLINKED_GRN_LEDGER
}

data class OwnInventoryReconciliationRow(
    val productId: String,
    val productTitle: String,
    val currentStock: Int,
    val adjustmentCount: Long,
    val latestAdjustmentStockAfter: Int?,
    val latestAdjustmentAt: String?,
    val purchaseCount: Long,
    val latestPurchaseAt: String?,
    val acceptedReceiptLineCount: Long,
    val unlinkedAcceptedReceiptLineCount: Long,
    val allocatedBinQuantity: Int,
    val binAllocationOverage: Int,
    val status: OwnInventoryReconciliationStatus,
    val openingBalanceVerified: Boolean
)

data class OwnInventoryReconciliation(
    val productCount: Int,
    val anchoredMatchCount: Int,
    val stockMismatchCount: Int,
    val noAdjustmentAnchorCount: Int,
    val purchaseAfterAnchorCount: Int,
    val unlinkedGrnLedgerCount: Int,
    val unlinkedAcceptedReceiptLineCount: Int,
    val openingBalanceUnverifiedCount: Int,
    val binAllocationOverageCount: Int,
    val binAllocationOverageUnits: Int,
    val products: List<OwnInventoryReconciliationRow>
)

data class OwnStocktakeApplicationReconciliationRow(
    val lineId: String,
    val sessionId: String,
    val productId: String,
    val productTitle: String,
    val revision: Int,
    val status: String,
    val binSnapshot: Long,
    val aggregateSnapshot: Long,
    val approvedCount: Long?,
    val delta: Long,
    val appliedEventId: String?,
    val issue: String
)

data class OwnStocktakeApplicationReconciliation(
    val appliedLineCount: Int,
    val approvedPendingApplicationCount: Int,
    val staleLineCount: Int,
    val supersededLineCount: Int,
    val missingBinEventCount: Int,
    val mismatchedBinEventCount: Int,
    val rows: List<OwnStocktakeApplicationReconciliationRow>
)

data class OwnGrnPurchaseBinReconciliationRow(
    val receiptItemId: String,
    val receiptId: String,
    val receiptNumber: String,
    val purchaseOrderId: String,
    val purchaseOrderNumber: String,
    val productId: String,
    val productTitle: String,
    val receivedQuantity: Long,
    val acceptedQuantity: Long,
    val purchaseQuantity: Long?,
    val binQuantity: Long?,
    val destinationBinId: String?,
    val destinationBinCode: String?,
    val missingPurchase: Boolean,
    val purchaseMismatch: Boolean,
    val missingBin: Boolean,
    val binMismatch: Boolean,
    val sourceReplacementShipmentId: String? = null,
    val replacementShipmentNumber: String? = null,
    val supplierShipmentReference: String? = null,
    val replacementShipmentStatus: String? = null,
    val replacementPostedAt: String? = null
)

data class OwnGrnPurchaseBinReconciliation(
    val acceptedLineCount: Int,
    val mismatchLineCount: Int,
    val missingPurchaseLineCount: Int,
    val purchaseQuantityMismatchLineCount: Int,
    val missingBinAllocationLineCount: Int,
    val binAllocationQuantityMismatchLineCount: Int,
    val acceptedQuantityTotal: Long,
    val purchaseQuantityTotal: Long,
    val binAllocationQuantityTotal: Long,
    val rows: List<OwnGrnPurchaseBinReconciliationRow>,
    val hasMore: Boolean
)

data class OwnOrderStockConsumptionReconciliationRow(
    val orderId: String,
    val productId: String,
    val productTitle: String,
    val consumedQuantity: Long,
    val linkedQuantity: Long,
    val adjustmentQuantity: Long,
    val binReleaseQuantity: Long,
    val reservationLinkMismatch: Boolean,
    val adjustmentLinkMismatch: Boolean,
    val binReleaseMismatch: Boolean
)

data class OwnOrderStockConsumptionReconciliation(
    val mismatchCount: Int,
    val consumedQuantity: Long,
    val linkedQuantity: Long,
    val adjustmentQuantity: Long,
    val binReleaseQuantity: Long,
    val reservationLinkGapUnits: Long,
    val adjustmentLinkGapUnits: Long,
    val binReleaseGapUnits: Long,
    val rows: List<OwnOrderStockConsumptionReconciliationRow>,
    val hasMore: Boolean = false
)

data class OwnBinTransferReconciliationRow(
    val productId: String,
    val productTitle: String,
    val transferCount: Long,
    val transferredUnits: Long,
    val inconsistentEventCount: Long,
    val allocationLedgerTotal: Long,
    val binBalanceTotal: Long,
    val balanceDifference: Long
)

data class OwnBinTransferReconciliation(
    val productCount: Int,
    val transferEventCount: Long,
    val transferredUnits: Long,
    val inconsistentTransferEventCount: Long,
    val binBalanceMismatchCount: Int,
    val binBalanceDifferenceUnits: Long,
    val rows: List<OwnBinTransferReconciliationRow>
)

data class OwnReturnRecoveryReconciliationRow(
    val productId: String,
    val productTitle: String,
    val acceptedQuantity: Long,
    val recoveredQuantity: Long,
    val pendingQuantity: Long,
    val unassignedQuantity: Long,
    val overRecoveredQuantity: Long,
    val assignmentOverage: Long
)

data class OwnReturnRecoveryReconciliation(
    val productCount: Int,
    val acceptedQuantity: Long,
    val recoveredQuantity: Long,
    val pendingQuantity: Long,
    val unassignedQuantity: Long,
    val overRecoveredQuantity: Long,
    val assignmentOverage: Long,
    val rows: List<OwnReturnRecoveryReconciliationRow>
)

data class OwnInventorySnapshot(
    val products: List<OwnInventoryProduct>,
    val summary: OwnInventorySummary,
    val movements: List<OwnInventoryMovement> = emptyList()
)

/** Pure projection of the verified backend stock-adjustment behavior. */
object OwnInventoryProjection {
    fun afterAdjustment(product: OwnInventoryProduct, delta: Int): OwnInventoryProduct {
        require(delta != 0)
        val nextStock = Math.addExact(product.stock, delta)
        require(nextStock >= 0) { "স্টক শূন্যের নিচে নামানো যাবে না।" }
        return product.copy(stock = nextStock)
    }
}

enum class OwnStocktakeLineStatus { PENDING, RECOUNT, INVESTIGATION, APPROVAL, APPROVED, APPLIED, STALE }

data class OwnStocktakeLine(
    val id: String,
    val productId: String,
    val productTitle: String,
    val status: OwnStocktakeLineStatus,
    val firstCount: Int?,
    val recount: Int?,
    val finalCount: Int?,
    val approvedCount: Int?
)

data class OwnStocktakeSession(
    val id: String,
    val binId: String,
    val status: String,
    val purpose: String,
    val lines: List<OwnStocktakeLine>
)

data class OwnStocktakeStartResult(val sessionId: String, val lineCount: Int)

data class OwnStocktakeEventPage(val events: List<OwnStocktakeEvent>, val totalCount: Int, val hasMore: Boolean)

data class OwnStocktakeEvent(
    val id: String,
    val lineId: String?,
    val eventType: String,
    val actorId: String,
    val quantity: Int?,
    val reason: String?,
    val createdAt: String
)

data class OwnStocktakeSessionSummary(
    val id: String,
    val binId: String,
    val binName: String,
    val warehouseName: String,
    val purpose: String,
    val status: String,
    val startedAt: String,
    val lineCount: Int,
    val pendingCount: Int,
    val recountCount: Int,
    val investigationCount: Int,
    val approvalCount: Int,
    val approvedCount: Int,
    val appliedCount: Int
)

interface OwnStocktakeRepository {
    suspend fun startStocktake(binId: String, purpose: String): OwnStocktakeStartResult
    suspend fun fetchStocktake(sessionId: String): OwnStocktakeSession
    suspend fun fetchStocktakeSessions(limit: Int, offset: Int): List<OwnStocktakeSessionSummary>
    suspend fun fetchStocktakeEvents(sessionId: String, limit: Int, offset: Int): OwnStocktakeEventPage
    suspend fun fetchStocktakeActorLabels(actorIds: Set<String>): Map<String, String>
    suspend fun cancelStocktakeSession(sessionId: String, reason: String)
    suspend fun submitBlindCount(lineId: String, quantity: Int)
    suspend fun submitIndependentRecount(lineId: String, quantity: Int)
    suspend fun resolveInvestigation(lineId: String, finalQuantity: Int, reason: String)
    suspend fun approveStocktakeLine(lineId: String, reason: String)
    suspend fun applyStocktakeLine(lineId: String): String
    suspend fun refreshStaleStocktakeLine(lineId: String)
}

interface OwnInventoryRepository : OwnStocktakeRepository {
    suspend fun fetchReconciliation(): OwnInventoryReconciliation
    suspend fun fetchReturnRecoveryReconciliation(limit: Int, offset: Int): OwnReturnRecoveryReconciliation
    suspend fun fetchBinTransferReconciliation(limit: Int, offset: Int): OwnBinTransferReconciliation
    suspend fun fetchGrnPurchaseBinReconciliation(limit: Int, offset: Int): OwnGrnPurchaseBinReconciliation
    suspend fun fetchOrderStockConsumptionReconciliation(limit: Int, offset: Int): OwnOrderStockConsumptionReconciliation
    suspend fun fetchStocktakeApplicationReconciliation(limit: Int, offset: Int): OwnStocktakeApplicationReconciliation
    suspend fun fetchActiveBins(): List<OwnActiveBinOption>
    suspend fun fetchSnapshot(): OwnInventorySnapshot
    suspend fun fetchMovementsPage(offset: Int, limit: Int, query: String, type: String, fromDate: String, toDate: String): List<OwnInventoryMovement>
    suspend fun fetchProductVariantReferences(productId: String): List<OwnInventoryVariantReference>
    suspend fun exportMovementsCsv(query: String, type: String, fromDate: String, toDate: String, reason: String): OwnInventoryMovementExport
    suspend fun adjustStock(productId: String, binId: String, quantityDelta: Int, reason: String, requestId: String): String
}
