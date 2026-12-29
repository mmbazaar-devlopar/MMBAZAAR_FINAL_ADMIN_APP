package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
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
import java.time.Instant

class OwnFinanceControllerTest {
    private class FakeRepository : OwnExpenseRepository {
        val rows = mutableListOf<OwnExpense>()
        var failRefresh = false
        var addCalls = 0
        override suspend fun fetchExpensesPage(offset: Int, limit: Int): List<OwnExpense> {
            if (failRefresh) error("refresh failed")
            return rows.drop(offset).take(limit)
        }
        override suspend fun addExpense(title: String, amount: BigDecimal) {
            addCalls++
            rows.add(0, OwnExpense("e$addCalls", title, amount, "admin", Instant.parse("2026-12-29T03:00:00Z")))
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
        repository.rows += OwnExpense("e1", "Courier", BigDecimal("50"), "admin", Instant.parse("2026-12-29T03:00:00Z"))
        repository.rows += OwnExpense("e2", "Packaging", BigDecimal("20"), "admin", Instant.parse("2026-12-29T03:00:00Z"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnFinanceController(repository, scope)
            controller.load()
            controller.search("pack")
            assertEquals(listOf("Packaging"), controller.state.value.visibleExpenses.map { it.title })
        } finally { scope.cancel() }
    }
}
