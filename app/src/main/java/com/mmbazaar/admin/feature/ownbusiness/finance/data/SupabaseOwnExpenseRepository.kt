package com.mmbazaar.admin.feature.ownbusiness.finance.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCourierClaimCurrencySummary
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCourierClaimReconciliation
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCourierClaimReconciliationItem
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSupplierPayable
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSupplierPayableEvent
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSupplierPayablePaymentRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSupplierPayableOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseLifecycleRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseLifecycleDetail
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseJournalOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseLifecycleEvent
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseJournalSummary
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCashDrawerEvent
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCashDrawerSnapshot
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnLegacyPaymentChannelRecord
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnLegacyPaymentChannelEvent
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCashDrawerOverview
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementOverview
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementProviderSummary
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnUnsettledCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementBatch
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementItem
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionSettlementRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpenseOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImport
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportRow
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportSummary
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportHistoryPage
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementExportSummary
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementExportHistoryPage
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementCollisionRow
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementCollisionGroup
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementCollisionResolutionEvent
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidence
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidenceEvent
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidenceRetentionPolicy
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidenceRetentionEvent
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDispute
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeQueueItem
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeQueuePage
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeWorkflowSnapshot
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeWorkflowEvent
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeEvent
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeEvidence
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.io.IOException
import java.security.MessageDigest

/**
 * Own Finance adapter. Expenses use the dedicated own_business schema through
 * Admin-only RPCs; customer collections use their dedicated Own Business ledger.
 */
class SupabaseOwnExpenseRepository(
    private val gateway: AuthenticatedSupabaseRestGateway,
    private val actor: () -> String?
) : OwnExpenseRepository, OwnExpenseLifecycleRepository {

    override suspend fun fetchExpensesPage(after: OwnExpenseCursor?, limit: Int): List<OwnExpense> {
        require(limit in 1..100) { "Invalid expense page size" }
        val request = JSONObject().put("p_limit", limit)
        if (after != null) {
            require(after.id.isNotBlank() && after.createdAt.isNotBlank()) { "Invalid expense cursor" }
            request.put("p_after_created_at", after.createdAt)
            request.put("p_after_id", after.id)
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_expenses",
                body = request.toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            OwnExpense(
                id = row.get("id").toString(),
                title = row.optString("title").trim(),
                amount = BigDecimal(row.get("amount").toString()),
                by = row.optString("by"),
                createdAt = row.getString("created_at")
            )
        }
    }

    override suspend fun fetchExpenseLifecycle(expenseId: String): OwnExpenseLifecycleDetail {
        require(expenseId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_expense_history",
                body = JSONObject().put("p_expense_id", expenseId).toString()
            )
        )
        requireSuccess(response.statusCode)
        val row = JSONObject(response.body)
        val eventsJson = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val event = eventsJson.optJSONObject(index) ?: continue
                val id = event.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnExpenseLifecycleEvent(
                    id = id,
                    eventType = event.optString("event_type"),
                    actorId = event.optString("actor_id").takeIf(String::isNotBlank),
                    reason = event.optString("reason"),
                    journalEntryId = event.optString("journal_entry_id").takeIf(String::isNotBlank),
                    createdAt = event.optString("created_at")
                ))
            }
        }
        val journalJson = row.optJSONObject("journal")
        val journal = journalJson?.let {
            OwnExpenseJournalSummary(
                id = it.optString("id"),
                journalNo = it.optString("journal_no"),
                journalDate = it.optString("journal_date"),
                status = it.optString("status"),
                totalDebit = decimal(it, "total_debit"),
                totalCredit = decimal(it, "total_credit")
            )
        }
        val expense = OwnExpense(
            id = row.optString("id"),
            title = row.optString("title"),
            amount = decimal(row, "amount"),
            by = row.optString("by"),
            createdAt = row.optString("created_at")
        )
        return OwnExpenseLifecycleDetail(
            expense = expense,
            expenseDate = row.optString("expense_date"),
            status = row.optString("status", "draft"),
            submittedBy = row.optString("submitted_by").takeIf(String::isNotBlank),
            submittedAt = row.optString("submitted_at").takeIf(String::isNotBlank),
            reviewedBy = row.optString("reviewed_by").takeIf(String::isNotBlank),
            reviewedAt = row.optString("reviewed_at").takeIf(String::isNotBlank),
            reviewReason = row.optString("review_reason"),
            journal = journal,
            events = events
        )
    }

    override suspend fun submitExpense(expenseId: String, reason: String) {
        require(expenseId.isNotBlank() && reason.trim().length >= 4 && reason.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_submit_own_expense",
                body = JSONObject().put("p_expense_id", expenseId)
                    .put("p_reason", reason.trim()).toString()
            )
        )
        requireSuccess(response.statusCode)
    }

    override suspend fun reviewExpense(expenseId: String, decision: String, reason: String) {
        require(expenseId.isNotBlank())
        require(decision in setOf("approved", "rejected"))
        require(reason.trim().length >= 4 && reason.length <= 2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_review_own_expense",
                body = JSONObject().put("p_expense_id", expenseId)
                    .put("p_decision", decision).put("p_reason", reason.trim()).toString()
            )
        )
        requireSuccess(response.statusCode)
    }

    override suspend fun createExpenseJournal(
        expenseId: String, periodId: String, journalDate: String,
        expenseAccountId: String, offsetAccountId: String, reason: String
    ): String {
        require(expenseId.isNotBlank() && periodId.isNotBlank() && expenseAccountId.isNotBlank() &&
            offsetAccountId.isNotBlank() && expenseAccountId != offsetAccountId)
        require(runCatching { java.time.LocalDate.parse(journalDate) }.isSuccess)
        require(reason.trim().length >= 10 && reason.length <= 2000)
        try {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "/rest/v1/rpc/admin_create_own_expense_journal",
                    body = JSONObject()
                        .put("p_expense_id", expenseId)
                        .put("p_period_id", periodId)
                        .put("p_journal_date", journalDate)
                        .put("p_expense_account_id", expenseAccountId)
                        .put("p_offset_account_id", offsetAccountId)
                        .put("p_reason", reason.trim())
                        .toString()
                )
            )
            if (response.statusCode !in 200..299) {
                if (response.statusCode >= 500) throw OwnExpenseJournalOutcomeUnknownException(SupabaseHttpException(response.statusCode))
                throw SupabaseHttpException(response.statusCode)
            }
            return response.body.trim().trim('"').also {
                require(it.isNotBlank() && it != "null") { "Journal ID missing from response." }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (unknown: OwnExpenseJournalOutcomeUnknownException) {
            throw unknown
        } catch (failure: SupabaseHttpException) {
            throw failure
        } catch (failure: IOException) {
            throw OwnExpenseJournalOutcomeUnknownException(failure)
        }
    }

    override suspend fun fetchSupplierPayables(status: String, offset: Int, limit: Int): List<OwnSupplierPayable> {
        require(status in setOf("all", "open", "partially_paid", "paid", "void"))
        require(offset >= 0 && limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_supplier_payables",
                body = JSONObject().put("p_status", status).put("p_offset", offset).put("p_limit", limit).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONObject(response.body).optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnSupplierPayable(
                    id = id,
                    invoiceNumber = row.optString("invoice_number_snapshot"),
                    vendorName = row.optString("vendor_name_snapshot"),
                    amount = decimal(row, "amount"),
                    paidAmount = decimal(row, "paid_amount"),
                    outstandingAmount = decimal(row, "outstanding_amount"),
                    dueDate = row.optString("due_date").takeIf(String::isNotBlank),
                    status = row.optString("status"),
                    overdueDays = row.optInt("overdue_days"),
                    createdAt = row.optString("created_at")
                ))
            }
        }
    }

    override suspend fun fetchSupplierPayableDetail(id: String): OwnSupplierPayable {
        require(id.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_supplier_payable_detail",
                body = JSONObject().put("p_payable_id", id).toString()
            )
        )
        requireSuccess(response.statusCode)
        val row = JSONObject(response.body)
        val eventsJson = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val event = eventsJson.optJSONObject(index) ?: continue
                val eventId = event.optString("id").trim()
                if (eventId.isBlank()) continue
                add(OwnSupplierPayableEvent(
                    id = eventId, eventType = event.optString("event_type"),
                    amount = decimal(event, "amount"), paymentChannel = event.optString("payment_channel"),
                    externalReference = event.optString("external_reference"),
                    reason = event.optString("reason"), actorId = event.optString("actor_id"),
                    createdAt = event.optString("created_at")
                ))
            }
        }
        return OwnSupplierPayable(
            id = row.optString("id"), invoiceNumber = row.optString("invoice_number_snapshot"),
            vendorName = row.optString("vendor_name_snapshot"), amount = decimal(row, "amount"),
            paidAmount = decimal(row, "paid_amount"), outstandingAmount = decimal(row, "outstanding_amount"),
            dueDate = row.optString("due_date").takeIf(String::isNotBlank), status = row.optString("status"),
            overdueDays = 0, createdAt = row.optString("created_at"), events = events
        )
    }

    override suspend fun recordSupplierPayablePayment(request: OwnSupplierPayablePaymentRequest): String {
        require(runCatching { java.util.UUID.fromString(request.requestId) }.isSuccess)
        require(request.payableId.isNotBlank())
        require(request.amount > BigDecimal.ZERO && request.amount.scale() <= 2)
        require(request.paymentChannel in setOf("cash", "bank", "mobile_wallet", "card", "other"))
        require(request.externalReference.length <= 200 && request.reason.length <= 2000)
        try {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "/rest/v1/rpc/admin_record_own_supplier_payable_payment",
                    body = JSONObject()
                        .put("p_request_id", request.requestId)
                        .put("p_payable_id", request.payableId)
                        .put("p_amount", request.amount.toPlainString())
                        .put("p_payment_channel", request.paymentChannel)
                        .put("p_external_reference", request.externalReference.trim())
                        .put("p_reason", request.reason.trim())
                        .toString()
                )
            )
            if (response.statusCode !in 200..299) {
                if (response.statusCode >= 500) throw OwnSupplierPayableOutcomeUnknownException(SupabaseHttpException(response.statusCode))
                throw SupabaseHttpException(response.statusCode)
            }
            return response.body.trim().trim('"').also {
                require(it.isNotBlank() && it != "null") { "Payment event receipt ID missing." }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (unknown: OwnSupplierPayableOutcomeUnknownException) {
            throw unknown
        } catch (failure: SupabaseHttpException) {
            throw failure
        } catch (failure: IOException) {
            throw OwnSupplierPayableOutcomeUnknownException(failure)
        }
    }

    override suspend fun fetchCustomerCollections(offset: Int, limit: Int): List<OwnCustomerCollection> {
        require(offset >= 0 && limit in 1..100) { "Invalid collection page request" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_customer_collections",
                body = JSONObject().put("p_offset", offset).put("p_limit", limit).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            OwnCustomerCollection(
                row.getString("id"), row.getString("order_id"),
                BigDecimal(row.get("amount").toString()), row.optString("method"),
                row.optString("transaction_ref"), row.getString("received_at"), row.optString("note"), row.optString("payment_channel")
            )
        }
    }

    override suspend fun addExpense(title: String, amount: BigDecimal) {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= 240) {
            "খরচের বিবরণ লিখুন (সর্বোচ্চ ২৪০ অক্ষর)।"
        }
        require(amount > BigDecimal.ZERO && amount.scale() <= 2) {
            "খরচের পরিমাণ শূন্যের বেশি হতে হবে (সর্বোচ্চ ২ দশমিক)।"
        }
        requireNotNull(actor()?.takeIf { it.isNotBlank() }) {
            "অ্যাকাউন্ট পরিচয় পাওয়া যায়নি। আবার লগইন করুন।"
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_add_own_expense",
                body = JSONObject().put("p_title", cleanTitle)
                    .put("p_amount", amount.toPlainString()).toString()
            )
        )
        requireSuccess(response.statusCode)
    }

    override suspend fun recordCustomerCollection(
        requestId: String,
        orderId: String,
        amount: BigDecimal,
        method: String,
        paymentChannel: String,
        transactionRef: String,
        note: String
    ) {
        require(runCatching { java.util.UUID.fromString(requestId) }.isSuccess) { "Invalid collection request ID" }
        val cleanOrderId = orderId.trim()
        val cleanMethod = method.trim()
        val cleanReference = transactionRef.trim()
        val cleanNote = note.trim()
        require(cleanOrderId.isNotBlank() && cleanOrderId.length <= 200) { "অর্ডার আইডি লিখুন।" }
        require(amount > BigDecimal.ZERO && amount.scale() <= 2) {
            "সংগ্রহের পরিমাণ শূন্যের বেশি হতে হবে (সর্বোচ্চ ২ দশমিক)।"
        }
        require(cleanMethod.isNotBlank() && cleanMethod.length <= 50) { "পেমেন্টের মাধ্যম লিখুন।" }
        require(paymentChannel in setOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other")) { "Payment channel নির্বাচন করুন।" }
        require(cleanReference.length <= 200 && cleanNote.length <= 2000) {
            "রেফারেন্স বা নোট নির্ধারিত সীমার বেশি।"
        }
        try {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "/rest/v1/rpc/admin_record_own_customer_collection_v2",
                    body = JSONObject()
                        .put("p_request_id", requestId)
                        .put("p_order_id", cleanOrderId)
                        .put("p_amount", amount.toPlainString())
                        .put("p_method", cleanMethod)
                        .put("p_payment_channel", paymentChannel)
                        .put("p_transaction_ref", cleanReference)
                        .put("p_note", cleanNote)
                        .toString()
                )
            )
            if (response.statusCode !in 200..299) {
                if (response.statusCode >= 500) {
                    throw OwnCollectionOutcomeUnknownException(SupabaseHttpException(response.statusCode))
                }
                throw SupabaseHttpException(response.statusCode)
            }
            require(response.body.trim().trim('"').isNotBlank()) {
                "Collection was recorded without a receipt identifier."
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (unknown: OwnCollectionOutcomeUnknownException) {
            throw unknown
        } catch (failure: SupabaseHttpException) {
            throw failure
        } catch (failure: IOException) {
            throw OwnCollectionOutcomeUnknownException(failure)
        }
    }

    override suspend fun fetchCourierClaimReconciliation(): OwnCourierClaimReconciliation {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = "/rest/v1/rpc/admin_get_own_courier_claim_reconciliation", body = "{}"
        ))
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        val totalsJson = payload.optJSONArray("totals_by_currency") ?: JSONArray()
        val totals = buildList {
            for (index in 0 until totalsJson.length()) {
                val row = totalsJson.optJSONObject(index) ?: continue
                add(OwnCourierClaimCurrencySummary(
                    currencyCode = row.optString("currency_code"), claimCount = row.optInt("claim_count"),
                    submittedCount = row.optInt("submitted_count"), underReviewCount = row.optInt("under_review_count"),
                    approvedCount = row.optInt("approved_count"), rejectedCount = row.optInt("rejected_count"),
                    partiallyRecoveredCount = row.optInt("partially_recovered_count"), recoveredCount = row.optInt("recovered_count"),
                    requestedAmount = decimal(row, "requested_amount"), approvedAmount = decimal(row, "approved_amount"),
                    recoveredAmount = decimal(row, "recovered_amount"), outstandingApprovedAmount = decimal(row, "outstanding_approved_amount")
                ))
            }
        }
        val claimJson = payload.optJSONArray("claims") ?: JSONArray()
        val claims = buildList {
            for (index in 0 until claimJson.length()) {
                val row = claimJson.optJSONObject(index) ?: continue
                val id = row.optString("claim_id").trim()
                if (id.isBlank()) continue
                add(OwnCourierClaimReconciliationItem(
                    claimId = id, claimCode = row.optString("claim_code"), orderId = row.optString("order_id"),
                    courierName = row.optString("courier_name"), claimType = row.optString("claim_type"),
                    status = row.optString("status"), requestedAmount = decimal(row, "requested_amount"),
                    approvedAmount = decimal(row, "approved_amount"), recoveredAmount = decimal(row, "recovered_amount"),
                    outstandingApprovedAmount = decimal(row, "outstanding_approved_amount"),
                    currencyCode = row.optString("currency_code"), submittedAt = row.optString("submitted_at"),
                    updatedAt = row.optString("updated_at")
                ))
            }
        }
        return OwnCourierClaimReconciliation(
            asOf = payload.optString("as_of"), totalClaimCount = payload.optInt("total_claim_count"),
            itemsTruncated = payload.optBoolean("items_truncated"), totalsByCurrency = totals, claims = claims
        )
    }

    override suspend fun fetchDeliveryExpenses(offset: Int, limit: Int): List<OwnDeliveryExpense> {
        require(offset >= 0 && limit in 1..100) { "Invalid delivery expense page request" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_delivery_expenses",
                body = JSONObject().put("p_offset", offset).put("p_limit", limit).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            OwnDeliveryExpense(
                row.getString("id"), row.getString("order_id"),
                BigDecimal(row.get("amount").toString()), row.optString("provider"),
                row.optString("tracking_ref"), row.optString("note"), row.getString("incurred_at")
            )
        }
    }

    override suspend fun recordDeliveryExpense(
        orderId: String, amount: BigDecimal, provider: String, trackingRef: String, note: String
    ) {
        val cleanOrderId = orderId.trim()
        val cleanProvider = provider.trim()
        val cleanTracking = trackingRef.trim()
        val cleanNote = note.trim()
        require(cleanOrderId.isNotBlank() && cleanOrderId.length <= 200) { "Own order ID লিখুন।" }
        require(amount > BigDecimal.ZERO && amount.scale() <= 2) { "ডেলিভারি খরচ শূন্যের বেশি হতে হবে (সর্বোচ্চ ২ দশমিক)।" }
        require(cleanProvider.length <= 120 && cleanTracking.length <= 200 && cleanNote.length <= 2000) { "ডেলিভারি খরচের তথ্য নির্ধারিত সীমার বেশি।" }
        try {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "/rest/v1/rpc/admin_record_own_delivery_expense",
                    body = JSONObject().put("p_order_id", cleanOrderId)
                        .put("p_amount", amount.toPlainString())
                        .put("p_provider", cleanProvider)
                        .put("p_tracking_ref", cleanTracking)
                        .put("p_note", cleanNote).toString()
                )
            )
            if (response.statusCode !in 200..299) {
                if (response.statusCode >= 500) throw OwnDeliveryExpenseOutcomeUnknownException(SupabaseHttpException(response.statusCode))
                throw SupabaseHttpException(response.statusCode)
            }
            if (response.body.trim().trim('"').isBlank()) throw OwnDeliveryExpenseOutcomeUnknownException()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (unknown: OwnDeliveryExpenseOutcomeUnknownException) {
            throw unknown
        } catch (failure: SupabaseHttpException) {
            throw failure
        } catch (failure: IOException) {
            throw OwnDeliveryExpenseOutcomeUnknownException(failure)
        }
    }

    override suspend fun fetchLegacyPaymentChannelQueue(): List<OwnLegacyPaymentChannelRecord> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_list_own_legacy_payment_channel_records",
                body = JSONObject().put("p_limit", 200).toString()
            )
        )
        requireSuccess(response.statusCode)
        return mapLegacyPaymentChannelQueue(JSONObject(response.body))
    }

    override suspend fun classifyLegacyPaymentChannel(
        recordType: String,
        recordId: String,
        paymentChannel: String,
        reason: String,
        reverse: Boolean
    ): List<OwnLegacyPaymentChannelRecord> {
        require(recordType in setOf("collection", "refund") && recordId.isNotBlank())
        require(reason.trim().length in 3..1000)
        val path = if (reverse) {
            "/rest/v1/rpc/admin_reverse_own_legacy_payment_channel_classification"
        } else {
            require(paymentChannel in setOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other"))
            "/rest/v1/rpc/admin_classify_own_legacy_payment_channel"
        }
        val body = JSONObject()
            .put("p_request_id", java.util.UUID.randomUUID().toString())
            .put("p_record_type", recordType)
            .put("p_record_id", recordId)
            .put("p_reason", reason.trim())
        if (!reverse) body.put("p_payment_channel", paymentChannel)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = path, body = body.toString())
        )
        requireSuccess(response.statusCode)
        return mapLegacyPaymentChannelQueue(JSONObject(response.body))
    }

    private fun mapLegacyPaymentChannelQueue(payload: JSONObject): List<OwnLegacyPaymentChannelRecord> {
        val rows = payload.optJSONArray("records") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("record_id").trim()
                if (id.isBlank()) continue
                val eventRows = row.optJSONArray("events") ?: JSONArray()
                val events = buildList {
                    for (eventIndex in 0 until eventRows.length()) {
                        val event = eventRows.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("event_id").trim()
                        if (eventId.isBlank()) continue
                        add(OwnLegacyPaymentChannelEvent(
                            eventId = eventId,
                            eventType = event.optString("event_type"),
                            paymentChannel = event.optString("payment_channel").takeIf { it != "null" }.orEmpty(),
                            reason = event.optString("reason"),
                            actorId = event.optString("actor_id"),
                            createdAt = event.optString("created_at")
                        ))
                    }
                }
                add(OwnLegacyPaymentChannelRecord(
                    recordType = row.optString("record_type"),
                    recordId = id,
                    orderId = row.optString("order_id"),
                    amount = decimal(row, "amount"),
                    reference = row.optString("reference"),
                    recordedAt = row.optString("recorded_at"),
                    effectiveChannel = row.optString("effective_channel").takeIf { it != "null" }.orEmpty(),
                    settled = row.optBoolean("settled", false),
                    drawerClosed = row.optBoolean("drawer_closed", false),
                    canChange = row.optBoolean("can_change", false),
                    events = events
                ))
            }
        }
    }

    override suspend fun fetchCashDrawerOverview(): OwnCashDrawerOverview {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_cash_drawer_overview",
                body = "{}"
            )
        )
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        val activeJson = payload.optJSONObject("active_session")
        val recentJson = payload.optJSONArray("recent_sessions") ?: JSONArray()
        val recent = buildList {
            for (index in 0 until recentJson.length()) {
                recentJson.optJSONObject(index)?.let { add(mapCashDrawerSnapshot(it)) }
            }
        }
        return OwnCashDrawerOverview(
            activeSession = activeJson?.let(::mapCashDrawerSnapshot),
            recentSessions = recent
        )
    }

    override suspend fun openCashDrawer(
        drawerKey: String,
        businessDate: String,
        openingFloat: BigDecimal,
        note: String
    ): OwnCashDrawerSnapshot {
        require(drawerKey.isNotBlank() && businessDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        require(openingFloat >= BigDecimal.ZERO && openingFloat.scale() <= 2)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_open_own_cash_drawer",
                body = JSONObject()
                    .put("p_drawer_key", drawerKey.trim())
                    .put("p_business_date", businessDate)
                    .put("p_opening_float", openingFloat.toPlainString())
                    .put("p_note", note.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return mapCashDrawerSnapshot(JSONObject(response.body))
    }

    override suspend fun recordCashMovement(
        requestId: String,
        sessionId: String,
        eventType: String,
        amount: BigDecimal,
        reason: String
    ): OwnCashDrawerSnapshot {
        require(sessionId.isNotBlank() && eventType in setOf("cash_in", "cash_out"))
        require(amount > BigDecimal.ZERO && amount.scale() <= 2 && reason.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_cash_movement_v2",
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_session_id", sessionId)
                    .put("p_event_type", eventType)
                    .put("p_amount", amount.toPlainString())
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return mapCashDrawerSnapshot(JSONObject(response.body))
    }

    override suspend fun closeCashDrawer(
        sessionId: String,
        countedCash: BigDecimal,
        varianceReason: String
    ): OwnCashDrawerSnapshot {
        require(sessionId.isNotBlank() && countedCash >= BigDecimal.ZERO && countedCash.scale() <= 2)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_close_own_cash_drawer_v2",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_session_id", sessionId)
                    .put("p_counted_cash", countedCash.toPlainString())
                    .put("p_variance_reason", varianceReason.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return mapCashDrawerSnapshot(JSONObject(response.body))
    }

    override suspend fun decideCashDrawerClose(
        sessionId: String,
        expectedVersion: Long,
        decision: String,
        reason: String
    ): OwnCashDrawerSnapshot {
        require(sessionId.isNotBlank() && expectedVersion > 0)
        require(decision in setOf("approved", "rejected") && reason.trim().length in 3..1000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_decide_own_cash_drawer_close",
                body = JSONObject()
                    .put("p_action_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_session_id", sessionId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_decision", decision)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return mapCashDrawerSnapshot(JSONObject(response.body))
    }

    private fun mapCashDrawerSnapshot(row: JSONObject): OwnCashDrawerSnapshot {
        val eventsJson = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventsJson.length()) {
                val event = eventsJson.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnCashDrawerEvent(
                        eventId = id,
                        eventType = event.optString("event_type").trim(),
                        amount = decimal(event, "amount"),
                        reason = event.optString("reason").trim(),
                        actorId = event.optString("actor_id").trim(),
                        createdAt = event.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnCashDrawerSnapshot(
            sessionId = row.optString("session_id").trim(),
            drawerKey = row.optString("drawer_key").trim(),
            businessDate = row.optString("business_date").trim(),
            status = row.optString("status").trim(),
            closeStatus = row.optString("close_status", "not_requested").trim(),
            closeRequestId = row.optString("close_request_id").takeIf { it != "null" }.orEmpty(),
            closeRequestedBy = row.optString("close_requested_by").takeIf { it != "null" }.orEmpty(),
            closeRequestedAt = row.optString("close_requested_at").takeIf { it != "null" }.orEmpty(),
            closeApprovedBy = row.optString("close_approved_by").takeIf { it != "null" }.orEmpty(),
            closeDecisionReason = row.optString("close_decision_reason").trim(),
            version = row.optLong("version", 1),
            openingFloat = decimal(row, "opening_float"),
            cashCollections = decimal(row, "cash_collections"),
            cashRefunds = decimal(row, "cash_refunds"),
            manualNetMovements = decimal(row, "manual_net_movements"),
            expectedCash = decimal(row, "expected_cash"),
            countedCash = if (row.has("counted_cash") && !row.isNull("counted_cash")) decimal(row, "counted_cash") else null,
            variance = if (row.has("variance") && !row.isNull("variance")) decimal(row, "variance") else null,
            varianceReason = row.optString("variance_reason").trim(),
            unclassifiedCollectionAmount = decimal(row, "unclassified_collection_amount"),
            unclassifiedCollectionCount = row.optInt("unclassified_collection_count", 0).coerceAtLeast(0),
            unclassifiedRefundAmount = decimal(row, "unclassified_refund_amount"),
            unclassifiedRefundCount = row.optInt("unclassified_refund_count", 0).coerceAtLeast(0),
            note = row.optString("note").trim(),
            openedAt = row.optString("opened_at").trim(),
            closedAt = row.optString("closed_at").trim(),
            events = events
        )
    }

    private fun decimal(row: JSONObject, key: String): BigDecimal =
        runCatching { BigDecimal(row.opt(key).toString()) }.getOrDefault(BigDecimal.ZERO)

    override suspend fun fetchCollectionSettlements(): OwnCollectionSettlementOverview {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_collection_settlements",
                body = "{}"
            )
        )
        requireSuccess(response.statusCode)
        val journalLinks = JSONArray(callJson(
            "/rest/v1/rpc/admin_get_own_settlement_journal_links", JSONObject()
        ))
        return mapSettlementOverview(JSONObject(response.body), journalLinks)
    }

    override suspend fun reverseCollectionSettlement(
        request: OwnCollectionSettlementReversalRequest
    ): OwnCollectionSettlementOverview {
        require(runCatching { java.util.UUID.fromString(request.requestId) }.isSuccess)
        require(request.settlementId.isNotBlank() && request.reversalReference.trim().length in 1..200)
        require(request.reason.trim().length in 3..2000 && request.items.isNotEmpty() && request.items.size <= 100)
        require(request.items.all { it.settlementItemId.isNotBlank() && it.reversedAmount > BigDecimal.ZERO && it.reversedAmount.scale() <= 2 })
        require(request.items.map { it.settlementItemId }.distinct().size == request.items.size)
        val items = JSONArray().apply {
            request.items.forEach { line ->
                put(JSONObject().put("settlement_item_id", line.settlementItemId)
                    .put("reversed_amount", line.reversedAmount.toPlainString()))
            }
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST",
            pathAndQuery = "/rest/v1/rpc/admin_reverse_own_collection_settlement",
            body = JSONObject().put("p_request_id", request.requestId)
                .put("p_settlement_id", request.settlementId)
                .put("p_reversal_reference", request.reversalReference.trim())
                .put("p_reason", request.reason.trim())
                .put("p_items", items).toString()
        ))
        requireSuccess(response.statusCode)
        return mapSettlementOverview(JSONObject(response.body))
    }

    override suspend fun recordCollectionSettlement(
        request: OwnCollectionSettlementRequest
    ): OwnCollectionSettlementOverview {
        require(runCatching { java.util.UUID.fromString(request.requestId) }.isSuccess)
        require(request.settlementType in setOf("cod_courier", "bank", "mobile_wallet"))
        require(request.provider.isNotBlank() && request.batchReference.isNotBlank())
        require(request.feeAmount >= BigDecimal.ZERO && request.actualReceivedAmount > BigDecimal.ZERO)
        require(request.feeAmount.scale() <= 2 && request.actualReceivedAmount.scale() <= 2)
        require(request.reason.isNotBlank() && request.items.isNotEmpty())
        val items = JSONArray().apply {
            request.items.forEach { line ->
                put(
                    JSONObject()
                        .put("collection_id", line.collectionId)
                        .put("allocated_amount", line.allocatedAmount.toPlainString())
                )
            }
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_record_own_collection_settlement",
                body = JSONObject()
                    .put("p_request_id", request.requestId)
                    .put("p_settlement_type", request.settlementType)
                    .put("p_provider", request.provider.trim())
                    .put("p_batch_reference", request.batchReference.trim())
                    .put("p_fee_amount", request.feeAmount.toPlainString())
                    .put("p_actual_received_amount", request.actualReceivedAmount.toPlainString())
                    .put("p_reason", request.reason.trim())
                    .put("p_items", items)
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return mapSettlementOverview(JSONObject(response.body))
    }

    private suspend fun mapSettlementOverview(payload: JSONObject, journalLinks: JSONArray = JSONArray()): OwnCollectionSettlementOverview {
        val unsettledRows = payload.optJSONArray("unsettled_collections") ?: JSONArray()
        val unsettled = buildList {
            for (index in 0 until unsettledRows.length()) {
                val row = unsettledRows.optJSONObject(index) ?: continue
                val id = row.optString("collection_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnUnsettledCollection(
                        collectionId = id,
                        orderId = row.optString("order_id").trim(),
                        amount = decimal(row, "amount"),
                        method = row.optString("method").trim(),
                        paymentChannel = row.optString("payment_channel").trim(),
                        transactionReference = row.optString("transaction_ref").trim(),
                        receivedAt = row.optString("received_at").trim(),
                        settledAmount = decimal(row, "settled_amount"),
                        remainingAmount = decimal(row, "remaining_amount")
                    )
                )
            }
        }
        val journalBySource = buildMap<String, JSONObject> {
            for (index in 0 until journalLinks.length()) {
                val link = journalLinks.optJSONObject(index) ?: continue
                val sourceType = link.optString("source_type").trim()
                val sourceId = link.optString("source_id").trim()
                if (sourceType.isNotBlank() && sourceId.isNotBlank()) put("$sourceType:$sourceId", link)
            }
        }
        val batchRows = payload.optJSONArray("batches") ?: JSONArray()
        val batches = buildList {
            for (index in 0 until batchRows.length()) {
                val row = batchRows.optJSONObject(index) ?: continue
                val id = row.optString("settlement_id").trim()
                if (id.isBlank()) continue
                val itemRows = row.optJSONArray("items") ?: JSONArray()
                val items = buildList {
                    for (itemIndex in 0 until itemRows.length()) {
                        val item = itemRows.optJSONObject(itemIndex) ?: continue
                        val collectionId = item.optString("collection_id").trim()
                        if (collectionId.isBlank()) continue
                        add(
                            OwnCollectionSettlementItem(
                                collectionId = collectionId,
                                orderId = item.optString("order_id").trim(),
                                allocatedAmount = decimal(item, "allocated_amount"),
                                settlementItemId = item.optString("settlement_item_id").trim(),
                                reversedAmount = decimal(item, "reversed_amount"),
                                effectiveAllocatedAmount = if (item.has("effective_allocated_amount")) decimal(item, "effective_allocated_amount")
                                    else decimal(item, "allocated_amount").subtract(decimal(item, "reversed_amount")).max(BigDecimal.ZERO)
                            )
                        )
                    }
                }
                add(
                    OwnCollectionSettlementBatch(
                        settlementId = id,
                        settlementType = row.optString("settlement_type").trim(),
                        provider = row.optString("provider").trim(),
                        batchReference = row.optString("batch_reference").trim(),
                        grossAllocatedAmount = decimal(row, "gross_allocated_amount"),
                        feeAmount = decimal(row, "fee_amount"),
                        expectedNetAmount = decimal(row, "expected_net_amount"),
                        actualReceivedAmount = decimal(row, "actual_received_amount"),
                        variance = decimal(row, "variance"),
                        reason = row.optString("reason").trim(),
                        actorId = row.optString("actor_id").trim(),
                        createdAt = row.optString("created_at").trim(),
                        items = items,
                        expectedFeeAmount = row.optString("expected_fee_amount").takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) },
                        feeVariance = row.optString("fee_variance").takeIf { it.isNotBlank() && it != "null" }?.let(::BigDecimal),
                        courierId = row.optString("courier_id").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                        reversedAmount = (row.optJSONArray("reversals") ?: JSONArray()).let { reversals ->
                            (0 until reversals.length()).fold(BigDecimal.ZERO) { total, index ->
                                total.add(decimal(reversals.optJSONObject(index) ?: JSONObject(), "total_reversed_amount"))
                            }
                        },
                        effectiveAllocatedAmount = decimal(row, "gross_allocated_amount").subtract(
                            (row.optJSONArray("reversals") ?: JSONArray()).let { reversals ->
                                (0 until reversals.length()).fold(BigDecimal.ZERO) { total, index ->
                                    total.add(decimal(reversals.optJSONObject(index) ?: JSONObject(), "total_reversed_amount"))
                                }
                            }
                        ).max(BigDecimal.ZERO),
                        reversals = buildList {
                            val reversalRows = row.optJSONArray("reversals") ?: JSONArray()
                            for (reversalIndex in 0 until reversalRows.length()) {
                                val reversal = reversalRows.optJSONObject(reversalIndex) ?: continue
                                val reversalId = reversal.optString("reversal_id").trim()
                                if (reversalId.isBlank()) continue
                                val reversalItems = reversal.optJSONArray("items") ?: JSONArray()
                                add(OwnCollectionSettlementReversal(
                                    reversalId = reversalId,
                                    reversalReference = reversal.optString("reversal_reference").trim(),
                                    totalReversedAmount = decimal(reversal, "total_reversed_amount"),
                                    reason = reversal.optString("reason").trim(),
                                    actorId = reversal.optString("actor_id").trim(),
                                    createdAt = reversal.optString("created_at").trim(),
                                    items = buildList {
                                        for (lineIndex in 0 until reversalItems.length()) {
                                            val line = reversalItems.optJSONObject(lineIndex) ?: continue
                                            add(OwnCollectionSettlementReversalItem(
                                                settlementItemId = line.optString("settlement_item_id").trim(),
                                                collectionId = line.optString("collection_id").trim(),
                                                reversedAmount = decimal(line, "reversed_amount")
                                            ))
                                        }
                                    }
                                ))
                            }
                        }
                    )
                )
            }
        }
        val analysisResponse = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = "/rest/v1/rpc/admin_get_own_collection_settlement_fee_analysis", body = "{}"
        ))
        requireSuccess(analysisResponse.statusCode)
        val analysisRows = JSONArray(analysisResponse.body)
        val providerSummaries = buildList {
            for (index in 0 until analysisRows.length()) {
                val row = analysisRows.optJSONObject(index) ?: continue
                add(OwnCollectionSettlementProviderSummary(
                    settlementType = row.optString("settlement_type"), provider = row.optString("provider"),
                    batchCount = row.optInt("batch_count"), grossAllocatedAmount = decimal(row, "gross_allocated_amount"),
                    actualFeeAmount = decimal(row, "actual_fee_amount"), expectedFeeAmount = decimal(row, "expected_fee_amount"),
                    feeVarianceAmount = decimal(row, "fee_variance_amount"), expectedNetAmount = decimal(row, "expected_net_amount"),
                    actualReceivedAmount = decimal(row, "actual_received_amount"), remittanceVarianceAmount = decimal(row, "remittance_variance_amount"),
                    reversedAllocatedAmount = decimal(row, "reversed_allocated_amount")
                ))
            }
        }
        return OwnCollectionSettlementOverview(unsettled, batches, providerSummaries)
    }


    override suspend fun importCollectionStatement(request: OwnStatementImportRequest): OwnStatementImport {
        require(runCatching { java.util.UUID.fromString(request.requestId) }.isSuccess)
        require(request.settlementChannel in setOf("bank", "mobile_wallet", "cod_courier"))
        require(request.provider.isNotBlank() && request.provider.length <= 120)
        require(request.accountReference.length <= 200)
        require(request.sourceFileName.isNotBlank() && request.sourceFileName.length <= 240)
        require(request.sourceMimeType in setOf("text/csv", "application/csv", "text/plain"))
        require(request.sourceSha256.matches(Regex("[0-9a-f]{64}")))
        require(request.rows.isNotEmpty() && request.rows.size <= 5_000)

        val rows = JSONArray().apply {
            request.rows.forEach { row ->
                put(
                    JSONObject()
                        .put("row_number", row.rowNumber)
                        .put("row_fingerprint", row.rowFingerprint)
                        .put("external_reference", row.externalReference)
                        .put("posted_at", row.postedAt ?: JSONObject.NULL)
                        .put("description", row.description)
                        .put("amount", row.amount.toPlainString())
                )
            }
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_import_own_collection_statement",
                body = JSONObject()
                    .put("p_request_id", request.requestId)
                    .put("p_settlement_channel", request.settlementChannel)
                    .put("p_provider", request.provider.trim())
                    .put("p_account_reference", request.accountReference.trim())
                    .put("p_source_file_name", request.sourceFileName.trim())
                    .put("p_source_mime_type", request.sourceMimeType)
                    .put("p_source_sha256", request.sourceSha256)
                    .put("p_rows", rows)
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        val importId = JSONObject(response.body).optString("import_id").trim()
        require(importId.isNotBlank()) { "Statement import ID পাওয়া যায়নি।" }
        return fetchCollectionStatementImport(importId)
    }

    override suspend fun fetchCollectionStatementImport(importId: String): OwnStatementImport {
        require(importId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_collection_statement_import",
                body = JSONObject().put("p_import_id", importId).toString()
            )
        )
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        require(payload.optString("import_id").isNotBlank()) { "Statement import পাওয়া যায়নি।" }
        val agingResponse = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_collection_statement_aging",
                body = JSONObject().put("p_import_id", importId).toString()
            )
        )
        requireSuccess(agingResponse.statusCode)
        val agingJson = JSONObject(agingResponse.body)
        val aging = OwnStatementReconciliationAging(
            pendingCount = agingJson.optInt("pending_count"),
            pendingAmount = agingJson.optString("pending_amount").toBigDecimalOrNull() ?: BigDecimal.ZERO,
            candidateCount = agingJson.optInt("candidate_count"),
            unmatchedCount = agingJson.optInt("unmatched_count"),
            ambiguousCount = agingJson.optInt("ambiguous_count"),
            amountVarianceCount = agingJson.optInt("amount_variance_count"),
            duplicateCollisionCount = agingJson.optInt("duplicate_collision_count"),
            age0To1DaysCount = agingJson.optInt("age_0_1_days_count"),
            age2To7DaysCount = agingJson.optInt("age_2_7_days_count"),
            age8To30DaysCount = agingJson.optInt("age_8_30_days_count"),
            age31PlusDaysCount = agingJson.optInt("age_31_plus_days_count"),
            oldestPendingAgeDays = agingJson.optInt("oldest_pending_age_days")
        )
        val sourceRows = payload.optJSONArray("rows") ?: JSONArray()
        val mappedRows = buildList {
            for (index in 0 until sourceRows.length()) {
                val row = sourceRows.optJSONObject(index) ?: continue
                val rowId = row.optString("row_id").trim()
                if (rowId.isBlank()) continue
                val candidateId = row.optString("candidate_collection_id").trim()
                    .takeIf { it.isNotBlank() && it != "null" }
                val candidateRemaining = if (row.has("candidate_remaining_amount") && !row.isNull("candidate_remaining_amount")) {
                    runCatching { BigDecimal(row.get("candidate_remaining_amount").toString()) }.getOrNull()
                } else null
                add(
                    OwnStatementImportRow(
                        rowId = rowId,
                        rowNumber = row.optInt("row_number", 0),
                        externalReference = row.optString("external_reference").trim(),
                        postedAt = row.optString("posted_at").trim(),
                        description = row.optString("description").trim(),
                        amount = BigDecimal(row.opt("amount").toString()),
                        matchStatus = row.optString("match_status").trim(),
                        candidateCollectionId = candidateId,
                        candidateRemainingAmount = candidateRemaining,
                        matchNote = row.optString("match_note").trim(),
                        settlementAllocatedAmount = row.optString("settlement_allocated_amount").toBigDecimalOrNull() ?: BigDecimal.ZERO,
                        settlementRemainingAmount = row.optString("settlement_remaining_amount").toBigDecimalOrNull(),
                        settlementStatus = row.optString("settlement_status", "not_applicable"),
                        settlementBatchIds = row.optJSONArray("settlement_batch_ids")?.let { ids ->
                            buildList { for (index in 0 until ids.length()) add(ids.optString(index)) }
                        }.orEmpty()
                    )
                )
            }
        }
        return OwnStatementImport(
            importId = payload.optString("import_id").trim(),
            settlementChannel = payload.optString("settlement_channel").trim(),
            provider = payload.optString("provider").trim(),
            accountReference = payload.optString("account_reference").trim(),
            sourceFileName = payload.optString("source_file_name").trim(),
            sourceMimeType = payload.optString("source_mime_type").trim(),
            sourceSha256 = payload.optString("source_sha256").trim(),
            importedRowCount = payload.optInt("imported_row_count", mappedRows.size).coerceAtLeast(0),
            actorId = payload.optString("actor_id").trim(),
            importedAt = payload.optString("imported_at").trim(),
            rows = mappedRows,
            aging = aging
        )
    }


    override suspend fun fetchStatementImportHistory(
        query: String,
        offset: Int,
        limit: Int
    ): OwnStatementImportHistoryPage {
        require(query.length <= 200 && offset in 0..100_000 && limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_list_own_collection_statement_imports",
                body = JSONObject()
                    .put("p_query", query.trim())
                    .put("p_offset", offset)
                    .put("p_limit", limit)
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        val rows = payload.optJSONArray("imports") ?: JSONArray()
        val imports = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("import_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnStatementImportSummary(
                        importId = id,
                        settlementChannel = row.optString("settlement_channel").trim(),
                        provider = row.optString("provider").trim(),
                        accountReference = row.optString("account_reference").trim(),
                        sourceFileName = row.optString("source_file_name").trim(),
                        sourceSha256 = row.optString("source_sha256").trim(),
                        importedRowCount = row.optInt("imported_row_count", 0).coerceAtLeast(0),
                        collisionRowCount = row.optInt("collision_row_count", 0).coerceAtLeast(0),
                        actorId = row.optString("actor_id").trim(),
                        importedAt = row.optString("imported_at").trim(),
                        sourceEvidenceCount = row.optInt("source_evidence_count", 0).coerceAtLeast(0),
                        latestSourceEvidenceFileName = row.optString("latest_source_evidence_file_name").trim(),
                        latestSourceEvidenceVerifiedAt = row.optString("latest_source_evidence_verified_at").trim()
                    )
                )
            }
        }
        return OwnStatementImportHistoryPage(
            totalCount = payload.optInt("total_count", imports.size).coerceAtLeast(0),
            imports = imports
        )
    }


    override suspend fun exportStatementImport(importId: String, reason: String): OwnStatementExportSummary {
        require(importId.isNotBlank() && reason.trim().length in 3..500)
        val imported = fetchCollectionStatementImport(importId)
        require(imported.rows.isNotEmpty() && imported.rows.size <= 5000)
        val columns = listOf("row_number", "external_reference", "posted_at", "description", "amount", "match_status", "candidate_collection_id", "candidate_remaining_amount")
        fun csv(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
        val output = buildString {
            append(columns.joinToString(",")).append("\r\n")
            imported.rows.sortedBy { it.rowNumber }.forEach { row ->
                val values = listOf(
                    row.rowNumber.toString(), row.externalReference, row.postedAt, row.description,
                    row.amount.toPlainString(), row.matchStatus, row.candidateCollectionId.orEmpty(),
                    row.candidateRemainingAmount?.toPlainString().orEmpty()
                )
                append(values.joinToString(",") { csv(it) }).append("\r\n")
            }
        }
        val bytes = output.toByteArray(Charsets.UTF_8)
        require(bytes.size in 1..(20 * 1024 * 1024)) { "Statement export must not exceed 20 MB." }
        val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        val requestId = java.util.UUID.randomUUID().toString()
        val actorId = actor()?.trim().orEmpty()
        require(actorId.isNotBlank()) { "Finance actor identity is unavailable." }
        val safeImport = importId.replace(Regex("[^A-Za-z0-9_-]"), "").take(48)
        val fileName = "own-statement-$safeImport.csv"
        val objectPath = "own-statement-exports/$actorId/$requestId.csv"
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }
        val upload = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/storage/v1/object/own-collection-statement-exports/$encodedPath",
                headers = mapOf("Content-Type" to "text/csv", "x-upsert" to "false", "cache-control" to "private, max-age=0"),
                bodyBytes = bytes
            )
        )
        requireSuccess(upload.statusCode)
        val scope = JSONObject()
            .put("import_id", imported.importId)
            .put("settlement_channel", imported.settlementChannel)
            .put("provider", imported.provider)
            .put("account_reference", imported.accountReference)
            .put("source_file_name", imported.sourceFileName)
            .put("source_sha256", imported.sourceSha256)
            .put("row_count", imported.rows.size)
            .put("columns", JSONArray(columns))
            .put("sort", "row_number_ascending")
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_statement_export_event",
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_import_id", importId)
                    .put("p_scope_snapshot", scope)
                    .put("p_reason", reason.trim())
                    .put("p_file_name", fileName)
                    .put("p_content_sha256", sha256)
                    .put("p_byte_size", bytes.size)
                    .put("p_csv_row_count", imported.rows.size)
                    .put("p_storage_object_path", objectPath)
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        return OwnStatementExportSummary(
            exportId = payload.optString("export_id"),
            importId = importId,
            scopeSnapshot = scope.toString(),
            reason = reason.trim(),
            fileName = fileName,
            contentSha256 = sha256,
            byteSize = bytes.size.toLong(),
            csvRowCount = imported.rows.size,
            actorId = actorId,
            createdAt = payload.optString("created_at")
        )
    }

    override suspend fun fetchStatementExportHistory(
        importId: String?, offset: Int, limit: Int
    ): OwnStatementExportHistoryPage {
        require(importId == null || importId.isNotBlank())
        require(offset in 0..100000 && limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_list_own_statement_export_events",
                body = JSONObject()
                    .put("p_import_id", importId ?: JSONObject.NULL)
                    .put("p_offset", offset)
                    .put("p_limit", limit)
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        val rows = payload.optJSONArray("exports") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("export_id").trim()
                if (id.isBlank()) continue
                add(OwnStatementExportSummary(
                    exportId = id,
                    importId = row.optString("import_id"),
                    scopeSnapshot = row.optJSONObject("scope_snapshot")?.toString().orEmpty(),
                    reason = row.optString("reason"),
                    fileName = row.optString("file_name"),
                    contentSha256 = row.optString("content_sha256"),
                    byteSize = row.optLong("byte_size").coerceAtLeast(0),
                    csvRowCount = row.optInt("csv_row_count").coerceAtLeast(0),
                    actorId = row.optString("actor_id"),
                    createdAt = row.optString("created_at")
                ))
            }
        }
        return OwnStatementExportHistoryPage(payload.optInt("total_count", items.size).coerceAtLeast(0), items)
    }

    override suspend fun createStatementExportSignedUrl(exportId: String): Pair<String, String> {
        require(exportId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_statement_export_download",
                body = JSONObject().put("p_export_id", exportId).toString()
            )
        )
        requireSuccess(response.statusCode)
        val metadata = JSONObject(response.body)
        val path = metadata.optString("storage_object_path").trim()
        require(path.startsWith("own-statement-exports/") && !path.contains(".."))
        val encodedPath = path.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }
        val signed = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/storage/v1/object/sign/own-collection-statement-exports/$encodedPath",
                body = JSONObject().put("expiresIn", 120).toString()
            )
        )
        requireSuccess(signed.statusCode)
        val url = JSONObject(signed.body).optString("signedURL").trim()
        require(url.isNotBlank()) { "Temporary statement export link is unavailable." }
        return metadata.optString("file_name") to url
    }

    override suspend fun fetchStatementCollisionGroup(statementRowId: String): OwnStatementCollisionGroup {
        require(statementRowId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_statement_collision_group",
                body = JSONObject().put("p_statement_row_id", statementRowId).toString()
            )
        )
        requireSuccess(response.statusCode)
        return mapStatementCollisionGroup(JSONObject(response.body))
    }

    override suspend fun resolveStatementCollision(
        requestId: String,
        statementRowId: String,
        reason: String,
        evidenceReference: String
    ): OwnStatementCollisionGroup = submitStatementCollisionDecision(
        "/rest/v1/rpc/admin_resolve_own_statement_collision",
        requestId, statementRowId, reason, evidenceReference
    )

    override suspend fun reverseStatementCollisionResolution(
        requestId: String,
        statementRowId: String,
        reason: String,
        evidenceReference: String
    ): OwnStatementCollisionGroup = submitStatementCollisionDecision(
        "/rest/v1/rpc/admin_reverse_own_statement_collision_resolution",
        requestId, statementRowId, reason, evidenceReference
    )

    private suspend fun submitStatementCollisionDecision(
        path: String,
        requestId: String,
        statementRowId: String,
        reason: String,
        evidenceReference: String
    ): OwnStatementCollisionGroup {
        require(runCatching { java.util.UUID.fromString(requestId) }.isSuccess)
        require(statementRowId.isNotBlank() && reason.isNotBlank() && reason.length <= 1000)
        require(evidenceReference.isNotBlank() && evidenceReference.length <= 500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = path,
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_statement_row_id", statementRowId)
                    .put("p_reason", reason.trim())
                    .put("p_evidence_reference", evidenceReference.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return mapStatementCollisionGroup(JSONObject(response.body))
    }

    private fun mapStatementCollisionGroup(payload: JSONObject): OwnStatementCollisionGroup {
        val sourceRows = payload.optJSONArray("rows") ?: JSONArray()
        val rows = buildList {
            for (index in 0 until sourceRows.length()) {
                val row = sourceRows.optJSONObject(index) ?: continue
                val id = row.optString("row_id").trim()
                if (id.isBlank()) continue
                val candidateId = row.optString("candidate_collection_id").trim()
                    .takeIf { it.isNotBlank() && it != "null" }
                val remaining = if (row.has("candidate_remaining_amount") && !row.isNull("candidate_remaining_amount")) {
                    runCatching { BigDecimal(row.get("candidate_remaining_amount").toString()) }.getOrNull()
                } else null
                add(
                    OwnStatementCollisionRow(
                        rowId = id,
                        importId = row.optString("import_id").trim(),
                        sourceFileName = row.optString("source_file_name").trim(),
                        settlementChannel = row.optString("settlement_channel").trim(),
                        provider = row.optString("provider").trim(),
                        accountReference = row.optString("account_reference").trim(),
                        rowNumber = row.optInt("row_number", 0),
                        externalReference = row.optString("external_reference").trim(),
                        statementAmount = BigDecimal(row.opt("statement_amount").toString()),
                        postedAt = row.optString("posted_at").trim(),
                        matchStatus = row.optString("match_status").trim(),
                        candidateCollectionId = candidateId,
                        candidateRemainingAmount = remaining,
                        importedAt = row.optString("imported_at").trim(),
                        detectedAt = row.optString("detected_at").trim()
                    )
                )
            }
        }
        val eventRows = payload.optJSONArray("resolution_events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnStatementCollisionResolutionEvent(
                        eventId = id,
                        eventType = event.optString("event_type").trim(),
                        canonicalStatementRowId = event.optString("canonical_statement_row_id").trim()
                            .takeIf { it.isNotBlank() && it != "null" },
                        evidenceId = event.optString("evidence_id").trim().takeIf { it.isNotBlank() && it != "null" },
                        reason = event.optString("reason").trim(),
                        evidenceReference = event.optString("evidence_reference").trim(),
                        actorId = event.optString("actor_id").trim(),
                        createdAt = event.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnStatementCollisionGroup(
            groupFingerprint = payload.optString("group_fingerprint").trim(),
            isResolved = payload.optBoolean("is_resolved", false),
            canonicalStatementRowId = payload.optString("canonical_statement_row_id").trim()
                .takeIf { it.isNotBlank() && it != "null" },
            resolutionEvents = events,
            rows = rows
        )
    }


    override suspend fun uploadStatementEvidence(
        importId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        evidenceType: String,
        description: String,
        collisionGroupFingerprint: String?
    ): OwnStatementEvidence {
        require(importId.isNotBlank())
        require(bytes.isNotEmpty() && bytes.size <= 10 * 1024 * 1024) {
            "Evidence file ১০ MB-এর মধ্যে হতে হবে।"
        }
        require(mimeType in setOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain")) {
            "শুধু PDF, JPEG, PNG, WebP অথবা CSV evidence গ্রহণযোগ্য।"
        }
        require(evidenceType in setOf("statement_document", "transaction_receipt", "collision_support", "other"))
        require(description.length <= 2000)
        require(collisionGroupFingerprint == null || collisionGroupFingerprint.matches(Regex("[0-9a-f]{32}")))

        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80).ifBlank { "evidence" }
        require(safeName.length <= 80)
        val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        val requestMaterial = listOf(importId, sha256, safeName, evidenceType, collisionGroupFingerprint.orEmpty())
            .joinToString("|")
        val requestId = java.util.UUID.nameUUIDFromBytes(requestMaterial.toByteArray(Charsets.UTF_8)).toString()
        val objectPath = "own-statements/$importId/$sha256-$safeName"
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }

        val upload = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/storage/v1/object/own-collection-statement-evidence/$encodedPath",
                headers = mapOf(
                    "Content-Type" to mimeType,
                    "x-upsert" to "false",
                    "cache-control" to "private, max-age=0"
                ),
                bodyBytes = bytes
            )
        )
        // Supabase Storage reports an existing object as HTTP 400 with statusCode 409
        // in its JSON body on current REST versions. Reconcile that deterministic path.
        val existingObject = upload.statusCode == 409 ||
            (upload.statusCode == 400 && (
                upload.body.contains("already exists", ignoreCase = true) ||
                    upload.body.contains("\"statusCode\":\"409\"")
            ))
        if (upload.statusCode !in 200..299 && !existingObject) {
            throw SupabaseHttpException(upload.statusCode, "Private statement evidence upload সম্পন্ন হয়নি।")
        }

        val verified = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/functions/v1/own-statement-evidence-verify",
                body = JSONObject()
                    .put("request_id", requestId)
                    .put("import_id", importId)
                    .put("storage_object_path", objectPath)
                    .put("file_name", safeName)
                    .put("mime_type", mimeType)
                    .put("sha256", sha256)
                    .put("evidence_type", evidenceType)
                    .put("description", description.trim())
                    .put("collision_group_fingerprint", collisionGroupFingerprint ?: JSONObject.NULL)
                    .toString()
            )
        )
        if (verified.statusCode !in 200..299) {
            throw SupabaseHttpException(verified.statusCode, "Evidence SHA-256 verification বা registration সম্পন্ন হয়নি। একই file দিয়ে retry করুন।")
        }
        val evidence = JSONObject(verified.body).optJSONObject("evidence")
            ?: throw IOException("Evidence verification response is incomplete.")
        return mapStatementEvidence(evidence)
    }

    override suspend fun fetchStatementEvidence(importId: String): List<OwnStatementEvidence> {
        require(importId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_statement_evidence",
                body = JSONObject().put("p_import_id", importId).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONObject(response.body).optJSONArray("evidence") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                rows.optJSONObject(index)?.let { add(mapStatementEvidence(it)) }
            }
        }
    }

    override suspend fun createStatementEvidenceSignedUrl(objectPath: String): String {
        require(objectPath.startsWith("own-statements/") && !objectPath.contains(".."))
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/storage/v1/object/sign/own-collection-statement-evidence/$encodedPath",
                body = JSONObject().put("expiresIn", 120).toString()
            )
        )
        requireSuccess(response.statusCode)
        val signed = JSONObject(response.body).optString("signedURL").trim()
        require(signed.isNotBlank()) { "Temporary evidence link response is incomplete." }
        return signed
    }

    private fun mapStatementEvidence(row: JSONObject): OwnStatementEvidence {
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnStatementEvidenceEvent(
                        eventId = id,
                        eventType = event.optString("event_type").trim(),
                        previousStatus = event.optString("previous_status").trim(),
                        newStatus = event.optString("new_status").trim(),
                        note = event.optString("note").trim(),
                        actorId = event.optString("actor_id").trim(),
                        createdAt = event.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnStatementEvidence(
            evidenceId = row.optString("evidence_id").trim(),
            importId = row.optString("import_id").trim(),
            collisionGroupFingerprint = row.optString("collision_group_fingerprint").trim()
                .takeIf { it.isNotBlank() && it != "null" },
            evidenceType = row.optString("evidence_type").trim(),
            fileName = row.optString("file_name").trim(),
            mimeType = row.optString("mime_type").trim(),
            byteSize = row.optLong("byte_size", 0L).coerceAtLeast(0L),
            sha256 = row.optString("sha256").trim(),
            storageObjectPath = row.optString("storage_object_path").trim(),
            description = row.optString("description").trim(),
            sha256VerifiedAt = row.optString("sha256_verified_at").trim(),
            submittedBy = row.optString("submitted_by").trim(),
            createdAt = row.optString("created_at").trim(),
            status = row.optString("status", "submitted").trim(),
            archivedAt = row.optString("archived_at").trim(),
            events = events
        )
    }

    override suspend fun reviewStatementEvidence(
        requestId: String,
        evidenceId: String,
        expectedStatus: String,
        decision: String,
        reason: String
    ) {
        require(decision in setOf("accepted", "rejected") && expectedStatus == "submitted")
        require(reason.trim().length in 4..2000)
        changeStatementEvidenceStatus(
            "/rest/v1/rpc/admin_review_own_statement_evidence",
            JSONObject().put("p_request_id", requestId).put("p_evidence_id", evidenceId)
                .put("p_expected_status", expectedStatus).put("p_decision", decision)
                .put("p_reason", reason.trim())
        )
    }

    override suspend fun archiveStatementEvidence(
        requestId: String,
        evidenceId: String,
        expectedStatus: String,
        reason: String
    ) {
        require(expectedStatus in setOf("accepted", "rejected") && reason.trim().length in 10..2000)
        changeStatementEvidenceStatus(
            "/rest/v1/rpc/admin_archive_own_statement_evidence",
            JSONObject().put("p_request_id", requestId).put("p_evidence_id", evidenceId)
                .put("p_expected_status", expectedStatus).put("p_reason", reason.trim())
        )
    }

    override suspend fun restoreStatementEvidence(requestId: String, evidenceId: String, reason: String) {
        require(reason.trim().length in 10..2000)
        changeStatementEvidenceStatus(
            "/rest/v1/rpc/admin_restore_own_statement_evidence",
            JSONObject().put("p_request_id", requestId).put("p_evidence_id", evidenceId)
                .put("p_reason", reason.trim())
        )
    }

    private suspend fun changeStatementEvidenceStatus(path: String, body: JSONObject) {
        require(runCatching { java.util.UUID.fromString(body.optString("p_request_id")) }.isSuccess)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest("POST", path, body.toString())
        )
        requireSuccess(response.statusCode)
    }

    override suspend fun fetchStatementEvidenceRetentionPolicy(): OwnStatementEvidenceRetentionPolicy {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest("POST", "/rest/v1/rpc/admin_get_own_statement_evidence_retention_policy", "{}")
        )
        requireSuccess(response.statusCode)
        val root = JSONObject(response.body)
        val rawDays = root.opt("retention_days")
        val eventRows = root.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(index) ?: continue
                val id = event.optString("event_id").trim()
                if (id.isBlank()) continue
                val previous = event.opt("previous_retention_days")
                add(
                    OwnStatementEvidenceRetentionEvent(
                        eventId = id,
                        previousRetentionDays = if (previous is Number) previous.toInt() else null,
                        newRetentionDays = event.optInt("new_retention_days", 0),
                        reason = event.optString("reason").trim(),
                        actorId = event.optString("actor_id").trim(),
                        createdAt = event.optString("created_at").trim()
                    )
                )
            }
        }
        return OwnStatementEvidenceRetentionPolicy(
            configured = root.optBoolean("configured"),
            retentionDays = if (rawDays is Number) rawDays.toInt() else null,
            updatedAt = root.optString("updated_at").trim(),
            updatedBy = root.optString("updated_by").trim(),
            changeReason = root.optString("change_reason").trim(),
            events = events,
            automaticDeletionEnabled = root.optBoolean("automatic_deletion_enabled", false)
        )
    }

    override suspend fun setStatementEvidenceRetentionPolicy(
        requestId: String,
        retentionDays: Int,
        reason: String
    ) {
        require(runCatching { java.util.UUID.fromString(requestId) }.isSuccess)
        require(retentionDays in 1..36500 && reason.trim().length in 10..2000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/rest/v1/rpc/admin_set_own_statement_evidence_retention_policy",
                JSONObject().put("p_request_id", requestId)
                    .put("p_retention_days", retentionDays)
                    .put("p_reason", reason.trim()).toString()
            )
        )
        requireSuccess(response.statusCode)
    }


    override suspend fun fetchStatementDisputes(importId: String): List<OwnStatementDispute> {
        require(importId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/rest/v1/rpc/admin_get_own_statement_disputes",
                JSONObject().put("p_import_id", importId).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONObject(response.body).optJSONArray("disputes") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("dispute_id").trim()
                if (id.isBlank()) continue
                val eventRows = row.optJSONArray("events") ?: JSONArray()
                val events = buildList {
                    for (eventIndex in 0 until eventRows.length()) {
                        val event = eventRows.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("event_id").trim()
                        if (eventId.isBlank()) continue
                        add(
                            OwnStatementDisputeEvent(
                                eventId = eventId,
                                eventType = event.optString("event_type").trim(),
                                previousStatus = event.optString("previous_status").trim(),
                                newStatus = event.optString("new_status").trim(),
                                note = event.optString("note").trim(),
                                actorId = event.optString("actor_id").trim(),
                                createdAt = event.optString("created_at").trim()
                            )
                        )
                    }
                }
                val evidenceRows = row.optJSONArray("evidence") ?: JSONArray()
                val evidence = buildList {
                    for (evidenceIndex in 0 until evidenceRows.length()) {
                        val item = evidenceRows.optJSONObject(evidenceIndex) ?: continue
                        val linkId = item.optString("link_id").trim()
                        if (linkId.isBlank()) continue
                        add(
                            OwnStatementDisputeEvidence(
                                linkId = linkId,
                                evidenceId = item.optString("evidence_id").trim(),
                                fileName = item.optString("file_name").trim(),
                                evidenceType = item.optString("evidence_type").trim(),
                                sha256 = item.optString("sha256").trim(),
                                note = item.optString("note").trim(),
                                linkedBy = item.optString("linked_by").trim(),
                                linkedAt = item.optString("linked_at").trim()
                            )
                        )
                    }
                }
                add(
                    OwnStatementDispute(
                        disputeId = id,
                        importId = row.optString("import_id").trim(),
                        statementRowId = row.optString("statement_row_id").trim(),
                        collectionId = row.optString("collection_id").trim().takeIf { it.isNotBlank() && it != "null" },
                        disputeType = row.optString("dispute_type").trim(),
                        subject = row.optString("subject").trim(),
                        description = row.optString("description").trim(),
                        openedBy = row.optString("opened_by").trim(),
                        openedAt = row.optString("opened_at").trim(),
                        status = row.optString("status", "open").trim(),
                        events = events,
                        evidence = evidence
                    )
                )
            }
        }
    }

    override suspend fun fetchStatementDisputeQueue(
        query: String,
        status: String,
        disputeType: String,
        priority: String,
        slaFilter: String,
        offset: Int,
        limit: Int
    ): OwnStatementDisputeQueuePage {
        require(query.length <= 120 && offset >= 0 && limit in 1..100)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            "POST", "/rest/v1/rpc/admin_get_own_statement_dispute_queue",
            JSONObject().put("p_query", query.trim()).put("p_status", status)
                .put("p_dispute_type", disputeType).put("p_priority", priority)
                .put("p_sla_filter", slaFilter).put("p_offset", offset).put("p_limit", limit).toString()
        ))
        requireSuccess(response.statusCode)
        val root = JSONObject(response.body)
        val rows = root.optJSONArray("rows") ?: JSONArray()
        return OwnStatementDisputeQueuePage(
            totalCount = root.optInt("total_count"),
            rows = buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.optJSONObject(index) ?: continue
                    add(OwnStatementDisputeQueueItem(
                        disputeId = row.optString("dispute_id"), importId = row.optString("import_id"),
                        statementRowId = row.optString("statement_row_id"),
                        collectionId = row.optString("collection_id").takeIf { it.isNotBlank() && it != "null" },
                        disputeType = row.optString("dispute_type"), subject = row.optString("subject"),
                        description = row.optString("description"), openedAt = row.optString("opened_at"),
                        status = row.optString("status"), assigneeId = row.optString("assignee_id").takeIf { it.isNotBlank() && it != "null" },
                        priority = row.optString("priority", "normal"),
                        slaDueAt = row.optString("sla_due_at").takeIf { it.isNotBlank() && it != "null" },
                        escalationLevel = row.optInt("escalation_level"), version = row.optLong("version")
                    ))
                }
            }
        )
    }

    override suspend fun fetchStatementDisputeWorkflow(disputeId: String): OwnStatementDisputeWorkflowSnapshot {
        require(disputeId.isNotBlank())
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            "POST", "/rest/v1/rpc/admin_get_own_statement_dispute_workflow",
            JSONObject().put("p_dispute_id", disputeId).toString()
        ))
        requireSuccess(response.statusCode)
        val root = JSONObject(response.body)
        val eventRows = root.optJSONArray("events") ?: JSONArray()
        return OwnStatementDisputeWorkflowSnapshot(
            disputeId = disputeId,
            assigneeId = root.optString("assignee_id").takeIf { it.isNotBlank() && it != "null" },
            priority = root.optString("priority", "normal"),
            slaDueAt = root.optString("sla_due_at").takeIf { it.isNotBlank() && it != "null" },
            escalationLevel = root.optInt("escalation_level"),
            version = root.optLong("version"),
            events = buildList {
                for (index in 0 until eventRows.length()) {
                    val row = eventRows.optJSONObject(index) ?: continue
                    add(OwnStatementDisputeWorkflowEvent(
                        id = row.optString("id"), eventType = row.optString("event_type"),
                        actorId = row.optString("actor_id"), reason = row.optString("reason"),
                        beforeStateJson = row.optJSONObject("before_state")?.toString() ?: "{}",
                        afterStateJson = row.optJSONObject("after_state")?.toString() ?: "{}",
                        createdAt = row.optString("created_at")
                    ))
                }
            }
        )
    }

    override suspend fun updateStatementDisputeWorkflow(
        disputeId: String,
        assigneeId: String?,
        assignToMe: Boolean,
        priority: String?,
        slaDueAt: String?,
        setSla: Boolean,
        escalate: Boolean,
        expectedVersion: Long,
        reason: String
    ): OwnStatementDisputeWorkflowSnapshot {
        require(disputeId.isNotBlank() && expectedVersion >= 0 && reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            "POST", "/rest/v1/rpc/admin_update_own_statement_dispute_workflow",
            JSONObject().put("p_dispute_id", disputeId)
                .put("p_assignee_id", assigneeId ?: JSONObject.NULL)
                .put("p_assign_to_me", assignToMe)
                .put("p_priority", priority ?: JSONObject.NULL)
                .put("p_sla_due_at", slaDueAt ?: JSONObject.NULL)
                .put("p_set_sla", setSla).put("p_escalate", escalate)
                .put("p_expected_version", expectedVersion).put("p_reason", reason.trim()).toString()
        ))
        requireSuccess(response.statusCode)
        return fetchStatementDisputeWorkflow(disputeId)
    }

    override suspend fun exportStatementDisputeManifest(disputeId: String, reason: String): String {
        require(disputeId.isNotBlank() && reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            "POST", "/rest/v1/rpc/admin_export_own_statement_dispute_manifest",
            JSONObject().put("p_dispute_id", disputeId).put("p_reason", reason.trim()).toString()
        ))
        requireSuccess(response.statusCode)
        return JSONObject(response.body).toString(2)
    }

    override suspend fun createStatementDispute(
        requestId: String,
        importId: String,
        statementRowId: String,
        collectionId: String?,
        disputeType: String,
        subject: String,
        description: String
    ) {
        require(runCatching { java.util.UUID.fromString(requestId) }.isSuccess)
        require(disputeType in setOf("duplicate_reference", "amount_mismatch", "missing_collection", "unrecognized_transaction", "fee_variance", "chargeback", "other"))
        require(subject.trim().length in 4..160 && description.trim().length in 10..4000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/rest/v1/rpc/admin_create_own_statement_dispute",
                JSONObject().put("p_request_id", requestId)
                    .put("p_import_id", importId)
                    .put("p_statement_row_id", statementRowId)
                    .put("p_collection_id", collectionId ?: JSONObject.NULL)
                    .put("p_dispute_type", disputeType)
                    .put("p_subject", subject.trim())
                    .put("p_description", description.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
    }

    override suspend fun updateStatementDispute(
        requestId: String,
        disputeId: String,
        expectedStatus: String,
        newStatus: String,
        reason: String
    ) {
        require(runCatching { java.util.UUID.fromString(requestId) }.isSuccess)
        require(expectedStatus in setOf("open", "under_review") && newStatus in setOf("under_review", "resolved", "rejected"))
        require(reason.trim().length in 4..4000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/rest/v1/rpc/admin_update_own_statement_dispute",
                JSONObject().put("p_request_id", requestId)
                    .put("p_dispute_id", disputeId)
                    .put("p_expected_status", expectedStatus)
                    .put("p_new_status", newStatus)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
    }

    override suspend fun attachStatementDisputeEvidence(
        requestId: String,
        disputeId: String,
        evidenceId: String,
        note: String
    ) {
        require(runCatching { java.util.UUID.fromString(requestId) }.isSuccess)
        require(disputeId.isNotBlank() && evidenceId.isNotBlank() && note.length <= 1000)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/rest/v1/rpc/admin_attach_own_statement_dispute_evidence",
                JSONObject().put("p_request_id", requestId)
                    .put("p_dispute_id", disputeId)
                    .put("p_evidence_id", evidenceId)
                    .put("p_note", note.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
    }

    private fun requireSuccess(status: Int) {
        if (status !in 200..299) throw SupabaseHttpException(status)
    }
}
