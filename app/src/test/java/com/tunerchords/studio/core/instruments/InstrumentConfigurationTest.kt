package com.tunerchords.studio.core.instruments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstrumentConfigurationTest {
    @Test
    fun tuningPresetsMatchTheirInstrumentPhysicalStringCounts() {
        TuningCatalog.all.forEach { tuning ->
            val instrument = InstrumentCatalog.all.single { it.id == tuning.instrumentId }
            assertTrue("${tuning.id}: ${tuning.validateFor(instrument)}", tuning.validateFor(instrument).isEmpty())
        }
    }


    @Test
    fun sixStringGuitarIncludesTheRequestedEightTuningsWithCorrectNotes() {
        val tunings = TuningCatalog.forInstrument(InstrumentCatalog.guitar6)
        assertEquals(8, tunings.size)
        assertEquals(
            listOf("E", "A", "D", "G", "B", "E"),
            TuningCatalog.guitar6Standard.physicalStringPitches.map { it.noteName }
        )
        assertEquals(
            listOf("Eb", "Ab", "Db", "Gb", "Bb", "Eb"),
            TuningCatalog.guitar6EbStandard.displayNoteNames
        )
        assertEquals(
            listOf("C", "G", "C", "F", "A", "D"),
            TuningCatalog.guitar6DropC.physicalStringPitches.map { it.noteName }
        )
        assertEquals(
            listOf("D", "G", "D", "G", "B", "D"),
            TuningCatalog.guitar6OpenG.physicalStringPitches.map { it.noteName }
        )
        assertEquals(
            listOf("D", "A", "D", "F♯", "A", "D"),
            TuningCatalog.guitar6OpenD.physicalStringPitches.map { it.noteName }
        )
        assertEquals(
            listOf("D", "A", "D", "G", "A", "D"),
            TuningCatalog.guitar6Dadgad.physicalStringPitches.map { it.noteName }
        )
    }

    @Test
    fun sevenStringGuitarIncludesTheSixCommonTuningsWithCorrectNotes() {
        val tunings = TuningCatalog.forInstrument(InstrumentCatalog.guitar7)
        assertEquals(6, tunings.size)
        assertEquals(
            listOf("B", "E", "A", "D", "G", "B", "E"),
            TuningCatalog.guitar7Standard.physicalStringPitches.map { it.noteName }
        )
        assertEquals(
            listOf("A", "E", "A", "D", "G", "B", "E"),
            TuningCatalog.guitar7DropA.physicalStringPitches.map { it.noteName }
        )
        assertEquals(
            listOf("G♯", "D♯", "G♯", "C♯", "F♯", "A♯", "D♯"),
            TuningCatalog.guitar7DropGSharp.physicalStringPitches.map { it.noteName }
        )
        assertEquals(
            listOf("A", "D", "G", "C", "F", "A", "D"),
            TuningCatalog.guitar7AStandard.physicalStringPitches.map { it.noteName }
        )
        assertEquals(
            listOf("G", "D", "G", "C", "F", "A", "D"),
            TuningCatalog.guitar7DropG.physicalStringPitches.map { it.noteName }
        )
        assertEquals(
            listOf("B", "E", "A", "D", "G", "C", "F"),
            TuningCatalog.guitar7AllFourths.physicalStringPitches.map { it.noteName }
        )
    }

    @Test
    fun twelveStringTuningPreservesOctaveAndUnisonPairs() {
        val pitches = TuningCatalog.guitar12Standard.physicalStringPitches
        assertEquals(12, pitches.size)
        assertEquals(StringPitch("E", 2), pitches[0])
        assertEquals(StringPitch("E", 3), pitches[1])
        assertEquals(pitches[8], pitches[9])
        assertEquals(pitches[10], pitches[11])
    }

    @Test
    fun supportedHeadstockPresetsMatchPhysicalStringCount() {
        assertEquals(
            setOf(HeadstockPreset.THREE_BY_THREE, HeadstockPreset.FOUR_BY_TWO, HeadstockPreset.INLINE_6),
            HeadstockLayoutFactory.supportedPresets(InstrumentCatalog.guitar6).toSet()
        )
        assertTrue(HeadstockLayoutFactory.supportedPresets(InstrumentCatalog.guitar12).contains(HeadstockPreset.SIX_BY_SIX))
        assertTrue(HeadstockLayoutFactory.supportedPresets(InstrumentCatalog.violaCaipira).contains(HeadstockPreset.FIVE_BY_FIVE))
    }

    @Test
    fun generatedHeadstockMapsEveryPhysicalStringIncludingTwelveStringPairs() {
        InstrumentCatalog.all.forEach { instrument ->
            HeadstockLayoutFactory.supportedPresets(instrument).forEach { preset ->
                val layout = HeadstockLayoutFactory.create(instrument, preset)
                assertTrue("${instrument.id}/${preset.id}", layout.validateFor(instrument).isEmpty())
                assertEquals(instrument.physicalStringCount, layout.pegs.size)
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun incompatibleHeadstockPresetIsRejected() {
        HeadstockLayoutFactory.create(InstrumentCatalog.guitar8, HeadstockPreset.THREE_BY_THREE)
    }
}
