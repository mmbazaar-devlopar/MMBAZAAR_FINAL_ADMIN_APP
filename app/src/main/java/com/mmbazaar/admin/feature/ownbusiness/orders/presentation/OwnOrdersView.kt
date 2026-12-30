package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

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
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(query: String)
        fun filterStatus(status: String)
        fun loadMore()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(22), dp(18), dp(28))
        setBackgroundColor(BACKGROUND)
    }
    private val status = TextView(context)
    private val summary = TextView(context)
    private val filters = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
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
        content.addView(button("রিফ্রেশ") { actions.reload() }, spaced())
        val search = EditText(context).apply {
            hint = "অর্ডার ID, গ্রাহক, ফোন, ঠিকানা বা পণ্য খুঁজুন"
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
        summary.text = "দেখানো: ${state.visibleOrders.size}টি • মোট লোড: ${state.orders.size}টি\nঅর্ডারের total_amount নগদ সংগ্রহ বা স্বীকৃত revenue নয়।"
        summary.setTextColor(INK)

        filters.removeAllViews()
        addFilter("সব", "all", state.selectedStatus)
        state.availableStatuses.forEach { value -> addFilter(value, value, state.selectedStatus) }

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
        addView(label(order.customerName.ifBlank { "নাম উল্লেখ নেই" }, 14f, INK))
        addView(label("${order.phone} • ${order.status}", 12f, MUTED))
        addView(label("${order.itemCount} ইউনিট • ${money(order.totalAmount)}", 14f, INK, true))
        addView(label(order.createdAt, 11f, MUTED))
        addView(label("ডেলিভারি জোন: ${order.deliveryZone.ifBlank { "তথ্য সংরক্ষিত নেই" }}", 11f, MUTED))
        val courierSummary = order.courierInfo.entries.joinToString(" • ") { (key, value) -> "$key: $value" }
        addView(label(
            "কুরিয়ার/ট্র্যাকিং: ${courierSummary.ifBlank { "তথ্য সংরক্ষিত নেই" }}",
            11f, if (courierSummary.isBlank()) MUTED else INK
        ))
        if (order.refundStatus.isNotBlank() || order.refundReason.isNotBlank()) {
            addView(label(
                "রিফান্ড: ${order.refundStatus.ifBlank { "তথ্য সংরক্ষিত নেই" }}",
                11f, if (order.refundStatus.isBlank()) MUTED else INK
            ))
            if (order.refundReason.isNotBlank()) {
                addView(label("রিফান্ডের কারণ: ${order.refundReason}", 11f, MUTED))
            }
        } else {
            addView(label("রিফান্ড তথ্য: তথ্য সংরক্ষিত নেই", 11f, MUTED))
        }
        if (order.statusHistory.isNotEmpty()) {
            val latest = order.statusHistory.last()
            addView(label(
                "স্ট্যাটাস ইতিহাস: ${order.statusHistory.size}টি ইভেন্ট • সর্বশেষ: ${latest.status} (${latest.at})",
                10f, MUTED
            ))
        } else {
            addView(label("স্ট্যাটাস ইতিহাস: তথ্য সংরক্ষিত নেই", 10f, MUTED))
        }
        addView(button("বিস্তারিত দেখুন") { showDetails(order) })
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
        val orders = currentState.visibleOrders
        if (orders.isEmpty()) return
        val csv = buildString {
            appendLine("order_id,customer_name,phone,address,status,total_amount,payment_method,item_count,created_at,delivery_zone,courier_info,refund_status,refund_reason,status_history")
            orders.forEach { order ->
                appendLine(listOf(
                    OwnOrdersCsv.cell(order.id),
                    OwnOrdersCsv.cell(order.customerName),
                    OwnOrdersCsv.cell(order.phone),
                    OwnOrdersCsv.cell(order.address),
                    OwnOrdersCsv.cell(order.status),
                    OwnOrdersCsv.cell(order.totalAmount.toPlainString(), protectFormula = false),
                    OwnOrdersCsv.cell(order.paymentMethod),
                    OwnOrdersCsv.cell(order.itemCount.toString(), protectFormula = false),
                    OwnOrdersCsv.cell(order.createdAt),
                    OwnOrdersCsv.cell(order.deliveryZone),
                    OwnOrdersCsv.cell(order.courierInfo.entries.joinToString("; ") { (key, value) -> "$key=$value" }),
                    OwnOrdersCsv.cell(order.refundStatus),
                    OwnOrdersCsv.cell(order.refundReason),
                    OwnOrdersCsv.cell(order.statusHistory.joinToString("; ") { event -> "${event.status}@${event.at}" })
                ).joinToString(","))
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Business Orders")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "Own order report শেয়ার করুন"))
    }

    private fun money(value: java.math.BigDecimal) =
        NumberFormat.getCurrencyInstance(Locale("bn", "BD")).format(value)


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
