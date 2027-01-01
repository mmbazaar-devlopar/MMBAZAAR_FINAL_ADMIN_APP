package com.mmbazaar.admin.feature.ownbusiness.marketing.presentation

import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicy
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreview
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreviewLine
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyRepository
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnReferralAttributionDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCustomerContactVerificationDraft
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
    val verificationSaving: Boolean = false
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
        mutable.value = mutable.value.copy(loading = true, error = null)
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
                if (mutable.value.qualificationPreview != null) {
                    val preview = mutable.value.qualificationPreview
                    if (preview?.optString("kind") == "referral") previewReferralLoyalty(preview.optString("policy_id"), preview.optString("customer_key"))
                }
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
    fun clearSelection() {
        mutable.value = mutable.value.copy(selected = null, error = null, notice = null)
    }
}
