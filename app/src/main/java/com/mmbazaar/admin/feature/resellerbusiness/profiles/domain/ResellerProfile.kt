package com.mmbazaar.admin.feature.resellerbusiness.profiles.domain

import java.math.BigDecimal

data class ResellerStatusHistoryItem(
    val oldStatus: String?,
    val newStatus: String,
    val note: String,
    val changedAt: String
)

data class ResellerProfile(
    val id: String,
    val displayName: String,
    val businessName: String = "",
    val websiteUrl: String = "",
    val phone: String,
    val whatsapp: String,
    val email: String,
    val address: String,
    val status: String,
    val adminNotes: String,
    val createdAt: String = "",
    val updatedAt: String = "",
    val history: List<ResellerStatusHistoryItem> = emptyList(),
    val markupPercent: BigDecimal? = null,
    val authUserId: String? = null
)

data class ResellerProfilesState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val profiles: List<ResellerProfile> = emptyList(),
    val error: String? = null,
    val message: String? = null
)
