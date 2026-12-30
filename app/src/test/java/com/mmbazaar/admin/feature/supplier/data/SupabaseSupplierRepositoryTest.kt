package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import com.mmbazaar.admin.feature.supplier.domain.SupplierDraft
import com.mmbazaar.admin.feature.supplier.domain.SupplierProfilePolicy
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseSupplierRepositoryTest {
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

    @Test
    fun fetchSuppliersUsesAuthenticatedSortedProjectionAndMapsRows() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, """[{"id":"sup-1","name":"Alpha","phone":"01700000000","whatsapp":"01800000000","address":"Dhaka","api_endpoint":"","integration_key":"manual","business_rules_status":"unconfigured","pricing_mode":"manual","profit_percent":0,"delivery_cost_mode":"unconfigured","settlement_mode":"unconfigured","automation_enabled":false}]""")
        )

        val suppliers = SupabaseSupplierRepository(gateway).fetchSuppliers()

        assertEquals("sup-1", suppliers.single().id)
        assertEquals("Alpha", suppliers.single().name)
        assertFalse(suppliers.single().automationEnabled)
        assertEquals("GET", gateway.requests.single().method)
        assertEquals(
            "/rest/v1/suppliers?select=id,name,phone,whatsapp,address,api_endpoint,integration_key,business_rules_status,pricing_mode,profit_percent,delivery_cost_mode,settlement_mode,automation_enabled&order=name.asc",
            gateway.requests.single().pathAndQuery
        )
        assertTrue(gateway.requests.single().body.isNullOrEmpty())
    }

    @Test
    fun createSupplierSendsNormalizedProfileAndOnlyConfiguredMarkup() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(201, profileRow("sup-new", "North Supply", 12.5, "purchase_plus_percentage"))
        )
        val draft = SupplierDraft(
            name = "  North Supply  ",
            phone = " 01700000000 ",
            apiEndpoint = "https://supplier.example/api",
            profitPercent = "12.5000"
        )

        val saved = SupabaseSupplierRepository(gateway).saveSupplier(draft)
        val request = gateway.requests.single()
        val body = JSONObject(request.body)

        assertEquals("sup-new", saved.id)
        assertEquals("North Supply", body.getString("name"))
        assertEquals("01700000000", body.getString("phone"))
        assertEquals(12.5, body.getDouble("profit_percent"), 0.0001)
        assertEquals("purchase_plus_percentage", body.getString("pricing_mode"))
        assertEquals("POST", request.method)
        assertEquals(
            "/rest/v1/suppliers?select=id,name,phone,whatsapp,address,api_endpoint,integration_key,business_rules_status,pricing_mode,profit_percent,delivery_cost_mode,settlement_mode,automation_enabled",
            request.pathAndQuery
        )
        assertEquals("return=representation", request.headers["Prefer"])
    }

    @Test
    fun updateSupplierUsesEncodedIdAndDoesNotInventPricingModeWhenMarkupBlank() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, profileRow("id/with space", "Updated", 0.0, "manual"))
        )

        SupabaseSupplierRepository(gateway).saveSupplier(
            SupplierDraft(id = "id/with space", name = "Updated", profitPercent = "")
        )

        val request = gateway.requests.single()
        val body = JSONObject(request.body)
        assertEquals("PATCH", request.method)
        assertTrue(request.pathAndQuery.startsWith("/rest/v1/suppliers?id=eq.id%2Fwith+space&select="))
        assertFalse(body.has("profit_percent"))
        assertFalse(body.has("pricing_mode"))
        assertEquals("return=representation", request.headers["Prefer"])
    }

    @Test
    fun emptySaveRepresentationFailsInsteadOfPretendingSuccess() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(200, "[]"))

        val failure = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                SupabaseSupplierRepository(gateway).saveSupplier(SupplierDraft(name = "Supplier"))
            }
        }
        assertTrue(failure.message.orEmpty().contains("সংরক্ষিত হয়নি"))
    }

    @Test
    fun forbiddenResponseRemainsExplicitPermissionFailure() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(403, """{"message":"denied"}"""))

        val failure = assertThrows(SupabaseHttpException::class.java) {
            runBlocking { SupabaseSupplierRepository(gateway).fetchSuppliers() }
        }
        assertEquals(403, failure.statusCode)
        assertTrue(failure.message.orEmpty().contains("অনুমতি নেই"))
    }

    @Test
    fun supplierProfilePolicyRejectsUnsafeEndpointAndUnsupportedIntegration() {
        assertThrows(IllegalArgumentException::class.java) {
            SupplierProfilePolicy.normalize(SupplierDraft(name = "Supplier", apiEndpoint = "http://supplier.example"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SupplierProfilePolicy.normalize(SupplierDraft(name = "Supplier", apiEndpoint = "https://user:pass@supplier.example"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SupplierProfilePolicy.normalize(SupplierDraft(name = "Supplier", apiEndpoint = "https://supplier.example?token=secret"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SupplierProfilePolicy.normalize(SupplierDraft(name = "Supplier", integrationKey = "unknown"))
        }
    }

    @Test
    fun supplierProfilePolicyNormalizesMarkupAndRejectsOutOfRangeOrExcessPrecision() {
        val normalized = SupplierProfilePolicy.normalize(
            SupplierDraft(name = "  Supplier  ", profitPercent = "0012.5000")
        )
        assertEquals("Supplier", normalized.name)
        assertEquals("12.5", normalized.profitPercent)

        assertThrows(IllegalArgumentException::class.java) {
            SupplierProfilePolicy.normalize(SupplierDraft(name = "Supplier", profitPercent = "-0.01"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SupplierProfilePolicy.normalize(SupplierDraft(name = "Supplier", profitPercent = "10000"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SupplierProfilePolicy.normalize(SupplierDraft(name = "Supplier", profitPercent = "1.00001"))
        }
    }

    private fun profileRow(
        id: String,
        name: String,
        profitPercent: Double,
        pricingMode: String
    ): String = JSONArray().put(
        JSONObject()
            .put("id", id)
            .put("name", name)
            .put("phone", "")
            .put("whatsapp", "")
            .put("address", "")
            .put("api_endpoint", "")
            .put("integration_key", "manual")
            .put("business_rules_status", "unconfigured")
            .put("pricing_mode", pricingMode)
            .put("profit_percent", profitPercent)
            .put("delivery_cost_mode", "unconfigured")
            .put("settlement_mode", "unconfigured")
            .put("automation_enabled", false)
    ).toString()
}
