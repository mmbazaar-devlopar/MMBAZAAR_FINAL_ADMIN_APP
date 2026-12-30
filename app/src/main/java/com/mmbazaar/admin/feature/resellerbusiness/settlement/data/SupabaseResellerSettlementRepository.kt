package com.mmbazaar.admin.feature.resellerbusiness.settlement.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

class SupabaseResellerSettlementRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) {
    suspend fun load(): ResellerSettlementOverview {
        val response = rpc("admin_get_reseller_settlement_overview", "{}")
        val root = JSONObject(response)
        return ResellerSettlementOverview(
            resellers = root.array("resellers").objects().map { row ->
                ResellerSettlementReseller(
                    resellerId = row.requiredString("reseller_id"),
                    businessName = row.optString("business_name"),
                    phone = row.optString("contact_phone"),
                    unconfirmedMarginSnapshotTotal = row.decimal("unconfirmed_margin_snapshot_total"),
                    confirmedPayableTotal = row.decimal("confirmed_payable_total"),
                    allocatedToConfirmedPayables = row.decimal("allocated_to_confirmed_payables"),
                    outstandingConfirmedPayable = row.decimal("outstanding_confirmed_payable"),
                    overallocatedConfirmedPayable = row.decimal("overallocated_confirmed_payable"),
                    payoutRecordedTotal = row.decimal("payout_recorded_total"),
                    payoutUnallocatedTotal = row.decimal("payout_unallocated_total"),
                    payableRecordCount = row.int("payable_record_count"),
                    payoutRecordCount = row.int("payout_record_count")
                )
            },
            payables = root.array("payables").objects().map { row ->
                ResellerSettlementPayable(
                    id = row.requiredString("id"),
                    orderId = row.requiredString("order_id"),
                    resellerId = row.requiredString("reseller_id"),
                    marginSnapshotAmount = row.decimal("margin_snapshot_amount"),
                    payableConfirmed = row.optBoolean("payable_confirmed"),
                    payableConfirmedAt = row.optString("payable_confirmed_at"),
                    note = row.optString("note"),
                    createdAt = row.optString("created_at"),
                    allocatedAmount = row.decimal("allocated_amount"),
                    remainingAmount = row.decimal("remaining_amount")
                )
            },
            payouts = root.array("payouts").objects().map { row ->
                ResellerSettlementPayout(
                    id = row.requiredString("id"),
                    resellerId = row.requiredString("reseller_id"),
                    amount = row.decimal("amount"),
                    method = row.optString("method"),
                    transactionReference = row.optString("transaction_ref"),
                    paidAt = row.optString("paid_at"),
                    note = row.optString("note"),
                    allocatedAmount = row.decimal("allocated_amount"),
                    unallocatedAmount = row.decimal("unallocated_amount")
                )
            },
            payableRecordCount = root.int("payable_record_count"),
            payoutRecordCount = root.int("payout_record_count"),
            payablesTruncated = root.optBoolean("payables_truncated"),
            payoutsTruncated = root.optBoolean("payouts_truncated"),
            generatedAt = root.optString("generated_at")
        )
    }

    suspend fun loadDisputes(): ResellerSettlementDisputePage {
        val root = JSONObject(rpc("admin_get_reseller_settlement_disputes", "{}"))
        return ResellerSettlementDisputePage(
            disputes = root.array("disputes").objects().map { row ->
                ResellerSettlementDispute(
                    id = row.requiredString("id"),
                    resellerId = row.requiredString("reseller_id"),
                    resellerName = row.optString("reseller_name"),
                    payableId = row.optString("payable_id"),
                    payoutId = row.optString("payout_id"),
                    subject = row.requiredString("subject"),
                    description = row.optString("description"),
                    status = row.requiredString("status"),
                    resolutionNote = row.optString("resolution_note"),
                    submittedBy = row.optString("submitted_by"),
                    reviewedBy = row.optString("reviewed_by"),
                    reviewedAt = row.optString("reviewed_at"),
                    createdAt = row.optString("created_at"),
                    events = row.array("events").objects().map { event ->
                        ResellerSettlementDisputeEvent(
                            id = event.requiredString("id"),
                            eventType = event.requiredString("event_type"),
                            previousStatus = event.optString("previous_status"),
                            newStatus = event.requiredString("new_status"),
                            note = event.optString("note"),
                            actorId = event.optString("actor_id"),
                            createdAt = event.optString("created_at")
                        )
                    },
                    archivedAt = row.optString("archived_at"),
                    archivedBy = row.optString("archived_by"),
                    archiveReason = row.optString("archive_reason")
                )
            },
            recordCount = root.int("record_count"),
            truncated = root.optBoolean("truncated"),
            generatedAt = root.optString("generated_at")
        )
    }


    suspend fun recordPayout(
        requestId: String,
        resellerId: String,
        amount: BigDecimal,
        method: String,
        transactionReference: String,
        note: String
    ) {
        require(runCatching { java.util.UUID.fromString(requestId) }.isSuccess)
        require(runCatching { java.util.UUID.fromString(resellerId) }.isSuccess)
        require(amount > BigDecimal.ZERO && amount.scale() <= 2)
        require(method.trim().length in 1..80)
        require(transactionReference.trim().length <= 200 && note.trim().length <= 2000)
        rpc(
            "admin_record_reseller_payout_v2",
            JSONObject()
                .put("p_request_id", requestId)
                .put("p_reseller_id", resellerId)
                .put("p_amount", amount.toPlainString())
                .put("p_method", method.trim())
                .put("p_transaction_ref", transactionReference.trim())
                .put("p_note", note.trim())
                .toString()
        )
    }

    suspend fun allocatePayout(
        requestId: String,
        payoutId: String,
        payableId: String,
        amount: BigDecimal
    ) {
        require(runCatching { java.util.UUID.fromString(requestId) }.isSuccess)
        require(runCatching { java.util.UUID.fromString(payoutId) }.isSuccess)
        require(runCatching { java.util.UUID.fromString(payableId) }.isSuccess)
        require(amount > BigDecimal.ZERO && amount.scale() <= 2)
        rpc(
            "admin_allocate_reseller_payout_v2",
            JSONObject()
                .put("p_request_id", requestId)
                .put("p_payout_id", payoutId)
                .put("p_payable_id", payableId)
                .put("p_amount", amount.toPlainString())
                .toString()
        )
    }

    suspend fun submitDispute(payableId: String?, payoutId: String?, subject: String, description: String) {
        require((payableId == null) xor (payoutId == null)) { "একটি payable অথবা payout record নির্বাচন করুন।" }
        require(subject.trim().length in 4..160) { "বিষয় ৪ থেকে ১৬০ অক্ষরের মধ্যে দিন।" }
        require(description.trim().length in 10..4000) { "বিস্তারিত ১০ থেকে ৪০০০ অক্ষরের মধ্যে দিন।" }
        val body = JSONObject()
            .put("p_payable_id", orgJsonNull(payableId))
            .put("p_payout_id", orgJsonNull(payoutId))
            .put("p_subject", subject.trim())
            .put("p_description", description.trim())
        rpc("reseller_submit_settlement_dispute", body.toString())
    }

    suspend fun updateDispute(id: String, expectedStatus: String, newStatus: String, reason: String = "") {
        require(newStatus in setOf("under_review","resolved","rejected"))
        if (newStatus in setOf("resolved","rejected")) {
            require(reason.trim().length >= 4) { "সিদ্ধান্তের কারণ কমপক্ষে ৪ অক্ষরের হতে হবে।" }
        }
        val body = JSONObject()
            .put("p_dispute_id", id)
            .put("p_expected_status", expectedStatus)
            .put("p_new_status", newStatus)
            .put("p_resolution_note", reason.trim())
        rpc("admin_update_reseller_settlement_dispute", body.toString())
    }


    suspend fun loadEvidenceReviewPolicy(
        offset: Int = 0,
        limit: Int = 50,
        status: String = "all",
        search: String = ""
    ): ResellerPayoutEvidenceReviewPolicy {
        require(offset >= 0 && limit in 1..100)
        require(status in setOf("all","submitted","accepted","rejected"))
        val root = JSONObject(rpc("admin_get_reseller_payout_evidence_review_policy", JSONObject()
            .put("p_offset", offset)
            .put("p_limit", limit)
            .put("p_status", status)
            .put("p_search", search.trim().take(120))
            .toString()))
        val days = root.opt("review_after_days")
        return ResellerPayoutEvidenceReviewPolicy(
            configured = root.optBoolean("configured"),
            reviewAfterDays = if (days is Number) days.toInt() else null,
            reviewDueCount = root.optInt("review_due_count", 0),
            updatedAt = root.optString("updated_at"),
            updatedBy = root.optString("updated_by"),
            changeReason = root.optString("change_reason"),
            generatedAt = root.optString("generated_at"),
            notice = root.optString("policy_notice"),
            reviewQueueOffset = root.optInt("review_queue_offset", offset),
            reviewQueueLimit = root.optInt("review_queue_limit", limit),
            reviewQueueHasMore = root.optBoolean("review_queue_has_more"),
            reviewStatusFilter = root.optString("review_status_filter", status),
            reviewSearch = root.optString("review_search", search),
            policyEvents = root.optJSONArray("policy_events")?.let { events ->
                (0 until events.length()).map { index ->
                    val event = events.getJSONObject(index)
                    val previous = event.opt("previous_review_after_days")
                    ResellerPayoutEvidenceReviewPolicyEvent(
                        id = event.requiredString("id"),
                        previousReviewAfterDays = if (previous is Number) previous.toInt() else null,
                        newReviewAfterDays = event.optInt("new_review_after_days"),
                        reason = event.optString("reason"),
                        actorId = event.optString("actor_id"),
                        createdAt = event.optString("created_at")
                    )
                }
            }.orEmpty(),
            reviewQueue = root.optJSONArray("review_queue")?.let { queue ->
                (0 until queue.length()).map { index ->
                    val row = queue.getJSONObject(index)
                    ResellerPayoutEvidenceReviewQueueItem(
                        evidenceId = row.requiredString("id"),
                        payoutId = row.requiredString("payout_id"),
                        resellerId = row.requiredString("reseller_id"),
                        resellerName = row.optString("reseller_name"),
                        evidenceType = row.optString("evidence_type"),
                        status = row.optString("status"),
                        createdAt = row.optString("created_at"),
                        ageDays = row.optInt("age_days")
                    )
                }
            }.orEmpty()
        )
    }

    suspend fun setEvidenceReviewPolicy(days: Int, reason: String) {
        require(days in 1..36500) { "Review threshold ১ থেকে ৩৬,৫০০ দিনের মধ্যে হতে হবে।" }
        require(reason.trim().length >= 10) { "Policy change reason কমপক্ষে ১০ অক্ষরের হতে হবে।" }
        rpc("admin_set_reseller_payout_evidence_review_policy", JSONObject()
            .put("p_review_after_days", days)
            .put("p_reason", reason.trim())
            .toString())
    }

    suspend fun loadPayoutEvidence(): ResellerPayoutEvidencePage {
        val root = JSONObject(rpc("admin_get_reseller_payout_evidence", "{}"))
        return ResellerPayoutEvidencePage(
            evidence = root.array("evidence").objects().map { row ->
                ResellerPayoutEvidence(
                    id = row.requiredString("id"),
                    payoutId = row.requiredString("payout_id"),
                    resellerId = row.requiredString("reseller_id"),
                    resellerName = row.optString("reseller_name"),
                    evidenceType = row.requiredString("evidence_type"),
                    referenceValue = row.requiredString("reference_value"),
                    description = row.optString("description"),
                    storageObjectPath = row.optString("storage_object_path"),
                    status = row.requiredString("status"),
                    submittedBy = row.optString("submitted_by"),
                    reviewedBy = row.optString("reviewed_by"),
                    reviewedAt = row.optString("reviewed_at"),
                    reviewNote = row.optString("review_note"),
                    createdAt = row.optString("created_at"),
                    events = row.array("events").objects().map { event ->
                        ResellerPayoutEvidenceEvent(
                            id = event.requiredString("id"),
                            eventType = event.requiredString("event_type"),
                            previousStatus = event.optString("previous_status"),
                            newStatus = event.requiredString("new_status"),
                            note = event.optString("note"),
                            actorId = event.optString("actor_id"),
                            createdAt = event.optString("created_at")
                        )
                    }
                )
            },
            recordCount = root.int("record_count"),
            truncated = root.optBoolean("truncated"),
            generatedAt = root.optString("generated_at")
        )
    }


    suspend fun uploadPayoutEvidenceFile(
        payoutId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String {
        require(bytes.isNotEmpty() && bytes.size <= 10 * 1024 * 1024) { "Evidence file ১০ MB-এর মধ্যে হতে হবে।" }
        require(mimeType in setOf("application/pdf","image/jpeg","image/png","image/webp")) {
            "শুধু PDF, JPEG, PNG অথবা WebP evidence গ্রহণযোগ্য।"
        }
        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80).ifBlank { "evidence" }
        val objectPath = "reseller-payouts/$payoutId/${java.util.UUID.randomUUID()}-$safeName"
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/storage/v1/object/reseller-payout-evidence/$encodedPath",
                headers = mapOf(
                    "Content-Type" to mimeType,
                    "x-upsert" to "false",
                    "cache-control" to "private, max-age=0"
                ),
                bodyBytes = bytes
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Private evidence upload সম্পন্ন হয়নি (HTTP ${response.statusCode})।")
        }
        return objectPath
    }

    suspend fun deletePayoutEvidenceFile(objectPath: String) {
        require(objectPath.startsWith("reseller-payouts/") && !objectPath.contains(".."))
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "DELETE",
                pathAndQuery = "/storage/v1/object/reseller-payout-evidence/$encodedPath"
            )
        )
        if (response.statusCode !in 200..299 && response.statusCode != 404) {
            throw SupabaseHttpException(response.statusCode, "Unregistered private evidence object cleanup সম্পন্ন হয়নি (HTTP ${response.statusCode})।")
        }
    }

    suspend fun createPayoutEvidenceSignedUrl(objectPath: String): String {
        require(objectPath.startsWith("reseller-payouts/") && !objectPath.contains(".."))
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/storage/v1/object/sign/reseller-payout-evidence/$encodedPath",
                body = JSONObject().put("expiresIn", 120).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Evidence-এর temporary access link তৈরি হয়নি।")
        }
        val signed = JSONObject(response.body).optString("signedURL")
        require(signed.isNotBlank()) { "Storage signed URL response is incomplete." }
        return signed
    }

    suspend fun registerPayoutEvidence(
        payoutId: String,
        evidenceType: String,
        referenceValue: String,
        description: String,
        privateObjectPath: String
    ) {
        require(evidenceType in setOf("bank_transfer","mobile_financial_service","cash_receipt","gateway_reference","other"))
        require(referenceValue.trim().length in 3..240) { "প্রমাণের reference ৩ থেকে ২৪০ অক্ষরের মধ্যে দিন।" }
        require(description.length <= 2000) { "বিবরণ ২০০০ অক্ষরের মধ্যে রাখুন।" }
        val path = privateObjectPath.trim()
        require(path.isEmpty() || (
            path.startsWith("reseller-payouts/$payoutId/") &&
                !path.startsWith("/") && !path.contains("..") &&
                !path.startsWith("http://") && !path.startsWith("https://")
        )) { "শুধু payout-এর private storage object path দিন; public URL নয়।" }
        rpc("admin_register_reseller_payout_evidence", JSONObject()
            .put("p_payout_id", payoutId)
            .put("p_evidence_type", evidenceType)
            .put("p_reference_value", referenceValue.trim())
            .put("p_description", description.trim())
            .put("p_storage_object_path", path)
            .toString())
    }

    suspend fun reviewPayoutEvidence(id: String, expectedStatus: String, decision: String, reason: String) {
        require(expectedStatus == "submitted" && decision in setOf("accepted","rejected"))
        require(reason.trim().length >= 4) { "Review reason কমপক্ষে ৪ অক্ষরের হতে হবে।" }
        rpc("admin_review_reseller_payout_evidence", JSONObject()
            .put("p_evidence_id", id)
            .put("p_expected_status", expectedStatus)
            .put("p_decision", decision)
            .put("p_review_note", reason.trim())
            .toString())
    }

    suspend fun archivePayoutEvidence(id: String, expectedStatus: String, reason: String) {
        require(expectedStatus in setOf("accepted","rejected"))
        require(reason.trim().length >= 10) { "Archive reason কমপক্ষে ১০ অক্ষরের হতে হবে।" }
        rpc("admin_archive_reseller_payout_evidence", JSONObject()
            .put("p_evidence_id", id)
            .put("p_expected_status", expectedStatus)
            .put("p_reason", reason.trim())
            .toString())
    }

    suspend fun restorePayoutEvidence(id: String, reason: String) {
        require(reason.trim().length >= 10) { "Restore reason কমপক্ষে ১০ অক্ষরের হতে হবে।" }
        rpc("admin_restore_reseller_payout_evidence", JSONObject()
            .put("p_evidence_id", id)
            .put("p_reason", reason.trim())
            .toString())
    }

    suspend fun loadStatement(resellerId: String, from: String = "", to: String = ""): ResellerSettlementStatement {
        val root = JSONObject(rpc("admin_get_reseller_settlement_statement", JSONObject()
            .put("p_reseller_id", resellerId)
            .put("p_from", if (from.isBlank()) JSONObject.NULL else from)
            .put("p_to", if (to.isBlank()) JSONObject.NULL else to)
            .toString()))
        return ResellerSettlementStatement(
            resellerId = root.requiredString("reseller_id"),
            resellerName = root.requiredString("reseller_name"),
            entries = root.array("entries").objects().map { row ->
                ResellerSettlementStatementEntry(
                    entryAt = row.optString("entry_at"),
                    entryType = row.requiredString("entry_type"),
                    recordId = row.requiredString("record_id"),
                    reference = row.optString("reference"),
                    amount = row.decimal("amount"),
                    confirmed = row.optBoolean("confirmed"),
                    allocatedAmount = row.decimal("allocated_amount"),
                    description = row.optString("description")
                )
            },
            confirmedPayableTotal = root.decimal("confirmed_payable_total"),
            recordedPayoutTotal = root.decimal("recorded_payout_total"),
            recordCount = root.int("record_count"),
            generatedAt = root.optString("generated_at"),
            disclaimer = root.optString("disclaimer")
        )
    }

    private suspend fun rpc(name: String, body: String): String {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest("POST", "/rest/v1/rpc/$name", body)
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                when (response.statusCode) {
                    401,403 -> "এই settlement action-এর অনুমতি নেই।"
                    409 -> "রেকর্ডের অবস্থা বদলেছে। রিফ্রেশ করে আবার দেখুন।"
                    else -> "Settlement request সম্পন্ন হয়নি (HTTP ${response.statusCode})।"
                }
            )
        }
        return response.body
    }

    private fun orgJsonNull(value: String?): Any = value ?: JSONObject.NULL

    private fun JSONObject.array(key: String): JSONArray {
        val value = opt(key)
        require(value is JSONArray) { "Settlement response is missing $key." }
        return value
    }
    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.requiredString(key: String): String =
        optString(key).also { require(it.isNotBlank()) { "Settlement response is missing $key." } }
    private fun JSONObject.decimal(key: String): BigDecimal {
        val raw = opt(key)
        require(raw is Number) { "Settlement response contains an invalid $key." }
        return BigDecimal(raw.toString()).also { require(it >= BigDecimal.ZERO) }
    }
    private fun JSONObject.int(key: String): Int {
        val raw = opt(key)
        require(raw is Number) { "Settlement response contains an invalid $key." }
        return BigDecimal(raw.toString()).intValueExact().also { require(it >= 0) }
    }
}
