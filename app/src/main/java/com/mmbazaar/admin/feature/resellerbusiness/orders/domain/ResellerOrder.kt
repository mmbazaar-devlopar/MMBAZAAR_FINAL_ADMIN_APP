package com.mmbazaar.admin.feature.resellerbusiness.orders.domain

import java.math.BigDecimal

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
)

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
