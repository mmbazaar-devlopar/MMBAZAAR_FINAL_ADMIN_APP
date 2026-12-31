package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImport
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportSummary
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementCollisionGroup
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidence
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidenceRetentionPolicy
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDispute
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeQueueItem
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementAllocationRequest
import java.text.NumberFormat
import java.util.Locale

/** Full-page Own Finance statement import and review surface. */
class OwnStatementImportView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun back()
        fun pickFile()
        fun importFile(bytes: ByteArray, fileName: String, channel: String, provider: String, accountReference: String)
        fun loadImport(importId: String)
        fun loadHistory(query: String)
        fun loadMoreHistory()
        fun loadCollisionGroup(statementRowId: String)
        fun resolveCollision(statementRowId: String, reason: String, evidenceReference: String)
        fun reverseCollisionResolution(statementRowId: String, reason: String, evidenceReference: String)
        fun pickEvidence()
        fun uploadEvidence(importId: String, fileName: String, mimeType: String, bytes: ByteArray, evidenceType: String, description: String, collisionGroupFingerprint: String?)
        fun openEvidence(objectPath: String)
        fun reviewEvidence(evidence: OwnStatementEvidence, decision: String, reason: String)
        fun archiveEvidence(evidence: OwnStatementEvidence, reason: String)
        fun restoreEvidence(evidence: OwnStatementEvidence, reason: String)
        fun loadRetentionPolicy()
        fun setRetentionPolicy(days: String, reason: String)
        fun createDispute(importId: String, statementRowId: String, collectionId: String?, disputeType: String, subject: String, description: String)
        fun updateDispute(dispute: OwnStatementDispute, newStatus: String, reason: String)
        fun attachDisputeEvidence(dispute: OwnStatementDispute, evidence: OwnStatementEvidence, note: String)
        fun loadDisputeQueue(query: String, status: String, disputeType: String, priority: String, slaFilter: String)
        fun loadMoreDisputeQueue()
        fun loadDisputeWorkflow(disputeId: String)
        fun updateDisputeWorkflow(item: OwnStatementDisputeQueueItem, assignToMe: Boolean, priority: String?, slaDueAt: String?, setSla: Boolean, escalate: Boolean, reason: String)
        fun exportDisputeManifest(disputeId: String, reason: String)
        fun recordSettlement(channel: String, provider: String, batchReference: String, fee: String, actualReceived: String, reason: String, items: List<OwnSettlementAllocationRequest>)
    }

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(20), dp(20), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = text("", 13f, MUTED)
    private val fileLabel = text("কোনো CSV ফাইল নির্বাচন করা হয়নি।", 13f, MUTED)
    private val provider = input("Bank / Wallet / Courier provider")
    private val account = input("Account / merchant reference (ঐচ্ছিক)")
    private val channel = Spinner(context).apply {
        adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Bank", "Mobile wallet", "COD courier")
        )
    }
    private val importId = input("Existing import ID দিয়ে history খুলুন")
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val historySearch = input("Provider, file, account বা SHA-256 দিয়ে খুঁজুন")
    private val historyRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val collisionRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val collisionReason = input("Collision decision / reversal reason")
    private val collisionEvidence = input("Evidence ID (upload a private file and select it below)")
    private val evidenceFileLabel = text("কোনো evidence file নির্বাচন করা হয়নি।", 12f, MUTED)
    private val evidenceDescription = input("Evidence description (ঐচ্ছিক)")
    private val evidenceType = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
            listOf("Statement document", "Transaction receipt", "Collision support", "Other"))
    }
    private val evidenceRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val retentionDays = input("Minimum evidence retention days (১–৩৬,৫০০)")
    private val retentionReason = input("Retention policy change reason")
    private val retentionStatus = text("Retention policy এখনো load হয়নি।", 12f, MUTED)
    private val retentionEvents = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val disputeRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val disputeQueueRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val disputeQueueSearch = input("Subject, description, dispute ID, import ID বা row ID")
    private val disputeQueueStatus = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf("all", "open", "under_review", "resolved", "rejected")) }
    private val disputeQueueType = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf("all", "duplicate_reference", "amount_mismatch", "missing_collection", "unrecognized_transaction", "fee_variance", "chargeback", "other")) }
    private val disputeQueuePriority = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf("all", "low", "normal", "high", "urgent")) }
    private val disputeQueueSla = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf("all", "due", "overdue", "no_target")) }
    private var latestDisputes: List<OwnStatementDispute> = emptyList()
    private var selectedDisputeId: String? = null
    private var selectedEvidenceBytes: ByteArray? = null
    private var selectedEvidenceFileName: String = ""
    private var selectedEvidenceMimeType: String = ""
    private var latestCollisionGroup: OwnStatementCollisionGroup? = null
    private val batchReference = input("Settlement batch reference")
    private val feeAmount = input("Recorded fee amount (৳)").apply { setText("0") }
    private val actualReceived = input("Actual received amount (৳)")
    private val settlementReason = input("Settlement / variance reason")
    private val selectedAllocations = linkedMapOf<String, Pair<String, EditText>>()
    private var selectedBytes: ByteArray? = null
    private var selectedFileName: String = ""

    init {
        isFillViewport = true
        body.addView(button("← Finance-এ ফিরে যান") { actions.back() }, spaced())
        body.addView(text("OWN BUSINESS / FINANCE", 11f, MUTED, true), spaced())
        body.addView(text("Statement Import & Reconciliation", 24f, INK, true), spaced())
        body.addView(text(
            "CSV statement import কেবল immutable source ও review candidate তৈরি করে। কোনো collection স্বয়ংক্রিয়ভাবে settled হয় না।",
            13f, MUTED
        ), spaced())
        body.addView(status, spaced())
        body.addView(retryImportButton, spaced())
        body.addView(text("Settlement channel", 14f, INK, true), spaced())
        body.addView(channel, spaced())
        body.addView(provider, spaced())
        body.addView(account, spaced())
        body.addView(button("CSV ফাইল নির্বাচন করুন") { actions.pickFile() }, spaced())
        body.addView(fileLabel, spaced())
        body.addView(button("Statement import করুন") {
            val bytes = selectedBytes ?: return@button
            val providerValue = provider.text.toString().trim()
            if (providerValue.isBlank()) {
                provider.error = "Provider লিখুন।"
                return@button
            }
            actions.importFile(
                bytes,
                selectedFileName,
                when (channel.selectedItemPosition) {
                    1 -> "mobile_wallet"
                    2 -> "cod_courier"
                    else -> "bank"
                },
                providerValue,
                account.text.toString().trim()
            )
        }, spaced())
        body.addView(text("আগের import history", 18f, INK, true), spaced())
        body.addView(importId, spaced())
        body.addView(button("Import ID খুলুন") {
            val id = importId.text.toString().trim()
            if (id.isBlank()) importId.error = "Import ID লিখুন।" else actions.loadImport(id)
        }, spaced())
        body.addView(rows, spaced())
        body.addView(text("Statement import history", 18f, INK, true), spaced())
        body.addView(historySearch, spaced())
        body.addView(button("History খুঁজুন / refresh") { actions.loadHistory(historySearch.text.toString()) }, spaced())
        body.addView(historyRows, spaced())
        body.addView(button("আরও import দেখুন") { actions.loadMoreHistory() }, spaced())
        body.addView(text("Duplicate reference collision group", 18f, INK, true), spaced())
        body.addView(collisionReason, spaced())
        body.addView(collisionEvidence, spaced())
        body.addView(collisionRows, spaced())
        body.addView(text("Private evidence attachment", 18f, INK, true), spaced())
        body.addView(evidenceType, spaced())
        body.addView(evidenceDescription, spaced())
        body.addView(button("Evidence file নির্বাচন করুন") { actions.pickEvidence() }, spaced())
        body.addView(evidenceFileLabel, spaced())
        body.addView(button("Evidence upload ও SHA-256 verify করুন") {
            val imported = latestImport ?: return@button
            val bytes = selectedEvidenceBytes ?: return@button
            val type = when (evidenceType.selectedItemPosition) {
                1 -> "transaction_receipt"
                2 -> "collision_support"
                3 -> "other"
                else -> "statement_document"
            }
            if (type == "collision_support" && latestCollisionGroup == null) {
                status.text = "Collision support evidence দিতে আগে একটি collision group খুলুন।"
                status.setTextColor(DANGER)
                return@button
            }
            actions.uploadEvidence(
                imported.importId, selectedEvidenceFileName, selectedEvidenceMimeType,
                bytes, type, evidenceDescription.text.toString().trim(),
                if (type == "collision_support") latestCollisionGroup?.groupFingerprint else null
            )
        }, spaced())
        body.addView(evidenceRows, spaced())
        body.addView(text("Evidence retention policy", 18f, INK, true), spaced())
        body.addView(retentionStatus, spaced())
        body.addView(retentionDays, spaced())
        body.addView(retentionReason, spaced())
        body.addView(button("Retention policy সংরক্ষণ করুন") {
            actions.setRetentionPolicy(retentionDays.text.toString(), retentionReason.text.toString())
        }, spaced())
        body.addView(button("Retention policy refresh") { actions.loadRetentionPolicy() }, spaced())
        body.addView(retentionEvents, spaced())
        body.addView(text("Statement dispute / chargeback work queue", 18f, INK, true), spaced())
        body.addView(disputeQueueSearch, spaced())
        body.addView(disputeQueueStatus, spaced())
        body.addView(disputeQueueType, spaced())
        body.addView(disputeQueuePriority, spaced())
        body.addView(disputeQueueSla, spaced())
        body.addView(button("Dispute queue খুঁজুন / refresh") {
            actions.loadDisputeQueue(
                disputeQueueSearch.text.toString(), disputeQueueStatus.selectedItem.toString(),
                disputeQueueType.selectedItem.toString(), disputeQueuePriority.selectedItem.toString(),
                disputeQueueSla.selectedItem.toString()
            )
        }, spaced())
        body.addView(disputeQueueRows, spaced())
        body.addView(button("আরও dispute cases") { actions.loadMoreDisputeQueue() }, spaced())
        body.addView(text("Selected import-এর dispute detail / evidence", 18f, INK, true), spaced())
        body.addView(disputeRows, spaced())
        addView(body)
        actions.loadDisputeQueue("", "all", "all", "all", "all")
    }

    fun setSelectedEvidenceFile(bytes: ByteArray, fileName: String, mimeType: String) {
        selectedEvidenceBytes = bytes
        selectedEvidenceFileName = fileName
        selectedEvidenceMimeType = mimeType
        evidenceFileLabel.text = "$fileName • ${bytes.size} bytes • $mimeType"
    }

    fun setSelectedFile(bytes: ByteArray, fileName: String) {
        selectedBytes = bytes
        selectedFileName = fileName
        fileLabel.text = "$fileName • ${bytes.size} bytes • CSV"
        status.text = "ফাইল নির্বাচন করা হয়েছে। Import করার আগে channel ও provider নিশ্চিত করুন।"
    }

    fun render(state: OwnFinanceState) {
        retryImportButton.visibility = if (state.statementImportRetryAvailable) VISIBLE else GONE
        status.text = when {
            state.statementCollisionSaving -> "Collision decision সংরক্ষণ হচ্ছে…"
            state.statementCollisionError != null -> state.statementCollisionError
            state.statementImportLoading -> "Statement import / history লোড হচ্ছে…"
            state.settlementsSaving -> "Selected allocation দিয়ে settlement batch সংরক্ষণ হচ্ছে…"
            state.settlementsError != null -> state.settlementsError
            state.settlementsNotice != null -> state.settlementsNotice
            state.statementImportError != null -> state.statementImportError
            state.statementImportNotice != null -> state.statementImportNotice
            state.statementImport != null -> "Import ${state.statementImport.importId} • ${state.statementImport.importedRowCount}টি row"
            else -> "প্রথমে normalized CSV নির্বাচন করুন।"
        }
        status.setTextColor(if (state.statementImportError != null) DANGER else MUTED)
        renderImport(state.statementImport)
        renderHistory(state.statementHistory, state.statementHistoryLoading, state.statementHistoryError, state.statementHistoryHasMore)
        renderCollisionGroup(state.statementCollisionGroup, state.statementCollisionLoading, state.statementCollisionError)
        renderDisputes(state.statementDisputes, state.statementDisputesLoading, state.statementDisputesSaving, state.statementDisputesError)
        renderDisputeQueue(state)
        renderEvidence(state.statementEvidence, state.statementEvidenceLoading, state.statementEvidenceUploading, state.statementEvidenceSaving, state.statementEvidenceError)
        renderRetentionPolicy(state.statementEvidenceRetentionPolicy, state.statementEvidenceRetentionLoading, state.statementEvidenceRetentionSaving, state.statementEvidenceRetentionError)
    }

    private var renderedImportFingerprint: String? = null

    private fun renderImport(imported: OwnStatementImport?) {
        val fingerprint = imported?.let { item ->
            item.importId + item.rows.joinToString(separator = "|") { row -> row.rowId + ":" + row.matchStatus + ":" + row.candidateRemainingAmount + ":" + row.settlementStatus + ":" + row.settlementAllocatedAmount }
        }
        if (fingerprint == renderedImportFingerprint) return
        renderedImportFingerprint = fingerprint
        rows.removeAllViews()
        if (imported == null) return
        val money = NumberFormat.getCurrencyInstance(Locale("bn", "BD"))
        val matched = imported.rows.count { it.matchStatus == "matched_candidate" }
        val ambiguous = imported.rows.count { it.matchStatus == "ambiguous" }
        val variance = imported.rows.count { it.matchStatus == "amount_variance" }
        val unmatched = imported.rows.count { it.matchStatus == "unmatched" }
        val collisions = imported.rows.count { it.matchStatus == "duplicate_reference_collision" }
        rows.addView(text(
            "Provider: ${imported.provider}\nAccount: ${imported.accountReference.ifBlank { "—" }}\nFile: ${imported.sourceFileName}\nSHA-256: ${imported.sourceSha256}\nRows: ${imported.importedRowCount}\nCandidates: $matched • Ambiguous: $ambiguous • Variance: $variance • Unmatched: $unmatched • Duplicate collisions: $collisions",
            12f, INK
        ).apply {
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), AdminDesignTokens.light.border)
            }
        }, spaced())
        latestImport = imported
        selectedAllocations.clear()
        imported.rows.forEach { row ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(13), dp(11), dp(13), dp(11))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(text(
                "Row ${row.rowNumber} • ${money.format(row.amount)} • ${statusLabel(row.matchStatus)}",
                14f, INK, true
            ))
            card.addView(text("Reference: ${row.externalReference}", 12f, MUTED))
            if (row.postedAt.isNotBlank()) card.addView(text("Posted: ${row.postedAt}", 11f, MUTED))
            if (row.description.isNotBlank()) card.addView(text(row.description, 11f, MUTED))
            if (row.candidateCollectionId != null) {
                card.addView(text(
                    "Candidate collection: ${row.candidateCollectionId}\nRemaining: ${row.candidateRemainingAmount?.let { money.format(it) } ?: "—"}",
                    11f, AdminDesignTokens.Status.warning
                ))
            }

            if (row.candidateCollectionId != null) {
                card.addView(text(
                    "Settlement: ${row.settlementStatus} • allocated ${money.format(row.settlementAllocatedAmount)} • remaining ${row.settlementRemainingAmount?.let { money.format(it) } ?: \"—\"}",
                    11f, MUTED
                ))
                if (row.settlementBatchIds.isNotEmpty()) {
                    card.addView(text("Settlement batch IDs: ${row.settlementBatchIds.joinToString()}", 10f, MUTED))
                }
            }

            if (row.matchStatus == "matched_candidate" && row.candidateCollectionId != null && row.candidateRemainingAmount != null && row.candidateRemainingAmount > BigDecimal.ZERO) {
                val amountField = input("Allocation amount (৳)").apply {
                    setText(row.amount.min(row.candidateRemainingAmount).toPlainString())
                }
                val check = CheckBox(context).apply {
                    text = "এই collection settlement batch-এ অন্তর্ভুক্ত করুন"
                    setOnCheckedChangeListener { _, checked ->
                        if (checked) selectedAllocations[row.rowId] = row.candidateCollectionId to amountField
                        else selectedAllocations.remove(row.rowId)
                    }
                }
                card.addView(check)
                card.addView(amountField)
            }
            card.addView(button("Dispute / chargeback case খুলুন") { showCreateDisputeDialog(row) })
            if (row.matchStatus == "duplicate_reference_collision") {
                card.addView(button("সব duplicate row দেখুন") { actions.loadCollisionGroup(row.rowId) })
            }
            if (row.matchNote.isNotBlank()) card.addView(text(row.matchNote, 11f, MUTED))
            rows.addView(card, spaced())
        }
        rows.addView(text("Review candidates কেবল reference match; settlement batch সংরক্ষণ না হওয়া পর্যন্ত collection unsettled থাকবে।", 12f, AdminDesignTokens.Status.warning), spaced())
        rows.addView(text("Explicit settlement form", 18f, INK, true), spaced())
        rows.addView(batchReference, spaced())
        rows.addView(feeAmount, spaced())
        rows.addView(actualReceived, spaced())
        rows.addView(settlementReason, spaced())
        rows.addView(button("Selected rows দিয়ে settlement batch সংরক্ষণ") { submitSelectedSettlement() }, spaced())
    }




    private fun showCreateDisputeDialog(row: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportRow) {
        val type = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf(
                "Duplicate reference", "Amount mismatch", "Missing collection",
                "Unrecognized transaction", "Fee variance", "Chargeback", "Other"
            ))
        }
        val subject = input("Dispute subject")
        val description = EditText(context).apply {
            hint = "ঘটনার বিস্তারিত (কমপক্ষে ১০ অক্ষর)"
            minLines = 3
            textSize = 14f
        }
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(type, spaced())
            addView(subject, spaced())
            addView(description, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle("Statement dispute / chargeback")
            .setView(fields)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Case তৈরি করুন", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cleanSubject = subject.text.toString().trim()
                val cleanDescription = description.text.toString().trim()
                if (cleanSubject.length !in 4..160) subject.error = "Subject ৪–১৬০ অক্ষর দিন।"
                else if (cleanDescription.length !in 10..4000) description.error = "Description ১০–৪,০০০ অক্ষর দিন।"
                else {
                    val typeValue = when (type.selectedItemPosition) {
                        0 -> "duplicate_reference"
                        1 -> "amount_mismatch"
                        2 -> "missing_collection"
                        3 -> "unrecognized_transaction"
                        4 -> "fee_variance"
                        5 -> "chargeback"
                        else -> "other"
                    }
                    val imported = latestImport ?: return@setOnClickListener
                    actions.createDispute(
                        imported.importId, row.rowId, row.candidateCollectionId,
                        typeValue, cleanSubject, cleanDescription
                    )
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun renderDisputeQueue(state: OwnFinanceState) {
        disputeQueueRows.removeAllViews()
        if (state.statementDisputeQueueLoading) disputeQueueRows.addView(text("Dispute queue লোড হচ্ছে…", 12f, MUTED), spaced())
        state.statementDisputeQueueError?.let { disputeQueueRows.addView(text(it, 12f, DANGER), spaced()) }
        if (state.statementDisputeQueueRows.isEmpty() && !state.statementDisputeQueueLoading) {
            disputeQueueRows.addView(text("এই filter-এ dispute case নেই।", 11f, MUTED), spaced())
        }
        state.statementDisputeQueueRows.forEach { item ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(text("\${item.subject} • \${item.status}", 14f, INK, true))
            card.addView(text(
                "\${item.disputeType} • \${item.openedAt}\nPriority: \${item.priority} • Assignee: \${item.assigneeId?.takeLast(8) ?: "Unassigned"}\nSLA: \${item.slaDueAt ?: "Not set"} • Escalation L\${item.escalationLevel} • v\${item.version}\n\${item.description}",
                11f, MUTED
            ))
            card.addView(button("Import / case detail খুলুন") {
                actions.loadImport(item.importId)
                actions.loadDisputeWorkflow(item.disputeId)
            })
            card.addView(button("Evidence manifest export") {
                promptReason("Export evidence manifest", 3) {
                    actions.exportDisputeManifest(item.disputeId, it)
                }
            })
            val active = item.status in setOf("open", "under_review")
            if (active) {
                card.addView(button("Assign to me") {
                    promptReason("Assign dispute to me", 3) {
                        actions.updateDisputeWorkflow(item, true, null, null, false, false, it)
                    }
                })
                card.addView(button("Priority পরিবর্তন") {
                    val priorities = arrayOf("low", "normal", "high", "urgent")
                    AlertDialog.Builder(context).setTitle("Dispute priority")
                        .setItems(priorities) { _, index ->
                            promptReason("Priority reason", 3) {
                                actions.updateDisputeWorkflow(item, false, priorities[index], null, false, false, it)
                            }
                        }.setNegativeButton("বাতিল", null).show()
                })
                card.addView(button("SLA due target সেট করুন") {
                    val due = EditText(context).apply { hint = "2026-12-31T18:30:00+06:00" }
                    val reason = EditText(context).apply { hint = "SLA target reason" }
                    val form = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(due); addView(reason) }
                    val dialog = AlertDialog.Builder(context).setTitle("Dispute SLA target").setView(form)
                        .setNegativeButton("বাতিল", null).setPositiveButton("Save", null).create()
                    dialog.setOnShowListener {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                            if (due.text.toString().isBlank() || reason.text.toString().trim().length !in 3..500) {
                                reason.error = "Due timestamp ও ৩–৫০০ অক্ষরের reason দিন।"
                            } else {
                                actions.updateDisputeWorkflow(item, false, null, due.text.toString().trim(), true, false, reason.text.toString().trim())
                                dialog.dismiss()
                            }
                        }
                    }
                    dialog.show()
                })
                card.addView(button("Manual escalation") {
                    promptReason("Escalate dispute", 3) {
                        actions.updateDisputeWorkflow(item, false, null, null, false, true, it)
                    }
                })
            }
            if (state.statementDisputeWorkflowLoadingId == item.disputeId) {
                card.addView(text("Workflow history লোড হচ্ছে…", 10f, MUTED))
            }
            state.statementDisputeWorkflowErrors[item.disputeId]?.let { card.addView(text(it, 10f, DANGER)) }
            state.statementDisputeWorkflows[item.disputeId]?.events?.forEach { event ->
                card.addView(text(
                    "\${event.eventType} • \${event.createdAt} • \${event.reason}",
                    10f, MUTED
                ))
            }
            disputeQueueRows.addView(card, spaced())
        }
        if (state.statementDisputeQueueHasMore) {
            disputeQueueRows.addView(text(
                "Showing \${state.statementDisputeQueueRows.size} of \${state.statementDisputeQueueTotalCount} cases",
                10f, MUTED
            ), spaced())
        }
    }

    private fun renderDisputes(
        disputes: List<OwnStatementDispute>,
        loading: Boolean,
        saving: Boolean,
        error: String?
    ) {
        disputeRows.removeAllViews()
        latestDisputes = disputes
        if (loading) disputeRows.addView(text("Dispute cases লোড হচ্ছে…", 12f, MUTED), spaced())
        if (saving) disputeRows.addView(text("Dispute action সংরক্ষণ হচ্ছে…", 12f, MUTED), spaced())
        if (error != null) disputeRows.addView(text(error, 12f, DANGER), spaced())
        if (disputes.isEmpty() && !loading && error == null) {
            disputeRows.addView(text("এই import-এর কোনো dispute / chargeback case নেই।", 12f, MUTED), spaced())
        }
        disputes.forEach { dispute ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(text("${dispute.subject} • ${dispute.status}", 14f, INK, true))
            card.addView(text(
                "${dispute.disputeType} • Row: ${dispute.statementRowId}\nCollection: ${dispute.collectionId ?: "—"}\n${dispute.description}",
                11f, MUTED
            ))
            card.addView(button(if (selectedDisputeId == dispute.disputeId) "Evidence attachment target selected" else "এই case-এ evidence attach করুন") {
                selectedDisputeId = dispute.disputeId
                status.text = "Selected dispute: ${dispute.subject}"
                renderEvidence(currentEvidence, false, false, false, null)
            })
            dispute.events.forEach { event ->
                card.addView(text("${event.eventType} • ${event.createdAt} • ${event.note}", 10f, MUTED))
            }
            dispute.evidence.forEach { evidence ->
                card.addView(text("Evidence: ${evidence.fileName} • ${evidence.evidenceId}", 10f, MUTED))
            }
            if (dispute.status == "open") {
                card.addView(button("Under review") { promptReason("Review note", 4) { actions.updateDispute(dispute, "under_review", it) } })
                card.addView(button("Resolve case") { promptReason("Resolution note", 4) { actions.updateDispute(dispute, "resolved", it) } })
                card.addView(button("Reject case") { promptReason("Rejection reason", 4) { actions.updateDispute(dispute, "rejected", it) } })
            } else if (dispute.status == "under_review") {
                card.addView(button("Resolve case") { promptReason("Resolution note", 4) { actions.updateDispute(dispute, "resolved", it) } })
                card.addView(button("Reject case") { promptReason("Rejection reason", 4) { actions.updateDispute(dispute, "rejected", it) } })
            }
            disputeRows.addView(card, spaced())
        }
        disputeRows.addView(text(
            "Case status is an audit workflow only. It does not reverse settlement batches, change collection balances or mutate payment records.",
            11f, AdminDesignTokens.Status.warning
        ), spaced())
    }

    private fun renderRetentionPolicy(
        policy: OwnStatementEvidenceRetentionPolicy?,
        loading: Boolean,
        saving: Boolean,
        error: String?
    ) {
        retentionEvents.removeAllViews()
        retentionStatus.text = when {
            loading -> "Retention policy লোড হচ্ছে…"
            saving -> "Retention policy সংরক্ষণ হচ্ছে…"
            error != null -> error
            policy == null || !policy.configured -> "Retention policy configured নয়। কোনো retention duration অনুমান করা হয়নি।"
            else -> "Minimum retention: ${policy.retentionDays} days • Automatic deletion: disabled"
        }
        retentionStatus.setTextColor(if (error != null) DANGER else MUTED)
        if (policy == null) return
        if (policy.configured && retentionDays.text.isNullOrBlank()) {
            retentionDays.setText(policy.retentionDays?.toString().orEmpty())
        }
        policy.events.forEach { event ->
            retentionEvents.addView(text(
                "${event.previousRetentionDays ?: "Unconfigured"} → ${event.newRetentionDays} days • ${event.createdAt}\n${event.reason}",
                11f, MUTED
            ), spaced())
        }
        if (!policy.automaticDeletionEnabled) {
            retentionEvents.addView(text(
                "এই policy শুধু minimum retention metadata নির্ধারণ করে। কোনো evidence file স্বয়ংক্রিয়ভাবে delete হবে না।",
                11f, AdminDesignTokens.Status.warning
            ), spaced())
        }
    }

    private fun promptReason(title: String, minimumLength: Int, submit: (String) -> Unit) {
        val field = EditText(context).apply {
            hint = if (minimumLength >= 10) "কমপক্ষে ১০ অক্ষরের reason" else "Review reason"
            minLines = 2
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(field)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("নিশ্চিত", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = field.text.toString().trim()
                if (reason.length < minimumLength || reason.length > 2000) {
                    field.error = "Reason ${minimumLength}–২০০০ অক্ষরের মধ্যে দিন।"
                } else {
                    submit(reason)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun renderHistory(
        imports: List<OwnStatementImportSummary>,
        loading: Boolean,
        error: String?,
        hasMore: Boolean
    ) {
        historyRows.removeAllViews()
        if (loading) historyRows.addView(text("History লোড হচ্ছে…", 12f, MUTED), spaced())
        if (error != null) historyRows.addView(text(error, 12f, DANGER), spaced())
        if (imports.isEmpty() && !loading && error == null) {
            historyRows.addView(text("কোনো statement import পাওয়া যায়নি।", 12f, MUTED), spaced())
        }
        imports.forEach { item ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(text("${item.sourceFileName} • ${item.provider}", 14f, INK, true))
            card.addView(text(
                "${item.settlementChannel} • ${item.importedRowCount} rows • ${item.collisionRowCount} collisions\n${item.importedAt}",
                11f, MUTED
            ))
            card.addView(button("Import খুলুন") { actions.loadImport(item.importId) })
            historyRows.addView(card, spaced())
        }
        historyRows.addView(text(if (hasMore) "আরও import উপলব্ধ।" else "সব import দেখানো হয়েছে।", 11f, MUTED), spaced())
    }

    private fun renderCollisionGroup(
        group: OwnStatementCollisionGroup?,
        loading: Boolean,
        error: String?
    ) {
        collisionRows.removeAllViews()
        latestCollisionGroup = group
        if (loading) collisionRows.addView(text("Collision group লোড হচ্ছে…", 12f, MUTED), spaced())
        if (error != null) collisionRows.addView(text(error, 12f, DANGER), spaced())
        if (group == null) return
        collisionRows.addView(text(
            "Group: ${group.groupFingerprint} • ${group.rows.size}টি colliding statement row",
            11f, AdminDesignTokens.Status.warning
        ), spaced())
        collisionRows.addView(text(
            if (group.isResolved) "Resolved canonical row: ${group.canonicalStatementRowId ?: "—"}" else "এই group unresolved; একটিমাত্র valid candidate canonical হিসেবে নির্বাচন করা যাবে।",
            12f, if (group.isResolved) AdminDesignTokens.Status.success else AdminDesignTokens.Status.warning
        ), spaced())
        group.rows.forEach { row ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(text("${row.sourceFileName} • Row ${row.rowNumber}", 13f, INK, true))
            card.addView(text(
                "Import: ${row.importId}\nProvider: ${row.provider} • ${row.settlementChannel}\nReference: ${row.externalReference}\nAmount: ${row.statementAmount}\nCandidate: ${row.candidateCollectionId ?: "—"}\nStatus: ${row.matchStatus}",
                11f, MUTED
            ))
            card.addView(button("এই import খুলুন") { actions.loadImport(row.importId) })
            if (!group.isResolved && row.matchStatus == "matched_candidate" && row.candidateCollectionId != null) {
                card.addView(button("এই row canonical হিসেবে resolve করুন") {
                    val reason = collisionReason.text.toString().trim()
                    val evidence = collisionEvidence.text.toString().trim()
                    if (reason.isBlank()) collisionReason.error = "Decision reason লিখুন।"
                    else if (evidence.isBlank()) collisionEvidence.error = "Evidence reference লিখুন।"
                    else actions.resolveCollision(row.rowId, reason, evidence)
                })
            }
            collisionRows.addView(card, spaced())
        }
        group.resolutionEvents.forEach { event ->
            collisionRows.addView(text(
                "${event.eventType} • ${event.createdAt}\nReason: ${event.reason}\nVerified evidence ID: ${event.evidenceId ?: event.evidenceReference}",
                11f, MUTED
            ), spaced())
        }
        if (group.isResolved) {
            collisionRows.addView(button("Resolution reverse করুন") {
                val rowId = group.canonicalStatementRowId ?: group.rows.firstOrNull()?.rowId ?: return@button
                val reason = collisionReason.text.toString().trim()
                val evidence = collisionEvidence.text.toString().trim()
                if (reason.isBlank()) collisionReason.error = "Reversal reason লিখুন।"
                else if (evidence.isBlank()) collisionEvidence.error = "Reversal evidence reference লিখুন।"
                else actions.reverseCollisionResolution(rowId, reason, evidence)
            }, spaced())
        }
    }


    private var currentEvidence: List<OwnStatementEvidence> = emptyList()

    private fun renderEvidence(
        evidence: List<OwnStatementEvidence>,
        loading: Boolean,
        uploading: Boolean,
        saving: Boolean,
        error: String?
    ) {
        currentEvidence = evidence
        evidenceRows.removeAllViews()
        if (loading) evidenceRows.addView(text("Evidence list লোড হচ্ছে…", 12f, MUTED), spaced())
        if (uploading) evidenceRows.addView(text("Private evidence upload ও SHA-256 verification হচ্ছে…", 12f, MUTED), spaced())
        if (saving) evidenceRows.addView(text("Evidence review/archive decision সংরক্ষণ হচ্ছে…", 12f, MUTED), spaced())
        if (error != null) evidenceRows.addView(text(error, 12f, DANGER), spaced())
        val importId = latestImport?.importId ?: return
        val scoped = evidence.filter { it.importId == importId }
        if (scoped.isEmpty() && !loading && error == null) {
            evidenceRows.addView(text("এই statement import-এর কোনো evidence নেই।", 12f, MUTED), spaced())
        }
        scoped.forEach { item ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(text("${item.fileName} • ${item.evidenceType}", 13f, INK, true))
            card.addView(text(
                "${item.mimeType} • ${item.byteSize} bytes\nSHA-256: ${item.sha256}\nVerified: ${item.sha256VerifiedAt}",
                11f, MUTED
            ))
            if (item.description.isNotBlank()) card.addView(text(item.description, 11f, MUTED))
            card.addView(text("Review status: ${item.status}${if (item.archivedAt.isNotBlank()) " • Archived" else ""}", 11f, MUTED))
            card.addView(button("Private evidence খুলুন") { actions.openEvidence(item.storageObjectPath) })
            item.events.forEach { event -> card.addView(text("${event.eventType} • ${event.createdAt} • ${event.note}", 10f, MUTED)) }
            when (item.status) {
                "submitted" -> {
                    card.addView(button("Evidence accept করুন") { promptReason("Evidence accept", 4) { actions.reviewEvidence(item, "accepted", it) } })
                    card.addView(button("Evidence reject করুন") { promptReason("Evidence reject", 4) { actions.reviewEvidence(item, "rejected", it) } })
                }
                "accepted", "rejected" -> card.addView(button("Evidence archive করুন") {
                    promptReason("Evidence archive", 10) { actions.archiveEvidence(item, it) }
                })
                "archived" -> card.addView(button("Evidence restore করুন") {
                    promptReason("Evidence restore", 10) { actions.restoreEvidence(item, it) }
                })
            }
            selectedDisputeId?.let { disputeId ->
                latestDisputes.firstOrNull { it.disputeId == disputeId }?.let { dispute ->
                    if (dispute.importId == item.importId && item.archivedAt.isBlank()) {
                        card.addView(button("Selected dispute-এ evidence attach করুন") {
                            promptReason("Evidence link note", 0) { actions.attachDisputeEvidence(dispute, item, it) }
                        })
                    }
                }
            }
            if (item.evidenceType == "collision_support" && item.collisionGroupFingerprint != null && item.status == "accepted") {
                card.addView(button("Collision evidence ID ব্যবহার করুন") {
                    collisionEvidence.setText(item.evidenceId)
                })
            }
            evidenceRows.addView(card, spaced())
        }
    }

    private var latestImport: OwnStatementImport? = null

    private fun submitSelectedSettlement() {
        val imported = latestImport ?: return
        val selected = selectedAllocations.values.toList()
        if (selected.isEmpty()) {
            status.text = "কমপক্ষে একটি matched candidate row নির্বাচন করুন।"
            status.setTextColor(DANGER)
            return
        }
        if (selected.map { it.first }.distinct().size != selected.size) {
            status.text = "একই collection একাধিক statement row-তে আছে। একটি row নির্বাচন করুন।"
            status.setTextColor(DANGER)
            return
        }
        val allocations = mutableListOf<OwnSettlementAllocationRequest>()
        for ((collectionId, amountField) in selected) {
            val row = imported.rows.firstOrNull { it.candidateCollectionId == collectionId && it.matchStatus == "matched_candidate" }
            val amount = runCatching { java.math.BigDecimal(amountField.text.toString().trim()) }.getOrNull()
            val remaining = row?.candidateRemainingAmount
            if (amount == null || amount <= java.math.BigDecimal.ZERO || remaining == null || amount > remaining || amount.scale() > 2) {
                status.text = "প্রতিটি allocation positive হতে হবে এবং remaining balance অতিক্রম করতে পারবে না।"
                status.setTextColor(DANGER)
                return
            }
            allocations.add(OwnSettlementAllocationRequest(collectionId, amount))
        }
        val batch = batchReference.text.toString().trim().ifBlank { imported.sourceFileName }
        val fee = feeAmount.text.toString().trim()
        val actual = actualReceived.text.toString().trim()
        val reason = settlementReason.text.toString().trim()
        if (batch.isBlank() || reason.isBlank()) {
            status.text = "Batch reference ও reason লিখুন।"
            status.setTextColor(DANGER)
            return
        }
        actions.recordSettlement(imported.settlementChannel, imported.provider, batch, fee, actual, reason, allocations)
    }

    private fun statusLabel(value: String): String = when (value) {
        "matched_candidate" -> "Review candidate"
        "ambiguous" -> "Ambiguous"
        "amount_variance" -> "Amount variance"
        "duplicate_reference_collision" -> "Duplicate reference collision"
        else -> "Unmatched"
    }

    private fun input(hintText: String) = EditText(context).apply {
        hint = hintText
        setSingleLine(true)
        textSize = 14f
    }

    private fun button(value: String, action: () -> Unit) = Button(context).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val DANGER = AdminDesignTokens.Status.error
    }
}
