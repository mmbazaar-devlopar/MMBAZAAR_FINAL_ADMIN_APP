package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import com.mmbazaar.admin.R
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
        fun onLoadProductVariants(productId: String)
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
    private val loadMoreMovementsButton = button(context.getString(R.string.own_inventory_load_more)) { actions.onLoadMoreMovements() }

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label(context.getString(R.string.own_inventory_title), 27f, INK, true))
        content.addView(status, matchWidth())
        content.addView(button(context.getString(R.string.own_common_refresh)) { actions.onReload() }, spaced())
        content.addView(summary, spaced())
        val search = EditText(context).apply {
            hint = context.getString(R.string.own_inventory_search_hint)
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
        content.addView(label(context.getString(R.string.own_inventory_movement_history), 20f, INK, true), spaced())
        content.addView(button(context.getString(R.string.own_inventory_share_csv)) { shareMovementReport() }, spaced())
        content.addView(movements, spaced())
        content.addView(loadMoreMovementsButton, spaced())
        addView(content)
    }

    private var stateSnapshot: com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot? = null

    fun render(state: OwnInventoryState) {
        stateSnapshot = state.snapshot
        status.text = when {
            state.isLoading -> context.getString(R.string.own_inventory_loading)
            state.permissionDenied -> context.getString(R.string.own_inventory_permission_denied)
            state.error != null -> state.error
            state.errorMessage != null -> inventoryMessage(state.errorMessage)
            state.success != null -> state.success
            state.successMessage != null -> inventoryMessage(state.successMessage)
            state.visibleProducts.isEmpty() -> context.getString(R.string.own_inventory_empty)
            else -> context.getString(R.string.own_inventory_product_count, state.visibleProducts.size)
        }
        status.setTextColor(if (state.error != null || state.errorMessage != null || state.permissionDenied) DANGER else MUTED)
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
                        context.getString(R.string.own_inventory_product_stock_format, product.stock, product.purchaseUnitCost.toPlainString()),
                        14f, MUTED
                    )
                )
                val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                val busy = state.busyProductIds.isNotEmpty() || state.adjustmentOutcomeUnknown
                row.addView(
                    button(context.getString(R.string.own_inventory_adjust_stock)) { showAdjustmentDialog(product) }
                        .apply { isEnabled = !busy },
                    LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
                    )
                )
                card.addView(row, spaced())
                card.addView(button("SKU / variant identity দেখুন") {
                    actions.onLoadProductVariants(product.id)
                }, spaced())
                if (state.variantReferencesLoadingProductId == product.id) {
                    card.addView(label("Variant references লোড হচ্ছে…", 11f, MUTED), spaced())
                }
                state.variantReferencesErrors[product.id]?.let {
                    card.addView(label(it, 11f, DANGER), spaced())
                }
                state.variantReferencesByProduct[product.id]?.let { references ->
                    card.addView(label(
                        "Variant identity only • stock remains product-level",
                        10f, MUTED, true
                    ), spaced())
                    if (references.isEmpty()) card.addView(label("কোনো variant identity নেই।", 11f, MUTED), spaced())
                    references.forEach { reference ->
                        card.addView(label(
                            "${reference.sku} • barcode ${reference.barcode ?: "নেই"} • ${reference.optionValues.entries.joinToString(" / ") { "${it.key}: ${it.value}" }} • ${if (reference.isActive) "Active" else "Inactive"} • v${reference.version}",
                            11f, INK
                        ), spaced())
                    }
                }
                products.addView(card, spaced())
            }
        }
        if (state.movementError != null) movements.addView(label(state.movementError, 13f, DANGER), spaced())
        else if (state.movementErrorMessage != null) movements.addView(label(inventoryMessage(state.movementErrorMessage), 13f, DANGER), spaced())
        if (state.isLoading || state.movementLoading) {
            movements.addView(label(context.getString(R.string.own_inventory_history_loading), 13f, MUTED), spaced())
        } else if (state.visibleMovements.isEmpty()) {
            movements.addView(label(context.getString(R.string.own_inventory_no_movements), 13f, MUTED), spaced())
        } else {
            state.visibleMovements.forEach { movement ->
                val isPurchase = movement.type == "purchase"
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    background = cardBackground()
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                card.addView(label(
                    "${if (isPurchase) context.getString(R.string.own_inventory_purchase) else context.getString(R.string.own_inventory_adjust_stock)} • ${movement.productTitle}",
                    15f, INK, true
                ))
                val quantityText = if (isPurchase) "+${movement.quantity}" else movement.quantity.toString()
                card.addView(label(context.getString(R.string.own_inventory_quantity_format, quantityText), 13f, if (movement.quantity < 0) DANGER else MUTED))
                if (movement.stockBefore != null && movement.stockAfter != null) {
                    card.addView(label(context.getString(R.string.own_inventory_stock_transition, movement.stockBefore, movement.stockAfter), 13f, MUTED))
                }
                if (isPurchase) {
                    card.addView(label(
                        context.getString(R.string.own_inventory_cost_format, movement.unitCost.toPlainString(), movement.totalCost?.toPlainString().orEmpty()),
                        13f, MUTED
                    ))
                    if (movement.vendorName.isNotBlank()) card.addView(label(context.getString(R.string.own_inventory_vendor, movement.vendorName), 12f, MUTED))
                    if (movement.invoiceRef.isNotBlank()) card.addView(label(context.getString(R.string.own_inventory_invoice, movement.invoiceRef), 12f, MUTED))
                } else {
                    card.addView(label(context.getString(R.string.own_inventory_adjustment_unit_cost, movement.unitCost.toPlainString()), 12f, MUTED))
                }
                if (movement.reason.isNotBlank()) card.addView(label(context.getString(R.string.own_inventory_reason, movement.reason), 12f, MUTED))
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
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.own_inventory_report_subject))
            putExtra(Intent.EXTRA_TEXT, rows)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.own_inventory_share_report)))
    }

    private fun csv(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    private fun inventoryMessage(message: OwnInventoryMessage): String = context.getString(when (message) {
        OwnInventoryMessage.MOVEMENT_LOAD_FAILED -> R.string.own_inventory_movement_load_failed
        OwnInventoryMessage.INVENTORY_LOAD_FAILED -> R.string.own_inventory_load_failed
        OwnInventoryMessage.LOAD_MORE_MOVEMENTS_FAILED -> R.string.own_inventory_load_more_failed
        OwnInventoryMessage.ADJUSTMENT_INPUT_REQUIRED -> R.string.own_inventory_adjustment_input_required
        OwnInventoryMessage.ADJUSTMENT_INVALID -> R.string.own_inventory_adjustment_invalid
        OwnInventoryMessage.ADJUSTMENT_SAVED -> R.string.own_inventory_adjustment_saved
        OwnInventoryMessage.ADJUSTMENT_OUTCOME_UNKNOWN -> R.string.own_inventory_adjustment_outcome_unknown
        OwnInventoryMessage.ADJUSTMENT_FAILED -> R.string.own_inventory_adjustment_failed
    })

    private fun showAdjustmentDialog(product: OwnInventoryProduct) {
        val delta = input(context.getString(R.string.own_inventory_quantity_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED)
        val reason = input(context.getString(R.string.own_inventory_reason_hint))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_inventory_adjustment_title, product.title))
            .setView(dialogBody(listOf(delta, reason)))
            .setNegativeButton(context.getString(R.string.own_common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_common_save)) { _, _ ->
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
