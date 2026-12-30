package com.mmbazaar.admin.feature.ownbusiness.finance.domain

import java.math.BigDecimal

data class OwnExpense(val id: String, val title: String, val amount: BigDecimal, val by: String, val createdAt: String)
data class OwnCustomerCollection(val id: String, val orderId: String, val amount: BigDecimal, val method: String, val transactionRef: String, val receivedAt: String, val note: String, val paymentChannel: String = "")
data class OwnDeliveryExpense(val id: String, val orderId: String, val amount: BigDecimal, val provider: String, val trackingRef: String, val note: String, val incurredAt: String)
data class OwnExpenseCursor(val createdAt: String, val id: String)



data class OwnUnsettledCollection(
    val collectionId: String,
    val orderId: String,
    val amount: BigDecimal,
    val method: String,
    val paymentChannel: String,
    val transactionReference: String,
    val receivedAt: String,
    val settledAmount: BigDecimal,
    val remainingAmount: BigDecimal
)

data class OwnCollectionSettlementItem(
    val collectionId: String,
    val orderId: String,
    val allocatedAmount: BigDecimal
)

data class OwnCollectionSettlementBatch(
    val settlementId: String,
    val settlementType: String,
    val provider: String,
    val batchReference: String,
    val grossAllocatedAmount: BigDecimal,
    val feeAmount: BigDecimal,
    val expectedNetAmount: BigDecimal,
    val actualReceivedAmount: BigDecimal,
    val variance: BigDecimal,
    val reason: String,
    val actorId: String,
    val createdAt: String,
    val items: List<OwnCollectionSettlementItem>
)

data class OwnCollectionSettlementOverview(
    val unsettledCollections: List<OwnUnsettledCollection>,
    val batches: List<OwnCollectionSettlementBatch>
)

data class OwnSettlementAllocationRequest(
    val collectionId: String,
    val allocatedAmount: BigDecimal
)

data class OwnCollectionSettlementRequest(
    val requestId: String,
    val settlementType: String,
    val provider: String,
    val batchReference: String,
    val feeAmount: BigDecimal,
    val actualReceivedAmount: BigDecimal,
    val reason: String,
    val items: List<OwnSettlementAllocationRequest>
)

data class OwnCashDrawerEvent(
    val eventId: String,
    val eventType: String,
    val amount: BigDecimal,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnCashDrawerSnapshot(
    val sessionId: String,
    val drawerKey: String,
    val businessDate: String,
    val status: String,
    val openingFloat: BigDecimal,
    val cashCollections: BigDecimal,
    val cashRefunds: BigDecimal,
    val manualNetMovements: BigDecimal,
    val expectedCash: BigDecimal,
    val countedCash: BigDecimal?,
    val variance: BigDecimal?,
    val varianceReason: String,
    val unclassifiedCollectionAmount: BigDecimal,
    val unclassifiedCollectionCount: Int,
    val unclassifiedRefundAmount: BigDecimal,
    val unclassifiedRefundCount: Int,
    val note: String,
    val openedAt: String,
    val closedAt: String,
    val events: List<OwnCashDrawerEvent>
)

data class OwnCashDrawerOverview(
    val activeSession: OwnCashDrawerSnapshot?,
    val recentSessions: List<OwnCashDrawerSnapshot>
)

interface OwnExpenseRepository {
    suspend fun fetchExpensesPage(after: OwnExpenseCursor?, limit: Int): List<OwnExpense>
    suspend fun addExpense(title: String, amount: BigDecimal)
    suspend fun fetchCustomerCollections(offset: Int, limit: Int): List<OwnCustomerCollection>
    suspend fun recordCustomerCollection(requestId: String, orderId: String, amount: BigDecimal, method: String, transactionRef: String, note: String)
    suspend fun fetchDeliveryExpenses(offset: Int, limit: Int): List<OwnDeliveryExpense>
    suspend fun recordDeliveryExpense(orderId: String, amount: BigDecimal, provider: String, trackingRef: String, note: String)
    suspend fun fetchCashDrawerOverview(): OwnCashDrawerOverview
    suspend fun openCashDrawer(drawerKey: String, businessDate: String, openingFloat: BigDecimal, note: String): OwnCashDrawerSnapshot
    suspend fun recordCashMovement(requestId: String, sessionId: String, eventType: String, amount: BigDecimal, reason: String): OwnCashDrawerSnapshot
    suspend fun closeCashDrawer(sessionId: String, countedCash: BigDecimal, varianceReason: String): OwnCashDrawerSnapshot
    suspend fun fetchCollectionSettlements(): OwnCollectionSettlementOverview
    suspend fun recordCollectionSettlement(request: OwnCollectionSettlementRequest): OwnCollectionSettlementOverview
}

/** A receipt write may have committed; reconcile the Own collection ledger before retrying. */
class OwnCollectionOutcomeUnknownException(cause: Throwable? = null) :
    Exception("Customer collection outcome is unknown; reconcile the ledger before retrying.", cause)

/** A delivery-cost write may have committed; reconcile its ledger before retrying. */
class OwnDeliveryExpenseOutcomeUnknownException(cause: Throwable? = null) :
    Exception("Delivery expense outcome is unknown; reconcile the ledger before retrying.", cause)
