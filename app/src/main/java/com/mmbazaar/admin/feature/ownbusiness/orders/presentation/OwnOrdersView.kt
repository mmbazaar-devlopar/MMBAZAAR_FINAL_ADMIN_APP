package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import android.graphics.Color
import android.content.Intent
import android.graphics.Typeface
import android.text.Editable
import android.text.TextWatcher
import android.widget.AdapterView
import android.app.AlertDialog
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder

/** Read-only order list. No mutation actions are exposed in this slice. */
class OwnOrdersView(
    context: android.content.Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun onReload()
        fun onSearch(query: String)
        fun onStatusFilter(status: String)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(22), dp(18), dp(24))
        setBackgroundColor(Color.rgb(246, 248, 251))
    }
    private val statusText = TextView(context)
    private val salesDeliverySummary = TextView(context)
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label("অর্ডারসমূহ", 27f, INK, true))
        content.addView(statusText, matchWidth())
        content.addView(label("Sales ও Delivery Overview", 18f, INK, true), spaced())
        content.addView(salesDeliverySummary, spaced())
        content.addView(button("রিফ্রেশ") { actions.onReload() }, spaced())
        val search = EditText(context).apply {
            hint = "অর্ডার নম্বর, গ্রাহক বা ফোন খুঁজুন"
            setSingleLine(true)
            textSize = 15f
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    actions.onSearch(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        content.addView(search, spaced())
        val filterValues = listOf(
            "সব স্ট্যাটাস" to "all",
            "পেন্ডিং" to "pending",
            "কনফার্মড" to "confirmed",
            "প্রসেসিং" to "processing",
            "সাপ্লায়ার অর্ডার" to "supplier_ordered",
            "শিপড" to "shipped",
            "ডেলিভার্ড" to "delivered",
            "সম্পন্ন" to "completed",
            "বাতিল" to "cancelled",
            "ফেরত" to "returned",
            "রিফান্ড" to "refunded",
            "ব্যর্থ" to "failed"
        )
        val filter = Spinner(context).apply {
            adapter = ArrayAdapter(
                context,
                android.R.layout.simple_spinner_item,
                filterValues.map { it.first }
            ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long
                ) {
                    actions.onStatusFilter(filterValues[position].second)
                }
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
        content.addView(filter, spaced())
        content.addView(button("অর্ডার CSV রিপোর্ট শেয়ার") { shareOrdersReport() }, spaced())
        content.addView(list, spaced())
        addView(content)
    }

    private var allOrders: List<OwnOrder> = emptyList()

    fun render(state: OwnOrdersState) {
        allOrders = state.orders
        statusText.text = when {
            state.isLoading -> "অর্ডারের তথ্য লোড হচ্ছে…"
            state.permissionDenied -> "এই অর্ডারগুলো দেখার অনুমতি নেই।"
            state.error != null -> state.error
            state.visibleOrders.isEmpty() -> "কোনো অর্ডার পাওয়া যায়নি।"
            else -> state.visibleOrders.size.toString() + "টি অর্ডার"
        }
        statusText.setTextColor(
            if (state.error != null || state.permissionDenied) DANGER else MUTED
        )
        val delivered = state.orders.filter { it.status.equals("delivered", true) || it.status.equals("completed", true) }
        val inDelivery = state.orders.filter { it.status.equals("shipped", true) || it.status.equals("processing", true) }
        val awaitingDispatch = state.orders.filter { it.status.equals("confirmed", true) || it.status.equals("pending", true) }
        val deliveredOrderValue = delivered.fold(java.math.BigDecimal.ZERO) { total, order -> total.add(order.totalAmount) }
        val courierAssigned = state.orders.count { it.courierInfo.isNotEmpty() }
        val trackingAvailable = state.orders.count { order ->
            order.courierInfo.keys.any { key ->
                val normalized = key.lowercase(java.util.Locale.ROOT)
                normalized.contains("tracking") || normalized == "awb" || normalized.contains("consignment")
            }
        }
        val money = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("bn", "BD"))
        salesDeliverySummary.text = buildString {
            append("Delivered / Completed অর্ডার: ${delivered.size}টি")
            append("\nDelivered order value: ${money.format(deliveredOrderValue)}")
            append("\nনোট: এটি গ্রাহকের অর্ডার-মূল্য; নিশ্চিত Sales Revenue বা Cash Received নয়।")
            append("\nDelivery queue: ${inDelivery.size}টি • Dispatch অপেক্ষায়: ${awaitingDispatch.size}টি")
            append("\nCourier তথ্যযুক্ত অর্ডার: ${courierAssigned}টি • Tracking reference-যুক্ত: ${trackingAvailable}টি")
            append("\nCourier details অর্ডার খুললে দেখা যাবে; এখানে শুধু API-তে সংরক্ষিত তথ্য দেখানো হয়।")
        }
        salesDeliverySummary.setTextColor(INK)
        list.removeAllViews()
        if (state.isLoading || state.permissionDenied) return
        state.visibleOrders.forEach { order ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            card.addView(label("অর্ডার #" + order.id.take(10), 16f, INK, true))
            card.addView(label(order.customerName.ifBlank { "নাম দেওয়া হয়নি" }, 15f, INK))
            card.addView(label(order.phone, 13f, MUTED))
            card.addView(label(order.address, 13f, MUTED))
            card.addView(label("স্ট্যাটাস: " + order.status, 13f, INK, true))
            card.addView(label("অর্ডারের মোট মূল্য: ৳ " + order.totalAmount.toPlainString(), 14f, INK))
            card.addView(label("পণ্য: " + order.itemCount + "টি  •  " + order.createdAt, 12f, MUTED))
            card.isClickable = true
            card.isFocusable = true
            card.setOnClickListener { showReadOnlyDetails(order) }
            list.addView(card, spaced())
        }
    }

    private fun shareOrdersReport() {
        if (allOrders.isEmpty()) return
        val csv = buildString {
            appendLine("order_id,customer_name,phone,address,status,customer_order_value,payment_method,source,order_source,refund_status,refund_reason,delivery_zone,courier_info,item_count,items,created_at")
            allOrders.forEach { order ->
                val items = order.items.joinToString(" | ") { "${it.title} x${it.quantity}" }
                appendLine(listOf(
                    order.id, order.customerName, order.phone, order.address,
                    order.status, order.totalAmount.toPlainString(), order.paymentMethod,
                    order.source, order.orderSource, order.refundStatus, order.refundReason,
                    order.deliveryZone, order.courierInfo.entries.joinToString("; ") { "${it.key}=${it.value}" },
                    order.itemCount.toString(), items, order.createdAt
                ).joinToString(",") { csvCell(it) })
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Orders Report")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "অর্ডার রিপোর্ট শেয়ার করুন"))
    }

    private fun String.toCourierLabel(): String = split('_', '-', ' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }

    private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    private fun showReadOnlyDetails(order: OwnOrder) {
        val details = buildString {
            appendLine("অর্ডার আইডি: ${order.id}")
            appendLine("গ্রাহক: ${order.customerName.ifBlank { "নাম দেওয়া হয়নি" }}")
            appendLine("ফোন: ${order.phone.ifBlank { "নেই" }}")
            appendLine("ঠিকানা: ${order.address.ifBlank { "নেই" }}")
            appendLine("স্ট্যাটাস: ${order.status.ifBlank { "অজানা" }}")
            appendLine("অর্ডারের মোট মূল্য: ৳ ${order.totalAmount.toPlainString()}")
            appendLine("পণ্যের পরিমাণ: ${order.itemCount}")
            appendLine("পেমেন্ট পদ্ধতি: ${order.paymentMethod.ifBlank { "উল্লেখ নেই" }}")
            appendLine("Order Source: ${order.source.ifBlank { "উল্লেখ নেই" }}")
            appendLine("Order Source Type: ${order.orderSource.ifBlank { "উল্লেখ নেই" }}")
            appendLine("Refund Status: ${order.refundStatus.ifBlank { "উল্লেখ নেই" }}")
            appendLine("Refund Reason: ${order.refundReason.ifBlank { "উল্লেখ নেই" }}")
            appendLine("ডেলিভারি জোন: ${order.deliveryZone.ifBlank { "উল্লেখ নেই" }}")
            appendLine("তৈরির সময়: ${order.createdAt.ifBlank { "উল্লেখ নেই" }}")
            appendLine()
            appendLine("Courier / Tracking তথ্য:")
            if (order.courierInfo.isEmpty()) {
                appendLine("  এই অর্ডারে courier metadata সংরক্ষিত নেই।")
            } else {
                order.courierInfo.forEach { (key, value) ->
                    appendLine("  ${key.toCourierLabel()}: ${value}")
                }
            }
            appendLine()
            appendLine("পণ্যের বিস্তারিত:")
            if (order.items.isEmpty()) {
                appendLine("  পণ্যের বিস্তারিত পাওয়া যায়নি।")
            } else {
                order.items.forEachIndexed { index, item ->
                    val options = listOf(item.selectedSize, item.selectedColor)
                        .filter { it.isNotBlank() }
                        .joinToString(" / ")
                    appendLine("  ${index + 1}. ${item.title} × ${item.quantity}")
                    if (options.isNotBlank()) appendLine("     $options")
                }
            }
            appendLine()
            appendLine("স্ট্যাটাস ইতিহাস:")
            if (order.statusHistory.isEmpty()) {
                appendLine("  স্ট্যাটাস ইতিহাস পাওয়া যায়নি।")
            } else {
                order.statusHistory.forEach { event ->
                    appendLine("  ${event.status}  ${event.at}")
                }
            }
            appendLine()
            append("নোট: পেমেন্ট পদ্ধতি বা অর্ডারের মোট মূল্য দিয়ে টাকা গ্রহণ/পেমেন্ট নিশ্চিত হয় না।")
        }
        AlertDialog.Builder(context)
            .setTitle("অর্ডার বিস্তারিত")
            .setMessage(details)
            .setPositiveButton("বন্ধ", null)
            .show()
    }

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
        }

    private fun cardBackground() = android.graphics.drawable.GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(15).toFloat()
        setStroke(dp(1), Color.rgb(226, 232, 240))
    }

    private fun spaced() = LinearLayout.LayoutParams(
        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun matchWidth() = LinearLayout.LayoutParams(
        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val INK = Color.rgb(15, 23, 42)
        val MUTED = Color.rgb(71, 85, 105)
        val DANGER = Color.rgb(185, 28, 28)
    }
}
