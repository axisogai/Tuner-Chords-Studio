package com.tunerchords.studio.core.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PitchMathTest {
    @Test
    fun a4At440HzMapsToA4WithZeroCents() {
        val pitch = PitchMath.pitchForFrequency(440.0)

        assertEquals(69, pitch.midiNote)
        assertEquals("A", pitch.noteName)
        assertEquals(4, pitch.octave)
        assertEquals(440.0, pitch.targetFrequencyHz, 0.000001)
        assertEquals(0.0, pitch.cents, 0.000001)
    }

    @Test
    fun oneSemitoneAboveA4MapsToASharp4() {
        val frequency = PitchMath.frequencyForMidiNote(70)
        val pitch = PitchMath.pitchForFrequency(frequency)

        assertEquals("A♯", pitch.noteName)
        assertEquals(4, pitch.octave)
        assertEquals(0.0, pitch.cents, 0.000001)
    }

    @Test
    fun octaveBelowA4MapsToA3() {
        val pitch = PitchMath.pitchForFrequency(220.0)

        assertEquals("A", pitch.noteName)
        assertEquals(3, pitch.octave)
    }

    @Test
    fun centsArePositiveForSharpDeviation() {
        val pitch = PitchMath.pitchForFrequency(442.0)

        assertEquals(7.851, pitch.cents, 0.01)
    }

    @Test
    fun customReferenceIsRespected() {
        val pitch = PitchMath.pitchForFrequency(442.0, referenceA4Hz = 442.0)

        assertEquals(69, pitch.midiNote)
        assertEquals(0.0, pitch.cents, 0.000001)
    }

    @Test
    fun zeroFrequencyIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            PitchMath.pitchForFrequency(0.0)
        }
    }
}
