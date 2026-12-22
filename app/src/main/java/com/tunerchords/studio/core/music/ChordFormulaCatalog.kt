package com.tunerchords.studio.core.music

/**
 * A chord interval measured in semitones above the root.
 * Compound intervals retain their octave (9 = 14, 11 = 17, 13 = 21).
 */
data class ChordInterval(
    val degree: String,
    val semitones: Int
) {
    init {
        require(degree.isNotBlank())
        require(semitones in 0..24)
    }
}

/**
 * Harmonic identity of a chord, independent from its fingering or instrument.
 * Intervals are listed in ascending semitone order and include the root.
 */
data class ChordFormula(
    val id: String,
    val name: String,
    val symbol: String,
    val family: ChordFamily,
    val intervals: List<ChordInterval>
) {
    init {
        require(id.isNotBlank())
        require(name.isNotBlank())
        require(intervals.isNotEmpty())
        require(intervals.first().semitones == 0)
        require(intervals.zipWithNext().all { (a, b) -> a.semitones < b.semitones })
    }

    val semitoneOffsets: List<Int>
        get() = intervals.map(ChordInterval::semitones)
}

enum class ChordFamily {
    MAJOR, MINOR, DIMINISHED, AUGMENTED, SUSPENDED, SIXTH, DOMINANT,
    MAJOR_SEVENTH, MINOR_SEVENTH, EXTENDED, ADDED_TONE, ALTERED, POWER
}

object ChordFormulaCatalog {
    private fun interval(degree: String, semitones: Int) = ChordInterval(degree, semitones)

    val major = ChordFormula("maj", "Maior", "", ChordFamily.MAJOR, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7)
    ))
    val minor = ChordFormula("m", "Menor", "m", ChordFamily.MINOR, listOf(
        interval("1", 0), interval("b3", 3), interval("5", 7)
    ))
    val diminished = ChordFormula("dim", "Diminuto", "dim", ChordFamily.DIMINISHED, listOf(
        interval("1", 0), interval("b3", 3), interval("b5", 6)
    ))
    val augmented = ChordFormula("aug", "Aumentado", "aug", ChordFamily.AUGMENTED, listOf(
        interval("1", 0), interval("3", 4), interval("#5", 8)
    ))
    val power = ChordFormula("5", "Quinta (power chord)", "5", ChordFamily.POWER, listOf(
        interval("1", 0), interval("5", 7)
    ))
    val sus2 = ChordFormula("sus2", "Suspenso de segunda", "sus2", ChordFamily.SUSPENDED, listOf(
        interval("1", 0), interval("2", 2), interval("5", 7)
    ))
    val sus4 = ChordFormula("sus4", "Suspenso de quarta", "sus4", ChordFamily.SUSPENDED, listOf(
        interval("1", 0), interval("4", 5), interval("5", 7)
    ))
    val sixth = ChordFormula("6", "Maior com sexta", "6", ChordFamily.SIXTH, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("6", 9)
    ))
    val minorSixth = ChordFormula("m6", "Menor com sexta", "m6", ChordFamily.SIXTH, listOf(
        interval("1", 0), interval("b3", 3), interval("5", 7), interval("6", 9)
    ))
    val dominant7 = ChordFormula("7", "Sétima dominante", "7", ChordFamily.DOMINANT, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("b7", 10)
    ))
    val major7 = ChordFormula("maj7", "Sétima maior", "maj7", ChordFamily.MAJOR_SEVENTH, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("7", 11)
    ))
    val minor7 = ChordFormula("m7", "Menor com sétima", "m7", ChordFamily.MINOR_SEVENTH, listOf(
        interval("1", 0), interval("b3", 3), interval("5", 7), interval("b7", 10)
    ))
    val diminished7 = ChordFormula("dim7", "Sétima diminuta", "dim7", ChordFamily.DIMINISHED, listOf(
        interval("1", 0), interval("b3", 3), interval("b5", 6), interval("bb7", 9)
    ))
    val halfDiminished7 = ChordFormula("m7b5", "Meio-diminuto", "m7b5", ChordFamily.DIMINISHED, listOf(
        interval("1", 0), interval("b3", 3), interval("b5", 6), interval("b7", 10)
    ))
    val dominant9 = ChordFormula("9", "Nona dominante", "9", ChordFamily.EXTENDED, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("b7", 10), interval("9", 14)
    ))
    val major9 = ChordFormula("maj9", "Nona maior", "maj9", ChordFamily.EXTENDED, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("7", 11), interval("9", 14)
    ))
    val minor9 = ChordFormula("m9", "Nona menor", "m9", ChordFamily.EXTENDED, listOf(
        interval("1", 0), interval("b3", 3), interval("5", 7), interval("b7", 10), interval("9", 14)
    ))
    val dominantFlat9 = ChordFormula("7b9", "Sétima com nona bemol", "7b9", ChordFamily.ALTERED, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("b7", 10), interval("b9", 13)
    ))
    val dominantSharp9 = ChordFormula("7#9", "Sétima com nona sustenida", "7#9", ChordFamily.ALTERED, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("b7", 10), interval("#9", 15)
    ))
    val minor11 = ChordFormula("m11", "Menor com décima primeira", "m11", ChordFamily.EXTENDED, listOf(
        interval("1", 0), interval("b3", 3), interval("5", 7), interval("b7", 10), interval("9", 14), interval("11", 17)
    ))
    val dominantSharp11 = ChordFormula("7#11", "Sétima com décima primeira aumentada", "7#11", ChordFamily.ALTERED, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("b7", 10), interval("#11", 18)
    ))
    val dominant13 = ChordFormula("13", "Décima terceira dominante", "13", ChordFamily.EXTENDED, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("b7", 10), interval("9", 14), interval("13", 21)
    ))
    val major13 = ChordFormula("maj13", "Décima terceira maior", "maj13", ChordFamily.EXTENDED, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("7", 11), interval("9", 14), interval("13", 21)
    ))
    val minor13 = ChordFormula("m13", "Décima terceira menor", "m13", ChordFamily.EXTENDED, listOf(
        interval("1", 0), interval("b3", 3), interval("5", 7), interval("b7", 10), interval("9", 14), interval("11", 17), interval("13", 21)
    ))
    val add9 = ChordFormula("add9", "Maior com nona adicionada", "add9", ChordFamily.ADDED_TONE, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("9", 14)
    ))
    val add11 = ChordFormula("add11", "Maior com décima primeira adicionada", "add11", ChordFamily.ADDED_TONE, listOf(
        interval("1", 0), interval("3", 4), interval("5", 7), interval("11", 17)
    ))

    val all = listOf(
        major, minor, diminished, augmented, power, sus2, sus4, sixth, minorSixth,
        dominant7, major7, minor7, diminished7, halfDiminished7,
        dominant9, major9, minor9, dominantFlat9, dominantSharp9,
        minor11, dominantSharp11, dominant13, major13, minor13, add9, add11
    )

    private val byId = all.associateBy(ChordFormula::id)

    fun findById(id: String): ChordFormula? = byId[id]

    fun search(query: String): List<ChordFormula> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return all
        return all.filter {
            it.id.lowercase().contains(normalized) ||
                it.name.lowercase().contains(normalized) ||
                it.symbol.lowercase().contains(normalized)
        }
    }
}



/** Highest available compound extension (9, 11 or 13) used as the defining tension in compact voicings. */
internal fun highestChordExtension(formula: ChordFormula): ChordInterval? =
    formula.intervals
        .filter { interval ->
            interval.degree.filter(Char::isDigit).toIntOrNull()?.let { it >= 9 } == true
        }
        .maxByOrNull { interval ->
            interval.degree.filter(Char::isDigit).toIntOrNull() ?: 0
        }

/** A complete chord-symbol query resolved into a root note and a catalog formula. */
data class ParsedChordSearch(
    val rootNote: String,
    val formula: ChordFormula
)

/**
 * Parses complete chord symbols such as C#, Cb, Caum and Cadd9.
 * Non-symbol text is left to the catalog's name/symbol search.
 */
object ChordSearchQuery {
    private val symbolPattern = Regex("^([A-Ga-g])([#b♯♭]?)(.*)$")

    fun parse(query: String): ParsedChordSearch? {
        val match = symbolPattern.matchEntire(query.trim()) ?: return null
        val letter = match.groupValues[1].uppercase()
        val accidental = match.groupValues[2]
            .replace("♯", "#")
            .replace("♭", "b")
        val suffix = match.groupValues[3].trim().lowercase()
        val formula = when (suffix) {
            "", "maj", "major" -> majorFormula()
            "m", "min", "minor", "-" -> ChordFormulaCatalog.minor
            "aum", "aug", "augmented", "+" -> ChordFormulaCatalog.augmented
            "dim", "diminished", "°", "o" -> ChordFormulaCatalog.diminished
            else -> ChordFormulaCatalog.all.firstOrNull { candidate ->
                candidate.id.equals(suffix, ignoreCase = true) ||
                    candidate.symbol.equals(suffix, ignoreCase = true)
            } ?: return null
        }
        return ParsedChordSearch(letter + accidental, formula)
    }

    private fun majorFormula(): ChordFormula = ChordFormulaCatalog.major
}
