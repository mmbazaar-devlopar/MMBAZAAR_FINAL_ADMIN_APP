package com.mmbazaar.admin.feature.ownbusiness.customers.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseOwnCustomerRepositoryTest {
    private class FakeGateway(
        private val responses: ArrayDeque<SupabaseHttpResponse>
    ) : AuthenticatedSupabaseRestGateway {
        val requests = mutableListOf<AuthenticatedSupabaseRequest>()

        override suspend fun executeAuthenticated(
            request: AuthenticatedSupabaseRequest
        ): SupabaseHttpResponse {
            requests += request
            return responses.removeFirst()
        }
    }

    @Test
    fun fetchUsesOwnOnlyRpcAndMapsCanonicalCustomerFields() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(
            200,
            """[{"customer_key":"own-customer-1","customer_name":"Rahim","phone":"01700000000","address":"Dhaka","order_count":3,"first_order_at":"2026-12-01T09:00:00Z","last_order_at":"2026-12-30T10:00:00Z"}]"""
        ))))

        val rows = SupabaseOwnCustomerRepository(gateway)
            .fetchCustomersPage(offset = 50, limit = 50, query = " Rahim ")

        assertEquals(1, rows.size)
        val customer = rows.single()
        assertEquals("own-customer-1", customer.customerKey)
        assertEquals("Rahim", customer.customerName)
        assertEquals("01700000000", customer.phone)
        assertEquals("Dhaka", customer.address)
        assertEquals(3L, customer.orderCount)
        assertEquals("2026-12-01T09:00:00Z", customer.firstOrderAt)
        assertEquals("2026-12-30T10:00:00Z", customer.lastOrderAt)

        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_get_own_customer_contacts", request.pathAndQuery)
        assertTrue(request.body!!.contains("\"p_offset\":50"))
        assertTrue(request.body!!.contains("\"p_limit\":50"))
        assertTrue(request.body!!.contains("\"p_query\":\"Rahim\""))
    }

    @Test
    fun absentOrNullFirstOrderTimestampRemainsUnavailable() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(
            200,
            """[{"customer_key":"own-customer-2","customer_name":"Karim","phone":"","address":"","order_count":1,"last_order_at":"2026-12-30T10:00:00Z"},{"customer_key":"own-customer-3","customer_name":"Salma","phone":"","address":"","order_count":1,"first_order_at":null,"last_order_at":"2026-12-30T10:00:00Z"}]"""
        ))))

        val rows = SupabaseOwnCustomerRepository(gateway).fetchCustomersPage(0, 20, "")

        assertEquals(2, rows.size)
        assertNull(rows[0].firstOrderAt)
        assertNull(rows[1].firstOrderAt)
    }

    @Test
    fun forbiddenOwnCustomerReadIsPropagated() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(403, "{}"))))
        try {
            SupabaseOwnCustomerRepository(gateway).fetchCustomersPage(0, 50, "")
            throw AssertionError("Expected Own customer read permission denial")
        } catch (failure: SupabaseHttpException) {
            assertEquals(403, failure.statusCode)
        }
    }

    @Test
    fun invalidPageBoundsAndOverlongSearchAreRejectedBeforeBackendCall() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(emptyList()))
        val repository = SupabaseOwnCustomerRepository(gateway)
        val invalidCalls: List<suspend () -> Unit> = listOf(
            { repository.fetchCustomersPage(-1, 20, "") },
            { repository.fetchCustomersPage(0, 0, "") },
            { repository.fetchCustomersPage(0, 101, "") },
            { repository.fetchCustomersPage(0, 20, "x".repeat(101)) }
        )

        invalidCalls.forEach { call ->
            try {
                call()
                throw AssertionError("Expected invalid customer query to be rejected")
            } catch (_: IllegalArgumentException) {
                assertTrue(gateway.requests.isEmpty())
            }
        }
    }

    @Test
    fun emptyPageIsReturnedWithoutInventingCustomerRows() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, "[]"))))

        val rows = SupabaseOwnCustomerRepository(gateway).fetchCustomersPage(100, 50, "none")

        assertTrue(rows.isEmpty())
        assertEquals(1, gateway.requests.size)
    }

    @Test
    fun malformedOrderCountIsRejectedInsteadOfSilentlyBecomingZero() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(
            200,
            """[{"customer_key":"customer-1","customer_name":"Rahim","order_count":"unknown"}]"""
        ))))

        try {
            SupabaseOwnCustomerRepository(gateway).fetchCustomersPage(0, 20, "")
            throw AssertionError("Expected malformed order_count to be rejected")
        } catch (failure: IllegalStateException) {
            assertTrue(failure.message!!.contains("order_count"))
        }
    }

    @Test
    fun negativeAndFractionalOrderCountsAreRejected() = runBlocking {
        val invalidPayloads = listOf(
            """[{"customer_key":"negative","order_count":-1}]""",
            """[{"customer_key":"fractional","order_count":1.5}]"""
        )

        invalidPayloads.forEach { payload ->
            val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, payload))))
            try {
                SupabaseOwnCustomerRepository(gateway).fetchCustomersPage(0, 20, "")
                throw AssertionError("Expected invalid order_count to be rejected")
            } catch (_: IllegalArgumentException) {
                assertEquals(1, gateway.requests.size)
            }
        }
    }

    @Test
    fun missingOrderCountIsRejectedInsteadOfInventingCustomerActivity() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(
            200,
            """[{"customer_key":"customer-1","customer_name":"Rahim"}]"""
        ))))

        try {
            SupabaseOwnCustomerRepository(gateway).fetchCustomersPage(0, 20, "")
            throw AssertionError("Expected missing order_count to be rejected")
        } catch (failure: IllegalStateException) {
            assertTrue(failure.message!!.contains("order_count"))
        }
    }

}
