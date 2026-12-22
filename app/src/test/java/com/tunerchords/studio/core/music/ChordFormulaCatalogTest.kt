package com.tunerchords.studio.core.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordFormulaCatalogTest {
    @Test
    fun catalogHasUniqueStableIdsAndOrderedIntervals() {
        assertEquals(ChordFormulaCatalog.all.size, ChordFormulaCatalog.all.map { it.id }.toSet().size)
        ChordFormulaCatalog.all.forEach { formula ->
            assertEquals(0, formula.intervals.first().semitones)
            assertTrue(formula.intervals.zipWithNext().all { (a, b) -> a.semitones < b.semitones })
        }
    }

    @Test
    fun commonTriadsHaveExpectedIntervals() {
        assertEquals(listOf(0, 4, 7), ChordFormulaCatalog.major.semitoneOffsets)
        assertEquals(listOf(0, 3, 7), ChordFormulaCatalog.minor.semitoneOffsets)
        assertEquals(listOf(0, 3, 6), ChordFormulaCatalog.diminished.semitoneOffsets)
        assertEquals(listOf(0, 4, 8), ChordFormulaCatalog.augmented.semitoneOffsets)
        assertEquals(listOf(0, 2, 7), ChordFormulaCatalog.sus2.semitoneOffsets)
        assertEquals(listOf(0, 5, 7), ChordFormulaCatalog.sus4.semitoneOffsets)
    }

    @Test
    fun seventhAndExtendedFormulasPreserveCompoundIntervals() {
        assertEquals(listOf(0, 4, 7, 10), ChordFormulaCatalog.dominant7.semitoneOffsets)
        assertEquals(listOf(0, 4, 7, 11), ChordFormulaCatalog.major7.semitoneOffsets)
        assertEquals(listOf(0, 3, 7, 10), ChordFormulaCatalog.minor7.semitoneOffsets)
        assertEquals(14, ChordFormulaCatalog.dominant9.intervals.last().semitones)
        assertEquals(17, ChordFormulaCatalog.minor11.intervals.last().semitones)
        assertEquals(21, ChordFormulaCatalog.dominant13.intervals.last().semitones)
    }

    @Test
    fun parsesCompleteChordSymbolsWithAccidentalsAndSuffixes() {
        assertEquals("C#", ChordSearchQuery.parse("C#")?.rootNote)
        assertEquals("Cb", ChordSearchQuery.parse("Cb")?.rootNote)
        assertEquals(ChordFormulaCatalog.augmented, ChordSearchQuery.parse("Caum")?.formula)
        assertEquals(ChordFormulaCatalog.augmented, ChordSearchQuery.parse("Caug")?.formula)
        assertEquals(ChordFormulaCatalog.add9, ChordSearchQuery.parse("Cadd9")?.formula)
        assertEquals(ChordFormulaCatalog.major9, ChordSearchQuery.parse("Cmaj9")?.formula)
        assertEquals(ChordFormulaCatalog.minor, ChordSearchQuery.parse("Cm")?.formula)
        assertEquals(null, ChordSearchQuery.parse("acorde maior"))
    }

    @Test
    fun supportsLookupAndSearchByNameOrSymbol() {
        assertNotNull(ChordFormulaCatalog.findById("m7b5"))
        assertTrue(ChordFormulaCatalog.search("7").contains(ChordFormulaCatalog.dominant7))
        assertTrue(ChordFormulaCatalog.search("menor").contains(ChordFormulaCatalog.minor))
        assertTrue(ChordFormulaCatalog.search("maj9").contains(ChordFormulaCatalog.major9))
        assertEquals(ChordFormulaCatalog.all, ChordFormulaCatalog.search(""))
    }

    @Test
    fun compactVoicingsPrioritizeHighestAvailableExtension() {
        assertEquals("9", highestChordExtension(ChordFormulaCatalog.dominant9)?.degree)
        assertEquals("11", highestChordExtension(ChordFormulaCatalog.minor11)?.degree)
        assertEquals("13", highestChordExtension(ChordFormulaCatalog.minor13)?.degree)
        assertEquals("13", highestChordExtension(ChordFormulaCatalog.dominant13)?.degree)
        assertEquals("#11", highestChordExtension(ChordFormulaCatalog.dominantSharp11)?.degree)
        assertEquals(null, highestChordExtension(ChordFormulaCatalog.major7))
    }
}
