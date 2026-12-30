package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class SupabaseSupplierCatalogRepositoryTest {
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
    fun fetchProductsPageMapsSupplierOwnedFieldsAndUsesBoundedAuthenticatedRpc() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, JSONArray().put(productRow()).toString())
        )

        val products = SupabaseSupplierCatalogRepository(gateway).fetchProductsPage(offset = 50, limit = 1)

        assertEquals(1, products.size)
        val product = products.single()
        assertEquals("product-1", product.id)
        assertEquals("supplier-1", product.supplierId)
        assertEquals("external-1", product.supplierProductId)
        assertEquals("Cotton Shirt", product.title)
        assertEquals("North", product.brand)
        assertEquals("Clothing", product.category)
        assertEquals(120.0, product.purchasePrice, 0.001)
        assertEquals(150.0, product.sellingPrice, 0.001)
        assertEquals(60.0, product.deliveryCharge, 0.001)
        assertEquals(7, product.stock)
        assertEquals(listOf("S", "M"), product.sizes)
        assertEquals(listOf("Black", "Blue"), product.colors)
        assertFalse(product.active)

        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_get_supplier_products", request.pathAndQuery)
        assertEquals(50, JSONObject(request.body).getInt("p_offset"))
        assertEquals(1, JSONObject(request.body).getInt("p_limit"))
        assertEquals("application/json", request.headers["Content-Type"])
    }

    @Test
    fun fetchProductsReadsEveryPageWithoutDroppingTheLastPartialPage() = runBlocking {
        val firstPage = JSONArray()
        repeat(50) { index -> firstPage.put(productRow(id = "product-$index")) }
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, firstPage.toString()),
            SupabaseHttpResponse(200, JSONArray().put(productRow(id = "product-50")).toString())
        )

        val products = SupabaseSupplierCatalogRepository(gateway).fetchProducts()

        assertEquals(51, products.size)
        assertEquals("product-0", products.first().id)
        assertEquals("product-50", products.last().id)
        assertEquals(2, gateway.requests.size)
        assertEquals(0, JSONObject(gateway.requests[0].body).getInt("p_offset"))
        assertEquals(50, JSONObject(gateway.requests[0].body).getInt("p_limit"))
        assertEquals(50, JSONObject(gateway.requests[1].body).getInt("p_offset"))
    }

    @Test
    fun fetchProductsPageRejectsInvalidBoundsBeforeMakingNetworkRequest() {
        val gateway = FakeGateway(SupabaseHttpResponse(200, "[]"))
        val repository = SupabaseSupplierCatalogRepository(gateway)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.fetchProductsPage(offset = -1) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.fetchProductsPage(offset = 0, limit = 0) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.fetchProductsPage(offset = 0, limit = 101) }
        }
        assertTrue(gateway.requests.isEmpty())
    }

    @Test
    fun forbiddenCatalogueReadPreservesPermissionFailure() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(403, """{"message":"denied"}"""))

        val failure = assertThrows(SupabaseHttpException::class.java) {
            runBlocking { SupabaseSupplierCatalogRepository(gateway).fetchProductsPage(0, 10) }
        }

        assertEquals(403, failure.statusCode)
    }

    @Test
    fun setProductActiveCallsOnlyTheGuardedVisibilityRpc() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(204, ""))
        SupabaseSupplierCatalogRepository(gateway).setProductActive("supplier-product-1", false)

        val request = gateway.requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_set_supplier_product_active", request.pathAndQuery)
        assertEquals("supplier-product-1", JSONObject(request.body).getString("p_product_id"))
        assertFalse(JSONObject(request.body).getBoolean("p_is_active"))
    }

    @Test
    fun setProductActiveRejectsBlankIdBeforeRequest() {
        val gateway = FakeGateway(SupabaseHttpResponse(204, ""))
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { SupabaseSupplierCatalogRepository(gateway).setProductActive("  ", true) }
        }
        assertTrue(gateway.requests.isEmpty())
    }

    @Test
    fun deliveryChargeUsesGuardedRpcAndRejectsInvalidAmounts() = runBlocking {
        val gateway = FakeGateway(SupabaseHttpResponse(204, ""))
        val repository = SupabaseSupplierCatalogRepository(gateway)

        repository.updateDeliveryCharge("product-1", BigDecimal("12.50"))

        val request = gateway.requests.single()
        assertEquals("/rest/v1/rpc/admin_set_supplier_product_delivery_charge", request.pathAndQuery)
        assertEquals("product-1", JSONObject(request.body).getString("p_product_id"))
        assertEquals("12.50", JSONObject(request.body).getString("p_delivery_charge"))

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.updateDeliveryCharge("product-1", BigDecimal("-0.01")) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.updateDeliveryCharge("product-1", BigDecimal("1.001")) }
        }
        assertEquals(1, gateway.requests.size)
    }

    @Test
    fun resellhatCredentialAndSyncUseServerFunctionInsteadOfTableWrites() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(200, """{"message":"Configured"}"""),
            SupabaseHttpResponse(200, """{"message":"Synced"}""")
        )
        val repository = SupabaseSupplierCatalogRepository(gateway)

        assertEquals("Configured", repository.configureResellhat(" secret-value "))
        assertEquals("Synced", repository.syncResellhat())

        val configure = gateway.requests[0]
        assertEquals("/functions/v1/resellhat-sync", configure.pathAndQuery)
        assertEquals("configure", JSONObject(configure.body).getString("action"))
        assertEquals("secret-value", JSONObject(configure.body).getString("api_key"))
        assertEquals("POST", configure.method)
        val sync = gateway.requests[1]
        assertEquals("/functions/v1/resellhat-sync", sync.pathAndQuery)
        assertEquals("sync", JSONObject(sync.body).getString("action"))
        assertFalse(JSONObject(sync.body).has("api_key"))
    }

    @Test
    fun functionFailureDoesNotHideServerErrorMessage() = runBlocking {
        val gateway = FakeGateway(
            SupabaseHttpResponse(422, """{"error":"Supplier integration is not configured"}""")
        )

        val failure = assertThrows(SupabaseHttpException::class.java) {
            runBlocking { SupabaseSupplierCatalogRepository(gateway).syncResellhat() }
        }

        assertEquals(422, failure.statusCode)
        assertTrue(failure.message.orEmpty().contains("Supplier integration is not configured"))
    }

    private fun productRow(
        id: String = "product-1"
    ): JSONObject = JSONObject()
        .put("id", id)
        .put("supplier_id", "supplier-1")
        .put("supplier_product_id", "external-1")
        .put("title", "Cotton Shirt")
        .put("brand", "North")
        .put("supplier_category_raw", "Clothing")
        .put("purchase_price", 120)
        .put("price", 150)
        .put("supplier_delivery_charge", 60)
        .put("stock", 7)
        .put("image_url", "https://cdn.example/product.jpg")
        .put("is_active", false)
        .put("sizes", JSONArray().put("S").put("M"))
        .put("colors", JSONArray().put("Black").put("Blue"))
}
