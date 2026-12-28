package com.mmbazaar.admin.feature.ownbusiness.inventory.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class SupabaseOwnInventoryRepositoryTest {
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

    @Test fun snapshotReadsOwnProductsAndUsesGuardedSummaryRpc() = runBlocking {
        val gateway = FakeGateway(
            ArrayDeque(
                listOf(
                    SupabaseHttpResponse(
                        200,
                        """[{"id":"p1","title":"Own item","stock":8,"purchase_price":"25.50"}]"""
                    ),
                    SupabaseHttpResponse(
                        200,
                        """{"product_count":1,"stock_units":8,"stock_value":204.00,"purchase_total":100.00,"purchase_units":4,"sales_total":99999,"cost_of_goods_sold":12345,"gross_profit":87654,"purchases":[],"adjustments":[]}"""
                    )
                )
            )
        )
        val snapshot = SupabaseOwnInventoryRepository(gateway).fetchSnapshot()
        assertEquals(1, snapshot.products.size)
        assertEquals(BigDecimal("25.50"), snapshot.products.single().purchaseUnitCost)
        assertEquals(8L, snapshot.summary.stockUnits)
        assertEquals(0, snapshot.summary.stockValue.compareTo(BigDecimal("204.00")))
        assertEquals(2, gateway.requests.size)
        assertTrue(gateway.requests[0].pathAndQuery.contains("/own_products?"))
        assertTrue(gateway.requests[0].pathAndQuery.contains("supplier_id=eq.own"))
        assertEquals("/rest/v1/rpc/admin_get_own_inventory_summary", gateway.requests[1].pathAndQuery)
        // The summary's legacy sales/COGS/gross-profit values are intentionally not consumed.
    }

    @Test fun purchaseUsesVerifiedRpcAndAllowsBackendSupportedZeroUnitCost() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, "\"purchase-1\""))))
        val repository = SupabaseOwnInventoryRepository(gateway)
        val id = repository.recordPurchase("p1", 3, BigDecimal.ZERO, "Vendor", "", "")
        assertEquals("purchase-1", id)
        val request = gateway.requests.single()
        assertEquals("/rest/v1/rpc/admin_record_own_product_purchase", request.pathAndQuery)
        assertTrue(request.body!!.contains("\"p_quantity\":3"))
        assertTrue(request.body!!.contains("\"p_unit_cost\":0"))
    }

    @Test fun purchaseCostIsRoundedToLedgerTwoDecimalPlaces() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, "\"purchase-2\""))))
        SupabaseOwnInventoryRepository(gateway).recordPurchase(
            "p1", 2, BigDecimal("3.456"), "Vendor", "", ""
        )
        assertTrue(gateway.requests.single().body!!.contains("\"p_unit_cost\":3.46"))
    }

    @Test fun adjustmentUsesVerifiedRpcAndRequiredReason() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, "\"adjustment-1\""))))
        val repository = SupabaseOwnInventoryRepository(gateway)
        val id = repository.adjustStock("p1", -2, "Damaged")
        assertEquals("adjustment-1", id)
        assertTrue(gateway.requests.single().body!!.contains("\"p_quantity_delta\":-2"))
    }

    @Test fun forbiddenRpcResponsePropagatesPermissionFailure() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(403, "{}"))))
        val repository = SupabaseOwnInventoryRepository(gateway)
        try {
            repository.adjustStock("p1", 1, "Count correction")
            throw AssertionError("Expected permission failure")
        } catch (failure: SupabaseHttpException) {
            assertEquals(403, failure.statusCode)
        }
    }
}
