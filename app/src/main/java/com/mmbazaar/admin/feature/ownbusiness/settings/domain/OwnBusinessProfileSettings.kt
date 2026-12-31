package com.mmbazaar.admin.feature.ownbusiness.settings.domain

data class OwnBusinessProfile(
    val displayName: String,
    val legalName: String,
    val supportEmail: String,
    val supportPhone: String,
    val businessAddress: String,
    val websiteUrl: String,
    val version: Long,
    val createdAt: String,
    val updatedAt: String,
    val createdBy: String,
    val updatedBy: String
)

data class OwnBusinessProfileDraft(
    val displayName: String,
    val legalName: String,
    val supportEmail: String,
    val supportPhone: String,
    val businessAddress: String,
    val websiteUrl: String,
    val reason: String
)

data class OwnBusinessProfileChange(
    val eventId: String,
    val previousVersion: Long,
    val nextVersion: Long,
    val previousValue: String?,
    val nextValue: String,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnBusinessProfileSettingsSnapshot(
    val profile: OwnBusinessProfile?,
    val history: List<OwnBusinessProfileChange>
)

interface OwnBusinessProfileSettingsRepository {
    suspend fun load(): OwnBusinessProfileSettingsSnapshot
    suspend fun save(
        draft: OwnBusinessProfileDraft,
        expectedVersion: Long,
        requestId: String
    ): OwnBusinessProfile
}
