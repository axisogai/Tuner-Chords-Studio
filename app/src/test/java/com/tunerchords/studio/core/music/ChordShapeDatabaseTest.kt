package com.tunerchords.studio.core.music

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
