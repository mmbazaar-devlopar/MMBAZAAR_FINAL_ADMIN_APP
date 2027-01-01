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

data class OwnMarketingCreativeAssetDraft(
    val assetType: String,
    val title: String,
    val contentText: String,
    val mediaAssetId: String?,
    val sourceName: String,
    val usageRights: String,
    val rightsReference: String?,
    val rightsExpiresAt: String?,
    val permittedChannels: List<String>,
    val altText: String,
    val reason: String
)

data class OwnMarketingCreativeEvent(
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

data class OwnMarketingCreativeAsset(
    val id: String,
    val campaignId: String,
    val assetType: String,
    val title: String,
    val contentText: String,
    val mediaAssetId: String,
    val sourceName: String,
    val sourceUrl: String,
    val usageRights: String,
    val rightsReference: String,
    val rightsExpiresAt: String,
    val permittedChannels: List<String>,
    val altText: String,
    val status: String,
    val version: Long,
    val createdBy: String,
    val updatedBy: String,
    val submittedBy: String,
    val submittedAt: String,
    val approvedBy: String,
    val submittedBy: String,
    val submittedAt: String,
    val createdAt: String,
    val updatedAt: String,
    val approvedAt: String,
    val mediaFileName: String,
    val mediaMimeType: String,
    val mediaByteSize: Long,
    val mediaSha256: String,
    val mediaScanStatus: String,
    val mediaProductId: String,
    val mediaActive: Boolean,
    val mediaRightsCurrent: Boolean,
    val rightsValid: Boolean,
    val events: List<OwnMarketingCreativeEvent> = emptyList(),
    val eventTotalCount: Int = events.size,
    val eventHistoryTruncated: Boolean = false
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
    val submittedBy: String,
    val submittedAt: String,
    val createdAt: String,
    val updatedAt: String,
    val approvedAt: String,
    val events: List<OwnMarketingCampaignEvent> = emptyList(),
    val eventTotalCount: Int = events.size,
    val eventHistoryTruncated: Boolean = false,
    val creativeAssets: List<OwnMarketingCreativeAsset> = emptyList()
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
    suspend fun saveCreativeAsset(
        campaignId: String, creativeId: String?, expectedVersion: Long?, draft: OwnMarketingCreativeAssetDraft
    ): OwnMarketingCampaign
    suspend fun transitionCreativeAsset(
        campaignId: String, creativeId: String, expectedVersion: Long, action: String, reason: String
    ): OwnMarketingCampaign
}
