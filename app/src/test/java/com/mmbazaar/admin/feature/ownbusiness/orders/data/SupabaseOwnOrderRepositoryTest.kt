package com.mmbazaar.admin.feature.ownbusiness.orders.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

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

    @Test fun fetchUsesOnlyReadOnlyOwnOrdersRpcAndMapsCustomerOrderSnapshot() = runBlocking {
        val gateway = FakeGateway(
            ArrayDeque(
                listOf(
                    SupabaseHttpResponse(
                        200,
                        """[{"id":"ord-1","customer_name":"Customer","phone":"01700000000","address":"Dhaka","status":"pending","total_amount":"650.00","created_at":"2026-12-29T08:00:00Z","payment_method":"cod","items":[{"title":"Shirt","qty":2,"selectedSize":"L","selectedColor":"Blue","purchasePrice":250,"supplierId":"supplier-1"},{"title":"Cap","qty":1}],"status_history":[{"status":"pending","at":"2026-12-29T08:00:00Z","by":"admin@example.com"},{"status":"confirmed","at":"2026-12-29T08:10:00Z","by":"admin@example.com"}],"delivery_zone":"Dhaka North","courier_info":{"provider":"Courier X","tracking_id":"TRK-100"},"refund_status":"none","refund_reason":""}]"""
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
        assertEquals("Shirt", orders.single().items.first().title)
        assertEquals("L", orders.single().items.first().selectedSize)
        assertEquals("Blue", orders.single().items.first().selectedColor)
        assertEquals(2, orders.single().statusHistory.size)
        assertEquals("confirmed", orders.single().statusHistory.last().status)
        assertEquals("Dhaka North", orders.single().deliveryZone)
        assertEquals("Courier X", orders.single().courierInfo["provider"])
        assertEquals("TRK-100", orders.single().courierInfo["tracking_id"])
        assertEquals("none", orders.single().refundStatus)
        assertEquals("", orders.single().refundReason)
        assertEquals("GET", gateway.requests.single().method)
        assertTrue(gateway.requests.single().pathAndQuery.contains("admin_get_own_orders"))
        assertTrue(gateway.requests.single().pathAndQuery.contains("select=*"))
    }


    @Test fun absentDeliveryAndRefundMetadataRemainEmptyRatherThanInvented() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(
            200, """[{"id":"ord-no-delivery","total_amount":"99.00"}]"""
        ))))

        val order = SupabaseOwnOrderRepository(gateway).fetchOrders().single()

        assertEquals("", order.deliveryZone)
        assertTrue(order.courierInfo.isEmpty())
        assertEquals("", order.refundStatus)
        assertEquals("", order.refundReason)
        assertTrue(order.statusHistory.isEmpty())
    }

    @Test fun malformedCustomerOrderTotalIsRejectedInsteadOfDefaultingToZero() = runBlocking {
        val gateway = FakeGateway(
            ArrayDeque(
                listOf(
                    SupabaseHttpResponse(
                        200,
                        """[{"id":"ord-invalid","total_amount":"not-a-number"}]"""
                    )
                )
            )
        )
        try {
            SupabaseOwnOrderRepository(gateway).fetchOrders()
            throw AssertionError("Expected malformed financial snapshot to be rejected")
        } catch (failure: IllegalArgumentException) {
            assertTrue(failure.message.orEmpty().contains("total_amount"))
        }
    }

    @Test fun missingAndNullCustomerOrderTotalsAreRejected() = runBlocking {
        val malformedBodies = listOf(
            """[{"id":"ord-missing"}]""",
            """[{"id":"ord-null","total_amount":null}]"""
        )
        malformedBodies.forEach { body ->
            val gateway = FakeGateway(
                ArrayDeque(listOf(SupabaseHttpResponse(200, body)))
            )
            try {
                SupabaseOwnOrderRepository(gateway).fetchOrders()
                throw AssertionError("Expected missing/null order total to be rejected")
            } catch (failure: IllegalArgumentException) {
                assertTrue(failure.message.orEmpty().contains("total_amount"))
            }
        }
    }

    @Test fun missingOrderIdentityIsRejectedInsteadOfSilentlyDroppingRow() = runBlocking {
        val gateway = FakeGateway(
            ArrayDeque(listOf(SupabaseHttpResponse(200, """[{"total_amount":"0.00"}]""")))
        )
        try {
            SupabaseOwnOrderRepository(gateway).fetchOrders()
            throw AssertionError("Expected missing order ID to be rejected")
        } catch (failure: IllegalArgumentException) {
            assertTrue(failure.message.orEmpty().contains("order ID"))
        }
    }

    @Test fun fetchOrdersPaginatesWithoutSkippingThePageBoundary() = runBlocking {
        val firstPage = (1..500).joinToString(",") { index ->
            """{"id":"ord-$index","total_amount":"10.00"}"""
        }
        val gateway = FakeGateway(
            ArrayDeque(
                listOf(
                    SupabaseHttpResponse(200, "[$firstPage]"),
                    SupabaseHttpResponse(200, """[{"id":"ord-501","total_amount":"20.00"}]""")
                )
            )
        )

        val orders = SupabaseOwnOrderRepository(gateway).fetchOrders()

        assertEquals(501, orders.size)
        assertEquals("ord-1", orders.first().id)
        assertEquals("ord-501", orders.last().id)
        assertEquals("0-499", gateway.requests[0].headers["Range"])
        assertEquals("500-999", gateway.requests[1].headers["Range"])
        assertEquals(2, gateway.requests.size)
    }


    @Test fun duplicateOrderAcrossPagesIsRejectedInsteadOfDoubleCounting() = runBlocking {
        val firstPage = (1..500).joinToString(",") { index ->
            """{"id":"ord-$index","total_amount":"10.00"}"""
        }
        val gateway = FakeGateway(
            ArrayDeque(
                listOf(
                    SupabaseHttpResponse(200, "[$firstPage]"),
                    SupabaseHttpResponse(
                        200,
                        """[{"id":"ord-500","total_amount":"10.00"}]"""
                    )
                )
            )
        )

        try {
            SupabaseOwnOrderRepository(gateway).fetchOrders()
            throw AssertionError("Expected duplicate order ID to be rejected")
        } catch (failure: IllegalArgumentException) {
            assertTrue(failure.message.orEmpty().contains("duplicate order ID"))
        }
        assertEquals(2, gateway.requests.size)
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
    @Test fun dashboardSummaryUsesOwnOnlyAggregateRpc() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(
            200, """{"order_count":4,"stored_order_total":"1250.50"}"""
        ))))
        val summary = SupabaseOwnOrderRepository(gateway).fetchSummary()
        assertEquals(4, summary.orderCount)
        assertEquals(0, BigDecimal("1250.50").compareTo(summary.storedOrderTotal))
        assertEquals("POST", gateway.requests.single().method)
        assertEquals("/rest/v1/rpc/admin_get_own_order_summary", gateway.requests.single().pathAndQuery)
    }

}
