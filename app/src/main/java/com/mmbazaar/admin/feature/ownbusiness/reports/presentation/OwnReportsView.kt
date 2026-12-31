package com.mmbazaar.admin.feature.ownbusiness.reports.presentation

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import com.mmbazaar.admin.R
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsSnapshot
import org.json.JSONObject
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

class OwnReportsView(
    context: Context,
    private val actions: Actions,
    private val showAuditHistory: Boolean = false
) : LinearLayout(context) {

    interface Actions {
        fun onBack()
        fun onLoad(fromDate: String, toDate: String)
        fun onExport(reason: String)
        fun onLoadExportHistory()
        fun onShareExportLink(url: String)
        fun onRefreshExportLink()
        fun onLoadDeliveryHistory(exportId: String)
        fun onLoadCleanupHistory()
        fun onLoadCleanupWorkerHealth()
        fun onLoadCleanupAlerts()
        fun onFilterCleanupAlerts(
            acknowledgementFilter: String, severityFilter: String,
            fromDate: String?, toDate: String?, runStatusFilter: String
        )
        fun onAcknowledgeCleanupAlert(alertId: String, reason: String)
        fun onLoadCleanupAlertTriage()
        fun onOpenCleanupRun(runId: String)
    }

    private var fromDate = LocalDate.now().withDayOfMonth(1)
    private var toDate = LocalDate.now()
    private var invalidPeriod = false
    private val body = LinearLayout(context).apply {
        orientation = VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val scroll = ScrollView(context)
    private var cleanupTriageAnchor: android.view.View? = null
    private var focusCleanupTriageOnNextRender = false
    private val money = NumberFormat.getNumberInstance(Locale("en", "BD")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    init {
        orientation = VERTICAL
        scroll.addView(body)
        addView(scroll, LayoutParams(-1, -1))
    }

    fun loadInitial() = requestLoad()

    fun focusCleanupTriage() {
        focusCleanupTriageOnNextRender = true
        cleanupTriageAnchor?.let { anchor ->
            scroll.post { scroll.smoothScrollTo(0, anchor.top) }
        }
    }

    fun render(state: OwnReportsState) {
        body.removeAllViews()
        body.addView(button(context.getString(R.string.own_reports_back)) { actions.onBack() }, spaced())
        body.addView(text(context.getString(R.string.own_reports_title), 24f, true), spaced())
        body.addView(text(context.getString(R.string.own_reports_description), 13f), spaced())

        val dateRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        dateRow.addView(button(context.getString(R.string.own_reports_choose_from)) {
            chooseDate(fromDate) { selected ->
                fromDate = selected
                requestLoad(state)
            }
        }.apply { isEnabled = !state.loading }, LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(6) })
        dateRow.addView(button(context.getString(R.string.own_reports_choose_to)) {
            chooseDate(toDate) { selected ->
                toDate = selected
                requestLoad(state)
            }
        }.apply { isEnabled = !state.loading }, LayoutParams(0, dp(48), 1f).apply { marginStart = dp(6) })
        body.addView(dateRow, spaced())
        body.addView(text(context.getString(R.string.own_reports_from, fromDate), 12f), spaced(2))
        body.addView(text(context.getString(R.string.own_reports_to, toDate), 12f), spaced())
        body.addView(button(context.getString(R.string.own_reports_refresh)) { requestLoad(state) }.apply { isEnabled = !state.loading }, spaced())
        if (invalidPeriod) body.addView(text(context.getString(R.string.own_reports_invalid_period), 12f, true), spaced())

        state.error?.let { body.addView(card(context.getString(R.string.own_reports_error, reportErrorLabel(it)), warning = true), spaced()) }
        if (state.loading) {
            body.addView(card(context.getString(R.string.own_reports_loading)), spaced())
            return
        }
        val snapshot = state.snapshot
        if (snapshot == null) {
            body.addView(card(context.getString(R.string.own_reports_empty)), spaced())
            return
        }

        body.addView(text(context.getString(R.string.own_reports_period, snapshot.fromDate, snapshot.toDate), 12f, true), spaced())
        body.addView(text(context.getString(R.string.own_reports_generated, snapshot.generatedAt), 11f), spaced())
        metric(context.getString(R.string.own_reports_order_count, snapshot.orderCount))
        metric(context.getString(R.string.own_reports_delivered, snapshot.deliveredOrderCount))
        metric(context.getString(R.string.own_reports_cancelled, snapshot.cancelledOrderCount))
        metric(context.getString(R.string.own_reports_stored_order_value, money.format(snapshot.storedOrderValue)))
        metric(context.getString(R.string.own_reports_collection_count, snapshot.collectionCount))
        metric(context.getString(R.string.own_reports_actual_collected, money.format(snapshot.actualCollectedAmount)))
        metric(context.getString(R.string.own_reports_expense_count, snapshot.expenseCount))
        metric(context.getString(R.string.own_reports_expense_total, money.format(snapshot.businessExpenseAmount)))
        metric(context.getString(R.string.own_reports_delivery_count, snapshot.deliveryExpenseCount))
        metric(context.getString(R.string.own_reports_delivery_total, money.format(snapshot.actualDeliveryCost)))
        metric(context.getString(R.string.own_reports_inventory_products, snapshot.inventoryProductCount))
        metric(context.getString(R.string.own_reports_stock_units, snapshot.stockUnits))
        metric(context.getString(R.string.own_reports_stock_value, money.format(snapshot.stockValue)))
        metric(context.getString(R.string.own_reports_inventory_movement_count, snapshot.inventoryMovementCount))
        metric(context.getString(R.string.own_reports_inventory_movement_units, snapshot.inventoryMovementUnits))

        body.addView(text(context.getString(R.string.own_reports_movement_types), 17f, true), spaced())
        snapshot.inventoryMovementTypeCounts.toSortedMap().forEach { (type, count) ->
            body.addView(text(context.getString(R.string.own_reports_status_row, type.replace('_', ' '), count), 13f), spaced(2))
        }

        body.addView(text(context.getString(R.string.own_reports_support_title), 17f, true), spaced())
        metric(context.getString(R.string.own_reports_support_count, snapshot.supportTicketCount))
        metric(context.getString(R.string.own_reports_support_open, snapshot.openSupportTicketCount))
        metric(context.getString(R.string.own_reports_support_resolved, snapshot.resolvedSupportTicketCount))
        metric(context.getString(R.string.own_reports_support_overdue, snapshot.overdueSupportTicketCount))
        snapshot.supportStatusCounts.toSortedMap().forEach { (status, count) ->
            body.addView(text(context.getString(R.string.own_reports_status_row, status.replace('_', ' '), count), 13f), spaced(2))
        }

        body.addView(text(context.getString(R.string.own_reports_feedback_title), 17f, true), spaced())
        metric(context.getString(R.string.own_reports_feedback_count, snapshot.feedbackCount))
        metric(context.getString(R.string.own_reports_feedback_approved, snapshot.approvedFeedbackCount))
        metric(context.getString(R.string.own_reports_feedback_pending, snapshot.pendingFeedbackCount))
        body.addView(text(
            snapshot.averageApprovedRating?.let { context.getString(R.string.own_reports_feedback_average, it.toPlainString()) }
                ?: context.getString(R.string.own_reports_feedback_no_rating), 12f
        ), spaced())
        body.addView(text(context.getString(R.string.own_reports_privacy_note), 11f), spaced())

        body.addView(text(context.getString(R.string.own_reports_fulfilment_title), 17f, true), spaced())
        body.addView(text(
            snapshot.averageDeliveryLeadTimeHours?.let {
                context.getString(R.string.own_reports_delivery_lead_time, it.toPlainString(), snapshot.deliveryLeadTimeSampleCount)
            } ?: context.getString(R.string.own_reports_no_delivery_sample), 12f
        ), spaced())
        body.addView(text(context.getString(R.string.own_reports_refund_title), 17f, true), spaced())
        metric(context.getString(R.string.own_reports_refund_orders, snapshot.ordersWithRefundStatus))
        snapshot.refundStatusCounts.toSortedMap().forEach { (status, count) ->
            body.addView(text(context.getString(R.string.own_reports_refund_status_row, status.replace('_', ' '), count), 13f), spaced(2))
        }

        body.addView(text(context.getString(R.string.own_reports_returns_title), 17f, true), spaced())
        metric(context.getString(R.string.own_reports_return_count, snapshot.returnCount))
        metric(context.getString(R.string.own_reports_return_items, snapshot.returnItemCount))
        metric(context.getString(R.string.own_reports_returned_units, snapshot.returnedUnits))
        metric(context.getString(R.string.own_reports_pending_qc_units, snapshot.pendingQcUnitsForPeriodReturns))
        metric(context.getString(R.string.own_reports_qc_items, snapshot.qcItemCount))
        metric(context.getString(R.string.own_reports_accepted_qc_units, snapshot.acceptedQcUnits))
        metric(context.getString(R.string.own_reports_rejected_qc_units, snapshot.rejectedQcUnits))
        metric(context.getString(R.string.own_reports_actual_refund_count, snapshot.refundCount))
        metric(context.getString(R.string.own_reports_actual_refund_amount, money.format(snapshot.actualRefundAmount)))
        metric(context.getString(R.string.own_reports_return_restock_receipts, snapshot.customerReturnRestockReceiptCount))
        metric(context.getString(R.string.own_reports_return_restock_units, snapshot.customerReturnRestockedUnits))
        body.addView(text(context.getString(R.string.own_reports_returns_note), 11f), spaced())

        body.addView(text(context.getString(R.string.own_reports_stock_activity_title), 17f, true), spaced())
        body.addView(text(
            snapshot.averageDaysSinceLastMovement?.let {
                context.getString(R.string.own_reports_stock_movement_age, it.toPlainString(), snapshot.stockActivitySampleCount)
            } ?: context.getString(R.string.own_reports_stock_no_activity_sample), 12f
        ), spaced())
        metric(context.getString(R.string.own_reports_stock_no_movement, snapshot.stockBearingProductsWithoutMovement))
        body.addView(text(context.getString(R.string.own_reports_stock_activity_note), 11f), spaced())

        body.addView(text(context.getString(R.string.own_reports_status_breakdown), 17f, true), spaced())
        if (snapshot.orderStatusCounts.isEmpty()) {
            body.addView(text(context.getString(R.string.own_reports_empty), 12f), spaced())
        } else {
            snapshot.orderStatusCounts.toSortedMap().forEach { (status, count) ->
                body.addView(text(context.getString(R.string.own_reports_status_row, statusLabel(status), count), 13f), spaced(2))
            }
        }
        body.addView(text(
            context.getString(
                R.string.own_reports_source_counts,
                snapshot.loadedOrderRows,
                snapshot.loadedExpenseRows,
                snapshot.loadedCollectionRows,
                snapshot.loadedDeliveryExpenseRows,
                snapshot.loadedInventoryMovementRows
            ), 11f
        ), spaced())
        if (snapshot.truncatedSources.isNotEmpty()) {
            body.addView(card(
                context.getString(R.string.own_reports_truncated, snapshot.truncatedSources.map(::sourceLabel).joinToString()),
                warning = true
            ), spaced())
        }
        body.addView(text(context.getString(R.string.own_reports_methodology), 17f, true), spaced())
        body.addView(card(context.getString(R.string.own_reports_methodology_note)), spaced())
        state.exportError?.let { body.addView(card(context.getString(R.string.own_reports_export_error, it), warning = true), spaced()) }
        if (state.exportSuccess) body.addView(card(context.getString(R.string.own_reports_export_success)), spaced())
        state.exportAuditId?.let { body.addView(card(context.getString(R.string.own_reports_export_audit_recorded, it)), spaced()) }
        state.exportDownloadUrl?.let { url ->
            body.addView(button(context.getString(R.string.own_reports_share_download_link)) {
                actions.onShareExportLink(url)
            }, spaced())
            body.addView(text(context.getString(R.string.own_reports_signed_url_expiry), 11f), spaced())
        }
        if (state.exportAuditId != null) {
            body.addView(button(context.getString(R.string.own_reports_refresh_download_link)) {
                actions.onRefreshExportLink()
            }.apply { isEnabled = !state.exportLoading }, spaced())
        }
        body.addView(button(
            if (state.exportLoading) context.getString(R.string.own_reports_export_loading)
            else context.getString(R.string.own_reports_export_csv)
        ) { showExportReasonDialog() }.apply { isEnabled = !state.exportLoading }, spaced())
        body.addView(text(context.getString(R.string.own_reports_server_export_note), 11f), spaced())

        if (showAuditHistory) {
            body.addView(text(context.getString(R.string.own_reports_export_history_title), 17f, true), spaced())
            body.addView(button(context.getString(R.string.own_reports_export_history_load)) {
                actions.onLoadExportHistory()
            }.apply { isEnabled = !state.exportHistoryLoading }, spaced())
            if (state.exportHistoryLoading) {
                val message = if (state.exportHistory.isEmpty()) {
                    R.string.own_reports_export_history_loading
                } else {
                    R.string.own_reports_export_history_refreshing
                }
                body.addView(text(context.getString(message), 12f, true), spaced(2))
            }
            state.exportHistoryError?.let {
                body.addView(card(context.getString(R.string.own_reports_export_history_load_failed, it), warning = true), spaced())
                body.addView(button(context.getString(R.string.own_reports_export_history_retry)) {
                    actions.onLoadExportHistory()
                }.apply { isEnabled = !state.exportHistoryLoading }, spaced())
            }
            if (state.exportHistoryStale) {
                body.addView(card(context.getString(R.string.own_reports_export_history_stale), warning = true), spaced())
            }
            if (!state.exportHistoryLoading && state.exportHistoryError == null && state.exportHistory.isEmpty()) {
                body.addView(text(context.getString(R.string.own_reports_export_history_empty), 12f), spaced())
            }
            if (state.exportHistoryNextCursor != null) {
                body.addView(button(context.getString(R.string.own_reports_history_load_more)) {
                    actions.onLoadExportHistory()
                }.apply { isEnabled = !state.exportHistoryLoading }, spaced())
            }
            state.exportHistory.forEach { event ->
                body.addView(card(
                    context.getString(
                        R.string.own_reports_export_history_entry,
                        reportTypeLabel(event.reportType),
                        formatAuditTimestamp(event.fromDate),
                        formatAuditTimestamp(event.toDate),
                        event.csvRowCount,
                        event.actorId.takeLast(8),
                        formatAuditTimestamp(event.createdAt)
                    ) + "\n" +
                        context.getString(R.string.own_reports_export_history_reason, event.reason) + "\n" +
                        context.getString(R.string.own_reports_export_history_hash, event.contentSha256.take(12))
                ), spaced())
                body.addView(button(context.getString(R.string.own_reports_delivery_history_load)) {
                    actions.onLoadDeliveryHistory(event.exportId)
                }.apply {
                    // Permit switching to another export while the previous export's page is loading.
                    isEnabled = !state.deliveryHistoryLoading || state.selectedDeliveryExportId != event.exportId
                }, spaced())
            }
            if (state.selectedDeliveryExportId != null) {
                body.addView(text(context.getString(R.string.own_reports_delivery_history_for_export, state.selectedDeliveryExportId), 15f, true), spaced())
                if (state.deliveryHistoryLoading) {
                    val message = if (state.deliveryHistory.isEmpty()) {
                        R.string.own_reports_delivery_history_loading
                    } else {
                        R.string.own_reports_delivery_history_refreshing
                    }
                    body.addView(text(context.getString(message), 12f, true), spaced(2))
                }
                state.deliveryHistoryError?.let {
                    body.addView(card(context.getString(R.string.own_reports_delivery_history_load_failed, it), warning = true), spaced())
                    body.addView(button(context.getString(R.string.own_reports_delivery_history_retry)) {
                        state.selectedDeliveryExportId?.let(actions::onLoadDeliveryHistory)
                    }.apply { isEnabled = !state.deliveryHistoryLoading && !state.selectedDeliveryExportId.isNullOrBlank() }, spaced())
                }
                if (state.deliveryHistoryStale) {
                    body.addView(card(context.getString(R.string.own_reports_delivery_history_stale), warning = true), spaced())
                }
                if (!state.deliveryHistoryLoading && state.deliveryHistoryError == null && state.deliveryHistory.isEmpty()) {
                    body.addView(text(context.getString(R.string.own_reports_delivery_history_empty), 12f), spaced())
                }
                if (state.deliveryHistoryNextCursor != null) {
                    body.addView(button(context.getString(R.string.own_reports_history_load_more)) {
                        state.selectedDeliveryExportId?.let(actions::onLoadDeliveryHistory)
                    }.apply { isEnabled = !state.deliveryHistoryLoading }, spaced())
                }
                state.deliveryHistory.forEach { delivery ->
                    body.addView(card(
                        context.getString(
                            R.string.own_reports_delivery_history_entry,
                            deliverySourceLabel(delivery.source),
                            deliveryStatusLabel(delivery.status),
                            delivery.objectPath,
                            delivery.actorId.takeLast(8),
                            formatAuditTimestamp(delivery.createdAt),
                            formatAuditTimestamp(delivery.expiresAt),
                            delivery.contentSha256.take(12)
                        )
                    ), spaced())
                }
            }
            body.addView(text(context.getString(R.string.own_reports_cleanup_worker_title), 15f, true), spaced())
            body.addView(button(context.getString(R.string.own_reports_cleanup_worker_refresh)) {
                actions.onLoadCleanupWorkerHealth()
            }.apply { isEnabled = !state.cleanupHealthLoading }, spaced())
            if (state.cleanupHealthLoading) {
                body.addView(card(context.getString(R.string.own_reports_cleanup_worker_loading)), spaced())
            }
            state.cleanupHealthError?.let {
                body.addView(card(context.getString(R.string.own_reports_export_error, it), warning = true), spaced())
            }
            state.cleanupHealth?.let { health ->
                body.addView(card(
                    context.getString(R.string.own_reports_cleanup_worker_status, cleanupHealthStatusLabel(health.healthStatus)) + "\n" +
                        context.getString(R.string.own_reports_cleanup_worker_schedule, health.schedule ?: "not found", health.scheduleActive) + "\n" +
                        context.getString(R.string.own_reports_cleanup_worker_last_run, health.lastRunStatus?.let(::cleanupRunStatusLabel) ?: context.getString(R.string.own_reports_cleanup_run_status_unknown, "none"), health.lastRunCompletedAt?.let(::formatAuditTimestamp) ?: "—") + "\n" +
                        context.getString(R.string.own_reports_cleanup_worker_last_counts, health.lastDeletedCount, health.lastOrphanedCount, health.lastPendingExpiredObjectCount) + "\n" +
                        context.getString(R.string.own_reports_cleanup_worker_current_pending, health.currentPendingExpiredObjectCount) + "\n" +
                        context.getString(R.string.own_reports_cleanup_worker_success, health.lastSuccessAt?.let(::formatAuditTimestamp) ?: "—") + "\n" +
                        context.getString(R.string.own_reports_cleanup_worker_failure, health.lastFailureAt?.let(::formatAuditTimestamp) ?: "—") +
                        (health.lastErrorMessage?.let { "\n" + context.getString(R.string.own_reports_cleanup_worker_error, health.lastErrorCode ?: "unknown", it) } ?: ""),
                    warning = health.healthStatus in setOf("failed", "stale", "never_run") || !health.scheduleActive
                ), spaced())
            }
            val triageAnchor = text(context.getString(R.string.own_reports_cleanup_triage_title), 15f, true)
            cleanupTriageAnchor = triageAnchor
            body.addView(triageAnchor, spaced())
            body.addView(button(context.getString(R.string.own_reports_cleanup_triage_refresh)) {
                actions.onLoadCleanupAlertTriage()
            }.apply { isEnabled = !state.cleanupAlertTriageLoading }, spaced())
            if (state.cleanupAlertTriageLoading) {
                body.addView(card(context.getString(R.string.own_reports_cleanup_triage_loading)), spaced())
            }
            state.cleanupAlertTriageError?.let {
                body.addView(card(context.getString(R.string.own_reports_export_error, it), warning = true), spaced())
            }
            state.cleanupAlertTriage?.let { triage ->
                body.addView(card(
                    context.getString(
                        R.string.own_reports_cleanup_triage_counts,
                        triage.totalAlerts,
                        triage.unacknowledgedAlerts,
                        triage.acknowledgedAlerts,
                        triage.criticalUnacknowledged,
                        triage.warningUnacknowledged
                    ) + "\n" +
                        context.getString(R.string.own_reports_cleanup_triage_by_type, cleanupAlertTypeSummary(triage.unacknowledgedByType))
                ), spaced())
                triage.latestUnacknowledgedRunId?.let { runId ->
                    body.addView(button(context.getString(R.string.own_reports_cleanup_triage_open_latest_run)) {
                        actions.onOpenCleanupRun(runId)
                    }.apply {
                        isEnabled = !state.cleanupRunLoading || state.selectedCleanupRunId != runId
                    }, spaced())
                }
            }
            if (state.cleanupRunLoading) {
                body.addView(card(context.getString(R.string.own_reports_cleanup_run_loading)), spaced())
            }
            state.cleanupRunError?.let {
                body.addView(card(context.getString(R.string.own_reports_export_error, it), warning = true), spaced())
            }
            state.selectedCleanupRun?.let { run ->
                body.addView(card(
                    context.getString(
                        R.string.own_reports_cleanup_run_details,
                        run.runId,
                        cleanupRunStatusLabel(run.status),
                        cleanupRunSourceLabel(run.runSource),
                        formatAuditTimestamp(run.startedAt),
                        formatAuditTimestamp(run.completedAt),
                        run.deletedCount,
                        run.orphanedCount,
                        run.pendingExpiredObjectCount,
                        run.errorCode ?: "—",
                        run.errorMessage ?: "—"
                    ),
                    warning = run.status == "failed"
                ), spaced())
            }
            body.addView(text(context.getString(R.string.own_reports_cleanup_alerts_title), 15f, true), spaced())
            body.addView(button(context.getString(R.string.own_reports_cleanup_alerts_load)) {
                actions.onLoadCleanupAlerts()
            }.apply { isEnabled = !state.cleanupAlertsLoading }, spaced())

            body.addView(text(context.getString(R.string.own_reports_cleanup_alert_ack_filter), 12f, true), spaced(2))
            val acknowledgementFilters = LinearLayout(context).apply { orientation = HORIZONTAL }
            listOf(
                "all" to R.string.own_reports_filter_all,
                "open" to R.string.own_reports_filter_open,
                "acknowledged" to R.string.own_reports_filter_acknowledged
            ).forEach { (filter, labelId) ->
                acknowledgementFilters.addView(button(context.getString(labelId)) {
                    actions.onFilterCleanupAlerts(filter, state.cleanupAlertSeverityFilter,
                        state.cleanupAlertFromDate, state.cleanupAlertToDate, state.cleanupAlertRunStatusFilter)
                }.apply { isEnabled = filter != state.cleanupAlertAckFilter },
                    LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(4) })
            }
            body.addView(acknowledgementFilters, spaced())
            body.addView(text(context.getString(R.string.own_reports_cleanup_alert_severity_filter), 12f, true), spaced(2))
            val severityFilters = LinearLayout(context).apply { orientation = HORIZONTAL }
            listOf(
                "all" to R.string.own_reports_filter_all,
                "critical" to R.string.own_reports_filter_critical,
                "warning" to R.string.own_reports_filter_warning
            ).forEach { (filter, labelId) ->
                severityFilters.addView(button(context.getString(labelId)) {
                    actions.onFilterCleanupAlerts(state.cleanupAlertAckFilter, filter,
                        state.cleanupAlertFromDate, state.cleanupAlertToDate, state.cleanupAlertRunStatusFilter)
                }.apply { isEnabled = filter != state.cleanupAlertSeverityFilter },
                    LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(4) })
            }
            body.addView(severityFilters, spaced())

            val alertFromDate = state.cleanupAlertFromDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val alertToDate = state.cleanupAlertToDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val alertDateRow = LinearLayout(context).apply { orientation = HORIZONTAL }
            alertDateRow.addView(button(
                context.getString(R.string.own_reports_cleanup_alert_from_date, state.cleanupAlertFromDate ?: context.getString(R.string.own_reports_filter_all))
            ) {
                chooseDate(alertFromDate ?: LocalDate.now()) { selected ->
                    if (alertToDate != null && selected.isAfter(alertToDate)) {
                        Toast.makeText(context, context.getString(R.string.own_reports_cleanup_alert_invalid_dates), Toast.LENGTH_LONG).show()
                    } else {
                        actions.onFilterCleanupAlerts(
                            state.cleanupAlertAckFilter, state.cleanupAlertSeverityFilter,
                            selected.toString(), state.cleanupAlertToDate, state.cleanupAlertRunStatusFilter
                        )
                    }
                }
            }, LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(4) })
            alertDateRow.addView(button(
                context.getString(R.string.own_reports_cleanup_alert_to_date, state.cleanupAlertToDate ?: context.getString(R.string.own_reports_filter_all))
            ) {
                chooseDate(alertToDate ?: LocalDate.now()) { selected ->
                    if (alertFromDate != null && selected.isBefore(alertFromDate)) {
                        Toast.makeText(context, context.getString(R.string.own_reports_cleanup_alert_invalid_dates), Toast.LENGTH_LONG).show()
                    } else {
                        actions.onFilterCleanupAlerts(
                            state.cleanupAlertAckFilter, state.cleanupAlertSeverityFilter,
                            state.cleanupAlertFromDate, selected.toString(), state.cleanupAlertRunStatusFilter
                        )
                    }
                }
            }, LayoutParams(0, dp(44), 1f).apply { marginStart = dp(4) })
            body.addView(alertDateRow, spaced())
            body.addView(button(context.getString(R.string.own_reports_cleanup_alert_clear_dates)) {
                actions.onFilterCleanupAlerts(
                    state.cleanupAlertAckFilter, state.cleanupAlertSeverityFilter,
                    null, null, state.cleanupAlertRunStatusFilter
                )
            }, spaced(2))
            body.addView(text(context.getString(R.string.own_reports_cleanup_alert_run_status_filter), 12f, true), spaced(2))
            val runStatusFilters = LinearLayout(context).apply { orientation = HORIZONTAL }
            listOf(
                "all" to R.string.own_reports_filter_all,
                "completed" to R.string.own_reports_filter_completed,
                "failed" to R.string.own_reports_filter_failed
            ).forEach { (filter, labelId) ->
                runStatusFilters.addView(button(context.getString(labelId)) {
                    actions.onFilterCleanupAlerts(
                        state.cleanupAlertAckFilter, state.cleanupAlertSeverityFilter,
                        state.cleanupAlertFromDate, state.cleanupAlertToDate, filter
                    )
                }.apply { isEnabled = filter != state.cleanupAlertRunStatusFilter },
                    LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(4) })
            }
            body.addView(runStatusFilters, spaced())
            if (state.cleanupAlertsLoading) {
                body.addView(card(
                    context.getString(
                        R.string.own_reports_cleanup_alerts_loading_for_filter,
                        cleanupAcknowledgementFilterLabel(state.cleanupAlertAckFilter),
                        cleanupSeverityFilterLabel(state.cleanupAlertSeverityFilter)
                    )
                ), spaced())
            }
            if (state.cleanupAlertsStale) {
                body.addView(card(context.getString(R.string.own_reports_cleanup_alerts_stale), warning = true), spaced())
            }
            state.cleanupAlertsError?.let {
                body.addView(card(context.getString(R.string.own_reports_export_error, it), warning = true), spaced())
                body.addView(button(context.getString(R.string.own_reports_cleanup_alerts_retry)) {
                    actions.onLoadCleanupAlerts()
                }.apply { isEnabled = !state.cleanupAlertsLoading }, spaced())
            }
            if (!state.cleanupAlertsLoading && state.cleanupAlerts.isEmpty()) {
                body.addView(text(
                    cleanupAlertEmptyLabel(state.cleanupAlertAckFilter, state.cleanupAlertSeverityFilter),
                    12f
                ), spaced())
            }
            state.cleanupAlertActionError?.let {
                body.addView(card(context.getString(R.string.own_reports_export_error, it), warning = true), spaced())
            }
            state.cleanupAlertActionNotice?.let {
                body.addView(card(context.getString(R.string.own_reports_cleanup_alert_ack_saved), warning = false), spaced())
            }
            state.cleanupAlerts.forEach { alert ->
                body.addView(card(
                    context.getString(
                        R.string.own_reports_cleanup_alert_entry,
                        cleanupAlertSeverityLabel(alert.severity),
                        cleanupAlertTypeLabel(alert.alertType),
                        alert.runId ?: "—",
                        formatAuditTimestamp(alert.createdAt),
                        cleanupAlertDetailsLabel(alert.details)
                    ) + "\n" + context.getString(
                        R.string.own_reports_cleanup_alert_ack_count,
                        alert.acknowledgementCount
                    ) + (alert.latestAcknowledgement?.let {
                        "\n" + context.getString(
                            R.string.own_reports_cleanup_alert_ack_latest,
                            it.actorId.takeLast(8),
                            formatAuditTimestamp(it.createdAt),
                            it.reason
                        )
                    } ?: ""),
                    warning = alert.severity == "critical"
                ), spaced())
                body.addView(button(
                    if (state.acknowledgingAlertId == alert.alertId) {
                        context.getString(R.string.own_reports_cleanup_alert_ack_loading)
                    } else {
                        context.getString(R.string.own_reports_cleanup_alert_acknowledge)
                    }
                ) { showCleanupAlertAcknowledgementDialog(alert.alertId) }.apply {
                    isEnabled = state.acknowledgingAlertId == null
                }, spaced())
                alert.runId?.let { runId ->
                    body.addView(button(context.getString(R.string.own_reports_cleanup_alert_open_run)) {
                        actions.onOpenCleanupRun(runId)
                    }.apply {
                        isEnabled = !state.cleanupRunLoading || state.selectedCleanupRunId != runId
                    }, spaced())
                }
            }
            if (state.cleanupAlertsNextCursor != null) {
                body.addView(button(context.getString(R.string.own_reports_history_load_more)) {
                    actions.onLoadCleanupAlerts()
                }.apply { isEnabled = !state.cleanupAlertsLoading }, spaced())
            }
            body.addView(text(context.getString(R.string.own_reports_cleanup_history_title), 15f, true), spaced())
            body.addView(button(context.getString(R.string.own_reports_cleanup_history_load)) {
                actions.onLoadCleanupHistory()
            }.apply { isEnabled = !state.cleanupHistoryLoading }, spaced())
            if (state.cleanupHistoryLoading) {
                val message = if (state.cleanupHistory.isEmpty()) {
                    R.string.own_reports_cleanup_history_loading
                } else {
                    R.string.own_reports_cleanup_history_refreshing
                }
                body.addView(text(context.getString(message), 12f, true), spaced(2))
            }
            state.cleanupHistoryError?.let {
                body.addView(card(context.getString(R.string.own_reports_cleanup_history_load_failed, it), warning = true), spaced())
                body.addView(button(context.getString(R.string.own_reports_cleanup_history_retry)) {
                    actions.onLoadCleanupHistory()
                }.apply { isEnabled = !state.cleanupHistoryLoading }, spaced())
            }
            if (state.cleanupHistoryStale) {
                body.addView(card(context.getString(R.string.own_reports_cleanup_history_stale), warning = true), spaced())
            }
            if (!state.cleanupHistoryLoading && state.cleanupHistoryError == null && state.cleanupHistory.isEmpty()) {
                body.addView(text(context.getString(R.string.own_reports_cleanup_history_empty), 12f), spaced())
            }
            if (state.cleanupHistoryNextCursor != null) {
                body.addView(button(context.getString(R.string.own_reports_history_load_more)) {
                    actions.onLoadCleanupHistory()
                }.apply { isEnabled = !state.cleanupHistoryLoading }, spaced())
            }
            state.cleanupHistory.forEach { cleanup ->
                body.addView(card(
                    context.getString(
                        R.string.own_reports_cleanup_history_entry,
                        cleanupReasonLabel(cleanup.cleanupReason),
                        cleanupOutcomeLabel(cleanup.outcome),
                        cleanup.objectPath,
                        formatAuditTimestamp(cleanup.cleanedAt),
                        formatAuditTimestamp(cleanup.latestDeliveryExpiry),
                        cleanup.contentSha256.take(12)
                    )
                ), spaced())
            }
        }
        if (focusCleanupTriageOnNextRender) {
            focusCleanupTriageOnNextRender = false
            cleanupTriageAnchor?.let { anchor -> scroll.post { scroll.smoothScrollTo(0, anchor.top) } }
        }
    }

    private fun metric(value: String) {
        body.addView(card(value), spaced(4))
    }

    private fun showCleanupAlertAcknowledgementDialog(alertId: String) {
        val form = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(18), dp(8), dp(18), 0)
        }
        val label = text(context.getString(R.string.own_reports_cleanup_alert_ack_reason_label), 13f, true)
        val reasonInput = EditText(context).apply {
            hint = context.getString(R.string.own_reports_cleanup_alert_ack_reason_hint)
            setSingleLine(false)
            minLines = 3
            maxLines = 5
            gravity = Gravity.TOP or Gravity.START
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val counter = text(context.getString(R.string.own_reports_cleanup_alert_ack_reason_counter, 0, 500), 11f)
        form.addView(label, LayoutParams(-1, LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) })
        form.addView(reasonInput, LayoutParams(-1, LayoutParams.WRAP_CONTENT))
        form.addView(counter, LayoutParams(-1, LayoutParams.WRAP_CONTENT))
        reasonInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                counter.text = context.getString(
                    R.string.own_reports_cleanup_alert_ack_reason_counter,
                    s?.length ?: 0,
                    500
                )
                reasonInput.error = null
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_reports_cleanup_alert_ack_title))
            .setView(form)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_reports_cleanup_alert_acknowledge), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = reasonInput.text.toString().trim()
                if (reason.length !in 3..500) {
                    reasonInput.error = context.getString(R.string.own_reports_cleanup_alert_ack_reason_required)
                    reasonInput.requestFocus()
                } else {
                    actions.onAcknowledgeCleanupAlert(alertId, reason)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun showExportReasonDialog() {
        val reasonInput = EditText(context).apply {
            hint = context.getString(R.string.own_reports_export_reason_hint)
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            filters = arrayOf(InputFilter.LengthFilter(500))
            setSingleLine(false)
            minLines = 3
            maxLines = 5
        }
        val counter = text(context.getString(R.string.own_reports_export_reason_counter, 0, 500), 11f)
        val dialogContent = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(text(context.getString(R.string.own_reports_export_reason_label), 12f, true), spaced(2))
            addView(reasonInput, LayoutParams(-1, -2))
            addView(counter, spaced(1))
        }
        reasonInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val length = s?.length ?: 0
                counter.text = context.getString(R.string.own_reports_export_reason_counter, length, 500)
                counter.setTextColor(
                    if (length in 3..500) 0xff64748b.toInt() else 0xffb45309.toInt()
                )
                if (length in 3..500) reasonInput.error = null
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_reports_export_reason_title))
            .setView(dialogContent)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_reports_export_csv), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = reasonInput.text.toString().trim()
                if (reason.length !in 3..500) {
                    reasonInput.error = context.getString(R.string.own_reports_export_reason_required)
                    reasonInput.requestFocus()
                } else {
                    actions.onExport(reason)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun requestLoad(state: OwnReportsState? = null) {
        invalidPeriod = fromDate.isAfter(toDate)
        if (invalidPeriod) {
            state?.let(::render)
            return
        }
        actions.onLoad(fromDate.toString(), toDate.toString())
    }

    private fun chooseDate(current: LocalDate, onSelected: (LocalDate) -> Unit) {
        DatePickerDialog(
            context,
            { _, year, month, day -> onSelected(LocalDate.of(year, month + 1, day)) },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth
        ).show()
    }


    private fun reportErrorLabel(value: String): String = when (value) {
        "Own Business report could not be loaded." -> context.getString(R.string.own_reports_load_error)
        "Report start date must not be after end date." -> context.getString(R.string.own_reports_invalid_period)
        else -> value
    }

    private fun sourceLabel(value: String): String = when (value) {
        "orders" -> context.getString(R.string.own_reports_source_orders)
        "expenses" -> context.getString(R.string.own_reports_source_expenses)
        "collections" -> context.getString(R.string.own_reports_source_collections)
        "delivery_expenses" -> context.getString(R.string.own_reports_source_delivery)
        "inventory_movements" -> context.getString(R.string.own_reports_source_movements)
        "support_tickets" -> context.getString(R.string.own_reports_source_tickets)
        "feedback" -> context.getString(R.string.own_reports_source_feedback)
        else -> value
    }

    private fun statusLabel(value: String): String = when (value) {
        "pending" -> context.getString(R.string.own_reports_status_pending)
        "confirmed" -> context.getString(R.string.own_reports_status_confirmed)
        "processing" -> context.getString(R.string.own_reports_status_processing)
        "delivered" -> context.getString(R.string.own_reports_status_delivered)
        "cancelled", "canceled" -> context.getString(R.string.own_reports_status_cancelled)
        "refunded" -> context.getString(R.string.own_reports_status_refunded)
        else -> context.getString(R.string.own_reports_status_unknown, value)
    }




    private fun cleanupAcknowledgementFilterLabel(value: String): String = when (value) {
        "open" -> context.getString(R.string.own_reports_filter_open)
        "acknowledged" -> context.getString(R.string.own_reports_filter_acknowledged)
        else -> context.getString(R.string.own_reports_filter_all)
    }

    private fun cleanupSeverityFilterLabel(value: String): String = when (value) {
        "critical" -> context.getString(R.string.own_reports_filter_critical)
        "warning" -> context.getString(R.string.own_reports_filter_warning)
        else -> context.getString(R.string.own_reports_filter_all)
    }

    private fun cleanupAlertEmptyLabel(acknowledgement: String, severity: String): String =
        if (acknowledgement == "all" && severity == "all") {
            context.getString(R.string.own_reports_cleanup_alerts_empty)
        } else {
            context.getString(
                R.string.own_reports_cleanup_alerts_filtered_empty,
                cleanupAcknowledgementFilterLabel(acknowledgement),
                cleanupSeverityFilterLabel(severity)
            )
        }

    private fun cleanupAlertTypeSummary(counts: Map<String, Int>): String =
        counts.entries.sortedBy { it.key }.joinToString(" • ") { (type, count) ->
            "${cleanupAlertTypeLabel(type)}: $count"
        }.ifBlank { context.getString(R.string.own_reports_cleanup_alerts_empty) }

    private fun formatAuditTimestamp(raw: String): String {
        if (raw.isBlank()) return raw
        val locale = Locale.getDefault()
        val displayFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", locale)
            .withZone(ZoneId.systemDefault())
        val instant = try {
            Instant.parse(raw)
        } catch (_: DateTimeParseException) {
            try {
                OffsetDateTime.parse(raw).toInstant()
            } catch (_: DateTimeParseException) {
                try {
                    LocalDateTime.parse(raw).atZone(ZoneId.systemDefault()).toInstant()
                } catch (_: DateTimeParseException) {
                    null
                }
            }
        }
        if (instant != null) return displayFormatter.format(instant)
        return try {
            LocalDate.parse(raw).format(DateTimeFormatter.ofPattern("dd MMM yyyy", locale))
        } catch (_: DateTimeParseException) {
            raw
        }
    }

    private fun cleanupAlertDetailsLabel(raw: String): String {
        if (raw.isBlank()) return context.getString(R.string.own_reports_cleanup_details_unavailable)
        return try {
            val details = JSONObject(raw)
            val parts = buildList {
                details.optString("reason").takeIf(String::isNotBlank)?.let {
                    val reasonLabel = when (it) {
                        "expired_delivery", "orphaned_upload" -> cleanupReasonLabel(it)
                        else -> it
                    }
                    add(context.getString(R.string.own_reports_cleanup_details_reason, reasonLabel))
                }
                if (details.has("pending_expired_objects")) {
                    add(context.getString(
                        R.string.own_reports_cleanup_details_pending,
                        details.optInt("pending_expired_objects")
                    ))
                }
                details.optString("error_code").takeIf(String::isNotBlank)?.let { code ->
                    val message = details.optString("error_message").takeIf(String::isNotBlank)
                    add(context.getString(
                        R.string.own_reports_cleanup_details_error,
                        code,
                        message ?: context.getString(R.string.own_reports_cleanup_details_no_error_message)
                    ))
                }
                details.optString("last_completed_at").takeIf(String::isNotBlank)?.let {
                    add(context.getString(R.string.own_reports_cleanup_details_last_completed, formatAuditTimestamp(it)))
                }
            }
            if (parts.isEmpty()) {
                context.getString(R.string.own_reports_cleanup_details_unknown, raw.take(600))
            } else {
                parts.joinToString(" • ")
            }
        } catch (_: Exception) {
            context.getString(R.string.own_reports_cleanup_details_unknown, raw.take(600))
        }
    }

    private fun cleanupHealthStatusLabel(value: String): String = when (value) {
        "healthy" -> context.getString(R.string.own_reports_cleanup_health_healthy)
        "stale" -> context.getString(R.string.own_reports_cleanup_health_stale)
        "failed" -> context.getString(R.string.own_reports_cleanup_health_failed)
        "never_run" -> context.getString(R.string.own_reports_cleanup_health_never_run)
        else -> context.getString(R.string.own_reports_cleanup_health_unknown, value)
    }

    private fun cleanupAlertSeverityLabel(value: String): String = when (value) {
        "critical" -> context.getString(R.string.own_reports_cleanup_severity_critical)
        "warning" -> context.getString(R.string.own_reports_cleanup_severity_warning)
        else -> context.getString(R.string.own_reports_cleanup_severity_unknown, value)
    }

    private fun cleanupAlertTypeLabel(value: String): String = when (value) {
        "cleanup_failed" -> context.getString(R.string.own_reports_cleanup_alert_type_failed)
        "cleanup_stale" -> context.getString(R.string.own_reports_cleanup_alert_type_stale)
        else -> context.getString(R.string.own_reports_cleanup_alert_type_unknown, value)
    }

    private fun cleanupRunStatusLabel(value: String): String = when (value) {
        "completed" -> context.getString(R.string.own_reports_cleanup_run_status_completed)
        "failed" -> context.getString(R.string.own_reports_cleanup_run_status_failed)
        else -> context.getString(R.string.own_reports_cleanup_run_status_unknown, value)
    }

    private fun reportTypeLabel(value: String): String = when (value) {
        "own_operational_summary" -> context.getString(R.string.own_reports_export_type_operational_summary)
        else -> context.getString(R.string.own_reports_export_type_unknown, value)
    }

    private fun cleanupReasonLabel(value: String): String = when (value) {
        "expired_delivery" -> context.getString(R.string.own_reports_cleanup_reason_expired_delivery)
        "orphaned_upload" -> context.getString(R.string.own_reports_cleanup_reason_orphaned_upload)
        else -> context.getString(R.string.own_reports_cleanup_reason_unknown, value)
    }

    private fun cleanupOutcomeLabel(value: String): String = when (value) {
        "deleted" -> context.getString(R.string.own_reports_cleanup_outcome_deleted)
        else -> context.getString(R.string.own_reports_cleanup_outcome_unknown, value)
    }

    private fun deliverySourceLabel(value: String): String = when (value) {
        "signed_url" -> context.getString(R.string.own_reports_delivery_source_signed_url)
        else -> context.getString(R.string.own_reports_delivery_source_unknown, value)
    }

    private fun deliveryStatusLabel(value: String): String = when (value) {
        "active" -> context.getString(R.string.own_reports_delivery_status_active)
        "expired" -> context.getString(R.string.own_reports_delivery_status_expired)
        else -> context.getString(R.string.own_reports_delivery_status_unknown, value)
    }

    private fun cleanupRunSourceLabel(value: String): String = when (value) {
        "scheduled" -> context.getString(R.string.own_reports_cleanup_run_source_scheduled)
        "service_role" -> context.getString(R.string.own_reports_cleanup_run_source_service_role)
        else -> context.getString(R.string.own_reports_cleanup_run_source_unknown, value)
    }

    private fun text(value: String, size: Float, bold: Boolean = false) = TextView(context).apply {
        text = value
        textSize = size
        setTextColor(0xff202938.toInt())
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(3), 0, dp(3))
    }

    private fun card(value: String, warning: Boolean = false) = TextView(context).apply {
        text = value
        textSize = 13f
        setTextColor(if (warning) 0xff9a3412.toInt() else 0xff263244.toInt())
        setPadding(dp(13), dp(12), dp(13), dp(12))
        background = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(if (warning) 0xfffff7ed.toInt() else 0xfff5f7fa.toInt())
            setStroke(dp(1), if (warning) 0xfffed7aa.toInt() else 0xffe3e8ef.toInt())
        }
    }

    private fun button(label: String, action: () -> Unit) = Button(context).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun spaced(units: Int = 8) = LayoutParams(-1, LayoutParams.WRAP_CONTENT).apply {
        bottomMargin = dp(units)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
