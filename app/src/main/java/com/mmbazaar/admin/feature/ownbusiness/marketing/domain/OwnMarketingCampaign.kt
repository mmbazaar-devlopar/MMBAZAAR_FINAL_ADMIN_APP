package com.mmbazaar.admin.feature.ownbusiness.marketing.domain

data class OwnMarketingCampaignEvent(
    val id: String,
    val eventType: String,
    val fromStatus: String,
    val toStatus: String,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnMarketingCampaign(
    val id: String,
    val campaignCode: String,
    val name: String,
    val objective: String,
    val channels: List<String>,
    val ownerId: String,
    val startsAt: String,
    val endsAt: String,
    val plannedBudgetMinor: Long?,
    val budgetCurrency: String?,
    val landingPageUrl: String,
    val notes: String,
    val status: String,
    val version: Long,
    val submittedBy: String,
    val submittedAt: String,
    val reviewedBy: String,
    val reviewedAt: String,
    val reviewReason: String,
    val createdAt: String,
    val updatedAt: String,
    val events: List<OwnMarketingCampaignEvent> = emptyList(),
    val eventTotalCount: Int = events.size,
    val eventHistoryTruncated: Boolean = false
)

data class OwnMarketingCampaignDraft(
    val id: String? = null,
    val expectedVersion: Long? = null,
    val campaignCode: String,
    val name: String,
    val objective: String,
    val channels: List<String>,
    val ownerId: String,
    val startsAt: String,
    val endsAt: String,
    val plannedBudgetMinor: Long? = null,
    val budgetCurrency: String? = null,
    val landingPageUrl: String = "",
    val notes: String = ""
)

data class OwnMarketingCampaignPage(
    val items: List<OwnMarketingCampaign>,
    val totalCount: Int,
    val hasMore: Boolean
)

interface OwnMarketingCampaignRepository {
    suspend fun search(
        query: String, status: String, from: String?, to: String?, offset: Int, limit: Int
    ): OwnMarketingCampaignPage
    suspend fun get(campaignId: String): OwnMarketingCampaign
    suspend fun save(requestId: String, draft: OwnMarketingCampaignDraft): OwnMarketingCampaign
    suspend fun submit(campaignId: String, expectedVersion: Long, reason: String): OwnMarketingCampaign
    suspend fun review(campaignId: String, expectedVersion: Long, approve: Boolean, reason: String): OwnMarketingCampaign
    suspend fun transition(campaignId: String, expectedVersion: Long, action: String, reason: String): OwnMarketingCampaign
}
