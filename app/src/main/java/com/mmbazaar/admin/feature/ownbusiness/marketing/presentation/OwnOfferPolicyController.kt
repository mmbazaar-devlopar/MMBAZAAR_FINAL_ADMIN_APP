package com.mmbazaar.admin.feature.ownbusiness.marketing.presentation

import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicy
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreview
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreviewLine
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyRepository
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnReferralAttributionDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCustomerContactVerificationDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnRepeatPurchaseReminderDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnRepeatPurchaseReminderPolicy
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnStaleOrderFollowupDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnStaleOrderFollowupPolicy
import org.json.JSONObject
import com.mmbazaar.admin.integration.ownbusiness.cost.OwnCouponMarginEstimator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnOfferPolicyState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val kindFilter: String = "all",
    val query: String = "",
    val policies: List<OwnOfferPolicy> = emptyList(),
    val selected: OwnOfferPolicy? = null,
    val totalCount: Int = 0,
    val hasMore: Boolean = false,
    val canApprove: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val previewLoading: Boolean = false,
    val couponPreview: OwnCouponPreview? = null,
    val qualificationLoading: Boolean = false,
    val qualificationPreview: JSONObject? = null,
    val referralSaving: Boolean = false,
    val verificationSaving: Boolean = false,
    val retentionLoading: Boolean = false,
    val retentionSaving: Boolean = false,
    val retentionPolicies: List<OwnRepeatPurchaseReminderPolicy> = emptyList(),
    val selectedRetentionPolicy: OwnRepeatPurchaseReminderPolicy? = null,
    val retentionPreviewLoading: Boolean = false,
    val retentionPreview: JSONObject? = null,
    val followupLoading: Boolean = false,
    val followupSaving: Boolean = false,
    val followupPolicies: List<OwnStaleOrderFollowupPolicy> = emptyList(),
    val selectedFollowupPolicy: OwnStaleOrderFollowupPolicy? = null,
    val followupPreviewLoading: Boolean = false,
    val followupPreview: JSONObject? = null
)

class OwnOfferPolicyController(
    private val repository: OwnOfferPolicyRepository,
    private val scope: CoroutineScope,
    canApprove: Boolean,
    private val marginEstimator: OwnCouponMarginEstimator
) {
    private val mutable = MutableStateFlow(OwnOfferPolicyState(canApprove = canApprove))
    val state: StateFlow<OwnOfferPolicyState> = mutable.asStateFlow()
    private var offset = 0
    private var generation = 0L
    private var qualificationGeneration = 0L
    private var retentionGeneration = 0L
    private var retentionPreviewGeneration = 0L
    private var followupGeneration = 0L
    private var followupPreviewGeneration = 0L

    fun load(refresh: Boolean = true) {
        val current = mutable.value
        if (current.loading || (!refresh && !current.hasMore)) return
        val request = ++generation
        val start = if (refresh) 0 else offset
        mutable.value = current.copy(loading = true, error = null,
            policies = if (refresh) emptyList() else current.policies)
        scope.launch {
            try {
                val page = repository.search(current.kindFilter, current.query, start, 40)
                if (request != generation) return@launch
                offset = start + page.items.size
                mutable.value = mutable.value.copy(loading = false,
                    policies = if (refresh) page.items else mutable.value.policies + page.items,
                    totalCount = page.totalCount, hasMore = page.hasMore, error = null)
            } catch (cancelled: CancellationException) {
                if (request == generation) mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, error = failure.message ?: "Offer policies could not be loaded.")
            }
        }
    }

    fun filter(kind: String) {
        if (kind !in setOf("all", "coupon", "referral", "loyalty")) return
        mutable.value = mutable.value.copy(kindFilter = kind)
        load()
    }

    fun search(query: String) {
        if (query.length > 120) return
        mutable.value = mutable.value.copy(query = query)
        load()
    }

    fun open(policyId: String) {
        val request = ++generation
        mutable.value = mutable.value.copy(loading = true, error = null, qualificationPreview = null)
        scope.launch {
            try {
                val policy = repository.get(policyId)
                if (request == generation) mutable.value = mutable.value.copy(loading = false, selected = policy)
            } catch (cancelled: CancellationException) {
                if (request == generation) mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, error = failure.message ?: "Offer policy detail could not be loaded.")
            }
        }
    }

    fun save(policyId: String?, version: Long?, draft: OwnOfferPolicyDraft) {
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val saved = repository.save(policyId, version, draft)
                mutable.value = mutable.value.copy(saving = false, selected = saved,
                    notice = "Policy draft saved. Submit it for independent approval.")
                load()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(saving = false,
                    error = failure.message ?: "Offer policy could not be saved.")
            }
        }
    }

    fun transition(action: String, reason: String) {
        val selected = mutable.value.selected ?: return
        if (mutable.value.saving || (action == "approve" || action == "reject") && !mutable.value.canApprove) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val updated = repository.transition(selected.id, selected.version, action, reason)
                mutable.value = mutable.value.copy(saving = false, selected = updated,
                    notice = "Policy status updated: " + updated.status)
                load()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(saving = false,
                    error = failure.message ?: "Policy workflow action failed.")
            }
        }
    }

    fun previewCoupon(code: String, channel: String, items: List<OwnCouponPreviewLine>) {
        if (mutable.value.previewLoading) return
        mutable.value = mutable.value.copy(previewLoading = true, couponPreview = null, error = null, notice = null)
        scope.launch {
            try {
                val quote = repository.previewCoupon(code, channel, items)
                val result = marginEstimator.enrich(quote, items)
                mutable.value = mutable.value.copy(previewLoading = false, couponPreview = result)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(previewLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(previewLoading = false,
                    error = failure.message ?: "Coupon quote preview could not be generated.")
            }
        }
    }

    fun previewReferralLoyalty(policyId: String, customerKey: String) {
        if (mutable.value.qualificationLoading) return
        val request = ++qualificationGeneration
        mutable.value = mutable.value.copy(qualificationLoading = true, qualificationPreview = null, error = null, notice = null)
        scope.launch {
            try {
                val result = repository.previewReferralLoyalty(policyId, customerKey)
                if (request == qualificationGeneration) mutable.value = mutable.value.copy(qualificationLoading = false, qualificationPreview = result)
            } catch (cancelled: CancellationException) {
                if (request == qualificationGeneration) mutable.value = mutable.value.copy(qualificationLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == qualificationGeneration) mutable.value = mutable.value.copy(qualificationLoading = false, error = failure.message ?: "Referral/loyalty preview could not be generated.")
            }
        }
    }

    fun recordCustomerContactVerification(draft: OwnCustomerContactVerificationDraft) {
        if (mutable.value.verificationSaving) return
        mutable.value = mutable.value.copy(verificationSaving = true, error = null, notice = null)
        scope.launch {
            try {
                val result = repository.recordCustomerContactVerification(draft)
                mutable.value = mutable.value.copy(
                    verificationSaving = false,
                    notice = "Own customer contact verification evidence recorded (" + result.optString("id") + "). This is a manual evidence attestation, not an OTP check."
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(verificationSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(verificationSaving = false, error = failure.message ?: "Contact verification evidence could not be recorded.")
            }
        }
    }
    fun recordReferralAttribution(draft: OwnReferralAttributionDraft) {
        if (mutable.value.referralSaving) return
        mutable.value = mutable.value.copy(referralSaving = true, error = null, notice = null)
        scope.launch {
            try {
                val result = repository.recordReferralAttribution(draft)
                mutable.value = mutable.value.copy(referralSaving = false, notice = "Own referral attribution recorded as immutable evidence (" + result.optString("id") + "). No reward was issued.")
                load()
                previewReferralLoyalty(draft.policyId, draft.refereeCustomerKey)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(referralSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(referralSaving = false, error = failure.message ?: "Referral attribution could not be recorded.")
            }
        }
    }
    fun loadRepeatPurchasePolicies() {
        val request = ++retentionGeneration
        mutable.value = mutable.value.copy(retentionLoading = true, error = null)
        scope.launch {
            try {
                val page = repository.listRepeatPurchaseReminderPolicies("all", 0, 50)
                if (request == retentionGeneration) {
                    val selectedId = mutable.value.selectedRetentionPolicy?.id
                    mutable.value = mutable.value.copy(retentionLoading = false, retentionPolicies = page.items,
                        selectedRetentionPolicy = page.items.firstOrNull { it.id == selectedId })
                }
            } catch (cancelled: CancellationException) {
                if (request == retentionGeneration) mutable.value = mutable.value.copy(retentionLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == retentionGeneration) mutable.value = mutable.value.copy(retentionLoading = false,
                    error = failure.message ?: "Repeat-purchase reminder policies could not be loaded.")
            }
        }
    }

    fun selectRepeatPurchasePolicy(policyId: String) {
        val policy = mutable.value.retentionPolicies.firstOrNull { it.id == policyId } ?: return
        retentionPreviewGeneration++
        mutable.value = mutable.value.copy(selectedRetentionPolicy = policy, retentionPreview = null, retentionPreviewLoading = false)
    }

    fun saveRepeatPurchasePolicy(policyId: String?, expectedVersion: Long?, draft: OwnRepeatPurchaseReminderDraft) {
        if (mutable.value.retentionSaving) return
        mutable.value = mutable.value.copy(retentionSaving = true, error = null, notice = null)
        scope.launch {
            try {
                val result = repository.saveRepeatPurchaseReminderPolicy(policyId, expectedVersion, draft)
                val page = repository.listRepeatPurchaseReminderPolicies("all", 0, 50)
                val savedId = result.optString("id")
                mutable.value = mutable.value.copy(retentionSaving = false, retentionPolicies = page.items,
                    selectedRetentionPolicy = page.items.firstOrNull { it.id == savedId },
                    notice = "Repeat-purchase reminder policy saved as draft (" + savedId + ").")
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(retentionSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(retentionSaving = false, error = failure.message ?: "Reminder policy could not be saved.")
            }
        }
    }

    fun transitionRepeatPurchasePolicy(action: String, reason: String) {
        val policy = mutable.value.selectedRetentionPolicy ?: return
        if (mutable.value.retentionSaving || (action == "approve" || action == "reject") && !mutable.value.canApprove) return
        mutable.value = mutable.value.copy(retentionSaving = true, error = null, notice = null)
        scope.launch {
            try {
                val result = repository.transitionRepeatPurchaseReminderPolicy(policy.id, policy.version, action, reason)
                val page = repository.listRepeatPurchaseReminderPolicies("all", 0, 50)
                mutable.value = mutable.value.copy(retentionSaving = false, retentionPolicies = page.items,
                    selectedRetentionPolicy = page.items.firstOrNull { it.id == policy.id },
                    notice = "Reminder policy status: " + result.optString("status"))
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(retentionSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(retentionSaving = false, error = failure.message ?: "Reminder policy workflow action failed.")
            }
        }
    }

    fun previewRepeatPurchaseReminder(policyId: String, customerKey: String, channel: String) {
        if (mutable.value.retentionPreviewLoading) return
        val request = ++retentionPreviewGeneration
        mutable.value = mutable.value.copy(retentionPreviewLoading = true, retentionPreview = null, error = null, notice = null)
        scope.launch {
            try {
                val result = repository.previewRepeatPurchaseReminder(policyId, customerKey, channel)
                if (request == retentionPreviewGeneration) mutable.value = mutable.value.copy(retentionPreviewLoading = false, retentionPreview = result)
            } catch (cancelled: CancellationException) {
                if (request == retentionPreviewGeneration) mutable.value = mutable.value.copy(retentionPreviewLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == retentionPreviewGeneration) mutable.value = mutable.value.copy(retentionPreviewLoading = false,
                    error = failure.message ?: "Repeat-purchase reminder eligibility preview could not be generated.")
            }
        }
    }
    fun loadStaleOrderFollowupPolicies() {
        val request = ++followupGeneration
        mutable.value = mutable.value.copy(followupLoading = true, error = null)
        scope.launch {
            try {
                val page = repository.listStaleOrderFollowupPolicies("all", 0, 50)
                if (request == followupGeneration) {
                    val selectedId = mutable.value.selectedFollowupPolicy?.id
                    mutable.value = mutable.value.copy(followupLoading = false, followupPolicies = page.items,
                        selectedFollowupPolicy = page.items.firstOrNull { it.id == selectedId })
                }
            } catch (cancelled: CancellationException) {
                if (request == followupGeneration) mutable.value = mutable.value.copy(followupLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == followupGeneration) mutable.value = mutable.value.copy(followupLoading = false,
                    error = failure.message ?: "Stale-order follow-up policies could not be loaded.")
            }
        }
    }

    fun selectStaleOrderFollowupPolicy(policyId: String) {
        val policy = mutable.value.followupPolicies.firstOrNull { it.id == policyId } ?: return
        followupPreviewGeneration++
        mutable.value = mutable.value.copy(selectedFollowupPolicy = policy, followupPreview = null, followupPreviewLoading = false)
    }

    fun saveStaleOrderFollowupPolicy(policyId: String?, expectedVersion: Long?, draft: OwnStaleOrderFollowupDraft) {
        if (mutable.value.followupSaving) return
        mutable.value = mutable.value.copy(followupSaving = true, error = null, notice = null)
        scope.launch {
            try {
                val result = repository.saveStaleOrderFollowupPolicy(policyId, expectedVersion, draft)
                val page = repository.listStaleOrderFollowupPolicies("all", 0, 50)
                val savedId = result.optString("id")
                mutable.value = mutable.value.copy(followupSaving = false, followupPolicies = page.items,
                    selectedFollowupPolicy = page.items.firstOrNull { it.id == savedId },
                    notice = "Stale-order follow-up policy saved as draft (" + savedId + ").")
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(followupSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(followupSaving = false, error = failure.message ?: "Follow-up policy could not be saved.")
            }
        }
    }

    fun transitionStaleOrderFollowupPolicy(action: String, reason: String) {
        val policy = mutable.value.selectedFollowupPolicy ?: return
        if (mutable.value.followupSaving || (action == "approve" || action == "reject") && !mutable.value.canApprove) return
        mutable.value = mutable.value.copy(followupSaving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.transitionStaleOrderFollowupPolicy(policy.id, policy.version, action, reason)
                val page = repository.listStaleOrderFollowupPolicies("all", 0, 50)
                mutable.value = mutable.value.copy(followupSaving = false, followupPolicies = page.items,
                    selectedFollowupPolicy = page.items.firstOrNull { it.id == policy.id },
                    notice = "Stale-order follow-up policy status updated.")
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(followupSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(followupSaving = false, error = failure.message ?: "Follow-up policy workflow action failed.")
            }
        }
    }

    fun previewStaleOrderFollowup(policyId: String, customerKey: String, channel: String) {
        if (mutable.value.followupPreviewLoading) return
        val request = ++followupPreviewGeneration
        mutable.value = mutable.value.copy(followupPreviewLoading = true, followupPreview = null, error = null, notice = null)
        scope.launch {
            try {
                val result = repository.previewStaleOrderFollowup(policyId, customerKey, channel)
                if (request == followupPreviewGeneration) mutable.value = mutable.value.copy(followupPreviewLoading = false, followupPreview = result)
            } catch (cancelled: CancellationException) {
                if (request == followupPreviewGeneration) mutable.value = mutable.value.copy(followupPreviewLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == followupPreviewGeneration) mutable.value = mutable.value.copy(followupPreviewLoading = false,
                    error = failure.message ?: "Stale-order follow-up eligibility preview could not be generated.")
            }
        }
    }

    fun clearSelection() {
        mutable.value = mutable.value.copy(selected = null, error = null, notice = null)
    }
}
