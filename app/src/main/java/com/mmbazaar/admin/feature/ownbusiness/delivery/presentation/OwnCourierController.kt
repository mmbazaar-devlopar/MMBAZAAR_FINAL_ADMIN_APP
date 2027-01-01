package com.mmbazaar.admin.feature.ownbusiness.delivery.presentation

import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourier
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierCoverageDraft
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierDraft
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierPerformanceSnapshot
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnCourierState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val couriers: List<OwnCourier> = emptyList(),
    val error: String? = null,
    val notice: String? = null,
    val performanceLoading: Boolean = false,
    val performanceError: String? = null,
    val performance: OwnCourierPerformanceSnapshot? = null
)

class OwnCourierController(
    private val repository: OwnCourierRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnCourierState())
    val state: StateFlow<OwnCourierState> = mutableState.asStateFlow()
    private var generation = 0L

    fun load() {
        if (mutableState.value.loading || mutableState.value.saving) return
        val request = ++generation
        mutableState.value = mutableState.value.copy(loading = true, error = null, notice = null)
        scope.launch {
            try {
                val rows = repository.load()
                if (request != generation) return@launch
                mutableState.value = mutableState.value.copy(loading = false, couriers = rows, error = null)
            } catch (cancelled: CancellationException) {
                if (request == generation) mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == generation) mutableState.value = mutableState.value.copy(
                    loading = false, error = failure.message ?: "Courier directory could not be loaded."
                )
            }
        }
    }

    fun loadPerformance() {
        if (mutableState.value.performanceLoading || mutableState.value.saving) return
        mutableState.value = mutableState.value.copy(performanceLoading = true, performanceError = null)
        scope.launch {
            try {
                val snapshot = repository.loadPerformance()
                mutableState.value = mutableState.value.copy(
                    performanceLoading = false, performance = snapshot, performanceError = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(performanceLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    performanceLoading = false,
                    performanceError = failure.message ?: "Courier performance report could not be loaded."
                )
            }
        }
    }

    fun saveCourier(courierId: String?, draft: OwnCourierDraft) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = courierId?.let { id -> mutableState.value.couriers.firstOrNull { it.id == id } }
        if (courierId != null && (current == null || current.status != "active")) {
            mutableState.value = mutableState.value.copy(error = "Courier is no longer editable. Refresh the directory.")
            return
        }
        mutate("Courier profile saved.") {
            repository.saveCourier(courierId, current?.version ?: 0L, draft)
        }
    }

    fun transitionCourier(courierId: String, targetStatus: String, reason: String) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val courier = mutableState.value.couriers.firstOrNull { it.id == courierId } ?: return
        if (targetStatus !in setOf("active", "archived") || targetStatus == courier.status) return
        mutate("Courier status updated.") {
            repository.transitionCourier(courierId, courier.version, targetStatus, reason)
        }
    }

    fun saveCoverage(courierId: String, coverageId: String?, draft: OwnCourierCoverageDraft) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val courier = mutableState.value.couriers.firstOrNull { it.id == courierId }
        if (courier == null || courier.status != "active") {
            mutableState.value = mutableState.value.copy(error = "An active Own courier is required.")
            return
        }
        val coverage = coverageId?.let { id -> courier.coverage.firstOrNull { it.id == id } }
        if (coverageId != null && (coverage == null || coverage.status != "active")) {
            mutableState.value = mutableState.value.copy(error = "Coverage is no longer editable. Refresh the directory.")
            return
        }
        mutate("Service coverage saved.") {
            repository.saveCoverage(courierId, coverageId, coverage?.version ?: 0L, draft)
        }
    }

    fun transitionCoverage(courierId: String, coverageId: String, targetStatus: String, reason: String) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val courier = mutableState.value.couriers.firstOrNull { it.id == courierId } ?: return
        val coverage = courier.coverage.firstOrNull { it.id == coverageId } ?: return
        if (targetStatus !in setOf("active", "archived") || targetStatus == coverage.status) return
        mutate("Service coverage status updated.") {
            repository.transitionCoverage(courierId, coverageId, coverage.version, targetStatus, reason)
        }
    }

    private fun mutate(successMessage: String, operation: suspend () -> Unit) {
        ++generation
        mutableState.value = mutableState.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                operation()
                val rows = repository.load()
                mutableState.value = mutableState.value.copy(
                    loading = false, saving = false, couriers = rows, error = null, notice = successMessage
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false, saving = false,
                    error = failure.message ?: "Courier configuration could not be saved."
                )
            }
        }
    }
}
