package com.mmbazaar.admin.feature.ownbusiness.customers.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.text.InputType
import android.widget.Button
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.CheckBox
import org.json.JSONArray
import org.json.JSONObject
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.*

/** Read-only Own customer contacts derived only from confirmed Own orders. */
class OwnCustomerView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(value: String)
        fun loadMore()
        fun openProfile(customerKey: String)
        fun saveProfile(customerKey: String, name: String, email: String, language: String, notes: String)
        fun saveAddress(customerKey: String, draft: OwnCustomerAddressDraft)
        fun archiveAddress(addressId: String, reason: String)
        fun recordConsent(customerKey: String, channel: String, granted: Boolean, source: String, evidence: String)
        fun createSupportTicket(customerKey: String, category: String, priority: String, subject: String, description: String, orderId: String, slaTargetAt: String?)
        fun openTicket(id: String)
        fun updateTicket(id: String, status: String, assignedTo: String?, slaTargetAt: String?, reason: String)
        fun recordSupportTicketCallAttempt(
            ticketId: String, outcome: String, durationSeconds: Int, followUpAt: String?, note: String
        )
        fun createPrivacyRequest(customerKey: String, type: String, reason: String)
        fun loadPrivacyRequests()
        fun reviewPrivacyRequest(id: String, decision: String, reason: String)
        fun exportCustomerData(requestId: String)
        fun createResponseTemplate(code: String, title: String, category: String, locale: String, body: String)
        fun loadResponseTemplates()
        fun reviewResponseTemplate(id: String, approve: Boolean, reason: String)
        fun addTicketMessage(id: String, visibility: String, body: String, templateId: String?, channel: String)
        fun retrySupportNotification(outboxId: String, reason: String)
        fun loadSupportNotificationQueue()
        fun createSupportTicketSatisfactionSurvey(ticketId: String, templateId: String, channel: String)
        fun createSupportTicketRootCause(
            ticketId: String, surveyId: String?, code: String, severity: String,
            description: String, owner: String?, dueAt: String?
        )
        fun updateSupportTicketRootCause(
            ticketId: String, rootCauseId: String, expectedVersion: Long, status: String,
            owner: String?, dueAt: String?, resolutionNote: String
        )
        fun escalateTicket(id: String, reason: String)
        fun loadFeedback()
        fun recordFeedback(customerKey: String, rating: Int, comment: String, source: String, orderId: String, productId: String)
        fun reviewFeedback(id: String, approve: Boolean, reason: String)
        fun requestCustomerMerge(sourceKey: String, targetKey: String, reason: String)
        fun loadMergeRequests()
        fun reviewCustomerMerge(id: String, expectedVersion: Long, approve: Boolean, reason: String, resolutionJson: String)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(22), dp(18), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val crmPanel = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var currentCustomers: List<OwnCustomerContact> = emptyList()
    private var stateTemplates: List<OwnSupportResponseTemplate> = emptyList()
    private val more = button("আরও গ্রাহক দেখুন") { actions.loadMore() }

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label("নিজস্ব গ্রাহক", 26f, INK, true))
        content.addView(label(
            "শুধু সম্পূর্ণ Own Business অর্ডার থেকে পাওয়া গ্রাহক যোগাযোগ। Supplier, Reseller ও mixed basket-এর তথ্য বাদ।",
            13f, MUTED
        ))
        content.addView(status, spaced())
        content.addView(button("রিফ্রেশ") { actions.reload() }, spaced())
        val search = EditText(context).apply {
            hint = "নাম, ফোন বা ঠিকানা দিয়ে খুঁজুন"
            setSingleLine(true)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    actions.search(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        content.addView(search, spaced())
        content.addView(button("লোড হওয়া গ্রাহক CSV শেয়ার") { shareCsv() }, spaced())
        content.addView(button("Privacy request queue") { actions.loadPrivacyRequests() }, spaced())
        content.addView(button("Verified response templates") { actions.loadResponseTemplates() }, spaced())
        content.addView(button("নতুন response template") { showTemplateDialog() }, spaced())
        content.addView(button("Customer feedback / product reviews") { actions.loadFeedback() }, spaced())
        content.addView(button("Customer identity merge queue") { actions.loadMergeRequests() }, spaced())
        content.addView(rows, spaced())
        content.addView(crmPanel, spaced())
        content.addView(more, spaced())
        addView(content)
    }

    fun render(state: OwnCustomerState) {
        currentCustomers = state.customers
        stateTemplates = state.responseTemplates
        status.text = when {
            state.loading -> "গ্রাহকের তথ্য লোড হচ্ছে…"
            state.permissionDenied -> "এই কাজের অনুমতি নেই।"
            state.error != null -> "তথ্য লোড হয়নি: ${state.error}"
            state.customers.isEmpty() -> "Own Business অর্ডার থেকে কোনো গ্রাহক পাওয়া যায়নি।"
            else -> "লোড করা ${state.customers.size}টি Own Business গ্রাহক"
        }
        status.setTextColor(if (state.error != null || state.permissionDenied) DANGER else MUTED)
        rows.removeAllViews()
        crmPanel.removeAllViews()
        state.customers.forEach { customer ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(15).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            card.addView(label(customer.customerName.ifBlank { "নাম উল্লেখ নেই" }, 16f, INK, true))
            if (customer.phone.isNotBlank()) card.addView(label(customer.phone, 14f, MUTED))
            if (customer.address.isNotBlank()) card.addView(label(customer.address, 13f, MUTED))
            card.addView(label("Own orders: ${customer.orderCount}", 12f, INK))
            card.addView(label("সর্বশেষ অর্ডার: ${customer.lastOrderAt}", 11f, MUTED))
            card.addView(button("CRM profile / timeline খুলুন") { actions.openProfile(customer.customerKey) }, spaced())
            rows.addView(card, spaced())
        }
        state.crmError?.let { crmPanel.addView(label("CRM error: $it", 12f, DANGER), spaced()) }
        state.crmNotice?.let { crmPanel.addView(label(it, 12f, MUTED), spaced()) }
        state.profile?.let { profile ->
            val card = card()
            card.addView(label(profile.displayName.ifBlank { "Customer profile" }, 18f, INK, true))
            card.addView(label(profile.email, 12f, MUTED))
            card.addView(label("Phone verification: ${profile.phoneVerificationStatus} • Email verification: ${profile.emailVerificationStatus}", 11f, MUTED))
            card.addView(label("Language: ${profile.preferredLanguage} • ${profile.notes}", 12f, MUTED))
            card.addView(button("Profile edit করুন") { showProfileDialog(profile) }, spaced())
            if (state.exportReady) card.addView(button("Approved customer data JSON export share") { shareCustomerExport(profile) }, spaced())
            card.addView(button("Address যোগ করুন") { showAddressDialog(profile.customerKey) }, spaced())
            card.addView(button("Communication consent record / revoke") { showConsentDialog(profile.customerKey) }, spaced())
            card.addView(button("Support ticket তৈরি করুন") { showTicketDialog(profile.customerKey) }, spaced())
            card.addView(button("Customer data access / deletion request") { showPrivacyRequestDialog(profile.customerKey) }, spaced())
            card.addView(button("Customer feedback record করুন") { showFeedbackDialog(profile.customerKey) }, spaced())
            card.addView(button("এই customer অন্য profile-এর সঙ্গে merge request করুন") { showMergeDialog(profile.customerKey) }, spaced())
            card.addView(label("Customer order timeline", 14f, INK, true), spaced())
            profile.orders.forEach { order ->
                card.addView(label("${order.orderId} • ${order.status} • ${order.createdAt}", 11f, MUTED))
            }
            card.addView(label("Saved addresses", 14f, INK, true), spaced())
            profile.addresses.forEach { address ->
                card.addView(label(
                    "${address.label} • ${address.recipientName} • ${address.phone}\n${address.addressLine}, ${address.area}, ${address.city} ${address.postalCode}" +
                        if (address.isDefault) " • Default" else "",
                    12f, MUTED
                ))
                card.addView(button("Address archive করুন") {
                    showReasonDialog("Archive customer address") { actions.archiveAddress(address.id, it) }
                }, spaced())
            }
            card.addView(label("Communication consent history (latest per channel)", 14f, INK, true), spaced())
            profile.consents.forEach { consent ->
                card.addView(label(
                    "${consent.channel}: ${if (consent.granted) "Granted" else "Revoked"} • ${consent.source} • ${consent.recordedAt}",
                    11f, MUTED
                ))
            }
            crmPanel.addView(card, spaced())
        }
        if (state.supportNotificationQueueLoading || state.supportNotificationQueue.isNotEmpty()) {
            crmPanel.addView(label(context.getString(R.string.own_customer_notification_queue_title), 15f, INK, true), spaced())
            if (state.supportNotificationQueueLoading) {
                crmPanel.addView(label(context.getString(R.string.own_customer_notification_queue_loading), 11f, MUTED))
            }
            state.supportNotificationQueue.forEach { item ->
                val card = card()
                card.addView(label(
                    "${item.ticketNumber} • ${item.channel.uppercase()} • ${item.status.uppercase()}",
                    12f, INK, true
                ))
                card.addView(label(
                    context.getString(
                        R.string.own_customer_notification_queue_status,
                        item.attempts, item.maxAttempts, item.nextAttemptAt, item.lastErrorCode
                    ), 11f, MUTED
                ))
                if (item.status == "failed" && item.attempts < item.maxAttempts) {
                    card.addView(button(context.getString(R.string.own_customer_notification_retry)) {
                        showReasonDialog(context.getString(R.string.own_customer_notification_retry)) {
                            actions.retrySupportNotification(item.outboxId, it)
                        }
                    }, spaced())
                }
                if (item.status == "dead_letter") {
                    card.addView(label(context.getString(R.string.own_customer_notification_dead_letter), 11f, DANGER))
                }
                crmPanel.addView(card, spaced())
            }
        }
        state.supportTickets.forEach { ticket ->
            val card = card()
            card.addView(label("${ticket.ticketNumber} • ${ticket.subject}", 14f, INK, true))
            card.addView(label("${ticket.priority.uppercase()} • ${ticket.status} • SLA: ${ticket.slaTargetAt ?: "Not configured"}", 11f, MUTED))
            card.addView(button("Ticket detail / update") { actions.openTicket(ticket.id) }, spaced())
            crmPanel.addView(card, spaced())
        }
        state.ticketDetail?.let { detail ->
            val card = card()
            card.addView(label("${detail.ticket.ticketNumber} • ${detail.ticket.subject}", 15f, INK, true))
            card.addView(label(detail.ticket.description, 12f, MUTED))
            card.addView(label("Status: ${detail.ticket.status} • Priority: ${detail.ticket.priority} • SLA: ${detail.slaState}", 12f, if (detail.slaState == "overdue") DANGER else MUTED))
            detail.events.forEach { event ->
                card.addView(label("${event.eventType} • ${event.previousStatus} → ${event.newStatus} • ${event.reason}", 11f, MUTED))
            }
            detail.messages.forEach { message ->
                card.addView(label("${message.visibility} • ${message.deliveryStatus} • ${message.body}", 11f, MUTED))
            }
            card.addView(label(context.getString(
                R.string.own_customer_call_attempt_history,
                detail.callAttemptsTotalCount
            ), 12f, INK, true), spaced())
            if (detail.callAttemptsTruncated) {
                card.addView(label(
                    context.getString(R.string.own_customer_call_attempt_history_truncated),
                    10f, MUTED
                ))
            }
            detail.callAttempts.forEach { attempt ->
                card.addView(label(
                    "${attempt.outcome.uppercase()} • ${attempt.durationSeconds}s • ${attempt.attemptedAt}" +
                        attempt.followUpAt.takeIf(String::isNotBlank)?.let {
                            "\n" + context.getString(R.string.own_customer_call_attempt_follow_up, it)
                        }.orEmpty() + "\n" + attempt.note,
                    11f, MUTED
                ))
            }
            detail.surveys.forEach { survey ->
                card.addView(label(
                    context.getString(
                        R.string.own_customer_survey_summary,
                        survey.status.uppercase(), survey.rating?.toString() ?: "—",
                        survey.reasonCode.ifBlank { "—" }, survey.channel.uppercase()
                    ) + if (survey.comment.isNotBlank()) "\n" + survey.comment else "",
                    11f, MUTED
                ))
            }
            if (detail.ticket.status in setOf("resolved", "closed") &&
                detail.surveys.none { it.status in setOf("queued", "sent", "answered") }) {
                card.addView(button(context.getString(R.string.own_customer_survey_invite)) {
                    showSatisfactionSurveyDialog(detail.ticket.id)
                }, spaced())
            }
            card.addView(button(context.getString(R.string.own_customer_root_cause_add)) {
                val surveyId = detail.surveys.firstOrNull { it.status == "answered" }?.id
                showRootCauseDialog(detail.ticket.id, surveyId)
            }, spaced())
            detail.rootCauses.forEach { root ->
                val rootCard = card()
                rootCard.addView(label(
                    "${root.rootCauseCode.uppercase()} • ${root.severity.uppercase()} • ${root.status.uppercase()}",
                    12f, INK, true
                ))
                rootCard.addView(label(
                    root.description + root.dueAt.takeIf(String::isNotBlank)?.let { "\nDue: " + it }.orEmpty() +
                        root.resolutionNote.takeIf(String::isNotBlank)?.let { "\n" + it }.orEmpty(),
                    11f, MUTED
                ))
                if (root.status !in setOf("resolved", "cancelled")) {
                    rootCard.addView(button(context.getString(R.string.own_customer_root_cause_update)) {
                        showRootCauseUpdateDialog(detail.ticket.id, root)
                    }, spaced())
                }
                card.addView(rootCard, spaced())
            }
            card.addView(button(context.getString(R.string.own_customer_call_attempt_add)) {
                showCallAttemptDialog(detail.ticket.id)
            }, spaced())
            card.addView(button(context.getString(R.string.own_customer_notification_refresh)) {
                actions.loadSupportNotificationQueue()
            }, spaced())
            card.addView(button("Ticket status update করুন") { showTicketUpdateDialog(detail.ticket) }, spaced())
            card.addView(button("Internal note যোগ করুন") { showTicketMessageDialog(detail.ticket.id, "internal") }, spaced())
            card.addView(button("Approved template response record করুন") { showTemplateResponseDialog(detail.ticket.id) }, spaced())
            card.addView(button("Ticket escalate করুন") {
                showReasonDialog("Escalate support ticket") { actions.escalateTicket(detail.ticket.id, it) }
            }, spaced())
            crmPanel.addView(card, spaced())
        }
        state.privacyRequests.forEach { request ->
            val card = card()
            card.addView(label("${request.requestNumber} • ${request.requestType} • ${request.status}", 14f, INK, true))
            card.addView(label("${request.customerKey} • ${request.reason}", 11f, MUTED))
            if (request.status in setOf("submitted", "in_review")) {
                card.addView(button("Approve request") {
                    showReasonDialog("Approve privacy request") {
                        actions.reviewPrivacyRequest(request.id, "approve", it)
                    }
                }, spaced())
                card.addView(button("Reject request") {
                    showReasonDialog("Reject privacy request") {
                        actions.reviewPrivacyRequest(request.id, "reject", it)
                    }
                }, spaced())
            }
            if (request.requestType == "access_export" && request.status == "approved") {
                card.addView(button("Approved customer data export") { actions.exportCustomerData(request.id) }, spaced())
            }
            if (request.requestType == "deletion" && request.status == "approved_pending_policy") {
                card.addView(label("Policy review required. No customer data has been deleted.", 12f, MUTED))
            }
            crmPanel.addView(card, spaced())
        }
        state.responseTemplates.forEach { template ->
            val card = card()
            card.addView(label("${template.code} • ${template.title} • ${template.locale}", 14f, INK, true))
            card.addView(label(template.body, 12f, MUTED))
            crmPanel.addView(card, spaced())
        }
        state.mergeRequests.forEach { request ->
            val card = card()
            card.addView(label("Merge ${request.status} • ${request.sourceKey} → ${request.targetKey}", 14f, INK, true))
            card.addView(label(request.reason, 11f, MUTED))
            val conflicts = runCatching { JSONObject(request.conflictSnapshot) }.getOrNull()
            if (conflicts != null && conflicts.length() > 0) {
                card.addView(label(context.getString(R.string.own_customer_merge_conflicts, conflicts.keys().asSequence().joinToString(", ")), 11f, MUTED))
            }
            if (request.status == "submitted") {
                card.addView(button("Approve and merge with conflict resolution") {
                    showMergeReviewDialog(request, approve = true)
                }, spaced())
                card.addView(button("Reject merge") {
                    showMergeReviewDialog(request, approve = false)
                }, spaced())
            } else if (request.status == "approved") {
                card.addView(label(
                    context.getString(R.string.own_customer_merge_done, request.mergedAt, request.reviewedBy.takeLast(6)),
                    11f, MUTED
                ))
            }
            crmPanel.addView(card, spaced())
        }
        state.feedback.forEach { feedback ->
            val card = card()
            card.addView(label("Rating ${feedback.rating}/5 • ${feedback.status} • ${feedback.source}", 14f, INK, true))
            card.addView(label("${feedback.customerKey} • Order ${feedback.orderId} • Product ${feedback.productId}", 11f, MUTED))
            card.addView(label(feedback.comment, 12f, MUTED))
            if (feedback.status == "pending") {
                card.addView(button("Feedback approve") {
                    showReasonDialog("Approve feedback") { actions.reviewFeedback(feedback.id, true, it) }
                }, spaced())
                card.addView(button("Feedback reject") {
                    showReasonDialog("Reject feedback") { actions.reviewFeedback(feedback.id, false, it) }
                }, spaced())
            }
            crmPanel.addView(card, spaced())
        }
        state.responseTemplateQueue.forEach { template ->
            val card = card()
            card.addView(label("${template.code} • ${template.title} • ${template.locale} • ${template.status}", 14f, INK, true))
            card.addView(label(template.body, 12f, MUTED))
            if (template.status == "draft") {
                card.addView(button("Template approve") {
                    showReasonDialog("Approve response template") {
                        actions.reviewResponseTemplate(template.id, true, it)
                    }
                }, spaced())
                card.addView(button("Template reject") {
                    showReasonDialog("Reject response template") {
                        actions.reviewResponseTemplate(template.id, false, it)
                    }
                }, spaced())
            }
            crmPanel.addView(card, spaced())
        }
        more.isEnabled = state.hasMore && !state.loading && !state.permissionDenied
        more.visibility = if (state.hasMore) VISIBLE else GONE
    }

    private fun showMergeReviewDialog(request: OwnCustomerMergeRequest, approve: Boolean) {
        val conflicts = runCatching { JSONObject(request.conflictSnapshot) }.getOrElse { JSONObject() }
        val resolution = JSONObject()
        val panel = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        fun addChoice(labelText: String, choices: List<Pair<String, String>>, key: String) {
            panel.addView(label(labelText, 12f, MUTED), spaced())
            val selector = android.widget.Spinner(context).apply {
                adapter = android.widget.ArrayAdapter(
                    context, android.R.layout.simple_spinner_dropdown_item, choices.map { it.first }
                )
            }
            panel.addView(selector, spaced())
            selector.setOnItemSelectedListener(object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long
                ) {
                    resolution.put(key, choices.getOrNull(position)?.second.orEmpty())
                }
            })
            resolution.put(key, choices.firstOrNull()?.second.orEmpty())
        }
        if (approve && conflicts.has("email_conflict")) {
            addChoice(context.getString(R.string.own_customer_merge_keep_email_from), listOf(
              context.getString(R.string.own_customer_merge_target_customer) to "target",
              context.getString(R.string.own_customer_merge_source_customer) to "source"
            ), "email")
        }
        if (approve && conflicts.has("display_name_conflict")) {
            addChoice(context.getString(R.string.own_customer_merge_keep_display_name_from), listOf(
              context.getString(R.string.own_customer_merge_target_customer) to "target",
              context.getString(R.string.own_customer_merge_source_customer) to "source"
            ), "display_name")
        }
        if (approve && conflicts.has("default_address_conflict")) {
            val default = conflicts.optJSONObject("default_address_conflict") ?: JSONObject()
            val sourceId = default.optString("source_address_id")
            val targetId = default.optString("target_address_id")
            addChoice(
                context.getString(R.string.own_customer_merge_keep_default_address),
                listOf(context.getString(R.string.own_customer_merge_target_customer) to targetId,
                  context.getString(R.string.own_customer_merge_source_customer) to sourceId)
                    .filter { it.second.isNotBlank() },
                "default_address_id"
            )
        }
        val reason = input(if (approve) context.getString(R.string.own_customer_merge_approve_reason)
            else context.getString(R.string.own_customer_merge_reject_reason))
        panel.addView(reason, spaced())
        AlertDialog.Builder(context)
            .setTitle(if (approve) context.getString(R.string.own_customer_merge_approve_title)
                else context.getString(R.string.own_customer_merge_reject_title))
            .setMessage(
                if (approve) context.getString(R.string.own_customer_merge_approve_message)
                else context.getString(R.string.own_customer_merge_reject_message)
            )
            .setView(panel)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(if (approve) context.getString(R.string.own_customer_merge_approve_action)
                else context.getString(R.string.own_customer_merge_reject_action)) { _, _ ->
                val reasonText = reason.text.toString().trim()
                if (reasonText.length < 4) {
                    AlertDialog.Builder(context).setMessage(context.getString(R.string.own_customer_merge_reason_required))
                        .setPositiveButton("OK", null).show()
                } else actions.reviewCustomerMerge(
                    request.id, request.version, approve, reasonText, if (approve) resolution.toString() else "{}"
                )
            }.show()
    }

    private fun showProfileDialog(profile: OwnCustomerProfile) {
        val name = input("Customer display name").apply { setText(profile.displayName) }
        val email = input("Email", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS).apply { setText(profile.email) }
        val language = spinner(listOf("bn", "en")).apply { setSelection(if (profile.preferredLanguage == "en") 1 else 0) }
        val notes = input("Internal CRM notes").apply { setText(profile.notes) }
        AlertDialog.Builder(context).setTitle("Customer CRM profile")
            .setView(form(listOf(name, email, language, notes))).setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                actions.saveProfile(profile.customerKey, name.text.toString(), email.text.toString(),
                    language.selectedItem.toString(), notes.text.toString())
            }.show()
    }

    private fun showAddressDialog(customerKey: String) {
        val labelField = input("Address label (Home / Office)")
        val recipient = input("Recipient name")
        val phone = input("Contact phone")
        val address = input("Address line")
        val area = input("Area / Thana")
        val city = input("City")
        val postal = input("Postal code")
        val instruction = input("Delivery instruction")
        val default = CheckBox(context).apply { text = "Set as default address" }
        AlertDialog.Builder(context).setTitle("Customer address")
            .setView(form(listOf(labelField, recipient, phone, address, area, city, postal, instruction, default)))
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save address") { _, _ ->
                actions.saveAddress(customerKey, OwnCustomerAddressDraft(
                    label = labelField.text.toString(), recipientName = recipient.text.toString(),
                    phone = phone.text.toString(), addressLine = address.text.toString(),
                    area = area.text.toString(), city = city.text.toString(),
                    postalCode = postal.text.toString(), deliveryInstruction = instruction.text.toString(),
                    isDefault = default.isChecked
                ))
            }.show()
    }

    private fun showConsentDialog(customerKey: String) {
        val channels = listOf("email", "sms", "whatsapp", "push", "phone")
        val channel = spinner(channels)
        val source = input("Explicit consent source")
        val evidence = input("Evidence reference (optional)")
        val fields = form(listOf(channel, source, evidence))
        AlertDialog.Builder(context).setTitle("Communication consent")
            .setView(fields).setNegativeButton("Cancel", null)
            .setNeutralButton("Revoke consent") { _, _ ->
                actions.recordConsent(customerKey, channels[channel.selectedItemPosition], false, source.text.toString(), evidence.text.toString())
            }
            .setPositiveButton("Grant consent") { _, _ ->
                actions.recordConsent(customerKey, channels[channel.selectedItemPosition], true, source.text.toString(), evidence.text.toString())
            }.show()
    }

    private fun showTicketDialog(customerKey: String) {
        val category = input("Category")
        val priorities = listOf("low", "normal", "high", "urgent")
        val priority = spinner(priorities)
        val subject = input("Ticket subject")
        val description = input("Issue description")
        val orderId = input("Related Own order ID (optional)")
        AlertDialog.Builder(context).setTitle("Create support ticket")
            .setView(form(listOf(category, priority, subject, description, orderId)))
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create ticket") { _, _ ->
                actions.createSupportTicket(
                    customerKey, category.text.toString(), priorities[priority.selectedItemPosition],
                    subject.text.toString(), description.text.toString(), orderId.text.toString(), null
                )
            }.show()
    }

    private fun showMergeDialog(sourceKey: String) {
        val targetKey = input("Target canonical customer key (user:/phone:/order:)")
        val reason = input("Merge reason (minimum 10 characters)")
        AlertDialog.Builder(context).setTitle("Request customer identity merge")
            .setMessage("Conflicting non-empty name/email বা দুইটি default address থাকলে আগে conflict manually resolve করতে হবে। Approval ছাড়া merge হবে না।")
            .setView(form(listOf(targetKey, reason))).setNegativeButton("Cancel", null)
            .setPositiveButton("Submit merge request") { _, _ ->
                actions.requestCustomerMerge(sourceKey, targetKey.text.toString().trim(), reason.text.toString())
            }.show()
    }

    private fun showFeedbackDialog(customerKey: String) {
        val ratingValues = (1..5).map(Int::toString)
        val rating = spinner(ratingValues)
        val sourceValues = listOf("website", "android_app", "phone", "social", "imported", "other")
        val source = spinner(sourceValues)
        val orderId = input("Related Own order ID")
        val productId = input("Related Own product ID (optional)")
        val comment = input("Customer feedback / review")
        comment.minLines = 3
        comment.setSingleLine(false)
        AlertDialog.Builder(context).setTitle("Record customer feedback")
            .setView(form(listOf(rating, source, orderId, productId, comment)))
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Submit for moderation") { _, _ ->
                actions.recordFeedback(
                    customerKey, ratingValues[rating.selectedItemPosition].toInt(),
                    comment.text.toString(), sourceValues[source.selectedItemPosition],
                    orderId.text.toString(), productId.text.toString()
                )
            }.show()
    }

    private fun showPrivacyRequestDialog(customerKey: String) {
        val types = listOf("access_export", "deletion")
        val type = spinner(types)
        val reason = input("Customer request / reason")
        AlertDialog.Builder(context).setTitle("Customer privacy request")
            .setMessage("Deletion request approval শুধুমাত্র policy review queue-তে যাবে; data automatically delete হবে না।")
            .setView(form(listOf(type, reason))).setNegativeButton("Cancel", null)
            .setPositiveButton("Submit") { _, _ ->
                actions.createPrivacyRequest(customerKey, types[type.selectedItemPosition], reason.text.toString())
            }.show()
    }

    private fun showTemplateDialog() {
        val code = input("Unique template code")
        val title = input("Template title")
        val category = input("Category")
        val locales = listOf("bn", "en")
        val locale = spinner(locales)
        val body = input("Verified response text")
        body.minLines = 3
        body.setSingleLine(false)
        AlertDialog.Builder(context).setTitle("Create response template")
            .setView(form(listOf(code, title, category, locale, body))).setNegativeButton("Cancel", null)
            .setPositiveButton("Submit for review") { _, _ ->
                actions.createResponseTemplate(
                    code.text.toString(), title.text.toString(), category.text.toString(),
                    locales[locale.selectedItemPosition], body.text.toString()
                )
            }.show()
    }

    private fun showTicketMessageDialog(ticketId: String, visibility: String) {
        val body = input("Message body")
        val channelOptions = listOf("email", "sms", "whatsapp", "push")
        val channel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channelOptions)
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(body, spaced())
            if (visibility == "customer") {
                addView(label(context.getString(R.string.own_customer_notification_channel), 12f, MUTED), spaced())
                addView(channel, spaced())
            }
        }
        AlertDialog.Builder(context).setTitle(if (visibility == "customer") "Customer-visible message" else "Internal note")
            .setMessage(
                if (visibility == "customer") context.getString(R.string.own_customer_notification_consent_policy)
                else "Internal note only. No outbound notification is queued."
            )
            .setView(panel).setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val text = body.text.toString().trim()
                if (text.isBlank()) {
                    AlertDialog.Builder(context).setMessage("Message body is required.")
                        .setPositiveButton("OK", null).show()
                } else {
                    actions.addTicketMessage(
                        ticketId, visibility, text, null,
                        if (visibility == "customer") channel.selectedItem?.toString().orEmpty() else ""
                    )
                }
            }.show()
    }

    private fun showTemplateResponseDialog(ticketId: String) {
        val templates = stateTemplates
        if (templates.isEmpty()) {
            actions.loadResponseTemplates()
            return
        }
        var selected = 0
        AlertDialog.Builder(context).setTitle("Approved customer response")
            .setSingleChoiceItems(templates.map { "${it.code} • ${it.title}" }.toTypedArray(), selected) { dialog, which ->
                selected = which
                dialog.dismiss()
                val template = templates[selected]
                val channels = listOf("email", "sms", "whatsapp", "push")
                val channel = android.widget.Spinner(context).apply {
                    adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels)
                }
                val panel = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(label(context.getString(R.string.own_customer_notification_channel), 12f, MUTED), spaced())
                    addView(channel, spaced())
                }
                AlertDialog.Builder(context).setTitle(template.title).setMessage(
                    template.body + "\n\n" + context.getString(R.string.own_customer_notification_consent_policy)
                ).setView(panel)
                    .setNegativeButton(context.getString(R.string.common_cancel), null)
                    .setPositiveButton(context.getString(R.string.own_customer_notification_enqueue)) { _, _ ->
                        actions.addTicketMessage(
                            ticketId, "customer", template.body, template.id,
                            channel.selectedItem?.toString().orEmpty()
                        )
                    }.show()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showSatisfactionSurveyDialog(ticketId: String) {
        val templates = state.responseTemplates.filter {
            it.status == "approved" && it.body.contains("{{survey_token}}")
        }
        if (templates.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(context.getString(R.string.own_customer_survey_template_required))
                .setPositiveButton(context.getString(R.string.common_ok), null).show()
            return
        }
        val templateSpinner = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, templates.map { it.title }
            )
        }
        val channels = listOf("email", "sms", "whatsapp", "push")
        val channelSpinner = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels)
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(label(context.getString(R.string.own_customer_survey_template), 12f, MUTED), spaced())
            addView(templateSpinner, spaced())
            addView(label(context.getString(R.string.own_customer_notification_channel), 12f, MUTED), spaced())
            addView(channelSpinner, spaced())
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_customer_survey_invite))
            .setMessage(context.getString(R.string.own_customer_survey_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_customer_notification_enqueue)) { _, _ ->
                val template = templates.getOrNull(templateSpinner.selectedItemPosition) ?: return@setPositiveButton
                actions.createSupportTicketSatisfactionSurvey(
                    ticketId, template.id, channelSpinner.selectedItem?.toString().orEmpty()
                )
            }.show()
    }

    private fun showRootCauseDialog(ticketId: String, surveyId: String?) {
        val codes = listOf("delivery", "product_quality", "communication", "billing", "return_refund", "process", "training", "other")
        val severities = listOf("low", "medium", "high", "critical")
        val code = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, codes)
        }
        val severity = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, severities)
        }
        val description = input(context.getString(R.string.own_customer_root_cause_description))
        description.minLines = 2
        val owner = input(context.getString(R.string.own_customer_root_cause_owner_id_optional))
        val due = input(context.getString(R.string.own_customer_root_cause_due_at_optional))
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(code, spaced()); addView(severity, spaced())
            addView(description, spaced()); addView(owner, spaced()); addView(due, spaced())
        }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_customer_root_cause_add))
            .setView(panel).setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                if (description.text.toString().trim().length !in 4..2000) {
                    AlertDialog.Builder(context).setMessage(context.getString(R.string.own_customer_root_cause_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null).show()
                } else actions.createSupportTicketRootCause(
                    ticketId, surveyId, code.selectedItem.toString(), severity.selectedItem.toString(),
                    description.text.toString().trim(), owner.text.toString().trim().ifBlank { null },
                    due.text.toString().trim().ifBlank { null }
                )
            }.show()
    }

    private fun showRootCauseUpdateDialog(ticketId: String, root: OwnSupportTicketRootCause) {
        val statuses = listOf("open", "in_progress", "resolved", "cancelled")
        val status = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, statuses)
            setSelection(statuses.indexOf(root.status).coerceAtLeast(0))
        }
        val owner = input(context.getString(R.string.own_customer_root_cause_owner_id_optional, root.actionOwner))
        val due = input(context.getString(R.string.own_customer_root_cause_due_at_optional, root.dueAt))
        val note = input(context.getString(R.string.own_customer_root_cause_resolution_note))
        note.minLines = 2
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(status, spaced()); addView(owner, spaced()); addView(due, spaced()); addView(note, spaced())
        }
        AlertDialog.Builder(context).setTitle(context.getString(R.string.own_customer_root_cause_update))
            .setView(panel).setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                if (note.text.toString().trim().length !in 4..2000) {
                    AlertDialog.Builder(context).setMessage(context.getString(R.string.own_customer_root_cause_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null).show()
                } else actions.updateSupportTicketRootCause(
                    ticketId, root.id, root.version, status.selectedItem.toString(),
                    owner.text.toString().trim().ifBlank { null },
                    due.text.toString().trim().ifBlank { null }, note.text.toString().trim()
                )
            }.show()
    }

    private fun showCallAttemptDialog(ticketId: String) {
        val outcomes = listOf(
            "connected", "no_answer", "busy", "voicemail",
            "wrong_number", "callback_requested", "customer_declined", "not_applicable"
        )
        val outcome = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, outcomes)
        }
        val duration = input(context.getString(R.string.own_customer_call_attempt_duration))
        duration.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        val followUp = input(context.getString(R.string.own_customer_call_attempt_follow_up_input))
        val note = input(context.getString(R.string.own_customer_call_attempt_note))
        note.minLines = 2
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(outcome, spaced())
            addView(duration, spaced())
            addView(followUp, spaced())
            addView(note, spaced())
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_customer_call_attempt_add))
            .setMessage(context.getString(R.string.own_customer_call_attempt_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_customer_call_attempt_save)) { _, _ ->
                val durationSeconds = duration.text.toString().trim().ifBlank { "0" }.toIntOrNull()
                val followUpText = followUp.text.toString().trim().ifBlank { null }
                val noteText = note.text.toString().trim()
                val selectedOutcome = outcome.selectedItem?.toString().orEmpty()
                if (durationSeconds == null || durationSeconds !in 0..3600 ||
                    (selectedOutcome == "callback_requested" && followUpText == null) ||
                    noteText.length !in 4..2000
                ) {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_customer_call_attempt_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null).show()
                } else actions.recordSupportTicketCallAttempt(
                    ticketId, selectedOutcome, durationSeconds, followUpText, noteText
                )
            }.show()
    }

    private fun showTicketUpdateDialog(ticket: OwnSupportTicket) {
        val statuses = listOf("open", "in_progress", "waiting_customer", "resolved", "closed", "rejected")
        val status = spinner(statuses).apply { setSelection(statuses.indexOf(ticket.status).coerceAtLeast(0)) }
        val reason = input("Update reason")
        AlertDialog.Builder(context).setTitle("Update ${ticket.ticketNumber}")
            .setView(form(listOf(status, reason))).setNegativeButton("Cancel", null)
            .setPositiveButton("Save status") { _, _ ->
                actions.updateTicket(ticket.id, statuses[status.selectedItemPosition], ticket.assignedTo, ticket.slaTargetAt, reason.text.toString())
            }.show()
    }

    private fun showReasonDialog(title: String, submit: (String) -> Unit) {
        val reason = input("Reason")
        AlertDialog.Builder(context).setTitle(title).setView(reason)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Submit") { _, _ -> submit(reason.text.toString()) }.show()
    }

    private fun input(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT) =
        EditText(context).apply { hint = hintText; inputType = type; setSingleLine(true) }

    private fun spinner(values: List<String>) = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, values)
    }

    private fun form(views: List<android.view.View>) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(4))
        views.forEach { addView(it, spaced()) }
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            setColor(Color.WHITE); cornerRadius = dp(15).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
        setPadding(dp(14), dp(12), dp(14), dp(12))
    }

    private fun shareCustomerExport(profile: OwnCustomerProfile) {
        val payload = JSONObject()
            .put("customer_key", profile.customerKey)
            .put("display_name", profile.displayName)
            .put("email", profile.email)
            .put("preferred_language", profile.preferredLanguage)
            .put("notes", profile.notes)
            .put("addresses", JSONArray().apply { profile.addresses.forEach { address ->
                put(JSONObject().put("label", address.label).put("recipient_name", address.recipientName)
                    .put("phone", address.phone).put("address", address.addressLine)
                    .put("area", address.area).put("city", address.city).put("postal_code", address.postalCode))
            } })
            .put("consents", JSONArray().apply { profile.consents.forEach { consent ->
                put(JSONObject().put("channel", consent.channel).put("granted", consent.granted)
                    .put("source", consent.source).put("recorded_at", consent.recordedAt))
            } })
            .put("orders", JSONArray().apply { profile.orders.forEach { order ->
                put(JSONObject().put("order_id", order.orderId).put("status", order.status)
                    .put("created_at", order.createdAt).put("phone", order.phone).put("address", order.address))
            } })
            .put("support_tickets", JSONArray().apply { profile.tickets.forEach { ticket ->
                put(JSONObject().put("ticket_no", ticket.ticketNumber).put("subject", ticket.subject)
                    .put("status", ticket.status).put("created_at", ticket.createdAt))
            } })
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, "Approved Own Business Customer Data Export")
            putExtra(Intent.EXTRA_TEXT, payload.toString(2))
        }
        context.startActivity(Intent.createChooser(intent, "Customer data export share করুন"))
    }

    private fun shareCsv() {
        if (currentCustomers.isEmpty()) return
        val csv = buildString {
            appendLine("customer_key,customer_name,phone,address,own_order_count,last_order_at")
            currentCustomers.forEach { customer ->
                appendLine(listOf(
                    customer.customerKey, customer.customerName, customer.phone,
                    customer.address, customer.orderCount.toString(), customer.lastOrderAt
                ).joinToString(",") { cell(it) })
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Business Customers")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "গ্রাহক রিপোর্ট শেয়ার করুন"))
    }

    private fun cell(value: String) = "\"" + value.replace("\"", "\"\"") + "\""

    private fun button(value: String, action: () -> Unit) = Button(context).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun spaced() = LinearLayout.LayoutParams(
        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val VISIBLE = android.view.View.VISIBLE
        const val GONE = android.view.View.GONE
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val DANGER = AdminDesignTokens.Status.error
    }
}
