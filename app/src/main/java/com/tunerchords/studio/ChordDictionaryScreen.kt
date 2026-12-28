package com.tunerchords.studio

import android.content.res.Configuration
import android.graphics.Paint as NativePaint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.TuningCatalog
import com.tunerchords.studio.core.instruments.TuningDefinition
import com.tunerchords.studio.core.music.ChordFingering
import com.tunerchords.studio.core.music.ChordFingeringGenerator
import com.tunerchords.studio.core.music.ChordFormula
import com.tunerchords.studio.core.music.ChordFormulaCatalog
import com.tunerchords.studio.core.music.ChordInterval
import com.tunerchords.studio.core.music.ChordInversion
import com.tunerchords.studio.core.music.ChordSearchQuery
import com.tunerchords.studio.core.music.ChordShapeDatabase
import com.tunerchords.studio.core.music.ChordVoicingAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val rootNoteNames = listOf(
    "Cb", "C", "C#", "Db", "D", "D#", "Eb", "E", "E#", "Fb", "F", "F#", "Gb",
    "G", "G#", "Ab", "A", "A#", "Bb", "B", "B#"
)
private val naturalRootNoteNames = listOf("C", "D", "E", "F", "G", "A", "B")

private val naturalPitchClasses = mapOf(
    'C' to 0, 'D' to 2, 'E' to 4, 'F' to 5, 'G' to 7, 'A' to 9, 'B' to 11
)

private val naturalLetters = "CDEFGAB"

private fun spellChordTone(root: String, interval: ChordInterval): String {
    val rootLetter = root.first()
    val rootAccidental = root.drop(1)
    val rootPitchClass = (naturalPitchClasses.getValue(rootLetter) +
        when (rootAccidental) {
            "#" -> 1
            "b" -> -1
            else -> 0
        } + 12) % 12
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

private fun formulaGroupIds(group: String): Set<String> = when (group) {
    "M" -> setOf("maj", "maj7", "6")
    "m" -> setOf("m", "m6", "m7")
    "dim" -> setOf("dim", "dim7", "m7b5")
    "aum" -> setOf("aug")
    "7" -> setOf("7", "7b9", "7#9", "7#11")
    "5" -> setOf("5", "sus2", "sus4")
    "9" -> setOf("9", "maj9", "m9", "m11", "13", "maj13", "m13")
    "add" -> setOf("add9", "add11")
    else -> emptySet()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChordDictionaryScreen(
    initialRootNote: String = "C",
    initialFormulaId: String = "maj",
    onOpenDetail: (String, ChordFormula, ChordFingering, InstrumentDefinition, TuningDefinition) -> Unit = { _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val preferencesFlow = remember(context) { AppPreferencesRepository.observe(context) }
    val appPreferences by preferencesFlow.collectAsState(initial = AppPreferences())
    val instrument = InstrumentCatalog.all.firstOrNull { it.id == appPreferences.instrumentId }
        ?: InstrumentCatalog.guitar6
    val tuning = TuningCatalog.forInstrument(instrument)
        .firstOrNull { it.id == appPreferences.tuningId }
    val chordDatabase by produceState<ChordShapeDatabase?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) { ChordShapeDatabase.load(context) }
    }
    val loadedChordDatabase = chordDatabase
    val courseLabels = remember(instrument.id, tuning?.id) {
        var pitchIndex = 0
        instrument.courses.sortedBy { it.order }.map { course ->
            course.strings.sortedBy { it.orderInCourse }.mapNotNull {
                tuning?.physicalStringPitches?.getOrNull(pitchIndex++)?.let { pitch ->
                    "${pitch.noteName}${pitch.octave}"
                }
            }.joinToString("/")
        }
    }

    var rootNote by rememberSaveable { mutableStateOf(initialRootNote) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFormulaId by rememberSaveable { mutableStateOf(initialFormulaId) }
    var selectedFormulaGroup by rememberSaveable {
        mutableStateOf(
            when (initialFormulaId) {
                "m", "m6", "m7" -> "m"
                "dim", "dim7", "m7b5" -> "dim"
                "aug" -> "aum"
                "7", "7b9", "7#9", "7#11" -> "7"
                "5", "sus2", "sus4" -> "5"
                "9", "maj9", "m9", "m11", "13", "maj13", "m13" -> "9"
                "add9", "add11" -> "add"
                else -> "M"
            }
        )
    }
    var inversionMenuExpanded by remember { mutableStateOf(false) }
    var inversionFilter by rememberSaveable { mutableStateOf("all") }

    val formulaGroups = listOf("M", "m", "dim", "aum", "7", "5", "9", "add")
    val formulas = remember(searchQuery) {
        ChordSearchQuery.parse(searchQuery)?.let { listOf(it.formula) }
            ?: ChordFormulaCatalog.search(searchQuery)
    }
    val groupedFormulas = remember(formulas, selectedFormulaGroup, searchQuery) {
        if (searchQuery.isNotBlank()) return@remember formulas
        val ids = formulaGroupIds(selectedFormulaGroup)
        formulas.filter { it.id in ids }
    }
    val selectedFormula = groupedFormulas.firstOrNull { it.id == selectedFormulaId }
        ?: groupedFormulas.firstOrNull()

    val fingerings by produceState(
        initialValue = emptyList<ChordFingering>(),
        rootNote,
        selectedFormula?.id,
        instrument.id,
        tuning?.id,
        loadedChordDatabase
    ) {
        value = if (selectedFormula == null || tuning == null || loadedChordDatabase == null) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                loadedChordDatabase.find(instrument, tuning, rootNote, selectedFormula)
                    ?: ChordFingeringGenerator.generate(
                        instrument = instrument,
                        tuning = tuning,
                        rootNote = rootNote,
                        formula = selectedFormula,
                        maxFret = 12,
                        maxFretSpan = 4,
                        maxResults = 8
                    )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cabeçalho com título e selo Offline
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Dicionário de Acordes",
                    style = MaterialTheme.typography.titleLarge,
                    color = StudioColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${instrument.displayName} · ${tuning?.displayName ?: "Afinação não definida"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioColors.CardSurface,
                border = BorderStroke(1.dp, StudioColors.SubtleBorder)
            ) {
                Text(
                    text = "● Offline",
                    color = StudioColors.TunedGreen,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Campo de busca
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { query ->
                searchQuery = query
                ChordSearchQuery.parse(query)?.let { parsed ->
                    rootNote = parsed.rootNote
                    selectedFormulaId = parsed.formula.id
                    inversionFilter = "all"
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            placeholder = {
                Text(
                    text = "Buscar acorde (ex: C, C#, Cb, Cadd9, Caum)…",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = StudioColors.CardSurface,
                unfocusedContainerColor = StudioColors.CardSurface,
                unfocusedBorderColor = StudioColors.SubtleBorder,
                focusedBorderColor = StudioColors.LavenderAccent,
                focusedTextColor = StudioColors.TextPrimary,
                unfocusedTextColor = StudioColors.TextPrimary,
                focusedPlaceholderColor = StudioColors.TextSecondary,
                unfocusedPlaceholderColor = StudioColors.TextSecondary
            )
        )

        // Bloco compacto de seleção: fundamental, acidentes, famílias e fórmulas
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = StudioColors.CardSurface,
            border = BorderStroke(1.dp, StudioColors.SubtleBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Linha de notas naturais + acidentes # e ♭
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    naturalRootNoteNames.forEach { note ->
                        val isSelected = rootNote == note
                        Surface(
                            onClick = {
                                rootNote = note
                                searchQuery = ""
                                inversionFilter = "all"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) StudioColors.LavenderAccent else StudioColors.Background,
                            contentColor = if (isSelected) Color.White else StudioColors.TextPrimary,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) StudioColors.LavenderAccent else StudioColors.SubtleBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            val letter = rootNote.firstOrNull() ?: 'C'
                            val natural = letter.toString()
                            rootNote = if (rootNote.endsWith("#")) {
                                natural
                            } else {
                                "$letter#".takeIf { it in rootNoteNames } ?: natural
                            }
                            searchQuery = ""
                            inversionFilter = "all"
                        },
                        modifier = Modifier
                            .weight(0.75f)
                            .height(34.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = if (rootNote.endsWith("#")) StudioColors.LavenderAccent else StudioColors.Background,
                        contentColor = if (rootNote.endsWith("#")) Color.White else StudioColors.TextPrimary,
                        border = BorderStroke(
                            1.dp,
                            if (rootNote.endsWith("#")) StudioColors.LavenderAccent else StudioColors.SubtleBorder
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "#",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            val letter = rootNote.firstOrNull() ?: 'C'
                            val natural = letter.toString()
                            rootNote = if (rootNote.endsWith("b")) {
                                natural
                            } else {
                                "$letter" + "b".takeIf { "${letter}b" in rootNoteNames }.orEmpty()
                            }
                            searchQuery = ""
                            inversionFilter = "all"
                        },
                        modifier = Modifier
                            .weight(0.75f)
                            .height(34.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = if (rootNote.endsWith("b")) StudioColors.LavenderAccent else StudioColors.Background,
                        contentColor = if (rootNote.endsWith("b")) Color.White else StudioColors.TextPrimary,
                        border = BorderStroke(
                            1.dp,
                            if (rootNote.endsWith("b")) StudioColors.LavenderAccent else StudioColors.SubtleBorder
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "♭",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }

                // Linha de famílias de acordes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    formulaGroups.forEach { group ->
                        val isSelected = group == selectedFormulaGroup && searchQuery.isBlank()
                        Surface(
                            onClick = {
                                searchQuery = ""
                                selectedFormulaGroup = group
                                val ids = formulaGroupIds(group)
                                selectedFormulaId = formulas.firstOrNull { it.id in ids }?.id ?: ""
                                inversionFilter = "all"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) StudioColors.LavenderAccent else StudioColors.Background,
                            contentColor = if (isSelected) Color.White else StudioColors.TextPrimary,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) StudioColors.LavenderAccent else StudioColors.SubtleBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = group,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Chips de fórmulas do grupo selecionado
                if (groupedFormulas.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        groupedFormulas.forEach { formula ->
                            val isSelected = formula.id == selectedFormula?.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedFormulaId = formula.id
                                    inversionFilter = "all"
                                },
                                modifier = Modifier.heightIn(min = 30.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = StudioColors.Background,
                                    labelColor = StudioColors.TextSecondary,
                                    selectedContainerColor = StudioColors.LavenderAccent,
                                    selectedLabelColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = StudioColors.SubtleBorder,
                                    selectedBorderColor = StudioColors.LavenderAccent
                                ),
                                label = {
                                    Text(
                                        text = if (formula.symbol.isBlank()) "M" else formula.symbol,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        if (searchQuery.isNotBlank() && formulas.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = StudioColors.CardSurface,
                border = BorderStroke(1.dp, StudioColors.SubtleBorder)
            ) {
                Text(
                    text = "Nenhuma fórmula encontrada para “$searchQuery”.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (selectedFormula != null) {
            SelectedChordFingerings(
                rootNote = rootNote,
                formula = selectedFormula,
                tuningName = tuning?.displayName,
                instrumentName = instrument.displayName,
                stringLabels = courseLabels,
                fingerings = fingerings,
                hasTuning = tuning != null,
                inversionFilter = inversionFilter,
                onInversionFilterChange = { inversionFilter = it },
                isLandscape = isLandscape,
                inversionMenuExpanded = inversionMenuExpanded,
                onInversionMenuExpandedChange = { inversionMenuExpanded = it },
                onOpenDetail = { fingering ->
                    if (tuning != null) {
                        onOpenDetail(rootNote, selectedFormula, fingering, instrument, tuning)
                    }
                }
            )
        }
    }
}

@Composable
private fun InfoHint(message: String) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Informações",
                tint = StudioColors.LavenderAccent,
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioColors.TextPrimary
                    )
                },
                onClick = { expanded = false }
            )
        }
    }
}

@Composable
private fun ChordFormulaCard(
    rootNote: String,
    formula: ChordFormula,
    selected: Boolean,
    onClick: () -> Unit
) {
    val chordNotes = formula.intervals
        .map { spellChordTone(rootNote, it) }
        .distinct()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = StudioColors.CardSurface),
        border = BorderStroke(
            1.dp,
            if (selected) StudioColors.LavenderAccent else StudioColors.SubtleBorder
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = rootNote + formula.symbol + if (selected) "  · selecionado" else "",
                style = MaterialTheme.typography.titleLarge,
                color = StudioColors.LavenderAccent
            )
            Text(
                text = formula.name,
                style = MaterialTheme.typography.titleMedium,
                color = StudioColors.TextPrimary
            )
            Text(
                text = "Intervalos: ${formula.intervals.joinToString(" · ") { it.degree }}",
                style = MaterialTheme.typography.bodySmall,
                color = StudioColors.TextSecondary
            )
            Text(
                text = "Notas: ${chordNotes.joinToString(" – ")}",
                style = MaterialTheme.typography.bodySmall,
                color = StudioColors.TextSecondary
            )
        }
    }
}

@Composable
private fun ChordDiagram(
    fingering: ChordFingering,
    stringLabels: List<String>
) {
    val ink = StudioColors.TextPrimary
    val accent = StudioColors.LavenderAccent
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .width(if (fingering.courses.size >= 7) 280.dp else 220.dp)
                .height(220.dp)
        ) {
            val count = fingering.courses.size
            if (count < 2) return@Canvas
            val unit = size.minDimension
            val left = size.width * 0.20f
            val right = size.width * 0.96f
            val top = size.height * 0.18f
            val bottom = size.height * 0.95f
            val diagramTextSize = unit * 0.055f
            val labelFontScale = when {
                count >= 12 -> 0.72f
                count >= 7 -> 0.72f
                else -> 1f
            }
            val stringGap = (right - left) / (count - 1)
            val fretGap = (bottom - top) / 4f
            val native = drawContext.canvas.nativeCanvas
            val labelPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                color = ink.toArgb()
                textSize = diagramTextSize * labelFontScale
                textAlign = NativePaint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val fretPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                color = ink.copy(alpha = 0.8f).toArgb()
                textSize = diagramTextSize * 0.92f
                textAlign = NativePaint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val numberPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = diagramTextSize * 0.95f
                textAlign = NativePaint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val gridColor = ink.copy(alpha = 0.65f)

            for (stringIndex in 0 until count) {
                val x = left + stringIndex * stringGap
                val label = stringLabels.getOrNull(stringIndex).orEmpty()
                if (label.isNotBlank()) {
                    val pairedLabels = label.split('/').filter { it.isNotBlank() }
                    if (pairedLabels.size > 1) {
                        val originalSize = labelPaint.textSize
                        labelPaint.textSize = diagramTextSize * 0.68f
                        native.drawText(pairedLabels[0], x, size.height * 0.045f, labelPaint)
                        native.drawText(pairedLabels[1], x, size.height * 0.105f, labelPaint)
                        labelPaint.textSize = originalSize
                    } else {
                        native.drawText(label, x, size.height * 0.075f, labelPaint)
                    }
                }
            }

            for (fretLine in 0..4) {
                val y = top + fretLine * fretGap
                drawLine(
                    color = gridColor,
                    start = Offset(left, y),
                    end = Offset(right, y),
                    strokeWidth = if (fretLine == 0 && fingering.baseFret == 1) unit * 0.018f else unit * 0.006f
                )
            }

            for (stringIndex in 0 until count) {
                val x = left + stringIndex * stringGap
                drawLine(
                    color = gridColor,
                    start = Offset(x, top),
                    end = Offset(x, bottom),
                    strokeWidth = if (stringIndex == 0 || stringIndex == count - 1) unit * 0.009f else unit * 0.006f
                )
            }

            for (fretOffset in 0 until 4) {
                val y = top + (fretOffset + 0.5f) * fretGap + 4f
                native.drawText((fingering.baseFret + fretOffset).toString(), left - unit * 0.035f, y, fretPaint)
            }
            native.drawText(
                if (fingering.baseFret == 1) "P" else "${fingering.baseFret}ª",
                left - 9f,
                top - 8f,
                fretPaint
            )

            val barreGroups = fingering.courses.mapIndexedNotNull { index, course ->
                if (course.fret != null && course.fret > 0 && course.fingerNumber in fingering.barres) {
                    Triple(index, course.fret, course.fingerNumber)
                } else {
                    null
                }
            }.groupBy { it.second to it.third }

            barreGroups.forEach { (key, group) ->
                if (group.size >= 2) {
                    val firstX = left + group.minOf { it.first } * stringGap
                    val lastX = left + group.maxOf { it.first } * stringGap
                    val y = top + (key.first - fingering.baseFret + 0.5f) * fretGap
                    drawLine(
                        color = accent,
                        start = Offset(firstX, y),
                        end = Offset(lastX, y),
                        strokeWidth = unit * 0.063f,
                        cap = StrokeCap.Round
                    )
                    native.drawText(
                        key.second.toString(),
                        (firstX + lastX) / 2f,
                        y + diagramTextSize * 0.32f,
                        numberPaint
                    )
                }
            }

            fingering.courses.forEachIndexed { index, course ->
                val x = left + index * stringGap
                when {
                    course.fret == null -> native.drawText("×", x, top - diagramTextSize * 0.5f, labelPaint)
                    course.fret == 0 -> native.drawText("○", x, top - 8f, labelPaint)
                    else -> {
                        val y = top + (course.fret - fingering.baseFret + 0.5f) * fretGap
                        if (y >= top && y <= bottom) {
                            drawCircle(color = accent, radius = unit * 0.037f, center = Offset(x, y))
                            if (course.fingerNumber > 0 && course.fingerNumber !in fingering.barres) {
                                native.drawText(
                                    course.fingerNumber.toString(),
                                    x,
                                    y + diagramTextSize * 0.32f,
                                    numberPaint
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedChordFingerings(
    rootNote: String,
    formula: ChordFormula,
    tuningName: String?,
    instrumentName: String,
    stringLabels: List<String>,
    fingerings: List<ChordFingering>,
    hasTuning: Boolean,
    inversionFilter: String,
    onInversionFilterChange: (String) -> Unit,
    isLandscape: Boolean,
    inversionMenuExpanded: Boolean,
    onInversionMenuExpandedChange: (Boolean) -> Unit,
    onOpenDetail: (ChordFingering) -> Unit
) {
    val context = LocalContext.current
    val favoritesFlow = remember(context) { FavoriteRepository.observe(context) }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    val favoriteScope = rememberCoroutineScope()
    val favoriteId = "chord:$instrumentName:$tuningName:$rootNote:${formula.id}"
    val isFavorite = favorites.any { it.id == favoriteId }
    val inversionOptions = listOf(
        ChordInversion.ROOT,
        ChordInversion.FIRST,
        ChordInversion.SECOND,
        ChordInversion.THIRD,
        ChordInversion.OTHER
    )
    val visibleFingerings = fingerings.filter { fingering ->
        inversionFilter == "all" || ChordVoicingAnalyzer.analyze(fingering, rootNote, formula).inversion.id == inversionFilter
    }

    LaunchedEffect(rootNote, formula.id, instrumentName, tuningName, inversionFilter, visibleFingerings) {
        if (hasTuning && visibleFingerings.isNotEmpty()) {
            HistoryRepository.recordChordLookup(
                context = context,
                rootNote = rootNote,
                formulaSymbol = formula.symbol,
                formulaId = formula.id,
                instrumentName = instrumentName,
                tuningName = tuningName,
                inversion = inversionFilter,
                fingeringSummary = visibleFingerings.take(4).joinToString(" · ") { it.fretNotation }
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Barra de filtro de inversão + favorito do acorde
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Inversão",
                style = MaterialTheme.typography.labelMedium,
                color = StudioColors.TextSecondary
            )
            Box {
                val selectedInversionLabel = when (inversionFilter) {
                    "all" -> "Todas"
                    ChordInversion.ROOT.id -> "Fundamental"
                    ChordInversion.FIRST.id -> "1ª inversão"
                    ChordInversion.SECOND.id -> "2ª inversão"
                    ChordInversion.THIRD.id -> "3ª inversão"
                    else -> "Outras"
                }
                OutlinedButton(
                    onClick = { onInversionMenuExpandedChange(true) },
                    modifier = Modifier.heightIn(min = 32.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioColors.SubtleBorder)
                ) {
                    Text(
                        text = selectedInversionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioColors.TextPrimary
                    )
                }
                DropdownMenu(
                    expanded = inversionMenuExpanded,
                    onDismissRequest = { onInversionMenuExpandedChange(false) }
                ) {
                    DropdownMenuItem(
                        text = { Text("Todas") },
                        onClick = {
                            onInversionFilterChange("all")
                            onInversionMenuExpandedChange(false)
                        }
                    )
                    inversionOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                onInversionFilterChange(option.id)
                                onInversionMenuExpandedChange(false)
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = {
                    favoriteScope.launch {
                        if (isFavorite) {
                            FavoriteRepository.remove(context, favoriteId)
                        } else {
                            FavoriteRepository.add(
                                context,
                                UserFavorite(
                                    id = favoriteId,
                                    type = FavoriteType.CHORD,
                                    title = "$rootNote${formula.symbol}",
                                    subtitle = "$instrumentName · ${tuningName ?: "Afinação não definida"}",
                                    details = formula.name
                                )
                            )
                        }
                    }
                }
            ) {
                Text(
                    text = if (isFavorite) "★" else "☆",
                    color = StudioColors.LavenderAccent,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        when {
            !hasTuning -> {
                Text(
                    text = "As digitações serão exibidas quando houver uma afinação cadastrada para este instrumento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
                )
            }
            fingerings.isEmpty() -> {
                Text(
                    text = "Procurando digitações para $rootNote${formula.symbol}…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioColors.TextSecondary
                )
            }
            visibleFingerings.isEmpty() -> {
                Text(
                    text = "Nenhuma posição encontrada para esta inversão. Experimente outra inversão ou exiba todas as posições.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
                )
            }
            else -> {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = if (isLandscape) 2 else 1,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleFingerings.take(4).forEachIndexed { index, fingering ->
                        val voicingAnalysis = ChordVoicingAnalyzer.analyze(fingering, rootNote, formula)
                        val voicingId = "voicing:$instrumentName:$tuningName:$rootNote:${formula.id}:${fingering.fretNotation}"
                        val isVoicingFavorite = favorites.any { it.id == voicingId }

                        Card(
                            modifier = if (isLandscape) Modifier.weight(1f) else Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioColors.CardSurface),
                            border = BorderStroke(1.dp, StudioColors.SubtleBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = StudioColors.Background,
                                        border = BorderStroke(1.dp, StudioColors.SubtleBorder)
                                    ) {
                                        Text(
                                            text = "Opção ${index + 1} · ${fingering.difficulty.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioColors.TextSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        InfoHint(
                                            "Dificuldade estimada: ${fingering.difficulty.explanation}. " +
                                                "As cordas aparecem da mais grave à mais aguda; × indica corda abafada e ○ corda solta. " +
                                                "Os números indicam os dedos; a linha superior mais grossa representa a pestana."
                                        )
                                        IconButton(
                                            onClick = {
                                                favoriteScope.launch {
                                                    if (isVoicingFavorite) {
                                                        FavoriteRepository.remove(context, voicingId)
                                                    } else {
                                                        FavoriteRepository.add(
                                                            context,
                                                            UserFavorite(
                                                                id = voicingId,
                                                                type = FavoriteType.VOICING,
                                                                title = "$rootNote${formula.symbol} · posição ${index + 1}",
                                                                subtitle = "$instrumentName · ${tuningName ?: "Afinação não definida"}",
                                                                details = "${fingering.fretNotation} · ${voicingAnalysis.description}"
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Text(
                                            if (isVoicingFavorite) "★" else "☆",
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "$rootNote${formula.symbol}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = StudioColors.TextPrimary,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                )
                                Text(
                                    formula.name,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            ChordDiagram(fingering, stringLabels)
                            OutlinedButton(onClick = { onOpenDetail(fingering) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Ver braço completo")
                            }
                            Text(voicingAnalysis.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            Text(fingering.fretNotation, style = MaterialTheme.typography.titleLarge)
                            Text(
                                fingering.sourceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                        }
                    }
                }
                }
            }
        }
    }
}
