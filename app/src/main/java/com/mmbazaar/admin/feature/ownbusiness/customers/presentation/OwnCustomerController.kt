package com.mmbazaar.admin.feature.ownbusiness.customers.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerContact
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnCustomerState(
    val loading: Boolean = false,
    val customers: List<OwnCustomerContact> = emptyList(),
    val query: String = "",
    val hasMore: Boolean = true,
    val error: String? = null,
    val permissionDenied: Boolean = false
)

class OwnCustomerController(
    private val repository: OwnCustomerRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnCustomerState())
    val state: StateFlow<OwnCustomerState> = mutable.asStateFlow()
    private val pageSize = 50
    private var nextOffset = 0
    private var searchJob: Job? = null

    fun load(refresh: Boolean = true) {
        val current = mutable.value
        if (current.loading || (!refresh && !current.hasMore)) return
        val offset = if (refresh) 0 else nextOffset
        mutable.value = current.copy(
            loading = true,
            error = null,
            permissionDenied = false,
            customers = if (refresh) emptyList() else current.customers
        )
        scope.launch {
            try {
                val page = repository.fetchCustomersPage(offset, pageSize, current.query.trim())
                nextOffset = offset + page.size
                mutable.value = mutable.value.copy(
                    loading = false,
                    customers = if (refresh) page else mutable.value.customers + page,
                    hasMore = page.size == pageSize,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "নিজস্ব গ্রাহকের তালিকা লোড করা যায়নি।"
                )
            }
        }
    }

    fun search(value: String) {
        mutable.value = mutable.value.copy(query = value)
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(300)
            while (mutable.value.loading) delay(50)
            load(refresh = true)
        }
    }

    fun loadMore() = load(refresh = false)
}
