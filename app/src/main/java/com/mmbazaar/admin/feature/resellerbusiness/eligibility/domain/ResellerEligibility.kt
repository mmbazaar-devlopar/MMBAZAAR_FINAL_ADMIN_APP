package com.mmbazaar.admin.feature.resellerbusiness.eligibility.domain

import java.math.BigDecimal

data class ResellerEligibilityProfile(
    val id: String,
    val name: String,
    val status: String,
    val markupPercent: BigDecimal?
)

data class ResellerEligibilityProduct(
    val catalogueProductId: String,
    val sourceSector: String,
    val sourceProductId: String,
    val title: String,
    val sourceBasePrice: BigDecimal,
    val productMarkupPercent: BigDecimal?,
    val published: Boolean,
    val eligible: Boolean,
    val markupPercent: BigDecimal?,
    val customerPrice: BigDecimal?,
    val deliveryCharge: BigDecimal?,
    val deliveryChargeOverride: BigDecimal?
)

data class ResellerEligibilityState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val resellers: List<ResellerEligibilityProfile> = emptyList(),
    val selectedResellerId: String = "",
    val selectedResellerName: String = "",
    val selectedResellerStatus: String = "",
    val resellerMarkupPercent: BigDecimal? = null,
    val pricingConfigured: Boolean = false,
    val deliveryConfigured: Boolean = false,
    val products: List<ResellerEligibilityProduct> = emptyList(),
    val error: String? = null,
    val message: String? = null
)
