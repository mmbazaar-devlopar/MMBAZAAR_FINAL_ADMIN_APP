package com.mmbazaar.admin.feature.ownbusiness.dashboard.domain

import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct

/**
 * Own dashboard deliberately contains only the Own catalogue projection.
 * The current shared orders RPC has no confirmed sector attribution contract,
 * so unclassified orders must never appear in this sector dashboard.
 */
data class OwnDashboardSnapshot(
    val activeProductCount: Int,
    val inactiveProductCount: Int,
    val stockUnits: Long,
    val outOfStockProductCount: Int
) {
    val totalProductCount: Int get() = activeProductCount + inactiveProductCount

    companion object {
        fun from(products: List<OwnProduct>, inventory: com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot): OwnDashboardSnapshot {
            val active = products.count { it.isActive }
            return OwnDashboardSnapshot(
                activeProductCount = active,
                inactiveProductCount = products.size - active,
                stockUnits = inventory.summary.stockUnits,
                outOfStockProductCount = inventory.products.count { it.stock <= 0 }
            )
        }
    }
}
