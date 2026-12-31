package com.mmbazaar.admin.feature.ownbusiness.reports.presentation

import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnReportsState(
    val loading: Boolean = false,
    val snapshot: OwnReportsSnapshot? = null,
    val error: String? = null
)

class OwnReportsController(
    private val scope: CoroutineScope,
    private val repository: OwnReportsRepository
) {
    private val mutableState = MutableStateFlow(OwnReportsState())
    val state: StateFlow<OwnReportsState> = mutableState.asStateFlow()

    fun load(fromDate: String, toDate: String) {
        if (mutableState.value.loading) return
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        scope.launch {
            try {
                val snapshot = repository.fetchSnapshot(fromDate, toDate)
                mutableState.value = OwnReportsState(snapshot = snapshot)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    error = failure.message ?: "Own Business report could not be loaded."
                )
            }
        }
    }
}
