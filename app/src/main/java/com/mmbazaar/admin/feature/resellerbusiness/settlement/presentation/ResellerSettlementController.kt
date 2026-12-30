package com.mmbazaar.admin.feature.resellerbusiness.settlement.presentation

import com.mmbazaar.admin.feature.resellerbusiness.settlement.data.SupabaseResellerSettlementRepository
import com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementDisputePage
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
    val disputes: ResellerSettlementDisputePage? = null,
    val error: String? = null,
    val message: String? = null,
    val actionBusy: Boolean = false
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
                val overview = repository.load()
                val disputes = repository.loadDisputes()
                mutable.value = ResellerSettlementState(
                    overview = overview,
                    disputes = disputes,
                    message = "সেটেলমেন্ট লেজার ও dispute queue রিফ্রেশ হয়েছে।"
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

    fun submitDispute(payableId: String?, payoutId: String?, subject: String, description: String) {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.submitDispute(payableId,payoutId,subject,description)
                mutable.value = mutable.value.copy(actionBusy = false, message = "Dispute জমা হয়েছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(actionBusy = false, error = failure.message ?: "Dispute জমা হয়নি।")
            }
        }
    }

    fun updateDispute(id: String, expectedStatus: String, newStatus: String, reason: String = "") {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.updateDispute(id,expectedStatus,newStatus,reason)
                mutable.value = mutable.value.copy(actionBusy = false, message = "Dispute status update হয়েছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(actionBusy = false, error = failure.message ?: "Dispute update হয়নি।")
            }
        }
    }
}
