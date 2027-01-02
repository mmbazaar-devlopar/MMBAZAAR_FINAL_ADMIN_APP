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
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementExportSummary
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementCollisionGroup
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidence
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidenceRetentionPolicy
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDispute
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeQueueItem
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementAllocationRequest
import java.math.BigDecimal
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
        fun exportImport(importId: String, reason: String)
        fun loadExports(importId: String?)
        fun loadMoreExports()
        fun downloadExport(exportId: String)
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
    private val fileLabel = text(context.getString(R.string.own_statement_ui_no_csv_selected), 13f, MUTED)
    private val provider = input(context.getString(R.string.own_statement_ui_provider_hint))
    private val account = input(context.getString(R.string.own_statement_ui_account_hint))
    private val channelValues = listOf("bank", "mobile_wallet", "cod_courier")
    private val channel = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
            channelValues.map { settlementChannelLabel(it) })
    }
    private val importId = input(context.getString(R.string.own_statement_ui_import_id_hint))
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val historySearch = input(context.getString(R.string.own_statement_ui_history_search_hint))
    private val historyRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val exportRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val collisionRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val collisionReason = input(context.getString(R.string.own_statement_ui_collision_reason_hint))
    private val collisionEvidence = input(context.getString(R.string.own_statement_ui_collision_evidence_hint))
    private val evidenceFileLabel = text(context.getString(R.string.own_statement_ui_no_evidence_selected), 12f, MUTED)
    private val evidenceDescription = input(context.getString(R.string.own_statement_ui_evidence_description_hint))
    private val evidenceTypeValues = listOf("statement_document", "transaction_receipt", "collision_support", "other")
    private val evidenceType = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
            evidenceTypeValues.map { evidenceTypeLabel(it) })
    }
    private val evidenceRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val retentionDays = input(context.getString(R.string.own_statement_ui_retention_days_hint))
    private val retentionReason = input(context.getString(R.string.own_statement_ui_retention_reason_hint))
    private val retentionStatus = text(context.getString(R.string.own_statement_ui_retention_not_loaded), 12f, MUTED)
    private val retentionEvents = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val disputeRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val disputeQueueRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val disputeQueueSearch = input(context.getString(R.string.own_statement_ui_dispute_search_hint))
    private val disputeQueueStatusValues = listOf("all", "open", "under_review", "resolved", "rejected")
    private val disputeQueueTypeValues = listOf("all", "duplicate_reference", "amount_mismatch", "missing_collection", "unrecognized_transaction", "fee_variance", "chargeback", "other")
    private val disputeQueuePriorityValues = listOf("all", "low", "normal", "high", "urgent")
    private val disputeQueueSlaValues = listOf("all", "due", "overdue", "no_target")
    private val disputeQueueStatus = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, disputeQueueStatusValues.map { disputeStatusLabel(it) }) }
    private val disputeQueueType = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, disputeQueueTypeValues.map { disputeTypeLabel(it) }) }
    private val disputeQueuePriority = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, disputeQueuePriorityValues.map { priorityLabel(it) }) }
    private val disputeQueueSla = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, disputeQueueSlaValues.map { slaFilterLabel(it) }) }
    private var latestDisputes: List<OwnStatementDispute> = emptyList()
    private var selectedDisputeId: String? = null
    private var selectedEvidenceBytes: ByteArray? = null
    private var selectedEvidenceFileName: String = ""
    private var selectedEvidenceMimeType: String = ""
    private var latestCollisionGroup: OwnStatementCollisionGroup? = null
    private val batchReference = input(context.getString(R.string.own_statement_ui_batch_reference_hint))
    private val feeAmount = input(context.getString(R.string.own_statement_ui_recorded_fee_hint)).apply { setText("0") }
    private val actualReceived = input(context.getString(R.string.own_statement_ui_actual_received_hint))
    private val settlementReason = input(context.getString(R.string.own_statement_ui_settlement_reason_hint))
    private val selectedAllocations = linkedMapOf<String, Pair<String, EditText>>()
    private var selectedBytes: ByteArray? = null
    private var selectedFileName: String = ""

    init {
        isFillViewport = true
        body.addView(button(context.getString(R.string.own_statement_ui_back_finance)) { actions.back() }, spaced())
        body.addView(text(context.getString(R.string.own_statement_ui_brand), 11f, MUTED, true), spaced())
        body.addView(text(context.getString(R.string.own_statement_ui_title), 24f, INK, true), spaced())
        body.addView(text(
            context.getString(R.string.own_statement_ui_description),
            13f, MUTED
        ), spaced())
        body.addView(status, spaced())
        body.addView(text(context.getString(R.string.own_statement_ui_channel_title), 14f, INK, true), spaced())
        body.addView(channel, spaced())
        body.addView(provider, spaced())
        body.addView(account, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_pick_csv)) { actions.pickFile() }, spaced())
        body.addView(fileLabel, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_import_statement)) {
            val bytes = selectedBytes ?: return@button
            val providerValue = provider.text.toString().trim()
            if (providerValue.isBlank()) {
                provider.error = context.getString(R.string.own_statement_ui_provider_required)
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
        body.addView(text(context.getString(R.string.own_statement_ui_history_previous), 18f, INK, true), spaced())
        body.addView(importId, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_open_import_id)) {
            val id = importId.text.toString().trim()
            if (id.isBlank()) importId.error = context.getString(R.string.own_statement_ui_import_id_required) else actions.loadImport(id)
        }, spaced())
        body.addView(rows, spaced())
        body.addView(text(context.getString(R.string.own_statement_ui_history_title), 18f, INK, true), spaced())
        body.addView(historySearch, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_history_search)) { actions.loadHistory(historySearch.text.toString()) }, spaced())
        body.addView(historyRows, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_load_more_imports)) { actions.loadMoreHistory() }, spaced())
        body.addView(text(context.getString(R.string.own_statement_export_history_title), 18f, INK, true), spaced())
        body.addView(text(context.getString(R.string.own_statement_export_history_description), 12f, MUTED), spaced())
        body.addView(exportRows, spaced())
        body.addView(button(context.getString(R.string.own_statement_export_load_more)) { actions.loadMoreExports() }, spaced())
        body.addView(text(context.getString(R.string.own_statement_ui_collision_title), 18f, INK, true), spaced())
        body.addView(collisionReason, spaced())
        body.addView(collisionEvidence, spaced())
        body.addView(collisionRows, spaced())
        body.addView(text(context.getString(R.string.own_statement_ui_evidence_attachment_title), 18f, INK, true), spaced())
        body.addView(evidenceType, spaced())
        body.addView(evidenceDescription, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_pick_evidence)) { actions.pickEvidence() }, spaced())
        body.addView(evidenceFileLabel, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_upload_verify_evidence)) {
            val imported = latestImport ?: return@button
            val bytes = selectedEvidenceBytes ?: return@button
            val type = when (evidenceType.selectedItemPosition) {
                1 -> "transaction_receipt"
                2 -> "collision_support"
                3 -> "other"
                else -> "statement_document"
            }
            if (type == "collision_support" && latestCollisionGroup == null) {
                status.text = context.getString(R.string.own_statement_ui_collision_open_first)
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
        body.addView(text(context.getString(R.string.own_statement_ui_retention_title), 18f, INK, true), spaced())
        body.addView(retentionStatus, spaced())
        body.addView(retentionDays, spaced())
        body.addView(retentionReason, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_save_retention)) {
            actions.setRetentionPolicy(retentionDays.text.toString(), retentionReason.text.toString())
        }, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_refresh_retention)) { actions.loadRetentionPolicy() }, spaced())
        body.addView(retentionEvents, spaced())
        body.addView(text(context.getString(R.string.own_statement_ui_dispute_queue_title), 18f, INK, true), spaced())
        body.addView(disputeQueueSearch, spaced())
        body.addView(disputeQueueStatus, spaced())
        body.addView(disputeQueueType, spaced())
        body.addView(disputeQueuePriority, spaced())
        body.addView(disputeQueueSla, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_search_dispute_queue)) {
            actions.loadDisputeQueue(
                disputeQueueSearch.text.toString(),
                disputeQueueStatusValues.getOrElse(disputeQueueStatus.selectedItemPosition) { "all" },
                disputeQueueTypeValues.getOrElse(disputeQueueType.selectedItemPosition) { "all" },
                disputeQueuePriorityValues.getOrElse(disputeQueuePriority.selectedItemPosition) { "all" },
                disputeQueueSlaValues.getOrElse(disputeQueueSla.selectedItemPosition) { "all" }
            )
        }, spaced())
        body.addView(disputeQueueRows, spaced())
        body.addView(button(context.getString(R.string.own_statement_ui_load_more_disputes)) { actions.loadMoreDisputeQueue() }, spaced())
        body.addView(text(context.getString(R.string.own_statement_ui_selected_dispute_detail), 18f, INK, true), spaced())
        body.addView(disputeRows, spaced())
        addView(body)
        actions.loadDisputeQueue("", "all", "all", "all", "all")
    }

    fun setSelectedEvidenceFile(bytes: ByteArray, fileName: String, mimeType: String) {
        selectedEvidenceBytes = bytes
        selectedEvidenceFileName = fileName
        selectedEvidenceMimeType = mimeType
        evidenceFileLabel.text = context.getString(R.string.own_statement_ui_evidence_file_meta, fileName, bytes.size, mimeType)
    }

    fun setSelectedFile(bytes: ByteArray, fileName: String) {
        selectedBytes = bytes
        selectedFileName = fileName
        fileLabel.text = context.getString(R.string.own_statement_ui_csv_file_meta, fileName, bytes.size)
        status.text = context.getString(R.string.own_statement_ui_file_selected_notice)
    }

    fun render(state: OwnFinanceState) {
        status.text = when {
            state.statementCollisionSaving -> context.getString(R.string.own_statement_ui_collision_saving)
            state.statementCollisionError != null -> state.statementCollisionError
            state.statementImportLoading -> context.getString(R.string.own_statement_ui_import_loading)
            state.settlementsSaving -> context.getString(R.string.own_statement_ui_settlement_saving)
            state.settlementsError != null -> state.settlementsError
            state.settlementsNotice != null -> state.settlementsNotice
            state.statementImportError != null -> state.statementImportError
            state.statementImportNotice != null -> state.statementImportNotice
            state.statementImport != null -> context.getString(R.string.own_statement_ui_import_summary, state.statementImport.importId, state.statementImport.importedRowCount)
            else -> context.getString(R.string.own_statement_ui_select_normalized_csv)
        }
        status.setTextColor(if (state.statementImportError != null) DANGER else MUTED)
        renderImport(state.statementImport)
        renderHistory(state.statementHistory, state.statementHistoryLoading, state.statementHistoryError, state.statementHistoryHasMore)
        renderExports(state)
        renderCollisionGroup(state.statementCollisionGroup, state.statementCollisionLoading, state.statementCollisionError)
        renderDisputes(state.statementDisputes, state.statementDisputesLoading, state.statementDisputesSaving, state.statementDisputesError)
        renderDisputeQueue(state)
        renderEvidence(state.statementEvidence, state.statementEvidenceLoading, state.statementEvidenceUploading, state.statementEvidenceSaving, state.statementEvidenceError)
        renderRetentionPolicy(state.statementEvidenceRetentionPolicy, state.statementEvidenceRetentionLoading, state.statementEvidenceRetentionSaving, state.statementEvidenceRetentionError)
    }

    private var renderedImportFingerprint: String? = null

    private fun renderImport(imported: OwnStatementImport?) {
        val fingerprint = imported?.let { item ->
            item.importId + item.aging.hashCode() + item.rows.joinToString(separator = "|") { row -> row.rowId + ":" + row.matchStatus + ":" + row.candidateRemainingAmount + ":" + row.settlementStatus + ":" + row.settlementAllocatedAmount }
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
            context.getString(R.string.own_statement_ui_import_metadata, imported.provider, imported.accountReference.ifBlank { "—" }, imported.sourceFileName, imported.sourceSha256, imported.importedRowCount, matched, ambiguous, variance, unmatched, collisions),
            12f, INK
        ).apply {
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), AdminDesignTokens.light.border)
            }
        }, spaced())
        imported.aging?.let { aging ->
            val agingCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            agingCard.addView(text(
                context.getString(R.string.own_statement_ui_aging_summary, aging.pendingCount, money.format(aging.pendingAmount), aging.oldestPendingAgeDays),
                13f, if (aging.pendingCount > 0) AdminDesignTokens.Status.warning else INK, true
            ))
            agingCard.addView(text(
                context.getString(R.string.own_statement_ui_aging_status_counts, aging.candidateCount, aging.unmatchedCount, aging.ambiguousCount, aging.amountVarianceCount, aging.duplicateCollisionCount),
                11f, MUTED
            ))
            agingCard.addView(text(
                context.getString(R.string.own_statement_ui_aging_buckets, aging.age0To1DaysCount, aging.age2To7DaysCount, aging.age8To30DaysCount, aging.age31PlusDaysCount),
                11f, MUTED
            ))
            rows.addView(agingCard, spaced())
        }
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
                context.getString(R.string.own_statement_ui_row_amount_status, row.rowNumber, money.format(row.amount), statusLabel(row.matchStatus)),
                14f, INK, true
            ))
            card.addView(text(context.getString(R.string.own_statement_ui_reference, row.externalReference), 12f, MUTED))
            if (row.postedAt.isNotBlank()) card.addView(text(context.getString(R.string.own_statement_ui_posted, row.postedAt), 11f, MUTED))
            if (row.description.isNotBlank()) card.addView(text(row.description, 11f, MUTED))
            if (row.candidateCollectionId != null) {
                card.addView(text(
                    context.getString(R.string.own_statement_ui_candidate_collection, row.candidateCollectionId, row.candidateRemainingAmount?.let { money.format(it) } ?: "—"),
                    11f, AdminDesignTokens.Status.warning
                ))
            }

            if (row.candidateCollectionId != null) {
                card.addView(text(
                    context.getString(R.string.own_statement_ui_settlement_row, row.settlementStatus, money.format(row.settlementAllocatedAmount), row.settlementRemainingAmount?.let { money.format(it) } ?: "—"),
                    11f, MUTED
                ))
                if (row.settlementBatchIds.isNotEmpty()) {
                    card.addView(text(context.getString(R.string.own_statement_ui_settlement_batch_ids, row.settlementBatchIds.joinToString()), 10f, MUTED))
                }
            }

            if (row.matchStatus == "matched_candidate" && row.candidateCollectionId != null && row.candidateRemainingAmount != null && row.candidateRemainingAmount > BigDecimal.ZERO) {
                val amountField = input(context.getString(R.string.own_statement_ui_allocation_amount_hint)).apply {
                    setText(row.amount.min(row.candidateRemainingAmount).toPlainString())
                }
                val check = CheckBox(context).apply {
                    text = context.getString(R.string.own_statement_ui_include_collection)
                    setOnCheckedChangeListener { _, checked ->
                        if (checked) selectedAllocations[row.rowId] = row.candidateCollectionId to amountField
                        else selectedAllocations.remove(row.rowId)
                    }
                }
                card.addView(check)
                card.addView(amountField)
            }
            card.addView(button(context.getString(R.string.own_statement_ui_open_dispute_case)) { showCreateDisputeDialog(row) })
            if (row.matchStatus == "duplicate_reference_collision") {
                card.addView(button(context.getString(R.string.own_statement_ui_show_duplicate_rows)) { actions.loadCollisionGroup(row.rowId) })
            }
            if (row.matchNote.isNotBlank()) card.addView(text(row.matchNote, 11f, MUTED))
            rows.addView(card, spaced())
        }
        rows.addView(text(context.getString(R.string.own_statement_ui_review_candidate_warning), 12f, AdminDesignTokens.Status.warning), spaced())
        rows.addView(text(context.getString(R.string.own_statement_ui_explicit_settlement_form), 18f, INK, true), spaced())
        rows.addView(batchReference, spaced())
        rows.addView(feeAmount, spaced())
        rows.addView(actualReceived, spaced())
        rows.addView(settlementReason, spaced())
        rows.addView(button(context.getString(R.string.own_statement_ui_save_selected_settlement)) { submitSelectedSettlement() }, spaced())
    }




    private fun showCreateDisputeDialog(row: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportRow) {
        val type = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf(
                "Duplicate reference", "Amount mismatch", "Missing collection",
                "Unrecognized transaction", "Fee variance", "Chargeback", "Other"
            ))
        }
        val subject = input(context.getString(R.string.own_statement_ui_dispute_subject_hint))
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_statement_ui_dispute_description_hint)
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
            .setTitle(context.getString(R.string.own_statement_ui_create_dispute_title))
            .setView(fields)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_statement_ui_create_case), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cleanSubject = subject.text.toString().trim()
                val cleanDescription = description.text.toString().trim()
                if (cleanSubject.length !in 4..160) subject.error = context.getString(R.string.own_statement_ui_subject_length_error)
                else if (cleanDescription.length !in 10..4000) description.error = context.getString(R.string.own_statement_ui_description_length_error)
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
        if (state.statementDisputeQueueLoading) disputeQueueRows.addView(text(context.getString(R.string.own_statement_ui_dispute_queue_loading), 12f, MUTED), spaced())
        state.statementDisputeQueueError?.let { disputeQueueRows.addView(text(it, 12f, DANGER), spaced()) }
        if (state.statementDisputeQueueRows.isEmpty() && !state.statementDisputeQueueLoading) {
            disputeQueueRows.addView(text(context.getString(R.string.own_statement_ui_dispute_queue_empty), 11f, MUTED), spaced())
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
            card.addView(text(context.getString(R.string.own_statement_ui_dispute_detail, item.subject, disputeStatusLabel(item.status)), 14f, INK, true))
            card.addView(text(
                context.getString(R.string.own_statement_ui_dispute_queue_summary, disputeTypeLabel(item.disputeType), item.openedAt, priorityLabel(item.priority), item.assigneeId?.takeLast(8) ?: context.getString(R.string.own_statement_ui_unassigned), item.slaDueAt ?: context.getString(R.string.own_statement_ui_not_set), item.escalationLevel, item.version, item.description),
                11f, MUTED
            ))
            card.addView(button(context.getString(R.string.own_statement_ui_open_dispute_detail)) {
                actions.loadImport(item.importId)
                actions.loadDisputeWorkflow(item.disputeId)
            })
            card.addView(button(context.getString(R.string.own_statement_ui_export_evidence_manifest)) {
                promptReason(context.getString(R.string.own_statement_ui_export_evidence_manifest), 3) {
                    actions.exportDisputeManifest(item.disputeId, it)
                }
            })
            val active = item.status in setOf("open", "under_review")
            if (active) {
                card.addView(button(context.getString(R.string.own_statement_ui_assign_dispute_me)) {
                    promptReason(context.getString(R.string.own_statement_ui_assign_dispute_me), 3) {
                        actions.updateDisputeWorkflow(item, true, null, null, false, false, it)
                    }
                })
                card.addView(button(context.getString(R.string.own_statement_ui_change_dispute_priority)) {
                    val priorities = arrayOf("low", "normal", "high", "urgent")
                    AlertDialog.Builder(context).setTitle(context.getString(R.string.own_statement_ui_dispute_priority_title))
                        .setItems(priorities.map { priorityLabel(it) }.toTypedArray()) { _, index ->
                            promptReason(context.getString(R.string.own_statement_ui_priority_reason), 3) {
                                actions.updateDisputeWorkflow(item, false, priorities[index], null, false, false, it)
                            }
                        }.setNegativeButton(context.getString(R.string.common_cancel), null).show()
                })
                card.addView(button(context.getString(R.string.own_statement_ui_set_dispute_sla)) {
                    val due = EditText(context).apply { hint = context.getString(R.string.own_statement_ui_sla_due_hint) }
                    val reason = EditText(context).apply { hint = context.getString(R.string.own_statement_ui_sla_reason_hint) }
                    val form = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(due); addView(reason) }
                    val dialog = AlertDialog.Builder(context).setTitle(context.getString(R.string.own_statement_ui_dispute_sla_title)).setView(form)
                        .setNegativeButton(context.getString(R.string.common_cancel), null).setPositiveButton(context.getString(R.string.common_save), null).create()
                    dialog.setOnShowListener {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                            if (due.text.toString().isBlank() || reason.text.toString().trim().length !in 3..500) {
                                reason.error = context.getString(R.string.own_statement_ui_sla_reason_error)
                            } else {
                                actions.updateDisputeWorkflow(item, false, null, due.text.toString().trim(), true, false, reason.text.toString().trim())
                                dialog.dismiss()
                            }
                        }
                    }
                    dialog.show()
                })
                card.addView(button(context.getString(R.string.own_statement_ui_manual_escalation)) {
                    promptReason(context.getString(R.string.own_statement_ui_escalate_dispute), 3) {
                        actions.updateDisputeWorkflow(item, false, null, null, false, true, it)
                    }
                })
            }
            if (state.statementDisputeWorkflowLoadingId == item.disputeId) {
                card.addView(text(context.getString(R.string.own_statement_ui_workflow_loading), 10f, MUTED))
            }
            state.statementDisputeWorkflowErrors[item.disputeId]?.let { card.addView(text(it, 10f, DANGER)) }
            state.statementDisputeWorkflows[item.disputeId]?.events?.forEach { event ->
                card.addView(text(
                    context.getString(R.string.own_statement_ui_dispute_workflow_event, event.eventType, event.createdAt, event.reason),
                    10f, MUTED
                ))
            }
            disputeQueueRows.addView(card, spaced())
        }
        if (state.statementDisputeQueueHasMore) {
            disputeQueueRows.addView(text(
                context.getString(R.string.own_statement_ui_dispute_queue_showing, state.statementDisputeQueueRows.size, state.statementDisputeQueueTotalCount),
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
        if (loading) disputeRows.addView(text(context.getString(R.string.own_statement_ui_disputes_loading), 12f, MUTED), spaced())
        if (saving) disputeRows.addView(text(context.getString(R.string.own_statement_ui_dispute_action_saving), 12f, MUTED), spaced())
        if (error != null) disputeRows.addView(text(error, 12f, DANGER), spaced())
        if (disputes.isEmpty() && !loading && error == null) {
            disputeRows.addView(text(context.getString(R.string.own_statement_ui_no_import_disputes), 12f, MUTED), spaced())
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
            card.addView(text(context.getString(R.string.own_statement_ui_dispute_detail, dispute.subject, disputeStatusLabel(dispute.status)), 14f, INK, true))
            card.addView(text(
                context.getString(R.string.own_statement_ui_dispute_description_summary, disputeTypeLabel(dispute.disputeType), dispute.statementRowId, dispute.collectionId ?: "—", dispute.description),
                11f, MUTED
            ))
            card.addView(button(if (selectedDisputeId == dispute.disputeId) context.getString(R.string.own_statement_ui_select_evidence_target) else context.getString(R.string.own_statement_ui_attach_evidence_case)) {
                selectedDisputeId = dispute.disputeId
                status.text = context.getString(R.string.own_statement_ui_selected_dispute, dispute.subject)
                renderEvidence(currentEvidence, false, false, false, null)
            })
            dispute.events.forEach { event ->
                card.addView(text(context.getString(R.string.own_statement_ui_dispute_event, event.eventType, event.createdAt, event.note), 10f, MUTED))
            }
            dispute.evidence.forEach { evidence ->
                card.addView(text(context.getString(R.string.own_statement_ui_evidence_detail, evidence.fileName, evidence.evidenceId), 10f, MUTED))
            }
            if (dispute.status == "open") {
                card.addView(button(context.getString(R.string.own_statement_ui_under_review)) { promptReason(context.getString(R.string.own_statement_ui_review_note), 4) { actions.updateDispute(dispute, "under_review", it) } })
                card.addView(button(context.getString(R.string.own_statement_ui_resolve_case)) { promptReason(context.getString(R.string.own_statement_ui_resolution_note), 4) { actions.updateDispute(dispute, "resolved", it) } })
                card.addView(button(context.getString(R.string.own_statement_ui_reject_case)) { promptReason(context.getString(R.string.own_statement_ui_rejection_reason), 4) { actions.updateDispute(dispute, "rejected", it) } })
            } else if (dispute.status == "under_review") {
                card.addView(button(context.getString(R.string.own_statement_ui_resolve_case)) { promptReason(context.getString(R.string.own_statement_ui_resolution_note), 4) { actions.updateDispute(dispute, "resolved", it) } })
                card.addView(button(context.getString(R.string.own_statement_ui_reject_case)) { promptReason(context.getString(R.string.own_statement_ui_rejection_reason), 4) { actions.updateDispute(dispute, "rejected", it) } })
            }
            disputeRows.addView(card, spaced())
        }
        disputeRows.addView(text(
            context.getString(R.string.own_statement_ui_case_audit_warning),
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
            loading -> context.getString(R.string.own_statement_ui_retention_loading)
            saving -> context.getString(R.string.own_statement_ui_retention_saving)
            error != null -> error
            policy == null || !policy.configured -> context.getString(R.string.own_statement_ui_retention_unconfigured)
            else -> context.getString(R.string.own_statement_ui_retention_minimum, policy.retentionDays ?: 0)
        }
        retentionStatus.setTextColor(if (error != null) DANGER else MUTED)
        if (policy == null) return
        if (policy.configured && retentionDays.text.isNullOrBlank()) {
            retentionDays.setText(policy.retentionDays?.toString().orEmpty())
        }
        policy.events.forEach { event ->
            retentionEvents.addView(text(
                context.getString(R.string.own_statement_ui_retention_event, event.previousRetentionDays?.toString() ?: context.getString(R.string.own_statement_ui_not_configured), event.newRetentionDays, event.createdAt, event.reason),
                11f, MUTED
            ), spaced())
        }
        if (!policy.automaticDeletionEnabled) {
            retentionEvents.addView(text(
                context.getString(R.string.own_statement_ui_retention_policy_warning),
                11f, AdminDesignTokens.Status.warning
            ), spaced())
        }
    }

    private fun promptReason(title: String, minimumLength: Int, submit: (String) -> Unit) {
        val field = EditText(context).apply {
            hint = context.getString(if (minimumLength >= 10) R.string.own_statement_ui_reason_minimum_hint else R.string.own_statement_ui_review_reason_hint, minimumLength)
            minLines = 2
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(field)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = field.text.toString().trim()
                if (reason.length < minimumLength || reason.length > 2000) {
                    field.error = context.getString(R.string.own_statement_ui_reason_length_error, minimumLength)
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
        if (loading) historyRows.addView(text(context.getString(R.string.own_statement_ui_history_loading), 12f, MUTED), spaced())
        if (error != null) historyRows.addView(text(error, 12f, DANGER), spaced())
        if (imports.isEmpty() && !loading && error == null) {
            historyRows.addView(text(context.getString(R.string.own_statement_ui_history_empty), 12f, MUTED), spaced())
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
            card.addView(text(context.getString(R.string.own_statement_ui_history_import_title, item.sourceFileName, item.provider), 14f, INK, true))
            card.addView(text(
                context.getString(R.string.own_statement_ui_history_summary, settlementChannelLabel(item.settlementChannel), item.importedRowCount, item.collisionRowCount, item.importedAt),
                11f, MUTED
            ))
            if (item.sourceEvidenceCount > 0) {
                card.addView(text(
                    context.getString(
                        R.string.own_statement_ui_history_source_evidence,
                        item.sourceEvidenceCount,
                        item.latestSourceEvidenceFileName.ifBlank { context.getString(R.string.own_statement_ui_not_available) },
                        item.latestSourceEvidenceVerifiedAt.ifBlank { context.getString(R.string.own_statement_ui_not_available) }
                    ),
                    11f, MUTED
                ))
            } else {
                card.addView(text(context.getString(R.string.own_statement_ui_history_no_source_evidence), 11f, MUTED))
            }
            card.addView(button(context.getString(R.string.own_statement_ui_history_import_open)) { actions.loadImport(item.importId) })
            card.addView(button(context.getString(R.string.own_statement_export_create)) { showExportReasonDialog(item.importId) })
            historyRows.addView(card, spaced())
        }
        historyRows.addView(text(if (hasMore) context.getString(R.string.own_statement_ui_history_more) else context.getString(R.string.own_statement_ui_history_all), 11f, MUTED), spaced())
    }

    private fun renderExports(state: OwnFinanceState) {
        exportRows.removeAllViews()
        if (state.statementExportLoading) exportRows.addView(text(context.getString(R.string.own_statement_export_loading), 12f, MUTED), spaced())
        state.statementExportError?.let { exportRows.addView(text(it, 12f, DANGER), spaced()) }
        state.statementExportNotice?.let { exportRows.addView(text(it, 12f, AdminDesignTokens.Status.success), spaced()) }
        if (state.statementExports.isEmpty() && !state.statementExportLoading && state.statementExportError == null) {
            exportRows.addView(text(context.getString(R.string.own_statement_export_empty), 12f, MUTED), spaced())
        }
        state.statementExports.forEach { item ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(text(item.fileName, 14f, INK, true))
            card.addView(text(context.getString(R.string.own_statement_export_summary, item.csvRowCount, item.byteSize, item.createdAt), 11f, MUTED))
            card.addView(text(context.getString(R.string.own_statement_export_reason, item.reason), 11f, MUTED))
            card.addView(text(context.getString(R.string.own_statement_export_sha256, item.contentSha256), 10f, MUTED))
            card.addView(button(
                if (state.statementExportDownloadId == item.exportId) context.getString(R.string.own_statement_export_downloading)
                else context.getString(R.string.own_statement_export_download)
            ) { actions.downloadExport(item.exportId) }.apply { isEnabled = state.statementExportDownloadId == null })
            exportRows.addView(card, spaced())
        }
        if (state.statementExportHasMore) exportRows.addView(text(context.getString(R.string.own_statement_export_more_available), 11f, MUTED), spaced())
    }

    private fun showExportReasonDialog(importId: String) {
        val field = EditText(context).apply {
            hint = context.getString(R.string.own_statement_export_reason_hint)
            minLines = 3
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_statement_export_reason_title))
            .setView(field)
            .setNegativeButton(context.getString(R.string.own_statement_ui_cancel), null)
            .setPositiveButton(context.getString(R.string.own_statement_export_create), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = field.text.toString().trim()
                if (reason.length !in 3..500) {
                    field.error = context.getString(R.string.own_statement_export_reason_error)
                } else {
                    actions.exportImport(importId, reason)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun renderCollisionGroup(
        group: OwnStatementCollisionGroup?,
        loading: Boolean,
        error: String?
    ) {
        collisionRows.removeAllViews()
        latestCollisionGroup = group
        if (loading) collisionRows.addView(text(context.getString(R.string.own_statement_ui_collision_loading), 12f, MUTED), spaced())
        if (error != null) collisionRows.addView(text(error, 12f, DANGER), spaced())
        if (group == null) return
        collisionRows.addView(text(
            context.getString(R.string.own_statement_ui_collision_group_summary, group.groupFingerprint, group.rows.size),
            11f, AdminDesignTokens.Status.warning
        ), spaced())
        collisionRows.addView(text(
            if (group.isResolved) context.getString(R.string.own_statement_ui_collision_resolved, group.canonicalStatementRowId ?: "—") else context.getString(R.string.own_statement_ui_collision_unresolved),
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
            card.addView(text(context.getString(R.string.own_statement_ui_collision_row_title, row.sourceFileName, row.rowNumber), 13f, INK, true))
            card.addView(text(
                context.getString(R.string.own_statement_ui_collision_row_detail, row.importId, row.provider, settlementChannelLabel(row.settlementChannel), row.externalReference, row.statementAmount, row.candidateCollectionId ?: "—", statusLabel(row.matchStatus)),
                11f, MUTED
            ))
            card.addView(button(context.getString(R.string.own_statement_ui_open_this_import)) { actions.loadImport(row.importId) })
            if (!group.isResolved && row.matchStatus == "matched_candidate" && row.candidateCollectionId != null) {
                card.addView(button(context.getString(R.string.own_statement_ui_resolve_canonical)) {
                    val reason = collisionReason.text.toString().trim()
                    val evidence = collisionEvidence.text.toString().trim()
                    if (reason.isBlank()) collisionReason.error = context.getString(R.string.own_statement_ui_decision_reason_required)
                    else if (evidence.isBlank()) collisionEvidence.error = context.getString(R.string.own_statement_ui_evidence_reference_required)
                    else actions.resolveCollision(row.rowId, reason, evidence)
                })
            }
            collisionRows.addView(card, spaced())
        }
        group.resolutionEvents.forEach { event ->
            collisionRows.addView(text(
                context.getString(R.string.own_statement_ui_collision_event, event.eventType, event.createdAt, event.reason, event.evidenceId ?: event.evidenceReference),
                11f, MUTED
            ), spaced())
        }
        if (group.isResolved) {
            collisionRows.addView(button(context.getString(R.string.own_statement_ui_reverse_resolution)) {
                val rowId = group.canonicalStatementRowId ?: group.rows.firstOrNull()?.rowId ?: return@button
                val reason = collisionReason.text.toString().trim()
                val evidence = collisionEvidence.text.toString().trim()
                if (reason.isBlank()) collisionReason.error = context.getString(R.string.own_statement_ui_reversal_reason_required)
                else if (evidence.isBlank()) collisionEvidence.error = context.getString(R.string.own_statement_ui_reversal_evidence_required)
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
        if (loading) evidenceRows.addView(text(context.getString(R.string.own_statement_ui_evidence_list_loading), 12f, MUTED), spaced())
        if (uploading) evidenceRows.addView(text(context.getString(R.string.own_statement_ui_evidence_uploading), 12f, MUTED), spaced())
        if (saving) evidenceRows.addView(text(context.getString(R.string.own_statement_ui_evidence_review_saving), 12f, MUTED), spaced())
        if (error != null) evidenceRows.addView(text(error, 12f, DANGER), spaced())
        val importId = latestImport?.importId ?: return
        val scoped = evidence.filter { it.importId == importId }
        if (scoped.isEmpty() && !loading && error == null) {
            evidenceRows.addView(text(context.getString(R.string.own_statement_ui_no_evidence), 12f, MUTED), spaced())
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
            card.addView(text(context.getString(R.string.own_statement_ui_evidence_title, item.fileName, evidenceTypeLabel(item.evidenceType)), 13f, INK, true))
            card.addView(text(
                context.getString(R.string.own_statement_ui_evidence_hash_detail, item.mimeType, item.byteSize, item.sha256, item.sha256VerifiedAt),
                11f, MUTED
            ))
            if (item.description.isNotBlank()) card.addView(text(item.description, 11f, MUTED))
            card.addView(text(context.getString(R.string.own_statement_ui_evidence_review_status, evidenceStatusLabel(item.status), if (item.archivedAt.isNotBlank()) context.getString(R.string.own_statement_ui_archived_suffix) else ""), 11f, MUTED))
            card.addView(button(context.getString(R.string.own_statement_ui_open_private_evidence)) { actions.openEvidence(item.storageObjectPath) })
            item.events.forEach { event -> card.addView(text(context.getString(R.string.own_statement_ui_dispute_event, event.eventType, event.createdAt, event.note), 10f, MUTED)) }
            when (item.status) {
                "submitted" -> {
                    card.addView(button(context.getString(R.string.own_statement_ui_accept_evidence)) { promptReason(context.getString(R.string.own_statement_ui_accept_evidence), 4) { actions.reviewEvidence(item, "accepted", it) } })
                    card.addView(button(context.getString(R.string.own_statement_ui_reject_evidence)) { promptReason(context.getString(R.string.own_statement_ui_reject_evidence), 4) { actions.reviewEvidence(item, "rejected", it) } })
                }
                "accepted", "rejected" -> card.addView(button(context.getString(R.string.own_statement_ui_archive_evidence)) {
                    promptReason(context.getString(R.string.own_statement_ui_archive_evidence), 10) { actions.archiveEvidence(item, it) }
                })
                "archived" -> card.addView(button(context.getString(R.string.own_statement_ui_restore_evidence)) {
                    promptReason(context.getString(R.string.own_statement_ui_restore_evidence), 10) { actions.restoreEvidence(item, it) }
                })
            }
            selectedDisputeId?.let { disputeId ->
                latestDisputes.firstOrNull { it.disputeId == disputeId }?.let { dispute ->
                    if (dispute.importId == item.importId && item.archivedAt.isBlank()) {
                        card.addView(button(context.getString(R.string.own_statement_ui_attach_selected_dispute)) {
                            promptReason(context.getString(R.string.own_statement_ui_evidence_link_note), 0) { actions.attachDisputeEvidence(dispute, item, it) }
                        })
                    }
                }
            }
            if (item.evidenceType == "collision_support" && item.collisionGroupFingerprint != null && item.status == "accepted") {
                card.addView(button(context.getString(R.string.own_statement_ui_use_collision_evidence)) {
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
            status.text = context.getString(R.string.own_statement_ui_select_candidate_required)
            status.setTextColor(DANGER)
            return
        }
        if (selected.map { it.first }.distinct().size != selected.size) {
            status.text = context.getString(R.string.own_statement_ui_duplicate_collection_selected)
            status.setTextColor(DANGER)
            return
        }
        val allocations = mutableListOf<OwnSettlementAllocationRequest>()
        for ((collectionId, amountField) in selected) {
            val row = imported.rows.firstOrNull { it.candidateCollectionId == collectionId && it.matchStatus == "matched_candidate" }
            val amount = runCatching { java.math.BigDecimal(amountField.text.toString().trim()) }.getOrNull()
            val remaining = row?.candidateRemainingAmount
            if (amount == null || amount <= java.math.BigDecimal.ZERO || remaining == null || amount > remaining || amount.scale() > 2) {
                status.text = context.getString(R.string.own_statement_ui_allocation_positive_error)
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
            status.text = context.getString(R.string.own_statement_ui_batch_reason_required)
            status.setTextColor(DANGER)
            return
        }
        actions.recordSettlement(imported.settlementChannel, imported.provider, batch, fee, actual, reason, allocations)
    }


    private fun settlementChannelLabel(value: String): String = when (value) {
        "bank" -> context.getString(R.string.own_finance_ui_channel_bank)
        "mobile_wallet" -> context.getString(R.string.own_finance_ui_channel_mobile_wallet)
        "cod_courier" -> context.getString(R.string.own_finance_ui_channel_cod_courier)
        else -> value
    }

    private fun evidenceTypeLabel(value: String): String = when (value) {
        "statement_document" -> context.getString(R.string.own_statement_ui_evidence_type_statement)
        "transaction_receipt" -> context.getString(R.string.own_statement_ui_evidence_type_receipt)
        "collision_support" -> context.getString(R.string.own_statement_ui_evidence_type_collision)
        else -> context.getString(R.string.own_statement_ui_evidence_type_other)
    }

    private fun disputeStatusLabel(value: String): String = when (value) {
        "all" -> context.getString(R.string.own_statement_ui_dispute_status_all)
        "open" -> context.getString(R.string.own_statement_ui_dispute_status_open)
        "under_review" -> context.getString(R.string.own_statement_ui_dispute_status_under_review)
        "resolved" -> context.getString(R.string.own_statement_ui_dispute_status_resolved)
        "rejected" -> context.getString(R.string.own_statement_ui_dispute_status_rejected)
        else -> value
    }

    private fun disputeTypeLabel(value: String): String = when (value) {
        "all" -> context.getString(R.string.own_statement_ui_dispute_type_all)
        "duplicate_reference" -> context.getString(R.string.own_statement_ui_dispute_type_duplicate_label)
        "amount_mismatch" -> context.getString(R.string.own_statement_ui_dispute_type_amount_label)
        "missing_collection" -> context.getString(R.string.own_statement_ui_dispute_type_missing_label)
        "unrecognized_transaction" -> context.getString(R.string.own_statement_ui_dispute_type_unrecognized_label)
        "fee_variance" -> context.getString(R.string.own_statement_ui_dispute_type_fee_label)
        "chargeback" -> context.getString(R.string.own_statement_ui_dispute_type_chargeback_label)
        else -> context.getString(R.string.own_statement_ui_dispute_type_other_label)
    }

    private fun priorityLabel(value: String): String = when (value) {
        "all" -> context.getString(R.string.own_statement_ui_priority_all)
        "low" -> context.getString(R.string.own_statement_ui_priority_low)
        "normal" -> context.getString(R.string.own_statement_ui_priority_normal)
        "high" -> context.getString(R.string.own_statement_ui_priority_high)
        "urgent" -> context.getString(R.string.own_statement_ui_priority_urgent)
        else -> value
    }

    private fun slaFilterLabel(value: String): String = when (value) {
        "all" -> context.getString(R.string.own_statement_ui_sla_all)
        "due" -> context.getString(R.string.own_statement_ui_sla_due)
        "overdue" -> context.getString(R.string.own_statement_ui_sla_overdue)
        "no_target" -> context.getString(R.string.own_statement_ui_sla_no_target)
        else -> value
    }

    private fun evidenceStatusLabel(value: String): String = when (value) {
        "submitted" -> context.getString(R.string.own_statement_ui_evidence_status_submitted)
        "accepted" -> context.getString(R.string.own_statement_ui_evidence_status_accepted)
        "rejected" -> context.getString(R.string.own_statement_ui_evidence_status_rejected)
        "archived" -> context.getString(R.string.own_statement_ui_evidence_status_archived)
        else -> value
    }

    private fun statusLabel(value: String): String = when (value) {
        "matched_candidate" -> context.getString(R.string.own_statement_ui_status_matched)
        "ambiguous" -> context.getString(R.string.own_statement_ui_status_ambiguous)
        "amount_variance" -> context.getString(R.string.own_statement_ui_status_variance)
        "duplicate_reference_collision" -> context.getString(R.string.own_statement_ui_status_collision)
        else -> context.getString(R.string.own_statement_ui_status_unmatched)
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
