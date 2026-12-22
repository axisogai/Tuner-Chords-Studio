package com.tunerchords.studio.core.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FingeringDifficultyScoreTest {
    @Test
    fun scoresOpenPositionBelowEquivalentHighPosition() {
        val openPosition = fingeringDifficultyScore(
            fretSpan = 2, baseFret = 1, usedFingerCount = 3, barreCount = 0
        )
        val highPosition = fingeringDifficultyScore(
            fretSpan = 2, baseFret = 9, usedFingerCount = 3, barreCount = 0
        )

        assertTrue(openPosition < highPosition)
    }

    @Test
    fun scoresBarresAndAdditionalFingersConsistently() {
        val simple = fingeringDifficultyScore(1, 1, 2, 0)
        val fourFingerShape = fingeringDifficultyScore(1, 1, 4, 0)
        val barreShape = fingeringDifficultyScore(1, 1, 2, 1)
        val multipleBarres = fingeringDifficultyScore(1, 1, 2, 2)

        assertTrue(simple < fourFingerShape)
        assertTrue(simple < barreShape)
        assertTrue(barreShape < multipleBarres)
    }

    @Test
    fun clampsInvalidInputsToSafeRanges() {
        assertEquals(0, fingeringDifficultyScore(-1, 1, -3, -2))
        // One fret of span contributes 5 points; the finger count is clamped to four (12 points).
        assertEquals(17, fingeringDifficultyScore(1, 1, 8, 0))
    }
}
