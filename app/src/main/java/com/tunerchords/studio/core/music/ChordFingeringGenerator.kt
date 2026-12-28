package com.tunerchords.studio.core.music

import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.StringPitch
import com.tunerchords.studio.core.instruments.TuningDefinition

enum class FingeringDifficulty(val label: String, val explanation: String) {
    EASY("Fácil", "abertura curta, até três dedos e sem pestana"),
    INTERMEDIATE("Intermediária", "exige pestana, quatro dedos, abertura de três casas ou posição mais alta"),
    ADVANCED("Avançada", "abertura de quatro ou mais casas, posição muito alta ou múltiplas pestanas")
}

data class CourseFingering(
    val courseNumber: Int,
    /** null means muted; zero means open. */
    val fret: Int?,
    val noteNames: List<String>,
    val fingerNumber: Int = 0
)

data class ChordFingering(
    val courses: List<CourseFingering>,
    val coveredPitchClasses: Set<Int>,
    val soundingCourseCount: Int,
    val fretSpan: Int,
    val difficultyScore: Int,
    val baseFret: Int = 1,
    val barres: Set<Int> = emptySet(),
    val sourceLabel: String = "Cálculo teórico"
) {
    /** Low-to-high course notation, with x for muted courses. */
    val fretNotation: String
        get() = courses.joinToString(" ") { it.fret?.toString() ?: "x" }

    val usedFingerCount: Int
        get() = courses.mapNotNull { course ->
            course.fingerNumber.takeIf { course.fret != null && course.fret > 0 && it in 1..4 }
        }.distinct().size

    /** Heuristic estimate; it describes physical demands, not a guarantee of comfort. */
    val difficulty: FingeringDifficulty
        get() = when {
            fretSpan >= 4 || baseFret >= 8 || barres.size >= 2 -> FingeringDifficulty.ADVANCED
            barres.isNotEmpty() || usedFingerCount >= 4 || baseFret >= 5 || fretSpan >= 3 ->
                FingeringDifficulty.INTERMEDIATE
            else -> FingeringDifficulty.EASY
        }
}

/**
 * Generates practical, bounded chord voicings for the selected instrument and tuning.
 * Paired strings in one course always receive the same fret, including octave courses.
 */
object ChordFingeringGenerator {
    private const val MAX_VISITED_NODES = 300_000

    private val pitchClassByName = mapOf(
        "C♭" to 11, "C" to 0, "C♯" to 1, "D♭" to 1, "D" to 2, "D♯" to 3, "E♭" to 3,
        "E" to 4, "E♯" to 5, "F♭" to 4, "F" to 5, "F♯" to 6, "G♭" to 6, "G" to 7, "G♯" to 8,
        "A♭" to 8, "A" to 9, "A♯" to 10, "B♭" to 10, "B" to 11, "B♯" to 0
    )

    private fun normalizeNoteName(note: String): String {
        val trimmed = note.trim()
        if (trimmed.isEmpty()) return trimmed
        return when {
            trimmed.length == 1 -> trimmed
            trimmed[1] == '#' -> trimmed[0] + "♯" + trimmed.drop(2)
            trimmed[1] == 'b' -> trimmed[0] + "♭" + trimmed.drop(2)
            else -> trimmed
        }
    }

    private fun pitchClass(pitch: StringPitch): Int =
        pitchClassByName[normalizeNoteName(pitch.noteName)]
            ?: error("Unsupported pitch name: ${pitch.noteName}")

    private fun rootPitchClass(rootNote: String): Int =
        pitchClassByName[normalizeNoteName(rootNote)] ?: -1

    private data class CourseOption(
        val fret: Int?,
        val pitchClasses: Set<Int>,
        val noteNames: List<String>
    )

    fun generate(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        rootNote: String,
        formula: ChordFormula,
        maxFret: Int = 12,
        maxFretSpan: Int = 4,
        maxResults: Int = 12
    ): List<ChordFingering> {
        require(maxFret in 1..24)
        require(maxFretSpan in 1..maxFret)
        require(maxResults > 0)
        if (tuning.instrumentId != instrument.id ||
            tuning.physicalStringPitches.size != instrument.physicalStringCount
        ) return emptyList()

        val rootPc = rootPitchClass(rootNote)
        if (rootPc !in 0..11) return emptyList()
        val chordPcs = formula.intervals.map { (rootPc + it.semitones) % 12 }.toSet()
        val requiredPcs = if (formula.intervals.size <= 4) {
            chordPcs
        } else {
            buildSet {
                add(rootPc)
                formula.intervals.firstOrNull { it.degree == "3" || it.degree == "b3" }
                    ?.let { add((rootPc + it.semitones) % 12) }
                formula.intervals.firstOrNull {
                    it.degree.endsWith("7") || it.degree == "bb7"
                }?.let { add((rootPc + it.semitones) % 12) }
                highestChordExtension(formula)
                    ?.let { add((rootPc + it.semitones) % 12) }
            }
        }

        val flattenedPitches = instrument.courses
            .sortedBy { it.order }
            .flatMap { course -> course.strings.sortedBy { it.orderInCourse }.map { it.pitch } }
        // Course pitch metadata may be unset for configurable instruments such as
        // viola caipira. The selected tuning is the authoritative source of pitches.
        if (flattenedPitches.size != tuning.physicalStringPitches.size) {
            return emptyList()
        }

        var pitchIndex = 0
        val courseOptions = instrument.courses.sortedBy { it.order }.map { course ->
            val openPitches = course.strings.sortedBy { it.orderInCourse }.map {
                tuning.physicalStringPitches[pitchIndex++]
            }
            val options = mutableListOf(CourseOption(null, emptySet(), emptyList()))
            for (fret in 0..maxFret) {
                val pcs = openPitches.map { (pitchClass(it) + fret) % 12 }
                if (pcs.all { it in chordPcs }) {
                    options += CourseOption(
                        fret = fret,
                        pitchClasses = pcs.toSet(),
                        noteNames = pcs.map { pc -> noteNameForPitchClass(pc) }
                    )
                }
            }
            options
        }

        // Precompute the optimistic pitch-class coverage of each remaining suffix.
        // This avoids rebuilding lists and sets at every search node.
        val suffixPossiblePitchClasses = Array(courseOptions.size + 1) { emptySet<Int>() }
        for (index in courseOptions.indices.reversed()) {
            suffixPossiblePitchClasses[index] = suffixPossiblePitchClasses[index + 1] +
                courseOptions[index].flatMap { it.pitchClasses }
        }

        val minimumCourses = if (formula.family == ChordFamily.POWER) 2 else 3
        val results = mutableListOf<ChordFingering>()
        val chosen = mutableListOf<CourseOption>()
        var visited = 0

        fun search(index: Int, covered: Set<Int>, sounding: Int, minFret: Int, maxChosenFret: Int) {
            if (visited++ >= MAX_VISITED_NODES) return
            if (index == courseOptions.size) {
                if (sounding < minimumCourses || !covered.containsAll(requiredPcs)) return
                val fretted = chosen.mapNotNull { it.fret }.filter { it > 0 }
                val span = if (fretted.isEmpty()) 0 else fretted.max() - fretted.min()
                val fingeringPlan = assignFingers(chosen.map { it.fret }) ?: return
                val baseFret = fretted.minOrNull() ?: 1
                val usedFingers = fingeringPlan.fingers.filter { it in 1..4 }.distinct().size
                val score = fingeringDifficultyScore(
                    fretSpan = span,
                    baseFret = baseFret,
                    usedFingerCount = usedFingers,
                    barreCount = fingeringPlan.barres.size
                )
                val candidate = ChordFingering(
                    courses = chosen.mapIndexed { i, option ->
                        CourseFingering(
                            courseNumber = courseOptions.size - i,
                            fret = option.fret,
                            noteNames = option.noteNames,
                            fingerNumber = fingeringPlan.fingers[i]
                        )
                    },
                    coveredPitchClasses = covered,
                    soundingCourseCount = sounding,
                    fretSpan = span,
                    difficultyScore = score,
                    baseFret = baseFret,
                    barres = fingeringPlan.barres,
                    sourceLabel = "Gerada automaticamente · dificuldade estimada"
                )
                retainBestChordFingering(results, candidate, maxResults * 20)
                return
            }

            val remaining = courseOptions.size - index
            if (sounding + remaining < minimumCourses) return
            val possibleCoverage = covered + suffixPossiblePitchClasses[index]
            if (!possibleCoverage.containsAll(requiredPcs)) return

            for (option in courseOptions[index]) {
                val nextSounding = sounding + if (option.fret == null) 0 else 1
                val nextMin = if (option.fret == null) minFret else minOf(minFret, option.fret)
                val nextMax = if (option.fret == null) maxChosenFret else maxOf(maxChosenFret, option.fret)
                if (nextMin != Int.MAX_VALUE && nextMax - nextMin > maxFretSpan) continue
                chosen += option
                search(index + 1, covered + option.pitchClasses, nextSounding, nextMin, nextMax)
                chosen.removeAt(chosen.lastIndex)
                if (visited >= MAX_VISITED_NODES) break
            }
        }

        search(0, emptySet(), 0, Int.MAX_VALUE, 0)
        return rankChordFingerings(results, maxResults)
    }

    private data class FingerAssignment(val fingers: List<Int>, val barres: Set<Int>)

    /**
     * Assigns fingers in ascending fret order. A barre is used only for one
     * uninterrupted block of adjacent sounding courses at the same fret;
     * muted or open courses always break a barre.
     */
    private fun assignFingers(frets: List<Int?>): FingerAssignment? {
        val fingers = MutableList(frets.size) { 0 }
        val groups = mutableListOf<Pair<Int, List<Int>>>()
        var index = 0
        while (index < frets.size) {
            val fret = frets[index]
            if (fret == null || fret == 0) {
                index++
                continue
            }
            val indices = mutableListOf(index)
            var end = index
            while (end + 1 < frets.size && frets[end + 1] == fret) {
                end++
                indices += end
            }
            groups += fret to indices
            index = end + 1
        }

        val orderedGroups = groups.sortedWith(
            compareBy<Pair<Int, List<Int>>> { it.first }.thenBy { it.second.first() }
        )
        if (orderedGroups.size > 4) return null

        val barres = mutableSetOf<Int>()
        orderedGroups.forEachIndexed { groupIndex, (fret, courseIndices) ->
            val finger = groupIndex + 1
            courseIndices.forEach { fingers[it] = finger }
            if (courseIndices.size > 1) barres += finger
        }
        return FingerAssignment(fingers, barres)
    }

    private fun noteNameForPitchClass(pitchClass: Int): String =
        listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")[pitchClass]
}
