package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Fail-closed Own Orders screen; unclassified cross-sector rows are never exposed. */
class OwnOrdersView(
    context: android.content.Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun onReload()
        fun onSearch(query: String)
        fun onStatusFilter(status: String)
    }

    private val message = TextView(context)

    init {
        isFillViewport = true
        setBackgroundColor(Color.rgb(246, 248, 251))
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(24))
        }
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label("নিজস্ব অর্ডারসমূহ", 26f, INK, true))
        message.setPadding(dp(14), dp(14), dp(14), dp(14))
        message.background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), Color.rgb(226, 232, 240))
        }
        content.addView(message)
        content.addView(android.widget.Button(context).apply {
            text = "রিফ্রেশ"
            isAllCaps = false
            setOnClickListener { actions.onReload() }
        })
        addView(content)
    }

    fun render(state: OwnOrdersState) {
        message.text = state.error ?: "Own Business-এর জন্য যাচাইকৃত আলাদা অর্ডার ডেটা পাওয়া যায়নি।"
        message.setTextColor(Color.rgb(71, 85, 105))
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val INK = Color.rgb(15, 23, 42)
        val MUTED = Color.rgb(71, 85, 105)
    }
}
