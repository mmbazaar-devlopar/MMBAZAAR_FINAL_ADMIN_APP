package com.mmbazaar.admin.feature.ownbusiness.customers.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.*
import org.json.JSONArray
import org.json.JSONObject

/** Own-only customer contact projection derived from all-Own order history. */
class SupabaseOwnCustomerRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnCustomerRepository {
    override suspend fun fetchCustomersPage(
        offset: Int,
        limit: Int,
        query: String
    ): List<OwnCustomerContact> {
        require(offset >= 0 && limit in 1..100) { "Invalid customer page request" }
        require(query.length <= 100) { "Customer search is too long" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_customer_contacts",
                body = JSONObject()
                    .put("p_offset", offset)
                    .put("p_limit", limit)
                    .put("p_query", query.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            OwnCustomerContact(
                customerKey = row.getString("customer_key"),
                customerName = row.optString("customer_name").trim(),
                phone = row.optString("phone").trim(),
                address = row.optString("address").trim(),
                orderCount = row.optLong("order_count", 0),
                lastOrderAt = row.optString("last_order_at")
            )
        }
    }

    override suspend fun fetchCustomerProfile(customerKey: String): OwnCustomerProfile =
        mapProfile(JSONObject(rpc("/rest/v1/rpc/admin_get_own_customer_profile",
            JSONObject().put("p_customer_key", customerKey))))

    private fun mapProfile(row: JSONObject): OwnCustomerProfile {
        val addressRows = row.optJSONArray("addresses") ?: JSONArray()
        val addresses = buildList {
            for (i in 0 until addressRows.length()) {
                val item = addressRows.optJSONObject(i) ?: continue
                add(OwnCustomerAddress(
                    item.optString("id"), item.optString("label"), item.optString("recipient_name"),
                    item.optString("phone"), item.optString("address_line"), item.optString("area"),
                    item.optString("city"), item.optString("postal_code"),
                    item.optString("delivery_instruction"), item.optBoolean("is_default")
                ))
            }
        }
        val consentRows = row.optJSONArray("consents") ?: JSONArray()
        val consents = buildList {
            for (i in 0 until consentRows.length()) {
                val item = consentRows.optJSONObject(i) ?: continue
                add(OwnCustomerConsent(
                    item.optString("channel"), item.optBoolean("granted"),
                    item.optString("consent_source"), item.optString("evidence_reference"),
                    item.optString("created_at")
                ))
            }
        }
        val orderRows = row.optJSONArray("orders") ?: JSONArray()
        val orders = buildList {
            for (i in 0 until orderRows.length()) {
                val item = orderRows.optJSONObject(i) ?: continue
                add(OwnCustomerOrderHistory(
                    item.optString("order_id"), item.optString("status"),
                    item.optString("created_at"), item.optString("phone"), item.optString("address")
                ))
            }
        }
        val ticketRows = row.optJSONArray("tickets") ?: JSONArray()
        val tickets = buildList {
            for (i in 0 until ticketRows.length()) {
                val item = ticketRows.optJSONObject(i) ?: continue
                add(mapTicket(item))
            }
        }
        return OwnCustomerProfile(
            row.optString("customer_key"), row.optString("display_name"), row.optString("email"),
            row.optString("preferred_language", "bn"), row.optString("notes"),
            row.optString("phone_verification_status", "unverified"),
            row.optString("email_verification_status", "unverified"), addresses, consents, orders, tickets
        )
    }

    override suspend fun saveCustomerProfile(
        customerKey: String, displayName: String, email: String, language: String, notes: String
    ) {
        rpc("/rest/v1/rpc/admin_save_own_customer_profile", JSONObject()
            .put("p_customer_key", customerKey).put("p_display_name", displayName.trim())
            .put("p_email", email.trim()).put("p_preferred_language", language)
            .put("p_notes", notes.trim()))
    }

    override suspend fun saveCustomerAddress(customerKey: String, address: OwnCustomerAddressDraft): String =
        scalar("/rest/v1/rpc/admin_save_own_customer_address", JSONObject()
            .put("p_address_id", address.id).put("p_customer_key", customerKey)
            .put("p_label", address.label.trim()).put("p_recipient_name", address.recipientName.trim())
            .put("p_phone", address.phone.trim()).put("p_address_line", address.addressLine.trim())
            .put("p_area", address.area.trim()).put("p_city", address.city.trim())
            .put("p_postal_code", address.postalCode.trim())
            .put("p_delivery_instruction", address.deliveryInstruction.trim())
            .put("p_is_default", address.isDefault))

    override suspend fun archiveCustomerAddress(addressId: String, reason: String) {
        rpc("/rest/v1/rpc/admin_archive_own_customer_address",
            JSONObject().put("p_address_id", addressId).put("p_reason", reason.trim()))
    }

    override suspend fun recordCustomerConsent(
        requestId: String, customerKey: String, channel: String, granted: Boolean,
        source: String, evidenceReference: String
    ): String = scalar("/rest/v1/rpc/admin_record_own_customer_consent", JSONObject()
        .put("p_request_id", requestId).put("p_customer_key", customerKey)
        .put("p_channel", channel).put("p_granted", granted)
        .put("p_source", source.trim()).put("p_evidence_reference", evidenceReference.trim()))

    override suspend fun fetchSupportTickets(
        status: String, query: String, offset: Int, limit: Int
    ): List<OwnSupportTicket> {
        val payload = JSONObject(rpc("/rest/v1/rpc/admin_get_own_support_tickets", JSONObject()
            .put("p_status", status).put("p_query", query.trim())
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until rows.length()) {
                rows.optJSONObject(i)?.let { add(mapTicket(it)) }
            }
        }
    }

    override suspend fun createSupportTicket(
        customerKey: String, category: String, priority: String, subject: String,
        description: String, orderId: String, slaTargetAt: String?
    ): String = scalar("/rest/v1/rpc/admin_create_own_support_ticket", JSONObject()
        .put("p_customer_key", customerKey).put("p_category", category.trim())
        .put("p_priority", priority).put("p_subject", subject.trim())
        .put("p_description", description.trim()).put("p_order_id", orderId.trim())
        .put("p_sla_target_at", slaTargetAt))

    override suspend fun updateSupportTicket(
        id: String, status: String, assignedTo: String?, slaTargetAt: String?, reason: String
    ) {
        rpc("/rest/v1/rpc/admin_update_own_support_ticket", JSONObject()
            .put("p_ticket_id", id).put("p_new_status", status)
            .put("p_assigned_to", assignedTo).put("p_sla_target_at", slaTargetAt)
            .put("p_reason", reason.trim()))
    }

    override suspend fun fetchSupportTicketDetail(id: String): OwnSupportTicketDetail {
        val row = JSONObject(rpc("/rest/v1/rpc/admin_get_own_support_ticket_detail",
            JSONObject().put("p_ticket_id", id)))
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(i) ?: continue
                add(OwnSupportTicketEvent(
                    event.optString("id"), event.optString("event_type"),
                    event.optString("previous_status"), event.optString("new_status"),
                    event.optString("reason"), event.optString("created_at")
                ))
            }
        }
        val messageRows = row.optJSONArray("messages") ?: JSONArray()
        val messages = buildList {
            for (i in 0 until messageRows.length()) {
                val message = messageRows.optJSONObject(i) ?: continue
                add(OwnSupportTicketMessage(
                    message.optString("id"), message.optString("visibility"),
                    message.optString("body"), message.optString("delivery_status"),
                    message.optString("created_at"), message.optString("channel").takeIf { it != "null" }.orEmpty(),
                    message.optString("outbox_id").takeIf { it != "null" }.orEmpty(),
                    message.optInt("attempts"), message.optString("last_error_code"),
                    message.optString("next_attempt_at").takeIf { it != "null" }.orEmpty()
                ))
            }
        }
        val attemptRows = row.optJSONArray("call_attempts") ?: JSONArray()
        val callAttempts = buildList {
            for (i in 0 until attemptRows.length()) {
                val attempt = attemptRows.optJSONObject(i) ?: continue
                val attemptId = attempt.optString("id").trim()
                if (attemptId.isBlank()) continue
                add(OwnSupportTicketCallAttempt(
                    id = attemptId,
                    outcome = attempt.optString("outcome"),
                    contactChannel = attempt.optString("contact_channel"),
                    durationSeconds = attempt.optInt("duration_seconds"),
                    followUpAt = attempt.optString("follow_up_at").takeIf { it != "null" }.orEmpty(),
                    note = attempt.optString("note"),
                    actorId = attempt.optString("actor_id"),
                    attemptedAt = attempt.optString("attempted_at")
                ))
            }
        }
        val surveyRows = row.optJSONArray("surveys") ?: JSONArray()
        val surveys = buildList {
            for (i in 0 until surveyRows.length()) {
                val survey = surveyRows.optJSONObject(i) ?: continue
                add(OwnSupportTicketSatisfactionSurvey(
                    id = survey.optString("id"), channel = survey.optString("channel"),
                    status = survey.optString("status"), rating = survey.optInt("rating").takeIf { !survey.isNull("rating") },
                    reasonCode = survey.optString("reason_code"), comment = survey.optString("comment"),
                    expiresAt = survey.optString("expires_at"), createdAt = survey.optString("created_at"),
                    sentAt = survey.optString("sent_at").takeIf { it != "null" }.orEmpty(),
                    respondedAt = survey.optString("responded_at").takeIf { it != "null" }.orEmpty()
                ))
            }
        }
        val rootRows = row.optJSONArray("root_causes") ?: JSONArray()
        val rootCauses = buildList {
            for (i in 0 until rootRows.length()) {
                val root = rootRows.optJSONObject(i) ?: continue
                add(OwnSupportTicketRootCause(
                    id = root.optString("id"), surveyId = root.optString("survey_id").takeIf { it != "null" }.orEmpty(),
                    rootCauseCode = root.optString("root_cause_code"), severity = root.optString("severity"),
                    description = root.optString("description"), actionOwner = root.optString("action_owner").takeIf { it != "null" }.orEmpty(),
                    dueAt = root.optString("due_at").takeIf { it != "null" }.orEmpty(), status = root.optString("status"),
                    resolutionNote = root.optString("resolution_note"), version = root.optLong("version"),
                    createdAt = root.optString("created_at"), updatedAt = root.optString("updated_at")
                ))
            }
        }
        return OwnSupportTicketDetail(
            mapTicket(row), events, messages, row.optString("sla_state"),
            callAttempts, row.optInt("call_attempts_total_count", callAttempts.size),
            row.optBoolean("call_attempts_truncated", false), surveys, rootCauses
        )
    }

    override suspend fun recordSupportTicketCallAttempt(
        ticketId: String, outcome: String, durationSeconds: Int, followUpAt: String?, note: String
    ) {
        require(ticketId.isNotBlank() && outcome.isNotBlank() && durationSeconds in 0..3600)
        require(note.trim().length in 4..2000)
        rpc("/rest/v1/rpc/admin_record_own_support_ticket_call_attempt", JSONObject()
            .put("p_request_id", java.util.UUID.randomUUID().toString())
            .put("p_ticket_id", ticketId).put("p_outcome", outcome)
            .put("p_duration_seconds", durationSeconds)
            .put("p_follow_up_at", followUpAt?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_note", note.trim()))
    }

    override suspend fun requestCustomerMerge(sourceKey: String, targetKey: String, reason: String): String =
        scalar("/rest/v1/rpc/admin_request_own_customer_merge", JSONObject()
            .put("p_source_customer_key", sourceKey).put("p_target_customer_key", targetKey)
            .put("p_reason", reason.trim()))

    override suspend fun reviewCustomerMerge(
        id: String, expectedVersion: Long, approve: Boolean, reason: String, resolutionJson: String
    ) {
        require(expectedVersion > 0)
        rpc("/rest/v1/rpc/admin_review_own_customer_merge_v2", JSONObject()
            .put("p_request_id", id).put("p_expected_version", expectedVersion)
            .put("p_approve", approve).put("p_reason", reason.trim())
            .put("p_resolution", JSONObject(resolutionJson)))
    }

    override suspend fun fetchCustomerMergeRequests(status: String): List<OwnCustomerMergeRequest> {
        val rows = JSONArray(rpc("/rest/v1/rpc/admin_get_own_customer_merge_requests", JSONObject().put("p_status", status)))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                add(OwnCustomerMergeRequest(
                    row.optString("id"), row.optString("source_customer_key"),
                    row.optString("target_customer_key"), row.optString("status"),
                    row.optString("reason"), row.optString("requested_by"), row.optString("created_at"),
                    row.optJSONObject("conflict_snapshot")?.toString() ?: "{}",
                    row.optJSONObject("resolution")?.toString() ?: "{}",
                    row.optLong("version", 1),
                    row.optString("reviewed_by").takeIf { it != "null" }.orEmpty(),
                    row.optString("review_reason"),
                    row.optString("merged_at").takeIf { it != "null" }.orEmpty()
                ))
            }
        }
    }

    override suspend fun recordCustomerFeedback(
        customerKey: String, rating: Int, comment: String, source: String, orderId: String, productId: String
    ): String = scalar("/rest/v1/rpc/admin_record_own_customer_feedback", JSONObject()
        .put("p_customer_key", customerKey).put("p_rating", rating).put("p_comment", comment.trim())
        .put("p_source", source).put("p_order_id", orderId.trim()).put("p_product_id", productId.trim()))

    override suspend fun reviewCustomerFeedback(id: String, approve: Boolean, reason: String) {
        rpc("/rest/v1/rpc/admin_review_own_customer_feedback", JSONObject()
            .put("p_feedback_id", id).put("p_approve", approve).put("p_reason", reason.trim()))
    }

    override suspend fun fetchCustomerFeedback(status: String): List<OwnCustomerFeedback> {
        val rows = JSONArray(rpc("/rest/v1/rpc/admin_get_own_customer_feedback", JSONObject().put("p_status", status)))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                add(OwnCustomerFeedback(
                    row.optString("id"), row.optString("customer_key"), row.optString("order_id"),
                    row.optString("product_id"), row.optInt("rating"), row.optString("comment"),
                    row.optString("source"), row.optString("status"), row.optString("created_at")
                ))
            }
        }
    }

    override suspend fun fetchCustomerExperienceReport(
        fromDate: String,
        toDate: String
    ): OwnCustomerExperienceReport {
        require(fromDate.isNotBlank() && toDate.isNotBlank())
        val root = JSONObject(rpc(
            "/rest/v1/rpc/admin_get_own_reports_customer_experience",
            JSONObject().put("p_from_date", fromDate).put("p_to_date", toDate)
        ))
        val statusObject = root.optJSONObject("support_status_counts") ?: JSONObject()
        val statusCounts = buildMap {
            val keys = statusObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, statusObject.optInt(key))
            }
        }
        val averageRating = if (root.isNull("average_approved_rating")) null else
            java.math.BigDecimal.valueOf(root.optDouble("average_approved_rating"))
                .setScale(2, java.math.RoundingMode.HALF_UP)
        return OwnCustomerExperienceReport(
            supportTicketCount = root.optInt("support_ticket_count"),
            openSupportTicketCount = root.optInt("open_support_ticket_count"),
            resolvedSupportTicketCount = root.optInt("resolved_support_ticket_count"),
            overdueSupportTicketCount = root.optInt("overdue_support_ticket_count"),
            supportStatusCounts = statusCounts,
            feedbackCount = root.optInt("feedback_count"),
            approvedFeedbackCount = root.optInt("approved_feedback_count"),
            pendingFeedbackCount = root.optInt("pending_feedback_count"),
            averageApprovedRating = averageRating
        )
    }

    override suspend fun fetchCustomerReturnReport(
        fromDate: String,
        toDate: String
    ): OwnCustomerReturnReport {
        require(fromDate.isNotBlank() && toDate.isNotBlank())
        val root = JSONObject(rpc(
            "/rest/v1/rpc/admin_get_own_reports_return_refund_summary",
            JSONObject().put("p_from_date", fromDate).put("p_to_date", toDate)
        ))
        return OwnCustomerReturnReport(
            returnCount = root.optInt("return_count"),
            returnItemCount = root.optInt("return_item_count"),
            returnedUnits = root.optLong("returned_units"),
            pendingQcUnitsForPeriodReturns = root.optLong("pending_qc_units_for_period_returns"),
            qcItemCount = root.optInt("qc_item_count"),
            acceptedQcUnits = root.optLong("accepted_qc_units"),
            rejectedQcUnits = root.optLong("rejected_qc_units"),
            refundCount = root.optInt("refund_count"),
            actualRefundAmount = java.math.BigDecimal(root.optString("actual_refund_amount", "0")),
            restockReceiptCount = root.optInt("customer_return_restock_receipt_count"),
            restockedUnits = root.optLong("customer_return_restocked_units")
        )
    }

    override suspend fun escalateSupportTicket(id: String, reason: String) {
        rpc("/rest/v1/rpc/admin_escalate_own_support_ticket",
            JSONObject().put("p_ticket_id", id).put("p_reason", reason.trim()))
    }

    override suspend fun addSupportTicketMessage(
        ticketId: String, visibility: String, body: String, templateId: String?, channel: String
    ): String = scalar("/rest/v1/rpc/admin_add_own_support_ticket_message_v2", JSONObject()
        .put("p_request_id", java.util.UUID.randomUUID().toString())
        .put("p_ticket_id", ticketId).put("p_visibility", visibility)
        .put("p_body", body.trim())
        .put("p_template_id", templateId?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
        .put("p_channel", channel))

    override suspend fun fetchSupportNotificationQueue(status: String): List<OwnSupportNotificationQueueItem> {
        val payload = JSONObject(rpc("/rest/v1/rpc/admin_list_own_support_notification_queue",
            JSONObject().put("p_status", status).put("p_limit", 100)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("outbox_id").trim()
                if (id.isBlank()) continue
                add(OwnSupportNotificationQueueItem(
                    outboxId = id, ticketId = row.optString("ticket_id"),
                    messageId = row.optString("message_id"), channel = row.optString("channel"),
                    status = row.optString("status"), attempts = row.optInt("attempts"),
                    maxAttempts = row.optInt("max_attempts"), nextAttemptAt = row.optString("next_attempt_at"),
                    providerReference = row.optString("provider_reference"),
                    lastErrorCode = row.optString("last_error_code"), createdAt = row.optString("created_at"),
                    ticketNumber = row.optString("ticket_number"), customerKey = row.optString("customer_key")
                ))
            }
        }
    }

    override suspend fun createSupportTicketSatisfactionSurvey(
        ticketId: String, templateId: String, channel: String
    ): String {
        val result = JSONObject(rpc("/rest/v1/rpc/admin_create_own_support_ticket_satisfaction_survey",
            JSONObject().put("p_request_id", java.util.UUID.randomUUID().toString())
                .put("p_ticket_id", ticketId).put("p_template_id", templateId).put("p_channel", channel)))
        return result.optString("survey_id")
    }

    override suspend fun createSupportTicketRootCause(
        ticketId: String, surveyId: String?, rootCauseCode: String, severity: String,
        description: String, actionOwner: String?, dueAt: String?
    ): String = scalar("/rest/v1/rpc/admin_create_own_support_ticket_root_cause", JSONObject()
        .put("p_request_id", java.util.UUID.randomUUID().toString())
        .put("p_ticket_id", ticketId)
        .put("p_survey_id", surveyId?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
        .put("p_root_cause_code", rootCauseCode).put("p_severity", severity)
        .put("p_description", description.trim())
        .put("p_action_owner", actionOwner?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
        .put("p_due_at", dueAt?.takeIf(String::isNotBlank) ?: JSONObject.NULL))

    override suspend fun updateSupportTicketRootCause(
        rootCauseId: String, expectedVersion: Long, status: String, actionOwner: String?,
        dueAt: String?, resolutionNote: String
    ) {
        rpc("/rest/v1/rpc/admin_update_own_support_ticket_root_cause", JSONObject()
            .put("p_root_cause_id", rootCauseId).put("p_expected_version", expectedVersion)
            .put("p_status", status)
            .put("p_action_owner", actionOwner?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_due_at", dueAt?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_resolution_note", resolutionNote.trim()))
    }

    override suspend fun retrySupportNotification(outboxId: String, reason: String) {
        rpc("/rest/v1/rpc/admin_retry_own_support_notification", JSONObject()
            .put("p_outbox_id", outboxId).put("p_reason", reason.trim()))
    }

    override suspend fun addSupportTicketMessage(
        id: String, visibility: String, body: String, templateId: String?
    ): String = scalar("/rest/v1/rpc/admin_add_own_support_ticket_message", JSONObject()
        .put("p_ticket_id", id).put("p_visibility", visibility)
        .put("p_body", body.trim()).put("p_template_id", templateId))

    override suspend fun createResponseTemplate(
        code: String, title: String, category: String, locale: String, body: String
    ): String = scalar("/rest/v1/rpc/admin_create_own_support_response_template", JSONObject()
        .put("p_template_code", code.trim()).put("p_title", title.trim())
        .put("p_category", category.trim()).put("p_locale", locale).put("p_body", body.trim()))

    override suspend fun reviewResponseTemplate(id: String, approve: Boolean, reason: String) {
        rpc("/rest/v1/rpc/admin_review_own_support_response_template", JSONObject()
            .put("p_template_id", id).put("p_approve", approve).put("p_reason", reason.trim()))
    }

    override suspend fun fetchApprovedResponseTemplates(locale: String): List<OwnSupportResponseTemplate> {
        val rows = JSONArray(rpc("/rest/v1/rpc/admin_get_own_support_response_templates", JSONObject().put("p_locale", locale)))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                add(OwnSupportResponseTemplate(
                    row.optString("id"), row.optString("template_code"), row.optString("title"),
                    row.optString("category"), row.optString("locale"), row.optString("body"), row.optString("status", "approved")
                ))
            }
        }
    }

    override suspend fun fetchResponseTemplateQueue(): List<OwnSupportResponseTemplate> {
        val rows = JSONArray(rpc("/rest/v1/rpc/admin_get_own_support_response_template_queue", JSONObject()))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                add(OwnSupportResponseTemplate(
                    row.optString("id"), row.optString("template_code"), row.optString("title"),
                    row.optString("category"), row.optString("locale"), row.optString("body"), row.optString("status")
                ))
            }
        }
    }

    override suspend fun createPrivacyRequest(customerKey: String, type: String, reason: String): String =
        scalar("/rest/v1/rpc/admin_create_own_customer_privacy_request", JSONObject()
            .put("p_customer_key", customerKey).put("p_request_type", type).put("p_reason", reason.trim()))

    override suspend fun reviewPrivacyRequest(id: String, decision: String, reason: String) {
        rpc("/rest/v1/rpc/admin_review_own_customer_privacy_request", JSONObject()
            .put("p_request_id", id).put("p_decision", decision).put("p_reason", reason.trim()))
    }

    override suspend fun fetchPrivacyRequests(status: String): List<OwnCustomerPrivacyRequest> {
        val rows = JSONArray(rpc("/rest/v1/rpc/admin_get_own_customer_privacy_requests", JSONObject().put("p_status", status)))
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                add(OwnCustomerPrivacyRequest(
                    row.optString("id"), row.optString("request_no"), row.optString("customer_key"),
                    row.optString("request_type"), row.optString("status"),
                    row.optString("reason"), row.optString("created_at")
                ))
            }
        }
    }

    override suspend fun exportCustomerData(requestId: String): OwnCustomerProfile =
        mapProfile(JSONObject(rpc("/rest/v1/rpc/admin_export_own_customer_data",
            JSONObject().put("p_request_id", requestId))))

    override suspend fun searchOwnKnowledgeArticles(
        query: String, articleType: String, audience: String, locale: String,
        status: String, offset: Int, limit: Int
    ): OwnKnowledgeArticlePage {
        require(offset >= 0 && limit in 1..100 && query.length <= 120)
        val root = JSONObject(rpc("/rest/v1/rpc/admin_search_own_knowledge_articles", JSONObject()
            .put("p_query", query.trim()).put("p_article_type", articleType)
            .put("p_audience", audience).put("p_locale", locale).put("p_status", status)
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                rows.optJSONObject(index)?.let { add(mapKnowledgeArticle(it)) }
            }
        }
        return OwnKnowledgeArticlePage(items, root.optInt("total_count"), root.optBoolean("has_more"))
    }

    override suspend fun getOwnKnowledgeArticle(articleId: String): OwnKnowledgeArticle {
        require(articleId.isNotBlank())
        return mapKnowledgeArticle(JSONObject(rpc(
            "/rest/v1/rpc/admin_get_own_knowledge_article", JSONObject().put("p_article_id", articleId)
        )))
    }

    override suspend fun saveOwnKnowledgeArticle(
        articleId: String?, expectedVersion: Long?, draft: OwnKnowledgeArticleDraft
    ): OwnKnowledgeArticle {
        val tags = JSONArray().apply { draft.tags.map(String::trim).filter(String::isNotBlank).distinct().forEach { put(it) } }
        val result = JSONObject(rpc("/rest/v1/rpc/admin_save_own_knowledge_article", JSONObject()
            .put("p_request_id", java.util.UUID.randomUUID().toString())
            .put("p_article_id", articleId?.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_expected_version", expectedVersion ?: JSONObject.NULL)
            .put("p_article_type", draft.articleType).put("p_audience", draft.audience)
            .put("p_locale", draft.locale).put("p_category", draft.category.trim())
            .put("p_title", draft.title.trim()).put("p_summary", draft.summary.trim())
            .put("p_body_markdown", draft.bodyMarkdown.trim()).put("p_tags", tags)
            .put("p_change_reason", draft.changeReason.trim())))
        return getOwnKnowledgeArticle(result.optString("id"))
    }

    override suspend fun transitionOwnKnowledgeArticle(
        articleId: String, expectedVersion: Long, action: String, reason: String
    ): OwnKnowledgeArticle {
        rpc("/rest/v1/rpc/admin_transition_own_knowledge_article", JSONObject()
            .put("p_article_id", articleId).put("p_expected_version", expectedVersion)
            .put("p_action", action).put("p_reason", reason.trim()))
        return getOwnKnowledgeArticle(articleId)
    }

    private fun mapKnowledgeArticle(row: JSONObject): OwnKnowledgeArticle {
        fun stringList(source: JSONArray?): List<String> = buildList {
            if (source != null) for (i in 0 until source.length()) {
                source.optString(i).trim().takeIf(String::isNotBlank)?.let(::add)
            }
        }
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(i) ?: continue
                add(OwnKnowledgeArticleEvent(
                    event.optString("event_type"), event.optString("from_status"),
                    event.optString("to_status"), event.optLong("version_no"),
                    event.optString("reason"), event.optString("actor_id"), event.optString("created_at")
                ))
            }
        }
        val revisionRows = row.optJSONArray("revisions") ?: JSONArray()
        val revisions = buildList {
            for (i in 0 until revisionRows.length()) {
                val revision = revisionRows.optJSONObject(i) ?: continue
                add(OwnKnowledgeArticleRevision(
                    revision.optLong("version_no"), revision.optString("title"),
                    revision.optString("summary"), revision.optString("category"),
                    revision.optString("locale"), revision.optString("article_type"),
                    revision.optString("audience"), revision.optString("change_reason"),
                    revision.optString("created_by"), revision.optString("created_at")
                ))
            }
        }
        val publishedRow = row.optJSONObject("published_snapshot")
        val publishedSnapshot = publishedRow?.let {
            OwnKnowledgeArticlePublishedSnapshot(
                version = it.optLong("version_no"),
                title = it.optString("title"),
                summary = it.optString("summary"),
                category = it.optString("category"),
                bodyMarkdown = it.optString("body_markdown"),
                tags = stringList(it.optJSONArray("tags"))
            )
        }
        return OwnKnowledgeArticle(
            id = row.optString("id"), articleType = row.optString("article_type"),
            audience = row.optString("audience"), locale = row.optString("locale"),
            category = row.optString("category"), title = row.optString("title"),
            summary = row.optString("summary"), bodyMarkdown = row.optString("body_markdown", row.optString("body_excerpt")),
            tags = stringList(row.optJSONArray("tags")), status = row.optString("status"),
            version = row.optLong("record_version", row.optLong("version", 1)),
            contentVersion = row.optLong("content_version", row.optLong("version", 1)),
            publishedVersion = if (row.isNull("published_version")) null else row.optLong("published_version"),
            createdBy = row.optString("created_by"), updatedBy = row.optString("updated_by"),
            publishedBy = row.optString("published_by"), createdAt = row.optString("created_at"),
            updatedAt = row.optString("updated_at"), publishedAt = row.optString("published_at"),
            publishedSnapshot = publishedSnapshot,
            revisionCount = row.optInt("revision_count", row.optInt("revision_total_count")),
            events = events, revisions = revisions,
            eventTotalCount = row.optInt("event_total_count", events.size),
            eventHistoryTruncated = row.optBoolean("event_history_truncated"),
            revisionTotalCount = row.optInt("revision_total_count", revisions.size),
            revisionHistoryTruncated = row.optBoolean("revision_history_truncated")
        )
    }

    private fun mapTicket(row: JSONObject) = OwnSupportTicket(
        id = row.optString("id"), ticketNumber = row.optString("ticket_no"),
        customerKey = row.optString("customer_key"), orderId = row.optString("order_id"),
        category = row.optString("category"), priority = row.optString("priority"),
        subject = row.optString("subject"), description = row.optString("description"),
        status = row.optString("status"), assignedTo = row.optString("assigned_to").takeIf(String::isNotBlank),
        slaTargetAt = row.optString("sla_target_at").takeIf(String::isNotBlank),
        createdAt = row.optString("created_at")
    )

    private suspend fun scalar(path: String, body: JSONObject): String =
        rpc(path, body).trim().trim('"').also { require(it.isNotBlank() && it != "null") }

    private suspend fun rpc(path: String, body: JSONObject): String {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = path, body = body.toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return response.body
    }
}
