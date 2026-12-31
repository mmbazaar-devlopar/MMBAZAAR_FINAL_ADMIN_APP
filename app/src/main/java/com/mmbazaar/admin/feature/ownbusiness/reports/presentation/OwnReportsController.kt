package com.mmbazaar.admin.feature.ownbusiness.reports.presentation

import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class OwnReportsState(
    val loading: Boolean = false,
    val snapshot: OwnReportsSnapshot? = null,
    val error: String? = null,
    val exportLoading: Boolean = false,
    val exportError: String? = null,
    val exportCsv: String? = null,
    val exportFileName: String? = null,
    val exportAuditId: String? = null,
    val exportHistoryLoading: Boolean = false,
    val exportHistoryError: String? = null,
    val exportHistory: List<OwnReportsExportAudit> = emptyList()
)

class OwnReportsController(
    private val scope: CoroutineScope,
    private val repository: OwnReportsRepository,
    private val exportRepository: OwnReportsExportRepository
) {
    private val mutableState = MutableStateFlow(OwnReportsState())
    val state: StateFlow<OwnReportsState> = mutableState.asStateFlow()

    fun loadExportHistory() {
        if (mutableState.value.exportHistoryLoading) return
        mutableState.value = mutableState.value.copy(exportHistoryLoading = true, exportHistoryError = null)
        scope.launch {
            try {
                val history = exportRepository.fetchHistory(50)
                mutableState.value = mutableState.value.copy(
                    exportHistoryLoading = false,
                    exportHistoryError = null,
                    exportHistory = history
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(exportHistoryLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    exportHistoryLoading = false,
                    exportHistoryError = failure.message ?: "Own Reports export history could not be loaded."
                )
            }
        }
    }

    fun export(reason: String) {
        val snapshot = mutableState.value.snapshot ?: return
        if (mutableState.value.exportLoading) return
        val normalizedReason = reason.trim()
        if (normalizedReason.length !in 3..500) {
            mutableState.value = mutableState.value.copy(exportError = "Export reason must be between 3 and 500 characters.")
            return
        }
        mutableState.value = mutableState.value.copy(
            exportLoading = true,
            exportError = null,
            exportCsv = null,
            exportFileName = null,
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
                val csv = audit.csvContent
                    ?: throw IllegalStateException("Server-generated Own Reports CSV payload is missing.")
                mutableState.value = mutableState.value.copy(
                    exportLoading = false,
                    exportError = null,
                    exportCsv = csv,
                    exportFileName = "own_reports_${snapshot.fromDate}_${snapshot.toDate}.csv",
                    exportAuditId = audit.exportId
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(exportLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    exportLoading = false,
                    exportError = failure.message ?: "Own Reports export could not be audited."
                )
            }
        }
    }

    fun load(fromDate: String, toDate: String) {
        if (mutableState.value.loading) return
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        scope.launch {
            try {
                val snapshot = repository.fetchSnapshot(fromDate, toDate)
                mutableState.value = OwnReportsState(snapshot = snapshot)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    error = failure.message ?: "Own Business report could not be loaded."
                )
            }
        }
    }
}
