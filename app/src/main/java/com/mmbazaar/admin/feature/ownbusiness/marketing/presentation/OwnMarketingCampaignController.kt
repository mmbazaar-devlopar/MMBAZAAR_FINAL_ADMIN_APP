package com.mmbazaar.admin.feature.ownbusiness.marketing.presentation

import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class OwnMarketingCampaignState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val query: String = "",
    val statusFilter: String = "all",
    val campaigns: List<OwnMarketingCampaign> = emptyList(),
    val selected: OwnMarketingCampaign? = null,
    val totalCount: Int = 0,
    val hasMore: Boolean = false,
    val error: String? = null,
    val notice: String? = null
)

class OwnMarketingCampaignController(
    private val repository: OwnMarketingCampaignRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnMarketingCampaignState())
    val state: StateFlow<OwnMarketingCampaignState> = mutable.asStateFlow()
    private val pageSize = 40
    private var nextOffset = 0
    private var generation = 0L
    private var searchJob: Job? = null

    fun load(refresh: Boolean = true) {
        val current = mutable.value
        if (!refresh && (current.loading || !current.hasMore)) return
        val request = ++generation
        val offset = if (refresh) 0 else nextOffset
        mutable.value = current.copy(loading = true, error = null,
            campaigns = if (refresh) emptyList() else current.campaigns)
        scope.launch {
            try {
                val page = repository.search(current.query, current.statusFilter, null, null, offset, pageSize)
                if (request != generation) return@launch
                nextOffset = offset + page.items.size
                mutable.value = mutable.value.copy(
                    loading = false,
                    campaigns = if (refresh) page.items else mutable.value.campaigns + page.items,
                    totalCount = page.totalCount,
                    hasMore = page.hasMore,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                if (request == generation) mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, error = failure.message ?: "Campaign list could not be loaded."
                )
            }
        }
    }

    fun search(query: String) {
        mutable.value = mutable.value.copy(query = query, hasMore = false)
        nextOffset = 0
        searchJob?.cancel()
        searchJob = scope.launch { delay(300); load(refresh = true) }
    }

    fun filter(status: String) {
        mutable.value = mutable.value.copy(statusFilter = status, hasMore = false)
        nextOffset = 0
        load(refresh = true)
    }

    fun loadMore() = load(refresh = false)

    fun open(campaignId: String) {
        val request = ++generation
        mutable.value = mutable.value.copy(loading = true, error = null)
        scope.launch {
            try {
                val campaign = repository.get(campaignId)
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, selected = campaign, error = null
                )
            } catch (cancelled: CancellationException) {
                if (request == generation) mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, error = failure.message ?: "Campaign could not be opened."
                )
            }
        }
    }

    fun save(draft: OwnMarketingCampaignDraft) {
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val campaign = repository.save(UUID.randomUUID().toString(), draft)
                mutable.value = mutable.value.copy(
                    saving = false, selected = campaign, notice = "Campaign draft saved.", error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Campaign could not be saved."
                )
            }
        }
    }

    fun submit(reason: String) = act { campaign ->
        repository.submit(campaign.id, campaign.version, reason)
    }

    fun review(approve: Boolean, reason: String) = act { campaign ->
        repository.review(campaign.id, campaign.version, approve, reason)
    }

    fun transition(action: String, reason: String) = act { campaign ->
        repository.transition(campaign.id, campaign.version, action, reason)
    }

    private fun act(operation: suspend (OwnMarketingCampaign) -> OwnMarketingCampaign) {
        val selected = mutable.value.selected ?: return
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val updated = operation(selected)
                mutable.value = mutable.value.copy(
                    saving = false, selected = updated,
                    notice = "Campaign state updated: " + updated.status + ".", error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Campaign action could not be completed."
                )
            }
        }
    }

    fun clearSelection() {
        generation++
        mutable.value = mutable.value.copy(selected = null, loading = false, error = null)
    }
}
