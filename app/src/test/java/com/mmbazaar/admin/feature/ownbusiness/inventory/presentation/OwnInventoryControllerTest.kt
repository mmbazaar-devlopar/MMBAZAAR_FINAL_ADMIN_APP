package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProduct
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class OwnInventoryControllerTest {
    private class FakeRepository : OwnInventoryRepository {
        var failure: Exception? = null
        var adjustmentCalls = 0
        val product = OwnInventoryProduct("p1", "Item", 10, BigDecimal("100.00"))

        override suspend fun fetchSnapshot(): OwnInventorySnapshot {
            failure?.let { throw it }
            return OwnInventorySnapshot(
                products = listOf(product),
                summary = OwnInventorySummary(1, 10L, BigDecimal("1000.00"))
            )
        }

        override suspend fun fetchMovementsPage(offset: Int, limit: Int) = emptyList<com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryMovement>()

        override suspend fun adjustStock(productId: String, quantityDelta: Int, reason: String): String {
            failure?.let { throw it }
            adjustmentCalls++
            return "adjustment-1"
        }
    }

    @Test fun negativeAdjustmentIsRejectedBeforeBackendCall() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnInventoryController(repository, scope)
            controller.load()
            controller.adjustStock("p1", "-11", "Damage")
            assertEquals(0, repository.adjustmentCalls)
            assertEquals(10, controller.state.value.products.single().stock)
            assertTrue(controller.state.value.error!!.contains("শূন্যের নিচে"))
        } finally { scope.cancel() }
    }

    @Test fun successfulAdjustmentUpdatesOnlySelectedProduct() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnInventoryController(repository, scope)
            controller.load()
            controller.adjustStock("p1", "-3", "Damaged units")
            assertEquals(1, repository.adjustmentCalls)
            assertEquals(10, controller.state.value.products.single().stock)
            assertTrue(controller.state.value.requiresRefresh)
        } finally { scope.cancel() }
    }

    @Test fun forbiddenBackendResponseSetsPermissionDenied() = runBlocking {
        val repository = FakeRepository().apply { failure = SupabaseHttpException(403) }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnInventoryController(repository, scope)
            controller.load()
            assertTrue(controller.state.value.permissionDenied)
            assertFalse(controller.state.value.isLoading)
        } finally { scope.cancel() }
    }

    @Test fun timedOutAdjustmentCannotBeRepeatedUntilStockIsReloaded() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnInventoryController(repository, scope)
            controller.load()
            repository.failure = java.net.SocketTimeoutException("timeout")
            controller.adjustStock("p1", "-3", "Damaged units")
            repository.failure = null
            controller.adjustStock("p1", "-3", "Damaged units")
            assertEquals(0, repository.adjustmentCalls)
            controller.load()
            controller.adjustStock("p1", "-3", "Damaged units")
            assertEquals(1, repository.adjustmentCalls)
        } finally { scope.cancel() }
    }
}
