package com.mmbazaar.admin.feature.resellerbusiness.orders.domain

import java.math.BigDecimal


data class ResellerCustomerCollectionEvidence(
    val evidenceId: String,
    val collectionEventId: String,
    val orderId: String,
    val resellerId: String,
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


data class ResellerOrderFulfillmentEvidence(
    val evidenceId: String,
    val orderId: String,
    val resellerId: String,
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

data class ResellerOrderItem(
    val id: String,
    val catalogueProductId: String,
    val sourceSector: String,
    val sourceProductId: String,
    val sourceSupplierId: String?,
    val productTitle: String,
    val quantity: Int,
    val sourceBasePriceSnapshot: BigDecimal,
    val resellerMarkupPercentSnapshot: BigDecimal,
    val customerPriceSnapshot: BigDecimal,
    val deliveryChargeSnapshot: BigDecimal,
    val productSubtotalSnapshot: BigDecimal
)

data class ResellerCustomerCollection(
    val id: String,
    val amount: BigDecimal,
    val paymentMethod: String,
    val reference: String,
    val note: String,
    val receivedAt: String,
    val verificationStatus: String = "pending_verification",
    val reviewedAt: String = "",
    val reviewedBy: String = "",
    val verificationNote: String = ""
)

data class ResellerOrder(
    val id: String,
    val resellerId: String,
    val resellerName: String,
    val resellerPhone: String,
    val submittedVia: String,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String,
    val customerNote: String,
    val productSubtotal: BigDecimal,
    val deliveryChargeScopeSnapshot: String,
    val status: String,
    val submittedAt: String,
    val customerCollectedTotal: BigDecimal,
    val collections: List<ResellerCustomerCollection>,
    val items: List<ResellerOrderItem>,
    val customerReconciledTotal: BigDecimal = BigDecimal.ZERO
) {
    /**
     * Commercial values are derived only from immutable order-item snapshots.
     * This is a gross price spread, not an approved reseller payout or net profit.
     */
    val baseProductSubtotalSnapshot: BigDecimal
        get() = items.fold(BigDecimal.ZERO) { total, item ->
            total.add(item.sourceBasePriceSnapshot.multiply(BigDecimal.valueOf(item.quantity.toLong())))
        }

    val customerPriceSubtotalSnapshot: BigDecimal
        get() = items.fold(BigDecimal.ZERO) { total, item ->
            total.add(item.customerPriceSnapshot.multiply(BigDecimal.valueOf(item.quantity.toLong())))
        }

    val resellerGrossSpreadSnapshot: BigDecimal
        get() = items.fold(BigDecimal.ZERO) { total, item ->
            val quantity = BigDecimal.valueOf(item.quantity.toLong())
            val spreadPerUnit = item.customerPriceSnapshot.subtract(item.sourceBasePriceSnapshot)
            total.add(spreadPerUnit.multiply(quantity))
        }

    val snapshotReconciliationDelta: BigDecimal
        get() = productSubtotal.subtract(customerPriceSubtotalSnapshot)
}

data class ResellerOrdersState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val message: String? = null,
    val orders: List<ResellerOrder> = emptyList(),
    val search: String = "",
    val offset: Int = 0,
    val limit: Int = 30,
    val totalCount: Int = 0,
    val error: String? = null
) {
    val hasPrevious: Boolean get() = offset > 0
    val hasNext: Boolean get() = offset + orders.size < totalCount
}
