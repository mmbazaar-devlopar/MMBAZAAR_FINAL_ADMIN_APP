package com.mmbazaar.admin.feature.activity.domain

data class ActivityLogEntry(
    val id: String,
    val action: String,
    val actor: String,
    val timestamp: String,
    val sector: String
)

data class ActivityLogPage(
    val items: List<ActivityLogEntry>,
    val hasMore: Boolean
)

data class OutOfStockAlert(
    val sector: String,
    val productId: String,
    val title: String,
    val stock: Int,
    val supplierName: String = ""
)

interface AdminActivityRepository {
    suspend fun fetchActivityPage(offset: Int, limit: Int): ActivityLogPage
    suspend fun fetchOutOfStockAlerts(): List<OutOfStockAlert>
}
