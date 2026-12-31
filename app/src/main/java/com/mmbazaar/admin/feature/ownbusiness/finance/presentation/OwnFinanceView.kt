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
        fun search(value: String)
        fun searchCollections(value: String)
        fun add(title: String, amount: String)
        fun recordCollection(orderId: String, amount: String, method: String, paymentChannel: String, reference: String, note: String)
        fun retryCollection()
        fun recordDeliveryExpense(orderId: String, amount: String, provider: String, trackingRef: String, note: String)
        fun loadMoreDeliveryExpenses()
        fun loadMore()
        fun loadMoreCollections()
        fun loadCashDrawer()
        fun openCashDrawer(businessDate: String, openingFloat: String, note: String)
        fun closeCashDrawer(countedCash: String, varianceReason: String)
        fun recordCashMovement(eventType: String, amount: String, reason: String)
        fun openStatementImport()
        fun loadCollectionSettlements()
        fun openSupplierPayable(id: String)
        fun recordSupplierPayablePayment(id: String, amount: String, channel: String, reference: String, reason: String)
        fun retrySupplierPayablePayment()
        fun recordCollectionSettlement(
            settlementType: String, provider: String, batchReference: String,
            feeAmount: String, actualReceived: String, reason: String,
            items: List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementAllocationRequest>
        )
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
    private val collectionStatus = TextView(context)
    private val collectionTotal = TextView(context)
    private val collectionRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val payableStatus = TextView(context)
    private val payableRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val payableDetail = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val addExpenseButton = button("＋ নতুন খরচ যোগ করুন") { showAddDialog() }
    private val loadMoreButton = button("আরও দেখুন") { actions.loadMore() }
    private val loadMoreCollectionsButton = button("আরও collection দেখুন") { actions.loadMoreCollections() }
    private val addCollectionButton = button("＋ গ্রাহকের পেমেন্ট সংগ্রহ যোগ করুন") { showAddCollectionDialog() }
    private val retryCollectionButton = button("একই অনুরোধ নিরাপদে আবার পাঠান") { actions.retryCollection() }.apply { visibility = GONE }
    private val settlementStatus = TextView(context)
    private val settlementSummary = TextView(context)
    private val settlementRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val addSettlementButton = button("＋ COD / Bank / Wallet settlement রেকর্ড") { showSettlementDialog() }
    private val statementImportButton = button("Bank / Wallet Statement Import & Review") { actions.openStatementImport() }
    private val cashDrawerStatus = TextView(context)
    private val cashDrawerSummary = TextView(context)
    private val cashDrawerRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val openCashDrawerButton = button("＋ Cash drawer খুলুন") { showOpenCashDrawerDialog() }
    private val closeCashDrawerButton = button("Cash drawer close করুন") { showCloseCashDrawerDialog() }
    private val cashInButton = button(context.getString(R.string.own_finance_cash_in_button)) { showCashMovementDialog("cash_in") }
    private val cashOutButton = button(context.getString(R.string.own_finance_cash_out_button)) { showCashMovementDialog("cash_out") }
    private val deliveryStatus = TextView(context)
    private val deliveryTotal = TextView(context)
    private val deliveryRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val addDeliveryExpenseButton = button("＋ প্রকৃত ডেলিভারি খরচ যোগ করুন") { showAddDeliveryExpenseDialog() }
    private val loadMoreDeliveryExpensesButton = button("আরও ডেলিভারি খরচ দেখুন") { actions.loadMoreDeliveryExpenses() }

    init {
        isFillViewport = true
        body.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        body.addView(label("নিজস্ব ব্যবসার Finance", 25f, INK, true))
        body.addView(label("ব্যবসার খরচ • নিজস্ব ব্যবসার গ্রাহক সংগ্রহ • Supplier ও Reseller হিসাব আলাদা", 14f, MUTED))
        body.addView(status, spaced()); body.addView(label("Finance Summary", 18f, INK, true), spaced()); body.addView(financeSummary, spaced()); body.addView(totals, spaced())
        body.addView(label("Own physical cash drawer / daily close", 19f, INK, true), spaced())
        body.addView(label("শুধু cash ও COD cash অন্তর্ভুক্ত। Bank, mobile wallet ও card receipt physical cash drawer-এ যোগ হবে না।", 12f, MUTED))
        body.addView(cashDrawerStatus, spaced())
        body.addView(cashDrawerSummary, spaced())
        body.addView(openCashDrawerButton, spaced())
        body.addView(closeCashDrawerButton, spaced())
        body.addView(cashInButton, spaced())
        body.addView(cashOutButton, spaced())
        body.addView(button("Cash drawer refresh") { actions.loadCashDrawer() }, spaced())
        body.addView(cashDrawerRows, spaced())
        body.addView(label("COD courier / Bank / Mobile wallet settlement", 19f, INK, true), spaced())
        body.addView(label("শুধু আগে থেকে recorded actual collection row settle করা যাবে। Fee ও actual received amount operator-entered; কোনো fee rate বা auto-settlement নেই।", 12f, MUTED))
        body.addView(settlementStatus, spaced())
        body.addView(settlementSummary, spaced())
        body.addView(addSettlementButton, spaced())
        body.addView(button("Settlement refresh") { actions.loadCollectionSettlements() }, spaced())
        body.addView(settlementRows, spaced())
        body.addView(label("Own Business Supplier Payables", 19f, INK, true), spaced())
        body.addView(label("Approved supplier invoices-এর payable balance; এটি cash balance বা completed payment নয়।", 12f, MUTED))
        body.addView(payableStatus, spaced())
        body.addView(payableRows, spaced())
        body.addView(payableDetail, spaced())
        body.addView(statementImportButton, spaced())
        body.addView(button("Accounting • COA • Journal • Financial Statements") { actions.openAccounting() }, spaced())
        body.addView(addExpenseButton, spaced()); body.addView(button("রিফ্রেশ") { actions.reload() }, spaced())
        val search = EditText(context).apply { hint = "লোড হওয়া খরচের মধ্যে খুঁজুন"; setSingleLine(true) }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { actions.search(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        body.addView(search, spaced())
        body.addView(button("লোড হওয়া খরচ CSV শেয়ার") { shareExpenseReport() }, spaced())
        body.addView(rows, spaced()); body.addView(loadMoreButton, spaced())
        body.addView(label("গ্রাহকের কাছ থেকে পেমেন্ট সংগ্রহ", 19f, INK, true), spaced())
        body.addView(label("সব রেকর্ড পৃষ্ঠা ধরে লোড হবে • শুধু Own Business", 12f, MUTED))
        body.addView(collectionStatus, spaced()); body.addView(collectionTotal, spaced())
        body.addView(addCollectionButton, spaced())
        body.addView(retryCollectionButton, spaced())
        val collectionSearch = EditText(context).apply {
            hint = "অর্ডার, মাধ্যম বা ট্রানজেকশন রেফারেন্স খুঁজুন"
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
        body.addView(button("Collection CSV শেয়ার") { shareCollectionsReport() }, spaced())
        body.addView(collectionRows, spaced()); body.addView(loadMoreCollectionsButton, spaced())
        body.addView(label("Own Business-এর প্রকৃত ডেলিভারি খরচ", 19f, INK, true), spaced())
        body.addView(label("Courier/provider-কে বাস্তবে দেওয়া খরচ। এটি customer delivery charge থেকে আলাদা।", 12f, MUTED))
        body.addView(deliveryStatus, spaced())
        body.addView(deliveryTotal, spaced())
        body.addView(addDeliveryExpenseButton, spaced())
        body.addView(button("লোড হওয়া delivery expense CSV শেয়ার") { shareDeliveryExpenses() }, spaced())
        body.addView(deliveryRows, spaced())
        body.addView(loadMoreDeliveryExpensesButton, spaced())
        addView(body)
    }

    fun render(state: OwnFinanceState) {
        currentExpenses = state.expenses
        currentCollections = state.collections
        status.text = when {
            state.loading -> "খরচ লোড হচ্ছে…"
            state.saving -> "খরচ সংরক্ষণ হচ্ছে…"
            state.notice != null -> state.notice + (state.error?.let { "\n$it" } ?: "")
            state.error != null -> state.error
            else -> "লোড করা ${state.expenses.size}টি খরচের এন্ট্রি"
        }
        status.setTextColor(if (state.error != null) DANGER else MUTED)
        val money = NumberFormat.getCurrencyInstance(Locale("bn", "BD"))
        totals.text = "লোড হওয়া খরচ: ${money.format(state.loadedExpenseTotal)} • দেখানো: ${state.visibleExpenses.size}টি / ${money.format(state.visibleExpenseTotal)}"
        totals.setTextColor(INK)
        val loadedDeliveryCosts = state.deliveryExpenses.fold(java.math.BigDecimal.ZERO) { total, item -> total.add(item.amount) }
        financeSummary.text = "Customer collections (লোড হওয়া): ${money.format(state.recentCollectionTotal)}\nBusiness expenses (লোড হওয়া): ${money.format(state.loadedExpenseTotal)}\nActual delivery costs (লোড হওয়া): ${money.format(loadedDeliveryCosts)}\nCollection records: ${state.collections.size}টি • Expense records: ${state.expenses.size}টি • Delivery cost records: ${state.deliveryExpenses.size}টি\nএটি পৃথক ledger-এর সারাংশ, Profit বা Cash Balance নয়। আরও রেকর্ড লোড হলে মোট পরিবর্তিত হবে."
        financeSummary.setTextColor(INK)
        financeSummary.setPadding(dp(14), dp(12), dp(14), dp(12))
        financeSummary.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
        payableStatus.text = when {
            state.supplierPayablesLoading -> "Supplier payable ledger লোড হচ্ছে…"
            state.supplierPayablesError != null -> state.supplierPayablesError
            else -> "লোড করা ${state.supplierPayables.size}টি approved supplier payable"
        }
        payableStatus.setTextColor(if (state.supplierPayablesError != null) DANGER else MUTED)
        payableRows.removeAllViews()
        payableDetail.removeAllViews()
        val payableOutstanding = state.supplierPayables.fold(java.math.BigDecimal.ZERO) { total, row ->
            total.add(row.outstandingAmount)
        }
        payableRows.addView(label("Outstanding payable (লোড হওয়া): ${money.format(payableOutstanding)}", 14f, INK, true), spaced())
        state.supplierPayables.forEach { payable ->
            val card = card()
            card.addView(label("${payable.invoiceNumber} • ${payable.vendorName}", 14f, INK, true))
            card.addView(label(
                "Invoice ${money.format(payable.amount)} • Paid ${money.format(payable.paidAmount)} • Outstanding ${money.format(payable.outstandingAmount)}",
                12f, MUTED
            ))
            card.addView(label(
                "Due: ${payable.dueDate ?: "Not set"} • Status: ${payable.status} • Overdue: ${payable.overdueDays} days",
                12f, if (payable.overdueDays > 0) DANGER else MUTED
            ))
            card.addView(button("Payable detail / payment record") { actions.openSupplierPayable(payable.id) }, spaced())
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
            }
            if (detail.status in setOf("open", "partially_paid") && detail.outstandingAmount > java.math.BigDecimal.ZERO) {
                card.addView(button("প্রকৃত supplier payment record করুন") { showSupplierPayablePaymentDialog(detail) }, spaced())
            }
            if (state.supplierPayablePaymentOutcomeUnknown) {
                card.addView(label(state.supplierPayablePaymentError ?: "Payment result unknown", 12f, DANGER))
                card.addView(button("একই request নিরাপদে retry / reconcile করুন") { actions.retrySupplierPayablePayment() }, spaced())
            } else if (state.supplierPayablePaymentError != null) {
                card.addView(label(state.supplierPayablePaymentError, 12f, DANGER))
            }
            payableDetail.addView(card, spaced())
        }
        if (state.supplierPayables.isEmpty() && !state.supplierPayablesLoading && state.supplierPayablesError == null) {
            payableRows.addView(label("কোনো approved supplier payable নেই।", 12f, MUTED))
        }

        cashDrawerStatus.text = when {
            state.cashDrawerLoading -> "Cash drawer status লোড হচ্ছে…"
            state.cashDrawerSaving -> "Cash drawer operation সংরক্ষণ হচ্ছে…"
            state.cashMovementError != null -> state.cashMovementError
            state.cashDrawerError != null -> state.cashDrawerError
            state.cashDrawerNotice != null -> state.cashDrawerNotice
            state.cashDrawerOverview?.activeSession != null -> "একটি Own physical cash drawer session খোলা আছে।"
            else -> "কোনো active cash drawer নেই।"
        }
        cashDrawerStatus.setTextColor(if (state.cashDrawerError != null) DANGER else MUTED)
        val activeCashDrawer = state.cashDrawerOverview?.activeSession
        openCashDrawerButton.visibility = if (activeCashDrawer == null) VISIBLE else GONE
        closeCashDrawerButton.visibility = if (activeCashDrawer != null) VISIBLE else GONE
        openCashDrawerButton.isEnabled = !state.cashDrawerLoading && !state.cashDrawerSaving
        closeCashDrawerButton.isEnabled = !state.cashDrawerLoading && !state.cashDrawerSaving
        cashDrawerRows.removeAllViews()
        if (activeCashDrawer != null) {
            cashDrawerSummary.text = cashDrawerText(activeCashDrawer, money)
            cashDrawerRows.addView(label(
                "Unclassified legacy receipts/refunds cash close-এর expected cash-এ যোগ হয় না। এগুলো আলাদা review করতে হবে।",
                12f, AdminDesignTokens.Status.warning
            ), spaced())
            cashDrawerRows.addView(button("＋ Cash-in movement") { showCashMovementDialog("cash_in") }, spaced())
            cashDrawerRows.addView(button("− Cash-out movement") { showCashMovementDialog("cash_out") }, spaced())
            activeCashDrawer.events.forEach { event ->
                cashDrawerRows.addView(label(
                    "${event.eventType} • ${money.format(event.amount)} • ${formatDate(event.createdAt)}" +
                        event.reason.takeIf(String::isNotBlank)?.let { "\\n$it" }.orEmpty(),
                    11f, MUTED
                ), spaced())
            }
        } else {
            cashDrawerSummary.text = "Physical cash reconciliation-এর জন্য আগে একটি drawer open করুন।"
        }
        state.cashDrawerOverview?.recentSessions?.forEach { session ->
            val card = card()
            card.addView(label("${session.drawerKey} • ${session.businessDate} • Closed", 14f, INK, true))
            card.addView(label(cashDrawerText(session, money), 12f, MUTED))
            cashDrawerRows.addView(card, spaced())
        }

        settlementStatus.text = when {
            state.settlementsLoading -> "Settlement reconciliation লোড হচ্ছে…"
            state.settlementsSaving -> "Settlement batch সংরক্ষণ হচ্ছে…"
            state.settlementsError != null -> state.settlementsError
            state.settlementsNotice != null -> state.settlementsNotice
            else -> "Unsettled COD / bank / wallet collection: ${state.settlementOverview?.unsettledCollections?.size ?: 0}টি"
        }
        settlementStatus.setTextColor(if (state.settlementsError != null) DANGER else MUTED)
        addSettlementButton.isEnabled = !state.settlementsLoading && !state.settlementsSaving &&
            state.settlementOverview?.unsettledCollections?.isNotEmpty() == true
        settlementRows.removeAllViews()
        val settlementOverview = state.settlementOverview
        settlementSummary.text = settlementOverview?.let { overview ->
            val outstanding = overview.unsettledCollections.fold(java.math.BigDecimal.ZERO) { total, row ->
                total.add(row.remainingAmount)
            }
            "Unsettled allocated balance: ${money.format(outstanding)} • Recorded batches: ${overview.batches.size}টি"
        } ?: "Settlement ledger এখনো লোড হয়নি।"
        settlementOverview?.unsettledCollections?.forEach { row ->
            val card = card()
            card.addView(label("Order ${row.orderId} • ${row.paymentChannel}", 14f, INK, true))
            card.addView(label("Collection ${money.format(row.amount)} • Settled ${money.format(row.settledAmount)} • Remaining ${money.format(row.remainingAmount)}", 12f, MUTED))
            if (row.transactionReference.isNotBlank()) card.addView(label("Ref: ${row.transactionReference}", 11f, MUTED))
            settlementRows.addView(card, spaced())
        }
        settlementOverview?.batches?.forEach { batch ->
            val card = card()
            card.addView(label("${batch.settlementType} • ${batch.provider} • ${batch.batchReference}", 14f, INK, true))
            card.addView(label(
                "Gross ${money.format(batch.grossAllocatedAmount)} • Fee ${money.format(batch.feeAmount)} • Expected net ${money.format(batch.expectedNetAmount)} • Actual ${money.format(batch.actualReceivedAmount)} • Variance ${money.format(batch.variance)}",
                12f, MUTED
            ))
            card.addView(label(batch.reason, 11f, MUTED))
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
            card.addView(label("${expense.by} • ${formatDate(expense.createdAt)}", 12f, MUTED))
            rows.addView(card, spaced())
        }
        if (state.visibleExpenses.isEmpty() && !state.loading) {
            rows.addView(label(if (state.expenses.isEmpty()) "এখনও কোনো খরচের এন্ট্রি নেই।" else "কোনো খরচ মেলেনি।", 14f, MUTED))
        }
        collectionStatus.text = when {
            state.collectionsLoading -> "গ্রাহক পেমেন্টের হিসাব লোড হচ্ছে…"
            state.collectionsSaving -> "গ্রাহকের পেমেন্ট সংগ্রহ সংরক্ষণ হচ্ছে…"
            state.collectionOutcomeUnknown -> state.collectionsError ?: "সংগ্রহের ফলাফল নিশ্চিত নয়। Ledger রিফ্রেশ করে যাচাই করুন।"
            state.collectionsError != null -> state.collectionsError
            else -> "লোড করা ${state.collections.size}টি collection record"
        }
        collectionStatus.setTextColor(if (state.collectionsError != null || state.collectionOutcomeUnknown) DANGER else MUTED)
        addCollectionButton.isEnabled = !state.collectionsSaving && !state.collectionsLoading && !state.collectionOutcomeUnknown
        retryCollectionButton.visibility = if (state.collectionOutcomeUnknown) VISIBLE else GONE
        retryCollectionButton.isEnabled = !state.collectionsSaving
        collectionTotal.text = "লোড হওয়া ${state.collections.size} রেকর্ডের মোট: ${money.format(state.recentCollectionTotal)}"
        loadMoreCollectionsButton.isEnabled = !state.collectionsLoading && state.collectionsHasMore
        loadMoreCollectionsButton.visibility = if (state.collectionsHasMore) VISIBLE else GONE
        collectionRows.removeAllViews()
        state.visibleCollections.forEach { row ->
            val card = card()
            card.addView(label("অর্ডার: ${row.orderId}", 15f, INK, true))
            card.addView(label(money.format(row.amount), 18f, AdminDesignTokens.Status.success, true))
            card.addView(label("মাধ্যম: ${row.method} • Channel: ${row.paymentChannel.ifBlank { "Unclassified" }} • ${formatDate(row.receivedAt)}", 12f, MUTED))
            if (row.transactionRef.isNotBlank()) card.addView(label("ট্রানজেকশন: ${row.transactionRef}", 12f, MUTED))
            if (row.note.isNotBlank()) card.addView(label(row.note, 12f, MUTED))
            collectionRows.addView(card, spaced())
        }
        if (state.visibleCollections.isEmpty() && !state.collectionsLoading && state.collectionsError == null) {
            collectionRows.addView(label(if (state.collections.isEmpty()) "এখনও কোনো customer collection রেকর্ড নেই।" else "কোনো collection রেকর্ড মেলেনি।", 14f, MUTED))
        }

        currentSettlementOverview = state.settlementOverview
        currentDeliveryExpenses = state.deliveryExpenses
        deliveryStatus.text = when {
            state.deliveryExpensesLoading -> "ডেলিভারি খরচ লোড হচ্ছে…"
            state.deliveryExpensesSaving -> "ডেলিভারি খরচ সংরক্ষণ হচ্ছে…"
            state.deliveryExpenseOutcomeUnknown -> state.deliveryExpensesError ?: "ফলাফল নিশ্চিত নয়। রিফ্রেশ করে যাচাই করুন।"
            state.deliveryExpensesError != null -> state.deliveryExpensesError
            else -> "লোড করা ${state.deliveryExpenses.size}টি প্রকৃত delivery expense"
        }
        deliveryStatus.setTextColor(if (state.deliveryExpensesError != null || state.deliveryExpenseOutcomeUnknown) DANGER else MUTED)
        addDeliveryExpenseButton.isEnabled = !state.deliveryExpensesSaving && !state.deliveryExpensesLoading && !state.deliveryExpenseOutcomeUnknown
        val deliveryTotalAmount = state.deliveryExpenses.fold(java.math.BigDecimal.ZERO) { total, item -> total.add(item.amount) }
        deliveryTotal.text = "লোড হওয়া প্রকৃত delivery cost: ${money.format(deliveryTotalAmount)}"
        deliveryRows.removeAllViews()
        state.deliveryExpenses.forEach { expense ->
            val card = card()
            card.addView(label("অর্ডার: ${expense.orderId}", 15f, INK, true))
            card.addView(label(money.format(expense.amount), 18f, AdminDesignTokens.Status.error, true))
            if (expense.provider.isNotBlank()) card.addView(label("Provider: ${expense.provider}", 12f, MUTED))
            if (expense.trackingRef.isNotBlank()) card.addView(label("Tracking: ${expense.trackingRef}", 12f, MUTED))
            if (expense.note.isNotBlank()) card.addView(label(expense.note, 12f, MUTED))
            card.addView(label(formatDate(expense.incurredAt), 11f, MUTED))
            deliveryRows.addView(card, spaced())
        }
        if (state.deliveryExpenses.isEmpty() && !state.deliveryExpensesLoading && state.deliveryExpensesError == null) {
            deliveryRows.addView(label("এখনও কোনো প্রকৃত delivery expense রেকর্ড নেই।", 14f, MUTED))
        }
        loadMoreDeliveryExpensesButton.visibility = if (state.deliveryExpensesHasMore) VISIBLE else GONE
        loadMoreDeliveryExpensesButton.isEnabled = state.deliveryExpensesHasMore && !state.deliveryExpensesLoading
    }

    private var currentExpenses: List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense> = emptyList()
    private var currentDeliveryExpenses: List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense> = emptyList()

    private var currentSettlementOverview: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementOverview? = null

    private fun showSettlementDialog() {
        val overview = currentSettlementOverview ?: return
        val channels = listOf("cod_courier", "bank", "mobile_wallet")
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels)
        }
        val provider = inputField("Courier / bank / wallet provider")
        val batchReference = inputField("Provider statement / batch reference")
        val fee = inputField("Recorded fee (৳; unknown হলে 0)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }.apply { setText("0") }
        val actual = inputField("বাস্তবে received amount (৳)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reason = inputField("Settlement reason / note")
        val linePanel = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val editors = overview.unsettledCollections.map { row ->
            val amount = inputField("Allocate from ${row.paymentChannel} • ${row.orderId} • remaining ${row.remainingAmount}", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
            linePanel.addView(label(
                "Order ${row.orderId} • ${row.paymentChannel} • Remaining ${row.remainingAmount}",
                12f, INK, true
            ), spaced())
            linePanel.addView(amount, spaced())
            row to amount
        }
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(label("Settlement type", 12f, MUTED), type, provider, batchReference, fee, actual, reason).forEach { addView(it, spaced()) }
            addView(linePanel, spaced())
        }
        val scroll = ScrollView(context).apply { addView(fields) }
        AlertDialog.Builder(context)
            .setTitle("Record actual settlement batch")
            .setMessage("COD courier, bank ও mobile wallet আলাদা settlement channel। Allocations actual collection row থেকে হবে। Fee manually recorded; expected net = allocated gross − recorded fee; variance = actual received − expected net.")
            .setView(scroll)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Settlement সংরক্ষণ") { _, _ ->
                val settlementType = type.selectedItem?.toString().orEmpty()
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
                        .setMessage("একই channel-এর অন্তত একটি valid allocation, provider, batch reference ও reason দিন।")
                        .setPositiveButton("ঠিক আছে", null).show()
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
        append("Opening float: ${money.format(session.openingFloat)}")
        append("\\nCash collections: ${money.format(session.cashCollections)}")
        append("\\nCash refunds: ${money.format(session.cashRefunds)}")
        append("\\nManual cash movement: ${money.format(session.manualNetMovements)}")
        append("\\nExpected cash: ${money.format(session.expectedCash)}")
        session.countedCash?.let { append("\\nCounted cash: ${money.format(it)}") }
        session.variance?.let { append("\\nVariance: ${money.format(it)}") }
        if (session.varianceReason.isNotBlank()) append("\\nVariance reason: ${session.varianceReason}")
        append("\\nUnclassified collection: ${money.format(session.unclassifiedCollectionAmount)} (${session.unclassifiedCollectionCount})")
        append("\\nUnclassified refund: ${money.format(session.unclassifiedRefundAmount)} (${session.unclassifiedRefundCount})")
    }

    private fun showCashMovementDialog(eventType: String) {
        val amount = inputField("Cash movement amount (৳)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reason = inputField("Movement reason (আবশ্যক)")
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(amount, spaced())
            addView(reason, spaced())
        }
        AlertDialog.Builder(context)
            .setTitle(if (eventType == "cash_in") "Cash-in movement" else "Cash-out movement")
            .setMessage("এটি customer collection/refund নয়। Drawer-এর অন্য physical cash movement আলাদা audit event হিসেবে সংরক্ষণ হবে।")
            .setView(fields)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ") { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    parsed.scale() > 2 || reason.text.toString().isBlank()
                ) {
                    AlertDialog.Builder(context).setMessage("Positive amount ও movement reason লিখুন।")
                        .setPositiveButton("ঠিক আছে", null).show()
                } else actions.recordCashMovement(
                    eventType, parsed.toPlainString(), reason.text.toString().trim()
                )
            }
            .show()
    }

    private fun showOpenCashDrawerDialog() {
        val date = inputField("Business date (YYYY-MM-DD)").apply {
            setText(java.time.LocalDate.now().toString())
        }
        val opening = inputField("Opening cash float (৳)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val note = inputField("Opening note (ঐচ্ছিক)")
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(date, opening, note).forEach { addView(it, spaced()) }
        }
        AlertDialog.Builder(context)
            .setTitle("Own cash drawer opening")
            .setMessage("এক সময়ে একটি physical cash drawer session খোলা রাখা যাবে। Cash/COD cash receipt এই session-এর expected cash-এ যোগ হবে।")
            .setView(fields)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Drawer খুলুন") { _, _ ->
                val amount = runCatching { java.math.BigDecimal(opening.text.toString().trim()) }.getOrNull()
                if (date.text.toString().trim().matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
                    amount != null && amount >= java.math.BigDecimal.ZERO && amount.scale() <= 2
                ) actions.openCashDrawer(date.text.toString().trim(), amount.toPlainString(), note.text.toString())
                else AlertDialog.Builder(context).setMessage("Business date ও opening float সঠিকভাবে দিন।")
                    .setPositiveButton("ঠিক আছে", null).show()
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
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Record", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val parsed = amount.text.toString().trim().toBigDecimalOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO) {
                    amount.error = "সঠিক positive amount দিন।"
                } else if (reason.text.toString().trim().length !in 3..500) {
                    reason.error = "৩–৫০০ অক্ষরের reason দিন।"
                } else {
                    actions.recordCashMovement(eventType, parsed.toPlainString(), reason.text.toString().trim())
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun showCloseCashDrawerDialog() {
        val counted = inputField("বাস্তবে গণনা করা cash (৳)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reason = inputField("Variance থাকলে কারণ (ঐচ্ছিক, variance হলে আবশ্যক)")
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(counted, spaced())
            addView(reason, spaced())
        }
        AlertDialog.Builder(context)
            .setTitle("Own cash drawer close")
            .setMessage("বাস্তবে drawer-এ থাকা cash গণনা করে লিখুন। Expected cash কেবল cash/COD cash receipt, cash refund, opening float ও manual movement থেকে গণনা হয়।")
            .setView(fields)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Close drawer") { _, _ ->
                val amount = runCatching { java.math.BigDecimal(counted.text.toString().trim()) }.getOrNull()
                if (amount != null && amount >= java.math.BigDecimal.ZERO && amount.scale() <= 2) {
                    actions.closeCashDrawer(amount.toPlainString(), reason.text.toString())
                } else AlertDialog.Builder(context)
                    .setMessage("সঠিক counted cash amount দিন।")
                    .setPositiveButton("ঠিক আছে", null).show()
            }
            .show()
    }

    private fun showSupplierPayablePaymentDialog(payable: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSupplierPayable) {
        val amount = inputField("Actual paid amount (max ৳ ${payable.outstandingAmount.toPlainString()}", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val channels = listOf("cash", "bank", "mobile_wallet", "card", "other")
        val channel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels)
        }
        val reference = inputField("Bank / wallet / card transaction reference")
        val reason = inputField("Payment note / reason")
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(label("শুধু বাইরে বাস্তবে payment সম্পন্ন হওয়ার পর এই record দিন। এটি কোনো bank বা wallet transfer initiate করে না।", 12f, MUTED))
            addView(amount, spaced())
            addView(channel, spaced())
            addView(reference, spaced())
            addView(reason, spaced())
        }
        AlertDialog.Builder(context).setTitle("Supplier payable payment")
            .setView(fields).setNegativeButton("বাতিল", null)
            .setPositiveButton("Payment event সংরক্ষণ") { _, _ ->
                actions.recordSupplierPayablePayment(
                    payable.id, amount.text.toString(), channel.selectedItem?.toString().orEmpty(),
                    reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun showAddCollectionDialog() {
        val orderId = inputField("Own order ID")
        val amount = inputField("সংগ্রহের পরিমাণ (৳)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val method = inputField("পেমেন্টের মাধ্যম (Cash / bKash / Nagad)")
        val channels = listOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other")
        val channel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels)
        }
        val reference = inputField("Transaction reference (ঐচ্ছিক)")
        val note = inputField("নোট (ঐচ্ছিক)")
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(orderId, amount, method, label("Payment channel", 12f, MUTED), channel, reference, note).forEach { addView(it, spaced()) }
            addView(label("শুধু সম্পূর্ণ Own Business অর্ডারে প্রকৃত প্রাপ্ত অর্থ রেকর্ড হবে। এটি নিজে থেকে অর্ডার Paid/Delivered বা Revenue করবে না।", 12f, MUTED), spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle("গ্রাহকের পেমেন্ট সংগ্রহ")
            .setView(fields)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cleanOrder = orderId.text.toString().trim()
                val cleanMethod = method.text.toString().trim()
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                when {
                    cleanOrder.isBlank() -> orderId.error = "অর্ডার আইডি লিখুন।"
                    parsed == null || parsed <= java.math.BigDecimal.ZERO || parsed.scale() > 2 -> amount.error = "শূন্যের বেশি পরিমাণ লিখুন (সর্বোচ্চ ২ দশমিক)।"
                    cleanMethod.isBlank() -> method.error = "পেমেন্টের মাধ্যম লিখুন।"
                    else -> {
                        AlertDialog.Builder(context)
                            .setTitle("সংগ্রহ নিশ্চিত করুন")
                            .setMessage("Order: " + cleanOrder + "\nAmount: " + parsed.toPlainString() + "\nMethod: " + cleanMethod + "\nএটি একটি প্রকৃত পেমেন্ট সংগ্রহ রেকর্ড হিসেবে সংরক্ষণ হবে।")
                            .setNegativeButton("ফিরে যান", null)
                            .setPositiveButton("নিশ্চিত ও সংরক্ষণ") { _, _ ->
                                actions.recordCollection(cleanOrder, parsed.toPlainString(), cleanMethod, channel.selectedItem?.toString().orEmpty(), reference.text.toString(), note.text.toString())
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
        val orderId = inputField("Own order ID")
        val amount = inputField("প্রকৃত ডেলিভারি খরচ (৳)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val provider = inputField("Courier / provider (ঐচ্ছিক)")
        val tracking = inputField("Tracking reference (ঐচ্ছিক)")
        val note = inputField("নোট (ঐচ্ছিক)")
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            listOf(orderId, amount, provider, tracking, note).forEach { addView(it, spaced()) }
            addView(label("এখানে শুধু বাস্তবে courier/provider-কে দেওয়া খরচ লিখুন। Customer-এর delivery charge আলাদা এবং এখানে যোগ হবে না।", 12f, MUTED), spaced())
        }
        val dialog = AlertDialog.Builder(context).setTitle("প্রকৃত ডেলিভারি খরচ")
            .setView(fields).setNegativeButton("বাতিল", null).setPositiveButton("সংরক্ষণ", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cleanOrder = orderId.text.toString().trim()
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                when {
                    cleanOrder.isBlank() -> orderId.error = "Own order ID লিখুন।"
                    parsed == null || parsed <= java.math.BigDecimal.ZERO || parsed.scale() > 2 -> amount.error = "শূন্যের বেশি খরচ লিখুন (সর্বোচ্চ ২ দশমিক)।"
                    else -> AlertDialog.Builder(context).setTitle("ডেলিভারি খরচ নিশ্চিত করুন")
                        .setMessage("Order: " + cleanOrder + "\nActual cost: " + parsed.toPlainString() + "\nএটি customer delivery charge নয়।")
                        .setNegativeButton("ফিরে যান", null)
                        .setPositiveButton("নিশ্চিত ও সংরক্ষণ") { _, _ ->
                            actions.recordDeliveryExpense(cleanOrder, parsed.toPlainString(), provider.text.toString(), tracking.text.toString(), note.text.toString())
                            dialog.dismiss()
                        }.show()
                }
            }
        }
        dialog.show()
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
        context.startActivity(Intent.createChooser(intent, "Delivery expense report শেয়ার করুন"))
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
        context.startActivity(Intent.createChooser(intent, "খরচের রিপোর্ট শেয়ার করুন"))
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
        context.startActivity(Intent.createChooser(intent, "Collection রিপোর্ট শেয়ার করুন"))
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE); cornerRadius = dp(14).toFloat(); setStroke(dp(1), AdminDesignTokens.light.border)
        }
    }

    private fun showAddDialog() {
        val title = EditText(context).apply {
            hint = "খরচের বিবরণ"; setSingleLine(true)
            filters = arrayOf(android.text.InputFilter.LengthFilter(240))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        val amount = EditText(context).apply { hint = "পরিমাণ (৳)"; inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; setSingleLine(true) }
        val fields = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), dp(4)); addView(title, spaced()); addView(amount, spaced()) }
        val dialog = AlertDialog.Builder(context).setTitle("নতুন ব্যবসায়িক খরচ").setView(fields).setNegativeButton("বাতিল", null).setPositiveButton("সংরক্ষণ", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cleanTitle = title.text.toString().trim()
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                when {
                    cleanTitle.isEmpty() -> title.error = "খরচের বিবরণ লিখুন।"
                    cleanTitle.length > 240 -> title.error = "সর্বোচ্চ ২৪০ অক্ষর লিখতে পারবেন।"
                    parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO || parsedAmount.scale() > 2 -> amount.error = "শূন্যের বেশি পরিমাণ লিখুন (সর্বোচ্চ ২ দশমিক)।"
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
