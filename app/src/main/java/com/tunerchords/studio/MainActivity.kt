package com.tunerchords.studio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tunerchords.studio.AppDiagnostics
import com.tunerchords.studio.core.audio.TunerController
import com.tunerchords.studio.core.audio.TunerReading
import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.HeadstockPreset
import com.tunerchords.studio.core.instruments.HeadstockLayoutFactory
import com.tunerchords.studio.core.instruments.TuningCatalog
import com.tunerchords.studio.core.instruments.TuningStringMatcher

private enum class AppDestination(
    val label: String,
    val symbol: String
) {
    HOME("Início", "⌂"),
    TUNER("Afinador", "♫"),
    CHORDS("Acordes", "♬"),
    CHORD_DETAIL("Detalhe", "⌁"),
    SIMPLIFIER("Simplificar", "✧"),
    HEADSTOCK_EDITOR("Headstock", "⌖"),
    FAVORITES("Favoritos", "☆"),
    HISTORY("Histórico", "◷"),
    SETTINGS("Ajustes", "⚙")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TunerChordsTheme {
                TunerChordsApp()
            }
        }
    }
}

@Composable
private fun TunerChordsApp() {
    var destination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var tunerStartsInStrobe by rememberSaveable { mutableStateOf(false) }
    var chordDetail by remember { mutableStateOf<ChordDetailArgs?>(null) }

    Scaffold(
        containerColor = StudioColors.Background,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF1A1B20),
                contentColor = StudioColors.TextSecondary,
                tonalElevation = 0.dp,
                windowInsets = NavigationBarDefaults.windowInsets
            ) {
                AppDestination.entries.filter {
                    it != AppDestination.CHORD_DETAIL &&
                        it != AppDestination.SIMPLIFIER &&
                        it != AppDestination.HEADSTOCK_EDITOR &&
                        it != AppDestination.HISTORY
                }.forEach { item ->
                    NavigationBarItem(
                        selected = destination == item,
                        onClick = { destination = item },
                        icon = {
                            Text(
                                item.symbol,
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        label = { Text(item.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StudioColors.LavenderContainerText,
                            selectedTextColor = StudioColors.LavenderInteractive,
                            indicatorColor = StudioColors.LavenderAccent,
                            unselectedIconColor = StudioColors.TextSecondary,
                            unselectedTextColor = StudioColors.TextSecondary
                        )
                    )
                }
            }
        }
    ) { contentPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (destination) {
                AppDestination.HOME -> HomeDashboardScreen(
                    onOpenTuner = {
                        tunerStartsInStrobe = false
                        destination = AppDestination.TUNER
                    },
                    onOpenStrobe = {
                        tunerStartsInStrobe = true
                        destination = AppDestination.TUNER
                    },
                    onOpenFavorites = { destination = AppDestination.FAVORITES },
                    onOpenDictionary = { destination = AppDestination.CHORDS },
                    onOpenHistory = { destination = AppDestination.HISTORY },
                    onOpenSettings = { destination = AppDestination.SETTINGS }
                )
                AppDestination.TUNER -> TunerScreen(initialStrobeMode = tunerStartsInStrobe)
                AppDestination.CHORDS -> ChordDictionaryScreen(
                    initialRootNote = chordDetail?.rootNote ?: "C",
                    initialFormulaId = chordDetail?.formula?.id ?: "maj",
                    onOpenDetail = { root, formula, fingering, instrument, tuning ->
                        chordDetail = ChordDetailArgs(root, formula, fingering, instrument, tuning)
                        destination = AppDestination.CHORD_DETAIL
                    }
                )
                AppDestination.CHORD_DETAIL -> chordDetail?.let { detail ->
                    ChordDetailFretboardScreen(
                        rootNote = detail.rootNote,
                        formula = detail.formula,
                        fingering = detail.fingering,
                        instrument = detail.instrument,
                        tuning = detail.tuning,
                        onBack = { destination = AppDestination.CHORDS },
                        onSimplify = { destination = AppDestination.SIMPLIFIER }
                    )
                } ?: ChordDictionaryScreen()
                AppDestination.SIMPLIFIER -> chordDetail?.let { detail ->
                    ChordSimplifierScreen(
                        rootNote = detail.rootNote,
                        formula = detail.formula,
                        originalFingering = detail.fingering,
                        instrument = detail.instrument,
                        tuning = detail.tuning,
                        onBack = { destination = AppDestination.CHORD_DETAIL },
                        onApplyOption = { selectedFingering ->
                            chordDetail = detail.copy(fingering = selectedFingering)
                            destination = AppDestination.CHORD_DETAIL
                        }
                    )
                } ?: ChordDictionaryScreen()
                AppDestination.FAVORITES -> FavoritesScreen()
                AppDestination.HISTORY -> HistoryScreen()
                AppDestination.SETTINGS -> SettingsScreen(
                    onBack = { destination = AppDestination.HOME },
                    onEditHeadstock = { destination = AppDestination.HEADSTOCK_EDITOR }
                )
                AppDestination.HEADSTOCK_EDITOR -> HeadstockEditorScreen(
                    onBack = { destination = AppDestination.SETTINGS },
                    onSave = { destination = AppDestination.SETTINGS }
                )
            }
        }
    }
}

private data class ChordDetailArgs(
    val rootNote: String,
    val formula: com.tunerchords.studio.core.music.ChordFormula,
    val fingering: com.tunerchords.studio.core.music.ChordFingering,
    val instrument: com.tunerchords.studio.core.instruments.InstrumentDefinition,
    val tuning: com.tunerchords.studio.core.instruments.TuningDefinition
)

@Composable
private fun TunerScreen(initialStrobeMode: Boolean = false) {
    val context = LocalContext.current
    val historyScope = rememberCoroutineScope()
    val preferencesFlow = remember(context) { AppPreferencesRepository.observe(context) }
    val appPreferences by preferencesFlow.collectAsState(initial = AppPreferences())
    val referenceA4Hz = appPreferences.referenceA4Hz.toDouble()
    val instrument = InstrumentCatalog.all.firstOrNull { it.id == appPreferences.instrumentId }
        ?: InstrumentCatalog.guitar6
    val selectedTuning = TuningCatalog.forInstrument(instrument)
        .firstOrNull { it.id == appPreferences.tuningId }
        ?: TuningCatalog.forInstrument(instrument).firstOrNull()
    val readingState = remember { mutableStateOf<TunerReading?>(null) }
    var status by rememberSaveable { mutableStateOf("Pronto para afinar") }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var strobeMode by rememberSaveable { mutableStateOf(initialStrobeMode) }
    var matrixMode by rememberSaveable { mutableStateOf(false) }
    var selectedStringNumber by rememberSaveable { mutableStateOf(0) }
    var stringMenuExpanded by remember { mutableStateOf(false) }
    val stringCount = selectedTuning?.physicalStringPitches?.size ?: 0
    val effectiveStringNumber = selectedStringNumber.takeIf { it in 1..stringCount } ?: 0

    val controller = remember(context, referenceA4Hz) {
        TunerController(
            context = context,
            onReading = { readingState.value = it },
            onError = { message ->
                isRunning = false
                status = message
            },
            referenceA4Hz = referenceA4Hz
        )
    }
    var previousReferenceA4Hz by remember { mutableStateOf(referenceA4Hz) }

    LaunchedEffect(referenceA4Hz) {
        if (previousReferenceA4Hz != referenceA4Hz) {
            readingState.value = null
            if (isRunning) {
                isRunning = false
                status = "Referência A4 alterada. Inicie novamente o afinador."
            }
            previousReferenceA4Hz = referenceA4Hz
        }
    }

    LaunchedEffect(instrument.id, selectedTuning?.id, stringCount) {
        selectedStringNumber = 0
        stringMenuExpanded = false
        readingState.value = null
    }

    fun beginCapture() {
        try {
            readingState.value = null
            controller.start()
            isRunning = true
            status = "Ouvindo… toque uma corda"
        } catch (error: Throwable) {
            isRunning = false
            status = error.message ?: "Não foi possível iniciar o microfone."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) beginCapture()
        else status = "Permissão do microfone negada. Autorize para usar o afinador."
    }

    DisposableEffect(controller) {
        onDispose { controller.close() }
    }

    val reading = readingState.value
    val stringMatch = reading?.let { current ->
        selectedTuning?.let {
            TuningStringMatcher.match(
                current.frequencyHz, it, referenceA4Hz,
                physicalStringNumber = effectiveStringNumber.takeIf { number -> number > 0 }
            )
        }
    }

    val toggleCapture: () -> Unit = {
        if (isRunning) {
            controller.stop()
            reading?.let { lastReading ->
                historyScope.launch {
                    HistoryRepository.recordTuningSession(
                        context = context,
                        reading = lastReading,
                        instrumentName = instrument.displayName,
                        tuningName = selectedTuning?.displayName ?: "",
                        referenceA4Hz = referenceA4Hz,
                        stringNumber = stringMatch?.physicalStringNumber,
                        stringNote = stringMatch?.let { match -> match.noteName + match.octave }
                    )
                }
            }
            isRunning = false
            status = "Afinador pausado"
        } else if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            beginCapture()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val shareDiagnostics: () -> Unit = {
        val report = AppDiagnostics.read()
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Diagnóstico - Tuner & Chords Studio")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Compartilhar diagnóstico"))
    }

    val isInTune = reading != null && kotlin.math.abs(reading.cents) <= 0.5
    val centsColor = when {
        reading == null -> StudioColors.TextSecondary
        isInTune -> StudioColors.TunedGreen
        kotlin.math.abs(reading.cents) <= 5.0 -> StudioColors.WarningAmber
        else -> StudioColors.LavenderInteractive
    }

    Column(
        modifier = Modifier.fillMaxSize().background(StudioColors.Background)
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${instrument.displayName} · ${selectedTuning?.displayName ?: "Afinação não definida"}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    status, style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = StudioColors.CardSurface, shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, StudioColors.SubtleBorder)
                ) {
                    Text(
                        "A4: ${referenceA4Hz.toInt()} Hz",
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = StudioColors.TextPrimary, style = MaterialTheme.typography.labelMedium
                    )
                }
                Surface(
                    onClick = toggleCapture,
                    color = if (isRunning) Color(0xFF163329) else StudioColors.CardSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, if (isRunning) Color(0xFF235343) else StudioColors.SubtleBorder)
                ) {
                    Text(
                        if (effectiveStringNumber == 0) {
                            if (isRunning) "Auto · Áudio Ativo" else "Auto · Iniciar"
                        } else {
                            if (isRunning) "${effectiveStringNumber}ª · Áudio Ativo" else "${effectiveStringNumber}ª · Iniciar"
                        },
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = if (isRunning) StudioColors.TunedGreen else StudioColors.TextSecondary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { strobeMode = !strobeMode },
                color = StudioColors.CardSurface, shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, StudioColors.SubtleBorder)
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null,
                        tint = StudioColors.TextSecondary, modifier = Modifier.size(16.dp))
                    Text(if (strobeMode) "Estroboscópico" else "Cromático",
                        style = MaterialTheme.typography.labelMedium, color = StudioColors.TextPrimary)
                }
            }

            Box {
                Surface(
                    onClick = { if (stringCount > 0) stringMenuExpanded = true },
                    color = if (effectiveStringNumber > 0) StudioColors.LavenderAccent.copy(alpha = 0.45f) else StudioColors.CardSurface,
                    shape = RoundedCornerShape(50), border = BorderStroke(1.dp, StudioColors.SubtleBorder)
                ) {
                    Text(
                        if (effectiveStringNumber == 0) "Corda: Auto" else "${effectiveStringNumber}ª travada",
                        Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium, color = StudioColors.TextPrimary
                    )
                }
                DropdownMenu(expanded = stringMenuExpanded, onDismissRequest = { stringMenuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Automática (qualquer corda)") },
                        onClick = { selectedStringNumber = 0; stringMenuExpanded = false }
                    )
                    (1..stringCount).forEach { number ->
                        val pitch = selectedTuning!!.physicalStringPitches[stringCount - number]
                        DropdownMenuItem(
                            text = { Text("${number}ª corda · ${pitch.noteName}${pitch.octave}") },
                            onClick = { selectedStringNumber = number; stringMenuExpanded = false }
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            Surface(
                onClick = { matrixMode = !matrixMode },
                color = if (matrixMode) StudioColors.LavenderAccent.copy(alpha = 0.45f) else StudioColors.CardSurface,
                shape = RoundedCornerShape(50), border = BorderStroke(1.dp, StudioColors.SubtleBorder)
            ) {
                Text(
                    if (matrixMode) "Ocultar matriz" else "Matriz",
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (matrixMode) StudioColors.LavenderContainerText else StudioColors.TextSecondary
                )
            }
        }

        Column(
            Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                reading?.let { it.noteName + it.octave } ?: "—",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp),
                fontWeight = FontWeight.Medium, color = StudioColors.TextPrimary
            )
            Text(
                reading?.let {
                    val rounded = kotlin.math.round(it.cents).toInt()
                    val unit = if (kotlin.math.abs(rounded) == 1) "cent" else "cents"
                    "%+d %s".format(rounded, unit)
                } ?: "Aguardando som",
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                color = centsColor
            )
            Text(
                reading?.let { "%.1f Hz".format(it.frequencyHz) } ?: "Toque uma corda perto do microfone",
                style = MaterialTheme.typography.bodyMedium, color = StudioColors.TextSecondary
            )
        }

        TunerCentsArcMeter(cents = reading?.cents, modifier = Modifier.fillMaxWidth())

        if (strobeMode) {
            StrobeTunerIndicator(cents = reading?.cents, modifier = Modifier.fillMaxWidth())
        }

        val stabilityPct = reading?.let { (it.confidence * 100).toInt().coerceIn(0, 100) } ?: 0
        val confidencePct = reading?.let {
            val normalizedSignal = ((it.signalLevelDbfs + 54.0) / 48.0).coerceIn(0.0, 1.0)
            ((it.confidence * 0.7 + normalizedSignal * 0.3) * 100.0).toInt().coerceIn(0, 100)
        } ?: 0

        Row(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelemetryMeterBlock("Estabilidade", stabilityPct, segmented = true, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(24.dp))
            TelemetryMeterBlock("Confiança", confidencePct, segmented = false, modifier = Modifier.weight(1f))
        }

        Text(
            when {
                selectedTuning == null -> "Selecione instrumento e afinação nas configurações"
                reading == null -> "Corda: aguardando leitura"
                stringMatch == null -> "Corda: nenhuma corda solta próxima nesta afinação"
                stringMatch.equivalentPhysicalStringNumbers.size > 1 ->
                    "Cordas ${stringMatch.equivalentPhysicalStringNumbers.sorted().joinToString("/")} · ${stringMatch.noteName}${stringMatch.octave}"
                else -> "${stringMatch.physicalStringNumber}ª corda · ${stringMatch.noteName}${stringMatch.octave} · ${"%+.1f".format(stringMatch.centsFromOpenString)} cents"
            },
            style = MaterialTheme.typography.bodySmall, color = StudioColors.TextSecondary
        )

        if (matrixMode) {
            TunerMatrixPanel(
                instrument = instrument, tuning = selectedTuning,
                headstockPresetId = appPreferences.headstockPresetId,
                reading = reading, stringMatch = stringMatch, modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = toggleCapture, shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) StudioColors.CardSurface else StudioColors.LavenderAccent,
                    contentColor = StudioColors.TextPrimary
                ),
                border = if (isRunning) BorderStroke(1.dp, StudioColors.SubtleBorder) else null,
                modifier = Modifier.weight(1f)
            ) { Text(if (isRunning) "Parar afinador" else "Iniciar afinador") }
            OutlinedButton(
                onClick = shareDiagnostics, shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StudioColors.SubtleBorder)
            ) {
                Icon(Icons.Outlined.Share, contentDescription = "Compartilhar diagnóstico",
                    tint = StudioColors.TextSecondary)
            }
        }

        Text(
            "Relatório local apenas · Toque uma corda por vez para leitura estável.",
            style = MaterialTheme.typography.labelSmall, color = StudioColors.TextSecondary
        )
    }
}

@Composable
private fun HomeScreen(
    onOpenTuner: () -> Unit,
    onOpenChords: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val preferencesFlow = remember(context) { AppPreferencesRepository.observe(context) }
    val appPreferences by preferencesFlow.collectAsState(initial = AppPreferences())
    val instrument = InstrumentCatalog.all.firstOrNull { it.id == appPreferences.instrumentId }
        ?: InstrumentCatalog.guitar6
    val tuning = TuningCatalog.forInstrument(instrument)
        .firstOrNull { it.id == appPreferences.tuningId }
    val preset = HeadstockPreset.entries.firstOrNull { it.id == appPreferences.headstockPresetId }
        ?: HeadstockPreset.entries.firstOrNull {
            HeadstockLayoutFactory.supportedPresets(instrument).any { supported -> supported.id == it.id }
        }
    val activeSetup = Triple(instrument, tuning, preset)
    val referenceA4 = appPreferences.referenceA4Hz.toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(PaddingValues(horizontal = 20.dp, vertical = 18.dp)),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Tuner & Chords Studio", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Seu estúdio portátil de afinação e acordes",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Text(
                    "● Offline",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("INSTRUMENTO ATUAL", style = MaterialTheme.typography.labelMedium)
                Text(activeSetup.first.displayName, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Afinação: ${activeSetup.second?.displayName ?: "não selecionada"}",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "A4 = $referenceA4 Hz · Headstock ${activeSetup.third?.displayName ?: "não configurado"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(onClick = onOpenTuner, modifier = Modifier.fillMaxWidth()) {
                    Text("Abrir afinador  →")
                }
            }
        }

        Text("Atalhos rápidos", style = MaterialTheme.typography.titleLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeShortcutCard(
                title = "Afinador",
                description = "Cromático e estroboscópico",
                modifier = Modifier.weight(1f),
                onClick = onOpenTuner
            )
            HomeShortcutCard(
                title = "Dicionário",
                description = "Buscar e simplificar acordes",
                modifier = Modifier.weight(1f),
                onClick = onOpenChords
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Instrumentos e ajustes", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Afinação, headstock e referência A4",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text("›", style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

@Composable
private fun HomeShortcutCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(modifier = modifier.clickable(onClick = onClick)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall)
            Text("Abrir  →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ModulePlaceholder(
    title: String,
    description: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(description, style = MaterialTheme.typography.bodyLarge)
        Text(
            "Este módulo será implementado por etapas; nenhuma leitura de áudio ou dado fictício é exibido nesta tela.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
