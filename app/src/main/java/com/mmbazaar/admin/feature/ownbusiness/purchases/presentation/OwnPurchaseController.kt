package com.mmbazaar.admin.feature.ownbusiness.purchases.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDirectory
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchasePolicy
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRequest
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnPurchaseState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val historyLoading: Boolean = false,
    val products: List<OwnProduct> = emptyList(),
    val purchaseHistory: List<OwnPurchaseRecord> = emptyList(),
    val historyHasMore: Boolean = true,
    val historyError: String? = null,
    val query: String = "",
    val permissionDenied: Boolean = false,
    val purchaseOutcomeUnknown: Boolean = false,
    val error: String? = null,
    val success: String? = null
) {
    val visibleProducts: List<OwnProduct>
        get() = if (query.isBlank()) products else products.filter {
            it.title.contains(query.trim(), ignoreCase = true) ||
                it.brand.contains(query.trim(), ignoreCase = true)
        }
    val visibleHistory: List<OwnPurchaseRecord>
        get() = if (query.isBlank()) purchaseHistory else purchaseHistory.filter { row ->
            row.productTitle.contains(query.trim(), ignoreCase = true) ||
                row.vendorName.contains(query.trim(), ignoreCase = true) ||
                row.invoiceRef.contains(query.trim(), ignoreCase = true) ||
                row.note.contains(query.trim(), ignoreCase = true)
        }
}

class OwnPurchaseController(
    private val productDirectory: OwnProductDirectory,
    private val purchaseRepository: OwnPurchaseRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnPurchaseState())
    val state: StateFlow<OwnPurchaseState> = mutableState.asStateFlow()
    private val pageSize = 50
    private var nextHistoryOffset = 0
    private var refreshHistoryQueued = false

    fun load() {
        if (mutableState.value.isLoading || mutableState.value.isSaving) return
        mutableState.value = mutableState.value.copy(
            isLoading = true, error = null, success = null, permissionDenied = false
        )
        scope.launch {
            try {
                val products = productDirectory.fetchProducts()
                mutableState.value = mutableState.value.copy(
                    isLoading = false, products = products, error = null
                )
                loadHistory(refresh = true)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(isLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    isLoading = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "পণ্যের তালিকা লোড করা যায়নি।"
                )
            }
        }
    }

    private fun loadHistory(refresh: Boolean) {
        val current = mutableState.value
        if (current.historyLoading) {
            if (refresh) refreshHistoryQueued = true
            return
        }
        if (!refresh && !current.historyHasMore) return
        val offset = if (refresh) 0 else nextHistoryOffset
        mutableState.value = current.copy(
            historyLoading = true,
            historyError = null,
            purchaseHistory = if (refresh) emptyList() else current.purchaseHistory
        )
        scope.launch {
            try {
                val history = purchaseRepository.fetchHistory(offset, pageSize)
                nextHistoryOffset = offset + history.size
                mutableState.value = mutableState.value.copy(
                    historyLoading = false,
                    purchaseHistory = if (refresh) history else mutableState.value.purchaseHistory + history,
                    historyHasMore = history.size == pageSize,
                    historyError = null
                )
                if (refreshHistoryQueued) {
                    refreshHistoryQueued = false
                    loadHistory(refresh = true)
                }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(historyLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    historyLoading = false,
                    historyError = failure.message ?: "ক্রয় ইতিহাস লোড করা যায়নি।"
                )
                if (refreshHistoryQueued) {
                    refreshHistoryQueued = false
                    loadHistory(refresh = true)
                }
            }
        }
    }

    fun loadMoreHistory() = loadHistory(refresh = false)

    fun search(query: String) {
        mutableState.value = mutableState.value.copy(query = query)
    }

    fun recordPurchase(
        productId: String,
        quantityText: String,
        unitCostText: String,
        vendorName: String,
        invoiceRef: String,
        note: String
    ) {
        val current = mutableState.value
        if (current.isLoading || current.isSaving || current.purchaseOutcomeUnknown) return
        if (current.products.none { it.id == productId }) {
            mutableState.value = current.copy(error = "নিজস্ব পণ্য নির্বাচন করুন।")
            return
        }
        val quantity = quantityText.trim().toIntOrNull()
        val unitCost = unitCostText.trim().toBigDecimalOrNull()
        if (quantity == null || unitCost == null) {
            mutableState.value = current.copy(error = "পরিমাণ ও একক ক্রয়মূল্য সঠিকভাবে লিখুন।")
            return
        }
        val request = try {
            OwnPurchasePolicy.normalize(
                OwnPurchaseRequest(
                    productId = productId,
                    quantity = quantity,
                    unitCost = unitCost,
                    vendorName = vendorName,
                    invoiceRef = invoiceRef,
                    note = note
                )
            )
        } catch (failure: IllegalArgumentException) {
            mutableState.value = current.copy(error = failure.message ?: "ক্রয়ের তথ্য সঠিক নয়।")
            return
        }
        mutableState.value = current.copy(
            isSaving = true, error = null, success = null, permissionDenied = false
        )
        scope.launch {
            var purchaseCommitted = false
            try {
                purchaseRepository.recordPurchase(request)
                purchaseCommitted = true
                mutableState.value = mutableState.value.copy(
                    isSaving = false,
                    success = "ক্রয়ের তথ্য সংরক্ষিত হয়েছে। ক্রয় ইতিহাস রিফ্রেশ হচ্ছে।"
                )
                loadHistory(refresh = true)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(
                    isSaving = false,
                    purchaseOutcomeUnknown = !purchaseCommitted,
                    success = if (purchaseCommitted) "ক্রয়ের তথ্য সংরক্ষিত হয়েছে।" else null,
                    error = if (purchaseCommitted) null else
                        "অনুরোধ বাতিল হলেও সার্ভারে ক্রয়টি সংরক্ষিত হয়ে থাকতে পারে। ক্রয় ও স্টক লেজার যাচাই না করে আবার জমা দেবেন না।"
                )
                throw cancelled
            } catch (failure: Exception) {
                val outcomeUnknown = failure is OwnPurchaseOutcomeUnknownException
                mutableState.value = mutableState.value.copy(
                    isSaving = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    purchaseOutcomeUnknown = outcomeUnknown,
                    error = if (outcomeUnknown) {
                        "সার্ভার ক্রয়টি সংরক্ষণ করেছে কি না নিশ্চিত নয়। ক্রয় ও স্টক লেজার যাচাই না করে আবার জমা দেবেন না।"
                    } else {
                        failure.message ?: "ক্রয় সংরক্ষণ করা যায়নি।"
                    }
                )
            }
        }
    }
}
