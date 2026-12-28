package com.tunerchords.studio

import android.content.res.Configuration
import android.graphics.Paint as NativePaint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tunerchords.studio.core.audio.ChordAudioPlayer
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.TuningDefinition
import com.tunerchords.studio.core.music.ChordFingering
import com.tunerchords.studio.core.music.ChordFormula
import com.tunerchords.studio.core.music.ChordVoicingAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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
    val displayCourseIndex: Int,
    val stringsInCourse: Int
)

private fun normalizePitchClass(note: String): Int? {
    val normalized = note.replace("#", "♯").replace("b", "♭")
    return fretboardPitchClasses[normalized] ?: fretboardPitchClasses[note]
}

private fun markerXForFretOffset(
    fretOffset: Int,
    left: Float,
    right: Float,
    fretGap: Float,
    leftHanded: Boolean
): Float {
    return if (!leftHanded) {
        when (fretOffset) {
            0 -> left - 28f
            1 -> left + fretGap * 0.5f
            else -> left + (fretOffset - 0.5f) * fretGap
        }
    } else {
        when (fretOffset) {
            0 -> right + 28f
            1 -> right - fretGap * 0.5f
            else -> right - (fretOffset - 0.5f) * fretGap
        }
    }
}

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
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val density = LocalDensity.current

    // Mantém o estado salvo entre rotações sem nunca reverter o braço completo.
    var fullFretboard by rememberSaveable { mutableStateOf(true) }
    var leftHanded by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val audioPlayer = remember { ChordAudioPlayer() }
    var audioStatus by rememberSaveable { mutableStateOf("Pronto para ouvir") }
    var highlightedNote by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var notePlaybackToken by remember { mutableStateOf(0) }
    var highlightJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(audioPlayer) {
        onDispose {
            highlightJob?.cancel()
            audioPlayer.close()
        }
    }

    val scope = rememberCoroutineScope()
    val playbackMutex = remember { Mutex() }

    fun playPreview(label: String, playback: () -> Boolean) {
        notePlaybackToken++
        highlightJob?.cancel()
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
        highlightJob?.cancel()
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
                highlightJob = launch {
                    delay(ChordAudioPlayer.DEFAULT_DURATION_MS.toLong())
                    if (notePlaybackToken == token) highlightedNote = null
                }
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
    val rootPc = remember(rootNote) { normalizePitchClass(rootNote) }
    val chordPitchClasses = remember(rootPc, formula) {
        if (rootPc == null) emptySet() else formula.intervals.map { (rootPc + it.semitones) % 12 }.toSet()
    }
    val chordToneLabels = remember(rootPc, formula) {
        val base = rootPc ?: 0
        formula.intervals.map { interval ->
            fretboardPitchNames[(base + interval.semitones) % 12]
        }.distinct().joinToString("  ")
    }

    val rootColor = StudioColors.LavenderAccent
    val chordToneColor = StudioColors.TunedGreen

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
                    add(
                        PhysicalFretboardRow(
                            courseIndex = courseIndex,
                            physicalStringIndex = physicalOffset + stringIndex,
                            displayCourseIndex = displayIndex,
                            stringsInCourse = course.strings.size
                        )
                    )
                }
            }
        }
    }

    val hasPairedCourses = orderedCourses.any { it.strings.size > 1 }
    val compactPairedCourses = hasPairedCourses && displayRows.size >= 10
    val courseGapUnits = when {
        compactPairedCourses -> 0.50f
        hasPairedCourses -> 0.22f
        else -> 0.08f
    }
    val totalRowUnits = (displayRows.size - 1).coerceAtLeast(0) +
        (orderedCourses.size - 1).coerceAtLeast(0) * courseGapUnits

    val voicingAnalysis = remember(fingering, rootNote, formula) {
        ChordVoicingAnalyzer.analyze(fingering, rootNote, formula)
    }

    val fretboardHeightDp: Dp = if (isLandscape && fullFretboard) {
        configuration.screenHeightDp.dp.coerceIn(220.dp, 460.dp) * 0.68f
    } else if (fullFretboard) {
        296.dp
    } else {
        268.dp
    }

    @Composable
    fun FretboardViewport(modifier: Modifier = Modifier) {
        val verticalMarginDp = if (compactPairedCourses) 22.dp else 18.dp
        val verticalMarginPx = with(density) { verticalMarginDp.toPx() }
        val hitRadiusPx = with(density) { 20.dp.toPx() }

        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            color = StudioColors.CardSurface,
            border = BorderStroke(1.dp, StudioColors.SubtleBorder)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val viewportWidth = maxWidth
                val minCellWidth = if (fullFretboard) 46.dp else 64.dp
                val boardWidth = if (isLandscape && fullFretboard) {
                    viewportWidth
                } else {
                    (fretCount * minCellWidth.value + 132f).dp.coerceAtLeast(viewportWidth)
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(boardWidth)
                            .fillMaxHeight()
                            .pointerInput(
                                displayRows, tuning, chordPitchClasses, fretCount,
                                startFret, totalRowUnits, leftHanded, verticalMarginPx, courseGapUnits
                            ) {
                                detectTapGestures { tap ->
                                    val labelInset = if (displayRows.size >= 10) 68f else 62f
                                    val left = if (!leftHanded) labelInset else 44f
                                    val right = size.width.toFloat() - if (!leftHanded) 44f else labelInset
                                    val top = verticalMarginPx + 14f
                                    val bottom = size.height.toFloat() - verticalMarginPx
                                    if (right <= left || bottom <= top) return@detectTapGestures

                                    val fretGap = (right - left) / fretCount.coerceAtLeast(1)
                                    val rowUnitGap = (bottom - top) / totalRowUnits.coerceAtLeast(1f)

                                    var nearestDistance = Float.MAX_VALUE
                                    var nearestString = -1
                                    var nearestFret = -1

                                    displayRows.forEachIndexed { rowIndex, row ->
                                        val y = top +
                                            (rowIndex + row.displayCourseIndex * courseGapUnits) *
                                            rowUnitGap
                                        val openPitch = tuning.physicalStringPitches
                                            .getOrNull(row.physicalStringIndex)
                                        val basePc = openPitch?.let { normalizePitchClass(it.noteName) }
                                            ?: return@forEachIndexed

                                        for (fretOffset in 0..fretCount) {
                                            val pitchClass = (basePc + startFret + fretOffset) % 12
                                            if (pitchClass !in chordPitchClasses) continue
                                            val x = markerXForFretOffset(
                                                fretOffset = fretOffset,
                                                left = left,
                                                right = right,
                                                fretGap = fretGap,
                                                leftHanded = leftHanded
                                            )
                                            val dx = tap.x - x
                                            val dy = tap.y - y
                                            val distSq = dx * dx + dy * dy
                                            if (distSq < nearestDistance) {
                                                nearestDistance = distSq
                                                nearestString = row.physicalStringIndex
                                                nearestFret = startFret + fretOffset
                                            }
                                        }
                                    }

                                    if (nearestString >= 0 && nearestDistance <= hitRadiusPx * hitRadiusPx) {
                                        playFretboardNote(nearestString, nearestFret)
                                    }
                                }
                            }
                    ) {
                        if (displayRows.isEmpty()) return@Canvas

                        val labelInset = if (displayRows.size >= 10) 68f else 62f
                        val left = if (!leftHanded) labelInset else 44f
                        val right = size.width - if (!leftHanded) 44f else labelInset
                        val top = verticalMarginPx + 14f
                        val bottom = size.height - verticalMarginPx
                        if (right <= left || bottom <= top) return@Canvas

                        val fretGap = (right - left) / fretCount.coerceAtLeast(1)
                        val rowUnitGap = (bottom - top) / totalRowUnits.coerceAtLeast(1f)
                        val native = drawContext.canvas.nativeCanvas

                        val fretNumberPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                            color = StudioColors.TextSecondary.toArgb()
                            textSize = 10.sp.toPx()
                            textAlign = NativePaint.Align.CENTER
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                        }
                        val stringLabelPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                            color = StudioColors.TextSecondary.toArgb()
                            textSize = if (displayRows.size >= 10) 9.sp.toPx() else 10.sp.toPx()
                            textAlign = NativePaint.Align.CENTER
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                        val pitchPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                            color = Color.White.toArgb()
                            textSize = if (displayRows.size >= 10) 9.sp.toPx() else 10.sp.toPx()
                            textAlign = NativePaint.Align.CENTER
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }

                        // Casas do braço
                        for (fretLine in 0..fretCount) {
                            val x = left + fretLine * fretGap
                            val isNut = (!leftHanded && fretLine == 0 && startFret == 0) ||
                                (leftHanded && fretLine == fretCount && startFret == 0)
                            drawLine(
                                color = if (isNut) StudioColors.TextPrimary else StudioColors.SubtleBorder,
                                start = Offset(x, top - 4f),
                                end = Offset(x, bottom + 4f),
                                strokeWidth = if (isNut) 5f else 1.5f
                            )
                            if (fretLine < fretCount) {
                                val fretNumber = if (!leftHanded) {
                                    startFret + fretLine + 1
                                } else {
                                    startFret + (fretCount - fretLine)
                                }
                                native.drawText(
                                    fretNumber.toString(),
                                    x + fretGap * 0.5f,
                                    14f,
                                    fretNumberPaint
                                )
                            }
                        }

                        // Cordas e marcações
                        displayRows.forEachIndexed { rowIndex, row ->
                            val y = top + (rowIndex + row.displayCourseIndex * courseGapUnits) * rowUnitGap
                            val course = orderedCourses[row.courseIndex]
                            val strokeW = if (course.strings.size > 1) {
                                1.25f
                            } else {
                                (displayRows.size - rowIndex).coerceAtLeast(1).toFloat() * 0.65f
                            }

                            drawLine(
                                color = StudioColors.TextSecondary.copy(alpha = 0.65f),
                                start = Offset(left, y),
                                end = Offset(right, y),
                                strokeWidth = strokeW
                            )

                            val openPitch = tuning.physicalStringPitches.getOrNull(row.physicalStringIndex)
                            val displayName = openPitch?.let {
                                (tuning.displayNoteNames?.getOrNull(row.physicalStringIndex) ?: it.noteName) + it.octave
                            } ?: "—"

                            if (!leftHanded) {
                                native.drawText(displayName, left * 0.45f, y + 3.5f, stringLabelPaint)
                                native.drawText(displayName, right + 24f, y + 3.5f, stringLabelPaint)
                            } else {
                                native.drawText(displayName, left * 0.45f, y + 3.5f, stringLabelPaint)
                                native.drawText(displayName, right + 34f, y + 3.5f, stringLabelPaint)
                            }

                            if (openPitch != null) {
                                val basePc = normalizePitchClass(openPitch.noteName)
                                if (basePc != null) {
                                    for (fretOffset in 0..fretCount) {
                                        val pc = (basePc + startFret + fretOffset) % 12
                                        if (pc !in chordPitchClasses) continue
                                        val x = markerXForFretOffset(
                                            fretOffset = fretOffset,
                                            left = left,
                                            right = right,
                                            fretGap = fretGap,
                                            leftHanded = leftHanded
                                        )
                                        if (x < 8f || x > size.width - 8f) continue

                                        val isRoot = rootPc != null && pc == rootPc
                                        val radius = if (displayRows.size >= 10) {
                                            if (isRoot) 8.5f else 7f
                                        } else {
                                            if (isRoot) 10.5f else 8.5f
                                        }

                                        drawCircle(
                                            color = if (isRoot) rootColor else chordToneColor,
                                            radius = radius,
                                            center = Offset(x, y)
                                        )

                                        if (highlightedNote == (row.physicalStringIndex to (startFret + fretOffset))) {
                                            drawCircle(
                                                color = Color.White,
                                                radius = radius + 4.5f,
                                                center = Offset(x, y),
                                                style = Stroke(width = 2.8f)
                                            )
                                        }

                                        native.drawText(
                                            fretboardPitchNames[pc],
                                            x,
                                            y - radius - 2.5f,
                                            pitchPaint
                                        )
                                    }
                                }
                            }

                            // Destaque da digitação selecionada para o curso
                            val selectedCourse = fingering.courses.getOrNull(row.courseIndex)
                            val selectedFret = selectedCourse?.fret
                            if (selectedFret != null && selectedFret in startFret..(startFret + fretCount)) {
                                val selectedOffset = selectedFret - startFret
                                val selectedX = markerXForFretOffset(
                                    fretOffset = selectedOffset,
                                    left = left,
                                    right = right,
                                    fretGap = fretGap,
                                    leftHanded = leftHanded
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.92f),
                                    radius = if (displayRows.size >= 10) 11f else 13.5f,
                                    center = Offset(selectedX, y),
                                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun AudioCard(modifier: Modifier = Modifier) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            color = StudioColors.CardSurface,
            border = BorderStroke(1.dp, StudioColors.SubtleBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Ouvir acorde",
                    fontWeight = FontWeight.SemiBold,
                    color = StudioColors.TextPrimary,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Toque em qualquer nota marcada no braço para ouvi-la isoladamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            playPreview("acorde") {
                                audioPlayer.playChord(instrument, tuning, fingering)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StudioColors.LavenderAccent)
                    ) {
                        Text("▶ Acorde", color = StudioColors.TextPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            audioPlayer.stop()
                            notePlaybackToken++
                            highlightJob?.cancel()
                            highlightedNote = null
                            audioStatus = "Reprodução parada"
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StudioColors.SubtleBorder)
                    ) {
                        Text("■ Parar", color = StudioColors.TextSecondary)
                    }
                }
                Text(
                    text = audioStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioColors.TextSecondary
                )
            }
        }
    }

    @Composable
    fun VoicingCard(modifier: Modifier = Modifier) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            color = StudioColors.CardSurface,
            border = BorderStroke(1.dp, StudioColors.SubtleBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Posição selecionada · ${fingering.difficulty.label}",
                    fontWeight = FontWeight.SemiBold,
                    color = StudioColors.TextPrimary,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Baixo: ${voicingAnalysis.description}",
                    color = StudioColors.LavenderAccent,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = fingering.fretNotation,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = StudioColors.TextPrimary
                )
                Text(
                    text = "Casas: ${fingering.baseFret} · Dedos: ${fingering.usedFingerCount} · ${fingering.sourceLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioColors.TextSecondary
                )
                OutlinedButton(
                    onClick = onSimplify,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioColors.SubtleBorder)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoFixHigh,
                        contentDescription = null,
                        tint = StudioColors.LavenderAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Simplificar acorde", color = StudioColors.TextPrimary)
                }
            }
        }
    }

    // Cabeçalho comum (compacto em paisagem)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .padding(horizontal = 14.dp, vertical = if (isLandscape) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = StudioColors.TextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = chordName,
                        style = if (isLandscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = StudioColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = chordToneLabels,
                        color = StudioColors.LavenderAccent,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${instrument.displayName} · ${tuning.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    scope.launch {
                        if (isFavorite) {
                            FavoriteRepository.remove(context, favoriteId)
                        } else {
                            FavoriteRepository.add(
                                context,
                                UserFavorite(
                                    id = favoriteId,
                                    type = FavoriteType.VOICING,
                                    title = "$chordName · ${fingering.difficulty.label}",
                                    subtitle = "${instrument.displayName} · ${tuning.displayName}",
                                    details = fingering.fretNotation
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Remover dos favoritos" else "Salvar posição",
                    tint = StudioColors.LavenderInteractive
                )
            }
        }

        // Controles de modo e mão
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = !fullFretboard,
                onClick = { fullFretboard = false },
                label = { Text("Diagrama", maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = StudioColors.CardSurface,
                    labelColor = StudioColors.TextSecondary,
                    selectedContainerColor = StudioColors.LavenderAccent,
                    selectedLabelColor = Color.White
                )
            )
            FilterChip(
                selected = fullFretboard,
                onClick = { fullFretboard = true },
                label = { Text("Braço completo", maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = StudioColors.CardSurface,
                    labelColor = StudioColors.TextSecondary,
                    selectedContainerColor = StudioColors.LavenderAccent,
                    selectedLabelColor = Color.White
                )
            )
            Spacer(modifier = Modifier.weight(1f))
            FilterChip(
                selected = !leftHanded,
                onClick = { leftHanded = false },
                label = { Text("Destro", maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = StudioColors.CardSurface,
                    labelColor = StudioColors.TextSecondary,
                    selectedContainerColor = StudioColors.LavenderAccent,
                    selectedLabelColor = Color.White
                )
            )
            FilterChip(
                selected = leftHanded,
                onClick = { leftHanded = true },
                label = { Text("Canhoto", maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = StudioColors.CardSurface,
                    labelColor = StudioColors.TextSecondary,
                    selectedContainerColor = StudioColors.LavenderAccent,
                    selectedLabelColor = Color.White
                )
            )
        }

        if (isLandscape && fullFretboard) {
            // Paisagem no braço completo: maximiza o braço sem rolagem vertical nele.
            FretboardViewport(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                AudioCard(modifier = Modifier.weight(1f))
                VoicingCard(modifier = Modifier.weight(1f))
            }
        } else {
            // Retrato ou modo diagrama: rolagem vertical apenas nos cartões inferiores.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FretboardViewport(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(fretboardHeightDp)
                )
                AudioCard(modifier = Modifier.fillMaxWidth())
                VoicingCard(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
