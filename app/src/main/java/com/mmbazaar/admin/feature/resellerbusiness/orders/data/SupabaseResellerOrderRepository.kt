package com.mmbazaar.admin.feature.resellerbusiness.orders.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrder
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrderItem
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerCustomerCollection
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.util.UUID

class SupabaseResellerOrderRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) {
    suspend fun load(search: String, limit: Int, offset: Int): Page {
        require(limit in 1..100) { "Reseller order page size must be between 1 and 100." }
        require(offset >= 0) { "Reseller order page offset cannot be negative." }
        val args = JSONObject()
            .put("p_search", search.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_limit", limit)
            .put("p_offset", offset)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_get_reseller_orders", args.toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 401 || response.statusCode == 403)
                    "রিসেলার অর্ডার দেখার অনুমতি নেই।"
                else "রিসেলার অর্ডার লোড হয়নি (HTTP ${response.statusCode})।"
            )
        }
        val root = JSONObject(response.body)
        val rows = root.getJSONArray("items")
        val orders = (0 until rows.length()).map { index ->
            mapOrder(rows.getJSONObject(index))
        }
        val totalCount = root.requiredInt("total_count")
        val responseLimit = root.requiredInt("limit")
        val responseOffset = root.requiredInt("offset")
        require(totalCount >= 0) { "Reseller order response contains an invalid total_count." }
        require(responseLimit in 1..100) { "Reseller order response contains an invalid limit." }
        require(responseOffset >= 0) { "Reseller order response contains an invalid offset." }
        require(responseLimit == limit && responseOffset == offset) {
            "Reseller order response pagination does not match the requested page."
        }
        require(orders.size <= responseLimit && responseOffset + orders.size <= totalCount) {
            "Reseller order response contains rows outside its declared page or total."
        }
        return Page(
            orders = orders,
            totalCount = totalCount,
            limit = responseLimit,
            offset = responseOffset
        )
    }

    /**
     * Loads the complete filtered operational result for reporting. Pagination is bounded
     * and every response must agree on the snapshot count; partial exports are rejected.
     */
    suspend fun loadAll(
        search: String,
        pageSize: Int = 100,
        maxOrders: Int = 10_000
    ): List<ResellerOrder> {
        require(pageSize in 1..100) { "Reseller report page size must be between 1 and 100." }
        require(maxOrders in 1..50_000) { "Reseller report row limit is outside the supported range." }

        val first = load(search, pageSize, 0)
        val expectedTotal = first.totalCount
        require(expectedTotal <= maxOrders) {
            "রিপোর্টে $expectedTotal টি অর্ডার আছে; নিরাপদ এক্সপোর্ট সীমা $maxOrders। ফিল্টার সংকুচিত করুন।"
        }
        require(first.limit == pageSize && first.offset == 0) {
            "Reseller report pagination did not honor its initial page request."
        }
        val result = first.orders.toMutableList()
        val seenOrderIds = mutableSetOf<String>()
        require(result.all { it.id.isNotBlank() && seenOrderIds.add(it.id) }) {
            "Reseller report contains a missing or duplicate order identifier."
        }
        require(result.size <= expectedTotal) {
            "Reseller report returned more rows than its declared total."
        }
        if (result.size == expectedTotal) return result
        require(result.isNotEmpty()) {
            "Reseller report returned an empty first page before reaching its declared total."
        }

        var nextOffset = first.offset + first.orders.size
        while (result.size < expectedTotal) {
            val page = load(search, pageSize, nextOffset)
            require(page.totalCount == expectedTotal) {
                "Reseller report total changed during pagination; export was cancelled."
            }
            require(page.limit == pageSize && page.offset == nextOffset) {
                "Reseller report pagination returned an unexpected page boundary."
            }
            require(page.orders.isNotEmpty()) {
                "Reseller report returned an empty page before reaching its declared total."
            }
            require(page.orders.all { it.id.isNotBlank() && seenOrderIds.add(it.id) }) {
                "Reseller report changed during pagination and returned a duplicate or missing order."
            }
            result += page.orders
            require(result.size <= expectedTotal) {
                "Reseller report returned more rows than its declared total."
            }
            val advancedOffset = page.offset + page.orders.size
            require(advancedOffset > nextOffset) {
                "Reseller report pagination did not advance."
            }
            nextOffset = advancedOffset
        }
        require(result.size == expectedTotal) {
            "Reseller report is incomplete; expected $expectedTotal rows but received " + result.size + "."
        }
        return result
    }

    suspend fun recordCollection(
        orderId: String,
        amount: BigDecimal,
        paymentMethod: String,
        reference: String,
        note: String,
        clientRequestId: String
    ) {
        val args = JSONObject()
            .put("p_order_id", orderId)
            .put("p_amount", amount.toPlainString())
            .put("p_payment_method", paymentMethod)
            .put("p_reference", reference)
            .put("p_note", note)
            .put("p_client_request_id", clientRequestId)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_record_reseller_customer_collection", args.toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 401 || response.statusCode == 403)
                    "কাস্টমার কালেকশন রেকর্ড করার অনুমতি নেই।"
                else "কালেকশন রেকর্ড হয়নি (HTTP ${response.statusCode})।"
            )
        }
    }

    suspend fun reviewCollection(
        collectionEventId: String,
        decision: String,
        evidenceNote: String,
        clientRequestId: String
    ) {
        require(decision == "reconciled" || decision == "rejected")
        require(evidenceNote.trim().length in 3..2000)
        val args = JSONObject()
            .put("p_collection_event_id", collectionEventId)
            .put("p_decision", decision)
            .put("p_evidence_note", evidenceNote.trim())
            .put("p_client_request_id", clientRequestId)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_review_reseller_customer_collection", args.toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 401 || response.statusCode == 403)
                    "কালেকশন যাচাই করার অনুমতি নেই।"
                else "কালেকশন যাচাই সংরক্ষণ হয়নি (HTTP ${response.statusCode})।"
            )
        }
    }

    private fun mapOrder(json: JSONObject): ResellerOrder {
        val collectionRows = json.getJSONArray("collections")
        val collections = (0 until collectionRows.length()).map { index ->
            val item = collectionRows.getJSONObject(index)
            val amount = item.decimal("amount")
            require(amount > BigDecimal.ZERO) {
                "Reseller collection response contains an invalid amount."
            }
            ResellerCustomerCollection(
                id = item.optString("id"),
                amount = amount,
                paymentMethod = item.optString("payment_method"),
                reference = item.optString("reference"),
                note = item.optString("note"),
                receivedAt = item.optString("received_at"),
                verificationStatus = item.optString("verification_status", "pending_verification"),
                reviewedAt = item.optString("reviewed_at"),
                reviewedBy = item.optString("reviewed_by"),
                verificationNote = item.optString("verification_note")
            )
        }
        val itemRows = json.getJSONArray("items")
        val items = (0 until itemRows.length()).map { index ->
            val item = itemRows.getJSONObject(index)
            val quantity = item.requiredInt("quantity")
            require(quantity in 1..1000) {
                "Reseller order item response contains an invalid quantity."
            }
            ResellerOrderItem(
                id = item.optString("id"),
                catalogueProductId = item.optString("catalogue_product_id"),
                sourceSector = item.optString("source_sector"),
                sourceProductId = item.optString("source_product_id"),
                sourceSupplierId = item.optString("source_supplier_id").takeIf(String::isNotBlank),
                productTitle = item.optString("product_title"),
                quantity = quantity,
                sourceBasePriceSnapshot = item.decimal("source_base_price_snapshot"),
                resellerMarkupPercentSnapshot = item.decimal("reseller_markup_percent_snapshot"),
                customerPriceSnapshot = item.decimal("customer_price_snapshot"),
                deliveryChargeSnapshot = item.decimal("delivery_charge_snapshot"),
                productSubtotalSnapshot = item.decimal("product_subtotal_snapshot")
            )
        }
        require(items.isNotEmpty()) { "Reseller order response contains no item snapshots." }
        return ResellerOrder(
            id = json.optString("id"),
            resellerId = json.optString("reseller_id"),
            resellerName = json.optString("reseller_name"),
            resellerPhone = json.optString("reseller_phone"),
            submittedVia = json.optString("submitted_via"),
            customerName = json.optString("customer_name"),
            customerPhone = json.optString("customer_phone"),
            deliveryAddress = json.optString("delivery_address"),
            customerNote = json.optString("customer_note"),
            productSubtotal = json.decimal("product_subtotal"),
            deliveryChargeScopeSnapshot = json.optString("delivery_charge_scope_snapshot"),
            status = json.optString("status"),
            submittedAt = json.optString("submitted_at"),
            customerCollectedTotal = json.decimal("customer_collected_total"),
            customerReconciledTotal = json.opt("customer_reconciled_total")?.let {
                json.decimal("customer_reconciled_total")
            } ?: BigDecimal.ZERO,
            collections = collections,
            items = items
        )
    }

    /** Never turn a malformed financial snapshot into a plausible-looking zero. */
    private fun JSONObject.decimal(field: String): BigDecimal {
        val raw = opt(field)
        require(raw is Number) {
            "Reseller order response is missing or has an invalid $field."
        }
        val value = try {
            BigDecimal(raw.toString())
        } catch (failure: NumberFormatException) {
            throw IllegalArgumentException(
                "Reseller order response contains an invalid $field.",
                failure
            )
        }
        require(value >= BigDecimal.ZERO) {
            "Reseller order response contains a negative $field."
        }
        return value
    }

    private fun JSONObject.requiredInt(field: String): Int {
        val raw = opt(field)
        require(raw is Number) {
            "Reseller order response is missing or has an invalid $field."
        }
        return try {
            BigDecimal(raw.toString()).intValueExact()
        } catch (failure: ArithmeticException) {
            throw IllegalArgumentException(
                "Reseller order response contains an invalid $field.",
                failure
            )
        } catch (failure: NumberFormatException) {
            throw IllegalArgumentException(
                "Reseller order response contains an invalid $field.",
                failure
            )
        }
    }

    data class Page(
        val orders: List<ResellerOrder>,
        val totalCount: Int,
        val limit: Int,
        val offset: Int
    )
}
