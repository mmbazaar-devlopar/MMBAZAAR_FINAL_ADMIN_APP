package com.mmbazaar.admin.feature.ownbusiness.finance.accounting.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/** Own Business accounting adapter. All ledger writes are server-side authenticated RPCs. */
class SupabaseOwnAccountingRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnAccountingRepository {

    override suspend fun fetchAccounts(): List<OwnChartAccount> {
        val rows = JSONArray(callJson("/rest/v1/rpc/admin_get_own_chart_accounts", JSONObject()))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnChartAccount(
                    id, row.optString("account_code"), row.optString("account_name"),
                    row.optString("account_type"), row.optString("parent_account_id").takeIf(String::isNotBlank),
                    row.optBoolean("is_control_account"), row.optString("status"), row.optString("description")
                ))
            }
        }
    }

    override suspend fun saveAccount(account: OwnChartAccountDraft): String = scalar(
        "/rest/v1/rpc/admin_save_own_chart_account",
        JSONObject().put("p_account_id", account.id).put("p_account_code", account.code.trim())
            .put("p_account_name", account.name.trim()).put("p_account_type", account.type)
            .put("p_parent_account_id", account.parentId).put("p_is_control_account", account.controlAccount)
            .put("p_description", account.description.trim())
    )

    override suspend fun archiveAccount(accountId: String, reason: String) {
        callJson("/rest/v1/rpc/admin_archive_own_chart_account",
            JSONObject().put("p_account_id", accountId).put("p_reason", reason.trim()))
    }

    override suspend fun fetchPeriods(): List<OwnAccountingPeriod> {
        val rows = JSONArray(callJson("/rest/v1/rpc/admin_get_own_accounting_periods", JSONObject()))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnAccountingPeriod(
                    id, row.optString("period_code"), row.optString("period_name"),
                    row.optString("starts_on"), row.optString("ends_on"), row.optString("status"),
                    row.optString("lock_reason")
                ))
            }
        }
    }

    override suspend fun fetchPeriodCloseReadiness(): List<OwnAccountingPeriodReadiness> {
        val rows = JSONArray(callJson("/rest/v1/rpc/admin_get_own_accounting_period_close_readiness", JSONObject()))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("period_id").trim()
                if (id.isBlank()) continue
                add(OwnAccountingPeriodReadiness(
                    periodId = id,
                    periodCode = row.optString("period_code"),
                    periodName = row.optString("period_name"),
                    startsOn = row.optString("starts_on"),
                    endsOn = row.optString("ends_on"),
                    periodStatus = row.optString("period_status"),
                    draftJournalCount = row.optInt("draft_journal_count"),
                    submittedJournalCount = row.optInt("submitted_journal_count"),
                    approvedJournalCount = row.optInt("approved_journal_count"),
                    rejectedJournalCount = row.optInt("rejected_journal_count"),
                    postedJournalCount = row.optInt("posted_journal_count"),
                    reversedJournalCount = row.optInt("reversed_journal_count"),
                    linkedSourceJournalCount = row.optInt("linked_source_journal_count"),
                    missingSourceJournalCount = row.optInt("missing_source_journal_count"),
                    unresolvedSourceJournalCount = row.optInt("unresolved_source_journal_count"),
                    closeBlockerCount = row.optInt("close_blocker_count"),
                    canLock = row.optBoolean("can_lock"),
                    checkedAt = row.optString("checked_at")
                ))
            }
        }
    }

    override suspend fun fetchPeriodAuditEvents(limit: Int): List<OwnAccountingPeriodAuditEvent> {
        require(limit in 1..500)
        val rows = JSONArray(callJson("/rest/v1/rpc/admin_get_own_accounting_period_audit", JSONObject().put("p_limit", limit)))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("id").trim()
                val periodId = row.optString("period_id").trim()
                if (id.isBlank() || periodId.isBlank()) continue
                add(OwnAccountingPeriodAuditEvent(
                    id = id,
                    periodId = periodId,
                    periodCode = row.optString("period_code"),
                    periodName = row.optString("period_name"),
                    eventType = row.optString("event_type"),
                    actorId = row.optString("actor_id"),
                    sourceTable = row.optString("source_table"),
                    sourceRecordId = row.optString("source_record_id"),
                    previousStatus = row.optString("previous_status"),
                    newStatus = row.optString("new_status"),
                    reason = row.optString("reason"),
                    occurredAt = row.optString("occurred_at")
                ))
            }
        }
    }

    override suspend fun fetchPeriodReopenRequests(): List<OwnPeriodReopenRequest> {
        val rows = JSONArray(callJson("/rest/v1/rpc/admin_get_own_accounting_period_reopen_requests", JSONObject()))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnPeriodReopenRequest(
                    id, row.optString("period_id"), row.optString("period_code"),
                    row.optString("period_name"), row.optString("status"),
                    row.optString("reason"), row.optString("requested_by"), row.optString("created_at")
                ))
            }
        }
    }

    override suspend fun createPeriod(code: String, name: String, startsOn: String, endsOn: String): String =
        scalar("/rest/v1/rpc/admin_create_own_accounting_period", JSONObject()
            .put("p_period_code", code.trim()).put("p_period_name", name.trim())
            .put("p_starts_on", startsOn).put("p_ends_on", endsOn))

    override suspend fun setPeriodLocked(periodId: String, locked: Boolean, reason: String) {
        callJson("/rest/v1/rpc/admin_set_own_accounting_period_lock", JSONObject()
            .put("p_period_id", periodId).put("p_locked", locked).put("p_reason", reason.trim()))
    }

    override suspend fun requestPeriodReopen(periodId: String, reason: String): String =
        scalar("/rest/v1/rpc/admin_request_own_accounting_period_reopen", JSONObject()
            .put("p_period_id", periodId).put("p_reason", reason.trim()))

    override suspend fun reviewPeriodReopen(requestId: String, approve: Boolean, reason: String) {
        callJson("/rest/v1/rpc/admin_review_own_accounting_period_reopen", JSONObject()
            .put("p_request_id", requestId).put("p_decision", if (approve) "approved" else "rejected")
            .put("p_reason", reason.trim()))
    }

    override suspend fun fetchJournals(status: String, offset: Int, limit: Int): List<OwnJournalSummary> {
        require(status in setOf("all", "draft", "submitted", "approved", "rejected", "posted", "reversed"))
        require(offset >= 0 && limit in 1..100)
        val payload = JSONObject(callJson("/rest/v1/rpc/admin_get_own_journal_entries", JSONObject()
            .put("p_status", status).put("p_offset", offset).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnJournalSummary(
                    id, row.optString("journal_no"), row.optString("journal_date"),
                    row.optString("description"), row.optString("status"),
                    decimal(row, "total_debit"), decimal(row, "total_credit"), row.optString("created_by")
                ))
            }
        }
    }

    override suspend fun fetchJournalDetail(id: String): OwnJournalDetail {
        val row = JSONObject(callJson("/rest/v1/rpc/admin_get_own_journal_detail",
            JSONObject().put("p_journal_entry_id", id)))
        val rows = row.optJSONArray("lines") ?: JSONArray()
        val lines = buildList {
            for (i in 0 until rows.length()) {
                val item = rows.optJSONObject(i) ?: continue
                add(OwnJournalLine(
                    item.optInt("line_number"), item.optString("account_id"), item.optString("account_code"),
                    item.optString("account_name"), item.optString("description"),
                    decimal(item, "debit"), decimal(item, "credit"), item.optString("cost_center")
                ))
            }
        }
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventRows.length()) {
                val item = eventRows.optJSONObject(i) ?: continue
                val eventId = item.optString("id").trim()
                val eventType = item.optString("event_type").trim()
                if (eventId.isBlank() || eventType.isBlank()) continue
                add(OwnJournalEvent(
                    id = eventId,
                    eventType = eventType,
                    actorId = if (item.isNull("actor_id")) "" else item.optString("actor_id").trim(),
                    reason = item.optString("reason").trim(),
                    occurredAt = item.optString("created_at").trim(),
                    relatedJournalId = if (item.isNull("related_journal_id")) "" else item.optString("related_journal_id").trim(),
                    relatedJournalNumber = if (item.isNull("related_journal_no")) "" else item.optString("related_journal_no").trim()
                ))
            }
        }
        val sourceRow = row.optJSONObject("source_reference") ?: JSONObject()
        val sourceReference = OwnJournalSourceReference(
            status = sourceRow.optString("status", "missing"),
            sourceType = sourceRow.optString("source_type"),
            sourceId = sourceRow.optString("source_id"),
            recordId = sourceRow.optString("record_id"),
            label = sourceRow.optString("label"),
            recordStatus = sourceRow.optString("record_status"),
            amount = if (sourceRow.isNull("amount") || !sourceRow.has("amount")) null
                else sourceRow.optString("amount").toBigDecimalOrNull(),
            sourceDate = sourceRow.optString("source_date"),
            linkedJournalId = sourceRow.optString("linked_journal_id"),
            refundedAmount = if (sourceRow.isNull("refunded_amount") || !sourceRow.has("refunded_amount")) null
                else sourceRow.optString("refunded_amount").toBigDecimalOrNull(),
            effectiveAmount = if (sourceRow.isNull("effective_amount") || !sourceRow.has("effective_amount")) null
                else sourceRow.optString("effective_amount").toBigDecimalOrNull(),
            sourceReason = sourceRow.optString("reason"),
            relatedReturnId = sourceRow.optString("return_id"),
            relatedCollectionId = sourceRow.optString("collection_id"),
            relatedPayableId = sourceRow.optString("payable_id"),
            sourceRequestId = sourceRow.optString("request_id"),
            paymentChannel = sourceRow.optString("payment_channel"),
            externalReference = sourceRow.optString("external_reference"),
            sourceProvider = sourceRow.optString("provider"),
            sourceTrackingReference = sourceRow.optString("tracking_ref"),
            sourceActorId = sourceRow.optString("recorded_by")
        )
        val relatedRows = row.optJSONArray("related_journals") ?: JSONArray()
        val relatedJournals = buildList {
            for (i in 0 until relatedRows.length()) {
                val item = relatedRows.optJSONObject(i) ?: continue
                val relatedId = item.optString("id").trim()
                if (relatedId.isBlank()) continue
                add(OwnRelatedJournal(
                    relationship = item.optString("relationship"),
                    id = relatedId,
                    number = item.optString("journal_no"),
                    date = item.optString("journal_date"),
                    status = item.optString("status")
                ))
            }
        }
        return OwnJournalDetail(
            row.optString("id"), row.optString("journal_no"), row.optString("period_id"),
            row.optString("journal_date"), row.optString("description"), row.optString("status"),
            decimal(row, "total_debit"), decimal(row, "total_credit"), lines, events,
            sourceReference, relatedJournals
        )
    }

    override suspend fun createJournal(draft: OwnJournalDraft): String {
        require(draft.lines.size in 2..100)
        val lines = JSONArray().apply { draft.lines.forEach { line ->
            put(JSONObject().put("account_id", line.accountId)
                .put("debit", line.debit.toPlainString()).put("credit", line.credit.toPlainString())
                .put("description", line.description.trim()).put("cost_center", line.costCenter.trim()))
        } }
        val sourceType = draft.sourceType.trim()
        val sourceId = draft.sourceId.trim()
        val rpc = if (sourceType in setOf("own_collection_settlement", "own_collection_settlement_reversal", "own_customer_collection", "own_customer_refund", "own_supplier_payable_payment", "own_delivery_expense")) {
            require(sourceId.isNotBlank()) { "Source-linked journal requires a source record ID." }
            "/rest/v1/rpc/admin_create_own_source_journal_entry"
        } else {
            "/rest/v1/rpc/admin_create_own_journal_entry"
        }
        return scalar(rpc, JSONObject()
            .put("p_period_id", draft.periodId).put("p_journal_date", draft.journalDate)
            .put("p_description", draft.description.trim()).put("p_lines", lines)
            .put("p_source_type", sourceType).put("p_source_id", sourceId))
    }

    override suspend fun submitJournal(id: String) {
        callJson("/rest/v1/rpc/admin_submit_own_journal_entry", JSONObject().put("p_journal_entry_id", id))
    }

    override suspend fun reviewJournal(id: String, approve: Boolean, reason: String) {
        callJson("/rest/v1/rpc/admin_review_own_journal_entry", JSONObject()
            .put("p_journal_entry_id", id).put("p_decision", if (approve) "approved" else "rejected")
            .put("p_reason", reason.trim()))
    }

    override suspend fun createJournalReversal(id: String, reversalDate: String, reason: String): String =
        scalar("/rest/v1/rpc/admin_create_own_journal_reversal", JSONObject()
            .put("p_journal_entry_id", id).put("p_reversal_date", reversalDate)
            .put("p_reason", reason.trim()))

    override suspend fun postJournal(id: String) {
        callJson("/rest/v1/rpc/admin_post_own_journal_entry", JSONObject().put("p_journal_entry_id", id))
    }

    override suspend fun fetchTrialBalance(asOf: String): List<OwnTrialBalanceLine> {
        val rows = JSONArray(callJson("/rest/v1/rpc/admin_get_own_trial_balance", JSONObject().put("p_as_of", asOf)))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                add(OwnTrialBalanceLine(
                    row.optString("account_id"), row.optString("account_code"), row.optString("account_name"),
                    row.optString("account_type"), decimal(row, "debit_total"),
                    decimal(row, "credit_total"), decimal(row, "balance")
                ))
            }
        }
    }

    override suspend fun fetchProfitLoss(from: String, to: String): OwnProfitLoss {
        val row = JSONObject(callJson("/rest/v1/rpc/admin_get_own_profit_loss",
            JSONObject().put("p_from", from).put("p_to", to)))
        return OwnProfitLoss(row.optString("from_date"), row.optString("to_date"),
            decimal(row, "revenue"), decimal(row, "expenses"))
    }

    override suspend fun fetchBalanceSheet(asOf: String): OwnBalanceSheet {
        val row = JSONObject(callJson("/rest/v1/rpc/admin_get_own_balance_sheet", JSONObject().put("p_as_of", asOf)))
        return OwnBalanceSheet(row.optString("as_of"), decimal(row, "assets"),
            decimal(row, "liabilities"), decimal(row, "equity"))
    }

    override suspend fun fetchGeneralLedger(accountId: String, from: String, to: String, limit: Int): List<OwnGeneralLedgerRow> {
        require(limit in 1..500)
        val payload = JSONObject(callJson("/rest/v1/rpc/admin_get_own_general_ledger", JSONObject()
            .put("p_account_id", accountId).put("p_from", from).put("p_to", to).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                add(OwnGeneralLedgerRow(
                    row.optString("journal_date"), row.optString("journal_no"), row.optString("journal_entry_id"),
                    row.optString("description"), row.optInt("line_number"), row.optString("line_description"),
                    decimal(row, "debit"), decimal(row, "credit"), decimal(row, "running_balance")
                ))
            }
        }
    }

    private suspend fun scalar(path: String, body: JSONObject): String =
        callJson(path, body).trim().trim('"').also { require(it.isNotBlank() && it != "null") }

    private suspend fun callJson(path: String, body: JSONObject): String {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = path, body = body.toString())
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return response.body
    }

    private fun decimal(row: JSONObject, key: String): BigDecimal =
        if (row.isNull(key)) BigDecimal.ZERO else BigDecimal(row.get(key).toString())
}
