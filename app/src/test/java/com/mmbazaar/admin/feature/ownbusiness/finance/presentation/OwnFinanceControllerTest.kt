package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionOutcomeUnknownException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class OwnFinanceControllerTest {
    private class FakeRepository : OwnExpenseRepository {
        val rows = mutableListOf<OwnExpense>()
        val collections = mutableListOf<OwnCustomerCollection>()
        var failRefresh = false
        var addCalls = 0
        var addGate: CompletableDeferred<Unit>? = null
        val cursors = mutableListOf<OwnExpenseCursor?>()
        val collectionRequestIds = mutableListOf<String>()
        val collectionReceiptsByRequest = mutableMapOf<String, String>()
        var failCollectionAfterCommitOnce = false
        override suspend fun fetchExpensesPage(after: OwnExpenseCursor?, limit: Int): List<OwnExpense> {
            cursors += after
            if (failRefresh) error("refresh failed")
            val start = after?.let { cursor -> rows.indexOfFirst { it.id == cursor.id } + 1 } ?: 0
            return rows.drop(start).take(limit)
        }
        override suspend fun fetchCustomerCollections(offset: Int, limit: Int) = collections.drop(offset).take(limit)
        override suspend fun recordCustomerCollection(requestId: String, orderId: String, amount: BigDecimal, method: String, transactionRef: String, note: String) {
            collectionRequestIds += requestId
            val existing = collectionReceiptsByRequest[requestId]
            if (existing == null) {
                val id = "c" + (collections.size + 1)
                collections.add(0, OwnCustomerCollection(id, orderId, amount, method, transactionRef, "2026-12-29T03:00:00Z", note))
                collectionReceiptsByRequest[requestId] = id
            }
            if (failCollectionAfterCommitOnce) {
                failCollectionAfterCommitOnce = false
                throw OwnCollectionOutcomeUnknownException()
            }
        }
        override suspend fun fetchDeliveryExpenses(offset: Int, limit: Int) = emptyList<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense>()
        override suspend fun recordDeliveryExpense(orderId: String, amount: BigDecimal, provider: String, trackingRef: String, note: String) = Unit
        override suspend fun addExpense(title: String, amount: BigDecimal) {
            addCalls++; addGate?.await()
            rows.add(0, OwnExpense("e$addCalls", title, amount, "admin", "2026-12-29T03:00:00Z"))
        }
    }

    @Test fun addExpensePersistsAndRefreshesLedger() = runBlocking {
        val repo = FakeRepository(); val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repo, scope); controller.addExpense("Courier", "120.50")
            assertEquals(1, repo.addCalls); assertEquals("Courier", controller.state.value.expenses.single().title)
            assertEquals("খরচ সংরক্ষণ হয়েছে।", controller.state.value.notice)
        } finally { scope.cancel() }
    }

    @Test fun successfulWriteWithFailedRefreshDoesNotInviteDuplicatePost() = runBlocking {
        val repo = FakeRepository().apply { failRefresh = true }; val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repo, scope); controller.addExpense("Courier", "120")
            assertEquals(1, repo.addCalls); assertEquals("খরচ সংরক্ষণ হয়েছে। তালিকা রিফ্রেশ করুন।", controller.state.value.notice)
            assertFalse(controller.state.value.saving)
        } finally { scope.cancel() }
    }

    @Test fun invalidAmountIsRejectedBeforeRepositoryCall() = runBlocking {
        val repo = FakeRepository(); val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try { OwnFinanceController(repo, scope).addExpense("Courier", "0"); assertEquals(0, repo.addCalls) }
        finally { scope.cancel() }
    }

    @Test fun ambiguousCollectionRetryReusesRequestIdWithoutDuplicateReceipt() = runBlocking {
        val repo = FakeRepository().apply { failCollectionAfterCommitOnce = true }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repo, scope)
            controller.recordCustomerCollection("OWN-1", "250.00", "Cash", "", "counter receipt")
            assertTrue(controller.state.value.collectionOutcomeUnknown)
            assertEquals(1, repo.collections.size)
            controller.retryCustomerCollection()
            assertFalse(controller.state.value.collectionOutcomeUnknown)
            assertEquals(1, repo.collections.size)
            assertEquals(2, repo.collectionRequestIds.size)
            assertEquals(repo.collectionRequestIds[0], repo.collectionRequestIds[1])
            assertEquals("গ্রাহকের পেমেন্ট সংগ্রহ সংরক্ষিত হয়েছে। এটি নিজে থেকে order status বা revenue পরিবর্তন করে না.", controller.state.value.notice)
        } finally { scope.cancel() }
    }

    @Test fun searchFiltersExpenseRows() = runBlocking {
        val repo = FakeRepository()
        repo.rows += OwnExpense("e1", "Courier", BigDecimal("50"), "admin", "2026-12-29T03:00:00Z")
        repo.rows += OwnExpense("e2", "Packaging", BigDecimal("20"), "manager", "2026-12-29T03:00:00Z")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try { val c = OwnFinanceController(repo, scope); c.load(); c.search("pack"); assertEquals(listOf("Packaging"), c.state.value.visibleExpenses.map { it.title }) }
        finally { scope.cancel() }
    }

    @Test fun expenseAndCollectionTotalsAreSeparated() = runBlocking {
        val repo = FakeRepository()
        repo.rows += OwnExpense("e1", "Courier", BigDecimal("50.25"), "admin", "2026-12-29T03:00:00Z")
        repo.collections += OwnCustomerCollection("c1", "O-1", BigDecimal("500"), "cash", "", "2026-12-29T03:00:00Z", "")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val c = OwnFinanceController(repo, scope); c.load()
            assertEquals(0, BigDecimal("50.25").compareTo(c.state.value.loadedExpenseTotal))
            assertEquals(0, BigDecimal("500").compareTo(c.state.value.recentCollectionTotal))
            c.search("courier"); assertEquals(0, BigDecimal("50.25").compareTo(c.state.value.visibleExpenseTotal))
        } finally { scope.cancel() }
    }

    @Test fun repeatedSubmissionWhileSavingIsIgnored() = runBlocking {
        val repo = FakeRepository().apply { addGate = CompletableDeferred() }; val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val c = OwnFinanceController(repo, scope); c.addExpense("Courier", "120")
            assertTrue(c.state.value.saving); c.addExpense("Duplicate", "120"); c.load()
            assertEquals(1, repo.addCalls); assertTrue(repo.cursors.isEmpty())
            repo.addGate?.complete(Unit); assertFalse(c.state.value.saving)
        } finally { scope.cancel() }
    }

    @Test fun paginationUsesLastStableCursorAndStopsAtEnd() = runBlocking {
        val repo = FakeRepository().apply { repeat(51) { i -> rows += OwnExpense("e${i.toString().padStart(2, '0')}", "Expense $i", BigDecimal("10"), "admin", "2026-12-29T03:00:00Z") } }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val c = OwnFinanceController(repo, scope); c.load()
            assertEquals(50, c.state.value.expenses.size); assertTrue(c.state.value.hasMore)
            val cursor = repo.rows[49].let { OwnExpenseCursor(it.createdAt, it.id) }
            c.loadMore(); assertEquals(51, c.state.value.expenses.size); assertFalse(c.state.value.hasMore)
            c.loadMore(); assertEquals(listOf(null, cursor), repo.cursors)
        } finally { scope.cancel() }
    }
}
