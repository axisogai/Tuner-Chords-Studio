package com.tunerchords.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tunerchords.studio.core.instruments.HeadstockLayoutFactory
import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.TuningCatalog
import kotlinx.coroutines.launch

@Composable
fun HeadstockEditorScreen(
    onBack: () -> Unit,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferencesFlow = remember(context) { AppPreferencesRepository.observe(context) }
    val preferences by preferencesFlow.collectAsState(initial = AppPreferences())
    val instrument = InstrumentCatalog.all.firstOrNull { it.id == preferences.instrumentId }
        ?: InstrumentCatalog.guitar6
    val tuning = TuningCatalog.forInstrument(instrument)
        .firstOrNull { it.id == preferences.tuningId }
        ?: TuningCatalog.forInstrument(instrument).firstOrNull()
    val presets = remember(instrument.id) { HeadstockLayoutFactory.supportedPresets(instrument) }
    var selectedPresetId by rememberSaveable(instrument.id) {
        mutableStateOf(preferences.headstockPresetId.takeIf { id -> presets.any { it.id == id } }
            ?: presets.firstOrNull()?.id.orEmpty())
    }
    LaunchedEffect(instrument.id, preferences.headstockPresetId) {
        if (presets.any { it.id == preferences.headstockPresetId }) {
            selectedPresetId = preferences.headstockPresetId
        }
    }
    val selectedPreset = presets.firstOrNull { it.id == selectedPresetId } ?: presets.firstOrNull()
    val layout = selectedPreset?.let { HeadstockLayoutFactory.create(instrument, it) }
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier.fillMaxSize().background(StudioColors.Background).padding(horizontal = 16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = StudioColors.TextPrimary)
                    }
                    Column {
                        Text("Editor de Headstock", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
                        Text("${instrument.displayName} · ${instrument.courses.size} cursos · ${instrument.physicalStringCount} cordas",
                            style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary)
                    }
                }
                Button(
                    enabled = selectedPreset != null,
                    onClick = {
                        selectedPreset?.let { preset ->
                            scope.launch { AppPreferencesRepository.updateHeadstockPreset(context, preset.id) }
                            onSave(selectedPreset.id)
                        }
                    }
                ) { Text("Salvar") }
            }
        }
        item {
            Text("Disposição das tarraxas", color = StudioColors.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = preset.id == selectedPresetId,
                        onClick = { selectedPresetId = preset.id },
                        label = { Text(preset.displayName) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioColors.LavenderAccent)
                    )
                }
            }
            if (presets.isEmpty()) {
                Text("Não há uma disposição compatível cadastrada para este instrumento.", color = StudioColors.TextSecondary)
            }
        }
        item {
            Box(
                modifier = Modifier.fillMaxWidth().height(290.dp)
                    .background(StudioColors.CardSurface, RoundedCornerShape(18.dp)).padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (layout != null) {
                    HeadstockLayoutPreview(instrument, layout.pegs.map { it.normalizedX to it.normalizedY })
                } else {
                    Text("Prévia indisponível", color = StudioColors.TextSecondary)
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(18.dp), color = StudioColors.CardSurface,
                border = BorderStroke(1.dp, StudioColors.SubtleBorder), modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cursos e afinação", fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
                        Text("Visual apenas · não altera DSP", style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary)
                    }
                    instrument.courses.sortedBy { it.order }.forEachIndexed { index, course ->
                        val pitches = course.strings.mapIndexedNotNull { stringIndex, _ ->
                            tuning?.let { selectedTuning ->
                                val pitchIndex = instrument.courses.sortedBy { it.order }
                                    .take(index).sumOf { it.strings.size } + stringIndex
                                selectedTuning.physicalStringPitches.getOrNull(pitchIndex)?.let { pitch ->
                                    "${selectedTuning.displayNoteNames?.getOrNull(pitchIndex) ?: pitch.noteName}${pitch.octave}"
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${course.order + 1}º curso · ${pitches.joinToString(" + ").ifBlank { "Afinação não cadastrada" }}",
                                    color = StudioColors.TextPrimary)
                                Text(
                                    when (course.relation.name) {
                                        "OCTAVE" -> "Oitava (8va)"
                                        "UNISON" -> "Uníssono (=)"
                                        "SINGLE" -> "Corda simples"
                                        else -> "Relação personalizada"
                                    },
                                    style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("A disposição altera apenas a representação visual das tarraxas. A quantidade de cordas, os cursos, a afinação e o processamento de áudio permanecem inalterados.",
                style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary)
        }
    }
}

@Composable
private fun HeadstockLayoutPreview(
    instrument: InstrumentDefinition,
    pegPoints: List<Pair<Float, Float>>
) {
    val accent = MaterialTheme.colorScheme.primary
    val stringColor = MaterialTheme.colorScheme.onSurfaceVariant
    val boardFill = MaterialTheme.colorScheme.surfaceVariant
    Canvas(Modifier.fillMaxWidth().height(250.dp)) {
        val centerX = size.width / 2f
        val boardWidth = size.width * 0.19f
        val boardHeight = size.height * 0.88f
        val top = (size.height - boardHeight) / 2f
        drawRoundRect(
            color = boardFill,
            topLeft = Offset(centerX - boardWidth / 2f, top),
            size = androidx.compose.ui.geometry.Size(boardWidth, boardHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(boardWidth / 2f)
        )
        drawRoundRect(
            color = accent, topLeft = Offset(centerX - boardWidth / 2f, top),
            size = androidx.compose.ui.geometry.Size(boardWidth, boardHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(boardWidth / 2f),
            style = Stroke(width = 2.dp.toPx())
        )
        pegPoints.forEach { (x, y) ->
            val pegX = size.width * x
            val pegY = top + boardHeight * y
            drawLine(stringColor, Offset(centerX, pegY), Offset(pegX, pegY), strokeWidth = 2.dp.toPx())
            drawCircle(Color.White, radius = 7.dp.toPx(), center = Offset(pegX, pegY))
            drawCircle(accent, radius = 7.dp.toPx(), center = Offset(pegX, pegY), style = Stroke(width = 2.dp.toPx()))
        }
    }
}
