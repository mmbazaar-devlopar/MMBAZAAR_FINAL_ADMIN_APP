package com.mmbazaar.admin.feature.ownbusiness.products.domain

/** Own catalogue persistence contract. Inventory fields are intentionally absent. */
interface OwnProductRepository {
    suspend fun fetchProducts(): List<OwnProduct>
    suspend fun fetchCategories(): List<OwnProductCategory>
    suspend fun saveProduct(product: OwnProduct): OwnProduct
    suspend fun setActive(productId: String, isActive: Boolean): OwnProduct
    suspend fun uploadProductImage(jpegBytes: ByteArray): OwnProductImageUploadResult
}
