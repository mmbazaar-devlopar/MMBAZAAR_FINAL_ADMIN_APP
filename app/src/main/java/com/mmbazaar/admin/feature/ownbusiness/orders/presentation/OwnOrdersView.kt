package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import java.text.NumberFormat
import java.util.Locale

/** Read-only Own Business orders. Backend returns only fully Own-owned product baskets. */
class OwnOrdersView(
    context: Context,
    private val actions: Actions,
    private val canConsumeStock: Boolean,
    private val canCreateOrder: Boolean
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(query: String)
        fun filterStatus(status: String)
        fun loadMore()
        fun reserveStock(orderId: String)
        fun releaseStock(orderId: String, reason: String)
        fun consumeStock(orderId: String)
        fun loadStockSnapshot(orderId: String)
        fun loadLifecycle(orderId: String)
        fun transitionStatus(orderId: String, nextStatus: String, reason: String)
        fun createOrder()
        fun openOrderDetail(orderId: String)
        fun loadOrderOperations(orderId: String)
        fun updateOrderOperations(orderId: String, assigneeId: String?, assignToMe: Boolean, priority: String, tags: List<String>, expectedVersion: Long, reason: String)
        fun addOrderInternalNote(orderId: String, note: String)
        fun loadOrderSlaQueue(filter: String)
        fun loadOrderSla(orderId: String)
        fun setOrderSla(orderId: String, dueAt: String, expectedVersion: Long, reason: String)
        fun escalateOrderSla(orderId: String, expectedVersion: Long, reason: String)
        fun resolveOrderSla(orderId: String, resolved: Boolean, expectedVersion: Long, reason: String)
        fun selectOrderForBulk(orderId: String, selected: Boolean)
        fun clearBulkSelection()
        fun previewBulkOperation(action: String, payload: Map<String, String>)
        fun applyBulkOperation(jobId: String)
        fun openBulkOperationJob(jobId: String)
        fun exportBulkOperationJob(jobId: String)
        fun loadOrderAttachments(orderId: String)
        fun selectOrderAttachment(orderId: String)
        fun downloadOrderAttachment(attachmentId: String)
        fun exportOrders(status: String, from: String?, to: String?, columns: List<String>, includePii: Boolean, reason: String)
        fun filterPriority(priority: String)
        fun filterSla(slaFilter: String)
        fun setAssignedToMeOnly(enabled: Boolean)
        fun loadSavedOrderViews()
        fun saveCurrentOrderView(name: String)
        fun deleteSavedOrderView(viewId: String)
        fun applySavedOrderView(view: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSavedView)
        fun loadDeliveryExceptions(query: String, outcome: String)
        fun loadMoreDeliveryExceptions()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(22), dp(18), dp(28))
        setBackgroundColor(BACKGROUND)
    }
    private val status = TextView(context)
    private val summary = TextView(context)
    private val filters = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val priorityFilters = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val slaFilters = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val savedViewsContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val assignedToMeFilter = CheckBox(context)
    private var updatingAssignedFilter = false
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val slaQueueView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val bulkPreviewView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val bulkHistoryView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val deliveryExceptionQueueView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val deliveryExceptionSearch = EditText(context).apply { hint = context.getString(R.string.own_orders_delivery_exception_search_hint); setSingleLine(true) }
    private val deliveryExceptionOutcomeValues = listOf("all", "failed", "recipient_unavailable", "address_issue", "refused", "return_to_origin")
    private val deliveryExceptionOutcome = android.widget.Spinner(context).apply {
        adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
            deliveryExceptionOutcomeValues.map { deliveryOutcomeLabel(it) })
    }
    private val loadMoreButton = button(context.getString(R.string.own_orders_ui_load_more)) { actions.loadMore() }
    private var currentState = OwnOrdersState()

    init {
        isFillViewport = true
        content.addView(label(context.getString(R.string.own_orders_ui_brand), 12f, MUTED))
        content.addView(label(context.getString(R.string.own_orders_ui_title), 26f, INK, true))
        content.addView(label(
            context.getString(R.string.own_orders_ui_description),
            13f, MUTED
        ))
        content.addView(status, spaced())
        content.addView(summary, spaced())
        if (canCreateOrder) content.addView(button(context.getString(R.string.own_orders_ui_create)) { actions.createOrder() }, spaced())
        content.addView(button(context.getString(R.string.own_orders_ui_refresh)) { actions.reload() }, spaced())
        val search = EditText(context).apply {
            hint = context.getString(R.string.own_orders_ui_search_hint)
            setSingleLine(true)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    actions.search(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        content.addView(search, spaced())
        content.addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(filters)
        }, spaced())
        content.addView(label(context.getString(R.string.own_orders_ui_priority_filter), 12f, MUTED, true), spaced())
        content.addView(HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(priorityFilters) }, spaced())
        content.addView(label(context.getString(R.string.own_orders_ui_sla_filter), 12f, MUTED, true), spaced())
        content.addView(HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(slaFilters) }, spaced())
        assignedToMeFilter.text = context.getString(R.string.own_orders_ui_assigned_to_me)
        assignedToMeFilter.setOnCheckedChangeListener { _, checked ->
            if (!updatingAssignedFilter) actions.setAssignedToMeOnly(checked)
        }
        content.addView(assignedToMeFilter, spaced())
        content.addView(label(context.getString(R.string.own_orders_ui_saved_views), 13f, INK, true), spaced())
        content.addView(button(context.getString(R.string.own_orders_ui_save_current_filters)) {
            val name = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_saved_view_name_hint) }
            AlertDialog.Builder(context).setTitle(context.getString(R.string.own_orders_ui_save_queue_view)).setView(name)
                 .setNegativeButton(context.getString(R.string.common_cancel), null)
                .setPositiveButton(context.getString(R.string.common_save)) { _, _ -> actions.saveCurrentOrderView(name.text.toString().trim()) }
                .show()
        }, spaced())
        content.addView(savedViewsContainer, spaced())
        content.addView(label(context.getString(R.string.own_orders_ui_sla_queue_title), 13f, INK, true), spaced())
        content.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(button(context.getString(R.string.own_orders_ui_sla_all)) { actions.loadOrderSlaQueue("all") })
            addView(button(context.getString(R.string.own_orders_ui_sla_due)) { actions.loadOrderSlaQueue("due") })
            addView(button(context.getString(R.string.own_orders_ui_sla_overdue)) { actions.loadOrderSlaQueue("overdue") })
            addView(button(context.getString(R.string.own_orders_ui_sla_resolved)) { actions.loadOrderSlaQueue("resolved") })
        }, spaced())
        content.addView(slaQueueView, spaced())
        content.addView(label(context.getString(R.string.own_orders_ui_bulk_header), 13f, INK, true), spaced())
        content.addView(button(context.getString(R.string.own_orders_ui_bulk_assign_me)) {
            requestBulkOperationReason("assign_to_me", emptyMap())
        }, spaced())
        content.addView(button(context.getString(R.string.own_orders_ui_bulk_priority)) {
            val priorities = arrayOf("low", "normal", "high", "urgent")
            AlertDialog.Builder(context).setTitle(context.getString(R.string.own_orders_ui_bulk_priority_title))
                .setItems(priorities.map { priorityLabel(it) }.toTypedArray()) { _, index ->
                    requestBulkOperationReason("set_priority", mapOf("priority" to priorities[index]))
                } .setNegativeButton(context.getString(R.string.common_cancel), null).show()
        }, spaced())
        content.addView(button(context.getString(R.string.own_orders_ui_bulk_replace_tags)) {
            val tags = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_bulk_tags_hint) }
            val reason = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_bulk_tags_reason_hint) }
            val form = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(tags); addView(reason) }
            AlertDialog.Builder(context).setTitle(context.getString(R.string.own_orders_ui_bulk_tags_title)).setView(form)
                 .setNegativeButton(context.getString(R.string.common_cancel), null)
                .setPositiveButton(context.getString(R.string.own_orders_ui_preview)) { _, _ ->
                    actions.previewBulkOperation("replace_tags", mapOf(
                        "tags" to tags.text.toString(), "reason" to reason.text.toString()
                    ))
                }.show()
        }, spaced())
        content.addView(button(context.getString(R.string.own_orders_ui_clear_selection)) { actions.clearBulkSelection() }, spaced())
        content.addView(bulkPreviewView, spaced())
        content.addView(label(context.getString(R.string.own_orders_ui_bulk_history), 12f, INK, true), spaced())
        content.addView(bulkHistoryView, spaced())
        content.addView(label(context.getString(R.string.own_orders_delivery_exception_title), 14f, INK, true), spaced())
        content.addView(deliveryExceptionSearch, spaced())
        content.addView(deliveryExceptionOutcome, spaced())
        content.addView(button(context.getString(R.string.own_orders_delivery_exception_search_button)) {
            actions.loadDeliveryExceptions(deliveryExceptionSearch.text.toString(), deliveryExceptionOutcomeValues.getOrElse(deliveryExceptionOutcome.selectedItemPosition) { "all" })
        }, spaced())
        content.addView(deliveryExceptionQueueView, spaced())
        content.addView(button(context.getString(R.string.own_orders_delivery_exception_load_more)) { actions.loadMoreDeliveryExceptions() }, spaced())
        content.addView(button(context.getString(R.string.own_orders_ui_share_csv)) { shareOrders() }, spaced())
        content.addView(rows, spaced())
        addView(content)
    }

    fun render(state: OwnOrdersState) {
        currentState = state
        status.text = when {
            state.loading -> context.getString(R.string.own_orders_ui_loading_orders)
            state.loadingMore -> context.getString(R.string.own_orders_ui_loading_more)
            state.permissionDenied -> context.getString(R.string.own_orders_ui_permission_denied)
            state.error != null -> context.getString(R.string.own_orders_ui_load_error, state.error)
            else -> context.getString(R.string.own_orders_ui_loaded_count, state.orders.size)
        }
        status.setTextColor(if (state.error != null || state.permissionDenied) DANGER else MUTED)
        summary.text = buildString {
            append(context.getString(R.string.own_orders_ui_summary_counts, state.visibleOrders.size, state.orders.size))
            append("\n")
            append(context.getString(R.string.own_orders_ui_summary_not_revenue))
            state.stockOperationMessage?.let { append("\n✓ $it") }
            state.stockOperationError?.let { append("\n" + context.getString(R.string.own_orders_ui_summary_problem, it)) }
            state.lifecycleActionMessage?.let { append("\n✓ $it") }
            state.lifecycleActionError?.let { append("\n" + context.getString(R.string.own_orders_ui_lifecycle_error, it)) }
            if (state.exportLoading) append("\n" + context.getString(R.string.own_orders_ui_export_loading))
            state.exportError?.let { append("\n" + context.getString(R.string.own_orders_ui_export_error, it)) }
        }
        summary.setTextColor(INK)

        filters.removeAllViews()
        addFilter(context.getString(R.string.own_orders_ui_all), "all", state.selectedStatus)
        state.availableStatuses.forEach { value -> addFilter(statusLabel(value), value, state.selectedStatus) }

        priorityFilters.removeAllViews()
        listOf("all", "low", "normal", "high", "urgent").forEach { value ->
            priorityFilters.addView(button(if (state.selectedPriority == value) "✓ ${priorityLabel(value)}" else priorityLabel(value)) {
                actions.filterPriority(value)
            })
        }
        slaFilters.removeAllViews()
        listOf("all", "due", "overdue", "resolved").forEach { value ->
            slaFilters.addView(button(if (state.selectedSlaFilter == value) "✓ ${slaLabel(value)}" else slaLabel(value)) {
                actions.filterSla(value)
            })
        }
        updatingAssignedFilter = true
        assignedToMeFilter.isChecked = state.assignedToMeOnly
        updatingAssignedFilter = false
        savedViewsContainer.removeAllViews()
        if (state.savedViewsLoading) savedViewsContainer.addView(label(context.getString(R.string.own_orders_ui_saved_views_loading), 11f, MUTED))
        state.savedViewsError?.let { savedViewsContainer.addView(label(it, 11f, DANGER)) }
        state.savedViews.forEach { view ->
            val item = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            item.addView(button("${view.name} • ${statusLabel(view.statusFilter)}/${priorityLabel(view.priorityFilter)}/${slaLabel(view.slaFilter)}${if (view.assignedToMe) " • ${context.getString(R.string.own_orders_ui_assigned_to_me)}" else ""}") {
                actions.applySavedOrderView(view)
            }, LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            item.addView(button(context.getString(R.string.own_orders_ui_delete)) { actions.deleteSavedOrderView(view.id) })
            savedViewsContainer.addView(item, spaced())
        }

        bulkPreviewView.removeAllViews()
        bulkPreviewView.addView(label(
            context.getString(R.string.own_orders_ui_selected_count, state.selectedOrderIds.size),
            12f, INK, true
        ))
        state.bulkOperationError?.let { bulkPreviewView.addView(label(it, 11f, DANGER)) }
        if (state.bulkOperationLoading) bulkPreviewView.addView(label(context.getString(R.string.own_orders_ui_bulk_loading), 11f, MUTED))
        state.bulkOperationJob?.let { job ->
            bulkPreviewView.addView(label(
                context.getString(R.string.own_orders_ui_bulk_job_format, job.id, bulkActionLabel(job.action), bulkStatusLabel(job.status), job.eligibleRows, job.blockedRows, job.appliedRows, job.failedRows),
                12f, INK, true
            ))
            job.rows.forEach { row ->
                bulkPreviewView.addView(label(
                    context.getString(R.string.own_orders_ui_bulk_row_format, row.rowNumber, row.orderId, bulkRowStatusLabel(row.status), row.reason, row.error),
                    11f, if (row.status in setOf("blocked", "failed")) DANGER else MUTED
                ))
            }
            if (job.status == "previewed" && job.eligibleRows > 0) {
                bulkPreviewView.addView(button(context.getString(R.string.own_orders_ui_bulk_apply_format, job.eligibleRows)) {
                    actions.applyBulkOperation(job.id)
                })
            }
        }
        deliveryExceptionQueueView.removeAllViews()
        if (state.deliveryExceptionLoading) deliveryExceptionQueueView.addView(label(context.getString(R.string.own_orders_delivery_exception_loading), 11f, MUTED))
        state.deliveryExceptionError?.let { deliveryExceptionQueueView.addView(label(it, 11f, DANGER)) }
        if (state.deliveryExceptions.isEmpty() && !state.deliveryExceptionLoading) {
            deliveryExceptionQueueView.addView(label(context.getString(R.string.own_orders_delivery_exception_empty), 11f, MUTED))
        }
        state.deliveryExceptions.forEach { exception ->
            val item = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            item.addView(label(
                context.getString(R.string.own_orders_ui_delivery_exception_order, exception.orderId, deliveryOutcomeLabel(exception.latestOutcome.ifBlank { exception.shipmentStatus })),
                12f, INK, true
            ))
            item.addView(label(
                context.getString(R.string.own_orders_ui_delivery_exception_details, exception.carrier, exception.trackingReference, exception.attemptCount, exception.lastAttemptAt, exception.evidenceAttachmentId ?: context.getString(R.string.common_not_supplied), exception.latestNote),
                10f, MUTED
            ))
            item.addView(button(context.getString(R.string.own_orders_delivery_exception_open)) { actions.openOrderDetail(exception.orderId) })
            deliveryExceptionQueueView.addView(item, spaced())
        }
        if (state.deliveryExceptionHasMore) {
            deliveryExceptionQueueView.addView(label(
                context.getString(R.string.own_orders_ui_delivery_exception_showing, state.deliveryExceptions.size, state.deliveryExceptionTotalCount),
                10f, MUTED
            ))
        }
        bulkHistoryView.removeAllViews()
        if (state.bulkOperationHistory.isEmpty()) {
            bulkHistoryView.addView(label(context.getString(R.string.own_orders_ui_bulk_empty_history), 11f, MUTED))
        } else {
            state.bulkOperationHistory.forEach { job ->
                val item = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                item.addView(button(
                    context.getString(R.string.own_orders_ui_bulk_history_job_format, job.id.take(8), bulkActionLabel(job.action), bulkStatusLabel(job.status), job.appliedRows, job.totalRows, job.createdAt.replace("T", " ").take(16))
                ) { actions.openBulkOperationJob(job.id) }, LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                item.addView(button(context.getString(R.string.own_orders_ui_csv_export)) { actions.exportBulkOperationJob(job.id) })
                bulkHistoryView.addView(item, spaced())
            }
        }
        slaQueueView.removeAllViews()
        if (state.slaQueueLoading) {
            slaQueueView.addView(label(context.getString(R.string.own_orders_ui_sla_loading), 11f, MUTED))
        } else if (state.slaQueueRows.isEmpty()) {
            slaQueueView.addView(label(context.getString(R.string.own_orders_ui_sla_empty), 11f, MUTED))
        } else {
            state.slaQueueRows.take(30).forEach { sla ->
                slaQueueView.addView(button(
                    context.getString(R.string.own_orders_ui_sla_row_format, sla.orderId, sla.customerName, sla.dueAt.replace("T", " ").take(16), context.getString(if (sla.isOverdue) R.string.own_orders_ui_sla_overdue_status else R.string.own_orders_ui_sla_not_overdue_status), sla.escalationLevel)
                ) { actions.openOrderDetail(sla.orderId) })
            }
        }
        rows.removeAllViews()
        if (state.loading) {
            rows.addView(label(context.getString(R.string.own_orders_ui_orders_loading), 14f, MUTED))
            return
        }
        if (state.permissionDenied || (state.error != null && state.orders.isEmpty())) return
        if (state.visibleOrders.isEmpty()) {
            rows.addView(label(
                if (state.orders.isEmpty()) context.getString(R.string.own_orders_ui_no_orders)
                else context.getString(R.string.own_orders_ui_no_matches),
                14f, MUTED
            ))
            return
        }
        state.visibleOrders.forEach { order -> rows.addView(orderCard(order), spaced()) }
        if (state.hasMore) {
            loadMoreButton.isEnabled = !state.loadingMore
            loadMoreButton.text = if (state.loadingMore) context.getString(R.string.common_loading) else context.getString(R.string.own_orders_ui_load_more)
            rows.addView(loadMoreButton, spaced())
        }
    }

    private fun addFilter(title: String, value: String, selected: String) {
        filters.addView(button(title) { actions.filterStatus(value) }.apply {
            isSelected = value == selected
            setTextColor(if (isSelected) Color.WHITE else INK)
            background = rounded(if (isSelected) INK else Color.WHITE, dp(20))
        }, LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)).apply {
            marginEnd = dp(6)
        })
    }

    private fun orderCard(order: OwnOrder) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(Color.WHITE, dp(15))
        setPadding(dp(14), dp(12), dp(14), dp(12))
        addView(label(context.getString(R.string.own_orders_ui_order_number, order.id), 16f, INK, true))
        val selection = CheckBox(context).apply {
            text = context.getString(R.string.own_orders_ui_select_bulk)
            isChecked = currentState.selectedOrderIds.contains(order.id)
        }
        selection.setOnCheckedChangeListener { _, checked ->
            actions.selectOrderForBulk(order.id, checked)
        }
        addView(selection)
        addView(label(order.customerName.ifBlank { context.getString(R.string.own_orders_ui_no_name) }, 14f, INK))
        addView(label(context.getString(R.string.own_orders_ui_order_phone_status, order.phone, statusLabel(order.status)), 12f, MUTED))
        addView(label(context.getString(R.string.own_orders_ui_order_units_total, order.itemCount, money(order.totalAmount)), 14f, INK, true))
        addView(label(order.createdAt, 11f, MUTED))
        addView(button(context.getString(R.string.own_orders_ui_open_details)) { actions.openOrderDetail(order.id) })
        val busy = currentState.stockOperationOrderId == order.id
        addView(button(if (busy) context.getString(R.string.own_orders_ui_stock_busy) else context.getString(R.string.own_orders_ui_stock_reserve)) {
            actions.reserveStock(order.id)
        }.apply { isEnabled = !busy })
        addView(button(context.getString(R.string.own_orders_ui_release_reservation)) {
            requestRelease(order)
        }.apply { isEnabled = !busy })
        if (canConsumeStock) {
            addView(button(context.getString(R.string.own_orders_ui_consume_stock)) {
                confirmConsume(order)
            }.apply { isEnabled = !busy })
        }
        addView(button(context.getString(R.string.own_orders_ui_reservation_history)) {
            actions.loadStockSnapshot(order.id)
        })
        if (currentState.stockSnapshotLoadingOrderId == order.id) {
            addView(label(context.getString(R.string.own_orders_ui_reservation_loading), 12f, MUTED))
        }
        currentState.stockSnapshotErrors[order.id]?.let {
            addView(label(context.getString(R.string.own_orders_ui_history_error, it), 12f, DANGER))
        }
        addView(button(context.getString(R.string.own_orders_ui_order_lifecycle)) {
            actions.loadLifecycle(order.id)
        })
        addView(button(context.getString(R.string.own_orders_ui_queue_operations)) {
            actions.loadOrderOperations(order.id)
        })
        if (currentState.operationLoadingOrderId == order.id) {
            addView(label(context.getString(R.string.own_orders_ui_operations_loading), 12f, MUTED))
        }
        currentState.operationErrors[order.id]?.let { addView(label(context.getString(R.string.own_orders_ui_operation_error, it), 12f, DANGER)) }
        currentState.operationMessages[order.id]?.let { addView(label(it, 12f, INK)) }
        currentState.operationSnapshots[order.id]?.let { operations ->
            addView(label(
                context.getString(R.string.own_orders_ui_operations_assigned, operations.assigneeId?.takeLast(8) ?: context.getString(R.string.own_orders_ui_unassigned), priorityLabel(operations.priority), operations.tags.joinToString(), operations.version),
                12f, INK, true
            ))
            val operationBusy = currentState.operationActionOrderId == order.id
            addView(button(if (operations.assigneeId == null) context.getString(R.string.own_orders_ui_assign_me) else context.getString(R.string.own_orders_ui_unassign_me)) {
                requestOperationsUpdate(
                    order, operations,
                    assigneeId = null, assignToMe = operations.assigneeId == null,
                    priority = operations.priority, tags = operations.tags,
                    actionLabel = if (operations.assigneeId == null) context.getString(R.string.own_orders_ui_assign_me) else context.getString(R.string.own_orders_ui_unassign_me)
                )
            }.apply { isEnabled = !operationBusy })
            addView(button(context.getString(R.string.own_orders_ui_change_priority)) {
                val priorities = arrayOf("low", "normal", "high", "urgent")
                AlertDialog.Builder(context)
                    .setTitle(context.getString(R.string.own_orders_ui_order_priority))
                    .setItems(priorities.map { priorityLabel(it) }.toTypedArray()) { _, index ->
                        requestOperationsUpdate(
                            order, operations, operations.assigneeId, false,
                            priorities[index], operations.tags, context.getString(R.string.own_orders_ui_priority_changed)
                        )
                    } .setNegativeButton(context.getString(R.string.common_cancel), null).show()
            }.apply { isEnabled = !operationBusy })
            val tagsInput = EditText(context).apply {
                hint = context.getString(R.string.own_orders_ui_tags_hint)
                setText(operations.tags.joinToString(", "))
            }
            addView(tagsInput)
            addView(button(context.getString(R.string.own_orders_ui_save_queue_tags)) {
                val tags = tagsInput.text.toString().split(",").map(String::trim).filter(String::isNotBlank).distinct()
                requestOperationsUpdate(
                    order, operations, operations.assigneeId, false,
                    operations.priority, tags, context.getString(R.string.own_orders_ui_queue_tags_updated)
                )
            }.apply { isEnabled = !operationBusy })
            val noteInput = EditText(context).apply {
                hint = context.getString(R.string.own_orders_ui_internal_note_hint)
                setSingleLine(false)
            }
            addView(noteInput)
            addView(button(if (operationBusy) context.getString(R.string.own_orders_ui_saving_note) else context.getString(R.string.own_orders_ui_add_internal_note)) {
                val note = noteInput.text.toString().trim()
                if (note.isNotBlank()) actions.addOrderInternalNote(order.id, note)
            }.apply { isEnabled = !operationBusy })
            operations.notes.take(8).forEach { note ->
                addView(label(context.getString(R.string.own_orders_ui_internal_note_event, note.createdAt, note.note), 11f, MUTED))
            }
            operations.events.take(12).forEach { event ->
                addView(label(
                    context.getString(R.string.own_orders_ui_operation_event, event.eventType, event.createdAt, event.reason),
                    10f, MUTED
                ))
            }
        }
        addView(button(context.getString(R.string.own_orders_ui_order_evidence)) { actions.loadOrderAttachments(order.id) })
        addView(button(context.getString(R.string.own_orders_ui_upload_evidence)) { actions.selectOrderAttachment(order.id) })
        if (currentState.attachmentLoadingOrderId == order.id) addView(label(context.getString(R.string.own_orders_ui_evidence_loading), 11f, MUTED))
        currentState.attachmentErrors[order.id]?.let { addView(label(context.getString(R.string.own_orders_ui_evidence_error, it), 11f, DANGER)) }
        currentState.orderAttachments[order.id].orEmpty().forEach { attachment ->
            addView(label(
                context.getString(R.string.own_orders_ui_attachment_format, attachment.fileName, attachment.mimeType, attachment.byteSize, attachment.uploadedAt),
                11f, INK
            ))
            addView(button(context.getString(R.string.own_orders_ui_secure_download)) { actions.downloadOrderAttachment(attachment.id) })
            currentState.attachmentDownloadErrors[attachment.id]?.let { addView(label(it, 10f, DANGER)) }
        }
        addView(button(context.getString(R.string.own_orders_ui_sla_target_escalation)) { actions.loadOrderSla(order.id) })
        if (currentState.slaLoadingOrderId == order.id) addView(label(context.getString(R.string.own_orders_ui_sla_state_loading), 12f, MUTED))
        currentState.slaErrors[order.id]?.let { addView(label(context.getString(R.string.own_orders_ui_sla_error, it), 12f, DANGER)) }
        currentState.slaSnapshots[order.id]?.let { sla ->
            addView(label(
                context.getString(R.string.own_orders_ui_sla_status_summary, slaStatusLabel(sla.status), sla.dueAt.orEmpty(), context.getString(if (sla.isOverdue) R.string.own_orders_ui_sla_overdue else R.string.own_orders_ui_sla_not_overdue), sla.escalationLevel, sla.version),
                12f, if (sla.isOverdue) DANGER else INK, true
            ))
            addView(button(context.getString(R.string.own_orders_ui_set_sla_target)) { requestSlaTarget(order, sla) })
            if (sla.status == "open") {
                addView(button(context.getString(R.string.own_orders_ui_manual_escalation)) { requestSlaEscalation(order, sla) })
                addView(button(context.getString(R.string.own_orders_ui_resolve_sla)) { requestSlaResolution(order, sla, true) })
            } else if (sla.status == "resolved") {
                addView(button(context.getString(R.string.own_orders_ui_reopen_sla)) { requestSlaResolution(order, sla, false) })
            }
            sla.events.take(8).forEach { event ->
                addView(label(context.getString(R.string.own_orders_ui_sla_event_format, event.eventType, event.createdAt, event.reason), 10f, MUTED))
            }
        }
        if (currentState.lifecycleLoadingOrderId == order.id) {
            addView(label(context.getString(R.string.own_orders_ui_lifecycle_loading), 12f, MUTED))
        }
        currentState.lifecycleErrors[order.id]?.let {
            addView(label(context.getString(R.string.own_orders_ui_lifecycle_error, it), 12f, DANGER))
        }
        currentState.lifecycleSnapshots[order.id]?.let { lifecycle ->
            addView(label(
                context.getString(R.string.own_orders_ui_lifecycle_canonical, statusLabel(lifecycle.status), lifecycle.version),
                13f, INK, true
            ))
            val nextStatuses = when (lifecycle.status) {
                "pending" -> listOf("confirmed", "cancelled")
                "confirmed" -> listOf("processing", "cancelled")
                "processing" -> listOf("packed", "cancelled")
                "packed" -> listOf("dispatched", "cancelled")
                "dispatched", "partially_delivered" -> emptyList()
                else -> emptyList()
            }
            nextStatuses.forEach { next ->
                val busy = currentState.lifecycleActionOrderId == order.id
                addView(button(context.getString(R.string.own_orders_ui_status_action, statusLabel(next))) {
                    requestStatusTransition(order, next)
                }.apply { isEnabled = !busy })
            }
            lifecycle.events.forEach { event ->
                val actor = event.actorId.takeLast(6).takeIf(String::isNotBlank)
                    ?.let { context.getString(R.string.own_orders_ui_event_actor, it) }.orEmpty()
                addView(label(
                    context.getString(R.string.own_orders_ui_lifecycle_event, statusLabel(event.fromStatus.ifBlank { context.getString(R.string.own_orders_ui_status_start) }), statusLabel(event.toStatus), event.version, event.createdAt, actor) +
                        event.reason.takeIf(String::isNotBlank)?.let { context.getString(R.string.own_orders_ui_event_reason, it) }.orEmpty(),
                    11f, MUTED
                ))
            }
        }
        currentState.stockSnapshots[order.id]?.let { snapshot ->
            addView(label(context.getString(R.string.own_orders_ui_stock_availability), 13f, INK, true))
            snapshot.stock.forEach { stock ->
                addView(label(
                    context.getString(R.string.own_orders_ui_stock_availability_row, stock.productTitle, stock.onHand, stock.reserved, stock.available),
                    12f, MUTED
                ))
            }
            addView(label(context.getString(R.string.own_orders_ui_reservation_timeline), 13f, INK, true))
            snapshot.reservations.forEach { reservation ->
                addView(label(
                    context.getString(R.string.own_orders_ui_reservation_row, reservation.productTitle, reservation.quantity, reservation.status, reservation.expiresAt),
                    12f, MUTED
                ))
            }
            snapshot.events.forEach { event ->
                val actor = event.actorId.takeLast(6).takeIf(String::isNotBlank)?.let { context.getString(R.string.own_orders_ui_event_actor, it) }.orEmpty()
                addView(label(
                    context.getString(R.string.own_orders_ui_stock_event_row, event.eventType, event.quantity, event.createdAt, actor) +
                        event.reason.takeIf(String::isNotBlank)?.let { context.getString(R.string.own_orders_ui_event_reason, it) }.orEmpty(),
                    11f, MUTED
                ))
            }
        }
    }

    private fun requestBulkOperationReason(action: String, payload: Map<String, String>) {
        val reason = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_bulk_reason_hint) }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_orders_ui_bulk_dry_run_title)).setView(reason)
             .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_orders_ui_preview)) { _, _ ->
                actions.previewBulkOperation(action, payload + ("reason" to reason.text.toString().trim()))
            }.show()
    }

    private fun requestSlaTarget(
        order: OwnOrder,
        snapshot: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaSnapshot
    ) {
        val due = EditText(context).apply {
            hint = context.getString(R.string.own_orders_ui_sla_due_hint)
            setText(snapshot.dueAt.orEmpty())
        }
        val reason = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_sla_reason_hint) }
        val form = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(due); addView(reason) }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_orders_ui_set_sla_title)).setView(form)
             .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                actions.setOrderSla(order.id, due.text.toString().trim(), snapshot.version, reason.text.toString().trim())
            }.show()
    }

    private fun requestSlaEscalation(
        order: OwnOrder,
        snapshot: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaSnapshot
    ) {
        val reason = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_escalation_reason_hint) }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_orders_ui_escalate_sla_title)).setView(reason)
             .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_orders_ui_manual_escalation)) { _, _ ->
                actions.escalateOrderSla(order.id, snapshot.version, reason.text.toString().trim())
            }.show()
    }

    private fun requestSlaResolution(
        order: OwnOrder,
        snapshot: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaSnapshot,
        resolved: Boolean
    ) {
        val reason = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_resolution_reason_hint) }
        AlertDialog.Builder(context).setTitle(context.getString(if (resolved) R.string.own_orders_ui_resolve_sla_title else R.string.own_orders_ui_reopen_sla_title))
            .setView(reason) .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                actions.resolveOrderSla(order.id, resolved, snapshot.version, reason.text.toString().trim())
            }.show()
    }

    private fun requestOperationsUpdate(
        order: OwnOrder,
        snapshot: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderOperationsSnapshot,
        assigneeId: String?,
        assignToMe: Boolean,
        priority: String,
        tags: List<String>,
        actionLabel: String
    ) {
        val reason = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_reason_length_hint) }
        AlertDialog.Builder(context)
            .setTitle(actionLabel)
            .setMessage(context.getString(R.string.own_orders_ui_order_version_message, order.id, snapshot.version))
            .setView(reason)
             .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.length in 3..500) {
                    actions.updateOrderOperations(
                        order.id, assigneeId, assignToMe, priority, tags, snapshot.version, value
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_orders_ui_reason_length_error))
                         .setPositiveButton(context.getString(R.string.common_ok), null).show()
                }
            }.show()
    }

    private fun requestStatusTransition(order: OwnOrder, nextStatus: String) {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_orders_ui_status_reason_hint)
            setSingleLine(false)
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_orders_ui_status_transition_title))
            .setMessage(context.getString(R.string.own_orders_ui_status_transition_message, order.id, statusLabel(nextStatus)))
            .setView(reason)
             .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_orders_ui_confirm_action)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) actions.transitionStatus(order.id, nextStatus, value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_orders_ui_status_reason_required))
                     .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun requestRelease(order: OwnOrder) {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_orders_ui_release_reason_hint)
            setSingleLine(false)
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_orders_ui_release_title))
            .setMessage(context.getString(R.string.own_orders_ui_release_message, order.id))
            .setView(reason)
             .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_orders_ui_release_reservation)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) actions.releaseStock(order.id, value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_orders_ui_release_reason_required))
                     .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun confirmConsume(order: OwnOrder) {
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_orders_ui_consume_title))
            .setMessage(
                context.getString(R.string.own_orders_ui_consume_message, order.id)
            )
             .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_orders_ui_consume_confirm)) { _, _ -> actions.consumeStock(order.id) }
            .show()
    }

    private fun showDetails(order: OwnOrder) {
        val text = buildString {
            appendLine(context.getString(R.string.own_orders_ui_detail_order, order.id))
            appendLine(context.getString(R.string.own_orders_ui_detail_customer, order.customerName))
            appendLine(context.getString(R.string.own_orders_ui_detail_phone, order.phone))
            appendLine(context.getString(R.string.own_orders_ui_detail_address, order.address))
            appendLine(context.getString(R.string.own_orders_ui_detail_status, statusLabel(order.status)))
            appendLine(context.getString(R.string.own_orders_ui_detail_payment_method, order.paymentMethod))
            appendLine(context.getString(R.string.own_orders_ui_detail_total, money(order.totalAmount)))
            appendLine(context.getString(R.string.own_orders_ui_detail_not_cash))
            appendLine()
            appendLine(context.getString(R.string.own_orders_ui_detail_products))
            order.items.forEach { item ->
                appendLine(context.getString(R.string.own_orders_ui_detail_item, item.title, item.quantity) +
                    (item.selectedSize.takeIf(String::isNotBlank)?.let { " • " + context.getString(R.string.own_orders_ui_detail_size, it) } ?: "") +
                    (item.selectedColor.takeIf(String::isNotBlank)?.let { " • " + context.getString(R.string.own_orders_ui_detail_color, it) } ?: ""))
            }
            if (order.deliveryZone.isNotBlank()) appendLine("\n" + context.getString(R.string.own_orders_ui_detail_delivery_zone, order.deliveryZone))
            if (order.courierInfo.isNotEmpty()) {
                appendLine("\n" + context.getString(R.string.own_orders_ui_detail_courier_info))
                order.courierInfo.forEach { (key, value) -> appendLine("$key: $value") }
            }
            if (order.refundStatus.isNotBlank()) appendLine("\n" + context.getString(R.string.own_orders_ui_detail_refund_status, order.refundStatus))
            if (order.refundReason.isNotBlank()) appendLine(context.getString(R.string.own_orders_ui_detail_refund_reason, order.refundReason))
            if (order.statusHistory.isNotEmpty()) {
                appendLine("\n" + context.getString(R.string.own_orders_ui_detail_status_history))
                order.statusHistory.forEach { appendLine("• ${statusLabel(it.status)} ${it.at}") }
            }
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_orders_ui_details_title))
            .setMessage(text)
             .setPositiveButton(context.getString(R.string.common_close), null)
            .show()
    }

    private fun shareOrders() {
        val from = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_export_from_hint) }
        val to = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_export_to_hint) }
        val statusFilter = EditText(context).apply {
            hint = context.getString(R.string.own_orders_ui_export_status_hint)
            setText(currentState.selectedStatus)
        }
        val reason = EditText(context).apply { hint = context.getString(R.string.own_orders_ui_export_reason_hint) }
        val safeColumns = listOf(
            "order_id" to true, "status" to true, "created_at" to true,
            "total_amount" to true, "item_count" to true, "payment_method" to false
        )
        val piiColumns = listOf("customer_name", "phone", "address")
        val safeChecks = safeColumns.map { (column, checked) ->
            CheckBox(context).apply { text = exportColumnLabel(column); isChecked = checked }
        }
        val piiChecks = piiColumns.map { column -> CheckBox(context).apply { text = context.getString(R.string.own_orders_ui_export_sensitive_column, exportColumnLabel(column)); isChecked = false } }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(from); addView(to); addView(statusFilter)
            addView(label(context.getString(R.string.own_orders_ui_export_default_columns), 12f, INK, true))
            safeChecks.forEach { addView(it) }
            addView(label(context.getString(R.string.own_orders_ui_export_sensitive_columns), 12f, DANGER, true))
            piiChecks.forEach { addView(it) }
            addView(reason)
        }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_orders_ui_export_title))
            .setView(ScrollView(context).apply { addView(form) })
             .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_orders_ui_create_csv)) { _, _ ->
                val columns = safeColumns.mapIndexedNotNull { index, pair ->
                    pair.first.takeIf { safeChecks[index].isChecked }
                } + piiColumns.mapIndexedNotNull { index, column ->
                    column.takeIf { piiChecks[index].isChecked }
                }
                val selected = (listOf("order_id") + columns).distinct()
                actions.exportOrders(
                    statusFilter.text.toString().trim().ifBlank { "all" },
                    from.text.toString().trim().ifBlank { null },
                    to.text.toString().trim().ifBlank { null },
                    selected,
                    piiChecks.any { it.isChecked },
                    reason.text.toString().trim()
                )
            }.show()
    }



    private fun bulkActionLabel(value: String): String = when (value) {
        "assign_to_me" -> context.getString(R.string.own_orders_ui_bulk_action_assign)
        "set_priority" -> context.getString(R.string.own_orders_ui_bulk_action_priority)
        "replace_tags" -> context.getString(R.string.own_orders_ui_bulk_action_tags)
        else -> value.replace('_', ' ')
    }

    private fun bulkStatusLabel(value: String): String = when (value) {
        "previewed" -> context.getString(R.string.own_orders_ui_bulk_status_previewed)
        "applying" -> context.getString(R.string.own_orders_ui_bulk_status_applying)
        "completed" -> context.getString(R.string.own_orders_ui_bulk_status_completed)
        "cancelled" -> context.getString(R.string.own_orders_ui_bulk_status_cancelled)
        "failed" -> context.getString(R.string.own_orders_ui_bulk_status_failed)
        else -> value
    }

    private fun bulkRowStatusLabel(value: String): String = when (value) {
        "blocked" -> context.getString(R.string.own_orders_ui_bulk_row_blocked)
        "failed" -> context.getString(R.string.own_orders_ui_bulk_row_failed)
        "applied", "saved" -> context.getString(R.string.own_orders_ui_bulk_row_saved)
        else -> value
    }

    private fun statusLabel(value: String): String = when (value) {
        "all" -> context.getString(R.string.own_orders_ui_all)
        "pending" -> context.getString(R.string.own_orders_ui_status_pending)
        "confirmed" -> context.getString(R.string.own_orders_ui_status_confirmed)
        "processing" -> context.getString(R.string.own_orders_ui_status_processing)
        "packed" -> context.getString(R.string.own_orders_ui_status_packed)
        "dispatched" -> context.getString(R.string.own_orders_ui_status_dispatched)
        "partially_delivered" -> context.getString(R.string.own_orders_ui_status_partially_delivered)
        "delivered" -> context.getString(R.string.own_orders_ui_status_delivered)
        "returned_to_origin" -> context.getString(R.string.own_orders_ui_status_returned_to_origin)
        "cancelled" -> context.getString(R.string.own_orders_ui_status_cancelled)
        else -> value.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    private fun priorityLabel(value: String): String = when (value) {
        "all" -> context.getString(R.string.own_orders_ui_all)
        "low" -> context.getString(R.string.own_orders_ui_priority_low)
        "normal" -> context.getString(R.string.own_orders_ui_priority_normal)
        "high" -> context.getString(R.string.own_orders_ui_priority_high)
        "urgent" -> context.getString(R.string.own_orders_ui_priority_urgent)
        else -> value
    }

    private fun slaLabel(value: String): String = when (value) {
        "all" -> context.getString(R.string.own_orders_ui_sla_all)
        "due" -> context.getString(R.string.own_orders_ui_sla_due)
        "overdue" -> context.getString(R.string.own_orders_ui_sla_overdue)
        "resolved" -> context.getString(R.string.own_orders_ui_sla_resolved)
        else -> value
    }

    private fun slaStatusLabel(value: String): String = when (value) {
        "open" -> context.getString(R.string.own_orders_ui_sla_open)
        "resolved" -> context.getString(R.string.own_orders_ui_sla_resolved)
        else -> value
    }

    private fun deliveryOutcomeLabel(value: String): String = when (value) {
        "all" -> context.getString(R.string.own_orders_ui_outcome_all)
        "failed" -> context.getString(R.string.own_orders_ui_outcome_failed)
        "recipient_unavailable" -> context.getString(R.string.own_orders_ui_outcome_recipient_unavailable)
        "address_issue" -> context.getString(R.string.own_orders_ui_outcome_address_issue)
        "refused" -> context.getString(R.string.own_orders_ui_outcome_refused)
        "return_to_origin" -> context.getString(R.string.own_orders_ui_outcome_return_to_origin)
        else -> value.replace('_', ' ')
    }

    private fun exportColumnLabel(value: String): String = when (value) {
        "order_id" -> context.getString(R.string.own_orders_ui_export_column_order_id)
        "status" -> context.getString(R.string.own_orders_ui_export_column_status)
        "created_at" -> context.getString(R.string.own_orders_ui_export_column_created_at)
        "total_amount" -> context.getString(R.string.own_orders_ui_export_column_total)
        "item_count" -> context.getString(R.string.own_orders_ui_export_column_item_count)
        "payment_method" -> context.getString(R.string.own_orders_ui_export_column_payment_method)
        "customer_name" -> context.getString(R.string.own_orders_ui_export_column_customer_name)
        "phone" -> context.getString(R.string.own_orders_ui_export_column_phone)
        "address" -> context.getString(R.string.own_orders_ui_export_column_address)
        else -> value
    }

    private fun money(value: java.math.BigDecimal) =
        NumberFormat.getCurrencyInstance(Locale("bn", "BD")).format(value)

    private fun csvCell(value: String) = "\"" + value.replace("\"", "\"\"") + "\""

    private fun button(value: String, onClick: () -> Unit) = Button(context).apply {
        text = value
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
        if (color == Color.WHITE) setStroke(dp(1), AdminDesignTokens.light.border)
    }

    private fun spaced() = LinearLayout.LayoutParams(
        android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val BACKGROUND = AdminDesignTokens.light.canvas
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val DANGER = AdminDesignTokens.Status.error
    }
}
