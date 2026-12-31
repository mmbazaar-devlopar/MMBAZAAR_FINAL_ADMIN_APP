package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariant
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantHistoryEntry
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class OwnProductVariantMessage {
    LOAD_FAILED,
    SAVE_FAILED,
    SAVE_SUCCEEDED,
    PERMISSION_DENIED,
    VERSION_CONFLICT,
    INVALID_VARIANT
}

data class OwnProductVariantState(
    val productId: String? = null,
    val variants: List<OwnProductVariant> = emptyList(),
    val history: List<OwnProductVariantHistoryEntry> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingHistory: Boolean = false,
    val historyError: String? = null,
    val isSaving: Boolean = false,
    val permissionDenied: Boolean = false,
    val error: String? = null,
    val success: OwnProductVariantMessage? = null
) {
    val activeCount: Int get() = variants.count(OwnProductVariant::isActive)
    val inactiveCount: Int get() = variants.size - activeCount
}

/**
 * Own-only variant registry state owner. It does not read or mutate inventory quantities,
 * supplier catalogues, reseller offers, or financial ledgers.
 */
class OwnProductVariantController(
    private val repository: OwnProductRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnProductVariantState())
    private var historyRequestId: Long = 0L
    val state: StateFlow<OwnProductVariantState> = mutableState.asStateFlow()

    fun load(productId: String) {
        if (productId.isBlank() || mutableState.value.isLoading) return
        mutableState.value = mutableState.value.copy(
            productId = productId,
            isLoading = true,
            error = null,
            success = null,
            permissionDenied = false,
            history = emptyList(),
            isLoadingHistory = false,
            historyError = null
        )
        scope.launch {
            try {
                val variants = repository.fetchVariants(productId)
                if (mutableState.value.productId == productId) {
                    mutableState.value = mutableState.value.copy(
                        variants = variants,
                        isLoading = false,
                        error = null
                    )
                    loadHistory(productId)
                }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(isLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    isLoading = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message,
                    success = if (failure.message == null) OwnProductVariantMessage.LOAD_FAILED else null
                )
            }
        }
    }

    fun loadHistory(productId: String, variantId: String? = null) {
        if (productId.isBlank()) return
        val requestId = ++historyRequestId
        mutableState.value = mutableState.value.copy(isLoadingHistory = true, historyError = null)
        scope.launch {
            try {
                val entries = repository.fetchVariantHistory(productId, variantId)
                if (requestId == historyRequestId && mutableState.value.productId == productId) {
                    mutableState.value = mutableState.value.copy(
                        history = entries,
                        isLoadingHistory = false,
                        historyError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (requestId == historyRequestId) {
                    mutableState.value = mutableState.value.copy(isLoadingHistory = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == historyRequestId && mutableState.value.productId == productId) {
                    mutableState.value = mutableState.value.copy(
                        isLoadingHistory = false,
                        historyError = failure.message ?: "ভ্যারিয়েন্ট history লোড করা যায়নি।"
                    )
                }
            }
        }
    }

    fun save(variant: OwnProductVariant) {
        if (mutableState.value.isSaving) return
        val normalized = try {
            OwnProductVariantPolicy.normalize(variant)
        } catch (failure: IllegalArgumentException) {
            mutableState.value = mutableState.value.copy(
                error = failure.message ?: "Variant তথ্য সঠিক নয়",
                success = OwnProductVariantMessage.INVALID_VARIANT
            )
            return
        }
        mutableState.value = mutableState.value.copy(
            isSaving = true,
            error = null,
            success = null,
            permissionDenied = false
        )
        scope.launch {
            try {
                val saved = repository.saveVariant(normalized)
                val current = mutableState.value.variants.toMutableList()
                val index = current.indexOfFirst { it.id == saved.id }
                if (index >= 0) current[index] = saved else current.add(saved)
                mutableState.value = mutableState.value.copy(
                    variants = current.sortedBy(OwnProductVariant::sku),
                    isSaving = false,
                    error = null,
                    success = OwnProductVariantMessage.SAVE_SUCCEEDED
                )
                loadHistory(saved.productId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(isSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                val http = failure as? SupabaseHttpException
                mutableState.value = mutableState.value.copy(
                    isSaving = false,
                    permissionDenied = http?.statusCode == 401 || http?.statusCode == 403,
                    error = failure.message,
                    success = when {
                        http?.statusCode == 401 || http?.statusCode == 403 ->
                            OwnProductVariantMessage.PERMISSION_DENIED
                        http?.statusCode == 409 ||
                            (http?.statusCode == 400 && failure.message.orEmpty().contains("Variant পরিবর্তিত হয়েছে")) ->
                            OwnProductVariantMessage.VERSION_CONFLICT
                        failure.message == null -> OwnProductVariantMessage.SAVE_FAILED
                        else -> null
                    }
                )
            }
        }
    }

    fun clearMessage() {
        mutableState.value = mutableState.value.copy(error = null, success = null)
    }
}
