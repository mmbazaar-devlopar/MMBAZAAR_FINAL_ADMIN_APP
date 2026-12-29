package com.mmbazaar.admin.feature.ownbusiness.inventory.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProduct
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryMovement
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySummary
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/**
 * Inventory reads the guarded admin_get_own_products projection and uses the
 * verified SECURITY DEFINER stock-adjustment RPC. Catalogue metadata writes
 * remain owned by Own Products; purchase-cost updates remain owned by Purchases.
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
                    method = "POST",
                    pathAndQuery = OWN_PRODUCTS_RPC_PATH,
                    body = "{}",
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

        val summary = OwnInventorySummary(
            productCount = products.size,
            stockUnits = products.sumOf { it.stock.toLong() },
            stockValue = products.fold(BigDecimal.ZERO) { total, product ->
                total.add(product.purchaseUnitCost.multiply(BigDecimal.valueOf(product.stock.toLong())))
            }
        )
        val movementResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = OWN_INVENTORY_SUMMARY_RPC_PATH,
                body = "{}"
            )
        )
        requireSuccess(movementResponse.statusCode)
        val ledger = JSONObject(movementResponse.body)
        val movements = mutableListOf<OwnInventoryMovement>()
        val purchases = ledger.optJSONArray("purchases") ?: JSONArray()
        for (index in 0 until purchases.length()) {
            val row = purchases.optJSONObject(index) ?: continue
            val id = row.optString("id").trim()
            val productId = row.optString("product_id").trim()
            if (id.isBlank() || productId.isBlank()) continue
            movements += OwnInventoryMovement(
                id = id,
                productId = productId,
                productTitle = row.optString("product_title").trim().ifBlank { "নামহীন পণ্য" },
                type = "purchase",
                quantity = row.optInt("quantity", 0),
                unitCost = decimalOrZero(row, "unit_cost"),
                totalCost = decimalOrZero(row, "total_cost"),
                stockBefore = null,
                stockAfter = null,
                vendorName = row.optString("vendor_name").trim(),
                invoiceRef = row.optString("invoice_ref").trim(),
                reason = row.optString("note").trim(),
                createdAt = row.optString("created_at")
            )
        }
        val adjustments = ledger.optJSONArray("adjustments") ?: JSONArray()
        for (index in 0 until adjustments.length()) {
            val row = adjustments.optJSONObject(index) ?: continue
            val id = row.optString("id").trim()
            val productId = row.optString("product_id").trim()
            if (id.isBlank() || productId.isBlank()) continue
            movements += OwnInventoryMovement(
                id = id,
                productId = productId,
                productTitle = row.optString("product_title").trim().ifBlank { "নামহীন পণ্য" },
                type = "adjustment",
                quantity = row.optInt("quantity_delta", 0),
                unitCost = decimalOrZero(row, "unit_cost_snapshot"),
                totalCost = null,
                stockBefore = row.optInt("stock_before"),
                stockAfter = row.optInt("stock_after"),
                reason = row.optString("reason").trim(),
                createdAt = row.optString("created_at")
            )
        }
        return OwnInventorySnapshot(
            products = products,
            summary = summary,
            movements = movements.sortedByDescending { it.createdAt }
        )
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

    private fun decimalOrZero(row: JSONObject, key: String): BigDecimal =
        if (row.isNull(key)) BigDecimal.ZERO else BigDecimal(row.get(key).toString())

    private fun requireSuccess(statusCode: Int) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode)
    }

    private companion object {
        const val OWN_PRODUCTS_RPC_PATH = "/rest/v1/rpc/admin_get_own_products"
        const val OWN_INVENTORY_SUMMARY_RPC_PATH = "/rest/v1/rpc/admin_get_own_inventory_summary"
        const val PAGE_SIZE = 500
        const val ADJUST_STOCK_RPC = "/rest/v1/rpc/admin_adjust_own_product_stock"
    }
}
