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
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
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
                val csv = buildCsv(snapshot)
                val hash = MessageDigest.getInstance("SHA-256")
                    .digest(csv.toByteArray(StandardCharsets.UTF_8))
                    .joinToString("") { "%02x".format(it) }
                val audit = exportRepository.recordExport(
                    requestId = UUID.randomUUID().toString(),
                    reportType = "own_operational_summary",
                    fromDate = snapshot.fromDate,
                    toDate = snapshot.toDate,
                    reason = normalizedReason,
                    contentSha256 = hash,
                    csvRowCount = csv.lineSequence().count()
                )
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

    private fun buildCsv(snapshot: OwnReportsSnapshot): String {
        val rows = mutableListOf<List<String>>()
        rows += listOf("metric", "value", "unit", "period_start", "period_end", "source_or_caveat")
        fun add(metric: String, value: Any, unit: String = "count", note: String = "") {
            rows += listOf(metric, value.toString(), unit, snapshot.fromDate, snapshot.toDate, note)
        }
        add("orders", snapshot.orderCount)
        add("delivered_orders", snapshot.deliveredOrderCount)
        add("cancelled_orders", snapshot.cancelledOrderCount)
        add("stored_order_value", snapshot.storedOrderValue.toPlainString(), "BDT", "Stored order snapshot; not recognized revenue.")
        add("actual_collections", snapshot.actualCollectedAmount.toPlainString(), "BDT", "Actual customer collection ledger.")
        add("business_expenses", snapshot.businessExpenseAmount.toPlainString(), "BDT", "Own business expense ledger.")
        add("actual_delivery_cost", snapshot.actualDeliveryCost.toPlainString(), "BDT", "Actual delivery expense ledger.")
        add("inventory_products", snapshot.inventoryProductCount)
        add("current_stock_units", snapshot.stockUnits)
        add("current_stock_value", snapshot.stockValue.toPlainString(), "BDT", "Current inventory snapshot.")
        add("inventory_movements", snapshot.inventoryMovementCount)
        add("inventory_movement_units_absolute", snapshot.inventoryMovementUnits)
        add("support_tickets", snapshot.supportTicketCount, note = "Server aggregate; no customer PII.")
        add("open_support_tickets", snapshot.openSupportTicketCount, note = "Server aggregate; no customer PII.")
        add("resolved_support_tickets", snapshot.resolvedSupportTicketCount, note = "Server aggregate; no customer PII.")
        add("overdue_support_tickets", snapshot.overdueSupportTicketCount, note = "Server aggregate; no customer PII.")
        add("feedback_records", snapshot.feedbackCount, note = "Server aggregate; no customer PII or free text.")
        add("approved_feedback", snapshot.approvedFeedbackCount)
        add("pending_feedback", snapshot.pendingFeedbackCount)
        add("average_approved_rating", snapshot.averageApprovedRating?.toPlainString() ?: "", "rating_0_to_5")
        add("average_delivery_lead_time_hours", snapshot.averageDeliveryLeadTimeHours?.toPlainString() ?: "", "hours")
        add("delivery_lead_time_sample_count", snapshot.deliveryLeadTimeSampleCount)
        add("orders_with_refund_status", snapshot.ordersWithRefundStatus, note = "Order-level refund flag; not a physical return count.")
        add("return_receipts", snapshot.returnCount)
        add("return_line_items", snapshot.returnItemCount)
        add("returned_units", snapshot.returnedUnits)
        add("pending_qc_units_for_period_returns", snapshot.pendingQcUnitsForPeriodReturns)
        add("qc_reviewed_return_items", snapshot.qcItemCount)
        add("qc_accepted_units", snapshot.acceptedQcUnits)
        add("qc_rejected_units", snapshot.rejectedQcUnits)
        add("actual_refund_records", snapshot.refundCount)
        add("actual_refund_amount", snapshot.actualRefundAmount.toPlainString(), "BDT", "Recorded refund ledger linked to actual collections.")
        add("customer_return_restock_receipts", snapshot.customerReturnRestockReceiptCount)
        add("customer_return_restocked_units", snapshot.customerReturnRestockedUnits)
        add("average_days_since_last_movement", snapshot.averageDaysSinceLastMovement?.toPlainString() ?: "", "days", "Product movement inactivity proxy; not lot age.")
        add("stock_products_without_loaded_movement", snapshot.stockBearingProductsWithoutMovement)
        snapshot.orderStatusCounts.toSortedMap().forEach { (status, count) -> add("order_status_${status}", count) }
        snapshot.supportStatusCounts.toSortedMap().forEach { (status, count) -> add("support_status_${status}", count, note = "Server aggregate; no customer PII.") }
        snapshot.refundStatusCounts.toSortedMap().forEach { (status, count) -> add("refund_status_${status}", count) }
        snapshot.inventoryMovementTypeCounts.toSortedMap().forEach { (type, count) -> add("movement_type_${type}", count) }
        add("generated_at", snapshot.generatedAt, "timestamp")
        add("accounting_boundary", "No profit, recognized revenue or cash balance is calculated.", "note")
        add("privacy_boundary", "Support and feedback are server-aggregated; no customer PII or free text is exported.", "note")
        return rows.joinToString("\n") { row -> row.joinToString(",") { csvCell(it) } } + "\n"
    }

    private fun csvCell(value: String): String {
        val first = value.firstOrNull()
        val safe = if (first != null && first in setOf('=', '+', '-', '@', '\t', '\r')) "'$value" else value
        return "\"${safe.replace("\"", "\"\"")}\""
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
