package com.mmbazaar.admin.feature.ownbusiness.reports.domain

data class OwnReportsExportAudit(
    val exportId: String,
    val reportType: String,
    val fromDate: String,
    val toDate: String,
    val reason: String,
    val contentSha256: String,
    val csvRowCount: Int,
    val actorId: String,
    val createdAt: String
)

data class OwnReportsExportDeliveryAudit(
    val deliveryId: String,
    val exportId: String,
    val objectPath: String,
    val contentSha256: String,
    val actorId: String,
    val createdAt: String,
    val expiresAt: String
)

data class OwnReportsExportCleanupAudit(
    val cleanupId: String,
    val exportId: String,
    val objectPath: String,
    val contentSha256: String,
    val latestDeliveryExpiry: String,
    val cleanupReason: String,
    val outcome: String,
    val cleanedAt: String
)

interface OwnReportsExportRepository {
    suspend fun createServerExport(
        requestId: String,
        fromDate: String,
        toDate: String,
        reason: String
    ): OwnReportsExportAudit

    suspend fun createSignedDownload(exportId: String): String

    suspend fun fetchHistory(limit: Int): List<OwnReportsExportAudit>
    suspend fun fetchDeliveryHistory(exportId: String, limit: Int): List<OwnReportsExportDeliveryAudit>
    suspend fun fetchCleanupHistory(limit: Int): List<OwnReportsExportCleanupAudit>
}
