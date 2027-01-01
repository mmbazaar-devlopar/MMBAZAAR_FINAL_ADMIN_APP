package com.mmbazaar.admin.feature.ownbusiness.warehouses.presentation

import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocation
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationDirectory
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationDraft
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationEvent
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class OwnWarehouseLocationState(
    val warehouseId: String? = null,
    val directory: OwnWarehouseLocationDirectory? = null,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val historyLoading: Boolean = false,
    val historyLocationId: String? = null,
    val history: List<OwnWarehouseLocationEvent> = emptyList(),
    val historyError: String? = null
)

class OwnWarehouseLocationController(
    private val repository: OwnWarehouseLocationRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnWarehouseLocationState())
    val state: StateFlow<OwnWarehouseLocationState> = mutableState.asStateFlow()
    private var loadGeneration = 0L
    private var historyGeneration = 0L

    fun load(warehouseId: String) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val generation = ++loadGeneration
        ++historyGeneration
        mutableState.value = mutableState.value.copy(
            warehouseId = warehouseId,
            loading = true,
            error = null,
            notice = null,
            directory = null,
            historyLoading = false,
            historyLocationId = null,
            history = emptyList(),
            historyError = null
        )
        scope.launch {
            try {
                val directory = repository.load(warehouseId)
                if (generation != loadGeneration || mutableState.value.warehouseId != warehouseId) return@launch
                mutableState.value = mutableState.value.copy(loading = false, directory = directory, error = null)
            } catch (cancelled: CancellationException) {
                if (generation == loadGeneration) mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (generation == loadGeneration) mutableState.value = mutableState.value.copy(
                    loading = false,
                    error = failure.message ?: "Warehouse locations could not be loaded."
                )
            }
        }
    }

    fun save(locationId: String?, draft: OwnWarehouseLocationDraft) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val directory = mutableState.value.directory ?: return
        if (draft.warehouseId != directory.warehouseId) {
            mutableState.value = mutableState.value.copy(error = "Warehouse context changed. Reload before saving.")
            return
        }
        val current = locationId?.let { id -> directory.locations.firstOrNull { it.id == id } }
        if (locationId != null && (current == null || current.status != "active")) {
            mutableState.value = mutableState.value.copy(error = "Location is no longer editable. Refresh the directory.")
            return
        }
        val expectedVersion = current?.version ?: 0L
        ++loadGeneration
        mutableState.value = mutableState.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.save(locationId, expectedVersion, draft, UUID.randomUUID().toString())
                refreshAfterMutation(directory.warehouseId, "Warehouse location saved.")
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = failure.message ?: "Warehouse location could not be saved."
                )
            }
        }
    }

    fun transitionStatus(locationId: String, targetStatus: String, reason: String) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val directory = mutableState.value.directory ?: return
        val current = directory.locations.firstOrNull { it.id == locationId } ?: run {
            mutableState.value = mutableState.value.copy(error = "Location not found. Refresh the directory.")
            return
        }
        if (targetStatus !in setOf("active", "archived") || current.status == targetStatus) return
        ++loadGeneration
        mutableState.value = mutableState.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.transitionStatus(
                    locationId = current.id,
                    expectedVersion = current.version,
                    targetStatus = targetStatus,
                    reason = reason,
                    requestId = UUID.randomUUID().toString()
                )
                refreshAfterMutation(directory.warehouseId, "Warehouse location status updated.")
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = failure.message ?: "Warehouse location status could not be updated."
                )
            }
        }
    }

    fun loadHistory(locationId: String) {
        if (mutableState.value.saving) return
        val generation = ++historyGeneration
        mutableState.value = mutableState.value.copy(
            historyLoading = true,
            historyLocationId = locationId,
            history = emptyList(),
            historyError = null
        )
        scope.launch {
            try {
                val events = repository.loadHistory(locationId, 50)
                if (generation != historyGeneration || mutableState.value.historyLocationId != locationId) return@launch
                mutableState.value = mutableState.value.copy(historyLoading = false, history = events)
            } catch (cancelled: CancellationException) {
                if (generation == historyGeneration) mutableState.value = mutableState.value.copy(historyLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (generation == historyGeneration) mutableState.value = mutableState.value.copy(
                    historyLoading = false,
                    historyError = failure.message ?: "Location history could not be loaded."
                )
            }
        }
    }

    private suspend fun refreshAfterMutation(warehouseId: String, successMessage: String) {
        try {
            val directory = repository.load(warehouseId)
            mutableState.value = mutableState.value.copy(
                loading = false, saving = false, directory = directory,
                error = null, notice = successMessage
            )
        } catch (cancelled: CancellationException) {
            mutableState.value = mutableState.value.copy(loading = false, saving = false)
            throw cancelled
        } catch (failure: Exception) {
            mutableState.value = mutableState.value.copy(
                loading = false, saving = false,
                error = failure.message ?: "Location was saved but the directory refresh failed.",
                notice = successMessage
            )
        }
    }
}
