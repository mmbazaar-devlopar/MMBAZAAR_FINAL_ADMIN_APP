package com.mmbazaar.admin.feature.resellerbusiness.dashboard.domain

data class ResellerDashboard(
    val totalResellers: Int = 0,
    val activeResellers: Int = 0,
    val pendingResellers: Int = 0,
    val publishedProducts: Int = 0,
    val eligibleAssignments: Int = 0,
    val submittedOrders: Int = 0,
    val pricingConfigured: Boolean = false,
    val deliveryConfigured: Boolean = false,
    val payoutConfigured: Boolean = false
)

data class ResellerDashboardState(
    val loading: Boolean = false,
    val dashboard: ResellerDashboard? = null,
    val error: String? = null
)
