package com.mmbazaar.admin.feature.ownbusiness.orders.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseOwnOrderRepositoryTest {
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

    @Test fun fetchUsesOnlyReadOnlyAdminOrdersRpcAndMapsCustomerOrderSnapshot() = runBlocking {
        val gateway = FakeGateway(
            ArrayDeque(
                listOf(
                    SupabaseHttpResponse(
                        200,
                        """[{"id":"ord-1","customer_name":"Customer","phone":"01700000000","address":"Dhaka","status":"pending","total_amount":"650.00","created_at":"2026-12-29T08:00:00Z","payment_method":"cod","items":[{"qty":2},{"qty":1}]}]"""
                    )
                )
            )
        )
        val orders = SupabaseOwnOrderRepository(gateway).fetchOrders()
        assertEquals(1, orders.size)
        assertEquals("ord-1", orders.single().id)
        assertEquals("Customer", orders.single().customerName)
        assertEquals("650.00", orders.single().totalAmount.toPlainString())
        assertEquals(3, orders.single().itemCount)
        assertEquals("GET", gateway.requests.single().method)
        assertTrue(gateway.requests.single().pathAndQuery.contains("admin_get_orders"))
        assertTrue(gateway.requests.single().pathAndQuery.contains("select=*"))
    }

    @Test fun forbiddenReadIsSurfacedAsPermissionFailure() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(403, "{}"))))
        try {
            SupabaseOwnOrderRepository(gateway).fetchOrders()
            throw AssertionError("Expected permission failure")
        } catch (failure: SupabaseHttpException) {
            assertEquals(403, failure.statusCode)
        }
    }
}
