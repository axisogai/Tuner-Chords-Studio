package com.tunerchords.studio.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TunerReadingStabilizerTest {
    @Test
    fun smoothsSmallFrequencyJitterWithMedianOfRecentFrames() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(440.0))

        val result = stabilizer.accept(reading(441.2))
        assertEquals(440.6, result!!.frequencyHz, 0.01)
    }

    @Test
    fun ignoresSingleFrameWrongNoteAndAcceptsConfirmedChange() {
        val stabilizer = TunerReadingStabilizer()
        val initial = reading(440.0)
        stabilizer.accept(initial)

        val falsePeak = stabilizer.accept(reading(493.88))
        assertEquals("A4", "${falsePeak!!.noteName}${falsePeak.octave}")

        val confirmed = stabilizer.accept(reading(493.88))
        assertEquals("B4", "${confirmed!!.noteName}${confirmed.octave}")
        assertEquals(493.88, confirmed.frequencyHz, 0.01)
    }

    @Test
    fun toleratesOneMissedFrameButClearsAfterSecond() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(440.0))

        assertEquals("A", stabilizer.accept(null)!!.noteName)
        assertNull(stabilizer.accept(null))
    }

    @Test
    fun firstValidReadingIsImmediate() {
        val result = TunerReadingStabilizer().accept(reading(329.63))

        assertEquals("E", result!!.noteName)
        assertEquals(4, result.octave)
    }

    private fun reading(frequencyHz: Double): TunerReading {
        val pitch = com.tunerchords.studio.core.music.PitchMath.pitchForFrequency(frequencyHz, 440.0)
        return TunerReading(
            frequencyHz = frequencyHz,
            noteName = pitch.noteName,
            octave = pitch.octave,
            cents = pitch.cents,
            confidence = 0.95,
            signalLevelDbfs = -18.0,
            clippedSampleRatio = 0.0
        )
    }
}
