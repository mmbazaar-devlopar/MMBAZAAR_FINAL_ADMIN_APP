package com.mmbazaar.admin.feature.ownbusiness.finance.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class SupabaseOwnExpenseRepositoryTest {
    private class FakeGateway(private val replies: ArrayDeque<SupabaseHttpResponse>) :
        AuthenticatedSupabaseRestGateway {
        val requests = mutableListOf<AuthenticatedSupabaseRequest>()
        override suspend fun executeAuthenticated(request: AuthenticatedSupabaseRequest): SupabaseHttpResponse {
            requests += request
            return replies.removeFirst()
        }
    }

    @Test fun fetchUsesStableKeysetCursorAndBoundedRange() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(
            200, """[{"id":"expense-1","title":"Courier","amount":"120.50","by":"admin","created_at":"2026-12-29T03:00:00Z"}]"""
        ))))
        val rows = SupabaseOwnExpenseRepository(gateway) { "admin-1" }
            .fetchExpensesPage(OwnExpenseCursor("2026-12-29T03:00:00Z", "expense-2"), 50)
        assertEquals(1, rows.size)
        assertEquals("Courier", rows.single().title)
        assertEquals(0, BigDecimal("120.50").compareTo(rows.single().amount))
        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_get_own_expenses", request.pathAndQuery)
        assertTrue(request.body!!.contains("\"p_after_created_at\":\"2026-12-29T03:00:00Z\""))
        assertTrue(request.body!!.contains("\"p_after_id\":\"expense-2\""))
        assertTrue(request.body!!.contains("\"p_limit\":50"))
    }

    @Test fun firstPageDoesNotSendCursorFilter() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, "[]"))))
        SupabaseOwnExpenseRepository(gateway) { "admin-1" }.fetchExpensesPage(null, 50)
        assertEquals("POST", gateway.requests.single().method)
        assertEquals("/rest/v1/rpc/admin_get_own_expenses", gateway.requests.single().pathAndQuery)
        assertTrue(!gateway.requests.single().body.orEmpty().contains("p_after_created_at"))
    }

    @Test fun addSendsValidatedExpenseAndAuthenticatedActor() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(201, ""))))
        SupabaseOwnExpenseRepository(gateway) { "admin-1" }.addExpense(" Courier ", BigDecimal("120.50"))
        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_add_own_expense", request.pathAndQuery)
        assertTrue(request.body!!.contains("\"p_title\":\"Courier\""))
        assertTrue(request.body!!.contains("\"p_amount\":\"120.50\""))
    }

    @Test fun invalidAmountsNeverReachBackend() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(emptyList()))
        try {
            SupabaseOwnExpenseRepository(gateway) { "admin-1" }.addExpense("Courier", BigDecimal.ZERO)
            throw AssertionError("Expected validation failure")
        } catch (_: IllegalArgumentException) {
            assertTrue(gateway.requests.isEmpty())
        }
    }

    @Test fun invalidDescriptionAndPrecisionNeverReachBackend() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(emptyList()))
        val repository = SupabaseOwnExpenseRepository(gateway) { "admin-1" }
        val invalidInputs = listOf(
            "" to BigDecimal("10"),
            "x".repeat(241) to BigDecimal("10"),
            "Courier" to BigDecimal("10.001")
        )
        invalidInputs.forEach { (title, amount) ->
            try {
                repository.addExpense(title, amount)
                throw AssertionError("Expected validation failure")
            } catch (_: IllegalArgumentException) {
                assertTrue(gateway.requests.isEmpty())
            }
        }
    }

    @Test fun failedExpenseInsertIsPropagated() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(403, "{}"))))
        try {
            SupabaseOwnExpenseRepository(gateway) { "admin-1" }
                .addExpense("Courier", BigDecimal("10"))
            throw AssertionError("Expected RLS denial")
        } catch (failure: SupabaseHttpException) {
            assertEquals(403, failure.statusCode)
            assertEquals(1, gateway.requests.size)
        }
    }

    @Test fun missingActorIdentityRejectsWriteBeforeBackendCall() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(emptyList()))
        try {
            SupabaseOwnExpenseRepository(gateway) { null }.addExpense("Courier", BigDecimal("120"))
            throw AssertionError("Expected missing actor rejection")
        } catch (_: IllegalArgumentException) {
            assertTrue(gateway.requests.isEmpty())
        }
    }

    @Test fun forbiddenRlsResponseIsPropagated() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(403, "{}"))))
        try {
            SupabaseOwnExpenseRepository(gateway) { "admin-1" }.fetchExpensesPage(null, 20)
            throw AssertionError("Expected RLS denial")
        } catch (failure: SupabaseHttpException) {
            assertEquals(403, failure.statusCode)
        }
    }

    @Test fun invalidPageBoundsAreRejectedBeforeBackendCall() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(emptyList()))
        try {
            SupabaseOwnExpenseRepository(gateway) { "admin-1" }.fetchExpensesPage(null, 0)
            throw AssertionError("Expected invalid page rejection")
        } catch (_: IllegalArgumentException) {
            assertTrue(gateway.requests.isEmpty())
        }
    }

    @Test fun fetchCustomerCollectionsMapsOwnLedgerAndUsesBoundedRecentQuery() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(
            200, """[{"id":"c-1","order_id":"O-100","amount":"750.00","method":"bkash","transaction_ref":"TX-9","received_at":"2026-12-29T03:00:00Z","note":"advance"}]"""
        ))))
        val rows = SupabaseOwnExpenseRepository(gateway) { "admin-1" }.fetchCustomerCollections(0, 50)
        assertEquals(1, rows.size)
        assertEquals("O-100", rows.single().orderId)
        assertEquals(0, BigDecimal("750.00").compareTo(rows.single().amount))
        assertEquals("bkash", rows.single().method)
        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_get_own_customer_collections", request.pathAndQuery)
        assertTrue(request.body!!.contains("\"p_offset\":50"))
        assertTrue(request.body!!.contains("\"p_limit\":50"))
    }

    @Test fun collectionReadPropagatesFinanceRlsDenial() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(403, "{}"))))
        try {
            SupabaseOwnExpenseRepository(gateway) { "admin-1" }.fetchCustomerCollections(0, 50)
            throw AssertionError("Expected finance RLS denial")
        } catch (failure: SupabaseHttpException) {
            assertEquals(403, failure.statusCode)
        }
    }

    @Test fun invalidCollectionPageBoundsAreRejectedBeforeBackendCall() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(emptyList()))
        try {
            SupabaseOwnExpenseRepository(gateway) { "admin-1" }.fetchCustomerCollections(0, 0)
            throw AssertionError("Expected invalid collection page rejection")
        } catch (_: IllegalArgumentException) {
            assertTrue(gateway.requests.isEmpty())
        }
    }

    @Test fun recordCustomerCollectionUsesGuardedOwnCollectionRpc() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, "\"collection-1\""))))
        SupabaseOwnExpenseRepository(gateway) { "admin-1" }.recordCustomerCollection(
            "6a6a1e20-45b8-4c0b-a3e5-39b80a6ddf02", "O-100", BigDecimal("500.25"), "bKash", "TX-1", "Paid by customer"
        )
        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_record_own_customer_collection", request.pathAndQuery)
        assertTrue(request.body!!.contains("\"p_order_id\":\"O-100\""))
        assertTrue(request.body!!.contains("\"p_amount\":\"500.25\""))
        assertTrue(request.body!!.contains("\"p_method\":\"bKash\""))
    }

    @Test fun recordDeliveryExpenseUsesOwnOnlyExpenseRpc() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, "\"delivery-1\""))))
        SupabaseOwnExpenseRepository(gateway) { "admin-1" }.recordDeliveryExpense(
            "O-100", BigDecimal("85.00"), "Courier", "TRK-9", "Actual paid cost"
        )
        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_record_own_delivery_expense", request.pathAndQuery)
        assertTrue(request.body!!.contains("\"p_order_id\":\"O-100\""))
        assertTrue(request.body!!.contains("\"p_amount\":\"85.00\""))
        assertTrue(request.body!!.contains("\"p_provider\":\"Courier\""))
    }

}
