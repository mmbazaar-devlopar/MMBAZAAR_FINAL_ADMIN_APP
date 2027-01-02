package com.mmbazaar.admin.feature.ownbusiness.purchases.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/** Own Business procurement adapter. Every mutation is delegated to an authenticated,
 * transactional RPC; no procurement table is directly writable from the Android client.
 */
class SupabaseOwnProcurementRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnProcurementRepository {

    override suspend fun fetchOverview(): OwnProcurementOverview {
        val payload = JSONObject(callJson(OVERVIEW_RPC, JSONObject()))
        return OwnProcurementOverview(
            activeVendorCount = payload.optInt("vendor_count"),
            pendingRequisitionCount = payload.optInt("pending_requisitions"),
            openPurchaseOrderCount = payload.optInt("open_purchase_orders"),
            pendingInspectionCount = payload.optInt("pending_inspections"),
            recentRequisitions = rows(payload.optJSONArray("recent_requisitions"), "requisition_no", "reason"),
            recentPurchaseOrders = rows(payload.optJSONArray("recent_purchase_orders"), "po_no", "vendor_name_snapshot"),
            recentReceipts = rows(payload.optJSONArray("recent_receipts"), "grn_no", "purchase_order_id"),
            recentRfqs = rows(payload.optJSONArray("recent_rfqs"), "rfq_no", "requisition_id"),
            recentInvoices = rows(payload.optJSONArray("recent_invoices"), "invoice_no", "vendor_name")
        )
    }

    override suspend fun fetchVendors(): List<OwnProcurementVendor> {
        val rows = JSONArray(callJson(VENDORS_RPC, JSONObject()))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("id").trim()
                val name = row.optString("legal_name").trim()
                if (id.isBlank() || name.isBlank()) continue
                add(OwnProcurementVendor(
                    id = id,
                    vendorCode = row.optString("vendor_code"),
                    legalName = name,
                    displayName = row.optString("display_name"),
                    contactName = row.optString("contact_name"),
                    phone = row.optString("phone"),
                    email = row.optString("email"),
                    address = row.optString("address"),
                    paymentTermsDays = row.optInt("payment_terms_days"),
                    minimumOrderValue = decimal(row, "minimum_order_value"),
                    leadTimeDays = row.optInt("lead_time_days"),
                    status = row.optString("status")
                ))
            }
        }
    }

    override suspend fun transitionVendor(id: String, targetStatus: String, reason: String): String =
        callScalar(TRANSITION_VENDOR_RPC, JSONObject()
            .put("p_vendor_id", id)
            .put("p_target_status", targetStatus)
            .put("p_reason", reason.trim()))

    override suspend fun saveVendor(vendor: OwnProcurementVendorDraft): String =
        callScalar(SAVE_VENDOR_RPC, JSONObject()
            .put("p_vendor_id", vendor.id)
            .put("p_legal_name", vendor.legalName.trim())
            .put("p_display_name", vendor.displayName.trim())
            .put("p_contact_name", vendor.contactName.trim())
            .put("p_phone", vendor.phone.trim())
            .put("p_email", vendor.email.trim())
            .put("p_address", vendor.address.trim())
            .put("p_payment_terms_days", vendor.paymentTermsDays)
            .put("p_minimum_order_value", vendor.minimumOrderValue)
            .put("p_lead_time_days", vendor.leadTimeDays)
            .put("p_notes", vendor.notes.trim()))

    override suspend fun createRequisition(input: OwnProcurementRequisitionInput): String {
        require(input.lines.isNotEmpty() && input.lines.size <= 100)
        val items = JSONArray().apply { input.lines.forEach { put(JSONObject()
            .put("product_id", it.productId).put("quantity", it.quantity).put("note", it.note)) } }
        return callScalar(REQUISITION_RPC, JSONObject()
            .put("p_items", items).put("p_reason", input.reason.trim())
            .put("p_priority", input.priority).put("p_required_by", input.requiredBy))
    }

    override suspend fun reviewRequisition(
        id: String, approved: Boolean, approvedLines: List<OwnProcurementLineInput>, note: String
    ) {
        val items = JSONArray().apply { approvedLines.forEach { put(JSONObject()
            .put("product_id", it.productId).put("quantity", it.quantity)) } }
        callJson(REVIEW_REQUISITION_RPC, JSONObject()
            .put("p_requisition_id", id)
            .put("p_decision", if (approved) "approved" else "rejected")
            .put("p_items", items).put("p_note", note.trim()))
    }

    override suspend fun issuePurchaseOrder(input: OwnProcurementOrderInput): String {
        require(input.lines.isNotEmpty() && input.lines.size <= 100)
        val items = JSONArray().apply { input.lines.forEach { line ->
            require(line.unitCost != null) { "প্রতিটি পণ্যের একক ক্রয়মূল্য দিতে হবে।" }
            put(JSONObject().put("product_id", line.productId)
                .put("quantity", line.quantity).put("unit_cost", line.unitCost))
        } }
        return callScalar(ISSUE_PO_RPC, JSONObject()
            .put("p_requisition_id", input.requisitionId).put("p_vendor_id", input.vendorId)
            .put("p_items", items).put("p_warehouse_id", input.warehouseId).put("p_expected_at", input.expectedAt)
            .put("p_freight_cost", input.freightCost).put("p_handling_cost", input.handlingCost)
            .put("p_other_cost", input.otherCost).put("p_notes", input.notes.trim()))
    }

    override suspend fun receivePurchaseOrder(
        id: String, lines: List<OwnProcurementReceiptLineInput>, deliveryReference: String, note: String
    ): String {
        require(lines.isNotEmpty())
        val items = JSONArray().apply { lines.forEach { put(JSONObject()
            .put("purchase_order_item_id", it.purchaseOrderItemId)
            .put("received_quantity", it.receivedQuantity)) } }
        return callScalar(RECEIVE_PO_RPC, JSONObject().put("p_purchase_order_id", id)
            .put("p_items", items).put("p_supplier_delivery_ref", deliveryReference.trim())
            .put("p_note", note.trim()))
    }

    override suspend fun inspectReceipt(
        id: String, lines: List<OwnProcurementInspectionLineInput>, binId: String?, note: String
    ) {
        require(lines.isNotEmpty())
        val items = JSONArray().apply { lines.forEach { put(JSONObject()
            .put("receipt_item_id", it.receiptItemId)
            .put("accepted_quantity", it.acceptedQuantity)
            .put("rejected_quantity", it.rejectedQuantity)
            .put("sample_size", it.sampleSize)
            .put("checklist", JSONArray().apply { it.checklist.forEach { check -> put(JSONObject()
                .put("check_id", check.checkId).put("label", check.label)
                .put("result", check.result).put("note", check.note.trim())) } })
            .put("note", it.note.trim())) } }
        callJson(INSPECT_RECEIPT_RPC, JSONObject()
            .put("p_goods_receipt_id", id).put("p_items", items)
            .put("p_bin_id", binId ?: JSONObject.NULL).put("p_note", note.trim()))
    }

    override suspend fun registerSupplierInvoice(input: OwnSupplierInvoiceInput): String {
        require(input.lines.isNotEmpty() && input.lines.size <= 100)
        val items = JSONArray().apply { input.lines.forEach { put(JSONObject()
            .put("purchase_order_item_id", it.purchaseOrderItemId)
            .put("product_id", it.productId).put("quantity", it.quantity)
            .put("unit_cost", it.unitCost)) } }
        return callScalar(REGISTER_INVOICE_RPC, JSONObject()
            .put("p_vendor_id", input.vendorId).put("p_purchase_order_id", input.purchaseOrderId)
            .put("p_invoice_no", input.invoiceNumber.trim()).put("p_invoice_date", input.invoiceDate)
            .put("p_due_date", input.dueDate).put("p_freight_cost", input.freightCost)
            .put("p_tax_amount", input.taxAmount).put("p_items", items)
            .put("p_vendor_reference", input.vendorReference.trim()).put("p_note", input.note.trim()))
    }

    override suspend fun createRfq(input: OwnProcurementRfqDraft): String {
        require(input.requisitionId.isNotBlank() && input.vendorIds.isNotEmpty())
        val vendors = JSONArray().apply { input.vendorIds.distinct().forEach { put(it) } }
        return callScalar(CREATE_RFQ_RPC, JSONObject()
            .put("p_requisition_id", input.requisitionId).put("p_vendor_ids", vendors)
            .put("p_response_due_at", input.responseDueAt).put("p_notes", input.notes.trim()))
    }

    override suspend fun recordQuotation(input: OwnVendorQuotationInput): String {
        require(input.lines.isNotEmpty() && input.lines.size <= 100)
        val items = JSONArray().apply { input.lines.forEach { put(JSONObject()
            .put("requisition_item_id", it.requisitionItemId)
            .put("quantity", it.quantity).put("unit_cost", it.unitCost)) } }
        return callScalar(RECORD_QUOTATION_RPC, JSONObject()
            .put("p_rfq_id", input.rfqId).put("p_vendor_id", input.vendorId)
            .put("p_quotation_no", input.quotationNumber.trim()).put("p_items", items)
            .put("p_valid_until", input.validUntil).put("p_delivery_days", input.deliveryDays)
            .put("p_payment_terms", input.paymentTerms.trim()).put("p_freight_cost", input.freightCost)
            .put("p_other_cost", input.otherCost).put("p_note", input.note.trim()))
    }

    override suspend fun compareQuotations(rfqId: String): List<OwnVendorQuotationSummary> {
        val rows = JSONArray(callJson(COMPARE_QUOTATIONS_RPC, JSONObject().put("p_rfq_id", rfqId)))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnVendorQuotationSummary(
                    id = id, quotationNumber = row.optString("quotation_no"),
                    vendorId = row.optString("vendor_id"), vendorName = row.optString("vendor_name"),
                    validUntil = row.optString("valid_until").takeIf(String::isNotBlank),
                    deliveryDays = row.optInt("delivery_days"), paymentTerms = row.optString("payment_terms"),
                    freightCost = decimal(row, "freight_cost"), otherCost = decimal(row, "other_cost"),
                    totalAmount = decimal(row, "total_amount"), status = row.optString("status")
                ))
            }
        }
    }

    override suspend fun awardQuotation(quotationId: String, warehouseId: String, notes: String): String =
        callScalar(AWARD_QUOTATION_RPC, JSONObject()
            .put("p_quotation_id", quotationId).put("p_warehouse_id", warehouseId)
            .put("p_notes", notes.trim()))

    override suspend fun reviewSupplierInvoice(invoiceId: String, approve: Boolean, reason: String) {
        callJson(REVIEW_INVOICE_RPC, JSONObject().put("p_invoice_id", invoiceId)
            .put("p_decision", if (approve) "approve" else "dispute").put("p_reason", reason.trim()))
    }

    override suspend fun recordSupplierInvoiceVariance(invoiceId: String, reason: String) {
        require(invoiceId.isNotBlank()) { "Invoice reference is required." }
        require(reason.isNotBlank()) { "A Finance reason is required to record an invoice variance." }
        callJson(REVIEW_INVOICE_RPC, JSONObject().put("p_invoice_id", invoiceId)
            .put("p_decision", "variance").put("p_reason", reason.trim()))
    }

    override suspend fun fetchPurchaseOrderDetail(id: String): OwnPurchaseOrderDetail {
        val row = JSONObject(callJson(PO_DETAIL_RPC, JSONObject().put("p_purchase_order_id", id)))
        val items = row.optJSONArray("items") ?: JSONArray()
        val lines = buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val reconciliation = item.optJSONObject("receipt_reconciliation") ?: JSONObject()
                add(OwnPurchaseOrderLine(
                    id = item.optString("id"), productId = item.optString("product_id"),
                    productTitle = item.optString("product_title_snapshot"),
                    orderedQuantity = item.optInt("ordered_quantity"),
                    receivedQuantity = item.optInt("received_quantity"),
                    outstandingQuantity = item.optInt("outstanding_quantity"),
                    unitCost = decimal(item, "unit_cost"),
                    acceptedQuantityTotal = reconciliation.optInt("accepted_quantity_total"),
                    rejectedQuantityTotal = reconciliation.optInt("rejected_quantity_total"),
                    postedQuantityTotal = reconciliation.optInt("posted_quantity_total"),
                    receiptLineCount = reconciliation.optInt("receipt_line_count"),
                    missingPostingLineCount = reconciliation.optInt("missing_posting_line_count"),
                    quantityMismatchLineCount = reconciliation.optInt("quantity_mismatch_line_count"),
                    sourceReceiptQuantityTotal = reconciliation.optInt("receipt_quantity_total"),
                    receivedQuantityDelta = reconciliation.optInt("received_quantity_delta"),
                    receivedQuantityMatches = reconciliation.optBoolean("received_quantity_matches", true)
                ))
            }
        }
        val sourceRfq = row.optJSONObject("source_rfq_reference")?.let { source ->
            val rfqId = source.optString("rfq_id").trim()
            val rfqNumber = source.optString("rfq_number").trim()
            val quotationId = source.optString("quotation_id").trim()
            if (rfqId.isBlank() || rfqNumber.isBlank() || quotationId.isBlank()) null else
                OwnPurchaseOrderSourceRfqReference(
                    rfqId = rfqId,
                    rfqNumber = rfqNumber,
                    quotationId = quotationId,
                    awardedAt = source.optString("awarded_at"),
                    awardedBy = source.optString("awarded_by")
                )
        }
        val sourceRequisition = row.optJSONObject("source_requisition_reference")?.let { source ->
            val requisitionId = source.optString("requisition_id").trim()
            val requisitionNumber = source.optString("requisition_number").trim()
            if (requisitionId.isBlank() || requisitionNumber.isBlank()) null else
                OwnPurchaseOrderSourceRequisitionReference(
                    requisitionId = requisitionId,
                    requisitionNumber = requisitionNumber,
                    status = source.optString("status"),
                    createdAt = source.optString("created_at")
                )
        }

        val deliveryAddressSnapshot = row.optJSONObject("delivery_address_snapshot")?.let { address ->
            val warehouseId = address.optString("warehouse_id").trim()
            val warehouseCode = address.optString("warehouse_code").trim()
            val warehouseName = address.optString("warehouse_name").trim()
            if (warehouseId.isBlank() || warehouseCode.isBlank() || warehouseName.isBlank()) null else
                OwnPurchaseOrderDeliveryAddressSnapshot(
                    warehouseId = warehouseId,
                    warehouseCode = warehouseCode,
                    warehouseName = warehouseName,
                    addressLine1 = address.optString("address_line1"),
                    addressLine2 = address.optString("address_line2"),
                    area = address.optString("area"),
                    city = address.optString("city"),
                    district = address.optString("district"),
                    postalCode = address.optString("postal_code"),
                    countryCode = address.optString("country_code"),
                    receivingContactName = address.optString("receiving_contact_name"),
                    receivingContactPhone = address.optString("receiving_contact_phone"),
                    warehouseVersion = address.optLong("warehouse_version"),
                    capturedAt = address.optString("captured_at")
                )
        }
        val receiptHistory = mapReceiptHistory(row.optJSONArray("receipt_history"))
        val receivedQuantitySummaryJson = row.optJSONObject("received_quantity_reconciliation_summary") ?: JSONObject()
        val receivedQuantitySummary = OwnPurchaseOrderReceivedQuantityReconciliationSummary(
            itemCount = receivedQuantitySummaryJson.optInt("item_count"),
            discrepantItemCount = receivedQuantitySummaryJson.optInt("discrepant_item_count"),
            storedReceivedQuantityTotal = receivedQuantitySummaryJson.optInt("stored_received_quantity_total"),
            sourceReceiptQuantityTotal = receivedQuantitySummaryJson.optInt("source_receipt_quantity_total"),
            netDeltaTotal = receivedQuantitySummaryJson.optInt("net_delta_total"),
            absoluteDeltaTotal = receivedQuantitySummaryJson.optInt("absolute_delta_total")
        )
        val provenanceJson = row.optJSONObject("inventory_provenance_summary") ?: JSONObject()
        val provenanceSummary = OwnPurchaseOrderInventoryProvenanceSummary(
            receiptLineCount = provenanceJson.optInt("receipt_line_count"),
            acceptedLineCount = provenanceJson.optInt("accepted_line_count"),
            postedLineCount = provenanceJson.optInt("posted_line_count"),
            missingPostingLineCount = provenanceJson.optInt("missing_posting_line_count"),
            quantityMismatchLineCount = provenanceJson.optInt("quantity_mismatch_line_count"),
            zeroAcceptedLineCount = provenanceJson.optInt("zero_accepted_line_count"),
            acceptedQuantityTotal = provenanceJson.optInt("accepted_quantity_total"),
            postedQuantityTotal = provenanceJson.optInt("posted_quantity_total")
        )
        return OwnPurchaseOrderDetail(
            id = row.optString("id"), purchaseOrderNumber = row.optString("po_no"),
            status = row.optString("status"), vendorId = row.optString("vendor_id"),
            vendorName = row.optString("vendor_name_snapshot"),
            subtotal = decimal(row, "subtotal"), freightCost = decimal(row, "freight_cost"),
            handlingCost = decimal(row, "handling_cost"), otherCost = decimal(row, "other_cost"),
            items = lines, sourceRfqReference = sourceRfq,
            sourceRequisitionReference = sourceRequisition,
            receiptHistory = receiptHistory,
            inventoryProvenanceSummary = provenanceSummary,
            receivedQuantityReconciliationSummary = receivedQuantitySummary,
            expectedAt = row.optString("expected_at").trim().takeIf(String::isNotBlank),
            deliveryAddressSnapshot = deliveryAddressSnapshot
        )
    }

    override suspend fun fetchPurchaseOrderReceiptHistoryPage(
        purchaseOrderId: String, beforeReceivedAt: String, beforeReceiptId: String, limit: Int
    ): OwnPurchaseOrderReceiptHistoryPage {
        require(purchaseOrderId.isNotBlank() && beforeReceivedAt.isNotBlank() && beforeReceiptId.isNotBlank())
        val safeLimit = limit.coerceIn(1, 100)
        val row = JSONObject(callJson(PO_RECEIPT_HISTORY_PAGE_RPC, JSONObject()
            .put("p_purchase_order_id", purchaseOrderId)
            .put("p_before_received_at", beforeReceivedAt)
            .put("p_before_receipt_id", beforeReceiptId)
            .put("p_limit", safeLimit)))
        return OwnPurchaseOrderReceiptHistoryPage(
            receipts = mapReceiptHistory(row.optJSONArray("receipts")),
            hasMore = row.optBoolean("has_more"),
            nextReceivedAt = row.optString("next_received_at").takeIf(String::isNotBlank),
            nextReceiptId = row.optString("next_receipt_id").takeIf(String::isNotBlank)
        )
    }

    override suspend fun fetchGoodsReceiptDetail(id: String): OwnGoodsReceiptDetail {
        val row = JSONObject(callJson(GRN_DETAIL_RPC, JSONObject().put("p_goods_receipt_id", id)))
        val items = row.optJSONArray("items") ?: JSONArray()
        val lines = buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val posting = if (item.isNull("inventory_posting")) null else item.optJSONObject("inventory_posting")
                add(OwnGoodsReceiptLine(
                    id = item.optString("id"), purchaseOrderItemId = item.optString("purchase_order_item_id"),
                    productId = item.optString("product_id"), productTitle = item.optString("product_title"),
                    receivedQuantity = item.optInt("received_quantity"),
                    acceptedQuantity = item.optInt("accepted_quantity"),
                    rejectedQuantity = item.optInt("rejected_quantity"),
                    inspectionStatus = item.optString("inspection_status"),
                    inspectionNote = item.optString("inspection_note"),
                    inspectionSampleSize = if (item.isNull("inspection_sample_size")) null else item.optInt("inspection_sample_size"),
                    inspectionSampleBasis = item.optString("inspection_sample_basis").takeIf(String::isNotBlank),
                    inspectionChecklist = (item.optJSONArray("inspection_checklist") ?: JSONArray()).let { checks ->
                        buildList {
                            for (index in 0 until checks.length()) {
                                val check = checks.optJSONObject(index) ?: continue
                                add(OwnProcurementInspectionCheck(
                                    checkId = check.optString("check_id"), label = check.optString("label"),
                                    result = check.optString("result"), note = check.optString("note")
                                ))
                            }
                        }
                    },
                    inspectedBy = item.optString("inspected_by"),
                    inspectedAt = item.optString("inspected_at"),
                    destinationBinId = item.optString("destination_bin_id").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    destinationBinName = item.optString("destination_bin_name"),
                    destinationBinCode = item.optString("destination_bin_code"),
                    destinationWarehouseName = item.optString("destination_warehouse_name"),
                    destinationWarehouseCode = item.optString("destination_warehouse_code"),
                    inventoryPosting = posting?.let { evidence ->
                        OwnGoodsReceiptInventoryPosting(
                            ledgerEntryId = evidence.optString("id"),
                            quantity = evidence.optInt("quantity"),
                            unitCost = decimalOrZero(evidence, "unit_cost"),
                            totalCost = if (evidence.isNull("total_cost")) null else decimalOrZero(evidence, "total_cost"),
                            vendorName = evidence.optString("vendor_name"),
                            invoiceReference = evidence.optString("invoice_ref"),
                            note = evidence.optString("note"),
                            createdBy = evidence.optString("created_by"),
                            createdAt = evidence.optString("created_at")
                        )
                    }
                ))
            }
        }
        val auditPageJson = row.optJSONObject("audit_events_page") ?: JSONObject()
        val auditEvents = mapGoodsReceiptAuditEvents(auditPageJson.optJSONArray("events") ?: row.optJSONArray("audit_events"))
        val summaryJson = row.optJSONObject("inventory_provenance_summary") ?: JSONObject()
        val summary = OwnGoodsReceiptInventoryProvenanceSummary(
            lineCount = summaryJson.optInt("line_count"),
            acceptedLineCount = summaryJson.optInt("accepted_line_count"),
            postedLineCount = summaryJson.optInt("posted_line_count"),
            missingPostingLineCount = summaryJson.optInt("missing_posting_line_count"),
            quantityMismatchLineCount = summaryJson.optInt("quantity_mismatch_line_count"),
            zeroAcceptedLineCount = summaryJson.optInt("zero_accepted_line_count"),
            acceptedQuantityTotal = summaryJson.optInt("accepted_quantity_total"),
            postedQuantityTotal = summaryJson.optInt("posted_quantity_total"),
            missingBinAllocationLineCount = summaryJson.optInt("missing_bin_allocation_line_count"),
            binAllocationQuantityMismatchLineCount = summaryJson.optInt("bin_allocation_quantity_mismatch_line_count"),
            binAllocationQuantityTotal = summaryJson.optInt("bin_allocation_quantity_total")
        )
        return OwnGoodsReceiptDetail(
            id = row.optString("id"), purchaseOrderId = row.optString("purchase_order_id"),
            sourceReplacementShipmentId = row.optString("source_replacement_shipment_id")
                .takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
            grnNumber = row.optString("grn_no"),
            status = row.optString("status"), items = lines,
            inventoryProvenanceSummary = summary,
            auditEvents = auditEvents,
            auditEventsHasMore = auditPageJson.optBoolean("has_more"),
            auditEventsNextCreatedAt = auditPageJson.optString("next_created_at").takeIf(String::isNotBlank),
            auditEventsNextId = auditPageJson.optString("next_id").takeIf(String::isNotBlank)
        )
    }

    override suspend fun fetchGoodsReceiptAuditPage(
        id: String, beforeCreatedAt: String?, beforeId: String?, limit: Int
    ): OwnGoodsReceiptAuditPage {
        require(id.isNotBlank() && ((beforeCreatedAt == null) == (beforeId == null)))
        val row = JSONObject(callJson(GRN_AUDIT_PAGE_RPC, JSONObject()
            .put("p_goods_receipt_id", id)
            .put("p_before_created_at", beforeCreatedAt ?: JSONObject.NULL)
            .put("p_before_id", beforeId ?: JSONObject.NULL)
            .put("p_limit", limit.coerceIn(1, 50))))
        return OwnGoodsReceiptAuditPage(
            events = mapGoodsReceiptAuditEvents(row.optJSONArray("events")),
            hasMore = row.optBoolean("has_more"),
            nextCreatedAt = row.optString("next_created_at").takeIf(String::isNotBlank),
            nextId = row.optString("next_id").takeIf(String::isNotBlank)
        )
    }

    private fun mapGoodsReceiptAuditEvents(rows: JSONArray?): List<OwnGoodsReceiptAuditEvent> {
        val auditRows = rows ?: JSONArray()
        return buildList {
            for (index in 0 until auditRows.length()) {
                val event = auditRows.optJSONObject(index) ?: continue
                val details = event.optJSONObject("details") ?: JSONObject()
                val lineRows = details.optJSONArray("inspection_lines") ?: JSONArray()
                val inspectionLines = buildList {
                    for (lineIndex in 0 until lineRows.length()) {
                        val line = lineRows.optJSONObject(lineIndex) ?: continue
                        val checks = line.optJSONArray("inspection_checklist") ?: JSONArray()
                        add(OwnGoodsReceiptInspectionTimelineLine(
                            receiptItemId = line.optString("receipt_item_id"), productTitle = line.optString("product_title"),
                            receivedQuantity = line.optInt("received_quantity"), acceptedQuantity = line.optInt("accepted_quantity"),
                            rejectedQuantity = line.optInt("rejected_quantity"), inspectionStatus = line.optString("inspection_status"),
                            sampleSize = if (line.isNull("inspection_sample_size")) null else line.optInt("inspection_sample_size"),
                            sampleBasis = line.optString("inspection_sample_basis").takeIf(String::isNotBlank),
                            checklist = buildList {
                                for (checkIndex in 0 until checks.length()) {
                                    val check = checks.optJSONObject(checkIndex) ?: continue
                                    add(OwnProcurementInspectionCheck(
                                        checkId = check.optString("check_id"), label = check.optString("label"),
                                        result = check.optString("result"), note = check.optString("note")
                                    ))
                                }
                            },
                            note = line.optString("inspection_note")
                        ))
                    }
                }
                add(OwnGoodsReceiptAuditEvent(
                    id = event.optString("id"), action = event.optString("action"), actorId = event.optString("actor_id"),
                    occurredAt = event.optString("occurred_at"), note = event.optString("note"), inspectionLines = inspectionLines
                ))
            }
        }
    }

    override suspend fun fetchRequisitionDetail(id: String): OwnPurchaseRequisitionDetail {
        val row = JSONObject(callJson(REQUISITION_DETAIL_RPC, JSONObject().put("p_requisition_id", id)))
        val items = row.optJSONArray("items") ?: JSONArray()
        val lines = buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                add(OwnPurchaseRequisitionLine(
                    id = item.optString("id"), productId = item.optString("product_id"),
                    productTitle = item.optString("product_title"),
                    requestedQuantity = item.optInt("requested_quantity"),
                    approvedQuantity = if (item.isNull("approved_quantity")) null else item.optInt("approved_quantity")
                ))
            }
        }
        val timelineRows = row.optJSONArray("decision_timeline") ?: JSONArray()
        val timeline = buildList {
            for (i in 0 until timelineRows.length()) {
                val event = timelineRows.optJSONObject(i) ?: continue
                add(OwnRequisitionTimelineEvent(
                    eventId = event.optString("event_id"),
                    eventType = event.optString("event_type"),
                    actorId = event.optString("actor_id"),
                    occurredAt = event.optString("occurred_at"),
                    note = event.optString("note"),
                    referenceId = event.optString("reference_id").takeIf(String::isNotBlank),
                    referenceNumber = event.optString("reference_number")
                ))
            }
        }
        return OwnPurchaseRequisitionDetail(
            id = row.optString("id"), requisitionNumber = row.optString("requisition_no"),
            status = row.optString("status"), reason = row.optString("reason"),
            items = lines, decisionTimeline = timeline
        )
    }

    override suspend fun fetchRequisitionTimelinePage(
        requisitionId: String, beforeOccurredAt: String?, beforeEventId: String?, limit: Int
    ): OwnRequisitionTimelinePage {
        require(requisitionId.isNotBlank() && limit in 1..100)
        require((beforeOccurredAt == null) == (beforeEventId == null))
        val payload = JSONObject(callJson(REQUISITION_TIMELINE_PAGE_RPC, JSONObject()
            .put("p_requisition_id", requisitionId)
            .put("p_before_occurred_at", beforeOccurredAt ?: JSONObject.NULL)
            .put("p_before_event_id", beforeEventId ?: JSONObject.NULL)
            .put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        val events = buildList {
            for (index in 0 until rows.length()) {
                val event = rows.optJSONObject(index) ?: continue
                val eventId = event.optString("event_id").trim()
                val type = event.optString("event_type").trim()
                if (eventId.isBlank() || type.isBlank()) continue
                add(OwnRequisitionTimelineEvent(
                    eventId = eventId, eventType = type,
                    actorId = event.optString("actor_id"),
                    occurredAt = event.optString("occurred_at"),
                    note = event.optString("note"),
                    referenceId = event.optString("reference_id").takeIf(String::isNotBlank),
                    referenceNumber = event.optString("reference_number")
                ))
            }
        }.sortedWith(compareBy<OwnRequisitionTimelineEvent> { it.occurredAt }.thenBy { it.eventId })
        return OwnRequisitionTimelinePage(
            events = events, hasMore = payload.optBoolean("has_more"),
            nextOccurredAt = payload.optString("next_occurred_at").takeIf(String::isNotBlank),
            nextEventId = payload.optString("next_event_id").takeIf(String::isNotBlank)
        )
    }

    override suspend fun fetchSupplierInvoiceDetail(id: String): OwnSupplierInvoiceDetail {
        val row = JSONObject(callJson(INVOICE_DETAIL_RPC, JSONObject().put("p_invoice_id", id)))
        val items = row.optJSONArray("items") ?: JSONArray()
        val lines = buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                add(OwnSupplierInvoiceLine(
                    id = item.optString("id"), productId = item.optString("product_id"),
                    productTitle = item.optString("product_title"),
                    purchaseOrderItemId = item.optString("purchase_order_item_id").takeIf(String::isNotBlank),
                    quantity = item.optInt("invoiced_quantity"),
                    unitCost = decimal(item, "unit_cost"), lineTotal = decimal(item, "line_total")
                ))
            }
        }
        return OwnSupplierInvoiceDetail(
            id = row.optString("id"), invoiceNumber = row.optString("invoice_no"),
            vendorName = row.optString("vendor_name"), status = row.optString("status"),
            totalAmount = decimal(row, "total_amount"), items = lines,
            matchEvidence = fetchSupplierInvoiceMatchEvidence(id)
        )
    }

    override suspend fun fetchSupplierInvoiceMatchEvidence(id: String): List<OwnSupplierInvoiceMatchLine> {
        val row = JSONObject(callJson(INVOICE_MATCH_EVIDENCE_RPC, JSONObject().put("p_invoice_id", id)))
        val rows = row.optJSONArray("lines") ?: JSONArray()
        return buildList {
            for (i in 0 until rows.length()) {
                val item = rows.optJSONObject(i) ?: continue
                val receiptRows = item.optJSONArray("receipts") ?: JSONArray()
                val receipts = buildList {
                    for (j in 0 until receiptRows.length()) {
                        val receipt = receiptRows.optJSONObject(j) ?: continue
                        add(OwnSupplierInvoiceReceiptEvidence(
                            goodsReceiptId = receipt.optString("goods_receipt_id"),
                            goodsReceiptNumber = receipt.optString("grn_no"),
                            receivedQuantity = receipt.optInt("received_quantity"),
                            acceptedQuantity = receipt.optInt("accepted_quantity"),
                            inspectionStatus = receipt.optString("inspection_status")
                        ))
                    }
                }
                add(OwnSupplierInvoiceMatchLine(
                    invoiceLineId = item.optString("invoice_line_id"),
                    purchaseOrderItemId = item.optString("purchase_order_item_id").takeIf(String::isNotBlank),
                    productTitle = item.optString("product_title"),
                    invoiceQuantity = item.optInt("invoice_quantity"),
                    orderedQuantity = if (item.isNull("po_quantity")) null else item.optInt("po_quantity"),
                    acceptedQuantity = item.optInt("accepted_quantity"),
                    invoiceUnitCost = decimal(item, "invoice_unit_cost"),
                    purchaseOrderUnitCost = if (item.isNull("po_unit_cost")) null else decimal(item, "po_unit_cost"),
                    state = item.optString("state"),
                    receipts = receipts
                ))
            }
        }
    }

    override suspend fun fetchRfqDetail(id: String): OwnPurchaseRfqDetail {
        val row = JSONObject(callJson(RFQ_DETAIL_RPC, JSONObject().put("p_rfq_id", id)))
        val vendorRows = row.optJSONArray("vendors") ?: JSONArray()
        val vendors = buildList {
            for (i in 0 until vendorRows.length()) {
                val vendor = vendorRows.optJSONObject(i) ?: continue
                add(OwnPurchaseRfqVendor(
                    id = vendor.optString("id"), vendorCode = vendor.optString("vendor_code"),
                    legalName = vendor.optString("legal_name"), responseStatus = vendor.optString("response_status")
                ))
            }
        }
        val awardContextRows = row.optJSONArray("quotation_award_context") ?: JSONArray()
        val awardContexts = buildList {
            for (i in 0 until awardContextRows.length()) {
                val context = awardContextRows.optJSONObject(i) ?: continue
                val quotationId = context.optString("quotation_id").trim()
                if (quotationId.isBlank()) continue
                add(OwnQuotationAwardContext(
                    quotationId = quotationId,
                    vendorId = context.optString("vendor_id"),
                    vendorStatusAtAward = context.optString("vendor_status_at_award"),
                    rejectionReason = context.optString("rejection_reason"),
                    awardedQuotationId = context.optString("awarded_quotation_id"),
                    createdAt = context.optString("created_at")
                ))
            }
        }
        val awardSummaryJson = row.optJSONObject("quotation_award_summary")
        val awardSummary = awardSummaryJson?.let { summary ->
            val quotationId = summary.optString("quotation_id").trim()
            val purchaseOrderId = summary.optString("purchase_order_id").trim()
            if (quotationId.isBlank() || purchaseOrderId.isBlank()) null else OwnQuotationAwardSummary(
                quotationId = quotationId,
                purchaseOrderId = purchaseOrderId,
                purchaseOrderNumber = summary.optString("purchase_order_no"),
                vendorId = summary.optString("vendor_id"),
                vendorNameSnapshot = summary.optString("vendor_name_snapshot"),
                vendorStatusAtAward = summary.optString("vendor_status_at_award"),
                actorId = summary.optString("actor_id"),
                awardedAt = summary.optString("awarded_at")
            )
        }
        val itemRows = row.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemRows.length()) {
                val item = itemRows.optJSONObject(i) ?: continue
                add(OwnPurchaseRfqLine(
                    requisitionItemId = item.optString("id"), productId = item.optString("product_id"),
                    productTitle = item.optString("product_title"),
                    requestedQuantity = item.optInt("requested_quantity"),
                    approvedQuantity = item.optInt("approved_quantity")
                ))
            }
        }
        return OwnPurchaseRfqDetail(
            id = row.optString("id"), rfqNumber = row.optString("rfq_no"),
            requisitionId = row.optString("requisition_id"), status = row.optString("status"),
            vendors = vendors, items = items, quotationAwardContexts = awardContexts,
            quotationAwardSummary = awardSummary
        )
    }

    override suspend fun fetchSupplierPayables(status: String, offset: Int, limit: Int): List<OwnSupplierPayable> {
        require(status in setOf("all", "open", "partially_paid", "paid", "credited", "void"))
        require(offset >= 0 && limit in 1..100)
        val payload = JSONObject(callJson(PAYABLES_RPC, JSONObject()
            .put("p_status", status).put("p_offset", offset).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnSupplierPayable(
                    id = id, invoiceId = row.optString("invoice_id"),
                    vendorId = row.optString("vendor_id"),
                    vendorName = row.optString("vendor_name_snapshot"),
                    invoiceNumber = row.optString("invoice_number_snapshot"),
                    amount = decimal(row, "amount"), paidAmount = decimal(row, "paid_amount"),
                    outstandingAmount = decimal(row, "outstanding_amount"),
                    creditNoteAmount = decimal(row, "credit_note_amount"),
                    dueDate = row.optString("due_date").takeIf(String::isNotBlank),
                    status = row.optString("status"), overdueDays = row.optInt("overdue_days"),
                    createdAt = row.optString("created_at")
                ))
            }
        }
    }

    override suspend fun fetchSupplierPayableEventPage(
        payableId: String, beforeCreatedAt: String?, beforeId: String?, limit: Int
    ): OwnSupplierPayableEventPage {
        require(payableId.isNotBlank() && limit in 1..100)
        require((beforeCreatedAt == null) == (beforeId == null))
        val payload = JSONObject(callJson(PAYABLE_EVENTS_PAGE_RPC, JSONObject()
            .put("p_payable_id", payableId)
            .put("p_before_created_at", beforeCreatedAt ?: JSONObject.NULL)
            .put("p_before_id", beforeId ?: JSONObject.NULL)
            .put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        val events = buildList {
            for (index in 0 until rows.length()) {
                val event = rows.optJSONObject(index) ?: continue
                val id = event.optString("id").trim()
                val type = event.optString("event_type").trim()
                if (id.isBlank() || type.isBlank()) continue
                add(OwnSupplierPayableEvent(
                    id = id, eventType = type, amount = decimal(event, "amount"),
                    reference = event.optString("reference"), reason = event.optString("reason"),
                    actorId = event.optString("actor_id"), createdAt = event.optString("created_at"),
                    requestId = event.optString("request_id"), paymentChannel = event.optString("payment_channel"),
                    externalReference = event.optString("external_reference")
                ))
            }
        }
        return OwnSupplierPayableEventPage(
            events = events, hasMore = payload.optBoolean("has_more"),
            nextCreatedAt = payload.optString("next_created_at").takeIf(String::isNotBlank),
            nextId = payload.optString("next_id").takeIf(String::isNotBlank)
        )
    }

    override suspend fun recordSupplierPayablePayment(input: OwnSupplierPayablePaymentInput): String {
        require(input.requestId.isNotBlank() && input.payableId.isNotBlank())
        require(input.amount > BigDecimal.ZERO && input.amount.scale() <= 2)
        require(input.expectedPaidAmount >= BigDecimal.ZERO)
        require(input.expectedUpdatedAt.isNotBlank() && input.reason.isNotBlank())
        require(input.paymentChannel in setOf("cash", "bank", "mobile_wallet", "card", "other"))
        return callScalar(RECORD_PAYABLE_PAYMENT_RPC, JSONObject()
            .put("p_request_id", input.requestId)
            .put("p_payable_id", input.payableId)
            .put("p_amount", input.amount)
            .put("p_payment_channel", input.paymentChannel)
            .put("p_expected_paid_amount", input.expectedPaidAmount)
            .put("p_expected_updated_at", input.expectedUpdatedAt)
            .put("p_external_reference", input.externalReference.trim())
            .put("p_reason", input.reason.trim()))
    }

    override suspend fun fetchSupplierDiscrepancyPage(
        offset: Int, limit: Int
    ): OwnSupplierDiscrepancyPage {
        require(offset >= 0 && limit in 1..100)
        val payload = JSONObject(callJson(SUPPLIER_DISCREPANCY_PAGE_RPC, JSONObject()
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        val mapped = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val sourceId = row.optString("source_id").trim()
                val lineId = row.optString("line_id").trim()
                if (sourceId.isBlank() || lineId.isBlank()) continue
                val checks = row.optJSONArray("inspection_checklist") ?: JSONArray()
                val receiptRows = row.optJSONArray("receipt_evidence") ?: JSONArray()
                val checkItems = buildList {
                    for (checkIndex in 0 until checks.length()) {
                        val check = checks.optJSONObject(checkIndex) ?: continue
                        add(OwnProcurementInspectionCheck(
                            checkId = check.optString("check_id"), label = check.optString("label"),
                            result = check.optString("result"), note = check.optString("note")
                        ))
                    }
                }
                val receiptEvidence = buildList {
                    for (receiptIndex in 0 until receiptRows.length()) {
                        val receipt = receiptRows.optJSONObject(receiptIndex) ?: continue
                        add(OwnSupplierDiscrepancyReceiptEvidence(
                            goodsReceiptId = receipt.optString("goods_receipt_id"),
                            goodsReceiptNumber = receipt.optString("goods_receipt_number"),
                            goodsReceiptItemId = receipt.optString("goods_receipt_item_id"),
                            receivedQuantity = receipt.optInt("received_quantity"),
                            acceptedQuantity = receipt.optInt("accepted_quantity"),
                            rejectedQuantity = receipt.optInt("rejected_quantity"),
                            inspectionStatus = receipt.optString("inspection_status")
                        ))
                    }
                }
                add(OwnSupplierDiscrepancyRow(
                    kind = row.optString("kind"),
                    sourceId = sourceId,
                    lineId = lineId,
                    sourceReference = row.optString("source_reference"),
                    vendorName = row.optString("vendor_name"),
                    purchaseOrderId = row.optString("purchase_order_id"),
                    purchaseOrderNumber = row.optString("purchase_order_number"),
                    goodsReceiptId = row.optString("goods_receipt_id").takeIf { it.isNotBlank() && it != "null" },
                    goodsReceiptNumber = row.optString("goods_receipt_number").takeIf { it.isNotBlank() && it != "null" },
                    supplierInvoiceId = row.optString("supplier_invoice_id").takeIf { it.isNotBlank() && it != "null" },
                    supplierInvoiceNumber = row.optString("supplier_invoice_number").takeIf { it.isNotBlank() && it != "null" },
                    invoiceStatus = row.optString("invoice_status"),
                    productId = row.optString("product_id"),
                    productTitle = row.optString("product_title"),
                    receivedQuantity = row.optInt("received_quantity"),
                    acceptedQuantity = row.optInt("accepted_quantity"),
                    rejectedQuantity = row.optInt("rejected_quantity"),
                    invoiceQuantity = if (row.isNull("invoice_quantity")) null else row.optInt("invoice_quantity"),
                    orderedQuantity = if (row.isNull("ordered_quantity")) null else row.optInt("ordered_quantity"),
                    invoiceUnitCost = if (row.isNull("invoice_unit_cost")) null else decimal(row, "invoice_unit_cost"),
                    purchaseOrderUnitCost = if (row.isNull("purchase_order_unit_cost")) null else decimal(row, "purchase_order_unit_cost"),
                    discrepancyCode = row.optString("discrepancy_code"),
                    inspectionStatus = row.optString("inspection_status"),
                    inspectionNote = row.optString("inspection_note"),
                    inspectionSampleSize = if (row.isNull("inspection_sample_size")) null else row.optInt("inspection_sample_size"),
                    inspectionSampleBasis = row.optString("inspection_sample_basis")
                        .takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    inspectionChecklist = checkItems,
                    receiptEvidence = receiptEvidence,
                    occurredAt = row.optString("occurred_at")
                ))
            }
        }
        return OwnSupplierDiscrepancyPage(
            rows = mapped,
            totalCount = payload.optInt("total_count"),
            hasMore = payload.optBoolean("has_more"),
            nextOffset = payload.optInt("next_offset", offset + mapped.size)
        )
    }

    override suspend fun recordSupplierPayableCreditNote(input: OwnSupplierPayableCreditNoteInput): String {
        require(input.requestId.isNotBlank() && input.payableId.isNotBlank())
        require(input.amount > BigDecimal.ZERO && input.amount.scale() <= 2)
        require(input.creditNoteReference.isNotBlank() && input.creditNoteReference.length <= 200)
        require(input.expectedCreditNoteAmount >= BigDecimal.ZERO && input.expectedUpdatedAt.isNotBlank())
        require(input.reason.trim().length in 3..2000)
        return callScalar(RECORD_PAYABLE_CREDIT_NOTE_RPC, JSONObject()
            .put("p_request_id", input.requestId)
            .put("p_payable_id", input.payableId)
            .put("p_amount", input.amount)
            .put("p_credit_note_reference", input.creditNoteReference.trim())
            .put("p_expected_credit_note_amount", input.expectedCreditNoteAmount)
            .put("p_expected_updated_at", input.expectedUpdatedAt)
            .put("p_reason", input.reason.trim()))
    }

    override suspend fun fetchSupplierClaims(offset: Int, limit: Int): OwnSupplierClaimPage {
        require(offset >= 0 && limit in 1..100)
        val payload = JSONObject(callJson(SUPPLIER_CLAIMS_RPC, JSONObject()
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        val claims = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                if (row.optString("id").isBlank()) continue
                add(mapSupplierClaim(row))
            }
        }
        return OwnSupplierClaimPage(
            claims = claims,
            totalCount = payload.optInt("total_count"),
            hasMore = payload.optBoolean("has_more"),
            nextOffset = payload.optInt("next_offset", offset + claims.size)
        )
    }

    override suspend fun fetchSupplierClaimDetail(id: String): OwnSupplierClaimDetail {
        require(id.isNotBlank()) { "Supplier claim ID is required." }
        val row = JSONObject(callJson(SUPPLIER_CLAIM_DETAIL_RPC, JSONObject().put("p_claim_id", id)))
        val claim = mapSupplierClaim(row)
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(index) ?: continue
                val eventId = event.optString("id").trim()
                if (eventId.isBlank()) continue
                add(OwnSupplierClaimEvent(
                    id = eventId,
                    eventType = event.optString("event_type"),
                    previousStatus = event.optString("previous_status"),
                    nextStatus = event.optString("next_status"),
                    reason = event.optString("reason"),
                    supplierReference = event.optString("supplier_reference"),
                    supplierResponse = event.optString("supplier_response"),
                    actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at")
                ))
            }
        }
        return OwnSupplierClaimDetail(claim, events, row.optBoolean("events_has_more"))
    }

    override suspend fun createSupplierClaim(sourceType: String, sourceLineId: String, reason: String): String {
        require(sourceType in setOf("goods_receipt_item", "supplier_invoice_item"))
        require(sourceLineId.isNotBlank() && reason.trim().length in 3..2000)
        return callScalar(CREATE_SUPPLIER_CLAIM_RPC, JSONObject()
            .put("p_source_type", sourceType)
            .put("p_source_line_id", sourceLineId)
            .put("p_reason", reason.trim()))
    }

    override suspend fun transitionSupplierClaim(input: OwnSupplierClaimTransitionInput): String {
        require(input.claimId.isNotBlank() && input.expectedUpdatedAt.isNotBlank())
        require(input.targetStatus in setOf("acknowledged", "disputed", "accepted", "rejected", "closed"))
        require(input.reason.trim().length in 3..2000)
        require(input.supplierReference.length <= 200 && input.supplierResponse.length <= 2000)
        return callScalar(TRANSITION_SUPPLIER_CLAIM_RPC, JSONObject()
            .put("p_claim_id", input.claimId)
            .put("p_target_status", input.targetStatus)
            .put("p_supplier_reference", input.supplierReference.trim())
            .put("p_supplier_response", input.supplierResponse.trim())
            .put("p_reason", input.reason.trim())
            .put("p_expected_updated_at", input.expectedUpdatedAt))
    }

    override suspend fun fetchSupplierDebitNotes(offset: Int, limit: Int): OwnSupplierDebitNotePage {
        require(offset >= 0 && limit in 1..100)
        val payload = JSONObject(callJson(SUPPLIER_DEBIT_NOTES_RPC, JSONObject()
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        val notes = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                if (row.optString("id").isBlank()) continue
                add(mapSupplierDebitNote(row))
            }
        }
        return OwnSupplierDebitNotePage(
            notes = notes,
            totalCount = payload.optInt("total_count"),
            hasMore = payload.optBoolean("has_more"),
            nextOffset = payload.optInt("next_offset", offset + notes.size)
        )
    }

    override suspend fun fetchSupplierDebitNoteDetail(id: String): OwnSupplierDebitNoteDetail {
        require(id.isNotBlank()) { "Supplier debit note ID is required." }
        val row = JSONObject(callJson(SUPPLIER_DEBIT_NOTE_DETAIL_RPC, JSONObject().put("p_debit_note_id", id)))
        val note = mapSupplierDebitNote(row)
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(index) ?: continue
                val eventId = event.optString("id").trim()
                if (eventId.isBlank()) continue
                add(OwnSupplierDebitNoteEvent(
                    id = eventId,
                    eventType = event.optString("event_type"),
                    previousStatus = event.optString("previous_status"),
                    nextStatus = event.optString("next_status"),
                    reason = event.optString("reason"),
                    supplierReference = event.optString("supplier_reference"),
                    supplierResponse = event.optString("supplier_response"),
                    actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at")
                ))
            }
        }
        return OwnSupplierDebitNoteDetail(note, events, row.optBoolean("events_has_more"))
    }

    override suspend fun createSupplierDebitNote(input: OwnSupplierDebitNoteCreateInput): String {
        require(input.claimId.isNotBlank() && input.amount > BigDecimal.ZERO && input.amount.scale() <= 2)
        require(input.documentReference.trim().length in 1..200)
        require(input.reason.trim().length in 3..2000 && input.expectedClaimUpdatedAt.isNotBlank())
        return callScalar(CREATE_SUPPLIER_DEBIT_NOTE_RPC, JSONObject()
            .put("p_claim_id", input.claimId)
            .put("p_amount", input.amount)
            .put("p_document_reference", input.documentReference.trim())
            .put("p_reason", input.reason.trim())
            .put("p_expected_claim_updated_at", input.expectedClaimUpdatedAt))
    }

    override suspend fun transitionSupplierDebitNote(input: OwnSupplierDebitNoteTransitionInput): String {
        require(input.debitNoteId.isNotBlank() && input.expectedUpdatedAt.isNotBlank())
        require(input.targetStatus in setOf("acknowledged", "disputed", "accepted", "rejected", "closed"))
        require(input.reason.trim().length in 3..2000)
        require(input.supplierReference.length <= 200 && input.supplierResponse.length <= 2000)
        return callScalar(TRANSITION_SUPPLIER_DEBIT_NOTE_RPC, JSONObject()
            .put("p_debit_note_id", input.debitNoteId)
            .put("p_target_status", input.targetStatus)
            .put("p_supplier_reference", input.supplierReference.trim())
            .put("p_supplier_response", input.supplierResponse.trim())
            .put("p_reason", input.reason.trim())
            .put("p_expected_updated_at", input.expectedUpdatedAt))
    }

    override suspend fun reconcileSupplierDebitNote(input: OwnSupplierDebitNoteReconcileInput): String {
        require(input.debitNoteId.isNotBlank() && input.payableId.isNotBlank())
        require(input.supplierCreditNoteReference.trim().length in 1..200)
        require(input.expectedPayableCreditNoteAmount >= BigDecimal.ZERO)
        require(input.expectedPayableUpdatedAt.isNotBlank() && input.expectedDebitNoteUpdatedAt.isNotBlank())
        require(input.reason.trim().length in 3..2000)
        return callScalar(RECONCILE_SUPPLIER_DEBIT_NOTE_RPC, JSONObject()
            .put("p_debit_note_id", input.debitNoteId)
            .put("p_payable_id", input.payableId)
            .put("p_supplier_credit_note_reference", input.supplierCreditNoteReference.trim())
            .put("p_expected_payable_credit_note_amount", input.expectedPayableCreditNoteAmount)
            .put("p_expected_payable_updated_at", input.expectedPayableUpdatedAt)
            .put("p_expected_debit_note_updated_at", input.expectedDebitNoteUpdatedAt)
            .put("p_reason", input.reason.trim()))
    }

    override suspend fun fetchSupplierReturnCases(offset: Int, limit: Int): OwnSupplierReturnCasePage {
        require(offset >= 0 && limit in 1..100)
        val payload = JSONObject(callJson(SUPPLIER_RETURN_CASES_RPC, JSONObject()
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        val cases = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                if (row.optString("id").isBlank()) continue
                add(mapSupplierReturnCase(row))
            }
        }
        return OwnSupplierReturnCasePage(
            cases = cases,
            totalCount = payload.optInt("total_count"),
            hasMore = payload.optBoolean("has_more"),
            nextOffset = payload.optInt("next_offset", offset + cases.size)
        )
    }

    override suspend fun fetchSupplierReturnCaseDetail(id: String): OwnSupplierReturnCaseDetail {
        require(id.isNotBlank()) { "Supplier return case ID is required." }
        val row = JSONObject(callJson(SUPPLIER_RETURN_CASE_DETAIL_RPC, JSONObject().put("p_return_case_id", id)))
        val returnCase = mapSupplierReturnCase(row)
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(index) ?: continue
                val eventId = event.optString("id").trim()
                if (eventId.isBlank()) continue
                add(OwnSupplierReturnCaseEvent(
                    id = eventId,
                    eventType = event.optString("event_type"),
                    previousStatus = event.optString("previous_status"),
                    nextStatus = event.optString("next_status"),
                    reason = event.optString("reason"),
                    supplierReference = event.optString("supplier_reference"),
                    supplierResponse = event.optString("supplier_response"),
                    actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at")
                ))
            }
        }
        return OwnSupplierReturnCaseDetail(returnCase, events, row.optBoolean("events_has_more"))
    }

    override suspend fun createSupplierReturnCase(input: OwnSupplierReturnCaseCreateInput): String {
        require(input.claimId.isNotBlank() && input.returnQuantity > 0 && input.custodyBinId.isNotBlank())
        require(input.custodyNote.trim().length in 3..2000)
        require(input.reason.trim().length in 3..2000 && input.expectedClaimUpdatedAt.isNotBlank())
        return callScalar(CREATE_SUPPLIER_RETURN_CASE_RPC, JSONObject()
            .put("p_claim_id", input.claimId)
            .put("p_return_quantity", input.returnQuantity)
            .put("p_custody_bin_id", input.custodyBinId)
            .put("p_custody_note", input.custodyNote.trim())
            .put("p_reason", input.reason.trim())
            .put("p_expected_claim_updated_at", input.expectedClaimUpdatedAt))
    }

    override suspend fun transitionSupplierReturnCase(input: OwnSupplierReturnCaseTransitionInput): String {
        require(input.returnCaseId.isNotBlank() && input.expectedUpdatedAt.isNotBlank())
        require(input.targetStatus in setOf("approved", "rejected", "packed", "dispatched", "supplier_received", "disputed", "closed", "cancelled"))
        require(input.reason.trim().length in 3..2000)
        require(input.supplierReference.length <= 200 && input.supplierResponse.length <= 2000)
        return callScalar(TRANSITION_SUPPLIER_RETURN_CASE_RPC, JSONObject()
            .put("p_return_case_id", input.returnCaseId)
            .put("p_target_status", input.targetStatus)
            .put("p_supplier_reference", input.supplierReference.trim())
            .put("p_supplier_response", input.supplierResponse.trim())
            .put("p_reason", input.reason.trim())
            .put("p_expected_updated_at", input.expectedUpdatedAt))
    }

    override suspend fun fetchSupplierReplacementShipments(
        offset: Int, limit: Int
    ): OwnSupplierReplacementShipmentPage {
        require(offset >= 0 && limit in 1..100)
        val payload = JSONObject(callJson(SUPPLIER_REPLACEMENT_SHIPMENTS_RPC, JSONObject()
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        val shipments = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                if (row.optString("id").isBlank()) continue
                add(mapSupplierReplacementShipment(row))
            }
        }
        return OwnSupplierReplacementShipmentPage(
            shipments = shipments,
            totalCount = payload.optInt("total_count"),
            hasMore = payload.optBoolean("has_more"),
            nextOffset = payload.optInt("next_offset", offset + shipments.size)
        )
    }

    override suspend fun fetchSupplierReplacementShipmentDetail(id: String): OwnSupplierReplacementShipmentDetail {
        require(id.isNotBlank()) { "Replacement shipment ID is required." }
        val row = JSONObject(callJson(SUPPLIER_REPLACEMENT_SHIPMENT_DETAIL_RPC, JSONObject().put("p_shipment_id", id)))
        val shipment = mapSupplierReplacementShipment(row)
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(index) ?: continue
                val eventId = event.optString("id").trim()
                if (eventId.isBlank()) continue
                add(OwnSupplierReplacementShipmentEvent(
                    id = eventId,
                    eventType = event.optString("event_type"),
                    previousStatus = event.optString("previous_status"),
                    nextStatus = event.optString("next_status"),
                    reason = event.optString("reason"),
                    evidenceSummary = event.optJSONObject("evidence")?.toString().orEmpty(),
                    actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at")
                ))
            }
        }
        return OwnSupplierReplacementShipmentDetail(shipment, events, row.optBoolean("events_has_more"))
    }

    override suspend fun createSupplierReplacementShipment(
        input: OwnSupplierReplacementShipmentCreateInput
    ): String {
        require(input.returnCaseId.isNotBlank() && input.expectedQuantity > 0)
        require(input.supplierShipmentReference.trim().length in 1..200)
        require(input.reason.trim().length in 3..2000 && input.expectedReturnUpdatedAt.isNotBlank())
        return callScalar(CREATE_SUPPLIER_REPLACEMENT_SHIPMENT_RPC, JSONObject()
            .put("p_return_case_id", input.returnCaseId)
            .put("p_expected_quantity", input.expectedQuantity)
            .put("p_supplier_shipment_reference", input.supplierShipmentReference.trim())
            .put("p_expected_arrival_date", input.expectedArrivalDate?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_reason", input.reason.trim())
            .put("p_expected_return_updated_at", input.expectedReturnUpdatedAt))
    }

    override suspend fun transitionSupplierReplacementShipment(
        input: OwnSupplierReplacementShipmentTransitionInput
    ): String {
        require(input.shipmentId.isNotBlank() && input.expectedUpdatedAt.isNotBlank())
        require(input.targetStatus in setOf("in_transit", "cancelled", "closed"))
        require(input.reason.trim().length in 3..2000)
        return callScalar(TRANSITION_SUPPLIER_REPLACEMENT_SHIPMENT_RPC, JSONObject()
            .put("p_shipment_id", input.shipmentId)
            .put("p_target_status", input.targetStatus)
            .put("p_reason", input.reason.trim())
            .put("p_expected_updated_at", input.expectedUpdatedAt))
    }

    override suspend fun recordSupplierReplacementReceipt(input: OwnSupplierReplacementReceiptInput): String {
        require(input.shipmentId.isNotBlank() && input.receivedQuantity > 0 && input.receiptBinId.isNotBlank())
        require(input.receiptNote.trim().length in 3..2000 && input.expectedUpdatedAt.isNotBlank())
        return callScalar(RECORD_SUPPLIER_REPLACEMENT_RECEIPT_RPC, JSONObject()
            .put("p_shipment_id", input.shipmentId)
            .put("p_received_quantity", input.receivedQuantity)
            .put("p_receipt_bin_id", input.receiptBinId)
            .put("p_receipt_note", input.receiptNote.trim())
            .put("p_expected_updated_at", input.expectedUpdatedAt))
    }

    override suspend fun inspectSupplierReplacementShipment(input: OwnSupplierReplacementInspectionInput): String {
        require(input.shipmentId.isNotBlank() && input.acceptedQuantity >= 0 && input.rejectedQuantity >= 0)
        require(input.inspectionNote.trim().length in 3..2000 && input.expectedUpdatedAt.isNotBlank())
        return callScalar(INSPECT_SUPPLIER_REPLACEMENT_SHIPMENT_RPC, JSONObject()
            .put("p_shipment_id", input.shipmentId)
            .put("p_accepted_quantity", input.acceptedQuantity)
            .put("p_rejected_quantity", input.rejectedQuantity)
            .put("p_inspection_note", input.inspectionNote.trim())
            .put("p_expected_updated_at", input.expectedUpdatedAt))
    }

    override suspend fun postSupplierReplacementToStock(
        input: OwnSupplierReplacementStockPostInput
    ): String {
        require(input.shipmentId.isNotBlank() && input.binId.isNotBlank() && input.expectedUpdatedAt.isNotBlank())
        require(input.reason.trim().length in 3..2000)
        return callScalar(POST_SUPPLIER_REPLACEMENT_TO_STOCK_RPC, JSONObject()
            .put("p_shipment_id", input.shipmentId)
            .put("p_bin_id", input.binId)
            .put("p_expected_updated_at", input.expectedUpdatedAt)
            .put("p_reason", input.reason.trim()))
    }

    override suspend fun fetchSupplierPayableDetail(id: String): OwnSupplierPayableDetail {
        require(id.isNotBlank()) { "Supplier payable ID is required." }
        val row = JSONObject(callJson(PAYABLE_DETAIL_RPC, JSONObject().put("p_payable_id", id)))
        val payableId = row.optString("id").trim()
        require(payableId.isNotBlank()) { "Supplier payable detail is unavailable." }
        val payable = OwnSupplierPayable(
            id = payableId,
            invoiceId = row.optString("invoice_id"),
            vendorId = row.optString("vendor_id"),
            vendorName = row.optString("vendor_name_snapshot"),
            invoiceNumber = row.optString("invoice_number_snapshot"),
            amount = decimal(row, "amount"),
            paidAmount = decimal(row, "paid_amount"),
            outstandingAmount = decimal(row, "outstanding_amount"),
            creditNoteAmount = decimal(row, "credit_note_amount"),
            dueDate = row.optString("due_date").takeIf(String::isNotBlank),
            status = row.optString("status"),
            overdueDays = 0,
            createdAt = row.optString("created_at")
        )
        val reconciliation = row.optJSONObject("payment_reconciliation") ?: JSONObject()
        val creditNoteReconciliation = row.optJSONObject("credit_note_reconciliation") ?: JSONObject()
        val invoiceSnapshot = row.optJSONObject("invoice_snapshot_reconciliation")?.let { snapshot ->
            OwnSupplierInvoiceSnapshotReconciliation(
                state = snapshot.optString("state"),
                invoiceNumber = snapshot.optString("invoice_number"),
                vendorName = snapshot.optString("vendor_name"),
                amount = decimal(snapshot, "amount"),
                dueDate = snapshot.optString("due_date").takeIf(String::isNotBlank),
                invoiceDate = snapshot.optString("invoice_date").takeIf(String::isNotBlank),
                invoiceStatus = snapshot.optString("invoice_status"),
                invoiceNumberMatches = snapshot.optBoolean("invoice_number_matches"),
                vendorMatches = snapshot.optBoolean("vendor_matches"),
                amountMatches = snapshot.optBoolean("amount_matches"),
                dueDateMatches = snapshot.optBoolean("due_date_matches")
            )
        }
        return OwnSupplierPayableDetail(
            payable = payable,
            createdBy = row.optString("created_by"),
            updatedAt = row.optString("updated_at"),
            paymentEventTotal = decimal(reconciliation, "payment_event_total"),
            paymentEventCount = reconciliation.optInt("payment_event_count"),
            paymentEventDelta = decimal(reconciliation, "payment_event_delta"),
            paymentEventsReconciled = reconciliation.optBoolean("is_reconciled"),
            invoiceSnapshotReconciliation = invoiceSnapshot,
            creditNoteEventTotal = decimal(creditNoteReconciliation, "credit_note_event_total"),
            creditNoteEventCount = creditNoteReconciliation.optInt("credit_note_event_count"),
            creditNoteEventDelta = decimal(creditNoteReconciliation, "credit_note_event_delta"),
            creditNoteEventsReconciled = creditNoteReconciliation.optBoolean("is_reconciled")
        )
    }

    private fun mapSupplierReplacementShipment(row: JSONObject): OwnSupplierReplacementShipment {
        val latest = row.optJSONObject("latest_event") ?: JSONObject()
        val received = row.optInt("received_quantity")
        val accepted = row.optInt("accepted_quantity")
        val rejected = row.optInt("rejected_quantity")
        val summary = "Expected ${row.optInt("expected_quantity")} • Received $received • Accepted $accepted • Rejected $rejected"
        return OwnSupplierReplacementShipment(
            id = row.optString("id"),
            shipmentNumber = row.optString("shipment_no"),
            returnCaseId = row.optString("return_case_id"),
            claimId = row.optString("claim_id"),
            vendorId = row.optString("vendor_id"),
            vendorName = row.optString("vendor_name_snapshot"),
            productTitle = row.optString("product_title_snapshot"),
            warehouseId = row.optString("warehouse_id"),
            expectedQuantity = row.optInt("expected_quantity"),
            supplierShipmentReference = row.optString("supplier_shipment_reference"),
            expectedArrivalDate = row.optString("expected_arrival_date"),
            status = row.optString("status"),
            receivedQuantity = received,
            acceptedQuantity = accepted,
            rejectedQuantity = rejected,
            receiptBinId = row.optString("receipt_bin_id"),
            receiptNote = row.optString("receipt_note"),
            inspectionNote = row.optString("inspection_note"),
            reason = row.optString("reason"),
            evidenceSummary = summary,
            postedGrnNumber = row.optString("posted_grn_no")
                .takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
            postedAt = row.optString("posted_at").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
            updatedAt = row.optString("updated_at")
        )
    }

    private fun mapSupplierReturnCase(row: JSONObject): OwnSupplierReturnCase {
        val evidence = row.optJSONObject("evidence_snapshot") ?: JSONObject()
        val summary = "Rejected source quantity ${evidence.optInt("rejected_quantity")} • Return quantity ${row.optInt("return_quantity")} • ${evidence.optString("custody_warehouse_name")} / ${evidence.optString("custody_bin_code")}"
        val latest = row.optJSONObject("latest_event") ?: JSONObject()
        return OwnSupplierReturnCase(
            id = row.optString("id"),
            returnNumber = row.optString("return_no"),
            claimId = row.optString("claim_id"),
            goodsReceiptId = row.optString("goods_receipt_id"),
            goodsReceiptItemId = row.optString("goods_receipt_item_id"),
            vendorName = row.optString("vendor_name_snapshot"),
            purchaseOrderId = row.optString("purchase_order_id"),
            productId = row.optString("product_id"),
            productTitle = row.optString("product_title_snapshot"),
            returnQuantity = row.optInt("return_quantity"),
            warehouseId = row.optString("warehouse_id"),
            custodyBinId = row.optString("custody_bin_id"),
            custodyNote = row.optString("custody_note"),
            reason = row.optString("reason"),
            evidenceSummary = summary,
            status = row.optString("status"),
            supplierReference = row.optString("supplier_reference"),
            supplierResponse = row.optString("supplier_response"),
            requestedBy = row.optString("requested_by"),
            requestedAt = row.optString("requested_at"),
            updatedAt = row.optString("updated_at"),
            latestEventType = latest.optString("event_type"),
            latestEventAt = latest.optString("created_at")
        )
    }

    private fun mapSupplierDebitNote(row: JSONObject): OwnSupplierDebitNote {
        val evidence = row.optJSONObject("evidence_snapshot") ?: JSONObject()
        val reconciliation = row.optJSONObject("payable_reconciliation")
        val sourceType = evidence.optString("source_type")
        val evidenceSummary = if (sourceType == "goods_receipt_item") {
            "GRN received ${evidence.optInt("received_quantity")} • accepted ${evidence.optInt("accepted_quantity")} • rejected ${evidence.optInt("rejected_quantity")}"
        } else {
            "Invoice qty ${evidence.optInt("invoice_quantity")} • PO qty ${evidence.optString("po_quantity")} • accepted GRN ${evidence.optInt("accepted_grn_quantity")}"
        }
        val latest = row.optJSONObject("latest_event") ?: JSONObject()
        return OwnSupplierDebitNote(
            id = row.optString("id"),
            debitNoteNumber = row.optString("debit_note_no"),
            claimId = row.optString("claim_id"),
            vendorId = row.optString("vendor_id"),
            vendorName = row.optString("vendor_name_snapshot"),
            sourceReference = row.optString("source_reference"),
            documentReference = row.optString("document_reference"),
            amount = decimal(row, "amount"),
            currencyCode = row.optString("currency_code"),
            reason = row.optString("reason"),
            evidenceSummary = evidenceSummary,
            status = row.optString("status"),
            supplierReference = row.optString("supplier_reference"),
            supplierResponse = row.optString("supplier_response"),
            issuedBy = row.optString("issued_by"),
            issuedAt = row.optString("issued_at"),
            updatedAt = row.optString("updated_at"),
            latestEventType = latest.optString("event_type"),
            latestEventAt = latest.optString("created_at"),
            payableReconciliation = reconciliation?.let {
                OwnSupplierDebitNotePayableReconciliation(
                    payableId = it.optString("payable_id"),
                    invoiceNumber = it.optString("invoice_number"),
                    supplierCreditNoteReference = it.optString("supplier_credit_note_reference"),
                    amount = decimal(it, "amount"),
                    reconciledAt = it.optString("reconciled_at")
                )
            }
        )
    }

    private fun mapSupplierClaim(row: JSONObject): OwnSupplierClaim {
        val evidence = row.optJSONObject("evidence_snapshot") ?: JSONObject()
        val sourceType = row.optString("source_type")
        val evidenceSummary = if (sourceType == "goods_receipt_item") {
            "Received ${evidence.optInt("received_quantity")} • Accepted ${evidence.optInt("accepted_quantity")} • Rejected ${evidence.optInt("rejected_quantity")} • Inspection ${evidence.optString("inspection_status")}"
        } else {
            "Invoice qty ${evidence.optInt("invoice_quantity")} • PO qty ${evidence.optString("po_quantity")} • Accepted GRN ${evidence.optInt("accepted_grn_quantity")} • ${evidence.optString("discrepancy_code")}"
        }
        val latest = row.optJSONObject("latest_event") ?: JSONObject()
        return OwnSupplierClaim(
            id = row.optString("id"),
            claimNumber = row.optString("claim_no"),
            sourceType = sourceType,
            sourceId = row.optString("source_id"),
            sourceLineId = row.optString("source_line_id"),
            claimType = row.optString("claim_type"),
            vendorName = row.optString("vendor_name_snapshot"),
            purchaseOrderId = row.optString("purchase_order_id"),
            warehouseId = evidence.optString("warehouse_id"),
            productId = row.optString("product_id"),
            productTitle = row.optString("product_title_snapshot"),
            rejectedQuantity = evidence.optInt("rejected_quantity"),
            sourceReference = row.optString("source_reference"),
            reason = row.optString("reason"),
            evidenceSummary = evidenceSummary,
            status = row.optString("status"),
            supplierReference = row.optString("supplier_reference"),
            supplierResponse = row.optString("supplier_response"),
            submittedBy = row.optString("submitted_by"),
            submittedAt = row.optString("submitted_at"),
            updatedAt = row.optString("updated_at"),
            latestEventType = latest.optString("event_type"),
            latestEventAt = latest.optString("created_at")
        )
    }

    private fun mapReceiptHistory(rows: JSONArray?): List<OwnPurchaseOrderReceiptHistory> {
        if (rows == null) return emptyList()
        return buildList {
            for (i in 0 until rows.length()) {
                val receipt = rows.optJSONObject(i) ?: continue
                val receiptId = receipt.optString("id").trim()
                if (receiptId.isBlank()) continue
                val receiptItems = receipt.optJSONArray("items") ?: JSONArray()
                val receiptLines = buildList {
                    for (j in 0 until receiptItems.length()) {
                        val item = receiptItems.optJSONObject(j) ?: continue
                        add(OwnPurchaseOrderReceiptLine(
                            id = item.optString("id"),
                            purchaseOrderItemId = item.optString("purchase_order_item_id"),
                            productTitle = item.optString("product_title_snapshot"),
                            receivedQuantity = item.optInt("received_quantity"),
                            acceptedQuantity = item.optInt("accepted_quantity"),
                            rejectedQuantity = item.optInt("rejected_quantity"),
                            inspectionStatus = item.optString("inspection_status"),
                            inspectionNote = item.optString("inspection_note"),
                            inspectedBy = item.optString("inspected_by"),
                            inspectedAt = item.optString("inspected_at"),
                            inventoryPosting = item.optJSONObject("inventory_posting")?.let { evidence ->
                                OwnGoodsReceiptInventoryPosting(
                                    ledgerEntryId = evidence.optString("id"),
                                    quantity = evidence.optInt("quantity"),
                                    unitCost = decimalOrZero(evidence, "unit_cost"),
                                    totalCost = if (evidence.isNull("total_cost")) null else decimalOrZero(evidence, "total_cost"),
                                    vendorName = evidence.optString("vendor_name"),
                                    invoiceReference = evidence.optString("invoice_ref"),
                                    note = evidence.optString("note"),
                                    createdBy = evidence.optString("created_by"),
                                    createdAt = evidence.optString("created_at")
                                )
                            }
                        ))
                    }
                }
                val auditRows = receipt.optJSONArray("audit_events") ?: JSONArray()
                val auditEvents = buildList {
                    for (j in 0 until auditRows.length()) {
                        val event = auditRows.optJSONObject(j) ?: continue
                        add(OwnPurchaseOrderReceiptAuditEvent(
                            action = event.optString("action"),
                            actorId = event.optString("actor_id"),
                            occurredAt = event.optString("occurred_at"),
                            note = event.optString("note")
                        ))
                    }
                }
                add(OwnPurchaseOrderReceiptHistory(
                    id = receiptId,
                    grnNumber = receipt.optString("grn_no"),
                    status = receipt.optString("status"),
                    supplierDeliveryReference = receipt.optString("supplier_delivery_ref"),
                    receivedBy = receipt.optString("received_by"),
                    receivedAt = receipt.optString("received_at"),
                    note = receipt.optString("note"),
                    items = receiptLines,
                    auditEvents = auditEvents,
                    sourceReplacementShipment = receipt.optJSONObject("source_replacement_shipment")?.let { source ->
                        val sourceId = source.optString("id").trim()
                        if (sourceId.isBlank()) null else OwnPurchaseOrderReplacementSource(
                            id = sourceId,
                            shipmentNumber = source.optString("shipment_no"),
                            supplierShipmentReference = source.optString("supplier_shipment_reference"),
                            status = source.optString("status"),
                            expectedQuantity = source.optInt("expected_quantity"),
                            receivedQuantity = source.optInt("received_quantity"),
                            acceptedQuantity = source.optInt("accepted_quantity"),
                            rejectedQuantity = source.optInt("rejected_quantity"),
                            postedAt = source.optString("posted_at")
                        )
                    }
                ))
            }
        }
    }

    private suspend fun callScalar(path: String, body: JSONObject): String {
        val value = callJson(path, body).trim().trim('"')
        require(value.isNotBlank() && value != "null") { "সার্ভার থেকে বৈধ রেফারেন্স পাওয়া যায়নি।" }
        return value
    }

    private suspend fun callJson(path: String, body: JSONObject): String {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = path, body = body.toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return response.body
    }

    private fun rows(array: JSONArray?, refKey: String, descriptionKey: String): List<OwnProcurementSummaryRow> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val row = array.optJSONObject(i) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnProcurementSummaryRow(
                    id = id, reference = row.optString(refKey),
                    status = row.optString("status"), description = row.optString(descriptionKey),
                    amount = decimal(row, "subtotal").let { if (it == BigDecimal.ZERO) decimal(row, "total_amount").let { total -> if (total == BigDecimal.ZERO) decimal(row, "amount") else total } else it },
                    createdAt = row.optString("created_at").ifBlank { row.optString("issued_at") }
                ))
            }
        }
    }

    private fun decimal(row: JSONObject, key: String): BigDecimal =
        if (row.isNull(key)) BigDecimal.ZERO else BigDecimal(row.get(key).toString())

    private companion object {
        const val OVERVIEW_RPC = "/rest/v1/rpc/admin_get_own_procurement_overview"
        const val VENDORS_RPC = "/rest/v1/rpc/admin_get_own_procurement_vendors"
        const val SAVE_VENDOR_RPC = "/rest/v1/rpc/admin_save_own_procurement_vendor"
        const val TRANSITION_VENDOR_RPC = "/rest/v1/rpc/admin_transition_own_procurement_vendor"
        const val REQUISITION_RPC = "/rest/v1/rpc/admin_create_own_purchase_requisition"
        const val REVIEW_REQUISITION_RPC = "/rest/v1/rpc/admin_review_own_purchase_requisition"
        const val ISSUE_PO_RPC = "/rest/v1/rpc/admin_issue_own_purchase_order"
        const val RECEIVE_PO_RPC = "/rest/v1/rpc/admin_receive_own_purchase_order"
        const val INSPECT_RECEIPT_RPC = "/rest/v1/rpc/admin_inspect_own_goods_receipt"
        const val REGISTER_INVOICE_RPC = "/rest/v1/rpc/admin_register_own_supplier_invoice"
        const val CREATE_RFQ_RPC = "/rest/v1/rpc/admin_create_own_purchase_rfq"
        const val RECORD_QUOTATION_RPC = "/rest/v1/rpc/admin_record_own_vendor_quotation"
        const val COMPARE_QUOTATIONS_RPC = "/rest/v1/rpc/admin_compare_own_vendor_quotations"
        const val AWARD_QUOTATION_RPC = "/rest/v1/rpc/admin_award_own_vendor_quotation"
        const val REVIEW_INVOICE_RPC = "/rest/v1/rpc/admin_review_own_supplier_invoice"
        const val PO_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_purchase_order_detail"
        const val PO_RECEIPT_HISTORY_PAGE_RPC = "/rest/v1/rpc/admin_get_own_purchase_order_receipt_history_page"
        const val GRN_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_goods_receipt_detail"
        const val GRN_AUDIT_PAGE_RPC = "/rest/v1/rpc/admin_get_own_goods_receipt_audit_page"
        const val REQUISITION_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_purchase_requisition_detail"
        const val REQUISITION_TIMELINE_PAGE_RPC = "/rest/v1/rpc/admin_get_own_purchase_requisition_timeline_page"
        const val INVOICE_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_supplier_invoice_detail"
        const val INVOICE_MATCH_EVIDENCE_RPC = "/rest/v1/rpc/admin_get_own_supplier_invoice_match_evidence"
        const val RFQ_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_purchase_rfq_detail"
        const val PAYABLES_RPC = "/rest/v1/rpc/admin_get_own_supplier_payables"
        const val PAYABLE_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_supplier_payable_detail"
        const val PAYABLE_EVENTS_PAGE_RPC = "/rest/v1/rpc/admin_get_own_supplier_payable_event_page"
        const val RECORD_PAYABLE_PAYMENT_RPC = "/rest/v1/rpc/admin_record_own_supplier_payable_payment"
        const val RECORD_PAYABLE_CREDIT_NOTE_RPC = "/rest/v1/rpc/admin_record_own_supplier_payable_credit_note"
        const val SUPPLIER_DISCREPANCY_PAGE_RPC = "/rest/v1/rpc/admin_get_own_supplier_discrepancy_page"
        const val SUPPLIER_CLAIMS_RPC = "/rest/v1/rpc/admin_get_own_supplier_claims"
        const val SUPPLIER_CLAIM_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_supplier_claim_detail"
        const val CREATE_SUPPLIER_CLAIM_RPC = "/rest/v1/rpc/admin_create_own_supplier_claim"
        const val TRANSITION_SUPPLIER_CLAIM_RPC = "/rest/v1/rpc/admin_transition_own_supplier_claim"
        const val SUPPLIER_DEBIT_NOTES_RPC = "/rest/v1/rpc/admin_get_own_supplier_debit_notes"
        const val SUPPLIER_DEBIT_NOTE_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_supplier_debit_note_detail"
        const val CREATE_SUPPLIER_DEBIT_NOTE_RPC = "/rest/v1/rpc/admin_create_own_supplier_debit_note"
        const val TRANSITION_SUPPLIER_DEBIT_NOTE_RPC = "/rest/v1/rpc/admin_transition_own_supplier_debit_note"
        const val RECONCILE_SUPPLIER_DEBIT_NOTE_RPC = "/rest/v1/rpc/admin_reconcile_own_supplier_debit_note_to_payable"
        const val SUPPLIER_RETURN_CASES_RPC = "/rest/v1/rpc/admin_get_own_supplier_return_cases"
        const val SUPPLIER_RETURN_CASE_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_supplier_return_case_detail"
        const val CREATE_SUPPLIER_RETURN_CASE_RPC = "/rest/v1/rpc/admin_create_own_supplier_return_case"
        const val TRANSITION_SUPPLIER_RETURN_CASE_RPC = "/rest/v1/rpc/admin_transition_own_supplier_return_case"
        const val SUPPLIER_REPLACEMENT_SHIPMENTS_RPC = "/rest/v1/rpc/admin_get_own_supplier_replacement_shipments"
        const val SUPPLIER_REPLACEMENT_SHIPMENT_DETAIL_RPC = "/rest/v1/rpc/admin_get_own_supplier_replacement_shipment_detail"
        const val CREATE_SUPPLIER_REPLACEMENT_SHIPMENT_RPC = "/rest/v1/rpc/admin_create_own_supplier_replacement_shipment"
        const val TRANSITION_SUPPLIER_REPLACEMENT_SHIPMENT_RPC = "/rest/v1/rpc/admin_transition_own_supplier_replacement_shipment"
        const val RECORD_SUPPLIER_REPLACEMENT_RECEIPT_RPC = "/rest/v1/rpc/admin_record_own_supplier_replacement_receipt"
        const val INSPECT_SUPPLIER_REPLACEMENT_SHIPMENT_RPC = "/rest/v1/rpc/admin_inspect_own_supplier_replacement_shipment"
        const val POST_SUPPLIER_REPLACEMENT_TO_STOCK_RPC = "/rest/v1/rpc/admin_post_own_supplier_replacement_to_stock"
    }
}
