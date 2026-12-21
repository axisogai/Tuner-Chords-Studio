package com.tunerchords.studio.core.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class StrobeMotionTest {
    @Test fun positiveDeviationMovesForward() {
        val motion = StrobeMotion.fromCents(10.0)
        assertEquals(1, motion.direction)
        assertEquals(0.8f, motion.cyclesPerSecond, 0.001f)
    }

    @Test fun negativeDeviationMovesBackward() {
        val motion = StrobeMotion.fromCents(-10.0)
        assertEquals(-1, motion.direction)
        assertEquals(0.8f, motion.cyclesPerSecond, 0.001f)
    }

    @Test fun nearZeroDeviationIsStationary() {
        val motion = StrobeMotion.fromCents(0.2)
        assertEquals(0, motion.direction)
        assertEquals(0f, motion.cyclesPerSecond, 0f)
    }

    @Test fun speedIsCappedForLargeDeviation() {
        assertEquals(4f, StrobeMotion.fromCents(200.0).cyclesPerSecond, 0f)
    }
}
