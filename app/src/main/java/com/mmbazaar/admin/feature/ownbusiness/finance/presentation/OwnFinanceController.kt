package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class OwnFinanceState(
    val loading: Boolean = false, val saving: Boolean = false,
    val expenses: List<OwnExpense> = emptyList(),
    val collections: List<OwnCustomerCollection> = emptyList(),
    val collectionsLoading: Boolean = false, val collectionsError: String? = null,
    val collectionsHasMore: Boolean = true,
    val query: String = "", val collectionQuery: String = "", val error: String? = null, val notice: String? = null,
    val hasMore: Boolean = true
) {
    val loadedExpenseTotal get() = expenses.fold(BigDecimal.ZERO) { t, e -> t.add(e.amount) }
    val visibleExpenseTotal get() = visibleExpenses.fold(BigDecimal.ZERO) { t, e -> t.add(e.amount) }
    val recentCollectionTotal get() = collections.fold(BigDecimal.ZERO) { t, c -> t.add(c.amount) }
    val visibleExpenses get() = expenses.filter { query.isBlank() || it.title.contains(query.trim(), true) || it.by.contains(query.trim(), true) }
    val visibleCollections get() = collections.filter { row -> collectionQuery.isBlank() || row.orderId.contains(collectionQuery.trim(), true) || row.method.contains(collectionQuery.trim(), true) || row.transactionRef.contains(collectionQuery.trim(), true) || row.note.contains(collectionQuery.trim(), true) }
}

class OwnFinanceController(private val repository: OwnExpenseRepository, private val scope: CoroutineScope) {
    private val mutable = MutableStateFlow(OwnFinanceState())
    val state: StateFlow<OwnFinanceState> = mutable.asStateFlow()
    private var nextCursor: OwnExpenseCursor? = null
    private var nextCollectionOffset = 0
    private val pageSize = 50

    fun load(refresh: Boolean = true) {
        val current = mutable.value
        if (current.loading || current.saving) return
        if (refresh) nextCursor = null
        mutable.value = current.copy(loading = true, error = null, notice = null, expenses = if (refresh) emptyList() else current.expenses)
        if (refresh) {
            nextCollectionOffset = 0
            loadCustomerCollections(refresh = true)
        }
        scope.launch {
            try {
                val page = repository.fetchExpensesPage(if (refresh) null else nextCursor, pageSize)
                nextCursor = page.lastOrNull()?.let { OwnExpenseCursor(it.createdAt, it.id) }
                mutable.value = mutable.value.copy(loading = false, expenses = if (refresh) page else mutable.value.expenses + page, hasMore = page.size == pageSize)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false); throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(loading = false, error = failure.message ?: "খরচের তালিকা লোড করা যায়নি।")
            }
        }
    }

    private fun loadCustomerCollections(refresh: Boolean) {
        if (mutable.value.collectionsLoading || (!refresh && !mutable.value.collectionsHasMore)) return
        val offset = if (refresh) 0 else nextCollectionOffset
        mutable.value = mutable.value.copy(collectionsLoading = true, collectionsError = null)
        scope.launch {
            try {
                val rows = repository.fetchCustomerCollections(offset, pageSize)
                nextCollectionOffset = offset + rows.size
                mutable.value = mutable.value.copy(
                    collections = if (refresh) rows else mutable.value.collections + rows,
                    collectionsLoading = false,
                    collectionsError = null,
                    collectionsHasMore = rows.size == pageSize
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(collectionsLoading = false); throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(collectionsLoading = false, collectionsError = failure.message ?: "গ্রাহক পেমেন্টের হিসাব লোড করা যায়নি।")
            }
        }
    }

    fun loadMoreCollections() { loadCustomerCollections(refresh = false) }

    fun search(query: String) { mutable.value = mutable.value.copy(query = query) }
    fun searchCollections(query: String) { mutable.value = mutable.value.copy(collectionQuery = query) }

    fun addExpense(title: String, amountText: String) {
        if (mutable.value.loading || mutable.value.saving) return
        val amount = runCatching { BigDecimal(amountText.trim()) }.getOrNull()
        if (title.isBlank() || amount == null || amount <= BigDecimal.ZERO || amount.scale() > 2) {
            mutable.value = mutable.value.copy(error = "সঠিক বিবরণ ও ধনাত্মক খরচের পরিমাণ লিখুন।"); return
        }
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.addExpense(title, amount); nextCursor = null
                try {
                    val page = repository.fetchExpensesPage(null, pageSize)
                    nextCursor = page.lastOrNull()?.let { OwnExpenseCursor(it.createdAt, it.id) }
                    mutable.value = mutable.value.copy(saving = false, expenses = page, hasMore = page.size == pageSize, notice = "খরচ সংরক্ষণ হয়েছে।")
                } catch (refreshFailure: Exception) {
                    if (refreshFailure is CancellationException) throw refreshFailure
                    mutable.value = mutable.value.copy(saving = false, notice = "খরচ সংরক্ষণ হয়েছে। তালিকা রিফ্রেশ করুন।", error = refreshFailure.message)
                }
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false); throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(saving = false, error = failure.message ?: "খরচ সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun loadMore() { if (mutable.value.hasMore && !mutable.value.loading && !mutable.value.saving) load(refresh = false) }
}
