package com.mmbazaar.admin.feature.ownbusiness.inventory.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryAdjustment
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProduct
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryPurchase
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySummary
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/**
 * Inventory reads the protected own_products projection and uses the verified
 * SECURITY DEFINER inventory RPCs for stock/cost writes. The RPCs update the
 * legacy products compatibility surface and its mirror trigger; catalogue
 * metadata writes remain owned by Own Products.
 */
class SupabaseOwnInventoryRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnInventoryRepository {

    override suspend fun fetchSnapshot(): OwnInventorySnapshot {
        val products = mutableListOf<OwnInventoryProduct>()
        var offset = 0
        while (true) {
            val productsResponse = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "GET",
                    pathAndQuery = "$PRODUCTS_PATH?select=id,title,stock,purchase_price&supplier_id=eq.own&order=title.asc",
                    headers = mapOf(
                        "Range-Unit" to "items",
                        "Range" to "$offset-${offset + PAGE_SIZE - 1}"
                    )
                )
            )
            requireSuccess(productsResponse.statusCode)
            val productRows = JSONArray(productsResponse.body)
            for (index in 0 until productRows.length()) {
                val row = productRows.getJSONObject(index)
                val id = row.optString("id").trim()
                val title = row.optString("title").trim()
                if (id.isNotEmpty() && title.isNotEmpty()) {
                    products += OwnInventoryProduct(
                        id = id,
                        title = title,
                        stock = row.optInt("stock", 0),
                        purchaseUnitCost = decimalOrZero(row, "purchase_price")
                    )
                }
            }
            if (productRows.length() < PAGE_SIZE) break
            offset += PAGE_SIZE
        }

        val summaryResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = INVENTORY_SUMMARY_RPC,
                body = "{}"
            )
        )
        requireSuccess(summaryResponse.statusCode)
        val payload = JSONObject(summaryResponse.body)
        return OwnInventorySnapshot(
            products = products,
            summary = OwnInventorySummary(
                productCount = payload.optInt("product_count", products.size),
                stockUnits = payload.optLong("stock_units", products.sumOf { it.stock.toLong() }),
                stockValue = decimalOrZero(payload, "stock_value"),
                purchaseTotal = decimalOrZero(payload, "purchase_total"),
                purchaseUnits = payload.optLong("purchase_units", 0L)
            ),
            recentPurchases = parsePurchases(payload.optJSONArray("purchases") ?: JSONArray()),
            recentAdjustments = parseAdjustments(payload.optJSONArray("adjustments") ?: JSONArray())
        )
    }

    override suspend fun recordPurchase(
        productId: String,
        quantity: Int,
        unitCost: BigDecimal,
        vendorName: String,
        invoiceRef: String,
        note: String
    ): String {
        require(productId.isNotBlank()) { "পণ্য নির্বাচন করুন।" }
        require(quantity > 0) { "ক্রয়ের পরিমাণ শূন্যের বেশি হতে হবে।" }
        val normalizedUnitCost = unitCost.setScale(2, java.math.RoundingMode.HALF_UP)
        require(normalizedUnitCost >= BigDecimal.ZERO && normalizedUnitCost <= MAX_UNIT_COST) {
            "একক ক্রয়মূল্য ০ থেকে ৯,৯৯৯,৯৯৯,৯৯৯.৯৯ টাকার মধ্যে হতে হবে।"
        }
        require(
            normalizedUnitCost.multiply(BigDecimal.valueOf(quantity.toLong())) <= MAX_PURCHASE_TOTAL
        ) { "মোট ক্রয়মূল্য নির্ধারিত সীমার বেশি।" }
        require(vendorName.isNotBlank() && vendorName.length <= 200) {
            "সরবরাহকারীর নাম লিখুন (সর্বোচ্চ ২০০ অক্ষর)।"
        }
        require(invoiceRef.length <= 200 && note.length <= 2000) {
            "ইনভয়েস বা নোট নির্ধারিত সীমার বেশি।"
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = PURCHASE_RPC,
                body = JSONObject()
                    .put("p_product_id", productId)
                    .put("p_quantity", quantity)
                    .put("p_unit_cost", normalizedUnitCost)
                    .put("p_vendor_name", vendorName.trim())
                    .put("p_invoice_ref", invoiceRef.trim())
                    .put("p_note", note.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return response.body.trim().trim('"').also { require(it.isNotBlank()) }
    }

    override suspend fun adjustStock(productId: String, quantityDelta: Int, reason: String): String {
        require(productId.isNotBlank()) { "পণ্য নির্বাচন করুন।" }
        require(quantityDelta != 0) { "স্টক পরিবর্তনের পরিমাণ শূন্য হতে পারবে না।" }
        require(reason.isNotBlank() && reason.length <= 2000) {
            "স্টক পরিবর্তনের কারণ লিখুন (সর্বোচ্চ ২০০০ অক্ষর)।"
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = ADJUST_STOCK_RPC,
                body = JSONObject()
                    .put("p_product_id", productId)
                    .put("p_quantity_delta", quantityDelta)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return response.body.trim().trim('"').also { require(it.isNotBlank()) }
    }

    private fun parsePurchases(rows: JSONArray): List<OwnInventoryPurchase> =
        buildList(rows.length()) {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                add(
                    OwnInventoryPurchase(
                        id = row.getString("id"),
                        productId = row.getString("product_id"),
                        productTitle = row.optString("product_title"),
                        quantity = row.optInt("quantity"),
                        unitCost = decimalOrZero(row, "unit_cost"),
                        totalCost = decimalOrZero(row, "total_cost"),
                        vendorName = row.optString("vendor_name"),
                        invoiceRef = row.optString("invoice_ref"),
                        note = row.optString("note"),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }

    private fun parseAdjustments(rows: JSONArray): List<OwnInventoryAdjustment> =
        buildList(rows.length()) {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                add(
                    OwnInventoryAdjustment(
                        id = row.getString("id"),
                        productId = row.getString("product_id"),
                        productTitle = row.optString("product_title"),
                        quantityDelta = row.optInt("quantity_delta"),
                        unitCostSnapshot = decimalOrZero(row, "unit_cost_snapshot"),
                        stockBefore = row.optInt("stock_before"),
                        stockAfter = row.optInt("stock_after"),
                        reason = row.optString("reason"),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }

    private fun decimalOrZero(row: JSONObject, key: String): BigDecimal =
        if (row.isNull(key)) BigDecimal.ZERO else BigDecimal(row.get(key).toString())

    private fun requireSuccess(statusCode: Int) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode)
    }

    private companion object {
        const val PRODUCTS_PATH = "/rest/v1/own_products"\n        const val PAGE_SIZE = 500
        val MAX_UNIT_COST = BigDecimal("9999999999.99")
        val MAX_PURCHASE_TOTAL = BigDecimal("999999999999.99")
        const val INVENTORY_SUMMARY_RPC = "/rest/v1/rpc/admin_get_own_inventory_summary"
        const val PURCHASE_RPC = "/rest/v1/rpc/admin_record_own_product_purchase"
        const val ADJUST_STOCK_RPC = "/rest/v1/rpc/admin_adjust_own_product_stock"
    }
}
