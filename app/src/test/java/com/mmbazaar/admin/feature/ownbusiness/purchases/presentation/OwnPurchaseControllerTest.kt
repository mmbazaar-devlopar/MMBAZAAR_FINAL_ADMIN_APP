package com.mmbazaar.admin.feature.ownbusiness.purchases.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductImageUploadResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRequest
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

class OwnPurchaseControllerTest {
    private class FakeProducts : OwnProductRepository {
        override suspend fun fetchProducts() =
            listOf(OwnProduct("p1", "Own item", BigDecimal("250")))
        override suspend fun fetchCategories(): List<OwnProductCategory> = emptyList()
        override suspend fun saveProduct(product: OwnProduct) = product
        override suspend fun setActive(productId: String, isActive: Boolean) =
            OwnProduct(productId, "Own item", BigDecimal("250"), isActive = isActive)
        override suspend fun uploadProductImage(jpegBytes: ByteArray) =
            OwnProductImageUploadResult(
                "https://p.supabase.co/storage/v1/object/public/product-images/a.webp",
                "https://p.supabase.co/storage/v1/object/public/product-images/a.avif",
                "https://p.supabase.co/storage/v1/object/public/product-images/a.jpg",
                "admin/a.webp", "admin/a.avif", "admin/a.jpg"
            )
    }

    private class FakePurchases : OwnPurchaseRepository {
        var failure: Exception? = null
        var saved: OwnPurchaseRequest? = null
        var calls: Int = 0
        override suspend fun recordPurchase(request: OwnPurchaseRequest): String {
            calls += 1
            failure?.let { throw it }
            saved = request
            return "purchase-1"
        }
        override suspend fun fetchHistory(offset: Int, limit: Int) =
            emptyList<com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRecord>()
    }

    @Test fun loadAndSearchUseOwnProductDirectory() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnPurchaseController(FakeProducts(), FakePurchases(), scope)
            controller.load()
            assertEquals(1, controller.state.value.products.size)
            controller.search("own")
            assertEquals(1, controller.state.value.visibleProducts.size)
            controller.search("supplier")
            assertTrue(controller.state.value.visibleProducts.isEmpty())
        } finally { scope.cancel() }
    }

    @Test fun purchaseSendsNormalizedRequestAndShowsSuccess() = runBlocking {
        val repository = FakePurchases()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnPurchaseController(FakeProducts(), repository, scope)
            controller.load()
            controller.recordPurchase("p1", "3", "4.567", " Vendor ", " INV ", "")
            assertEquals(BigDecimal("4.57"), repository.saved?.unitCost)
            assertEquals("Vendor", repository.saved?.vendorName)
            assertFalse(controller.state.value.isSaving)
            assertTrue(controller.state.value.success!!.contains("সংরক্ষিত"))
        } finally { scope.cancel() }
    }

    @Test fun invalidPurchaseDoesNotCallRepository() = runBlocking {
        val repository = FakePurchases()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnPurchaseController(FakeProducts(), repository, scope)
            controller.load()
            controller.recordPurchase("p1", "0", "-1", "", "", "")
            assertEquals(null, repository.saved)
            assertTrue(controller.state.value.error != null)
        } finally { scope.cancel() }
    }


    @Test fun ambiguousPurchaseOutcomeBlocksResubmission() = runBlocking {
        val repository = FakePurchases().apply {
            failure = OwnPurchaseOutcomeUnknownException()
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnPurchaseController(FakeProducts(), repository, scope)
            controller.load()
            controller.recordPurchase("p1", "2", "50", "Vendor", "", "")
            assertTrue(controller.state.value.purchaseOutcomeUnknown)
            assertFalse(controller.state.value.isSaving)
            controller.recordPurchase("p1", "2", "50", "Vendor", "", "")
            assertEquals(1, repository.calls)
            assertTrue(controller.state.value.error!!.contains("লেজার যাচাই"))
        } finally { scope.cancel() }
    }

    @Test fun forbiddenResponseSetsPermissionDenied() = runBlocking {
        val repository = FakePurchases().apply { failure = SupabaseHttpException(403) }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnPurchaseController(FakeProducts(), repository, scope)
            controller.load()
            controller.recordPurchase("p1", "1", "1", "Vendor", "", "")
            assertTrue(controller.state.value.permissionDenied)
            assertFalse(controller.state.value.isSaving)
        } finally { scope.cancel() }
    }
}
