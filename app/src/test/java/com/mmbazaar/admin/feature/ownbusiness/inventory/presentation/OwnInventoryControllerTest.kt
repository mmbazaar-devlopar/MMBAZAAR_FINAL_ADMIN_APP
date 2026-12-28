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
        var purchaseCalls = 0
        var adjustmentCalls = 0
        val product = OwnInventoryProduct("p1", "Item", 10, BigDecimal("100.00"))

        override suspend fun fetchSnapshot(): OwnInventorySnapshot {
            failure?.let { throw it }
            return OwnInventorySnapshot(
                products = listOf(product),
                summary = OwnInventorySummary(1, 10L, BigDecimal("1000.00"), BigDecimal.ZERO, 0L),
                recentPurchases = emptyList(),
                recentAdjustments = emptyList()
            )
        }

        override suspend fun recordPurchase(
            productId: String, quantity: Int, unitCost: BigDecimal,
            vendorName: String, invoiceRef: String, note: String
        ): String {
            failure?.let { throw it }
            purchaseCalls++
            return "purchase-1"
        }

        override suspend fun adjustStock(productId: String, quantityDelta: Int, reason: String): String {
            failure?.let { throw it }
            adjustmentCalls++
            return "adjustment-1"
        }
    }

    @Test fun purchasePersistsAndProjectsStockAndWeightedAverage() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnInventoryController(repository, scope)
            controller.load()
            controller.recordPurchase("p1", "5", "130.00", "Vendor", "INV-1", "")
            val updated = controller.state.value.products.single()
            assertEquals(15, updated.stock)
            assertEquals(BigDecimal("110.00"), updated.purchaseUnitCost)
            assertEquals(1, repository.purchaseCalls)
            assertTrue(controller.state.value.historyNeedsRefresh)
            assertFalse(controller.state.value.busyProductIds.isNotEmpty())
        } finally { scope.cancel() }
    }

    @Test fun invalidPurchaseDoesNotCallRepository() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnInventoryController(repository, scope)
            controller.load()
            controller.recordPurchase("p1", "0", "-1", "", "", "")
            assertEquals(0, repository.purchaseCalls)
            assertTrue(controller.state.value.error != null)
        } finally { scope.cancel() }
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
            assertEquals(7, controller.state.value.products.single().stock)
            assertTrue(controller.state.value.historyNeedsRefresh)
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
}
