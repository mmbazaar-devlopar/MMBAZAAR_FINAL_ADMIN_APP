package com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation

import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerRepository
import com.mmbazaar.admin.feature.ownbusiness.dashboard.domain.OwnDashboardSnapshot
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDirectory
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnDashboardState(
    val loading: Boolean = false,
    val snapshot: OwnDashboardSnapshot? = null,
    val error: String? = null
)

class OwnDashboardController(
    private val products: OwnProductDirectory,
    private val inventory: OwnInventoryRepository,
    private val orders: OwnOrderRepository,
    private val purchases: OwnPurchaseRepository,
    private val finance: OwnExpenseRepository,
    private val customers: OwnCustomerRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnDashboardState())
    val state: StateFlow<OwnDashboardState> = mutable.asStateFlow()

    fun load() {
        if (mutable.value.loading) return
        mutable.value = mutable.value.copy(loading = true, error = null)
        scope.launch {
            try {
                val productRows = scope.async { products.fetchProducts() }
                val inventorySnapshot = scope.async { inventory.fetchSnapshot() }
                val orderRows = scope.async { orders.fetchOrders() }
                val purchaseRows = scope.async { fetchAllPurchases() }
                val financeRows = scope.async { fetchAllFinance() }
                val customerRows = scope.async { fetchAllCustomers() }

                val loadedFinance = financeRows.await()
                val snapshot = OwnDashboardSnapshot.from(
                    products = productRows.await(),
                    inventory = inventorySnapshot.await(),
                    orders = orderRows.await(),
                    purchases = purchaseRows.await(),
                    expenses = loadedFinance.first,
                    collections = loadedFinance.second,
                    deliveryExpenses = loadedFinance.third,
                    customers = customerRows.await()
                )
                mutable.value = OwnDashboardState(loading = false, snapshot = snapshot)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: context.getString(R.string.own_dashboard_controller_load_failed)
                )
            }
        }
    }

    private suspend fun fetchAllPurchases() = buildList {
        var offset = 0
        while (true) {
            val page = purchases.fetchHistory(offset, PAGE_SIZE)
            addAll(page)
            if (page.size < PAGE_SIZE) break
            offset += page.size
        }
    }

    private suspend fun fetchAllCustomers() = buildList {
        var offset = 0
        while (true) {
            val page = customers.fetchCustomersPage(offset, PAGE_SIZE, "")
            addAll(page)
            if (page.size < PAGE_SIZE) break
            offset += page.size
        }
    }

    private suspend fun fetchAllFinance(): Triple<
        List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense>,
        List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection>,
        List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense>
    > {
        val expenses = buildList {
            var cursor: OwnExpenseCursor? = null
            while (true) {
                val page = finance.fetchExpensesPage(cursor, PAGE_SIZE)
                addAll(page)
                if (page.size < PAGE_SIZE) break
                val last = page.last()
                cursor = OwnExpenseCursor(last.createdAt, last.id)
            }
        }
        val collections = buildList {
            var offset = 0
            while (true) {
                val page = finance.fetchCustomerCollections(offset, PAGE_SIZE)
                addAll(page)
                if (page.size < PAGE_SIZE) break
                offset += page.size
            }
        }
        val delivery = buildList {
            var offset = 0
            while (true) {
                val page = finance.fetchDeliveryExpenses(offset, PAGE_SIZE)
                addAll(page)
                if (page.size < PAGE_SIZE) break
                offset += page.size
            }
        }
        return Triple(expenses, collections, delivery)
    }

    private companion object {
        const val PAGE_SIZE = 100
    }
}
