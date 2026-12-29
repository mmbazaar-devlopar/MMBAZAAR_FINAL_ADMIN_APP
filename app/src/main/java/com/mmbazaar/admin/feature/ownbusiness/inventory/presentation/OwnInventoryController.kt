package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProjection
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

data class OwnInventoryState(
    val isLoading: Boolean = false,
    val movementLoading: Boolean = false,
    val movementsHasMore: Boolean = true,
    val movementError: String? = null,
    val products: List<com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProduct> = emptyList(),
    val snapshot: OwnInventorySnapshot? = null,
    val query: String = "",
    val busyProductIds: Set<String> = emptySet(),
    val permissionDenied: Boolean = false,
    val error: String? = null,
    val success: String? = null,
    val requiresRefresh: Boolean = false,
    val adjustmentOutcomeUnknown: Boolean = false,
) {
    val visibleProducts
        get() = products.filter {
            query.isBlank() || it.title.contains(query.trim(), ignoreCase = true)
        }
    val visibleMovements
        get() = snapshot?.movements.orEmpty().filter { movement ->
            query.isBlank() ||
                movement.productTitle.contains(query.trim(), ignoreCase = true) ||
                movement.vendorName.contains(query.trim(), ignoreCase = true) ||
                movement.invoiceRef.contains(query.trim(), ignoreCase = true) ||
                movement.reason.contains(query.trim(), ignoreCase = true)
        }
}

class OwnInventoryController(
    private val repository: OwnInventoryRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnInventoryState())
    val state: StateFlow<OwnInventoryState> = mutableState.asStateFlow()
    private val movementPageSize = 50
    private var nextMovementOffset = 0

    fun load() {
        if (mutableState.value.isLoading || mutableState.value.busyProductIds.isNotEmpty()) return
        mutableState.value = mutableState.value.copy(
            isLoading = true, error = null, success = null, permissionDenied = false,
            movementError = null, movementLoading = false
        )
        scope.launch {
            try {
                val snapshot = repository.fetchSnapshot()
                try {
                    val movements = repository.fetchMovementsPage(0, movementPageSize)
                    nextMovementOffset = movements.size
                    mutableState.value = mutableState.value.copy(
                        isLoading = false,
                        products = snapshot.products,
                        snapshot = snapshot.copy(movements = movements),
                        movementsHasMore = movements.size == movementPageSize,
                        movementError = null,
                        error = null,
                        requiresRefresh = false,
                        adjustmentOutcomeUnknown = false
                    )
                } catch (historyFailure: CancellationException) {
                    throw historyFailure
                } catch (historyFailure: Exception) {
                    nextMovementOffset = 0
                    mutableState.value = mutableState.value.copy(
                        isLoading = false,
                        products = snapshot.products,
                        snapshot = snapshot.copy(movements = emptyList()),
                        movementsHasMore = true,
                        movementError = historyFailure.message ?: "ইনভেন্টরি মুভমেন্ট লোড করা যায়নি।",
                        error = null,
                        requiresRefresh = false,
                        adjustmentOutcomeUnknown = false
                    )
                }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(isLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    isLoading = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "ইনভেন্টরি লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadMoreMovements() {
        val current = mutableState.value
        if (current.isLoading || current.movementLoading || !current.movementsHasMore) return
        mutableState.value = current.copy(movementLoading = true, movementError = null)
        scope.launch {
            try {
                val page = repository.fetchMovementsPage(nextMovementOffset, movementPageSize)
                nextMovementOffset += page.size
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    movementLoading = false,
                    snapshot = latest.snapshot?.copy(movements = latest.snapshot.movements + page),
                    movementsHasMore = page.size == movementPageSize,
                    movementError = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(movementLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    movementLoading = false,
                    movementError = failure.message ?: "আরও ইনভেন্টরি মুভমেন্ট লোড করা যায়নি।"
                )
            }
        }
    }

    fun search(query: String) {
        mutableState.value = mutableState.value.copy(query = query)
    }

    fun adjustStock(productId: String, deltaText: String, reason: String) {
        val current = mutableState.value
        val product = current.products.firstOrNull { it.id == productId } ?: return
        if (current.busyProductIds.isNotEmpty() || current.isLoading) return
        if (current.adjustmentOutcomeUnknown) return
        val delta = deltaText.trim().toIntOrNull()
        if (delta == null || delta == 0 || reason.isBlank()) {
            mutableState.value = current.copy(error = "স্টক পরিবর্তনের সংখ্যা ও কারণ লিখুন।")
            return
        }
        runCatching { OwnInventoryProjection.afterAdjustment(product, delta) }
            .onFailure {
                mutableState.value = current.copy(error = it.message ?: "স্টক পরিবর্তন বৈধ নয়।")
                return
            }
        mutableState.value = current.copy(
            busyProductIds = current.busyProductIds + productId,
            error = null, success = null, permissionDenied = false
        )
        scope.launch {
            try {
                repository.adjustStock(productId, delta, reason.trim())
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    busyProductIds = latest.busyProductIds - productId,
                    success = "স্টক সমন্বয় সংরক্ষিত হয়েছে। রিফ্রেশ করলে আপডেটেড স্টক দেখা যাবে।",
                    requiresRefresh = true
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - productId
                )
                throw cancelled
            } catch (failure: Exception) {
                val outcomeUnknown = failure is IOException &&
                    !(failure is SupabaseHttpException && failure.statusCode < 500)
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - productId,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    adjustmentOutcomeUnknown = outcomeUnknown,
                    error = if (outcomeUnknown) {
                        "স্টক সমন্বয় সংরক্ষিত হয়েছে কি না নিশ্চিত নয়। রিফ্রেশ করে স্টক যাচাই না করে আবার জমা দেবেন না।"
                    } else {
                        failure.message ?: "স্টক সমন্বয় করা যায়নি।"
                    }
                )
            }
        }
    }
}
