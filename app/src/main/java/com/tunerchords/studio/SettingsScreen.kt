package com.tunerchords.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tunerchords.studio.core.instruments.HeadstockLayoutFactory
import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.InstrumentFamily
import com.tunerchords.studio.core.instruments.TuningCatalog
import com.tunerchords.studio.core.instruments.TuningDefinition
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onEditHeadstock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferencesFlow = remember(context) { AppPreferencesRepository.observe(context) }
    val appPreferences by preferencesFlow.collectAsState(initial = AppPreferences())
    val scope = rememberCoroutineScope()
    val instruments = InstrumentCatalog.all
    val instrument = instruments.firstOrNull { it.id == appPreferences.instrumentId }
        ?: InstrumentCatalog.guitar6
    val tunings = TuningCatalog.forInstrument(instrument)
    val selectedTuning = tunings.firstOrNull { it.id == appPreferences.tuningId }
    val presets = HeadstockLayoutFactory.supportedPresets(instrument)
    val selectedPreset = presets.firstOrNull { it.id == appPreferences.headstockPresetId }
        ?: presets.firstOrNull()
    val layout = selectedPreset?.let { HeadstockLayoutFactory.create(instrument, it) }
    val referenceHz = appPreferences.referenceA4Hz.toInt()
    var helpVisible by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar",
                    tint = StudioColors.TextPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Ajustes", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
                Surface(shape = RoundedCornerShape(50), color = StudioColors.CardSurface) {
                    Text("Versão 1.2.0 · Offline", style = MaterialTheme.typography.labelSmall,
                        color = StudioColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
            IconButton(onClick = { helpVisible = true }) {
                Text("?", color = StudioColors.TextSecondary,
                    style = MaterialTheme.typography.titleLarge)
            }
        }
        if (helpVisible) {
            AlertDialog(
                onDismissRequest = { helpVisible = false },
                title = { Text("Sobre os ajustes") },
                text = { Text("Configure o instrumento, a afinação, o headstock e a frequência de referência do afinador. As preferências são armazenadas localmente.") },
                confirmButton = {
                    TextButton(onClick = { helpVisible = false }) { Text("Entendi") }
                }
            )
        }

        SettingsSectionCard(title = "INSTRUMENTO E HEADSTOCK") {
            SettingsInfoRow(
                title = "Instrumento ativo",
                subtitle = instrument.displayName,
                trailing = "Alterar"
            ) {
                SelectionMenu(
                    selected = instrument.displayName,
                    options = instruments.map { it.displayName },
                    onSelected = { name ->
                        val next = instruments.first { it.displayName == name }
                        val nextTuningId = if (next.family == InstrumentFamily.VIOLA_CAIPIRA) ""\n                            else TuningCatalog.forInstrument(next).firstOrNull()?.id.orEmpty()
                        val nextPresetId = HeadstockLayoutFactory.supportedPresets(next).firstOrNull()?.id.orEmpty()
                        scope.launch {
                            AppPreferencesRepository.updateInstrumentSetup(
                                context, next.id, nextTuningId, nextPresetId
                            )
                        }
                    }
                )
            }
            SettingsInfoRow(
                title = "Afinação",
                subtitle = selectedTuning?.displayName\n                    ?: if (tunings.isEmpty()) "Nenhuma afinação cadastrada" else "Selecione uma afinação",
                trailing = if (tunings.isEmpty()) "—" else "Alterar"
            ) {
                if (tunings.isNotEmpty()) {
                    SelectionMenu(
                        selected = selectedTuning?.displayName ?: "Selecione uma afinação",
                        options = tunings.map { it.displayName },
                        onSelected = { name ->
                            val nextId = tunings.first { it.displayName == name }.id
                            scope.launch { AppPreferencesRepository.updateTuning(context, nextId) }
                        }
                    )
                }
            }
            selectedTuning?.let { tuning ->
                TuningSummary(tuning)
                FavoriteTuningAction(tuning, instrument)
            }
            SettingsInfoRow(
                title = "Cursos e cordas duplas",
                subtitle = "${instrument.courses.size} cursos · ${instrument.courses.sumOf { it.strings.size }} cordas físicas · ${instrument.courses.count { it.strings.size > 1 }} cursos duplos",
                trailing = "Configurado"
            )
            SettingsInfoRow(
                title = "Configuração do headstock",
                subtitle = selectedPreset?.let { "${it.displayName} · ${layout?.pegs?.size ?: 0} tarraxas" }
                    ?: "Sem disposição compatível cadastrada",
                trailing = "Editar",
                onClick = onEditHeadstock
            )
            if (layout != null) {
                HeadstockPreview(layout.pegs.map { it.normalizedX to it.normalizedY })
            }
        }

        SettingsSectionCard(title = "AFINADOR E ÁUDIO") {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Frequência de referência (A4)", fontWeight = FontWeight.Medium,
                            color = StudioColors.TextPrimary)
                        Text("Calibração entre 430 e 450 Hz", style = MaterialTheme.typography.bodySmall,
                            color = StudioColors.TextSecondary)
                    }
                    Text("$referenceHz Hz", color = StudioColors.TextPrimary,
                        style = MaterialTheme.typography.titleMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                AppPreferencesRepository.updateReferenceA4(
                                    context, (appPreferences.referenceA4Hz - 1f).coerceAtLeast(430f)
                                )
                            }
                        }
                    ) { Text("−") }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                AppPreferencesRepository.updateReferenceA4(
                                    context, (appPreferences.referenceA4Hz + 1f).coerceAtMost(450f)
                                )
                            }
                        }
                    ) { Text("+") }
                    OutlinedButton(
                        onClick = { scope.launch { AppPreferencesRepository.updateReferenceA4(context, 440f) } }
                    ) { Text("Reset 440") }
                }
                Text(
                    "O afinador usa o microfone do aparelho. A entrada de áudio é ativada quando você inicia uma sessão.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
                )
            }
        }

        SettingsSectionCard(title = "DIAGRAMAS E ACESSIBILIDADE") {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("As opções de mão destra/canhota e de rótulos das notas ficam disponíveis diretamente na visualização do braço do acorde.",
                    color = StudioColors.TextPrimary)
                Text("As notas e oitavas são obtidas da afinação selecionada; esta tela não altera a configuração dos diagramas.",
                    style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary)
            }
        }

        SettingsSectionCard(title = "DADOS LOCAIS") {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Preferências, favoritos e histórico são armazenados localmente no aparelho.",
                    color = StudioColors.TextPrimary)
                Text("O aplicativo funciona offline e não envia suas gravações de áudio para um servidor.",
                    style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = StudioColors.TextSecondary,
            modifier = Modifier.padding(start = 4.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioColors.CardSurface,
            border = BorderStroke(1.dp, StudioColors.SubtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsInfoRow(
    title: String,
    subtitle: String,
    trailing: String,
    onClick: (() -> Unit)? = null,
    extra: @Composable () -> Unit = {}
) {
    Column {
        Surface(
            onClick = { onClick?.invoke() },
            enabled = onClick != null,
            color = StudioColors.CardSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Medium, color = StudioColors.TextPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary)
                }
                Text(trailing, color = StudioColors.LavenderInteractive)
            }
        }
        extra()
    }
}

@Composable
private fun FavoriteTuningAction(tuning: TuningDefinition, instrument: InstrumentDefinition) {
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(if (isFavorite) "★ Afinação salva" else "☆ Salvar afinação")
    }
}

@Composable
private fun TuningSummary(tuning: TuningDefinition) {
    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("Notas das cordas · da mais grave para a mais aguda", style = MaterialTheme.typography.bodySmall,
            color = StudioColors.TextSecondary)
        Text(tuning.physicalStringPitches.mapIndexed { index, pitch ->
            "${tuning.displayNoteNames?.get(index) ?: pitch.noteName}${pitch.octave}"
        }.joinToString("  · "), color = StudioColors.TextPrimary)
    }
}

@Composable
private fun SelectionMenu(
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp)) {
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
private fun HeadstockPreview(points: List<Pair<Float, Float>>) {
    val outline = MaterialTheme.colorScheme.primary
    val fill = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = Modifier.fillMaxWidth().height(170.dp).padding(horizontal = 12.dp)) {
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
