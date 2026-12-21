package com.tunerchords.studio.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class TunerFrameAnalyzerTest {
    @Test
    fun mapsCapturedPcmFrameToMusicalNote() {
        val pcm = pcmSineWave(440.0)
        val reading = TunerFrameAnalyzer().analyze(pcm, SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals("A", reading!!.noteName)
        assertEquals(4, reading.octave)
        assertEquals(440.0, reading.frequencyHz, 0.5)
        assertEquals(0.0, reading.cents, 2.0)
    }

    @Test
    fun preservesLowGuitarEAfterMobileOptimizedDownsampling() {
        val reading = TunerFrameAnalyzer().analyze(pcmSineWave(82.4069), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals(82.4069, reading!!.frequencyHz, 1.0)
        assertEquals("E", reading.noteName)
        assertEquals(2, reading.octave)
    }

    @Test
    fun tracksLowFSharpOfEightStringGuitarAfterDownsampling() {
        val reading = TunerFrameAnalyzer().analyze(pcmSineWave(46.2493), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals(46.2493, reading!!.frequencyHz, 1.5)
        assertEquals(1, reading.octave)
    }

    @Test
    fun tracksLowEOfExtendedRangeGuitarAfterDownsampling() {
        val reading = TunerFrameAnalyzer().analyze(pcmSineWave(41.2034), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals(41.2034, reading!!.frequencyHz, 1.5)
        assertEquals("E", reading.noteName)
        assertEquals(1, reading.octave)
    }

    @Test
    fun tracksLowBOfFiveStringBassAfterDownsampling() {
        val reading = TunerFrameAnalyzer().analyze(pcmSineWave(30.8677), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals(30.8677, reading!!.frequencyHz, 2.0)
        assertEquals("B", reading.noteName)
        assertEquals(0, reading.octave)
    }

    @Test
    fun appliesCustomA4ReferenceFrequency() {
        val reading = TunerFrameAnalyzer(referenceA4Hz = 432.0)
            .analyze(pcmSineWave(432.0), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals("A", reading!!.noteName)
        assertEquals(4, reading.octave)
        assertEquals(0.0, reading.cents, 2.0)
    }

    @Test
    fun silenceDoesNotProducePitchReading() {
        assertNull(TunerFrameAnalyzer().analyze(ShortArray(FRAME_SIZE), SAMPLE_RATE))
    }

    private fun pcmSineWave(frequencyHz: Double): ShortArray =
        ShortArray(FRAME_SIZE) { index ->
            val sample = 0.6 * sin(2.0 * PI * frequencyHz * index / SAMPLE_RATE)
            (sample * Short.MAX_VALUE).toInt().toShort()
        }

    private companion object {
        const val SAMPLE_RATE = 48_000
        const val FRAME_SIZE = 4096
    }
}
