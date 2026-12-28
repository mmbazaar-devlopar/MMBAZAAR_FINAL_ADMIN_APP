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
import java.math.BigDecimal

data class OwnInventoryState(
    val isLoading: Boolean = false,
    val products: List<com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProduct> = emptyList(),
    val snapshot: OwnInventorySnapshot? = null,
    val query: String = "",
    val busyProductIds: Set<String> = emptySet(),
    val permissionDenied: Boolean = false,
    val error: String? = null,
    val success: String? = null,
    val historyNeedsRefresh: Boolean = false
) {
    val visibleProducts
        get() = products.filter {
            query.isBlank() || it.title.contains(query.trim(), ignoreCase = true)
        }
}

class OwnInventoryController(
    private val repository: OwnInventoryRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnInventoryState())
    val state: StateFlow<OwnInventoryState> = mutableState.asStateFlow()

    fun load() {
        if (mutableState.value.isLoading || mutableState.value.busyProductIds.isNotEmpty()) return
        mutableState.value = mutableState.value.copy(
            isLoading = true, error = null, success = null, permissionDenied = false
        )
        scope.launch {
            try {
                val snapshot = repository.fetchSnapshot()
                mutableState.value = mutableState.value.copy(
                    isLoading = false, products = snapshot.products, snapshot = snapshot,
                    historyNeedsRefresh = false, error = null
                )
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
        val product = current.products.firstOrNull { it.id == productId } ?: return
        if (current.busyProductIds.isNotEmpty() || current.isLoading) return
        val quantity = quantityText.trim().toIntOrNull()
        val enteredUnitCost = unitCostText.trim().toBigDecimalOrNull()
        val unitCost = enteredUnitCost?.setScale(2, java.math.RoundingMode.HALF_UP)
        val maxUnitCost = BigDecimal("9999999999.99")
        val maxPurchaseTotal = BigDecimal("999999999999.99")
        if (quantity == null || quantity <= 0 || unitCost == null ||
            unitCost < BigDecimal.ZERO || unitCost > maxUnitCost ||
            unitCost.multiply(BigDecimal.valueOf(quantity.toLong())) > maxPurchaseTotal ||
            vendorName.isBlank() || vendorName.length > 200 ||
            invoiceRef.length > 200 || note.length > 2000
        ) {
            mutableState.value = current.copy(
                error = "পরিমাণ, একক মূল্য ও সরবরাহকারীর নাম সঠিকভাবে লিখুন (একক মূল্য সর্বোচ্চ ২ দশমিক)।"
            )
            return
        }
        val projected = runCatching {
            OwnInventoryProjection.afterPurchase(product, quantity, unitCost)
        }.getOrElse {
            mutableState.value = current.copy(error = "স্টকের পরিমাণ সীমা অতিক্রম করেছে।")
            return
        }
        mutableState.value = current.copy(
            busyProductIds = current.busyProductIds + productId,
            error = null, success = null, permissionDenied = false
        )
        scope.launch {
            try {
                repository.recordPurchase(
                    productId, quantity, unitCost, vendorName.trim(), invoiceRef.trim(), note.trim()
                )
                val latest = mutableState.value
                val previous = latest.products.firstOrNull { it.id == productId }
                val updated = if (previous == product) projected else
                    OwnInventoryProjection.afterPurchase(previous ?: product, quantity, unitCost)
                val previousStockValue = previous?.purchaseUnitCost
                    ?.multiply(BigDecimal.valueOf(previous.stock.toLong())) ?: BigDecimal.ZERO
                val nextStockValue = updated.purchaseUnitCost
                    .multiply(BigDecimal.valueOf(updated.stock.toLong()))
                val summary = latest.snapshot?.summary?.let { currentSummary ->
                    currentSummary.copy(
                        stockUnits = currentSummary.stockUnits + quantity.toLong(),
                        stockValue = currentSummary.stockValue.add(nextStockValue.subtract(previousStockValue)),
                        purchaseTotal = currentSummary.purchaseTotal.add(
                            unitCost.multiply(BigDecimal.valueOf(quantity.toLong()))
                                .setScale(2, java.math.RoundingMode.HALF_UP)
                        ),
                        purchaseUnits = currentSummary.purchaseUnits + quantity.toLong()
                    )
                }
                mutableState.value = latest.copy(
                    products = latest.products.map { if (it.id == productId) updated else it },
                    snapshot = latest.snapshot?.let { snapshot ->
                        if (summary == null) snapshot else snapshot.copy(summary = summary)
                    },
                    busyProductIds = latest.busyProductIds - productId,
                    success = "ক্রয়ের তথ্য সংরক্ষিত হয়েছে। স্টক ও গড় ক্রয়মূল্য আপডেট হয়েছে।",
                    historyNeedsRefresh = true
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - productId
                )
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - productId,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "ক্রয় সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }

    fun adjustStock(productId: String, deltaText: String, reason: String) {
        val current = mutableState.value
        val product = current.products.firstOrNull { it.id == productId } ?: return
        if (current.busyProductIds.isNotEmpty() || current.isLoading) return
        val delta = deltaText.trim().toIntOrNull()
        if (delta == null || delta == 0 || reason.isBlank()) {
            mutableState.value = current.copy(error = "স্টক পরিবর্তনের সংখ্যা ও কারণ লিখুন।")
            return
        }
        val updated = runCatching { OwnInventoryProjection.afterAdjustment(product, delta) }
            .getOrElse {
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
                val summary = latest.snapshot?.summary?.let { currentSummary ->
                    currentSummary.copy(
                        stockUnits = currentSummary.stockUnits + delta.toLong(),
                        stockValue = currentSummary.stockValue.add(
                            product.purchaseUnitCost.multiply(BigDecimal.valueOf(delta.toLong()))
                        )
                    )
                }
                mutableState.value = latest.copy(
                    products = latest.products.map { if (it.id == productId) updated else it },
                    snapshot = latest.snapshot?.let { snapshot ->
                        if (summary == null) snapshot else snapshot.copy(summary = summary)
                    },
                    busyProductIds = latest.busyProductIds - productId,
                    success = "স্টক সমন্বয় সংরক্ষিত হয়েছে।",
                    historyNeedsRefresh = true
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - productId
                )
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - productId,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "স্টক সমন্বয় করা যায়নি।"
                )
            }
        }
    }
}
