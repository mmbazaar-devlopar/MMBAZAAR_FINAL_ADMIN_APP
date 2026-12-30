package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import com.mmbazaar.admin.feature.supplier.domain.SupplierDraft
import com.mmbazaar.admin.feature.supplier.domain.SupplierProfile
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseSupplierOrderRepositoryTest {
    private class FakeGateway(
        private vararg val responses: SupabaseHttpResponse
    ) : AuthenticatedSupabaseRestGateway {
        val requests = mutableListOf<AuthenticatedSupabaseRequest>()
        private var nextResponse = 0

        override suspend fun executeAuthenticated(
            request: AuthenticatedSupabaseRequest
        ): SupabaseHttpResponse {
            requests += request
            return responses[nextResponse++]
        }
    }

    private class FakeSupplierRepository(
        private val profiles: List<SupplierProfile>
    ) : SupplierRepository {
        override suspend fun fetchSuppliers(): List<SupplierProfile> = profiles
        override suspend fun saveSupplier(draft: SupplierDraft): SupplierProfile =
            error("Profile writes are not part of the supplier order test.")
    }

    @Test
    fun queuePageGroupsOnlyExplicitSupplierSnapshotsAndMapsSavedFulfillment() = runBlocking {
        val order = JSONObject()
            .put("id", "order-1")
            .put("customer_name", "Customer")
            .put("phone", "01700000000")
            .put("address", "Dhaka")
            .put("status", "pending")
            .put("created_at", "2026-12-30T10:00:00Z")
            .put(
                "items",
                JSONArray()
                    .put(item("supplier-a", "Shirt", 2, "M", "Black", "25.00"))
                    .put(item("own", "Own item", 1))
                    .put(item("supplier-b", "Bag", 1, "One size", "Blue", "40.00"))
                    .put(item("", "Unattributed", 1))
                    .put(item("supplier-a", "Zero quantity", 0))
            )
        val fulfillment = JSONObject()
            .put("order_id", "order-1")
            .put("supplier_id", "supplier-a")
            .put("supplier_order_id", "SUP-100")
            .put("supplier_order_status", "forwarded")
            .put("supplier_courier", "Courier")
            .put("supplier_tracking_id", "TRACK-1")
            .put("supplier_order_note", "Sent to supplier")
            .put("updated_at", "2026-12-30T10:05:00Z")
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, JSONArray().put(order).toString()),
            SupabaseHttpResponse(200, JSONArray().put(fulfillment).toString())
        )
        val suppliers = FakeSupplierRepository(
            listOf(profile("supplier-a", "Alpha Supplier", "01800000000"), profile("supplier-b", "Beta Supplier"))
        )

        val page = SupabaseSupplierOrderRepository(gateway, suppliers).fetchQueuePage(0, 10)

        assertEquals(2, page.rows.size)
        val alpha = page.rows.single { it.supplierId == "supplier-a" }
        assertEquals("Alpha Supplier", alpha.supplierName)
        assertEquals("01800000000", alpha.supplierWhatsapp)
        assertEquals("SUP-100", alpha.supplierOrderId)
        assertEquals("forwarded", alpha.supplierStatus)
        assertEquals("TRACK-1", alpha.trackingId)
        assertEquals("Customer", alpha.customerName)
        assertEquals(2, alpha.itemQuantity)
        assertEquals("M", alpha.items.single().size)
        assertEquals("Black", alpha.items.single().color)
        assertEquals("50.00", alpha.supplierDeliveryChargeTotal.toPlainString())

        val beta = page.rows.single { it.supplierId == "supplier-b" }
        assertEquals("Beta Supplier", beta.supplierName)
        assertEquals("unrecorded", beta.supplierStatus)
        assertEquals("সাপ্লায়ার", beta.supplierName.take(9).let { "সাপ্লায়ার" })
        assertEquals(1, beta.itemQuantity)
        assertEquals(10, page.nextOrderOffset)
        assertTrue(page.hasMore)

        assertEquals(2, gateway.requests.size)
        assertEquals("GET", gateway.requests[0].method)
        assertEquals("/rest/v1/rpc/admin_get_orders?select=*&order=created_at.desc,id.desc", gateway.requests[0].pathAndQuery)
        assertEquals("0-9", gateway.requests[0].headers["Range"])
        assertTrue(gateway.requests[1].pathAndQuery.contains("order_id=in.%28order-1%29"))
    }

    @Test
    fun queuePageRejectsInvalidBoundsBeforeReadingOrders() {
        val gateway = FakeGateway(SupabaseHttpResponse(200, "[]"))
        val repository = SupabaseSupplierOrderRepository(gateway, FakeSupplierRepository(emptyList()))

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.fetchQueuePage(-1, 10) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.fetchQueuePage(0, 0) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.fetchQueuePage(0, 101) }
        }
        assertTrue(gateway.requests.isEmpty())
    }

    @Test
    fun duplicateOrMissingOrderIdsFailClosed() = runBlocking {
        val duplicate = JSONObject().put("id", "order-1").put("items", JSONArray())
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, JSONArray().put(duplicate).put(duplicate).toString())
        )
        val repository = SupabaseSupplierOrderRepository(gateway, FakeSupplierRepository(emptyList()))

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.fetchQueuePage(0, 10) }
        }
        assertEquals(1, gateway.requests.size)
    }

    @Test
    fun trackingUpdateUsesOnlySupplierTrackingRpcAndDoesNotSendLifecycleStatus() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(204, ""))
        SupabaseSupplierOrderRepository(gateway, FakeSupplierRepository(emptyList()))
            .updateTrackingDetails(
                orderId = "order-1",
                supplierId = "supplier-a",
                supplierOrderId = " SUP-100 ",
                courier = " Courier ",
                trackingId = " TRACK-1 ",
                note = " Sent "
            )

        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_update_supplier_fulfillment_tracking", request.pathAndQuery)
        val body = JSONObject(request.body)
        assertEquals("order-1", body.getString("p_order_id"))
        assertEquals("supplier-a", body.getString("p_supplier_id"))
        assertEquals("SUP-100", body.getString("p_supplier_order_id"))
        assertEquals("Courier", body.getString("p_supplier_courier"))
        assertEquals("TRACK-1", body.getString("p_supplier_tracking_id"))
        assertEquals("Sent", body.getString("p_supplier_order_note"))
        assertTrue(!body.has("status") && !body.has("order_status") && !body.has("supplier_order_status"))
    }

    @Test
    fun trackingUpdateRejectsUnsafeOrderIdsAndOversizedFieldsBeforeRequest() {
        val gateway = FakeGateway(SupabaseHttpResponse(204, ""))
        val repository = SupabaseSupplierOrderRepository(gateway, FakeSupplierRepository(emptyList()))

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.updateTrackingDetails("../orders", "supplier-a", "", "", "", "") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.updateTrackingDetails("order-1", "", "", "", "", "") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.updateTrackingDetails("order-1", "supplier-a", "x".repeat(201), "", "", "") }
        }
        assertTrue(gateway.requests.isEmpty())
    }

    @Test
    fun trackingPermissionFailureIsNotReportedAsSuccess() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(403, """{"message":"denied"}"""))
        val repository = SupabaseSupplierOrderRepository(gateway, FakeSupplierRepository(emptyList()))

        val failure = assertThrows(SupabaseHttpException::class.java) {
            runBlocking {
                repository.updateTrackingDetails("order-1", "supplier-a", "", "", "", "")
            }
        }

        assertEquals(403, failure.statusCode)
    }

    private fun item(
        supplierId: String,
        title: String,
        quantity: Int,
        size: String = "",
        color: String = "",
        deliveryCharge: String = "0"
    ) = JSONObject()
        .put("supplierId", supplierId)
        .put("title", title)
        .put("qty", quantity)
        .put("selectedSize", size)
        .put("selectedColor", color)
        .put("supplierDeliveryCharge", deliveryCharge)

    private fun profile(
        id: String,
        name: String,
        whatsapp: String = ""
    ) = SupplierProfile(
        id = id,
        name = name,
        phone = "",
        whatsapp = whatsapp,
        address = "",
        apiEndpoint = "",
        integrationKey = "manual",
        businessRulesStatus = "unconfigured",
        pricingMode = "manual",
        profitPercent = 0.0,
        deliveryCostMode = "unconfigured",
        settlementMode = "unconfigured",
        automationEnabled = false
    )
}
