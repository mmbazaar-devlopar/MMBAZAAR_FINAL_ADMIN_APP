package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OwnOrdersState(
    val isLoading: Boolean = false,
    val orders: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder> = emptyList(),
    val query: String = "",
    val status: String = "all",
    val permissionDenied: Boolean = false,
    val error: String? = null
) {
    val visibleOrders get() = emptyList<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder>()
}

/**
 * Fail-closed until the backend provides a verified Own-only order query.
 * admin_get_orders returns all Admin-managed sectors and is not safe here.
 */
class OwnOrdersController(scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(
        OwnOrdersState(
            error = "Own Business-এর আলাদা অর্ডার তালিকা আপাতত বন্ধ রাখা হয়েছে। বর্তমান admin_get_orders RPC Own, Supplier ও Reseller-এর সব Admin-managed অর্ডার ফেরত দেয়। নিশ্চিত sector ownership contract ছাড়া কোনো অর্ডার Own Business-এ দেখানো হবে না।"
        )
    )
    val state: StateFlow<OwnOrdersState> = mutableState.asStateFlow()

    fun load() = Unit
    fun search(query: String) = Unit
    fun filterStatus(status: String) = Unit
}
