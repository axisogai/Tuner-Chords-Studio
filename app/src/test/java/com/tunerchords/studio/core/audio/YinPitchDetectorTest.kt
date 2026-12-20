package com.tunerchords.studio.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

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
