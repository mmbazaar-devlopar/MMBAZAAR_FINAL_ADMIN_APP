package com.mmbazaar.admin.feature.ownbusiness.inventory.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinStockDirectory
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinStockEvent
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinStockProductBalance
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinStockRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SupabaseOwnBinStockRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnBinStockRepository {

    override suspend fun load(binId: String): OwnBinStockDirectory {
        requireUuid(binId)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = LIST_RPC,
                body = JSONObject().put("p_bin_id", binId).toString()
            )
        )
        requireSuccess(response.statusCode)
        val root = JSONObject(response.body)
        val bin = root.optJSONObject("bin") ?: JSONObject()
        val productRows = root.optJSONArray("products") ?: JSONArray()
        val binRows = root.optJSONArray("active_bins") ?: JSONArray()
        val products = buildList {
            for (index in 0 until productRows.length()) {
                val row = productRows.optJSONObject(index) ?: continue
                val id = row.optString("product_id").trim()
                if (id.isNotBlank()) add(
                    OwnBinStockProductBalance(
                        productId = id,
                        productTitle = row.optString("product_title"),
                        aggregateStock = row.optInt("aggregate_stock"),
                        binQuantity = row.optInt("bin_quantity"),
                        allocatedTotal = row.optInt("allocated_total"),
                        unallocatedStock = row.optInt("unallocated_stock"),
                        allocationOverage = row.optInt("allocation_overage")
                    )
                )
            }
        }
        val activeBins = buildList {
            for (index in 0 until binRows.length()) {
                val row = binRows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                if (id.isNotBlank()) add(
                    OwnActiveBinOption(
                        id = id,
                        warehouseId = row.optString("warehouse_id"),
                        warehouseName = row.optString("warehouse_name"),
                        warehouseCode = row.optString("warehouse_code"),
                        locationCode = row.optString("location_code"),
                        name = row.optString("name"),
                        locationPath = row.optString("location_path")
                    )
                )
            }
        }
        return OwnBinStockDirectory(
            binId = bin.optString("id"),
            warehouseId = bin.optString("warehouse_id"),
            warehouseName = bin.optString("warehouse_name"),
            warehouseCode = bin.optString("warehouse_code"),
            binName = bin.optString("name"),
            binCode = bin.optString("location_code"),
            binStatus = bin.optString("status"),
            warehouseStatus = bin.optString("warehouse_status"),
            locationPath = bin.optString("location_path"),
            products = products,
            activeBins = activeBins,
            productCount = root.optInt("product_count", products.size),
            productsTruncated = root.optBoolean("products_truncated", false)
        )
    }

    override suspend fun allocate(
        binId: String,
        productId: String,
        quantity: Int,
        reason: String,
        requestId: String
    ) {
        requireUuid(binId)
        requireUuid(requestId)
        require(productId.isNotBlank() && quantity > 0 && reason.trim().length in 3..500)
        execute(ALLOCATE_RPC, JSONObject()
            .put("p_request_id", requestId)
            .put("p_bin_id", binId)
            .put("p_product_id", productId)
            .put("p_quantity", quantity)
            .put("p_reason", reason.trim()))
    }

    override suspend fun release(
        binId: String,
        productId: String,
        quantity: Int,
        reason: String,
        requestId: String
    ) {
        requireUuid(binId)
        requireUuid(requestId)
        require(productId.isNotBlank() && quantity > 0 && reason.trim().length in 3..500)
        execute(RELEASE_RPC, JSONObject()
            .put("p_request_id", requestId)
            .put("p_bin_id", binId)
            .put("p_product_id", productId)
            .put("p_quantity", quantity)
            .put("p_reason", reason.trim()))
    }

    override suspend fun transfer(
        sourceBinId: String,
        destinationBinId: String,
        productId: String,
        quantity: Int,
        reason: String,
        requestId: String
    ) {
        requireUuid(sourceBinId)
        requireUuid(destinationBinId)
        requireUuid(requestId)
        require(sourceBinId != destinationBinId)
        require(productId.isNotBlank() && quantity > 0 && reason.trim().length in 3..500)
        execute(TRANSFER_RPC, JSONObject()
            .put("p_request_id", requestId)
            .put("p_source_bin_id", sourceBinId)
            .put("p_destination_bin_id", destinationBinId)
            .put("p_product_id", productId)
            .put("p_quantity", quantity)
            .put("p_reason", reason.trim()))
    }

    override suspend fun loadHistory(binId: String, limit: Int): List<OwnBinStockEvent> {
        requireUuid(binId)
        require(limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = HISTORY_RPC,
                body = JSONObject().put("p_bin_id", binId).put("p_limit", limit).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONObject(response.body).optJSONArray("events") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val eventId = row.optString("event_id").trim()
                if (eventId.isBlank()) continue
                add(
                    OwnBinStockEvent(
                        eventId = eventId,
                        eventType = row.optString("event_type"),
                        productId = row.optString("product_id"),
                        productTitle = row.optString("product_title"),
                        fromBinId = row.optString("from_bin_id").takeIf { it.isNotBlank() && it != "null" },
                        toBinId = row.optString("to_bin_id").takeIf { it.isNotBlank() && it != "null" },
                        fromBinLabel = row.optString("from_bin_label").takeIf { it.isNotBlank() && it != "null" },
                        toBinLabel = row.optString("to_bin_label").takeIf { it.isNotBlank() && it != "null" },
                        quantity = row.optInt("quantity"),
                        aggregateStockSnapshot = row.optInt("aggregate_stock_snapshot"),
                        allocatedTotalBefore = row.optInt("allocated_total_before"),
                        allocatedTotalAfter = row.optInt("allocated_total_after"),
                        reason = row.optString("reason"),
                        actorId = row.optString("actor_id"),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
    }

    private suspend fun execute(path: String, body: JSONObject) {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = path, body = body.toString())
        )
        requireSuccess(response.statusCode)
    }

    private fun requireUuid(value: String) {
        require(UUID.fromString(value).toString() == value.lowercase())
    }

    private fun requireSuccess(statusCode: Int) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode)
    }

    private companion object {
        const val LIST_RPC = "/rest/v1/rpc/admin_list_own_bin_stock"
        const val ALLOCATE_RPC = "/rest/v1/rpc/admin_allocate_own_stock_to_bin"
        const val RELEASE_RPC = "/rest/v1/rpc/admin_release_own_stock_from_bin"
        const val TRANSFER_RPC = "/rest/v1/rpc/admin_transfer_own_stock_between_bins"
        const val HISTORY_RPC = "/rest/v1/rpc/admin_get_own_bin_stock_history"
    }
}
