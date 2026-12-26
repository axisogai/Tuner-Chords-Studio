package com.tunerchords.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalDensity
import com.tunerchords.studio.core.audio.ChordAudioPlayer
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.TuningDefinition
import com.tunerchords.studio.core.music.ChordFormula
import com.tunerchords.studio.core.music.ChordFingering
import com.tunerchords.studio.core.music.ChordVoicingAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val fretboardPitchNames = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
private val fretboardPitchClasses = mapOf(
    "C" to 0, "C♯" to 1, "D♭" to 1, "D" to 2, "D♯" to 3, "E♭" to 3,
    "E" to 4, "F♭" to 4, "F" to 5, "E♯" to 5, "F♯" to 6, "G♭" to 6,
    "G" to 7, "G♯" to 8, "A♭" to 8, "A" to 9, "A♯" to 10, "B♭" to 10,
    "B" to 11, "C♭" to 11, "B♯" to 0
)

private data class PhysicalFretboardRow(
    val courseIndex: Int,
    val physicalStringIndex: Int,
    val displayCourseIndex: Int
)

@Composable
fun ChordDetailFretboardScreen(
    rootNote: String,
    formula: ChordFormula,
    fingering: ChordFingering,
    instrument: InstrumentDefinition,
    tuning: TuningDefinition,
    onBack: () -> Unit,
    onSimplify: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fullFretboard by rememberSaveable { mutableStateOf(true) }
    var leftHanded by rememberSaveable { mutableStateOf(false) }
    // Os nomes das cordas ficam permanentemente visíveis nos dois lados do braço.
    val showTopLabels = true
    val showBaseLabels = true
    val context = LocalContext.current
    val audioPlayer = remember { ChordAudioPlayer() }
    var audioStatus by rememberSaveable { mutableStateOf("Pronto para ouvir") }
    var highlightedNote by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var notePlaybackToken by remember { mutableStateOf(0) }
    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.close() }
    }
    val scope = rememberCoroutineScope()
    val playbackMutex = remember { Mutex() }

    fun playPreview(label: String, playback: () -> Boolean) {
        notePlaybackToken++
        highlightedNote = null
        audioStatus = "Preparando $label…"
        scope.launch {
            val success = withContext(Dispatchers.Default) {
                playbackMutex.withLock { runCatching(playback).getOrDefault(false) }
            }
            audioStatus = if (success) "Reproduzindo $label" else "Não foi possível reproduzir $label"
        }
    }
    fun playFretboardNote(physicalStringIndex: Int, fret: Int) {
        val token = ++notePlaybackToken
        highlightedNote = null
        audioStatus = "Preparando nota…"
        scope.launch {
            val success = withContext(Dispatchers.Default) {
                playbackMutex.withLock {
                    runCatching {
                        audioPlayer.playPhysicalString(
                            instrument = instrument,
                            tuning = tuning,
                            physicalStringIndex = physicalStringIndex,
                            fret = fret
                        )
                    }.getOrDefault(false)
                }
            }
            if (success) {
                highlightedNote = physicalStringIndex to fret
                audioStatus = "Reproduzindo nota · corda ${physicalStringIndex + 1}, casa $fret"
                delay(ChordAudioPlayer.DEFAULT_DURATION_MS.toLong())
                if (notePlaybackToken == token) highlightedNote = null
            } else {
                audioStatus = "Não foi possível reproduzir essa nota"
            }
        }
    }
    val favoritesFlow = remember(context) { FavoriteRepository.observe(context) }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    val favoriteId = "voicing:${instrument.displayName}:${tuning.displayName}:${rootNote}:${formula.id}:${fingering.fretNotation}"
    val isFavorite = favorites.any { it.id == favoriteId }
    val chordName = rootNote + formula.symbol
    val chordPitchClasses = remember(rootNote, formula) {
        val rootPc = fretboardPitchClasses[rootNote.replace("#", "♯").replace("b", "♭")]
            ?: fretboardPitchClasses[rootNote]
        if (rootPc == null) emptySet() else formula.intervals.map { (rootPc + it.semitones) % 12 }.toSet()
    }
    val rootColor = MaterialTheme.colorScheme.primary
    val chordToneColor = MaterialTheme.colorScheme.tertiary
    val fretCount = if (fullFretboard) 15 else 5
    val startFret = if (fullFretboard) 0 else (fingering.baseFret - 1).coerceAtLeast(0)
    val orderedCourses = remember(instrument) { instrument.courses.sortedBy { it.order } }
    val displayRows = remember(instrument, leftHanded) {
        val displayCourses = orderedCourses.mapIndexed { index, course -> index to course }
            .let { if (leftHanded) it.reversed() else it }
        buildList {
            displayCourses.forEachIndexed { displayIndex, (courseIndex, course) ->
                val physicalOffset = orderedCourses.take(courseIndex).sumOf { it.strings.size }
                course.strings.sortedBy { it.orderInCourse }.forEachIndexed { stringIndex, _ ->
                    add(PhysicalFretboardRow(courseIndex, physicalOffset + stringIndex, displayIndex))
                }
            }
        }
    }
    val hasPairedCourses = orderedCourses.any { it.strings.size > 1 }
    val compactPairedCourses = hasPairedCourses && displayRows.size >= 10
    // In 12-string instruments, bring the two physical strings of each course
    // closer while preserving a slightly larger gap between neighboring courses.
    val courseGapUnits = if (compactPairedCourses) 0.45f else if (hasPairedCourses) 0.12f else 0f
    val verticalMarginDp = if (compactPairedCourses) 16.dp else 10.dp
    val verticalMarginPx = with(LocalDensity.current) { verticalMarginDp.toPx() }
    // Spread every physical string across the available fretboard height.
    // The 12-string view fits all rows in the viewport; it never scrolls vertically.
    val fretboardCanvasHeightDp = 280.dp
    val rowSpacing = with(LocalDensity.current) {
        ((fretboardCanvasHeightDp - verticalMarginDp * 2).toPx() /
            totalRowUnits.coerceAtLeast(1f)).coerceAtLeast(1f)
    }
    val totalRowUnits = (displayRows.size - 1).coerceAtLeast(0) +
        (orderedCourses.size - 1).coerceAtLeast(0) * courseGapUnits
    val canvasHeight = fretboardCanvasHeightDp.value

    Column(
        modifier = modifier.fillMaxSize().background(StudioColors.Background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = StudioColors.TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(chordName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
                Text(instrument.displayName, style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary)
            }
            IconButton(onClick = {
                scope.launch {
                    if (isFavorite) FavoriteRepository.remove(context, favoriteId)
                    else FavoriteRepository.add(context, UserFavorite(
                        id = favoriteId, type = FavoriteType.VOICING,
                        title = "$chordName · ${fingering.difficulty.label}",
                        subtitle = "${instrument.displayName} · ${tuning.displayName}",
                        details = fingering.fretNotation
                    ))
                }
            }) {
                Icon(if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Remover dos favoritos" else "Salvar posição",
                    tint = StudioColors.LavenderInteractive)
            }
        }
        Text(
            formula.intervals.map { interval ->
                val rootPc = fretboardPitchClasses[rootNote.replace("#", "♯").replace("b", "♭")]
                    ?: fretboardPitchClasses[rootNote] ?: 0
                fretboardPitchNames[(rootPc + interval.semitones) % 12]
            }.distinct().joinToString("  "),
            color = StudioColors.TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = !fullFretboard, onClick = { fullFretboard = false },
                label = { Text("Diagrama tradicional") }, modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = fullFretboard, onClick = { fullFretboard = true },
                label = { Text("Braço completo") }, modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioColors.LavenderAccent)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !leftHanded, onClick = { leftHanded = false }, label = { Text("Destro") })
            FilterChip(selected = leftHanded, onClick = { leftHanded = true }, label = { Text("Canhoto") })
        }
        // A fixed-height viewport keeps the fretboard visible even when the screen
        // also contains audio and fingering cards. The drawing itself scrolls inside it.
        Box(
            modifier = Modifier.fillMaxWidth().height(300.dp)
                .background(StudioColors.CardSurface, RoundedCornerShape(16.dp))
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    // Use the full viewport width in landscape, even on compact phones.
                    // Portrait retains the wider board and horizontal panning.
                    val isLandscape = LocalConfiguration.current.orientation ==
                        Configuration.ORIENTATION_LANDSCAPE
                    val responsiveBoardWidth = if (isLandscape) {
                        maxWidth
                    } else {
                        (fretCount * 48 + 52).dp
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Canvas(
                        modifier = Modifier
                            .width(responsiveBoardWidth)
                            .height(canvasHeight.dp)
                            // Hit-test the rendered chord markers so each physical string/fret can be auditioned.
                            .pointerInput(
                                displayRows, tuning, chordPitchClasses, fretCount,
                                startFret, totalRowUnits, instrument, verticalMarginPx
                            ) {
                                detectTapGestures { tap ->
                                    val left = 250f
                                    val right = size.width.toFloat() - 12f
                                    val top = verticalMarginPx
                                    val bottom = size.height.toFloat() - verticalMarginPx
                                    val fretGap = (right - left) / fretCount
                                    val rowUnitGap = (bottom - top) /
                                        totalRowUnits.coerceAtLeast(1f)
                                    var nearestDistance = Float.MAX_VALUE
                                    var nearestString = -1
                                    var nearestFret = -1
                                    displayRows.forEachIndexed { rowIndex, row ->
                                        val y = top +
                                            (rowIndex + row.displayCourseIndex * courseGapUnits) *
                                            rowUnitGap + 4f
                                        val openPitch = tuning.physicalStringPitches
                                            .getOrNull(row.physicalStringIndex)
                                        val basePc = openPitch?.let {
                                            fretboardPitchClasses[it.noteName]
                                        }
                                        if (basePc != null) {
                                            for (fretOffset in 0..fretCount) {
                                                val pitchClass = (basePc + startFret + fretOffset) % 12
                                                if (pitchClass !in chordPitchClasses) continue
                                                val x = when (fretOffset) {
                                                    0 -> left - 30f
                                                    1 -> left + fretGap / 2f
                                                    else -> left + (fretOffset - 0.5f) * fretGap
                                                }
                                                val dx = tap.x - x
                                                val dy = tap.y - y
                                                val distance = dx * dx + dy * dy
                                                if (distance < nearestDistance) {
                                                    nearestDistance = distance
                                                    nearestString = row.physicalStringIndex
                                                    nearestFret = startFret + fretOffset
                                                }
                                            }
                                        }
                                    }
                                    val hitRadius = 18.dp.toPx()
                                    if (nearestString >= 0 &&
                                        nearestDistance <= hitRadius * hitRadius
                                    ) {
                                        playFretboardNote(nearestString, nearestFret)
                                    }
                                }
                            }
                    ) {
                    if (displayRows.isEmpty()) return@Canvas
                    val left = 250f
                    val right = size.width - 12f
                    val top = verticalMarginPx
                    val bottom = size.height - verticalMarginPx
                    val fretGap = (right - left) / fretCount
                    val rowUnitGap = (bottom - top) / totalRowUnits.coerceAtLeast(1f)
                    val lineColor = android.graphics.Color.LTGRAY
                    val native = drawContext.canvas.nativeCanvas
                    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        textSize = 11.sp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    val smallPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.LTGRAY
                        textSize = 9.sp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    for (fretLine in 0..fretCount) {
                        val x = left + fretLine * fretGap
                        drawLine(
                            color = androidx.compose.ui.graphics.Color(lineColor),
                            start = Offset(x, top), end = Offset(x, bottom),
                            strokeWidth = if (fretLine == 0 && startFret == 0) 5f else 1.5f
                        )
                        if (fretLine < fretCount) {
                            val label = (startFret + fretLine + 1).toString()
                            native.drawText(label, x + fretGap / 2f, 18f, smallPaint)
                        }
                    }

                    displayRows.forEachIndexed { rowIndex, row ->
                        val y = top + (rowIndex + row.displayCourseIndex * courseGapUnits) * rowUnitGap
                        val course = orderedCourses[row.courseIndex]
                        drawLine(
                            color = androidx.compose.ui.graphics.Color.LightGray,
                            start = Offset(left, y), end = Offset(right, y),
                            strokeWidth = if (course.strings.size > 1) 1.15f
                                else (displayRows.size - rowIndex).coerceAtLeast(1).toFloat() * 0.65f
                        )

                        val openPitch = tuning.physicalStringPitches.getOrNull(row.physicalStringIndex)
                        val displayName = openPitch?.let {
                            (tuning.displayNoteNames?.getOrNull(row.physicalStringIndex) ?: it.noteName) + it.octave
                        } ?: "—"
                        if (showTopLabels) {
                            native.drawText(displayName, 24f, y - 9f, smallPaint)
                        }
                        if (showBaseLabels) {
                            native.drawText(displayName, right - 8f, y + 4f, smallPaint)
                        }

                        if (openPitch != null) {
                            val basePc = fretboardPitchClasses[openPitch.noteName]
                            if (basePc != null) {
                                for (fretOffset in 0..fretCount) {
                                    val pc = (basePc + startFret + fretOffset) % 12
                                    if (pc !in chordPitchClasses) continue
                                    // Fret 0 is the open string at the nut. Fret 1 is
                                    // explicitly centered between the nut and first fret wire.
                                    val x = when (fretOffset) {
                                        0 -> left - 30f
                                        1 -> left + fretGap / 2f
                                        else -> left + (fretOffset - 0.5f) * fretGap
                                    }
                                    if (x < left - 18f || x > right) continue
                                    val rootPc = fretboardPitchClasses[
                                        rootNote.replace("#", "♯").replace("b", "♭")
                                    ] ?: fretboardPitchClasses[rootNote]
                                    val isRoot = pc == rootPc
                                    val markerCenterY = y + 4f
                                    drawCircle(
                                        color = if (isRoot) rootColor else chordToneColor,
                                        radius = if (isRoot) 10f else 8f,
                                        center = Offset(x, markerCenterY)
                                    )
                                    if (highlightedNote == (row.physicalStringIndex to (startFret + fretOffset))) {
                                        drawCircle(
                                            color = androidx.compose.ui.graphics.Color.White,
                                            radius = 15f,
                                            center = Offset(x, markerCenterY),
                                            style = Stroke(width = 3f)
                                        )
                                    }
                                    // Keep the pitch label above the marker so both remain legible.
                                    native.drawText(fretboardPitchNames[pc], x, y - 10f, textPaint)
                                }
                            }
                        }

                        // Paired physical strings share the course's selected fret.
                        val selectedCourse = fingering.courses.getOrNull(row.courseIndex)
                        val selectedFret = selectedCourse?.fret ?: return@forEachIndexed
                        if (selectedFret < startFret || selectedFret > startFret + fretCount) {
                            return@forEachIndexed
                        }
                        val selectedOffset = selectedFret - startFret
                        val selectedX = when (selectedOffset) {
                            0 -> left - 30f
                            1 -> left + fretGap / 2f
                            else -> left + (selectedOffset - 0.5f) * fretGap
                        }
                        drawCircle(
                            color = rootColor,
                            radius = 13f,
                            center = Offset(selectedX, y + 4f),
                            style = Stroke(width = 2.5f)
                        )
                    }
                }
            }
        }
                    }
        }
        Surface(
            shape = RoundedCornerShape(18.dp), color = StudioColors.CardSurface,
            border = BorderStroke(1.dp, StudioColors.SubtleBorder), modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ouvir acorde", fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
                Text(
                    "Toque em qualquer nota marcada no braço para ouvi-la isoladamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            playPreview("acorde") {
                                audioPlayer.playChord(instrument, tuning, fingering)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("▶ Acorde") }
                    OutlinedButton(
                        onClick = {
                            audioPlayer.stop()
                            notePlaybackToken++
                            highlightedNote = null
                            audioStatus = "Reprodução parada"
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("■ Parar") }
                }
                Text(audioStatus, style = MaterialTheme.typography.labelSmall, color = StudioColors.TextSecondary)
            }
        }
        Surface(
            shape = RoundedCornerShape(18.dp), color = StudioColors.CardSurface,
            border = BorderStroke(1.dp, StudioColors.SubtleBorder), modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Posição selecionada · ${fingering.difficulty.label}", fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
                Text("Baixo: ${ChordVoicingAnalyzer.analyze(fingering, rootNote, formula).description}", color = StudioColors.TextSecondary)
                Text(fingering.fretNotation, fontSize = 21.sp, color = StudioColors.TextPrimary)
                Text("Casas: ${fingering.baseFret} · Dedos: ${fingering.usedFingerCount} · ${fingering.sourceLabel}",
                    style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary)
                OutlinedButton(onClick = onSimplify, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.AutoFixHigh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Simplificar acorde")
                }
            }
        }
    }
}
