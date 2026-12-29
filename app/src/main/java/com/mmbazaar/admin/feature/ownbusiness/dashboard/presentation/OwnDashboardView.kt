package com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation

import android.graphics.Color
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

/** Own Business dashboard: only Own-owned catalogue data is displayed here. */
class OwnDashboardView(
    context: android.content.Context,
    private val onRefresh: () -> Unit,
    private val openOrders: () -> Unit,
    private val openProducts: () -> Unit
) : ScrollView(context) {
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val status = TextView(context).apply {
        textSize = 13f
        setTextColor(MUTED)
        setPadding(0, dp(8), 0, dp(12))
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val metrics = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    init {
        isFillViewport = true
        setBackgroundColor(BACKGROUND)
        addView(content)
        content.addView(title("নিজস্ব ব্যবসার ড্যাশবোর্ড", 25f, INK, true))
        content.addView(title("শুধু MM BAZAAR-এর নিজস্ব পণ্য ও নিশ্চিত Own অর্ডার", 13f, MUTED))
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(actionButton("রিফ্রেশ", onRefresh), weightParams())
            addView(actionButton("অর্ডার", openOrders), weightParams())
            addView(actionButton("পণ্য", openProducts), weightParams())
        }
        content.addView(actions)
        content.addView(status)
        content.addView(metrics)
    }

    fun render(state: OwnDashboardState) {
        status.text = when {
            state.loading -> "নিজস্ব পণ্যের তথ্য লোড হচ্ছে…"
            state.error != null -> "তথ্য লোড হয়নি: ${state.error}"
            state.snapshot == null -> "ড্যাশবোর্ড প্রস্তুত নয়। রিফ্রেশ করুন।"
            state.orderError != null -> "Own catalogue লোড হয়েছে; Own order projection এখনো উপলভ্য নয়।"
            else -> "সর্বশেষ লোড করা Own Business catalogue ও অর্ডার"
        }
        status.setTextColor(if (state.error != null) DANGER else MUTED)
        metrics.removeAllViews()
        val snapshot = state.snapshot ?: return
        metrics.addView(metricRow(
            metricCard("সক্রিয় পণ্য", snapshot.activeProductCount.toString(), "নিজস্ব ক্যাটালগ"),
            metricCard("নিষ্ক্রিয় পণ্য", snapshot.inactiveProductCount.toString(), "নিজস্ব ক্যাটালগ")
        ))
        metrics.addView(metricRow(
            metricCard("মোট নিজস্ব পণ্য", snapshot.totalProductCount.toString(), "শুধু Own catalogue"),
            metricCard("মোট স্টক ইউনিট", snapshot.stockUnits.toString(), "নিজস্ব পণ্যের বর্তমান stock")
        ))
        metrics.addView(metricCard("স্টক শূন্য বা ঋণাত্মক", snapshot.outOfStockProductCount.toString(), "শুধু Own inventory; low-stock threshold অনুমান করা হয়নি"))
        metrics.addView(metricRow(
            metricCard("সম্পূর্ণ Own অর্ডার", if (snapshot.ordersAvailable) snapshot.orderCount.toString() else "—", "প্রতিটি পণ্য Own-owned"),
            metricCard(
                "সংরক্ষিত অর্ডার total",
                if (snapshot.ordersAvailable) NumberFormat.getCurrencyInstance(Locale("bn", "BD")).format(snapshot.storedOrderTotal) else "—",
                "এটি Cash Received বা Revenue নয়"
            )
        ))
    }

    private fun metricRow(first: View, second: View) = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(first, weightParams())
        addView(second, weightParams())
    }.apply { layoutParams = verticalParams() }

    private fun metricCard(label: String, value: String, detail: String) =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, dp(14))
            setPadding(dp(14), dp(14), dp(10), dp(14))
            addView(title(label, 12f, MUTED, true))
            addView(title(value, 25f, INK, true))
            addView(title(detail, 11f, MUTED))
        }.apply { layoutParams = verticalParams() }

    private fun actionButton(label: String, action: () -> Unit) = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 12f
        setOnClickListener { action() }
    }

    private fun title(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun weightParams() = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
        marginEnd = dp(5)
    }

    private fun verticalParams() = LinearLayout.LayoutParams(
        LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = dp(8) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val BACKGROUND = Color.rgb(246, 248, 251)
        val INK = Color.rgb(15, 23, 42)
        val MUTED = Color.rgb(71, 85, 105)
        val DANGER = Color.rgb(185, 28, 28)
    }
}
