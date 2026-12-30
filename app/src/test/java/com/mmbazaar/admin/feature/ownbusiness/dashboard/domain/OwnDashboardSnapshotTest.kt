package com.mmbazaar.admin.feature.ownbusiness.dashboard.domain

import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerContact
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySummary
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

class OwnDashboardSnapshotTest {
    @Test
    fun anonymousOrdersDoNotMergeIntoOneSyntheticRepeatCustomer() {
        val snapshot = OwnDashboardSnapshot.from(
            products = emptyList<OwnProduct>(),
            inventory = emptyInventory(),
            orders = listOf(
                order(id = "order-1", amount = "100.00"),
                order(id = "order-2", amount = "200.00")
            ),
            purchases = emptyList(),
            expenses = emptyList(),
            collections = emptyList<OwnCustomerCollection>(),
            deliveryExpenses = emptyList(),
            customers = listOf(
                customer(key = "anonymous-1", orderCount = 1),
                customer(key = "anonymous-2", orderCount = 1)
            )
        )

        assertEquals(2, snapshot.customerCount)
        assertEquals(0, snapshot.repeatCustomerCount)
        assertEquals(1, snapshot.topCustomer?.orderCount)
        assertEquals(null, snapshot.newCustomerCount30d)
    }

    @Test
    fun repeatCustomerCountComesFromOwnCustomerProjectionIdentity() {
        val snapshot = OwnDashboardSnapshot.from(
            products = emptyList<OwnProduct>(),
            inventory = emptyInventory(),
            orders = listOf(order(id = "order-1", amount = "100.00")),
            purchases = emptyList(),
            expenses = emptyList(),
            collections = emptyList<OwnCustomerCollection>(),
            deliveryExpenses = emptyList(),
            customers = listOf(
                customer(key = "customer-a", orderCount = 3),
                customer(key = "customer-b", orderCount = 1)
            )
        )

        assertEquals(2, snapshot.customerCount)
        assertEquals(1, snapshot.repeatCustomerCount)
    }

    @Test
    fun newCustomerMetricUsesOnlyCanonicalFirstOrderTimestamps() {
        val recentFirstOrder = Instant.now().minusSeconds(24 * 60 * 60L).toString()
        val oldFirstOrder = Instant.now().minusSeconds(45 * 24 * 60 * 60L).toString()
        val snapshot = OwnDashboardSnapshot.from(
            products = emptyList<OwnProduct>(),
            inventory = emptyInventory(),
            orders = emptyList(),
            purchases = emptyList(),
            expenses = emptyList(),
            collections = emptyList<OwnCustomerCollection>(),
            deliveryExpenses = emptyList(),
            customers = listOf(
                customer(key = "new-customer", orderCount = 1, firstOrderAt = recentFirstOrder),
                customer(key = "existing-customer", orderCount = 4, firstOrderAt = oldFirstOrder)
            )
        )

        assertEquals(1, snapshot.newCustomerCount30d)
    }

    @Test
    fun newCustomerMetricFailsClosedWhenAnyCanonicalTimestampIsMissingOrInvalid() {
        val recentFirstOrder = Instant.now().minusSeconds(24 * 60 * 60L).toString()
        val snapshot = OwnDashboardSnapshot.from(
            products = emptyList<OwnProduct>(),
            inventory = emptyInventory(),
            orders = emptyList(),
            purchases = emptyList(),
            expenses = emptyList(),
            collections = emptyList<OwnCustomerCollection>(),
            deliveryExpenses = emptyList(),
            customers = listOf(
                customer(key = "known", orderCount = 1, firstOrderAt = recentFirstOrder),
                customer(key = "missing", orderCount = 2),
                customer(key = "invalid", orderCount = 1, firstOrderAt = "not-a-timestamp")
            )
        )

        assertEquals(null, snapshot.newCustomerCount30d)
    }

    @Test
    fun emptyCustomerProjectionHasZeroNewCustomers() {
        val snapshot = OwnDashboardSnapshot.from(
            products = emptyList<OwnProduct>(),
            inventory = emptyInventory(),
            orders = emptyList(),
            purchases = emptyList(),
            expenses = emptyList(),
            collections = emptyList<OwnCustomerCollection>(),
            deliveryExpenses = emptyList(),
            customers = emptyList()
        )

        assertEquals(0, snapshot.newCustomerCount30d)
    }

    private fun emptyInventory() = OwnInventorySnapshot(
        products = emptyList(),
        summary = OwnInventorySummary(0, 0, BigDecimal.ZERO)
    )

    private fun order(id: String, amount: String) = OwnOrder(
        id = id,
        customerName = "",
        phone = "",
        address = "",
        status = "pending",
        totalAmount = BigDecimal(amount),
        createdAt = "invalid-date",
        paymentMethod = "cod",
        itemCount = 0
    )

    private fun customer(key: String, orderCount: Long, firstOrderAt: String? = null) = OwnCustomerContact(
        customerKey = key,
        customerName = "",
        phone = "",
        address = "",
        orderCount = orderCount,
        lastOrderAt = "invalid-date",
        firstOrderAt = firstOrderAt
    )
}
