package com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.presentation

import com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class OwnInventoryCostBaselineState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val items: List<OwnInventoryCostBaseline> = emptyList(),
    val error: String? = null,
    val notice: String? = null,
    val createOutcomeUnknown: Boolean = false,
    val coverage: OwnInventoryCostBaselineCoverage? = null,
    val coverageLoading: Boolean = false,
    val coverageError: String? = null
)

class OwnInventoryCostBaselineController(
    private val repository: OwnInventoryCostBaselineRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnInventoryCostBaselineState())
    val state: StateFlow<OwnInventoryCostBaselineState> = mutable.asStateFlow()
    private var pendingDraft: OwnInventoryCostBaselineDraft? = null

    fun load() {
        if (mutable.value.loading) return
        mutable.value = mutable.value.copy(loading = true, error = null, notice = null)
        loadCoverage(reset = true)
        scope.launch {
            try {
                val rows = repository.fetch()
                mutable.value = mutable.value.copy(loading = false, items = rows, error = null)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(loading = false, error = failure.message ?: "Cost baseline তালিকা লোড হয়নি।")
            }
        }
    }

    fun loadCoverage(reset: Boolean = false) {
        val current = mutable.value
        if (current.coverageLoading) return
        val offset = if (reset) 0 else current.coverage?.rows?.size ?: 0
        mutable.value = current.copy(coverageLoading = true, coverageError = null)
        scope.launch {
            try {
                val page = repository.fetchCoverage(200, offset)
                val latest = mutable.value
                val previous = if (reset) emptyList() else latest.coverage?.rows.orEmpty()
                mutable.value = latest.copy(
                    coverageLoading = false,
                    coverageError = null,
                    coverage = page.copy(rows = previous + page.rows)
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(coverageLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    coverageLoading = false, coverageError = failure.message ?: "Inventory cost coverage লোড হয়নি।"
                )
            }
        }
    }

    fun create(
        productId: String, quantity: String, valuationDate: String,
        directTotal: String, freight: String, duty: String, handling: String,
        sourceType: String, sourceReference: String, evidenceReference: String, reason: String
    ) {
        if (mutable.value.saving) return
        try {
            val parsedQuantity = quantity.trim().toLong()
            require(productId.trim().isNotEmpty() && parsedQuantity > 0)
            LocalDate.parse(valuationDate.trim())
            val direct = amount(directTotal)
            val freightAmount = amount(freight)
            val dutyAmount = amount(duty)
            val handlingAmount = amount(handling)
            require(direct + freightAmount + dutyAmount + handlingAmount > BigDecimal.ZERO) {
                "Total cost must be greater than zero."
            }
            require(sourceType in setOf("physical_count", "purchase_invoice", "opening_statement", "other"))
            require(sourceReference.trim().isNotEmpty() && evidenceReference.trim().isNotEmpty())
            require(reason.trim().length >= 10)
            pendingDraft = OwnInventoryCostBaselineDraft(
                requestId = UUID.randomUUID().toString(),
                productId = productId.trim(),
                quantitySnapshot = parsedQuantity,
                valuationDate = valuationDate.trim(),
                directAcquisitionTotal = direct,
                freightTotal = freightAmount,
                dutyTotal = dutyAmount,
                handlingTotal = handlingAmount,
                sourceType = sourceType,
                sourceReference = sourceReference.trim(),
                evidenceReference = evidenceReference.trim(),
                reason = reason.trim()
            )
            submitPendingDraft()
        } catch (failure: Exception) {
            mutable.value = mutable.value.copy(error = failure.message ?: "Cost baseline input invalid.")
        }
    }

    fun retryCreate() {
        if (!mutable.value.saving) submitPendingDraft()
    }

    private fun submitPendingDraft() {
        val draft = pendingDraft ?: return
        mutable.value = mutable.value.copy(saving = true, error = null, createOutcomeUnknown = false)
        scope.launch {
            try {
                repository.create(draft)
                pendingDraft = null
                mutable.value = mutable.value.copy(
                    saving = false, createOutcomeUnknown = false,
                    notice = "Cost baseline draft সংরক্ষিত হয়েছে। Submit করার আগে quantity ও evidence পুনরায় দেখুন।"
                )
                load()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (unknown: OwnInventoryCostBaselineOutcomeUnknownException) {
                mutable.value = mutable.value.copy(
                    saving = false, createOutcomeUnknown = true,
                    error = "Save result নিশ্চিত নয়। একই request ID দিয়ে retry করুন।"
                )
            } catch (failure: Exception) {
                pendingDraft = null
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Cost baseline draft সংরক্ষণ হয়নি।"
                )
            }
        }
    }

    fun submit(id: String, reason: String) = mutate("Baseline approval queue-তে পাঠানো হয়েছে।") {
        require(reason.trim().length >= 10)
        repository.submit(id, reason.trim())
    }

    fun review(id: String, decision: String, confirmedQuantity: String, confirmedTotalValue: String, reason: String) = mutate(
        if (decision == "approved") "Cost baseline quantity/value reconciliation ও independent approval সম্পন্ন হয়েছে।" else "Cost baseline reject করা হয়েছে।"
    ) {
        require(reason.trim().length >= 10)
        val quantity = confirmedQuantity.trim().toLong()
        val value = amount(confirmedTotalValue)
        require(quantity > 0)
        repository.review(id, decision, quantity, value, reason.trim())
    }

    private fun mutate(success: String, action: suspend () -> Unit) {
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                action()
                mutable.value = mutable.value.copy(saving = false, notice = success)
                load()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(saving = false, error = failure.message ?: "Cost baseline action failed.")
            }
        }
    }

    private fun amount(value: String): BigDecimal {
        val parsed = value.trim().toBigDecimal()
        require(parsed >= BigDecimal.ZERO && parsed.scale() <= 2) { "Cost components must be non-negative with at most two decimals." }
        return parsed.setScale(2)
    }
}
