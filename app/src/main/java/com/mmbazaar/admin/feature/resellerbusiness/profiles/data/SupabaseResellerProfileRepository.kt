package com.mmbazaar.admin.feature.resellerbusiness.profiles.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.ResellerProfile
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.ResellerStatusHistoryItem
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

class SupabaseResellerProfileRepository(private val gateway: AuthenticatedSupabaseRestGateway) {
    suspend fun load(): List<ResellerProfile> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest("POST", "/rest/v1/rpc/admin_get_reseller_profiles", "{}")
        )
        success(response.statusCode)
        val items = JSONObject(response.body).optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            items.optJSONObject(index)?.let(::mapProfile)
        }
    }

    suspend fun save(profile: ResellerProfile) {
        val payload = JSONObject()
            .put("id", profile.id.takeIf(String::isNotBlank))
            .put("display_name", profile.displayName)
            .put("phone", profile.phone)
            .put("whatsapp", profile.whatsapp)
            .put("email", profile.email)
            .put("address", profile.address)
            .put("status", profile.status)
            .put("admin_notes", profile.adminNotes)
            .put("markup_percent", profile.markupPercent?.toPlainString() ?: JSONObject.NULL)
            .put("auth_user_id", profile.authUserId?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_save_reseller_profile",
                JSONObject().put("p_profile", payload).toString()
            )
        )
        success(response.statusCode)
    }

    private fun mapProfile(json: JSONObject): ResellerProfile {
        val historyJson = json.optJSONArray("history") ?: JSONArray()
        val history = (0 until historyJson.length()).mapNotNull { index ->
            historyJson.optJSONObject(index)?.let { item ->
                ResellerStatusHistoryItem(
                    oldStatus = item.optString("old_status").takeIf(String::isNotBlank),
                    newStatus = item.optString("new_status"),
                    note = item.optString("note"),
                    changedAt = item.optString("changed_at")
                )
            }
        }
        return ResellerProfile(
            id = json.optString("id"),
            displayName = json.optString("display_name"),
            businessName = json.optString("business_name"),
            websiteUrl = json.optString("website_url"),
            phone = json.optString("phone"),
            whatsapp = json.optString("whatsapp"),
            email = json.optString("email"),
            address = json.optString("address"),
            status = json.optString("status", "pending"),
            adminNotes = json.optString("admin_notes"),
            createdAt = json.optString("created_at"),
            updatedAt = json.optString("updated_at"),
            history = history,
            markupPercent = json.optString("markup_percent").toBigDecimalOrNull(),
            authUserId = json.optString("auth_user_id").takeIf(String::isNotBlank)
        )
    }

    private fun success(code: Int) {
        if (code !in 200..299) {
            throw SupabaseHttpException(
                code,
                if (code == 401 || code == 403) "রিসেলার প্রোফাইল পরিচালনার অনুমতি নেই।"
                else "রিসেলার প্রোফাইল সংরক্ষণ হয়নি (HTTP $code)।"
            )
        }
    }
}
