package com.tunerchords.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tunerchords.studio.core.music.ChordFormula
import com.tunerchords.studio.core.music.ChordFormulaCatalog

private val rootNoteNames = listOf(
    "C", "C#", "Db", "D", "D#", "Eb", "E", "F", "F#", "Gb",
    "G", "G#", "Ab", "A", "A#", "Bb", "B"
)

private val naturalPitchClasses = mapOf(
    'C' to 0, 'D' to 2, 'E' to 4, 'F' to 5, 'G' to 7, 'A' to 9, 'B' to 11
)

private val naturalLetters = "CDEFGAB"

private fun spellChordTone(root: String, interval: com.tunerchords.studio.core.music.ChordInterval): String {
    val rootLetter = root.first()
    val rootAccidental = root.drop(1)
    val rootPitchClass = (naturalPitchClasses.getValue(rootLetter) +
        when (rootAccidental) { "#" -> 1; "b" -> -1; else -> 0 } + 12) % 12
    val degreeNumber = interval.degree.filter(Char::isDigit).toInt()
    val targetLetter = naturalLetters[(naturalLetters.indexOf(rootLetter) + degreeNumber - 1) % 7]
    val targetNatural = naturalPitchClasses.getValue(targetLetter)
    val targetPitchClass = (rootPitchClass + interval.semitones) % 12
    var accidental = (targetPitchClass - targetNatural + 12) % 12
    if (accidental > 6) accidental -= 12
    val accidentalText = when (accidental) {
        -2 -> "bb"
        -1 -> "b"
        0 -> ""
        1 -> "#"
        2 -> "##"
        else -> if (accidental > 0) "#$accidental" else "b${-accidental}"
    }
    return "$targetLetter$accidentalText"
}

@Composable
fun ChordDictionaryScreen() {
    var rootNote by rememberSaveable { mutableStateOf("C") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var rootMenuExpanded by remember { mutableStateOf(false) }
    val formulas = remember(searchQuery) { ChordFormulaCatalog.search(searchQuery) }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Dicionário de acordes", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Escolha a fundamental e pesquise por qualidade, nome ou fórmula.",
            style = MaterialTheme.typography.bodyMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(0.32f)) {
                Text("Fundamental", style = MaterialTheme.typography.labelMedium)
                OutlinedButton(onClick = { rootMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(rootNote)
                }
                DropdownMenu(
                    expanded = rootMenuExpanded,
                    onDismissRequest = { rootMenuExpanded = false }
                ) {
                    rootNoteNames.forEach { note ->
                        DropdownMenuItem(
                            text = { Text(note) },
                            onClick = {
                                rootNote = note
                                rootMenuExpanded = false
                            }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(0.68f),
                label = { Text("Buscar acorde") },
                placeholder = { Text("Maior, menor, maj7…") },
                singleLine = true
            )
        }
        Text(
            "${formulas.size} fórmulas disponíveis",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(formulas, key = ChordFormula::id) { formula ->
                ChordFormulaCard(rootNote, formula)
            }
        }
    }
}

@Composable
private fun ChordFormulaCard(rootNote: String, formula: ChordFormula) {
    val chordNotes = formula.intervals
        .map { spellChordTone(rootNote, it) }
        .distinct()

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = rootNote + formula.symbol,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(formula.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "Intervalos: ${formula.intervals.joinToString(" · ") { it.degree }}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Notas: ${chordNotes.joinToString(" – ")}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
