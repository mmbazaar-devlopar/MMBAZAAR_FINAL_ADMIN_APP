package com.mmbazaar.admin.feature.resellerbusiness.orders.presentation

import com.mmbazaar.admin.feature.resellerbusiness.orders.data.SupabaseResellerOrderRepository
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrdersState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal

class ResellerOrderController(
    private val repository: SupabaseResellerOrderRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(ResellerOrdersState())
    val state: StateFlow<ResellerOrdersState> = mutable
    private var request: Job? = null

    fun load() = load(mutable.value.search, mutable.value.offset)

    fun search(value: String) = load(value.trim(), 0)

    fun nextPage() {
        val current = mutable.value
        if (!current.loading && current.hasNext) load(current.search, current.offset + current.limit)
    }

    fun recordCollection(
        orderId: String,
        amountText: String,
        paymentMethod: String,
        reference: String,
        note: String
    ) {
        request?.cancel()
        request = scope.launch {
            try {
                val amount = amountText.trim().toBigDecimalOrNull()
                require(amount != null && amount > BigDecimal.ZERO) {
                    "সংগৃহীত টাকার পরিমাণ শূন্যের বেশি হতে হবে।"
                }
                require(paymentMethod.trim().length in 2..80) {
                    "পেমেন্ট পদ্ধতি লিখুন।"
                }
                mutable.value = mutable.value.copy(saving = true, error = null, message = null)
                repository.recordCollection(
                    orderId, amount, paymentMethod.trim(), reference.trim(), note.trim()
                )
                val current = mutable.value
                val page = repository.load(current.search, current.limit, current.offset)
                mutable.value = mutable.value.copy(
                    saving = false,
                    orders = page.orders,
                    totalCount = page.totalCount,
                    message = "কাস্টমার কালেকশন রেকর্ড হয়েছে।"
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false,
                    error = failure.message ?: "কালেকশন রেকর্ড হয়নি।"
                )
            }
        }
    }

    fun previousPage() {
        val current = mutable.value
        if (!current.loading && current.hasPrevious) load(current.search, (current.offset - current.limit).coerceAtLeast(0))
    }

    private fun load(search: String, offset: Int) {
        request?.cancel()
        request = scope.launch {
            val current = mutable.value
            mutable.value = current.copy(loading = true, search = search, offset = offset, error = null)
            try {
                val page = repository.load(search, current.limit, offset)
                mutable.value = mutable.value.copy(
                    loading = false,
                    orders = page.orders,
                    totalCount = page.totalCount,
                    limit = page.limit,
                    offset = page.offset
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "রিসেলার অর্ডার লোড হয়নি।"
                )
            }
        }
    }
}
