package com.tunerchords.studio.core.instruments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstrumentCatalogTest {
    @Test
    fun guitarCatalogCoversSixSevenAndEightStrings() {
        assertEquals(6, InstrumentCatalog.guitar6.physicalStringCount)
        assertEquals(7, InstrumentCatalog.guitar7.physicalStringCount)
        assertEquals(8, InstrumentCatalog.guitar8.physicalStringCount)
    }

    @Test
    fun twelveStringGuitarUsesSixCoursesAndTwelvePhysicalStrings() {
        val instrument = InstrumentCatalog.guitar12

        assertEquals(6, instrument.courses.size)
        assertEquals(12, instrument.physicalStringCount)
        assertEquals(4, instrument.courses.count { it.relation == StringRelation.OCTAVE })
        assertEquals(2, instrument.courses.count { it.relation == StringRelation.UNISON })
    }

    @Test
    fun violaCaipiraTemplateHasFiveCoursesAndTenUnconfiguredStrings() {
        val instrument = InstrumentCatalog.violaCaipira

        assertEquals(5, instrument.courses.size)
        assertEquals(10, instrument.physicalStringCount)
        assertTrue(instrument.courses.flatMap { it.strings }.all { it.pitch == null })
    }
}
