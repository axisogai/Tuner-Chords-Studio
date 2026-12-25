package com.tunerchords.studio.core.audio

import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.TuningCatalog
import com.tunerchords.studio.core.music.ChordFingering
import com.tunerchords.studio.core.music.CourseFingering
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordAudioEngineTest {
    @Test
    fun twelveStringOctaveCourseProducesTwoDistinctPhysicalPitches() {
        val notes = ChordAudioEngine.noteForPhysicalString(
            instrument = InstrumentCatalog.guitar12,
            tuning = TuningCatalog.guitar12Standard,
            physicalStringIndex = 0,
            fret = 1
        )
        val octavePartner = ChordAudioEngine.noteForPhysicalString(
            instrument = InstrumentCatalog.guitar12,
            tuning = TuningCatalog.guitar12Standard,
            physicalStringIndex = 1,
            fret = 1
        )

        assertEquals(41, notes.midiNote) // F2
        assertEquals(53, octavePartner.midiNote) // F3
        assertEquals(2.0, octavePartner.frequencyHz / notes.frequencyHz, 0.000001)
        assertEquals(0, notes.courseIndex)
        assertEquals(0, octavePartner.courseIndex)
    }

    @Test
    fun chordPlaybackIncludesEveryPhysicalStringInSoundingCourses() {
        val instrument = InstrumentCatalog.guitar12
        val tuning = TuningCatalog.guitar12Standard
        val fingering = ChordFingering(
            courses = listOf(
                CourseFingering(6, 1, emptyList()),
                CourseFingering(5, null, emptyList()),
                CourseFingering(4, null, emptyList()),
                CourseFingering(3, null, emptyList()),
                CourseFingering(2, null, emptyList()),
                CourseFingering(1, null, emptyList())
            ),
            coveredPitchClasses = setOf(5),
            soundingCourseCount = 1,
            fretSpan = 0,
            difficultyScore = 0
        )

        val notes = ChordAudioEngine.notesForChord(instrument, tuning, fingering)

        assertEquals(2, notes.size)
        assertEquals(listOf(0, 1), notes.map { it.physicalStringIndex })
        assertTrue(notes.all { it.courseIndex == 0 && it.fret == 1 })
    }

    @Test
    fun fretRaisesPitchByOneSemitone() {
        val instrument = InstrumentCatalog.guitar6
        val tuning = TuningCatalog.guitar6Standard
        val open = ChordAudioEngine.noteForPhysicalString(instrument, tuning, 5, fret = 0)
        val firstFret = ChordAudioEngine.noteForPhysicalString(instrument, tuning, 5, fret = 1)

        assertEquals(open.midiNote + 1, firstFret.midiNote)
        assertEquals(
            2.0.pow(1.0 / 12.0),
            firstFret.frequencyHz / open.frequencyHz,
            0.000001
        )
    }

    @Test
    fun invalidPhysicalStringIndexIsRejected() {
        val error = runCatching {
            ChordAudioEngine.noteForPhysicalString(
                InstrumentCatalog.guitar6,
                TuningCatalog.guitar6Standard,
                physicalStringIndex = 6
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }

    private companion object {
        fun Double.pow(exponent: Double): Double = kotlin.math.pow(this, exponent)
    }
}
