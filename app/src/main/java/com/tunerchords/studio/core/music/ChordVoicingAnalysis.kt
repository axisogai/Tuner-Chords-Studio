package com.tunerchords.studio.core.music

/** Harmonic role of the lowest sounding note in a chord voicing. */
enum class ChordInversion(val id: String, val label: String) {
    ROOT("root", "Fundamental"),
    FIRST("first", "1ª inversão"),
    SECOND("second", "2ª inversão"),
    THIRD("third", "3ª inversão"),
    OTHER("other", "Outro baixo"),
    UNKNOWN("unknown", "Baixo não identificado")
}

data class ChordVoicingInfo(
    val bassNote: String?,
    val bassDegree: String?,
    val inversion: ChordInversion
) {
    val description: String
        get() {
            val note = bassNote ?: "—"
            val degree = bassDegree?.let { " · $it no baixo" }.orEmpty()
            return when (inversion) {
                ChordInversion.ROOT -> "Baixo: $note · posição fundamental"
                ChordInversion.FIRST -> "Baixo: $note · 1ª inversão$degree"
                ChordInversion.SECOND -> "Baixo: $note · 2ª inversão$degree"
                ChordInversion.THIRD -> "Baixo: $note · 3ª inversão$degree"
                ChordInversion.OTHER -> "Baixo: $note · baixo alternativo$degree"
                ChordInversion.UNKNOWN -> "Baixo não identificado"
            }
        }
}

/** Classifies a voicing from its actual lowest sounding course, not from its shape label. */
object ChordVoicingAnalyzer {
    private val pitchClasses = mapOf(
        "Cb" to 11, "C♭" to 11, "C" to 0, "C#" to 1, "C♯" to 1, "Db" to 1, "D♭" to 1,
        "D" to 2, "D#" to 3, "D♯" to 3, "Eb" to 3, "E♭" to 3,
        "E" to 4, "E#" to 5, "E♯" to 5, "Fb" to 4, "F♭" to 4, "F" to 5, "F#" to 6, "F♯" to 6, "Gb" to 6, "G♭" to 6,
        "G" to 7, "G#" to 8, "G♯" to 8, "Ab" to 8, "A♭" to 8,
        "A" to 9, "A#" to 10, "A♯" to 10, "Bb" to 10, "B♭" to 10, "B" to 11, "B#" to 0, "B♯" to 0
    )

    fun analyze(
        fingering: ChordFingering,
        rootNote: String,
        formula: ChordFormula
    ): ChordVoicingInfo {
        // Keep the physical lowest sounding course authoritative; missing note data must not promote a higher course.
        val lowestSoundingCourse = fingering.courses.firstOrNull { it.fret != null }
        val bassNote = lowestSoundingCourse
            ?.noteNames
            ?.firstOrNull()
            ?.takeIf { it.isNotBlank() }
        val bassPc = bassNote?.let { pitchClasses[it] }
            ?: return ChordVoicingInfo(bassNote, null, ChordInversion.UNKNOWN)
        val rootPc = pitchClasses[rootNote.trim().replace("#", "♯").replace("b", "♭")]
            ?: pitchClasses[rootNote.trim()]
            ?: return ChordVoicingInfo(bassNote, null, ChordInversion.UNKNOWN)
        val interval = formula.intervals.firstOrNull {
            (rootPc + it.semitones) % 12 == bassPc
        } ?: return ChordVoicingInfo(bassNote, null, ChordInversion.OTHER)

        val inversion = when (interval.degree) {
            "1" -> ChordInversion.ROOT
            "3", "b3" -> ChordInversion.FIRST
            "5", "b5", "#5" -> ChordInversion.SECOND
            "7", "b7", "bb7" -> ChordInversion.THIRD
            else -> ChordInversion.OTHER
        }
        return ChordVoicingInfo(bassNote, interval.degree, inversion)
    }
}
