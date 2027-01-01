package com.mmbazaar.admin.feature.ownbusiness.marketing.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaign
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaignDraft

class OwnMarketingCampaignView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(query: String)
        fun filter(status: String)
        fun loadMore()
        fun open(campaignId: String)
        fun save(draft: OwnMarketingCampaignDraft)
        fun submit(reason: String)
        fun review(approve: Boolean, reason: String)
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
        hint = "Search campaign code, name or objective"
        singleLine = true
        setTextColor(INK)
        setHintTextColor(MUTED)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = fieldBackground()
    }
    private val statusFilter = Spinner(context).apply {
        adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            listOf("all", "draft", "submitted", "approved", "rejected", "active", "paused", "completed", "archived")
        )
    }

    init {
        content.addView(text("Own Business • Marketing Campaigns", 22f, INK, true), spaced())
        content.addView(text(
            "Plan campaign dates, channels and ownership. Proposed budget is non-binding and does not authorize spend.",
            12f, MUTED
        ), spaced())
        content.addView(searchInput, spaced())
        content.addView(statusFilter, spaced())
        content.addView(button("Refresh campaigns") { actions.reload() }, spaced())
        content.addView(button("Create campaign draft") { showEditor(null) }, spaced())
        content.addView(statusText, spaced())
        content.addView(errorText, spaced())
        content.addView(noticeText, spaced())
        content.addView(rows, spaced())
        content.addView(button("Load older campaigns") { actions.loadMore() }, spaced())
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

    fun render(state: OwnMarketingCampaignState) {
        statusText.text = if (state.loading) "Loading campaigns…" else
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
                campaign.campaignCode + " • " + campaign.status.uppercase() + " • v" + campaign.version,
                11f, MUTED
            ), spaced())
            card.addView(text(
                campaign.startsAt + " → " + campaign.endsAt,
                12f, INK
            ), spaced())
            card.addView(text(campaign.channels.joinToString(" • "), 11f, MUTED), spaced())
            card.addView(button("Open campaign") { actions.open(campaign.id) }, spaced())
            rows.addView(card, spaced())
        }
        detail.removeAllViews()
        state.selected?.let { renderDetail(it, state.saving) }
        if (state.loading) detail.addView(text("Loading campaign details…", 12f, MUTED))
    }

    private fun renderDetail(campaign: OwnMarketingCampaign, saving: Boolean) {
        val card = card()
        card.addView(text(campaign.name, 19f, INK, true), spaced())
        card.addView(text(
            campaign.campaignCode + " • " + campaign.status.uppercase() + " • version " + campaign.version,
            11f, MUTED
        ), spaced())
        card.addView(text(campaign.objective, 13f, INK), spaced())
        card.addView(text("Owner: " + campaign.ownerId, 11f, MUTED), spaced())
        card.addView(text("Channels: " + campaign.channels.joinToString(", "), 12f, INK), spaced())
        card.addView(text("Schedule: " + campaign.startsAt + " → " + campaign.endsAt, 12f, INK), spaced())
        campaign.plannedBudgetMinor?.let {
            card.addView(text(
                "Proposed budget: " + it + " minor units " + campaign.budgetCurrency.orEmpty() +
                    " • non-binding proposal only",
                12f, MUTED
            ), spaced())
        }
        if (campaign.landingPageUrl.isNotBlank()) card.addView(text(campaign.landingPageUrl, 12f, BRAND), spaced())
        if (campaign.notes.isNotBlank()) card.addView(text(campaign.notes, 12f, MUTED), spaced())
        if (campaign.reviewReason.isNotBlank()) {
            card.addView(text("Review: " + campaign.reviewReason, 12f, MUTED), spaced())
        }

        if (campaign.status in setOf("draft", "rejected")) {
            card.addView(button("Edit draft") { showEditor(campaign) }, spaced())
            card.addView(button("Submit for independent approval", disabled = saving) {
                showReasonDialog("Submission reason") { actions.submit(it) }
            }, spaced())
        }
        if (campaign.status == "submitted") {
            card.addView(button("Approve campaign", disabled = saving) {
                showReasonDialog("Approval reason") { actions.review(true, it) }
            }, spaced())
            card.addView(button("Reject campaign", destructive = true, disabled = saving) {
                showReasonDialog("Rejection reason") { actions.review(false, it) }
            }, spaced())
        }
        if (campaign.status == "approved" || campaign.status == "paused") {
            card.addView(button("Activate campaign", disabled = saving) {
                showReasonDialog("Activation reason") { actions.transition("activate", it) }
            }, spaced())
        }
        if (campaign.status == "active") {
            card.addView(button("Pause campaign", disabled = saving) {
                showReasonDialog("Pause reason") { actions.transition("pause", it) }
            }, spaced())
            card.addView(button("Complete campaign", disabled = saving) {
                showReasonDialog("Completion reason") { actions.transition("complete", it) }
            }, spaced())
        }
        if (campaign.status in setOf("approved", "completed")) {
            card.addView(button("Archive campaign", disabled = saving) {
                showReasonDialog("Archive reason") { actions.transition("archive", it) }
            }, spaced())
        }
        card.addView(button("Close details") { actions.clearSelection() }, spaced())

        if (campaign.events.isNotEmpty()) {
            card.addView(text("Campaign activity", 15f, INK, true), spaced())
            campaign.events.forEach { event ->
                card.addView(text(
                    event.eventType.uppercase() + " • " + event.createdAt +
                        if (event.reason.isNotBlank()) "\n" + event.reason else "",
                    11f, MUTED
                ), spaced())
            }
            if (campaign.eventHistoryTruncated) {
                card.addView(text(
                    "Showing the newest 50 of " + campaign.eventTotalCount + " events.",
                    11f, MUTED
                ), spaced())
            }
        }
        detail.addView(card, spaced())
    }

    private fun showEditor(existing: OwnMarketingCampaign?) {
        val code = input("Campaign code", existing?.campaignCode.orEmpty())
        val name = input("Campaign name", existing?.name.orEmpty())
        val objective = input("Objective", existing?.objective.orEmpty()).apply { minLines = 2 }
        val channels = input("Channels: website,app,social,messaging,offline", existing?.channels?.joinToString(",").orEmpty())
        val owner = input("Owner user UUID", existing?.ownerId.orEmpty())
        val starts = input("Start timestamp (ISO-8601 with timezone)", existing?.startsAt.orEmpty())
        val ends = input("End timestamp (ISO-8601 with timezone)", existing?.endsAt.orEmpty())
        val budget = input("Proposed budget in minor units (optional)", existing?.plannedBudgetMinor?.toString().orEmpty())
        val currency = input("Currency code (required when budget entered)", existing?.budgetCurrency.orEmpty())
        val landing = input("HTTPS landing page URL (optional)", existing?.landingPageUrl.orEmpty())
        val notes = input("Planning notes (optional)", existing?.notes.orEmpty()).apply { minLines = 2 }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(code, spaced()); addView(name, spaced()); addView(objective, spaced())
            addView(channels, spaced()); addView(owner, spaced()); addView(starts, spaced())
            addView(ends, spaced()); addView(budget, spaced()); addView(currency, spaced())
            addView(landing, spaced()); addView(notes, spaced())
        }
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context)
            .setTitle(if (existing == null) "New campaign draft" else "Edit campaign draft")
            .setView(scroll)
            .setPositiveButton("Save draft") { _, _ ->
                val budgetMinor = budget.text.toString().trim().takeIf(String::isNotBlank)?.toLongOrNull()
                if (budget.text.toString().isNotBlank() && budgetMinor == null) {
                    AlertDialog.Builder(context).setMessage("Budget must be an integer in minor currency units.")
                        .setPositiveButton("OK", null).show()
                    return@setPositiveButton
                }
                val channelValues = channels.text.toString().split(",").map(String::trim)
                    .filter(String::isNotBlank).distinct()
                actions.save(OwnMarketingCampaignDraft(
                    id = existing?.id, expectedVersion = existing?.version,
                    campaignCode = code.text.toString(), name = name.text.toString(),
                    objective = objective.text.toString(), channels = channelValues,
                    ownerId = owner.text.toString(), startsAt = starts.text.toString(),
                    endsAt = ends.text.toString(), plannedBudgetMinor = budgetMinor,
                    budgetCurrency = currency.text.toString().takeIf(String::isNotBlank),
                    landingPageUrl = landing.text.toString(), notes = notes.text.toString()
                ))
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showReasonDialog(title: String, onSubmit: (String) -> Unit) {
        val reason = input("Reason (minimum 4 characters)")
        AlertDialog.Builder(context).setTitle(title).setView(reason)
            .setPositiveButton("Continue") { _, _ ->
                val value = reason.text.toString().trim()
                if (value.length < 4) {
                    AlertDialog.Builder(context).setMessage("A reason of at least 4 characters is required.")
                        .setPositiveButton("OK", null).show()
                } else onSubmit(value)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun input(hintText: String, value: String = "") = EditText(context).apply {
        hint = hintText
        setText(value)
        setTextColor(INK)
        setHintTextColor(MUTED)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = fieldBackground()
    }

    private fun button(
        title: String, disabled: Boolean = false, destructive: Boolean = false, action: () -> Unit
    ) = android.widget.Button(context).apply {
        text = title
        isEnabled = !disabled
        minHeight = dp(48)
        setTextColor(if (destructive) Color.WHITE else INK)
        background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(if (destructive) DANGER else AdminDesignTokens.light.surface)
            setStroke(dp(1), if (destructive) DANGER else AdminDesignTokens.light.border)
        }
        setOnClickListener { action() }
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(14), dp(14))
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(AdminDesignTokens.light.surface)
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
    }

    private fun fieldBackground() = GradientDrawable().apply {
        cornerRadius = dp(10).toFloat()
        setColor(AdminDesignTokens.light.surface)
        setStroke(dp(1), AdminDesignTokens.light.border)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val INK = 0xFF242424.toInt()
        private const val MUTED = 0xFF777777.toInt()
        private const val BRAND = 0xFF9A761D.toInt()
        private const val DANGER = 0xFFB42318.toInt()
    }
}
