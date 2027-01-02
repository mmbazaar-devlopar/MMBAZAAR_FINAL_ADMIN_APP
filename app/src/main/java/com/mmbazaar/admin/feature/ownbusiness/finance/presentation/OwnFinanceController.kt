package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCourierClaimReconciliation
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSupplierPayable
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSupplierPayablePaymentRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSupplierPayableOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpenseOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseLifecycleRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseLifecycleDetail
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseJournalOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCashDrawerOverview
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnLegacyPaymentChannelRecord
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementOverview
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementReversalRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementReversalAllocationRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementAllocationRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImport
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportRetryStore
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.PendingOwnStatementImportRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportSummary
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementExportSummary
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementCollisionGroup
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidence
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidenceRetentionPolicy
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDispute
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeQueueItem
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeQueuePage
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeWorkflowSnapshot
import com.mmbazaar.admin.feature.ownbusiness.finance.data.OwnStatementCsvParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.io.IOException

data class OwnFinanceState(
    val loading: Boolean = false, val saving: Boolean = false,
    val expenses: List<OwnExpense> = emptyList(),
    val expenseLifecycleLoadingId: String? = null,
    val expenseLifecycleSavingId: String? = null,
    val expenseLifecycleDetail: OwnExpenseLifecycleDetail? = null,
    val expenseLifecycleError: String? = null,
    val expenseLifecycleNotice: String? = null,
    val expenseJournalOutcomeUnknown: Boolean = false,
    val courierClaimReconciliationLoading: Boolean = false,
    val courierClaimReconciliation: OwnCourierClaimReconciliation? = null,
    val courierClaimReconciliationError: String? = null,
    val supplierPayables: List<OwnSupplierPayable> = emptyList(),
    val supplierPayablesLoading: Boolean = false,
    val supplierPayablesError: String? = null,
    val supplierPayableDetail: OwnSupplierPayable? = null,
    val supplierPayablePaymentSaving: Boolean = false,
    val supplierPayablePaymentError: String? = null,
    val supplierPayablePaymentOutcomeUnknown: Boolean = false,
    val collections: List<OwnCustomerCollection> = emptyList(),
    val collectionsLoading: Boolean = false, val collectionsSaving: Boolean = false,
    val collectionOutcomeUnknown: Boolean = false, val collectionsError: String? = null,
    val collectionsHasMore: Boolean = true,
    val deliveryExpenses: List<OwnDeliveryExpense> = emptyList(),
    val deliveryExpensesLoading: Boolean = false,
    val deliveryExpensesSaving: Boolean = false,
    val deliveryExpensesHasMore: Boolean = true,
    val deliveryExpenseOutcomeUnknown: Boolean = false,
    val deliveryExpensesError: String? = null,
    val cashDrawerLoading: Boolean = false,
    val cashDrawerSaving: Boolean = false,
    val cashDrawerOverview: OwnCashDrawerOverview? = null,
    val cashDrawerError: String? = null,
    val cashDrawerNotice: String? = null,
    val legacyPaymentChannelLoading: Boolean = false,
    val legacyPaymentChannelSavingId: String? = null,
    val legacyPaymentChannelRecords: List<OwnLegacyPaymentChannelRecord> = emptyList(),
    val legacyPaymentChannelError: String? = null,
    val settlementsLoading: Boolean = false,
    val settlementsSaving: Boolean = false,
    val settlementOverview: OwnCollectionSettlementOverview? = null,
    val settlementsError: String? = null,
    val settlementsNotice: String? = null,
    val settlementRetryRequest: OwnCollectionSettlementRequest? = null,
    val settlementReversalSavingId: String? = null,
    val settlementReversalError: String? = null,
    val settlementReversalNotice: String? = null,
    val settlementReversalRetryRequest: OwnCollectionSettlementReversalRequest? = null,
    val statementImportLoading: Boolean = false,
    val statementImport: OwnStatementImport? = null,
    val statementImportError: String? = null,
    val statementImportNotice: String? = null,
    val statementImportRetryAvailable: Boolean = false,
    val statementHistoryLoading: Boolean = false,
    val statementHistoryQuery: String = "",
    val statementHistory: List<OwnStatementImportSummary> = emptyList(),
    val statementHistoryHasMore: Boolean = false,
    val statementHistoryError: String? = null,
    val statementExportLoading: Boolean = false,
    val statementExportSaving: Boolean = false,
    val statementExportDownloadId: String? = null,
    val statementExportImportId: String? = null,
    val statementExports: List<OwnStatementExportSummary> = emptyList(),
    val statementExportHasMore: Boolean = false,
    val statementExportError: String? = null,
    val statementExportNotice: String? = null,
    val statementCollisionLoading: Boolean = false,
    val statementCollisionSaving: Boolean = false,
    val statementCollisionGroup: OwnStatementCollisionGroup? = null,
    val statementCollisionError: String? = null,
    val statementCollisionRetryRequestId: String? = null,
    val statementCollisionRetryFingerprint: String? = null,
    val statementEvidenceLoading: Boolean = false,
    val statementEvidenceUploading: Boolean = false,
    val statementEvidenceSaving: Boolean = false,
    val statementEvidence: List<OwnStatementEvidence> = emptyList(),
    val statementEvidenceError: String? = null,
    val statementEvidenceRetentionLoading: Boolean = false,
    val statementEvidenceRetentionSaving: Boolean = false,
    val statementEvidenceRetentionPolicy: OwnStatementEvidenceRetentionPolicy? = null,
    val statementEvidenceRetentionError: String? = null,
    val statementDisputesLoading: Boolean = false,
    val statementDisputesSaving: Boolean = false,
    val statementDisputes: List<OwnStatementDispute> = emptyList(),
    val statementDisputesImportId: String = "",
    val statementDisputesError: String? = null,
    val statementDisputeQueueLoading: Boolean = false,
    val statementDisputeQueueQuery: String = "",
    val statementDisputeQueueStatus: String = "all",
    val statementDisputeQueueType: String = "all",
    val statementDisputeQueuePriority: String = "all",
    val statementDisputeQueueSlaFilter: String = "all",
    val statementDisputeQueueRows: List<OwnStatementDisputeQueueItem> = emptyList(),
    val statementDisputeQueueTotalCount: Int = 0,
    val statementDisputeQueueHasMore: Boolean = false,
    val statementDisputeQueueError: String? = null,
    val statementDisputeWorkflowLoadingId: String? = null,
    val statementDisputeWorkflowSavingId: String? = null,
    val statementDisputeWorkflows: Map<String, OwnStatementDisputeWorkflowSnapshot> = emptyMap(),
    val statementDisputeWorkflowErrors: Map<String, String> = emptyMap(),
    val cashMovementSaving: Boolean = false,
    val cashMovementError: String? = null,
    val cashMovementRetryRequestId: String? = null,
    val cashMovementRetryFingerprint: String? = null,
    val query: String = "", val collectionQuery: String = "", val error: String? = null, val notice: String? = null,
    val hasMore: Boolean = true
) {
    val loadedExpenseTotal get() = expenses.fold(BigDecimal.ZERO) { t, e -> t.add(e.amount) }
    val visibleExpenseTotal get() = visibleExpenses.fold(BigDecimal.ZERO) { t, e -> t.add(e.amount) }
    val recentCollectionTotal get() = collections.fold(BigDecimal.ZERO) { t, c -> t.add(c.amount) }
    val visibleExpenses get() = expenses.filter { query.isBlank() || it.title.contains(query.trim(), true) || it.by.contains(query.trim(), true) }
    val visibleCollections get() = collections.filter { row -> collectionQuery.isBlank() || row.orderId.contains(collectionQuery.trim(), true) || row.method.contains(collectionQuery.trim(), true) || row.transactionRef.contains(collectionQuery.trim(), true) || row.note.contains(collectionQuery.trim(), true) }
}

class OwnFinanceController(
    private val repository: OwnExpenseRepository,
    private val scope: CoroutineScope,
    private val statementImportRetryStore: OwnStatementImportRetryStore
) {
    private val mutable = MutableStateFlow(OwnFinanceState())
    val state: StateFlow<OwnFinanceState> = mutable.asStateFlow()
    private var pendingStatementImport = statementImportRetryStore.loadPending()
    init {
        mutable.value = mutable.value.copy(statementImportRetryAvailable = pendingStatementImport != null)
    }
    private var nextCursor: OwnExpenseCursor? = null
    private var nextCollectionOffset = 0
    private var nextDeliveryExpenseOffset = 0
    private var nextStatementHistoryOffset = 0
    private var nextStatementExportOffset = 0
    private var statementExportRequestGeneration = 0L
    private var nextStatementDisputeQueueOffset = 0
    private val pageSize = 50
    private data class PendingCollection(val requestId: String, val orderId: String, val amount: BigDecimal, val method: String, val paymentChannel: String, val reference: String, val note: String)
    private var pendingCollection: PendingCollection? = null
    private var pendingSupplierPayablePayment: OwnSupplierPayablePaymentRequest? = null

    fun load(refresh: Boolean = true) {
        val current = mutable.value
        if (current.loading || current.saving || current.collectionsSaving || current.deliveryExpensesSaving) return
        if (refresh) nextCursor = null
        mutable.value = current.copy(loading = true, error = null, notice = null, expenses = if (refresh) emptyList() else current.expenses)
        if (refresh) {
            nextCollectionOffset = 0
            loadCustomerCollections(refresh = true)
            loadDeliveryExpenses(refresh = true)
            loadCashDrawer()
            loadCollectionSettlements()
            loadSupplierPayables(refresh = true)
            loadCourierClaimReconciliation()
        }
        scope.launch {
            try {
                val page = repository.fetchExpensesPage(if (refresh) null else nextCursor, pageSize)
                nextCursor = page.lastOrNull()?.let { OwnExpenseCursor(it.createdAt, it.id) }
                mutable.value = mutable.value.copy(loading = false, expenses = if (refresh) page else mutable.value.expenses + page, hasMore = page.size == pageSize)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false); throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(loading = false, error = failure.message ?: "খরচের তালিকা লোড করা যায়নি।")
            }
        }
    }

    private fun loadCustomerCollections(refresh: Boolean) {
        if (mutable.value.collectionsLoading || (!refresh && !mutable.value.collectionsHasMore)) return
        val offset = if (refresh) 0 else nextCollectionOffset
        mutable.value = mutable.value.copy(collectionsLoading = true, collectionsError = null)
        scope.launch {
            try {
                val rows = repository.fetchCustomerCollections(offset, pageSize)
                nextCollectionOffset = offset + rows.size
                mutable.value = mutable.value.copy(
                    collections = if (refresh) rows else mutable.value.collections + rows,
                    collectionsLoading = false,
                    collectionsError = null,
                    collectionOutcomeUnknown = if (pendingCollection == null) false else mutable.value.collectionOutcomeUnknown,
                    collectionsHasMore = rows.size == pageSize
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(collectionsLoading = false); throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(collectionsLoading = false, collectionsError = failure.message ?: "গ্রাহক পেমেন্টের হিসাব লোড করা যায়নি।")
            }
        }
    }

    fun loadMoreCollections() { loadCustomerCollections(refresh = false) }

    fun loadCourierClaimReconciliation() {
        if (mutable.value.courierClaimReconciliationLoading) return
        mutable.value = mutable.value.copy(courierClaimReconciliationLoading = true, courierClaimReconciliationError = null)
        scope.launch {
            try {
                val summary = repository.fetchCourierClaimReconciliation()
                mutable.value = mutable.value.copy(courierClaimReconciliationLoading = false, courierClaimReconciliation = summary, courierClaimReconciliationError = null)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(courierClaimReconciliationLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(courierClaimReconciliationLoading = false,
                    courierClaimReconciliationError = failure.message ?: "Courier claim reconciliation could not be loaded.")
            }
        }
    }

    private fun loadSupplierPayables(refresh: Boolean) {
        if (mutable.value.supplierPayablesLoading) return
        mutable.value = mutable.value.copy(
            supplierPayablesLoading = true,
            supplierPayablesError = null,
            supplierPayables = if (refresh) emptyList() else mutable.value.supplierPayables
        )
        scope.launch {
            try {
                val rows = repository.fetchSupplierPayables(offset = 0, limit = pageSize)
                mutable.value = mutable.value.copy(
                    supplierPayables = rows,
                    supplierPayablesLoading = false,
                    supplierPayablesError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(supplierPayablesLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                val denied = failure is com.mmbazaar.admin.core.auth.SupabaseHttpException &&
                    failure.statusCode in 401..403
                mutable.value = mutable.value.copy(
                    supplierPayablesLoading = false,
                    supplierPayablesError = if (denied) "Supplier payable ledger দেখতে Finance permission প্রয়োজন।"
                        else failure.message ?: "Supplier payable ledger লোড হয়নি।"
                )
            }
        }
    }

    fun loadSupplierPayableDetail(id: String) {
        scope.launch {
            try {
                val detail = repository.fetchSupplierPayableDetail(id)
                mutable.value = mutable.value.copy(supplierPayableDetail = detail, supplierPayablePaymentError = null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    supplierPayablePaymentError = failure.message ?: "Payable detail লোড হয়নি।"
                )
            }
        }
    }

    fun recordSupplierPayablePayment(
        payableId: String, amountText: String, channel: String, reference: String, reason: String
    ) {
        if (mutable.value.supplierPayablePaymentSaving || pendingSupplierPayablePayment != null) return
        val amount = runCatching { BigDecimal(amountText.trim()) }.getOrNull()
        if (amount == null || amount <= BigDecimal.ZERO || amount.scale() > 2) {
            mutable.value = mutable.value.copy(supplierPayablePaymentError = "সঠিক positive payment amount লিখুন।")
            return
        }
        if (channel !in setOf("cash", "bank", "mobile_wallet", "card", "other")) {
            mutable.value = mutable.value.copy(supplierPayablePaymentError = "Payment channel নির্বাচন করুন।")
            return
        }
        if (channel in setOf("bank", "mobile_wallet", "card") && reference.isBlank()) {
            mutable.value = mutable.value.copy(supplierPayablePaymentError = "এই payment channel-এর transaction reference আবশ্যক।")
            return
        }
        val request = OwnSupplierPayablePaymentRequest(
            requestId = java.util.UUID.randomUUID().toString(), payableId = payableId,
            amount = amount, paymentChannel = channel, externalReference = reference.trim(),
            reason = reason.trim()
        )
        submitSupplierPayablePayment(request)
    }

    fun retrySupplierPayablePayment() {
        pendingSupplierPayablePayment?.let(::submitSupplierPayablePayment)
    }

    private fun submitSupplierPayablePayment(request: OwnSupplierPayablePaymentRequest) {
        if (mutable.value.supplierPayablePaymentSaving) return
        mutable.value = mutable.value.copy(
            supplierPayablePaymentSaving = true,
            supplierPayablePaymentError = null,
            supplierPayablePaymentOutcomeUnknown = false
        )
        scope.launch {
            try {
                repository.recordSupplierPayablePayment(request)
                pendingSupplierPayablePayment = null
                mutable.value = mutable.value.copy(
                    supplierPayablePaymentSaving = false,
                    supplierPayablePaymentError = null,
                    supplierPayablePaymentOutcomeUnknown = false,
                    notice = "Supplier payment event ledger-এ সংরক্ষিত হয়েছে।"
                )
                loadSupplierPayables(refresh = true)
                loadSupplierPayableDetail(request.payableId)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(supplierPayablePaymentSaving = false)
                throw cancelled
            } catch (unknown: OwnSupplierPayableOutcomeUnknownException) {
                pendingSupplierPayablePayment = request
                mutable.value = mutable.value.copy(
                    supplierPayablePaymentSaving = false,
                    supplierPayablePaymentOutcomeUnknown = true,
                    supplierPayablePaymentError = "Payment result নিশ্চিত নয়। একই request ID দিয়ে reconciliation/retry করুন।"
                )
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    supplierPayablePaymentSaving = false,
                    supplierPayablePaymentError = failure.message ?: "Supplier payment event সংরক্ষণ হয়নি।"
                )
            }
        }
    }

    private fun loadDeliveryExpenses(refresh: Boolean) {
        val current = mutable.value
        if (current.deliveryExpensesLoading) return
        if (!refresh && !current.deliveryExpensesHasMore) return
        val offset = if (refresh) 0 else nextDeliveryExpenseOffset
        mutable.value = current.copy(
            deliveryExpensesLoading = true, deliveryExpensesError = null,
            deliveryExpenses = if (refresh) emptyList() else current.deliveryExpenses
        )
        scope.launch {
            try {
                val rows = repository.fetchDeliveryExpenses(offset, pageSize)
                nextDeliveryExpenseOffset = offset + rows.size
                mutable.value = mutable.value.copy(
                    deliveryExpenses = if (refresh) rows else mutable.value.deliveryExpenses + rows,
                    deliveryExpensesLoading = false,
                    deliveryExpensesHasMore = rows.size == pageSize,
                    deliveryExpenseOutcomeUnknown = if (refresh) false else mutable.value.deliveryExpenseOutcomeUnknown,
                    deliveryExpensesError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(deliveryExpensesLoading = false); throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    deliveryExpensesLoading = false,
                    deliveryExpensesError = failure.message ?: "ডেলিভারি খরচের হিসাব লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadMoreDeliveryExpenses() = loadDeliveryExpenses(refresh = false)

    fun recordDeliveryExpense(orderId: String, amountText: String, provider: String, trackingRef: String, note: String) {
        val current = mutable.value
        if (current.deliveryExpensesSaving || current.deliveryExpensesLoading || current.deliveryExpenseOutcomeUnknown) return
        val amount = runCatching { BigDecimal(amountText.trim()) }.getOrNull()
        if (orderId.isBlank() || amount == null || amount <= BigDecimal.ZERO || amount.scale() > 2) {
            mutable.value = current.copy(deliveryExpensesError = "Own order ID ও সঠিক ডেলিভারি খরচ লিখুন।"); return
        }
        mutable.value = current.copy(deliveryExpensesSaving = true, deliveryExpensesError = null, notice = null)
        scope.launch {
            try {
                repository.recordDeliveryExpense(orderId, amount, provider, trackingRef, note)
                mutable.value = mutable.value.copy(
                    deliveryExpensesSaving = false,
                    notice = "প্রকৃত Own delivery expense সংরক্ষিত হয়েছে। এটি customer delivery charge নয়।"
                )
                loadDeliveryExpenses(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(
                    deliveryExpensesSaving = false, deliveryExpenseOutcomeUnknown = true,
                    deliveryExpensesError = "ডেলিভারি খরচ সংরক্ষিত হয়েছে কি না নিশ্চিত নয়। Ledger রিফ্রেশ করে যাচাই করুন।"
                )
                throw cancelled
            } catch (failure: Exception) {
                val unknown = failure is OwnDeliveryExpenseOutcomeUnknownException || failure is IOException
                mutable.value = mutable.value.copy(
                    deliveryExpensesSaving = false, deliveryExpenseOutcomeUnknown = unknown,
                    deliveryExpensesError = if (unknown) "ডেলিভারি খরচ সংরক্ষিত হয়েছে কি না নিশ্চিত নয়। আবার জমা দেওয়ার আগে Ledger রিফ্রেশ করুন." else failure.message ?: "ডেলিভারি খরচ সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }



    fun recordCustomerCollection(
        orderId: String,
        amountText: String,
        method: String,
        paymentChannel: String,
        transactionRef: String,
        note: String
    ) {
        val current = mutable.value
        if (current.collectionsSaving || current.collectionsLoading || current.collectionOutcomeUnknown) return
        val amount = runCatching { BigDecimal(amountText.trim()) }.getOrNull()
        if (orderId.isBlank() || amount == null || amount <= BigDecimal.ZERO ||
            amount.scale() > 2 || method.isBlank() || paymentChannel !in setOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other")) {
            mutable.value = current.copy(collectionsError = "অর্ডার আইডি, পেমেন্টের মাধ্যম ও সঠিক সংগ্রহের পরিমাণ লিখুন।")
            return
        }
        pendingCollection = PendingCollection(
            java.util.UUID.randomUUID().toString(), orderId.trim(), amount,
            method.trim(), paymentChannel, transactionRef.trim(), note.trim()
        )
        submitCustomerCollection()
    }

    fun retryCustomerCollection() {
        if (mutable.value.collectionOutcomeUnknown && !mutable.value.collectionsSaving && pendingCollection != null) {
            submitCustomerCollection()
        }
    }

    private fun submitCustomerCollection() {
        val pending = pendingCollection ?: return
        mutable.value = mutable.value.copy(collectionsSaving = true, collectionsError = null, notice = null)
        scope.launch {
            try {
                repository.recordCustomerCollection(
                    pending.requestId, pending.orderId, pending.amount, pending.method,
                    pending.paymentChannel, pending.reference, pending.note
                )
                pendingCollection = null
                mutable.value = mutable.value.copy(
                    collectionsSaving = false, collectionOutcomeUnknown = false,
                    notice = "গ্রাহকের পেমেন্ট সংগ্রহ সংরক্ষিত হয়েছে। এটি নিজে থেকে order status বা revenue পরিবর্তন করে না."
                )
                loadCustomerCollections(refresh = true)
                loadCashDrawer()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(
                    collectionsSaving = false, collectionOutcomeUnknown = true,
                    collectionsError = "সংগ্রহের ফলাফল নিশ্চিত নয়। একই অনুরোধ নিরাপদে আবার পাঠাতে নিচের Retry ব্যবহার করুন।"
                )
                throw cancelled
            } catch (failure: Exception) {
                val unknown = failure is OwnCollectionOutcomeUnknownException || failure is IOException
                if (!unknown) pendingCollection = null
                mutable.value = mutable.value.copy(
                    collectionsSaving = false, collectionOutcomeUnknown = unknown,
                    collectionsError = if (unknown) {
                        "সংগ্রহ সংরক্ষিত হয়েছে কি না নিশ্চিত নয়। একই Request ID দিয়ে Retry করলে duplicate receipt হবে না।"
                    } else {
                        failure.message ?: "গ্রাহকের পেমেন্ট সংগ্রহ সংরক্ষণ করা যায়নি।"
                    }
                )
            }
        }
    }

    fun loadCollectionSettlements() {
        if (mutable.value.settlementsLoading || mutable.value.settlementsSaving) return
        mutable.value = mutable.value.copy(settlementsLoading = true, settlementsError = null)
        scope.launch {
            try {
                val overview = repository.fetchCollectionSettlements()
                mutable.value = mutable.value.copy(
                    settlementsLoading = false,
                    settlementOverview = overview,
                    settlementsError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(settlementsLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    settlementsLoading = false,
                    settlementsError = failure.message ?: "Settlement reconciliation লোড করা যায়নি।"
                )
            }
        }
    }

    fun recordCollectionSettlement(
        settlementType: String,
        provider: String,
        batchReference: String,
        feeAmountText: String,
        actualReceivedText: String,
        reason: String,
        items: List<OwnSettlementAllocationRequest>
    ) {
        val current = mutable.value
        if (current.settlementsSaving || items.isEmpty()) return
        val fee = runCatching { BigDecimal(feeAmountText.trim()) }.getOrNull()
        val actual = runCatching { BigDecimal(actualReceivedText.trim()) }.getOrNull()
        if (settlementType !in setOf("cod_courier", "bank", "mobile_wallet") ||
            provider.isBlank() || batchReference.isBlank() ||
            fee == null || fee < BigDecimal.ZERO || fee.scale() > 2 ||
            actual == null || actual <= BigDecimal.ZERO || actual.scale() > 2 ||
            reason.isBlank()
        ) {
            mutable.value = current.copy(settlementsError = "Settlement type, provider, batch reference, fee, actual received amount ও reason সঠিকভাবে দিন।")
            return
        }
        val previous = current.settlementRetryRequest
        val matches = previous != null &&
            previous.settlementType == settlementType &&
            previous.provider == provider.trim() &&
            previous.batchReference == batchReference.trim() &&
            previous.feeAmount == fee &&
            previous.actualReceivedAmount == actual &&
            previous.reason == reason.trim() &&
            previous.items == items
        val request = if (matches) requireNotNull(previous) else OwnCollectionSettlementRequest(
            requestId = java.util.UUID.randomUUID().toString(),
            settlementType = settlementType,
            provider = provider.trim(),
            batchReference = batchReference.trim(),
            feeAmount = fee,
            actualReceivedAmount = actual,
            reason = reason.trim(),
            items = items
        )
        mutable.value = current.copy(
            settlementsSaving = true,
            settlementsError = null,
            settlementsNotice = null,
            settlementRetryRequest = request
        )
        scope.launch {
            try {
                val overview = repository.recordCollectionSettlement(request)
                mutable.value = mutable.value.copy(
                    settlementsSaving = false,
                    settlementOverview = overview,
                    settlementsError = null,
                    settlementsNotice = "Actual settlement batch ও variance সংরক্ষিত হয়েছে।",
                    settlementRetryRequest = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(settlementsSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                val overview = runCatching { repository.fetchCollectionSettlements() }.getOrNull()
                mutable.value = mutable.value.copy(
                    settlementsSaving = false,
                    settlementOverview = overview ?: mutable.value.settlementOverview,
                    settlementsError = failure.message ?: "Settlement সংরক্ষণ হয়নি। একই তথ্য দিয়ে retry করুন।"
                )
            }
        }
    }

    fun reverseCollectionSettlement(
        settlementId: String,
        reversalReference: String,
        reason: String,
        items: List<OwnSettlementReversalAllocationRequest>
    ) {
        val current = mutable.value
        val cleanReference = reversalReference.trim()
        val cleanReason = reason.trim()
        if (settlementId.isBlank() || cleanReference.length !in 1..200 ||
            cleanReason.length !in 3..2000 || items.isEmpty() || items.size > 100 ||
            items.any { it.settlementItemId.isBlank() || it.reversedAmount <= BigDecimal.ZERO || it.reversedAmount.scale() > 2 } ||
            items.map { it.settlementItemId }.distinct().size != items.size ||
            current.settlementReversalSavingId != null
        ) {
            mutable.value = current.copy(settlementReversalError = "Reversal reference, reason ও প্রতিটি allocation-এর সঠিক reversal amount দিন।")
            return
        }
        val previous = current.settlementReversalRetryRequest
        val matches = previous != null && previous.settlementId == settlementId &&
            previous.reversalReference == cleanReference && previous.reason == cleanReason && previous.items == items
        val request = if (matches) requireNotNull(previous) else OwnCollectionSettlementReversalRequest(
            requestId = java.util.UUID.randomUUID().toString(),
            settlementId = settlementId,
            reversalReference = cleanReference,
            reason = cleanReason,
            items = items
        )
        mutable.value = current.copy(
            settlementReversalSavingId = settlementId,
            settlementReversalError = null,
            settlementReversalNotice = null,
            settlementReversalRetryRequest = request
        )
        scope.launch {
            try {
                val overview = repository.reverseCollectionSettlement(request)
                mutable.value = mutable.value.copy(
                    settlementReversalSavingId = null,
                    settlementOverview = overview,
                    settlementReversalError = null,
                    settlementReversalNotice = "Settlement reversal event ও exact allocation correction সংরক্ষিত হয়েছে।",
                    settlementReversalRetryRequest = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(settlementReversalSavingId = null)
                throw cancelled
            } catch (failure: Exception) {
                val overview = runCatching { repository.fetchCollectionSettlements() }.getOrNull()
                mutable.value = mutable.value.copy(
                    settlementReversalSavingId = null,
                    settlementOverview = overview ?: mutable.value.settlementOverview,
                    settlementReversalError = failure.message ?: "Settlement reversal সংরক্ষণ করা যায়নি। একই তথ্য দিয়ে retry করুন।"
                )
            }
        }
    }

    fun loadCashDrawer() {
        if (mutable.value.cashDrawerLoading || mutable.value.cashDrawerSaving) return
        mutable.value = mutable.value.copy(cashDrawerLoading = true, cashDrawerError = null)
        scope.launch {
            try {
                val overview = repository.fetchCashDrawerOverview()
                mutable.value = mutable.value.copy(
                    cashDrawerLoading = false,
                    cashDrawerOverview = overview,
                    cashDrawerError = null
                )
                loadLegacyPaymentChannelQueue()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(cashDrawerLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    cashDrawerLoading = false,
                    cashDrawerError = failure.message ?: "Cash drawer status লোড করা যায়নি।"
                )
            }
        }
    }

    fun openCashDrawer(businessDate: String, openingFloatText: String, note: String) {
        val current = mutable.value
        if (current.cashDrawerSaving || current.cashDrawerLoading) return
        val amount = runCatching { BigDecimal(openingFloatText.trim()) }.getOrNull()
        if (amount == null || amount < BigDecimal.ZERO || amount.scale() > 2 ||
            !businessDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
        ) {
            mutable.value = current.copy(cashDrawerError = "সঠিক business date ও opening float লিখুন।")
            return
        }
        mutable.value = current.copy(cashDrawerSaving = true, cashDrawerError = null, cashDrawerNotice = null)
        scope.launch {
            try {
                repository.openCashDrawer("main", businessDate, amount, note)
                val overview = repository.fetchCashDrawerOverview()
                mutable.value = mutable.value.copy(
                    cashDrawerSaving = false,
                    cashDrawerOverview = overview,
                    cashDrawerNotice = "Own physical cash drawer খোলা হয়েছে।",
                    cashDrawerError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(cashDrawerSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                val overview = runCatching { repository.fetchCashDrawerOverview() }.getOrNull()
                mutable.value = mutable.value.copy(
                    cashDrawerSaving = false,
                    cashDrawerOverview = overview ?: mutable.value.cashDrawerOverview,
                    cashDrawerError = failure.message ?: "Cash drawer খোলা যায়নি।"
                )
            }
        }
    }

    fun recordCashMovement(eventType: String, amountText: String, reason: String) {
        val current = mutable.value
        val session = current.cashDrawerOverview?.activeSession ?: return
        if (current.cashMovementSaving || session.status != "open" || session.closeStatus == "pending") return
        val amount = runCatching { BigDecimal(amountText.trim()) }.getOrNull()
        val cleanReason = reason.trim()
        if (eventType !in setOf("cash_in", "cash_out") ||
            amount == null || amount <= BigDecimal.ZERO || amount.scale() > 2 ||
            cleanReason.isBlank()
        ) {
            mutable.value = current.copy(cashMovementError = "Positive amount ও movement reason আবশ্যক।")
            return
        }
        val fingerprint = "${session.sessionId}|$eventType|${amount.toPlainString()}|$cleanReason"
        val requestId = if (current.cashMovementRetryFingerprint == fingerprint) {
            current.cashMovementRetryRequestId ?: java.util.UUID.randomUUID().toString()
        } else java.util.UUID.randomUUID().toString()
        mutable.value = current.copy(
            cashMovementSaving = true,
            cashMovementError = null,
            cashMovementRetryFingerprint = fingerprint,
            cashMovementRetryRequestId = requestId
        )
        scope.launch {
            try {
                repository.recordCashMovement(requestId, session.sessionId, eventType, amount, cleanReason)
                val overview = repository.fetchCashDrawerOverview()
                mutable.value = mutable.value.copy(
                    cashMovementSaving = false,
                    cashMovementError = null,
                    cashMovementRetryFingerprint = null,
                    cashMovementRetryRequestId = null,
                    cashDrawerOverview = overview,
                    cashDrawerNotice = if (eventType == "cash_in") "Cash-in movement সংরক্ষিত হয়েছে。" else "Cash-out movement সংরক্ষিত হয়েছে।"
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(cashMovementSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                val overview = runCatching { repository.fetchCashDrawerOverview() }.getOrNull()
                mutable.value = mutable.value.copy(
                    cashMovementSaving = false,
                    cashMovementError = failure.message ?: "Cash movement সংরক্ষণ হয়নি। একই তথ্য দিয়ে retry করুন।",
                    cashDrawerOverview = overview ?: mutable.value.cashDrawerOverview
                )
            }
        }
    }

    fun closeCashDrawer(countedCashText: String, varianceReason: String) {
        val current = mutable.value
        val session = current.cashDrawerOverview?.activeSession ?: return
        if (current.cashDrawerSaving || session.status != "open" || session.closeStatus == "pending") return
        val counted = runCatching { BigDecimal(countedCashText.trim()) }.getOrNull()
        if (counted == null || counted < BigDecimal.ZERO || counted.scale() > 2) {
            mutable.value = current.copy(cashDrawerError = "সঠিক counted cash amount লিখুন।")
            return
        }
        mutable.value = current.copy(cashDrawerSaving = true, cashDrawerError = null, cashDrawerNotice = null)
        scope.launch {
            try {
                val closeResult = repository.closeCashDrawer(session.sessionId, counted, varianceReason)
                val overview = repository.fetchCashDrawerOverview()
                mutable.value = mutable.value.copy(
                    cashDrawerSaving = false,
                    cashDrawerOverview = overview,
                    cashDrawerNotice = if (closeResult.closeStatus == "pending") {
                        "Non-zero cash variance independent finance approval-এর অপেক্ষায়। Cash collection ও movement সাময়িকভাবে বন্ধ।"
                    } else {
                        "Cash drawer zero-variance close সম্পন্ন হয়েছে।"
                    },
                    cashDrawerError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(cashDrawerSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                val overview = runCatching { repository.fetchCashDrawerOverview() }.getOrNull()
                mutable.value = mutable.value.copy(
                    cashDrawerSaving = false,
                    cashDrawerOverview = overview ?: mutable.value.cashDrawerOverview,
                    cashDrawerError = failure.message ?: "Cash drawer close করা যায়নি।"
                )
            }
        }
    }


    fun loadLegacyPaymentChannelQueue() {
        val current = mutable.value
        if (current.legacyPaymentChannelLoading) return
        mutable.value = current.copy(legacyPaymentChannelLoading = true, legacyPaymentChannelError = null)
        scope.launch {
            try {
                val records = repository.fetchLegacyPaymentChannelQueue()
                mutable.value = mutable.value.copy(
                    legacyPaymentChannelLoading = false,
                    legacyPaymentChannelRecords = records,
                    legacyPaymentChannelError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(legacyPaymentChannelLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    legacyPaymentChannelLoading = false,
                    legacyPaymentChannelError = failure.message ?: "Legacy payment-channel queue could not be loaded."
                )
            }
        }
    }

    fun classifyLegacyPaymentChannel(
        record: OwnLegacyPaymentChannelRecord,
        paymentChannel: String,
        reason: String,
        reverse: Boolean
    ) {
        val current = mutable.value
        if (current.legacyPaymentChannelSavingId != null || !record.canChange) return
        if (reason.trim().length !in 3..1000) {
            mutable.value = current.copy(legacyPaymentChannelError = "Classification reason must be 3–1,000 characters.")
            return
        }
        mutable.value = current.copy(
            legacyPaymentChannelSavingId = record.recordId,
            legacyPaymentChannelError = null
        )
        scope.launch {
            try {
                val records = repository.classifyLegacyPaymentChannel(
                    record.recordType, record.recordId, paymentChannel, reason, reverse
                )
                val overview = repository.fetchCashDrawerOverview()
                mutable.value = mutable.value.copy(
                    legacyPaymentChannelSavingId = null,
                    legacyPaymentChannelRecords = records,
                    cashDrawerOverview = overview,
                    legacyPaymentChannelError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(legacyPaymentChannelSavingId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    legacyPaymentChannelSavingId = null,
                    legacyPaymentChannelError = failure.message ?: "Legacy payment-channel classification failed."
                )
            }
        }
    }

    fun decideCashDrawerClose(
        decision: String,
        reason: String
    ) {
        val current = mutable.value
        val session = current.cashDrawerOverview?.activeSession ?: return
        if (current.cashDrawerSaving || session.status != "open" || session.closeStatus != "pending") return
        if (decision !in setOf("approved", "rejected") || reason.trim().length !in 3..1000) {
            mutable.value = current.copy(cashDrawerError = "Variance decision reason 3–1000 characters হতে হবে।")
            return
        }
        mutable.value = current.copy(cashDrawerSaving = true, cashDrawerError = null, cashDrawerNotice = null)
        scope.launch {
            try {
                repository.decideCashDrawerClose(session.sessionId, session.version, decision, reason.trim())
                val overview = repository.fetchCashDrawerOverview()
                mutable.value = mutable.value.copy(
                    cashDrawerSaving = false,
                    cashDrawerOverview = overview,
                    cashDrawerNotice = if (decision == "approved") {
                        "Cash variance independently approved; drawer closed."
                    } else {
                        "Cash variance rejected. Drawer reopened for recount and resubmission."
                    },
                    cashDrawerError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(cashDrawerSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                val overview = runCatching { repository.fetchCashDrawerOverview() }.getOrNull()
                mutable.value = mutable.value.copy(
                    cashDrawerSaving = false,
                    cashDrawerOverview = overview ?: mutable.value.cashDrawerOverview,
                    cashDrawerError = failure.message ?: "Cash variance decision could not be saved."
                )
            }
        }
    }

    fun importStatementCsv(
        bytes: ByteArray,
        fileName: String,
        settlementChannel: String,
        provider: String,
        accountReference: String
    ) {
        val current = mutable.value
        if (current.statementImportLoading) return
        val cleanName = fileName.trim()
        val cleanProvider = provider.trim()
        val cleanAccount = accountReference.trim()
        if (cleanName.isBlank() || cleanName.length > 240 ||
            cleanProvider.isBlank() || cleanProvider.length > 120 ||
            cleanAccount.length > 200 ||
            settlementChannel !in setOf("bank", "mobile_wallet", "cod_courier")
        ) {
            mutable.value = current.copy(statementImportError = "ফাইলের নাম, provider, account reference ও settlement channel সঠিকভাবে দিন।")
            return
        }
        val parsed = try {
            OwnStatementCsvParser.parse(bytes)
        } catch (failure: Exception) {
            mutable.value = current.copy(statementImportError = failure.message ?: "CSV parse করা যায়নি।")
            return
        }
        val payloadFingerprint = java.security.MessageDigest.getInstance("SHA-256")
            .digest(listOf(parsed.sourceSha256, settlementChannel, cleanProvider, cleanAccount, cleanName, "text/csv")
                .joinToString("|").toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val existingPending = pendingStatementImport
        val requestId = if (existingPending?.payloadFingerprint == payloadFingerprint) {
            existingPending.requestId
        } else {
            java.util.UUID.randomUUID().toString().also { id ->
                pendingStatementImport = PendingOwnStatementImportRequest(id, payloadFingerprint)
                statementImportRetryStore.savePending(pendingStatementImport!!)
            }
        }
        val request = OwnStatementImportRequest(
            requestId = requestId,
            settlementChannel = settlementChannel,
            provider = cleanProvider,
            accountReference = cleanAccount,
            sourceFileName = cleanName,
            sourceMimeType = "text/csv",
            sourceSha256 = parsed.sourceSha256,
            rows = parsed.rows
        )
        mutable.value = current.copy(
            statementImportLoading = true,
            statementImportRetryAvailable = true,
            statementImportError = null,
            statementImportNotice = null
        )
        scope.launch {
            try {
                val imported = repository.importCollectionStatement(request)
                statementImportRetryStore.clearPending()
                pendingStatementImport = null
                mutable.value = mutable.value.copy(
                    statementImportLoading = false,
                    statementImportRetryAvailable = false,
                    statementImport = imported,
                    statementImportError = null,
                    statementImportNotice = "Statement-এর ${imported.importedRowCount}টি row immutable source হিসেবে সংরক্ষিত হয়েছে। Matching candidate কোনো settlement সম্পন্ন করেনি。"
                )
                loadStatementEvidence(imported.importId)
                loadStatementDisputes(imported.importId)
                loadStatementExportHistory(imported.importId, refresh = true)
                loadStatementHistory(mutable.value.statementHistoryQuery, refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementImportLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementImportLoading = false,
                    statementImportRetryAvailable = true,
                    statementImportNotice = "একই CSV এবং একই provider/account/channel metadata দিয়ে আবার চেষ্টা করলে আগের idempotency request ID ব্যবহার হবে।",
                    statementImportError = failure.message ?: "Statement import সম্পন্ন হয়নি।"
                )
            }
        }
    }




    fun reviewStatementEvidence(evidence: OwnStatementEvidence, decision: String, reason: String) {
        if (evidence.status != "submitted" || decision !in setOf("accepted", "rejected")) return
        changeStatementEvidenceStatus(evidence, decision, reason)
    }

    fun archiveStatementEvidence(evidence: OwnStatementEvidence, reason: String) {
        if (evidence.status !in setOf("accepted", "rejected")) return
        changeStatementEvidenceStatus(evidence, "archived", reason)
    }

    fun restoreStatementEvidence(evidence: OwnStatementEvidence, reason: String) {
        if (evidence.status != "archived") return
        changeStatementEvidenceStatus(evidence, "restored", reason)
    }

    private fun changeStatementEvidenceStatus(evidence: OwnStatementEvidence, action: String, reason: String) {
        val cleanReason = reason.trim()
        val minimum = if (action in setOf("archived", "restored")) 10 else 4
        if (cleanReason.length !in minimum..2000 || mutable.value.statementEvidenceSaving) {
            mutable.value = mutable.value.copy(statementEvidenceError = "Evidence decision reason সঠিকভাবে লিখুন।")
            return
        }
        val expected = evidence.status
        val fingerprint = "${evidence.evidenceId}|$expected|$action|$cleanReason"
        val requestId = java.util.UUID.nameUUIDFromBytes(fingerprint.toByteArray(Charsets.UTF_8)).toString()
        mutable.value = mutable.value.copy(statementEvidenceSaving = true, statementEvidenceError = null)
        scope.launch {
            try {
                when (action) {
                    "accepted", "rejected" -> repository.reviewStatementEvidence(requestId, evidence.evidenceId, expected, action, cleanReason)
                    "archived" -> repository.archiveStatementEvidence(requestId, evidence.evidenceId, expected, cleanReason)
                    "restored" -> repository.restoreStatementEvidence(requestId, evidence.evidenceId, cleanReason)
                }
                mutable.value = mutable.value.copy(statementEvidenceSaving = false, statementEvidenceError = null)
                loadStatementEvidence(evidence.importId)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementEvidenceSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementEvidenceSaving = false,
                    statementEvidenceError = failure.message ?: "Evidence review decision সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }


    fun exportStatementDisputeManifest(disputeId: String, reason: String, onReady: (String) -> Unit) {
        scope.launch {
            try {
                val manifest = repository.exportStatementDisputeManifest(disputeId, reason)
                onReady(manifest)
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementDisputeQueueError = failure.message ?: "Dispute evidence manifest export হয়নি।"
                )
            }
        }
    }

    fun loadStatementDisputeQueue(
        query: String = mutable.value.statementDisputeQueueQuery,
        status: String = mutable.value.statementDisputeQueueStatus,
        disputeType: String = mutable.value.statementDisputeQueueType,
        priority: String = mutable.value.statementDisputeQueuePriority,
        slaFilter: String = mutable.value.statementDisputeQueueSlaFilter
    ) {
        if (mutable.value.statementDisputeQueueLoading) return
        nextStatementDisputeQueueOffset = 0
        mutable.value = mutable.value.copy(
            statementDisputeQueueLoading = true,
            statementDisputeQueueQuery = query,
            statementDisputeQueueStatus = status,
            statementDisputeQueueType = disputeType,
            statementDisputeQueuePriority = priority,
            statementDisputeQueueSlaFilter = slaFilter,
            statementDisputeQueueRows = emptyList(),
            statementDisputeQueueError = null
        )
        scope.launch {
            try {
                val page = repository.fetchStatementDisputeQueue(
                    query, status, disputeType, priority, slaFilter, 0, pageSize
                )
                nextStatementDisputeQueueOffset = page.rows.size
                mutable.value = mutable.value.copy(
                    statementDisputeQueueLoading = false,
                    statementDisputeQueueRows = page.rows,
                    statementDisputeQueueTotalCount = page.totalCount,
                    statementDisputeQueueHasMore = page.rows.size < page.totalCount,
                    statementDisputeQueueError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementDisputeQueueLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementDisputeQueueLoading = false,
                    statementDisputeQueueError = failure.message ?: "Statement dispute queue লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadMoreStatementDisputeQueue() {
        val current = mutable.value
        if (current.statementDisputeQueueLoading || !current.statementDisputeQueueHasMore) return
        mutable.value = current.copy(statementDisputeQueueLoading = true, statementDisputeQueueError = null)
        val offset = nextStatementDisputeQueueOffset
        scope.launch {
            try {
                val page = repository.fetchStatementDisputeQueue(
                    current.statementDisputeQueueQuery, current.statementDisputeQueueStatus,
                    current.statementDisputeQueueType, current.statementDisputeQueuePriority,
                    current.statementDisputeQueueSlaFilter, offset, pageSize
                )
                val latest = mutable.value
                val merged = (latest.statementDisputeQueueRows + page.rows).distinctBy { it.disputeId }
                nextStatementDisputeQueueOffset = offset + page.rows.size
                mutable.value = latest.copy(
                    statementDisputeQueueLoading = false,
                    statementDisputeQueueRows = merged,
                    statementDisputeQueueTotalCount = page.totalCount,
                    statementDisputeQueueHasMore = merged.size < page.totalCount,
                    statementDisputeQueueError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementDisputeQueueLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementDisputeQueueLoading = false,
                    statementDisputeQueueError = failure.message ?: "আরও dispute case লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadStatementDisputeWorkflow(disputeId: String) {
        if (mutable.value.statementDisputeWorkflowLoadingId == disputeId) return
        mutable.value = mutable.value.copy(statementDisputeWorkflowLoadingId = disputeId)
        scope.launch {
            try {
                val workflow = repository.fetchStatementDisputeWorkflow(disputeId)
                mutable.value = mutable.value.copy(
                    statementDisputeWorkflowLoadingId = null,
                    statementDisputeWorkflows = mutable.value.statementDisputeWorkflows + (disputeId to workflow),
                    statementDisputeWorkflowErrors = mutable.value.statementDisputeWorkflowErrors - disputeId
                )
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementDisputeWorkflowLoadingId = null,
                    statementDisputeWorkflowErrors = mutable.value.statementDisputeWorkflowErrors +
                        (disputeId to (failure.message ?: "Dispute workflow লোড করা যায়নি।"))
                )
            }
        }
    }

    fun updateStatementDisputeWorkflow(
        item: OwnStatementDisputeQueueItem,
        assignToMe: Boolean,
        priority: String?,
        slaDueAt: String?,
        setSla: Boolean,
        escalate: Boolean,
        reason: String
    ) {
        if (mutable.value.statementDisputeWorkflowSavingId == item.disputeId) return
        mutable.value = mutable.value.copy(
            statementDisputeWorkflowSavingId = item.disputeId,
            statementDisputeWorkflowErrors = mutable.value.statementDisputeWorkflowErrors - item.disputeId
        )
        scope.launch {
            try {
                val workflow = repository.updateStatementDisputeWorkflow(
                    disputeId = item.disputeId, assigneeId = null, assignToMe = assignToMe,
                    priority = priority, slaDueAt = slaDueAt, setSla = setSla,
                    escalate = escalate, expectedVersion = item.version, reason = reason
                )
                mutable.value = mutable.value.copy(
                    statementDisputeWorkflowSavingId = null,
                    statementDisputeWorkflows = mutable.value.statementDisputeWorkflows + (item.disputeId to workflow),
                    statementDisputeWorkflowErrors = mutable.value.statementDisputeWorkflowErrors - item.disputeId
                )
                loadStatementDisputeQueue()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementDisputeWorkflowSavingId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementDisputeWorkflowSavingId = null,
                    statementDisputeWorkflowErrors = mutable.value.statementDisputeWorkflowErrors +
                        (item.disputeId to (failure.message ?: "Dispute workflow update হয়নি।"))
                )
            }
        }
    }

    fun loadStatementDisputes(importId: String) {
        if (importId.isBlank() || mutable.value.statementDisputesLoading) return
        mutable.value = mutable.value.copy(
            statementDisputesLoading = true,
            statementDisputesImportId = importId,
            statementDisputesError = null
        )
        scope.launch {
            try {
                val disputes = repository.fetchStatementDisputes(importId)
                mutable.value = mutable.value.copy(
                    statementDisputesLoading = false,
                    statementDisputes = disputes,
                    statementDisputesError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementDisputesLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementDisputesLoading = false,
                    statementDisputesError = failure.message ?: "Statement dispute cases লোড করা যায়নি।"
                )
            }
        }
    }

    fun createStatementDispute(
        importId: String,
        statementRowId: String,
        collectionId: String?,
        disputeType: String,
        subject: String,
        description: String
    ) {
        val cleanSubject = subject.trim()
        val cleanDescription = description.trim()
        if (cleanSubject.length !in 4..160 || cleanDescription.length !in 10..4000 ||
            mutable.value.statementDisputesSaving
        ) {
            mutable.value = mutable.value.copy(statementDisputesError = "Dispute subject ও description সঠিকভাবে লিখুন।")
            return
        }
        val requestId = java.util.UUID.nameUUIDFromBytes(
            listOf(importId, statementRowId, collectionId.orEmpty(), disputeType, cleanSubject, cleanDescription)
                .joinToString("|").toByteArray(Charsets.UTF_8)
        ).toString()
        mutable.value = mutable.value.copy(statementDisputesSaving = true, statementDisputesError = null)
        scope.launch {
            try {
                repository.createStatementDispute(
                    requestId, importId, statementRowId, collectionId, disputeType, cleanSubject, cleanDescription
                )
                mutable.value = mutable.value.copy(statementDisputesSaving = false, statementDisputesError = null)
                loadStatementDisputes(importId)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementDisputesSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementDisputesSaving = false,
                    statementDisputesError = failure.message ?: "Dispute case তৈরি করা যায়নি।"
                )
            }
        }
    }

    fun updateStatementDispute(dispute: OwnStatementDispute, newStatus: String, reason: String) {
        val cleanReason = reason.trim()
        if (dispute.status !in setOf("open", "under_review") ||
            newStatus !in setOf("under_review", "resolved", "rejected") ||
            cleanReason.length !in 4..4000 || mutable.value.statementDisputesSaving
        ) {
            mutable.value = mutable.value.copy(statementDisputesError = "Dispute status decision ও reason সঠিক নয়।")
            return
        }
        val requestId = java.util.UUID.nameUUIDFromBytes(
            "${dispute.disputeId}|${dispute.status}|$newStatus|$cleanReason".toByteArray(Charsets.UTF_8)
        ).toString()
        mutable.value = mutable.value.copy(statementDisputesSaving = true, statementDisputesError = null)
        scope.launch {
            try {
                repository.updateStatementDispute(requestId, dispute.disputeId, dispute.status, newStatus, cleanReason)
                mutable.value = mutable.value.copy(statementDisputesSaving = false, statementDisputesError = null)
                loadStatementDisputes(dispute.importId)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementDisputesSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementDisputesSaving = false,
                    statementDisputesError = failure.message ?: "Dispute decision সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }

    fun attachStatementDisputeEvidence(dispute: OwnStatementDispute, evidence: OwnStatementEvidence, note: String) {
        if (dispute.importId != evidence.importId || evidence.archivedAt.isNotBlank() ||
            mutable.value.statementDisputesSaving
        ) {
            mutable.value = mutable.value.copy(statementDisputesError = "Evidence ও dispute একই import-এর হতে হবে এবং evidence archived হওয়া যাবে না।")
            return
        }
        val cleanNote = note.trim()
        val requestId = java.util.UUID.nameUUIDFromBytes(
            "${dispute.disputeId}|${evidence.evidenceId}|$cleanNote".toByteArray(Charsets.UTF_8)
        ).toString()
        mutable.value = mutable.value.copy(statementDisputesSaving = true, statementDisputesError = null)
        scope.launch {
            try {
                repository.attachStatementDisputeEvidence(requestId, dispute.disputeId, evidence.evidenceId, cleanNote)
                mutable.value = mutable.value.copy(statementDisputesSaving = false, statementDisputesError = null)
                loadStatementDisputes(dispute.importId)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementDisputesSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementDisputesSaving = false,
                    statementDisputesError = failure.message ?: "Dispute evidence link সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }

    fun loadStatementEvidenceRetentionPolicy() {
        if (mutable.value.statementEvidenceRetentionLoading) return
        mutable.value = mutable.value.copy(statementEvidenceRetentionLoading = true, statementEvidenceRetentionError = null)
        scope.launch {
            try {
                val policy = repository.fetchStatementEvidenceRetentionPolicy()
                mutable.value = mutable.value.copy(
                    statementEvidenceRetentionLoading = false,
                    statementEvidenceRetentionPolicy = policy,
                    statementEvidenceRetentionError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementEvidenceRetentionLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementEvidenceRetentionLoading = false,
                    statementEvidenceRetentionError = failure.message ?: "Evidence retention policy লোড করা যায়নি।"
                )
            }
        }
    }

    fun setStatementEvidenceRetentionPolicy(daysText: String, reason: String) {
        val days = daysText.trim().toIntOrNull()
        val cleanReason = reason.trim()
        if (days == null || days !in 1..36500 || cleanReason.length !in 10..2000 ||
            mutable.value.statementEvidenceRetentionSaving
        ) {
            mutable.value = mutable.value.copy(statementEvidenceRetentionError = "Retention days ১–৩৬,৫০০ এবং reason কমপক্ষে ১০ অক্ষরের হতে হবে।")
            return
        }
        val requestId = java.util.UUID.nameUUIDFromBytes(
            "$days|$cleanReason".toByteArray(Charsets.UTF_8)
        ).toString()
        mutable.value = mutable.value.copy(
            statementEvidenceRetentionSaving = true,
            statementEvidenceRetentionError = null
        )
        scope.launch {
            try {
                repository.setStatementEvidenceRetentionPolicy(requestId, days, cleanReason)
                mutable.value = mutable.value.copy(statementEvidenceRetentionSaving = false)
                loadStatementEvidenceRetentionPolicy()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementEvidenceRetentionSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementEvidenceRetentionSaving = false,
                    statementEvidenceRetentionError = failure.message ?: "Retention policy সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }

    fun loadStatementEvidence(importId: String) {
        if (importId.isBlank() || mutable.value.statementEvidenceLoading) return
        mutable.value = mutable.value.copy(statementEvidenceLoading = true, statementEvidenceError = null)
        scope.launch {
            try {
                val evidence = repository.fetchStatementEvidence(importId)
                mutable.value = mutable.value.copy(
                    statementEvidenceLoading = false,
                    statementEvidence = evidence,
                    statementEvidenceError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementEvidenceLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementEvidenceLoading = false,
                    statementEvidenceError = failure.message ?: "Statement evidence history লোড করা যায়নি।"
                )
            }
        }
    }

    fun uploadStatementEvidence(
        importId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        evidenceType: String,
        description: String,
        collisionGroupFingerprint: String? = null
    ) {
        if (mutable.value.statementEvidenceUploading || importId.isBlank()) return
        mutable.value = mutable.value.copy(statementEvidenceUploading = true, statementEvidenceError = null)
        scope.launch {
            try {
                val uploaded = repository.uploadStatementEvidence(
                    importId, fileName, mimeType, bytes, evidenceType, description, collisionGroupFingerprint
                )
                mutable.value = mutable.value.copy(
                    statementEvidenceUploading = false,
                    statementEvidence = (mutable.value.statementEvidence.filterNot { it.evidenceId == uploaded.evidenceId } + uploaded)
                        .sortedByDescending { it.createdAt },
                    statementEvidenceError = null,
                    statementImportNotice = "Evidence private storage-এ upload, SHA-256 verify এবং immutable metadata register হয়েছে।"
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementEvidenceUploading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementEvidenceUploading = false,
                    statementEvidenceError = failure.message ?: "Evidence upload/verification সম্পন্ন হয়নি। একই file দিয়ে retry করুন।"
                )
            }
        }
    }

    fun loadStatementHistory(query: String = mutable.value.statementHistoryQuery, refresh: Boolean = true) {
        val current = mutable.value
        if (current.statementHistoryLoading || query.length > 200) return
        val cleanQuery = query.trim()
        val offset = if (refresh || cleanQuery != current.statementHistoryQuery) 0 else nextStatementHistoryOffset
        mutable.value = current.copy(
            statementHistoryLoading = true,
            statementHistoryQuery = cleanQuery,
            statementHistory = if (offset == 0) emptyList() else current.statementHistory,
            statementHistoryError = null
        )
        scope.launch {
            try {
                val page = repository.fetchStatementImportHistory(cleanQuery, offset, 30)
                nextStatementHistoryOffset = offset + page.imports.size
                mutable.value = mutable.value.copy(
                    statementHistoryLoading = false,
                    statementHistory = if (offset == 0) page.imports else mutable.value.statementHistory + page.imports,
                    statementHistoryHasMore = nextStatementHistoryOffset < page.totalCount,
                    statementHistoryError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementHistoryLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementHistoryLoading = false,
                    statementHistoryError = failure.message ?: "Statement import history লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadMoreStatementHistory() {
        val current = mutable.value
        if (!current.statementHistoryHasMore || current.statementHistoryLoading) return
        loadStatementHistory(current.statementHistoryQuery, refresh = false)
    }


    fun resolveStatementCollision(statementRowId: String, reason: String, evidenceReference: String) {
        submitStatementCollisionDecision(false, statementRowId, reason, evidenceReference)
    }

    fun reverseStatementCollisionResolution(statementRowId: String, reason: String, evidenceReference: String) {
        submitStatementCollisionDecision(true, statementRowId, reason, evidenceReference)
    }

    private fun submitStatementCollisionDecision(
        reverse: Boolean,
        statementRowId: String,
        reason: String,
        evidenceReference: String
    ) {
        val cleanReason = reason.trim()
        val cleanEvidence = evidenceReference.trim()
        if (statementRowId.isBlank() || cleanReason.isBlank() || cleanReason.length > 1000 ||
            cleanEvidence.isBlank() || cleanEvidence.length > 500
        ) {
            mutable.value = mutable.value.copy(
                statementCollisionError = "Collision decision-এর reason ও evidence reference আবশ্যক।"
            )
            return
        }
        val fingerprint = "${if (reverse) "reverse" else "resolve"}|$statementRowId|$cleanReason|$cleanEvidence"
        val current = mutable.value
        if (current.statementCollisionSaving) return
        val requestId = if (current.statementCollisionRetryFingerprint == fingerprint) {
            current.statementCollisionRetryRequestId ?: java.util.UUID.randomUUID().toString()
        } else java.util.UUID.randomUUID().toString()
        mutable.value = current.copy(
            statementCollisionSaving = true,
            statementCollisionError = null,
            statementCollisionRetryFingerprint = fingerprint,
            statementCollisionRetryRequestId = requestId
        )
        scope.launch {
            try {
                val group = if (reverse) {
                    repository.reverseStatementCollisionResolution(requestId, statementRowId, cleanReason, cleanEvidence)
                } else {
                    repository.resolveStatementCollision(requestId, statementRowId, cleanReason, cleanEvidence)
                }
                mutable.value = mutable.value.copy(
                    statementCollisionSaving = false,
                    statementCollisionGroup = group,
                    statementCollisionError = null,
                    statementCollisionRetryFingerprint = null,
                    statementCollisionRetryRequestId = null
                )
                mutable.value.statementImport?.importId?.let { loadStatementImport(it) }
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementCollisionSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementCollisionSaving = false,
                    statementCollisionError = failure.message ?: "Collision decision সংরক্ষণ করা যায়নি। একই তথ্য দিয়ে retry করুন।"
                )
            }
        }
    }

    fun loadStatementExportHistory(importId: String? = mutable.value.statementImport?.importId, refresh: Boolean = true) {
        val current = mutable.value
        val cleanImportId = importId?.trim()?.takeIf { it.isNotBlank() }
        val changedScope = cleanImportId != current.statementExportImportId
        if (current.statementExportLoading && !refresh && !changedScope) return
        val generation = if (refresh || changedScope) {
            statementExportRequestGeneration += 1
            nextStatementExportOffset = 0
            statementExportRequestGeneration
        } else statementExportRequestGeneration
        val offset = if (refresh || changedScope) 0 else nextStatementExportOffset
        mutable.value = current.copy(
            statementExportLoading = true,
            statementExportImportId = cleanImportId,
            statementExports = if (offset == 0) emptyList() else current.statementExports,
            statementExportHasMore = if (offset == 0) false else current.statementExportHasMore,
            statementExportError = null,
            statementExportNotice = null
        )
        scope.launch {
            try {
                val page = repository.fetchStatementExportHistory(cleanImportId, offset, 30)
                if (generation != statementExportRequestGeneration) return@launch
                nextStatementExportOffset = offset + page.exports.size
                val merged = if (offset == 0) page.exports else (mutable.value.statementExports + page.exports).distinctBy { it.exportId }
                mutable.value = mutable.value.copy(
                    statementExportLoading = false,
                    statementExports = merged,
                    statementExportHasMore = nextStatementExportOffset < page.totalCount,
                    statementExportError = null
                )
            } catch (cancelled: CancellationException) {
                if (generation == statementExportRequestGeneration) mutable.value = mutable.value.copy(statementExportLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (generation == statementExportRequestGeneration) mutable.value = mutable.value.copy(
                    statementExportLoading = false,
                    statementExportError = failure.message ?: "Statement export history could not be loaded."
                )
            }
        }
    }

    fun loadMoreStatementExportHistory() {
        val current = mutable.value
        if (!current.statementExportHasMore || current.statementExportLoading) return
        loadStatementExportHistory(current.statementExportImportId, refresh = false)
    }

    fun exportStatementImport(importId: String, reason: String) {
        val cleanReason = reason.trim()
        if (importId.isBlank() || cleanReason.length !in 3..500 || mutable.value.statementExportSaving) {
            mutable.value = mutable.value.copy(statementExportError = "Export reason must contain 3–500 characters.")
            return
        }
        mutable.value = mutable.value.copy(statementExportSaving = true, statementExportError = null, statementExportNotice = null)
        scope.launch {
            try {
                val created = repository.exportStatementImport(importId, cleanReason)
                mutable.value = mutable.value.copy(
                    statementExportSaving = false,
                    statementExportNotice = "Private CSV export recorded: ${created.fileName}",
                    statementExportError = null
                )
                loadStatementExportHistory(importId, refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementExportSaving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementExportSaving = false,
                    statementExportError = failure.message ?: "Statement export could not be recorded."
                )
            }
        }
    }

    fun downloadStatementExport(exportId: String, onReady: (String, String) -> Unit) {
        if (exportId.isBlank() || mutable.value.statementExportDownloadId != null) return
        mutable.value = mutable.value.copy(statementExportDownloadId = exportId, statementExportError = null)
        scope.launch {
            try {
                val (fileName, signedUrl) = repository.createStatementExportSignedUrl(exportId)
                mutable.value = mutable.value.copy(statementExportDownloadId = null, statementExportError = null)
                onReady(fileName, signedUrl)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementExportDownloadId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementExportDownloadId = null,
                    statementExportError = failure.message ?: "Private statement export download is unavailable."
                )
            }
        }
    }

    fun loadStatementCollisionGroup(statementRowId: String) {
        if (statementRowId.isBlank() || mutable.value.statementCollisionLoading) return
        mutable.value = mutable.value.copy(
            statementCollisionLoading = true,
            statementCollisionError = null,
            statementCollisionGroup = null
        )
        scope.launch {
            try {
                val group = repository.fetchStatementCollisionGroup(statementRowId)
                mutable.value = mutable.value.copy(
                    statementCollisionLoading = false,
                    statementCollisionGroup = group,
                    statementCollisionError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementCollisionLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementCollisionLoading = false,
                    statementCollisionError = failure.message ?: "Duplicate reference collision group লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadStatementImport(importId: String) {
        if (importId.isBlank() || mutable.value.statementImportLoading) return
        mutable.value = mutable.value.copy(statementImportLoading = true, statementImportError = null)
        scope.launch {
            try {
                val imported = repository.fetchCollectionStatementImport(importId)
                mutable.value = mutable.value.copy(
                    statementImportLoading = false,
                    statementImport = imported,
                    statementImportError = null
                )
                loadStatementEvidence(imported.importId)
                loadStatementDisputes(imported.importId)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(statementImportLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    statementImportLoading = false,
                    statementImportError = failure.message ?: "Statement import history লোড করা যায়নি।"
                )
            }
        }
    }

    fun search(query: String) { mutable.value = mutable.value.copy(query = query) }
    fun searchCollections(query: String) { mutable.value = mutable.value.copy(collectionQuery = query) }

    private val expenseLifecycleRepository: OwnExpenseLifecycleRepository?
        get() = repository as? OwnExpenseLifecycleRepository

    fun loadExpenseLifecycle(expenseId: String) {
        if (expenseId.isBlank()) return
        val lifecycle = expenseLifecycleRepository ?: run {
            mutable.value = mutable.value.copy(expenseLifecycleError = "Expense lifecycle repository is unavailable.")
            return
        }
        mutable.value = mutable.value.copy(
            expenseLifecycleLoadingId = expenseId,
            expenseLifecycleError = null,
            expenseLifecycleNotice = null
        )
        scope.launch {
            try {
                val detail = lifecycle.fetchExpenseLifecycle(expenseId)
                mutable.value = mutable.value.copy(
                    expenseLifecycleLoadingId = null,
                    expenseLifecycleDetail = detail,
                    expenseLifecycleError = null,
                    expenseJournalOutcomeUnknown = false
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(expenseLifecycleLoadingId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    expenseLifecycleLoadingId = null,
                    expenseLifecycleError = failure.message ?: "Expense history could not be loaded."
                )
            }
        }
    }

    fun submitExpense(expenseId: String, reason: String) {
        runExpenseLifecycleAction(expenseId) {
            require(reason.trim().length >= 4) { "Submission reason must contain at least 4 characters." }
            expenseLifecycleRepository?.submitExpense(expenseId, reason)
                ?: error("Expense lifecycle repository is unavailable.")
            "Expense submitted for independent review."
        }
    }

    fun reviewExpense(expenseId: String, decision: String, reason: String) {
        require(decision in setOf("approved", "rejected"))
        runExpenseLifecycleAction(expenseId) {
            require(reason.trim().length >= 4) { "Review reason must contain at least 4 characters." }
            expenseLifecycleRepository?.reviewExpense(expenseId, decision, reason)
                ?: error("Expense lifecycle repository is unavailable.")
            if (decision == "approved") "Expense approved." else "Expense rejected with reason."
        }
    }

    fun createExpenseJournal(
        expenseId: String, periodId: String, journalDate: String,
        expenseAccountId: String, offsetAccountId: String, reason: String
    ) {
        if (mutable.value.expenseLifecycleSavingId != null) return
        mutable.value = mutable.value.copy(
            expenseLifecycleSavingId = expenseId,
            expenseLifecycleError = null,
            expenseLifecycleNotice = null,
            expenseJournalOutcomeUnknown = false
        )
        scope.launch {
            try {
                val journalId = expenseLifecycleRepository?.createExpenseJournal(
                    expenseId, periodId, journalDate, expenseAccountId, offsetAccountId, reason
                ) ?: error("Expense lifecycle repository is unavailable.")
                mutable.value = mutable.value.copy(
                    expenseLifecycleSavingId = null,
                    expenseLifecycleNotice = "Draft journal created: $journalId. It has not been posted."
                )
                loadExpenseLifecycle(expenseId)
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(expenseLifecycleSavingId = null)
                throw cancelled
            } catch (unknown: OwnExpenseJournalOutcomeUnknownException) {
                mutable.value = mutable.value.copy(
                    expenseLifecycleSavingId = null,
                    expenseJournalOutcomeUnknown = true,
                    expenseLifecycleError = "Journal result is unknown. Reload expense history before attempting another action."
                )
                loadExpenseLifecycle(expenseId)
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    expenseLifecycleSavingId = null,
                    expenseLifecycleError = failure.message ?: "Draft journal could not be created."
                )
                loadExpenseLifecycle(expenseId)
            }
        }
    }

    private fun runExpenseLifecycleAction(expenseId: String, action: suspend () -> String) {
        if (expenseId.isBlank() || mutable.value.expenseLifecycleSavingId != null) return
        mutable.value = mutable.value.copy(
            expenseLifecycleSavingId = expenseId,
            expenseLifecycleError = null,
            expenseLifecycleNotice = null
        )
        scope.launch {
            try {
                val notice = action()
                mutable.value = mutable.value.copy(
                    expenseLifecycleSavingId = null,
                    expenseLifecycleNotice = notice
                )
                loadExpenseLifecycle(expenseId)
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(expenseLifecycleSavingId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    expenseLifecycleSavingId = null,
                    expenseLifecycleError = failure.message ?: "Expense lifecycle action failed."
                )
                loadExpenseLifecycle(expenseId)
            }
        }
    }

    fun addExpense(title: String, amountText: String) {
        if (mutable.value.loading || mutable.value.saving) return
        val amount = runCatching { BigDecimal(amountText.trim()) }.getOrNull()
        if (title.isBlank() || amount == null || amount <= BigDecimal.ZERO || amount.scale() > 2) {
            mutable.value = mutable.value.copy(error = "সঠিক বিবরণ ও ধনাত্মক খরচের পরিমাণ লিখুন।"); return
        }
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                repository.addExpense(title, amount); nextCursor = null
                try {
                    val page = repository.fetchExpensesPage(null, pageSize)
                    nextCursor = page.lastOrNull()?.let { OwnExpenseCursor(it.createdAt, it.id) }
                    mutable.value = mutable.value.copy(saving = false, expenses = page, hasMore = page.size == pageSize, notice = "খরচ সংরক্ষণ হয়েছে।")
                } catch (refreshFailure: Exception) {
                    if (refreshFailure is CancellationException) throw refreshFailure
                    mutable.value = mutable.value.copy(saving = false, notice = "খরচ সংরক্ষণ হয়েছে। তালিকা রিফ্রেশ করুন।", error = refreshFailure.message)
                }
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false); throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(saving = false, error = failure.message ?: "খরচ সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun loadMore() { if (mutable.value.hasMore && !mutable.value.loading && !mutable.value.saving) load(refresh = false) }
}
