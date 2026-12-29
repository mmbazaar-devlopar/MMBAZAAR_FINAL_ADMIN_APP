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
            error = "MM BAZAAR নিজস্ব পণ্যের অর্ডার, fulfilment ও delivery-এর সম্পূর্ণ দায়িত্ব বহন করে। তবে বর্তমান admin_get_orders RPC সব সেক্টরের অর্ডার ফেরত দেয় এবং নির্ভরযোগ্য order-item-to-product ownership mapping এখনো নিশ্চিত নয়। তাই Supplier বা Reseller-এর অর্ডার ভুল করে Own Business-এ না দেখাতে যাচাইকৃত Own-product mapping না আসা পর্যন্ত তালিকা বন্ধ রাখা হয়েছে।"
        )
    )
    val state: StateFlow<OwnOrdersState> = mutableState.asStateFlow()

    fun load() = Unit
    fun search(query: String) = Unit
    fun filterStatus(status: String) = Unit
}
