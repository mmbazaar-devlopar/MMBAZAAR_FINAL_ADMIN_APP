package com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation

import com.mmbazaar.admin.feature.ownbusiness.dashboard.domain.OwnDashboardSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDirectory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnDashboardState(
    val loading: Boolean = false,
    val snapshot: OwnDashboardSnapshot? = null,
    val error: String? = null,
    val notice: String? = null
)

class OwnDashboardController(
    private val orders: OwnOrderRepository,
    private val products: OwnProductDirectory,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnDashboardState())
    val state: StateFlow<OwnDashboardState> = mutable.asStateFlow()

    fun load() {
        if (mutable.value.loading) return
        mutable.value = mutable.value.copy(loading = true, error = null, notice = null)
        scope.launch {
            try {
                val orderTask = async { orders.fetchOrders() }
                val productTask = async { products.fetchProducts() }
                val orderRows = orderTask.await()
                val productRows = productTask.await()
                mutable.value = OwnDashboardState(
                    loading = false,
                    snapshot = OwnDashboardSnapshot.from(orderRows, productRows)
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "ড্যাশবোর্ডের তথ্য লোড করা যায়নি।"
                )
            }
        }
    }
}
