package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttributionTouchDraft
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDetail
import java.util.UUID

class OwnOrderAttributionPanel(
    context: Context,
    private val orderId: String,
    private val detail: OwnOrderDetail,
    private val state: OwnOrdersState,
    private val onRecord: (OwnOrderAttributionTouchDraft) -> Unit
) : LinearLayout(context) {

    init {
        orientation = VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
        addView(text(context.getString(R.string.own_order_detail_attribution_title), 15f, INK, true), spaced())
        addView(text(context.getString(R.string.own_order_detail_attribution_note), 11f, MUTED), spaced())
        if (detail.attributionHistoryTruncated) addView(text(
            context.getString(
                R.string.own_order_detail_attribution_truncated,
                detail.attributionTouches.size,
                detail.attributionTouchCount
            ), 10f, MUTED
        ), spaced())
        if (detail.attributionTouches.isEmpty()) {
            addView(text(context.getString(R.string.own_order_detail_attribution_none), 12f, MUTED), spaced())
        } else {
            detail.attributionTouches.forEach { touch ->
                val touchCard = LinearLayout(context).apply {
                    orientation = VERTICAL
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    background = fieldBackground()
                }
                touchCard.addView(text(
                    touch.channel.uppercase() + " • " + touch.source + " / " + touch.medium,
                    12f, INK, true
                ), spaced())
                if (touch.campaignId.isNotBlank()) {
                    touchCard.addView(text("Campaign ID: " + touch.campaignId, 10f, MUTED).apply {
                        setTextIsSelectable(true)
                    }, spaced())
                }
                val utm = listOf(
                    "source=" + touch.utmSource,
                    "medium=" + touch.utmMedium,
                    "campaign=" + touch.utmCampaign,
                    "term=" + touch.utmTerm,
                    "content=" + touch.utmContent
                ).filterNot { it.endsWith("=") }
                if (utm.isNotEmpty()) touchCard.addView(text("UTM: " + utm.joinToString(" • "), 10f, MUTED), spaced())
                if (touch.landingPageUrl.isNotBlank()) touchCard.addView(text(
                    "Landing: " + touch.landingPageUrl, 10f, MUTED
                ), spaced())
                if (touch.evidenceReference.isNotBlank()) touchCard.addView(text(
                    "Evidence: " + touch.evidenceReference, 10f, MUTED
                ), spaced())
                touchCard.addView(text(
                    touch.attributionMethod.uppercase() + " • " + touch.capturedAt +
                        " • " + touch.capturedBy,
                    10f, MUTED
                ), spaced())
                touchCard.addView(text(touch.reason, 11f, INK), spaced())
                addView(touchCard, spaced())
            }
        }
        if (state.attributionActionResultOrderId == orderId) {
            state.attributionActionMessage?.let { addView(text(it, 11f, SUCCESS), spaced()) }
            state.attributionActionError?.let { addView(text(it, 11f, DANGER), spaced()) }
        }
        if (state.attributionActionOrderId == orderId) {
            addView(text(context.getString(R.string.own_order_detail_attribution_saving), 11f, MUTED), spaced())
        }
        if (detail.attributionEligible) {
            addView(button(
                context.getString(R.string.own_order_detail_attribution_add),
                state.attributionActionOrderId == null
            ) { showEditor() }, spaced())
        } else {
            addView(text(
                context.getString(R.string.own_order_detail_attribution_ineligible),
                11f, DANGER
            ), spaced())
        }
    }

    private fun showEditor() {
        val panel = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        fun field(label: String, value: String = "", multiline: Boolean = false) =
            EditText(context).apply {
                hint = label
                setText(value)
                setTextColor(INK)
                setHintTextColor(MUTED)
                if (multiline) { minLines = 2; gravity = android.view.Gravity.TOP } else singleLine = true
                background = fieldBackground()
                setPadding(dp(10), dp(9), dp(10), dp(9))
            }
        val channel = Spinner(context).apply {
            adapter = ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("website", "app", "social", "messaging", "offline")
            )
        }
        val source = field(context.getString(R.string.own_order_detail_attribution_source))
        val medium = field(context.getString(R.string.own_order_detail_attribution_medium))
        val campaignId = field(context.getString(R.string.own_order_detail_attribution_campaign_id))
        val utmSource = field(context.getString(R.string.own_order_detail_attribution_utm_source))
        val utmMedium = field(context.getString(R.string.own_order_detail_attribution_utm_medium))
        val utmCampaign = field(context.getString(R.string.own_order_detail_attribution_utm_campaign))
        val utmTerm = field(context.getString(R.string.own_order_detail_attribution_utm_term))
        val utmContent = field(context.getString(R.string.own_order_detail_attribution_utm_content))
        val landing = field(context.getString(R.string.own_order_detail_attribution_landing_url))
        val evidence = field(context.getString(R.string.own_order_detail_attribution_evidence))
        val reason = field(context.getString(R.string.own_order_detail_attribution_reason), multiline = true)
        panel.addView(text(context.getString(R.string.own_order_detail_attribution_channel), 12f, INK), spaced())
        panel.addView(channel, spaced())
        listOf(
            source, medium, campaignId, utmSource, utmMedium, utmCampaign, utmTerm,
            utmContent, landing, evidence, reason
        ).forEach { panel.addView(it, spaced()) }
        panel.addView(text(
            context.getString(R.string.own_order_detail_attribution_manual_only),
            10f, MUTED
        ), spaced())
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_attribution_add))
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(context.getString(android.R.string.cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_attribution_save)) { _, _ ->
                onRecord(
                    OwnOrderAttributionTouchDraft(
                        requestId = UUID.randomUUID().toString(),
                        campaignId = campaignId.text.toString().trim().takeIf(String::isNotBlank),
                        channel = channel.selectedItem?.toString().orEmpty(),
                        source = source.text.toString(),
                        medium = medium.text.toString(),
                        utmSource = utmSource.text.toString(),
                        utmMedium = utmMedium.text.toString(),
                        utmCampaign = utmCampaign.text.toString(),
                        utmTerm = utmTerm.text.toString(),
                        utmContent = utmContent.text.toString(),
                        landingPageUrl = landing.text.toString(),
                        evidenceReference = evidence.text.toString(),
                        reason = reason.text.toString()
                    )
                )
            }.show()
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun button(label: String, enabled: Boolean, action: () -> Unit) =
        Button(context).apply {
            text = label
            isEnabled = enabled
            minHeight = dp(46)
            setTextColor(INK)
            setOnClickListener { action() }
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
    }
}
