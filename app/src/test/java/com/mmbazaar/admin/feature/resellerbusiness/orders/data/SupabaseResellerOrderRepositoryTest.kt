package com.mmbazaar.admin.feature.resellerbusiness.orders.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class SupabaseResellerOrderRepositoryTest {
    private class FakeGateway(
        private val response: SupabaseHttpResponse
    ) : AuthenticatedSupabaseRestGateway {
        val requests = mutableListOf<AuthenticatedSupabaseRequest>()

        override suspend fun executeAuthenticated(
            request: AuthenticatedSupabaseRequest
        ): SupabaseHttpResponse {
            requests += request
            return response
        }
    }

    @Test
    fun loadMapsOrderCollectionsAndImmutablePriceSnapshots() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(200, validPage()))
        val page = SupabaseResellerOrderRepository(gateway).load("01700000000", 30, 0)

        assertEquals(1, page.totalCount)
        assertEquals(30, page.limit)
        assertEquals(0, page.offset)
        assertEquals("ord-1", page.orders.single().id)
        assertEquals(BigDecimal("100.00"), page.orders.single().productSubtotal)
        assertEquals(BigDecimal("25.00"), page.orders.single().customerCollectedTotal)
        assertEquals(BigDecimal("40.00"), page.orders.single().items.single().sourceBasePriceSnapshot)
        assertEquals(BigDecimal("25.000"), page.orders.single().items.single().resellerMarkupPercentSnapshot)
        assertEquals(BigDecimal("50.00"), page.orders.single().items.single().customerPriceSnapshot)
        assertEquals(BigDecimal("5.00"), page.orders.single().items.single().deliveryChargeSnapshot)
        assertEquals(BigDecimal("25.00"), page.orders.single().collections.single().amount)
        assertEquals("POST", gateway.requests.single().method)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests.single().pathAndQuery)
    }

    @Test
    fun missingOrderSubtotalIsRejectedInsteadOfDefaultingToZero() = runBlocking {
        val malformed = validPage().replace("\"product_subtotal\": 100.00,", "")
        val gateway = FakeGateway(SupabaseHttpResponse(200, malformed))

        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseResellerOrderRepository(gateway).load("", 30, 0) }
        }
        assertTrue(failure.message.orEmpty().contains("product_subtotal"))
    }

    @Test
    fun malformedCollectionAmountIsRejectedInsteadOfDefaultingToZero() = runBlocking {
        val malformed = validPage().replace("\"amount\": 25.00", "\"amount\":\"not-money\"")
        val gateway = FakeGateway(SupabaseHttpResponse(200, malformed))

        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseResellerOrderRepository(gateway).load("", 30, 0) }
        }
        assertTrue(failure.message.orEmpty().contains("amount"))
    }

    @Test
    fun malformedItemPriceSnapshotIsRejectedInsteadOfDefaultingToZero() = runBlocking {
        val malformed = validPage().replace(
            "\"customer_price_snapshot\": 50.00",
            "\"customer_price_snapshot\":\"invalid\""
        )
        val gateway = FakeGateway(SupabaseHttpResponse(200, malformed))

        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseResellerOrderRepository(gateway).load("", 30, 0) }
        }
        assertTrue(failure.message.orEmpty().contains("customer_price_snapshot"))
    }

    @Test
    fun invalidPaginationIsRejectedBeforeCallingBackend() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(200, validPage()))
        val repository = SupabaseResellerOrderRepository(gateway)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.load("", 0, 0) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.load("", 30, -1) }
        }
        assertTrue(gateway.requests.isEmpty())
    }

    private fun validPage() = """
        {
          "items": [{
            "id": "ord-1",
            "reseller_id": "res-1",
            "reseller_name": "Seller",
            "reseller_phone": "01700000000",
            "submitted_via": "reseller_website",
            "customer_name": "Customer",
            "customer_phone": "01800000000",
            "delivery_address": "Dhaka",
            "customer_note": "",
            "product_subtotal": 100.00,
            "delivery_charge_scope_snapshot": "per_product",
            "status": "submitted",
            "submitted_at": "2026-12-30T08:00:00Z",
            "customer_collected_total": 25.00,
            "collections": [{
              "id": "col-1",
              "amount": 25.00,
              "payment_method": "bKash",
              "reference": "tx-1",
              "note": "",
              "received_at": "2026-12-30T08:10:00Z"
            }],
            "items": [{
              "id": "item-1",
              "catalogue_product_id": "catalogue-1",
              "source_sector": "own_business",
              "source_product_id": "product-1",
              "source_supplier_id": null,
              "product_title": "Shirt",
              "quantity": 2,
              "source_base_price_snapshot": 40.00,
              "reseller_markup_percent_snapshot": 25.000,
              "customer_price_snapshot": 50.00,
              "delivery_charge_snapshot": 5.00,
              "product_subtotal_snapshot": 100.00
            }]
          }],
          "total_count": 1,
          "limit": 30,
          "offset": 0
        }
    """.trimIndent()
}
