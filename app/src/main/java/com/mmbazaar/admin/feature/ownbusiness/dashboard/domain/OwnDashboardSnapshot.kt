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
data class DashboardStatusCount(val status: String, val count: Int)

data class DashboardProductDemand(val title: String, val quantity: Int)

data class OwnDashboardSnapshot(
    val orderCount: Int,
    val deliveredCount: Int,
    val pendingCount: Int,
    val activeProductCount: Int,
    val inactiveProductCount: Int,
    val uniqueCustomerCount: Int,
    val cancelledCount: Int,
    val averageOrderValue: BigDecimal,
    val statusBreakdown: List<DashboardStatusCount>,
    val popularProducts: List<DashboardProductDemand>,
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
            val averageOrderValue = if (orders.isEmpty()) BigDecimal.ZERO
                else totalOrderValue.divide(BigDecimal(orders.size), 2, java.math.RoundingMode.HALF_UP)
            val customers = orders.map { it.phone.trim() }.filter { it.isNotEmpty() }.toSet().size
            val cancelled = orders.count { it.status.isCancelled() }
            val statusBreakdown = orders.groupingBy {
                it.status.trim().ifBlank { "Unknown" }
            }.eachCount().entries.sortedByDescending { it.value }
                .map { DashboardStatusCount(it.key, it.value) }
            val demand = linkedMapOf<String, Int>()
            orders.forEach { order ->
                order.items.forEach { item ->
                    if (item.title.isNotBlank() && item.quantity > 0) {
                        demand[item.title] = (demand[item.title] ?: 0) + item.quantity
                    }
                }
            }
            val popularProducts = demand.entries.sortedByDescending { it.value }
                .take(5).map { DashboardProductDemand(it.key, it.value) }
            return OwnDashboardSnapshot(
                orderCount = orders.size,
                deliveredCount = delivered,
                pendingCount = pending,
                activeProductCount = activeProducts,
                inactiveProductCount = products.size - activeProducts,
                uniqueCustomerCount = customers,
                cancelledCount = cancelled,
                averageOrderValue = averageOrderValue,
                statusBreakdown = statusBreakdown,
                popularProducts = popularProducts,
                customerOrderValue = totalOrderValue,
                allOrders = orders,
                recentOrders = orders.sortedByDescending { it.createdAt }.take(8)
            )
        }

        private fun String.isCancelled(): Boolean {
            val value = trim().lowercase(Locale.ROOT)
            return value == "cancelled" || value == "canceled"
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
