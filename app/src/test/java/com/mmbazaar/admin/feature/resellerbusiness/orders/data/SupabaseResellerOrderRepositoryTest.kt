package com.mmbazaar.admin.feature.resellerbusiness.orders.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import com.mmbazaar.admin.feature.resellerbusiness.orders.presentation.ResellerOrderController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class SupabaseResellerOrderRepositoryTest {
    private class FakeGateway(
        vararg responses: SupabaseHttpResponse
    ) : AuthenticatedSupabaseRestGateway {
        private val responses = responses.toList()
        private var responseIndex = 0
        val requests = mutableListOf<AuthenticatedSupabaseRequest>()

        override suspend fun executeAuthenticated(
            request: AuthenticatedSupabaseRequest
        ): SupabaseHttpResponse {
            requests += request
            val response = responses.getOrElse(responseIndex) { responses.last() }
            responseIndex += 1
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
        assertEquals(BigDecimal("0.00"), page.orders.single().customerReconciledTotal)
        assertEquals(BigDecimal("40.00"), page.orders.single().items.single().sourceBasePriceSnapshot)
        assertEquals(BigDecimal("25.000"), page.orders.single().items.single().resellerMarkupPercentSnapshot)
        assertEquals(BigDecimal("50.00"), page.orders.single().items.single().customerPriceSnapshot)
        assertEquals(BigDecimal("5.00"), page.orders.single().items.single().deliveryChargeSnapshot)
        val collection = page.orders.single().collections.single()
        assertEquals(BigDecimal("25.00"), collection.amount)
        assertEquals("pending_verification", collection.verificationStatus)
        assertEquals("", collection.reviewedAt)
        assertEquals("", collection.reviewedBy)
        assertEquals("", collection.verificationNote)
        assertEquals("POST", gateway.requests.single().method)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests.single().pathAndQuery)
    }

    @Test
    fun loadRejectsServerPageSizeThatDiffersFromRequestedPage() = runBlocking {
        val response = validPage().replace("\\"limit\\": 30", "\\"limit\\": 10")
        val gateway = FakeGateway(SupabaseHttpResponse(200, response))

        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseResellerOrderRepository(gateway).load("", limit = 30, offset = 0) }
        }

        assertTrue(failure.message.orEmpty().contains("pagination"))
        assertEquals(1, gateway.requests.size)
    }

    @Test
    fun loadRejectsServerOffsetThatDiffersFromRequestedPage() = runBlocking {
        val response = validPage().replace("\\"offset\\": 0", "\\"offset\\": 30")
        val gateway = FakeGateway(SupabaseHttpResponse(200, response))

        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseResellerOrderRepository(gateway).load("", limit = 30, offset = 0) }
        }

        assertTrue(failure.message.orEmpty().contains("pagination"))
        assertEquals(1, gateway.requests.size)
    }

    @Test
    fun loadRejectsRowsBeyondDeclaredTotalCount() = runBlocking {
        val response = validPage().replace("\\"total_count\\": 1", "\\"total_count\\": 0")
        val gateway = FakeGateway(SupabaseHttpResponse(200, response))

        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseResellerOrderRepository(gateway).load("", limit = 30, offset = 0) }
        }

        assertTrue(failure.message.orEmpty().contains("outside its declared page"))
        assertEquals(1, gateway.requests.size)
    }

    @Test
    fun loadAllFetchesEveryFilteredPageAndUsesAdvancingOffsets() = runBlocking {
        fun page(orderId: String, offset: Int) = validPage()
            .replace("\"ord-1\"", "\"$orderId\"")
            .replace("\"total_count\": 1", "\"total_count\": 2")
            .replace("\"limit\": 30", "\"limit\": 1")
            .replace("\"offset\": 0", "\"offset\": $offset")
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, page("ord-1", 0)),
            SupabaseHttpResponse(200, page("ord-2", 1))
        )

        val orders = SupabaseResellerOrderRepository(gateway).loadAll("Seller", pageSize = 1)

        assertEquals(listOf("ord-1", "ord-2"), orders.map { it.id })
        assertEquals(2, gateway.requests.size)
        assertEquals("Seller", JSONObject(gateway.requests[0].body.orEmpty()).getString("p_search"))
        assertEquals("Seller", JSONObject(gateway.requests[1].body.orEmpty()).getString("p_search"))
        assertEquals(0, JSONObject(gateway.requests[0].body.orEmpty()).getInt("p_offset"))
        assertEquals(1, JSONObject(gateway.requests[1].body.orEmpty()).getInt("p_offset"))
    }

    @Test
    fun loadAllRejectsDuplicateOrderAcrossPagesInsteadOfExportingChangedSnapshot() = runBlocking {
        fun page(offset: Int) = validPage()
            .replace("\"total_count\": 1", "\"total_count\": 2")
            .replace("\"limit\": 30", "\"limit\": 1")
            .replace("\"offset\": 0", "\"offset\": $offset")
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, page(0)),
            SupabaseHttpResponse(200, page(1))
        )

        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseResellerOrderRepository(gateway).loadAll("", pageSize = 1) }
        }

        assertTrue(failure.message.orEmpty().contains("duplicate or missing order"))
        assertEquals(2, gateway.requests.size)
    }

    @Test
    fun loadAllRejectsReportAboveConfiguredSafetyLimitBeforeFetchingMorePages() = runBlocking {
        val first = validPage()
            .replace("\"total_count\": 1", "\"total_count\": 2")
            .replace("\"limit\": 30", "\"limit\": 1")
        val gateway = FakeGateway(SupabaseHttpResponse(200, first))

        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseResellerOrderRepository(gateway).loadAll("", pageSize = 1, maxOrders = 1) }
        }

        assertTrue(failure.message.orEmpty().contains("নিরাপদ এক্সপোর্ট সীমা"))
        assertEquals(1, gateway.requests.size)
    }

    @Test
    fun loadAllRejectsChangingTotalInsteadOfExportingPartialSnapshot() = runBlocking {
        val first = validPage()
            .replace("\"total_count\": 1", "\"total_count\": 2")
            .replace("\"limit\": 30", "\"limit\": 1")
        val second = validPage()
            .replace("\"total_count\": 1", "\"total_count\": 3")
            .replace("\"limit\": 30", "\"limit\": 1")
            .replace("\"offset\": 0", "\"offset\": 1")
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, first),
            SupabaseHttpResponse(200, second)
        )

        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseResellerOrderRepository(gateway).loadAll("", pageSize = 1) }
        }
        assertTrue(failure.message.orEmpty().contains("total changed"))
        assertEquals(2, gateway.requests.size)
    }

    @Test
    fun reconciledCollectionMetadataIsMappedSeparatelyFromRecordedReceipts() = runBlocking {
        val response = validPage()
            .replace("\"customer_reconciled_total\": 0.00", "\"customer_reconciled_total\": 25.00")
            .replace("\"verification_status\": \"pending_verification\"", "\"verification_status\": \"reconciled\"")
            .replace("\"reviewed_at\": \"\"", "\"reviewed_at\": \"2026-12-30T09:00:00Z\"")
            .replace("\"reviewed_by\": \"\"", "\"reviewed_by\": \"admin-1\"")
            .replace("\"verification_note\": \"\"", "\"verification_note\": \"Bank statement matched\"")
        val gateway = FakeGateway(SupabaseHttpResponse(200, response))

        val order = SupabaseResellerOrderRepository(gateway).load("", 30, 0).orders.single()
        val collection = order.collections.single()

        assertEquals(BigDecimal("25.00"), order.customerCollectedTotal)
        assertEquals(BigDecimal("25.00"), order.customerReconciledTotal)
        assertEquals("reconciled", collection.verificationStatus)
        assertEquals("2026-12-30T09:00:00Z", collection.reviewedAt)
        assertEquals("admin-1", collection.reviewedBy)
        assertEquals("Bank statement matched", collection.verificationNote)
    }

    @Test
    fun recordCollectionSendsStableClientRequestIdAndExactSixArgumentRpcContract() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(200, "\"collection-1\""))
        val repository = SupabaseResellerOrderRepository(gateway)

        repository.recordCollection(
            orderId = "order-1",
            amount = BigDecimal("125.50"),
            paymentMethod = "bKash",
            reference = "TX-100",
            note = "Cash received at counter",
            clientRequestId = "request-uuid-1"
        )

        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_record_reseller_customer_collection", request.pathAndQuery)
        val args = JSONObject(request.body.orEmpty())
        assertEquals("order-1", args.getString("p_order_id"))
        assertEquals("125.50", args.getString("p_amount"))
        assertEquals("bKash", args.getString("p_payment_method"))
        assertEquals("TX-100", args.getString("p_reference"))
        assertEquals("Cash received at counter", args.getString("p_note"))
        assertEquals("request-uuid-1", args.getString("p_client_request_id"))
        assertEquals(6, args.length())
    }

    @Test
    fun reviewCollectionSendsTrimmedEvidenceAndIdempotencyKey() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(200, "\"review-1\""))
        val repository = SupabaseResellerOrderRepository(gateway)

        repository.reviewCollection(
            collectionEventId = "collection-1",
            decision = "reconciled",
            evidenceNote = "  Bank statement matched  ",
            clientRequestId = "review-request-1"
        )

        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_review_reseller_customer_collection", request.pathAndQuery)
        val args = JSONObject(request.body.orEmpty())
        assertEquals("collection-1", args.getString("p_collection_event_id"))
        assertEquals("reconciled", args.getString("p_decision"))
        assertEquals("Bank statement matched", args.getString("p_evidence_note"))
        assertEquals("review-request-1", args.getString("p_client_request_id"))
        assertEquals(4, args.length())
    }

    @Test
    fun reviewCollectionRejectsInvalidDecisionOrEvidenceBeforeBackendCall() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(200, "\"review-1\""))
        val repository = SupabaseResellerOrderRepository(gateway)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.reviewCollection("collection-1", "pending", "Evidence checked", "request-1")
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.reviewCollection("collection-1", "reconciled", "  ", "request-2")
            }
        }
        assertTrue(gateway.requests.isEmpty())
    }

    @Test
    fun controllerReusesRequestIdAfterAmbiguousFailureForIdenticalCollectionPayload() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(500, "{\"message\":\"temporary failure\"}"),
            SupabaseHttpResponse(200, "\"collection-1\""),
            SupabaseHttpResponse(200, validPage())
        )
        val controller = ResellerOrderController(
            SupabaseResellerOrderRepository(gateway),
            CoroutineScope(Dispatchers.Unconfined)
        )

        controller.recordCollection("order-1", "10.00", "bKash", "TX-1", "Received")
        assertTrue(controller.state.value.error.orEmpty().isNotBlank())
        controller.recordCollection("order-1", "10.00", "bKash", "TX-1", "Received")

        val firstId = JSONObject(gateway.requests[0].body.orEmpty()).getString("p_client_request_id")
        val retryId = JSONObject(gateway.requests[1].body.orEmpty()).getString("p_client_request_id")
        assertEquals(firstId, retryId)
        assertEquals("/rest/v1/rpc/admin_record_reseller_customer_collection", gateway.requests[0].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests[2].pathAndQuery)
        assertEquals("কাস্টমার কালেকশন রেকর্ড হয়েছে।", controller.state.value.message)
    }

    @Test
    fun controllerRetainsCollectionRequestIdWhenWriteSucceedsButRefreshFails() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, "\"collection-1\""),
            SupabaseHttpResponse(500, "{\"message\":\"refresh unavailable\"}"),
            SupabaseHttpResponse(200, "\"collection-1\""),
            SupabaseHttpResponse(200, validPage())
        )
        val controller = ResellerOrderController(
            SupabaseResellerOrderRepository(gateway),
            CoroutineScope(Dispatchers.Unconfined)
        )

        controller.recordCollection("order-1", "10.00", "bKash", "TX-1", "Received")
        assertTrue(controller.state.value.message.orEmpty().contains("রেকর্ড হয়েছে"))
        assertTrue(controller.state.value.error.orEmpty().contains("রিফ্রেশ হয়নি"))
        // Equivalent numeric formatting must not rotate the idempotency key.
        controller.recordCollection("order-1", "10.0", "bKash", "TX-1", "Received")

        val firstId = JSONObject(gateway.requests[0].body.orEmpty()).getString("p_client_request_id")
        val retryId = JSONObject(gateway.requests[2].body.orEmpty()).getString("p_client_request_id")
        assertEquals(firstId, retryId)
        assertEquals("/rest/v1/rpc/admin_record_reseller_customer_collection", gateway.requests[0].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests[1].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_record_reseller_customer_collection", gateway.requests[2].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests[3].pathAndQuery)
        assertEquals("কাস্টমার কালেকশন রেকর্ড হয়েছে।", controller.state.value.message)
        assertEquals(null, controller.state.value.error)
    }

    @Test
    fun controllerUsesNewRequestIdWhenPayloadChangesAfterFailedAttempt() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(400, "{\"message\":\"invalid payload\"}"),
            SupabaseHttpResponse(200, "\"collection-2\""),
            SupabaseHttpResponse(200, validPage())
        )
        val controller = ResellerOrderController(
            SupabaseResellerOrderRepository(gateway),
            CoroutineScope(Dispatchers.Unconfined)
        )

        controller.recordCollection("order-1", "10.00", "bKash", "TX-1", "Received")
        controller.recordCollection("order-1", "11.00", "bKash", "TX-2", "Received")

        val firstId = JSONObject(gateway.requests[0].body.orEmpty()).getString("p_client_request_id")
        val changedPayloadId = JSONObject(gateway.requests[1].body.orEmpty()).getString("p_client_request_id")
        assertNotEquals(firstId, changedPayloadId)
        assertEquals("11", JSONObject(gateway.requests[1].body.orEmpty()).getString("p_amount"))
        assertEquals("TX-2", JSONObject(gateway.requests[1].body.orEmpty()).getString("p_reference"))
        assertEquals("কাস্টমার কালেকশন রেকর্ড হয়েছে।", controller.state.value.message)
    }

    @Test
    fun controllerLocksCollectionPayloadAfterAmbiguousServerFailure() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(500, "{\"message\":\"temporary failure\"}"),
            SupabaseHttpResponse(400, "{\"message\":\"retry rejected\"}"),
            SupabaseHttpResponse(200, "\"collection-1\""),
            SupabaseHttpResponse(200, validPage())
        )
        val controller = ResellerOrderController(
            SupabaseResellerOrderRepository(gateway),
            CoroutineScope(Dispatchers.Unconfined)
        )

        controller.recordCollection("order-1", "10.00", "bKash", "TX-1", "Received")
        assertTrue(controller.state.value.error.orEmpty().contains("সংরক্ষিত হয়ে থাকতে পারে"))
        controller.recordCollection("order-1", "10.00", "bKash", "TX-1", "Received")
        assertTrue(controller.state.value.error.orEmpty().contains("সংরক্ষিত হয়ে থাকতে পারে"))
        controller.recordCollection("order-1", "11.00", "bKash", "TX-2", "Received")
        assertEquals(2, gateway.requests.size)
        assertTrue(controller.state.value.error.orEmpty().contains("একই তথ্য"))
        controller.recordCollection("order-1", "10.0", "bKash", "TX-1", "Received")

        val firstId = JSONObject(gateway.requests[0].body.orEmpty()).getString("p_client_request_id")
        val retryId = JSONObject(gateway.requests[2].body.orEmpty()).getString("p_client_request_id")
        assertEquals(firstId, retryId)
        assertEquals("10", JSONObject(gateway.requests[2].body.orEmpty()).getString("p_amount"))
        assertEquals(4, gateway.requests.size)
    }

    @Test
    fun controllerLocksReviewPayloadAfterAmbiguousServerFailure() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(500, "{\"message\":\"temporary failure\"}"),
            SupabaseHttpResponse(400, "{\"message\":\"retry rejected\"}"),
            SupabaseHttpResponse(200, "\"review-1\""),
            SupabaseHttpResponse(200, validPage())
        )
        val controller = ResellerOrderController(
            SupabaseResellerOrderRepository(gateway),
            CoroutineScope(Dispatchers.Unconfined)
        )

        controller.reviewCollection("collection-1", "reconciled", "Bank statement matched")
        assertTrue(controller.state.value.error.orEmpty().contains("সংরক্ষিত হয়ে থাকতে পারে"))
        controller.reviewCollection("collection-1", "reconciled", "Bank statement matched")
        assertTrue(controller.state.value.error.orEmpty().contains("সংরক্ষিত হয়ে থাকতে পারে"))
        controller.reviewCollection("collection-1", "rejected", "Evidence says not received")
        assertEquals(2, gateway.requests.size)
        assertTrue(controller.state.value.error.orEmpty().contains("একই সিদ্ধান্ত"))
        controller.reviewCollection("collection-1", "reconciled", "Bank statement matched")

        val firstId = JSONObject(gateway.requests[0].body.orEmpty()).getString("p_client_request_id")
        val retryId = JSONObject(gateway.requests[2].body.orEmpty()).getString("p_client_request_id")
        assertEquals(firstId, retryId)
        assertEquals("reconciled", JSONObject(gateway.requests[2].body.orEmpty()).getString("p_decision"))
        assertEquals(4, gateway.requests.size)
    }
    @Test
    fun controllerReusesReviewRequestIdAfterAmbiguousFailure() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(500, "{\"message\":\"temporary failure\"}"),
            SupabaseHttpResponse(200, "\"review-1\""),
            SupabaseHttpResponse(200, validPage())
        )
        val controller = ResellerOrderController(
            SupabaseResellerOrderRepository(gateway),
            CoroutineScope(Dispatchers.Unconfined)
        )

        controller.reviewCollection("collection-1", "reconciled", "Bank statement matched")
        assertTrue(controller.state.value.error.orEmpty().isNotBlank())
        controller.reviewCollection("collection-1", "reconciled", "Bank statement matched")

        val firstId = JSONObject(gateway.requests[0].body.orEmpty()).getString("p_client_request_id")
        val retryId = JSONObject(gateway.requests[1].body.orEmpty()).getString("p_client_request_id")
        assertEquals(firstId, retryId)
        assertEquals("/rest/v1/rpc/admin_review_reseller_customer_collection", gateway.requests[0].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests[2].pathAndQuery)
        assertEquals("কালেকশন Reconciled হিসেবে সংরক্ষিত হয়েছে।", controller.state.value.message)
    }

    @Test
    fun controllerRetainsReviewRequestIdWhenDecisionSucceedsButRefreshFails() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, "\"review-1\""),
            SupabaseHttpResponse(500, "{\"message\":\"refresh unavailable\"}"),
            SupabaseHttpResponse(200, "\"review-1\""),
            SupabaseHttpResponse(200, validPage())
        )
        val controller = ResellerOrderController(
            SupabaseResellerOrderRepository(gateway),
            CoroutineScope(Dispatchers.Unconfined)
        )

        controller.reviewCollection("collection-1", "reconciled", "Bank statement matched")
        assertTrue(controller.state.value.message.orEmpty().contains("Reconciled"))
        assertTrue(controller.state.value.error.orEmpty().contains("রিফ্রেশ হয়নি"))
        controller.reviewCollection("collection-1", "reconciled", "Bank statement matched")

        val firstId = JSONObject(gateway.requests[0].body.orEmpty()).getString("p_client_request_id")
        val retryId = JSONObject(gateway.requests[2].body.orEmpty()).getString("p_client_request_id")
        assertEquals(firstId, retryId)
        assertEquals("/rest/v1/rpc/admin_review_reseller_customer_collection", gateway.requests[0].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests[1].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_review_reseller_customer_collection", gateway.requests[2].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests[3].pathAndQuery)
        assertEquals("কালেকশন Reconciled হিসেবে সংরক্ষিত হয়েছে।", controller.state.value.message)
        assertEquals(null, controller.state.value.error)
    }

    @Test
    fun collectionWriteMapsAuthorizationFailureWithoutRetryingAsSuccess() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(403, "{\"message\":\"forbidden\"}"))
        val repository = SupabaseResellerOrderRepository(gateway)

        val failure = assertThrows(SupabaseHttpException::class.java) {
            runBlocking {
                repository.recordCollection(
                    "order-1", BigDecimal("10.00"), "cash", "", "", "request-1"
                )
            }
        }

        assertEquals(403, failure.statusCode)
        assertEquals(1, gateway.requests.size)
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
            "customer_reconciled_total": 0.00,
            "collections": [{
              "id": "col-1",
              "amount": 25.00,
              "payment_method": "bKash",
              "reference": "tx-1",
              "note": "",
              "received_at": "2026-12-30T08:10:00Z",
              "verification_status": "pending_verification",
              "reviewed_at": "",
              "reviewed_by": "",
              "verification_note": ""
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

    @Test
    fun controllerBlocksChangedCollectionPayloadAfterWriteSucceededButRefreshFailed() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, "\"collection-1\""),
            SupabaseHttpResponse(500, """{"message":"refresh unavailable"}""")
        )
        val controller = ResellerOrderController(
            SupabaseResellerOrderRepository(gateway),
            CoroutineScope(Dispatchers.Unconfined)
        )

        controller.recordCollection("order-1", "10.00", "bKash", "TX-1", "Received")
        assertTrue(controller.state.value.error.orEmpty().contains("রিফ্রেশ হয়নি"))
        controller.recordCollection("order-1", "11.00", "bKash", "TX-2", "Changed details")

        assertEquals(2, gateway.requests.size)
        assertEquals("/rest/v1/rpc/admin_record_reseller_customer_collection", gateway.requests[0].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests[1].pathAndQuery)
        assertTrue(controller.state.value.error.orEmpty().contains("একই তথ্য"))
    }

    @Test
    fun controllerBlocksChangedReviewPayloadAfterWriteSucceededButRefreshFailed() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, "\"review-1\""),
            SupabaseHttpResponse(500, """{"message":"refresh unavailable"}""")
        )
        val controller = ResellerOrderController(
            SupabaseResellerOrderRepository(gateway),
            CoroutineScope(Dispatchers.Unconfined)
        )

        controller.reviewCollection("collection-1", "reconciled", "Bank statement matched")
        assertTrue(controller.state.value.error.orEmpty().contains("রিফ্রেশ হয়নি"))
        controller.reviewCollection("collection-1", "rejected", "Changed evidence")

        assertEquals(2, gateway.requests.size)
        assertEquals("/rest/v1/rpc/admin_review_reseller_customer_collection", gateway.requests[0].pathAndQuery)
        assertEquals("/rest/v1/rpc/admin_get_reseller_orders", gateway.requests[1].pathAndQuery)
        assertTrue(controller.state.value.error.orEmpty().contains("একই সিদ্ধান্ত"))
    }
}
