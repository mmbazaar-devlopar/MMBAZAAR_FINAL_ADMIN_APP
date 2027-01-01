package com.mmbazaar.admin.feature.ownbusiness.delivery.domain

import java.math.BigDecimal

data class OwnCourier(
    val id: String,
    val code: String,
    val name: String,
    val contactName: String,
    val contactPhone: String,
    val contactEmail: String,
    val websiteUrl: String,
    val operationalNotes: String,
    val status: String,
    val version: Long,
    val updatedAt: String,
    val coverage: List<OwnCourierCoverage>
)

data class OwnCourierCoverage(
    val id: String,
    val courierId: String,
    val district: String,
    val area: String,
    val postalCode: String,
    val deliveryFee: BigDecimal,
    val remoteAreaSurcharge: BigDecimal,
    val codFixedFee: BigDecimal,
    val codPercentage: BigDecimal,
    val minimumSlaDays: Int,
    val maximumSlaDays: Int,
    val currencyCode: String,
    val status: String,
    val version: Long,
    val updatedAt: String
) {
    val locationLabel: String
        get() = listOf(district, area, postalCode).filter(String::isNotBlank).joinToString(" • ")
}

data class OwnCourierDraft(
    val code: String,
    val name: String,
    val contactName: String,
    val contactPhone: String,
    val contactEmail: String,
    val websiteUrl: String,
    val operationalNotes: String,
    val reason: String
)

data class OwnCourierCoverageDraft(
    val district: String,
    val area: String,
    val postalCode: String,
    val deliveryFee: BigDecimal,
    val remoteAreaSurcharge: BigDecimal,
    val codFixedFee: BigDecimal,
    val codPercentage: BigDecimal,
    val minimumSlaDays: Int,
    val maximumSlaDays: Int,
    val currencyCode: String,
    val reason: String
)

data class OwnCourierCoveragePerformance(
    val coverageId: String,
    val district: String,
    val area: String,
    val postalCode: String,
    val status: String,
    val shipmentCount: Int
)

data class OwnCourierPerformance(
    val courierId: String,
    val courierCode: String,
    val courierName: String,
    val status: String,
    val shipmentCount: Int,
    val dispatchedCount: Int,
    val deliveredCount: Int,
    val returnToOriginCount: Int,
    val terminalCount: Int,
    val deliverySuccessRate: BigDecimal?,
    val averageDeliveryHours: BigDecimal?,
    val totalAttemptCount: Int,
    val failedAttemptCount: Int,
    val trackingEventCount: Int,
    val slaEvaluableCount: Int,
    val slaOnTimeCount: Int,
    val slaOnTimeRate: BigDecimal?,
    val missingSlaSnapshotCount: Int,
    val missingDeliveryTimestampCount: Int,
    val claimCount: Int,
    val approvedClaimAmount: BigDecimal?,
    val recoveredClaimAmount: BigDecimal?,
    val codSettlementCount: Int?,
    val codFeeVariance: BigDecimal?,
    val codRemittanceVariance: BigDecimal?,
    val coverage: List<OwnCourierCoveragePerformance>
)

data class OwnCourierPerformanceSnapshot(
    val generatedAt: String,
    val period: String,
    val financeMetricsAvailable: Boolean,
    val couriers: List<OwnCourierPerformance>
)

interface OwnCourierRepository {
    suspend fun load(): List<OwnCourier>
    suspend fun loadPerformance(): OwnCourierPerformanceSnapshot
    suspend fun saveCourier(courierId: String?, expectedVersion: Long, draft: OwnCourierDraft)
    suspend fun transitionCourier(courierId: String, expectedVersion: Long, targetStatus: String, reason: String)
    suspend fun saveCoverage(courierId: String, coverageId: String?, expectedVersion: Long, draft: OwnCourierCoverageDraft)
    suspend fun transitionCoverage(courierId: String, coverageId: String, expectedVersion: Long, targetStatus: String, reason: String)
}
