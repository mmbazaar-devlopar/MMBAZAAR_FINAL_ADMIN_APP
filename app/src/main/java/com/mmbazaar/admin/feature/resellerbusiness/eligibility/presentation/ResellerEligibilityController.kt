package com.mmbazaar.admin.feature.resellerbusiness.eligibility.presentation

import com.mmbazaar.admin.feature.resellerbusiness.eligibility.data.SupabaseResellerEligibilityRepository
import com.mmbazaar.admin.feature.resellerbusiness.eligibility.domain.ResellerEligibilityState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal

class ResellerEligibilityController(
    private val repo: SupabaseResellerEligibilityRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(ResellerEligibilityState())
    val state: StateFlow<ResellerEligibilityState> = mutable

    fun load() {
        scope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null)
            runCatching { repo.loadResellers() }
                .onSuccess { resellers ->
                    val preferred = resellers.firstOrNull { it.status == "active" }
                        ?: resellers.firstOrNull()
                    mutable.value = mutable.value.copy(
                        loading = false,
                        resellers = resellers,
                        selectedResellerId = preferred?.id.orEmpty()
                    )
                    if (preferred != null) selectReseller(preferred.id)
                }
                .onFailure {
                    mutable.value = mutable.value.copy(
                        loading = false, error = it.message ?: "রিসেলার তালিকা লোড হয়নি।"
                    )
                }
        }
    }

    fun selectReseller(resellerId: String) {
        if (resellerId.isBlank()) return
        scope.launch {
            mutable.value = mutable.value.copy(
                loading = true, selectedResellerId = resellerId, error = null, message = null
            )
            runCatching { repo.loadForReseller(resellerId) }
                .onSuccess { detail ->
                    mutable.value = mutable.value.copy(
                        loading = false,
                        selectedResellerId = detail.selectedResellerId,
                        selectedResellerName = detail.selectedResellerName,
                        selectedResellerStatus = detail.selectedResellerStatus,
                        resellerMarkupPercent = detail.resellerMarkupPercent,
                        pricingConfigured = detail.pricingConfigured,
                        deliveryConfigured = detail.deliveryConfigured,
                        products = detail.products
                    )
                }
                .onFailure {
                    mutable.value = mutable.value.copy(
                        loading = false, error = it.message ?: "পণ্য বরাদ্দ লোড হয়নি।"
                    )
                }
        }
    }

    fun save(
        productId: String,
        eligible: Boolean,
        markupText: String,
        deliveryText: String
    ) {
        val current = mutable.value
        val resellerId = current.selectedResellerId
        if (resellerId.isBlank()) {
            mutable.value = current.copy(error = "প্রথমে রিসেলার নির্বাচন করুন।")
            return
        }
        scope.launch {
            try {
                val markup = markupText.trim().takeIf(String::isNotEmpty)?.toBigDecimalOrNull()
                val delivery = deliveryText.trim().takeIf(String::isNotEmpty)?.toBigDecimalOrNull()
                require(markupText.isBlank() || (markup != null && markup >= BigDecimal.ZERO)) {
                    "Markup override সঠিক নয়।"
                }
                require(deliveryText.isBlank() || (delivery != null && delivery >= BigDecimal.ZERO)) {
                    "Delivery override সঠিক নয়।"
                }
                mutable.value = mutable.value.copy(saving = true, error = null, message = null)
                repo.save(resellerId, productId, eligible, markup, delivery)
                val detail = repo.loadForReseller(resellerId)
                mutable.value = mutable.value.copy(
                    saving = false,
                    selectedResellerName = detail.selectedResellerName,
                    selectedResellerStatus = detail.selectedResellerStatus,
                    resellerMarkupPercent = detail.resellerMarkupPercent,
                    pricingConfigured = detail.pricingConfigured,
                    deliveryConfigured = detail.deliveryConfigured,
                    products = detail.products,
                    message = if (eligible) "এই রিসেলারের জন্য পণ্যটি বরাদ্দ হয়েছে।"
                    else "এই রিসেলারের পণ্য বরাদ্দ বন্ধ হয়েছে।"
                )
            } catch (error: Throwable) {
                mutable.value = mutable.value.copy(
                    saving = false, error = error.message ?: "পণ্য বরাদ্দ সংরক্ষণ হয়নি।"
                )
            }
        }
    }
}
