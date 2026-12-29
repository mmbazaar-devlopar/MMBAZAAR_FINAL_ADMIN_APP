package com.mmbazaar.admin.feature.ownbusiness.finance.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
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

    @Test fun fetchUsesBoundedAuthenticatedRangeAndMapsRows() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(
            200, """[{"id":7,"title":"Courier","amount":"120.50","by":"admin","created_at":"2026-12-29T03:00:00Z"}]"""
        ))))
        val rows = SupabaseOwnExpenseRepository(gateway) { "admin-1" }.fetchExpensesPage(50, 50)
        assertEquals(1, rows.size)
        assertEquals("Courier", rows.single().title)
        assertEquals(0, BigDecimal("120.50").compareTo(rows.single().amount))
        assertEquals("50-99", gateway.requests.single().headers["Range"])
        assertEquals("GET", gateway.requests.single().method)
    }

    @Test fun addSendsValidatedExpenseAndAuthenticatedActor() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(201, ""))))
        SupabaseOwnExpenseRepository(gateway) { "admin-1" }.addExpense(" Courier ", BigDecimal("120.50"))
        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/expenses", request.pathAndQuery)
        assertTrue(request.body!!.contains("\"title\":\"Courier\""))
        assertTrue(request.body!!.contains("\"by\":\"admin-1\""))
        assertTrue(request.body!!.contains("\"created_by\":\"admin-1\""))
        assertEquals("return=minimal", request.headers["Prefer"])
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
            SupabaseOwnExpenseRepository(gateway) { "admin-1" }.fetchExpensesPage(0, 20)
            throw AssertionError("Expected RLS denial")
        } catch (failure: SupabaseHttpException) {
            assertEquals(403, failure.statusCode)
        }
    }

    @Test fun invalidPageBoundsAreRejectedBeforeBackendCall() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(emptyList()))
        try {
            SupabaseOwnExpenseRepository(gateway) { "admin-1" }.fetchExpensesPage(-1, 50)
            throw AssertionError("Expected invalid page rejection")
        } catch (_: IllegalArgumentException) {
            assertTrue(gateway.requests.isEmpty())
        }
    }
}
