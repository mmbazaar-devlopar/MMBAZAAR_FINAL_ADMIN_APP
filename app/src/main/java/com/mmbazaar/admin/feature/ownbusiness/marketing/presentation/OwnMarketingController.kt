package com.mmbazaar.admin.feature.ownbusiness.marketing.presentation

import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaign
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaignDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCreativeAssetDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDirectory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnMarketingState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val query: String = "",
    val statusFilter: String = "all",
    val campaigns: List<OwnMarketingCampaign> = emptyList(),
    val selected: OwnMarketingCampaign? = null,
    val totalCount: Int = 0,
    val hasMore: Boolean = false,
    val canApproveCampaign: Boolean = false,
    val canApproveCreative: Boolean = false,
    val launchProductOptions: List<OwnProduct> = emptyList(),
    val loadingLaunchProductOptions: Boolean = false,
    val launchProductOptionsLoaded: Boolean = false,
    val error: String? = null,
    val notice: String? = null
)

class OwnMarketingController(
    private val repository: OwnMarketingRepository,
    private val scope: CoroutineScope,
    canApproveCampaign: Boolean,
    canApproveCreative: Boolean,
    private val ownProductDirectory: OwnProductDirectory? = null
) {
    private val mutable = MutableStateFlow(OwnMarketingState(
        canApproveCampaign = canApproveCampaign, canApproveCreative = canApproveCreative
    ))
    val state: StateFlow<OwnMarketingState> = mutable.asStateFlow()
    private val pageSize = 40
    private var nextOffset = 0
    private var generation = 0L
    private var searchJob: Job? = null

    fun load(refresh: Boolean = true) {
        if (!refresh && (mutable.value.loading || !mutable.value.hasMore)) return
        val current = mutable.value
        val request = ++generation
        val offset = if (refresh) 0 else nextOffset
        mutable.value = current.copy(
            loading = true, error = null,
            campaigns = if (refresh) emptyList() else current.campaigns
        )
        scope.launch {
            try {
                val page = repository.searchCampaigns(current.query, current.statusFilter, offset, pageSize)
                if (request != generation) return@launch
                nextOffset = offset + page.items.size
                mutable.value = mutable.value.copy(
                    loading = false,
                    campaigns = if (refresh) page.items else mutable.value.campaigns + page.items,
                    totalCount = page.totalCount, hasMore = page.hasMore, error = null
                )
            } catch (cancelled: CancellationException) {
                if (request == generation) mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, error = failure.message ?: "Campaign calendar could not be loaded."
                )
            }
        }
    }

    fun search(query: String) {
        nextOffset = 0
        mutable.value = mutable.value.copy(query = query, hasMore = false)
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(300)
            load(refresh = true)
        }
    }

    fun filter(status: String) {
        nextOffset = 0
        mutable.value = mutable.value.copy(statusFilter = status, hasMore = false)
        load(refresh = true)
    }

    fun loadMore() = load(refresh = false)

    fun open(campaignId: String) {
        val request = ++generation
        mutable.value = mutable.value.copy(loading = true, error = null)
        scope.launch {
            try {
                val campaign = repository.getCampaign(campaignId)
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, selected = campaign, error = null
                )
            } catch (cancelled: CancellationException) {
                if (request == generation) mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, error = failure.message ?: "Campaign detail could not be loaded."
                )
            }
        }
    }

    fun save(campaignId: String?, expectedVersion: Long?, draft: OwnMarketingCampaignDraft) {
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val campaign = repository.saveCampaign(campaignId, expectedVersion, draft)
                mutable.value = mutable.value.copy(
                    saving = false, selected = campaign,
                    notice = "Campaign draft saved. Submit it for independent approval.",
                    error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Campaign draft could not be saved."
                )
            }
        }
    }

    fun transition(action: String, reason: String) {
        val campaign = mutable.value.selected ?: return
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val updated = repository.transitionCampaign(campaign.id, campaign.version, action, reason)
                mutable.value = mutable.value.copy(
                    saving = false, selected = updated,
                    notice = "Campaign status updated: " + updated.status + ".", error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Campaign workflow action failed."
                )
            }
        }
    }

    fun saveCreative(
        campaignId: String, creativeId: String?, expectedVersion: Long?, draft: OwnMarketingCreativeAssetDraft
    ) {
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val campaign = repository.saveCreativeAsset(campaignId, creativeId, expectedVersion, draft)
                mutable.value = mutable.value.copy(
                    saving = false, selected = campaign,
                    notice = "Creative asset saved as draft. Submit it for rights review.",
                    error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Creative asset could not be saved."
                )
            }
        }
    }

    fun transitionCreative(
        campaignId: String, creativeId: String, expectedVersion: Long, action: String, reason: String
    ) {
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val campaign = repository.transitionCreativeAsset(
                    campaignId, creativeId, expectedVersion, action, reason
                )
                mutable.value = mutable.value.copy(
                    saving = false, selected = campaign,
                    notice = "Creative rights workflow updated.", error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Creative rights workflow action failed."
                )
            }
        }
    }

    fun loadLaunchProductOptions() {
        if (!mutable.value.canApproveCreative || mutable.value.loadingLaunchProductOptions ||
            mutable.value.launchProductOptionsLoaded) return
        val directory = ownProductDirectory
        if (directory == null) {
            mutable.value = mutable.value.copy(
                error = "Own product directory is unavailable.",
                launchProductOptionsLoaded = true
            )
            return
        }
        mutable.value = mutable.value.copy(loadingLaunchProductOptions = true, error = null)
        scope.launch {
            try {
                val products = directory.fetchProducts().sortedBy { it.title.lowercase() }
                mutable.value = mutable.value.copy(
                    loadingLaunchProductOptions = false,
                    launchProductOptionsLoaded = true,
                    launchProductOptions = products,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loadingLaunchProductOptions = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loadingLaunchProductOptions = false,
                    launchProductOptionsLoaded = false,
                    error = failure.message ?: "Own products could not be loaded."
                )
            }
        }
    }

    fun linkProduct(campaignId: String, productId: String, reason: String) {
        if (!mutable.value.canApproveCreative || mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val campaign = repository.linkProductToCampaign(campaignId, productId, reason)
                mutable.value = mutable.value.copy(
                    saving = false, selected = campaign,
                    notice = "Product launch checklist linked and evaluated.", error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Product could not be linked to the campaign."
                )
            }
        }
    }

    fun refreshLaunchChecklist(
        campaignId: String, launchProductId: String, expectedVersion: Long, reason: String
    ) {
        if (!mutable.value.canApproveCreative || mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val campaign = repository.refreshLaunchChecklist(
                    campaignId, launchProductId, expectedVersion, reason
                )
                mutable.value = mutable.value.copy(
                    saving = false, selected = campaign,
                    notice = "Product launch readiness checklist refreshed.", error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Launch checklist could not be refreshed."
                )
            }
        }
    }

    fun clearSelection() {
        generation++
        mutable.value = mutable.value.copy(selected = null, loading = false, error = null)
    }
}
