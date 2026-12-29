package com.mmbazaar.admin.feature.resellerbusiness.catalogue.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.catalogue.domain.ResellerCatalogueProduct
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

class SupabaseResellerCatalogueRepository(private val gateway: AuthenticatedSupabaseRestGateway) {
    suspend fun load(): Pair<Pair<Boolean, Boolean>, List<ResellerCatalogueProduct>> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest("POST", "/rest/v1/rpc/admin_get_reseller_catalogue", "{}")
        )
        success(response.statusCode)
        val root = JSONObject(response.body)
        val items = root.optJSONArray("items") ?: JSONArray()
        val products = (0 until items.length()).mapNotNull { index ->
            items.optJSONObject(index)?.let(::map)
        }
        return (root.optBoolean("pricing_configured") to root.optBoolean("delivery_configured")) to products
    }

    suspend fun save(
        sector: String, id: String, supplier: String?, revision: String, title: String,
        brand: String, category: String, description: String, image: String?, base: BigDecimal,
        markup: BigDecimal?, delivery: BigDecimal?, published: Boolean,
        sourceUpdatedAt: String? = null, sourceSnapshotJson: String = "{}"
    ) {
        val snapshot = runCatching { JSONObject(sourceSnapshotJson) }.getOrElse { JSONObject() }
        val product = JSONObject()
            .put("source_sector", sector)
            .put("source_product_id", id)
            .put("source_supplier_id", supplier)
            .put("source_revision", revision)
            .put("source_updated_at", sourceUpdatedAt)
            .put("title", title)
            .put("brand", brand)
            .put("category", category)
            .put("description", description)
            .put("image_url", image)
            .put("source_base_price", base)
            .put("markup_percent", markup)
            .put("delivery_charge_override", delivery)
            .put("published", published)
            .put("source_snapshot", snapshot)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_save_reseller_catalogue_product",
                JSONObject().put("p_product", product).toString()
            )
        )
        success(response.statusCode)
    }

    private fun map(json: JSONObject): ResellerCatalogueProduct {
        val snapshot = json.optJSONObject("source_snapshot") ?: JSONObject()
        return ResellerCatalogueProduct(
            id = json.optString("id"),
            sourceSector = json.optString("source_sector"),
            sourceProductId = json.optString("source_product_id"),
            sourceSupplierId = json.optString("source_supplier_id").takeIf(String::isNotBlank),
            sourceRevision = json.optString("source_revision"),
            title = json.optString("title"),
            brand = json.optString("brand"),
            category = json.optString("category"),
            description = json.optString("description"),
            imageUrl = json.optString("image_url").takeIf(String::isNotBlank),
            sourceBasePrice = json.optString("source_base_price").toBigDecimalOrNull() ?: BigDecimal.ZERO,
            markupPercent = json.optString("markup_percent").toBigDecimalOrNull(),
            customerPrice = json.optString("customer_price").toBigDecimalOrNull(),
            deliveryChargeOverride = json.optString("delivery_charge_override").toBigDecimalOrNull(),
            published = json.optBoolean("published"),
            sourceUpdatedAt = json.optString("source_updated_at").takeIf(String::isNotBlank),
            sourceSnapshotJson = snapshot.toString()
        )
    }

    private fun success(code: Int) {
        if (code !in 200..299) {
            throw SupabaseHttpException(
                code,
                if (code == 401 || code == 403) "রিসেলার ক্যাটালগ পরিচালনার অনুমতি নেই।"
                else "রিসেলার ক্যাটালগ সংরক্ষণ হয়নি (HTTP $code)।"
            )
        }
    }
}
