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
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProduct
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryReconciliationStatus

/** Own Inventory UI. It exposes only current stock and stock-adjustment actions. */
class OwnInventoryView(
    context: Context,
    private val actions: Actions,
    private val canManageOrders: Boolean = false,
    pendingEvidenceOrderId: String? = null,
    pendingEvidenceProductId: String? = null,
    private val retainedSnapshot: Boolean = false
) : ScrollView(context) {
    interface Actions {
        fun onReload()
        fun onSearch(query: String)
        fun onMovementFiltersChanged(type: String, fromDate: String, toDate: String)
        fun onAdjustStock(productId: String, binId: String, delta: String, reason: String)
        fun onLoadMoreMovements()
        fun onLoadProductVariants(productId: String)
        fun onExportMovements(reason: String)
        fun onLoadReconciliation()
        fun onLoadReturnRecoveryReconciliation()
        fun onLoadBinTransferReconciliation()
        fun onLoadGrnPurchaseBinReconciliation()
        fun onLoadMoreGrnPurchaseBinReconciliation()
        fun onLoadMoreOrderStockReconciliation()
        fun onOpenOrderDetail(orderId: String, productId: String, evidenceContext: String, autoResumed: Boolean)
        fun onLoadOrderStockConsumptionReconciliation()
        fun onLoadStocktakeApplicationReconciliation()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val exportNotice = TextView(context)
    private val summary = TextView(context)
    private val reconciliationStatus = TextView(context)
    private val reconciliationRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val returnRecoveryStatus = TextView(context)
    private val returnRecoveryRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val binTransferStatus = TextView(context)
    private val binTransferRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val grnPurchaseBinStatus = TextView(context)
    private val grnPurchaseBinRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val grnPurchaseBinLoadMoreButton = button(context.getString(R.string.own_inventory_grn_reconciliation_load_more)) {
        actions.onLoadMoreGrnPurchaseBinReconciliation()
    }
    private val orderStockStatus = TextView(context)
    private val orderStockFreshness = TextView(context)
    private val orderStockRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var isRetainedSnapshot = retainedSnapshot
    private val orderStockLoadMoreButton = button(context.getString(R.string.own_inventory_order_stock_load_more)) {
        actions.onLoadMoreOrderStockReconciliation()
    }
    private val cancelEvidenceResumeButton = button(context.getString(R.string.own_inventory_order_stock_cancel_resume)) {
        pendingEvidenceOrderId = null
        pendingEvidenceProductId = null
        pendingEvidenceNotFound = false
        pendingEvidenceLookupFailed = false
        visibility = View.GONE
    }
    private val retryEvidenceResumeButton = button(context.getString(R.string.own_inventory_order_stock_resume_retry)) {
        pendingEvidenceNotFound = false
        pendingEvidenceLookupFailed = false
        isRetainedSnapshot = false
        visibility = View.GONE
        actions.onLoadOrderStockConsumptionReconciliation()
    }.apply { visibility = View.GONE }
    private val stocktakeApplicationStatus = TextView(context)
    private val stocktakeApplicationRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val products = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val movements = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val loadMoreMovementsButton = button(context.getString(R.string.own_inventory_load_more)) { actions.onLoadMoreMovements() }

    private val movementTypeSpinner = Spinner(context)
    private val movementFromDateInput = EditText(context).apply {
        hint = context.getString(R.string.own_inventory_filter_from_date)
        inputType = InputType.TYPE_CLASS_DATETIME
        setSingleLine(true)
    }
    private val movementToDateInput = EditText(context).apply {
        hint = context.getString(R.string.own_inventory_filter_to_date)
        inputType = InputType.TYPE_CLASS_DATETIME
        setSingleLine(true)
    }
    private val movementFilterStatus = TextView(context)
    private val movementTypeValues = listOf("all", "purchase", "adjustment")

    init {
        isFillViewport = true
        content.addView(label(context.getString(R.string.own_inventory_brand), 12f, MUTED))
        content.addView(label(context.getString(R.string.own_inventory_title), 27f, INK, true))
        content.addView(status, matchWidth())
        content.addView(exportNotice, spaced())
        content.addView(button(context.getString(R.string.own_common_refresh)) { actions.onReload() }, spaced())
        content.addView(summary, spaced())
        content.addView(label(context.getString(R.string.own_inventory_reconciliation_title), 20f, INK, true), spaced())
        content.addView(label(context.getString(R.string.own_inventory_reconciliation_disclaimer), 12f, MUTED), spaced())
        content.addView(reconciliationStatus, spaced())
        content.addView(button(context.getString(R.string.own_inventory_reconciliation_refresh)) {
            actions.onLoadReconciliation()
        }, spaced())
        content.addView(reconciliationRows, spaced())
        content.addView(label(context.getString(R.string.own_inventory_return_recovery_title), 20f, INK, true), spaced())
        content.addView(returnRecoveryStatus, spaced())
        content.addView(button(context.getString(R.string.own_inventory_return_recovery_refresh)) {
            actions.onLoadReturnRecoveryReconciliation()
        }, spaced())
        content.addView(returnRecoveryRows, spaced())
        content.addView(label(context.getString(R.string.own_inventory_bin_transfer_title), 20f, INK, true), spaced())
        content.addView(binTransferStatus, spaced())
        content.addView(button(context.getString(R.string.own_inventory_bin_transfer_refresh)) {
            actions.onLoadBinTransferReconciliation()
        }, spaced())
        content.addView(binTransferRows, spaced())
        content.addView(label(context.getString(R.string.own_inventory_grn_reconciliation_title), 20f, INK, true), spaced())
        content.addView(grnPurchaseBinStatus, spaced())
        content.addView(button(context.getString(R.string.own_inventory_grn_reconciliation_refresh)) {
            actions.onLoadGrnPurchaseBinReconciliation()
        }, spaced())
        content.addView(grnPurchaseBinRows, spaced())
        content.addView(grnPurchaseBinLoadMoreButton, spaced())
        content.addView(label(context.getString(R.string.own_inventory_stocktake_application_title), 20f, INK, true), spaced())
        content.addView(stocktakeApplicationStatus, spaced())
        content.addView(button(context.getString(R.string.own_inventory_stocktake_application_refresh)) {
            actions.onLoadStocktakeApplicationReconciliation()
        }, spaced())
        content.addView(stocktakeApplicationRows, spaced())
        content.addView(label(context.getString(R.string.own_inventory_order_stock_title), 20f, INK, true), spaced())
        content.addView(orderStockStatus, spaced())
        content.addView(orderStockFreshness, spaced())
        content.addView(button(context.getString(R.string.own_inventory_order_stock_refresh)) {
            isRetainedSnapshot = false
            actions.onLoadOrderStockConsumptionReconciliation()
        }, spaced())
        content.addView(orderStockRows, spaced())
        content.addView(orderStockLoadMoreButton, spaced())
        content.addView(cancelEvidenceResumeButton, spaced())
        content.addView(retryEvidenceResumeButton, spaced())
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
        content.addView(label(context.getString(R.string.own_inventory_movement_filter_label), 13f, MUTED, true), spaced())
        val typeLabels = listOf(
            context.getString(R.string.own_inventory_filter_all_types),
            context.getString(R.string.own_inventory_filter_purchases),
            context.getString(R.string.own_inventory_filter_adjustments)
        )
        movementTypeSpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_item, typeLabels
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        movementTypeSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                dispatchMovementFilters()
            }
        }
        content.addView(movementTypeSpinner, spaced())
        movementFromDateInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) dispatchMovementFilters()
        }
        movementToDateInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) dispatchMovementFilters()
        }
        content.addView(movementFromDateInput, spaced())
        content.addView(movementToDateInput, spaced())
        content.addView(movementFilterStatus, spaced())
        content.addView(label(context.getString(R.string.own_inventory_filter_scope_notice), 11f, MUTED), spaced())
        content.addView(button(context.getString(R.string.own_inventory_share_csv)) { shareMovementReport() }, spaced())
        content.addView(movements, spaced())
        content.addView(loadMoreMovementsButton, spaced())
        addView(content)
    }

    private var stateSnapshot: com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot? = null
    private var pendingEvidenceOrderId: String? = pendingEvidenceOrderId
    private var pendingEvidenceProductId: String? = pendingEvidenceProductId
    private var pendingEvidenceNotFound = false
    private var pendingEvidenceLookupFailed = false

    fun render(state: OwnInventoryState) {
        stateSnapshot = state.snapshot
        val pendingOrderId = pendingEvidenceOrderId
        val pendingProductId = pendingEvidenceProductId
        if (!pendingOrderId.isNullOrBlank() && !pendingProductId.isNullOrBlank() &&
            !state.orderStockReconciliationLoading && state.orderStockReconciliationError != null
        ) pendingEvidenceLookupFailed = true
        cancelEvidenceResumeButton.visibility = if (canManageOrders && !pendingOrderId.isNullOrBlank() && !pendingProductId.isNullOrBlank()) View.VISIBLE else View.GONE
        if (canManageOrders && !pendingOrderId.isNullOrBlank() && !pendingProductId.isNullOrBlank() &&
            !pendingEvidenceNotFound && !pendingEvidenceLookupFailed && !state.orderStockReconciliationLoading && state.orderStockReconciliation != null
        ) {
            val pendingRow = state.orderStockReconciliation.rows.firstOrNull {
                it.orderId == pendingOrderId && it.productId == pendingProductId
            }
            if (pendingRow != null) {
                pendingEvidenceOrderId = null
                pendingEvidenceProductId = null
                pendingEvidenceNotFound = false
                pendingEvidenceLookupFailed = false
                actions.onOpenOrderDetail(
                    pendingRow.orderId,
                    pendingRow.productId,
                    context.getString(
                        R.string.own_inventory_order_stock_consumption_detail_context,
                        state.orderStockConsumptionLoadedAt ?: "—",
                        pendingRow.consumedQuantity, pendingRow.linkedQuantity,
                        pendingRow.adjustmentQuantity, pendingRow.binReleaseQuantity,
                        pendingRow.consumedQuantity - pendingRow.linkedQuantity,
                        pendingRow.linkedQuantity - pendingRow.adjustmentQuantity,
                        pendingRow.consumedQuantity - pendingRow.binReleaseQuantity
                    )
                , autoResumed = true)
            } else if (state.orderStockReconciliation.hasMore) {
                actions.onLoadMoreOrderStockReconciliation()
            } else {
                pendingEvidenceLookupFailed = false
                pendingEvidenceNotFound = true
            }
        }
        if (state.movementFilterErrorMessage == null) {
            if (movementFromDateInput.text.toString() != state.movementFromDate) {
                movementFromDateInput.setText(state.movementFromDate)
            }
            if (movementToDateInput.text.toString() != state.movementToDate) {
                movementToDateInput.setText(state.movementToDate)
            }
        }
        val selectedTypeIndex = movementTypeValues.indexOf(state.movementTypeFilter).coerceAtLeast(0)
        if (movementTypeSpinner.selectedItemPosition != selectedTypeIndex) {
            movementTypeSpinner.setSelection(selectedTypeIndex)
        }
        movementFilterStatus.text = state.movementFilterErrorMessage?.let(::inventoryMessage).orEmpty()
        movementFilterStatus.setTextColor(DANGER)
        movementFilterStatus.visibility = if (state.movementFilterErrorMessage == null) View.GONE else View.VISIBLE
        status.text = when {
            state.isLoading -> context.getString(R.string.own_inventory_loading)
            state.permissionDenied -> context.getString(R.string.own_inventory_permission_denied)
            state.error != null -> state.error
            state.errorMessage != null -> inventoryMessage(state.errorMessage)
            state.success != null -> state.success
            state.successMessage != null -> inventoryMessage(state.successMessage)
            state.activeBinsLoading -> context.getString(R.string.own_inventory_bins_loading)
            state.activeBinsError != null -> context.getString(R.string.own_inventory_bins_error, state.activeBinsError)
            state.activeBins.isEmpty() -> context.getString(R.string.own_inventory_bins_required)
            state.visibleProducts.isEmpty() -> context.getString(R.string.own_inventory_empty)
            else -> context.getString(R.string.own_inventory_product_count, state.visibleProducts.size)
        }
        if (state.exportLoading) status.text = context.getString(R.string.own_inventory_export_loading)
        state.exportError?.let { status.text = it }
        exportNotice.text = if (state.exportTruncated) {
            context.getString(R.string.own_inventory_export_truncated, state.exportRowCount, state.exportTotalCount)
        } else {
            context.getString(R.string.own_inventory_export_complete, state.exportRowCount)
        }
        exportNotice.setTextColor(if (state.exportTruncated) AdminDesignTokens.Status.warning else AdminDesignTokens.Status.success)
        exportNotice.visibility = if (state.exportRowCount > 0) View.VISIBLE else View.GONE
        status.setTextColor(if (state.error != null || state.errorMessage != null || state.permissionDenied || state.exportError != null) DANGER else MUTED)
        reconciliationStatus.text = when {
            state.reconciliationLoading -> context.getString(R.string.own_inventory_reconciliation_loading)
            state.reconciliationError != null -> context.getString(R.string.own_inventory_reconciliation_failed, state.reconciliationError)
            state.reconciliation == null -> context.getString(R.string.own_inventory_reconciliation_not_loaded)
            else -> context.getString(
                R.string.own_inventory_reconciliation_summary,
                state.reconciliation.productCount,
                state.reconciliation.anchoredMatchCount,
                state.reconciliation.stockMismatchCount,
                state.reconciliation.noAdjustmentAnchorCount,
                state.reconciliation.purchaseAfterAnchorCount,
                state.reconciliation.unlinkedGrnLedgerCount,
                state.reconciliation.unlinkedAcceptedReceiptLineCount,
                state.reconciliation.openingBalanceUnverifiedCount
            ) + "\n" + context.getString(
                R.string.own_inventory_reconciliation_bin_summary,
                state.reconciliation.binAllocationOverageCount,
                state.reconciliation.binAllocationOverageUnits
            )
        }
        reconciliationStatus.setTextColor(
            if (state.reconciliationError != null ||
                (state.reconciliation?.stockMismatchCount ?: 0) > 0 ||
                (state.reconciliation?.unlinkedGrnLedgerCount ?: 0) > 0 ||
                (state.reconciliation?.binAllocationOverageCount ?: 0) > 0)
                DANGER else MUTED
        )
        returnRecoveryStatus.text = when {
            state.returnRecoveryLoading -> context.getString(R.string.own_inventory_return_recovery_loading)
            state.returnRecoveryError != null -> context.getString(R.string.own_inventory_return_recovery_error, state.returnRecoveryError)
            state.returnRecoveryReconciliation == null -> context.getString(R.string.own_inventory_reconciliation_not_loaded)
            else -> context.getString(
                R.string.own_inventory_return_recovery_summary,
                state.returnRecoveryReconciliation.productCount,
                state.returnRecoveryReconciliation.acceptedQuantity,
                state.returnRecoveryReconciliation.recoveredQuantity,
                state.returnRecoveryReconciliation.pendingQuantity,
                state.returnRecoveryReconciliation.unassignedQuantity,
                state.returnRecoveryReconciliation.overRecoveredQuantity,
                state.returnRecoveryReconciliation.assignmentOverage
            )
        }
        returnRecoveryStatus.setTextColor(
            if (state.returnRecoveryError != null ||
                (state.returnRecoveryReconciliation?.pendingQuantity ?: 0L) > 0 ||
                (state.returnRecoveryReconciliation?.unassignedQuantity ?: 0L) > 0 ||
                (state.returnRecoveryReconciliation?.overRecoveredQuantity ?: 0L) > 0 ||
                (state.returnRecoveryReconciliation?.assignmentOverage ?: 0L) > 0) DANGER else MUTED
        )
        returnRecoveryRows.removeAllViews()
        state.returnRecoveryReconciliation?.rows?.forEach { row ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            card.addView(label(row.productTitle, 14f, INK, true))
            card.addView(label(context.getString(
                R.string.own_inventory_return_recovery_product_summary,
                row.acceptedQuantity, row.recoveredQuantity, row.pendingQuantity
            ), 12f, MUTED))
            card.addView(label(context.getString(
                R.string.own_inventory_return_recovery_bin_summary,
                row.unassignedQuantity, row.overRecoveredQuantity, row.assignmentOverage
            ), 12f, if (row.unassignedQuantity > 0 || row.overRecoveredQuantity > 0 || row.assignmentOverage > 0) DANGER else MUTED))
            returnRecoveryRows.addView(card, spaced())
        }
        binTransferStatus.text = when {
            state.binTransferLoading -> context.getString(R.string.own_inventory_bin_transfer_loading)
            state.binTransferError != null -> context.getString(R.string.own_inventory_bin_transfer_error, state.binTransferError)
            state.binTransferReconciliation == null -> context.getString(R.string.own_inventory_reconciliation_not_loaded)
            else -> context.getString(
                R.string.own_inventory_bin_transfer_summary,
                state.binTransferReconciliation.productCount,
                state.binTransferReconciliation.transferEventCount,
                state.binTransferReconciliation.transferredUnits,
                state.binTransferReconciliation.inconsistentTransferEventCount,
                state.binTransferReconciliation.binBalanceMismatchCount,
                state.binTransferReconciliation.binBalanceDifferenceUnits
            )
        }
        binTransferStatus.setTextColor(
            if (state.binTransferError != null ||
                (state.binTransferReconciliation?.inconsistentTransferEventCount ?: 0L) > 0 ||
                (state.binTransferReconciliation?.binBalanceMismatchCount ?: 0) > 0) DANGER else MUTED
        )
        binTransferRows.removeAllViews()
        state.binTransferReconciliation?.rows?.forEach { row ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            card.addView(label(row.productTitle, 14f, INK, true))
            card.addView(label(context.getString(
                R.string.own_inventory_bin_transfer_row, row.transferCount, row.transferredUnits, row.inconsistentEventCount
            ), 12f, MUTED))
            card.addView(label(context.getString(
                R.string.own_inventory_bin_transfer_balance, row.allocationLedgerTotal, row.binBalanceTotal, row.balanceDifference
            ), 12f, if (row.balanceDifference != 0L || row.inconsistentEventCount > 0) DANGER else MUTED))
            binTransferRows.addView(card, spaced())
        }
        grnPurchaseBinStatus.text = when {
            state.grnPurchaseBinLoading -> context.getString(R.string.own_inventory_grn_reconciliation_loading)
            state.grnPurchaseBinError != null -> context.getString(R.string.own_inventory_grn_reconciliation_error, state.grnPurchaseBinError)
            state.grnPurchaseBinReconciliation == null -> context.getString(R.string.own_inventory_reconciliation_not_loaded)
            else -> context.getString(
                R.string.own_inventory_grn_reconciliation_summary,
                state.grnPurchaseBinReconciliation.acceptedLineCount,
                state.grnPurchaseBinReconciliation.mismatchLineCount,
                state.grnPurchaseBinReconciliation.missingPurchaseLineCount,
                state.grnPurchaseBinReconciliation.purchaseQuantityMismatchLineCount,
                state.grnPurchaseBinReconciliation.missingBinAllocationLineCount,
                state.grnPurchaseBinReconciliation.binAllocationQuantityMismatchLineCount,
                state.grnPurchaseBinReconciliation.acceptedQuantityTotal,
                state.grnPurchaseBinReconciliation.purchaseQuantityTotal,
                state.grnPurchaseBinReconciliation.binAllocationQuantityTotal
            )
        }
        grnPurchaseBinStatus.setTextColor(
            if (state.grnPurchaseBinError != null || (state.grnPurchaseBinReconciliation?.mismatchLineCount ?: 0) > 0) DANGER else MUTED
        )
        grnPurchaseBinRows.removeAllViews()
        state.grnPurchaseBinReconciliation?.rows?.forEach { row ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            card.addView(label(row.productTitle, 14f, INK, true))
            card.addView(label(context.getString(
                R.string.own_inventory_grn_reconciliation_row,
                row.receiptNumber, row.purchaseOrderNumber, row.receivedQuantity, row.acceptedQuantity,
                row.purchaseQuantity?.toString() ?: "—", row.binQuantity?.toString() ?: "—"
            ), 12f, MUTED))
            card.addView(label(context.getString(
                R.string.own_inventory_grn_reconciliation_bin,
                row.destinationBinCode ?: row.destinationBinId ?: "—",
                row.receiptItemId
            ), 12f, MUTED))
            if (!row.sourceReplacementShipmentId.isNullOrBlank()) {
                card.addView(label(context.getString(
                    R.string.own_inventory_grn_reconciliation_replacement_source,
                    row.replacementShipmentNumber ?: row.sourceReplacementShipmentId,
                    row.supplierShipmentReference.orEmpty(),
                    row.replacementShipmentStatus.orEmpty(),
                    row.replacementPostedAt.orEmpty()
                ), 11f, INK))
            }
            val issues = buildList {
                if (row.missingPurchase) add(context.getString(R.string.own_inventory_grn_issue_missing_purchase))
                if (row.purchaseMismatch) add(context.getString(R.string.own_inventory_grn_issue_purchase_mismatch))
                if (row.missingBin) add(context.getString(R.string.own_inventory_grn_issue_missing_bin))
                if (row.binMismatch) add(context.getString(R.string.own_inventory_grn_issue_bin_mismatch))
            }.joinToString(" • ")
            card.addView(label(
                issues.ifBlank { context.getString(R.string.own_inventory_grn_reconciliation_no_issue) },
                12f, if (issues.isBlank()) MUTED else DANGER
            ))
            grnPurchaseBinRows.addView(card, spaced())
        }
        grnPurchaseBinLoadMoreButton.visibility =
            if (state.grnPurchaseBinReconciliation?.hasMore == true) View.VISIBLE else View.GONE
        grnPurchaseBinLoadMoreButton.isEnabled = !state.grnPurchaseBinLoading

        orderStockStatus.text = when {
            state.orderStockReconciliationLoading -> context.getString(R.string.own_inventory_order_stock_loading)
            state.orderStockReconciliationError != null -> context.getString(R.string.own_inventory_order_stock_error, state.orderStockReconciliationError)
            state.orderStockReconciliation == null -> context.getString(R.string.own_inventory_reconciliation_not_loaded)
            else -> context.getString(
                R.string.own_inventory_order_stock_summary,
                state.orderStockReconciliation.mismatchCount,
                state.orderStockReconciliation.consumedQuantity,
                state.orderStockReconciliation.linkedQuantity,
                state.orderStockReconciliation.adjustmentQuantity,
                state.orderStockReconciliation.binReleaseQuantity
            ) + "\n" + context.getString(
                R.string.own_inventory_order_stock_gaps,
                state.orderStockReconciliation.reservationLinkGapUnits,
                state.orderStockReconciliation.adjustmentLinkGapUnits,
                state.orderStockReconciliation.binReleaseGapUnits
            )
        }
        if (pendingEvidenceNotFound) {
            orderStockStatus.append("\n" + context.getString(R.string.own_inventory_order_stock_resume_missing))
        } else if (pendingEvidenceLookupFailed) {
            orderStockStatus.append("\n" + context.getString(R.string.own_inventory_order_stock_resume_failed))
        }
        retryEvidenceResumeButton.visibility = if (pendingEvidenceNotFound || pendingEvidenceLookupFailed) View.VISIBLE else View.GONE
        if (state.orderStockReconciliationError != null && state.orderStockReconciliation != null) {
            isRetainedSnapshot = true
            orderStockStatus.append("\n" + context.getString(R.string.own_inventory_order_stock_stale_after_error))
        }
        orderStockFreshness.text = state.orderStockConsumptionLoadedAt?.let {
            val snapshotKind = context.getString(
                if (isRetainedSnapshot) R.string.own_inventory_order_stock_snapshot_retained
                else R.string.own_inventory_order_stock_snapshot_refreshed
            )
            context.getString(R.string.own_inventory_order_stock_freshness, snapshotKind, it)
        }.orEmpty()
        orderStockFreshness.visibility = if (state.orderStockConsumptionLoadedAt != null) View.VISIBLE else View.GONE
        orderStockFreshness.setTextColor(MUTED)
        orderStockStatus.setTextColor(
            if (state.orderStockReconciliationError != null || (state.orderStockReconciliation?.mismatchCount ?: 0) > 0) DANGER else MUTED
        )
        orderStockLoadMoreButton.visibility = if (state.orderStockReconciliation?.hasMore == true) View.VISIBLE else View.GONE
        orderStockLoadMoreButton.isEnabled = !state.orderStockReconciliationLoading
        orderStockRows.removeAllViews()
        state.orderStockReconciliation?.rows?.forEach { row ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            card.addView(label(row.productTitle, 14f, INK, true))
            card.addView(label(context.getString(
                R.string.own_inventory_order_stock_row, row.orderId,
                row.consumedQuantity, row.linkedQuantity, row.adjustmentQuantity, row.binReleaseQuantity
            ), 12f, DANGER))
            if (canManageOrders) {
                card.addView(button(context.getString(R.string.own_inventory_order_stock_open_order)) {
                    actions.onOpenOrderDetail(
                        row.orderId,
                        row.productId,
                        context.getString(
                            R.string.own_inventory_order_stock_consumption_detail_context,
                            state.orderStockConsumptionLoadedAt ?: "—",
                            row.reservationQuantity, row.reservationEventQuantity,
                            row.adjustmentQuantity, row.binReleaseQuantity,
                            row.unmatchedReservationQuantity, row.overConsumedQuantity,
                            row.adjustmentDifference, row.binDifference
                        )
                    , autoResumed = false)
                }, spaced())
            }
            orderStockRows.addView(card, spaced())
        }
        stocktakeApplicationStatus.text = when {
            state.stocktakeApplicationLoading -> context.getString(R.string.own_inventory_stocktake_application_loading)
            state.stocktakeApplicationError != null -> context.getString(R.string.own_inventory_stocktake_application_error, state.stocktakeApplicationError)
            state.stocktakeApplicationReconciliation == null -> context.getString(R.string.own_inventory_reconciliation_not_loaded)
            else -> context.getString(
                R.string.own_inventory_stocktake_application_summary,
                state.stocktakeApplicationReconciliation.appliedLineCount,
                state.stocktakeApplicationReconciliation.approvedPendingApplicationCount,
                state.stocktakeApplicationReconciliation.staleLineCount,
                state.stocktakeApplicationReconciliation.supersededLineCount,
                state.stocktakeApplicationReconciliation.missingBinEventCount,
                state.stocktakeApplicationReconciliation.mismatchedBinEventCount
            )
        }
        stocktakeApplicationStatus.setTextColor(
            if (state.stocktakeApplicationError != null ||
                (state.stocktakeApplicationReconciliation?.missingBinEventCount ?: 0) > 0 ||
                (state.stocktakeApplicationReconciliation?.mismatchedBinEventCount ?: 0) > 0) DANGER else MUTED
        )
        stocktakeApplicationRows.removeAllViews()
        state.stocktakeApplicationReconciliation?.rows?.forEach { row ->
            val issue = when (row.issue) {
                "applied_event_mismatch" -> R.string.own_inventory_stocktake_application_issue_mismatch
                "stale_requires_new_revision" -> R.string.own_inventory_stocktake_application_issue_stale
                else -> R.string.own_inventory_stocktake_application_issue_pending
            }
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            card.addView(label(row.productTitle, 14f, INK, true))
            card.addView(label(context.getString(
                R.string.own_inventory_stocktake_application_row, row.sessionId.take(8), row.revision,
                row.binSnapshot, row.approvedCount?.toString() ?: "—", row.delta
            ), 12f, MUTED))
            card.addView(label(context.getString(issue), 12f, DANGER))
            stocktakeApplicationRows.addView(card, spaced())
        }
        reconciliationRows.removeAllViews()
        state.reconciliation?.products?.forEach { row ->
            val statusText = context.getString(when (row.status) {
                OwnInventoryReconciliationStatus.ANCHORED_MATCH -> R.string.own_inventory_reconciliation_status_match
                OwnInventoryReconciliationStatus.STOCK_MISMATCH -> R.string.own_inventory_reconciliation_status_mismatch
                OwnInventoryReconciliationStatus.NO_ADJUSTMENT_ANCHOR -> R.string.own_inventory_reconciliation_status_no_anchor
                OwnInventoryReconciliationStatus.PURCHASE_AFTER_ANCHOR -> R.string.own_inventory_reconciliation_status_purchase_after
                OwnInventoryReconciliationStatus.UNLINKED_GRN_LEDGER -> R.string.own_inventory_reconciliation_status_unlinked_grn
            })
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            card.addView(label(row.productTitle, 14f, INK, true))
            card.addView(label(context.getString(
                R.string.own_inventory_reconciliation_product_detail,
                row.currentStock,
                row.latestAdjustmentStockAfter?.toString() ?: "—",
                row.adjustmentCount,
                row.purchaseCount,
                row.acceptedReceiptLineCount,
                row.unlinkedAcceptedReceiptLineCount
            ), 12f, MUTED))
            if (row.allocatedBinQuantity > 0 || row.binAllocationOverage > 0) {
                card.addView(label(context.getString(
                    R.string.own_inventory_reconciliation_bin_detail,
                    row.allocatedBinQuantity, row.currentStock, row.binAllocationOverage
                ), 12f, if (row.binAllocationOverage > 0) DANGER else MUTED, row.binAllocationOverage > 0))
            }
            card.addView(label(statusText, 12f,
                if (row.status == OwnInventoryReconciliationStatus.STOCK_MISMATCH ||
                    row.status == OwnInventoryReconciliationStatus.UNLINKED_GRN_LEDGER) DANGER else MUTED, true))
            card.addView(label(context.getString(R.string.own_inventory_reconciliation_opening_unverified), 11f, MUTED))
            reconciliationRows.addView(card, spaced())
        }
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
                    button(context.getString(R.string.own_inventory_adjust_stock)) { showAdjustmentDialog(product, state.activeBins) }
                        .apply { isEnabled = !busy && !state.activeBinsLoading && state.activeBins.isNotEmpty() },
                    LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
                    )
                )
                card.addView(row, spaced())
                card.addView(button(context.getString(R.string.own_inventory_variant_identity_button)) {
                    actions.onLoadProductVariants(product.id)
                }, spaced())
                if (state.variantReferencesLoadingProductId == product.id) {
                    card.addView(label(context.getString(R.string.own_inventory_variant_loading), 11f, MUTED), spaced())
                }
                state.variantReferencesErrors[product.id]?.let {
                    card.addView(label(it, 11f, DANGER), spaced())
                }
                state.variantReferencesByProduct[product.id]?.let { references ->
                    card.addView(label(
                        context.getString(R.string.own_inventory_variant_stock_note),
                        10f, MUTED, true
                    ), spaced())
                    if (references.isEmpty()) card.addView(label(context.getString(R.string.own_inventory_variant_empty), 11f, MUTED), spaced())
                    references.forEach { reference ->
                        card.addView(label(
                            context.getString(
                                R.string.own_inventory_variant_item_format,
                                reference.sku, reference.barcode ?: "—",
                                reference.optionValues.entries.joinToString(" / ") { "${it.key}: ${it.value}" },
                                context.getString(if (reference.isActive) R.string.own_inventory_variant_active else R.string.own_inventory_variant_inactive),
                                reference.version
                            ),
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

    private fun dispatchMovementFilters() {
        val position = movementTypeSpinner.selectedItemPosition.coerceIn(0, movementTypeValues.lastIndex)
        actions.onMovementFiltersChanged(
            movementTypeValues[position],
            movementFromDateInput.text.toString(),
            movementToDateInput.text.toString()
        )
    }

    private fun shareMovementReport() {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_inventory_export_reason_hint)
            minLines = 2
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_inventory_export_title))
            .setMessage(context.getString(R.string.own_inventory_export_message))
            .setView(reason)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(context.getString(R.string.own_inventory_export_create)) { _, _ ->
                actions.onExportMovements(reason.text.toString().trim())
            }
            .show()
    }

    private fun csv(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    private fun inventoryMessage(message: OwnInventoryMessage): String = context.getString(when (message) {
        OwnInventoryMessage.MOVEMENT_LOAD_FAILED -> R.string.own_inventory_movement_load_failed
        OwnInventoryMessage.INVENTORY_LOAD_FAILED -> R.string.own_inventory_load_failed
        OwnInventoryMessage.LOAD_MORE_MOVEMENTS_FAILED -> R.string.own_inventory_load_more_failed
        OwnInventoryMessage.MOVEMENT_FILTER_INVALID -> R.string.own_inventory_filter_invalid
        OwnInventoryMessage.ADJUSTMENT_INPUT_REQUIRED -> R.string.own_inventory_adjustment_input_required
        OwnInventoryMessage.ADJUSTMENT_INVALID -> R.string.own_inventory_adjustment_invalid
        OwnInventoryMessage.ADJUSTMENT_SAVED -> R.string.own_inventory_adjustment_saved
        OwnInventoryMessage.ADJUSTMENT_OUTCOME_UNKNOWN -> R.string.own_inventory_adjustment_outcome_unknown
        OwnInventoryMessage.ADJUSTMENT_FAILED -> R.string.own_inventory_adjustment_failed
    })

    private fun showAdjustmentDialog(product: OwnInventoryProduct, activeBins: List<OwnActiveBinOption>) {
        if (activeBins.isEmpty()) {
            status.text = context.getString(R.string.own_inventory_bins_required)
            return
        }
        val delta = input(context.getString(R.string.own_inventory_quantity_hint),
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED)
        val reason = input(context.getString(R.string.own_inventory_reason_hint))
        var selectedBinId: String? = null
        val binPicker = TextView(context).apply {
            text = context.getString(R.string.own_inventory_adjustment_bin_select)
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(dp(12), dp(13), dp(12), dp(13))
            setBackground(cardBackground())
            setOnClickListener {
                AlertDialog.Builder(context)
                    .setTitle(R.string.own_inventory_adjustment_bin_title)
                    .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                        selectedBinId = activeBins[which].id
                        text = activeBins[which].displayName
                        dialog.dismiss()
                    }
                    .setNegativeButton(R.string.own_common_cancel, null)
                    .show()
            }
        }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(label(context.getString(R.string.own_inventory_adjustment_bin_notice), 12f, MUTED))
            addView(binPicker, spaced())
            addView(delta, spaced())
            addView(reason, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_inventory_adjustment_title, product.title))
            .setView(form)
            .setNegativeButton(context.getString(R.string.own_common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_common_save), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val binId = selectedBinId
                if (binId == null) {
                    binPicker.error = context.getString(R.string.own_inventory_adjustment_bin_required)
                    return@setOnClickListener
                }
                val amount = delta.text.toString().trim().toIntOrNull()
                if (amount == null || amount == 0) {
                    delta.error = context.getString(R.string.own_inventory_adjustment_invalid)
                    return@setOnClickListener
                }
                if (reason.text.toString().trim().length !in 3..500) {
                    reason.error = context.getString(R.string.own_inventory_adjustment_reason_invalid)
                    return@setOnClickListener
                }
                actions.onAdjustStock(product.id, binId, delta.text.toString(), reason.text.toString())
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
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
