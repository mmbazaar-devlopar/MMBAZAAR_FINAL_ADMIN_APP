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

interface OwnReportsExportRepository {
    suspend fun createServerExport(
        requestId: String,
        fromDate: String,
        toDate: String,
        reason: String
    ): OwnReportsExportAudit

    suspend fun createSignedDownload(exportId: String): String

    suspend fun fetchHistory(limit: Int): List<OwnReportsExportAudit>
}
