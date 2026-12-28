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
    fun afterPurchase(
        product: OwnInventoryProduct,
        quantity: Int,
        unitCost: BigDecimal
    ): OwnInventoryProduct {
        require(quantity > 0)
        require(unitCost >= BigDecimal.ZERO)
        val nextStock = Math.addExact(product.stock, quantity)
        val nextCost = if (product.stock <= 0) {
            unitCost
        } else {
            product.purchaseUnitCost.multiply(BigDecimal.valueOf(product.stock.toLong()))
                .add(unitCost.multiply(BigDecimal.valueOf(quantity.toLong())))
                .divide(BigDecimal.valueOf(nextStock.toLong()), 2, java.math.RoundingMode.HALF_UP)
        }
        return product.copy(stock = nextStock, purchaseUnitCost = nextCost)
    }

    fun afterAdjustment(product: OwnInventoryProduct, delta: Int): OwnInventoryProduct {
        require(delta != 0)
        val nextStock = Math.addExact(product.stock, delta)
        require(nextStock >= 0) { "স্টক শূন্যের নিচে নামানো যাবে না।" }
        return product.copy(stock = nextStock)
    }
}

interface OwnInventoryRepository {
    suspend fun fetchSnapshot(): OwnInventorySnapshot
    suspend fun recordPurchase(
        productId: String,
        quantity: Int,
        unitCost: BigDecimal,
        vendorName: String,
        invoiceRef: String,
        note: String
    ): String
    suspend fun adjustStock(productId: String, quantityDelta: Int, reason: String): String
}
