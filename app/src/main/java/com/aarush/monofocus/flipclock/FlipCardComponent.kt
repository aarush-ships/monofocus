package com.aarush.monofocus.flipclock

import android.graphics.Canvas
import android.graphics.Typeface

/**
 * Facade combining FlipCardState, FlipCardGeometry, and FlipCardRenderer for a single digit pair.
 */
class FlipCardComponent {

    private val config = FlipCardConfig()
    private val geometry = FlipCardGeometry(config)
    private val renderer = FlipCardRenderer(config, geometry)

    private var _state = FlipCardState()

    var currentValue: String
        get() = _state.currentValue
        set(value) {
            _state = _state.copy(currentValue = value)
        }

    var nextValue: String
        get() = _state.nextValue
        set(value) {
            _state = _state.copy(nextValue = value)
        }

    var flipDegree: Float
        get() = _state.flipProgress * 180f
        set(value) {
            _state = _state.copy(flipProgress = value / 180f)
        }

    var amPmText: String?
        get() = _state.amPmText
        set(value) {
            _state = _state.copy(amPmText = value)
        }

    var isReverseFlip: Boolean
        get() = _state.isReversing
        set(value) {
            _state = _state.copy(isReversing = value)
        }

    fun setDimensions(width: Float, height: Float, density: Float = 1f) {
        renderer.setDimensions(width, height, density)
    }

    fun updatePalette(palette: CardColors) {
        renderer.setColors(palette)
    }

    fun setTypeface(typeface: Typeface?) {
        renderer.setTypeface(typeface)
    }

    fun draw(canvas: Canvas) {
        renderer.draw(canvas, _state)
    }
}
