package com.mmbazaar.admin.feature.ownbusiness.purchases.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRequest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class SupabaseOwnPurchaseRepositoryTest {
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

    @Test fun purchaseUsesExactVerifiedRpcContract() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, "\"purchase-1\""))))
        val id = SupabaseOwnPurchaseRepository(gateway).recordPurchase(
            OwnPurchaseRequest("p1", 3, BigDecimal("4.567"), "Vendor", "INV", "note")
        )
        assertEquals("purchase-1", id)
        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_record_own_product_purchase", request.pathAndQuery)
        assertTrue(request.body!!.contains("\"p_product_id\":\"p1\""))
        assertTrue(request.body!!.contains("\"p_unit_cost\":4.57"))
        assertTrue(request.body!!.contains("\"p_vendor_name\":\"Vendor\""))
    }

    @Test fun forbiddenResponsePropagatesPermissionFailure() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(403, "{}"))))
        try {
            SupabaseOwnPurchaseRepository(gateway).recordPurchase(
                OwnPurchaseRequest("p1", 1, BigDecimal.ONE, "Vendor")
            )
            throw AssertionError("Expected permission failure")
        } catch (failure: SupabaseHttpException) {
            assertEquals(403, failure.statusCode)
        }
    }
}
