package com.mmbazaar.admin.feature.ownbusiness.marketing.domain

import org.json.JSONObject
import java.math.BigDecimal

data class OwnOfferPolicyDraft(
    val kind: String,
    val name: String,
    val code: String?,
    val policy: JSONObject,
    val reason: String
)

data class OwnOfferPolicyEvent(
    val eventType: String,
    val fromStatus: String,
    val toStatus: String,
    val version: Long,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnOfferPolicy(
    val id: String,
    val kind: String,
    val name: String,
    val code: String,
    val policy: JSONObject,
    val status: String,
    val version: Long,
    val createdBy: String,
    val updatedBy: String,
    val submittedBy: String,
    val approvedBy: String,
    val createdAt: String,
    val updatedAt: String,
    val submittedAt: String,
    val approvedAt: String,
    val events: List<OwnOfferPolicyEvent> = emptyList()
)

data class OwnOfferPolicyPage(
    val items: List<OwnOfferPolicy>,
    val totalCount: Int,
    val hasMore: Boolean
)

data class OwnCouponPreviewLine(val productId: String, val quantity: Int)

data class OwnCustomerContactVerificationDraft(
    val requestId: String,
    val customerKey: String,
    val channel: String,
    val action: String,
    val evidenceReference: String,
    val reason: String
)

data class OwnReferralAttributionDraft(
    val requestId: String,
    val policyId: String,
    val referrerCustomerKey: String,
    val refereeCustomerKey: String,
    val qualifyingOrderId: String,
    val evidenceReference: String,
    val reason: String
)

data class OwnCouponMarginLine(
    val productId: String,
    val productTitle: String,
    val quantity: Int,
    val lineSubtotal: BigDecimal,
    val allocatedDiscount: BigDecimal,
    val verifiedUnitCost: BigDecimal?,
    val estimatedCost: BigDecimal?,
    val estimatedMargin: BigDecimal?,
    val status: String
)

data class OwnCouponPreview(
    val eligible: Boolean,
    val policyName: String,
    val code: String,
    val channel: String,
    val itemCount: Int,
    val subtotal: BigDecimal,
    val discountType: String,
    val discountAmount: BigDecimal,
    val payableBeforeDelivery: BigDecimal,
    val blockedReasons: List<String>,
    val usageCapStatus: String,
    val budgetConsumptionStatus: String,
    val marginStatus: String,
    val marginNote: String,
    val marginLines: List<OwnCouponMarginLine> = emptyList(),
    val estimatedCostTotal: BigDecimal? = null,
    val estimatedMarginAfterDiscount: BigDecimal? = null
)

data class OwnRepeatPurchaseReminderDraft(
    val name: String,
    val minimumDaysAfterDelivery: Int,
    val frequencyWindowDays: Int,
    val maxCustomerMessagesPerWindow: Int,
    val allowedChannels: List<String>,
    val reason: String
)

data class OwnRepeatPurchaseReminderPolicy(
    val id: String,
    val name: String,
    val minimumDaysAfterDelivery: Int,
    val frequencyWindowDays: Int,
    val maxCustomerMessagesPerWindow: Int,
    val allowedChannels: List<String>,
    val status: String,
    val version: Long,
    val createdBy: String,
    val updatedBy: String,
    val submittedBy: String,
    val approvedBy: String,
    val createdAt: String,
    val updatedAt: String,
    val submittedAt: String,
    val approvedAt: String,
    val events: List<OwnOfferPolicyEvent> = emptyList()
)

data class OwnRepeatPurchaseReminderPolicyPage(
    val items: List<OwnRepeatPurchaseReminderPolicy>,
    val totalCount: Int,
    val hasMore: Boolean
)


data class OwnStaleOrderFollowupDraft(
    val name: String,
    val minimumDaysWithoutProgress: Int,
    val frequencyWindowDays: Int,
    val maxCustomerMessagesPerWindow: Int,
    val allowedChannels: List<String>,
    val reason: String
)

data class OwnStaleOrderFollowupPolicy(
    val id: String,
    val name: String,
    val minimumDaysWithoutProgress: Int,
    val frequencyWindowDays: Int,
    val maxCustomerMessagesPerWindow: Int,
    val allowedChannels: List<String>,
    val status: String,
    val version: Long,
    val createdBy: String,
    val updatedBy: String,
    val submittedBy: String,
    val approvedBy: String,
    val createdAt: String,
    val updatedAt: String,
    val submittedAt: String,
    val approvedAt: String,
    val events: List<OwnOfferPolicyEvent> = emptyList()
)

data class OwnStaleOrderFollowupPolicyPage(
    val items: List<OwnStaleOrderFollowupPolicy>,
    val totalCount: Int,
    val hasMore: Boolean
)

interface OwnOfferPolicyRepository {
    suspend fun search(kind: String, query: String, offset: Int, limit: Int): OwnOfferPolicyPage
    suspend fun get(policyId: String): OwnOfferPolicy
    suspend fun save(policyId: String?, expectedVersion: Long?, draft: OwnOfferPolicyDraft): OwnOfferPolicy
    suspend fun transition(policyId: String, expectedVersion: Long, action: String, reason: String): OwnOfferPolicy
    suspend fun previewCoupon(code: String, channel: String, items: List<OwnCouponPreviewLine>): OwnCouponPreview
    suspend fun recordCustomerContactVerification(draft: OwnCustomerContactVerificationDraft): JSONObject
    suspend fun recordReferralAttribution(draft: OwnReferralAttributionDraft): JSONObject
    suspend fun previewReferralLoyalty(policyId: String, customerKey: String): JSONObject
    suspend fun listRepeatPurchaseReminderPolicies(status: String, offset: Int, limit: Int): OwnRepeatPurchaseReminderPolicyPage
    suspend fun saveRepeatPurchaseReminderPolicy(policyId: String?, expectedVersion: Long?, draft: OwnRepeatPurchaseReminderDraft): JSONObject
    suspend fun transitionRepeatPurchaseReminderPolicy(policyId: String, expectedVersion: Long, action: String, reason: String): JSONObject
    suspend fun previewRepeatPurchaseReminder(policyId: String, customerKey: String, channel: String): JSONObject
    suspend fun listStaleOrderFollowupPolicies(status: String, offset: Int, limit: Int): OwnStaleOrderFollowupPolicyPage
    suspend fun saveStaleOrderFollowupPolicy(policyId: String?, expectedVersion: Long?, draft: OwnStaleOrderFollowupDraft): JSONObject
    suspend fun transitionStaleOrderFollowupPolicy(policyId: String, expectedVersion: Long, action: String, reason: String): JSONObject
    suspend fun previewStaleOrderFollowup(policyId: String, customerKey: String, channel: String): JSONObject
}
