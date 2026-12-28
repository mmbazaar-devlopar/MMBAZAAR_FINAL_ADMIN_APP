package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductImageUploadResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class OwnProductCatalogControllerTest {
    private class FakeRepository : OwnProductRepository {
        val products = mutableListOf<OwnProduct>()
        var failWith: Exception? = null

        override suspend fun fetchProducts(): List<OwnProduct> {
            failWith?.let { throw it }
            return products.toList()
        }
        override suspend fun fetchCategories() = listOf(OwnProductCategory("cat-1", "Clothing"))
        override suspend fun saveProduct(product: OwnProduct): OwnProduct {
            failWith?.let { throw it }
            val saved = product.copy(id = product.id.ifBlank { "created-1" })
            val index = products.indexOfFirst { it.id == saved.id }
            if (index >= 0) products[index] = saved else products.add(saved)
            return saved
        }
        override suspend fun uploadProductImage(jpegBytes: ByteArray) = OwnProductImageUploadResult(
            webpUrl = "https://project.supabase.co/storage/v1/object/public/product-images/admin/u1/id.webp",
            avifUrl = "https://project.supabase.co/storage/v1/object/public/product-images/admin/u1/id.avif",
            originalUrl = "https://project.supabase.co/storage/v1/object/public/product-images/admin/u1/id-original.jpg",
            webpPath = "admin/u1/id.webp",
            avifPath = "admin/u1/id.avif",
            originalPath = "admin/u1/id-original.jpg"
        )

        override suspend fun setActive(productId: String, isActive: Boolean): OwnProduct {
            failWith?.let { throw it }
            val index = products.indexOfFirst { it.id == productId }
            check(index >= 0)
            return products[index].copy(isActive = isActive).also { products[index] = it }
        }
    }

    @Test fun loadAndSearchKeepProductStateWithinOwnCatalogue() = runBlocking {
        val repository = FakeRepository().apply {
            products += OwnProduct("p-1", "Blue Shirt", BigDecimal("250"))
            products += OwnProduct("p-2", "Black Shoe", BigDecimal("900"))
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnProductCatalogController(repository, scope)
            controller.load()
            assertEquals(2, controller.state.value.products.size)
            assertEquals(1, controller.state.value.categories.size)
            controller.search("shirt")
            assertEquals(listOf("p-1"), controller.state.value.visibleProducts.map { it.id })
        } finally { scope.cancel() }
    }

    @Test fun createNormalizesAndPersistsOnlyCatalogueDraft() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnProductCatalogController(repository, scope)
            controller.createNew()
            controller.updateDraft(
                OwnProductDraft(
                    title = "  New shirt ", sellingPrice = "125.50",
                    previousPrice = "150", brand = " MM "
                )
            )
            controller.save()
            val saved = repository.products.single()
            assertEquals("New shirt", saved.title)
            assertEquals("MM", saved.brand)
            assertEquals("created-1", saved.id)
            assertNull(controller.state.value.draft)
            assertFalse(controller.state.value.isSaving)
        } finally { scope.cancel() }
    }

    @Test fun imageUploadUpdatesOnlyTheCurrentProductDraft() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnProductCatalogController(repository, scope)
            controller.createNew()
            controller.uploadImage(byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte()))
            assertEquals(
                "https://project.supabase.co/storage/v1/object/public/product-images/admin/u1/id.webp",
                controller.state.value.draft?.imageUrl
            )
            assertFalse(controller.state.value.isUploadingImage)
            assertNull(controller.state.value.error)
        } finally { scope.cancel() }
    }

    @Test fun invalidPriceIsRejectedWithoutRepositoryWrite() = runBlocking {
        val repository = FakeRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnProductCatalogController(repository, scope)
            controller.createNew()
            controller.updateDraft(OwnProductDraft(title = "Item", sellingPrice = "not-money"))
            controller.save()
            assertTrue(repository.products.isEmpty())
            assertTrue(controller.state.value.error!!.contains("সঠিক সংখ্যা"))
        } finally { scope.cancel() }
    }

    @Test fun forbiddenResponseSetsPermissionDeniedState() = runBlocking {
        val repository = FakeRepository().apply { failWith = SupabaseHttpException(403) }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = OwnProductCatalogController(repository, scope)
            controller.load()
            assertTrue(controller.state.value.permissionDenied)
            assertFalse(controller.state.value.isLoading)
        } finally { scope.cancel() }
    }
}
