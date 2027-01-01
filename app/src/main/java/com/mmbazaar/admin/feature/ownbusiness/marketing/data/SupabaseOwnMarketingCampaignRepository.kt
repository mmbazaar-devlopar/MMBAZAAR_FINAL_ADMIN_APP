package com.mmbazaar.admin.feature.ownbusiness.marketing.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.*
import org.json.JSONArray
import org.json.JSONObject

class SupabaseOwnMarketingCampaignRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnMarketingCampaignRepository {

    override suspend fun search(
        query: String, status: String, from: String?, to: String?, offset: Int, limit: Int
    ): OwnMarketingCampaignPage {
        require(offset >= 0 && limit in 1..100 && query.length <= 120)
        val root = JSONObject(rpc("/rest/v1/rpc/admin_search_own_marketing_campaigns", JSONObject()
            .put("p_query", query.trim()).put("p_status", status)
            .put("p_from", from?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_to", to?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                rows.optJSONObject(index)?.let { add(mapCampaign(it)) }
            }
        }
        return OwnMarketingCampaignPage(items, root.optInt("total_count"), root.optBoolean("has_more"))
    }

    override suspend fun get(campaignId: String): OwnMarketingCampaign {
        require(campaignId.isNotBlank())
        return mapCampaign(JSONObject(rpc(
            "/rest/v1/rpc/admin_get_own_marketing_campaign",
            JSONObject().put("p_campaign_id", campaignId)
        )))
    }

    override suspend fun save(requestId: String, draft: OwnMarketingCampaignDraft): OwnMarketingCampaign {
        require(requestId.isNotBlank())
        val channels = JSONArray().apply { draft.channels.distinct().forEach(::put) }
        val result = JSONObject(rpc("/rest/v1/rpc/admin_save_own_marketing_campaign", JSONObject()
            .put("p_request_id", requestId)
            .put("p_campaign_id", draft.id ?: JSONObject.NULL)
            .put("p_expected_version", draft.expectedVersion ?: JSONObject.NULL)
            .put("p_campaign_code", draft.campaignCode.trim().uppercase())
            .put("p_name", draft.name.trim())
            .put("p_objective", draft.objective.trim())
            .put("p_channels", channels)
            .put("p_owner_id", draft.ownerId.trim())
            .put("p_starts_at", draft.startsAt.trim())
            .put("p_ends_at", draft.endsAt.trim())
            .put("p_planned_budget_minor", draft.plannedBudgetMinor ?: JSONObject.NULL)
            .put("p_budget_currency", draft.budgetCurrency?.trim()?.uppercase() ?: JSONObject.NULL)
            .put("p_landing_page_url", draft.landingPageUrl.trim())
            .put("p_notes", draft.notes.trim())))
        return get(result.optString("id"))
    }

    override suspend fun submit(
        campaignId: String, expectedVersion: Long, reason: String
    ): OwnMarketingCampaign {
        rpc("/rest/v1/rpc/admin_submit_own_marketing_campaign", JSONObject()
            .put("p_campaign_id", campaignId).put("p_expected_version", expectedVersion)
            .put("p_reason", reason.trim()))
        return get(campaignId)
    }

    override suspend fun review(
        campaignId: String, expectedVersion: Long, approve: Boolean, reason: String
    ): OwnMarketingCampaign {
        rpc("/rest/v1/rpc/admin_review_own_marketing_campaign", JSONObject()
            .put("p_campaign_id", campaignId).put("p_expected_version", expectedVersion)
            .put("p_approve", approve).put("p_reason", reason.trim()))
        return get(campaignId)
    }

    override suspend fun transition(
        campaignId: String, expectedVersion: Long, action: String, reason: String
    ): OwnMarketingCampaign {
        rpc("/rest/v1/rpc/admin_transition_own_marketing_campaign", JSONObject()
            .put("p_campaign_id", campaignId).put("p_expected_version", expectedVersion)
            .put("p_action", action).put("p_reason", reason.trim()))
        return get(campaignId)
    }

    private fun mapCampaign(row: JSONObject): OwnMarketingCampaign {
        val channelRows = row.optJSONArray("channels") ?: JSONArray()
        val channels = buildList {
            for (i in 0 until channelRows.length()) channelRows.optString(i).takeIf(String::isNotBlank)?.let(::add)
        }
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventRows.length()) {
                val item = eventRows.optJSONObject(i) ?: continue
                add(OwnMarketingCampaignEvent(
                    id = item.optString("id"),
                    eventType = item.optString("event_type"),
                    fromStatus = item.optString("from_status"),
                    toStatus = item.optString("to_status"),
                    reason = item.optString("reason"),
                    actorId = item.optString("actor_id"),
                    createdAt = item.optString("created_at")
                ))
            }
        }
        return OwnMarketingCampaign(
            id = row.optString("id"),
            campaignCode = row.optString("campaign_code"),
            name = row.optString("name"),
            objective = row.optString("objective"),
            channels = channels,
            ownerId = row.optString("owner_id"),
            startsAt = row.optString("starts_at"),
            endsAt = row.optString("ends_at"),
            plannedBudgetMinor = if (row.isNull("planned_budget_minor")) null else row.optLong("planned_budget_minor"),
            budgetCurrency = row.optString("budget_currency").takeIf(String::isNotBlank),
            landingPageUrl = row.optString("landing_page_url"),
            notes = row.optString("notes"),
            status = row.optString("status"),
            version = row.optLong("version", 1),
            submittedBy = row.optString("submitted_by"),
            submittedAt = row.optString("submitted_at"),
            reviewedBy = row.optString("reviewed_by"),
            reviewedAt = row.optString("reviewed_at"),
            reviewReason = row.optString("review_reason"),
            createdAt = row.optString("created_at"),
            updatedAt = row.optString("updated_at"),
            events = events,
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
