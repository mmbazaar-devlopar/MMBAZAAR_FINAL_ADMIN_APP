package com.mmbazaar.admin.feature.ownbusiness.customers.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerContact
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerRepository
import org.json.JSONArray
import org.json.JSONObject

/** Own-only customer contact projection derived from all-Own order history. */
class SupabaseOwnCustomerRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnCustomerRepository {
    override suspend fun fetchCustomersPage(
        offset: Int,
        limit: Int,
        query: String
    ): List<OwnCustomerContact> {
        require(offset >= 0 && limit in 1..100) { "Invalid customer page request" }
        require(query.length <= 100) { "Customer search is too long" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_customer_contacts",
                body = JSONObject()
                    .put("p_offset", offset)
                    .put("p_limit", limit)
                    .put("p_query", query.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            val orderCountValue = row.opt("order_count") as? Number
                ?: throw IllegalStateException("Own customer order_count is missing or invalid")
            val orderCount = orderCountValue.toLong()
            require(orderCountValue.toDouble() == orderCount.toDouble() && orderCount >= 0) {
                "Own customer order_count must be a non-negative integer"
            }
            OwnCustomerContact(
                customerKey = row.getString("customer_key"),
                customerName = row.optString("customer_name").trim(),
                phone = row.optString("phone").trim(),
                address = row.optString("address").trim(),
                orderCount = orderCount,
                lastOrderAt = row.optString("last_order_at"),
                firstOrderAt = row.optString("first_order_at").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    }
}
