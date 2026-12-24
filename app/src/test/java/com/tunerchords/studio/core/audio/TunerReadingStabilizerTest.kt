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

    @Test
    fun smallOscillationsAroundSameNoteDoNotTriggerNoteChanges() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(440.0))

        val frequencies = listOf(441.2, 439.4, 442.0, 438.9, 440.7)
        var result: TunerReading? = null
        frequencies.forEach { result = stabilizer.accept(reading(it)) }

        assertEquals("A", result!!.noteName)
        assertEquals(4, result!!.octave)
        assertEquals(440.7, result!!.frequencyHz, 0.01)
    }

    @Test
    fun noteLabelDoesNotFollowMedianAcrossSemitoneBoundaryAfterInterruptedCandidates() {
        val stabilizer = TunerReadingStabilizer()
        val midpoint = 440.0 * Math.pow(2.0, 0.5 / 12.0)
        val aboveBoundary = midpoint + 0.06
        val belowBoundary = midpoint - 0.04

        stabilizer.accept(reading(440.0))
        stabilizer.accept(reading(aboveBoundary)) // Candidate A-sharp.
        stabilizer.accept(null) // Interrupt candidate confirmation.
        stabilizer.accept(reading(aboveBoundary))
        stabilizer.accept(null) // Keep A-sharp from being confirmed.
        stabilizer.accept(reading(belowBoundary))
        stabilizer.accept(reading(belowBoundary))
        val result = stabilizer.accept(reading(belowBoundary))

        assertEquals("A4", "${result!!.noteName}${result.octave}")
        assertEquals(
            1200.0 * kotlin.math.ln(result.frequencyHz / 440.0) / kotlin.math.ln(2.0),
            result.cents,
            0.01
        )
        assert(result.cents > 49.0)
    }

    @Test
    fun interruptedCandidateDoesNotCausePrematureNoteChange() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(440.0))

        val firstB = stabilizer.accept(reading(493.88))
        assertEquals("A4", "${firstB!!.noteName}${firstB.octave}")

        val returnedToA = stabilizer.accept(reading(440.0))
        assertEquals("A4", "${returnedToA!!.noteName}${returnedToA.octave}")

        val firstNewB = stabilizer.accept(reading(493.88))
        assertEquals("A4", "${firstNewB!!.noteName}${firstNewB.octave}")

        val confirmedB = stabilizer.accept(reading(493.88))
        assertEquals("B4", "${confirmedB!!.noteName}${confirmedB.octave}")
    }

    @Test
    fun followsSeveralConfirmedNoteChangesInSequence() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(440.0))

        stabilizer.accept(reading(493.88))
        val b = stabilizer.accept(reading(493.88))
        assertEquals("B4", "${b!!.noteName}${b.octave}")

        stabilizer.accept(reading(523.25))
        val c = stabilizer.accept(reading(523.25))
        assertEquals("C5", "${c!!.noteName}${c.octave}")
        assertEquals(523.25, c.frequencyHz, 0.01)
    }

    @Test
    fun resumesSameNoteAfterSingleMissingFrame() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(440.0))

        val duringDropout = stabilizer.accept(null)
        assertEquals("A4", "${duringDropout!!.noteName}${duringDropout.octave}")

        val resumed = stabilizer.accept(reading(441.0))
        assertEquals("A4", "${resumed!!.noteName}${resumed.octave}")
        assertEquals(440.5, resumed.frequencyHz, 0.01)
    }

    @Test
    fun startsImmediatelyWithNewNoteAfterProlongedSilenceAndNoise() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(440.0))

        stabilizer.accept(null)
        assertNull(stabilizer.accept(null))

        // Frames rejected by the analyzer as silence or noise arrive as null.
        assertNull(stabilizer.accept(null))
        val resumed = stabilizer.accept(reading(493.88))

        assertEquals("B4", "${resumed!!.noteName}${resumed.octave}")
        assertEquals(493.88, resumed.frequencyHz, 0.01)
    }

    @Test
    fun missingFrameInterruptsCandidateNoteConfirmation() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(440.0))

        val firstB = stabilizer.accept(reading(493.88))
        assertEquals("A4", "${firstB!!.noteName}${firstB.octave}")

        val duringDropout = stabilizer.accept(null)
        assertEquals("A4", "${duringDropout!!.noteName}${duringDropout.octave}")

        val firstResumedB = stabilizer.accept(reading(493.88))
        assertEquals("A4", "${firstResumedB!!.noteName}${firstResumedB.octave}")

        val confirmedB = stabilizer.accept(reading(493.88))
        assertEquals("B4", "${confirmedB!!.noteName}${confirmedB.octave}")
    }

    @Test
    fun followsGradualTuningChangesWithinTheSameNote() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(438.0))

        stabilizer.accept(reading(439.0))
        stabilizer.accept(reading(441.0))
        val result = stabilizer.accept(reading(442.0))

        assertEquals("A4", "${result!!.noteName}${result.octave}")
        assertEquals(441.0, result.frequencyHz, 0.01)
        assertEquals(
            com.tunerchords.studio.core.music.PitchMath.pitchForFrequency(441.0, 440.0).cents,
            result.cents,
            0.01
        )
    }

    @Test
    fun confirmedNoteChangeStartsFreshFrequencySmoothingWindow() {
        val stabilizer = TunerReadingStabilizer()
        stabilizer.accept(reading(440.0))

        stabilizer.accept(reading(493.88))
        val confirmedB = stabilizer.accept(reading(493.88))
        assertEquals("B4", "${confirmedB!!.noteName}${confirmedB.octave}")

        stabilizer.accept(reading(494.5))
        val settledB = stabilizer.accept(reading(495.0))

        assertEquals("B4", "${settledB!!.noteName}${settledB.octave}")
        assertEquals(494.5, settledB.frequencyHz, 0.01)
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
