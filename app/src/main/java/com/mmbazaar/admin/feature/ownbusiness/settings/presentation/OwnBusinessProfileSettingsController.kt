package com.mmbazaar.admin.feature.ownbusiness.settings.presentation

import com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileDraft
import com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileSettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class OwnBusinessProfileSettingsState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val profile: com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfile? = null,
    val history: List<com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileChange> = emptyList(),
    val error: String? = null,
    val notice: String? = null
)

class OwnBusinessProfileSettingsController(
    private val scope: CoroutineScope,
    private val repository: OwnBusinessProfileSettingsRepository
) {
    private val mutableState = MutableStateFlow(OwnBusinessProfileSettingsState())
    val state: StateFlow<OwnBusinessProfileSettingsState> = mutableState.asStateFlow()

    fun load() {
        if (mutableState.value.loading || mutableState.value.saving) return
        mutableState.value = mutableState.value.copy(loading = true, error = null, notice = null)
        scope.launch {
            try {
                val snapshot = repository.load()
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    profile = snapshot.profile,
                    history = snapshot.history,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    error = failure.message ?: "Own Business profile settings could not be loaded."
                )
            }
        }
    }

    fun save(draft: OwnBusinessProfileDraft) {
        if (mutableState.value.saving || mutableState.value.loading) return
        val expectedVersion = mutableState.value.profile?.version ?: 0L
        mutableState.value = mutableState.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val saved = repository.save(draft, expectedVersion, UUID.randomUUID().toString())
                val snapshot = repository.load()
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    profile = snapshot.profile ?: saved,
                    history = snapshot.history,
                    error = null,
                    notice = "Own Business profile settings saved."
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = failure.message ?: "Own Business profile settings could not be saved."
                )
            }
        }
    }
}
