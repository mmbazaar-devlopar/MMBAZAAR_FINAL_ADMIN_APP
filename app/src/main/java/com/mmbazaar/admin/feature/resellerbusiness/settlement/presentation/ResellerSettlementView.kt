package com.mmbazaar.admin.feature.resellerbusiness.settlement.presentation

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementDispute
import java.math.BigDecimal
import java.text.DecimalFormat

class ResellerSettlementView(
    context: Context,
    private val reload: () -> Unit,
    private val recordPayout: (String,String,BigDecimal,String,String,String) -> Unit,
    private val allocatePayout: (String,String,String,BigDecimal) -> Unit,
    private val submitDispute: (String?,String?,String,String) -> Unit,
    private val updateDispute: (String,String,String,String) -> Unit,
    private val registerEvidence: (String,String,String,String,String) -> Unit,
    private val reviewEvidence: (String,String,String,String) -> Unit,
    private val loadStatement: (String) -> Unit,
    private val pickEvidenceFile: (String) -> Unit,
    private val openEvidence: (String) -> Unit,
    private val archiveEvidence: (String,String,String) -> Unit,
    private val restoreEvidence: (String,String) -> Unit,
    private val setEvidenceReviewPolicy: (Int,String) -> Unit,
    private val filterEvidenceReviewQueue: (String,String) -> Unit,
    private val loadMoreEvidenceReviewQueue: () -> Unit,
    private val canReview: Boolean
) : ScrollView(context) {
    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val status = TextView(context).apply { textSize = 13f }
    private val money = DecimalFormat("#,##0.00")
    private var pendingActionDialog: AlertDialog? = null
    private var pendingActionButton: Button? = null
    private var pendingActionSuccessPrefix: String = ""

    init {
        setFillViewport(true)
        addView(body)
        body.addView(TextView(context).apply {
            text = "রিসেলার সেটেলমেন্ট লেজার"
            textSize = 21f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        body.addView(TextView(context).apply {
            text = "Finance-gated ledger। Actual payout operator manually records; allocation only to confirmed payable and always explicit. Dispute review নিজে financial balance বদলায় না।"
            textSize = 13f
            setTextColor(AdminDesignTokens.light.textSecondary)
            setPadding(0, dp(6), 0, dp(10))
        })
        body.addView(status)
        body.addView(Button(context).apply {
            text = "রিফ্রেশ"; isAllCaps = false
            setOnClickListener { reload() }
        })
    }

    fun render(state: ResellerSettlementState) {
        if (state.actionBusy) {
            pendingActionButton?.isEnabled = false
        } else if (state.error != null) {
            pendingActionButton?.isEnabled = true
        } else if (pendingActionSuccessPrefix.isNotBlank() &&
            state.message?.startsWith(pendingActionSuccessPrefix) == true
        ) {
            pendingActionDialog?.dismiss()
            pendingActionDialog = null
            pendingActionButton = null
            pendingActionSuccessPrefix = ""
        }
        status.text = when {
            state.loading -> "সেটেলমেন্ট তথ্য লোড হচ্ছে…"
            state.error != null -> state.error
            else -> state.message.orEmpty()
        }
        while (body.childCount > 4) body.removeViewAt(4)
        val overview = state.overview ?: return
        body.addView(metric("Confirmed payable", overview.confirmedPayableTotal))
        body.addView(metric("Outstanding confirmed payable", overview.outstandingConfirmedPayableTotal))
        body.addView(metric("Recorded payout", overview.payoutRecordedTotal))
        body.addView(sectionTitle("রিসেলারভিত্তিক হিসাব"))
        if (overview.resellers.isEmpty()) body.addView(label("এখনও কোনো payable বা payout record নেই।"))
        overview.resellers.forEach { row ->
            val card = card()
            card.addView(title(row.businessName + if (row.phone.isBlank()) "" else " · " + row.phone))
            card.addView(label(
                "Confirmed payable: ৳${money.format(row.confirmedPayableTotal)}" +
                "\nAllocated: ৳${money.format(row.allocatedToConfirmedPayables)}" +
                "\nOutstanding: ৳${money.format(row.outstandingConfirmedPayable)}" +
                "\nRecorded payout: ৳${money.format(row.payoutRecordedTotal)}" +
                "\nPayout not allocated: ৳${money.format(row.payoutUnallocatedTotal)}" +
                "\nUnconfirmed margin snapshot (not payable): ৳${money.format(row.unconfirmedMarginSnapshotTotal)}" +
                if (row.overallocatedConfirmedPayable > BigDecimal.ZERO)
                    "\nAllocation exceeds payable: ৳${money.format(row.overallocatedConfirmedPayable)}" else ""
            ))
            card.addView(Button(context).apply {
                text = "Settlement statement"; isAllCaps = false
                setOnClickListener { loadStatement(row.resellerId) }
            })
            card.addView(Button(context).apply {
                text = "＋ Actual payout record"; isAllCaps = false
                isEnabled = !state.actionBusy && !state.loading
                setOnClickListener { showRecordPayoutDialog(row.resellerId, row.businessName) }
            })
            body.addView(card)
        }
        body.addView(label(
            "Payable records: ${overview.payableRecordCount}" +
            (if (overview.payablesTruncated) " · সর্বশেষ ৫০০টি" else "") +
            "\nPayout records: ${overview.payoutRecordCount}" +
            (if (overview.payoutsTruncated) " · সর্বশেষ ৫০০টি" else "") +
            "\nGenerated: ${overview.generatedAt}"
        ))
        body.addView(sectionTitle("Payable records"))
        overview.payables.take(40).forEach { payable ->
            val card = card()
            card.addView(title("Order ${payable.orderId} · ${if (payable.payableConfirmed) "CONFIRMED" else "UNCONFIRMED"}"))
            card.addView(label(
                "Snapshot: ৳${money.format(payable.marginSnapshotAmount)} · Allocated: ৳${money.format(payable.allocatedAmount)}" +
                "\nRemaining: ৳${money.format(payable.remainingAmount)}" +
                (if (payable.note.isBlank()) "" else "\nNote: ${payable.note}") +
                "\nRecord: ${payable.id}"
            ))
            card.addView(Button(context).apply {
                text = "এই payable নিয়ে dispute"; isAllCaps = false
                setOnClickListener { showDisputeDialog(payable.id,null) }
            })
            body.addView(card)
        }
        body.addView(sectionTitle("Payout records"))
        overview.payouts.take(40).forEach { payout ->
            val card = card()
            card.addView(title("৳${money.format(payout.amount)} · ${payout.method.ifBlank { "Method not specified" }}"))
            card.addView(label(
                "Reference: ${payout.transactionReference.ifBlank { "Not provided" }}" +
                "\nAllocated: ৳${money.format(payout.allocatedAmount)} · Unallocated: ৳${money.format(payout.unallocatedAmount)}" +
                "\nPaid at: ${payout.paidAt}" +
                (if (payout.note.isBlank()) "" else "\nNote: ${payout.note}") +
                "\nPayout ID: ${payout.id}"
            ))
            card.addView(Button(context).apply {
                text = "এই payout নিয়ে dispute"; isAllCaps = false
                setOnClickListener { showDisputeDialog(null,payout.id) }
            })
            val eligiblePayables = overview.payables.filter {
                it.resellerId == payout.resellerId && it.payableConfirmed && it.remainingAmount > BigDecimal.ZERO
            }
            if (payout.unallocatedAmount > BigDecimal.ZERO && eligiblePayables.isNotEmpty()) {
                card.addView(Button(context).apply {
                    text = "Confirmed payable-এ manual allocation"; isAllCaps = false
                    isEnabled = !state.actionBusy
                    setOnClickListener { showPayoutPayablePicker(payout, eligiblePayables) }
                })
            }
            card.addView(Button(context).apply {
                text = "Evidence file upload"; isAllCaps = false
                setOnClickListener { pickEvidenceFile(payout.id) }
            })
            card.addView(Button(context).apply {
                text = "Payout evidence reference যোগ করুন"; isAllCaps = false
                setOnClickListener { showEvidenceDialog(payout.id) }
            })
            body.addView(card)
        }
        body.addView(sectionTitle("Evidence review-age policy"))
        val policy = state.evidenceReviewPolicy
        body.addView(label(
            when {
                policy == null -> "Review-age policy লোড হয়নি।"
                !policy.configured -> "কোনো review-age threshold নির্ধারিত নেই। Finance admin-কে ব্যবসায়িক ও আইনগত নীতির সঙ্গে মিলিয়ে threshold নির্ধারণ করতে হবে।"
                else -> "Manual review threshold: ${policy.reviewAfterDays} দিন · Review due: ${policy.reviewDueCount}টি evidence"
            } + (policy?.notice?.let { "\n$it" } ?: "")
        ))
        if (policy?.configured == true && policy.changeReason.isNotBlank()) {
            body.addView(label("সর্বশেষ policy পরিবর্তন: ${policy.updatedAt} · কারণ: ${policy.changeReason}"))
        }
        if (policy?.configured == true) {
            body.addView(label(
                "Showing ${policy.reviewQueue.size} of ${policy.reviewDueCount} due records" +
                " · Status: ${policy.reviewStatusFilter} · Search: ${policy.reviewSearch.ifBlank { "none" }}"
            ))
            body.addView(Button(context).apply {
                text = "Review queue filter"; isAllCaps = false
                isEnabled = !state.reviewQueueLoading
                setOnClickListener { showReviewQueueFilterDialog(policy.reviewStatusFilter,policy.reviewSearch) }
            })
            if (policy.reviewQueueLoading) body.addView(label("Review queue আপডেট হচ্ছে…"))
            if (policy.reviewQueue.isEmpty()) {
                body.addView(label("বর্তমানে review threshold অতিক্রম করা কোনো active evidence নেই।"))
            } else {
                policy.reviewQueue.forEach { due ->
                    body.addView(card().apply {
                        addView(title("Review due · ${due.ageDays} দিন"))
                        addView(label(
                            "${due.resellerName} · ${due.evidenceType} · ${due.status}" +
                            "\nPayout: ${due.payoutId}" +
                            "\nEvidence: ${due.evidenceId}" +
                            "\nCreated: ${due.createdAt}"
                        ))
                        val evidenceRecord = state.payoutEvidence?.evidence?.firstOrNull { it.id == due.evidenceId }
                        if (evidenceRecord?.storageObjectPath?.isNotBlank() == true) {
                            addView(Button(context).apply {
                                text = "Private evidence খুলুন"; isAllCaps = false
                                isEnabled = evidenceRecord.archivedAt.isBlank()
                                setOnClickListener { openEvidence(evidenceRecord.storageObjectPath) }
                            })
                        }
                        if (canReview && due.status == "submitted") {
                            addView(Button(context).apply {
                                text = "Evidence গ্রহণ"; isAllCaps = false
                                setOnClickListener { showEvidenceDecision(due.evidenceId,"accepted") }
                            })
                            addView(Button(context).apply {
                                text = "Evidence প্রত্যাখ্যান"; isAllCaps = false
                                setOnClickListener { showEvidenceDecision(due.evidenceId,"rejected") }
                            })
                        } else if (canReview && due.status in setOf("accepted","rejected") && evidenceRecord != null && evidenceRecord.archivedAt.isBlank()) {
                            addView(Button(context).apply {
                                text = "Evidence archive"; isAllCaps = false
                                setOnClickListener { showArchiveDialog(due.evidenceId,due.status) }
                            })
                        }
                    })
                }
                if (policy.reviewQueueHasMore) {
                    body.addView(Button(context).apply {
                        text = "আরও evidence দেখুন"; isAllCaps = false
                        isEnabled = !state.reviewQueueLoading
                        setOnClickListener { loadMoreEvidenceReviewQueue() }
                    })
                }
            }
        }
        if (policy?.policyEvents?.isNotEmpty() == true) {
            body.addView(sectionTitle("Review policy audit history"))
            policy.policyEvents.forEach { event ->
                body.addView(card().apply {
                    addView(title(
                        (event.previousReviewAfterDays?.let { "$it দিন → " } ?: "Initial → ") +
                        "${event.newReviewAfterDays} দিন"
                    ))
                    addView(label(
                        "${event.createdAt} · Actor: ${event.actorId}" +
                        "\nকারণ: ${event.reason}"
                    ))
                })
            }
        }
        if (canReview) {
            body.addView(Button(context).apply {
                text = if (policy?.configured == true) "Review-age policy পরিবর্তন" else "Review-age policy নির্ধারণ"
                isAllCaps = false
                setOnClickListener { showReviewPolicyDialog(policy?.reviewAfterDays) }
            })
        }
        body.addView(sectionTitle("Payout evidence register"))
        val evidenceRows = state.payoutEvidence?.evidence.orEmpty()
        if (evidenceRows.isEmpty()) body.addView(label("কোনো payout evidence reference জমা হয়নি।"))
        evidenceRows.forEach { evidence ->
            val card = card()
            card.addView(title("${evidence.evidenceType} · ${evidence.status.uppercase()}" + if (evidence.archivedAt.isNotBlank()) " · ARCHIVED" else ""))
            card.addView(label(
                "Reseller: ${evidence.resellerName}" +
                "\nPayout: ${evidence.payoutId}" +
                "\nReference: ${evidence.referenceValue}" +
                (if (evidence.description.isBlank()) "" else "\nDescription: ${evidence.description}") +
                (if (evidence.storageObjectPath.isBlank()) "" else "\nPrivate object: ${evidence.storageObjectPath}") +
                (if (evidence.reviewNote.isBlank()) "" else "\nReview: ${evidence.reviewNote}") +
                (if (evidence.archivedAt.isBlank()) "" else "\nArchived: ${evidence.archivedAt}\nArchive reason: ${evidence.archiveReason}") +
                "\nSubmitted: ${evidence.createdAt}"
            ))
            evidence.events.forEach { event ->
                card.addView(label("${event.eventType}: ${event.previousStatus} → ${event.newStatus} · ${event.createdAt}"))
            }
            if (evidence.storageObjectPath.isNotBlank()) {
                card.addView(Button(context).apply {
                    text = "Private evidence খুলুন"; isAllCaps = false
                    isEnabled = evidence.archivedAt.isBlank()
                    setOnClickListener { openEvidence(evidence.storageObjectPath) }
                })
            }
            if (canReview && evidence.archivedAt.isBlank() && evidence.status in setOf("accepted","rejected")) {
                card.addView(Button(context).apply {
                    text = "Evidence archive"; isAllCaps = false
                    setOnClickListener { showArchiveDialog(evidence.id,evidence.status) }
                })
            }
            if (canReview && evidence.archivedAt.isNotBlank()) {
                card.addView(Button(context).apply {
                    text = "Evidence restore"; isAllCaps = false
                    setOnClickListener { showRestoreDialog(evidence.id) }
                })
            }
            if (canReview && evidence.archivedAt.isBlank() && evidence.status == "submitted") {
                card.addView(Button(context).apply {
                    text = "Evidence গ্রহণ"; isAllCaps = false
                    setOnClickListener { showEvidenceDecision(evidence.id,"accepted") }
                })
                card.addView(Button(context).apply {
                    text = "Evidence প্রত্যাখ্যান"; isAllCaps = false
                    setOnClickListener { showEvidenceDecision(evidence.id,"rejected") }
                })
            }
            body.addView(card)
        }
        if (state.payoutEvidence?.truncated == true) body.addView(label("সর্বশেষ ৫০০টি evidence record দেখানো হয়েছে।"))
        state.statement?.let { statement ->
            body.addView(sectionTitle("Settlement statement · ${statement.resellerName}"))
            body.addView(label(
                "Confirmed payable: ৳${money.format(statement.confirmedPayableTotal)}" +
                "\nRecorded payout: ৳${money.format(statement.recordedPayoutTotal)}" +
                "\nNet recorded difference: ৳${money.format(statement.confirmedPayableTotal.subtract(statement.recordedPayoutTotal))}" +
                "\nRecords: ${statement.recordCount} · Generated: ${statement.generatedAt}" +
                "\n${statement.disclaimer}"
            ))
            body.addView(Button(context).apply {
                text = "CSV statement export"; isAllCaps = false
                setOnClickListener { exportStatementCsv(statement) }
            })
            statement.entries.forEach { entry ->
                body.addView(card().apply {
                    addView(title("${entry.entryType.uppercase()} · ৳${money.format(entry.amount)}"))
                    addView(label(
                        "${entry.entryAt} · ${entry.reference}" +
                        "\nConfirmed: ${entry.confirmed} · Allocated: ৳${money.format(entry.allocatedAmount)}" +
                        (if (entry.description.isBlank()) "" else "\n${entry.description}") +
                        "\nRecord: ${entry.recordId}"
                    ))
                })
            }
        }
        body.addView(sectionTitle("Settlement dispute queue"))
        val disputes = state.disputes?.disputes.orEmpty()
        if (disputes.isEmpty()) body.addView(label("কোনো settlement dispute জমা হয়নি।"))
        disputes.forEach { dispute ->
            val card = card()
            card.addView(title("${dispute.subject} · ${dispute.status.uppercase()}"))
            card.addView(label(
                "Reseller: ${dispute.resellerName}" +
                "\nTarget: ${if (dispute.payableId.isNotBlank()) "Payable ${dispute.payableId}" else "Payout ${dispute.payoutId}"}" +
                "\nClaim: ${dispute.description}" +
                (if (dispute.resolutionNote.isBlank()) "" else "\nDecision: ${dispute.resolutionNote}") +
                "\nSubmitted: ${dispute.createdAt}"
            ))
            dispute.events.forEach { event ->
                card.addView(label(
                    "• ${event.eventType}: ${event.previousStatus} → ${event.newStatus} · ${event.createdAt}" +
                    (if (event.note.isBlank()) "" else "\n${event.note}")
                ))
            }
            if (canReview && dispute.status == "open") {
                card.addView(Button(context).apply {
                    text = "Review শুরু"; isAllCaps = false
                    setOnClickListener { updateDispute(dispute.id,dispute.status,"under_review","") }
                })
            }
            if (canReview && dispute.status in setOf("open","under_review")) {
                card.addView(Button(context).apply {
                    text = "Resolve"; isAllCaps = false
                    setOnClickListener { showDecisionDialog(dispute,"resolved") }
                })
                card.addView(Button(context).apply {
                    text = "Reject"; isAllCaps = false
                    setOnClickListener { showDecisionDialog(dispute,"rejected") }
                })
            }
            body.addView(card)
        }
        if (state.disputes?.truncated == true) body.addView(label("সর্বশেষ ৫০০টি dispute দেখানো হয়েছে।"))
    }


    private fun exportStatementCsv(statement: com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementStatement) {
        fun csv(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
        val rows = mutableListOf(
            listOf("entry_at","entry_type","record_id","reference","amount_bdt","confirmed","allocated_amount_bdt","description")
                .joinToString(","),
            *statement.entries.map { entry ->
                listOf(
                    csv(entry.entryAt),
                    csv(entry.entryType),
                    csv(entry.recordId),
                    csv(entry.reference),
                    entry.amount.toPlainString(),
                    entry.confirmed.toString(),
                    entry.allocatedAmount.toPlainString(),
                    csv(entry.description)
                ).joinToString(",")
            }.toTypedArray()
        )
        rows.add("")
        rows.add("reseller_id,reseller_name,confirmed_payable_total_bdt,recorded_payout_total_bdt,record_count,generated_at")
        rows.add(
            listOf(
                csv(statement.resellerId),
                csv(statement.resellerName),
                statement.confirmedPayableTotal.toPlainString(),
                statement.recordedPayoutTotal.toPlainString(),
                statement.recordCount.toString(),
                csv(statement.generatedAt)
            ).joinToString(",")
        )
        rows.add(csv("Disclaimer: " + statement.disclaimer))
        val payload = "\uFEFF" + rows.joinToString("\r\n")
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR settlement statement - ${statement.resellerName}")
            putExtra(Intent.EXTRA_TEXT, payload)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(send, "Settlement CSV শেয়ার বা সংরক্ষণ করুন"))
    }


    private fun showRecordPayoutDialog(resellerId: String, resellerName: String) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), 0)
        }
        val amount = EditText(context).apply {
            hint = "বাস্তবে পরিশোধিত amount (BDT)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val method = EditText(context).apply { hint = "Payment method (required)" }
        val reference = EditText(context).apply { hint = "Transaction reference (optional)" }
        val note = EditText(context).apply {
            hint = "Note (optional)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 2
        }
        layout.addView(label("Reseller: $resellerName"))
        layout.addView(amount)
        layout.addView(method)
        layout.addView(reference)
        layout.addView(note)
        val requestId = java.util.UUID.randomUUID().toString()
        val dialog = AlertDialog.Builder(context)
            .setTitle("Actual Reseller payout record")
            .setMessage("শুধু বাস্তবে সম্পন্ন payout-এর amount লিখুন। এটি payable confirm বা auto-allocate করবে না।")
            .setView(layout)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("পরিশোধ রেকর্ড করুন", null)
            .create()
        dialog.setOnShowListener {
            val submit = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            submit.setOnClickListener {
                val value = amount.text.toString().trim().toBigDecimalOrNull()
                val methodValue = method.text.toString().trim()
                val referenceValue = reference.text.toString().trim()
                val noteValue = note.text.toString().trim()
                when {
                    value == null || value <= BigDecimal.ZERO || value.scale() > 2 ->
                        amount.error = "শূন্যের বেশি এবং সর্বোচ্চ দুই দশমিকের amount লিখুন।"
                    methodValue.isBlank() || methodValue.length > 80 ->
                        method.error = "Payment method ১–৮০ অক্ষর দিন।"
                    referenceValue.length > 200 -> reference.error = "সর্বোচ্চ ২০০ অক্ষর।"
                    noteValue.length > 2000 -> note.error = "সর্বোচ্চ ২,০০০ অক্ষর।"
                    else -> {
                        pendingActionDialog = dialog
                        pendingActionButton = submit
                        pendingActionSuccessPrefix = "Operator-entered actual payout record"
                        submit.isEnabled = false
                        recordPayout(requestId,resellerId,value,methodValue,referenceValue,noteValue)
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showPayoutPayablePicker(
        payout: com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementPayout,
        payables: List<com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementPayable>
    ) {
        val labels = payables.map {
            "Order ${it.orderId} · Remaining ৳${money.format(it.remainingAmount)}"
        }.toTypedArray()
        AlertDialog.Builder(context)
            .setTitle("Confirmed payable নির্বাচন করুন")
            .setItems(labels) { _, index ->
                payables.getOrNull(index)?.let { showPayoutAllocationDialog(payout,it) }
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    private fun showPayoutAllocationDialog(
        payout: com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementPayout,
        payable: com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementPayable
    ) {
        val amount = EditText(context).apply {
            hint = "Allocation amount (BDT)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), 0)
            addView(label("Payout remaining: ৳${money.format(payout.unallocatedAmount)}"))
            addView(label("Confirmed payable remaining: ৳${money.format(payable.remainingAmount)}"))
            addView(amount)
        }
        val requestId = java.util.UUID.randomUUID().toString()
        val dialog = AlertDialog.Builder(context)
            .setTitle("Manual payout allocation")
            .setMessage("একই Reseller-এর confirmed payable-এ operator-entered allocation। কোনো automatic allocation হবে না।")
            .setView(layout)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Allocation সংরক্ষণ", null)
            .create()
        dialog.setOnShowListener {
            val submit = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            submit.setOnClickListener {
                val value = amount.text.toString().trim().toBigDecimalOrNull()
                val max = minOf(payout.unallocatedAmount,payable.remainingAmount)
                if (value == null || value <= BigDecimal.ZERO || value.scale() > 2 || value > max) {
                    amount.error = "শূন্যের বেশি, দুই দশমিকের মধ্যে এবং সর্বোচ্চ ৳${money.format(max)} দিন।"
                } else {
                    pendingActionDialog = dialog
                    pendingActionButton = submit
                    pendingActionSuccessPrefix = "Manual payout allocation"
                    submit.isEnabled = false
                    allocatePayout(requestId,payout.id,payable.id,value)
                }
            }
        }
        dialog.show()
    }

    private fun showEvidenceDialog(payoutId: String) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18),dp(8),dp(18),0)
        }
        val type = EditText(context).apply { hint = "Type: bank_transfer / mobile_financial_service / cash_receipt / gateway_reference / other" }
        val reference = EditText(context).apply { hint = "Transaction / receipt reference" }
        val description = EditText(context).apply { hint = "বিবরণ"; minLines = 2 }
        val objectPath = EditText(context).apply { hint = "Private storage object path (optional, public URL নয়)" }
        layout.addView(type); layout.addView(reference); layout.addView(description); layout.addView(objectPath)
        AlertDialog.Builder(context).setTitle("Payout evidence reference")
            .setView(layout).setNegativeButton("বাতিল",null)
            .setPositiveButton("জমা দিন") { _,_ ->
                registerEvidence(payoutId,type.text.toString().trim(),reference.text.toString(),
                    description.text.toString(),objectPath.text.toString())
            }.show()
    }



    private fun showReviewQueueFilterDialog(currentStatus: String, currentSearch: String) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18),dp(8),dp(18),0)
        }
        val statusFilter = EditText(context).apply {
            hint = "Status: all / submitted / accepted / rejected"
            setText(currentStatus)
            inputType = InputType.TYPE_CLASS_TEXT
        }
        val search = EditText(context).apply {
            hint = "Reseller, phone, payout/evidence ID, type বা reference"
            setText(currentSearch)
            inputType = InputType.TYPE_CLASS_TEXT
        }
        layout.addView(statusFilter)
        layout.addView(search)
        AlertDialog.Builder(context).setTitle("Evidence review queue filter")
            .setView(layout)
            .setNegativeButton("বাতিল",null)
            .setNeutralButton("Clear") { _,_ -> filterEvidenceReviewQueue("all","") }
            .setPositiveButton("Apply") { _,_ ->
                val status = statusFilter.text.toString().trim().lowercase().ifBlank { "all" }
                filterEvidenceReviewQueue(status,search.text.toString())
            }.show()
    }

    private fun showReviewPolicyDialog(currentDays: Int?) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18),dp(8),dp(18),0)
        }
        val days = EditText(context).apply {
            hint = "Manual review threshold in days"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(currentDays?.toString().orEmpty())
        }
        val reason = EditText(context).apply {
            hint = "কারণ (কমপক্ষে ১০ অক্ষর)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
        }
        layout.addView(label("এটি শুধু evidence-এর বয়সভিত্তিক manual review queue তৈরি করে। এটি legal retention period নয় এবং কোনো evidence auto-archive বা delete করবে না।"))
        layout.addView(days)
        layout.addView(reason)
        AlertDialog.Builder(context).setTitle("Evidence review-age policy")
            .setView(layout).setNegativeButton("বাতিল",null)
            .setPositiveButton("Policy সংরক্ষণ") { _,_ ->
                val value = days.text.toString().toIntOrNull()
                if (value != null) setEvidenceReviewPolicy(value,reason.text.toString())
            }.show()
    }

    private fun showArchiveDialog(id: String, status: String) {
        val reason = EditText(context).apply {
            hint = "Archive reason (কমপক্ষে ১০ অক্ষর)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
        }
        AlertDialog.Builder(context).setTitle("Evidence archive")
            .setMessage("এটি শুধু evidence-কে archive করবে। Storage file বা financial record মুছবে না।")
            .setView(reason).setNegativeButton("বাতিল",null)
            .setPositiveButton("Archive") { _,_ -> archiveEvidence(id,status,reason.text.toString()) }
            .show()
    }

    private fun showRestoreDialog(id: String) {
        val reason = EditText(context).apply {
            hint = "Restore reason (কমপক্ষে ১০ অক্ষর)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
        }
        AlertDialog.Builder(context).setTitle("Evidence restore")
            .setView(reason).setNegativeButton("বাতিল",null)
            .setPositiveButton("Restore") { _,_ -> restoreEvidence(id,reason.text.toString()) }
            .show()
    }

    private fun showEvidenceDecision(id: String, decision: String) {
        val reason = EditText(context).apply {
            hint = "Review reason (কমপক্ষে ৪ অক্ষর)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 2
        }
        AlertDialog.Builder(context).setTitle(if (decision=="accepted") "Evidence গ্রহণ" else "Evidence প্রত্যাখ্যান")
            .setView(reason).setNegativeButton("বাতিল",null)
            .setPositiveButton("সংরক্ষণ") { _,_ -> reviewEvidence(id,"submitted",decision,reason.text.toString()) }
            .show()
    }

    private fun showDisputeDialog(payableId: String?, payoutId: String?) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18),dp(8),dp(18),0)
        }
        val subject = EditText(context).apply { hint = "Dispute-এর বিষয়"; maxLines = 2 }
        val description = EditText(context).apply {
            hint = "সমস্যার বিস্তারিত লিখুন"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 4
        }
        layout.addView(subject)
        layout.addView(description)
        AlertDialog.Builder(context).setTitle("Settlement dispute জমা")
            .setView(layout)
            .setNegativeButton("বাতিল",null)
            .setPositiveButton("জমা দিন") { _,_ ->
                submitDispute(payableId,payoutId,subject.text.toString(),description.text.toString())
            }.show()
    }

    private fun showDecisionDialog(dispute: ResellerSettlementDispute, decision: String) {
        val reason = EditText(context).apply {
            hint = "সিদ্ধান্তের কারণ (কমপক্ষে ৪ অক্ষর)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
        }
        AlertDialog.Builder(context).setTitle(if (decision=="resolved") "Dispute resolve" else "Dispute reject")
            .setView(reason)
            .setNegativeButton("বাতিল",null)
            .setPositiveButton("সিদ্ধান্ত সংরক্ষণ") { _,_ ->
                updateDispute(dispute.id,dispute.status,decision,reason.text.toString())
            }.show()
    }

    private fun metric(title: String, value: BigDecimal) = card().apply {
        addView(label(title))
        addView(TextView(context).apply {
            text = "৳" + money.format(value); textSize = 19f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface,android.graphics.Typeface.BOLD)
        })
    }

    private fun sectionTitle(value: String) = title(value).apply { setPadding(0,dp(16),0,dp(8)) }
    private fun title(value: String) = TextView(context).apply {
        text=value;textSize=16f;setTypeface(typeface,android.graphics.Typeface.BOLD)
        setTextColor(AdminDesignTokens.light.textPrimary)
    }
    private fun label(value: String) = TextView(context).apply {
        text=value;textSize=13f;setTextColor(AdminDesignTokens.light.textSecondary)
        setPadding(0,dp(5),0,dp(5))
    }
    private fun card() = LinearLayout(context).apply {
        orientation=LinearLayout.VERTICAL
        setPadding(dp(12),dp(10),dp(12),dp(10))
        setBackgroundColor(Color.WHITE)
        layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) }
    }
    private fun dp(value: Int) = (value*resources.displayMetrics.density).toInt()
}
