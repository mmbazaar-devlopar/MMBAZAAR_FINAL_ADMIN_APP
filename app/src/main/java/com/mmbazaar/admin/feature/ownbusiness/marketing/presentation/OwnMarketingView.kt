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
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCreativeAsset
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCreativeAssetDraft
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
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
        fun saveCreative(campaignId: String, creativeId: String?, expectedVersion: Long?, draft: OwnMarketingCreativeAssetDraft)
        fun transitionCreative(campaignId: String, creativeId: String, expectedVersion: Long, action: String, reason: String)
        fun loadLaunchProductOptions()
        fun linkProduct(campaignId: String, productId: String, reason: String)
        fun refreshLaunchChecklist(campaignId: String, launchProductId: String, expectedVersion: Long, reason: String)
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

    fun attachOfferPolicySection(view: View) {
        content.addView(view, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(18) })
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
        state.selected?.let { renderDetail(it, state) }
        if (state.loading) detail.addView(text("Loading campaign detail…", 12f, MUTED))
    }

    private fun renderDetail(campaign: OwnMarketingCampaign, state: OwnMarketingState) {
        val saving = state.saving
        val canApproveCampaign = state.canApproveCampaign
        val canApproveCreative = state.canApproveCreative
        val card = card()
        card.addView(text(campaign.name, 19f, INK, true), spaced())
        card.addView(text("Campaign ID: " + campaign.id, 10f, MUTED).apply {
            setTextIsSelectable(true)
        }, spaced())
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
        if (campaign.submittedBy.isNotBlank()) card.addView(text(
            "Submitted by: " + campaign.submittedBy + " • " + campaign.submittedAt, 11f, MUTED
        ), spaced())
        card.addView(text("Creative assets & usage rights", 15f, INK, true), spaced())
        card.addView(text(
            "Only clean, active Own Product PIM media assets can be attached. This feature does not upload files.",
            11f, MUTED
        ), spaced())
        if (campaign.status !in setOf("completed", "cancelled")) {
            card.addView(button("Add creative copy / media reference", !saving) {
                showCreativeEditor(campaign, null)
            }, spaced())
        }
        campaign.creativeAssets.forEach { creative ->
            val assetCard = this.card()
            assetCard.addView(text(creative.title, 14f, INK, true), spaced())
            assetCard.addView(text(
                creative.assetType.uppercase() + " • " + creative.status.uppercase() +
                    " • v" + creative.version,
                11f, MUTED
            ), spaced())
            assetCard.addView(text(
                "Rights: " + creative.usageRights + " • Source: " + creative.sourceName,
                11f, MUTED
            ), spaced())
            if (creative.rightsReference.isNotBlank()) assetCard.addView(text(
                "Rights evidence: " + creative.rightsReference, 11f, MUTED
            ), spaced())
            if (creative.rightsExpiresAt.isNotBlank()) assetCard.addView(text(
                "Rights expiry: " + creative.rightsExpiresAt, 11f,
                if (creative.rightsValid) MUTED else DANGER
            ), spaced())
            assetCard.addView(text(
                "Permitted channels: " + creative.permittedChannels.joinToString(", "),
                11f, MUTED
            ), spaced())
            if (creative.submittedBy.isNotBlank()) assetCard.addView(text(
                "Submitted by: " + creative.submittedBy +
                    (creative.submittedAt.takeIf(String::isNotBlank)?.let { " • " + it } ?: ""),
                10f, MUTED
            ), spaced())
            if (creative.approvedBy.isNotBlank()) assetCard.addView(text(
                "Approved by: " + creative.approvedBy +
                    (creative.approvedAt.takeIf(String::isNotBlank)?.let { " • " + it } ?: ""),
                10f, MUTED
            ), spaced())
            if (creative.mediaAssetId.isNotBlank()) {
                assetCard.addView(text(
                    "PIM asset: " + creative.mediaAssetId + " • " + creative.mediaFileName +
                        " • " + creative.mediaMimeType + " • scan " + creative.mediaScanStatus,
                    11f, MUTED
                ), spaced())
                assetCard.addView(text(
                    "SHA-256: " + creative.mediaSha256 + " • Product: " + creative.mediaProductId,
                    10f, MUTED
                ), spaced())
            }
            if (creative.contentText.isNotBlank()) assetCard.addView(text(creative.contentText, 12f, INK), spaced())
            if (creative.altText.isNotBlank()) assetCard.addView(text("Alt text: " + creative.altText, 11f, MUTED), spaced())
            if (!creative.rightsValid) assetCard.addView(text(
                "Rights are unknown or expired. Approval is blocked.",
                11f, DANGER, true
            ), spaced())
            if (creative.mediaAssetId.isNotBlank() &&
                (creative.mediaScanStatus != "clean" || !creative.mediaActive || !creative.mediaRightsCurrent)
            ) assetCard.addView(text(
                "PIM media is inactive, unclean or its rights metadata changed. Refresh the asset reference before approval.",
                11f, DANGER, true
            ), spaced())
            creative.events.forEach { event ->
                assetCard.addView(text(
                    event.eventType + " • " + event.fromStatus + " → " + event.toStatus +
                        " • " + event.createdAt + " • " + event.reason,
                    10f, MUTED
                ), spaced())
                assetCard.addView(button("View rights audit snapshot") {
                    val snapshot = TextView(context).apply {
                        text = "BEFORE\n" + event.beforeStateJson + "\n\nAFTER\n" + event.afterStateJson
                        textSize = 10f
                        setTextColor(INK)
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                    }
                    AlertDialog.Builder(context).setTitle("Creative rights audit")
                        .setView(ScrollView(context).apply { addView(snapshot) })
                        .setPositiveButton("Close", null).show()
                }, spaced())
            }
            when (creative.status) {
                "draft", "rejected" -> {
                    assetCard.addView(button("Edit creative draft", !saving) {
                        showCreativeEditor(campaign, creative)
                    }, spaced())
                    assetCard.addView(button("Submit rights for review", !saving) {
                        showCreativeReason("Submit creative for rights review") {
                            actions.transitionCreative(campaign.id, creative.id, creative.version, "submit", it)
                        }
                    }, spaced())
                }
                "in_review" -> if (canApproveCreative) {
                    assetCard.addView(button("Approve creative rights", !saving) {
                        showCreativeReason("Approve creative rights") {
                            actions.transitionCreative(campaign.id, creative.id, creative.version, "approve", it)
                        }
                    }, spaced())
                    assetCard.addView(button("Reject creative rights", !saving) {
                        showCreativeReason("Reject creative rights") {
                            actions.transitionCreative(campaign.id, creative.id, creative.version, "reject", it)
                        }
                    }, spaced())
                }
                "approved" -> assetCard.addView(button("Archive creative", !saving) {
                    showCreativeReason("Archive creative asset") {
                        actions.transitionCreative(campaign.id, creative.id, creative.version, "archive", it)
                    }
                }, spaced())
                "archived" -> assetCard.addView(button("Restore creative as draft", !saving) {
                    showCreativeReason("Restore creative asset") {
                        actions.transitionCreative(campaign.id, creative.id, creative.version, "restore", it)
                    }
                }, spaced())
            }
            card.addView(assetCard, spaced())
        }
        card.addView(text("Product launch readiness", 15f, INK, true), spaced())
        card.addView(text(
            "Computed readiness only. This does not publish a product or change price, stock or inventory.",
            11f, MUTED
        ), spaced())
        if (canApproveCreative && campaign.status !in setOf("completed", "cancelled")) {
            val linkLabel = when {
                state.loadingLaunchProductOptions -> "Loading Own products…"
                state.launchProductOptionsLoaded -> "Link Own product to campaign"
                else -> "Load Own product list"
            }
            card.addView(button(linkLabel, !saving && !state.loadingLaunchProductOptions) {
                if (!state.launchProductOptionsLoaded) {
                    actions.loadLaunchProductOptions()
                } else if (state.launchProductOptions.isEmpty()) {
                    Toast.makeText(context, "No Own products are available to link.", Toast.LENGTH_LONG).show()
                } else {
                    showLaunchProductDialog(campaign, state.launchProductOptions)
                }
            }, spaced())
        }
        if (campaign.launchProducts.isEmpty()) {
            card.addView(text("No Own products are linked to this campaign yet.", 11f, MUTED), spaced())
        }
        campaign.launchProducts.forEach { launchProduct ->
            val launchCard = this.card()
            launchCard.addView(text(launchProduct.productTitle, 14f, INK, true), spaced())
            launchCard.addView(text(
                "Product ID: " + launchProduct.productId + " • " +
                    launchProduct.status.uppercase() + " • v" + launchProduct.version,
                10f, MUTED
            ), spaced())
            launchCard.addView(text(
                "Product active: " + (if (launchProduct.productActive) "yes" else "no") +
                    " • Checked by: " + launchProduct.checkedBy + " • " + launchProduct.checkedAt,
                10f, MUTED
            ), spaced())
            launchProduct.checks.forEach { check ->
                launchCard.addView(text(
                    (if (check.passed) "✓ " else "✕ ") + check.label,
                    11f, if (check.passed) SUCCESS else DANGER, true
                ), spaced())
                launchCard.addView(text(check.evidence, 10f, MUTED), spaced())
            }
            if (canApproveCreative) launchCard.addView(button("Refresh launch readiness snapshot", !saving) {
                showReason("Refresh product launch checklist") {
                    actions.refreshLaunchChecklist(
                        campaign.id, launchProduct.id, launchProduct.version, it
                    )
                }
            }, spaced())
            card.addView(launchCard, spaced())
        }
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
        if (campaign.status == "in_review" && canApproveCampaign) {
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

    private fun showLaunchProductDialog(campaign: OwnMarketingCampaign, products: List<OwnProduct>) {
        if (products.isEmpty()) return
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
        }
        val picker = Spinner(context).apply {
            adapter = ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                products.map { it.title + " • " + it.id }
            )
        }
        val reason = EditText(context).apply {
            hint = "Reason for linking this product"
            setTextColor(INK)
            setHintTextColor(MUTED)
            background = fieldBackground()
            setPadding(dp(10), dp(9), dp(10), dp(9))
        }
        panel.addView(text("Own catalogue product", 12f, INK, true), spaced())
        panel.addView(picker, spaced())
        panel.addView(reason, spaced())
        AlertDialog.Builder(context).setTitle("Link product for launch readiness")
            .setView(panel).setNegativeButton("Cancel", null)
            .setPositiveButton("Link and evaluate") { _, _ ->
                products.getOrNull(picker.selectedItemPosition)?.let { product ->
                    actions.linkProduct(campaign.id, product.id, reason.text.toString())
                }
            }.show()
    }

    private fun showCreativeEditor(campaign: OwnMarketingCampaign, creative: OwnMarketingCreativeAsset?) {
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
                if (multiline) { minLines = 3; gravity = android.view.Gravity.TOP } else singleLine = true
                background = fieldBackground()
                setPadding(dp(10), dp(9), dp(10), dp(9))
            }
        val assetType = field("copy / image / video / document", creative?.assetType ?: "copy")
        val title = field("Creative title", creative?.title.orEmpty())
        val contentText = field("Copy content (copy type only)", creative?.contentText.orEmpty(), true)
        val mediaAssetId = field("Existing clean Own PIM media asset ID (media types only)", creative?.mediaAssetId.orEmpty())
        val sourceName = field("Source / creator (copy type only)", creative?.sourceName.orEmpty())
        val usageRights = field("Rights: owned / licensed / permission_granted / public_domain / unknown",
            creative?.usageRights ?: "owned")
        val rightsReference = field("License / permission evidence reference", creative?.rightsReference.orEmpty())
        val rightsExpiry = field("Rights expiry YYYY-MM-DD (optional)", creative?.rightsExpiresAt.orEmpty())
        val channels = field("Permitted channels, comma separated", creative?.permittedChannels?.joinToString(", ")
            ?: campaign.channels.joinToString(", "))
        val altText = field("Alternative text (required for image)", creative?.altText.orEmpty())
        fun updateAssetTypeFields() {
            val isCopy = assetType.text.toString().trim().lowercase() == "copy"
            contentText.isEnabled = isCopy
            mediaAssetId.isEnabled = !isCopy
            if (isCopy) mediaAssetId.setText("") else contentText.setText("")
            sourceName.isEnabled = isCopy
            usageRights.isEnabled = isCopy
            rightsReference.isEnabled = isCopy
            rightsExpiry.isEnabled = isCopy
        }
        assetType.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = updateAssetTypeFields()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        updateAssetTypeFields()
        listOf(assetType,title,contentText,mediaAssetId,sourceName,usageRights,rightsReference,rightsExpiry,channels,altText)
            .forEach { panel.addView(it, spaced()) }
        panel.addView(text(
            "Media rights and source metadata are copied from the selected Own PIM record. The file must already be malware-scan clean.",
            11f, MUTED
        ), spaced())
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context).setTitle(if (creative == null) "Add creative asset" else "Edit creative draft")
            .setView(scroll).setNegativeButton("Cancel", null)
            .setPositiveButton("Continue") { _, _ ->
                val reason = field("Reason for this creative revision")
                AlertDialog.Builder(context).setTitle("Change reason").setView(reason)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Save draft") { _, _ ->
                        actions.saveCreative(
                            campaign.id, creative?.id, creative?.version,
                            OwnMarketingCreativeAssetDraft(
                                assetType.text.toString().trim().lowercase(),
                                title.text.toString(), contentText.text.toString(),
                                mediaAssetId.text.toString().trim().takeIf(String::isNotBlank),
                                sourceName.text.toString(), usageRights.text.toString().trim().lowercase(),
                                rightsReference.text.toString().trim().takeIf(String::isNotBlank),
                                rightsExpiry.text.toString().trim().takeIf(String::isNotBlank),
                                channels.text.toString().split(",").map(String::trim).filter(String::isNotBlank).distinct(),
                                altText.text.toString(), reason.text.toString()
                            )
                        )
                    }.show()
            }.show()
    }

    private fun showCreativeReason(title: String, onConfirm: (String) -> Unit) {
        val input = EditText(context).apply { hint = "Reason (4–500 characters)"; setTextColor(INK) }
        AlertDialog.Builder(context).setTitle(title).setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Confirm") { _, _ -> onConfirm(input.text.toString()) }
            .show()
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
        const val SUCCESS = 0xFF067647.toInt()
        const val BRAND = 0xFF8B6A22.toInt()
    }
}
