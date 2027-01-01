package com.mmbazaar.admin.feature.ownbusiness.marketing.domain

import java.math.BigDecimal

data class OwnMarketingCampaignDraft(
    val name: String,
    val objective: String,
    val description: String,
    val channels: List<String>,
    val audience: String,
    val budgetAmount: BigDecimal?,
    val budgetCurrency: String?,
    val startDate: String,
    val endDate: String,
    val landingPageUrl: String,
    val utmSource: String,
    val utmMedium: String,
    val utmCampaign: String,
    val utmTerm: String,
    val utmContent: String,
    val reason: String
)

data class OwnMarketingCampaignEvent(
    val eventType: String,
    val fromStatus: String,
    val toStatus: String,
    val version: Long,
    val reason: String,
    val actorId: String,
    val createdAt: String,
    val beforeStateJson: String = "{}",
    val afterStateJson: String = "{}"
)

data class OwnMarketingCampaign(
    val id: String,
    val name: String,
    val objective: String,
    val description: String,
    val channels: List<String>,
    val audience: String,
    val budgetAmount: BigDecimal?,
    val budgetCurrency: String?,
    val startDate: String,
    val endDate: String,
    val landingPageUrl: String,
    val utmSource: String,
    val utmMedium: String,
    val utmCampaign: String,
    val utmTerm: String,
    val utmContent: String,
    val status: String,
    val version: Long,
    val ownerId: String,
    val createdBy: String,
    val updatedBy: String,
    val approvedBy: String,
    val createdAt: String,
    val updatedAt: String,
    val approvedAt: String,
    val events: List<OwnMarketingCampaignEvent> = emptyList(),
    val eventTotalCount: Int = events.size,
    val eventHistoryTruncated: Boolean = false
)

data class OwnMarketingCampaignPage(
    val items: List<OwnMarketingCampaign>,
    val totalCount: Int,
    val hasMore: Boolean
)

interface OwnMarketingRepository {
    suspend fun searchCampaigns(query: String, status: String, offset: Int, limit: Int): OwnMarketingCampaignPage
    suspend fun getCampaign(campaignId: String): OwnMarketingCampaign
    suspend fun saveCampaign(campaignId: String?, expectedVersion: Long?, draft: OwnMarketingCampaignDraft): OwnMarketingCampaign
    suspend fun transitionCampaign(campaignId: String, expectedVersion: Long, action: String, reason: String): OwnMarketingCampaign
}
