package com.mmbazaar.admin.feature.resellerbusiness.orders.presentation

import com.mmbazaar.admin.feature.resellerbusiness.orders.data.SupabaseResellerOrderRepository
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrdersState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID

class ResellerOrderController(
    private val repository: SupabaseResellerOrderRepository,
    private val scope: CoroutineScope,
    private val requestJournal: ResellerOrderRequestJournal
) {
    private val mutable = MutableStateFlow(ResellerOrdersState())
    val state: StateFlow<ResellerOrdersState> = mutable
    private var request: Job? = null

    fun load() = load(mutable.value.search, mutable.value.offset)

    fun search(value: String) = load(value.trim(), 0)

    fun nextPage() {
        val current = mutable.value
        if (!current.loading && current.hasNext) load(current.search, current.offset + current.limit)
    }

    fun exportAll(onComplete: (Result<List<com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrder>>) -> Unit) {
        if (mutable.value.saving || mutable.value.loading) {
            onComplete(Result.failure(IllegalStateException("অন্য একটি অর্ডার অপারেশন চলছে।")))
            return
        }
        request?.cancel()
        request = scope.launch {
            val current = mutable.value
            mutable.value = current.copy(loading = true, error = null, message = null)
            try {
                val orders = repository.loadAll(current.search)
                mutable.value = mutable.value.copy(loading = false, message = "সম্পূর্ণ রিপোর্ট প্রস্তুত: ${orders.size}টি অর্ডার")
                onComplete(Result.success(orders))
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "সম্পূর্ণ রিসেলার রিপোর্ট তৈরি হয়নি।"
                )
                onComplete(Result.failure(failure))
            }
        }
    }

    fun recordCollection(
        orderId: String,
        amountText: String,
        paymentMethod: String,
        reference: String,
        note: String
    ) {
        if (mutable.value.saving) return
        request?.cancel()
        request = scope.launch {
            val parsedAmount = amountText.trim().toBigDecimalOrNull()
            if (parsedAmount == null || parsedAmount <= BigDecimal.ZERO) {
                mutable.value = mutable.value.copy(error = "সংগৃহীত টাকার পরিমাণ শূন্যের বেশি হতে হবে।")
                return@launch
            }
            // BigDecimal.equals is scale-sensitive (10.0 != 10.00). Canonicalize
            // numeric input so an equivalent retry keeps the original idempotency key.
            val amount = parsedAmount.stripTrailingZeros()
            val normalizedMethod = paymentMethod.trim()
            if (normalizedMethod.length !in 2..80) {
                mutable.value = mutable.value.copy(error = "পেমেন্ট পদ্ধতি লিখুন।")
                return@launch
            }

            val payload = CollectionPayload(
                amount = amount,
                paymentMethod = normalizedMethod,
                reference = reference.trim(),
                note = note.trim()
            )
            val existing = requestJournal.readCollection(orderId)?.toPending()
            if (existing?.writeSucceededAwaitingRefresh == true && existing.payload != payload) {
                mutable.value = mutable.value.copy(
                    error = "আগের কালেকশন সংরক্ষিত হতে পারে। ডুপ্লিকেট এড়াতে একই তথ্য দিয়ে রিফ্রেশ/রিট্রাই করুন।"
                )
                return@launch
            }
            val pending = existing?.takeIf { it.payload == payload }
                ?: PendingCollectionRequest(payload, UUID.randomUUID().toString())
            requestJournal.writeCollection(pending.toRecord(orderId))

            mutable.value = mutable.value.copy(saving = true, error = null, message = null)
            try {
                repository.recordCollection(
                    orderId,
                    payload.amount,
                    payload.paymentMethod,
                    payload.reference,
                    payload.note,
                    pending.requestId
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val priorOutcomeWasAmbiguous = existing?.writeSucceededAwaitingRefresh == true
                if (!failure.isDefinitiveNoWrite() || priorOutcomeWasAmbiguous) {
                    // A timeout/5xx may arrive after commit. Once ambiguous, keep the key
                    // locked even if a later retry gets a rejection; do not lose the first outcome.
                    requestJournal.writeCollection(pending.copy(writeSucceededAwaitingRefresh = true).toRecord(orderId))
                } else {
                    requestJournal.clearCollection(orderId)
                }
                mutable.value = mutable.value.copy(
                    saving = false,
                    error = if (failure.isDefinitiveNoWrite() && !priorOutcomeWasAmbiguous)
                        failure.message ?: "কালেকশন রেকর্ড হয়নি।"
                    else "কালেকশন সংরক্ষিত হয়ে থাকতে পারে। ডুপ্লিকেট এড়াতে একই তথ্য দিয়ে রিট্রাই করুন।"
                )
                return@launch
            }

            requestJournal.writeCollection(pending.copy(writeSucceededAwaitingRefresh = true).toRecord(orderId))
            val current = mutable.value
            try {
                val page = repository.load(current.search, current.limit, current.offset)
                requestJournal.clearCollection(orderId)
                mutable.value = mutable.value.copy(
                    saving = false,
                    orders = page.orders,
                    totalCount = page.totalCount,
                    message = "কাস্টমার কালেকশন রেকর্ড হয়েছে।",
                    error = null
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // Keep the exact request key: the write may have committed even though
                // the follow-up read failed, so an identical retry must not append twice.
                mutable.value = mutable.value.copy(
                    saving = false,
                    message = "কাস্টমার কালেকশন রেকর্ড হয়েছে।",
                    error = "কালেকশন সংরক্ষিত, তবে তালিকা রিফ্রেশ হয়নি: ${failure.message.orEmpty()}"
                )
            }
        }
    }

    fun reviewCollection(
        collectionEventId: String,
        decision: String,
        evidenceNote: String
    ) {
        if (mutable.value.saving) return
        request?.cancel()
        request = scope.launch {
            val payload = ReviewPayload(decision, evidenceNote.trim())
            val existing = requestJournal.readReview(collectionEventId)?.toPending()
            if (existing?.writeSucceededAwaitingRefresh == true && existing.payload != payload) {
                mutable.value = mutable.value.copy(
                    error = "আগের যাচাই সংরক্ষিত হতে পারে। ডুপ্লিকেট/বিরোধ এড়াতে একই সিদ্ধান্ত ও প্রমাণ দিয়ে রিট্রাই করুন।"
                )
                return@launch
            }
            val pending = existing?.takeIf { it.payload == payload }
                ?: PendingReviewRequest(payload, UUID.randomUUID().toString())
            requestJournal.writeReview(pending.toRecord(collectionEventId))

            mutable.value = mutable.value.copy(saving = true, error = null, message = null)
            try {
                repository.reviewCollection(
                    collectionEventId,
                    payload.decision,
                    payload.evidenceNote,
                    pending.requestId
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val priorOutcomeWasAmbiguous = existing?.writeSucceededAwaitingRefresh == true
                if (!failure.isDefinitiveNoWrite() || priorOutcomeWasAmbiguous) {
                    requestJournal.writeReview(pending.copy(writeSucceededAwaitingRefresh = true).toRecord(collectionEventId))
                } else {
                    requestJournal.clearReview(collectionEventId)
                }
                mutable.value = mutable.value.copy(
                    saving = false,
                    error = if (failure.isDefinitiveNoWrite() && !priorOutcomeWasAmbiguous)
                        failure.message ?: "কালেকশন যাচাই সংরক্ষণ হয়নি।"
                    else "যাচাই সংরক্ষিত হয়ে থাকতে পারে। ডুপ্লিকেট/বিরোধ এড়াতে একই সিদ্ধান্ত ও প্রমাণ দিয়ে রিট্রাই করুন।"
                )
                return@launch
            }

            requestJournal.writeReview(pending.copy(writeSucceededAwaitingRefresh = true).toRecord(collectionEventId))
            try {
                val current = mutable.value
                val page = repository.load(current.search, current.limit, current.offset)
                requestJournal.clearReview(collectionEventId)
                mutable.value = mutable.value.copy(
                    saving = false,
                    orders = page.orders,
                    totalCount = page.totalCount,
                    message = if (payload.decision == "reconciled")
                        "কালেকশন Reconciled হিসেবে সংরক্ষিত হয়েছে।"
                    else "কালেকশন Rejected হিসেবে সংরক্ষিত হয়েছে।",
                    error = null
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false,
                    message = if (payload.decision == "reconciled")
                        "কালেকশন Reconciled হিসেবে সংরক্ষিত হয়েছে।"
                    else "কালেকশন Rejected হিসেবে সংরক্ষিত হয়েছে।",
                    error = "যাচাই সংরক্ষিত, তবে তালিকা রিফ্রেশ হয়নি: ${failure.message.orEmpty()}"
                )
            }
        }
    }

    fun previousPage() {
        val current = mutable.value
        if (!current.loading && current.hasPrevious) load(current.search, (current.offset - current.limit).coerceAtLeast(0))
    }

    private fun load(search: String, offset: Int) {
        if (mutable.value.saving) return
        request?.cancel()
        request = scope.launch {
            val current = mutable.value
            mutable.value = current.copy(loading = true, search = search, offset = offset, error = null, message = null)
            try {
                val page = repository.load(search, current.limit, offset)
                mutable.value = mutable.value.copy(
                    loading = false,
                    orders = page.orders,
                    totalCount = page.totalCount,
                    limit = page.limit,
                    offset = page.offset
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "রিসেলার অর্ডার লোড হয়নি।"
                )
            }
        }
    }

    private fun Exception.isDefinitiveNoWrite(): Boolean {
        val statusCode = (this as? SupabaseHttpException)?.statusCode ?: return false
        // These PostgREST responses reject the request before executing the RPC.
        // Timeouts, conflicts and server errors remain ambiguous and retain the key.
        return statusCode in setOf(400, 401, 403, 404, 422)
    }
    private data class CollectionPayload(
        val amount: BigDecimal,
        val paymentMethod: String,
        val reference: String,
        val note: String
    )

    private data class PendingCollectionRequest(
        val payload: CollectionPayload,
        val requestId: String,
        val writeSucceededAwaitingRefresh: Boolean = false
    )

    private data class ReviewPayload(
        val decision: String,
        val evidenceNote: String
    )

    private data class PendingReviewRequest(
        val payload: ReviewPayload,
        val requestId: String,
        val writeSucceededAwaitingRefresh: Boolean = false
    )

    private fun CollectionRequestRecord.toPending() = PendingCollectionRequest(
        payload = CollectionPayload(
            amount = BigDecimal(amount),
            paymentMethod = paymentMethod,
            reference = reference,
            note = note
        ),
        requestId = requestId,
        writeSucceededAwaitingRefresh = writeSucceededAwaitingRefresh
    )

    private fun PendingCollectionRequest.toRecord(orderId: String) = CollectionRequestRecord(
        orderId = orderId,
        amount = payload.amount.toPlainString(),
        paymentMethod = payload.paymentMethod,
        reference = payload.reference,
        note = payload.note,
        requestId = requestId,
        writeSucceededAwaitingRefresh = writeSucceededAwaitingRefresh
    )

    private fun ReviewRequestRecord.toPending() = PendingReviewRequest(
        payload = ReviewPayload(decision, evidenceNote),
        requestId = requestId,
        writeSucceededAwaitingRefresh = writeSucceededAwaitingRefresh
    )

    private fun PendingReviewRequest.toRecord(collectionEventId: String) = ReviewRequestRecord(
        collectionEventId = collectionEventId,
        decision = payload.decision,
        evidenceNote = payload.evidenceNote,
        requestId = requestId,
        writeSucceededAwaitingRefresh = writeSucceededAwaitingRefresh
    )
}
