package com.mmbazaar.admin.feature.ownbusiness.delivery.presentation

import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifest
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifestCandidate
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifestRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnCourierManifestState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val candidates: List<OwnCourierManifestCandidate> = emptyList(),
    val manifests: List<OwnCourierManifest> = emptyList(),
    val error: String? = null,
    val notice: String? = null
)

class OwnCourierManifestController(
    private val repository: OwnCourierManifestRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnCourierManifestState())
    val state: StateFlow<OwnCourierManifestState> = mutableState.asStateFlow()

    fun load() {
        if (mutableState.value.loading || mutableState.value.saving) return
        mutableState.value = mutableState.value.copy(loading = true, error = null, notice = null)
        scope.launch {
            try {
                val candidates = repository.loadCandidates()
                val manifests = repository.loadManifests()
                mutableState.value = mutableState.value.copy(
                    loading = false, candidates = candidates, manifests = manifests, error = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false, error = failure.message ?: "Courier manifests could not be loaded."
                )
            }
        }
    }

    fun create(
        courierId: String,
        routeCode: String,
        pickupScheduledAt: String,
        notes: String,
        shipmentIds: List<String>,
        reason: String
    ) {
        if (mutableState.value.loading || mutableState.value.saving) return
        mutableState.value = mutableState.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.createManifest(courierId, routeCode, pickupScheduledAt, notes, shipmentIds, reason)
                val candidates = repository.loadCandidates()
                val manifests = repository.loadManifests()
                mutableState.value = mutableState.value.copy(
                    loading = false, saving = false, candidates = candidates, manifests = manifests,
                    error = null, notice = "Courier pickup manifest created. Shipment statuses were not changed."
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false, error = failure.message ?: "Courier manifest could not be created."
                )
            }
        }
    }

    fun confirmPickup(manifest: OwnCourierManifest, reference: String, reason: String) {
        if (mutableState.value.loading || mutableState.value.saving || manifest.status != "open") return
        mutableState.value = mutableState.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.confirmPickup(manifest.id, manifest.version, reference, reason)
                val candidates = repository.loadCandidates()
                val manifests = repository.loadManifests()
                mutableState.value = mutableState.value.copy(
                    loading = false, saving = false, candidates = candidates, manifests = manifests,
                    error = null, notice = "Courier pickup confirmation recorded. Shipment dispatch remains a separate action."
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false, error = failure.message ?: "Courier pickup confirmation could not be saved."
                )
            }
        }
    }
}
