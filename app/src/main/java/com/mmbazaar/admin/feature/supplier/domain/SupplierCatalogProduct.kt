package com.mmbazaar.admin.feature.supplier.domain

data class SupplierCatalogProduct(
    val id: String,
    val supplierId: String,
    val supplierProductId: String,
    val title: String,
    val brand: String,
    val category: String,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val stock: Int,
    val imageUrl: String,
    val active: Boolean,
    val sizes: List<String>,
    val colors: List<String>
) {
    val margin: Double get() = sellingPrice - purchasePrice
}
