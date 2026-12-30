package com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.dashboard.domain.OwnDashboardSnapshot
import java.text.NumberFormat
import java.util.Locale

/** Own Business dashboard: every metric is sourced from an Own-only repository projection. */
class OwnDashboardView(
    context: android.content.Context,
    private val onRefresh: () -> Unit,
    private val openOrders: () -> Unit,
    private val openProducts: () -> Unit
) : ScrollView(context) {
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(28))
    }
    private val status = TextView(context).apply {
        textSize = 12f
        setTextColor(MUTED)
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        setPadding(dp(2), dp(8), dp(2), dp(10))
    }
    private val metricGrid = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }
    private val productChart = ProductStatusChart(context)
    private val activeValue = TextView(context)
    private val inactiveValue = TextView(context)
    private val orderCount = TextView(context)
    private val orderTotal = TextView(context)
    private val stockValue = TextView(context)
    private val stockUnits = TextView(context)
    private val outOfStock = TextView(context)

    init {
        isFillViewport = true
        clipToPadding = false
        setBackgroundColor(BACKGROUND)
        addView(content)

        content.addView(hero())
        content.addView(actionRow(), verticalParams(12))
        content.addView(status, verticalParams(2))

        content.addView(sectionTitle("ব্যবসার সংক্ষিপ্ত চিত্র", "নিজস্ব পণ্য ও ইনভেন্টরির লাইভ সারাংশ"), verticalParams(8))
        val firstRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        firstRow.addView(metricCard("সক্রিয় পণ্য", activeValue, "বিক্রির জন্য চালু", BLUE), weightParams())
        firstRow.addView(metricCard("মোট স্টক ইউনিট", stockUnits, "নিজস্ব ইনভেন্টরি", TEAL), weightParams())
        metricGrid.addView(firstRow)
        val secondRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        secondRow.addView(metricCard("স্টক ভ্যালু", stockValue, "সংরক্ষিত ক্রয়মূল্য", PURPLE), weightParams())
        secondRow.addView(metricCard("স্টক শূন্য", outOfStock, "স্টক নেই এমন পণ্য", ORANGE), weightParams())
        metricGrid.addView(secondRow)
        content.addView(metricGrid, verticalParams(14))

        content.addView(sectionTitle("পণ্যের অবস্থা", "সক্রিয় ও নিষ্ক্রিয় নিজস্ব পণ্যের তুলনা"), verticalParams(8))
        val productCard = card()
        productCard.addView(productChart, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(126)))
        val productLegend = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(legendDot(BLUE), LinearLayout.LayoutParams(dp(9), dp(9)))
            addView(label("সক্রিয়", 11f, MUTED), LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(6)
            })
            addView(label("নিষ্ক্রিয়", 11f, MUTED))
            addView(legendDot(ORANGE), LinearLayout.LayoutParams(dp(9), dp(9)).apply {
                leftMargin = dp(6)
            })
        }
        productCard.addView(productLegend)
        content.addView(productCard, verticalParams(14))

        content.addView(sectionTitle("অর্ডার সারাংশ", "শুধু নিশ্চিত Own-owned পণ্যের অর্ডার"), verticalParams(8))
        val orderCard = card().apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.WHITE, Color.rgb(239, 246, 255))
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), BORDER)
            }
        }
        val orderRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        orderRow.addView(summaryBlock("মোট Own অর্ডার", orderCount), LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        val divider = View(context).apply { setBackgroundColor(BORDER) }
        orderRow.addView(divider, LinearLayout.LayoutParams(dp(1), dp(52)).apply {
            leftMargin = dp(10); rightMargin = dp(12)
        })
        orderRow.addView(summaryBlock("সংরক্ষিত অর্ডার total", orderTotal), LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.3f))
        orderCard.addView(orderRow)
        orderCard.addView(label("সংরক্ষিত অর্ডার total Cash Received বা Revenue নয়।", 10f, MUTED).apply {
            setPadding(0, dp(12), 0, 0)
        })
        content.addView(orderCard, verticalParams(14))

        content.addView(sectionTitle("দ্রুত কাজ", "নিজস্ব ব্যবসার গুরুত্বপূর্ণ অংশে যান"), verticalParams(8))
        val shortcuts = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        shortcuts.addView(shortcut("পণ্য ব্যবস্থাপনা", "ক্যাটালগ খুলুন", BLUE, openProducts), weightParams())
        shortcuts.addView(shortcut("অর্ডার ব্যবস্থাপনা", "Own অর্ডার দেখুন", TEAL, openOrders), weightParams())
        content.addView(shortcuts)
    }

    fun render(state: OwnDashboardState) {
        status.text = when {
            state.loading -> "নিজস্ব ব্যবসার তথ্য আপডেট হচ্ছে…"
            state.error != null -> "ড্যাশবোর্ড লোড করা যায়নি: ${state.error}"
            state.snapshot == null -> "ডেটা পাওয়া যায়নি। রিফ্রেশ করুন।"
            state.orderError != null -> "পণ্য ও স্টকের তথ্য আপডেট হয়েছে; Own অর্ডার সারাংশ এখন উপলভ্য নয়।"
            else -> "সর্বশেষ প্রাপ্ত Own Business ডেটা"
        }
        status.setTextColor(if (state.error != null) DANGER else MUTED)
        val snapshot = state.snapshot ?: return
        activeValue.text = snapshot.activeProductCount.toString()
        stockUnits.text = NumberFormat.getIntegerInstance(Locale("en", "BD")).format(snapshot.stockUnits)
        stockValue.text = money(snapshot.stockValue)
        outOfStock.text = snapshot.outOfStockProductCount.toString()
        inactiveValue.text = snapshot.inactiveProductCount.toString()
        productChart.setCounts(snapshot.activeProductCount, snapshot.inactiveProductCount)
        orderCount.text = if (snapshot.ordersAvailable) snapshot.orderCount.toString() else "—"
        orderTotal.text = if (snapshot.ordersAvailable) money(snapshot.storedOrderTotal) else "—"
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
        addView(label("নিজস্ব ব্যবসার ড্যাশবোর্ড", 23f, Color.WHITE, true).apply {
            setPadding(0, dp(7), 0, dp(3))
        })
        addView(label("পণ্য, স্টক ও অর্ডারের এক নজরের চিত্র", 12f, Color.rgb(222, 235, 245)))
    }

    private fun actionRow() = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(actionButton("↻  রিফ্রেশ", onRefresh), weightParams())
        addView(actionButton("অর্ডার", openOrders), weightParams())
        addView(actionButton("পণ্য", openProducts), weightParams())
    }

    private fun sectionTitle(title: String, subtitle: String) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(label(title, 16f, INK, true))
        addView(label(subtitle, 10f, MUTED).apply { setPadding(0, dp(2), 0, 0) })
    }

    private fun metricCard(title: String, value: TextView, detail: String, tint: Int) =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, 15, BORDER)
            elevation = dp(2).toFloat()
            setPadding(dp(12), dp(12), dp(8), dp(12))
            addView(label(title, 11f, MUTED, true))
            value.textSize = 22f
            value.setTextColor(INK)
            value.typeface = Typeface.create("sans-serif", Typeface.BOLD)
            value.setSingleLine(true)
            value.maxLines = 1
            value.setPadding(0, dp(5), 0, dp(3))
            addView(value)
            addView(label(detail, 9f, MUTED))
            addView(View(context).apply {
                background = rounded(tint, 3, tint)
            }, LinearLayout.LayoutParams(dp(30), dp(3)).apply { topMargin = dp(9) })
        }

    private fun summaryBlock(title: String, value: TextView) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(label(title, 10f, MUTED, true))
        value.textSize = 19f
        value.setTextColor(INK)
        value.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        value.setPadding(0, dp(5), 0, 0)
        addView(value)
    }

    private fun shortcut(title: String, detail: String, tint: Int, action: () -> Unit) =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, 15, BORDER)
            elevation = dp(2).toFloat()
            setPadding(dp(12), dp(12), dp(8), dp(12))
            addView(label(title, 12f, INK, true))
            addView(label(detail, 10f, MUTED).apply { setPadding(0, dp(3), 0, dp(9)) })
            addView(Button(context).apply {
                text = "খুলুন"
                isAllCaps = false
                textSize = 11f
                setTextColor(Color.WHITE)
                background = rounded(tint, 10, tint)
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(38)))
        }

    private fun actionButton(textValue: String, action: () -> Unit) = Button(context).apply {
        text = textValue
        isAllCaps = false
        textSize = 11f
        setTextColor(INK)
        background = rounded(Color.WHITE, 12, BORDER)
        setOnClickListener { action() }
    }

    private fun legendDot(color: Int) = View(context).apply { background = rounded(color, 9, color) }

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

    private fun weightParams() = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
        marginEnd = dp(6)
    }

    private fun verticalParams(bottom: Int) = LinearLayout.LayoutParams(
        LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = dp(bottom) }

    private fun money(value: java.math.BigDecimal): String =
        NumberFormat.getCurrencyInstance(Locale("bn", "BD")).format(value)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private inner class ProductStatusChart(context: android.content.Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var active = 0
        private var inactive = 0

        fun setCounts(activeCount: Int, inactiveCount: Int) {
            active = activeCount.coerceAtLeast(0)
            inactive = inactiveCount.coerceAtLeast(0)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val d = resources.displayMetrics.density
            val left = 2f * d
            val right = width - 2f * d
            val barWidth = right - left
            val total = active.toLong() + inactive.toLong()
            val rows = listOf(
                Triple("সক্রিয় পণ্য", active, BLUE),
                Triple("নিষ্ক্রিয় পণ্য", inactive, ORANGE)
            )
            rows.forEachIndexed { index, row ->
                val y = (14f + index * 55f) * d
                paint.color = MUTED
                paint.textSize = 10f * d
                paint.typeface = Typeface.DEFAULT_BOLD
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(row.first, left, y, paint)
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(row.second.toString(), right, y, paint)
                val track = RectF(left, y + 9f * d, right, y + 20f * d)
                paint.color = Color.rgb(235, 239, 244)
                canvas.drawRoundRect(track, 6f * d, 6f * d, paint)
                val fraction = if (total == 0L) 0f else row.second.toFloat() / total.toFloat()
                if (fraction > 0f) {
                    paint.color = row.third
                    canvas.drawRoundRect(
                        RectF(left, track.top, left + barWidth * fraction, track.bottom),
                        6f * d, 6f * d, paint
                    )
                }
            }
        }
    }

    private companion object {
        val BACKGROUND = Color.rgb(245, 248, 252)
        val INK = Color.rgb(18, 35, 58)
        val MUTED = Color.rgb(102, 117, 136)
        val BORDER = Color.rgb(222, 230, 239)
        val BLUE = Color.rgb(48, 123, 218)
        val TEAL = Color.rgb(27, 151, 139)
        val PURPLE = Color.rgb(126, 93, 194)
        val ORANGE = Color.rgb(222, 145, 49)
        val DANGER = Color.rgb(185, 45, 45)
    }
}
