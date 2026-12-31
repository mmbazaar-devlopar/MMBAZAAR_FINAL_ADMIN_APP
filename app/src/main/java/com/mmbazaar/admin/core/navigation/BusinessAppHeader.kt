package com.mmbazaar.admin.core.navigation

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens

/**
 * Shared visual header for business apps.
 * It owns presentation only; each Activity supplies its own app identity and drawer action.
 */
internal object BusinessAppHeader {
    fun create(
        activity: Activity,
        appIdentity: String,
        pageTitle: String,
        accentColor: Int,
        onBrandClick: (() -> Unit)? = null,
        onMenuClick: () -> Unit
    ): View {
        val palette = AdminDesignTokens.light
        return LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(activity, 16), dp(activity, 8), dp(activity, 16), dp(activity, 8))
            setBackgroundColor(palette.surface)
            minimumHeight = dp(activity, AdminDesignTokens.Size.appBarHeightDp)

            val titles = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                if (onBrandClick != null) {
                    isClickable = true
                    isFocusable = true
                    contentDescription = "Open MM BAZAAR official channels"
                    setOnClickListener { onBrandClick.invoke() }
                }
            }
            titles.addView(TextView(activity).apply {
                text = "MM BAZAAR  /  $appIdentity"
                textSize = AdminDesignTokens.Typography.labelSmallSp.toFloat()
                setTextColor(accentColor)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                maxLines = 1
            })
            titles.addView(TextView(activity).apply {
                text = pageTitle
                textSize = AdminDesignTokens.Typography.titleMediumSp.toFloat()
                setTextColor(palette.textPrimary)
                typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                maxLines = 2
                setPadding(0, dp(activity, 3), 0, 0)
            })
            addView(titles, LinearLayout.LayoutParams(0, -2, 1f))

            val menu = LinearLayout(activity).apply {
                gravity = Gravity.CENTER
                minimumWidth = dp(activity, AdminDesignTokens.Layout.touchTargetMinDp)
                minimumHeight = dp(activity, AdminDesignTokens.Layout.touchTargetMinDp)
                isClickable = true
                isFocusable = true
                contentDescription = "$appIdentity navigation menu"
                setBackground(roundedBackground(palette.surface, dp(activity, 13), palette.border, dp(activity, 1)))
                addView(HamburgerGlyph(activity, palette.textPrimary),
                    LinearLayout.LayoutParams(dp(activity, 24), dp(activity, 24)))
                setOnClickListener { onMenuClick() }
            }
            addView(menu, LinearLayout.LayoutParams(
                dp(activity, AdminDesignTokens.Layout.touchTargetMinDp),
                dp(activity, AdminDesignTokens.Layout.touchTargetMinDp)
            ).apply { marginStart = dp(activity, 8) })
        }
    }

    private fun dp(activity: Activity, value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt()

    private fun roundedBackground(color: Int, radius: Int, stroke: Int, strokeWidth: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            setStroke(strokeWidth, stroke)
        }
}

private class HamburgerGlyph(activity: Activity, color: Int) : View(activity) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        strokeWidth = activity.resources.displayMetrics.density * 2f
        strokeCap = Paint.Cap.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val left = width * 0.18f
        val right = width * 0.82f
        val center = height / 2f
        val gap = height * 0.24f
        canvas.drawLine(left, center - gap, right, center - gap, paint)
        canvas.drawLine(left, center, right, center, paint)
        canvas.drawLine(left, center + gap, right, center + gap, paint)
    }
}
