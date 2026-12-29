package com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation

import android.content.Context
import android.content.Intent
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

/** Native Android dashboard view; all figures are labelled by their actual data meaning. */
class OwnDashboardView(
    context: Context,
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
        setPadding(0, dp(4), 0, dp(12))
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val metrics = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }
    private val recent = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    init {
        isFillViewport = true
        setBackgroundColor(BACKGROUND)
        addView(content)
        content.addView(title("ড্যাশবোর্ড", 25f, INK, true))
        content.addView(title("নিজস্ব ব্যবসার অপারেশনাল সারসংক্ষেপ", 13f, MUTED))
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(actionButton("রিফ্রেশ", onRefresh), weightParams())
            addView(actionButton("অর্ডার", openOrders), weightParams())
            addView(actionButton("পণ্য", openProducts), weightParams())
            addView(actionButton("রিপোর্ট", { shareReport() }), weightParams())
        }
        content.addView(actions)
        content.addView(status)
        content.addView(metrics)
        content.addView(title("সাম্প্রতিক অর্ডার", 18f, INK, true).apply {
            setPadding(0, dp(18), 0, dp(8))
        })
        content.addView(recent)
    }

    private var lastSnapshot: OwnDashboardSnapshot? = null

    private fun shareReport() {
        val snapshot = lastSnapshot ?: return
        val rows = buildString {
            appendLine("order_id,status,customer_order_value,item_count,created_at")
            snapshot.allOrders.forEach { order ->
                appendLine(listOf(
                    csv(order.id),
                    csv(order.status),
                    csv(order.totalAmount.toPlainString()),
                    csv(order.itemCount.toString()),
                    csv(order.createdAt)
                ).joinToString(","))
            }
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Business Orders Report")
            putExtra(Intent.EXTRA_TEXT, rows)
        }
        context.startActivity(Intent.createChooser(send, "অর্ডার রিপোর্ট শেয়ার করুন"))
    }

    private fun csv(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    fun render(state: OwnDashboardState) {
        status.text = when {
            state.loading -> "ড্যাশবোর্ডের তথ্য লোড হচ্ছে…"
            state.error != null -> "তথ্য লোড হয়নি: ${state.error}"
            state.snapshot == null -> "ড্যাশবোর্ড প্রস্তুত নয়। রিফ্রেশ করুন।"
            else -> "সর্বশেষ লোড করা তথ্য • অর্ডার ও নিজস্ব পণ্য"
        }
        metrics.removeAllViews()
        recent.removeAllViews()
        val snapshot = state.snapshot ?: return
        lastSnapshot = snapshot
        metrics.addView(metricRow(
            metricCard("মোট অর্ডার", snapshot.orderCount.toString(), "সব স্ট্যাটাস"),
            metricCard("ডেলিভার্ড", snapshot.deliveredCount.toString(), "Delivered / Completed")
        ))
        metrics.addView(metricRow(
            metricCard("চলমান অর্ডার", snapshot.pendingCount.toString(), "বন্ধ/সম্পন্ন নয়"),
            metricCard("সক্রিয় পণ্য", snapshot.activeProductCount.toString(), "${snapshot.inactiveProductCount} নিষ্ক্রিয়")
        ))
        metrics.addView(metricRow(
            metricCard("স্বতন্ত্র গ্রাহক", snapshot.uniqueCustomerCount.toString(), "ফোন নম্বর অনুযায়ী"),
            metricCard("বাতিল অর্ডার", snapshot.cancelledCount.toString(), "Cancelled / Canceled")
        ))
        val average = NumberFormat.getNumberInstance(Locale("bn", "BD")).format(snapshot.averageOrderValue)
        metrics.addView(metricRow(
            metricCard("গড় অর্ডার ভ্যালু", "৳$average", "সব স্ট্যাটাসের গড়"),
            metricCard("মোট পণ্য", (snapshot.activeProductCount + snapshot.inactiveProductCount).toString(), "নিজস্ব ক্যাটালগ")
        ))
        metrics.addView(title("অর্ডার স্ট্যাটাস", 17f, INK, true).apply {
            setPadding(0, dp(14), 0, dp(6))
        })
        snapshot.statusBreakdown.forEach { item ->
            metrics.addView(title("${item.status}: ${item.count}", 13f, MUTED))
        }
        metrics.addView(title("চাহিদাসম্পন্ন পণ্য", 17f, INK, true).apply {
            setPadding(0, dp(14), 0, dp(6))
        })
        if (snapshot.popularProducts.isEmpty()) {
            metrics.addView(title("পণ্যের আইটেম-ভিত্তিক অর্ডার তথ্য নেই।", 12f, MUTED))
        } else {
            snapshot.popularProducts.forEachIndexed { index, item ->
                metrics.addView(title("${index + 1}. ${item.title} • ${item.quantity} টি", 13f, MUTED))
            }
        }
        val money = NumberFormat.getNumberInstance(Locale("bn", "BD")).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(snapshot.customerOrderValue)
        metrics.addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(Color.WHITE, dp(14))
                setPadding(dp(16), dp(14), dp(16), dp(14))
                addView(title("মোট অর্ডার ভ্যালু (GMV-style)", 13f, MUTED, true))
                addView(title("৳$money", 24f, INK, true))
                addView(title("সব স্ট্যাটাসের customer order total। এটি Cash Received, স্বীকৃত Revenue বা Profit নয়।", 12f, MUTED))
            }.apply { layoutParams = verticalParams() }
        )
        if (snapshot.recentOrders.isEmpty()) {
            recent.addView(title("এখনো কোনো অর্ডার পাওয়া যায়নি।", 14f, MUTED))
        } else {
            snapshot.recentOrders.forEach { order ->
                val amount = NumberFormat.getNumberInstance(Locale("bn", "BD")).format(order.totalAmount)
                recent.addView(
                    LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        background = rounded(Color.WHITE, dp(12))
                        setPadding(dp(14), dp(12), dp(14), dp(12))
                        addView(title("অর্ডার #${order.id.takeLast(8)}", 14f, INK, true))
                        addView(title(
                            listOf(order.customerName.ifBlank { "নাম নেই" }, order.status.ifBlank { "স্ট্যাটাস নেই" })
                                .joinToString(" • "),
                            12f, MUTED
                        ))
                        addView(title("৳$amount • ${order.itemCount} টি পণ্য", 13f, INK))
                    }.apply { layoutParams = verticalParams() }
                )
            }
        }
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
        }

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
    }
}
