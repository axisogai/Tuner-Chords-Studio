package com.tunerchords.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tunerchords.studio.core.instruments.HeadstockLayoutFactory
import com.tunerchords.studio.core.instruments.HeadstockPreset
import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.TuningCatalog
import com.tunerchords.studio.core.instruments.TuningDefinition
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("instrument_settings", android.content.Context.MODE_PRIVATE)
    }
    val tunerPreferences = remember {
        context.getSharedPreferences("tuner_settings", android.content.Context.MODE_PRIVATE)
    }
    var referenceA4Hz by rememberSaveable {
        mutableStateOf(tunerPreferences.getFloat("reference_a4_hz", 440f))
    }
    val instruments = InstrumentCatalog.all
    var instrumentId by rememberSaveable {
        mutableStateOf(preferences.getString("instrument_id", InstrumentCatalog.guitar6.id) ?: InstrumentCatalog.guitar6.id)
    }
    val instrument = instruments.firstOrNull { it.id == instrumentId } ?: InstrumentCatalog.guitar6
    val tunings = TuningCatalog.forInstrument(instrument)
    var tuningId by rememberSaveable {
        mutableStateOf(preferences.getString("tuning_id", TuningCatalog.guitar6Standard.id) ?: TuningCatalog.guitar6Standard.id)
    }
    val selectedTuning = tunings.firstOrNull { it.id == tuningId }
    val presets = HeadstockLayoutFactory.supportedPresets(instrument)
    var presetId by rememberSaveable {
        mutableStateOf(preferences.getString("headstock_preset", "") ?: "")
    }
    val selectedPreset = presets.firstOrNull { it.id == presetId } ?: presets.firstOrNull()
    val layout = selectedPreset?.let { HeadstockLayoutFactory.create(instrument, it) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Configurações", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Personalize o instrumento, a afinação e a referência do afinador.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            "Instrumento",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        SelectionMenu(
            selected = instrument.displayName,
            options = instruments.map { it.displayName },
            onSelected = { name ->
                val next = instruments.first { it.displayName == name }
                instrumentId = next.id
                tuningId = TuningCatalog.forInstrument(next).firstOrNull()?.id.orEmpty()
                presetId = HeadstockLayoutFactory.supportedPresets(next).firstOrNull()?.id.orEmpty()
                preferences.edit()
                    .putString("instrument_id", instrumentId)
                    .putString("tuning_id", tuningId)
                    .putString("headstock_preset", presetId)
                    .apply()
            }
        )

        Text(
            "Afinação",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        if (tunings.isEmpty()) {
            Text("Ainda não há uma afinação predefinida para este instrumento. O cadastro das afinações específicas será a próxima extensão do catálogo.")
        } else {
            SelectionMenu(
                selected = selectedTuning?.displayName ?: tunings.first().displayName,
                options = tunings.map { it.displayName },
                onSelected = { name ->
                    tuningId = tunings.first { it.displayName == name }.id
                    preferences.edit().putString("tuning_id", tuningId).apply()
                }
            )
            selectedTuning?.let { tuning ->
                TuningSummary(tuning)
                FavoriteTuningAction(tuning, instrument)
            }
        }

        Text(
            "Headstock / disposição das tarraxas",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        if (selectedPreset != null && layout != null) {
            SelectionMenu(
                selected = selectedPreset.displayName,
                options = presets.map { it.displayName },
                onSelected = { name ->
                    presetId = presets.first { it.displayName == name }.id
                    preferences.edit().putString("headstock_preset", presetId).apply()
                }
            )
            HeadstockPreview(instrument, layout.pegs.map { it.normalizedX to it.normalizedY })
            Text("${selectedPreset.displayName} · ${layout.pegs.size} tarraxas · ${instrument.physicalStringCount} cordas físicas")
            Text("Prévia esquemática para validar a distribuição. O desenho real do headstock poderá ser escolhido em uma etapa visual posterior.")
        } else {
            Text("Não há um preset compatível cadastrado para a quantidade de cordas deste instrumento.")
        }

        Text(
            "Referência de afinação",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text("A4 = ${referenceA4Hz.toInt()} Hz", style = MaterialTheme.typography.titleLarge)
        Slider(
            value = referenceA4Hz,
            onValueChange = { value ->
                val rounded = value.toInt().toFloat()
                referenceA4Hz = rounded
                tunerPreferences.edit().putFloat("reference_a4_hz", rounded).apply()
            },
            valueRange = 430f..450f,
            steps = 19
        )
        Text("Ajustável de 430 a 450 Hz, em passos de 1 Hz. O padrão é 440 Hz.")
        OutlinedButton(
            onClick = {
                referenceA4Hz = 440f
                tunerPreferences.edit().putFloat("reference_a4_hz", 440f).apply()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Restaurar padrão (440 Hz)")
        }
    }
}

@Composable
private fun FavoriteTuningAction(
    tuning: TuningDefinition,
    instrument: InstrumentDefinition
) {
    val context = LocalContext.current
    val favoriteId = "tuning:${instrument.id}:${tuning.id}"
    val favoritesFlow = remember(context) { FavoriteRepository.observe(context) }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    val isFavorite = favorites.any { it.id == favoriteId }
    val scope = rememberCoroutineScope()
    OutlinedButton(
        onClick = {
            scope.launch {
                if (isFavorite) {
                    FavoriteRepository.remove(context, favoriteId)
                } else {
                    val pitches = tuning.physicalStringPitches.mapIndexed { index, pitch ->
                        "${tuning.displayNoteNames?.get(index) ?: pitch.noteName}${pitch.octave}"
                    }.joinToString(" · ")
                    FavoriteRepository.add(
                        context,
                        UserFavorite(
                            id = favoriteId,
                            type = FavoriteType.TUNING,
                            title = tuning.displayName,
                            subtitle = instrument.displayName,
                            details = pitches
                        )
                    )
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (isFavorite) "★ Afinação salva" else "☆ Salvar afinação")
    }
}

@Composable
private fun TuningSummary(tuning: TuningDefinition) {
    Text("Notas das cordas (da mais grave para a mais aguda):")
    Text(tuning.physicalStringPitches.mapIndexed { index, pitch ->
        "${tuning.displayNoteNames?.get(index) ?: pitch.noteName}${pitch.octave}"
    }.joinToString("  · "))
    Text("Referência A4: ${tuning.referenceFrequencyHz.toInt()} Hz")
}

@Composable
private fun SelectionMenu(
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun HeadstockPreview(
    instrument: InstrumentDefinition,
    points: List<Pair<Float, Float>>
) {
    val outline = MaterialTheme.colorScheme.primary
    val fill = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
        val centerX = size.width / 2f
        val boardWidth = size.width * 0.18f
        val boardHeight = size.height * 0.82f
        val top = (size.height - boardHeight) / 2f
        drawRoundRect(
            color = fill,
            topLeft = Offset(centerX - boardWidth / 2f, top),
            size = Size(boardWidth, boardHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(boardWidth / 2f)
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(centerX - boardWidth / 2f, top),
            size = Size(boardWidth, boardHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(boardWidth / 2f),
            style = Stroke(width = 2.dp.toPx())
        )
        points.forEach { (x, y) ->
            val pegX = size.width * x
            val pegY = top + boardHeight * y
            drawLine(outline, Offset(centerX, pegY), Offset(pegX, pegY), strokeWidth = 2.dp.toPx())
            drawCircle(Color.White, radius = 7.dp.toPx(), center = Offset(pegX, pegY))
            drawCircle(outline, radius = 7.dp.toPx(), center = Offset(pegX, pegY), style = Stroke(width = 2.dp.toPx()))
        }
    }
}