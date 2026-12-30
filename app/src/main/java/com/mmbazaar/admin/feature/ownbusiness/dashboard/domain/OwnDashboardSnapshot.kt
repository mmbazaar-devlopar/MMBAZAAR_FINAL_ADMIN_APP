package com.mmbazaar.admin.feature.ownbusiness.dashboard.domain

import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerContact
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRecord
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth
import java.time.format.DateTimeParseException

data class OwnDashboardTrend(val label: String, val value: BigDecimal)
data class OwnDashboardProductRank(val title: String, val units: Int, val orderCount: Int)
data class OwnDashboardCustomerRank(val name: String, val orderCount: Int, val storedOrderValue: BigDecimal)
data class OwnDashboardExpenseRank(val title: String, val amount: BigDecimal)

data class OwnDashboardSnapshot(
    val activeProductCount: Int,
    val inactiveProductCount: Int,
    val stockUnits: Long,
    val stockValue: BigDecimal,
    val outOfStockProductCount: Int,
    val orderCount: Int,
    val recentOrders: List<OwnOrder>,
    val storedOrderTotal: BigDecimal,
    val ordersAvailable: Boolean,
    val collectedAmount: BigDecimal,
    val operatingExpense: BigDecimal,
    val deliveryExpense: BigDecimal,
    val purchaseSpend: BigDecimal,
    val collectionCount: Int,
    val customerCount: Int,
    val newCustomerCount30d: Int?,
    val repeatCustomerCount: Int,
    val topCustomer: OwnDashboardCustomerRank?,
    val topProducts: List<OwnDashboardProductRank>,
    val orderStatusCounts: Map<String, Int>,
    val dailyOrderValue: List<OwnDashboardTrend>,
    val monthlyOrderValue: List<OwnDashboardTrend>,
    val expenseBreakdown: List<OwnDashboardExpenseRank>,
    val current7DayOrderValue: BigDecimal,
    val previous7DayOrderValue: BigDecimal,
    val current7DayRecordedSpend: BigDecimal,
    val previous7DayRecordedSpend: BigDecimal
) {
    val totalProductCount: Int get() = activeProductCount + inactiveProductCount
    val totalRecordedSpend: BigDecimal get() = operatingExpense.add(deliveryExpense).add(purchaseSpend)
    val salesDeclining: Boolean get() = previous7DayOrderValue > BigDecimal.ZERO &&
        current7DayOrderValue < previous7DayOrderValue
    val recordedSpendRising: Boolean get() = previous7DayRecordedSpend > BigDecimal.ZERO &&
        current7DayRecordedSpend > previous7DayRecordedSpend

    companion object {
        fun from(
            products: List<OwnProduct>,
            inventory: OwnInventorySnapshot,
            orders: List<OwnOrder>,
            purchases: List<OwnPurchaseRecord>,
            expenses: List<OwnExpense>,
            collections: List<OwnCustomerCollection>,
            deliveryExpenses: List<OwnDeliveryExpense>,
            customers: List<OwnCustomerContact>
        ): OwnDashboardSnapshot {
            val today = LocalDate.now()
            val zone = ZoneId.systemDefault()
            fun date(value: String): LocalDate? = try {
                Instant.parse(value).atZone(zone).toLocalDate()
            } catch (_: DateTimeParseException) {
                try { java.time.OffsetDateTime.parse(value).atZoneSameInstant(zone).toLocalDate() }
                catch (_: DateTimeParseException) { null }
            }
            fun sum(values: Iterable<BigDecimal>) = values.fold(BigDecimal.ZERO, BigDecimal::add)
            fun orderValueBetween(start: LocalDate, endExclusive: LocalDate) = sum(
                orders.filter { order -> date(order.createdAt)?.let { !it.isBefore(start) && it.isBefore(endExclusive) } == true }
                    .map { it.totalAmount }
            )
            fun recordedSpendBetween(start: LocalDate, endExclusive: LocalDate): BigDecimal {
                val operating = expenses.filter { date(it.createdAt)?.let { d -> !d.isBefore(start) && d.isBefore(endExclusive) } == true }.map { it.amount }
                val delivery = deliveryExpenses.filter { date(it.incurredAt)?.let { d -> !d.isBefore(start) && d.isBefore(endExclusive) } == true }.map { it.amount }
                val buying = purchases.filter { date(it.createdAt)?.let { d -> !d.isBefore(start) && d.isBefore(endExclusive) } == true }.map { it.totalCost }
                return sum(operating + delivery + buying)
            }

            val firstOrderByCustomer = orders.groupBy { customerKey(it.phone, it.customerName, it.id) }
            val customerRanks = firstOrderByCustomer.map { (_, rows) ->
                OwnDashboardCustomerRank(
                    name = rows.firstOrNull()?.customerName?.ifBlank { "নামহীন গ্রাহক" } ?: "নামহীন গ্রাহক",
                    orderCount = rows.size,
                    storedOrderValue = sum(rows.map { it.totalAmount })
                )
            }
            val productRanks = orders.flatMap { order -> order.items.map { item -> Triple(item.title, item.quantity, order.id) } }
                .groupBy { it.first.trim().ifBlank { "নামহীন পণ্য" } }
                .map { (title, rows) -> OwnDashboardProductRank(title, rows.sumOf { it.second }, rows.map { it.third }.distinct().size) }
                .sortedByDescending { it.units }.take(5)

            val daily = (6 downTo 0).map { offset ->
                val day = today.minusDays(offset.toLong())
                OwnDashboardTrend(day.toString().takeLast(5), orderValueBetween(day, day.plusDays(1)))
            }
            val monthly = (5 downTo 0).map { offset ->
                val month = YearMonth.from(today).minusMonths(offset.toLong())
                OwnDashboardTrend(month.month.name.take(3) + " " + month.year.toString().takeLast(2),
                    orderValueBetween(month.atDay(1), month.plusMonths(1).atDay(1)))
            }
            val currentStart = today.minusDays(6)
            val previousStart = today.minusDays(13)
            val currentSpend = recordedSpendBetween(currentStart, today.plusDays(1))
            val previousSpend = recordedSpendBetween(previousStart, currentStart)
            val expenseRanks = expenses.groupBy { it.title.trim().ifBlank { "অনির্দিষ্ট খরচ" } }
                .map { (title, rows) -> OwnDashboardExpenseRank(title, sum(rows.map { it.amount })) }
                .sortedByDescending { it.amount }.take(5)
            val currentPeriodOrders = orderValueBetween(currentStart, today.plusDays(1))
            // A partial canonical projection must never be presented as a complete count.
            // An empty, successfully loaded customer set is a valid zero.
            val hasCompleteCanonicalFirstOrderDates = customers.all { it.firstOrderAt?.let(::date) != null }
            val newCustomers30d = when {
                customers.isEmpty() -> 0
                !hasCompleteCanonicalFirstOrderDates -> null
                else -> customers.count { customer ->
                    customer.firstOrderAt?.let(::date)?.let { !it.isBefore(today.minusDays(29)) } == true
                }
            }
            val previousPeriodOrders = orderValueBetween(previousStart, currentStart)

            return OwnDashboardSnapshot(
                activeProductCount = products.count { it.isActive },
                inactiveProductCount = products.count { !it.isActive },
                stockUnits = inventory.summary.stockUnits,
                stockValue = inventory.summary.stockValue,
                outOfStockProductCount = inventory.products.count { it.stock <= 0 },
                orderCount = orders.size,
                recentOrders = orders.sortedByDescending { it.createdAt }.take(5),
                storedOrderTotal = sum(orders.map { it.totalAmount }),
                ordersAvailable = true,
                collectedAmount = sum(collections.map { it.amount }),
                operatingExpense = sum(expenses.map { it.amount }),
                deliveryExpense = sum(deliveryExpenses.map { it.amount }),
                purchaseSpend = sum(purchases.map { it.totalCost }),
                collectionCount = collections.size,
                customerCount = customers.size,
                newCustomerCount30d = newCustomers30d,
                repeatCustomerCount = customers.count { it.orderCount > 1 },
                topCustomer = customerRanks.maxByOrNull { it.storedOrderValue },
                topProducts = productRanks,
                orderStatusCounts = orders.groupingBy { it.status.trim().ifBlank { "অনির্ধারিত" } }.eachCount(),
                dailyOrderValue = daily,
                monthlyOrderValue = monthly,
                expenseBreakdown = expenseRanks,
                current7DayOrderValue = currentPeriodOrders,
                previous7DayOrderValue = previousPeriodOrders,
                current7DayRecordedSpend = currentSpend,
                previous7DayRecordedSpend = previousSpend
            )
        }

        private fun customerKey(phone: String, name: String, orderId: String): String {
            val normalizedPhone = phone.filter { it.isDigit() }
            if (normalizedPhone.isNotBlank()) return "phone:$normalizedPhone"
            val normalizedName = name.trim().lowercase()
            if (normalizedName.isNotBlank()) return "name:$normalizedName"
            // Anonymous orders have no safe shared identity. Keep them separate instead of
            // silently merging unrelated customers into one synthetic repeat customer.
            return "order:$orderId"
        }
    }
}
