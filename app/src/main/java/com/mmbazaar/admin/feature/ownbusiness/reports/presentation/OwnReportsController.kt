package com.mmbazaar.admin.feature.ownbusiness.reports.presentation

import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportDeliveryAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportCleanupAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsHistoryCursor
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsCleanupWorkerHealth
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsCleanupAlertAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsCleanupAlertTriage
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsCleanupRunAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class OwnReportsState(
    val loading: Boolean = false,
    val snapshot: OwnReportsSnapshot? = null,
    val error: String? = null,
    val exportLoading: Boolean = false,
    val exportError: String? = null,
    val exportSuccess: Boolean = false,
    val exportDownloadUrl: String? = null,
    val exportAuditId: String? = null,
    val exportHistoryLoading: Boolean = false,
    val exportHistoryError: String? = null,
    val exportHistory: List<OwnReportsExportAudit> = emptyList(),
    val exportHistoryStale: Boolean = false,
    val exportHistoryNextCursor: OwnReportsHistoryCursor? = null,
    val deliveryHistoryLoading: Boolean = false,
    val deliveryHistoryError: String? = null,
    val deliveryHistory: List<OwnReportsExportDeliveryAudit> = emptyList(),
    val deliveryHistoryStale: Boolean = false,
    val deliveryHistoryNextCursor: OwnReportsHistoryCursor? = null,
    val selectedDeliveryExportId: String? = null,
    val cleanupHistoryLoading: Boolean = false,
    val cleanupHistoryError: String? = null,
    val cleanupHistory: List<OwnReportsExportCleanupAudit> = emptyList(),
    val cleanupHistoryStale: Boolean = false,
    val cleanupHistoryNextCursor: OwnReportsHistoryCursor? = null,
    val cleanupHealthLoading: Boolean = false,
    val cleanupHealthError: String? = null,
    val cleanupHealth: OwnReportsCleanupWorkerHealth? = null,
    val cleanupAlertsLoading: Boolean = false,
    val cleanupAlertsError: String? = null,
    val cleanupAlerts: List<OwnReportsCleanupAlertAudit> = emptyList(),
    val cleanupAlertsNextCursor: OwnReportsHistoryCursor? = null,
    val cleanupAlertsStale: Boolean = false,
    val cleanupAlertAckFilter: String = "all",
    val cleanupAlertSeverityFilter: String = "all",
    val cleanupAlertFromDate: String? = null,
    val cleanupAlertToDate: String? = null,
    val cleanupAlertRunStatusFilter: String = "all",
    val acknowledgingAlertId: String? = null,
    val cleanupAlertActionError: String? = null,
    val cleanupAlertActionNotice: String? = null,
    val cleanupAlertTriageLoading: Boolean = false,
    val cleanupAlertTriageError: String? = null,
    val cleanupAlertTriage: OwnReportsCleanupAlertTriage? = null,
    val cleanupRunLoading: Boolean = false,
    val cleanupRunError: String? = null,
    val selectedCleanupRunId: String? = null,
    val selectedCleanupRun: OwnReportsCleanupRunAudit? = null
)

class OwnReportsController(
    private val scope: CoroutineScope,
    private val repository: OwnReportsRepository,
    private val exportRepository: OwnReportsExportRepository
) {
    private val mutableState = MutableStateFlow(OwnReportsState())
    @Volatile private var cleanupHistoryRequestVersion: Long = 0L
    @Volatile private var cleanupRunRequestVersion: Long = 0L
    @Volatile private var deliveryHistoryRequestVersion: Long = 0L
    @Volatile private var exportHistoryRequestVersion: Long = 0L
    @Volatile private var cleanupAlertsRequestVersion: Long = 0L
    @Volatile private var cleanupAlertTriageRequestVersion: Long = 0L
    @Volatile private var reportSnapshotRequestVersion: Long = 0L
    @Volatile private var exportPreparationRequestVersion: Long = 0L
    val state: StateFlow<OwnReportsState> = mutableState.asStateFlow()

    fun refreshDownloadLink() {
        val currentState = mutableState.value
        if (currentState.loading || currentState.exportLoading) return
        val exportId = currentState.exportAuditId ?: return
        val requestVersion = ++exportPreparationRequestVersion
        mutableState.value = mutableState.value.copy(exportLoading = true, exportError = null, exportSuccess = false)
        scope.launch {
            try {
                val url = exportRepository.createSignedDownload(exportId)
                val current = mutableState.value
                if (requestVersion != exportPreparationRequestVersion || current.exportAuditId != exportId) return@launch
                mutableState.value = current.copy(
                    exportLoading = false,
                    exportError = null,
                    exportSuccess = true,
                    exportDownloadUrl = url
                )
            } catch (cancelled: CancellationException) {
                if (requestVersion == exportPreparationRequestVersion &&
                    mutableState.value.exportAuditId == exportId
                ) mutableState.value = mutableState.value.copy(exportLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != exportPreparationRequestVersion ||
                    mutableState.value.exportAuditId != exportId
                ) return@launch
                mutableState.value = mutableState.value.copy(
                    exportLoading = false,
                    exportSuccess = false,
                    exportError = failure.message ?: "Signed download link could not be refreshed."
                )
            }
        }
    }

    fun loadCleanupAlertTriage() {
        if (mutableState.value.cleanupAlertTriageLoading) return
        val requestVersion = ++cleanupAlertTriageRequestVersion
        mutableState.value = mutableState.value.copy(
            cleanupAlertTriageLoading = true,
            cleanupAlertTriageError = null
        )
        scope.launch {
            try {
                val triage = exportRepository.fetchCleanupAlertTriage()
                if (requestVersion != cleanupAlertTriageRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(
                    cleanupAlertTriageLoading = false,
                    cleanupAlertTriageError = null,
                    cleanupAlertTriage = triage
                )
            } catch (cancelled: CancellationException) {
                if (requestVersion == cleanupAlertTriageRequestVersion) {
                    mutableState.value = mutableState.value.copy(cleanupAlertTriageLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != cleanupAlertTriageRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(
                    cleanupAlertTriageLoading = false,
                    cleanupAlertTriageError = failure.message ?: "Own Reports cleanup alert triage could not be loaded."
                )
            }
        }
    }

    fun openCleanupRun(runId: String) {
        if (runId.isBlank()) return
        val requestVersion = ++cleanupRunRequestVersion
        mutableState.value = mutableState.value.copy(
            cleanupRunLoading = true,
            cleanupRunError = null,
            selectedCleanupRunId = runId,
            selectedCleanupRun = null
        )
        scope.launch {
            try {
                val run = exportRepository.fetchCleanupRun(runId)
                val current = mutableState.value
                if (requestVersion != cleanupRunRequestVersion || current.selectedCleanupRunId != runId) {
                    return@launch
                }
                mutableState.value = current.copy(
                    cleanupRunLoading = false,
                    cleanupRunError = null,
                    selectedCleanupRun = run
                )
            } catch (cancelled: CancellationException) {
                if (requestVersion == cleanupRunRequestVersion &&
                    mutableState.value.selectedCleanupRunId == runId
                ) {
                    mutableState.value = mutableState.value.copy(cleanupRunLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != cleanupRunRequestVersion ||
                    mutableState.value.selectedCleanupRunId != runId
                ) {
                    return@launch
                }
                mutableState.value = mutableState.value.copy(
                    cleanupRunLoading = false,
                    cleanupRunError = failure.message ?: "Own Reports cleanup run could not be loaded."
                )
            }
        }
    }

    fun acknowledgeCleanupAlert(alertId: String, reason: String) {
        val normalizedReason = reason.trim()
        if (alertId.isBlank() || normalizedReason.length !in 3..500) {
            mutableState.value = mutableState.value.copy(
                cleanupAlertActionError = "Acknowledgement reason must be between 3 and 500 characters."
            )
            return
        }
        if (mutableState.value.acknowledgingAlertId != null) return
        mutableState.value = mutableState.value.copy(
            acknowledgingAlertId = alertId,
            cleanupAlertActionError = null,
            cleanupAlertActionNotice = null
        )
        scope.launch {
            try {
                exportRepository.acknowledgeCleanupAlert(
                    alertId = alertId,
                    requestId = UUID.randomUUID().toString(),
                    reason = normalizedReason
                )
                // The acknowledgement changes the alert result set; discard requests based on its prior snapshot.
                val alertRefreshVersion = ++cleanupAlertsRequestVersion
                val current = mutableState.value
                var refreshedAlerts: List<OwnReportsCleanupAlertAudit>? = null
                var refreshFailure: String? = null
                try {
                    refreshedAlerts = exportRepository.fetchCleanupAlerts(
                        50, current.cleanupAlertAckFilter, current.cleanupAlertSeverityFilter,
                        current.cleanupAlertFromDate, current.cleanupAlertToDate, current.cleanupAlertRunStatusFilter
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    refreshFailure = failure.message ?: "Acknowledgement saved, but alert list refresh failed."
                }
                val triageRefreshVersion = ++cleanupAlertTriageRequestVersion
                var triageRefreshFailure: String? = null
                val triage = try {
                    exportRepository.fetchCleanupAlertTriage()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    triageRefreshFailure = failure.message ?: "Acknowledgement saved, but cleanup alert summary refresh failed."
                    null
                }
                val latest = mutableState.value
                val alertFiltersUnchanged =
                    latest.cleanupAlertAckFilter == current.cleanupAlertAckFilter &&
                        latest.cleanupAlertSeverityFilter == current.cleanupAlertSeverityFilter &&
                        latest.cleanupAlertFromDate == current.cleanupAlertFromDate &&
                        latest.cleanupAlertToDate == current.cleanupAlertToDate &&
                        latest.cleanupAlertRunStatusFilter == current.cleanupAlertRunStatusFilter
                val acknowledgementRefreshStillCurrent =
                    alertRefreshVersion == cleanupAlertsRequestVersion && alertFiltersUnchanged
                mutableState.value = latest.copy(
                    acknowledgingAlertId = null,
                    cleanupAlertsLoading = if (acknowledgementRefreshStillCurrent) false else latest.cleanupAlertsLoading,
                    cleanupAlertActionError = null,
                    cleanupAlertActionNotice = "Cleanup alert acknowledgement saved.",
                    cleanupAlertsError = if (acknowledgementRefreshStillCurrent) refreshFailure else latest.cleanupAlertsError,
                    cleanupAlerts = if (acknowledgementRefreshStillCurrent) refreshedAlerts ?: latest.cleanupAlerts else latest.cleanupAlerts,
                    cleanupAlertsNextCursor = if (acknowledgementRefreshStillCurrent) null else latest.cleanupAlertsNextCursor,
                    cleanupAlertsStale = if (acknowledgementRefreshStillCurrent) {
                        refreshedAlerts == null && latest.cleanupAlerts.isNotEmpty()
                    } else latest.cleanupAlertsStale,
                    cleanupAlertTriageLoading = if (triageRefreshVersion == cleanupAlertTriageRequestVersion) false else latest.cleanupAlertTriageLoading,
                    cleanupAlertTriageError = if (triageRefreshVersion == cleanupAlertTriageRequestVersion) triageRefreshFailure else latest.cleanupAlertTriageError,
                    cleanupAlertTriage = if (triageRefreshVersion == cleanupAlertTriageRequestVersion) triage ?: latest.cleanupAlertTriage else latest.cleanupAlertTriage
                )
                refreshCleanupHistory()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(acknowledgingAlertId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    acknowledgingAlertId = null,
                    cleanupAlertActionError = failure.message ?: "Cleanup alert acknowledgement failed."
                )
            }
        }
    }

    fun loadCleanupAlerts(
        acknowledgementFilter: String = mutableState.value.cleanupAlertAckFilter,
        severityFilter: String = mutableState.value.cleanupAlertSeverityFilter,
        fromDate: String? = mutableState.value.cleanupAlertFromDate,
        toDate: String? = mutableState.value.cleanupAlertToDate,
        runStatusFilter: String = mutableState.value.cleanupAlertRunStatusFilter
    ) {
        val previous = mutableState.value
        if (acknowledgementFilter !in setOf("all", "open", "acknowledged") ||
            severityFilter !in setOf("all", "critical", "warning") ||
            runStatusFilter !in setOf("all", "completed", "failed") ||
            (fromDate == null) != (toDate == null)) return
        if (fromDate != null && toDate != null) {
            val start = runCatching { LocalDate.parse(fromDate) }.getOrNull() ?: return
            val end = runCatching { LocalDate.parse(toDate) }.getOrNull() ?: return
            if (start.isAfter(end) || ChronoUnit.DAYS.between(start, end) > 366) return
        }
        val sameFilters = acknowledgementFilter == previous.cleanupAlertAckFilter &&
            severityFilter == previous.cleanupAlertSeverityFilter &&
            fromDate == previous.cleanupAlertFromDate && toDate == previous.cleanupAlertToDate &&
            runStatusFilter == previous.cleanupAlertRunStatusFilter
        if (previous.cleanupAlertsLoading && sameFilters) return

        val cursor = if (sameFilters) previous.cleanupAlertsNextCursor else null
        val requestVersion = ++cleanupAlertsRequestVersion
        mutableState.value = previous.copy(
            cleanupAlertsLoading = true,
            cleanupAlertsError = null,
            cleanupAlertAckFilter = acknowledgementFilter,
            cleanupAlertSeverityFilter = severityFilter,
            cleanupAlertFromDate = fromDate,
            cleanupAlertToDate = toDate,
            cleanupAlertRunStatusFilter = runStatusFilter,
            cleanupAlerts = if (sameFilters) previous.cleanupAlerts else emptyList(),
            cleanupAlertsStale = if (sameFilters) previous.cleanupAlertsStale else false,
            cleanupAlertsNextCursor = if (sameFilters) previous.cleanupAlertsNextCursor else null
        )
        scope.launch {
            try {
                val page = exportRepository.fetchCleanupAlertsPage(
                    50, acknowledgementFilter, severityFilter, fromDate, toDate, runStatusFilter, cursor
                )
                val current = mutableState.value
                if (requestVersion != cleanupAlertsRequestVersion ||
                    current.cleanupAlertAckFilter != acknowledgementFilter ||
                    current.cleanupAlertSeverityFilter != severityFilter ||
                    current.cleanupAlertFromDate != fromDate ||
                    current.cleanupAlertToDate != toDate ||
                    current.cleanupAlertRunStatusFilter != runStatusFilter
                ) {
                    return@launch
                }
                mutableState.value = current.copy(
                    cleanupAlertsLoading = false,
                    cleanupAlertsError = null,
                    cleanupAlerts = if (cursor == null) page.items.distinctBy { it.alertId }
                        else (current.cleanupAlerts + page.items).distinctBy { it.alertId },
                    cleanupAlertsNextCursor = page.nextCursor,
                    cleanupAlertsStale = false
                )
            } catch (cancelled: CancellationException) {
                if (requestVersion == cleanupAlertsRequestVersion) {
                    mutableState.value = mutableState.value.copy(cleanupAlertsLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != cleanupAlertsRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(
                    cleanupAlertsLoading = false,
                    cleanupAlertsError = failure.message ?: "Own Reports cleanup alerts could not be loaded.",
                    cleanupAlertsStale = cursor == null && mutableState.value.cleanupAlerts.isNotEmpty()
                )
            }
        }
    }

    fun loadCleanupWorkerHealth() {
        if (mutableState.value.cleanupHealthLoading) return
        mutableState.value = mutableState.value.copy(cleanupHealthLoading = true, cleanupHealthError = null)
        scope.launch {
            try {
                val health = exportRepository.fetchCleanupWorkerHealth()
                val previousHealth = mutableState.value.cleanupHealth
                val workerRunChanged = previousHealth != null && (
                    previousHealth.lastRunId != health.lastRunId ||
                        previousHealth.lastRunStatus != health.lastRunStatus ||
                        previousHealth.lastRunCompletedAt != health.lastRunCompletedAt ||
                        previousHealth.lastDeletedCount != health.lastDeletedCount ||
                        previousHealth.lastOrphanedCount != health.lastOrphanedCount ||
                        previousHealth.lastPendingExpiredObjectCount != health.lastPendingExpiredObjectCount
                    )
                mutableState.value = mutableState.value.copy(
                    cleanupHealthLoading = false,
                    cleanupHealthError = null,
                    cleanupHealth = health
                )
                if (workerRunChanged) {
                    refreshCleanupHistory()
                    val selectedRunId = mutableState.value.selectedCleanupRunId
                    // Only refresh the detail when the newly reported worker run is the selected run.
                    // Other selected immutable run records remain untouched.
                    if (selectedRunId != null && selectedRunId == health.lastRunId) {
                        openCleanupRun(selectedRunId)
                    }
                }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(cleanupHealthLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    cleanupHealthLoading = false,
                    cleanupHealthError = failure.message ?: "Own Reports cleanup worker health could not be loaded."
                )
            }
        }
    }

    /**
     * Re-reads the newest immutable cleanup audit page after a known cleanup-related
     * mutation/worker run. Existing rows are retained on failure, but the old cursor
     * is discarded because it was issued against a pre-mutation snapshot.
     */
    private fun refreshCleanupHistory() {
        val requestVersion = ++cleanupHistoryRequestVersion
        val previous = mutableState.value
        mutableState.value = previous.copy(
            cleanupHistoryLoading = true,
            cleanupHistoryError = null,
            cleanupHistoryNextCursor = null,
            cleanupHistoryStale = previous.cleanupHistory.isNotEmpty()
        )
        scope.launch {
            try {
                val page = exportRepository.fetchCleanupHistoryPage(50, null)
                if (requestVersion != cleanupHistoryRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(
                    cleanupHistoryLoading = false,
                    cleanupHistoryError = null,
                    cleanupHistory = page.items.distinctBy { it.cleanupId },
                    cleanupHistoryNextCursor = page.nextCursor,
                    cleanupHistoryStale = false
                )
            } catch (cancelled: CancellationException) {
                if (requestVersion == cleanupHistoryRequestVersion) {
                    mutableState.value = mutableState.value.copy(cleanupHistoryLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != cleanupHistoryRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(
                    cleanupHistoryLoading = false,
                    cleanupHistoryError = failure.message ?: "Cleanup history changed, but its latest snapshot could not be refreshed. Retry to reload from the newest page.",
                    cleanupHistoryNextCursor = null,
                    cleanupHistoryStale = mutableState.value.cleanupHistory.isNotEmpty()
                )
            }
        }
    }

    fun loadCleanupHistory() {
        val previous = mutableState.value
        if (previous.cleanupHistoryLoading) return
        val cursor = previous.cleanupHistoryNextCursor
        val requestVersion = cleanupHistoryRequestVersion
        mutableState.value = previous.copy(
            cleanupHistoryLoading = true,
            cleanupHistoryError = null,
            cleanupHistoryStale = if (cursor == null) previous.cleanupHistory.isNotEmpty() else previous.cleanupHistoryStale
        )
        scope.launch {
            try {
                val page = exportRepository.fetchCleanupHistoryPage(50, cursor)
                if (requestVersion != cleanupHistoryRequestVersion) return@launch
                val current = mutableState.value
                mutableState.value = current.copy(
                    cleanupHistoryLoading = false,
                    cleanupHistoryError = null,
                    cleanupHistory = if (cursor == null) page.items.distinctBy { it.cleanupId }
                        else (current.cleanupHistory + page.items).distinctBy { it.cleanupId },
                    cleanupHistoryNextCursor = page.nextCursor,
                    cleanupHistoryStale = false
                )
            } catch (cancelled: CancellationException) {
                if (requestVersion == cleanupHistoryRequestVersion) {
                    mutableState.value = mutableState.value.copy(cleanupHistoryLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != cleanupHistoryRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(
                    cleanupHistoryLoading = false,
                    cleanupHistoryError = failure.message ?: "Own Reports cleanup history could not be loaded.",
                    cleanupHistoryStale = cursor == null && mutableState.value.cleanupHistory.isNotEmpty()
                )
            }
        }
    }

    fun loadDeliveryHistory(exportId: String) {
        if (exportId.isBlank()) return
        val previous = mutableState.value
        val sameExport = previous.selectedDeliveryExportId == exportId
        if (sameExport && previous.deliveryHistoryLoading) return

        val requestVersion = ++deliveryHistoryRequestVersion
        val cursor = if (sameExport) previous.deliveryHistoryNextCursor else null
        mutableState.value = previous.copy(
            deliveryHistoryLoading = true,
            deliveryHistoryError = null,
            selectedDeliveryExportId = exportId,
            deliveryHistory = if (sameExport) previous.deliveryHistory else emptyList(),
            deliveryHistoryNextCursor = if (sameExport) previous.deliveryHistoryNextCursor else null,
            deliveryHistoryStale = cursor == null && sameExport && previous.deliveryHistory.isNotEmpty()
        )
        scope.launch {
            try {
                val page = exportRepository.fetchDeliveryHistoryPage(exportId, 50, cursor)
                val current = mutableState.value
                if (requestVersion != deliveryHistoryRequestVersion ||
                    current.selectedDeliveryExportId != exportId
                ) {
                    return@launch
                }
                mutableState.value = current.copy(
                    deliveryHistoryLoading = false,
                    deliveryHistoryError = null,
                    deliveryHistory = if (cursor == null) page.items.distinctBy { it.deliveryId }
                        else (current.deliveryHistory + page.items).distinctBy { it.deliveryId },
                    deliveryHistoryNextCursor = page.nextCursor,
                    deliveryHistoryStale = false
                )
            } catch (cancelled: CancellationException) {
                if (requestVersion == deliveryHistoryRequestVersion &&
                    mutableState.value.selectedDeliveryExportId == exportId
                ) {
                    mutableState.value = mutableState.value.copy(deliveryHistoryLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != deliveryHistoryRequestVersion ||
                    mutableState.value.selectedDeliveryExportId != exportId
                ) {
                    return@launch
                }
                mutableState.value = mutableState.value.copy(
                    deliveryHistoryLoading = false,
                    deliveryHistoryError = failure.message ?: "Own Reports delivery history could not be loaded.",
                    deliveryHistoryStale = if (cursor == null) mutableState.value.deliveryHistory.isNotEmpty()
                        else mutableState.value.deliveryHistoryStale
                )
            }
        }
    }

    fun loadExportHistory() {
        val previous = mutableState.value
        if (previous.exportHistoryLoading) return
        val cursor = previous.exportHistoryNextCursor
        val requestVersion = exportHistoryRequestVersion
        mutableState.value = previous.copy(
            exportHistoryLoading = true,
            exportHistoryError = null,
            exportHistoryStale = if (cursor == null) previous.exportHistory.isNotEmpty() else previous.exportHistoryStale
        )
        scope.launch {
            try {
                val page = exportRepository.fetchHistoryPage(50, cursor)
                if (requestVersion != exportHistoryRequestVersion) return@launch
                val current = mutableState.value
                mutableState.value = current.copy(
                    exportHistoryLoading = false,
                    exportHistoryError = null,
                    exportHistory = if (cursor == null) page.items.distinctBy { it.exportId }
                        else (current.exportHistory + page.items).distinctBy { it.exportId },
                    exportHistoryNextCursor = page.nextCursor,
                    exportHistoryStale = false
                )
            } catch (cancelled: CancellationException) {
                if (requestVersion == exportHistoryRequestVersion) {
                    mutableState.value = mutableState.value.copy(exportHistoryLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != exportHistoryRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(
                    exportHistoryLoading = false,
                    exportHistoryError = failure.message ?: "Own Reports export history could not be loaded.",
                    exportHistoryStale = if (cursor == null) mutableState.value.exportHistory.isNotEmpty()
                        else mutableState.value.exportHistoryStale
                )
            }
        }
    }

    fun export(reason: String) {
        val currentState = mutableState.value
        if (currentState.loading || currentState.exportLoading) return
        val snapshot = currentState.snapshot ?: return
        val normalizedReason = reason.trim()
        if (normalizedReason.length !in 3..500) {
            mutableState.value = mutableState.value.copy(exportError = "Export reason must be between 3 and 500 characters.")
            return
        }
        val requestVersion = ++exportPreparationRequestVersion
        mutableState.value = mutableState.value.copy(
            exportLoading = true,
            exportError = null,
            exportSuccess = false,
            exportDownloadUrl = null,
            exportAuditId = null
        )
        scope.launch {
            try {
                val audit = exportRepository.createServerExport(
                    requestId = UUID.randomUUID().toString(),
                    fromDate = snapshot.fromDate,
                    toDate = snapshot.toDate,
                    reason = normalizedReason
                )
                val beforeExport = mutableState.value
                // Preserve the immutable server audit even if the displayed report snapshot changed meanwhile.
                exportHistoryRequestVersion += 1
                val stillCurrent = requestVersion == exportPreparationRequestVersion
                mutableState.value = beforeExport.copy(
                    exportLoading = if (stillCurrent) beforeExport.exportLoading else false,
                    exportError = if (stillCurrent) beforeExport.exportError else null,
                    exportSuccess = if (stillCurrent) beforeExport.exportSuccess else false,
                    exportDownloadUrl = if (stillCurrent) beforeExport.exportDownloadUrl else null,
                    exportAuditId = if (stillCurrent) audit.exportId else beforeExport.exportAuditId,
                    exportHistoryLoading = false,
                    exportHistoryError = null,
                    exportHistory = (listOf(audit) + beforeExport.exportHistory).distinctBy { it.exportId },
                    exportHistoryStale = false,
                    selectedDeliveryExportId = if (stillCurrent) audit.exportId else beforeExport.selectedDeliveryExportId,
                    deliveryHistoryLoading = if (stillCurrent) false else beforeExport.deliveryHistoryLoading,
                    deliveryHistoryError = if (stillCurrent) null else beforeExport.deliveryHistoryError,
                    deliveryHistory = if (stillCurrent) emptyList() else beforeExport.deliveryHistory,
                    deliveryHistoryNextCursor = if (stillCurrent) null else beforeExport.deliveryHistoryNextCursor,
                    deliveryHistoryStale = if (stillCurrent) false else beforeExport.deliveryHistoryStale
                )
                if (!stillCurrent) return@launch

                loadDeliveryHistory(audit.exportId)
                val downloadUrl = exportRepository.createSignedDownload(audit.exportId)
                val current = mutableState.value
                if (requestVersion != exportPreparationRequestVersion || current.exportAuditId != audit.exportId) return@launch
                mutableState.value = current.copy(
                    exportLoading = false,
                    exportError = null,
                    exportSuccess = true,
                    exportDownloadUrl = downloadUrl,
                    exportAuditId = audit.exportId
                )
            } catch (cancelled: CancellationException) {
                if (requestVersion == exportPreparationRequestVersion) {
                    mutableState.value = mutableState.value.copy(exportLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != exportPreparationRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(
                    exportLoading = false,
                    exportSuccess = false,
                    exportError = failure.message ?: "Own Reports export preparation failed."
                )
            }
        }
    }

    fun load(fromDate: String, toDate: String) {
        val requestVersion = ++reportSnapshotRequestVersion
        // A new date-range snapshot supersedes report, export-link and delivery requests
        // associated with the previously displayed snapshot.
        exportPreparationRequestVersion += 1
        deliveryHistoryRequestVersion += 1
        mutableState.value = mutableState.value.copy(
            loading = true, error = null,
            exportLoading = false, exportError = null, exportSuccess = false, exportDownloadUrl = null, exportAuditId = null,
            deliveryHistoryLoading = false,
            deliveryHistoryError = null,
            deliveryHistoryNextCursor = null,
            selectedDeliveryExportId = null,
            deliveryHistory = emptyList(),
            deliveryHistoryStale = false
        )
        scope.launch {
            try {
                val snapshot = repository.fetchSnapshot(fromDate, toDate)
                if (requestVersion != reportSnapshotRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(loading = false, error = null, snapshot = snapshot)
            } catch (cancelled: CancellationException) {
                if (requestVersion == reportSnapshotRequestVersion) {
                    mutableState.value = mutableState.value.copy(loading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestVersion != reportSnapshotRequestVersion) return@launch
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    error = failure.message ?: "Own Business report could not be loaded."
                )
            }
        }
    }
}
