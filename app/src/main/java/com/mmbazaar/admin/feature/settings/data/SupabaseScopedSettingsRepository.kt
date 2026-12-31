package com.mmbazaar.admin.feature.settings.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.UUID

data class ScopedSettingValue(
    val settingId: String,
    val value: String,
    val version: Long,
    val updatedAt: String,
    val updatedBy: String
)

data class ScopedSettingChange(
    val eventId: String,
    val settingId: String,
    val previousValue: String?,
    val nextValue: String,
    val previousVersion: Long,
    val nextVersion: Long,
    val actorId: String,
    val createdAt: String
)

data class ScopedSettingsSnapshot(
    val scope: String,
    val settings: List<ScopedSettingValue>,
    val history: List<ScopedSettingChange>
)

data class ScopedSettingSaveResult(
    val settingId: String,
    val value: String,
    val version: Long,
    val idempotentReplay: Boolean
)

data class BrandPresenceProfile(
    val websiteUrl: String,
    val tiktokUrl: String,
    val facebookUrl: String,
    val youtubeUrl: String,
    val version: Long,
    val updatedAt: String,
    val updatedBy: String?
)

/** Settings persistence is scoped by the owning application; no operational records are stored here. */
class SupabaseScopedSettingsRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) {
    suspend fun load(scope: String): ScopedSettingsSnapshot {
        require(scope in SCOPES)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/rest/v1/rpc/admin_get_scoped_settings",
                JSONObject().put("p_scope_key", scope).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Scoped settings could not be loaded.")
        }
        val root = JSONObject(response.body)
        require(root.optString("scope") == scope) { "Settings scope response mismatch." }
        val settingsRows = root.optJSONArray("settings") ?: org.json.JSONArray()
        val historyRows = root.optJSONArray("history") ?: org.json.JSONArray()
        val settings = buildList {
            for (index in 0 until settingsRows.length()) {
                val row = settingsRows.optJSONObject(index) ?: continue
                val id = row.optString("setting_id").trim()
                if (id.isNotBlank()) add(
                    ScopedSettingValue(
                        id, row.optString("value"), row.optLong("version", 0L),
                        row.optString("updated_at"), row.optString("updated_by")
                    )
                )
            }
        }
        val history = buildList {
            for (index in 0 until historyRows.length()) {
                val row = historyRows.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isNotBlank()) add(
                    ScopedSettingChange(
                        id, row.optString("setting_id"),
                        if (row.isNull("previous_value")) null else row.optString("previous_value"),
                        row.optString("next_value"), row.optLong("previous_version"),
                        row.optLong("next_version"), row.optString("actor_id"),
                        row.optString("created_at")
                    )
                )
            }
        }
        return ScopedSettingsSnapshot(scope, settings, history)
    }

    suspend fun save(
        scope: String,
        settingId: String,
        value: String,
        expectedVersion: Long,
        requestId: String = UUID.randomUUID().toString()
    ): ScopedSettingSaveResult {
        require(scope in SCOPES)
        require(settingId in allowedSettingIds(scope))
        require(expectedVersion >= 0L)
        require(value in allowedValues(settingId))
        require(runCatching { UUID.fromString(requestId) }.isSuccess)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/rest/v1/rpc/admin_upsert_scoped_setting",
                JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_scope_key", scope)
                    .put("p_setting_id", settingId)
                    .put("p_value", value)
                    .put("p_expected_version", expectedVersion)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 409) "Setting changed elsewhere. Reload before saving."
                else "Setting could not be saved."
            )
        }
        val result = JSONObject(response.body)
        require(result.optString("setting_id") == settingId && result.optString("value") == value)
        return ScopedSettingSaveResult(
            settingId, value, result.optLong("version", 0L),
            result.optBoolean("idempotent_replay", false)
        )
    }

    private fun allowedSettingIds(scope: String) = setOf(
        "$scope.locale.language", "$scope.locale.timezone", "$scope.locale.theme"
    )

    private fun allowedValues(settingId: String): Set<String> = when {
        settingId.endsWith(".locale.language") -> setOf("bn", "en")
        settingId.endsWith(".locale.timezone") -> setOf("Asia/Dhaka", "UTC")
        settingId.endsWith(".locale.theme") -> setOf("system", "light", "dark")
        else -> emptySet()
    }

    private companion object {
        val SCOPES = setOf("parent", "own", "supplier", "reseller")
    }
}
