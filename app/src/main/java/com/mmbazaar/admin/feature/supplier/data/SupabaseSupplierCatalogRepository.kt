package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogProduct
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/** Supplier catalogue adapter backed by authenticated, guarded Admin RPCs. */
class SupabaseSupplierCatalogRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) {
    suspend fun fetchProducts(): List<SupplierCatalogProduct> {
        val all = mutableListOf<SupplierCatalogProduct>()
        var offset = 0
        while (true) {
            val page = fetchProductsPage(offset, PAGE_SIZE)
            all += page
            if (page.size < PAGE_SIZE) break
            offset += page.size
        }
        return all
    }

    /** Bounded supplier catalogue page for the mobile workspace. */
    suspend fun fetchProductsPage(offset: Int, limit: Int = PAGE_SIZE): List<SupplierCatalogProduct> {
        require(offset >= 0) { "Catalogue page offset cannot be negative." }
        require(limit in 1..100) { "Catalogue page size must be between 1 and 100." }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_supplier_products",
                body = JSONObject().put("p_offset", offset).put("p_limit", limit).toString(),
                headers = mapOf("Content-Type" to "application/json")
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "সাপ্লায়ার পণ্যের তালিকা লোড করা যায়নি (HTTP ${response.statusCode})")
        }
        val rows = JSONArray(response.body)
        return buildList(rows.length()) {
            for (index in 0 until rows.length()) add(rows.getJSONObject(index).toDomain())
        }
    }

    suspend fun setProductActive(productId: String, active: Boolean) {
        require(productId.isNotBlank()) { "Supplier product ID is required." }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_set_supplier_product_active",
                body = JSONObject()
                    .put("p_product_id", productId)
                    .put("p_is_active", active)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "সাপ্লায়ার পণ্যের catalogue status সংরক্ষণ করা যায়নি (HTTP ${response.statusCode})")
        }
    }

    suspend fun updateDeliveryCharge(productId: String, amount: BigDecimal) {
        require(productId.isNotBlank()) { "Supplier product ID is required." }
        require(amount >= BigDecimal.ZERO && amount.scale() <= 2) {
            "Delivery charge must be non-negative with at most two decimal places."
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_set_supplier_product_delivery_charge",
                body = JSONObject()
                    .put("p_product_id", productId)
                    .put("p_delivery_charge", amount.toPlainString())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "সাপ্লায়ার পণ্যের delivery charge সংরক্ষণ করা যায়নি (HTTP ${response.statusCode})")
        }
    }

    suspend fun configureResellhat(apiKey: String): String = invokeResellhat(
        JSONObject().put("action", "configure").put("api_key", apiKey.trim()).toString()
    )

    suspend fun syncResellhat(): String = invokeResellhat(JSONObject().put("action", "sync").toString())

    private suspend fun invokeResellhat(body: String): String {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/functions/v1/resellhat-sync",
                body = body,
                headers = mapOf("Content-Type" to "application/json")
            )
        )
        if (response.statusCode !in 200..299) {
            val message = runCatching { JSONObject(response.body).optString("error") }.getOrNull()
            throw SupabaseHttpException(
                response.statusCode,
                message?.takeIf(String::isNotBlank) ?: "ResellHat API operation failed (HTTP ${response.statusCode})"
            )
        }
        val json = JSONObject(response.body)
        return json.optString("message").ifBlank { "ResellHat অপারেশন সম্পন্ন হয়েছে" }
    }

    private fun JSONObject.toDomain() = SupplierCatalogProduct(
        id = optString("id"),
        supplierId = optString("supplier_id"),
        supplierProductId = optString("supplier_product_id"),
        title = optString("title"),
        brand = optString("brand"),
        category = optString("supplier_category_raw"),
        purchasePrice = optDouble("purchase_price", 0.0),
        sellingPrice = optDouble("price", 0.0),
        deliveryCharge = optDouble("supplier_delivery_charge", 0.0),
        stock = optInt("stock", 0).coerceAtLeast(0),
        imageUrl = optString("image_url"),
        active = optBoolean("is_active", false),
        sizes = stringArray(optJSONArray("sizes")),
        colors = stringArray(optJSONArray("colors"))
    )

    private fun stringArray(array: JSONArray?): List<String> =
        if (array == null) emptyList() else buildList {
            for (i in 0 until array.length()) array.optString(i).takeIf(String::isNotBlank)?.let(::add)
        }
    private companion object {
        const val PAGE_SIZE = 50
    }

}
