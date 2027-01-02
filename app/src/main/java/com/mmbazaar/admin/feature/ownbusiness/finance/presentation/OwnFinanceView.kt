package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnLegacyPaymentChannelRecord
import com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.OwnJournalSourceContext
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementReversalAllocationRequest
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Own Business finance: expenses and its separately recorded customer collection ledger. */
class OwnFinanceView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun openAccounting()
        fun openCostBaseline()
        fun search(value: String)
        fun searchCollections(value: String)
        fun add(title: String, amount: String)
        fun openExpenseLifecycle(expenseId: String)
        fun submitExpense(expenseId: String, reason: String)
        fun reviewExpense(expenseId: String, decision: String, reason: String)
        fun createExpenseJournal(expenseId: String, periodId: String, journalDate: String, expenseAccountId: String, offsetAccountId: String, reason: String)
        fun recordCollection(orderId: String, amount: String, method: String, paymentChannel: String, reference: String, note: String)
        fun retryCollection()
        fun recordDeliveryExpense(orderId: String, amount: String, provider: String, trackingRef: String, note: String)
        fun loadMoreDeliveryExpenses()
        fun loadMore()
        fun loadMoreCollections()
        fun loadCashDrawer()
        fun openCashDrawer(businessDate: String, openingFloat: String, note: String)
        fun closeCashDrawer(countedCash: String, varianceReason: String)
        fun decideCashDrawerClose(decision: String, reason: String)
        fun recordCashMovement(eventType: String, amount: String, reason: String)
        fun loadLegacyPaymentChannelQueue()
        fun classifyLegacyPaymentChannel(
            record: OwnLegacyPaymentChannelRecord, paymentChannel: String, reason: String, reverse: Boolean
        )
        fun openStatementImport()
        fun loadCollectionSettlements()
        fun loadCourierClaimReconciliation()
        fun openSupplierPayable(id: String)
        fun recordSupplierPayablePayment(id: String, amount: String, channel: String, reference: String, reason: String)
        fun retrySupplierPayablePayment()
        fun recordCollectionSettlement(
            settlementType: String, provider: String, batchReference: String,
            feeAmount: String, actualReceived: String, reason: String,
            items: List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementAllocationRequest>
        )
        fun reverseSettlement(
            settlementId: String, reversalReference: String, reason: String,
            items: List<OwnSettlementReversalAllocationRequest>
        )
        fun createAccountingJournal(context: OwnJournalSourceContext)\n        fun openAccountingJournal(journalId: String)
    }
    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(22), dp(20), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val totals = TextView(context)
    private val financeSummary = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val expenseLifecyclePanel = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val collectionStatus = TextView(context)
    private val collectionTotal = TextView(context)
    private val collectionRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val payableStatus = TextView(context)
    private val payableRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val payableDetail = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val courierClaimStatus = TextView(context)
    private val courierClaimRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val addExpenseButton = button(context.getString(R.string.own_finance_ui_add_expense)) { showAddDialog() }
    private val loadMoreButton = button(context.getString(R.string.own_finance_ui_load_more)) { actions.loadMore() }
    private val loadMoreCollectionsButton = button(context.getString(R.string.own_finance_ui_load_more_collections)) { actions.loadMoreCollections() }
    private val addCollectionButton = button(context.getString(R.string.own_finance_ui_add_collection)) { showAddCollectionDialog() }
    private val retryCollectionButton = button(context.getString(R.string.own_finance_ui_retry_collection)) { actions.retryCollection() }.apply { visibility = GONE }
    private val settlementStatus = TextView(context)
    private val settlementSummary = TextView(context)
    private val settlementRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val addSettlementButton = button(context.getString(R.string.own_finance_ui_add_settlement)) { showSettlementDialog() }
    private val statementImportButton = button(context.getString(R.string.own_finance_ui_statement_import)) { actions.openStatementImport() }
    private val cashDrawerStatus = TextView(context)
    private val cashDrawerSummary = TextView(context)
    private val cashDrawerRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val legacyPaymentChannelRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val openCashDrawerButton = button(context.getString(R.string.own_finance_ui_open_drawer)) { showOpenCashDrawerDialog() }
    private val closeCashDrawerButton = button(context.getString(R.string.own_finance_ui_close_drawer)) { showCloseCashDrawerDialog() }
    private val cashInButton = button(context.getString(R.string.own_finance_cash_in_button)) { showCashMovementDialog("cash_in") }
    private val cashOutButton = button(context.getString(R.string.own_finance_cash_out_button)) { showCashMovementDialog("cash_out") }
    private val deliveryStatus = TextView(context)
    private val deliveryTotal = TextView(context)
    private val deliveryRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val addDeliveryExpenseButton = button(context.getString(R.string.own_finance_ui_add_delivery_expense)) { showAddDeliveryExpenseDialog() }
    private val loadMoreDeliveryExpensesButton = button(context.getString(R.string.own_finance_ui_load_more_delivery)) { actions.loadMoreDeliveryExpenses() }

    private var accountingAccounts: List<com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.OwnChartAccount> = emptyList()
    private var accountingPeriods: List<com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.OwnAccountingPeriod> = emptyList()
    private var accountingOptionsLoading: Boolean = true
    private var accountingOptionsError: String? = null

    private fun accountingOptionsFingerprint(): String = buildString {
        accountingAccounts.sortedBy { it.id }.forEach { account ->
            append(account.id).append('|').append(account.status).append('|')
                .append(account.type).append('|').append(account.code).append('|')
                .append(account.name).append(';')
        }
        append("#")
        accountingPeriods.sortedBy { it.id }.forEach { period ->
            append(period.id).append('|').append(period.status).append('|')
                .append(period.startsOn).append('|').append(period.endsOn).append('|')
                .append(period.code).append('|').append(period.name).append(';')
        }
    }

    fun setAccountingOptions(
        accounts: List<com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.OwnChartAccount>,
        periods: List<com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.OwnAccountingPeriod>,
        loading: Boolean,
        error: String?
    ) {
        accountingAccounts = accounts
        accountingPeriods = periods
        accountingOptionsLoading = loading
        accountingOptionsError = error
    }

    init {
        isFillViewport = true
        body.addView(label(context.getString(R.string.own_finance_ui_brand), 12f, MUTED))
        body.addView(label(context.getString(R.string.own_finance_ui_title), 25f, INK, true))
        body.addView(label(context.getString(R.string.own_finance_ui_description), 14f, MUTED))
        body.addView(status, spaced()); body.addView(label(context.getString(R.string.own_finance_ui_summary_title), 18f, INK, true), spaced()); body.addView(financeSummary, spaced()); body.addView(totals, spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_cash_drawer_title), 19f, INK, true), spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_cash_drawer_note), 12f, MUTED))
        body.addView(cashDrawerStatus, spaced())
        body.addView(cashDrawerSummary, spaced())
        body.addView(openCashDrawerButton, spaced())
        body.addView(closeCashDrawerButton, spaced())
        body.addView(cashInButton, spaced())
        body.addView(cashOutButton, spaced())
        body.addView(button(context.getString(R.string.own_finance_ui_cash_drawer_refresh)) { actions.loadCashDrawer() }, spaced())
        body.addView(cashDrawerRows, spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_legacy_channel_title), 19f, INK, true), spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_legacy_channel_note), 12f, MUTED))
        body.addView(button(context.getString(R.string.own_finance_ui_legacy_channel_refresh)) {
            actions.loadLegacyPaymentChannelQueue()
        }, spaced())
        body.addView(legacyPaymentChannelRows, spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_settlement_title), 19f, INK, true), spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_settlement_note), 12f, MUTED))
        body.addView(settlementStatus, spaced())
        body.addView(settlementSummary, spaced())
        body.addView(addSettlementButton, spaced())
        body.addView(button(context.getString(R.string.own_finance_ui_settlement_refresh)) { actions.loadCollectionSettlements() }, spaced())
        body.addView(settlementRows, spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_supplier_payables_title), 19f, INK, true), spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_supplier_payables_note), 12f, MUTED))
        body.addView(payableStatus, spaced())
        body.addView(payableRows, spaced())
        body.addView(payableDetail, spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_courier_claim_reconciliation_title), 19f, INK, true), spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_courier_claim_reconciliation_note), 12f, MUTED))
        body.addView(courierClaimStatus, spaced())
        body.addView(button(context.getString(R.string.own_finance_ui_courier_claim_reconciliation_refresh)) { actions.loadCourierClaimReconciliation() }, spaced())
        body.addView(courierClaimRows, spaced())
        body.addView(statementImportButton, spaced())
        body.addView(button(context.getString(R.string.own_finance_ui_accounting_open)) { actions.openAccounting() }, spaced())
        body.addView(button(context.getString(R.string.own_finance_ui_open_cost_baseline)) { actions.openCostBaseline() }, spaced())
        body.addView(addExpenseButton, spaced()); body.addView(button(context.getString(R.string.own_finance_ui_refresh)) { actions.reload() }, spaced())
        val search = EditText(context).apply { hint = context.getString(R.string.own_finance_ui_expense_search_hint); setSingleLine(true) }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { actions.search(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        body.addView(search, spaced())
        body.addView(button(context.getString(R.string.own_finance_ui_expense_csv)) { shareExpenseReport() }, spaced())
        body.addView(rows, spaced()); body.addView(loadMoreButton, spaced()); body.addView(expenseLifecyclePanel, spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_collections_title), 19f, INK, true), spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_collections_note), 12f, MUTED))
        body.addView(collectionStatus, spaced()); body.addView(collectionTotal, spaced())
        body.addView(addCollectionButton, spaced())
        body.addView(retryCollectionButton, spaced())
        val collectionSearch = EditText(context).apply {
            hint = context.getString(R.string.own_finance_ui_collection_search_hint)
            setSingleLine(true)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    actions.searchCollections(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
        }
        body.addView(collectionSearch, spaced())
        body.addView(button(context.getString(R.string.own_finance_ui_collections_csv)) { shareCollectionsReport() }, spaced())
        body.addView(collectionRows, spaced()); body.addView(loadMoreCollectionsButton, spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_delivery_expenses_title), 19f, INK, true), spaced())
        body.addView(label(context.getString(R.string.own_finance_ui_delivery_expenses_note), 12f, MUTED))
        body.addView(deliveryStatus, spaced())
        body.addView(deliveryTotal, spaced())
        body.addView(addDeliveryExpenseButton, spaced())
        body.addView(button(context.getString(R.string.own_finance_ui_delivery_expenses_csv)) { shareDeliveryExpenses() }, spaced())
        body.addView(deliveryRows, spaced())
        body.addView(loadMoreDeliveryExpensesButton, spaced())
        addView(body)
    }

    fun render(state: OwnFinanceState) {
        currentExpenses = state.expenses
        currentCollections = state.collections
        status.text = when {
            state.loading -> context.getString(R.string.own_finance_ui_loading_expenses)
            state.saving -> context.getString(R.string.own_finance_ui_saving_expenses)
            state.notice != null -> state.notice + (state.error?.let { "\n$it" } ?: "")
            state.error != null -> state.error
            else -> context.getString(R.string.own_finance_ui_loaded_expense_count, state.expenses.size)
        }
        status.setTextColor(if (state.error != null) DANGER else MUTED)
        val money = NumberFormat.getCurrencyInstance(Locale("bn", "BD"))
        totals.text = context.getString(R.string.own_finance_ui_expense_totals, money.format(state.loadedExpenseTotal), state.visibleExpenses.size, money.format(state.visibleExpenseTotal))
        totals.setTextColor(INK)
        val loadedDeliveryCosts = state.deliveryExpenses.fold(java.math.BigDecimal.ZERO) { total, item -> total.add(item.amount) }
        financeSummary.text = context.getString(R.string.own_finance_ui_finance_summary_format, money.format(state.recentCollectionTotal), money.format(state.loadedExpenseTotal), money.format(loadedDeliveryCosts), state.collections.size, state.expenses.size, state.deliveryExpenses.size)
        financeSummary.setTextColor(INK)
        financeSummary.setPadding(dp(14), dp(12), dp(14), dp(12))
        financeSummary.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
        payableStatus.text = when {
            state.supplierPayablesLoading -> context.getString(R.string.own_finance_ui_supplier_payables_loading)
            state.supplierPayablesError != null -> state.supplierPayablesError
            else -> context.getString(R.string.own_finance_ui_supplier_payables_count, state.supplierPayables.size)
        }
        payableStatus.setTextColor(if (state.supplierPayablesError != null) DANGER else MUTED)
        payableRows.removeAllViews()
        payableDetail.removeAllViews()
        val payableOutstanding = state.supplierPayables.fold(java.math.BigDecimal.ZERO) { total, row ->
            total.add(row.outstandingAmount)
        }
        payableRows.addView(label(context.getString(R.string.own_finance_ui_outstanding_payable, money.format(payableOutstanding)), 14f, INK, true), spaced())
        state.supplierPayables.forEach { payable ->
            val card = card()
            card.addView(label("${payable.invoiceNumber} • ${payable.vendorName}", 14f, INK, true))
            card.addView(label(
                context.getString(R.string.own_finance_ui_invoice_paid_outstanding, money.format(payable.amount), money.format(payable.paidAmount), money.format(payable.outstandingAmount)),
                12f, MUTED
            ))
            card.addView(label(
                context.getString(R.string.own_finance_ui_due_status_overdue, payable.dueDate ?: context.getString(R.string.own_finance_ui_due_not_set), payable.status, payable.overdueDays),
                12f, if (payable.overdueDays > 0) DANGER else MUTED
            ))
            card.addView(button(context.getString(R.string.own_finance_ui_payable_detail)) { actions.openSupplierPayable(payable.id) }, spaced())
            payableRows.addView(card, spaced())
        }
        state.supplierPayableDetail?.let { detail ->
            val card = card()
            card.addView(label("${detail.invoiceNumber} • ${detail.vendorName}", 15f, INK, true))
            card.addView(label(
                "Amount ${money.format(detail.amount)} • Paid ${money.format(detail.paidAmount)} • Outstanding ${money.format(detail.outstandingAmount)}",
                12f, MUTED
            ))
            detail.events.forEach { event ->
                card.addView(label(
                    "${event.eventType} • ${money.format(event.amount)} • ${event.paymentChannel} • ${event.externalReference}",
                    12f, MUTED
                ))
                card.addView(label("${event.reason} • ${event.createdAt}", 11f, MUTED))
                if (event.eventType == "payment_recorded") {
                    card.addView(button(context.getString(R.string.own_finance_ui_settlement_create_journal)) {
                        actions.createAccountingJournal(OwnJournalSourceContext(
                            sourceType = "own_supplier_payable_payment",
                            sourceId = event.id,
                            label = context.getString(R.string.own_finance_ui_payable_payment_source_label, detail.invoiceNumber, detail.vendorName),
                            sourceAmount = event.amount,
                            sourceDate = event.createdAt
                        ))
                    }, spaced())
                }
            }
            if (detail.status in setOf("open", "partially_paid") && detail.outstandingAmount > java.math.BigDecimal.ZERO) {
                card.addView(button(context.getString(R.string.own_finance_ui_supplier_payment_record)) { showSupplierPayablePaymentDialog(detail) }, spaced())
            }
            if (state.supplierPayablePaymentOutcomeUnknown) {
                card.addView(label(state.supplierPayablePaymentError ?: context.getString(R.string.own_finance_ui_payment_unknown), 12f, DANGER))
                card.addView(button(context.getString(R.string.own_finance_ui_retry_supplier_payment)) { actions.retrySupplierPayablePayment() }, spaced())
            } else if (state.supplierPayablePaymentError != null) {
                card.addView(label(state.supplierPayablePaymentError, 12f, DANGER))
            }
            payableDetail.addView(card, spaced())
        }
        courierClaimStatus.text = when {
            state.courierClaimReconciliationLoading -> context.getString(R.string.own_finance_ui_courier_claim_reconciliation_loading)
            state.courierClaimReconciliationError != null -> state.courierClaimReconciliationError
            else -> context.getString(R.string.own_finance_ui_courier_claim_reconciliation_count, state.courierClaimReconciliation?.totalClaimCount ?: 0)
        }
        courierClaimStatus.setTextColor(if (state.courierClaimReconciliationError != null) DANGER else MUTED)
        courierClaimRows.removeAllViews()
        state.courierClaimReconciliation?.totalsByCurrency.orEmpty().forEach { total ->
            val card = card()
            card.addView(label(context.getString(R.string.own_finance_ui_courier_claim_currency, total.currencyCode, total.claimCount), 14f, INK, true))
            card.addView(label(context.getString(R.string.own_finance_ui_courier_claim_totals,
                money.format(total.approvedAmount), money.format(total.recoveredAmount), money.format(total.outstandingApprovedAmount)), 12f, MUTED))
            card.addView(label(context.getString(R.string.own_finance_ui_courier_claim_status_counts,
                total.submittedCount, total.underReviewCount, total.approvedCount, total.rejectedCount, total.partiallyRecoveredCount, total.recoveredCount), 11f, MUTED))
            courierClaimRows.addView(card, spaced())
        }
        state.courierClaimReconciliation?.claims.orEmpty().forEach { claim ->
            val card = card()
            card.addView(label("${claim.claimCode} • ${claim.courierName} • ${claim.orderId}", 13f, INK, true))
            card.addView(label(context.getString(R.string.own_finance_ui_courier_claim_item_type_status, claim.claimType, claim.status), 11f, MUTED))
            card.addView(label(context.getString(R.string.own_finance_ui_courier_claim_item_amounts,
                claim.currencyCode, money.format(claim.requestedAmount), money.format(claim.approvedAmount),
                money.format(claim.recoveredAmount), money.format(claim.outstandingApprovedAmount)), 12f, INK))
            card.addView(label(context.getString(R.string.own_finance_ui_courier_claim_item_updated, claim.submittedAt, claim.updatedAt), 10f, MUTED))
            courierClaimRows.addView(card, spaced())
        }
        if (state.courierClaimReconciliation?.itemsTruncated == true) {
            courierClaimRows.addView(label(context.getString(R.string.own_finance_ui_courier_claim_reconciliation_truncated), 11f, MUTED), spaced())
        }
        if (state.courierClaimReconciliation?.claims.isNullOrEmpty() && !state.courierClaimReconciliationLoading && state.courierClaimReconciliationError == null) {
            courierClaimRows.addView(label(context.getString(R.string.own_finance_ui_courier_claim_reconciliation_empty), 12f, MUTED))
        }
        if (state.supplierPayables.isEmpty() && !state.supplierPayablesLoading && state.supplierPayablesError == null) {
            payableRows.addView(label(context.getString(R.string.own_finance_ui_no_supplier_payables), 12f, MUTED))
        }

        cashDrawerStatus.text = when {
            state.cashDrawerLoading -> context.getString(R.string.own_finance_ui_cash_drawer_loading)
            state.cashDrawerSaving -> context.getString(R.string.own_finance_ui_cash_drawer_saving)
            state.cashMovementError != null -> state.cashMovementError
            state.cashDrawerError != null -> state.cashDrawerError
            state.cashDrawerNotice != null -> state.cashDrawerNotice
            state.cashDrawerOverview?.activeSession?.closeStatus == "pending" ->
                context.getString(R.string.own_finance_ui_cash_variance_pending)
            state.cashDrawerOverview?.activeSession != null -> context.getString(R.string.own_finance_ui_cash_drawer_open)
            else -> context.getString(R.string.own_finance_ui_cash_drawer_none)
        }
        cashDrawerStatus.setTextColor(if (state.cashDrawerError != null) DANGER else MUTED)
        val activeCashDrawer = state.cashDrawerOverview?.activeSession
        openCashDrawerButton.visibility = if (activeCashDrawer == null) VISIBLE else GONE
        closeCashDrawerButton.visibility = if (activeCashDrawer != null && activeCashDrawer.closeStatus != "pending") VISIBLE else GONE
        openCashDrawerButton.isEnabled = !state.cashDrawerLoading && !state.cashDrawerSaving
        closeCashDrawerButton.isEnabled = !state.cashDrawerLoading && !state.cashDrawerSaving
        cashDrawerRows.removeAllViews()
        if (activeCashDrawer != null) {
            cashDrawerSummary.text = cashDrawerText(activeCashDrawer, money)
            cashDrawerRows.addView(label(
                context.getString(R.string.own_finance_ui_cash_legacy_warning),
                12f, AdminDesignTokens.Status.warning
            ), spaced())
            if (activeCashDrawer.closeStatus == "pending") {
                cashDrawerRows.addView(label(
                    context.getString(
                        R.string.own_finance_ui_cash_variance_pending_detail,
                        money.format(activeCashDrawer.expectedCash),
                        money.format(activeCashDrawer.countedCash ?: java.math.BigDecimal.ZERO),
                        money.format(activeCashDrawer.variance ?: java.math.BigDecimal.ZERO)
                    ), 12f, AdminDesignTokens.Status.warning
                ), spaced())
                cashDrawerRows.addView(button(context.getString(R.string.own_finance_ui_cash_variance_approve)) {
                    showCashVarianceDecisionDialog("approved")
                }, spaced())
                cashDrawerRows.addView(button(context.getString(R.string.own_finance_ui_cash_variance_reject)) {
                    showCashVarianceDecisionDialog("rejected")
                }, spaced())
            } else {
                cashDrawerRows.addView(button(context.getString(R.string.own_finance_ui_cash_in)) { showCashMovementDialog("cash_in") }, spaced())
                cashDrawerRows.addView(button(context.getString(R.string.own_finance_ui_cash_out)) { showCashMovementDialog("cash_out") }, spaced())
            }
            activeCashDrawer.events.forEach { event ->
                cashDrawerRows.addView(label(
                    "${event.eventType} • ${money.format(event.amount)} • ${formatDate(event.createdAt)}" +
                        event.reason.takeIf(String::isNotBlank)?.let { "\\n$it" }.orEmpty(),
                    11f, MUTED
                ), spaced())
            }
        } else {
            cashDrawerSummary.text = context.getString(R.string.own_finance_ui_cash_drawer_open_prompt)
        }
        state.cashDrawerOverview?.recentSessions?.forEach { session ->
            val card = card()
            card.addView(label(context.getString(R.string.own_finance_ui_closed_session, session.drawerKey, session.businessDate), 14f, INK, true))
            card.addView(label(cashDrawerText(session, money), 12f, MUTED))
            cashDrawerRows.addView(card, spaced())
        }

        legacyPaymentChannelRows.removeAllViews()
        if (state.legacyPaymentChannelLoading) {
            legacyPaymentChannelRows.addView(label(context.getString(R.string.own_finance_ui_legacy_channel_loading), 12f, MUTED))
        } else if (state.legacyPaymentChannelError != null) {
            legacyPaymentChannelRows.addView(label(state.legacyPaymentChannelError, 12f, DANGER))
        } else if (state.legacyPaymentChannelRecords.isEmpty()) {
            legacyPaymentChannelRows.addView(label(context.getString(R.string.own_finance_ui_legacy_channel_empty), 12f, MUTED))
        }
        state.legacyPaymentChannelRecords.forEach { record ->
            val card = card()
            card.addView(label(
                context.getString(
                    R.string.own_finance_ui_legacy_channel_record,
                    record.recordType.uppercase(), record.orderId, money.format(record.amount)
                ), 13f, INK, true
            ))
            card.addView(label(
                context.getString(
                    R.string.own_finance_ui_legacy_channel_status,
                    record.effectiveChannel.ifBlank { context.getString(R.string.own_finance_ui_legacy_channel_unclassified) },
                    record.reference, formatDate(record.recordedAt)
                ), 11f, MUTED
            ))
            if (!record.canChange) {
                card.addView(label(
                    context.getString(R.string.own_finance_ui_legacy_channel_locked),
                    11f, AdminDesignTokens.Status.warning
                ))
            } else {
                val actionLabel = if (record.effectiveChannel.isBlank()) {
                    context.getString(R.string.own_finance_ui_legacy_channel_classify)
                } else context.getString(R.string.own_finance_ui_legacy_channel_reverse)
                card.addView(button(actionLabel) { showLegacyPaymentChannelDialog(record) })
            }
            record.events.forEach { event ->
                card.addView(label(
                    event.eventType + " • " + event.paymentChannel + " • " + formatDate(event.createdAt) +
                        "\n" + event.reason, 10f, MUTED
                ))
            }
            legacyPaymentChannelRows.addView(card, spaced())
        }

        settlementStatus.text = when {
            state.settlementsLoading -> context.getString(R.string.own_finance_ui_settlement_loading)
            state.settlementsSaving -> context.getString(R.string.own_finance_ui_settlement_saving)
            state.settlementsError != null -> state.settlementsError
            state.settlementReversalError != null -> state.settlementReversalError
            state.settlementReversalNotice != null -> state.settlementReversalNotice
            state.settlementsNotice != null -> state.settlementsNotice
            else -> context.getString(R.string.own_finance_ui_unsettled_collections, state.settlementOverview?.unsettledCollections?.size ?: 0)
        }
        settlementStatus.setTextColor(if (state.settlementsError != null || state.settlementReversalError != null) DANGER else MUTED)
        addSettlementButton.isEnabled = !state.settlementsLoading && !state.settlementsSaving &&
            state.settlementOverview?.unsettledCollections?.isNotEmpty() == true
        settlementRows.removeAllViews()
        val settlementOverview = state.settlementOverview
        settlementSummary.text = settlementOverview?.let { overview ->
            val outstanding = overview.unsettledCollections.fold(java.math.BigDecimal.ZERO) { total, row ->
                total.add(row.remainingAmount)
            }
            context.getString(R.string.own_finance_ui_unsettled_balance_batches, money.format(outstanding), overview.batches.size)
        } ?: context.getString(R.string.own_finance_ui_settlement_not_loaded)
        settlementOverview?.providerSummaries?.forEach { summary ->
            val card = card()
            card.addView(label(context.getString(R.string.own_finance_ui_settlement_provider_summary_title,
                summary.settlementType, summary.provider, summary.batchCount), 14f, INK, true))
            card.addView(label(context.getString(R.string.own_finance_ui_settlement_provider_fee_summary,
                money.format(summary.grossAllocatedAmount), money.format(summary.actualFeeAmount),
                money.format(summary.expectedFeeAmount), money.format(summary.feeVarianceAmount)), 12f, MUTED))
            card.addView(label(context.getString(R.string.own_finance_ui_settlement_provider_remittance_summary,
                money.format(summary.expectedNetAmount), money.format(summary.actualReceivedAmount),
                money.format(summary.remittanceVarianceAmount)), 12f, MUTED))
            card.addView(label(context.getString(R.string.own_finance_ui_settlement_provider_reversal_summary,
                money.format(summary.reversedAllocatedAmount)), 11f, WARNING))
            settlementRows.addView(card, spaced())
        }
        settlementOverview?.unsettledCollections?.forEach { row ->
            val card = card()
            card.addView(label(context.getString(R.string.own_finance_ui_order_channel, row.orderId, row.paymentChannel), 14f, INK, true))
            card.addView(label(context.getString(R.string.own_finance_ui_collection_settled_remaining, money.format(row.amount), money.format(row.settledAmount), money.format(row.remainingAmount)), 12f, MUTED))
            if (row.transactionReference.isNotBlank()) card.addView(label(context.getString(R.string.own_finance_ui_reference, row.transactionReference), 11f, MUTED))
            settlementRows.addView(card, spaced())
        }
        settlementOverview?.batches?.forEach { batch ->
            val card = card()
            card.addView(label("${batch.settlementType} • ${batch.provider} • ${batch.batchReference}", 14f, INK, true))
            card.addView(label(
                context.getString(R.string.own_finance_ui_settlement_gross_fee_net_actual_variance, money.format(batch.grossAllocatedAmount), money.format(batch.feeAmount), money.format(batch.expectedNetAmount), money.format(batch.actualReceivedAmount), money.format(batch.variance)),
                12f, MUTED
            ))
            batch.expectedFeeAmount?.let { expectedFee ->
                card.addView(label(
                    context.getString(R.string.own_finance_ui_cod_expected_fee_variance,
                        money.format(expectedFee), money.format(batch.feeVariance ?: java.math.BigDecimal.ZERO)),
                    12f, if ((batch.feeVariance ?: java.math.BigDecimal.ZERO).compareTo(java.math.BigDecimal.ZERO) == 0) MUTED else WARNING
                ), spaced())
            }
            card.addView(label(batch.reason, 11f, MUTED))
            val reversed = batch.reversedAmount
            val effective = batch.effectiveAllocatedAmount ?: batch.grossAllocatedAmount.subtract(reversed).max(java.math.BigDecimal.ZERO)
            card.addView(label(
                context.getString(R.string.own_finance_ui_settlement_reversal_totals, money.format(reversed), money.format(effective)),
                12f, if (reversed > java.math.BigDecimal.ZERO) WARNING else MUTED
            ), spaced())
            batch.items.forEach { item ->
                val itemEffective = item.effectiveAllocatedAmount ?: item.allocatedAmount.subtract(item.reversedAmount).max(java.math.BigDecimal.ZERO)
                card.addView(label(
                    context.getString(R.string.own_finance_ui_settlement_reversal_item, item.orderId, money.format(item.allocatedAmount), money.format(item.reversedAmount), money.format(itemEffective)),
                    11f, MUTED
                ))
            }
            batch.reversals.forEach { reversal ->
                card.addView(label(
                    context.getString(R.string.own_finance_ui_settlement_reversal_event, reversal.reversalReference, money.format(reversal.totalReversedAmount), reversal.createdAt),
                    12f, WARNING
                ), spaced())
                card.addView(label(reversal.reason, 11f, MUTED))
                if (reversal.accountingJournalId.isNotBlank()) {
                    card.addView(label(
                        context.getString(
                            R.string.own_finance_ui_settlement_journal_linked,
                            reversal.accountingJournalNumber,
                            reversal.accountingJournalStatus
                        ), 11f, MUTED
                    ), spaced())
                    card.addView(button(context.getString(R.string.own_finance_ui_settlement_open_journal)) {
                        actions.openAccountingJournal(reversal.accountingJournalId)
                    }, spaced())
                } else {
                    card.addView(button(context.getString(R.string.own_finance_ui_settlement_create_journal)) {
                        actions.createAccountingJournal(OwnJournalSourceContext(
                            sourceType = "own_collection_settlement_reversal",
                            sourceId = reversal.reversalId,
                            label = reversal.reversalReference,
                            sourceAmount = reversal.totalReversedAmount,
                            sourceDate = reversal.createdAt,
                            settlementType = batch.settlementType,
                            provider = batch.provider
                        ))
                    }, spaced())
                }
            }
            if (batch.accountingJournalId.isNotBlank()) {
                card.addView(label(
                    context.getString(
                        R.string.own_finance_ui_settlement_journal_linked,
                        batch.accountingJournalNumber,
                        batch.accountingJournalStatus
                    ), 11f, MUTED
                ), spaced())
                card.addView(button(context.getString(R.string.own_finance_ui_settlement_open_journal)) {
                    actions.openAccountingJournal(batch.accountingJournalId)
                }, spaced())
            } else {
                card.addView(button(context.getString(R.string.own_finance_ui_settlement_create_journal)) {
                    actions.createAccountingJournal(OwnJournalSourceContext(
                        sourceType = "own_collection_settlement",
                        sourceId = batch.settlementId,
                        label = "${batch.provider} • ${batch.batchReference}",
                        sourceAmount = batch.grossAllocatedAmount,
                        sourceDate = batch.createdAt,
                        settlementType = batch.settlementType,
                        provider = batch.provider
                    ))
                }, spaced())
            }
            val canReverse = batch.items.any { item ->
                item.settlementItemId.isNotBlank() &&
                    (item.effectiveAllocatedAmount ?: item.allocatedAmount.subtract(item.reversedAmount)).compareTo(java.math.BigDecimal.ZERO) > 0
            }
            if (canReverse) {
                card.addView(button(
                    if (state.settlementReversalSavingId == batch.settlementId) context.getString(R.string.own_finance_ui_settlement_reversal_saving)
                    else context.getString(R.string.own_finance_ui_settlement_reverse)
                ) { showSettlementReversalDialog(batch) }.apply {
                    isEnabled = state.settlementReversalSavingId == null
                }, spaced())
            }
            settlementRows.addView(card, spaced())
        }

        addExpenseButton.isEnabled = !state.loading && !state.saving
        loadMoreButton.isEnabled = state.hasMore && !state.loading && !state.saving
        loadMoreButton.visibility = if (state.hasMore) VISIBLE else GONE
        rows.removeAllViews()
        state.visibleExpenses.forEach { expense ->
            val card = card()
            card.addView(label(expense.title, 16f, INK, true))
            card.addView(label(money.format(expense.amount), 18f, AdminDesignTokens.Status.success, true))
            card.addView(label(context.getString(R.string.own_finance_ui_expense_by_date, expense.by, formatDate(expense.createdAt)), 12f, MUTED))
            card.addView(button(context.getString(R.string.own_expense_lifecycle_open)) {
                actions.openExpenseLifecycle(expense.id)
            }, spaced())
            rows.addView(card, spaced())
        }
        expenseLifecyclePanel.removeAllViews()
        state.expenseLifecycleDetail?.let { detail ->
            val panel = card()
            panel.addView(label(context.getString(R.string.own_expense_lifecycle_title), 17f, INK, true))
            panel.addView(label(
                context.getString(R.string.own_expense_lifecycle_status, detail.status, detail.expenseDate),
                13f, MUTED
            ), spaced())
            if (detail.reviewReason.isNotBlank()) {
                panel.addView(label(context.getString(R.string.own_expense_lifecycle_review_reason, detail.reviewReason), 12f, MUTED))
            }
            detail.journal?.let { journal ->
                panel.addView(label(
                    context.getString(R.string.own_expense_lifecycle_journal, journal.journalNo, journal.status,
                        money.format(journal.totalDebit), money.format(journal.totalCredit)),
                    12f, MUTED
                ), spaced())
            }
            detail.events.forEach { event ->
                panel.addView(label(
                    context.getString(R.string.own_expense_lifecycle_event, event.eventType, formatDate(event.createdAt)),
                    12f, MUTED
                ))
                if (event.reason.isNotBlank()) panel.addView(label(event.reason, 11f, MUTED))
            }
            when (detail.status) {
                "draft", "rejected" -> panel.addView(button(context.getString(R.string.own_expense_lifecycle_submit)) {
                    showExpenseReasonDialog { reason -> actions.submitExpense(detail.expense.id, reason) }
                }, spaced())
                "submitted" -> {
                    panel.addView(button(context.getString(R.string.own_expense_lifecycle_approve)) {
                        showExpenseReasonDialog { reason -> actions.reviewExpense(detail.expense.id, "approved", reason) }
                    }, spaced())
                    panel.addView(button(context.getString(R.string.own_expense_lifecycle_reject)) {
                        showExpenseReasonDialog { reason -> actions.reviewExpense(detail.expense.id, "rejected", reason) }
                    }, spaced())
                }
                "approved" -> panel.addView(button(context.getString(R.string.own_expense_lifecycle_prepare_journal)) {
                    showExpenseJournalDialog(detail) { period, date, debit, offset, reason ->
                        actions.createExpenseJournal(detail.expense.id, period, date, debit, offset, reason)
                    }
                }, spaced())
            }
            expenseLifecyclePanel.addView(panel)
        }
        state.expenseLifecycleLoadingId?.let {
            expenseLifecyclePanel.addView(label(context.getString(R.string.own_expense_lifecycle_loading), 12f, MUTED))
        }
        state.expenseLifecycleError?.let {
            expenseLifecyclePanel.addView(label(it, 12f, DANGER), spaced())
        }
        state.expenseLifecycleNotice?.let {
            expenseLifecyclePanel.addView(label(it, 12f, AdminDesignTokens.Status.success), spaced())
        }
        if (state.expenseJournalOutcomeUnknown) {
            expenseLifecyclePanel.addView(label(context.getString(R.string.own_expense_lifecycle_unknown), 12f, DANGER))
        }
        if (state.visibleExpenses.isEmpty() && !state.loading) {
            rows.addView(label(if (state.expenses.isEmpty()) context.getString(R.string.own_finance_ui_no_expenses) else context.getString(R.string.own_finance_ui_no_expense_matches), 14f, MUTED))
        }
        collectionStatus.text = when {
            state.collectionsLoading -> context.getString(R.string.own_finance_ui_collections_loading)
            state.collectionsSaving -> context.getString(R.string.own_finance_ui_collections_saving)
            state.collectionOutcomeUnknown -> state.collectionsError ?: context.getString(R.string.own_finance_ui_collection_unknown)
            state.collectionsError != null -> state.collectionsError
            else -> context.getString(R.string.own_finance_ui_loaded_collections, state.collections.size)
        }
        collectionStatus.setTextColor(if (state.collectionsError != null || state.collectionOutcomeUnknown) DANGER else MUTED)
        addCollectionButton.isEnabled = !state.collectionsSaving && !state.collectionsLoading && !state.collectionOutcomeUnknown
        retryCollectionButton.visibility = if (state.collectionOutcomeUnknown) VISIBLE else GONE
        retryCollectionButton.isEnabled = !state.collectionsSaving
        collectionTotal.text = context.getString(R.string.own_finance_ui_collection_total, state.collections.size, money.format(state.recentCollectionTotal))
        loadMoreCollectionsButton.isEnabled = !state.collectionsLoading && state.collectionsHasMore
        loadMoreCollectionsButton.visibility = if (state.collectionsHasMore) VISIBLE else GONE
        collectionRows.removeAllViews()
        state.visibleCollections.forEach { row ->
            val card = card()
            card.addView(label(context.getString(R.string.own_finance_ui_order_label, row.orderId), 15f, INK, true))
            card.addView(label(money.format(row.amount), 18f, AdminDesignTokens.Status.success, true))
            card.addView(label(context.getString(R.string.own_finance_ui_method_channel_date, row.method, row.paymentChannel.ifBlank { context.getString(R.string.own_finance_ui_channel_unclassified) }, formatDate(row.receivedAt)), 12f, MUTED))
            if (row.transactionRef.isNotBlank()) card.addView(label(context.getString(R.string.own_finance_ui_transaction_label, row.transactionRef), 12f, MUTED))
            if (row.note.isNotBlank()) card.addView(label(row.note, 12f, MUTED))
            card.addView(button(context.getString(R.string.own_finance_ui_settlement_create_journal)) {
                actions.createAccountingJournal(OwnJournalSourceContext(
                    sourceType = "own_customer_collection",
                    sourceId = row.id,
                    label = context.getString(R.string.own_finance_ui_order_label, row.orderId),
                    sourceAmount = row.amount,
                    sourceDate = row.receivedAt
                ))
            }, spaced())
            collectionRows.addView(card, spaced())
        }
        if (state.visibleCollections.isEmpty() && !state.collectionsLoading && state.collectionsError == null) {
            collectionRows.addView(label(if (state.collections.isEmpty()) context.getString(R.string.own_finance_ui_no_collections) else context.getString(R.string.own_finance_ui_no_collection_matches), 14f, MUTED))
        }

        currentSettlementOverview = state.settlementOverview
        currentDeliveryExpenses = state.deliveryExpenses
        deliveryStatus.text = when {
            state.deliveryExpensesLoading -> context.getString(R.string.own_finance_ui_delivery_loading)
            state.deliveryExpensesSaving -> context.getString(R.string.own_finance_ui_delivery_saving)
            state.deliveryExpenseOutcomeUnknown -> state.deliveryExpensesError ?: context.getString(R.string.own_finance_ui_delivery_unknown)
            state.deliveryExpensesError != null -> state.deliveryExpensesError
            else -> context.getString(R.string.own_finance_ui_loaded_delivery_count, state.deliveryExpenses.size)
        }
        deliveryStatus.setTextColor(if (state.deliveryExpensesError != null || state.deliveryExpenseOutcomeUnknown) DANGER else MUTED)
        addDeliveryExpenseButton.isEnabled = !state.deliveryExpensesSaving && !state.deliveryExpensesLoading && !state.deliveryExpenseOutcomeUnknown
        val deliveryTotalAmount = state.deliveryExpenses.fold(java.math.BigDecimal.ZERO) { total, item -> total.add(item.amount) }
        deliveryTotal.text = context.getString(R.string.own_finance_ui_delivery_total, money.format(deliveryTotalAmount))
        deliveryRows.removeAllViews()
        state.deliveryExpenses.forEach { expense ->
            val card = card()
            card.addView(label(context.getString(R.string.own_finance_ui_order_label, expense.orderId), 15f, INK, true))
            card.addView(label(money.format(expense.amount), 18f, AdminDesignTokens.Status.error, true))
            if (expense.provider.isNotBlank()) card.addView(label(context.getString(R.string.own_finance_ui_provider_label, expense.provider), 12f, MUTED))
            if (expense.trackingRef.isNotBlank()) card.addView(label(context.getString(R.string.own_finance_ui_tracking_label, expense.trackingRef), 12f, MUTED))
            if (expense.note.isNotBlank()) card.addView(label(expense.note, 12f, MUTED))
            card.addView(label(formatDate(expense.incurredAt), 11f, MUTED))
            card.addView(button(context.getString(R.string.own_finance_ui_delivery_create_journal)) {
                actions.createAccountingJournal(OwnJournalSourceContext(
                    sourceType = "own_delivery_expense",
                    sourceId = expense.id,
                    label = context.getString(R.string.own_finance_ui_delivery_source_label, expense.orderId),
                    sourceAmount = expense.amount,
                    sourceDate = expense.incurredAt
                ))
            }, spaced())
            deliveryRows.addView(card, spaced())
        }
        if (state.deliveryExpenses.isEmpty() && !state.deliveryExpensesLoading && state.deliveryExpensesError == null) {
            deliveryRows.addView(label(context.getString(R.string.own_finance_ui_no_delivery_expenses), 14f, MUTED))
        }
        loadMoreDeliveryExpensesButton.visibility = if (state.deliveryExpensesHasMore) VISIBLE else GONE
        loadMoreDeliveryExpensesButton.isEnabled = state.deliveryExpensesHasMore && !state.deliveryExpensesLoading
    }

    private var currentExpenses: List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense> = emptyList()
    private var currentDeliveryExpenses: List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense> = emptyList()

    private var currentSettlementOverview: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementOverview? = null

    private fun showSettlementReversalDialog(
        batch: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementBatch
    ) {
        val eligibleItems = batch.items.filter { item ->
            item.settlementItemId.isNotBlank() &&
                (item.effectiveAllocatedAmount ?: item.allocatedAmount.subtract(item.reversedAmount))
                    .compareTo(java.math.BigDecimal.ZERO) > 0
        }
        if (eligibleItems.isEmpty()) return
        val reference = inputField(context.getString(R.string.own_finance_ui_settlement_reversal_reference_hint))
        val reason = inputField(context.getString(R.string.own_finance_ui_settlement_reversal_reason_hint)).apply {
            minLines = 2
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        val panel = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val editors = eligibleItems.map { item ->
            val remaining = item.effectiveAllocatedAmount ?: item.allocatedAmount.subtract(item.reversedAmount)
            panel.addView(label(
                context.getString(R.string.own_finance_ui_settlement_reversal_line, item.orderId, remaining.toPlainString()),
                12f, INK, true
            ), spaced())
            val amount = inputField(context.getString(R.string.own_finance_ui_settlement_reversal_amount_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
            panel.addView(amount, spaced())
            item to amount
        }
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(label(context.getString(R.string.own_finance_ui_settlement_reversal_batch, batch.batchReference), 12f, MUTED), spaced())
            addView(reference, spaced())
            addView(reason, spaced())
            addView(panel, spaced())
        }
        val scroll = ScrollView(context).apply { addView(fields) }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_finance_ui_settlement_reversal_title))
            .setMessage(context.getString(R.string.own_finance_ui_settlement_reversal_note))
            .setView(scroll)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_finance_ui_settlement_reversal_submit), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val parsed = editors.map { (item, field) ->
                    val value = field.text.toString().trim()
                    val remaining = item.effectiveAllocatedAmount ?: item.allocatedAmount.subtract(item.reversedAmount)
                    Triple(item, value, if (value.isBlank()) null else runCatching { java.math.BigDecimal(value) }.getOrNull())
                        .also { if (it.third != null && it.third!! > remaining) field.error = context.getString(R.string.own_finance_ui_settlement_reversal_exceeds) }
                }
                val invalid = parsed.any { (item, raw, amount) ->
                    val remaining = item.effectiveAllocatedAmount ?: item.allocatedAmount.subtract(item.reversedAmount)
                    raw.isNotBlank() && (amount == null || amount <= java.math.BigDecimal.ZERO ||
                        amount.scale() > 2 || amount > remaining)
                }
                val allocations = parsed.mapNotNull { (item, raw, amount) ->
                    if (raw.isBlank() || amount == null) null
                    else OwnSettlementReversalAllocationRequest(item.settlementItemId, amount)
                }
                if (reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    invalid || allocations.isEmpty()
                ) {
                    if (reference.text.toString().trim().isBlank()) reference.error = context.getString(R.string.own_finance_ui_settlement_reversal_reference_required)
                    if (reason.text.toString().trim().length !in 3..2000) reason.error = context.getString(R.string.own_finance_ui_settlement_reversal_reason_error)
                    if (allocations.isEmpty()) {
                        AlertDialog.Builder(context).setMessage(context.getString(R.string.own_finance_ui_settlement_reversal_amount_required))
                            .setPositiveButton(context.getString(R.string.common_ok), null).show()
                    }
                } else {
                    actions.reverseSettlement(batch.settlementId, reference.text.toString(), reason.text.toString(), allocations)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun showSettlementDialog() {
        val overview = currentSettlementOverview ?: return
        val channels = listOf("cod_courier", "bank", "mobile_wallet")
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels.map { paymentChannelLabel(it) })
        }
        val provider = inputField(context.getString(R.string.own_finance_ui_settlement_provider_hint))
        val batchReference = inputField(context.getString(R.string.own_finance_ui_batch_reference_hint))
        val fee = inputField(context.getString(R.string.own_finance_ui_recorded_fee_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }.apply { setText("0") }
        val actual = inputField(context.getString(R.string.own_finance_ui_actual_received_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reason = inputField(context.getString(R.string.own_finance_ui_settlement_reason_hint))
        val linePanel = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val editors = overview.unsettledCollections.map { row ->
            val amount = inputField(context.getString(R.string.own_finance_ui_settlement_allocation_hint, paymentChannelLabel(row.paymentChannel), row.orderId, row.remainingAmount.toPlainString()), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
            linePanel.addView(label(
                context.getString(R.string.own_finance_ui_settlement_allocation_row, row.orderId, paymentChannelLabel(row.paymentChannel), row.remainingAmount.toPlainString()),
                12f, INK, true
            ), spaced())
            linePanel.addView(amount, spaced())
            row to amount
        }
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(label(context.getString(R.string.own_finance_ui_settlement_type), 12f, MUTED), type, provider, batchReference, fee, actual, reason).forEach { addView(it, spaced()) }
            addView(linePanel, spaced())
        }
        val scroll = ScrollView(context).apply { addView(fields) }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_finance_ui_settlement_dialog_title))
            .setMessage(context.getString(R.string.own_finance_ui_settlement_dialog_message))
            .setView(scroll)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_finance_ui_settlement_save)) { _, _ ->
                val settlementType = channels.getOrElse(type.selectedItemPosition) { channels.first() }
                val parsedLines = editors.map { (row, input) ->
                    row to runCatching { java.math.BigDecimal(input.text.toString().trim()) }.getOrNull()
                }
                val invalidAllocation = parsedLines.any { (row, amount) ->
                    amount == null || amount < java.math.BigDecimal.ZERO ||
                        amount > row.remainingAmount ||
                        (amount > java.math.BigDecimal.ZERO && row.paymentChannel != settlementType)
                }
                val allocations = parsedLines.mapNotNull { (row, amount) ->
                    amount?.takeIf { it > java.math.BigDecimal.ZERO }?.let {
                        com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementAllocationRequest(
                            row.collectionId, it
                        )
                    }
                }
                val feeText = fee.text.toString().trim()
                val actualText = actual.text.toString().trim()
                if (allocations.isEmpty() || invalidAllocation ||
                    provider.text.isBlank() || batchReference.text.isBlank() ||
                    reason.text.isBlank()
                ) {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_finance_ui_settlement_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null).show()
                } else {
                    actions.recordCollectionSettlement(
                        settlementType, provider.text.toString(), batchReference.text.toString(),
                        feeText, actualText, reason.text.toString(), allocations
                    )
                }
            }
            .show()
    }

    private fun cashDrawerText(
        session: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCashDrawerSnapshot,
        money: NumberFormat
    ) = buildString {
        append(context.getString(R.string.own_finance_ui_cash_opening_summary, money.format(session.openingFloat)))
        append("\n")
        append(context.getString(R.string.own_finance_ui_cash_collections_summary, money.format(session.cashCollections)))
        append("\n")
        append(context.getString(R.string.own_finance_ui_cash_refunds_summary, money.format(session.cashRefunds)))
        append("\n")
        append(context.getString(R.string.own_finance_ui_cash_manual_summary, money.format(session.manualNetMovements)))
        append("\n")
        append(context.getString(R.string.own_finance_ui_cash_expected_summary, money.format(session.expectedCash)))
        session.countedCash?.let { append("\n" + context.getString(R.string.own_finance_ui_cash_counted_summary, money.format(it))) }
        session.variance?.let { append("\n" + context.getString(R.string.own_finance_ui_cash_variance_summary, money.format(it))) }
        if (session.varianceReason.isNotBlank()) append("\n" + context.getString(R.string.own_finance_ui_cash_variance_reason_summary, session.varianceReason))
        append("\n" + context.getString(R.string.own_finance_ui_cash_unclassified_collection_summary, money.format(session.unclassifiedCollectionAmount), session.unclassifiedCollectionCount))
        append("\n" + context.getString(R.string.own_finance_ui_cash_unclassified_refund_summary, money.format(session.unclassifiedRefundAmount), session.unclassifiedRefundCount))
    }

    private fun showOpenCashDrawerDialog() {
        val date = inputField(context.getString(R.string.own_finance_ui_drawer_date_hint)).apply {
            setText(java.time.LocalDate.now().toString())
        }
        val opening = inputField(context.getString(R.string.own_finance_ui_opening_float_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val note = inputField(context.getString(R.string.own_finance_ui_opening_note_hint))
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(date, opening, note).forEach { addView(it, spaced()) }
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_finance_ui_drawer_open_title))
            .setMessage(context.getString(R.string.own_finance_ui_drawer_open_message))
            .setView(fields)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_finance_ui_open_drawer_confirm)) { _, _ ->
                val amount = runCatching { java.math.BigDecimal(opening.text.toString().trim()) }.getOrNull()
                if (date.text.toString().trim().matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
                    amount != null && amount >= java.math.BigDecimal.ZERO && amount.scale() <= 2
                ) actions.openCashDrawer(date.text.toString().trim(), amount.toPlainString(), note.text.toString())
                else AlertDialog.Builder(context).setMessage(context.getString(R.string.own_finance_ui_drawer_open_validation))
                    .setPositiveButton(context.getString(R.string.common_ok), null).show()
            }
            .show()
    }

    private fun showCashMovementDialog(eventType: String) {
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_finance_cash_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply { hint = context.getString(R.string.own_finance_cash_reason_hint); minLines = 2 }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(amount)
            addView(reason)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(if (eventType == "cash_in") R.string.own_finance_cash_in_title else R.string.own_finance_cash_out_title))
            .setMessage(context.getString(R.string.own_finance_cash_movement_message))
            .setView(form)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_finance_ui_cash_record), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val parsed = amount.text.toString().trim().toBigDecimalOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO) {
                    amount.error = context.getString(R.string.own_finance_ui_positive_amount_error)
                } else if (reason.text.toString().trim().length !in 3..500) {
                    reason.error = context.getString(R.string.own_finance_ui_reason_length_error)
                } else {
                    actions.recordCashMovement(eventType, parsed.toPlainString(), reason.text.toString().trim())
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun showLegacyPaymentChannelDialog(record: OwnLegacyPaymentChannelRecord) {
        val reverse = record.effectiveChannel.isNotBlank()
        val channels = listOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other")
        val channel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels)
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_finance_ui_legacy_channel_reason)
            minLines = 2
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            if (!reverse) addView(channel, spaced())
            addView(reason, spaced())
        }
        AlertDialog.Builder(context)
            .setTitle(
                if (reverse) context.getString(R.string.own_finance_ui_legacy_channel_reverse)
                else context.getString(R.string.own_finance_ui_legacy_channel_classify)
            )
            .setMessage(context.getString(R.string.own_finance_ui_legacy_channel_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = reason.text.toString().trim()
                if (value.length !in 3..1000) {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_finance_ui_legacy_channel_reason_required))
                        .setPositiveButton(context.getString(R.string.common_ok), null).show()
                } else {
                    actions.classifyLegacyPaymentChannel(
                        record, channel.selectedItem?.toString().orEmpty(), value, reverse
                    )
                }
            }.show()
    }

    private fun showCashVarianceDecisionDialog(decision: String) {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_finance_ui_cash_variance_decision_reason)
            minLines = 2
        }
        AlertDialog.Builder(context)
            .setTitle(
                if (decision == "approved") context.getString(R.string.own_finance_ui_cash_variance_approve)
                else context.getString(R.string.own_finance_ui_cash_variance_reject)
            )
            .setMessage(context.getString(R.string.own_finance_ui_cash_variance_independent_approval))
            .setView(reason)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = reason.text.toString().trim()
                if (value.length !in 3..1000) {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_finance_ui_cash_variance_reason_required))
                        .setPositiveButton(context.getString(R.string.common_ok), null).show()
                } else actions.decideCashDrawerClose(decision, value)
            }.show()
    }

    private fun showCloseCashDrawerDialog() {
        val counted = inputField(context.getString(R.string.own_finance_ui_counted_cash_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reason = inputField(context.getString(R.string.own_finance_ui_variance_reason_hint))
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(counted, spaced())
            addView(reason, spaced())
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_finance_ui_drawer_close_title))
            .setMessage(context.getString(R.string.own_finance_ui_drawer_close_message))
            .setView(fields)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_finance_ui_close_drawer_confirm)) { _, _ ->
                val amount = runCatching { java.math.BigDecimal(counted.text.toString().trim()) }.getOrNull()
                if (amount != null && amount >= java.math.BigDecimal.ZERO && amount.scale() <= 2) {
                    actions.closeCashDrawer(amount.toPlainString(), reason.text.toString())
                } else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_finance_ui_counted_cash_validation))
                    .setPositiveButton(context.getString(R.string.common_ok), null).show()
            }
            .show()
    }

    private fun showSupplierPayablePaymentDialog(payable: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSupplierPayable) {
        val amount = inputField(context.getString(R.string.own_finance_ui_supplier_paid_amount_hint, payable.outstandingAmount.toPlainString()), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val channels = listOf("cash", "bank", "mobile_wallet", "card", "other")
        val channel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels.map { paymentChannelLabel(it) })
        }
        val reference = inputField(context.getString(R.string.own_finance_ui_supplier_payment_reference_hint))
        val reason = inputField(context.getString(R.string.own_finance_ui_supplier_payment_reason_hint))
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(label(context.getString(R.string.own_finance_ui_supplier_payment_warning), 12f, MUTED))
            addView(amount, spaced())
            addView(channel, spaced())
            addView(reference, spaced())
            addView(reason, spaced())
        }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_finance_ui_supplier_payment_title))
            .setView(fields).setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_finance_ui_supplier_payment_save)) { _, _ ->
                actions.recordSupplierPayablePayment(
                    payable.id, amount.text.toString(), channels.getOrElse(channel.selectedItemPosition) { channels.first() },
                    reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun showAddCollectionDialog() {
        val orderId = inputField(context.getString(R.string.own_finance_ui_own_order_id_hint))
        val amount = inputField(context.getString(R.string.own_finance_ui_collection_amount_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val method = inputField(context.getString(R.string.own_finance_ui_collection_method_hint))
        val channels = listOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other")
        val channel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels.map { paymentChannelLabel(it) })
        }
        val reference = inputField(context.getString(R.string.own_finance_ui_transaction_ref_optional))
        val note = inputField(context.getString(R.string.own_finance_ui_note_optional))
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(orderId, amount, method, label(context.getString(R.string.own_finance_ui_payment_channel), 12f, MUTED), channel, reference, note).forEach { addView(it, spaced()) }
            addView(label(context.getString(R.string.own_finance_ui_collection_policy), 12f, MUTED), spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_finance_ui_collection_title))
            .setView(fields)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cleanOrder = orderId.text.toString().trim()
                val cleanMethod = method.text.toString().trim()
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                when {
                    cleanOrder.isBlank() -> orderId.error = context.getString(R.string.own_finance_ui_order_id_required)
                    parsed == null || parsed <= java.math.BigDecimal.ZERO || parsed.scale() > 2 -> amount.error = context.getString(R.string.own_finance_ui_positive_amount_validation)
                    cleanMethod.isBlank() -> method.error = context.getString(R.string.own_finance_ui_payment_method_required)
                    else -> {
                        AlertDialog.Builder(context)
                            .setTitle(context.getString(R.string.own_finance_ui_collection_confirm_title))
                            .setMessage(context.getString(R.string.own_finance_ui_collection_confirm_message, cleanOrder, parsed.toPlainString(), cleanMethod))
                            .setNegativeButton(context.getString(R.string.own_finance_ui_back_action), null)
                            .setPositiveButton(context.getString(R.string.own_finance_ui_confirm_save)) { _, _ ->
                                actions.recordCollection(cleanOrder, parsed.toPlainString(), cleanMethod, channels.getOrElse(channel.selectedItemPosition) { channels.first() }, reference.text.toString(), note.text.toString())
                                dialog.dismiss()
                            }
                            .show()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showAddDeliveryExpenseDialog() {
        val orderId = inputField(context.getString(R.string.own_finance_ui_own_order_id_hint))
        val amount = inputField(context.getString(R.string.own_finance_ui_delivery_cost_hint), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val provider = inputField(context.getString(R.string.own_finance_ui_provider_optional))
        val tracking = inputField(context.getString(R.string.own_finance_ui_tracking_optional))
        val note = inputField(context.getString(R.string.own_finance_ui_note_optional))
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(orderId, amount, provider, tracking, note).forEach { addView(it, spaced()) }
            addView(label(context.getString(R.string.own_finance_ui_delivery_cost_policy), 12f, MUTED), spaced())
        }
        val dialog = AlertDialog.Builder(context).setTitle(context.getString(R.string.own_finance_ui_delivery_cost_title))
            .setView(fields).setNegativeButton(context.getString(R.string.common_cancel), null).setPositiveButton(context.getString(R.string.common_save), null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cleanOrder = orderId.text.toString().trim()
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                when {
                    cleanOrder.isBlank() -> orderId.error = context.getString(R.string.own_finance_ui_order_id_required)
                    parsed == null || parsed <= java.math.BigDecimal.ZERO || parsed.scale() > 2 -> amount.error = context.getString(R.string.own_finance_ui_positive_amount_validation)
                    else -> AlertDialog.Builder(context).setTitle(context.getString(R.string.own_finance_ui_delivery_cost_confirm_title))
                        .setMessage(context.getString(R.string.own_finance_ui_delivery_cost_confirm_message, cleanOrder, parsed.toPlainString()))
                        .setNegativeButton(context.getString(R.string.own_finance_ui_back_action), null)
                        .setPositiveButton(context.getString(R.string.own_finance_ui_confirm_save)) { _, _ ->
                            actions.recordDeliveryExpense(cleanOrder, parsed.toPlainString(), provider.text.toString(), tracking.text.toString(), note.text.toString())
                            dialog.dismiss()
                        }.show()
                }
            }
        }
        dialog.show()
    }


    private fun paymentChannelLabel(value: String): String = when (value) {
        "cash" -> context.getString(R.string.own_finance_ui_channel_cash)
        "cod_cash" -> context.getString(R.string.own_finance_ui_channel_cod_cash)
        "cod_courier" -> context.getString(R.string.own_finance_ui_channel_cod_courier)
        "bank" -> context.getString(R.string.own_finance_ui_channel_bank)
        "mobile_wallet" -> context.getString(R.string.own_finance_ui_channel_mobile_wallet)
        "card" -> context.getString(R.string.own_finance_ui_channel_card)
        "other" -> context.getString(R.string.own_finance_ui_channel_other)
        else -> value
    }

    private fun inputField(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT) =
        EditText(context).apply {
            hint = hintText
            inputType = type
            setSingleLine(true)
            textSize = 15f
        }

    private fun shareDeliveryExpenses() {
        if (currentDeliveryExpenses.isEmpty()) return
        val csv = buildString {
            appendLine("id,order_id,amount,provider,tracking_ref,note,incurred_at")
            currentDeliveryExpenses.forEach { expense ->
                appendLine(listOf(expense.id, expense.orderId, expense.amount.toPlainString(), expense.provider, expense.trackingRef, expense.note, expense.incurredAt).joinToString(",") { csvCell(it) })
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Delivery Expenses")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.own_finance_ui_delivery_expenses_csv)))
    }

    private fun shareExpenseReport() {
        if (currentExpenses.isEmpty()) return
        val csv = buildString {
            appendLine("expense_id,title,amount,recorded_by,created_at")
            currentExpenses.forEach { expense ->
                appendLine(listOf(
                    expense.id, expense.title, expense.amount.toPlainString(),
                    expense.by, expense.createdAt
                ).joinToString(",") { csvCell(it) })
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Business Expense Ledger")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.own_finance_ui_expense_csv)))
    }

    private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    private var currentCollections: List<OwnCustomerCollection> = emptyList()

    private fun shareCollectionsReport() {
        if (currentCollections.isEmpty()) return
        val csv = buildString {
            appendLine("collection_id,order_id,amount,method,payment_channel,transaction_ref,received_at,note")
            currentCollections.forEach { row ->
                appendLine(listOf(
                    row.id, row.orderId, row.amount.toPlainString(), row.method,
                    row.paymentChannel, row.transactionRef, row.receivedAt, row.note
                ).joinToString(",") { csvCell(it) })
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Customer Collections")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.own_finance_ui_collections_csv)))
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE); cornerRadius = dp(14).toFloat(); setStroke(dp(1), AdminDesignTokens.light.border)
        }
    }

    private fun showExpenseReasonDialog(onSubmit: (String) -> Unit) {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_expense_lifecycle_reason_hint)
            minLines = 2
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_expense_lifecycle_reason_title))
            .setView(reason)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = reason.text.toString().trim()
                if (value.length < 4) reason.error = context.getString(R.string.own_expense_lifecycle_reason_invalid)
                else { onSubmit(value); dialog.dismiss() }
            }
        }
        dialog.show()
    }

    private fun showExpenseJournalDialog(
        detail: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseLifecycleDetail,
        onSubmit: (String, String, String, String, String) -> Unit
    ) {
        if (accountingOptionsLoading || accountingOptionsError != null) {
            val message = if (accountingOptionsLoading)
                context.getString(R.string.own_expense_lifecycle_accounts_loading)
            else accountingOptionsError ?: context.getString(R.string.own_expense_lifecycle_accounting_options_missing)
            AlertDialog.Builder(context).setMessage(message)
                .setPositiveButton(context.getString(R.string.common_ok), null).show()
            return
        }
        val optionFingerprintAtOpen = accountingOptionsFingerprint()
        val openPeriods = accountingPeriods.filter { it.status.equals("open", true) }
            .sortedBy { it.startsOn }
        val activeExpenseAccounts = accountingAccounts.filter {
            it.status.equals("active", true) && it.type.equals("expense", true)
        }.sortedBy { it.code }
        val activeOffsetAccounts = accountingAccounts.filter {
            it.status.equals("active", true) &&
                (it.type.equals("asset", true) || it.type.equals("liability", true))
        }.sortedBy { it.code }
        if (openPeriods.isEmpty() || activeExpenseAccounts.isEmpty() || activeOffsetAccounts.isEmpty()) {
            val reason = accountingOptionsError
                ?: context.getString(R.string.own_expense_lifecycle_accounting_options_missing)
            AlertDialog.Builder(context).setMessage(reason)
                .setPositiveButton(context.getString(R.string.common_ok), null).show()
            return
        }
        fun selector(labels: List<String>) = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, labels
            )
        }
        val period = selector(openPeriods.map { "${it.code} • ${it.name} (${it.startsOn} – ${it.endsOn})" })
        val date = EditText(context).apply {
            hint = context.getString(R.string.own_expense_lifecycle_journal_date_hint)
            setSingleLine(true)
            setText(detail.expenseDate)
        }
        val debit = selector(activeExpenseAccounts.map { "${it.code} • ${it.name}" })
        val offset = selector(activeOffsetAccounts.map { "${it.code} • ${it.name} (${it.type})" })
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_expense_lifecycle_journal_reason_hint)
            setSingleLine(true)
        }
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(label(context.getString(R.string.own_expense_lifecycle_period_selector), 12f, MUTED), spaced())
            addView(period, spaced())
            addView(date, spaced())
            addView(label(context.getString(R.string.own_expense_lifecycle_expense_account_selector), 12f, MUTED), spaced())
            addView(debit, spaced())
            addView(label(context.getString(R.string.own_expense_lifecycle_offset_account_selector), 12f, MUTED), spaced())
            addView(offset, spaced())
            addView(reason, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_expense_lifecycle_prepare_journal))
            .setMessage(context.getString(R.string.own_expense_lifecycle_journal_note))
            .setView(fields)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (accountingOptionsLoading || accountingOptionsError != null ||
                    accountingOptionsFingerprint() != optionFingerprintAtOpen
                ) {
                    dialog.dismiss()
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_expense_lifecycle_options_changed))
                        .setPositiveButton(context.getString(R.string.common_ok), null).show()
                    return@setOnClickListener
                }
                val selectedPeriod = openPeriods.getOrNull(period.selectedItemPosition)
                val selectedDebit = activeExpenseAccounts.getOrNull(debit.selectedItemPosition)
                val selectedOffset = activeOffsetAccounts.getOrNull(offset.selectedItemPosition)
                val journalDate = date.text.toString().trim()
                val parsedDate = runCatching { java.time.LocalDate.parse(journalDate) }.getOrNull()
                when {
                    selectedPeriod == null -> period.requestFocus()
                    parsedDate == null -> date.error = context.getString(R.string.own_expense_lifecycle_field_required)
                    parsedDate.isBefore(java.time.LocalDate.parse(selectedPeriod.startsOn)) ||
                        parsedDate.isAfter(java.time.LocalDate.parse(selectedPeriod.endsOn)) ->
                        date.error = context.getString(R.string.own_expense_lifecycle_date_outside_period)
                    selectedDebit == null -> debit.requestFocus()
                    selectedOffset == null -> offset.requestFocus()
                    selectedDebit.id == selectedOffset.id ->
                        AlertDialog.Builder(context).setMessage(context.getString(R.string.own_expense_lifecycle_accounts_must_differ))
                            .setPositiveButton(context.getString(R.string.common_ok), null).show()
                    reason.text.toString().trim().length < 10 ->
                        reason.error = context.getString(R.string.own_expense_lifecycle_reason_required)
                    else -> {
                        onSubmit(
                            selectedPeriod.id, journalDate, selectedDebit.id,
                            selectedOffset.id, reason.text.toString().trim()
                        )
                        dialog.dismiss()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showAddDialog() {
        val title = EditText(context).apply {
            hint = context.getString(R.string.own_finance_ui_expense_title_hint); setSingleLine(true)
            filters = arrayOf(android.text.InputFilter.LengthFilter(240))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        val amount = EditText(context).apply { hint = context.getString(R.string.own_finance_ui_expense_amount_hint); inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; setSingleLine(true) }
        val fields = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), dp(4)); addView(title, spaced()); addView(amount, spaced()) }
        val dialog = AlertDialog.Builder(context).setTitle(context.getString(R.string.own_finance_ui_expense_dialog_title)).setView(fields).setNegativeButton(context.getString(R.string.common_cancel), null).setPositiveButton(context.getString(R.string.common_save), null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cleanTitle = title.text.toString().trim()
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                when {
                    cleanTitle.isEmpty() -> title.error = context.getString(R.string.own_finance_ui_expense_description_required)
                    cleanTitle.length > 240 -> title.error = context.getString(R.string.own_finance_ui_expense_title_length)
                    parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO || parsedAmount.scale() > 2 -> amount.error = context.getString(R.string.own_finance_ui_positive_amount_validation)
                    else -> { actions.add(cleanTitle, amount.text.toString()); dialog.dismiss() }
                }
            }
        }
        dialog.show()
    }

    private fun formatDate(value: String) = runCatching {
        DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale("bn", "BD")).format(Instant.parse(value).atZone(ZoneId.systemDefault()))
    }.getOrDefault(value)
    private fun button(value: String, action: () -> Unit) = Button(context).apply { text = value; isAllCaps = false; setOnClickListener { action() } }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(context).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun spaced() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private companion object { val INK = AdminDesignTokens.light.textPrimary; val MUTED = AdminDesignTokens.light.textSecondary; val DANGER = AdminDesignTokens.Status.error }
}
