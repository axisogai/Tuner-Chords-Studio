package com.tunerchords.studio.core.music

/**
 * Shared heuristic used to rank generated and database-backed chord shapes.
 * Lower scores indicate fewer physical demands; this is not a human comfort rating.
 */
internal fun fingeringDifficultyScore(
    fretSpan: Int,
    baseFret: Int,
    usedFingerCount: Int,
    barreCount: Int
): Int =
    (fretSpan.coerceAtLeast(0) * 5) +
        (usedFingerCount.coerceIn(0, 4) * 3) +
        (barreCount.coerceAtLeast(0) * 9) +
        (maxOf(0, baseFret - 5) * 2)
