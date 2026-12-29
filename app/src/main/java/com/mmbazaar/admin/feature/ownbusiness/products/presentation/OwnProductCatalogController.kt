package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPolicy
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OwnProductDraft(
    val id: String = "",
    val title: String = "",
    val sellingPrice: String = "",
    val previousPrice: String = "",
    val brand: String = "",
    val description: String = "",
    val categoryId: String? = null,
    val imageUrl: String? = null,
    val isActive: Boolean = true
)

data class OwnProductCatalogState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isUploadingImage: Boolean = false,
    val permissionDenied: Boolean = false,
    val products: List<OwnProduct> = emptyList(),
    val categories: List<OwnProductCategory> = emptyList(),
    val query: String = "",
    val categoryFilterId: String? = null,
    val activeFilter: String = "all",
    val draft: OwnProductDraft? = null,
    val busyProductIds: Set<String> = emptySet(),
    val error: String? = null,
    val success: String? = null
) {
    val visibleProducts: List<OwnProduct>
        get() {
            val term = query.trim()
            if (term.isEmpty()) return products
            return products.filter { product ->
                val matchesQuery = term.isEmpty() ||
                    product.title.contains(term, ignoreCase = true) ||
                    product.brand.contains(term, ignoreCase = true) ||
                    product.description.contains(term, ignoreCase = true) ||
                    categories.firstOrNull { it.id == product.categoryId }?.name
                        ?.contains(term, ignoreCase = true) == true
                val matchesCategory = categoryFilterId == null || product.categoryId == categoryFilterId
                val matchesActive = when (activeFilter) {
                    "active" -> product.isActive
                    "inactive" -> !product.isActive
                    else -> true
                }
                matchesQuery && matchesCategory && matchesActive
            }
        }
}

/** Own Products presentation state owner. It never exposes inventory or cost writes. */
class OwnProductCatalogController(
    private val repository: OwnProductRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnProductCatalogState())
    val state: StateFlow<OwnProductCatalogState> = mutableState.asStateFlow()

    fun load() {
        if (mutableState.value.isLoading) return
        mutableState.value = mutableState.value.copy(
            isLoading = true, error = null, success = null, permissionDenied = false
        )
        scope.launch {
            try {
                val categories = repository.fetchCategories()
                val products = repository.fetchProducts()
                mutableState.value = mutableState.value.copy(
                    isLoading = false, categories = categories, products = products, error = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(isLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    isLoading = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "পণ্য লোড করা যায়নি।"
                )
            }
        }
    }

    fun search(query: String) {
        mutableState.value = mutableState.value.copy(query = query)
    }

    fun filterCategory(categoryId: String?) {
        mutableState.value = mutableState.value.copy(categoryFilterId = categoryId)
    }

    fun filterActive(value: String) {
        mutableState.value = mutableState.value.copy(
            activeFilter = value.takeIf { it in setOf("all", "active", "inactive") } ?: "all"
        )
    }

    fun createNew() {
        if (mutableState.value.isUploadingImage) return
        mutableState.value = mutableState.value.copy(
            draft = OwnProductDraft(), error = null, success = null
        )
    }

    fun edit(product: OwnProduct) {
        if (mutableState.value.isUploadingImage) return
        mutableState.value = mutableState.value.copy(
            draft = OwnProductDraft(
                id = product.id,
                title = product.title,
                sellingPrice = product.sellingPrice.toPlainString(),
                previousPrice = product.previousPrice?.toPlainString().orEmpty(),
                brand = product.brand,
                description = product.description,
                categoryId = product.categoryId,
                imageUrl = product.imageUrl,
                isActive = product.isActive
            ),
            error = null,
            success = null
        )
    }

    fun updateDraft(draft: OwnProductDraft) {
        mutableState.value = mutableState.value.copy(draft = draft, error = null)
    }

    fun cancelEdit() {
        if (mutableState.value.isUploadingImage) return
        mutableState.value = mutableState.value.copy(draft = null, error = null)
    }

    fun uploadImage(jpegBytes: ByteArray) {
        if (mutableState.value.isUploadingImage || mutableState.value.draft == null) return
        mutableState.value = mutableState.value.copy(
            isUploadingImage = true, error = null, success = null, permissionDenied = false
        )
        scope.launch {
            try {
                val uploaded = repository.uploadProductImage(jpegBytes)
                val currentDraft = mutableState.value.draft
                mutableState.value = mutableState.value.copy(
                    isUploadingImage = false,
                    draft = currentDraft?.copy(imageUrl = uploaded.webpUrl),
                    success = "পণ্যের ছবি আপলোড হয়েছে।"
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(isUploadingImage = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    isUploadingImage = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "পণ্যের ছবি আপলোড করা যায়নি।"
                )
            }
        }
    }

    fun save() {
        if (mutableState.value.isSaving || mutableState.value.isUploadingImage) return
        val draft = mutableState.value.draft ?: return
        val price = draft.sellingPrice.trim().toBigDecimalOrNull()
        val previous = draft.previousPrice.trim().takeIf(String::isNotEmpty)
            ?.toBigDecimalOrNull()
        if (price == null || (draft.previousPrice.isNotBlank() && previous == null)) {
            mutableState.value = mutableState.value.copy(
                error = "বিক্রয় মূল্য ও পূর্বের মূল্য সঠিক সংখ্যা হতে হবে।"
            )
            return
        }
        val product = try {
            OwnProductPolicy.normalize(
                OwnProduct(
                    id = draft.id, title = draft.title, sellingPrice = price,
                    previousPrice = previous, brand = draft.brand,
                    description = draft.description, categoryId = draft.categoryId,
                    imageUrl = draft.imageUrl, isActive = draft.isActive
                )
            )
        } catch (failure: IllegalArgumentException) {
            mutableState.value = mutableState.value.copy(error = failure.message)
            return
        }
        mutableState.value = mutableState.value.copy(
            isSaving = true, error = null, success = null
        )
        scope.launch {
            try {
                val saved = repository.saveProduct(product)
                val current = mutableState.value.products.toMutableList()
                val index = current.indexOfFirst { it.id == saved.id }
                if (index >= 0) current[index] = saved else current.add(0, saved)
                mutableState.value = mutableState.value.copy(
                    isSaving = false, products = current, draft = null,
                    success = "পণ্যের তথ্য সংরক্ষণ হয়েছে।"
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(isSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    isSaving = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "পণ্য সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }

    fun setActive(product: OwnProduct, active: Boolean) {
        if (product.id in mutableState.value.busyProductIds) return
        mutableState.value = mutableState.value.copy(
            busyProductIds = mutableState.value.busyProductIds + product.id,
            error = null, success = null
        )
        scope.launch {
            try {
                val updated = repository.setActive(product.id, active)
                mutableState.value = mutableState.value.copy(
                    products = mutableState.value.products.map {
                        if (it.id == updated.id) updated else it
                    },
                    busyProductIds = mutableState.value.busyProductIds - product.id,
                    success = if (active) "পণ্য সক্রিয় হয়েছে।" else "পণ্য নিষ্ক্রিয় হয়েছে।"
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - product.id
                )
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - product.id,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "পণ্যের অবস্থা পরিবর্তন করা যায়নি।"
                )
            }
        }
    }
}
