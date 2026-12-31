package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderLine
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderQueueItem
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderQueuePage
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierFulfillmentEvidence
import com.mmbazaar.admin.feature.supplier.domain.SupplierFulfillmentEvent
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.security.MessageDigest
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


    override suspend fun transitionFulfillmentStatus(
        orderId: String,
        supplierId: String,
        newStatus: String,
        supplierOrderId: String,
        courier: String,
        trackingId: String,
        reason: String
    ): SupplierFulfillmentEvent {
        require(SAFE_ORDER_ID.matches(orderId) && SAFE_ORDER_ID.matches(supplierId))
        require(newStatus in setOf("ordered", "processing", "shipped", "delivered", "cancelled", "returned"))
        require(supplierOrderId.length <= 200 && courier.length <= 100 && trackingId.length <= 200 && reason.length <= 2000)
        val cleanOrderId = orderId.trim()
        val cleanSupplierId = supplierId.trim()
        val cleanSupplierOrderId = supplierOrderId.trim()
        val cleanCourier = courier.trim()
        val cleanTracking = trackingId.trim()
        val cleanReason = reason.trim()
        val requestMaterial = listOf(
            cleanOrderId, cleanSupplierId, newStatus, cleanSupplierOrderId,
            cleanCourier, cleanTracking, cleanReason
        ).joinToString("|")
        val requestId = java.util.UUID.nameUUIDFromBytes(requestMaterial.toByteArray(StandardCharsets.UTF_8)).toString()
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_supplier_fulfillment",
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_order_id", cleanOrderId)
                    .put("p_supplier_id", cleanSupplierId)
                    .put("p_new_status", newStatus)
                    .put("p_supplier_order_id", cleanSupplierOrderId)
                    .put("p_courier", cleanCourier)
                    .put("p_tracking_id", cleanTracking)
                    .put("p_reason", cleanReason)
                    .toString()
            )
        )
        requireSuccess(response.statusCode, "Supplier order lifecycle")
        return JSONObject(response.body).toFulfillmentEvent()
    }

    override suspend fun fetchFulfillmentLifecycleEvents(
        orderId: String,
        supplierId: String
    ): List<SupplierFulfillmentEvent> {
        require(SAFE_ORDER_ID.matches(orderId) && SAFE_ORDER_ID.matches(supplierId))
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_supplier_fulfillment_events",
                body = JSONObject().put("p_order_id", orderId).put("p_supplier_id", supplierId).toString()
            )
        )
        requireSuccess(response.statusCode, "Supplier lifecycle history")
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                rows.optJSONObject(index)?.let { add(it.toFulfillmentEvent()) }
            }
        }
    }

    private fun JSONObject.toFulfillmentEvent() = SupplierFulfillmentEvent(
        id = optString("id"),
        orderId = optString("order_id"),
        supplierId = optString("supplier_id"),
        previousStatus = optString("previous_status"),
        newStatus = optString("new_status"),
        supplierOrderId = optString("supplier_order_id"),
        courier = optString("courier"),
        trackingId = optString("tracking_id"),
        reason = optString("reason"),
        actorId = optString("actor_id"),
        createdAt = optString("created_at")
    )

    override suspend fun fetchFulfillmentEvidence(
        orderId: String,
        supplierId: String
    ): List<SupplierFulfillmentEvidence> {
        require(orderId.isNotBlank() && supplierId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_supplier_fulfillment_evidence",
                body = JSONObject().put("p_order_id", orderId).put("p_supplier_id", supplierId).toString()
            )
        )
        requireSuccess(response.statusCode, "Supplier fulfilment evidence")
        val rows = JSONObject(response.body).optJSONArray("evidence") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(mapFulfillmentEvidence(row))
            }
        }
    }

    override suspend fun uploadFulfillmentEvidence(
        orderId: String,
        supplierId: String,
        supplierOrderId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        evidenceType: String,
        note: String
    ): SupplierFulfillmentEvidence {
        require(SAFE_ORDER_ID.matches(orderId) && SAFE_ORDER_ID.matches(supplierId))
        require(supplierOrderId.length <= 200 && fileName.isNotBlank() && fileName.length <= 240)
        require(mimeType.lowercase() in ALLOWED_EVIDENCE_MIME)
        require(bytes.isNotEmpty() && bytes.size <= MAX_EVIDENCE_BYTES)
        require(evidenceType in ALLOWED_EVIDENCE_TYPES && note.length <= 2000)

        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.', '_')
            .take(80)
            .ifBlank { "evidence" }
        val sha256 = MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
        val cleanSupplierOrderId = supplierOrderId.trim()
        val cleanNote = note.trim()
        val requestMaterial = listOf(
            orderId, supplierId, cleanSupplierOrderId, safeName, mimeType.lowercase(),
            sha256, evidenceType, cleanNote
        ).joinToString("|")
        val requestId = java.util.UUID.nameUUIDFromBytes(
            requestMaterial.toByteArray(StandardCharsets.UTF_8)
        ).toString()
        val objectPath = "supplier-fulfillment/$orderId/$supplierId/${requestId}_${sha256}_$safeName"
        val encodedPath = objectPath.split('/').joinToString("/") {
            URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val upload = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/storage/v1/object/supplier-fulfillment-evidence/$encodedPath",
                headers = mapOf(
                    "Content-Type" to mimeType.lowercase(),
                    "Cache-Control" to "private, max-age=0",
                    "x-upsert" to "false"
                ),
                bodyBytes = bytes
            )
        )
        val existingObject = upload.statusCode == 409 ||
            (upload.statusCode == 400 && upload.body.contains("already exists", ignoreCase = true))
        if (upload.statusCode !in 200..299 && !existingObject) {
            throw SupabaseHttpException(upload.statusCode, "Supplier evidence upload failed.")
        }

        val verification = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/functions/v1/supplier-fulfillment-evidence-verify",
                body = JSONObject()
                    .put("request_id", requestId)
                    .put("order_id", orderId)
                    .put("supplier_id", supplierId)
                    .put("supplier_order_id", cleanSupplierOrderId)
                    .put("storage_object_path", objectPath)
                    .put("file_name", safeName)
                    .put("mime_type", mimeType.lowercase())
                    .put("sha256", sha256)
                    .put("evidence_type", evidenceType)
                    .put("note", cleanNote)
                    .toString()
            )
        )
        requireSuccess(verification.statusCode, "Supplier evidence verification")
        val evidence = JSONObject(verification.body).optJSONObject("evidence")
            ?: throw IllegalStateException("Supplier evidence verification response is incomplete.")
        return mapFulfillmentEvidence(evidence)
    }

    override suspend fun createFulfillmentEvidenceSignedUrl(objectPath: String): String {
        require(objectPath.startsWith("supplier-fulfillment/") && !objectPath.contains(".."))
        val encodedPath = objectPath.split('/').joinToString("/") {
            URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/storage/v1/object/sign/supplier-fulfillment-evidence/$encodedPath",
                body = JSONObject().put("expiresIn", 120).toString()
            )
        )
        requireSuccess(response.statusCode, "Supplier evidence signed URL")
        val signed = JSONObject(response.body).optString("signedURL").trim()
        require(signed.isNotBlank()) { "Supplier evidence signed URL is missing." }
        return signed
    }

    private fun mapFulfillmentEvidence(row: JSONObject) = SupplierFulfillmentEvidence(
        evidenceId = row.optString("id").trim(),
        orderId = row.optString("order_id").trim(),
        supplierId = row.optString("supplier_id").trim(),
        supplierOrderId = row.optString("supplier_order_id").trim(),
        evidenceType = row.optString("evidence_type").trim(),
        fileName = row.optString("file_name").trim(),
        mimeType = row.optString("mime_type").trim(),
        byteSize = row.optLong("byte_size", 0L).coerceAtLeast(0L),
        sha256 = row.optString("sha256").trim(),
        storageObjectPath = row.optString("storage_object_path").trim(),
        note = row.optString("note").trim(),
        verifiedAt = row.optString("verified_at").trim(),
        uploadedBy = row.optString("uploaded_by").trim(),
        createdAt = row.optString("created_at").trim()
    )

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
        const val MAX_EVIDENCE_BYTES = 10 * 1024 * 1024
        val ALLOWED_EVIDENCE_MIME = setOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain")
        val ALLOWED_EVIDENCE_TYPES = setOf("packing_list", "supplier_invoice", "dispatch_proof", "courier_receipt", "delivery_proof", "return_proof", "other")
        const val ORDERS_RPC = "/rest/v1/rpc/admin_get_orders?select=*&order=created_at.desc,id.desc"
        const val FULFILLMENT_PATH = "/rest/v1/order_supplier_fulfillment_by_supplier?select=order_id,supplier_id,supplier_order_id,supplier_order_status,supplier_courier,supplier_tracking_id,supplier_order_note,updated_at&order=updated_at.desc"
    }
}
