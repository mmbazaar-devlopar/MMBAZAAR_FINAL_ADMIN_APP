package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class OwnOrdersControllerTest {
    private class FakeRepository : OwnOrderRepository {
        var failure: Exception? = null
        override suspend fun fetchOrders(): List<OwnOrder> {
            failure?.let { throw it }
            return listOf(
                OwnOrder("order-1", "Rahim", "01700000000", "Dhaka", "pending",
                    BigDecimal("650.00"), "2026-12-29T08:00:00Z", "cod", 2),
                OwnOrder("order-2", "Karim", "01800000000", "Chattogram", "delivered",
                    BigDecimal("900.00"), "2026-12-28T08:00:00Z", "cod", 1)
            )
        }
        override suspend fun fetchSummary() = OwnOrderSummary(2, BigDecimal("1550.00"))
    }

    @Test fun loadSearchAndStatusFilterAreIndependent() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnOrdersController(FakeRepository(), scope)
            controller.load()
            assertEquals(2, controller.state.value.orders.size)
            controller.search("rahim")
            assertEquals(1, controller.state.value.visibleOrders.size)
            controller.filterStatus("delivered")
            assertTrue(controller.state.value.visibleOrders.isEmpty())
            controller.search("")
            assertEquals("order-2", controller.state.value.visibleOrders.single().id)
        } finally {
            scope.cancel()
        }
    }

    @Test fun forbiddenLoadSetsPermissionDenied() = runBlocking {
        val repository = FakeRepository().apply { failure = SupabaseHttpException(403) }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnOrdersController(repository, scope)
            controller.load()
            assertTrue(controller.state.value.permissionDenied)
            assertTrue(controller.state.value.error != null)
        } finally {
            scope.cancel()
        }
    }
}
