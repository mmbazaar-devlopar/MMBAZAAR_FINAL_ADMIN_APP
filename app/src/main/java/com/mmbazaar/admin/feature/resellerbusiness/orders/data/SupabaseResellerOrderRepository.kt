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

class SupabaseResellerOrderRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) {
    suspend fun load(search: String, limit: Int, offset: Int): Page {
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
        val rows = root.optJSONArray("items") ?: JSONArray()
        val orders = (0 until rows.length()).mapNotNull { index ->
            rows.optJSONObject(index)?.let(::mapOrder)
        }
        return Page(
            orders = orders,
            totalCount = root.optInt("total_count"),
            limit = root.optInt("limit", limit),
            offset = root.optInt("offset", offset)
        )
    }

    suspend fun recordCollection(
        orderId: String,
        amount: BigDecimal,
        paymentMethod: String,
        reference: String,
        note: String
    ) {
        val args = JSONObject()
            .put("p_order_id", orderId)
            .put("p_amount", amount.toPlainString())
            .put("p_payment_method", paymentMethod)
            .put("p_reference", reference)
            .put("p_note", note)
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

    private fun mapOrder(json: JSONObject): ResellerOrder {
        val collectionRows = json.optJSONArray("collections") ?: JSONArray()
        val collections = (0 until collectionRows.length()).mapNotNull { index ->
            collectionRows.optJSONObject(index)?.let { item ->
                ResellerCustomerCollection(
                    id = item.optString("id"),
                    amount = item.decimal("amount"),
                    paymentMethod = item.optString("payment_method"),
                    reference = item.optString("reference"),
                    note = item.optString("note"),
                    receivedAt = item.optString("received_at")
                )
            }
        }
        val itemRows = json.optJSONArray("items") ?: JSONArray()
        val items = (0 until itemRows.length()).mapNotNull { index ->
            itemRows.optJSONObject(index)?.let { item ->
                ResellerOrderItem(
                    id = item.optString("id"),
                    catalogueProductId = item.optString("catalogue_product_id"),
                    sourceSector = item.optString("source_sector"),
                    sourceProductId = item.optString("source_product_id"),
                    sourceSupplierId = item.optString("source_supplier_id").takeIf(String::isNotBlank),
                    productTitle = item.optString("product_title"),
                    quantity = item.optInt("quantity"),
                    sourceBasePriceSnapshot = item.decimal("source_base_price_snapshot"),
                    resellerMarkupPercentSnapshot = item.decimal("reseller_markup_percent_snapshot"),
                    customerPriceSnapshot = item.decimal("customer_price_snapshot"),
                    deliveryChargeSnapshot = item.decimal("delivery_charge_snapshot"),
                    productSubtotalSnapshot = item.decimal("product_subtotal_snapshot")
                )
            }
        }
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
            collections = collections,
            items = items
        )
    }

    private fun JSONObject.decimal(field: String): BigDecimal =
        optString(field).toBigDecimalOrNull() ?: BigDecimal.ZERO

    data class Page(
        val orders: List<ResellerOrder>,
        val totalCount: Int,
        val limit: Int,
        val offset: Int
    )
}
