package com.tunerchords.studio.core.music

import org.junit.Assert.assertEquals
import org.junit.Test

class ChordFingeringRankingTest {
    private fun shape(
        notation: List<Int?>,
        score: Int,
        sounding: Int,
        baseFret: Int = 1
    ) = ChordFingering(
        courses = notation.mapIndexed { index, fret ->
            CourseFingering(index + 1, fret, emptyList())
        },
        coveredPitchClasses = emptySet(),
        soundingCourseCount = sounding,
        fretSpan = 0,
        difficultyScore = score,
        baseFret = baseFret
    )

    @Test
    fun boundedRetentionKeepsBestCandidatesRegardlessOfTraversalOrder() {
        val hard = shape(listOf(8, 8, 8), score = 40, sounding = 3)
        val medium = shape(listOf(4, 4, 4), score = 20, sounding = 3)
        val easy = shape(listOf(0, 2, 2), score = 5, sounding = 3)
        val ranked = mutableListOf<ChordFingering>()

        listOf(hard, medium, easy).forEach {
            retainBestChordFingering(ranked, it, limit = 2)
        }

        assertEquals(listOf(easy.fretNotation, medium.fretNotation), ranked.map { it.fretNotation })
    }

    @Test
    fun rankingUsesSoundingCoursesAndPositionAsStableTieBreakers() {
        val fewerCourses = shape(listOf(1, 1, null), score = 10, sounding = 2, baseFret = 1)
        val moreCourses = shape(listOf(1, 1, 1), score = 10, sounding = 3, baseFret = 1)
        val higherPosition = shape(listOf(5, 5, 5), score = 10, sounding = 3, baseFret = 5)

        val ranked = rankChordFingerings(
            listOf(higherPosition, fewerCourses, moreCourses),
            limit = 3
        )

        assertEquals(
            listOf(moreCourses.fretNotation, higherPosition.fretNotation, fewerCourses.fretNotation),
            ranked.map { it.fretNotation }
        )
    }

    @Test
    fun rankingUsesFretNotationForFullyTiedCandidates() {
        val later = shape(listOf(2, 2, 2), score = 7, sounding = 3, baseFret = 1)
        val earlier = shape(listOf(1, 1, 1), score = 7, sounding = 3, baseFret = 1)

        val ranked = rankChordFingerings(listOf(later, earlier), limit = 2)

        assertEquals(
            listOf(earlier.fretNotation, later.fretNotation),
            ranked.map { it.fretNotation }
        )
    }

    @Test
    fun boundedRetentionDoesNotKeepDuplicateFretNotations() {
        val original = shape(listOf(1, 2, 3), score = 12, sounding = 3)
        val duplicate = shape(listOf(1, 2, 3), score = 8, sounding = 3)
        val ranked = mutableListOf<ChordFingering>()

        retainBestChordFingering(ranked, original, limit = 4)
        retainBestChordFingering(ranked, duplicate, limit = 4)

        assertEquals(1, ranked.size)
        assertEquals(8, ranked.single().difficultyScore)
    }

    @Test
    fun batchRankingKeepsBestDuplicateRegardlessOfInputOrder() {
        val harder = shape(listOf(1, 2, 3), score = 15, sounding = 3)
        val easier = shape(listOf(1, 2, 3), score = 6, sounding = 3)
        val other = shape(listOf(0, 2, 3), score = 9, sounding = 3)

        listOf(
            listOf(harder, easier, other),
            listOf(easier, other, harder),
            listOf(other, harder, easier)
        ).forEach { candidates ->
            val ranked = rankChordFingerings(candidates, limit = 3)
            assertEquals(2, ranked.size)
            assertEquals(6, ranked.first { it.fretNotation == harder.fretNotation }.difficultyScore)
        }
    }
}
