package com.mmbazaar.admin.feature.ownbusiness.customers.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerContact
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnCustomerControllerTest {
    private class FakeRepository : OwnCustomerRepository {
        val rows = (0 until 105).map { index ->
            customer("customer-$index", "Customer $index", "017" + index.toString().padStart(8, '0'))
        }
        val requests = mutableListOf<Triple<Int, Int, String>>()
        var failure: Exception? = null

        override suspend fun fetchCustomersPage(offset: Int, limit: Int, query: String): List<OwnCustomerContact> {
            requests += Triple(offset, limit, query)
            failure?.let { throw it }
            return rows.filter {
                query.isBlank() ||
                    it.customerName.contains(query, ignoreCase = true) ||
                    it.phone.contains(query) ||
                    it.address.contains(query, ignoreCase = true)
            }.drop(offset).take(limit)
        }
    }

    @Test
    fun paginationUsesIncreasingOffsetsAndStopsAtEnd() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnCustomerController(repository, scope)
            controller.load()
            assertEquals(50, controller.state.value.customers.size)
            assertTrue(controller.state.value.hasMore)
            controller.loadMore()
            assertEquals(100, controller.state.value.customers.size)
            assertTrue(controller.state.value.hasMore)
            controller.loadMore()
            assertEquals(105, controller.state.value.customers.size)
            assertFalse(controller.state.value.hasMore)
            controller.loadMore()
            assertEquals(listOf(0, 50, 100), repository.requests.map { it.first })
            assertEquals(105, controller.state.value.customers.map { it.customerKey }.distinct().size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun searchDebounceResetsPaginationAndUsesNewQuery() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnCustomerController(repository, scope)
            controller.load()
            controller.loadMore()
            assertEquals(100, controller.state.value.customers.size)
            controller.search("Customer 104")
            delay(350)
            assertEquals("Customer 104", controller.state.value.query)
            assertEquals(listOf("customer-104"), controller.state.value.customers.map { it.customerKey })
            assertEquals(0, repository.requests.last().first)
            assertEquals("Customer 104", repository.requests.last().third)
            assertFalse(controller.state.value.hasMore)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun forbiddenResponseSetsPermissionDenied() = runBlocking {
        val repository = FakeRepository().apply { failure = SupabaseHttpException(403) }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnCustomerController(repository, scope)
            controller.load()
            assertTrue(controller.state.value.permissionDenied)
            assertFalse(controller.state.value.loading)
            assertTrue(controller.state.value.error != null)
            assertTrue(controller.state.value.customers.isEmpty())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun transientFailureCanBeRetriedWithoutLosingQuery() = runBlocking {
        val repository = FakeRepository().apply { failure = IllegalStateException("network unavailable") }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnCustomerController(repository, scope)
            controller.search("Customer 104")
            delay(350)
            assertTrue(controller.state.value.error != null)
            repository.failure = null
            controller.load()
            assertEquals("Customer 104", controller.state.value.query)
            assertEquals(listOf("customer-104"), controller.state.value.customers.map { it.customerKey })
            assertFalse(controller.state.value.loading)
            assertEquals(null, controller.state.value.error)
        } finally {
            scope.cancel()
        }
    }

    private fun customer(key: String, name: String, phone: String) = OwnCustomerContact(
        customerKey = key,
        customerName = name,
        phone = phone,
        address = "Dhaka",
        orderCount = 1,
        lastOrderAt = "2026-12-30T10:00:00Z"
    )
}
