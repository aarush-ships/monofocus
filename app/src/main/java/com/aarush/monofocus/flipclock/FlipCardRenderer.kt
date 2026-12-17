package com.aarush.monofocus.flipclock

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import java.util.Random

/**
 * High-precision 3D Canvas renderer for split-flap cards with perspective,
 * dynamic cast/self shadows, procedural matte grain, and rim lighting.
 */
class FlipCardRenderer(
    private val config: FlipCardConfig = FlipCardConfig(),
    private val geometry: FlipCardGeometry = FlipCardGeometry(config)
) {
    private val solidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val topGradientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val bottomGradientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.BLACK
    }
    private val shadowEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
        color = Color.BLACK
        alpha = 35
    }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
        isFakeBoldText = false
    }
    private val amPmPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val noisePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isDither = true
        isFilterBitmap = true
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        isDither = true
    }
    private val highlightCutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = Color.parseColor("#30FFFFFF")
    }
    private val shadowCutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = Color.parseColor("#38000000")
    }
    private val sideStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
    }

    private var topSideStrokeShader: Shader? = null
    private var bottomSideStrokeShader: Shader? = null

    private val camera = Camera()
    private val matrix = Matrix()
    private val edgeStrokePath = Path()
    private val textBounds = Rect()

    private var cachedTextOffset = 0f
    private var cachedNumberVisualTop = 0f
    private var cachedAmPmSize = 0f
    private var cachedAmBoundsTop = 0f
    private var cachedPmBoundsTop = 0f

    private var cachedCurrentValue: String? = null
    private var cachedCurrentInkCenterX = 0f
    private var cachedNextValue: String? = null
    private var cachedNextInkCenterX = 0f

    private var colors = CardColors.dark()
    private var lastShaderWidth = 0f
    private var lastShaderHeight = 0f

    init {
        noisePaint.shader = createNoiseShader(intensity = 20, noiseColor = colors.noiseColor)
    }

    fun setDimensions(width: Float, height: Float, density: Float = 1f) {
        geometry.updateDimensions(width, height, density)
        camera.setLocation(0f, 0f, config.cameraLocationZ * density)

        val h = geometry.height
        val w = geometry.width
        textPaint.textSize = h * config.textSizeRatio
        val textWidth = textPaint.measureText("00")
        if (textWidth > w * 0.9f) textPaint.textSize *= (w * 0.9f / textWidth)

        textPaint.getTextBounds("0", 0, 1, textBounds)
        cachedTextOffset = -(textBounds.top + textBounds.bottom) / 2f + h * config.textVerticalOffsetRatio
        cachedNumberVisualTop = textBounds.top.toFloat()

        cachedAmPmSize = textPaint.textSize * config.amPmSizeRatio
        amPmPaint.textSize = cachedAmPmSize
        amPmPaint.getTextBounds("AM", 0, 2, textBounds)
        cachedAmBoundsTop = textBounds.top.toFloat()
        amPmPaint.getTextBounds("PM", 0, 2, textBounds)
        cachedPmBoundsTop = textBounds.top.toFloat()

        if (lastShaderWidth != w || lastShaderHeight != h) {
            refreshGradients()
            lastShaderWidth = w
            lastShaderHeight = h
        }

        cachedCurrentValue = null
        cachedNextValue = null
    }

    fun setColors(palette: CardColors) {
        val oldNoiseColor = colors.noiseColor
        colors = palette.copy()

        textPaint.color = colors.textColor
        textPaint.alpha = 242
        solidPaint.color = colors.cardColor
        shadowPaint.color = colors.shadowColor
        shadowEdgePaint.color = colors.shadowEdgeColor
        shadowEdgePaint.alpha = if (colors.isDarkTheme) config.darkThemeShadowAlpha else config.lightThemeShadowAlpha

        highlightCutPaint.color = colors.cutHighlightColor
        shadowCutPaint.color = colors.cutShadowColor
        sideStrokePaint.color = colors.rimHighlightColor

        if (colors.noiseColor != oldNoiseColor) {
            noisePaint.shader = createNoiseShader(intensity = 20, noiseColor = colors.noiseColor)
        }
        borderPaint.shader = null
        refreshGradients()
    }

    fun setTypeface(typeface: Typeface?) {
        typeface?.let {
            textPaint.typeface = it
            cachedCurrentValue = null
            cachedNextValue = null
        }
    }

    fun draw(canvas: Canvas, state: FlipCardState) {
        if (state.isAtRest) {
            drawHalf(canvas, geometry.topRect, state.currentValue, isTop = true, solidPaint, state.amPmText)
            drawHalf(canvas, geometry.bottomRect, state.currentValue, isTop = false, solidPaint, null)
        } else {
            drawRevealedLayers(canvas, state)
            drawRotatingFlap(canvas, state)
        }
    }

    private fun drawRevealedLayers(canvas: Canvas, state: FlipCardState) {
        val topPaint = if (colors.isDarkTheme) topGradientPaint else solidPaint
        drawHalf(canvas, geometry.topRect, state.topLayerValue, isTop = true, topPaint, state.amPmText)
        applyShadowOverlay(canvas, geometry.topRect, state.topRevealedShadowIntensity, config.topHalfMaxShadow)

        val bottomPaint = if (colors.isDarkTheme) bottomGradientPaint else solidPaint
        drawHalf(canvas, geometry.bottomRect, state.bottomLayerValue, isTop = false, bottomPaint, null)
        applyShadowOverlay(canvas, geometry.bottomRect, state.bottomRevealedShadowIntensity, config.bottomHalfMaxShadow)
    }

    private fun drawRotatingFlap(canvas: Canvas, state: FlipCardState) {
        val rect = if (state.isFlapTop) geometry.topRect else geometry.bottomRect
        val value = state.flapValue
        val rotationDegrees = state.flapRotationDegrees

        canvas.save()
        camera.save()
        camera.rotateX(rotationDegrees)
        camera.getMatrix(matrix)
        matrix.preTranslate(-geometry.centerX, -geometry.centerY)
        matrix.postTranslate(geometry.centerX, geometry.centerY)
        canvas.concat(matrix)

        drawFlapCastShadow(canvas, rect)

        val flapPaint = if (colors.isDarkTheme) {
            if (state.isFlapTop) topGradientPaint else bottomGradientPaint
        } else {
            solidPaint
        }
        drawHalf(canvas, rect, value, state.isFlapTop, flapPaint, if (state.isFlapTop) state.amPmText else null)

        applyShadowOverlay(
            canvas,
            rect,
            state.flapShadowIntensity,
            if (colors.isDarkTheme) config.darkThemeMaxFlapShadow else config.lightThemeMaxFlapShadow
        )

        camera.restore()
        canvas.restore()
    }

    private fun drawFlapCastShadow(canvas: Canvas, rect: RectF) {
        canvas.save()
        canvas.translate(0f, geometry.proportionalRotationTranslate)
        canvas.clipRect(rect)
        shadowPaint.alpha = if (colors.isDarkTheme) config.darkThemeShadowAlpha else config.lightThemeShadowAlpha
        canvas.drawPath(geometry.fullCardPath, shadowPaint)
        canvas.restore()
    }

    private fun drawHalf(canvas: Canvas, rect: RectF, text: String, isTop: Boolean, paint: Paint, amPm: String?) {
        canvas.save()
        val margin = 5f
        if (isTop) {
            canvas.clipRect(-margin, -margin, geometry.width + margin, rect.bottom)
        } else {
            canvas.clipRect(-margin, rect.top, geometry.width + margin, geometry.height + margin)
        }

        canvas.drawPath(geometry.fullCardPath, paint)
        drawRealisticDetails(canvas, rect, isTop)

        if (isTop) {
            canvas.drawLine(
                rect.left,
                rect.bottom - geometry.proportionalStrokeWidth,
                rect.right,
                rect.bottom - geometry.proportionalStrokeWidth,
                shadowEdgePaint
            )
        }

        drawCenteredText(canvas, text)
        if (isTop && amPm != null) {
            drawAmPm(canvas, amPm)
        }
        canvas.restore()
    }

    private fun drawRealisticDetails(canvas: Canvas, rect: RectF, isTop: Boolean) {
        noisePaint.alpha = if (colors.isDarkTheme) 60 else 40
        canvas.drawPath(geometry.fullCardPath, noisePaint)

        val height = geometry.height
        if (borderPaint.shader == null || lastShaderHeight != height) {
            borderPaint.shader = LinearGradient(
                0f, 0f, 0f, height,
                intArrayOf(colors.rimHighlightColor, Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(geometry.fullCardPath, borderPaint)

        if (isTop) {
            sideStrokePaint.shader = topSideStrokeShader
            geometry.buildTopLeftEdgePath(edgeStrokePath)
            canvas.drawPath(edgeStrokePath, sideStrokePaint)
            geometry.buildTopRightEdgePath(edgeStrokePath)
            canvas.drawPath(edgeStrokePath, sideStrokePaint)
        } else {
            val y = rect.top + 1f
            canvas.drawLine(rect.left, y, rect.right, y, highlightCutPaint)
            sideStrokePaint.shader = bottomSideStrokeShader
            geometry.buildBottomLeftEdgePath(edgeStrokePath)
            canvas.drawPath(edgeStrokePath, sideStrokePaint)
            geometry.buildBottomRightEdgePath(edgeStrokePath)
            canvas.drawPath(edgeStrokePath, sideStrokePaint)
        }
    }

    private fun createNoiseShader(intensity: Int, noiseColor: Int): BitmapShader {
        val width = 64
        val height = 64
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        val random = Random(42L)
        val r = Color.red(noiseColor)
        val g = Color.green(noiseColor)
        val b = Color.blue(noiseColor)

        for (i in pixels.indices) {
            val alpha = random.nextInt(intensity + 1)
            pixels[i] = Color.argb(alpha, r, g, b)
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    private fun drawCenteredText(canvas: Canvas, text: String) {
        val inkCenterX = getInkCenterX(text)
        val drawX = geometry.centerX - inkCenterX
        val drawY = geometry.centerY + cachedTextOffset
        canvas.drawText(text, drawX, drawY, textPaint)
    }

    private fun getInkCenterX(text: String): Float {
        if (text == cachedCurrentValue) return cachedCurrentInkCenterX
        if (text == cachedNextValue) return cachedNextInkCenterX

        textPaint.getTextBounds(text, 0, text.length, textBounds)
        val center = (textBounds.left + textBounds.right) / 2f
        if (cachedCurrentValue == null) {
            cachedCurrentValue = text
            cachedCurrentInkCenterX = center
        } else {
            cachedNextValue = text
            cachedNextInkCenterX = center
        }
        return center
    }

    private fun drawAmPm(canvas: Canvas, amPm: String) {
        amPmPaint.set(textPaint)
        amPmPaint.textSize = cachedAmPmSize
        amPmPaint.alpha = 230
        amPmPaint.textAlign = Paint.Align.LEFT

        val hPadding = geometry.width * config.amPmHorizontalPaddingRatio
        val mainBaselineY = geometry.centerY + cachedTextOffset
        val numberVisualTopY = mainBaselineY + cachedNumberVisualTop
        val amVisualTopOffset = if (amPm == "AM") cachedAmBoundsTop else cachedPmBoundsTop
        val amPmBaseline = numberVisualTopY - amVisualTopOffset
        val amPmShiftPx = geometry.height * config.amPmVerticalShiftRatio

        canvas.drawText(amPm, hPadding, amPmBaseline + amPmShiftPx, amPmPaint)
    }

    private fun applyShadowOverlay(canvas: Canvas, rect: RectF, intensity: Float, maxAlpha: Int) {
        if (intensity <= 0f) return
        canvas.save()
        canvas.clipRect(rect)
        shadowPaint.alpha = (intensity * maxAlpha).toInt().coerceIn(0, 255)
        canvas.drawPath(geometry.fullCardPath, shadowPaint)
        canvas.restore()
    }

    private fun refreshGradients() {
        val h = geometry.height
        if (h <= 0f) return

        if (colors.isDarkTheme) {
            val base = colors.cardColor
            val topColors = intArrayOf(
                scaleColor(base, config.darkTopLightenFactor),
                base,
                scaleColor(base, config.darkTopDarkenFactor)
            )
            val bottomColors = intArrayOf(
                scaleColor(base, config.darkBottomDarkenFactor),
                base,
                scaleColor(base, config.darkBottomLightenFactor)
            )
            topGradientPaint.shader = LinearGradient(
                0f, 0f, 0f, h / 2f, topColors, floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
            bottomGradientPaint.shader = LinearGradient(
                0f, h / 2f, 0f, h, bottomColors, floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
        } else {
            val solid = intArrayOf(colors.cardColor, colors.cardColor, colors.cardColor)
            topGradientPaint.shader = LinearGradient(
                0f, 0f, 0f, h / 2f, solid, floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
            bottomGradientPaint.shader = LinearGradient(
                0f, h / 2f, 0f, h, solid, floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
        }

        val rimColor = colors.rimHighlightColor
        topSideStrokeShader = LinearGradient(
            0f, geometry.topRect.bottom, 0f, geometry.topRect.top,
            intArrayOf(rimColor, Color.TRANSPARENT), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        bottomSideStrokeShader = LinearGradient(
            0f, geometry.bottomRect.top, 0f, geometry.bottomRect.bottom,
            intArrayOf(rimColor, Color.TRANSPARENT), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
    }

    private fun scaleColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }
}
