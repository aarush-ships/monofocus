package com.aarush.monofocus.flipclock

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.animation.AccelerateDecelerateInterpolator
import kotlin.math.hypot

/**
 * Renders the warm simulated desk-lamp bulb glow over the flip clock face.
 */
class LightOverlayRenderer(
    private val onInvalidate: () -> Unit
) {
    var lightIntensity: Float = 0f
        private set

    private var lightAnimator: ValueAnimator? = null
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var lightGradientDirty = true
    private var cachedIsDarkTheme: Boolean? = null
    private var cachedWidth = 0f
    private var cachedHeight = 0f

    fun setLightIntensity(intensity: Float, animate: Boolean = true) {
        val target = intensity.coerceIn(0f, 1f)
        lightAnimator?.cancel()
        if (animate) {
            lightAnimator = ValueAnimator.ofFloat(lightIntensity, target).apply {
                duration = 300L
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener {
                    lightIntensity = it.animatedValue as Float
                    onInvalidate()
                }
                start()
            }
        } else {
            lightIntensity = target
            onInvalidate()
        }
    }

    fun draw(canvas: Canvas, width: Float, height: Float, isDarkTheme: Boolean) {
        if (lightIntensity <= 0f || width <= 0f || height <= 0f) return

        if (cachedIsDarkTheme != isDarkTheme || cachedWidth != width || cachedHeight != height) {
            lightGradientDirty = true
            cachedIsDarkTheme = isDarkTheme
            cachedWidth = width
            cachedHeight = height
        }

        if (lightGradientDirty) {
            updateGradient(width, height, isDarkTheme)
        }

        lightPaint.alpha = (lightIntensity * 255f).toInt().coerceIn(0, 255)
        canvas.drawRect(0f, 0f, width, height, lightPaint)
    }

    private fun updateGradient(width: Float, height: Float, isDarkTheme: Boolean) {
        val sourceX = width * 0.16f
        val sourceY = height * 0.92f

        val maxCornerDistance = maxOf(
            hypot(sourceX.toDouble(), sourceY.toDouble()),
            hypot((width - sourceX).toDouble(), sourceY.toDouble()),
            hypot(sourceX.toDouble(), (height - sourceY).toDouble()),
            hypot((width - sourceX).toDouble(), (height - sourceY).toDouble())
        ).toFloat()
        val radius = maxCornerDistance * 1.20f

        val colors = if (isDarkTheme) {
            intArrayOf(
                Color.argb((255 * 0.72f).toInt(), 255, 200, 80),
                Color.argb((255 * 0.38f).toInt(), 255, 180, 60),
                Color.argb((255 * 0.14f).toInt(), 255, 165, 40),
                Color.argb((255 * 0.02f).toInt(), 255, 150, 30),
                Color.TRANSPARENT
            )
        } else {
            intArrayOf(
                Color.argb((255 * 0.50f).toInt(), 255, 210, 120),
                Color.argb((255 * 0.24f).toInt(), 255, 200, 110),
                Color.argb((255 * 0.09f).toInt(), 255, 190, 100),
                Color.argb((255 * 0.02f).toInt(), 255, 180, 90),
                Color.TRANSPARENT
            )
        }

        lightPaint.shader = RadialGradient(
            sourceX,
            sourceY,
            radius,
            colors,
            floatArrayOf(0.0f, 0.16f, 0.42f, 0.85f, 1.0f),
            Shader.TileMode.CLAMP
        )
        lightGradientDirty = false
    }

    fun cleanup() {
        lightAnimator?.cancel()
        lightAnimator = null
    }
}
