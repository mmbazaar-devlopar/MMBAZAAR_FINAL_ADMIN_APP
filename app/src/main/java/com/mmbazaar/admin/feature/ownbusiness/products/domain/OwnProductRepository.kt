package com.mmbazaar.admin.feature.ownbusiness.products.domain

/** Narrow read-only catalogue projection for dependent Own Business workflows. */
interface OwnProductDirectory {
    suspend fun fetchProducts(): List<OwnProduct>
}

/** Own catalogue persistence contract. Inventory fields are intentionally absent. */
interface OwnProductRepository : OwnProductDirectory {
    override suspend fun fetchProducts(): List<OwnProduct>
    suspend fun fetchCategories(): List<OwnProductCategory>
    suspend fun saveProduct(product: OwnProduct): OwnProduct
    suspend fun setActive(productId: String, isActive: Boolean): OwnProduct
    suspend fun uploadProductImage(jpegBytes: ByteArray): OwnProductImageUploadResult
    suspend fun fetchVariants(productId: String): List<OwnProductVariant>
    suspend fun saveVariant(variant: OwnProductVariant): OwnProductVariant
    suspend fun fetchVariantHistory(productId: String, variantId: String? = null): List<OwnProductVariantHistoryEntry>
}
