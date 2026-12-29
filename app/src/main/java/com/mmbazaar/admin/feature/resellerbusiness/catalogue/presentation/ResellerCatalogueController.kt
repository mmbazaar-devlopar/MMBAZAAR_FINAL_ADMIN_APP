package com.mmbazaar.admin.feature.resellerbusiness.catalogue.presentation

import com.mmbazaar.admin.feature.resellerbusiness.catalogue.data.SupabaseResellerCatalogueRepository
import com.mmbazaar.admin.feature.resellerbusiness.catalogue.domain.ResellerCatalogueState
import com.mmbazaar.admin.integration.catalogue.ResellerSourceCatalogueSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal

class ResellerCatalogueController(
    private val repo: SupabaseResellerCatalogueRepository,
    private val sourceSync: ResellerSourceCatalogueSync,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(ResellerCatalogueState())
    val state: StateFlow<ResellerCatalogueState> = mutable

    fun load() {
        scope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null)
            runCatching { repo.load() }
                .onSuccess { (flags, items) ->
                    mutable.value = mutable.value.copy(
                        loading = false,
                        pricingConfigured = flags.first,
                        deliveryConfigured = flags.second,
                        products = items
                    )
                }
                .onFailure {
                    mutable.value = mutable.value.copy(
                        loading = false,
                        error = it.message ?: "ক্যাটালগ লোড হয়নি।"
                    )
                }
        }
    }

    fun syncSources() {
        scope.launch {
            mutable.value = mutable.value.copy(
                loading = true, error = null,
                message = "Own ও Supplier catalogue snapshot sync হচ্ছে…"
            )
            runCatching { sourceSync.sync() }
                .onSuccess { result ->
                    val message = "Sync সম্পন্ন: Own " + result.ownCount +
                        ", Supplier " + result.supplierCount + ", মোট " + result.importedCount + " snapshot।"
                    runCatching { repo.load() }
                        .onSuccess { (flags, items) ->
                            mutable.value = mutable.value.copy(
                                loading = false, pricingConfigured = flags.first,
                                deliveryConfigured = flags.second, products = items, message = message
                            )
                        }
                        .onFailure {
                            mutable.value = mutable.value.copy(
                                loading = false, message = message,
                                error = "Sync হয়েছে, কিন্তু তালিকা রিফ্রেশ হয়নি: " + it.message.orEmpty()
                            )
                        }
                }
                .onFailure {
                    mutable.value = mutable.value.copy(
                        loading = false, error = it.message ?: "Source sync ব্যর্থ হয়েছে।"
                    )
                }
        }
    }

    fun save(
        sector: String, id: String, supplier: String, revision: String, title: String,
        brand: String, category: String, description: String, image: String, base: String,
        markup: String, delivery: String, published: Boolean,
        sourceUpdatedAt: String? = null, sourceSnapshotJson: String = "{}"
    ) {
        scope.launch {
            try {
                require(sector in setOf("own_business", "supplier_business")) { "Source sector নির্বাচন করুন।" }
                require(id.isNotBlank() && revision.isNotBlank() && title.isNotBlank()) {
                    "Source ID, revision ও product title দিতে হবে।"
                }
                val price = base.toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO }
                    ?: error("Source base price সঠিক নয়।")
                val rate = markup.toBigDecimalOrNull()
                val charge = delivery.toBigDecimalOrNull()
                require(rate == null || rate >= BigDecimal.ZERO) { "Markup সঠিক নয়।" }
                require(charge == null || charge >= BigDecimal.ZERO) { "Delivery override সঠিক নয়।" }
                val current = mutable.value
                if (published) require(current.pricingConfigured && current.deliveryConfigured) {
                    "প্রথমে Pricing ও Delivery policy configure করুন।"
                }
                mutable.value = current.copy(saving = true, error = null, message = null)
                repo.save(
                    sector, id, supplier.ifBlank { null }, revision, title, brand, category,
                    description, image.ifBlank { null }, price, rate, charge, published,
                    sourceUpdatedAt, sourceSnapshotJson
                )
                val successMessage = if (published) {
                    "পণ্যটি Reseller catalogue-এ প্রকাশিত হয়েছে।"
                } else {
                    "Reseller catalogue পরিবর্তন সংরক্ষণ হয়েছে।"
                }
                runCatching { repo.load() }
                    .onSuccess { refreshed ->
                        mutable.value = mutable.value.copy(
                            saving = false, pricingConfigured = refreshed.first.first,
                            deliveryConfigured = refreshed.first.second, products = refreshed.second,
                            message = successMessage
                        )
                    }
                    .onFailure { refreshError ->
                        mutable.value = mutable.value.copy(
                            saving = false, message = successMessage,
                            error = "সংরক্ষণ হয়েছে, কিন্তু তালিকা রিফ্রেশ হয়নি: " + refreshError.message.orEmpty()
                        )
                    }
            } catch (error: Throwable) {
                mutable.value = mutable.value.copy(
                    saving = false, error = error.message ?: "সংরক্ষণ হয়নি।"
                )
            }
        }
    }
}
