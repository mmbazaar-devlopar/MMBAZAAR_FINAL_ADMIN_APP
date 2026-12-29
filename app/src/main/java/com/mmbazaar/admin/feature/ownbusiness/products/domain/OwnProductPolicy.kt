package com.mmbazaar.admin.feature.ownbusiness.products.domain

import java.math.BigDecimal

/** Pure validation/normalization for the Own Business product catalogue. */
object OwnProductPolicy {
    fun normalize(product: OwnProduct): OwnProduct {
        val title = product.title.trim()
        require(title.isNotEmpty()) { "Product title is required" }
        require(product.sellingPrice >= BigDecimal.ZERO) { "Selling price cannot be negative" }
        require(product.sellingPrice.scale() <= 2) { "Selling price supports up to two decimal places" }
        require(product.previousPrice == null || product.previousPrice >= BigDecimal.ZERO) {
            "Previous price cannot be negative"
        }
        require(product.previousPrice == null || product.previousPrice.scale() <= 2) {
            "Previous price supports up to two decimal places"
        }

        return product.copy(
            title = title,
            brand = product.brand.trim(),
            description = product.description.trim(),
            categoryId = product.categoryId?.trim()?.takeIf(String::isNotEmpty),
            imageUrl = product.imageUrl?.trim()?.takeIf(String::isNotEmpty)
        )
    }
}
