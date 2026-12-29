package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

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
    val loading: Boolean = false,
    val saving: Boolean = false,
    val expenses: List<OwnExpense> = emptyList(),
    val query: String = "",
    val error: String? = null,
    val notice: String? = null,
    val hasMore: Boolean = true
) {
    val loadedExpenseTotal get() = expenses.fold(BigDecimal.ZERO) { total, expense -> total.add(expense.amount) }
    val visibleExpenseTotal get() = visibleExpenses.fold(BigDecimal.ZERO) { total, expense -> total.add(expense.amount) }
    val visibleExpenses get() = expenses.filter {
        query.isBlank() || it.title.contains(query.trim(), ignoreCase = true) ||
            it.by.contains(query.trim(), ignoreCase = true)
    }
}

class OwnFinanceController(
    private val repository: OwnExpenseRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnFinanceState())
    val state: StateFlow<OwnFinanceState> = mutable.asStateFlow()
    private var nextCursor: OwnExpenseCursor? = null
    private val pageSize = 50

    fun load(refresh: Boolean = true) {
        val current = mutable.value
        if (current.loading || current.saving) return
        if (refresh) nextCursor = null
        mutable.value = current.copy(loading = true, error = null, notice = null,
            expenses = if (refresh) emptyList() else current.expenses)
        scope.launch {
            try {
                val page = repository.fetchExpensesPage(if (refresh) null else nextCursor, pageSize)
                nextCursor = page.lastOrNull()?.let { OwnExpenseCursor(it.createdAt, it.id) }
                mutable.value = mutable.value.copy(
                    loading = false,
                    expenses = if (refresh) page else mutable.value.expenses + page,
                    hasMore = page.size == pageSize
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false, error = failure.message ?: "খরচের তালিকা লোড করা যায়নি।"
                )
            }
        }
    }

    fun search(query: String) {
        mutable.value = mutable.value.copy(query = query)
    }

    fun addExpense(title: String, amountText: String) {
        if (mutable.value.loading || mutable.value.saving) return
        val amount = runCatching { BigDecimal(amountText.trim()) }.getOrNull()
        if (title.isBlank() || amount == null || amount <= BigDecimal.ZERO || amount.scale() > 2) {
            mutable.value = mutable.value.copy(error = "সঠিক বিবরণ ও ধনাত্মক খরচের পরিমাণ লিখুন।")
            return
        }
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.addExpense(title, amount)
                // Once POST succeeds, never report the write as failed just because
                // the follow-up refresh failed; that would invite a duplicate submission.
                nextCursor = null
                try {
                    val page = repository.fetchExpensesPage(null, pageSize)
                    nextCursor = page.lastOrNull()?.let { OwnExpenseCursor(it.createdAt, it.id) }
                    mutable.value = mutable.value.copy(
                        saving = false, expenses = page, hasMore = page.size == pageSize,
                        notice = "খরচ সংরক্ষণ হয়েছে।"
                    )
                } catch (refreshFailure: Exception) {
                    if (refreshFailure is CancellationException) throw refreshFailure
                    mutable.value = mutable.value.copy(
                        saving = false,
                        notice = "খরচ সংরক্ষণ হয়েছে। তালিকা রিফ্রেশ করুন।",
                        error = refreshFailure.message
                    )
                }
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "খরচ সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }

    fun loadMore() {
        if (mutable.value.hasMore && !mutable.value.loading && !mutable.value.saving) load(refresh = false)
    }
}
