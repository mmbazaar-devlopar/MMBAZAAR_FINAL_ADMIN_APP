package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens
import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Shared MM BAZAAR brand header.
 *
 * Brand presentation is intentionally restrained: one original logo asset,
 * one wordmark and one neutral descriptor. Decorative logo duplication,
 * metallic gradients and text shadows are avoided so the brand stays clear
 * across compact screens and both themes.
 */
internal fun Activity.addMmBazaarBrandHeader(
    parent: LinearLayout,
    dark: Boolean = false,
    brandNameColor: Int? = null,
    brandNameSize: Float = 17f,
    brandNameHeavy: Boolean = false,
    brandNameShadowRadiusDp: Int = 0,
    stackedBrandName: Boolean = false,
    metallicGoldBrandName: Boolean = false,
    metallicSilverBrandName: Boolean = false
) {
    val palette = if (dark) AdminDesignTokens.dark else AdminDesignTokens.light
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, brandDp(2), 0, brandDp(4))
    }

    val logo = FrameLayout(this)
    logo.addView(ImageView(this).apply {
        setImageResource(R.drawable.mm_bazaar_gold_logo)
        scaleType = ImageView.ScaleType.FIT_CENTER
        contentDescription = "MM BAZAAR logo"
    }, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
    row.addView(logo, LinearLayout.LayoutParams(brandDp(48), brandDp(48)))

    val brand = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(brandDp(10), 0, 0, 0)
    }
    brand.addView(TextView(this).apply {
        text = "MM BAZAAR"
        textSize = brandNameSize
        includeFontPadding = false
        gravity = Gravity.CENTER_VERTICAL
        typeface = if (brandNameHeavy) Typeface.create("sans-serif", Typeface.BOLD)
            else Typeface.DEFAULT_BOLD
        setTextColor(brandNameColor ?: palette.textPrimary)
    })
    brand.addView(TextView(this).apply {
        text = "ADMINISTRATION"
        textSize = 9f
        letterSpacing = 0.08f
        includeFontPadding = false
        setTextColor(palette.textSecondary)
    })
    row.addView(brand)
    parent.addView(row)
}

private fun Activity.brandDp(value: Int): Int =
    (value * resources.displayMetrics.density).toInt()
