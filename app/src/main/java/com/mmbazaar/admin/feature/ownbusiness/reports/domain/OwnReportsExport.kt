package com.mmbazaar.admin.feature.ownbusiness.reports.domain

data class OwnReportsExportAudit(
    val exportId: String,
    val createdAt: String
)

interface OwnReportsExportRepository {
    suspend fun recordExport(
        requestId: String,
        reportType: String,
        fromDate: String,
        toDate: String,
        reason: String,
        contentSha256: String,
        csvRowCount: Int
    ): OwnReportsExportAudit
}
