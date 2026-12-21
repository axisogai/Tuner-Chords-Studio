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
