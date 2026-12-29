package com.mmbazaar.admin

import android.app.Activity
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Shared official gold MM BAZAAR brand header. */
internal fun Activity.addMmBazaarBrandHeader(
    parent: LinearLayout,
    dark: Boolean = false,
    brandNameColor: Int? = null,
    brandNameSize: Float = 17f,
    brandNameHeavy: Boolean = false,
    brandNameShadowRadiusDp: Int = 2,
    stackedBrandName: Boolean = false,
    metallicGoldBrandName: Boolean = false,
    metallicSilverBrandName: Boolean = false
) {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, brandDp(2), 0, brandDp(4))
    }

    // Three tightly layered copies reinforce the original logo silhouette without
    // changing the supplied brand artwork or its proportions.
    val logo = FrameLayout(this).apply {
        elevation = brandDp(9).toFloat()
        translationZ = brandDp(3).toFloat()
    }
    listOf(-0.45f, 0f, 0.45f).forEach { offset ->
        logo.addView(ImageView(this).apply {
            setImageResource(R.drawable.mm_bazaar_gold_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = if (offset == 0f) "MM BAZAAR golden shopping bag logo" else null
            translationX = brandDp(1) * offset
            translationY = brandDp(1) * offset
        }, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
    }
    row.addView(logo, LinearLayout.LayoutParams(brandDp(58), brandDp(58)))

    val brand = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(brandDp(11), 0, 0, 0)
    }
    val heavyFace = if (brandNameHeavy) Typeface.create("sans-serif-black", Typeface.NORMAL)
        else Typeface.DEFAULT_BOLD
    fun styledName(textValue: String, size: Float): TextView = TextView(this).apply {
        text = textValue
        textSize = size
        includeFontPadding = false
        gravity = Gravity.CENTER
        typeface = heavyFace
        setTextColor(brandNameColor ?: if (dark) Color.WHITE else Color.rgb(15, 23, 42))
        setShadowLayer(
            brandDp(brandNameShadowRadiusDp).toFloat(),
            brandDp(1).toFloat(),
            brandDp(3).toFloat(),
            when {
                metallicSilverBrandName -> Color.rgb(24, 32, 45)
                metallicGoldBrandName -> Color.rgb(91, 55, 8)
                else -> Color.rgb(104, 76, 31)
            }
        )
        if (metallicGoldBrandName || metallicSilverBrandName) {
            post {
                if (width > 0) {
                    // Higher-contrast steel/chrome finish keeps the wordmark
                    // readable on the pale cream login card.
                    val silverStops = intArrayOf(
                        Color.rgb(76, 88, 105),
                        Color.rgb(224, 230, 238),
                        Color.rgb(150, 163, 180),
                        Color.rgb(58, 69, 86),
                        Color.rgb(190, 200, 214)
                    )
                    val goldStops = intArrayOf(
                        Color.rgb(255, 246, 190),
                        Color.rgb(226, 177, 50),
                        Color.rgb(255, 224, 112),
                        Color.rgb(164, 104, 18)
                    )
                    paint.shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        if (metallicSilverBrandName) silverStops else goldStops,
                        if (metallicSilverBrandName) floatArrayOf(0f, 0.22f, 0.48f, 0.72f, 1f)
                        else floatArrayOf(0f, 0.28f, 0.58f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    invalidate()
                }
            }
        }
    }

    if (stackedBrandName) {
        brand.addView(styledName("MM", brandNameSize * 0.68f))
        brand.addView(styledName("BAZAAR", brandNameSize))
    } else {
        brand.addView(styledName("MM BAZAAR", brandNameSize))
    }
    brand.addView(TextView(this).apply {
        text = "ADMINISTRATION"
        textSize = 9f
        letterSpacing = 0.12f
        setTextColor(if (dark) Color.rgb(190, 205, 220) else Color.rgb(100, 116, 139))
    })
    row.addView(brand)
    parent.addView(row)
}

private fun Activity.brandDp(value: Int): Int = (value * resources.displayMetrics.density).toInt()