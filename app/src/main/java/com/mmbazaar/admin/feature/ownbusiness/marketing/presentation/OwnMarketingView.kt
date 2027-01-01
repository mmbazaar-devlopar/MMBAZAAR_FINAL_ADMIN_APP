package com.mmbazaar.admin.feature.ownbusiness.marketing.presentation

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaign
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaignDraft
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

class OwnMarketingView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(query: String)
        fun filter(status: String)
        fun loadMore()
        fun open(campaignId: String)
        fun save(campaignId: String?, expectedVersion: Long?, draft: OwnMarketingCampaignDraft)
        fun transition(action: String, reason: String)
        fun clearSelection()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(18), dp(18), dp(30))
    }
    private val statusText = text("", 12f, MUTED)
    private val errorText = text("", 12f, DANGER)
    private val noticeText = text("", 12f, BRAND)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val detail = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val searchInput = EditText(context).apply {
        hint = "Search campaign, objective, audience or UTM"
        singleLine = true
        setTextColor(INK)
        setHintTextColor(MUTED)
        background = fieldBackground()
        setPadding(dp(12), dp(10), dp(12), dp(10))
    }
    private val statusFilter = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
            listOf("all", "draft", "in_review", "rejected", "approved", "scheduled", "completed", "cancelled"))
    }

    init {
        content.addView(text("Own Business • Marketing & Growth", 22f, INK, true), spaced())
        content.addView(text(
            "Campaign calendar and UTM planning. This screen does not publish ads, issue coupons or post campaign spend.",
            12f, MUTED
        ), spaced())
        content.addView(searchInput, spaced())
        content.addView(statusFilter, spaced())
        content.addView(button("Refresh campaign calendar") { actions.reload() }, spaced())
        content.addView(button("Create campaign draft") { showEditor(null) }, spaced())
        content.addView(statusText, spaced())
        content.addView(errorText, spaced())
        content.addView(noticeText, spaced())
        content.addView(rows, spaced())
        content.addView(button("Load more campaigns") { actions.loadMore() }, spaced())
        content.addView(detail, spaced())
        addView(content)

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                actions.search(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        statusFilter.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                actions.filter(statusFilter.selectedItem?.toString() ?: "all")
            }
        }
    }

    fun render(state: OwnMarketingState) {
        statusText.text = if (state.loading) "Loading campaign calendar…" else
            "Showing " + state.campaigns.size + " of " + state.totalCount + " campaigns"
        errorText.text = state.error.orEmpty()
        noticeText.text = state.notice.orEmpty()
        errorText.visibility = if (state.error.isNullOrBlank()) View.GONE else View.VISIBLE
        noticeText.visibility = if (state.notice.isNullOrBlank()) View.GONE else View.VISIBLE
        rows.removeAllViews()
        state.campaigns.forEach { campaign ->
            val card = card()
            card.addView(text(campaign.name, 16f, INK, true), spaced())
            card.addView(text(
                campaign.status.uppercase() + " • " + campaign.startDate + " → " + campaign.endDate,
                11f, MUTED
            ), spaced())
            card.addView(text(campaign.channels.joinToString(" • ") + " • " + campaign.audience, 12f, INK), spaced())
            if (campaign.budgetAmount != null) card.addView(text(
                "Planned budget: " + campaign.budgetAmount.toPlainString() + " " + campaign.budgetCurrency,
                12f, MUTED
            ), spaced())
            card.addView(button("Open campaign") { actions.open(campaign.id) }, spaced())
            rows.addView(card, spaced())
        }
        detail.removeAllViews()
        state.selected?.let { renderDetail(it, state.saving, state.canApprove) }
        if (state.loading) detail.addView(text("Loading campaign detail…", 12f, MUTED))
    }

    private fun renderDetail(campaign: OwnMarketingCampaign, saving: Boolean, canApprove: Boolean) {
        val card = card()
        card.addView(text(campaign.name, 19f, INK, true), spaced())
        card.addView(text(
            campaign.status.uppercase() + " • v" + campaign.version + " • " +
                campaign.startDate + " → " + campaign.endDate,
            11f, MUTED
        ), spaced())
        card.addView(text(campaign.objective, 14f, INK), spaced())
        if (campaign.description.isNotBlank()) card.addView(text(campaign.description, 12f, MUTED), spaced())
        card.addView(text("Owner: " + campaign.ownerId, 11f, MUTED), spaced())
        card.addView(text("Audience: " + campaign.audience, 12f, MUTED), spaced())
        card.addView(text("Channels: " + campaign.channels.joinToString(", "), 12f, MUTED), spaced())
        if (campaign.budgetAmount != null) card.addView(text(
            "Planned budget only: " + campaign.budgetAmount.toPlainString() + " " + campaign.budgetCurrency,
            12f, MUTED
        ), spaced())
        card.addView(text(
            "UTM: source=" + campaign.utmSource + " • medium=" + campaign.utmMedium +
                " • campaign=" + campaign.utmCampaign + " • term=" + campaign.utmTerm +
                " • content=" + campaign.utmContent,
            11f, MUTED
        ), spaced())
        val trackingUrl = buildTrackingUrl(campaign)
        if (trackingUrl.isNotBlank()) {
            card.addView(text("Tracking URL: " + trackingUrl, 11f, INK), spaced())
            card.addView(button("Copy UTM tracking URL") {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Campaign UTM URL", trackingUrl))
                Toast.makeText(context, "Tracking URL copied", Toast.LENGTH_SHORT).show()
            }, spaced())
        } else {
            card.addView(text("No landing-page URL has been attached.", 11f, MUTED), spaced())
        }
        card.addView(text(
            "Approval: " + if (campaign.approvedBy.isBlank()) "pending" else "approved by " + campaign.approvedBy,
            11f, MUTED
        ), spaced())
        if (campaign.eventHistoryTruncated) card.addView(text(
            "Showing latest " + campaign.events.size + " of " + campaign.eventTotalCount + " audit events.",
            11f, MUTED
        ), spaced())
        campaign.events.forEach { event ->
            card.addView(text(
                event.eventType + " • " + event.fromStatus + " → " + event.toStatus +
                    " • " + event.createdAt + " • " + event.reason,
                11f, MUTED
            ), spaced())
            card.addView(button("View immutable before/after snapshot") {
                val snapshot = TextView(context).apply {
                    text = "BEFORE\n" + event.beforeStateJson + "\n\nAFTER\n" + event.afterStateJson
                    textSize = 11f
                    setTextColor(INK)
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                }
                AlertDialog.Builder(context).setTitle("Campaign audit snapshot")
                    .setView(ScrollView(context).apply { addView(snapshot) })
                    .setPositiveButton("Close", null).show()
            }, spaced())
        }
        if (campaign.status == "draft" || campaign.status == "rejected") {
            card.addView(button("Edit campaign draft", !saving) { showEditor(campaign) }, spaced())
            card.addView(button("Submit for approval", !saving) {
                showReason("Submit campaign for approval") { actions.transition("submit", it) }
            }, spaced())
        }
        if (campaign.status == "in_review" && canApprove) {
            card.addView(button("Approve campaign", !saving) {
                showReason("Approve campaign plan") { actions.transition("approve", it) }
            }, spaced())
            card.addView(button("Reject campaign", !saving) {
                showReason("Reject campaign plan") { actions.transition("reject", it) }
            }, spaced())
        }
        if (campaign.status == "approved") {
            card.addView(button("Add to scheduled calendar", !saving) {
                showReason("Schedule approved campaign") { actions.transition("schedule", it) }
            }, spaced())
        }
        if (campaign.status == "scheduled") {
            card.addView(button("Mark campaign completed", !saving) {
                showReason("Complete campaign plan") { actions.transition("complete", it) }
            }, spaced())
        }
        if (campaign.status !in setOf("completed", "cancelled")) {
            card.addView(button("Cancel campaign", !saving) {
                showReason("Cancel campaign") { actions.transition("cancel", it) }
            }, spaced())
        }
        card.addView(button("Close campaign detail") { actions.clearSelection() }, spaced())
        detail.addView(card)
    }

    private fun buildTrackingUrl(campaign: OwnMarketingCampaign): String {
        if (campaign.landingPageUrl.isBlank()) return ""
        return runCatching {
            val parsed = Uri.parse(campaign.landingPageUrl)
            val builder = parsed.buildUpon().clearQuery()
            parsed.queryParameterNames.filterNot { it.startsWith("utm_", ignoreCase = true) }.forEach { key ->
                parsed.getQueryParameters(key).forEach { value -> builder.appendQueryParameter(key, value) }
            }
            listOf(
                "utm_source" to campaign.utmSource,
                "utm_medium" to campaign.utmMedium,
                "utm_campaign" to campaign.utmCampaign,
                "utm_term" to campaign.utmTerm,
                "utm_content" to campaign.utmContent
            ).filter { it.second.isNotBlank() }.forEach { builder.appendQueryParameter(it.first, it.second) }
            builder.build().toString()
        }.getOrDefault(campaign.landingPageUrl)
    }

    private fun showEditor(campaign: OwnMarketingCampaign?) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
        }
        fun field(label: String, value: String = "", multiline: Boolean = false): EditText =
            EditText(context).apply {
                hint = label
                setText(value)
                setTextColor(INK)
                setHintTextColor(MUTED)
                if (multiline) { minLines = 2; gravity = android.view.Gravity.TOP } else singleLine = true
                background = fieldBackground()
                setPadding(dp(10), dp(9), dp(10), dp(9))
            }
        val name = field("Campaign name", campaign?.name.orEmpty())
        val objective = field("Objective", campaign?.objective.orEmpty(), true)
        val description = field("Description", campaign?.description.orEmpty(), true)
        val channels = field("Channels: website, app, social, messaging, offline",
            campaign?.channels?.joinToString(", ") ?: "website")
        val audience = field("Audience description", campaign?.audience.orEmpty())
        val budget = field("Planned budget amount (optional)", campaign?.budgetAmount?.toPlainString().orEmpty())
        val currency = field("ISO currency code (required with budget)", campaign?.budgetCurrency ?: "")
        val startDate = field("Start date YYYY-MM-DD", campaign?.startDate.orEmpty())
        val endDate = field("End date YYYY-MM-DD", campaign?.endDate.orEmpty())
        val landing = field("Landing page URL (optional)", campaign?.landingPageUrl.orEmpty())
        val utmSource = field("UTM source", campaign?.utmSource.orEmpty())
        val utmMedium = field("UTM medium", campaign?.utmMedium.orEmpty())
        val utmCampaign = field("UTM campaign", campaign?.utmCampaign.orEmpty())
        val utmTerm = field("UTM term (optional)", campaign?.utmTerm.orEmpty())
        val utmContent = field("UTM content (optional)", campaign?.utmContent.orEmpty())
        listOf(
            name, objective, description, channels, audience, budget, currency, startDate, endDate,
            landing, utmSource, utmMedium, utmCampaign, utmTerm, utmContent
        ).forEach { input ->
            panel.addView(input, spaced())
        }
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context)
            .setTitle(if (campaign == null) "Create campaign plan" else "Edit campaign plan")
            .setView(scroll)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Continue") { _, _ ->
                val reason = field("Reason for this campaign revision")
                AlertDialog.Builder(context).setTitle("Change reason").setView(reason)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Save draft") { _, _ ->
                        val amount = budget.text.toString().trim()
                        val parsedAmount = if (amount.isBlank()) null else runCatching { BigDecimal(amount) }.getOrNull()
                        val start = startDate.text.toString().trim()
                        val end = endDate.text.toString().trim()
                        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
                        fun validDate(value: String): Boolean {
                            val position = ParsePosition(0)
                            return dateFormat.parse(value, position) != null && position.index == value.length
                        }
                        val datesValid = validDate(start) && validDate(end)
                        if ((amount.isNotBlank() && parsedAmount == null) || !datesValid) {
                            Toast.makeText(context, "Enter a valid budget and YYYY-MM-DD dates.", Toast.LENGTH_LONG).show()
                            return@setPositiveButton
                        }
                        actions.save(
                            campaign?.id, campaign?.version,
                            OwnMarketingCampaignDraft(
                                name.text.toString(), objective.text.toString(), description.text.toString(),
                                channels.text.toString().split(",").map(String::trim).filter(String::isNotBlank).distinct(),
                                audience.text.toString(), parsedAmount,
                                currency.text.toString().trim().uppercase().takeIf { parsedAmount != null },
                                start, end, landing.text.toString(), utmSource.text.toString(),
                                utmMedium.text.toString(), utmCampaign.text.toString(),
                                utmTerm.text.toString(), utmContent.text.toString(), reason.text.toString()
                            )
                        )
                    }.show()
            }.show()
    }

    private fun showReason(title: String, onConfirm: (String) -> Unit) {
        val input = EditText(context).apply { hint = "Reason (4–500 characters)"; setTextColor(INK) }
        AlertDialog.Builder(context).setTitle(title).setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Confirm") { _, _ -> onConfirm(input.text.toString()) }
            .show()
    }

    private fun button(label: String, enabled: Boolean = true, onClick: () -> Unit) =
        Button(context).apply {
            text = label
            isEnabled = enabled
            minHeight = dp(48)
            setTextColor(INK)
            setOnClickListener { onClick() }
        }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun fieldBackground() = GradientDrawable().apply {
        setColor(AdminDesignTokens.light.surface)
        cornerRadius = dp(10).toFloat()
        setStroke(dp(1), AdminDesignTokens.light.border)
    }

    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private companion object {
        const val INK = 0xFF17212B.toInt()
        const val MUTED = 0xFF697582.toInt()
        const val DANGER = 0xFFB42318.toInt()
        const val BRAND = 0xFF8B6A22.toInt()
    }
}
