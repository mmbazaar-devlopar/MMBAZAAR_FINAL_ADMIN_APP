package com.mmbazaar.admin.feature.supplier.domain

import java.math.BigDecimal

data class SupplierOrderLine(
    val title: String,
    val quantity: Int,
    val size: String = "",
    val color: String = "",
    val supplierDeliveryCharge: BigDecimal = BigDecimal.ZERO
)

data class SupplierOrderQueueItem(
    val orderId: String,
    val supplierId: String,
    val supplierName: String,
    val supplierWhatsapp: String,
    val supplierOrderId: String,
    val supplierStatus: String,
    val courier: String,
    val trackingId: String,
    val note: String,
    val updatedAt: String,
    val customerName: String,
    val customerPhone: String,
    val customerAddress: String,
    val orderStatus: String,
    val orderCreatedAt: String,
    val items: List<SupplierOrderLine>
) {
    val itemQuantity: Int get() = items.sumOf { it.quantity }
    val supplierDeliveryChargeTotal: BigDecimal get() = items.fold(BigDecimal.ZERO) { total, item -> total + item.supplierDeliveryCharge.multiply(BigDecimal.valueOf(item.quantity.toLong())) }
    val productSummary: String get() = items.joinToString("\n") { line ->
        val charge = if (line.supplierDeliveryCharge > BigDecimal.ZERO) " • পণ্য ডেলিভারি ৳${line.supplierDeliveryCharge.toPlainString()}/টি" else ""
        "• ${line.title} × ${line.quantity}$charge"
    }
}


data class SupplierFulfillmentEvent(
    val id: String,
    val orderId: String,
    val supplierId: String,
    val previousStatus: String,
    val newStatus: String,
    val supplierOrderId: String,
    val courier: String,
    val trackingId: String,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class SupplierFulfillmentEvidence(
    val evidenceId: String,
    val orderId: String,
    val supplierId: String,
    val supplierOrderId: String,
    val evidenceType: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val sha256: String,
    val storageObjectPath: String,
    val note: String,
    val verifiedAt: String,
    val uploadedBy: String,
    val createdAt: String
)

interface SupplierOrderRepository {
    suspend fun fetchQueue(): List<SupplierOrderQueueItem>
    suspend fun fetchFulfillmentEvidence(orderId: String, supplierId: String): List<SupplierFulfillmentEvidence> = emptyList()
    suspend fun transitionFulfillmentStatus(
        orderId: String, supplierId: String, newStatus: String,
        supplierOrderId: String, courier: String, trackingId: String, reason: String
    ): SupplierFulfillmentEvent {
        throw UnsupportedOperationException("Supplier fulfilment lifecycle transitions are not supported by this repository.")
    }
    suspend fun fetchFulfillmentLifecycleEvents(orderId: String, supplierId: String): List<SupplierFulfillmentEvent> = emptyList()

    suspend fun uploadFulfillmentEvidence(
        orderId: String,
        supplierId: String,
        supplierOrderId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        evidenceType: String,
        note: String
    ): SupplierFulfillmentEvidence {
        throw UnsupportedOperationException("Supplier fulfilment evidence upload is not supported by this repository.")
    }

    suspend fun createFulfillmentEvidenceSignedUrl(objectPath: String): String {
        throw UnsupportedOperationException("Supplier fulfilment evidence preview is not supported by this repository.")
    }

    suspend fun updateTrackingDetails(
        orderId: String,
        supplierId: String,
        supplierOrderId: String,
        courier: String,
        trackingId: String,
        note: String
    ) {
        throw UnsupportedOperationException("Supplier tracking updates are not supported by this repository.")
    }
    suspend fun fetchQueuePage(orderOffset: Int, orderLimit: Int = 50): SupplierOrderQueuePage {
        require(orderOffset >= 0 && orderLimit in 1..100)
        val all = fetchQueue()
        val page = all.drop(orderOffset).take(orderLimit)
        return SupplierOrderQueuePage(page, orderOffset + page.size, orderOffset + page.size < all.size)
    }
}


data class SupplierOrderQueuePage(
    val rows: List<SupplierOrderQueueItem>,
    val nextOrderOffset: Int,
    val hasMore: Boolean
)
