package com.tunerchords.studio.core.instruments

data class TuningDefinition(
    val id: String,
    val instrumentId: String,
    val displayName: String,
    /** One pitch per physical string, ordered from the lowest course to the highest. */
    val physicalStringPitches: List<StringPitch>,
    val referenceFrequencyHz: Double = 440.0,
    /** Optional conventional spellings for display (for example Eb instead of D♯). */
    val displayNoteNames: List<String>? = null
) {
    init {
        require(id.isNotBlank())
        require(instrumentId.isNotBlank())
        require(displayName.isNotBlank())
        require(physicalStringPitches.isNotEmpty())
        require(referenceFrequencyHz in 400.0..480.0)
        require(displayNoteNames == null || displayNoteNames.size == physicalStringPitches.size)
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

    private fun viola(
        id: String,
        name: String,
        vararg values: Pair<String, Int>
    ) = TuningDefinition(
        id = id,
        instrumentId = "viola-caipira-10",
        displayName = name,
        physicalStringPitches = pitches(*values)
    )

    val guitar6Standard = TuningDefinition(
        "guitar-6-standard", "guitar-6", "Standard (E padrão)",
        pitches("E" to 2, "A" to 2, "D" to 3, "G" to 3, "B" to 3, "E" to 4)
    )
    val guitar6DropD = TuningDefinition(
        "guitar-6-drop-d", "guitar-6", "Drop D",
        pitches("D" to 2, "A" to 2, "D" to 3, "G" to 3, "B" to 3, "E" to 4)
    )
    val guitar6DStandard = TuningDefinition(
        "guitar-6-d-standard", "guitar-6", "D padrão",
        pitches("D" to 2, "G" to 2, "C" to 3, "F" to 3, "A" to 3, "D" to 4)
    )
    val guitar6EbStandard = TuningDefinition(
        "guitar-6-eb-standard", "guitar-6", "Meio tom abaixo (Eb padrão)",
        pitches("D♯" to 2, "G♯" to 2, "C♯" to 3, "F♯" to 3, "A♯" to 3, "D♯" to 4),
        displayNoteNames = listOf("Eb", "Ab", "Db", "Gb", "Bb", "Eb")
    )
    val guitar6DropC = TuningDefinition(
        "guitar-6-drop-c", "guitar-6", "Drop C",
        pitches("C" to 2, "G" to 2, "C" to 3, "F" to 3, "A" to 3, "D" to 4)
    )
    val guitar6OpenG = TuningDefinition(
        "guitar-6-open-g", "guitar-6", "Open G",
        pitches("D" to 2, "G" to 2, "D" to 3, "G" to 3, "B" to 3, "D" to 4)
    )
    val guitar6OpenD = TuningDefinition(
        "guitar-6-open-d", "guitar-6", "Open D",
        pitches("D" to 2, "A" to 2, "D" to 3, "F♯" to 3, "A" to 3, "D" to 4)
    )
    val guitar6Dadgad = TuningDefinition(
        "guitar-6-dadgad", "guitar-6", "DADGAD",
        pitches("D" to 2, "A" to 2, "D" to 3, "G" to 3, "A" to 3, "D" to 4)
    )
    val guitar7Standard = TuningDefinition(
        "guitar-7-standard", "guitar-7", "Padrão (B E A D G B E)",
        pitches("B" to 1, "E" to 2, "A" to 2, "D" to 3, "G" to 3, "B" to 3, "E" to 4)
    )
    val guitar7DropA = TuningDefinition(
        "guitar-7-drop-a", "guitar-7", "Drop A",
        pitches("A" to 1, "E" to 2, "A" to 2, "D" to 3, "G" to 3, "B" to 3, "E" to 4)
    )
    val guitar7DropGSharp = TuningDefinition(
        "guitar-7-drop-g-sharp", "guitar-7", "Drop G# / Ab",
        pitches("G♯" to 1, "D♯" to 2, "G♯" to 2, "C♯" to 3, "F♯" to 3, "A♯" to 3, "D♯" to 4),
        displayNoteNames = listOf("G#", "D#", "G#", "C#", "F#", "A#", "D#")
    )
    val guitar7AStandard = TuningDefinition(
        "guitar-7-a-standard", "guitar-7", "A Standard (um tom abaixo)",
        pitches("A" to 1, "D" to 2, "G" to 2, "C" to 3, "F" to 3, "A" to 3, "D" to 4)
    )
    val guitar7DropG = TuningDefinition(
        "guitar-7-drop-g", "guitar-7", "Drop G",
        pitches("G" to 1, "D" to 2, "G" to 2, "C" to 3, "F" to 3, "A" to 3, "D" to 4)
    )
    val guitar7AllFourths = TuningDefinition(
        "guitar-7-all-fourths", "guitar-7", "Em quartas (All Fourths)",
        pitches("B" to 1, "E" to 2, "A" to 2, "D" to 3, "G" to 3, "C" to 4, "F" to 4)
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

    // Viola caipira: courses are stored from the 5th (lowest) to the 1st.
    // In each octave course, the lower-pitched physical string comes first.
    val violaCebolaoD = viola(
        "viola-cebolao-d", "Cebolão em Ré",
        "A" to 2, "A" to 3, "D" to 3, "D" to 4, "F♯" to 3, "F♯" to 4,
        "A" to 3, "A" to 3, "D" to 4, "D" to 4
    )
    val violaCebolaoE = viola(
        "viola-cebolao-e", "Cebolão em Mi",
        "B" to 2, "B" to 3, "E" to 3, "E" to 4, "G♯" to 3, "G♯" to 4,
        "B" to 3, "B" to 3, "E" to 4, "E" to 4
    )
    val violaRioAbaixo = viola(
        "viola-rio-abaixo", "Rio Abaixo",
        "G" to 1, "G" to 2, "D" to 2, "D" to 3, "G" to 2, "G" to 3,
        "B" to 2, "B" to 2, "D" to 3, "D" to 3
    )
    val violaNatural = viola(
        "viola-natural", "Natural",
        "A" to 1, "A" to 2, "D" to 2, "D" to 3, "G" to 2, "G" to 3,
        "B" to 2, "B" to 2, "E" to 3, "E" to 3
    )
    val violaBoiadeira = viola(
        "viola-boiadeira", "Boiadeira",
        "G" to 1, "G" to 2, "D" to 2, "D" to 3, "F♯" to 2, "F♯" to 3,
        "A" to 2, "A" to 2, "D" to 3, "D" to 3
    )
    val violaRioAcima = viola(
        "viola-rio-acima", "Rio Acima",
        "E" to 2, "E" to 3, "C" to 3, "C" to 4, "G" to 3, "G" to 4,
        "E" to 3, "E" to 3, "C" to 4, "C" to 4
    )

    val all = listOf(
        guitar6Standard, guitar6EbStandard, guitar6DropD, guitar6DStandard,
        guitar6DropC, guitar6OpenG, guitar6OpenD, guitar6Dadgad,
        guitar7Standard, guitar7DropA, guitar7DropGSharp, guitar7AStandard,
        guitar7DropG, guitar7AllFourths, guitar8Standard, guitar12Standard,
        ukuleleHighG, ukuleleLowG,
        violaCebolaoD, violaCebolaoE, violaRioAbaixo, violaNatural,
        violaBoiadeira, violaRioAcima
    )

    fun forInstrument(instrument: InstrumentDefinition): List<TuningDefinition> =
        all.filter { it.instrumentId == instrument.id }
}
