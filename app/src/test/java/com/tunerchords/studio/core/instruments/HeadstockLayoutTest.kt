package com.tunerchords.studio.core.instruments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeadstockLayoutTest {
    @Test
    fun sixStringThreeByThreeLayoutMapsEveryString() {
        val pegs = InstrumentCatalog.guitar6.courses.mapIndexed { index, course ->
            PegPlacement(
                physicalStringId = course.strings.single().id,
                normalizedX = if (index < 3) 0.2f else 0.8f,
                normalizedY = (index % 3 + 1) / 4f,
                side = if (index < 3) HeadstockSide.LEFT else HeadstockSide.RIGHT,
                orientation = PegOrientation.OUTWARD
            )
        }
        val layout = HeadstockLayout("3x3", "guitar-6", "3x3", pegs)

        assertTrue(layout.validateFor(InstrumentCatalog.guitar6).isEmpty())
        assertTrue(layout.isSymmetric)
    }

    @Test
    fun asymmetricCustomLayoutCanMapEightStrings() {
        val pegs = InstrumentCatalog.guitar8.courses.mapIndexed { index, course ->
            PegPlacement(
                physicalStringId = course.strings.single().id,
                normalizedX = if (index < 4) 0.2f else 0.8f,
                normalizedY = (index % 4 + 1) / 5f,
                side = if (index < 4) HeadstockSide.LEFT else HeadstockSide.RIGHT,
                orientation = PegOrientation.INWARD
            )
        }
        val layout = HeadstockLayout("custom-4x4", "guitar-8", "Custom", pegs)

        assertEquals(emptyList<String>(), layout.validateFor(InstrumentCatalog.guitar8))
    }

    @Test
    fun missingPegIsReported() {
        val layout = HeadstockLayout(
            id = "incomplete",
            instrumentId = "guitar-6",
            displayName = "Incomplete",
            pegs = listOf(
                PegPlacement("string-0", 0.5f, 0.5f, HeadstockSide.CENTER, PegOrientation.UP)
            )
        )

        assertTrue(layout.validateFor(InstrumentCatalog.guitar6).isNotEmpty())
    }
}
