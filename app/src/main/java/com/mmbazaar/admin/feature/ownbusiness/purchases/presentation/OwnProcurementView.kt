package com.mmbazaar.admin.feature.ownbusiness.purchases.presentation

import com.mmbazaar.admin.R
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
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.*
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDestinationOption
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption
import java.math.BigDecimal

private data class OwnGrnInspectionCheckField(
    val checkId: String,
    val label: String,
    val group: android.widget.RadioGroup,
    val note: EditText,
    val error: TextView
)

private data class OwnGrnInspectionLineFields(
    val line: OwnGoodsReceiptLine,
    val accepted: EditText,
    val sampleSize: EditText,
    val sampleBasis: TextView,
    val checks: List<OwnGrnInspectionCheckField>
)

/** Own-only procurement workspace. All writes are routed through the authenticated procurement controller. */
class OwnProcurementView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun saveVendor(draft: OwnProcurementVendorDraft)
        fun transitionVendor(id: String, targetStatus: String, reason: String)
        fun createRequisition(input: OwnProcurementRequisitionInput)
        fun openRequisition(id: String)
        fun createRfq(input: OwnProcurementRfqDraft)
        fun reviewRequisition(id: String, approved: Boolean, lines: List<OwnProcurementLineInput>, note: String)
        fun openRfq(id: String)
        fun recordQuotation(input: OwnVendorQuotationInput)
        fun awardQuotation(quotationId: String, warehouseId: String, notes: String)
        fun openPurchaseOrder(id: String)
        fun receivePurchaseOrder(id: String, lines: List<OwnProcurementReceiptLineInput>, reference: String, note: String)
        fun registerInvoice(input: OwnSupplierInvoiceInput)
        fun openGoodsReceipt(id: String)
        fun inspectReceipt(id: String, lines: List<OwnProcurementInspectionLineInput>, binId: String?, note: String)
        fun loadMoreGoodsReceiptAuditEvents()
        fun refreshGoodsReceiptAuditTimeline()
        fun openInvoice(id: String)
        fun reviewInvoice(id: String, approve: Boolean, reason: String)
        fun recordInvoiceVariance(id: String, reason: String)
        fun openPayable(id: String)
        fun recordPayablePayment(input: OwnSupplierPayablePaymentInput)
        fun recordPayableCreditNote(input: OwnSupplierPayableCreditNoteInput)
        fun refreshSupplierDiscrepancies()
        fun loadMoreSupplierDiscrepancies()
        fun createSupplierClaim(sourceType: String, sourceLineId: String, reason: String)
        fun openSupplierClaim(id: String)
        fun transitionSupplierClaim(input: OwnSupplierClaimTransitionInput)
        fun refreshSupplierClaims()
        fun loadMoreSupplierClaims()
        fun createSupplierDebitNote(input: OwnSupplierDebitNoteCreateInput)
        fun openSupplierDebitNote(id: String)
        fun transitionSupplierDebitNote(input: OwnSupplierDebitNoteTransitionInput)
        fun reconcileSupplierDebitNote(debitNoteId: String, payableId: String, supplierCreditNoteReference: String, reason: String)
        fun refreshSupplierDebitNotes()
        fun loadMoreSupplierDebitNotes()
        fun createSupplierReturnCase(input: OwnSupplierReturnCaseCreateInput)
        fun openSupplierReturnCase(id: String)
        fun transitionSupplierReturnCase(input: OwnSupplierReturnCaseTransitionInput)
        fun refreshSupplierReturnCases()
        fun loadMoreSupplierReturnCases()
        fun createSupplierReplacementShipment(input: OwnSupplierReplacementShipmentCreateInput)
        fun openSupplierReplacementShipment(id: String)
        fun transitionSupplierReplacementShipment(input: OwnSupplierReplacementShipmentTransitionInput)
        fun recordSupplierReplacementReceipt(input: OwnSupplierReplacementReceiptInput)
        fun inspectSupplierReplacementShipment(input: OwnSupplierReplacementInspectionInput)
        fun postSupplierReplacementToStock(input: OwnSupplierReplacementStockPostInput)
        fun refreshSupplierReplacementShipments()
        fun loadMoreSupplierReplacementShipments()
        fun loadMorePayableEvents()
        fun loadMoreRequisitionTimeline()
        fun backToPurchases()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(20), dp(18), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val metrics = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val vendors = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val details = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var products: List<OwnProduct> = emptyList()
    private var stateVendors: List<OwnProcurementVendor> = emptyList()
    private val expandedGoodsReceiptAuditEventIds = mutableSetOf<String>()

    init {
        isFillViewport = true
        content.addView(label(context.getString(R.string.own_procurement_ui_brand), 11f, MUTED, true))
        content.addView(label(context.getString(R.string.own_procurement_ui_title), 25f, INK, true))
        content.addView(label(context.getString(R.string.own_procurement_ui_description), 13f, MUTED))
        content.addView(status, spaced())
        content.addView(button(context.getString(R.string.own_procurement_ui_refresh)) { actions.reload() }, spaced())
        content.addView(button(context.getString(R.string.own_procurement_ui_add_vendor)) { showVendorDialog() }, spaced())
        content.addView(button(context.getString(R.string.own_procurement_ui_create_requisition)) { showRequisitionDialog() }, spaced())
        content.addView(label(context.getString(R.string.own_procurement_ui_overview), 19f, INK, true), spaced())
        content.addView(metrics, spaced())
        content.addView(label(context.getString(R.string.own_procurement_ui_vendors), 19f, INK, true), spaced())
        content.addView(vendors, spaced())
        content.addView(details, spaced())
        content.addView(button(context.getString(R.string.own_procurement_ui_back_purchases)) { actions.backToPurchases() }, spaced())
        addView(content)
    }

    fun render(state: OwnProcurementState) {
        products = state.products
        stateVendors = state.vendors
        status.text = when {
            state.loading -> context.getString(R.string.own_procurement_ui_loading)
            state.saving -> context.getString(R.string.own_procurement_ui_saving)
            state.permissionDenied -> context.getString(R.string.own_procurement_ui_permission_denied)
            state.error != null -> procurementMessage(state.error)
            state.success != null -> procurementMessage(state.success)
            state.warehouseDestinationsLoading -> context.getString(R.string.own_procurement_ui_warehouse_loading)
            state.warehouseDestinationsError != null -> context.getString(R.string.own_procurement_ui_warehouse_error, state.warehouseDestinationsError)
            state.warehouseDestinations.isEmpty() -> context.getString(R.string.own_procurement_ui_warehouse_required)
            else -> context.getString(R.string.own_procurement_ui_scope_note)
        }
        status.setTextColor(if (state.error != null || state.permissionDenied) DANGER else MUTED)
        metrics.removeAllViews()
        vendors.removeAllViews()
        details.removeAllViews()
        val overview = state.overview
        if (overview != null) {
            metric(context.getString(R.string.own_procurement_ui_metric_active_vendors), overview.activeVendorCount.toString())
            metric(context.getString(R.string.own_procurement_ui_metric_pending_requisitions), overview.pendingRequisitionCount.toString())
            metric(context.getString(R.string.own_procurement_ui_metric_open_pos), overview.openPurchaseOrderCount.toString())
            metric(context.getString(R.string.own_procurement_ui_metric_pending_inspections), overview.pendingInspectionCount.toString())
            sectionRows(metrics, context.getString(R.string.own_procurement_ui_recent_requisitions), overview.recentRequisitions, context.getString(R.string.own_procurement_ui_details)) { actions.openRequisition(it) }
            sectionRows(metrics, context.getString(R.string.own_procurement_ui_recent_rfqs), overview.recentRfqs, context.getString(R.string.own_procurement_ui_quotation_comparison)) { actions.openRfq(it) }
            sectionRows(metrics, context.getString(R.string.own_procurement_ui_recent_pos), overview.recentPurchaseOrders, context.getString(R.string.own_procurement_ui_receive_goods)) { actions.openPurchaseOrder(it) }
            sectionRows(metrics, context.getString(R.string.own_procurement_ui_recent_grns), overview.recentReceipts, context.getString(R.string.own_procurement_ui_inspection)) { actions.openGoodsReceipt(it) }
            sectionRows(metrics, context.getString(R.string.own_procurement_ui_recent_invoices), overview.recentInvoices, context.getString(R.string.own_procurement_ui_review_invoice)) { actions.openInvoice(it) }
            if (state.payablesLoading) {
                metrics.addView(label(context.getString(R.string.own_procurement_ui_payable_loading), 12f, MUTED), spaced())
            } else if (state.payablesPermissionDenied) {
                metrics.addView(label(context.getString(R.string.own_procurement_ui_payable_permission), 12f, MUTED), spaced())
            } else {
                sectionPayables(metrics, state.supplierPayables)
            }
            sectionSupplierDiscrepancies(metrics, state)
            sectionSupplierClaims(metrics, state)
            sectionSupplierDebitNotes(metrics, state)
            sectionSupplierReturnCases(metrics, state)
            sectionSupplierReplacementShipments(metrics, state)
        } else if (!state.loading) {
            metrics.addView(label(context.getString(R.string.own_procurement_ui_overview_empty), 13f, MUTED))
        }
        if (state.vendors.isEmpty()) {
            vendors.addView(label(context.getString(R.string.own_procurement_ui_vendors_empty), 13f, MUTED))
        } else {
            state.vendors.forEach { vendor ->
                val card = card()
                card.addView(label(vendor.legalName, 15f, INK, true))
                card.addView(label(vendor.vendorCode + "  •  " + procurementStatusLabel(vendor.status), 11f, MUTED))
                if (vendor.contactName.isNotBlank()) card.addView(label(vendor.contactName, 12f, MUTED))
                if (vendor.phone.isNotBlank()) card.addView(label(vendor.phone, 12f, MUTED))
                card.addView(label(
                    context.getString(R.string.own_procurement_ui_vendor_terms, vendor.paymentTermsDays, vendor.leadTimeDays, vendor.minimumOrderValue.toPlainString()),
                    11f, MUTED
                ))
                if (vendor.status == "archived") {
                    card.addView(button(context.getString(R.string.own_procurement_ui_vendor_reactivate)) {
                        showVendorLifecycleDialog(vendor, "active")
                    }, spaced())
                } else {
                    card.addView(button(context.getString(R.string.own_procurement_ui_vendor_archive)) {
                        showVendorLifecycleDialog(vendor, "archived")
                    }, spaced())
                }
                vendors.addView(card, spaced())
            }
        }

        state.requisitionDetail?.let { requisition ->
            val panel = card()
            panel.addView(label(context.getString(R.string.own_procurement_ui_requisition_title, requisition.requisitionNumber, procurementStatusLabel(requisition.status)), 15f, INK, true))
            panel.addView(label(requisition.reason, 12f, MUTED))
            requisition.items.forEach { line ->
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_requested_line, line.productTitle, line.requestedQuantity) +
                        (line.approvedQuantity?.let { " • " + context.getString(R.string.own_procurement_ui_approved_quantity, it) } ?: ""),
                    12f, MUTED
                ))
            }
            panel.addView(label(context.getString(R.string.own_procurement_ui_requisition_timeline_title), 13f, INK, true), spaced())
            if (requisition.decisionTimeline.isEmpty()) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_requisition_timeline_empty), 11f, MUTED))
            } else {
                requisition.decisionTimeline.forEach { event ->
                    panel.addView(label(
                        context.getString(R.string.own_procurement_ui_requisition_timeline_event, requisitionTimelineLabel(event.eventType), event.occurredAt),
                        12f, INK, true
                    ))
                    if (event.referenceNumber.isNotBlank()) {
                        panel.addView(label(context.getString(R.string.own_procurement_ui_requisition_timeline_reference, event.referenceNumber), 11f, MUTED))
                    }
                    if (event.actorId.isNotBlank()) {
                        panel.addView(label(context.getString(R.string.own_procurement_ui_requisition_timeline_actor, event.actorId), 10f, MUTED))
                    }
                    if (event.note.isNotBlank()) {
                        panel.addView(label(context.getString(R.string.own_procurement_ui_requisition_timeline_note, event.note), 11f, MUTED))
                    }
                }
            }
            if (state.requisitionTimelineLoading) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_requisition_timeline_loading), 11f, MUTED), spaced())
            } else if (state.requisitionTimelineHasMore) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_requisition_timeline_load_more)) {
                    actions.loadMoreRequisitionTimeline()
                }, spaced())
            }
            if (requisition.status == "submitted") {
                panel.addView(button(context.getString(R.string.own_procurement_ui_approve_requisition)) {
                    actions.reviewRequisition(
                        requisition.id, true,
                        requisition.items.map { OwnProcurementLineInput(it.productId, it.requestedQuantity) },
                        context.getString(R.string.own_procurement_ui_approved_audit_reason)
                    )
                }, spaced())
                panel.addView(button(context.getString(R.string.own_procurement_ui_reject_requisition)) {
                    actions.reviewRequisition(requisition.id, false, emptyList(), context.getString(R.string.own_procurement_ui_rejected_audit_reason))
                }, spaced())
            }
            if (requisition.status == "approved") {
                panel.addView(button(context.getString(R.string.own_procurement_ui_create_rfq)) { showRfqDialog(requisition) }, spaced())
            }
            details.addView(panel, spaced())
        }
        state.quotations.forEach { quotation ->
            val panel = card()
            panel.addView(label(context.getString(R.string.own_procurement_ui_quotation_title, quotation.vendorName, quotation.quotationNumber), 14f, INK, true))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_quotation_summary, quotation.totalAmount.toPlainString(), quotation.deliveryDays, procurementStatusLabel(quotation.status)),
                12f, MUTED
            ))
            if (quotation.status == "submitted") {
                panel.addView(button(context.getString(R.string.own_procurement_ui_issue_po)) {
                    showAwardDialog(quotation, state.warehouseDestinations, state.warehouseDestinationsLoading)
                }, spaced())
            }
            details.addView(panel, spaced())
        }
        state.rfqDetail?.let { rfq ->
            val panel = card()
            panel.addView(label(context.getString(R.string.own_procurement_ui_rfq_title, rfq.rfqNumber, procurementStatusLabel(rfq.status)), 15f, INK, true))
            rfq.quotationAwardSummary?.let { award ->
                panel.addView(label(context.getString(R.string.own_procurement_ui_award_summary_title), 13f, INK, true), spaced())
                panel.addView(label(
                    context.getString(
                        R.string.own_procurement_ui_award_summary_po,
                        award.purchaseOrderNumber,
                        award.vendorNameSnapshot
                    ), 12f, MUTED
                ))
                panel.addView(label(
                    context.getString(
                        R.string.own_procurement_ui_award_summary_actor,
                        award.actorId.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) },
                        award.awardedAt.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) }
                    ), 12f, MUTED
                ))
                panel.addView(label(
                    context.getString(
                        R.string.own_procurement_ui_award_summary_vendor_status,
                        award.vendorStatusAtAward.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) }
                    ), 12f, MUTED
                ))
            }
            panel.addView(label(context.getString(R.string.own_procurement_ui_invited_vendors), 13f, INK, true))
            rfq.vendors.forEach { vendor ->
                panel.addView(label("${vendor.legalName} • ${procurementStatusLabel(vendor.responseStatus)}", 12f, MUTED))
            }
            panel.addView(label(context.getString(R.string.own_procurement_ui_approved_lines), 13f, INK, true))
            rfq.items.forEach { line ->
                panel.addView(label(context.getString(R.string.own_procurement_ui_quotation_approved_line, line.productTitle, line.approvedQuantity), 12f, MUTED))
            }
            if (rfq.quotationAwardContexts.isNotEmpty()) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_award_rejection_context), 13f, INK, true), spaced())
                rfq.quotationAwardContexts.forEach { contextRow ->
                    val reasonLabel = when (contextRow.rejectionReason) {
                        "vendor_ineligible_at_award" -> context.getString(R.string.own_procurement_ui_vendor_ineligible_at_award)
                        "commercially_not_selected" -> context.getString(R.string.own_procurement_ui_commercially_not_selected)
                        else -> context.getString(R.string.own_procurement_ui_award_reason_unknown)
                    }
                    panel.addView(label(
                        context.getString(
                            R.string.own_procurement_ui_award_rejection_row,
                            contextRow.vendorStatusAtAward.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) },
                            reasonLabel,
                            contextRow.quotationId
                        ),
                        12f, MUTED
                    ), spaced())
                }
            }
            if (rfq.status == "open") {
                panel.addView(button(context.getString(R.string.own_procurement_ui_vendor_quotation_record)) { showQuotationDialog(rfq) }, spaced())
            }
            details.addView(panel, spaced())
        }
        state.purchaseOrderDetail?.let { po ->
            val panel = card()
            panel.addView(label(context.getString(R.string.own_procurement_ui_po_title, po.purchaseOrderNumber, procurementStatusLabel(po.status)), 15f, INK, true))
            panel.addView(label(context.getString(R.string.own_procurement_ui_vendor_subtotal, po.vendorName, po.subtotal.toPlainString()), 12f, MUTED))
            po.deliveryAddressSnapshot?.let { destination ->
                panel.addView(label(context.getString(R.string.own_procurement_ui_po_delivery_title), 14f, INK, true), spaced())
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_po_delivery_warehouse, destination.warehouseName, destination.warehouseCode),
                    12f, INK, true
                ), spaced())
                panel.addView(label(destination.formattedAddress, 12f, MUTED), spaced())
                if (destination.receivingContactName.isNotBlank() || destination.receivingContactPhone.isNotBlank()) {
                    panel.addView(label(
                        context.getString(R.string.own_procurement_ui_po_delivery_contact,
                            destination.receivingContactName.ifBlank { "—" },
                            destination.receivingContactPhone.ifBlank { "—" }),
                        11f, MUTED
                    ), spaced())
                }
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_po_delivery_captured,
                        destination.capturedAt, destination.warehouseVersion),
                    11f, MUTED
                ), spaced())
            } ?: panel.addView(label(context.getString(R.string.own_procurement_ui_po_delivery_legacy), 12f, MUTED), spaced())
            po.expectedAt?.let { expectedAt ->
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_po_expected_at, expectedAt),
                    12f, MUTED
                ), spaced())
            }
            po.sourceRequisitionReference?.let { source ->
                panel.addView(label(
                    context.getString(
                        R.string.own_procurement_ui_po_source_requisition,
                        source.requisitionNumber,
                        procurementStatusLabel(source.status),
                        source.createdAt.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) }
                    ), 12f, MUTED
                ), spaced())
            }
            po.sourceRfqReference?.let { source ->
                panel.addView(label(
                    context.getString(
                        R.string.own_procurement_ui_po_source_rfq,
                        source.rfqNumber,
                        source.quotationId,
                        source.awardedAt.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) }
                    ), 12f, MUTED
                ), spaced())
            }
            val receivedQuantitySummary = po.receivedQuantityReconciliationSummary
            panel.addView(label(
                context.getString(
                    R.string.own_procurement_ui_po_received_quantity_summary,
                    receivedQuantitySummary.itemCount,
                    receivedQuantitySummary.discrepantItemCount,
                    receivedQuantitySummary.storedReceivedQuantityTotal,
                    receivedQuantitySummary.sourceReceiptQuantityTotal,
                    receivedQuantitySummary.absoluteDeltaTotal
                ),
                12f,
                if (receivedQuantitySummary.discrepantItemCount > 0) DANGER else INK,
                receivedQuantitySummary.discrepantItemCount > 0
            ), spaced())
            po.items.forEach { line ->
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_po_line, line.productTitle, line.orderedQuantity, line.receivedQuantity, line.outstandingQuantity),
                    12f, MUTED
                ))
                panel.addView(label(
                    context.getString(
                        R.string.own_procurement_ui_po_item_reconciliation,
                        line.acceptedQuantityTotal,
                        line.postedQuantityTotal,
                        line.rejectedQuantityTotal,
                        line.receiptLineCount
                    ),
                    11f,
                    if (line.missingPostingLineCount > 0 || line.quantityMismatchLineCount > 0) DANGER else MUTED,
                    line.missingPostingLineCount > 0 || line.quantityMismatchLineCount > 0
                ))
                panel.addView(label(
                    context.getString(
                        R.string.own_procurement_ui_po_item_received_quantity_check,
                        line.receivedQuantity,
                        line.sourceReceiptQuantityTotal,
                        line.receivedQuantityDelta
                    ),
                    11f,
                    if (line.receivedQuantityMatches) MUTED else DANGER,
                    !line.receivedQuantityMatches
                ))
                if (line.missingPostingLineCount > 0 || line.quantityMismatchLineCount > 0) {
                    panel.addView(label(
                        context.getString(
                            R.string.own_procurement_ui_po_item_reconciliation_warning,
                            line.missingPostingLineCount,
                            line.quantityMismatchLineCount
                        ),
                        10f, DANGER, true
                    ))
                }
            }
            panel.addView(label(context.getString(R.string.own_procurement_ui_po_inventory_provenance_title), 14f, INK, true), spaced())
            val provenance = po.inventoryProvenanceSummary
            panel.addView(label(
                context.getString(
                    R.string.own_procurement_ui_po_inventory_provenance_summary,
                    provenance.receiptLineCount,
                    provenance.acceptedLineCount,
                    provenance.postedLineCount,
                    provenance.missingPostingLineCount,
                    provenance.quantityMismatchLineCount,
                    provenance.zeroAcceptedLineCount,
                    provenance.acceptedQuantityTotal,
                    provenance.postedQuantityTotal
                ),
                12f,
                if (provenance.missingPostingLineCount > 0 || provenance.quantityMismatchLineCount > 0) DANGER else INK,
                true
            ), spaced())
            panel.addView(label(context.getString(R.string.own_procurement_ui_po_receipt_history_title), 14f, INK, true), spaced())
            if (po.receiptHistory.isEmpty()) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_po_receipt_history_empty), 12f, MUTED))
            } else {
                po.receiptHistory.forEach { receipt ->
                    val receiptCard = card()
                    receiptCard.addView(label(
                        context.getString(R.string.own_procurement_ui_po_receipt_history_grn, receipt.grnNumber, procurementStatusLabel(receipt.status)),
                        13f, INK, true
                    ))
                    if (receipt.supplierDeliveryReference.isNotBlank()) {
                        receiptCard.addView(label(context.getString(
                            R.string.own_procurement_ui_po_receipt_delivery_ref, receipt.supplierDeliveryReference
                        ), 11f, MUTED))
                    }
                    receiptCard.addView(label(context.getString(
                        R.string.own_procurement_ui_po_receipt_received_at, receipt.receivedAt, receipt.receivedBy
                    ), 10f, MUTED))
                    if (receipt.note.isNotBlank()) {
                        receiptCard.addView(label(context.getString(
                            R.string.own_procurement_ui_po_receipt_note, receipt.note
                        ), 11f, MUTED))
                    }
                    receipt.sourceReplacementShipment?.let { source ->
                        receiptCard.addView(label(context.getString(
                            R.string.own_procurement_ui_po_receipt_replacement_source,
                            source.shipmentNumber,
                            source.supplierShipmentReference,
                            source.expectedQuantity,
                            source.receivedQuantity,
                            source.acceptedQuantity,
                            source.rejectedQuantity,
                            source.postedAt.ifBlank { context.getString(R.string.own_procurement_ui_not_available) }
                        ), 11f, INK, true), spaced())
                        receiptCard.addView(button(context.getString(
                            R.string.own_procurement_ui_po_receipt_open_replacement_source
                        )) {
                            actions.openSupplierReplacementShipment(source.id)
                        }, spaced())
                    }
                    receipt.items.forEach { receiptLine ->
                        receiptCard.addView(label(context.getString(
                            R.string.own_procurement_ui_po_receipt_line,
                            receiptLine.productTitle,
                            receiptLine.receivedQuantity,
                            receiptLine.acceptedQuantity,
                            receiptLine.rejectedQuantity,
                            procurementStatusLabel(receiptLine.inspectionStatus)
                        ), 11f, MUTED))
                        receiptLine.inventoryPosting?.let { posting ->
                            receiptCard.addView(label(
                                context.getString(
                                    R.string.own_procurement_ui_grn_inventory_posted,
                                    posting.ledgerEntryId,
                                    posting.quantity,
                                    posting.unitCost.toPlainString(),
                                    posting.totalCost?.toPlainString() ?: context.getString(R.string.own_procurement_ui_not_available)
                                ), 11f, INK, true
                            ))
                            if (posting.quantity != receiptLine.acceptedQuantity) {
                                receiptCard.addView(label(
                                    context.getString(R.string.own_procurement_ui_grn_inventory_quantity_mismatch),
                                    10f, DANGER, true
                                ))
                            }
                            if (posting.vendorName.isNotBlank()) {
                                receiptCard.addView(label(context.getString(
                                    R.string.own_procurement_ui_grn_inventory_vendor, posting.vendorName
                                ), 10f, MUTED))
                            }
                            if (posting.invoiceReference.isNotBlank()) {
                                receiptCard.addView(label(context.getString(
                                    R.string.own_procurement_ui_grn_inventory_invoice, posting.invoiceReference
                                ), 10f, MUTED))
                            }
                        } ?: if (receiptLine.acceptedQuantity > 0) {
                            receiptCard.addView(label(
                                context.getString(R.string.own_procurement_ui_po_receipt_missing_inventory_posting),
                                10f, DANGER, true
                            ))
                        } else {
                            receiptCard.addView(label(
                                context.getString(R.string.own_procurement_ui_po_receipt_no_posting_expected),
                                10f, MUTED
                            ))
                        }
                        receiptLine.inspectionSampleSize?.let { sampleSize ->
                            receiptCard.addView(label(context.getString(
                                R.string.own_procurement_ui_inspection_sample_summary,
                                sampleSize, receiptLine.receivedQuantity,
                                receiptLine.inspectionSampleBasis?.let { basis ->
                                    if (basis == "full_count") context.getString(R.string.own_procurement_ui_inspection_full_count)
                                    else context.getString(R.string.own_procurement_ui_inspection_sampled_count)
                                } ?: context.getString(R.string.own_procurement_ui_inspection_basis_unknown)
                            ), 10f, MUTED))
                        }
                        if (receiptLine.inspectionChecklist.isNotEmpty()) {
                            val checklistSummary = receiptLine.inspectionChecklist.joinToString(" • ") { check ->
                                val result = when (check.result) {
                                    "pass" -> context.getString(R.string.own_procurement_ui_inspection_pass)
                                    "fail" -> context.getString(R.string.own_procurement_ui_inspection_fail)
                                    else -> context.getString(R.string.own_procurement_ui_inspection_not_applicable)
                                }
                                val noteText = check.note.trim().takeIf(String::isNotBlank)?.let {
                                    context.getString(R.string.own_procurement_ui_inspection_check_note_summary, it)
                                }
                                if (noteText == null) "${check.label}: $result" else "${check.label}: $result • $noteText"
                            }
                            receiptCard.addView(label(context.getString(
                                R.string.own_procurement_ui_inspection_checklist_summary, checklistSummary
                            ), 10f, MUTED))
                        }
                        if (receiptLine.inspectionNote.isNotBlank()) {
                            receiptCard.addView(label(context.getString(
                                R.string.own_procurement_ui_po_receipt_inspection_note, receiptLine.inspectionNote
                            ), 10f, MUTED))
                        }
                        if (receiptLine.inspectedAt.isNotBlank()) {
                            receiptCard.addView(label(context.getString(
                                R.string.own_procurement_ui_po_receipt_inspected_at,
                                receiptLine.inspectedAt, receiptLine.inspectedBy.ifBlank {
                                    context.getString(R.string.own_procurement_ui_status_unknown)
                                }
                            ), 10f, MUTED))
                        }
                    }
                    receipt.auditEvents.forEach { event ->
                        val auditLabel = when (event.action) {
                            "received_pending_inspection" -> context.getString(R.string.own_procurement_ui_po_receipt_audit_received)
                            "inspection_completed" -> context.getString(R.string.own_procurement_ui_po_receipt_audit_inspected)
                            else -> event.action
                        }
                        receiptCard.addView(label(context.getString(
                            R.string.own_procurement_ui_po_receipt_audit_event,
                            auditLabel, event.occurredAt,
                            event.actorId.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) }
                        ), 10f, MUTED))
                        if (event.note.isNotBlank()) {
                            receiptCard.addView(label(context.getString(
                                R.string.own_procurement_ui_po_receipt_audit_note, event.note
                            ), 10f, MUTED))
                        }
                    }
                    panel.addView(receiptCard, spaced())
                }
            }
            if (state.purchaseOrderReceiptHistoryLoading) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_po_receipt_history_loading_more), 11f, MUTED), spaced())
            } else if (state.purchaseOrderReceiptHistoryHasMore) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_po_receipt_history_load_more)) {
                    controller.loadMorePurchaseOrderReceiptHistory()
                }, spaced())
            }
            if (po.items.any { it.outstandingQuantity > 0 }) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_goods_receive)) { showReceiveDialog(po) }, spaced())
            }
            panel.addView(button(context.getString(R.string.own_procurement_ui_register_invoice)) { showInvoiceRegisterDialog(po) }, spaced())
            details.addView(panel, spaced())
        }
        if (state.goodsReceiptDetailLoading) {
            details.addView(label(context.getString(R.string.own_procurement_ui_grn_detail_loading), 12f, MUTED), spaced())
        }
        state.goodsReceiptDetail?.let { grn ->
            val panel = card()
            panel.addView(label(context.getString(R.string.own_procurement_ui_grn_title, grn.grnNumber, procurementStatusLabel(grn.status)), 15f, INK, true))
            if (grn.sourceReplacementShipmentId.isNotBlank()) {
                val sourceShipment = state.supplierReplacementShipmentDetail?.shipment
                    ?.takeIf { it.id == grn.sourceReplacementShipmentId }
                panel.addView(label(context.getString(
                    R.string.own_procurement_ui_grn_replacement_source,
                    sourceShipment?.shipmentNumber ?: grn.sourceReplacementShipmentId,
                    sourceShipment?.supplierShipmentReference.orEmpty()
                ), 12f, INK, true), spaced())
                panel.addView(button(context.getString(R.string.own_procurement_ui_grn_open_replacement_source)) {
                    actions.openSupplierReplacementShipment(grn.sourceReplacementShipmentId)
                }, spaced())
            }
            panel.addView(button(context.getString(R.string.own_procurement_ui_grn_export_evidence)) {
                if (grn.auditEventsHasMore) {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_procurement_ui_grn_export_partial_title)
                        .setMessage(context.getString(R.string.own_procurement_ui_grn_export_partial_message, grn.auditEvents.size))
                        .setNegativeButton(R.string.own_procurement_ui_cancel, null)
                        .setPositiveButton(R.string.own_procurement_ui_grn_export_partial_confirm) { _, _ -> shareGrnInspectionEvidence(grn) }
                        .show()
                } else {
                    shareGrnInspectionEvidence(grn)
                }
            }, spaced())
            val inspectedLines = grn.items.filter { it.inspectionStatus != "pending" }
            if (inspectedLines.isNotEmpty()) {
                val acceptedTotal = inspectedLines.sumOf { it.acceptedQuantity }
                val rejectedTotal = inspectedLines.sumOf { it.rejectedQuantity }
                val sampleLines = inspectedLines.filter { it.inspectionSampleSize != null }
                val sampleTotal = sampleLines.sumOf { it.inspectionSampleSize ?: 0 }
                val receivedSampleTotal = sampleLines.sumOf { it.receivedQuantity }
                val basis = when {
                    sampleLines.isEmpty() -> context.getString(R.string.own_procurement_ui_inspection_basis_unknown)
                    sampleLines.any { it.inspectionSampleBasis == "sampled_count" } -> context.getString(R.string.own_procurement_ui_inspection_sampled_count)
                    sampleLines.all { it.inspectionSampleBasis == "full_count" } -> context.getString(R.string.own_procurement_ui_inspection_full_count)
                    else -> context.getString(R.string.own_procurement_ui_inspection_basis_unknown)
                }
                panel.addView(label(context.getString(
                    R.string.own_procurement_ui_grn_inspection_header_disposition, acceptedTotal, rejectedTotal
                ), 11f, INK, true), spaced())
                panel.addView(label(context.getString(
                    R.string.own_procurement_ui_grn_inspection_header_sample, sampleTotal, receivedSampleTotal, basis
                ), 10f, MUTED))
                grn.auditEvents.lastOrNull { it.action == "inspection_completed" }?.let { completedEvent ->
                    panel.addView(label(context.getString(
                        R.string.own_procurement_ui_grn_inspection_header_completed_at,
                        completedEvent.occurredAt,
                        completedEvent.actorId.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) }
                    ), 10f, MUTED))
                }
            }
            panel.addView(label(context.getString(R.string.own_procurement_ui_grn_inventory_provenance_title), 14f, INK, true), spaced())
            val provenance = grn.inventoryProvenanceSummary
            panel.addView(label(
                context.getString(
                    R.string.own_procurement_ui_grn_inventory_summary,
                    provenance.lineCount,
                    provenance.acceptedLineCount,
                    provenance.postedLineCount,
                    provenance.missingPostingLineCount,
                    provenance.quantityMismatchLineCount,
                    provenance.zeroAcceptedLineCount,
                    provenance.acceptedQuantityTotal,
                    provenance.postedQuantityTotal,
                    provenance.missingBinAllocationLineCount,
                    provenance.binAllocationQuantityMismatchLineCount,
                    provenance.binAllocationQuantityTotal
                ), 12f, if (provenance.missingPostingLineCount > 0 || provenance.quantityMismatchLineCount > 0 ||
                    provenance.missingBinAllocationLineCount > 0 || provenance.binAllocationQuantityMismatchLineCount > 0) DANGER else INK, true
            ), spaced())
            grn.items.forEach { line ->
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_grn_line, line.productTitle, line.receivedQuantity, line.acceptedQuantity, line.rejectedQuantity, procurementStatusLabel(line.inspectionStatus)),
                    12f, MUTED
                ), spaced())
                line.inspectionSampleSize?.let { sampleSize ->
                    val basis = when (line.inspectionSampleBasis) {
                        "full_count" -> context.getString(R.string.own_procurement_ui_inspection_full_count)
                        "sampled_count" -> context.getString(R.string.own_procurement_ui_inspection_sampled_count)
                        else -> context.getString(R.string.own_procurement_ui_inspection_basis_unknown)
                    }
                    panel.addView(label(context.getString(R.string.own_procurement_ui_inspection_sample_summary,
                        sampleSize, line.receivedQuantity, basis), 10f, MUTED))
                }
                if (line.inspectionChecklist.isNotEmpty()) {
                    val summary = line.inspectionChecklist.joinToString(" • ") { check ->
                        val result = when (check.result) {
                            "pass" -> context.getString(R.string.own_procurement_ui_inspection_pass)
                            "fail" -> context.getString(R.string.own_procurement_ui_inspection_fail)
                            else -> context.getString(R.string.own_procurement_ui_inspection_not_applicable)
                        }
                        val note = check.note.takeIf(String::isNotBlank)?.let {
                            context.getString(R.string.own_procurement_ui_inspection_check_note_summary, it)
                        }
                        if (note == null) "${check.label}: $result" else "${check.label}: $result • $note"
                    }
                    panel.addView(label(context.getString(R.string.own_procurement_ui_inspection_checklist_summary, summary), 10f, MUTED))
                }
                if (line.destinationBinId.isNotBlank()) {
                    panel.addView(label(
                        context.getString(
                            R.string.own_procurement_ui_grn_destination_bin,
                            line.destinationBinName.ifBlank { line.destinationBinId },
                            line.destinationBinCode.ifBlank { "—" },
                            line.destinationWarehouseName.ifBlank { "—" },
                            line.destinationWarehouseCode.ifBlank { "—" }
                        ), 11f, INK, true
                    ), spaced())
                } else if (line.acceptedQuantity > 0) {
                    panel.addView(label(
                        context.getString(R.string.own_procurement_ui_grn_bin_missing),
                        11f, DANGER, true
                    ), spaced())
                }
                line.inventoryPosting?.let { posting ->
                    panel.addView(label(
                        context.getString(
                            R.string.own_procurement_ui_grn_inventory_posted,
                            posting.ledgerEntryId,
                            posting.quantity,
                            posting.unitCost.toPlainString(),
                            posting.totalCost?.toPlainString() ?: context.getString(R.string.own_procurement_ui_not_available)
                        ), 12f, INK, true
                    ))
                    if (posting.quantity != line.acceptedQuantity) {
                        panel.addView(label(context.getString(R.string.own_procurement_ui_grn_inventory_quantity_mismatch), 11f, DANGER, true))
                    }
                    if (posting.vendorName.isNotBlank()) {
                        panel.addView(label(context.getString(R.string.own_procurement_ui_grn_inventory_vendor, posting.vendorName), 11f, MUTED))
                    }
                    if (posting.invoiceReference.isNotBlank()) {
                        panel.addView(label(context.getString(R.string.own_procurement_ui_grn_inventory_invoice, posting.invoiceReference), 11f, MUTED))
                    }
                    panel.addView(label(context.getString(R.string.own_procurement_ui_grn_inventory_created, posting.createdAt, posting.createdBy), 11f, MUTED))
                } ?: run {
                    val message = if (line.acceptedQuantity > 0) {
                        R.string.own_procurement_ui_grn_inventory_missing
                    } else {
                        R.string.own_procurement_ui_grn_inventory_no_accepted_quantity
                    }
                    panel.addView(label(context.getString(message), 11f, if (line.acceptedQuantity > 0) DANGER else MUTED, line.acceptedQuantity > 0))
                }
                if (line.inspectionNote.isNotBlank()) {
                    panel.addView(label(context.getString(R.string.own_procurement_ui_grn_inspection_note, line.inspectionNote), 11f, MUTED))
                }
            }
            panel.addView(label(context.getString(R.string.own_procurement_ui_grn_inspection_timeline_title), 14f, INK, true), spaced())
            if (grn.auditEvents.isNotEmpty()) {
                val latestEvent = grn.auditEvents.last()
                panel.addView(label(context.getString(
                    R.string.own_procurement_ui_grn_inspection_timeline_latest,
                    latestEvent.occurredAt,
                    latestEvent.actorId.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) }
                ), 10f, MUTED), spaced())
                val boundary = if (grn.auditEventsHasMore) {
                    context.getString(R.string.own_procurement_ui_grn_inspection_timeline_boundary_more, grn.auditEvents.size)
                } else {
                    context.getString(R.string.own_procurement_ui_grn_inspection_timeline_boundary_complete, grn.auditEvents.size)
                }
                panel.addView(label(boundary, 10f, MUTED), spaced())
            }
            if (grn.auditEvents.isEmpty()) {
                val emptyMessage = if (grn.status == "inspection_pending") {
                    R.string.own_procurement_ui_grn_inspection_timeline_pending
                } else {
                    R.string.own_procurement_ui_grn_inspection_timeline_unavailable
                }
                panel.addView(label(context.getString(emptyMessage), 11f, MUTED))
            } else {
                grn.auditEvents.forEach { event ->
                    val actionLabel = when (event.action) {
                        "received_pending_inspection" -> context.getString(R.string.own_procurement_ui_grn_audit_action_received_pending)
                        "inspection_completed" -> context.getString(R.string.own_procurement_ui_grn_audit_action_inspection_completed)
                        else -> event.action.takeIf(String::isNotBlank)?.replace(Regex("_"), " ")
                            ?.replaceFirstChar { it.uppercase() }
                            ?: context.getString(R.string.own_procurement_ui_grn_audit_action_unknown)
                    }
                    val eventCard = card()
                    eventCard.addView(label(context.getString(
                        R.string.own_procurement_ui_po_receipt_audit_event,
                        actionLabel, event.occurredAt,
                        event.actorId.ifBlank { context.getString(R.string.own_procurement_ui_status_unknown) }
                    ), 10f, MUTED))
                    val expanded = event.id in expandedGoodsReceiptAuditEventIds
                    eventCard.addView(button(context.getString(
                        if (expanded) R.string.own_procurement_ui_grn_inspection_event_collapse
                        else R.string.own_procurement_ui_grn_inspection_event_expand
                    )) {
                        if (expanded) expandedGoodsReceiptAuditEventIds.remove(event.id)
                        else expandedGoodsReceiptAuditEventIds.add(event.id)
                        render(state)
                    }, spaced())
                    if (expanded) {
                        if (event.note.isNotBlank()) eventCard.addView(label(
                            context.getString(R.string.own_procurement_ui_po_receipt_audit_note, event.note), 10f, MUTED
                        ), spaced())
                        event.inspectionLines.forEach { snapshot ->
                            eventCard.addView(label(context.getString(R.string.own_procurement_ui_grn_line,
                                snapshot.productTitle, snapshot.receivedQuantity, snapshot.acceptedQuantity,
                                snapshot.rejectedQuantity, procurementStatusLabel(snapshot.inspectionStatus)), 11f, INK), spaced())
                            snapshot.sampleSize?.let { sampleSize ->
                                val basis = when (snapshot.sampleBasis) {
                                    "full_count" -> context.getString(R.string.own_procurement_ui_inspection_full_count)
                                    "sampled_count" -> context.getString(R.string.own_procurement_ui_inspection_sampled_count)
                                    else -> context.getString(R.string.own_procurement_ui_inspection_basis_unknown)
                                }
                                eventCard.addView(label(context.getString(R.string.own_procurement_ui_inspection_sample_summary,
                                    sampleSize, snapshot.receivedQuantity, basis), 10f, MUTED))
                            }
                            if (snapshot.checklist.isNotEmpty()) {
                                val checks = snapshot.checklist.joinToString(" • ") { check ->
                                    val result = when (check.result) {
                                        "pass" -> context.getString(R.string.own_procurement_ui_inspection_pass)
                                        "fail" -> context.getString(R.string.own_procurement_ui_inspection_fail)
                                        else -> context.getString(R.string.own_procurement_ui_inspection_not_applicable)
                                    }
                                    if (check.note.isBlank()) "${check.label}: $result"
                                    else "${check.label}: $result • ${context.getString(R.string.own_procurement_ui_inspection_check_note_summary, check.note)}"
                                }
                                eventCard.addView(label(context.getString(
                                    R.string.own_procurement_ui_inspection_checklist_summary, checks
                                ), 10f, MUTED))
                            }
                        }
                    }
                    panel.addView(eventCard, spaced())
                }
            }
            if (state.goodsReceiptAuditLoading) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_grn_inspection_timeline_loading), 11f, MUTED), spaced())
            } else if (state.goodsReceiptAuditError != null) {
                panel.addView(label(context.getString(
                    R.string.own_procurement_ui_grn_inspection_timeline_error, state.goodsReceiptAuditError.orEmpty()
                ), 11f, DANGER), spaced())
                panel.addView(button(context.getString(R.string.own_procurement_ui_grn_inspection_timeline_retry)) {
                    actions.loadMoreGoodsReceiptAuditEvents()
                }, spaced())
                panel.addView(button(context.getString(R.string.own_procurement_ui_grn_inspection_timeline_refresh_latest)) {
                    actions.refreshGoodsReceiptAuditTimeline()
                }, spaced())
            } else if (grn.auditEventsHasMore) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_grn_inspection_timeline_load_more)) {
                    actions.loadMoreGoodsReceiptAuditEvents()
                }, spaced())
            }
            if (grn.status == "inspection_pending") {
                panel.addView(button(context.getString(R.string.own_procurement_ui_complete_inspection)) {
                    showInspectionDialog(grn, state.goodsReceiptPurchaseOrderDetail, state.activeBins)
                }, spaced())
            }
            details.addView(panel, spaced())
        }
        state.supplierInvoiceDetail?.let { invoice ->
            val panel = card()
            panel.addView(label(context.getString(R.string.own_procurement_ui_invoice_title, invoice.invoiceNumber, procurementStatusLabel(invoice.status)), 15f, INK, true))
            panel.addView(label(context.getString(R.string.own_procurement_ui_invoice_total, invoice.vendorName, invoice.totalAmount.toPlainString()), 12f, MUTED))
            invoice.items.forEach { line ->
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_invoice_line, line.productTitle, line.quantity, line.unitCost.toPlainString()),
                    12f, MUTED
                ))
            }
            panel.addView(label(context.getString(R.string.own_procurement_ui_invoice_three_way_title), 14f, INK, true), spaced())
            if (invoice.matchEvidence.isEmpty()) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_invoice_three_way_unavailable), 12f, MUTED))
            } else {
                invoice.matchEvidence.forEach { evidence ->
                    val stateLabel = when (evidence.state) {
                        "matched" -> context.getString(R.string.own_procurement_ui_invoice_three_way_matched)
                        "invoice_exceeds_accepted" -> context.getString(R.string.own_procurement_ui_invoice_three_way_exceeds_receipt)
                        "po_quantity_variance" -> context.getString(R.string.own_procurement_ui_invoice_three_way_po_quantity)
                        "unit_cost_variance" -> context.getString(R.string.own_procurement_ui_invoice_three_way_unit_cost)
                        else -> context.getString(R.string.own_procurement_ui_invoice_three_way_missing_po)
                    }
                    panel.addView(label(
                        context.getString(
                            R.string.own_procurement_ui_invoice_three_way_line,
                            evidence.productTitle,
                            evidence.invoiceQuantity,
                            evidence.orderedQuantity?.toString() ?: "-",
                            evidence.acceptedQuantity,
                            evidence.invoiceUnitCost.toPlainString(),
                            evidence.purchaseOrderUnitCost?.toPlainString() ?: "-"
                        ), 12f, MUTED
                    ), spaced())
                    panel.addView(label(stateLabel, 12f, if (evidence.state == "matched") INK else DANGER, true))
                    evidence.receipts.forEach { receipt ->
                        panel.addView(label(
                            context.getString(
                                R.string.own_procurement_ui_invoice_three_way_receipt,
                                receipt.goodsReceiptNumber,
                                receipt.receivedQuantity,
                                receipt.acceptedQuantity,
                                receipt.inspectionStatus
                            ), 11f, MUTED
                        ))
                    }
                }
            }
            if (state.invoiceApprovalNeedsReconciliation) {
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_invoice_stale_evidence_warning),
                    12f, DANGER, true
                ), spaced())
                panel.addView(button(context.getString(R.string.own_procurement_ui_invoice_refresh_reconciliation)) {
                    actions.openInvoice(invoice.id)
                }, spaced())
            }
            if (invoice.status in setOf("matched", "variance", "disputed")) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_invoice_review)) { showInvoiceReviewDialog(invoice) }, spaced())
            }
            details.addView(panel, spaced())
        }
        if (state.payableDetailLoading) {
            details.addView(label(context.getString(R.string.own_procurement_ui_payable_detail_loading), 12f, MUTED), spaced())
        } else if (state.payableDetailPermissionDenied) {
            details.addView(label(context.getString(R.string.own_procurement_ui_payable_detail_permission), 12f, DANGER), spaced())
        }
        state.supplierPayableDetail?.let { detail ->
            val payable = detail.payable
            val panel = card()
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_payable_detail_title, payable.invoiceNumber),
                15f, INK, true
            ))
            panel.addView(label(context.getString(
                R.string.own_procurement_ui_payable_detail_summary,
                payable.vendorName,
                payable.status,
                payable.amount.toPlainString(),
                payable.paidAmount.toPlainString(),
                payable.outstandingAmount.toPlainString()
            ), 12f, MUTED))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_payable_credit_note_amount, payable.creditNoteAmount.toPlainString()),
                12f, MUTED
            ))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_payable_detail_due, payable.dueDate ?: context.getString(R.string.own_procurement_ui_not_available)),
                12f, MUTED
            ))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_payable_created_by, detail.createdBy),
                11f, MUTED
            ))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_payable_updated_at, detail.updatedAt),
                11f, MUTED
            ))
            panel.addView(label(context.getString(R.string.own_procurement_ui_payable_reconciliation_title), 14f, INK, true), spaced())
            panel.addView(label(
                context.getString(
                    R.string.own_procurement_ui_payable_reconciliation_summary,
                    detail.paymentEventTotal.toPlainString(),
                    detail.paymentEventCount
                ), 11f, MUTED
            ))
            panel.addView(label(
                if (detail.paymentEventsReconciled) {
                    context.getString(R.string.own_procurement_ui_payable_reconciled)
                } else {
                    context.getString(
                        R.string.own_procurement_ui_payable_reconciliation_mismatch,
                        detail.paymentEventDelta.toPlainString()
                    )
                },
                12f, if (detail.paymentEventsReconciled) INK else DANGER, true
            ), spaced())
            panel.addView(label(context.getString(
                R.string.own_procurement_ui_payable_credit_note_reconciliation_summary,
                detail.creditNoteEventTotal.toPlainString(), detail.creditNoteEventCount
            ), 11f, MUTED), spaced())
            panel.addView(label(
                if (detail.creditNoteEventsReconciled) {
                    context.getString(R.string.own_procurement_ui_payable_credit_note_reconciled)
                } else {
                    context.getString(
                        R.string.own_procurement_ui_payable_credit_note_mismatch,
                        detail.creditNoteEventDelta.toPlainString()
                    )
                },
                12f, if (detail.creditNoteEventsReconciled) INK else DANGER, true
            ), spaced())
            if (payable.outstandingAmount > BigDecimal.ZERO &&
                detail.paymentEventsReconciled && detail.creditNoteEventsReconciled) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_payable_record_credit_note)) {
                    showPayableCreditNoteDialog(detail)
                }, spaced())
                panel.addView(button(context.getString(R.string.own_procurement_ui_payable_record_payment)) {
                    showPayablePaymentDialog(detail)
                }, spaced())
            } else if (payable.outstandingAmount <= BigDecimal.ZERO) {
                panel.addView(label(
                    if (payable.status == "credited") context.getString(R.string.own_procurement_ui_payable_fully_credited)
                    else context.getString(R.string.own_procurement_ui_payable_fully_paid),
                    12f, MUTED
                ), spaced())
            }
            detail.invoiceSnapshotReconciliation?.let { snapshot ->
                panel.addView(label(context.getString(R.string.own_procurement_ui_invoice_snapshot_reconciliation_title), 14f, INK, true), spaced())
                panel.addView(label(
                    if (snapshot.state == "reconciled") {
                        context.getString(R.string.own_procurement_ui_invoice_snapshot_reconciled)
                    } else {
                        context.getString(R.string.own_procurement_ui_invoice_snapshot_mismatch)
                    },
                    12f, if (snapshot.state == "reconciled") INK else DANGER, true
                ), spaced())
                panel.addView(label(
                    context.getString(
                        R.string.own_procurement_ui_invoice_snapshot_current_values,
                        snapshot.invoiceNumber,
                        snapshot.vendorName,
                        snapshot.amount.toPlainString(),
                        snapshot.dueDate ?: context.getString(R.string.own_procurement_ui_not_available),
                        snapshot.invoiceStatus
                    ), 11f, MUTED
                ))
                if (snapshot.invoiceDate != null) {
                    panel.addView(label(
                        context.getString(R.string.own_procurement_ui_invoice_snapshot_invoice_date, snapshot.invoiceDate),
                        11f, MUTED
                    ))
                }
            } ?: panel.addView(label(
                context.getString(R.string.own_procurement_ui_invoice_snapshot_unavailable),
                12f, DANGER, true
            ), spaced())
            panel.addView(label(context.getString(R.string.own_procurement_ui_payable_event_history), 14f, INK, true), spaced())
            if (state.payableEventsLoading && state.payableEvents.isEmpty()) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_payable_events_loading), 12f, MUTED))
            } else if (state.payableEvents.isEmpty()) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_payable_no_events), 12f, MUTED))
            } else {
                state.payableEvents.forEach { event ->
                    panel.addView(label(
                        context.getString(
                            R.string.own_procurement_ui_payable_event,
                            payableEventLabel(event.eventType),
                            event.amount.toPlainString(),
                            event.createdAt
                        ), 12f, INK, true
                    ), spaced())
                    if (event.paymentChannel.isNotBlank()) panel.addView(label(
                        context.getString(R.string.own_procurement_ui_payable_event_channel, event.paymentChannel), 11f, MUTED
                    ))
                    if (event.reference.isNotBlank()) panel.addView(label(
                        context.getString(R.string.own_procurement_ui_payable_event_reference, event.reference), 11f, MUTED
                    ))
                    if (event.externalReference.isNotBlank()) panel.addView(label(
                        context.getString(R.string.own_procurement_ui_payable_event_external_reference, event.externalReference), 11f, MUTED
                    ))
                    if (event.reason.isNotBlank()) panel.addView(label(
                        context.getString(R.string.own_procurement_ui_payable_event_reason, event.reason), 11f, MUTED
                    ))
                    if (event.actorId.isNotBlank()) panel.addView(label(
                        context.getString(R.string.own_procurement_ui_payable_event_actor, event.actorId), 10f, MUTED
                    ))
                    if (event.requestId.isNotBlank()) panel.addView(label(
                        context.getString(R.string.own_procurement_ui_payable_event_request_id, event.requestId), 10f, MUTED
                    ))
                }
            }
            if (state.payableEventsHasMore) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_payable_events_load_more)) {
                    actions.loadMorePayableEvents()
                }, spaced())
            }
            if (state.payableEventsLoading && state.payableEvents.isNotEmpty()) {
                panel.addView(label(context.getString(R.string.own_procurement_ui_payable_events_loading), 11f, MUTED), spaced())
            }
            details.addView(panel, spaced())
        }

    }

    private fun showVendorLifecycleDialog(vendor: OwnProcurementVendor, targetStatus: String) {
        val reason = input(context.getString(R.string.own_procurement_ui_vendor_lifecycle_reason))
        val title = if (targetStatus == "archived") {
            context.getString(R.string.own_procurement_ui_vendor_archive_title)
        } else context.getString(R.string.own_procurement_ui_vendor_reactivate_title)
        AlertDialog.Builder(context).setTitle(title).setMessage(
            context.getString(R.string.own_procurement_ui_vendor_lifecycle_warning, vendor.legalName)
        ).setView(form(listOf(reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_save)) { _, _ ->
                actions.transitionVendor(vendor.id, targetStatus, reason.text.toString().trim())
            }.show()
    }


    private fun showAwardDialog(
        quotation: OwnVendorQuotationSummary,
        destinations: List<OwnWarehouseDestinationOption>,
        loading: Boolean
    ) {
        if (loading || destinations.isEmpty()) {
            status.text = context.getString(R.string.own_procurement_ui_warehouse_required)
            return
        }
        var selectedWarehouseId: String? = null
        val picker = TextView(context).apply {
            text = context.getString(R.string.own_procurement_ui_warehouse_select)
            textSize = 14f
            setTextColor(INK)
            setPadding(dp(10), dp(14), dp(10), dp(14))
            setBackground(cardBackground())
            setOnClickListener {
                AlertDialog.Builder(context)
                    .setTitle(context.getString(R.string.own_procurement_ui_warehouse_select))
                    .setSingleChoiceItems(destinations.map {
                        it.name + " • " + it.warehouseCode + "\\n" + it.formattedAddress
                    }.toTypedArray(), -1) { dialog, which ->
                        val selected = destinations[which]
                        selectedWarehouseId = selected.id
                        text = selected.name + " • " + selected.warehouseCode + "\\n" + selected.formattedAddress
                        dialog.dismiss()
                    }
                    .setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
                    .show()
            }
        }
        val notes = input(context.getString(R.string.own_procurement_ui_award_notes_hint))
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(label(context.getString(R.string.own_procurement_ui_warehouse_no_default_notice), 12f, MUTED))
            addView(picker, spaced())
            addView(notes, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_award_destination_title, quotation.quotationNumber))
            .setView(form)
            .setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_issue_po), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val warehouseId = selectedWarehouseId
                if (warehouseId == null) {
                    status.text = context.getString(R.string.own_procurement_ui_warehouse_select_required)
                    return@setOnClickListener
                }
                actions.awardQuotation(
                    quotation.id,
                    warehouseId,
                    notes.text.toString().trim().ifBlank {
                        context.getString(R.string.own_procurement_ui_awarded_audit_reason)
                    }
                )
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun showRfqDialog(requisition: OwnPurchaseRequisitionDetail) {
        // Archived and on-hold vendors remain visible in the vendor register for
        // history/reactivation, but must never be offered for a new sourcing event.
        val eligibleVendors = stateVendors.filter { it.status == "active" }
        if (eligibleVendors.isEmpty()) {
            status.text = context.getString(R.string.own_procurement_ui_rfq_vendor_required)
            return
        }
        val selected = BooleanArray(eligibleVendors.size)
        val names = eligibleVendors.map {
            context.getString(R.string.own_procurement_ui_vendor_picker_name, it.legalName, it.vendorCode)
        }.toTypedArray()
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_procurement_ui_vendor_select_rfq))
            .setMultiChoiceItems(names, selected) { _, which, checked -> selected[which] = checked }
            .setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_create_rfq_confirm)) { _, _ ->
                val ids = eligibleVendors.filterIndexed { index, _ -> selected[index] }.map { it.id }
                actions.createRfq(OwnProcurementRfqDraft(requisition.id, ids))
            }.show()
    }

    private fun showReceiveDialog(po: OwnPurchaseOrderDetail) {
        val fields = po.items.filter { it.outstandingQuantity > 0 }.map { line ->
            line to input(context.getString(R.string.own_procurement_ui_received_qty_hint, line.productTitle), InputType.TYPE_CLASS_NUMBER)
                .apply { setText(line.outstandingQuantity.toString()) }
        }
        val reference = input(context.getString(R.string.own_procurement_ui_supplier_delivery_reference))
        val note = input(context.getString(R.string.own_procurement_ui_receiving_note))
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            fields.forEach { (line, field) ->
                addView(label(context.getString(R.string.own_procurement_ui_outstanding_qty, line.productTitle, line.outstandingQuantity), 12f, MUTED))
                addView(field, spaced())
            }
            addView(reference, spaced())
            addView(note, spaced())
        }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_procurement_ui_grn_dialog_title))
            .setView(form).setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_receipt_save)) { _, _ ->
                val lines = fields.mapNotNull { (line, field) ->
                    val qty = field.text.toString().toIntOrNull() ?: 0
                    if (qty > 0) OwnProcurementReceiptLineInput(line.id, qty) else null
                }
                actions.receivePurchaseOrder(po.id, lines, reference.text.toString(), note.text.toString())
            }.show()
    }

    private fun showQuotationDialog(rfq: OwnPurchaseRfqDetail) {
        if (rfq.vendors.isEmpty() || rfq.items.isEmpty()) return
        var selectedVendor = 0
        val vendorPicker = TextView(context).apply {
            text = rfq.vendors.first().legalName
            textSize = 14f
            setTextColor(INK)
            setPadding(0, dp(10), 0, dp(10))
            setOnClickListener {
                AlertDialog.Builder(context).setTitle(context.getString(R.string.own_procurement_ui_vendor_select_title))
                    .setSingleChoiceItems(rfq.vendors.map { it.legalName }.toTypedArray(), selectedVendor) { dialog, which ->
                        selectedVendor = which
                        text = rfq.vendors[which].legalName
                        dialog.dismiss()
                    } .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null).show()
            }
        }
        val quotationNo = input(context.getString(R.string.own_procurement_ui_quotation_number_hint))
        val deliveryDays = input(context.getString(R.string.own_procurement_ui_delivery_days_hint), InputType.TYPE_CLASS_NUMBER).apply { setText("0") }
        val paymentTerms = input(context.getString(R.string.own_procurement_ui_payment_terms_hint))
        val freight = input(context.getString(R.string.own_procurement_ui_freight_cost_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val other = input(context.getString(R.string.own_procurement_ui_other_charges_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val lineFields = rfq.items.map { line ->
            val quantity = input(context.getString(R.string.own_procurement_ui_offered_qty_hint, line.productTitle, line.approvedQuantity), InputType.TYPE_CLASS_NUMBER)
                .apply { setText(line.approvedQuantity.toString()) }
            val cost = input(context.getString(R.string.own_procurement_ui_unit_cost_hint, line.productTitle), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
            Triple(line, quantity, cost)
        }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(vendorPicker)
            addView(quotationNo, spaced())
            addView(deliveryDays, spaced())
            addView(paymentTerms, spaced())
            addView(freight, spaced())
            addView(other, spaced())
            lineFields.forEach { (line, quantity, cost) ->
                addView(label(line.productTitle, 12f, INK, true))
                addView(quantity, spaced())
                addView(cost, spaced())
            }
        }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_procurement_ui_record_quotation_title))
            .setView(form).setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_quotation_save)) { _, _ ->
                val lines = lineFields.mapNotNull { (line, quantity, cost) ->
                    val qty = quantity.text.toString().toIntOrNull() ?: 0
                    val unitCost = cost.text.toString().toBigDecimalOrNull()
                    if (qty > 0 && unitCost != null) OwnVendorQuotationLineInput(line.requisitionItemId, qty, unitCost) else null
                }
                actions.recordQuotation(OwnVendorQuotationInput(
                    rfqId = rfq.id,
                    vendorId = rfq.vendors[selectedVendor].id,
                    quotationNumber = quotationNo.text.toString(),
                    lines = lines,
                    deliveryDays = deliveryDays.text.toString().toIntOrNull() ?: -1,
                    paymentTerms = paymentTerms.text.toString(),
                    freightCost = freight.text.toString().toBigDecimalOrNull() ?: BigDecimal("-1"),
                    otherCost = other.text.toString().toBigDecimalOrNull() ?: BigDecimal("-1")
                ))
            }.show()
    }

    private fun showInvoiceRegisterDialog(po: OwnPurchaseOrderDetail) {
        val number = input(context.getString(R.string.own_procurement_ui_invoice_number_hint))
        val invoiceDate = input(context.getString(R.string.own_procurement_ui_invoice_date_hint))
        val dueDate = input(context.getString(R.string.own_procurement_ui_due_date_hint))
        val freight = input(context.getString(R.string.own_procurement_ui_freight_cost_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val tax = input(context.getString(R.string.own_procurement_ui_tax_amount_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val quantities = po.items.map { line ->
            line to input(context.getString(R.string.own_procurement_ui_invoice_qty_hint, line.productTitle), InputType.TYPE_CLASS_NUMBER)
                .apply { setText(line.receivedQuantity.toString()) }
        }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(number, spaced())
            addView(invoiceDate, spaced())
            addView(dueDate, spaced())
            addView(freight, spaced())
            addView(tax, spaced())
            quantities.forEach { (line, field) ->
                addView(label(context.getString(R.string.own_procurement_ui_po_unit_cost, line.productTitle, line.unitCost.toPlainString()), 12f, MUTED))
                addView(field, spaced())
            }
        }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_procurement_ui_supplier_invoice_title))
            .setView(form).setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_three_way_match_save)) { _, _ ->
                val lines = quantities.mapNotNull { (line, field) ->
                    val qty = field.text.toString().toIntOrNull() ?: 0
                    if (qty > 0) OwnSupplierInvoiceLineInput(
                        line.id, line.productId, qty, line.unitCost
                    ) else null
                }
                actions.registerInvoice(OwnSupplierInvoiceInput(
                    vendorId = po.vendorId,
                    purchaseOrderId = po.id,
                    invoiceNumber = number.text.toString(),
                    invoiceDate = invoiceDate.text.toString(),
                    dueDate = dueDate.text.toString().ifBlank { null },
                    freightCost = freight.text.toString().toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    taxAmount = tax.text.toString().toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    lines = lines
                ))
            }.show()
    }

    private fun showInspectionDialog(
        grn: OwnGoodsReceiptDetail,
        purchaseOrder: OwnPurchaseOrderDetail?,
        activeBins: List<OwnActiveBinOption>
    ) {
        val checklistDefinitions = listOf(
            "product_identity" to R.string.own_procurement_ui_inspection_check_identity,
            "product_condition" to R.string.own_procurement_ui_inspection_check_condition,
            "packaging" to R.string.own_procurement_ui_inspection_check_packaging,
            "labeling" to R.string.own_procurement_ui_inspection_check_labeling
        )
        val fields = grn.items.filter { it.inspectionStatus == "pending" }.map { line ->
            val accepted = input(
                context.getString(R.string.own_procurement_ui_accepted_qty_hint, line.productTitle),
                InputType.TYPE_CLASS_NUMBER
            ).apply { setText(line.receivedQuantity.toString()) }
            val sampleSize = input(
                context.getString(R.string.own_procurement_ui_inspection_sample_size_hint),
                InputType.TYPE_CLASS_NUMBER
            ).apply { setText(line.receivedQuantity.toString()) }
            val sampleBasis = label("", 10f, MUTED)
            fun updateSampleBasis() {
                val value = sampleSize.text.toString().toIntOrNull()
                sampleBasis.text = when {
                    value == line.receivedQuantity -> context.getString(R.string.own_procurement_ui_inspection_full_count)
                    value != null && value in 1 until line.receivedQuantity -> context.getString(R.string.own_procurement_ui_inspection_sampled_count)
                    else -> context.getString(R.string.own_procurement_ui_inspection_basis_unknown)
                }
            }
            sampleSize.addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = updateSampleBasis()
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
            updateSampleBasis()
            val checks = checklistDefinitions.map { (checkId, labelId) ->
                val checkLabel = context.getString(labelId)
                val group = android.widget.RadioGroup(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    listOf(
                        "pass" to R.string.own_procurement_ui_inspection_pass,
                        "fail" to R.string.own_procurement_ui_inspection_fail,
                        "not_applicable" to R.string.own_procurement_ui_inspection_not_applicable
                    ).forEach { (result, resultLabel) ->
                        addView(android.widget.RadioButton(context).apply {
                            id = View.generateViewId()
                            tag = result
                            text = context.getString(resultLabel)
                            textSize = 11f
                            setTextColor(INK)
                        })
                    }
                }
                val note = input(context.getString(R.string.own_procurement_ui_inspection_check_note_hint)).apply {
                    isSingleLine = false
                    minLines = 1
                    maxLines = 3
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                }
                val error = label(context.getString(R.string.own_procurement_ui_inspection_check_required), 10f, DANGER).apply {
                    visibility = View.GONE
                }
                OwnGrnInspectionCheckField(checkId, checkLabel, group, note, error)
            }
            OwnGrnInspectionLineFields(line, accepted, sampleSize, sampleBasis, checks)
        }
        if (fields.isEmpty()) return
        val warehouseId = purchaseOrder?.deliveryAddressSnapshot?.warehouseId
        val eligibleBins = if (warehouseId == null) emptyList() else activeBins.filter { it.warehouseId == warehouseId }
        var selectedBinId: String? = null
        val binPicker = TextView(context).apply {
            text = context.getString(R.string.own_procurement_ui_grn_destination_select)
            textSize = 14f
            setTextColor(INK)
            setPadding(dp(10), dp(13), dp(10), dp(13))
            setBackground(cardBackground())
            isEnabled = eligibleBins.isNotEmpty()
            setOnClickListener {
                AlertDialog.Builder(context)
                    .setTitle(R.string.own_procurement_ui_grn_destination_title)
                    .setSingleChoiceItems(eligibleBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                        selectedBinId = eligibleBins[which].id
                        text = eligibleBins[which].displayName
                        dialog.dismiss()
                    }
                    .setNegativeButton(R.string.own_procurement_ui_cancel, null)
                    .show()
            }
        }
        val note = input(context.getString(R.string.own_procurement_ui_inspection_note_hint))
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(label(context.getString(R.string.own_procurement_ui_grn_destination_notice), 12f, MUTED))
            addView(label(context.getString(R.string.own_procurement_ui_inspection_disposition_notice), 11f, MUTED), spaced())
            if (warehouseId == null) {
                addView(label(context.getString(R.string.own_procurement_ui_grn_destination_no_snapshot), 12f, DANGER, true), spaced())
            } else if (eligibleBins.isEmpty()) {
                addView(label(context.getString(R.string.own_procurement_ui_grn_destination_no_active_bins), 12f, DANGER, true), spaced())
            }
            addView(binPicker, spaced())
            fields.forEach { row ->
                addView(label(context.getString(
                    R.string.own_procurement_ui_received_qty, row.line.productTitle, row.line.receivedQuantity
                ), 12f, MUTED, true), spaced())
                addView(label(context.getString(R.string.own_procurement_ui_inspection_sample_size_hint), 11f, MUTED), spaced())
                addView(row.sampleSize, spaced())
                addView(row.sampleBasis, spaced())
                addView(label(context.getString(
                    R.string.own_procurement_ui_accepted_qty_hint, row.line.productTitle
                ), 11f, MUTED), spaced())
                addView(row.accepted, spaced())
                addView(label(context.getString(R.string.own_procurement_ui_inspection_checklist_title), 12f, INK, true), spaced())
                row.checks.forEach { check ->
                    addView(label(check.label, 11f, MUTED), spaced())
                    addView(check.group, spaced())
                    addView(check.note, spaced())
                    addView(check.error, spaced())
                }
            }
            addView(note, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_quality_inspection_title))
            .setView(form)
            .setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_inspection_complete), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val lines = mutableListOf<OwnProcurementInspectionLineInput>()
                for (row in fields) {
                    val accepted = row.accepted.text.toString().toIntOrNull()
                    if (accepted == null || accepted !in 0..row.line.receivedQuantity) {
                        row.accepted.error = context.getString(R.string.own_procurement_ui_inspection_qty_validation)
                        return@setOnClickListener
                    }
                    val sampleSize = row.sampleSize.text.toString().toIntOrNull()
                    if (sampleSize == null || sampleSize !in 1..row.line.receivedQuantity) {
                        row.sampleSize.error = context.getString(R.string.own_procurement_ui_inspection_sample_size_validation)
                        return@setOnClickListener
                    }
                    val checklist = mutableListOf<OwnProcurementInspectionCheck>()
                    for (check in row.checks) {
                        val checkedId = check.group.checkedRadioButtonId
                        if (checkedId == -1) {
                            check.error.visibility = View.VISIBLE
                            return@setOnClickListener
                        }
                        val selected = check.group.findViewById<android.widget.RadioButton>(checkedId)
                        checklist.add(OwnProcurementInspectionCheck(
                            checkId = check.checkId,
                            label = check.label,
                            result = selected.tag?.toString().orEmpty(),
                            note = check.note.text.toString().trim().take(500)
                        ))
                        check.error.visibility = View.GONE
                    }
                    lines.add(OwnProcurementInspectionLineInput(
                        receiptItemId = row.line.id,
                        receivedQuantity = row.line.receivedQuantity,
                        acceptedQuantity = accepted,
                        rejectedQuantity = row.line.receivedQuantity - accepted,
                        sampleSize = sampleSize,
                        checklist = checklist,
                        note = note.text.toString()
                    ))
                }
                val acceptedTotal = lines.sumOf { it.acceptedQuantity }
                if (acceptedTotal > 0 && warehouseId == null) {
                    binPicker.error = context.getString(R.string.own_procurement_ui_grn_destination_no_snapshot)
                    return@setOnClickListener
                }
                if (acceptedTotal > 0 && (selectedBinId == null || eligibleBins.none { it.id == selectedBinId })) {
                    binPicker.error = context.getString(R.string.own_procurement_ui_grn_destination_required)
                    return@setOnClickListener
                }
                actions.inspectReceipt(grn.id, lines, if (acceptedTotal > 0) selectedBinId else null, note.text.toString())
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun shareGrnInspectionEvidence(grn: OwnGoodsReceiptDetail) {
        val csv = buildGrnInspectionEvidenceCsv(grn)
        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(android.content.Intent.EXTRA_SUBJECT,
                context.getString(R.string.own_procurement_ui_grn_export_subject, grn.grnNumber))
            putExtra(android.content.Intent.EXTRA_TEXT, csv)
        }
        val chooser = android.content.Intent.createChooser(
            sendIntent, context.getString(R.string.own_procurement_ui_grn_export_chooser)
        )
        if (context !is android.app.Activity) chooser.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun buildGrnInspectionEvidenceCsv(grn: OwnGoodsReceiptDetail): String {
        val exportedAtUtc = java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US
        ).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date())
        val safeGrnNumber = grn.grnNumber
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_', '.')
            .ifBlank { "receipt" }
        val exportDateUtc = exportedAtUtc.substring(0, 10).replace("-", "")
        val suggestedFilename = "GRN-${safeGrnNumber}-inspection-evidence-${exportDateUtc}.csv"
        val columns = listOf(
            "record_type", "grn_number", "purchase_order_id", "event_id", "action", "occurred_at", "actor_id",
            "product", "received_quantity", "accepted_quantity", "rejected_quantity", "disposition",
            "sample_size", "sample_basis", "check_id", "check_label", "check_result", "check_note", "inspection_note",
            "exported_at_utc", "evidence_schema", "evidence_schema_version", "suggested_filename"
        )
        val rows = mutableListOf(columns)
        fun addLine(
            recordType: String, eventId: String = "", action: String = "", occurredAt: String = "", actorId: String = "",
            product: String = "", received: Int = 0, accepted: Int = 0, rejected: Int = 0, disposition: String = "",
            sampleSize: Int? = null, sampleBasis: String = "", checks: List<OwnProcurementInspectionCheck> = emptyList(),
            note: String = ""
        ) {
            if (checks.isEmpty()) {
                rows.add(listOf(recordType, grn.grnNumber, grn.purchaseOrderId, eventId, action, occurredAt, actorId,
                    product, received.toString(), accepted.toString(), rejected.toString(), disposition,
                    sampleSize?.toString().orEmpty(), sampleBasis, "", "", "", "", note, "", "", "", ""))
            } else {
                checks.forEach { check ->
                    rows.add(listOf(recordType, grn.grnNumber, grn.purchaseOrderId, eventId, action, occurredAt, actorId,
                        product, received.toString(), accepted.toString(), rejected.toString(), disposition,
                        sampleSize?.toString().orEmpty(), sampleBasis, check.checkId, check.label, check.result, check.note, note, "", "", "", ""))
                }
            }
        }
        rows.add(listOf("METADATA", grn.grnNumber, grn.purchaseOrderId, "", "status=${grn.status}",
            "", "", "", "", "", "", "", "", "", "", "", "", "",
            "audit_events_loaded=${grn.auditEvents.size}; audit_history_complete=${!grn.auditEventsHasMore}",
            exportedAtUtc, "mm_bazaar.own_grn_inspection_evidence", "1", suggestedFilename))
        grn.items.forEach { line ->
            addLine("CURRENT_LINE", product = line.productTitle, received = line.receivedQuantity,
                accepted = line.acceptedQuantity, rejected = line.rejectedQuantity, disposition = line.inspectionStatus,
                sampleSize = line.inspectionSampleSize, sampleBasis = line.inspectionSampleBasis.orEmpty(),
                checks = line.inspectionChecklist, note = line.inspectionNote)
        }
        grn.auditEvents.forEach { event ->
            if (event.inspectionLines.isEmpty()) {
                addLine("AUDIT_EVENT", event.id, event.action, event.occurredAt, event.actorId, note = event.note)
            } else {
                event.inspectionLines.forEach { line ->
                    addLine("AUDIT_SNAPSHOT", event.id, event.action, event.occurredAt, event.actorId,
                        line.productTitle, line.receivedQuantity, line.acceptedQuantity, line.rejectedQuantity,
                        line.inspectionStatus, line.sampleSize, line.sampleBasis.orEmpty(), line.checklist, line.note)
                }
            }
        }
        fun csvCell(value: String): String = "\"${value.replace("\"", "\"\"")}\""
        return rows.joinToString("\r\n") { row -> row.joinToString(",") { csvCell(it) } }
    }

    private fun showInvoiceReviewDialog(invoice: OwnSupplierInvoiceDetail) {
        val reason = input(context.getString(R.string.own_procurement_ui_invoice_review_reason))
        val hasCurrentMismatch = invoice.matchEvidence.any { it.state != "matched" }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_invoice_review_title, invoice.invoiceNumber))
            .setMessage(context.getString(R.string.own_procurement_ui_invoice_match_status, procurementStatusLabel(invoice.status)))
            .setView(reason)
            .setNegativeButton(context.getString(R.string.own_procurement_ui_dispute)) { _, _ ->
                actions.reviewInvoice(invoice.id, false, reason.text.toString())
            }
            .setPositiveButton(context.getString(R.string.own_procurement_ui_approve)) { _, _ ->
                actions.reviewInvoice(invoice.id, true, reason.text.toString())
            }
        if (invoice.status == "matched" && hasCurrentMismatch) {
            dialog.setNeutralButton(context.getString(R.string.own_procurement_ui_invoice_record_variance)) { _, _ ->
                actions.recordInvoiceVariance(invoice.id, reason.text.toString())
            }
        }
        dialog.show()
    }

    private fun showSupplierReplacementStockBinPicker(
        detail: OwnSupplierReplacementShipmentDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        val shipment = detail.shipment
        val eligibleBins = activeBins.filter { it.warehouseId == shipment.warehouseId }
        if (eligibleBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setTitle(context.getString(R.string.own_procurement_ui_replacement_no_bin_title))
                .setMessage(context.getString(R.string.own_procurement_ui_replacement_no_bin_notice))
                .setPositiveButton(context.getString(R.string.own_procurement_ui_close), null)
                .show()
            return
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_replacement_select_stock_bin))
            .setItems(eligibleBins.map { it.displayName }.toTypedArray()) { _, index ->
                showSupplierReplacementStockPostDialog(detail, eligibleBins[index])
            }
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .show()
    }

    private fun showSupplierReplacementStockPostDialog(
        detail: OwnSupplierReplacementShipmentDetail,
        bin: OwnActiveBinOption
    ) {
        val reason = input(context.getString(R.string.own_procurement_ui_replacement_stock_post_reason))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_replacement_stock_post_title))
            .setMessage(context.getString(
                R.string.own_procurement_ui_replacement_stock_post_notice,
                detail.shipment.shipmentNumber,
                detail.shipment.acceptedQuantity,
                bin.displayName
            ))
            .setView(form(listOf(reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_replacement_stock_post_action)) { _, _ ->
                actions.postSupplierReplacementToStock(OwnSupplierReplacementStockPostInput(
                    shipmentId = detail.shipment.id,
                    binId = bin.id,
                    expectedUpdatedAt = detail.shipment.updatedAt,
                    reason = reason.text.toString().trim()
                ))
            }
            .show()
    }

    private fun showSupplierReplacementCreateDialog(returnCase: OwnSupplierReturnCase) {
        val quantity = input(
            context.getString(R.string.own_procurement_ui_replacement_expected_quantity),
            InputType.TYPE_CLASS_NUMBER
        ).apply { setText(returnCase.returnQuantity.toString()) }
        val reference = input(context.getString(R.string.own_procurement_ui_replacement_supplier_reference))
        val expectedDate = input(context.getString(R.string.own_procurement_ui_replacement_expected_date))
        val reason = input(context.getString(R.string.own_procurement_ui_replacement_reason))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_replacement_create_title))
            .setMessage(context.getString(
                R.string.own_procurement_ui_replacement_create_notice,
                returnCase.returnNumber, returnCase.returnQuantity
            ))
            .setView(form(listOf(quantity, reference, expectedDate, reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_replacement_create)) { _, _ ->
                actions.createSupplierReplacementShipment(OwnSupplierReplacementShipmentCreateInput(
                    returnCaseId = returnCase.id,
                    expectedQuantity = quantity.text.toString().trim().toIntOrNull() ?: 0,
                    supplierShipmentReference = reference.text.toString().trim(),
                    expectedArrivalDate = expectedDate.text.toString().trim().takeIf(String::isNotBlank),
                    reason = reason.text.toString().trim(),
                    expectedReturnUpdatedAt = returnCase.updatedAt
                ))
            }
            .show()
    }

    private fun showSupplierReplacementTransitionDialog(
        detail: OwnSupplierReplacementShipmentDetail,
        targetStatus: String
    ) {
        val reason = input(context.getString(R.string.own_procurement_ui_replacement_transition_reason))
        AlertDialog.Builder(context)
            .setTitle(context.getString(
                R.string.own_procurement_ui_replacement_transition_title,
                replacementStatusLabel(targetStatus)
            ))
            .setView(form(listOf(reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_replacement_save_status)) { _, _ ->
                actions.transitionSupplierReplacementShipment(OwnSupplierReplacementShipmentTransitionInput(
                    shipmentId = detail.shipment.id,
                    targetStatus = targetStatus,
                    reason = reason.text.toString().trim(),
                    expectedUpdatedAt = detail.shipment.updatedAt
                ))
            }
            .show()
    }

    private fun showSupplierReplacementReceiptBinPicker(
        detail: OwnSupplierReplacementShipmentDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        val shipment = detail.shipment
        val eligibleBins = activeBins.filter { it.warehouseId == shipment.warehouseId }
        if (eligibleBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setTitle(context.getString(R.string.own_procurement_ui_replacement_no_bin_title))
                .setMessage(context.getString(R.string.own_procurement_ui_replacement_no_bin_notice))
                .setPositiveButton(context.getString(R.string.own_procurement_ui_close), null)
                .show()
            return
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_replacement_select_receipt_bin))
            .setItems(eligibleBins.map { it.displayName }.toTypedArray()) { _, index ->
                showSupplierReplacementReceiptDialog(detail, eligibleBins[index])
            }
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .show()
    }

    private fun showSupplierReplacementReceiptDialog(
        detail: OwnSupplierReplacementShipmentDetail,
        bin: OwnActiveBinOption
    ) {
        val quantity = input(
            context.getString(R.string.own_procurement_ui_replacement_received_quantity),
            InputType.TYPE_CLASS_NUMBER
        ).apply { setText(detail.shipment.expectedQuantity.toString()) }
        val note = input(context.getString(R.string.own_procurement_ui_replacement_receipt_note_input))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_replacement_receipt_title))
            .setMessage(context.getString(
                R.string.own_procurement_ui_replacement_receipt_notice, bin.displayName
            ))
            .setView(form(listOf(quantity, note)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_replacement_save_receipt)) { _, _ ->
                actions.recordSupplierReplacementReceipt(OwnSupplierReplacementReceiptInput(
                    shipmentId = detail.shipment.id,
                    receivedQuantity = quantity.text.toString().trim().toIntOrNull() ?: 0,
                    receiptBinId = bin.id,
                    receiptNote = note.text.toString().trim(),
                    expectedUpdatedAt = detail.shipment.updatedAt
                ))
            }
            .show()
    }

    private fun showSupplierReplacementInspectionDialog(detail: OwnSupplierReplacementShipmentDetail) {
        val accepted = input(
            context.getString(R.string.own_procurement_ui_replacement_accepted_quantity),
            InputType.TYPE_CLASS_NUMBER
        ).apply { setText(detail.shipment.receivedQuantity.toString()) }
        val rejected = input(
            context.getString(R.string.own_procurement_ui_replacement_rejected_quantity),
            InputType.TYPE_CLASS_NUMBER
        ).apply { setText("0") }
        val note = input(context.getString(R.string.own_procurement_ui_replacement_inspection_note_input))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_replacement_inspection_title))
            .setMessage(context.getString(
                R.string.own_procurement_ui_replacement_inspection_notice,
                detail.shipment.receivedQuantity
            ))
            .setView(form(listOf(accepted, rejected, note)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_replacement_save_inspection)) { _, _ ->
                actions.inspectSupplierReplacementShipment(OwnSupplierReplacementInspectionInput(
                    shipmentId = detail.shipment.id,
                    acceptedQuantity = accepted.text.toString().trim().toIntOrNull() ?: -1,
                    rejectedQuantity = rejected.text.toString().trim().toIntOrNull() ?: -1,
                    inspectionNote = note.text.toString().trim(),
                    expectedUpdatedAt = detail.shipment.updatedAt
                ))
            }
            .show()
    }

    private fun showSupplierReturnBinPicker(
        claim: OwnSupplierClaim,
        activeBins: List<OwnActiveBinOption>
    ) {
        val eligibleBins = activeBins.filter { it.warehouseId == claim.warehouseId }
        if (eligibleBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setTitle(context.getString(R.string.own_procurement_ui_supplier_return_no_bin_title))
                .setMessage(context.getString(R.string.own_procurement_ui_supplier_return_no_bin_notice))
                .setPositiveButton(context.getString(R.string.own_procurement_ui_close), null)
                .show()
            return
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_supplier_return_select_custody_bin))
            .setItems(eligibleBins.map { it.displayName }.toTypedArray()) { _, index ->
                showSupplierReturnCreateDialog(claim, eligibleBins[index])
            }
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .show()
    }

    private fun showSupplierReturnCreateDialog(claim: OwnSupplierClaim, bin: OwnActiveBinOption) {
        val quantity = input(
            context.getString(R.string.own_procurement_ui_supplier_return_quantity),
            InputType.TYPE_CLASS_NUMBER
        ).apply { setText(claim.rejectedQuantity.toString()) }
        val custodyNote = input(context.getString(R.string.own_procurement_ui_supplier_return_custody_note))
        val reason = input(context.getString(R.string.own_procurement_ui_supplier_return_reason_input))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_supplier_return_create_title))
            .setMessage(context.getString(
                R.string.own_procurement_ui_supplier_return_create_notice,
                claim.claimNumber, bin.displayName, claim.rejectedQuantity
            ))
            .setView(form(listOf(quantity, custodyNote, reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_supplier_return_submit)) { _, _ ->
                actions.createSupplierReturnCase(OwnSupplierReturnCaseCreateInput(
                    claimId = claim.id,
                    returnQuantity = quantity.text.toString().trim().toIntOrNull() ?: 0,
                    custodyBinId = bin.id,
                    custodyNote = custodyNote.text.toString().trim(),
                    reason = reason.text.toString().trim(),
                    expectedClaimUpdatedAt = claim.updatedAt
                ))
            }
            .show()
    }

    private fun showSupplierReturnTransitionOptions(
        detail: OwnSupplierReturnCaseDetail,
        targets: List<String>
    ) {
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_supplier_return_choose_status))
            .setItems(targets.map(::supplierReturnStatusLabel).toTypedArray()) { _, index ->
                showSupplierReturnTransitionDialog(detail, targets[index])
            }
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .show()
    }

    private fun showSupplierReturnTransitionDialog(
        detail: OwnSupplierReturnCaseDetail,
        targetStatus: String
    ) {
        val reference = input(context.getString(R.string.own_procurement_ui_supplier_return_supplier_reference_input))
        val response = input(context.getString(R.string.own_procurement_ui_supplier_return_response_input))
        val reason = input(context.getString(R.string.own_procurement_ui_supplier_return_transition_reason))
        AlertDialog.Builder(context)
            .setTitle(context.getString(
                R.string.own_procurement_ui_supplier_return_transition_title,
                supplierReturnStatusLabel(targetStatus)
            ))
            .setMessage(context.getString(R.string.own_procurement_ui_supplier_return_transition_notice))
            .setView(form(listOf(reference, response, reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_supplier_return_save_status)) { _, _ ->
                actions.transitionSupplierReturnCase(OwnSupplierReturnCaseTransitionInput(
                    returnCaseId = detail.returnCase.id,
                    targetStatus = targetStatus,
                    supplierReference = reference.text.toString().trim(),
                    supplierResponse = response.text.toString().trim(),
                    reason = reason.text.toString().trim(),
                    expectedUpdatedAt = detail.returnCase.updatedAt
                ))
            }
            .show()
    }

    private fun showSupplierDebitNoteCreateDialog(claim: OwnSupplierClaim) {
        val amount = input(
            context.getString(R.string.own_procurement_ui_supplier_debit_note_amount),
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val reference = input(context.getString(R.string.own_procurement_ui_supplier_debit_note_document_reference))
        val reason = input(context.getString(R.string.own_procurement_ui_supplier_debit_note_reason_input))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_supplier_debit_note_create_title))
            .setMessage(context.getString(
                R.string.own_procurement_ui_supplier_debit_note_create_notice,
                claim.claimNumber
            ))
            .setView(form(listOf(amount, reference, reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_supplier_debit_note_issue)) { _, _ ->
                actions.createSupplierDebitNote(OwnSupplierDebitNoteCreateInput(
                    claimId = claim.id,
                    amount = amount.text.toString().trim().toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    documentReference = reference.text.toString().trim(),
                    reason = reason.text.toString().trim(),
                    expectedClaimUpdatedAt = claim.updatedAt
                ))
            }
            .show()
    }

    private fun showSupplierDebitNoteReconcilePicker(
        note: OwnSupplierDebitNote,
        payables: List<OwnSupplierPayable>
    ) {
        val eligible = payables.filter {
            it.vendorId == note.vendorId && it.outstandingAmount >= note.amount
        }
        if (eligible.isEmpty()) {
            AlertDialog.Builder(context)
                .setTitle(context.getString(R.string.own_procurement_ui_supplier_debit_note_no_payable_title))
                .setMessage(context.getString(R.string.own_procurement_ui_supplier_debit_note_no_payable_notice))
                .setPositiveButton(context.getString(R.string.own_procurement_ui_close), null)
                .show()
            return
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_supplier_debit_note_select_payable))
            .setItems(eligible.map {
                "${it.invoiceNumber} • outstanding BDT ${it.outstandingAmount.toPlainString()}"
            }.toTypedArray()) { _, index ->
                showSupplierDebitNoteReconcileDialog(note, eligible[index])
            }
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .show()
    }

    private fun showSupplierDebitNoteReconcileDialog(
        note: OwnSupplierDebitNote,
        payable: OwnSupplierPayable
    ) {
        val reference = input(context.getString(R.string.own_procurement_ui_supplier_debit_note_supplier_credit_note_reference))
        val reason = input(context.getString(R.string.own_procurement_ui_supplier_debit_note_reconciliation_reason))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_supplier_debit_note_reconcile_title))
            .setMessage(context.getString(
                R.string.own_procurement_ui_supplier_debit_note_reconcile_notice,
                note.debitNoteNumber, payable.invoiceNumber, note.amount.toPlainString()
            ))
            .setView(form(listOf(reference, reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_supplier_debit_note_reconcile_action)) { _, _ ->
                actions.reconcileSupplierDebitNote(
                    note.id,
                    payable.id,
                    reference.text.toString().trim(),
                    reason.text.toString().trim()
                )
            }
            .show()
    }

    private fun showSupplierDebitNoteTransitionOptions(
        detail: OwnSupplierDebitNoteDetail,
        targets: List<String>
    ) {
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_supplier_debit_note_choose_status))
            .setItems(targets.map(::supplierDebitNoteStatusLabel).toTypedArray()) { _, index ->
                showSupplierDebitNoteTransitionDialog(detail, targets[index])
            }
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .show()
    }

    private fun showSupplierDebitNoteTransitionDialog(
        detail: OwnSupplierDebitNoteDetail,
        targetStatus: String
    ) {
        val reference = input(context.getString(R.string.own_procurement_ui_supplier_debit_note_supplier_reference_input))
        val response = input(context.getString(R.string.own_procurement_ui_supplier_debit_note_response_input))
        val reason = input(context.getString(R.string.own_procurement_ui_supplier_debit_note_transition_reason))
        AlertDialog.Builder(context)
            .setTitle(context.getString(
                R.string.own_procurement_ui_supplier_debit_note_transition_title,
                supplierDebitNoteStatusLabel(targetStatus)
            ))
            .setMessage(context.getString(R.string.own_procurement_ui_supplier_debit_note_transition_notice))
            .setView(form(listOf(reference, response, reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_supplier_debit_note_save_response)) { _, _ ->
                actions.transitionSupplierDebitNote(OwnSupplierDebitNoteTransitionInput(
                    debitNoteId = detail.note.id,
                    targetStatus = targetStatus,
                    supplierReference = reference.text.toString().trim(),
                    supplierResponse = response.text.toString().trim(),
                    reason = reason.text.toString().trim(),
                    expectedUpdatedAt = detail.note.updatedAt
                ))
            }
            .show()
    }

    private fun showSupplierClaimCreateDialog(sourceType: String, sourceLineId: String, sourceReference: String) {
        val reason = input(context.getString(R.string.own_procurement_ui_supplier_claim_reason_input))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_supplier_claim_create_title))
            .setMessage(context.getString(R.string.own_procurement_ui_supplier_claim_create_notice, sourceReference))
            .setView(form(listOf(reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_supplier_claim_submit)) { _, _ ->
                actions.createSupplierClaim(sourceType, sourceLineId, reason.text.toString().trim())
            }
            .show()
    }

    private fun showSupplierClaimTransitionOptions(
        detail: OwnSupplierClaimDetail,
        targets: List<String>
    ) {
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_supplier_claim_choose_status))
            .setItems(targets.map(::supplierClaimStatusLabel).toTypedArray()) { _, index ->
                showSupplierClaimTransitionDialog(detail, targets[index])
            }
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .show()
    }

    private fun showSupplierClaimTransitionDialog(detail: OwnSupplierClaimDetail, targetStatus: String) {
        val reference = input(context.getString(R.string.own_procurement_ui_supplier_claim_supplier_reference_input))
        val response = input(context.getString(R.string.own_procurement_ui_supplier_claim_response_input))
        val reason = input(context.getString(R.string.own_procurement_ui_supplier_claim_transition_reason))
        AlertDialog.Builder(context)
            .setTitle(context.getString(
                R.string.own_procurement_ui_supplier_claim_transition_title,
                supplierClaimStatusLabel(targetStatus)
            ))
            .setMessage(context.getString(R.string.own_procurement_ui_supplier_claim_transition_notice))
            .setView(form(listOf(reference, response, reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_supplier_claim_save_response)) { _, _ ->
                actions.transitionSupplierClaim(OwnSupplierClaimTransitionInput(
                    claimId = detail.claim.id,
                    targetStatus = targetStatus,
                    supplierReference = reference.text.toString().trim(),
                    supplierResponse = response.text.toString().trim(),
                    reason = reason.text.toString().trim(),
                    expectedUpdatedAt = detail.claim.updatedAt
                ))
            }
            .show()
    }

    private fun showPayablePaymentDialog(detail: OwnSupplierPayableDetail) {
        val payable = detail.payable
        val amount = input(
            context.getString(R.string.own_procurement_ui_payable_payment_amount),
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val channel = input(context.getString(R.string.own_procurement_ui_payable_payment_channel))
            .apply { setText("bank_transfer") }
        val externalReference = input(context.getString(R.string.own_procurement_ui_payable_payment_external_reference))
        val reason = input(context.getString(R.string.own_procurement_ui_payable_payment_reason))
        val form = form(listOf(amount, channel, externalReference, reason))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_payable_payment_title))
            .setMessage(context.getString(
                R.string.own_procurement_ui_payable_payment_notice,
                payable.outstandingAmount.toPlainString()
            ))
            .setView(form)
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_payable_payment_record)) { _, _ ->
                val parsedAmount = amount.text.toString().trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
                actions.recordPayablePayment(OwnSupplierPayablePaymentInput(
                    requestId = java.util.UUID.randomUUID().toString(),
                    payableId = payable.id,
                    amount = parsedAmount,
                    paymentChannel = channel.text.toString().trim().lowercase(),
                    expectedPaidAmount = payable.paidAmount,
                    expectedUpdatedAt = detail.updatedAt,
                    externalReference = externalReference.text.toString().trim(),
                    reason = reason.text.toString().trim()
                ))
            }
            .show()
    }

    private fun showPayableCreditNoteDialog(detail: OwnSupplierPayableDetail) {
        val payable = detail.payable
        val amount = input(
            context.getString(R.string.own_procurement_ui_payable_credit_note_amount_input),
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val reference = input(context.getString(R.string.own_procurement_ui_payable_credit_note_reference))
        val reason = input(context.getString(R.string.own_procurement_ui_payable_credit_note_reason))
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_procurement_ui_payable_credit_note_title))
            .setMessage(context.getString(
                R.string.own_procurement_ui_payable_credit_note_notice,
                payable.outstandingAmount.toPlainString()
            ))
            .setView(form(listOf(amount, reference, reason)))
            .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_payable_credit_note_record)) { _, _ ->
                actions.recordPayableCreditNote(OwnSupplierPayableCreditNoteInput(
                    requestId = java.util.UUID.randomUUID().toString(),
                    payableId = payable.id,
                    amount = amount.text.toString().trim().toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    creditNoteReference = reference.text.toString().trim(),
                    expectedCreditNoteAmount = payable.creditNoteAmount,
                    expectedUpdatedAt = detail.updatedAt,
                    reason = reason.text.toString().trim()
                ))
            }
            .show()
    }

    private fun showVendorDialog() {
        val legal = input(context.getString(R.string.own_procurement_ui_legal_vendor_name))
        val display = input(context.getString(R.string.own_procurement_ui_display_name))
        val contact = input(context.getString(R.string.own_procurement_ui_contact_person))
        val phone = input(context.getString(R.string.own_procurement_ui_phone))
        val email = input(context.getString(R.string.own_procurement_ui_email), InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val address = input(context.getString(R.string.own_procurement_ui_address))
        val terms = input(context.getString(R.string.own_procurement_ui_payment_terms_days), InputType.TYPE_CLASS_NUMBER).apply { setText("0") }
        val lead = input(context.getString(R.string.own_procurement_ui_lead_time_days), InputType.TYPE_CLASS_NUMBER).apply { setText("0") }
        val minimum = input(context.getString(R.string.own_procurement_ui_minimum_order_value), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val note = input(context.getString(R.string.own_procurement_ui_notes_optional))
        val form = form(listOf(legal, display, contact, phone, email, address, terms, lead, minimum, note))
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_procurement_ui_new_vendor_title))
            .setView(form).setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_save), null) { _, _ ->
                actions.saveVendor(OwnProcurementVendorDraft(
                    legalName = legal.text.toString(),
                    displayName = display.text.toString(),
                    contactName = contact.text.toString(),
                    phone = phone.text.toString(),
                    email = email.text.toString(),
                    address = address.text.toString(),
                    paymentTermsDays = terms.text.toString().toIntOrNull() ?: -1,
                    leadTimeDays = lead.text.toString().toIntOrNull() ?: -1,
                    minimumOrderValue = minimum.text.toString().toBigDecimalOrNull() ?: BigDecimal("-1"),
                    notes = note.text.toString()
                ))
            }.show()
    }

    private fun showRequisitionDialog() {
        if (products.isEmpty()) {
            status.text = context.getString(R.string.own_procurement_ui_requisition_no_products)
            return
        }
        val names = products.map { it.title }.toTypedArray()
        var selected = 0
        val quantity = input(context.getString(R.string.own_procurement_ui_requested_qty_hint), InputType.TYPE_CLASS_NUMBER).apply { setText("1") }
        val reason = input(context.getString(R.string.own_procurement_ui_purchase_reason_hint))
        val priority = input(context.getString(R.string.own_procurement_ui_priority_hint)).apply { setText("normal") }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(TextView(context).apply { text = context.getString(R.string.own_procurement_ui_own_product_label); textSize = 13f; setTextColor(MUTED) })
            addView(TextView(context).apply {
                text = names[0]
                textSize = 15f
                setTextColor(INK)
                setPadding(0, dp(10), 0, dp(10))
                setOnClickListener {
                    AlertDialog.Builder(context).setTitle(context.getString(R.string.own_procurement_ui_select_product_title))
                        .setSingleChoiceItems(names, selected) { dialog, which ->
                            selected = which
                            text = names[which]
                            dialog.dismiss()
                        } .setNegativeButton(context.getString(R.string.own_procurement_ui_close), null).show()
                }
            })
            addView(quantity, spaced())
            addView(reason, spaced())
            addView(priority, spaced())
        }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_procurement_ui_requisition_dialog_title))
            .setView(form).setNegativeButton(context.getString(R.string.own_procurement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_procurement_ui_submit)) { _, _ ->
                val count = quantity.text.toString().toIntOrNull() ?: 0
                actions.createRequisition(OwnProcurementRequisitionInput(
                    lines = listOf(OwnProcurementLineInput(products[selected].id, count)),
                    reason = reason.text.toString(),
                    priority = priority.text.toString().trim().lowercase()
                ))
            }.show()
    }



    private fun procurementMessage(value: String): String = when (value) {
        "Procurement তথ্য লোড করা যায়নি।" -> context.getString(R.string.own_procurement_ui_error_loading)
        "সরবরাহকারীর তথ্য সংরক্ষিত হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_vendor)
        "সরবরাহকারীর নাম লিখুন।" -> context.getString(R.string.own_procurement_ui_error_vendor_name)
        "Payment terms ও lead time ০ থেকে ৩৬৫ দিনের মধ্যে হতে হবে." -> context.getString(R.string.own_procurement_ui_error_terms_range)
        "Payment terms ও lead time ০ থেকে ৩৬৫ দিনের মধ্যে হতে হবে।" -> context.getString(R.string.own_procurement_ui_error_terms_range)
        "Minimum order value ঋণাত্মক হতে পারবে না।" -> context.getString(R.string.own_procurement_ui_error_minimum_order)
        "Purchase requisition জমা হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_requisition)
        "কমপক্ষে একটি পণ্য নির্বাচন করুন।" -> context.getString(R.string.own_procurement_ui_error_line_required)
        "শুধু Own Business-এর পণ্য requisition করা যাবে।" -> context.getString(R.string.own_procurement_ui_error_own_product_only)
        "ক্রয়ের পরিমাণ শূন্যের বেশি হতে হবে।" -> context.getString(R.string.own_procurement_ui_error_quantity)
        "Requisition অনুমোদিত হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_requisition_approved)
        "Requisition প্রত্যাখ্যান করা হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_requisition_rejected)
        "Purchase Order ইস্যু হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_po)
        "Goods Receipt Note তৈরি হয়েছে। পণ্য এখনো inspection pending।" -> context.getString(R.string.own_procurement_ui_success_grn)
        "Goods inspection সম্পন্ন হয়েছে। Accepted quantity Own stock-এ যোগ হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_inspection)
        "Supplier invoice সংরক্ষিত হয়েছে; match status review করুন।" -> context.getString(R.string.own_procurement_ui_success_invoice)
        "Invoice number লিখুন।" -> context.getString(R.string.own_procurement_ui_error_invoice_number)
        "RFQ তৈরি হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_rfq)
        "কমপক্ষে একজন vendor নির্বাচন করুন।" -> context.getString(R.string.own_procurement_ui_error_vendor_required)
        "Vendor quotation সংরক্ষিত হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_quote)
        "Quotation সংরক্ষণ হয়নি।" -> context.getString(R.string.own_procurement_ui_error_quote)
        "Quotation comparison লোড করা যায়নি।" -> context.getString(R.string.own_procurement_ui_error_quote_comparison)
        "নির্বাচিত quotation থেকে Purchase Order তৈরি হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_award)
        "Invoice অনুমোদিত হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_invoice_approved)
        "Invoice dispute-এ পাঠানো হয়েছে।" -> context.getString(R.string.own_procurement_ui_success_invoice_disputed)
        "PO detail লোড হয়নি।" -> context.getString(R.string.own_procurement_ui_error_po_detail)
        "GRN detail লোড হয়নি।" -> context.getString(R.string.own_procurement_ui_error_grn_detail)
        "Supplier payable ledger লোড হয়নি।" -> context.getString(R.string.own_procurement_ui_error_payable)
        "Requisition detail লোড হয়নি।" -> context.getString(R.string.own_procurement_ui_error_requisition_detail)
        "RFQ detail লোড হয়নি।" -> context.getString(R.string.own_procurement_ui_error_rfq_detail)
        "Invoice detail লোড হয়নি।" -> context.getString(R.string.own_procurement_ui_error_invoice_detail)
        "Procurement operation সম্পন্ন হয়নি।" -> context.getString(R.string.own_procurement_ui_error_operation)
        else -> value
    }

    private fun procurementStatusLabel(value: String): String = when (value) {
        "submitted", "pending" -> context.getString(R.string.own_procurement_ui_status_pending)
        "approved" -> context.getString(R.string.own_procurement_ui_status_approved)
        "rejected" -> context.getString(R.string.own_procurement_ui_status_rejected)
        "open" -> context.getString(R.string.own_procurement_ui_status_open)
        "closed" -> context.getString(R.string.own_procurement_ui_status_closed)
        "partially_received" -> context.getString(R.string.own_procurement_ui_status_partial)
        "received" -> context.getString(R.string.own_procurement_ui_status_received)
        "inspection_pending", "pending_inspection" -> context.getString(R.string.own_procurement_ui_status_inspection_pending)
        "accepted" -> context.getString(R.string.own_procurement_ui_status_accepted)
        "disputed" -> context.getString(R.string.own_procurement_ui_status_disputed)
        "matched" -> context.getString(R.string.own_procurement_ui_status_matched)
        "unmatched" -> context.getString(R.string.own_procurement_ui_status_unmatched)
        "paid" -> context.getString(R.string.own_procurement_ui_status_paid)
        "partially_paid" -> context.getString(R.string.own_procurement_ui_status_partially_paid)
        "credited" -> context.getString(R.string.own_procurement_ui_status_credited)
        else -> value.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    private fun sectionRows(
        parent: LinearLayout,
        title: String,
        rows: List<OwnProcurementSummaryRow>,
        actionLabel: String,
        onOpen: (String) -> Unit
    ) {
        parent.addView(label(title, 14f, INK, true), spaced())
        if (rows.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_no_records), 12f, MUTED))
            return
        }
        rows.forEach { row ->
            val item = card()
            item.addView(label(
                "${row.reference} • ${row.status.uppercase()}",
                13f, INK, true
            ))
            if (row.description.isNotBlank()) item.addView(label(row.description, 11f, MUTED))
            if (row.amount > BigDecimal.ZERO) item.addView(label(context.getString(R.string.own_procurement_ui_amount, row.amount.toPlainString()), 12f, MUTED))
            item.addView(button(actionLabel) { onOpen(row.id) })
            parent.addView(item, spaced())
        }
    }

    private fun requisitionTimelineLabel(eventType: String): String = when (eventType) {
        "submitted" -> context.getString(R.string.own_procurement_ui_requisition_event_submitted)
        "approved" -> context.getString(R.string.own_procurement_ui_requisition_event_approved)
        "rejected" -> context.getString(R.string.own_procurement_ui_requisition_event_rejected)
        "rfq_created" -> context.getString(R.string.own_procurement_ui_requisition_event_rfq_created)
        "purchase_order_issued" -> context.getString(R.string.own_procurement_ui_requisition_event_po_issued)
        else -> eventType.replace('_', ' ')
    }

    private fun payableEventLabel(eventType: String): String = when (eventType) {
        "invoice_approved" -> context.getString(R.string.own_procurement_ui_payable_event_invoice_approved)
        "payment_recorded" -> context.getString(R.string.own_procurement_ui_payable_event_payment_recorded)
        "credit_note" -> context.getString(R.string.own_procurement_ui_payable_event_credit_note)
        "reversal" -> context.getString(R.string.own_procurement_ui_payable_event_reversal)
        "adjustment" -> context.getString(R.string.own_procurement_ui_payable_event_adjustment)
        else -> eventType
    }

    private fun sectionSupplierDiscrepancies(parent: LinearLayout, state: OwnProcurementState) {
        parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_discrepancy_title), 14f, INK, true), spaced())
        parent.addView(button(context.getString(R.string.own_procurement_ui_supplier_discrepancy_refresh)) {
            actions.refreshSupplierDiscrepancies()
        }, spaced())
        parent.addView(label(context.getString(
            R.string.own_procurement_ui_supplier_discrepancy_count,
            state.supplierDiscrepancies.size, state.supplierDiscrepanciesTotalCount
        ), 11f, MUTED), spaced())
        if (state.supplierDiscrepanciesLoading && state.supplierDiscrepancies.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_discrepancy_loading), 12f, MUTED))
            return
        }
        if (state.supplierDiscrepanciesError != null) {
            parent.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_discrepancy_error, state.supplierDiscrepanciesError),
                12f, DANGER
            ), spaced())
            parent.addView(button(context.getString(R.string.own_procurement_ui_supplier_discrepancy_retry)) {
                actions.refreshSupplierDiscrepancies()
            }, spaced())
        }
        if (state.supplierDiscrepancies.isEmpty()) {
            if (state.supplierDiscrepanciesError == null && !state.supplierDiscrepanciesLoading) {
                parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_discrepancy_empty), 12f, MUTED))
            }
            return
        }
        state.supplierDiscrepancies.forEach { row ->
            val item = card()
            val isGrn = row.kind == "grn_rejected"
            item.addView(label(
                "${if (isGrn) context.getString(R.string.own_procurement_ui_supplier_discrepancy_grn) else context.getString(R.string.own_procurement_ui_supplier_discrepancy_invoice)} • ${row.sourceReference}",
                13f, INK, true
            ))
            item.addView(label(
                "${row.vendorName} • PO ${row.purchaseOrderNumber} • ${row.productTitle}",
                11f, MUTED
            ))
            if (isGrn) {
                item.addView(label(context.getString(
                    R.string.own_procurement_ui_supplier_discrepancy_grn_summary,
                    row.receivedQuantity, row.acceptedQuantity, row.rejectedQuantity
                ), 12f, DANGER))
                if (row.inspectionStatus.isNotBlank()) item.addView(label(
                    context.getString(R.string.own_procurement_ui_supplier_discrepancy_inspection_status, row.inspectionStatus),
                    11f, MUTED
                ))
                if (row.inspectionSampleSize != null) item.addView(label(
                    context.getString(
                        R.string.own_procurement_ui_inspection_sample_summary,
                        row.inspectionSampleSize,
                        row.receivedQuantity,
                        row.inspectionSampleBasis.ifBlank { context.getString(R.string.own_procurement_ui_inspection_basis_unknown) }
                    ), 11f, MUTED
                ))
                if (row.inspectionNote.isNotBlank()) item.addView(label(
                    context.getString(R.string.own_procurement_ui_supplier_discrepancy_inspection_note, row.inspectionNote),
                    11f, MUTED
                ))
                if (row.inspectionChecklist.isNotEmpty()) {
                    val checklistSummary = row.inspectionChecklist.joinToString(" • ") { check ->
                        "${check.label}: ${check.result}" + check.note.takeIf(String::isNotBlank)?.let { " — $it" }.orEmpty()
                    }
                    item.addView(label(
                        context.getString(R.string.own_procurement_ui_inspection_checklist_summary, checklistSummary),
                        11f, MUTED
                    ))
                }
            } else {
                item.addView(label(context.getString(
                    R.string.own_procurement_ui_supplier_discrepancy_invoice_summary,
                    row.invoiceQuantity ?: 0,
                    row.orderedQuantity?.toString() ?: context.getString(R.string.own_procurement_ui_not_available),
                    row.acceptedQuantity,
                    row.invoiceUnitCost?.toPlainString() ?: context.getString(R.string.own_procurement_ui_not_available),
                    row.purchaseOrderUnitCost?.toPlainString() ?: context.getString(R.string.own_procurement_ui_not_available)
                ), 12f, DANGER))
                if (row.invoiceStatus.isNotBlank()) item.addView(label(
                    context.getString(R.string.own_procurement_ui_supplier_discrepancy_invoice_status, row.invoiceStatus),
                    11f, MUTED
                ))
                row.receiptEvidence.forEach { receipt ->
                    item.addView(label(context.getString(
                        R.string.own_procurement_ui_supplier_discrepancy_receipt,
                        receipt.goodsReceiptNumber, receipt.receivedQuantity, receipt.acceptedQuantity, receipt.rejectedQuantity
                    ), 11f, MUTED))
                }
            }
            if (row.goodsReceiptId != null) {
                item.addView(button(context.getString(R.string.own_procurement_ui_supplier_discrepancy_open_grn)) {
                    actions.openGoodsReceipt(row.goodsReceiptId)
                }, spaced())
            } else if (row.supplierInvoiceId != null) {
                item.addView(button(context.getString(R.string.own_procurement_ui_supplier_discrepancy_open_invoice)) {
                    actions.openInvoice(row.supplierInvoiceId)
                }, spaced())
            }
            val sourceType = if (isGrn) "goods_receipt_item" else "supplier_invoice_item"
            val existingClaim = state.supplierClaims.firstOrNull {
                it.sourceType == sourceType && it.sourceLineId == row.lineId
            }
            if (existingClaim == null) {
                item.addView(button(context.getString(R.string.own_procurement_ui_supplier_claim_create)) {
                    showSupplierClaimCreateDialog(sourceType, row.lineId, row.sourceReference)
                }, spaced())
            } else {
                item.addView(button(context.getString(R.string.own_procurement_ui_supplier_claim_open, existingClaim.claimNumber)) {
                    actions.openSupplierClaim(existingClaim.id)
                }, spaced())
            }
            parent.addView(item, spaced())
        }
        if (state.supplierDiscrepanciesHasMore) {
            parent.addView(button(context.getString(R.string.own_procurement_ui_supplier_discrepancy_load_more)) {
                actions.loadMoreSupplierDiscrepancies()
            }, spaced())
        }
        if (state.supplierDiscrepanciesLoading) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_discrepancy_loading), 11f, MUTED), spaced())
        }
    }

    private fun sectionSupplierClaims(parent: LinearLayout, state: OwnProcurementState) {
        parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_claim_title), 14f, INK, true), spaced())
        parent.addView(button(context.getString(R.string.own_procurement_ui_supplier_claim_refresh)) {
            actions.refreshSupplierClaims()
        }, spaced())
        parent.addView(label(context.getString(
            R.string.own_procurement_ui_supplier_claim_count,
            state.supplierClaims.size, state.supplierClaimsTotalCount
        ), 11f, MUTED), spaced())
        if (state.supplierClaimsLoading && state.supplierClaims.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_claim_loading), 12f, MUTED))
        } else if (state.supplierClaimsError != null) {
            parent.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_claim_error, state.supplierClaimsError),
                12f, DANGER
            ), spaced())
        } else if (state.supplierClaims.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_claim_empty), 12f, MUTED))
        }
        state.supplierClaims.forEach { claim ->
            val item = card()
            item.addView(label("${claim.claimNumber} • ${claim.sourceReference}", 13f, INK, true))
            item.addView(label(
                "${claim.vendorName} • ${claim.productTitle} • ${supplierClaimStatusLabel(claim.status)}",
                11f, MUTED
            ))
            item.addView(label(claim.evidenceSummary, 11f, MUTED))
            item.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_claim_reason, claim.reason),
                11f, MUTED
            ))
            if (claim.supplierResponse.isNotBlank()) item.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_claim_response, claim.supplierResponse),
                11f, MUTED
            ))
            item.addView(button(context.getString(R.string.own_procurement_ui_supplier_claim_open_action)) {
                actions.openSupplierClaim(claim.id)
            }, spaced())
            parent.addView(item, spaced())
        }
        if (state.supplierClaimsHasMore) {
            parent.addView(button(context.getString(R.string.own_procurement_ui_supplier_claim_load_more)) {
                actions.loadMoreSupplierClaims()
            }, spaced())
        }
        if (state.supplierClaimDetailLoading) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_claim_detail_loading), 12f, MUTED), spaced())
        }
        state.supplierClaimDetailError?.let {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_claim_error, it), 12f, DANGER), spaced())
        }
        state.supplierClaimDetail?.let { detail ->
            val claim = detail.claim
            val panel = card()
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_claim_detail_title, claim.claimNumber),
                14f, INK, true
            ))
            panel.addView(label(
                "${claim.vendorName} • ${claim.sourceReference} • ${supplierClaimStatusLabel(claim.status)}",
                12f, MUTED
            ))
            panel.addView(label(claim.evidenceSummary, 11f, MUTED))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_claim_reason, claim.reason),
                11f, MUTED
            ))
            if (claim.supplierReference.isNotBlank()) panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_claim_supplier_reference, claim.supplierReference),
                11f, MUTED
            ))
            if (claim.supplierResponse.isNotBlank()) panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_claim_response, claim.supplierResponse),
                11f, MUTED
            ))
            panel.addView(label(context.getString(R.string.own_procurement_ui_supplier_claim_history), 13f, INK, true), spaced())
            detail.events.forEach { event ->
                panel.addView(label(
                    "${event.eventType.replace('_', ' ')} • ${event.previousStatus} → ${event.nextStatus} • ${event.createdAt}",
                    11f, MUTED
                ))
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_supplier_claim_event_reason, event.reason),
                    11f, MUTED
                ))
                if (event.supplierResponse.isNotBlank()) panel.addView(label(
                    context.getString(R.string.own_procurement_ui_supplier_claim_response, event.supplierResponse),
                    11f, MUTED
                ))
            }
            if (detail.eventsHasMore) panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_claim_history_truncated), 11f, MUTED
            ))
            val targets = when (claim.status) {
                "submitted" -> listOf("acknowledged", "disputed", "accepted", "rejected")
                "acknowledged" -> listOf("disputed", "accepted", "rejected")
                "disputed" -> listOf("accepted", "rejected")
                "accepted", "rejected" -> listOf("closed")
                else -> emptyList()
            }
            if (targets.isNotEmpty()) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_supplier_claim_record_response)) {
                    showSupplierClaimTransitionOptions(detail, targets)
                }, spaced())
            }
            if (claim.status == "accepted") {
                val existingNote = state.supplierDebitNotes.firstOrNull { it.claimId == claim.id }
                if (existingNote == null) {
                    panel.addView(button(context.getString(R.string.own_procurement_ui_supplier_debit_note_issue)) {
                        showSupplierDebitNoteCreateDialog(claim)
                    }, spaced())
                } else {
                    panel.addView(button(context.getString(
                        R.string.own_procurement_ui_supplier_debit_note_open,
                        existingNote.debitNoteNumber
                    )) {
                        actions.openSupplierDebitNote(existingNote.id)
                    }, spaced())
                }
                if (claim.claimType == "quality_rejection" && claim.sourceType == "goods_receipt_item") {
                    val existingReturn = state.supplierReturnCases.firstOrNull { it.claimId == claim.id }
                    if (existingReturn == null) {
                        panel.addView(button(context.getString(R.string.own_procurement_ui_supplier_return_create)) {
                            showSupplierReturnBinPicker(claim, state.activeBins)
                        }, spaced())
                    } else {
                        panel.addView(button(context.getString(
                            R.string.own_procurement_ui_supplier_return_open,
                            existingReturn.returnNumber
                        )) {
                            actions.openSupplierReturnCase(existingReturn.id)
                        }, spaced())
                    }
                }
            }
            parent.addView(panel, spaced())
        }
    }

    private fun sectionSupplierDebitNotes(parent: LinearLayout, state: OwnProcurementState) {
        parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_debit_note_title), 14f, INK, true), spaced())
        parent.addView(button(context.getString(R.string.own_procurement_ui_supplier_debit_note_refresh)) {
            actions.refreshSupplierDebitNotes()
        }, spaced())
        parent.addView(label(context.getString(
            R.string.own_procurement_ui_supplier_debit_note_count,
            state.supplierDebitNotes.size, state.supplierDebitNotesTotalCount
        ), 11f, MUTED), spaced())
        if (state.supplierDebitNotesLoading && state.supplierDebitNotes.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_debit_note_loading), 12f, MUTED))
        } else if (state.supplierDebitNotesError != null) {
            parent.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_debit_note_error, state.supplierDebitNotesError),
                12f, DANGER
            ), spaced())
        } else if (state.supplierDebitNotes.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_debit_note_empty), 12f, MUTED))
        }
        state.supplierDebitNotes.forEach { note ->
            val item = card()
            item.addView(label("${note.debitNoteNumber} • ${note.sourceReference}", 13f, INK, true))
            item.addView(label(
                "${note.vendorName} • ${note.currencyCode} ${note.amount.toPlainString()} • ${supplierDebitNoteStatusLabel(note.status)}",
                11f, MUTED
            ))
            item.addView(label(note.evidenceSummary, 11f, MUTED))
            item.addView(button(context.getString(R.string.own_procurement_ui_supplier_debit_note_open_action)) {
                actions.openSupplierDebitNote(note.id)
            }, spaced())
            parent.addView(item, spaced())
        }
        if (state.supplierDebitNotesHasMore) {
            parent.addView(button(context.getString(R.string.own_procurement_ui_supplier_debit_note_load_more)) {
                actions.loadMoreSupplierDebitNotes()
            }, spaced())
        }
        if (state.supplierDebitNoteDetailLoading) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_debit_note_detail_loading), 12f, MUTED), spaced())
        }
        state.supplierDebitNoteDetailError?.let {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_debit_note_error, it), 12f, DANGER), spaced())
        }
        state.supplierDebitNoteDetail?.let { detail ->
            val note = detail.note
            val panel = card()
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_debit_note_detail_title, note.debitNoteNumber),
                14f, INK, true
            ))
            panel.addView(label(
                "${note.vendorName} • ${note.currencyCode} ${note.amount.toPlainString()} • ${supplierDebitNoteStatusLabel(note.status)}",
                12f, MUTED
            ))
            panel.addView(label(note.evidenceSummary, 11f, MUTED))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_debit_note_reference, note.documentReference),
                11f, MUTED
            ))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_debit_note_reason, note.reason),
                11f, MUTED
            ))
            if (note.supplierResponse.isNotBlank()) panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_debit_note_response, note.supplierResponse),
                11f, MUTED
            ))
            if (note.payableReconciliation != null) {
                panel.addView(label(context.getString(
                    R.string.own_procurement_ui_supplier_debit_note_reconciled,
                    note.payableReconciliation.invoiceNumber,
                    note.payableReconciliation.supplierCreditNoteReference,
                    note.payableReconciliation.amount.toPlainString()
                ), 11f, INK), spaced())
            } else if (note.status == "accepted") {
                panel.addView(button(context.getString(R.string.own_procurement_ui_supplier_debit_note_reconcile)) {
                    showSupplierDebitNoteReconcilePicker(note, state.supplierPayables)
                }, spaced())
            }
            panel.addView(label(context.getString(R.string.own_procurement_ui_supplier_debit_note_history), 13f, INK, true), spaced())
            detail.events.forEach { event ->
                panel.addView(label(
                    "${event.eventType.replace('_', ' ')} • ${event.previousStatus} → ${event.nextStatus} • ${event.createdAt}",
                    11f, MUTED
                ))
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_supplier_debit_note_event_reason, event.reason),
                    11f, MUTED
                ))
                if (event.supplierResponse.isNotBlank()) panel.addView(label(
                    context.getString(R.string.own_procurement_ui_supplier_debit_note_response, event.supplierResponse),
                    11f, MUTED
                ))
            }
            if (detail.eventsHasMore) panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_debit_note_history_truncated), 11f, MUTED
            ))
            val targets = when (note.status) {
                "issued" -> listOf("acknowledged", "disputed", "accepted", "rejected")
                "acknowledged" -> listOf("disputed", "accepted", "rejected")
                "disputed" -> listOf("accepted", "rejected")
                "accepted", "rejected" -> listOf("closed")
                else -> emptyList()
            }
            if (targets.isNotEmpty()) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_supplier_debit_note_record_response)) {
                    showSupplierDebitNoteTransitionOptions(detail, targets)
                }, spaced())
            }
            parent.addView(panel, spaced())
        }
    }

    private fun sectionSupplierReturnCases(parent: LinearLayout, state: OwnProcurementState) {
        parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_return_title), 14f, INK, true), spaced())
        parent.addView(button(context.getString(R.string.own_procurement_ui_supplier_return_refresh)) {
            actions.refreshSupplierReturnCases()
        }, spaced())
        parent.addView(label(context.getString(
            R.string.own_procurement_ui_supplier_return_count,
            state.supplierReturnCases.size, state.supplierReturnCasesTotalCount
        ), 11f, MUTED), spaced())
        if (state.supplierReturnCasesLoading && state.supplierReturnCases.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_return_loading), 12f, MUTED))
        } else if (state.supplierReturnCasesError != null) {
            parent.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_return_error, state.supplierReturnCasesError),
                12f, DANGER
            ), spaced())
        } else if (state.supplierReturnCases.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_return_empty), 12f, MUTED))
        }
        state.supplierReturnCases.forEach { returnCase ->
            val item = card()
            item.addView(label("${returnCase.returnNumber} • ${returnCase.sourceReference}", 13f, INK, true))
            item.addView(label(
                "${returnCase.vendorName} • ${returnCase.productTitle} • ${returnCase.returnQuantity} • ${supplierReturnStatusLabel(returnCase.status)}",
                11f, MUTED
            ))
            item.addView(label(returnCase.evidenceSummary, 11f, MUTED))
            item.addView(button(context.getString(R.string.own_procurement_ui_supplier_return_open_action)) {
                actions.openSupplierReturnCase(returnCase.id)
            }, spaced())
            parent.addView(item, spaced())
        }
        if (state.supplierReturnCasesHasMore) {
            parent.addView(button(context.getString(R.string.own_procurement_ui_supplier_return_load_more)) {
                actions.loadMoreSupplierReturnCases()
            }, spaced())
        }
        if (state.supplierReturnCaseDetailLoading) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_return_detail_loading), 12f, MUTED), spaced())
        }
        state.supplierReturnCaseDetailError?.let {
            parent.addView(label(context.getString(R.string.own_procurement_ui_supplier_return_error, it), 12f, DANGER), spaced())
        }
        state.supplierReturnCaseDetail?.let { detail ->
            val returnCase = detail.returnCase
            val panel = card()
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_return_detail_title, returnCase.returnNumber),
                14f, INK, true
            ))
            panel.addView(label(
                "${returnCase.vendorName} • ${returnCase.productTitle} • Qty ${returnCase.returnQuantity} • ${supplierReturnStatusLabel(returnCase.status)}",
                12f, MUTED
            ))
            panel.addView(label(returnCase.evidenceSummary, 11f, MUTED))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_return_custody, returnCase.custodyNote),
                11f, MUTED
            ))
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_return_reason, returnCase.reason),
                11f, MUTED
            ))
            if (returnCase.supplierResponse.isNotBlank()) panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_return_response, returnCase.supplierResponse),
                11f, MUTED
            ))
            panel.addView(label(context.getString(R.string.own_procurement_ui_supplier_return_history), 13f, INK, true), spaced())
            detail.events.forEach { event ->
                panel.addView(label(
                    "${event.eventType.replace('_', ' ')} • ${event.previousStatus} → ${event.nextStatus} • ${event.createdAt}",
                    11f, MUTED
                ))
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_supplier_return_event_reason, event.reason),
                    11f, MUTED
                ))
                if (event.supplierResponse.isNotBlank()) panel.addView(label(
                    context.getString(R.string.own_procurement_ui_supplier_return_response, event.supplierResponse),
                    11f, MUTED
                ))
            }
            if (detail.eventsHasMore) panel.addView(label(
                context.getString(R.string.own_procurement_ui_supplier_return_history_truncated), 11f, MUTED
            ))
            val targets = when (returnCase.status) {
                "requested" -> listOf("approved", "rejected", "cancelled")
                "approved" -> listOf("packed", "cancelled")
                "packed" -> listOf("dispatched", "cancelled")
                "dispatched" -> listOf("supplier_received", "disputed")
                "disputed" -> listOf("supplier_received", "closed")
                "supplier_received" -> listOf("closed")
                else -> emptyList()
            }
            if (targets.isNotEmpty()) panel.addView(button(
                context.getString(R.string.own_procurement_ui_supplier_return_update_status)
            ) { showSupplierReturnTransitionOptions(detail, targets) }, spaced())
            if (returnCase.status in setOf("approved", "packed", "dispatched", "supplier_received")) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_replacement_create)) {
                    showSupplierReplacementCreateDialog(returnCase)
                }, spaced())
            }
            parent.addView(panel, spaced())
        }
    }

    private fun sectionSupplierReplacementShipments(parent: LinearLayout, state: OwnProcurementState) {
        parent.addView(label(context.getString(R.string.own_procurement_ui_replacement_title), 14f, INK, true), spaced())
        parent.addView(button(context.getString(R.string.own_procurement_ui_replacement_refresh)) {
            actions.refreshSupplierReplacementShipments()
        }, spaced())
        parent.addView(label(context.getString(
            R.string.own_procurement_ui_replacement_count,
            state.supplierReplacementShipments.size, state.supplierReplacementShipmentsTotalCount
        ), 11f, MUTED), spaced())
        if (state.supplierReplacementShipmentsLoading && state.supplierReplacementShipments.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_replacement_loading), 12f, MUTED))
        } else if (state.supplierReplacementShipmentsError != null) {
            parent.addView(label(
                context.getString(R.string.own_procurement_ui_replacement_error, state.supplierReplacementShipmentsError),
                12f, DANGER
            ), spaced())
        } else if (state.supplierReplacementShipments.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_replacement_empty), 12f, MUTED))
        }
        state.supplierReplacementShipments.forEach { shipment ->
            val item = card()
            item.addView(label("${shipment.shipmentNumber} • ${shipment.supplierShipmentReference}", 13f, INK, true))
            item.addView(label(
                "${shipment.vendorName} • ${shipment.productTitle} • ${shipment.expectedQuantity} • ${replacementStatusLabel(shipment.status)}",
                11f, MUTED
            ))
            item.addView(label(shipment.evidenceSummary, 11f, MUTED))
            item.addView(button(context.getString(R.string.own_procurement_ui_replacement_open_action)) {
                actions.openSupplierReplacementShipment(shipment.id)
            }, spaced())
            parent.addView(item, spaced())
        }
        if (state.supplierReplacementShipmentsHasMore) {
            parent.addView(button(context.getString(R.string.own_procurement_ui_replacement_load_more)) {
                actions.loadMoreSupplierReplacementShipments()
            }, spaced())
        }
        if (state.supplierReplacementShipmentDetailLoading) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_replacement_detail_loading), 12f, MUTED), spaced())
        }
        state.supplierReplacementShipmentDetailError?.let {
            parent.addView(label(context.getString(R.string.own_procurement_ui_replacement_error, it), 12f, DANGER), spaced())
        }
        state.supplierReplacementShipmentDetail?.let { detail ->
            val shipment = detail.shipment
            val panel = card()
            panel.addView(label(
                context.getString(R.string.own_procurement_ui_replacement_detail_title, shipment.shipmentNumber),
                14f, INK, true
            ))
            panel.addView(label(
                "${shipment.vendorName} • ${shipment.productTitle} • ${replacementStatusLabel(shipment.status)}",
                12f, MUTED
            ))
            panel.addView(label(shipment.evidenceSummary, 11f, MUTED))
            if (shipment.expectedArrivalDate.isNotBlank() && shipment.expectedArrivalDate != "null") {
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_replacement_expected_date_summary, shipment.expectedArrivalDate),
                    11f, MUTED
                ))
            }
            if (shipment.receiptNote.isNotBlank()) panel.addView(label(
                context.getString(R.string.own_procurement_ui_replacement_receipt_note, shipment.receiptNote),
                11f, MUTED
            ))
            if (shipment.inspectionNote.isNotBlank()) panel.addView(label(
                context.getString(R.string.own_procurement_ui_replacement_inspection_note, shipment.inspectionNote),
                11f, MUTED
            ))
            if (shipment.postedGrnNumber.isNotBlank()) {
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_replacement_posted_grn, shipment.postedGrnNumber),
                    12f, INK, true
                ), spaced())
            } else if (shipment.status in setOf("accepted", "partially_accepted") && shipment.acceptedQuantity > 0) {
                panel.addView(button(context.getString(R.string.own_procurement_ui_replacement_post_stock)) {
                    showSupplierReplacementStockBinPicker(detail, state.activeBins)
                }, spaced())
            }
            panel.addView(label(context.getString(R.string.own_procurement_ui_replacement_history), 13f, INK, true), spaced())
            detail.events.forEach { event ->
                panel.addView(label(
                    "${event.eventType.replace('_', ' ')} • ${event.previousStatus} → ${event.nextStatus} • ${event.createdAt}",
                    11f, MUTED
                ))
                panel.addView(label(
                    context.getString(R.string.own_procurement_ui_replacement_event_reason, event.reason),
                    11f, MUTED
                ))
                if (event.evidenceSummary.isNotBlank() && event.evidenceSummary != "{}") {
                    panel.addView(label(event.evidenceSummary, 10f, MUTED))
                }
            }
            if (detail.eventsHasMore) panel.addView(label(
                context.getString(R.string.own_procurement_ui_replacement_history_truncated), 11f, MUTED
            ))
            when (shipment.status) {
                "planned" -> {
                    panel.addView(button(context.getString(R.string.own_procurement_ui_replacement_mark_in_transit)) {
                        showSupplierReplacementTransitionDialog(detail, "in_transit")
                    }, spaced())
                    panel.addView(button(context.getString(R.string.own_procurement_ui_replacement_cancel)) {
                        showSupplierReplacementTransitionDialog(detail, "cancelled")
                    }, spaced())
                }
                "in_transit" -> panel.addView(button(context.getString(R.string.own_procurement_ui_replacement_record_receipt)) {
                    showSupplierReplacementReceiptBinPicker(detail, state.activeBins)
                }, spaced())
                "received" -> panel.addView(button(context.getString(R.string.own_procurement_ui_replacement_record_inspection)) {
                    showSupplierReplacementInspectionDialog(detail)
                }, spaced())
                "accepted", "partially_accepted", "rejected" -> panel.addView(button(
                    context.getString(R.string.own_procurement_ui_replacement_close)
                ) { showSupplierReplacementTransitionDialog(detail, "closed") }, spaced())
            }
            parent.addView(panel, spaced())
        }
    }

    private fun replacementStatusLabel(status: String): String = when (status) {
        "planned" -> context.getString(R.string.own_procurement_ui_replacement_status_planned)
        "in_transit" -> context.getString(R.string.own_procurement_ui_replacement_status_in_transit)
        "received" -> context.getString(R.string.own_procurement_ui_replacement_status_received)
        "accepted" -> context.getString(R.string.own_procurement_ui_replacement_status_accepted)
        "partially_accepted" -> context.getString(R.string.own_procurement_ui_replacement_status_partially_accepted)
        "rejected" -> context.getString(R.string.own_procurement_ui_replacement_status_rejected)
        "closed" -> context.getString(R.string.own_procurement_ui_replacement_status_closed)
        "cancelled" -> context.getString(R.string.own_procurement_ui_replacement_status_cancelled)
        else -> status.replace('_', ' ')
    }

    private fun supplierReturnStatusLabel(status: String): String = when (status) {
        "requested" -> context.getString(R.string.own_procurement_ui_supplier_return_status_requested)
        "approved" -> context.getString(R.string.own_procurement_ui_supplier_return_status_approved)
        "rejected" -> context.getString(R.string.own_procurement_ui_supplier_return_status_rejected)
        "packed" -> context.getString(R.string.own_procurement_ui_supplier_return_status_packed)
        "dispatched" -> context.getString(R.string.own_procurement_ui_supplier_return_status_dispatched)
        "supplier_received" -> context.getString(R.string.own_procurement_ui_supplier_return_status_supplier_received)
        "disputed" -> context.getString(R.string.own_procurement_ui_supplier_return_status_disputed)
        "closed" -> context.getString(R.string.own_procurement_ui_supplier_return_status_closed)
        "cancelled" -> context.getString(R.string.own_procurement_ui_supplier_return_status_cancelled)
        else -> status.replace('_', ' ')
    }

    private fun supplierDebitNoteStatusLabel(status: String): String = when (status) {
        "issued" -> context.getString(R.string.own_procurement_ui_supplier_debit_note_status_issued)
        "acknowledged" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_acknowledged)
        "disputed" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_disputed)
        "accepted" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_accepted)
        "rejected" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_rejected)
        "closed" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_closed)
        else -> status.replace('_', ' ')
    }

    private fun supplierClaimStatusLabel(status: String): String = when (status) {
        "submitted" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_submitted)
        "acknowledged" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_acknowledged)
        "disputed" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_disputed)
        "accepted" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_accepted)
        "rejected" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_rejected)
        "closed" -> context.getString(R.string.own_procurement_ui_supplier_claim_status_closed)
        else -> status.replace('_', ' ')
    }

    private fun sectionPayables(parent: LinearLayout, rows: List<OwnSupplierPayable>) {
        parent.addView(label(context.getString(R.string.own_procurement_ui_approved_payables), 14f, INK, true), spaced())
        if (rows.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_no_approved_payables), 12f, MUTED))
            return
        }
        rows.forEach { payable ->
            val item = card()
            item.addView(label(
                "${payable.invoiceNumber} • ${payable.vendorName}",
                13f, INK, true
            ))
            item.addView(label(
                "${procurementStatusLabel(payable.status)} • ${context.getString(R.string.own_procurement_ui_outstanding, payable.outstandingAmount.toPlainString())} • ${context.getString(R.string.own_procurement_ui_overdue_days, payable.overdueDays)}",
                11f, MUTED
            ))
            item.addView(button(context.getString(R.string.own_procurement_ui_payable_view_detail)) {
                actions.openPayable(payable.id)
            }, spaced())
            parent.addView(item, spaced())
        }
    }

    private fun sectionStaticRows(parent: LinearLayout, title: String, rows: List<String>) {
        parent.addView(label(title, 14f, INK, true), spaced())
        if (rows.isEmpty()) {
            parent.addView(label(context.getString(R.string.own_procurement_ui_no_approved_payables), 12f, MUTED))
        } else {
            rows.forEach { parent.addView(label(it, 12f, MUTED), spaced()) }
        }
    }

    private fun metric(title: String, value: String) {
        val item = card()
        item.orientation = LinearLayout.HORIZONTAL
        item.gravity = android.view.Gravity.CENTER_VERTICAL
        item.addView(label(title, 13f, MUTED), LinearLayout.LayoutParams(0, -2, 1f))
        item.addView(label(value, 19f, INK, true))
        metrics.addView(item, spaced())
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(16).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
        setPadding(dp(14), dp(12), dp(14), dp(12))
    }

    private fun form(fields: List<EditText>) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(4))
        fields.forEach { addView(it, spaced()) }
    }

    private fun input(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT) =
        EditText(context).apply { hint = hintText; inputType = type; textSize = 14f; setSingleLine(true) }

    private fun button(value: String, click: () -> Unit) = Button(context).apply {
        text = value
        isAllCaps = false
        minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
        setOnClickListener { click() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private companion object {
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val DANGER = AdminDesignTokens.Status.error
    }
}
