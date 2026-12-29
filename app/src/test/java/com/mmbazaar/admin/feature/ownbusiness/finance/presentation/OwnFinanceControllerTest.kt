package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class OwnFinanceControllerTest {
    private class FakeRepository : OwnExpenseRepository {
        val rows = mutableListOf<OwnExpense>()
        var failRefresh = false
        var addCalls = 0
        var addGate: CompletableDeferred<Unit>? = null
        val cursors = mutableListOf<OwnExpenseCursor?>()
        override suspend fun fetchExpensesPage(after: OwnExpenseCursor?, limit: Int): List<OwnExpense> {
            cursors += after
            if (failRefresh) error("refresh failed")
            val start = after?.let { cursor -> rows.indexOfFirst { it.id == cursor.id } + 1 } ?: 0
            return rows.drop(start).take(limit)
        }
        override suspend fun addExpense(title: String, amount: BigDecimal) {
            addCalls++
            addGate?.await()
            rows.add(0, OwnExpense("e$addCalls", title, amount, "admin", "2026-12-29T03:00:00Z"))
        }
    }

    @Test fun addExpensePersistsAndRefreshesLedger() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repository, scope)
            controller.addExpense("Courier", "120.50")
            assertEquals(1, repository.addCalls)
            assertEquals("Courier", controller.state.value.expenses.single().title)
            assertEquals("খরচ সংরক্ষণ হয়েছে।", controller.state.value.notice)
        } finally { scope.cancel() }
    }

    @Test fun successfulWriteWithFailedRefreshDoesNotInviteDuplicatePost() = runBlocking {
        val repository = FakeRepository().apply { failRefresh = true }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repository, scope)
            controller.addExpense("Courier", "120")
            assertEquals(1, repository.addCalls)
            assertEquals("খরচ সংরক্ষণ হয়েছে। তালিকা রিফ্রেশ করুন।", controller.state.value.notice)
            assertFalse(controller.state.value.saving)
        } finally { scope.cancel() }
    }

    @Test fun invalidAmountIsRejectedBeforeRepositoryCall() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repository, scope)
            controller.addExpense("Courier", "0")
            assertEquals(0, repository.addCalls)
            assertNotNull(controller.state.value.error)
        } finally { scope.cancel() }
    }

    @Test fun searchFiltersExpenseRows() = runBlocking {
        val repository = FakeRepository()
        repository.rows += OwnExpense("e1", "Courier", BigDecimal("50"), "admin", "2026-12-29T03:00:00Z")
        repository.rows += OwnExpense("e2", "Packaging", BigDecimal("20"), "manager", "2026-12-29T03:00:00Z")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repository, scope)
            controller.load()
            controller.search("pack")
            assertEquals(listOf("Packaging"), controller.state.value.visibleExpenses.map { it.title })
        } finally { scope.cancel() }
    }

    @Test fun ledgerTotalsReflectLoadedAndFilteredExpenses() = runBlocking {
        val repository = FakeRepository()
        repository.rows += OwnExpense("e1", "Courier", BigDecimal("50.25"), "admin", "2026-12-29T03:00:00Z")
        repository.rows += OwnExpense("e2", "Packaging", BigDecimal("20.00"), "manager", "2026-12-29T03:00:00Z")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repository, scope)
            controller.load()
            assertEquals(0, BigDecimal("70.25").compareTo(controller.state.value.loadedExpenseTotal))
            controller.search("courier")
            assertEquals(0, BigDecimal("50.25").compareTo(controller.state.value.visibleExpenseTotal))
            assertEquals(1, controller.state.value.visibleExpenses.size)
        } finally { scope.cancel() }
    }

    @Test fun repeatedSubmissionWhileSavingIsIgnored() = runBlocking {
        val repository = FakeRepository().apply { addGate = CompletableDeferred() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repository, scope)
            controller.addExpense("Courier", "120")
            assertTrue(controller.state.value.saving)
            controller.addExpense("Courier duplicate", "120")
            controller.load()
            assertEquals(1, repository.addCalls)
            assertTrue(repository.cursors.isEmpty())
            repository.addGate?.complete(Unit)
            assertFalse(controller.state.value.saving)
            assertEquals("Courier", controller.state.value.expenses.single().title)
        } finally { scope.cancel() }
    }

    @Test fun paginationUsesLastStableCursorAndStopsAtEnd() = runBlocking {
        val repository = FakeRepository().apply {
            repeat(51) { index ->
                rows += OwnExpense("e${index.toString().padStart(2, '0')}", "Expense $index", BigDecimal("10"), "admin", "2026-12-29T03:00:00Z")
            }
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repository, scope)
            controller.load()
            assertEquals(50, controller.state.value.expenses.size)
            assertTrue(controller.state.value.hasMore)
            val expectedCursor = repository.rows[49].let { OwnExpenseCursor(it.createdAt, it.id) }
            controller.loadMore()
            assertEquals(51, controller.state.value.expenses.size)
            assertFalse(controller.state.value.hasMore)
            controller.loadMore()
            assertEquals(listOf(null, expectedCursor), repository.cursors)
        } finally { scope.cancel() }
    }
}
