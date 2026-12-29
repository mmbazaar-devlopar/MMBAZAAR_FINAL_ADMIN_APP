package com.mmbazaar.admin.feature.resellerbusiness.eligibility.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.eligibility.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

class SupabaseResellerEligibilityRepository(private val gateway: AuthenticatedSupabaseRestGateway) {
    suspend fun loadResellers(): List<ResellerEligibilityProfile> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest("POST", "/rest/v1/rpc/admin_get_reseller_profiles", "{}")
        )
        success(response.statusCode)
        val items = JSONObject(response.body).optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            items.optJSONObject(index)?.let { json ->
                ResellerEligibilityProfile(
                    id = json.optString("id"),
                    name = json.optString("display_name"),
                    status = json.optString("status"),
                    markupPercent = json.optString("markup_percent").toBigDecimalOrNull()
                )
            }
        }
    }

    suspend fun loadForReseller(resellerId: String): ResellerEligibilityState {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_get_reseller_product_access",
                JSONObject().put("p_reseller_id", resellerId).toString()
            )
        )
        success(response.statusCode)
        val root = JSONObject(response.body)
        val reseller = root.optJSONObject("reseller") ?: JSONObject()
        val items = root.optJSONArray("items") ?: JSONArray()
        val products = (0 until items.length()).mapNotNull { index ->
            items.optJSONObject(index)?.let { item ->
                ResellerEligibilityProduct(
                    catalogueProductId = item.optString("catalogue_product_id"),
                    sourceSector = item.optString("source_sector"),
                    sourceProductId = item.optString("source_product_id"),
                    title = item.optString("title"),
                    sourceBasePrice = item.optString("source_base_price").toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    productMarkupPercent = item.optString("product_markup_percent").toBigDecimalOrNull(),
                    published = item.optBoolean("published"),
                    eligible = item.optBoolean("eligible"),
                    markupPercent = item.optString("markup_percent").toBigDecimalOrNull(),
                    customerPrice = item.optString("customer_price").toBigDecimalOrNull(),
                    deliveryCharge = item.optString("delivery_charge").toBigDecimalOrNull(),
                    deliveryChargeOverride = item.optString("delivery_charge_override").toBigDecimalOrNull()
                )
            }
        }
        return ResellerEligibilityState(
            selectedResellerId = reseller.optString("id"),
            selectedResellerName = reseller.optString("display_name"),
            selectedResellerStatus = reseller.optString("status"),
            resellerMarkupPercent = reseller.optString("markup_percent").toBigDecimalOrNull(),
            pricingConfigured = root.optBoolean("pricing_configured"),
            deliveryConfigured = root.optBoolean("delivery_configured"),
            products = products
        )
    }

    suspend fun save(
        resellerId: String,
        productId: String,
        eligible: Boolean,
        markupOverride: BigDecimal?,
        deliveryOverride: BigDecimal?
    ) {
        val args = JSONObject()
            .put("p_reseller_id", resellerId)
            .put("p_catalogue_product_id", productId)
            .put("p_eligible", eligible)
            .put("p_markup_percent_override", markupOverride ?: JSONObject.NULL)
            .put("p_delivery_charge_override", deliveryOverride ?: JSONObject.NULL)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_save_reseller_product_access", args.toString()
            )
        )
        success(response.statusCode)
    }

    private fun success(code: Int) {
        if (code !in 200..299) {
            throw SupabaseHttpException(
                code,
                if (code == 401 || code == 403) "রিসেলার পণ্য বরাদ্দের অনুমতি নেই।"
                else "রিসেলার পণ্য বরাদ্দ সংরক্ষণ হয়নি (HTTP $code)।"
            )
        }
    }
}
