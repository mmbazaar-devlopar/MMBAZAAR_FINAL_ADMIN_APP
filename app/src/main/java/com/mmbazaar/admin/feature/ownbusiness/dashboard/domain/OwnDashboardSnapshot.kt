package com.mmbazaar.admin.feature.ownbusiness.dashboard.domain

import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import java.math.BigDecimal

/** Own dashboard aggregates only products and fully Own-attributed orders. */
data class OwnDashboardSnapshot(
    val activeProductCount: Int,
    val inactiveProductCount: Int,
    val stockUnits: Long,
    val outOfStockProductCount: Int,
    val orderCount: Int,
    val storedOrderTotal: BigDecimal,
    val ordersAvailable: Boolean
) {
    val totalProductCount: Int get() = activeProductCount + inactiveProductCount

    companion object {
        fun from(
            products: List<OwnProduct>,
            inventory: com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot,
            orders: List<OwnOrder>,
            ordersAvailable: Boolean = true
        ): OwnDashboardSnapshot {
            val active = products.count { it.isActive }
            return OwnDashboardSnapshot(
                activeProductCount = active,
                inactiveProductCount = products.size - active,
                stockUnits = inventory.summary.stockUnits,
                outOfStockProductCount = inventory.products.count { it.stock <= 0 },
                orderCount = orders.size,
                storedOrderTotal = orders.fold(BigDecimal.ZERO) { total, order -> total.add(order.totalAmount) },
                ordersAvailable = ordersAvailable
            )
        }
    }
}
