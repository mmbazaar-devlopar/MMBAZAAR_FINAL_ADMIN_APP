package com.mmbazaar.admin.feature.ownbusiness.dashboard.domain

import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import java.math.BigDecimal
import java.util.Locale

/**
 * Dashboard is an operational projection, not a financial ledger.
 * Customer order totals are GMV-style snapshots and must never be labelled as cash received,
 * recognized revenue or profit. Inventory quantity/cost is not inferred from catalogue rows.
 */
data class OwnDashboardSnapshot(
    val orderCount: Int,
    val deliveredCount: Int,
    val pendingCount: Int,
    val activeProductCount: Int,
    val inactiveProductCount: Int,
    val customerOrderValue: BigDecimal,
    val allOrders: List<OwnOrder>,
    val recentOrders: List<OwnOrder>
) {
    companion object {
        fun from(orders: List<OwnOrder>, products: List<OwnProduct>): OwnDashboardSnapshot {
            val delivered = orders.count { it.status.isDelivered() }
            val pending = orders.count { it.status.isOperationallyOpen() }
            val activeProducts = products.count { it.isActive }
            val totalOrderValue = orders.fold(BigDecimal.ZERO) { total, order ->
                total.add(order.totalAmount)
            }
            return OwnDashboardSnapshot(
                orderCount = orders.size,
                deliveredCount = delivered,
                pendingCount = pending,
                activeProductCount = activeProducts,
                inactiveProductCount = products.size - activeProducts,
                customerOrderValue = totalOrderValue,
                allOrders = orders,
                recentOrders = orders.sortedByDescending { it.createdAt }.take(8)
            )
        }

        private fun String.isDelivered(): Boolean {
            val value = trim().lowercase(Locale.ROOT)
            return value == "delivered" || value == "completed"
        }

        private fun String.isOperationallyOpen(): Boolean {
            val value = trim().lowercase(Locale.ROOT)
            return value !in setOf(
                "delivered", "completed", "cancelled", "canceled",
                "returned", "refunded", "failed"
            )
        }
    }
}
