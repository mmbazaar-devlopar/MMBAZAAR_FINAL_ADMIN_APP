package com.mmbazaar.admin.feature.ownbusiness.products.domain

import java.math.BigDecimal

/**
 * Own-catalog product metadata. Inventory quantities and purchase-cost movements
 * are deliberately excluded and remain owned by the Inventory/Purchases features.
 */
data class OwnProduct(
    val id: String = "",
    val title: String,
    val sellingPrice: BigDecimal,
    val previousPrice: BigDecimal? = null,
    val brand: String = "",
    val description: String = "",
    val categoryId: String? = null,
    val imageUrl: String? = null,
    val isActive: Boolean = true
)
