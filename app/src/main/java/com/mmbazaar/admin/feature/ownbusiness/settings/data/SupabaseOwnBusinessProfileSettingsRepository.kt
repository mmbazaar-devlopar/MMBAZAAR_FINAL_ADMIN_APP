package com.mmbazaar.admin.feature.ownbusiness.settings.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfile
import com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileChange
import com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileDraft
import com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileSettingsRepository
import com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileSettingsSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SupabaseOwnBusinessProfileSettingsRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnBusinessProfileSettingsRepository {

    override suspend fun load(): OwnBusinessProfileSettingsSnapshot {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = GET_PROFILE_RPC,
                body = "{}"
            )
        )
        requireSuccess(response.statusCode, "Own Business profile settings could not be loaded.")
        val root = JSONObject(response.body)
        require(root.optString("scope") == "own") { "Own Business profile scope response mismatch." }
        val profileObject = root.optJSONObject("profile")
        val historyArray = root.optJSONArray("history") ?: JSONArray()
        val history = buildList {
            for (index in 0 until historyArray.length()) {
                val row = historyArray.optJSONObject(index) ?: continue
                val eventId = row.optString("event_id").trim()
                if (eventId.isBlank()) continue
                add(
                    OwnBusinessProfileChange(
                        eventId = eventId,
                        previousVersion = row.optLong("previous_version", 0L),
                        nextVersion = row.optLong("next_version", 0L),
                        previousValue = row.optJSONObject("previous_value")?.toString(),
                        nextValue = row.optJSONObject("next_value")?.toString().orEmpty(),
                        reason = row.optString("reason"),
                        actorId = row.optString("actor_id"),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
        return OwnBusinessProfileSettingsSnapshot(
            profile = profileObject?.let(::profileFromJson),
            history = history
        )
    }

    override suspend fun save(
        draft: OwnBusinessProfileDraft,
        expectedVersion: Long,
        requestId: String
    ): OwnBusinessProfile {
        require(expectedVersion >= 0L)
        require(UUID.fromString(requestId).toString() == requestId.lowercase())
        require(draft.displayName.trim().length in 2..120)
        require(draft.legalName.length <= 160)
        require(draft.supportEmail.length <= 254)
        require(draft.supportPhone.length <= 24)
        require(draft.businessAddress.length <= 500)
        require(draft.websiteUrl.length <= 500)
        require(draft.reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = UPSERT_PROFILE_RPC,
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_display_name", draft.displayName.trim())
                    .put("p_legal_name", draft.legalName.trim())
                    .put("p_support_email", draft.supportEmail.trim())
                    .put("p_support_phone", draft.supportPhone.trim())
                    .put("p_business_address", draft.businessAddress.trim())
                    .put("p_website_url", draft.websiteUrl.trim())
                    .put("p_reason", draft.reason.trim())
                    .toString()
            )
        )
        requireSuccess(
            response.statusCode,
            if (response.statusCode == 409) "Own Business profile changed elsewhere. Reload before saving."
            else "Own Business profile could not be saved."
        )
        val root = JSONObject(response.body)
        val profile = root.optJSONObject("profile")
            ?: throw IllegalStateException("Own Business profile save response is missing profile data.")
        return profileFromJson(profile)
    }

    private fun profileFromJson(row: JSONObject) = OwnBusinessProfile(
        displayName = row.optString("display_name"),
        legalName = row.optString("legal_name"),
        supportEmail = row.optString("support_email"),
        supportPhone = row.optString("support_phone"),
        businessAddress = row.optString("business_address"),
        websiteUrl = row.optString("website_url"),
        version = row.optLong("version", 0L),
        createdAt = row.optString("created_at"),
        updatedAt = row.optString("updated_at"),
        createdBy = row.optString("created_by"),
        updatedBy = row.optString("updated_by")
    )

    private fun requireSuccess(statusCode: Int, fallback: String) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode, fallback)
    }

    private companion object {
        const val GET_PROFILE_RPC = "/rest/v1/rpc/admin_get_own_business_profile_settings"
        const val UPSERT_PROFILE_RPC = "/rest/v1/rpc/admin_upsert_own_business_profile_settings"
    }
}
