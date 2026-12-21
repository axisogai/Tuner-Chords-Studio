package com.tunerchords.studio.core.instruments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TuningStringMatcherTest {
    @Test
    fun identifiesTheSixthStringInStandardSixStringTuning() {
        val match = TuningStringMatcher.match(82.4069, TuningCatalog.guitar6Standard)

        assertNotNull(match)
        assertEquals(6, match!!.physicalStringNumber)
        assertEquals("E", match.noteName)
        assertEquals(2, match.octave)
        assertEquals(0.0, match.centsFromOpenString, 0.1)
    }

    @Test
    fun identifiesTheSeventhStringInDropA() {
        val match = TuningStringMatcher.match(55.0, TuningCatalog.guitar7DropA)

        assertNotNull(match)
        assertEquals(7, match!!.physicalStringNumber)
        assertEquals("A", match.noteName)
        assertEquals(1, match.octave)
    }

    @Test
    fun manualSelectionOnlyMatchesTheRequestedString() {
        val automatic = TuningStringMatcher.match(110.0, TuningCatalog.guitar6Standard)
        val selected = TuningStringMatcher.match(
            frequencyHz = 110.0,
            tuning = TuningCatalog.guitar6Standard,
            physicalStringNumber = 5
        )

        assertNotNull(automatic)
        assertEquals(5, automatic!!.physicalStringNumber)
        assertNotNull(selected)
        assertEquals(5, selected!!.physicalStringNumber)
        assertNull(
            TuningStringMatcher.match(
                frequencyHz = 110.0,
                tuning = TuningCatalog.guitar6Standard,
                physicalStringNumber = 1
            )
        )
    }

    @Test
    fun rejectsFrequencyFarFromAnyOpenString() {
        assertNull(TuningStringMatcher.match(100.0, TuningCatalog.guitar6Standard))
    }

    @Test
    fun respectsCustomReferenceFrequency() {
        val match = TuningStringMatcher.match(
            frequencyHz = 323.63,
            tuning = TuningCatalog.guitar6Standard,
            referenceA4Hz = 432.0
        )

        assertNotNull(match)
        assertEquals(1, match!!.physicalStringNumber)
        assertEquals("E", match.noteName)
        assertEquals(4, match.octave)
    }
}
