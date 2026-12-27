package com.tunerchords.studio.core.music

import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.StringPitch
import com.tunerchords.studio.core.instruments.TuningCatalog
import com.tunerchords.studio.core.instruments.TuningDefinition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordFingeringGeneratorTest {
    @Test
    fun generatesPlayableSixStringCMajorShapes() {
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar6,
            TuningCatalog.guitar6Standard,
            "C",
            ChordFormulaCatalog.major
        )
        assertTrue("Expected at least one C major fingering", shapes.isNotEmpty())
        shapes.forEach { shape ->
            assertTrue(shape.soundingCourseCount >= 3)
            assertTrue(shape.fretSpan <= 4)
            assertEquals(6, shape.courses.size)
            assertTrue(shape.coveredPitchClasses.containsAll(setOf(0, 4, 7)))
        }
    }

    @Test
    fun generatedNotesNeverFallOutsideTheRequestedChord() {
        val formula = ChordFormulaCatalog.minor7
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar6,
            TuningCatalog.guitar6DropD,
            "D",
            formula
        )
        val allowed = formula.semitoneOffsets.map { (2 + it) % 12 }.toSet()
        assertTrue(shapes.isNotEmpty())
        shapes.forEach { shape ->
            assertTrue(shape.coveredPitchClasses.all { it in allowed })
        }
    }

    @Test
    fun twelveStringCoursesAlwaysShareOneFretAcrossTheirPairedStrings() {
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar12,
            TuningCatalog.guitar12Standard,
            "G",
            ChordFormulaCatalog.major
        )
        assertTrue(shapes.isNotEmpty())
        shapes.forEach { shape ->
            assertEquals(6, shape.courses.size)
            assertEquals(6, shape.courses.map { it.courseNumber }.distinct().size)
            assertTrue(shape.courses.all { it.noteNames.size == 2 || it.fret == null })
        }
    }

    @Test
    fun twelveStringChordNotesStayMappedToEachPhysicalStringInItsCourse() {
        val instrument = InstrumentCatalog.guitar12
        val tuning = TuningCatalog.guitar12Standard
        val shapes = ChordFingeringGenerator.generate(
            instrument,
            tuning,
            "G",
            ChordFormulaCatalog.major
        )
        val pitchClassByName = mapOf(
            "C" to 0, "C♯" to 1, "D" to 2, "D♯" to 3, "E" to 4, "F" to 5,
            "F♯" to 6, "G" to 7, "G♯" to 8, "A" to 9, "A♯" to 10, "B" to 11
        )

        assertTrue(shapes.isNotEmpty())
        shapes.forEach { shape ->
            var physicalIndex = 0
            instrument.courses.sortedBy { it.order }.forEachIndexed { courseIndex, definition ->
                val physicalPitches = definition.strings
                    .sortedBy { it.orderInCourse }
                    .map { tuning.physicalStringPitches[physicalIndex++] }
                val fingering = shape.courses[courseIndex]
                if (fingering.fret != null) {
                    val expectedPitchClasses = physicalPitches.map {
                        (pitchClassByName.getValue(it.noteName) + fingering.fret) % 12
                    }.toSet()
                    val actualPitchClasses = fingering.noteNames
                        .map { pitchClassByName.getValue(it) }
                        .toSet()
                    assertEquals(expectedPitchClasses, actualPitchClasses)
                    assertEquals(physicalPitches.size, fingering.noteNames.size)
                }
            }
            assertEquals(tuning.physicalStringPitches.size, physicalIndex)
        }
    }

    @Test
    fun configuredViolaCaipiraTemplateGeneratesFiveDoubleCourseVoicings() {
        val instrument = InstrumentCatalog.violaCaipira
        // Synthetic test tuning only: the product template intentionally has no
        // default viola tuning until the user chooses one.
        val tuning = TuningDefinition(
            id = "test-viola-configured",
            instrumentId = instrument.id,
            displayName = "Afinação sintética de teste",
            physicalStringPitches = listOf(
                StringPitch("E", 2), StringPitch("E", 3),
                StringPitch("A", 2), StringPitch("A", 3),
                StringPitch("D", 3), StringPitch("D", 4),
                StringPitch("G", 3), StringPitch("G", 4),
                StringPitch("B", 3), StringPitch("B", 3)
            )
        )

        val shapes = ChordFingeringGenerator.generate(
            instrument,
            tuning,
            "G",
            ChordFormulaCatalog.major
        )

        assertTrue("Expected generated viola caipira voicings", shapes.isNotEmpty())
        shapes.forEach { shape ->
            assertEquals(5, shape.courses.size)
            assertTrue(shape.courses.all { it.noteNames.size == 2 || it.fret == null })
            assertTrue(shape.coveredPitchClasses.containsAll(setOf(7, 11, 2)))
        }
    }

    @Test
    fun ukuleleFingeringsUseItsFourPhysicalCourses() {
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.ukulele,
            TuningCatalog.ukuleleHighG,
            "C",
            ChordFormulaCatalog.major
        )
        assertTrue(shapes.isNotEmpty())
        assertTrue(shapes.all { it.courses.size == 4 })
    }

    @Test
    fun generatedSixStringShapesIncludeFingerAssignmentsAndRespectFourFingerLimit() {
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar6,
            TuningCatalog.guitar6Standard,
            "G",
            ChordFormulaCatalog.major
        )
        assertTrue(shapes.isNotEmpty())
        shapes.forEach { shape ->
            assertTrue(shape.courses.all { it.fret == null || it.fret == 0 || it.fingerNumber in 1..4 })
            assertTrue(shape.barres.all { it in 1..4 })
        }
    }

    @Test
    fun fingersFollowAscendingFretOrderAndBarresNeverCrossMutedCourses() {
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar6,
            TuningCatalog.guitar6Standard,
            "G",
            ChordFormulaCatalog.major
        )
        assertTrue(shapes.isNotEmpty())
        shapes.forEach { shape ->
            val frettedGroups = shape.courses
                .filter { it.fret != null && it.fret > 0 }
                .groupBy { it.fingerNumber }
            val fingerFrets = frettedGroups.mapValues { (_, courses) ->
                assertEquals(1, courses.map { it.fret }.distinct().size)
                courses.first().fret!!
            }
            val ordered = fingerFrets.entries.sortedBy { it.value }
            assertEquals(ordered.map { it.key }.sorted(), ordered.map { it.key })
            shape.barres.forEach { finger ->
                val indices = shape.courses.indices.filter {
                    shape.courses[it].fingerNumber == finger
                }
                assertTrue(indices.size >= 2)
                assertEquals((indices.first()..indices.last()).toList(), indices)
                assertTrue(indices.all { shape.courses[it].fret == shape.courses[indices.first()].fret })
            }
        }
    }

    @Test
    fun supportsSevenAndEightCourseInstruments() {
        val seven = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar7,
            TuningCatalog.guitar7Standard,
            "G",
            ChordFormulaCatalog.major
        )
        val eight = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar8,
            TuningCatalog.guitar8Standard,
            "G",
            ChordFormulaCatalog.major
        )
        assertTrue("Expected seven-course voicings", seven.isNotEmpty())
        assertTrue("Expected eight-course voicings", eight.isNotEmpty())
        assertTrue(seven.all { it.courses.size == 7 })
        assertTrue(eight.all { it.courses.size == 8 })
    }

    @Test
    fun sevenAndEightStringChordNotesStayMappedToTheirOwnCourses() {
        val cases = listOf(
            InstrumentCatalog.guitar7 to TuningCatalog.guitar7Standard,
            InstrumentCatalog.guitar8 to TuningCatalog.guitar8Standard
        )
        val allowedNotes = setOf("G", "B", "D")

        cases.forEach { (instrument, tuning) ->
            val shapes = ChordFingeringGenerator.generate(
                instrument,
                tuning,
                "G",
                ChordFormulaCatalog.major
            )
            assertTrue("Expected ${instrument.displayName} voicings", shapes.isNotEmpty())
            shapes.forEach { shape ->
                assertEquals(instrument.courses.size, shape.courses.size)
                assertEquals(
                    instrument.courses.size,
                    shape.courses.map { it.courseNumber }.distinct().size
                )
                val pitchClassByName = mapOf(
                    "C" to 0, "C♯" to 1, "D" to 2, "D♯" to 3, "E" to 4, "F" to 5,
                    "F♯" to 6, "G" to 7, "G♯" to 8, "A" to 9, "A♯" to 10, "B" to 11
                )
                var physicalIndex = 0
                shape.courses.forEachIndexed { courseIndex, course ->
                    assertTrue(course.noteNames.all { it in allowedNotes })
                    val physicalStrings = instrument.courses.sortedBy { it.order }[courseIndex]
                        .strings.sortedBy { it.orderInCourse }
                    val openPitches = physicalStrings.map {
                        tuning.physicalStringPitches[physicalIndex++]
                    }
                    if (course.fret != null) {
                        val expected = openPitches.map {
                            (pitchClassByName.getValue(it.noteName) + course.fret) % 12
                        }.toSet()
                        assertEquals(
                            expected,
                            course.noteNames.map { pitchClassByName.getValue(it) }.toSet()
                        )
                    }
                }
                assertEquals(tuning.physicalStringPitches.size, physicalIndex)
            }
        }
    }

    @Test
    fun powerChordsCanUseTwoSoundingCourses() {
        val shapes = ChordFingeringGenerator.generate(
            InstrumentCatalog.guitar6,
            TuningCatalog.guitar6Standard,
            "E",
            ChordFormulaCatalog.power
        )
        assertTrue(shapes.isNotEmpty())
        assertTrue(shapes.all { it.soundingCourseCount >= 2 })
    }

    @Test
    fun difficultyEstimateUsesStretchPositionFingerCountAndBarres() {
        val easy = ChordFingering(
            courses = listOf(CourseFingering(1, 1, listOf("F"), 1)),
            coveredPitchClasses = setOf(0, 4, 7),
            soundingCourseCount = 3,
            fretSpan = 2,
            difficultyScore = 0,
            baseFret = 1
        )
        assertEquals(FingeringDifficulty.EASY, easy.difficulty)

        assertEquals(
            FingeringDifficulty.INTERMEDIATE,
            easy.copy(barres = setOf(1)).difficulty
        )
        assertEquals(
            FingeringDifficulty.INTERMEDIATE,
            easy.copy(courses = listOf(
                CourseFingering(1, 1, listOf("F"), 1),
                CourseFingering(2, 2, listOf("A"), 2),
                CourseFingering(3, 3, listOf("C"), 3),
                CourseFingering(4, 3, listOf("F"), 4)
            )).difficulty
        )
        assertEquals(FingeringDifficulty.INTERMEDIATE, easy.copy(fretSpan = 3).difficulty)
        assertEquals(FingeringDifficulty.INTERMEDIATE, easy.copy(baseFret = 5).difficulty)
        assertEquals(FingeringDifficulty.ADVANCED, easy.copy(fretSpan = 4).difficulty)
        assertEquals(FingeringDifficulty.ADVANCED, easy.copy(baseFret = 8).difficulty)
        assertEquals(FingeringDifficulty.ADVANCED, easy.copy(barres = setOf(1, 2)).difficulty)
    }


    @Test
    fun generatesErgonomicallyClassifiedShapesAcrossSixStringTunings() {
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
        tunings.forEach { tuning ->
            val shapes = ChordFingeringGenerator.generate(
                InstrumentCatalog.guitar6,
                tuning,
                "G",
                ChordFormulaCatalog.major,
                maxResults = 8
            )
            assertTrue("Expected G major shapes for ${tuning.displayName}", shapes.isNotEmpty())
            shapes.forEach { shape ->
                assertTrue(shape.courses.all {
                    it.fret == null || it.fret == 0 || it.fingerNumber in 1..4
                })
                assertTrue(shape.barres.all { it in 1..4 })
            }
        }
    }

    @Test
    fun validatesFingerAssignmentsAcrossChordQualitiesAndSixStringTunings() {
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
        val rootPitchClass = 7 // G

        tunings.forEach { tuning ->
            formulas.forEach { formula ->
                val shapes = ChordFingeringGenerator.generate(
                    InstrumentCatalog.guitar6,
                    tuning,
                    "G",
                    formula,
                    maxResults = 4
                )
                assertTrue(
                    "Expected ${formula.id} shapes in ${tuning.displayName}",
                    shapes.isNotEmpty()
                )
                val allowedPitchClasses = formula.semitoneOffsets
                    .map { (rootPitchClass + it) % 12 }
                    .toSet()

                shapes.forEach { shape ->
                    assertEquals(6, shape.courses.size)
                    assertTrue(shape.soundingCourseCount >= if (formula.family == ChordFamily.POWER) 2 else 3)
                    assertTrue(shape.coveredPitchClasses.all { it in allowedPitchClasses })
                    assertTrue(shape.usedFingerCount in 0..4)
                    assertTrue(shape.difficultyScore >= 0)
                    assertTrue(shape.courses.all {
                        it.fret == null || it.fret == 0 || it.fingerNumber in 1..4
                    })

                    shape.barres.forEach { finger ->
                        val indices = shape.courses.indices.filter {
                            shape.courses[it].fingerNumber == finger
                        }
                        assertTrue("A barre must cover at least two courses", indices.size >= 2)
                        assertEquals((indices.first()..indices.last()).toList(), indices)
                        assertTrue(indices.all { index ->
                            shape.courses[index].fret != null && shape.courses[index].fret!! > 0
                        })
                        assertEquals(
                            1,
                            indices.map { shape.courses[it].fret }.distinct().size
                        )
                    }
                }
            }
        }
    }

    @Test
    fun extendedVoicingsRetainRootThirdSeventhAndHighestExtension() {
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
            ChordFormulaCatalog.dominant9,
            ChordFormulaCatalog.major9,
            ChordFormulaCatalog.minor9,
            ChordFormulaCatalog.minor11,
            ChordFormulaCatalog.dominantSharp11,
            ChordFormulaCatalog.dominant13,
            ChordFormulaCatalog.major13,
            ChordFormulaCatalog.minor13
        )
        val rootPitchClass = 7 // G

        tunings.forEach { tuning ->
            formulas.forEach { formula ->
                val requiredPitchClasses = buildSet {
                    add(rootPitchClass)
                    formula.intervals.firstOrNull {
                        it.degree == "3" || it.degree == "b3"
                    }?.let { add((rootPitchClass + it.semitones) % 12) }
                    formula.intervals.firstOrNull {
                        it.degree.endsWith("7") || it.degree == "bb7"
                    }?.let { add((rootPitchClass + it.semitones) % 12) }
                    highestChordExtension(formula)
                        ?.let { add((rootPitchClass + it.semitones) % 12) }
                }
                val shapes = ChordFingeringGenerator.generate(
                    InstrumentCatalog.guitar6,
                    tuning,
                    "G",
                    formula,
                    maxResults = 4
                )

                assertTrue(
                    "Expected ${formula.id} in ${tuning.displayName}",
                    shapes.isNotEmpty()
                )
                shapes.forEach { shape ->
                    assertTrue(
                        "${formula.id} in ${tuning.displayName} misses a required tone",
                        shape.coveredPitchClasses.containsAll(requiredPitchClasses)
                    )
                }
            }
        }
    }

    @Test
    fun rejectsInstrumentAndTuningMismatch() {
        assertFalse(
            ChordFingeringGenerator.generate(
                InstrumentCatalog.guitar6,
                TuningCatalog.guitar7Standard,
                "C",
                ChordFormulaCatalog.major
            ).isNotEmpty()
        )
    }
}
