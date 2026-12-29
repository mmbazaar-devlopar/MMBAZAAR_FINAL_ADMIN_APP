package com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation

import com.mmbazaar.admin.feature.ownbusiness.dashboard.domain.OwnDashboardSnapshot
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDirectory
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnDashboardState(
    val loading: Boolean = false,
    val snapshot: OwnDashboardSnapshot? = null,
    val error: String? = null,
    val orderError: String? = null
)

class OwnDashboardController(
    private val products: OwnProductDirectory,
    private val inventory: OwnInventoryRepository,
    private val orders: OwnOrderRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnDashboardState())
    val state: StateFlow<OwnDashboardState> = mutable.asStateFlow()

    fun load() {
        if (mutable.value.loading) return
        mutable.value = mutable.value.copy(loading = true, error = null)
        scope.launch {
            try {
                val productRows = scope.async { products.fetchProducts() }
                val inventorySnapshot = scope.async { inventory.fetchSnapshot() }
                val productData = productRows.await()
                val inventoryData = inventorySnapshot.await()
                var orderError: String? = null
                val ownOrderRows = try {
                    orders.fetchOrders()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    orderError = failure.message ?: "Own order projection is not available."
                    emptyList()
                }
                mutable.value = OwnDashboardState(
                    loading = false,
                    snapshot = OwnDashboardSnapshot.from(
                        productData, inventoryData, ownOrderRows, ordersAvailable = orderError == null
                    ),
                    orderError = orderError
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "নিজস্ব পণ্যের তথ্য লোড করা যায়নি।"
                )
            }
        }
    }
}
