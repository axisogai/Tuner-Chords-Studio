package com.tunerchords.studio.core.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordShapeDatabaseTest {
    @Test
    fun matchesCompoundNinthFormulasAgainstPitchClassDataset() {
        assertTrue(
            matchesFretworkIntervals(
                listOf(0, 2, 4, 7),
                ChordFormulaCatalog.add9
            )
        )
        assertTrue(
            matchesFretworkIntervals(
                listOf(0, 2, 4, 7, 10),
                ChordFormulaCatalog.dominant9
            )
        )
        assertTrue(
            matchesFretworkIntervals(
                listOf(0, 2, 3, 7, 10),
                ChordFormulaCatalog.minor9
            )
        )
    }

    @Test
    fun estimatesFingerNumbersAndBothBarresForAShape() {
        val assignment = inferFretworkFingerAssignment(
            listOf(null, 3, 5, 5, 5, 3),
            hasBarre = true
        )!!

        assertEquals(listOf(0, 1, 2, 2, 2, 1), assignment.fingers)
        assertEquals(setOf(1, 2), assignment.barres)
    }

    @Test
    fun estimatesFingerNumbersForAnOpenPositionWithoutInventingBarres() {
        val assignment = inferFretworkFingerAssignment(
            listOf(null, 3, 2, 0, 1, 0),
            hasBarre = false
        )!!

        assertEquals(listOf(0, 3, 2, 0, 1, 0), assignment.fingers)
        assertTrue(assignment.barres.isEmpty())
    }

    @Test
    fun doesNotInferOneBarreAcrossAnOpenCourse() {
        val assignment = inferFretworkFingerAssignment(
            listOf(1, 0, 1, 2, 2, null),
            hasBarre = true
        )!!

        assertEquals(listOf(1, 0, 2, 3, 3, 0), assignment.fingers)
        assertEquals(setOf(3), assignment.barres)
    }

    @Test
    fun doesNotJoinSeparateBarreSegmentsAcrossMutedCourses() {
        val assignment = inferFretworkFingerAssignment(
            listOf(1, 2, null, 1, 2, null),
            hasBarre = true
        )!!

        assertEquals(listOf(1, 3, 0, 2, 4, 0), assignment.fingers)
        assertTrue(assignment.barres.isEmpty())
    }

    @Test
    fun doesNotInferBarreAcrossMutedCourse() {
        val assignment = inferFretworkFingerAssignment(
            listOf(1, null, 1, 2, 2),
            hasBarre = true
        )!!

        assertEquals(listOf(1, 2, 3, 3, 0), assignment.fingers)
        assertEquals(setOf(3), assignment.barres)
    }

    @Test
    fun rejectsFretworkShapeThatWouldRequireMoreThanFourFingers() {
        assertEquals(
            null,
            inferFretworkFingerAssignment(listOf(1, 2, 3, 4, 5), hasBarre = false)
        )
    }

    @Test
    fun doesNotMatchDifferentChordPitchClasses() {
        assertFalse(
            matchesFretworkIntervals(
                listOf(0, 2, 4, 7),
                ChordFormulaCatalog.major
            )
        )
        assertFalse(
            matchesFretworkIntervals(
                listOf(0, 2, 4, 7, 10),
                ChordFormulaCatalog.minor9
            )
        )
    }
}
