package com.mmbazaar.admin.feature.ownbusiness.purchases.presentation

import com.mmbazaar.admin.R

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
    private val loadMoreHistoryButton = button(context.getString(R.string.own_purchase_ui_load_more_history)) { actions.onLoadMoreHistory() }

    init {
        isFillViewport = true
        content.addView(label(context.getString(R.string.own_purchase_ui_brand), 12f, MUTED))
        content.addView(label(context.getString(R.string.own_purchase_ui_title), 27f, INK, true))
        content.addView(status, matchWidth())
        content.addView(button(context.getString(R.string.own_purchase_ui_open_procurement)) { actions.onOpenProcurement() }, spaced())
        content.addView(button(context.getString(R.string.own_purchase_ui_refresh)) { actions.onReload() }, spaced())
        val search = EditText(context).apply {
            hint = context.getString(R.string.own_purchase_ui_search_hint)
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
        content.addView(label(context.getString(R.string.own_purchase_ui_recent_history), 20f, INK, true), spaced())
        content.addView(button(context.getString(R.string.own_purchase_ui_share_csv)) { sharePurchaseReport() }, spaced())
        content.addView(history, spaced())
        content.addView(loadMoreHistoryButton, spaced())
        addView(content)
    }

    fun render(state: OwnPurchaseState) {
        stateHistory = state.purchaseHistory
        loadMoreHistoryButton.visibility = if (state.historyHasMore) android.view.View.VISIBLE else android.view.View.GONE
        loadMoreHistoryButton.isEnabled = state.historyHasMore && !state.historyLoading && !state.isLoading && !state.isSaving
        status.text = when {
            state.isLoading -> context.getString(R.string.own_purchase_ui_loading_products)
            state.isSaving -> context.getString(R.string.own_purchase_ui_saving_purchase)
            state.purchaseOutcomeUnknown -> state.error?.let(::purchaseMessage) ?: context.getString(R.string.own_purchase_ui_purchase_unknown)
            state.permissionDenied -> context.getString(R.string.own_purchase_ui_permission_denied)
            state.error != null -> purchaseMessage(state.error)
            state.success != null -> purchaseMessage(state.success)
            state.visibleProducts.isEmpty() -> context.getString(R.string.own_purchase_ui_no_products)
            else -> context.getString(R.string.own_purchase_ui_select_to_purchase, state.visibleProducts.size)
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
                    label(context.getString(R.string.own_purchase_ui_selling_price, product.sellingPrice.toPlainString()), 13f, MUTED)
                )
                card.addView(
                    button(when {
                            state.isSaving -> context.getString(R.string.own_purchase_ui_saving)
                            state.purchaseOutcomeUnknown -> context.getString(R.string.own_purchase_ui_reconcile_required)
                            else -> context.getString(R.string.own_purchase_ui_add_purchase)
                        }) {
                        if (!state.isSaving && !state.purchaseOutcomeUnknown) showPurchaseDialog(product.id, product.title)
                    }.apply { isEnabled = !state.isSaving && !state.purchaseOutcomeUnknown },
                    spaced()
                )
                products.addView(card, spaced())
            }
        }

        if (state.historyError != null) {
            history.addView(label(context.getString(R.string.own_purchase_ui_history_error, purchaseMessage(state.historyError)), 12f, DANGER), spaced())
        } else if (state.historyLoading && state.visibleHistory.isEmpty()) {
            history.addView(label(context.getString(R.string.own_purchase_ui_history_loading), 13f, MUTED), spaced())
        } else if (state.visibleHistory.isEmpty()) {
            history.addView(label(context.getString(R.string.own_purchase_ui_history_empty), 13f, MUTED), spaced())
        } else {
            history.addView(label(context.getString(R.string.own_purchase_ui_history_count, state.purchaseHistory.size), 12f, MUTED), spaced())
            state.visibleHistory.forEach { purchase ->
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    background = cardBackground()
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                card.addView(label(purchase.productTitle, 15f, INK, true))
                card.addView(label(
                    context.getString(R.string.own_purchase_ui_purchase_line, purchase.quantity, purchase.unitCost.toPlainString(), purchase.totalCost.toPlainString()),
                    13f, MUTED
                ))
                if (purchase.vendorName.isNotBlank()) card.addView(label(context.getString(R.string.own_purchase_ui_vendor, purchase.vendorName), 12f, MUTED))
                if (purchase.invoiceRef.isNotBlank()) card.addView(label(context.getString(R.string.own_purchase_ui_invoice, purchase.invoiceRef), 12f, MUTED))
                if (purchase.note.isNotBlank()) card.addView(label(context.getString(R.string.own_purchase_ui_note, purchase.note), 12f, MUTED))
                card.addView(label(purchase.createdAt, 11f, MUTED))
                history.addView(card, spaced())
            }
        }
    }


    private fun purchaseMessage(value: String): String = when (value) {
        "পণ্যের তালিকা লোড করা যায়নি।" -> context.getString(R.string.own_purchase_ui_error_load_products)
        "ক্রয় ইতিহাস লোড করা যায়নি।" -> context.getString(R.string.own_purchase_ui_error_load_history)
        "নিজস্ব পণ্য নির্বাচন করুন।" -> context.getString(R.string.own_purchase_ui_error_select_product)
        "পরিমাণ ও একক ক্রয়মূল্য সঠিকভাবে লিখুন।" -> context.getString(R.string.own_purchase_ui_error_quantity_cost)
        "ক্রয়ের তথ্য সঠিক নয়।" -> context.getString(R.string.own_purchase_ui_error_purchase_invalid)
        "ক্রয়ের তথ্য সংরক্ষিত হয়েছে। ক্রয় ইতিহাস রিফ্রেশ হচ্ছে।" -> context.getString(R.string.own_purchase_ui_success_saved_refresh)
        "ক্রয়ের তথ্য সংরক্ষিত হয়েছে।" -> context.getString(R.string.own_purchase_ui_success_saved)
        "অনুরোধ বাতিল হলেও সার্ভারে ক্রয়টি সংরক্ষিত হয়ে থাকতে পারে। ক্রয় ও স্টক লেজার যাচাই না করে আবার জমা দেবেন না।" ->
            context.getString(R.string.own_purchase_ui_outcome_unknown_cancel)
        "সার্ভার ক্রয়টি সংরক্ষণ করেছে কি না নিশ্চিত নয়। ক্রয় ও স্টক লেজার যাচাই না করে আবার জমা দেবেন না।" ->
            context.getString(R.string.own_purchase_ui_outcome_unknown)
        "ক্রয় সংরক্ষণ করা যায়নি।" -> context.getString(R.string.own_purchase_ui_error_save)
        else -> value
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
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.own_purchase_ui_report_subject))
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.own_purchase_ui_report_share)))
    }

    private var stateHistory = emptyList<com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRecord>()

    private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    private fun showPurchaseDialog(productId: String, productTitle: String) {
        val quantity = input(context.getString(R.string.own_purchase_ui_quantity_hint), InputType.TYPE_CLASS_NUMBER)
        val unitCost = input(
            context.getString(R.string.own_purchase_ui_unit_cost_hint),
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val vendor = input(context.getString(R.string.own_purchase_ui_vendor_hint))
        val invoice = input(context.getString(R.string.own_purchase_ui_invoice_hint))
        val note = input(context.getString(R.string.own_purchase_ui_note_hint))
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(quantity, unitCost, vendor, invoice, note).forEach {
                addView(it, spaced())
            }
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_purchase_ui_purchase_dialog_title, productTitle))
            .setView(body)
             .setNegativeButton(context.getString(R.string.own_purchase_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_purchase_ui_save)) { _, _ ->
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
