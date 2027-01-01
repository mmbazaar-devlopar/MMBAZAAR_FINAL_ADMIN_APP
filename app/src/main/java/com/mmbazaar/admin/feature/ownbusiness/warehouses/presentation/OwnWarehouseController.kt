package com.mmbazaar.admin.feature.ownbusiness.warehouses.presentation

import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDraft
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseEvent
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class OwnWarehouseState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val warehouses: List<com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouse> = emptyList(),
    val totalCount: Int = 0,
    val truncated: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val historyLoading: Boolean = false,
    val historyWarehouseId: String? = null,
    val history: List<OwnWarehouseEvent> = emptyList(),
    val historyError: String? = null
)

class OwnWarehouseController(
    private val repository: OwnWarehouseRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnWarehouseState())
    val state: StateFlow<OwnWarehouseState> = mutableState.asStateFlow()
    private var loadGeneration = 0L
    private var historyGeneration = 0L

    fun load() {
        if (mutableState.value.loading || mutableState.value.saving) return
        val generation = ++loadGeneration
        mutableState.value = mutableState.value.copy(loading = true, error = null, notice = null)
        scope.launch {
            try {
                val snapshot = repository.load()
                if (generation != loadGeneration) return@launch
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    warehouses = snapshot.warehouses,
                    totalCount = snapshot.totalCount,
                    truncated = snapshot.truncated,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                if (generation == loadGeneration) mutableState.value =
                    mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (generation == loadGeneration) mutableState.value =
                    mutableState.value.copy(loading = false, error = failure.message ?: "Warehouse list could not be loaded.")
            }
        }
    }

    fun loadHistory(warehouseId: String) {
        if (mutableState.value.saving) return
        val generation = ++historyGeneration
        mutableState.value = mutableState.value.copy(
            historyLoading = true,
            historyWarehouseId = warehouseId,
            history = emptyList(),
            historyError = null
        )
        scope.launch {
            try {
                val events = repository.loadHistory(warehouseId, 50)
                if (generation != historyGeneration || mutableState.value.historyWarehouseId != warehouseId) return@launch
                mutableState.value = mutableState.value.copy(historyLoading = false, history = events)
            } catch (cancelled: CancellationException) {
                if (generation == historyGeneration) mutableState.value =
                    mutableState.value.copy(historyLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (generation == historyGeneration) mutableState.value =
                    mutableState.value.copy(
                        historyLoading = false,
                        historyError = failure.message ?: "Warehouse history could not be loaded."
                    )
            }
        }
    }

    fun save(warehouseId: String?, draft: OwnWarehouseDraft) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = warehouseId?.let { id -> mutableState.value.warehouses.firstOrNull { it.id == id } }
        if (warehouseId != null && (current == null || current.status != "active")) {
            mutableState.value = mutableState.value.copy(error = "The selected warehouse is no longer editable. Refresh the list.")
            return
        }
        val expectedVersion = current?.version ?: 0L
        ++loadGeneration
        mutableState.value = mutableState.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.save(warehouseId, expectedVersion, draft, UUID.randomUUID().toString())
                refreshAfterMutation("Warehouse saved.")
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = failure.message ?: "Warehouse could not be saved."
                )
            }
        }
    }

    fun transitionStatus(warehouseId: String, targetStatus: String, reason: String) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = mutableState.value.warehouses.firstOrNull { it.id == warehouseId } ?: run {
            mutableState.value = mutableState.value.copy(error = "Warehouse not found. Refresh the list.")
            return
        }
        if (targetStatus !in setOf("active", "archived") || current.status == targetStatus) return
        ++loadGeneration
        mutableState.value = mutableState.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.transitionStatus(
                    warehouseId = current.id,
                    expectedVersion = current.version,
                    targetStatus = targetStatus,
                    reason = reason,
                    requestId = UUID.randomUUID().toString()
                )
                refreshAfterMutation("Warehouse status updated.")
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = failure.message ?: "Warehouse status could not be updated."
                )
            }
        }
    }
    private suspend fun refreshAfterMutation(successMessage: String) {
        try {
            val snapshot = repository.load()
            mutableState.value = mutableState.value.copy(
                loading = false,
                saving = false,
                warehouses = snapshot.warehouses,
                totalCount = snapshot.totalCount,
                truncated = snapshot.truncated,
                error = null,
                notice = successMessage
            )
        } catch (cancelled: CancellationException) {
            mutableState.value = mutableState.value.copy(loading = false, saving = false)
            throw cancelled
        } catch (failure: Exception) {
            mutableState.value = mutableState.value.copy(
                loading = false,
                saving = false,
                error = failure.message ?: "Warehouse was saved but the directory refresh failed.",
                notice = successMessage
            )
        }
    }

}
