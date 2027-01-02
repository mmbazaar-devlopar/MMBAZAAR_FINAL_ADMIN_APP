package com.mmbazaar.admin.feature.ownbusiness.marketing.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import org.json.JSONObject
import org.json.JSONArray
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreviewLine
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnReferralAttributionDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCustomerContactVerificationDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnRepeatPurchaseReminderDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnRepeatPurchaseReminderPolicy
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnStaleOrderFollowupDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnStaleOrderFollowupPolicy
import java.util.UUID

class OwnOfferPolicyView(context: Context, private val actions: Actions) : LinearLayout(context) {
    interface Actions {
        fun reload()
        fun filter(kind: String)
        fun search(query: String)
        fun open(id: String)
        fun save(id: String?, version: Long?, kind: String, name: String, code: String?, policy: JSONObject, reason: String)
        fun transition(action: String, reason: String)
        fun previewCoupon(code: String, channel: String, items: List<OwnCouponPreviewLine>)
        fun previewReferralLoyalty(policyId: String, customerKey: String)
        fun recordCustomerContactVerification(draft: OwnCustomerContactVerificationDraft)
        fun recordReferralAttribution(draft: OwnReferralAttributionDraft)
        fun reloadRepeatPurchasePolicies()
        fun selectRepeatPurchasePolicy(policyId: String)
        fun saveRepeatPurchasePolicy(policyId: String?, expectedVersion: Long?, draft: OwnRepeatPurchaseReminderDraft)
        fun transitionRepeatPurchasePolicy(action: String, reason: String)
        fun previewRepeatPurchaseReminder(policyId: String, customerKey: String, channel: String)
        fun reloadStaleOrderFollowupPolicies()
        fun selectStaleOrderFollowupPolicy(policyId: String)
        fun saveStaleOrderFollowupPolicy(policyId: String?, expectedVersion: Long?, draft: OwnStaleOrderFollowupDraft)
        fun transitionStaleOrderFollowupPolicy(action: String, reason: String)
        fun previewStaleOrderFollowup(policyId: String, customerKey: String, channel: String)
        fun clearSelection()
    }

    private val list = LinearLayout(context).apply { orientation = VERTICAL }
    private val detail = LinearLayout(context).apply { orientation = VERTICAL }
    private val status = TextView(context)
    private val error = TextView(context).apply { setTextColor(Color.rgb(180, 45, 45)) }
    private val notice = TextView(context).apply { setTextColor(Color.rgb(40, 120, 80)) }
    private val kindFilter = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
            listOf("all", "coupon", "referral", "loyalty"))
    }
    private val search = EditText(context).apply { hint = "Search policy name or code"; singleLine = true }
    private val previewCode = EditText(context).apply { hint = "Approved coupon code"; singleLine = true }
    private val previewItems = EditText(context).apply {
        hint = """Cart JSON: [{"product_id":"OWN_PRODUCT_ID","quantity":1}]"""
        minLines = 3
        gravity = android.view.Gravity.TOP
    }
    private val previewChannel = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
            listOf("website", "app", "social", "messaging", "offline"))
    }
    private val previewResult = TextView(context).apply { setTextColor(Color.rgb(45, 50, 55)); textSize = 12f }
    private val qualificationCustomerKey = EditText(context).apply { hint = "Own customer key (user:…, phone:…, order:…)"; singleLine = true }
    private val qualificationResult = TextView(context).apply { setTextColor(Color.rgb(45, 50, 55)); textSize = 12f }
    private var selectedPolicy: com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicy? = null
    private val retentionList = LinearLayout(context).apply { orientation = VERTICAL }
    private val retentionDetail = LinearLayout(context).apply { orientation = VERTICAL }
    private val retentionCustomerKey = EditText(context).apply { hint = "Own customer key (user:…, phone:…, order:…)"; singleLine = true }
    private val retentionChannelCodes = listOf("email", "sms", "whatsapp", "push")
    private val retentionChannel = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf(
            context.getString(R.string.own_marketing_retention_select_channel),
            context.getString(R.string.own_marketing_retention_channel_email),
            context.getString(R.string.own_marketing_retention_channel_sms),
            context.getString(R.string.own_marketing_retention_channel_whatsapp),
            context.getString(R.string.own_marketing_retention_channel_push)
        ))
    }
    private val retentionPreviewResult = TextView(context).apply { setTextColor(Color.rgb(45, 50, 55)); textSize = 12f }
    private var selectedRetentionPolicy: OwnRepeatPurchaseReminderPolicy? = null
    private val followupList = LinearLayout(context).apply { orientation = VERTICAL }
    private val followupDetail = LinearLayout(context).apply { orientation = VERTICAL }
    private val followupCustomerKey = EditText(context).apply { hint = context.getString(R.string.own_marketing_followup_customer_key_hint); singleLine = true }
    private val followupChannel = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf(
            context.getString(R.string.own_marketing_retention_select_channel),
            context.getString(R.string.own_marketing_retention_channel_email),
            context.getString(R.string.own_marketing_retention_channel_sms),
            context.getString(R.string.own_marketing_retention_channel_whatsapp),
            context.getString(R.string.own_marketing_retention_channel_push)
        ))
    }
    private val followupPreviewResult = TextView(context).apply { setTextColor(Color.rgb(45, 50, 55)); textSize = 12f }
    private var selectedFollowupPolicy: OwnStaleOrderFollowupPolicy? = null

    init {
        orientation = VERTICAL
        setPadding(0, dp(18), 0, dp(12))
        addView(TextView(context).apply {
            text = "Coupon, Referral & Loyalty Policies"
            textSize = 18f
            setTextColor(Color.rgb(32, 38, 45))
            setPadding(0, dp(8), 0, dp(8))
        })
        addView(TextView(context).apply {
            text = "Own Business only. Approved rules remain configuration records; this module does not issue coupons, apply discounts or post rewards."
            textSize = 12f
            setTextColor(Color.DKGRAY)
        })
        addView(kindFilter, params())
        addView(search, params())
        addView(button("Refresh policies") { actions.reload() }, params())
        addView(button("Create policy") { showEditor(null) }, params())
        addView(status, params())
        addView(error, params())
        addView(notice, params())
        addView(list, params())
        addView(detail, params())
        addView(label("Read-only coupon quote preview", 16f, true), params())
        addView(label("Uses current active Own product prices. Does not apply a discount or consume a usage/budget cap.", 11f), params())
        addView(previewCode, params())
        addView(previewChannel, params())
        addView(previewItems, params())
        addView(button("Calculate quote preview") {
            val lines = runCatching {
                val rows = JSONArray(previewItems.text.toString())
                buildList {
                    for (i in 0 until rows.length()) {
                        val row = rows.getJSONObject(i)
                        add(OwnCouponPreviewLine(row.getString("product_id"), row.getInt("quantity")))
                    }
                }
            }.getOrNull()
            if (lines.isNullOrEmpty()) {
                android.widget.Toast.makeText(context, "Enter a valid cart JSON array.", android.widget.Toast.LENGTH_LONG).show()
            } else {
                actions.previewCoupon(previewCode.text.toString(), previewChannel.selectedItem.toString(), lines)
            }
        }, params())
        addView(previewResult, params())
        addView(label("Read-only Referral & Loyalty qualification preview", 16f, true), params())
        addView(label("Select an approved referral or loyalty policy, then enter an existing Own customer identity. Preview never issues rewards or points.", 11f), params())
        addView(qualificationCustomerKey, params())
        addView(button("Preview qualification") {
            val policy = selectedPolicy
            if (policy == null || policy.status != "approved" || policy.kind !in setOf("referral", "loyalty")) {
                android.widget.Toast.makeText(context, "Open an approved referral or loyalty policy first.", android.widget.Toast.LENGTH_LONG).show()
            } else if (qualificationCustomerKey.text.toString().trim().isBlank()) {
                android.widget.Toast.makeText(context, "Enter an Own customer key.", android.widget.Toast.LENGTH_LONG).show()
            } else actions.previewReferralLoyalty(policy.id, qualificationCustomerKey.text.toString())
        }, params())
        addView(qualificationResult, params())
        addView(label(context.getString(R.string.own_marketing_retention_section_title), 16f, true), params())
        addView(label(context.getString(R.string.own_marketing_retention_section_note), 11f), params())
        addView(button(context.getString(R.string.own_marketing_retention_refresh)) { actions.reloadRepeatPurchasePolicies() }, params())
        addView(button(context.getString(R.string.own_marketing_retention_create)) { showRepeatPolicyEditor(null) }, params())
        addView(retentionList, params())
        addView(retentionDetail, params())
        addView(retentionCustomerKey.apply { hint = context.getString(R.string.own_marketing_retention_customer_key_hint) }, params())
        addView(retentionChannel, params())
        addView(button(context.getString(R.string.own_marketing_retention_preview)) {
            val policy = selectedRetentionPolicy
            val customerKey = retentionCustomerKey.text.toString().trim()
            val channel = retentionChannelCodes.getOrNull(retentionChannel.selectedItemPosition - 1)
            if (policy == null || policy.status != "approved") {
                android.widget.Toast.makeText(context, context.getString(R.string.own_marketing_retention_approved_policy_required), android.widget.Toast.LENGTH_LONG).show()
            } else if (customerKey.isBlank()) {
                android.widget.Toast.makeText(context, context.getString(R.string.own_marketing_retention_customer_key_required), android.widget.Toast.LENGTH_LONG).show()
            } else if (channel == null) {
                android.widget.Toast.makeText(context, context.getString(R.string.own_marketing_retention_select_channel), android.widget.Toast.LENGTH_LONG).show()
            } else actions.previewRepeatPurchaseReminder(policy.id, customerKey, channel)
        }, params())
        addView(retentionPreviewResult, params())
        addView(label(context.getString(R.string.own_marketing_followup_section_title), 16f, true), params())
        addView(label(context.getString(R.string.own_marketing_followup_section_note), 11f), params())
        addView(button(context.getString(R.string.own_marketing_followup_refresh)) { actions.reloadStaleOrderFollowupPolicies() }, params())
        addView(button(context.getString(R.string.own_marketing_followup_create)) { showStaleOrderFollowupEditor(null) }, params())
        addView(followupList, params())
        addView(followupDetail, params())
        addView(followupCustomerKey, params())
        addView(followupChannel, params())
        addView(button(context.getString(R.string.own_marketing_followup_preview)) {
            val policy = selectedFollowupPolicy
            val customerKey = followupCustomerKey.text.toString().trim()
            val channel = listOf("email", "sms", "whatsapp", "push").getOrNull(followupChannel.selectedItemPosition - 1)
            if (policy == null || policy.status != "approved") {
                android.widget.Toast.makeText(context, context.getString(R.string.own_marketing_followup_approved_policy_required), android.widget.Toast.LENGTH_LONG).show()
            } else if (customerKey.isBlank()) {
                android.widget.Toast.makeText(context, context.getString(R.string.own_marketing_followup_customer_key_required), android.widget.Toast.LENGTH_LONG).show()
            } else if (channel == null) {
                android.widget.Toast.makeText(context, context.getString(R.string.own_marketing_retention_select_channel), android.widget.Toast.LENGTH_LONG).show()
            } else actions.previewStaleOrderFollowup(policy.id, customerKey, channel)
        }, params())
        addView(followupPreviewResult, params())
        kindFilter.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                actions.filter(kindFilter.selectedItem?.toString() ?: "all")
            }
        }
        actions.reloadRepeatPurchasePolicies()
        actions.reloadStaleOrderFollowupPolicies()
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                actions.search(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
    }

    fun render(state: OwnOfferPolicyState) {
        selectedPolicy = state.selected
        selectedRetentionPolicy = state.selectedRetentionPolicy
        selectedFollowupPolicy = state.selectedFollowupPolicy
        retentionPreviewResult.text = state.retentionPreview?.let(::formatRetentionPreview)
            ?: if (state.retentionPreviewLoading) context.getString(R.string.own_marketing_retention_calculating) else ""
        retentionList.removeAllViews()
        state.retentionPolicies.forEach { policy ->
            val card = LinearLayout(context).apply { orientation = VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(8)); setBackgroundColor(Color.rgb(246, 247, 248)) }
            card.addView(label(policy.name, 14f, true), params())
            card.addView(label(context.getString(R.string.own_marketing_retention_policy_card_summary,
                localizedRetentionPolicyStatus(policy.status), policy.version, policy.minimumDaysAfterDelivery,
                policy.maxCustomerMessagesPerWindow, policy.frequencyWindowDays), 10f), params())
            card.addView(button(context.getString(R.string.own_marketing_retention_open_policy)) { actions.selectRepeatPurchasePolicy(policy.id) }, params())
            retentionList.addView(card, params())
        }
        retentionDetail.removeAllViews()
        state.selectedRetentionPolicy?.let { policy ->
            val card = LinearLayout(context).apply { orientation = VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(10)); setBackgroundColor(Color.rgb(249, 249, 247)) }
            card.addView(label(policy.name, 15f, true), params())
            card.addView(label(context.getString(R.string.own_marketing_retention_policy_version,
                localizedRetentionPolicyStatus(policy.status), policy.version), 11f), params())
            card.addView(label(context.getString(R.string.own_marketing_retention_policy_details,
                policy.minimumDaysAfterDelivery, policy.maxCustomerMessagesPerWindow,
                policy.frequencyWindowDays, policy.allowedChannels.joinToString { localizedRetentionChannel(it) }), 11f), params())
            policy.events.forEach { event -> card.addView(label(
                context.getString(R.string.own_marketing_retention_event_summary,
                    localizedRetentionEvent(event.eventType), localizedRetentionPolicyStatus(event.fromStatus),
                    localizedRetentionPolicyStatus(event.toStatus), event.reason), 10f), params()) }
            if (!state.retentionSaving) {
                if (policy.status in setOf("draft", "rejected")) {
                    card.addView(button(context.getString(R.string.own_marketing_retention_edit)) { showRepeatPolicyEditor(policy) }, params())
                    card.addView(button(context.getString(R.string.own_marketing_retention_submit)) { askRetentionReason("submit") }, params())
                }
                if (policy.status == "in_review" && state.canApprove) {
                    card.addView(button(context.getString(R.string.own_marketing_retention_approve)) { askRetentionReason("approve") }, params())
                    card.addView(button(context.getString(R.string.own_marketing_retention_reject)) { askRetentionReason("reject") }, params())
                }
                if (policy.status in setOf("draft", "rejected", "approved")) {
                    card.addView(button(context.getString(R.string.own_marketing_retention_archive)) { askRetentionReason("archive") }, params())
                }
            }
            retentionDetail.addView(card, params())
        }
        followupPreviewResult.text = state.followupPreview?.let(::formatFollowupPreview)
            ?: if (state.followupPreviewLoading) context.getString(R.string.own_marketing_followup_calculating) else ""
        followupList.removeAllViews()
        state.followupPolicies.forEach { policy ->
            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setBackgroundColor(Color.rgb(246, 247, 248))
            }
            card.addView(label(policy.name, 14f, true), params())
            card.addView(label(context.getString(R.string.own_marketing_followup_policy_card_summary,
                localizedRetentionPolicyStatus(policy.status), policy.version, policy.minimumDaysWithoutProgress,
                policy.maxCustomerMessagesPerWindow, policy.frequencyWindowDays), 10f), params())
            card.addView(button(context.getString(R.string.own_marketing_followup_open_policy)) {
                actions.selectStaleOrderFollowupPolicy(policy.id)
            }, params())
            followupList.addView(card, params())
        }
        followupDetail.removeAllViews()
        state.selectedFollowupPolicy?.let { policy ->
            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(Color.rgb(249, 249, 247))
            }
            card.addView(label(policy.name, 15f, true), params())
            card.addView(label(context.getString(R.string.own_marketing_followup_policy_version,
                localizedRetentionPolicyStatus(policy.status), policy.version), 11f), params())
            card.addView(label(context.getString(R.string.own_marketing_followup_policy_details,
                policy.minimumDaysWithoutProgress, policy.maxCustomerMessagesPerWindow,
                policy.frequencyWindowDays, policy.allowedChannels.joinToString { localizedRetentionChannel(it) }), 11f), params())
            policy.events.forEach { event ->
                card.addView(label(context.getString(R.string.own_marketing_retention_event_summary,
                    localizedRetentionEvent(event.eventType), localizedRetentionPolicyStatus(event.fromStatus),
                    localizedRetentionPolicyStatus(event.toStatus), event.reason), 10f), params())
            }
            if (!state.followupSaving) {
                if (policy.status in setOf("draft", "rejected")) {
                    card.addView(button(context.getString(R.string.own_marketing_retention_edit)) {
                        showStaleOrderFollowupEditor(policy)
                    }, params())
                    card.addView(button(context.getString(R.string.own_marketing_retention_submit)) {
                        askFollowupReason("submit")
                    }, params())
                }
                if (policy.status == "in_review" && state.canApprove) {
                    card.addView(button(context.getString(R.string.own_marketing_retention_approve)) {
                        askFollowupReason("approve")
                    }, params())
                    card.addView(button(context.getString(R.string.own_marketing_retention_reject)) {
                        askFollowupReason("reject")
                    }, params())
                }
                if (policy.status in setOf("draft", "rejected", "approved")) {
                    card.addView(button(context.getString(R.string.own_marketing_retention_archive)) {
                        askFollowupReason("archive")
                    }, params())
                }
            }
            followupDetail.addView(card, params())
        }
        qualificationResult.text = state.qualificationPreview?.let(::formatQualificationPreview)
            ?: if (state.qualificationLoading) "Calculating qualification preview…" else ""
        status.text = if (state.loading) "Loading…" else "Showing ${state.policies.size} of ${state.totalCount} policies"
        error.text = state.error.orEmpty()
        notice.text = state.notice.orEmpty()
        state.couponPreview?.let { preview ->
            previewResult.text = buildString {
                append(if (preview.eligible) "Quote eligible (preview only)" else "Quote blocked")
                append("\nCode: ").append(preview.code).append(" • ").append(preview.channel)
                if (preview.policyName.isNotBlank()) append("\nPolicy: ").append(preview.policyName)
                append("\nItems: ").append(preview.itemCount)
                append("\nSubtotal: ").append(preview.subtotal.toPlainString())
                append("\nEstimated discount: ").append(preview.discountAmount.toPlainString())
                append("\nPayable before delivery: ").append(preview.payableBeforeDelivery.toPlainString())
                append("\nUsage caps: ").append(preview.usageCapStatus)
                append("\nBudget: ").append(preview.budgetConsumptionStatus)
                append("\nMargin status: ").append(preview.marginStatus)
                preview.estimatedCostTotal?.let { append("\nEstimated verified product cost: ").append(it.toPlainString()) }
                preview.estimatedMarginAfterDiscount?.let { append("\nEstimated product margin after discount: ").append(it.toPlainString()) }
                preview.marginLines.forEach { line ->
                    append("\n\n").append(line.productTitle).append(" × ").append(line.quantity)
                    append("\nLine subtotal: ").append(line.lineSubtotal.toPlainString())
                    append(" • Discount allocation: ").append(line.allocatedDiscount.toPlainString())
                    append("\nCost status: ").append(line.status)
                    line.verifiedUnitCost?.let { append(" • Unit cost: ").append(it.toPlainString()) }
                    line.estimatedCost?.let { append("\nEstimated cost: ").append(it.toPlainString()) }
                    line.estimatedMargin?.let { append(" • Estimated margin: ").append(it.toPlainString()) }
                }
                preview.blockedReasons.forEach { append("\n• ").append(it) }
                if (preview.marginNote.isNotBlank()) append("\n").append(preview.marginNote)
            }
        } ?: run { previewResult.text = if (state.previewLoading) "Calculating quote…" else "" }
        list.removeAllViews()
        state.policies.forEach { policy ->
            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(Color.rgb(246, 247, 248))
            }
            card.addView(label(policy.name, 15f, true), params())
            card.addView(label(policy.kind.uppercase() + " • " + policy.status.uppercase() +
                " • v" + policy.version + if (policy.code.isNotBlank()) " • " + policy.code else "", 11f), params())
            card.addView(button("Open policy") { actions.open(policy.id) }, params())
            list.addView(card, params())
        }
        detail.removeAllViews()
        state.selected?.let { policy ->
            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
                setBackgroundColor(Color.rgb(249, 249, 247))
            }
            card.addView(label(policy.name, 17f, true), params())
            card.addView(label("${policy.kind.uppercase()} • ${policy.status.uppercase()} • version ${policy.version}", 12f), params())
            if (policy.code.isNotBlank()) card.addView(label("Code: ${policy.code}", 12f), params())
            card.addView(label("Policy configuration", 12f, true), params())
            card.addView(label(policy.policy.toString(2), 11f), params())
            card.addView(label("Created by: ${policy.createdBy} • Updated by: ${policy.updatedBy}", 10f), params())
            if (policy.approvedBy.isNotBlank()) card.addView(label("Approved by: ${policy.approvedBy}", 10f), params())
            if (policy.events.isNotEmpty()) {
                card.addView(label("Immutable history", 13f, true), params())
                policy.events.forEach { event ->
                    card.addView(label("${event.eventType}: ${event.fromStatus} → ${event.toStatus} • ${event.reason}", 10f), params())
                }
            }
            if (!state.saving) {
                if (policy.status == "draft" || policy.status == "rejected") {
                    card.addView(button("Edit draft") { showEditor(policy) }, params())
                    card.addView(button("Submit for approval") { askReason("submit") }, params())
                }
                if (policy.status == "in_review" && state.canApprove) {
                    card.addView(button("Approve policy") { askReason("approve") }, params())
                    card.addView(button("Reject policy") { askReason("reject") }, params())
                }
                if (policy.status in setOf("draft", "rejected", "approved")) {
                    card.addView(button("Archive policy") { askReason("archive") }, params())
                }
            }
            if (policy.kind == "referral" && policy.status == "approved" && !state.referralSaving) {
                card.addView(button("Record evidenced referral attribution") { showReferralAttributionDialog(policy.id) }, params())
            }
            if (policy.kind == "referral" && policy.status == "approved" && !state.verificationSaving) {
                card.addView(button("Record customer contact verification evidence") { showContactVerificationDialog() }, params())
            }
            card.addView(button("Close detail") { actions.clearSelection() }, params())
            detail.addView(card, params())
        }
    }

    private fun showEditor(existing: com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicy?) {
        val panel = LinearLayout(context).apply { orientation = VERTICAL; setPadding(dp(8), dp(4), dp(8), dp(4)) }
        fun field(hintText: String, value: String = "", multiline: Boolean = false) = EditText(context).apply {
            hint = hintText
            setText(value)
            if (multiline) { minLines = 8; gravity = android.view.Gravity.TOP } else singleLine = true
        }
        val kind = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf("coupon", "referral", "loyalty"))
            if (existing != null) setSelection(listOf("coupon", "referral", "loyalty").indexOf(existing.kind).coerceAtLeast(0))
        }
        val name = field("Policy name", existing?.name.orEmpty())
        val code = field("Coupon code (coupon only)", existing?.code.orEmpty())
        fun templateFor(selectedKind: String) = when (selectedKind) {
            "referral" -> """{"max_referrals_per_referrer":10,"referrer_reward_amount":0,"referee_reward_amount":0,"block_self_referral":true,"require_verified_contacts":true,"qualifying_order_required":true}"""
            "loyalty" -> """{"earn_basis":"net_merchandise_amount","points_per_currency_unit":1,"max_points_per_order":100000,"max_redemption_percent":20,"minimum_redemption_points":100,"points_expiry_days":365}"""
            else -> """{"discount_type":"percentage","discount_value":10,"max_discount_amount":100,"budget_amount":10000,"max_uses_per_customer":1,"max_uses_total":100,"stacking_policy":"none","allowed_channels":["website"],"eligible_customer_group":"all","minimum_order_amount":0}"""
        }
        val policy = field("Policy JSON (bounded caps and anti-abuse rules)",
            existing?.policy?.toString(2) ?: templateFor(kind.selectedItem.toString()), true)
        var lastKind = kind.selectedItem.toString()
        kind.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, selectedView: View?, position: Int, id: Long) {
                val selectedKind = kind.selectedItem.toString()
                if (selectedKind != lastKind) {
                    policy.setText(templateFor(selectedKind))
                    lastKind = selectedKind
                }
            }
        }
        listOf(name, code, policy).forEach { panel.addView(it, params()) }
        AlertDialog.Builder(context).setTitle(if (existing == null) "New promotion policy" else "Edit policy draft")
            .setView(panel).setNegativeButton("Cancel", null)
            .setPositiveButton("Save draft") { _, _ ->
                val parsed = runCatching { JSONObject(policy.text.toString()) }.getOrNull()
                if (name.text.toString().trim().length !in 3..120 || parsed == null) {
                    android.widget.Toast.makeText(context, "Enter a policy name and valid JSON object.", android.widget.Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val kindValue = kind.selectedItem.toString()
                val reasonInput = field("Reason for creating/updating this policy")
                AlertDialog.Builder(context).setTitle("Change reason").setView(reasonInput)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Save") { _, _ ->
                        actions.save(existing?.id, existing?.version, kindValue, name.text.toString(),
                            code.text.toString().takeIf { kindValue == "coupon" }, parsed, reasonInput.text.toString())
                    }.show()
            }.show()
    }

    private fun showRepeatPolicyEditor(existing: OwnRepeatPurchaseReminderPolicy?) {
        val panel = LinearLayout(context).apply { orientation = VERTICAL; setPadding(dp(12), dp(6), dp(12), dp(6)) }
        fun textField(hintText: String, value: String = "", numeric: Boolean = false) = EditText(context).apply {
            hint = hintText; setText(value); singleLine = true
            if (numeric) inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val name = textField(context.getString(R.string.own_marketing_retention_editor_name), existing?.name.orEmpty())
        val minimumDays = textField(context.getString(R.string.own_marketing_retention_editor_minimum_days),
            existing?.minimumDaysAfterDelivery?.toString().orEmpty(), true)
        val windowDays = textField(context.getString(R.string.own_marketing_retention_editor_frequency_window),
            existing?.frequencyWindowDays?.toString().orEmpty(), true)
        val messageCap = textField(context.getString(R.string.own_marketing_retention_editor_message_cap),
            existing?.maxCustomerMessagesPerWindow?.toString().orEmpty(), true)
        val channels = listOf("email", "sms", "whatsapp", "push")
        val checks = channels.map { channel -> android.widget.CheckBox(context).apply {
            text = localizedRetentionChannel(channel)
            tag = channel
            isChecked = existing?.allowedChannels?.contains(channel) == true
        } }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_marketing_retention_editor_reason_hint)
            minLines = 2
            gravity = android.view.Gravity.TOP
        }
        listOf(name, minimumDays, windowDays, messageCap).forEach { panel.addView(it, params()) }
        panel.addView(label(context.getString(R.string.own_marketing_retention_allowed_channels), 12f, true), params())
        checks.forEach { panel.addView(it, params()) }
        panel.addView(reason, params())
        AlertDialog.Builder(context).setTitle(context.getString(
            if (existing == null) R.string.own_marketing_retention_editor_new_title
            else R.string.own_marketing_retention_editor_edit_title))
            .setMessage(context.getString(R.string.own_marketing_retention_editor_note))
            .setView(panel).setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_marketing_retention_save_draft)) { _, _ ->
                val min = minimumDays.text.toString().toIntOrNull()
                val window = windowDays.text.toString().toIntOrNull()
                val cap = messageCap.text.toString().toIntOrNull()
                val selectedChannels = checks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (name.text.toString().trim().length !in 3..120 || min == null || min !in 1..3650 || window == null || window !in 1..90 || cap == null || cap !in 1..20 || selectedChannels.isEmpty() || reason.text.toString().trim().length !in 4..500) {
                    android.widget.Toast.makeText(context, context.getString(R.string.own_marketing_retention_editor_validation), android.widget.Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                actions.saveRepeatPurchasePolicy(existing?.id, existing?.version, OwnRepeatPurchaseReminderDraft(
                    name = name.text.toString(), minimumDaysAfterDelivery = min!!, frequencyWindowDays = window!!,
                    maxCustomerMessagesPerWindow = cap!!, allowedChannels = selectedChannels, reason = reason.text.toString()
                ))
            }.show()
    }

    private fun askRetentionReason(action: String) {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_marketing_retention_editor_reason_hint)
            minLines = 2
            gravity = android.view.Gravity.TOP
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_marketing_retention_action_title, localizedRetentionAction(action)))
            .setView(reason)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_marketing_retention_continue)) { _, _ ->
                actions.transitionRepeatPurchasePolicy(action, reason.text.toString())
            }.show()
    }

    private fun formatRetentionPreview(result: JSONObject): String = buildString {
        val previewStatus = result.optString("status")
        append(context.getString(if (result.optBoolean("eligible"))
            R.string.own_marketing_retention_preview_eligible
        else R.string.own_marketing_retention_preview_blocked))
        val reason = localizedRetentionPreviewReason(previewStatus).ifBlank { result.optString("reason") }
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_reason, reason))
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_customer, result.optString("customer_key")))
        append(" • ").append(context.getString(R.string.own_marketing_retention_preview_channel, localizedRetentionChannel(result.optString("channel"))))
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_latest_order, result.optString("last_order_id")))
        append(" • ").append(context.getString(R.string.own_marketing_retention_preview_order_status,
            localizedRetentionOrderStatus(result.optString("last_order_status"))))
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_delivered_at, result.optString("delivered_at")))
        append(" • ").append(context.getString(R.string.own_marketing_retention_preview_days_since_delivery, result.optString("days_since_delivery")))
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_frequency,
            result.optInt("customer_messages_in_window"), result.optInt("max_customer_messages_per_window"),
            result.optInt("frequency_window_days")))
        val consent = result.optJSONObject("latest_channel_consent")
        val consentLabel = if (consent == null) context.getString(R.string.own_marketing_retention_consent_missing)
            else if (consent.optBoolean("granted")) context.getString(R.string.own_marketing_retention_consent_granted)
            else context.getString(R.string.own_marketing_retention_consent_revoked)
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_consent, consentLabel))
        if (consent != null) {
            val consentEventId = consent.optString("consent_event_id").takeIf(String::isNotBlank).orEmpty()
            val consentCreatedAt = consent.optString("created_at").takeIf(String::isNotBlank).orEmpty()
            if (consentEventId.isNotBlank()) {
                append("\n").append(context.getString(
                    R.string.own_marketing_followup_preview_consent_event, consentEventId))
            }
            if (consentCreatedAt.isNotBlank()) {
                append("\n").append(context.getString(
                    R.string.own_marketing_followup_preview_consent_time, consentCreatedAt))
            }
        }
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_execution,
            context.getString(R.string.own_marketing_retention_not_enqueued)))
        append("\n\n").append(context.getString(R.string.own_marketing_retention_frequency_note))
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_only_note))
    }

    private fun localizedRetentionPolicyStatus(value: String): String = when (value) {
        "draft" -> context.getString(R.string.own_marketing_retention_status_draft)
        "in_review" -> context.getString(R.string.own_marketing_retention_status_in_review)
        "approved" -> context.getString(R.string.own_marketing_retention_status_approved)
        "rejected" -> context.getString(R.string.own_marketing_retention_status_rejected)
        "archived" -> context.getString(R.string.own_marketing_retention_status_archived)
        else -> value
    }

    private fun localizedRetentionChannel(value: String): String = when (value) {
        "email" -> context.getString(R.string.own_marketing_retention_channel_email)
        "sms" -> context.getString(R.string.own_marketing_retention_channel_sms)
        "whatsapp" -> context.getString(R.string.own_marketing_retention_channel_whatsapp)
        "push" -> context.getString(R.string.own_marketing_retention_channel_push)
        else -> value
    }

    private fun localizedRetentionAction(value: String): String = when (value) {
        "submit" -> context.getString(R.string.own_marketing_retention_action_submit)
        "approve" -> context.getString(R.string.own_marketing_retention_action_approve)
        "reject" -> context.getString(R.string.own_marketing_retention_action_reject)
        "archive" -> context.getString(R.string.own_marketing_retention_action_archive)
        else -> value
    }

    private fun localizedRetentionEvent(value: String): String = when (value) {
        "created" -> context.getString(R.string.own_marketing_retention_event_created)
        "updated" -> context.getString(R.string.own_marketing_retention_event_updated)
        "submit" -> context.getString(R.string.own_marketing_retention_action_submit)
        "approve" -> context.getString(R.string.own_marketing_retention_action_approve)
        "reject" -> context.getString(R.string.own_marketing_retention_action_reject)
        "archive" -> context.getString(R.string.own_marketing_retention_action_archive)
        else -> value
    }

    private fun localizedRetentionOrderStatus(value: String): String = when (value) {
        "pending" -> context.getString(R.string.own_marketing_retention_order_pending)
        "confirmed" -> context.getString(R.string.own_marketing_retention_order_confirmed)
        "processing" -> context.getString(R.string.own_marketing_retention_order_processing)
        "packed" -> context.getString(R.string.own_marketing_retention_order_packed)
        "dispatched" -> context.getString(R.string.own_marketing_retention_order_dispatched)
        "delivered" -> context.getString(R.string.own_marketing_retention_order_delivered)
        "cancelled" -> context.getString(R.string.own_marketing_retention_order_cancelled)
        else -> value
    }

    private fun localizedRetentionPreviewReason(value: String): String = when (value) {
        "eligible_preview_only" -> context.getString(R.string.own_marketing_retention_reason_eligible)
        "channel_not_allowed" -> context.getString(R.string.own_marketing_retention_reason_channel_not_allowed)
        "no_own_order" -> context.getString(R.string.own_marketing_retention_reason_no_order)
        "delivery_timestamp_missing" -> context.getString(R.string.own_marketing_retention_reason_delivery_timestamp_missing)
        "minimum_days_not_elapsed" -> context.getString(R.string.own_marketing_retention_reason_minimum_days)
        "channel_consent_missing_or_revoked" -> context.getString(R.string.own_marketing_retention_reason_consent_missing)
        "customer_message_frequency_cap_reached" -> context.getString(R.string.own_marketing_retention_reason_frequency_cap)
        "latest_order_not_qualified" -> context.getString(R.string.own_marketing_retention_reason_order_not_qualified)
        else -> ""
    }
    private fun showStaleOrderFollowupEditor(existing: OwnStaleOrderFollowupPolicy?) {
        val panel = LinearLayout(context).apply { orientation = VERTICAL; setPadding(dp(12), dp(6), dp(12), dp(6)) }
        fun field(hintText: String, value: String = "", numeric: Boolean = false) = EditText(context).apply {
            hint = hintText
            setText(value)
            singleLine = true
            if (numeric) inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val name = field(context.getString(R.string.own_marketing_followup_editor_name), existing?.name.orEmpty())
        val minimumDays = field(context.getString(R.string.own_marketing_followup_editor_minimum_days),
            existing?.minimumDaysWithoutProgress?.toString().orEmpty(), true)
        val windowDays = field(context.getString(R.string.own_marketing_retention_editor_frequency_window),
            existing?.frequencyWindowDays?.toString().orEmpty(), true)
        val messageCap = field(context.getString(R.string.own_marketing_retention_editor_message_cap),
            existing?.maxCustomerMessagesPerWindow?.toString().orEmpty(), true)
        val channelCodes = listOf("email", "sms", "whatsapp", "push")
        val checks = channelCodes.map { channel -> android.widget.CheckBox(context).apply {
            text = localizedRetentionChannel(channel)
            tag = channel
            isChecked = existing?.allowedChannels?.contains(channel) == true
        } }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_marketing_retention_editor_reason_hint)
            minLines = 2
            gravity = android.view.Gravity.TOP
        }
        listOf(name, minimumDays, windowDays, messageCap).forEach { panel.addView(it, params()) }
        panel.addView(label(context.getString(R.string.own_marketing_retention_allowed_channels), 12f, true), params())
        checks.forEach { panel.addView(it, params()) }
        panel.addView(reason, params())
        AlertDialog.Builder(context).setTitle(context.getString(
            if (existing == null) R.string.own_marketing_followup_editor_new_title
            else R.string.own_marketing_followup_editor_edit_title))
            .setMessage(context.getString(R.string.own_marketing_followup_editor_note))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_marketing_retention_save_draft)) { _, _ ->
                val minimum = minimumDays.text.toString().toIntOrNull()
                val window = windowDays.text.toString().toIntOrNull()
                val cap = messageCap.text.toString().toIntOrNull()
                val channels = checks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (name.text.toString().trim().length !in 3..120 ||
                    minimum == null || minimum !in 1..3650 ||
                    window == null || window !in 1..90 ||
                    cap == null || cap !in 1..20 ||
                    channels.isEmpty() || reason.text.toString().trim().length !in 4..500
                ) {
                    android.widget.Toast.makeText(context,
                        context.getString(R.string.own_marketing_followup_editor_validation),
                        android.widget.Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                actions.saveStaleOrderFollowupPolicy(existing?.id, existing?.version,
                    OwnStaleOrderFollowupDraft(name.text.toString(), minimum, window, cap, channels, reason.text.toString()))
            }.show()
    }

    private fun askFollowupReason(action: String) {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_marketing_retention_editor_reason_hint)
            minLines = 2
            gravity = android.view.Gravity.TOP
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_marketing_retention_action_title, localizedRetentionAction(action)))
            .setView(reason)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_marketing_retention_continue)) { _, _ ->
                actions.transitionStaleOrderFollowupPolicy(action, reason.text.toString())
            }.show()
    }

    private fun formatFollowupPreview(result: JSONObject): String = buildString {
        append(context.getString(if (result.optBoolean("eligible"))
            R.string.own_marketing_followup_preview_eligible
        else R.string.own_marketing_followup_preview_blocked))
        val policyName = result.optString("policy_name").takeIf(String::isNotBlank).orEmpty()
        val policyVersion = result.optLong("policy_version")
        if (policyName.isNotBlank() && policyVersion > 0) {
            append("\n").append(context.getString(
                R.string.own_marketing_followup_preview_policy, policyName, policyVersion))
        }
        val reason = localizedFollowupPreviewReason(result.optString("status")).ifBlank { result.optString("reason") }
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_reason, reason))
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_customer, result.optString("customer_key")))
        append(" • ").append(context.getString(R.string.own_marketing_retention_preview_channel, localizedRetentionChannel(result.optString("channel"))))
        append("\n").append(context.getString(R.string.own_marketing_followup_preview_latest_order, result.optString("last_order_id")))
        append(" • ").append(context.getString(R.string.own_marketing_retention_preview_order_status,
            localizedRetentionOrderStatus(result.optString("last_order_status"))))
        append("\n").append(context.getString(R.string.own_marketing_followup_preview_last_activity, result.optString("last_activity_at")))
        append(" • ").append(context.getString(R.string.own_marketing_followup_preview_days_since_activity, result.optString("days_since_last_activity")))
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_frequency,
            result.optInt("customer_messages_in_window"), result.optInt("max_customer_messages_per_window"),
            result.optInt("frequency_window_days")))
        val consent = result.optJSONObject("latest_channel_consent")
        val consentLabel = if (consent == null) context.getString(R.string.own_marketing_retention_consent_missing)
            else if (consent.optBoolean("granted")) context.getString(R.string.own_marketing_retention_consent_granted)
            else context.getString(R.string.own_marketing_retention_consent_revoked)
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_consent, consentLabel))
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_execution,
            context.getString(R.string.own_marketing_retention_not_enqueued)))
        append("\n\n").append(context.getString(R.string.own_marketing_followup_frequency_note))
        append("\n").append(context.getString(R.string.own_marketing_retention_preview_only_note))
    }

    private fun localizedFollowupPreviewReason(value: String): String = when (value) {
        "eligible_preview_only" -> context.getString(R.string.own_marketing_followup_reason_eligible)
        "channel_not_allowed" -> context.getString(R.string.own_marketing_followup_reason_channel_not_allowed)
        "no_own_order" -> context.getString(R.string.own_marketing_followup_reason_no_order)
        "order_lifecycle_missing" -> context.getString(R.string.own_marketing_followup_reason_lifecycle_missing)
        "mixed_or_incomplete_own_order" -> context.getString(R.string.own_marketing_followup_reason_not_own)
        "order_not_open_for_followup" -> context.getString(R.string.own_marketing_followup_reason_not_open)
        "activity_timestamp_invalid" -> context.getString(R.string.own_marketing_followup_reason_invalid_activity)
        "minimum_days_not_elapsed" -> context.getString(R.string.own_marketing_followup_reason_minimum_days)
        "channel_consent_missing_or_revoked" -> context.getString(R.string.own_marketing_retention_reason_consent_missing)
        "customer_message_frequency_cap_reached" -> context.getString(R.string.own_marketing_retention_reason_frequency_cap)
        else -> ""
    }

    private fun formatQualificationPreview(result: JSONObject): String = buildString {
        val kind = result.optString("kind")
        append(if (kind == "referral") "Referral qualification" else "Loyalty qualification")
        append("\nPolicy: ").append(result.optString("policy_name"))
        append(" • version ").append(result.optLong("policy_version"))
        append("\nCustomer: ").append(result.optString("customer_key"))
        if (kind == "referral") {
            append("\nStatus: ").append(result.optString("status"))
            val attribution = result.optJSONObject("attribution")
            if (attribution == null) {
                append("\nNo explicit referral attribution has been recorded.")
            } else {
                append("\nReferrer: ").append(attribution.optString("referrer_customer_key"))
                append("\nReferee: ").append(attribution.optString("referee_customer_key"))
                append("\nQualifying order: ").append(attribution.optString("qualifying_order_id"))
                append("\nEvidence: ").append(attribution.optString("evidence_reference"))
                val order = result.optJSONObject("qualifying_order")
                if (order != null) {
                    append("\nOrder qualification: ").append(order.optString("status"))
                    append(" • ").append(order.optString("reason"))
                }
            }
            append("\nPotential referrer reward: ").append(result.optString("referrer_reward_amount", "0"))
            append("\nPotential referee reward: ").append(result.optString("referee_reward_amount", "0"))
            append("\nCurrent contact verification: ").append(result.optBoolean("contact_verification_current"))
            append("\nExecution: ").append(result.optString("execution_status"))
        } else {
            append("\nEarn basis: ").append(result.optString("earn_basis"))
            append("\nPoints per currency unit: ").append(result.optString("points_per_currency_unit"))
            append(" • per-order cap: ").append(result.optInt("max_points_per_order"))
            append("\nEligible orders: ").append(result.optInt("eligible_order_count"))
            append(" • excluded: ").append(result.optInt("excluded_order_count"))
            append("\nEstimated points before expiry: ").append(result.optLong("estimated_points"))
            append("\nMinimum redemption points: ").append(result.optString("minimum_redemption_points"))
            append(" • Max redemption: ").append(result.optString("max_redemption_percent")).append("%")
            append(" • Expiry days: ").append(result.optString("points_expiry_days"))
            append("\nRedemption: ").append(result.optString("redemption_status"))
            append("\nExecution: ").append(result.optString("execution_status"))
            val orders = result.optJSONArray("orders") ?: JSONArray()
            for (index in 0 until orders.length()) {
                val order = orders.optJSONObject(index) ?: continue
                append("\n\nOrder ").append(order.optString("order_id"))
                append(" • ").append(if (order.optBoolean("eligible")) "eligible" else "excluded")
                append("\nBasis: ").append(order.optString("basis_amount"))
                append(" • Points: ").append(order.optLong("estimated_points"))
                if (!order.optBoolean("eligible")) append("\nReason: ").append(order.optString("reason"))
            }
            if (result.optBoolean("history_truncated")) append("\nOlder order history is not included in this preview.")
        }
        append("\n\nPreview only. No reward, points, payout or journal was created.")
    }
    private fun showContactVerificationDialog() {
        val panel = LinearLayout(context).apply { orientation = VERTICAL; setPadding(dp(12), dp(6), dp(12), dp(6)) }
        val customerKey = EditText(context).apply { hint = "Existing Own customer key"; singleLine = true }
        val channel = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf("phone", "email")) }
        val action = Spinner(context).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf("verified", "revoked")) }
        val evidence = EditText(context).apply { hint = "Evidence reference (required)"; singleLine = true }
        val reason = EditText(context).apply { hint = "Reason (minimum 4 characters)"; minLines = 2; gravity = android.view.Gravity.TOP }
        listOf(customerKey, channel, action, evidence, reason).forEach { panel.addView(it, params()) }
        AlertDialog.Builder(context).setTitle("Own CRM contact verification evidence")
            .setMessage("Manual staff attestation only. Record the evidence from an independently completed contact check. This does not send or validate an OTP.")
            .setView(panel).setNegativeButton("Cancel", null)
            .setPositiveButton("Save evidence") { _, _ ->
                actions.recordCustomerContactVerification(OwnCustomerContactVerificationDraft(
                    requestId = UUID.randomUUID().toString(), customerKey = customerKey.text.toString(),
                    channel = channel.selectedItem.toString(), action = action.selectedItem.toString(),
                    evidenceReference = evidence.text.toString(), reason = reason.text.toString()
                ))
            }.show()
    }
    private fun showReferralAttributionDialog(policyId: String) {
        val panel = LinearLayout(context).apply { orientation = VERTICAL; setPadding(dp(12), dp(6), dp(12), dp(6)) }
        fun field(hintText: String) = EditText(context).apply { hint = hintText; singleLine = true }
        val referrer = field("Referrer Own customer key")
        val referee = field("Referred customer Own key")
        val order = field("Referee qualifying Own order ID")
        val evidence = field("Evidence reference (required)")
        val reason = EditText(context).apply { hint = "Attribution reason (minimum 4 characters)"; minLines = 2; gravity = android.view.Gravity.TOP }
        listOf(referrer, referee, order, evidence, reason).forEach { panel.addView(it, params()) }
        AlertDialog.Builder(context).setTitle("Record referral attribution")
            .setMessage("Both customers must have verified Own CRM contacts. The referee order must be a complete Own-only order. This records evidence only, not a reward.")
            .setView(panel).setNegativeButton("Cancel", null)
            .setPositiveButton("Record evidence") { _, _ ->
                actions.recordReferralAttribution(OwnReferralAttributionDraft(
                    requestId = UUID.randomUUID().toString(), policyId = policyId,
                    referrerCustomerKey = referrer.text.toString(), refereeCustomerKey = referee.text.toString(),
                    qualifyingOrderId = order.text.toString(), evidenceReference = evidence.text.toString(), reason = reason.text.toString()
                ))
            }.show()
    }
    private fun askReason(action: String) {
        val input = EditText(context).apply { hint = "Reason for $action"; minLines = 2 }
        AlertDialog.Builder(context).setTitle(action.replaceFirstChar { it.uppercase() })
            .setView(input).setNegativeButton("Cancel", null)
            .setPositiveButton("Continue") { _, _ -> actions.transition(action, input.text.toString()) }.show()
    }

    private fun label(value: String, size: Float, bold: Boolean = false) = TextView(context).apply {
        text = value; textSize = size; setTextColor(Color.rgb(45, 50, 55))
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }
    private fun button(title: String, action: () -> Unit) = Button(context).apply { text = title; setOnClickListener { action() } }
    private fun params() = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(7) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
