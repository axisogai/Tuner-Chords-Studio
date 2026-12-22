package com.tunerchords.studio.core.music

import org.junit.Assert.assertEquals
import org.junit.Test

class ChordVoicingAnalysisTest {
    private fun fingering(bass: String) = ChordFingering(
        courses = listOf(
            CourseFingering(6, 0, listOf(bass)),
            CourseFingering(5, 3, listOf("C")),
            CourseFingering(4, 2, listOf("E"))
        ),
        coveredPitchClasses = emptySet(),
        soundingCourseCount = 3,
        fretSpan = 2,
        difficultyScore = 10
    )

    @Test
    fun identifiesRootPosition() {
        val info = ChordVoicingAnalyzer.analyze(
            fingering("C"), "C", ChordFormulaCatalog.major
        )
        assertEquals(ChordInversion.ROOT, info.inversion)
        assertEquals("1", info.bassDegree)
    }

    @Test
    fun identifiesFirstInversionFromThirdInBass() {
        val info = ChordVoicingAnalyzer.analyze(
            fingering("E"), "C", ChordFormulaCatalog.major
        )
        assertEquals(ChordInversion.FIRST, info.inversion)
        assertEquals("3", info.bassDegree)
    }

    @Test
    fun identifiesSecondInversionFromFifthInBass() {
        val info = ChordVoicingAnalyzer.analyze(
            fingering("G"), "C", ChordFormulaCatalog.major
        )
        assertEquals(ChordInversion.SECOND, info.inversion)
        assertEquals("5", info.bassDegree)
    }

    @Test
    fun identifiesThirdInversionForSeventhChord() {
        val info = ChordVoicingAnalyzer.analyze(
            fingering("B"), "C", ChordFormulaCatalog.major7
        )
        assertEquals(ChordInversion.THIRD, info.inversion)
        assertEquals("7", info.bassDegree)
    }

    @Test
    fun labelsAddedNinthInBassAsAlternateBassRatherThanTriadInversion() {
        val info = ChordVoicingAnalyzer.analyze(
            fingering("D"), "C", ChordFormulaCatalog.add9
        )
        assertEquals(ChordInversion.OTHER, info.inversion)
        assertEquals("9", info.bassDegree)
    }

    @Test
    fun supportsCbAsEnharmonicBRoot() {
        val info = ChordVoicingAnalyzer.analyze(
            fingering("B"), "Cb", ChordFormulaCatalog.major
        )
        assertEquals(ChordInversion.ROOT, info.inversion)
    }

    @Test
    fun supportsFlatRootNames() {
        val info = ChordVoicingAnalyzer.analyze(
            fingering("D"), "Bb", ChordFormulaCatalog.major
        )
        assertEquals(ChordInversion.FIRST, info.inversion)
    }

    @Test
    fun suspendedSecondInBassIsNotMisclassifiedAsFirstInversion() {
        val info = ChordVoicingAnalyzer.analyze(
            fingering("D"), "C", ChordFormulaCatalog.sus2
        )
        assertEquals(ChordInversion.OTHER, info.inversion)
        assertEquals("2", info.bassDegree)
    }

    @Test
    fun suspendedFourthInBassIsNotMisclassifiedAsFirstInversion() {
        val info = ChordVoicingAnalyzer.analyze(
            fingering("F"), "C", ChordFormulaCatalog.sus4
        )
        assertEquals(ChordInversion.OTHER, info.inversion)
        assertEquals("4", info.bassDegree)
    }
}
