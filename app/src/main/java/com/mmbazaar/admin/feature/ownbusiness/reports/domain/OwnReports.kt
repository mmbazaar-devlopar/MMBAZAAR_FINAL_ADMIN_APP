package com.mmbazaar.admin.feature.ownbusiness.reports.domain

import java.math.BigDecimal

data class OwnReportsSnapshot(
    val fromDate: String,
    val toDate: String,
    val generatedAt: String,
    val orderCount: Int,
    val deliveredOrderCount: Int,
    val cancelledOrderCount: Int,
    val storedOrderValue: BigDecimal,
    val collectionCount: Int,
    val actualCollectedAmount: BigDecimal,
    val expenseCount: Int,
    val businessExpenseAmount: BigDecimal,
    val deliveryExpenseCount: Int,
    val actualDeliveryCost: BigDecimal,
    val inventoryProductCount: Int,
    val stockUnits: Long,
    val stockValue: BigDecimal,
    val orderStatusCounts: Map<String, Int>,
    val loadedOrderRows: Int,
    val loadedExpenseRows: Int,
    val loadedCollectionRows: Int,
    val loadedDeliveryExpenseRows: Int,
    val truncatedSources: Set<String>
)

interface OwnReportsRepository {
    suspend fun fetchSnapshot(fromDate: String, toDate: String): OwnReportsSnapshot
}
