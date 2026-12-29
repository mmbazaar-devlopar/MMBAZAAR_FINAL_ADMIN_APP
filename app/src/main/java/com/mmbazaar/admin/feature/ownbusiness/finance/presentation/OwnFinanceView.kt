package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Own Business expense ledger. Historical entries are deliberately immutable here. */
class OwnFinanceView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(value: String)
        fun add(title: String, amount: String)
        fun loadMore()
    }

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(22), dp(20), dp(28))
        setBackgroundColor(Color.rgb(246, 248, 251))
    }
    private val status = TextView(context)
    private val totals = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val addExpenseButton = button("＋ নতুন খরচ যোগ করুন") { showAddDialog() }
    private val loadMoreButton = button("আরও দেখুন") { actions.loadMore() }

    init {
        isFillViewport = true
        body.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        body.addView(label("নিজস্ব ব্যবসার Finance", 25f, INK, true))
        body.addView(label("ব্যবসার খরচের হিসাব • Supplier ও Reseller হিসাব এখানে অন্তর্ভুক্ত নয়", 14f, MUTED))
        body.addView(status, spaced())
        body.addView(totals, spaced())
        body.addView(addExpenseButton, spaced())
        body.addView(button("রিফ্রেশ") { actions.reload() }, spaced())
        val search = EditText(context).apply { hint = "লোড হওয়া এন্ট্রির মধ্যে খুঁজুন"; setSingleLine(true) }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { actions.search(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        body.addView(search, spaced())
        body.addView(rows, spaced())
        body.addView(loadMoreButton, spaced())
        addView(body)
    }

    fun render(state: OwnFinanceState) {
        status.text = when {
            state.loading -> "লোড হচ্ছে…"
            state.saving -> "খরচ সংরক্ষণ হচ্ছে…"
            state.notice != null -> state.notice + (state.error?.let { "\n$it" } ?: "")
            state.error != null -> state.error
            else -> "লোড করা ${state.expenses.size}টি এন্ট্রি"
        }
        status.setTextColor(if (state.error != null) DANGER else MUTED)
        val money = NumberFormat.getCurrencyInstance(Locale("bn", "BD"))
        totals.text = "লোড হওয়া মোট: ${money.format(state.loadedExpenseTotal)}  •  দেখানো: ${state.visibleExpenses.size}টি / ${money.format(state.visibleExpenseTotal)}"
        totals.textSize = 14f
        totals.setTextColor(INK)
        addExpenseButton.isEnabled = !state.loading && !state.saving
        loadMoreButton.isEnabled = state.hasMore && !state.loading && !state.saving
        loadMoreButton.visibility = if (state.hasMore) VISIBLE else GONE
        rows.removeAllViews()
        state.visibleExpenses.forEach { expense ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE); cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.rgb(226, 232, 240))
                }
            }
            card.addView(label(expense.title, 16f, INK, true))
            card.addView(label(NumberFormat.getCurrencyInstance(Locale("bn", "BD")).format(expense.amount), 18f, Color.rgb(21, 128, 61), true))
            card.addView(label("${expense.by} • ${formatDate(expense.createdAt)}", 12f, MUTED))
            rows.addView(card, spaced())
        }
        if (state.visibleExpenses.isEmpty() && !state.loading) {
            val emptyMessage = if (state.expenses.isEmpty()) "এখনও কোনো খরচের এন্ট্রি নেই।" else "এই অনুসন্ধানের সঙ্গে কোনো খরচ মেলেনি।"
            rows.addView(label(emptyMessage, 14f, MUTED))
        }
    }

    private fun showAddDialog() {
        val title = EditText(context).apply { hint = "খরচের বিবরণ"
            setSingleLine(true)
            filters = arrayOf(android.text.InputFilter.LengthFilter(240))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES }
        val amount = EditText(context).apply {
            hint = "পরিমাণ (৳)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setSingleLine(true)
        }
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(title, spaced()); addView(amount, spaced())
        }
        val dialog = AlertDialog.Builder(context).setTitle("নতুন ব্যবসায়িক খরচ")
            .setView(fields).setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cleanTitle = title.text.toString().trim()
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                when {
                    cleanTitle.isEmpty() -> title.error = "খরচের বিবরণ লিখুন।"
                    cleanTitle.length > 240 -> title.error = "সর্বোচ্চ ২৪০ অক্ষর লিখতে পারবেন।"
                    parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO || parsedAmount.scale() > 2 ->
                        amount.error = "শূন্যের বেশি পরিমাণ লিখুন (সর্বোচ্চ ২ দশমিক)।"
                    else -> {
                        actions.add(cleanTitle, amount.text.toString())
                        dialog.dismiss()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun formatDate(value: String): String = runCatching {
        DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale("bn", "BD"))
            .format(Instant.parse(value).atZone(ZoneId.systemDefault()))
    }.getOrDefault(value)

    private fun button(textValue: String, action: () -> Unit) = Button(context).apply {
        text = textValue; isAllCaps = false; setOnClickListener { action() }
    }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    private fun spaced() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private companion object {
        val INK = Color.rgb(15, 23, 42)
        val MUTED = Color.rgb(71, 85, 105)
        val DANGER = Color.rgb(185, 28, 28)
    }
}
