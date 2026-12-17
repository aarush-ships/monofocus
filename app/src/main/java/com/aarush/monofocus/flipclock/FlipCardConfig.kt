package com.aarush.monofocus.flipclock

import android.graphics.Color
import android.graphics.Typeface

/**
 * Immutable styling constants for the Braun-inspired split-flap card renderer.
 * Adapted from OpenFlip (GPL-3.0) for MonoFocus's monochromatic Apple HIG design.
 */
data class FlipCardConfig(
    var cardWidth: Float = 0f,
    val cornerRadiusRatio: Float = 0.12f,
    val splitGapRatio: Float = 0.012f,
    val textSizeRatio: Float = 0.86f,
    val amPmSizeRatio: Float = 0.11f,
    val amPmHorizontalPaddingRatio: Float = 0.06f,
    val amPmVerticalShiftRatio: Float = 0.03f,
    val textVerticalOffsetRatio: Float = 0.005f,

    val squirclePushFactor: Float = 0.82f,
    val cameraLocationZ: Float = -8f,
    val rotationTranslateRatio: Float = 0.012f,

    val darkThemeShadowAlpha: Int = 60,
    val lightThemeShadowAlpha: Int = 30,
    val darkThemeMaxFlapShadow: Int = 200,
    val lightThemeMaxFlapShadow: Int = 100,
    val topHalfMaxShadow: Int = 200,
    val bottomHalfMaxShadow: Int = 150,

    val darkTopLightenFactor: Float = 1.15f,
    val darkTopDarkenFactor: Float = 0.96f,
    val darkBottomDarkenFactor: Float = 0.90f,
    val darkBottomLightenFactor: Float = 1.1f,

    val restThresholdDegrees: Float = 0.5f
)

/**
 * Runtime color palette for a flip card.
 */
data class CardColors(
    var textColor: Int = Color.parseColor("#FFE6E6E6"),
    var cardColor: Int = Color.parseColor("#FF1C1C1E"),
    var shadowColor: Int = Color.BLACK,
    var shadowEdgeColor: Int = Color.BLACK,
    var rimHighlightColor: Int = Color.parseColor("#373737"),
    var cutHighlightColor: Int = Color.parseColor("#18FFFFFF"),
    var cutShadowColor: Int = Color.parseColor("#38000000"),
    var noiseColor: Int = Color.parseColor("#15FFFFFF")
) {
    val isDarkTheme: Boolean
        get() = (Color.red(cardColor) + Color.green(cardColor) + Color.blue(cardColor)) / 3 < 128

    companion object {
        fun dark(): CardColors = CardColors(
            textColor = Color.parseColor("#FFF5F5F7"),
            cardColor = Color.parseColor("#FF1C1C1E"),
            shadowColor = Color.BLACK,
            shadowEdgeColor = Color.BLACK,
            rimHighlightColor = Color.parseColor("#38383A"),
            cutHighlightColor = Color.parseColor("#18FFFFFF"),
            cutShadowColor = Color.parseColor("#38000000"),
            noiseColor = Color.parseColor("#15FFFFFF")
        )

        fun light(): CardColors = CardColors(
            textColor = Color.parseColor("#FF1D1D1F"),
            cardColor = Color.parseColor("#FFEBEBF0"),
            shadowColor = Color.parseColor("#FF888888"),
            shadowEdgeColor = Color.parseColor("#FFAAAAAA"),
            rimHighlightColor = Color.parseColor("#FFD1D1D6"),
            cutHighlightColor = Color.parseColor("#18000000"),
            cutShadowColor = Color.parseColor("#FFD4D5D0"),
            noiseColor = Color.parseColor("#10000000")
        )
    }
}

data class CardTextStyle(
    var typeface: Typeface? = null
)
