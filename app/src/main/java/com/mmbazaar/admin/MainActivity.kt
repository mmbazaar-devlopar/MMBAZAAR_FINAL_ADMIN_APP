package com.mmbazaar.admin

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Minimal application entry point.
 *
 * Authentication, sector authorization and business destinations are deliberately
 * not simulated here. They must be connected to verified backend contracts before
 * any workspace or business action is exposed.
 */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val authConfigured = (application as AdminApplication).authRuntime != null

        window.statusBarColor = Color.rgb(15, 23, 42)
        window.navigationBarColor = Color.rgb(15, 23, 42)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(246, 248, 251))
            setPadding(dp(24), dp(32), dp(24), dp(24))
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }

        applySystemBarInsets(content)

        content.addView(
            TextView(this).apply {
                text = "MM BAZAAR"
                textSize = 13f
                letterSpacing = 0.16f
                setTextColor(Color.rgb(71, 85, 105))
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            },
            matchWidthWrapHeight()
        )

        content.addView(
            TextView(this).apply {
                text = "Admin"
                textSize = 34f
                setTextColor(Color.rgb(15, 23, 42))
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setPadding(0, dp(8), 0, dp(4))
            },
            matchWidthWrapHeight()
        )

        content.addView(
            TextView(this).apply {
                text = "নিরাপদ ব্যবসা ব্যবস্থাপনার কেন্দ্র"
                textSize = 16f
                setTextColor(Color.rgb(71, 85, 105))
            },
            matchWidthWrapHeight()
        )

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBackground(Color.WHITE, dp(18))
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }

        statusCard.addView(
            TextView(this).apply {
                text = "অ্যাপের ভিত্তি প্রস্তুত"
                textSize = 18f
                setTextColor(Color.rgb(15, 23, 42))
                typeface = Typeface.DEFAULT_BOLD
            },
            matchWidthWrapHeight()
        )

        statusCard.addView(
            TextView(this).apply {
                text = "Authentication, role permissions এবং তিনটি business workspace এখনো সংযুক্ত করা হয়নি। যাচাইকৃত backend contract ও access control যুক্ত হওয়ার আগে কোনো ব্যবসায়িক কাজ বা data access চালু করা হবে না।"
                textSize = 14f
                setTextColor(Color.rgb(71, 85, 105))
                setLineSpacing(dp(4).toFloat(), 1f)
                setPadding(0, dp(10), 0, 0)
            },
            matchWidthWrapHeight()
        )

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(28)
        }
        content.addView(statusCard, cardParams)

        content.addView(
            TextView(this).apply {
                text = "পরবর্তী ধাপ: নিরাপদ sign-in, session lifecycle এবং server-enforced permissions সংযুক্ত করা।"
                textSize = 13f
                setTextColor(Color.rgb(100, 116, 139))
                gravity = Gravity.START
                setPadding(0, dp(20), 0, 0)
            },
            matchWidthWrapHeight()
        )

        setContentView(scroll)
    }

    private fun applySystemBarInsets(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            view.setOnApplyWindowInsetsListener { target, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                target.setPadding(dp(24), bars.top + dp(32), dp(24), bars.bottom + dp(24))
                insets
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

            @Suppress("DEPRECATION")
            view.setOnApplyWindowInsetsListener { target, insets ->
                target.setPadding(
                    dp(24),
                    insets.systemWindowInsetTop + dp(32),
                    dp(24),
                    insets.systemWindowInsetBottom + dp(24)
                )
                insets
            }
        }
    }

    private fun roundedBackground(color: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }

    private fun matchWidthWrapHeight() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
