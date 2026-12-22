package com.tunerchords.studio.core.music

/**
 * Stable ranking shared by generated and database-backed chord shapes.
 * Lower estimated physical demand comes first; ties prefer more sounding courses,
 * then lower positions and a deterministic fret notation.
 */
internal val chordFingeringComparator: Comparator<ChordFingering> =
    compareBy<ChordFingering> { it.difficultyScore }
        .thenByDescending { it.soundingCourseCount }
        .thenBy { it.baseFret }
        .thenBy { it.fretNotation }

internal fun rankChordFingerings(
    candidates: Iterable<ChordFingering>,
    limit: Int
): List<ChordFingering> {
    require(limit > 0)
    return candidates
        .groupBy { it.fretNotation }
        .values
        .map { duplicates -> duplicates.minWith(chordFingeringComparator) }
        .sortedWith(chordFingeringComparator)
        .take(limit)
}

/** Keeps a bounded, already sorted set without letting traversal order decide the winners. */
internal fun retainBestChordFingering(
    ranked: MutableList<ChordFingering>,
    candidate: ChordFingering,
    limit: Int
) {
    require(limit > 0)
    val existing = ranked.indexOfFirst { it.fretNotation == candidate.fretNotation }
    if (existing >= 0) {
        if (chordFingeringComparator.compare(candidate, ranked[existing]) >= 0) return
        ranked.removeAt(existing)
    }
    var low = 0
    var high = ranked.size
    while (low < high) {
        val middle = (low + high) ushr 1
        if (chordFingeringComparator.compare(ranked[middle], candidate) <= 0) {
            low = middle + 1
        } else {
            high = middle
        }
    }
    ranked.add(low, candidate)
    if (ranked.size > limit) ranked.removeAt(ranked.lastIndex)
}
