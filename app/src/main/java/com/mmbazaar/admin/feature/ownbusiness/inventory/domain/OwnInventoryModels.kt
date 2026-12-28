package com.mmbazaar.admin.feature.ownbusiness.inventory.domain

import java.math.BigDecimal

data class OwnInventoryProduct(
    val id: String,
    val title: String,
    val stock: Int,
    val purchaseUnitCost: BigDecimal
)

data class OwnInventorySummary(
    val productCount: Int,
    val stockUnits: Long,
    val stockValue: BigDecimal
)

data class OwnInventorySnapshot(
    val products: List<OwnInventoryProduct>,
    val summary: OwnInventorySummary
)

/** Pure projection of the verified backend purchase/adjustment stock behavior. */
object OwnInventoryProjection {
    fun afterAdjustment(product: OwnInventoryProduct, delta: Int): OwnInventoryProduct {
        require(delta != 0)
        val nextStock = Math.addExact(product.stock, delta)
        require(nextStock >= 0) { "স্টক শূন্যের নিচে নামানো যাবে না।" }
        return product.copy(stock = nextStock)
    }
}

interface OwnInventoryRepository {
    suspend fun fetchSnapshot(): OwnInventorySnapshot
    suspend fun adjustStock(productId: String, quantityDelta: Int, reason: String): String
}
