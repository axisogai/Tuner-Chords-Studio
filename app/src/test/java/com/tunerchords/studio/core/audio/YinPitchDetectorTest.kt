package com.tunerchords.studio.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class YinPitchDetectorTest {
    private val detector = YinPitchDetector()

    @Test
    fun detectsLowEOfStandardGuitar() {
        val estimate = detector.detect(sineWave(82.4069), SAMPLE_RATE)

        assertNotNull(estimate)
        assertEquals(82.4069, estimate!!.frequencyHz, 0.8)
    }

    @Test
    fun detectsFundamentalWhenSecondHarmonicIsStronger() {
        val samples = FloatArray(FRAME_SIZE) { index ->
            val time = index.toDouble() / SAMPLE_RATE
            (
                0.35 * sin(2.0 * PI * 82.4069 * time) +
                    0.85 * sin(2.0 * PI * 164.8138 * time)
                ).toFloat()
        }

        val estimate = detector.detect(samples, SAMPLE_RATE)

        assertNotNull(estimate)
        assertEquals(82.4069, estimate!!.frequencyHz, 1.2)
    }

    @Test
    fun detectsFundamentalWithStrongHarmonicsAndLowLevelNoise() {
        val random = Random(73)
        val samples = FloatArray(FRAME_SIZE) { index ->
            val time = index.toDouble() / SAMPLE_RATE
            (
                0.28 * sin(2.0 * PI * 46.2493 * time) +
                    0.75 * sin(2.0 * PI * 92.4986 * time) +
                    0.16 * sin(2.0 * PI * 138.7479 * time) +
                    0.015 * (random.nextFloat() * 2.0 - 1.0)
                ).toFloat()
        }

        val estimate = detector.detect(samples, SAMPLE_RATE)

        assertNotNull(estimate)
        assertEquals(46.2493, estimate!!.frequencyHz, 1.5)
    }

    @Test
    fun detectsFundamentalWhenThirdHarmonicDominates() {
        val samples = FloatArray(FRAME_SIZE) { index ->
            val time = index.toDouble() / SAMPLE_RATE
            (
                0.08 * sin(2.0 * PI * 110.0 * time) +
                    0.12 * sin(2.0 * PI * 220.0 * time) +
                    0.80 * sin(2.0 * PI * 330.0 * time)
                ).toFloat()
        }

        val estimate = detector.detect(samples, SAMPLE_RATE)

        assertNotNull(estimate)
        assertEquals(110.0, estimate!!.frequencyHz, 1.2)
    }

    @Test
    fun distinguishesAdjacentSemitonesAtConcertPitch() {
        val a4 = detector.detect(sineWave(440.0), SAMPLE_RATE)
        val aSharp4 = detector.detect(sineWave(466.1637615), SAMPLE_RATE)

        assertNotNull(a4)
        assertNotNull(aSharp4)
        assertEquals(440.0, a4!!.frequencyHz, 0.5)
        assertEquals(466.1637615, aSharp4!!.frequencyHz, 0.5)
    }

    @Test
    fun rejectsSilence() {
        assertNull(detector.detect(FloatArray(FRAME_SIZE), SAMPLE_RATE))
    }

    @Test
    fun rejectsInvalidSampleRate() {
        assertNull(detector.detect(sineWave(440.0), 0))
    }

    private fun sineWave(frequencyHz: Double): FloatArray =
        FloatArray(FRAME_SIZE) { index ->
            sin(2.0 * PI * frequencyHz * index / SAMPLE_RATE).toFloat()
        }

    private companion object {
        const val SAMPLE_RATE = 48_000
        const val FRAME_SIZE = 4096
    }
}
