package com.mmbazaar.admin.feature.ownbusiness.products.domain

import java.math.BigDecimal

/**
 * Own Business SKU/variant metadata. Stock remains exclusively owned by Inventory.
 * A null priceOverride means that the parent Own product selling price applies.
 */
data class OwnProductVariant(
    val id: String = "",
    val productId: String,
    val sku: String,
    val barcode: String? = null,
    val optionValues: Map<String, String> = emptyMap(),
    val unit: String = "piece",
    val priceOverride: BigDecimal? = null,
    val weightGrams: BigDecimal? = null,
    val lengthCm: BigDecimal? = null,
    val widthCm: BigDecimal? = null,
    val heightCm: BigDecimal? = null,
    val isActive: Boolean = true,
    val version: Int = 0
)

data class OwnProductVariantHistoryEntry(
    val variantId: String,
    val productId: String,
    val version: Int,
    val eventType: String,
    val beforeState: Map<String, String>?,
    val afterState: Map<String, String>,
    val actorId: String?,
    val occurredAt: String
)

object OwnProductVariantPolicy {
    fun normalize(variant: OwnProductVariant): OwnProductVariant {
        require(variant.productId.isNotBlank()) { "Product is required" }
        val sku = variant.sku.trim()
        require(sku.isNotEmpty() && sku.length <= 80) { "SKU must contain 1–80 characters" }
        val barcode = variant.barcode?.trim()?.takeIf(String::isNotEmpty)
        require(barcode == null || barcode.length <= 128) { "Barcode is too long" }
        val options = variant.optionValues.entries.associate { (key, value) ->
            val normalizedKey = key.trim()
            val normalizedValue = value.trim()
            require(normalizedKey.isNotEmpty() && normalizedKey.length <= 48) { "Variant option name is invalid" }
            require(normalizedValue.isNotEmpty() && normalizedValue.length <= 96) { "Variant option value is invalid" }
            normalizedKey to normalizedValue
        }
        require(options.size <= 12) { "A variant can have at most 12 option values" }
        require(variant.unit.isNotBlank() && variant.unit.trim().length <= 32) { "Variant unit is invalid" }
        listOfNotNull(variant.priceOverride, variant.weightGrams, variant.lengthCm, variant.widthCm, variant.heightCm)
            .forEach { value ->
                require(value >= BigDecimal.ZERO) { "Variant numeric values cannot be negative" }
                require(value.scale() <= 3) { "Variant numeric precision is limited to three decimal places" }
            }
        require(variant.version >= 0) { "Variant version is invalid" }
        return variant.copy(
            sku = sku,
            barcode = barcode,
            optionValues = options,
            unit = variant.unit.trim()
        )
    }
}
