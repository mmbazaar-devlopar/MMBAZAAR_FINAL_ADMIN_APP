package com.mmbazaar.admin.feature.resellerbusiness.dashboard.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.content.Context
import android.graphics.Color
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.resellerbusiness.dashboard.domain.ResellerDashboard
import com.mmbazaar.admin.feature.resellerbusiness.dashboard.domain.ResellerDashboardState

class ResellerDashboardView(context: Context, private val reload: () -> Unit) : ScrollView(context) {
    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    init {
        isFillViewport = true
        addView(body)
        body.addView(TextView(context).apply {
            text = "রিসেলার ড্যাশবোর্ড"
            textSize = 22f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        body.addView(TextView(context).apply {
            text = "শুধু Reseller Business-এর অপারেশনাল সারাংশ। কোনো Own বা Supplier financial total এখানে মেশানো হয় না।"
            textSize = 13f
            setTextColor(AdminDesignTokens.light.textSecondary)
            setPadding(0, dp(4), 0, dp(8))
        })
        body.addView(Button(context).apply {
            text = "রিফ্রেশ"; isAllCaps = false
            setOnClickListener { reload() }
        })
        body.addView(content)
    }

    fun render(state: ResellerDashboardState) {
        content.removeAllViews()
        when {
            state.loading -> content.addView(message("ড্যাশবোর্ড লোড হচ্ছে…"))
            state.error != null -> content.addView(message(state.error))
            state.dashboard != null -> renderDashboard(state.dashboard)
            else -> content.addView(message("ড্যাশবোর্ডের তথ্য পাওয়া যায়নি।"))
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
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { (title, count) ->
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    setBackgroundColor(Color.WHITE)
                }
                card.addView(TextView(context).apply {
                    text = title
                    textSize = 13f
                    setTextColor(AdminDesignTokens.light.textSecondary)
                })
                card.addView(TextView(context).apply {
                    text = count.toString()
                    textSize = 25f
                    setTextColor(AdminDesignTokens.light.textPrimary)
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                })
                row.addView(card, LinearLayout.LayoutParams(0, -2, 1f).apply {
                    marginEnd = dp(8)
                    bottomMargin = dp(8)
                })
            }
            content.addView(row)
        }
        content.addView(message(
            "নীতি কনফিগারেশন\n" +
                "Pricing: ${configured(data.pricingConfigured)}\n" +
                "Delivery: ${configured(data.deliveryConfigured)}\n" +
                "Payout eligibility: ${configured(data.payoutConfigured)}"
        ))
    }

    private fun configured(value: Boolean) = if (value) "Configured" else "Not configured · fail-closed"

    private fun message(value: String) = TextView(context).apply {
        text = value
        textSize = 14f
        setTextColor(AdminDesignTokens.light.textSecondary)
        setPadding(dp(12), dp(14), dp(12), dp(14))
        setBackgroundColor(Color.WHITE)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
