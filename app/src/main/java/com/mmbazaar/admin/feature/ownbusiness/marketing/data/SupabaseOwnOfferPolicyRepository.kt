package com.mmbazaar.admin.feature.ownbusiness.marketing.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicy
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyEvent
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyPage
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SupabaseOwnOfferPolicyRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnOfferPolicyRepository {
    override suspend fun search(kind: String, query: String, offset: Int, limit: Int): OwnOfferPolicyPage {
        require(kind in setOf("all", "coupon", "referral", "loyalty"))
        require(offset >= 0 && limit in 1..100 && query.length <= 120)
        val root = JSONObject(rpc("/rest/v1/rpc/admin_list_own_marketing_offer_policies",
            JSONObject().put("p_kind", kind).put("p_query", query.trim())
                .put("p_offset", offset).put("p_limit", limit)))
        val rows = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until rows.length()) rows.optJSONObject(i)?.let { add(map(it)) }
        }
        return OwnOfferPolicyPage(items, root.optInt("total_count"), root.optBoolean("has_more"))
    }

    override suspend fun get(policyId: String): OwnOfferPolicy {
        require(policyId.isNotBlank())
        return map(JSONObject(rpc("/rest/v1/rpc/admin_get_own_marketing_offer_policy",
            JSONObject().put("p_policy_id", policyId))))
    }

    override suspend fun save(
        policyId: String?, expectedVersion: Long?, draft: OwnOfferPolicyDraft
    ): OwnOfferPolicy {
        require(draft.kind in setOf("coupon", "referral", "loyalty"))
        require(draft.name.trim().length in 3..120 && draft.reason.trim().length in 4..500)
        val result = JSONObject(rpc("/rest/v1/rpc/admin_save_own_marketing_offer_policy",
            JSONObject().put("p_request_id", UUID.randomUUID().toString())
                .put("p_policy_id", policyId ?: JSONObject.NULL)
                .put("p_expected_version", expectedVersion ?: JSONObject.NULL)
                .put("p_kind", draft.kind).put("p_name", draft.name.trim())
                .put("p_code", draft.code?.trim()?.uppercase()?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
                .put("p_policy", draft.policy).put("p_reason", draft.reason.trim())))
        return get(result.getString("id"))
    }

    override suspend fun transition(
        policyId: String, expectedVersion: Long, action: String, reason: String
    ): OwnOfferPolicy {
        require(policyId.isNotBlank() && expectedVersion > 0 && action in setOf("submit", "approve", "reject", "archive"))
        require(reason.trim().length in 4..500)
        rpc("/rest/v1/rpc/admin_transition_own_marketing_offer_policy",
            JSONObject().put("p_policy_id", policyId).put("p_expected_version", expectedVersion)
                .put("p_action", action).put("p_reason", reason.trim()))
        return get(policyId)
    }

    private fun map(row: JSONObject): OwnOfferPolicy {
        fun safe(key: String): String = row.optString(key).takeIf { it.isNotBlank() && it != "null" }.orEmpty()
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(i) ?: continue
                add(OwnOfferPolicyEvent(
                    eventType = event.optString("event_type"),
                    fromStatus = safeValue(event, "from_status"),
                    toStatus = event.optString("to_status"),
                    version = event.optLong("version"),
                    reason = event.optString("reason"),
                    actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at")
                ))
            }
        }
        return OwnOfferPolicy(
            id = row.optString("id"), kind = row.optString("kind"), name = row.optString("name"),
            code = safe("code"), policy = row.optJSONObject("policy") ?: JSONObject(),
            status = row.optString("status"), version = row.optLong("version"),
            createdBy = safe("created_by"), updatedBy = safe("updated_by"),
            submittedBy = safe("submitted_by"), approvedBy = safe("approved_by"),
            createdAt = safe("created_at"), updatedAt = safe("updated_at"),
            submittedAt = safe("submitted_at"), approvedAt = safe("approved_at"), events = events
        )
    }

    private fun safeValue(row: JSONObject, key: String): String =
        row.optString(key).takeIf { it.isNotBlank() && it != "null" }.orEmpty()

    private suspend fun rpc(path: String, body: JSONObject): String {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = path, body = body.toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return response.body
    }
}
