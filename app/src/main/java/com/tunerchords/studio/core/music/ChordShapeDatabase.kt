package com.tunerchords.studio.core.music

import android.content.Context
import org.json.JSONObject
import org.json.JSONArray
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.InstrumentFamily
import com.tunerchords.studio.core.instruments.StringPitch
import com.tunerchords.studio.core.instruments.TuningDefinition

/**
 * Estimates finger placement for Fretwork shapes, whose source records frets and
 * whether a barre is used but does not provide individual finger numbers.
 * The source-identified barre stays on the lowest fret; adjacent repeated frets
 * can form additional partial barres when that is the economical assignment.
 */
internal data class FretworkFingerAssignment(
    val fingers: List<Int>,
    val barres: Set<Int>
)

internal fun inferFretworkFingerAssignment(
    frets: List<Int?>,
    hasBarre: Boolean
): FretworkFingerAssignment? {
    val fingers = MutableList(frets.size) { 0 }
    val barres = mutableSetOf<Int>()
    val baseFret = frets.filterNotNull().filter { it > 0 }.minOrNull()
        ?: return FretworkFingerAssignment(fingers, emptySet())
    var nextFinger = 1

    // A source barre may span higher-fretted courses, but it cannot press
    // across an open or muted course without changing that course's sound.
    val barreSegments = mutableListOf<List<Int>>()
    if (hasBarre) {
        var index = 0
        while (index < frets.size) {
            if (frets[index] == null || frets[index] == 0) {
                index++
                continue
            }
            val segment = mutableListOf<Int>()
            while (index < frets.size && frets[index] != null && frets[index] != 0) {
                if (frets[index] == baseFret) segment += index
                index++
            }
            if (segment.size >= 2) barreSegments += segment
        }
    }

    val barreCourses = barreSegments.flatten().toSet()
    barreSegments.forEach { courses ->
        if (nextFinger > 4) return null
        courses.forEach { fingers[it] = nextFinger }
        barres += nextFinger
        nextFinger++
    }

    val groups = mutableListOf<Pair<Int, List<Int>>>()
    var index = 0
    while (index < frets.size) {
        val fret = frets[index]
        if (fret == null || fret <= 0 || index in barreCourses) {
            index++
            continue
        }
        val courses = mutableListOf(index)
        var end = index
        while (end + 1 < frets.size &&
            frets[end + 1] == fret &&
            end + 1 !in barreCourses
        ) {
            end++
            courses += end
        }
        groups += fret to courses
        index = end + 1
    }

    groups.sortedWith(compareBy<Pair<Int, List<Int>>> { it.first }.thenBy { it.second.first() })
        .forEach { (_, courses) ->
            if (nextFinger > 4) return null
            courses.forEach { fingers[it] = nextFinger }
            if (courses.size > 1) barres += nextFinger
            nextFinger++
        }
    return FretworkFingerAssignment(fingers, barres)
}

/** Fretwork stores interval classes (0..11); chord formulas may use compound degrees (9, 11, 13). */
internal fun matchesFretworkIntervals(chordIntervals: List<Int>, formula: ChordFormula): Boolean {
    val sourcePitchClasses = chordIntervals.map { it % 12 }.toSet()
    val formulaPitchClasses = formula.semitoneOffsets.map { it % 12 }.toSet()
    return sourcePitchClasses == formulaPitchClasses
}

/**
 * Bundled, offline chord voicings adapted from tombatossals/chords-db (MIT).
 * Database diagrams are used only when their standard tuning matches the selected
 * instrument course-for-course. Other tunings continue through the theory generator.
 */
class ChordShapeDatabase private constructor(
    private val guitar: JSONObject,
    private val ukulele: JSONObject,
    private val fretwork: JSONArray
) {
    fun find(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        rootNote: String,
        formula: ChordFormula
    ): List<ChordFingering>? {
        val curated = if (instrument.family == InstrumentFamily.GUITAR) {
            findFretwork(instrument, tuning, rootNote, formula)
        } else emptyList()

        val document = when (instrument.family) {
            InstrumentFamily.GUITAR -> guitar
            InstrumentFamily.UKULELE -> ukulele
            InstrumentFamily.VIOLA_CAIPIRA -> return curated.takeIf { it.isNotEmpty() }
        }
        if (!isTuningCompatible(document, instrument, tuning)) {
            return curated.takeIf { it.isNotEmpty() }
        }

        val rootKey = databaseRoot(rootNote) ?: return curated.takeIf { it.isNotEmpty() }
        val suffix = databaseSuffix(formula.id) ?: return curated.takeIf { it.isNotEmpty() }
        val chord = document.optJSONObject("chords")
            ?.optJSONArray(rootKey)
            ?: return curated.takeIf { it.isNotEmpty() }
        val chordEntry = (0 until chord.length())
            .mapNotNull { chord.optJSONObject(it) }
            .firstOrNull { it.optString("suffix") == suffix }
            ?: return curated.takeIf { it.isNotEmpty() }
        val positions = chordEntry.optJSONArray("positions") ?: return curated.takeIf { it.isNotEmpty() }
        val allowedPitchClasses = formula.intervals
            .map { (pitchClass(rootNote) + it.semitones) % 12 }
            .toSet()

        val legacy = (0 until positions.length()).mapNotNull { index ->
            val position = positions.optJSONObject(index) ?: return@mapNotNull null
            val frets = position.optJSONArray("frets") ?: return@mapNotNull null
            val fingers = position.optJSONArray("fingers") ?: return@mapNotNull null
            if (frets.length() != instrument.courses.size ||
                fingers.length() != instrument.courses.size
            ) return@mapNotNull null

            val baseFret = position.optInt("baseFret", 1).coerceAtLeast(1)
            val barreArray = position.optJSONArray("barres")
            val barres = buildSet {
                if (barreArray != null) {
                    for (i in 0 until barreArray.length()) add(barreArray.optInt(i))
                }
            }
            val courseDefinitions = instrument.courses.sortedBy { it.order }
            val physicalPitches = tuning.physicalStringPitches
            var physicalIndex = 0
            val courseFingerings = mutableListOf<CourseFingering>()
            val covered = mutableSetOf<Int>()
            var soundingCourses = 0
            var invalid = false

            courseDefinitions.forEachIndexed { courseIndex, course ->
                val storedFret = frets.optInt(courseIndex, Int.MIN_VALUE)
                val actualFret = when {
                    storedFret == -1 -> null
                    storedFret == 0 -> 0
                    storedFret > 0 -> baseFret + storedFret - 1
                    else -> { invalid = true; null }
                }
                val noteNames = course.strings.sortedBy { it.orderInCourse }.map {
                    val openPitch = physicalPitches.getOrNull(physicalIndex++)
                        ?: run { invalid = true; StringPitch("C", 4) }
                    if (actualFret == null) {
                        ""
                    } else {
                        val pc = (pitchClass(openPitch) + actualFret) % 12
                        if (pc !in allowedPitchClasses) invalid = true
                        covered += pc
                        noteName(pc)
                    }
                }
                if (actualFret != null) soundingCourses++
                courseFingerings += CourseFingering(
                    courseNumber = courseDefinitions.size - courseIndex,
                    fret = actualFret,
                    noteNames = noteNames,
                    fingerNumber = fingers.optInt(courseIndex, 0)
                )
            }
            if (invalid || soundingCourses < minimumSoundingCourses(formula) ||
                !covered.containsAll(requiredChordTones(formula, rootNote))
            ) return@mapNotNull null

            val fretted = courseFingerings.mapNotNull { it.fret }.filter { it > 0 }
            val span = if (fretted.isEmpty()) 0 else fretted.max() - fretted.min()
            ChordFingering(
                courses = courseFingerings,
                coveredPitchClasses = covered,
                soundingCourseCount = soundingCourses,
                fretSpan = span,
                difficultyScore = fingeringDifficultyScore(
                    fretSpan = span,
                    baseFret = baseFret,
                    usedFingerCount = courseFingerings.map { it.fingerNumber }
                        .filter { it in 1..4 }.distinct().size,
                    barreCount = barres.size
                ),
                baseFret = baseFret,
                barres = barres,
                sourceLabel = "Banco de diagramas (chords-db)"
            )
        }
        return (curated + legacy)
            .distinctBy { it.fretNotation }
            .sortedWith(
                compareBy<ChordFingering> { it.difficultyScore }
                    .thenByDescending { it.soundingCourseCount }
                    .thenBy { it.baseFret }
                    .thenBy { it.fretNotation }
            )
            .takeIf { it.isNotEmpty() }
    }

    /**
     * Independently curated guitar shapes from Fretwork (CC BY 4.0).
     * Its frets are absolute fret numbers, low E to high e, unlike chords-db's
     * baseFret-relative positions. Finger numbers are not supplied; only verified
     * barre geometry is represented in the diagram.
     */
    private fun findFretwork(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        rootNote: String,
        formula: ChordFormula
    ): List<ChordFingering> {
        if (!isTuningCompatible(guitar, instrument, tuning)) return emptyList()
        val rootPc = pitchClass(rootNote)
        if (rootPc !in 0..11) return emptyList()
        val expectedIntervals = formula.semitoneOffsets
        val allowedPitchClasses = expectedIntervals.map { (rootPc + it) % 12 }.toSet()
        val courseDefinitions = instrument.courses.sortedBy { it.order }
        val physicalPitches = tuning.physicalStringPitches

        return (0 until fretwork.length()).flatMap { chordIndex ->
            val chord = fretwork.optJSONObject(chordIndex) ?: return@flatMap emptyList()
            if (pitchClass(chord.optString("root")) != rootPc) return@flatMap emptyList()
            val intervals = chord.optJSONArray("intervals") ?: return@flatMap emptyList()
            val chordIntervals = (0 until intervals.length()).map { intervals.optInt(it, -1) }
            if (!matchesFretworkIntervals(chordIntervals, formula)) return@flatMap emptyList()
            val shapes = chord.optJSONArray("shapes") ?: return@flatMap emptyList()

            (0 until shapes.length()).mapNotNull { shapeIndex ->
                val shape = shapes.optJSONObject(shapeIndex) ?: return@mapNotNull null
                val frets = shape.optJSONArray("frets") ?: return@mapNotNull null
                if (frets.length() != courseDefinitions.size) return@mapNotNull null
                val actualFrets = (0 until frets.length()).map { index ->
                    if (frets.isNull(index)) null else frets.optInt(index, -1)
                }
                if (actualFrets.any { it != null && it < 0 }) return@mapNotNull null
                val fretted = actualFrets.filterNotNull().filter { it > 0 }
                val baseFret = fretted.minOrNull() ?: 1
                val span = if (fretted.isEmpty()) 0 else fretted.max() - baseFret
                val hasBarre = shape.optBoolean("barre", false)
                val fingerAssignment = inferFretworkFingerAssignment(actualFrets, hasBarre)
                    ?: return@mapNotNull null
                var physicalIndex = 0
                val covered = mutableSetOf<Int>()
                var invalid = false
                var soundingCourses = 0

                val courseFingerings = courseDefinitions.mapIndexed { courseIndex, course ->
                    val actualFret = actualFrets[courseIndex]
                    val noteNames = course.strings.sortedBy { it.orderInCourse }.map {
                        val openPitch = physicalPitches.getOrNull(physicalIndex++)
                            ?: run { invalid = true; StringPitch("C", 4) }
                        if (actualFret == null) "" else {
                            val pc = (pitchClass(openPitch) + actualFret) % 12
                            if (pc !in allowedPitchClasses) invalid = true
                            covered += pc
                            noteName(pc)
                        }
                    }
                    if (actualFret != null) soundingCourses++
                    CourseFingering(
                        courseNumber = courseDefinitions.size - courseIndex,
                        fret = actualFret,
                        noteNames = noteNames,
                        fingerNumber = fingerAssignment.fingers[courseIndex]
                    )
                }
                if (invalid || soundingCourses < minimumSoundingCourses(formula) ||
                    !covered.containsAll(requiredFretworkChordTones(formula, rootNote))
                ) return@mapNotNull null

                val usedFingers = fingerAssignment.fingers.filter { it in 1..4 }.distinct().size
                ChordFingering(
                    courses = courseFingerings,
                    coveredPitchClasses = covered,
                    soundingCourseCount = soundingCourses,
                    fretSpan = span,
                    difficultyScore = fingeringDifficultyScore(
                        fretSpan = span,
                        baseFret = baseFret,
                        usedFingerCount = usedFingers,
                        barreCount = fingerAssignment.barres.size
                    ),
                    baseFret = baseFret,
                    barres = fingerAssignment.barres,
                    sourceLabel = "Fretwork · dedos estimados"
                )
            }
        }
    }

    private fun requiredFretworkChordTones(formula: ChordFormula, root: String): Set<Int> {
        val rootPc = pitchClass(root)
        return buildSet {
            add(rootPc)
            val thirdOrSuspension = formula.intervals.firstOrNull {
                it.degree in setOf("3", "b3", "2", "4")
            }
            if (thirdOrSuspension != null) {
                add((rootPc + thirdOrSuspension.semitones) % 12)
            } else {
                formula.intervals.firstOrNull { it.degree == "5" }
                    ?.let { add((rootPc + it.semitones) % 12) }
            }
            formula.intervals.filter { it.degree == "b5" || it.degree == "#5" }
                .forEach { add((rootPc + it.semitones) % 12) }
            formula.intervals.firstOrNull {
                it.degree in setOf("b7", "7", "bb7")
            }?.let { add((rootPc + it.semitones) % 12) }
            formula.intervals.firstOrNull { it.degree == "6" }
                ?.let { add((rootPc + it.semitones) % 12) }
            formula.intervals
                .filter { it.degree.filter(Char::isDigit).toIntOrNull()?.let { degree -> degree >= 9 } == true }
                .maxByOrNull { it.degree.filter(Char::isDigit).toIntOrNull() ?: 0 }
                ?.let { add((rootPc + it.semitones) % 12) }
        }
    }

    private fun minimumSoundingCourses(formula: ChordFormula): Int =
        if (formula.semitoneOffsets.size <= 2) 2 else 3

    private fun isTuningCompatible(
        document: JSONObject,
        instrument: InstrumentDefinition,
        tuning: TuningDefinition
    ): Boolean {
        if (tuning.instrumentId != instrument.id) return false
        val expected = document.optJSONObject("tunings")
            ?.optJSONArray("standard") ?: return false
        val courses = instrument.courses.sortedBy { it.order }
        if (expected.length() != courses.size) return false
        var physicalIndex = 0
        return courses.allIndexed { index, course ->
            val expectedPitchClass = parsePitchClass(expected.optString(index))
            course.strings.sortedBy { it.orderInCourse }.all { _ ->
                val pitch = tuning.physicalStringPitches.getOrNull(physicalIndex++)
                    ?: return@all false
                pitchClass(pitch) == expectedPitchClass
            }
        } && physicalIndex == tuning.physicalStringPitches.size
    }

    private fun databaseRoot(root: String): String? = when (root.replace("♯", "#").replace("♭", "b")) {
        "C" -> "C"
        "C#", "Db" -> "Csharp"
        "D" -> "D"
        "D#", "Eb" -> "Eb"
        "E" -> "E"
        "F" -> "F"
        "F#", "Gb" -> "Fsharp"
        "G" -> "G"
        "G#", "Ab" -> "Ab"
        "A" -> "A"
        "A#", "Bb" -> "Bb"
        "B" -> "B"
        else -> null
    }

    private fun databaseSuffix(id: String): String? = mapOf(
        "maj" to "major", "m" to "minor", "dim" to "dim", "dim7" to "dim7",
        "aug" to "aug", "sus2" to "sus2", "sus4" to "sus4",
        "6" to "6", "m6" to "m6", "7" to "7", "maj7" to "maj7",
        "m7" to "m7", "m7b5" to "m7b5", "9" to "9", "maj9" to "maj9",
        "m9" to "m9", "7b9" to "7b9", "7#9" to "7#9", "m11" to "m11",
        "13" to "13", "maj13" to "maj13", "add9" to "add9", "add11" to "add11"
    )[id]

    private fun pitchClass(note: String): Int {
        val normalized = note.replace("♯", "#").replace("♭", "b")
        val name = normalized.takeWhile { !it.isDigit() }
        return pitchClasses[name] ?: -1
    }

    private fun pitchClass(pitch: StringPitch): Int =
        pitchClasses[pitch.noteName.replace("♯", "#").replace("♭", "b")] ?: -1

    private fun parsePitchClass(note: String): Int = pitchClass(note)

    private fun noteName(pc: Int): String =
        listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")[pc]

    private fun requiredChordTones(formula: ChordFormula, root: String): Set<Int> {
        val rootPc = pitchClass(root)
        if (formula.intervals.size <= 4) {
            return formula.intervals.map { (rootPc + it.semitones) % 12 }.toSet()
        }
        return buildSet {
            add(rootPc)
            formula.intervals.firstOrNull { it.degree == "3" || it.degree == "b3" }
                ?.let { add((rootPc + it.semitones) % 12) }
            formula.intervals.firstOrNull {
                it.degree.endsWith("7") || it.degree == "bb7"
            }?.let { add((rootPc + it.semitones) % 12) }
            formula.intervals.firstOrNull {
                it.degree.filter(Char::isDigit).toIntOrNull()?.let { degree -> degree >= 9 } == true
            }?.let { add((rootPc + it.semitones) % 12) }
        }
    }

    private inline fun <T> Iterable<T>.allIndexed(predicate: (Int, T) -> Boolean): Boolean {
        forEachIndexed { index, value -> if (!predicate(index, value)) return false }
        return true
    }

    companion object {
        private val pitchClasses = mapOf(
            "C" to 0, "C#" to 1, "Db" to 1, "D" to 2, "D#" to 3, "Eb" to 3,
            "E" to 4, "F" to 5, "F#" to 6, "Gb" to 6, "G" to 7, "G#" to 8,
            "Ab" to 8, "A" to 9, "A#" to 10, "Bb" to 10, "B" to 11
        )

        fun load(context: Context): ChordShapeDatabase {
            fun readAsset(name: String) = context.assets.open("chords/$name")
                .bufferedReader().use { it.readText() }
            return ChordShapeDatabase(
                guitar = JSONObject(readAsset("guitar.json")),
                ukulele = JSONObject(readAsset("ukulele.json")),
                fretwork = JSONArray(readAsset("fretwork-guitar.json"))
            )
        }
    }
}
