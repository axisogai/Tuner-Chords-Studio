package com.tunerchords.studio.core.instruments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.pow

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

    @Test
    fun twelveStringOctavePairsAreIdentifiedAsSeparatePhysicalStrings() {
        val lowE = TuningStringMatcher.match(82.4069, TuningCatalog.guitar12Standard)
        val highE = TuningStringMatcher.match(164.8138, TuningCatalog.guitar12Standard)

        assertNotNull(lowE)
        assertNotNull(highE)
        assertEquals(12, lowE!!.physicalStringNumber)
        assertEquals(listOf(12), lowE.equivalentPhysicalStringNumbers)
        assertEquals(11, highE!!.physicalStringNumber)
        assertEquals(listOf(11), highE.equivalentPhysicalStringNumbers)
    }

    @Test
    fun twelveStringUnisonPairsAreReportedAsAmbiguousRatherThanInventingAString() {
        val match = TuningStringMatcher.match(246.9417, TuningCatalog.guitar12Standard)

        assertNotNull(match)
        assertEquals(4, match!!.physicalStringNumber)
        assertEquals(listOf(3, 4), match.equivalentPhysicalStringNumbers.sorted())
    }

    @Test
    fun manualSelectionResolvesWhichMemberOfAUnisonPairIsBeingFollowed() {
        val selected = TuningStringMatcher.match(
            frequencyHz = 246.9417,
            tuning = TuningCatalog.guitar12Standard,
            physicalStringNumber = 3
        )

        assertNotNull(selected)
        assertEquals(3, selected!!.physicalStringNumber)
        assertEquals(listOf(3), selected.equivalentPhysicalStringNumbers)
    }

    @Test
    fun everyConfiguredTuningCanMapItsPhysicalStringsToOpenFrequencies() {
        TuningCatalog.all.forEach { tuning ->
            tuning.physicalStringPitches.forEachIndexed { index, pitch ->
                val midi = (pitch.octave + 1) * 12 + mapOf(
                    "C" to 0, "C♯" to 1, "D" to 2, "D♯" to 3, "E" to 4, "F" to 5,
                    "F♯" to 6, "G" to 7, "G♯" to 8, "A" to 9, "A♯" to 10, "B" to 11
                ).getValue(pitch.noteName)
                val frequency = 440.0 * 2.0.pow((midi - 69) / 12.0)
                val number = tuning.physicalStringPitches.size - index
                val match = TuningStringMatcher.match(
                    frequencyHz = frequency,
                    tuning = tuning,
                    physicalStringNumber = number
                )
                assertNotNull("${tuning.id}: ${number}ª corda", match)
                assertEquals(number, match!!.physicalStringNumber)
            }
        }
    }

}
