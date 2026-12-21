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

private val chromaticNoteNames = listOf(
    "C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B"
)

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
                    chromaticNoteNames.forEach { note ->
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
    val rootIndex = chromaticNoteNames.indexOf(rootNote).coerceAtLeast(0)
    val chordNotes = formula.semitoneOffsets
        .map { chromaticNoteNames[(rootIndex + it) % 12] }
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
