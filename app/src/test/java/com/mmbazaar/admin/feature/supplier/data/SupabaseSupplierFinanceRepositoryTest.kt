package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import com.mmbazaar.admin.feature.supplier.domain.SupplierDraft
import com.mmbazaar.admin.feature.supplier.domain.SupplierFinanceCandidate
import com.mmbazaar.admin.feature.supplier.domain.SupplierProfile
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class SupabaseSupplierFinanceRepositoryTest {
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
            error("Profile writes are not part of the finance test.")
    }

    @Test
    fun snapshotKeepsConfirmedProfitCashReceivableAndDeliveryExpenseSeparate() = runBlocking {
        val earnings = JSONArray()
            .put(earning("profit-1", "supplier-a", "order-1", 0, "10.00", true))
            .put(earning("profit-unconfirmed", "supplier-a", "order-old", 0, "5.00", false))
        val remittances = JSONArray().put(
            JSONObject()
                .put("id", "remittance-1")
                .put("supplier_id", "supplier-a")
                .put("amount", "7.00")
                .put("method", "bkash")
                .put("transaction_ref", "TX-1")
                .put("note", "Partial payment")
                .put("received_at", "2026-12-30T10:00:00Z")
        )
        val allocations = JSONArray().put(
            JSONObject()
                .put("id", "allocation-1")
                .put("remittance_id", "remittance-1")
                .put("earned_profit_id", "profit-1")
                .put("amount", "4.00")
                .put("allocated_at", "2026-12-30T10:05:00Z")
        )
        val expenses = JSONArray().put(
            JSONObject()
                .put("id", "expense-1")
                .put("supplier_id", "supplier-a")
                .put("order_id", "order-1")
                .put("amount", "3.00")
                .put("payment_method", "cash")
                .put("transaction_ref", "DEL-1")
                .put("note", "Delivery expense")
                .put("paid_at", "2026-12-30T10:10:00Z")
        )
        val orders = JSONArray()
            .put(order("order-1", "delivered", "2026-12-29T10:00:00Z", JSONArray()
                .put(orderItem("supplier-a", "Already confirmed"))
                .put(orderItem("supplier-a", "New delivered item"))))
            .put(order("order-2", "completed", "2026-12-30T10:00:00Z", JSONArray()
                .put(orderItem("supplier-a", "Completed item"))
                .put(orderItem("supplier-b", "Unconfigured supplier item"))
                .put(JSONObject().put("qty", 1).put("title", "Missing supplier snapshot"))))
            .put(order("order-3", "pending", "2026-12-30T11:00:00Z", JSONArray()
                .put(orderItem("supplier-a", "Not delivered"))))
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, earnings.toString()),
            SupabaseHttpResponse(200, remittances.toString()),
            SupabaseHttpResponse(200, allocations.toString()),
            SupabaseHttpResponse(200, expenses.toString()),
            SupabaseHttpResponse(200, orders.toString())
        )
        val suppliers = FakeSupplierRepository(
            listOf(profile("supplier-a", "Configured Supplier", "configured"), profile("supplier-b", "Pending Supplier", "unconfigured"))
        )

        val snapshot = SupabaseSupplierFinanceRepository(gateway, suppliers).fetchSnapshot()

        assertEquals(2, snapshot.earnedProfits.size)
        assertEquals(1, snapshot.remittances.size)
        assertEquals(1, snapshot.allocations.size)
        assertEquals(1, snapshot.deliveryExpenses.size)
        assertEquals(setOf("order-1:1", "order-2:0"), snapshot.candidates.map { "${it.orderId}:${it.itemIndex}" }.toSet())
        assertEquals(BigDecimal("10.00"), snapshot.confirmedEarnedProfit)
        assertEquals(BigDecimal("7.00"), snapshot.cashReceived)
        assertEquals(BigDecimal("6.00"), snapshot.outstandingReceivable)
        assertEquals(BigDecimal("3.00"), snapshot.unallocatedRemittance)
        assertEquals(BigDecimal("3.00"), snapshot.deliveryExpenseTotal)
        assertEquals("Configured Supplier", snapshot.candidates.first { it.supplierId == "supplier-a" }.supplierName)
        assertTrue(gateway.requests.take(4).all { it.method == "GET" })
        assertTrue(gateway.requests.last().pathAndQuery == "/rest/v1/rpc/admin_get_orders?select=*")
        assertFalse(snapshot.earnedProfits.any { it.id == "remittance-1" })
    }

    @Test
    fun financeMutationsUseOnlyGuardedRpcContractsAndPreserveExplicitAgreementInput() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(204, ""),
            SupabaseHttpResponse(204, ""),
            SupabaseHttpResponse(204, "")
        )
        val repository = SupabaseSupplierFinanceRepository(gateway, FakeSupplierRepository(emptyList()))
        val candidate = SupplierFinanceCandidate(
            supplierId = "supplier-a",
            supplierName = "Supplier",
            orderId = "order-1",
            itemIndex = 2,
            productTitle = "Product",
            quantity = 2,
            orderCreatedAt = "2026-12-30T10:00:00Z",
            itemSnapshotJson = """{"supplierId":"supplier-a","qty":2}"""
        )

        repository.confirmEarnedProfit(candidate, " Signed agreement ", BigDecimal("5.00"), BigDecimal("12.00"))
        repository.recordRemittance("supplier-a", BigDecimal("7.00"), "bkash", " TX-1 ", " received ")
        repository.allocateRemittance("remittance-1", "profit-1", BigDecimal("4.00"))

        assertEquals(
            listOf(
                "/rest/v1/rpc/admin_confirm_supplier_earned_profit",
                "/rest/v1/rpc/admin_record_supplier_remittance",
                "/rest/v1/rpc/admin_allocate_supplier_remittance"
            ),
            gateway.requests.map { it.pathAndQuery }
        )
        val confirmation = JSONObject(gateway.requests[0].body)
        assertEquals("supplier-a", confirmation.getString("p_supplier_id"))
        assertEquals("Signed agreement", confirmation.getString("p_commission_basis"))
        assertEquals("5.00", confirmation.getString("p_commission_rate"))
        assertEquals("12.00", confirmation.getString("p_commission_amount"))
        assertEquals(2, confirmation.getInt("p_order_item_index"))
        assertEquals("TX-1", JSONObject(gateway.requests[1].body).getString("p_transaction_ref"))
        assertEquals("received", JSONObject(gateway.requests[1].body).getString("p_note"))
        assertEquals("4.00", JSONObject(gateway.requests[2].body).getString("p_amount"))
    }

    @Test
    fun financeMutationsRejectUnapprovedInputsBeforeNetworkRequest() {
        val gateway = FakeGateway(SupabaseHttpResponse(204, ""))
        val repository = SupabaseSupplierFinanceRepository(gateway, FakeSupplierRepository(emptyList()))
        val candidate = SupplierFinanceCandidate(
            "supplier-a", "Supplier", "order-1", 0, "Product", 1,
            "2026-12-30T10:00:00Z", """{"supplierId":"supplier-a"}"""
        )

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.confirmEarnedProfit(candidate, " ", null, BigDecimal("1.00")) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.confirmEarnedProfit(candidate, "Agreement", null, BigDecimal.ZERO) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.confirmEarnedProfit(candidate, "Agreement", BigDecimal("-1"), BigDecimal("1")) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.recordRemittance("supplier-a", BigDecimal("1"), "card", "", "") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.allocateRemittance("remittance-1", "profit-1", BigDecimal.ZERO) }
        }
        assertTrue(gateway.requests.isEmpty())
    }

    @Test
    fun financePermissionFailureIsNotSwallowed() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(403, """{"message":"denied"}"""))
        val repository = SupabaseSupplierFinanceRepository(gateway, FakeSupplierRepository(emptyList()))

        val failure = assertThrows(SupabaseHttpException::class.java) {
            runBlocking { repository.fetchSnapshot() }
        }

        assertEquals(403, failure.statusCode)
        assertEquals(1, gateway.requests.size)
    }

    private fun earning(
        id: String,
        supplierId: String,
        orderId: String,
        itemIndex: Int,
        amount: String,
        confirmed: Boolean
    ) = JSONObject()
        .put("id", id)
        .put("supplier_id", supplierId)
        .put("order_id", orderId)
        .put("order_item_index", itemIndex)
        .put("commission_basis", "Signed agreement")
        .put("commission_rate", JSONObject.NULL)
        .put("commission_amount", amount)
        .put("due_confirmed", confirmed)
        .put("due_confirmed_at", "")
        .put("created_at", "2026-12-30T09:00:00Z")

    private fun order(
        id: String,
        status: String,
        createdAt: String,
        items: JSONArray
    ) = JSONObject()
        .put("id", id)
        .put("status", status)
        .put("created_at", createdAt)
        .put("items", items)

    private fun orderItem(
        supplierId: String,
        title: String
    ) = JSONObject()
        .put("supplierId", supplierId)
        .put("qty", 1)
        .put("title", title)

    private fun profile(
        id: String,
        name: String,
        businessRulesStatus: String
    ) = SupplierProfile(
        id = id,
        name = name,
        phone = "",
        whatsapp = "",
        address = "",
        apiEndpoint = "",
        integrationKey = "manual",
        businessRulesStatus = businessRulesStatus,
        pricingMode = "manual",
        profitPercent = 0.0,
        deliveryCostMode = "unconfigured",
        settlementMode = "unconfigured",
        automationEnabled = false
    )
}
