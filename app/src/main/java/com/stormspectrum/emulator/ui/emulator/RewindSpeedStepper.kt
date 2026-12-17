package com.stormspectrum.emulator.ui.emulator

/**
 * Pure fractional frame-step accumulator for configurable Rewind speeds (0.5x .. 4.0x).
 * E.g. 0.5x -> 1 rewind step every 2 display frames; 1.5x -> alternates 1 and 2 steps;
 * 2x/3x/4x -> 2/3/4 steps per display frame.
 */
class RewindSpeedStepper {
    var accum: Float = 0f
        private set

    fun reset() {
        accum = 0f
    }

    fun computeSteps(speedMultiplier: Float, rewindInterval: Int = 1): Int {
        val m = if (speedMultiplier.isNaN()) 1.0f else speedMultiplier.coerceIn(0.5f, 4.0f)
        val clamped = (when { m <= 0.55f -> 0.20f; m <= 1.05f -> 0.50f; m <= 1.55f -> 1.00f; m <= 2.05f -> 1.50f; m <= 3.05f -> 2.50f; else -> 4.00f }) / rewindInterval.coerceIn(1, 8).toFloat()
        accum += clamped
        var steps = 0
        while (accum >= 1.0f) {
            accum -= 1.0f
            steps++
        }
        return steps
    }

    companion object {
        val PRESETS: List<Float> = listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f)
    }
}
