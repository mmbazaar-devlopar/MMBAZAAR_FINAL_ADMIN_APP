package com.mmbazaar.admin.feature.ownbusiness.orders.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderItem
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStatusEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSummary
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/**
 * Read-only adapter for the Own-only product-attributed order projection.
 * The backend excludes mixed, malformed and unclassified baskets. No order writes are exposed.
 */
class SupabaseOwnOrderRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnOrderRepository {

    override suspend fun fetchOrders(): List<OwnOrder> {
        val orders = mutableListOf<OwnOrder>()
        val seenOrderIds = mutableSetOf<String>()
        var offset = 0
        while (true) {
            val page = fetchOrdersPage(offset, PAGE_SIZE)
            for (order in page) {
                require(seenOrderIds.add(order.id)) {
                    "Order response contains a duplicate order ID across pages."
                }
            }
            orders += page
            if (page.size < PAGE_SIZE) break
            offset += page.size
        }
        return orders
    }

    override suspend fun fetchOrdersPage(offset: Int, limit: Int): List<OwnOrder> {
        require(offset >= 0) { "Order page offset cannot be negative." }
        require(limit in 1..PAGE_SIZE) { "Order page size must be between 1 and $PAGE_SIZE." }

        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = ORDERS_RPC,
                headers = mapOf(
                    "Range-Unit" to "items",
                    "Range" to "$offset-${offset + limit - 1}"
                )
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode)
        }

        val rows = JSONArray(response.body)
        val orders = ArrayList<OwnOrder>(rows.length())
        val seenOrderIds = mutableSetOf<String>()
        for (index in 0 until rows.length()) {
            val row = rows.getJSONObject(index)
            val id = row.optString("id").trim()
            require(id.isNotEmpty()) { "Order response contains a row without an order ID." }
            require(seenOrderIds.add(id)) { "Order response contains a duplicate order ID." }
            orders += mapOrder(row, id)
        }
        return orders
    }

    private fun mapOrder(row: JSONObject, id: String) = OwnOrder(
        id = id,
        customerName = row.optString("customer_name").trim(),
        phone = row.optString("phone").trim(),
        address = row.optString("address").trim(),
        status = row.optString("status").trim(),
        totalAmount = decimalRequired(row, "total_amount"),
        createdAt = row.optString("created_at"),
        paymentMethod = row.optString("payment_method"),
        itemCount = itemCount(row.optJSONArray("items")),
        items = mapItems(row.optJSONArray("items")),
        statusHistory = mapStatusHistory(row.optJSONArray("status_history")),
        deliveryZone = row.optString("delivery_zone").trim(),
        courierInfo = mapCourierInfo(row.optJSONObject("courier_info")),
        refundStatus = row.optString("refund_status").trim(),
        refundReason = row.optString("refund_reason").trim()
    )

    override suspend fun fetchSummary(): OwnOrderSummary {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_summary",
                body = "{}"
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val rawTotal = payload.opt("stored_order_total")
        val total = if (rawTotal == null || rawTotal == JSONObject.NULL) BigDecimal.ZERO
            else BigDecimal(rawTotal.toString())
        return OwnOrderSummary(
            orderCount = payload.optInt("order_count", 0),
            storedOrderTotal = total
        )
    }

    private fun mapItems(items: JSONArray?): List<OwnOrderItem> {
        if (items == null) return emptyList()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val title = item.optString("title").trim()
                val quantity = item.optInt("qty", 0).coerceAtLeast(0)
                if (title.isBlank() && quantity == 0) continue
                add(
                    OwnOrderItem(
                        title = title.ifBlank { "নামহীন পণ্য" },
                        quantity = quantity,
                        selectedSize = item.optString("selectedSize").trim(),
                        selectedColor = item.optString("selectedColor").trim()
                    )
                )
            }
        }
    }

    private fun mapCourierInfo(info: JSONObject?): Map<String, String> {
        if (info == null) return emptyMap()
        val result = linkedMapOf<String, String>()
        val keys = info.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = info.opt(key)
            if (value == null || value == JSONObject.NULL) continue
            val text = if (value is JSONObject || value is JSONArray) value.toString() else value.toString().trim()
            if (text.isNotBlank()) result[key] = text
        }
        return result
    }

    private fun mapStatusHistory(history: JSONArray?): List<OwnOrderStatusEvent> {
        if (history == null) return emptyList()
        return buildList {
            for (index in 0 until history.length()) {
                val event = history.optJSONObject(index) ?: continue
                val status = event.optString("status").trim()
                if (status.isBlank()) continue
                add(OwnOrderStatusEvent(status = status, at = event.optString("at").trim()))
            }
        }
    }

    private fun itemCount(items: JSONArray?): Int {
        if (items == null) return 0
        var total = 0
        for (index in 0 until items.length()) {
            val item = items.optJSONObject(index) ?: continue
            total += item.optInt("qty", 0).coerceAtLeast(0)
        }
        return total
    }

    private fun decimalRequired(row: JSONObject, key: String): BigDecimal {
        val raw = row.opt(key)
        require(raw != null && raw != JSONObject.NULL) {
            "Order response is missing required $key."
        }
        return try {
            BigDecimal(raw.toString())
        } catch (failure: NumberFormatException) {
            throw IllegalArgumentException("Order response contains an invalid $key.", failure)
        }
    }

    private companion object {
        const val ORDERS_RPC = "/rest/v1/rpc/admin_get_own_orders?select=*"
        const val PAGE_SIZE = 500
    }
}
