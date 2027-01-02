package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeLine
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeLineStatus

class OwnStocktakeView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun onLoadBins()
        fun onLoadHistory()
        fun onLoadMoreHistory()
        fun onLoadMoreEvents()
        fun onStart(binId: String, purpose: String)
        fun onOpen(sessionId: String)
        fun onBlindCount(lineId: String, quantity: Int)
        fun onRecount(lineId: String, quantity: Int)
        fun onInvestigate(lineId: String, quantity: Int, reason: String)
        fun onApprove(lineId: String, reason: String)
        fun onApply(lineId: String)
        fun onRefreshStaleLine(lineId: String)
        fun onCancelSession(reason: String)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = text()
    private val binPicker = Spinner(context)
    private val purpose = input("Stocktake-এর উদ্দেশ্য / কারণ")
    private val sessionId = input("আগের Stocktake Session ID")
    private val lines = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val history = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val auditTimeline = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var binIds: List<String> = emptyList()

    init {
        isFillViewport = true
        content.addView(text(context.getString(R.string.own_inventory_brand), 12f, AdminDesignTokens.light.textSecondary, true))
        content.addView(text(context.getString(R.string.own_stocktake_title), 26f, AdminDesignTokens.light.textPrimary, true))
        content.addView(text("Expected stock counter-কে দেখানো হয় না। Count mismatch হলে independent recount ও investigation প্রয়োজন।", 13f, AdminDesignTokens.light.textSecondary))
        content.addView(status)
        content.addView(text("নতুন Stocktake", 18f, AdminDesignTokens.light.textPrimary, true))
        content.addView(binPicker, spaced())
        content.addView(purpose, spaced())
        content.addView(button("নতুন Stocktake শুরু করুন") {
            val index = binPicker.selectedItemPosition
            if (index in binIds.indices) actions.onStart(binIds[index], purpose.text.toString())
            else status.text = "আগে active bin তালিকা লোড করুন।"
        }, spaced())
        content.addView(button("Bin তালিকা Refresh") { actions.onLoadBins() }, spaced())
        content.addView(text("আগের Session খুলুন", 18f, AdminDesignTokens.light.textPrimary, true))
        content.addView(sessionId, spaced())
        content.addView(button("Session খুলুন") { actions.onOpen(sessionId.text.toString().trim()) }, spaced())
        content.addView(text("Count ও approval queue", 18f, AdminDesignTokens.light.textPrimary, true))
        content.addView(lines, spaced())
        addView(content)
    }

    fun render(state: OwnStocktakeState) {
        status.text = state.error ?: state.message ?: when {
            state.loading -> "Stocktake data লোড হচ্ছে…"
            state.binsLoading -> "Active bin লোড হচ্ছে…"
            else -> ""
        }
        binIds = state.bins.map { it.id }
        binPicker.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_item,
            state.bins.map { it.displayName }
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        history.removeAllViews()
        if (state.historyLoading) history.addView(text(context.getString(R.string.own_stocktake_busy), 12f, AdminDesignTokens.light.textSecondary))
        if (state.history.isEmpty() && !state.historyLoading) {
            history.addView(text(context.getString(R.string.own_stocktake_history_empty), 12f, AdminDesignTokens.light.textSecondary))
        }
        state.history.forEach { item ->
            val historyCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE); cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            historyCard.addView(text(item.warehouseName + " • " + item.binName, 14f, AdminDesignTokens.light.textPrimary, true))
            historyCard.addView(text(context.getString(
                R.string.own_stocktake_history_summary, context.getString(sessionStatusResource(item.status)), item.startedAt, item.lineCount, item.appliedCount
            ), 11f, AdminDesignTokens.light.textSecondary))
            historyCard.addView(text(context.getString(
                R.string.own_stocktake_history_queue, item.pendingCount, item.recountCount,
                item.investigationCount, item.approvalCount, item.approvedCount
            ), 11f, AdminDesignTokens.light.textSecondary))
            historyCard.addView(button(context.getString(R.string.own_stocktake_open)) { actions.onOpen(item.id) })
            history.addView(historyCard, spaced())
        }
        if (state.historyHasMore) history.addView(button(context.getString(R.string.own_stocktake_load_more_history)) { actions.onLoadMoreHistory() }, spaced())
        auditTimeline.removeAllViews()
        if (state.eventsLoading) auditTimeline.addView(text(context.getString(R.string.own_stocktake_busy), 12f, AdminDesignTokens.light.textSecondary))
        state.events.forEach { event ->
            val eventTitle = when (event.eventType) {
                "session_started" -> R.string.own_stocktake_event_started
                "blind_count_submitted" -> R.string.own_stocktake_event_blind_count
                "independent_recount_submitted" -> R.string.own_stocktake_event_recount
                "investigation_resolved" -> R.string.own_stocktake_event_investigation
                "line_approved" -> R.string.own_stocktake_event_approved
                "adjustment_applied" -> R.string.own_stocktake_event_applied
                "count_confirmed_no_change" -> R.string.own_stocktake_event_no_change
                "session_cancelled" -> R.string.own_stocktake_event_cancelled
                "session_status_changed" -> R.string.own_stocktake_event_status_changed
                "snapshot_stale" -> R.string.own_stocktake_event_snapshot_stale
                "stale_line_reopened" -> R.string.own_stocktake_event_stale_reopened
                else -> R.string.own_stocktake_event_timeline
            }
            val eventCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE); cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            eventCard.addView(text(context.getString(eventTitle), 13f, AdminDesignTokens.light.textPrimary, true))
            eventCard.addView(text(event.createdAt, 11f, AdminDesignTokens.light.textSecondary))
            if (event.actorId.isNotBlank()) eventCard.addView(text(
                context.getString(R.string.own_stocktake_event_actor, state.actorLabels[event.actorId] ?: context.getString(R.string.own_stocktake_unknown_actor)), 11f, AdminDesignTokens.light.textSecondary
            ))
            event.quantity?.let { eventCard.addView(text(context.getString(R.string.own_stocktake_event_quantity, it), 11f, AdminDesignTokens.light.textSecondary)) }
            event.reason?.let { eventCard.addView(text(context.getString(R.string.own_stocktake_event_reason, it), 11f, AdminDesignTokens.light.textSecondary)) }
            auditTimeline.addView(eventCard, spaced())
        }
        if (state.eventsHasMore) auditTimeline.addView(button(context.getString(R.string.own_stocktake_load_more_events)) { actions.onLoadMoreEvents() }, spaced())
        lines.removeAllViews()
        val session = state.session ?: run {
            lines.addView(text("কোনো Stocktake session খোলা নেই।", 13f, AdminDesignTokens.light.textSecondary))
            return
        }
        lines.addView(text("Session: " + session.id, 12f, AdminDesignTokens.light.textSecondary))
        lines.addView(text("Status: " + session.status + " • " + session.lines.size + "টি পণ্য", 13f, AdminDesignTokens.light.textPrimary, true))
        session.lines.forEach { line ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE); cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(text(line.productTitle, 15f, AdminDesignTokens.light.textPrimary, true))
            card.addView(text(context.getString(when (line.status) { OwnStocktakeLineStatus.PENDING -> R.string.own_stocktake_status_pending; OwnStocktakeLineStatus.RECOUNT -> R.string.own_stocktake_status_recount; OwnStocktakeLineStatus.INVESTIGATION -> R.string.own_stocktake_status_investigation; OwnStocktakeLineStatus.APPROVAL -> R.string.own_stocktake_status_approval; OwnStocktakeLineStatus.APPROVED -> R.string.own_stocktake_status_approved; OwnStocktakeLineStatus.APPLIED -> R.string.own_stocktake_status_applied }), 12f, AdminDesignTokens.light.textSecondary))
            line.firstCount?.let { card.addView(text("প্রথম Count: " + it, 12f, AdminDesignTokens.light.textSecondary)) }
            line.recount?.let { card.addView(text(context.getString(R.string.own_stocktake_recount, it), 12f, AdminDesignTokens.light.textSecondary)) }
            line.finalCount?.let { card.addView(text(context.getString(R.string.own_stocktake_final_count, it), 12f, AdminDesignTokens.light.textSecondary)) }
            line.approvedCount?.let { card.addView(text(context.getString(R.string.own_stocktake_approved_count, it), 12f, AdminDesignTokens.light.textSecondary)) }
            if (state.busyLineId == line.id) card.addView(text("কাজ চলছে…", 12f, AdminDesignTokens.light.textSecondary))
            when (line.status) {
                OwnStocktakeLineStatus.PENDING -> card.addView(button("Blind count জমা দিন") { quantityDialog("Blind count") { actions.onBlindCount(line.id, it) } })
                OwnStocktakeLineStatus.RECOUNT -> card.addView(button("Independent recount জমা দিন") { quantityDialog("Independent recount") { actions.onRecount(line.id, it) } })
                OwnStocktakeLineStatus.INVESTIGATION -> card.addView(button("Investigation resolve করুন") {
                    investigationDialog { quantity, reason -> actions.onInvestigate(line.id, quantity, reason) }
                })
                OwnStocktakeLineStatus.APPROVAL -> card.addView(button("Count approve করুন") {
                    reasonDialog("Approval reason") { actions.onApprove(line.id, it) }
                })
                OwnStocktakeLineStatus.APPROVED -> card.addView(button("Approved variance apply করুন") { actions.onApply(line.id) })
                OwnStocktakeLineStatus.APPLIED -> Unit
                OwnStocktakeLineStatus.STALE -> card.addView(button(context.getString(R.string.own_stocktake_refresh_stale)) { actions.onRefreshStaleLine(line.id) })
            }
            lines.addView(card, spaced())
        }
    }

    private fun quantityDialog(title: String, submit: (Int) -> Unit) {
        val value = input("গণনা করা পরিমাণ (০ বা বেশি)").apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        AlertDialog.Builder(context).setTitle(title).setView(value)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("জমা দিন") { _, _ ->
                val quantity = value.text.toString().toIntOrNull()
                if (quantity == null || quantity < 0) status.text = "সঠিক পরিমাণ লিখুন।" else submit(quantity)
            }.show()
    }

    private fun investigationDialog(submit: (Int, String) -> Unit) {
        val quantity = input(context.getString(R.string.own_stocktake_investigation_quantity)).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val reason = input("Investigation reason (কমপক্ষে ১০ অক্ষর)")
        val form = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), dp(4)); addView(quantity); addView(reason) }
        AlertDialog.Builder(context).setTitle("Count investigation").setView(form)
            .setNegativeButton("বাতিল", null).setPositiveButton("Resolve") { _, _ ->
                val count = quantity.text.toString().toIntOrNull()
                if (count == null || count < 0 || reason.text.toString().trim().length !in 10..1000) status.text = "পরিমাণ ও যথাযথ কারণ দিন।"
                else submit(count, reason.text.toString())
            }.show()
    }

    private fun reasonDialog(title: String, submit: (String) -> Unit) {
        val reason = input("Approval reason (কমপক্ষে ১০ অক্ষর)")
        AlertDialog.Builder(context).setTitle(title).setView(reason)
            .setNegativeButton("বাতিল", null).setPositiveButton("Approve") { _, _ ->
                if (reason.text.toString().trim().length !in 10..1000) status.text = "যথাযথ approval reason দিন।"
                else submit(reason.text.toString())
            }.show()
    }

    private fun sessionStatusResource(status: String): Int = when (status) {
        "review" -> R.string.own_stocktake_session_status_review
        "approved" -> R.string.own_stocktake_session_status_approved
        "applied" -> R.string.own_stocktake_session_status_applied
        "cancelled" -> R.string.own_stocktake_session_status_cancelled
        else -> R.string.own_stocktake_session_status_counting
    }

    private fun input(hintText: String) = EditText(context).apply { hint = hintText; setSingleLine(true); textSize = 14f }
    private fun text(value: String = "", size: Float = 13f, color: Int = AdminDesignTokens.light.textPrimary, bold: Boolean = false) =
        TextView(context).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD; setPadding(0, dp(5), 0, dp(5)) }
    private fun button(value: String, click: () -> Unit) = Button(context).apply { text = value; isAllCaps = false; setOnClickListener { click() } }
    private fun spaced() = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
