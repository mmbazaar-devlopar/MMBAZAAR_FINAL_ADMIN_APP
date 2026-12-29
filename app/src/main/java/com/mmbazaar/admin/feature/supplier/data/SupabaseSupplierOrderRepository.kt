package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderLine
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderQueueItem
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderQueuePage
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Supplier order projection plus a guarded tracking-metadata write that never changes lifecycle status or customer orders. */
class SupabaseSupplierOrderRepository(
    private val gateway: AuthenticatedSupabaseRestGateway,
    private val suppliers: SupplierRepository
) : SupplierOrderRepository {

    override suspend fun updateTrackingDetails(
        orderId: String,
        supplierId: String,
        supplierOrderId: String,
        courier: String,
        trackingId: String,
        note: String
    ) {
        require(orderId.isNotBlank() && SAFE_ORDER_ID.matches(orderId)) { "অর্ডার ID সঠিক নয়।" }
        require(supplierId.isNotBlank()) { "সাপ্লায়ার নির্বাচন করা হয়নি।" }
        require(supplierOrderId.length <= 200 && courier.length <= 100 &&
            trackingId.length <= 200 && note.length <= 2000) {
            "Tracking তথ্যের দৈর্ঘ্য সীমা অতিক্রম করেছে।"
        }
        val body = JSONObject()
            .put("p_order_id", orderId)
            .put("p_supplier_id", supplierId)
            .put("p_supplier_order_id", supplierOrderId.trim())
            .put("p_supplier_courier", courier.trim())
            .put("p_supplier_tracking_id", trackingId.trim())
            .put("p_supplier_order_note", note.trim())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_update_supplier_fulfillment_tracking",
                body = body.toString()
            )
        )
        requireSuccess(response.statusCode, "সাপ্লায়ার tracking তথ্য")
    }

    override suspend fun fetchQueue(): List<SupplierOrderQueueItem> {
        val orderRows = fetchOrders()
        val supplierRows = fetchSupplierRows()
        val fulfillmentRows = fetchFulfillments().associateBy { it.orderId to it.supplierId }
        return mapQueue(orderRows, supplierRows, fulfillmentRows)
    }

    override suspend fun fetchQueuePage(orderOffset: Int, orderLimit: Int): SupplierOrderQueuePage {
        require(orderOffset >= 0) { "Supplier order page offset cannot be negative." }
        require(orderLimit in 1..100) { "Supplier order page size must be between 1 and 100." }
        val orderRows = fetchOrdersPage(orderOffset, orderLimit)
        val supplierRows = fetchSupplierRows()
        val ids = orderRows.map { it.optString("id").trim() }.filter(String::isNotBlank).distinct()
        val fulfillmentRows = fetchFulfillmentsForOrders(ids).associateBy { it.orderId to it.supplierId }
        return SupplierOrderQueuePage(
            rows = mapQueue(orderRows, supplierRows, fulfillmentRows),
            nextOrderOffset = orderOffset + orderRows.size,
            hasMore = orderRows.size == orderLimit
        )
    }

    private suspend fun fetchSupplierRows() = try {
        suppliers.fetchSuppliers().associateBy { it.id }
    } catch (error: SupabaseHttpException) {
        if (error.statusCode == 403) emptyMap() else throw error
    }

    private fun mapQueue(
        orderRows: List<JSONObject>,
        supplierRows: Map<String, com.mmbazaar.admin.feature.supplier.domain.SupplierProfile>,
        fulfillmentRows: Map<Pair<String, String>, Fulfillment>
    ): List<SupplierOrderQueueItem> {
        val result = mutableListOf<SupplierOrderQueueItem>()
        orderRows.forEach { order ->
            val orderId = order.optString("id").trim()
            if (orderId.isEmpty()) return@forEach
            val rawItems = order.optJSONArray("items") ?: JSONArray()
            val grouped = linkedMapOf<String, MutableList<SupplierOrderLine>>()
            for (index in 0 until rawItems.length()) {
                val item = rawItems.optJSONObject(index) ?: continue
                val supplierId = item.optString("supplierId").trim()
                    .ifBlank { item.optString("supplier_id").trim() }
                if (supplierId.isBlank() || supplierId.equals("own", true)) continue
                val quantity = item.optInt("qty", 0).coerceAtLeast(0)
                if (quantity == 0) continue
                grouped.getOrPut(supplierId) { mutableListOf() } += SupplierOrderLine(
                    title = item.optString("title").trim().ifBlank { "নামহীন পণ্য" },
                    quantity = quantity,
                    size = item.optString("selectedSize").trim().ifBlank { item.optString("selected_size").trim() },
                    color = item.optString("selectedColor").trim().ifBlank { item.optString("selected_color").trim() },
                    supplierDeliveryCharge = item.optString("supplierDeliveryCharge")
                        .ifBlank { item.optString("supplier_delivery_charge") }
                        .toBigDecimalOrNull() ?: BigDecimal.ZERO
                )
            }
            grouped.forEach { (supplierId, items) ->
                val saved = fulfillmentRows[orderId to supplierId]
                result += SupplierOrderQueueItem(
                    orderId = orderId,
                    supplierId = supplierId,
                    supplierName = supplierRows[supplierId]?.name.orEmpty().ifBlank { "সাপ্লায়ার ${supplierId.take(8)}" },
                    supplierWhatsapp = supplierRows[supplierId]?.whatsapp.orEmpty(),
                    supplierOrderId = saved?.supplierOrderId.orEmpty(),
                    supplierStatus = saved?.status ?: "unrecorded",
                    courier = saved?.courier.orEmpty(),
                    trackingId = saved?.trackingId.orEmpty(),
                    note = saved?.note.orEmpty(),
                    updatedAt = saved?.updatedAt.orEmpty(),
                    customerName = order.optString("customer_name").trim(),
                    customerPhone = order.optString("phone").trim(),
                    customerAddress = order.optString("address").trim(),
                    orderStatus = order.optString("status").trim(),
                    orderCreatedAt = order.optString("created_at").trim(),
                    items = items
                )
            }
        }
        return result.sortedByDescending { it.orderCreatedAt }
    }

    private suspend fun fetchOrdersPage(offset: Int, limit: Int): List<JSONObject> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = ORDERS_RPC,
                headers = mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + limit - 1}")
            )
        )
        requireSuccess(response.statusCode, "অর্ডারের তালিকা")
        val page = JSONArray(response.body)
        val seen = mutableSetOf<String>()
        return buildList(page.length()) {
            for (index in 0 until page.length()) {
                val row = page.getJSONObject(index)
                val id = row.optString("id").trim()
                require(id.isNotEmpty() && seen.add(id)) { "অর্ডারের তালিকায় অনুপস্থিত বা পুনরাবৃত্ত ID পাওয়া গেছে।" }
                add(row)
            }
        }
    }

    private suspend fun fetchFulfillmentsForOrders(orderIds: List<String>): List<Fulfillment> {
        if (orderIds.isEmpty()) return emptyList()
        require(orderIds.all { SAFE_ORDER_ID.matches(it) }) { "অর্ডার ID-এর ফরম্যাট সমর্থিত নয়।" }
        val inFilter = "in.(" + orderIds.joinToString(",") + ")"
        val encodedFilter = URLEncoder.encode(inFilter, StandardCharsets.UTF_8.name())
        val result = mutableListOf<Fulfillment>()
        var offset = 0
        while (true) {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "GET",
                    pathAndQuery = "$FULFILLMENT_BASE&order_id=$encodedFilter",
                    headers = mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + PAGE_SIZE - 1}")
                )
            )
            requireSuccess(response.statusCode, "সাপ্লায়ার fulfillment")
            val page = JSONArray(response.body)
            for (index in 0 until page.length()) {
                val row = page.getJSONObject(index)
                result += Fulfillment(
                    orderId = row.optString("order_id").trim(),
                    supplierId = row.optString("supplier_id").trim(),
                    supplierOrderId = row.optString("supplier_order_id").trim(),
                    status = row.optString("supplier_order_status").trim().ifBlank { "not_ordered" },
                    courier = row.optString("supplier_courier").trim(),
                    trackingId = row.optString("supplier_tracking_id").trim(),
                    note = row.optString("supplier_order_note").trim(),
                    updatedAt = row.optString("updated_at").trim()
                )
            }
            if (page.length() < PAGE_SIZE) break
            offset += page.length()
        }
        return result
    }

    private suspend fun fetchOrders(): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        val seen = mutableSetOf<String>()
        var offset = 0
        while (true) {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "GET",
                    pathAndQuery = ORDERS_RPC,
                    headers = mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + PAGE_SIZE - 1}")
                )
            )
            requireSuccess(response.statusCode, "অর্ডারের তালিকা")
            val page = JSONArray(response.body)
            for (index in 0 until page.length()) {
                val row = page.getJSONObject(index)
                val id = row.optString("id").trim()
                require(id.isNotEmpty() && seen.add(id)) { "অর্ডারের তালিকায় অনুপস্থিত বা পুনরাবৃত্ত ID পাওয়া গেছে।" }
                result += row
            }
            if (page.length() < PAGE_SIZE) break
            offset += PAGE_SIZE
        }
        return result
    }

    private suspend fun fetchFulfillments(): List<Fulfillment> {
        val result = mutableListOf<Fulfillment>()
        var offset = 0
        while (true) {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "GET",
                    pathAndQuery = FULFILLMENT_PATH,
                    headers = mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + PAGE_SIZE - 1}")
                )
            )
            requireSuccess(response.statusCode, "সাপ্লায়ার fulfillment")
            val page = JSONArray(response.body)
            for (index in 0 until page.length()) {
                val row = page.getJSONObject(index)
                result += Fulfillment(
                    orderId = row.optString("order_id").trim(),
                    supplierId = row.optString("supplier_id").trim(),
                    supplierOrderId = row.optString("supplier_order_id").trim(),
                    status = row.optString("supplier_order_status").trim().ifBlank { "not_ordered" },
                    courier = row.optString("supplier_courier").trim(),
                    trackingId = row.optString("supplier_tracking_id").trim(),
                    note = row.optString("supplier_order_note").trim(),
                    updatedAt = row.optString("updated_at").trim()
                )
            }
            if (page.length() < PAGE_SIZE) break
            offset += PAGE_SIZE
        }
        return result
    }

    private fun requireSuccess(status: Int, label: String) {
        if (status !in 200..299) {
            throw SupabaseHttpException(status, "$label লোড করা যায়নি (HTTP $status)।")
        }
    }

    private data class Fulfillment(
        val orderId: String,
        val supplierId: String,
        val supplierOrderId: String,
        val status: String,
        val courier: String,
        val trackingId: String,
        val note: String,
        val updatedAt: String
    )

    private companion object {
        const val FULFILLMENT_BASE = "/rest/v1/order_supplier_fulfillment_by_supplier?select=order_id,supplier_id,supplier_order_id,supplier_order_status,supplier_courier,supplier_tracking_id,supplier_order_note,updated_at"
        val SAFE_ORDER_ID = Regex("^[A-Za-z0-9_-]{1,128}$")
        const val PAGE_SIZE = 500
        const val ORDERS_RPC = "/rest/v1/rpc/admin_get_orders?select=*&order=created_at.desc,id.desc"
        const val FULFILLMENT_PATH = "/rest/v1/order_supplier_fulfillment_by_supplier?select=order_id,supplier_id,supplier_order_id,supplier_order_status,supplier_courier,supplier_tracking_id,supplier_order_note,updated_at&order=updated_at.desc"
    }
}
