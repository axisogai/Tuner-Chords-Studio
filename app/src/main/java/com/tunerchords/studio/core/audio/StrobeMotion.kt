package com.tunerchords.studio.core.audio

import kotlin.math.abs

/** Converts pitch deviation into a signed strobe speed. */
data class StrobeMotion(
    val direction: Int,
    val cyclesPerSecond: Float
) {
    companion object {
        fun fromCents(cents: Double, deadbandCents: Double = 0.35, maxCyclesPerSecond: Float = 4f): StrobeMotion {
            require(deadbandCents >= 0.0)
            require(maxCyclesPerSecond > 0f && maxCyclesPerSecond.isFinite())
            if (!cents.isFinite() || abs(cents) <= deadbandCents) return StrobeMotion(0, 0f)
            val speed = (abs(cents) * 0.08).toFloat().coerceIn(0.12f, maxCyclesPerSecond)
            return StrobeMotion(if (cents > 0.0) 1 else -1, speed)
        }
    }
}
