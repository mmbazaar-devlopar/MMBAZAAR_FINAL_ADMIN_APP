package com.mmbazaar.admin.feature.ownbusiness.orders.domain

import java.math.BigDecimal
import java.util.Locale

/**
 * Customer-order projection for the Own Orders read-only slice.
 * totalAmount is the customer-facing order snapshot, not cash received or revenue.
 * Source/channel is intentionally absent because the live RPC does not return it.
 */
data class OwnOrderItem(
    val title: String,
    val quantity: Int,
    val selectedSize: String = "",
    val selectedColor: String = ""
)

data class OwnOrderStatusEvent(
    val status: String,
    val at: String
)

data class OwnOrder(
    val id: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val status: String,
    val totalAmount: BigDecimal,
    val createdAt: String,
    val paymentMethod: String,
    val itemCount: Int,
    val items: List<OwnOrderItem> = emptyList(),
    val statusHistory: List<OwnOrderStatusEvent> = emptyList(),
    val deliveryZone: String = "",
    val courierInfo: Map<String, String> = emptyMap(),
    val refundStatus: String = "",
    val refundReason: String = ""
)

data class OwnOrderSummary(val orderCount: Int, val storedOrderTotal: BigDecimal)

data class OwnOrderInternalNote(
    val id: String,
    val note: String,
    val createdBy: String,
    val createdAt: String
)

data class OwnOrderOperationEvent(
    val id: String,
    val eventType: String,
    val actorId: String,
    val reason: String,
    val beforeStateJson: String,
    val afterStateJson: String,
    val createdAt: String
)

data class OwnOrderSavedView(
    val id: String,
    val name: String,
    val statusFilter: String,
    val priorityFilter: String,
    val slaFilter: String,
    val assignedToMe: Boolean,
    val updatedAt: String
)

data class OwnOrderDeliveryException(
    val shipmentId: String,
    val orderId: String,
    val carrier: String,
    val trackingReference: String,
    val shipmentStatus: String,
    val latestOutcome: String,
    val lastAttemptAt: String,
    val evidenceAttachmentId: String?,
    val latestNote: String,
    val attemptCount: Int
)

data class OwnOrderDeliveryExceptionPage(
    val totalCount: Int,
    val rows: List<OwnOrderDeliveryException>
)

data class OwnOrderAttachment(
    val id: String,
    val orderId: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val sha256: String,
    val uploadedBy: String,
    val uploadedAt: String
)

data class OwnOrderAttachmentDownload(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)

data class OwnOrderBulkOperationRow(
    val rowNumber: Int,
    val orderId: String,
    val status: String,
    val reason: String,
    val error: String
)

data class OwnOrderBulkOperationJob(
    val id: String,
    val action: String,
    val status: String,
    val totalRows: Int,
    val eligibleRows: Int,
    val appliedRows: Int,
    val blockedRows: Int,
    val failedRows: Int,
    val rows: List<OwnOrderBulkOperationRow>,
    val createdAt: String = "",
    val completedAt: String? = null
)

data class OwnOrderSlaEvent(
    val id: String,
    val eventType: String,
    val actorId: String,
    val reason: String,
    val beforeStateJson: String,
    val afterStateJson: String,
    val createdAt: String
)

data class OwnOrderSlaSnapshot(
    val orderId: String,
    val dueAt: String?,
    val status: String,
    val isOverdue: Boolean,
    val escalationLevel: Int,
    val version: Long,
    val reason: String,
    val resolvedAt: String?,
    val events: List<OwnOrderSlaEvent>
)

data class OwnOrderSlaQueueRow(
    val orderId: String,
    val dueAt: String,
    val status: String,
    val isOverdue: Boolean,
    val escalationLevel: Int,
    val assigneeId: String?,
    val priority: String,
    val customerName: String,
    val phone: String
)

data class OwnOrderOperationsSnapshot(
    val orderId: String,
    val assigneeId: String?,
    val priority: String,
    val tags: List<String>,
    val version: Long,
    val notes: List<OwnOrderInternalNote>,
    val events: List<OwnOrderOperationEvent>
)


enum class OwnOrderStockOperation {
    RESERVE, RELEASE, CONSUME
}

data class OwnOrderStockReservation(
    val reservationId: String,
    val productId: String,
    val productTitle: String,
    val quantity: Int,
    val status: String,
    val expiresAt: String,
    val createdAt: String,
    val orderItemId: String = ""
)

data class OwnOrderStockEvent(
    val eventId: String,
    val reservationId: String,
    val eventType: String,
    val quantity: Int,
    val actorId: String,
    val reason: String,
    val createdAt: String
)

data class OwnOrderStockAvailability(
    val productId: String,
    val productTitle: String,
    val onHand: Int,
    val reserved: Int,
    val available: Int
)

data class OwnOrderBinReleaseEvent(
    val eventId: String,
    val productId: String,
    val binId: String,
    val quantity: Int,
    val balanceBefore: Int,
    val balanceAfter: Int,
    val reason: String,
    val createdAt: String
)

data class OwnOrderStockSnapshot(
    val orderId: String,
    val reservations: List<OwnOrderStockReservation>,
    val events: List<OwnOrderStockEvent>,
    val stock: List<OwnOrderStockAvailability>,
    val binReleaseEvents: List<OwnOrderBinReleaseEvent> = emptyList()
)

data class OwnOrderLifecycleEvent(
    val eventId: String,
    val fromStatus: String,
    val toStatus: String,
    val eventType: String,
    val version: Long,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnOrderLifecycleSnapshot(
    val orderId: String,
    val status: String,
    val version: Long,
    val canTransition: Boolean,
    val events: List<OwnOrderLifecycleEvent>
)

data class OwnOrderStockOperationResult(
    val status: String,
    val affectedCount: Int = 0,
    val message: String = ""
)

data class OwnCustomerCollectionRecordRequest(
    val requestId: String,
    val amount: BigDecimal,
    val paymentChannel: String,
    val method: String,
    val transactionReference: String,
    val note: String
)

data class OwnCustomerReturnLine(
    val returnItemId: String,
    val orderItemId: String,
    val productId: String,
    val productTitle: String,
    val returnedQuantity: Int,
    val acceptedQuantity: Int?,
    val rejectedQuantity: Int?,
    val condition: String,
    val qcReason: String,
    val qcAt: String
)

data class OwnCustomerReturnReceipt(
    val returnId: String,
    val reason: String,
    val evidenceReference: String,
    val createdBy: String,
    val createdAt: String,
    val items: List<OwnCustomerReturnLine>,
    val evidenceAttachments: List<OwnOrderAttachment> = emptyList()
)

data class OwnCustomerReturnEvent(
    val eventId: String,
    val returnId: String,
    val eventType: String,
    val actorId: String,
    val reason: String,
    val createdAt: String
)

data class OwnCustomerReturnLogisticsLine(
    val orderItemId: String,
    val productId: String,
    val productTitle: String,
    val quantity: Int
)

data class OwnCustomerReturnLogisticsEvent(
    val eventId: String,
    val eventType: String,
    val actorId: String,
    val reason: String,
    val payload: String,
    val createdAt: String
)

data class OwnCustomerReturnLogisticsRequest(
    val logisticsRequestId: String,
    val method: String,
    val status: String,
    val reason: String,
    val carrierName: String,
    val trackingReference: String,
    val pickupScheduledAt: String,
    val warehouseReceiptReference: String,
    val linkedReturnId: String,
    val version: Long,
    val createdAt: String,
    val items: List<OwnCustomerReturnLogisticsLine>,
    val events: List<OwnCustomerReturnLogisticsEvent>,
    val eventHistoryTruncated: Boolean = false,
    val eventTotalCount: Int = events.size
)

data class OwnCustomerReturnSnapshot(
    val orderId: String,
    val returns: List<OwnCustomerReturnReceipt>,
    val events: List<OwnCustomerReturnEvent>,
    val evidenceHistoryTruncated: Boolean = false,
    val evidenceHistoryTotalCount: Int = 0,
    val logisticsRequests: List<OwnCustomerReturnLogisticsRequest> = emptyList(),
    val logisticsHistoryTruncated: Boolean = false,
    val logisticsHistoryTotalCount: Int = logisticsRequests.size
)

data class OwnCustomerReturnLineRequest(
    val orderItemId: String,
    val returnedQuantity: Int
)

data class OwnCustomerReturnQcLineRequest(
    val returnItemId: String,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val condition: String,
    val reason: String
)

data class OwnRefundCollectionEligibility(
    val collectionId: String,
    val amountCollected: BigDecimal,
    val method: String,
    val paymentChannel: String,
    val transactionReference: String,
    val receivedAt: String,
    val refundedAmount: BigDecimal,
    val refundableBalance: BigDecimal
)

data class OwnCustomerRefundRecord(
    val refundId: String,
    val returnId: String,
    val collectionId: String,
    val amount: BigDecimal,
    val method: String,
    val paymentChannel: String,
    val transactionReference: String,
    val reason: String,
    val recordedBy: String,
    val processedAt: String
)

data class OwnCustomerRefundApprovalEvent(
    val eventId: String,
    val eventType: String,
    val actorId: String,
    val reason: String,
    val createdAt: String
)

data class OwnCustomerRefundApprovalItemAllocation(
    val returnItemId: String,
    val acceptedQuantity: Int,
    val itemRefundAmount: BigDecimal,
    val discountDeduction: BigDecimal,
    val reason: String
)

data class OwnCustomerRefundApproval(
    val approvalRequestId: String,
    val requestId: String,
    val returnId: String,
    val collectionId: String,
    val amount: BigDecimal,
    val method: String,
    val paymentChannel: String,
    val reason: String,
    val requestedBy: String,
    val status: String,
    val approvedBy: String,
    val decisionReason: String,
    val decidedAt: String,
    val executedRefundId: String,
    val version: Long,
    val createdAt: String,
    val itemAllocations: List<OwnCustomerRefundApprovalItemAllocation> = emptyList(),
    val deliveryRefundAmount: BigDecimal = BigDecimal.ZERO,
    val feeRefundAmount: BigDecimal = BigDecimal.ZERO,
    val otherAdjustmentAmount: BigDecimal = BigDecimal.ZERO,
    val allocationReason: String = "",
    val events: List<OwnCustomerRefundApprovalEvent>,
    val eventHistoryTruncated: Boolean = false,
    val eventTotalCount: Int = events.size
)

data class OwnCustomerRefundApprovalRequest(
    val requestId: String,
    val returnId: String,
    val collectionId: String,
    val amount: BigDecimal,
    val method: String,
    val paymentChannel: String,
    val reason: String,
    val itemAllocations: List<OwnCustomerRefundApprovalItemAllocation>,
    val deliveryRefundAmount: BigDecimal,
    val feeRefundAmount: BigDecimal,
    val otherAdjustmentAmount: BigDecimal,
    val allocationReason: String
)

data class OwnOrderRefundEligibilitySnapshot(
    val orderId: String,
    val collections: List<OwnRefundCollectionEligibility>,
    val refunds: List<OwnCustomerRefundRecord>,
    val approvals: List<OwnCustomerRefundApproval> = emptyList(),
    val approvalsTruncated: Boolean = false,
    val approvalsTotalCount: Int = approvals.size
)

data class OwnCustomerRefundRequest(
    val requestId: String,
    val approvalRequestId: String,
    val returnId: String,
    val collectionId: String,
    val amount: BigDecimal,
    val method: String,
    val paymentChannel: String,
    val transactionReference: String,
    val reason: String
)

data class OwnOrderStockConsumptionLink(
    val consumptionLinkId: String,
    val reservationId: String,
    val orderItemId: String,
    val productId: String,
    val productTitle: String,
    val consumedQuantity: Int,
    val recoveredQuantity: Int,
    val outstandingQuantity: Int,
    val unitCostSnapshot: BigDecimal
)

data class OwnOrderStockRecoveryItem(
    val consumptionLinkId: String,
    val productId: String,
    val outstandingBefore: Int,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val condition: String,
    val note: String,
    val inventoryAdjustmentId: String,
    val qcAt: String,
    val binId: String = ""
)

data class OwnOrderStockRecoveryReceipt(
    val receiptId: String,
    val source: String,
    val reason: String,
    val evidenceReference: String,
    val createdBy: String,
    val createdAt: String,
    val items: List<OwnOrderStockRecoveryItem>
)

data class OwnOrderStockRecoverySnapshot(
    val orderId: String,
    val consumptions: List<OwnOrderStockConsumptionLink>,
    val receipts: List<OwnOrderStockRecoveryReceipt>,
    val binMovements: List<OwnOrderBinStockMovement> = emptyList()
)

data class OwnOrderBinStockMovement(
    val eventId: String,
    val eventType: String,
    val productId: String,
    val quantity: Int,
    val fromBinId: String,
    val fromBinName: String,
    val fromBinCode: String,
    val fromWarehouseName: String,
    val toBinId: String,
    val toBinName: String,
    val toBinCode: String,
    val toWarehouseName: String,
    val reason: String,
    val createdAt: String
)

data class OwnOrderBinAssignment(
    val productId: String,
    val binId: String,
    val quantity: Int
)

data class OwnOrderStockRecoveryLineRequest(
    val consumptionLinkId: String,
    val receivedQuantity: Int,
    val acceptedQuantity: Int,
    val condition: String,
    val note: String,
    val binId: String? = null
)

data class OwnOrderStockRecoveryRequest(
    val idempotencyKey: String,
    val source: String,
    val reason: String,
    val evidenceReference: String,
    val items: List<OwnOrderStockRecoveryLineRequest>
)

data class OwnOrderCancellationSnapshot(
    val orderId: String,
    val cancelled: Boolean,
    val fromStatus: String,
    val reason: String,
    val releasedReservationCount: Int,
    val expiredReservationCount: Int,
    val actorId: String,
    val createdAt: String
)

data class OwnOrderShipment(
    val shipmentId: String,
    val orderId: String,
    val carrierType: String,
    val carrierName: String,
    val carrierContact: String,
    val trackingReference: String,
    val trackingUrl: String,
    val dispatchNote: String,
    val dispatchEvidenceReference: String,
    val status: String,
    val version: Long,
    val dispatchedAt: String,
    val deliveredAt: String,
    val deliveryProofReference: String,
    val receivedBy: String,
    val deliveryProofAttachmentId: String = "",
    val courierId: String = "",
    val courierCoverageId: String = "",
    val courierSnapshot: String = "",
    val courierCoverageSnapshot: String = "",
    val quotedDeliveryFee: BigDecimal? = null,
    val quotedRemoteAreaSurcharge: BigDecimal? = null,
    val quotedDeliveryTotal: BigDecimal? = null,
    val customerConsentChannel: String = "",
    val customerConsentReference: String = "",
    val customerConsentedAt: String = ""
)

data class OwnOrderShipmentEvent(
    val eventId: String,
    val eventType: String,
    val actorId: String,
    val reason: String,
    val createdAt: String
)

data class OwnOrderShipmentPackageDraft(
    val packageLabel: String,
    val trackingReference: String,
    val weightGrams: Int?,
    val lengthMm: Int?,
    val widthMm: Int?,
    val heightMm: Int?
)

data class OwnOrderShipmentPackageItem(
    val orderItemId: String,
    val productId: String,
    val productTitle: String,
    val quantity: Int,
    val unitPrice: BigDecimal?
)

data class OwnOrderShipmentPackageContentDraft(
    val orderItemId: String,
    val quantity: Int
)

data class OwnOrderShipmentPackageAttempt(
    val attemptId: String,
    val attemptNumber: Int,
    val outcome: String,
    val recipientName: String,
    val evidenceReference: String,
    val note: String,
    val reason: String,
    val attemptedAt: String
)

data class OwnPackageRtoReattemptAttempt(
    val attemptId: String,
    val attemptNumber: Int,
    val outcome: String,
    val recipientName: String,
    val receiverPhone: String,
    val evidenceReference: String,
    val note: String,
    val reason: String,
    val attemptedAt: String
)

data class OwnPackageRtoReattempt(
    val reattemptId: String,
    val manifestId: String,
    val manifestCode: String,
    val reattemptNumber: Int,
    val trackingReference: String,
    val status: String,
    val version: Long,
    val reason: String,
    val createdAt: String,
    val pickupConfirmedAt: String,
    val pickupConfirmationReference: String,
    val dispatchedAt: String = "",
    val dispatchReference: String = "",
    val deliveredAt: String = "",
    val deliveryProofReference: String = "",
    val receivedBy: String = "",
    val returnedAt: String = "",
    val attempts: List<OwnPackageRtoReattemptAttempt> = emptyList(),
    val trackingEvents: List<OwnOrderShipmentTrackingEvent> = emptyList(),
    val attemptHistoryTruncated: Boolean = false,
    val trackingHistoryTruncated: Boolean = false,
    val attemptTotalCount: Int = attempts.size,
    val trackingEventTotalCount: Int = trackingEvents.size
)

data class OwnOrderShipmentPackage(
    val packageId: String,
    val packageNumber: Int,
    val packageLabel: String,
    val trackingReference: String,
    val weightGrams: Int?,
    val lengthMm: Int?,
    val widthMm: Int?,
    val heightMm: Int?,
    val status: String,
    val version: Long,
    val deliveredAt: String,
    val deliveryProofReference: String,
    val receivedBy: String,
    val returnedAt: String,
    /** Effective outcome uses the latest courier reattempt when one exists; status remains the original package row. */
    val effectiveStatus: String = status,
    val effectiveTrackingReference: String = trackingReference,
    val effectiveDeliveredAt: String = deliveredAt,
    val effectiveDeliveryProofReference: String = deliveryProofReference,
    val effectiveReceivedBy: String = receivedBy,
    val effectiveReturnedAt: String = returnedAt,
    val effectiveReattemptId: String = "",
    val attempts: List<OwnOrderShipmentPackageAttempt> = emptyList(),
    val items: List<OwnOrderShipmentPackageItem> = emptyList(),
    val rtoReturnId: String = "",
    val reattempts: List<OwnPackageRtoReattempt> = emptyList()
)

data class OwnOrderShipmentTrackingEvent(
    val eventId: String,
    val source: String,
    val providerEventId: String,
    val eventType: String,
    val eventLocation: String,
    val description: String,
    val occurredAt: String,
    val recordedAt: String,
    val packageId: String = "",
    val packageNumber: Int? = null,
    val packageLabel: String = "",
    val packageReattemptId: String = ""
)

data class OwnOrderDeliveryAttempt(
    val attemptId: String,
    val attemptNumber: Int,
    val outcome: String,
    val recipientName: String,
    val receiverPhone: String,
    val evidenceReference: String,
    val note: String,
    val reason: String,
    val actorId: String,
    val attemptedAt: String,
    val evidenceAttachmentId: String = ""
)

data class OwnCourierClaimEvidence(
    val attachmentId: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val sha256: String,
    val uploadedAt: String
)

data class OwnCourierClaimEvent(
    val eventId: String,
    val eventType: String,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnCourierClaim(
    val id: String,
    val claimCode: String,
    val orderId: String,
    val shipmentId: String,
    val courierId: String,
    val claimType: String,
    val status: String,
    val requestedAmount: BigDecimal,
    val approvedAmount: BigDecimal?,
    val recoveredAmount: BigDecimal,
    val currencyCode: String,
    val reason: String,
    val decisionNote: String,
    val version: Long,
    val submittedAt: String,
    val updatedAt: String,
    val evidence: List<OwnCourierClaimEvidence>,
    val events: List<OwnCourierClaimEvent>
)

data class OwnOrderShipmentSnapshot(
    val orderId: String,
    val shipment: OwnOrderShipment?,
    val events: List<OwnOrderShipmentEvent>,
    val attempts: List<OwnOrderDeliveryAttempt>,
    val trackingEvents: List<OwnOrderShipmentTrackingEvent> = emptyList(),
    val courierClaims: List<OwnCourierClaim> = emptyList(),
    val packages: List<OwnOrderShipmentPackage> = emptyList(),
    val reattemptHistoryTruncated: Boolean = false,
    val reattemptHistoryTotalCount: Int = 0
)

data class OwnOrderShipmentDraft(
    val carrierType: String,
    val carrierName: String,
    val carrierContact: String,
    val trackingReference: String,
    val trackingUrl: String,
    val dispatchNote: String,
    val courierId: String? = null,
    val courierCoverageId: String? = null,
    val customerConsentChannel: String = "",
    val customerConsentReference: String = ""
)

data class OwnOrderFulfilmentItem(
    val orderItemId: String,
    val productId: String,
    val productTitle: String,
    val expectedQuantity: Int,
    val pickedQuantity: Int,
    val qcStatus: String,
    val qcNote: String,
    val pickedAt: String,
    val qcAt: String
)

data class OwnOrderPackCheck(
    val checkKey: String,
    val label: String,
    val required: Boolean,
    val checked: Boolean,
    val note: String,
    val checkedAt: String
)

data class OwnOrderFulfilmentEvent(
    val eventId: String,
    val eventType: String,
    val orderItemId: String,
    val checkKey: String,
    val actorId: String,
    val reason: String,
    val createdAt: String
)

data class OwnOrderFulfilmentSnapshot(
    val orderId: String,
    val phase: String,
    val version: Long,
    val items: List<OwnOrderFulfilmentItem>,
    val checks: List<OwnOrderPackCheck>,
    val events: List<OwnOrderFulfilmentEvent>
)

data class OwnOrderDetailLine(
    val orderItemId: String,
    val itemIndex: Int,
    val productId: String,
    val productTitle: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val lineTotal: BigDecimal
)

data class OwnOrderDestinationEvent(
    val previousSnapshot: String,
    val nextSnapshot: String,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnOrderAttributionTouch(
    val id: String,
    val campaignId: String,
    val channel: String,
    val source: String,
    val medium: String,
    val utmSource: String,
    val utmMedium: String,
    val utmCampaign: String,
    val utmTerm: String,
    val utmContent: String,
    val landingPageUrl: String,
    val evidenceReference: String,
    val attributionMethod: String,
    val reason: String,
    val capturedBy: String,
    val capturedAt: String
)

data class OwnOrderAttributionTouchDraft(
    val requestId: String,
    val campaignId: String?,
    val channel: String,
    val source: String,
    val medium: String,
    val utmSource: String,
    val utmMedium: String,
    val utmCampaign: String,
    val utmTerm: String,
    val utmContent: String,
    val landingPageUrl: String,
    val evidenceReference: String,
    val reason: String
)

data class OwnOrderDetail(
    val orderId: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val deliveryDistrict: String = "",
    val deliveryArea: String = "",
    val deliveryPostalCode: String = "",
    val deliveryDestinationVersion: Long = 1L,
    val destinationEvents: List<OwnOrderDestinationEvent> = emptyList(),
    val notes: String,
    val status: String,
    val paymentMethod: String,
    val source: String,
    val orderSource: String,
    val createdAt: String,
    val updatedAt: String,
    val subtotal: BigDecimal,
    val discount: BigDecimal,
    val tax: BigDecimal,
    val deliveryCharge: BigDecimal,
    val payableAmount: BigDecimal,
    val totalAmount: BigDecimal,
    val items: List<OwnOrderDetailLine>,
    val lifecycle: OwnOrderLifecycleSnapshot,
    val stock: OwnOrderStockSnapshot,
    val fulfilment: OwnOrderFulfilmentSnapshot,
    val shipment: OwnOrderShipmentSnapshot,
    val cancellation: OwnOrderCancellationSnapshot,
    val stockRecovery: OwnOrderStockRecoverySnapshot,
    val customerReturns: OwnCustomerReturnSnapshot,
    val attributionTouches: List<OwnOrderAttributionTouch> = emptyList(),
    val attributionTouchCount: Int = attributionTouches.size,
    val attributionHistoryTruncated: Boolean = false,
    val attributionEligible: Boolean = false
)

data class OwnOrderIntakeLine(
    val productId: String,
    val quantity: Int
)

data class OwnManualOrderRequest(
    val idempotencyKey: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val deliveryDistrict: String,
    val deliveryArea: String,
    val deliveryPostalCode: String,
    val notes: String,
    val paymentMethod: String,
    val items: List<OwnOrderIntakeLine>
)

data class OwnManualOrderResult(
    val orderId: String,
    val status: String,
    val itemCount: Int,
    val subtotal: BigDecimal,
    val totalAmount: BigDecimal,
    val idempotentReplay: Boolean
)

interface OwnOrderRepository {
    suspend fun fetchOrders(): List<OwnOrder>

    /** Bounded page for the Own queue. The default keeps existing test/fake adapters source-compatible. */
    suspend fun fetchOrdersPage(offset: Int, limit: Int): List<OwnOrder> {
        require(offset >= 0) { "Order page offset cannot be negative." }
        require(limit in 1..100) { "Order page size must be between 1 and 100." }
        return fetchOrders().drop(offset).take(limit)
    }

    /** Server-filtered Own OMS queue search; implementations should preserve stable page ordering. */
    suspend fun fetchOrdersPage(query: String, status: String, offset: Int, limit: Int): List<OwnOrder> =
        fetchOrdersPage(offset, limit)
    suspend fun fetchOrdersPage(
        query: String, status: String, priority: String, assignedToMe: Boolean,
        slaFilter: String, offset: Int, limit: Int
    ): List<OwnOrder> = fetchOrdersPage(query, status, offset, limit)

    suspend fun fetchSummary(): OwnOrderSummary
    suspend fun fetchOrderOperations(orderId: String): OwnOrderOperationsSnapshot
    suspend fun updateOrderOperations(
        orderId: String, assigneeId: String?, assignToMe: Boolean, priority: String, tags: List<String>,
        expectedVersion: Long, reason: String
    ): OwnOrderOperationsSnapshot
    suspend fun addOrderInternalNote(orderId: String, note: String): OwnOrderOperationsSnapshot
    suspend fun fetchOrderSla(orderId: String): OwnOrderSlaSnapshot
    suspend fun setOrderSla(orderId: String, dueAt: String, expectedVersion: Long, reason: String): OwnOrderSlaSnapshot
    suspend fun escalateOrderSla(orderId: String, expectedVersion: Long, reason: String): OwnOrderSlaSnapshot
    suspend fun resolveOrderSla(orderId: String, resolved: Boolean, expectedVersion: Long, reason: String): OwnOrderSlaSnapshot
    suspend fun fetchOrderSlaQueue(filter: String, offset: Int, limit: Int): List<OwnOrderSlaQueueRow>
    suspend fun previewOrderBulkOperation(orderIds: List<String>, action: String, payload: Map<String, String>): OwnOrderBulkOperationJob
    suspend fun applyOrderBulkOperation(jobId: String): OwnOrderBulkOperationJob
    suspend fun fetchOrderBulkOperation(jobId: String): OwnOrderBulkOperationJob
    suspend fun fetchOrderBulkOperationHistory(limit: Int): List<OwnOrderBulkOperationJob>
    suspend fun fetchDeliveryExceptions(query: String, outcome: String, offset: Int, limit: Int): OwnOrderDeliveryExceptionPage
    suspend fun exportOrderBulkOperationCsv(jobId: String): String
    suspend fun fetchOrderAttachments(orderId: String): List<OwnOrderAttachment>
    suspend fun uploadOrderAttachment(orderId: String, fileName: String, mimeType: String, bytes: ByteArray): OwnOrderAttachment
    suspend fun downloadOrderAttachment(attachmentId: String): OwnOrderAttachmentDownload
    suspend fun fetchOwnOrderSavedViews(): List<OwnOrderSavedView>
    suspend fun saveOwnOrderSavedView(
        name: String, status: String, priority: String, slaFilter: String, assignedToMe: Boolean
    ): OwnOrderSavedView
    suspend fun deleteOwnOrderSavedView(viewId: String)
    suspend fun exportOwnOrders(
        status: String, from: String?, to: String?, columns: List<String>,
        includePii: Boolean, reason: String
    ): String
    suspend fun exportOwnRefundApprovalAudit(
        orderId: String, from: String?, to: String?, reason: String
    ): String {
        throw UnsupportedOperationException("Own refund approval audit export is unavailable")
    }

    suspend fun createManualOrder(request: OwnManualOrderRequest): OwnManualOrderResult {
        throw UnsupportedOperationException("Own manual order intake is unavailable")
    }

    suspend fun recordOwnOrderAttributionTouch(
        orderId: String, draft: OwnOrderAttributionTouchDraft
    ): String {
        throw UnsupportedOperationException("Own order attribution capture is unavailable")
    }

    suspend fun fetchOrderDetail(orderId: String): OwnOrderDetail {
        throw UnsupportedOperationException("Own order detail is unavailable")
    }

    suspend fun fetchOrderFulfilment(orderId: String): OwnOrderFulfilmentSnapshot {
        throw UnsupportedOperationException("Own order fulfilment is unavailable")
    }

    suspend fun startOrderPicking(orderId: String): OwnOrderFulfilmentSnapshot {
        throw UnsupportedOperationException("Own order picking is unavailable")
    }

    suspend fun updatePickedQuantity(
        orderId: String, orderItemId: String, quantity: Int, expectedVersion: Long, reason: String
    ): OwnOrderFulfilmentSnapshot {
        throw UnsupportedOperationException("Own picked quantity update is unavailable")
    }

    suspend fun updatePackCheck(
        orderId: String, checkKey: String, checked: Boolean, expectedVersion: Long, note: String
    ): OwnOrderFulfilmentSnapshot {
        throw UnsupportedOperationException("Own pack checklist update is unavailable")
    }

    suspend fun recordOrderQc(
        orderId: String, passed: Boolean, expectedVersion: Long, reason: String
    ): OwnOrderFulfilmentSnapshot {
        throw UnsupportedOperationException("Own order QC is unavailable")
    }

    suspend fun completeOrderPacking(
        orderId: String, expectedLifecycleVersion: Long,
        expectedFulfilmentVersion: Long, reason: String
    ): OwnOrderFulfilmentSnapshot {
        throw UnsupportedOperationException("Own order packing completion is unavailable")
    }

    suspend fun fetchOrderShipment(orderId: String): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own order shipment is unavailable")
    }

    suspend fun saveOrderShipment(
        orderId: String, expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long, draft: OwnOrderShipmentDraft
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own shipment preparation is unavailable")
    }

    suspend fun dispatchOwnOrderShipment(
        orderId: String, expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long, reason: String, evidenceReference: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own shipment dispatch is unavailable")
    }

    suspend fun recordDeliveryAttempt(
        orderId: String, expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long, outcome: String,
        recipientName: String, receiverPhone: String,
        evidenceReference: String, note: String, reason: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own delivery attempt recording is unavailable")
    }

    suspend fun createOwnPackageRtoReturn(
        orderId: String, packageId: String, expectedPackageVersion: Long,
        reason: String, evidenceReference: String
    ): String {
        throw UnsupportedOperationException("Own package RTO return intake is unavailable")
    }

    suspend fun createOwnPackageRtoReattempt(
        orderId: String, packageId: String, expectedPackageVersion: Long,
        trackingReference: String, routeCode: String, pickupScheduledAt: String,
        notes: String, reason: String
    ): String {
        throw UnsupportedOperationException("Own package RTO reattempt is unavailable")
    }

    suspend fun recordOwnPackageRtoReattemptTrackingEvent(
        orderId: String, reattemptId: String, expectedVersion: Long,
        eventType: String, eventLocation: String, description: String, occurredAt: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own package reattempt tracking is unavailable")
    }

    suspend fun dispatchOwnPackageRtoReattempt(
        orderId: String, reattemptId: String, expectedVersion: Long,
        dispatchReference: String, reason: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own package reattempt dispatch is unavailable")
    }

    suspend fun recordOwnPackageRtoReattemptAttempt(
        orderId: String, reattemptId: String, expectedVersion: Long, outcome: String,
        recipientName: String, receiverPhone: String, evidenceReference: String, note: String, reason: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own package reattempt delivery attempt is unavailable")
    }

    suspend fun setOwnOrderPackageContents(
        orderId: String, expectedShipmentVersion: Long, packageId: String,
        items: List<OwnOrderShipmentPackageContentDraft>, reason: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own package contents allocation is unavailable")
    }

    suspend fun recordOwnPackageDeliveryAttempt(
        orderId: String, expectedLifecycleVersion: Long, expectedShipmentVersion: Long,
        packageId: String, expectedPackageVersion: Long, outcome: String,
        recipientName: String, receiverPhone: String, evidenceReference: String,
        note: String, reason: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own package delivery attempt recording is unavailable")
    }

    suspend fun recordOwnPackageTrackingEvent(
        orderId: String, packageId: String, expectedPackageVersion: Long, eventType: String,
        eventLocation: String, description: String, occurredAt: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own package tracking event recording is unavailable")
    }

    suspend fun addOwnShipmentPackages(
        orderId: String, expectedShipmentVersion: Long, packages: List<OwnOrderShipmentPackageDraft>, reason: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own shipment package registration is unavailable")
    }

    suspend fun recordOwnShipmentTrackingEvent(
        orderId: String, expectedShipmentVersion: Long, eventType: String,
        eventLocation: String, description: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own shipment tracking event recording is unavailable")
    }

    suspend fun updateOwnOrderDeliveryDestination(
        orderId: String, expectedVersion: Long, district: String, area: String,
        postalCode: String, reason: String
    ): OwnOrderDetail {
        throw UnsupportedOperationException("Own order destination amendment is unavailable")
    }

    suspend fun createOwnCourierClaim(
        orderId: String, shipmentId: String, claimType: String, requestedAmount: BigDecimal,
        currencyCode: String, reason: String, evidenceAttachmentIds: List<String>
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own courier claim submission is unavailable")
    }

    suspend fun transitionOwnCourierClaim(
        orderId: String, claimId: String, expectedVersion: Long, targetStatus: String,
        approvedAmount: BigDecimal?, decisionNote: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own courier claim decision is unavailable")
    }

    suspend fun recordOwnCourierClaimRecovery(
        orderId: String, claimId: String, expectedVersion: Long, recoveredAmount: BigDecimal,
        reference: String, reason: String
    ): OwnOrderShipmentSnapshot {
        throw UnsupportedOperationException("Own courier claim recovery is unavailable")
    }

    suspend fun fetchOrderCancellation(orderId: String): OwnOrderCancellationSnapshot {
        throw UnsupportedOperationException("Own order cancellation history is unavailable")
    }

    suspend fun cancelOwnOrder(
        orderId: String, expectedStatus: String, expectedVersion: Long, reason: String
    ): OwnOrderCancellationSnapshot {
        throw UnsupportedOperationException("Own order cancellation is unavailable")
    }

    suspend fun fetchOwnOrderStockRecovery(orderId: String): OwnOrderStockRecoverySnapshot {
        throw UnsupportedOperationException("Own stock recovery projection is unavailable")
    }

    suspend fun receiveOwnOrderStockRecovery(
        orderId: String, request: OwnOrderStockRecoveryRequest
    ): OwnOrderStockRecoverySnapshot {
        throw UnsupportedOperationException("Own stock recovery receiving is unavailable")
    }

    suspend fun fetchOwnOrderReturns(orderId: String): OwnCustomerReturnSnapshot {
        throw UnsupportedOperationException("Own customer returns are unavailable")
    }

    suspend fun createOwnCustomerReturn(
        orderId: String, requestId: String, reason: String,
        evidenceReference: String, items: List<OwnCustomerReturnLineRequest>,
        evidenceAttachmentIds: List<String> = emptyList()
    ): OwnCustomerReturnSnapshot {
        throw UnsupportedOperationException("Own customer return intake is unavailable")
    }

    suspend fun createOwnCustomerReturnLogisticsRequest(
        orderId: String, requestId: String, method: String, reason: String,
        items: List<OwnCustomerReturnLineRequest>
    ): OwnCustomerReturnSnapshot {
        throw UnsupportedOperationException("Own customer return logistics is unavailable")
    }

    suspend fun transitionOwnCustomerReturnLogistics(
        orderId: String, logisticsRequestId: String, expectedVersion: Long, targetStatus: String,
        carrierName: String, trackingReference: String, pickupScheduledAt: String,
        warehouseReceiptReference: String, reason: String
    ): OwnCustomerReturnSnapshot {
        throw UnsupportedOperationException("Own customer return logistics transition is unavailable")
    }

    suspend fun recordOwnCustomerReturnQc(
        returnId: String, items: List<OwnCustomerReturnQcLineRequest>
    ): OwnCustomerReturnSnapshot {
        throw UnsupportedOperationException("Own customer return QC is unavailable")
    }

    suspend fun fetchOwnOrderRefundEligibility(orderId: String): OwnOrderRefundEligibilitySnapshot {
        throw UnsupportedOperationException("Own refund eligibility is unavailable")
    }

    suspend fun requestOwnCustomerRefundApproval(
        orderId: String, request: OwnCustomerRefundApprovalRequest
    ): OwnOrderRefundEligibilitySnapshot {
        throw UnsupportedOperationException("Own refund approval requests are unavailable")
    }

    suspend fun decideOwnCustomerRefundApproval(
        orderId: String, approvalRequestId: String, expectedVersion: Long,
        decision: String, reason: String
    ): OwnOrderRefundEligibilitySnapshot {
        throw UnsupportedOperationException("Own refund approval decisions are unavailable")
    }

    suspend fun recordOwnCustomerRefund(
        orderId: String, request: OwnCustomerRefundRequest
    ): OwnOrderRefundEligibilitySnapshot {
        throw UnsupportedOperationException("Own customer refund recording is unavailable")
    }

    suspend fun recordOwnCustomerCollection(
        orderId: String, request: OwnCustomerCollectionRecordRequest
    ): String {
        throw UnsupportedOperationException("Own customer collection recording is unavailable")
    }

    suspend fun fetchOrderStockSnapshot(orderId: String): OwnOrderStockSnapshot {
        throw UnsupportedOperationException("Own order reservation history is unavailable")
    }

    suspend fun fetchOrderLifecycle(orderId: String): OwnOrderLifecycleSnapshot {
        throw UnsupportedOperationException("Own order lifecycle is unavailable")
    }

    suspend fun transitionOrderStatus(
        orderId: String,
        expectedStatus: String,
        expectedVersion: Long,
        nextStatus: String,
        reason: String
    ): OwnOrderLifecycleSnapshot {
        throw UnsupportedOperationException("Own order lifecycle transition is unavailable")
    }

    /** Own-only stock reservation. Default methods preserve compatibility with read-only adapters. */
    suspend fun reserveOrderStock(orderId: String, ttlMinutes: Int = 30): OwnOrderStockOperationResult {
        throw UnsupportedOperationException("Own order stock reservation is unavailable")
    }

    suspend fun releaseOrderStock(orderId: String, reason: String): OwnOrderStockOperationResult {
        throw UnsupportedOperationException("Own order stock release is unavailable")
    }

    suspend fun consumeOrderStock(orderId: String, assignments: List<OwnOrderBinAssignment>): OwnOrderStockOperationResult {
        throw UnsupportedOperationException("Own order stock consumption is unavailable")
    }
}

object OwnOrderFilter {
    fun filter(orders: List<OwnOrder>, query: String, status: String = "all"): List<OwnOrder> {
        val normalizedQuery = query.trim().lowercase(Locale.ROOT)
        val normalizedStatus = status.trim().lowercase(Locale.ROOT)
        return orders.filter { order ->
            (normalizedStatus == "all" || order.status.trim().lowercase(Locale.ROOT) == normalizedStatus) &&
                (normalizedQuery.isEmpty() ||
                    order.id.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                    order.customerName.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                    order.phone.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                    order.address.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                    order.items.any { it.title.lowercase(Locale.ROOT).contains(normalizedQuery) })
        }
    }
}
