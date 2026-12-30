package com.mmbazaar.admin.feature.ownbusiness.products.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class OwnProductRepositoryTest {

    private class FakeImageEncoder : OwnProductImageEncoder {
        override fun encode(bytes: ByteArray): String = "encoded-jpeg-payload"
    }

    private class FakeGateway(
        private val responses: ArrayDeque<SupabaseHttpResponse>
    ) : AuthenticatedSupabaseRestGateway {
        val requests = mutableListOf<AuthenticatedSupabaseRequest>()

        override suspend fun executeAuthenticated(
            request: AuthenticatedSupabaseRequest
        ): SupabaseHttpResponse {
            requests += request
            check(responses.isNotEmpty()) { "Unexpected REST request" }
            return responses.removeFirst()
        }
    }

    @Test
    fun fetchReadsOnlyOwnCatalogueProjectionAndUsesRangePagination() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, productRows()))))
        val repository = SupabaseOwnProductRepository(gateway)

        val products = repository.fetchProducts()

        assertEquals(1, products.size)
        assertEquals("p-1", products.single().id)
        assertEquals(0, BigDecimal("125.50").compareTo(products.single().sellingPrice))
        assertEquals("POST", gateway.requests.single().method)
        assertEquals("/rest/v1/rpc/admin_get_own_products", gateway.requests.single().pathAndQuery)
        assertEquals("{}", gateway.requests.single().body)
        assertEquals("0-499", gateway.requests.single().headers["Range"])
        assertFalse(gateway.requests.single().pathAndQuery.contains("supplier_products"))
    }

    @Test
    fun fetchCategoriesReadsOnlyActivePublicCategoryProjection() = runBlocking {
        val rows = JSONArray().put(
            JSONObject().put("id", "cat-1").put("name", "Clothing").put("parent_id", JSONObject.NULL)
        ).toString()
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, rows))))
        val repository = SupabaseOwnProductRepository(gateway)

        val categories = repository.fetchCategories()

        assertEquals(1, categories.size)
        assertEquals("cat-1", categories.single().id)
        assertEquals("Clothing", categories.single().name)
        assertNull(categories.single().parentId)
        assertEquals(
            "/rest/v1/categories?select=id,name,parent_id&is_active=eq.true&order=sort_order.asc",
            gateway.requests.single().pathAndQuery
        )
    }

    @Test
    fun createSetsOwnOwnerAndZeroInitialStockWithoutWritingPurchaseCost() = runBlocking {
        val gateway = FakeGateway(
            ArrayDeque(listOf(SupabaseHttpResponse(200, productObject())))
        )
        val repository = SupabaseOwnProductRepository(gateway)

        val saved = repository.saveProduct(
            OwnProduct(title = "  New item  ", sellingPrice = BigDecimal("125.50"))
        )

        val request = gateway.requests.single()
        val body = JSONObject(request.body!!)
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_save_own_product", request.pathAndQuery)
        assertEquals("New item", body.getString("p_title"))
        assertTrue(body.isNull("p_product_id"))
        assertFalse(body.has("p_stock"))
        assertFalse(body.has("p_purchase_price"))
        assertEquals("p-1", saved.id)
    }

    @Test
    fun updateChangesOnlyCatalogueFieldsAndEncodesProductId() = runBlocking {
        val gateway = FakeGateway(
            ArrayDeque(listOf(SupabaseHttpResponse(200, productObject())))
        )
        val repository = SupabaseOwnProductRepository(gateway)

        repository.saveProduct(
            OwnProduct(
                id = "p 1",
                title = "Updated",
                sellingPrice = BigDecimal("140.00"),
                previousPrice = BigDecimal("150.00")
            )
        )

        val request = gateway.requests.single()
        val body = JSONObject(request.body!!)
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/admin_save_own_product", request.pathAndQuery)
        assertEquals("p 1", body.getString("p_product_id"))
        assertFalse(body.has("stock"))
        assertFalse(body.has("purchase_price"))
    }

    @Test
    fun activationToggleDoesNotTouchInventoryOrCost() = runBlocking {
        val gateway = FakeGateway(
            ArrayDeque(listOf(SupabaseHttpResponse(200, productObject(active = false))))
        )
        val repository = SupabaseOwnProductRepository(gateway)

        val updated = repository.setActive("p-1", false)

        val body = JSONObject(gateway.requests.single().body!!)
        assertFalse(updated.isActive)
        assertEquals("/rest/v1/rpc/admin_set_own_product_active", gateway.requests.single().pathAndQuery)
        assertEquals("p-1", body.getString("p_product_id"))
        assertEquals(setOf("p_product_id", "p_is_active"), body.keys().asSequence().toSet())
    }

    @Test
    fun uploadUsesAuthenticatedFunctionAndReturnsValidatedStorageVariants() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, imageUploadResponse()))))
        val repository = SupabaseOwnProductRepository(gateway, FakeImageEncoder())

        val result = repository.uploadProductImage(byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte(), 0x01))

        val request = gateway.requests.single()
        val body = JSONObject(request.body!!)
        assertEquals("POST", request.method)
        assertEquals("/functions/v1/admin-image-upload", request.pathAndQuery)
        assertEquals("encoded-jpeg-payload", body.getString("image_base64"))
        assertEquals("image/jpeg", body.getString("content_type"))
        assertEquals("https://project.supabase.co/storage/v1/object/public/product-images/admin/u1/id.webp", result.webpUrl)
        assertTrue(result.avifUrl.endsWith(".avif"))
        assertTrue(result.originalUrl.endsWith(".jpg"))
    }

    @Test
    fun uploadRejectsNonJpegBeforeCallingBackend() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(emptyList()))
        val repository = SupabaseOwnProductRepository(gateway, FakeImageEncoder())

        val failure = runCatching { repository.uploadProductImage(byteArrayOf(1, 2, 3)) }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        assertTrue(gateway.requests.isEmpty())
    }

    @Test
    fun uploadRejectsOversizedJpegBeforeNetworkAccess() = runBlocking {
        val gateway = FakeGateway(ArrayDeque(emptyList()))
        val repository = SupabaseOwnProductRepository(gateway, FakeImageEncoder())
        val bytes = ByteArray(5 * 1024 * 1024 + 1).apply {
            this[0] = 0xff.toByte()
            this[1] = 0xd8.toByte()
            this[2] = 0xff.toByte()
        }

        val failure = runCatching { repository.uploadProductImage(bytes) }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
        assertTrue(gateway.requests.isEmpty())
    }

    @Test
    fun uploadRejectsUnexpectedStorageHostAndBucketPath() = runBlocking {
        val invalid = JSONObject(imageUploadResponse())
            .put("public_url", "https://attacker.invalid/storage/v1/object/public/other-bucket/admin/u1/id.webp")
            .toString()
        val gateway = FakeGateway(ArrayDeque(listOf(SupabaseHttpResponse(200, invalid))))
        val repository = SupabaseOwnProductRepository(gateway, FakeImageEncoder())

        val failure = runCatching {
            repository.uploadProductImage(byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte()))
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun uploadPropagatesBackendPermissionDenial() = runBlocking {
        val gateway = FakeGateway(
            ArrayDeque(listOf(SupabaseHttpResponse(403, """{"error":"not allowed"}""")))
        )
        val repository = SupabaseOwnProductRepository(gateway, FakeImageEncoder())

        val failure = runCatching {
            repository.uploadProductImage(byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte()))
        }.exceptionOrNull()

        assertTrue(failure is SupabaseHttpException)
        assertEquals(403, (failure as SupabaseHttpException).statusCode)
    }

    @Test
    fun nullOptionalFieldsRemainNullAndNullActiveFailsClosed() {
        val row = JSONObject(productRows(active = null).removeSurrounding("[", "]"))
            .put("old_price", JSONObject.NULL)
            .put("category_id", JSONObject.NULL)
            .put("image_url", JSONObject.NULL)

        val product = OwnProductJsonMapper.toDomain(row)

        assertNull(product.previousPrice)
        assertNull(product.categoryId)
        assertNull(product.imageUrl)
        assertFalse(product.isActive)
    }

    private fun imageUploadResponse(): String = JSONObject()
        .put("public_url", "https://project.supabase.co/storage/v1/object/public/product-images/admin/u1/id.webp")
        .put("avif_url", "https://project.supabase.co/storage/v1/object/public/product-images/admin/u1/id.avif")
        .put("original_url", "https://project.supabase.co/storage/v1/object/public/product-images/admin/u1/id-original.jpg")
        .put("path", "admin/u1/id.webp")
        .put("avif_path", "admin/u1/id.avif")
        .put("original_path", "admin/u1/id-original.jpg")
        .toString()

    private fun productObject(active: Boolean? = true): String =
        productRows(active).removeSurrounding("[", "]")

    private fun productRows(active: Boolean? = true): String {
        val row = JSONObject()
            .put("id", "p-1")
            .put("title", "Test product")
            .put("price", 125.50)
            .put("old_price", 150.00)
            .put("brand", "MM")
            .put("description", "Description")
            .put("category_id", "cat-1")
            .put("image_url", "https://example.invalid/image.jpg")
        if (active == null) row.put("is_active", JSONObject.NULL)
        else row.put("is_active", active)
        return JSONArray().put(row).toString()
    }
}
