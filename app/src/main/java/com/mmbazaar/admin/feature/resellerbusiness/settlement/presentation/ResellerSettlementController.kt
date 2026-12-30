package com.mmbazaar.admin.feature.resellerbusiness.settlement.presentation

import com.mmbazaar.admin.feature.resellerbusiness.settlement.data.SupabaseResellerSettlementRepository
import com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementDisputePage
import com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementOverview
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ResellerSettlementState(
    val loading: Boolean = false,
    val overview: ResellerSettlementOverview? = null,
    val disputes: ResellerSettlementDisputePage? = null,
    val payoutEvidence: com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerPayoutEvidencePage? = null,
    val evidenceReviewPolicy: com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerPayoutEvidenceReviewPolicy? = null,
    val statement: com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementStatement? = null,
    val error: String? = null,
    val message: String? = null,
    val actionBusy: Boolean = false,
    val reviewQueueLoading: Boolean = false
)

class ResellerSettlementController(
    private val repository: SupabaseResellerSettlementRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(ResellerSettlementState())
    val state: StateFlow<ResellerSettlementState> = mutable.asStateFlow()
    private var request: Job? = null

    fun load() {
        request?.cancel()
        request = scope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null, message = null)
            try {
                val overview = repository.load()
                val disputes = repository.loadDisputes()
                val evidence = repository.loadPayoutEvidence()
                val currentPolicy = mutable.value.evidenceReviewPolicy
                val reviewPolicy = repository.loadEvidenceReviewPolicy(
                    offset = 0,
                    status = currentPolicy?.reviewStatusFilter ?: "all",
                    search = currentPolicy?.reviewSearch.orEmpty()
                )
                mutable.value = ResellerSettlementState(
                    overview = overview,
                    disputes = disputes,
                    payoutEvidence = evidence,
                    evidenceReviewPolicy = reviewPolicy,
                    message = "সেটেলমেন্ট লেজার ও dispute queue রিফ্রেশ হয়েছে।"
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "সেটেলমেন্ট তথ্য লোড হয়নি।"
                )
            }
        }
    }



    fun uploadPayoutEvidenceFile(payoutId: String, fileName: String, mimeType: String, bytes: ByteArray) {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            var uploadedPath: String? = null
            try {
                uploadedPath = repository.uploadPayoutEvidenceFile(payoutId,fileName,mimeType,bytes)
                repository.registerPayoutEvidence(
                    payoutId,"other",fileName.take(240).ifBlank { "Uploaded evidence" },
                    "Private evidence file uploaded: $fileName",uploadedPath
                )
                mutable.value = mutable.value.copy(actionBusy = false, message = "Private evidence file সংরক্ষিত হয়েছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                uploadedPath?.let { path ->
                    try { repository.deletePayoutEvidenceFile(path) } catch (_: Exception) { }
                }
                throw cancelled
            } catch (failure: Exception) {
                val cleanupMessage = if (uploadedPath != null) {
                    try {
                        repository.deletePayoutEvidenceFile(uploadedPath)
                        " Uploaded object cleanup হয়েছে."
                    } catch (cleanupFailure: Exception) {
                        " Cleanup ব্যর্থ; orphan object path: $uploadedPath"
                    }
                } else ""
                mutable.value = mutable.value.copy(
                    actionBusy = false,
                    error = (failure.message ?: "Evidence file upload হয়নি।") + cleanupMessage
                )
            }
        }
    }

    fun registerPayoutEvidence(payoutId: String, evidenceType: String, reference: String, description: String, privateObjectPath: String) {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.registerPayoutEvidence(payoutId,evidenceType,reference,description,privateObjectPath)
                mutable.value = mutable.value.copy(actionBusy = false, message = "Payout evidence reference জমা হয়েছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(actionBusy = false, error = failure.message ?: "Evidence জমা হয়নি।")
            }
        }
    }

    fun reviewPayoutEvidence(id: String, expectedStatus: String, decision: String, reason: String) {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.reviewPayoutEvidence(id,expectedStatus,decision,reason)
                mutable.value = mutable.value.copy(actionBusy = false, message = "Evidence review সংরক্ষিত হয়েছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(actionBusy = false, error = failure.message ?: "Evidence review হয়নি।")
            }
        }
    }

    fun archivePayoutEvidence(id: String, expectedStatus: String, reason: String) {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.archivePayoutEvidence(id,expectedStatus,reason)
                mutable.value = mutable.value.copy(actionBusy = false, message = "Evidence archive করা হয়েছে; storage file অক্ষত আছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(actionBusy = false, error = failure.message ?: "Evidence archive হয়নি।")
            }
        }
    }

    fun restorePayoutEvidence(id: String, reason: String) {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.restorePayoutEvidence(id,reason)
                mutable.value = mutable.value.copy(actionBusy = false, message = "Evidence archive থেকে restore হয়েছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(actionBusy = false, error = failure.message ?: "Evidence restore হয়নি।")
            }
        }
    }



    fun filterEvidenceReviewQueue(status: String, search: String) {
        if (status !in setOf("all","submitted","accepted","rejected")) {
            mutable.value = mutable.value.copy(error = "Status all, submitted, accepted অথবা rejected হতে হবে।")
            return
        }
        scope.launch {
            val current = mutable.value.evidenceReviewPolicy ?: return@launch
            mutable.value = mutable.value.copy(reviewQueueLoading = true, error = null)
            try {
                val page = repository.loadEvidenceReviewPolicy(
                    offset = 0,
                    limit = current.reviewQueueLimit,
                    status = status,
                    search = search.trim()
                )
                mutable.value = mutable.value.copy(
                    evidenceReviewPolicy = page,
                    reviewQueueLoading = false
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    reviewQueueLoading = false,
                    error = failure.message ?: "Evidence review queue filter প্রয়োগ হয়নি।"
                )
            }
        }
    }

    fun loadMoreEvidenceReviewQueue() {
        if (mutable.value.reviewQueueLoading) return
        val current = mutable.value.evidenceReviewPolicy ?: return
        if (!current.reviewQueueHasMore) return
        scope.launch {
            mutable.value = mutable.value.copy(reviewQueueLoading = true, error = null)
            try {
                val next = repository.loadEvidenceReviewPolicy(
                    offset = current.reviewQueueOffset + current.reviewQueue.size,
                    limit = current.reviewQueueLimit,
                    status = current.reviewStatusFilter,
                    search = current.reviewSearch
                )
                val latest = mutable.value.evidenceReviewPolicy ?: current
                val merged = (latest.reviewQueue + next.reviewQueue).distinctBy { it.evidenceId }
                mutable.value = mutable.value.copy(
                    evidenceReviewPolicy = next.copy(reviewQueue = merged, reviewQueueOffset = 0),
                    reviewQueueLoading = false
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    reviewQueueLoading = false,
                    error = failure.message ?: "পরবর্তী evidence review page লোড হয়নি।"
                )
            }
        }
    }

    fun setEvidenceReviewPolicy(days: Int, reason: String) {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.setEvidenceReviewPolicy(days, reason)
                mutable.value = mutable.value.copy(actionBusy = false, message = "Evidence review-age policy সংরক্ষিত হয়েছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(actionBusy = false, error = failure.message ?: "Review-age policy সংরক্ষণ হয়নি।")
            }
        }
    }

    fun loadStatement(resellerId: String) {
        scope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null, message = null)
            try {
                val statement = repository.loadStatement(resellerId)
                mutable.value = mutable.value.copy(loading = false, statement = statement, message = "Read-only settlement statement তৈরি হয়েছে।")
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(loading = false, error = failure.message ?: "Statement তৈরি হয়নি।")
            }
        }
    }


    fun recordPayout(
        requestId: String,
        resellerId: String,
        amount: java.math.BigDecimal,
        method: String,
        transactionReference: String,
        note: String
    ) {
        if (mutable.value.actionBusy || mutable.value.loading) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.recordPayout(requestId, resellerId, amount, method, transactionReference, note)
                val overview = repository.load()
                mutable.value = mutable.value.copy(
                    actionBusy = false,
                    overview = overview,
                    message = "Operator-entered actual payout record সংরক্ষিত হয়েছে; কোনো payable auto-allocate হয়নি।"
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    actionBusy = false,
                    error = failure.message ?: "Reseller payout record সংরক্ষণ হয়নি।"
                )
            }
        }
    }

    fun allocatePayout(
        requestId: String,
        payoutId: String,
        payableId: String,
        amount: java.math.BigDecimal
    ) {
        if (mutable.value.actionBusy || mutable.value.loading) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.allocatePayout(requestId, payoutId, payableId, amount)
                val overview = repository.load()
                mutable.value = mutable.value.copy(
                    actionBusy = false,
                    overview = overview,
                    message = "Manual payout allocation সংরক্ষিত হয়েছে।"
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    actionBusy = false,
                    error = failure.message ?: "Payout allocation সংরক্ষণ হয়নি।"
                )
            }
        }
    }

    fun submitDispute(payableId: String?, payoutId: String?, subject: String, description: String) {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.submitDispute(payableId,payoutId,subject,description)
                mutable.value = mutable.value.copy(actionBusy = false, message = "Dispute জমা হয়েছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(actionBusy = false, error = failure.message ?: "Dispute জমা হয়নি।")
            }
        }
    }

    fun updateDispute(id: String, expectedStatus: String, newStatus: String, reason: String = "") {
        if (mutable.value.actionBusy) return
        scope.launch {
            mutable.value = mutable.value.copy(actionBusy = true, error = null, message = null)
            try {
                repository.updateDispute(id,expectedStatus,newStatus,reason)
                mutable.value = mutable.value.copy(actionBusy = false, message = "Dispute status update হয়েছে।")
                load()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(actionBusy = false, error = failure.message ?: "Dispute update হয়নি।")
            }
        }
    }
}
