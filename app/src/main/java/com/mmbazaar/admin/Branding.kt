package com.mmbazaar.admin

import android.app.Activity
import android.graphics.Color
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Consistent official MM BAZAAR brand header used across every admin workspace. */
internal fun Activity.addMmBazaarBrandHeader(parent: LinearLayout, dark: Boolean = false) {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, brandDp(4), 0, brandDp(12))
    }
    row.addView(ImageView(this).apply {
        setImageResource(R.drawable.ic_mm_bazaar_logo)
        scaleType = ImageView.ScaleType.FIT_CENTER
        contentDescription = "MM BAZAAR logo"
    }, LinearLayout.LayoutParams(brandDp(42), brandDp(42)))
    val brand = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(brandDp(10), 0, 0, 0)
        addView(TextView(this@addMmBazaarBrandHeader).apply {
            text = "MM BAZAAR"
            textSize = 15f
            setTextColor(if (dark) Color.WHITE else Color.rgb(15, 23, 42))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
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
