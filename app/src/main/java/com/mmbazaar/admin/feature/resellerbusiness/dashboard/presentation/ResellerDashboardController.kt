package com.mmbazaar.admin.feature.resellerbusiness.dashboard.presentation

import com.mmbazaar.admin.feature.resellerbusiness.dashboard.data.SupabaseResellerDashboardRepository
import com.mmbazaar.admin.feature.resellerbusiness.dashboard.domain.ResellerDashboardState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ResellerDashboardController(
    private val repository: SupabaseResellerDashboardRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(ResellerDashboardState())
    val state: StateFlow<ResellerDashboardState> = mutable

    fun load() {
        scope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null)
            try {
                mutable.value = ResellerDashboardState(dashboard = repository.load())
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "রিসেলার ড্যাশবোর্ড লোড হয়নি।"
                )
            }
        }
    }
}
