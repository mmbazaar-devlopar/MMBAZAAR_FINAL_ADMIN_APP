package com.mmbazaar.admin.feature.resellerbusiness.settlement.presentation

import com.mmbazaar.admin.feature.resellerbusiness.settlement.data.SupabaseResellerSettlementRepository
import com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementOverview
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ResellerSettlementState(
    val loading: Boolean = false,
    val overview: ResellerSettlementOverview? = null,
    val error: String? = null,
    val message: String? = null
)

class ResellerSettlementController(
    private val repository: SupabaseResellerSettlementRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(ResellerSettlementState())
    val state: StateFlow<ResellerSettlementState> = mutable.asStateFlow()
    private var request: Job? = null

    fun load() {
        request?.cancel()
        request = scope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null, message = null)
            try {
                mutable.value = ResellerSettlementState(
                    overview = repository.load(),
                    message = "সেটেলমেন্ট লেজার রিফ্রেশ হয়েছে।"
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "সেটেলমেন্ট তথ্য লোড হয়নি।"
                )
            }
        }
    }
}
