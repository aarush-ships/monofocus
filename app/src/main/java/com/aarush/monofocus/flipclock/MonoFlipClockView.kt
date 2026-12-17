package com.aarush.monofocus.flipclock

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import kotlin.math.min

/**
 * Braun-inspired 3D mechanical split-flap clock view for MonoFocus.
 *
 * Supports 2-card (HH:MM or MM:SS) and 3-card (HH:MM:SS) layouts, responsive portrait/landscape
 * orientation, an inline compact mode for embedded timer displays, tactile haptics on flap impact,
 * and a simulated warm desk-lamp light overlay.
 *
 * Rendering engine adapted from OpenFlip (GPL-3.0) by DevonStee.
 */
class MonoFlipClockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val firstCard = FlipCardComponent()
    private val secondCard = FlipCardComponent()
    private val thirdCard = FlipCardComponent()
    private val lightOverlay = LightOverlayRenderer(onInvalidate = { invalidate() })

    private var hasThirdCard: Boolean = false
    private var compactMode: Boolean = false
    private var isDarkTheme: Boolean = true
    private var hapticsEnabled: Boolean = true

    private var cardWidth = 0f
    private var cardHeight = 0f
    private var cardSpacing = 0f

    private var firstCardX = 0f
    private var firstCardY = 0f
    private var secondCardX = 0f
    private var secondCardY = 0f
    private var thirdCardX = 0f
    private var thirdCardY = 0f

    private var backgroundFillColor: Int = Color.BLACK

    private val activeAnimators = arrayOfNulls<AnimatorSet>(3)
    private var runningAnimationCount = 0

    init {
        val typeface = loadClockTypeface()
        firstCard.setTypeface(typeface)
        secondCard.setTypeface(typeface)
        thirdCard.setTypeface(typeface)
        applyThemeColors(dark = true)
    }

    private fun loadClockTypeface(): Typeface {
        return Typeface.create("sans-serif", Typeface.BOLD)
    }

    fun setCompactMode(compact: Boolean) {
        if (compactMode != compact) {
            compactMode = compact
            if (width > 0 && height > 0) {
                computeLayout(width, height)
                invalidate()
            }
        }
    }

    fun setDarkTheme(dark: Boolean, transparentBackground: Boolean = false) {
        isDarkTheme = dark
        applyThemeColors(dark, transparentBackground)
        invalidate()
    }

    private fun applyThemeColors(dark: Boolean, transparentBackground: Boolean = false) {
        val palette = if (dark) CardColors.dark() else CardColors.light()
        backgroundFillColor = when {
            transparentBackground -> Color.TRANSPARENT
            dark -> Color.BLACK
            else -> Color.WHITE
        }
        firstCard.updatePalette(palette)
        secondCard.updatePalette(palette)
        thirdCard.updatePalette(palette)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
    }

    fun setLightIntensity(intensity: Float, animate: Boolean = true) {
        lightOverlay.setLightIntensity(intensity, animate)
    }

    /**
     * Updates the displayed values on the 2 or 3 flip cards.
     * Only cards whose text actually changes will perform a 3D flip animation.
     */
    fun setValues(
        first: String,
        second: String,
        third: String? = null,
        amPm: String? = null,
        animate: Boolean = true,
        isDecreasing: Boolean = false
    ) {
        val newHasThird = third != null
        val layoutChanged = newHasThird != hasThirdCard
        hasThirdCard = newHasThird

        firstCard.amPmText = amPm

        if (layoutChanged && width > 0 && height > 0) {
            computeLayout(width, height)
        }

        val fastFlip = newHasThird || compactMode
        updateCard(0, firstCard, first, animate && !layoutChanged, isDecreasing, fastFlip)
        updateCard(1, secondCard, second, animate && !layoutChanged, isDecreasing, fastFlip)
        if (third != null) {
            updateCard(2, thirdCard, third, animate && !layoutChanged, isDecreasing, fastFlip)
        } else {
            cancelCardAnimator(2)
        }

        if (!animate || layoutChanged) {
            invalidate()
        }
    }

    private fun updateCard(
        index: Int,
        card: FlipCardComponent,
        newValue: String,
        animate: Boolean,
        isDecreasing: Boolean,
        fastFlip: Boolean
    ) {
        if (!animate || card.currentValue == newValue && card.nextValue == newValue) {
            cancelCardAnimator(index)
            card.currentValue = newValue
            card.nextValue = newValue
            card.flipDegree = 0f
            card.isReverseFlip = false
            return
        }

        // If the card is already mid-flip toward the same target, let it finish smoothly
        if (activeAnimators[index]?.isRunning == true && card.nextValue == newValue) {
            return
        }

        // If a previous animation was in progress, snap it to its target before starting the next
        if (activeAnimators[index]?.isRunning == true) {
            val previousTarget = card.nextValue
            cancelCardAnimator(index)
            card.currentValue = previousTarget
            card.flipDegree = 0f
        }

        if (card.currentValue == newValue) {
            card.nextValue = newValue
            card.flipDegree = 0f
            return
        }

        card.nextValue = newValue
        card.isReverseFlip = isDecreasing
        card.flipDegree = 0f

        val fallDuration = if (fastFlip) 270L else 370L
        val bounceUpDuration = if (fastFlip) 55L else 80L
        val bounceDownDuration = if (fastFlip) 65L else 95L

        val fallAnim = ValueAnimator.ofFloat(0f, 180f).apply {
            duration = fallDuration
            interpolator = AccelerateInterpolator(1.35f)
            addUpdateListener {
                card.flipDegree = it.animatedValue as Float
                invalidate()
            }
        }

        val bounceUpAnim = ValueAnimator.ofFloat(180f, 172f).apply {
            duration = bounceUpDuration
            interpolator = DecelerateInterpolator(1.4f)
            addUpdateListener {
                card.flipDegree = it.animatedValue as Float
                invalidate()
            }
        }

        val bounceDownAnim = ValueAnimator.ofFloat(172f, 180f).apply {
            duration = bounceDownDuration
            interpolator = AccelerateInterpolator(1.5f)
            addUpdateListener {
                card.flipDegree = it.animatedValue as Float
                invalidate()
            }
        }

        fallAnim.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (hapticsEnabled && !compactMode) {
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
        })

        val set = AnimatorSet().apply {
            playSequentially(fallAnim, bounceUpAnim, bounceDownAnim)
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false

                override fun onAnimationStart(animation: Animator) {
                    runningAnimationCount++
                    if (runningAnimationCount == 1 && layerType != LAYER_TYPE_HARDWARE) {
                        setLayerType(LAYER_TYPE_HARDWARE, null)
                    }
                }

                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled) {
                        card.currentValue = newValue
                        card.nextValue = newValue
                        card.flipDegree = 0f
                        card.isReverseFlip = false
                    }
                    activeAnimators[index] = null
                    runningAnimationCount = (runningAnimationCount - 1).coerceAtLeast(0)
                    if (runningAnimationCount == 0 && layerType != LAYER_TYPE_NONE) {
                        setLayerType(LAYER_TYPE_NONE, null)
                    }
                    invalidate()
                }
            })
        }

        activeAnimators[index] = set
        set.start()
    }

    private fun cancelCardAnimator(index: Int) {
        activeAnimators[index]?.let { anim ->
            activeAnimators[index] = null
            anim.cancel()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            computeLayout(w, h)
        }
    }

    private fun computeLayout(w: Int, h: Int) {
        val density = resources.displayMetrics.density
        val cardCount = if (hasThirdCard) 3 else 2
        val horizontalLayout = compactMode || w >= h

        val paddingX = if (compactMode) w * 0.02f else w * 0.055f
        val paddingY = if (compactMode) h * 0.04f else h * 0.055f
        val availW = (w - paddingX * 2f).coerceAtLeast(1f)
        val availH = (h - paddingY * 2f).coerceAtLeast(1f)

        val spacingRatio = if (hasThirdCard) 0.045f else 0.06f

        if (horizontalLayout) {
            val maxCardW = availW / (cardCount + (cardCount - 1) * spacingRatio)
            val maxCardH = availH
            val side = min(maxCardW, maxCardH)
            cardWidth = side
            cardHeight = side
            cardSpacing = side * spacingRatio

            val totalW = cardWidth * cardCount + cardSpacing * (cardCount - 1)
            val startX = (w - totalW) / 2f
            val startY = (h - cardHeight) / 2f

            firstCardX = startX
            firstCardY = startY
            secondCardX = startX + cardWidth + cardSpacing
            secondCardY = startY
            thirdCardX = startX + (cardWidth + cardSpacing) * 2f
            thirdCardY = startY
        } else {
            val maxCardH = availH / (cardCount + (cardCount - 1) * spacingRatio)
            val maxCardW = availW
            val side = min(maxCardW, maxCardH)
            cardWidth = side
            cardHeight = side
            cardSpacing = side * spacingRatio

            val totalH = cardHeight * cardCount + cardSpacing * (cardCount - 1)
            val startX = (w - cardWidth) / 2f
            val startY = (h - totalH) / 2f

            firstCardX = startX
            firstCardY = startY
            secondCardX = startX
            secondCardY = startY + cardHeight + cardSpacing
            thirdCardX = startX
            thirdCardY = startY + (cardHeight + cardSpacing) * 2f
        }

        firstCard.setDimensions(cardWidth, cardHeight, density)
        secondCard.setDimensions(cardWidth, cardHeight, density)
        thirdCard.setDimensions(cardWidth, cardHeight, density)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (cardWidth <= 0f || cardHeight <= 0f) return

        if (backgroundFillColor != Color.TRANSPARENT) {
            canvas.drawColor(backgroundFillColor)
        }

        canvas.save()
        canvas.translate(firstCardX, firstCardY)
        firstCard.draw(canvas)
        canvas.restore()

        canvas.save()
        canvas.translate(secondCardX, secondCardY)
        secondCard.draw(canvas)
        canvas.restore()

        if (hasThirdCard) {
            canvas.save()
            canvas.translate(thirdCardX, thirdCardY)
            thirdCard.draw(canvas)
            canvas.restore()
        }

        if (!compactMode) {
            lightOverlay.draw(canvas, width.toFloat(), height.toFloat(), isDarkTheme)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        for (i in activeAnimators.indices) {
            cancelCardAnimator(i)
        }
        lightOverlay.cleanup()
        if (layerType != LAYER_TYPE_NONE) {
            setLayerType(LAYER_TYPE_NONE, null)
        }
    }
}
