package com.mmbazaar.admin.feature.ownbusiness.purchases.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.text.TextWatcher
import android.text.Editable
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Own Purchases screen component. Stock changes are performed only by its purchase RPC. */
class OwnPurchaseView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun onReload()
        fun onOpenProcurement()
        fun onSearch(query: String)
        fun onRecordPurchase(
            productId: String, quantity: String, unitCost: String,
            vendorName: String, invoiceRef: String, note: String
        )
        fun onLoadMoreHistory()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val products = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val history = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val loadMoreHistoryButton = button("আরও ক্রয় ইতিহাস দেখুন") { actions.onLoadMoreHistory() }

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label("পণ্য ক্রয়", 27f, INK, true))
        content.addView(status, matchWidth())
        content.addView(button("Procurement Control Center খুলুন") { actions.onOpenProcurement() }, spaced())
        content.addView(button("রিফ্রেশ") { actions.onReload() }, spaced())
        val search = EditText(context).apply {
            hint = "পণ্যের নাম বা ব্র্যান্ড খুঁজুন"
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
        content.addView(products, spaced())
        content.addView(label("সাম্প্রতিক ক্রয় ইতিহাস", 20f, INK, true), spaced())
        content.addView(button("ক্রয় ইতিহাস CSV শেয়ার") { sharePurchaseReport() }, spaced())
        content.addView(history, spaced())
        content.addView(loadMoreHistoryButton, spaced())
        addView(content)
    }

    fun render(state: OwnPurchaseState) {
        stateHistory = state.purchaseHistory
        loadMoreHistoryButton.visibility = if (state.historyHasMore) android.view.View.VISIBLE else android.view.View.GONE
        loadMoreHistoryButton.isEnabled = state.historyHasMore && !state.historyLoading && !state.isLoading && !state.isSaving
        status.text = when {
            state.isLoading -> "নিজস্ব পণ্যের তালিকা লোড হচ্ছে…"
            state.isSaving -> "ক্রয়ের তথ্য সংরক্ষণ হচ্ছে…"
            state.purchaseOutcomeUnknown -> state.error ?: "ক্রয়ের ফলাফল নিশ্চিত নয়। পুনরায় জমা দেবেন না।"
            state.permissionDenied -> "এই কাজের অনুমতি নেই।"
            state.error != null -> state.error
            state.success != null -> state.success
            state.visibleProducts.isEmpty() -> "কোনো নিজস্ব পণ্য পাওয়া যায়নি।"
            else -> "${state.visibleProducts.size}টি পণ্য • ক্রয় যোগ করতে নির্বাচন করুন"
        }
        status.setTextColor(if (state.error != null || state.permissionDenied) DANGER else MUTED)
        products.removeAllViews()
        history.removeAllViews()
        if (!state.isLoading && !state.permissionDenied) {
            state.visibleProducts.forEach { product ->
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    background = cardBackground()
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                card.addView(label(product.title, 17f, INK, true))
                card.addView(
                    label("বিক্রয় মূল্য: ৳ ${product.sellingPrice.toPlainString()}", 13f, MUTED)
                )
                card.addView(
                    button(when {
                            state.isSaving -> "সংরক্ষণ হচ্ছে…"
                            state.purchaseOutcomeUnknown -> "যাচাই প্রয়োজন"
                            else -> "ক্রয় যোগ করুন"
                        }) {
                        if (!state.isSaving && !state.purchaseOutcomeUnknown) showPurchaseDialog(product.id, product.title)
                    }.apply { isEnabled = !state.isSaving && !state.purchaseOutcomeUnknown },
                    spaced()
                )
                products.addView(card, spaced())
            }
        }

        if (state.historyError != null) {
            history.addView(label("ইতিহাস লোড হয়নি: ${state.historyError}", 12f, DANGER), spaced())
        } else if (state.historyLoading && state.visibleHistory.isEmpty()) {
            history.addView(label("ক্রয় ইতিহাস লোড হচ্ছে…", 13f, MUTED), spaced())
        } else if (state.visibleHistory.isEmpty()) {
            history.addView(label("কোনো ক্রয় রেকর্ড পাওয়া যায়নি।", 13f, MUTED), spaced())
        } else {
            history.addView(label("লোড করা ${state.purchaseHistory.size}টি ক্রয় রেকর্ড", 12f, MUTED), spaced())
            state.visibleHistory.forEach { purchase ->
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    background = cardBackground()
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                card.addView(label(purchase.productTitle, 15f, INK, true))
                card.addView(label(
                    "${purchase.quantity} ইউনিট × ৳ ${purchase.unitCost.toPlainString()} = ৳ ${purchase.totalCost.toPlainString()}",
                    13f, MUTED
                ))
                if (purchase.vendorName.isNotBlank()) card.addView(label("সরবরাহকারী: ${purchase.vendorName}", 12f, MUTED))
                if (purchase.invoiceRef.isNotBlank()) card.addView(label("ইনভয়েস: ${purchase.invoiceRef}", 12f, MUTED))
                if (purchase.note.isNotBlank()) card.addView(label("নোট: ${purchase.note}", 12f, MUTED))
                card.addView(label(purchase.createdAt, 11f, MUTED))
                history.addView(card, spaced())
            }
        }
    }

    private fun sharePurchaseReport() {
        val records = stateHistory
        if (records.isEmpty()) return
        val csv = buildString {
            appendLine("purchase_id,product_id,product_title,quantity,unit_cost,total_cost,vendor,invoice,note,created_at")
            records.forEach { purchase ->
                appendLine(listOf(
                    purchase.id, purchase.productId, purchase.productTitle,
                    purchase.quantity.toString(), purchase.unitCost.toPlainString(),
                    purchase.totalCost.toPlainString(), purchase.vendorName,
                    purchase.invoiceRef, purchase.note, purchase.createdAt
                ).joinToString(",") { csvCell(it) })
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Purchase Ledger")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "ক্রয় রিপোর্ট শেয়ার করুন"))
    }

    private var stateHistory = emptyList<com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRecord>()

    private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    private fun showPurchaseDialog(productId: String, productTitle: String) {
        val quantity = input("ক্রয়ের পরিমাণ", InputType.TYPE_CLASS_NUMBER)
        val unitCost = input(
            "একক ক্রয়মূল্য",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val vendor = input("সরবরাহকারীর নাম")
        val invoice = input("ইনভয়েস নম্বর (ঐচ্ছিক)")
        val note = input("নোট (ঐচ্ছিক)")
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(quantity, unitCost, vendor, invoice, note).forEach {
                addView(it, spaced())
            }
        }
        AlertDialog.Builder(context)
            .setTitle("$productTitle • ক্রয় যোগ")
            .setView(body)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ") { _, _ ->
                actions.onRecordPurchase(
                    productId,
                    quantity.text.toString(),
                    unitCost.text.toString(),
                    vendor.text.toString(),
                    invoice.text.toString(),
                    note.text.toString()
                )
            }
            .show()
    }

    private fun input(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT) =
        EditText(context).apply {
            hint = hintText
            inputType = type
            textSize = 15f
            setSingleLine(true)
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
            setPadding(0, dp(5), 0, dp(5))
        }

    private fun cardBackground() = android.graphics.drawable.GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(16).toFloat()
        setStroke(dp(1), AdminDesignTokens.light.border)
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
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val DANGER = AdminDesignTokens.Status.error
    }
}
