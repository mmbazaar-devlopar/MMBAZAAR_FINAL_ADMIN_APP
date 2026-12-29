package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderFilter
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnOrdersState(
    val loading: Boolean = false,
    val orders: List<OwnOrder> = emptyList(),
    val query: String = "",
    val selectedStatus: String = "all",
    val permissionDenied: Boolean = false,
    val error: String? = null
) {
    val visibleOrders: List<OwnOrder>
        get() = OwnOrderFilter.filter(orders, query, selectedStatus)

    val availableStatuses: List<String>
        get() = orders.map { it.status.trim() }
            .filter(String::isNotBlank)
            .distinct()
            .sorted()
}

class OwnOrdersController(
    private val repository: OwnOrderRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnOrdersState())
    val state: StateFlow<OwnOrdersState> = mutableState.asStateFlow()

    fun load() {
        if (mutableState.value.loading) return
        mutableState.value = mutableState.value.copy(loading = true, error = null, permissionDenied = false)
        scope.launch {
            try {
                val orders = repository.fetchOrders()
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    orders = orders,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "নিজস্ব অর্ডার লোড করা যায়নি।"
                )
            }
        }
    }

    fun search(query: String) {
        mutableState.value = mutableState.value.copy(query = query)
    }

    fun filterStatus(status: String) {
        mutableState.value = mutableState.value.copy(selectedStatus = status)
    }
}
