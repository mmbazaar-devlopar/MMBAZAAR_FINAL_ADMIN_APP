package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinStockProductBalance

class OwnBinStockView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {

    interface Actions {
        fun onBack()
        fun onReload()
        fun onAllocate(productId: String, quantity: String, reason: String)
        fun onRelease(productId: String, quantity: String, reason: String)
        fun onTransfer(productId: String, destinationBinId: String, quantity: String, reason: String)
        fun onLoadHistory()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(22), dp(20), dp(28))
        setBackgroundColor(0xFFF6F8FC.toInt())
    }
    private val heading = TextView(context)
    private val status = TextView(context)
    private val summary = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var latestState = OwnBinStockState()
    private var historyDialogPending = false

    init {
        isFillViewport = true
        content.addView(button(context.getString(R.string.own_bin_stock_back)) { actions.onBack() })
        content.addView(label(context.getString(R.string.own_bin_stock_title), 24f, INK, true), spaced())
        content.addView(heading, spaced())
        content.addView(status, spaced())
        content.addView(summary, spaced())
        content.addView(button(context.getString(R.string.own_bin_stock_refresh)) { actions.onReload() }, spaced())
        content.addView(button(context.getString(R.string.own_bin_stock_allocate)) { showAllocateDialog() }, spaced())
        content.addView(button(context.getString(R.string.own_bin_stock_history)) {
            historyDialogPending = true
            actions.onLoadHistory()
        }, spaced())
        content.addView(rows, spaced())
        addView(content)
    }

    fun render(state: OwnBinStockState) {
        latestState = state
        val directory = state.directory
        heading.text = if (directory == null) "" else
            context.getString(R.string.own_bin_stock_bin_heading,
                directory.warehouseName, directory.warehouseCode,
                directory.binName, directory.binCode, directory.locationPath)
        status.text = when {
            state.loading -> context.getString(R.string.own_bin_stock_loading)
            state.saving -> context.getString(R.string.own_bin_stock_saving)
            state.historyLoading -> context.getString(R.string.own_bin_stock_history_loading)
            state.error != null -> context.getString(R.string.own_bin_stock_error, state.error)
            state.notice != null -> state.notice
            directory == null || directory.warehouseStatus != "active" || directory.binStatus != "active" ->
                context.getString(R.string.own_bin_stock_bin_archived)
            else -> context.getString(R.string.own_bin_stock_aggregate_notice)
        }
        status.setTextColor(if (state.error != null) ERROR else MUTED)
        val overageProducts = directory?.products?.count { it.allocationOverage > 0 } ?: 0
        summary.text = when {
            directory == null -> ""
            overageProducts > 0 -> context.getString(R.string.own_bin_stock_overage_warning, overageProducts)
            directory.productsTruncated -> context.getString(R.string.own_bin_stock_truncated, directory.productCount)
            else -> context.getString(R.string.own_bin_stock_no_overage)
        }
        summary.setTextColor(if (overageProducts > 0) ERROR else MUTED)
        content.getChildAt(5)?.isEnabled = !state.loading && !state.saving
        content.getChildAt(6)?.isEnabled = !state.loading && !state.saving &&
            directory != null && directory.warehouseStatus == "active" && directory.binStatus == "active"
        content.getChildAt(7)?.isEnabled = !state.loading && !state.saving
        rows.removeAllViews()
        directory?.products?.filter { it.binQuantity > 0 }?.forEach {
            rows.addView(productCard(it, state), spaced())
        }
        if (directory != null && directory.products.none { it.binQuantity > 0 }) {
            rows.addView(label(context.getString(R.string.own_bin_stock_empty), 13f, MUTED), spaced())
        }
        renderHistoryDialog(state)
    }

    private fun productCard(product: OwnBinStockProductBalance, state: OwnBinStockState): android.view.View {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground()
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        card.addView(label(product.productTitle, 15f, INK, true))
        card.addView(label(context.getString(R.string.own_bin_stock_bin_quantity, product.binQuantity), 14f, INK, true), spaced())
        card.addView(label(
            context.getString(R.string.own_bin_stock_aggregate_line,
                product.aggregateStock, product.allocatedTotal, product.unallocatedStock),
            11f, MUTED
        ), spaced())
        if (product.allocationOverage > 0) {
            card.addView(label(context.getString(R.string.own_bin_stock_product_overage, product.allocationOverage), 12f, ERROR, true), spaced())
        }
        if (state.loading || state.saving) return card
        card.addView(button(context.getString(R.string.own_bin_stock_release)) {
            showQuantityDialog(product)
        }, spaced())
        val directory = state.directory
        if (directory != null && directory.warehouseStatus == "active" && directory.binStatus == "active" &&
            product.allocationOverage == 0 && directory.activeBins.isNotEmpty()) {
            card.addView(button(context.getString(R.string.own_bin_stock_transfer)) {
                showTransferDialog(product, directory.activeBins)
            }, spaced())
        }
        return card
    }

    private fun showAllocateDialog() {
        val directory = latestState.directory ?: return
        if (directory.binStatus != "active" || directory.warehouseStatus != "active") return
        val candidates = directory.products.filter { it.unallocatedStock > 0 && it.allocationOverage == 0 }
        if (candidates.isEmpty()) {
            status.text = context.getString(R.string.own_bin_stock_no_unallocated)
            return
        }
        val form = form()
        var selectedProductId: String? = null
        val picker = picker(context.getString(R.string.own_bin_stock_select_product))
        picker.setOnClickListener {
            AlertDialog.Builder(context)
                .setTitle(R.string.own_bin_stock_select_product)
                .setSingleChoiceItems(candidates.map {
                    it.productTitle + " • " + context.getString(R.string.own_bin_stock_unallocated_value, it.unallocatedStock)
                }.toTypedArray(), -1) { dialog, which ->
                    val selected = candidates[which]
                    selectedProductId = selected.productId
                    picker.text = selected.productTitle
                    dialog.dismiss()
                }
                .setNegativeButton(R.string.own_bin_stock_cancel, null)
                .show()
        }
        val quantity = field(form, R.string.own_bin_stock_quantity, InputType.TYPE_CLASS_NUMBER)
        val reason = field(form, R.string.own_bin_stock_reason)
        form.addView(label(context.getString(R.string.own_bin_stock_aggregate_notice), 12f, MUTED), spaced())
        form.addView(picker, spaced())
        form.addView(quantity, spaced())
        form.addView(reason, spaced())
        showActionDialog(R.string.own_bin_stock_allocate_title, form) {
            val productId = selectedProductId ?: run {
                picker.error = context.getString(R.string.own_bin_stock_product_required)
                return@showActionDialog false
            }
            if (!valid(quantity, reason)) return@showActionDialog false
            actions.onAllocate(productId, quantity.text.toString(), reason.text.toString())
            true
        }
    }

    private fun showQuantityDialog(product: OwnBinStockProductBalance) {
        val form = form()
        val quantity = field(form, R.string.own_bin_stock_quantity, InputType.TYPE_CLASS_NUMBER)
        val reason = field(form, R.string.own_bin_stock_reason)
        form.addView(label(
            context.getString(R.string.own_bin_stock_release_limit, product.binQuantity),
            12f, MUTED
        ), spaced())
        form.addView(quantity, spaced())
        form.addView(reason, spaced())
        showActionDialog(R.string.own_bin_stock_release_title, form) {
            if (!valid(quantity, reason)) return@showActionDialog false
            actions.onRelease(product.productId, quantity.text.toString(), reason.text.toString())
            true
        }
    }

    private fun showTransferDialog(product: OwnBinStockProductBalance, destinations: List<OwnActiveBinOption>) {
        val form = form()
        var selectedBinId: String? = null
        val picker = picker(context.getString(R.string.own_bin_stock_select_destination))
        picker.setOnClickListener {
            AlertDialog.Builder(context)
                .setTitle(R.string.own_bin_stock_select_destination)
                .setSingleChoiceItems(destinations.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                    selectedBinId = destinations[which].id
                    picker.text = destinations[which].displayName
                    dialog.dismiss()
                }
                .setNegativeButton(R.string.own_bin_stock_cancel, null)
                .show()
        }
        val quantity = field(form, R.string.own_bin_stock_quantity, InputType.TYPE_CLASS_NUMBER)
        val reason = field(form, R.string.own_bin_stock_reason)
        form.addView(label(product.productTitle + " • " +
            context.getString(R.string.own_bin_stock_release_limit, product.binQuantity), 12f, MUTED))
        form.addView(picker, spaced())
        form.addView(quantity, spaced())
        form.addView(reason, spaced())
        showActionDialog(R.string.own_bin_stock_transfer_title, form) {
            val destination = selectedBinId ?: run {
                picker.error = context.getString(R.string.own_bin_stock_destination_required)
                return@showActionDialog false
            }
            if (!valid(quantity, reason)) return@showActionDialog false
            actions.onTransfer(product.productId, destination, quantity.text.toString(), reason.text.toString())
            true
        }
    }

    private fun showActionDialog(title: Int, form: LinearLayout, action: () -> Boolean) {
        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(ScrollView(context).apply { addView(form) })
            .setNegativeButton(R.string.own_bin_stock_cancel, null)
            .setPositiveButton(R.string.own_bin_stock_confirm, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (action()) dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun valid(quantity: EditText, reason: EditText): Boolean {
        val amount = quantity.text.toString().trim().toIntOrNull()
        if (amount == null || amount <= 0) {
            quantity.error = context.getString(R.string.own_bin_stock_validation_quantity)
            return false
        }
        if (reason.text.toString().trim().length !in 3..500) {
            reason.error = context.getString(R.string.own_bin_stock_validation_reason)
            return false
        }
        return true
    }

    private fun renderHistoryDialog(state: OwnBinStockState) {
        if (!historyDialogPending || state.historyLoading) return
        historyDialogPending = false
        val message = when {
            state.historyError != null -> context.getString(R.string.own_bin_stock_history_error, state.historyError)
            state.history.isEmpty() -> context.getString(R.string.own_bin_stock_history_empty)
            else -> state.history.joinToString("\n\n") { event ->
                val type = when (event.eventType) {
                    "allocation" -> context.getString(R.string.own_bin_stock_event_allocation)
                    "release" -> context.getString(R.string.own_bin_stock_event_release)
                    "transfer" -> context.getString(R.string.own_bin_stock_event_transfer)
                    else -> event.eventType
                }
                val locations = listOfNotNull(
                    event.fromBinLabel?.let { context.getString(R.string.own_bin_stock_history_from, it) },
                    event.toBinLabel?.let { context.getString(R.string.own_bin_stock_history_to, it) }
                ).joinToString("\n")
                type + " • " + event.productTitle + " • " + event.quantity +
                    (if (locations.isBlank()) "" else "\n$locations") +
                    "\n" + event.createdAt + "\n" + event.reason
            }
        }
        val builder = AlertDialog.Builder(context)
            .setTitle(R.string.own_bin_stock_history_title)
            .setMessage(message)
            .setPositiveButton(R.string.own_bin_stock_cancel, null)
        if (state.historyError != null) {
            builder.setNeutralButton(R.string.own_bin_stock_retry) { _, _ ->
                historyDialogPending = true
                actions.onLoadHistory()
            }
        }
        builder.show()
    }

    private fun form() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(4))
    }

    private fun field(parent: LinearLayout, hint: Int, inputType: Int = InputType.TYPE_CLASS_TEXT): EditText {
        parent.addView(label(context.getString(hint), 12f, MUTED, true))
        return EditText(context).apply {
            setSingleLine(true)
            this.inputType = inputType
            textSize = 14f
        }
    }

    private fun picker(value: String) = TextView(context).apply {
        text = value
        textSize = 14f
        setTextColor(INK)
        setPadding(dp(10), dp(13), dp(10), dp(13))
        setBackground(cardBackground())
    }

    private fun button(title: String, onClick: () -> Unit) = android.widget.Button(context).apply {
        text = title
        isAllCaps = false
        minHeight = dp(46)
        setOnClickListener { onClick() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun cardBackground() = android.graphics.drawable.GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), 0xFFE6E9EF.toInt())
    }

    private fun spaced() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(9) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val INK = 0xFF172033.toInt()
        const val MUTED = 0xFF6B7280.toInt()
        const val ERROR = 0xFFB42318.toInt()
    }
}
