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
        surface = color("#101B2B"),
        raised = color("#17263A"),
        overlay = color("#203149"),
        border = color("#293A50"),
        borderStrong = color("#496078"),
        textPrimary = color("#F4F7FB"),
        textSecondary = color("#B7C3D2"),
        textTertiary = color("#8797AA"),
        brandGold = color("#E7B95C"),
        own = color("#39C6B0"),
        supplier = color("#6AA8FF"),
        reseller = color("#B49AFF")
    )

    val light = Palette(
        canvas = color("#F3F6FA"),
        surface = color("#FFFFFF"),
        raised = color("#FFFFFF"),
        overlay = color("#E8EEF5"),
        border = color("#D7E0EA"),
        borderStrong = color("#9AAABD"),
        textPrimary = color("#142033"),
        textSecondary = color("#526276"),
        textTertiary = color("#68798E"),
        brandGold = color("#8A5A08"),
        own = color("#087F73"),
        supplier = color("#245FC2"),
        reseller = color("#7045B8")
    )

    object Status {
        val success = color("#36C98F")
        val warning = color("#F2B95F")
        val error = color("#F07178")
        val info = color("#69BDF2")
        val neutral = color("#A7B4C5")
    }

    object Chart {
        val own = color("#39C6B0")
        val supplier = color("#6AA8FF")
        val reseller = color("#B49AFF")
        val supporting = color("#E7B95C")
        val neutral = color("#8797AA")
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
