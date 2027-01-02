package com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain

import java.math.BigDecimal

data class OwnChartAccount(
    val id: String,
    val code: String,
    val name: String,
    val type: String,
    val parentId: String?,
    val controlAccount: Boolean,
    val status: String,
    val description: String
)

data class OwnSettlementAccountMapping(
    val id: String,
    val settlementType: String,
    val provider: String,
    val version: Int,
    val settlementAssetAccountId: String,
    val settlementAssetAccountCode: String,
    val settlementAssetAccountName: String,
    val collectionClearingAccountId: String,
    val collectionClearingAccountCode: String,
    val collectionClearingAccountName: String,
    val providerFeeExpenseAccountId: String,
    val providerFeeExpenseAccountCode: String,
    val providerFeeExpenseAccountName: String,
    val varianceGainAccountId: String,
    val varianceGainAccountCode: String,
    val varianceGainAccountName: String,
    val varianceLossAccountId: String,
    val varianceLossAccountCode: String,
    val varianceLossAccountName: String,
    val effectiveFrom: String,
    val effectiveTo: String,
    val status: String,
    val reason: String,
    val createdBy: String,
    val createdAt: String,
    val approvedBy: String,
    val approvedAt: String,
    val approvalReason: String,
    val rejectedBy: String,
    val rejectedAt: String,
    val rejectionReason: String,
    val retiredBy: String,
    val retiredAt: String,
    val retirementReason: String,
    val updatedAt: String,
    val events: List<OwnSettlementAccountMappingEvent>
)

data class OwnSettlementAccountMappingResolution(
    val resolution: String,
    val sourceType: String,
    val sourceId: String,
    val settlementType: String,
    val provider: String,
    val sourceDate: String,
    val mapping: OwnSettlementAccountMapping?
)

data class OwnSettlementAccountMappingEvent(
    val id: String,
    val eventType: String,
    val previousStatus: String,
    val nextStatus: String,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnSettlementAccountMappingDraft(
    val settlementType: String,
    val provider: String,
    val settlementAssetAccountId: String,
    val collectionClearingAccountId: String,
    val providerFeeExpenseAccountId: String,
    val varianceGainAccountId: String,
    val varianceLossAccountId: String,
    val effectiveFrom: String,
    val effectiveTo: String?,
    val reason: String
)

data class OwnAccountingPeriod(
    val id: String,
    val code: String,
    val name: String,
    val startsOn: String,
    val endsOn: String,
    val status: String,
    val lockReason: String
)

data class OwnJournalLineDraft(
    val accountId: String,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val description: String = "",
    val costCenter: String = ""
)

data class OwnJournalDraft(
    val periodId: String,
    val journalDate: String,
    val description: String,
    val lines: List<OwnJournalLineDraft>,
    val sourceType: String = "",
    val sourceId: String = ""
)

data class OwnJournalSourceContext(
    val sourceType: String,
    val sourceId: String,
    val label: String,
    val sourceAmount: BigDecimal? = null,
    val sourceDate: String = "",
    val settlementType: String = "",
    val provider: String = "",
    val settlementMapping: OwnSettlementAccountMapping? = null,
    val settlementMappingResolution: String = "not_applicable",
    val settlementMappingError: String = ""
)

data class OwnJournalSummary(
    val id: String,
    val number: String,
    val date: String,
    val description: String,
    val status: String,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val createdBy: String
)

data class OwnJournalLine(
    val lineNumber: Int,
    val accountId: String,
    val accountCode: String,
    val accountName: String,
    val description: String,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val costCenter: String
)

data class OwnJournalEvent(
    val id: String,
    val eventType: String,
    val actorId: String,
    val reason: String,
    val occurredAt: String,
    val relatedJournalId: String = "",
    val relatedJournalNumber: String = ""
)

data class OwnJournalSourceReference(
    val status: String,
    val sourceType: String,
    val sourceId: String,
    val recordId: String = "",
    val label: String = "",
    val recordStatus: String = "",
    val amount: BigDecimal? = null,
    val sourceDate: String = "",
    val linkedJournalId: String = "",
    val refundedAmount: BigDecimal? = null,
    val effectiveAmount: BigDecimal? = null,
    val sourceReason: String = "",
    val relatedReturnId: String = "",
    val relatedCollectionId: String = "",
    val relatedPayableId: String = "",
    val sourceRequestId: String = "",
    val paymentChannel: String = "",
    val externalReference: String = "",
    val sourceProvider: String = "",
    val sourceTrackingReference: String = "",
    val sourceActorId: String = ""
)

data class OwnRelatedJournal(
    val relationship: String,
    val id: String,
    val number: String,
    val date: String,
    val status: String
)

data class OwnJournalDetail(
    val id: String,
    val number: String,
    val periodId: String,
    val date: String,
    val description: String,
    val status: String,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val lines: List<OwnJournalLine>,
    val events: List<OwnJournalEvent> = emptyList(),
    val sourceReference: OwnJournalSourceReference = OwnJournalSourceReference("missing", "", ""),
    val relatedJournals: List<OwnRelatedJournal> = emptyList()
)

data class OwnTrialBalanceLine(
    val accountId: String,
    val accountCode: String,
    val accountName: String,
    val accountType: String,
    val debitTotal: BigDecimal,
    val creditTotal: BigDecimal,
    val balance: BigDecimal
)

data class OwnProfitLoss(
    val fromDate: String,
    val toDate: String,
    val revenue: BigDecimal,
    val expenses: BigDecimal
) {
    val netResult: BigDecimal get() = revenue.subtract(expenses)
}

data class OwnBalanceSheet(
    val asOf: String,
    val assets: BigDecimal,
    val liabilities: BigDecimal,
    val equity: BigDecimal
)

data class OwnGeneralLedgerRow(
    val journalDate: String,
    val journalNumber: String,
    val journalEntryId: String,
    val description: String,
    val lineNumber: Int,
    val lineDescription: String,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val runningBalance: BigDecimal
)

interface OwnAccountingRepository {
    suspend fun fetchAccounts(): List<OwnChartAccount>
    suspend fun fetchSettlementAccountMappings(limit: Int = 100): List<OwnSettlementAccountMapping>
    suspend fun fetchSettlementAccountMappingForSource(sourceType: String, sourceId: String): OwnSettlementAccountMappingResolution
    suspend fun createSettlementAccountMapping(draft: OwnSettlementAccountMappingDraft): String
    suspend fun reviewSettlementAccountMapping(id: String, approve: Boolean, reason: String): String
    suspend fun retireSettlementAccountMapping(id: String, reason: String): String
    suspend fun saveAccount(account: OwnChartAccountDraft): String
    suspend fun archiveAccount(accountId: String, reason: String)
    suspend fun fetchPeriods(): List<OwnAccountingPeriod>
    suspend fun fetchPeriodCloseReadiness(): List<OwnAccountingPeriodReadiness>
    suspend fun fetchPeriodAuditEvents(limit: Int = 300): List<OwnAccountingPeriodAuditEvent>
    suspend fun fetchPeriodReopenRequests(): List<OwnPeriodReopenRequest>
    suspend fun createPeriod(code: String, name: String, startsOn: String, endsOn: String): String
    suspend fun setPeriodLocked(periodId: String, locked: Boolean, reason: String)
    suspend fun requestPeriodReopen(periodId: String, reason: String): String
    suspend fun reviewPeriodReopen(requestId: String, approve: Boolean, reason: String)
    suspend fun fetchJournals(status: String = "all", offset: Int = 0, limit: Int = 50): List<OwnJournalSummary>
    suspend fun fetchJournalDetail(id: String): OwnJournalDetail
    suspend fun createJournal(draft: OwnJournalDraft): String
    suspend fun submitJournal(id: String)
    suspend fun reviewJournal(id: String, approve: Boolean, reason: String)
    suspend fun postJournal(id: String)
    suspend fun createJournalReversal(id: String, reversalDate: String, reason: String): String
    suspend fun fetchTrialBalance(asOf: String): List<OwnTrialBalanceLine>
    suspend fun fetchProfitLoss(from: String, to: String): OwnProfitLoss
    suspend fun fetchBalanceSheet(asOf: String): OwnBalanceSheet
    suspend fun fetchGeneralLedger(accountId: String, from: String, to: String, limit: Int = 100): List<OwnGeneralLedgerRow>
}

data class OwnChartAccountDraft(
    val id: String? = null,
    val code: String,
    val name: String,
    val type: String,
    val parentId: String? = null,
    val controlAccount: Boolean = false,
    val description: String = ""
)

data class OwnPeriodReopenRequest(
    val id: String,
    val periodId: String,
    val periodCode: String,
    val periodName: String,
    val status: String,
    val reason: String,
    val requestedBy: String,
    val createdAt: String
)


/** Read-only projection; draft journals are disclosed but do not currently block period lock. */
data class OwnAccountingPeriodReadiness(
    val periodId: String,
    val periodCode: String,
    val periodName: String,
    val startsOn: String,
    val endsOn: String,
    val periodStatus: String,
    val draftJournalCount: Int,
    val submittedJournalCount: Int,
    val approvedJournalCount: Int,
    val rejectedJournalCount: Int,
    val postedJournalCount: Int,
    val reversedJournalCount: Int,
    val linkedSourceJournalCount: Int = 0,
    val missingSourceJournalCount: Int = 0,
    val unresolvedSourceJournalCount: Int = 0,
    val closeBlockerCount: Int,
    val canLock: Boolean,
    val checkedAt: String
)

/** Append-only audit event for Own Business accounting period lifecycle. */
data class OwnAccountingPeriodAuditEvent(
    val id: String,
    val periodId: String,
    val periodCode: String,
    val periodName: String,
    val eventType: String,
    val actorId: String,
    val sourceTable: String,
    val sourceRecordId: String,
    val previousStatus: String,
    val newStatus: String,
    val reason: String,
    val occurredAt: String
)
