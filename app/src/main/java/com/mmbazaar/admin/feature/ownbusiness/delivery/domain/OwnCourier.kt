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

interface OwnCourierRepository {
    suspend fun load(): List<OwnCourier>
    suspend fun saveCourier(courierId: String?, expectedVersion: Long, draft: OwnCourierDraft)
    suspend fun transitionCourier(courierId: String, expectedVersion: Long, targetStatus: String, reason: String)
    suspend fun saveCoverage(courierId: String, coverageId: String?, expectedVersion: Long, draft: OwnCourierCoverageDraft)
    suspend fun transitionCoverage(courierId: String, coverageId: String, expectedVersion: Long, targetStatus: String, reason: String)
}
