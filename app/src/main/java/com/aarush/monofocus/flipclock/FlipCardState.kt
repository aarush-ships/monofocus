package com.aarush.monofocus.flipclock

/**
 * Immutable state representing a single split-flap card at a given animation progress.
 */
data class FlipCardState(
    val currentValue: String = "00",
    val nextValue: String = "00",
    val flipProgress: Float = 0f,
    val amPmText: String? = null,
    val isReversing: Boolean = false
) {
    companion object {
        const val REST_THRESHOLD = 0.003f
        const val MIDPOINT = 0.5f
    }

    val isAtRest: Boolean get() = flipProgress < REST_THRESHOLD
    val isFirstHalf: Boolean get() = flipProgress < MIDPOINT
    val flipDegrees: Float get() = flipProgress * 180f

    val topRevealedShadowIntensity: Float
        get() = if (isAtRest) 0f else if (isReversing) {
            if (isFirstHalf) 0f else (1f - flipProgress) / MIDPOINT
        } else {
            if (isFirstHalf) 1f - (flipProgress / MIDPOINT) else 0f
        }

    val bottomRevealedShadowIntensity: Float
        get() = if (isReversing) {
            if (isFirstHalf) 1f - (flipProgress / MIDPOINT) else 0f
        } else {
            if (flipProgress > MIDPOINT) (1f - flipProgress) / MIDPOINT else 0f
        }

    val flapShadowIntensity: Float
        get() = if (isAtRest) 0f else if (isFirstHalf) flipProgress / MIDPOINT else (1f - flipProgress) / MIDPOINT

    val topLayerValue: String
        get() = if (isAtRest) {
            currentValue
        } else {
            if (isReversing) currentValue else nextValue
        }

    val bottomLayerValue: String
        get() = if (isReversing) nextValue else currentValue

    val flapValue: String
        get() = if (isFirstHalf) currentValue else nextValue

    val isFlapTop: Boolean
        get() = if (isReversing) !isFirstHalf else isFirstHalf

    val flapRotationDegrees: Float
        get() = if (isReversing) {
            if (isFirstHalf) flipDegrees else -(180f - flipDegrees)
        } else {
            if (isFirstHalf) -flipDegrees else 180f - flipDegrees
        }
}
