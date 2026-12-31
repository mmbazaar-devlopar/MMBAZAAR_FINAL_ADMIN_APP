package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderQueueItem
import com.mmbazaar.admin.feature.supplier.domain.SupplierFulfillmentEvidence
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** Supplier-owned queue. Tracking metadata is editable; supplier lifecycle status and customer orders are never mutated here. */
class SupplierOrdersActivity : ScopedPreferencesActivity() {
    override fun preferencesScopeKey(): String = "supplier"

    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val rows = mutableListOf<SupplierOrderQueueItem>()
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private lateinit var search: EditText
    private lateinit var supplierFilter: Spinner
    private lateinit var statusFilter: Spinner
    private var supplierOptions: List<Pair<String, String>> = emptyList()
    private var query = ""
    private var selectedSupplier = ""
    private var selectedStatus = "all"
    private var suppressFilters = false
    private var loading = false
    private var loadingMore = false
    private var hasMoreOrders = true
    private var nextOrderOffset = 0
    private var pendingEvidenceRow: SupplierOrderQueueItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) {
            finish()
            return
        }
        buildScreen()
        load()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildScreen() {
        window.statusBarColor = BACKGROUND
        window.navigationBarColor = BACKGROUND
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setBackgroundColor(BACKGROUND)
        }
        root.addView(SupplierBusinessNavigation.header(this, "সাপ্লায়ার অর্ডার"))
        root.addView(text("প্রতিটি customer order-এর supplier-wise পণ্য ও tracking record দেখুন। শুধু order-time supplierId snapshotযুক্ত item দেখানো হয়; snapshot না থাকলে current catalogue দেখে supplier অনুমান করা হয় না।", 12f, MUTED))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("ফিরে যান") { finish() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("রিফ্রেশ") { load() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("CSV এক্সপোর্ট") { shareCsv() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(actions)
        search = EditText(this).apply {
            hint = "অর্ডার ID, কাস্টমার, সাপ্লায়ার, পণ্য বা tracking খুঁজুন"
            setSingleLine(true)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    query = s?.toString().orEmpty()
                    render()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        val filters = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        supplierFilter = Spinner(this)
        statusFilter = Spinner(this)
        filters.addView(supplierFilter, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(5) })
        filters.addView(statusFilter, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(5) })
        root.addView(filters)
        bindFilters()
        status = text("লোড হচ্ছে…", 13f, MUTED)
        root.addView(status)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun bindFilters() {
        supplierFilter.onItemSelectedListener = listener { position ->
            if (!suppressFilters) {
                selectedSupplier = supplierOptions.getOrNull(position)?.first.orEmpty()
                render()
            }
        }
        statusFilter.adapter = adapter(listOf(
            "সব স্ট্যাটাস", "Tracking রেকর্ড নেই", "অর্ডার হয়নি", "অর্ডার হয়েছে", "প্রসেসিং", "শিপড", "ডেলিভার্ড", "বাতিল", "রিটার্ন"
        ))
        statusFilter.onItemSelectedListener = listener { position ->
            if (!suppressFilters) {
                selectedStatus = listOf("all", "unrecorded", "not_ordered", "ordered", "processing", "shipped", "delivered", "cancelled", "returned")
                    .getOrElse(position) { "all" }
                render()
            }
        }
    }

    private fun load() {
        if (loading || loadingMore) return
        loading = true
        nextOrderOffset = 0
        hasMoreOrders = true
        status.text = "সাপ্লায়ার অর্ডার ও tracking তথ্য লোড হচ্ছে…"
        scope.launch {
            runCatching { requireNotNull(app.supplierOrderRepository).fetchQueuePage(0, PAGE_SIZE) }
                .onSuccess { page ->
                    rows.clear()
                    rows.addAll(page.rows.distinctBy { it.orderId to it.supplierId })
                    nextOrderOffset = page.nextOrderOffset
                    hasMoreOrders = page.hasMore
                    updateSupplierOptions()
                    renderFilters()
                    render()
                }
                .onFailure { failure ->
                    status.text = "লোড করা যায়নি: ${failure.message ?: "অজানা সমস্যা"}"
                    list.removeAllViews()
                    list.addView(text("সাপ্লায়ার অর্ডারের তথ্য পাওয়া যায়নি। অনুমতি ও সংযোগ যাচাই করে রিফ্রেশ করুন।", 14f, ERROR))
                }
            loading = false
        }
    }

    private fun loadMore() {
        if (loading || loadingMore || !hasMoreOrders) return
        loadingMore = true
        render()
        status.text = "আরও supplier order লোড হচ্ছে…"
        scope.launch {
            runCatching {
                requireNotNull(app.supplierOrderRepository).fetchQueuePage(nextOrderOffset, PAGE_SIZE)
            }.onSuccess { page ->
                val known = rows.mapTo(mutableSetOf()) { it.orderId to it.supplierId }
                rows.addAll(page.rows.filter { known.add(it.orderId to it.supplierId) })
                nextOrderOffset = page.nextOrderOffset
                hasMoreOrders = page.hasMore
                updateSupplierOptions()
                renderFilters()
            }.onFailure { failure ->
                status.text = "আরও supplier order লোড করা যায়নি: ${failure.message ?: "অজানা সমস্যা"}"
            }
            loadingMore = false
            render()
        }
    }

    private fun updateSupplierOptions() {
        supplierOptions = listOf("" to "সব সাপ্লায়ার") +
            rows.map { it.supplierId to it.supplierName }.distinctBy { it.first }
                .sortedBy { it.second.lowercase(Locale.ROOT) }
    }

    private fun renderFilters() {
        suppressFilters = true
        supplierFilter.adapter = adapter(supplierOptions.map { it.second })
        supplierFilter.setSelection(supplierOptions.indexOfFirst { it.first == selectedSupplier }.coerceAtLeast(0))
        statusFilter.setSelection(listOf("all", "unrecorded", "not_ordered", "ordered", "processing", "shipped", "delivered", "cancelled", "returned")
            .indexOf(selectedStatus).coerceAtLeast(0))
        suppressFilters = false
    }

    private fun visibleRows(): List<SupplierOrderQueueItem> {
        val needle = query.trim().lowercase(Locale.ROOT)
        return rows.filter { row ->
            (selectedSupplier.isBlank() || row.supplierId == selectedSupplier) &&
                (selectedStatus == "all" || row.supplierStatus == selectedStatus) &&
                (needle.isBlank() || listOf(
                    row.orderId, row.supplierName, row.supplierOrderId, row.supplierStatus,
                    row.courier, row.trackingId, row.customerName, row.customerPhone,
                    row.customerAddress, row.productSummary
                ).any { it.lowercase(Locale.ROOT).contains(needle) })
        }
    }

    private fun render() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val visible = visibleRows()
        val delivered = rows.count { it.supplierStatus == "delivered" }
        val unrecorded = rows.count { it.supplierStatus == "unrecorded" }
        val pending = rows.count { it.supplierStatus == "not_ordered" }
        list.addView(text("মোট supplier-order: ${rows.size}  •  Tracking রেকর্ড নেই: $unrecorded  •  অর্ডার হয়নি: $pending  •  Delivered: $delivered", 12f, MUTED))
        list.addView(text("ফিল্টার ফলাফল: ${visible.size}", 13f, INK, true))
        if (visible.isEmpty()) {
            list.addView(text(
                if (rows.isEmpty()) "এখনো কোনো supplier product order পাওয়া যায়নি।"
                else "লোড করা অর্ডারের মধ্যে ফল পাওয়া যায়নি। আরও অর্ডার লোড করে অনুসন্ধান করুন।",
                14f, MUTED
            ))
            if (hasMoreOrders) list.addView(button(if (loadingMore) "লোড হচ্ছে…" else "আরও অর্ডার লোড করুন") { loadMore() }.apply {
                isEnabled = !loadingMore
            }, LinearLayout.LayoutParams(-1, dp(46)))
            status.text = "লোড করা ${rows.size}টি supplier-order"
            return
        }
        visible.forEach { row ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            card.addView(text("${row.supplierName}  •  #${row.orderId.take(12)}", 16f, INK, true))
            card.addView(text("কাস্টমার: ${row.customerName.ifBlank { "নাম নেই" }}  •  ${row.customerPhone}", 12f, MUTED))
            card.addView(text("পণ্য (${row.itemQuantity}টি): ${row.productSummary.replace("\n", "  |  ")}", 12f, INK))
            card.addView(text("Customer order: ${row.orderStatus.ifBlank { "—" }}  •  Supplier status: ${statusLabel(row.supplierStatus)}", 12f, statusColor(row.supplierStatus)))
            card.addView(text("Supplier order ID: ${row.supplierOrderId.ifBlank { "এখনো দেওয়া হয়নি" }}", 12f, MUTED))
            val tracking = listOf(row.courier, row.trackingId).filter(String::isNotBlank).joinToString(" • ")
            if (tracking.isNotBlank()) card.addView(text("Tracking: $tracking", 12f, MUTED))
            card.addView(button("বিস্তারিত") { showDetails(row) }, LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(6) })
            card.addView(button("Lifecycle status update") { showLifecycleTransitionDialog(row) }, LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })
            card.addView(button("Lifecycle history") { showLifecycleHistory(row) }, LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })
            card.addView(button("Tracking তথ্য সম্পাদনা") { editTrackingDetails(row) }, LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })
            card.addView(button("Fulfilment evidence / documents") { showFulfillmentEvidence(row) }, LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(5) })
            list.addView(card)
        }
        if (hasMoreOrders) list.addView(button(if (loadingMore) "লোড হচ্ছে…" else "আরও অর্ডার লোড করুন") { loadMore() }.apply {
            isEnabled = !loadingMore
        }, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(6) })
        status.text = "লোড করা ${rows.size}টি supplier-order • ফিল্টার ফলাফল ${visible.size}টি"
    }

    private fun showDetails(row: SupplierOrderQueueItem) {
        val details = buildString {
            appendLine("Supplier: ${row.supplierName}")
            appendLine("Customer order ID: ${row.orderId}")
            appendLine("Supplier order ID: ${row.supplierOrderId.ifBlank { "এখনো দেওয়া হয়নি" }}")
            appendLine("Supplier status: ${statusLabel(row.supplierStatus)}")
            appendLine("Order-time supplier product delivery charge: ৳${row.supplierDeliveryChargeTotal.toPlainString()}")
            appendLine("Customer order status: ${row.orderStatus}")
            appendLine()
            appendLine("Customer: ${row.customerName}")
            appendLine("Phone: ${row.customerPhone}")
            appendLine("Address: ${row.customerAddress}")
            appendLine()
            appendLine("Products:")
            row.items.forEach { item ->
                append("• ${item.title} × ${item.quantity}")
                if (item.size.isNotBlank()) append(" | Size: ${item.size}")
                if (item.color.isNotBlank()) append(" | Color: ${item.color}")
                appendLine()
            }
            appendLine()
            appendLine("Courier: ${row.courier.ifBlank { "—" }}")
            appendLine("Tracking ID: ${row.trackingId.ifBlank { "—" }}")
            appendLine("Last updated: ${row.updatedAt.ifBlank { "—" }}")
            if (row.note.isNotBlank()) {
                appendLine()
                appendLine("Internal note:")
                appendLine(row.note)
            }
        }
        val body = TextView(this).apply {
            text = details
            textSize = 14f
            setTextColor(INK)
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Supplier order details")
            .setView(ScrollView(this).apply { addView(body) })
            .setPositiveButton("বন্ধ", null)
        if (canForwardToSupplier(row)) {
            dialog.setNeutralButton("WhatsApp-এ অর্ডার পাঠান") { _, _ -> forwardToSupplier(row) }
        } else {
            body.append("\\n\\nForwarding বন্ধ: order terminal অথবা supplier order ইতোমধ্যে tracked।")
        }
        dialog.show()
    }


    private fun editTrackingDetails(row: SupplierOrderQueueItem) {
        val supplierOrderId = EditText(this).apply {
            hint = "Supplier order ID"
            setSingleLine(true)
            setText(row.supplierOrderId)
        }
        val courier = EditText(this).apply {
            hint = "Courier / delivery provider"
            setSingleLine(true)
            setText(row.courier)
        }
        val trackingId = EditText(this).apply {
            hint = "Tracking ID"
            setSingleLine(true)
            setText(row.trackingId)
        }
        val note = EditText(this).apply {
            hint = "Internal note"
            minLines = 2
            maxLines = 4
            setText(row.note)
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
            addView(supplierOrderId)
            addView(courier)
            addView(trackingId)
            addView(note)
            addView(text("নতুন tracking record হলে status 'not_ordered' থাকবে; existing record-এর status অপরিবর্তিত থাকবে।", 12f, MUTED))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Supplier tracking তথ্য")
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { saveButton ->
                saveButton.isEnabled = false
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierOrderRepository).updateTrackingDetails(
                            orderId = row.orderId,
                            supplierId = row.supplierId,
                            supplierOrderId = supplierOrderId.text.toString(),
                            courier = courier.text.toString(),
                            trackingId = trackingId.text.toString(),
                            note = note.text.toString()
                        )
                    }.onSuccess {
                        dialog.dismiss()
                        status.text = "Supplier tracking তথ্য সংরক্ষিত হয়েছে। Supplier status অপরিবর্তিত।"
                        load()
                    }.onFailure { failure ->
                        saveButton.isEnabled = true
                        status.text = "Tracking তথ্য সংরক্ষণ করা যায়নি: ${failure.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
        }
        dialog.show()
    }


    private fun showLifecycleTransitionDialog(row: SupplierOrderQueueItem) {
        val current = row.supplierStatus.takeIf { it != "unrecorded" }.orEmpty().ifBlank { "not_ordered" }
        val allowed = when (current) {
            "not_ordered" -> listOf("ordered", "cancelled")
            "ordered" -> listOf("processing", "cancelled")
            "processing" -> listOf("shipped", "cancelled")
            "shipped" -> listOf("delivered", "returned")
            "delivered" -> listOf("returned")
            else -> emptyList()
        }
        if (allowed.isEmpty()) {
            status.text = "এই Supplier order lifecycle terminal state-এ আছে; নতুন transition অনুমোদিত নয়।"
            return
        }
        val nextStatus = Spinner(this).apply {
            adapter = adapter(allowed.map(::statusLabel))
        }
        val supplierOrderId = EditText(this).apply {
            hint = "Supplier order ID"
            setSingleLine(true)
            setText(row.supplierOrderId)
        }
        val courier = EditText(this).apply {
            hint = "Courier / delivery provider"
            setSingleLine(true)
            setText(row.courier)
        }
        val tracking = EditText(this).apply {
            hint = "Tracking ID"
            setSingleLine(true)
            setText(row.trackingId)
        }
        val reason = EditText(this).apply {
            hint = "Transition reason (cancel/return required)"
            minLines = 2
            maxLines = 4
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
            addView(text(
                "Current: ${statusLabel(current)}\nAllowed next states: ${allowed.joinToString { statusLabel(it) }}\nDelivered করতে আগে verified delivery proof এবং Returned করতে return proof upload করতে হবে।",
                12f, MUTED
            ))
            addView(nextStatus, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) })
            addView(supplierOrderId, spaced())
            addView(courier, spaced())
            addView(tracking, spaced())
            addView(reason, spaced())
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Supplier fulfilment lifecycle")
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Transition সংরক্ষণ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { saveButton ->
                val selected = allowed.getOrNull(nextStatus.selectedItemPosition) ?: return@setOnClickListener
                val orderIdValue = supplierOrderId.text.toString().trim()
                val courierValue = courier.text.toString().trim()
                val trackingValue = tracking.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (selected != "cancelled" && orderIdValue.isBlank()) {
                    supplierOrderId.error = "Supplier order ID প্রয়োজন।"
                    return@setOnClickListener
                }
                if (selected == "shipped" && (courierValue.isBlank() || trackingValue.isBlank())) {
                    if (courierValue.isBlank()) courier.error = "Courier প্রয়োজন।"
                    if (trackingValue.isBlank()) tracking.error = "Tracking ID প্রয়োজন।"
                    return@setOnClickListener
                }
                if (selected in setOf("cancelled", "returned") && reasonValue.length < 8) {
                    reason.error = "কমপক্ষে ৮ অক্ষরের কারণ লিখুন।"
                    return@setOnClickListener
                }
                saveButton.isEnabled = false
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierOrderRepository).transitionFulfillmentStatus(
                            orderId = row.orderId,
                            supplierId = row.supplierId,
                            newStatus = selected,
                            supplierOrderId = orderIdValue,
                            courier = courierValue,
                            trackingId = trackingValue,
                            reason = reasonValue
                        )
                    }.onSuccess { event ->
                        dialog.dismiss()
                        status.text = "Supplier lifecycle: ${statusLabel(event.previousStatus)} → ${statusLabel(event.newStatus)} সংরক্ষিত হয়েছে।"
                        load()
                        showLifecycleHistory(row)
                    }.onFailure { failure ->
                        saveButton.isEnabled = true
                        status.text = "Supplier lifecycle transition হয়নি: ${failure.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showLifecycleHistory(row: SupplierOrderQueueItem) {
        scope.launch {
            runCatching {
                requireNotNull(app.supplierOrderRepository)
                    .fetchFulfillmentLifecycleEvents(row.orderId, row.supplierId)
            }.onSuccess { events ->
                val message = if (events.isEmpty()) {
                    "এই supplier order-এর কোনো lifecycle transition event নেই।"
                } else events.joinToString("\n\n") { event ->
                    "${statusLabel(event.previousStatus)} → ${statusLabel(event.newStatus)}\n" +
                        "সময়: ${event.createdAt}\n" +
                        "Supplier order: ${event.supplierOrderId.ifBlank { "—" }}\n" +
                        "Courier: ${event.courier.ifBlank { "—" }} • Tracking: ${event.trackingId.ifBlank { "—" }}\n" +
                        "কারণ: ${event.reason.ifBlank { "—" }}"
                }
                AlertDialog.Builder(this@SupplierOrdersActivity)
                    .setTitle("Supplier lifecycle history • ${row.orderId}")
                    .setMessage(message)
                    .setPositiveButton("বন্ধ", null)
                    .show()
            }.onFailure { failure ->
                status.text = "Supplier lifecycle history লোড হয়নি: ${failure.message ?: "অজানা সমস্যা"}"
            }
        }
    }

    private fun showFulfillmentEvidence(row: SupplierOrderQueueItem) {
        scope.launch {
            runCatching {
                requireNotNull(app.supplierOrderRepository)
                    .fetchFulfillmentEvidence(row.orderId, row.supplierId)
            }.onSuccess { evidence ->
                renderFulfillmentEvidenceDialog(row, evidence)
            }.onFailure { failure ->
                AlertDialog.Builder(this@SupplierOrdersActivity)
                    .setTitle("Fulfilment evidence")
                    .setMessage("Evidence list লোড করা যায়নি: ${failure.message ?: "অজানা সমস্যা"}")
                    .setNegativeButton("বন্ধ", null)
                    .setPositiveButton("ফাইল যোগ করুন") { _, _ -> pickFulfillmentEvidence(row) }
                    .show()
            }
        }
    }

    private fun renderFulfillmentEvidenceDialog(
        row: SupplierOrderQueueItem,
        evidence: List<SupplierFulfillmentEvidence>
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        box.addView(text(
            "Order ${row.orderId} • ${row.supplierName}\nশুধু order-time supplier snapshot-এর evidence। কোনো supplier/customer lifecycle status এখানে পরিবর্তন হয় না।",
            12f, MUTED
        ))
        if (evidence.isEmpty()) {
            box.addView(text("এখনো কোনো fulfilment evidence নেই।", 13f, MUTED))
        }
        evidence.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = cardBackground()
            }
            card.addView(text("${item.fileName} • ${item.evidenceType}", 13f, INK, true))
            card.addView(text(
                "${item.mimeType} • ${item.byteSize} bytes\nSHA-256: ${item.sha256}\nVerified: ${item.verifiedAt}",
                10f, MUTED
            ))
            if (item.note.isNotBlank()) card.addView(text(item.note, 11f, MUTED))
            card.addView(button("Private document খুলুন") { openFulfillmentEvidence(item) })
            box.addView(card, LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            })
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Supplier fulfilment evidence")
            .setView(ScrollView(this).apply { addView(box) })
            .setNegativeButton("বন্ধ", null)
            .setPositiveButton("＋ Evidence file যোগ করুন") { _, _ -> pickFulfillmentEvidence(row) }
            .create()
        dialog.show()
    }

    private fun pickFulfillmentEvidence(row: SupplierOrderQueueItem) {
        pendingEvidenceRow = row
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain"
            ))
        }
        startActivityForResult(intent, REQUEST_SUPPLIER_EVIDENCE)
    }

    @Deprecated("Legacy document picker retained for minSdk compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_SUPPLIER_EVIDENCE || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val row = pendingEvidenceRow ?: return
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { readSupplierEvidence(uri) } }
                .onSuccess { selected ->
                    showUploadFulfillmentEvidenceDialog(row, selected.first, selected.second, selected.third)
                }
                .onFailure { failure ->
                    status.text = failure.message ?: "Evidence file পড়া যায়নি।"
                }
        }
    }

    private fun readSupplierEvidence(uri: Uri): Triple<ByteArray, String, String> {
        val name = contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }?.takeIf { it.isNotBlank() } ?: "supplier-evidence"
        require(name.length <= 240) { "Evidence filename সর্বোচ্চ ২৪০ অক্ষর হতে পারবে।" }
        val mime = contentResolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
        require(mime in setOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain")) {
            "শুধু PDF, JPEG, PNG, WebP, CSV বা text evidence গ্রহণযোগ্য।"
        }
        val input = contentResolver.openInputStream(uri) ?: error("Evidence file পড়া যায়নি।")
        val bytes = input.use { stream ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 10 * 1024 * 1024) { "Evidence file সর্বোচ্চ ১০ MB হতে পারবে।" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        return Triple(bytes, name, mime)
    }

    private fun showUploadFulfillmentEvidenceDialog(
        row: SupplierOrderQueueItem,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ) {
        val type = Spinner(this).apply {
            adapter = adapter(listOf(
                "Packing list", "Supplier invoice", "Dispatch proof",
                "Courier receipt", "Delivery proof", "Return proof", "Other"
            ))
        }
        val note = EditText(this).apply {
            hint = "Evidence note (ঐচ্ছিক)"
            minLines = 2
            maxLines = 4
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
            addView(text("$fileName • $mimeType • ${bytes.size} bytes", 12f, MUTED))
            addView(type)
            addView(note)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Evidence upload confirmation")
            .setView(form)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Upload & verify", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { saveButton ->
                val noteValue = note.text.toString().trim()
                if (noteValue.length > 2000) {
                    note.error = "সর্বোচ্চ ২,০০০ অক্ষর।"
                    return@setOnClickListener
                }
                val evidenceType = when (type.selectedItemPosition) {
                    0 -> "packing_list"
                    1 -> "supplier_invoice"
                    2 -> "dispatch_proof"
                    3 -> "courier_receipt"
                    4 -> "delivery_proof"
                    5 -> "return_proof"
                    else -> "other"
                }
                saveButton.isEnabled = false
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierOrderRepository).uploadFulfillmentEvidence(
                            orderId = row.orderId,
                            supplierId = row.supplierId,
                            supplierOrderId = row.supplierOrderId,
                            fileName = fileName,
                            mimeType = mimeType,
                            bytes = bytes,
                            evidenceType = evidenceType,
                            note = noteValue
                        )
                    }.onSuccess {
                        dialog.dismiss()
                        status.text = "Supplier fulfilment evidence upload ও SHA-256 verification সম্পন্ন হয়েছে।"
                        showFulfillmentEvidence(row)
                    }.onFailure { failure ->
                        saveButton.isEnabled = true
                        status.text = "Evidence upload/verification ব্যর্থ: ${failure.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
        }
        dialog.show()
    }

    private fun openFulfillmentEvidence(item: SupplierFulfillmentEvidence) {
        scope.launch {
            runCatching {
                val url = requireNotNull(app.supplierOrderRepository)
                    .createFulfillmentEvidenceSignedUrl(item.storageObjectPath)
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure { failure ->
                status.text = "Private evidence খোলা যায়নি: ${failure.message ?: "অজানা সমস্যা"}"
            }
        }
    }

    private fun canForwardToSupplier(row: SupplierOrderQueueItem): Boolean {
        val customerStatus = row.orderStatus.trim().lowercase()
        val terminal = customerStatus in setOf("cancelled", "canceled", "returned", "delivered", "completed", "refunded")
        return customerStatus.isNotBlank() && !terminal && row.supplierStatus in setOf("unrecorded", "not_ordered")
    }

    private fun forwardToSupplier(row: SupplierOrderQueueItem) {
        if (!canForwardToSupplier(row)) {
            status.text = "এই supplier order পুনরায় forward করা যাবে না।"
            return
        }
        val message = buildString {
            appendLine("MM BAZAAR Supplier Order")
            appendLine("Customer Order ID: ${row.orderId}")
            appendLine("Customer: ${row.customerName}")
            appendLine("Phone: ${row.customerPhone}")
            appendLine("Address: ${row.customerAddress}")
            appendLine()
            appendLine("Products:")
            row.items.forEach { item ->
                append("• ${item.title} × ${item.quantity}")
                if (item.size.isNotBlank()) append(" | Size: ${item.size}")
                if (item.color.isNotBlank()) append(" | Color: ${item.color}")
                appendLine()
            }
        }
        val digits = row.supplierWhatsapp.filter(Char::isDigit)
        val validInternationalNumber = digits.length in 8..15 && !digits.startsWith("0")
        val intent = if (validInternationalNumber) {
            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=${Uri.encode(message)}"))
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
        }
        runCatching {
            startActivity(if (intent.action == Intent.ACTION_SEND) {
                Intent.createChooser(intent, "সাপ্লায়ারের কাছে অর্ডার পাঠান")
            } else intent)
        }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            startActivity(Intent.createChooser(fallback, "সাপ্লায়ারের কাছে অর্ডার পাঠান"))
        }
    }

    private fun shareCsv() {
        val visible = visibleRows()
        if (visible.isEmpty()) {
            status.text = "এক্সপোর্ট করার মতো supplier order নেই।"
            return
        }
        fun csv(value: Any?): String = "\"${value?.toString().orEmpty().replace("\"", "\"\"")}\""
        val lines = buildList {
            add(listOf("Order ID", "Supplier", "Supplier ID", "Supplier Order ID", "Supplier Status", "Customer Order Status", "Customer", "Phone", "Address", "Products", "Courier", "Tracking ID", "Updated At", "Internal Note").joinToString(",") { csv(it) })
            visible.forEach { row ->
                add(listOf(
                    row.orderId, row.supplierName, row.supplierId, row.supplierOrderId,
                    row.supplierStatus, row.orderStatus, row.customerName, row.customerPhone,
                    row.customerAddress, row.productSummary.replace("\n", " | "),
                    row.courier, row.trackingId, row.updatedAt, row.note
                ).joinToString(",") { csv(it) })
            }
        }
        val payload = "\uFEFF" + lines.joinToString("\n")
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Supplier Orders")
            putExtra(Intent.EXTRA_TEXT, payload)
        }, "Supplier order report শেয়ার করুন"))
    }

    private fun statusLabel(value: String): String = when (value) {
        "unrecorded" -> "Tracking রেকর্ড নেই"
        "not_ordered" -> "অর্ডার হয়নি"
        "ordered" -> "অর্ডার হয়েছে"
        "processing" -> "প্রসেসিং"
        "shipped" -> "শিপড"
        "delivered" -> "ডেলিভার্ড"
        "cancelled" -> "বাতিল"
        "returned" -> "রিটার্ন"
        else -> value.ifBlank { "অজানা" }
    }

    private fun statusColor(value: String) = when (value) {
        "delivered" -> GREEN
        "cancelled", "returned" -> ERROR
        else -> MUTED
    }
    private fun adapter(items: List<String>) = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
    private fun listener(onSelected: (Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = onSelected(position)
    }
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(5))
        }
    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }
    private fun cardBackground() = GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), Color.rgb(226, 232, 240))
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private val INK get() = scopedPalette.textPrimary
    private val MUTED get() = scopedPalette.textSecondary
    private val BACKGROUND get() = scopedPalette.canvas

    private companion object {
        const val PAGE_SIZE = 50
        const val REQUEST_SUPPLIER_EVIDENCE = 5110
        val GREEN = AdminDesignTokens.Status.success
        val ERROR = AdminDesignTokens.Status.error
    }
}
