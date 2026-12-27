package com.tunerchords.studio.core.instruments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TuningCatalogTest {
    @Test
    fun violaCaipiraOffersTraditionalTuningsWithTenPhysicalStrings() {
        val tunings = TuningCatalog.forInstrument(InstrumentCatalog.violaCaipira)

        assertEquals(
            setOf(
                "Cebolão em Ré",
                "Cebolão em Mi",
                "Rio Abaixo",
                "Natural",
                "Boiadeira",
                "Rio Acima"
            ),
            tunings.map { it.displayName }.toSet()
        )
        assertEquals(6, tunings.size)
        tunings.forEach { tuning ->
            assertTrue(tuning.validateFor(InstrumentCatalog.violaCaipira).isEmpty())
            assertEquals(10, tuning.physicalStringPitches.size)
        }
    }

    @Test
    fun violaCebolaoTuningsKeepOctaveAndUnisonCoursesCorrectlyOrdered() {
        val d = TuningCatalog.violaCebolaoD.physicalStringPitches
        val e = TuningCatalog.violaCebolaoE.physicalStringPitches

        assertEquals(
            listOf("A2", "A3", "D3", "D4", "F♯3", "F♯4", "A3", "A3", "D4", "D4"),
            d.map { it.noteName + it.octave }
        )
        assertEquals(
            listOf("B2", "B3", "E3", "E4", "G♯3", "G♯4", "B3", "B3", "E4", "E4"),
            e.map { it.noteName + it.octave }
        )
        assertFalse(TuningCatalog.forInstrument(InstrumentCatalog.guitar6)
            .any { it.instrumentId == InstrumentCatalog.violaCaipira.id })
    }
}
