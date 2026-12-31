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
    private val deliveryExceptionOutcome = android.widget.Spinner(context).apply {
        adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
            listOf("all", "failed", "recipient_unavailable", "address_issue", "refused", "return_to_origin"))
    }
    private val loadMoreButton = button("আরও অর্ডার লোড করুন") { actions.loadMore() }
    private var currentState = OwnOrdersState()

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label("নিজস্ব অর্ডারসমূহ", 26f, INK, true))
        content.addView(label(
            "শুধু যেসব অর্ডারের প্রতিটি পণ্য স্পষ্টভাবে Own Business-এর, সেগুলো দেখানো হয়। Mixed বা unclassified basket আপাতত বাদ।",
            13f, MUTED
        ))
        content.addView(status, spaced())
        content.addView(summary, spaced())
        if (canCreateOrder) content.addView(button("＋ নতুন Own Business অর্ডার") { actions.createOrder() }, spaced())
        content.addView(button("রিফ্রেশ") { actions.reload() }, spaced())
        val search = EditText(context).apply {
            hint = "Order ID, customer, phone, SKU, barcode, tracking বা payment reference খুঁজুন"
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
        content.addView(label("Priority", 12f, MUTED, true), spaced())
        content.addView(HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(priorityFilters) }, spaced())
        content.addView(label("SLA filter", 12f, MUTED, true), spaced())
        content.addView(HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(slaFilters) }, spaced())
        assignedToMeFilter.text = "শুধু আমার assigned orders"
        assignedToMeFilter.setOnCheckedChangeListener { _, checked ->
            if (!updatingAssignedFilter) actions.setAssignedToMeOnly(checked)
        }
        content.addView(assignedToMeFilter, spaced())
        content.addView(label("Saved queue views", 13f, INK, true), spaced())
        content.addView(button("বর্তমান filters save করুন") {
            val name = EditText(context).apply { hint = "Saved view name" }
            AlertDialog.Builder(context).setTitle("Save queue view").setView(name)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save") { _, _ -> actions.saveCurrentOrderView(name.text.toString().trim()) }
                .show()
        }, spaced())
        content.addView(savedViewsContainer, spaced())
        content.addView(label("SLA due / overdue queue", 13f, INK, true), spaced())
        content.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(button("All") { actions.loadOrderSlaQueue("all") })
            addView(button("Due") { actions.loadOrderSlaQueue("due") })
            addView(button("Overdue") { actions.loadOrderSlaQueue("overdue") })
            addView(button("Resolved") { actions.loadOrderSlaQueue("resolved") })
        }, spaced())
        content.addView(slaQueueView, spaced())
        content.addView(label("Bulk order operations • dry-run required", 13f, INK, true), spaced())
        content.addView(button("Preview assign selected to me") {
            requestBulkOperationReason("assign_to_me", emptyMap())
        }, spaced())
        content.addView(button("Preview priority update") {
            val priorities = arrayOf("low", "normal", "high", "urgent")
            AlertDialog.Builder(context).setTitle("Bulk priority")
                .setItems(priorities) { _, index ->
                    requestBulkOperationReason("set_priority", mapOf("priority" to priorities[index]))
                }.setNegativeButton("Cancel", null).show()
        }, spaced())
        content.addView(button("Preview replace tags") {
            val tags = EditText(context).apply { hint = "Comma separated tags" }
            val reason = EditText(context).apply { hint = "Reason for bulk tags update" }
            val form = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(tags); addView(reason) }
            AlertDialog.Builder(context).setTitle("Bulk tags").setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Preview") { _, _ ->
                    actions.previewBulkOperation("replace_tags", mapOf(
                        "tags" to tags.text.toString(), "reason" to reason.text.toString()
                    ))
                }.show()
        }, spaced())
        content.addView(button("Clear bulk selection") { actions.clearBulkSelection() }, spaced())
        content.addView(bulkPreviewView, spaced())
        content.addView(label("Bulk operation history", 12f, INK, true), spaced())
        content.addView(bulkHistoryView, spaced())
        content.addView(label(context.getString(R.string.own_orders_delivery_exception_title), 14f, INK, true), spaced())
        content.addView(deliveryExceptionSearch, spaced())
        content.addView(deliveryExceptionOutcome, spaced())
        content.addView(button(context.getString(R.string.own_orders_delivery_exception_search_button)) {
            actions.loadDeliveryExceptions(deliveryExceptionSearch.text.toString(), deliveryExceptionOutcome.selectedItem.toString())
        }, spaced())
        content.addView(deliveryExceptionQueueView, spaced())
        content.addView(button(context.getString(R.string.own_orders_delivery_exception_load_more)) { actions.loadMoreDeliveryExceptions() }, spaced())
        content.addView(button("লোড হওয়া Own orders CSV শেয়ার") { shareOrders() }, spaced())
        content.addView(rows, spaced())
        addView(content)
    }

    fun render(state: OwnOrdersState) {
        currentState = state
        status.text = when {
            state.loading -> "নিজস্ব অর্ডার লোড হচ্ছে…"
            state.loadingMore -> "আরও অর্ডার লোড হচ্ছে…"
            state.permissionDenied -> "এই কাজের অনুমতি নেই।"
            state.error != null -> "অর্ডার লোডে সমস্যা: ${state.error}"
            else -> "লোড করা ${state.orders.size}টি সম্পূর্ণ Own Business অর্ডার"
        }
        status.setTextColor(if (state.error != null || state.permissionDenied) DANGER else MUTED)
        summary.text = buildString {
            append("দেখানো: ${state.visibleOrders.size}টি • মোট লোড: ${state.orders.size}টি\nঅর্ডারের total_amount নগদ সংগ্রহ বা স্বীকৃত revenue নয়।")
            state.stockOperationMessage?.let { append("\n✓ $it") }
            state.stockOperationError?.let { append("\nসমস্যা: $it") }
            state.lifecycleActionMessage?.let { append("\n✓ $it") }
            state.lifecycleActionError?.let { append("\nLifecycle error: $it") }
            if (state.exportLoading) append("\nExport তৈরি হচ্ছে…")
            state.exportError?.let { append("\nExport error: $it") }
        }
        summary.setTextColor(INK)

        filters.removeAllViews()
        addFilter("সব", "all", state.selectedStatus)
        state.availableStatuses.forEach { value -> addFilter(value, value, state.selectedStatus) }

        priorityFilters.removeAllViews()
        listOf("all", "low", "normal", "high", "urgent").forEach { value ->
            priorityFilters.addView(button(if (state.selectedPriority == value) "✓ $value" else value) {
                actions.filterPriority(value)
            })
        }
        slaFilters.removeAllViews()
        listOf("all", "due", "overdue", "resolved").forEach { value ->
            slaFilters.addView(button(if (state.selectedSlaFilter == value) "✓ $value" else value) {
                actions.filterSla(value)
            })
        }
        updatingAssignedFilter = true
        assignedToMeFilter.isChecked = state.assignedToMeOnly
        updatingAssignedFilter = false
        savedViewsContainer.removeAllViews()
        if (state.savedViewsLoading) savedViewsContainer.addView(label("Saved views লোড হচ্ছে…", 11f, MUTED))
        state.savedViewsError?.let { savedViewsContainer.addView(label(it, 11f, DANGER)) }
        state.savedViews.forEach { view ->
            val item = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            item.addView(button("${view.name} • ${view.statusFilter}/${view.priorityFilter}/${view.slaFilter}${if (view.assignedToMe) " • mine" else ""}") {
                actions.applySavedOrderView(view)
            }, LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            item.addView(button("Delete") { actions.deleteSavedOrderView(view.id) })
            savedViewsContainer.addView(item, spaced())
        }

        bulkPreviewView.removeAllViews()
        bulkPreviewView.addView(label(
            "Selected: ${state.selectedOrderIds.size}/100",
            12f, INK, true
        ))
        state.bulkOperationError?.let { bulkPreviewView.addView(label(it, 11f, DANGER)) }
        if (state.bulkOperationLoading) bulkPreviewView.addView(label("Bulk dry-run/apply চলছে…", 11f, MUTED))
        state.bulkOperationJob?.let { job ->
            bulkPreviewView.addView(label(
                "Bulk job ${job.id} • ${job.action} • ${job.status} • eligible ${job.eligibleRows} • blocked ${job.blockedRows} • applied ${job.appliedRows} • failed ${job.failedRows}",
                12f, INK, true
            ))
            job.rows.forEach { row ->
                bulkPreviewView.addView(label(
                    "Row ${row.rowNumber} • #${row.orderId} • ${row.status} • ${row.reason} ${row.error}",
                    11f, if (row.status in setOf("blocked", "failed")) DANGER else MUTED
                ))
            }
            if (job.status == "previewed" && job.eligibleRows > 0) {
                bulkPreviewView.addView(button("Confirm and apply ${job.eligibleRows} eligible rows") {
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
                "Order \${exception.orderId} • \${exception.latestOutcome.ifBlank { exception.shipmentStatus }}",
                12f, INK, true
            ))
            item.addView(label(
                "\${exception.carrier} • \${exception.trackingReference}\nAttempts: \${exception.attemptCount} • \${exception.lastAttemptAt}\nPOD attachment: \${exception.evidenceAttachmentId ?: "None"}\n\${exception.latestNote}",
                10f, MUTED
            ))
            item.addView(button(context.getString(R.string.own_orders_delivery_exception_open)) { actions.openOrderDetail(exception.orderId) })
            deliveryExceptionQueueView.addView(item, spaced())
        }
        if (state.deliveryExceptionHasMore) {
            deliveryExceptionQueueView.addView(label(
                "Showing \${state.deliveryExceptions.size} of \${state.deliveryExceptionTotalCount}",
                10f, MUTED
            ))
        }
        bulkHistoryView.removeAllViews()
        if (state.bulkOperationHistory.isEmpty()) {
            bulkHistoryView.addView(label("কোনো bulk operation history নেই।", 11f, MUTED))
        } else {
            state.bulkOperationHistory.forEach { job ->
                val item = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                item.addView(button(
                    "${job.id.take(8)} • ${job.action} • ${job.status} • ${job.appliedRows}/${job.totalRows} • ${job.createdAt.replace("T", " ").take(16)}"
                ) { actions.openBulkOperationJob(job.id) }, LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                item.addView(button("CSV") { actions.exportBulkOperationJob(job.id) })
                bulkHistoryView.addView(item, spaced())
            }
        }
        slaQueueView.removeAllViews()
        if (state.slaQueueLoading) {
            slaQueueView.addView(label("SLA queue লোড হচ্ছে…", 11f, MUTED))
        } else if (state.slaQueueRows.isEmpty()) {
            slaQueueView.addView(label("এই filter-এ SLA order নেই।", 11f, MUTED))
        } else {
            state.slaQueueRows.take(30).forEach { sla ->
                slaQueueView.addView(button(
                    "#${sla.orderId} • ${sla.customerName} • ${sla.dueAt.replace("T", " ").take(16)} • ${if (sla.isOverdue) "OVERDUE" else sla.status} • L${sla.escalationLevel}"
                ) { actions.openOrderDetail(sla.orderId) })
            }
        }
        rows.removeAllViews()
        if (state.loading) {
            rows.addView(label("অর্ডার লোড হচ্ছে…", 14f, MUTED))
            return
        }
        if (state.permissionDenied || (state.error != null && state.orders.isEmpty())) return
        if (state.visibleOrders.isEmpty()) {
            rows.addView(label(
                if (state.orders.isEmpty()) "এখনও কোনো সম্পূর্ণ Own Business অর্ডার পাওয়া যায়নি।"
                else "এই অনুসন্ধান বা ফিল্টারে কোনো অর্ডার মেলেনি।",
                14f, MUTED
            ))
            return
        }
        state.visibleOrders.forEach { order -> rows.addView(orderCard(order), spaced()) }
        if (state.hasMore) {
            loadMoreButton.isEnabled = !state.loadingMore
            loadMoreButton.text = if (state.loadingMore) "লোড হচ্ছে…" else "আরও অর্ডার লোড করুন"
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
        addView(label("Order #${order.id}", 16f, INK, true))
        val selection = CheckBox(context).apply {
            text = "Select for bulk operation"
            isChecked = currentState.selectedOrderIds.contains(order.id)
        }
        selection.setOnCheckedChangeListener { _, checked ->
            actions.selectOrderForBulk(order.id, checked)
        }
        addView(selection)
        addView(label(order.customerName.ifBlank { "নাম উল্লেখ নেই" }, 14f, INK))
        addView(label("${order.phone} • ${order.status}", 12f, MUTED))
        addView(label("${order.itemCount} ইউনিট • ${money(order.totalAmount)}", 14f, INK, true))
        addView(label(order.createdAt, 11f, MUTED))
        addView(button("বিস্তারিত ও অপারেশন খুলুন") { actions.openOrderDetail(order.id) })
        val busy = currentState.stockOperationOrderId == order.id
        addView(button(if (busy) "স্টক অপারেশন চলছে…" else "স্টক সংরক্ষণ করুন") {
            actions.reserveStock(order.id)
        }.apply { isEnabled = !busy })
        addView(button("Reservation release") {
            requestRelease(order)
        }.apply { isEnabled = !busy })
        if (canConsumeStock) {
            addView(button("সংরক্ষিত স্টক inventory থেকে কাটুন") {
                confirmConsume(order)
            }.apply { isEnabled = !busy })
        }
        addView(button("Reservation history ও stock availability") {
            actions.loadStockSnapshot(order.id)
        })
        if (currentState.stockSnapshotLoadingOrderId == order.id) {
            addView(label("Reservation history লোড হচ্ছে…", 12f, MUTED))
        }
        currentState.stockSnapshotErrors[order.id]?.let {
            addView(label("History error: $it", 12f, DANGER))
        }
        addView(button("Order lifecycle ও status history") {
            actions.loadLifecycle(order.id)
        })
        addView(button("Assignment, priority, tags ও internal notes") {
            actions.loadOrderOperations(order.id)
        })
        if (currentState.operationLoadingOrderId == order.id) {
            addView(label("Order queue operations লোড হচ্ছে…", 12f, MUTED))
        }
        currentState.operationErrors[order.id]?.let { addView(label("Operations error: $it", 12f, DANGER)) }
        currentState.operationMessages[order.id]?.let { addView(label(it, 12f, INK)) }
        currentState.operationSnapshots[order.id]?.let { operations ->
            addView(label(
                "Assigned: ${operations.assigneeId?.takeLast(8) ?: "Unassigned"} • Priority: ${operations.priority} • Tags: ${operations.tags.joinToString()} • v${operations.version}",
                12f, INK, true
            ))
            val operationBusy = currentState.operationActionOrderId == order.id
            addView(button(if (operations.assigneeId == null) "Assign to me" else "Unassign from me") {
                requestOperationsUpdate(
                    order, operations,
                    assigneeId = null, assignToMe = operations.assigneeId == null,
                    priority = operations.priority, tags = operations.tags,
                    actionLabel = if (operations.assigneeId == null) "Assign to me" else "Unassign"
                )
            }.apply { isEnabled = !operationBusy })
            addView(button("Priority পরিবর্তন") {
                val priorities = arrayOf("low", "normal", "high", "urgent")
                AlertDialog.Builder(context)
                    .setTitle("Order priority")
                    .setItems(priorities) { _, index ->
                        requestOperationsUpdate(
                            order, operations, operations.assigneeId, false,
                            priorities[index], operations.tags, "Priority changed"
                        )
                    }.setNegativeButton("বাতিল", null).show()
            }.apply { isEnabled = !operationBusy })
            val tagsInput = EditText(context).apply {
                hint = "Tags comma দিয়ে লিখুন"
                setText(operations.tags.joinToString(", "))
            }
            addView(tagsInput)
            addView(button("Queue tags সংরক্ষণ") {
                val tags = tagsInput.text.toString().split(",").map(String::trim).filter(String::isNotBlank).distinct()
                requestOperationsUpdate(
                    order, operations, operations.assigneeId, false,
                    operations.priority, tags, "Queue tags updated"
                )
            }.apply { isEnabled = !operationBusy })
            val noteInput = EditText(context).apply {
                hint = "Internal-only order note"
                setSingleLine(false)
            }
            addView(noteInput)
            addView(button(if (operationBusy) "Note সংরক্ষণ হচ্ছে…" else "Internal note যোগ করুন") {
                val note = noteInput.text.toString().trim()
                if (note.isNotBlank()) actions.addOrderInternalNote(order.id, note)
            }.apply { isEnabled = !operationBusy })
            operations.notes.take(8).forEach { note ->
                addView(label("Internal note • ${note.createdAt} • ${note.note}", 11f, MUTED))
            }
            operations.events.take(12).forEach { event ->
                addView(label(
                    "${event.eventType} • ${event.createdAt} • ${event.reason}",
                    10f, MUTED
                ))
            }
        }
        addView(button("Order evidence / attachments") { actions.loadOrderAttachments(order.id) })
        addView(button("＋ Evidence upload") { actions.selectOrderAttachment(order.id) })
        if (currentState.attachmentLoadingOrderId == order.id) addView(label("Order evidence লোড/upload হচ্ছে…", 11f, MUTED))
        currentState.attachmentErrors[order.id]?.let { addView(label("Evidence error: $it", 11f, DANGER)) }
        currentState.orderAttachments[order.id].orEmpty().forEach { attachment ->
            addView(label(
                "${attachment.fileName} • ${attachment.mimeType} • ${attachment.byteSize} bytes • ${attachment.uploadedAt}",
                11f, INK
            ))
            addView(button("Secure download") { actions.downloadOrderAttachment(attachment.id) })
            currentState.attachmentDownloadErrors[attachment.id]?.let { addView(label(it, 10f, DANGER)) }
        }
        addView(button("SLA target ও escalation") { actions.loadOrderSla(order.id) })
        if (currentState.slaLoadingOrderId == order.id) addView(label("SLA state লোড হচ্ছে…", 12f, MUTED))
        currentState.slaErrors[order.id]?.let { addView(label("SLA error: $it", 12f, DANGER)) }
        currentState.slaSnapshots[order.id]?.let { sla ->
            addView(label(
                "SLA • ${sla.status} • due ${sla.dueAt.orEmpty()} • ${if (sla.isOverdue) "OVERDUE" else "not overdue"} • escalation L${sla.escalationLevel} • v${sla.version}",
                12f, if (sla.isOverdue) DANGER else INK, true
            ))
            addView(button("SLA target set/update") { requestSlaTarget(order, sla) })
            if (sla.status == "open") {
                addView(button("Manual escalation") { requestSlaEscalation(order, sla) })
                addView(button("SLA resolve") { requestSlaResolution(order, sla, true) })
            } else if (sla.status == "resolved") {
                addView(button("SLA reopen") { requestSlaResolution(order, sla, false) })
            }
            sla.events.take(8).forEach { event ->
                addView(label("SLA ${event.eventType} • ${event.createdAt} • ${event.reason}", 10f, MUTED))
            }
        }
        if (currentState.lifecycleLoadingOrderId == order.id) {
            addView(label("Order lifecycle লোড হচ্ছে…", 12f, MUTED))
        }
        currentState.lifecycleErrors[order.id]?.let {
            addView(label("Lifecycle error: $it", 12f, DANGER))
        }
        currentState.lifecycleSnapshots[order.id]?.let { lifecycle ->
            addView(label(
                "Canonical status: ${lifecycle.status} • Version ${lifecycle.version}",
                13f, INK, true
            ))
            val nextStatuses = when (lifecycle.status) {
                "pending" -> listOf("confirmed", "cancelled")
                "confirmed" -> listOf("processing", "cancelled")
                "processing" -> listOf("packed", "cancelled")
                "packed" -> listOf("dispatched", "cancelled")
                "dispatched" -> listOf("delivered")
                else -> emptyList()
            }
            nextStatuses.forEach { next ->
                val busy = currentState.lifecycleActionOrderId == order.id
                addView(button("Status → ${next.replaceFirstChar { it.uppercase() }}") {
                    requestStatusTransition(order, next)
                }.apply { isEnabled = !busy })
            }
            lifecycle.events.forEach { event ->
                val actor = event.actorId.takeLast(6).takeIf(String::isNotBlank)
                    ?.let { " • actor …$it" }.orEmpty()
                addView(label(
                    "${event.fromStatus.ifBlank { "শুরু" }} → ${event.toStatus} • v${event.version} • ${event.createdAt}$actor" +
                        event.reason.takeIf(String::isNotBlank)?.let { "\nকারণ: $it" }.orEmpty(),
                    11f, MUTED
                ))
            }
        }
        currentState.stockSnapshots[order.id]?.let { snapshot ->
            addView(label("Stock availability", 13f, INK, true))
            snapshot.stock.forEach { stock ->
                addView(label(
                    "${stock.productTitle}: হাতে ${stock.onHand} • সংরক্ষিত ${stock.reserved} • ব্যবহারযোগ্য ${stock.available}",
                    12f, MUTED
                ))
            }
            addView(label("Reservation timeline", 13f, INK, true))
            snapshot.reservations.forEach { reservation ->
                addView(label(
                    "${reservation.productTitle} × ${reservation.quantity} • ${reservation.status} • Expiry: ${reservation.expiresAt}",
                    12f, MUTED
                ))
            }
            snapshot.events.forEach { event ->
                val actor = event.actorId.takeLast(6).takeIf(String::isNotBlank)?.let { " • actor …$it" }.orEmpty()
                addView(label(
                    "${event.eventType} × ${event.quantity} • ${event.createdAt}$actor" +
                        event.reason.takeIf(String::isNotBlank)?.let { "\nকারণ: $it" }.orEmpty(),
                    11f, MUTED
                ))
            }
        }
    }

    private fun requestBulkOperationReason(action: String, payload: Map<String, String>) {
        val reason = EditText(context).apply { hint = "Bulk operation reason (3–500 characters)" }
        AlertDialog.Builder(context).setTitle("Bulk operation dry-run").setView(reason)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Preview") { _, _ ->
                actions.previewBulkOperation(action, payload + ("reason" to reason.text.toString().trim()))
            }.show()
    }

    private fun requestSlaTarget(
        order: OwnOrder,
        snapshot: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaSnapshot
    ) {
        val due = EditText(context).apply {
            hint = "2026-12-31T18:30:00+06:00"
            setText(snapshot.dueAt.orEmpty())
        }
        val reason = EditText(context).apply { hint = "SLA target reason" }
        val form = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(due); addView(reason) }
        AlertDialog.Builder(context).setTitle("Set order SLA target").setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                actions.setOrderSla(order.id, due.text.toString().trim(), snapshot.version, reason.text.toString().trim())
            }.show()
    }

    private fun requestSlaEscalation(
        order: OwnOrder,
        snapshot: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaSnapshot
    ) {
        val reason = EditText(context).apply { hint = "Escalation reason" }
        AlertDialog.Builder(context).setTitle("Manual SLA escalation").setView(reason)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Escalate") { _, _ ->
                actions.escalateOrderSla(order.id, snapshot.version, reason.text.toString().trim())
            }.show()
    }

    private fun requestSlaResolution(
        order: OwnOrder,
        snapshot: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaSnapshot,
        resolved: Boolean
    ) {
        val reason = EditText(context).apply { hint = "Resolution / reopen reason" }
        AlertDialog.Builder(context).setTitle(if (resolved) "Resolve SLA" else "Reopen SLA")
            .setView(reason).setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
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
        val reason = EditText(context).apply { hint = "কারণ (৩–৫০০ অক্ষর)" }
        AlertDialog.Builder(context)
            .setTitle(actionLabel)
            .setMessage("Order #${order.id} • Version ${snapshot.version}")
            .setView(reason)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ") { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.length in 3..500) {
                    actions.updateOrderOperations(
                        order.id, assigneeId, assignToMe, priority, tags, snapshot.version, value
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage("কারণ ৩–৫০০ অক্ষরের মধ্যে হতে হবে।")
                        .setPositiveButton("ঠিক আছে", null).show()
                }
            }.show()
    }

    private fun requestStatusTransition(order: OwnOrder, nextStatus: String) {
        val reason = EditText(context).apply {
            hint = "Status পরিবর্তনের কারণ"
            setSingleLine(false)
        }
        AlertDialog.Builder(context)
            .setTitle("Order status পরিবর্তন")
            .setMessage("অর্ডার #${order.id}: ${nextStatus}. Status transition-এর সঙ্গে stock, payment বা delivery স্বয়ংক্রিয়ভাবে পরিবর্তিত হবে না।")
            .setView(reason)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("পরিবর্তন করুন") { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) actions.transitionStatus(order.id, nextStatus, value)
                else AlertDialog.Builder(context)
                    .setMessage("Status পরিবর্তনের কারণ লিখতে হবে।")
                    .setPositiveButton("ঠিক আছে", null)
                    .show()
            }
            .show()
    }

    private fun requestRelease(order: OwnOrder) {
        val reason = EditText(context).apply {
            hint = "Reservation release করার কারণ"
            setSingleLine(false)
        }
        AlertDialog.Builder(context)
            .setTitle("স্টক reservation release")
            .setMessage("অর্ডার #${order.id}-এর সক্রিয় reservation মুক্ত হবে।")
            .setView(reason)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Release") { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) actions.releaseStock(order.id, value)
                else AlertDialog.Builder(context)
                    .setMessage("Release-এর কারণ লিখতে হবে।")
                    .setPositiveButton("ঠিক আছে", null)
                    .show()
            }
            .show()
    }

    private fun confirmConsume(order: OwnOrder) {
        AlertDialog.Builder(context)
            .setTitle("Own stock deduction")
            .setMessage(
                "অর্ডার #${order.id}-এর unexpired reservation অনুযায়ী Own Business-এর on-hand stock কমবে এবং inventory adjustment ledger-এ entry হবে। এই কাজ ফেরত নেওয়া যাবে না; correction হলে আলাদা stock adjustment লাগবে।"
            )
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Stock consume") { _, _ -> actions.consumeStock(order.id) }
            .show()
    }

    private fun showDetails(order: OwnOrder) {
        val text = buildString {
            appendLine("অর্ডার: ${order.id}")
            appendLine("গ্রাহক: ${order.customerName}")
            appendLine("ফোন: ${order.phone}")
            appendLine("ঠিকানা: ${order.address}")
            appendLine("স্ট্যাটাস: ${order.status}")
            appendLine("পেমেন্ট মাধ্যম: ${order.paymentMethod}")
            appendLine("অর্ডার total_amount: ${money(order.totalAmount)}")
            appendLine("এটি Cash Received বা Revenue নয়।")
            appendLine()
            appendLine("পণ্যসমূহ")
            order.items.forEach { item ->
                appendLine("• ${item.title} × ${item.quantity}" +
                    (item.selectedSize.takeIf(String::isNotBlank)?.let { " • Size $it" } ?: "") +
                    (item.selectedColor.takeIf(String::isNotBlank)?.let { " • Color $it" } ?: ""))
            }
            if (order.deliveryZone.isNotBlank()) appendLine("\nDelivery zone: ${order.deliveryZone}")
            if (order.courierInfo.isNotEmpty()) {
                appendLine("\nSaved courier information")
                order.courierInfo.forEach { (key, value) -> appendLine("$key: $value") }
            }
            if (order.refundStatus.isNotBlank()) appendLine("\nRefund status: ${order.refundStatus}")
            if (order.refundReason.isNotBlank()) appendLine("Refund reason: ${order.refundReason}")
            if (order.statusHistory.isNotEmpty()) {
                appendLine("\nStatus history")
                order.statusHistory.forEach { appendLine("• ${it.status} ${it.at}") }
            }
        }
        AlertDialog.Builder(context)
            .setTitle("Own Order Details")
            .setMessage(text)
            .setPositiveButton("বন্ধ", null)
            .show()
    }

    private fun shareOrders() {
        val from = EditText(context).apply { hint = "From ISO timestamp (optional, with offset)" }
        val to = EditText(context).apply { hint = "To ISO timestamp (optional, with offset)" }
        val statusFilter = EditText(context).apply {
            hint = "Status (all/pending/confirmed/processing...)"
            setText(currentState.selectedStatus)
        }
        val reason = EditText(context).apply { hint = "Export reason (3–500 characters)" }
        val safeColumns = listOf(
            "order_id" to true, "status" to true, "created_at" to true,
            "total_amount" to true, "item_count" to true, "payment_method" to false
        )
        val piiColumns = listOf("customer_name", "phone", "address")
        val safeChecks = safeColumns.map { (column, checked) ->
            CheckBox(context).apply { text = column; isChecked = checked }
        }
        val piiChecks = piiColumns.map { column -> CheckBox(context).apply { text = "$column • sensitive"; isChecked = false } }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(from); addView(to); addView(statusFilter)
            addView(label("Default non-PII columns", 12f, INK, true))
            safeChecks.forEach { addView(it) }
            addView(label("Sensitive fields • explicit PII grant required", 12f, DANGER, true))
            piiChecks.forEach { addView(it) }
            addView(reason)
        }
        AlertDialog.Builder(context).setTitle("Own order export • audited")
            .setView(ScrollView(context).apply { addView(form) })
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create CSV") { _, _ ->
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
