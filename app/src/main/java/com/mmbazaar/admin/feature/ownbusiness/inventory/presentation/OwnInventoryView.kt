package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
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

/** Own Inventory UI. It exposes only current stock and stock-adjustment actions. */
class OwnInventoryView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun onReload()
        fun onSearch(query: String)
        fun onAdjustStock(productId: String, delta: String, reason: String)
        fun onLoadMoreMovements()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val summary = TextView(context)
    private val products = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val movements = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val loadMoreMovementsButton = button("আরও মুভমেন্ট দেখুন") { actions.onLoadMoreMovements() }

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
        content.addView(label("স্টক মুভমেন্ট ইতিহাস", 20f, INK, true), spaced())
        content.addView(button("ইতিহাস CSV শেয়ার") { shareMovementReport() }, spaced())
        content.addView(movements, spaced())
        content.addView(loadMoreMovementsButton, spaced())
        addView(content)
    }

    private var stateSnapshot: com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot? = null

    fun render(state: OwnInventoryState) {
        stateSnapshot = state.snapshot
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
                "স্টক মূল্য (বর্তমান গড় ক্রয়মূল্য): ৳ ${it.stockValue.toPlainString()}"
        }.orEmpty()
        products.removeAllViews()
        movements.removeAllViews()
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
                val busy = state.busyProductIds.isNotEmpty() || state.adjustmentOutcomeUnknown
                row.addView(
                    button("স্টক সমন্বয়") { showAdjustmentDialog(product) }
                        .apply { isEnabled = !busy },
                    LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
                    )
                )
                card.addView(row, spaced())
                products.addView(card, spaced())
            }
        }
        if (state.movementError != null) movements.addView(label(state.movementError, 13f, DANGER), spaced())
        if (state.isLoading || state.movementLoading) {
            movements.addView(label("মুভমেন্ট ইতিহাস লোড হচ্ছে…", 13f, MUTED), spaced())
        } else if (state.visibleMovements.isEmpty()) {
            movements.addView(label("এই অনুসন্ধানে কোনো ক্রয় বা স্টক সমন্বয় পাওয়া যায়নি।", 13f, MUTED), spaced())
        } else {
            state.visibleMovements.forEach { movement ->
                val isPurchase = movement.type == "purchase"
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    background = cardBackground()
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                card.addView(label(
                    "${if (isPurchase) "ক্রয়" else "স্টক সমন্বয়"} • ${movement.productTitle}",
                    15f, INK, true
                ))
                val quantityText = if (isPurchase) "+${movement.quantity}" else movement.quantity.toString()
                card.addView(label("পরিমাণ: $quantityText ইউনিট", 13f, if (movement.quantity < 0) DANGER else MUTED))
                if (movement.stockBefore != null && movement.stockAfter != null) {
                    card.addView(label("স্টক: ${movement.stockBefore} → ${movement.stockAfter}", 13f, MUTED))
                }
                if (isPurchase) {
                    card.addView(label(
                        "একক ক্রয়মূল্য: ৳ ${movement.unitCost.toPlainString()} • মোট: ৳ ${movement.totalCost?.toPlainString().orEmpty()}",
                        13f, MUTED
                    ))
                    if (movement.vendorName.isNotBlank()) card.addView(label("সরবরাহকারী: ${movement.vendorName}", 12f, MUTED))
                    if (movement.invoiceRef.isNotBlank()) card.addView(label("ইনভয়েস: ${movement.invoiceRef}", 12f, MUTED))
                } else {
                    card.addView(label("সমন্বয়ের সময়কার একক গড় ক্রয়মূল্য: ৳ ${movement.unitCost.toPlainString()}", 12f, MUTED))
                }
                if (movement.reason.isNotBlank()) card.addView(label("কারণ/নোট: ${movement.reason}", 12f, MUTED))
                card.addView(label(movement.createdAt, 11f, MUTED))
                movements.addView(card, spaced())
            }
        }
        loadMoreMovementsButton.visibility = if (state.movementsHasMore) View.VISIBLE else View.GONE
        loadMoreMovementsButton.isEnabled = state.movementsHasMore && !state.isLoading && !state.movementLoading
    }

    private fun shareMovementReport() {
        val rows = buildString {
            appendLine("movement_id,product_id,product_title,type,quantity,stock_before,stock_after,unit_cost,total_cost,vendor,invoice,reason,created_at")
            val movements = stateSnapshot?.movements.orEmpty()
            movements.forEach { movement ->
                appendLine(listOf(
                    movement.id, movement.productId, movement.productTitle, movement.type,
                    movement.quantity.toString(), movement.stockBefore?.toString().orEmpty(),
                    movement.stockAfter?.toString().orEmpty(), movement.unitCost.toPlainString(),
                    movement.totalCost?.toPlainString().orEmpty(), movement.vendorName,
                    movement.invoiceRef, movement.reason, movement.createdAt
                ).joinToString(",") { csv(it) })
            }
        }
        if (stateSnapshot?.movements.isNullOrEmpty()) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Inventory Movement Report")
            putExtra(Intent.EXTRA_TEXT, rows)
        }
        context.startActivity(Intent.createChooser(intent, "ইনভেন্টরি রিপোর্ট শেয়ার করুন"))
    }

    private fun csv(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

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
