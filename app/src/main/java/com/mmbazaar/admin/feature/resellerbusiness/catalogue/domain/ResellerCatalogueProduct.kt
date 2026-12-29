package com.mmbazaar.admin.feature.resellerbusiness.catalogue.domain

import java.math.BigDecimal

data class ResellerCatalogueProduct(
    val id: String,
    val sourceSector: String,
    val sourceProductId: String,
    val sourceSupplierId: String?,
    val sourceRevision: String,
    val title: String,
    val brand: String,
    val category: String,
    val description: String,
    val imageUrl: String?,
    val sourceBasePrice: BigDecimal,
    val markupPercent: BigDecimal?,
    val customerPrice: BigDecimal?,
    val deliveryChargeOverride: BigDecimal?,
    val published: Boolean,
    val sourceUpdatedAt: String? = null,
    val sourceSnapshotJson: String = "{}"
)

data class ResellerCatalogueState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val pricingConfigured: Boolean = false,
    val deliveryConfigured: Boolean = false,
    val products: List<ResellerCatalogueProduct> = emptyList(),
    val error: String? = null,
    val message: String? = null
)
