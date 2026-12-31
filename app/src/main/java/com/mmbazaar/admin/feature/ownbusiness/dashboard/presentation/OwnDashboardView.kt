package com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation

import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.dashboard.domain.OwnDashboardExpenseRank
import com.mmbazaar.admin.feature.ownbusiness.dashboard.domain.OwnDashboardSnapshot
import com.mmbazaar.admin.feature.ownbusiness.dashboard.domain.OwnDashboardTrend
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** Full Own-only business monitoring dashboard. Financial labels preserve ledger limitations. */
class OwnDashboardView(context: android.content.Context) : ScrollView(context) {
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(30))
    }
    private val status = label("", 12f, MUTED)
    private val metrics = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    init {
        isFillViewport = true
        clipToPadding = false
        setBackgroundColor(BACKGROUND)
        addView(content)
        content.addView(hero())
        content.addView(status, verticalParams(12))
        content.addView(sectionTitle(context.getString(R.string.own_dashboard_financial_status), context.getString(R.string.own_dashboard_financial_subtitle)), verticalParams(8))
        content.addView(metrics, verticalParams(14))
    }

    fun render(state: OwnDashboardState) {
        status.text = when {
            state.loading -> context.getString(R.string.own_dashboard_loading)
            state.error != null -> context.getString(R.string.own_dashboard_load_failed, state.error)
            state.snapshot == null -> context.getString(R.string.own_dashboard_no_data)
            else -> context.getString(R.string.own_dashboard_freshness)
        }
        status.setTextColor(if (state.error != null) DANGER else MUTED)
        val snapshot = state.snapshot ?: return
        metrics.removeAllViews()

        metrics.addView(metricGrid(listOf(
            Triple(context.getString(R.string.own_dashboard_collected), money(snapshot.collectedAmount), TEAL),
            Triple(context.getString(R.string.own_dashboard_operating_expense), money(snapshot.operatingExpense), ORANGE),
            Triple(context.getString(R.string.own_dashboard_delivery_expense), money(snapshot.deliveryExpense), RED),
            Triple(context.getString(R.string.own_dashboard_purchase_spend), money(snapshot.purchaseSpend), PURPLE),
            Triple(context.getString(R.string.own_dashboard_total_recorded_spend), money(snapshot.totalRecordedSpend), BLUE),
            Triple(context.getString(R.string.own_dashboard_collection_records), snapshot.collectionCount.toString(), TEAL),
            Triple(context.getString(R.string.own_dashboard_revenue), context.getString(R.string.own_dashboard_not_calculated), MUTED),
            Triple(context.getString(R.string.own_dashboard_gross_profit), context.getString(R.string.own_dashboard_not_calculated), MUTED),
            Triple(context.getString(R.string.own_dashboard_net_profit_loss), context.getString(R.string.own_dashboard_not_calculated), MUTED),
            Triple(context.getString(R.string.own_dashboard_profit_margin), context.getString(R.string.own_dashboard_not_calculated), MUTED),
            Triple(context.getString(R.string.own_dashboard_customer_due), context.getString(R.string.own_dashboard_not_calculated), MUTED),
            Triple(context.getString(R.string.own_dashboard_cash_balance_flow), context.getString(R.string.own_dashboard_not_calculated), MUTED)
        )), verticalParams(8))
        metrics.addView(infoCard(
            context.getString(R.string.own_dashboard_finance_caution_title),
            context.getString(R.string.own_dashboard_finance_caution_description)
        ), verticalParams(14))

        metrics.addView(sectionTitle(context.getString(R.string.own_dashboard_sales_orders), context.getString(R.string.own_dashboard_order_value_disclaimer)), verticalParams(8))
        metrics.addView(metricGrid(listOf(
            Triple(context.getString(R.string.own_dashboard_total_orders), snapshot.orderCount.toString(), BLUE),
            Triple(context.getString(R.string.own_dashboard_stored_order_value), money(snapshot.storedOrderTotal), PURPLE),
            Triple(context.getString(R.string.own_dashboard_average_stored_order_value), money(divide(snapshot.storedOrderTotal, snapshot.orderCount)), TEAL),
            Triple(context.getString(R.string.own_dashboard_current_7day_order_value), money(snapshot.current7DayOrderValue), BLUE),
            Triple(context.getString(R.string.own_dashboard_previous_7day_order_value), money(snapshot.previous7DayOrderValue), MUTED)
        )), verticalParams(12))
        metrics.addView(infoCard(context.getString(R.string.own_dashboard_7day_change),
            changeText(snapshot.current7DayOrderValue, snapshot.previous7DayOrderValue)), verticalParams(10))
        metrics.addView(barChartCard(context.getString(R.string.own_dashboard_daily_order_value), snapshot.dailyOrderValue, BLUE), verticalParams(10))
        metrics.addView(barChartCard(context.getString(R.string.own_dashboard_monthly_order_value), snapshot.monthlyOrderValue, TEAL), verticalParams(10))
        metrics.addView(barChartCard(context.getString(R.string.own_dashboard_collection_expense_comparison),
            listOf(OwnDashboardTrend(context.getString(R.string.own_dashboard_collection), snapshot.collectedAmount),
                OwnDashboardTrend(context.getString(R.string.own_dashboard_expense), snapshot.totalRecordedSpend)), PURPLE), verticalParams(10))
        metrics.addView(statusCard(snapshot), verticalParams(14))

        metrics.addView(sectionTitle(context.getString(R.string.own_dashboard_products_stock), context.getString(R.string.own_dashboard_catalogue_inventory)), verticalParams(8))
        metrics.addView(metricGrid(listOf(
            Triple(context.getString(R.string.own_dashboard_total_products), snapshot.totalProductCount.toString(), BLUE),
            Triple(context.getString(R.string.own_dashboard_active_products), snapshot.activeProductCount.toString(), TEAL),
            Triple(context.getString(R.string.own_dashboard_inactive_products), snapshot.inactiveProductCount.toString(), MUTED),
            Triple(context.getString(R.string.own_dashboard_stock_units), snapshot.stockUnits.toString(), PURPLE),
            Triple(context.getString(R.string.own_dashboard_stock_value), money(snapshot.stockValue), BLUE),
            Triple(context.getString(R.string.own_dashboard_out_of_stock), snapshot.outOfStockProductCount.toString(), RED)
        )), verticalParams(10))
        metrics.addView(rankCard(context.getString(R.string.own_dashboard_top_products), snapshot.topProducts.map {
            context.getString(R.string.own_dashboard_top_product_format, it.title, it.units, it.orderCount)
        }, context.getString(R.string.own_dashboard_top_products_note)), verticalParams(14))

        metrics.addView(sectionTitle(context.getString(R.string.own_dashboard_customer_analysis), context.getString(R.string.own_dashboard_customer_scope)), verticalParams(8))
        metrics.addView(metricGrid(listOf(
            Triple(context.getString(R.string.own_dashboard_total_customers), snapshot.customerCount.toString(), BLUE),
            Triple(context.getString(R.string.own_dashboard_new_customers_30d), snapshot.newCustomerCount30d.toString(), TEAL),
            Triple(context.getString(R.string.own_dashboard_repeat_customers), snapshot.repeatCustomerCount.toString(), PURPLE)
        )), verticalParams(10))
        val topCustomer = snapshot.topCustomer?.let {
            context.getString(R.string.own_dashboard_top_customer_format, it.name, it.orderCount, money(it.storedOrderValue))
        } ?: context.getString(R.string.own_dashboard_no_customer_orders)
        metrics.addView(infoCard(context.getString(R.string.own_dashboard_top_customer), topCustomer +
            context.getString(R.string.own_dashboard_top_customer_disclaimer)), verticalParams(14))

        metrics.addView(sectionTitle(context.getString(R.string.own_dashboard_expense_analysis), context.getString(R.string.own_dashboard_expense_analysis_subtitle)), verticalParams(8))
        metrics.addView(expenseCard(snapshot.expenseBreakdown), verticalParams(14))

        metrics.addView(sectionTitle(context.getString(R.string.own_dashboard_business_alerts), context.getString(R.string.own_dashboard_alerts_subtitle)), verticalParams(8))
        metrics.addView(alertCard(snapshot), verticalParams(14))
    }

    private fun hero() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            setColor(SURFACE)
            cornerRadius = dp(20).toFloat()
            setStroke(dp(1), BORDER)
        }
        setPadding(dp(18), dp(18), dp(18), dp(18))
        addView(label(context.getString(R.string.own_dashboard_brand_title), 10f, TEAL, true))
        addView(label(context.getString(R.string.own_dashboard_hero_title), 22f, INK, true).apply {
            setPadding(0, dp(7), 0, dp(3))
        })
        addView(label(
            context.getString(R.string.own_dashboard_hero_subtitle),
            11f,
            MUTED
        ))
    }

    private fun metricGrid(items: List<Triple<String, String, Int>>) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val numeric = items.map { parseMetric(it.second) }
        val maxValue = numeric.filterNotNull().maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        items.chunked(2).forEachIndexed { rowIndex, rowItems ->
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            rowItems.forEachIndexed { columnIndex, item ->
                val index = rowIndex * 2 + columnIndex
                val fraction = numeric[index]?.let { (it / maxValue).toFloat().coerceIn(0.04f, 1f) }
                row.addView(metricCard(item.first, item.second, item.third, fraction, index % 5),
                    LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
            }
            if (rowItems.size == 1) row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            addView(row, verticalParams(7))
        }
    }

    private fun metricCard(title: String, value: String, tint: Int, fraction: Float?, chartType: Int) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(SURFACE, 15, BORDER)
        elevation = dp(2).toFloat()
        setPadding(dp(12), dp(12), dp(10), dp(12))
        addView(label(title, 10f, MUTED, true))
        addView(label(value, 18f, INK, true).apply {
            setPadding(0, dp(6), 0, dp(2))
            maxLines = 2
        })
        addView(MetricMiniChart(context, tint, fraction, chartType), LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(30)).apply {
            topMargin = dp(9)
        })
    }

    private fun sectionTitle(title: String, subtitle: String) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(label(title, 16f, INK, true))
        addView(label(subtitle, 10f, MUTED).apply { setPadding(0, dp(2), 0, 0) })
    }

    private fun infoCard(title: String, body: String) = card().apply {
        addView(label(title, 13f, INK, true))
        addView(MetricMiniChart(context, BLUE, null, 0), LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(24)).apply { topMargin = dp(5) })
        addView(label(body, 11f, MUTED).apply { setPadding(0, dp(7), 0, 0) })
    }

    private fun rankCard(title: String, rows: List<String>, note: String) = card().apply {
        addView(label(title, 13f, INK, true))
        if (rows.isEmpty()) addView(label(context.getString(R.string.own_dashboard_insufficient_data), 11f, MUTED).apply { setPadding(0, dp(8), 0, 0) })
        rows.forEachIndexed { index, value ->
            addView(label(context.getString(R.string.own_dashboard_ranked_item_format, index + 1, value), 11f, MUTED).apply { setPadding(0, dp(8), 0, 0) })
            addView(MetricMiniChart(context, PURPLE, (rows.size - index).toFloat() / rows.size.coerceAtLeast(1), 1),
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(13)).apply { topMargin = dp(3) })
        }
        addView(label(note + context.getString(R.string.own_dashboard_product_ranking_note), 10f, MUTED).apply { setPadding(0, dp(8), 0, 0) })
    }

    private fun statusCard(snapshot: OwnDashboardSnapshot) = card().apply {
        addView(label(context.getString(R.string.own_dashboard_order_status_breakdown), 13f, INK, true))
        val total = snapshot.orderStatusCounts.values.sum().coerceAtLeast(1)
        snapshot.orderStatusCounts.entries.sortedByDescending { it.value }.forEach { (status, count) ->
            addView(label(context.getString(R.string.own_dashboard_order_status_format, status, count, count * 100 / total), 11f, MUTED).apply {
                setPadding(0, dp(8), 0, dp(1))
            })
            addView(progressBar(count.toFloat() / total, BLUE), LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(6)).apply {
                topMargin = dp(3)
            })
        }
    }

    private fun expenseCard(rows: List<OwnDashboardExpenseRank>) = card().apply {
        addView(label(context.getString(R.string.own_dashboard_top_expenses), 13f, INK, true))
        if (rows.isEmpty()) addView(label(context.getString(R.string.own_dashboard_no_expenses), 11f, MUTED).apply { setPadding(0, dp(8), 0, 0) })
        rows.forEach { row ->
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(label(row.title, 11f, MUTED), LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
                addView(label(money(row.amount), 11f, INK, true))
            }, verticalParams(2))
            val maxExpense = rows.maxOfOrNull { it.amount }?.toFloat()?.coerceAtLeast(1f) ?: 1f
            addView(MetricMiniChart(context, ORANGE, (row.amount.toFloat() / maxExpense).coerceIn(0.03f, 1f), 1),
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(12)).apply { bottomMargin = dp(5) })
        }
        addView(label(context.getString(R.string.own_dashboard_expense_category_note), 10f, MUTED).apply {
            setPadding(0, dp(8), 0, 0)
        })
    }

    private fun alertCard(snapshot: OwnDashboardSnapshot) = card().apply {
        val alerts = mutableListOf<Pair<String, Int>>()
        if (snapshot.outOfStockProductCount > 0) alerts += context.getString(R.string.own_dashboard_alert_out_of_stock, snapshot.outOfStockProductCount) to RED
        if (snapshot.salesDeclining) alerts += context.getString(R.string.own_dashboard_alert_sales_declining) to ORANGE
        if (snapshot.recordedSpendRising) alerts += context.getString(R.string.own_dashboard_alert_expense_rising) to ORANGE
        if (alerts.isEmpty()) alerts += context.getString(R.string.own_dashboard_no_alerts) to TEAL
        alerts.forEachIndexed { index, (message, tint) ->
            addView(label(context.getString(R.string.own_dashboard_alert_message, message), 11f, tint, true).apply { setPadding(0, dp(5), 0, dp(5)) })
            addView(MetricMiniChart(context, tint, if (snapshot.outOfStockProductCount > 0 && index == 0) 1f else null, 3),
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(16)).apply { bottomMargin = dp(4) })
        }
        addView(label(
            context.getString(R.string.own_dashboard_alerts_policy_note),
            10f, MUTED
        ).apply { setPadding(0, dp(8), 0, 0) })
    }

    private fun barChartCard(title: String, values: List<OwnDashboardTrend>, tint: Int) = card().apply {
        addView(label(title, 13f, INK, true))
        addView(MiniBarChart(context, values, tint), LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(132)).apply {
            topMargin = dp(8)
        })
    }

    private inner class MiniBarChart(
        context: android.content.Context,
        private val values: List<OwnDashboardTrend>,
        private val tint: Int
    ) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (values.isEmpty()) return
            val d = resources.displayMetrics.density
            val max = values.maxOfOrNull { it.value }?.toFloat()?.coerceAtLeast(1f) ?: 1f
            val slot = width.toFloat() / values.size
            values.forEachIndexed { index, item ->
                val x = index * slot
                val fraction = (item.value.toFloat() / max).coerceIn(0f, 1f)
                val barHeight = fraction * 82f * d
                val rect = RectF(x + slot * .18f, 88f * d - barHeight, x + slot * .82f, 88f * d)
                paint.color = tint
                canvas.drawRoundRect(rect, 5f * d, 5f * d, paint)
                paint.color = MUTED
                paint.textSize = 8f * d
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText(item.label.take(7), x + slot / 2f, 106f * d, paint)
            }
        }
    }

    /** Compact chart motifs on dashboard cards; no values are invented for unavailable metrics. */
    private inner class MetricMiniChart(context: android.content.Context, private val tint: Int, private val fraction: Float?, private val type: Int) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val d = resources.displayMetrics.density
            val w = width.toFloat()
            val h = height.toFloat()
            val f = fraction?.coerceIn(0f, 1f)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2f * d
            p.strokeCap = Paint.Cap.ROUND
            p.color = BORDER
            when (type) {
                0 -> {
                    val base = h * .72f
                    canvas.drawLine(2f*d, base, w-2f*d, base, p)
                    if (f != null) {
                        p.color = tint
                        p.style = Paint.Style.FILL
                        val path = Path().apply {
                            moveTo(2f*d, base); lineTo(w*.24f, base-h*.18f*f)
                            lineTo(w*.48f, base-h*.08f*f); lineTo(w*.72f, base-h*.48f*f)
                            lineTo(w-2f*d, base-h*.32f*f); lineTo(w-2f*d, base); close()
                        }
                        canvas.drawPath(path, p)
                    }
                }
                1 -> {
                    val count = 7
                    val gap = 4f*d
                    val bw = ((w-gap*(count-1))/count).coerceAtLeast(2f*d)
                    repeat(count) { i ->
                        val factor = if (f == null) .12f else .18f + f*((i+2)%5+2)/7f
                        val bh = (h*.82f*factor).coerceAtLeast(2f*d)
                        p.style = Paint.Style.FILL
                        p.color = if (f == null) BORDER else tint
                        canvas.drawRoundRect(i*(bw+gap), h-bh, i*(bw+gap)+bw, h, 2f*d, 2f*d, p)
                    }
                }
                2 -> {
                    val size = (h-4f*d).coerceAtLeast(4f*d)
                    val left = (w-size)/2f
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 4f*d
                    p.color = BORDER
                    canvas.drawArc(left, 2f*d, left+size, size+2f*d, -90f, 360f, false, p)
                    if (f != null) { p.color = tint; canvas.drawArc(left, 2f*d, left+size, size+2f*d, -90f, 360f*f, false, p) }
                }
                3 -> {
                    val left = 2f*d
                    val cy = h/2f
                    val radius = (h*.42f).coerceAtLeast(3f*d)
                    p.color = BORDER
                    canvas.drawArc(left, cy-radius, left+radius*2, cy+radius, 180f, 180f, false, p)
                    if (f != null) { p.color = tint; canvas.drawArc(left, cy-radius, left+radius*2, cy+radius, 180f, 180f*f, false, p) }
                    p.color = BORDER
                    canvas.drawLine(left+radius*2+8f*d, cy, w-2f*d, cy, p)
                    if (f != null) { p.color = tint; canvas.drawLine(left+radius*2+8f*d, cy, left+radius*2+8f*d+(w-left-radius*2-12f*d)*f, cy, p) }
                }
                else -> {
                    val top = h*.2f
                    val bottom = h*.8f
                    p.color = BORDER
                    canvas.drawRoundRect(2f*d, top, w-2f*d, bottom, 4f*d, 4f*d, p)
                    if (f != null) { p.style = Paint.Style.FILL; p.color = tint; canvas.drawRoundRect(2f*d, top, 2f*d+(w-4f*d)*f, bottom, 4f*d, 4f*d, p) }
                }
            }
        }
    }

    private fun parseMetric(value: String): Double? {
        if (value.contains(context.getString(R.string.own_dashboard_not_calculated)) || value.isBlank()) return null
        val normalized = value.map { ch ->
            if (ch in '০'..'৯') ('0'.code + ch.code - '০'.code).toChar() else ch
        }.joinToString("")
        return normalized.filter { it.isDigit() || it == '.' || it == '-' }.toDoubleOrNull()?.takeIf { it >= 0.0 }
    }

    private fun progressBar(fraction: Float, color: Int) = View(context).apply {
        background = GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(5).toFloat()
        }
        scaleX = fraction.coerceIn(0.02f, 1f)
        pivotX = 0f
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(SURFACE, 16, BORDER)
        elevation = dp(2).toFloat()
        setPadding(dp(14), dp(14), dp(14), dp(14))
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun rounded(color: Int, radius: Int, stroke: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun verticalParams(bottom: Int) = LinearLayout.LayoutParams(
        LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = dp(bottom) }

    private fun changeText(current: BigDecimal, previous: BigDecimal): String {
        if (previous <= BigDecimal.ZERO) return context.getString(R.string.own_dashboard_change_unavailable)
        val percent = current.subtract(previous).multiply(BigDecimal("100"))
            .divide(previous, 1, RoundingMode.HALF_UP)
        val direction = if (percent > BigDecimal.ZERO) context.getString(R.string.own_dashboard_increase) else if (percent < BigDecimal.ZERO) context.getString(R.string.own_dashboard_decrease) else context.getString(R.string.own_dashboard_no_change)
        return context.getString(R.string.own_dashboard_change_format, direction, percent.abs())
    }

    private fun divide(value: BigDecimal, count: Int): BigDecimal =
        if (count <= 0) BigDecimal.ZERO else value.divide(BigDecimal.valueOf(count.toLong()), 2, RoundingMode.HALF_UP)

    private fun money(value: BigDecimal): String =
        NumberFormat.getCurrencyInstance(Locale("bn", "BD")).format(value)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val BACKGROUND = AdminDesignTokens.light.canvas
        val SURFACE = AdminDesignTokens.light.surface
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val BORDER = AdminDesignTokens.light.border
        val BLUE = AdminDesignTokens.Chart.own
        val TEAL = AdminDesignTokens.light.own
        val PURPLE = AdminDesignTokens.Chart.supporting
        val ORANGE = AdminDesignTokens.Status.warning
        val RED = AdminDesignTokens.Status.error
        val DANGER = AdminDesignTokens.Status.error
    }
}
