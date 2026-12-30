package com.mmbazaar.admin.core.design

import android.graphics.Color

/**
 * Canonical, business-neutral visual tokens for the MM BAZAAR Admin app.
 *
 * Sector colors describe workspace identity only. Semantic colors describe state.
 * Keep these roles separate so a sector accent is never mistaken for success,
 * warning, failure, or payment status.
 */
internal object AdminDesignTokens {
    internal data class Palette(
        val canvas: Int,
        val surface: Int,
        val raised: Int,
        val overlay: Int,
        val border: Int,
        val borderStrong: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val textTertiary: Int,
        val brandGold: Int,
        val own: Int,
        val supplier: Int,
        val reseller: Int
    )

    val dark = Palette(
        canvas = tokenColor("#0A1220"),
        surface = tokenColor("#101B2B"),
        raised = tokenColor("#17263A"),
        overlay = tokenColor("#203149"),
        border = tokenColor("#293A50"),
        borderStrong = tokenColor("#496078"),
        textPrimary = tokenColor("#F4F7FB"),
        textSecondary = tokenColor("#B7C3D2"),
        textTertiary = tokenColor("#8797AA"),
        brandGold = tokenColor("#E7B95C"),
        own = tokenColor("#39C6B0"),
        supplier = tokenColor("#6AA8FF"),
        reseller = tokenColor("#B49AFF")
    )

    val light = Palette(
        canvas = tokenColor("#F3F6FA"),
        surface = tokenColor("#FFFFFF"),
        raised = tokenColor("#FFFFFF"),
        overlay = tokenColor("#E8EEF5"),
        border = tokenColor("#D7E0EA"),
        borderStrong = tokenColor("#9AAABD"),
        textPrimary = tokenColor("#142033"),
        textSecondary = tokenColor("#526276"),
        textTertiary = tokenColor("#68798E"),
        brandGold = tokenColor("#8A5A08"),
        own = tokenColor("#087F73"),
        supplier = tokenColor("#245FC2"),
        reseller = tokenColor("#7045B8")
    )

    object Status {
        val success = tokenColor("#36C98F")
        val warning = tokenColor("#F2B95F")
        val error = tokenColor("#F07178")
        val info = tokenColor("#69BDF2")
        val neutral = tokenColor("#A7B4C5")
    }

    object Chart {
        val own = tokenColor("#39C6B0")
        val supplier = tokenColor("#6AA8FF")
        val reseller = tokenColor("#B49AFF")
        val supporting = tokenColor("#E7B95C")
        val neutral = tokenColor("#8797AA")
    }

    object Layout {
        const val gridUnitDp = 4
        const val space1Dp = 4
        const val space2Dp = 8
        const val space3Dp = 12
        const val space4Dp = 16
        const val space5Dp = 20
        const val space6Dp = 24
        const val space7Dp = 32
        const val space8Dp = 40

        const val compactRadiusDp = 8
        const val fieldRadiusDp = 12
        const val cardRadiusDp = 16
        const val heroRadiusDp = 20

        const val touchTargetMinDp = 48
    }

    object Motion {
        const val feedbackMinMs = 120
        const val feedbackMaxMs = 180
        const val transitionMinMs = 180
        const val transitionMaxMs = 260
        const val revealMinMs = 280
        const val revealMaxMs = 360
    }

}

private fun tokenColor(hex: String): Int = Color.parseColor(hex)
