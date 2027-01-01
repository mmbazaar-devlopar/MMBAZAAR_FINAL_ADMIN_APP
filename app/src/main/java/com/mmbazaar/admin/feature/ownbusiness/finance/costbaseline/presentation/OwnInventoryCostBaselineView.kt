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
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.domain.OwnInventoryCostBaseline
import java.text.NumberFormat
import java.util.Locale

class OwnInventoryCostBaselineView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun back()
        fun reload()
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
    private val retry = actionButton("Retry same save request") { actions.retryCreate() }.apply { visibility = GONE }

    init {
        isFillViewport = true
        content.addView(text("OWN BUSINESS • FINANCE", 12f, AdminDesignTokens.light.textSecondary, true))
        content.addView(text("Inventory cost baseline", 24f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(text(
            "Opening stock valuation with separate acquisition, freight, duty and handling evidence. Approval does not change stock or post a journal.",
            13f, AdminDesignTokens.light.textSecondary
        ), spaced())
        content.addView(actionButton("Back to Finance") { actions.back() }, spaced())
        content.addView(actionButton("Create opening cost baseline") { showCreateDialog() }, spaced())
        content.addView(actionButton("Refresh") { actions.reload() }, spaced())
        content.addView(retry, spaced())
        content.addView(status, spaced())
        content.addView(rows, spaced())
        addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun render(state: OwnInventoryCostBaselineState) {
        status.text = buildString {
            if (state.loading) append("Loading baseline history…\n")
            state.error?.let { append("Error: ").append(it).append('\n') }
            state.notice?.let { append(it).append('\n') }
            if (!state.loading && state.items.isEmpty()) append("No cost baseline records yet.")
        }
        retry.visibility = if (state.createOutcomeUnknown) VISIBLE else GONE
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
        card.addView(text("Status: ${item.status.uppercase(Locale.ROOT)} • Qty: ${item.quantitySnapshot} • Date: ${item.valuationDate} • Snapshot: ${item.quantitySnapshotAt}", 12f, AdminDesignTokens.light.textSecondary), spaced())
        card.addView(text(
            "Direct acquisition: ${money.format(item.directAcquisitionTotal)}\nFreight: ${money.format(item.freightTotal)}\nDuty: ${money.format(item.dutyTotal)}\nHandling: ${money.format(item.handlingTotal)}\nTotal value: ${money.format(item.totalValue)}\nUnit cost: ${money.format(item.unitCost)}",
            13f, AdminDesignTokens.light.textPrimary
        ), spaced())
        card.addView(text(
            "Source: ${item.sourceType} / ${item.sourceReference}\nEvidence: ${item.evidenceReference}\nReason: ${item.reason}",
            12f, AdminDesignTokens.light.textSecondary
        ), spaced())
        if (item.reviewedQuantity != null || item.reviewedTotalValue != null) card.addView(text("Reconciled quantity: ${item.reviewedQuantity ?: 0} • Reconciled value: ${item.reviewedTotalValue ?: item.totalValue}", 12f, AdminDesignTokens.light.textSecondary), spaced())
        if (item.reviewReason.isNotBlank()) card.addView(text("Review: ${item.reviewReason}", 12f, AdminDesignTokens.light.textSecondary), spaced())
        item.events.forEach { event ->
            card.addView(text(
                "${event.eventType} • ${event.occurredAt}\n${event.reason}",
                11f, AdminDesignTokens.light.textSecondary
            ), spaced())
        }
        if (item.status == "draft") {
            card.addView(actionButton("Submit for independent approval") {
                reasonDialog("Submission reason") { actions.submit(item.id, it) }
            }, spaced())
        }
        if (item.status == "submitted") {
            card.addView(actionButton("Approve with quantity/value reconciliation") { showReviewDialog(item, "approved") }, spaced())
            card.addView(actionButton("Reject") { showReviewDialog(item, "rejected") }, spaced())
        }
        return card
    }

    private fun showCreateDialog() {
        val fields = listOf(
            "Own product ID" to "",
            "Opening quantity (must match current stock)" to "1",
            "Valuation date (YYYY-MM-DD)" to java.time.LocalDate.now().toString(),
            "Direct acquisition total" to "0.00",
            "Freight total" to "0.00",
            "Duty total" to "0.00",
            "Handling total" to "0.00",
            "Source type: physical_count / purchase_invoice / opening_statement / other" to "physical_count",
            "Source reference" to "",
            "Evidence document reference" to "",
            "Reason (minimum 10 characters)" to ""
        )
        val inputs = fields.map { (hint, value) ->
            EditText(context).apply {
                this.hint = hint
                setSingleLine(true)
                setText(value)
                if (hint.contains("quantity") || hint.contains("total")) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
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
            .setTitle("Create Own inventory cost baseline")
            .setView(scroll)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save draft") { _, _ ->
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
        val quantity = EditText(context).apply { hint = "Physically reconciled quantity"; setSingleLine(true); setText(item.quantitySnapshot.toString()); inputType = InputType.TYPE_CLASS_NUMBER }
        val total = EditText(context).apply { hint = "Independently reconciled total value"; setSingleLine(true); setText(item.totalValue.toPlainString()); inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL }
        val reason = EditText(context).apply { hint = "Review reason (minimum 10 characters)"; minLines = 2; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE }
        val form = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(8)); addView(quantity); addView(total); addView(reason) }
        AlertDialog.Builder(context).setTitle(if (decision == "approved") "Independent quantity/value reconciliation" else "Reject cost baseline")
            .setView(form).setNegativeButton("Cancel", null)
            .setPositiveButton("Continue") { _, _ -> actions.review(item.id, decision, quantity.text.toString(), total.text.toString(), reason.text.toString()) }
            .show()
    }

    private fun reasonDialog(title: String, submit: (String) -> Unit) {
        val input = EditText(context).apply {
            hint = "Reason (minimum 10 characters)"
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

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
