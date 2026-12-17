package com.aarush.monofocus.flipclock

import android.graphics.Path
import android.graphics.RectF

/**
 * Geometric calculations for a split-flap card using continuous-curvature squircle paths.
 */
class FlipCardGeometry(private val config: FlipCardConfig = FlipCardConfig()) {

    var width: Float = 0f; private set
    var height: Float = 0f; private set
    var centerX: Float = 0f; private set
    var centerY: Float = 0f; private set
    var cornerRadius: Float = 0f; private set
    var splitGap: Float = 0f; private set
    var density: Float = 1f; private set

    val cardRect = RectF()
    val topRect = RectF()
    val bottomRect = RectF()

    val fullCardPath = Path()
    val topClipPath = Path()
    val bottomClipPath = Path()

    private val tempPath = Path()

    var proportionalStrokeWidth: Float = 0f; private set
    var proportionalRotationTranslate: Float = 0f; private set

    fun updateDimensions(w: Float, h: Float, displayDensity: Float = 1f) {
        if (w <= 0f || h <= 0f) return

        width = w
        height = h
        centerX = w / 2f
        centerY = h / 2f
        density = displayDensity

        val maxRadius = kotlin.math.min(w, h) / 2f
        cornerRadius = (w * config.cornerRadiusRatio).coerceAtMost(maxRadius * 0.95f)
        splitGap = h * config.splitGapRatio

        cardRect.set(0f, 0f, w, h)
        topRect.set(0f, 0f, w, h / 2f - splitGap / 2f)
        bottomRect.set(0f, h / 2f + splitGap / 2f, w, h)

        proportionalStrokeWidth = h * 0.002f
        proportionalRotationTranslate = h * config.rotationTranslateRatio

        buildSuperellipsePath(fullCardPath, cardRect, cornerRadius)
        buildClipPath(topClipPath, topRect)
        buildClipPath(bottomClipPath, bottomRect)
    }

    private fun buildSuperellipsePath(path: Path, rect: RectF, radius: Float) {
        path.reset()
        val left = rect.left
        val top = rect.top
        val right = rect.right
        val bottom = rect.bottom
        val push = radius * config.squirclePushFactor

        path.moveTo(left + radius, top)
        path.lineTo(right - radius, top)
        path.cubicTo(right - radius + push, top, right, top + radius - push, right, top + radius)

        path.lineTo(right, bottom - radius)
        path.cubicTo(right, bottom - radius + push, right - radius + push, bottom, right - radius, bottom)

        path.lineTo(left + radius, bottom)
        path.cubicTo(left + radius - push, bottom, left, bottom - radius + push, left, bottom - radius)

        path.lineTo(left, top + radius)
        path.cubicTo(left, top + radius - push, left + radius - push, top, left + radius, top)

        path.close()
    }

    private fun buildClipPath(clipPath: Path, clipRect: RectF) {
        clipPath.set(fullCardPath)
        tempPath.reset()
        tempPath.addRect(clipRect, Path.Direction.CW)
        clipPath.op(tempPath, Path.Op.INTERSECT)
    }

    fun buildTopLeftEdgePath(path: Path) {
        path.reset()
        val left = cardRect.left
        val top = cardRect.top
        val push = cornerRadius * config.squirclePushFactor
        path.moveTo(left, centerY - splitGap / 2f)
        path.lineTo(left, top + cornerRadius)
        path.cubicTo(left, top + cornerRadius - push, left + cornerRadius - push, top, left + cornerRadius, top)
    }

    fun buildTopRightEdgePath(path: Path) {
        path.reset()
        val right = cardRect.right
        val top = cardRect.top
        val push = cornerRadius * config.squirclePushFactor
        path.moveTo(right, centerY - splitGap / 2f)
        path.lineTo(right, top + cornerRadius)
        path.cubicTo(right, top + cornerRadius - push, right - cornerRadius + push, top, right - cornerRadius, top)
    }

    fun buildBottomLeftEdgePath(path: Path) {
        path.reset()
        val left = cardRect.left
        val bottom = cardRect.bottom
        val push = cornerRadius * config.squirclePushFactor
        path.moveTo(left, centerY + splitGap / 2f)
        path.lineTo(left, bottom - cornerRadius)
        path.cubicTo(left, bottom - cornerRadius + push, left + cornerRadius - push, bottom, left + cornerRadius, bottom)
    }

    fun buildBottomRightEdgePath(path: Path) {
        path.reset()
        val right = cardRect.right
        val bottom = cardRect.bottom
        val push = cornerRadius * config.squirclePushFactor
        path.moveTo(right, centerY + splitGap / 2f)
        path.lineTo(right, bottom - cornerRadius)
        path.cubicTo(right, bottom - cornerRadius + push, right - cornerRadius + push, bottom, right - cornerRadius, bottom)
    }
}
