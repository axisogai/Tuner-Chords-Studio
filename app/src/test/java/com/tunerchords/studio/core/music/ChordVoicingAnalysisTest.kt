package com.tunerchords.studio.core.music

import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.TuningCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordVoicingAnalysisTest {
    private val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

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
    fun supportsEnharmonicRootsWithSharpsAndFlats() {
        val cases = listOf(
            "E#" to "F",
            "Fb" to "E",
            "B#" to "C"
        )

        cases.forEach { (root, bass) ->
            val info = ChordVoicingAnalyzer.analyze(
                fingering(bass), root, ChordFormulaCatalog.major
            )
            assertEquals("$root enharmonic root", ChordInversion.ROOT, info.inversion)
            assertEquals("$root enharmonic degree", "1", info.bassDegree)
        }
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

    @Test
    fun skipsMutedLowestCoursesAndReadsLowestStringOfAnOctaveCourse() {
        val shape = ChordFingering(
            courses = listOf(
                CourseFingering(6, null, listOf("C", "C")),
                CourseFingering(5, 0, listOf("E", "E")),
                CourseFingering(4, 2, listOf("A"))
            ),
            coveredPitchClasses = emptySet(),
            soundingCourseCount = 2,
            fretSpan = 2,
            difficultyScore = 10
        )

        val info = ChordVoicingAnalyzer.analyze(shape, "C", ChordFormulaCatalog.major)

        assertEquals("E", info.bassNote)
        assertEquals("3", info.bassDegree)
        assertEquals(ChordInversion.FIRST, info.inversion)
    }

    @Test
    fun doesNotSkipLowestSoundingCourseWhenItsNoteNameIsMissing() {
        val shape = ChordFingering(
            courses = listOf(
                CourseFingering(6, null, listOf("C")),
                CourseFingering(5, 0, emptyList()),
                CourseFingering(4, 2, listOf("C"))
            ),
            coveredPitchClasses = emptySet(),
            soundingCourseCount = 2,
            fretSpan = 2,
            difficultyScore = 10
        )

        val info = ChordVoicingAnalyzer.analyze(shape, "C", ChordFormulaCatalog.major)

        assertEquals(null, info.bassNote)
        assertEquals(null, info.bassDegree)
        assertEquals(ChordInversion.UNKNOWN, info.inversion)
    }

    @Test
    fun returnsUnknownWhenAllCoursesAreMuted() {
        val shape = ChordFingering(
            courses = listOf(
                CourseFingering(6, null, listOf("C")),
                CourseFingering(5, null, listOf("E")),
                CourseFingering(4, null, listOf("G"))
            ),
            coveredPitchClasses = emptySet(),
            soundingCourseCount = 0,
            fretSpan = 0,
            difficultyScore = 0
        )

        val info = ChordVoicingAnalyzer.analyze(shape, "C", ChordFormulaCatalog.major)

        assertEquals(null, info.bassNote)
        assertEquals(null, info.bassDegree)
        assertEquals(ChordInversion.UNKNOWN, info.inversion)
    }

    @Test
    fun classifiesEveryCatalogFormulaDegreeConsistently() {
        ChordFormulaCatalog.all.forEach { formula ->
            formula.intervals.forEach { interval ->
                val bass = noteNames[interval.semitones % 12]
                val expected = when (interval.degree) {
                    "1" -> ChordInversion.ROOT
                    "3", "b3" -> ChordInversion.FIRST
                    "5", "b5", "#5" -> ChordInversion.SECOND
                    "7", "b7", "bb7" -> ChordInversion.THIRD
                    else -> ChordInversion.OTHER
                }

                val info = ChordVoicingAnalyzer.analyze(
                    fingering(bass), "C", formula
                )

                assertEquals("${formula.id} with ${interval.degree} in bass", expected, info.inversion)
                assertEquals("${formula.id} bass degree", interval.degree, info.bassDegree)
            }
        }
    }

    @Test
    fun analyzesGeneratedBassDegreesAcrossAlternativeSixStringTunings() {
        val tunings = listOf(
            TuningCatalog.guitar6Standard,
            TuningCatalog.guitar6EbStandard,
            TuningCatalog.guitar6DropD,
            TuningCatalog.guitar6DStandard,
            TuningCatalog.guitar6DropC,
            TuningCatalog.guitar6OpenG,
            TuningCatalog.guitar6OpenD,
            TuningCatalog.guitar6Dadgad
        )
        val formulas = listOf(
            ChordFormulaCatalog.major,
            ChordFormulaCatalog.minor,
            ChordFormulaCatalog.dominant7,
            ChordFormulaCatalog.sus4,
            ChordFormulaCatalog.power
        )
        val pitchClassByName = mapOf(
            "C" to 0, "C♯" to 1, "D" to 2, "D♯" to 3, "E" to 4, "F" to 5,
            "F♯" to 6, "G" to 7, "G♯" to 8, "A" to 9, "A♯" to 10, "B" to 11
        )

        tunings.forEach { tuning ->
            formulas.forEach { formula ->
                val shapes = ChordFingeringGenerator.generate(
                    InstrumentCatalog.guitar6,
                    tuning,
                    "G",
                    formula,
                    maxResults = 3
                )
                assertTrue(
                    "Expected generated shapes for ${formula.id} in ${tuning.displayName}",
                    shapes.isNotEmpty()
                )
                shapes.forEach { shape ->
                    val actualBass = shape.courses.first { it.fret != null }
                        .noteNames.first()
                    val bassPc = pitchClassByName.getValue(actualBass)
                    val expectedInterval = formula.intervals.firstOrNull {
                        (7 + it.semitones) % 12 == bassPc
                    }
                    val info = ChordVoicingAnalyzer.analyze(shape, "G", formula)

                    assertEquals(
                        "${formula.id} in ${tuning.displayName}: bass note",
                        actualBass,
                        info.bassNote
                    )
                    assertEquals(
                        "${formula.id} in ${tuning.displayName}: bass degree",
                        expectedInterval?.degree,
                        info.bassDegree
                    )
                }
            }
        }
    }

    @Test
    fun generatesAndAnalyzesEveryCatalogFormulaAcrossEightTunings() {
        val tunings = listOf(
            TuningCatalog.guitar6Standard,
            TuningCatalog.guitar6EbStandard,
            TuningCatalog.guitar6DropD,
            TuningCatalog.guitar6DStandard,
            TuningCatalog.guitar6DropC,
            TuningCatalog.guitar6OpenG,
            TuningCatalog.guitar6OpenD,
            TuningCatalog.guitar6Dadgad
        )
        val pitchClassByName = mapOf(
            "C" to 0, "C♯" to 1, "D" to 2, "D♯" to 3, "E" to 4, "F" to 5,
            "F♯" to 6, "G" to 7, "G♯" to 8, "A" to 9, "A♯" to 10, "B" to 11
        )

        tunings.forEach { tuning ->
            ChordFormulaCatalog.all.forEach { formula ->
                val shapes = ChordFingeringGenerator.generate(
                    InstrumentCatalog.guitar6,
                    tuning,
                    "G",
                    formula,
                    maxResults = 1
                )
                assertTrue(
                    "No generated voicing for ${formula.id} in ${tuning.displayName}",
                    shapes.isNotEmpty()
                )

                shapes.forEach { shape ->
                    val bassNote = shape.courses.first { it.fret != null }.noteNames.first()
                    val bassPitchClass = pitchClassByName.getValue(bassNote)
                    val expectedDegree = formula.intervals.firstOrNull {
                        (7 + it.semitones) % 12 == bassPitchClass
                    }?.degree
                    val analysis = ChordVoicingAnalyzer.analyze(shape, "G", formula)

                    assertEquals(
                        "${formula.id} in ${tuning.displayName}: bass degree",
                        expectedDegree,
                        analysis.bassDegree
                    )
                }
            }
        }
    }
}
