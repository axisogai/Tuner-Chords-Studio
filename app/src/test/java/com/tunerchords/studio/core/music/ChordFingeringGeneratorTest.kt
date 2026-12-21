package com.tunerchords.studio.core.music

import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.TuningCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordFingeringGeneratorTest {
    @Test
    fun generatesPlayableSixStringCMajorShapes() {
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar6,
            TuningCatalog.guitar6Standard,
            "C",
            ChordFormulaCatalog.major
        )
        assertTrue("Expected at least one C major fingering", shapes.isNotEmpty())
        shapes.forEach { shape ->
            assertTrue(shape.soundingCourseCount >= 3)
            assertTrue(shape.fretSpan <= 4)
            assertEquals(6, shape.courses.size)
            assertTrue(shape.coveredPitchClasses.containsAll(setOf(0, 4, 7)))
        }
    }

    @Test
    fun generatedNotesNeverFallOutsideTheRequestedChord() {
        val formula = ChordFormulaCatalog.minor7
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar6,
            TuningCatalog.guitar6DropD,
            "D",
            formula
        )
        val allowed = formula.semitoneOffsets.map { (2 + it) % 12 }.toSet()
        assertTrue(shapes.isNotEmpty())
        shapes.forEach { shape ->
            assertTrue(shape.coveredPitchClasses.all { it in allowed })
        }
    }

    @Test
    fun twelveStringCoursesAlwaysShareOneFretAcrossTheirPairedStrings() {
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar12,
            TuningCatalog.guitar12Standard,
            "G",
            ChordFormulaCatalog.major
        )
        assertTrue(shapes.isNotEmpty())
        shapes.forEach { shape ->
            assertEquals(6, shape.courses.size)
            assertEquals(6, shape.courses.map { it.courseNumber }.distinct().size)
            assertTrue(shape.courses.all { it.noteNames.size == 2 || it.fret == null })
        }
    }

    @Test
    fun ukuleleFingeringsUseItsFourPhysicalCourses() {
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.ukulele,
            TuningCatalog.ukuleleHighG,
            "C",
            ChordFormulaCatalog.major
        )
        assertTrue(shapes.isNotEmpty())
        assertTrue(shapes.all { it.courses.size == 4 })
    }

    @Test
    fun rejectsInstrumentAndTuningMismatch() {
        assertFalse(
            ChordFingeringGenerator.generate(
                InstrumentCatalog.guitar6,
                TuningCatalog.guitar7Standard,
                "C",
                ChordFormulaCatalog.major
            ).isNotEmpty()
        )
    }
}
