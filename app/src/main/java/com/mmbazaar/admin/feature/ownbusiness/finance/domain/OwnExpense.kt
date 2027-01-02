package com.mmbazaar.admin.feature.ownbusiness.finance.domain

import java.math.BigDecimal

data class OwnExpense(val id: String, val title: String, val amount: BigDecimal, val by: String, val createdAt: String)
data class OwnCustomerCollection(val id: String, val orderId: String, val amount: BigDecimal, val method: String, val transactionRef: String, val receivedAt: String, val note: String, val paymentChannel: String = "")
data class OwnDeliveryExpense(val id: String, val orderId: String, val amount: BigDecimal, val provider: String, val trackingRef: String, val note: String, val incurredAt: String)

data class OwnCourierClaimCurrencySummary(
    val currencyCode: String, val claimCount: Int, val submittedCount: Int,
    val underReviewCount: Int, val approvedCount: Int, val rejectedCount: Int,
    val partiallyRecoveredCount: Int, val recoveredCount: Int,
    val requestedAmount: BigDecimal, val approvedAmount: BigDecimal,
    val recoveredAmount: BigDecimal, val outstandingApprovedAmount: BigDecimal
)
data class OwnCourierClaimReconciliationItem(
    val claimId: String, val claimCode: String, val orderId: String, val courierName: String,
    val claimType: String, val status: String, val requestedAmount: BigDecimal,
    val approvedAmount: BigDecimal, val recoveredAmount: BigDecimal,
    val outstandingApprovedAmount: BigDecimal, val currencyCode: String,
    val submittedAt: String, val updatedAt: String
)
data class OwnCourierClaimReconciliation(
    val asOf: String, val totalClaimCount: Int, val itemsTruncated: Boolean,
    val totalsByCurrency: List<OwnCourierClaimCurrencySummary>,
    val claims: List<OwnCourierClaimReconciliationItem>
)
data class OwnExpenseCursor(val createdAt: String, val id: String)
data class OwnSupplierPayable(
    val id: String, val invoiceNumber: String, val vendorName: String,
    val amount: BigDecimal, val paidAmount: BigDecimal, val outstandingAmount: BigDecimal,
    val dueDate: String?, val status: String, val overdueDays: Int, val createdAt: String,
    val events: List<OwnSupplierPayableEvent> = emptyList()
)
data class OwnSupplierPayableEvent(
    val id: String, val eventType: String, val amount: BigDecimal,
    val paymentChannel: String, val externalReference: String, val reason: String,
    val actorId: String, val createdAt: String
)
data class OwnSupplierPayablePaymentRequest(
    val requestId: String, val payableId: String, val amount: BigDecimal,
    val paymentChannel: String, val externalReference: String, val reason: String
)



data class OwnUnsettledCollection(
    val collectionId: String,
    val orderId: String,
    val amount: BigDecimal,
    val method: String,
    val paymentChannel: String,
    val transactionReference: String,
    val receivedAt: String,
    val settledAmount: BigDecimal,
    val remainingAmount: BigDecimal
)

data class OwnCollectionSettlementItem(
    val collectionId: String,
    val orderId: String,
    val allocatedAmount: BigDecimal,
    val settlementItemId: String = "",
    val reversedAmount: BigDecimal = BigDecimal.ZERO,
    val effectiveAllocatedAmount: BigDecimal? = null
)

data class OwnSettlementReversalAllocationRequest(
    val settlementItemId: String,
    val reversedAmount: BigDecimal
)

data class OwnCollectionSettlementReversalItem(
    val settlementItemId: String,
    val collectionId: String,
    val reversedAmount: BigDecimal
)

data class OwnCollectionSettlementReversal(
    val reversalId: String,
    val reversalReference: String,
    val totalReversedAmount: BigDecimal,
    val reason: String,
    val actorId: String,
    val createdAt: String,
    val items: List<OwnCollectionSettlementReversalItem>,
    val accountingJournalId: String = "",
    val accountingJournalNumber: String = "",
    val accountingJournalStatus: String = ""
)

data class OwnCollectionSettlementReversalRequest(
    val requestId: String,
    val settlementId: String,
    val reversalReference: String,
    val reason: String,
    val items: List<OwnSettlementReversalAllocationRequest>
)

data class OwnCollectionSettlementBatch(
    val settlementId: String,
    val settlementType: String,
    val provider: String,
    val batchReference: String,
    val grossAllocatedAmount: BigDecimal,
    val feeAmount: BigDecimal,
    val expectedNetAmount: BigDecimal,
    val actualReceivedAmount: BigDecimal,
    val variance: BigDecimal,
    val reason: String,
    val actorId: String,
    val createdAt: String,
    val items: List<OwnCollectionSettlementItem>,
    val expectedFeeAmount: BigDecimal? = null,
    val feeVariance: BigDecimal? = null,
    val courierId: String = "",
    val reversedAmount: BigDecimal = BigDecimal.ZERO,
    val effectiveAllocatedAmount: BigDecimal? = null,
    val reversals: List<OwnCollectionSettlementReversal> = emptyList(),
    val accountingJournalId: String = "",
    val accountingJournalNumber: String = "",
    val accountingJournalStatus: String = ""
)

data class OwnCollectionSettlementProviderSummary(
    val settlementType: String, val provider: String, val batchCount: Int,
    val grossAllocatedAmount: BigDecimal, val actualFeeAmount: BigDecimal,
    val expectedFeeAmount: BigDecimal, val feeVarianceAmount: BigDecimal,
    val expectedNetAmount: BigDecimal, val actualReceivedAmount: BigDecimal,
    val remittanceVarianceAmount: BigDecimal, val reversedAllocatedAmount: BigDecimal
)

data class OwnCollectionSettlementOverview(
    val unsettledCollections: List<OwnUnsettledCollection>,
    val batches: List<OwnCollectionSettlementBatch>,
    val providerSummaries: List<OwnCollectionSettlementProviderSummary> = emptyList()
)

data class OwnSettlementAllocationRequest(
    val collectionId: String,
    val allocatedAmount: BigDecimal
)

data class OwnCollectionSettlementRequest(
    val requestId: String,
    val settlementType: String,
    val provider: String,
    val batchReference: String,
    val feeAmount: BigDecimal,
    val actualReceivedAmount: BigDecimal,
    val reason: String,
    val items: List<OwnSettlementAllocationRequest>
)

data class OwnCashDrawerEvent(
    val eventId: String,
    val eventType: String,
    val amount: BigDecimal,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnLegacyPaymentChannelEvent(
    val eventId: String,
    val eventType: String,
    val paymentChannel: String,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnLegacyPaymentChannelRecord(
    val recordType: String,
    val recordId: String,
    val orderId: String,
    val amount: BigDecimal,
    val reference: String,
    val recordedAt: String,
    val effectiveChannel: String,
    val settled: Boolean,
    val drawerClosed: Boolean,
    val canChange: Boolean,
    val events: List<OwnLegacyPaymentChannelEvent>
)

data class OwnCashDrawerSnapshot(
    val sessionId: String,
    val drawerKey: String,
    val businessDate: String,
    val status: String,
    val closeStatus: String = "not_requested",
    val closeRequestId: String = "",
    val closeRequestedBy: String = "",
    val closeRequestedAt: String = "",
    val closeApprovedBy: String = "",
    val closeDecisionReason: String = "",
    val version: Long = 1,
    val openingFloat: BigDecimal,
    val cashCollections: BigDecimal,
    val cashRefunds: BigDecimal,
    val manualNetMovements: BigDecimal,
    val expectedCash: BigDecimal,
    val countedCash: BigDecimal?,
    val variance: BigDecimal?,
    val varianceReason: String,
    val unclassifiedCollectionAmount: BigDecimal,
    val unclassifiedCollectionCount: Int,
    val unclassifiedRefundAmount: BigDecimal,
    val unclassifiedRefundCount: Int,
    val note: String,
    val openedAt: String,
    val closedAt: String,
    val events: List<OwnCashDrawerEvent>
)

data class OwnCashDrawerOverview(
    val activeSession: OwnCashDrawerSnapshot?,
    val recentSessions: List<OwnCashDrawerSnapshot>
)



data class OwnStatementCsvRow(
    val rowNumber: Int,
    val rowFingerprint: String,
    val externalReference: String,
    val postedAt: String?,
    val description: String,
    val amount: BigDecimal
)



data class OwnStatementEvidenceEvent(
    val eventId: String,
    val eventType: String,
    val previousStatus: String,
    val newStatus: String,
    val note: String,
    val actorId: String,
    val createdAt: String
)

data class OwnStatementEvidenceRetentionEvent(
    val eventId: String,
    val previousRetentionDays: Int?,
    val newRetentionDays: Int,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnStatementEvidenceRetentionPolicy(
    val configured: Boolean,
    val retentionDays: Int?,
    val updatedAt: String,
    val updatedBy: String,
    val changeReason: String,
    val events: List<OwnStatementEvidenceRetentionEvent>,
    val automaticDeletionEnabled: Boolean
)

data class OwnStatementEvidence(
    val evidenceId: String,
    val importId: String,
    val collisionGroupFingerprint: String?,
    val evidenceType: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val sha256: String,
    val storageObjectPath: String,
    val description: String,
    val sha256VerifiedAt: String,
    val submittedBy: String,
    val createdAt: String,
    val status: String,
    val archivedAt: String,
    val events: List<OwnStatementEvidenceEvent>
)


data class OwnStatementDisputeEvent(
    val eventId: String,
    val eventType: String,
    val previousStatus: String,
    val newStatus: String,
    val note: String,
    val actorId: String,
    val createdAt: String
)

data class OwnStatementDisputeEvidence(
    val linkId: String,
    val evidenceId: String,
    val fileName: String,
    val evidenceType: String,
    val sha256: String,
    val note: String,
    val linkedBy: String,
    val linkedAt: String
)

data class OwnStatementDisputeWorkflowEvent(
    val id: String,
    val eventType: String,
    val actorId: String,
    val reason: String,
    val beforeStateJson: String,
    val afterStateJson: String,
    val createdAt: String
)

data class OwnStatementDisputeWorkflowSnapshot(
    val disputeId: String,
    val assigneeId: String?,
    val priority: String,
    val slaDueAt: String?,
    val escalationLevel: Int,
    val version: Long,
    val events: List<OwnStatementDisputeWorkflowEvent>
)

data class OwnStatementDisputeQueueItem(
    val disputeId: String,
    val importId: String,
    val statementRowId: String,
    val collectionId: String?,
    val disputeType: String,
    val subject: String,
    val description: String,
    val openedAt: String,
    val status: String,
    val assigneeId: String?,
    val priority: String,
    val slaDueAt: String?,
    val escalationLevel: Int,
    val version: Long
)

data class OwnStatementDisputeQueuePage(
    val totalCount: Int,
    val rows: List<OwnStatementDisputeQueueItem>
)

data class OwnStatementDispute(
    val disputeId: String,
    val importId: String,
    val statementRowId: String,
    val collectionId: String?,
    val disputeType: String,
    val subject: String,
    val description: String,
    val openedBy: String,
    val openedAt: String,
    val status: String,
    val events: List<OwnStatementDisputeEvent>,
    val evidence: List<OwnStatementDisputeEvidence>
)

data class OwnStatementImportSummary(
    val importId: String,
    val settlementChannel: String,
    val provider: String,
    val accountReference: String,
    val sourceFileName: String,
    val sourceSha256: String,
    val importedRowCount: Int,
    val collisionRowCount: Int,
    val actorId: String,
    val importedAt: String,
    val sourceEvidenceCount: Int = 0,
    val latestSourceEvidenceFileName: String = "",
    val latestSourceEvidenceVerifiedAt: String = ""
)

data class OwnStatementImportHistoryPage(
    val totalCount: Int,
    val imports: List<OwnStatementImportSummary>
)

data class OwnStatementExportSummary(
    val exportId: String,
    val importId: String,
    val scopeSnapshot: String,
    val reason: String,
    val fileName: String,
    val contentSha256: String,
    val byteSize: Long,
    val csvRowCount: Int,
    val actorId: String,
    val createdAt: String
)

data class OwnStatementExportHistoryPage(
    val totalCount: Int,
    val exports: List<OwnStatementExportSummary>
)

data class OwnStatementCollisionRow(
    val rowId: String,
    val importId: String,
    val sourceFileName: String,
    val settlementChannel: String,
    val provider: String,
    val accountReference: String,
    val rowNumber: Int,
    val externalReference: String,
    val statementAmount: BigDecimal,
    val postedAt: String,
    val matchStatus: String,
    val candidateCollectionId: String?,
    val candidateRemainingAmount: BigDecimal?,
    val importedAt: String,
    val detectedAt: String
)

data class OwnStatementCollisionResolutionEvent(
    val eventId: String,
    val eventType: String,
    val canonicalStatementRowId: String?,
    val evidenceId: String?,
    val reason: String,
    val evidenceReference: String,
    val actorId: String,
    val createdAt: String
)

data class OwnStatementCollisionGroup(
    val groupFingerprint: String,
    val isResolved: Boolean,
    val canonicalStatementRowId: String?,
    val resolutionEvents: List<OwnStatementCollisionResolutionEvent>,
    val rows: List<OwnStatementCollisionRow>
)

data class OwnStatementImportRow(
    val rowId: String,
    val rowNumber: Int,
    val externalReference: String,
    val postedAt: String,
    val description: String,
    val amount: BigDecimal,
    val matchStatus: String,
    val candidateCollectionId: String?,
    val candidateRemainingAmount: BigDecimal?,
    val matchNote: String,
    val settlementAllocatedAmount: BigDecimal = BigDecimal.ZERO,
    val settlementRemainingAmount: BigDecimal? = null,
    val settlementStatus: String = "not_applicable",
    val settlementBatchIds: List<String> = emptyList()
)

data class OwnStatementReconciliationAging(
    val pendingCount: Int,
    val pendingAmount: BigDecimal,
    val candidateCount: Int,
    val unmatchedCount: Int,
    val ambiguousCount: Int,
    val amountVarianceCount: Int,
    val duplicateCollisionCount: Int,
    val age0To1DaysCount: Int,
    val age2To7DaysCount: Int,
    val age8To30DaysCount: Int,
    val age31PlusDaysCount: Int,
    val oldestPendingAgeDays: Int
)

data class OwnStatementImport(
    val importId: String,
    val settlementChannel: String,
    val provider: String,
    val accountReference: String,
    val sourceFileName: String,
    val sourceMimeType: String,
    val sourceSha256: String,
    val importedRowCount: Int,
    val actorId: String,
    val importedAt: String,
    val rows: List<OwnStatementImportRow>,
    val aging: OwnStatementReconciliationAging? = null
)

data class PendingOwnStatementImportRequest(
    val requestId: String,
    val payloadFingerprint: String
)

interface OwnStatementImportRetryStore {
    fun loadPending(): PendingOwnStatementImportRequest?
    fun savePending(request: PendingOwnStatementImportRequest)
    fun clearPending()
}

data class OwnStatementImportRequest(
    val requestId: String,
    val settlementChannel: String,
    val provider: String,
    val accountReference: String,
    val sourceFileName: String,
    val sourceMimeType: String,
    val sourceSha256: String,
    val rows: List<OwnStatementCsvRow>
)

interface OwnExpenseRepository {
    suspend fun fetchExpensesPage(after: OwnExpenseCursor?, limit: Int): List<OwnExpense>
    suspend fun fetchSupplierPayables(status: String = "all", offset: Int = 0, limit: Int = 50): List<OwnSupplierPayable>
    suspend fun fetchSupplierPayableDetail(id: String): OwnSupplierPayable
    suspend fun recordSupplierPayablePayment(request: OwnSupplierPayablePaymentRequest): String
    suspend fun addExpense(title: String, amount: BigDecimal)
    suspend fun fetchCustomerCollections(offset: Int, limit: Int): List<OwnCustomerCollection>
    suspend fun recordCustomerCollection(requestId: String, orderId: String, amount: BigDecimal, method: String, paymentChannel: String, transactionRef: String, note: String)
    suspend fun fetchDeliveryExpenses(offset: Int, limit: Int): List<OwnDeliveryExpense>
    suspend fun fetchCourierClaimReconciliation(): OwnCourierClaimReconciliation
    suspend fun recordDeliveryExpense(orderId: String, amount: BigDecimal, provider: String, trackingRef: String, note: String)
    suspend fun fetchCashDrawerOverview(): OwnCashDrawerOverview
    suspend fun openCashDrawer(drawerKey: String, businessDate: String, openingFloat: BigDecimal, note: String): OwnCashDrawerSnapshot
    suspend fun recordCashMovement(requestId: String, sessionId: String, eventType: String, amount: BigDecimal, reason: String): OwnCashDrawerSnapshot
    suspend fun closeCashDrawer(sessionId: String, countedCash: BigDecimal, varianceReason: String): OwnCashDrawerSnapshot
    suspend fun decideCashDrawerClose(
        sessionId: String, expectedVersion: Long, decision: String, reason: String
    ): OwnCashDrawerSnapshot {
        throw UnsupportedOperationException("Cash variance approval is unavailable")
    }
    suspend fun fetchLegacyPaymentChannelQueue(): List<OwnLegacyPaymentChannelRecord> {
        throw UnsupportedOperationException("Legacy payment-channel classification is unavailable")
    }
    suspend fun classifyLegacyPaymentChannel(
        recordType: String, recordId: String, paymentChannel: String, reason: String, reverse: Boolean
    ): List<OwnLegacyPaymentChannelRecord> {
        throw UnsupportedOperationException("Legacy payment-channel classification is unavailable")
    }
    suspend fun fetchCollectionSettlements(): OwnCollectionSettlementOverview
    suspend fun recordCollectionSettlement(request: OwnCollectionSettlementRequest): OwnCollectionSettlementOverview
    suspend fun reverseCollectionSettlement(request: OwnCollectionSettlementReversalRequest): OwnCollectionSettlementOverview
    suspend fun importCollectionStatement(request: OwnStatementImportRequest): OwnStatementImport
    suspend fun fetchCollectionStatementImport(importId: String): OwnStatementImport
    suspend fun fetchStatementImportHistory(query: String, offset: Int, limit: Int): OwnStatementImportHistoryPage
    suspend fun exportStatementImport(importId: String, reason: String): OwnStatementExportSummary
    suspend fun fetchStatementExportHistory(importId: String? = null, offset: Int = 0, limit: Int = 50): OwnStatementExportHistoryPage
    suspend fun createStatementExportSignedUrl(exportId: String): Pair<String, String>
    suspend fun fetchStatementCollisionGroup(statementRowId: String): OwnStatementCollisionGroup
    suspend fun resolveStatementCollision(requestId: String, statementRowId: String, reason: String, evidenceReference: String): OwnStatementCollisionGroup
    suspend fun reverseStatementCollisionResolution(requestId: String, statementRowId: String, reason: String, evidenceReference: String): OwnStatementCollisionGroup
    suspend fun uploadStatementEvidence(importId: String, fileName: String, mimeType: String, bytes: ByteArray, evidenceType: String, description: String, collisionGroupFingerprint: String?): OwnStatementEvidence
    suspend fun fetchStatementEvidence(importId: String): List<OwnStatementEvidence>
    suspend fun createStatementEvidenceSignedUrl(objectPath: String): String
    suspend fun reviewStatementEvidence(requestId: String, evidenceId: String, expectedStatus: String, decision: String, reason: String)
    suspend fun archiveStatementEvidence(requestId: String, evidenceId: String, expectedStatus: String, reason: String)
    suspend fun restoreStatementEvidence(requestId: String, evidenceId: String, reason: String)
    suspend fun fetchStatementEvidenceRetentionPolicy(): OwnStatementEvidenceRetentionPolicy
    suspend fun setStatementEvidenceRetentionPolicy(requestId: String, retentionDays: Int, reason: String)
    suspend fun fetchStatementDisputes(importId: String): List<OwnStatementDispute>
    suspend fun fetchStatementDisputeQueue(
        query: String, status: String, disputeType: String, priority: String,
        slaFilter: String, offset: Int, limit: Int
    ): OwnStatementDisputeQueuePage
    suspend fun fetchStatementDisputeWorkflow(disputeId: String): OwnStatementDisputeWorkflowSnapshot
    suspend fun updateStatementDisputeWorkflow(
        disputeId: String, assigneeId: String?, assignToMe: Boolean, priority: String?,
        slaDueAt: String?, setSla: Boolean, escalate: Boolean, expectedVersion: Long, reason: String
    ): OwnStatementDisputeWorkflowSnapshot
    suspend fun exportStatementDisputeManifest(disputeId: String, reason: String): String
    suspend fun createStatementDispute(requestId: String, importId: String, statementRowId: String, collectionId: String?, disputeType: String, subject: String, description: String)
    suspend fun updateStatementDispute(requestId: String, disputeId: String, expectedStatus: String, newStatus: String, reason: String)
    suspend fun attachStatementDisputeEvidence(requestId: String, disputeId: String, evidenceId: String, note: String)
}

/** A receipt write may have committed; reconcile the Own collection ledger before retrying. */
class OwnCollectionOutcomeUnknownException(cause: Throwable? = null) :
    Exception("Customer collection outcome is unknown; reconcile the ledger before retrying.", cause)

/** A delivery-cost write may have committed; reconcile its ledger before retrying. */
class OwnDeliveryExpenseOutcomeUnknownException(cause: Throwable? = null) :
    Exception("Delivery expense outcome is unknown; reconcile the ledger before retrying.", cause)

/** Payment recording may have committed; reconcile with the same request ID before retrying. */
class OwnSupplierPayableOutcomeUnknownException(cause: Throwable? = null) :
    Exception("Supplier payable payment outcome is unknown; reconcile using the original request ID before retrying.", cause)
