package com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.graphics.Canvas
import android.graphics.Color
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
        content.addView(sectionTitle("আর্থিক অবস্থা", "প্রকৃত collection ও আলাদা expense ledger"), verticalParams(8))
        content.addView(metrics, verticalParams(14))
    }

    fun render(state: OwnDashboardState) {
        status.text = when {
            state.loading -> "নিজস্ব ব্যবসার সব ledger ও monitoring data লোড হচ্ছে…"
            state.error != null -> "ড্যাশবোর্ড লোড করা যায়নি: ${state.error}"
            state.snapshot == null -> "ডেটা পাওয়া যায়নি। রিফ্রেশ করুন।"
            else -> "সর্বশেষ সম্পূর্ণ পৃষ্ঠা-ভিত্তিক Own Business ডেটা"
        }
        status.setTextColor(if (state.error != null) DANGER else MUTED)
        val snapshot = state.snapshot ?: return
        metrics.removeAllViews()

        metrics.addView(metricGrid(listOf(
            Triple("প্রকৃত গ্রাহক সংগ্রহ", money(snapshot.collectedAmount), TEAL),
            Triple("অপারেটিং খরচ", money(snapshot.operatingExpense), ORANGE),
            Triple("প্রকৃত ডেলিভারি খরচ", money(snapshot.deliveryExpense), RED),
            Triple("পণ্য ক্রয় ব্যয়", money(snapshot.purchaseSpend), PURPLE),
            Triple("মোট রেকর্ডকৃত ব্যয়", money(snapshot.totalRecordedSpend), BLUE),
            Triple("সংগ্রহ রেকর্ড", snapshot.collectionCount.toString(), TEAL),
            Triple("Revenue", "হিসাব নেই", MUTED),
            Triple("Gross Profit", "হিসাব নেই", MUTED),
            Triple("Net Profit / Loss", "হিসাব নেই", MUTED),
            Triple("Profit Margin", "হিসাব নেই", MUTED),
            Triple("গ্রাহকের বকেয়া", "হিসাব নেই", MUTED),
            Triple("Cash Balance / Flow", "হিসাব নেই", MUTED)
        )), verticalParams(8))
        metrics.addView(infoCard(
            "লাভ-ক্ষতি, Revenue, Cash Balance ও বকেয়া",
            "এগুলো এখন নির্ভরযোগ্যভাবে গণনা করা যাচ্ছে না। অর্ডারের সংরক্ষিত total প্রকৃত Revenue নয়; collection, purchase ও expense ledger-এ payment/recognition-এর সব তথ্য নেই। মোট রেকর্ডকৃত ব্যয় আলাদা ledger-এর যোগফল, একই ব্যয় একাধিক ledger-এ থাকলে duplicate হতে পারে। তাই ভুল লাভ বা নগদ ব্যালেন্স দেখানো হচ্ছে না।"
        ), verticalParams(14))

        metrics.addView(sectionTitle("বিক্রয় ও অর্ডার", "অর্ডারের সংরক্ষিত মূল্যকে বিক্রয়-আয় হিসেবে ধরা হয়নি"), verticalParams(8))
        metrics.addView(metricGrid(listOf(
            Triple("মোট Own অর্ডার", snapshot.orderCount.toString(), BLUE),
            Triple("সংরক্ষিত অর্ডার মূল্য", money(snapshot.storedOrderTotal), PURPLE),
            Triple("গড় সংরক্ষিত অর্ডার মূল্য", money(divide(snapshot.storedOrderTotal, snapshot.orderCount)), TEAL),
            Triple("শেষ ৭ দিনের অর্ডার মূল্য", money(snapshot.current7DayOrderValue), BLUE),
            Triple("আগের ৭ দিনের অর্ডার মূল্য", money(snapshot.previous7DayOrderValue), MUTED)
        )), verticalParams(12))
        metrics.addView(infoCard("৭ দিনের অর্ডার-মূল্য পরিবর্তন",
            changeText(snapshot.current7DayOrderValue, snapshot.previous7DayOrderValue)), verticalParams(10))
        metrics.addView(barChartCard("দৈনিক অর্ডার মূল্য • শেষ ৭ দিন", snapshot.dailyOrderValue, BLUE), verticalParams(10))
        metrics.addView(barChartCard("মাসভিত্তিক অর্ডার মূল্য • শেষ ৬ মাস", snapshot.monthlyOrderValue, TEAL), verticalParams(10))
        metrics.addView(barChartCard("গ্রাহক সংগ্রহ বনাম রেকর্ডকৃত ব্যয়ের ledger তুলনা",
            listOf(OwnDashboardTrend("সংগ্রহ", snapshot.collectedAmount),
                OwnDashboardTrend("ব্যয়", snapshot.totalRecordedSpend)), PURPLE), verticalParams(10))
        metrics.addView(statusCard(snapshot), verticalParams(14))
        metrics.addView(recentOrdersCard(snapshot), verticalParams(14))

        metrics.addView(sectionTitle("পণ্য ও স্টক", "নিজস্ব ক্যাটালগ ও ইনভেন্টরি"), verticalParams(8))
        metrics.addView(metricGrid(listOf(
            Triple("মোট পণ্য", snapshot.totalProductCount.toString(), BLUE),
            Triple("সক্রিয় পণ্য", snapshot.activeProductCount.toString(), TEAL),
            Triple("নিষ্ক্রিয় পণ্য", snapshot.inactiveProductCount.toString(), MUTED),
            Triple("স্টক ইউনিট", snapshot.stockUnits.toString(), PURPLE),
            Triple("স্টকের ক্রয়মূল্য", money(snapshot.stockValue), BLUE),
            Triple("স্টক শূন্য", snapshot.outOfStockProductCount.toString(), RED)
        )), verticalParams(10))
        metrics.addView(rankCard("শীর্ষ বিক্রীত পণ্য • অর্ডার আইটেমের পরিমাণ", snapshot.topProducts.map {
            "${it.title}  •  ${it.units} ইউনিট  •  ${it.orderCount} অর্ডার"
        }, "অর্ডার আইটেমে পণ্যের নাম ও পরিমাণ না থাকলে সেটি এই তালিকায় ধরা যাবে না।"), verticalParams(14))

        metrics.addView(sectionTitle("গ্রাহক বিশ্লেষণ", "শুধু Own Business অর্ডার ইতিহাস"), verticalParams(8))
        metrics.addView(metricGrid(listOf(
            Triple("মোট গ্রাহক", snapshot.customerCount.toString(), BLUE),
            Triple("নতুন গ্রাহক • ৩০ দিন", snapshot.newCustomerCount30d?.toString() ?: "তথ্য নেই", MUTED),
            Triple("পুনরায় অর্ডারকারী", snapshot.repeatCustomerCount.toString(), PURPLE)
        )), verticalParams(10))
        if (snapshot.newCustomerCount30d == null) {
            metrics.addView(infoCard("নতুন গ্রাহকের সময়ভিত্তিক হিসাব",
                "Backend-এর Own customer projection-এ canonical first_order_at না আসা পর্যন্ত এই সংখ্যা দেখানো হচ্ছে না। অনুমানভিত্তিক ফোন/নাম grouping ব্যবহার করা হয়নি."), verticalParams(10))
        }
        val topCustomer = snapshot.topCustomer?.let {
            "${it.name} • ${it.orderCount}টি অর্ডার • সংরক্ষিত অর্ডার মূল্য ${money(it.storedOrderValue)}"
        } ?: "এখনও গ্রাহক অর্ডার ডেটা নেই।"
        metrics.addView(infoCard("সর্বোচ্চ অর্ডার-মূল্যের গ্রাহক", topCustomer +
            "\nএটি paid amount বা customer lifetime spend নয়; সংরক্ষিত অর্ডার total-এর যোগফল।\nRegular customer-এর সংজ্ঞা ও customer-wise outstanding ledger নেই, তাই ওই হিসাব দেখানো হয়নি।"), verticalParams(14))

        metrics.addView(sectionTitle("অপারেটিং খরচের বিশ্লেষণ", "Finance ledger-এ থাকা খরচের বিবরণ অনুযায়ী"), verticalParams(8))
        metrics.addView(expenseCard(snapshot.expenseBreakdown), verticalParams(14))

        metrics.addView(sectionTitle("ব্যবসার সতর্কতা", "উপলভ্য ডেটা থেকে শনাক্ত হওয়া সংকেত"), verticalParams(8))
        metrics.addView(alertCard(snapshot), verticalParams(14))
    }

    private fun hero() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(12, 35, 64), Color.rgb(24, 74, 112), Color.rgb(22, 112, 112))
        ).apply { cornerRadius = dp(22).toFloat() }
        elevation = dp(5).toFloat()
        setPadding(dp(18), dp(18), dp(18), dp(18))
        addView(label("MM BAZAAR  /  OWN BUSINESS", 10f, Color.rgb(177, 211, 235), true))
        addView(label("ব্যবসা মনিটরিং ড্যাশবোর্ড", 22f, Color.WHITE, true).apply {
            setPadding(0, dp(7), 0, dp(3))
        })
        addView(label("আর্থিক হিসাব • বিক্রয় • পণ্য • গ্রাহক • বিশ্লেষণ • সতর্কতা", 11f, Color.rgb(222, 235, 245)))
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
        background = rounded(Color.WHITE, 15, BORDER)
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
        if (rows.isEmpty()) addView(label("এখনও পর্যাপ্ত ডেটা নেই।", 11f, MUTED).apply { setPadding(0, dp(8), 0, 0) })
        rows.forEachIndexed { index, value ->
            addView(label("${index + 1}. $value", 11f, MUTED).apply { setPadding(0, dp(8), 0, 0) })
            addView(MetricMiniChart(context, PURPLE, (rows.size - index).toFloat() / rows.size.coerceAtLeast(1), 1),
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(13)).apply { topMargin = dp(3) })
        }
        addView(label(note + "\\nপণ্যের profit ranking ও unsold-stock aging-এর জন্য order-time product ID/cost snapshot এবং stock-age data নেই।", 10f, MUTED).apply { setPadding(0, dp(8), 0, 0) })
    }

    private fun recentOrdersCard(snapshot: OwnDashboardSnapshot) = card().apply {
        addView(label("সাম্প্রতিক Own অর্ডার", 13f, INK, true))
        addView(label("সর্বশেষ ৫টি সম্পূর্ণ Own-attributed অর্ডার • সংরক্ষিত অর্ডার মূল্য", 10f, MUTED).apply {
            setPadding(0, dp(3), 0, dp(7))
        })
        if (snapshot.recentOrders.isEmpty()) {
            addView(label("এখনও কোনো Own অর্ডার পাওয়া যায়নি।", 11f, MUTED).apply {
                setPadding(0, dp(8), 0, 0)
            })
        }
        snapshot.recentOrders.forEachIndexed { index, order ->
            if (index > 0) addView(View(context).apply { setBackgroundColor(BORDER) },
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(1)).apply {
                    topMargin = dp(7); bottomMargin = dp(7)
                })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(label(order.customerName.ifBlank { "নামহীন গ্রাহক" }, 11f, INK, true))
                    addView(label("অর্ডার #${order.id.takeLast(8)} • ${order.status.ifBlank { "অনির্ধারিত" }}", 10f, MUTED).apply {
                        setPadding(0, dp(3), 0, 0)
                    })
                }, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
                addView(label(money(order.totalAmount), 11f, BLUE, true))
            }, verticalParams(2))
        }
        addView(label("এই অঙ্ক অর্ডারে সংরক্ষিত মূল্য; এটি আদায়, Revenue বা Profit নয়।", 10f, MUTED).apply {
            setPadding(0, dp(8), 0, 0)
        })
    }

    private fun statusCard(snapshot: OwnDashboardSnapshot) = card().apply {
        addView(label("অর্ডার স্ট্যাটাস অনুযায়ী", 13f, INK, true))
        val total = snapshot.orderStatusCounts.values.sum().coerceAtLeast(1)
        snapshot.orderStatusCounts.entries.sortedByDescending { it.value }.forEach { (status, count) ->
            addView(label("$status  •  ${count}টি  (${count * 100 / total}%)", 11f, MUTED).apply {
                setPadding(0, dp(8), 0, dp(1))
            })
            addView(progressBar(count.toFloat() / total, BLUE), LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(6)).apply {
                topMargin = dp(3)
            })
        }
    }

    private fun expenseCard(rows: List<OwnDashboardExpenseRank>) = card().apply {
        addView(label("শীর্ষ ৫ খরচের বিবরণ", 13f, INK, true))
        if (rows.isEmpty()) addView(label("কোনো অপারেটিং খরচের রেকর্ড নেই।", 11f, MUTED).apply { setPadding(0, dp(8), 0, 0) })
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
        addView(label("বর্তমান expense schema-তে আলাদা category field নেই, তাই category বানিয়ে দেখানো হয়নি।", 10f, MUTED).apply {
            setPadding(0, dp(8), 0, 0)
        })
    }

    private fun alertCard(snapshot: OwnDashboardSnapshot) = card().apply {
        val alerts = mutableListOf<Pair<String, Int>>()
        if (snapshot.outOfStockProductCount > 0) alerts += "${snapshot.outOfStockProductCount}টি পণ্যের স্টক শূন্য।" to RED
        if (snapshot.salesDeclining) alerts += "শেষ ৭ দিনের অর্ডার মূল্য আগের ৭ দিনের চেয়ে কম।" to ORANGE
        if (snapshot.recordedSpendRising) alerts += "শেষ ৭ দিনে রেকর্ডকৃত ব্যয় আগের ৭ দিনের চেয়ে বেশি।" to ORANGE
        if (alerts.isEmpty()) alerts += "বর্তমান উপলভ্য ডেটায় কোনো স্বয়ংক্রিয় সতর্কতা ট্রিগার হয়নি।" to TEAL
        alerts.forEachIndexed { index, (message, tint) ->
            addView(label("•  $message", 11f, tint, true).apply { setPadding(0, dp(5), 0, dp(5)) })
            addView(MetricMiniChart(context, tint, if (snapshot.outOfStockProductCount > 0 && index == 0) 1f else null, 3),
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(16)).apply { bottomMargin = dp(4) })
        }
        addView(label(
            "বাজেট সীমা, পণ্যের নির্ধারিত low-stock threshold, delivery due date, credit terms ও reconciled profit data নেই; তাই overspending, overdue, loss বা low-margin alert অনুমান করে দেখানো হয়নি।",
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
        if (value.contains("হিসাব নেই") || value.isBlank()) return null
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
        background = rounded(Color.WHITE, 16, BORDER)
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
        if (previous <= BigDecimal.ZERO) return "আগের ৭ দিনের অর্ডার মূল্য শূন্য বা অনুপস্থিত; শতাংশ পরিবর্তন হিসাব করা যায়নি।"
        val percent = current.subtract(previous).multiply(BigDecimal("100"))
            .divide(previous, 1, RoundingMode.HALF_UP)
        val direction = if (percent > BigDecimal.ZERO) "বৃদ্ধি" else if (percent < BigDecimal.ZERO) "হ্রাস" else "পরিবর্তন নেই"
        return "$direction: ${percent.abs()}% (অর্ডারের সংরক্ষিত মূল্য; Revenue নয়)।"
    }

    private fun divide(value: BigDecimal, count: Int): BigDecimal =
        if (count <= 0) BigDecimal.ZERO else value.divide(BigDecimal.valueOf(count.toLong()), 2, RoundingMode.HALF_UP)

    private fun money(value: BigDecimal): String =
        NumberFormat.getCurrencyInstance(Locale("bn", "BD")).format(value)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val BACKGROUND = AdminDesignTokens.light.canvas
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
