package com.mmbazaar.admin.feature.ownbusiness.finance.domain

import java.math.BigDecimal

data class OwnExpenseLifecycleEvent(
    val id: String,
    val eventType: String,
    val actorId: String?,
    val reason: String,
    val journalEntryId: String?,
    val createdAt: String
)

data class OwnExpenseJournalSummary(
    val id: String,
    val journalNo: String,
    val journalDate: String,
    val status: String,
    val totalDebit: BigDecimal,
    val totalCredit: BigDecimal
)

data class OwnExpenseLifecycleDetail(
    val expense: OwnExpense,
    val expenseDate: String,
    val status: String,
    val submittedBy: String?,
    val submittedAt: String?,
    val reviewedBy: String?,
    val reviewedAt: String?,
    val reviewReason: String,
    val journal: OwnExpenseJournalSummary?,
    val events: List<OwnExpenseLifecycleEvent>
)

interface OwnExpenseLifecycleRepository {
    suspend fun fetchExpenseLifecycle(expenseId: String): OwnExpenseLifecycleDetail
    suspend fun submitExpense(expenseId: String, reason: String)
    suspend fun reviewExpense(expenseId: String, decision: String, reason: String)
    suspend fun createExpenseJournal(
        expenseId: String, periodId: String, journalDate: String,
        expenseAccountId: String, offsetAccountId: String, reason: String
    ): String
}

/** A journal request may have committed; reload the expense history before retrying. */
class OwnExpenseJournalOutcomeUnknownException(cause: Throwable? = null) :
    Exception("Expense journal outcome is unknown; reconcile expense history before retrying.", cause)
