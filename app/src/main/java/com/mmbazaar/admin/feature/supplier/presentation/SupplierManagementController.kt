package com.mmbazaar.admin.feature.supplier.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.SupplierDraft
import com.mmbazaar.admin.feature.supplier.domain.SupplierProfile
import com.mmbazaar.admin.feature.supplier.domain.SupplierProfilePolicy
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SupplierManagementState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val suppliers: List<SupplierProfile> = emptyList(),
    val query: String = "",
    val draft: SupplierDraft? = null,
    val error: String? = null,
    val message: String? = null,
    val permissionDenied: Boolean = false
) {
    val visibleSuppliers: List<SupplierProfile>
        get() = suppliers.filter {
            query.isBlank() || listOf(it.name, it.phone, it.whatsapp, it.address, it.integrationKey)
                .any { field -> field.contains(query.trim(), ignoreCase = true) }
        }
}

class SupplierManagementController(
    private val repository: SupplierRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(SupplierManagementState())
    val state: StateFlow<SupplierManagementState> = mutable.asStateFlow()

    fun load() {
        if (mutable.value.loading) return
        mutable.value = mutable.value.copy(loading = true, error = null, message = null)
        scope.launch {
            try {
                val rows = repository.fetchSuppliers()
                mutable.value = mutable.value.copy(loading = false, suppliers = rows)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        failure.statusCode in setOf(401, 403),
                    error = failure.message ?: "সাপ্লায়ারের তালিকা লোড হয়নি।"
                )
            }
        }
    }

    fun search(value: String) {
        mutable.value = mutable.value.copy(query = value)
    }

    fun create() {
        mutable.value = mutable.value.copy(draft = SupplierDraft(), error = null, message = null)
    }

    fun edit(profile: SupplierProfile) {
        mutable.value = mutable.value.copy(
            draft = SupplierDraft(
                id = profile.id, name = profile.name, phone = profile.phone,
                whatsapp = profile.whatsapp, address = profile.address,
                apiEndpoint = profile.apiEndpoint, integrationKey = profile.integrationKey,
                profitPercent = if (profile.pricingMode == "purchase_plus_percentage") profile.profitPercent.toString() else ""
            ),
            error = null, message = null
        )
    }

    fun updateDraft(draft: SupplierDraft) {
        mutable.value = mutable.value.copy(draft = draft, error = null)
    }

    fun cancelEdit() {
        if (!mutable.value.saving) mutable.value = mutable.value.copy(draft = null, error = null)
    }

    fun save() {
        if (mutable.value.saving) return
        val draft = mutable.value.draft ?: return
        val normalized = try {
            SupplierProfilePolicy.normalize(draft)
        } catch (failure: IllegalArgumentException) {
            mutable.value = mutable.value.copy(error = failure.message ?: "তথ্য সঠিক নয়।")
            return
        }
        mutable.value = mutable.value.copy(saving = true, error = null, message = null)
        scope.launch {
            try {
                val saved = repository.saveSupplier(normalized)
                val current = mutable.value.suppliers.toMutableList()
                val index = current.indexOfFirst { it.id == saved.id }
                if (index >= 0) current[index] = saved else current.add(saved)
                mutable.value = mutable.value.copy(
                    saving = false, suppliers = current.sortedBy { it.name.lowercase() },
                    draft = null, message = "সাপ্লায়ারের তথ্য সংরক্ষণ হয়েছে।"
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        failure.statusCode in setOf(401, 403),
                    error = failure.message ?: "সাপ্লায়ারের তথ্য সংরক্ষণ হয়নি।"
                )
            }
        }
    }
}
