package com.tunerchords.studio.core.music

import android.content.Context
import org.json.JSONObject
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.InstrumentFamily
import com.tunerchords.studio.core.instruments.StringPitch
import com.tunerchords.studio.core.instruments.TuningDefinition

/**
 * Bundled, offline chord voicings adapted from tombatossals/chords-db (MIT).
 * Database diagrams are used only when their standard tuning matches the selected
 * instrument course-for-course. Other tunings continue through the theory generator.
 */
class ChordShapeDatabase private constructor(
    private val guitar: JSONObject,
    private val ukulele: JSONObject
) {
    fun find(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        rootNote: String,
        formula: ChordFormula
    ): List<ChordFingering>? {
        val document = when (instrument.family) {
            InstrumentFamily.GUITAR -> guitar
            InstrumentFamily.UKULELE -> ukulele
            InstrumentFamily.VIOLA_CAIPIRA -> return null
        }
        if (!isTuningCompatible(document, instrument, tuning)) return null

        val rootKey = databaseRoot(rootNote) ?: return null
        val suffix = databaseSuffix(formula.id) ?: return null
        val chord = document.optJSONObject("chords")
            ?.optJSONArray(rootKey)
            ?: return null
        val chordEntry = (0 until chord.length())
            .mapNotNull { chord.optJSONObject(it) }
            .firstOrNull { it.optString("suffix") == suffix }
            ?: return null
        val positions = chordEntry.optJSONArray("positions") ?: return null
        val allowedPitchClasses = formula.intervals
            .map { (pitchClass(rootNote) + it.semitones) % 12 }
            .toSet()

        return (0 until positions.length()).mapNotNull { index ->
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
            if (invalid || soundingCourses < 3 || !covered.containsAll(
                    requiredChordTones(formula, rootNote)
                )
            ) return@mapNotNull null

            val fretted = courseFingerings.mapNotNull { it.fret }.filter { it > 0 }
            val span = if (fretted.isEmpty()) 0 else fretted.max() - fretted.min()
            ChordFingering(
                courses = courseFingerings,
                coveredPitchClasses = covered,
                soundingCourseCount = soundingCourses,
                fretSpan = span,
                difficultyScore = (span * 5) + ((baseFret - 1) * 2) + (barres.size * 5) +
                    courseFingerings.map { it.fingerNumber }.filter { it > 0 }.distinct().size,
                baseFret = baseFret,
                barres = barres,
                sourceLabel = "Banco de diagramas (chords-db)"
            )
        }.distinctBy { it.fretNotation }
    }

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
                ukulele = JSONObject(readAsset("ukulele.json"))
            )
        }
    }
}
