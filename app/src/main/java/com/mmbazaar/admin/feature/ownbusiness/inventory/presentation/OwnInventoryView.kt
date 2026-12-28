package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProduct

/** Own Inventory UI. It exposes only stock/purchase/adjustment actions owned here. */
class OwnInventoryView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun onReload()
        fun onSearch(query: String)
        fun onRecordPurchase(
            productId: String, quantity: String, unitCost: String,
            vendor: String, invoice: String, note: String
        )
        fun onAdjustStock(productId: String, delta: String, reason: String)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(Color.rgb(246, 248, 251))
    }
    private val status = TextView(context)
    private val summary = TextView(context)
    private val products = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label("ইনভেন্টরি ও স্টক", 27f, INK, true))
        content.addView(status, matchWidth())
        content.addView(button("রিফ্রেশ") { actions.onReload() }, spaced())
        content.addView(summary, spaced())
        val search = EditText(context).apply {
            hint = "পণ্যের নাম দিয়ে খুঁজুন"
            setSingleLine(true)
            textSize = 15f
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                actions.onSearch(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        content.addView(search, spaced())
        content.addView(products, spaced())
        addView(content)
    }

    fun render(state: OwnInventoryState) {
        status.text = when {
            state.isLoading -> "ইনভেন্টরি লোড হচ্ছে…"
            state.permissionDenied -> "এই কাজের অনুমতি নেই।"
            state.error != null -> state.error
            state.success != null -> state.success
            state.visibleProducts.isEmpty() -> "কোনো নিজস্ব পণ্য পাওয়া যায়নি।"
            else -> "${state.visibleProducts.size}টি নিজস্ব পণ্য"
        }
        status.setTextColor(if (state.error != null || state.permissionDenied) DANGER else MUTED)
        val metrics = state.snapshot?.summary
        summary.text = metrics?.let {
            "পণ্য: ${it.productCount}  •  মোট স্টক: ${it.stockUnits} ইউনিট\n" +
                "স্টক মূল্য (বর্তমান গড় ক্রয়মূল্য): ৳ ${it.stockValue.toPlainString()}\n" +
                "মোট ক্রয়: ৳ ${it.purchaseTotal.toPlainString()}  •  ক্রয় ইউনিট: ${it.purchaseUnits}"
        }.orEmpty()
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
                    label(
                        "স্টক: ${product.stock} ইউনিট  •  একক গড় ক্রয়মূল্য: ৳ ${product.purchaseUnitCost.toPlainString()}",
                        14f, MUTED
                    )
                )
                val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                val busy = product.id in state.busyProductIds
                row.addView(
                    button(if (busy) "সংরক্ষণ হচ্ছে…" else "ক্রয় যোগ করুন") {
                        showPurchaseDialog(product)
                    }.apply { isEnabled = !busy },
                    LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(6) }
                )
                row.addView(
                    button("স্টক সমন্বয়") { showAdjustmentDialog(product) }
                        .apply { isEnabled = !busy },
                    LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginStart = dp(6) }
                )
                card.addView(row, spaced())
                products.addView(card, spaced())
            }
        }
        if (state.historyNeedsRefresh) {
            products.addView(
                label("নতুন লেনদেনের ইতিহাস দেখতে রিফ্রেশ করুন।", 13f, MUTED),
                spaced()
            )
        }
        if (state.snapshot != null) {
            val historyTitle = label("সাম্প্রতিক ক্রয় ও সমন্বয় (সর্বশেষ ১০০টি)", 18f, INK, true)
            products.addView(historyTitle, spaced())
            state.snapshot.recentPurchases.take(100).forEach { item ->
                products.addView(
                    label(
                        "ক্রয় • ${item.productTitle} • ${item.quantity} × ৳ ${item.unitCost} = ৳ ${item.totalCost}\n${item.createdAt}",
                        13f, MUTED
                    ),
                    spaced()
                )
            }
            state.snapshot.recentAdjustments.take(100).forEach { item ->
                products.addView(
                    label(
                        "সমন্বয় • ${item.productTitle} • ${if (item.quantityDelta > 0) "+" else ""}${item.quantityDelta} ইউনিট • ${item.reason}\n${item.createdAt}",
                        13f, MUTED
                    ),
                    spaced()
                )
            }
        }
    }

    private fun showPurchaseDialog(product: OwnInventoryProduct) {
        val fields = listOf(
            input("পরিমাণ", InputType.TYPE_CLASS_NUMBER),
            input("একক ক্রয়মূল্য", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL),
            input("সরবরাহকারীর নাম (ঐচ্ছিক)"),
            input("ইনভয়েস নম্বর (ঐচ্ছিক)"),
            input("নোট (ঐচ্ছিক)")
        )
        val body = dialogBody(fields)
        AlertDialog.Builder(context)
            .setTitle("${product.title} • ক্রয় যোগ")
            .setView(body)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ") { _, _ ->
                actions.onRecordPurchase(
                    product.id, fields[0].text.toString(), fields[1].text.toString(),
                    fields[2].text.toString(), fields[3].text.toString(), fields[4].text.toString()
                )
            }
            .show()
    }

    private fun showAdjustmentDialog(product: OwnInventoryProduct) {
        val delta = input("পরিমাণ (+ যোগ / - বিয়োগ)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED)
        val reason = input("সমন্বয়ের কারণ")
        AlertDialog.Builder(context)
            .setTitle("${product.title} • স্টক সমন্বয়")
            .setView(dialogBody(listOf(delta, reason)))
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ") { _, _ ->
                actions.onAdjustStock(product.id, delta.text.toString(), reason.text.toString())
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

    private fun dialogBody(fields: List<EditText>) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(4))
        fields.forEach { addView(it, spaced()) }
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
        const val INK = Color.rgb(15, 23, 42)
        const val MUTED = Color.rgb(71, 85, 105)
        const val DANGER = Color.rgb(185, 28, 28)
    }
}
