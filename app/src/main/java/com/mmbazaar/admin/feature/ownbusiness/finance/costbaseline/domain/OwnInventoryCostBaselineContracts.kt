package com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.domain

import java.math.BigDecimal

data class OwnInventoryCostBaselineDraft(
    val requestId: String,
    val productId: String,
    val quantitySnapshot: Long,
    val quantitySnapshotAt: String,
    val valuationDate: String,
    val directAcquisitionTotal: BigDecimal,
    val freightTotal: BigDecimal,
    val dutyTotal: BigDecimal,
    val handlingTotal: BigDecimal,
    val sourceType: String,
    val sourceReference: String,
    val evidenceReference: String,
    val reason: String
)

data class OwnInventoryCostBaselineEvent(
    val id: String,
    val eventType: String,
    val actorId: String,
    val reason: String,
    val beforeStatus: String,
    val afterStatus: String,
    val occurredAt: String
)

data class OwnInventoryCostBaseline(
    val id: String,
    val productId: String,
    val productTitle: String,
    val quantitySnapshot: Long,
    val valuationDate: String,
    val directAcquisitionTotal: BigDecimal,
    val freightTotal: BigDecimal,
    val dutyTotal: BigDecimal,
    val handlingTotal: BigDecimal,
    val totalValue: BigDecimal,
    val unitCost: BigDecimal,
    val sourceType: String,
    val sourceReference: String,
    val evidenceReference: String,
    val reason: String,
    val status: String,
    val createdBy: String,
    val submittedBy: String,
    val reviewedBy: String,
    val reviewedQuantity: Long?,
    val reviewedTotalValue: BigDecimal?,
    val reviewReason: String,
    val createdAt: String,
    val submittedAt: String,
    val reviewedAt: String,
    val events: List<OwnInventoryCostBaselineEvent>
)

class OwnInventoryCostBaselineOutcomeUnknownException(cause: Throwable? = null) :
    Exception("Cost baseline creation outcome is unknown; retry with the same request ID.", cause)

data class OwnInventoryCostBaselineCoverageRow(
    val productId: String,
    val productTitle: String,
    val currentStock: Long,
    val baselineId: String?,
    val baselineQuantity: Long?,
    val valuationDate: String?,
    val status: String
)

data class OwnInventoryCostBaselineCoverage(
    val productCount: Int,
    val coveredCount: Int,
    val missingBaselineCount: Int,
    val quantityMismatchCount: Int,
    val rows: List<OwnInventoryCostBaselineCoverageRow>,
    val hasMore: Boolean
)

interface OwnInventoryCostBaselineRepository {
    suspend fun fetch(status: String = "all", limit: Int = 100): List<OwnInventoryCostBaseline>
    suspend fun fetchCoverage(limit: Int = 200, offset: Int = 0): OwnInventoryCostBaselineCoverage
    suspend fun create(draft: OwnInventoryCostBaselineDraft): String
    suspend fun submit(id: String, reason: String)
    suspend fun review(id: String, decision: String, confirmedQuantity: Long, confirmedTotalValue: BigDecimal, reason: String)
}
