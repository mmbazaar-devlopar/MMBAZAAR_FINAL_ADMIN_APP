package com.mmbazaar.admin.feature.ownbusiness.reports.data

import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryMovement
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerRepository
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerExperienceReport
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerReturnReport
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsSnapshot
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.math.BigDecimal
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.Duration
import java.time.temporal.ChronoUnit
import java.math.RoundingMode

class CompositeOwnReportsRepository(
    private val orders: OwnOrderRepository,
    private val inventory: OwnInventoryRepository,
    private val finance: OwnExpenseRepository,
    private val customers: OwnCustomerRepository
) : OwnReportsRepository {

    override suspend fun fetchSnapshot(fromDate: String, toDate: String): OwnReportsSnapshot {
        val from = LocalDate.parse(fromDate)
        val to = LocalDate.parse(toDate)
        require(!from.isAfter(to)) { "Report start date must not be after end date." }

        val orderSummary = orders.fetchSummary()
        val loaded = coroutineScope {
            val orderRequest = async { fetchOrders(orderSummary.orderCount) }
            val inventoryRequest = async { inventory.fetchSnapshot() }
            val expenseRequest = async { fetchExpenses() }
            val collectionRequest = async { fetchCollections() }
            val deliveryRequest = async { fetchDeliveryExpenses() }
            val movementRequest = async { fetchInventoryMovements() }
            val customerExperienceRequest = async { customers.fetchCustomerExperienceReport(fromDate, toDate) }
            val returnReportRequest = async { customers.fetchCustomerReturnReport(fromDate, toDate) }
            Octuple(
                orders = orderRequest.await(),
                inventory = inventoryRequest.await(),
                expenses = expenseRequest.await(),
                collections = collectionRequest.await(),
                delivery = deliveryRequest.await(),
                movements = movementRequest.await(),
                customerExperience = customerExperienceRequest.await(),
                returnReport = returnReportRequest.await()
            )
        }
        val orderRows = loaded.orders
        val inventorySnapshot = loaded.inventory
        val expenseRows = loaded.expenses
        val collectionRows = loaded.collections
        val deliveryRows = loaded.delivery
        val movementRows = loaded.movements
        val customerExperience = loaded.customerExperience
        val returnReport = loaded.returnReport

        val periodOrders = orderRows.rows.filter { inPeriod(it.createdAt, from, to) }
        val periodExpenses = expenseRows.rows.filter { inPeriod(it.createdAt, from, to) }
        val periodCollections = collectionRows.rows.filter { inPeriod(it.receivedAt, from, to) }
        val periodDelivery = deliveryRows.rows.filter { inPeriod(it.incurredAt, from, to) }
        val periodMovements = movementRows.rows.filter { inPeriod(it.createdAt, from, to) }
        val statusCounts = periodOrders.groupingBy { it.status.trim().lowercase() }.eachCount()
        val movementTypeCounts = periodMovements.groupingBy { it.type.trim().lowercase() }.eachCount()
        val averageRating = customerExperience.averageApprovedRating

        val deliveryLeadHours = periodOrders.mapNotNull { order ->
            val createdAt = parseTimestamp(order.createdAt) ?: return@mapNotNull null
            val deliveredAt = order.statusHistory
                .filter { it.status.equals("delivered", true) }
                .mapNotNull { parseTimestamp(it.at) }
                .maxOrNull() ?: return@mapNotNull null
            val minutes = Duration.between(createdAt, deliveredAt).toMinutes()
            minutes.takeIf { it >= 0 }?.let { it / 60.0 }
        }
        val averageDeliveryHours = deliveryLeadHours.takeIf { it.isNotEmpty() }?.let {
            BigDecimal.valueOf(it.average()).setScale(2, RoundingMode.HALF_UP)
        }
        val refundStatusCounts = periodOrders.filter { it.refundStatus.isNotBlank() }
            .groupingBy { it.refundStatus.trim().lowercase() }.eachCount()
        val stockBearingProducts = inventorySnapshot.products.filter { it.stock > 0 }
        val latestMovementByProduct = movementRows.rows.groupBy { it.productId }.mapValues { (_, rows) ->
            rows.mapNotNull { parseTimestamp(it.createdAt)?.toLocalDate() }.maxOrNull()
        }
        val today = LocalDate.now()
        val stockMovementAges = stockBearingProducts.mapNotNull { product ->
            latestMovementByProduct[product.id]?.let { ChronoUnit.DAYS.between(it, today).coerceAtLeast(0) }
        }
        val averageStockMovementAge = stockMovementAges.takeIf { it.isNotEmpty() }?.let {
            BigDecimal.valueOf(it.average()).setScale(1, RoundingMode.HALF_UP)
        }
        val truncated = buildSet {
            if (orderRows.truncated) add("orders")
            if (expenseRows.truncated) add("expenses")
            if (collectionRows.truncated) add("collections")
            if (deliveryRows.truncated) add("delivery_expenses")
            if (movementRows.truncated) add("inventory_movements")
        }

        return OwnReportsSnapshot(
            fromDate = fromDate,
            toDate = toDate,
            generatedAt = OffsetDateTime.now().toString(),
            orderCount = periodOrders.size,
            deliveredOrderCount = periodOrders.count { it.status.equals("delivered", true) },
            cancelledOrderCount = periodOrders.count { it.status.equals("cancelled", true) || it.status.equals("canceled", true) },
            storedOrderValue = periodOrders.fold(BigDecimal.ZERO) { total, row -> total + row.totalAmount },
            collectionCount = periodCollections.size,
            actualCollectedAmount = periodCollections.fold(BigDecimal.ZERO) { total, row -> total + row.amount },
            expenseCount = periodExpenses.size,
            businessExpenseAmount = periodExpenses.fold(BigDecimal.ZERO) { total, row -> total + row.amount },
            deliveryExpenseCount = periodDelivery.size,
            actualDeliveryCost = periodDelivery.fold(BigDecimal.ZERO) { total, row -> total + row.amount },
            inventoryProductCount = inventorySnapshot.summary.productCount,
            stockUnits = inventorySnapshot.summary.stockUnits,
            stockValue = inventorySnapshot.summary.stockValue,
            inventoryMovementCount = periodMovements.size,
            inventoryMovementUnits = periodMovements.sumOf { kotlin.math.abs(it.quantity).toLong() },
            inventoryMovementTypeCounts = movementTypeCounts,
            supportTicketCount = customerExperience.supportTicketCount,
            supportStatusCounts = customerExperience.supportStatusCounts,
            openSupportTicketCount = customerExperience.openSupportTicketCount,
            resolvedSupportTicketCount = customerExperience.resolvedSupportTicketCount,
            overdueSupportTicketCount = customerExperience.overdueSupportTicketCount,
            feedbackCount = customerExperience.feedbackCount,
            approvedFeedbackCount = customerExperience.approvedFeedbackCount,
            pendingFeedbackCount = customerExperience.pendingFeedbackCount,
            averageApprovedRating = averageRating,
            returnCount = returnReport.returnCount,
            returnItemCount = returnReport.returnItemCount,
            returnedUnits = returnReport.returnedUnits,
            pendingQcUnitsForPeriodReturns = returnReport.pendingQcUnitsForPeriodReturns,
            qcItemCount = returnReport.qcItemCount,
            acceptedQcUnits = returnReport.acceptedQcUnits,
            rejectedQcUnits = returnReport.rejectedQcUnits,
            refundCount = returnReport.refundCount,
            actualRefundAmount = returnReport.actualRefundAmount,
            customerReturnRestockReceiptCount = returnReport.restockReceiptCount,
            customerReturnRestockedUnits = returnReport.restockedUnits,
            averageDeliveryLeadTimeHours = averageDeliveryHours,
            deliveryLeadTimeSampleCount = deliveryLeadHours.size,
            ordersWithRefundStatus = periodOrders.count { it.refundStatus.isNotBlank() },
            refundStatusCounts = refundStatusCounts,
            averageDaysSinceLastMovement = averageStockMovementAge,
            stockActivitySampleCount = stockMovementAges.size,
            stockBearingProductsWithoutMovement = (stockBearingProducts.size - stockMovementAges.size).coerceAtLeast(0),
            orderStatusCounts = statusCounts,
            loadedOrderRows = orderRows.rows.size,
            loadedExpenseRows = expenseRows.rows.size,
            loadedCollectionRows = collectionRows.rows.size,
            loadedDeliveryExpenseRows = deliveryRows.rows.size,
            loadedInventoryMovementRows = movementRows.rows.size,
            truncatedSources = truncated
        )
    }

    private suspend fun fetchOrders(totalCount: Int): Loaded<OwnOrder> {
        val rows = mutableListOf<OwnOrder>()
        while (rows.size < totalCount && rows.size < MAX_ROWS) {
            val page = orders.fetchOrdersPage(rows.size, PAGE_SIZE)
            if (page.isEmpty()) break
            rows += page
            if (page.size < PAGE_SIZE) break
        }
        return Loaded(rows, rows.size < totalCount)
    }

    private suspend fun fetchExpenses(): Loaded<OwnExpense> {
        val rows = mutableListOf<OwnExpense>()
        var cursor: OwnExpenseCursor? = null
        while (rows.size < MAX_ROWS) {
            val page = finance.fetchExpensesPage(cursor, PAGE_SIZE)
            if (page.isEmpty()) break
            rows += page
            val last = page.last()
            cursor = OwnExpenseCursor(last.createdAt, last.id)
            if (page.size < PAGE_SIZE) break
        }
        return Loaded(rows.take(MAX_ROWS), rows.size >= MAX_ROWS)
    }

    private suspend fun fetchInventoryMovements(): Loaded<OwnInventoryMovement> =
        fetchOffsetPages { offset -> inventory.fetchMovementsPage(offset, PAGE_SIZE, query = "", type = "", fromDate = "", toDate = "") }

    private suspend fun fetchCollections(): Loaded<OwnCustomerCollection> =
        fetchOffsetPages { offset -> finance.fetchCustomerCollections(offset, PAGE_SIZE) }

    private suspend fun fetchDeliveryExpenses(): Loaded<OwnDeliveryExpense> =
        fetchOffsetPages { offset -> finance.fetchDeliveryExpenses(offset, PAGE_SIZE) }

    private suspend fun <T> fetchOffsetPages(fetch: suspend (Int) -> List<T>): Loaded<T> {
        val rows = mutableListOf<T>()
        var offset = 0
        while (rows.size < MAX_ROWS) {
            val page = fetch(offset)
            if (page.isEmpty()) break
            rows += page
            offset += page.size
            if (page.size < PAGE_SIZE) break
        }
        return Loaded(rows.take(MAX_ROWS), rows.size >= MAX_ROWS)
    }


    private fun parseTimestamp(value: String): OffsetDateTime? =
        runCatching { OffsetDateTime.parse(value) }.getOrNull()

    private fun inPeriod(timestamp: String, from: LocalDate, to: LocalDate): Boolean {
        val date = runCatching { OffsetDateTime.parse(timestamp).toLocalDate() }
            .getOrElse { runCatching { LocalDate.parse(timestamp.take(10)) }.getOrNull() }
            ?: return false
        return !date.isBefore(from) && !date.isAfter(to)
    }

    private data class Loaded<T>(val rows: List<T>, val truncated: Boolean)
    private data class Octuple(
        val orders: Loaded<OwnOrder>,
        val inventory: com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot,
        val expenses: Loaded<OwnExpense>,
        val collections: Loaded<OwnCustomerCollection>,
        val delivery: Loaded<OwnDeliveryExpense>,
        val movements: Loaded<OwnInventoryMovement>,
        val customerExperience: OwnCustomerExperienceReport,
        val returnReport: OwnCustomerReturnReport
    )

    private companion object {
        const val PAGE_SIZE = 100
        const val MAX_ROWS = 5_000
    }
}
