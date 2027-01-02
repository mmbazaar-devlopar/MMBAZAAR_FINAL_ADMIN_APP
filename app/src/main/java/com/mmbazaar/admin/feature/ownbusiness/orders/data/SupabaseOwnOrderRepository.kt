package com.mmbazaar.admin.feature.ownbusiness.orders.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderItem
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStatusEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSummary
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderOperationsSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderInternalNote
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderOperationEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaQueueRow
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBulkOperationJob
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBulkOperationRow
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttachment
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttachmentDownload
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDeliveryException
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDeliveryExceptionPage
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSavedView
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockOperationResult
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBinAssignment
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockReservation
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBinReleaseEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockAvailability
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderLifecycleSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderLifecycleEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnManualOrderRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnManualOrderResult
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDetail
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttributionTouch
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttributionTouchDraft
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDetailLine
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderFulfilmentSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderFulfilmentItem
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderPackCheck
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderFulfilmentEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipment
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentDraft
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDeliveryAttempt
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderCancellationSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoverySnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBinStockMovement
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockConsumptionLink
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryReceipt
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryItem
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnReceipt
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLine
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnQcLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLogisticsLine
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLogisticsEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLogisticsRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRefundEligibilitySnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnRefundCollectionEligibility
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundRecord
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundApproval
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundApprovalEvent
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundApprovalItemAllocation
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundApprovalRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerCollectionRecordRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionOutcomeUnknownException
import org.json.JSONArray
import org.json.JSONObject
import android.net.Uri
import java.security.MessageDigest
import java.util.UUID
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

    override suspend fun fetchOrdersPage(
        query: String,
        status: String,
        offset: Int,
        limit: Int
    ): List<OwnOrder> = fetchOrdersPage(query, status, "all", false, "all", offset, limit)

    override suspend fun fetchOrdersPage(
        query: String,
        status: String,
        priority: String,
        assignedToMe: Boolean,
        slaFilter: String,
        offset: Int,
        limit: Int
    ): List<OwnOrder> {
        require(query.length <= 120 && status.length <= 40) { "Order search text is too long." }
        require(offset >= 0 && limit in 1..100) { "Invalid Own order page request." }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = SEARCH_ORDERS_V2_RPC,
                headers = mapOf(
                    "Range-Unit" to "items",
                    "Range" to "$offset-${offset + limit - 1}"
                ),
                body = JSONObject()
                    .put("p_query", query.trim())
                    .put("p_status", status.trim().ifBlank { "all" })
                    .put("p_priority", priority)
                    .put("p_assigned_to_me", assignedToMe)
                    .put("p_sla_filter", slaFilter)
                    .put("p_offset", offset)
                    .put("p_limit", limit)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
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

    override suspend fun createManualOrder(
        request: OwnManualOrderRequest
    ): OwnManualOrderResult {
        require(request.customerName.trim().length in 1..150) {
            "গ্রাহকের নাম ১–১৫০ অক্ষরের মধ্যে হতে হবে।"
        }
        require(request.phone.trim().length in 5..32) {
            "সঠিক ফোন নম্বর লিখুন।"
        }
        require(request.address.trim().length in 5..1000) {
            "কমপক্ষে ৫ অক্ষরের ডেলিভারি ঠিকানা লিখুন।"
        }
        require(request.deliveryDistrict.trim().length in 2..100) {
            "ডেলিভারি জেলা ২–১০০ অক্ষরের মধ্যে হতে হবে।"
        }
        require(request.deliveryArea.trim().length <= 120 && request.deliveryPostalCode.trim().length <= 20) {
            "ডেলিভারি এলাকা বা পোস্টাল কোডের দৈর্ঘ্য সঠিক নয়।"
        }
        require(request.notes.length <= 2000) { "নোট ২০০০ অক্ষরের বেশি হতে পারবে না।" }
        require(request.paymentMethod.trim().length in 1..40) {
            "পেমেন্ট মাধ্যম নির্বাচন করুন।"
        }
        require(request.items.isNotEmpty() && request.items.size <= 100) {
            "অর্ডারে ১–১০০টি পণ্য লাইন থাকতে হবে।"
        }
        require(request.items.all { it.productId.isNotBlank() && it.quantity in 1..9999 }) {
            "প্রতিটি পণ্যের সঠিক quantity দিন।"
        }
        require(request.items.map { it.productId }.distinct().size == request.items.size) {
            "একই পণ্য একাধিক লাইনে যোগ করবেন না।"
        }
        val itemPayload = JSONArray().apply {
            request.items.forEach { item ->
                put(
                    JSONObject()
                        .put("product_id", item.productId)
                        .put("quantity", item.quantity)
                )
            }
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_manual_order_v2",
                body = JSONObject()
                    .put("p_idempotency_key", request.idempotencyKey)
                    .put("p_customer_name", request.customerName.trim())
                    .put("p_phone", request.phone.trim())
                    .put("p_address", request.address.trim())
                    .put("p_delivery_district", request.deliveryDistrict.trim())
                    .put("p_delivery_area", request.deliveryArea.trim())
                    .put("p_delivery_postal_code", request.deliveryPostalCode.trim())
                    .put("p_notes", request.notes.trim())
                    .put("p_payment_method", request.paymentMethod.trim())
                    .put("p_items", itemPayload)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val orderId = payload.optString("order_id").trim()
        require(orderId.isNotBlank()) { "Backend order ID ফেরত দেয়নি।" }
        val subtotal = BigDecimal(payload.opt("subtotal")?.toString() ?: "0")
        val total = BigDecimal(payload.opt("total_amount")?.toString() ?: "0")
        return OwnManualOrderResult(
            orderId = orderId,
            status = payload.optString("status", "pending"),
            itemCount = payload.optInt("item_count", request.items.size),
            subtotal = subtotal,
            totalAmount = total,
            idempotentReplay = payload.optBoolean("idempotent_replay", false)
        )
    }

    override suspend fun fetchOrderOperations(orderId: String): OwnOrderOperationsSnapshot {
        require(orderId.isNotBlank()) { "Order ID is required." }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = ORDER_OPERATIONS_RPC,
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapOrderOperations(JSONObject(response.body), orderId)
    }

    override suspend fun updateOrderOperations(
        orderId: String,
        assigneeId: String?,
        assignToMe: Boolean,
        priority: String,
        tags: List<String>,
        expectedVersion: Long,
        reason: String
    ): OwnOrderOperationsSnapshot {
        require(orderId.isNotBlank() && priority in setOf("low", "normal", "high", "urgent"))
        require(tags.size <= 12 && tags.all { it.trim().length in 1..32 })
        require(expectedVersion >= 0 && reason.trim().length in 3..500)
        val body = JSONObject()
            .put("p_order_id", orderId)
            .put("p_assignee_id", assigneeId ?: JSONObject.NULL)
            .put("p_assign_to_me", assignToMe)
            .put("p_priority", priority)
            .put("p_tags", JSONArray(tags))
            .put("p_expected_version", expectedVersion)
            .put("p_reason", reason.trim())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = UPDATE_ORDER_OPERATIONS_RPC, body = body.toString())
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderOperations(orderId)
    }

    override suspend fun addOrderInternalNote(orderId: String, note: String): OwnOrderOperationsSnapshot {
        require(orderId.isNotBlank() && note.trim().length in 1..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST", pathAndQuery = ADD_ORDER_INTERNAL_NOTE_RPC,
                body = JSONObject().put("p_order_id", orderId).put("p_note", note.trim()).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderOperations(orderId)
    }

    private fun mapOrderOperations(payload: JSONObject, orderId: String): OwnOrderOperationsSnapshot {
        val tags = payload.optJSONArray("tags") ?: JSONArray()
        val notes = payload.optJSONArray("notes") ?: JSONArray()
        val events = payload.optJSONArray("events") ?: JSONArray()
        return OwnOrderOperationsSnapshot(
            orderId = orderId,
            assigneeId = if (payload.isNull("assignee_id")) null else payload.optString("assignee_id"),
            priority = payload.optString("priority", "normal"),
            tags = buildList { for (index in 0 until tags.length()) add(tags.optString(index)) },
            version = payload.optLong("version"),
            notes = buildList {
                for (index in 0 until notes.length()) {
                    val row = notes.optJSONObject(index) ?: continue
                    add(OwnOrderInternalNote(
                        id = row.optString("id"), note = row.optString("note"),
                        createdBy = row.optString("created_by"), createdAt = row.optString("created_at")
                    ))
                }
            },
            events = buildList {
                for (index in 0 until events.length()) {
                    val row = events.optJSONObject(index) ?: continue
                    add(OwnOrderOperationEvent(
                        id = row.optString("id"), eventType = row.optString("event_type"),
                        actorId = row.optString("actor_id"), reason = row.optString("reason"),
                        beforeStateJson = row.optJSONObject("before_state")?.toString() ?: "{}",
                        afterStateJson = row.optJSONObject("after_state")?.toString() ?: "{}",
                        createdAt = row.optString("created_at")
                    ))
                }
            }
        )
    }

    override suspend fun previewOrderBulkOperation(
        orderIds: List<String>,
        action: String,
        payload: Map<String, String>
    ): OwnOrderBulkOperationJob {
        require(orderIds.isNotEmpty() && orderIds.size <= 100 && orderIds.distinct().size == orderIds.size)
        require(action in setOf("assign_to_me", "set_priority", "replace_tags", "add_tags"))
        val payloadJson = JSONObject().apply { payload.forEach { (key, value) -> put(key, value) } }
        if (action == "replace_tags" || action == "add_tags") {
            val tags = payload["tags"].orEmpty().split(",").map(String::trim).filter(String::isNotBlank)
            payloadJson.put("tags", JSONArray(tags))
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = PREVIEW_ORDER_BULK_OPERATION_RPC,
            body = JSONObject().put("p_order_ids", JSONArray(orderIds))
                .put("p_action", action).put("p_payload", payloadJson).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val jobId = JSONObject(response.body).optString("job_id")
        return fetchOrderBulkOperation(jobId)
    }

    override suspend fun fetchDeliveryExceptions(
        query: String, outcome: String, offset: Int, limit: Int
    ): OwnOrderDeliveryExceptionPage {
        require(query.length <= 120 && offset >= 0 && limit in 1..100)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = DELIVERY_EXCEPTION_QUEUE_RPC,
            body = JSONObject().put("p_query", query.trim()).put("p_outcome", outcome)
                .put("p_offset", offset).put("p_limit", limit).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        return OwnOrderDeliveryExceptionPage(
            totalCount = payload.optInt("total_count"),
            rows = buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.optJSONObject(index) ?: continue
                    add(OwnOrderDeliveryException(
                        shipmentId = row.optString("shipment_id"), orderId = row.optString("order_id"),
                        carrier = row.optString("carrier"), trackingReference = row.optString("tracking_reference"),
                        shipmentStatus = row.optString("shipment_status"), latestOutcome = row.optString("latest_outcome"),
                        lastAttemptAt = row.optString("last_attempt_at"),
                        evidenceAttachmentId = row.optString("evidence_attachment_id").takeIf { it.isNotBlank() && it != "null" },
                        latestNote = row.optString("latest_note"), attemptCount = row.optInt("attempt_count")
                    ))
                }
            }
        )
    }

    override suspend fun fetchOrderBulkOperationHistory(limit: Int): List<OwnOrderBulkOperationJob> {
        require(limit in 1..100)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_ORDER_BULK_OPERATION_HISTORY_RPC,
            body = JSONObject().put("p_limit", limit).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                add(OwnOrderBulkOperationJob(
                    id = row.optString("job_id"), action = row.optString("action"),
                    status = row.optString("status"), totalRows = row.optInt("total_rows"),
                    eligibleRows = row.optInt("eligible_rows"), appliedRows = row.optInt("applied_rows"),
                    blockedRows = row.optInt("blocked_rows"), failedRows = row.optInt("failed_rows"),
                    rows = emptyList(), createdAt = row.optString("created_at"),
                    completedAt = if (row.isNull("completed_at")) null else row.optString("completed_at")
                ))
            }
        }
    }

    override suspend fun exportOrderBulkOperationCsv(jobId: String): String {
        require(jobId.isNotBlank())
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = EXPORT_ORDER_BULK_OPERATION_RPC,
            body = JSONObject().put("p_job_id", jobId).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val headers = listOf(
            "row_number", "order_id", "status", "reason", "error", "before_state", "after_state"
        )
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        val lines = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                add(listOf(
                    row.optInt("row_number").toString(), row.optString("order_id"),
                    row.optString("status"), row.optString("reason"), row.optString("error"),
                    row.optJSONObject("before_state")?.toString() ?: "{}",
                    row.optJSONObject("after_state")?.toString() ?: "{}"
                ).joinToString(",") { csvCell(it) })
            }
        }
        return buildString {
            appendLine(headers.joinToString(",") { csvCell(it) })
            lines.forEach(::appendLine)
        }
    }

    override suspend fun applyOrderBulkOperation(jobId: String): OwnOrderBulkOperationJob {
        require(jobId.isNotBlank())
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = APPLY_ORDER_BULK_OPERATION_RPC,
            body = JSONObject().put("p_job_id", jobId).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderBulkOperation(jobId)
    }

    override suspend fun fetchOrderBulkOperation(jobId: String): OwnOrderBulkOperationJob {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = GET_ORDER_BULK_OPERATION_RPC,
            body = JSONObject().put("p_job_id", jobId).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        return OwnOrderBulkOperationJob(
            id = payload.optString("job_id"), action = payload.optString("action"),
            status = payload.optString("status"), totalRows = payload.optInt("total_rows"),
            eligibleRows = payload.optInt("eligible_rows"), appliedRows = payload.optInt("applied_rows"),
            blockedRows = payload.optInt("blocked_rows"), failedRows = payload.optInt("failed_rows"),
            rows = buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.optJSONObject(index) ?: continue
                    add(OwnOrderBulkOperationRow(
                        rowNumber = row.optInt("row_number"), orderId = row.optString("order_id"),
                        status = row.optString("status"), reason = row.optString("reason"),
                        error = row.optString("error")
                    ))
                }
            }
        )
    }

    override suspend fun fetchOwnOrderSavedViews(): List<OwnOrderSavedView> {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_ORDER_SAVED_VIEWS_RPC, body = "{}"
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                add(OwnOrderSavedView(
                    id = row.optString("id"), name = row.optString("name"),
                    statusFilter = row.optString("status_filter", "all"),
                    priorityFilter = row.optString("priority_filter", "all"),
                    slaFilter = row.optString("sla_filter", "all"),
                    assignedToMe = row.optBoolean("assigned_to_me"),
                    updatedAt = row.optString("updated_at")
                ))
            }
        }
    }

    override suspend fun saveOwnOrderSavedView(
        name: String, status: String, priority: String, slaFilter: String, assignedToMe: Boolean
    ): OwnOrderSavedView {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = SAVE_OWN_ORDER_SAVED_VIEW_RPC,
            body = JSONObject().put("p_name", name.trim()).put("p_status_filter", status)
                .put("p_priority_filter", priority).put("p_sla_filter", slaFilter)
                .put("p_assigned_to_me", assignedToMe).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val row = JSONObject(response.body)
        return OwnOrderSavedView(
            id = row.optString("id"), name = row.optString("name"),
            statusFilter = row.optString("status_filter"), priorityFilter = row.optString("priority_filter"),
            slaFilter = row.optString("sla_filter"), assignedToMe = row.optBoolean("assigned_to_me"),
            updatedAt = row.optString("updated_at")
        )
    }

    override suspend fun deleteOwnOrderSavedView(viewId: String) {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = DELETE_OWN_ORDER_SAVED_VIEW_RPC,
            body = JSONObject().put("p_view_id", viewId).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
    }

    override suspend fun exportOwnOrders(
        status: String,
        from: String?,
        to: String?,
        columns: List<String>,
        includePii: Boolean,
        reason: String
    ): String {
        require(status.length <= 40 && columns.isNotEmpty() && columns.distinct().size == columns.size)
        require(reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = EXPORT_OWN_ORDERS_RPC,
            body = JSONObject()
                .put("p_status", status.ifBlank { "all" })
                .put("p_from", from?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
                .put("p_to", to?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
                .put("p_columns", JSONArray(columns))
                .put("p_include_pii", includePii)
                .put("p_reason", reason.trim())
                .put("p_limit", 1000)
                .toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        val header = columns.joinToString(",") { csvCell(it) }
        val lines = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                add(columns.joinToString(",") { column ->
                    csvCell(if (row.isNull(column)) "" else row.opt(column)?.toString().orEmpty())
                })
            }
        }
        return buildString {
            appendLine(header)
            lines.forEach(::appendLine)
        }
    }

    override suspend fun exportOwnRefundApprovalAudit(
        orderId: String, from: String?, to: String?, reason: String
    ): String {
        require(orderId.isNotBlank() && reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST",
            pathAndQuery = "/rest/v1/rpc/admin_export_own_refund_approval_audit",
            body = JSONObject().put("p_order_id", orderId)
                .put("p_from", from?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
                .put("p_to", to?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
                .put("p_limit", 1000).put("p_reason", reason.trim()).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        require(!payload.optBoolean("pii_included", true)) { "Refund audit export must remain PII-safe." }
        val columnsJson = payload.optJSONArray("columns") ?: JSONArray()
        val columns = buildList {
            for (index in 0 until columnsJson.length()) {
                val column = columnsJson.optString(index)
                if (column.isNotBlank()) add(column)
            }
        }
        require(columns.isNotEmpty())
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        return buildString {
            appendLine(columns.joinToString(",") { csvCell(it) })
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                appendLine(columns.joinToString(",") { column ->
                    csvCell(if (row.isNull(column)) "" else row.opt(column)?.toString().orEmpty())
                })
            }
        }
    }

    private fun csvCell(value: String): String =
        "\"" + value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\""

    override suspend fun fetchOrderAttachments(orderId: String): List<OwnOrderAttachment> {
        require(orderId.isNotBlank())
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_ORDER_ATTACHMENTS_RPC,
            body = JSONObject().put("p_order_id", orderId).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                add(OwnOrderAttachment(
                    id = row.optString("id"), orderId = row.optString("order_id"),
                    fileName = row.optString("file_name"), mimeType = row.optString("mime_type"),
                    byteSize = row.optLong("byte_size"), sha256 = row.optString("sha256"),
                    uploadedBy = row.optString("uploaded_by"), uploadedAt = row.optString("uploaded_at")
                ))
            }
        }
    }

    override suspend fun uploadOrderAttachment(
        orderId: String, fileName: String, mimeType: String, bytes: ByteArray
    ): OwnOrderAttachment {
        require(orderId.isNotBlank() && fileName.isNotBlank())
        require(mimeType in setOf("image/jpeg", "image/png", "application/pdf", "text/plain"))
        require(bytes.isNotEmpty() && bytes.size <= 10 * 1024 * 1024) { "Evidence must be 1 byte–10 MB." }
        val attachmentId = UUID.randomUUID().toString()
        val sha256 = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it) }
        val prepare = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = PREPARE_ORDER_ATTACHMENT_RPC,
            body = JSONObject().put("p_attachment_id", attachmentId)
                .put("p_order_id", orderId).put("p_file_name", fileName)
                .put("p_mime_type", mimeType).put("p_byte_size", bytes.size)
                .put("p_sha256", sha256).toString()
        ))
        if (prepare.statusCode !in 200..299) throw SupabaseHttpException(prepare.statusCode)
        val objectPath = JSONObject(prepare.body).optString("object_path")
        require(objectPath.isNotBlank()) { "Attachment upload path was not returned." }
        val encodedPath = objectPath.split("/").joinToString("/") { Uri.encode(it) }
        val upload = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST",
            pathAndQuery = "/storage/v1/object/own-order-evidence/$encodedPath",
            headers = mapOf("Content-Type" to mimeType, "x-upsert" to "false"),
            bodyBytes = bytes
        ))
        if (upload.statusCode !in 200..299) throw SupabaseHttpException(upload.statusCode)
        val complete = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = COMPLETE_ORDER_ATTACHMENT_RPC,
            body = JSONObject().put("p_attachment_id", attachmentId).toString()
        ))
        if (complete.statusCode !in 200..299) throw SupabaseHttpException(complete.statusCode)
        return fetchOrderAttachments(orderId).firstOrNull { it.id == attachmentId }
            ?: throw IllegalStateException("Uploaded evidence metadata was not returned.")
    }

    override suspend fun downloadOrderAttachment(attachmentId: String): OwnOrderAttachmentDownload {
        require(attachmentId.isNotBlank())
        val metadataResponse = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = GET_ORDER_ATTACHMENT_DOWNLOAD_RPC,
            body = JSONObject().put("p_attachment_id", attachmentId).toString()
        ))
        if (metadataResponse.statusCode !in 200..299) throw SupabaseHttpException(metadataResponse.statusCode)
        val metadata = JSONObject(metadataResponse.body)
        val objectPath = metadata.optString("object_path")
        val encodedPath = objectPath.split("/").joinToString("/") { Uri.encode(it) }
        val download = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "GET",
            pathAndQuery = "/storage/v1/object/authenticated/own-order-evidence/$encodedPath"
        ))
        if (download.statusCode !in 200..299) throw SupabaseHttpException(download.statusCode)
        val bytes = download.bodyBytes ?: throw IllegalStateException("Storage response did not contain binary data.")
        val expectedSize = metadata.optLong("byte_size")
        val expectedSha = metadata.optString("sha256")
        val actualSha = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it) }
        require(bytes.size.toLong() == expectedSize && actualSha == expectedSha) {
            "Downloaded evidence checksum/size did not match its immutable metadata."
        }
        val recorded = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = RECORD_ORDER_ATTACHMENT_DOWNLOAD_RPC,
            body = JSONObject().put("p_attachment_id", attachmentId).toString()
        ))
        if (recorded.statusCode !in 200..299) throw SupabaseHttpException(recorded.statusCode)
        return OwnOrderAttachmentDownload(
            fileName = metadata.optString("file_name"),
            mimeType = metadata.optString("mime_type"),
            bytes = bytes
        )
    }

    override suspend fun fetchOrderSla(orderId: String): OwnOrderSlaSnapshot {
        require(orderId.isNotBlank())
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = ORDER_SLA_RPC,
            body = JSONObject().put("p_order_id", orderId).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapOrderSla(JSONObject(response.body), orderId)
    }

    override suspend fun setOrderSla(
        orderId: String, dueAt: String, expectedVersion: Long, reason: String
    ): OwnOrderSlaSnapshot {
        require(orderId.isNotBlank() && dueAt.isNotBlank() && expectedVersion >= 0 && reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = SET_ORDER_SLA_RPC,
            body = JSONObject().put("p_order_id", orderId).put("p_due_at", dueAt.trim())
                .put("p_expected_version", expectedVersion).put("p_reason", reason.trim()).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderSla(orderId)
    }

    override suspend fun escalateOrderSla(
        orderId: String, expectedVersion: Long, reason: String
    ): OwnOrderSlaSnapshot {
        require(orderId.isNotBlank() && expectedVersion >= 0 && reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = ESCALATE_ORDER_SLA_RPC,
            body = JSONObject().put("p_order_id", orderId)
                .put("p_expected_version", expectedVersion).put("p_reason", reason.trim()).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderSla(orderId)
    }

    override suspend fun resolveOrderSla(
        orderId: String, resolved: Boolean, expectedVersion: Long, reason: String
    ): OwnOrderSlaSnapshot {
        require(orderId.isNotBlank() && expectedVersion >= 0 && reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = RESOLVE_ORDER_SLA_RPC,
            body = JSONObject().put("p_order_id", orderId).put("p_resolved", resolved)
                .put("p_expected_version", expectedVersion).put("p_reason", reason.trim()).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderSla(orderId)
    }

    override suspend fun fetchOrderSlaQueue(
        filter: String, offset: Int, limit: Int
    ): List<OwnOrderSlaQueueRow> {
        require(filter in setOf("all", "due", "overdue", "resolved") && offset >= 0 && limit in 1..100)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = ORDER_SLA_QUEUE_RPC,
            body = JSONObject().put("p_filter", filter).put("p_offset", offset).put("p_limit", limit).toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                add(OwnOrderSlaQueueRow(
                    orderId = row.optString("order_id"), dueAt = row.optString("due_at"),
                    status = row.optString("sla_status"), isOverdue = row.optBoolean("is_overdue"),
                    escalationLevel = row.optInt("escalation_level"),
                    assigneeId = if (row.isNull("assignee_id")) null else row.optString("assignee_id"),
                    priority = row.optString("priority", "normal"),
                    customerName = row.optString("customer_name"), phone = row.optString("phone")
                ))
            }
        }
    }

    private fun mapOrderSla(payload: JSONObject, orderId: String): OwnOrderSlaSnapshot {
        val events = payload.optJSONArray("events") ?: JSONArray()
        return OwnOrderSlaSnapshot(
            orderId = orderId,
            dueAt = if (payload.isNull("due_at")) null else payload.optString("due_at"),
            status = payload.optString("status", "unset"),
            isOverdue = payload.optBoolean("is_overdue"),
            escalationLevel = payload.optInt("escalation_level"),
            version = payload.optLong("version"),
            reason = payload.optString("reason"),
            resolvedAt = if (payload.isNull("resolved_at")) null else payload.optString("resolved_at"),
            events = buildList {
                for (index in 0 until events.length()) {
                    val row = events.optJSONObject(index) ?: continue
                    add(OwnOrderSlaEvent(
                        id = row.optString("id"), eventType = row.optString("event_type"),
                        actorId = row.optString("actor_id"), reason = row.optString("reason"),
                        beforeStateJson = row.optJSONObject("before_state")?.toString() ?: "{}",
                        afterStateJson = row.optJSONObject("after_state")?.toString() ?: "{}",
                        createdAt = row.optString("created_at")
                    ))
                }
            }
        )
    }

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

    override suspend fun fetchOrderDetail(orderId: String): OwnOrderDetail {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_detail",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val itemsJson = payload.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (index in 0 until itemsJson.length()) {
                val row = itemsJson.optJSONObject(index) ?: continue
                val itemId = row.optString("order_item_id").trim()
                val productId = row.optString("product_id").trim()
                if (itemId.isBlank() || productId.isBlank()) continue
                add(
                    OwnOrderDetailLine(
                        orderItemId = itemId,
                        itemIndex = row.optInt("item_index", index).coerceAtLeast(0),
                        productId = productId,
                        productTitle = row.optString("product_title").trim(),
                        quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                        unitPrice = decimalOrZero(row, "unit_price"),
                        lineTotal = decimalOrZero(row, "line_total")
                    )
                )
            }
        }
        val destinationResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_delivery_destination",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (destinationResponse.statusCode !in 200..299) throw SupabaseHttpException(destinationResponse.statusCode)
        val destination = JSONObject(destinationResponse.body)
        val destinationEventsJson = destination.optJSONArray("events") ?: JSONArray()
        val destinationEvents = buildList {
            for (index in 0 until destinationEventsJson.length()) {
                val event = destinationEventsJson.optJSONObject(index) ?: continue
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDestinationEvent(
                        previousSnapshot = event.optJSONObject("previous_snapshot")?.toString().orEmpty(),
                        nextSnapshot = event.optJSONObject("next_snapshot")?.toString().orEmpty(),
                        reason = event.optString("reason"),
                        actorId = event.optString("actor_id"),
                        createdAt = event.optString("created_at")
                    )
                )
            }
        }
        val attributionResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_attribution_touches",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (attributionResponse.statusCode !in 200..299) throw SupabaseHttpException(attributionResponse.statusCode)
        val attributionPayload = JSONObject(attributionResponse.body)
        val attributionRows = attributionPayload.optJSONArray("items") ?: JSONArray()
        val attributionTouches = buildList {
            for (index in 0 until attributionRows.length()) {
                val row = attributionRows.optJSONObject(index) ?: continue
                fun safeString(key: String) = row.optString(key).takeIf { it.isNotBlank() && it != "null" }.orEmpty()
                add(OwnOrderAttributionTouch(
                    id = row.optString("id"), campaignId = safeString("campaign_id"),
                    channel = row.optString("channel"), source = row.optString("source"),
                    medium = row.optString("medium"), utmSource = row.optString("utm_source"),
                    utmMedium = row.optString("utm_medium"), utmCampaign = row.optString("utm_campaign"),
                    utmTerm = row.optString("utm_term"), utmContent = row.optString("utm_content"),
                    landingPageUrl = row.optString("landing_page_url"),
                    evidenceReference = row.optString("evidence_reference"),
                    attributionMethod = row.optString("attribution_method"), reason = row.optString("reason"),
                    capturedBy = row.optString("captured_by"), capturedAt = row.optString("captured_at")
                ))
            }
        }
        val lifecycleJson = payload.optJSONObject("lifecycle") ?: JSONObject()
        val stockJson = payload.optJSONObject("stock") ?: JSONObject()
        return OwnOrderDetail(
            orderId = payload.optString("order_id", orderId),
            customerName = payload.optString("customer_name").trim(),
            phone = payload.optString("phone").trim(),
            address = payload.optString("address").trim(),
            deliveryDistrict = destination.optString("delivery_district").trim(),
            deliveryArea = destination.optString("delivery_area").trim(),
            deliveryPostalCode = destination.optString("delivery_postal_code").trim(),
            deliveryDestinationVersion = destination.optLong("delivery_destination_version", 1L),
            destinationEvents = destinationEvents,
            notes = payload.optString("notes").trim(),
            status = payload.optString("status").trim(),
            paymentMethod = payload.optString("payment_method").trim(),
            source = payload.optString("source").trim(),
            orderSource = payload.optString("order_source").trim(),
            createdAt = payload.optString("created_at").trim(),
            updatedAt = payload.optString("updated_at").trim(),
            subtotal = decimalOrZero(payload, "subtotal"),
            discount = decimalOrZero(payload, "discount"),
            tax = decimalOrZero(payload, "tax"),
            deliveryCharge = decimalOrZero(payload, "delivery_charge"),
            payableAmount = decimalOrZero(payload, "payable_amount"),
            totalAmount = decimalOrZero(payload, "total_amount"),
            items = items,
            lifecycle = mapLifecycleSnapshot(lifecycleJson, orderId),
            stock = OwnOrderStockSnapshot(
                orderId = stockJson.optString("order_id", orderId),
                reservations = mapReservations(stockJson.optJSONArray("reservations")),
                events = mapReservationEvents(stockJson.optJSONArray("events")),
                stock = mapStockAvailability(stockJson.optJSONArray("stock_projection"))
            ),
            fulfilment = fetchOrderFulfilment(orderId),
            shipment = fetchOrderShipment(orderId),
            cancellation = fetchOrderCancellation(orderId),
            stockRecovery = fetchOwnOrderStockRecovery(orderId),
            customerReturns = fetchOwnOrderReturns(orderId),
            attributionTouches = attributionTouches,
            attributionTouchCount = attributionPayload.optInt("total_count", attributionTouches.size),
            attributionHistoryTruncated = attributionPayload.optBoolean("history_truncated"),
            attributionEligible = attributionPayload.optBoolean("eligible")
        )
    }

    override suspend fun recordOwnOrderAttributionTouch(
        orderId: String, draft: OwnOrderAttributionTouchDraft
    ): String {
        require(orderId.isNotBlank() && draft.requestId.isNotBlank())
        require(draft.channel in setOf("website","app","social","messaging","offline"))
        require(draft.source.trim().length in 1..100 && draft.medium.trim().length in 1..100)
        require(draft.reason.trim().length in 4..500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_order_attribution_touch",
                body = JSONObject()
                    .put("p_request_id", draft.requestId)
                    .put("p_order_id", orderId.trim())
                    .put("p_campaign_id", draft.campaignId?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
                    .put("p_channel", draft.channel)
                    .put("p_source", draft.source.trim())
                    .put("p_medium", draft.medium.trim())
                    .put("p_utm_source", draft.utmSource.trim())
                    .put("p_utm_medium", draft.utmMedium.trim())
                    .put("p_utm_campaign", draft.utmCampaign.trim())
                    .put("p_utm_term", draft.utmTerm.trim())
                    .put("p_utm_content", draft.utmContent.trim())
                    .put("p_landing_page_url", draft.landingPageUrl.trim())
                    .put("p_evidence_reference", draft.evidenceReference.trim())
                    .put("p_reason", draft.reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val id = response.body.trim().trim('"')
        require(id.isNotBlank()) { "Attribution touch was saved without an identifier." }
        return id
    }

    override suspend fun recordOwnCustomerCollection(
        orderId: String,
        request: OwnCustomerCollectionRecordRequest
    ): String {
        require(orderId.isNotBlank())
        require(runCatching { java.util.UUID.fromString(request.requestId) }.isSuccess)
        require(request.amount > BigDecimal.ZERO && request.amount.scale() <= 2)
        require(request.paymentChannel in setOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other"))
        require(request.method.trim().length in 1..50)
        require(request.transactionReference.length <= 200 && request.note.length <= 2000)
        try {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "/rest/v1/rpc/admin_record_own_customer_collection_v2",
                    body = JSONObject()
                        .put("p_request_id", request.requestId)
                        .put("p_order_id", orderId.trim())
                        .put("p_amount", request.amount.toPlainString())
                        .put("p_method", request.method.trim())
                        .put("p_payment_channel", request.paymentChannel)
                        .put("p_transaction_ref", request.transactionReference.trim())
                        .put("p_note", request.note.trim())
                        .toString()
                )
            )
            if (response.statusCode !in 200..299) {
                if (response.statusCode >= 500) {
                    throw OwnCollectionOutcomeUnknownException(SupabaseHttpException(response.statusCode))
                }
                throw SupabaseHttpException(response.statusCode)
            }
            val receiptId = response.body.trim().trim('"')
            require(receiptId.isNotBlank()) { "Collection was recorded without a receipt identifier." }
            return receiptId
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (unknown: OwnCollectionOutcomeUnknownException) {
            throw unknown
        } catch (failure: SupabaseHttpException) {
            throw failure
        } catch (failure: java.io.IOException) {
            throw OwnCollectionOutcomeUnknownException(failure)
        }
    }

    override suspend fun fetchOwnOrderReturns(orderId: String): OwnCustomerReturnSnapshot {
        require(orderId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_returns",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val snapshot = mapCustomerReturnSnapshot(JSONObject(response.body), orderId)
        val evidenceResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_list_own_customer_return_evidence",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (evidenceResponse.statusCode !in 200..299) throw SupabaseHttpException(evidenceResponse.statusCode)
        val evidencePayload = JSONObject(evidenceResponse.body)
        val evidenceRows = evidencePayload.optJSONArray("evidence") ?: JSONArray()
        val evidenceByReturn = mapCustomerReturnEvidence(orderId, evidenceRows)
        val logisticsResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_customer_return_logistics",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (logisticsResponse.statusCode !in 200..299) throw SupabaseHttpException(logisticsResponse.statusCode)
        val logisticsPayload = JSONObject(logisticsResponse.body)
        val logisticsRequests = mapCustomerReturnLogistics(logisticsPayload)
        return snapshot.copy(
            returns = snapshot.returns.map { receipt ->
                receipt.copy(evidenceAttachments = evidenceByReturn[receipt.returnId].orEmpty())
            },
            evidenceHistoryTruncated = evidencePayload.optBoolean("has_more", false),
            evidenceHistoryTotalCount = evidencePayload.optInt("total_count", evidenceRows.length()),
            logisticsRequests = logisticsRequests,
            logisticsHistoryTruncated = logisticsPayload.optBoolean("has_more", false),
            logisticsHistoryTotalCount = logisticsPayload.optInt("total_count", logisticsRequests.size)
        )
    }

    override suspend fun createOwnCustomerReturn(
        orderId: String,
        requestId: String,
        reason: String,
        evidenceReference: String,
        items: List<OwnCustomerReturnLineRequest>,
        evidenceAttachmentIds: List<String>
    ): OwnCustomerReturnSnapshot {
        require(orderId.isNotBlank() && requestId.isNotBlank())
        require(reason.isNotBlank() && reason.length <= 2000)
        require(evidenceReference.length <= 500 && items.isNotEmpty() && items.size <= 100)
        require(evidenceAttachmentIds.size <= 10 && evidenceAttachmentIds.distinct().size == evidenceAttachmentIds.size)
        val payload = JSONArray().apply {
            items.forEach { line ->
                put(
                    JSONObject()
                        .put("order_item_id", line.orderItemId)
                        .put("returned_quantity", line.returnedQuantity)
                )
            }
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_customer_return",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_request_id", requestId)
                    .put("p_reason", reason.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_items", payload)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        if (evidenceAttachmentIds.isNotEmpty()) {
            val attachmentPayload = JSONArray().apply {
                evidenceAttachmentIds.forEach { put(it) }
            }
            val linkResponse = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "/rest/v1/rpc/admin_link_own_customer_return_evidence",
                    body = JSONObject()
                        .put("p_order_id", orderId)
                        .put("p_request_id", requestId)
                        .put("p_attachment_ids", attachmentPayload)
                        .put("p_reason", "Private evidence linked during customer return intake")
                        .toString()
                )
            )
            if (linkResponse.statusCode !in 200..299) throw SupabaseHttpException(linkResponse.statusCode)
        }
        return fetchOwnOrderReturns(orderId)
    }

    override suspend fun createOwnCustomerReturnLogisticsRequest(
        orderId: String,
        requestId: String,
        method: String,
        reason: String,
        items: List<OwnCustomerReturnLineRequest>
    ): OwnCustomerReturnSnapshot {
        require(orderId.isNotBlank() && requestId.isNotBlank())
        require(method in setOf("pickup", "dropoff"))
        require(reason.trim().length in 3..2000 && items.isNotEmpty() && items.size <= 100)
        require(items.map { it.orderItemId }.distinct().size == items.size)
        val itemPayload = JSONArray().apply {
            items.forEach { line ->
                put(JSONObject().put("order_item_id", line.orderItemId).put("quantity", line.returnedQuantity))
            }
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_customer_return_logistics_request",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_request_id", requestId)
                    .put("p_method", method)
                    .put("p_reason", reason.trim())
                    .put("p_items", itemPayload)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOwnOrderReturns(orderId)
    }

    override suspend fun transitionOwnCustomerReturnLogistics(
        orderId: String,
        logisticsRequestId: String,
        expectedVersion: Long,
        targetStatus: String,
        carrierName: String,
        trackingReference: String,
        pickupScheduledAt: String,
        warehouseReceiptReference: String,
        reason: String
    ): OwnCustomerReturnSnapshot {
        require(orderId.isNotBlank() && logisticsRequestId.isNotBlank() && expectedVersion > 0)
        require(targetStatus in setOf("pickup_scheduled", "in_transit", "exception", "received", "cancelled"))
        require(reason.trim().length in 3..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_own_customer_return_logistics",
                body = JSONObject()
                    .put("p_action_request_id", UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_logistics_request_id", logisticsRequestId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_target_status", targetStatus)
                    .put("p_carrier_name", carrierName.trim())
                    .put("p_tracking_reference", trackingReference.trim())
                    .put("p_pickup_scheduled_at", pickupScheduledAt.takeIf(String::isNotBlank) ?: JSONObject.NULL)
                    .put("p_warehouse_receipt_reference", warehouseReceiptReference.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOwnOrderReturns(orderId)
    }

    override suspend fun recordOwnCustomerReturnQc(
        returnId: String,
        items: List<OwnCustomerReturnQcLineRequest>
    ): OwnCustomerReturnSnapshot {
        require(returnId.isNotBlank() && items.isNotEmpty() && items.size <= 100)
        val payload = JSONArray().apply {
            items.forEach { line ->
                put(
                    JSONObject()
                        .put("return_item_id", line.returnItemId)
                        .put("accepted_quantity", line.acceptedQuantity)
                        .put("rejected_quantity", line.rejectedQuantity)
                        .put("condition", line.condition)
                        .put("reason", line.reason.trim())
                )
            }
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_customer_return_qc",
                body = JSONObject()
                    .put("p_return_id", returnId)
                    .put("p_items", payload)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payloadObject = JSONObject(response.body)
        val orderId = payloadObject.optString("order_id").trim()
        return fetchOwnOrderReturns(orderId)
    }

    override suspend fun fetchOwnOrderRefundEligibility(
        orderId: String
    ): OwnOrderRefundEligibilitySnapshot {
        require(orderId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_refund_eligibility",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val snapshot = mapRefundEligibility(JSONObject(response.body), orderId)
        val approvalResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_list_own_customer_refund_approvals",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (approvalResponse.statusCode !in 200..299) throw SupabaseHttpException(approvalResponse.statusCode)
        val approvalPayload = JSONObject(approvalResponse.body)
        val approvals = mapRefundApprovals(approvalPayload)
        return snapshot.copy(
            approvals = approvals,
            approvalsTruncated = approvalPayload.optBoolean("has_more", false),
            approvalsTotalCount = approvalPayload.optInt("total_count", approvals.size)
        )
    }

    override suspend fun requestOwnCustomerRefundApproval(
        orderId: String,
        request: OwnCustomerRefundApprovalRequest
    ): OwnOrderRefundEligibilitySnapshot {
        require(orderId.isNotBlank() && request.requestId.isNotBlank())
        require(request.amount > BigDecimal.ZERO && request.amount.scale() <= 2)
        require(request.method.isNotBlank() && request.reason.isNotBlank())
        require(request.paymentChannel in setOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other"))
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_request_own_customer_refund_approval_v2",
                body = JSONObject()
                    .put("p_request_id", request.requestId)
                    .put("p_order_id", orderId)
                    .put("p_return_id", request.returnId)
                    .put("p_collection_id", request.collectionId)
                    .put("p_amount", request.amount.toPlainString())
                    .put("p_method", request.method.trim())
                    .put("p_payment_channel", request.paymentChannel)
                    .put("p_reason", request.reason.trim())
                    .put("p_allocations", JSONArray().apply {
                        request.itemAllocations.forEach { allocation ->
                            put(JSONObject()
                                .put("return_item_id", allocation.returnItemId)
                                .put("accepted_quantity", allocation.acceptedQuantity)
                                .put("item_refund_amount", allocation.itemRefundAmount.toPlainString())
                                .put("discount_deduction", allocation.discountDeduction.toPlainString())
                                .put("reason", allocation.reason.trim()))
                        }
                    })
                    .put("p_delivery_refund_amount", request.deliveryRefundAmount.toPlainString())
                    .put("p_fee_refund_amount", request.feeRefundAmount.toPlainString())
                    .put("p_other_adjustment_amount", request.otherAdjustmentAmount.toPlainString())
                    .put("p_allocation_reason", request.allocationReason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOwnOrderRefundEligibility(orderId)
    }

    override suspend fun decideOwnCustomerRefundApproval(
        orderId: String,
        approvalRequestId: String,
        expectedVersion: Long,
        decision: String,
        reason: String
    ): OwnOrderRefundEligibilitySnapshot {
        require(orderId.isNotBlank() && approvalRequestId.isNotBlank() && expectedVersion > 0)
        require(decision in setOf("approved", "rejected") && reason.trim().length in 3..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_decide_own_customer_refund_approval",
                body = JSONObject()
                    .put("p_action_request_id", UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_approval_request_id", approvalRequestId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_decision", decision)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOwnOrderRefundEligibility(orderId)
    }

    override suspend fun recordOwnCustomerRefund(
        orderId: String,
        request: OwnCustomerRefundRequest
    ): OwnOrderRefundEligibilitySnapshot {
        require(orderId.isNotBlank() && request.requestId.isNotBlank())
        require(request.amount > BigDecimal.ZERO && request.amount.scale() <= 2)
        require(request.method.isNotBlank() && request.transactionReference.isNotBlank())
        require(request.paymentChannel in setOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other"))
        require(request.reason.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_customer_refund_v3",
                body = JSONObject()
                    .put("p_approval_request_id", request.approvalRequestId)
                    .put("p_request_id", request.requestId)
                    .put("p_order_id", orderId)
                    .put("p_return_id", request.returnId)
                    .put("p_collection_id", request.collectionId)
                    .put("p_amount", request.amount.toPlainString())
                    .put("p_method", request.method.trim())
                    .put("p_payment_channel", request.paymentChannel)
                    .put("p_transaction_ref", request.transactionReference.trim())
                    .put("p_reason", request.reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOwnOrderRefundEligibility(orderId)
    }

    private fun mapRefundApprovals(payload: JSONObject): List<OwnCustomerRefundApproval> {
        val rows = payload.optJSONArray("approvals") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("approval_request_id").trim()
                if (id.isBlank()) continue
                val eventRows = row.optJSONArray("events") ?: JSONArray()
                val events = buildList {
                    for (eventIndex in 0 until eventRows.length()) {
                        val event = eventRows.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("event_id").trim()
                        if (eventId.isBlank()) continue
                        add(OwnCustomerRefundApprovalEvent(
                            eventId = eventId,
                            eventType = event.optString("event_type"),
                            actorId = event.optString("actor_id"),
                            reason = event.optString("reason"),
                            createdAt = event.optString("created_at")
                        ))
                    }
                }
                val allocationRows = row.optJSONArray("item_allocations") ?: JSONArray()
                val allocations = buildList {
                    for (allocationIndex in 0 until allocationRows.length()) {
                        val allocation = allocationRows.optJSONObject(allocationIndex) ?: continue
                        val returnItemId = allocation.optString("return_item_id").trim()
                        if (returnItemId.isBlank()) continue
                        add(OwnCustomerRefundApprovalItemAllocation(
                            returnItemId = returnItemId,
                            acceptedQuantity = allocation.optInt("accepted_quantity"),
                            itemRefundAmount = decimalOrZero(allocation, "item_refund_amount"),
                            discountDeduction = decimalOrZero(allocation, "discount_deduction"),
                            reason = allocation.optString("reason")
                        ))
                    }
                }
                add(OwnCustomerRefundApproval(
                    approvalRequestId = id,
                    requestId = row.optString("request_id"),
                    returnId = row.optString("return_id"),
                    collectionId = row.optString("collection_id"),
                    amount = decimalOrZero(row, "amount"),
                    method = row.optString("method"),
                    paymentChannel = row.optString("payment_channel"),
                    reason = row.optString("reason"),
                    requestedBy = row.optString("requested_by"),
                    status = row.optString("status"),
                    approvedBy = row.optString("approved_by").takeIf { it != "null" }.orEmpty(),
                    decisionReason = row.optString("decision_reason"),
                    decidedAt = row.optString("decided_at").takeIf { it != "null" }.orEmpty(),
                    executedRefundId = row.optString("executed_refund_id").takeIf { it != "null" }.orEmpty(),
                    version = row.optLong("version"),
                    createdAt = row.optString("created_at"),
                    itemAllocations = allocations,
                    deliveryRefundAmount = decimalOrZero(row, "delivery_refund_amount"),
                    feeRefundAmount = decimalOrZero(row, "fee_refund_amount"),
                    otherAdjustmentAmount = decimalOrZero(row, "other_adjustment_amount"),
                    allocationReason = row.optString("allocation_reason"),
                    events = events,
                    eventHistoryTruncated = row.optBoolean("event_history_truncated", false),
                    eventTotalCount = row.optInt("event_total_count", events.size)
                ))
            }
        }
    }

    private fun mapCustomerReturnLogistics(payload: JSONObject): List<OwnCustomerReturnLogisticsRequest> {
        val rows = payload.optJSONArray("requests") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("logistics_request_id").trim()
                if (id.isBlank()) continue
                val itemRows = row.optJSONArray("items") ?: JSONArray()
                val items = buildList {
                    for (itemIndex in 0 until itemRows.length()) {
                        val item = itemRows.optJSONObject(itemIndex) ?: continue
                        val orderItemId = item.optString("order_item_id").trim()
                        if (orderItemId.isBlank()) continue
                        add(OwnCustomerReturnLogisticsLine(
                            orderItemId = orderItemId,
                            productId = item.optString("product_id"),
                            productTitle = item.optString("product_title"),
                            quantity = item.optInt("quantity")
                        ))
                    }
                }
                val eventRows = row.optJSONArray("events") ?: JSONArray()
                val events = buildList {
                    for (eventIndex in 0 until eventRows.length()) {
                        val event = eventRows.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("event_id").trim()
                        if (eventId.isBlank()) continue
                        add(OwnCustomerReturnLogisticsEvent(
                            eventId = eventId,
                            eventType = event.optString("event_type"),
                            actorId = event.optString("actor_id"),
                            reason = event.optString("reason"),
                            payload = event.optJSONObject("payload")?.toString().orEmpty(),
                            createdAt = event.optString("created_at")
                        ))
                    }
                }
                add(OwnCustomerReturnLogisticsRequest(
                    logisticsRequestId = id,
                    method = row.optString("method"),
                    status = row.optString("status"),
                    reason = row.optString("reason"),
                    carrierName = row.optString("carrier_name"),
                    trackingReference = row.optString("tracking_reference"),
                    pickupScheduledAt = row.optString("pickup_scheduled_at").takeIf { it != "null" }.orEmpty(),
                    warehouseReceiptReference = row.optString("warehouse_receipt_reference"),
                    linkedReturnId = row.optString("linked_return_id").takeIf { it != "null" }.orEmpty(),
                    version = row.optLong("version"),
                    createdAt = row.optString("created_at"),
                    items = items,
                    events = events,
                    eventHistoryTruncated = row.optBoolean("event_history_truncated", false),
                    eventTotalCount = row.optInt("event_total_count", events.size)
                ))
            }
        }
    }

    private fun mapCustomerReturnEvidence(
        orderId: String,
        rows: JSONArray
    ): Map<String, List<OwnOrderAttachment>> = buildMap {
        for (index in 0 until rows.length()) {
            val row = rows.optJSONObject(index) ?: continue
            val returnId = row.optString("return_id").trim()
            val attachmentId = row.optString("attachment_id").trim()
            if (returnId.isBlank() || attachmentId.isBlank()) continue
            val attachment = OwnOrderAttachment(
                id = attachmentId,
                orderId = orderId,
                fileName = row.optString("file_name"),
                mimeType = row.optString("mime_type"),
                byteSize = row.optLong("byte_size"),
                sha256 = row.optString("sha256"),
                uploadedBy = row.optString("uploaded_by"),
                uploadedAt = row.optString("uploaded_at")
            )
            put(returnId, get(returnId).orEmpty() + attachment)
        }
    }

    private fun mapCustomerReturnSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnCustomerReturnSnapshot {
        val returnRows = payload.optJSONArray("returns") ?: JSONArray()
        val returns = buildList {
            for (index in 0 until returnRows.length()) {
                val row = returnRows.optJSONObject(index) ?: continue
                val returnId = row.optString("return_id").trim()
                if (returnId.isBlank()) continue
                val lineRows = row.optJSONArray("items") ?: JSONArray()
                val lines = buildList {
                    for (lineIndex in 0 until lineRows.length()) {
                        val line = lineRows.optJSONObject(lineIndex) ?: continue
                        val itemId = line.optString("return_item_id").trim()
                        if (itemId.isBlank()) continue
                        val accepted = if (line.has("accepted_quantity") && !line.isNull("accepted_quantity"))
                            line.optInt("accepted_quantity") else null
                        val rejected = if (line.has("rejected_quantity") && !line.isNull("rejected_quantity"))
                            line.optInt("rejected_quantity") else null
                        add(
                            OwnCustomerReturnLine(
                                returnItemId = itemId,
                                orderItemId = line.optString("order_item_id").trim(),
                                productId = line.optString("product_id").trim(),
                                productTitle = line.optString("product_title").trim(),
                                returnedQuantity = line.optInt("returned_quantity", 0).coerceAtLeast(0),
                                acceptedQuantity = accepted,
                                rejectedQuantity = rejected,
                                condition = line.optString("condition").trim(),
                                qcReason = line.optString("qc_reason").trim(),
                                qcAt = line.optString("qc_at").trim()
                            )
                        )
                    }
                }
                add(
                    OwnCustomerReturnReceipt(
                        returnId = returnId,
                        reason = row.optString("reason").trim(),
                        evidenceReference = row.optString("evidence_reference").trim(),
                        createdBy = row.optString("created_by").trim(),
                        createdAt = row.optString("created_at").trim(),
                        items = lines
                    )
                )
            }
        }
        val eventRows = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventRows.length()) {
                val row = eventRows.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnCustomerReturnEvent(
                        eventId = id,
                        returnId = row.optString("return_id").trim(),
                        eventType = row.optString("event_type").trim(),
                        actorId = row.optString("actor_id").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnCustomerReturnSnapshot(fallbackOrderId, returns, events)
    }

    private fun mapRefundEligibility(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderRefundEligibilitySnapshot {
        val collectionRows = payload.optJSONArray("collections") ?: JSONArray()
        val collections = buildList {
            for (index in 0 until collectionRows.length()) {
                val row = collectionRows.optJSONObject(index) ?: continue
                val id = row.optString("collection_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnRefundCollectionEligibility(
                        collectionId = id,
                        amountCollected = decimalOrZero(row, "amount_collected"),
                        method = row.optString("method").trim(),
                        paymentChannel = row.optString("payment_channel").trim(),
                        transactionReference = row.optString("transaction_ref").trim(),
                        receivedAt = row.optString("received_at").trim(),
                        refundedAmount = decimalOrZero(row, "refunded_amount"),
                        refundableBalance = decimalOrZero(row, "refundable_balance")
                    )
                )
            }
        }
        val refundRows = payload.optJSONArray("refunds") ?: JSONArray()
        val refunds = buildList {
            for (index in 0 until refundRows.length()) {
                val row = refundRows.optJSONObject(index) ?: continue
                val id = row.optString("refund_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnCustomerRefundRecord(
                        refundId = id,
                        returnId = row.optString("return_id").trim(),
                        collectionId = row.optString("collection_id").trim(),
                        amount = decimalOrZero(row, "amount"),
                        method = row.optString("method").trim(),
                        paymentChannel = row.optString("payment_channel").trim(),
                        transactionReference = row.optString("transaction_ref").trim(),
                        reason = row.optString("reason").trim(),
                        recordedBy = row.optString("recorded_by").trim(),
                        processedAt = row.optString("processed_at").trim()
                    )
                )
            }
        }
        return OwnOrderRefundEligibilitySnapshot(fallbackOrderId, collections, refunds)
    }

    override suspend fun fetchOwnOrderStockRecovery(
        orderId: String
    ): OwnOrderStockRecoverySnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_stock_recovery",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapStockRecoverySnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun receiveOwnOrderStockRecovery(
        orderId: String,
        request: OwnOrderStockRecoveryRequest
    ): OwnOrderStockRecoverySnapshot {
        require(orderId.isNotBlank() && request.idempotencyKey.isNotBlank())
        require(request.source in setOf("pre_dispatch_recovery", "return_to_origin", "customer_return"))
        require(request.reason.isNotBlank() && request.reason.length <= 2000)
        require(request.evidenceReference.length <= 500)
        require(request.items.isNotEmpty() && request.items.size <= 100)
        val items = JSONArray().apply {
            request.items.forEach { line ->
                put(
                    JSONObject()
                        .put("consumption_link_id", line.consumptionLinkId)
                        .put("received_quantity", line.receivedQuantity)
                        .put("accepted_quantity", line.acceptedQuantity)
                        .put("condition", line.condition)
                        .put("note", line.note)
                        .put("bin_id", line.binId ?: JSONObject.NULL)
                )
            }
        }
        val body = if (request.source == "customer_return") {
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_idempotency_key", request.idempotencyKey)
                .put("p_reason", request.reason.trim())
                .put("p_evidence_reference", request.evidenceReference.trim())
                .put("p_items", items)
        } else {
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_idempotency_key", request.idempotencyKey)
                .put("p_source", request.source)
                .put("p_reason", request.reason.trim())
                .put("p_evidence_reference", request.evidenceReference.trim())
                .put("p_items", items)
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = if (request.source == "customer_return") {
                    "/rest/v1/rpc/admin_receive_own_customer_return_stock_recovery"
                } else "/rest/v1/rpc/admin_receive_own_order_stock_recovery",
                body = body.toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapStockRecoverySnapshot(JSONObject(response.body), orderId)
    }

    private fun mapStockRecoverySnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderStockRecoverySnapshot {
        val consumptionJson = payload.optJSONArray("consumptions") ?: JSONArray()
        val consumptions = buildList {
            for (index in 0 until consumptionJson.length()) {
                val row = consumptionJson.optJSONObject(index) ?: continue
                val id = row.optString("consumption_link_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockConsumptionLink(
                        consumptionLinkId = id,
                        reservationId = row.optString("reservation_id").trim(),
                        orderItemId = row.optString("order_item_id").trim(),
                        productId = row.optString("product_id").trim(),
                        productTitle = row.optString("product_title").trim(),
                        consumedQuantity = row.optInt("consumed_quantity", 0).coerceAtLeast(0),
                        recoveredQuantity = row.optInt("recovered_quantity", 0).coerceAtLeast(0),
                        outstandingQuantity = row.optInt("outstanding_quantity", 0).coerceAtLeast(0),
                        unitCostSnapshot = decimalOrZero(row, "unit_cost_snapshot")
                    )
                )
            }
        }
        val receiptsJson = payload.optJSONArray("receipts") ?: JSONArray()
        val receipts = buildList {
            for (index in 0 until receiptsJson.length()) {
                val row = receiptsJson.optJSONObject(index) ?: continue
                val receiptId = row.optString("receipt_id").trim()
                if (receiptId.isBlank()) continue
                val itemsJson = row.optJSONArray("items") ?: JSONArray()
                val items = buildList {
                    for (itemIndex in 0 until itemsJson.length()) {
                        val item = itemsJson.optJSONObject(itemIndex) ?: continue
                        val linkId = item.optString("consumption_link_id").trim()
                        if (linkId.isBlank()) continue
                        add(
                            OwnOrderStockRecoveryItem(
                                consumptionLinkId = linkId,
                                productId = item.optString("product_id").trim(),
                                outstandingBefore = item.optInt("outstanding_before", 0).coerceAtLeast(0),
                                receivedQuantity = item.optInt("received_quantity", 0).coerceAtLeast(0),
                                acceptedQuantity = item.optInt("accepted_quantity", 0).coerceAtLeast(0),
                                rejectedQuantity = item.optInt("rejected_quantity", 0).coerceAtLeast(0),
                                condition = item.optString("condition").trim(),
                                note = item.optString("note").trim(),
                                inventoryAdjustmentId = item.optString("inventory_adjustment_id").trim(),
                                qcAt = item.optString("qc_at").trim(),
                                binId = item.optString("bin_id").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
                            )
                        )
                    }
                }
                add(
                    OwnOrderStockRecoveryReceipt(
                        receiptId = receiptId,
                        source = row.optString("source").trim(),
                        reason = row.optString("reason").trim(),
                        evidenceReference = row.optString("evidence_reference").trim(),
                        createdBy = row.optString("created_by").trim(),
                        createdAt = row.optString("created_at").trim(),
                        items = items
                    )
                )
            }
        }
        val binMovementJson = payload.optJSONArray("bin_stock_movements") ?: JSONArray()
        val binMovements = buildList {
            for (index in 0 until binMovementJson.length()) {
                val row = binMovementJson.optJSONObject(index) ?: continue
                val eventId = row.optString("event_id").trim()
                if (eventId.isBlank()) continue
                add(OwnOrderBinStockMovement(
                    eventId = eventId,
                    eventType = row.optString("event_type").trim(),
                    productId = row.optString("product_id").trim(),
                    quantity = row.optInt("quantity").coerceAtLeast(0),
                    fromBinId = row.optString("from_bin_id").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    fromBinName = row.optString("from_bin_name").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    fromBinCode = row.optString("from_bin_code").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    fromWarehouseName = row.optString("from_warehouse_name").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    toBinId = row.optString("to_bin_id").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    toBinName = row.optString("to_bin_name").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    toBinCode = row.optString("to_bin_code").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    toWarehouseName = row.optString("to_warehouse_name").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                    reason = row.optString("reason").trim(),
                    createdAt = row.optString("created_at").trim()
                ))
            }
        }
        return OwnOrderStockRecoverySnapshot(fallbackOrderId, consumptions, receipts, binMovements)
    }

    override suspend fun fetchOrderCancellation(orderId: String): OwnOrderCancellationSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_cancellation",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapCancellationSnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun cancelOwnOrder(
        orderId: String,
        expectedStatus: String,
        expectedVersion: Long,
        reason: String
    ): OwnOrderCancellationSnapshot {
        require(orderId.isNotBlank() && expectedStatus.isNotBlank() && expectedVersion >= 0)
        require(reason.isNotBlank() && reason.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_cancel_own_order",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_status", expectedStatus)
                    .put("p_expected_version", expectedVersion)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val cancellation = JSONObject(response.body).optJSONObject("cancellation") ?: JSONObject()
        return mapCancellationSnapshot(cancellation, orderId)
    }

    private fun mapCancellationSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ) = OwnOrderCancellationSnapshot(
        orderId = payload.optString("order_id", fallbackOrderId),
        cancelled = payload.optBoolean("cancelled", false),
        fromStatus = payload.optString("from_status").trim(),
        reason = payload.optString("reason").trim(),
        releasedReservationCount = payload.optInt("released_reservation_count", 0).coerceAtLeast(0),
        expiredReservationCount = payload.optInt("expired_reservation_count", 0).coerceAtLeast(0),
        actorId = payload.optString("actor_id").trim(),
        createdAt = payload.optString("created_at").trim()
    )

    override suspend fun fetchOrderShipment(orderId: String): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_shipment",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val snapshot = mapShipmentSnapshot(JSONObject(response.body), orderId)
        val disclosureResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_shipment_customer_disclosure",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (disclosureResponse.statusCode !in 200..299) throw SupabaseHttpException(disclosureResponse.statusCode)
        val disclosure = JSONObject(disclosureResponse.body)
        val shipment = snapshot.shipment?.copy(
            quotedDeliveryFee = disclosure.optString("quoted_delivery_fee").takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) },
            quotedRemoteAreaSurcharge = disclosure.optString("quoted_remote_area_surcharge").takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) },
            quotedDeliveryTotal = disclosure.optString("quoted_delivery_total").takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) },
            customerConsentChannel = disclosure.optString("customer_consent_channel").takeIf { it != "null" }.orEmpty(),
            customerConsentReference = disclosure.optString("customer_consent_reference").takeIf { it != "null" }.orEmpty(),
            customerConsentedAt = disclosure.optString("customer_consented_at").takeIf { it != "null" }.orEmpty()
        )
        val packageResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_list_own_order_shipment_packages",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (packageResponse.statusCode !in 200..299) throw SupabaseHttpException(packageResponse.statusCode)
        val packageRows = JSONObject(packageResponse.body).optJSONArray("packages") ?: JSONArray()
        val reattemptResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_list_own_package_rto_reattempts",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (reattemptResponse.statusCode !in 200..299) throw SupabaseHttpException(reattemptResponse.statusCode)
        val reattemptPayload = JSONObject(reattemptResponse.body)
        val reattemptRows = reattemptPayload.optJSONArray("reattempts") ?: JSONArray()
        val reattemptHistoryTotalCount = reattemptPayload.optInt("total_count", reattemptRows.length())
        val reattemptHistoryTruncated = reattemptPayload.optBoolean("has_more", false)
        val reattemptsByPackage = buildMap<String, List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnPackageRtoReattempt>> {
            for (index in 0 until reattemptRows.length()) {
                val row = reattemptRows.optJSONObject(index) ?: continue
                val packageId = row.optString("package_id").trim()
                val reattemptId = row.optString("reattempt_id").trim()
                if (packageId.isBlank() || reattemptId.isBlank()) continue
                val attemptRows = row.optJSONArray("attempts") ?: JSONArray()
                val attempts = buildList {
                    for (attemptIndex in 0 until attemptRows.length()) {
                        val attempt = attemptRows.optJSONObject(attemptIndex) ?: continue
                        val attemptId = attempt.optString("attempt_id").trim()
                        if (attemptId.isBlank()) continue
                        add(com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnPackageRtoReattemptAttempt(
                            attemptId = attemptId,
                            attemptNumber = attempt.optInt("attempt_number"),
                            outcome = attempt.optString("outcome"),
                            recipientName = attempt.optString("recipient_name"),
                            receiverPhone = attempt.optString("receiver_phone"),
                            evidenceReference = attempt.optString("evidence_reference"),
                            note = attempt.optString("note"),
                            reason = attempt.optString("reason"),
                            attemptedAt = attempt.optString("attempted_at")
                        ))
                    }
                }
                val trackingEventRows = row.optJSONArray("tracking_events") ?: JSONArray()
                val trackingEvents = buildList {
                    for (eventIndex in 0 until trackingEventRows.length()) {
                        val event = trackingEventRows.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("event_id").trim()
                        if (eventId.isBlank()) continue
                        add(com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentTrackingEvent(
                            eventId = eventId,
                            source = event.optString("source"),
                            providerEventId = event.optString("provider_event_id"),
                            eventType = event.optString("event_type"),
                            eventLocation = event.optString("event_location"),
                            description = event.optString("description"),
                            occurredAt = event.optString("occurred_at"),
                            recordedAt = event.optString("recorded_at"),
                            packageId = row.optString("package_id"),
                            packageReattemptId = reattemptId
                        ))
                    }
                }
                val item = com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnPackageRtoReattempt(
                    reattemptId = reattemptId,
                    manifestId = row.optString("manifest_id"),
                    manifestCode = row.optString("manifest_code"),
                    reattemptNumber = row.optInt("reattempt_number"),
                    trackingReference = row.optString("tracking_reference"),
                    status = row.optString("status"),
                    version = row.optLong("version"),
                    reason = row.optString("reason"),
                    createdAt = row.optString("created_at"),
                    pickupConfirmedAt = row.optString("pickup_confirmed_at").takeIf { it != "null" }.orEmpty(),
                    pickupConfirmationReference = row.optString("pickup_confirmation_reference").takeIf { it != "null" }.orEmpty(),
                    dispatchedAt = row.optString("dispatched_at").takeIf { it != "null" }.orEmpty(),
                    dispatchReference = row.optString("dispatch_reference").takeIf { it != "null" }.orEmpty(),
                    deliveredAt = row.optString("delivered_at").takeIf { it != "null" }.orEmpty(),
                    deliveryProofReference = row.optString("delivery_proof_reference").takeIf { it != "null" }.orEmpty(),
                    receivedBy = row.optString("received_by").takeIf { it != "null" }.orEmpty(),
                    returnedAt = row.optString("returned_at").takeIf { it != "null" }.orEmpty(),
                    attempts = attempts,
                    trackingEvents = trackingEvents,
                    attemptHistoryTruncated = row.optBoolean("attempt_history_truncated", false),
                    trackingHistoryTruncated = row.optBoolean("tracking_history_truncated", false),
                    attemptTotalCount = row.optInt("attempt_total_count", attempts.size),
                    trackingEventTotalCount = row.optInt("tracking_event_total_count", trackingEvents.size)
                )
                put(packageId, get(packageId).orEmpty() + item)
            }
        }
        val packages = buildList {
            for (index in 0 until packageRows.length()) {
                val row = packageRows.optJSONObject(index) ?: continue
                val id = row.optString("package_id").trim()
                if (id.isBlank()) continue
                val attemptsJson = row.optJSONArray("attempts") ?: JSONArray()
                val attempts = buildList {
                    for (attemptIndex in 0 until attemptsJson.length()) {
                        val attempt = attemptsJson.optJSONObject(attemptIndex) ?: continue
                        val attemptId = attempt.optString("attempt_id").trim()
                        if (attemptId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageAttempt(
                                attemptId = attemptId,
                                attemptNumber = attempt.optInt("attempt_number"),
                                outcome = attempt.optString("outcome"),
                                recipientName = attempt.optString("recipient_name"),
                                evidenceReference = attempt.optString("evidence_reference"),
                                note = attempt.optString("note"),
                                reason = attempt.optString("reason"),
                                attemptedAt = attempt.optString("attempted_at")
                            )
                        )
                    }
                }
                val itemsJson = row.optJSONArray("items") ?: JSONArray()
                val packageItems = buildList {
                    for (itemIndex in 0 until itemsJson.length()) {
                        val item = itemsJson.optJSONObject(itemIndex) ?: continue
                        val itemId = item.optString("order_item_id").trim()
                        if (itemId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageItem(
                                orderItemId = itemId,
                                productId = item.optString("product_id"),
                                productTitle = item.optString("product_title"),
                                quantity = item.optInt("quantity"),
                                unitPrice = item.optString("unit_price").takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) }
                            )
                        )
                    }
                }
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackage(
                        packageId = id,
                        packageNumber = row.optInt("package_number"),
                        packageLabel = row.optString("package_label"),
                        trackingReference = row.optString("tracking_reference"),
                        weightGrams = row.optInt("weight_grams").takeIf { !row.isNull("weight_grams") },
                        lengthMm = row.optInt("length_mm").takeIf { !row.isNull("length_mm") },
                        widthMm = row.optInt("width_mm").takeIf { !row.isNull("width_mm") },
                        heightMm = row.optInt("height_mm").takeIf { !row.isNull("height_mm") },
                        status = row.optString("status"),
                        version = row.optLong("version"),
                        deliveredAt = row.optString("delivered_at").takeIf { it != "null" }.orEmpty(),
                        deliveryProofReference = row.optString("delivery_proof_reference"),
                        receivedBy = row.optString("received_by"),
                        returnedAt = row.optString("returned_at").takeIf { it != "null" }.orEmpty(),
                        effectiveStatus = row.optString("effective_status").takeIf { it.isNotBlank() && it != "null" }
                            ?: row.optString("status"),
                        effectiveTrackingReference = row.optString("effective_tracking_reference")
                            .takeIf { it.isNotBlank() && it != "null" } ?: row.optString("tracking_reference"),
                        effectiveDeliveredAt = row.optString("effective_delivered_at")
                            .takeIf { it.isNotBlank() && it != "null" }
                            ?: row.optString("delivered_at").takeIf { it != "null" }.orEmpty(),
                        effectiveDeliveryProofReference = row.optString("effective_delivery_proof_reference")
                            .takeIf { it.isNotBlank() && it != "null" } ?: row.optString("delivery_proof_reference"),
                        effectiveReceivedBy = row.optString("effective_received_by")
                            .takeIf { it.isNotBlank() && it != "null" } ?: row.optString("received_by"),
                        effectiveReturnedAt = row.optString("effective_returned_at")
                            .takeIf { it.isNotBlank() && it != "null" }
                            ?: row.optString("returned_at").takeIf { it != "null" }.orEmpty(),
                        effectiveReattemptId = row.optString("effective_reattempt_id")
                            .takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                        attempts = attempts,
                        items = packageItems,
                        rtoReturnId = row.optString("rto_return_id").takeIf { it != "null" }.orEmpty(),
                        reattempts = reattemptsByPackage[id].orEmpty()
                    )
                )
            }
        }
        val trackingResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_list_own_order_shipment_tracking_events",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (trackingResponse.statusCode !in 200..299) throw SupabaseHttpException(trackingResponse.statusCode)
        val trackingRows = JSONObject(trackingResponse.body).optJSONArray("events") ?: JSONArray()
        val packageTrackingEvents = buildList {
            for (index in 0 until trackingRows.length()) {
                val row = trackingRows.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentTrackingEvent(
                        eventId = id,
                        source = row.optString("source"),
                        providerEventId = row.optString("provider_event_id"),
                        eventType = row.optString("event_type"),
                        eventLocation = row.optString("event_location"),
                        description = row.optString("description"),
                        occurredAt = row.optString("occurred_at"),
                        recordedAt = row.optString("recorded_at"),
                        packageId = row.optString("package_id").takeIf { it != "null" }.orEmpty(),
                        packageNumber = row.optInt("package_number").takeIf { !row.isNull("package_number") },
                        packageLabel = row.optString("package_label").takeIf { it != "null" }.orEmpty(),
                        packageReattemptId = row.optString("package_reattempt_id").takeIf { it != "null" }.orEmpty()
                    )
                )
            }
        }
        return snapshot.copy(
            shipment = shipment,
            packages = packages,
            trackingEvents = packageTrackingEvents,
            reattemptHistoryTruncated = reattemptHistoryTruncated,
            reattemptHistoryTotalCount = reattemptHistoryTotalCount
        )
    }

    override suspend fun saveOrderShipment(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        draft: OwnOrderShipmentDraft
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedLifecycleVersion >= 0 && expectedShipmentVersion >= 0)
        require(draft.carrierType in setOf("manual", "courier"))
        require(draft.carrierName.trim().length in 1..120)
        require(draft.carrierContact.length <= 80 && draft.trackingReference.length <= 160)
        require(draft.trackingUrl.length <= 500 && draft.dispatchNote.length <= 2000)
        require(if (draft.carrierType == "courier") draft.customerConsentChannel in setOf("phone", "sms", "whatsapp", "in_person", "other") && draft.customerConsentReference.trim().length in 1..200 else draft.customerConsentChannel.isBlank() && draft.customerConsentReference.isBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_save_own_order_shipment_with_customer_consent",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_carrier_type", draft.carrierType)
                    .put("p_courier_id", draft.courierId ?: JSONObject.NULL)
                    .put("p_coverage_id", draft.courierCoverageId ?: JSONObject.NULL)
                    .put("p_carrier_name", draft.carrierName.trim())
                    .put("p_carrier_contact", draft.carrierContact.trim())
                    .put("p_tracking_reference", draft.trackingReference.trim())
                    .put("p_tracking_url", draft.trackingUrl.trim())
                    .put("p_dispatch_note", draft.dispatchNote.trim())
                    .put("p_customer_consent_channel", draft.customerConsentChannel)
                    .put("p_customer_consent_reference", draft.customerConsentReference.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun createOwnPackageRtoReturn(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        reason: String,
        evidenceReference: String
    ): String {
        require(orderId.isNotBlank() && packageId.isNotBlank() && expectedPackageVersion > 0L)
        require(reason.trim().length in 3..2000 && evidenceReference.trim().length in 1..500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_package_rto_return",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_reason", reason.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return JSONObject(response.body).optString("return_id")
    }

    override suspend fun createOwnPackageRtoReattempt(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        trackingReference: String,
        routeCode: String,
        pickupScheduledAt: String,
        notes: String,
        reason: String
    ): String {
        require(orderId.isNotBlank() && packageId.isNotBlank() && expectedPackageVersion > 0L)
        require(trackingReference.trim().length in 1..160 && routeCode.trim().length in 1..120)
        require(pickupScheduledAt.isNotBlank() && notes.length <= 2000 && reason.trim().length in 3..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_package_rto_reattempt",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_tracking_reference", trackingReference.trim())
                    .put("p_route_code", routeCode.trim())
                    .put("p_pickup_scheduled_at", pickupScheduledAt.trim())
                    .put("p_notes", notes.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return JSONObject(response.body).optString("reattempt_id")
    }

    override suspend fun recordOwnPackageRtoReattemptTrackingEvent(
        orderId: String,
        reattemptId: String,
        expectedVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String,
        occurredAt: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && reattemptId.isNotBlank() && expectedVersion > 0L)
        require(eventType in setOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit", "out_for_delivery",
            "delivery_failed", "delivery_exception", "delivered", "returned_to_origin", "other"
        ))
        require(eventLocation.length <= 180 && description.trim().length in 1..2000 && occurredAt.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_reattempt_tracking_event",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_reattempt_id", reattemptId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_event_type", eventType)
                    .put("p_event_location", eventLocation.trim())
                    .put("p_description", description.trim())
                    .put("p_occurred_at", occurredAt.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun dispatchOwnPackageRtoReattempt(
        orderId: String,
        reattemptId: String,
        expectedVersion: Long,
        dispatchReference: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && reattemptId.isNotBlank() && expectedVersion > 0L)
        require(dispatchReference.trim().length in 1..200 && reason.trim().length in 3..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_dispatch_own_package_rto_reattempt",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_reattempt_id", reattemptId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_dispatch_reference", dispatchReference.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnPackageRtoReattemptAttempt(
        orderId: String,
        reattemptId: String,
        expectedVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && reattemptId.isNotBlank() && expectedVersion > 0L)
        require(outcome in setOf("delivered", "failed", "recipient_unavailable", "address_issue", "refused", "return_to_origin"))
        require(recipientName.length <= 160 && receiverPhone.length <= 80 && evidenceReference.length <= 500)
        require(note.length <= 2000 && reason.trim().length in 1..2000)
        require(outcome != "delivered" || recipientName.isNotBlank() && evidenceReference.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_rto_reattempt_attempt",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_reattempt_id", reattemptId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_outcome", outcome)
                    .put("p_recipient_name", recipientName.trim())
                    .put("p_receiver_phone", receiverPhone.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_note", note.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun setOwnOrderPackageContents(
        orderId: String,
        expectedShipmentVersion: Long,
        packageId: String,
        items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageContentDraft>,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() && expectedShipmentVersion > 0L)
        require(items.isNotEmpty() && items.size <= 50 && reason.trim().length in 3..2000)
        require(items.all { it.orderItemId.isNotBlank() && it.quantity > 0 } &&
            items.map { it.orderItemId }.distinct().size == items.size)
        val rows = JSONArray()
        items.forEach { rows.put(JSONObject().put("order_item_id", it.orderItemId).put("quantity", it.quantity)) }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_set_own_order_package_contents",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_package_id", packageId)
                    .put("p_items", rows)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnPackageDeliveryAttempt(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        packageId: String,
        expectedPackageVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() &&
            expectedLifecycleVersion > 0L && expectedShipmentVersion > 0L && expectedPackageVersion > 0L)
        require(outcome in setOf("delivered", "failed", "recipient_unavailable", "address_issue", "refused", "return_to_origin"))
        require(recipientName.trim().length <= 150 && receiverPhone.trim().length <= 32 &&
            evidenceReference.trim().length <= 500 && note.trim().length <= 2000 && reason.trim().length in 1..2000)
        require(outcome != "delivered" || (recipientName.trim().isNotBlank() && evidenceReference.trim().isNotBlank()))
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_delivery_attempt",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_outcome", outcome)
                    .put("p_recipient_name", recipientName.trim())
                    .put("p_receiver_phone", receiverPhone.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_note", note.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnPackageTrackingEvent(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String,
        occurredAt: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() && expectedPackageVersion > 0L)
        require(eventType in setOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit", "out_for_delivery",
            "delivery_failed", "delivery_exception", "delivered", "returned_to_origin", "other"
        ))
        require(eventLocation.trim().length <= 180 && description.trim().length in 1..2000 && occurredAt.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_tracking_event",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_event_type", eventType)
                    .put("p_event_location", eventLocation.trim())
                    .put("p_description", description.trim())
                    .put("p_occurred_at", occurredAt)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun addOwnShipmentPackages(
        orderId: String,
        expectedShipmentVersion: Long,
        packages: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft>,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedShipmentVersion > 0L)
        require(packages.isNotEmpty() && packages.size <= 19 && reason.trim().length in 3..2000)
        require(packages.all {
            it.packageLabel.trim().length in 1..120 && it.trackingReference.trim().length <= 160 &&
                listOfNotNull(it.weightGrams,it.lengthMm,it.widthMm,it.heightMm).all { value -> value > 0 }
        })
        val rows = JSONArray()
        packages.forEach { item ->
            rows.put(
                JSONObject()
                    .put("package_label", item.packageLabel.trim())
                    .put("tracking_reference", item.trackingReference.trim())
                    .put("weight_grams", item.weightGrams ?: JSONObject.NULL)
                    .put("length_mm", item.lengthMm ?: JSONObject.NULL)
                    .put("width_mm", item.widthMm ?: JSONObject.NULL)
                    .put("height_mm", item.heightMm ?: JSONObject.NULL)
            )
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_add_own_order_shipment_packages",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_packages", rows)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnShipmentTrackingEvent(
        orderId: String,
        expectedShipmentVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedShipmentVersion > 0L)
        require(eventType in setOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit", "out_for_delivery",
            "delivery_failed", "delivery_exception", "delivered", "returned_to_origin", "other"
        ))
        require(eventLocation.length <= 180 && description.trim().length in 1..2000)
        val occurredAt = java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US
        ).format(java.util.Date())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_shipment_tracking_event",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_event_type", eventType)
                    .put("p_event_location", eventLocation.trim())
                    .put("p_description", description.trim())
                    .put("p_occurred_at", occurredAt)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun updateOwnOrderDeliveryDestination(
        orderId: String,
        expectedVersion: Long,
        district: String,
        area: String,
        postalCode: String,
        reason: String
    ): OwnOrderDetail {
        require(orderId.isNotBlank() && expectedVersion > 0L)
        require(district.trim().length in 2..100 && area.trim().length <= 120 &&
            postalCode.trim().length <= 20 && reason.trim().length in 3..1000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_update_own_order_delivery_destination",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_destination_version", expectedVersion)
                    .put("p_delivery_district", district.trim())
                    .put("p_delivery_area", area.trim())
                    .put("p_delivery_postal_code", postalCode.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderDetail(orderId)
    }

    override suspend fun createOwnCourierClaim(
        orderId: String,
        shipmentId: String,
        claimType: String,
        requestedAmount: BigDecimal,
        currencyCode: String,
        reason: String,
        evidenceAttachmentIds: List<String>
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && shipmentId.isNotBlank())
        require(claimType in setOf("lost_parcel", "damaged_parcel"))
        require(requestedAmount > BigDecimal.ZERO && requestedAmount.scale() <= 2)
        require(currencyCode.matches(Regex("^[A-Z]{3}$")))
        require(reason.trim().length in 3..2000 && evidenceAttachmentIds.size in 1..10)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_courier_claim",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_shipment_id", shipmentId)
                    .put("p_claim_type", claimType)
                    .put("p_requested_amount", requestedAmount.toPlainString())
                    .put("p_currency_code", currencyCode)
                    .put("p_reason", reason.trim())
                    .put("p_evidence_attachment_ids", JSONArray(evidenceAttachmentIds))
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun transitionOwnCourierClaim(
        orderId: String,
        claimId: String,
        expectedVersion: Long,
        targetStatus: String,
        approvedAmount: BigDecimal?,
        decisionNote: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && claimId.isNotBlank() && expectedVersion > 0L)
        require(targetStatus in setOf("under_review", "approved", "rejected"))
        require(decisionNote.trim().length in 3..2000)
        require(if (targetStatus == "approved") approvedAmount != null && approvedAmount > BigDecimal.ZERO &&
            approvedAmount.scale() <= 2 else approvedAmount == null)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_own_courier_claim",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_claim_id", claimId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_target_status", targetStatus)
                    .put("p_approved_amount", approvedAmount?.toPlainString() ?: JSONObject.NULL)
                    .put("p_decision_note", decisionNote.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnCourierClaimRecovery(
        orderId: String,
        claimId: String,
        expectedVersion: Long,
        recoveredAmount: BigDecimal,
        reference: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && claimId.isNotBlank() && expectedVersion > 0L)
        require(recoveredAmount > BigDecimal.ZERO && recoveredAmount.scale() <= 2)
        require(reference.trim().length in 1..200 && reason.trim().length in 3..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_courier_claim_recovery",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_claim_id", claimId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_recovered_amount", recoveredAmount.toPlainString())
                    .put("p_reference", reference.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordDeliveryAttempt(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedLifecycleVersion >= 0 && expectedShipmentVersion >= 1)
        require(outcome in setOf(
            "delivered", "failed", "recipient_unavailable",
            "address_issue", "refused", "return_to_origin"
        ))
        require(reason.isNotBlank() && reason.length <= 2000)
        require(recipientName.length <= 150 && receiverPhone.length <= 32)
        require(evidenceReference.length <= 500 && note.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_delivery_attempt_with_attachment",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_outcome", outcome)
                    .put("p_recipient_name", recipientName.trim())
                    .put("p_receiver_phone", receiverPhone.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_attachment_id", runCatching { java.util.UUID.fromString(evidenceReference.trim().removePrefix("attachment:")).toString() }.getOrNull() ?: JSONObject.NULL)
                    .put("p_note", note.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val snapshot = JSONObject(response.body).optJSONObject("shipment_snapshot") ?: JSONObject()
        return mapShipmentSnapshot(snapshot, orderId)
    }

    override suspend fun dispatchOwnOrderShipment(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        reason: String,
        evidenceReference: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedLifecycleVersion >= 0 && expectedShipmentVersion >= 1)
        require(reason.isNotBlank() && reason.length <= 2000 && evidenceReference.length <= 500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_dispatch_own_order_shipment",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_dispatch_reason", reason.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapShipmentSnapshot(JSONObject(response.body), orderId)
    }

    private fun mapShipmentSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderShipmentSnapshot {
        val row = payload.optJSONObject("shipment")
        val shipment = row?.let {
            val id = it.optString("shipment_id").trim()
            if (id.isBlank()) null else OwnOrderShipment(
                shipmentId = id,
                orderId = it.optString("order_id", fallbackOrderId),
                carrierType = it.optString("carrier_type").trim(),
                carrierName = it.optString("carrier_name").trim(),
                carrierContact = it.optString("carrier_contact").trim(),
                trackingReference = it.optString("tracking_reference").trim(),
                trackingUrl = it.optString("tracking_url").trim(),
                dispatchNote = it.optString("dispatch_note").trim(),
                dispatchEvidenceReference = it.optString("dispatch_evidence_reference").trim(),
                status = it.optString("status").trim(),
                version = it.optLong("version", 0L).coerceAtLeast(0L),
                dispatchedAt = it.optString("dispatched_at").trim(),
                deliveredAt = it.optString("delivered_at").trim(),
                deliveryProofReference = it.optString("delivery_proof_reference").trim(),
                receivedBy = it.optString("received_by").trim(),
                deliveryProofAttachmentId = it.optString("delivery_proof_attachment_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierId = it.optString("courier_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierCoverageId = it.optString("courier_coverage_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierSnapshot = it.optJSONObject("courier_snapshot")?.toString().orEmpty(),
                courierCoverageSnapshot = it.optJSONObject("courier_coverage_snapshot")?.toString().orEmpty()
            )
        }
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val event = eventsJson.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderShipmentEvent(
                        eventId = id,
                        eventType = event.optString("event_type").trim(),
                        actorId = event.optString("actor_id").trim(),
                        reason = event.optString("reason").trim(),
                        createdAt = event.optString("created_at").trim()
                    )
                )
            }
        }
        val attemptsJson = payload.optJSONArray("attempts") ?: JSONArray()
        val attempts = buildList {
            for (index in 0 until attemptsJson.length()) {
                val attempt = attemptsJson.optJSONObject(index) ?: continue
                val id = attempt.optString("attempt_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderDeliveryAttempt(
                        attemptId = id,
                        attemptNumber = attempt.optInt("attempt_number", 0).coerceAtLeast(0),
                        outcome = attempt.optString("outcome").trim(),
                        recipientName = attempt.optString("recipient_name").trim(),
                        receiverPhone = attempt.optString("receiver_phone").trim(),
                        evidenceReference = attempt.optString("evidence_reference").trim(),
                        note = attempt.optString("note").trim(),
                        reason = attempt.optString("reason").trim(),
                        actorId = attempt.optString("actor_id").trim(),
                        attemptedAt = attempt.optString("attempted_at").trim(),
                        evidenceAttachmentId = attempt.optString("evidence_attachment_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty()
                    )
                )
            }
        }
        val trackingJson = payload.optJSONArray("tracking_events") ?: JSONArray()
        val trackingEvents = buildList {
            for (index in 0 until trackingJson.length()) {
                val event = trackingJson.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentTrackingEvent(
                        eventId = id,
                        source = event.optString("source").trim(),
                        providerEventId = event.optString("provider_event_id").trim(),
                        eventType = event.optString("event_type").trim(),
                        eventLocation = event.optString("event_location").trim(),
                        description = event.optString("description").trim(),
                        occurredAt = event.optString("occurred_at").trim(),
                        recordedAt = event.optString("recorded_at").trim()
                    )
                )
            }
        }
        val claimsJson = payload.optJSONArray("courier_claims") ?: JSONArray()
        val claims = buildList {
            for (index in 0 until claimsJson.length()) {
                val item = claimsJson.optJSONObject(index) ?: continue
                val row = item.optJSONObject("claim") ?: continue
                val claimId = row.optString("id").trim()
                if (claimId.isBlank()) continue
                val evidenceJson = item.optJSONArray("evidence") ?: JSONArray()
                val evidence = buildList {
                    for (evidenceIndex in 0 until evidenceJson.length()) {
                        val evidenceRow = evidenceJson.optJSONObject(evidenceIndex) ?: continue
                        val attachmentId = evidenceRow.optString("attachment_id").trim()
                        if (attachmentId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaimEvidence(
                                attachmentId = attachmentId,
                                fileName = evidenceRow.optString("file_name"),
                                mimeType = evidenceRow.optString("mime_type"),
                                byteSize = evidenceRow.optLong("byte_size"),
                                sha256 = evidenceRow.optString("sha256"),
                                uploadedAt = evidenceRow.optString("uploaded_at")
                            )
                        )
                    }
                }
                val claimEventsJson = item.optJSONArray("events") ?: JSONArray()
                val claimEvents = buildList {
                    for (eventIndex in 0 until claimEventsJson.length()) {
                        val event = claimEventsJson.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("event_id").trim()
                        if (eventId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaimEvent(
                                eventId = eventId,
                                eventType = event.optString("event_type"),
                                reason = event.optString("reason"),
                                actorId = event.optString("actor_id"),
                                createdAt = event.optString("created_at")
                            )
                        )
                    }
                }
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim(
                        id = claimId,
                        claimCode = row.optString("claim_code"),
                        orderId = row.optString("order_id"),
                        shipmentId = row.optString("shipment_id"),
                        courierId = row.optString("courier_id"),
                        claimType = row.optString("claim_type"),
                        status = row.optString("status"),
                        requestedAmount = BigDecimal(row.optString("requested_amount", "0")),
                        approvedAmount = row.optString("approved_amount").takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) },
                        recoveredAmount = BigDecimal(row.optString("recovered_amount", "0")),
                        currencyCode = row.optString("currency_code"),
                        reason = row.optString("reason"),
                        decisionNote = row.optString("decision_note"),
                        version = row.optLong("version"),
                        submittedAt = row.optString("submitted_at"),
                        updatedAt = row.optString("updated_at"),
                        evidence = evidence,
                        events = claimEvents
                    )
                )
            }
        }
        return OwnOrderShipmentSnapshot(fallbackOrderId, shipment, events, attempts, trackingEvents, claims)
    }

    override suspend fun fetchOrderFulfilment(orderId: String): OwnOrderFulfilmentSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_fulfilment",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapFulfilmentSnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun startOrderPicking(orderId: String): OwnOrderFulfilmentSnapshot =
        executeFulfilmentRpc(
            "/rest/v1/rpc/admin_start_own_order_picking",
            JSONObject().put("p_order_id", orderId),
            orderId
        )

    override suspend fun updatePickedQuantity(
        orderId: String,
        orderItemId: String,
        quantity: Int,
        expectedVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(quantity >= 0 && expectedVersion >= 0 && reason.length <= 2000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_update_own_order_picked_quantity",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_order_item_id", orderItemId)
                .put("p_picked_quantity", quantity)
                .put("p_expected_version", expectedVersion)
                .put("p_reason", reason.trim()),
            orderId
        )
    }

    override suspend fun updatePackCheck(
        orderId: String,
        checkKey: String,
        checked: Boolean,
        expectedVersion: Long,
        note: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedVersion >= 0 && note.length <= 1000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_update_own_order_pack_check",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_check_key", checkKey)
                .put("p_checked", checked)
                .put("p_expected_version", expectedVersion)
                .put("p_note", note.trim()),
            orderId
        )
    }

    override suspend fun recordOrderQc(
        orderId: String,
        passed: Boolean,
        expectedVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedVersion >= 0 && reason.isNotBlank() && reason.length <= 2000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_record_own_order_qc",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_passed", passed)
                .put("p_expected_version", expectedVersion)
                .put("p_reason", reason.trim()),
            orderId
        )
    }

    override suspend fun completeOrderPacking(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedFulfilmentVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedLifecycleVersion >= 0 && expectedFulfilmentVersion >= 0)
        require(reason.isNotBlank() && reason.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_complete_own_order_packing",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_fulfilment_version", expectedFulfilmentVersion)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body).optJSONObject("fulfilment") ?: JSONObject()
        return mapFulfilmentSnapshot(payload, orderId)
    }

    private suspend fun executeFulfilmentRpc(
        path: String,
        body: JSONObject,
        orderId: String
    ): OwnOrderFulfilmentSnapshot {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = path, body = body.toString())
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapFulfilmentSnapshot(JSONObject(response.body), orderId)
    }

    private fun mapFulfilmentSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderFulfilmentSnapshot {
        val itemsJson = payload.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (index in 0 until itemsJson.length()) {
                val row = itemsJson.optJSONObject(index) ?: continue
                val itemId = row.optString("order_item_id").trim()
                if (itemId.isBlank()) continue
                add(
                    OwnOrderFulfilmentItem(
                        orderItemId = itemId,
                        productId = row.optString("product_id").trim(),
                        productTitle = row.optString("product_title").trim(),
                        expectedQuantity = row.optInt("expected_quantity", 0).coerceAtLeast(0),
                        pickedQuantity = row.optInt("picked_quantity", 0).coerceAtLeast(0),
                        qcStatus = row.optString("qc_status").trim(),
                        qcNote = row.optString("qc_note").trim(),
                        pickedAt = row.optString("picked_at").trim(),
                        qcAt = row.optString("qc_at").trim()
                    )
                )
            }
        }
        val checksJson = payload.optJSONArray("checks") ?: JSONArray()
        val checks = buildList {
            for (index in 0 until checksJson.length()) {
                val row = checksJson.optJSONObject(index) ?: continue
                val key = row.optString("check_key").trim()
                if (key.isBlank()) continue
                add(
                    OwnOrderPackCheck(
                        checkKey = key,
                        label = row.optString("label").trim(),
                        required = row.optBoolean("required", true),
                        checked = row.optBoolean("checked", false),
                        note = row.optString("note").trim(),
                        checkedAt = row.optString("checked_at").trim()
                    )
                )
            }
        }
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val row = eventsJson.optJSONObject(index) ?: continue
                val eventId = row.optString("event_id").trim()
                if (eventId.isBlank()) continue
                add(
                    OwnOrderFulfilmentEvent(
                        eventId = eventId,
                        eventType = row.optString("event_type").trim(),
                        orderItemId = row.optString("order_item_id").trim(),
                        checkKey = row.optString("check_key").trim(),
                        actorId = row.optString("actor_id").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnOrderFulfilmentSnapshot(
            orderId = payload.optString("order_id", fallbackOrderId),
            phase = payload.optString("phase", "not_started").trim(),
            version = payload.optLong("version", 0L).coerceAtLeast(0L),
            items = items,
            checks = checks,
            events = events
        )
    }

    private fun decimalOrZero(row: JSONObject, key: String): BigDecimal {
        val value = row.opt(key)
        return if (value == null || value == JSONObject.NULL) BigDecimal.ZERO
        else runCatching { BigDecimal(value.toString()) }.getOrDefault(BigDecimal.ZERO)
    }

    override suspend fun fetchOrderLifecycle(orderId: String): OwnOrderLifecycleSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_lifecycle",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapLifecycleSnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun transitionOrderStatus(
        orderId: String,
        expectedStatus: String,
        expectedVersion: Long,
        nextStatus: String,
        reason: String
    ): OwnOrderLifecycleSnapshot {
        require(orderId.isNotBlank() && expectedStatus.isNotBlank() && nextStatus.isNotBlank()) {
            "অর্ডার ও status নির্বাচন করুন।"
        }
        require(expectedVersion >= 0) { "Lifecycle version invalid." }
        require(reason.isNotBlank() && reason.length <= 2000) { "Status পরিবর্তনের কারণ লিখুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_own_order_status",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_status", expectedStatus)
                    .put("p_expected_version", expectedVersion)
                    .put("p_next_status", nextStatus)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderLifecycle(orderId)
    }

    private fun mapLifecycleSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderLifecycleSnapshot {
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val row = eventsJson.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderLifecycleEvent(
                        eventId = id,
                        fromStatus = row.optString("from_status").trim(),
                        toStatus = row.optString("to_status").trim(),
                        eventType = row.optString("event_type").trim(),
                        version = row.optLong("version", 0L).coerceAtLeast(0L),
                        reason = row.optString("reason").trim(),
                        actorId = row.optString("actor_id").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnOrderLifecycleSnapshot(
            orderId = payload.optString("order_id", fallbackOrderId),
            status = payload.optString("status").trim(),
            version = payload.optLong("version", 0L).coerceAtLeast(0L),
            canTransition = payload.optBoolean("can_transition", false),
            events = events
        )
    }

    override suspend fun fetchOrderStockSnapshot(orderId: String): OwnOrderStockSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_stock_reservations",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        return OwnOrderStockSnapshot(
            orderId = payload.optString("order_id", orderId),
            reservations = mapReservations(payload.optJSONArray("reservations")),
            events = mapReservationEvents(payload.optJSONArray("events")),
            stock = mapStockAvailability(payload.optJSONArray("stock_projection"))
            binReleaseEvents = mapBinReleaseEvents(payload.optJSONArray("bin_release_events"))
        )
    }

    private fun mapReservations(rows: JSONArray?): List<OwnOrderStockReservation> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("reservation_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockReservation(
                        reservationId = id,
                        orderItemId = row.optString("order_item_id").trim(),
                        productId = row.optString("product_id").trim(),
                        productTitle = row.optString("product_title").trim(),
                        quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                        status = row.optString("status").trim(),
                        expiresAt = row.optString("expires_at").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
    }

    private fun mapReservationEvents(rows: JSONArray?): List<OwnOrderStockEvent> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockEvent(
                        eventId = id,
                        reservationId = row.optString("reservation_id").trim(),
                        eventType = row.optString("event_type").trim(),
                        quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                        actorId = row.optString("actor_id").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
    }

    private fun mapBinReleaseEvents(rows: JSONArray?): List<OwnOrderBinReleaseEvent> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                val productId = row.optString("product_id").trim()
                if (id.isBlank() || productId.isBlank()) continue
                add(OwnOrderBinReleaseEvent(
                    eventId = id,
                    productId = productId,
                    binId = row.optString("bin_id").trim(),
                    quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                    balanceBefore = row.optInt("balance_before", 0).coerceAtLeast(0),
                    balanceAfter = row.optInt("balance_after", 0).coerceAtLeast(0),
                    reason = row.optString("reason").trim(),
                    createdAt = row.optString("created_at").trim()
                ))
            }
        }
    }

    private fun mapStockAvailability(rows: JSONArray?): List<OwnOrderStockAvailability> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("product_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockAvailability(
                        productId = id,
                        productTitle = row.optString("product_title").trim(),
                        onHand = row.optInt("on_hand", 0).coerceAtLeast(0),
                        reserved = row.optInt("reserved", 0).coerceAtLeast(0),
                        available = row.optInt("available", 0).coerceAtLeast(0)
                    )
                )
            }
        }
    }

    override suspend fun reserveOrderStock(
        orderId: String,
        ttlMinutes: Int
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        require(ttlMinutes in 5..1440) { "Reservation TTL ৫ মিনিট থেকে ২৪ ঘণ্টার মধ্যে হতে হবে।" }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_reserve_own_order_stock",
            body = JSONObject().put("p_order_id", orderId).put("p_ttl_minutes", ttlMinutes)
        )
    }

    override suspend fun releaseOrderStock(
        orderId: String,
        reason: String
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        require(reason.isNotBlank() && reason.length <= 2000) { "রিলিজের কারণ লিখুন।" }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_release_own_order_stock",
            body = JSONObject().put("p_order_id", orderId).put("p_reason", reason.trim())
        )
    }

    override suspend fun consumeOrderStock(
        orderId: String,
        assignments: List<OwnOrderBinAssignment>
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank() && assignments.isNotEmpty())
        val rows = JSONArray()
        assignments.forEach { assignment ->
            require(assignment.productId.isNotBlank() && assignment.quantity > 0)
            require(UUID.fromString(assignment.binId).toString() == assignment.binId.lowercase())
            rows.put(JSONObject()
                .put("product_id", assignment.productId)
                .put("bin_id", assignment.binId)
                .put("quantity", assignment.quantity))
        }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_consume_own_order_stock_with_bins",
            body = JSONObject().put("p_order_id", orderId).put("p_bin_assignments", rows)
        )
    }

    private suspend fun executeStockOperation(
        path: String,
        body: JSONObject
    ): OwnOrderStockOperationResult {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = path,
                body = body.toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val status = payload.optString("status").trim().ifBlank {
            if (path.endsWith("release_own_order_stock")) "released" else "completed"
        }
        val affected = when {
            payload.has("reservation_count") -> payload.optInt("reservation_count", 0)
            payload.has("released_count") -> payload.optInt("released_count", 0)
            payload.has("product_count") -> payload.optInt("product_count", 0)
            else -> 0
        }
        return OwnOrderStockOperationResult(
            status = status,
            affectedCount = affected,
            message = when (status) {
                "already_reserved" -> "এই অর্ডারের সক্রিয় reservation আগে থেকেই আছে।"
                "reserved" -> "স্টক reservation তৈরি হয়েছে।"
                "released" -> "${affected}টি reservation release হয়েছে।"
                "consumed" -> "${affected}টি পণ্যের reserved stock inventory থেকে কাটা হয়েছে।"
                else -> "Own Business stock operation সম্পন্ন হয়েছে।"
            }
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
        const val SEARCH_ORDERS_RPC = "/rest/v1/rpc/admin_search_own_orders?select=*"
        const val ORDER_OPERATIONS_RPC = "/rest/v1/rpc/admin_get_own_order_operations"
        const val UPDATE_ORDER_OPERATIONS_RPC = "/rest/v1/rpc/admin_update_own_order_operations"
        const val ADD_ORDER_INTERNAL_NOTE_RPC = "/rest/v1/rpc/admin_add_own_order_internal_note"
        const val ORDER_SLA_RPC = "/rest/v1/rpc/admin_get_own_order_sla"
        const val SET_ORDER_SLA_RPC = "/rest/v1/rpc/admin_set_own_order_sla"
        const val ESCALATE_ORDER_SLA_RPC = "/rest/v1/rpc/admin_escalate_own_order_sla"
        const val RESOLVE_ORDER_SLA_RPC = "/rest/v1/rpc/admin_resolve_own_order_sla"
        const val ORDER_SLA_QUEUE_RPC = "/rest/v1/rpc/admin_get_own_order_sla_queue"
        const val PREVIEW_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_preview_own_order_bulk_operation"
        const val APPLY_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_apply_own_order_bulk_operation"
        const val GET_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_get_own_order_bulk_operation"
        const val LIST_ORDER_BULK_OPERATION_HISTORY_RPC = "/rest/v1/rpc/admin_list_own_order_bulk_operations"
        const val EXPORT_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_export_own_order_bulk_operation"
        const val DELIVERY_EXCEPTION_QUEUE_RPC = "/rest/v1/rpc/admin_list_own_delivery_exceptions"
        const val PREPARE_ORDER_ATTACHMENT_RPC = "/rest/v1/rpc/admin_prepare_own_order_attachment"
        const val COMPLETE_ORDER_ATTACHMENT_RPC = "/rest/v1/rpc/admin_complete_own_order_attachment"
        const val LIST_ORDER_ATTACHMENTS_RPC = "/rest/v1/rpc/admin_list_own_order_attachments"
        const val GET_ORDER_ATTACHMENT_DOWNLOAD_RPC = "/rest/v1/rpc/admin_get_own_order_attachment_download"
        const val RECORD_ORDER_ATTACHMENT_DOWNLOAD_RPC = "/rest/v1/rpc/admin_record_own_order_attachment_download"
        const val EXPORT_OWN_ORDERS_RPC = "/rest/v1/rpc/admin_export_own_orders"
        const val SEARCH_ORDERS_V2_RPC = "/rest/v1/rpc/admin_search_own_orders_v2?select=*"
        const val LIST_OWN_ORDER_SAVED_VIEWS_RPC = "/rest/v1/rpc/admin_list_own_order_saved_views"
        const val SAVE_OWN_ORDER_SAVED_VIEW_RPC = "/rest/v1/rpc/admin_save_own_order_saved_view"
        const val DELETE_OWN_ORDER_SAVED_VIEW_RPC = "/rest/v1/rpc/admin_delete_own_order_saved_view"
        const val PAGE_SIZE = 500
    }
}
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        packageId: String,
        expectedPackageVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() &&
            expectedLifecycleVersion > 0L && expectedShipmentVersion > 0L && expectedPackageVersion > 0L)
        require(outcome in setOf("delivered", "failed", "recipient_unavailable", "address_issue", "refused", "return_to_origin"))
        require(recipientName.trim().length <= 150 && receiverPhone.trim().length <= 32 &&
            evidenceReference.trim().length <= 500 && note.trim().length <= 2000 && reason.trim().length in 1..2000)
        require(outcome != "delivered" || (recipientName.trim().isNotBlank() && evidenceReference.trim().isNotBlank()))
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_delivery_attempt",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_outcome", outcome)
                    .put("p_recipient_name", recipientName.trim())
                    .put("p_receiver_phone", receiverPhone.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_note", note.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnPackageTrackingEvent(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String,
        occurredAt: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() && expectedPackageVersion > 0L)
        require(eventType in setOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit", "out_for_delivery",
            "delivery_failed", "delivery_exception", "delivered", "returned_to_origin", "other"
        ))
        require(eventLocation.trim().length <= 180 && description.trim().length in 1..2000 && occurredAt.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_tracking_event",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_event_type", eventType)
                    .put("p_event_location", eventLocation.trim())
                    .put("p_description", description.trim())
                    .put("p_occurred_at", occurredAt)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun addOwnShipmentPackages(
        orderId: String,
        expectedShipmentVersion: Long,
        packages: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft>,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedShipmentVersion > 0L)
        require(packages.isNotEmpty() && packages.size <= 19 && reason.trim().length in 3..2000)
        require(packages.all {
            it.packageLabel.trim().length in 1..120 && it.trackingReference.trim().length <= 160 &&
                listOfNotNull(it.weightGrams,it.lengthMm,it.widthMm,it.heightMm).all { value -> value > 0 }
        })
        val rows = JSONArray()
        packages.forEach { item ->
            rows.put(
                JSONObject()
                    .put("package_label", item.packageLabel.trim())
                    .put("tracking_reference", item.trackingReference.trim())
                    .put("weight_grams", item.weightGrams ?: JSONObject.NULL)
                    .put("length_mm", item.lengthMm ?: JSONObject.NULL)
                    .put("width_mm", item.widthMm ?: JSONObject.NULL)
                    .put("height_mm", item.heightMm ?: JSONObject.NULL)
            )
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_add_own_order_shipment_packages",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_packages", rows)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnShipmentTrackingEvent(
        orderId: String,
        expectedShipmentVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedShipmentVersion > 0L)
        require(eventType in setOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit", "out_for_delivery",
            "delivery_failed", "delivery_exception", "delivered", "returned_to_origin", "other"
        ))
        require(eventLocation.length <= 180 && description.trim().length in 1..2000)
        val occurredAt = java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US
        ).format(java.util.Date())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_shipment_tracking_event",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_event_type", eventType)
                    .put("p_event_location", eventLocation.trim())
                    .put("p_description", description.trim())
                    .put("p_occurred_at", occurredAt)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun updateOwnOrderDeliveryDestination(
        orderId: String,
        expectedVersion: Long,
        district: String,
        area: String,
        postalCode: String,
        reason: String
    ): OwnOrderDetail {
        require(orderId.isNotBlank() && expectedVersion > 0L)
        require(district.trim().length in 2..100 && area.trim().length <= 120 &&
            postalCode.trim().length <= 20 && reason.trim().length in 3..1000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_update_own_order_delivery_destination",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_destination_version", expectedVersion)
                    .put("p_delivery_district", district.trim())
                    .put("p_delivery_area", area.trim())
                    .put("p_delivery_postal_code", postalCode.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderDetail(orderId)
    }

    override suspend fun createOwnCourierClaim(
        orderId: String,
        shipmentId: String,
        claimType: String,
        requestedAmount: BigDecimal,
        currencyCode: String,
        reason: String,
        evidenceAttachmentIds: List<String>
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && shipmentId.isNotBlank())
        require(claimType in setOf("lost_parcel", "damaged_parcel"))
        require(requestedAmount > BigDecimal.ZERO && requestedAmount.scale() <= 2)
        require(currencyCode.matches(Regex("^[A-Z]{3}$")))
        require(reason.trim().length in 3..2000 && evidenceAttachmentIds.size in 1..10)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_courier_claim",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_shipment_id", shipmentId)
                    .put("p_claim_type", claimType)
                    .put("p_requested_amount", requestedAmount.toPlainString())
                    .put("p_currency_code", currencyCode)
                    .put("p_reason", reason.trim())
                    .put("p_evidence_attachment_ids", JSONArray(evidenceAttachmentIds))
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun transitionOwnCourierClaim(
        orderId: String,
        claimId: String,
        expectedVersion: Long,
        targetStatus: String,
        approvedAmount: BigDecimal?,
        decisionNote: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && claimId.isNotBlank() && expectedVersion > 0L)
        require(targetStatus in setOf("under_review", "approved", "rejected"))
        require(decisionNote.trim().length in 3..2000)
        require(if (targetStatus == "approved") approvedAmount != null && approvedAmount > BigDecimal.ZERO &&
            approvedAmount.scale() <= 2 else approvedAmount == null)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_own_courier_claim",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_claim_id", claimId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_target_status", targetStatus)
                    .put("p_approved_amount", approvedAmount?.toPlainString() ?: JSONObject.NULL)
                    .put("p_decision_note", decisionNote.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnCourierClaimRecovery(
        orderId: String,
        claimId: String,
        expectedVersion: Long,
        recoveredAmount: BigDecimal,
        reference: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && claimId.isNotBlank() && expectedVersion > 0L)
        require(recoveredAmount > BigDecimal.ZERO && recoveredAmount.scale() <= 2)
        require(reference.trim().length in 1..200 && reason.trim().length in 3..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_courier_claim_recovery",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_claim_id", claimId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_recovered_amount", recoveredAmount.toPlainString())
                    .put("p_reference", reference.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordDeliveryAttempt(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedLifecycleVersion >= 0 && expectedShipmentVersion >= 1)
        require(outcome in setOf(
            "delivered", "failed", "recipient_unavailable",
            "address_issue", "refused", "return_to_origin"
        ))
        require(reason.isNotBlank() && reason.length <= 2000)
        require(recipientName.length <= 150 && receiverPhone.length <= 32)
        require(evidenceReference.length <= 500 && note.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_delivery_attempt_with_attachment",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_outcome", outcome)
                    .put("p_recipient_name", recipientName.trim())
                    .put("p_receiver_phone", receiverPhone.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_attachment_id", runCatching { java.util.UUID.fromString(evidenceReference.trim().removePrefix("attachment:")).toString() }.getOrNull() ?: JSONObject.NULL)
                    .put("p_note", note.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val snapshot = JSONObject(response.body).optJSONObject("shipment_snapshot") ?: JSONObject()
        return mapShipmentSnapshot(snapshot, orderId)
    }

    override suspend fun dispatchOwnOrderShipment(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        reason: String,
        evidenceReference: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedLifecycleVersion >= 0 && expectedShipmentVersion >= 1)
        require(reason.isNotBlank() && reason.length <= 2000 && evidenceReference.length <= 500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_dispatch_own_order_shipment",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_dispatch_reason", reason.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapShipmentSnapshot(JSONObject(response.body), orderId)
    }

    private fun mapShipmentSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderShipmentSnapshot {
        val row = payload.optJSONObject("shipment")
        val shipment = row?.let {
            val id = it.optString("shipment_id").trim()
            if (id.isBlank()) null else OwnOrderShipment(
                shipmentId = id,
                orderId = it.optString("order_id", fallbackOrderId),
                carrierType = it.optString("carrier_type").trim(),
                carrierName = it.optString("carrier_name").trim(),
                carrierContact = it.optString("carrier_contact").trim(),
                trackingReference = it.optString("tracking_reference").trim(),
                trackingUrl = it.optString("tracking_url").trim(),
                dispatchNote = it.optString("dispatch_note").trim(),
                dispatchEvidenceReference = it.optString("dispatch_evidence_reference").trim(),
                status = it.optString("status").trim(),
                version = it.optLong("version", 0L).coerceAtLeast(0L),
                dispatchedAt = it.optString("dispatched_at").trim(),
                deliveredAt = it.optString("delivered_at").trim(),
                deliveryProofReference = it.optString("delivery_proof_reference").trim(),
                receivedBy = it.optString("received_by").trim(),
                deliveryProofAttachmentId = it.optString("delivery_proof_attachment_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierId = it.optString("courier_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierCoverageId = it.optString("courier_coverage_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierSnapshot = it.optJSONObject("courier_snapshot")?.toString().orEmpty(),
                courierCoverageSnapshot = it.optJSONObject("courier_coverage_snapshot")?.toString().orEmpty()
            )
        }
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val event = eventsJson.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderShipmentEvent(
                        eventId = id,
                        eventType = event.optString("event_type").trim(),
                        actorId = event.optString("actor_id").trim(),
                        reason = event.optString("reason").trim(),
                        createdAt = event.optString("created_at").trim()
                    )
                )
            }
        }
        val attemptsJson = payload.optJSONArray("attempts") ?: JSONArray()
        val attempts = buildList {
            for (index in 0 until attemptsJson.length()) {
                val attempt = attemptsJson.optJSONObject(index) ?: continue
                val id = attempt.optString("attempt_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderDeliveryAttempt(
                        attemptId = id,
                        attemptNumber = attempt.optInt("attempt_number", 0).coerceAtLeast(0),
                        outcome = attempt.optString("outcome").trim(),
                        recipientName = attempt.optString("recipient_name").trim(),
                        receiverPhone = attempt.optString("receiver_phone").trim(),
                        evidenceReference = attempt.optString("evidence_reference").trim(),
                        note = attempt.optString("note").trim(),
                        reason = attempt.optString("reason").trim(),
                        actorId = attempt.optString("actor_id").trim(),
                        attemptedAt = attempt.optString("attempted_at").trim(),
                        evidenceAttachmentId = attempt.optString("evidence_attachment_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty()
                    )
                )
            }
        }
        val trackingJson = payload.optJSONArray("tracking_events") ?: JSONArray()
        val trackingEvents = buildList {
            for (index in 0 until trackingJson.length()) {
                val event = trackingJson.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentTrackingEvent(
                        eventId = id,
                        source = event.optString("source").trim(),
                        providerEventId = event.optString("provider_event_id").trim(),
                        eventType = event.optString("event_type").trim(),
                        eventLocation = event.optString("event_location").trim(),
                        description = event.optString("description").trim(),
                        occurredAt = event.optString("occurred_at").trim(),
                        recordedAt = event.optString("recorded_at").trim()
                    )
                )
            }
        }
        val claimsJson = payload.optJSONArray("courier_claims") ?: JSONArray()
        val claims = buildList {
            for (index in 0 until claimsJson.length()) {
                val item = claimsJson.optJSONObject(index) ?: continue
                val row = item.optJSONObject("claim") ?: continue
                val claimId = row.optString("id").trim()
                if (claimId.isBlank()) continue
                val evidenceJson = item.optJSONArray("evidence") ?: JSONArray()
                val evidence = buildList {
                    for (evidenceIndex in 0 until evidenceJson.length()) {
                        val evidenceRow = evidenceJson.optJSONObject(evidenceIndex) ?: continue
                        val attachmentId = evidenceRow.optString("attachment_id").trim()
                        if (attachmentId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaimEvidence(
                                attachmentId = attachmentId,
                                fileName = evidenceRow.optString("file_name"),
                                mimeType = evidenceRow.optString("mime_type"),
                                byteSize = evidenceRow.optLong("byte_size"),
                                sha256 = evidenceRow.optString("sha256"),
                                uploadedAt = evidenceRow.optString("uploaded_at")
                            )
                        )
                    }
                }
                val claimEventsJson = item.optJSONArray("events") ?: JSONArray()
                val claimEvents = buildList {
                    for (eventIndex in 0 until claimEventsJson.length()) {
                        val event = claimEventsJson.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("event_id").trim()
                        if (eventId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaimEvent(
                                eventId = eventId,
                                eventType = event.optString("event_type"),
                                reason = event.optString("reason"),
                                actorId = event.optString("actor_id"),
                                createdAt = event.optString("created_at")
                            )
                        )
                    }
                }
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim(
                        id = claimId,
                        claimCode = row.optString("claim_code"),
                        orderId = row.optString("order_id"),
                        shipmentId = row.optString("shipment_id"),
                        courierId = row.optString("courier_id"),
                        claimType = row.optString("claim_type"),
                        status = row.optString("status"),
                        requestedAmount = BigDecimal(row.optString("requested_amount", "0")),
                        approvedAmount = row.optString("approved_amount").takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) },
                        recoveredAmount = BigDecimal(row.optString("recovered_amount", "0")),
                        currencyCode = row.optString("currency_code"),
                        reason = row.optString("reason"),
                        decisionNote = row.optString("decision_note"),
                        version = row.optLong("version"),
                        submittedAt = row.optString("submitted_at"),
                        updatedAt = row.optString("updated_at"),
                        evidence = evidence,
                        events = claimEvents
                    )
                )
            }
        }
        return OwnOrderShipmentSnapshot(fallbackOrderId, shipment, events, attempts, trackingEvents, claims)
    }

    override suspend fun fetchOrderFulfilment(orderId: String): OwnOrderFulfilmentSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_fulfilment",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapFulfilmentSnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun startOrderPicking(orderId: String): OwnOrderFulfilmentSnapshot =
        executeFulfilmentRpc(
            "/rest/v1/rpc/admin_start_own_order_picking",
            JSONObject().put("p_order_id", orderId),
            orderId
        )

    override suspend fun updatePickedQuantity(
        orderId: String,
        orderItemId: String,
        quantity: Int,
        expectedVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(quantity >= 0 && expectedVersion >= 0 && reason.length <= 2000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_update_own_order_picked_quantity",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_order_item_id", orderItemId)
                .put("p_picked_quantity", quantity)
                .put("p_expected_version", expectedVersion)
                .put("p_reason", reason.trim()),
            orderId
        )
    }

    override suspend fun updatePackCheck(
        orderId: String,
        checkKey: String,
        checked: Boolean,
        expectedVersion: Long,
        note: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedVersion >= 0 && note.length <= 1000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_update_own_order_pack_check",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_check_key", checkKey)
                .put("p_checked", checked)
                .put("p_expected_version", expectedVersion)
                .put("p_note", note.trim()),
            orderId
        )
    }

    override suspend fun recordOrderQc(
        orderId: String,
        passed: Boolean,
        expectedVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedVersion >= 0 && reason.isNotBlank() && reason.length <= 2000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_record_own_order_qc",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_passed", passed)
                .put("p_expected_version", expectedVersion)
                .put("p_reason", reason.trim()),
            orderId
        )
    }

    override suspend fun completeOrderPacking(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedFulfilmentVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedLifecycleVersion >= 0 && expectedFulfilmentVersion >= 0)
        require(reason.isNotBlank() && reason.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_complete_own_order_packing",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_fulfilment_version", expectedFulfilmentVersion)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body).optJSONObject("fulfilment") ?: JSONObject()
        return mapFulfilmentSnapshot(payload, orderId)
    }

    private suspend fun executeFulfilmentRpc(
        path: String,
        body: JSONObject,
        orderId: String
    ): OwnOrderFulfilmentSnapshot {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = path, body = body.toString())
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapFulfilmentSnapshot(JSONObject(response.body), orderId)
    }

    private fun mapFulfilmentSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderFulfilmentSnapshot {
        val itemsJson = payload.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (index in 0 until itemsJson.length()) {
                val row = itemsJson.optJSONObject(index) ?: continue
                val itemId = row.optString("order_item_id").trim()
                if (itemId.isBlank()) continue
                add(
                    OwnOrderFulfilmentItem(
                        orderItemId = itemId,
                        productId = row.optString("product_id").trim(),
                        productTitle = row.optString("product_title").trim(),
                        expectedQuantity = row.optInt("expected_quantity", 0).coerceAtLeast(0),
                        pickedQuantity = row.optInt("picked_quantity", 0).coerceAtLeast(0),
                        qcStatus = row.optString("qc_status").trim(),
                        qcNote = row.optString("qc_note").trim(),
                        pickedAt = row.optString("picked_at").trim(),
                        qcAt = row.optString("qc_at").trim()
                    )
                )
            }
        }
        val checksJson = payload.optJSONArray("checks") ?: JSONArray()
        val checks = buildList {
            for (index in 0 until checksJson.length()) {
                val row = checksJson.optJSONObject(index) ?: continue
                val key = row.optString("check_key").trim()
                if (key.isBlank()) continue
                add(
                    OwnOrderPackCheck(
                        checkKey = key,
                        label = row.optString("label").trim(),
                        required = row.optBoolean("required", true),
                        checked = row.optBoolean("checked", false),
                        note = row.optString("note").trim(),
                        checkedAt = row.optString("checked_at").trim()
                    )
                )
            }
        }
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val row = eventsJson.optJSONObject(index) ?: continue
                val eventId = row.optString("event_id").trim()
                if (eventId.isBlank()) continue
                add(
                    OwnOrderFulfilmentEvent(
                        eventId = eventId,
                        eventType = row.optString("event_type").trim(),
                        orderItemId = row.optString("order_item_id").trim(),
                        checkKey = row.optString("check_key").trim(),
                        actorId = row.optString("actor_id").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnOrderFulfilmentSnapshot(
            orderId = payload.optString("order_id", fallbackOrderId),
            phase = payload.optString("phase", "not_started").trim(),
            version = payload.optLong("version", 0L).coerceAtLeast(0L),
            items = items,
            checks = checks,
            events = events
        )
    }

    private fun decimalOrZero(row: JSONObject, key: String): BigDecimal {
        val value = row.opt(key)
        return if (value == null || value == JSONObject.NULL) BigDecimal.ZERO
        else runCatching { BigDecimal(value.toString()) }.getOrDefault(BigDecimal.ZERO)
    }

    override suspend fun fetchOrderLifecycle(orderId: String): OwnOrderLifecycleSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_lifecycle",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapLifecycleSnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun transitionOrderStatus(
        orderId: String,
        expectedStatus: String,
        expectedVersion: Long,
        nextStatus: String,
        reason: String
    ): OwnOrderLifecycleSnapshot {
        require(orderId.isNotBlank() && expectedStatus.isNotBlank() && nextStatus.isNotBlank()) {
            "অর্ডার ও status নির্বাচন করুন।"
        }
        require(expectedVersion >= 0) { "Lifecycle version invalid." }
        require(reason.isNotBlank() && reason.length <= 2000) { "Status পরিবর্তনের কারণ লিখুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_own_order_status",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_status", expectedStatus)
                    .put("p_expected_version", expectedVersion)
                    .put("p_next_status", nextStatus)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderLifecycle(orderId)
    }

    private fun mapLifecycleSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderLifecycleSnapshot {
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val row = eventsJson.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderLifecycleEvent(
                        eventId = id,
                        fromStatus = row.optString("from_status").trim(),
                        toStatus = row.optString("to_status").trim(),
                        eventType = row.optString("event_type").trim(),
                        version = row.optLong("version", 0L).coerceAtLeast(0L),
                        reason = row.optString("reason").trim(),
                        actorId = row.optString("actor_id").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnOrderLifecycleSnapshot(
            orderId = payload.optString("order_id", fallbackOrderId),
            status = payload.optString("status").trim(),
            version = payload.optLong("version", 0L).coerceAtLeast(0L),
            canTransition = payload.optBoolean("can_transition", false),
            events = events
        )
    }

    override suspend fun fetchOrderStockSnapshot(orderId: String): OwnOrderStockSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_stock_reservations",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        return OwnOrderStockSnapshot(
            orderId = payload.optString("order_id", orderId),
            reservations = mapReservations(payload.optJSONArray("reservations")),
            events = mapReservationEvents(payload.optJSONArray("events")),
            stock = mapStockAvailability(payload.optJSONArray("stock_projection"))
            binReleaseEvents = mapBinReleaseEvents(payload.optJSONArray("bin_release_events"))
        )
    }

    private fun mapReservations(rows: JSONArray?): List<OwnOrderStockReservation> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("reservation_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockReservation(
                        reservationId = id,
                        orderItemId = row.optString("order_item_id").trim(),
                        productId = row.optString("product_id").trim(),
                        productTitle = row.optString("product_title").trim(),
                        quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                        status = row.optString("status").trim(),
                        expiresAt = row.optString("expires_at").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
    }

    private fun mapReservationEvents(rows: JSONArray?): List<OwnOrderStockEvent> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockEvent(
                        eventId = id,
                        reservationId = row.optString("reservation_id").trim(),
                        eventType = row.optString("event_type").trim(),
                        quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                        actorId = row.optString("actor_id").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
    }

    private fun mapStockAvailability(rows: JSONArray?): List<OwnOrderStockAvailability> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("product_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockAvailability(
                        productId = id,
                        productTitle = row.optString("product_title").trim(),
                        onHand = row.optInt("on_hand", 0).coerceAtLeast(0),
                        reserved = row.optInt("reserved", 0).coerceAtLeast(0),
                        available = row.optInt("available", 0).coerceAtLeast(0)
                    )
                )
            }
        }
    }

    override suspend fun reserveOrderStock(
        orderId: String,
        ttlMinutes: Int
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        require(ttlMinutes in 5..1440) { "Reservation TTL ৫ মিনিট থেকে ২৪ ঘণ্টার মধ্যে হতে হবে।" }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_reserve_own_order_stock",
            body = JSONObject().put("p_order_id", orderId).put("p_ttl_minutes", ttlMinutes)
        )
    }

    override suspend fun releaseOrderStock(
        orderId: String,
        reason: String
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        require(reason.isNotBlank() && reason.length <= 2000) { "রিলিজের কারণ লিখুন।" }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_release_own_order_stock",
            body = JSONObject().put("p_order_id", orderId).put("p_reason", reason.trim())
        )
    }

    override suspend fun consumeOrderStock(
        orderId: String,
        assignments: List<OwnOrderBinAssignment>
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank() && assignments.isNotEmpty())
        val rows = JSONArray()
        assignments.forEach { assignment ->
            require(assignment.productId.isNotBlank() && assignment.quantity > 0)
            require(UUID.fromString(assignment.binId).toString() == assignment.binId.lowercase())
            rows.put(JSONObject()
                .put("product_id", assignment.productId)
                .put("bin_id", assignment.binId)
                .put("quantity", assignment.quantity))
        }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_consume_own_order_stock_with_bins",
            body = JSONObject().put("p_order_id", orderId).put("p_bin_assignments", rows)
        )
    }

    private suspend fun executeStockOperation(
        path: String,
        body: JSONObject
    ): OwnOrderStockOperationResult {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = path,
                body = body.toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val status = payload.optString("status").trim().ifBlank {
            if (path.endsWith("release_own_order_stock")) "released" else "completed"
        }
        val affected = when {
            payload.has("reservation_count") -> payload.optInt("reservation_count", 0)
            payload.has("released_count") -> payload.optInt("released_count", 0)
            payload.has("product_count") -> payload.optInt("product_count", 0)
            else -> 0
        }
        return OwnOrderStockOperationResult(
            status = status,
            affectedCount = affected,
            message = when (status) {
                "already_reserved" -> "এই অর্ডারের সক্রিয় reservation আগে থেকেই আছে।"
                "reserved" -> "স্টক reservation তৈরি হয়েছে।"
                "released" -> "${affected}টি reservation release হয়েছে।"
                "consumed" -> "${affected}টি পণ্যের reserved stock inventory থেকে কাটা হয়েছে।"
                else -> "Own Business stock operation সম্পন্ন হয়েছে।"
            }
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
        const val SEARCH_ORDERS_RPC = "/rest/v1/rpc/admin_search_own_orders?select=*"
        const val ORDER_OPERATIONS_RPC = "/rest/v1/rpc/admin_get_own_order_operations"
        const val UPDATE_ORDER_OPERATIONS_RPC = "/rest/v1/rpc/admin_update_own_order_operations"
        const val ADD_ORDER_INTERNAL_NOTE_RPC = "/rest/v1/rpc/admin_add_own_order_internal_note"
        const val ORDER_SLA_RPC = "/rest/v1/rpc/admin_get_own_order_sla"
        const val SET_ORDER_SLA_RPC = "/rest/v1/rpc/admin_set_own_order_sla"
        const val ESCALATE_ORDER_SLA_RPC = "/rest/v1/rpc/admin_escalate_own_order_sla"
        const val RESOLVE_ORDER_SLA_RPC = "/rest/v1/rpc/admin_resolve_own_order_sla"
        const val ORDER_SLA_QUEUE_RPC = "/rest/v1/rpc/admin_get_own_order_sla_queue"
        const val PREVIEW_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_preview_own_order_bulk_operation"
        const val APPLY_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_apply_own_order_bulk_operation"
        const val GET_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_get_own_order_bulk_operation"
        const val LIST_ORDER_BULK_OPERATION_HISTORY_RPC = "/rest/v1/rpc/admin_list_own_order_bulk_operations"
        const val EXPORT_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_export_own_order_bulk_operation"
        const val DELIVERY_EXCEPTION_QUEUE_RPC = "/rest/v1/rpc/admin_list_own_delivery_exceptions"
        const val PREPARE_ORDER_ATTACHMENT_RPC = "/rest/v1/rpc/admin_prepare_own_order_attachment"
        const val COMPLETE_ORDER_ATTACHMENT_RPC = "/rest/v1/rpc/admin_complete_own_order_attachment"
        const val LIST_ORDER_ATTACHMENTS_RPC = "/rest/v1/rpc/admin_list_own_order_attachments"
        const val GET_ORDER_ATTACHMENT_DOWNLOAD_RPC = "/rest/v1/rpc/admin_get_own_order_attachment_download"
        const val RECORD_ORDER_ATTACHMENT_DOWNLOAD_RPC = "/rest/v1/rpc/admin_record_own_order_attachment_download"
        const val EXPORT_OWN_ORDERS_RPC = "/rest/v1/rpc/admin_export_own_orders"
        const val SEARCH_ORDERS_V2_RPC = "/rest/v1/rpc/admin_search_own_orders_v2?select=*"
        const val LIST_OWN_ORDER_SAVED_VIEWS_RPC = "/rest/v1/rpc/admin_list_own_order_saved_views"
        const val SAVE_OWN_ORDER_SAVED_VIEW_RPC = "/rest/v1/rpc/admin_save_own_order_saved_view"
        const val DELETE_OWN_ORDER_SAVED_VIEW_RPC = "/rest/v1/rpc/admin_delete_own_order_saved_view"
        const val PAGE_SIZE = 500
    }
}
        orderId: String,
        expectedShipmentVersion: Long,
        packageId: String,
        items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageContentDraft>,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() && expectedShipmentVersion > 0L)
        require(items.isNotEmpty() && items.size <= 50 && reason.trim().length in 3..2000)
        require(items.all { it.orderItemId.isNotBlank() && it.quantity > 0 } &&
            items.map { it.orderItemId }.distinct().size == items.size)
        val rows = JSONArray()
        items.forEach { rows.put(JSONObject().put("order_item_id", it.orderItemId).put("quantity", it.quantity)) }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_set_own_order_package_contents",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_package_id", packageId)
                    .put("p_items", rows)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnPackageDeliveryAttempt(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        packageId: String,
        expectedPackageVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() &&
            expectedLifecycleVersion > 0L && expectedShipmentVersion > 0L && expectedPackageVersion > 0L)
        require(outcome in setOf("delivered", "failed", "recipient_unavailable", "address_issue", "refused", "return_to_origin"))
        require(recipientName.trim().length <= 150 && receiverPhone.trim().length <= 32 &&
            evidenceReference.trim().length <= 500 && note.trim().length <= 2000 && reason.trim().length in 1..2000)
        require(outcome != "delivered" || (recipientName.trim().isNotBlank() && evidenceReference.trim().isNotBlank()))
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_delivery_attempt",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_outcome", outcome)
                    .put("p_recipient_name", recipientName.trim())
                    .put("p_receiver_phone", receiverPhone.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_note", note.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnPackageTrackingEvent(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String,
        occurredAt: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() && expectedPackageVersion > 0L)
        require(eventType in setOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit", "out_for_delivery",
            "delivery_failed", "delivery_exception", "delivered", "returned_to_origin", "other"
        ))
        require(eventLocation.trim().length <= 180 && description.trim().length in 1..2000 && occurredAt.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_tracking_event",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_event_type", eventType)
                    .put("p_event_location", eventLocation.trim())
                    .put("p_description", description.trim())
                    .put("p_occurred_at", occurredAt)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun addOwnShipmentPackages(
        orderId: String,
        expectedShipmentVersion: Long,
        packages: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft>,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedShipmentVersion > 0L)
        require(packages.isNotEmpty() && packages.size <= 19 && reason.trim().length in 3..2000)
        require(packages.all {
            it.packageLabel.trim().length in 1..120 && it.trackingReference.trim().length <= 160 &&
                listOfNotNull(it.weightGrams,it.lengthMm,it.widthMm,it.heightMm).all { value -> value > 0 }
        })
        val rows = JSONArray()
        packages.forEach { item ->
            rows.put(
                JSONObject()
                    .put("package_label", item.packageLabel.trim())
                    .put("tracking_reference", item.trackingReference.trim())
                    .put("weight_grams", item.weightGrams ?: JSONObject.NULL)
                    .put("length_mm", item.lengthMm ?: JSONObject.NULL)
                    .put("width_mm", item.widthMm ?: JSONObject.NULL)
                    .put("height_mm", item.heightMm ?: JSONObject.NULL)
            )
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_add_own_order_shipment_packages",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_packages", rows)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnShipmentTrackingEvent(
        orderId: String,
        expectedShipmentVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedShipmentVersion > 0L)
        require(eventType in setOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit", "out_for_delivery",
            "delivery_failed", "delivery_exception", "delivered", "returned_to_origin", "other"
        ))
        require(eventLocation.length <= 180 && description.trim().length in 1..2000)
        val occurredAt = java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US
        ).format(java.util.Date())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_shipment_tracking_event",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_event_type", eventType)
                    .put("p_event_location", eventLocation.trim())
                    .put("p_description", description.trim())
                    .put("p_occurred_at", occurredAt)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun updateOwnOrderDeliveryDestination(
        orderId: String,
        expectedVersion: Long,
        district: String,
        area: String,
        postalCode: String,
        reason: String
    ): OwnOrderDetail {
        require(orderId.isNotBlank() && expectedVersion > 0L)
        require(district.trim().length in 2..100 && area.trim().length <= 120 &&
            postalCode.trim().length <= 20 && reason.trim().length in 3..1000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_update_own_order_delivery_destination",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_destination_version", expectedVersion)
                    .put("p_delivery_district", district.trim())
                    .put("p_delivery_area", area.trim())
                    .put("p_delivery_postal_code", postalCode.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderDetail(orderId)
    }

    override suspend fun createOwnCourierClaim(
        orderId: String,
        shipmentId: String,
        claimType: String,
        requestedAmount: BigDecimal,
        currencyCode: String,
        reason: String,
        evidenceAttachmentIds: List<String>
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && shipmentId.isNotBlank())
        require(claimType in setOf("lost_parcel", "damaged_parcel"))
        require(requestedAmount > BigDecimal.ZERO && requestedAmount.scale() <= 2)
        require(currencyCode.matches(Regex("^[A-Z]{3}$")))
        require(reason.trim().length in 3..2000 && evidenceAttachmentIds.size in 1..10)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_courier_claim",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_shipment_id", shipmentId)
                    .put("p_claim_type", claimType)
                    .put("p_requested_amount", requestedAmount.toPlainString())
                    .put("p_currency_code", currencyCode)
                    .put("p_reason", reason.trim())
                    .put("p_evidence_attachment_ids", JSONArray(evidenceAttachmentIds))
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun transitionOwnCourierClaim(
        orderId: String,
        claimId: String,
        expectedVersion: Long,
        targetStatus: String,
        approvedAmount: BigDecimal?,
        decisionNote: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && claimId.isNotBlank() && expectedVersion > 0L)
        require(targetStatus in setOf("under_review", "approved", "rejected"))
        require(decisionNote.trim().length in 3..2000)
        require(if (targetStatus == "approved") approvedAmount != null && approvedAmount > BigDecimal.ZERO &&
            approvedAmount.scale() <= 2 else approvedAmount == null)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_own_courier_claim",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_claim_id", claimId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_target_status", targetStatus)
                    .put("p_approved_amount", approvedAmount?.toPlainString() ?: JSONObject.NULL)
                    .put("p_decision_note", decisionNote.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnCourierClaimRecovery(
        orderId: String,
        claimId: String,
        expectedVersion: Long,
        recoveredAmount: BigDecimal,
        reference: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && claimId.isNotBlank() && expectedVersion > 0L)
        require(recoveredAmount > BigDecimal.ZERO && recoveredAmount.scale() <= 2)
        require(reference.trim().length in 1..200 && reason.trim().length in 3..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_courier_claim_recovery",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_claim_id", claimId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_recovered_amount", recoveredAmount.toPlainString())
                    .put("p_reference", reference.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordDeliveryAttempt(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedLifecycleVersion >= 0 && expectedShipmentVersion >= 1)
        require(outcome in setOf(
            "delivered", "failed", "recipient_unavailable",
            "address_issue", "refused", "return_to_origin"
        ))
        require(reason.isNotBlank() && reason.length <= 2000)
        require(recipientName.length <= 150 && receiverPhone.length <= 32)
        require(evidenceReference.length <= 500 && note.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_delivery_attempt_with_attachment",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_outcome", outcome)
                    .put("p_recipient_name", recipientName.trim())
                    .put("p_receiver_phone", receiverPhone.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_attachment_id", runCatching { java.util.UUID.fromString(evidenceReference.trim().removePrefix("attachment:")).toString() }.getOrNull() ?: JSONObject.NULL)
                    .put("p_note", note.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val snapshot = JSONObject(response.body).optJSONObject("shipment_snapshot") ?: JSONObject()
        return mapShipmentSnapshot(snapshot, orderId)
    }

    override suspend fun dispatchOwnOrderShipment(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        reason: String,
        evidenceReference: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedLifecycleVersion >= 0 && expectedShipmentVersion >= 1)
        require(reason.isNotBlank() && reason.length <= 2000 && evidenceReference.length <= 500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_dispatch_own_order_shipment",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_dispatch_reason", reason.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapShipmentSnapshot(JSONObject(response.body), orderId)
    }

    private fun mapShipmentSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderShipmentSnapshot {
        val row = payload.optJSONObject("shipment")
        val shipment = row?.let {
            val id = it.optString("shipment_id").trim()
            if (id.isBlank()) null else OwnOrderShipment(
                shipmentId = id,
                orderId = it.optString("order_id", fallbackOrderId),
                carrierType = it.optString("carrier_type").trim(),
                carrierName = it.optString("carrier_name").trim(),
                carrierContact = it.optString("carrier_contact").trim(),
                trackingReference = it.optString("tracking_reference").trim(),
                trackingUrl = it.optString("tracking_url").trim(),
                dispatchNote = it.optString("dispatch_note").trim(),
                dispatchEvidenceReference = it.optString("dispatch_evidence_reference").trim(),
                status = it.optString("status").trim(),
                version = it.optLong("version", 0L).coerceAtLeast(0L),
                dispatchedAt = it.optString("dispatched_at").trim(),
                deliveredAt = it.optString("delivered_at").trim(),
                deliveryProofReference = it.optString("delivery_proof_reference").trim(),
                receivedBy = it.optString("received_by").trim(),
                deliveryProofAttachmentId = it.optString("delivery_proof_attachment_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierId = it.optString("courier_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierCoverageId = it.optString("courier_coverage_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierSnapshot = it.optJSONObject("courier_snapshot")?.toString().orEmpty(),
                courierCoverageSnapshot = it.optJSONObject("courier_coverage_snapshot")?.toString().orEmpty()
            )
        }
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val event = eventsJson.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderShipmentEvent(
                        eventId = id,
                        eventType = event.optString("event_type").trim(),
                        actorId = event.optString("actor_id").trim(),
                        reason = event.optString("reason").trim(),
                        createdAt = event.optString("created_at").trim()
                    )
                )
            }
        }
        val attemptsJson = payload.optJSONArray("attempts") ?: JSONArray()
        val attempts = buildList {
            for (index in 0 until attemptsJson.length()) {
                val attempt = attemptsJson.optJSONObject(index) ?: continue
                val id = attempt.optString("attempt_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderDeliveryAttempt(
                        attemptId = id,
                        attemptNumber = attempt.optInt("attempt_number", 0).coerceAtLeast(0),
                        outcome = attempt.optString("outcome").trim(),
                        recipientName = attempt.optString("recipient_name").trim(),
                        receiverPhone = attempt.optString("receiver_phone").trim(),
                        evidenceReference = attempt.optString("evidence_reference").trim(),
                        note = attempt.optString("note").trim(),
                        reason = attempt.optString("reason").trim(),
                        actorId = attempt.optString("actor_id").trim(),
                        attemptedAt = attempt.optString("attempted_at").trim(),
                        evidenceAttachmentId = attempt.optString("evidence_attachment_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty()
                    )
                )
            }
        }
        val trackingJson = payload.optJSONArray("tracking_events") ?: JSONArray()
        val trackingEvents = buildList {
            for (index in 0 until trackingJson.length()) {
                val event = trackingJson.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentTrackingEvent(
                        eventId = id,
                        source = event.optString("source").trim(),
                        providerEventId = event.optString("provider_event_id").trim(),
                        eventType = event.optString("event_type").trim(),
                        eventLocation = event.optString("event_location").trim(),
                        description = event.optString("description").trim(),
                        occurredAt = event.optString("occurred_at").trim(),
                        recordedAt = event.optString("recorded_at").trim()
                    )
                )
            }
        }
        val claimsJson = payload.optJSONArray("courier_claims") ?: JSONArray()
        val claims = buildList {
            for (index in 0 until claimsJson.length()) {
                val item = claimsJson.optJSONObject(index) ?: continue
                val row = item.optJSONObject("claim") ?: continue
                val claimId = row.optString("id").trim()
                if (claimId.isBlank()) continue
                val evidenceJson = item.optJSONArray("evidence") ?: JSONArray()
                val evidence = buildList {
                    for (evidenceIndex in 0 until evidenceJson.length()) {
                        val evidenceRow = evidenceJson.optJSONObject(evidenceIndex) ?: continue
                        val attachmentId = evidenceRow.optString("attachment_id").trim()
                        if (attachmentId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaimEvidence(
                                attachmentId = attachmentId,
                                fileName = evidenceRow.optString("file_name"),
                                mimeType = evidenceRow.optString("mime_type"),
                                byteSize = evidenceRow.optLong("byte_size"),
                                sha256 = evidenceRow.optString("sha256"),
                                uploadedAt = evidenceRow.optString("uploaded_at")
                            )
                        )
                    }
                }
                val claimEventsJson = item.optJSONArray("events") ?: JSONArray()
                val claimEvents = buildList {
                    for (eventIndex in 0 until claimEventsJson.length()) {
                        val event = claimEventsJson.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("event_id").trim()
                        if (eventId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaimEvent(
                                eventId = eventId,
                                eventType = event.optString("event_type"),
                                reason = event.optString("reason"),
                                actorId = event.optString("actor_id"),
                                createdAt = event.optString("created_at")
                            )
                        )
                    }
                }
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim(
                        id = claimId,
                        claimCode = row.optString("claim_code"),
                        orderId = row.optString("order_id"),
                        shipmentId = row.optString("shipment_id"),
                        courierId = row.optString("courier_id"),
                        claimType = row.optString("claim_type"),
                        status = row.optString("status"),
                        requestedAmount = BigDecimal(row.optString("requested_amount", "0")),
                        approvedAmount = row.optString("approved_amount").takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) },
                        recoveredAmount = BigDecimal(row.optString("recovered_amount", "0")),
                        currencyCode = row.optString("currency_code"),
                        reason = row.optString("reason"),
                        decisionNote = row.optString("decision_note"),
                        version = row.optLong("version"),
                        submittedAt = row.optString("submitted_at"),
                        updatedAt = row.optString("updated_at"),
                        evidence = evidence,
                        events = claimEvents
                    )
                )
            }
        }
        return OwnOrderShipmentSnapshot(fallbackOrderId, shipment, events, attempts, trackingEvents, claims)
    }

    override suspend fun fetchOrderFulfilment(orderId: String): OwnOrderFulfilmentSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_fulfilment",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapFulfilmentSnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun startOrderPicking(orderId: String): OwnOrderFulfilmentSnapshot =
        executeFulfilmentRpc(
            "/rest/v1/rpc/admin_start_own_order_picking",
            JSONObject().put("p_order_id", orderId),
            orderId
        )

    override suspend fun updatePickedQuantity(
        orderId: String,
        orderItemId: String,
        quantity: Int,
        expectedVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(quantity >= 0 && expectedVersion >= 0 && reason.length <= 2000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_update_own_order_picked_quantity",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_order_item_id", orderItemId)
                .put("p_picked_quantity", quantity)
                .put("p_expected_version", expectedVersion)
                .put("p_reason", reason.trim()),
            orderId
        )
    }

    override suspend fun updatePackCheck(
        orderId: String,
        checkKey: String,
        checked: Boolean,
        expectedVersion: Long,
        note: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedVersion >= 0 && note.length <= 1000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_update_own_order_pack_check",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_check_key", checkKey)
                .put("p_checked", checked)
                .put("p_expected_version", expectedVersion)
                .put("p_note", note.trim()),
            orderId
        )
    }

    override suspend fun recordOrderQc(
        orderId: String,
        passed: Boolean,
        expectedVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedVersion >= 0 && reason.isNotBlank() && reason.length <= 2000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_record_own_order_qc",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_passed", passed)
                .put("p_expected_version", expectedVersion)
                .put("p_reason", reason.trim()),
            orderId
        )
    }

    override suspend fun completeOrderPacking(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedFulfilmentVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedLifecycleVersion >= 0 && expectedFulfilmentVersion >= 0)
        require(reason.isNotBlank() && reason.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_complete_own_order_packing",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_fulfilment_version", expectedFulfilmentVersion)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body).optJSONObject("fulfilment") ?: JSONObject()
        return mapFulfilmentSnapshot(payload, orderId)
    }

    private suspend fun executeFulfilmentRpc(
        path: String,
        body: JSONObject,
        orderId: String
    ): OwnOrderFulfilmentSnapshot {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = path, body = body.toString())
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapFulfilmentSnapshot(JSONObject(response.body), orderId)
    }

    private fun mapFulfilmentSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderFulfilmentSnapshot {
        val itemsJson = payload.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (index in 0 until itemsJson.length()) {
                val row = itemsJson.optJSONObject(index) ?: continue
                val itemId = row.optString("order_item_id").trim()
                if (itemId.isBlank()) continue
                add(
                    OwnOrderFulfilmentItem(
                        orderItemId = itemId,
                        productId = row.optString("product_id").trim(),
                        productTitle = row.optString("product_title").trim(),
                        expectedQuantity = row.optInt("expected_quantity", 0).coerceAtLeast(0),
                        pickedQuantity = row.optInt("picked_quantity", 0).coerceAtLeast(0),
                        qcStatus = row.optString("qc_status").trim(),
                        qcNote = row.optString("qc_note").trim(),
                        pickedAt = row.optString("picked_at").trim(),
                        qcAt = row.optString("qc_at").trim()
                    )
                )
            }
        }
        val checksJson = payload.optJSONArray("checks") ?: JSONArray()
        val checks = buildList {
            for (index in 0 until checksJson.length()) {
                val row = checksJson.optJSONObject(index) ?: continue
                val key = row.optString("check_key").trim()
                if (key.isBlank()) continue
                add(
                    OwnOrderPackCheck(
                        checkKey = key,
                        label = row.optString("label").trim(),
                        required = row.optBoolean("required", true),
                        checked = row.optBoolean("checked", false),
                        note = row.optString("note").trim(),
                        checkedAt = row.optString("checked_at").trim()
                    )
                )
            }
        }
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val row = eventsJson.optJSONObject(index) ?: continue
                val eventId = row.optString("event_id").trim()
                if (eventId.isBlank()) continue
                add(
                    OwnOrderFulfilmentEvent(
                        eventId = eventId,
                        eventType = row.optString("event_type").trim(),
                        orderItemId = row.optString("order_item_id").trim(),
                        checkKey = row.optString("check_key").trim(),
                        actorId = row.optString("actor_id").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnOrderFulfilmentSnapshot(
            orderId = payload.optString("order_id", fallbackOrderId),
            phase = payload.optString("phase", "not_started").trim(),
            version = payload.optLong("version", 0L).coerceAtLeast(0L),
            items = items,
            checks = checks,
            events = events
        )
    }

    private fun decimalOrZero(row: JSONObject, key: String): BigDecimal {
        val value = row.opt(key)
        return if (value == null || value == JSONObject.NULL) BigDecimal.ZERO
        else runCatching { BigDecimal(value.toString()) }.getOrDefault(BigDecimal.ZERO)
    }

    override suspend fun fetchOrderLifecycle(orderId: String): OwnOrderLifecycleSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_lifecycle",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapLifecycleSnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun transitionOrderStatus(
        orderId: String,
        expectedStatus: String,
        expectedVersion: Long,
        nextStatus: String,
        reason: String
    ): OwnOrderLifecycleSnapshot {
        require(orderId.isNotBlank() && expectedStatus.isNotBlank() && nextStatus.isNotBlank()) {
            "অর্ডার ও status নির্বাচন করুন।"
        }
        require(expectedVersion >= 0) { "Lifecycle version invalid." }
        require(reason.isNotBlank() && reason.length <= 2000) { "Status পরিবর্তনের কারণ লিখুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_own_order_status",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_status", expectedStatus)
                    .put("p_expected_version", expectedVersion)
                    .put("p_next_status", nextStatus)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderLifecycle(orderId)
    }

    private fun mapLifecycleSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderLifecycleSnapshot {
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val row = eventsJson.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderLifecycleEvent(
                        eventId = id,
                        fromStatus = row.optString("from_status").trim(),
                        toStatus = row.optString("to_status").trim(),
                        eventType = row.optString("event_type").trim(),
                        version = row.optLong("version", 0L).coerceAtLeast(0L),
                        reason = row.optString("reason").trim(),
                        actorId = row.optString("actor_id").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnOrderLifecycleSnapshot(
            orderId = payload.optString("order_id", fallbackOrderId),
            status = payload.optString("status").trim(),
            version = payload.optLong("version", 0L).coerceAtLeast(0L),
            canTransition = payload.optBoolean("can_transition", false),
            events = events
        )
    }

    override suspend fun fetchOrderStockSnapshot(orderId: String): OwnOrderStockSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_stock_reservations",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        return OwnOrderStockSnapshot(
            orderId = payload.optString("order_id", orderId),
            reservations = mapReservations(payload.optJSONArray("reservations")),
            events = mapReservationEvents(payload.optJSONArray("events")),
            stock = mapStockAvailability(payload.optJSONArray("stock_projection"))
            binReleaseEvents = mapBinReleaseEvents(payload.optJSONArray("bin_release_events"))
        )
    }

    private fun mapReservations(rows: JSONArray?): List<OwnOrderStockReservation> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("reservation_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockReservation(
                        reservationId = id,
                        orderItemId = row.optString("order_item_id").trim(),
                        productId = row.optString("product_id").trim(),
                        productTitle = row.optString("product_title").trim(),
                        quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                        status = row.optString("status").trim(),
                        expiresAt = row.optString("expires_at").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
    }

    private fun mapReservationEvents(rows: JSONArray?): List<OwnOrderStockEvent> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockEvent(
                        eventId = id,
                        reservationId = row.optString("reservation_id").trim(),
                        eventType = row.optString("event_type").trim(),
                        quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                        actorId = row.optString("actor_id").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
    }

    private fun mapStockAvailability(rows: JSONArray?): List<OwnOrderStockAvailability> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("product_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockAvailability(
                        productId = id,
                        productTitle = row.optString("product_title").trim(),
                        onHand = row.optInt("on_hand", 0).coerceAtLeast(0),
                        reserved = row.optInt("reserved", 0).coerceAtLeast(0),
                        available = row.optInt("available", 0).coerceAtLeast(0)
                    )
                )
            }
        }
    }

    override suspend fun reserveOrderStock(
        orderId: String,
        ttlMinutes: Int
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        require(ttlMinutes in 5..1440) { "Reservation TTL ৫ মিনিট থেকে ২৪ ঘণ্টার মধ্যে হতে হবে।" }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_reserve_own_order_stock",
            body = JSONObject().put("p_order_id", orderId).put("p_ttl_minutes", ttlMinutes)
        )
    }

    override suspend fun releaseOrderStock(
        orderId: String,
        reason: String
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        require(reason.isNotBlank() && reason.length <= 2000) { "রিলিজের কারণ লিখুন।" }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_release_own_order_stock",
            body = JSONObject().put("p_order_id", orderId).put("p_reason", reason.trim())
        )
    }

    override suspend fun consumeOrderStock(
        orderId: String,
        assignments: List<OwnOrderBinAssignment>
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank() && assignments.isNotEmpty())
        val rows = JSONArray()
        assignments.forEach { assignment ->
            require(assignment.productId.isNotBlank() && assignment.quantity > 0)
            require(UUID.fromString(assignment.binId).toString() == assignment.binId.lowercase())
            rows.put(JSONObject()
                .put("product_id", assignment.productId)
                .put("bin_id", assignment.binId)
                .put("quantity", assignment.quantity))
        }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_consume_own_order_stock_with_bins",
            body = JSONObject().put("p_order_id", orderId).put("p_bin_assignments", rows)
        )
    }

    private suspend fun executeStockOperation(
        path: String,
        body: JSONObject
    ): OwnOrderStockOperationResult {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = path,
                body = body.toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val status = payload.optString("status").trim().ifBlank {
            if (path.endsWith("release_own_order_stock")) "released" else "completed"
        }
        val affected = when {
            payload.has("reservation_count") -> payload.optInt("reservation_count", 0)
            payload.has("released_count") -> payload.optInt("released_count", 0)
            payload.has("product_count") -> payload.optInt("product_count", 0)
            else -> 0
        }
        return OwnOrderStockOperationResult(
            status = status,
            affectedCount = affected,
            message = when (status) {
                "already_reserved" -> "এই অর্ডারের সক্রিয় reservation আগে থেকেই আছে।"
                "reserved" -> "স্টক reservation তৈরি হয়েছে।"
                "released" -> "${affected}টি reservation release হয়েছে।"
                "consumed" -> "${affected}টি পণ্যের reserved stock inventory থেকে কাটা হয়েছে।"
                else -> "Own Business stock operation সম্পন্ন হয়েছে।"
            }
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
        const val SEARCH_ORDERS_RPC = "/rest/v1/rpc/admin_search_own_orders?select=*"
        const val ORDER_OPERATIONS_RPC = "/rest/v1/rpc/admin_get_own_order_operations"
        const val UPDATE_ORDER_OPERATIONS_RPC = "/rest/v1/rpc/admin_update_own_order_operations"
        const val ADD_ORDER_INTERNAL_NOTE_RPC = "/rest/v1/rpc/admin_add_own_order_internal_note"
        const val ORDER_SLA_RPC = "/rest/v1/rpc/admin_get_own_order_sla"
        const val SET_ORDER_SLA_RPC = "/rest/v1/rpc/admin_set_own_order_sla"
        const val ESCALATE_ORDER_SLA_RPC = "/rest/v1/rpc/admin_escalate_own_order_sla"
        const val RESOLVE_ORDER_SLA_RPC = "/rest/v1/rpc/admin_resolve_own_order_sla"
        const val ORDER_SLA_QUEUE_RPC = "/rest/v1/rpc/admin_get_own_order_sla_queue"
        const val PREVIEW_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_preview_own_order_bulk_operation"
        const val APPLY_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_apply_own_order_bulk_operation"
        const val GET_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_get_own_order_bulk_operation"
        const val LIST_ORDER_BULK_OPERATION_HISTORY_RPC = "/rest/v1/rpc/admin_list_own_order_bulk_operations"
        const val EXPORT_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_export_own_order_bulk_operation"
        const val DELIVERY_EXCEPTION_QUEUE_RPC = "/rest/v1/rpc/admin_list_own_delivery_exceptions"
        const val PREPARE_ORDER_ATTACHMENT_RPC = "/rest/v1/rpc/admin_prepare_own_order_attachment"
        const val COMPLETE_ORDER_ATTACHMENT_RPC = "/rest/v1/rpc/admin_complete_own_order_attachment"
        const val LIST_ORDER_ATTACHMENTS_RPC = "/rest/v1/rpc/admin_list_own_order_attachments"
        const val GET_ORDER_ATTACHMENT_DOWNLOAD_RPC = "/rest/v1/rpc/admin_get_own_order_attachment_download"
        const val RECORD_ORDER_ATTACHMENT_DOWNLOAD_RPC = "/rest/v1/rpc/admin_record_own_order_attachment_download"
        const val EXPORT_OWN_ORDERS_RPC = "/rest/v1/rpc/admin_export_own_orders"
        const val SEARCH_ORDERS_V2_RPC = "/rest/v1/rpc/admin_search_own_orders_v2?select=*"
        const val LIST_OWN_ORDER_SAVED_VIEWS_RPC = "/rest/v1/rpc/admin_list_own_order_saved_views"
        const val SAVE_OWN_ORDER_SAVED_VIEW_RPC = "/rest/v1/rpc/admin_save_own_order_saved_view"
        const val DELETE_OWN_ORDER_SAVED_VIEW_RPC = "/rest/v1/rpc/admin_delete_own_order_saved_view"
        const val PAGE_SIZE = 500
    }
}
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        packageId: String,
        expectedPackageVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() &&
            expectedLifecycleVersion > 0L && expectedShipmentVersion > 0L && expectedPackageVersion > 0L)
        require(outcome in setOf("delivered", "failed", "recipient_unavailable", "address_issue", "refused", "return_to_origin"))
        require(recipientName.trim().length <= 150 && receiverPhone.trim().length <= 32 &&
            evidenceReference.trim().length <= 500 && note.trim().length <= 2000 && reason.trim().length in 1..2000)
        require(outcome != "delivered" || (recipientName.trim().isNotBlank() && evidenceReference.trim().isNotBlank()))
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_delivery_attempt",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_outcome", outcome)
                    .put("p_recipient_name", recipientName.trim())
                    .put("p_receiver_phone", receiverPhone.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_note", note.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnPackageTrackingEvent(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String,
        occurredAt: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && packageId.isNotBlank() && expectedPackageVersion > 0L)
        require(eventType in setOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit", "out_for_delivery",
            "delivery_failed", "delivery_exception", "delivered", "returned_to_origin", "other"
        ))
        require(eventLocation.trim().length <= 180 && description.trim().length in 1..2000 && occurredAt.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_package_tracking_event",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_package_id", packageId)
                    .put("p_expected_package_version", expectedPackageVersion)
                    .put("p_event_type", eventType)
                    .put("p_event_location", eventLocation.trim())
                    .put("p_description", description.trim())
                    .put("p_occurred_at", occurredAt)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun addOwnShipmentPackages(
        orderId: String,
        expectedShipmentVersion: Long,
        packages: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft>,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedShipmentVersion > 0L)
        require(packages.isNotEmpty() && packages.size <= 19 && reason.trim().length in 3..2000)
        require(packages.all {
            it.packageLabel.trim().length in 1..120 && it.trackingReference.trim().length <= 160 &&
                listOfNotNull(it.weightGrams,it.lengthMm,it.widthMm,it.heightMm).all { value -> value > 0 }
        })
        val rows = JSONArray()
        packages.forEach { item ->
            rows.put(
                JSONObject()
                    .put("package_label", item.packageLabel.trim())
                    .put("tracking_reference", item.trackingReference.trim())
                    .put("weight_grams", item.weightGrams ?: JSONObject.NULL)
                    .put("length_mm", item.lengthMm ?: JSONObject.NULL)
                    .put("width_mm", item.widthMm ?: JSONObject.NULL)
                    .put("height_mm", item.heightMm ?: JSONObject.NULL)
            )
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_add_own_order_shipment_packages",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_packages", rows)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnShipmentTrackingEvent(
        orderId: String,
        expectedShipmentVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedShipmentVersion > 0L)
        require(eventType in setOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit", "out_for_delivery",
            "delivery_failed", "delivery_exception", "delivered", "returned_to_origin", "other"
        ))
        require(eventLocation.length <= 180 && description.trim().length in 1..2000)
        val occurredAt = java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US
        ).format(java.util.Date())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_shipment_tracking_event",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_event_type", eventType)
                    .put("p_event_location", eventLocation.trim())
                    .put("p_description", description.trim())
                    .put("p_occurred_at", occurredAt)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun updateOwnOrderDeliveryDestination(
        orderId: String,
        expectedVersion: Long,
        district: String,
        area: String,
        postalCode: String,
        reason: String
    ): OwnOrderDetail {
        require(orderId.isNotBlank() && expectedVersion > 0L)
        require(district.trim().length in 2..100 && area.trim().length <= 120 &&
            postalCode.trim().length <= 20 && reason.trim().length in 3..1000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_update_own_order_delivery_destination",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_expected_destination_version", expectedVersion)
                    .put("p_delivery_district", district.trim())
                    .put("p_delivery_area", area.trim())
                    .put("p_delivery_postal_code", postalCode.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderDetail(orderId)
    }

    override suspend fun createOwnCourierClaim(
        orderId: String,
        shipmentId: String,
        claimType: String,
        requestedAmount: BigDecimal,
        currencyCode: String,
        reason: String,
        evidenceAttachmentIds: List<String>
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && shipmentId.isNotBlank())
        require(claimType in setOf("lost_parcel", "damaged_parcel"))
        require(requestedAmount > BigDecimal.ZERO && requestedAmount.scale() <= 2)
        require(currencyCode.matches(Regex("^[A-Z]{3}$")))
        require(reason.trim().length in 3..2000 && evidenceAttachmentIds.size in 1..10)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_courier_claim",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_order_id", orderId)
                    .put("p_shipment_id", shipmentId)
                    .put("p_claim_type", claimType)
                    .put("p_requested_amount", requestedAmount.toPlainString())
                    .put("p_currency_code", currencyCode)
                    .put("p_reason", reason.trim())
                    .put("p_evidence_attachment_ids", JSONArray(evidenceAttachmentIds))
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun transitionOwnCourierClaim(
        orderId: String,
        claimId: String,
        expectedVersion: Long,
        targetStatus: String,
        approvedAmount: BigDecimal?,
        decisionNote: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && claimId.isNotBlank() && expectedVersion > 0L)
        require(targetStatus in setOf("under_review", "approved", "rejected"))
        require(decisionNote.trim().length in 3..2000)
        require(if (targetStatus == "approved") approvedAmount != null && approvedAmount > BigDecimal.ZERO &&
            approvedAmount.scale() <= 2 else approvedAmount == null)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_own_courier_claim",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_claim_id", claimId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_target_status", targetStatus)
                    .put("p_approved_amount", approvedAmount?.toPlainString() ?: JSONObject.NULL)
                    .put("p_decision_note", decisionNote.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordOwnCourierClaimRecovery(
        orderId: String,
        claimId: String,
        expectedVersion: Long,
        recoveredAmount: BigDecimal,
        reference: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && claimId.isNotBlank() && expectedVersion > 0L)
        require(recoveredAmount > BigDecimal.ZERO && recoveredAmount.scale() <= 2)
        require(reference.trim().length in 1..200 && reason.trim().length in 3..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_courier_claim_recovery",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_claim_id", claimId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_recovered_amount", recoveredAmount.toPlainString())
                    .put("p_reference", reference.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderShipment(orderId)
    }

    override suspend fun recordDeliveryAttempt(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedLifecycleVersion >= 0 && expectedShipmentVersion >= 1)
        require(outcome in setOf(
            "delivered", "failed", "recipient_unavailable",
            "address_issue", "refused", "return_to_origin"
        ))
        require(reason.isNotBlank() && reason.length <= 2000)
        require(recipientName.length <= 150 && receiverPhone.length <= 32)
        require(evidenceReference.length <= 500 && note.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_delivery_attempt_with_attachment",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_outcome", outcome)
                    .put("p_recipient_name", recipientName.trim())
                    .put("p_receiver_phone", receiverPhone.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .put("p_attachment_id", runCatching { java.util.UUID.fromString(evidenceReference.trim().removePrefix("attachment:")).toString() }.getOrNull() ?: JSONObject.NULL)
                    .put("p_note", note.trim())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val snapshot = JSONObject(response.body).optJSONObject("shipment_snapshot") ?: JSONObject()
        return mapShipmentSnapshot(snapshot, orderId)
    }

    override suspend fun dispatchOwnOrderShipment(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedShipmentVersion: Long,
        reason: String,
        evidenceReference: String
    ): OwnOrderShipmentSnapshot {
        require(orderId.isNotBlank() && expectedLifecycleVersion >= 0 && expectedShipmentVersion >= 1)
        require(reason.isNotBlank() && reason.length <= 2000 && evidenceReference.length <= 500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_dispatch_own_order_shipment",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_shipment_version", expectedShipmentVersion)
                    .put("p_dispatch_reason", reason.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapShipmentSnapshot(JSONObject(response.body), orderId)
    }

    private fun mapShipmentSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderShipmentSnapshot {
        val row = payload.optJSONObject("shipment")
        val shipment = row?.let {
            val id = it.optString("shipment_id").trim()
            if (id.isBlank()) null else OwnOrderShipment(
                shipmentId = id,
                orderId = it.optString("order_id", fallbackOrderId),
                carrierType = it.optString("carrier_type").trim(),
                carrierName = it.optString("carrier_name").trim(),
                carrierContact = it.optString("carrier_contact").trim(),
                trackingReference = it.optString("tracking_reference").trim(),
                trackingUrl = it.optString("tracking_url").trim(),
                dispatchNote = it.optString("dispatch_note").trim(),
                dispatchEvidenceReference = it.optString("dispatch_evidence_reference").trim(),
                status = it.optString("status").trim(),
                version = it.optLong("version", 0L).coerceAtLeast(0L),
                dispatchedAt = it.optString("dispatched_at").trim(),
                deliveredAt = it.optString("delivered_at").trim(),
                deliveryProofReference = it.optString("delivery_proof_reference").trim(),
                receivedBy = it.optString("received_by").trim(),
                deliveryProofAttachmentId = it.optString("delivery_proof_attachment_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierId = it.optString("courier_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierCoverageId = it.optString("courier_coverage_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty(),
                courierSnapshot = it.optJSONObject("courier_snapshot")?.toString().orEmpty(),
                courierCoverageSnapshot = it.optJSONObject("courier_coverage_snapshot")?.toString().orEmpty()
            )
        }
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val event = eventsJson.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderShipmentEvent(
                        eventId = id,
                        eventType = event.optString("event_type").trim(),
                        actorId = event.optString("actor_id").trim(),
                        reason = event.optString("reason").trim(),
                        createdAt = event.optString("created_at").trim()
                    )
                )
            }
        }
        val attemptsJson = payload.optJSONArray("attempts") ?: JSONArray()
        val attempts = buildList {
            for (index in 0 until attemptsJson.length()) {
                val attempt = attemptsJson.optJSONObject(index) ?: continue
                val id = attempt.optString("attempt_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderDeliveryAttempt(
                        attemptId = id,
                        attemptNumber = attempt.optInt("attempt_number", 0).coerceAtLeast(0),
                        outcome = attempt.optString("outcome").trim(),
                        recipientName = attempt.optString("recipient_name").trim(),
                        receiverPhone = attempt.optString("receiver_phone").trim(),
                        evidenceReference = attempt.optString("evidence_reference").trim(),
                        note = attempt.optString("note").trim(),
                        reason = attempt.optString("reason").trim(),
                        actorId = attempt.optString("actor_id").trim(),
                        attemptedAt = attempt.optString("attempted_at").trim(),
                        evidenceAttachmentId = attempt.optString("evidence_attachment_id").takeIf { value -> value.isNotBlank() && value != "null" }.orEmpty()
                    )
                )
            }
        }
        val trackingJson = payload.optJSONArray("tracking_events") ?: JSONArray()
        val trackingEvents = buildList {
            for (index in 0 until trackingJson.length()) {
                val event = trackingJson.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentTrackingEvent(
                        eventId = id,
                        source = event.optString("source").trim(),
                        providerEventId = event.optString("provider_event_id").trim(),
                        eventType = event.optString("event_type").trim(),
                        eventLocation = event.optString("event_location").trim(),
                        description = event.optString("description").trim(),
                        occurredAt = event.optString("occurred_at").trim(),
                        recordedAt = event.optString("recorded_at").trim()
                    )
                )
            }
        }
        val claimsJson = payload.optJSONArray("courier_claims") ?: JSONArray()
        val claims = buildList {
            for (index in 0 until claimsJson.length()) {
                val item = claimsJson.optJSONObject(index) ?: continue
                val row = item.optJSONObject("claim") ?: continue
                val claimId = row.optString("id").trim()
                if (claimId.isBlank()) continue
                val evidenceJson = item.optJSONArray("evidence") ?: JSONArray()
                val evidence = buildList {
                    for (evidenceIndex in 0 until evidenceJson.length()) {
                        val evidenceRow = evidenceJson.optJSONObject(evidenceIndex) ?: continue
                        val attachmentId = evidenceRow.optString("attachment_id").trim()
                        if (attachmentId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaimEvidence(
                                attachmentId = attachmentId,
                                fileName = evidenceRow.optString("file_name"),
                                mimeType = evidenceRow.optString("mime_type"),
                                byteSize = evidenceRow.optLong("byte_size"),
                                sha256 = evidenceRow.optString("sha256"),
                                uploadedAt = evidenceRow.optString("uploaded_at")
                            )
                        )
                    }
                }
                val claimEventsJson = item.optJSONArray("events") ?: JSONArray()
                val claimEvents = buildList {
                    for (eventIndex in 0 until claimEventsJson.length()) {
                        val event = claimEventsJson.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("event_id").trim()
                        if (eventId.isBlank()) continue
                        add(
                            com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaimEvent(
                                eventId = eventId,
                                eventType = event.optString("event_type"),
                                reason = event.optString("reason"),
                                actorId = event.optString("actor_id"),
                                createdAt = event.optString("created_at")
                            )
                        )
                    }
                }
                add(
                    com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim(
                        id = claimId,
                        claimCode = row.optString("claim_code"),
                        orderId = row.optString("order_id"),
                        shipmentId = row.optString("shipment_id"),
                        courierId = row.optString("courier_id"),
                        claimType = row.optString("claim_type"),
                        status = row.optString("status"),
                        requestedAmount = BigDecimal(row.optString("requested_amount", "0")),
                        approvedAmount = row.optString("approved_amount").takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) },
                        recoveredAmount = BigDecimal(row.optString("recovered_amount", "0")),
                        currencyCode = row.optString("currency_code"),
                        reason = row.optString("reason"),
                        decisionNote = row.optString("decision_note"),
                        version = row.optLong("version"),
                        submittedAt = row.optString("submitted_at"),
                        updatedAt = row.optString("updated_at"),
                        evidence = evidence,
                        events = claimEvents
                    )
                )
            }
        }
        return OwnOrderShipmentSnapshot(fallbackOrderId, shipment, events, attempts, trackingEvents, claims)
    }

    override suspend fun fetchOrderFulfilment(orderId: String): OwnOrderFulfilmentSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_fulfilment",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapFulfilmentSnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun startOrderPicking(orderId: String): OwnOrderFulfilmentSnapshot =
        executeFulfilmentRpc(
            "/rest/v1/rpc/admin_start_own_order_picking",
            JSONObject().put("p_order_id", orderId),
            orderId
        )

    override suspend fun updatePickedQuantity(
        orderId: String,
        orderItemId: String,
        quantity: Int,
        expectedVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(quantity >= 0 && expectedVersion >= 0 && reason.length <= 2000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_update_own_order_picked_quantity",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_order_item_id", orderItemId)
                .put("p_picked_quantity", quantity)
                .put("p_expected_version", expectedVersion)
                .put("p_reason", reason.trim()),
            orderId
        )
    }

    override suspend fun updatePackCheck(
        orderId: String,
        checkKey: String,
        checked: Boolean,
        expectedVersion: Long,
        note: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedVersion >= 0 && note.length <= 1000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_update_own_order_pack_check",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_check_key", checkKey)
                .put("p_checked", checked)
                .put("p_expected_version", expectedVersion)
                .put("p_note", note.trim()),
            orderId
        )
    }

    override suspend fun recordOrderQc(
        orderId: String,
        passed: Boolean,
        expectedVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedVersion >= 0 && reason.isNotBlank() && reason.length <= 2000)
        return executeFulfilmentRpc(
            "/rest/v1/rpc/admin_record_own_order_qc",
            JSONObject()
                .put("p_order_id", orderId)
                .put("p_passed", passed)
                .put("p_expected_version", expectedVersion)
                .put("p_reason", reason.trim()),
            orderId
        )
    }

    override suspend fun completeOrderPacking(
        orderId: String,
        expectedLifecycleVersion: Long,
        expectedFulfilmentVersion: Long,
        reason: String
    ): OwnOrderFulfilmentSnapshot {
        require(expectedLifecycleVersion >= 0 && expectedFulfilmentVersion >= 0)
        require(reason.isNotBlank() && reason.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_complete_own_order_packing",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_lifecycle_version", expectedLifecycleVersion)
                    .put("p_expected_fulfilment_version", expectedFulfilmentVersion)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body).optJSONObject("fulfilment") ?: JSONObject()
        return mapFulfilmentSnapshot(payload, orderId)
    }

    private suspend fun executeFulfilmentRpc(
        path: String,
        body: JSONObject,
        orderId: String
    ): OwnOrderFulfilmentSnapshot {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = path, body = body.toString())
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapFulfilmentSnapshot(JSONObject(response.body), orderId)
    }

    private fun mapFulfilmentSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderFulfilmentSnapshot {
        val itemsJson = payload.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (index in 0 until itemsJson.length()) {
                val row = itemsJson.optJSONObject(index) ?: continue
                val itemId = row.optString("order_item_id").trim()
                if (itemId.isBlank()) continue
                add(
                    OwnOrderFulfilmentItem(
                        orderItemId = itemId,
                        productId = row.optString("product_id").trim(),
                        productTitle = row.optString("product_title").trim(),
                        expectedQuantity = row.optInt("expected_quantity", 0).coerceAtLeast(0),
                        pickedQuantity = row.optInt("picked_quantity", 0).coerceAtLeast(0),
                        qcStatus = row.optString("qc_status").trim(),
                        qcNote = row.optString("qc_note").trim(),
                        pickedAt = row.optString("picked_at").trim(),
                        qcAt = row.optString("qc_at").trim()
                    )
                )
            }
        }
        val checksJson = payload.optJSONArray("checks") ?: JSONArray()
        val checks = buildList {
            for (index in 0 until checksJson.length()) {
                val row = checksJson.optJSONObject(index) ?: continue
                val key = row.optString("check_key").trim()
                if (key.isBlank()) continue
                add(
                    OwnOrderPackCheck(
                        checkKey = key,
                        label = row.optString("label").trim(),
                        required = row.optBoolean("required", true),
                        checked = row.optBoolean("checked", false),
                        note = row.optString("note").trim(),
                        checkedAt = row.optString("checked_at").trim()
                    )
                )
            }
        }
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val row = eventsJson.optJSONObject(index) ?: continue
                val eventId = row.optString("event_id").trim()
                if (eventId.isBlank()) continue
                add(
                    OwnOrderFulfilmentEvent(
                        eventId = eventId,
                        eventType = row.optString("event_type").trim(),
                        orderItemId = row.optString("order_item_id").trim(),
                        checkKey = row.optString("check_key").trim(),
                        actorId = row.optString("actor_id").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnOrderFulfilmentSnapshot(
            orderId = payload.optString("order_id", fallbackOrderId),
            phase = payload.optString("phase", "not_started").trim(),
            version = payload.optLong("version", 0L).coerceAtLeast(0L),
            items = items,
            checks = checks,
            events = events
        )
    }

    private fun decimalOrZero(row: JSONObject, key: String): BigDecimal {
        val value = row.opt(key)
        return if (value == null || value == JSONObject.NULL) BigDecimal.ZERO
        else runCatching { BigDecimal(value.toString()) }.getOrDefault(BigDecimal.ZERO)
    }

    override suspend fun fetchOrderLifecycle(orderId: String): OwnOrderLifecycleSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_lifecycle",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return mapLifecycleSnapshot(JSONObject(response.body), orderId)
    }

    override suspend fun transitionOrderStatus(
        orderId: String,
        expectedStatus: String,
        expectedVersion: Long,
        nextStatus: String,
        reason: String
    ): OwnOrderLifecycleSnapshot {
        require(orderId.isNotBlank() && expectedStatus.isNotBlank() && nextStatus.isNotBlank()) {
            "অর্ডার ও status নির্বাচন করুন।"
        }
        require(expectedVersion >= 0) { "Lifecycle version invalid." }
        require(reason.isNotBlank() && reason.length <= 2000) { "Status পরিবর্তনের কারণ লিখুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_transition_own_order_status",
                body = JSONObject()
                    .put("p_order_id", orderId)
                    .put("p_expected_status", expectedStatus)
                    .put("p_expected_version", expectedVersion)
                    .put("p_next_status", nextStatus)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return fetchOrderLifecycle(orderId)
    }

    private fun mapLifecycleSnapshot(
        payload: JSONObject,
        fallbackOrderId: String
    ): OwnOrderLifecycleSnapshot {
        val eventsJson = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val row = eventsJson.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderLifecycleEvent(
                        eventId = id,
                        fromStatus = row.optString("from_status").trim(),
                        toStatus = row.optString("to_status").trim(),
                        eventType = row.optString("event_type").trim(),
                        version = row.optLong("version", 0L).coerceAtLeast(0L),
                        reason = row.optString("reason").trim(),
                        actorId = row.optString("actor_id").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnOrderLifecycleSnapshot(
            orderId = payload.optString("order_id", fallbackOrderId),
            status = payload.optString("status").trim(),
            version = payload.optLong("version", 0L).coerceAtLeast(0L),
            canTransition = payload.optBoolean("can_transition", false),
            events = events
        )
    }

    override suspend fun fetchOrderStockSnapshot(orderId: String): OwnOrderStockSnapshot {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_order_stock_reservations",
                body = JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        return OwnOrderStockSnapshot(
            orderId = payload.optString("order_id", orderId),
            reservations = mapReservations(payload.optJSONArray("reservations")),
            events = mapReservationEvents(payload.optJSONArray("events")),
            stock = mapStockAvailability(payload.optJSONArray("stock_projection"))
            binReleaseEvents = mapBinReleaseEvents(payload.optJSONArray("bin_release_events"))
        )
    }

    private fun mapReservations(rows: JSONArray?): List<OwnOrderStockReservation> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("reservation_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockReservation(
                        reservationId = id,
                        orderItemId = row.optString("order_item_id").trim(),
                        productId = row.optString("product_id").trim(),
                        productTitle = row.optString("product_title").trim(),
                        quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                        status = row.optString("status").trim(),
                        expiresAt = row.optString("expires_at").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
    }

    private fun mapReservationEvents(rows: JSONArray?): List<OwnOrderStockEvent> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockEvent(
                        eventId = id,
                        reservationId = row.optString("reservation_id").trim(),
                        eventType = row.optString("event_type").trim(),
                        quantity = row.optInt("quantity", 0).coerceAtLeast(0),
                        actorId = row.optString("actor_id").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at").trim()
                    )
                )
            }
        }
    }

    private fun mapStockAvailability(rows: JSONArray?): List<OwnOrderStockAvailability> {
        if (rows == null) return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("product_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnOrderStockAvailability(
                        productId = id,
                        productTitle = row.optString("product_title").trim(),
                        onHand = row.optInt("on_hand", 0).coerceAtLeast(0),
                        reserved = row.optInt("reserved", 0).coerceAtLeast(0),
                        available = row.optInt("available", 0).coerceAtLeast(0)
                    )
                )
            }
        }
    }

    override suspend fun reserveOrderStock(
        orderId: String,
        ttlMinutes: Int
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        require(ttlMinutes in 5..1440) { "Reservation TTL ৫ মিনিট থেকে ২৪ ঘণ্টার মধ্যে হতে হবে।" }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_reserve_own_order_stock",
            body = JSONObject().put("p_order_id", orderId).put("p_ttl_minutes", ttlMinutes)
        )
    }

    override suspend fun releaseOrderStock(
        orderId: String,
        reason: String
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank()) { "অর্ডার নির্বাচন করুন।" }
        require(reason.isNotBlank() && reason.length <= 2000) { "রিলিজের কারণ লিখুন।" }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_release_own_order_stock",
            body = JSONObject().put("p_order_id", orderId).put("p_reason", reason.trim())
        )
    }

    override suspend fun consumeOrderStock(
        orderId: String,
        assignments: List<OwnOrderBinAssignment>
    ): OwnOrderStockOperationResult {
        require(orderId.isNotBlank() && assignments.isNotEmpty())
        val rows = JSONArray()
        assignments.forEach { assignment ->
            require(assignment.productId.isNotBlank() && assignment.quantity > 0)
            require(UUID.fromString(assignment.binId).toString() == assignment.binId.lowercase())
            rows.put(JSONObject()
                .put("product_id", assignment.productId)
                .put("bin_id", assignment.binId)
                .put("quantity", assignment.quantity))
        }
        return executeStockOperation(
            path = "/rest/v1/rpc/admin_consume_own_order_stock_with_bins",
            body = JSONObject().put("p_order_id", orderId).put("p_bin_assignments", rows)
        )
    }

    private suspend fun executeStockOperation(
        path: String,
        body: JSONObject
    ): OwnOrderStockOperationResult {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = path,
                body = body.toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val status = payload.optString("status").trim().ifBlank {
            if (path.endsWith("release_own_order_stock")) "released" else "completed"
        }
        val affected = when {
            payload.has("reservation_count") -> payload.optInt("reservation_count", 0)
            payload.has("released_count") -> payload.optInt("released_count", 0)
            payload.has("product_count") -> payload.optInt("product_count", 0)
            else -> 0
        }
        return OwnOrderStockOperationResult(
            status = status,
            affectedCount = affected,
            message = when (status) {
                "already_reserved" -> "এই অর্ডারের সক্রিয় reservation আগে থেকেই আছে।"
                "reserved" -> "স্টক reservation তৈরি হয়েছে।"
                "released" -> "${affected}টি reservation release হয়েছে।"
                "consumed" -> "${affected}টি পণ্যের reserved stock inventory থেকে কাটা হয়েছে।"
                else -> "Own Business stock operation সম্পন্ন হয়েছে।"
            }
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
        const val SEARCH_ORDERS_RPC = "/rest/v1/rpc/admin_search_own_orders?select=*"
        const val ORDER_OPERATIONS_RPC = "/rest/v1/rpc/admin_get_own_order_operations"
        const val UPDATE_ORDER_OPERATIONS_RPC = "/rest/v1/rpc/admin_update_own_order_operations"
        const val ADD_ORDER_INTERNAL_NOTE_RPC = "/rest/v1/rpc/admin_add_own_order_internal_note"
        const val ORDER_SLA_RPC = "/rest/v1/rpc/admin_get_own_order_sla"
        const val SET_ORDER_SLA_RPC = "/rest/v1/rpc/admin_set_own_order_sla"
        const val ESCALATE_ORDER_SLA_RPC = "/rest/v1/rpc/admin_escalate_own_order_sla"
        const val RESOLVE_ORDER_SLA_RPC = "/rest/v1/rpc/admin_resolve_own_order_sla"
        const val ORDER_SLA_QUEUE_RPC = "/rest/v1/rpc/admin_get_own_order_sla_queue"
        const val PREVIEW_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_preview_own_order_bulk_operation"
        const val APPLY_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_apply_own_order_bulk_operation"
        const val GET_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_get_own_order_bulk_operation"
        const val LIST_ORDER_BULK_OPERATION_HISTORY_RPC = "/rest/v1/rpc/admin_list_own_order_bulk_operations"
        const val EXPORT_ORDER_BULK_OPERATION_RPC = "/rest/v1/rpc/admin_export_own_order_bulk_operation"
        const val DELIVERY_EXCEPTION_QUEUE_RPC = "/rest/v1/rpc/admin_list_own_delivery_exceptions"
        const val PREPARE_ORDER_ATTACHMENT_RPC = "/rest/v1/rpc/admin_prepare_own_order_attachment"
        const val COMPLETE_ORDER_ATTACHMENT_RPC = "/rest/v1/rpc/admin_complete_own_order_attachment"
        const val LIST_ORDER_ATTACHMENTS_RPC = "/rest/v1/rpc/admin_list_own_order_attachments"
        const val GET_ORDER_ATTACHMENT_DOWNLOAD_RPC = "/rest/v1/rpc/admin_get_own_order_attachment_download"
        const val RECORD_ORDER_ATTACHMENT_DOWNLOAD_RPC = "/rest/v1/rpc/admin_record_own_order_attachment_download"
        const val EXPORT_OWN_ORDERS_RPC = "/rest/v1/rpc/admin_export_own_orders"
        const val SEARCH_ORDERS_V2_RPC = "/rest/v1/rpc/admin_search_own_orders_v2?select=*"
        const val LIST_OWN_ORDER_SAVED_VIEWS_RPC = "/rest/v1/rpc/admin_list_own_order_saved_views"
        const val SAVE_OWN_ORDER_SAVED_VIEW_RPC = "/rest/v1/rpc/admin_save_own_order_saved_view"
        const val DELETE_OWN_ORDER_SAVED_VIEW_RPC = "/rest/v1/rpc/admin_delete_own_order_saved_view"
        const val PAGE_SIZE = 500
    }
}
