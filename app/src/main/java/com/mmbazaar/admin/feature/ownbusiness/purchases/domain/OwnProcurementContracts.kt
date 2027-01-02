package com.mmbazaar.admin.feature.ownbusiness.purchases.domain

import java.math.BigDecimal

data class OwnProcurementVendor(
    val id: String,
    val vendorCode: String,
    val legalName: String,
    val displayName: String,
    val contactName: String,
    val phone: String,
    val email: String,
    val address: String,
    val paymentTermsDays: Int,
    val minimumOrderValue: BigDecimal,
    val leadTimeDays: Int,
    val status: String
)

data class OwnProcurementLineInput(
    val productId: String,
    val quantity: Int,
    val unitCost: BigDecimal? = null,
    val note: String = ""
)

data class OwnProcurementRequisitionInput(
    val lines: List<OwnProcurementLineInput>,
    val reason: String,
    val priority: String = "normal",
    val requiredBy: String? = null
)

data class OwnProcurementOrderInput(
    val requisitionId: String,
    val vendorId: String,
    val warehouseId: String,
    val lines: List<OwnProcurementLineInput>,
    val expectedAt: String? = null,
    val freightCost: BigDecimal = BigDecimal.ZERO,
    val handlingCost: BigDecimal = BigDecimal.ZERO,
    val otherCost: BigDecimal = BigDecimal.ZERO,
    val notes: String = ""
)

data class OwnProcurementReceiptLineInput(
    val purchaseOrderItemId: String,
    val receivedQuantity: Int
)

data class OwnProcurementInspectionCheck(
    val checkId: String,
    val label: String,
    val result: String,
    val note: String = ""
)

data class OwnProcurementInspectionLineInput(
    val receiptItemId: String,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val sampleSize: Int,
    val checklist: List<OwnProcurementInspectionCheck>,
    val note: String = ""
)

data class OwnProcurementOverview(
    val activeVendorCount: Int,
    val pendingRequisitionCount: Int,
    val openPurchaseOrderCount: Int,
    val pendingInspectionCount: Int,
    val recentRequisitions: List<OwnProcurementSummaryRow>,
    val recentPurchaseOrders: List<OwnProcurementSummaryRow>,
    val recentReceipts: List<OwnProcurementSummaryRow>,
    val recentRfqs: List<OwnProcurementSummaryRow> = emptyList(),
    val recentInvoices: List<OwnProcurementSummaryRow> = emptyList()
)

data class OwnProcurementSummaryRow(
    val id: String,
    val reference: String,
    val status: String,
    val description: String,
    val amount: BigDecimal = BigDecimal.ZERO,
    val createdAt: String = ""
)

interface OwnProcurementRepository {
    suspend fun fetchOverview(): OwnProcurementOverview
    suspend fun fetchVendors(): List<OwnProcurementVendor>
    suspend fun saveVendor(vendor: OwnProcurementVendorDraft): String
    suspend fun transitionVendor(id: String, targetStatus: String, reason: String): String
    suspend fun createRequisition(input: OwnProcurementRequisitionInput): String
    suspend fun reviewRequisition(id: String, approved: Boolean, approvedLines: List<OwnProcurementLineInput>, note: String)
    suspend fun issuePurchaseOrder(input: OwnProcurementOrderInput): String
    suspend fun receivePurchaseOrder(id: String, lines: List<OwnProcurementReceiptLineInput>, deliveryReference: String, note: String): String
    suspend fun inspectReceipt(id: String, lines: List<OwnProcurementInspectionLineInput>, binId: String?, note: String)
    suspend fun registerSupplierInvoice(input: OwnSupplierInvoiceInput): String
    suspend fun createRfq(input: OwnProcurementRfqDraft): String
    suspend fun recordQuotation(input: OwnVendorQuotationInput): String
    suspend fun compareQuotations(rfqId: String): List<OwnVendorQuotationSummary>
    suspend fun awardQuotation(quotationId: String, warehouseId: String, notes: String): String
    suspend fun reviewSupplierInvoice(invoiceId: String, approve: Boolean, reason: String)
    suspend fun recordSupplierInvoiceVariance(invoiceId: String, reason: String)
    suspend fun fetchPurchaseOrderDetail(id: String): OwnPurchaseOrderDetail
    suspend fun fetchPurchaseOrderReceiptHistoryPage(purchaseOrderId: String, beforeReceivedAt: String, beforeReceiptId: String, limit: Int = 30): OwnPurchaseOrderReceiptHistoryPage
    suspend fun fetchGoodsReceiptDetail(id: String): OwnGoodsReceiptDetail
    suspend fun fetchGoodsReceiptAuditPage(id: String, beforeCreatedAt: String?, beforeId: String?, limit: Int = 20): OwnGoodsReceiptAuditPage
    suspend fun fetchRequisitionDetail(id: String): OwnPurchaseRequisitionDetail
    suspend fun fetchRequisitionTimelinePage(requisitionId: String, beforeOccurredAt: String? = null, beforeEventId: String? = null, limit: Int = 30): OwnRequisitionTimelinePage
    suspend fun fetchSupplierInvoiceDetail(id: String): OwnSupplierInvoiceDetail
    suspend fun fetchSupplierInvoiceMatchEvidence(id: String): List<OwnSupplierInvoiceMatchLine>
    suspend fun fetchRfqDetail(id: String): OwnPurchaseRfqDetail
    suspend fun fetchSupplierPayables(status: String = "all", offset: Int = 0, limit: Int = 50): List<OwnSupplierPayable>
    suspend fun fetchSupplierDiscrepancyPage(offset: Int = 0, limit: Int = 50): OwnSupplierDiscrepancyPage
    suspend fun fetchSupplierClaims(offset: Int = 0, limit: Int = 50): OwnSupplierClaimPage
    suspend fun fetchSupplierClaimDetail(id: String): OwnSupplierClaimDetail
    suspend fun createSupplierClaim(sourceType: String, sourceLineId: String, reason: String): String
    suspend fun transitionSupplierClaim(input: OwnSupplierClaimTransitionInput): String
    suspend fun fetchSupplierDebitNotes(offset: Int = 0, limit: Int = 50): OwnSupplierDebitNotePage
    suspend fun fetchSupplierDebitNoteDetail(id: String): OwnSupplierDebitNoteDetail
    suspend fun createSupplierDebitNote(input: OwnSupplierDebitNoteCreateInput): String
    suspend fun transitionSupplierDebitNote(input: OwnSupplierDebitNoteTransitionInput): String
    suspend fun reconcileSupplierDebitNote(input: OwnSupplierDebitNoteReconcileInput): String
    suspend fun fetchSupplierReturnCases(offset: Int = 0, limit: Int = 50): OwnSupplierReturnCasePage
    suspend fun fetchSupplierReturnCaseDetail(id: String): OwnSupplierReturnCaseDetail
    suspend fun createSupplierReturnCase(input: OwnSupplierReturnCaseCreateInput): String
    suspend fun transitionSupplierReturnCase(input: OwnSupplierReturnCaseTransitionInput): String
    suspend fun fetchSupplierReplacementShipments(offset: Int = 0, limit: Int = 50): OwnSupplierReplacementShipmentPage
    suspend fun fetchSupplierReplacementShipmentDetail(id: String): OwnSupplierReplacementShipmentDetail
    suspend fun createSupplierReplacementShipment(input: OwnSupplierReplacementShipmentCreateInput): String
    suspend fun transitionSupplierReplacementShipment(input: OwnSupplierReplacementShipmentTransitionInput): String
    suspend fun recordSupplierReplacementReceipt(input: OwnSupplierReplacementReceiptInput): String
    suspend fun inspectSupplierReplacementShipment(input: OwnSupplierReplacementInspectionInput): String
    suspend fun postSupplierReplacementToStock(input: OwnSupplierReplacementStockPostInput): String
    suspend fun fetchSupplierPayableDetail(id: String): OwnSupplierPayableDetail
    suspend fun fetchSupplierPayableEventPage(payableId: String, beforeCreatedAt: String? = null, beforeId: String? = null, limit: Int = 30): OwnSupplierPayableEventPage
    suspend fun recordSupplierPayablePayment(input: OwnSupplierPayablePaymentInput): String
    suspend fun recordSupplierPayableCreditNote(input: OwnSupplierPayableCreditNoteInput): String
}

data class OwnProcurementVendorDraft(
    val id: String? = null,
    val legalName: String,
    val displayName: String = "",
    val contactName: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val paymentTermsDays: Int = 0,
    val minimumOrderValue: BigDecimal = BigDecimal.ZERO,
    val leadTimeDays: Int = 0,
    val notes: String = ""
)

data class OwnSupplierInvoiceLineInput(
    val purchaseOrderItemId: String,
    val productId: String,
    val quantity: Int,
    val unitCost: BigDecimal
)

data class OwnSupplierInvoiceInput(
    val vendorId: String,
    val purchaseOrderId: String,
    val invoiceNumber: String,
    val invoiceDate: String,
    val dueDate: String? = null,
    val freightCost: BigDecimal = BigDecimal.ZERO,
    val taxAmount: BigDecimal = BigDecimal.ZERO,
    val lines: List<OwnSupplierInvoiceLineInput>,
    val vendorReference: String = "",
    val note: String = ""
)

data class OwnProcurementRfqDraft(
    val requisitionId: String,
    val vendorIds: List<String>,
    val responseDueAt: String? = null,
    val notes: String = ""
)

data class OwnVendorQuotationLineInput(
    val requisitionItemId: String,
    val quantity: Int,
    val unitCost: BigDecimal
)

data class OwnVendorQuotationInput(
    val rfqId: String,
    val vendorId: String,
    val quotationNumber: String,
    val lines: List<OwnVendorQuotationLineInput>,
    val validUntil: String? = null,
    val deliveryDays: Int = 0,
    val paymentTerms: String = "",
    val freightCost: BigDecimal = BigDecimal.ZERO,
    val otherCost: BigDecimal = BigDecimal.ZERO,
    val note: String = ""
)

data class OwnVendorQuotationSummary(
    val id: String,
    val quotationNumber: String,
    val vendorId: String,
    val vendorName: String,
    val validUntil: String?,
    val deliveryDays: Int,
    val paymentTerms: String,
    val freightCost: BigDecimal,
    val otherCost: BigDecimal,
    val totalAmount: BigDecimal,
    val status: String
)

data class OwnPurchaseOrderDeliveryAddressSnapshot(
    val warehouseId: String,
    val warehouseCode: String,
    val warehouseName: String,
    val addressLine1: String,
    val addressLine2: String,
    val area: String,
    val city: String,
    val district: String,
    val postalCode: String,
    val countryCode: String,
    val receivingContactName: String,
    val receivingContactPhone: String,
    val warehouseVersion: Long,
    val capturedAt: String
) {
    val formattedAddress: String
        get() = listOf(addressLine1, addressLine2, area, city, district, postalCode, countryCode)
            .filter(String::isNotBlank)
            .joinToString(", ")
}

data class OwnPurchaseOrderDetail(
    val id: String,
    val purchaseOrderNumber: String,
    val status: String,
    val vendorId: String,
    val vendorName: String,
    val subtotal: BigDecimal,
    val freightCost: BigDecimal,
    val handlingCost: BigDecimal,
    val otherCost: BigDecimal,
    val items: List<OwnPurchaseOrderLine>,
    val sourceRfqReference: OwnPurchaseOrderSourceRfqReference? = null,
    val sourceRequisitionReference: OwnPurchaseOrderSourceRequisitionReference? = null,
    val receiptHistory: List<OwnPurchaseOrderReceiptHistory> = emptyList(),
    val inventoryProvenanceSummary: OwnPurchaseOrderInventoryProvenanceSummary =
        OwnPurchaseOrderInventoryProvenanceSummary(),
    val receivedQuantityReconciliationSummary: OwnPurchaseOrderReceivedQuantityReconciliationSummary =
        OwnPurchaseOrderReceivedQuantityReconciliationSummary(),
    val expectedAt: String? = null,
    val deliveryAddressSnapshot: OwnPurchaseOrderDeliveryAddressSnapshot? = null
)

data class OwnPurchaseOrderReceivedQuantityReconciliationSummary(
    val itemCount: Int = 0,
    val discrepantItemCount: Int = 0,
    val storedReceivedQuantityTotal: Int = 0,
    val sourceReceiptQuantityTotal: Int = 0,
    val netDeltaTotal: Int = 0,
    val absoluteDeltaTotal: Int = 0
)

data class OwnPurchaseOrderInventoryProvenanceSummary(
    val receiptLineCount: Int = 0,
    val acceptedLineCount: Int = 0,
    val postedLineCount: Int = 0,
    val missingPostingLineCount: Int = 0,
    val quantityMismatchLineCount: Int = 0,
    val zeroAcceptedLineCount: Int = 0,
    val acceptedQuantityTotal: Int = 0,
    val postedQuantityTotal: Int = 0
)

data class OwnPurchaseOrderSourceRequisitionReference(
    val requisitionId: String,
    val requisitionNumber: String,
    val status: String,
    val createdAt: String
)

data class OwnPurchaseOrderSourceRfqReference(
    val rfqId: String,
    val rfqNumber: String,
    val quotationId: String,
    val awardedAt: String,
    val awardedBy: String
)

data class OwnPurchaseOrderLine(
    val id: String,
    val productId: String,
    val productTitle: String,
    val orderedQuantity: Int,
    val receivedQuantity: Int,
    val outstandingQuantity: Int,
    val unitCost: BigDecimal,
    val acceptedQuantityTotal: Int = 0,
    val rejectedQuantityTotal: Int = 0,
    val postedQuantityTotal: Int = 0,
    val receiptLineCount: Int = 0,
    val missingPostingLineCount: Int = 0,
    val quantityMismatchLineCount: Int = 0,
    val sourceReceiptQuantityTotal: Int = 0,
    val receivedQuantityDelta: Int = 0,
    val receivedQuantityMatches: Boolean = true
)

data class OwnPurchaseOrderReceiptHistory(
    val id: String,
    val grnNumber: String,
    val status: String,
    val supplierDeliveryReference: String,
    val receivedBy: String,
    val receivedAt: String,
    val note: String,
    val items: List<OwnPurchaseOrderReceiptLine>,
    val auditEvents: List<OwnPurchaseOrderReceiptAuditEvent>,
    val sourceReplacementShipment: OwnPurchaseOrderReplacementSource? = null
)

data class OwnPurchaseOrderReplacementSource(
    val id: String,
    val shipmentNumber: String,
    val supplierShipmentReference: String,
    val status: String,
    val expectedQuantity: Int,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val postedAt: String
)

data class OwnPurchaseOrderReceiptHistoryPage(
    val receipts: List<OwnPurchaseOrderReceiptHistory>,
    val hasMore: Boolean,
    val nextReceivedAt: String?,
    val nextReceiptId: String?
)

data class OwnPurchaseOrderReceiptLine(
    val id: String,
    val purchaseOrderItemId: String,
    val productTitle: String,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val inspectionStatus: String,
    val inspectionNote: String,
    val inspectedBy: String,
    val inspectedAt: String,
    val inventoryPosting: OwnGoodsReceiptInventoryPosting? = null,
    val destinationBinId: String = "",
    val destinationBinName: String = "",
    val destinationBinCode: String = "",
    val destinationWarehouseName: String = "",
    val destinationWarehouseCode: String = ""
)

data class OwnPurchaseOrderReceiptAuditEvent(
    val action: String,
    val actorId: String,
    val occurredAt: String,
    val note: String
)

data class OwnGoodsReceiptInspectionTimelineLine(
    val receiptItemId: String, val productTitle: String,
    val receivedQuantity: Int, val acceptedQuantity: Int, val rejectedQuantity: Int,
    val inspectionStatus: String, val sampleSize: Int?, val sampleBasis: String?,
    val checklist: List<OwnProcurementInspectionCheck>, val note: String
)

data class OwnGoodsReceiptAuditEvent(
    val id: String, val action: String, val actorId: String, val occurredAt: String,
    val note: String, val inspectionLines: List<OwnGoodsReceiptInspectionTimelineLine> = emptyList()
)

data class OwnGoodsReceiptAuditPage(
    val events: List<OwnGoodsReceiptAuditEvent>,
    val hasMore: Boolean,
    val nextCreatedAt: String?,
    val nextId: String?
)

data class OwnGoodsReceiptDetail(
    val id: String,
    val purchaseOrderId: String,
    val sourceReplacementShipmentId: String = "",
    val grnNumber: String,
    val status: String,
    val items: List<OwnGoodsReceiptLine>,
    val inventoryProvenanceSummary: OwnGoodsReceiptInventoryProvenanceSummary =
        OwnGoodsReceiptInventoryProvenanceSummary(),
    val auditEvents: List<OwnGoodsReceiptAuditEvent> = emptyList(),
    val auditEventsHasMore: Boolean = false,
    val auditEventsNextCreatedAt: String? = null,
    val auditEventsNextId: String? = null
)

data class OwnGoodsReceiptInventoryProvenanceSummary(
    val lineCount: Int = 0,
    val acceptedLineCount: Int = 0,
    val postedLineCount: Int = 0,
    val missingPostingLineCount: Int = 0,
    val quantityMismatchLineCount: Int = 0,
    val zeroAcceptedLineCount: Int = 0,
    val acceptedQuantityTotal: Int = 0,
    val postedQuantityTotal: Int = 0
)

data class OwnGoodsReceiptLine(
    val id: String,
    val purchaseOrderItemId: String,
    val productId: String,
    val productTitle: String,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val inspectionStatus: String,
    val inspectionNote: String = "",
    val inspectionSampleSize: Int? = null,
    val inspectionSampleBasis: String? = null,
    val inspectionChecklist: List<OwnProcurementInspectionCheck> = emptyList(),
    val inspectedBy: String = "",
    val inspectedAt: String = "",
    val inventoryPosting: OwnGoodsReceiptInventoryPosting? = null
)

data class OwnGoodsReceiptInventoryPosting(
    val ledgerEntryId: String,
    val quantity: Int,
    val unitCost: BigDecimal,
    val totalCost: BigDecimal?,
    val vendorName: String,
    val invoiceReference: String,
    val note: String,
    val createdBy: String,
    val createdAt: String
)


data class OwnPurchaseRequisitionDetail(
    val id: String,
    val requisitionNumber: String,
    val status: String,
    val reason: String,
    val items: List<OwnPurchaseRequisitionLine>,
    val decisionTimeline: List<OwnRequisitionTimelineEvent> = emptyList()
)

data class OwnRequisitionTimelinePage(
    val events: List<OwnRequisitionTimelineEvent>,
    val hasMore: Boolean,
    val nextOccurredAt: String?,
    val nextEventId: String?
)

data class OwnRequisitionTimelineEvent(
    val eventId: String,
    val eventType: String,
    val actorId: String,
    val occurredAt: String,
    val note: String,
    val referenceId: String?,
    val referenceNumber: String
)

data class OwnPurchaseRequisitionLine(
    val id: String,
    val productId: String,
    val productTitle: String,
    val requestedQuantity: Int,
    val approvedQuantity: Int?
)

data class OwnSupplierInvoiceDetail(
    val id: String,
    val invoiceNumber: String,
    val vendorName: String,
    val status: String,
    val totalAmount: BigDecimal,
    val items: List<OwnSupplierInvoiceLine>,
    val matchEvidence: List<OwnSupplierInvoiceMatchLine> = emptyList()
)

data class OwnSupplierInvoiceMatchLine(
    val invoiceLineId: String,
    val purchaseOrderItemId: String?,
    val productTitle: String,
    val invoiceQuantity: Int,
    val orderedQuantity: Int?,
    val acceptedQuantity: Int,
    val invoiceUnitCost: BigDecimal,
    val purchaseOrderUnitCost: BigDecimal?,
    val state: String,
    val receipts: List<OwnSupplierInvoiceReceiptEvidence>
)

data class OwnSupplierInvoiceReceiptEvidence(
    val goodsReceiptId: String,
    val goodsReceiptNumber: String,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val inspectionStatus: String
)

data class OwnSupplierInvoiceLine(
    val id: String,
    val productId: String,
    val productTitle: String,
    val purchaseOrderItemId: String?,
    val quantity: Int,
    val unitCost: BigDecimal,
    val lineTotal: BigDecimal
)

data class OwnPurchaseRfqDetail(
    val id: String,
    val rfqNumber: String,
    val requisitionId: String,
    val status: String,
    val vendors: List<OwnPurchaseRfqVendor>,
    val items: List<OwnPurchaseRfqLine>,
    val quotationAwardContexts: List<OwnQuotationAwardContext> = emptyList(),
    val quotationAwardSummary: OwnQuotationAwardSummary? = null
)

data class OwnQuotationAwardSummary(
    val quotationId: String,
    val purchaseOrderId: String,
    val purchaseOrderNumber: String,
    val vendorId: String,
    val vendorNameSnapshot: String,
    val vendorStatusAtAward: String,
    val actorId: String,
    val awardedAt: String
)

data class OwnQuotationAwardContext(
    val quotationId: String,
    val vendorId: String,
    val vendorStatusAtAward: String,
    val rejectionReason: String,
    val awardedQuotationId: String,
    val createdAt: String
)

data class OwnPurchaseRfqVendor(
    val id: String,
    val vendorCode: String,
    val legalName: String,
    val responseStatus: String
)

data class OwnPurchaseRfqLine(
    val requisitionItemId: String,
    val productId: String,
    val productTitle: String,
    val requestedQuantity: Int,
    val approvedQuantity: Int
)

data class OwnSupplierPayable(
    val id: String,
    val invoiceId: String,
    val vendorId: String,
    val vendorName: String,
    val invoiceNumber: String,
    val amount: BigDecimal,
    val paidAmount: BigDecimal,
    val outstandingAmount: BigDecimal,
    val dueDate: String?,
    val status: String,
    val overdueDays: Int,
    val createdAt: String,
    val creditNoteAmount: BigDecimal = BigDecimal.ZERO
)


data class OwnSupplierDiscrepancyPage(
    val rows: List<OwnSupplierDiscrepancyRow>,
    val totalCount: Int,
    val hasMore: Boolean,
    val nextOffset: Int
)

data class OwnSupplierDiscrepancyRow(
    val kind: String,
    val sourceId: String,
    val lineId: String,
    val sourceReference: String,
    val vendorName: String,
    val purchaseOrderId: String,
    val purchaseOrderNumber: String,
    val goodsReceiptId: String?,
    val goodsReceiptNumber: String?,
    val supplierInvoiceId: String?,
    val supplierInvoiceNumber: String?,
    val invoiceStatus: String,
    val productId: String,
    val productTitle: String,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val invoiceQuantity: Int?,
    val orderedQuantity: Int?,
    val invoiceUnitCost: BigDecimal?,
    val purchaseOrderUnitCost: BigDecimal?,
    val discrepancyCode: String,
    val inspectionStatus: String,
    val inspectionNote: String,
    val inspectionSampleSize: Int?,
    val inspectionSampleBasis: String,
    val inspectionChecklist: List<OwnProcurementInspectionCheck>,
    val receiptEvidence: List<OwnSupplierDiscrepancyReceiptEvidence>,
    val occurredAt: String
)

data class OwnSupplierDiscrepancyReceiptEvidence(
    val goodsReceiptId: String,
    val goodsReceiptNumber: String,
    val goodsReceiptItemId: String,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val inspectionStatus: String
)

data class OwnSupplierClaimPage(
    val claims: List<OwnSupplierClaim>,
    val totalCount: Int,
    val hasMore: Boolean,
    val nextOffset: Int
)

data class OwnSupplierClaim(
    val id: String,
    val claimNumber: String,
    val sourceType: String,
    val sourceId: String,
    val sourceLineId: String,
    val claimType: String,
    val vendorName: String,
    val purchaseOrderId: String,
    val warehouseId: String,
    val productId: String,
    val productTitle: String,
    val rejectedQuantity: Int,
    val sourceReference: String,
    val reason: String,
    val evidenceSummary: String,
    val status: String,
    val supplierReference: String,
    val supplierResponse: String,
    val submittedBy: String,
    val submittedAt: String,
    val updatedAt: String,
    val latestEventType: String,
    val latestEventAt: String
)

data class OwnSupplierClaimEvent(
    val id: String,
    val eventType: String,
    val previousStatus: String,
    val nextStatus: String,
    val reason: String,
    val supplierReference: String,
    val supplierResponse: String,
    val actorId: String,
    val createdAt: String
)

data class OwnSupplierClaimDetail(
    val claim: OwnSupplierClaim,
    val events: List<OwnSupplierClaimEvent>,
    val eventsHasMore: Boolean
)

data class OwnSupplierClaimTransitionInput(
    val claimId: String,
    val targetStatus: String,
    val supplierReference: String,
    val supplierResponse: String,
    val reason: String,
    val expectedUpdatedAt: String
)

data class OwnSupplierDebitNotePage(
    val notes: List<OwnSupplierDebitNote>,
    val totalCount: Int,
    val hasMore: Boolean,
    val nextOffset: Int
)

data class OwnSupplierDebitNote(
    val id: String,
    val debitNoteNumber: String,
    val claimId: String,
    val vendorId: String,
    val vendorName: String,
    val sourceReference: String,
    val documentReference: String,
    val amount: BigDecimal,
    val currencyCode: String,
    val reason: String,
    val evidenceSummary: String,
    val status: String,
    val supplierReference: String,
    val supplierResponse: String,
    val issuedBy: String,
    val issuedAt: String,
    val updatedAt: String,
    val latestEventType: String,
    val latestEventAt: String,
    val payableReconciliation: OwnSupplierDebitNotePayableReconciliation?
)

data class OwnSupplierDebitNotePayableReconciliation(
    val payableId: String,
    val invoiceNumber: String,
    val supplierCreditNoteReference: String,
    val amount: BigDecimal,
    val reconciledAt: String
)

data class OwnSupplierDebitNoteReconcileInput(
    val debitNoteId: String,
    val payableId: String,
    val supplierCreditNoteReference: String,
    val expectedPayableCreditNoteAmount: BigDecimal,
    val expectedPayableUpdatedAt: String,
    val expectedDebitNoteUpdatedAt: String,
    val reason: String
)

data class OwnSupplierDebitNoteEvent(
    val id: String,
    val eventType: String,
    val previousStatus: String,
    val nextStatus: String,
    val reason: String,
    val supplierReference: String,
    val supplierResponse: String,
    val actorId: String,
    val createdAt: String
)

data class OwnSupplierDebitNoteDetail(
    val note: OwnSupplierDebitNote,
    val events: List<OwnSupplierDebitNoteEvent>,
    val eventsHasMore: Boolean
)

data class OwnSupplierDebitNoteCreateInput(
    val claimId: String,
    val amount: BigDecimal,
    val documentReference: String,
    val reason: String,
    val expectedClaimUpdatedAt: String
)

data class OwnSupplierDebitNoteTransitionInput(
    val debitNoteId: String,
    val targetStatus: String,
    val supplierReference: String,
    val supplierResponse: String,
    val reason: String,
    val expectedUpdatedAt: String
)

data class OwnSupplierReturnCasePage(
    val cases: List<OwnSupplierReturnCase>,
    val totalCount: Int,
    val hasMore: Boolean,
    val nextOffset: Int
)

data class OwnSupplierReturnCase(
    val id: String,
    val returnNumber: String,
    val claimId: String,
    val goodsReceiptId: String,
    val goodsReceiptItemId: String,
    val vendorName: String,
    val purchaseOrderId: String,
    val productId: String,
    val productTitle: String,
    val returnQuantity: Int,
    val warehouseId: String,
    val custodyBinId: String,
    val custodyNote: String,
    val reason: String,
    val evidenceSummary: String,
    val status: String,
    val supplierReference: String,
    val supplierResponse: String,
    val requestedBy: String,
    val requestedAt: String,
    val updatedAt: String,
    val latestEventType: String,
    val latestEventAt: String
)

data class OwnSupplierReturnCaseEvent(
    val id: String,
    val eventType: String,
    val previousStatus: String,
    val nextStatus: String,
    val reason: String,
    val supplierReference: String,
    val supplierResponse: String,
    val actorId: String,
    val createdAt: String
)

data class OwnSupplierReturnCaseDetail(
    val returnCase: OwnSupplierReturnCase,
    val events: List<OwnSupplierReturnCaseEvent>,
    val eventsHasMore: Boolean
)

data class OwnSupplierReturnCaseCreateInput(
    val claimId: String,
    val returnQuantity: Int,
    val custodyBinId: String,
    val custodyNote: String,
    val reason: String,
    val expectedClaimUpdatedAt: String
)

data class OwnSupplierReturnCaseTransitionInput(
    val returnCaseId: String,
    val targetStatus: String,
    val supplierReference: String,
    val supplierResponse: String,
    val reason: String,
    val expectedUpdatedAt: String
)

data class OwnSupplierReplacementShipmentPage(
    val shipments: List<OwnSupplierReplacementShipment>,
    val totalCount: Int,
    val hasMore: Boolean,
    val nextOffset: Int
)

data class OwnSupplierReplacementShipment(
    val id: String,
    val shipmentNumber: String,
    val returnCaseId: String,
    val claimId: String,
    val vendorId: String,
    val vendorName: String,
    val productTitle: String,
    val warehouseId: String,
    val expectedQuantity: Int,
    val supplierShipmentReference: String,
    val expectedArrivalDate: String,
    val status: String,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val receiptBinId: String,
    val receiptNote: String,
    val inspectionNote: String,
    val reason: String,
    val evidenceSummary: String,
    val postedGrnNumber: String,
    val postedAt: String,
    val updatedAt: String
)

data class OwnSupplierReplacementShipmentEvent(
    val id: String,
    val eventType: String,
    val previousStatus: String,
    val nextStatus: String,
    val reason: String,
    val evidenceSummary: String,
    val actorId: String,
    val createdAt: String
)

data class OwnSupplierReplacementShipmentDetail(
    val shipment: OwnSupplierReplacementShipment,
    val events: List<OwnSupplierReplacementShipmentEvent>,
    val eventsHasMore: Boolean
)

data class OwnSupplierReplacementShipmentCreateInput(
    val returnCaseId: String,
    val expectedQuantity: Int,
    val supplierShipmentReference: String,
    val expectedArrivalDate: String?,
    val reason: String,
    val expectedReturnUpdatedAt: String
)

data class OwnSupplierReplacementShipmentTransitionInput(
    val shipmentId: String,
    val targetStatus: String,
    val reason: String,
    val expectedUpdatedAt: String
)

data class OwnSupplierReplacementReceiptInput(
    val shipmentId: String,
    val receivedQuantity: Int,
    val receiptBinId: String,
    val receiptNote: String,
    val expectedUpdatedAt: String
)

data class OwnSupplierReplacementStockPostInput(
    val shipmentId: String,
    val binId: String,
    val expectedUpdatedAt: String,
    val reason: String
)

data class OwnSupplierReplacementInspectionInput(
    val shipmentId: String,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val inspectionNote: String,
    val expectedUpdatedAt: String
)

data class OwnSupplierInvoiceSnapshotReconciliation(
    val state: String,
    val invoiceNumber: String,
    val vendorName: String,
    val amount: BigDecimal,
    val dueDate: String?,
    val invoiceDate: String?,
    val invoiceStatus: String,
    val invoiceNumberMatches: Boolean,
    val vendorMatches: Boolean,
    val amountMatches: Boolean,
    val dueDateMatches: Boolean
)

data class OwnSupplierPayableDetail(
    val payable: OwnSupplierPayable,
    val createdBy: String,
    val updatedAt: String,
    val paymentEventTotal: BigDecimal,
    val paymentEventCount: Int,
    val paymentEventDelta: BigDecimal,
    val paymentEventsReconciled: Boolean,
    val invoiceSnapshotReconciliation: OwnSupplierInvoiceSnapshotReconciliation?,
    val creditNoteEventTotal: BigDecimal = BigDecimal.ZERO,
    val creditNoteEventCount: Int = 0,
    val creditNoteEventDelta: BigDecimal = BigDecimal.ZERO,
    val creditNoteEventsReconciled: Boolean = false
)

data class OwnSupplierPayableEventPage(
    val events: List<OwnSupplierPayableEvent>,
    val hasMore: Boolean,
    val nextCreatedAt: String?,
    val nextId: String?
)

data class OwnSupplierPayablePaymentInput(
    val requestId: String,
    val payableId: String,
    val amount: BigDecimal,
    val paymentChannel: String,
    val expectedPaidAmount: BigDecimal,
    val expectedUpdatedAt: String,
    val externalReference: String = "",
    val reason: String
)

data class OwnSupplierPayableCreditNoteInput(
    val requestId: String,
    val payableId: String,
    val amount: BigDecimal,
    val creditNoteReference: String,
    val expectedCreditNoteAmount: BigDecimal,
    val expectedUpdatedAt: String,
    val reason: String
)

data class OwnSupplierPayableEvent(
    val id: String,
    val eventType: String,
    val amount: BigDecimal,
    val reference: String,
    val reason: String,
    val actorId: String,
    val createdAt: String,
    val requestId: String,
    val paymentChannel: String,
    val externalReference: String
)
