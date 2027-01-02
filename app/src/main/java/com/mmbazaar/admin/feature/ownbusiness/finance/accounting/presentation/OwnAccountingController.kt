package com.mmbazaar.admin.feature.ownbusiness.finance.accounting.presentation

import com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnAccountingState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val accounts: List<OwnChartAccount> = emptyList(),
    val settlementMappings: List<OwnSettlementAccountMapping> = emptyList(),
    val periods: List<OwnAccountingPeriod> = emptyList(),
    val periodReadiness: List<OwnAccountingPeriodReadiness> = emptyList(),
    val periodAuditEvents: List<OwnAccountingPeriodAuditEvent> = emptyList(),
    val reopenRequests: List<OwnPeriodReopenRequest> = emptyList(),
    val journals: List<OwnJournalSummary> = emptyList(),
    val journalDetail: OwnJournalDetail? = null,
    val journalDetailLoading: Boolean = false,
    val journalDetailError: String? = null,
    val journalSourceContext: OwnJournalSourceContext? = null,
    val trialBalance: List<OwnTrialBalanceLine> = emptyList(),
    val profitLoss: OwnProfitLoss? = null,
    val balanceSheet: OwnBalanceSheet? = null,
    val generalLedger: List<OwnGeneralLedgerRow> = emptyList(),
    val error: String? = null,
    val notice: String? = null
)

class OwnAccountingController(
    private val repository: OwnAccountingRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnAccountingState())
    private var journalDetailRequestId: Long = 0
    val state: StateFlow<OwnAccountingState> = mutable.asStateFlow()

    fun load() {
        if (mutable.value.loading || mutable.value.saving) return
        mutable.value = mutable.value.copy(loading = true, error = null, notice = null)
        scope.launch {
            try {
                val accounts = repository.fetchAccounts()
                val settlementMappings = repository.fetchSettlementAccountMappings()
                val periods = repository.fetchPeriods()
                val periodReadiness = repository.fetchPeriodCloseReadiness()
                val periodAuditEvents = repository.fetchPeriodAuditEvents()
                val reopenRequests = repository.fetchPeriodReopenRequests()
                val journals = repository.fetchJournals()
                val resolvedSource = mutable.value.journalSourceContext?.let {
                    resolveSettlementMapping(it)
                }
                mutable.value = mutable.value.copy(
                    loading = false, accounts = accounts, settlementMappings = settlementMappings,
                    periods = periods, periodReadiness = periodReadiness,
                    periodAuditEvents = periodAuditEvents,
                    reopenRequests = reopenRequests, journals = journals,
                    journalSourceContext = resolvedSource, error = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(loading = false, error = failure.message ?: "Accounting data লোড হয়নি।")
            }
        }
    }

    fun createSettlementAccountMapping(draft: OwnSettlementAccountMappingDraft) =
        mutate("Settlement account mapping draft তৈরি হয়েছে; approval-এর আগে এটি ব্যবহারযোগ্য নয়।") {
            require(draft.provider.trim().length in 1..120)
            require(draft.effectiveFrom.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
            require(draft.effectiveTo.isNullOrBlank() || draft.effectiveTo.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
            repository.createSettlementAccountMapping(draft)
        }

    fun reviewSettlementAccountMapping(id: String, approve: Boolean, reason: String) =
        mutate(if (approve) "Settlement mapping Finance approval পেয়েছে।" else "Settlement mapping প্রত্যাখ্যাত হয়েছে।") {
            require(reason.trim().length in 3..2000)
            repository.reviewSettlementAccountMapping(id, approve, reason)
        }

    fun retireSettlementAccountMapping(id: String, reason: String) =
        mutate("Settlement mapping retired হয়েছে।") {
            require(reason.trim().length in 3..2000)
            repository.retireSettlementAccountMapping(id, reason)
        }

    fun saveAccount(draft: OwnChartAccountDraft) = mutate("Chart of Accounts সংরক্ষিত হয়েছে।") {
        require(draft.code.isNotBlank() && draft.name.isNotBlank())
        require(draft.type in setOf("asset", "liability", "equity", "revenue", "expense"))
        repository.saveAccount(draft)
    }

    fun archiveAccount(id: String, reason: String) = mutate("Account archive হয়েছে।") {
        repository.archiveAccount(id, reason)
        id
    }

    fun createPeriod(code: String, name: String, from: String, to: String) = mutate("Accounting period তৈরি হয়েছে।") {
        require(code.isNotBlank() && name.isNotBlank() && from.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
            to.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && to >= from)
        repository.createPeriod(code, name, from, to)
    }

    fun lockPeriod(id: String, reason: String) = mutate("Accounting period lock হয়েছে।") {
        repository.setPeriodLocked(id, true, reason)
        id
    }

    fun requestPeriodReopen(id: String, reason: String) = mutate("Period reopen request জমা হয়েছে।") {
        repository.requestPeriodReopen(id, reason)
    }

    fun reviewPeriodReopen(id: String, approve: Boolean, reason: String) = mutate("Period reopen request review হয়েছে।") {
        repository.reviewPeriodReopen(id, approve, reason)
        id
    }

    fun prepareJournalSource(context: OwnJournalSourceContext) {
        require(context.sourceType in setOf("own_collection_settlement", "own_collection_settlement_reversal", "own_customer_collection", "own_customer_refund", "own_supplier_payable_payment", "own_delivery_expense"))
        require(context.sourceId.isNotBlank() && context.label.isNotBlank())
        val settlementSource = context.sourceType in setOf(
            "own_collection_settlement", "own_collection_settlement_reversal"
        )
        val initial = context.copy(
            settlementMapping = null,
            settlementMappingResolution = if (settlementSource) "loading" else "not_applicable",
            settlementMappingError = ""
        )
        mutable.value = mutable.value.copy(
            journalSourceContext = initial,
            notice = "Source-linked journal draft প্রস্তুত করুন; mapping guidance, journal review, posting ও period governance Finance-এর manual control-এ থাকবে।",
            error = null
        )
        if (settlementSource) {
            scope.launch {
                val resolved = resolveSettlementMapping(initial)
                val current = mutable.value.journalSourceContext
                if (current?.sourceType == initial.sourceType && current.sourceId == initial.sourceId) {
                    mutable.value = mutable.value.copy(journalSourceContext = resolved)
                }
            }
        }
    }

    private suspend fun resolveSettlementMapping(
        context: OwnJournalSourceContext
    ): OwnJournalSourceContext {
        if (context.sourceType !in setOf("own_collection_settlement", "own_collection_settlement_reversal")) {
            return context.copy(
                settlementMapping = null,
                settlementMappingResolution = "not_applicable",
                settlementMappingError = ""
            )
        }
        return try {
            val resolution = repository.fetchSettlementAccountMappingForSource(
                context.sourceType, context.sourceId
            )
            context.copy(
                settlementType = resolution.settlementType,
                provider = resolution.provider,
                sourceDate = resolution.sourceDate,
                settlementMapping = resolution.mapping,
                settlementMappingResolution = resolution.resolution,
                settlementMappingError = ""
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            context.copy(
                settlementMapping = null,
                settlementMappingResolution = "lookup_error",
                settlementMappingError = failure.message ?: "Settlement mapping lookup failed."
            )
        }
    }

    fun createJournal(draft: OwnJournalDraft) = mutate("Balanced journal draft তৈরি হয়েছে।") {
        require(draft.lines.size >= 2)
        val debit = draft.lines.fold(java.math.BigDecimal.ZERO) { total, line -> total + line.debit }
        val credit = draft.lines.fold(java.math.BigDecimal.ZERO) { total, line -> total + line.credit }
        require(debit > java.math.BigDecimal.ZERO && debit == credit) { "Journal debit ও credit সমান হতে হবে।" }
        require(draft.lines.all { (it.debit > java.math.BigDecimal.ZERO && it.credit == java.math.BigDecimal.ZERO) ||
            (it.credit > java.math.BigDecimal.ZERO && it.debit == java.math.BigDecimal.ZERO) }) {
            "প্রতিটি journal line-এ debit অথবা credit-এর একটি মাত্র positive value থাকতে হবে।"
        }
        val id = repository.createJournal(draft)
        if (draft.sourceType.isNotBlank() && mutable.value.journalSourceContext?.let {
                it.sourceType == draft.sourceType && it.sourceId == draft.sourceId
            } == true
        ) mutable.value = mutable.value.copy(journalSourceContext = null)
        id
    }

    fun submitJournal(id: String) = mutate("Journal approval queue-তে পাঠানো হয়েছে।") {
        repository.submitJournal(id)
        id
    }

    fun reviewJournal(id: String, approve: Boolean, reason: String) = mutate("Journal review সম্পন্ন হয়েছে।") {
        repository.reviewJournal(id, approve, reason)
        id
    }

    fun postJournal(id: String) = mutate("Approved journal post হয়েছে।") {
        repository.postJournal(id)
        id
    }

    fun createJournalReversal(id: String, reversalDate: String, reason: String) =
        mutate("Reversal journal draft তৈরি হয়েছে; review ও posting প্রয়োজন।") {
            require(reversalDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && reason.trim().length >= 10)
            repository.createJournalReversal(id, reversalDate, reason)
        }

    fun openJournal(id: String) {
        val requestId = ++journalDetailRequestId
        mutable.value = mutable.value.copy(
            journalDetail = null,
            journalDetailLoading = true,
            journalDetailError = null
        )
        scope.launch {
            try {
                val detail = repository.fetchJournalDetail(id)
                if (requestId == journalDetailRequestId) {
                    mutable.value = mutable.value.copy(
                        journalDetail = detail,
                        journalDetailLoading = false,
                        journalDetailError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (requestId == journalDetailRequestId) {
                    mutable.value = mutable.value.copy(journalDetailLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == journalDetailRequestId) {
                    mutable.value = mutable.value.copy(
                        journalDetailLoading = false,
                        journalDetailError = failure.message ?: "Journal detail লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun loadStatements(asOf: String, from: String, to: String) {
        if (mutable.value.loading || mutable.value.saving) return
        mutable.value = mutable.value.copy(loading = true, error = null)
        scope.launch {
            try {
                val trial = repository.fetchTrialBalance(asOf)
                val pnl = repository.fetchProfitLoss(from, to)
                val balance = repository.fetchBalanceSheet(asOf)
                mutable.value = mutable.value.copy(
                    loading = false, trialBalance = trial, profitLoss = pnl, balanceSheet = balance
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(loading = false, error = failure.message ?: "Financial statements লোড হয়নি।")
            }
        }
    }

    fun loadGeneralLedger(accountId: String, from: String, to: String) {
        scope.launch {
            try {
                mutable.value = mutable.value.copy(generalLedger = repository.fetchGeneralLedger(accountId, from, to))
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(error = failure.message ?: "General ledger লোড হয়নি।")
            }
        }
    }

    private fun mutate(message: String, operation: suspend () -> String) {
        if (mutable.value.loading || mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                operation()
                mutable.value = mutable.value.copy(saving = false, notice = message)
                load()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(saving = false, error = failure.message ?: "Accounting operation সম্পন্ন হয়নি।")
            }
        }
    }
}
