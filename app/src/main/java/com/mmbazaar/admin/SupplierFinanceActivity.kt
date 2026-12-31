package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.net.Uri
import android.provider.OpenableColumns
import android.text.InputType
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.supplier.domain.SupplierEarnedProfit
import com.mmbazaar.admin.feature.supplier.domain.SupplierFinanceCandidate
import com.mmbazaar.admin.feature.supplier.domain.SupplierFinanceSnapshot
import com.mmbazaar.admin.feature.supplier.domain.SupplierFinanceCsvExport
import com.mmbazaar.admin.feature.supplier.domain.SupplierFinanceAgingReport
import com.mmbazaar.admin.feature.supplier.domain.SupplierReceivableAgeBucket
import com.mmbazaar.admin.feature.supplier.domain.SupplierRemittance
import com.mmbazaar.admin.feature.supplier.domain.SupplierRemittanceEvidence
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.util.Locale

/** Supplier finance uses explicit confirmed-profit, actual-remittance and allocation ledgers. */
class SupplierFinanceActivity : ScopedPreferencesActivity() {
    override fun preferencesScopeKey(): String = "supplier"

    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var snapshot: SupplierFinanceSnapshot? = null
    private lateinit var body: LinearLayout
    private lateinit var status: TextView
    private var loading = false
    private var pendingRemittanceEvidence: SupplierRemittance? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_FINANCE)) {
            finish()
            return
        }
        buildScreen()
        load()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildScreen() {
        window.statusBarColor = BACKGROUND
        window.navigationBarColor = BACKGROUND
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setBackgroundColor(BACKGROUND)
        }
        root.addView(SupplierBusinessNavigation.header(this, "Supplier Finance"))
        root.addView(text(
            "Earned Profit, Supplier Receivable, প্রকৃত Remittance এবং Delivery Expense আলাদা লেজারে দেখানো হয়। Supplier-collected COD এখানে Cash Received বা Revenue নয়।",
            12f, MUTED
        ))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("ফিরে যান") { finish() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("রিফ্রেশ") { load() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("CSV রিপোর্ট") { shareFinanceReport() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("Supplier Statement") { shareStatementReport() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(actions)
        status = text("Finance ledger লোড হচ্ছে…", 13f, MUTED)
        root.addView(status)
        val scroll = ScrollView(this)
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun load() {
        if (loading) return
        loading = true
        status.text = "Supplier finance ledger লোড হচ্ছে…"
        scope.launch {
            runCatching { requireNotNull(app.supplierFinanceRepository).fetchSnapshot() }
                .onSuccess {
                    snapshot = it
                    status.text = "Ledger আপডেট হয়েছে"
                    render(it)
                }
                .onFailure {
                    status.text = "Finance ledger লোড করা যায়নি: ${it.message ?: "অজানা সমস্যা"}"
                    body.removeAllViews()
                    body.addView(text("Finance permission, supplier profile ও ledger access যাচাই করে আবার রিফ্রেশ করুন।", 14f, ERROR))
                }
            loading = false
        }
    }

    private fun shareFinanceReport() {
        val current = snapshot
        if (current == null) {
            status.text = "রিপোর্ট তৈরির আগে Finance ledger লোড করুন।"
            return
        }
        val csv = SupplierFinanceCsvExport.toCsv(current)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Supplier Finance Report")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        startActivity(Intent.createChooser(send, "Supplier Finance রিপোর্ট শেয়ার করুন"))
    }
    private fun shareStatementReport() {
        val current = snapshot
        if (current == null) {
            status.text = "Statement তৈরির আগে Finance ledger লোড করুন।"
            return
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Supplier Statement")
            putExtra(Intent.EXTRA_TEXT, SupplierFinanceAgingReport.statementCsv(current))
        }
        startActivity(Intent.createChooser(send, "Supplier Statement শেয়ার করুন"))
    }

    private fun render(data: SupplierFinanceSnapshot) {
        body.removeAllViews()
        val supplierNames = data.suppliers.associate { it.id to it.name }
        val metrics = listOf(
            "নিশ্চিত Earned Profit" to data.confirmedEarnedProfit,
            "প্রকৃত Remittance / Cash Received" to data.cashReceived,
            "বকেয়া Supplier Receivable" to data.outstandingReceivable,
            "Unallocated Remittance" to data.unallocatedRemittance,
            "Prepaid Delivery Expense" to data.deliveryExpenseTotal
        )
        metrics.forEach { (label, amount) -> body.addView(metricCard(label, money(amount)), spaced()) }
        val agingRows = SupplierFinanceAgingReport.agingRows(
            data, java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dhaka"))
        )
        val agingTotals = SupplierFinanceAgingReport.agingTotals(agingRows)
        body.addView(sectionTitle("Supplier Receivable Aging"))
        body.addView(text("বয়স গণনা Due confirmation তারিখ থেকে; এটি চুক্তিভিত্তিক payment overdue নির্ধারণ করে না।", 12f, MUTED), spaced())
        SupplierReceivableAgeBucket.entries.forEach { bucket ->
            val amount = agingTotals[bucket] ?: BigDecimal.ZERO
            body.addView(metricCard(bucket.label, money(amount)), spaced())
        }
        body.addView(text(
            "নিয়ম: Delivered + supplier agreement অনুযায়ী কমিশন due নিশ্চিত হলেই Earned Profit। Remittance কেবল explicit allocation-এর মাধ্যমে matching Receivable কমায়।",
            12f, MUTED
        ), spaced())
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        buttons.addView(button("Delivered item-এর কমিশন নিশ্চিত করুন (${data.candidates.size})") { showConfirmEarnedProfit(data) }, spaced())
        buttons.addView(button("নতুন প্রকৃত Remittance রেকর্ড করুন") { showRecordRemittance(data) }, spaced())
        buttons.addView(button("প্রকৃত Supplier Delivery Expense রেকর্ড করুন") { showRecordDeliveryExpense(data) }, spaced())
        body.addView(buttons, spaced())

        body.addView(sectionTitle("Earned Profit ও Receivable"))
        val confirmed = data.earnedProfits.filter { it.dueConfirmed }
        if (confirmed.isEmpty()) body.addView(text("এখনো কোনো কমিশন due হিসেবে নিশ্চিত করা হয়নি।", 13f, MUTED), spaced())
        confirmed.forEach { profit ->
            val supplier = supplierNames[profit.supplierId] ?: profit.supplierId
            val allocated = data.allocatedToProfit(profit.id)
            val outstanding = data.outstandingForProfit(profit)
            val card = card()
            card.addView(text("$supplier  •  Order #${profit.orderId}", 15f, INK, true))
            card.addView(text("কমিশন: ৳${money(profit.commissionAmount)}  •  Allocated: ৳${money(allocated)}", 13f, MUTED))
            card.addView(text("Supplier Receivable: ৳${money(outstanding)}", 13f, if (outstanding > BigDecimal.ZERO) ERROR else GREEN))
            card.addView(text("Basis: ${profit.commissionBasis}  •  Rate: ${profit.commissionRate?.toPlainString() ?: "রেকর্ড নেই"}", 12f, MUTED))
            card.addView(text("Due confirmed: ${profit.confirmedAt.ifBlank { profit.createdAt }}", 11f, MUTED))
            body.addView(card, spaced())
        }
        val pending = data.earnedProfits.filterNot { it.dueConfirmed }
        if (pending.isNotEmpty()) {
            body.addView(sectionTitle("এখনো Due Confirm হয়নি"))
            pending.forEach { row ->
                body.addView(text("${supplierNames[row.supplierId] ?: row.supplierId} • #${row.orderId} • ৳${money(row.commissionAmount)}", 12f, MUTED), spaced())
            }
        }

        body.addView(sectionTitle("প্রকৃত Supplier Remittance"))
        if (data.remittances.isEmpty()) body.addView(text("কোনো Remittance রেকর্ড নেই।", 13f, MUTED), spaced())
        data.remittances.forEach { remittance ->
            val allocated = data.allocatedFromRemittance(remittance.id)
            val unallocated = data.unallocatedForRemittance(remittance)
            val card = card()
            card.addView(text("${supplierNames[remittance.supplierId] ?: remittance.supplierId}  •  ৳${money(remittance.amount)}", 15f, INK, true))
            card.addView(text("${methodLabel(remittance.method)}  •  ${remittance.receivedAt}", 12f, MUTED))
            if (remittance.transactionRef.isNotBlank()) card.addView(text("Ref: ${remittance.transactionRef}", 12f, MUTED))
            card.addView(text("Allocated: ৳${money(allocated)}  •  Unallocated: ৳${money(unallocated)}", 12f, if (unallocated > BigDecimal.ZERO) ERROR else GREEN))
            if (remittance.note.isNotBlank()) card.addView(text(remittance.note, 12f, MUTED))
            if (unallocated > BigDecimal.ZERO) card.addView(button("Earned Profit-এ বরাদ্দ করুন") { showAllocate(remittance, data) }, spaced())
            card.addView(button("Payment proof / evidence দেখুন") { showRemittanceEvidence(remittance) }, spaced())
            body.addView(card, spaced())
        }

        body.addView(sectionTitle("Supplier Delivery Expense (আলাদা খরচ)"))
        if (data.deliveryExpenses.isEmpty()) body.addView(text("কোনো delivery expense record নেই।", 13f, MUTED), spaced())
        data.deliveryExpenses.forEach { expense ->
            val card = card()
            card.addView(text("${supplierNames[expense.supplierId] ?: expense.supplierId}  •  Order #${expense.orderId}", 14f, INK, true))
            card.addView(text("Paid: ৳${money(expense.amount)}  •  ${methodLabel(expense.method)}", 12f, MUTED))
            card.addView(text("${expense.paidAt}  •  ${expense.transactionRef}", 11f, MUTED))
            if (expense.note.isNotBlank()) card.addView(text(expense.note, 12f, MUTED))
            body.addView(card, spaced())
        }
    }

    private fun showConfirmEarnedProfit(data: SupplierFinanceSnapshot) {
        if (data.candidates.isEmpty()) {
            status.text = "কোনো unrecorded Delivered supplier item নেই, অথবা supplier-এর business rules এখনো configured নয়।"
            return
        }
        val box = dialogBox()
        val options = data.candidates.map {
            "${it.supplierName} • #${it.orderId} • ${it.productTitle} × ${it.quantity} • item ${it.itemIndex + 1}"
        }
        val candidateSpinner = Spinner(this).apply { adapter = spinnerAdapter(options) }
        val basis = field("চুক্তি অনুযায়ী কমিশনের ভিত্তি (আবশ্যক)")
        val rate = field("চুক্তির কমিশন রেট (ঐচ্ছিক, শুধু রেকর্ড)", decimal = true)
        val amount = field("চুক্তি অনুযায়ী নিশ্চিত কমিশনের পরিমাণ (BDT)", decimal = true)
        box.addView(text("কোনো স্বয়ংক্রিয় formula প্রয়োগ হবে না। Supplier agreement দেখে basis, rate এবং due amount লিখুন। Backend Delivered status, configured supplier এবং item ownership যাচাই করবে।", 12f, MUTED))
        box.addView(candidateSpinner, spaced())
        box.addView(basis, spaced())
        box.addView(rate, spaced())
        box.addView(amount, spaced())
        val dialog = AlertDialog.Builder(this)
            .setTitle("Earned Profit নিশ্চিত করুন")
            .setView(ScrollView(this).apply { addView(box) })
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("নিশ্চিত করুন", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val candidate = data.candidates.getOrNull(candidateSpinner.selectedItemPosition) ?: return@setOnClickListener
                val parsedAmount = amount.text.toString().trim().toBigDecimalOrNull()
                val parsedRate = rate.text.toString().trim().takeIf(String::isNotEmpty)?.toBigDecimalOrNull()
                when {
                    basis.text.toString().isBlank() -> basis.error = "চুক্তির ভিত্তি লিখুন"
                    parsedAmount == null || parsedAmount <= BigDecimal.ZERO -> amount.error = "সঠিক কমিশনের পরিমাণ লিখুন"
                    rate.text.toString().isNotBlank() && parsedRate == null -> rate.error = "সঠিক রেট লিখুন"
                    else -> {
                        dialog.dismiss()
                        scope.launch {
                            runCatching {
                                requireNotNull(app.supplierFinanceRepository).confirmEarnedProfit(
                                    candidate, basis.text.toString(), parsedRate, parsedAmount
                                )
                            }.onSuccess { load() }.onFailure {
                                status.text = "Earned Profit নিশ্চিত হয়নি: ${it.message ?: "অজানা সমস্যা"}"
                            }
                        }
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showRecordRemittance(data: SupplierFinanceSnapshot) {
        if (data.suppliers.isEmpty()) {
            status.text = "Remittance রেকর্ডের আগে Supplier profile তৈরি করুন।"
            return
        }
        val box = dialogBox()
        val suppliers = data.suppliers
        val supplierSpinner = Spinner(this).apply { adapter = spinnerAdapter(suppliers.map { it.name }) }
        val amount = field("প্রকৃত পাওয়া Remittance (BDT)", decimal = true)
        val method = Spinner(this).apply { adapter = spinnerAdapter(listOf("bKash", "Nagad", "Cash")) }
        val reference = field("Transaction reference (ঐচ্ছিক)")
        val note = field("নোট (ঐচ্ছিক)")
        box.addView(text("শুধু বাস্তবে পাওয়া supplier commission remittance রেকর্ড করুন। Supplier-collected customer COD এখানে রেকর্ড করবেন না।", 12f, MUTED))
        box.addView(supplierSpinner, spaced())
        box.addView(amount, spaced())
        box.addView(method, spaced())
        box.addView(reference, spaced())
        box.addView(note, spaced())
        val requestId = java.util.UUID.randomUUID().toString()
        val dialog = AlertDialog.Builder(this)
            .setTitle("প্রকৃত Remittance রেকর্ড")
            .setView(ScrollView(this).apply { addView(box) })
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("রেকর্ড করুন", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = amount.text.toString().trim().toBigDecimalOrNull()
                if (value == null || value <= BigDecimal.ZERO || value.scale() > 2) {
                    amount.error = "শূন্যের বেশি এবং সর্বোচ্চ দুই দশমিকের Remittance amount লিখুন"
                    return@setOnClickListener
                }
                val supplier = suppliers.getOrNull(supplierSpinner.selectedItemPosition) ?: return@setOnClickListener
                val methodKey = listOf("bkash", "nagad", "cash").getOrElse(method.selectedItemPosition) { "cash" }
                val saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                saveButton.isEnabled = false
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierFinanceRepository).recordRemittanceIdempotent(
                            requestId, supplier.id, value, methodKey, reference.text.toString(), note.text.toString()
                        )
                    }.onSuccess {
                        dialog.dismiss()
                        load()
                    }.onFailure {
                        saveButton.isEnabled = true
                        status.text = "Remittance রেকর্ড হয়নি; একই request ID দিয়ে retry করতে পারবেন: ${it.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
        }
        dialog.show()
    }


    private fun showRecordDeliveryExpense(data: SupplierFinanceSnapshot) {
        if (data.suppliers.isEmpty()) {
            status.text = "Delivery expense রেকর্ডের আগে Supplier profile তৈরি করুন।"
            return
        }
        val suppliers = data.suppliers
        val box = dialogBox()
        val supplierSpinner = Spinner(this).apply {
            adapter = spinnerAdapter(suppliers.map { it.name })
        }
        val orderId = field("Customer order ID")
        val amount = field("বাস্তবে পরিশোধিত Supplier delivery expense (BDT)", decimal = true)
        val paymentMethod = field("Payment method (ঐচ্ছিক)")
        val reference = field("Transaction reference (ঐচ্ছিক)")
        val note = field("নোট (ঐচ্ছিক)")
        box.addView(text(
            "শুধু Supplier-এর order fulfilment-এর জন্য বাস্তবে পরিশোধিত খরচ লিখুন। Customer delivery charge, supplier-collected COD বা supplier commission এখানে যোগ হবে না। Backend যাচাই করবে নির্বাচিত Supplier-এর পণ্য order snapshot-এ আছে কি না।",
            12f, MUTED
        ))
        box.addView(supplierSpinner, spaced())
        box.addView(orderId, spaced())
        box.addView(amount, spaced())
        box.addView(paymentMethod, spaced())
        box.addView(reference, spaced())
        box.addView(note, spaced())
        val dialog = AlertDialog.Builder(this)
            .setTitle("Supplier Delivery Expense")
            .setView(ScrollView(this).apply { addView(box) })
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("পরবর্তী", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val supplier = suppliers.getOrNull(supplierSpinner.selectedItemPosition) ?: return@setOnClickListener
                val cleanOrderId = orderId.text.toString().trim()
                val parsedAmount = amount.text.toString().trim().toBigDecimalOrNull()
                when {
                    cleanOrderId.isBlank() -> orderId.error = "Order ID লিখুন।"
                    parsedAmount == null || parsedAmount <= BigDecimal.ZERO || parsedAmount.scale() > 2 ->
                        amount.error = "শূন্যের বেশি এবং সর্বোচ্চ দুই দশমিকের amount লিখুন।"
                    paymentMethod.text.length > 80 -> paymentMethod.error = "সর্বোচ্চ ৮০ অক্ষর।"
                    reference.text.length > 200 -> reference.error = "সর্বোচ্চ ২০০ অক্ষর।"
                    note.text.length > 2000 -> note.error = "সর্বোচ্চ ২,০০০ অক্ষর।"
                    else -> {
                        val methodValue = paymentMethod.text.toString().trim()
                        val referenceValue = reference.text.toString().trim()
                        val noteValue = note.text.toString().trim()
                        AlertDialog.Builder(this)
                            .setTitle("Delivery expense নিশ্চিত করুন")
                            .setMessage(
                                "Supplier: ${supplier.name}\nOrder: $cleanOrderId\nActual expense: ৳${parsedAmount.toPlainString()}\nPayment method: ${methodValue.ifBlank { "Not supplied" }}\nএটি immutable Supplier delivery expense হিসেবে সংরক্ষিত হবে।"
                            )
                            .setNegativeButton("ফিরে যান", null)
                            .setPositiveButton("নিশ্চিত ও সংরক্ষণ") { _, _ ->
                                dialog.dismiss()
                                scope.launch {
                                    runCatching {
                                        requireNotNull(app.supplierFinanceRepository).recordDeliveryExpense(
                                            supplier.id, cleanOrderId, parsedAmount,
                                            methodValue, referenceValue, noteValue
                                        )
                                    }.onSuccess {
                                        status.text = "প্রকৃত Supplier delivery expense সংরক্ষিত হয়েছে।"
                                        load()
                                    }.onFailure { failure ->
                                        status.text = "Delivery expense সংরক্ষণ হয়নি: ${failure.message ?: "অজানা সমস্যা"}"
                                    }
                                }
                            }
                            .show()
                    }
                }
            }
        }
        dialog.show()
    }


    private fun showRemittanceEvidence(remittance: SupplierRemittance) {
        scope.launch {
            runCatching {
                requireNotNull(app.supplierFinanceRepository).fetchRemittanceEvidence(remittance.id)
            }.onSuccess { evidence ->
                renderRemittanceEvidenceDialog(remittance, evidence)
            }.onFailure { failure ->
                AlertDialog.Builder(this@SupplierFinanceActivity)
                    .setTitle("Supplier remittance proof")
                    .setMessage("Evidence list লোড করা যায়নি: ${failure.message ?: "অজানা সমস্যা"}")
                    .setNegativeButton("বন্ধ", null)
                    .setPositiveButton("ফাইল যোগ করুন") { _, _ -> pickRemittanceEvidence(remittance) }
                    .show()
            }
        }
    }

    private fun renderRemittanceEvidenceDialog(
        remittance: SupplierRemittance,
        evidence: List<SupplierRemittanceEvidence>
    ) {
        val box = dialogBox()
        box.addView(text(
            "Remittance: ৳${money(remittance.amount)} • ${methodLabel(remittance.method)}\nReference: ${remittance.transactionRef.ifBlank { "Not supplied" }}\nProof file কেবল এই remittance-এর সঙ্গে যুক্ত হবে; amount বা allocation পরিবর্তন করবে না।",
            12f, MUTED
        ))
        if (evidence.isEmpty()) box.addView(text("এই remittance-এর কোনো payment proof নেই।", 13f, MUTED), spaced())
        evidence.forEach { item ->
            val card = card()
            card.addView(text("${item.fileName} • ${item.evidenceType}", 13f, INK, true))
            card.addView(text(
                "${item.mimeType} • ${item.byteSize} bytes\nSHA-256: ${item.sha256}\nVerified: ${item.verifiedAt}",
                10f, MUTED
            ))
            if (item.note.isNotBlank()) card.addView(text(item.note, 11f, MUTED))
            card.addView(button("Private proof খুলুন") { openRemittanceEvidence(item) })
            box.addView(card, spaced())
        }
        AlertDialog.Builder(this)
            .setTitle("Supplier remittance evidence")
            .setView(ScrollView(this).apply { addView(box) })
            .setNegativeButton("বন্ধ", null)
            .setPositiveButton("＋ Payment proof যোগ করুন") { _, _ -> pickRemittanceEvidence(remittance) }
            .show()
    }

    private fun pickRemittanceEvidence(remittance: SupplierRemittance) {
        pendingRemittanceEvidence = remittance
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain"
            ))
        }
        startActivityForResult(intent, REQUEST_SUPPLIER_REMITTANCE_EVIDENCE)
    }

    @Deprecated("Legacy document picker retained for minSdk compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_SUPPLIER_REMITTANCE_EVIDENCE || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val remittance = pendingRemittanceEvidence ?: return
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { readRemittanceEvidence(uri) } }
                .onSuccess { selected ->
                    showUploadRemittanceEvidenceDialog(remittance, selected.first, selected.second, selected.third)
                }
                .onFailure { failure ->
                    status.text = failure.message ?: "Remittance evidence file পড়া যায়নি।"
                }
        }
    }

    private fun readRemittanceEvidence(uri: Uri): Triple<ByteArray, String, String> {
        val name = contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }?.takeIf { it.isNotBlank() } ?: "remittance-proof"
        require(name.length <= 240)
        val mime = contentResolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
        require(mime in setOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain")) {
            "শুধু PDF, JPEG, PNG, WebP, CSV বা text proof গ্রহণযোগ্য।"
        }
        val input = contentResolver.openInputStream(uri) ?: error("Remittance proof file পড়া যায়নি।")
        val bytes = input.use { stream ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 10 * 1024 * 1024) { "Proof file সর্বোচ্চ ১০ MB হতে পারবে।" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        return Triple(bytes, name, mime)
    }

    private fun showUploadRemittanceEvidenceDialog(
        remittance: SupplierRemittance,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ) {
        val type = Spinner(this).apply {
            adapter = spinnerAdapter(listOf("Payment receipt", "Bank statement", "Cash receipt", "Other"))
        }
        val note = field("নোট (ঐচ্ছিক)")
        val box = dialogBox()
        box.addView(text("$fileName • $mimeType • ${bytes.size} bytes", 12f, MUTED))
        box.addView(type, spaced())
        box.addView(note, spaced())
        val dialog = AlertDialog.Builder(this)
            .setTitle("Remittance proof upload")
            .setView(box)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Upload & verify", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { saveButton ->
                if (note.text.length > 2000) {
                    note.error = "সর্বোচ্চ ২,০০০ অক্ষর।"
                    return@setOnClickListener
                }
                val evidenceType = when (type.selectedItemPosition) {
                    0 -> "payment_receipt"
                    1 -> "bank_statement"
                    2 -> "cash_receipt"
                    else -> "other"
                }
                saveButton.isEnabled = false
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierFinanceRepository).uploadRemittanceEvidence(
                            remittanceId = remittance.id,
                            supplierId = remittance.supplierId,
                            fileName = fileName,
                            mimeType = mimeType,
                            bytes = bytes,
                            evidenceType = evidenceType,
                            note = note.text.toString().trim()
                        )
                    }.onSuccess {
                        dialog.dismiss()
                        status.text = "Supplier remittance proof upload ও SHA-256 verification সম্পন্ন হয়েছে।"
                        showRemittanceEvidence(remittance)
                    }.onFailure { failure ->
                        saveButton.isEnabled = true
                        status.text = "Remittance proof upload ব্যর্থ: ${failure.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
        }
        dialog.show()
    }

    private fun openRemittanceEvidence(item: SupplierRemittanceEvidence) {
        scope.launch {
            runCatching {
                val url = requireNotNull(app.supplierFinanceRepository)
                    .createRemittanceEvidenceSignedUrl(item.storageObjectPath)
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure { failure ->
                status.text = "Private remittance proof খোলা যায়নি: ${failure.message ?: "অজানা সমস্যা"}"
            }
        }
    }

    private fun showAllocate(remittance: SupplierRemittance, data: SupplierFinanceSnapshot) {
        val profits = data.earnedProfits.filter {
            it.dueConfirmed && it.supplierId == remittance.supplierId &&
                data.outstandingForProfit(it) > BigDecimal.ZERO
        }
        if (profits.isEmpty()) {
            status.text = "এই supplier-এর জন্য বরাদ্দযোগ্য নিশ্চিত Receivable নেই।"
            return
        }
        val box = dialogBox()
        val options = profits.map {
            "Order #${it.orderId} • ${it.commissionBasis} • বাকি ৳${money(data.outstandingForProfit(it))}"
        }
        val profitSpinner = Spinner(this).apply { adapter = spinnerAdapter(options) }
        val amount = field("এই Earned Profit-এ বরাদ্দের পরিমাণ (BDT)", decimal = true)
        box.addView(text("এই Remittance-এর অবশিষ্ট ৳${money(data.unallocatedForRemittance(remittance))}। একই supplier-এর confirmed due item বেছে নিন; backend উভয় ledger-এর অবশিষ্ট balance যাচাই করবে।", 12f, MUTED))
        box.addView(profitSpinner, spaced())
        box.addView(amount, spaced())
        val dialog = AlertDialog.Builder(this)
            .setTitle("Remittance allocation")
            .setView(box)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("বরাদ্দ করুন", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = amount.text.toString().trim().toBigDecimalOrNull()
                if (value == null || value <= BigDecimal.ZERO) {
                    amount.error = "সঠিক বরাদ্দের পরিমাণ লিখুন"
                    return@setOnClickListener
                }
                val profit = profits.getOrNull(profitSpinner.selectedItemPosition) ?: return@setOnClickListener
                dialog.dismiss()
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierFinanceRepository).allocateRemittance(remittance.id, profit.id, value)
                    }.onSuccess { load() }.onFailure {
                        status.text = "Remittance বরাদ্দ হয়নি: ${it.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
        }
        dialog.show()
    }

    private fun dialogBox() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(8), dp(18), dp(8))
    }

    private fun field(label: String, decimal: Boolean = false) = EditText(this).apply {
        hint = label
        textSize = 14f
        if (decimal) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    }

    private fun spinnerAdapter(items: List<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)

    private fun methodLabel(value: String) = when (value) {
        "bkash" -> "bKash"
        "nagad" -> "Nagad"
        "cash" -> "Cash"
        else -> value
    }

    private fun metricCard(label: String, value: String) = card().apply {
        addView(text(label, 12f, MUTED))
        addView(text("৳ $value", 19f, INK, true))
    }

    private fun sectionTitle(value: String) = text(value, 17f, INK, true).apply {
        setPadding(0, dp(16), 0, dp(4))
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), Color.rgb(226, 232, 240))
        }
        setPadding(dp(14), dp(12), dp(14), dp(12))
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(5))
        }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun money(value: BigDecimal) = String.format(Locale.US, "%,.2f", value)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private val INK get() = scopedPalette.textPrimary
    private val MUTED get() = scopedPalette.textSecondary
    private val BACKGROUND get() = scopedPalette.canvas

    private companion object {
        const val REQUEST_SUPPLIER_REMITTANCE_EVIDENCE = 5210
        val GREEN = AdminDesignTokens.Status.success
        val ERROR = AdminDesignTokens.Status.error
    }
}
