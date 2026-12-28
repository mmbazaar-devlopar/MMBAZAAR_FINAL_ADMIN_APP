package com.mmbazaar.admin.feature.ownbusiness.products.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPolicy
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import org.json.JSONArray
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Canonical Own catalogue adapter. Reads/writes only own_products; RLS enforces
 * can_manage_products() and the shared Auth gateway owns session tokens/refresh.
 */
class SupabaseOwnProductRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnProductRepository {

    override suspend fun fetchProducts(): List<OwnProduct> {
        val result = mutableListOf<OwnProduct>()
        var offset = 0
        while (true) {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "GET",
                    pathAndQuery = "$COLLECTION_PATH?select=$PRODUCT_COLUMNS&order=created_at.desc",
                    headers = mapOf(
                        "Range-Unit" to "items",
                        "Range" to "$offset-${offset + PAGE_SIZE - 1}"
                    )
                )
            )
            requireSuccess(response.statusCode)
            val page = JSONArray(response.body)
            for (index in 0 until page.length()) {
                result += OwnProductJsonMapper.toDomain(page.getJSONObject(index))
            }
            if (page.length() < PAGE_SIZE) break
            offset += PAGE_SIZE
        }
        return result
    }

    override suspend fun fetchCategories(): List<OwnProductCategory> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = "$CATEGORY_PATH?select=id,name,parent_id&is_active=eq.true&order=sort_order.asc"
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList(rows.length()) {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                val id = row.optString("id").trim()
                val name = row.optString("name").trim()
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    add(
                        OwnProductCategory(
                            id = id,
                            name = name,
                            parentId = if (row.isNull("parent_id")) null
                                else row.optString("parent_id").trim().takeIf(String::isNotEmpty)
                        )
                    )
                }
            }
        }
    }

    override suspend fun saveProduct(product: OwnProduct): OwnProduct {
        val normalized = OwnProductPolicy.normalize(product)
        val creating = normalized.id.isBlank()
        val path = if (creating) {
            "$COLLECTION_PATH?select=$PRODUCT_COLUMNS"
        } else {
            "$COLLECTION_PATH?id=eq.${encode(normalized.id)}&select=$PRODUCT_COLUMNS"
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = if (creating) "POST" else "PATCH",
                pathAndQuery = path,
                body = OwnProductJsonMapper.toPayload(normalized, creating).toString(),
                headers = mapOf("Prefer" to "return=representation")
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        check(rows.length() == 1) {
            if (creating) "Supabase did not return the created product"
            else "Product was not found or the current role cannot update it"
        }
        return OwnProductJsonMapper.toDomain(rows.getJSONObject(0))
    }

    override suspend fun setActive(productId: String, isActive: Boolean): OwnProduct {
        require(productId.isNotBlank()) { "Product id is required" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "PATCH",
                pathAndQuery = "$COLLECTION_PATH?id=eq.${encode(productId)}&select=$PRODUCT_COLUMNS",
                body = org.json.JSONObject().put("is_active", isActive).toString(),
                headers = mapOf("Prefer" to "return=representation")
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        check(rows.length() == 1) {
            "Product was not found or the current role cannot update it"
        }
        return OwnProductJsonMapper.toDomain(rows.getJSONObject(0))
    }

    private fun requireSuccess(statusCode: Int) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode)
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private companion object {
        const val COLLECTION_PATH = "/rest/v1/own_products"
        const val PRODUCT_COLUMNS =
            "id,title,price,old_price,brand,description,category_id,image_url,is_active"
        const val PAGE_SIZE = 500
    }
}
