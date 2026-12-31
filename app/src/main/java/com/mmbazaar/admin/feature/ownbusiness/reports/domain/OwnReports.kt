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
    val inventoryMovementCount: Int,
    val inventoryMovementUnits: Long,
    val inventoryMovementTypeCounts: Map<String, Int>,
    val supportTicketCount: Int,
    val openSupportTicketCount: Int,
    val resolvedSupportTicketCount: Int,
    val overdueSupportTicketCount: Int,
    val feedbackCount: Int,
    val approvedFeedbackCount: Int,
    val pendingFeedbackCount: Int,
    val averageApprovedRating: BigDecimal?,
    val averageDeliveryLeadTimeHours: BigDecimal?,
    val deliveryLeadTimeSampleCount: Int,
    val ordersWithRefundStatus: Int,
    val refundStatusCounts: Map<String, Int>,
    val averageDaysSinceLastMovement: BigDecimal?,
    val stockActivitySampleCount: Int,
    val stockBearingProductsWithoutMovement: Int,
    val orderStatusCounts: Map<String, Int>,
    val loadedOrderRows: Int,
    val loadedExpenseRows: Int,
    val loadedCollectionRows: Int,
    val loadedDeliveryExpenseRows: Int,
    val loadedInventoryMovementRows: Int,
    val loadedSupportTicketRows: Int,
    val loadedFeedbackRows: Int,
    val truncatedSources: Set<String>
)

interface OwnReportsRepository {
    suspend fun fetchSnapshot(fromDate: String, toDate: String): OwnReportsSnapshot
}
