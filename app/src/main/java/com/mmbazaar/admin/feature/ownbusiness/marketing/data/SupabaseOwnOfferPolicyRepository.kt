package com.mmbazaar.admin.feature.ownbusiness.marketing.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicy
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyEvent
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyPage
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreview
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreviewLine
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnReferralAttributionDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCustomerContactVerificationDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnRepeatPurchaseReminderDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnRepeatPurchaseReminderPolicy
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnRepeatPurchaseReminderPolicyPage
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnStaleOrderFollowupDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnStaleOrderFollowupPolicy
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnStaleOrderFollowupPolicyPage
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.math.BigDecimal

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

    override suspend fun previewCoupon(
        code: String, channel: String, items: List<OwnCouponPreviewLine>
    ): OwnCouponPreview {
        require(code.trim().length in 3..40 && channel in setOf("website", "app", "social", "messaging", "offline"))
        require(items.isNotEmpty() && items.size <= 100 &&
            items.all { it.productId.isNotBlank() && it.quantity in 1..9999 } &&
            items.map { it.productId }.distinct().size == items.size)
        val payloadItems = JSONArray().apply {
            items.forEach { put(JSONObject().put("product_id", it.productId).put("quantity", it.quantity)) }
        }
        val result = JSONObject(rpc("/rest/v1/rpc/admin_preview_own_coupon_policy",
            JSONObject().put("p_code", code.trim().uppercase())
                .put("p_channel", channel).put("p_items", payloadItems)))
        val reasons = result.optJSONArray("blocked_reasons") ?: JSONArray()
        return OwnCouponPreview(
            eligible = result.optBoolean("eligible"),
            policyName = result.optString("policy_name"),
            code = result.optString("code", code.trim().uppercase()),
            channel = result.optString("channel", channel),
            itemCount = result.optInt("item_count", items.size),
            subtotal = BigDecimal(result.opt("subtotal")?.toString() ?: "0"),
            discountType = result.optString("discount_type"),
            discountAmount = BigDecimal(result.opt("discount_amount")?.toString() ?: "0"),
            payableBeforeDelivery = BigDecimal(result.opt("payable_before_delivery")?.toString() ?: "0"),
            blockedReasons = buildList {
                for (i in 0 until reasons.length()) reasons.optString(i).takeIf(String::isNotBlank)?.let(::add)
            },
            usageCapStatus = result.optString("usage_cap_status"),
            budgetConsumptionStatus = result.optString("budget_consumption_status"),
            marginStatus = result.optString("margin_status"),
            marginNote = result.optString("margin_note")
        )
    }

    override suspend fun recordCustomerContactVerification(draft: OwnCustomerContactVerificationDraft): JSONObject {
        require(runCatching { UUID.fromString(draft.requestId) }.isSuccess)
        require(draft.customerKey.trim().isNotEmpty() && draft.customerKey.length <= 200)
        require(draft.channel in setOf("phone", "email") && draft.action in setOf("verified", "revoked"))
        require(draft.evidenceReference.trim().length in 1..500)
        require(draft.reason.trim().length in 4..500)
        return JSONObject(rpc("/rest/v1/rpc/admin_record_own_customer_contact_verification",
            JSONObject().put("p_request_id", draft.requestId)
                .put("p_customer_key", draft.customerKey.trim())
                .put("p_channel", draft.channel)
                .put("p_action", draft.action)
                .put("p_evidence_reference", draft.evidenceReference.trim())
                .put("p_reason", draft.reason.trim())))
    }

    override suspend fun recordReferralAttribution(draft: OwnReferralAttributionDraft): JSONObject {
        require(runCatching { UUID.fromString(draft.requestId) }.isSuccess)
        require(runCatching { UUID.fromString(draft.policyId) }.isSuccess)
        require(draft.referrerCustomerKey.trim().isNotEmpty() && draft.refereeCustomerKey.trim().isNotEmpty())
        require(draft.referrerCustomerKey != draft.refereeCustomerKey)
        require(draft.qualifyingOrderId.trim().isNotEmpty())
        require(draft.evidenceReference.trim().length in 1..500)
        require(draft.reason.trim().length in 4..500)
        return JSONObject(rpc("/rest/v1/rpc/admin_record_own_referral_attribution",
            JSONObject().put("p_request_id", draft.requestId)
                .put("p_policy_id", draft.policyId)
                .put("p_referrer_customer_key", draft.referrerCustomerKey.trim())
                .put("p_referee_customer_key", draft.refereeCustomerKey.trim())
                .put("p_qualifying_order_id", draft.qualifyingOrderId.trim())
                .put("p_evidence_reference", draft.evidenceReference.trim())
                .put("p_reason", draft.reason.trim())))
    }

    override suspend fun previewReferralLoyalty(policyId: String, customerKey: String): JSONObject {
        require(runCatching { UUID.fromString(policyId) }.isSuccess)
        require(customerKey.trim().isNotEmpty() && customerKey.length <= 200)
        return JSONObject(rpc("/rest/v1/rpc/admin_preview_own_referral_loyalty",
            JSONObject().put("p_policy_id", policyId)
                .put("p_customer_key", customerKey.trim())))
    }

    override suspend fun listRepeatPurchaseReminderPolicies(
        status: String, offset: Int, limit: Int
    ): OwnRepeatPurchaseReminderPolicyPage {
        require(status in setOf("all", "draft", "in_review", "approved", "rejected", "archived"))
        require(offset >= 0 && limit in 1..100)
        val root = JSONObject(rpc("/rest/v1/rpc/admin_list_own_repeat_purchase_reminder_policies",
            JSONObject().put("p_status", status).put("p_offset", offset).put("p_limit", limit)))
        val rows = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until rows.length()) rows.optJSONObject(i)?.let { add(mapRepeatPurchasePolicy(it)) }
        }
        return OwnRepeatPurchaseReminderPolicyPage(items, root.optInt("total_count"), root.optBoolean("has_more"))
    }

    override suspend fun saveRepeatPurchaseReminderPolicy(
        policyId: String?, expectedVersion: Long?, draft: OwnRepeatPurchaseReminderDraft
    ): JSONObject {
        require(draft.name.trim().length in 3..120)
        require(draft.minimumDaysAfterDelivery in 1..3650)
        require(draft.frequencyWindowDays in 1..90)
        require(draft.maxCustomerMessagesPerWindow in 1..20)
        require(draft.allowedChannels.isNotEmpty() && draft.allowedChannels.all { it in setOf("email", "sms", "whatsapp", "push") })
        require(draft.reason.trim().length in 4..500)
        val channels = JSONArray().apply { draft.allowedChannels.distinct().forEach { put(it) } }
        return JSONObject(rpc("/rest/v1/rpc/admin_save_own_repeat_purchase_reminder_policy",
            JSONObject().put("p_request_id", UUID.randomUUID().toString())
                .put("p_policy_id", policyId ?: JSONObject.NULL)
                .put("p_expected_version", expectedVersion ?: JSONObject.NULL)
                .put("p_name", draft.name.trim())
                .put("p_minimum_days_after_delivery", draft.minimumDaysAfterDelivery)
                .put("p_frequency_window_days", draft.frequencyWindowDays)
                .put("p_max_customer_messages_per_window", draft.maxCustomerMessagesPerWindow)
                .put("p_allowed_channels", channels).put("p_reason", draft.reason.trim())))
    }

    override suspend fun transitionRepeatPurchaseReminderPolicy(
        policyId: String, expectedVersion: Long, action: String, reason: String
    ): JSONObject {
        require(runCatching { UUID.fromString(policyId) }.isSuccess)
        require(action in setOf("submit", "approve", "reject", "archive"))
        require(reason.trim().length in 4..500)
        return JSONObject(rpc("/rest/v1/rpc/admin_transition_own_repeat_purchase_reminder_policy",
            JSONObject().put("p_policy_id", policyId).put("p_expected_version", expectedVersion)
                .put("p_action", action).put("p_reason", reason.trim())))
    }

    override suspend fun previewRepeatPurchaseReminder(
        policyId: String, customerKey: String, channel: String
    ): JSONObject {
        require(runCatching { UUID.fromString(policyId) }.isSuccess)
        require(customerKey.trim().isNotEmpty() && customerKey.length <= 200)
        require(channel in setOf("email", "sms", "whatsapp", "push"))
        return JSONObject(rpc("/rest/v1/rpc/admin_preview_own_repeat_purchase_reminder",
            JSONObject().put("p_policy_id", policyId)
                .put("p_customer_key", customerKey.trim()).put("p_channel", channel)))
    }

    override suspend fun listStaleOrderFollowupPolicies(
        status: String, offset: Int, limit: Int
    ): OwnStaleOrderFollowupPolicyPage {
        require(status in setOf("all", "draft", "in_review", "approved", "rejected", "archived"))
        require(offset >= 0 && limit in 1..100)
        val root = JSONObject(rpc("/rest/v1/rpc/admin_list_own_stale_order_followup_policies",
            JSONObject().put("p_status", status).put("p_offset", offset).put("p_limit", limit)))
        val rows = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until rows.length()) rows.optJSONObject(i)?.let { add(mapStaleOrderFollowupPolicy(it)) }
        }
        return OwnStaleOrderFollowupPolicyPage(items, root.optInt("total_count"), root.optBoolean("has_more"))
    }

    override suspend fun saveStaleOrderFollowupPolicy(
        policyId: String?, expectedVersion: Long?, draft: OwnStaleOrderFollowupDraft
    ): JSONObject {
        require(draft.name.trim().length in 3..120)
        require(draft.minimumDaysWithoutProgress in 1..3650)
        require(draft.frequencyWindowDays in 1..90)
        require(draft.maxCustomerMessagesPerWindow in 1..20)
        require(draft.allowedChannels.isNotEmpty() && draft.allowedChannels.all { it in setOf("email", "sms", "whatsapp", "push") })
        require(draft.reason.trim().length in 4..500)
        val channels = JSONArray().apply { draft.allowedChannels.distinct().forEach { put(it) } }
        return JSONObject(rpc("/rest/v1/rpc/admin_save_own_stale_order_followup_policy",
            JSONObject().put("p_request_id", UUID.randomUUID().toString())
                .put("p_policy_id", policyId ?: JSONObject.NULL)
                .put("p_expected_version", expectedVersion ?: JSONObject.NULL)
                .put("p_name", draft.name.trim())
                .put("p_minimum_days_without_progress", draft.minimumDaysWithoutProgress)
                .put("p_frequency_window_days", draft.frequencyWindowDays)
                .put("p_max_customer_messages_per_window", draft.maxCustomerMessagesPerWindow)
                .put("p_allowed_channels", channels).put("p_reason", draft.reason.trim())))
    }

    override suspend fun transitionStaleOrderFollowupPolicy(
        policyId: String, expectedVersion: Long, action: String, reason: String
    ): JSONObject {
        require(runCatching { UUID.fromString(policyId) }.isSuccess)
        require(action in setOf("submit", "approve", "reject", "archive"))
        require(reason.trim().length in 4..500)
        return JSONObject(rpc("/rest/v1/rpc/admin_transition_own_stale_order_followup_policy",
            JSONObject().put("p_policy_id", policyId).put("p_expected_version", expectedVersion)
                .put("p_action", action).put("p_reason", reason.trim())))
    }

    override suspend fun previewStaleOrderFollowup(
        policyId: String, customerKey: String, channel: String
    ): JSONObject {
        require(runCatching { UUID.fromString(policyId) }.isSuccess)
        require(customerKey.trim().isNotEmpty() && customerKey.length <= 200)
        require(channel in setOf("email", "sms", "whatsapp", "push"))
        return JSONObject(rpc("/rest/v1/rpc/admin_preview_own_stale_order_followup",
            JSONObject().put("p_policy_id", policyId)
                .put("p_customer_key", customerKey.trim()).put("p_channel", channel)))
    }

    private fun mapStaleOrderFollowupPolicy(row: JSONObject): OwnStaleOrderFollowupPolicy {
        fun safe(key: String) = row.optString(key).takeIf { it.isNotBlank() && it != "null" }.orEmpty()
        val channels = row.optJSONArray("allowed_channels") ?: JSONArray()
        val channelList = buildList {
            for (i in 0 until channels.length()) channels.optString(i).takeIf(String::isNotBlank)?.let(::add)
        }
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(i) ?: continue
                add(OwnOfferPolicyEvent(
                    eventType = event.optString("event_type"),
                    fromStatus = safeEvent(event, "from_status"),
                    toStatus = event.optString("to_status"),
                    version = event.optLong("version"),
                    reason = event.optString("reason"),
                    actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at")
                ))
            }
        }
        return OwnStaleOrderFollowupPolicy(
            id = row.optString("id"), name = row.optString("name"),
            minimumDaysWithoutProgress = row.optInt("minimum_days_without_progress"),
            frequencyWindowDays = row.optInt("frequency_window_days"),
            maxCustomerMessagesPerWindow = row.optInt("max_customer_messages_per_window"),
            allowedChannels = channelList, status = row.optString("status"),
            version = row.optLong("version"), createdBy = safe("created_by"), updatedBy = safe("updated_by"),
            submittedBy = safe("submitted_by"), approvedBy = safe("approved_by"),
            createdAt = safe("created_at"), updatedAt = safe("updated_at"),
            submittedAt = safe("submitted_at"), approvedAt = safe("approved_at"), events = events
        )
    }

    private fun mapRepeatPurchasePolicy(row: JSONObject): OwnRepeatPurchaseReminderPolicy {
        fun safe(key: String) = row.optString(key).takeIf { it.isNotBlank() && it != "null" }.orEmpty()
        val channels = row.optJSONArray("allowed_channels") ?: JSONArray()
        val channelList = buildList {
            for (i in 0 until channels.length()) channels.optString(i).takeIf(String::isNotBlank)?.let(::add)
        }
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(i) ?: continue
                add(OwnOfferPolicyEvent(
                    eventType = event.optString("event_type"),
                    fromStatus = safeEvent(event, "from_status"),
                    toStatus = event.optString("to_status"),
                    version = event.optLong("version"),
                    reason = event.optString("reason"),
                    actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at")
                ))
            }
        }
        return OwnRepeatPurchaseReminderPolicy(
            id = row.optString("id"), name = row.optString("name"),
            minimumDaysAfterDelivery = row.optInt("minimum_days_after_delivery"),
            frequencyWindowDays = row.optInt("frequency_window_days"),
            maxCustomerMessagesPerWindow = row.optInt("max_customer_messages_per_window"),
            allowedChannels = channelList, status = row.optString("status"),
            version = row.optLong("version"), createdBy = safe("created_by"), updatedBy = safe("updated_by"),
            submittedBy = safe("submitted_by"), approvedBy = safe("approved_by"),
            createdAt = safe("created_at"), updatedAt = safe("updated_at"),
            submittedAt = safe("submitted_at"), approvedAt = safe("approved_at"), events = events
        )
    }

    private fun safeEvent(event: JSONObject, key: String) =
        event.optString(key).takeIf { it.isNotBlank() && it != "null" }.orEmpty()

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
