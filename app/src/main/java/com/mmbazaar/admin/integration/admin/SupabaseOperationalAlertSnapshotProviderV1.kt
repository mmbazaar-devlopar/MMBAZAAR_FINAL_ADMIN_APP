package com.mmbazaar.admin.integration.admin

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.activity.domain.OutOfStockAlert
import org.json.JSONArray
import org.json.JSONObject

/**
 * Explicit read-only cross-sector adapter for the Admin alert integration.
 * It consumes existing guarded Own/Supplier projections and returns a neutral snapshot.
 */
class SupabaseOperationalAlertSnapshotProviderV1(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OperationalAlertSnapshotProviderV1 {

    override suspend fun fetchSnapshot(): List<OutOfStockAlert> {
        val activeOwnIds = fetchOwnProducts().filter { it.optBoolean("is_active", false) }
            .map { it.optString("id").trim() }.filter(String::isNotBlank).toSet()
        val ownAlerts = fetchOwnInventory().mapNotNull { row ->
            val id = row.optString("id").trim()
            val title = row.optString("title").trim()
            val stock = row.optInt("stock", 0)
            if (id.isNotBlank() && title.isNotBlank() && id in activeOwnIds && stock <= 0)
                OutOfStockAlert("Own Business", id, title, stock) else null
        }

        val supplierNames = fetchSupplierNames()
        val supplierAlerts = fetchSupplierProducts().mapNotNull { row ->
            val id = row.optString("id").trim()
            val title = row.optString("title").trim()
            val supplierId = row.optString("supplier_id").trim()
            val stock = row.optInt("stock", 0)
            if (id.isNotBlank() && title.isNotBlank() &&
                row.optBoolean("is_active", false) && stock <= 0
            ) OutOfStockAlert("Supplier Business", id, title, stock, supplierNames[supplierId].orEmpty())
            else null
        }
        return (ownAlerts + supplierAlerts)
            .sortedWith(compareBy<OutOfStockAlert> { it.sector }.thenBy { it.title.lowercase() })
    }

    private suspend fun fetchOwnProducts() =
        fetchPagedRpc("/rest/v1/rpc/admin_get_own_products", "{}")

    private suspend fun fetchOwnInventory(): List<JSONObject> {
        val payload = JSONObject(execute("POST", "/rest/v1/rpc/admin_get_own_inventory_snapshot", "{}"))
        return (payload.optJSONArray("products") ?: JSONArray()).toObjects()
    }

    private suspend fun fetchSupplierProducts(): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        var offset = 0
        while (true) {
            val body = JSONObject().put("p_offset", offset).put("p_limit", PAGE_SIZE).toString()
            val rows = JSONArray(execute("POST", "/rest/v1/rpc/admin_get_supplier_products", body))
            result.addAll(rows.toObjects())
            if (rows.length() < PAGE_SIZE) break
            offset += rows.length()
        }
        return result
    }

    private suspend fun fetchSupplierNames(): Map<String, String> {
        val rows = JSONArray(execute("GET", "/rest/v1/suppliers?select=id,name&order=name.asc"))
        return buildMap {
            for (row in rows.toObjects()) {
                val id = row.optString("id").trim()
                val name = row.optString("name").trim()
                if (id.isNotBlank() && name.isNotBlank()) put(id, name)
            }
        }
    }

    private suspend fun fetchPagedRpc(path: String, body: String): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        var offset = 0
        while (true) {
            val rows = JSONArray(execute(
                "POST", path, body,
                mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + PAGE_SIZE - 1}")
            ))
            result.addAll(rows.toObjects())
            if (rows.length() < PAGE_SIZE) break
            offset += rows.length()
        }
        return result
    }

    private suspend fun execute(
        method: String, path: String, body: String? = null,
        headers: Map<String, String> = emptyMap()
    ): String {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = method, pathAndQuery = path, body = body, headers = headers)
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 401 || response.statusCode == 403)
                    "Operational alert integration permission denied."
                else "Operational alert snapshot failed (HTTP ${response.statusCode})."
            )
        }
        return response.body
    }

    private fun JSONArray.toObjects(): List<JSONObject> = buildList(length()) {
        for (index in 0 until length()) optJSONObject(index)?.let(::add)
    }

    private companion object { const val PAGE_SIZE = 100 }
}
