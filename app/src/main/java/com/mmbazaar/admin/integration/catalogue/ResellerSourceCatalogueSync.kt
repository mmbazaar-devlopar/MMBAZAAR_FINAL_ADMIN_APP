package com.mmbazaar.admin.integration.catalogue

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Neutral, read-only source adapter. It reads only the approved Own/Supplier catalogue RPC
 * projections and writes immutable-provenance snapshots into the Reseller-owned RPC.
 * It does not import either sector's repositories or domain models.
 */
class ResellerSourceCatalogueSync(private val gateway: AuthenticatedSupabaseRestGateway) {
    suspend fun sync(): SyncResult {
        val own = fetchPages("/rest/v1/rpc/admin_get_own_products", "own_business", paginatedRpc = false)
        val supplier = fetchPages("/rest/v1/rpc/admin_get_supplier_products", "supplier_business", paginatedRpc = true)
        var imported = 0
        var skipped = 0
        (own + supplier).forEach { snapshot ->
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "/rest/v1/rpc/admin_sync_reseller_source_snapshot",
                    body = JSONObject().put("p_snapshot", snapshot).toString()
                )
            )
            if (response.statusCode !in 200..299) {
                throw SupabaseHttpException(response.statusCode,
                    "Source snapshot সংরক্ষণ ব্যর্থ হয়েছে (HTTP ${response.statusCode})")
            }
            imported++
        }
        skipped = (own.size + supplier.size) - imported
        return SyncResult(own.size, supplier.size, imported, skipped)
    }

    private suspend fun fetchPages(path: String, sector: String, paginatedRpc: Boolean): List<JSONObject> {
        val output = mutableListOf<JSONObject>()
        var offset = 0
        val pageSize = 50
        while (true) {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST", pathAndQuery = path,
                    body = if (paginatedRpc) JSONObject().put("p_offset", offset).put("p_limit", pageSize).toString() else "{}",
                    headers = if (paginatedRpc) mapOf("Content-Type" to "application/json") else mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + pageSize - 1}")
                )
            )
            if (response.statusCode !in 200..299) {
                throw SupabaseHttpException(response.statusCode,
                    "${if (sector == "own_business") "Own" else "Supplier"} source catalogue পড়া যায়নি (HTTP ${response.statusCode})")
            }
            val page = JSONArray(response.body)
            for (i in 0 until page.length()) {
                val row = page.getJSONObject(i)
                val id = row.optString("id").trim()
                val title = row.optString("title").trim()
                val priceField = if (sector == "own_business") "price" else "purchase_price"
                val base = row.optString(priceField).toBigDecimalOrNull()
                if (id.isBlank() || title.isBlank() || base == null || base.signum() < 0) continue
                val updated = row.optString("updated_at").takeIf { it.isNotBlank() && it != "null" }
                val revision = updated ?: fingerprint(row, sector, priceField)
                val snapshot = JSONObject()
                    .put("contract_version", 1)
                    .put("source_sector", sector)
                    .put("source_product_id", id)
                    .put("source_revision", revision)
                    .put("source_active", row.optBoolean("is_active", false))
                    .put("source_updated_at", updated ?: JSONObject.NULL)
                    .put("source_base_price", base)
                    .put("title", title)
                    .put("brand", row.optString("brand"))
                    .put("category", if (sector == "own_business") row.optString("category_id") else row.optString("supplier_category_raw"))
                    .put("description", row.optString("description"))
                    .put("image_url", row.optString("image_url").takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                    .put("source_supplier_id", if (sector == "supplier_business") row.optString("supplier_id") else JSONObject.NULL)
                    .put("source_snapshot", JSONObject()
                        .put("contract_version", 1)
                        .put("source_product_id", id)
                        .put("supplier_product_id", row.optString("supplier_product_id"))
                        .put("supplier_id", row.optString("supplier_id"))
                        .put("source_selling_price", row.optString("price"))
                        .put("source_purchase_price", row.optString("purchase_price"))
                        .put("source_updated_at", updated ?: JSONObject.NULL)
                        .put("source_active", row.optBoolean("is_active", false)))
                output += snapshot
            }
            if (page.length() < pageSize) break
            offset += pageSize
        }
        return output
    }

    private fun fingerprint(row: JSONObject, sector: String, priceField: String): String {
        val stable = listOf(sector, row.optString("id"), row.optString("title"),
            row.optString(priceField), row.optString("brand"), row.optString("description"),
            row.optString("image_url"), row.optString("is_active")).joinToString("|")
        val bytes = MessageDigest.getInstance("SHA-256").digest(stable.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    data class SyncResult(val ownCount: Int, val supplierCount: Int, val importedCount: Int, val skippedCount: Int)
}
