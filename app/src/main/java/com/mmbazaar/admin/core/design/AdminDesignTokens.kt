package com.mmbazaar.admin.core.design

import android.graphics.Color

/**
 * Central semantic design tokens for the MM BAZAAR Admin application.
 *
 * Screens consume semantic roles instead of inventing local colors. Business
 * identity accents remain separate from status colors and primary actions.
 */
internal object AdminDesignTokens {
    internal data class Palette(
        val canvas: Int,
        val surface: Int,
        val raised: Int,
        val overlay: Int,
        val border: Int,
        val borderStrong: Int,
        val divider: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val textTertiary: Int,
        val textDisabled: Int,
        val brandGold: Int,
        val brandAction: Int,
        val onBrand: Int,
        val focus: Int,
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
        divider = tokenColor("#293A50"),
        textPrimary = tokenColor("#F4F7FB"),
        textSecondary = tokenColor("#B7C3D2"),
        textTertiary = tokenColor("#8797AA"),
        textDisabled = tokenColor("#64748B"),
        brandGold = tokenColor("#E7B95C"),
        brandAction = tokenColor("#E7B95C"),
        onBrand = tokenColor("#1A2230"),
        focus = tokenColor("#F2C66D"),
        own = tokenColor("#39C6B0"),
        supplier = tokenColor("#6AA8FF"),
        reseller = tokenColor("#B49AFF")
    )

    val light = Palette(
        canvas = tokenColor("#F5F6F8"),
        surface = tokenColor("#FFFFFF"),
        raised = tokenColor("#FFFFFF"),
        overlay = tokenColor("#F1F3F6"),
        border = tokenColor("#DCE1E8"),
        borderStrong = tokenColor("#AAB4C2"),
        divider = tokenColor("#E6E9EE"),
        textPrimary = tokenColor("#172235"),
        textSecondary = tokenColor("#536174"),
        textTertiary = tokenColor("#718096"),
        textDisabled = tokenColor("#9AA4B2"),
        brandGold = tokenColor("#B88935"),
        brandAction = tokenColor("#E4B85B"),
        onBrand = tokenColor("#2A2112"),
        focus = tokenColor("#A87520"),
        own = tokenColor("#087F73"),
        supplier = tokenColor("#245FC2"),
        reseller = tokenColor("#7045B8")
    )

    object Status {
        val success = tokenColor("#26865F")
        val warning = tokenColor("#B7791F")
        val error = tokenColor("#C2414B")
        val info = tokenColor("#2875B7")
        val neutral = tokenColor("#64748B")
    }

    object Chart {
        val own = tokenColor("#087F73")
        val supplier = tokenColor("#245FC2")
        val reseller = tokenColor("#7045B8")
        val supporting = tokenColor("#B88935")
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
        const val space9Dp = 48
        const val space10Dp = 64

        const val compactRadiusDp = 8
        const val fieldRadiusDp = 12
        const val cardRadiusDp = 16
        const val heroRadiusDp = 20

        const val touchTargetMinDp = 48
        const val iconSmallDp = 16
        const val iconMediumDp = 20
        const val iconDefaultDp = 24
        const val iconLargeDp = 32
    }

    object Motion {
        const val feedbackMinMs = 100
        const val feedbackMaxMs = 150
        const val componentMinMs = 150
        const val componentMaxMs = 250
        const val transitionMinMs = 200
        const val transitionMaxMs = 350
        const val dialogMinMs = 180
        const val dialogMaxMs = 250
    }

    /** Shared typography scale; values are SP and remain subject to system font scaling. */
    object Typography {
        const val displaySp = 32
        const val headlineSp = 24
        const val titleLargeSp = 20
        const val titleMediumSp = 16
        const val titleSmallSp = 14
        const val bodyLargeSp = 16
        const val bodyMediumSp = 14
        const val bodySmallSp = 12
        const val labelLargeSp = 14
        const val labelMediumSp = 12
        const val labelSmallSp = 11
        const val captionSp = 11
        const val numericKpiSp = 28
        const val numericDataSp = 16
    }

    /** Common component and shell dimensions in DP. */
    object Size {
        const val controlHeightDp = 48
        const val inputHeightDp = 52
        const val appBarHeightDp = 64
        const val drawerWidthCompactDp = 304
        const val contentMaxWidthDp = 1200
        const val pageGutterCompactDp = 16
        const val pageGutterMediumDp = 24
        const val pageGutterExpandedDp = 32
    }

    object Shape {
        const val noneDp = 0
        const val extraSmallDp = 4
        const val smallDp = 8
        const val mediumDp = 12
        const val largeDp = 16
        const val extraLargeDp = 20
        const val pillDp = 999
    }

    object Border {
        const val hairlineDp = 1
        const val emphasisDp = 2
    }

    /** Semantic elevation levels map to platform elevation/tonal treatment in shell components. */
    object Elevation {
        const val level0Dp = 0
        const val level1Dp = 1
        const val level2Dp = 3
        const val level3Dp = 6
        const val level4Dp = 8
        const val level5Dp = 12
    }

    object Opacity {
        const val disabled = 0.38f
        const val subtle = 0.08f
        const val selected = 0.12f
        const val scrim = 0.56f
    }

    /** Logical layer order, not a replacement for Android window/security boundaries. */
    object Layer {
        const val base = 0
        const val sticky = 10
        const val menu = 20
        const val scrim = 30
        const val modal = 40
        const val toast = 50
    }

    object Responsive {
        const val compactMaxWidthDp = 599
        const val mediumMinWidthDp = 600
        const val mediumMaxWidthDp = 839
        const val expandedMinWidthDp = 840
    }

    object Density {
        const val comfortable = 0
        const val compact = 1
        const val minimumInteractiveTargetDp = 48
    }

}

private fun tokenColor(hex: String): Int = Color.parseColor(hex)
