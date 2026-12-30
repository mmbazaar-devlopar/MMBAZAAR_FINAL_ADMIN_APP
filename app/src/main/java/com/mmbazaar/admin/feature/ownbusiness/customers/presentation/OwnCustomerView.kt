package com.mmbazaar.admin.feature.ownbusiness.customers.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerContact

/** Read-only Own customer contacts derived only from confirmed Own orders. */
class OwnCustomerView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(value: String)
        fun loadMore()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(22), dp(18), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var currentCustomers: List<OwnCustomerContact> = emptyList()
    private val more = button("আরও গ্রাহক দেখুন") { actions.loadMore() }

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label("নিজস্ব গ্রাহক", 26f, INK, true))
        content.addView(label(
            "শুধু সম্পূর্ণ Own Business অর্ডার থেকে পাওয়া গ্রাহক যোগাযোগ। Supplier, Reseller ও mixed basket-এর তথ্য বাদ।",
            13f, MUTED
        ))
        content.addView(status, spaced())
        content.addView(button("রিফ্রেশ") { actions.reload() }, spaced())
        val search = EditText(context).apply {
            hint = "নাম, ফোন বা ঠিকানা দিয়ে খুঁজুন"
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
        content.addView(button("লোড হওয়া গ্রাহক CSV শেয়ার") { shareCsv() }, spaced())
        content.addView(rows, spaced())
        content.addView(more, spaced())
        addView(content)
    }

    fun render(state: OwnCustomerState) {
        currentCustomers = state.customers
        status.text = when {
            state.loading -> "গ্রাহকের তথ্য লোড হচ্ছে…"
            state.permissionDenied -> "এই কাজের অনুমতি নেই।"
            state.error != null -> "তথ্য লোড হয়নি: ${state.error}"
            state.customers.isEmpty() -> "Own Business অর্ডার থেকে কোনো গ্রাহক পাওয়া যায়নি।"
            else -> "লোড করা ${state.customers.size}টি Own Business গ্রাহক"
        }
        status.setTextColor(if (state.error != null || state.permissionDenied) DANGER else MUTED)
        rows.removeAllViews()
        state.customers.forEach { customer ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(15).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            card.addView(label(customer.customerName.ifBlank { "নাম উল্লেখ নেই" }, 16f, INK, true))
            if (customer.phone.isNotBlank()) card.addView(label(customer.phone, 14f, MUTED))
            if (customer.address.isNotBlank()) card.addView(label(customer.address, 13f, MUTED))
            card.addView(label("Own orders: ${customer.orderCount}", 12f, INK))
            customer.firstOrderAt?.takeIf { it.isNotBlank() }?.let { firstOrderAt ->
                card.addView(label("প্রথম অর্ডার: $firstOrderAt", 11f, MUTED))
            }
            card.addView(label("সর্বশেষ অর্ডার: ${customer.lastOrderAt}", 11f, MUTED))
            rows.addView(card, spaced())
        }
        more.isEnabled = state.hasMore && !state.loading && !state.permissionDenied
        more.visibility = if (state.hasMore) VISIBLE else GONE
    }

    private fun shareCsv() {
        if (currentCustomers.isEmpty()) return
        val csv = buildString {
            appendLine("customer_key,customer_name,phone,address,own_order_count,first_order_at,last_order_at")
            currentCustomers.forEach { customer ->
                appendLine(listOf(
                    customer.customerKey, customer.customerName, customer.phone,
                    customer.address, customer.orderCount.toString(), customer.firstOrderAt.orEmpty(), customer.lastOrderAt
                ).joinToString(",") { cell(it) })
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Business Customers")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "গ্রাহক রিপোর্ট শেয়ার করুন"))
    }

    private fun cell(value: String) = "\"" + value.replace("\"", "\"\"") + "\""

    private fun button(value: String, action: () -> Unit) = Button(context).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun spaced() = LinearLayout.LayoutParams(
        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val VISIBLE = android.view.View.VISIBLE
        const val GONE = android.view.View.GONE
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val DANGER = AdminDesignTokens.Status.error
    }
}
