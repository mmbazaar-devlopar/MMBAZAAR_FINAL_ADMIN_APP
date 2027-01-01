package com.mmbazaar.admin.feature.ownbusiness.marketing.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaign
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaignDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaignEvent
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCreativeAsset
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCreativeAssetDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCreativeEvent
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaignPage
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingRepository
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.util.UUID

class SupabaseOwnMarketingRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnMarketingRepository {

    override suspend fun searchCampaigns(
        query: String, status: String, offset: Int, limit: Int
    ): OwnMarketingCampaignPage {
        require(offset >= 0 && limit in 1..100 && query.length <= 120)
        val root = JSONObject(rpc("/rest/v1/rpc/admin_list_own_marketing_campaigns", JSONObject()
            .put("p_query", query.trim()).put("p_status", status)
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                rows.optJSONObject(index)?.let { add(mapCampaign(it)) }
            }
        }
        return OwnMarketingCampaignPage(items, root.optInt("total_count"), root.optBoolean("has_more"))
    }

    override suspend fun getCampaign(campaignId: String): OwnMarketingCampaign {
        require(campaignId.isNotBlank())
        val campaign = JSONObject(rpc(
            "/rest/v1/rpc/admin_get_own_marketing_campaign", JSONObject().put("p_campaign_id", campaignId)
        ))
        val launchProducts = JSONArray(rpc(
            "/rest/v1/rpc/admin_list_own_marketing_campaign_launch_products",
            JSONObject().put("p_campaign_id", campaignId)
        ))
        campaign.put("launch_products", launchProducts)
        return mapCampaign(campaign)
    }

    override suspend fun saveCampaign(
        campaignId: String?, expectedVersion: Long?, draft: OwnMarketingCampaignDraft
    ): OwnMarketingCampaign {
        val channels = JSONArray().apply { draft.channels.map(String::trim).filter(String::isNotBlank).distinct().forEach { put(it) } }
        val payload = JSONObject()
            .put("p_request_id", UUID.randomUUID().toString())
            .put("p_campaign_id", campaignId?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_expected_version", expectedVersion ?: JSONObject.NULL)
            .put("p_name", draft.name.trim()).put("p_objective", draft.objective.trim())
            .put("p_description", draft.description.trim()).put("p_channels", channels)
            .put("p_audience", draft.audience.trim())
            .put("p_budget_amount", draft.budgetAmount?.toPlainString() ?: JSONObject.NULL)
            .put("p_budget_currency", draft.budgetCurrency?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_start_date", draft.startDate).put("p_end_date", draft.endDate)
            .put("p_landing_page_url", draft.landingPageUrl.trim())
            .put("p_utm_source", draft.utmSource.trim()).put("p_utm_medium", draft.utmMedium.trim())
            .put("p_utm_campaign", draft.utmCampaign.trim()).put("p_utm_term", draft.utmTerm.trim())
            .put("p_utm_content", draft.utmContent.trim()).put("p_reason", draft.reason.trim())
        val result = JSONObject(rpc("/rest/v1/rpc/admin_save_own_marketing_campaign", payload))
        return getCampaign(result.optString("id"))
    }

    override suspend fun transitionCampaign(
        campaignId: String, expectedVersion: Long, action: String, reason: String
    ): OwnMarketingCampaign {
        rpc("/rest/v1/rpc/admin_transition_own_marketing_campaign", JSONObject()
            .put("p_campaign_id", campaignId).put("p_expected_version", expectedVersion)
            .put("p_action", action).put("p_reason", reason.trim()))
        return getCampaign(campaignId)
    }

    override suspend fun saveCreativeAsset(
        campaignId: String, creativeId: String?, expectedVersion: Long?, draft: OwnMarketingCreativeAssetDraft
    ): OwnMarketingCampaign {
        val channels = JSONArray().apply {
            draft.permittedChannels.map(String::trim).filter(String::isNotBlank).distinct().forEach { put(it) }
        }
        val payload = JSONObject()
            .put("p_request_id", UUID.randomUUID().toString())
            .put("p_creative_id", creativeId?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_expected_version", expectedVersion ?: JSONObject.NULL)
            .put("p_campaign_id", campaignId)
            .put("p_asset_type", draft.assetType.trim().lowercase())
            .put("p_title", draft.title.trim()).put("p_content_text", draft.contentText)
            .put("p_media_asset_id", draft.mediaAssetId?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_source_name", draft.sourceName.trim())
            .put("p_usage_rights", draft.usageRights.trim())
            .put("p_rights_reference", draft.rightsReference?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_rights_expires_at", draft.rightsExpiresAt?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_permitted_channels", channels).put("p_alt_text", draft.altText.trim())
            .put("p_reason", draft.reason.trim())
        rpc("/rest/v1/rpc/admin_save_own_marketing_creative", payload)
        return getCampaign(campaignId)
    }

    override suspend fun transitionCreativeAsset(
        campaignId: String, creativeId: String, expectedVersion: Long, action: String, reason: String
    ): OwnMarketingCampaign {
        rpc("/rest/v1/rpc/admin_transition_own_marketing_creative", JSONObject()
            .put("p_creative_id", creativeId).put("p_expected_version", expectedVersion)
            .put("p_action", action).put("p_reason", reason.trim()))
        return getCampaign(campaignId)
    }

    private fun mapLaunchProduct(row: JSONObject): OwnMarketingLaunchProduct {
        fun safeString(key: String): String = row.optString(key).takeIf { it.isNotBlank() && it != "null" }.orEmpty()
        val snapshot = row.optJSONObject("checklist_snapshot") ?: JSONObject()
        val checkRows = snapshot.optJSONArray("checks") ?: JSONArray()
        val checks = buildList {
            for (index in 0 until checkRows.length()) {
                val item = checkRows.optJSONObject(index) ?: continue
                add(OwnMarketingLaunchCheck(
                    key = item.optString("key"),
                    label = item.optString("label"),
                    passed = item.optBoolean("passed"),
                    evidence = item.optString("evidence")
                ))
            }
        }
        return OwnMarketingLaunchProduct(
            id = row.optString("id"),
            campaignId = row.optString("campaign_id"),
            productId = row.optString("product_id"),
            productTitle = row.optString("product_title"),
            productActive = row.optBoolean("product_active"),
            status = row.optString("status", "blocked"),
            version = row.optLong("version", 1),
            checkedBy = safeString("checked_by"),
            checkedAt = safeString("checked_at"),
            checks = checks
        )
    }

    private fun mapCreativeAsset(row: JSONObject): OwnMarketingCreativeAsset {
        fun safeString(key: String): String = row.optString(key).takeIf { it.isNotBlank() && it != "null" }.orEmpty()
        fun stringList(source: JSONArray?): List<String> = buildList {
            if (source != null) for (i in 0 until source.length()) {
                source.optString(i).trim().takeIf(String::isNotBlank)?.let(::add)
            }
        }
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(i) ?: continue
                add(OwnMarketingCreativeEvent(
                    eventType = event.optString("event_type"),
                    fromStatus = event.optString("from_status"),
                    toStatus = event.optString("to_status"),
                    version = event.optLong("version"),
                    reason = event.optString("reason"),
                    actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at"),
                    beforeStateJson = event.optJSONObject("before_state")?.toString() ?: "{}",
                    afterStateJson = event.optJSONObject("after_state")?.toString() ?: "{}"
                ))
            }
        }
        return OwnMarketingCreativeAsset(
            id = row.optString("id"), campaignId = row.optString("campaign_id"),
            assetType = row.optString("asset_type"), title = row.optString("title"),
            contentText = row.optString("content_text"), mediaAssetId = safeString("media_asset_id"),
            sourceName = row.optString("source_name"), sourceUrl = row.optString("source_url"),
            usageRights = row.optString("usage_rights"), rightsReference = safeString("rights_reference"),
            rightsExpiresAt = safeString("rights_expires_at"),
            permittedChannels = stringList(row.optJSONArray("permitted_channels")),
            altText = row.optString("alt_text"), status = row.optString("status"),
            version = row.optLong("version", 1), createdBy = row.optString("created_by"),
            updatedBy = row.optString("updated_by"),
            submittedBy = safeString("submitted_by"), submittedAt = safeString("submitted_at"),
            approvedBy = safeString("approved_by"),
            createdAt = row.optString("created_at"), updatedAt = row.optString("updated_at"),
            approvedAt = safeString("approved_at"), mediaFileName = safeString("media_file_name"),
            mediaMimeType = safeString("media_mime_type"), mediaByteSize = row.optLong("media_byte_size"),
            mediaSha256 = safeString("media_sha256"), mediaScanStatus = safeString("media_scan_status"),
            mediaProductId = safeString("media_product_id"), mediaActive = row.optBoolean("media_active"),
            mediaRightsCurrent = row.optBoolean("media_rights_current"), rightsValid = row.optBoolean("rights_valid"),
            events = events, eventTotalCount = row.optInt("event_total_count", events.size),
            eventHistoryTruncated = row.optBoolean("event_history_truncated"),
            creativeAssets = creativeAssets,
            launchProducts = launchProducts
        )
    }

    override suspend fun linkProductToCampaign(
        campaignId: String, productId: String, reason: String
    ): OwnMarketingCampaign {
        require(campaignId.isNotBlank() && productId.isNotBlank() && reason.trim().length in 4..500)
        rpc("/rest/v1/rpc/admin_link_own_marketing_campaign_product", JSONObject()
            .put("p_campaign_id", campaignId).put("p_product_id", productId)
            .put("p_reason", reason.trim()))
        return getCampaign(campaignId)
    }

    override suspend fun refreshLaunchChecklist(
        campaignId: String, launchProductId: String, expectedVersion: Long, reason: String
    ): OwnMarketingCampaign {
        require(campaignId.isNotBlank() && launchProductId.isNotBlank() &&
            expectedVersion > 0 && reason.trim().length in 4..500)
        rpc("/rest/v1/rpc/admin_refresh_own_marketing_campaign_launch_checklist", JSONObject()
            .put("p_launch_product_id", launchProductId)
            .put("p_expected_version", expectedVersion)
            .put("p_reason", reason.trim()))
        return getCampaign(campaignId)
    }

    private fun mapCampaign(row: JSONObject): OwnMarketingCampaign {
        val channelsJson = row.optJSONArray("channels") ?: JSONArray()
        val channels = buildList {
            for (index in 0 until channelsJson.length()) {
                channelsJson.optString(index).trim().takeIf(String::isNotBlank)?.let(::add)
            }
        }
        val creativeRows = row.optJSONArray("creatives") ?: JSONArray()
        val creativeAssets = buildList {
            for (i in 0 until creativeRows.length()) {
                creativeRows.optJSONObject(i)?.let { add(mapCreativeAsset(it)) }
            }
        }
        val launchRows = row.optJSONArray("launch_products") ?: JSONArray()
        val launchProducts = buildList {
            for (i in 0 until launchRows.length()) {
                launchRows.optJSONObject(i)?.let { add(mapLaunchProduct(it)) }
            }
        }
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(index) ?: continue
                add(OwnMarketingCampaignEvent(
                    eventType = event.optString("event_type"),
                    fromStatus = event.optString("from_status"),
                    toStatus = event.optString("to_status"),
                    version = event.optLong("version"),
                    reason = event.optString("reason"),
                    actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at"),
                    beforeStateJson = event.optJSONObject("before_state")?.toString() ?: "{}",
                    afterStateJson = event.optJSONObject("after_state")?.toString() ?: "{}"
                ))
            }
        }
        val amount = if (row.isNull("budget_amount")) null else
            BigDecimal(row.optString("budget_amount", "0"))
        return OwnMarketingCampaign(
            id = row.optString("id"), name = row.optString("name"),
            objective = row.optString("objective"), description = row.optString("description"),
            channels = channels, audience = row.optString("audience"),
            budgetAmount = amount,
            budgetCurrency = row.optString("budget_currency").takeIf { it.isNotBlank() && it != "null" },
            startDate = row.optString("start_date"), endDate = row.optString("end_date"),
            landingPageUrl = row.optString("landing_page_url"),
            utmSource = row.optString("utm_source"), utmMedium = row.optString("utm_medium"),
            utmCampaign = row.optString("utm_campaign"), utmTerm = row.optString("utm_term"),
            utmContent = row.optString("utm_content"), status = row.optString("status"),
            version = row.optLong("version", 1), ownerId = row.optString("owner_id"),
            createdBy = row.optString("created_by"), updatedBy = row.optString("updated_by"),
            approvedBy = row.optString("approved_by").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
            submittedBy = row.optString("submitted_by").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
            submittedAt = row.optString("submitted_at").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
            createdAt = row.optString("created_at"), updatedAt = row.optString("updated_at"),
            approvedAt = row.optString("approved_at"), events = events,
            eventTotalCount = row.optInt("event_total_count", events.size),
            eventHistoryTruncated = row.optBoolean("event_history_truncated")
        )
    }

    private suspend fun rpc(path: String, body: JSONObject): String {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = path, body = body.toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return response.body
    }
}
