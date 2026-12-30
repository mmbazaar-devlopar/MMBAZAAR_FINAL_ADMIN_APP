package com.mmbazaar.admin.feature.resellerbusiness.dashboard.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.resellerbusiness.dashboard.domain.ResellerDashboard
import com.mmbazaar.admin.feature.resellerbusiness.dashboard.domain.ResellerDashboardState

/**
 * Reseller-owned dashboard presentation. It renders only the summary supplied by
 * the Reseller dashboard contract and does not calculate or merge other ledgers.
 */
class ResellerDashboardView(context: Context, private val reload: () -> Unit) : ScrollView(context) {
    private val palette = AdminDesignTokens.light
    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(28))
    }
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    init {
        isFillViewport = true
        clipToPadding = false
        setBackgroundColor(palette.canvas)
        addView(body)

        body.addView(TextView(context).apply {
            text = "রিসেলার ড্যাশবোর্ড"
            textSize = 23f
            setTextColor(palette.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        body.addView(TextView(context).apply {
            text = "শুধু Reseller Business-এর অপারেশনাল সারাংশ। Own ও Supplier-এর হিসাব এখানে অন্তর্ভুক্ত নয়।"
            textSize = 13f
            setTextColor(palette.textSecondary)
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(0, dp(6), 0, dp(14))
        })
        body.addView(TextView(context).apply {
            text = "রিফ্রেশ"
            textSize = 13f
            gravity = Gravity.CENTER
            minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
            setPadding(dp(18), 0, dp(18), 0)
            setTextColor(palette.onBrand)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            background = rounded(palette.brandAction, AdminDesignTokens.Layout.fieldRadiusDp)
            isClickable = true
            isFocusable = true
            contentDescription = "রিসেলার ড্যাশবোর্ড রিফ্রেশ"
            setOnClickListener { reload() }
        }, LinearLayout.LayoutParams(-2, -2).apply {
            bottomMargin = dp(18)
        })
        body.addView(content, LinearLayout.LayoutParams(-1, -2))
    }

    fun render(state: ResellerDashboardState) {
        content.removeAllViews()
        when {
            state.loading -> content.addView(messageCard("ড্যাশবোর্ড লোড হচ্ছে…"))
            state.error != null -> {
                content.addView(messageCard(state.error))
                content.addView(TextView(context).apply {
                    text = "আবার চেষ্টা করুন"
                    textSize = 13f
                    gravity = Gravity.CENTER
                    minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
                    setTextColor(palette.reseller)
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { reload() }
                })
            }
            state.dashboard != null -> renderDashboard(state.dashboard)
            else -> content.addView(messageCard("ড্যাশবোর্ডের তথ্য পাওয়া যায়নি।"))
        }
    }

    private fun renderDashboard(data: ResellerDashboard) {
        val cards = listOf(
            "মোট রিসেলার" to data.totalResellers,
            "সক্রিয় রিসেলার" to data.activeResellers,
            "অনুমোদনের অপেক্ষায়" to data.pendingResellers,
            "প্রকাশিত পণ্য" to data.publishedProducts,
            "পণ্য বরাদ্দ" to data.eligibleAssignments,
            "জমা পড়া অর্ডার" to data.submittedOrders
        )
        cards.chunked(2).forEach { pair ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
            }
            pair.forEach { (title, count) ->
                row.addView(metricCard(title, count), LinearLayout.LayoutParams(0, -1, 1f).apply {
                    marginEnd = dp(8)
                    bottomMargin = dp(10)
                })
            }
            if (pair.size == 1) {
                row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            }
            content.addView(row)
        }

        content.addView(TextView(context).apply {
            text = "নীতি কনফিগারেশন"
            textSize = 16f
            setTextColor(palette.textPrimary)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(10), 0, dp(8))
        })
        val policySummary = buildString {
            append("Pricing")
            append("  ·  ")
            append(configured(data.pricingConfigured))
            append("\nDelivery")
            append("  ·  ")
            append(configured(data.deliveryConfigured))
            append("\nPayout eligibility")
            append("  ·  ")
            append(configured(data.payoutConfigured))
        }
        content.addView(messageCard(policySummary))
    }

    private fun metricCard(title: String, count: Int) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(12), dp(14))
        background = rounded(palette.surface, AdminDesignTokens.Layout.cardRadiusDp).apply {
            setStroke(dp(1), palette.border)
        }
        elevation = dp(1).toFloat()
        addView(TextView(context).apply {
            text = title
            textSize = 12f
            setTextColor(palette.textSecondary)
            minHeight = dp(34)
            gravity = Gravity.CENTER_VERTICAL
        })
        addView(TextView(context).apply {
            text = count.toString()
            textSize = 26f
            setTextColor(palette.reseller)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(5), 0, 0)
        })
    }

    private fun configured(value: Boolean) =
        if (value) "Configured" else "Not configured · fail-closed"

    private fun messageCard(value: String) = TextView(context).apply {
        text = value
        textSize = 13f
        setTextColor(palette.textSecondary)
        setLineSpacing(dp(3).toFloat(), 1f)
        setPadding(dp(16), dp(15), dp(16), dp(15))
        background = rounded(palette.surface, AdminDesignTokens.Layout.cardRadiusDp).apply {
            setStroke(dp(1), palette.border)
        }
    }

    private fun rounded(color: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
