package com.mmbazaar.admin.feature.ownbusiness.reports.data

import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsSnapshot
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.math.BigDecimal
import java.time.LocalDate
import java.time.OffsetDateTime

class CompositeOwnReportsRepository(
    private val orders: OwnOrderRepository,
    private val inventory: OwnInventoryRepository,
    private val finance: OwnExpenseRepository
) : OwnReportsRepository {

    override suspend fun fetchSnapshot(fromDate: String, toDate: String): OwnReportsSnapshot {
        val from = LocalDate.parse(fromDate)
        val to = LocalDate.parse(toDate)
        require(!from.isAfter(to)) { "Report start date must not be after end date." }

        val orderSummary = orders.fetchSummary()
        val (orderRows, inventorySnapshot, expenseRows, collectionRows, deliveryRows) = coroutineScope {
            val orderRequest = async { fetchOrders(orderSummary.orderCount) }
            val inventoryRequest = async { inventory.fetchSnapshot() }
            val expenseRequest = async { fetchExpenses() }
            val collectionRequest = async { fetchCollections() }
            val deliveryRequest = async { fetchDeliveryExpenses() }
            listOf(
                orderRequest.await(),
                inventoryRequest.await(),
                expenseRequest.await(),
                collectionRequest.await(),
                deliveryRequest.await()
            ).let { values ->
                @Suppress("UNCHECKED_CAST")
                val orders = values[0] as Loaded<OwnOrder>
                @Suppress("UNCHECKED_CAST")
                val inventory = values[1] as com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot
                @Suppress("UNCHECKED_CAST")
                val expenses = values[2] as Loaded<OwnExpense>
                @Suppress("UNCHECKED_CAST")
                val collections = values[3] as Loaded<OwnCustomerCollection>
                @Suppress("UNCHECKED_CAST")
                val delivery = values[4] as Loaded<OwnDeliveryExpense>
                Quintuple(orders, inventory, expenses, collections, delivery)
            }
        }

        val periodOrders = orderRows.rows.filter { inPeriod(it.createdAt, from, to) }
        val periodExpenses = expenseRows.rows.filter { inPeriod(it.createdAt, from, to) }
        val periodCollections = collectionRows.rows.filter { inPeriod(it.receivedAt, from, to) }
        val periodDelivery = deliveryRows.rows.filter { inPeriod(it.incurredAt, from, to) }
        val statusCounts = periodOrders.groupingBy { it.status.trim().lowercase() }.eachCount()
        val truncated = buildSet {
            if (orderRows.truncated) add("orders")
            if (expenseRows.truncated) add("expenses")
            if (collectionRows.truncated) add("collections")
            if (deliveryRows.truncated) add("delivery_expenses")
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
            orderStatusCounts = statusCounts,
            loadedOrderRows = orderRows.rows.size,
            loadedExpenseRows = expenseRows.rows.size,
            loadedCollectionRows = collectionRows.rows.size,
            loadedDeliveryExpenseRows = deliveryRows.rows.size,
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
        return Loaded(rows, rows.size < totalCount && rows.size >= MAX_ROWS)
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

    private fun inPeriod(timestamp: String, from: LocalDate, to: LocalDate): Boolean {
        val date = runCatching { OffsetDateTime.parse(timestamp).toLocalDate() }
            .getOrElse { runCatching { LocalDate.parse(timestamp.take(10)) }.getOrNull() }
            ?: return false
        return !date.isBefore(from) && !date.isAfter(to)
    }

    private data class Loaded<T>(val rows: List<T>, val truncated: Boolean)
    private data class Quintuple(
        val orders: Loaded<OwnOrder>,
        val inventory: com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot,
        val expenses: Loaded<OwnExpense>,
        val collections: Loaded<OwnCustomerCollection>,
        val delivery: Loaded<OwnDeliveryExpense>
    )

    private companion object {
        const val PAGE_SIZE = 100
        const val MAX_ROWS = 5_000
    }
}
