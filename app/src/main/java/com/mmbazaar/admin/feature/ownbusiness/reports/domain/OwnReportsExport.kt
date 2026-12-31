package com.mmbazaar.admin.feature.ownbusiness.reports.domain

data class OwnReportsHistoryCursor(val createdAt: String, val id: String)
data class OwnReportsHistoryPage<T>(val items: List<T>, val nextCursor: OwnReportsHistoryCursor?)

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
    val expiresAt: String,
    val source: String,
    val status: String
)

data class OwnReportsCleanupAlertTriage(
    val totalAlerts: Int,
    val unacknowledgedAlerts: Int,
    val acknowledgedAlerts: Int,
    val criticalUnacknowledged: Int,
    val warningUnacknowledged: Int,
    val unacknowledgedByType: Map<String, Int>,
    val latestUnacknowledgedAlertId: String?,
    val latestUnacknowledgedRunId: String?
)

data class OwnReportsCleanupRunAudit(
    val runId: String,
    val status: String,
    val runSource: String,
    val startedAt: String,
    val completedAt: String,
    val deletedCount: Int,
    val orphanedCount: Int,
    val pendingExpiredObjectCount: Int,
    val errorCode: String?,
    val errorMessage: String?,
    val actorId: String?
)

data class OwnReportsCleanupAlertAcknowledgementAudit(
    val acknowledgementId: String,
    val alertId: String,
    val actorId: String,
    val reason: String,
    val createdAt: String
)

data class OwnReportsCleanupAlertAudit(
    val alertId: String,
    val alertType: String,
    val severity: String,
    val runId: String?,
    val runStatus: String?,
    val details: String,
    val createdAt: String,
    val acknowledgementCount: Int,
    val latestAcknowledgement: OwnReportsCleanupAlertAcknowledgementAudit?
)

data class OwnReportsCleanupWorkerHealth(
    val healthStatus: String,
    val schedule: String?,
    val scheduleActive: Boolean,
    val lastRunId: String?,
    val lastRunStatus: String?,
    val lastRunStartedAt: String?,
    val lastRunCompletedAt: String?,
    val lastDeletedCount: Int,
    val lastOrphanedCount: Int,
    val lastPendingExpiredObjectCount: Int,
    val lastErrorCode: String?,
    val lastErrorMessage: String?,
    val lastSuccessAt: String?,
    val lastFailureAt: String?,
    val currentPendingExpiredObjectCount: Int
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
    suspend fun fetchHistoryPage(limit: Int, before: OwnReportsHistoryCursor?): OwnReportsHistoryPage<OwnReportsExportAudit> = OwnReportsHistoryPage(fetchHistory(limit), null)
    suspend fun fetchDeliveryHistoryPage(exportId: String, limit: Int, before: OwnReportsHistoryCursor?): OwnReportsHistoryPage<OwnReportsExportDeliveryAudit> = OwnReportsHistoryPage(fetchDeliveryHistory(exportId, limit), null)
    suspend fun fetchCleanupHistoryPage(limit: Int, before: OwnReportsHistoryCursor?): OwnReportsHistoryPage<OwnReportsExportCleanupAudit> = OwnReportsHistoryPage(fetchCleanupHistory(limit), null)
    suspend fun fetchCleanupWorkerHealth(): OwnReportsCleanupWorkerHealth
    suspend fun fetchCleanupAlerts(
        limit: Int, acknowledgementFilter: String, severityFilter: String,
        fromDate: String?, toDate: String?, runStatusFilter: String
    ): List<OwnReportsCleanupAlertAudit>
    suspend fun fetchCleanupAlertsPage(
        limit: Int, acknowledgementFilter: String, severityFilter: String,
        fromDate: String?, toDate: String?, runStatusFilter: String,
        before: OwnReportsHistoryCursor?
    ): OwnReportsHistoryPage<OwnReportsCleanupAlertAudit> =
        OwnReportsHistoryPage(fetchCleanupAlerts(limit, acknowledgementFilter, severityFilter, fromDate, toDate, runStatusFilter), null)
    suspend fun fetchCleanupAlertTriage(): OwnReportsCleanupAlertTriage
    suspend fun fetchCleanupRun(runId: String): OwnReportsCleanupRunAudit
    suspend fun acknowledgeCleanupAlert(alertId: String, requestId: String, reason: String): OwnReportsCleanupAlertAcknowledgementAudit
}
