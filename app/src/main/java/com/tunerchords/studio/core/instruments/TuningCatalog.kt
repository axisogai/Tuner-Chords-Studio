package com.tunerchords.studio.core.instruments

data class TuningDefinition(
    val id: String,
    val instrumentId: String,
    val displayName: String,
    /** One pitch per physical string, ordered from the lowest course to the highest. */
    val physicalStringPitches: List<StringPitch>,
    val referenceFrequencyHz: Double = 440.0
) {
    init {
        require(id.isNotBlank())
        require(instrumentId.isNotBlank())
        require(displayName.isNotBlank())
        require(physicalStringPitches.isNotEmpty())
        require(referenceFrequencyHz in 400.0..480.0)
    }

    fun validateFor(instrument: InstrumentDefinition): List<String> = buildList {
        if (instrument.id != instrumentId) {
            add("Tuning instrument does not match the selected instrument.")
        }
        if (physicalStringPitches.size != instrument.physicalStringCount) {
            add("Expected ${instrument.physicalStringCount} physical-string pitches, found ${physicalStringPitches.size}.")
        }
    }
}

object TuningCatalog {
    private fun pitches(vararg values: Pair<String, Int>) =
        values.map { (note, octave) -> StringPitch(note, octave) }

    val guitar6Standard = TuningDefinition(
        "guitar-6-standard", "guitar-6", "Padrão (E A D G B E)",
        pitches("E" to 2, "A" to 2, "D" to 3, "G" to 3, "B" to 3, "E" to 4)
    )
    val guitar6DropD = TuningDefinition(
        "guitar-6-drop-d", "guitar-6", "Drop D",
        pitches("D" to 2, "A" to 2, "D" to 3, "G" to 3, "B" to 3, "E" to 4)
    )
    val guitar6DStandard = TuningDefinition(
        "guitar-6-d-standard", "guitar-6", "Ré padrão",
        pitches("D" to 2, "G" to 2, "C" to 3, "F" to 3, "A" to 3, "D" to 4)
    )
    val guitar7Standard = TuningDefinition(
        "guitar-7-standard", "guitar-7", "Padrão (B E A D G B E)",
        pitches("B" to 1, "E" to 2, "A" to 2, "D" to 3, "G" to 3, "B" to 3, "E" to 4)
    )
    val guitar8Standard = TuningDefinition(
        "guitar-8-standard", "guitar-8", "Padrão (F# B E A D G B E)",
        pitches("F♯" to 1, "B" to 1, "E" to 2, "A" to 2, "D" to 3, "G" to 3, "B" to 3, "E" to 4)
    )
    val guitar12Standard = TuningDefinition(
        "guitar-12-standard", "guitar-12", "Padrão de 12 cordas",
        pitches(
            "E" to 2, "E" to 3, "A" to 2, "A" to 3, "D" to 3, "D" to 4,
            "G" to 3, "G" to 4, "B" to 3, "B" to 3, "E" to 4, "E" to 4
        )
    )
    val ukuleleHighG = TuningDefinition(
        "ukulele-high-g", "ukulele-4", "Sol agudo (G C E A)",
        pitches("G" to 4, "C" to 4, "E" to 4, "A" to 4)
    )
    val ukuleleLowG = TuningDefinition(
        "ukulele-low-g", "ukulele-4", "Sol grave (G C E A)",
        pitches("G" to 3, "C" to 4, "E" to 4, "A" to 4)
    )

    val all = listOf(
        guitar6Standard, guitar6DropD, guitar6DStandard,
        guitar7Standard, guitar8Standard, guitar12Standard,
        ukuleleHighG, ukuleleLowG
    )

    fun forInstrument(instrument: InstrumentDefinition): List<TuningDefinition> =
        all.filter { it.instrumentId == instrument.id }
}
