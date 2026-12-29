package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.SupplierDraft
import com.mmbazaar.admin.feature.supplier.domain.SupplierProfile
import com.mmbazaar.admin.feature.supplier.domain.SupplierProfilePolicy
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Supplier profile adapter. It deliberately excludes secrets, accounting and automation writes. */
class SupabaseSupplierRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : SupplierRepository {

    override suspend fun fetchSuppliers(): List<SupplierProfile> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = "$SUPPLIERS_PATH?select=$PROFILE_COLUMNS&order=name.asc"
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList(rows.length()) {
            for (i in 0 until rows.length()) add(rows.getJSONObject(i).toProfile())
        }
    }

    override suspend fun saveSupplier(draft: SupplierDraft): SupplierProfile {
        val value = SupplierProfilePolicy.normalize(draft)
        val body = JSONObject()
            .put("name", value.name)
            .put("phone", value.phone)
            .put("whatsapp", value.whatsapp)
            .put("address", value.address)
            .put("api_endpoint", value.apiEndpoint)
            .put("integration_key", value.integrationKey)
        if (value.profitPercent.isNotBlank()) {
            body.put("profit_percent", value.profitPercent.toBigDecimal())
            body.put("pricing_mode", "purchase_plus_percentage")
        }
        val response = if (value.id.isBlank()) {
            gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "$SUPPLIERS_PATH?select=$PROFILE_COLUMNS",
                    body = body.toString(),
                    headers = mapOf("Prefer" to "return=representation")
                )
            )
        } else {
            val id = URLEncoder.encode(value.id, StandardCharsets.UTF_8.name())
            gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "PATCH",
                    pathAndQuery = "$SUPPLIERS_PATH?id=eq.$id&select=$PROFILE_COLUMNS",
                    body = body.toString(),
                    headers = mapOf("Prefer" to "return=representation")
                )
            )
        }
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return rows.optJSONObject(0)?.toProfile()
            ?: throw IllegalStateException("সাপ্লায়ারের তথ্য সংরক্ষিত হয়নি।")
    }

    private fun JSONObject.toProfile() = SupplierProfile(
        id = optString("id"),
        name = optString("name"),
        phone = optString("phone"),
        whatsapp = optString("whatsapp"),
        address = optString("address"),
        apiEndpoint = optString("api_endpoint"),
        integrationKey = optString("integration_key", "manual"),
        businessRulesStatus = optString("business_rules_status", "unconfigured"),
        pricingMode = optString("pricing_mode", "manual"),
        profitPercent = optDouble("profit_percent", 0.0),
        deliveryCostMode = optString("delivery_cost_mode", "unconfigured"),
        settlementMode = optString("settlement_mode", "unconfigured"),
        automationEnabled = optBoolean("automation_enabled", false)
    )

    private fun requireSuccess(status: Int) {
        if (status !in 200..299) {
            throw SupabaseHttpException(status, when (status) {
                401, 403 -> "সাপ্লায়ার ব্যবস্থাপনার অনুমতি নেই।"
                409 -> "একই সাপ্লায়ারের তথ্য আগে থেকেই রয়েছে।"
                else -> "সাপ্লায়ারের তথ্য লোড/সংরক্ষণ করা যায়নি (HTTP $status)।"
            })
        }
    }

    private companion object {
        const val SUPPLIERS_PATH = "/rest/v1/suppliers"
        const val PROFILE_COLUMNS = "id,name,phone,whatsapp,address,api_endpoint,integration_key,business_rules_status,pricing_mode,profit_percent,delivery_cost_mode,settlement_mode,automation_enabled"
    }
}
