package com.mmbazaar.admin.feature.ownbusiness.finance.accounting.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.*
import java.math.BigDecimal

class OwnAccountingView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun saveAccount(draft: OwnChartAccountDraft)
        fun archiveAccount(id: String, reason: String)
        fun createSettlementAccountMapping(draft: OwnSettlementAccountMappingDraft)
        fun reviewSettlementAccountMapping(id: String, approve: Boolean, reason: String)
        fun retireSettlementAccountMapping(id: String, reason: String)
        fun createPeriod(code: String, name: String, from: String, to: String)
        fun lockPeriod(id: String, reason: String)
        fun requestPeriodReopen(id: String, reason: String)
        fun reviewPeriodReopen(id: String, approve: Boolean, reason: String)
        fun createJournal(draft: OwnJournalDraft)
        fun submitJournal(id: String)
        fun reviewJournal(id: String, approve: Boolean, reason: String)
        fun postJournal(id: String)
        fun reverseJournal(id: String, date: String, reason: String)
        fun openJournal(id: String)
        fun openExpenseSource(expenseId: String)
        fun loadStatements(asOf: String, from: String, to: String)
        fun loadGeneralLedger(accountId: String, from: String, to: String)
        fun back()
    }

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(20), dp(18), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val sourceBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var pendingJournalSource: OwnJournalSourceContext? = null
    private val accountsBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val settlementMappingsBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val periodsBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val journalsBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val detailsBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val statementsBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var accounts: List<OwnChartAccount> = emptyList()
    private var periods: List<OwnAccountingPeriod> = emptyList()

    init {
        isFillViewport = true
        body.addView(label(context.getString(R.string.own_accounting_ui_brand), 11f, MUTED, true))
        body.addView(label(context.getString(R.string.own_accounting_ui_title), 25f, INK, true))
        body.addView(label(context.getString(R.string.own_accounting_ui_subtitle), 13f, MUTED))
        body.addView(status, spaced())
        body.addView(sourceBox, spaced())
        body.addView(button(context.getString(R.string.own_accounting_ui_refresh)) { actions.reload() }, spaced())
        body.addView(label(context.getString(R.string.own_accounting_ui_accounts), 19f, INK, true), spaced())
        body.addView(button(context.getString(R.string.own_accounting_ui_add_account)) { showAccountDialog() }, spaced())
        body.addView(accountsBox, spaced())
        body.addView(label(context.getString(R.string.own_accounting_ui_settlement_mappings), 19f, INK, true), spaced())
        body.addView(label(context.getString(R.string.own_accounting_ui_settlement_mappings_notice), 11f, MUTED), spaced())
        body.addView(button(context.getString(R.string.own_accounting_ui_add_settlement_mapping)) { showSettlementMappingDialog() }, spaced())
        body.addView(settlementMappingsBox, spaced())
        body.addView(label(context.getString(R.string.own_accounting_ui_periods), 19f, INK, true), spaced())
        body.addView(button(context.getString(R.string.own_accounting_ui_add_period)) { showPeriodDialog() }, spaced())
        body.addView(periodsBox, spaced())
        body.addView(label(context.getString(R.string.own_accounting_ui_journals), 19f, INK, true), spaced())
        body.addView(button(context.getString(R.string.own_accounting_ui_add_journal)) { showJournalDialog() }, spaced())
        body.addView(journalsBox, spaced())
        body.addView(label(context.getString(R.string.own_accounting_ui_journal_detail), 19f, INK, true), spaced())
        body.addView(detailsBox, spaced())
        body.addView(label(context.getString(R.string.own_accounting_ui_statements), 19f, INK, true), spaced())
        body.addView(button(context.getString(R.string.own_accounting_ui_load_statements)) { showStatementDateDialog() }, spaced())
        body.addView(statementsBox, spaced())
        body.addView(button(context.getString(R.string.own_accounting_ui_back)) { actions.back() }, spaced())
        addView(body)
    }

    fun render(state: OwnAccountingState) {
        accounts = state.accounts
        periods = state.periods
        pendingJournalSource = state.journalSourceContext
        sourceBox.removeAllViews()
        state.journalSourceContext?.let { source ->
            val sourceCard = card()
            sourceCard.addView(label(context.getString(R.string.own_accounting_ui_source_journal_pending), 14f, INK, true))
            sourceCard.addView(label(source.label, 12f, MUTED))
            sourceCard.addView(label(context.getString(R.string.own_accounting_ui_source_journal_reference, source.sourceType, source.sourceId), 10f, MUTED))
            source.sourceAmount?.let { sourceCard.addView(label(context.getString(R.string.own_accounting_ui_source_journal_amount, it.toPlainString()), 11f, MUTED)) }
            if (source.sourceType in setOf("own_collection_settlement", "own_collection_settlement_reversal")) {
                when (source.settlementMappingResolution) {
                    "matched" -> source.settlementMapping?.let { mapping ->
                        sourceCard.addView(label(context.getString(
                            R.string.own_accounting_ui_source_mapping_matched,
                            settlementTypeLabel(mapping.settlementType), mapping.provider,
                            mapping.version, mapping.effectiveFrom,
                            mapping.effectiveTo.ifBlank { "—" }
                        ), 12f, INK, true), spaced())
                        sourceCard.addView(label(context.getString(
                            R.string.own_accounting_ui_source_mapping_accounts,
                            mapping.settlementAssetAccountCode, mapping.settlementAssetAccountName,
                            mapping.collectionClearingAccountCode, mapping.collectionClearingAccountName,
                            mapping.providerFeeExpenseAccountCode, mapping.providerFeeExpenseAccountName,
                            mapping.varianceGainAccountCode, mapping.varianceGainAccountName,
                            mapping.varianceLossAccountCode, mapping.varianceLossAccountName
                        ), 11f, MUTED))
                    }
                    "loading" -> sourceCard.addView(label(
                        context.getString(R.string.own_accounting_ui_source_mapping_loading),
                        11f, MUTED
                    ), spaced())
                    "source_metadata_missing" -> sourceCard.addView(label(
                        context.getString(R.string.own_accounting_ui_source_mapping_metadata_missing),
                        11f, WARNING
                    ), spaced())
                    "source_not_found" -> sourceCard.addView(label(
                        context.getString(R.string.own_accounting_ui_source_mapping_source_not_found),
                        11f, WARNING
                    ), spaced())
                    "lookup_error" -> sourceCard.addView(label(
                        context.getString(
                            R.string.own_accounting_ui_source_mapping_lookup_error,
                            source.settlementMappingError
                        ), 11f, WARNING
                    ), spaced())
                    else -> sourceCard.addView(label(
                        context.getString(
                            R.string.own_accounting_ui_source_mapping_missing,
                            settlementTypeLabel(source.settlementType), source.provider, source.sourceDate.take(10)
                        ), 11f, WARNING
                    ), spaced())
                }
                sourceCard.addView(label(
                    context.getString(R.string.own_accounting_ui_source_mapping_manual_only),
                    10f, MUTED
                ), spaced())
            }
            sourceCard.addView(button(context.getString(R.string.own_accounting_ui_create_source_journal)) { showJournalDialog(source) }, spaced())
            sourceBox.addView(sourceCard)
        }
        status.text = when {
            state.loading -> context.getString(R.string.own_accounting_ui_loading)
            state.saving -> context.getString(R.string.own_accounting_ui_saving)
            state.error != null -> state.error
            state.notice != null -> state.notice
            else -> context.getString(R.string.own_accounting_ui_no_policy)
        }
        status.setTextColor(if (state.error != null) DANGER else MUTED)
        accountsBox.removeAllViews()
        if (accounts.isEmpty()) accountsBox.addView(label(context.getString(R.string.own_accounting_ui_no_accounts), 12f, MUTED))
        accounts.forEach { account ->
            val card = card()
            card.addView(label("${account.code} • ${account.name}", 14f, INK, true))
            card.addView(label(context.getString(R.string.own_accounting_ui_account_meta, localizedAccountType(account.type), localizedRecordStatus(account.status)) +
                if (account.controlAccount) context.getString(R.string.own_accounting_ui_control_account_suffix) else "", 11f, MUTED))
            if (account.description.isNotBlank()) card.addView(label(account.description, 11f, MUTED))
            if (account.status == "active") {
                card.addView(button(context.getString(R.string.own_accounting_ui_open_ledger)) {
                    showLedgerDateDialog(account)
                }, spaced())
                card.addView(button(context.getString(R.string.own_accounting_ui_archive_account)) {
                    showReasonDialog(context.getString(R.string.own_accounting_ui_archive_title), context.getString(R.string.own_accounting_ui_archive_reason)) { actions.archiveAccount(account.id, it) }
                }, spaced())
            }
            accountsBox.addView(card, spaced())
        }
        settlementMappingsBox.removeAllViews()
        if (state.settlementMappings.isEmpty()) {
            settlementMappingsBox.addView(label(
                context.getString(R.string.own_accounting_ui_no_settlement_mappings), 12f, MUTED
            ))
        }
        state.settlementMappings.forEach { mapping ->
            val card = card()
            card.addView(label(
                context.getString(
                    R.string.own_accounting_ui_settlement_mapping_heading,
                    settlementTypeLabel(mapping.settlementType), mapping.provider, mapping.version
                ), 14f, INK, true
            ))
            card.addView(label(
                context.getString(
                    R.string.own_accounting_ui_settlement_mapping_status,
                    localizedMappingStatus(mapping.status), mapping.effectiveFrom,
                    mapping.effectiveTo.ifBlank { "—" }
                ), 11f, MUTED
            ))
            card.addView(label(
                context.getString(
                    R.string.own_accounting_ui_settlement_mapping_roles,
                    mapping.settlementAssetAccountCode, mapping.settlementAssetAccountName,
                    mapping.collectionClearingAccountCode, mapping.collectionClearingAccountName,
                    mapping.providerFeeExpenseAccountCode, mapping.providerFeeExpenseAccountName,
                    mapping.varianceGainAccountCode, mapping.varianceGainAccountName,
                    mapping.varianceLossAccountCode, mapping.varianceLossAccountName
                ), 11f, MUTED
            ))
            if (mapping.reason.isNotBlank()) card.addView(label(
                context.getString(R.string.own_accounting_ui_settlement_mapping_reason, mapping.reason),
                11f, MUTED
            ))
            mapping.approvalReason.takeIf(String::isNotBlank)?.let {
                card.addView(label(context.getString(R.string.own_accounting_ui_settlement_mapping_approval_reason, it), 11f, MUTED))
            }
            mapping.rejectionReason.takeIf(String::isNotBlank)?.let {
                card.addView(label(context.getString(R.string.own_accounting_ui_settlement_mapping_rejection_reason, it), 11f, MUTED))
            }
            mapping.retirementReason.takeIf(String::isNotBlank)?.let {
                card.addView(label(context.getString(R.string.own_accounting_ui_settlement_mapping_retirement_reason, it), 11f, MUTED))
            }
            if (mapping.events.isNotEmpty()) {
                card.addView(label(context.getString(R.string.own_accounting_ui_settlement_mapping_history), 12f, INK, true), spaced())
                mapping.events.forEach { event ->
                    card.addView(label(
                        "${event.eventType.replace('_', ' ').uppercase()} • ${event.createdAt} • ${event.previousStatus} → ${event.nextStatus}",
                        10f, MUTED
                    ))
                    card.addView(label(context.getString(R.string.own_accounting_ui_settlement_mapping_event_reason, event.reason), 10f, MUTED))
                }
            }
            when (mapping.status) {
                "draft" -> {
                    card.addView(button(context.getString(R.string.own_accounting_ui_settlement_mapping_approve)) {
                        showReasonDialog(
                            context.getString(R.string.own_accounting_ui_settlement_mapping_approve_title),
                            context.getString(R.string.own_accounting_ui_review_reason)
                        ) { actions.reviewSettlementAccountMapping(mapping.id, true, it) }
                    }, spaced())
                    card.addView(button(context.getString(R.string.own_accounting_ui_settlement_mapping_reject)) {
                        showReasonDialog(
                            context.getString(R.string.own_accounting_ui_settlement_mapping_reject_title),
                            context.getString(R.string.own_accounting_ui_review_reason)
                        ) { actions.reviewSettlementAccountMapping(mapping.id, false, it) }
                    }, spaced())
                }
                "approved" -> card.addView(button(context.getString(R.string.own_accounting_ui_settlement_mapping_retire)) {
                    showReasonDialog(
                        context.getString(R.string.own_accounting_ui_settlement_mapping_retire_title),
                        context.getString(R.string.own_accounting_ui_review_reason)
                    ) { actions.retireSettlementAccountMapping(mapping.id, it) }
                }, spaced())
            }
            settlementMappingsBox.addView(card, spaced())
        }

        periodsBox.removeAllViews()
        if (periods.isEmpty()) periodsBox.addView(label(context.getString(R.string.own_accounting_ui_no_periods), 12f, MUTED))
        periods.forEach { period ->
            val card = card()
            card.addView(label("${period.code} • ${period.name}", 14f, INK, true))
            card.addView(label(context.getString(R.string.own_accounting_ui_period_meta, period.startsOn, period.endsOn, localizedPeriodStatus(period.status)), 12f, MUTED))
            if (period.status == "open") card.addView(button(context.getString(R.string.own_accounting_ui_lock_period)) {
                showReasonDialog(context.getString(R.string.own_accounting_ui_lock_period_title), context.getString(R.string.own_accounting_ui_reason_minimum)) {
                    actions.lockPeriod(period.id, it)
                }
            }, spaced()) else card.addView(button(context.getString(R.string.own_accounting_ui_reopen_request)) {
                showReasonDialog(context.getString(R.string.own_accounting_ui_reopen_title), context.getString(R.string.own_accounting_ui_reason_minimum)) {
                    actions.requestPeriodReopen(period.id, it)
                }
            }, spaced())
            periodsBox.addView(card, spaced())
        }
        periodsBox.addView(label(context.getString(R.string.own_accounting_ui_close_readiness), 15f, INK, true), spaced())
        if (state.periodReadiness.isEmpty()) {
            periodsBox.addView(label(context.getString(R.string.own_accounting_ui_close_readiness_unavailable), 11f, MUTED), spaced())
        }
        state.periodReadiness.forEach { readiness ->
            val card = card()
            val blockers = readiness.closeBlockerCount
            card.addView(label(
                context.getString(R.string.own_accounting_ui_readiness_title, readiness.periodCode, readiness.periodName, localizedPeriodStatus(readiness.periodStatus)),
                13f, INK, true
            ))
            card.addView(label(
                context.getString(R.string.own_accounting_ui_lock_blockers, blockers, readiness.submittedJournalCount, readiness.approvedJournalCount),
                12f, if (blockers > 0) DANGER else MUTED
            ))
            card.addView(label(
                context.getString(R.string.own_accounting_ui_journal_counts, readiness.draftJournalCount, readiness.rejectedJournalCount, readiness.postedJournalCount, readiness.reversedJournalCount),
                11f, MUTED
            ))
            card.addView(label(
                context.getString(R.string.own_accounting_ui_source_lineage_counts,
                    readiness.linkedSourceJournalCount, readiness.missingSourceJournalCount, readiness.unresolvedSourceJournalCount),
                11f, if (readiness.missingSourceJournalCount + readiness.unresolvedSourceJournalCount > 0) WARNING else MUTED
            ))
            card.addView(label(
                if (readiness.canLock) context.getString(R.string.own_accounting_ui_lock_ready)
                else context.getString(R.string.own_accounting_ui_lock_blocked),
                11f, MUTED
            ))
            card.addView(label(context.getString(R.string.own_accounting_ui_checked_at, readiness.checkedAt), 10f, MUTED))
            periodsBox.addView(card, spaced())
        }
        state.periodAuditEvents.groupBy { it.periodId }.forEach { (periodId, events) ->
            val card = card()
            val period = periods.firstOrNull { it.id == periodId }
            card.addView(label(
                context.getString(R.string.own_accounting_ui_period_audit_title, period?.code ?: events.firstOrNull()?.periodCode.orEmpty(), period?.name ?: events.firstOrNull()?.periodName.orEmpty()),
                13f, INK, true
            ))
            events.forEach { event ->
                val transition = listOf(event.previousStatus, event.newStatus).filter { it.isNotBlank() }.joinToString(" → ")
                card.addView(label(
                    "${event.eventType.replace('_', ' ').uppercase()} • ${event.occurredAt} • $transition",
                    11f, MUTED, true
                ))
                if (event.reason.isNotBlank()) card.addView(label(context.getString(R.string.own_accounting_ui_reason_format, event.reason), 11f, MUTED))
                if (event.actorId.isNotBlank()) card.addView(label(context.getString(R.string.own_accounting_ui_actor_format, event.actorId), 10f, MUTED))
            }
            periodsBox.addView(card, spaced())
        }
        if (state.periodAuditEvents.isEmpty()) {
            periodsBox.addView(label(context.getString(R.string.own_accounting_ui_no_period_events), 11f, MUTED), spaced())
        }

        state.reopenRequests.filter { it.status == "submitted" }.forEach { request ->
            val card = card()
            card.addView(label(context.getString(R.string.own_accounting_ui_reopen_request_format, request.periodCode, request.periodName), 14f, INK, true))
            card.addView(label(request.reason, 12f, MUTED))
            card.addView(button(context.getString(R.string.own_accounting_ui_reopen_approve)) {
                showReasonDialog(context.getString(R.string.own_accounting_ui_approve_reopen_title), context.getString(R.string.own_accounting_ui_review_reason)) {
                    actions.reviewPeriodReopen(request.id, true, it)
                }
            }, spaced())
            card.addView(button(context.getString(R.string.own_accounting_ui_reopen_reject)) {
                showReasonDialog(context.getString(R.string.own_accounting_ui_reject_reopen_title), context.getString(R.string.own_accounting_ui_review_reason)) {
                    actions.reviewPeriodReopen(request.id, false, it)
                }
            }, spaced())
            periodsBox.addView(card, spaced())
        }
        journalsBox.removeAllViews()
        if (state.journals.isEmpty()) journalsBox.addView(label(context.getString(R.string.own_accounting_ui_no_journals), 12f, MUTED))
        state.journals.forEach { journal ->
            val card = card()
            card.addView(label(context.getString(R.string.own_accounting_ui_journal_heading, journal.number, localizedJournalStatus(journal.status)), 14f, INK, true))
            card.addView(label(context.getString(R.string.own_accounting_ui_journal_date_description, journal.date, journal.description), 12f, MUTED))
            card.addView(label("Debit ৳ ${journal.debit.toPlainString()} • Credit ৳ ${journal.credit.toPlainString()}", 12f, MUTED))
            card.addView(button(context.getString(R.string.own_accounting_ui_journal_detail_action)) { actions.openJournal(journal.id) }, spaced())
            when (journal.status) {
                "draft" -> card.addView(button(context.getString(R.string.own_accounting_ui_submit_approval)) { actions.submitJournal(journal.id) }, spaced())
                "submitted" -> {
                    card.addView(button(context.getString(R.string.own_accounting_ui_approve)) { showReasonDialog("Journal approve", "Review reason") { actions.reviewJournal(journal.id, true, it) } }, spaced())
                    card.addView(button(context.getString(R.string.own_accounting_ui_reject)) { showReasonDialog("Journal reject", "Review reason") { actions.reviewJournal(journal.id, false, it) } }, spaced())
                }
                "approved" -> card.addView(button(context.getString(R.string.own_accounting_ui_post_journal)) { actions.postJournal(journal.id) }, spaced())
                "posted" -> card.addView(button(context.getString(R.string.own_accounting_ui_create_reversal)) {
                    showReversalDialog(journal)
                }, spaced())
            }
            journalsBox.addView(card, spaced())
        }
        detailsBox.removeAllViews()
        if (state.journalDetailLoading) {
            detailsBox.addView(label(context.getString(R.string.own_accounting_journal_audit_loading), 12f, MUTED), spaced())
        }
        state.journalDetailError?.let { detailError ->
            detailsBox.addView(label(detailError, 12f, DANGER), spaced())
        }
        state.journalDetail?.let { journal ->
            val card = card()
            card.addView(label("${journal.number} • ${journal.status.uppercase()}", 15f, INK, true))
            card.addView(label("${journal.date} • ${journal.description}", 12f, MUTED))
            card.addView(label(
                "Period: ${journal.periodId} • Debit ৳ ${journal.debit.toPlainString()} • Credit ৳ ${journal.credit.toPlainString()}",
                11f, MUTED
            ), spaced())
            val source = journal.sourceReference
            card.addView(label(context.getString(R.string.own_accounting_journal_source_heading), 14f, INK, true), spaced())
            val sourceStatusText = when (source.status) {
                "linked" -> context.getString(R.string.own_accounting_journal_source_linked)
                "not_provided" -> context.getString(R.string.own_accounting_journal_source_not_provided)
                "missing_record" -> context.getString(R.string.own_accounting_journal_source_missing_record)
                "unresolved" -> context.getString(R.string.own_accounting_journal_source_unresolved)
                else -> context.getString(R.string.own_accounting_journal_source_missing_record)
            }
            val sourceStatusColor = when (source.status) {
                "linked", "not_provided" -> MUTED
                else -> DANGER
            }
            card.addView(label(sourceStatusText, 11f, sourceStatusColor))
            if (source.sourceType.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_type, source.sourceType), 11f, MUTED))
            }
            if (source.sourceId.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_id, source.sourceId), 10f, MUTED))
            }
            if (source.label.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_record, source.label), 12f, INK, true))
            }
            if (source.recordStatus.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_record_status, source.recordStatus), 11f, MUTED))
            }
            source.amount?.let {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_amount, it.toPlainString()), 11f, MUTED))
            }
            source.refundedAmount?.let {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_refunded_amount, it.toPlainString()), 11f, MUTED))
            }
            source.effectiveAmount?.let {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_effective_amount, it.toPlainString()), 11f, INK, true))
            }
            if (source.relatedReturnId.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_return_id, source.relatedReturnId), 11f, MUTED))
            }
            if (source.relatedCollectionId.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_collection_id, source.relatedCollectionId), 11f, MUTED))
            }
            if (source.sourceReason.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_reason, source.sourceReason), 11f, MUTED))
            }
            if (source.relatedPayableId.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_payable_id, source.relatedPayableId), 11f, MUTED))
            }
            if (source.paymentChannel.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_payment_channel, source.paymentChannel), 11f, MUTED))
            }
            if (source.externalReference.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_external_reference, source.externalReference), 11f, MUTED))
            }
            if (source.sourceRequestId.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_request_id, source.sourceRequestId), 10f, MUTED))
            }
            if (source.sourceProvider.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_provider, source.sourceProvider), 11f, MUTED))
            }
            if (source.sourceTrackingReference.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_tracking_reference, source.sourceTrackingReference), 11f, MUTED))
            }
            if (source.sourceActorId.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_actor, source.sourceActorId), 10f, MUTED))
            }
            if (source.sourceDate.isNotBlank()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_source_date, source.sourceDate), 11f, MUTED))
            }
            if (source.status == "linked" && source.sourceType == "own_expense" && source.recordId.isNotBlank()) {
                card.addView(button(context.getString(R.string.own_accounting_journal_open_expense)) {
                    actions.openExpenseSource(source.recordId)
                }, spaced())
            }
            if (journal.relatedJournals.isNotEmpty()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_related_heading), 14f, INK, true), spaced())
                journal.relatedJournals.forEach { related ->
                    val relationLabel = if (related.relationship == "original") {
                        context.getString(R.string.own_accounting_journal_related_original)
                    } else {
                        context.getString(R.string.own_accounting_journal_related_reversal)
                    }
                    card.addView(label(
                        context.getString(R.string.own_accounting_ui_related_journal_format, relationLabel, related.number, related.date, localizedJournalStatus(related.status)),
                        11f, MUTED
                    ))
                    card.addView(button(context.getString(R.string.own_accounting_journal_open_related)) {
                        actions.openJournal(related.id)
                    }, spaced())
                }
            }
            journal.lines.forEach { line ->
                card.addView(label(
                    "${line.lineNumber}. ${line.accountCode} ${line.accountName} • Dr ${line.debit.toPlainString()} • Cr ${line.credit.toPlainString()}",
                    12f, MUTED
                ))
                if (line.description.isNotBlank()) {
                    card.addView(label(line.description, 11f, MUTED))
                }
            }
            card.addView(label(context.getString(R.string.own_accounting_journal_audit_heading), 14f, INK, true), spaced())
            if (journal.events.isEmpty()) {
                card.addView(label(context.getString(R.string.own_accounting_journal_audit_empty), 11f, MUTED))
            } else {
                journal.events.forEach { event ->
                    val eventLabel = when (event.eventType.lowercase()) {
                        "created" -> context.getString(R.string.own_accounting_journal_event_created)
                        "submitted" -> context.getString(R.string.own_accounting_journal_event_submitted)
                        "approved" -> context.getString(R.string.own_accounting_journal_event_approved)
                        "rejected" -> context.getString(R.string.own_accounting_journal_event_rejected)
                        "posted" -> context.getString(R.string.own_accounting_journal_event_posted)
                        "reversed" -> context.getString(R.string.own_accounting_journal_event_reversed)
                        "source_linked" -> context.getString(R.string.own_accounting_journal_event_source_linked)
                        else -> context.getString(R.string.own_accounting_journal_event_unknown, event.eventType)
                    }
                    val eventCard = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), dp(9), dp(12), dp(9))
                        setBackgroundColor(Color.WHITE)
                    }
                    eventCard.addView(label(eventLabel, 12f, INK, true))
                    if (event.occurredAt.isNotBlank()) {
                        eventCard.addView(label(event.occurredAt, 10f, MUTED))
                    }
                    if (event.actorId.isNotBlank()) {
                        eventCard.addView(label(
                            context.getString(R.string.own_accounting_journal_audit_actor, event.actorId),
                            10f, MUTED
                        ))
                    }
                    if (event.reason.isNotBlank()) {
                        eventCard.addView(label(
                            context.getString(R.string.own_accounting_journal_audit_reason, event.reason),
                            11f, MUTED
                        ))
                    }
                    if (event.relatedJournalId.isNotBlank()) {
                        eventCard.addView(button(context.getString(
                            R.string.own_accounting_journal_event_related,
                            event.relatedJournalNumber.ifBlank { event.relatedJournalId }
                        )) {
                            actions.openJournal(event.relatedJournalId)
                        }, spaced())
                    }
                    card.addView(eventCard, spaced())
                }
            }
            detailsBox.addView(card, spaced())
        }
        statementsBox.removeAllViews()
        state.trialBalance.forEach { line ->
            statementsBox.addView(label(
                context.getString(R.string.own_accounting_ui_trial_balance_format, line.accountCode, line.accountName, line.debitTotal, line.creditTotal, line.balance),
                12f, MUTED
            ), spaced())
        }
        state.profitLoss?.let {
            statementsBox.addView(label(context.getString(R.string.own_accounting_ui_profit_loss_format, it.fromDate, it.toDate, it.revenue, it.expenses, it.netResult), 13f, INK, true), spaced())
        }
        state.balanceSheet?.let {
            statementsBox.addView(label(context.getString(R.string.own_accounting_ui_balance_sheet_format, it.asOf, it.assets, it.liabilities, it.equity), 13f, INK, true), spaced())
        }
        state.generalLedger.forEach {
            statementsBox.addView(label(
                context.getString(R.string.own_accounting_ui_ledger_row_format, it.journalDate, it.journalNumber, it.debit, it.credit, it.runningBalance),
                11f, MUTED
            ), spaced())
        }
    }

    private fun showSettlementMappingDialog() {
        val activeAccounts = accounts.filter { it.status == "active" }
        if (activeAccounts.isEmpty()) {
            AlertDialog.Builder(context)
                .setTitle(context.getString(R.string.own_accounting_ui_settlement_mapping_no_accounts_title))
                .setMessage(context.getString(R.string.own_accounting_ui_settlement_mapping_no_accounts_notice))
                .setPositiveButton(context.getString(R.string.own_accounting_ui_close), null)
                .show()
            return
        }
        val accountLabels = activeAccounts.map { "${it.code} • ${it.name} (${localizedAccountType(it.type)})" }
        val settlementTypes = listOf("cod_courier", "bank", "mobile_wallet")
        val settlementType = spinner(settlementTypes.map(::settlementTypeLabel))
        val provider = input(context.getString(R.string.own_accounting_ui_settlement_mapping_provider))
        val settlementAsset = spinner(accountLabels)
        val collectionClearing = spinner(accountLabels)
        val feeExpense = spinner(accountLabels)
        val varianceGain = spinner(accountLabels)
        val varianceLoss = spinner(accountLabels)
        val effectiveFrom = input(context.getString(R.string.own_accounting_ui_settlement_mapping_effective_from))
        val effectiveTo = input(context.getString(R.string.own_accounting_ui_settlement_mapping_effective_to))
        val reason = input(context.getString(R.string.own_accounting_ui_settlement_mapping_reason_input))
        val fields = listOf<android.view.View>(
            label(context.getString(R.string.own_accounting_ui_settlement_mapping_type), 12f, INK, true),
            settlementType,
            provider,
            label(context.getString(R.string.own_accounting_ui_settlement_mapping_asset_account), 12f, INK, true),
            settlementAsset,
            label(context.getString(R.string.own_accounting_ui_settlement_mapping_clearing_account), 12f, INK, true),
            collectionClearing,
            label(context.getString(R.string.own_accounting_ui_settlement_mapping_fee_account), 12f, INK, true),
            feeExpense,
            label(context.getString(R.string.own_accounting_ui_settlement_mapping_variance_gain_account), 12f, INK, true),
            varianceGain,
            label(context.getString(R.string.own_accounting_ui_settlement_mapping_variance_loss_account), 12f, INK, true),
            varianceLoss,
            effectiveFrom,
            effectiveTo,
            reason
        )
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_accounting_ui_settlement_mapping_create_title))
            .setMessage(context.getString(R.string.own_accounting_ui_settlement_mapping_create_notice))
            .setView(form(fields))
            .setNegativeButton(context.getString(R.string.own_accounting_ui_close), null)
            .setPositiveButton(context.getString(R.string.own_accounting_ui_settlement_mapping_create)) { _, _ ->
                actions.createSettlementAccountMapping(OwnSettlementAccountMappingDraft(
                    settlementType = settlementTypes.getOrNull(settlementType.selectedItemPosition).orEmpty(),
                    provider = provider.text.toString().trim(),
                    settlementAssetAccountId = activeAccounts.getOrNull(settlementAsset.selectedItemPosition)?.id.orEmpty(),
                    collectionClearingAccountId = activeAccounts.getOrNull(collectionClearing.selectedItemPosition)?.id.orEmpty(),
                    providerFeeExpenseAccountId = activeAccounts.getOrNull(feeExpense.selectedItemPosition)?.id.orEmpty(),
                    varianceGainAccountId = activeAccounts.getOrNull(varianceGain.selectedItemPosition)?.id.orEmpty(),
                    varianceLossAccountId = activeAccounts.getOrNull(varianceLoss.selectedItemPosition)?.id.orEmpty(),
                    effectiveFrom = effectiveFrom.text.toString().trim(),
                    effectiveTo = effectiveTo.text.toString().trim().takeIf(String::isNotBlank),
                    reason = reason.text.toString().trim()
                ))
            }
            .show()
    }

    private fun settlementTypeLabel(type: String): String = when (type) {
        "cod_courier" -> context.getString(R.string.own_accounting_ui_settlement_type_cod_courier)
        "bank" -> context.getString(R.string.own_accounting_ui_settlement_type_bank)
        "mobile_wallet" -> context.getString(R.string.own_accounting_ui_settlement_type_mobile_wallet)
        else -> type
    }

    private fun localizedMappingStatus(status: String): String = when (status) {
        "draft" -> context.getString(R.string.own_accounting_ui_mapping_status_draft)
        "approved" -> context.getString(R.string.own_accounting_ui_mapping_status_approved)
        "rejected" -> context.getString(R.string.own_accounting_ui_mapping_status_rejected)
        "retired" -> context.getString(R.string.own_accounting_ui_mapping_status_retired)
        else -> status
    }

    private fun showAccountDialog() {
        val code = input(context.getString(R.string.own_accounting_ui_account_code))
        val name = input(context.getString(R.string.own_accounting_ui_account_name))
        val types = listOf("asset", "liability", "equity", "revenue", "expense")
        val type = spinner(types)
        val parentNames = listOf(context.getString(R.string.own_accounting_ui_no_parent)) + accounts.filter { it.status == "active" }.map { context.getString(R.string.own_accounting_ui_account_option, it.code, it.name) }
        val parent = spinner(parentNames)
        val control = android.widget.CheckBox(context).apply { text = context.getString(R.string.own_accounting_ui_control_account) }
        val description = input(context.getString(R.string.own_accounting_ui_description))
        val form = form(listOf(code, name, label(context.getString(R.string.own_accounting_ui_account_type), 12f, MUTED), type, label(context.getString(R.string.own_accounting_ui_parent_account), 12f, MUTED), parent, control, description))
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_accounting_ui_accounts))
            .setView(form).setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_accounting_ui_save_account)) { _, _ ->
                val parentAccount = accounts.filter { it.status == "active" }.getOrNull(parent.selectedItemPosition - 1)
                actions.saveAccount(OwnChartAccountDraft(
                    code = code.text.toString(), name = name.text.toString(),
                    type = types[type.selectedItemPosition], parentId = parentAccount?.id,
                    controlAccount = control.isChecked, description = description.text.toString()
                ))
            }.show()
    }

    private fun showPeriodDialog() {
        val code = input(context.getString(R.string.own_accounting_ui_period_code))
        val name = input(context.getString(R.string.own_accounting_ui_period_name))
        val from = input(context.getString(R.string.own_accounting_ui_start_date))
        val to = input(context.getString(R.string.own_accounting_ui_end_date))
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_accounting_ui_create_period_title))
            .setView(form(listOf(code, name, from, to))).setNegativeButton("Cancel", null)
            .setPositiveButton(context.getString(R.string.own_accounting_ui_create)) { _, _ ->
                actions.createPeriod(code.text.toString(), name.text.toString(), from.text.toString(), to.text.toString())
            }.show()
    }

    private data class JournalLineEditor(
        val account: Spinner,
        val debit: EditText,
        val credit: EditText,
        val description: EditText
    )

    private fun showJournalDialog(source: OwnJournalSourceContext? = pendingJournalSource) {
        val activeAccounts = accounts.filter { it.status == "active" }
        val openPeriods = periods.filter { it.status == "open" }
        if (activeAccounts.isEmpty() || openPeriods.isEmpty()) {
            status.text = context.getString(R.string.own_accounting_ui_journal_prerequisites)
            return
        }
        val period = spinner(openPeriods.map {
            context.getString(R.string.own_accounting_ui_period_date_option, it.code, it.startsOn, it.endsOn)
        })
        val date = input(context.getString(R.string.own_accounting_ui_journal_date)).apply {
            if (source?.sourceDate?.isNotBlank() == true) setText(source.sourceDate.take(10))
        }
        val description = input(context.getString(R.string.own_accounting_ui_journal_description)).apply {
            if (source != null) setText(context.getString(R.string.own_accounting_ui_source_journal_description, source.label))
        }
        val linePanel = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val mapping = source?.settlementMapping
        val mappingRoleOptions = mapping?.let {
            listOf(
                Triple(context.getString(R.string.own_accounting_ui_mapping_role_settlement_asset), it.settlementAssetAccountId, it.settlementAssetAccountCode),
                Triple(context.getString(R.string.own_accounting_ui_mapping_role_collection_clearing), it.collectionClearingAccountId, it.collectionClearingAccountCode),
                Triple(context.getString(R.string.own_accounting_ui_mapping_role_provider_fee), it.providerFeeExpenseAccountId, it.providerFeeExpenseAccountCode),
                Triple(context.getString(R.string.own_accounting_ui_mapping_role_variance_gain), it.varianceGainAccountId, it.varianceGainAccountCode),
                Triple(context.getString(R.string.own_accounting_ui_mapping_role_variance_loss), it.varianceLossAccountId, it.varianceLossAccountCode)
            )
        }.orEmpty()
        val editors = mutableListOf<JournalLineEditor>()
        fun addLine() {
            val account = spinner(activeAccounts.map { "${it.code} • ${it.name}" })
            val debit = input(context.getString(R.string.own_accounting_ui_line_debit), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
            val credit = input(context.getString(R.string.own_accounting_ui_line_credit), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
            val note = input(context.getString(R.string.own_accounting_ui_line_description))
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            row.addView(label(context.getString(R.string.own_accounting_ui_journal_line_account), 11f, MUTED), spaced())
            row.addView(account, spaced())
            if (mappingRoleOptions.isNotEmpty()) {
                row.addView(label(context.getString(R.string.own_accounting_ui_journal_mapping_role), 10f, MUTED), spaced())
                val role = spinner(mappingRoleOptions.map { "${it.first} • ${it.third}" })
                row.addView(role, spaced())
                row.addView(button(context.getString(R.string.own_accounting_ui_apply_mapping_role_account)) {
                    val selectedRole = mappingRoleOptions.getOrNull(role.selectedItemPosition)
                    val accountIndex = selectedRole?.let { target -> activeAccounts.indexOfFirst { it.id == target.second } } ?: -1
                    if (accountIndex >= 0) {
                        account.setSelection(accountIndex)
                    } else {
                        status.text = context.getString(R.string.own_accounting_ui_mapping_role_account_unavailable)
                    }
                }, spaced())
                row.addView(label(context.getString(R.string.own_accounting_ui_mapping_role_account_only_notice), 9f, MUTED), spaced())
            }
            row.addView(debit, spaced())
            row.addView(credit, spaced())
            row.addView(note, spaced())
            linePanel.addView(row, spaced())
            editors.add(JournalLineEditor(account, debit, credit, note))
        }
        addLine()
        addLine()
        val addLineButton = button(context.getString(R.string.own_accounting_ui_add_journal_line)) {
            if (editors.size < 100) addLine()
        }
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(label(context.getString(R.string.own_accounting_ui_period_label), 12f, MUTED), spaced())
            addView(period, spaced())
            addView(date, spaced())
            addView(description, spaced())
            if (source != null) {
                addView(label(
                    context.getString(R.string.own_accounting_ui_source_journal_context, source.sourceType, source.sourceId),
                    10f, MUTED
                ), spaced())
                source.sourceAmount?.let {
                    addView(label(context.getString(R.string.own_accounting_ui_source_journal_amount, it.toPlainString()), 11f, MUTED), spaced())
                }
                addView(label(context.getString(R.string.own_accounting_ui_source_journal_manual_mapping), 11f, WARNING), spaced())
            }
            addView(linePanel, spaced())
            addView(addLineButton, spaced())
        }
        val scroll = ScrollView(context).apply { addView(fields) }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_accounting_ui_create_journal_title))
            .setMessage(context.getString(R.string.own_accounting_ui_balanced_journal_message))
            .setView(scroll)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_accounting_ui_create_draft), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val periodValue = openPeriods.getOrNull(period.selectedItemPosition)
                val lines = mutableListOf<OwnJournalLineDraft>()
                var invalid = false
                editors.forEach { editor ->
                    val debitRaw = editor.debit.text.toString().trim()
                    val creditRaw = editor.credit.text.toString().trim()
                    val debitValue = if (debitRaw.isBlank()) BigDecimal.ZERO else debitRaw.toBigDecimalOrNull()
                    val creditValue = if (creditRaw.isBlank()) BigDecimal.ZERO else creditRaw.toBigDecimalOrNull()
                    if (debitValue == null || creditValue == null) {
                        if (debitValue == null) editor.debit.error = context.getString(R.string.own_accounting_ui_invalid_amount)
                        if (creditValue == null) editor.credit.error = context.getString(R.string.own_accounting_ui_invalid_amount)
                        invalid = true
                    } else if (debitValue > BigDecimal.ZERO || creditValue > BigDecimal.ZERO) {
                        val account = activeAccounts.getOrNull(editor.account.selectedItemPosition)
                        if (account == null) invalid = true
                        else lines.add(OwnJournalLineDraft(
                            accountId = account.id,
                            debit = debitValue,
                            credit = creditValue,
                            description = editor.description.text.toString()
                        ))
                    }
                }
                if (periodValue == null || date.text.toString().isBlank() || description.text.toString().isBlank() ||
                    lines.size < 2 || invalid
                ) {
                    status.text = context.getString(R.string.own_accounting_ui_journal_lines_validation)
                } else {
                    actions.createJournal(OwnJournalDraft(
                        periodId = periodValue.id,
                        journalDate = date.text.toString(),
                        description = description.text.toString(),
                        lines = lines,
                        sourceType = source?.sourceType.orEmpty(),
                        sourceId = source?.sourceId.orEmpty()
                    ))
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun showReversalDialog(journal: OwnJournalSummary) {
        val date = input(context.getString(R.string.own_accounting_ui_reversal_date))
        val reason = input(context.getString(R.string.own_accounting_ui_reversal_reason))
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_accounting_ui_reverse_journal_title, journal.number))
            .setMessage(context.getString(R.string.own_accounting_ui_reverse_journal_message))
            .setView(form(listOf(date, reason))).setNegativeButton("Cancel", null)
            .setPositiveButton(context.getString(R.string.own_accounting_ui_create_reversal_draft)) { _, _ ->
                actions.reverseJournal(journal.id, date.text.toString(), reason.text.toString())
            }.show()
    }

    private fun showStatementDateDialog() {
        val asOf = input("As-of date YYYY-MM-DD")
        val from = input("P&L start date YYYY-MM-DD")
        val to = input("P&L end date YYYY-MM-DD")
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_accounting_ui_load_statements_title))
            .setView(form(listOf(asOf, from, to))).setNegativeButton("Cancel", null)
            .setPositiveButton(context.getString(R.string.own_accounting_ui_load)) { _, _ ->
                actions.loadStatements(asOf.text.toString(), from.text.toString(), to.text.toString())
            }.show()
    }

    private fun showLedgerDateDialog(account: OwnChartAccount) {
        val from = input(context.getString(R.string.own_accounting_ui_from_date))
        val to = input(context.getString(R.string.own_accounting_ui_to_date))
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_accounting_ui_ledger_title, account.code))
            .setView(form(listOf(from, to))).setNegativeButton("Cancel", null)
            .setPositiveButton("Load") { _, _ ->
                actions.loadGeneralLedger(account.id, from.text.toString(), to.text.toString())
            }.show()
    }

    private fun showReasonDialog(title: String, hint: String, submit: (String) -> Unit) {
        val reason = input(hint)
        AlertDialog.Builder(context).setTitle(title).setView(reason)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(context.getString(R.string.own_accounting_ui_submit)) { _, _ -> submit(reason.text.toString()) }.show()
    }

    private fun spinner(values: List<String>) = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, values)
    }

    private fun input(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT) =
        EditText(context).apply { hint = hintText; inputType = type; setSingleLine(true); textSize = 14f }

    private fun form(views: List<android.view.View>) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(4))
        views.forEach { addView(it, spaced()) }
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE); cornerRadius = dp(14).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
    }

    private fun button(textValue: String, action: () -> Unit) = Button(context).apply {
        text = textValue; isAllCaps = false; setOnClickListener { action() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }

    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private companion object {
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val DANGER = AdminDesignTokens.Status.error
    }
}
