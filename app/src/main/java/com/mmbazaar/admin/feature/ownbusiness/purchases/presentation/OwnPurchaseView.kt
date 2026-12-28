package com.mmbazaar.admin.feature.ownbusiness.purchases.presentation

import android.app.AlertDialog
import android.content.Context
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
        fun onSearch(query: String)
        fun onRecordPurchase(
            productId: String, quantity: String, unitCost: String,
            vendorName: String, invoiceRef: String, note: String
        )
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(Color.rgb(246, 248, 251))
    }
    private val status = TextView(context)
    private val products = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label("পণ্য ক্রয়", 27f, INK, true))
        content.addView(status, matchWidth())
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
        addView(content)
    }

    fun render(state: OwnPurchaseState) {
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
    }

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
