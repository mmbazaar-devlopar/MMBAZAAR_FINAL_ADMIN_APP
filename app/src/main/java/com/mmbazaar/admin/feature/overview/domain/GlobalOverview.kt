package com.mmbazaar.admin.feature.overview.domain

data class GlobalOverviewSnapshot(
    val ownProductCount: Int,
    val ownStockUnits: Long,
    val ownOutOfStockCount: Int,
    val supplierCount: Int,
    val supplierProductCount: Int,
    val supplierActiveProductCount: Int,
    val supplierOutOfStockCount: Int,
    val supplierOrderRows: Int,
    val supplierNotOrderedRows: Int,
    val supplierUnrecordedRows: Int
)

interface GlobalOverviewRepository {
    suspend fun fetchSnapshot(): GlobalOverviewSnapshot
}
