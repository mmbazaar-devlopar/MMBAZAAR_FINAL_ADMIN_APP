package com.mmbazaar.admin.feature.ownbusiness.inventory.domain

import java.math.BigDecimal

data class OwnInventoryProduct(
    val id: String,
    val title: String,
    val stock: Int,
    val purchaseUnitCost: BigDecimal
)

data class OwnInventoryVariantReference(
    val variantId: String,
    val productId: String,
    val sku: String,
    val barcode: String?,
    val optionValues: Map<String, String>,
    val unit: String,
    val isActive: Boolean,
    val version: Int,
    val updatedAt: String
)

data class OwnInventorySummary(
    val productCount: Int,
    val stockUnits: Long,
    val stockValue: BigDecimal
)

data class OwnInventoryMovement(
    val id: String,
    val productId: String,
    val productTitle: String,
    val type: String,
    val quantity: Int,
    val unitCost: BigDecimal,
    val totalCost: BigDecimal?,
    val stockBefore: Int?,
    val stockAfter: Int?,
    val vendorName: String = "",
    val invoiceRef: String = "",
    val reason: String = "",
    val createdAt: String
)

data class OwnInventoryMovementExport(
    val csv: String,
    val exportedRowCount: Int,
    val totalRowCount: Int,
    val truncated: Boolean
)

data class OwnInventorySnapshot(
    val products: List<OwnInventoryProduct>,
    val summary: OwnInventorySummary,
    val movements: List<OwnInventoryMovement> = emptyList()
)

/** Pure projection of the verified backend stock-adjustment behavior. */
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
    suspend fun fetchMovementsPage(offset: Int, limit: Int): List<OwnInventoryMovement>
    suspend fun fetchProductVariantReferences(productId: String): List<OwnInventoryVariantReference>
    suspend fun exportMovementsCsv(query: String, reason: String): OwnInventoryMovementExport
    suspend fun adjustStock(productId: String, quantityDelta: Int, reason: String): String
}
