package com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.text.InputType
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.domain.OwnInventoryCostBaseline
import java.text.NumberFormat
import java.util.Locale

class OwnInventoryCostBaselineView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun back()
        fun reload()
        fun loadMoreCoverage()
        fun create(
            productId: String, quantity: String, valuationDate: String,
            directTotal: String, freight: String, duty: String, handling: String,
            sourceType: String, sourceReference: String, evidenceReference: String, reason: String
        )
        fun retryCreate()
        fun submit(id: String, reason: String)
        fun review(id: String, decision: String, confirmedQuantity: String, confirmedTotalValue: String, reason: String)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(22), dp(20), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val coverageStatus = TextView(context)
    private val coverageRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val retry = actionButton(context.getString(R.string.own_cost_baseline_retry)) { actions.retryCreate() }.apply { visibility = GONE }

    init {
        isFillViewport = true
        content.addView(text(context.getString(R.string.own_cost_baseline_brand), 12f, AdminDesignTokens.light.textSecondary, true))
        content.addView(text(context.getString(R.string.own_cost_baseline_title), 24f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(text(
            context.getString(R.string.own_cost_baseline_description),
            13f, AdminDesignTokens.light.textSecondary
        ), spaced())
        content.addView(actionButton(context.getString(R.string.own_cost_baseline_back)) { actions.back() }, spaced())
        content.addView(actionButton(context.getString(R.string.own_cost_baseline_create)) { showCreateDialog() }, spaced())
        content.addView(actionButton(context.getString(R.string.own_cost_baseline_refresh)) { actions.reload() }, spaced())
        content.addView(retry, spaced())
        content.addView(status, spaced())
        content.addView(text(context.getString(R.string.own_cost_baseline_coverage_title), 18f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(coverageStatus, spaced())
        content.addView(coverageRows, spaced())
        content.addView(rows, spaced())
        addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun render(state: OwnInventoryCostBaselineState) {
        status.text = buildString {
            if (state.loading) append(context.getString(R.string.own_cost_baseline_loading)).append('\n')
            state.error?.let { append(context.getString(R.string.own_cost_baseline_error, it)).append('\n') }
            state.notice?.let { append(it).append('\n') }
            if (!state.loading && state.items.isEmpty()) append(context.getString(R.string.own_cost_baseline_empty))
        }
        retry.visibility = if (state.createOutcomeUnknown) VISIBLE else GONE
        coverageStatus.text = buildString {
            state.coverage?.let {
                append(context.getString(
                    R.string.own_cost_baseline_coverage_summary,
                    it.productCount, it.coveredCount, it.missingBaselineCount, it.quantityMismatchCount
                ))
            }
            if (state.coverageLoading) append("\n").append(context.getString(R.string.own_cost_baseline_loading))
            state.coverageError?.let { append("\n").append(context.getString(R.string.own_cost_baseline_coverage_error, it)) }
        }
        coverageRows.removeAllViews()
        state.coverage?.rows.orEmpty().forEach { item ->
            val title = when (item.status) {
                "missing_approved_baseline" -> R.string.own_cost_baseline_coverage_missing
                "quantity_mismatch" -> R.string.own_cost_baseline_coverage_mismatch
                else -> R.string.own_cost_baseline_coverage_ok
            }
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(AdminDesignTokens.light.surface)
                    setStroke(dp(1), AdminDesignTokens.light.border)
                    cornerRadius = dp(10).toFloat()
                }
            }
            card.addView(text(item.productTitle.ifBlank { item.productId }, 14f, AdminDesignTokens.light.textPrimary, true))
            card.addView(text(context.getString(title), 12f, AdminDesignTokens.light.textSecondary))
            card.addView(text(context.getString(
                R.string.own_cost_baseline_coverage_stock, item.currentStock,
                item.baselineQuantity?.toString() ?: "—"
            ), 12f, AdminDesignTokens.light.textSecondary))
            item.valuationDate?.let { card.addView(text(it, 11f, AdminDesignTokens.light.textSecondary)) }
            coverageRows.addView(card, spaced())
        }
        if (state.coverage?.hasMore == true) {
            coverageRows.addView(actionButton(context.getString(R.string.own_cost_baseline_coverage_more)) {
                actions.loadMoreCoverage()
            }, spaced())
        }
        rows.removeAllViews()
        state.items.forEach { baseline -> rows.addView(baselineCard(baseline), spaced()) }
    }

    private fun baselineCard(item: OwnInventoryCostBaseline): LinearLayout {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(AdminDesignTokens.light.surface)
                setStroke(dp(1), AdminDesignTokens.light.border)
                cornerRadius = dp(12).toFloat()
            }
        }
        val money = NumberFormat.getNumberInstance(Locale.US).apply { minimumFractionDigits = 2; maximumFractionDigits = 2 }
        card.addView(text(item.productTitle.ifBlank { item.productId }, 16f, AdminDesignTokens.light.textPrimary, true))
        card.addView(text(context.getString(R.string.own_cost_baseline_status_format, localizedStatus(item.status), item.quantitySnapshot, item.valuationDate, item.quantitySnapshotAt), 12f, AdminDesignTokens.light.textSecondary), spaced())
        card.addView(text(
            context.getString(R.string.own_cost_baseline_values_format, money.format(item.directAcquisitionTotal), money.format(item.freightTotal), money.format(item.dutyTotal), money.format(item.handlingTotal), money.format(item.totalValue), money.format(item.unitCost)),
            13f, AdminDesignTokens.light.textPrimary
        ), spaced())
        card.addView(text(
            context.getString(R.string.own_cost_baseline_source_format, localizedSourceType(item.sourceType), item.sourceReference, item.evidenceReference, item.reason),
            12f, AdminDesignTokens.light.textSecondary
        ), spaced())
        if (item.reviewedQuantity != null || item.reviewedTotalValue != null) card.addView(text(context.getString(R.string.own_cost_baseline_reconciled_format, item.reviewedQuantity ?: 0, item.reviewedTotalValue ?: item.totalValue), 12f, AdminDesignTokens.light.textSecondary), spaced())
        if (item.reviewReason.isNotBlank()) card.addView(text(context.getString(R.string.own_cost_baseline_review_format, item.reviewReason), 12f, AdminDesignTokens.light.textSecondary), spaced())
        item.events.forEach { event ->
            card.addView(text(
                context.getString(R.string.own_cost_baseline_event_format, localizedEventType(event.eventType), event.occurredAt, event.reason),
                11f, AdminDesignTokens.light.textSecondary
            ), spaced())
        }
        if (item.status == "draft") {
            card.addView(actionButton(context.getString(R.string.own_cost_baseline_submit)) {
                reasonDialog(context.getString(R.string.own_cost_baseline_submission_reason)) { actions.submit(item.id, it) }
            }, spaced())
        }
        if (item.status == "submitted") {
            card.addView(actionButton(context.getString(R.string.own_cost_baseline_approve)) { showReviewDialog(item, "approved") }, spaced())
            card.addView(actionButton(context.getString(R.string.own_cost_baseline_reject)) { showReviewDialog(item, "rejected") }, spaced())
        }
        return card
    }

    private fun showCreateDialog() {
        val fields = listOf(
            context.getString(R.string.own_cost_baseline_product_id) to "",
            context.getString(R.string.own_cost_baseline_opening_quantity) to "1",
            context.getString(R.string.own_cost_baseline_valuation_date) to java.time.LocalDate.now().toString(),
            context.getString(R.string.own_cost_baseline_direct_total) to "0.00",
            context.getString(R.string.own_cost_baseline_freight_total) to "0.00",
            context.getString(R.string.own_cost_baseline_duty_total) to "0.00",
            context.getString(R.string.own_cost_baseline_handling_total) to "0.00",
            context.getString(R.string.own_cost_baseline_source_type) to "physical_count",
            context.getString(R.string.own_cost_baseline_source_reference) to "",
            context.getString(R.string.own_cost_baseline_evidence_reference) to "",
            context.getString(R.string.own_cost_baseline_reason) to ""
        )
        val inputs = fields.map { (hint, value) ->
            EditText(context).apply {
                this.hint = hint
                setSingleLine(true)
                setText(value)
                if (index in 1..6) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            }
        }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
            fields.forEachIndexed { index, pair ->
                addView(TextView(context).apply {
                    text = pair.first
                    setTextColor(AdminDesignTokens.light.textSecondary)
                    textSize = 11f
                })
                addView(inputs[index], LinearLayout.LayoutParams(-1, dp(48)))
            }
        }
        val scroll = ScrollView(context).apply { addView(form) }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_cost_baseline_create_title))
            .setView(scroll)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_cost_baseline_save_draft)) { _, _ ->
                actions.create(
                    inputs[0].text.toString(), inputs[1].text.toString(), inputs[2].text.toString(),
                    inputs[3].text.toString(), inputs[4].text.toString(), inputs[5].text.toString(),
                    inputs[6].text.toString(), inputs[7].text.toString(), inputs[8].text.toString(),
                    inputs[9].text.toString(), inputs[10].text.toString()
                )
            }
            .show()
    }

    private fun showReviewDialog(item: OwnInventoryCostBaseline, decision: String) {
        val quantity = EditText(context).apply { hint = context.getString(R.string.own_cost_baseline_review_quantity); setSingleLine(true); setText(item.quantitySnapshot.toString()); inputType = InputType.TYPE_CLASS_NUMBER }
        val total = EditText(context).apply { hint = context.getString(R.string.own_cost_baseline_review_total); setSingleLine(true); setText(item.totalValue.toPlainString()); inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL }
        val reason = EditText(context).apply { hint = context.getString(R.string.own_cost_baseline_review_reason); minLines = 2; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE }
        val form = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(8)); addView(quantity); addView(total); addView(reason) }
        AlertDialog.Builder(context).setTitle(if (decision == "approved") context.getString(R.string.own_cost_baseline_review_approve_title) else context.getString(R.string.own_cost_baseline_review_reject_title))
            .setView(form).setNegativeButton("Cancel", null)
            .setPositiveButton(context.getString(R.string.common_continue)) { _, _ -> actions.review(item.id, decision, quantity.text.toString(), total.text.toString(), reason.text.toString()) }
            .show()
    }

    private fun reasonDialog(title: String, submit: (String) -> Unit) {
        val input = EditText(context).apply {
            hint = context.getString(R.string.own_cost_baseline_reason)
            minLines = 2
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        AlertDialog.Builder(context).setTitle(title).setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Continue") { _, _ -> submit(input.text.toString()) }
            .show()
    }

    private fun actionButton(title: String, action: () -> Unit) = android.widget.Button(context).apply {
        text = title
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun localizedStatus(value: String): String = when (value.lowercase(Locale.ROOT)) {
        "draft" -> context.getString(R.string.own_cost_baseline_status_draft)
        "submitted" -> context.getString(R.string.own_cost_baseline_status_submitted)
        "approved" -> context.getString(R.string.own_cost_baseline_status_approved)
        "rejected" -> context.getString(R.string.own_cost_baseline_status_rejected)
        else -> value
    }

    private fun localizedSourceType(value: String): String = when (value.lowercase(Locale.ROOT)) {
        "physical_count" -> context.getString(R.string.own_cost_baseline_source_physical_count)
        "purchase_invoice" -> context.getString(R.string.own_cost_baseline_source_purchase_invoice)
        "opening_statement" -> context.getString(R.string.own_cost_baseline_source_opening_statement)
        "other" -> context.getString(R.string.own_cost_baseline_source_other)
        else -> value
    }

    private fun localizedEventType(value: String): String = when (value.lowercase(Locale.ROOT)) {
        "created" -> context.getString(R.string.own_cost_baseline_event_created)
        "submitted" -> context.getString(R.string.own_cost_baseline_event_submitted)
        "approved" -> context.getString(R.string.own_cost_baseline_event_approved)
        "rejected" -> context.getString(R.string.own_cost_baseline_event_rejected)
        else -> value.replace('_', ' ')
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
