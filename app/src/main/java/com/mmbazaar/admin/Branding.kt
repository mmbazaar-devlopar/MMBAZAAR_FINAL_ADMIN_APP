package com.mmbazaar.admin

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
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
    brandNameShadowRadiusDp: Int = 2
) {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, brandDp(2), 0, brandDp(4))
    }
    row.addView(ImageView(this).apply {
        setImageResource(R.drawable.mm_bazaar_gold_logo)
        scaleType = ImageView.ScaleType.CENTER_CROP
        contentDescription = "MM BAZAAR golden shopping bag logo"
        elevation = brandDp(7).toFloat()
        translationZ = brandDp(2).toFloat()
    }, LinearLayout.LayoutParams(brandDp(58), brandDp(58)))
    val brand = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(brandDp(11), 0, 0, 0)
        addView(TextView(this@addMmBazaarBrandHeader).apply {
            text = "MM BAZAAR"
            textSize = brandNameSize
            setTextColor(brandNameColor ?: if (dark) Color.WHITE else Color.rgb(15, 23, 42))
            typeface = if (brandNameHeavy) Typeface.create("sans-serif-black", Typeface.NORMAL)
                else Typeface.DEFAULT_BOLD
            setShadowLayer(
                brandDp(brandNameShadowRadiusDp).toFloat(),
                brandDp(1).toFloat(),
                brandDp(3).toFloat(),
                Color.rgb(104, 76, 31)
            )
        })
        addView(TextView(this@addMmBazaarBrandHeader).apply {
            text = "ADMINISTRATION"
            textSize = 9f
            letterSpacing = 0.12f
            setTextColor(if (dark) Color.rgb(190, 205, 220) else Color.rgb(100, 116, 139))
        })
    }
    row.addView(brand)
    parent.addView(row)
}

private fun Activity.brandDp(value: Int): Int = (value * resources.displayMetrics.density).toInt()